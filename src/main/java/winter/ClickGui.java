package winter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Окно модулей: вкладки, карточки в колонках, боковая панель. */
public class ClickGui extends Screen {
    static final String[] NAMES = {"Fullbright", "AutoSprint", "HUD",
            "TargetHUD", "JumpCircle", "ChinaHat", "SnowTrail", "HitSnow", "Particles",
            "ArmorHUD", "Keystrokes", "Ping", "ModuleList",
            "Zoom", "SmoothCamera", "ViewModel", "SwingAnimations",
            "KillEffect", "SantaHat", "Halo", "Fireworks", "NightSky", "BlockOutline",
            "Crosshair", "Garland", "Notifications", "HitColor", "TargetRing", "CPS", "Potions", "HitMarker", "DeathCoords", "NoRain"};
    // описания в том же порядке, что и NAMES
    private static final String[] INFO = {
            "Ночное зрение", "Бег без удержания клавиши", "Ник, FPS и координаты",
            "Здоровье цели под прицелом", "Кольцо при прыжке", "Шляпа над головой", "След из снежинок",
            "Снежинки при ударе", "Снег вокруг вас", "Ваша броня и прочность", "Нажатые клавиши на экране",
            "Задержка до сервера", "Список включённых модулей", "Приближение на клавишу C", "Плавная камера",
            "Положение предмета в руке", "Анимация взмаха", "Эффект после победы над целью", "Новогодняя шапка",
            "Нимб над головой", "Салюты в небе", "Праздничное ночное небо", "Подсветка блока", "Свой прицел",
            "Гирлянда на экране", "Сообщения о модулях", "Цвет вспышки урона", "3D-кольцо на видимой цели",
            "Клики в секунду", "Активные эффекты и время",
            "Метка у прицела при ударе", "Координаты смерти в чате", "Убирает дождь на вашем экране"};
    private static final String[] TITLES = {"Visuals", "World", "Player", "Interface"};
    private static final int[][] TABS = {
            {4, 5, 18, 19, 6, 7, 17, 26, 27, 30}, {0, 8, 20, 21, 22, 32}, {1, 13, 14, 15, 16}, {2, 3, 9, 10, 11, 12, 23, 24, 25, 28, 29, 31}};
    private static final String[] THEME_NAMES = {"Pink", "Blue", "Red", "Violet", "Toxis", "Turquoise"};
    private static final int[] THEMES = {0xFFF59AC4, 0xFF7D92FF, 0xFFFF6B73, 0xFFA98BFF, 0xFF6CF25A, 0xFF35E6C0};
    private static final int CARD = 56, GAP = 5;
    private static int theme, tab;
    private static boolean light, deep = true;

    private String search = "";
    private int scroll, binding = -1;
    private boolean swallowChar;
    // область окна, считается по размеру экрана
    private int x, y, w, h, side, cols, cardW;

    public ClickGui() {
        super(Text.literal("MetaClient ClickGUI"));
    }

    private void layout() {
        w = Math.min(width - 12, 470);
        h = Math.min(height - 16, 270);
        x = (width - w) / 2;
        y = (height - h) / 2;
        side = w >= 370 ? 100 : 80;
        int area = w - side - 12;
        cols = Math.max(1, Math.min(3, area / 108));
        cardW = (area - GAP * (cols - 1)) / cols;
    }

    private List<Integer> visible() {
        var list = new ArrayList<Integer>();
        if (search.isEmpty()) {
            for (int i : TABS[tab]) list.add(i);
        } else {
            for (int i = 0; i < NAMES.length; i++) {
                if (NAMES[i].toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) list.add(i);
            }
        }
        return list;
    }

    private int maxScroll(int count) {
        int rows = (count + cols - 1) / cols;
        return Math.max(0, rows * (CARD + GAP) - GAP - (h - 36));
    }

    private int[] card(int n) {
        return new int[] {x + 6 + n % cols * (cardW + GAP), y + 30 + n / cols * (CARD + GAP) - scroll};
    }

    private int tabX(int t) {
        int tx = x + 24;
        for (int i = 0; i < t; i++) tx += textRenderer.getWidth(TITLES[i]) + 12;
        return tx;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        layout();
        int accent = THEMES[theme];
        int window = light ? 0xF5ECE9EE : 0xF5101216;
        int box = light ? 0xFFFFFFFF : 0xFF181B21;
        int field = light ? 0xFFE4E0E6 : 0xFF23272F;
        int fg = light ? 0xFF1E1A20 : 0xFFF2F4F7;
        int dim = light ? 0xFF6E6872 : 0xFF8B919C;

        ctx.fill(0, 0, width, height, 0x60000000);
        if (deep) {
            panel(ctx, x + 6, y + 7, w, h, 0x70000000);
            panel(ctx, x + 2, y + 3, w, h, darker(accent));
        }
        panel(ctx, x, y, w, h, window);

        label(ctx, "◈", x + 10, y + 10, accent);
        for (int t = 0; t < TITLES.length; t++) {
            boolean on = search.isEmpty() && t == tab;
            label(ctx, TITLES[t], tabX(t), y + 10, on ? fg : dim);
            if (on) ctx.fill(tabX(t), y + 21, tabX(t) + textRenderer.getWidth(TITLES[t]), y + 23, accent);
        }

        var list = visible();
        scroll = Math.max(0, Math.min(scroll, maxScroll(list.size())));
        ctx.enableScissor(x, y + 30, x + w - side, y + h - 6);
        for (int n = 0; n < list.size(); n++) {
            int i = list.get(n);
            int[] c = card(n);
            panel(ctx, c[0], c[1], cardW, CARD, box);
            label(ctx, textRenderer.trimToWidth(NAMES[i], cardW - 30), c[0] + 6, c[1] + 6, fg);
            // переключатель
            int sx = c[0] + cardW - 22;
            panel(ctx, sx, c[1] + 5, 16, 9, enabled(i) ? accent : field);
            panel(ctx, enabled(i) ? sx + 8 : sx + 1, c[1] + 6, 7, 7, enabled(i) ? 0xFFFFFFFF : dim);
            List<OrderedText> lines = textRenderer.wrapLines(StringVisitable.plain(INFO[i]), cardW - 12);
            for (int l = 0; l < Math.min(2, lines.size()); l++) {
                ctx.drawText(textRenderer, lines.get(l), c[0] + 6, c[1] + 18 + l * 9, dim, false);
            }
            String key = Commands.bindOf(NAMES[i]);
            panel(ctx, c[0] + 6, c[1] + 39, cardW - 12, 13, field);
            label(ctx, binding == i ? "Нажмите клавишу" : "Бинд: " + (key == null ? "None" : key),
                    c[0] + 10, c[1] + 42, binding == i ? accent : fg);
        }
        ctx.disableScissor();

        // боковая панель
        int px = x + w - side, pw = side - 6;
        panel(ctx, px, y + 6, pw, h - 12, box);
        label(ctx, "Панель", px + 6, y + 12, fg);
        String[] rows = {search.isEmpty() ? "Поиск..." : search + "_", "Тема: " + THEME_NAMES[theme],
                light ? "Светлая" : "Тёмная", deep ? "Режим 3D" : "Режим 2D", "Двигать HUD"};
        for (int r = 0; r < rows.length; r++) {
            panel(ctx, px + 4, y + 26 + r * 19, pw - 8, 16, r == 4 ? accent : field);
            label(ctx, textRenderer.trimToWidth(rows[r], pw - 14), px + 8, y + 30 + r * 19,
                    r == 4 ? 0xFF14101A : r == 0 && search.isEmpty() ? dim : fg);
        }
        if (h > 160) {
            label(ctx, "Включено:", px + 6, y + 126, dim);
            int count = 0;
            for (int i = 0; i < NAMES.length; i++) if (enabled(i)) count++;
            label(ctx, count + " из " + NAMES.length, px + 6, y + 137, accent);
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        layout();
        binding = -1;
        for (int t = 0; t < TITLES.length; t++) {
            if (my >= y + 4 && my < y + 26 && mx >= tabX(t) - 6 && mx < tabX(t) + textRenderer.getWidth(TITLES[t]) + 6) {
                tab = t;
                search = "";
                scroll = 0;
                return true;
            }
        }
        int px = x + w - side;
        if (mx >= px + 4 && mx < px + side - 10) {
            for (int r = 0; r < 5; r++) {
                if (my < y + 26 + r * 19 || my >= y + 42 + r * 19) continue;
                if (r == 0) search = "";
                if (r == 1) theme = (theme + 1) % THEMES.length;
                if (r == 2) light = !light;
                if (r == 3) deep = !deep;
                if (r == 4) client.setScreen(new HudEditor());
                saveTheme();
                return true;
            }
        }
        if (my < y + 30 || my >= y + h - 6 || mx >= px) return false;
        var list = visible();
        for (int n = 0; n < list.size(); n++) {
            int[] c = card(n);
            if (mx < c[0] || mx >= c[0] + cardW || my < c[1] || my >= c[1] + CARD) continue;
            if (my >= c[1] + 39) binding = list.get(n);
            else toggle(list.get(n));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        layout();
        scroll = Math.max(0, Math.min(maxScroll(visible().size()), scroll - (int) (vertical * 20)));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (swallowChar) {
            swallowChar = false;
            return true;
        }
        if (search.length() < 14) search += chr;
        scroll = 0;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        swallowChar = false;
        if (binding >= 0) {
            // буквы и цифры: клавиша; Delete или Esc убирают бинд
            if (keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                Commands.setBind(NAMES[binding], null);
            } else if ((keyCode >= 'A' && keyCode <= 'Z') || (keyCode >= '0' && keyCode <= '9')) {
                Commands.setBind(NAMES[binding], String.valueOf((char) keyCode));
                swallowChar = true;
            } else {
                return true;
            }
            binding = -1;
            return true;
        }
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

    private static int darker(int color) {
        return 0xFF000000 | ((color & 0xFEFEFE) >> 1);
    }

    private void label(DrawContext ctx, String text, int tx, int ty, int color) {
        ctx.drawText(textRenderer, text, tx, ty, color, false);
    }

    // прямоугольник со скруглёнными углами
    private static void panel(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    static void nextTheme() {
        theme = (theme + 1) % THEMES.length;
        saveTheme();
    }

    private static java.nio.file.Path themeFile() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("winterclient-theme.txt");
    }

    private static void saveTheme() {
        try {
            java.nio.file.Files.writeString(themeFile(), theme + " " + light + " " + deep);
        } catch (java.io.IOException e) {
            System.err.println("Meta Client: " + e);
        }
    }

    static void loadTheme() {
        try {
            if (!java.nio.file.Files.exists(themeFile())) return;
            String[] a = java.nio.file.Files.readString(themeFile()).trim().split(" ");
            theme = Math.floorMod(Integer.parseInt(a[0]), THEMES.length);
            light = Boolean.parseBoolean(a[1]);
            deep = Boolean.parseBoolean(a[2]);
        } catch (java.io.IOException | IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            System.err.println("Meta Client: " + e);
        }
    }

    static boolean deep() {
        return deep;
    }

    static int accent() {
        return THEMES[theme];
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
            case 26 -> Visuals.hitColor;
            case 27 -> Visuals.targetRing;
            case 28 -> Extras.cps;
            case 29 -> Extras.potions;
            case 30 -> Visuals.hitMarker;
            case 31 -> Visuals.deathCoords;
            case 32 -> Visuals.noRain;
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
            case 26 -> Visuals.hitColor = !Visuals.hitColor;
            case 27 -> Visuals.targetRing = !Visuals.targetRing;
            case 28 -> Extras.cps = !Extras.cps;
            case 29 -> Extras.potions = !Extras.potions;
            case 30 -> Visuals.hitMarker = !Visuals.hitMarker;
            case 31 -> Visuals.deathCoords = !Visuals.deathCoords;
            case 32 -> Visuals.noRain = !Visuals.noRain;
            default -> NewYear.notifications = !NewYear.notifications;
        }
        // две шляпы сразу не надеть
        if (i == 5 && Visuals.chinaHat) Visuals.santaHat = false;
        if (i == 18 && Visuals.santaHat) Visuals.chinaHat = false;
        NewYear.notify(NAMES[i], enabled(i));
    }
}
