package me.simple.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "Misc", "Cosmetic"};
    private static final String[] ICONS = {"⚔", "✈", "☀", "☻", "✎", "♥"};
    private static final int ROW = 14, GAP = 8, COL = 108;
    private static final int PANEL_W = COL * 6 + GAP * 5;
    // фиолетовый, белый, синий, красный, зелёный, розовый, оранжевый
    static final int[] COLORS = {0xFF5B4A8F, 0xFFEDEDED, 0xFF2F6FD0, 0xFFC0394B, 0xFF2E9E62, 0xFFD0569A, 0xFFD9822B};
    static int theme = 1;
    private String search = "";
    private static final java.util.Set<Module> open = java.util.EnumSet.noneOf(Module.class);
    private final int[] scroll = new int[CATEGORIES.length];
    private double pressX, pressY, dragged;
    private int pressButton;

    public ClickGui() { super(Text.literal("ClickGUI")); }

    // высота панелей по самой длинной категории
    private int panelHeight() {
        int longest = 0;
        for (String category : CATEGORIES) {
            int count = 0;
            for (Module m : Module.values()) {
                if (m.category.equals(category)) count++;
            }
            longest = Math.max(longest, count);
        }
        return 24 + longest * ROW + 16;
    }

    // всё меню уменьшается, если не помещается на маленьком экране
    private float scale() {
        return Math.min(1f, Math.min((width - 8f) / PANEL_W, (height - 8f) / (panelHeight() + 48)));
    }

    private int viewWidth() { return (int) (width / scale()); }
    private int viewHeight() { return (int) (height / scale()); }
    private int left(int c) { return (viewWidth() - PANEL_W) / 2 + c * (COL + GAP); }
    private int top() { return Math.max(4, (viewHeight() - panelHeight() - 48) / 2); }
    private int swatchX(int i) { return viewWidth() / 2 - (COLORS.length * 18 - 4) / 2 + i * 18; }
    private int swatchY() { return top() + panelHeight() + 32; }

    private static boolean hasSettings(Module m) {
        return m == Module.KILL_AURA || m.options().length > 0;
    }

    private boolean shown(Module m, String category) {
        return m.category.equals(category)
                && m.title.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    /** Элемент колонки; y отсчитывается от начала списка. */
    private record Item(int x, int y, int w, int h, String text, boolean on, Module module, Runnable action) {}

    private int viewport() { return panelHeight() - 24 - 16; }

    private final class Column {
        final java.util.List<Item> items = new java.util.ArrayList<>();
        final int x;
        int y, chipX;

        Column(int x) { this.x = x; }

        void endChips() {
            if (chipX > 0) y += 13;
            chipX = 0;
        }

        void label(String text) {
            endChips();
            items.add(new Item(x + 8, y, COL - 16, 11, text, false, null, null));
            y += 11;
        }

        void chip(String text, boolean on, Runnable change) {
            int w = Math.min(COL - 14, textRenderer.getWidth(text) + 6);
            if (chipX + w > COL - 14) endChips();
            items.add(new Item(x + 7 + chipX, y, w, 12, text, on, null, () -> {
                change.run();
                Commands.saveSettings();
            }));
            chipX += w + 2;
        }

        void choice(String title, String[] names, int selected, java.util.function.IntConsumer change) {
            label(title);
            for (int i = 0; i < names.length; i++) {
                int value = i;
                chip(names[i], i == selected, () -> change.accept(value));
            }
        }
    }

    private java.util.List<Item> layout(int c) {
        Column col = new Column(left(c));
        for (Module m : Module.values()) {
            if (!shown(m, CATEGORIES[c])) continue;
            col.items.add(new Item(col.x + 4, col.y, COL - 8, ROW - 1, m.title, m.enabled, m, null));
            col.y += ROW;
            if (!open.contains(m)) continue;
            if (m == Module.KILL_AURA) {
                aura(col);
            } else {
                col.choice("Режим", m.options(), m.option, i -> m.option = i);
            }
            col.endChips();
            col.y += 3;
        }
        return col.items;
    }

    private void aura(Column col) {
        boolean[] targets = {Aura.players, Aura.mobs, Aura.animals, Aura.villagers, Aura.invisible, Aura.naked};
        int count = 0;
        for (boolean target : targets) {
            if (target) count++;
        }
        col.label("Кого атаковать " + count + "/6");
        col.chip("Игроков", Aura.players, () -> Aura.players = !Aura.players);
        col.chip("Мобов", Aura.mobs, () -> Aura.mobs = !Aura.mobs);
        col.chip("Животных", Aura.animals, () -> Aura.animals = !Aura.animals);
        col.chip("Жителей", Aura.villagers, () -> Aura.villagers = !Aura.villagers);
        col.chip("Невидимых", Aura.invisible, () -> Aura.invisible = !Aura.invisible);
        col.chip("Голых", Aura.naked, () -> Aura.naked = !Aura.naked);
        col.choice("Приоритет по", Aura.PRIORITIES, Aura.priority, i -> Aura.priority = i);
        col.label("Наведение");
        col.chip("Без поворота", !Aura.aim, () -> Aura.aim = false);
        col.chip("Поворот", Aura.aim, () -> Aura.aim = true);
        col.choice("Отображение цели", Aura.MARKS, Aura.mark, i -> Aura.mark = i);
        col.choice("Криты", Aura.CRITS, Aura.crits, i -> Aura.crits = i);
        col.label("Сброс спринта");
        col.chip("Да", Aura.sprintReset, () -> Aura.sprintReset = true);
        col.chip("Нет", !Aura.sprintReset, () -> Aura.sprintReset = false);
        col.label("Ударов в секунду");
        for (int i = 0; i < Aura.SPEEDS.length; i++) {
            int value = i;
            col.chip(i == 0 ? "Кулдаун" : String.valueOf(Aura.SPEEDS[i]), Aura.speed == i, () -> Aura.speed = value);
        }
        col.label("Дистанция");
        for (int i = 0; i < Aura.RANGES.length; i++) {
            int value = i;
            col.chip(String.valueOf(Aura.RANGES[i]), Aura.range == i, () -> Aura.range = value);
        }
        col.label("Не бить если");
        col.chip("Открыт сундук", Aura.noContainer, () -> Aura.noContainer = !Aura.noContainer);
        col.chip("Ешь", Aura.noFood, () -> Aura.noFood = !Aura.noFood);
        col.choice("Профиль", Aura.PROFILES, Aura.profile, Aura::select);
    }

    private int maxScroll(java.util.List<Item> items) {
        int bottom = 0;
        for (Item item : items) bottom = Math.max(bottom, item.y + item.h);
        return Math.max(0, bottom - viewport());
    }

    private int columnAt(double mx) {
        for (int c = 0; c < CATEGORIES.length; c++) {
            if (mx >= left(c) && mx < left(c) + COL) return c;
        }
        return -1;
    }

    private void scrollBy(int c, int amount) {
        scroll[c] = Math.max(0, Math.min(maxScroll(layout(c)), scroll[c] + amount));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        applyBlur();
        ctx.fill(0, 0, width, height, 0x20000000);
        ctx.getMatrices().push();
        ctx.getMatrices().scale(scale(), scale(), 1);
        int y = top(), h = panelHeight(), middle = viewWidth() / 2;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c);
            Ui.round(ctx, x, y, COL, h, 9, 0x70384668);
            ctx.drawTextWithShadow(textRenderer, CATEGORIES[c], x + 8, y + 8, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, ICONS[c], x + COL - 16, y + 8, 0xFFFFFFFF);
            ctx.fill(x + 8, y + 20, x + COL - 8, y + 21, 0x30FFFFFF);
            var items = layout(c);
            int max = maxScroll(items);
            scroll[c] = Math.min(scroll[c], max);
            for (Item item : items) {
                int iy = y + 24 + item.y - scroll[c];
                // элементы, не помещающиеся целиком, не рисуются
                if (item.y < scroll[c] || item.y - scroll[c] + item.h > viewport()) continue;
                boolean dark = item.on && theme == 1;
                int textColor = dark ? 0xFF000000 : 0xFFFFFFFF;
                if (item.module != null) {
                    Ui.round(ctx, item.x, iy, item.w, item.h, 5,
                            item.on ? COLORS[theme] & 0x00FFFFFF | 0x90000000 : 0x30101828);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(item.text, item.w - 18),
                            item.x + 4, iy + 3, textColor, !dark);
                    if (hasSettings(item.module)) {
                        ctx.drawText(textRenderer, "...", item.x + item.w - 10, iy + 1,
                                dark ? 0xFF404040 : 0x90FFFFFF, false);
                    }
                } else if (item.action != null) {
                    Ui.round(ctx, item.x, iy, item.w, item.h, 4,
                            item.on ? COLORS[theme] & 0x00FFFFFF | 0xB0000000 : 0x50101828);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(item.text, item.w - 4),
                            item.x + 3, iy + 2, item.on ? textColor : 0xFFB8C0D0, false);
                } else {
                    ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(item.text, item.w),
                            item.x, iy + 1, 0xFFE8ECF4);
                }
            }
            if (max > 0) {
                ctx.drawCenteredTextWithShadow(textRenderer, "▲", x + COL / 4, y + h - 12,
                        scroll[c] > 0 ? 0xFFFFFFFF : 0x60FFFFFF);
                ctx.drawCenteredTextWithShadow(textRenderer, "▼", x + COL * 3 / 4, y + h - 12,
                        scroll[c] < max ? 0xFFFFFFFF : 0x60FFFFFF);
            }
        }
        Ui.round(ctx, middle - 70, y + h + 8, 140, 18, 7, 0xD0202028);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Поиск по модулям" : search + "_",
                middle - 62, y + h + 13, search.isEmpty() ? 0xFFB0B0BC : 0xFFFFFFFF);
        // крестик рядом с поиском: в углу его закрывают кнопки лаунчера
        Ui.panel(ctx, middle + 76, y + h + 8, 18, 18, 0xF0C0394B);
        ctx.drawCenteredTextWithShadow(textRenderer, "X", middle + 85, y + h + 13, 0xFFFFFFFF);
        for (int i = 0; i < COLORS.length; i++) {
            int x = swatchX(i), sy = swatchY();
            if (i == theme) Ui.panel(ctx, x - 2, sy - 2, 18, 18, 0xFFFFFFFF);
            Ui.panel(ctx, x, sy, 14, 14, i == theme ? COLORS[i] : COLORS[i] & 0xDDFFFFFF);
            if (i == theme && theme == 1) ctx.fill(x + 5, sy + 5, x + 9, sy + 9, 0xFF000000);
        }
        ctx.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double screenX, double screenY, int button) {
        double mx = screenX / scale(), my = screenY / scale();
        dragged = 100;
        int middle = viewWidth() / 2, searchY = top() + panelHeight() + 8;
        // крестик: на телефоне клавиши Esc может не быть
        if (mx >= middle + 76 && mx < middle + 94 && my >= searchY && my < searchY + 18) {
            close();
            return true;
        }
        for (int i = 0; i < COLORS.length; i++) {
            if (mx >= swatchX(i) && mx < swatchX(i) + 14 && my >= swatchY() && my < swatchY() + 14) {
                theme = i;
                Commands.saveColor();
                return true;
            }
        }
        // нажатие по панели срабатывает при отпускании, чтобы список можно было тянуть пальцем
        pressX = mx;
        pressY = my;
        pressButton = button;
        dragged = 0;
        return true;
    }

    @Override
    public boolean mouseDragged(double screenX, double screenY, int button, double dx, double dy) {
        int c = columnAt(pressX);
        dragged += Math.abs(dy / scale());
        if (c < 0 || dragged < 5) return true;
        scrollBy(c, (int) Math.round(-dy / scale()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double screenX, double screenY, double horizontal, double vertical) {
        int c = columnAt(screenX / scale());
        if (c >= 0) scrollBy(c, (int) Math.round(-vertical * ROW * 2));
        return true;
    }

    @Override
    public boolean mouseReleased(double screenX, double screenY, int button) {
        int c = columnAt(pressX);
        boolean tap = dragged < 5 && button == pressButton;
        dragged = 100;
        if (!tap || c < 0) return true;
        int listTop = top() + 24;
        if (pressY >= top() + panelHeight() - 16 && pressY < top() + panelHeight()) {
            scrollBy(c, pressX < left(c) + COL / 2 ? -ROW * 4 : ROW * 4);
            return true;
        }
        for (Item item : layout(c)) {
            int shownY = item.y - scroll[c];
            if (shownY < 0 || shownY + item.h > viewport()) continue;
            if (pressX < item.x || pressX >= item.x + item.w) continue;
            if (pressY < listTop + shownY || pressY >= listTop + shownY + item.h) continue;
            if (item.module != null) {
                // «...» или правый клик раскрывают настройки
                if (hasSettings(item.module) && (button == 1 || pressX >= item.x + item.w - 18)) {
                    if (!open.remove(item.module)) open.add(item.module);
                } else {
                    SimpleClient.toggle(item.module);
                }
            } else if (item.action != null) {
                item.action.run();
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (search.length() < 20) search += chr;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean shouldPause() { return false; }
}
