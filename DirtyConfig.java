package com.example.dirtyskin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Settings, stored in .minecraft/config/dirtyskin.json. Also changed by /dirtyskin commands. */
public class DirtyConfig {
    public static final List<String> EFFECTS = List.of("dirt", "belly", "chest", "wet", "hit", "stone");
    public static final List<String> COLORS = List.of(
            "brown", "black", "gray", "red", "orange", "yellow", "green", "blue", "purple", "pink");

    private static final Map<String, String> DEFAULT_COLORS = Map.of(
            "dirt", "brown", "belly", "brown", "chest", "brown",
            "wet", "blue", "hit", "gray", "stone", "gray");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean enabled = true;
    public Map<String, Boolean> effects = new LinkedHashMap<>();
    public Map<String, String> colors = new LinkedHashMap<>();

    public static final DirtyConfig INSTANCE = load();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("dirtyskin.json");
    }

    private static DirtyConfig load() {
        DirtyConfig c = null;
        try {
            if (Files.exists(path())) {
                c = GSON.fromJson(Files.readString(path()), DirtyConfig.class);
            }
        } catch (Exception ignored) {
        }
        if (c == null) c = new DirtyConfig();
        c.fix();
        c.save();
        return c;
    }

    private void fix() {
        if (effects == null) effects = new LinkedHashMap<>();
        if (colors == null) colors = new LinkedHashMap<>();
        for (String e : EFFECTS) {
            effects.putIfAbsent(e, true);
            String col = colors.get(e);
            if (col == null || !COLORS.contains(col)) colors.put(e, DEFAULT_COLORS.get(e));
        }
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (Exception ignored) {
        }
    }

    public boolean on(String effect) {
        return enabled && Boolean.TRUE.equals(effects.get(effect));
    }

    public String color(String effect) {
        return colors.getOrDefault(effect, DEFAULT_COLORS.get(effect));
    }
}
