package dev.craftstsinor.thezone.difficulty;

import dev.craftstsinor.thezone.core.TheZone;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads data/the_zone/difficulty/&lt;level&gt;.json (server side). Fails loudly if a level is missing. */
public final class DifficultyProfiles extends SimpleJsonResourceReloadListener<DifficultyProfile> {
    public static final Identifier ID = TheZone.id("difficulty_profiles");
    private static volatile Map<DifficultyLevel, DifficultyProfile> profiles = Map.of();

    public DifficultyProfiles() {
        super(DifficultyProfile.CODEC, FileToIdConverter.json("difficulty"));
    }

    @Override
    protected void apply(Map<Identifier, DifficultyProfile> loaded, ResourceManager manager, ProfilerFiller profiler) {
        EnumMap<DifficultyLevel, DifficultyProfile> next = new EnumMap<>(DifficultyLevel.class);
        loaded.forEach((id, profile) -> {
            if (!id.getNamespace().equals(TheZone.MODID)) {
                return;
            }
            DifficultyLevel level = DifficultyLevel.byId(id.getPath());
            if (level == null) {
                TheZone.LOGGER.error("Unknown difficulty profile file {} (expected one of tourist, drifter, veteran, zone_walker, dead_man)", id);
                return;
            }
            next.put(level, profile);
        });
        for (DifficultyLevel level : DifficultyLevel.values()) {
            if (!next.containsKey(level)) {
                throw new IllegalStateException("Missing or invalid difficulty profile data/the_zone/difficulty/" + level.id() + ".json");
            }
        }
        profiles = next;
        TheZone.LOGGER.info("Loaded {} difficulty profiles", next.size());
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
