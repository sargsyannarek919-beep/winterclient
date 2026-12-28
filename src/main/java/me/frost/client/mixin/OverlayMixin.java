package me.frost.client.mixin;

import me.frost.client.Module;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class OverlayMixin {
    @Inject(method = {"renderFireOverlay", "renderUnderwaterOverlay"}, at = @At("HEAD"), cancellable = true)
    private static void frost$noRender(CallbackInfo ci) {
        if (Module.NO_RENDER.enabled) ci.cancel();
    }
}
