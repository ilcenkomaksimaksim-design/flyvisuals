package flyvisuals;

import flyvisuals.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Список офлайн-ников и переключение аккаунта (работает в одиночной игре и на серверах без лицензии). */
public class Accounts {
    public static final int MAX = 6;
    public static final List<String> NAMES = new ArrayList<>();
    static Session original;

    public static void init() {
        original = MinecraftClient.getInstance().getSession();
        if (!Config.lastAccount.isEmpty() && valid(Config.lastAccount)) use(Config.lastAccount);
    }

    public static boolean valid(String n) { return n != null && n.matches("[A-Za-z0-9_]{3,16}"); }

    public static String current() { return MinecraftClient.getInstance().getSession().getUsername(); }

    public static String originalName() { return original == null ? "?" : original.getUsername(); }

    public static boolean add(String n) {
        if (!valid(n) || NAMES.size() >= MAX || NAMES.contains(n)) return false;
        NAMES.add(n);
        Config.save();
        return true;
    }

    public static void remove(String n) { NAMES.remove(n); Config.save(); }

    public static void use(String name) {
        UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        Session s = new Session(name, id, "0", Optional.empty(), Optional.empty(), Session.AccountType.MOJANG);
        ((MinecraftClientAccessor) MinecraftClient.getInstance()).flyvisuals$setSession(s);
        Config.lastAccount = name;
        Config.save();
    }

    public static void useOriginal() {
        if (original == null) return;
        ((MinecraftClientAccessor) MinecraftClient.getInstance()).flyvisuals$setSession(original);
        Config.lastAccount = "";
        Config.save();
    }
}
