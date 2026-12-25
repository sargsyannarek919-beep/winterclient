package winter;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Зимнее главное меню. Весь фон рисуется кодом. */
public class WinterMenu extends Screen {
    public WinterMenu() {
        super(Text.literal("Winter Menu"));
    }

    @Override
    protected void init() {
        button(0, "Одиночная игра", () -> client.setScreen(new SelectWorldScreen(this)));
        button(1, "Сетевая игра", () -> client.setScreen(new MultiplayerScreen(this)));
        button(2, "Настройки", () -> client.setScreen(new OptionsScreen(this, client.options)));
        button(3, "Выход", () -> client.scheduleStop());
    }

    private void button(int i, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
                .dimensions(width / 2 - 75, height / 2 - 20 + i * 24, 150, 20).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        double t = System.currentTimeMillis() % 1_000_000L / 1000.0;
        ctx.fillGradient(0, 0, width, height, 0xFF050B24, 0xFF12305A);

        // звёзды
        for (int i = 0; i < 90; i++) {
            int x = (i * 137 + 29) % Math.max(1, width);
            int y = (i * 71 + 13) % Math.max(1, height / 2);
            ctx.fill(x, y, x + 1, y + 1, 0x99FFFFFF);
        }
        // северное сияние: мягкие вертикальные полосы
        for (int x = 0; x < width; x += 3) {
            int top = (int) (height * 0.12 + Math.sin(x * 0.018 + t * 0.4) * 18 + Math.sin(x * 0.051 - t * 0.3) * 8);
            int mid = top + 30;
            int color = Math.sin(x * 0.011 + t * 0.2) > 0 ? 0x2FE89A : 0x8A5CF0;
            ctx.fillGradient(x, top, x + 3, mid, color, 0x66000000 | color);
            ctx.fillGradient(x, mid, x + 3, mid + 45, 0x66000000 | color, color);
        }
        // горы со снежными вершинами и замёрзшее озеро
        int ground = height * 3 / 4;
        for (int x = 0; x < width; x += 2) {
            int peak = ground - 20 - (int) (Math.abs(Math.sin(x * 0.013)) * 40 + Math.abs(Math.sin(x * 0.047)) * 12);
            ctx.fill(x, peak, x + 2, ground, 0xFF1C2E52);
            ctx.fill(x, peak, x + 2, peak + 7, 0xFFDCEBFA);
        }
        ctx.fillGradient(0, ground, width, height, 0xFF2A5478, 0xFF0B1B30);
        // ёлки по краям
        for (int i = 0; i < 6; i++) {
            tree(ctx, 14 + i * 22, ground + 8 + (i % 2) * 6);
            tree(ctx, width - 14 - i * 22, ground + 8 + (i % 2) * 6);
        }
        // снег
        for (int i = 0; i < 100; i++) {
            int x = (int) ((i * 97 + Math.sin(t + i) * 6 + width) % Math.max(1, width));
            int y = (int) ((i * 53 + t * (12 + i % 5 * 5)) % Math.max(1, height));
            ctx.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, 0xCCFFFFFF);
        }
    }

    private static void tree(DrawContext ctx, int x, int bottom) {
        for (int i = 0; i < 24; i++) {
            int half = 1 + i % 8 / 2 + i / 4;
            ctx.fill(x - half, bottom - 32 + i, x + half, bottom - 31 + i, i % 8 == 0 ? 0xFFCFE3F5 : 0xFF0C2A2E);
        }
        ctx.fill(x - 1, bottom - 8, x + 2, bottom - 3, 0xFF2B1B12);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "❄ WINTER CLIENT ❄", width / 2, height / 2 - 46, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Зима в Minecraft", width / 2, height / 2 - 34, 0xFF7FD4FF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Не связан с Mojang", width / 2, height - 12, 0xFF9AAEC4);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
