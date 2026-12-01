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

/** Чат с ИИ (Claude API) для вкладки «ИИ» в меню. */
public class AiChat {
    public static class Msg {
        public final String role, text;   // role: user / assistant / sys
        Msg(String role, String text) { this.role = role; this.text = text; }
    }

    public static final List<Msg> HISTORY = new CopyOnWriteArrayList<>();
    public static volatile boolean busy = false;
    public static String key = "";
    public static String model = "claude-haiku-5-5";

    static final Pattern CMD = Pattern.compile("\\[\\[(on|off):([^\\]]+)\\]\\]", Pattern.CASE_INSENSITIVE);
    static boolean loaded = false;

    // ---------- настройки (ключ хранится в config/flyvisuals-ai.json) ----------

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("flyvisuals-ai.json"); }

    public static void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path p = file();
            if (Files.exists(p)) {
                JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                if (o.has("key")) key = o.get("key").getAsString();
                if (o.has("model")) model = o.get("model").getAsString();
            }
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("key", key);
            o.addProperty("model", model);
            Files.writeString(file(), o.toString());
        } catch (Exception ignored) {}
    }

    // ---------- отправка ----------

    /** @return true, если сообщение принято и отправлено. */
    public static boolean send(String text) {
        load();
        if (busy || text.isBlank()) return false;
        if (key.isBlank()) {
            HISTORY.add(new Msg("sys", "Сначала вставь API-ключ в поле сверху."));
            return false;
        }
        HISTORY.add(new Msg("user", text));
        final String system = buildSystem();      // собираем в основном потоке
        final List<Msg> snapshot = new ArrayList<>(HISTORY);
        busy = true;
        Thread t = new Thread(() -> {
            try {
                handle(call(system, snapshot));
            } catch (Exception e) {
                HISTORY.add(new Msg("sys", "Ошибка: " + e.getMessage()));
            } finally {
                busy = false;
            }
        }, "flyvisuals-ai");
        t.setDaemon(true);
        t.start();
        return true;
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
        sb.append("Сейчас реально работают только Jump Circles и Jump Particles, остальные функции пока заготовки без эффекта.\n");
        sb.append("Если пользователь просит включить или выключить функцию, добавь в конец ответа команду ");
        sb.append("[[on:Точное название]] или [[off:Точное название]], по одной на функцию. ");
        sb.append("Используй только названия из списка. Не добавляй команды, если об этом не просили.");
        return sb.toString();
    }

    static String call(String system, List<Msg> snapshot) throws Exception {
        List<Msg> ua = new ArrayList<>();
        for (Msg m : snapshot) if (m.role.equals("user") || m.role.equals("assistant")) ua.add(m);
        int from = Math.max(0, ua.size() - 20);
        while (from < ua.size() && !ua.get(from).role.equals("user")) from++;

        JsonArray arr = new JsonArray();
        for (int i = from; i < ua.size(); i++) {
            JsonObject mo = new JsonObject();
            mo.addProperty("role", ua.get(i).role);
            mo.addProperty("content", ua.get(i).text);
            arr.add(mo);
        }
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("max_tokens", 700);
        body.addProperty("system", system);
        body.add("messages", arr);

        HttpURLConnection c = (HttpURLConnection) URI.create("https://api.anthropic.com/v1/messages").toURL().openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setDoOutput(true);
        c.setRequestProperty("content-type", "application/json");
        c.setRequestProperty("x-api-key", key);
        c.setRequestProperty("anthropic-version", "2023-06-01");
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (is == null) throw new RuntimeException("HTTP " + code);
        String resp = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        JsonObject o = JsonParser.parseString(resp).getAsJsonObject();
        if (code >= 400) {
            String msg = resp;
            if (o.has("error") && o.get("error").isJsonObject() && o.getAsJsonObject("error").has("message"))
                msg = o.getAsJsonObject("error").get("message").getAsString();
            throw new RuntimeException("HTTP " + code + ": " + msg);
        }
        StringBuilder sb = new StringBuilder();
        for (JsonElement e : o.getAsJsonArray("content")) {
            JsonObject b = e.getAsJsonObject();
            if (b.has("type") && b.get("type").getAsString().equals("text")) sb.append(b.get("text").getAsString());
        }
        return sb.toString();
    }

    /** Показывает ответ и выполняет команды [[on:..]] / [[off:..]] в основном потоке. */
    static void handle(String reply) {
        List<String[]> cmds = new ArrayList<>();
        Matcher m = CMD.matcher(reply);
        while (m.find()) cmds.add(new String[]{m.group(1).toLowerCase(), m.group(2).trim()});
        String clean = CMD.matcher(reply).replaceAll("").trim();
        HISTORY.add(new Msg("assistant", clean.isEmpty() ? "Готово." : clean));
        if (cmds.isEmpty()) return;
        MinecraftClient.getInstance().execute(() -> {
            for (String[] cmd : cmds) {
                Module found = null;
                for (Module mod : Modules.ALL) {
                    if (mod.name.equalsIgnoreCase(cmd[1]) || mod.translation.equalsIgnoreCase(cmd[1])) { found = mod; break; }
                }
                if (found == null) {
                    HISTORY.add(new Msg("sys", "Не нашёл функцию: " + cmd[1]));
                } else {
                    found.enabled = cmd[0].equals("on");
                    HISTORY.add(new Msg("sys", (found.enabled ? "Включено: " : "Выключено: ") + found.name));
                }
            }
        });
    }
}
