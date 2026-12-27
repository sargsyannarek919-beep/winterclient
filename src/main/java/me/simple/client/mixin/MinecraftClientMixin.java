package me.simple.client.mixin;

import me.simple.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void outlinePlayers(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Module.PLAYER_ESP.enabled && entity instanceof PlayerEntity) cir.setReturnValue(true);
        if (Module.ENTITY_ESP.enabled && entity instanceof LivingEntity && !(entity instanceof PlayerEntity)) cir.setReturnValue(true);
    }
}
