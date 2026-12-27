package me.simple.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ClickGui extends Screen {
    public ClickGui() { super(Text.literal("Simple Client")); }

    @Override
    protected void init() {
        Module[] modules = Module.values();
        for (int i = 0; i < modules.length; i++) {
            Module m = modules[i];
            int x = width / 2 - 125 + (i % 2) * 130;
            int y = 40 + (i / 2) * 24;
            addDrawableChild(ButtonWidget.builder(label(m), button -> {
                SimpleClient.toggle(m);
                button.setMessage(label(m));
            }).dimensions(x, y, 120, 20).build());
        }
    }

    private static Text label(Module m) {
        return Text.literal((m.enabled ? "§a" : "§7") + m.title + (m.enabled ? " [ON]" : " [OFF]"));
    }

    @Override
    public boolean shouldPause() { return false; }
}
