package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.item.LauncherItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
    modid = "librabeyblade"
)
public final class Duel23 {
    static final String SCORE = "LibraTotal23";
    static final String LAST = "LibraLast23";
    static final String P = "PlayerPersisted";

    public static double floor(BeybladeEntity var0, double var1, double var3, double var5) {
        if (var0.outZone() == 0 && var0.getState() != 2) {
            StadiumEntity var7 = StadiumEntity.near(var0);
            if (var7 == null) {
                return Double.NEGATIVE_INFINITY;
            } else {
                double var8 = Math.hypot(var1 - var7.getX(), var5 - var7.getZ());
                return !(var8 > 13.39) && !(var3 < var7.getY() - 1.5) ? var7.getY() + StadiumEntity.surface(var8) + 0.032 : Double.NEGATIVE_INFINITY;
            }
        } else {
            return Double.NEGATIVE_INFINITY;
        }
    }

    public static void correct(BeybladeEntity var0) {
        if (!var0.level().isClientSide()) {
            double var1 = var0.getX();
            double var3 = var0.getY();
            double var5 = var0.getZ();
            double var7 = floor(var0, var1, var3, var5);
            if (var7 > var3) {
                var0.setPos(var1, var7, var5);
            }
        }
    }

    public static void result(BeybladeEntity var0, BeybladeEntity var1, float var2, float var3) {
        float var4 = var3 - var1.getSpin() - (var2 - var0.getSpin());
        if (var4 > 1.0E-4F) {
            award(var0, var1, 10);
        } else if (var4 < -1.0E-4F) {
            award(var1, var0, 10);
        }
    }

    public static void award(BeybladeEntity var0, BeybladeEntity var1, int var2) {
        Player var3 = var0.getOwner();
        if (var3 != null && var3 != var1.getOwner() && !var3.level().isClientSide()) {
            CompoundTag var4 = var3.getPersistentData();
            CompoundTag var5 = var4.getCompound("PlayerPersisted");
            int var6 = (int)Math.min(2147483647L, (long)var5.getInt("LibraTotal23") + (long)var2);
            var5.putInt("LibraTotal23", var6);
            var5.putInt("LibraLast23", var2);
            var4.put("PlayerPersisted", var5);
            sync(var3.getMainHandItem(), var5);
            sync(var3.getOffhandItem(), var5);
        }
    }

    public static void shot(BeybladeEntity var0, ItemStack var1, Level var2) {
        if (var0 != null) {
            V.editTag(var1, var1x -> var1x.putInt("Rip24", (int)var2.getGameTime() + 1));
        }
    }

    static void sync(ItemStack var0, CompoundTag var1) {
        if (var0.getItem() instanceof LauncherItem) {
            CompoundTag var2 = V.tag(var0);
            int var3 = var1.getInt("LibraTotal23");
            int var4 = var1.getInt("LibraLast23");
            if (var2 == null ? var3 != 0 : var2.getInt("LibraTotal23") != var3 || var2.getInt("LibraLast23") != var4) {
                V.editTag(var0, var2x -> {
                    var2x.putInt("LibraTotal23", var3);
                    var2x.putInt("LibraLast23", var4);
                });
            }
        }
    }

    @SubscribeEvent
    public static void update(PlayerTickEvent var0) {
        Player var1 = var0.player;
        if (var0.phase == Phase.END && !var1.level().isClientSide()) {
            ItemStack var2 = var1.getMainHandItem();
            ItemStack var3 = var1.getOffhandItem();
            if (var2.getItem() instanceof LauncherItem || var3.getItem() instanceof LauncherItem) {
                CompoundTag var4 = var1.getPersistentData().getCompound("PlayerPersisted");
                sync(var2, var4);
                sync(var3, var4);
            }
        }
    }
}
