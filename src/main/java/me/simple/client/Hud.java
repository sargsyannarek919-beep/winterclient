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
    static final String[] NAMES = {"Ватермарка", "Кейбинды", "Эффекты", "Перезарядки", "Инвентарь", "Координаты", "Броня"};
    static final boolean[] shown = {true, true, true, true, false, true, true};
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
        if (shown[0]) {
            HudLayout.push(ctx, 0);
            var entry = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            String line = "§dSP§r Simple 1.21.4 | " + mc.getCurrentFps() + " FPS | "
                    + (entry == null ? 0 : entry.getLatency()) + " MS";
            Ui.round(ctx, 4, 3, text.getWidth(line) + 12, 14, 6, 0xC0101018);
            ctx.drawTextWithShadow(text, line, 10, 6, 0xFFFFFFFF);
            HudLayout.pop(ctx);
        }
        if (shown[1]) {
            HudLayout.push(ctx, 1);
            List<String> lines = new ArrayList<>();
            Commands.binds().forEach((m, key) -> lines.add(m.title + "  [" + key.toUpperCase(java.util.Locale.ROOT) + "]"));
            box(ctx, mc, "Keybinds", lines, 4, 22);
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
            box(ctx, mc, "Effects", lines, 104, 22);
            HudLayout.pop(ctx);
        }
        if (shown[3]) {
            HudLayout.push(ctx, 3);
            float left = p.getItemCooldownManager().getCooldownProgress(new ItemStack(Items.ENDER_PEARL), 0f);
            if (left > 0) box(ctx, mc, "Cooldowns", List.of("Жемчуг " + (int) (left * 100) + "%"), w / 2 - 48, 3);
            HudLayout.pop(ctx);
        }
        if (shown[4]) {
            HudLayout.push(ctx, 4);
            int x = w - 168, y = h - 82;
            Ui.round(ctx, x - 3, y - 3, 168, 60, 6, 0x90101018);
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
            String line = String.format("XYZ %d %d %d  %.1f BPS", p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                    Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ) * 20);
            Ui.round(ctx, 4, h - 17, text.getWidth(line) + 12, 14, 6, 0xC0101018);
            ctx.drawTextWithShadow(text, line, 10, h - 14, 0xFFFFFFFF);
            HudLayout.pop(ctx);
        }
        if (shown[6]) {
            HudLayout.push(ctx, 6);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                var stack = p.getEquippedStack(slots[i]);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, w / 2 + 96 + i * 18, h - 20);
                ctx.drawStackOverlay(text, stack, w / 2 + 96 + i * 18, h - 20);
            }
            HudLayout.pop(ctx);
        }
    }

    private static void box(DrawContext ctx, MinecraftClient mc, String title, List<String> lines, int x, int y) {
        if (lines.isEmpty()) return;
        var text = mc.textRenderer;
        int width = 92;
        for (String line : lines) width = Math.max(width, text.getWidth(line) + 12);
        Ui.round(ctx, x, y, width, 16 + lines.size() * 10, 6, 0xC0101018);
        ctx.drawTextWithShadow(text, title, x + 6, y + 4, ClickGui.COLORS[ClickGui.theme]);
        for (int i = 0; i < lines.size(); i++) ctx.drawTextWithShadow(text, lines.get(i), x + 6, y + 15 + i * 10, 0xFFFFFFFF);
    }
}
