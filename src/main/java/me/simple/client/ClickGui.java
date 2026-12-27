package me.simple.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Visuals", "Player", "Misc"};
    private static final int ROW = 17, GAP = 6, PANEL_H = 24 + 7 * ROW + 4;
    private String search = "";

    public ClickGui() { super(Text.literal("ClickGUI")); }

    private int colWidth() { return Math.min(104, (width - 16 - GAP * 4) / 5); }
    private int left(int c) { return (width - colWidth() * 5 - GAP * 4) / 2 + c * (colWidth() + GAP); }
    private int top() { return Math.max(8, (height - PANEL_H - 28) / 2); }

    private boolean shown(Module m, String category) {
        return m.category.equals(category)
                && m.title.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x50000000);
        int y = top(), w = colWidth();
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c);
            Ui.panel(ctx, x, y, w, PANEL_H, 0xF01E1A2B);
            ctx.drawCenteredTextWithShadow(textRenderer, CATEGORIES[c], x + w / 2, y + 8, 0xFFFFFFFF);
            int row = 0;
            for (Module m : Module.values()) {
                if (!shown(m, CATEGORIES[c])) continue;
                int by = y + 24 + row++ * ROW;
                Ui.panel(ctx, x + 4, by, w - 8, ROW - 2, m.enabled ? 0xFF5B4A8F : 0xFF282337);
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.title, w - 14),
                        x + 8, by + 4, m.enabled ? 0xFFFFFFFF : 0xFFC9C4D8);
            }
        }
        Ui.panel(ctx, width / 2 - 70, y + PANEL_H + 8, 140, 18, 0xF01E1A2B);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Поиск" : search + "_",
                width / 2 - 62, y + PANEL_H + 13, search.isEmpty() ? 0xFF8A849C : 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c), row = 0;
            for (Module m : Module.values()) {
                if (!shown(m, CATEGORIES[c])) continue;
                int by = top() + 24 + row++ * ROW;
                if (mx >= x + 4 && mx < x + colWidth() - 4 && my >= by && my < by + ROW - 2) {
                    SimpleClient.toggle(m);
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
