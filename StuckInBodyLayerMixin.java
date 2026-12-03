package com.example.dirtyskin.mixin;

import com.example.dirtyskin.PvpBody;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No arrows stuck in your own body. */
@Mixin(StuckInBodyLayer.class)
public abstract class StuckInBodyLayerMixin {

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;I"
            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void dirtyskin$noArrows(PoseStack pose, SubmitNodeCollector collector, int light,
                                    AvatarRenderState state, float yRot, float xRot, CallbackInfo ci) {
        if (PvpBody.isLocalBody(state)) ci.cancel();
    }
}
