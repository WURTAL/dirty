package com.example.dirtyskin;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Decides which overlay layers to draw (texture, color, opacity) for a player's current state. */
public final class Overlays {
    private Overlays() {
    }

    public record Overlay(Identifier texture, int rgb, float alpha) {
    }

    /** breast = true for the Female Gender Mod breast model (only chest-area effects). */
    public static List<Overlay> forPlayer(SkinState s, boolean breast) {
        DirtyConfig c = DirtyConfig.INSTANCE;
        List<Overlay> out = new ArrayList<>(8);
        if (!c.enabled) return out;

        int dirt = s.dirtRgb(c.colorRgb("dirt"));
        int wet = c.colorRgb("wet");

        if (!breast) {
            if (c.on("dirt")) add(out, "legs", dirt, s.legDirt);
            if (c.on("belly")) add(out, "belly", dirt, s.bellyDirt);
        }
        if (c.on("chest")) add(out, "chest", dirt, s.chestDirt);
        if (c.on("wet")) {
            if (!breast) add(out, "wetlegs", wet, s.wetLegs);
            add(out, "wetbody", wet, s.wetBody);
        }
        if (!breast && c.on("stone")) add(out, "stone", c.colorRgb("stone"), s.stoneDust);
        if (c.on("soot")) add(out, "soot", c.colorRgb("soot"), s.soot);
        if (!breast && c.on("blood")) {
            int bloodRgb = lerp(c.colorRgb("blood"), c.colorRgb("blooddry"), 1f - s.bloodWet);
            add(out, "blood", bloodRgb, s.blood);
        }
        if (c.on("hit")) add(out, "dust", c.colorRgb("hit"), s.dust);
        return out;
    }

    private static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /**
     * Smooth strength: textures come in 3 nested levels. Between two levels the next one fades in
     * on top of the current one, so the effect grows and fades out gradually.
     */
    private static void add(List<Overlay> out, String base, int rgb, float amount) {
        if (amount < 0.02f) return;
        float x = Math.min(1f, amount) * 3f;
        int lower = (int) Math.floor(x);   // 0..3
        float t = x - lower;
        if (lower >= 1) {
            out.add(new Overlay(DirtySkinMod.texture(base, lower), rgb, 1f));
        }
        if (lower < 3 && t > 0.02f) {
            out.add(new Overlay(DirtySkinMod.texture(base, lower + 1), rgb, t));
        }
    }
}
