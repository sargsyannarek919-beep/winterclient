package winter;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Конусная шляпа над головой. Видна только от третьего лица. */
public final class ChinaHat {
    private static final int SEGMENTS = 48;
    private static final float RADIUS = 0.55f, HEIGHT = 0.3f;

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (!Visuals.chinaHat || p == null || context.consumers() == null || p.isInvisible()
                    || p.isInSwimmingPose() || p.isGliding()
                    || mc.options.getPerspective().isFirstPerson()) return;

            Vec3d pos = p.getLerpedPos(context.tickCounter().getTickDelta(false))
                    .subtract(context.camera().getPos());
            var matrices = context.matrixStack();
            matrices.push();
            matrices.translate(pos.x, pos.y + p.getHeight() - 0.05, pos.z);
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());

            for (int i = 0; i < SEGMENTS; i++) {
                double a = Math.PI * 2 * i / SEGMENTS, b = Math.PI * 2 * (i + 1) / SEGMENTS;
                float x1 = (float) Math.cos(a) * RADIUS, z1 = (float) Math.sin(a) * RADIUS;
                float x2 = (float) Math.cos(b) * RADIUS, z2 = (float) Math.sin(b) * RADIUS;
                // треугольник от вершины к краю (вершина записана дважды, получается квад)
                out.vertex(m, 0, HEIGHT, 0).color(0xE0FFFFFF);
                out.vertex(m, 0, HEIGHT, 0).color(0xE0FFFFFF);
                out.vertex(m, x1, 0, z1).color(0x905FC8FF);
                out.vertex(m, x2, 0, z2).color(0x905FC8FF);
                // яркий ободок по краю
                out.vertex(m, x1, 0, z1).color(0xFF9FDCFF);
                out.vertex(m, x1 * 1.04f, -0.01f, z1 * 1.04f).color(0xFF9FDCFF);
                out.vertex(m, x2 * 1.04f, -0.01f, z2 * 1.04f).color(0xFF9FDCFF);
                out.vertex(m, x2, 0, z2).color(0xFF9FDCFF);
            }
            matrices.pop();
        });
    }
}
