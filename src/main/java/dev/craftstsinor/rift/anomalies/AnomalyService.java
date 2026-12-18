package dev.craftstsinor.rift.anomalies;

import dev.craftstsinor.rift.config.RiftConfig;
import dev.craftstsinor.rift.core.Rift;
import dev.craftstsinor.rift.net.DetectorPayload;
import dev.craftstsinor.rift.net.RiftSend;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server side of anomalies that isn't tied to one anomaly: the config switches and the detector. Other systems
 * find anomalies through {@link AnomalyIndex} and set them off with {@link AnomalyEffects#discharge}.
 */
@EventBusSubscriber(modid = Rift.MODID)
public final class AnomalyService {
    /** Players whose detector was on at the last update (so the client hears when it goes off). */
    private static final Set<UUID> DETECTING = ConcurrentHashMap.newKeySet();

    private AnomalyService() {
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DETECTING.remove(event.getEntity().getUUID());
    }

    public static boolean enabled() {
        return RiftConfig.ANOMALIES_ENABLED.get();
    }

    static double artifactRateMult() {
        return RiftConfig.ARTIFACT_RATE_MULT.get();
    }

    public static double detectorRange() {
        return RiftConfig.DETECTOR_RANGE.get();
    }

    public static boolean holdsDetector(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(AnomalyRegistries.DETECTOR.get())
                || player.getItemInHand(InteractionHand.OFF_HAND).is(AnomalyRegistries.DETECTOR.get());
    }

    /** What the detector in the player's hands reads right now (null hit = nothing in range). */
    public static AnomalyIndex.Hit detectorReading(ServerPlayer player) {
        return AnomalyIndex.nearest(player.level(), player.getX(), player.getEyeY() - 0.4, player.getZ(), detectorRange());
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int interval = RiftConfig.DETECTOR_UPDATE_TICKS.get();
        if (player.tickCount % interval != 0) {
            return;
        }
        boolean holding = enabled() && player.isAlive() && holdsDetector(player);
        if (!holding) {
            if (DETECTING.remove(player.getUUID())) {
                RiftSend.toPlayer(player, DetectorPayload.OFF);
            }
            return;
        }
        DETECTING.add(player.getUUID());
        AnomalyIndex.Hit hit = detectorReading(player);
        RiftSend.toPlayer(player, hit == null ? DetectorPayload.NOTHING
                : new DetectorPayload(true, (float) hit.distance(), (float) detectorRange()));
    }
}
