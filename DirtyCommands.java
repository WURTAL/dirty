package com.example.dirtyskin;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * /dirtyskin on | off
 * /dirtyskin toggle <effect>
 * /dirtyskin color <effect> <color>
 * /dirtyskin status
 * effects: dirt (legs), belly, chest, wet, hit, stone
 */
public class DirtyCommands {

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(literal("dirtyskin")
                        .then(literal("on").executes(c -> master(c.getSource(), true)))
                        .then(literal("off").executes(c -> master(c.getSource(), false)))
                        .then(literal("status").executes(c -> status(c.getSource())))
                        .then(literal("toggle")
                                .then(argument("effect", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(DirtyConfig.EFFECTS, b))
                                        .executes(c -> toggle(c.getSource(),
                                                StringArgumentType.getString(c, "effect")))))
                        .then(literal("color")
                                .then(argument("effect", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(DirtyConfig.EFFECTS, b))
                                        .then(argument("color", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(DirtyConfig.COLORS, b))
                                                .executes(c -> color(c.getSource(),
                                                        StringArgumentType.getString(c, "effect"),
                                                        StringArgumentType.getString(c, "color"))))))));
    }

    private static void say(FabricClientCommandSource src, String msg) {
        src.sendFeedback(Component.literal(msg));
    }

    private static int master(FabricClientCommandSource src, boolean on) {
        DirtyConfig.INSTANCE.enabled = on;
        DirtyConfig.INSTANCE.save();
        say(src, "Dirty Skin: " + (on ? "ON" : "OFF"));
        return 1;
    }

    private static int toggle(FabricClientCommandSource src, String effect) {
        if (!DirtyConfig.EFFECTS.contains(effect)) {
            say(src, "Unknown effect. Available: " + String.join(", ", DirtyConfig.EFFECTS));
            return 0;
        }
        boolean now = !Boolean.TRUE.equals(DirtyConfig.INSTANCE.effects.get(effect));
        DirtyConfig.INSTANCE.effects.put(effect, now);
        DirtyConfig.INSTANCE.save();
        say(src, effect + ": " + (now ? "ON" : "OFF"));
        return 1;
    }

    private static int color(FabricClientCommandSource src, String effect, String color) {
        if (!DirtyConfig.EFFECTS.contains(effect)) {
            say(src, "Unknown effect. Available: " + String.join(", ", DirtyConfig.EFFECTS));
            return 0;
        }
        if (!DirtyConfig.COLORS.contains(color)) {
            say(src, "Unknown color. Available: " + String.join(", ", DirtyConfig.COLORS));
            return 0;
        }
        DirtyConfig.INSTANCE.colors.put(effect, color);
        DirtyConfig.INSTANCE.save();
        say(src, effect + " color: " + color);
        return 1;
    }

    private static int status(FabricClientCommandSource src) {
        DirtyConfig c = DirtyConfig.INSTANCE;
        say(src, "Dirty Skin: " + (c.enabled ? "ON" : "OFF"));
        for (String e : DirtyConfig.EFFECTS) {
            say(src, "  " + e + ": " + (Boolean.TRUE.equals(c.effects.get(e)) ? "on" : "off")
                    + ", color " + c.color(e));
        }
        return 1;
    }
}
