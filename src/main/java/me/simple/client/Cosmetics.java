package me.simple.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Косметика: видна только на своём экране. */
final class Cosmetics {
    private static final int SEGMENTS = 32;
    private static Vec3d petPos;
    private static long lastFrame;

    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (p == null || context.consumers() == null || p.isInvisible()) return;
            float delta = context.tickCounter().getTickDelta(false);
            Vec3d feet = p.getLerpedPos(delta);
            Vec3d camera = context.camera().getPos();
            var matrices = context.matrixStack();
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());

            // шапка, нимб и шарф закрывали бы обзор от первого лица
            boolean visible = !mc.options.getPerspective().isFirstPerson() && !p.isInSwimmingPose() && !p.isGliding();
            if (visible && (Module.SANTA_HAT.enabled || Module.HALO.enabled)) {
                matrices.push();
                matrices.translate(feet.x - camera.x, feet.y - camera.y + p.getHeight() + 0.03, feet.z - camera.z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-p.getYaw(delta)));
                Matrix4f m = matrices.peek().getPositionMatrix();
                if (Module.SANTA_HAT.enabled) santa(out, m);
                if (Module.HALO.enabled) {
                    float y = 0.25f + (float) Math.sin(System.currentTimeMillis() / 400.0) * 0.03f;
                    band(out, m, 0.22f, y, 0.3f, y, 0xE0FFD23F);
                }
                matrices.pop();
            }
            if (visible && Module.SCARF.enabled) {
                matrices.push();
                matrices.translate(feet.x - camera.x, feet.y - camera.y - (p.isInSneakingPose() ? 0.25 : 0),
                        feet.z - camera.z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-p.bodyYaw));
                Matrix4f m = matrices.peek().getPositionMatrix();
                int color = new int[] {0xFFD62828, 0xFF2F6FD0, 0xFF2E9E62}[Module.SCARF.option];
                box(out, m, -0.28f, 1.36f, -0.16f, 0.28f, 1.50f, 0.16f, color);
                box(out, m, 0.04f, 0.92f, 0.16f, 0.18f, 1.40f, 0.19f, color);
                box(out, m, 0.04f, 0.98f, 0.161f, 0.18f, 1.05f, 0.195f, 0xFFF4F4F4);
                matrices.pop();
            }
            if (Module.PET.enabled) pet(context.matrixStack(), out, feet, camera, p.getYaw(delta));
            else petPos = null;
        });
    }

    private static void pet(net.minecraft.client.util.math.MatrixStack matrices, VertexConsumer out, Vec3d owner,
            Vec3d camera, float yaw) {
        double rad = Math.toRadians(yaw);
        // место справа и чуть позади игрока
        Vec3d goal = owner.add(-Math.cos(rad) * 0.9 + Math.sin(rad) * 0.5, 0.7, -Math.sin(rad) * 0.9 - Math.cos(rad) * 0.5);
        long now = System.currentTimeMillis();
        double step = 1 - Math.exp(-(now - lastFrame) / 200.0);
        lastFrame = now;
        petPos = petPos == null || petPos.squaredDistanceTo(goal) > 100 ? goal : petPos.lerp(goal, step);
        Vec3d at = petPos.subtract(camera);
        matrices.push();
        matrices.translate(at.x, at.y + Math.sin(now / 350.0) * 0.06, at.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        Matrix4f m = matrices.peek().getPositionMatrix();
        switch (Module.PET.option) {
            case 0 -> { // снеговик
                box(out, m, -0.18f, 0, -0.18f, 0.18f, 0.30f, 0.18f, 0xFFF4F8FF);
                box(out, m, -0.13f, 0.30f, -0.13f, 0.13f, 0.53f, 0.13f, 0xFFF4F8FF);
                box(out, m, -0.08f, 0.44f, 0.131f, -0.04f, 0.48f, 0.14f, 0xFF101010);
                box(out, m, 0.04f, 0.44f, 0.131f, 0.08f, 0.48f, 0.14f, 0xFF101010);
                box(out, m, -0.02f, 0.38f, 0.131f, 0.02f, 0.42f, 0.23f, 0xFFF08020);
                box(out, m, -0.10f, 0.53f, -0.10f, 0.10f, 0.66f, 0.10f, 0xFF202028);
            }
            case 1 -> { // пингвин
                box(out, m, -0.15f, 0.04f, -0.12f, 0.15f, 0.42f, 0.12f, 0xFF20242C);
                box(out, m, -0.10f, 0.06f, 0.121f, 0.10f, 0.32f, 0.13f, 0xFFF4F4F4);
                box(out, m, -0.08f, 0.34f, 0.121f, -0.04f, 0.38f, 0.13f, 0xFFFFFFFF);
                box(out, m, 0.04f, 0.34f, 0.121f, 0.08f, 0.38f, 0.13f, 0xFFFFFFFF);
                box(out, m, -0.04f, 0.29f, 0.121f, 0.04f, 0.33f, 0.20f, 0xFFF0A020);
                box(out, m, -0.11f, 0, -0.06f, -0.02f, 0.04f, 0.16f, 0xFFF0A020);
                box(out, m, 0.02f, 0, -0.06f, 0.11f, 0.04f, 0.16f, 0xFFF0A020);
            }
            default -> { // котик
                box(out, m, -0.12f, 0, -0.22f, 0.12f, 0.20f, 0.08f, 0xFFE89A3C);
                box(out, m, -0.13f, 0.14f, 0.02f, 0.13f, 0.36f, 0.24f, 0xFFF0A850);
                box(out, m, -0.12f, 0.36f, 0.08f, -0.05f, 0.45f, 0.14f, 0xFFE89A3C);
                box(out, m, 0.05f, 0.36f, 0.08f, 0.12f, 0.45f, 0.14f, 0xFFE89A3C);
                box(out, m, -0.08f, 0.25f, 0.241f, -0.04f, 0.29f, 0.25f, 0xFF203020);
                box(out, m, 0.04f, 0.25f, 0.241f, 0.08f, 0.29f, 0.25f, 0xFF203020);
                box(out, m, -0.025f, 0.14f, -0.30f, 0.025f, 0.40f, -0.22f, 0xFFE89A3C);
            }
        }
        matrices.pop();
    }

    private static void santa(VertexConsumer out, Matrix4f m) {
        band(out, m, 0.37f, -0.08f, 0.37f, 0.05f, 0xFFF4F4F4);
        band(out, m, 0.37f, 0.05f, 0.31f, 0.06f, 0xFFFFFFFF);
        for (int i = 0; i < SEGMENTS; i++) {
            int red = sin(i) > 0 ? 0xFFD62828 : 0xFFB01E1E;
            out.vertex(m, 0, 0.45f, -0.28f).color(red);
            out.vertex(m, 0, 0.45f, -0.28f).color(red);
            out.vertex(m, cos(i) * 0.32f, 0.05f, sin(i) * 0.32f).color(red);
            out.vertex(m, cos(i + 1) * 0.32f, 0.05f, sin(i + 1) * 0.32f).color(red);
        }
        box(out, m, -0.07f, 0.40f, -0.35f, 0.07f, 0.54f, -0.21f, 0xFFF4F4F4);
    }

    private static void band(VertexConsumer out, Matrix4f m, float r1, float y1, float r2, float y2, int color) {
        for (int i = 0; i < SEGMENTS; i++) {
            out.vertex(m, cos(i) * r1, y1, sin(i) * r1).color(color);
            out.vertex(m, cos(i) * r2, y2, sin(i) * r2).color(color);
            out.vertex(m, cos(i + 1) * r2, y2, sin(i + 1) * r2).color(color);
            out.vertex(m, cos(i + 1) * r1, y1, sin(i + 1) * r1).color(color);
        }
    }

    // параллелепипед; грани затенены по-разному, чтобы выглядел объёмным
    private static void box(VertexConsumer out, Matrix4f m, float x1, float y1, float z1,
            float x2, float y2, float z2, int color) {
        quad(out, m, shade(color, 1f), x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
        quad(out, m, shade(color, 0.6f), x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(out, m, shade(color, 0.92f), x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(out, m, shade(color, 0.85f), x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        quad(out, m, shade(color, 0.75f), x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(out, m, shade(color, 0.75f), x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
    }

    private static void quad(VertexConsumer out, Matrix4f m, int color, float... v) {
        for (int i = 0; i < 12; i += 3) out.vertex(m, v[i], v[i + 1], v[i + 2]).color(color);
    }

    private static int shade(int color, float k) {
        return color & 0xFF000000 | (int) ((color >> 16 & 255) * k) << 16
                | (int) ((color >> 8 & 255) * k) << 8 | (int) ((color & 255) * k);
    }

    private static float cos(int i) { return (float) Math.cos(Math.PI * 2 * i / SEGMENTS); }
    private static float sin(int i) { return (float) Math.sin(Math.PI * 2 * i / SEGMENTS); }
}
