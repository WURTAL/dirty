package com.example.dirtyskin.mixin;

import com.example.dirtyskin.PvpBody;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prepares the render state of your own body: no hat, sleeves, helmet or chest armor, and moved back a bit. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void dirtyskin$body(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (!PvpBody.isLocalBody(state)) return;

        state.showHat = false;
        state.showLeftSleeve = false;
        state.showRightSleeve = false;
        state.headEquipment = ItemStack.EMPTY;
        state.chestEquipment = ItemStack.EMPTY; // chestplate (its sleeves would float) and elytra

        double rad = Math.toRadians(state.bodyRot);
        state.x += Math.sin(rad) * PvpBody.BACK_OFFSET;
        state.z -= Math.cos(rad) * PvpBody.BACK_OFFSET;
    }
}
