package winter;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.sound.SoundEvents;
import winter.mixin.OverlayTextureAccessor;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;

public final class Visuals {
    public static boolean targetHud = true, jumpCircle, chinaHat, trail, hitSnow, particles, killEffect, santaHat, halo;
    public static boolean hitColor, targetRing, hitMarker, deathCoords, noRain;
    private static long markerUntil;
    private static boolean wasDead;
    private static int overlayColor = 0xB2FF0000; // ванильный красный
    private static LivingEntity lastHit;
    private static int lastHitAge;
    private static boolean wasOnGround = true;
    private static int age;

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                lastHit = living;
                lastHitAge = age;
            }
            if (world.isClient && entity instanceof LivingEntity) markerUntil = System.currentTimeMillis() + 250;
            if (world.isClient && hitSnow) {
                for (int i = 0; i < 20; i++) {
                    world.addParticle(ParticleTypes.SNOWFLAKE,
                            entity.getX(), entity.getY() + entity.getHeight() / 2, entity.getZ(),
                            (Math.random() - 0.5) * 0.3, Math.random() * 0.2, (Math.random() - 0.5) * 0.3);
                }
            }
            return ActionResult.PASS;
        });
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        age++;
        var p = mc.player;
        tickHitColor(mc);
        if (noRain) {
            mc.world.setRainGradient(0);
            mc.world.setThunderGradient(0);
        }
        boolean dead = p.isDead();
        if (deathCoords && dead && !wasDead) {
            p.sendMessage(net.minecraft.text.Text.literal(
                    "Место смерти: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()), false);
        }
        wasDead = dead;
        // кольцо крутится вокруг цели, только пока её видно
        if (targetRing && lastHit != null && lastHit.isAlive() && !lastHit.isInvisible() && p.canSee(lastHit)) {
            var dust = new DustParticleEffect(ClickGui.accent() & 0xFFFFFF, 0.8f);
            double h = lastHit.getHeight() * (0.5 + 0.5 * Math.sin(age * 0.2));
            double r = lastHit.getWidth() * 0.9;
            for (int i = 0; i < 3; i++) {
                double a = age * 0.35 + Math.PI * 2 * i / 3;
                mc.world.addParticle(dust, lastHit.getX() + Math.cos(a) * r, lastHit.getY() + h,
                        lastHit.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        }
        // эффект, только если цель умерла в течение 5 секунд после удара
        if (lastHit != null && (lastHit.isDead() || age - lastHitAge > 100)) {
            if (killEffect && lastHit.isDead()) {
                for (int i = 0; i < 60; i++) {
                    mc.world.addParticle(ParticleTypes.END_ROD,
                            lastHit.getX(), lastHit.getY() + 1, lastHit.getZ(),
                            (Math.random() - 0.5) * 0.4, Math.random() * 0.4, (Math.random() - 0.5) * 0.4);
                }
                // расходящееся кольцо и спираль в цвете темы
                var dust = new DustParticleEffect(ClickGui.accent() & 0xFFFFFF, 1.6f);
                for (int i = 0; i < 80; i++) {
                    double a = i * 0.32, r = 0.3 + i * 0.012;
                    mc.world.addParticle(dust, lastHit.getX() + Math.cos(a) * r, lastHit.getY() + i * 0.04,
                            lastHit.getZ() + Math.sin(a) * r, 0, 0, 0);
                }
                p.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.4f, 1.6f);
            }
            lastHit = null;
        }
        boolean onGround = p.isOnGround();
        if (jumpCircle && wasOnGround && !onGround && p.getVelocity().y > 0) {
            ring(mc, p.getY() + 0.1, 0.4, 32, 0.12);
        }
        wasOnGround = onGround;

        if (particles && age % 2 == 0) {
            for (int i = 0; i < 3; i++) {
                mc.world.addParticle(ParticleTypes.SNOWFLAKE,
                        p.getX() + (Math.random() - 0.5) * 14, p.getY() + 2 + Math.random() * 4,
                        p.getZ() + (Math.random() - 0.5) * 14, 0, -0.03, 0);
            }
        }
        if (trail && p.getVelocity().horizontalLengthSquared() > 0.005) {
            mc.world.addParticle(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 0.2, p.getZ(), 0, 0.01, 0);
        }
    }

    // перекрашивает вспышку урона: верхняя половина оверлей-текстуры
    private static void tickHitColor(MinecraftClient mc) {
        int color = hitColor ? 0x90000000 | (ClickGui.accent() & 0xFFFFFF) : 0xB2FF0000;
        if (color == overlayColor) return;
        var texture = ((OverlayTextureAccessor) mc.gameRenderer.getOverlayTexture()).winter$texture();
        var image = texture.getImage();
        if (image == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) image.setColorArgb(x, y, color);
        }
        texture.upload();
        overlayColor = color;
    }

    private static void ring(MinecraftClient mc, double y, double radius, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            double cos = Math.cos(a), sin = Math.sin(a);
            mc.world.addParticle(ParticleTypes.END_ROD,
                    mc.player.getX() + cos * radius, y, mc.player.getZ() + sin * radius,
                    cos * speed, 0, sin * speed);
        }
    }

    public static void renderHitMarker(DrawContext ctx) {
        if (!hitMarker || System.currentTimeMillis() > markerUntil) return;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        for (int d = 3; d <= 6; d++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    ctx.fill(cx + sx * d, cy + sy * d, cx + sx * d + 1, cy + sy * d + 1, ClickGui.accent());
                }
            }
        }
    }

    public static void renderTargetHud(DrawContext ctx, MinecraftClient mc) {
        if (!targetHud || !(mc.targetedEntity instanceof LivingEntity t) || t.isInvisible()) return;
        int x = ctx.getScaledWindowWidth() / 2 + 12, y = ctx.getScaledWindowHeight() / 2 + 12;
        float part = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
        ctx.fill(x, y, x + 120, y + 34, 0xC0102840);
        ctx.fill(x, y, x + 120, y + 2, 0xFFF4FBFF);
        ctx.drawTextWithShadow(mc.textRenderer, t.getName(), x + 6, y + 7,
                Commands.isFriend(t.getName().getString()) ? 0xFF55FF55 : 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, String.format("%.1f HP", t.getHealth()), x + 6, y + 18, 0xFF9FDCFF);
        ctx.fill(x + 6, y + 29, x + 114, y + 31, 0xFF23384F);
        ctx.fill(x + 6, y + 29, x + 6 + (int) (108 * part), y + 31, 0xFF5FC8FF);
    }
}
