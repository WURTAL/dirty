package com.example.dirtyskin.mixin;

import com.example.dirtyskin.PvpBody;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The game skips your own player when the camera is not detached; here we let it through while the body should show. */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {

    @Redirect(method = "extractVisibleEntities", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;isDetached()Z"))
    private boolean dirtyskin$detached(Camera camera) {
        return PvpBody.decide(camera.isDetached());
    }
}
