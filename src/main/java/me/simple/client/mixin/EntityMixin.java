package me.simple.client.mixin;

import me.simple.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "pushAwayFrom(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void simple$noPush(Entity other, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        if (Module.NO_PUSH.enabled && player != null && ((Object) this == player || other == player)) ci.cancel();
    }
}
