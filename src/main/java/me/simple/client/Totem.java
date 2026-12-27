package me.simple.client;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

/** Настройки Auto Totem: когда брать тотем во вторую руку. */
final class Totem {
    static boolean always = true, crystal = true, obsidian, anchor = true, tnt = true, fall = true;
    static boolean keepHead = true, counter = true;
    static int health = 8, radius = 6;

    static boolean needed(MinecraftClient mc, ClientPlayerEntity player) {
        // «шар» — голова игрока во второй руке, его можно не трогать
        if (keepHead && player.getOffHandStack().isOf(Items.PLAYER_HEAD)
                && player.getHealth() + player.getAbsorptionAmount() > health) return false;
        if (always || player.getHealth() + player.getAbsorptionAmount() <= health) return true;
        if (fall && player.fallDistance > 8 && !player.isGliding()) return true;
        for (Entity e : mc.world.getEntities()) {
            if (e.squaredDistanceTo(player) > radius * radius) continue;
            if (crystal && e instanceof EndCrystalEntity) return true;
            if (tnt && (e instanceof TntEntity || e instanceof TntMinecartEntity)) return true;
        }
        if (!obsidian && !anchor) return false;
        // блоки проверяются не дальше 6, чтобы не просаживать FPS
        int r = Math.min(radius, 6);
        BlockPos center = player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-r, -r, -r), center.add(r, r, r))) {
            var state = mc.world.getBlockState(pos);
            if (obsidian && state.isOf(Blocks.OBSIDIAN) || anchor && state.isOf(Blocks.RESPAWN_ANCHOR)) return true;
        }
        return false;
    }

    static String encode() {
        return always + "," + crystal + "," + obsidian + "," + anchor + "," + tnt + "," + fall + "," + keepHead + ","
                + counter + "," + health + "," + radius;
    }

    static void decode(String text) {
        String[] a = text.split(",");
        if (a.length != 10) return;
        always = Boolean.parseBoolean(a[0]);
        crystal = Boolean.parseBoolean(a[1]);
        obsidian = Boolean.parseBoolean(a[2]);
        anchor = Boolean.parseBoolean(a[3]);
        tnt = Boolean.parseBoolean(a[4]);
        fall = Boolean.parseBoolean(a[5]);
        keepHead = Boolean.parseBoolean(a[6]);
        counter = Boolean.parseBoolean(a[7]);
        try {
            health = Math.max(1, Math.min(20, Integer.parseInt(a[8])));
            radius = Math.max(3, Math.min(12, Integer.parseInt(a[9])));
        } catch (NumberFormatException e) {
            // остаются прежние значения
        }
    }
}
