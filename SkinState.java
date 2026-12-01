package com.example.dirtyskin;

/** Per-player visual state (all values 0..1). */
public class SkinState {
    public float legDirt;
    public float bellyDirt;
    public float chestDirt;
    public float wetLegs;
    public float wetBody;
    public float dust;       // gray dust after taking damage
    public float stoneDust;  // light dust on legs from stone
    public float lastHealth = -1f;
}
