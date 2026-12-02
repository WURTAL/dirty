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
    /** Every hit adds a wound: its own random blood mask, drying and fading on its own. */
    public static final class Wound {
        public int mask;          // 0..10, which of the 11 blood masks
        public float amount;      // strength, fades over minutes
        public float wet = 1f;    // 1 = fresh, 0 = dried
    }

    public final java.util.ArrayList<Wound> wounds = new java.util.ArrayList<>();
    public float sweat;      // after running, dries slowly
    public boolean cold;     // standing in a cold (snowy / frozen) biome, checked once a second
    public float lastHealth = -1f;

    public int animSeed;     // keeps animations of different players out of sync
    public boolean wasInWater;
    public boolean prevOnGround;
    public double prevDy;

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
