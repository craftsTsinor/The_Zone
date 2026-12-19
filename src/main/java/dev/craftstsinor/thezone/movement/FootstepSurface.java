package dev.craftstsinor.thezone.movement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * The footstep sound of a block. Data map {@code the_zone:footstep_surface} on blocks:
 * {@code data/<ns>/data_maps/block/footstep_surface.json}, for example
 * {@code "#minecraft:planks": {"sound": "the_zone:footstep.wood"}}. Blocks without an entry keep their vanilla step sound.
 */
public record FootstepSurface(Identifier sound, float volume, float pitch) {
    public static final Codec<FootstepSurface> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("sound").forGetter(FootstepSurface::sound),
            Codec.floatRange(0f, 4f).optionalFieldOf("volume", 1f).forGetter(FootstepSurface::volume),
            Codec.floatRange(0.1f, 4f).optionalFieldOf("pitch", 1f).forGetter(FootstepSurface::pitch)).apply(i, FootstepSurface::new));
}
