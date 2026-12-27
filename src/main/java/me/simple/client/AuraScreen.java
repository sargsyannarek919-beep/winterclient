package me.simple.client;

import java.util.function.Supplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class AuraScreen extends Screen {
    private final Screen parent;
    private int index;

    public AuraScreen(Screen parent) {
        super(Text.literal("Attack Aura"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        index = 0;
        addDrawableChild(ButtonWidget.builder(Text.literal("Профиль: §d" + Aura.PROFILES[Aura.profile]), b -> {
            Aura.next();
            Commands.saveSettings();
            clearAndInit();
        }).dimensions(width / 2 - 154, 34, 308, 20).build());
        index = 2;
        option(() -> "Игроки: " + yes(Aura.players), () -> Aura.players = !Aura.players);
        option(() -> "Мобы: " + yes(Aura.mobs), () -> Aura.mobs = !Aura.mobs);
        option(() -> "Животные: " + yes(Aura.animals), () -> Aura.animals = !Aura.animals);
        option(() -> "Жители: " + yes(Aura.villagers), () -> Aura.villagers = !Aura.villagers);
        option(() -> "Невидимые: " + yes(Aura.invisible), () -> Aura.invisible = !Aura.invisible);
        option(() -> "Сброс спринта: " + yes(Aura.sprintReset), () -> Aura.sprintReset = !Aura.sprintReset);
        option(() -> "Криты: " + Aura.CRITS[Aura.crits], () -> Aura.crits = (Aura.crits + 1) % Aura.CRITS.length);
        option(() -> "Дистанция: " + Aura.range(), () -> Aura.range = (Aura.range + 1) % Aura.RANGES.length);
        option(() -> "Приоритет: " + (Aura.byHealth ? "здоровье" : "дистанция"), () -> Aura.byHealth = !Aura.byHealth);
        option(() -> "Ударов/сек: " + (Aura.speed == 0 ? "по кулдауну" : Aura.SPEEDS[Aura.speed]),
                () -> Aura.speed = (Aura.speed + 1) % Aura.SPEEDS.length);
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(width / 2 - 60, 34 + 6 * 24 + 4, 120, 20).build());
    }

    private static String yes(boolean value) { return value ? "§aда" : "§7нет"; }

    private void option(Supplier<String> label, Runnable change) {
        int x = width / 2 - 154 + (index % 2) * 158, y = 34 + (index / 2) * 24;
        index++;
        addDrawableChild(ButtonWidget.builder(Text.literal(label.get()), button -> {
            change.run();
            button.setMessage(Text.literal(label.get()));
            Commands.saveSettings();
        }).dimensions(x, y, 150, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Attack Aura", width / 2, 16, 0xFFFFFFFF);
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
