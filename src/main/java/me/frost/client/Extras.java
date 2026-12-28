package me.frost.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Метки над игроками, рамка блока, уведомления и защита друзей. */
final class Extras {
    private static String note = "";
    private static boolean noteOn;
    private static long noteTime;

    static void notify(Module m) {
        note = m.title;
        noteOn = m.enabled;
        noteTime = System.currentTimeMillis();
    }

    static void notifications(DrawContext ctx, MinecraftClient mc) {
        if (!Module.NOTIFY.enabled || System.currentTimeMillis() - noteTime > 1800) return;
        String line = note + (noteOn ? " включено" : " выключено");
        int w = mc.textRenderer.getWidth(line) + 24;
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = ctx.getScaledWindowHeight() / 2 + 40;
        Ui.round(ctx, x, y, w, 17, 6, 0xD0101420);
        Ui.round(ctx, x + 6, y + 6, 5, 5, 2, noteOn ? 0xFF55FF88 : 0xFFFF5566);
        ctx.drawTextWithShadow(mc.textRenderer, line, x + 16, y + 5, 0xFFFFFFFF);
    }

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient && Module.NO_FRIEND_DAMAGE.enabled && entity instanceof PlayerEntity p
                        && Commands.isFriend(p.getGameProfile().getName()) ? ActionResult.FAIL : ActionResult.PASS);

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var mc = MinecraftClient.getInstance();
            if (!Module.NAME_TAGS.enabled || mc.world == null || context.consumers() == null) return;
            float delta = context.tickCounter().getTickDelta(false);
            var matrices = context.matrixStack();
            for (var p : mc.world.getPlayers()) {
                if (p == mc.player || p.isInvisible() && !Module.SEE_INVISIBLE.enabled) continue;
                Vec3d pos = p.getLerpedPos(delta).subtract(context.camera().getPos());
                String line = p.getName().getString() + "  " + Math.round(p.getHealth()) + " HP";
                matrices.push();
                matrices.translate(pos.x, pos.y + p.getHeight() + 0.75, pos.z);
                matrices.multiply(context.camera().getRotation());
                // дальние метки увеличиваются, чтобы оставались читаемыми
                float scale = 0.025f * (float) Math.max(1, pos.length() / 10);
                matrices.scale(scale, -scale, scale);
                mc.textRenderer.draw(line, -mc.textRenderer.getWidth(line) / 2f, 0,
                        Commands.isFriend(p.getGameProfile().getName()) ? 0xFF55FF55 : 0xFFFFFFFF, false,
                        matrices.peek().getPositionMatrix(), context.consumers(),
                        TextRenderer.TextLayerType.SEE_THROUGH, 0x80000000, 0xF000F0);
                matrices.pop();
            }
        });

        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            if (!Module.BLOCK_OVERLAY.enabled || context.consumers() == null) return true;
            var mc = MinecraftClient.getInstance();
            BlockPos pos = outline.blockPos();
            var shape = outline.blockState().getOutlineShape(mc.world, pos);
            if (shape.isEmpty()) return true;
            Box box = shape.getBoundingBox().offset(pos).offset(context.camera().getPos().multiply(-1)).expand(0.004);
            int c = ClickGui.COLORS[ClickGui.theme];
            VertexRendering.drawBox(context.matrixStack(), context.consumers().getBuffer(RenderLayer.getLines()),
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
                    (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
            return false;
        });
    }
}
