package me.simple.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "Misc"};
    private static final String[] ICONS = {"⚔", "✈", "☀", "☻", "✎"};
    private static final int ROW = 14, GAP = 8, COL = 100;
    private static final int PANEL_W = COL * 5 + GAP * 4;
    // фиолетовый, белый, синий, красный, зелёный, розовый, оранжевый
    static final int[] COLORS = {0xFF5B4A8F, 0xFFEDEDED, 0xFF2F6FD0, 0xFFC0394B, 0xFF2E9E62, 0xFFD0569A, 0xFFD9822B};
    static int theme = 1;
    private String search = "";

    public ClickGui() { super(Text.literal("ClickGUI")); }

    // высота панелей по самой длинной категории
    private int panelHeight() {
        int longest = 0;
        for (String category : CATEGORIES) {
            int count = 0;
            for (Module m : Module.values()) {
                if (m.category.equals(category)) count++;
            }
            longest = Math.max(longest, count);
        }
        return 24 + longest * ROW + 4;
    }

    // всё меню уменьшается, если не помещается на маленьком экране
    private float scale() {
        return Math.min(1f, Math.min((width - 8f) / PANEL_W, (height - 8f) / (panelHeight() + 48)));
    }

    private int viewWidth() { return (int) (width / scale()); }
    private int viewHeight() { return (int) (height / scale()); }
    private int left(int c) { return (viewWidth() - PANEL_W) / 2 + c * (COL + GAP); }
    private int top() { return Math.max(4, (viewHeight() - panelHeight() - 48) / 2); }
    private int swatchX(int i) { return viewWidth() / 2 - (COLORS.length * 18 - 4) / 2 + i * 18; }
    private int swatchY() { return top() + panelHeight() + 32; }

    private static boolean hasSettings(Module m) {
        return m == Module.KILL_AURA || m.options().length > 0;
    }

    private boolean shown(Module m, String category) {
        return m.category.equals(category)
                && m.title.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        applyBlur();
        ctx.fill(0, 0, width, height, 0x20000000);
        ctx.getMatrices().push();
        ctx.getMatrices().scale(scale(), scale(), 1);
        int y = top(), h = panelHeight(), middle = viewWidth() / 2;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c);
            Ui.round(ctx, x, y, COL, h, 9, 0x70384668);
            ctx.drawTextWithShadow(textRenderer, CATEGORIES[c], x + 8, y + 8, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, ICONS[c], x + COL - 16, y + 8, 0xFFFFFFFF);
            ctx.fill(x + 8, y + 20, x + COL - 8, y + 21, 0x30FFFFFF);
            int row = 0;
            for (Module m : Module.values()) {
                if (!shown(m, CATEGORIES[c])) continue;
                int by = y + 24 + row++ * ROW;
                if (m.enabled) Ui.round(ctx, x + 4, by, COL - 8, ROW - 1, 5, COLORS[theme] & 0x00FFFFFF | 0x90000000);
                // на белой теме текст включённой функции чёрный
                boolean dark = m.enabled && theme == 1;
                int textColor = dark ? 0xFF000000 : 0xFFFFFFFF;
                ctx.drawText(textRenderer, textRenderer.trimToWidth(m.title, COL - 24),
                        x + 8, by + 3, textColor, !dark);
                if (hasSettings(m)) {
                    ctx.drawText(textRenderer, "...", x + COL - 14, by + 1, dark ? 0xFF404040 : 0x80FFFFFF, false);
                }
            }
        }
        Ui.round(ctx, middle - 70, y + h + 8, 140, 18, 7, 0xD0202028);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Поиск по модулям" : search + "_",
                middle - 62, y + h + 13, search.isEmpty() ? 0xFFB0B0BC : 0xFFFFFFFF);
        // крестик рядом с поиском: в углу его закрывают кнопки лаунчера
        Ui.panel(ctx, middle + 76, y + h + 8, 18, 18, 0xF0C0394B);
        ctx.drawCenteredTextWithShadow(textRenderer, "X", middle + 85, y + h + 13, 0xFFFFFFFF);
        for (int i = 0; i < COLORS.length; i++) {
            int x = swatchX(i), sy = swatchY();
            if (i == theme) Ui.panel(ctx, x - 2, sy - 2, 18, 18, 0xFFFFFFFF);
            Ui.panel(ctx, x, sy, 14, 14, i == theme ? COLORS[i] : COLORS[i] & 0xDDFFFFFF);
            if (i == theme && theme == 1) ctx.fill(x + 5, sy + 5, x + 9, sy + 9, 0xFF000000);
        }
        ctx.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double screenX, double screenY, int button) {
        double mx = screenX / scale(), my = screenY / scale();
        int middle = viewWidth() / 2, searchY = top() + panelHeight() + 8;
        // крестик: на телефоне клавиши Esc может не быть
        if (mx >= middle + 76 && mx < middle + 94 && my >= searchY && my < searchY + 18) {
            close();
            return true;
        }
        for (int i = 0; i < COLORS.length; i++) {
            if (mx >= swatchX(i) && mx < swatchX(i) + 14 && my >= swatchY() && my < swatchY() + 14) {
                theme = i;
                Commands.saveColor();
                return true;
            }
        }
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c), row = 0;
            for (Module m : Module.values()) {
                if (!shown(m, CATEGORIES[c])) continue;
                int by = top() + 24 + row++ * ROW;
                if (mx >= x + 4 && mx < x + COL - 4 && my >= by && my < by + ROW - 1) {
                    // правая часть кнопки или правый клик открывают настройки
                    if (hasSettings(m) && (button == 1 || mx >= x + COL - 22)) {
                        client.setScreen(m == Module.KILL_AURA ? new AuraScreen(this) : new ModuleScreen(this, m));
                    } else {
                        SimpleClient.toggle(m);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (search.length() < 20) search += chr;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean shouldPause() { return false; }
}
