package flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    static final int BG = 0xFF11161E, SIDE = 0xFF0D1117, CARD = 0xFF1A212C, CARD_HOVER = 0xFF222B3A,
        LINE = 0xFF283142, TEXT = 0xFFE6EBF2, MUTE = 0xFF8592A5, ACCENT = 0xFF2F7DF6, ACCENT2 = 0xFF8A5CF6,
        AI_COLOR = 0xFF9CC2FF;

    static final String[][] TABS = {
        {"all", "Все функции"}, {"pvp", "PvP"}, {"vis", "Визуалы"},
        {"cfg", "Конфигурации"}, {"friends", "Друзья"}, {"market", "Маркет"}, {"ai", "ИИ"}
    };

    static final int SIDE_W = 140, CARD_W = 150, CARD_H = 54, GAP = 8, HEAD = 44, ROW_H = 28;

    record Line(OrderedText text, int color) {}

    String cat = "all";
    String query = "";
    int scroll = 0, chatScroll = 0;
    Module selected = null;          // открыта панель настроек этой функции
    Setting.Slider dragging = null;
    int dragX, dragW;
    long openAt, lastNs;
    float ga = 1f;                   // общая прозрачность (анимация открытия)

    TextFieldWidget search, keyField, msgField;
    ButtonWidget sendBtn;
    int x0, y0, w, h;

    public MenuScreen() { super(Text.literal("Fly Visuals")); }

    // ---------- геометрия ----------
    int cx() { return x0 + SIDE_W + 14; }
    int cw() { return w - SIDE_W - 28; }
    int cy() { return y0 + HEAD + 6; }
    int cb() { return y0 + h - 12; }
    int cols() { return Math.max(1, (cw() + GAP) / (CARD_W + GAP)); }
    int tabY(int i) { return y0 + 46 + i * 24; }

    @Override
    protected void init() {
        w = Math.min(width - 20, 600);
        h = Math.min(height - 20, 360);
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
        openAt = System.currentTimeMillis();
        lastNs = System.nanoTime();

        search = new TextFieldWidget(textRenderer, x0 + w - 12 - 170, y0 + 13, 170, 18, Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Введите название функции…"));
        search.setChangedListener(s -> { query = s.toLowerCase().trim(); scroll = 0; });
        addDrawableChild(search);

        keyField = new TextFieldWidget(textRenderer, cx(), cy(), cw(), 18, Text.literal("API-ключ"));
        keyField.setMaxLength(300);
        keyField.setPlaceholder(Text.literal("API-ключ Anthropic (sk-ant-…)"));
        keyField.setText(AiChat.key);
        keyField.setRenderTextProvider((s, i) -> OrderedText.styledForwardsVisitedString("•".repeat(s.length()), Style.EMPTY));
        keyField.setChangedListener(s -> AiChat.key = s.trim());
        addDrawableChild(keyField);

        msgField = new TextFieldWidget(textRenderer, cx(), cb() - 18, cw() - 54, 18, Text.literal("Сообщение"));
        msgField.setMaxLength(500);
        msgField.setPlaceholder(Text.literal("Напиши ИИ и нажми Enter…"));
        addDrawableChild(msgField);

        sendBtn = ButtonWidget.builder(Text.literal("Отпр."), b -> sendMsg())
            .dimensions(cx() + cw() - 50, cb() - 18, 50, 18).build();
        addDrawableChild(sendBtn);
        updateWidgets();
    }

    void updateWidgets() {
        boolean ai = cat.equals("ai");
        search.visible = !ai && selected == null;
        keyField.visible = ai;
        msgField.visible = ai;
        sendBtn.visible = ai;
        search.active = search.visible;
        keyField.active = ai;
        msgField.active = ai;
        sendBtn.active = ai;
    }

    void sendMsg() {
        String t = msgField.getText().trim();
        if (t.isEmpty() || AiChat.busy) return;
        msgField.setText("");
        chatScroll = 0;
        AiChat.send(t);
    }

    List<Module> visible() {
        List<Module> out = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if ((cat.equals("all") || m.category.equals(cat))
                && (m.name + " " + m.translation).toLowerCase().contains(query)) out.add(m);
        }
        return out;
    }

    // ---------- рисование ----------
    static int al(int c, float a) {
        int alpha = (int) (((c >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, a)));
        return (alpha << 24) | (c & 0xFFFFFF);
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Прямоугольник со скруглёнными (срезанными) углами. */
    void rr(DrawContext c, int x1, int y1, int x2, int y2, int col) {
        col = al(col, ga);
        c.fill(x1 + 1, y1, x2 - 1, y2, col);
        c.fill(x1, y1 + 1, x2, y2 - 1, col);
    }

    void txt(DrawContext c, String s, int x, int y, int col, boolean shadow) {
        c.drawText(textRenderer, s, x, y, al(col, ga), shadow);
    }

    void drawSwitch(DrawContext c, int x, int y, float t) {
        rr(c, x, y, x + 24, y + 12, mix(LINE, ACCENT, t));
        int kx = x + 1 + (int) (12 * t);
        rr(c, kx, y + 1, kx + 10, y + 11, 0xFFFFFFFF);
    }

    boolean in(double mx, double my, int x, int y, int ww, int hh) {
        return mx >= x && mx <= x + ww && my >= y && my <= y + hh;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) { /* рисуем сами */ }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, (nowNs - lastNs) / 1_000_000_000f);
        lastNs = nowNs;
        float t = Math.min(1f, (System.currentTimeMillis() - openAt) / 200f);
        ga = Math.max(0.15f, 1f - (1f - t) * (1f - t));

        for (Module m : Modules.ALL) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * Math.min(1f, dt * 14f);

        ctx.fill(0, 0, width, height, al(0xAA000000, ga));

        // окно
        rr(ctx, x0 - 2, y0 - 2, x0 + w + 2, y0 + h + 2, 0x55000000);
        rr(ctx, x0, y0, x0 + w, y0 + h, BG);
        rr(ctx, x0, y0, x0 + SIDE_W, y0 + h, SIDE);
        ctx.fill(x0 + SIDE_W - 2, y0, x0 + SIDE_W, y0 + h, al(SIDE, ga));
        ctx.fill(x0 + SIDE_W, y0, x0 + SIDE_W + 1, y0 + h, al(LINE, ga));
        ctx.fillGradient(x0 + 1, y0, x0 + w - 1, y0 + 2, al(ACCENT, ga), al(ACCENT2, ga));

        // логотип
        txt(ctx, "FLY", x0 + 14, y0 + 14, ACCENT, true);
        txt(ctx, "VISUALS", x0 + 14 + textRenderer.getWidth("FLY ") , y0 + 14, TEXT, true);
        txt(ctx, "v1.3.0", x0 + 14, y0 + 26, MUTE, false);

        // вкладки
        for (int i = 0; i < TABS.length; i++) {
            String[] tb = TABS[i];
            boolean on = tb[0].equals(cat);
            int ty = tabY(i);
            boolean hov = in(mx, my, x0 + 6, ty - 3, SIDE_W - 12, 20);
            if (on) {
                rr(ctx, x0 + 6, ty - 3, x0 + SIDE_W - 6, ty + 17, mix(SIDE, ACCENT, 0.22f));
                ctx.fill(x0 + 6, ty - 1, x0 + 8, ty + 15, al(ACCENT, ga));
            } else if (hov) {
                rr(ctx, x0 + 6, ty - 3, x0 + SIDE_W - 6, ty + 17, mix(SIDE, LINE, 0.6f));
            }
            txt(ctx, tb[1], x0 + 16, ty + 3, on ? 0xFFFFFFFF : (hov ? TEXT : MUTE), false);
        }

        // кнопка аккаунта внизу панели
        int ax = x0 + 8, ay = y0 + h - 36, aw = SIDE_W - 16;
        boolean ahov = in(mx, my, ax, ay, aw, 26);
        rr(ctx, ax, ay, ax + aw, ay + 26, ahov ? CARD_HOVER : CARD);
        txt(ctx, "Аккаунт", ax + 8, ay + 4, MUTE, false);
        String nm = Accounts.current();
        while (nm.length() > 3 && textRenderer.getWidth(nm) > aw - 16) nm = nm.substring(0, nm.length() - 1);
        txt(ctx, nm, ax + 8, ay + 14, TEXT, false);

        // заголовок
        String title = "";
        for (String[] tb : TABS) if (tb[0].equals(cat)) title = tb[1];
        if (selected != null && !cat.equals("ai")) title = "Настройки";
        txt(ctx, title, cx(), y0 + 17, TEXT, true);
        ctx.fill(x0 + SIDE_W + 1, y0 + HEAD, x0 + w, y0 + HEAD + 1, al(LINE, ga));

        if (cat.equals("ai")) renderAi(ctx);
        else if (selected != null) renderSettings(ctx, mx, my);
        else renderGrid(ctx, mx, my);

        super.render(ctx, mx, my, delta);   // поля ввода и кнопки
    }

    void renderGrid(DrawContext ctx, int mx, int my) {
        int gx = cx(), gy = cy() + 2;
        int viewH = cb() - gy;
        ctx.enableScissor(x0 + SIDE_W + 1, gy, x0 + w, cb());
        List<Module> list = visible();
        int c = cols();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cxp = gx + (i % c) * (CARD_W + GAP);
            int cyp = gy + (i / c) * (CARD_H + GAP) - scroll;
            if (cyp + CARD_H < gy || cyp > cb()) continue;
            boolean hov = my >= gy && in(mx, my, cxp, cyp, CARD_W, CARD_H);
            rr(ctx, cxp, cyp, cxp + CARD_W, cyp + CARD_H, mix(LINE, ACCENT, m.anim));
            rr(ctx, cxp + 1, cyp + 1, cxp + CARD_W - 1, cyp + CARD_H - 1, hov ? CARD_HOVER : CARD);
            txt(ctx, m.name, cxp + 9, cyp + 9, TEXT, false);
            txt(ctx, m.translation, cxp + 9, cyp + 23, MUTE, false);
            drawSwitch(ctx, cxp + CARD_W - 33, cyp + 8, m.anim);
            if (!m.settings.isEmpty()) {
                txt(ctx, "Настройки", cxp + CARD_W - 9 - textRenderer.getWidth("Настройки"), cyp + CARD_H - 15,
                    hov ? AI_COLOR : ACCENT, false);
            } else if (!m.implemented) {
                txt(ctx, "скоро", cxp + CARD_W - 9 - textRenderer.getWidth("скоро"), cyp + CARD_H - 15, MUTE, false);
            }
            if (m.implemented) txt(ctx, "работает", cxp + 9, cyp + CARD_H - 15, 0xFF3DDC84, false);
        }
        if (list.isEmpty()) txt(ctx, "Ничего не найдено", gx + 8, gy + 10, MUTE, false);
        // полоса прокрутки
        int rows = (list.size() + c - 1) / c;
        int total = rows * (CARD_H + GAP);
        if (total > viewH) {
            int barH = Math.max(20, viewH * viewH / total);
            int barY = gy + (int) ((long) (viewH - barH) * scroll / Math.max(1, total - viewH));
            ctx.fill(x0 + w - 6, barY, x0 + w - 3, barY + barH, al(LINE, ga));
        }
        ctx.disableScissor();
    }

    // ---------- панель настроек ----------
    int rowY(int i) { return cy() + 40 + i * ROW_H; }
    int barX() { return cx() + cw() - 190; }
    static final int BAR_W = 120;

    void renderSettings(DrawContext ctx, int mx, int my) {
        Module m = selected;
        int x = cx(), y = cy();
        boolean bhov = in(mx, my, x, y, 58, 18);
        rr(ctx, x, y, x + 58, y + 18, bhov ? CARD_HOVER : CARD);
        txt(ctx, "< Назад", x + 9, y + 5, TEXT, false);

        txt(ctx, m.name, x + 70, y + 1, TEXT, true);
        txt(ctx, m.translation, x + 70, y + 11, MUTE, false);

        // главный переключатель
        String lab = m.enabled ? "Включено" : "Выключено";
        int sx = x + cw() - 24;
        txt(ctx, lab, sx - 8 - textRenderer.getWidth(lab), y + 5, m.enabled ? 0xFF3DDC84 : MUTE, false);
        drawSwitch(ctx, sx, y + 3, m.anim);

        ctx.fill(x, y + 28, x + cw(), y + 29, al(LINE, ga));

        if (m.settings.isEmpty()) {
            txt(ctx, "У этой функции пока нет настроек.", x, y + 44, MUTE, false);
            if (!m.implemented) txt(ctx, "Это заготовка: эффект ещё не реализован.", x, y + 58, MUTE, false);
            return;
        }
        for (int i = 0; i < m.settings.size(); i++) {
            Setting s = m.settings.get(i);
            int ry = rowY(i);
            boolean hov = in(mx, my, x, ry, cw(), ROW_H - 4);
            rr(ctx, x, ry, x + cw(), ry + ROW_H - 4, hov ? CARD_HOVER : CARD);
            txt(ctx, s.label, x + 10, ry + 8, TEXT, false);
            int rx = x + cw();
            if (s instanceof Setting.Bool b) {
                drawSwitch(ctx, rx - 34, ry + 6, b.value ? 1f : 0f);
            } else if (s instanceof Setting.Slider sl) {
                int bx = barX();
                rr(ctx, bx, ry + 10, bx + BAR_W, ry + 14, LINE);
                int fw = (int) (BAR_W * sl.fraction());
                if (fw > 0) rr(ctx, bx, ry + 10, bx + fw, ry + 14, ACCENT);
                rr(ctx, bx + fw - 3, ry + 5, bx + fw + 3, ry + 19, 0xFFFFFFFF);
                String v = sl.display();
                txt(ctx, v, rx - 10 - textRenderer.getWidth(v), ry + 8, AI_COLOR, false);
            } else if (s instanceof Setting.Choice ch) {
                String v = "< " + ch.get() + " >";
                txt(ctx, v, rx - 10 - textRenderer.getWidth(v), ry + 8, AI_COLOR, false);
            }
        }
    }

    // ---------- чат с ИИ ----------
    List<Line> chatLines(int width) {
        List<Line> out = new ArrayList<>();
        if (AiChat.HISTORY.isEmpty()) {
            String hint = AiChat.key.isBlank()
                ? "Вставь API-ключ Anthropic в поле сверху (ключ берётся на console.anthropic.com), потом пиши сообщение."
                : "Напиши что-нибудь. Например: «включи Jump Circles» или «что умеет этот мод?»";
            for (OrderedText o : textRenderer.wrapLines(Text.literal(hint), width)) out.add(new Line(o, MUTE));
        }
        for (AiChat.Msg m : AiChat.HISTORY) {
            boolean user = m.role().equals("user");
            String s = (user ? "Ты: " : "ИИ: ") + m.text();
            for (OrderedText o : textRenderer.wrapLines(Text.literal(s), width)) out.add(new Line(o, user ? TEXT : AI_COLOR));
        }
        if (AiChat.busy) out.add(new Line(Text.literal("ИИ думает…").asOrderedText(), MUTE));
        return out;
    }

    void renderAi(DrawContext ctx) {
        int top = cy() + 24, bottom = cb() - 24;
        rr(ctx, cx(), top, cx() + cw(), bottom, CARD);
        List<Line> lines = chatLines(cw() - 20);
        int lh = textRenderer.fontHeight + 2;
        int vis = Math.max(1, (bottom - top - 12) / lh);
        int maxScroll = Math.max(0, lines.size() - vis);
        chatScroll = Math.max(0, Math.min(maxScroll, chatScroll));
        int start = Math.max(0, lines.size() - vis - chatScroll);
        int y = top + 6;
        for (int i = start; i < Math.min(lines.size(), start + vis); i++) {
            Line l = lines.get(i);
            ctx.drawText(textRenderer, l.text(), cx() + 10, y, al(l.color(), ga), false);
            y += lh;
        }
    }

    // ---------- ввод ----------
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;

        // вкладки
        for (int i = 0; i < TABS.length; i++) {
            if (in(mx, my, x0 + 6, tabY(i) - 3, SIDE_W - 12, 20)) {
                cat = TABS[i][0]; scroll = 0; selected = null; updateWidgets(); return true;
            }
        }
        // аккаунт
        if (in(mx, my, x0 + 8, y0 + h - 36, SIDE_W - 16, 26)) {
            client.setScreen(new AccountScreen(this));
            return true;
        }
        if (cat.equals("ai")) return false;

        if (selected != null) return clickSettings(mx, my, button);

        // карточки
        List<Module> list = visible();
        int c = cols(), gx = cx(), gy = cy() + 2;
        for (int i = 0; i < list.size(); i++) {
            int cxp = gx + (i % c) * (CARD_W + GAP);
            int cyp = gy + (i / c) * (CARD_H + GAP) - scroll;
            if (my > gy && in(mx, my, cxp, cyp, CARD_W, CARD_H)) {
                Module m = list.get(i);
                boolean gear = !m.settings.isEmpty()
                    && (button == 1 || (mx >= cxp + CARD_W - 80 && my >= cyp + CARD_H - 20));
                if (gear) { selected = m; updateWidgets(); }
                else if (button == 0) m.toggle();
                return true;
            }
        }
        return false;
    }

    boolean clickSettings(double mx, double my, int button) {
        Module m = selected;
        int x = cx(), y = cy();
        if (in(mx, my, x, y, 58, 18)) { selected = null; updateWidgets(); return true; }
        if (in(mx, my, x + cw() - 130, y, 130, 22)) { m.toggle(); return true; }
        for (int i = 0; i < m.settings.size(); i++) {
            Setting s = m.settings.get(i);
            int ry = rowY(i);
            if (!in(mx, my, x, ry, cw(), ROW_H - 4)) continue;
            if (s instanceof Setting.Bool b) {
                b.value = !b.value; Config.save();
            } else if (s instanceof Setting.Slider sl) {
                dragging = sl; dragX = barX(); dragW = BAR_W;
                sl.setFraction((float) ((mx - dragX) / dragW));
            } else if (s instanceof Setting.Choice ch) {
                ch.shift(button == 1 ? -1 : 1); Config.save();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) {
            dragging.setFraction((float) ((mx - dragX) / dragW));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging != null) { dragging = null; Config.save(); return true; }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (cat.equals("ai")) {
            chatScroll = Math.max(0, chatScroll + (int) Math.signum(vAmount) * 2);
            return true;
        }
        if (selected != null) return true;
        int rows = (visible().size() + cols() - 1) / cols();
        int max = Math.max(0, rows * (CARD_H + GAP) - (cb() - cy() - 2));
        scroll = (int) Math.max(0, Math.min(max, scroll - vAmount * 16));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (cat.equals("ai") && msgField.isFocused()
            && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            sendMsg();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && selected != null) {
            selected = null; updateWidgets(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        AiChat.save();
        Config.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}
