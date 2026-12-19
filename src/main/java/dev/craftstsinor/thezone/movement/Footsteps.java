package dev.craftstsinor.thezone.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Zone footsteps: one original sound set per surface (from the {@code the_zone:footstep_surface} block data map),
 * louder when sprinting or carrying a heavy load, quiet when crouching. Runs where vanilla step sounds run
 * (the walking player's own game, and the server for everyone else), through a small mixin on Player.
 */
public final class Footsteps {
    private Footsteps() {
    }

    /** Plays a Zone footstep. Returns false to let the vanilla step sound play instead. */
    public static boolean play(Player player, BlockPos pos, BlockState state) {
        Level level = player.level();
        MovementSettings s = MovementSettings.get(level.isClientSide());
        if (!s.enabled() || !s.footsteps() || player.isSpectator() || player.isInWater() || player.isInLava()) {
            return false;
        }
        // Like vanilla: a carpet or snow layer on top of the block decides the sound.
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        BlockState surfaceState = aboveState.is(BlockTags.INSIDE_STEP_SOUND_BLOCKS) || aboveState.is(BlockTags.COMBINATION_STEP_SOUND_BLOCKS)
                ? aboveState : state;
        FootstepSurface surface = surface(surfaceState);
        if (surface == null) {
            return false;
        }
        float load = player.getData(MovementRegistries.DATA).load();
        float gait = player.isCrouching() ? (float) s.footstepCrouch() : player.isSprinting() ? (float) s.footstepSprint() : 1f;
        float volume = (float) (s.footstepVolume() * surface.volume() * gait * (1.0 + s.footstepLoadNoise() * Math.clamp(load, 0f, 2f)));
        float pitch = surface.pitch() * (0.92f + player.getRandom().nextFloat() * 0.16f) * (1f - 0.06f * Math.clamp(load, 0f, 1.5f));
        if (volume <= 0f) {
            return true;
        }
        player.playSound(sound(surface).value(), volume, pitch);
        return true;
    }

    /** The surface for a block, or null when the block has no entry (vanilla sound). */
    public static FootstepSurface surface(BlockState state) {
        return state.getBlock().builtInRegistryHolder().getData(MovementRegistries.FOOTSTEP_SURFACE);
    }

    public static Holder<SoundEvent> sound(FootstepSurface surface) {
        return BuiltInRegistries.SOUND_EVENT.get(surface.sound())
                .<Holder<SoundEvent>>map(h -> h)
                .orElseGet(() -> Holder.direct(SoundEvent.createVariableRangeEvent(surface.sound())));
    }
}
