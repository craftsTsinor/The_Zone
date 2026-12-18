package dev.craftstsinor.rift.config;

import dev.craftstsinor.rift.difficulty.DifficultyLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The single Rift config file ({@code config/rift.toml}). One section per system, each with an
 * enable toggle where the system can be switched off, plus its tuning values. Gameplay balance
 * numbers do NOT live here: they live in the difficulty profiles (data/rift/difficulty/*.json).
 */
public final class RiftConfig {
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

    // [hud]
    public static final ModConfigSpec.BooleanValue HUD_ENABLED;
    public static final ModConfigSpec.BooleanValue HUD_COMPASS;
    public static final ModConfigSpec.BooleanValue HUD_SHOW_NUMBERS;
    public static final ModConfigSpec.BooleanValue HUD_SCREEN_EFFECTS;
    public static final ModConfigSpec.BooleanValue HUD_BLUR;
    public static final ModConfigSpec.DoubleValue HUD_LOW_HEALTH;

    // [client]
    public static final ModConfigSpec.BooleanValue SHOW_PAUSE_MENU_DIFFICULTY_BUTTON;

    static {
        BUILDER.push("difficulty");
        DEFAULT_DIFFICULTY = BUILDER
                .comment("Difficulty used for new worlds until a player chooses one (and on dedicated servers if nobody chooses).")
                .translation("rift.config.difficulty.default")
                .defineEnum("default", DifficultyLevel.DRIFTER);
        ASK_DIFFICULTY_ON_FIRST_JOIN = BUILDER
                .comment("Open the difficulty choice screen the first time the world owner (or an operator) joins a new world.")
                .translation("rift.config.difficulty.ask_on_first_join")
                .define("askOnFirstJoin", true);
        DIFFICULTY_CHANGE_COOLDOWN_TICKS = BUILDER
                .comment("Ticks between two difficulty changes. 24000 = one in-game day.")
                .translation("rift.config.difficulty.cooldown")
                .defineInRange("changeCooldownTicks", 24000L, 0L, 24000L * 30);
        DIFFICULTY_OPS_ONLY_ON_SERVERS = BUILDER
                .comment("On multiplayer servers, only operators may change the difficulty. In single player the world owner always can.")
                .translation("rift.config.difficulty.ops_only")
                .define("opsOnlyOnServers", true);
        BUILDER.pop();

        BUILDER.push("combat");
        COMBAT_ALERT_RADIUS = BUILDER
                .comment("A player counts as 'in combat' while any hostile within this many blocks is targeting them.")
                .translation("rift.config.combat.alert_radius")
                .defineInRange("alertRadius", 48.0, 4.0, 256.0);
        COMBAT_MEMORY_TICKS = BUILDER
                .comment("A player also counts as 'in combat' for this many ticks after taking damage from a living attacker.")
                .translation("rift.config.combat.memory_ticks")
                .defineInRange("memoryTicks", 200, 0, 20 * 60 * 5);
        BUILDER.pop();

        BUILDER.push("survival");
        SURVIVAL_ENABLED = BUILDER
                .comment("Turn the Rift survival meters on (stamina, fatigue, hunger, thirst, bleeding, radiation; vanilla food and its free health regeneration are replaced).")
                .translation("rift.config.survival.enabled")
                .define("enabled", true);
        HUNGER_EMPTY_DAYS = BUILDER
                .comment("In-game days for a full stomach to empty at Drifter (the difficulty profile multiplies the rate).")
                .translation("rift.config.survival.hunger_days")
                .defineInRange("hungerEmptyDays", 2.0, 0.1, 30.0);
        THIRST_EMPTY_DAYS = BUILDER
                .comment("In-game days for full thirst to empty at Drifter. Keep it shorter than hunger: thirst drops faster.")
                .translation("rift.config.survival.thirst_days")
                .defineInRange("thirstEmptyDays", 1.25, 0.1, 30.0);
        SPRINT_THIRST_MULT = BUILDER
                .comment("Thirst drops this many times faster while sprinting.")
                .translation("rift.config.survival.sprint_thirst")
                .defineInRange("sprintThirstMult", 2.5, 1.0, 10.0);
        FATIGUE_FULL_DAYS = BUILDER
                .comment("In-game days awake for fatigue to go from 0 to full at Drifter.")
                .translation("rift.config.survival.fatigue_days")
                .defineInRange("fatigueFullDays", 2.0, 0.1, 30.0);
        SPRINT_FATIGUE_MULT = BUILDER
                .comment("Fatigue builds this many times faster while sprinting.")
                .translation("rift.config.survival.sprint_fatigue")
                .defineInRange("sprintFatigueMult", 2.0, 1.0, 10.0);
        FATIGUE_HIGH = BUILDER
                .comment("Fatigue (0-100) from which you move slower, recover stamina slower and your vision darkens.")
                .translation("rift.config.survival.fatigue_high")
                .defineInRange("fatigueHigh", 70.0, 1.0, 100.0);
        FATIGUE_BLUR = BUILDER
                .comment("Fatigue (0-100) from which your vision blurs.")
                .translation("rift.config.survival.fatigue_blur")
                .defineInRange("fatigueBlur", 90.0, 1.0, 100.0);
        FATIGUE_SLOWDOWN = BUILDER
                .comment("Movement speed lost at full fatigue (0.2 = 20% slower). Starts at the high-fatigue mark.")
                .translation("rift.config.survival.fatigue_slowdown")
                .defineInRange("fatigueSlowdown", 0.2, 0.0, 0.9);
        FATIGUE_STAMINA_REGEN_MULT = BUILDER
                .comment("Stamina regeneration multiplier while fatigue is high.")
                .translation("rift.config.survival.fatigue_regen")
                .defineInRange("fatigueStaminaRegenMult", 0.6, 0.0, 1.0);
        STAMINA_SPRINT_DRAIN = BUILDER
                .comment("Stamina (0-100) lost per tick of sprinting.")
                .translation("rift.config.survival.stamina_sprint")
                .defineInRange("staminaSprintDrain", 0.4, 0.0, 10.0);
        STAMINA_JUMP_COST = BUILDER
                .comment("Stamina lost per jump.")
                .translation("rift.config.survival.stamina_jump")
                .defineInRange("staminaJumpCost", 5.0, 0.0, 100.0);
        STAMINA_MELEE_COST = BUILDER
                .comment("Stamina lost per melee attack.")
                .translation("rift.config.survival.stamina_melee")
                .defineInRange("staminaMeleeCost", 4.0, 0.0, 100.0);
        STAMINA_REGEN_MOVING = BUILDER
                .comment("Stamina regained per tick while walking (not sprinting).")
                .translation("rift.config.survival.stamina_regen_moving")
                .defineInRange("staminaRegenMoving", 0.35, 0.0, 10.0);
        STAMINA_REGEN_STILL = BUILDER
                .comment("Stamina regained per tick while standing still, crouching or sleeping.")
                .translation("rift.config.survival.stamina_regen_still")
                .defineInRange("staminaRegenStill", 0.7, 0.0, 10.0);
        STAMINA_RECOVER_AT = BUILDER
                .comment("After running out of stamina, you can sprint again once it is back to this level.")
                .translation("rift.config.survival.stamina_recover")
                .defineInRange("staminaRecoverAt", 30.0, 0.0, 100.0);
        THIRST_STAGE1 = BUILDER
                .comment("Thirst (0-100) below which you are dehydrated: slower stamina regeneration.")
                .translation("rift.config.survival.thirst_stage1")
                .defineInRange("thirstStage1", 25.0, 0.0, 100.0);
        THIRST_STAGE2 = BUILDER
                .comment("Thirst below which dehydration also blurs your vision and makes you dizzy.")
                .translation("rift.config.survival.thirst_stage2")
                .defineInRange("thirstStage2", 10.0, 0.0, 100.0);
        DEHYDRATION_STAMINA_REGEN_MULT = BUILDER
                .comment("Stamina regeneration multiplier while dehydrated.")
                .translation("rift.config.survival.dehydration_regen")
                .defineInRange("dehydrationStaminaRegenMult", 0.5, 0.0, 1.0);
        DIZZINESS_TICKS = BUILDER
                .comment("While severely dehydrated, dizziness (nausea) is renewed every this many ticks. 0 = no dizziness.")
                .translation("rift.config.survival.dizziness")
                .defineInRange("dizzinessTicks", 40, 0, 24000);
        SICKNESS_TICKS = BUILDER
                .comment("How long sickness from dirty water makes you queasy (ticks).")
                .translation("rift.config.survival.sickness_ticks")
                .defineInRange("sicknessTicks", 200, 0, 24000);
        SICKNESS_HUNGER = BUILDER
                .comment("Hunger lost when dirty water makes you sick.")
                .translation("rift.config.survival.sickness_hunger")
                .defineInRange("sicknessHunger", 10.0, 0.0, 100.0);
        SICKNESS_STAMINA = BUILDER
                .comment("Stamina lost when dirty water makes you sick.")
                .translation("rift.config.survival.sickness_stamina")
                .defineInRange("sicknessStamina", 30.0, 0.0, 100.0);
        STARVE_DAMAGE_INTERVAL = BUILDER
                .comment("Ticks between 1 point (half a heart) of damage while starving (hunger at 0).")
                .translation("rift.config.survival.starve_interval")
                .defineInRange("starveDamageInterval", 80, 1, 24000);
        DEHYDRATION_DAMAGE_INTERVAL = BUILDER
                .comment("Ticks between 1 point of damage while fully dehydrated (thirst at 0).")
                .translation("rift.config.survival.dehydration_interval")
                .defineInRange("dehydrationDamageInterval", 60, 1, 24000);
        BLEED_CHANCE = BUILDER
                .comment("Chance (0-1) that a hit from a creature or projectile starts or worsens bleeding.")
                .translation("rift.config.survival.bleed_chance")
                .defineInRange("bleedChance", 0.35, 0.0, 1.0);
        BLEED_MIN_DAMAGE = BUILDER
                .comment("Hits weaker than this (health points) never cause bleeding.")
                .translation("rift.config.survival.bleed_min_damage")
                .defineInRange("bleedMinDamage", 2.0, 0.0, 100.0);
        BLEED_INTERVAL = BUILDER
                .comment("Ticks between bleeding damage at bleeding level 1. Level 2 bleeds twice as often, level 3 three times.")
                .translation("rift.config.survival.bleed_interval")
                .defineInRange("bleedInterval", 100, 1, 24000);
        BLEED_DAMAGE = BUILDER
                .comment("Health lost each time you bleed.")
                .translation("rift.config.survival.bleed_damage")
                .defineInRange("bleedDamage", 1.0, 0.0, 20.0);
        BLEED_CLOT_TICKS = BUILDER
                .comment("Light bleeding (level 1) stops by itself after this many ticks. 0 = only bandages stop it.")
                .translation("rift.config.survival.bleed_clot")
                .defineInRange("bleedClotTicks", 1200, 0, 24000 * 10);
        RADIATION_DAMAGE_START = BUILDER
                .comment("Radiation (0-100) from which it starts to hurt. Damage gets faster as radiation rises.")
                .translation("rift.config.survival.radiation_start")
                .defineInRange("radiationDamageStart", 25.0, 0.0, 100.0);
        RADIATION_SLOW_INTERVAL = BUILDER
                .comment("Ticks between radiation damage just above the start level.")
                .translation("rift.config.survival.radiation_slow")
                .defineInRange("radiationSlowInterval", 200, 1, 24000);
        RADIATION_FAST_INTERVAL = BUILDER
                .comment("Ticks between radiation damage at full radiation.")
                .translation("rift.config.survival.radiation_fast")
                .defineInRange("radiationFastInterval", 20, 1, 24000);
        HUNGER_PER_VANILLA_NUTRITION = BUILDER
                .comment("Hunger (0-100) restored per nutrition point of ordinary Minecraft food.")
                .translation("rift.config.survival.vanilla_nutrition")
                .defineInRange("hungerPerVanillaNutrition", 5.0, 0.0, 50.0);
        BUILDER.pop();

        BUILDER.push("hud");
        HUD_ENABLED = BUILDER
                .comment("Use the Rift HUD instead of vanilla hearts, hunger, armor and hotbar. Read on the client.")
                .translation("rift.config.hud.enabled")
                .define("enabled", true);
        HUD_COMPASS = BUILDER
                .comment("Show the compass strip at the top of the screen.")
                .translation("rift.config.hud.compass")
                .define("compass", true);
        HUD_SHOW_NUMBERS = BUILDER
                .comment("Show numbers next to the health and stamina bars.")
                .translation("rift.config.hud.numbers")
                .define("showNumbers", false);
        HUD_SCREEN_EFFECTS = BUILDER
                .comment("Screen effects: damage flash, radiation static, low-health pulse, fatigue and dehydration vignette.")
                .translation("rift.config.hud.effects")
                .define("screenEffects", true);
        HUD_BLUR = BUILDER
                .comment("Blur the world when dehydrated, exhausted or drunk. Uses the game's menu blur strength setting.")
                .translation("rift.config.hud.blur")
                .define("blur", true);
        HUD_LOW_HEALTH = BUILDER
                .comment("Health fraction (0-1) below which the low-health pulse starts.")
                .translation("rift.config.hud.low_health")
                .defineInRange("lowHealth", 0.3, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("client");
        SHOW_PAUSE_MENU_DIFFICULTY_BUTTON = BUILDER
                .comment("Show the Rift difficulty button in the pause menu.")
                .translation("rift.config.client.pause_button")
                .define("pauseMenuDifficultyButton", true);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static final String FILE_NAME = "rift.toml";

    private RiftConfig() {
    }
}
