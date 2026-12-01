package flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    static final int BG = 0xF0141A23, SIDE = 0xFF10151D, CARD = 0xFF1A212C, LINE = 0xFF252E3B,
        TEXT = 0xFFE6EBF2, MUTE = 0xFF8592A5, ACCENT = 0xFF2F7DF6;

    static final String[][] TABS = {
        {"all", "Все функции"}, {"pvp", "PvP"}, {"vis", "Визуалы"},
        {"cfg", "Конфигурации"}, {"friends", "Друзья"}, {"market", "Маркет"}
    };

    String cat = "all";
    String query = "";
    int scroll = 0;
    TextFieldWidget search;

    int x0, y0, w, h;                       // окно
    static final int SIDE_W = 130, CARD_W = 150, CARD_H = 44, GAP = 8;

    public MenuScreen() { super(Text.literal("Fly Visuals")); }

    @Override
    protected void init() {
        w = Math.min(width - 20, 560); h = Math.min(height - 20, 340);
        x0 = (width - w) / 2; y0 = (height - h) / 2;
        search = new TextFieldWidget(textRenderer, x0 + SIDE_W + 120, y0 + 10, w - SIDE_W - 130, 18, Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Введите название функции…"));
        search.setChangedListener(s -> { query = s.toLowerCase().trim(); scroll = 0; });
        addDrawableChild(search);
    }

    List<Module> visible() {
        List<Module> out = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if ((cat.equals("all") || m.category.equals(cat))
                && (m.name + " " + m.translation).toLowerCase().contains(query)) out.add(m);
        }
        return out;
    }

    int cols() { return Math.max(1, (w - SIDE_W - 16 + GAP) / (CARD_W + GAP)); }
    int gridX() { return x0 + SIDE_W + 8; }
    int gridY() { return y0 + 38; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x88000000);   // без размытия, чтобы не было двойного blur
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        ctx.fill(x0, y0, x0 + w, y0 + h, BG);
        ctx.fill(x0, y0, x0 + SIDE_W, y0 + h, SIDE);
        ctx.fill(x0 + SIDE_W, y0, x0 + SIDE_W + 1, y0 + h, LINE);
        ctx.drawText(textRenderer, "FLY VISUALS", x0 + 12, y0 + 12, TEXT, true);

        int ty = y0 + 34;
        for (String[] t : TABS) {
            boolean on = t[0].equals(cat);
            if (on) ctx.fill(x0 + 6, ty - 3, x0 + SIDE_W - 6, ty + 13, ACCENT);
            ctx.drawText(textRenderer, t[1], x0 + 14, ty + 1, on ? 0xFFFFFFFF : MUTE, false);
            ty += 20;
        }

        String title = "";
        for (String[] t : TABS) if (t[0].equals(cat)) title = t[1];
        ctx.drawText(textRenderer, title, x0 + SIDE_W + 12, y0 + 15, TEXT, true);

        // сетка карточек с обрезкой по области
        int gx = gridX(), gy = gridY();
        ctx.enableScissor(x0 + SIDE_W + 1, gy, x0 + w, y0 + h);
        List<Module> list = visible();
        int c = cols();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = gx + (i % c) * (CARD_W + GAP);
            int cy = gy + (i / c) * (CARD_H + GAP) - scroll;
            ctx.fill(cx, cy, cx + CARD_W, cy + CARD_H, m.enabled ? ACCENT : LINE);
            ctx.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + CARD_H - 1, CARD);
            ctx.drawText(textRenderer, m.name, cx + 8, cy + 8, TEXT, false);
            ctx.drawText(textRenderer, m.translation, cx + 8, cy + 25, MUTE, false);
            // переключатель
            int sx = cx + CARD_W - 30, sy = cy + 8;
            ctx.fill(sx, sy, sx + 22, sy + 11, m.enabled ? ACCENT : LINE);
            int kx = m.enabled ? sx + 12 : sx + 1;
            ctx.fill(kx, sy + 1, kx + 9, sy + 10, 0xFFFFFFFF);
        }
        if (list.isEmpty()) ctx.drawText(textRenderer, "Ничего не найдено", gx + 8, gy + 10, MUTE, false);
        ctx.disableScissor();

        super.render(ctx, mx, my, delta);   // поле поиска
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        // вкладки
        int ty = y0 + 34;
        for (String[] t : TABS) {
            if (mx >= x0 + 6 && mx <= x0 + SIDE_W - 6 && my >= ty - 3 && my <= ty + 13) {
                cat = t[0]; scroll = 0; return true;
            }
            ty += 20;
        }
        // карточки
        List<Module> list = visible();
        int c = cols(), gx = gridX(), gy = gridY();
        for (int i = 0; i < list.size(); i++) {
            int cx = gx + (i % c) * (CARD_W + GAP);
            int cy = gy + (i / c) * (CARD_H + GAP) - scroll;
            if (my > gy && mx >= cx && mx <= cx + CARD_W && my >= cy && my <= cy + CARD_H) {
                list.get(i).toggle(); return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        int rows = (visible().size() + cols() - 1) / cols();
        int max = Math.max(0, rows * (CARD_H + GAP) - (h - 46));
        scroll = (int) Math.max(0, Math.min(max, scroll - vAmount * 16));
        return true;
    }

    @Override
    public boolean shouldPause() { return false; }
}
