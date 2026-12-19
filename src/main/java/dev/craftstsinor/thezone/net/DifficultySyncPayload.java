package dev.craftstsinor.thezone.net;

import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the world's difficulty, what the player may do with it, and when the cooldown ends. */
public record DifficultySyncPayload(DifficultyLevel current, DifficultyLevel lowestUsed, boolean chosen,
                                    boolean mayChange, long cooldownEndTick) implements CustomPacketPayload {
    public static final Type<DifficultySyncPayload> TYPE = new Type<>(TheZone.id("difficulty_sync"));
    public static final StreamCodec<ByteBuf, DifficultySyncPayload> CODEC = StreamCodec.composite(
            DifficultyLevel.STREAM_CODEC, DifficultySyncPayload::current,
            DifficultyLevel.STREAM_CODEC, DifficultySyncPayload::lowestUsed,
            ByteBufCodecs.BOOL, DifficultySyncPayload::chosen,
            ByteBufCodecs.BOOL, DifficultySyncPayload::mayChange,
            ByteBufCodecs.VAR_LONG, DifficultySyncPayload::cooldownEndTick,
            DifficultySyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
