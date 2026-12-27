package me.simple.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Небольшие дополнительные функции. */
final class Extra {
    private static boolean wasPick, wasUse;
    private static int fishDelay;
    private static boolean recast;

    static void tick(MinecraftClient mc, ClientPlayerEntity player) {
        if (Module.GUI_MOVE.enabled && (mc.currentScreen instanceof HandledScreen<?> || mc.currentScreen instanceof ClickGui)) {
            var o = mc.options;
            for (KeyBinding key : new KeyBinding[] {o.forwardKey, o.backKey, o.leftKey, o.rightKey, o.jumpKey}) {
                var bound = KeyBindingHelper.getBoundKeyOf(key);
                if (bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() > 0) {
                    key.setPressed(InputUtil.isKeyPressed(mc.getWindow().getHandle(), bound.getCode()));
                }
            }
        }

        // только на клиенте: сервер и другие игроки видят обычное время
        if (Module.AMBIENCE.enabled) mc.world.setTime(mc.world.getTime(), new long[] {6000L, 13000L, 18000L}[Module.AMBIENCE.option], false);

        boolean pick = mc.options.pickItemKey.isPressed();
        if (Module.CLICK_FRIEND.enabled && pick && !wasPick && mc.targetedEntity instanceof PlayerEntity target) {
            Commands.toggleFriend(target.getGameProfile().getName());
        }
        wasPick = pick;

        boolean use = mc.options.useKey.isPressed() && mc.currentScreen == null;
        if (Module.AIR_PLACE.enabled && use && !wasUse && player.getMainHandStack().getItem() instanceof BlockItem
                && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.MISS) {
            Vec3d point = player.getEyePos().add(player.getRotationVec(1f).multiply(3 + Module.AIR_PLACE.option));
            var hit = new BlockHitResult(point, Direction.UP, BlockPos.ofFloored(point), false);
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            player.swingHand(Hand.MAIN_HAND);
        }
        wasUse = use;

        autoFish(mc, player);
    }

    private static void autoFish(MinecraftClient mc, ClientPlayerEntity player) {
        if (!Module.AUTO_FISH.enabled || mc.currentScreen != null || !player.getMainHandStack().isOf(Items.FISHING_ROD)) {
            recast = false;
            fishDelay = 0;
            return;
        }
        if (fishDelay > 0) {
            fishDelay--;
            return;
        }
        var bobber = player.fishHook;
        if (recast) {
            recast = false;
        } else if (bobber == null || !bobber.isTouchingWater() || bobber.getVelocity().y > -0.15) {
            return;
        } else {
            recast = true;
        }
        mc.interactionManager.interactItem(player, Hand.MAIN_HAND);
        fishDelay = 20;
    }

    // стрелки вокруг прицела в сторону других игроков
    static void arrows(DrawContext ctx, MinecraftClient mc) {
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int radius = new int[] {30, 45, 70}[Module.ARROWS.option];
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player || other.isSpectator()) continue;
            double dx = other.getX() - mc.player.getX(), dz = other.getZ() - mc.player.getZ();
            float angle = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(dz, dx)) - 90f - mc.player.getYaw());
            int color = Commands.isFriend(other.getGameProfile().getName()) ? 0xFF55FF55 : ClickGui.COLORS[ClickGui.theme];
            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx, cy, 0);
            ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
            for (int i = 0; i < 5; i++) ctx.fill(-i, i - radius, i + 1, i - radius + 1, color);
            ctx.getMatrices().pop();
        }
    }
}
