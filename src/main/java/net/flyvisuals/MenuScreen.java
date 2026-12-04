package net.flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    static final int W = 400, H = 280, SIDE = 100;
    static final int PANEL = 0xFF16161C, CARD = 0xFF1D1D25, CARD_HOVER = 0xFF25252F, ORANGE = 0xFFFF7A1A, DIM = 0xFF7D7D8A, WHITE = 0xFFFFFFFF, OFF = 0xFF3A3A44;
    static final String[] TABS = {"Всі функції", "PvP", "Візуальні"};
    int tab = 0;
    final float[] anim = new float[16];

    record Row(int tab, String name, BooleanSupplier on, Runnable toggle, Supplier<String> mode, Runnable cycle) {}

    final List<Row> rows = List.of(
        new Row(1, "Hit Sounds", () -> Config.hitSounds, () -> Config.hitSounds = !Config.hitSounds,
            () -> Config.SOUND_NAMES[Config.hitSound], () -> Config.hitSound = (Config.hitSound + 1) % Config.SOUNDS.length),
        new Row(1, "Kill Sounds", () -> Config.killSounds, () -> Config.killSounds = !Config.killSounds,
            () -> Config.SOUND_NAMES[Config.killSound], () -> Config.killSound = (Config.killSound + 1) % Config.SOUNDS.length),
        new Row(2, "Kill Effect", () -> Config.killEffect, () -> Config.killEffect = !Config.killEffect,
            () -> Config.EFFECT_NAMES[Config.effect], () -> Config.effect = (Config.effect + 1) % Config.EFFECTS.length),
        new Row(2, "Погода / Сезон", () -> Config.weather, () -> Config.weather = !Config.weather,
            () -> Config.SEASONS[Config.season], () -> Config.season = (Config.season + 1) % Config.SEASONS.length),
        new Row(2, "Тонування екрану", () -> Config.tint, () -> Config.tint = !Config.tint,
            () -> "Інтенсивність: " + Config.LEVELS[Config.intensity], () -> Config.intensity = (Config.intensity + 1) % Config.LEVELS.length),
        new Row(2, "Туман", () -> Config.fog, () -> Config.fog = !Config.fog,
            () -> "Атмосферна дымка", () -> {})
    );

    public MenuScreen() { super(Text.literal("Fly Visuals")); }

    int x0() { return (width - W) / 2; }
    int y0() { return (height - H) / 2; }
    List<Row> visible() { return rows.stream().filter(r -> tab == 0 || r.tab == tab).toList(); }

    /** Заокруглений прямокутник. */
    static void rr(DrawContext c, int x1, int y1, int x2, int y2, int r, int col) {
        c.fill(x1 + r, y1, x2 - r, y2, col);
        c.fill(x1, y1 + r, x1 + r, y2 - r, col);
        c.fill(x2 - r, y1 + r, x2, y2 - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int dx = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x1 + dx, y1 + i, x1 + r, y1 + i + 1, col);
            c.fill(x2 - r, y1 + i, x2 - dx, y1 + i + 1, col);
            c.fill(x1 + dx, y2 - i - 1, x1 + r, y2 - i, col);
            c.fill(x2 - r, y2 - i - 1, x2 - dx, y2 - i, col);
        }
    }

    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0xA0000000);
        int x = x0(), y = y0();
        // тінь + світіння + вікно
        rr(c, x - 4, y - 2, x + W + 4, y + H + 6, 14, 0x30000000);
        rr(c, x - 1, y - 1, x + W + 1, y + H + 1, 11, 0x66FF7A1A);
        rr(c, x, y, x + W, y + H, 10, 0xFF0E0E13);
        rr(c, x + 5, y + 5, x + SIDE, y + H - 5, 8, PANEL);

        // логотип
        rr(c, x + 14, y + 14, x + 34, y + 34, 6, ORANGE);
        c.drawText(textRenderer, "V", x + 21, y + 20, WHITE, true);
        c.drawText(textRenderer, "FLY", x + 40, y + 16, ORANGE, true);
        c.drawText(textRenderer, "VISUALS", x + 40 + textRenderer.getWidth("FLY "), y + 16, WHITE, true);
        c.drawText(textRenderer, "v1.4.0", x + 40, y + 27, DIM, false);
        c.fill(x + 14, y + 44, x + SIDE - 9, y + 45, 0x22FFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 54 + i * 28;
            boolean sel = i == tab, hov = mx >= x + 10 && mx <= x + SIDE - 5 && my >= ty && my <= ty + 22;
            if (sel) { rr(c, x + 10, ty, x + SIDE - 5, ty + 22, 6, 0x55FF7A1A); rr(c, x + 10, ty + 4, x + 12, ty + 18, 1, ORANGE); }
            else if (hov) rr(c, x + 10, ty, x + SIDE - 5, ty + 22, 6, 0x18FFFFFF);
            c.drawText(textRenderer, TABS[i], x + 20, ty + 7, sel ? WHITE : DIM, false);
        }

        // користувач
        rr(c, x + 10, y + H - 40, x + SIDE - 5, y + H - 10, 7, CARD);
        rr(c, x + 16, y + H - 34, x + 34, y + H - 16, 9, 0xFF9682F0);
        c.drawText(textRenderer, "Player", x + 40, y + H - 33, WHITE, false);
        c.drawText(textRenderer, "Fabric 1.21.4", x + 40, y + H - 23, DIM, false);

        // шапка
        int cx = x + SIDE + 10, cw = W - SIDE - 20;
        rr(c, cx, y + 10, cx + cw, y + 38, 8, PANEL);
        c.drawText(textRenderer, TABS[tab], cx + 12, y + 20, WHITE, true);
        rr(c, cx + 100, y + 16, cx + cw - 10, y + 32, 6, 0xFF0E0E13);
        c.drawText(textRenderer, "Пошук функцій і налаштувань...", cx + 108, y + 20, DIM, false);

        // картки
        int ry = y + 48;
        List<Row> vis = visible();
        for (int i = 0; i < vis.size(); i++) {
            Row r = vis.get(i);
            boolean hov = mx >= cx && mx <= cx + cw && my >= ry && my <= ry + 30;
            rr(c, cx, ry, cx + cw, ry + 30, 8, hov ? CARD_HOVER : CARD);
            boolean on = r.on.getAsBoolean();
            rr(c, cx + 8, ry + 6, cx + 26, ry + 24, 6, on ? 0x55FF7A1A : 0x18FFFFFF);
            c.drawText(textRenderer, r.name.substring(0, 1), cx + 14, ry + 11, on ? ORANGE : DIM, false);
            c.drawText(textRenderer, r.name, cx + 34, ry + 6, WHITE, false);
            c.drawText(textRenderer, r.mode.get(), cx + 34, ry + 17, ORANGE, false);
            int idx = rows.indexOf(r);
            anim[idx] += ((on ? 1f : 0f) - anim[idx]) * 0.25f;
            int px = cx + cw - 36, py = ry + 8;
            rr(c, px, py, px + 28, py + 14, 7, mix(OFF, ORANGE, anim[idx]));
            int kx = px + 2 + Math.round(anim[idx] * 14);
            rr(c, kx, py + 2, kx + 10, py + 12, 5, WHITE);
            ry += 34;
        }
        super.render(c, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = x0(), y = y0();
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 54 + i * 28;
            if (mx >= x + 10 && mx <= x + SIDE - 5 && my >= ty && my <= ty + 22) { tab = i; return true; }
        }
        int cx = x + SIDE + 10, cw = W - SIDE - 20, ry = y + 48;
        for (Row r : visible()) {
            if (my >= ry && my <= ry + 30 && mx >= cx && mx <= cx + cw) {
                if (mx >= cx + cw - 44) r.toggle.run(); else r.cycle.run();
                return true;
            }
            ry += 34;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
