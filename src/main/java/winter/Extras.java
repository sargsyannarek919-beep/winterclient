package winter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;

public final class Extras {
    public static boolean armorHud, keystrokes, ping, arrayList = true;
    public static boolean cps, potions;
    private static final java.util.ArrayDeque<Long> clicks = new java.util.ArrayDeque<>();
    private static boolean mouseDown;

    public static void render(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (arrayList) {
            Hud.begin(ctx, Hud.LIST);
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
            Hud.end(ctx);
        }
        if (potions) {
            Hud.begin(ctx, Hud.POTIONS);
            int y = h / 2 - 30;
            for (var e : mc.player.getStatusEffects()) {
                String time = e.isInfinite() ? "∞" : e.getDuration() / 20 + "с";
                var name = net.minecraft.text.Text.translatable(e.getTranslationKey())
                        .append(" " + (e.getAmplifier() + 1) + " · " + time);
                ctx.drawTextWithShadow(mc.textRenderer, name, 26, y, ClickGui.accent());
                y += 11;
            }
            Hud.end(ctx);
        }
        if (armorHud) {
            Hud.begin(ctx, Hud.ARMOR);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                var stack = mc.player.getEquippedStack(slots[i]);
                if (stack.isEmpty()) continue;
                int y = 54 + i * 18;
                ctx.drawItem(stack, 4, y);
                ctx.drawStackOverlay(mc.textRenderer, stack, 4, y);
            }
            Hud.end(ctx);
        }
        if (keystrokes) {
            Hud.begin(ctx, Hud.KEYS);
            var o = mc.options;
            int x = w - 70, y = h - 90;
            key(ctx, mc, o.forwardKey, "W", x + 22, y, 20);
            key(ctx, mc, o.leftKey, "A", x, y + 22, 20);
            key(ctx, mc, o.backKey, "S", x + 22, y + 22, 20);
            key(ctx, mc, o.rightKey, "D", x + 44, y + 22, 20);
            key(ctx, mc, o.jumpKey, "___", x, y + 44, 64);
            Hud.end(ctx);
        }
    }

    // ping и CPS входят в блок Info
    static void renderInfo(DrawContext ctx, MinecraftClient mc) {
        if (ping && mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) {
                ctx.drawTextWithShadow(mc.textRenderer, "Ping: " + entry.getLatency() + " ms", 4, 40, 0xFFFFFFFF);
            }
        }
        if (cps) {
            boolean down = mc.currentScreen == null && org.lwjgl.glfw.GLFW.glfwGetMouseButton(
                    mc.getWindow().getHandle(), 0) == 1;
            long now = System.currentTimeMillis();
            if (down && !mouseDown) clicks.add(now);
            mouseDown = down;
            while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
            ctx.drawTextWithShadow(mc.textRenderer, "CPS: " + clicks.size(), 70, 16, 0xFFFFFFFF);
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, KeyBinding k, String label, int x, int y, int width) {
        ctx.fill(x, y, x + width, y + 20, k.isPressed() ? 0xFF3A8FC4 : 0x90102840);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
