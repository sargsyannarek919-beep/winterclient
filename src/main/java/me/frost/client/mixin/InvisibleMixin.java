package me.frost.client.mixin;

import me.frost.client.Module;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class InvisibleMixin {
    @Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
    private void frost$see(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        if (Module.SEE_INVISIBLE.enabled) cir.setReturnValue(false);
    }
}
