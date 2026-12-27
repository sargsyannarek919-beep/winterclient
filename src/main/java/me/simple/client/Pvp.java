package me.simple.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Функции для PvP. */
final class Pvp {
    private static int potionDelay;

    static void tick(MinecraftClient mc, ClientPlayerEntity player) {
        if (potionDelay > 0) potionDelay--;
        if (Module.QUICK_PEARL.enabled) {
            // одноразовое действие: бросил и выключился
            Module.QUICK_PEARL.enabled = false;
            if (mc.currentScreen == null || mc.currentScreen instanceof ClickGui) {
                use(mc, player, find(player, Items.ENDER_PEARL), player.getPitch());
            }
        }
        float limit = new int[] {6, 10, 14}[Module.AUTO_POTION.option];
        if (Module.AUTO_POTION.enabled && potionDelay == 0 && mc.currentScreen == null && player.isAlive()
                && player.getHealth() <= limit) {
            for (int i = 0; i < 9; i++) {
                if (!healing(player.getInventory().getStack(i))) continue;
                use(mc, player, i, 90f);
                potionDelay = 30;
                break;
            }
        }
    }

    private static boolean healing(ItemStack stack) {
        var contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (!stack.isOf(Items.SPLASH_POTION) || contents == null) return false;
        for (var effect : contents.getEffects()) {
            if (effect.getEffectType().equals(StatusEffects.INSTANT_HEALTH)) return true;
        }
        return false;
    }

    private static int find(ClientPlayerEntity player, Item item) {
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    // взять предмет из хотбара, использовать и вернуть прежний слот
    private static void use(MinecraftClient mc, ClientPlayerEntity player, int slot, float pitch) {
        if (slot < 0) return;
        int previous = player.getInventory().selectedSlot;
        float oldPitch = player.getPitch();
        player.getInventory().selectedSlot = slot;
        player.setPitch(pitch);
        mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
        player.setPitch(oldPitch);
        player.getInventory().selectedSlot = previous;
    }

    static void hud(DrawContext ctx, MinecraftClient mc) {
        if (!Module.PVP_INFO.enabled) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL};
        for (int n = 0; n < items.length; n++) {
            int count = 0;
            var inventory = mc.player.getInventory();
            for (int i = 0; i < inventory.size(); i++) {
                if (inventory.getStack(i).isOf(items[n])) count += inventory.getStack(i).getCount();
            }
            int x = w / 2 - 175 + n * 26, y = h - 20;
            ctx.drawItem(new ItemStack(items[n]), x, y);
            ctx.drawTextWithShadow(mc.textRenderer, String.valueOf(count), x + 16, y + 8,
                    count == 0 ? 0xFFFF5555 : 0xFFFFFFFF);
        }
        if (mc.player.getHealth() <= 8) {
            ctx.drawCenteredTextWithShadow(mc.textRenderer, "МАЛО ЗДОРОВЬЯ!", w / 2, h / 2 - 30, 0xFFFF5555);
        }
    }
}
