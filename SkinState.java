package com.example.dirtyskin;

/** Per-player visual state (all amounts 0..1). */
public class SkinState {
    public float legDirt;
    public float bellyDirt;
    public float chestDirt;
    public float wetLegs;
    public float wetBody;
    public float dust;       // dust after taking damage
    public float stoneDust;  // light dust on legs from stone
    public float soot;       // soot after fire / lava
    public float blood;      // blood stains after taking damage (stay for minutes)
    public float bloodWet;   // 1 = fresh, 0 = dried (color goes from fresh to dried)
    public float lastHealth = -1f;

    // current dirt color; slowly blends toward the color of the ground you walk on
    private float dirtR = -1f, dirtG, dirtB;

    public void blendDirt(int rgb, float k) {
        float tr = (rgb >> 16) & 255, tg = (rgb >> 8) & 255, tb = rgb & 255;
        if (dirtR < 0f) {
            dirtR = tr;
            dirtG = tg;
            dirtB = tb;
            return;
        }
        dirtR += (tr - dirtR) * k;
        dirtG += (tg - dirtG) * k;
        dirtB += (tb - dirtB) * k;
    }

    public void resetDirtColor() {
        dirtR = -1f;
    }

    public int dirtRgb(int fallback) {
        if (dirtR < 0f) return fallback;
        return ((int) dirtR << 16) | ((int) dirtG << 8) | (int) dirtB;
    }
}
