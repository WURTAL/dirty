package com.example.dirtyskin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DirtySkinMod implements ClientModInitializer {
    public static final String MOD_ID = "dirtyskin";

    /** Keyed by entity id. */
    public static final Map<Integer, SkinState> STATES = new ConcurrentHashMap<>();
    private static final Map<String, Identifier> TEXTURES = new ConcurrentHashMap<>();

    /** Set by /dirtyskin gui; the screen opens on the next tick (after the chat closes). */
    public static volatile boolean openGui = false;

    /** Overlay mask texture: effect name + level (1..3). */
    public static Identifier texture(String base, int level) {
        String name = base + "_" + level;
        return TEXTURES.computeIfAbsent(name, n ->
                Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/" + n + ".png"));
    }

    @Override
    public void onInitializeClient() {
        DirtyConfig.INSTANCE.save(); // makes sure the config file exists
        DirtyCommands.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (openGui && mc.gui.screen() == null) {
                openGui = false;
                mc.gui.setScreen(new DirtyConfigScreen(null));
            }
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

    /** Which kind of ground this is (config color key), or null if it does not make you dirty. */
    private static String groundKey(BlockState b) {
        if (b.is(Blocks.RED_SAND)) return "redsand";
        if (b.is(BlockTags.SAND)) return "sand";
        if (b.is(Blocks.MUD) || b.is(Blocks.MUDDY_MANGROVE_ROOTS) || b.is(Blocks.CLAY)) return "mud";
        if (b.is(BlockTags.DIRT)) return "dirt";
        return null;
    }

    private static boolean isStone(BlockState b) {
        return b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(BlockTags.STONE_BRICKS)
                || b.is(Blocks.COBBLESTONE) || b.is(Blocks.MOSSY_COBBLESTONE)
                || b.is(Blocks.COBBLED_DEEPSLATE) || b.is(Blocks.DEEPSLATE);
    }

    private static void spawnBlood(AbstractClientPlayer p, int count) {
        BlockParticleOption drop = new BlockParticleOption(ParticleTypes.BLOCK,
                Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int i = 0; i < count; i++) {
            p.level().addParticle(drop,
                    p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                    p.getY() + 0.4 + p.getRandom().nextDouble() * 1.2,
                    p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                    0, 0, 0);
        }
    }

    private static void tick(AbstractClientPlayer p) {
        SkinState s = STATES.computeIfAbsent(p.getId(), k -> new SkinState());
        DirtyConfig cfg = DirtyConfig.INSTANCE;

        BlockState below = p.level().getBlockState(p.blockPosition().below());
        String ground = groundKey(below);
        boolean dirtyGround = ground != null;
        boolean stoneGround = isStone(below);
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.0004 && p.onGround();
        boolean inWater = p.isInWater();

        // --- DIRT (same numbers as the first version; mud is twice as fast) ---
        if (dirtyGround && moving && !inWater) {
            float mult = "mud".equals(ground) ? 2f : 1f;
            s.legDirt = Math.min(1f, s.legDirt + 0.004f * mult);   // legs: often
            if (p.getRandom().nextFloat() < 0.01f) {                // belly: rarely
                s.bellyDirt = Math.min(1f, s.bellyDirt + 0.05f);
            }
            if (p.getRandom().nextFloat() < 0.01f) {                // chest: rarely
                s.chestDirt = Math.min(1f, s.chestDirt + 0.05f);
            }
            s.blendDirt(cfg.colorRgb(ground), 0.03f);
        }
        if (p.isVisuallyCrawling() && dirtyGround) {
            s.bellyDirt = Math.min(1f, s.bellyDirt + 0.01f);
            s.chestDirt = Math.min(1f, s.chestDirt + 0.012f);
            s.blendDirt(cfg.colorRgb(ground), 0.03f);
        }
        s.legDirt = Math.max(0f, s.legDirt - 0.0002f);
        s.bellyDirt = Math.max(0f, s.bellyDirt - 0.0001f);
        s.chestDirt = Math.max(0f, s.chestDirt - 0.0001f);
        if (s.legDirt < 0.02f && s.bellyDirt < 0.02f && s.chestDirt < 0.02f) {
            s.resetDirtColor(); // clean again: the next dirt takes the new ground color right away
        }

        // --- STONE DUST: a little light dust on the legs (never above level 2) ---
        if (stoneGround && moving && !inWater) {
            s.stoneDust = Math.min(0.66f, s.stoneDust + 0.006f);
        }
        s.stoneDust = Math.max(0f, s.stoneDust - 0.0004f);

        // --- SOOT: from fire and lava, stays until washed off ---
        if (p.isInLava()) {
            s.soot = Math.min(1f, s.soot + 0.03f);
        } else if (p.isOnFire()) {
            s.soot = Math.min(1f, s.soot + 0.012f);
        }
        s.soot = Math.max(0f, s.soot - 0.0002f);

        // --- WATER ---
        if (inWater) {
            // legs get wet in any water, the whole body only when deeper than a puddle
            s.wetLegs = 1f;
            if (p.isUnderWater() || p.getFluidHeight(FluidTags.WATER) >= 1.2) {
                s.wetBody = 1f;
            }
            // water washes dirt off
            s.legDirt = Math.max(0f, s.legDirt - 0.01f);
            s.bellyDirt = Math.max(0f, s.bellyDirt - 0.01f);
            s.chestDirt = Math.max(0f, s.chestDirt - 0.01f);
            s.stoneDust = Math.max(0f, s.stoneDust - 0.01f);
            s.soot = Math.max(0f, s.soot - 0.006f);
        } else {
            s.wetLegs = Math.max(0f, s.wetLegs - 0.0015f); // ~30 sec to dry
            s.wetBody = Math.max(0f, s.wetBody - 0.0015f);
            boolean bodyWet = s.wetBody > 0.3f;
            if ((bodyWet || s.wetLegs > 0.3f) && p.tickCount % 6 == 0) {
                double top = bodyWet ? 1.5 : 0.7;
                p.level().addParticle(ParticleTypes.FALLING_WATER,
                        p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        p.getY() + p.getRandom().nextDouble() * top,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        0, 0, 0);
            }
        }

        // --- HIT: dust, strength depends on how much health was lost ---
        float hp = p.getHealth();
        if (s.lastHealth >= 0f && hp < s.lastHealth - 0.01f) {
            float lost = s.lastHealth - hp;
            float strength = Math.min(1f, Math.max(0.2f, lost / 10f)); // 2 hp -> light, 10+ hp -> full
            s.dust = Math.max(s.dust, strength);
            // blood: every hit adds a stain, it dries and then stays for a long time
            s.blood = Math.min(1f, s.blood + Math.max(0.12f, lost / 10f));
            s.bloodWet = 1f;
            if (cfg.on("blood") && cfg.on("particles")) {
                spawnBlood(p, Math.min(8, 2 + (int) lost));
            }
        }
        s.lastHealth = hp;
        s.dust = Math.max(0f, s.dust - 0.01f); // ~5 sec

        // --- BLOOD: dries in ~1 minute, fades over ~15 minutes, water washes it off ---
        s.bloodWet = Math.max(0f, s.bloodWet - 1f / 1200f);
        s.blood = Math.max(0f, s.blood - 0.00005f);
        if (inWater) s.blood = Math.max(0f, s.blood - 0.002f);
        if (s.bloodWet > 0.4f && s.blood > 0.25f && p.tickCount % 8 == 0
                && cfg.on("blood") && cfg.on("particles")) {
            spawnBlood(p, 1); // fresh blood drips
        }
    }
}
