package flyvisuals;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String name, translation, category;
    public boolean enabled;
    /** false = заготовка без эффекта */
    public boolean implemented;
    /** 0..1, анимация переключателя в меню */
    public float anim;
    public final List<Setting> settings = new ArrayList<>();

    public Module(String name, String translation, String category) {
        this.name = name; this.translation = translation; this.category = category;
    }

    public void toggle() { enabled = !enabled; Config.save(); }

    protected Setting.Bool bool(String key, String label, boolean def) {
        Setting.Bool s = new Setting.Bool(key, label, def); settings.add(s); return s;
    }
    protected Setting.Slider slider(String key, String label, float min, float max, float step, float def) {
        Setting.Slider s = new Setting.Slider(key, label, min, max, step, def); settings.add(s); return s;
    }
    protected Setting.Choice choice(String key, String label, String[] options, int def) {
        Setting.Choice s = new Setting.Choice(key, label, options, def); settings.add(s); return s;
    }

    /** Вызывается каждый клиентский тик, если функция включена. */
    public void onTick(MinecraftClient mc) {}
}
