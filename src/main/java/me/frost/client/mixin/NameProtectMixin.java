package me.frost.client.mixin;

import me.frost.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextVisitFactory;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Прячет свой ник только на своём экране (для записи видео). */
@Mixin(TextVisitFactory.class)
public class NameProtectMixin {
    @ModifyVariable(method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String frost$protect(String text) {
        var client = MinecraftClient.getInstance();
        if (client == null || !Module.NAME_PROTECT.enabled || client.getSession() == null) return text;
        return text.replace(client.getSession().getUsername(), "Frost");
    }
}
