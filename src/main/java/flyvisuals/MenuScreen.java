package flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    static final int BG = 0xF0141A23, SIDE = 0xFF10151D, CARD = 0xFF1A212C, LINE = 0xFF252E3B,
        TEXT = 0xFFE6EBF2, MUTE = 0xFF8592A5, ACCENT = 0xFF2F7DF6;

    static final String[][] TABS = {
        {"all", "Все функции"}, {"pvp", "PvP"}, {"vis", "Визуалы"},
        {"cfg", "Конфигурации"}, {"friends", "Друзья"}, {"market", "Маркет"}, {"ai", "ИИ"}
    };

    String cat = "all";
    String query = "";
    int scroll = 0;
    TextFieldWidget search, keyField, msgField;
    int chatScroll = 0;

    record Line(OrderedText text, int color) {}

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

        keyField = new TextFieldWidget(textRenderer, x0 + SIDE_W + 120, y0 + 10, w - SIDE_W - 130, 18, Text.literal("API"));
        keyField.setMaxLength(300);
        keyField.setPlaceholder(Text.literal("API-ключ Anthropic (sk-ant-…)"));
        keyField.setRenderTextProvider((str, i) -> OrderedText.styledForwardsVisitedString("*".repeat(str.length()), Style.EMPTY));
        AiChat.load();
        keyField.setText(AiChat.key);
        keyField.setChangedListener(str -> AiChat.key = str.trim());
        addDrawableChild(keyField);

        msgField = new TextFieldWidget(textRenderer, x0 + SIDE_W + 8, y0 + h - 26, w - SIDE_W - 76, 18, Text.literal("Сообщение"));
        msgField.setMaxLength(500);
        msgField.setPlaceholder(Text.literal("Напиши ИИ и нажми Enter…"));
        addDrawableChild(msgField);

        updateFields();
    }

    void updateFields() {
        boolean ai = cat.equals("ai");
        search.setVisible(!ai);
        keyField.setVisible(ai);
        msgField.setVisible(ai);
        setFocused(ai ? msgField : null);
    }

    void sendMsg() {
        String t = msgField.getText().trim();
        if (t.isEmpty() || AiChat.busy) return;
        if (AiChat.send(t)) msgField.setText("");
        chatScroll = 0;
    }

    List<Line> chatLines(int width) {
        List<Line> out = new ArrayList<>();
        if (AiChat.HISTORY.isEmpty()) {
            String hint = AiChat.key.isBlank()
                ? "Вставь API-ключ Anthropic в поле сверху (ключ берётся на console.anthropic.com), потом пиши сообщение."
                : "Напиши что-нибудь. Например: «включи Jump Circles» или «что умеет этот мод?»";
            for (OrderedText t : textRenderer.wrapLines(Text.literal(hint), width)) out.add(new Line(t, MUTE));
        }
        for (AiChat.Msg m : AiChat.HISTORY) {
            String prefix = m.role.equals("user") ? "Ты: " : m.role.equals("assistant") ? "ИИ: " : "• ";
            int color = m.role.equals("user") ? TEXT : m.role.equals("assistant") ? 0xFF7FB2FF : MUTE;
            for (OrderedText t : textRenderer.wrapLines(Text.literal(prefix + m.text), width)) out.add(new Line(t, color));
            out.add(new Line(null, 0));
        }
        if (AiChat.busy) out.add(new Line(Text.literal("ИИ думает…").asOrderedText(), MUTE));
        return out;
    }

    void renderAi(DrawContext ctx) {
        int ax = x0 + SIDE_W + 8, ay = y0 + 38, aw = w - SIDE_W - 16, ah = h - 38 - 34;
        ctx.fill(ax, ay, ax + aw, ay + ah, CARD);
        List<Line> lines = chatLines(aw - 12);
        int total = lines.size() * 10, vis = ah - 8;
        int max = Math.max(0, total - vis);
        chatScroll = Math.max(0, Math.min(max, chatScroll));
        int yTop = ay + 4 - (max - chatScroll);
        ctx.enableScissor(ax, ay, ax + aw, ay + ah);
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            if (l.text() != null) ctx.drawText(textRenderer, l.text(), ax + 6, yTop + i * 10, l.color(), false);
        }
        ctx.disableScissor();

        int bx = x0 + w - 60, by = y0 + h - 26;
        ctx.fill(bx, by, bx + 52, by + 18, AiChat.busy ? LINE : ACCENT);
        String label = AiChat.busy ? "…" : "Отпр.";
        ctx.drawText(textRenderer, label, bx + 26 - textRenderer.getWidth(label) / 2, by + 5, 0xFFFFFFFF, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (cat.equals("ai") && msgField.isFocused()
            && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            sendMsg();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() { AiChat.save(); }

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

        if (cat.equals("ai")) {
            renderAi(ctx);
        } else {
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
                if (!m.settings.isEmpty()) ctx.drawText(textRenderer, "ПКМ", cx + CARD_W - 26, cy + 30, ACCENT, false);
            // переключатель
                int sx = cx + CARD_W - 30, sy = cy + 8;
                ctx.fill(sx, sy, sx + 22, sy + 11, m.enabled ? ACCENT : LINE);
                int kx = m.enabled ? sx + 12 : sx + 1;
                ctx.fill(kx, sy + 1, kx + 9, sy + 10, 0xFFFFFFFF);
            }
            if (list.isEmpty()) ctx.drawText(textRenderer, "Ничего не найдено", gx + 8, gy + 10, MUTE, false);
            ctx.disableScissor();

        }

        super.render(ctx, mx, my, delta);   // поле поиска
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        // вкладки
        int ty = y0 + 34;
        for (String[] t : TABS) {
            if (mx >= x0 + 6 && mx <= x0 + SIDE_W - 6 && my >= ty - 3 && my <= ty + 13) {
                cat = t[0]; scroll = 0; chatScroll = 0; updateFields(); return true;
            }
            ty += 20;
        }
        if (cat.equals("ai")) {
            int bx = x0 + w - 60, by = y0 + h - 26;
            if (mx >= bx && mx <= bx + 52 && my >= by && my <= by + 18) { sendMsg(); return true; }
            return false;
        }
        // карточки
        List<Module> list = visible();
        int c = cols(), gx = gridX(), gy = gridY();
        for (int i = 0; i < list.size(); i++) {
            int cx = gx + (i % c) * (CARD_W + GAP);
            int cy = gy + (i / c) * (CARD_H + GAP) - scroll;
            if (my > gy && mx >= cx && mx <= cx + CARD_W && my >= cy && my <= cy + CARD_H) {
                Module m = list.get(i);
                if (button == 1) {
                    if (!m.settings.isEmpty()) client.setScreen(new ModuleSettingsScreen(this, m));
                } else if (button == 0) {
                    m.toggle();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (cat.equals("ai")) { chatScroll += (int) (vAmount * 20); return true; }
        int rows = (visible().size() + cols() - 1) / cols();
        int max = Math.max(0, rows * (CARD_H + GAP) - (h - 46));
        scroll = (int) Math.max(0, Math.min(max, scroll - vAmount * 16));
        return true;
    }

    @Override
    public boolean shouldPause() { return false; }
}
