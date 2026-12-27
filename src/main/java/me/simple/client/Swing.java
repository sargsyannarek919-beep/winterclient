package me.simple.client;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Анимация удара от первого лица. Только визуальная. */
public final class Swing {
    static int mode = 3;
    static float strength = 0.5f, speed = 0.5f, size = 0.5f;
    static boolean onlyAura, leftHand = true;

    public static boolean applies(Arm arm) {
        return Module.SWING.enabled && (leftHand || arm == Arm.RIGHT) && (!onlyAura || SimpleClient.auraTarget != null);
    }

    /** Длительность взмаха в тиках. */
    public static int duration() {
        return 14 - Math.round(speed * 10);
    }

    public static void apply(MatrixStack matrices, Arm arm, float progress) {
        int side = arm == Arm.RIGHT ? 1 : -1;
        float s = MathHelper.sin(MathHelper.sqrt(progress) * (float) Math.PI) * (0.4f + strength * 1.2f);
        float scale = 0.6f + size * 0.8f;
        matrices.scale(scale, scale, scale);
        switch (mode) {
            case 0 -> rotate(matrices, -s * 80, 0, 0); // удар вниз
            case 1 -> rotate(matrices, 0, side * -s * 60, side * -s * 30); // взмах вбок
            case 2 -> { // выпад вперёд
                matrices.translate(0, 0, -s * 0.5f);
                rotate(matrices, -s * 20, 0, 0);
            }
            case 3 -> { // рубящий
                rotate(matrices, 0, side * 50, 0);
                rotate(matrices, -s * 70, 0, side * -s * 20);
            }
            case 4 -> rotate(matrices, 0, 0, side * progress * 360); // вращение
            case 5 -> rotate(matrices, progress * -360, 0, 0); // кувырок
            default -> { // толчок вверх
                matrices.translate(0, s * 0.25f, 0);
                rotate(matrices, s * 40, 0, 0);
            }
        }
    }

    private static void rotate(MatrixStack matrices, float x, float y, float z) {
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(x));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(y));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(z));
    }

    static String encode() {
        return mode + "," + strength + "," + speed + "," + size + "," + onlyAura + "," + leftHand;
    }

    static void decode(String text) {
        String[] a = text.split(",");
        if (a.length != 6) return;
        try {
            mode = Math.floorMod(Integer.parseInt(a[0]), 7);
            strength = MathHelper.clamp(Float.parseFloat(a[1]), 0, 1);
            speed = MathHelper.clamp(Float.parseFloat(a[2]), 0, 1);
            size = MathHelper.clamp(Float.parseFloat(a[3]), 0, 1);
        } catch (NumberFormatException e) {
            return;
        }
        onlyAura = Boolean.parseBoolean(a[4]);
        leftHand = Boolean.parseBoolean(a[5]);
    }
}
