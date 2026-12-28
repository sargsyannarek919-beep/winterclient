package winter;

import net.minecraft.client.gui.DrawContext;

/** Экран запуска. Шрифт ещё не загружен, поэтому буквы собраны из квадратов. */
public final class Splash {
    private static final String TEXT = "METACLIENT1.1.1-0";

    private static String[] glyph(char c) {
        return switch (c) {
            case 'M' -> new String[] {"10001", "11011", "10101", "10001", "10001"};
            case 'R' -> new String[] {"11110", "10001", "11110", "10100", "10010"};
            case 'E' -> new String[] {"11111", "10000", "11110", "10000", "11111"};
            case 'T' -> new String[] {"11111", "00100", "00100", "00100", "00100"};
            case 'A' -> new String[] {"01110", "10001", "11111", "10001", "10001"};
            case 'C' -> new String[] {"01111", "10000", "10000", "10000", "01111"};
            case 'L' -> new String[] {"10000", "10000", "10000", "10000", "11111"};
            case 'I' -> new String[] {"11111", "00100", "00100", "00100", "11111"};
            case 'N' -> new String[] {"10001", "11001", "10101", "10011", "10001"};
            case '1' -> new String[] {"00100", "01100", "00100", "00100", "01110"};
            case '0' -> new String[] {"01110", "10001", "10001", "10001", "01110"};
            case '.' -> new String[] {"00000", "00000", "00000", "00000", "00100"};
            case '-' -> new String[] {"00000", "00000", "01110", "00000", "00000"};
            default -> null; // пробел
        };
    }

    public static void draw(DrawContext ctx) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        long ms = System.currentTimeMillis();
        int accent = ClickGui.accent() & 0xFFFFFF;
        ctx.fillGradient(0, 0, w, h, 0xFF1A0C15, 0xFF3A1B2F);

        int px = Math.max(1, (w - 20) / (TEXT.length() * 6));
        px = Math.min(px, 5);
        int start = (w - (TEXT.length() * 6 - 1) * px) / 2, y = h / 2 - 3 * px;
        for (int i = 0; i < TEXT.length(); i++) {
            String[] g = glyph(TEXT.charAt(i));
            if (g == null) continue;
            int dy = (int) (Math.sin(ms / 220.0 - i * 0.5) * px);
            // бегущий блик по буквам
            int color = 0xFF000000 | ((ms / 90 % (TEXT.length() + 6)) == i ? 0xFFFFFF : accent);
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 5; col++) {
                    if (g[row].charAt(col) != '1') continue;
                    int x = start + (i * 6 + col) * px, cy = y + dy + row * px;
                    ctx.fill(x + px / 2 + 1, cy + px / 2 + 1, x + px + px / 2 + 1, cy + px + px / 2 + 1, 0x80000000);
                    ctx.fill(x, cy, x + px, cy + px, color);
                }
            }
        }
        // полоса загрузки: бегущий отрезок
        int bw = Math.min(160, w / 2), bx = (w - bw) / 2, by = y + 9 * px;
        ctx.fill(bx, by, bx + bw, by + 2, 0x40FFFFFF);
        int pos = (int) (ms / 6 % (bw + 40)) - 40;
        ctx.fill(bx + Math.max(0, pos), by, bx + Math.min(bw, pos + 40), by + 2, 0xFF000000 | accent);
    }
}
