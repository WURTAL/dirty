package com.example.dirtyskin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws semi-transparent overlay textures over the player's skin (same UV as the skin). */
public class DirtyOverlayLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier DIRT_LEGS = DirtySkinMod.tex("dirt_legs");
    private static final Identifier DIRT_BELLY = DirtySkinMod.tex("dirt_belly");
    private static final Identifier WET = DirtySkinMod.tex("wet");
    private static final Identifier DUST_GRAY = DirtySkinMod.tex("dust_gray");

    public DirtyOverlayLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;
        SkinState s = DirtySkinMod.STATES.get(state.id);
        if (s == null) return;

        draw(poseStack, collector, packedLight, state, DIRT_LEGS, s.legDirt);
        draw(poseStack, collector, packedLight, state, DIRT_BELLY, s.bellyDirt);
        draw(poseStack, collector, packedLight, state, WET, s.wet);
        draw(poseStack, collector, packedLight, state, DUST_GRAY, s.dust);
    }

    private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light,
                      AvatarRenderState state, Identifier texture, float amount) {
        if (amount <= 0.02f) return;
        int alpha = (int) (Math.min(1f, amount) * 255f);
        int color = (alpha << 24) | 0xFFFFFF;
        collector.submitModel(this.getParentModel(), state, poseStack,
                RenderTypes.entityTranslucent(texture), light,
                OverlayTexture.NO_OVERLAY, color, null, state.outlineColor, null);
    }
}
