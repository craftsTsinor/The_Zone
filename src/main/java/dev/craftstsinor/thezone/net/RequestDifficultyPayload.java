package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: an intent to set the difficulty. The server validates everything. */
public record RequestDifficultyPayload(DifficultyLevel level, boolean initialChoice) implements CustomPacketPayload {
    public static final Type<RequestDifficultyPayload> TYPE = new Type<>(TheZone.id("request_difficulty"));
    public static final StreamCodec<ByteBuf, RequestDifficultyPayload> CODEC = StreamCodec.composite(
            DifficultyLevel.STREAM_CODEC, RequestDifficultyPayload::level,
            ByteBufCodecs.BOOL, RequestDifficultyPayload::initialChoice,
            RequestDifficultyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
