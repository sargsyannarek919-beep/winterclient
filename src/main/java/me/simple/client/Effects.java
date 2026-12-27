package me.simple.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Визуальные эффекты и интерфейс. Всё рисуется только на своём экране. */
final class Effects {
    private static LivingEntity lastHit;
    private static long hitTime;
    private static boolean wasOnGround = true;
    private static int age;

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                lastHit = living;
                hitTime = System.currentTimeMillis();
                if (Module.CRIT_EFFECT.enabled && !player.isOnGround() && player.fallDistance > 0) {
                    int count = new int[] {10, 25, 60}[Module.CRIT_EFFECT.option];
                    burst(ParticleTypes.CRIT, living, count, 0.6);
                    burst(ParticleTypes.ENCHANTED_HIT, living, count / 2, 0.6);
                }
            }
            return ActionResult.PASS;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var target = SimpleClient.auraTarget;
            if (!Module.KILL_AURA.enabled || target == null || !target.isAlive() || Aura.mark == 3
                    || context.consumers() == null) return;
            float delta = context.tickCounter().getTickDelta(false);
            Vec3d pos = target.getLerpedPos(delta).subtract(context.camera().getPos());
            var matrices = context.matrixStack();
            matrices.push();
            matrices.translate(pos.x, pos.y, pos.z);
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
            int color = ClickGui.COLORS[ClickGui.theme] | 0xFF000000;
            double time = System.currentTimeMillis() / 400.0;
            float height = target.getHeight(), radius = target.getWidth() * 0.9f;
            if (Aura.mark == 0) {
                float y = (float) (Math.sin(time) * 0.5 + 0.5) * height;
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32, b = Math.PI * 2 * (i + 1) / 32;
                    out.vertex(m, (float) Math.cos(a) * radius, y, (float) Math.sin(a) * radius).color(color);
                    out.vertex(m, (float) Math.cos(a) * radius, y + 0.07f, (float) Math.sin(a) * radius).color(color);
                    out.vertex(m, (float) Math.cos(b) * radius, y + 0.07f, (float) Math.sin(b) * radius).color(color);
                    out.vertex(m, (float) Math.cos(b) * radius, y, (float) Math.sin(b) * radius).color(color);
                }
            } else if (Aura.mark == 1) {
                // три «призрака» с хвостами кружат вокруг цели
                for (int ghost = 0; ghost < 3; ghost++) {
                    for (int tail = 0; tail < 8; tail++) {
                        double a = time + Math.PI * 2 * ghost / 3 - tail * 0.18;
                        float x = (float) Math.cos(a) * radius, z = (float) Math.sin(a) * radius;
                        float y = height / 2 + (float) Math.sin(a * 2 + ghost) * height / 4;
                        diamond(out, m, x, y, z, 0.09f - tail * 0.01f, color);
                    }
                }
            } else {
                diamond(out, m, 0, height + 0.6f, 0, 0.22f, color);
            }
            matrices.pop();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            var p = mc.player;
            // шляпа видна только от третьего лица
            if (!Module.CHINA_HAT.enabled || p == null || context.consumers() == null || p.isInvisible()
                    || p.isInSwimmingPose() || p.isGliding() || mc.options.getPerspective().isFirstPerson()) return;
            Vec3d pos = p.getLerpedPos(context.tickCounter().getTickDelta(false)).subtract(context.camera().getPos());
            var matrices = context.matrixStack();
            matrices.push();
            matrices.translate(pos.x, pos.y + p.getHeight() + 0.03, pos.z);
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
            int color = ClickGui.COLORS[ClickGui.theme] & 0x00FFFFFF | 0xA0000000;
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
                out.vertex(m, 0, 0.3f, 0).color(0xE0FFFFFF);
                out.vertex(m, 0, 0.3f, 0).color(0xE0FFFFFF);
                out.vertex(m, (float) Math.cos(a) * 0.55f, 0, (float) Math.sin(a) * 0.55f).color(color);
                out.vertex(m, (float) Math.cos(b) * 0.55f, 0, (float) Math.sin(b) * 0.55f).color(color);
            }
            matrices.pop();
        });
    }

    // объёмный ромб из двух пересекающихся плоскостей
    private static void diamond(VertexConsumer out, Matrix4f m, float x, float y, float z, float s, int color) {
        out.vertex(m, x, y + s * 1.5f, z).color(color);
        out.vertex(m, x + s, y, z).color(color);
        out.vertex(m, x, y - s * 1.5f, z).color(color);
        out.vertex(m, x - s, y, z).color(color);
        out.vertex(m, x, y + s * 1.5f, z).color(color);
        out.vertex(m, x, y, z + s).color(color);
        out.vertex(m, x, y - s * 1.5f, z).color(color);
        out.vertex(m, x, y, z - s).color(color);
    }

    private static void burst(SimpleParticleType type, LivingEntity e, int count, double speed) {
        var world = MinecraftClient.getInstance().world;
        for (int i = 0; i < count; i++) {
            world.addParticle(type, e.getX(), e.getY() + e.getHeight() / 2, e.getZ(),
                    (Math.random() - 0.5) * speed, Math.random() * speed / 2, (Math.random() - 0.5) * speed);
        }
    }

    static void tick(MinecraftClient mc) {
        if (mc.isPaused()) return;
        age++;
        var p = mc.player;
        // цель умерла в течение 5 секунд после удара
        if (lastHit != null && (lastHit.isDead() || System.currentTimeMillis() - hitTime > 5000)) {
            if (Module.KILL_EFFECT.enabled && lastHit.isDead()) {
                burst(ParticleTypes.END_ROD, lastHit, new int[] {20, 60, 150}[Module.KILL_EFFECT.option], 0.4);
            }
            lastHit = null;
        }
        boolean onGround = p.isOnGround();
        if (Module.JUMP_PARTICLES.enabled && wasOnGround && !onGround && p.getVelocity().y > 0) {
            int points = new int[] {16, 32, 64}[Module.JUMP_PARTICLES.option];
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points, cos = Math.cos(a), sin = Math.sin(a);
                mc.world.addParticle(ParticleTypes.END_ROD, p.getX() + cos * 0.4, p.getY() + 0.1, p.getZ() + sin * 0.4,
                        cos * 0.12, 0, sin * 0.12);
            }
        }
        wasOnGround = onGround;

        if (Module.PARTICLES.enabled && age % 2 == 0) {
            SimpleParticleType type = new SimpleParticleType[] {
                    ParticleTypes.SNOWFLAKE, ParticleTypes.END_ROD, ParticleTypes.HEART}[Module.PARTICLES.option];
            mc.world.addParticle(type, p.getX() + (Math.random() - 0.5) * 14, p.getY() + 2 + Math.random() * 4,
                    p.getZ() + (Math.random() - 0.5) * 14, 0, -0.03, 0);
        }
        if (Module.TRAIL.enabled && p.getVelocity().horizontalLengthSquared() > 0.005) {
            mc.world.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.2, p.getZ(), 0, 0.01, 0);
        }
    }

    static void hud(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int accent = ClickGui.COLORS[ClickGui.theme];
        var text = mc.textRenderer;
        if (Module.INTERFACE.enabled) {
            // сверху по центру: в углах кнопки лаунчера и список модулей
            String line = String.format("Simple Client | %d FPS | %d %d %d", mc.getCurrentFps(),
                    mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
            int half = text.getWidth(line) / 2 + 6;
            Ui.round(ctx, w / 2 - half, 3, half * 2, 14, 6, 0x90101014);
            ctx.drawCenteredTextWithShadow(text, line, w / 2, 6, 0xFFFFFFFF);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                var stack = mc.player.getEquippedStack(slots[i]);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, w / 2 + 96 + i * 18, h - 20);
                ctx.drawStackOverlay(text, stack, w / 2 + 96 + i * 18, h - 20);
            }
        }
        long since = System.currentTimeMillis() - hitTime;
        if (Module.HIT_MARKER.enabled && since < 250) {
            for (int i = 4; i < 9; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        ctx.fill(w / 2 + sx * i, h / 2 + sy * i, w / 2 + sx * i + 1, h / 2 + sy * i + 1, 0xFFFFFFFF);
                    }
                }
            }
        }
        if (Module.TARGET_HUD.enabled) {
            LivingEntity t = lastHit != null && since < 3000 ? lastHit
                    : mc.targetedEntity instanceof LivingEntity living && !living.isInvisible() ? living : null;
            if (t == null) return;
            int x = w / 2 + 14, y = h / 2 + 14;
            float part = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
            Ui.round(ctx, x, y, 120, 36, 8, 0xB0101014);
            ctx.drawTextWithShadow(text, text.trimToWidth(t.getName().getString(), 108), x + 6, y + 6,
                    Commands.isFriend(t.getName().getString()) ? 0xFF55FF55 : 0xFFFFFFFF);
            ctx.drawTextWithShadow(text, String.format("%.1f HP", t.getHealth()), x + 6, y + 17, 0xFFD0D0D8);
            ctx.fill(x + 6, y + 30, x + 114, y + 32, 0xFF404048);
            ctx.fill(x + 6, y + 30, x + 6 + (int) (108 * part), y + 32, accent);
        }
    }
}
