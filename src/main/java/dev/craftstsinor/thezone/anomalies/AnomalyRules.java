package dev.craftstsinor.thezone.anomalies;

/** Pure anomaly math, kept free of game state so GameTests can check it directly. */
public final class AnomalyRules {
    private AnomalyRules() {
    }

    /** Discharge damage at a distance from the centre: full at the centre, half at the edge, none outside. */
    public static float damageAt(AnomalyDefinition def, double distance, double difficultyMult, double resistMult) {
        if (distance > def.effectRadius()) {
            return 0f;
        }
        double falloff = 1.0 - 0.5 * (distance / def.effectRadius());
        return (float) Math.max(0.0, def.damage() * falloff * difficultyMult * resistMult);
    }

    /** Strength of the idle effect (pull speed, heat) at a distance: full at the centre, none at the edge. */
    public static float idleAt(AnomalyDefinition def, double distance) {
        if (def.idleRadius() <= 0 || distance >= def.idleRadius()) {
            return 0f;
        }
        return (float) (def.idleStrength() * (1.0 - distance / def.idleRadius()));
    }

    /** Damage multiplier from the summed anomaly resistance of worn artifacts: 1 - resist, never below 0 or above 3. */
    public static double resistMultiplier(double resist) {
        return Math.clamp(1.0 - resist, 0.0, 3.0);
    }

    /**
     * Ticks between detector beeps. Far away (at the edge of the range) beeps come every {@code slowest} ticks,
     * on top of an anomaly every {@code fastest} ticks. Returns -1 when the anomaly is out of range.
     */
    public static int beepInterval(double distance, double range, int fastest, int slowest) {
        if (distance < 0 || distance > range || range <= 0) {
            return -1;
        }
        double t = Math.clamp(distance / range, 0.0, 1.0);
        // Squared, so the beeping speeds up sharply over the last few blocks.
        return (int) Math.round(fastest + (slowest - fastest) * t * t);
    }

    /** Chance that an anomaly grows an artifact during one check of {@code checkTicks} ticks. */
    public static double artifactChance(AnomalyDefinition def, int checkTicks, double spawnMult) {
        if (def.artifacts().isEmpty() || def.maxArtifacts() <= 0 || spawnMult <= 0) {
            return 0.0;
        }
        return Math.clamp((double) checkTicks / def.artifactTicks() * spawnMult, 0.0, 1.0);
    }

    /** Result of one tick of the anomaly's life cycle. */
    public record Step(AnomalyState state, int timer, boolean discharge, boolean changed) {
    }

    /**
     * One tick of the life cycle. Idle: something in the trigger radius starts the windup (or discharges at once
     * if the windup is 0). Windup: counts down, then discharges and goes into cooldown. Cooldown: counts down to idle.
     */
    public static Step step(AnomalyState state, int timer, boolean triggered, AnomalyDefinition def) {
        switch (state) {
            case IDLE -> {
                if (!triggered) {
                    return new Step(AnomalyState.IDLE, 0, false, false);
                }
                if (def.windupTicks() <= 0) {
                    return new Step(AnomalyState.COOLDOWN, def.cooldownTicks(), true, true);
                }
                return new Step(AnomalyState.WINDUP, def.windupTicks(), false, true);
            }
            case WINDUP -> {
                if (timer - 1 <= 0) {
                    return new Step(AnomalyState.COOLDOWN, def.cooldownTicks(), true, true);
                }
                return new Step(AnomalyState.WINDUP, timer - 1, false, false);
            }
            default -> {
                if (timer - 1 <= 0) {
                    return new Step(AnomalyState.IDLE, 0, false, true);
                }
                return new Step(AnomalyState.COOLDOWN, timer - 1, false, false);
            }
        }
    }
}
