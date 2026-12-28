package me.frost.client;

import me.frost.client.mixin.LivingEntityAccessor;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class FrostClient implements ClientModInitializer {
    private static final double[] SPEEDS = {0.3, 0.4, 0.6};
    private static final float[] FLY_SPEEDS = {0.05f, 0.1f, 0.2f};
    private KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        Effects.register();
        Extras.register();
        // принимаются только запросы телепортации от друзей
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            var player = MinecraftClient.getInstance().player;
            if (overlay || player == null || !Module.AUTO_TPACCEPT.enabled) return;
            String line = message.getString().toLowerCase(java.util.Locale.ROOT);
            if ((line.contains("телепорт") || line.contains("teleport") || line.contains("tpa"))
                    && Commands.fromFriend(line)) {
                player.networkHandler.sendChatCommand("tpaccept");
            }
        });
        Cosmetics.register();
        Commands.register();
        // кнопка в меню паузы, чтобы открыть ClickGUI без клавиатуры
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("ClickGUI"),
                        button -> mc.setScreen(new ClickGui())).dimensions(6, height - 26, 80, 20).build());
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Двигать HUD"),
                        button -> mc.setScreen(new HudEditor())).dimensions(6, height - 50, 80, 20).build());
            }
        });
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "ClickGUI", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Frost Client"));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        HudRenderCallback.EVENT.register((ctx, counter) -> {
            var mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            if (mc.player != null && mc.world != null) {
                Commands.render(ctx, mc);
                Effects.hud(ctx, mc);
                Pvp.hud(ctx, mc);
                if (Module.ARROWS.enabled) Extra.arrows(ctx, mc);
            }
            if (Module.CROSSHAIR.enabled) {
                int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
                int size = new int[] {3, 6, 10}[Module.CROSSHAIR.option];
                ctx.fill(cx - size, cy, cx + size + 1, cy + 1, 0xFF9A96F0);
                ctx.fill(cx, cy - size, cx + 1, cy + size + 1, 0xFF9A96F0);
            }
            Hud.atmosphere(ctx);
            if (mc.player != null) Extras.notifications(ctx, mc);
            if (Module.AUTO_TOTEM.enabled && Totem.counter && mc.player != null) {
                int totems = mc.player.getInventory().count(Items.TOTEM_OF_UNDYING);
                ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), ctx.getScaledWindowWidth() / 2 - 20,
                        ctx.getScaledWindowHeight() / 2 + 14);
                ctx.drawTextWithShadow(mc.textRenderer, String.valueOf(totems), ctx.getScaledWindowWidth() / 2 - 4,
                        ctx.getScaledWindowHeight() / 2 + 22, totems == 0 ? 0xFFFF5555 : 0xFFFFFFFF);
            }
            if (!Module.MODULE_LIST.enabled) return;
            var text = mc.textRenderer;
            // список справа сверху; ниже кнопок лаунчера
            int y = 30;
            HudLayout.push(ctx, 7);
            for (Module m : Module.values()) {
                if (!m.enabled) continue;
                int x = ctx.getScaledWindowWidth() - text.getWidth(m.title) - 4;
                ctx.drawTextWithShadow(text, m.title, x, y, ClickGui.COLORS[ClickGui.theme]);
                y += 10;
            }
            HudLayout.pop(ctx);
        });
    }

    public static void toggle(Module m) {
        m.enabled = !m.enabled;
        Extras.notify(m);
        // на голову надевается только что-то одно
        var hats = java.util.List.of(Module.CHINA_HAT, Module.SANTA_HAT, Module.HALO);
        if (m.enabled && hats.contains(m)) hats.forEach(hat -> hat.enabled = hat == m);
        var player = MinecraftClient.getInstance().player;
        if (m.enabled || player == null) return;
        if (m == Module.FLY) {
            boolean creative = player.isCreative() || player.isSpectator();
            player.getAbilities().allowFlying = creative;
            player.getAbilities().setFlySpeed(FLY_SPEEDS[0]);
            if (!creative) player.getAbilities().flying = false;
        }
        if (m == Module.FULL_BRIGHT) player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }

    private void tick(MinecraftClient mc) {
        if (mc.currentScreen instanceof TitleScreen) mc.setScreen(new MainMenu());
        var player = mc.player;
        if (player == null || mc.world == null) return;

        while (guiKey.wasPressed()) mc.setScreen(new ClickGui());
        // открываем после того, как закроется чат
        if (Commands.openHud && mc.currentScreen == null) {
            Commands.openHud = false;
            mc.setScreen(new HudEditor());
        }
        if (Commands.openGui && mc.currentScreen == null) {
            Commands.openGui = false;
            mc.setScreen(new ClickGui());
        }

        Commands.tickBinds(mc);
        utilities(mc, player);
        if (Module.AUTO_TOTEM.enabled) autoTotem(mc, player);
        auraTarget = null;
        if (Module.KILL_AURA.enabled && (mc.currentScreen == null
                || !Aura.noContainer && mc.currentScreen instanceof HandledScreen<?>)) killAura(mc, player);
        if (Module.AIM.enabled && auraTarget != null && mc.currentScreen == null) aim(player, auraTarget);
        if (Module.SPEED.enabled) speed(player);
        if (Module.FLY.enabled) {
            player.getAbilities().allowFlying = true;
            player.getAbilities().setFlySpeed(FLY_SPEEDS[Module.FLY.option]);
        }
        if (Module.NO_FALL.enabled && player.fallDistance > 2) {
            player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
        }
        if (Module.FULL_BRIGHT.enabled) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
        }
        if (Module.AUTO_SPRINT.enabled && player.input.movementForward > 0) player.setSprinting(true);
    }

    static LivingEntity auraTarget;
    private LivingEntity lockedTarget;
    private boolean wasJumping, eating;
    private int ticks, lastHit, lastTurn, orbit = 1;

    private void utilities(MinecraftClient mc, ClientPlayerEntity player) {
        ticks++;
        if (Module.AUTO_RESPAWN.enabled && mc.currentScreen instanceof DeathScreen) {
            player.requestRespawn();
            mc.setScreen(null);
        }
        if (Module.AUTO_LEAVE.enabled && player.isAlive() && player.getHealth() <= new int[] {4, 6, 10}[Module.AUTO_LEAVE.option]) {
            Module.AUTO_LEAVE.enabled = false;
            player.networkHandler.getConnection().disconnect(Text.literal("Auto Leave: мало здоровья"));
            return;
        }

        boolean jumping = mc.options.jumpKey.isPressed() && mc.currentScreen == null;
        if (Module.AIR_JUMP.enabled && jumping && !wasJumping && !player.isOnGround()) player.jump();
        wasJumping = jumping;
        if (Module.AUTO_JUMP.enabled && player.isOnGround() && player.input.movementForward > 0) player.jump();
        if (Module.NO_JUMP_DELAY.enabled) ((LivingEntityAccessor) player).frost$setJumpingCooldown(0);

        if (Module.ANTI_AFK.enabled && ticks % new int[] {600, 200, 60}[Module.ANTI_AFK.option] == 0) player.swingHand(Hand.MAIN_HAND);
        if (Module.AUTO_ARMOR.enabled && ticks % 10 == 0) autoArmor(mc, player);
        if (Module.AUTO_TOOL.enabled && mc.options.attackKey.isPressed()
                && mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var state = mc.world.getBlockState(hit.getBlockPos());
            int slot = player.getInventory().selectedSlot;
            float best = player.getInventory().getStack(slot).getMiningSpeedMultiplier(state);
            for (int i = 0; i < 9; i++) {
                float value = player.getInventory().getStack(i).getMiningSpeedMultiplier(state);
                if (value > best) {
                    best = value;
                    slot = i;
                }
            }
            player.getInventory().selectedSlot = slot;
        }
        autoEat(mc, player);
        Extra.tick(mc, player);
        Pvp.tick(mc, player);
        // при включённой ауре Trigger Bot не нужен
        if (Module.TRIGGER_BOT.enabled && !Module.KILL_AURA.enabled && mc.currentScreen == null) triggerBot(mc, player);
        Effects.tick(mc);
    }

    private void autoEat(MinecraftClient mc, ClientPlayerEntity player) {
        int slot = -1;
        if (Module.AUTO_GAPPLE.enabled && mc.currentScreen == null && player.getHealth() <= new int[] {6, 10, 14}[Module.AUTO_GAPPLE.option]) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = player.getInventory().getStack(i);
                if (stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
                    slot = i;
                    break;
                }
            }
        }
        if (slot < 0 && Module.AUTO_EAT.enabled && mc.currentScreen == null && player.getHungerManager().getFoodLevel() <= new int[] {6, 14, 19}[Module.AUTO_EAT.option]) {
            for (int i = 0; i < 9; i++) {
                if (player.getInventory().getStack(i).contains(DataComponentTypes.FOOD)) {
                    slot = i;
                    break;
                }
            }
        }
        if (slot >= 0) {
            player.getInventory().selectedSlot = slot;
            mc.options.useKey.setPressed(true);
            eating = true;
        } else if (eating) {
            mc.options.useKey.setPressed(false);
            eating = false;
        }
    }

    private void autoArmor(MinecraftClient mc, ClientPlayerEntity player) {
        if (mc.currentScreen != null || player.currentScreenHandler != player.playerScreenHandler) return;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            var equip = stack.get(DataComponentTypes.EQUIPPABLE);
            if (equip == null || stack.isOf(Items.ELYTRA)) continue;
            if (equip.slot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
            if (!player.getEquippedStack(equip.slot()).isEmpty()) continue;
            int slot = i < 9 ? i + 36 : i;
            mc.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, 0, SlotActionType.QUICK_MOVE, player);
            return;
        }
    }

    private LivingEntity findTarget(MinecraftClient mc, ClientPlayerEntity player, double range) {
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (e == player || !(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (!wanted(living) || !Aura.walls && !player.canSee(e)) continue;
            double distance = player.squaredDistanceTo(e);
            if (distance > range * range) continue;
            Vec3d to = living.getEyePos().subtract(player.getEyePos()).normalize();
            double angle = Math.toDegrees(Math.acos(MathHelper.clamp(to.dotProduct(player.getRotationVec(1f)), -1, 1)));
            double score = switch (Aura.priority) {
                case 1 -> living.getHealth();
                case 2 -> living.getArmor();
                case 3 -> angle;
                case 4 -> Math.sqrt(distance) / range + living.getHealth() / 20 + living.getArmor() / 20.0 + angle / 180;
                default -> distance;
            };
            if (score < best) {
                best = score;
                target = living;
            }
        }
        return target;
    }

    private static boolean wanted(LivingEntity e) {
        if (e.isInvisible() && !Aura.invisible) return false;
        if (e instanceof PlayerEntity p) {
            return Aura.players && (Aura.naked || p.getArmor() > 0) && !p.isSpectator() && !p.isCreative()
                    && (Aura.friends || !Commands.isFriend(p.getGameProfile().getName()));
        }
        if (e instanceof ArmorStandEntity) return Aura.stands;
        if (e instanceof Monster) return Aura.mobs;
        if (e instanceof MerchantEntity) return Aura.villagers;
        return e instanceof AnimalEntity && Aura.animals;
    }

    private void killAura(MinecraftClient mc, ClientPlayerEntity player) {
        // «Держать цель»: одна цель, пока она жива и в радиусе
        LivingEntity target = (Aura.focus != 0 || Aura.pull) && locked(mc, player) ? lockedTarget
                : findTarget(mc, player, Aura.range());
        lockedTarget = target;
        if (target == null) return;
        auraTarget = target;
        if (Aura.pull) pull(player, target);
        // цель дальше дистанции атаки только отмечается
        if (target.getBoundingBox().squaredMagnitude(player.getEyePos()) > Aura.reach * Aura.reach) return;
        if (Aura.noFood && player.isUsingItem() && !(Aura.unpress && player.isBlocking())) return;
        attack(mc, player, target);
    }

    private boolean locked(MinecraftClient mc, ClientPlayerEntity player) {
        LivingEntity t = lockedTarget;
        return t != null && t.isAlive() && !t.isRemoved() && t.getWorld() == mc.world && wanted(t)
                && (Aura.walls || player.canSee(t))
                && player.squaredDistanceTo(t) <= MathHelper.square(Aura.range() + (Aura.pull ? 3 : 0));
    }

    static float aimSpeed = 0.4f;

    // обычная наводка: камера видимо и плавно поворачивается на цель ауры
    private static void aim(ClientPlayerEntity player, LivingEntity target) {
        double y = Module.AIM.option == 0 ? target.getEyeY() : target.getY() + target.getHeight() / 2;
        double dx = target.getX() - player.getX(), dy = y - player.getEyeY(), dz = target.getZ() - player.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        // за тик поворот не больше чем на 3..45 градусов
        float step = 3f + aimSpeed * 42f;
        player.setYaw(player.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees(yaw - player.getYaw()), -step, step));
        player.setPitch(MathHelper.clamp(
                player.getPitch() + MathHelper.clamp(pitch - player.getPitch(), -step, step), -90f, 90f));
    }

    // кружит вокруг цели на расстоянии удара; присед отменяет
    private void pull(ClientPlayerEntity player, LivingEntity target) {
        double dx = target.getX() - player.getX(), dz = target.getZ() - player.getZ();
        double distance = Math.hypot(dx, dz);
        if (distance < 0.1 || player.isSneaking() || player.hasVehicle()) return;
        double ux = dx / distance, uz = dz / distance;
        // упёрся в стену: прыгаем и кружим в другую сторону
        if (player.horizontalCollision && ticks - lastTurn > 10) {
            lastTurn = ticks;
            orbit = -orbit;
            if (player.isOnGround()) player.jump();
        }
        double toward = MathHelper.clamp((distance - 2.2) * 0.35, -0.12, 0.2);
        double around = 0.14 * orbit;
        player.setVelocity(ux * toward - uz * around, player.getVelocity().y, uz * toward + ux * around);
    }

    private void triggerBot(MinecraftClient mc, ClientPlayerEntity player) {
        if (!(mc.targetedEntity instanceof LivingEntity target) || !target.isAlive() || player.isUsingItem()) return;
        if (target instanceof PlayerEntity p && Commands.isFriend(p.getGameProfile().getName())) return;
        if (!(target instanceof PlayerEntity) && !(target instanceof Monster)) return;
        attack(mc, player, target);
    }

    private void attack(MinecraftClient mc, ClientPlayerEntity player, LivingEntity target) {
        // щит сбивается топором сразу, крит и перезарядка для этого не нужны
        if (Module.SHIELD_BREAKER.enabled && target.isBlocking() && ticks - lastHit >= 10) {
            for (int i = 0; i < 9; i++) {
                if (!player.getInventory().getStack(i).isIn(ItemTags.AXES)) continue;
                player.getInventory().selectedSlot = i;
                hit(mc, player, target);
                return;
            }
        }
        if (!Aura.hitShield && Module.KILL_AURA.enabled && target.isBlocking()) return;
        if (Module.AUTO_SWAP.enabled) selectBestWeapon(player);
        float cooldown = player.getAttackCooldownProgress(0.5f);
        if (Module.KILL_AURA.enabled && Aura.oldPvp) {
            // как в 1.8: без перезарядки, 10 ударов в секунду
            if (ticks - lastHit < 2) return;
            cooldown = 1f;
        } else if (Module.KILL_AURA.enabled && Aura.tps
                && ticks - lastHit < player.getAttackCooldownProgressPerTick() * 20 / Tps.value) {
            return;
        }

        // криты: в падении, не в воде, не на лестнице и не в полёте
        boolean canCrit = !player.isTouchingWater() && !player.isClimbing() && !player.hasVehicle()
                && !player.getAbilities().flying && !player.hasStatusEffect(StatusEffects.BLINDNESS);
        // «только в прыжке»: на земле не бьёт; при авто-прыжке ниже сначала подпрыгнет
        if (Aura.onlyJump && Module.KILL_AURA.enabled && player.isOnGround() && Aura.crits != 2) return;
        if (Aura.crits == 0) {
            if (cooldown < 0.95f) return;
            hit(mc, player, target);
            return;
        }
        if (!canCrit || Aura.crits == 3 && !mc.options.jumpKey.isPressed()) return;
        if (player.isOnGround()) {
            // прыгаем заранее, чтобы перезарядка успела к моменту падения
            if (Aura.crits == 2 && cooldown >= 0.55f) player.jump();
            return;
        }
        if (player.fallDistance <= 0 || cooldown < 0.93f) return;

        // со спринтом сервер не засчитывает крит
        boolean resume = player.isSprinting();
        if (resume) sprint(player, false);
        hit(mc, player, target);
        if (resume) sprint(player, true);
    }

    private void hit(MinecraftClient mc, ClientPlayerEntity player, LivingEntity target) {
        lastHit = ticks;
        if (Aura.unpress && player.isBlocking()) mc.interactionManager.stopUsingItem(player);
        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
    }

    private static void sprint(ClientPlayerEntity player, boolean on) {
        player.setSprinting(on);
        player.networkHandler.sendPacket(new ClientCommandC2SPacket(player,
                on ? ClientCommandC2SPacket.Mode.START_SPRINTING : ClientCommandC2SPacket.Mode.STOP_SPRINTING));
    }

    private void selectBestWeapon(ClientPlayerEntity player) {
        int bestSlot = -1;
        double bestDamage = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isIn(ItemTags.SWORDS) && !stack.isIn(ItemTags.AXES)) continue;
            var component = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
            if (component == null) continue;
            double damage = 0;
            for (var entry : component.modifiers()) {
                if (entry.attribute().equals(EntityAttributes.ATTACK_DAMAGE)) damage += entry.modifier().value();
            }
            if (damage > bestDamage) {
                bestDamage = damage;
                bestSlot = i;
            }
        }
        if (bestSlot >= 0) player.getInventory().selectedSlot = bestSlot;
    }

    private void autoTotem(MinecraftClient mc, ClientPlayerEntity player) {
        if (player.currentScreenHandler != player.playerScreenHandler) return;
        if (!player.playerScreenHandler.getCursorStack().isEmpty()) return;
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) || !Totem.needed(mc, player)) return;
        for (int i = 0; i < 36; i++) {
            if (!player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
            int slot = i < 9 ? i + 36 : i;
            mc.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, player);
            return;
        }
    }

    private void speed(ClientPlayerEntity player) {
        float forward = player.input.movementForward;
        float side = player.input.movementSideways;
        if (!player.isOnGround() || (forward == 0 && side == 0)) return;
        double yaw = Math.toRadians(player.getYaw());
        double x = side * Math.cos(yaw) - forward * Math.sin(yaw);
        double z = forward * Math.cos(yaw) + side * Math.sin(yaw);
        Vec3d dir = new Vec3d(x, 0, z).normalize().multiply(SPEEDS[Module.SPEED.option]);
        player.setVelocity(dir.x, player.getVelocity().y, dir.z);
    }
}
