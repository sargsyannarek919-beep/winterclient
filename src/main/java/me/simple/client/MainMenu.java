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
        ctx.fillGradient(0, 0, width, height, 0xFF141414, 0xFF000000);
        ctx.drawTextWithShadow(textRenderer, "S I M P L E   C L I E N T", 24, 16, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Fabric · 1.21.4", 24, 28, 0xFF8A8A8A);

        int card = Math.min(90, height / 3), cardY = height / 2 - card / 2, textX = 36 + card;
        Ui.panel(ctx, 24, cardY, card, card, 0xFFFFFFFF);
        Ui.panel(ctx, 26, cardY + 2, card - 4, card - 4, 0xFF000000);
        big(ctx, "SP", 24 + card / 2 - textRenderer.getWidth("SP") * 3 / 2, height / 2 - 12, 0xFFFFFFFF);
        big(ctx, "SIMPLE", textX, height / 2 - 30, 0xFFFFFFFF);
        big(ctx, "CLIENT", textX, height / 2 - 2, 0xFF9A9A9A);
        ctx.drawTextWithShadow(textRenderer, "Твой клиент. Твой стиль.", textX, height / 2 + 28, 0xFFB8B8B8);

        for (int i = 0; i < BUTTONS.length; i++) {
            int x = buttonX(), y = buttonY(i), w = buttonWidth();
            boolean hover = over(i, mx, my);
            Ui.panel(ctx, x, y, w, H, hover ? 0xFFEDEDED : 0xFF181818);
            ctx.drawText(textRenderer, BUTTONS[i][0], x + 14, y + 8, hover ? 0xFF000000 : 0xFFFFFFFF, false);
            ctx.drawText(textRenderer, BUTTONS[i][1], x + 14, y + 20, hover ? 0xFF333333 : 0xFF777777, false);
            ctx.drawText(textRenderer, ">", x + w - 16, y + 13, hover ? 0xFF000000 : 0xFFFFFFFF, false);
        }

        Ui.panel(ctx, 24, height - 52, 160, 36, 0xFF181818);
        Ui.panel(ctx, 30, height - 46, 24, 24, 0xFFFFFFFF);
        String name = client.getSession().getUsername();
        ctx.drawText(textRenderer, name.substring(0, Math.min(1, name.length())), 39, height - 38, 0xFF000000, false);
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
