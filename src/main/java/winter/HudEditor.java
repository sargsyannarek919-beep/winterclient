package winter;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Перетаскивание элементов HUD мышью. Правый клик возвращает элемент на место. */
public class HudEditor extends Screen {
    private int dragged = -1, grabX, grabY;

    public HudEditor() {
        super(Text.literal("HUD Editor"));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        for (int i = 0; i < Hud.NAMES.length; i++) {
            int[] b = Hud.box(i, width, height);
            ctx.drawBorder(b[0], b[1], b[2], b[3], i == dragged ? 0xFFFFFFFF : ClickGui.accent());
            ctx.drawTextWithShadow(textRenderer, Hud.NAMES[i], b[0] + 3, b[1] + b[3] - 10, ClickGui.accent());
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Тяните мышью · ПКМ: сброс · Esc: сохранить",
                width / 2, height / 2 - 40, 0xFFFFFFFF);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = Hud.NAMES.length - 1; i >= 0; i--) {
            int[] b = Hud.box(i, width, height);
            if (mx < b[0] || mx >= b[0] + b[2] || my < b[1] || my >= b[1] + b[3]) continue;
            if (button == 1) {
                Hud.offset[i][0] = Hud.offset[i][1] = 0;
            } else {
                dragged = i;
                grabX = (int) mx - b[0];
                grabY = (int) my - b[1];
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged < 0) return false;
        int[] b = Hud.box(dragged, width, height);
        int x = Math.max(0, Math.min(width - b[2], (int) mx - grabX));
        int y = Math.max(0, Math.min(height - b[3], (int) my - grabY));
        Hud.offset[dragged][0] += x - b[0];
        Hud.offset[dragged][1] += y - b[1];
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = -1;
        return true;
    }

    @Override
    public void removed() {
        Hud.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
