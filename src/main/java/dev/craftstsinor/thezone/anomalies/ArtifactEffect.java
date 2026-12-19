package dev.craftstsinor.thezone.anomalies;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * What an artifact does while worn on the belt. Data map {@code the_zone:artifact} on items:
 * {@code data/<ns>/data_maps/item/artifact.json}. Every artifact should have a buff and a drawback.
 *
 * @param attributes    attribute changes while worn (summed over all worn artifacts)
 * @param perMinute     meter changes per minute: health, stamina, radiation, thirst, hunger, fatigue
 *                      (thirst and hunger are "fullness": negative empties them faster)
 * @param anomalyResist damage taken from each anomaly kind is multiplied by (1 - value); negative = more damage
 * @param carryKg       extra max carry weight
 */
public record ArtifactEffect(List<AttributeChange> attributes, Map<Meter, Float> perMinute, Map<AnomalyKind, Float> anomalyResist, float carryKg) {

    /** The survival meters an artifact can push. */
    public enum Meter implements net.minecraft.util.StringRepresentable {
        HEALTH("health"),
        STAMINA("stamina"),
        RADIATION("radiation"),
        THIRST("thirst"),
        HUNGER("hunger"),
        FATIGUE("fatigue");

        public static final Codec<Meter> CODEC = net.minecraft.util.StringRepresentable.fromEnum(Meter::values);
        private final String id;

        Meter(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        /** Whether a positive change is good for the player. */
        public boolean positiveIsGood() {
            return this != RADIATION && this != FATIGUE;
        }
    }

    public record AttributeChange(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        public static final Codec<AttributeChange> CODEC = RecordCodecBuilder.create(i -> i.group(
                Attribute.CODEC.fieldOf("attribute").forGetter(AttributeChange::attribute),
                Codec.doubleRange(-1000, 1000).fieldOf("amount").forGetter(AttributeChange::amount),
                AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_VALUE).forGetter(AttributeChange::operation)
        ).apply(i, AttributeChange::new));
    }

    public static final Codec<ArtifactEffect> CODEC = RecordCodecBuilder.create(i -> i.group(
            AttributeChange.CODEC.listOf().optionalFieldOf("attributes", List.of()).forGetter(ArtifactEffect::attributes),
            Codec.unboundedMap(Meter.CODEC, Codec.floatRange(-100f, 100f)).optionalFieldOf("per_minute", Map.of()).forGetter(ArtifactEffect::perMinute),
            Codec.unboundedMap(AnomalyKind.CODEC, Codec.floatRange(-4f, 1f)).optionalFieldOf("anomaly_resist", Map.of()).forGetter(ArtifactEffect::anomalyResist),
            Codec.floatRange(-100f, 100f).optionalFieldOf("carry_kg", 0f).forGetter(ArtifactEffect::carryKg)
    ).apply(i, ArtifactEffect::new));

    public float perMinute(Meter meter) {
        return perMinute.getOrDefault(meter, 0f);
    }

    public float resist(AnomalyKind kind) {
        return anomalyResist.getOrDefault(kind, 0f);
    }
}
