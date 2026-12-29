package dev.rev.denji;

import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;

final class TargetLock {
    private static final Minecraft MC = Minecraft.getInstance();
    static KeyMapping key;
    private static int id = -1;
    private static int lost;
    private static UUID uuid;
    private static Object world;
    private static boolean waiting;

    TargetLock() {
    }

    static void register(RegisterKeyMappingsEvent var0) {
        key = new KeyMapping("key.denji.lock", 86, "key.categories.denji");
        var0.register(key);
    }

    static int targetId() {
        return id;
    }

    static void clear() {
        id = -1;
        uuid = null;
        world = null;
        lost = 0;
        waiting = false;
    }

    static LivingEntity get() {
        return id >= 0
                && MC.level != null
                && world == MC.level
                && MC.level.getEntity(id) instanceof LivingEntity var0
                && var0.isAlive()
                && !var0.isRemoved()
                && var0.getUUID().equals(uuid)
            ? var0
            : null;
    }

    static void confirm(int var0) {
        clear();
        if (var0 >= 0 && MC.level != null && MC.level.getEntity(var0) instanceof LivingEntity var1) {
            id = var0;
            uuid = var1.getUUID();
            world = MC.level;
        }
    }

    private static void send(int var0) {
        if (var0 < 0) {
            clear();
        } else {
            waiting = true;
        }

        Denji.NET.sendToServer(new Denji.Focus(var0));
    }

    private static boolean opponent(Player var0, LivingEntity var1) {
        return !Shade.friendly(var0, var1)
            && var1 != var0
            && var1.isAlive()
            && !var1.isRemoved()
            && !var1.isSpectator()
            && !var1.isInvisibleTo(var0)
            && !(var1 instanceof Ally)
            && !(var1 instanceof ArmorStand)
            && (!(var1 instanceof TamableAnimal var3) || !var3.isTame())
            && (!(var1 instanceof Player var2) || !var2.isCreative() && var0.canHarmPlayer(var2))
            && !var0.isAlliedTo(var1);
    }

    private static Vec3 center(LivingEntity var0) {
        return var0.position().add(0.0, (double)var0.getBbHeight() * 0.61, 0.0);
    }

    static void toggle() {
        LocalPlayer var0 = MC.player;
        if (var0 != null && MC.level != null && !waiting) {
            boolean var1 = MC.options.keyShift.isDown();
            if (id >= 0 && !var1) {
                send(-1);
            } else {
                double var2 = Double.NEGATIVE_INFINITY;
                int var4 = -1;
                Vec3 var5 = var0.getEyePosition();
                Vec3 var6 = var0.getLookAngle();

                for (LivingEntity var8 : MC.level.getEntitiesOfClass(LivingEntity.class, var0.getBoundingBox().inflate(24.0))) {
                    if (opponent(var0, var8) && var8.getId() != id && !(var8.distanceToSqr(var0) > 576.0)) {
                        Vec3 var9 = center(var8).subtract(var5);
                        double var10 = var9.normalize().dot(var6);
                        if ((!(var10 < (var1 ? -0.45 : 0.32)) || !(var9.lengthSqr() > 6.25)) && var0.hasLineOfSight(var8)) {
                            double var12 = var10 * 2.8
                                - var9.length() * 0.036
                                + (!(var8 instanceof Rival) && !(var8 instanceof Player) && !(var8 instanceof Enemy) ? 0.0 : 0.46);
                            if (MC.crosshairPickEntity == var8) {
                                var12 += 6.0;
                            }

                            if (var12 > var2) {
                                var4 = var8.getId();
                                var2 = var12;
                            }
                        }
                    }
                }

                if (var4 >= 0) {
                    send(var4);
                } else {
                    var0.displayClientMessage(Component.translatable("denji.no_lock"), true);
                }
            }
        }
    }

    private static void face(LocalPlayer var1, LivingEntity var2) {
        Vec3 var3 = center(var2).subtract(var1.getEyePosition());
        double var4 = var3.horizontalDistance();
        if (!(var4 < 0.18)) {
            float var6 = (float)Math.toDegrees(Math.atan2(-var3.x, var3.z));
            float var7 = (float)(-Math.toDegrees(Math.atan2(var3.y, Math.max(0.91, var4))));
            float var8 = Mth.wrapDegrees(var6 - var1.getYRot());
            float var9 = var1.getYRot() + Mth.clamp(var8 * (Math.abs(var8) < 1.2F ? 1.0F : 0.63F), -32.0F, 32.0F);
            var1.setYRot(var9);
            var1.setYHeadRot(var9);
            var1.setXRot(Mth.clamp(var1.getXRot() + Mth.clamp((var7 - var1.getXRot()) * 0.56F, -18.0F, 18.0F), -78.0F, 77.0F));
        }
    }

    static LivingEntity watched() {
        LivingEntity e = get();
        if (e == null && MC.level != null) {
            Client.View v = Client.local();
            return v != null
                    && v.packet().move() == Denji.Move.EXECUTION
                    && v.raw(0.0F) < (float)(Finale.end(v.packet().form()) + 6)
                    && v.packet().target() >= 0
                    && MC.level.getEntity(v.packet().target()) instanceof LivingEntity f
                    && f != MC.player
                    && f.isAlive()
                ? f
                : null;
        } else {
            return e;
        }
    }

    static void follow(Client.View v) {
        LocalPlayer p = MC.player;
        if (v != null && p != null && id < 0 && MC.screen == null && Cinema.mine() == null && MC.getCameraEntity() == p) {
            Denji.State s;
            boolean var10000;
            label39: {
                label38: {
                    s = v.packet();
                    if (s.target() >= 0) {
                        switch (s.move()) {
                            case EXECUTION:
                                if (!Kata.is(s.form()) && v.raw(0.0F) < (float)(Finale.end(s.form()) + 1)) {
                                    break label38;
                                }
                                break;
                            case DASH:
                            case SLASH3:
                            case SLASH4:
                            case COUNTER:
                                if (v.raw(0.0F) < 9.0F) {
                                    break label38;
                                }
                        }
                    }

                    var10000 = false;
                    break label39;
                }

                var10000 = true;
            }

            boolean now = var10000;
            if (now && MC.level.getEntity(s.target()) instanceof LivingEntity e && e != p && e.isAlive()) {
                face(p, e);
            }
        }
    }

    static void tick(boolean var0) {
        LocalPlayer var1 = MC.player;
        if (var1 != null && var1.isAlive() && !var1.isSpectator() && var0) {
            if (MC.screen == null && key != null) {
                while (key.consumeClick()) {
                    toggle();
                }
            }

            if (id >= 0) {
                LivingEntity var2 = get();
                if (var2 == null || !opponent(var1, var2) || var1.distanceToSqr(var2) > 1024.0) {
                    send(-1);
                } else if (!var1.hasLineOfSight(var2)) {
                    if (++lost > 10) {
                        send(-1);
                    }
                } else {
                    lost = 0;
                    if (MC.screen == null && Cinema.mine() == null && !var1.isSleeping() && MC.getCameraEntity() == var1) {
                        face(var1, var2);
                    }
                }
            }
        } else {
            clear();
            if (key != null) {
                while (key.consumeClick()) {
                }
            }
        }
    }

    static void hud(GuiGraphics var0, int var1, int var2) {
        LivingEntity var3 = get();
        if (var3 != null && MC.player != null) {
            int var4 = lost > 0 ? -17049 : -9109536;
            int var5 = var1 / 2;
            int var6 = var2 / 2;
            int markX = Cinema.shouldering() ? Math.round(Cinema.markX * (float)var1) : var5;
            int markY = Cinema.shouldering() ? Math.round(Cinema.markY * (float)var2) : var6;
            int var7 = Math.min(104, Math.max(68, var1 - 298));
            int var8 = var5 - var7 / 2;
            int var9 = var1 < 380 ? 42 : 8;
            Font var10 = MC.font;
            String var11 = " " + Math.round(var3.distanceTo(MC.player)) + " m";
            String var12 = var10.plainSubstrByWidth(var3.getName().getString(), var7 - 9 - var10.width(var11));
            var0.fill(var8 - 2, var9 - 2, var8 + var7 + 2, var9 + 15, -754511845);
            var0.drawString(var10, var12, var8 + 2, var9, -723203, false);
            var0.drawString(var10, var11, var8 + var7 - 2 - var10.width(var11), var9, var4, false);
            var0.fill(var8, var9 + 11, var8 + var7, var9 + 14, -14076602);
            var0.fill(
                var8,
                var9 + 11,
                var8 + Mth.ceil((float)var7 * Mth.clamp(var3.getHealth() / Math.max(1.0F, var3.getMaxHealth()), 0.0F, 1.0F)),
                var9 + 14,
                var4
            );
            if (lost == 0 && (!Cinema.shouldering() || Cinema.marked)) {
                for (int var16 : new int[]{-1, 1}) {
                    for (int var17 = 0; var17 < 5; var17++) {
                        int var18 = markX + var16 * (12 + var17);
                        var0.fill(var18, markY - var17, var18 + 2, markY - var17 + 2, var4);
                        var0.fill(var18, markY + var17, var18 + 2, markY + var17 + 2, var4);
                    }
                }
            }
        }
    }
}
