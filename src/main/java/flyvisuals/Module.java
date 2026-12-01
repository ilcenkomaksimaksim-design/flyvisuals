package flyvisuals;

import net.minecraft.client.MinecraftClient;

public class Module {
    public final String name, translation, category;
    public boolean enabled;

    public Module(String name, String translation, String category) {
        this.name = name; this.translation = translation; this.category = category;
    }

    public void toggle() { enabled = !enabled; }

    /** Вызывается каждый клиентский тик, если функция включена. */
    public void onTick(MinecraftClient mc) {}
}
