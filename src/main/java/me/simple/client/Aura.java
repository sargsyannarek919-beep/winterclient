package me.simple.client;

/** Настройки Attack Aura. */
final class Aura {
    static final String[] CRITS = {"Выкл", "Только в падении", "С авто-прыжком", "Только с пробелом"};
    // ударов в секунду; 0 — ждать перезарядки
    static final int[] SPEEDS = {0, 2, 4, 5, 10};
    static final double[] RANGES = {2.0, 2.5, 3.0};

    static boolean players, mobs = true, animals, villagers, invisible = true, sprintReset = true, byHealth;
    static int crits, speed;
    static int range = 2;

    // профили — это только сохранённые настройки пользователя
    static final String[] PROFILES = {"HolyWorld", "FunTime", "ReallyWorld", "SpookyTime"};
    static final String[] stored = new String[PROFILES.length];
    static int profile;
    private static final String DEFAULTS = "false,true,false,false,true,true,false,0,2,0";

    static double range() { return RANGES[range]; }

    static void next() {
        stored[profile] = encode();
        profile = (profile + 1) % PROFILES.length;
        decode(stored[profile] == null ? DEFAULTS : stored[profile]);
    }

    static String encode() {
        return players + "," + mobs + "," + animals + "," + villagers + "," + invisible + ","
                + sprintReset + "," + byHealth + "," + crits + "," + range + "," + speed;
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
        byHealth = Boolean.parseBoolean(a[6]);
        try {
            crits = Math.floorMod(Integer.parseInt(a[7]), CRITS.length);
            range = Math.floorMod(Integer.parseInt(a[8]), RANGES.length);
            speed = a.length > 9 ? Math.floorMod(Integer.parseInt(a[9]), SPEEDS.length) : 0;
        } catch (NumberFormatException e) {
            // остаются прежние значения
        }
    }
}
