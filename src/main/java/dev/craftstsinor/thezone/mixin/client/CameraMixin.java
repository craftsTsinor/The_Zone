package dev.craftstsinor.thezone.mixin.client;

import dev.craftstsinor.thezone.movement.client.LeanClient;
import dev.craftstsinor.thezone.movement.MovementRules;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves the first-person camera sideways while leaning (NeoForge has a camera angle event but no position event).
 * require = 0: if a NeoForge update renames the target, leaning still tilts the view instead of crashing the game.
 */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    private Vec3 position;

    @Shadow
    private float yRot;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"), require = 0)
    private void the_zone$lean(float partialTicks, CallbackInfo ci) {
        if (!this.detached) {
            float offset = LeanClient.cameraOffset(partialTicks);
            if (offset != 0f) {
                // Level sideways shift (not in the tilted camera frame), the same path the server checks for walls.
                this.setPosition(this.position.add(MovementRules.rightOf(this.yRot).scale(offset)));
            }
        }
    }
}
