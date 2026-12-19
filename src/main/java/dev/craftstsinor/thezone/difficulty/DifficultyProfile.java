package dev.craftstsinor.thezone.difficulty;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;

/** One difficulty profile: a value for every {@link DifficultyLever}. Loaded from JSON. */
public final class DifficultyProfile {
    private static final Codec<Map<String, Double>> LEVERS_CODEC = Codec.unboundedMap(Codec.STRING, Codec.DOUBLE);

    public static final Codec<DifficultyProfile> CODEC = RecordCodecBuilder.<Map<String, Double>>create(i -> i.group(
                    LEVERS_CODEC.fieldOf("levers").forGetter(m -> m))
            .apply(i, m -> m))
            .comapFlatMap(DifficultyProfile::fromMap, DifficultyProfile::toMap);

    private final EnumMap<DifficultyLever, Double> values;

    private DifficultyProfile(EnumMap<DifficultyLever, Double> values) {
        this.values = values;
    }

    public double get(DifficultyLever lever) {
        return values.get(lever);
    }

    public int getInt(DifficultyLever lever) {
        return (int) Math.round(values.get(lever));
    }

    public float getFloat(DifficultyLever lever) {
        return values.get(lever).floatValue();
    }

    static DataResult<DifficultyProfile> fromMap(Map<String, Double> raw) {
        EnumMap<DifficultyLever, Double> values = new EnumMap<>(DifficultyLever.class);
        for (Map.Entry<String, Double> e : raw.entrySet()) {
            DifficultyLever lever = DifficultyLever.byKey(e.getKey());
            if (lever == null) {
                return DataResult.error(() -> "Unknown difficulty lever '" + e.getKey() + "'");
            }
            double v = e.getValue();
            if (v < lever.min() || v > lever.max()) {
                return DataResult.error(() -> "Lever '" + lever.key() + "' = " + v + " is outside [" + lever.min() + ", " + lever.max() + "]");
            }
            values.put(lever, v);
        }
        for (DifficultyLever lever : DifficultyLever.values()) {
            if (!values.containsKey(lever)) {
                return DataResult.error(() -> "Missing difficulty lever '" + lever.key() + "'");
            }
        }
        return DataResult.success(new DifficultyProfile(values));
    }

    private Map<String, Double> toMap() {
        Map<String, Double> out = new java.util.LinkedHashMap<>();
        values.forEach((k, v) -> out.put(k.key(), v));
        return out;
    }
}
