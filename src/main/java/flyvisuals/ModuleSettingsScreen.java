package flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

/** Экран с ползунками настроек функции (открывается ПКМ по карточке). */
public class ModuleSettingsScreen extends Screen {
    final Screen parent;
    final Module module;
    int px, py, pw, ph;

    public ModuleSettingsScreen(Screen parent, Module module) {
        super(Text.literal(module.name));
        this.parent = parent;
        this.module = module;
    }

    static class Slider extends SliderWidget {
        final Module.Setting s;

        Slider(int x, int y, int w, Module.Setting s) {
            super(x, y, w, 20, Text.empty(), (s.value - s.min) / (s.max - s.min));
            this.s = s;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (s == null) return;
            setMessage(Text.literal(s.name + ": " + String.format("%.2f", s.value)));
        }

        @Override
        protected void applyValue() {
            s.value = (float) (s.min + (s.max - s.min) * this.value);
        }
    }

    @Override
    protected void init() {
        int n = module.settings.size();
        int rows = (n + 1) / 2;
        int colW = 150, gap = 8;
        pw = colW * 2 + gap + 24;
        ph = 34 + rows * 24 + 34;
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        for (int i = 0; i < n; i++) {
            int cx = px + 12 + (i % 2) * (colW + gap);
            int cy = py + 30 + (i / 2) * 24;
            addDrawableChild(new Slider(cx, cy, colW, module.settings.get(i)));
        }
        int by = py + 30 + rows * 24 + 6;
        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить"), b -> {
            for (Module.Setting s : module.settings) s.value = s.def;
            client.setScreen(new ModuleSettingsScreen(parent, module));
        }).dimensions(px + 12, by, colW, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> client.setScreen(parent))
            .dimensions(px + 12 + colW + gap, by, colW, 20).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        ctx.fill(px, py, px + pw, py + ph, MenuScreen.BG);
        ctx.fill(px, py, px + pw, py + 2, MenuScreen.ACCENT);
        String title = module.name + " — " + module.translation;
        ctx.drawText(textRenderer, title, px + 12, py + 11, MenuScreen.TEXT, true);
        super.render(ctx, mx, my, delta);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() { client.setScreen(parent); }
}
