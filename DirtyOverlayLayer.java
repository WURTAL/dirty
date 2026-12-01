package com.example.dirtyskin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Draws overlay textures over the player's skin (same UV as the skin).
 * Strength is shown as 3 texture levels; colors come from the config.
 */
public class DirtyOverlayLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public DirtyOverlayLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;
        DirtyConfig c = DirtyConfig.INSTANCE;
        if (!c.enabled) return;
        SkinState s = DirtySkinMod.STATES.get(state.id);
        if (s == null) return;

        if (c.on("dirt")) draw(poseStack, collector, packedLight, state, "legs", c.color("dirt"), s.legDirt);
        if (c.on("belly")) draw(poseStack, collector, packedLight, state, "belly", c.color("belly"), s.bellyDirt);
        if (c.on("chest")) draw(poseStack, collector, packedLight, state, "chest", c.color("chest"), s.chestDirt);
        if (c.on("wet")) {
            draw(poseStack, collector, packedLight, state, "wetlegs", c.color("wet"), s.wetLegs);
            draw(poseStack, collector, packedLight, state, "wetbody", c.color("wet"), s.wetBody);
        }
        if (c.on("stone")) draw(poseStack, collector, packedLight, state, "stone", c.color("stone"), s.stoneDust);
        if (c.on("hit")) draw(poseStack, collector, packedLight, state, "dust", c.color("hit"), s.dust);
    }

    private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light,
                      AvatarRenderState state, String base, String color, float amount) {
        if (amount < 0.05f) return;
        int level = Math.min(3, (int) Math.ceil(amount * 3f)); // 1..3
        collector.submitModel(this.getParentModel(), state, poseStack,
                RenderTypes.entityTranslucent(DirtySkinMod.texture(base, color, level)),
                light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
}
