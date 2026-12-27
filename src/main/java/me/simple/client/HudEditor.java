package me.simple.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Перемещение элементов HUD: тянуть пальцем или нажать на элемент, а потом на новое место. */
public class HudEditor extends Screen {
    private int selected = -1;
    private double grabX, grabY;

    public HudEditor() { super(Text.literal("HUD")); }

    @Override
    protected void init() {
        // без включённого HUD двигать было бы нечего
        Module.INTERFACE.enabled = true;
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(width / 2 - 104, height / 2 + 30, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить"), b -> {
            for (int[] offset : HudLayout.offsets) offset[0] = offset[1] = 0;
        }).dimensions(width / 2 + 4, height / 2 + 30, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Тяни элемент или нажми на него, а потом на новое место",
                width / 2, height / 2 + 16, 0xFFFFFFFF);
        for (int i = 0; i < HudLayout.NAMES.length; i++) {
            int[] r = HudLayout.rect(i, width, height);
            int color = i == selected ? 0xFF55FF55 : 0x90FFFFFF;
            ctx.drawBorder(r[0], r[1], r[2], r[3], color);
            ctx.drawTextWithShadow(textRenderer, HudLayout.NAMES[i], r[0] + 2, r[1] + 2, color);
        }
    }

    // не размываем игру: под редактором должен быть виден настоящий HUD
    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x40000000);
    }

    private void move(double x, double y) {
        int[] r = HudLayout.rect(selected, width, height);
        int nx = (int) Math.max(0, Math.min(width - r[2], x)), ny = (int) Math.max(0, Math.min(height - r[3], y));
        HudLayout.offsets[selected][0] += nx - r[0];
        HudLayout.offsets[selected][1] += ny - r[1];
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        for (int i = HudLayout.NAMES.length - 1; i >= 0; i--) {
            int[] r = HudLayout.rect(i, width, height);
            if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) continue;
            selected = i;
            grabX = mx - r[0];
            grabY = my - r[1];
            return true;
        }
        if (selected >= 0) {
            int[] r = HudLayout.rect(selected, width, height);
            move(mx - r[2] / 2.0, my - r[3] / 2.0);
            selected = -1;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (selected >= 0) move(mx - grabX, my - grabY);
        return true;
    }

    @Override
    public void close() {
        Commands.saveSettings();
        client.setScreen(null);
    }

    @Override
    public boolean shouldPause() { return false; }
}
