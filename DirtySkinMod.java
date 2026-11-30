package com.example.dirtyskin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DirtySkinMod implements ClientModInitializer {
    public static final String MOD_ID = "dirtyskin";

    // ---- tuning (per tick, 20 ticks = 1 second) ----
    static final float LEG_GAIN = 0.009f;
    static final float LEG_GAIN_SPRINT = 1.5f;
    static final float BELLY_GAIN = 0.002f;
    static final float CRAWL_GAIN = 0.03f;
    static final float CHEST_GAIN_CRAWL = 0.02f;
    static final float CHEST_GAIN_WALK = 0.0005f;
    static final float DIRT_DECAY = 0.0001f;
    static final float STONE_GAIN = 0.006f;     // small dust
    static final float STONE_MAX = 0.6f;        // never gets heavy
    static final float STONE_DECAY = 0.0004f;
    static final float WASH = 0.025f;           // water washes everything off in ~2 sec
    static final float WET_DRY = 0.0015f;
    static final float DUST_DECAY = 0.01f;

    /** Keyed by entity id. */
    public static final Map<Integer, SkinState> STATES = new ConcurrentHashMap<>();

    public static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public void onInitializeClient() {
        DirtyConfig.load();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null) {
                STATES.clear();
                return;
            }
            for (AbstractClientPlayer p : mc.level.players()) {
                tick(p);
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerCommands(dispatcher));
        // The render layer is added by LivingEntityRendererMixin.
    }

    // ---------- /dirtyskin ----------
    private static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = LiteralArgumentBuilder.literal("dirtyskin");
        root.executes(ctx -> {
            status(ctx.getSource());
            return 1;
        });

        for (String eff : DirtyConfig.EFFECTS) {
            LiteralArgumentBuilder<FabricClientCommandSource> e = LiteralArgumentBuilder.literal(eff);
            e.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("on").executes(ctx -> {
                DirtyConfig.get().byName(eff).enabled = true;
                DirtyConfig.save();
                ctx.getSource().sendFeedback(Component.literal("Dirty Skin: " + eff + " ВКЛ"));
                return 1;
            }));
            e.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("off").executes(ctx -> {
                DirtyConfig.get().byName(eff).enabled = false;
                DirtyConfig.save();
                ctx.getSource().sendFeedback(Component.literal("Dirty Skin: " + eff + " ВЫКЛ"));
                return 1;
            }));
            LiteralArgumentBuilder<FabricClientCommandSource> color = LiteralArgumentBuilder.literal("color");
            for (String col : DirtyConfig.COLORS) {
                color.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal(col).executes(ctx -> {
                    DirtyConfig cfg = DirtyConfig.get();
                    cfg.byName(eff).color = col;
                    if (eff.equals("dirt")) cfg.chest.color = col; // chest follows dirt
                    DirtyConfig.save();
                    ctx.getSource().sendFeedback(Component.literal("Dirty Skin: " + eff + " цвет = " + col));
                    return 1;
                }));
            }
            e.then(color);
            root.then(e);
        }

        root.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("reset").executes(ctx -> {
            DirtyConfig.get().reset();
            DirtyConfig.save();
            ctx.getSource().sendFeedback(Component.literal("Dirty Skin: настройки сброшены"));
            return 1;
        }));

        dispatcher.register(root);
    }

    private static void status(FabricClientCommandSource src) {
        DirtyConfig c = DirtyConfig.get();
        src.sendFeedback(Component.literal("Dirty Skin — /dirtyskin <эффект> on|off|color <цвет>, /dirtyskin reset"));
        for (String eff : DirtyConfig.EFFECTS) {
            DirtyConfig.Effect e = c.byName(eff);
            src.sendFeedback(Component.literal(" " + eff + ": " + (e.enabled ? "ВКЛ" : "ВЫКЛ") + ", цвет " + e.color));
        }
        src.sendFeedback(Component.literal("Цвета: " + String.join(", ", DirtyConfig.COLORS)));
    }

    // ---------- logic ----------
    private static boolean isDirty(BlockState b) {
        return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND)
                || b.is(Blocks.GRAVEL) || b.is(Blocks.CLAY) || b.is(Blocks.MUD);
    }

    private static boolean isStone(BlockState b) {
        return b.is(BlockTags.BASE_STONE_OVERWORLD)
                || b.is(Blocks.COBBLESTONE) || b.is(Blocks.MOSSY_COBBLESTONE)
                || b.is(Blocks.COBBLED_DEEPSLATE);
    }

    private static void tick(AbstractClientPlayer p) {
        SkinState s = STATES.computeIfAbsent(p.getId(), k -> new SkinState());
        DirtyConfig cfg = DirtyConfig.get();

        BlockState below = p.level().getBlockState(p.blockPosition().below());
        BlockState at = p.level().getBlockState(p.blockPosition());
        boolean dirtyGround = isDirty(below) || isDirty(at);
        boolean stoneGround = isStone(below);
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.0004 && p.onGround();
        boolean crawling = p.isVisuallyCrawling();

        // --- DIRT (legs often, belly rarely, chest when crawling) ---
        if (dirtyGround && moving && !p.isInWater()) {
            float gain = LEG_GAIN * (p.isSprinting() ? LEG_GAIN_SPRINT : 1f);
            s.legDirt = Math.min(1f, s.legDirt + gain);
            s.bellyDirt = Math.min(1f, s.bellyDirt + BELLY_GAIN);
            s.chestDirt = Math.min(1f, s.chestDirt + CHEST_GAIN_WALK);
        }
        if (crawling && dirtyGround) {
            s.bellyDirt = Math.min(1f, s.bellyDirt + CRAWL_GAIN);
            s.legDirt = Math.min(1f, s.legDirt + CRAWL_GAIN);
            s.chestDirt = Math.min(1f, s.chestDirt + CHEST_GAIN_CRAWL);
        }
        if (below.is(Blocks.MUD) && moving) {
            s.legDirt = Math.min(1f, s.legDirt + 0.012f);
        }
        s.legDirt = Math.max(0f, s.legDirt - DIRT_DECAY);
        s.bellyDirt = Math.max(0f, s.bellyDirt - DIRT_DECAY);
        s.chestDirt = Math.max(0f, s.chestDirt - DIRT_DECAY);

        // --- STONE DUST on legs ---
        if (stoneGround && moving && !p.isInWater()) {
            s.stoneDust = Math.min(STONE_MAX, s.stoneDust + STONE_GAIN);
        }
        s.stoneDust = Math.max(0f, s.stoneDust - STONE_DECAY);

        // --- WATER ---
        if (p.isInWater()) {
            s.wasInWater = true;
            s.wet = 1f;
            boolean washing = s.legDirt > 0.05f || s.bellyDirt > 0.05f
                    || s.chestDirt > 0.05f || s.stoneDust > 0.05f;
            s.legDirt = Math.max(0f, s.legDirt - WASH);
            s.bellyDirt = Math.max(0f, s.bellyDirt - WASH);
            s.chestDirt = Math.max(0f, s.chestDirt - WASH);
            s.stoneDust = Math.max(0f, s.stoneDust - WASH);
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
            if (cfg.wet.enabled && s.wet > 0.3f && p.tickCount % 6 == 0) {
                p.level().addParticle(ParticleTypes.FALLING_WATER,
                        p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        p.getY() + p.getRandom().nextDouble() * 1.5,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.5,
                        0, 0, 0);
            }
        }

        // --- HIT: dust ---
        if (p.hurtTime > 0 && p.hurtTime > s.lastHurtTime) {
            s.dust = 1f;
        }
        s.lastHurtTime = p.hurtTime;
        s.dust = Math.max(0f, s.dust - DUST_DECAY);
    }
}
