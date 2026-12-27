package me.simple.client;

import net.minecraft.client.gui.DrawContext;

/** Положение элементов HUD: сдвиг относительно обычного места. */
final class HudLayout {
    static final String[] NAMES = {"Ватермарка", "Кейбинды", "Эффекты", "Перезарядки", "Инвентарь", "Координаты",
            "Броня", "Список", "Target HUD", "Клавиши"};
    static final int[][] offsets = new int[NAMES.length][2];

    // x, y, ширина, высота
    static int[] rect(int i, int w, int h) {
        int[] r = switch (i) {
            case 0 -> new int[] {w / 2 - 110, 4, 220, 27};
            case 1 -> new int[] {6, 42, 96, 26};
            case 2 -> new int[] {112, 42, 96, 26};
            case 3 -> new int[] {w / 2 - 48, 36, 96, 26};
            case 4 -> new int[] {w - 184, h - 104, 178, 70};
            case 5 -> new int[] {6, h - 17, 150, 14};
            case 6 -> new int[] {w / 2 + 100, h - 38, 108, 34};
            case 7 -> new int[] {w - 84, 30, 80, 60};
            case 9 -> new int[] {6, h / 2 + 4, 66, 54};
            default -> new int[] {w / 2 + 14, h / 2 + 14, 150, 44};
        };
        r[0] += offsets[i][0];
        r[1] += offsets[i][1];
        return r;
    }

    static void push(DrawContext ctx, int i) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(offsets[i][0], offsets[i][1], 0);
    }

    static void pop(DrawContext ctx) {
        ctx.getMatrices().pop();
    }

    static String encode() {
        StringBuilder s = new StringBuilder();
        for (int[] offset : offsets) s.append(offset[0]).append(':').append(offset[1]).append(';');
        return s.toString();
    }

    static void decode(String text) {
        String[] parts = text.split(";");
        for (int i = 0; i < offsets.length; i++) {
            offsets[i][0] = offsets[i][1] = 0;
            if (i >= parts.length) continue;
            String[] p = parts[i].split(":");
            try {
                offsets[i][0] = Integer.parseInt(p[0]);
                offsets[i][1] = Integer.parseInt(p[1]);
            } catch (RuntimeException e) {
                // остаётся обычное место
            }
        }
    }
}
