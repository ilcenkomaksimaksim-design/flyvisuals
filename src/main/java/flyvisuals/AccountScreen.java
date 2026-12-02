package flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Экран смены аккаунта (офлайн-ник). */
public class AccountScreen extends Screen {
    final Screen parent;
    TextFieldWidget nameField;
    String info = "";

    public AccountScreen(Screen parent) {
        super(Text.literal("Аккаунты"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = 54;
        for (int i = 0; i < Accounts.NAMES.size(); i++) {
            final String n = Accounts.NAMES.get(i);
            boolean cur = n.equals(Accounts.current());
            addDrawableChild(ButtonWidget.builder(Text.literal((cur ? "> " : "") + n), b -> {
                Accounts.use(n);
                info = "Теперь вы играете как " + n;
                clearAndInit();
            }).dimensions(cx - 100, y, 176, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> {
                Accounts.remove(n);
                clearAndInit();
            }).dimensions(cx + 80, y, 20, 20).build());
            y += 24;
        }
        nameField = new TextFieldWidget(textRenderer, cx - 100, y + 8, 130, 20, Text.literal("Ник"));
        nameField.setMaxLength(16);
        nameField.setPlaceholder(Text.literal("Новый ник…"));
        addDrawableChild(nameField);
        addDrawableChild(ButtonWidget.builder(Text.literal("Добавить"), b -> addName())
            .dimensions(cx + 36, y + 8, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Оригинальный: " + Accounts.originalName()), b -> {
            Accounts.useOriginal();
            info = "Возвращён оригинальный аккаунт";
            clearAndInit();
        }).dimensions(cx - 100, y + 36, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
            .dimensions(cx - 100, y + 62, 200, 20).build());
    }

    void addName() {
        String n = nameField.getText().trim();
        if (!Accounts.valid(n)) { info = "Ник: 3-16 символов, латиница, цифры и _"; return; }
        if (Accounts.NAMES.size() >= Accounts.MAX) { info = "Максимум аккаунтов: " + Accounts.MAX; return; }
        if (!Accounts.add(n)) { info = "Такой ник уже есть"; return; }
        Accounts.use(n);
        info = "Теперь вы играете как " + n;
        clearAndInit();
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Аккаунты", width / 2, 14, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Текущий: " + Accounts.current(), width / 2, 28, 0xFF9CC2FF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Офлайн-ники: одиночная игра и серверы без лицензии", width / 2, 40, 0xFF8592A5);
        if (!info.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, info, width / 2, height - 20, 0xFFE6EBF2);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
