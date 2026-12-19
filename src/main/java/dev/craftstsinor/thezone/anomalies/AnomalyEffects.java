package dev.craftstsinor.thezone.anomalies;

import dev.craftstsinor.thezone.difficulty.DifficultyLever;
import dev.craftstsinor.thezone.difficulty.DifficultyService;
import dev.craftstsinor.thezone.survival.SurvivalService;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What anomalies do: the server life cycle and effects, and the client particles and hum. */
public final class AnomalyEffects {
    private static final int IDLE_EFFECT_TICKS = 2;
    private static final DustParticleOptions GRAVITY_DUST = new DustParticleOptions(0x8C877D, 0.7f);
    private static final DustParticleOptions ACID_DUST = new DustParticleOptions(0x9DB83A, 0.8f);
    private static final DustParticleOptions ELECTRIC_DUST = new DustParticleOptions(0xB9D4FF, 0.5f);

    private AnomalyEffects() {
    }

    public static AnomalyDefinition definition(BlockState state) {
        return state.getBlock().builtInRegistryHolder().getData(AnomalyRegistries.ANOMALY);
    }

    static Vec3 centre(BlockPos pos) {
        return Vec3.atCenterOf(pos);
    }

    // ---------------------------------------------------------------- server

    static void serverTick(ServerLevel level, BlockPos pos, AnomalyBlockEntity be) {
        if (!AnomalyService.enabled()) {
            return;
        }
        AnomalyDefinition def = definition(be.getBlockState());
        if (def == null) {
            return;
        }
        Vec3 c = centre(pos);
        if (!be.seeded()) {
            be.markSeeded();
            if (level.getRandom().nextFloat() < def.initialArtifactChance()) {
                spawnArtifact(level, c, def, level.getRandom());
            }
        }
        boolean triggered = be.state() == AnomalyState.IDLE && isTriggered(level, c, def);
        AnomalyRules.Step step = AnomalyRules.step(be.state(), be.timer(), triggered, def);
        if (step.changed()) {
            if (step.state() == AnomalyState.WINDUP) {
                level.playSound(null, c.x, c.y, c.z, AnomalyRegistries.CHARGE.get(def.kind()).get(), SoundSource.BLOCKS, 1.2f, 0.9f + level.getRandom().nextFloat() * 0.2f);
            }
            be.setState(step.state(), step.timer());
        } else if (step.timer() != be.timer()) {
            be.setState(step.state(), step.timer());
        }
        if (step.discharge()) {
            discharge(level, c, def);
        }
        if (be.state() == AnomalyState.IDLE && be.age % IDLE_EFFECT_TICKS == 0) {
            idleEffect(level, c, def);
        }
        if (be.age % AnomalyBlockEntity.ARTIFACT_CHECK_TICKS == 0) {
            maybeGrowArtifact(level, c, def);
        }
    }

    /** What sets an anomaly off: living things (not spectators, creative players or armor stands) and thrown bolts. */
    public static boolean triggers(Entity e) {
        if (e instanceof BoltEntity) {
            return e.isAlive();
        }
        if (!(e instanceof LivingEntity living) || !living.isAlive() || living.isSpectator() || e instanceof ArmorStand) {
            return false;
        }
        return !(e instanceof Player p) || !p.isCreative();
    }

    public static boolean isTriggered(Level level, Vec3 c, AnomalyDefinition def) {
        double r = def.triggerRadius();
        List<Entity> near = level.getEntities((Entity) null, new AABB(c, c).inflate(r), e -> triggers(e)
                && e.getBoundingBox().getCenter().distanceToSqr(c) <= r * r);
        return !near.isEmpty();
    }

    public static double damageMult(ServerLevel level) {
        return DifficultyService.value(level.getServer(), DifficultyLever.ANOMALY_DAMAGE_MULT);
    }

    public static DamageSource damageSource(ServerLevel level, AnomalyKind kind) {
        return level.damageSources().source(AnomalyRegistries.DAMAGE.get(kind));
    }

    /** Sets the anomaly off: damage and the kind's own effect on everything in the effect radius. */
    public static void discharge(ServerLevel level, Vec3 c, AnomalyDefinition def) {
        double r = def.effectRadius();
        double mult = damageMult(level);
        DamageSource source = damageSource(level, def.kind());
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof Player p && p.isCreative()));
        for (LivingEntity e : victims) {
            hit(level, c, def, e, mult, source);
        }
        level.playSound(null, c.x, c.y, c.z, AnomalyRegistries.DISCHARGE.get(def.kind()).get(), SoundSource.BLOCKS, 1.6f, 0.9f + level.getRandom().nextFloat() * 0.2f);
        burst(level, c, def);
    }

    /** The discharge's effect on one living thing: damage (scaled by difficulty and artifacts) plus the kind's own effect. */
    public static void hit(ServerLevel level, Vec3 c, AnomalyDefinition def, LivingEntity e, double mult, DamageSource source) {
        Vec3 at = e.getBoundingBox().getCenter();
        double dist = at.distanceTo(c);
        if (dist > def.effectRadius()) {
            return;
        }
        double resist = e instanceof ServerPlayer sp ? AnomalyRules.resistMultiplier(ArtifactService.resist(sp, def.kind())) : 1.0;
        float damage = AnomalyRules.damageAt(def, dist, mult, resist);
        switch (def.kind()) {
            case GRAVITY -> {
                // Crushed at the centre, then thrown out and up.
                Vec3 out = at.subtract(c);
                Vec3 dir = out.lengthSqr() < 1.0e-4 ? new Vec3(level.getRandom().nextGaussian(), 0, level.getRandom().nextGaussian()).normalize() : out.normalize();
                double speed = def.effectPower();
                e.setDeltaMovement(dir.x * speed, speed * 0.8, dir.z * speed);
                e.syncVelocity = true;
            }
            case FIRE -> {
                if (def.burnSeconds() > 0) {
                    e.igniteForSeconds(def.burnSeconds());
                }
            }
            case ELECTRIC -> {
                int amp = Math.round(def.effectPower());
                if (def.effectSeconds() > 0 && amp > 0) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, def.effectSeconds() * 20, amp - 1));
                }
            }
            case ACID -> {
                int amp = Math.round(def.effectPower());
                if (def.effectSeconds() > 0 && amp > 0) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, def.effectSeconds() * 20, amp - 1));
                }
                if (def.armorWear() > 0) {
                    for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                        ItemStack armor = e.getItemBySlot(slot);
                        if (!armor.isEmpty() && armor.isDamageableItem()) {
                            armor.hurtAndBreak(def.armorWear(), e, slot);
                        }
                    }
                }
            }
        }
        if (damage > 0) {
            e.hurtServer(level, source, damage);
        }
    }

    private static void burst(ServerLevel level, Vec3 c, AnomalyDefinition def) {
        double r = def.effectRadius() * 0.5;
        switch (def.kind()) {
            case GRAVITY -> {
                level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.DUST_PLUME, c.x, c.y - 0.3, c.z, 30, r, 0.2, r, 0.05);
            }
            case FIRE -> {
                level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 1.0, c.z, 80, r * 0.5, 1.2, r * 0.5, 0.04);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 2.0, c.z, 20, r * 0.5, 0.6, r * 0.5, 0.02);
            }
            case ELECTRIC -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 90, r, r * 0.6, r, 0.6);
            }
            case ACID -> {
                level.sendParticles(ACID_DUST, c.x, c.y, c.z, 60, r, 0.5, r, 0.1);
                level.sendParticles(ParticleTypes.SPLASH, c.x, c.y, c.z, 40, r, 0.3, r, 0.2);
            }
        }
    }

    /** The quiet pull of a gravity anomaly and the dry heat of a fire anomaly. */
    public static void idleEffect(ServerLevel level, Vec3 c, AnomalyDefinition def) {
        if (def.idleRadius() <= 0 || def.idleStrength() <= 0) {
            return;
        }
        double r = def.idleRadius();
        switch (def.kind()) {
            case GRAVITY -> {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), AnomalyEffects::triggers)) {
                    Vec3 to = c.subtract(e.position());
                    double dist = to.length();
                    float pull = AnomalyRules.idleAt(def, dist);
                    if (pull <= 0 || dist < 0.2) {
                        continue;
                    }
                    Vec3 v = to.normalize().scale(pull * IDLE_EFFECT_TICKS);
                    pull(e, new Vec3(v.x, Math.max(0, v.y) * 0.3, v.z));
                }
            }
            case FIRE -> {
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(c, c).inflate(r), AnomalyEffects::triggers)) {
                    float heat = AnomalyRules.idleAt(def, p.position().distanceTo(c));
                    if (heat > 0 && SurvivalService.applies(p)) {
                        // idle_strength is thirst lost per second at the centre.
                        SurvivalService.addThirst(p, -heat * IDLE_EFFECT_TICKS / 20f);
                    }
                }
            }
            default -> {
            }
        }
    }

    /**
     * Adds a small push. A player moves on their own client, so the server's copy of their velocity is stale and
     * only decays: adding to it would build up every call. For players the push goes on top of the movement the
     * client last reported instead.
     */
    public static void pull(LivingEntity e, Vec3 push) {
        Vec3 base = e instanceof Player ? e.getKnownMovement() : e.getDeltaMovement();
        e.setDeltaMovement(base.add(push));
        e.syncVelocity = true;
    }

    private static void maybeGrowArtifact(ServerLevel level, Vec3 c, AnomalyDefinition def) {
        double chance = AnomalyRules.artifactChance(def, AnomalyBlockEntity.ARTIFACT_CHECK_TICKS,
                DifficultyService.value(level.getServer(), DifficultyLever.ARTIFACT_SPAWN_MULT) * AnomalyService.artifactRateMult());
        if (chance <= 0 || level.getRandom().nextDouble() >= chance) {
            return;
        }
        if (artifactsNear(level, c, def) >= def.maxArtifacts()) {
            return;
        }
        spawnArtifact(level, c, def, level.getRandom());
    }

    public static int artifactsNear(Level level, Vec3 c, AnomalyDefinition def) {
        double r = Math.max(def.effectRadius(), def.triggerRadius()) + 1.0;
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(c, c).inflate(r), e -> ArtifactService.isArtifact(e.getItem())).size();
    }

    /** Drops one artifact from the anomaly's list inside its field. It doesn't despawn. Returns it, or null. */
    public static ItemEntity spawnArtifact(ServerLevel level, Vec3 c, AnomalyDefinition def, RandomSource random) {
        Item item = pick(def, random);
        if (item == null) {
            return null;
        }
        double r = def.triggerRadius() * 0.6;
        double a = random.nextDouble() * Math.PI * 2;
        double d = random.nextDouble() * r;
        ItemEntity entity = new ItemEntity(level, c.x + Math.cos(a) * d, c.y - 0.3, c.z + Math.sin(a) * d, new ItemStack(item), 0, 0, 0);
        entity.setUnlimitedLifetime();
        level.addFreshEntity(entity);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), AnomalyRegistries.ARTIFACT_SPAWN.get(), SoundSource.BLOCKS, 0.8f, 1f);
        return entity;
    }

    static Item pick(AnomalyDefinition def, RandomSource random) {
        int total = 0;
        for (AnomalyDefinition.WeightedArtifact w : def.artifacts()) {
            total += w.weight();
        }
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (AnomalyDefinition.WeightedArtifact w : def.artifacts()) {
            roll -= w.weight();
            if (roll < 0) {
                Identifier id = w.item();
                return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- client

    /** Client side: faint particles that give the anomaly away, more while it charges, and an occasional hum. */
    static void clientTick(Level level, BlockPos pos, AnomalyBlockEntity be) {
        Player near = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32, false);
        if (near == null) {
            return;
        }
        AnomalyDefinition def = definition(be.getBlockState());
        if (def == null) {
            return;
        }
        RandomSource rnd = level.getRandom();
        Vec3 c = centre(pos);
        AnomalyKind kind = def.kind();
        boolean charging = be.state() == AnomalyState.WINDUP;
        boolean spent = be.state() == AnomalyState.COOLDOWN;
        float rate = charging ? 1.0f : spent ? 0.05f : 0.25f;
        int count = charging ? 4 : 1;
        for (int i = 0; i < count; i++) {
            if (rnd.nextFloat() >= rate) {
                continue;
            }
            double r = def.triggerRadius() * (charging ? 0.6 : 1.0);
            double x = c.x + (rnd.nextDouble() * 2 - 1) * r;
            double z = c.z + (rnd.nextDouble() * 2 - 1) * r;
            double y = pos.getY() + rnd.nextDouble() * 0.8;
            switch (kind) {
                case GRAVITY -> {
                    // Grit and bits of the ground hanging in the air, drifting towards the centre.
                    double vx = (c.x - x) * 0.05;
                    double vz = (c.z - z) * 0.05;
                    BlockState below = level.getBlockState(pos.below());
                    ParticleOptions o = rnd.nextInt(4) == 0 && !below.isAir() ? new BlockParticleOption(ParticleTypes.BLOCK, below) : GRAVITY_DUST;
                    level.addParticle(o, x, y, z, vx, charging ? 0.05 : 0.01, vz);
                }
                case FIRE -> {
                    // Heat shimmer: pale ash rising, a lick of flame now and then.
                    level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0, 0.04, 0);
                    if (charging || rnd.nextInt(12) == 0) {
                        level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 0.05, z, 0, 0.02, 0);
                    }
                }
                case ELECTRIC -> {
                    level.addParticle(rnd.nextInt(3) == 0 ? ParticleTypes.ELECTRIC_SPARK : ELECTRIC_DUST, x, y + 0.3, z, 0, 0, 0);
                }
                case ACID -> {
                    level.addParticle(ACID_DUST, x, pos.getY() + 0.05, z, 0, 0.005, 0);
                    if (charging || rnd.nextInt(10) == 0) {
                        level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.05, z, 0, 0.02, 0);
                    }
                }
            }
        }
        // A low hum every few seconds, quieter while spent.
        if (!spent && (be.age + pos.hashCode()) % 70 == 0) {
            level.playLocalSound(c.x, c.y, c.z, AnomalyRegistries.HUM.get(kind).get(), SoundSource.AMBIENT,
                    charging ? 1.0f : 0.45f, 0.9f + rnd.nextFloat() * 0.2f, false);
        }
    }
}
