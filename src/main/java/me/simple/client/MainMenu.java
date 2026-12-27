package me.simple.client;

import java.time.LocalDateTime;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class MainMenu extends Screen {
    private static final String[] ICONS = {"☺", "☻", "✎", "⚙", "⏻"};
    private static final String[] TITLES = {"Одиночная игра", "Сетевая игра", "Аккаунты", "Настройки", "Выход"};
    private static final String[] DAYS = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота",
            "Воскресенье"};
    private static final String[] MONTHS = {"января", "февраля", "марта", "апреля", "мая", "июня", "июля",
            "августа", "сентября", "октября", "ноября", "декабря"};
    private static final int SIZE = 26, GAP = 8;

    public MainMenu() { super(Text.literal("Simple Client")); }

    private int buttonX(int i) { return (width - ICONS.length * SIZE - (ICONS.length - 1) * GAP) / 2 + i * (SIZE + GAP); }

    private boolean over(int i, double mx, double my) {
        return mx >= buttonX(i) && mx < buttonX(i) + SIZE && my >= height / 2 && my < height / 2 + SIZE;
    }

    // светлый фон с мягкими дугами
    private void background(DrawContext ctx) {
        ctx.fillGradient(0, 0, width, height, 0xFFD4D8E2, 0xFFA6A8C0);
        double drift = Math.sin(System.currentTimeMillis() / 3000.0) * 0.015;
        for (int x = 0; x < width; x += 2) {
            double u = (double) x / width;
            int first = (int) (height * (0.14 + u * u * 1.05 + drift));
            int second = (int) (height * (0.58 + u * u * 1.6 - drift));
            ctx.fillGradient(x, first, x + 2, first + height / 3, 0xFF8A90B8, 0xFF585870);
            ctx.fillGradient(x, first + height / 3, x + 2, height, 0xFF585870, 0xFF8C869C);
            ctx.fill(x, first - 1, x + 2, first + 1, 0xC0EDEAF8);
            if (second < height) {
                ctx.fillGradient(x, second, x + 2, second + height / 5, 0xFFD8D0E4, 0xFF5A6088);
                ctx.fillGradient(x, second + height / 5, x + 2, height, 0xFF5A6088, 0xFF45466A);
            }
        }
    }

    private void scaled(DrawContext ctx, String text, float x, float y, float scale, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        ctx.drawCenteredTextWithShadow(textRenderer, text, 0, 0, color);
        ctx.getMatrices().pop();
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        background(ctx);
        var now = LocalDateTime.now();
        ctx.drawCenteredTextWithShadow(textRenderer, "● Simple Client", width / 2, 5, 0xFFFFFFFF);
        String date = DAYS[now.getDayOfWeek().getValue() - 1] + ", " + now.getDayOfMonth() + " "
                + MONTHS[now.getMonthValue() - 1];
        ctx.drawCenteredTextWithShadow(textRenderer, date, width / 2, 22, 0xFFFFFFFF);
        scaled(ctx, String.format("%02d:%02d", now.getHour(), now.getMinute()), width / 2f, 34, 3.5f, 0xFFFFFFFF);
        for (int i = 0; i < ICONS.length; i++) {
            boolean hover = over(i, mx, my);
            Ui.round(ctx, buttonX(i), height / 2, SIZE, SIZE, 13, hover ? 0x90FFFFFF : 0x30FFFFFF);
            scaled(ctx, ICONS[i], buttonX(i) + SIZE / 2f + 0.5f, height / 2f + 6, 1.7f, 0xFFFFFFFF);
            if (hover) ctx.drawCenteredTextWithShadow(textRenderer, TITLES[i], width / 2, height / 2 + SIZE + 8, 0xFFFFFFFF);
        }
        String name = client.getSession().getUsername();
        ctx.drawCenteredTextWithShadow(textRenderer, name, width / 2, height - 14, 0xFFFFFFFF);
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
