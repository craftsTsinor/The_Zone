package dev.craftstsinor.rift.mixin;

import dev.craftstsinor.rift.movement.Footsteps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps a player's vanilla step sound for the Rift footstep of that surface (vanilla stays for unmapped blocks). */
@Mixin(Player.class)
abstract class PlayerStepSoundMixin {
    @Inject(method = "playStepSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V", at = @At("HEAD"), cancellable = true)
    private void rift$footstep(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (Footsteps.play((Player) (Object) this, pos, state)) {
            ci.cancel();
        }
    }
}
