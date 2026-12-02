package com.example.dirtyskin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DirtySkinMod implements ClientModInitializer {
    public static final String MOD_ID = "dirtyskin";

    /** Keyed by entity id. */
    public static final Map<Integer, SkinState> STATES = new ConcurrentHashMap<>();
    private static final Map<String, Identifier> TEXTURES = new ConcurrentHashMap<>();

    /** Set by /dirtyskin gui; the screen opens on the next tick (after the chat closes). */
    public static volatile boolean openGui = false;

    /** Counts client ticks; drives the drip animations. */
    public static int animTick = 0;

    /** Overlay mask texture: effect name + level (1..3). */
    public static Identifier texture(String base, int level) {
        return named(base + "_" + level);
    }

    /** Animated overlay mask: effect name + level (1..3) + frame (0..3). */
    public static Identifier textureFrame(String base, int level, int frame) {
        return named(base + "_" + level + "_f" + frame);
    }

    /** One of the 11 blood masks (idx 0..10). */
    public static Identifier bloodMask(int idx) {
        return named("bloodmask_" + idx);
    }

    private static void washBlood(SkinState s, float amount) {
        for (SkinState.Wound w : s.wounds) {
            w.amount -= amount;
        }
    }

    private static Identifier named(String name) {
        return TEXTURES.computeIfAbsent(name, n ->
                Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/" + n + ".png"));
    }

    @Override
    public void onInitializeClient() {
        DirtyConfig.INSTANCE.save(); // makes sure the config file exists
        DirtyCommands.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            animTick++;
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

    /** Dirt color of the ground, tinted by the biome (swamps are murky, jungles are mossy). */
    private static int groundColor(DirtyConfig cfg, String ground, AbstractClientPlayer p) {
        int rgb = cfg.colorRgb(ground);
        if (!"dirt".equals(ground) && !"mud".equals(ground)) return rgb;
        Holder<Biome> biome = p.level().getBiome(p.blockPosition());
        if (biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
            return Overlays.lerp(rgb, 0x4F5B2E, 0.5f);
        }
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return Overlays.lerp(rgb, 0x5F7F32, 0.35f);
        }
        return rgb;
    }

    private static boolean isColdBiome(AbstractClientPlayer p) {
        Holder<Biome> b = p.level().getBiome(p.blockPosition());
        return b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.ICE_SPIKES) || b.is(Biomes.SNOWY_TAIGA)
                || b.is(Biomes.SNOWY_SLOPES) || b.is(Biomes.FROZEN_PEAKS) || b.is(Biomes.JAGGED_PEAKS)
                || b.is(Biomes.GROVE) || b.is(Biomes.FROZEN_RIVER) || b.is(Biomes.FROZEN_OCEAN)
                || b.is(Biomes.DEEP_FROZEN_OCEAN) || b.is(Biomes.SNOWY_BEACH);
    }

    /** A small puff of steam in front of the face. */
    private static void spawnBreath(AbstractClientPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        p.level().addParticle(ParticleTypes.CLOUD,
                eye.x + look.x * 0.45, eye.y - 0.2 + look.y * 0.45, eye.z + look.z * 0.45,
                look.x * 0.03, 0.015, look.z * 0.03);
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

    /** Crumbs of the block under the feet kicking up. */
    private static void spawnGround(AbstractClientPlayer p, BlockState ground, int count) {
        BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        for (int i = 0; i < count; i++) {
            p.level().addParticle(crumbs,
                    p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                    p.getY() + 0.1,
                    p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                    (p.getRandom().nextDouble() - 0.5) * 0.15, 0.12,
                    (p.getRandom().nextDouble() - 0.5) * 0.15);
        }
    }

    private static void tick(AbstractClientPlayer p) {
        SkinState s = STATES.computeIfAbsent(p.getId(), k -> {
            SkinState n = new SkinState();
            n.animSeed = k;
            return n;
        });
        DirtyConfig cfg = DirtyConfig.INSTANCE;
        float gain = cfg.gainMul();
        float decay = cfg.decayMul();
        float dry = cfg.dryMul();
        float fade = cfg.bloodFadeMul();
        boolean particles = cfg.on("particles");
        boolean sounds = cfg.on("sounds");

        BlockState below = p.level().getBlockState(p.blockPosition().below());
        String ground = groundKey(below);
        boolean stoneGround = isStone(below);
        boolean onGround = p.onGround();
        double dy = p.getDeltaMovement().y;
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.0004 && onGround;
        boolean inWater = p.isInWater();
        boolean rain = !inWater && p.level().isRainingAt(p.blockPosition());

        // --- LANDING: crumbs fly and the legs get a dirt splash ---
        if (onGround && !s.prevOnGround && s.prevDy < -0.55 && ground != null && !inWater) {
            s.legDirt = Math.min(1f, s.legDirt + 0.1f * gain);
            if (particles) spawnGround(p, below, 10);
        }
        s.prevOnGround = onGround;
        s.prevDy = dy;

        // --- DIRT (first version's numbers x style speed; mud is twice as fast) ---
        if (ground != null && moving && !inWater) {
            float mult = "mud".equals(ground) ? 2f : 1f;
            s.legDirt = Math.min(1f, s.legDirt + 0.004f * mult * gain);   // legs: often
            if (p.getRandom().nextFloat() < 0.01f) {                       // belly: rarely
                s.bellyDirt = Math.min(1f, s.bellyDirt + 0.05f * gain);
            }
            if (p.getRandom().nextFloat() < 0.01f) {                       // chest: rarely
                s.chestDirt = Math.min(1f, s.chestDirt + 0.05f * gain);
            }
            s.blendDirt(groundColor(cfg, ground, p), 0.03f);
            if (particles && p.isSprinting() && p.getRandom().nextFloat() < 0.35f) {
                spawnGround(p, below, 1);
            }
        }
        if (p.isVisuallyCrawling() && ground != null) {
            s.bellyDirt = Math.min(1f, s.bellyDirt + 0.01f * gain);
            s.chestDirt = Math.min(1f, s.chestDirt + 0.012f * gain);
            s.blendDirt(groundColor(cfg, ground, p), 0.03f);
        }
        s.legDirt = Math.max(0f, s.legDirt - 0.0002f * decay);
        s.bellyDirt = Math.max(0f, s.bellyDirt - 0.0001f * decay);
        s.chestDirt = Math.max(0f, s.chestDirt - 0.0001f * decay);
        if (s.legDirt < 0.02f && s.bellyDirt < 0.02f && s.chestDirt < 0.02f) {
            s.resetDirtColor(); // clean again: the next dirt takes the new ground color right away
        }

        // --- SQUELCH: walking in mud, or with muddy wet legs ---
        if (sounds && moving && !inWater && p.tickCount % (p.isSprinting() ? 5 : 8) == 0
                && ("mud".equals(ground) || (s.legDirt > 0.5f && s.wetLegs > 0.3f))) {
            p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.MUD_STEP,
                    SoundSource.PLAYERS, 0.4f, 0.6f + p.getRandom().nextFloat() * 0.2f, false);
        }

        // --- STONE DUST: a little light dust on the legs (never above level 2) ---
        if (stoneGround && moving && !inWater) {
            s.stoneDust = Math.min(0.66f, s.stoneDust + 0.006f * gain);
        }
        s.stoneDust = Math.max(0f, s.stoneDust - 0.0004f * decay);

        // --- SOOT: from fire and lava, stays until washed off ---
        if (p.isInLava()) {
            s.soot = Math.min(1f, s.soot + 0.03f);
        } else if (p.isOnFire()) {
            s.soot = Math.min(1f, s.soot + 0.012f);
        }
        s.soot = Math.max(0f, s.soot - 0.0002f * decay);

        // --- WATER ---
        if (inWater) {
            // legs get wet in any water, the whole body only when deeper than a puddle
            s.wetLegs = 1f;
            if (p.isUnderWater() || p.getFluidHeight(FluidTags.WATER) >= 1.2) {
                s.wetBody = 1f;
            }
            // water washes everything off
            s.legDirt = Math.max(0f, s.legDirt - 0.01f);
            s.bellyDirt = Math.max(0f, s.bellyDirt - 0.01f);
            s.chestDirt = Math.max(0f, s.chestDirt - 0.01f);
            s.stoneDust = Math.max(0f, s.stoneDust - 0.01f);
            s.soot = Math.max(0f, s.soot - 0.006f);
            washBlood(s, 0.002f);
        } else {
            // leaving the water: a burst of splashes
            if (s.wasInWater && particles) {
                for (int i = 0; i < 12; i++) {
                    p.level().addParticle(ParticleTypes.SPLASH,
                            p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.8,
                            p.getY() + p.getRandom().nextDouble() * 1.0,
                            p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.8,
                            0, 0.1, 0);
                }
            }
            if (rain) {
                // rain: you get wet (not drenched) and dirt slowly washes off
                if (s.wetLegs < 0.75f) s.wetLegs = Math.min(0.75f, s.wetLegs + 0.006f);
                if (s.wetBody < 0.75f) s.wetBody = Math.min(0.75f, s.wetBody + 0.006f);
                s.legDirt = Math.max(0f, s.legDirt - 0.0015f);
                s.bellyDirt = Math.max(0f, s.bellyDirt - 0.0015f);
                s.chestDirt = Math.max(0f, s.chestDirt - 0.0015f);
                s.stoneDust = Math.max(0f, s.stoneDust - 0.002f);
                s.soot = Math.max(0f, s.soot - 0.0008f);
                washBlood(s, 0.0004f);
            } else {
                s.wetLegs = Math.max(0f, s.wetLegs - 0.0015f * dry); // ~30 sec to dry
                s.wetBody = Math.max(0f, s.wetBody - 0.0015f * dry);
            }
            boolean bodyWet = s.wetBody > 0.3f;
            if ((bodyWet || s.wetLegs > 0.3f) && p.tickCount % 6 == 0) {
                double top = bodyWet ? 1.5 : 0.7;
                p.level().addParticle(ParticleTypes.FALLING_WATER,
                        p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        p.getY() + p.getRandom().nextDouble() * top,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        0, 0, 0);
            }
            // soft drip sound while you are soaked
            if (sounds && (s.wetBody > 0.4f || s.wetLegs > 0.4f) && p.tickCount % 40 == 0
                    && p.getRandom().nextFloat() < 0.6f) {
                p.level().playLocalSound(p.getX(), p.getY(), p.getZ(),
                        SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.PLAYERS,
                        0.15f, 1.1f + p.getRandom().nextFloat() * 0.3f, false);
            }
        }
        s.wasInWater = inWater;

        // --- COLD biome check, once a second ---
        if ((p.tickCount + s.animSeed) % 20 == 0) s.cold = isColdBiome(p);

        // --- SWEAT: builds up while sprinting (slower in the cold), then dries ---
        if (p.isSprinting() && !inWater) {
            s.sweat = Math.min(1f, s.sweat + 0.0025f * gain * (s.cold ? 0.5f : 1f));
        }
        s.sweat = Math.max(0f, s.sweat - 0.0007f * dry);
        if (inWater) s.sweat = Math.max(0f, s.sweat - 0.01f);

        // --- BREATH: a puff of steam in the cold, more often when running or sweaty ---
        if (s.cold && !inWater && cfg.on("breath")) {
            int period = p.isSprinting() ? 24 : 64;
            if (s.sweat > 0.5f) period = Math.min(period, 32);
            if ((p.tickCount + s.animSeed) % period == 0) spawnBreath(p);
        }

        // --- HIT: dust + blood, strength depends on how much health was lost ---
        float hp = p.getHealth();
        if (s.lastHealth >= 0f && hp < s.lastHealth - 0.01f) {
            float lost = s.lastHealth - hp;
            float strength = Math.min(1f, Math.max(0.2f, lost / 10f)); // 2 hp -> light, 10+ hp -> full
            s.dust = Math.max(s.dust, strength);
            // blood: every hit adds a stain, it dries and then stays for a long time
            SkinState.Wound w = new SkinState.Wound();
            w.mask = p.getRandom().nextInt(11);
            w.amount = Math.min(1f, 0.45f + lost / 10f);
            s.wounds.add(w);
            if (s.wounds.size() > 4) s.wounds.remove(0);
            if (cfg.on("blood") && particles) {
                spawnBlood(p, Math.min(8, 2 + (int) lost));
            }
        }
        s.lastHealth = hp;
        s.dust = Math.max(0f, s.dust - 0.01f); // ~5 sec

        // --- BLOOD: dries in ~1 minute, fades over ~15 minutes ---
        boolean freshWound = false;
        for (Iterator<SkinState.Wound> it = s.wounds.iterator(); it.hasNext(); ) {
            SkinState.Wound w = it.next();
            w.wet = Math.max(0f, w.wet - 1f / 1200f);
            w.amount -= 0.00005f * fade;
            if (w.wet > 0.4f && w.amount > 0.25f) freshWound = true;
            if (w.amount <= 0.02f) it.remove();
        }
        if (freshWound && p.tickCount % 8 == 0 && cfg.on("blood") && particles) {
            spawnBlood(p, 1); // fresh blood drips
        }
    }
}
