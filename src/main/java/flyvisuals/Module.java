package flyvisuals;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public class Module {
    /** Ползунок настройки функции (открывается правой кнопкой мыши по карточке). */
    public static class Setting {
        public final String name;
        public final float min, max, def;
        public float value;

        Setting(String name, float min, float max, float def) {
            this.name = name; this.min = min; this.max = max; this.def = def; this.value = def;
        }
    }

    public final String name, translation, category;
    public boolean enabled;
    /** Плавная анимация переключателя 0..1 (используется в меню). */
    public float anim;
    public final List<Setting> settings = new ArrayList<>();

    public Module(String name, String translation, String category) {
        this.name = name; this.translation = translation; this.category = category;
    }

    public Module slider(String name, float min, float max, float def) {
        settings.add(new Setting(name, min, max, def));
        return this;
    }

    public float get(String settingName) {
        for (Setting s : settings) if (s.name.equals(settingName)) return s.value;
        return 0f;
    }

    public void toggle() { enabled = !enabled; }

    /** Вызывается каждый клиентский тик, если функция включена. */
    public void onTick(MinecraftClient mc) {}
}
