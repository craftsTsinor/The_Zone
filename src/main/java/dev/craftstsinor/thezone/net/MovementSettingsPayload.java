package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.movement.MovementSettings;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the server's movement settings (sent on login and when the_zone.toml changes). */
public record MovementSettingsPayload(MovementSettings settings) implements CustomPacketPayload {
    public static final Type<MovementSettingsPayload> TYPE = new Type<>(TheZone.id("movement_settings"));
    public static final StreamCodec<ByteBuf, MovementSettingsPayload> CODEC =
            MovementSettings.STREAM_CODEC.map(MovementSettingsPayload::new, MovementSettingsPayload::settings);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
