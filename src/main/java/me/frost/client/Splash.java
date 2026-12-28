package me.frost.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

/** Чёрно-белый экран загрузки. Буквы рисуются квадратами: шрифт при запуске ещё не загружен. */
public final class Splash {
    private static final String[] F = {"11111", "10000", "10000", "11110", "10000", "10000", "10000"};
    private static final String[] R = {"11110", "10001", "10001", "11110", "10100", "10010", "10001"};
    private static final String[] O = {"01110", "10001", "10001", "10001", "10001", "10001", "01110"};
    private static final String[] S = {"01111", "10000", "10000", "01110", "00001", "00001", "11110"};
    private static final String[] C = {"01111", "10000", "10000", "10000", "10000", "10000", "01111"};
    private static final String[] L = {"10000", "10000", "10000", "10000", "10000", "10000", "11111"};
    private static final String[] I = {"11111", "00100", "00100", "00100", "00100", "00100", "11111"};
    private static final String[] E = {"11111", "10000", "10000", "11110", "10000", "10000", "11111"};
    private static final String[] N = {"10001", "11001", "11001", "10101", "10011", "10011", "10001"};
    private static final String[] T = {"11111", "00100", "00100", "00100", "00100", "00100", "00100"};

    public static void draw(DrawContext ctx, float progress, long completeTime) {
        float since = completeTime < 0 ? 0 : (Util.getMeasuringTimeMs() - completeTime) / 1000f;
        int alpha = (int) (MathHelper.clamp(2 - since, 0, 1) * 255);
        if (alpha <= 0) return;
        int width = ctx.getScaledWindowWidth(), height = ctx.getScaledWindowHeight();
        int white = alpha << 24 | 0xFFFFFF;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, 0, 200);
        ctx.fill(0, 0, width, height, alpha << 24);

        int big = Math.max(3, height / 45);
        word(ctx, new String[][] {F, R, O, S, T}, width / 2, height / 2 - big * 7, big, white);
        int small = Math.max(1, big / 4);
        word(ctx, new String[][] {C, L, I, E, N, T}, width / 2, height / 2 + big * 2, small, white);

        int half = Math.min(100, width / 4), y = height / 2 + big * 2 + small * 7 + 16;
        ctx.fill(width / 2 - half, y, width / 2 + half, y + 2, alpha << 24 | 0x333333);
        ctx.fill(width / 2 - half, y, width / 2 - half + (int) (2 * half * MathHelper.clamp(progress, 0, 1)), y + 2, white);
        ctx.getMatrices().pop();
    }

    // слово по центру; каждая буква 5x7 с промежутком в 2 клетки
    private static void word(DrawContext ctx, String[][] letters, int centerX, int y, int size, int color) {
        int x = centerX - (letters.length * 7 - 2) * size / 2;
        for (String[] letter : letters) {
            for (int row = 0; row < letter.length; row++) {
                for (int col = 0; col < 5; col++) {
                    if (letter[row].charAt(col) != '1') continue;
                    ctx.fill(x + col * size, y + row * size, x + (col + 1) * size, y + (row + 1) * size, color);
                }
            }
            x += 7 * size;
        }
    }
}
