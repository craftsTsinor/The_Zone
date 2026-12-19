package dev.craftstsinor.thezone.difficulty.client;

import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import dev.craftstsinor.thezone.net.DifficultySyncPayload;
import net.minecraft.client.Minecraft;

/** Client copy of the world's difficulty, filled only from server sync packets. */
public final class ClientDifficulty {
    private static DifficultySyncPayload state;

    private ClientDifficulty() {
    }

    public static void accept(DifficultySyncPayload payload) {
        state = payload;
        // Rebuild the pause menu so its difficulty button shows the new level.
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.PauseScreen pause) {
            pause.init(pause.width, pause.height);
        }
    }

    public static void clear() {
        state = null;
    }

    public static boolean known() {
        return state != null;
    }

    public static DifficultyLevel current() {
        return state == null ? DifficultyLevel.DRIFTER : state.current();
    }

    public static DifficultyLevel lowestUsed() {
        return state == null ? DifficultyLevel.DRIFTER : state.lowestUsed();
    }

    public static boolean mayChange() {
        return state != null && state.mayChange();
    }

    /** Remaining cooldown in ticks, estimated from the client's copy of world time. */
    public static long cooldownRemaining() {
        Minecraft mc = Minecraft.getInstance();
        if (state == null || mc.level == null || state.cooldownEndTick() == 0) {
            return 0;
        }
        return Math.max(0, state.cooldownEndTick() - mc.level.getGameTime());
    }
}
