package winter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class WinterClient implements ClientModInitializer {
    public static boolean fullbright, autoSprint, hud = true;
    private static boolean gaveVision, wasSprinting;

    @Override
    public void onInitializeClient() {
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.winterclient.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.winterclient"));

        ClickGui.loadTheme();
        Visuals.register();
        ChinaHat.register();
        Commands.register();
        NewYear.register();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // заменяем ванильное главное меню зимним
            if (mc.currentScreen instanceof TitleScreen) mc.setScreen(new WinterMenu());
            while (open.wasPressed()) mc.setScreen(new ClickGui());
            if (mc.player == null) {
                gaveVision = false;
                return;
            }
            tickFullbright(mc);
            Visuals.tick(mc);
            Screenshot.tick(mc);
            Commands.tick(mc);
            NewYear.tick(mc);
            if (autoSprint) {
                mc.options.sprintKey.setPressed(true);
                wasSprinting = true;
            } else if (wasSprinting) {
                mc.options.sprintKey.setPressed(false);
                wasSprinting = false;
            }
        });

        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && !mc.options.hudHidden) {
                Hud.begin(ctx, Hud.TARGET);
                if (mc.currentScreen == null || mc.currentScreen instanceof HudEditor) Visuals.renderTargetHud(ctx, mc);
                Hud.end(ctx);
            }
            if (mc.player != null && !mc.options.hudHidden) {
                Visuals.renderHitMarker(ctx);
                Extras.render(ctx, mc);
                Commands.renderGps(ctx, mc);
                NewYear.renderHud(ctx, mc);
            }
            if (!hud || mc.player == null || mc.options.hudHidden) return;
            Hud.begin(ctx, Hud.INFO);
            NewYear.watermark(ctx, mc, 4, 8);
            ctx.drawTextWithShadow(mc.textRenderer, "FPS: " + mc.getCurrentFps(), 4, 16, 0xFFFFFFFF);
            ctx.drawTextWithShadow(mc.textRenderer, String.format("XYZ: %.0f %.0f %.0f",
                    mc.player.getX(), mc.player.getY(), mc.player.getZ()), 4, 28, 0xFFFFFFFF);
            Extras.renderInfo(ctx, mc);
            Hud.end(ctx);
        });
    }

    private static void tickFullbright(MinecraftClient mc) {
        if (fullbright && !mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
            gaveVision = true;
        } else if (!fullbright && gaveVision) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveVision = false;
        }
    }
}
