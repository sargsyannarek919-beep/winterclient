package me.simple.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class MainMenu extends Screen {
    private static final String[][] BUTTONS = {
            {"Одиночная игра", "Создать или продолжить мир"},
            {"Сетевая игра", "Подключиться к серверу"},
            {"Настройки", "Настройки игры"},
            {"Выход", "Закрыть игру"}};
    private static final int H = 34, GAP = 7;

    public MainMenu() { super(Text.literal("Simple Client")); }

    private int buttonWidth() { return Math.min(260, width * 2 / 5); }
    private int buttonX() { return width - buttonWidth() - 24; }
    private int buttonY(int i) { return (height - 4 * H - 3 * GAP) / 2 + i * (H + GAP); }

    private boolean over(int i, double mx, double my) {
        return mx >= buttonX() && mx < buttonX() + buttonWidth() && my >= buttonY(i) && my < buttonY(i) + H;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xFF15141F, 0xFF050508);
        ctx.drawTextWithShadow(textRenderer, "S I M P L E   C L I E N T", 24, 16, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Fabric · 1.21.4", 24, 28, 0xFF7F78C8);

        big(ctx, "SIMPLE", 24, height / 2 - 34, 0xFFF0F0FF);
        big(ctx, "CLIENT", 24, height / 2 - 6, 0xFF8F93F0);
        ctx.drawTextWithShadow(textRenderer, "Твой клиент. Твой стиль.", 24, height / 2 + 26, 0xFFB0B0BC);

        for (int i = 0; i < BUTTONS.length; i++) {
            int x = buttonX(), y = buttonY(i), w = buttonWidth();
            boolean hover = over(i, mx, my);
            Ui.panel(ctx, x, y, w, H, hover ? 0xFF7A78B8 : 0xFF1C1B24);
            ctx.drawTextWithShadow(textRenderer, BUTTONS[i][0], x + 14, y + 8, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, BUTTONS[i][1], x + 14, y + 20, hover ? 0xFFE4E4F4 : 0xFF77757F);
            ctx.drawTextWithShadow(textRenderer, ">", x + w - 16, y + 13, 0xFFFFFFFF);
        }

        Ui.panel(ctx, 24, height - 52, 160, 36, 0xFF1C1B24);
        Ui.panel(ctx, 30, height - 46, 24, 24, 0xFF9A96F0);
        String name = client.getSession().getUsername();
        ctx.drawCenteredTextWithShadow(textRenderer, name.substring(0, Math.min(1, name.length())), 42, height - 38, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, name, 62, height - 38, 0xFFFFFFFF);
    }

    private void big(DrawContext ctx, String text, int x, int y, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(3, 3, 1);
        ctx.drawTextWithShadow(textRenderer, text, 0, 0, color);
        ctx.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        if (over(0, mx, my)) client.setScreen(new SelectWorldScreen(this));
        else if (over(1, mx, my)) client.setScreen(new MultiplayerScreen(this));
        else if (over(2, mx, my)) client.setScreen(new OptionsScreen(this, client.options));
        else if (over(3, mx, my)) client.scheduleStop();
        else return false;
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
