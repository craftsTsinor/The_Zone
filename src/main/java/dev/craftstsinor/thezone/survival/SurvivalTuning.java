package dev.craftstsinor.thezone.survival;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.difficulty.DifficultyLever;
import dev.craftstsinor.thezone.difficulty.DifficultyProfile;

/**
 * Every number the survival tick uses, taken once per tick from the_zone.toml (base values) and the
 * active difficulty profile (rate multipliers). GameTests build one directly.
 */
public record SurvivalTuning(
        double hungerPerTick, double thirstPerTick, double sprintThirstMult,
        double fatiguePerTick, double sprintFatigueMult, double fatigueHigh, double fatigueBlur, double fatigueSlowdown, double fatigueRegenMult,
        double sprintDrain, double regenMoving, double regenStill, double recoverAt,
        double thirstStage1, double thirstStage2, double dehydrationRegenMult,
        int starveInterval, int dehydrationInterval,
        int bleedInterval, double bleedDamage, int bleedClotTicks,
        double radiationStart, int radiationSlowInterval, int radiationFastInterval,
        double radiationMult) {

    private static final double DAY = 24000.0;

    public static SurvivalTuning from(DifficultyProfile profile) {
        return new SurvivalTuning(
                SurvivalData.MAX / (ZoneConfig.HUNGER_EMPTY_DAYS.get() * DAY) * profile.get(DifficultyLever.HUNGER_RATE_MULT),
                SurvivalData.MAX / (ZoneConfig.THIRST_EMPTY_DAYS.get() * DAY) * profile.get(DifficultyLever.THIRST_RATE_MULT),
                ZoneConfig.SPRINT_THIRST_MULT.get(),
                SurvivalData.MAX / (ZoneConfig.FATIGUE_FULL_DAYS.get() * DAY) * profile.get(DifficultyLever.FATIGUE_RATE_MULT),
                ZoneConfig.SPRINT_FATIGUE_MULT.get(),
                ZoneConfig.FATIGUE_HIGH.get(),
                ZoneConfig.FATIGUE_BLUR.get(),
                ZoneConfig.FATIGUE_SLOWDOWN.get(),
                ZoneConfig.FATIGUE_STAMINA_REGEN_MULT.get(),
                ZoneConfig.STAMINA_SPRINT_DRAIN.get(),
                ZoneConfig.STAMINA_REGEN_MOVING.get(),
                ZoneConfig.STAMINA_REGEN_STILL.get(),
                ZoneConfig.STAMINA_RECOVER_AT.get(),
                ZoneConfig.THIRST_STAGE1.get(),
                ZoneConfig.THIRST_STAGE2.get(),
                ZoneConfig.DEHYDRATION_STAMINA_REGEN_MULT.get(),
                ZoneConfig.STARVE_DAMAGE_INTERVAL.get(),
                ZoneConfig.DEHYDRATION_DAMAGE_INTERVAL.get(),
                ZoneConfig.BLEED_INTERVAL.get(),
                ZoneConfig.BLEED_DAMAGE.get(),
                ZoneConfig.BLEED_CLOT_TICKS.get(),
                ZoneConfig.RADIATION_DAMAGE_START.get(),
                ZoneConfig.RADIATION_SLOW_INTERVAL.get(),
                ZoneConfig.RADIATION_FAST_INTERVAL.get(),
                profile.get(DifficultyLever.RADIATION_RATE_MULT));
    }
}
