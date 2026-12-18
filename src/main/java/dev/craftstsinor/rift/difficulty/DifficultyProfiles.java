package dev.craftstsinor.rift.difficulty;

import dev.craftstsinor.rift.core.Rift;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads data/rift/difficulty/&lt;level&gt;.json (server side). Fails loudly if a level is missing. */
public final class DifficultyProfiles extends SimpleJsonResourceReloadListener<DifficultyProfile> {
    public static final Identifier ID = Rift.id("difficulty_profiles");
    private static volatile Map<DifficultyLevel, DifficultyProfile> profiles = Map.of();

    public DifficultyProfiles() {
        super(DifficultyProfile.CODEC, FileToIdConverter.json("difficulty"));
    }

    @Override
    protected void apply(Map<Identifier, DifficultyProfile> loaded, ResourceManager manager, ProfilerFiller profiler) {
        EnumMap<DifficultyLevel, DifficultyProfile> next = new EnumMap<>(DifficultyLevel.class);
        loaded.forEach((id, profile) -> {
            if (!id.getNamespace().equals(Rift.MODID)) {
                return;
            }
            DifficultyLevel level = DifficultyLevel.byId(id.getPath());
            if (level == null) {
                Rift.LOGGER.error("Unknown difficulty profile file {} (expected one of tourist, drifter, veteran, rift_walker, dead_man)", id);
                return;
            }
            next.put(level, profile);
        });
        for (DifficultyLevel level : DifficultyLevel.values()) {
            if (!next.containsKey(level)) {
                throw new IllegalStateException("Missing or invalid difficulty profile data/rift/difficulty/" + level.id() + ".json");
            }
        }
        profiles = next;
        Rift.LOGGER.info("Loaded {} Rift difficulty profiles", next.size());
    }

    public static DifficultyProfile get(DifficultyLevel level) {
        DifficultyProfile profile = profiles.get(level);
        if (profile == null) {
            throw new IllegalStateException("Difficulty profiles are not loaded yet");
        }
        return profile;
    }

    public static boolean isLoaded() {
        return profiles.size() == DifficultyLevel.values().length;
    }
}
