package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: ask the world owner to pick the difficulty for a new world. */
public record OpenDifficultyChoicePayload() implements CustomPacketPayload {
    public static final OpenDifficultyChoicePayload INSTANCE = new OpenDifficultyChoicePayload();
    public static final Type<OpenDifficultyChoicePayload> TYPE = new Type<>(TheZone.id("open_difficulty_choice"));
    public static final StreamCodec<ByteBuf, OpenDifficultyChoicePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
