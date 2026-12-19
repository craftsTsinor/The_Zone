package dev.craftstsinor.thezone.difficulty;

/** Pure rules for changing difficulty, kept free of game objects so they are easy to test. */
public final class DifficultyRules {
    public enum Result {
        OK, SAME_LEVEL, IN_COMBAT, COOLDOWN, NO_PERMISSION
    }

    private DifficultyRules() {
    }

    public static long cooldownRemaining(long lastChangeTick, long now, long cooldownTicks) {
        if (lastChangeTick == DifficultyState.NEVER) {
            return 0;
        }
        return Math.max(0, lastChangeTick + cooldownTicks - now);
    }

    public static Result check(DifficultyLevel current, DifficultyLevel requested, boolean allowed, boolean inCombat,
                               long lastChangeTick, long now, long cooldownTicks) {
        if (!allowed) {
            return Result.NO_PERMISSION;
        }
        if (current == requested) {
            return Result.SAME_LEVEL;
        }
        if (inCombat) {
            return Result.IN_COMBAT;
        }
        if (cooldownRemaining(lastChangeTick, now, cooldownTicks) > 0) {
            return Result.COOLDOWN;
        }
        return Result.OK;
    }
}
