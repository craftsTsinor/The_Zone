package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: what the anomaly detector in the player's hands reads. Sent a few times a second while it is held.
 * {@code active} false means the detector was put away; distance below 0 means nothing in range.
 */
public record DetectorPayload(boolean active, float distance, float range) implements CustomPacketPayload {
    public static final DetectorPayload OFF = new DetectorPayload(false, -1f, 0f);
    public static final DetectorPayload NOTHING = new DetectorPayload(true, -1f, 0f);
    public static final Type<DetectorPayload> TYPE = new Type<>(TheZone.id("detector"));
    public static final StreamCodec<ByteBuf, DetectorPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, DetectorPayload::active,
            ByteBufCodecs.FLOAT, DetectorPayload::distance,
            ByteBufCodecs.FLOAT, DetectorPayload::range,
            DetectorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
