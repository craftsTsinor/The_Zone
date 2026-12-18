package dev.craftstsinor.rift.net;

import dev.craftstsinor.rift.difficulty.DifficultyService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** All Rift payloads. Client handlers are attached in the client-only setup class. */
public final class RiftNetwork {
    public static final String VERSION = "1";

    private RiftNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(DifficultySyncPayload.TYPE, DifficultySyncPayload.CODEC);
        registrar.playToClient(OpenDifficultyChoicePayload.TYPE, OpenDifficultyChoicePayload.CODEC);
        registrar.playToServer(RequestDifficultyPayload.TYPE, RequestDifficultyPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                DifficultyService.handleRequest(player, payload.level(), payload.initialChoice());
            }
        });
    }
}
