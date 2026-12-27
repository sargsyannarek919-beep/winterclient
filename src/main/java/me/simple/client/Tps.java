package me.simple.client;

/** TPS сервера по пакетам времени: сервер шлёт их раз в 20 тиков. */
public final class Tps {
    static float value = 20f;
    private static long last;

    public static void packet() {
        long now = System.currentTimeMillis();
        if (last != 0 && now - last > 500) value = Math.max(5f, Math.min(20f, 20000f / (now - last)));
        last = now;
    }
}
