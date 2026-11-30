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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws overlay textures over the player's skin (same UV as the skin).
 * Amount (0..1) is shown as 3 texture levels; the color is part of the texture name.
 */
public class DirtyOverlayLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Map<String, Identifier> CACHE = new ConcurrentHashMap<>();

    public DirtyOverlayLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;
        SkinState s = DirtySkinMod.STATES.get(state.id);
        if (s == null) return;
        DirtyConfig c = DirtyConfig.get();

        if (c.dirt.enabled) {
            draw(poseStack, collector, packedLight, state, "dirt_legs", c.dirt.color, s.legDirt);
            draw(poseStack, collector, packedLight, state, "dirt_belly", c.dirt.color, s.bellyDirt);
        }
        if (c.chest.enabled) {
            draw(poseStack, collector, packedLight, state, "dirt_chest", c.chest.color, s.chestDirt);
        }
        if (c.stone.enabled) {
            draw(poseStack, collector, packedLight, state, "stone_dust", c.stone.color, s.stoneDust);
        }
        if (c.wet.enabled) {
            draw(poseStack, collector, packedLight, state, "wet", c.wet.color, s.wet);
        }
        if (c.hit.enabled) {
            draw(poseStack, collector, packedLight, state, "hit_dust", c.hit.color, s.dust);
        }
    }

    private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light,
                      AvatarRenderState state, String base, String color, float amount) {
        if (amount < 0.05f) return;
        int level = Math.min(3, (int) Math.ceil(amount * 3f)); // 1..3
        String name = base + "_" + color + "_" + level;
        Identifier id = CACHE.computeIfAbsent(name, DirtySkinMod::tex);
        collector.submitModel(this.getParentModel(), state, poseStack,
                RenderTypes.entityTranslucent(id),
                light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
}
