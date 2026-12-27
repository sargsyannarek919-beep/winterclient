package me.simple.client.mixin;

import me.simple.client.Swing;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true)
    private void simple$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        if (!Swing.applies(arm)) return;
        Swing.apply(matrices, arm, swingProgress);
        ci.cancel();
    }
}
