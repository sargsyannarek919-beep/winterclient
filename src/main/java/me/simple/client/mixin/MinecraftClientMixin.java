package me.simple.client.mixin;

import me.simple.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void simple$fireworks(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Module.FIREWORK_ESP.enabled && entity instanceof FireworkRocketEntity) cir.setReturnValue(true);
        if (Module.ITEM_ESP.enabled && entity instanceof net.minecraft.entity.ItemEntity) cir.setReturnValue(true);
    }

    @Inject(method = "getWindowTitle", at = @At("HEAD"), cancellable = true)
    private void simple$title(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue("Simple Client 1.21.4");
    }

    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void outlinePlayers(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Module.PLAYER_ESP.enabled && entity instanceof PlayerEntity) cir.setReturnValue(true);
        if (Module.ENTITY_ESP.enabled && entity instanceof LivingEntity && !(entity instanceof PlayerEntity)) cir.setReturnValue(true);
    }
}
