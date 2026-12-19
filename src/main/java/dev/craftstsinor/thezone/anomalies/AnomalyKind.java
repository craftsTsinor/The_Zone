package dev.craftstsinor.thezone.anomalies;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** The four kinds of anomaly. What each one does lives in code; how strong it is lives in the {@code the_zone:anomaly} data map. */
public enum AnomalyKind implements StringRepresentable {
    /** Pulls things in while idle, then crushes everything at its centre. */
    GRAVITY("gravity"),
    /** Dry heat while idle (thirst), a column of fire when set off. */
    FIRE("fire"),
    /** Crackles while idle, a discharge that hits everything nearby when set off. */
    ELECTRIC("electric"),
    /** A still pool that bursts into caustic spray: poisons and eats armor. */
    ACID("acid");

    public static final Codec<AnomalyKind> CODEC = StringRepresentable.fromEnum(AnomalyKind::values);

    private final String id;

    AnomalyKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    /** Translation key of the kind's name, for tooltips and the detector. */
    public String nameKey() {
        return "the_zone.anomaly.kind." + id;
    }
}
