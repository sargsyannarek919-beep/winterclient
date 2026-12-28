package me.frost.client;

import java.util.ArrayDeque;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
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
    private static final ArrayDeque<Vec3d> trail = new ArrayDeque<>();
    private static Vec3d killPos;
    private static long killTime;
    private static LivingEntity shownTarget;
    private static float shownHealth;

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                lastHit = living;
                if (Module.HIT_SOUND.enabled) player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.6f);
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
            var mc = MinecraftClient.getInstance();
            if (mc.player == null || context.consumers() == null) return;
            var matrices = context.matrixStack();
            matrices.push();
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
            Vec3d camera = context.camera().getPos();
            // от первого лица лента закрывала бы обзор
            if (Module.TRAIL.enabled && !mc.options.getPerspective().isFirstPerson()) {
                drawTrail(out, m, camera, mc.player.getLerpedPos(context.tickCounter().getTickDelta(false)));
            }
            if (Module.KILL_EFFECT.enabled) drawKill(out, m, camera);
            matrices.pop();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var target = FrostClient.auraTarget;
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
            } else if (Aura.mark == 4) {
                arcs(context, matrices, out, height / 2, target.getWidth() + 0.25f, color);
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

    // три светящиеся дуги вращаются вокруг цели, всегда лицом к камере
    private static void arcs(net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext context,
            net.minecraft.client.util.math.MatrixStack matrices, VertexConsumer out, float y, float radius, int color) {
        matrices.push();
        matrices.translate(0, y, 0);
        matrices.multiply(context.camera().getRotation());
        Matrix4f m = matrices.peek().getPositionMatrix();
        double spin = System.currentTimeMillis() / 300.0;
        int glow = color & 0x00FFFFFF | 0x60000000;
        for (int arc = 0; arc < 3; arc++) {
            for (int i = 0; i < 12; i++) {
                double a = spin + Math.PI * 2 * arc / 3 + i * 0.12, b = a + 0.12;
                ring(out, m, a, b, radius - 0.04f, radius + 0.04f, 0xFFFFFFFF);
                ring(out, m, a, b, radius - 0.11f, radius - 0.04f, glow);
                ring(out, m, a, b, radius + 0.04f, radius + 0.11f, glow);
            }
        }
        matrices.pop();
    }

    private static void ring(VertexConsumer out, Matrix4f m, double a, double b, float in, float outer, int color) {
        out.vertex(m, (float) Math.cos(a) * in, (float) Math.sin(a) * in, 0).color(color);
        out.vertex(m, (float) Math.cos(a) * outer, (float) Math.sin(a) * outer, 0).color(color);
        out.vertex(m, (float) Math.cos(b) * outer, (float) Math.sin(b) * outer, 0).color(color);
        out.vertex(m, (float) Math.cos(b) * in, (float) Math.sin(b) * in, 0).color(color);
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
        var p = mc.player;
        // цель умерла в течение 5 секунд после удара
        if (lastHit != null && (lastHit.isDead() || System.currentTimeMillis() - hitTime > 5000)) {
            if (Module.KILL_EFFECT.enabled && lastHit.isDead()) {
                killEffect(mc, lastHit);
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

        if (Module.TRAIL.enabled) {
            trail.addFirst(p.getPos());
            int length = new int[] {10, 20, 40}[Module.TRAIL.option];
            while (trail.size() > length) trail.removeLast();
        } else {
            trail.clear();
        }
    }

    private static void killEffect(MinecraftClient mc, LivingEntity dead) {
        if (Module.KILL_EFFECT.option == 0) {
            // молния только на своём экране, урона не наносит
            var bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
            bolt.refreshPositionAfterTeleport(dead.getX(), dead.getY(), dead.getZ());
            bolt.setCosmetic(true);
            mc.world.addEntity(bolt);
        } else {
            killPos = dead.getPos();
            killTime = System.currentTimeMillis();
        }
    }

    // шлейф за игроком: волнистая светящаяся лента из трёх слоёв
    private static void drawTrail(VertexConsumer out, Matrix4f m, Vec3d camera, Vec3d head) {
        int size = trail.size();
        if (size < 2) return;
        double time = System.currentTimeMillis() / 180.0;
        float[] heights = {0.55f, 0.30f, 0.10f};
        int rgb = ClickGui.COLORS[ClickGui.theme] & 0x00FFFFFF;
        for (int layer = 0; layer < heights.length; layer++) {
            Vec3d previous = head;
            double previousY = 0.7;
            float previousHalf = heights[layer];
            int index = 0;
            for (Vec3d point : trail) {
                float fade = (float) (size - index) / size;
                double y = 0.7 + Math.sin(time - index * 0.45) * 0.25 * (1 - fade);
                float half = heights[layer] * fade;
                int color = (layer == 2 ? 0xCFEFFF : rgb) | (int) ((60 + layer * 70) * fade) << 24;
                Vec3d a = previous.subtract(camera), b = point.subtract(camera);
                if (a.squaredDistanceTo(b) < 16) {
                    out.vertex(m, (float) a.x, (float) (a.y + previousY - previousHalf), (float) a.z).color(color);
                    out.vertex(m, (float) a.x, (float) (a.y + previousY + previousHalf), (float) a.z).color(color);
                    out.vertex(m, (float) b.x, (float) (b.y + y + half), (float) b.z).color(color);
                    out.vertex(m, (float) b.x, (float) (b.y + y - half), (float) b.z).color(color);
                }
                previous = point;
                previousY = y;
                previousHalf = half;
                index++;
            }
        }
    }

    // луч или расходящиеся кольца на месте убийства
    private static void drawKill(VertexConsumer out, Matrix4f m, Vec3d camera) {
        float age = (System.currentTimeMillis() - killTime) / 1200f;
        if (killPos == null || age >= 1) return;
        Vec3d at = killPos.subtract(camera);
        int color = ClickGui.COLORS[ClickGui.theme] & 0x00FFFFFF | (int) (220 * (1 - age)) << 24;
        float x = (float) at.x, y = (float) at.y, z = (float) at.z;
        if (Module.KILL_EFFECT.option == 1) {
            ring(out, m, x, y, z, 0.35f * (1 - age) + 0.05f, 12f, color);
        } else {
            for (int i = 0; i < 3; i++) {
                ring(out, m, x, y + 0.3f + i * 0.6f, z, age * (2f - i * 0.4f), 0.08f, color);
            }
        }
    }

    private static void ring(VertexConsumer out, Matrix4f m, float x, float y, float z, float r, float h, int color) {
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32, b = Math.PI * 2 * (i + 1) / 32;
            float x1 = x + (float) Math.cos(a) * r, z1 = z + (float) Math.sin(a) * r;
            float x2 = x + (float) Math.cos(b) * r, z2 = z + (float) Math.sin(b) * r;
            out.vertex(m, x1, y, z1).color(color);
            out.vertex(m, x1, y + h, z1).color(color);
            out.vertex(m, x2, y + h, z2).color(color);
            out.vertex(m, x2, y, z2).color(color);
        }
    }

    static void hud(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int accent = ClickGui.COLORS[ClickGui.theme];
        var text = mc.textRenderer;
        if (Module.INTERFACE.enabled) Hud.render(ctx, mc);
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
            HudLayout.push(ctx, 8);
            targetHud(ctx, mc, since);
            HudLayout.pop(ctx);
        }
    }

    private static void targetHud(DrawContext ctx, MinecraftClient mc, long since) {
        LivingEntity t = FrostClient.auraTarget != null ? FrostClient.auraTarget
                : lastHit != null && since < 3000 ? lastHit
                : mc.targetedEntity instanceof LivingEntity living && !living.isInvisible() ? living : null;
        if (t == null) return;
        var text = mc.textRenderer;
        int accent = ClickGui.COLORS[ClickGui.theme];
        int x = ctx.getScaledWindowWidth() / 2 + 14, y = ctx.getScaledWindowHeight() / 2 + 14;
        float part = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
        // полоска здоровья плавно догоняет настоящее значение
        shownHealth = t == shownTarget ? shownHealth + (part - shownHealth) * 0.12f : part;
        shownTarget = t;

        Ui.slant(ctx, x, y, 140, 44, accent);
        if (t instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(ctx, player.getSkinTextures(), x + 12, y + 6, 32);
        } else {
            Ui.round(ctx, x + 12, y + 6, 32, 32, 7, accent & 0x00FFFFFF | 0x60000000);
            String name = t.getName().getString();
            ctx.drawCenteredTextWithShadow(text, name.substring(0, Math.min(1, name.length())), x + 28, y + 18, 0xFFFFFFFF);
        }
        String name = t.getName().getString();
        ctx.drawTextWithShadow(text, text.trimToWidth(name, 60), x + 50, y + 7,
                Commands.isFriend(name) ? 0xFF55FF55 : 0xFFFFFFFF);
        String health = String.format("%.0f HP", t.getHealth());
        ctx.drawTextWithShadow(text, health, x + 136 - text.getWidth(health), y + 7, 0xFFFFFFFF);
        // предметы цели
        EquipmentSlot[] slots = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET};
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 50, y + 22, 0);
        ctx.getMatrices().scale(0.8f, 0.8f, 1);
        for (int i = 0; i < slots.length; i++) ctx.drawItem(t.getEquippedStack(slots[i]), i * 17, 0);
        ctx.getMatrices().pop();
        // вертикальная полоска здоровья
        int filled = (int) (34 * shownHealth);
        ctx.fill(x + 142, y + 5, x + 146, y + 39, 0xFF303040);
        ctx.fill(x + 142, y + 39 - filled, x + 146, y + 39, 0xFF3FE060);
    }
}
