package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the player pressed the belt key. The server opens the artifact belt screen. */
public record OpenBeltPayload() implements CustomPacketPayload {
    public static final OpenBeltPayload INSTANCE = new OpenBeltPayload();
    public static final Type<OpenBeltPayload> TYPE = new Type<>(TheZone.id("open_belt"));
    public static final StreamCodec<ByteBuf, OpenBeltPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
