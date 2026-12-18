package dev.craftstsinor.rift.survival;

import dev.craftstsinor.rift.config.RiftConfig;
import dev.craftstsinor.rift.difficulty.DifficultyLever;
import dev.craftstsinor.rift.difficulty.DifficultyProfile;

/**
 * Every number the survival tick uses, taken once per tick from rift.toml (base values) and the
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
                SurvivalData.MAX / (RiftConfig.HUNGER_EMPTY_DAYS.get() * DAY) * profile.get(DifficultyLever.HUNGER_RATE_MULT),
                SurvivalData.MAX / (RiftConfig.THIRST_EMPTY_DAYS.get() * DAY) * profile.get(DifficultyLever.THIRST_RATE_MULT),
                RiftConfig.SPRINT_THIRST_MULT.get(),
                SurvivalData.MAX / (RiftConfig.FATIGUE_FULL_DAYS.get() * DAY) * profile.get(DifficultyLever.FATIGUE_RATE_MULT),
                RiftConfig.SPRINT_FATIGUE_MULT.get(),
                RiftConfig.FATIGUE_HIGH.get(),
                RiftConfig.FATIGUE_BLUR.get(),
                RiftConfig.FATIGUE_SLOWDOWN.get(),
                RiftConfig.FATIGUE_STAMINA_REGEN_MULT.get(),
                RiftConfig.STAMINA_SPRINT_DRAIN.get(),
                RiftConfig.STAMINA_REGEN_MOVING.get(),
                RiftConfig.STAMINA_REGEN_STILL.get(),
                RiftConfig.STAMINA_RECOVER_AT.get(),
                RiftConfig.THIRST_STAGE1.get(),
                RiftConfig.THIRST_STAGE2.get(),
                RiftConfig.DEHYDRATION_STAMINA_REGEN_MULT.get(),
                RiftConfig.STARVE_DAMAGE_INTERVAL.get(),
                RiftConfig.DEHYDRATION_DAMAGE_INTERVAL.get(),
                RiftConfig.BLEED_INTERVAL.get(),
                RiftConfig.BLEED_DAMAGE.get(),
                RiftConfig.BLEED_CLOT_TICKS.get(),
                RiftConfig.RADIATION_DAMAGE_START.get(),
                RiftConfig.RADIATION_SLOW_INTERVAL.get(),
                RiftConfig.RADIATION_FAST_INTERVAL.get(),
                profile.get(DifficultyLever.RADIATION_RATE_MULT));
    }
}
