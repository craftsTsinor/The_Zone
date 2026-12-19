package dev.craftstsinor.thezone.difficulty;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The five difficulty levels, easiest first. Their numbers live in data/the_zone/difficulty/&lt;id&gt;.json. */
public enum DifficultyLevel implements StringRepresentable {
    TOURIST("tourist"),
    DRIFTER("drifter"),
    VETERAN("veteran"),
    ZONE_WALKER("zone_walker"),
    DEAD_MAN("dead_man");

    public static final Codec<DifficultyLevel> CODEC = StringRepresentable.fromEnum(DifficultyLevel::values);
    public static final StreamCodec<ByteBuf, DifficultyLevel> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[i], DifficultyLevel::ordinal);

    private final String id;

    DifficultyLevel(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("the_zone.difficulty." + id);
    }

    public Component description() {
        return Component.translatable("the_zone.difficulty." + id + ".desc");
    }

    public boolean isHarderThan(DifficultyLevel other) {
        return ordinal() > other.ordinal();
    }

    public static DifficultyLevel easier(DifficultyLevel a, DifficultyLevel b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }

    public static DifficultyLevel byId(String id) {
        for (DifficultyLevel level : values()) {
            if (level.id.equals(id)) {
                return level;
            }
        }
        return null;
    }
}
