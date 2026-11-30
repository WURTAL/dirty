package com.example.dirtyskin.mixin;

import com.example.dirtyskin.DirtyOverlayLayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds our overlay layer to the player renderer (both wide and slim models). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Shadow
    protected abstract boolean addLayer(RenderLayer<?, ?> layer);

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "<init>", at = @At("RETURN"))
    private void dirtyskin$addLayer(CallbackInfo ci) {
        Object self = this;
        if (self instanceof AvatarRenderer) {
            this.addLayer(new DirtyOverlayLayer((RenderLayerParent) self));
        }
    }
}
