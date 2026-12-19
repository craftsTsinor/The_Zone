package dev.craftstsinor.thezone.net;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Safe server → client sends: skips players whose connection can't take the payload (fake players, test bots). */
public final class ZoneSend {
    private ZoneSend() {
    }

    public static void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
