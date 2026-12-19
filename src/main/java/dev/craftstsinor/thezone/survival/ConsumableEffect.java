package dev.craftstsinor.thezone.survival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * What eating, drinking or using one item does to the survival meters. Loaded from
 * data/&lt;namespace&gt;/zone_consumable/&lt;name&gt;.json, so a datapack can tune the mod's items and vanilla food alike.
 * Positive hunger/thirst/stamina restore; positive fatigue/radiation add (negative removes).
 * Radiation added is multiplied by the difficulty's radiation rate; radiation removed is not.
 */
public record ConsumableEffect(Identifier item, float hunger, float thirst, float fatigue, float stamina, float radiation,
                               float heal, int stopBleeding, int blurSeconds, float sicknessChance, boolean waterPotionOnly) {
    public static final Codec<ConsumableEffect> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Identifier.CODEC.fieldOf("item").forGetter(ConsumableEffect::item),
                    Codec.floatRange(-100, 100).optionalFieldOf("hunger", 0f).forGetter(ConsumableEffect::hunger),
                    Codec.floatRange(-100, 100).optionalFieldOf("thirst", 0f).forGetter(ConsumableEffect::thirst),
                    Codec.floatRange(-100, 100).optionalFieldOf("fatigue", 0f).forGetter(ConsumableEffect::fatigue),
                    Codec.floatRange(-100, 100).optionalFieldOf("stamina", 0f).forGetter(ConsumableEffect::stamina),
                    Codec.floatRange(-100, 100).optionalFieldOf("radiation", 0f).forGetter(ConsumableEffect::radiation),
                    Codec.floatRange(0, 1000).optionalFieldOf("heal", 0f).forGetter(ConsumableEffect::heal),
                    Codec.intRange(0, SurvivalData.MAX_BLEEDING).optionalFieldOf("stop_bleeding", 0).forGetter(ConsumableEffect::stopBleeding),
                    Codec.intRange(0, 600).optionalFieldOf("blur_seconds", 0).forGetter(ConsumableEffect::blurSeconds),
                    Codec.floatRange(0, 1).optionalFieldOf("sickness_chance", 0f).forGetter(ConsumableEffect::sicknessChance),
                    Codec.BOOL.optionalFieldOf("water_potion_only", false).forGetter(ConsumableEffect::waterPotionOnly))
            .apply(i, ConsumableEffect::new));
}
