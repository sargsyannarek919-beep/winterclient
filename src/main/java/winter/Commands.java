package winter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

/** Команды чата с точкой. Они не отправляются на сервер. */
public final class Commands {
    // ключи: friend.<ник>, bind.<модуль>, way.<имя>
    private static final Properties data = new Properties();
    private static final Set<String> held = new HashSet<>();
    private static int[] gps;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("winterclient.properties");
    }

    public static void register() {
        if (Files.exists(file())) {
            try (var in = Files.newBufferedReader(file())) {
                data.load(in);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("Winter Client: " + e);
            }
        }
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String[] a = message.trim().split("\\s+");
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case ".friend" -> friend(a);
                case ".bind" -> bind(a);
                case ".gps" -> gps(a);
                case ".way" -> way(a);
                default -> {
                    return true;
                }
            }
            return false;
        });
    }

    public static boolean isFriend(String name) {
        return data.containsKey("friend." + name.toLowerCase(Locale.ROOT));
    }

    private static void friend(String[] a) {
        if (a.length == 3 && a[1].equalsIgnoreCase("add")) {
            put("friend." + a[2].toLowerCase(Locale.ROOT), a[2]);
            say("Друг добавлен: " + a[2]);
        } else if (a.length == 3 && a[1].equalsIgnoreCase("remove")) {
            remove("friend." + a[2].toLowerCase(Locale.ROOT));
        } else if (a.length == 2 && a[1].equalsIgnoreCase("list")) {
            list("friend.");
        } else {
            say(".friend add <ник> | remove <ник> | list");
        }
    }

    private static void bind(String[] a) {
        if (a.length == 4 && a[1].equalsIgnoreCase("add")) {
            String module = module(a[2]);
            String key = a[3].toUpperCase(Locale.ROOT);
            if (module == null || !key.matches("[A-Z0-9]")) {
                say("Нужен модуль из меню и одна буква или цифра");
                return;
            }
            put("bind." + module, key);
            say(module + " -> " + key);
        } else if (a.length == 3 && a[1].equalsIgnoreCase("remove") && module(a[2]) != null) {
            remove("bind." + module(a[2]));
        } else if (a.length == 2 && a[1].equalsIgnoreCase("list")) {
            list("bind.");
        } else {
            say(".bind add <модуль> <клавиша> | remove <модуль> | list");
        }
    }

    private static void gps(String[] a) {
        if (a.length == 2 && a[1].equalsIgnoreCase("off")) {
            gps = null;
            say("GPS выключен");
            return;
        }
        if (a.length == 3) {
            try {
                gps = new int[] {Integer.parseInt(a[1]), Integer.parseInt(a[2])};
                say("GPS: " + gps[0] + " " + gps[1]);
                return;
            } catch (NumberFormatException e) {
                // покажем подсказку ниже
            }
        }
        say(".gps <x> <z> | off");
    }

    private static void way(String[] a) {
        var p = MinecraftClient.getInstance().player;
        String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";
        String key = a.length > 2 ? "way." + a[2].toLowerCase(Locale.ROOT) : null;
        if (sub.equals("add") && a.length == 3) {
            put(key, p.getBlockX() + " " + p.getBlockZ());
            say("Метка сохранена: " + a[2]);
        } else if (sub.equals("add") && a.length == 5 && a[3].matches("-?\\d{1,8}") && a[4].matches("-?\\d{1,8}")) {
            put(key, a[3] + " " + a[4]);
            say("Метка сохранена: " + a[2]);
        } else if (sub.equals("go") && a.length == 3 && data.containsKey(key)) {
            String[] xz = data.getProperty(key).split(" ");
            gps(new String[] {".gps", xz[0], xz[1]});
        } else if (sub.equals("remove") && a.length == 3) {
            remove(key);
        } else if (sub.equals("list")) {
            list("way.");
        } else {
            say(".way add <имя> [x z] | go <имя> | remove <имя> | list");
        }
    }

    public static void tick(MinecraftClient mc) {
        for (int i = 0; i < ClickGui.NAMES.length; i++) {
            String name = ClickGui.NAMES[i];
            String key = data.getProperty("bind." + name);
            // буквы и цифры в GLFW совпадают с ASCII
            boolean down = key != null && mc.currentScreen == null
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), key.charAt(0));
            if (!down) held.remove(name);
            else if (held.add(name)) ClickGui.toggle(i);
        }
    }

    public static void renderGps(DrawContext ctx, MinecraftClient mc) {
        if (gps == null) return;
        double dx = gps[0] + 0.5 - mc.player.getX(), dz = gps[1] + 0.5 - mc.player.getZ();
        double turn = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYaw();
        String arrow = String.valueOf("↑↗→↘↓↙←↖".charAt(Math.floorMod((int) Math.round(turn / 45), 8)));
        ctx.drawCenteredTextWithShadow(mc.textRenderer,
                arrow + " " + (int) Math.hypot(dx, dz) + " м", ctx.getScaledWindowWidth() / 2, 8, 0xFF9FDCFF);
    }

    static String bindOf(String module) {
        return data.getProperty("bind." + module);
    }

    static void setBind(String module, String key) {
        if (key == null) data.remove("bind." + module);
        else data.setProperty("bind." + module, key);
        save();
    }

    private static String module(String s) {
        for (String n : ClickGui.NAMES) {
            if (n.equalsIgnoreCase(s)) return n;
        }
        return null;
    }

    private static void list(String prefix) {
        var lines = new TreeSet<String>();
        for (String k : data.stringPropertyNames()) {
            if (k.startsWith(prefix)) lines.add(k.substring(prefix.length()) + ": " + data.getProperty(k));
        }
        say(lines.isEmpty() ? "Список пуст" : String.join(", ", lines));
    }

    private static void put(String key, String value) {
        data.setProperty(key, value);
        save();
    }

    private static void remove(String key) {
        say(data.remove(key) != null ? "Удалено" : "Не найдено");
        save();
    }

    private static void save() {
        try (var out = Files.newBufferedWriter(file())) {
            data.store(out, "Winter Client");
        } catch (IOException e) {
            say("Не удалось сохранить настройки");
        }
    }

    private static void say(String text) {
        var p = MinecraftClient.getInstance().player;
        if (p != null) p.sendMessage(Text.literal("§b[Winter] §f" + text), false);
    }
}
