package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.anomalies.ArtifactService;
import dev.craftstsinor.thezone.difficulty.DifficultyService;
import dev.craftstsinor.thezone.movement.MovementService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** All mod payloads. Client handlers are attached in the client-only setup class. */
public final class ZoneNetwork {
    public static final String VERSION = "3";

    private ZoneNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(DifficultySyncPayload.TYPE, DifficultySyncPayload.CODEC);
        registrar.playToClient(OpenDifficultyChoicePayload.TYPE, OpenDifficultyChoicePayload.CODEC);
        registrar.playToClient(MovementSettingsPayload.TYPE, MovementSettingsPayload.CODEC);
        registrar.playToClient(DetectorPayload.TYPE, DetectorPayload.CODEC);
        registrar.playToServer(OpenBeltPayload.TYPE, OpenBeltPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ArtifactService.openBelt(player);
            }
        });
        registrar.playToServer(LeanPayload.TYPE, LeanPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                MovementService.handleLean(player, payload.direction());
            }
        });
        registrar.playToServer(RequestDifficultyPayload.TYPE, RequestDifficultyPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                DifficultyService.handleRequest(player, payload.level(), payload.initialChoice());
            }
        });
    }
}
