package flyvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.util.Random;

/** Главное меню Fly Visuals: тёмный градиент, звёзды, анимированные кнопки. */
public class FlyTitleScreen extends Screen {
    static final int ACCENT = 0x2F7DF6;

    static final String[] LABELS = {"Одиночная игра", "Сетевая игра", "Настройки", "Выход"};
    static final int BTN_W = 220, BTN_H = 26, BTN_GAP = 8;

    static final int STARS = 110;
    final float[] sx = new float[STARS], sy = new float[STARS], sv = new float[STARS], sp = new float[STARS];
    final int[] ss = new int[STARS];
    final float[] hover = new float[LABELS.length];   // плавная подсветка 0..1
    long last = System.currentTimeMillis();

    public FlyTitleScreen() {
        super(Text.literal("Fly Visuals"));
        Random r = new Random(7);
        for (int i = 0; i < STARS; i++) {
            sx[i] = r.nextFloat();
            sy[i] = r.nextFloat();
            sv[i] = 0.004f + r.nextFloat() * 0.018f;   // скорость, экранов в секунду
            sp[i] = r.nextFloat() * 6.28f;
            ss[i] = r.nextInt(4) == 0 ? 2 : 1;
        }
    }

    int bx() { return (width - BTN_W) / 2; }
    int by(int i) { return height / 2 - 14 + i * (BTN_H + BTN_GAP); }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        double t = now / 1000.0;

        // фон
        ctx.fillGradient(0, 0, width, height, 0xFF070B14, 0xFF132A52);
        ctx.fillGradient(0, height * 2 / 3, width, height, 0x00000000, 0x552F7DF6);

        // звёзды
        for (int i = 0; i < STARS; i++) {
            sy[i] -= sv[i] * dt;
            if (sy[i] < 0) { sy[i] += 1f; }
            int x = (int) (sx[i] * width), y = (int) (sy[i] * height);
            float tw = 0.5f + 0.5f * (float) Math.sin(t * 1.6 + sp[i]);
            int a = 70 + (int) (150 * tw);
            ctx.fill(x, y, x + ss[i], y + ss[i], (a << 24) | 0xFFFFFF);
        }

        // заголовок
        String title = "FLY VISUALS";
        float scale = 4f;
        int tw2 = (int) (textRenderer.getWidth(title) * scale);
        int tx = (width - tw2) / 2, ty = height / 2 - 100;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(tx, ty, 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawText(textRenderer, title, 1, 1, 0xFF0A1630, false);   // тень
        ctx.drawText(textRenderer, title, 0, 0, 0xFFFFFFFF, false);
        ctx.getMatrices().pop();

        // линия-подчёркивание с бегущим бликом
        int lx = (width - 220) / 2, ly = ty + 42;
        ctx.fill(lx, ly, lx + 220, ly + 2, 0xFF000000 | ACCENT);
        int gx = lx + (int) (((t * 0.5) % 1.0) * 200);
        ctx.fill(gx, ly, gx + 20, ly + 2, 0xFFFFFFFF);
        String sub = "client  •  Minecraft 1.21.4";
        ctx.drawText(textRenderer, sub, (width - textRenderer.getWidth(sub)) / 2, ly + 8, 0xFF8592A5, false);

        // кнопки
        for (int i = 0; i < LABELS.length; i++) {
            int x = bx(), y = by(i);
            boolean over = mx >= x && mx <= x + BTN_W && my >= y && my <= y + BTN_H;
            hover[i] += ((over ? 1f : 0f) - hover[i]) * Math.min(1f, dt * 12f);
            float h = hover[i];
            int shift = (int) (h * 6);                       // кнопка чуть сдвигается вправо

            int bg = lerp(0xFF121A28, 0xFF1B3A6B, h);
            ctx.fill(x + shift, y, x + BTN_W + shift, y + BTN_H, bg);
            ctx.fill(x + shift, y, x + shift + 3, y + BTN_H, lerp(0xFF252E3B, 0xFF000000 | ACCENT, h));
            ctx.fill(x + shift, y + BTN_H - 1, x + BTN_W + shift, y + BTN_H, 0x33FFFFFF);

            int col = lerp(0xFFB4BFD0, 0xFFFFFFFF, h);
            ctx.drawText(textRenderer, LABELS[i], x + shift + 16, y + (BTN_H - 8) / 2, col, h > 0.5f);
        }

        // подвал
        ctx.drawText(textRenderer, "Fly Visuals 1.2.0", 6, height - 12, 0xFF55627A, false);
        String hint = "Right Shift в игре — меню функций";
        ctx.drawText(textRenderer, hint, width - textRenderer.getWidth(hint) - 6, height - 12, 0xFF55627A, false);
    }

    static int lerp(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < LABELS.length; i++) {
            int x = bx(), y = by(i);
            if (mx >= x && mx <= x + BTN_W && my >= y && my <= y + BTN_H) {
                switch (i) {
                    case 0 -> client.setScreen(new SelectWorldScreen(this));
                    case 1 -> client.setScreen(new MultiplayerScreen(this));
                    case 2 -> client.setScreen(new OptionsScreen(this, client.options));
                    default -> client.scheduleStop();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
