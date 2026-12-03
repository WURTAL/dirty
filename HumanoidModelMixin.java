package com.example.dirtyskin.mixin;

import com.example.dirtyskin.PvpBody;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides head and arms on your own body (the model is shared by all players, so it is shown again for others). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightArm;

    private boolean dirtyskin$hidden = false;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"), require = 0)
    private void dirtyskin$hideParts(HumanoidRenderState state, CallbackInfo ci) {
        if (PvpBody.isLocalBody(state)) {
            this.head.visible = false;
            this.leftArm.visible = false;
            this.rightArm.visible = false;
            this.dirtyskin$hidden = true;
        } else if (this.dirtyskin$hidden) {
            this.head.visible = true;
            this.leftArm.visible = true;
            this.rightArm.visible = true;
            this.dirtyskin$hidden = false;
        }
    }
}
