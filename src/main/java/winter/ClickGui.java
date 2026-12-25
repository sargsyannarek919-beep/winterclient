package winter;

import java.util.Locale;
import java.util.Random;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    static final String[] NAMES = {"Fullbright", "AutoSprint", "HUD",
            "TargetHUD", "JumpCircle", "ChinaHat", "SnowTrail", "HitSnow", "Particles",
            "ArmorHUD", "Keystrokes", "Ping", "ModuleList",
            "Zoom", "SmoothCamera", "ViewModel", "SwingAnimations",
            "KillEffect", "SantaHat", "Halo", "Fireworks", "NightSky", "BlockOutline",
            "Crosshair", "Garland", "Notifications"};
    // клик по заголовку меняет тему
    private static final int[] THEMES = {0xFF4E3266, 0xFF2F7FB5, 0xFFB53F55, 0xFF2F9E6B};
    private static int theme;
    private static final String[] TITLES = {"Visuals", "World", "Player", "Interface"};
    // номера модулей из NAMES в каждой колонке
    private static final int[][] COLUMNS = {
            {4, 5, 18, 19, 6, 7, 17}, {0, 8, 20, 21, 22}, {1, 13, 14, 15, 16}, {2, 3, 9, 10, 11, 12, 23, 24, 25}};
    private static final int ROW = 18, GAP = 6, PANEL_H = 24 + 9 * ROW + 4;
    private final long opened = System.currentTimeMillis();
    private String search = "";
    private final float[][] snow = new float[120][3];
    private long last = System.currentTimeMillis();

    public ClickGui() {
        super(Text.literal("Winter ClickGUI"));
        Random r = new Random();
        for (float[] f : snow) {
            f[0] = r.nextFloat();
            f[1] = r.nextFloat();
            f[2] = 0.04f + r.nextFloat() * 0.1f;
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fillGradient(0, 0, width, height, 0x40000000, 0x40000000);

        long now = System.currentTimeMillis();
        float dt = Math.min((now - last) / 1000f, 0.1f);
        last = now;
        for (float[] f : snow) {
            f[1] = (f[1] + f[2] * dt) % 1f;
            int x = (int) (f[0] * width), y = (int) (f[1] * height);
            int size = f[2] > 0.09f ? 2 : 1;
            ctx.fill(x, y, x + size, y + size, 0xCCFFFFFF);
        }

        float left = 1 - Math.min(1, (now - opened) / 250f);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, left * left * 40, 0);
        int y = top();
        ctx.drawCenteredTextWithShadow(textRenderer, "❄ WINTER ❄", width / 2, y - 14, 0xFF9FDCFF);
        for (int c = 0; c < COLUMNS.length; c++) {
            int x = left(c), w = colWidth();
            panel(ctx, x, y, w, PANEL_H, 0xF01F1824);
            ctx.drawCenteredTextWithShadow(textRenderer, TITLES[c], x + w / 2, y + 8, 0xFFF4FBFF);
            ctx.fill(x + 8, y + 20, x + w - 8, y + 21, 0x30FFFFFF);
            int row = 0;
            for (int i : COLUMNS[c]) {
                if (!matches(i)) continue;
                int by = y + 24 + row++ * ROW;
                panel(ctx, x + 4, by, w - 8, ROW - 2, enabled(i) ? THEMES[theme] : 0xFF2A222F);
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(NAMES[i], w - 14),
                        x + 8, by + 4, enabled(i) ? 0xFFFFFFFF : 0xFFD8D0DE);
            }
        }
        panel(ctx, width / 2 - 70, y + PANEL_H + 6, 140, 18, 0xF01F1824);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Поиск" : search + "_",
                width / 2 - 62, y + PANEL_H + 11, search.isEmpty() ? 0xFF7F93AA : 0xFFFFFFFF);
        ctx.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (Math.abs(mx - width / 2.0) < 40 && my >= top() - 16 && my < top() - 2) {
            theme = (theme + 1) % THEMES.length;
            return true;
        }
        for (int c = 0; c < COLUMNS.length; c++) {
            int x = left(c), row = 0;
            for (int i : COLUMNS[c]) {
                if (!matches(i)) continue;
                int by = top() + 24 + row++ * ROW;
                if (mx >= x + 4 && mx < x + colWidth() - 4 && my >= by && my < by + ROW - 2) {
                    toggle(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (search.length() < 20) search += chr;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int top() {
        return Math.max(18, (height - PANEL_H - 24) / 2 + 8);
    }

    private int colWidth() {
        return Math.min(120, (width - 16 - GAP * 3) / 4);
    }

    private int left(int column) {
        return (width - colWidth() * 4 - GAP * 3) / 2 + column * (colWidth() + GAP);
    }

    private boolean matches(int i) {
        return NAMES[i].toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    // прямоугольник со скруглёнными углами
    private static void panel(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    static boolean enabled(int i) {
        return switch (i) {
            case 0 -> WinterClient.fullbright;
            case 1 -> WinterClient.autoSprint;
            case 2 -> WinterClient.hud;
            case 3 -> Visuals.targetHud;
            case 4 -> Visuals.jumpCircle;
            case 5 -> Visuals.chinaHat;
            case 6 -> Visuals.trail;
            case 7 -> Visuals.hitSnow;
            case 8 -> Visuals.particles;
            case 9 -> Extras.armorHud;
            case 10 -> Extras.keystrokes;
            case 11 -> Extras.ping;
            case 12 -> Extras.arrayList;
            case 13 -> Screenshot.zoom;
            case 14 -> Screenshot.smoothCamera;
            case 15 -> Screenshot.viewModel;
            case 16 -> Screenshot.swingAnimations;
            case 17 -> Visuals.killEffect;
            case 18 -> Visuals.santaHat;
            case 19 -> Visuals.halo;
            case 20 -> NewYear.fireworks;
            case 21 -> NewYear.nightSky;
            case 22 -> NewYear.blockOutline;
            case 23 -> NewYear.crosshair;
            case 24 -> NewYear.garland;
            default -> NewYear.notifications;
        };
    }

    static void toggle(int i) {
        switch (i) {
            case 0 -> WinterClient.fullbright = !WinterClient.fullbright;
            case 1 -> WinterClient.autoSprint = !WinterClient.autoSprint;
            case 2 -> WinterClient.hud = !WinterClient.hud;
            case 3 -> Visuals.targetHud = !Visuals.targetHud;
            case 4 -> Visuals.jumpCircle = !Visuals.jumpCircle;
            case 5 -> Visuals.chinaHat = !Visuals.chinaHat;
            case 6 -> Visuals.trail = !Visuals.trail;
            case 7 -> Visuals.hitSnow = !Visuals.hitSnow;
            case 8 -> Visuals.particles = !Visuals.particles;
            case 9 -> Extras.armorHud = !Extras.armorHud;
            case 10 -> Extras.keystrokes = !Extras.keystrokes;
            case 11 -> Extras.ping = !Extras.ping;
            case 12 -> Extras.arrayList = !Extras.arrayList;
            case 13 -> Screenshot.zoom = !Screenshot.zoom;
            case 14 -> Screenshot.smoothCamera = !Screenshot.smoothCamera;
            case 15 -> Screenshot.viewModel = !Screenshot.viewModel;
            case 16 -> Screenshot.swingAnimations = !Screenshot.swingAnimations;
            case 17 -> Visuals.killEffect = !Visuals.killEffect;
            case 18 -> Visuals.santaHat = !Visuals.santaHat;
            case 19 -> Visuals.halo = !Visuals.halo;
            case 20 -> NewYear.fireworks = !NewYear.fireworks;
            case 21 -> NewYear.nightSky = !NewYear.nightSky;
            case 22 -> NewYear.blockOutline = !NewYear.blockOutline;
            case 23 -> NewYear.crosshair = !NewYear.crosshair;
            case 24 -> NewYear.garland = !NewYear.garland;
            default -> NewYear.notifications = !NewYear.notifications;
        }
        // две шляпы сразу не надеть
        if (i == 5 && Visuals.chinaHat) Visuals.santaHat = false;
        if (i == 18 && Visuals.santaHat) Visuals.chinaHat = false;
        NewYear.notify(NAMES[i], enabled(i));
    }
}
