package winter;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;

public final class Visuals {
    public static boolean targetHud = true, jumpCircle, snowHat, trail, hitSnow, particles, killEffect;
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
        // эффект, только если цель умерла в течение 5 секунд после удара
        if (lastHit != null && (lastHit.isDead() || age - lastHitAge > 100)) {
            if (killEffect && lastHit.isDead()) {
                for (int i = 0; i < 60; i++) {
                    mc.world.addParticle(ParticleTypes.END_ROD,
                            lastHit.getX(), lastHit.getY() + 1, lastHit.getZ(),
                            (Math.random() - 0.5) * 0.4, Math.random() * 0.4, (Math.random() - 0.5) * 0.4);
                }
            }
            lastHit = null;
        }
        boolean onGround = p.isOnGround();
        if (jumpCircle && wasOnGround && !onGround && p.getVelocity().y > 0) {
            ring(mc, p.getY() + 0.1, 0.4, 32, 0.12);
        }
        wasOnGround = onGround;

        // шляпу видно только от третьего лица, чтобы не закрывать обзор
        if (snowHat && !mc.options.getPerspective().isFirstPerson() && age % 4 == 0) {
            ring(mc, p.getY() + p.getHeight() + 0.25, 0.45, 12, 0);
            ring(mc, p.getY() + p.getHeight() + 0.45, 0.2, 6, 0);
        }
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

    private static void ring(MinecraftClient mc, double y, double radius, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            double cos = Math.cos(a), sin = Math.sin(a);
            mc.world.addParticle(ParticleTypes.END_ROD,
                    mc.player.getX() + cos * radius, y, mc.player.getZ() + sin * radius,
                    cos * speed, 0, sin * speed);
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
