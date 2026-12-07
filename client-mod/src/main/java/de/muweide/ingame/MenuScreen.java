package de.muweide.ingame;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/** Menü im Spiel (Rechts-Shift): Kategorien links, Module rechts, Suche, Schalter und einfache Einstellungen. */
public class MenuScreen extends Screen {
    private record Mod(String id, String name, String category, String[] ints, String[] bools) {}

    private static final List<Mod> MODS = List.of(
        new Mod("cps", "CPS", "Combat", new String[]{"x", "y"}, new String[]{"showRight", "shadow"}),
        new Mod("reach", "Reach", "Combat", new String[]{"x", "y"}, new String[]{"shadow"}),
        new Mod("combo", "Combo", "Combat", new String[]{"x", "y", "resetSeconds"}, new String[]{"shadow"}),
        new Mod("hitsound", "Hit Sound", "Combat", new String[]{"volume"}, new String[]{}),
        new Mod("hitparticles", "Hit Particles", "Combat", new String[]{"amount"}, new String[]{}),
        new Mod("fps", "FPS", "HUD", new String[]{"x", "y"}, new String[]{"shadow"}),
        new Mod("ping", "Ping", "HUD", new String[]{"x", "y"}, new String[]{"shadow"}),
        new Mod("keystrokes", "Keystrokes", "HUD", new String[]{"x", "y"}, new String[]{"showMouse"}),
        new Mod("armor", "Armor Status", "HUD", new String[]{"x", "y"}, new String[]{"showDurability"}),
        new Mod("potions", "Potion Effects", "HUD", new String[]{"x", "y"}, new String[]{}),
        new Mod("coords", "Coordinates", "HUD", new String[]{"x", "y", "decimals"}, new String[]{"shadow"}),
        new Mod("direction", "Direction", "HUD", new String[]{"x", "y"}, new String[]{"shadow"}),
        new Mod("clock", "Clock", "HUD", new String[]{"x", "y"}, new String[]{"format24h", "shadow"}),
        new Mod("crosshair", "Crosshair", "Visuals", new String[]{"size", "gap", "thickness"}, new String[]{"dot"}),
        new Mod("damagetint", "Damage Tint", "Visuals", new String[]{"strength"}, new String[]{}),
        new Mod("memory", "Memory", "Performance", new String[]{"x", "y"}, new String[]{"shadow"}),
        new Mod("perfmon", "Performance Monitor", "Performance", new String[]{"x", "y"}, new String[]{"shadow"}));
    private static final String[] CATEGORIES = {"Combat", "HUD", "Visuals", "Performance"};
    private static final int[] STEP = {1, 5, 10};

    private String category = "Combat", selected;
    private TextFieldWidget search;

    public MenuScreen() { super(Text.literal("MUWEIDE CLIENT")); }

    @Override
    protected void init() {
        int left = width / 2 - 200, top = height / 2 - 110;
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, left + 100, top, 296, 18, Text.literal("Suche"));
        search.setPlaceholder(Text.literal("Module suchen …"));
        search.setText(old);
        search.setChangedListener(s -> rebuild());
        addDrawableChild(search);
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        int left = width / 2 - 200, top = height / 2 - 110;
        addDrawableChild(search);
        for (int i = 0; i < CATEGORIES.length; i++) {
            String cat = CATEGORIES[i];
            addDrawableChild(ButtonWidget.builder(Text.literal((cat.equals(category) && search.getText().isEmpty() ? "> " : "") + cat), b -> { category = cat; search.setText(""); selected = null; rebuild(); })
                .dimensions(left, top + i * 24, 92, 20).build());
        }
        String q = search.getText().toLowerCase(Locale.ROOT);
        int row = 0;
        for (Mod m : MODS) {
            if (q.isEmpty() ? !m.category().equals(category) : !m.name().toLowerCase(Locale.ROOT).contains(q)) continue;
            boolean on = Config.get().enabled(m.id());
            int y = top + 24 + row++ * 22;
            addDrawableChild(ButtonWidget.builder(Text.literal((on ? "§a● " : "§7○ ") + "§f" + m.name()), b -> { Config.get().set(m.id(), "enabled", !Config.get().enabled(m.id())); rebuild(); })
                .dimensions(left + 100, y, 150, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("⚙"), b -> { selected = m.id().equals(selected) ? null : m.id(); rebuild(); })
                .dimensions(left + 254, y, 20, 20).build());
        }
        Mod sel = MODS.stream().filter(m -> m.id().equals(selected)).findFirst().orElse(null);
        if (sel != null) {
            int x = left + 282, y = top + 24;
            for (String k : sel.ints()) {
                int v = Config.get().integer(sel.id(), k, 0);
                addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> adjust(sel.id(), k, -1)).dimensions(x, y, 16, 16).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> adjust(sel.id(), k, 1)).dimensions(x + 56, y, 16, 16).build());
                y += 20;
            }
            for (String k : sel.bools()) {
                boolean v = Config.get().bool(sel.id(), k, false);
                addDrawableChild(ButtonWidget.builder(Text.literal(k + ": " + (v ? "an" : "aus")), b -> { Config.get().set(sel.id(), k, !Config.get().bool(sel.id(), k, false)); rebuild(); })
                    .dimensions(x, y, 114, 16).build());
                y += 20;
            }
        }
    }

    // Umschalt = 5er-Schritte, Strg = 10er-Schritte
    private void adjust(String id, String key, int dir) {
        int step = STEP[hasControlDown() ? 2 : hasShiftDown() ? 1 : 0];
        Config.get().set(id, key, Math.max(0, Config.get().integer(id, key, 0) + dir * step));
        rebuild();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int left = width / 2 - 208, top = height / 2 - 118;
        ctx.fill(left, top, left + 424, top + 236, 0xEE08080D);
        ctx.fill(left, top, left + 424, top + 2, 0xFF8B35FF);
        ctx.drawText(textRenderer, "MUWEIDE CLIENT", left + 8, top + 8, 0xFFB56AFF, true);
        super.render(ctx, mouseX, mouseY, delta);
        Mod sel = MODS.stream().filter(m -> m.id().equals(selected)).findFirst().orElse(null);
        if (sel != null) {
            int x = width / 2 - 200 + 282 + 76, y = height / 2 - 110 + 24;
            for (String k : sel.ints()) { ctx.drawText(textRenderer, k + ": " + Config.get().integer(sel.id(), k, 0), width / 2 - 200 + 282 + 20, y + 4, 0xFFFFFFFF, false); y += 20; }
        }
        ctx.drawText(textRenderer, "Weitere Einstellungen (Farben, Sound): im Launcher", left + 8, top + 224, 0xFF8A8A99, false);
    }

    @Override public boolean shouldPause() { return false; }
}
