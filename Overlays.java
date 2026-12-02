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

    static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** breast = true for the Female Gender Mod breast model (only chest-area effects). */
    public static List<Overlay> forPlayer(SkinState s, boolean breast) {
        DirtyConfig c = DirtyConfig.INSTANCE;
        List<Overlay> out = new ArrayList<>(10);
        if (!c.enabled) return out;

        int dirt = s.dirtRgb(c.colorRgb("dirt"));
        int wet = c.colorRgb("wet");
        // 4-frame animation: droplets and drips run down. Each player is a bit out of sync.
        int frame = ((DirtySkinMod.animTick / 7) + s.animSeed) & 3;

        if (!breast) {
            if (c.on("dirt")) add(out, "legs", dirt, s.legDirt, -1);
            if (c.on("belly")) add(out, "belly", dirt, s.bellyDirt, -1);
        }
        if (c.on("chest")) add(out, "chest", dirt, s.chestDirt, -1);
        if (c.on("wet")) {
            if (!breast) add(out, "wetlegs", wet, s.wetLegs, s.wetLegs > 0.25f ? frame : 0);
            add(out, "wetbody", wet, s.wetBody, s.wetBody > 0.25f ? frame : 0);
        }
        if (!breast && c.on("stone")) add(out, "stone", c.colorRgb("stone"), s.stoneDust, -1);
        if (c.on("soot")) add(out, "soot", c.colorRgb("soot"), s.soot, -1);
        if (!breast && c.on("sweat")) add(out, "sweat", c.colorRgb("sweat"), s.sweat, s.sweat > 0.25f ? frame : 0);
        if (!breast && c.on("blood")) {
            // each wound has its own mask and dries on its own: fresh color -> dried color
            for (SkinState.Wound w : s.wounds) {
                int bloodRgb = lerp(c.colorRgb("blood"), c.colorRgb("blooddry"), 1f - w.wet);
                float a = Math.max(0f, Math.min(1f, w.amount * 1.4f));
                if (a > 0.02f) out.add(new Overlay(DirtySkinMod.bloodMask(w.mask), bloodRgb, a));
            }
        }
        if (c.on("hit")) add(out, "dust", c.colorRgb("hit"), s.dust, -1);
        return out;
    }

    /**
     * Smooth strength: textures come in 3 nested levels. Between two levels the next one fades in
     * on top of the current one, so the effect grows and fades out gradually.
     * frame >= 0 means the effect has 4 animation frames.
     */
    private static void add(List<Overlay> out, String base, int rgb, float amount, int frame) {
        if (amount < 0.02f) return;
        float x = Math.min(1f, amount) * 3f;
        int lower = (int) Math.floor(x);   // 0..3
        float t = x - lower;
        if (lower >= 1) {
            out.add(new Overlay(tex(base, lower, frame), rgb, 1f));
        }
        if (lower < 3 && t > 0.02f) {
            out.add(new Overlay(tex(base, lower + 1, frame), rgb, t));
        }
    }

    private static Identifier tex(String base, int level, int frame) {
        return frame < 0 ? DirtySkinMod.texture(base, level) : DirtySkinMod.textureFrame(base, level, frame);
    }
}
