package me.simple.client;

import net.minecraft.client.gui.DrawContext;

/** Положение элементов HUD: сдвиг относительно обычного места. */
final class HudLayout {
    static final String[] NAMES = {"Ватермарка", "Кейбинды", "Эффекты", "Перезарядки", "Инвентарь", "Координаты",
            "Броня", "Список", "Target HUD"};
    static final int[][] offsets = new int[NAMES.length][2];

    // x, y, ширина, высота
    static int[] rect(int i, int w, int h) {
        int[] r = switch (i) {
            case 0 -> new int[] {4, 3, 150, 14};
            case 1 -> new int[] {4, 22, 92, 26};
            case 2 -> new int[] {104, 22, 92, 26};
            case 3 -> new int[] {w / 2 - 48, 3, 92, 26};
            case 4 -> new int[] {w - 171, h - 85, 168, 60};
            case 5 -> new int[] {4, h - 17, 130, 14};
            case 6 -> new int[] {w / 2 + 96, h - 20, 72, 16};
            case 7 -> new int[] {w - 84, 30, 80, 60};
            default -> new int[] {w / 2 + 14, h / 2 + 14, 140, 44};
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
