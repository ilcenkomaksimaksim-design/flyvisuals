package flyvisuals;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

/** Настройка функции: переключатель, ползунок или выбор из списка. */
public abstract class Setting {
    public final String key, label;

    protected Setting(String key, String label) { this.key = key; this.label = label; }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement e);

    public static class Bool extends Setting {
        public boolean value;
        public Bool(String key, String label, boolean def) { super(key, label); value = def; }
        @Override public JsonElement toJson() { return new JsonPrimitive(value); }
        @Override public void fromJson(JsonElement e) { value = e.getAsBoolean(); }
    }

    public static class Slider extends Setting {
        public final float min, max, step;
        public float value;
        public Slider(String key, String label, float min, float max, float step, float def) {
            super(key, label);
            this.min = min; this.max = max; this.step = step; this.value = def;
        }
        public float fraction() { return (value - min) / (max - min); }
        public void setFraction(float f) {
            f = Math.max(0f, Math.min(1f, f));
            float v = min + f * (max - min);
            v = Math.round(v / step) * step;
            value = Math.max(min, Math.min(max, v));
        }
        public String display() {
            return step >= 1f ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.2f", value);
        }
        @Override public JsonElement toJson() { return new JsonPrimitive(value); }
        @Override public void fromJson(JsonElement e) {
            value = Math.max(min, Math.min(max, e.getAsFloat()));
        }
    }

    public static class Choice extends Setting {
        public final String[] options;
        public int index;
        public Choice(String key, String label, String[] options, int def) {
            super(key, label); this.options = options; this.index = def;
        }
        public String get() { return options[index]; }
        public void shift(int dir) { index = Math.floorMod(index + dir, options.length); }
        @Override public JsonElement toJson() { return new JsonPrimitive(index); }
        @Override public void fromJson(JsonElement e) {
            int i = e.getAsInt();
            if (i >= 0 && i < options.length) index = i;
        }
    }
}
