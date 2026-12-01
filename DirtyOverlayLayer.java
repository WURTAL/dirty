package com.example.dirtyskin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.UvMapping;

/**
 * Draws overlay textures over the player's skin (same UV as the skin).
 * The textures are gray masks; color and opacity come from the tint (config colors).
 */
public class DirtyOverlayLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public DirtyOverlayLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;
        SkinState s = DirtySkinMod.STATES.get(state.id);
        if (s == null) return;

        for (Overlays.Overlay o : Overlays.forPlayer(s, false)) {
            int a = Math.round(Math.max(0f, Math.min(1f, o.alpha())) * 255f);
            int tint = (a << 24) | (o.rgb() & 0xFFFFFF);
            collector.submitModel(this.getParentModel(), state, poseStack,
                    RenderTypes.entityTranslucent(o.texture()),
                    packedLight, OverlayTexture.NO_OVERLAY, tint, (UvMapping) null, state.outlineColor);
        }
    }
}
