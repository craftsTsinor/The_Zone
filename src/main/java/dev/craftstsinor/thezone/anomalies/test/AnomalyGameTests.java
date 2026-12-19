package dev.craftstsinor.thezone.anomalies.test;

import com.mojang.authlib.GameProfile;
import dev.craftstsinor.thezone.anomalies.AnomalyBlockEntity;
import dev.craftstsinor.thezone.anomalies.AnomalyDefinition;
import dev.craftstsinor.thezone.anomalies.AnomalyEffects;
import dev.craftstsinor.thezone.anomalies.AnomalyFieldFeature;
import dev.craftstsinor.thezone.anomalies.AnomalyIndex;
import dev.craftstsinor.thezone.anomalies.AnomalyKind;
import dev.craftstsinor.thezone.anomalies.AnomalyRegistries;
import dev.craftstsinor.thezone.anomalies.AnomalyRules;
import dev.craftstsinor.thezone.anomalies.AnomalyService;
import dev.craftstsinor.thezone.anomalies.AnomalyState;
import dev.craftstsinor.thezone.anomalies.ArtifactBelt;
import dev.craftstsinor.thezone.anomalies.ArtifactBeltMenu;
import dev.craftstsinor.thezone.anomalies.ArtifactEffect;
import dev.craftstsinor.thezone.anomalies.ArtifactService;
import dev.craftstsinor.thezone.anomalies.BeltContainer;
import dev.craftstsinor.thezone.anomalies.BoltEntity;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.survival.SurvivalData;
import dev.craftstsinor.thezone.survival.SurvivalRegistries;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** GameTests for anomalies, the detector, bolts and artifacts. Registered from ZoneGameTests. */
public final class AnomalyGameTests {
    private static final BlockPos CENTRE = new BlockPos(1, 2, 1);

    private AnomalyGameTests() {
    }

    public static void register(BiConsumer<String, Consumer<GameTestHelper>> fn) {
        fn.accept("anomaly_data_complete", AnomalyGameTests::dataComplete);
        fn.accept("anomaly_rules", AnomalyGameTests::rules);
        fn.accept("anomaly_life_cycle", AnomalyGameTests::lifeCycle);
        fn.accept("anomaly_triggers", AnomalyGameTests::triggers);
        fn.accept("anomaly_bolt_sets_off", AnomalyGameTests::boltSetsOff);
        fn.accept("anomaly_mob_sets_off", AnomalyGameTests::mobSetsOff);
        fn.accept("anomaly_discharge_effects", AnomalyGameTests::dischargeEffects);
        fn.accept("anomaly_gravity_pull", AnomalyGameTests::gravityPull);
        fn.accept("anomaly_detector", AnomalyGameTests::detector);
        fn.accept("anomaly_artifact_growth", AnomalyGameTests::artifactGrowth);
        fn.accept("anomaly_field_placement", AnomalyGameTests::fieldPlacement);
        fn.accept("artifact_belt_rules", AnomalyGameTests::beltRules);
        fn.accept("artifact_effects", AnomalyGameTests::artifactEffects);
        fn.accept("artifact_resistance", AnomalyGameTests::artifactResistance);
    }

    private static ServerPlayer player(GameTestHelper h, String name) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.getAbilities().invulnerable = false;
        p.setPermanentlyInvulnerable(false);
        p.connection.markClientLoaded();
        p.setGameMode(GameType.SURVIVAL);
        p.removeAllEffects();
        p.clearFire();
        p.getInventory().clearContent();
        p.setData(SurvivalRegistries.DATA, new SurvivalData());
        p.setData(AnomalyRegistries.BELT, new ArtifactBelt());
        ArtifactService.tick(p);
        p.setHealth(p.getMaxHealth());
        return p;
    }

    private static AnomalyDefinition def(AnomalyKind kind) {
        return AnomalyEffects.definition(AnomalyRegistries.block(kind).defaultBlockState());
    }

    private static ItemStack artifact(String name) {
        return new ItemStack(AnomalyRegistries.ARTIFACTS.get(name).get());
    }

    private static void floor(GameTestHelper h, int radius) {
        for (int x = CENTRE.getX() - radius; x <= CENTRE.getX() + radius; x++) {
            for (int z = CENTRE.getZ() - radius; z <= CENTRE.getZ() + radius; z++) {
                h.setBlock(new BlockPos(x, CENTRE.getY() - 1, z), Blocks.STONE);
            }
        }
    }

    private static AnomalyBlockEntity place(GameTestHelper h, AnomalyKind kind) {
        floor(h, 3);
        h.setBlock(CENTRE, AnomalyRegistries.block(kind));
        return h.getBlockEntity(CENTRE, AnomalyBlockEntity.class);
    }

    private static void dataComplete(GameTestHelper h) {
        for (AnomalyKind kind : AnomalyKind.values()) {
            AnomalyDefinition d = def(kind);
            h.assertTrue(d != null, kind.id() + " anomaly has no the_zone:anomaly data");
            h.assertTrue(d.kind() == kind, kind.id() + " anomaly data names kind " + d.kind().id());
            h.assertTrue(d.effectRadius() >= d.triggerRadius(), kind.id() + ": the discharge should reach at least the trigger radius");
            h.assertFalse(d.artifacts().isEmpty(), kind.id() + " anomaly grows no artifacts");
            for (AnomalyDefinition.WeightedArtifact w : d.artifacts()) {
                var item = BuiltInRegistries.ITEM.getOptional(w.item());
                h.assertTrue(item.isPresent(), kind.id() + " grows unknown item " + w.item());
                h.assertTrue(ArtifactService.isArtifact(new ItemStack(item.get())), w.item() + " has no the_zone:artifact effect");
            }
        }
        for (String name : AnomalyRegistries.ARTIFACT_NAMES) {
            ArtifactEffect e = ArtifactService.effect(artifact(name));
            h.assertTrue(e != null, name + " has no the_zone:artifact effect");
            h.assertTrue(hasBuffAndDrawback(e), name + " needs both a buff and a drawback");
        }
        h.succeed();
    }

    /** Every artifact must help and hurt. */
    private static boolean hasBuffAndDrawback(ArtifactEffect e) {
        boolean good = e.carryKg() > 0;
        boolean bad = e.carryKg() < 0;
        for (ArtifactEffect.AttributeChange c : e.attributes()) {
            boolean up = c.amount() > 0;
            // Lower fall damage multiplier is good; for everything else up is good.
            boolean helps = c.attribute().is(Attributes.FALL_DAMAGE_MULTIPLIER) || c.attribute().is(Attributes.BURNING_TIME) ? !up : up;
            good |= helps;
            bad |= !helps;
        }
        for (var entry : e.perMinute().entrySet()) {
            boolean helps = (entry.getValue() > 0) == entry.getKey().positiveIsGood();
            good |= helps;
            bad |= !helps;
        }
        for (float r : e.anomalyResist().values()) {
            good |= r > 0;
            bad |= r < 0;
        }
        return good && bad;
    }

    private static void rules(GameTestHelper h) {
        AnomalyDefinition d = def(AnomalyKind.ELECTRIC);
        float centre = AnomalyRules.damageAt(d, 0, 1, 1);
        float edge = AnomalyRules.damageAt(d, d.effectRadius(), 1, 1);
        h.assertTrue(Math.abs(centre - d.damage()) < 1e-3, "full damage at the centre");
        h.assertTrue(Math.abs(edge - d.damage() * 0.5f) < 1e-3, "half damage at the edge");
        h.assertTrue(AnomalyRules.damageAt(d, d.effectRadius() + 0.1, 1, 1) == 0, "no damage outside");
        h.assertTrue(Math.abs(AnomalyRules.damageAt(d, 0, 1.5, 1) - d.damage() * 1.5f) < 1e-3, "difficulty multiplies damage");
        h.assertTrue(Math.abs(AnomalyRules.damageAt(d, 0, 1, AnomalyRules.resistMultiplier(0.5)) - d.damage() * 0.5f) < 1e-3, "resistance halves damage");
        h.assertTrue(AnomalyRules.resistMultiplier(2.0) == 0 && AnomalyRules.resistMultiplier(-5) == 3, "resistance is clamped");
        // Detector: faster when closer, silent out of range.
        int far = AnomalyRules.beepInterval(19, 20, 2, 30);
        int mid = AnomalyRules.beepInterval(10, 20, 2, 30);
        int near = AnomalyRules.beepInterval(1, 20, 2, 30);
        h.assertTrue(far > mid && mid > near && near >= 2, "beeps speed up as you get closer: " + far + " " + mid + " " + near);
        h.assertTrue(AnomalyRules.beepInterval(21, 20, 2, 30) == -1 && AnomalyRules.beepInterval(-1, 20, 2, 30) == -1, "silent out of range");
        // Life cycle.
        AnomalyRules.Step s = AnomalyRules.step(AnomalyState.IDLE, 0, false, d);
        h.assertTrue(s.state() == AnomalyState.IDLE && !s.changed(), "idle stays idle");
        s = AnomalyRules.step(AnomalyState.IDLE, 0, true, d);
        h.assertTrue(s.state() == AnomalyState.WINDUP && s.timer() == d.windupTicks() && !s.discharge(), "trigger starts the windup");
        s = AnomalyRules.step(AnomalyState.WINDUP, 1, false, d);
        h.assertTrue(s.state() == AnomalyState.COOLDOWN && s.discharge() && s.timer() == d.cooldownTicks(), "windup ends in a discharge");
        s = AnomalyRules.step(AnomalyState.COOLDOWN, 1, true, d);
        h.assertTrue(s.state() == AnomalyState.IDLE && !s.discharge(), "cooldown ends idle, even if something is inside");
        // Artifacts grow faster on easier levels.
        h.assertTrue(AnomalyRules.artifactChance(d, 100, 1.5) > AnomalyRules.artifactChance(d, 100, 0.5), "artifact chance follows the difficulty");
        h.succeed();
    }

    private static void lifeCycle(GameTestHelper h) {
        AnomalyBlockEntity be = place(h, AnomalyKind.ELECTRIC);
        h.assertTrue(be != null, "anomaly block entity missing");
        h.assertTrue(be.state() == AnomalyState.IDLE, "starts idle");
        be.setState(AnomalyState.COOLDOWN, 3);
        h.succeedWhen(() -> h.assertTrue(be.state() == AnomalyState.IDLE, "cooldown runs out"));
    }

    private static void triggers(GameTestHelper h) {
        ServerPlayer survival = player(h, "the_zone-anomaly-trigger");
        h.assertTrue(AnomalyEffects.triggers(survival), "a survival player sets anomalies off");
        survival.setGameMode(GameType.CREATIVE);
        h.assertFalse(AnomalyEffects.triggers(survival), "creative players don't");
        survival.setGameMode(GameType.SPECTATOR);
        h.assertFalse(AnomalyEffects.triggers(survival), "spectators don't");
        survival.setGameMode(GameType.SURVIVAL);
        h.assertFalse(AnomalyEffects.triggers(h.spawn(EntityTypes.ARMOR_STAND, new BlockPos(4, 2, 4))), "armor stands don't");
        h.succeed();
    }

    private static void boltSetsOff(GameTestHelper h) {
        AnomalyBlockEntity be = place(h, AnomalyKind.ACID);
        ServerLevel level = h.getLevel();
        BoltEntity bolt = new BoltEntity(AnomalyRegistries.BOLT_ENTITY.get(), level);
        Vec3 at = h.absoluteVec(Vec3.atCenterOf(CENTRE));
        bolt.setPos(at.x, at.y + 0.4, at.z);
        bolt.setItem(new ItemStack(AnomalyRegistries.BOLT.get()));
        level.addFreshEntity(bolt);
        h.succeedWhen(() -> h.assertTrue(be.state() != AnomalyState.IDLE, "a bolt in the trigger radius sets the anomaly off"));
    }

    private static void mobSetsOff(GameTestHelper h) {
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        AnomalyBlockEntity be = place(h, AnomalyKind.ELECTRIC);
        Zombie zombie = h.spawn(EntityTypes.ZOMBIE, CENTRE);
        zombie.setNoAi(true);
        // A helmet keeps the sun off, so only the discharge can hurt it.
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        float before = zombie.getHealth();
        h.succeedWhen(() -> {
            h.assertTrue(be.state() == AnomalyState.COOLDOWN, "the zombie set the anomaly off and it discharged");
            h.assertTrue(zombie.hasEffect(MobEffects.SLOWNESS), "the discharge stunned the zombie");
            h.assertTrue(zombie.getHealth() < before || !zombie.isAlive(), "the discharge hurt the zombie");
        });
    }

    /** Puts a fake player at the anomaly's centre and applies the discharge to them (fake players aren't in the level's entity list). */
    private static void zap(GameTestHelper h, Vec3 c, AnomalyKind kind, ServerPlayer p, double dx) {
        p.setPos(c.x + dx, c.y - 0.9, c.z);
        ServerLevel level = h.getLevel();
        AnomalyEffects.hit(level, c, def(kind), p, AnomalyEffects.damageMult(level), AnomalyEffects.damageSource(level, kind));
    }

    private static void dischargeEffects(GameTestHelper h) {
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        floor(h, 3);
        Vec3 c = h.absoluteVec(Vec3.atCenterOf(CENTRE));

        ServerPlayer p = player(h, "the_zone-anomaly-fire");
        zap(h, c, AnomalyKind.FIRE, p, 0);
        h.assertTrue(p.getHealth() < p.getMaxHealth(), "fire discharge hurts");
        h.assertTrue(p.getRemainingFireTicks() > 0, "fire discharge sets you alight");

        ServerPlayer e = player(h, "the_zone-anomaly-electric");
        zap(h, c, AnomalyKind.ELECTRIC, e, 0);
        h.assertTrue(e.hasEffect(MobEffects.SLOWNESS), "electric discharge stuns (slowness)");

        ServerPlayer a = player(h, "the_zone-anomaly-acid");
        a.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        zap(h, c, AnomalyKind.ACID, a, 0);
        h.assertTrue(a.hasEffect(MobEffects.POISON), "acid poisons");
        h.assertTrue(a.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() > 0, "acid eats armor");

        ServerPlayer g = player(h, "the_zone-anomaly-gravity");
        zap(h, c, AnomalyKind.GRAVITY, g, 0.5);
        h.assertTrue(g.getHealth() < g.getMaxHealth(), "gravity discharge crushes");
        h.assertTrue(g.getDeltaMovement().y > 0.3, "and throws you up");

        ServerPlayer far = player(h, "the_zone-anomaly-far");
        zap(h, c, AnomalyKind.ELECTRIC, far, 10);
        h.assertTrue(far.getHealth() == far.getMaxHealth(), "nothing happens outside the effect radius");

        // The real discharge finds mobs in the level.
        Zombie zombie = h.spawn(EntityTypes.ZOMBIE, CENTRE);
        zombie.setNoAi(true);
        float before = zombie.getHealth();
        AnomalyEffects.discharge(h.getLevel(), c, def(AnomalyKind.ELECTRIC));
        h.assertTrue(zombie.getHealth() < before, "discharge hurts mobs in range");
        h.succeed();
    }

    private static void gravityPull(GameTestHelper h) {
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        floor(h, 4);
        AnomalyDefinition d = def(AnomalyKind.GRAVITY);
        h.assertTrue(d.idleRadius() > 3, "gravity pull should reach 3 blocks");
        Zombie zombie = h.spawn(EntityTypes.ZOMBIE, CENTRE.offset(3, 0, 0));
        zombie.setNoAi(true);
        zombie.setDeltaMovement(Vec3.ZERO);
        AnomalyEffects.idleEffect(h.getLevel(), h.absoluteVec(Vec3.atCenterOf(CENTRE)), d);
        h.assertTrue(zombie.getDeltaMovement().x < 0, "the zombie is pulled towards the centre");

        // Players move on their client: repeated pulls must not pile up on the server's stale velocity.
        ServerPlayer p = player(h, "the_zone-anomaly-pull");
        Vec3 push = new Vec3(-0.05, 0, 0);
        for (int i = 0; i < 40; i++) {
            AnomalyEffects.pull(p, push);
        }
        double speed = p.getDeltaMovement().length();
        h.assertTrue(speed <= p.getKnownMovement().length() + push.length() + 1.0e-6, "the pull on a player doesn't build up, got " + speed);
        h.succeed();
    }

    private static void detector(GameTestHelper h) {
        place(h, AnomalyKind.ELECTRIC);
        ServerPlayer p = player(h, "the_zone-detector");
        Vec3 c = h.absoluteVec(Vec3.atCenterOf(CENTRE));
        p.setPos(c.x + 8, c.y - 0.5, c.z);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AnomalyRegistries.DETECTOR.get()));
        h.assertTrue(AnomalyService.holdsDetector(p), "detector in the off hand counts");
        h.succeedWhen(() -> {
            AnomalyIndex.Hit hit = AnomalyService.detectorReading(p);
            h.assertTrue(hit != null, "detector finds the anomaly 8 blocks away");
            h.assertTrue(hit.kind() == AnomalyKind.ELECTRIC, "detector reads the kind");
            h.assertTrue(Math.abs(hit.distance() - 8) < 1.0, "detector distance about 8, got " + hit.distance());
        });
    }

    private static void artifactGrowth(GameTestHelper h) {
        floor(h, 3);
        ServerLevel level = h.getLevel();
        Vec3 c = h.absoluteVec(Vec3.atCenterOf(CENTRE));
        AnomalyDefinition d = def(AnomalyKind.GRAVITY);
        ItemEntity grown = AnomalyEffects.spawnArtifact(level, c, d, level.getRandom());
        h.assertTrue(grown != null, "an artifact grows");
        h.assertTrue(ArtifactService.isArtifact(grown.getItem()), "what grew is an artifact");
        h.assertTrue(AnomalyEffects.artifactsNear(level, c, d) == 1, "the anomaly counts its artifact");
        grown.discard();
        h.succeed();
    }

    private static void fieldPlacement(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.setBlock(new BlockPos(0, 1, 0), Blocks.STONE);
        h.setBlock(new BlockPos(0, 2, 0), Blocks.AIR);
        h.assertTrue(AnomalyFieldFeature.canPlace(level, h.absolutePos(new BlockPos(0, 2, 0))), "air on stone is fine");
        h.setBlock(new BlockPos(2, 1, 0), Blocks.WATER);
        h.assertFalse(AnomalyFieldFeature.canPlace(level, h.absolutePos(new BlockPos(2, 2, 0))), "not on water");
        h.setBlock(new BlockPos(4, 1, 0), Blocks.STONE);
        h.setBlock(new BlockPos(4, 2, 0), Blocks.STONE);
        h.assertFalse(AnomalyFieldFeature.canPlace(level, h.absolutePos(new BlockPos(4, 2, 0))), "not inside a block");
        h.succeed();
    }

    private static void beltRules(GameTestHelper h) {
        ServerPlayer p = player(h, "the_zone-belt");
        ArtifactBeltMenu menu = new ArtifactBeltMenu(1, p.getInventory(), new BeltContainer(p), 3);
        h.assertTrue(menu.slots.get(0).mayPlace(artifact("mire_pearl")), "artifacts go on the belt");
        h.assertFalse(menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT)), "dirt doesn't");
        p.getInventory().setItem(0, artifact("spark_coil"));
        int hotbar0 = menu.slots.size() - 9;
        menu.quickMoveStack(p, hotbar0);
        h.assertTrue(ArtifactService.belt(p).get(0).is(AnomalyRegistries.ARTIFACTS.get("spark_coil").get()), "shift-click moves an artifact onto the belt");
        h.assertTrue(p.getInventory().getItem(0).isEmpty(), "and out of the inventory");
        // Using an artifact puts it on too.
        p.setItemInHand(InteractionHand.MAIN_HAND, artifact("quiet_cell"));
        h.assertTrue(ArtifactService.equipFromHand(p, InteractionHand.MAIN_HAND), "use to equip");
        h.assertTrue(ArtifactService.belt(p).worn().size() == 2, "two artifacts worn");
        h.succeed();
    }

    private static void artifactEffects(GameTestHelper h) {
        ServerPlayer p = player(h, "the_zone-artifact-effects");
        double baseCarry = MovementService.maxCarry(p);
        ArtifactEffect knot = ArtifactService.effect(artifact("lodestone_knot"));
        ArtifactService.belt(p).set(0, artifact("lodestone_knot"));
        h.assertTrue(Math.abs(MovementService.maxCarry(p) - baseCarry - knot.carryKg()) < 1e-3, "the knot adds carry weight");
        double maxHealth = p.getMaxHealth();
        ArtifactService.belt(p).set(1, artifact("feather_husk"));
        ArtifactService.tick(p);
        h.assertTrue(p.getMaxHealth() < maxHealth, "the husk lowers max health");
        h.assertTrue(p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) < 1.0, "the husk softens falls");
        // Meters: the mire pearl draws radiation out.
        ArtifactService.belt(p).set(2, artifact("mire_pearl"));
        p.getData(SurvivalRegistries.DATA).setRadiation(50f);
        ArtifactService.tick(p);
        h.assertTrue(p.getData(SurvivalRegistries.DATA).radiation() < 50f, "the pearl lowers radiation");
        // Taking them off removes the bonuses.
        for (int i = 0; i < 3; i++) {
            ArtifactService.belt(p).set(i, ItemStack.EMPTY);
        }
        ArtifactService.tick(p);
        h.assertTrue(Math.abs(p.getMaxHealth() - maxHealth) < 1e-3, "max health is back");
        h.assertTrue(Math.abs(MovementService.maxCarry(p) - baseCarry) < 1e-3, "carry weight is back");
        h.succeed();
    }

    private static void artifactResistance(GameTestHelper h) {
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        floor(h, 3);
        Vec3 c = h.absoluteVec(Vec3.atCenterOf(CENTRE));
        ServerPlayer bare = player(h, "the_zone-resist-bare");
        ServerPlayer worn = player(h, "the_zone-resist-worn");
        ArtifactService.belt(worn).set(0, artifact("ember_heart"));
        h.assertTrue(ArtifactService.resist(worn, AnomalyKind.FIRE) > 0, "the ember heart resists fire anomalies");
        zap(h, c, AnomalyKind.FIRE, bare, 0);
        zap(h, c, AnomalyKind.FIRE, worn, 0);
        float lostBare = bare.getMaxHealth() - bare.getHealth();
        float lostWorn = worn.getMaxHealth() - worn.getHealth();
        h.assertTrue(lostWorn < lostBare, "less damage with the ember heart: " + lostWorn + " vs " + lostBare);
        h.succeed();
    }

}
