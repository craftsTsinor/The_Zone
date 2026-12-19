package dev.craftstsinor.thezone.survival;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.difficulty.DifficultyLever;
import dev.craftstsinor.thezone.difficulty.DifficultyProfiles;
import dev.craftstsinor.thezone.difficulty.DifficultyService;
import dev.craftstsinor.thezone.movement.MovementService;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server side of the survival meters. Other systems change meters only through the static methods
 * here ({@link #addThirst}, {@link #addRadiation}...), never by touching {@link SurvivalData} directly.
 */
@EventBusSubscriber(modid = TheZone.MODID)
public final class SurvivalService {
    /** Vanilla food level we hold the player at: below 18 (no free regeneration) and above 6 (sprinting allowed). */
    public static final int PINNED_FOOD = 17;
    /** Vanilla food level while out of stamina: at 6 or less the client itself refuses to sprint. */
    public static final int EXHAUSTED_FOOD = 6;
    private static final Identifier FATIGUE_SLOW_ID = TheZone.id("fatigue_slowdown");
    private static final int SYNC_INTERVAL = 4;

    private SurvivalService() {
    }

    public static boolean enabled() {
        return ZoneConfig.SURVIVAL_ENABLED.get();
    }

    public static SurvivalData get(ServerPlayer player) {
        return player.getData(SurvivalRegistries.DATA);
    }

    /** Players the meters apply to: alive, in survival or adventure mode. */
    public static boolean applies(ServerPlayer player) {
        return enabled() && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    public static SurvivalTuning tuning(ServerPlayer player) {
        return SurvivalTuning.from(DifficultyService.profile(player.level().getServer()));
    }

    // ---- API for other systems ----

    public static void addThirst(ServerPlayer player, float amount) {
        SurvivalData d = get(player);
        d.setThirst(d.thirst() + amount);
    }

    public static void addHunger(ServerPlayer player, float amount) {
        SurvivalData d = get(player);
        d.setHunger(d.hunger() + amount);
    }

    public static void addFatigue(ServerPlayer player, float amount) {
        SurvivalData d = get(player);
        d.setFatigue(d.fatigue() + amount);
    }

    public static void addStamina(ServerPlayer player, float amount) {
        SurvivalData d = get(player);
        d.setStamina(d.stamina() + amount);
        if (amount < 0 && d.stamina() <= 0f) {
            d.setExhausted(true);
        }
    }

    /** Radiation from the world (zones, water, anomalies). Scaled by the difficulty's radiation rate. */
    public static void addRadiation(ServerPlayer player, float amount) {
        SurvivalData d = get(player);
        double mult = amount > 0 ? DifficultyService.value(player.level().getServer(), DifficultyLever.RADIATION_RATE_MULT) : 1.0;
        d.setRadiation((float) (d.radiation() + amount * mult));
    }

    /** Starts or worsens bleeding by the given number of levels. */
    public static void addBleeding(ServerPlayer player, int levels) {
        SurvivalData d = get(player);
        d.setBleeding(d.bleeding() + levels);
    }

    // ---- Tick ----

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!applies(player) || !DifficultyProfiles.isLoaded()) {
            removeSlowdown(player);
            SurvivalData d = get(player);
            // Tells the client HUD whether this server runs the Zone meters at all.
            d.setFlags(enabled() ? d.flags() | SurvivalData.FLAG_ACTIVE : 0);
            syncIfDirty(player, d);
            return;
        }
        tick(player);
    }

    /** One survival tick for a player. Public so GameTests can run it on a fake player. */
    public static void tick(ServerPlayer player) {
        SurvivalData d = get(player);
        SurvivalTuning t = tuning(player);
        double dx = player.getX() - d.lastX;
        double dz = player.getZ() - d.lastZ;
        d.lastX = player.getX();
        d.lastZ = player.getZ();
        boolean moving = dx * dx + dz * dz > 1.0e-4;
        boolean sprinting = player.isSprinting() && moving;
        boolean resting = player.isSleeping() || !moving;
        SurvivalRules.Damage damage = SurvivalRules.tick(d, t, new SurvivalRules.Activity(sprinting, moving, resting, MovementService.thirstMultiplier(player)));
        if (d.exhausted() && player.isSprinting()) {
            player.setSprinting(false);
        }
        pinVanillaFood(player, d);
        applySlowdown(player, SurvivalRules.fatigueSlowdown(d.fatigue(), t));
        applyDizziness(player, d, t);
        if (damage.any()) {
            ServerLevel level = player.level();
            hurt(player, level, damage.starvation(), player.damageSources().starve());
            hurt(player, level, damage.dehydration(), source(player, SurvivalRegistries.DEHYDRATION));
            hurt(player, level, damage.bleeding(), source(player, SurvivalRegistries.BLEEDING));
            hurt(player, level, damage.radiation(), source(player, SurvivalRegistries.RADIATION));
        }
        syncIfDirty(player, d);
    }

    private static DamageSource source(ServerPlayer player, ResourceKey<DamageType> key) {
        return player.damageSources().source(key);
    }

    private static void hurt(ServerPlayer player, ServerLevel level, float amount, DamageSource source) {
        if (amount > 0 && player.isAlive()) {
            player.hurtServer(level, source, amount);
        }
    }

    /**
     * Vanilla food is replaced by the Zone meters. Holding vanilla food at a fixed level switches off its
     * free health regeneration and its own hunger, and lets us block sprinting the vanilla way when out of stamina.
     */
    // Note: vanilla exhaustion (sprinting, jumping) can still drop the vanilla level to 16 during the same tick;
    // it is pinned back on the next tick. That costs an extra health packet now and then and has no effect.
    public static void pinVanillaFood(ServerPlayer player, SurvivalData d) {
        FoodData food = player.getFoodData();
        // Overloaded or leaning (movement) blocks sprinting the same way as running out of stamina.
        food.setFoodLevel(d.exhausted() || MovementService.sprintBlocked(player) ? EXHAUSTED_FOOD : PINNED_FOOD);
        food.setSaturation(0f);
    }

    private static void applySlowdown(ServerPlayer player, double slowdown) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (slowdown <= 0) {
            speed.removeModifier(FATIGUE_SLOW_ID);
        } else {
            AttributeModifier current = speed.getModifier(FATIGUE_SLOW_ID);
            if (current == null || Math.abs(current.amount() + slowdown) > 1e-3) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(FATIGUE_SLOW_ID, -slowdown, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    private static void removeSlowdown(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(FATIGUE_SLOW_ID);
        }
    }

    /** Severe dehydration makes you dizzy (vanilla nausea, without an effect icon). */
    private static void applyDizziness(ServerPlayer player, SurvivalData d, SurvivalTuning t) {
        int every = ZoneConfig.DIZZINESS_TICKS.get();
        if (every > 0 && d.thirst() < t.thirstStage2() && player.tickCount % every == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, every * 2 + 20, 0, true, false, false));
        }
    }

    private static void syncIfDirty(ServerPlayer player, SurvivalData d) {
        if (d.syncCooldown > 0) {
            d.syncCooldown--;
        }
        if (d.dirty && d.syncCooldown == 0) {
            d.dirty = false;
            d.syncCooldown = SYNC_INTERVAL;
            player.syncData(SurvivalRegistries.DATA);
        }
    }

    // ---- Events that change meters ----

    @SubscribeEvent
    static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && applies(player)) {
            addStamina(player, (float) -ZoneConfig.STAMINA_JUMP_COST.get());
        }
    }

    @SubscribeEvent
    static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && applies(player)) {
            addStamina(player, (float) -ZoneConfig.STAMINA_MELEE_COST.get());
        }
    }

    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !applies(player)) {
            return;
        }
        DamageSource src = event.getSource();
        boolean wound = src.getDirectEntity() instanceof Projectile
                || (src.getEntity() instanceof LivingEntity attacker && attacker != player && src.getDirectEntity() == attacker);
        if (wound && event.getHealthDamage() >= ZoneConfig.BLEED_MIN_DAMAGE.get()
                && player.getRandom().nextDouble() < ZoneConfig.BLEED_CHANCE.get()) {
            addBleeding(player, 1);
        }
    }

    /**
     * A full night's sleep resets fatigue. The game wakes sleepers "gently" (not forcefully) only when enough
     * players slept through; leaving the bed early is a forceful wake-up and doesn't count. This also works
     * when the daylight cycle is off, where no time skip happens.
     */
    @SubscribeEvent
    static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && enabled() && !event.wakeImmediately() && player.isSleepingLongEnough()) {
            get(player).setFatigue(0f);
        }
    }

    /**
     * Survival damage (bleeding, radiation, dehydration) must not eat or be eaten by the invulnerability window
     * of real hits: the types are tagged bypasses_cooldown, and here they leave no window behind.
     */
    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer && isSurvivalDamage(event.getSource())) {
            event.getContainer().setPostAttackInvulnerabilityTicks(0);
        }
    }

    public static boolean isSurvivalDamage(DamageSource source) {
        return source.is(SurvivalRegistries.DEHYDRATION) || source.is(SurvivalRegistries.BLEEDING) || source.is(SurvivalRegistries.RADIATION);
    }

    @SubscribeEvent
    static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && applies(player)) {
            consume(player, event.getItem());
        }
    }

    /** Applies what eating, drinking or using this stack does. Public for GameTests. */
    public static void consume(ServerPlayer player, ItemStack stack) {
        SurvivalData d = get(player);
        ConsumableEffect effect = Consumables.get(stack.getItem());
        if (effect != null && effect.waterPotionOnly()) {
            PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
            if (potion == null || !potion.is(Potions.WATER)) {
                effect = null;
            }
        }
        if (effect != null) {
            apply(player, d, effect);
        } else {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null) {
                d.setHunger((float) (d.hunger() + food.nutrition() * ZoneConfig.HUNGER_PER_VANILLA_NUTRITION.get()));
            }
        }
        // Vanilla eating just raised the vanilla food level; put it back so it can't regenerate health.
        pinVanillaFood(player, d);
        syncIfDirty(player, d);
    }

    static void apply(ServerPlayer player, SurvivalData d, ConsumableEffect e) {
        d.setHunger(d.hunger() + e.hunger());
        d.setThirst(d.thirst() + e.thirst());
        d.setFatigue(d.fatigue() + e.fatigue());
        d.setStamina(d.stamina() + e.stamina());
        if (e.radiation() != 0) {
            addRadiation(player, e.radiation());
        }
        if (e.heal() > 0) {
            player.heal(e.heal());
        }
        if (e.stopBleeding() > 0) {
            d.setBleeding(d.bleeding() - e.stopBleeding());
        }
        if (e.blurSeconds() > 0) {
            d.setBlurTicks(Math.max(d.blurTicks(), e.blurSeconds() * 20));
        }
        if (e.sicknessChance() > 0 && player.getRandom().nextFloat() < e.sicknessChance()) {
            // Sickness from dirty water: queasy and drained.
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, ZoneConfig.SICKNESS_TICKS.get(), 0));
            d.setHunger((float) (d.hunger() - ZoneConfig.SICKNESS_HUNGER.get()));
            d.setStamina((float) (d.stamina() - ZoneConfig.SICKNESS_STAMINA.get()));
        }
    }

    @SubscribeEvent
    static void onReload(AddServerReloadListenersEvent event) {
        event.addListener(Consumables.ID, new Consumables());
    }
}
