package dev.craftstsinor.thezone.anomalies;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * How one anomaly block behaves. Data map {@code the_zone:anomaly} on blocks:
 * {@code data/<ns>/data_maps/block/anomaly.json}. Damage is multiplied by the difficulty lever
 * {@code anomaly_damage_mult}; artifact spawning by {@code artifact_spawn_mult}.
 *
 * @param kind             what it does (code)
 * @param triggerRadius    a living thing or a bolt this close (blocks, from the centre) sets it off
 * @param effectRadius     the discharge hits everything this close
 * @param idleRadius       reach of the idle effect: gravity pull, fire heat (0 = none)
 * @param idleStrength     gravity: pull speed per tick at the centre; fire: thirst lost per second at the centre
 * @param damage           discharge damage at the centre (falls off to half at the edge)
 * @param windupTicks      delay between being set off and the discharge (time to jump back)
 * @param cooldownTicks    how long it stays spent and safe after a discharge
 * @param burnSeconds      fire: seconds set on fire
 * @param effectSeconds    electric: seconds of slowness; acid: seconds of poison
 * @param armorWear        acid: durability taken from each worn armor piece
 * @param artifacts        what it can grow (weighted)
 * @param artifactTicks    average ticks between new artifacts at Drifter
 * @param maxArtifacts     it grows no more while this many artifacts lie in its field
 * @param initialArtifactChance chance that a freshly generated anomaly already holds one
 * @param effectPower      gravity: throw speed in blocks per tick (up is 0.8 of it); electric: slowness level;
 *                         acid: poison level (levels count from 1, 0 = no effect)
 */
public record AnomalyDefinition(AnomalyKind kind, float triggerRadius, float effectRadius, float idleRadius, float idleStrength,
                                float damage, int windupTicks, int cooldownTicks, int burnSeconds, int effectSeconds, int armorWear,
                                List<WeightedArtifact> artifacts, int artifactTicks, int maxArtifacts, float initialArtifactChance,
                                float effectPower) {

    public record WeightedArtifact(Identifier item, int weight) {
        public static final Codec<WeightedArtifact> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("item").forGetter(WeightedArtifact::item),
                Codec.intRange(1, 10000).optionalFieldOf("weight", 1).forGetter(WeightedArtifact::weight)).apply(i, WeightedArtifact::new));
    }

    public static final Codec<AnomalyDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            AnomalyKind.CODEC.fieldOf("kind").forGetter(AnomalyDefinition::kind),
            Codec.floatRange(0.25f, 16f).fieldOf("trigger_radius").forGetter(AnomalyDefinition::triggerRadius),
            Codec.floatRange(0.25f, 16f).fieldOf("effect_radius").forGetter(AnomalyDefinition::effectRadius),
            Codec.floatRange(0f, 32f).optionalFieldOf("idle_radius", 0f).forGetter(AnomalyDefinition::idleRadius),
            Codec.floatRange(0f, 10f).optionalFieldOf("idle_strength", 0f).forGetter(AnomalyDefinition::idleStrength),
            Codec.floatRange(0f, 1000f).fieldOf("damage").forGetter(AnomalyDefinition::damage),
            Codec.intRange(0, 400).fieldOf("windup_ticks").forGetter(AnomalyDefinition::windupTicks),
            Codec.intRange(1, 24000).fieldOf("cooldown_ticks").forGetter(AnomalyDefinition::cooldownTicks),
            Codec.intRange(0, 60).optionalFieldOf("burn_seconds", 0).forGetter(AnomalyDefinition::burnSeconds),
            Codec.intRange(0, 120).optionalFieldOf("effect_seconds", 0).forGetter(AnomalyDefinition::effectSeconds),
            Codec.intRange(0, 1000).optionalFieldOf("armor_wear", 0).forGetter(AnomalyDefinition::armorWear),
            WeightedArtifact.CODEC.listOf().optionalFieldOf("artifacts", List.of()).forGetter(AnomalyDefinition::artifacts),
            Codec.intRange(20, 24000 * 30).optionalFieldOf("artifact_ticks", 24000).forGetter(AnomalyDefinition::artifactTicks),
            Codec.intRange(0, 16).optionalFieldOf("max_artifacts", 1).forGetter(AnomalyDefinition::maxArtifacts),
            Codec.floatRange(0f, 1f).optionalFieldOf("initial_artifact_chance", 0f).forGetter(AnomalyDefinition::initialArtifactChance),
            Codec.floatRange(0f, 10f).optionalFieldOf("effect_power", 0f).forGetter(AnomalyDefinition::effectPower)
    ).apply(i, AnomalyDefinition::new));
}
