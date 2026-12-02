package flyvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ИИ-помощник в меню (Anthropic API). Ключ хранится в config/flyvisuals-ai.json. */
public class AiChat {
    public record Msg(String role, String text) {}

    public static final List<Msg> HISTORY = new CopyOnWriteArrayList<>();
    public static volatile boolean busy;
    public static String key = "";
    static final String MODEL = "claude-haiku-5-5";
    static final Pattern CMD = Pattern.compile("\\[\\[(on|off):([^\\]]+)\\]\\]");

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("flyvisuals-ai.json"); }

    public static void load() {
        try {
            Path p = file();
            if (!Files.exists(p)) return;
            JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (o.has("key")) key = o.get("key").getAsString();
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("key", key);
            o.addProperty("model", MODEL);
            Files.writeString(file(), o.toString());
        } catch (Exception ignored) {}
    }

    public static void send(String text) {
        HISTORY.add(new Msg("user", text));
        if (key == null || key.isBlank()) {
            HISTORY.add(new Msg("assistant", "Сначала вставь API-ключ в поле сверху."));
            return;
        }
        busy = true;
        List<Msg> snapshot = new ArrayList<>(HISTORY);
        String system = buildSystem();
        Thread t = new Thread(() -> {
            String reply;
            try { reply = call(system, snapshot); }
            catch (Exception e) { reply = "Ошибка: " + e.getMessage(); }
            final String shown = applyCommands(reply);
            HISTORY.add(new Msg("assistant", shown));
            busy = false;
        }, "flyvisuals-ai");
        t.setDaemon(true);
        t.start();
    }

    static String buildSystem() {
        StringBuilder sb = new StringBuilder();
        sb.append("Ты ИИ-помощник внутри Minecraft-мода Fly Visuals (клиентское меню визуальных функций). ");
        sb.append("Отвечай коротко (1-3 предложения), на языке пользователя, без markdown.\n");
        sb.append("Функции мода (название — описание, состояние):\n");
        for (Module m : Modules.ALL) {
            sb.append("- ").append(m.name).append(" — ").append(m.translation)
              .append(m.enabled ? " [вкл]" : " [выкл]").append('\n');
        }
        sb.append("Сейчас реально работают только Jump Circles, Jump Particles и Fly Glow, остальные функции пока заготовки без эффекта. ");
        sb.append("У работающих функций есть настройки (открываются правым кликом по карточке).\n");
        sb.append("Если пользователь просит включить или выключить функцию, добавь в конец ответа команду ");
        sb.append("[[on:Точное название]] или [[off:Точное название]], по одной на функцию. ");
        sb.append("Используй только названия из списка. Не добавляй команды, если об этом не просили.");
        return sb.toString();
    }

    static String call(String system, List<Msg> msgs) throws Exception {
        JsonArray arr = new JsonArray();
        for (Msg m : msgs) {
            JsonObject o = new JsonObject();
            o.addProperty("role", m.role());
            o.addProperty("content", m.text());
            arr.add(o);
        }
        JsonObject body = new JsonObject();
        body.addProperty("model", MODEL);
        body.addProperty("max_tokens", 400);
        body.addProperty("system", system);
        body.add("messages", arr);

        HttpURLConnection c = (HttpURLConnection) URI.create("https://api.anthropic.com/v1/messages").toURL().openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(10000);
        c.setReadTimeout(60000);
        c.setDoOutput(true);
        c.setRequestProperty("content-type", "application/json");
        c.setRequestProperty("x-api-key", key.trim());
        c.setRequestProperty("anthropic-version", "2023-06-01");
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String resp = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        JsonObject json = null;
        try {
            JsonElement el = JsonParser.parseString(resp);
            if (el.isJsonObject()) json = el.getAsJsonObject();
        } catch (Exception ignored) {}
        if (code >= 400) {
            String msg = "HTTP " + code;
            if (json != null && json.has("error") && json.get("error").isJsonObject()
                && json.getAsJsonObject("error").has("message")) {
                msg = json.getAsJsonObject("error").get("message").getAsString();
            }
            throw new Exception(msg);
        }
        StringBuilder out = new StringBuilder();
        if (json != null && json.has("content")) {
            for (JsonElement e : json.getAsJsonArray("content")) {
                JsonObject b = e.getAsJsonObject();
                if (b.has("text")) out.append(b.get("text").getAsString());
            }
        }
        return out.toString().trim();
    }

    /** Выполняет команды [[on:..]] / [[off:..]] из ответа и вырезает их из текста. */
    static String applyCommands(String reply) {
        Matcher m = CMD.matcher(reply);
        List<String[]> cmds = new ArrayList<>();
        while (m.find()) cmds.add(new String[]{m.group(1), m.group(2)});
        String clean = CMD.matcher(reply).replaceAll("").trim();
        if (!cmds.isEmpty()) {
            MinecraftClient.getInstance().execute(() -> {
                for (String[] c : cmds) {
                    Module mod = Modules.find(c[1]);
                    if (mod != null) { mod.enabled = c[0].equals("on"); }
                }
                Config.save();
            });
        }
        return clean.isEmpty() ? "Готово." : clean;
    }
}
