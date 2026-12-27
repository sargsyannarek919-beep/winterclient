package me.simple.client;

/** Настройки Attack Aura. */
final class Aura {
    static final String[] CRITS = {"Выкл", "Только в падении", "С авто-прыжком"};
    static final double[] RANGES = {2.0, 2.5, 3.0};

    static boolean players, mobs = true, animals, villagers, invisible = true, sprintReset = true, byHealth;
    static int crits;
    static int range = 2;

    static double range() { return RANGES[range]; }
}
