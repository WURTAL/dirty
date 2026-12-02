package com.example.dirtyskin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Settings, stored in .minecraft/config/dirtyskin.json.
 * Changed by the settings screen (/dirtyskin gui), by /dirtyskin commands, or by editing the file.
 * Colors are hex codes like "7B6CFF". Every color channel is capped at 215 (no pure white).
 */
public class DirtyConfig {
    public static final List<String> EFFECTS =
            List.of("dirt", "belly", "chest", "wet", "hit", "stone", "soot", "blood", "particles");
    public static final List<String> COLOR_KEYS =
            List.of("dirt", "mud", "sand", "redsand", "stone", "soot", "wet", "hit", "blood", "blooddry");

    private static final Map<String, String> DEFAULT_COLORS = Map.of(
            "dirt", "6E4E30", "mud", "4B3B2B", "sand", "CDB97A", "redsand", "BE6B3C",
            "stone", "9A9AA0", "soot", "202020", "wet", "5A8CD8", "hit", "8C8C92",
            "blood", "A01616", "blooddry", "4A1B14");

    public static final int MAX_CHANNEL = 215;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean enabled = true;
    public Map<String, Boolean> effects = new LinkedHashMap<>();
    public Map<String, String> colors = new LinkedHashMap<>();
    private transient Map<String, Integer> parsed = new ConcurrentHashMap<>();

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
        if (parsed == null) parsed = new ConcurrentHashMap<>();
        for (String e : EFFECTS) {
            effects.putIfAbsent(e, true);
        }
        for (String k : COLOR_KEYS) {
            String v = colors.get(k);
            if (!isHex(v)) {
                colors.put(k, DEFAULT_COLORS.get(k));
            } else {
                colors.put(k, clean(v));
            }
        }
        parsed.clear();
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (Exception ignored) {
        }
    }

    public static boolean isHex(String s) {
        return s != null && s.matches("#?[0-9a-fA-F]{6}");
    }

    private static String clean(String s) {
        String c = s.startsWith("#") ? s.substring(1) : s;
        return c.toUpperCase(Locale.ROOT);
    }

    public boolean on(String effect) {
        return enabled && Boolean.TRUE.equals(effects.get(effect));
    }

    public String colorHex(String key) {
        String v = colors.get(key);
        return isHex(v) ? clean(v) : DEFAULT_COLORS.getOrDefault(key, "808080");
    }

    public boolean setColor(String key, String hex) {
        if (!COLOR_KEYS.contains(key) || !isHex(hex)) return false;
        colors.put(key, clean(hex));
        parsed.remove(key);
        return true;
    }

    /** RGB (0xRRGGBB) with every channel capped at MAX_CHANNEL. */
    public int colorRgb(String key) {
        Integer cached = parsed.get(key);
        if (cached != null) return cached;
        int rgb = Integer.parseInt(colorHex(key), 16);
        int r = Math.min(MAX_CHANNEL, (rgb >> 16) & 255);
        int g = Math.min(MAX_CHANNEL, (rgb >> 8) & 255);
        int b = Math.min(MAX_CHANNEL, rgb & 255);
        int out = (r << 16) | (g << 8) | b;
        parsed.put(key, out);
        return out;
    }
}
