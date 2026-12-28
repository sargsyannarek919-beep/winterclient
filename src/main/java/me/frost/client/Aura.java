package me.frost.client;

/** Настройки Attack Aura. */
final class Aura {
    static final String[] CRITS = {"Без критов", "В падении", "Авто-прыжок", "С пробелом"};
    // ударов в секунду; 0 — ждать перезарядки
    static final int[] SPEEDS = {0, 2, 4, 5, 10};
    static final String[] PRIORITIES = {"Дистанции", "Здоровью", "Броне", "Полю зрения", "Всему сразу"};
    static final String[] MARKS = {"Кольцо", "Призраки", "Ромб", "Не отображать", "Дуги"};
    // профили — это только сохранённые настройки пользователя
    static final String[] PROFILES = {"HolyWorld", "FunTime", "ReallyWorld", "SpookyTime"};
    static final String[] stored = new String[PROFILES.length];
    private static final String DEFAULTS = "false,true,false,false,true,true,0,1,2,0,true,false,4,true,false";

    static boolean players, mobs = true, animals, villagers, invisible = true, naked = true, sprintReset = true;
    static final String[] FOCUS = {"Выкл", "Держать"};
    static int focus;
    static boolean onlyJump;
    static boolean noContainer = true, noFood;
    static boolean stands, unpress, tps, oldPvp;
    static int crits = 1, speed, priority, mark = 4, profile;
    static boolean friends, pull, walls, hitShield = true;
    // дальше reach цель только отмечается, удары идут до reach
    static float reach = 3f, extra = 0.5f;

    static double range() { return reach + extra; }

    static void select(int next) {
        stored[profile] = encode();
        profile = next;
        decode(stored[profile] == null ? DEFAULTS : stored[profile]);
    }

    static String encode() {
        return players + "," + mobs + "," + animals + "," + villagers + "," + invisible + "," + sprintReset + ","
                + priority + "," + crits + "," + 2 + "," + speed + "," + naked + "," + false + "," + mark + ","
                + noContainer + "," + noFood + "," + focus + "," + onlyJump + "," + reach + "," + extra + "," + friends + "," + pull + "," + walls + "," + hitShield
                + "," + stands + "," + unpress + "," + tps + "," + oldPvp;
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
        crits = number(a[7], CRITS.length, 1);
        reach = decimal(a, 17, 2f, 3f, 3f);
        extra = decimal(a, 18, 0f, 2f, 0.5f);
        pull = a.length > 20 && Boolean.parseBoolean(a[20]);
        walls = a.length > 21 && Boolean.parseBoolean(a[21]);
        hitShield = a.length <= 22 || Boolean.parseBoolean(a[22]);
        stands = a.length > 23 && Boolean.parseBoolean(a[23]);
        unpress = a.length > 24 && Boolean.parseBoolean(a[24]);
        tps = a.length > 25 && Boolean.parseBoolean(a[25]);
        oldPvp = a.length > 26 && Boolean.parseBoolean(a[26]);
        friends = a.length > 19 && Boolean.parseBoolean(a[19]);
        speed = a.length > 9 ? number(a[9], SPEEDS.length, 0) : 0;
        boolean full = a.length >= 15;
        naked = !full || Boolean.parseBoolean(a[10]);
        // в прошлых версиях вместо фокуса был только поворот камеры
        onlyJump = a.length > 16 && Boolean.parseBoolean(a[16]);
        focus = a.length > 15 && !a[15].equals("0") ? 1 : 0;
        mark = full ? number(a[12], MARKS.length, 0) : 0;
        noContainer = !full || Boolean.parseBoolean(a[13]);
        noFood = full && Boolean.parseBoolean(a[14]);
    }

    private static float decimal(String[] a, int index, float min, float max, float fallback) {
        try {
            return a.length > index ? Math.max(min, Math.min(max, Float.parseFloat(a[index]))) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int number(String text, int length, int fallback) {
        try {
            return Math.floorMod(Integer.parseInt(text), length);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
