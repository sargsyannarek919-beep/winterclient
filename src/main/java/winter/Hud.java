package winter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;

/** Положение элементов HUD (сдвиг от стандартного места) и 3D-подложки. */
public final class Hud {
    static final String[] NAMES = {"Info", "Armor", "Keys", "Modules", "Potions", "Target"};
    static final int INFO = 0, ARMOR = 1, KEYS = 2, LIST = 3, POTIONS = 4, TARGET = 5;
    static final int[][] offset = new int[NAMES.length][2];
    private static boolean loaded;

    /** x, y, ширина, высота элемента с учётом сдвига; всегда внутри экрана. */
    static int[] box(int id, int w, int h) {
        load();
        int[] b = switch (id) {
            case INFO -> new int[] {2, 4, 130, 46};
            case ARMOR -> new int[] {2, 52, 22, 74};
            case KEYS -> new int[] {w - 72, h - 92, 68, 68};
            case LIST -> new int[] {w - 100, 0, 100, 110};
            case POTIONS -> new int[] {24, h / 2 - 32, 110, 52};
            default -> new int[] {w / 2 + 12, h / 2 + 12, 120, 34};
        };
        b[0] = Math.max(0, Math.min(w - b[2], b[0] + offset[id][0]));
        b[1] = Math.max(0, Math.min(h - b[3], b[1] + offset[id][1]));
        return b;
    }

    /** Ставит элемент на место; после рисования нужен end(). */
    static void begin(DrawContext ctx, int id) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int[] now = box(id, w, h);
        int[] saved = offset[id].clone();
        offset[id][0] = offset[id][1] = 0;
        int[] base = box(id, w, h);
        offset[id][0] = saved[0];
        offset[id][1] = saved[1];
        if (ClickGui.deep() && id != LIST && id != KEYS) {
            int x = now[0], y = now[1], side = 0xFF000000 | ((ClickGui.accent() & 0xFEFEFE) >> 1);
            ctx.fill(x + 5, y + 5, x + now[2] + 5, y + now[3] + 5, 0x50000000);
            ctx.fill(x + 2, y + 2, x + now[2] + 2, y + now[3] + 2, side);
            ctx.fill(x, y, x + now[2], y + now[3], 0xE01F1824);
        }
        ctx.getMatrices().push();
        ctx.getMatrices().translate(now[0] - base[0], now[1] - base[1], 0);
    }

    static void end(DrawContext ctx) {
        ctx.getMatrices().pop();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("winterclient-hud.properties");
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        if (!Files.exists(file())) return;
        var p = new Properties();
        try (var in = Files.newBufferedReader(file())) {
            p.load(in);
            for (int i = 0; i < NAMES.length; i++) {
                offset[i][0] = Integer.parseInt(p.getProperty(NAMES[i] + ".x", "0"));
                offset[i][1] = Integer.parseInt(p.getProperty(NAMES[i] + ".y", "0"));
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Meta Client: " + e);
        }
    }

    static void save() {
        var p = new Properties();
        for (int i = 0; i < NAMES.length; i++) {
            p.setProperty(NAMES[i] + ".x", String.valueOf(offset[i][0]));
            p.setProperty(NAMES[i] + ".y", String.valueOf(offset[i][1]));
        }
        try (var out = Files.newBufferedWriter(file())) {
            p.store(out, "Meta Client HUD");
        } catch (IOException e) {
            System.err.println("Meta Client: " + e);
        }
    }
}
