package me.simple.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Visuals", "Player", "Misc", "Custom", "Configs"};
    private static final String[] ICONS = {"⚔", "»", "☀", "☻", "◆", "✎", "≡"};
    private static final String[] TITLES = {"Combat", "Movement", "Render", "Player", "Misc", "Цвета", "Configs"};
    private static final int[] BACKS = {0xE0121218, 0xE0000000, 0xE00E1830, 0xE01E102C};
    private static final int[] OFFS = {0xD81A1A22, 0xD8000000, 0xD8162444, 0xD82C1A40};
    private static final int[] TEXTS = {0xFFFFFFFF, 0xFFB8B8C4, 0xFFFFE27A, 0xFF9EE7FF};
    private static final String[] TONES = {"Тёмный", "Чёрный", "Синий", "Фиолет"};
    static int back, off, ink;
    private static final int ROW = 18, GAP = 6, COL = 100;
    private static final int PANEL_W = COL * 7 + GAP * 6;
    // фиолетовый, белый, синий, красный, зелёный, розовый, оранжевый
    static final int[] COLORS = {0xFF5B4A8F, 0xFFEDEDED, 0xFF2F6FD0, 0xFFC0394B, 0xFF2E9E62, 0xFFD0569A, 0xFFD9822B,
            0xFFB5A8F0};
    static final int CUSTOM = 7;
    private java.util.function.DoubleConsumer sliding;
    private int slideX, slideW;
    static int theme = CUSTOM;
    private String status = "";
    private String search = "";
    private static final java.util.Set<Module> open = java.util.EnumSet.noneOf(Module.class);
    private final int[] scroll = new int[CATEGORIES.length];
    private double pressX, pressY, dragged;
    private int pressButton;

    public ClickGui() { super(Text.literal("ClickGUI")); }

    private int panelHeight() {
        return 24 + 12 * ROW + 16;
    }

    // всё меню уменьшается, если не помещается на маленьком экране
    private float scale() {
        return Math.min(1f, Math.min((width - 8f) / PANEL_W, (height - 8f) / (panelHeight() + 70)));
    }

    private int viewWidth() { return (int) (width / scale()); }
    private int viewHeight() { return (int) (height / scale()); }
    private int left(int c) { return (viewWidth() - PANEL_W) / 2 + c * (COL + GAP); }
    private int top() { return Math.max(26, (viewHeight() - panelHeight() - 40) / 2); }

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
        if (c == 5) colors(col);
        if (c == 6) configs(col);
        for (Module m : Module.values()) {
            if (!shown(m, CATEGORIES[c])) continue;
            col.items.add(new Item(col.x + 2, col.y, COL - 4, ROW - 2, m.title, m.enabled, m, null));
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
                if (m == Module.AIM) {
                    col.endChips();
                    col.slider("Скорость поворота", SimpleClient.aimSpeed, v -> SimpleClient.aimSpeed = (float) v);
                }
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

    private static int count(boolean... values) {
        int n = 0;
        for (boolean v : values) if (v) n++;
        return n;
    }

    private void aura(Column col) {
        col.label("Тип таргета " + count(Aura.players, Aura.mobs, Aura.animals, Aura.villagers, Aura.invisible,
                Aura.naked, Aura.friends, Aura.stands) + "/8");
        col.chip("Игроки", Aura.players, () -> Aura.players = !Aura.players);
        col.chip("Мобы", Aura.mobs, () -> Aura.mobs = !Aura.mobs);
        col.chip("Животные", Aura.animals, () -> Aura.animals = !Aura.animals);
        col.chip("Жители", Aura.villagers, () -> Aura.villagers = !Aura.villagers);
        col.chip("Невидимые", Aura.invisible, () -> Aura.invisible = !Aura.invisible);
        col.chip("Голые", Aura.naked, () -> Aura.naked = !Aura.naked);
        col.chip("Друзья", Aura.friends, () -> Aura.friends = !Aura.friends);
        col.chip("Стойки", Aura.stands, () -> Aura.stands = !Aura.stands);
        col.slider(String.format("Дист. удара %.1f", Aura.reach), Aura.reach - 2,
                v -> Aura.reach = 2 + Math.round(v * 10) / 10f);
        col.slider(String.format("Дист. поиска %.1f", Aura.extra), Aura.extra / 2,
                v -> Aura.extra = Math.round(v * 20) / 10f);
        col.label("Настройки " + count(Aura.crits != 0, Module.SHIELD_BREAKER.enabled, Aura.unpress, Aura.noFood,
                Aura.walls, Aura.tps, Aura.crits == 3, Aura.hitShield) + "/8");
        col.chip("Только криты", Aura.crits != 0, () -> Aura.crits = Aura.crits != 0 ? 0 : 1);
        col.chip("Ломать щит", Module.SHIELD_BREAKER.enabled, () -> SimpleClient.toggle(Module.SHIELD_BREAKER));
        col.chip("Отжимать щит", Aura.unpress, () -> Aura.unpress = !Aura.unpress);
        col.chip("Не бить если ешь", Aura.noFood, () -> Aura.noFood = !Aura.noFood);
        col.chip("Игнор. стены", Aura.walls, () -> Aura.walls = !Aura.walls);
        col.chip("Синхрон с ТПС", Aura.tps, () -> Aura.tps = !Aura.tps);
        col.chip("Бить по щиту", Aura.hitShield, () -> Aura.hitShield = !Aura.hitShield);
        col.chip("Крит с пробелом", Aura.crits == 3, () -> Aura.crits = Aura.crits == 3 ? 1 : 3);
        col.choice("Режим критов", Aura.CRITS, Aura.crits, i -> Aura.crits = i);
        col.label("ПвП");
        col.chip("1.9", !Aura.oldPvp, () -> Aura.oldPvp = false);
        col.chip("1.8", Aura.oldPvp, () -> Aura.oldPvp = true);
        col.choice("Приоритет по", Aura.PRIORITIES, Aura.priority, i -> Aura.priority = i);
        col.choice("Держать цель", Aura.FOCUS, Aura.focus, i -> Aura.focus = i);
        col.choice("Отображение цели", Aura.MARKS, Aura.mark, i -> Aura.mark = i);
        col.label("Кружить вокруг");
        col.chip("Да", Aura.pull, () -> Aura.pull = true);
        col.chip("Нет", !Aura.pull, () -> Aura.pull = false);
        col.label("Ещё");
        col.chip("Только в прыжке", Aura.onlyJump, () -> Aura.onlyJump = !Aura.onlyJump);
        col.chip("Не в сундуке", Aura.noContainer, () -> Aura.noContainer = !Aura.noContainer);
        col.choice("Профиль", Aura.PROFILES, Aura.profile, Aura::select);
    }

    private void colors(Column col) {
        col.label("Основной цвет");
        String[] names = {"Фиолет", "Белый", "Синий", "Красный", "Зелёный", "Розовый", "Оранж", "Свой"};
        for (int i = 0; i < names.length; i++) {
            int value = i;
            col.chip(names[i], theme == i, () -> theme = value);
        }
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
        col.choice("Цвет фона", TONES, back, i -> back = i);
        col.choice("Выкл. модули", TONES, off, i -> off = i);
        col.choice("Цвет текста", new String[] {"Белый", "Серый", "Жёлтый", "Голубой"}, ink, i -> ink = i);
    }

    private void configs(Column col) {
        for (int i = 1; i <= 4; i++) {
            int slot = i;
            col.label("Конфиг " + i + (Commands.hasSlot(i) ? " ✔" : " (пусто)"));
            col.chip("Сохранить", false, () -> status = Commands.saveSlot(slot));
            col.chip("Загрузить", false, () -> status = Commands.loadSlot(slot));
            col.endChips();
            col.y += 4;
        }
        if (!status.isEmpty()) col.label(status);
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

    private int accentText(int accent) {
        return light(accent) ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static void snowCap(DrawContext ctx, int x, int y, int c) {
        int shift = c * 13 % 30;
        Ui.round(ctx, x + 4 + shift, y - 3, 42, 6, 3, 0xFFF2F6FF);
        Ui.round(ctx, x + 12 + shift, y - 6, 20, 7, 3, 0xFFFFFFFF);
        Ui.round(ctx, x + 40 + shift, y - 2, 18, 4, 2, 0xFFE4ECFA);
    }

    private void infoBar(DrawContext ctx) {
        String text = "☻ " + client.getSession().getUsername();
        var server = client.getCurrentServerEntry();
        text += "   ≡ " + (server == null ? "одиночная игра" : server.address);
        if (client.getNetworkHandler() != null && client.player != null) {
            var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) text += "   " + entry.getLatency() + " ms";
        }
        Ui.round(ctx, 6, 4, textRenderer.getWidth(text) + 16, 16, 6, BACKS[back]);
        ctx.drawTextWithShadow(textRenderer, text, 14, 8, TEXTS[ink]);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x50000000);
        ctx.getMatrices().push();
        ctx.getMatrices().scale(scale(), scale(), 1);
        int y = top(), h = panelHeight(), middle = viewWidth() / 2, accent = COLORS[theme];
        infoBar(ctx);
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left(c);
            var items = layout(c);
            int max = maxScroll(items);
            scroll[c] = Math.min(scroll[c], max);
            // фон колонки только под тем, что в ней есть
            int used = 0;
            for (Item item : items) used = Math.max(used, item.y + item.h);
            Ui.round(ctx, x, y + 21, COL, Math.min(used, viewport()) + 6, 5, BACKS[back] & 0x00FFFFFF | 0x90000000);
            Ui.round(ctx, x, y, COL, 18, 6, accent);
            String title = ICONS[c] + " " + TITLES[c];
            ctx.drawText(textRenderer, title, x + (COL - textRenderer.getWidth(title)) / 2, y + 5,
                    accentText(accent), false);
            snowCap(ctx, x, y, c);
            for (Item item : items) {
                int iy = y + 24 + item.y - scroll[c];
                // элементы, не помещающиеся целиком, не рисуются
                if (item.y < scroll[c] || item.y - scroll[c] + item.h > viewport()) continue;
                if (item.module != null) {
                    Ui.round(ctx, item.x, iy, item.w, item.h, 5, item.on ? accent : OFFS[off]);
                    int color = item.on ? accentText(accent) : TEXTS[ink];
                    String label = textRenderer.trimToWidth(item.text, item.w - 14);
                    ctx.drawText(textRenderer, label, item.x + (item.w - textRenderer.getWidth(label)) / 2, iy + 4,
                            color, false);
                    if (hasSettings(item.module)) {
                        ctx.drawText(textRenderer, open.contains(item.module) ? "▴" : "▾",
                                item.x + item.w - 9, iy + 4, color, false);
                    }
                } else if (item.slide != null) {
                    slider(ctx, item, iy);
                } else if (item.action != null) {
                    Ui.round(ctx, item.x, iy, item.w, item.h, 4, item.on ? accent : OFFS[off]);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(item.text, item.w - 4), item.x + 3, iy + 2,
                            item.on ? accentText(accent) : 0xFFB0B0BC, false);
                } else {
                    ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(item.text, item.w),
                            item.x, iy + 1, TEXTS[ink]);
                }
            }
            if (max > 0) {
                ctx.drawCenteredTextWithShadow(textRenderer, "▲", x + COL / 4, y + h - 12,
                        scroll[c] > 0 ? 0xFFFFFFFF : 0x60FFFFFF);
                ctx.drawCenteredTextWithShadow(textRenderer, "▼", x + COL * 3 / 4, y + h - 12,
                        scroll[c] < max ? 0xFFFFFFFF : 0x60FFFFFF);
            }
        }
        Ui.round(ctx, middle - 70, y + h + 8, 140, 18, 7, BACKS[back]);
        ctx.drawTextWithShadow(textRenderer, search.isEmpty() ? "Search..." : search + "_",
                middle - 62, y + h + 13, search.isEmpty() ? 0xFF8A8A96 : TEXTS[ink]);
        // крестик рядом с поиском: в углу его закрывают кнопки лаунчера
        Ui.round(ctx, middle + 76, y + h + 8, 18, 18, 6, accent);
        ctx.drawText(textRenderer, "X", middle + 82, y + h + 13, accentText(accent), false);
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
                if (hasSettings(item.module) && (button == 1 || pressX >= item.x + item.w - 16)) {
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
