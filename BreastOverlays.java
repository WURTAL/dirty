package com.example.dirtyskin;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.util.List;

/** Overlays for the Female Gender Mod breast model of a player. */
public final class BreastOverlays {
    private BreastOverlays() {
    }

    public static List<Overlays.Overlay> overlays(Object state) {
        if (!(state instanceof AvatarRenderState av)) return List.of();
        SkinState s = DirtySkinMod.STATES.get(av.id);
        if (s == null) return List.of();
        return Overlays.forPlayer(s, true);
    }
}
