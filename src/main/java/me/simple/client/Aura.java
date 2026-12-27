package me.simple.client;

/** Настройки Attack Aura. */
final class Aura {
    static final String[] CRITS = {"Выкл", "В падении", "Авто-прыжок", "С пробелом"};
    static final double[] RANGES = {2.0, 2.5, 3.0};
    // ударов в секунду; 0 — ждать перезарядки
    static final int[] SPEEDS = {0, 2, 4, 5, 10};
    static final String[] PRIORITIES = {"Дистанции", "Здоровью", "Броне", "Полю зрения", "Всему сразу"};
    static final String[] MARKS = {"Кольцо", "Призраки", "Ромб", "Не отображать"};
    // профили — это только сохранённые настройки пользователя
    static final String[] PROFILES = {"HolyWorld", "FunTime", "ReallyWorld", "SpookyTime"};
    static final String[] stored = new String[PROFILES.length];
    private static final String DEFAULTS = "false,true,false,false,true,true,0,1,2,0,true,false,0,true,false";

    static boolean players, mobs = true, animals, villagers, invisible = true, naked = true, sprintReset = true;
    static final String[] FOCUS = {"Выкл", "Свободный", "Фокус"};
    static int focus;
    static boolean noContainer = true, noFood;
    static int crits = 1, speed, priority, mark, profile;
    static int range = 2;

    static double range() { return RANGES[range]; }

    static void select(int next) {
        stored[profile] = encode();
        profile = next;
        decode(stored[profile] == null ? DEFAULTS : stored[profile]);
    }

    static String encode() {
        return players + "," + mobs + "," + animals + "," + villagers + "," + invisible + "," + sprintReset + ","
                + priority + "," + crits + "," + range + "," + speed + "," + naked + "," + (focus == 2) + "," + mark + ","
                + noContainer + "," + noFood + "," + focus;
    }

    static void decode(String text) {
        String[] a = text.split(",");
        if (a.length < 9) return;
        players = Boolean.parseBoolean(a[0]);
        mobs = Boolean.parseBoolean(a[1]);
        animals = Boolean.parseBoolean(a[2]);
        villagers = Boolean.parseBoolean(a[3]);
        invisible = Boolean.parseBoolean(a[4]);
        sprintReset = Boolean.parseBoolean(a[5]);
        // в прошлой версии здесь было true/false «по здоровью»
        priority = a[6].equals("true") ? 1 : number(a[6], PRIORITIES.length, 0);
        // «Выкл» больше нет: аура бьёт только критами
        crits = Math.max(1, number(a[7], CRITS.length, 1));
        range = number(a[8], RANGES.length, 2);
        speed = a.length > 9 ? number(a[9], SPEEDS.length, 0) : 0;
        boolean full = a.length >= 15;
        naked = !full || Boolean.parseBoolean(a[10]);
        // в прошлых версиях вместо фокуса был только поворот камеры
        focus = a.length > 15 ? number(a[15], FOCUS.length, 0) : full && Boolean.parseBoolean(a[11]) ? 2 : 0;
        mark = full ? number(a[12], MARKS.length, 0) : 0;
        noContainer = !full || Boolean.parseBoolean(a[13]);
        noFood = full && Boolean.parseBoolean(a[14]);
    }

    private static int number(String text, int length, int fallback) {
        try {
            return Math.floorMod(Integer.parseInt(text), length);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
