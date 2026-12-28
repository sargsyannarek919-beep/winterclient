package winter;

import java.time.LocalTime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/** Главное меню MetaClient1.1.1-0. Фон и кнопки рисуются кодом. */
public class WinterMenu extends Screen {
    public WinterMenu() {
        super(Text.literal("MetaClient1.1.1-0"));
    }

    // x, y, ширина: две длинные кнопки, две в ряд и выход
    private int[][] buttons() {
        int x = width / 2 - 80, y = height / 2 - 22;
        return new int[][] {{x, y, 160}, {x, y + 23, 160}, {x, y + 46, 78}, {x + 82, y + 46, 78}, {x + 40, y + 71, 80}};
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        double t = System.currentTimeMillis() % 1_000_000L / 1000.0;
        int accent = ClickGui.accent() & 0xFFFFFF;
        ctx.fillGradient(0, 0, width, height, mix(accent, 0.20f), mix(accent, 0.34f));

        // мягкие ленты-волны: широкое свечение и тонкий яркий край
        for (int k = 0; k < 5; k++) {
            for (int x = 0; x < width; x += 2) {
                double p = x / (double) width;
                int y = (int) (height * (0.22 + k * 0.15
                        + 0.17 * Math.sin(p * (4.5 + k) + t * (0.25 + k * 0.05) + k * 1.7)
                        + 0.06 * Math.sin(p * 11 - t * 0.4 + k)));
                int thick = 6 + (int) (16 * Math.abs(Math.sin(p * 3 + k + t * 0.15)));
                ctx.fillGradient(x, y, x + 2, y + thick, 0x40000000 | accent, accent);
                ctx.fill(x, y, x + 2, y + 1, 0x70000000 | accent);
            }
        }
        // звёзды мерцают
        for (int i = 0; i < 60; i++) {
            int x = (i * 137 + 29) % Math.max(1, width);
            int y = (i * 89 + 13) % Math.max(1, height);
            int alpha = 50 + (int) (90 * (0.5 + 0.5 * Math.sin(t * 1.5 + i)));
            ctx.fill(x, y, x + 1, y + 1, alpha << 24 | 0xFFFFFF);
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int accent = ClickGui.accent();
        int cx = width / 2, top = height / 2 - 22;

        // ромб-логотип
        for (int i = -8; i <= 8; i++) {
            int half = 8 - Math.abs(i);
            ctx.fill(cx - half, top - 50 + i, cx + half + 1, top - 49 + i, accent);
            if (half > 4) ctx.fill(cx - half + 4, top - 50 + i, cx + half - 3, top - 49 + i, 0xFF2A1422);
        }

        int hour = LocalTime.now().getHour();
        String hello = (hour < 5 ? "Good night, " : hour < 12 ? "Good morning, "
                : hour < 18 ? "Good afternoon, " : "Good evening, ");
        String name = client.getSession().getUsername();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, top - 34, 0);
        ctx.getMatrices().scale(1.5f, 1.5f, 1);
        int left = -(textRenderer.getWidth(hello) + textRenderer.getWidth(name)) / 2;
        ctx.drawTextWithShadow(textRenderer, hello, left, 0, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, name, left + textRenderer.getWidth(hello), 0, accent);
        ctx.getMatrices().pop();
        ctx.drawCenteredTextWithShadow(textRenderer, "Select a mode to start your session", cx, top - 16, 0xFFA98C9C);

        String[] labels = {"Multiplayer", "Singleplayer", "Themes", "Settings", "Exit"};
        String[] icons = {"◎", "◉", "✿", "⚙", ""};
        int[][] b = buttons();
        for (int i = 0; i < b.length; i++) {
            int x = b[i][0], y = b[i][1], w = b[i][2];
            boolean over = over(b[i], mx, my);
            int fill = (over ? 0x70000000 : 0x30000000) | (accent & 0xFFFFFF);
            ctx.fill(x + 1, y, x + w - 1, y + 20, fill);
            ctx.fill(x, y + 1, x + 1, y + 19, fill);
            ctx.fill(x + w - 1, y + 1, x + w, y + 19, fill);
            if (over) ctx.fill(x + 1, y + 19, x + w - 1, y + 20, accent);
            if (i == 4) {
                ctx.drawCenteredTextWithShadow(textRenderer, labels[i], x + w / 2, y + 6, 0xFFF6EDF3);
            } else {
                ctx.drawTextWithShadow(textRenderer, labels[i], x + 8, y + 6, 0xFFF6EDF3);
                ctx.drawTextWithShadow(textRenderer, icons[i], x + w - 14, y + 6, accent);
            }
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "MetaClient1.1.1-0 · не связан с Mojang", cx, height - 12, 0xFFB79BAB);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int[][] b = buttons();
        for (int i = 0; i < b.length; i++) {
            if (button != 0 || !over(b[i], mx, my)) continue;
            switch (i) {
                case 0 -> client.setScreen(new MultiplayerScreen(this));
                case 1 -> client.setScreen(new SelectWorldScreen(this));
                case 2 -> ClickGui.nextTheme();
                case 3 -> client.setScreen(new OptionsScreen(this, client.options));
                default -> client.scheduleStop();
            }
            return true;
        }
        return false;
    }

    private static boolean over(int[] b, double mx, double my) {
        return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + 20;
    }

    // тёмный оттенок цвета темы
    private static int mix(int color, float k) {
        int r = (int) ((color >> 16 & 255) * k) + 8, g = (int) ((color >> 8 & 255) * k), b = (int) ((color & 255) * k) + 8;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
