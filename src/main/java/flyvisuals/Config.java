package flyvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Сохранение состояния функций, их настроек и списка аккаунтов в config/flyvisuals.json. */
public class Config {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static String lastAccount = "";

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("flyvisuals.json"); }

    public static void load() {
        try {
            Path p = file();
            if (!Files.exists(p)) return;
            JsonObject root = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : Modules.ALL) {
                if (!mods.has(m.name)) continue;
                JsonObject o = mods.getAsJsonObject(m.name);
                if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
                m.anim = m.enabled ? 1f : 0f;
                if (o.has("settings")) {
                    JsonObject so = o.getAsJsonObject("settings");
                    for (Setting s : m.settings) {
                        if (!so.has(s.key)) continue;
                        try { s.fromJson(so.get(s.key)); } catch (Exception ignored) {}
                    }
                }
            }
            if (root.has("accounts")) {
                Accounts.NAMES.clear();
                for (JsonElement e : root.getAsJsonArray("accounts")) Accounts.NAMES.add(e.getAsString());
            }
            if (root.has("lastAccount")) lastAccount = root.get("lastAccount").getAsString();
        } catch (Exception e) {
            System.err.println("[FlyVisuals] Не удалось прочитать конфиг: " + e);
        }
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            JsonObject mods = new JsonObject();
            for (Module m : Modules.ALL) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.enabled);
                JsonObject so = new JsonObject();
                for (Setting s : m.settings) so.add(s.key, s.toJson());
                o.add("settings", so);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            JsonArray acc = new JsonArray();
            for (String n : Accounts.NAMES) acc.add(n);
            root.add("accounts", acc);
            root.addProperty("lastAccount", lastAccount);
            Files.writeString(file(), GSON.toJson(root));
        } catch (Exception e) {
            System.err.println("[FlyVisuals] Не удалось сохранить конфиг: " + e);
        }
    }
}
