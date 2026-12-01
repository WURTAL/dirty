package com.example.dirtyskin.mixin;

import com.example.dirtyskin.BreastOverlays;
import com.example.dirtyskin.Overlays;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Female Gender Mod support: every time the mod draws a breast (and its jacket-layer copy),
 * we draw the same breast model once more with our overlay textures.
 * @Pseudo = silently skipped when Female Gender Mod is not installed.
 */
@Pseudo
@Mixin(targets = "com.wildfire.client.render.GenderLayer")
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class FemaleGenderLayerMixin {

    private static final String SUBMIT_ARGS =
            "submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/rendertype/RenderType;"
                    + "IIILnet/minecraft/client/renderer/texture/UvMapping;I)V";

    // the breast itself
    @Redirect(method = "renderBreast", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;" + SUBMIT_ARGS))
    private void dirtyskin$breast(SubmitNodeCollector self, Model model, Object state, PoseStack pose,
                                  RenderType type, int light, int overlay, int tint,
                                  UvMapping uv, int outline) {
        self.submitModel(model, state, pose, type, light, overlay, tint, uv, outline);
        for (Overlays.Overlay o : BreastOverlays.overlays(state)) {
            self.submitModel(model, state, pose, RenderTypes.entityTranslucent(o.texture()),
                    light, overlay, dirtyskin$tint(o, tint), uv, outline);
        }
    }

    // the jacket-layer copy of the breast
    @Redirect(method = "renderBreast", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;" + SUBMIT_ARGS))
    private void dirtyskin$breastWear(OrderedSubmitNodeCollector self, Model model, Object state, PoseStack pose,
                                      RenderType type, int light, int overlay, int tint,
                                      UvMapping uv, int outline) {
        self.submitModel(model, state, pose, type, light, overlay, tint, uv, outline);
        for (Overlays.Overlay o : BreastOverlays.overlays(state)) {
            self.submitModel(model, state, pose, RenderTypes.entityTranslucent(o.texture()),
                    light, overlay, dirtyskin$tint(o, tint), uv, outline);
        }
    }

    // our color/opacity, multiplied with the original opacity (the mod makes breasts see-through for ghosts)
    private static int dirtyskin$tint(Overlays.Overlay o, int originalTint) {
        float origA = (originalTint >>> 24) / 255f;
        int a = Math.round(Math.max(0f, Math.min(1f, o.alpha() * origA)) * 255f);
        return (a << 24) | (o.rgb() & 0xFFFFFF);
    }
}
