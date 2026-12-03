package com.example.dirtyskin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Settings screen, opened with /dirtyskin gui.
 * Left: on/off buttons. Right: color hex codes (6 hex digits, for example 7B6CFF).
 * Bottom: styles (a style replaces all colors with its palette and changes the speeds).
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
        int rowH = 14;
        int top = 22;

        this.addRenderableWidget(new StringWidget(cx - 100, 8, 200, 12, this.title, this.font));

        // ---- left column: toggles ----
        int y = top;
        Button master = Button.builder(onOff("Mod", c.enabled), b -> {
            c.enabled = !c.enabled;
            c.save();
            b.setMessage(onOff("Mod", c.enabled));
        }).bounds(cx - 150, y, 140, 13).build();
        this.addRenderableWidget(master);
        y += rowH;

        for (String effect : DirtyConfig.EFFECTS) {
            Button btn = Button.builder(onOff(effect, Boolean.TRUE.equals(c.effects.get(effect))), b -> {
                boolean now = !Boolean.TRUE.equals(c.effects.get(effect));
                c.effects.put(effect, now);
                c.save();
                b.setMessage(onOff(effect, now));
            }).bounds(cx - 150, y, 140, 13).build();
            this.addRenderableWidget(btn);
            y += rowH;
        }

        // ---- right column: colors ----
        int cy = top;
        for (String key : DirtyConfig.COLOR_KEYS) {
            this.addRenderableWidget(new StringWidget(cx + 5, cy + 2, 50, 12, Component.literal(key), this.font));

            StringWidget preview = new StringWidget(cx + 112, cy + 2, 32, 12, swatch(c.colorRgb(key)), this.font);
            EditBox box = new EditBox(this.font, cx + 58, cy, 50, 13, Component.literal(key));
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

        // ---- styles ----
        int bx = cx - 150;
        for (String st : DirtyConfig.STYLES) {
            String label = st.equals(c.style) ? "[" + st + "]" : st;
            this.addRenderableWidget(Button.builder(Component.literal(label), b -> {
                c.applyStyle(st);
                c.save();
                this.minecraft.gui.setScreen(new DirtyConfigScreen(this.parent));
            }).bounds(bx, this.height - 44, 98, 14).build());
            bx += 101;
        }

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(cx - 50, this.height - 22, 100, 16).build());
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
