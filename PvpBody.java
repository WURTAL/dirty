package com.example.dirtyskin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * First-person body for PvP: your own legs and lower torso are drawn only while you look down.
 * Stage 1: the body shows up, head/arms/helmet/chest armor/items/wings are hidden, the body is moved back.
 */
public final class PvpBody {
    private PvpBody() {
    }

    /** True while the local player's body is being drawn this frame. */
    public static volatile boolean bodyThisFrame = false;

    /** How far (blocks) the body is moved back so the camera is not inside it. */
    public static final double BACK_OFFSET = 0.3;

    public static boolean shouldShowBody() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        DirtyConfig c = DirtyConfig.INSTANCE;
        if (p == null || !c.on("body")) return false;
        if (!mc.options.getCameraType().isFirstPerson()) return false;
        // no body in these situations (clean view for bows, blocking, flying, swimming, riding...)
        if (p.isSpectator() || !p.isAlive() || p.isSleeping() || p.isPassenger()
                || p.isFallFlying() || p.isSwimming() || p.isUsingItem()) {
            return false;
        }
        return p.getXRot() >= c.bodyStartPitch;
    }

    /** Called where the game asks "is the camera detached from the player?". */
    public static boolean decide(boolean detached) {
        bodyThisFrame = !detached && shouldShowBody();
        return detached || bodyThisFrame;
    }

    /** Is this render state the local player's body in first person? */
    public static boolean isLocalBody(Object state) {
        if (!bodyThisFrame || !(state instanceof AvatarRenderState av)) return false;
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && av.id == mc.player.getId()
                && mc.options.getCameraType().isFirstPerson();
    }
}
