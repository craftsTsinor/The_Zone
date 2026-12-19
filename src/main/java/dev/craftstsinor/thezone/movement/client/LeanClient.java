package dev.craftstsinor.thezone.movement.client;

import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.movement.MovementData;
import dev.craftstsinor.thezone.movement.MovementRegistries;
import dev.craftstsinor.thezone.movement.MovementRules;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.movement.MovementSettings;
import dev.craftstsinor.thezone.net.LeanPayload;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Client side of leaning. The local player's lean follows the keys at once (the server checks the same rules
 * and is the authority for gameplay, such as where shots come from); other players lean as the server syncs it.
 */
public final class LeanClient {
    private static int sent;
    private static long lastSendTick;
    private static float progress;
    private static float prevProgress;
    private static float offset;
    private static float prevOffset;
    private static boolean warnedNoHook;
    static boolean cameraHookRan;
    /** Smoothed lean of other players, by entity id. */
    private static final Int2FloatOpenHashMap OTHERS = new Int2FloatOpenHashMap();

    private LeanClient() {
    }

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        MovementSettings s = MovementSettings.get(true);
        MovementData data = MovementService.get(player);
        int wanted = 0;
        if (s.enabled() && s.leanEnabled() && data.has(MovementData.FLAG_ACTIVE) && MovementService.canLean(player) && mc.gui.screen() == null) {
            boolean left = ZoneKeys.LEAN_LEFT.isDown();
            boolean right = ZoneKeys.LEAN_RIGHT.isDown();
            wanted = left == right ? 0 : (left ? -1 : 1);
        }
        long now = player.level().getGameTime();
        // Send on change; resend now and then if the server's view drifted (a dropped packet).
        if (wanted != sent || (wanted != data.lean() && now - lastSendTick > 4)) {
            ClientPacketDistributor.sendToServer(new LeanPayload(wanted));
            sent = wanted;
            lastSendTick = now;
        }
        prevProgress = progress;
        progress = MovementRules.leanStep(progress, wanted, s.leanTicks());
        prevOffset = offset;
        offset = MovementService.leanOffset(player, progress, s.leanDistance());

        // Other players: ease toward what the server synced.
        for (Player other : player.level().players()) {
            if (other == player) {
                continue;
            }
            int target = other.getData(MovementRegistries.DATA).lean();
            float current = OTHERS.getOrDefault(other.getId(), 0f);
            float next = MovementRules.leanStep(current, target, s.leanTicks());
            if (next == 0f) {
                OTHERS.remove(other.getId());
            } else {
                OTHERS.put(other.getId(), next);
            }
        }

        if (progress != 0f && !cameraHookRan && !warnedNoHook && mc.options.getCameraType().isFirstPerson()) {
            warnedNoHook = true;
            TheZone.LOGGER.warn("Lean: the camera hook is not active, leaning only tilts the view");
        }
    }

    /** Is the local player leaning (or still coming back upright)? */
    public static boolean leaning() {
        return sent != 0 || progress != 0f;
    }

    public static float progress(float partialTick) {
        return Mth.lerp(partialTick, prevProgress, progress);
    }

    /** Sideways camera offset for the mixin on Camera (blocks, + = right). */
    public static float cameraOffset(float partialTick) {
        cameraHookRan = true;
        return Mth.lerp(partialTick, prevOffset, offset);
    }

    /** Lean progress (-1..1) to draw for any player. */
    static float progressOf(Player player, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player) {
            return progress(partialTick);
        }
        return OTHERS.getOrDefault(player.getId(), 0f);
    }

    static void reset() {
        sent = 0;
        progress = prevProgress = offset = prevOffset = 0f;
        OTHERS.clear();
    }
}
