package me.simple.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;

/** Элементы интерфейса, цвет клиента и настройки Atmosphere. */
final class Hud {
    static final String[] NAMES = {"Ватермарка", "Кейбинды", "Эффекты", "Перезарядки", "Инвентарь", "Координаты", "Броня", "Клавиши"};
    static final boolean[] shown = {true, true, true, true, false, true, true, true};
    static final float[] hsv = {0.72f, 0.45f, 0.95f};
    static float tint = 0.3f, vignette = 0.4f;

    static void applyColor() {
        ClickGui.COLORS[ClickGui.CUSTOM] = 0xFF000000 | MathHelper.hsvToRgb(hsv[0] * 0.999f, hsv[1], hsv[2]);
    }

    static String encode() {
        StringBuilder s = new StringBuilder();
        for (boolean b : shown) s.append(b ? '1' : '0');
        return s + "," + hsv[0] + "," + hsv[1] + "," + hsv[2] + "," + tint + "," + vignette;
    }

    static void decode(String text) {
        String[] a = text.split(",");
        if (a.length != 6) return;
        for (int i = 0; i < shown.length && i < a[0].length(); i++) shown[i] = a[0].charAt(i) == '1';
        try {
            for (int i = 0; i < 3; i++) hsv[i] = MathHelper.clamp(Float.parseFloat(a[i + 1]), 0, 1);
            tint = MathHelper.clamp(Float.parseFloat(a[4]), 0, 1);
            vignette = MathHelper.clamp(Float.parseFloat(a[5]), 0, 1);
        } catch (NumberFormatException e) {
            // остаются прежние значения
        }
        applyColor();
    }

    static void atmosphere(DrawContext ctx) {
        if (!Module.AMBIENCE.enabled) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int[] colors = {0xFF9A55, 0xFFF4D0, 0x20306A, 0xBFD8FF, 0xFF5A20, 0xFF9CC4, 0xD9822B, 0x303848};
        int color = colors[Module.AMBIENCE.option];
        ctx.fill(0, 0, w, h, (int) (tint * 60) << 24 | color);
        int dark = (int) (vignette * 190) << 24;
        ctx.fillGradient(0, 0, w, h / 3, dark, 0);
        ctx.fillGradient(0, h * 2 / 3, w, h, 0, dark);
    }

    static void render(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        var p = mc.player;
        var text = mc.textRenderer;
        int accent = ClickGui.COLORS[ClickGui.theme];
        var entry = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        if (shown[0]) {
            HudLayout.push(ctx, 0);
            var server = mc.getCurrentServerEntry();
            String top = "SimpleClient | " + mc.getSession().getUsername() + " | " + mc.getCurrentFps() + " fps | "
                    + (entry == null ? 0 : entry.getLatency()) + " ms";
            String bottom = server == null ? "Одиночная игра" : "Айпи: " + server.address;
            int half = Math.max(text.getWidth(top), text.getWidth(bottom)) / 2 + 8;
            Ui.slant(ctx, w / 2 - half, 4, half * 2, 27, accent);
            ctx.drawCenteredTextWithShadow(text, top, w / 2, 8, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(text, bottom, w / 2, 19, 0xFFB8C4D8);
            HudLayout.pop(ctx);
        }
        if (shown[1]) {
            HudLayout.push(ctx, 1);
            List<String> lines = new ArrayList<>();
            Commands.binds().forEach((m, key) -> lines.add(m.title + "  [" + key.toUpperCase(java.util.Locale.ROOT) + "]"));
            box(ctx, mc, "KeyBind", lines, 6, 42);
            HudLayout.pop(ctx);
        }
        if (shown[2]) {
            HudLayout.push(ctx, 2);
            List<String> lines = new ArrayList<>();
            for (var effect : p.getStatusEffects()) {
                int seconds = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
                lines.add(effect.getEffectType().value().getName().getString() + " "
                        + (effect.getAmplifier() + 1) + "  " + time);
            }
            box(ctx, mc, "Potions", lines, 112, 42);
            HudLayout.pop(ctx);
        }
        if (shown[3]) {
            HudLayout.push(ctx, 3);
            float left = p.getItemCooldownManager().getCooldownProgress(new ItemStack(Items.ENDER_PEARL), 0f);
            if (left > 0) box(ctx, mc, "Cooldowns", List.of("Жемчуг " + (int) (left * 100) + "%"), w / 2 - 48, 36);
            HudLayout.pop(ctx);
        }
        if (shown[4]) {
            HudLayout.push(ctx, 4);
            int x = w - 172, y = h - 90;
            Ui.slant(ctx, x - 12, y - 14, 174, 70, accent);
            ctx.drawTextWithShadow(text, "Inventory", x + 108, y - 11, 0xFFFFFFFF);
            for (int i = 9; i < 36; i++) {
                ItemStack stack = p.getInventory().getStack(i);
                int sx = x + (i % 9) * 18, sy = y + (i / 9 - 1) * 18;
                ctx.drawItem(stack, sx, sy);
                ctx.drawStackOverlay(text, stack, sx, sy);
            }
            HudLayout.pop(ctx);
        }
        if (shown[5]) {
            HudLayout.push(ctx, 5);
            chips(ctx, mc, 6, h - 17, p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(),
                    String.format("%.2f bps", Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ) * 20));
            HudLayout.pop(ctx);
        }
        if (shown[6]) {
            HudLayout.push(ctx, 6);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            int x = w / 2 + 100, y = h - 38;
            Ui.slant(ctx, x, y, 100, 34, accent);
            for (int i = 0; i < slots.length; i++) {
                var stack = p.getEquippedStack(slots[i]);
                if (stack.isEmpty()) continue;
                int sx = x + 8 + i * 23;
                ctx.drawItem(stack, sx, y + 4);
                int percent = stack.isDamageable()
                        ? 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage() : 100;
                small(ctx, mc, percent + "%", sx, y + 24);
            }
            HudLayout.pop(ctx);
        }
        if (shown[7]) {
            HudLayout.push(ctx, 9);
            var o = mc.options;
            int x = 6, y = h / 2 + 4;
            key(ctx, mc, "L", x, y, 20, o.attackKey.isPressed());
            key(ctx, mc, "W", x + 23, y, 20, o.forwardKey.isPressed());
            key(ctx, mc, "R", x + 46, y, 20, o.useKey.isPressed());
            key(ctx, mc, "A", x, y + 19, 20, o.leftKey.isPressed());
            key(ctx, mc, "S", x + 23, y + 19, 20, o.backKey.isPressed());
            key(ctx, mc, "D", x + 46, y + 19, 20, o.rightKey.isPressed());
            key(ctx, mc, "SPACE", x, y + 38, 66, o.jumpKey.isPressed());
            HudLayout.pop(ctx);
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, String label, int x, int y, int w, boolean down) {
        int accent = ClickGui.COLORS[ClickGui.theme];
        ctx.fill(x, y, x + w, y + 16, down ? accent : 0xC0101426);
        ctx.drawBorder(x, y, w, 16, accent);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + w / 2, y + 4, 0xFFFFFFFF);
    }

    private static void small(DrawContext ctx, MinecraftClient mc, String line, int x, int y) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(0.75f, 0.75f, 1);
        ctx.drawTextWithShadow(mc.textRenderer, line, 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().pop();
    }

    private static void chips(DrawContext ctx, MinecraftClient mc, int x, int y, String... values) {
        for (String value : values) {
            int width = mc.textRenderer.getWidth(value) + 12;
            Ui.slant(ctx, x, y, width, 13, ClickGui.COLORS[ClickGui.theme]);
            ctx.drawTextWithShadow(mc.textRenderer, value, x + 7, y + 3, 0xFFFFFFFF);
            x += width + 8;
        }
    }

    private static void box(DrawContext ctx, MinecraftClient mc, String title, List<String> lines, int x, int y) {
        var text = mc.textRenderer;
        int width = 92;
        for (String line : lines) width = Math.max(width, text.getWidth(line) + 12);
        Ui.slant(ctx, x, y, width, 14, ClickGui.COLORS[ClickGui.theme]);
        ctx.drawTextWithShadow(text, title, x + width - text.getWidth(title) - 4, y + 3, 0xFFFFFFFF);
        if (lines.isEmpty()) return;
        ctx.fill(x, y + 17, x + width, y + 20 + lines.size() * 10, 0xC0101426);
        for (int i = 0; i < lines.size(); i++) ctx.drawTextWithShadow(text, lines.get(i), x + 6, y + 20 + i * 10, 0xFFFFFFFF);
    }
}
