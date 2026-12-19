package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the player wants to lean left (-1), stand upright (0) or lean right (1). The server validates. */
public record LeanPayload(int direction) implements CustomPacketPayload {
    public static final Type<LeanPayload> TYPE = new Type<>(TheZone.id("lean"));
    public static final StreamCodec<ByteBuf, LeanPayload> CODEC = ByteBufCodecs.VAR_INT.map(LeanPayload::new, LeanPayload::direction);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
