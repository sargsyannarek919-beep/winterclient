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

    static double range() { return RANGES[range]; }
}
