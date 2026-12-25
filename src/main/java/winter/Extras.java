package winter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;

public final class Extras {
    public static boolean armorHud, keystrokes, ping, arrayList = true;

    public static void render(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (arrayList) {
            // список включённых модулей справа сверху, длинные названия выше
            var on = new java.util.ArrayList<String>();
            for (int i = 0; i < ClickGui.NAMES.length; i++) {
                if (ClickGui.enabled(i)) on.add(ClickGui.NAMES[i]);
            }
            on.sort((a, b) -> mc.textRenderer.getWidth(b) - mc.textRenderer.getWidth(a));
            int y = 2;
            for (String name : on) {
                int left = w - mc.textRenderer.getWidth(name) - 8;
                ctx.fill(left, y, w - 2, y + 10, 0x90102840);
                ctx.fill(w - 2, y, w, y + 10, 0xFF5FC8FF);
                ctx.drawTextWithShadow(mc.textRenderer, name, left + 3, y + 1, 0xFF9FDCFF);
                y += 10;
            }
        }
        if (ping && mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) {
                ctx.drawTextWithShadow(mc.textRenderer, "Ping: " + entry.getLatency() + " ms", 4, 40, 0xFFFFFFFF);
            }
        }
        if (armorHud) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                var stack = mc.player.getEquippedStack(slots[i]);
                if (stack.isEmpty()) continue;
                int y = 54 + i * 18;
                ctx.drawItem(stack, 4, y);
                ctx.drawStackOverlay(mc.textRenderer, stack, 4, y);
            }
        }
        if (keystrokes) {
            var o = mc.options;
            int x = w - 70, y = h - 90;
            key(ctx, mc, o.forwardKey, "W", x + 22, y, 20);
            key(ctx, mc, o.leftKey, "A", x, y + 22, 20);
            key(ctx, mc, o.backKey, "S", x + 22, y + 22, 20);
            key(ctx, mc, o.rightKey, "D", x + 44, y + 22, 20);
            key(ctx, mc, o.jumpKey, "___", x, y + 44, 64);
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, KeyBinding k, String label, int x, int y, int width) {
        ctx.fill(x, y, x + width, y + 20, k.isPressed() ? 0xFF3A8FC4 : 0x90102840);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
