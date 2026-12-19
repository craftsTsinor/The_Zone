package dev.craftstsinor.thezone.anomalies;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Where the loaded anomalies are, per level (server and client levels are separate keys). Anomaly block entities
 * add themselves on their first tick and remove themselves when unloaded or broken. Used by the detector, and
 * later by vehicle autopilot and the PDA, so nobody has to scan blocks.
 */
public final class AnomalyIndex {
    private static final Map<Level, Set<BlockPos>> BY_LEVEL = Collections.synchronizedMap(new WeakHashMap<>());

    private AnomalyIndex() {
    }

    static void add(Level level, BlockPos pos) {
        BY_LEVEL.computeIfAbsent(level, l -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    static void remove(Level level, BlockPos pos) {
        Set<BlockPos> set = BY_LEVEL.get(level);
        if (set != null) {
            set.remove(pos);
        }
    }

    /** Loaded anomalies in this level. A live view: don't keep it. */
    public static Set<BlockPos> all(Level level) {
        Set<BlockPos> set = BY_LEVEL.get(level);
        return set == null ? Set.of() : set;
    }

    /** Result of a nearest-anomaly lookup. */
    public record Hit(BlockPos pos, AnomalyKind kind, double distance) {
    }

    /** The nearest loaded anomaly within range of a point (distance to the block centre), or null. */
    public static Hit nearest(Level level, double x, double y, double z, double range) {
        double best = range * range;
        Hit hit = null;
        for (BlockPos pos : all(level)) {
            double dx = pos.getX() + 0.5 - x;
            double dy = pos.getY() + 0.5 - y;
            double dz = pos.getZ() + 0.5 - z;
            double d2 = dx * dx + dy * dy + dz * dz;
            // Stale entries (unloaded or replaced) are skipped, so a valid one further away still counts.
            if (d2 <= best && level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof AnomalyBlock block) {
                best = d2;
                hit = new Hit(pos, block.kind(), Math.sqrt(d2));
            }
        }
        return hit;
    }
}
