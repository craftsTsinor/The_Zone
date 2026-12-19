package dev.craftstsinor.thezone.config;

import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The single config file ({@code config/the_zone.toml}). One section per system, each with an
 * enable toggle where the system can be switched off, plus its tuning values. Gameplay balance
 * numbers do NOT live here: they live in the difficulty profiles (data/the_zone/difficulty/*.json).
 */
public final class ZoneConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // [difficulty]
    public static final ModConfigSpec.EnumValue<DifficultyLevel> DEFAULT_DIFFICULTY;
    public static final ModConfigSpec.BooleanValue ASK_DIFFICULTY_ON_FIRST_JOIN;
    public static final ModConfigSpec.LongValue DIFFICULTY_CHANGE_COOLDOWN_TICKS;
    public static final ModConfigSpec.BooleanValue DIFFICULTY_OPS_ONLY_ON_SERVERS;

    // [combat]
    public static final ModConfigSpec.DoubleValue COMBAT_ALERT_RADIUS;
    public static final ModConfigSpec.IntValue COMBAT_MEMORY_TICKS;

    // [survival]: base rates at Drifter. Hunger, thirst, fatigue and radiation gain are multiplied by the
    // active difficulty profile; the rest is technical tuning.
    public static final ModConfigSpec.BooleanValue SURVIVAL_ENABLED;
    public static final ModConfigSpec.DoubleValue HUNGER_EMPTY_DAYS;
    public static final ModConfigSpec.DoubleValue THIRST_EMPTY_DAYS;
    public static final ModConfigSpec.DoubleValue SPRINT_THIRST_MULT;
    public static final ModConfigSpec.DoubleValue FATIGUE_FULL_DAYS;
    public static final ModConfigSpec.DoubleValue SPRINT_FATIGUE_MULT;
    public static final ModConfigSpec.DoubleValue FATIGUE_HIGH;
    public static final ModConfigSpec.DoubleValue FATIGUE_BLUR;
    public static final ModConfigSpec.DoubleValue FATIGUE_SLOWDOWN;
    public static final ModConfigSpec.IntValue DIZZINESS_TICKS;
    public static final ModConfigSpec.IntValue SICKNESS_TICKS;
    public static final ModConfigSpec.DoubleValue SICKNESS_HUNGER;
    public static final ModConfigSpec.DoubleValue SICKNESS_STAMINA;
    public static final ModConfigSpec.DoubleValue FATIGUE_STAMINA_REGEN_MULT;
    public static final ModConfigSpec.DoubleValue STAMINA_SPRINT_DRAIN;
    public static final ModConfigSpec.DoubleValue STAMINA_JUMP_COST;
    public static final ModConfigSpec.DoubleValue STAMINA_MELEE_COST;
    public static final ModConfigSpec.DoubleValue STAMINA_REGEN_MOVING;
    public static final ModConfigSpec.DoubleValue STAMINA_REGEN_STILL;
    public static final ModConfigSpec.DoubleValue STAMINA_RECOVER_AT;
    public static final ModConfigSpec.DoubleValue THIRST_STAGE1;
    public static final ModConfigSpec.DoubleValue THIRST_STAGE2;
    public static final ModConfigSpec.DoubleValue DEHYDRATION_STAMINA_REGEN_MULT;
    public static final ModConfigSpec.IntValue STARVE_DAMAGE_INTERVAL;
    public static final ModConfigSpec.IntValue DEHYDRATION_DAMAGE_INTERVAL;
    public static final ModConfigSpec.DoubleValue BLEED_CHANCE;
    public static final ModConfigSpec.DoubleValue BLEED_MIN_DAMAGE;
    public static final ModConfigSpec.IntValue BLEED_INTERVAL;
    public static final ModConfigSpec.DoubleValue BLEED_DAMAGE;
    public static final ModConfigSpec.IntValue BLEED_CLOT_TICKS;
    public static final ModConfigSpec.DoubleValue RADIATION_DAMAGE_START;
    public static final ModConfigSpec.IntValue RADIATION_SLOW_INTERVAL;
    public static final ModConfigSpec.IntValue RADIATION_FAST_INTERVAL;
    public static final ModConfigSpec.DoubleValue HUNGER_PER_VANILLA_NUTRITION;

    // [movement]: realistic movement and carry weight. Fall damage scales with the difficulty profile; the rest is tuning.
    public static final ModConfigSpec.BooleanValue MOVEMENT_ENABLED;
    public static final ModConfigSpec.IntValue INERTIA_ACCEL_TICKS;
    public static final ModConfigSpec.IntValue INERTIA_DECEL_TICKS;
    public static final ModConfigSpec.DoubleValue INERTIA_LOAD_FACTOR;
    public static final ModConfigSpec.DoubleValue JUMP_STRENGTH_MULT;
    public static final ModConfigSpec.DoubleValue OVERLOAD_JUMP_MULT;
    public static final ModConfigSpec.DoubleValue SAFE_FALL_DISTANCE;
    public static final ModConfigSpec.DoubleValue LOAD_FALL_DAMAGE_EXTRA;
    public static final ModConfigSpec.BooleanValue DISABLE_AUTO_JUMP;
    public static final ModConfigSpec.DoubleValue CARRY_BASE_KG;
    public static final ModConfigSpec.DoubleValue CARRY_MAX_STRENGTH_KG;
    public static final ModConfigSpec.DoubleValue DEFAULT_ITEM_KG;
    public static final ModConfigSpec.DoubleValue DEFAULT_BLOCK_KG;
    public static final ModConfigSpec.DoubleValue LOAD_COMFORT;
    public static final ModConfigSpec.DoubleValue LOAD_HEAVY_SLOWDOWN;
    public static final ModConfigSpec.DoubleValue OVERLOAD_SLOWDOWN;
    public static final ModConfigSpec.DoubleValue OVERLOAD_MAX_SLOWDOWN;
    public static final ModConfigSpec.DoubleValue OVERLOAD_LIMIT;
    public static final ModConfigSpec.DoubleValue HEAVY_THIRST_MULT;
    public static final ModConfigSpec.BooleanValue LEAN_ENABLED;
    public static final ModConfigSpec.DoubleValue LEAN_DISTANCE;
    public static final ModConfigSpec.DoubleValue LEAN_ANGLE;
    public static final ModConfigSpec.IntValue LEAN_TICKS;
    public static final ModConfigSpec.DoubleValue LEAN_SLOWDOWN;
    public static final ModConfigSpec.BooleanValue FOOTSTEPS_ENABLED;
    public static final ModConfigSpec.DoubleValue FOOTSTEP_VOLUME;
    public static final ModConfigSpec.DoubleValue FOOTSTEP_CROUCH;
    public static final ModConfigSpec.DoubleValue FOOTSTEP_SPRINT;
    public static final ModConfigSpec.DoubleValue FOOTSTEP_LOAD_NOISE;

    // [anomalies]: anomalies, detector, bolts and artifacts. Anomaly damage and artifact growth scale with the difficulty profile.
    public static final ModConfigSpec.BooleanValue ANOMALIES_ENABLED;
    public static final ModConfigSpec.BooleanValue ANOMALIES_GENERATE;
    public static final ModConfigSpec.DoubleValue DETECTOR_RANGE;
    public static final ModConfigSpec.IntValue DETECTOR_UPDATE_TICKS;
    public static final ModConfigSpec.IntValue DETECTOR_FASTEST_BEEP;
    public static final ModConfigSpec.IntValue DETECTOR_SLOWEST_BEEP;
    public static final ModConfigSpec.IntValue BELT_SLOTS;
    public static final ModConfigSpec.DoubleValue ARTIFACT_RATE_MULT;

    // [hud]
    public static final ModConfigSpec.BooleanValue HUD_ENABLED;
    public static final ModConfigSpec.BooleanValue HUD_COMPASS;
    public static final ModConfigSpec.BooleanValue HUD_SHOW_NUMBERS;
    public static final ModConfigSpec.BooleanValue HUD_SCREEN_EFFECTS;
    public static final ModConfigSpec.BooleanValue HUD_BLUR;
    public static final ModConfigSpec.DoubleValue HUD_LOW_HEALTH;

    // [client]
    public static final ModConfigSpec.BooleanValue SHOW_PAUSE_MENU_DIFFICULTY_BUTTON;
    public static final ModConfigSpec.DoubleValue HEAD_BOB;
    public static final ModConfigSpec.BooleanValue ANOMALY_HAZE;

    static {
        BUILDER.push("difficulty");
        DEFAULT_DIFFICULTY = BUILDER
                .comment("Difficulty used for new worlds until a player chooses one (and on dedicated servers if nobody chooses).")
                .translation("the_zone.config.difficulty.default")
                .defineEnum("default", DifficultyLevel.DRIFTER);
        ASK_DIFFICULTY_ON_FIRST_JOIN = BUILDER
                .comment("Open the difficulty choice screen the first time the world owner (or an operator) joins a new world.")
                .translation("the_zone.config.difficulty.ask_on_first_join")
                .define("askOnFirstJoin", true);
        DIFFICULTY_CHANGE_COOLDOWN_TICKS = BUILDER
                .comment("Ticks between two difficulty changes. 24000 = one in-game day.")
                .translation("the_zone.config.difficulty.cooldown")
                .defineInRange("changeCooldownTicks", 24000L, 0L, 24000L * 30);
        DIFFICULTY_OPS_ONLY_ON_SERVERS = BUILDER
                .comment("On multiplayer servers, only operators may change the difficulty. In single player the world owner always can.")
                .translation("the_zone.config.difficulty.ops_only")
                .define("opsOnlyOnServers", true);
        BUILDER.pop();

        BUILDER.push("combat");
        COMBAT_ALERT_RADIUS = BUILDER
                .comment("A player counts as 'in combat' while any hostile within this many blocks is targeting them.")
                .translation("the_zone.config.combat.alert_radius")
                .defineInRange("alertRadius", 48.0, 4.0, 256.0);
        COMBAT_MEMORY_TICKS = BUILDER
                .comment("A player also counts as 'in combat' for this many ticks after taking damage from a living attacker.")
                .translation("the_zone.config.combat.memory_ticks")
                .defineInRange("memoryTicks", 200, 0, 20 * 60 * 5);
        BUILDER.pop();

        BUILDER.push("survival");
        SURVIVAL_ENABLED = BUILDER
                .comment("Turn the Zone survival meters on (stamina, fatigue, hunger, thirst, bleeding, radiation; vanilla food and its free health regeneration are replaced).")
                .translation("the_zone.config.survival.enabled")
                .define("enabled", true);
        HUNGER_EMPTY_DAYS = BUILDER
                .comment("In-game days for a full stomach to empty at Drifter (the difficulty profile multiplies the rate).")
                .translation("the_zone.config.survival.hunger_days")
                .defineInRange("hungerEmptyDays", 2.0, 0.1, 30.0);
        THIRST_EMPTY_DAYS = BUILDER
                .comment("In-game days for full thirst to empty at Drifter. Keep it shorter than hunger: thirst drops faster.")
                .translation("the_zone.config.survival.thirst_days")
                .defineInRange("thirstEmptyDays", 1.25, 0.1, 30.0);
        SPRINT_THIRST_MULT = BUILDER
                .comment("Thirst drops this many times faster while sprinting.")
                .translation("the_zone.config.survival.sprint_thirst")
                .defineInRange("sprintThirstMult", 2.5, 1.0, 10.0);
        FATIGUE_FULL_DAYS = BUILDER
                .comment("In-game days awake for fatigue to go from 0 to full at Drifter.")
                .translation("the_zone.config.survival.fatigue_days")
                .defineInRange("fatigueFullDays", 2.0, 0.1, 30.0);
        SPRINT_FATIGUE_MULT = BUILDER
                .comment("Fatigue builds this many times faster while sprinting.")
                .translation("the_zone.config.survival.sprint_fatigue")
                .defineInRange("sprintFatigueMult", 2.0, 1.0, 10.0);
        FATIGUE_HIGH = BUILDER
                .comment("Fatigue (0-100) from which you move slower, recover stamina slower and your vision darkens.")
                .translation("the_zone.config.survival.fatigue_high")
                .defineInRange("fatigueHigh", 70.0, 1.0, 100.0);
        FATIGUE_BLUR = BUILDER
                .comment("Fatigue (0-100) from which your vision blurs.")
                .translation("the_zone.config.survival.fatigue_blur")
                .defineInRange("fatigueBlur", 90.0, 1.0, 100.0);
        FATIGUE_SLOWDOWN = BUILDER
                .comment("Movement speed lost at full fatigue (0.2 = 20% slower). Starts at the high-fatigue mark.")
                .translation("the_zone.config.survival.fatigue_slowdown")
                .defineInRange("fatigueSlowdown", 0.2, 0.0, 0.9);
        FATIGUE_STAMINA_REGEN_MULT = BUILDER
                .comment("Stamina regeneration multiplier while fatigue is high.")
                .translation("the_zone.config.survival.fatigue_regen")
                .defineInRange("fatigueStaminaRegenMult", 0.6, 0.0, 1.0);
        STAMINA_SPRINT_DRAIN = BUILDER
                .comment("Stamina (0-100) lost per tick of sprinting.")
                .translation("the_zone.config.survival.stamina_sprint")
                .defineInRange("staminaSprintDrain", 0.4, 0.0, 10.0);
        STAMINA_JUMP_COST = BUILDER
                .comment("Stamina lost per jump.")
                .translation("the_zone.config.survival.stamina_jump")
                .defineInRange("staminaJumpCost", 5.0, 0.0, 100.0);
        STAMINA_MELEE_COST = BUILDER
                .comment("Stamina lost per melee attack.")
                .translation("the_zone.config.survival.stamina_melee")
                .defineInRange("staminaMeleeCost", 4.0, 0.0, 100.0);
        STAMINA_REGEN_MOVING = BUILDER
                .comment("Stamina regained per tick while walking (not sprinting).")
                .translation("the_zone.config.survival.stamina_regen_moving")
                .defineInRange("staminaRegenMoving", 0.35, 0.0, 10.0);
        STAMINA_REGEN_STILL = BUILDER
                .comment("Stamina regained per tick while standing still, crouching or sleeping.")
                .translation("the_zone.config.survival.stamina_regen_still")
                .defineInRange("staminaRegenStill", 0.7, 0.0, 10.0);
        STAMINA_RECOVER_AT = BUILDER
                .comment("After running out of stamina, you can sprint again once it is back to this level.")
                .translation("the_zone.config.survival.stamina_recover")
                .defineInRange("staminaRecoverAt", 30.0, 0.0, 100.0);
        THIRST_STAGE1 = BUILDER
                .comment("Thirst (0-100) below which you are dehydrated: slower stamina regeneration.")
                .translation("the_zone.config.survival.thirst_stage1")
                .defineInRange("thirstStage1", 25.0, 0.0, 100.0);
        THIRST_STAGE2 = BUILDER
                .comment("Thirst below which dehydration also blurs your vision and makes you dizzy.")
                .translation("the_zone.config.survival.thirst_stage2")
                .defineInRange("thirstStage2", 10.0, 0.0, 100.0);
        DEHYDRATION_STAMINA_REGEN_MULT = BUILDER
                .comment("Stamina regeneration multiplier while dehydrated.")
                .translation("the_zone.config.survival.dehydration_regen")
                .defineInRange("dehydrationStaminaRegenMult", 0.5, 0.0, 1.0);
        DIZZINESS_TICKS = BUILDER
                .comment("While severely dehydrated, dizziness (nausea) is renewed every this many ticks. 0 = no dizziness.")
                .translation("the_zone.config.survival.dizziness")
                .defineInRange("dizzinessTicks", 40, 0, 24000);
        SICKNESS_TICKS = BUILDER
                .comment("How long sickness from dirty water makes you queasy (ticks).")
                .translation("the_zone.config.survival.sickness_ticks")
                .defineInRange("sicknessTicks", 200, 0, 24000);
        SICKNESS_HUNGER = BUILDER
                .comment("Hunger lost when dirty water makes you sick.")
                .translation("the_zone.config.survival.sickness_hunger")
                .defineInRange("sicknessHunger", 10.0, 0.0, 100.0);
        SICKNESS_STAMINA = BUILDER
                .comment("Stamina lost when dirty water makes you sick.")
                .translation("the_zone.config.survival.sickness_stamina")
                .defineInRange("sicknessStamina", 30.0, 0.0, 100.0);
        STARVE_DAMAGE_INTERVAL = BUILDER
                .comment("Ticks between 1 point (half a heart) of damage while starving (hunger at 0).")
                .translation("the_zone.config.survival.starve_interval")
                .defineInRange("starveDamageInterval", 80, 1, 24000);
        DEHYDRATION_DAMAGE_INTERVAL = BUILDER
                .comment("Ticks between 1 point of damage while fully dehydrated (thirst at 0).")
                .translation("the_zone.config.survival.dehydration_interval")
                .defineInRange("dehydrationDamageInterval", 60, 1, 24000);
        BLEED_CHANCE = BUILDER
                .comment("Chance (0-1) that a hit from a creature or projectile starts or worsens bleeding.")
                .translation("the_zone.config.survival.bleed_chance")
                .defineInRange("bleedChance", 0.35, 0.0, 1.0);
        BLEED_MIN_DAMAGE = BUILDER
                .comment("Hits weaker than this (health points) never cause bleeding.")
                .translation("the_zone.config.survival.bleed_min_damage")
                .defineInRange("bleedMinDamage", 2.0, 0.0, 100.0);
        BLEED_INTERVAL = BUILDER
                .comment("Ticks between bleeding damage at bleeding level 1. Level 2 bleeds twice as often, level 3 three times.")
                .translation("the_zone.config.survival.bleed_interval")
                .defineInRange("bleedInterval", 100, 1, 24000);
        BLEED_DAMAGE = BUILDER
                .comment("Health lost each time you bleed.")
                .translation("the_zone.config.survival.bleed_damage")
                .defineInRange("bleedDamage", 1.0, 0.0, 20.0);
        BLEED_CLOT_TICKS = BUILDER
                .comment("Light bleeding (level 1) stops by itself after this many ticks. 0 = only bandages stop it.")
                .translation("the_zone.config.survival.bleed_clot")
                .defineInRange("bleedClotTicks", 1200, 0, 24000 * 10);
        RADIATION_DAMAGE_START = BUILDER
                .comment("Radiation (0-100) from which it starts to hurt. Damage gets faster as radiation rises.")
                .translation("the_zone.config.survival.radiation_start")
                .defineInRange("radiationDamageStart", 25.0, 0.0, 100.0);
        RADIATION_SLOW_INTERVAL = BUILDER
                .comment("Ticks between radiation damage just above the start level.")
                .translation("the_zone.config.survival.radiation_slow")
                .defineInRange("radiationSlowInterval", 200, 1, 24000);
        RADIATION_FAST_INTERVAL = BUILDER
                .comment("Ticks between radiation damage at full radiation.")
                .translation("the_zone.config.survival.radiation_fast")
                .defineInRange("radiationFastInterval", 20, 1, 24000);
        HUNGER_PER_VANILLA_NUTRITION = BUILDER
                .comment("Hunger (0-100) restored per nutrition point of ordinary Minecraft food.")
                .translation("the_zone.config.survival.vanilla_nutrition")
                .defineInRange("hungerPerVanillaNutrition", 5.0, 0.0, 50.0);
        BUILDER.pop();

        BUILDER.push("movement");
        MOVEMENT_ENABLED = BUILDER
                .comment("Turn realistic movement on: inertia, lower jump, heavier falls, carry weight, leaning, Zone footsteps, no auto-jump.")
                .translation("the_zone.config.movement.enabled")
                .define("enabled", true);
        INERTIA_ACCEL_TICKS = BUILDER
                .comment("Ticks to reach full walking speed from a standstill (with an empty pack). 0 = no inertia.")
                .translation("the_zone.config.movement.accel_ticks")
                .defineInRange("inertiaAccelTicks", 6, 0, 40);
        INERTIA_DECEL_TICKS = BUILDER
                .comment("Ticks to come to a stop after letting go of the movement keys. 0 = instant stop.")
                .translation("the_zone.config.movement.decel_ticks")
                .defineInRange("inertiaDecelTicks", 4, 0, 40);
        INERTIA_LOAD_FACTOR = BUILDER
                .comment("How much a full pack slows acceleration: ticks are multiplied by 1 + this x load (load 1 = at max carry weight).")
                .translation("the_zone.config.movement.load_inertia")
                .defineInRange("inertiaLoadFactor", 1.0, 0.0, 5.0);
        JUMP_STRENGTH_MULT = BUILDER
                .comment("Jump strength multiplier. 0.9 is about 1.05 blocks high (vanilla 1.25), so you can still climb one block.")
                .translation("the_zone.config.movement.jump")
                .defineInRange("jumpStrengthMult", 0.9, 0.5, 1.5);
        OVERLOAD_JUMP_MULT = BUILDER
                .comment("Extra jump multiplier while overloaded. 0.84 with the default jump is about 0.76 blocks: slabs yes, full blocks no.")
                .translation("the_zone.config.movement.overload_jump")
                .defineInRange("overloadJumpMult", 0.84, 0.0, 1.0);
        SAFE_FALL_DISTANCE = BUILDER
                .comment("Blocks you can fall without damage (vanilla 3). Fall damage itself is multiplied by the difficulty profile.")
                .translation("the_zone.config.movement.safe_fall")
                .defineInRange("safeFallDistance", 2.5, 0.0, 10.0);
        LOAD_FALL_DAMAGE_EXTRA = BUILDER
                .comment("Extra fall damage from your load: x (1 + this x load above the comfortable level).")
                .translation("the_zone.config.movement.load_fall")
                .defineInRange("loadFallDamageExtra", 0.5, 0.0, 5.0);
        DISABLE_AUTO_JUMP = BUILDER
                .comment("Switch off vanilla auto-jump for everyone on this server (the client option is ignored while playing here).")
                .translation("the_zone.config.movement.no_auto_jump")
                .define("disableAutoJump", true);
        CARRY_BASE_KG = BUILDER
                .comment("Max carry weight (kg) at Strength level 0.")
                .translation("the_zone.config.movement.carry_base")
                .defineInRange("carryBaseKg", 30.0, 1.0, 1000.0);
        CARRY_MAX_STRENGTH_KG = BUILDER
                .comment("Max carry weight (kg) at Strength level 10. Levels in between are linear.")
                .translation("the_zone.config.movement.carry_max")
                .defineInRange("carryMaxStrengthKg", 60.0, 1.0, 1000.0);
        DEFAULT_ITEM_KG = BUILDER
                .comment("Weight (kg) of one item that has no entry in data/*/data_maps/item/weight.json.")
                .translation("the_zone.config.movement.default_item")
                .defineInRange("defaultItemKg", 0.1, 0.0, 100.0);
        DEFAULT_BLOCK_KG = BUILDER
                .comment("Weight (kg) of one placeable block item that has no entry in the weight data map.")
                .translation("the_zone.config.movement.default_block")
                .defineInRange("defaultBlockKg", 0.4, 0.0, 100.0);
        LOAD_COMFORT = BUILDER
                .comment("Load (fraction of max carry weight) you carry without any penalty.")
                .translation("the_zone.config.movement.comfort")
                .defineInRange("loadComfort", 0.5, 0.0, 1.0);
        LOAD_HEAVY_SLOWDOWN = BUILDER
                .comment("Speed lost when the load reaches max carry weight (0.15 = 15% slower), growing from the comfortable level.")
                .translation("the_zone.config.movement.heavy_slowdown")
                .defineInRange("heavySlowdown", 0.15, 0.0, 0.9);
        OVERLOAD_SLOWDOWN = BUILDER
                .comment("Speed lost as soon as you are overloaded (above max carry weight). No sprinting while overloaded.")
                .translation("the_zone.config.movement.overload_slowdown")
                .defineInRange("overloadSlowdown", 0.35, 0.0, 0.95);
        OVERLOAD_MAX_SLOWDOWN = BUILDER
                .comment("Speed lost at the overload limit and above.")
                .translation("the_zone.config.movement.overload_max")
                .defineInRange("overloadMaxSlowdown", 0.8, 0.0, 0.95);
        OVERLOAD_LIMIT = BUILDER
                .comment("Load (x max carry weight) at which the overload slowdown is at its maximum.")
                .translation("the_zone.config.movement.overload_limit")
                .defineInRange("overloadLimit", 1.5, 1.01, 5.0);
        HEAVY_THIRST_MULT = BUILDER
                .comment("Thirst drops this many times faster while your load is above the comfortable level.")
                .translation("the_zone.config.movement.heavy_thirst")
                .defineInRange("heavyThirstMult", 1.5, 1.0, 10.0);
        LEAN_ENABLED = BUILDER
                .comment("Allow leaning left and right around corners.")
                .translation("the_zone.config.movement.lean")
                .define("lean", true);
        LEAN_DISTANCE = BUILDER
                .comment("How far (blocks) your head moves sideways at full lean. Walls stop it earlier.")
                .translation("the_zone.config.movement.lean_distance")
                .defineInRange("leanDistance", 0.55, 0.0, 1.0);
        LEAN_ANGLE = BUILDER
                .comment("Camera tilt (degrees) at full lean.")
                .translation("the_zone.config.movement.lean_angle")
                .defineInRange("leanAngle", 12.0, 0.0, 30.0);
        LEAN_TICKS = BUILDER
                .comment("Ticks to go from upright to full lean.")
                .translation("the_zone.config.movement.lean_ticks")
                .defineInRange("leanTicks", 5, 1, 40);
        LEAN_SLOWDOWN = BUILDER
                .comment("Speed lost while leaning. You can't sprint while leaning.")
                .translation("the_zone.config.movement.lean_slowdown")
                .defineInRange("leanSlowdown", 0.3, 0.0, 0.95);
        FOOTSTEPS_ENABLED = BUILDER
                .comment("Players make Zone footstep sounds per surface (data/*/data_maps/block/footstep_surface.json) instead of vanilla steps.")
                .translation("the_zone.config.movement.footsteps")
                .define("footsteps", true);
        FOOTSTEP_VOLUME = BUILDER
                .comment("Volume of Zone footsteps when walking.")
                .translation("the_zone.config.movement.footstep_volume")
                .defineInRange("footstepVolume", 0.3, 0.0, 2.0);
        FOOTSTEP_CROUCH = BUILDER
                .comment("Footstep volume multiplier while crouching.")
                .translation("the_zone.config.movement.footstep_crouch")
                .defineInRange("footstepCrouchMult", 0.3, 0.0, 2.0);
        FOOTSTEP_SPRINT = BUILDER
                .comment("Footstep volume multiplier while sprinting.")
                .translation("the_zone.config.movement.footstep_sprint")
                .defineInRange("footstepSprintMult", 1.6, 0.0, 4.0);
        FOOTSTEP_LOAD_NOISE = BUILDER
                .comment("Heavier loads are louder: volume x (1 + this x load).")
                .translation("the_zone.config.movement.footstep_load")
                .defineInRange("footstepLoadNoise", 0.5, 0.0, 4.0);
        BUILDER.pop();

        BUILDER.push("anomalies");
        ANOMALIES_ENABLED = BUILDER
                .comment("Turn anomalies on: they hurt, pull and grow artifacts, and worn artifacts work. Off = anomalies are harmless and artifacts do nothing.")
                .translation("the_zone.config.anomalies.enabled")
                .define("enabled", true);
        ANOMALIES_GENERATE = BUILDER
                .comment("Generate small anomaly fields in new chunks of the overworld (the Zone dimension arrives in phase 4).")
                .translation("the_zone.config.anomalies.generate")
                .define("generate", true);
        DETECTOR_RANGE = BUILDER
                .comment("How far the anomaly detector picks up an anomaly, in blocks.")
                .translation("the_zone.config.anomalies.detector_range")
                .defineInRange("detectorRange", 20.0, 2.0, 64.0);
        DETECTOR_UPDATE_TICKS = BUILDER
                .comment("How often the server sends a held detector's reading, in ticks.")
                .translation("the_zone.config.anomalies.detector_update")
                .defineInRange("detectorUpdateTicks", 5, 1, 40);
        DETECTOR_FASTEST_BEEP = BUILDER
                .comment("Ticks between detector beeps right on top of an anomaly. Read on the client.")
                .translation("the_zone.config.anomalies.fastest_beep")
                .defineInRange("detectorFastestBeep", 2, 1, 20);
        DETECTOR_SLOWEST_BEEP = BUILDER
                .comment("Ticks between detector beeps at the edge of its range. Read on the client.")
                .translation("the_zone.config.anomalies.slowest_beep")
                .defineInRange("detectorSlowestBeep", 30, 2, 100);
        BELT_SLOTS = BUILDER
                .comment("Usable artifact belt slots (1-5).")
                .translation("the_zone.config.anomalies.belt_slots")
                .defineInRange("beltSlots", 3, 1, 5);
        ARTIFACT_RATE_MULT = BUILDER
                .comment("Multiplies how fast anomalies grow artifacts (on top of the difficulty's artifact_spawn_mult). 0 = never.")
                .translation("the_zone.config.anomalies.artifact_rate")
                .defineInRange("artifactRateMult", 1.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("hud");
        HUD_ENABLED = BUILDER
                .comment("Use the Zone HUD instead of vanilla hearts, hunger, armor and hotbar. Read on the client.")
                .translation("the_zone.config.hud.enabled")
                .define("enabled", true);
        HUD_COMPASS = BUILDER
                .comment("Show the compass strip at the top of the screen.")
                .translation("the_zone.config.hud.compass")
                .define("compass", true);
        HUD_SHOW_NUMBERS = BUILDER
                .comment("Show numbers next to the health and stamina bars.")
                .translation("the_zone.config.hud.numbers")
                .define("showNumbers", false);
        HUD_SCREEN_EFFECTS = BUILDER
                .comment("Screen effects: damage flash, radiation static, low-health pulse, fatigue and dehydration vignette.")
                .translation("the_zone.config.hud.effects")
                .define("screenEffects", true);
        HUD_BLUR = BUILDER
                .comment("Blur the world when dehydrated, exhausted or drunk. Uses the game's menu blur strength setting.")
                .translation("the_zone.config.hud.blur")
                .define("blur", true);
        HUD_LOW_HEALTH = BUILDER
                .comment("Health fraction (0-1) below which the low-health pulse starts.")
                .translation("the_zone.config.hud.low_health")
                .defineInRange("lowHealth", 0.3, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("client");
        SHOW_PAUSE_MENU_DIFFICULTY_BUTTON = BUILDER
                .comment("Show the Zone difficulty button in the pause menu.")
                .translation("the_zone.config.client.pause_button")
                .define("pauseMenuDifficultyButton", true);
        HEAD_BOB = BUILDER
                .comment("Strength of the Zone head bob while walking (0 = off, 1 = normal, 2 = strong). Works on top of vanilla view bobbing.")
                .translation("the_zone.config.client.head_bob")
                .defineInRange("headBob", 1.0, 0.0, 2.0);
        ANOMALY_HAZE = BUILDER
                .comment("Shimmering haze at the edges of the screen when you stand close to an anomaly.")
                .translation("the_zone.config.client.anomaly_haze")
                .define("anomalyHaze", true);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static final String FILE_NAME = "the_zone.toml";

    private ZoneConfig() {
    }
}
