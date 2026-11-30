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

/**
 * Draws overlay textures over the player's skin (same UV as the skin).
 * There is no tint parameter in this version, so "amount" is shown as 3 texture levels.
 */
public class DirtyOverlayLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier[] LEGS = levels("dirt_legs");
    private static final Identifier[] BELLY = levels("dirt_belly");
    private static final Identifier[] WET = levels("wet");
    private static final Identifier[] DUST = levels("dust_gray");

    private static Identifier[] levels(String base) {
        return new Identifier[]{
                DirtySkinMod.tex(base + "_1"),
                DirtySkinMod.tex(base + "_2"),
                DirtySkinMod.tex(base + "_3")
        };
    }

    public DirtyOverlayLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;
        SkinState s = DirtySkinMod.STATES.get(state.id);
        if (s == null) return;

        draw(poseStack, collector, packedLight, state, LEGS, s.legDirt);
        draw(poseStack, collector, packedLight, state, BELLY, s.bellyDirt);
        draw(poseStack, collector, packedLight, state, WET, s.wet);
        draw(poseStack, collector, packedLight, state, DUST, s.dust);
    }

    private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light,
                      AvatarRenderState state, Identifier[] levels, float amount) {
        if (amount < 0.05f) return;
        int level = Math.min(3, (int) Math.ceil(amount * 3f)); // 1..3
        collector.submitModel(this.getParentModel(), state, poseStack,
                RenderTypes.entityTranslucent(levels[level - 1]),
                light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
}
