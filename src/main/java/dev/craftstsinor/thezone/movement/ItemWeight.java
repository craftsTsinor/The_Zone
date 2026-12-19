package dev.craftstsinor.thezone.movement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Weight of one item, in kilograms. Data map {@code the_zone:weight} on items:
 * {@code data/<ns>/data_maps/item/weight.json}, values either a number or {@code {"kg": 1.2}}; tags allowed.
 */
public record ItemWeight(float kg) {
    private static final Codec<ItemWeight> OBJECT = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(0f, 1000f).fieldOf("kg").forGetter(ItemWeight::kg)).apply(i, ItemWeight::new));
    public static final Codec<ItemWeight> CODEC = Codec.withAlternative(OBJECT,
            Codec.floatRange(0f, 1000f).xmap(ItemWeight::new, ItemWeight::kg));
}
