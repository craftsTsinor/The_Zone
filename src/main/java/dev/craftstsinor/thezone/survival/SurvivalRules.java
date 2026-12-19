package dev.craftstsinor.thezone.survival;

import net.minecraft.util.Mth;

/**
 * The survival tick as pure math: no world access, so GameTests can drive it directly.
 * {@link SurvivalService} feeds it the player's activity and applies the damage it returns.
 */
public final class SurvivalRules {
    private SurvivalRules() {
    }

    /** What the player did this tick. {@code thirstMult} comes from other systems (a heavy load makes you thirsty). */
    public record Activity(boolean sprinting, boolean moving, boolean resting, double thirstMult) {
        public static final Activity IDLE = new Activity(false, false, true);

        public Activity(boolean sprinting, boolean moving, boolean resting) {
            this(sprinting, moving, resting, 1.0);
        }
    }

    /** Health damage due this tick, by cause (0 = none). */
    public record Damage(float starvation, float dehydration, float bleeding, float radiation) {
        public static final Damage NONE = new Damage(0, 0, 0, 0);

        public boolean any() {
            return starvation > 0 || dehydration > 0 || bleeding > 0 || radiation > 0;
        }
    }

    public static Damage tick(SurvivalData d, SurvivalTuning t, Activity a) {
        // Hunger and thirst. Thirst always drains faster (its base rate is higher) and much faster when sprinting.
        d.setHunger((float) (d.hunger() - t.hungerPerTick()));
        d.setThirst((float) (d.thirst() - t.thirstPerTick() * (a.sprinting() ? t.sprintThirstMult() : 1.0) * a.thirstMult()));

        // Fatigue builds while awake.
        d.setFatigue((float) (d.fatigue() + t.fatiguePerTick() * (a.sprinting() ? t.sprintFatigueMult() : 1.0)));

        // Stamina.
        if (a.sprinting()) {
            d.setStamina((float) (d.stamina() - t.sprintDrain()));
        } else {
            double regen = (a.moving() && !a.resting() ? t.regenMoving() : t.regenStill()) * staminaRegenMult(d, t);
            d.setStamina((float) (d.stamina() + regen));
        }
        if (d.stamina() <= 0f) {
            d.setExhausted(true);
        } else if (d.exhausted() && d.stamina() >= t.recoverAt()) {
            d.setExhausted(false);
        }

        if (d.blurTicks() > 0) {
            d.setBlurTicks(d.blurTicks() - 1);
        }

        int flags = SurvivalData.FLAG_ACTIVE;
        if (d.thirst() < t.thirstStage1()) {
            flags |= SurvivalData.FLAG_DEHYDRATED;
        }
        if (d.thirst() < t.thirstStage2()) {
            flags |= SurvivalData.FLAG_SEVERELY_DEHYDRATED;
        }
        if (d.fatigue() >= t.fatigueHigh()) {
            flags |= SurvivalData.FLAG_FATIGUE_HIGH;
        }
        if (d.fatigue() >= t.fatigueBlur()) {
            flags |= SurvivalData.FLAG_FATIGUE_BLUR;
        }
        if (radiationInterval(d.radiation(), t) > 0) {
            flags |= SurvivalData.FLAG_RADIATION_HURTS;
        }
        if (d.hunger() <= 0f) {
            flags |= SurvivalData.FLAG_STARVING;
        }
        d.setFlags(flags);

        float starve = 0;
        float dehydrate = 0;
        float bleed = 0;
        float rad = 0;

        if (d.hunger() <= 0f) {
            if (++d.starveTimer >= t.starveInterval()) {
                d.starveTimer = 0;
                starve = 1f;
            }
        } else {
            d.starveTimer = 0;
        }

        if (d.thirst() <= 0f) {
            if (++d.thirstTimer >= t.dehydrationInterval()) {
                d.thirstTimer = 0;
                dehydrate = 1f;
            }
        } else {
            d.thirstTimer = 0;
        }

        if (d.bleeding() > 0) {
            d.tickBleedAge();
            if (d.bleeding() == 1 && t.bleedClotTicks() > 0 && d.bleedTicks() >= t.bleedClotTicks()) {
                d.setBleeding(0);
                d.bleedTimer = 0;
            } else if (++d.bleedTimer >= Math.max(1, t.bleedInterval() / d.bleeding())) {
                d.bleedTimer = 0;
                bleed = (float) t.bleedDamage();
            }
        } else {
            d.bleedTimer = 0;
        }

        int radInterval = radiationInterval(d.radiation(), t);
        if (radInterval > 0) {
            if (++d.radiationTimer >= radInterval) {
                d.radiationTimer = 0;
                rad = 1f;
            }
        } else {
            d.radiationTimer = 0;
        }

        return (starve > 0 || dehydrate > 0 || bleed > 0 || rad > 0) ? new Damage(starve, dehydrate, bleed, rad) : Damage.NONE;
    }

    public static double staminaRegenMult(SurvivalData d, SurvivalTuning t) {
        double m = 1.0;
        if (d.fatigue() >= t.fatigueHigh()) {
            m *= t.fatigueRegenMult();
        }
        if (d.thirst() < t.thirstStage1()) {
            m *= t.dehydrationRegenMult();
        }
        return m;
    }

    /** Ticks between radiation damage, or 0 below the threshold. Faster as radiation rises. */
    public static int radiationInterval(float radiation, SurvivalTuning t) {
        if (radiation < t.radiationStart() || radiation <= 0f) {
            return 0;
        }
        double span = Math.max(1e-6, SurvivalData.MAX - t.radiationStart());
        double f = Math.clamp((radiation - t.radiationStart()) / span, 0.0, 1.0);
        return (int) Math.round(Mth.lerp(f, t.radiationSlowInterval(), t.radiationFastInterval()));
    }

    /** Movement speed multiplier lost to fatigue: 0 below the high mark, rising to the full slowdown at 100. */
    public static double fatigueSlowdown(float fatigue, SurvivalTuning t) {
        if (fatigue < t.fatigueHigh()) {
            return 0;
        }
        double span = Math.max(1e-6, SurvivalData.MAX - t.fatigueHigh());
        double f = Math.clamp((fatigue - t.fatigueHigh()) / span, 0.0, 1.0);
        return t.fatigueSlowdown() * (0.5 + 0.5 * f);
    }
}
