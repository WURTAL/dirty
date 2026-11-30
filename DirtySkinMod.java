package com.example.dirtyskin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DirtySkinMod implements ClientModInitializer {
    public static final String MOD_ID = "dirtyskin";

    // ---- tuning (per tick, 20 ticks = 1 second) ----
    static final float LEG_GAIN = 0.009f;      // legs fill in ~6-7 sec of walking on dirt
    static final float LEG_GAIN_SPRINT = 1.5f; // multiplier while sprinting
    static final float BELLY_GAIN = 0.002f;    // belly: slow (rare)
    static final float BELLY_GAIN_CRAWL = 0.03f; // crawling on dirt dirties the belly fast
    static final float DIRT_DECAY = 0.0001f;   // dirt stays for minutes
    static final float WASH = 0.025f;          // water washes dirt off in ~2 sec
    static final float WET_DRY = 0.0010f;      // wet look lasts ~50 sec
    static final float DUST_DECAY = 0.006f;    // hit dust lasts ~8 sec

    /** Keyed by entity id. */
    public static final Map<Integer, SkinState> STATES = new ConcurrentHashMap<>();

    public static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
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
        // The render layer is added by LivingEntityRendererMixin.
    }

    private static boolean isDirty(BlockState b) {
        return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND)
                || b.is(Blocks.GRAVEL) || b.is(Blocks.CLAY) || b.is(Blocks.MUD);
    }

    private static void tick(AbstractClientPlayer p) {
        SkinState s = STATES.computeIfAbsent(p.getId(), k -> new SkinState());

        BlockState below = p.level().getBlockState(p.blockPosition().below());
        BlockState at = p.level().getBlockState(p.blockPosition());
        boolean dirtyGround = isDirty(below) || isDirty(at);
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.0004 && p.onGround();

        // --- DIRT ---
        if (dirtyGround && moving && !p.isInWater()) {
            float gain = LEG_GAIN * (p.isSprinting() ? LEG_GAIN_SPRINT : 1f);
            s.legDirt = Math.min(1f, s.legDirt + gain);
            s.bellyDirt = Math.min(1f, s.bellyDirt + BELLY_GAIN);
        }
        if (p.isVisuallyCrawling() && dirtyGround) {
            s.bellyDirt = Math.min(1f, s.bellyDirt + BELLY_GAIN_CRAWL);
            s.legDirt = Math.min(1f, s.legDirt + BELLY_GAIN_CRAWL);
        }
        // mud blocks stick extra
        if (below.is(Blocks.MUD) && moving) {
            s.legDirt = Math.min(1f, s.legDirt + 0.012f);
        }
        s.legDirt = Math.max(0f, s.legDirt - DIRT_DECAY);
        s.bellyDirt = Math.max(0f, s.bellyDirt - DIRT_DECAY);

        // --- WATER ---
        if (p.isInWater()) {
            s.wasInWater = true;
            s.wet = 1f;
            // water washes dirt off (gradually: levels drop 3 -> 2 -> 1 -> clean)
            boolean washing = s.legDirt > 0.05f || s.bellyDirt > 0.05f;
            s.legDirt = Math.max(0f, s.legDirt - WASH);
            s.bellyDirt = Math.max(0f, s.bellyDirt - WASH);
            if (washing && p.tickCount % 2 == 0) {
                p.level().addParticle(ParticleTypes.SPLASH,
                        p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.6,
                        p.getY() + 0.2 + p.getRandom().nextDouble() * 0.6,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.6,
                        0, 0.05, 0);
            }
        } else {
            s.wasInWater = false;
            s.wet = Math.max(0f, s.wet - WET_DRY);
            if (s.wet > 0.25f && p.tickCount % 4 == 0) {
                p.level().addParticle(ParticleTypes.FALLING_WATER,
                        p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.6,
                        p.getY() + p.getRandom().nextDouble() * 1.6,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.6,
                        0, 0, 0);
            }
        }

        // --- HIT: gray dust over the whole body ---
        if (p.hurtTime > 0 && p.hurtTime > s.lastHurtTime) {
            s.dust = 1f;
        }
        s.lastHurtTime = p.hurtTime;
        s.dust = Math.max(0f, s.dust - DUST_DECAY);
    }
}
