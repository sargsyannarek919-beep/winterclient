package winter;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.component.type.FireworkExplosionComponent;

/** Новогодние визуалы и рисование украшений. */
public final class NewYear {
    public static boolean garland = true, notifications = true, crosshair, fireworks, nightSky, blockOutline;
    private static final int[] BULBS = {0xFF4B4B, 0xFFD23F, 0x4BE06A, 0x4BB8FF, 0xD66BFF};
    private static final String[][] DIGITS = {
            {"111", "001", "111", "100", "111"}, {"111", "101", "101", "101", "111"},
            {"111", "001", "111", "100", "111"}, {"111", "001", "001", "001", "001"}};
    private static final List<Note> notes = new ArrayList<>();
    private static int age;

    private record Note(String text, boolean on, long start) {}

    public static void register() {
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!blockOutline || context.consumers() == null || mc.world == null) return true;
            var pos = outline.blockPos();
            var shape = outline.blockState().getOutlineShape(mc.world, pos);
            if (shape.isEmpty()) return true;
            var box = shape.getBoundingBox();
            double x = pos.getX() - outline.cameraX(), y = pos.getY() - outline.cameraY(),
                    z = pos.getZ() - outline.cameraZ();
            VertexRendering.drawBox(context.matrixStack(), context.consumers().getBuffer(RenderLayer.getLines()),
                    x + box.minX - 0.002, y + box.minY - 0.002, z + box.minZ - 0.002,
                    x + box.maxX + 0.002, y + box.maxY + 0.002, z + box.maxZ + 0.002,
                    0.45f, 0.85f, 1f, 1f);
            return false;
        });
    }

    public static void tick(MinecraftClient mc) {
        if (!fireworks || mc.world == null || mc.isPaused() || ++age % 40 != 0) return;
        int color = BULBS[(int) (Math.random() * BULBS.length)];
        var explosion = new FireworkExplosionComponent(FireworkExplosionComponent.Type.LARGE_BALL,
                IntList.of(color), IntList.of(0xFFFFFF), true, true);
        mc.world.addFireworkParticle(
                mc.player.getX() + (Math.random() - 0.5) * 30, mc.player.getY() + 12 + Math.random() * 8,
                mc.player.getZ() + (Math.random() - 0.5) * 30, 0, 0, 0, List.of(explosion));
    }

    public static void notify(String name, boolean on) {
        if (!notifications) return;
        notes.add(new Note(name + (on ? " включён" : " выключен"), on, System.currentTimeMillis()));
        if (notes.size() > 4) notes.remove(0);
    }

    public static void renderHud(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (garland) drawGarland(ctx, 160, w - 110);
        if (crosshair && mc.currentScreen == null && mc.options.getPerspective().isFirstPerson()) {
            drawSnowflake(ctx, w / 2, h / 2);
        }
        long now = System.currentTimeMillis();
        notes.removeIf(n -> now - n.start() > 2000);
        int y = 22;
        for (Note n : notes) {
            long t = now - n.start();
            // выезжает сверху и уезжает обратно
            float shown = Math.max(0, Math.min(1, Math.min(t, 2000 - t) / 200f));
            int width = mc.textRenderer.getWidth(n.text()) + 16;
            int x = (w - width) / 2, top = y - (int) ((1 - shown) * 12);
            ctx.fill(x, top, x + width, top + 14, 0xD0102840);
            ctx.fill(x, top, x + 3, top + 14, n.on() ? 0xFF4BE06A : 0xFFFF4B4B);
            ctx.drawTextWithShadow(mc.textRenderer, n.text(), x + 9, top + 3, 0xFFFFFFFF);
            y += 17;
        }
    }

    /** Название клиента и ник с переливающимся цветом. */
    public static void watermark(DrawContext ctx, MinecraftClient mc, int x, int y) {
        String text = "◈ MetaClient1.1.1-0 | " + mc.getSession().getUsername();
        double time = System.currentTimeMillis() / 250.0;
        for (int i = 0; i < text.length(); i++) {
            String c = String.valueOf(text.charAt(i));
            int k = (int) (127 + 127 * Math.sin(time - i * 0.4));
            ctx.drawTextWithShadow(mc.textRenderer, c, x, y,
                    0xFF000000 | (90 + k * 165 / 254) << 16 | (200 + k * 55 / 254) << 8 | 0xFF);
            x += mc.textRenderer.getWidth(c);
        }
    }

    public static void drawGarland(DrawContext ctx, int width) {
        drawGarland(ctx, 0, width);
    }

    private static void drawGarland(DrawContext ctx, int from, int width) {
        long step = System.currentTimeMillis() / 400;
        for (int x = from; x < width; x += 4) {
            ctx.fill(x, wire(x), x + 4, wire(x) + 1, 0xFF1F4D33);
        }
        for (int x = from + 8, i = 0; x < width; x += 18, i++) {
            boolean lit = (i + step) % 3 != 0;
            int color = (lit ? 0xFF000000 : 0x60000000) | BULBS[i % BULBS.length];
            int y = wire(x) + 1;
            ctx.fill(x, y, x + 2, y + 1, 0xFF8A8A8A);
            ctx.fill(x - 1, y + 1, x + 3, y + 5, color);
        }
    }

    private static int wire(int x) {
        return (int) (Math.abs(Math.sin(x * Math.PI / 90)) * 5);
    }

    private static void drawSnowflake(DrawContext ctx, int x, int y) {
        int color = 0xFFBFE9FF;
        ctx.fill(x, y - 8, x + 1, y - 5, color);
        ctx.fill(x, y + 6, x + 1, y + 9, color);
        ctx.fill(x - 8, y, x - 5, y + 1, color);
        ctx.fill(x + 6, y, x + 9, y + 1, color);
        for (int d = 4; d <= 5; d++) {
            ctx.fill(x - d, y - d, x - d + 1, y - d + 1, color);
            ctx.fill(x + d, y - d, x + d + 1, y - d + 1, color);
            ctx.fill(x - d, y + d, x - d + 1, y + d + 1, color);
            ctx.fill(x + d, y + d, x + d + 1, y + d + 1, color);
        }
    }

    public static void drawSnow(DrawContext ctx, int width, int height) {
        double t = System.currentTimeMillis() % 1_000_000L / 1000.0;
        for (int i = 0; i < 80; i++) {
            int x = (int) ((i * 97 + Math.sin(t + i) * 6 + width) % Math.max(1, width));
            int y = (int) ((i * 53 + t * (14 + i % 5 * 6)) % Math.max(1, height));
            ctx.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, 0xDDFFFFFF);
        }
    }

    /** Новогодняя ёлка с игрушками и звездой. */
    public static void drawTree(DrawContext ctx, int x, int bottom, int size) {
        int top = bottom - size;
        for (int i = 0; i < size - 8; i++) {
            int tier = size / 4;
            int half = 2 + (i % tier) / 2 + i / 3;
            ctx.fill(x - half, top + i, x + half, top + i + 1, i % tier == 0 ? 0xFFEAF6FF : 0xFF14663C);
        }
        ctx.fill(x - 3, bottom - 8, x + 4, bottom, 0xFF5A3418);
        long step = System.currentTimeMillis() / 500;
        for (int k = 0; k < 14; k++) {
            int i = 8 + k * (size - 20) / 14;
            int half = i / 3 + 1;
            int bx = x + (k * 37 % (half * 2 + 1)) - half;
            ctx.fill(bx, top + i, bx + 3, top + i + 3, 0xFF000000 | BULBS[(int) ((k + step) % BULBS.length)]);
        }
        ctx.fill(x - 1, top - 6, x + 2, top + 3, 0xFFFFD23F);
        ctx.fill(x - 4, top - 3, x + 5, top, 0xFFFFD23F);
    }

    /** Украшения поверх загрузочного экрана. Шрифт ещё не загружен, поэтому только прямоугольники. */
    public static void drawSplash(DrawContext ctx) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        drawSnow(ctx, w, h);
        drawGarland(ctx, w);
        drawTree(ctx, w / 10, h - 6, h / 3);
        drawTree(ctx, w - w / 10, h - 6, h / 3);
        int px = Math.max(2, h / 60);
        int x = w / 2 - 15 * px / 2, y = h * 2 / 3 - px * 2;
        for (int d = 0; d < DIGITS.length; d++) {
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 3; col++) {
                    if (DIGITS[d][row].charAt(col) != '1') continue;
                    int cx = x + (d * 4 + col) * px, cy = y + row * px;
                    ctx.fill(cx, cy, cx + px, cy + px, 0xFFFFE08A);
                }
            }
        }
    }
}
