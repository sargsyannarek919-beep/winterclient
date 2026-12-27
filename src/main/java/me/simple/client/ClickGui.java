package me.simple.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Visuals", "Player", "Misc"};
    private static final String[] ICONS = {"⚔", "✈", "☀", "☻", "✎"};
    private static final int ROW = 17, GAP = 6, COL = 112;
    private static final int PANEL_W = COL * 5 + GAP * 4;
    // фиолетовый, белый, синий, красный, зелёный, розовый, оранжевый
    static final int[] COLORS = {0xFF5B4A8F, 0xFFEDEDED, 0xFF2F6FD0, 0xFFC0394B, 0xFF2E9E62, 0xFFD0569A, 0xFFD9822B,
            0xFFB5A8F0};
    static final int CUSTOM = 7;
    private java.util.function.DoubleConsumer sliding;
    private int slideX, slideW;
    static int theme = 1;
    private String search = "";
    private static final java.util.Set<Module> open = java.util.EnumSet.noneOf(Module.class);
    private final int[] scroll = new int[CATEGORIES.length];
    private double pressX, pressY, dragged;
    private int pressButton;

    public ClickGui() { super(Text.literal("ClickGUI")); }

    private int panelHeight() {
        return 24 + 10 * ROW + 16;
    }

    // всё меню уменьшается, если не помещается на маленьком экране
    private float scale() {
        return Math.min(1f, Math.min((width - 8f) / PANEL_W, (height - 8f) / (panelHeight() + 70)));
    }

    private int viewWidth() { return (int) (width / scale()); }
    private int viewHeight() { return (int) (height / scale()); }
    private int left(int c) { return (viewWidth() - PANEL_W) / 2 + c * (COL + GAP); }
    private int top() { return Math.max(24, (viewHeight() - panelHeight() - 48) / 2); }
    private int swatchX(int i) { return viewWidth() / 2 - (COLORS.length * 18 - 4) / 2 + i * 18; }
    private int swatchY() { return top() + panelHeight() + 32; }

    private static boolean hasSettings(Module m) {
        return m == Module.KILL_AURA || m == Module.AUTO_TOTEM || m == Module.INTERFACE || m == Module.SWING || m.options().length > 0;
    }

    private boolean shown(Module m, String category) {
        return m.category.equals(category)
                && m.title.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    /** Элемент колонки; y отсчитывается от начала списка. */
    private record Item(int x, int y, int w, int h, String text, boolean on, Module module, Runnable action,
            java.util.function.DoubleConsumer slide, float value) {
        Item(int x, int y, int w, int h, String text, boolean on, Module module, Runnable action) {
            this(x, y, w, h, text, on, module, action, null, 0);
        }
    }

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

        void slider(String title, float value, java.util.function.DoubleConsumer change) {
            label(title);
            items.add(new Item(x + 8, y, COL - 16, 9, "", false, null, null, change, value));
            y += 11;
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
            } else if (m == Module.AUTO_TOTEM) {
                totemSettings(col);
            } else if (m == Module.SWING) {
                swingSettings(col);
            } else if (m == Module.INTERFACE) {
                interfaceSettings(col);
            } else {
                col.choice("Режим", m.options(), m.option, i -> m.option = i);
                if (m == Module.AMBIENCE) {
                    col.slider("Тонировка", Hud.tint, v -> Hud.tint = (float) v);
                    col.slider("Виньетка", Hud.vignette, v -> Hud.vignette = (float) v);
                }
            }
            col.endChips();
            col.y += 3;
        }
        return col.items;
    }

    private void totemSettings(Column col) {
        col.label("Срабатывать на");
        col.chip("Всегда", Totem.always, () -> Totem.always = !Totem.always);
        col.chip("Кристалл", Totem.crystal, () -> Totem.crystal = !Totem.crystal);
        col.chip("Обсидиан", Totem.obsidian, () -> Totem.obsidian = !Totem.obsidian);
        col.chip("Якорь", Totem.anchor, () -> Totem.anchor = !Totem.anchor);
        col.chip("Динамит", Totem.tnt, () -> Totem.tnt = !Totem.tnt);
        col.chip("Падение", Totem.fall, () -> Totem.fall = !Totem.fall);
        col.endChips();
        col.slider("Здоровье " + Totem.health, (Totem.health - 1) / 19f,
                v -> Totem.health = 1 + (int) Math.round(v * 19));
        col.slider("Радиус " + Totem.radius, (Totem.radius - 3) / 9f,
                v -> Totem.radius = 3 + (int) Math.round(v * 9));
        col.chip("Не менять шар", Totem.keepHead, () -> Totem.keepHead = !Totem.keepHead);
        col.chip("Счётчик тотемов", Totem.counter, () -> Totem.counter = !Totem.counter);
    }

    private void swingSettings(Column col) {
        col.label("Мод");
        for (int i = 0; i < 7; i++) {
            int value = i;
            col.chip(String.valueOf(i + 1), Swing.mode == i, () -> Swing.mode = value);
        }
        col.slider("Сила", Swing.strength, v -> Swing.strength = (float) v);
        col.slider("Скорость", Swing.speed, v -> Swing.speed = (float) v);
        col.slider("Размер", Swing.size, v -> Swing.size = (float) v);
        col.chip("Только с аурой", Swing.onlyAura, () -> Swing.onlyAura = !Swing.onlyAura);
        col.chip("Левая рука", Swing.leftHand, () -> Swing.leftHand = !Swing.leftHand);
    }

    private void interfaceSettings(Column col) {
        col.label("Элементы");
        for (int i = 0; i < Hud.NAMES.length; i++) {
            int index = i;
            col.chip(Hud.NAMES[i], Hud.shown[i], () -> Hud.shown[index] = !Hud.shown[index]);
        }
        col.chip("» Двигать HUD «", false, () -> client.setScreen(new HudEditor()));
        col.endChips();
        String[] titles = {"Оттенок", "Насыщенность", "Яркость"};
        for (int i = 0; i < 3; i++) {
            int index = i;
            col.slider(titles[i], Hud.hsv[i], v -> {
                Hud.hsv[index] = (float) v;
                Hud.applyColor();
                theme = CUSTOM;
            });
        }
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
        col.chip("Друзей", Aura.friends, () -> Aura.friends = !Aura.friends);
        col.choice("Приоритет по", Aura.PRIORITIES, Aura.priority, i -> Aura.priority = i);
        col.choice("Держать цель", Aura.FOCUS, Aura.focus, i -> Aura.focus = i);
        col.choice("Отображение цели", Aura.MARKS, Aura.mark, i -> Aura.mark = i);
        col.label("Кружить вокруг цели");
        col.chip("Да", Aura.pull, () -> Aura.pull = true);
        col.chip("Нет", !Aura.pull, () -> Aura.pull = false);
        col.label("Стены и щит");
        col.chip("Бить через стены", Aura.walls, () -> Aura.walls = !Aura.walls);
        col.chip("Бить через щит", Aura.hitShield, () -> Aura.hitShield = !Aura.hitShield);
        col.chip("Ломать щит", Module.SHIELD_BREAKER.enabled, () -> SimpleClient.toggle(Module.SHIELD_BREAKER));
        col.label("Только в прыжке");
        col.chip("Да", Aura.onlyJump, () -> Aura.onlyJump = true);
        col.chip("Нет", !Aura.onlyJump, () -> Aura.onlyJump = false);
        col.label("Криты");
        for (int i = 0; i < Aura.CRITS.length; i++) {
            int value = i;
            col.chip(Aura.CRITS[i], Aura.crits == i, () -> Aura.crits = value);
        }
        col.slider(String.format("Дистанция атаки %.1f", Aura.reach), Aura.reach - 2,
                v -> Aura.reach = 2 + Math.round(v * 10) / 10f);
        col.slider(String.format("Доп. поиск цели %.1f", Aura.extra), Aura.extra / 2,
                v -> Aura.extra = Math.round(v * 20) / 10f);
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

    private static boolean light(int color) {
        return ((color >> 16 & 255) * 3 + (color >> 8 & 255) * 6 + (color & 255)) / 10 > 180;
    }

    private void slider(DrawContext ctx, Item item, int y) {
        int accent = COLORS[theme];
        Ui.round(ctx, item.x, y + 3, item.w, 4, 2, 0xFF2A2A34);
        ctx.fill(item.x, y + 3, item.x + (int) (item.w * item.value), y + 7, accent);
        Ui.round(ctx, item.x + (int) ((item.w - 6) * item.value), y + 2, 6, 6, 3, 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        applyBlur();
        ctx.fill(0, 0, width, height, 0x70000000);
        ctx.getMatrices().push();
        ctx.getMatrices().scale(scale(), scale(), 1);
        int y = top(), h = panelHeight(), middle = viewWidth() / 2, accent = COLORS[theme];
        // снег на фоне
        long now = System.currentTimeMillis();
        for (int i = 0; i < 70; i++) {
            int fx = Math.floorMod(i * 97 + (int) (Math.sin(now / 900.0 + i) * 8), viewWidth());
            int fy = (int) Math.floorMod(i * 53 + now / (25 + i % 5 * 8), (long) viewHeight());
            ctx.fill(fx, fy, fx + 1 + i % 2, fy + 1 + i % 2, 0xB0FFFFFF);
        }
        // карточка игрока над правой панелью
        String name = client.getSession().getUsername();
        int cardW = textRenderer.getWidth(name) + 16, cardX = left(4) + COL - cardW;
        Ui.round(ctx, cardX, y - 20, cardW, 16, 6, 0xF0121218);
        ctx.drawTextWithShadow(textRenderer, name, cardX + 8, y - 16, 0xFFFFFFFF);
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c);
            Ui.round(ctx, x, y, COL, h, 8, 0xF0121218);
            ctx.drawCenteredTextWithShadow(textRenderer, ICONS[c] + " " + CATEGORIES[c], x + COL / 2, y + 8, 0xFFFFFFFF);
            var items = layout(c);
            int max = maxScroll(items);
            scroll[c] = Math.min(scroll[c], max);
            for (Item item : items) {
                int iy = y + 24 + item.y - scroll[c];
                // элементы, не помещающиеся целиком, не рисуются
                if (item.y < scroll[c] || item.y - scroll[c] + item.h > viewport()) continue;
                if (item.module != null) {
                    Ui.round(ctx, item.x, iy, item.w, item.h, 5, 0xFF1A1A22);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(item.text, item.w - 32),
                            item.x + 4, iy + 4, item.on ? 0xFFFFFFFF : 0xFFB0B0BA, false);
                    // переключатель
                    int tx = item.x + item.w - 28;
                    Ui.round(ctx, tx, iy + 4, 16, 8, 4, item.on ? accent : 0xFF2C2C36);
                    Ui.round(ctx, tx + (item.on ? 9 : 1), iy + 5, 6, 6, 3, item.on ? 0xFFFFFFFF : 0xFF777784);
                    if (hasSettings(item.module)) {
                        ctx.drawText(textRenderer, open.contains(item.module) ? "˄" : "˅",
                                item.x + item.w - 8, iy + 4, 0xFF9090A0, false);
                    }
                } else if (item.slide != null) {
                    slider(ctx, item, iy);
                } else if (item.action != null) {
                    Ui.round(ctx, item.x, iy, item.w, item.h, 4, item.on ? accent : 0xFF22222C);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(item.text, item.w - 4), item.x + 3, iy + 2,
                            !item.on ? 0xFF9C9CAA : light(accent) ? 0xFF000000 : 0xFFFFFFFF, false);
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
        Ui.round(ctx, middle - 70, y + h + 8, 140, 18, 7, 0xF0121218);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "⌕ Найти модуль" : search + "_",
                middle - 62, y + h + 13, search.isEmpty() ? 0xFF8A8A96 : 0xFFFFFFFF);
        // крестик рядом с поиском: в углу его закрывают кнопки лаунчера
        Ui.panel(ctx, middle + 76, y + h + 8, 18, 18, 0xF0C0394B);
        ctx.drawCenteredTextWithShadow(textRenderer, "X", middle + 85, y + h + 13, 0xFFFFFFFF);
        for (int i = 0; i < COLORS.length; i++) {
            int x = swatchX(i), sy = swatchY();
            if (i == theme) Ui.panel(ctx, x - 2, sy - 2, 18, 18, 0xFFFFFFFF);
            Ui.panel(ctx, x, sy, 14, 14, COLORS[i]);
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
        sliding = null;
        int c = columnAt(mx);
        if (c >= 0) {
            for (Item item : layout(c)) {
                int iy = top() + 24 + item.y - scroll[c];
                if (item.slide == null || item.y < scroll[c] || item.y - scroll[c] + item.h > viewport()) continue;
                if (mx < item.x || mx >= item.x + item.w || my < iy - 1 || my >= iy + item.h + 1) continue;
                sliding = item.slide;
                slideX = item.x;
                slideW = item.w;
                slide(mx);
                dragged = 100;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double screenX, double screenY, int button, double dx, double dy) {
        if (sliding != null) {
            slide(screenX / scale());
            return true;
        }
        int c = columnAt(pressX);
        dragged += Math.abs(dy / scale());
        if (c < 0 || dragged < 5) return true;
        scrollBy(c, (int) Math.round(-dy / scale()));
        return true;
    }

    private void slide(double mx) {
        sliding.accept(Math.max(0, Math.min(1, (mx - slideX) / slideW)));
    }

    @Override
    public boolean mouseScrolled(double screenX, double screenY, double horizontal, double vertical) {
        int c = columnAt(screenX / scale());
        if (c >= 0) scrollBy(c, (int) Math.round(-vertical * ROW * 2));
        return true;
    }

    @Override
    public boolean mouseReleased(double screenX, double screenY, int button) {
        if (sliding != null) {
            sliding = null;
            Commands.saveSettings();
            return true;
        }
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
                if (hasSettings(item.module) && (button == 1 || pressX >= item.x + item.w - 11)) {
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
