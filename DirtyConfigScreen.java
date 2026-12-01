package com.example.dirtyskin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Simple settings screen, opened with /dirtyskin gui.
 * Left: on/off buttons. Right: color hex codes (type 6 hex digits, for example 7B6CFF).
 */
public class DirtyConfigScreen extends Screen {
    private final Screen parent;

    public DirtyConfigScreen(Screen parent) {
        super(Component.literal("Dirty Skin"));
        this.parent = parent;
    }

    private static Component onOff(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    private static Component swatch(int rgb) {
        return Component.literal("\u2588\u2588\u2588").withStyle(Style.EMPTY.withColor(rgb));
    }

    @Override
    protected void init() {
        DirtyConfig c = DirtyConfig.INSTANCE;
        int cx = this.width / 2;
        int rowH = 21;
        int top = 30;

        this.addRenderableWidget(new StringWidget(cx - 100, 10, 200, 12, this.title, this.font));

        // ---- left column: toggles ----
        int y = top;
        Button master = Button.builder(onOff("Mod", c.enabled), b -> {
            c.enabled = !c.enabled;
            c.save();
            b.setMessage(onOff("Mod", c.enabled));
        }).bounds(cx - 150, y, 140, 20).build();
        this.addRenderableWidget(master);
        y += rowH;

        for (String effect : DirtyConfig.EFFECTS) {
            Button btn = Button.builder(onOff(effect, Boolean.TRUE.equals(c.effects.get(effect))), b -> {
                boolean now = !Boolean.TRUE.equals(c.effects.get(effect));
                c.effects.put(effect, now);
                c.save();
                b.setMessage(onOff(effect, now));
            }).bounds(cx - 150, y, 140, 20).build();
            this.addRenderableWidget(btn);
            y += rowH;
        }

        // ---- right column: colors ----
        int cy = top;
        for (String key : DirtyConfig.COLOR_KEYS) {
            this.addRenderableWidget(new StringWidget(cx + 5, cy + 6, 50, 12, Component.literal(key), this.font));

            StringWidget preview = new StringWidget(cx + 112, cy + 6, 32, 12, swatch(c.colorRgb(key)), this.font);
            EditBox box = new EditBox(this.font, cx + 58, cy, 50, 18, Component.literal(key));
            box.setMaxLength(6);
            box.setValue(c.colorHex(key));
            box.setResponder(text -> {
                if (c.setColor(key, text)) {
                    c.save();
                    preview.setMessage(swatch(c.colorRgb(key)));
                }
            });
            this.addRenderableWidget(box);
            this.addRenderableWidget(preview);
            cy += rowH;
        }

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(cx - 50, this.height - 28, 100, 20).build());
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
