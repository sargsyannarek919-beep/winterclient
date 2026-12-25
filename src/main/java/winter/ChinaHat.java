package winter;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Головные уборы: ChinaHat, SantaHat и Halo. Видны только от третьего лица. */
public final class ChinaHat {
    private static final int SEGMENTS = 48;

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (!(Visuals.chinaHat || Visuals.santaHat || Visuals.halo) || p == null
                    || context.consumers() == null || p.isInvisible() || p.isInSwimmingPose() || p.isGliding()
                    || mc.options.getPerspective().isFirstPerson()) return;

            float tickDelta = context.tickCounter().getTickDelta(false);
            Vec3d pos = p.getLerpedPos(tickDelta).subtract(context.camera().getPos());
            var matrices = context.matrixStack();
            matrices.push();
            matrices.translate(pos.x, pos.y + p.getHeight() + 0.03, pos.z);
            // конец шляпы Санты свисает назад
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-p.getYaw(tickDelta)));
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
            if (Visuals.chinaHat) china(out, m);
            if (Visuals.santaHat) santa(out, m);
            if (Visuals.halo) halo(out, m);
            matrices.pop();
        });
    }

    private static void china(VertexConsumer out, Matrix4f m) {
        for (int i = 0; i < SEGMENTS; i++) {
            float x1 = cos(i), z1 = sin(i), x2 = cos(i + 1), z2 = sin(i + 1);
            out.vertex(m, 0, 0.3f, 0).color(0xE0FFFFFF);
            out.vertex(m, 0, 0.3f, 0).color(0xE0FFFFFF);
            out.vertex(m, x1 * 0.55f, 0, z1 * 0.55f).color(0x905FC8FF);
            out.vertex(m, x2 * 0.55f, 0, z2 * 0.55f).color(0x905FC8FF);
            band(out, m, i, 0.55f, 0, 0.575f, -0.01f, 0xFF9FDCFF);
        }
    }

    private static void santa(VertexConsumer out, Matrix4f m) {
        for (int i = 0; i < SEGMENTS; i++) {
            // белый мех: боковая полоса и верхний край
            band(out, m, i, 0.37f, -0.08f, 0.37f, 0.05f, 0xFFF4F4F4);
            band(out, m, i, 0.37f, 0.05f, 0.31f, 0.06f, 0xFFFFFFFF);
            int red = sin(i) > 0 ? 0xFFD62828 : 0xFFB01E1E;
            out.vertex(m, 0, 0.45f, -0.28f).color(red);
            out.vertex(m, 0, 0.45f, -0.28f).color(red);
            out.vertex(m, cos(i) * 0.32f, 0.05f, sin(i) * 0.32f).color(red);
            out.vertex(m, cos(i + 1) * 0.32f, 0.05f, sin(i + 1) * 0.32f).color(red);
        }
        // помпон
        for (int i = 0; i < SEGMENTS; i++) {
            float x1 = cos(i) * 0.08f, z1 = -0.28f + sin(i) * 0.08f;
            float x2 = cos(i + 1) * 0.08f, z2 = -0.28f + sin(i + 1) * 0.08f;
            for (float tip : new float[] {0.53f, 0.37f}) {
                out.vertex(m, 0, tip, -0.28f).color(0xFFFFFFFF);
                out.vertex(m, 0, tip, -0.28f).color(0xFFFFFFFF);
                out.vertex(m, x1, 0.45f, z1).color(0xFFE8E8E8);
                out.vertex(m, x2, 0.45f, z2).color(0xFFE8E8E8);
            }
        }
    }

    private static void halo(VertexConsumer out, Matrix4f m) {
        float y = 0.38f + (float) Math.sin(System.currentTimeMillis() / 400.0) * 0.03f;
        for (int i = 0; i < SEGMENTS; i++) {
            band(out, m, i, 0.22f, y, 0.3f, y, 0xE0FFD23F);
        }
    }

    // полоса между двумя окружностями (радиус и высота каждой)
    private static void band(VertexConsumer out, Matrix4f m, int i, float r1, float y1,
            float r2, float y2, int color) {
        out.vertex(m, cos(i) * r1, y1, sin(i) * r1).color(color);
        out.vertex(m, cos(i) * r2, y2, sin(i) * r2).color(color);
        out.vertex(m, cos(i + 1) * r2, y2, sin(i + 1) * r2).color(color);
        out.vertex(m, cos(i + 1) * r1, y1, sin(i + 1) * r1).color(color);
    }

    private static float cos(int i) {
        return (float) Math.cos(Math.PI * 2 * i / SEGMENTS);
    }

    private static float sin(int i) {
        return (float) Math.sin(Math.PI * 2 * i / SEGMENTS);
    }
}
