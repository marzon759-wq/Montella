package com.krolasyon.bloodsea2.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A ship's flare from the Margaret's locker. Pull it and it burns red-white in your hand for fifteen seconds: the
 * Tide Mother goes down, the Drowned will not come near it. There are never enough of them.
 */
public class FlareItem extends Item {
    static final int BURN = 300;
    private static final Map<UUID, Long> BURNING = new HashMap<>();

    public FlareItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack it = p.getItemInHand(hand);
        if (!level.isClientSide && p instanceof ServerPlayer sp) {
            if (BURNING.getOrDefault(p.getUUID(), 0L) > level.getGameTime()) return InteractionResultHolder.fail(it);
            BURNING.put(p.getUUID(), level.getGameTime() + BURN);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), com.krolasyon.bloodsea2.registry.ModSounds.get("flare"), SoundSource.PLAYERS, 1.5f, 1f);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 0.8f);
            if (!p.getAbilities().instabuild) it.shrink(1);
            com.krolasyon.bloodsea2.game.Creatures.flare(sp);
            com.krolasyon.bloodsea2.net.Net.toPlayer(sp, com.krolasyon.bloodsea2.net.Msg.of("flare").i("ticks", BURN));
        }
        return InteractionResultHolder.sidedSuccess(it, level.isClientSide);
    }

    /** every tick: the flares that are burning throw sparks and light */
    public static void tick(ServerLevel l) {
        long now = l.getGameTime();
        BURNING.entrySet().removeIf(e -> e.getValue() < now);
        for (var e : BURNING.entrySet()) {
            if (!(l.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)) continue;
            Vec3 h = p.getEyePosition().add(p.getViewVector(1f).scale(0.6)).add(0, -0.4, 0);
            l.sendParticles(ParticleTypes.FLAME, h.x, h.y + 0.3, h.z, 3, 0.05, 0.1, 0.05, 0.02);
            if (now % 2 == 0) l.sendParticles(ParticleTypes.LAVA, h.x, h.y + 0.3, h.z, 1, 0.05, 0.05, 0.05, 0);
            if (now % 4 == 0) l.sendParticles(ParticleTypes.LARGE_SMOKE, h.x, h.y + 0.6, h.z, 1, 0.05, 0.05, 0.05, 0.01);
            if (now % 20 == 0) com.krolasyon.bloodsea2.game.Creatures.flare(p);
        }
    }

    public static boolean burningNear(ServerLevel l, Vec3 at, double r) {
        long now = l.getGameTime();
        for (var e : BURNING.entrySet()) {
            if (e.getValue() < now) continue;
            Player p = l.getPlayerByUUID(e.getKey());
            if (p != null && p.position().distanceTo(at) < r) return true;
        }
        return false;
    }
}
