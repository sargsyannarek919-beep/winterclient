package me.simple.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Visuals", "Player", "Misc"};
    private static final int ROW = 17, GAP = 6, PANEL_H = 24 + 9 * ROW + 4;
    // фиолетовый, белый, синий, красный, зелёный, розовый, оранжевый
    static final int[] COLORS = {0xFF5B4A8F, 0xFFEDEDED, 0xFF2F6FD0, 0xFFC0394B, 0xFF2E9E62, 0xFFD0569A, 0xFFD9822B};
    static int theme = 1;
    private String search = "";

    private int swatchX(int i) { return width / 2 - (COLORS.length * 18 - 4) / 2 + i * 18; }
    private int swatchY() { return top() + PANEL_H + 32; }

    public ClickGui() { super(Text.literal("ClickGUI")); }

    private int colWidth() { return Math.min(104, (width - 16 - GAP * 4) / 5); }
    private int left(int c) { return (width - colWidth() * 5 - GAP * 4) / 2 + c * (colWidth() + GAP); }
    private int top() { return Math.max(8, (height - PANEL_H - 48) / 2); }

    private static boolean hasSettings(Module m) {
        return m == Module.KILL_AURA || m.options().length > 0;
    }

    private boolean shown(Module m, String category) {
        return m.category.equals(category)
                && m.title.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x30000000);
        int y = top(), w = colWidth();
        // крестик рядом с поиском: в углу его закрывают кнопки лаунчера
        Ui.panel(ctx, width / 2 + 76, y + PANEL_H + 8, 18, 18, 0xF0C0394B);
        ctx.drawCenteredTextWithShadow(textRenderer, "X", width / 2 + 85, y + PANEL_H + 13, 0xFFFFFFFF);
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c);
            Ui.round(ctx, x, y, w, PANEL_H, 11, 0x40FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, CATEGORIES[c], x + w / 2, y + 8, 0xFFFFFFFF);
            int row = 0;
            for (Module m : Module.values()) {
                if (!shown(m, CATEGORIES[c])) continue;
                int by = y + 24 + row++ * ROW;
                if (m.enabled) Ui.round(ctx, x + 4, by, w - 8, ROW - 2, 6, COLORS[theme] & 0x00FFFFFF | 0x90000000);
                // на белой теме текст включённой функции чёрный
                int textColor = m.enabled && theme == 1 ? 0xFF000000 : 0xFFFFFFFF;
                // тень нужна выключенным: на светлом небе белый текст иначе не читается
                ctx.drawText(textRenderer, textRenderer.trimToWidth(m.title, w - 20),
                        x + 8, by + 4, textColor, !(m.enabled && theme == 1));
                if (hasSettings(m)) ctx.drawText(textRenderer, "⋮", x + w - 11, by + 3, textColor, false);
            }
        }
        Ui.round(ctx, width / 2 - 70, y + PANEL_H + 8, 140, 18, 8, 0x50FFFFFF);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Поиск" : search + "_",
                width / 2 - 62, y + PANEL_H + 13, search.isEmpty() ? 0xFFE0E0E8 : 0xFFFFFFFF);
        for (int i = 0; i < COLORS.length; i++) {
            int x = swatchX(i), sy = swatchY();
            if (i == theme) Ui.panel(ctx, x - 2, sy - 2, 18, 18, 0xFFFFFFFF);
            Ui.panel(ctx, x, sy, 14, 14, i == theme ? COLORS[i] : COLORS[i] & 0xDDFFFFFF);
            if (i == theme && theme == 1) ctx.fill(x + 5, sy + 5, x + 9, sy + 9, 0xFF000000);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // крестик: на телефоне клавиши Esc может не быть
        if (mx >= width / 2 + 76 && mx < width / 2 + 94 && my >= top() + PANEL_H + 8 && my < top() + PANEL_H + 26) {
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
                if (mx >= x + 4 && mx < x + colWidth() - 4 && my >= by && my < by + ROW - 2) {
                    // правая часть кнопки или правый клик открывают настройки
                    if (hasSettings(m) && (button == 1 || mx >= x + colWidth() - 22)) {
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
