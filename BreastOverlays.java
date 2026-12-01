package com.example.dirtyskin;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Which overlay textures should be drawn on the Female Gender Mod breast model for a player. */
public final class BreastOverlays {
    private BreastOverlays() {
    }

    public static List<Identifier> textures(Object state) {
        if (!(state instanceof EntityRenderState es)) return List.of();
        DirtyConfig c = DirtyConfig.INSTANCE;
        if (!c.enabled) return List.of();
        SkinState s = DirtySkinMod.STATES.get(es.id);
        if (s == null) return List.of();

        List<Identifier> out = new ArrayList<>(3);
        if (c.on("chest")) add(out, "chest", c.color("chest"), s.chestDirt);
        if (c.on("wet")) add(out, "wetbody", c.color("wet"), s.wetBody);
        if (c.on("hit")) add(out, "dust", c.color("hit"), s.dust);
        return out;
    }

    private static void add(List<Identifier> out, String base, String color, float amount) {
        if (amount < 0.05f) return;
        int level = Math.min(3, (int) Math.ceil(amount * 3f));
        out.add(DirtySkinMod.texture(base, color, level));
    }
}
