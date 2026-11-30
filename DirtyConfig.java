package com.example.dirtyskin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Settings saved to config/dirtyskin.json. Change them in game with /dirtyskin. */
public class DirtyConfig {
    public static final List<String> COLORS = List.of(
            "brown", "gray", "dark_gray", "black", "red",
            "orange", "green", "blue", "yellow", "purple");

    public static final List<String> EFFECTS = List.of("dirt", "chest", "stone", "wet", "hit");

    public static class Effect {
        public boolean enabled = true;
        public String color = "gray";

        public Effect() {}

        public Effect(String color) {
            this.color = color;
        }
    }

    public Effect dirt = new Effect("brown");   // legs + belly
    public Effect chest = new Effect("brown");  // chest area of the torso (uses the dirt color)
    public Effect stone = new Effect("gray");   // light dust on legs from stone / cobblestone
    public Effect wet = new Effect("blue");     // wet look after water
    public Effect hit = new Effect("gray");     // dust when taking damage

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static DirtyConfig instance;

    public static DirtyConfig get() {
        if (instance == null) load();
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("dirtyskin.json");
    }

    public static void load() {
        DirtyConfig c = null;
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    c = GSON.fromJson(r, DirtyConfig.class);
                }
            }
        } catch (Exception ignored) {
        }
        if (c == null) c = new DirtyConfig();
        c.fix();
        instance = c;
        save();
    }

    public static void save() {
        try {
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(get(), w);
            }
        } catch (Exception ignored) {
        }
    }

    /** Replace missing / unknown values with defaults. */
    private void fix() {
        if (dirt == null) dirt = new Effect("brown");
        if (chest == null) chest = new Effect("brown");
        if (stone == null) stone = new Effect("gray");
        if (wet == null) wet = new Effect("blue");
        if (hit == null) hit = new Effect("gray");
        if (!COLORS.contains(dirt.color)) dirt.color = "brown";
        if (!COLORS.contains(chest.color)) chest.color = dirt.color;
        if (!COLORS.contains(stone.color)) stone.color = "gray";
        if (!COLORS.contains(wet.color)) wet.color = "blue";
        if (!COLORS.contains(hit.color)) hit.color = "gray";
    }

    public Effect byName(String name) {
        return switch (name) {
            case "dirt" -> dirt;
            case "chest" -> chest;
            case "stone" -> stone;
            case "wet" -> wet;
            case "hit" -> hit;
            default -> null;
        };
    }

    public void reset() {
        dirt = new Effect("brown");
        chest = new Effect("brown");
        stone = new Effect("gray");
        wet = new Effect("blue");
        hit = new Effect("gray");
    }
}
