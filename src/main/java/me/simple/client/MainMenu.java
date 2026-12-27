package me.simple.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class MainMenu extends Screen {
    private static final String[] BUTTONS = {"Single", "Servers", "Alt mgr", "Settings", "Exit"};
    private static final String[] ICONS = {"☺", "☻", "✎", "⚙", "⏻"};
    private static final String[] CHANGELOG = {"[+] Новое главное меню", "[+] Swing Animation", "[+] HUD: новые панели",
            "[+] Клавиши WASD на экране", "[+] Attack Aura: ползунки дистанции", "[/] Светящийся шлейф Trails"};
    private static final int ROW = 18;

    public MainMenu() { super(Text.literal("Simple Client")); }

    private int buttonY(int i) { return height - 12 - (BUTTONS.length - i) * ROW; }

    private boolean over(int i, double mx, double my) {
        return mx >= 16 && mx < 126 && my >= buttonY(i) && my < buttonY(i) + ROW;
    }

    // плавный фиолетовый «туман» из нескольких синусоид
    private void nebula(DrawContext ctx) {
        double t = System.currentTimeMillis() / 4000.0;
        int cell = 8;
        for (int x = 0; x < width; x += cell) {
            for (int y = 0; y < height; y += cell) {
                double u = x / 90.0, v = y / 70.0;
                double a = Math.sin(u + Math.sin(v * 1.3 + t)) + Math.sin(v * 0.9 - t * 0.7 + Math.sin(u * 0.7))
                        + Math.sin((u + v) * 1.7 + t * 0.5) * 0.5;
                double glow = Math.max(0, Math.min(1, (a + 2.5) / 5));
                double pink = Math.max(0, Math.sin(u * 0.8 - v * 1.1 + t * 0.9));
                int r = (int) (15 + glow * glow * (120 + 120 * pink));
                int g = (int) (glow * glow * 25);
                int b = (int) (30 + glow * 215);
                ctx.fill(x, y, x + cell, y + cell, 0xFF000000 | r << 16 | g << 8 | b);
            }
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        nebula(ctx);
        String title = "§l§oSIMPLE CLIENT";
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, height * 0.24f, 0);
        ctx.getMatrices().scale(3, 3, 1);
        ctx.drawCenteredTextWithShadow(textRenderer, title, 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().pop();

        ctx.drawTextWithShadow(textRenderer, "Changelog", width - 190, 8, 0xFFFFFFFF);
        for (int i = 0; i < CHANGELOG.length; i++) {
            ctx.drawTextWithShadow(textRenderer, CHANGELOG[i], width - 184, 20 + i * 10, 0xFFE0D8F0);
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            boolean hover = over(i, mx, my);
            int y = buttonY(i) + 4, color = hover ? 0xFFFFFFFF : 0xFFD0C4E8;
            ctx.drawTextWithShadow(textRenderer, BUTTONS[i], 90 - textRenderer.getWidth(BUTTONS[i]) + (hover ? 4 : 0), y, color);
            ctx.drawTextWithShadow(textRenderer, ICONS[i], 100, y, color);
        }
        String name = client.getSession().getUsername();
        ctx.drawTextWithShadow(textRenderer, name, width - textRenderer.getWidth(name) - 8, height - 14, 0xFFE0D8F0);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        if (over(0, mx, my)) client.setScreen(new SelectWorldScreen(this));
        else if (over(1, mx, my)) client.setScreen(new MultiplayerScreen(this));
        else if (over(2, mx, my)) client.setScreen(new AccountScreen(this));
        else if (over(3, mx, my)) client.setScreen(new OptionsScreen(this, client.options));
        else if (over(4, mx, my)) client.scheduleStop();
        else return false;
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
