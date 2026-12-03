package com.example.dirtyskin.mixin;

import com.example.dirtyskin.PvpBody;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No items floating at the (hidden) hands of your own body. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void dirtyskin$noItems(ArmedEntityRenderState state, ItemStackRenderState itemState, ItemStack stack,
                                   HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light,
                                   CallbackInfo ci) {
        if (PvpBody.isLocalBody(state)) ci.cancel();
    }
}
