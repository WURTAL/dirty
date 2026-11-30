package com.example.dirtyskin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DirtySkinMod implements ClientModInitializer {
    public static final String MOD_ID = "dirtyskin";

    /** Keyed by entity id. */
    public static final Map<Integer, SkinState> STATES = new ConcurrentHashMap<>();

    public static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null) {
                STATES.clear();
                return;
            }
            for (AbstractClientPlayer p : mc.level.players()) {
                tick(p);
            }
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
                (entityType, renderer, helper, context) -> {
                    if (renderer instanceof AvatarRenderer) {
                        helper.register(new DirtyOverlayLayer((AvatarRenderer) renderer));
                    }
                });
    }

    private static void tick(AbstractClientPlayer p) {
        SkinState s = STATES.computeIfAbsent(p.getId(), k -> new SkinState());

        BlockState below = p.level().getBlockState(p.blockPosition().below());
        boolean dirtyGround = below.is(BlockTags.DIRT) || below.is(BlockTags.SAND);
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.0004 && p.onGround();

        // --- DIRT ---
        if (dirtyGround && moving && !p.isInWater()) {
            s.legDirt = Math.min(1f, s.legDirt + 0.004f);          // legs: often
            if (p.getRandom().nextFloat() < 0.01f) {                // belly: rarely
                s.bellyDirt = Math.min(1f, s.bellyDirt + 0.05f);
            }
        }
        if (p.isVisuallyCrawling() && dirtyGround) {
            s.bellyDirt = Math.min(1f, s.bellyDirt + 0.01f);
        }
        s.legDirt = Math.max(0f, s.legDirt - 0.0002f);
        s.bellyDirt = Math.max(0f, s.bellyDirt - 0.0001f);

        // --- WATER ---
        if (p.isInWater()) {
            s.wasInWater = true;
            s.wet = 1f;
            s.legDirt = Math.max(0f, s.legDirt - 0.01f);
            s.bellyDirt = Math.max(0f, s.bellyDirt - 0.01f);
        } else {
            s.wasInWater = false;
            s.wet = Math.max(0f, s.wet - 0.0015f); // ~30 sec to dry
            if (s.wet > 0.3f && p.tickCount % 6 == 0) {
                p.level().addParticle(ParticleTypes.FALLING_WATER,
                        p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        p.getY() + p.getRandom().nextDouble() * 1.5,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        0, 0, 0);
            }
        }

        // --- HIT: gray dust ---
        if (p.hurtTime > 0 && p.hurtTime > s.lastHurtTime) {
            s.dust = 1f;
        }
        s.lastHurtTime = p.hurtTime;
        s.dust = Math.max(0f, s.dust - 0.01f); // ~5 sec
    }
}
