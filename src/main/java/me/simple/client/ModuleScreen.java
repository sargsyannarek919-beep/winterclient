package me.simple.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Выбор: выключить функцию или включить её с одним из значений. */
public class ModuleScreen extends Screen {
    private final Screen parent;
    private final Module module;

    public ModuleScreen(Screen parent, Module module) {
        super(Text.literal(module.title));
        this.parent = parent;
        this.module = module;
    }

    @Override
    protected void init() {
        String[] options = module.options();
        for (int i = -1; i < options.length; i++) {
            int value = i;
            boolean chosen = i < 0 ? !module.enabled : module.enabled && module.option == i;
            String label = (chosen ? "§a> " : "§f") + (i < 0 ? "Выключить" : options[i]);
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                if (value >= 0) module.option = value;
                if (module.enabled != value >= 0) SimpleClient.toggle(module);
                Commands.saveSettings();
                clearAndInit();
            }).dimensions(width / 2 - 100, 40 + (i + 1) * 24, 200, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
                .dimensions(width / 2 - 60, 48 + (options.length + 1) * 24, 120, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, module.title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
