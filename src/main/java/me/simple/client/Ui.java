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

    // тёмная закруглённая панель с уголками и цветной чертой сверху
    static void slant(DrawContext ctx, int x, int y, int w, int h, int accent) {
        round(ctx, x, y, w, h, 4, 0xC8161C28);
        int light = 0xA0B8C4D8;
        for (int sx = 0; sx < 2; sx++) {
            for (int sy = 0; sy < 2; sy++) {
                int cx = sx == 0 ? x : x + w - 4, cy = sy == 0 ? y : y + h - 1;
                ctx.fill(cx, cy, cx + 4, cy + 1, light);
                int vx = sx == 0 ? x : x + w - 1, vy = sy == 0 ? y : y + h - 4;
                ctx.fill(vx, vy, vx + 1, vy + 4, light);
            }
        }
        ctx.fill(x + w / 3, y, x + w * 2 / 3, y + 1, accent);
    }

    static void panel(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }
}
