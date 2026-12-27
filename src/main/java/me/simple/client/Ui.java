package me.simple.client;

import net.minecraft.client.gui.DrawContext;

final class Ui {
    // закруглённый прямоугольник; строки не перекрываются, поэтому годится и для прозрачности
    static void round(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
    }

    // скошенная панель с цветными уголками
    static void slant(DrawContext ctx, int x, int y, int w, int h, int accent) {
        for (int i = 0; i < h; i++) {
            int shift = (h - 1 - i) / 4;
            int line = i == 0 || i == h - 1 ? accent : 0xD0101426;
            ctx.fill(x + shift, y + i, x + shift + w, y + i + 1, line);
            ctx.fill(x + shift, y + i, x + shift + 1, y + i + 1, accent);
            ctx.fill(x + shift + w - 1, y + i, x + shift + w, y + i + 1, accent);
        }
        int right = x + w + h / 4;
        ctx.fill(x - 3, y + h, x + 6, y + h + 2, accent);
        ctx.fill(x - 3, y + h - 6, x - 1, y + h, accent);
        ctx.fill(right - 6, y - 3, right + 3, y - 1, accent);
        ctx.fill(right + 1, y - 1, right + 3, y + 6, accent);
    }

    static void panel(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }
}
