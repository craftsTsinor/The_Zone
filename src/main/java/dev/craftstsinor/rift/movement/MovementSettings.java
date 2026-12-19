package dev.craftstsinor.rift.movement;

import dev.craftstsinor.rift.config.RiftConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The movement numbers both sides need. The server builds it from its rift.toml and sends it to each
 * client ({@code MovementSettingsPayload}), so inertia, leaning, footsteps and item weights on the client
 * follow the server's config, not the player's own file.
 */
public record MovementSettings(
        boolean enabled,
        int accelTicks, int decelTicks, double inertiaLoadFactor,
        boolean disableAutoJump,
        boolean leanEnabled, double leanDistance, double leanAngle, int leanTicks,
        boolean footsteps, double footstepVolume, double footstepCrouch, double footstepSprint, double footstepLoadNoise,
        double defaultItemKg, double defaultBlockKg, double loadComfort) {

    public static final StreamCodec<ByteBuf, MovementSettings> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public MovementSettings decode(ByteBuf buf) {
            return new MovementSettings(
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.DOUBLE.decode(buf), ByteBufCodecs.DOUBLE.decode(buf));
        }

        @Override
        public void encode(ByteBuf buf, MovementSettings s) {
            ByteBufCodecs.BOOL.encode(buf, s.enabled);
            ByteBufCodecs.VAR_INT.encode(buf, s.accelTicks);
            ByteBufCodecs.VAR_INT.encode(buf, s.decelTicks);
            ByteBufCodecs.DOUBLE.encode(buf, s.inertiaLoadFactor);
            ByteBufCodecs.BOOL.encode(buf, s.disableAutoJump);
            ByteBufCodecs.BOOL.encode(buf, s.leanEnabled);
            ByteBufCodecs.DOUBLE.encode(buf, s.leanDistance);
            ByteBufCodecs.DOUBLE.encode(buf, s.leanAngle);
            ByteBufCodecs.VAR_INT.encode(buf, s.leanTicks);
            ByteBufCodecs.BOOL.encode(buf, s.footsteps);
            ByteBufCodecs.DOUBLE.encode(buf, s.footstepVolume);
            ByteBufCodecs.DOUBLE.encode(buf, s.footstepCrouch);
            ByteBufCodecs.DOUBLE.encode(buf, s.footstepSprint);
            ByteBufCodecs.DOUBLE.encode(buf, s.footstepLoadNoise);
            ByteBufCodecs.DOUBLE.encode(buf, s.defaultItemKg);
            ByteBufCodecs.DOUBLE.encode(buf, s.defaultBlockKg);
            ByteBufCodecs.DOUBLE.encode(buf, s.loadComfort);
        }
    };

    /** What the client last received from the server; null until then (and after leaving a server). */
    private static volatile MovementSettings fromServer;

    public static MovementSettings fromConfig() {
        return new MovementSettings(
                RiftConfig.MOVEMENT_ENABLED.get(),
                RiftConfig.INERTIA_ACCEL_TICKS.get(), RiftConfig.INERTIA_DECEL_TICKS.get(), RiftConfig.INERTIA_LOAD_FACTOR.get(),
                RiftConfig.DISABLE_AUTO_JUMP.get(),
                RiftConfig.LEAN_ENABLED.get(), RiftConfig.LEAN_DISTANCE.get(), RiftConfig.LEAN_ANGLE.get(), RiftConfig.LEAN_TICKS.get(),
                RiftConfig.FOOTSTEPS_ENABLED.get(), RiftConfig.FOOTSTEP_VOLUME.get(), RiftConfig.FOOTSTEP_CROUCH.get(),
                RiftConfig.FOOTSTEP_SPRINT.get(), RiftConfig.FOOTSTEP_LOAD_NOISE.get(),
                RiftConfig.DEFAULT_ITEM_KG.get(), RiftConfig.DEFAULT_BLOCK_KG.get(), RiftConfig.LOAD_COMFORT.get());
    }

    /** The settings that apply on this side: the server's own config, or what the server sent to this client. */
    public static MovementSettings get(boolean clientSide) {
        if (clientSide) {
            MovementSettings s = fromServer;
            return s != null ? s : fromConfig();
        }
        return fromConfig();
    }

    /** Client only: store what the server sent (null on logout). */
    public static void acceptFromServer(MovementSettings settings) {
        fromServer = settings;
    }
}
