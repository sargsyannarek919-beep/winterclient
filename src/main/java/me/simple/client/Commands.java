package me.simple.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

final class Commands {
    private record Point(int x, int y, int z, String dimension) {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("simpleclient.properties");
    private static final Set<String> FRIENDS = new LinkedHashSet<>();
    private static final Map<Module, String> BINDS = new EnumMap<>(Module.class);
    private static final Map<String, Point> WAYS = new LinkedHashMap<>();
    private static final Set<Module> HELD = EnumSet.noneOf(Module.class);
    private static final Properties saved = new Properties();
    private static int[] gps;

    static boolean openGui, openHud;

    static void register() {
        load();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handle(message.trim()));
    }

    static void toggleFriend(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        boolean added = !FRIENDS.remove(key);
        if (added) FRIENDS.add(key);
        save(false);
        say((added ? "Добавлен друг: " : "Удалён из друзей: ") + name);
    }

    static void saveSettings() {
        save(false);
    }

    static void saveColor() {
        save(false);
    }

    static Map<Module, String> binds() {
        return BINDS;
    }

    // ник друга должен стоять в сообщении отдельным словом
    static boolean fromFriend(String line) {
        for (String word : line.split("[^a-z0-9_]+")) {
            if (FRIENDS.contains(word)) return true;
        }
        return false;
    }

    static boolean isFriend(String name) {
        return FRIENDS.contains(name.toLowerCase(Locale.ROOT));
    }

    static void tickBinds(MinecraftClient mc) {
        for (var bind : BINDS.entrySet()) {
            int code = InputUtil.fromTranslationKey("key.keyboard." + bind.getValue()).getCode();
            boolean down = InputUtil.isKeyPressed(mc.getWindow().getHandle(), code);
            if (!down) HELD.remove(bind.getKey());
            else if (HELD.add(bind.getKey()) && mc.currentScreen == null) SimpleClient.toggle(bind.getKey());
        }
    }

    static void render(DrawContext ctx, MinecraftClient mc) {
        int y = ctx.getScaledWindowHeight() / 2 + 20;
        if (gps != null) y = line(ctx, mc, "GPS", gps[0], gps[1], y);
        String dimension = mc.world.getRegistryKey().getValue().toString();
        for (var way : WAYS.entrySet()) {
            Point p = way.getValue();
            if (p.dimension.equals(dimension)) y = line(ctx, mc, way.getKey(), p.x, p.z, y);
        }
    }

    private static int line(DrawContext ctx, MinecraftClient mc, String name, int x, int z, int y) {
        double dx = x + 0.5 - mc.player.getX(), dz = z + 0.5 - mc.player.getZ();
        float angle = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(dz, dx)) - 90f - mc.player.getYaw());
        String arrow = Math.abs(angle) <= 45 ? "↑" : Math.abs(angle) >= 135 ? "↓" : angle > 0 ? "→" : "←";
        String text = arrow + " " + name + ": " + (int) Math.hypot(dx, dz) + " м";
        ctx.drawCenteredTextWithShadow(mc.textRenderer, text, ctx.getScaledWindowWidth() / 2, y, 0xFFB7B3FF);
        return y + 10;
    }

    private static boolean handle(String message) {
        String[] a = message.split("\\s+");
        String command = a[0].toLowerCase(Locale.ROOT);
        String action = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";
        switch (command) {
            case ".gui" -> openGui = true;
            case ".hud" -> openHud = true;
            case ".friend" -> friend(a, action);
            case ".bind" -> bind(a, action);
            case ".gps" -> gps(a, action);
            case ".way" -> way(a, action);
            case ".cfg", ".cofg", ".config" -> config(action);
            default -> {
                return false;
            }
        }
        MinecraftClient.getInstance().inGameHud.getChatHud().addToMessageHistory(message);
        return true;
    }

    private static void friend(String[] a, String action) {
        if (action.equals("list")) say("Друзья: " + (FRIENDS.isEmpty() ? "нет" : String.join(", ", FRIENDS)));
        else if (a.length == 3 && action.equals("add")) {
            FRIENDS.add(a[2].toLowerCase(Locale.ROOT));
            save(false);
            say("Добавлен друг: " + a[2]);
        } else if (a.length == 3 && action.equals("remove")) {
            boolean removed = FRIENDS.remove(a[2].toLowerCase(Locale.ROOT));
            save(false);
            say(removed ? "Удалён: " + a[2] : "Такого друга нет");
        } else say(".friend add|remove <ник>, .friend list");
    }

    private static void bind(String[] a, String action) {
        if (action.equals("list")) {
            if (BINDS.isEmpty()) say("Биндов нет");
            BINDS.forEach((module, key) -> say(module.title + " = " + key));
        } else if (a.length >= 4 && action.equals("add")) {
            // .bind add <функция> <клавиша>, название может быть из двух слов
            Module module = find(String.join("", java.util.Arrays.copyOfRange(a, 2, a.length - 1)));
            String key = a[a.length - 1].toLowerCase(Locale.ROOT);
            if (module == null || !validKey(key)) {
                say("Нет такой функции или клавиши. Пример: .bind add killaura r");
                return;
            }
            BINDS.put(module, key);
            HELD.add(module);
            save(false);
            say(module.title + " = " + key);
        } else if (a.length >= 3 && action.equals("remove")) {
            Module module = find(String.join("", java.util.Arrays.copyOfRange(a, 2, a.length)));
            if (module == null || BINDS.remove(module) == null) say("Такого бинда нет");
            else {
                save(false);
                say("Бинд убран: " + module.title);
            }
        } else say(".bind add <функция> <клавиша>, .bind remove <функция>, .bind list");
    }

    private static void gps(String[] a, String action) {
        if (action.equals("off")) {
            gps = null;
            say("GPS выключен");
            return;
        }
        try {
            if (a.length == 3) {
                gps = new int[] {Integer.parseInt(a[1]), Integer.parseInt(a[2])};
                say("GPS: " + gps[0] + " " + gps[1]);
                return;
            }
        } catch (NumberFormatException e) {
            // ниже выводится подсказка
        }
        say(".gps <x> <z>, .gps off");
    }

    private static void way(String[] a, String action) {
        var player = MinecraftClient.getInstance().player;
        if (action.equals("list")) {
            if (WAYS.isEmpty()) say("Точек нет");
            WAYS.forEach((name, p) -> say(name + ": " + p.x + " " + p.y + " " + p.z + " (" + p.dimension + ")"));
        } else if (action.equals("add") && (a.length == 3 || a.length == 6)) {
            try {
                boolean here = a.length == 3;
                WAYS.put(a[2], new Point(
                        here ? player.getBlockX() : Integer.parseInt(a[3]),
                        here ? player.getBlockY() : Integer.parseInt(a[4]),
                        here ? player.getBlockZ() : Integer.parseInt(a[5]),
                        player.getWorld().getRegistryKey().getValue().toString()));
                save(false);
                say("Точка сохранена: " + a[2]);
            } catch (NumberFormatException e) {
                say("Координаты должны быть числами");
            }
        } else if (action.equals("remove") && a.length == 3) {
            boolean removed = WAYS.remove(a[2]) != null;
            save(false);
            say(removed ? "Точка удалена" : "Такой точки нет");
        } else say(".way add <имя> [x y z], .way remove <имя>, .way list");
    }

    private static void config(String action) {
        if (action.equals("save")) say(save(true) ? "Конфиг сохранён" : "Не удалось сохранить конфиг");
        else if (action.equals("load")) {
            load();
            say("Конфиг загружен");
        } else say(".cfg save, .cfg load");
    }

    private static Module find(String name) {
        String wanted = clean(name);
        for (Module m : Module.values()) {
            if (clean(m.title).equals(wanted) || clean(m.name()).equals(wanted)) return m;
        }
        return null;
    }

    private static String clean(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    private static boolean validKey(String key) {
        try {
            return InputUtil.fromTranslationKey("key.keyboard." + key).getCode() > 0;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static Path slot(int n) {
        return FILE.resolveSibling("simpleclient-cfg" + n + ".properties");
    }

    static boolean hasSlot(int n) {
        return Files.exists(slot(n));
    }

    static String saveSlot(int n) {
        try {
            if (!save(true)) return "Ошибка записи";
            Files.copy(FILE, slot(n), StandardCopyOption.REPLACE_EXISTING);
            return "Сохранён " + n;
        } catch (IOException e) {
            return "Ошибка записи";
        }
    }

    static String loadSlot(int n) {
        if (!hasSlot(n)) return "Слот пуст";
        try {
            Files.copy(slot(n), FILE, StandardCopyOption.REPLACE_EXISTING);
            load();
            return "Загружен " + n;
        } catch (IOException e) {
            return "Ошибка чтения";
        }
    }

    // modules=true записывает и состояние функций (.cfg save)
    private static boolean save(boolean modules) {
        saved.stringPropertyNames().stream()
                .filter(k -> !k.startsWith("module.")).toList().forEach(saved::remove);
        if (modules) {
            for (Module m : Module.values()) saved.setProperty("module." + m.name(), String.valueOf(m.enabled));
        }
        for (Module m : Module.values()) {
            if (m.options().length > 0) saved.setProperty("option." + m.name(), String.valueOf(m.option));
        }
        saved.setProperty("hud", Hud.encode());
        saved.setProperty("aim.speed", String.valueOf(SimpleClient.aimSpeed));
        saved.setProperty("swing", Swing.encode());
        saved.setProperty("totem", Totem.encode());
        saved.setProperty("hudpos", HudLayout.encode());
        saved.setProperty("accounts", String.join(",", AccountScreen.recent));
        saved.setProperty("accent", String.valueOf(ClickGui.theme));
        saved.setProperty("gui.colors", ClickGui.back + "," + ClickGui.off + "," + ClickGui.ink);
        Aura.stored[Aura.profile] = Aura.encode();
        saved.setProperty("aura.profile", String.valueOf(Aura.profile));
        for (int i = 0; i < Aura.PROFILES.length; i++) {
            if (Aura.stored[i] != null) saved.setProperty("aura." + i, Aura.stored[i]);
        }
        saved.setProperty("friends", String.join(",", FRIENDS));
        BINDS.forEach((m, key) -> saved.setProperty("bind." + m.name(), key));
        WAYS.forEach((name, p) -> saved.setProperty("way." + name, p.x + " " + p.y + " " + p.z + " " + p.dimension));
        try (Writer out = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            saved.store(out, "Simple Client");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        saved.clear();
        try (Reader in = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            saved.load(in);
        } catch (IOException e) {
            return;
        }
        try {
            ClickGui.theme = Math.floorMod(Integer.parseInt(saved.getProperty("accent", "7")), ClickGui.COLORS.length);
            String[] gui = saved.getProperty("gui.colors", "0,0,0").split(",");
            ClickGui.back = Math.floorMod(Integer.parseInt(gui[0]), 4);
            ClickGui.off = Math.floorMod(Integer.parseInt(gui[1]), 4);
            ClickGui.ink = Math.floorMod(Integer.parseInt(gui[2]), 4);
        } catch (RuntimeException e) {
            ClickGui.theme = ClickGui.CUSTOM;
        }
        try {
            Aura.profile = Math.floorMod(Integer.parseInt(saved.getProperty("aura.profile", "0")), Aura.PROFILES.length);
        } catch (NumberFormatException e) {
            Aura.profile = 0;
        }
        for (int i = 0; i < Aura.PROFILES.length; i++) Aura.stored[i] = saved.getProperty("aura." + i);
        // "aura" — настройки из прошлой версии, они переходят в первый профиль
        if (Aura.stored[Aura.profile] == null) Aura.stored[Aura.profile] = saved.getProperty("aura");
        if (Aura.stored[Aura.profile] != null) Aura.decode(Aura.stored[Aura.profile]);
        try {
            SimpleClient.aimSpeed = Math.max(0, Math.min(1, Float.parseFloat(saved.getProperty("aim.speed", "0.4"))));
        } catch (NumberFormatException e) {
            SimpleClient.aimSpeed = 0.4f;
        }
        AccountScreen.recent.clear();
        for (String name : saved.getProperty("accounts", "").split(",")) {
            if (!name.isEmpty()) AccountScreen.recent.add(name);
        }
        HudLayout.decode(saved.getProperty("hudpos", ""));
        Totem.decode(saved.getProperty("totem", ""));
        Swing.decode(saved.getProperty("swing", ""));
        Hud.applyColor();
        Hud.decode(saved.getProperty("hud", ""));
        FRIENDS.clear();
        BINDS.clear();
        WAYS.clear();
        for (String name : saved.getProperty("friends", "").split(",")) {
            if (!name.isEmpty()) FRIENDS.add(name);
        }
        for (Module m : Module.values()) {
            String on = saved.getProperty("module." + m.name());
            if (on != null && Boolean.parseBoolean(on) != m.enabled) SimpleClient.toggle(m);
            String option = saved.getProperty("option." + m.name());
            if (option != null && m.options().length > 0) {
                try {
                    m.option = Math.floorMod(Integer.parseInt(option), m.options().length);
                } catch (NumberFormatException e) {
                    // остаётся значение по умолчанию
                }
            }
            String key = saved.getProperty("bind." + m.name());
            if (key != null && validKey(key)) BINDS.put(m, key);
        }
        for (String property : saved.stringPropertyNames()) {
            if (!property.startsWith("way.")) continue;
            String[] p = saved.getProperty(property).split(" ");
            try {
                WAYS.put(property.substring(4), new Point(Integer.parseInt(p[0]),
                        Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3]));
            } catch (RuntimeException e) {
                // повреждённая строка пропускается
            }
        }
    }

    private static void say(String text) {
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.sendMessage(Text.literal("§d[Simple] §f" + text), false);
    }
}
