package com.example.dirtyskin;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/**
 * /dirtyskin gui                      - settings screen
 * /dirtyskin on | off                 - whole mod
 * /dirtyskin style <name>             - realistic, cartoon, grime (also resets all colors to the style's palette)
 * /dirtyskin toggle <effect>          - dirt, belly, chest, wet, hit, stone, soot, blood, particles, sounds
 * /dirtyskin color <key> <RRGGBB>     - dirt, mud, sand, redsand, stone, soot, wet, hit, blood, blooddry (hex without #)
 * /dirtyskin status
 */
public class DirtyCommands {
    private static final List<String> HEX_EXAMPLES =
            List.of("7B6CFF", "6C9BFF", "B05BFF", "6E4E30", "202020");

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(literal("dirtyskin")
                        .then(literal("gui").executes(c -> gui(c.getSource())))
                        .then(literal("on").executes(c -> master(c.getSource(), true)))
                        .then(literal("off").executes(c -> master(c.getSource(), false)))
                        .then(literal("status").executes(c -> status(c.getSource())))
                        .then(literal("style")
                                .then(argument("name", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(DirtyConfig.STYLES, b))
                                        .executes(c -> style(c.getSource(),
                                                StringArgumentType.getString(c, "name")))))
                        .then(literal("toggle")
                                .then(argument("effect", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(DirtyConfig.EFFECTS, b))
                                        .executes(c -> toggle(c.getSource(),
                                                StringArgumentType.getString(c, "effect")))))
                        .then(literal("color")
                                .then(argument("key", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(DirtyConfig.COLOR_KEYS, b))
                                        .then(argument("hex", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(HEX_EXAMPLES, b))
                                                .executes(c -> color(c.getSource(),
                                                        StringArgumentType.getString(c, "key"),
                                                        StringArgumentType.getString(c, "hex"))))))));
    }

    private static void say(FabricClientCommandSource src, String msg) {
        src.sendFeedback(Component.literal(msg));
    }

    private static int gui(FabricClientCommandSource src) {
        DirtySkinMod.openGui = true;
        return 1;
    }

    private static int master(FabricClientCommandSource src, boolean on) {
        DirtyConfig.INSTANCE.enabled = on;
        DirtyConfig.INSTANCE.save();
        say(src, "Dirty Skin: " + (on ? "ON" : "OFF"));
        return 1;
    }

    private static int style(FabricClientCommandSource src, String name) {
        if (!DirtyConfig.STYLES.contains(name)) {
            say(src, "Unknown style. Available: " + String.join(", ", DirtyConfig.STYLES));
            return 0;
        }
        DirtyConfig.INSTANCE.applyStyle(name);
        DirtyConfig.INSTANCE.save();
        say(src, "Style: " + name);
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

    private static int color(FabricClientCommandSource src, String key, String hex) {
        if (!DirtyConfig.COLOR_KEYS.contains(key)) {
            say(src, "Unknown color key. Available: " + String.join(", ", DirtyConfig.COLOR_KEYS));
            return 0;
        }
        if (!DirtyConfig.INSTANCE.setColor(key, hex)) {
            say(src, "Color must be 6 hex digits without #, for example 7B6CFF");
            return 0;
        }
        DirtyConfig.INSTANCE.save();
        say(src, key + " color: " + DirtyConfig.INSTANCE.colorHex(key));
        return 1;
    }

    private static int status(FabricClientCommandSource src) {
        DirtyConfig c = DirtyConfig.INSTANCE;
        say(src, "Dirty Skin: " + (c.enabled ? "ON" : "OFF") + ", style " + c.style);
        StringBuilder fx = new StringBuilder("Effects: ");
        for (String e : DirtyConfig.EFFECTS) {
            fx.append(e).append(Boolean.TRUE.equals(c.effects.get(e)) ? "=on " : "=off ");
        }
        say(src, fx.toString());
        StringBuilder cl = new StringBuilder("Colors: ");
        for (String k : DirtyConfig.COLOR_KEYS) {
            cl.append(k).append('=').append(c.colorHex(k)).append(' ');
        }
        say(src, cl.toString());
        return 1;
    }
}
