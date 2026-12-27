package me.simple.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class MainMenu extends Screen {
    private static final String[] BUTTONS = {"⌂  Singleplayer", "☺  Multiplayer", "✎  AltManager", "⚙  Settings"};

    public MainMenu() { super(Text.literal("Simple Client")); }

    private int buttonY(int i) { return height / 2 - 26 + i * 24; }

    private boolean over(double mx, double my, int x, int y, int w) {
        return mx >= x && mx < x + w && my >= y && my < y + 20;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xFF101014, 0xFF060608);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, "§dSP§r Simple Client", cx, height / 2 - 62, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Version 1.21.4", cx, height / 2 - 49, 0xFF777780);
        for (int i = 0; i < BUTTONS.length; i++) {
            int w = i == 3 ? 126 : 150, y = buttonY(i);
            boolean hover = over(mx, my, cx - 75, y, w);
            Ui.round(ctx, cx - 75, y, w, 20, 7, hover ? 0xFF2C2C36 : 0xFF18181E);
            ctx.drawCenteredTextWithShadow(textRenderer, BUTTONS[i], cx - 75 + w / 2, y + 6, hover ? 0xFFFFFFFF : 0xFFB8B8C0);
        }
        // выход — маленькая кнопка рядом с настройками
        boolean exit = over(mx, my, cx + 55, buttonY(3), 20);
        Ui.round(ctx, cx + 55, buttonY(3), 20, 20, 7, exit ? 0xFF8A2E3A : 0xFF18181E);
        ctx.drawCenteredTextWithShadow(textRenderer, "X", cx + 65, buttonY(3) + 6, 0xFFB8B8C0);
        ctx.drawCenteredTextWithShadow(textRenderer, client.getSession().getUsername(), cx, buttonY(4) + 8, 0xFF55555F);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int x = width / 2 - 75;
        if (over(mx, my, x, buttonY(0), 150)) client.setScreen(new SelectWorldScreen(this));
        else if (over(mx, my, x, buttonY(1), 150)) client.setScreen(new MultiplayerScreen(this));
        else if (over(mx, my, x, buttonY(2), 150)) client.setScreen(new AccountScreen(this));
        else if (over(mx, my, x, buttonY(3), 126)) client.setScreen(new OptionsScreen(this, client.options));
        else if (over(mx, my, x + 130, buttonY(3), 20)) client.scheduleStop();
        else return false;
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
