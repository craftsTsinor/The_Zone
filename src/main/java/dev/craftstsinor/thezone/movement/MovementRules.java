package dev.craftstsinor.thezone.movement;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Movement math with no world access, so GameTests can check it directly. Both sides use it. */
public final class MovementRules {
    private MovementRules() {
    }

    /** Load numbers from the_zone.toml, in one place. */
    public record LoadTuning(double comfort, double heavySlowdown, double overloadSlowdown, double overloadMaxSlowdown, double overloadLimit) {
    }

    public static boolean heavy(float load, LoadTuning t) {
        return load > t.comfort();
    }

    public static boolean overloaded(float load) {
        return load > 1f;
    }

    /**
     * Speed lost to the load (0 = none, 0.5 = half speed). Nothing up to the comfortable level, then a gentle
     * rise to {@code heavySlowdown} at max carry weight; above it a jump to {@code overloadSlowdown}, rising to
     * {@code overloadMaxSlowdown} at the overload limit.
     */
    public static double loadSlowdown(float load, LoadTuning t) {
        if (load <= t.comfort()) {
            return 0;
        }
        if (load <= 1f) {
            double f = (load - t.comfort()) / Math.max(1e-6, 1.0 - t.comfort());
            return t.heavySlowdown() * f;
        }
        double f = Math.clamp((load - 1.0) / Math.max(1e-6, t.overloadLimit() - 1.0), 0.0, 1.0);
        return Mth.lerp(f, t.overloadSlowdown(), Math.max(t.overloadSlowdown(), t.overloadMaxSlowdown()));
    }

    /** Fall damage multiplier: the difficulty's multiplier, plus extra for load above the comfortable level. */
    public static double fallDamageMult(double difficultyMult, float load, double comfort, double loadExtra) {
        return difficultyMult * (1.0 + loadExtra * Math.max(0.0, load - comfort));
    }

    /**
     * One tick of inertia: moves the current input vector toward the wanted one by at most one step. Speeding up
     * (wanted longer than current, or turning) takes {@code accelTicks}, slowing down takes {@code decelTicks}.
     * 0 ticks means instant.
     */
    public static Vec2 inertiaStep(Vec2 current, Vec2 wanted, double accelTicks, double decelTicks) {
        boolean slowing = wanted.lengthSquared() < current.lengthSquared() - 1e-6f;
        double ticks = slowing ? decelTicks : accelTicks;
        if (ticks <= 0) {
            return wanted;
        }
        float step = (float) (1.0 / ticks);
        float dx = wanted.x - current.x;
        float dy = wanted.y - current.y;
        float dist = Mth.sqrt(dx * dx + dy * dy);
        if (dist <= step) {
            return wanted;
        }
        float k = step / dist;
        return new Vec2(current.x + dx * k, current.y + dy * k);
    }

    /** Acceleration ticks with the load: a full pack (load 1) takes {@code 1 + loadFactor} times longer. */
    public static double accelTicks(int baseTicks, float load, double loadFactor) {
        return baseTicks * (1.0 + loadFactor * Math.clamp(load, 0f, 2f));
    }

    /** The horizontal unit vector to the player's right for this yaw (degrees). */
    public static Vec3 rightOf(float yawDegrees) {
        float rad = yawDegrees * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.cos(rad), 0, -Mth.sin(rad));
    }

    /** Moves lean progress (-1..1) toward the target by one tick's worth. */
    public static float leanStep(float progress, int target, int leanTicks) {
        float step = 1f / Math.max(1, leanTicks);
        float t = Math.clamp(target, -1, 1);
        if (Math.abs(t - progress) <= step) {
            return t;
        }
        return progress + Math.signum(t - progress) * step;
    }

    /** Gap kept between a leaning head and a wall, so the camera never clips into it. */
    public static final double LEAN_WALL_MARGIN = 0.25;

    /** Usable lean distance given how far the way is clear (blocks) toward the lean side. */
    public static double clampLean(double wanted, double clearDistance) {
        return Math.max(0.0, Math.min(wanted, clearDistance - LEAN_WALL_MARGIN));
    }
}
