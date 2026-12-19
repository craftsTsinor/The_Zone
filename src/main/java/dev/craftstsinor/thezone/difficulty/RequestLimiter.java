package dev.craftstsinor.thezone.difficulty;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

/** Drops difficulty requests that arrive faster than once per second from the same player. */
final class RequestLimiter {
    private static final long MIN_GAP_TICKS = 20;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    private RequestLimiter() {
    }

    static boolean allow(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < MIN_GAP_TICKS) {
            return false;
        }
        LAST.put(player.getUUID(), now);
        return true;
    }

    static void clear(ServerPlayer player) {
        LAST.remove(player.getUUID());
    }
}
