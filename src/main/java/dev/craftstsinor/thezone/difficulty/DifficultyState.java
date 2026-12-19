package dev.craftstsinor.thezone.difficulty;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Per-world difficulty: current level, easiest level ever used, last change time, whether it was chosen. */
public final class DifficultyState extends SavedData {
    public static final long NEVER = Long.MIN_VALUE / 2;

    public static final Codec<DifficultyState> CODEC = RecordCodecBuilder.create(i -> i.group(
                    DifficultyLevel.CODEC.fieldOf("current").forGetter(s -> s.current),
                    DifficultyLevel.CODEC.fieldOf("lowest_used").forGetter(s -> s.lowestUsed),
                    Codec.LONG.optionalFieldOf("last_change", NEVER).forGetter(s -> s.lastChangeTick),
                    Codec.BOOL.optionalFieldOf("chosen", false).forGetter(s -> s.chosen))
            .apply(i, DifficultyState::new));

    public static final SavedDataType<DifficultyState> TYPE =
            new SavedDataType<>(TheZone.id("difficulty"), DifficultyState::createDefault, CODEC);

    private DifficultyLevel current;
    private DifficultyLevel lowestUsed;
    private long lastChangeTick;
    private boolean chosen;

    public DifficultyState(DifficultyLevel current, DifficultyLevel lowestUsed, long lastChangeTick, boolean chosen) {
        this.current = current;
        this.lowestUsed = lowestUsed;
        this.lastChangeTick = lastChangeTick;
        this.chosen = chosen;
    }

    private static DifficultyState createDefault() {
        DifficultyLevel level = ZoneConfig.DEFAULT_DIFFICULTY.get();
        return new DifficultyState(level, level, NEVER, false);
    }

    public static DifficultyState get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public DifficultyLevel current() {
        return current;
    }

    public DifficultyLevel lowestUsed() {
        return lowestUsed;
    }

    public long lastChangeTick() {
        return lastChangeTick;
    }

    public boolean chosen() {
        return chosen;
    }

    /**
     * First choice for a world: no cooldown. If the world was already played on the default level
     * (e.g. a dedicated server before an operator joined), that level still counts as used.
     */
    public void choose(DifficultyLevel level, boolean worldWasPlayed) {
        this.current = level;
        this.lowestUsed = worldWasPlayed ? DifficultyLevel.easier(lowestUsed, level) : level;
        this.chosen = true;
        setDirty();
    }

    public void change(DifficultyLevel level, long gameTime) {
        this.current = level;
        this.lowestUsed = DifficultyLevel.easier(lowestUsed, level);
        this.lastChangeTick = gameTime;
        this.chosen = true;
        setDirty();
    }
}
