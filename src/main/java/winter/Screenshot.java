package winter;

import net.minecraft.client.MinecraftClient;

/** Функции из меню на скриншоте. */
public final class Screenshot {
    public static boolean zoom, smoothCamera, viewModel, swingAnimations;
    private static boolean wasSmooth;

    public static void tick(MinecraftClient mc) {
        if (smoothCamera) {
            mc.options.smoothCameraEnabled = true;
            wasSmooth = true;
        } else if (wasSmooth) {
            mc.options.smoothCameraEnabled = false;
            wasSmooth = false;
        }
    }
}
