package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Where it comes from: at night, in the cold, out of sight. One for a group of players; it does not come every night
 * and it does not come at once: the longer you stay out in the snow after dark, the likelier.
 */
public final class Spawner {
    private Spawner() {}

    /** game time before which this player will not draw a new one (after one leaves or dies) */
    private static final Map<UUID, Long> QUIET = new HashMap<>();
    /** ticks each player has spent out in the cold at night */
    private static final Map<UUID, Integer> EXPOSED = new HashMap<>();

    public static void tick(MinecraftServer server) {
        ServerLevel l = server.getLevel(Level.OVERWORLD);
        if (l == null || l.getGameTime() % 100 != 0) return;
        if (Settings.spawnRate <= 0 || l.getDifficulty() == Difficulty.PEACEFUL) return;
        boolean night = Senses.night(l) || (Settings.daytime && l.isRaining());
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            boolean cold = Senses.cold(l, p.blockPosition());
            if (!night || !cold) { EXPOSED.merge(p.getUUID(), -100, (a, b) -> Math.max(0, a + b)); continue; }
            int exp = EXPOSED.merge(p.getUUID(), 100, Integer::sum);
            if (l.getGameTime() < QUIET.getOrDefault(p.getUUID(), 0L)) continue;
            if (!l.getEntitiesOfClass(WendigoEntity.class, new AABB(p.blockPosition()).inflate(192)).isEmpty()) continue;
            // a minute of night in the cold first, then a chance every five seconds that grows with the exposure
            if (exp < 1200) continue;
            float chance = 0.02f * Settings.spawnRate * Math.min(3f, exp / 2400f);
            if (l.random.nextFloat() > chance) continue;
            if (spawnNear(l, p, 44, 70) != null) QUIET.put(p.getUUID(), l.getGameTime() + 20L * 60 * (4 - Settings.spawnRate) * 2);
        }
    }

    /** put one down out of sight between rMin and rMax from p, behind them if it can */
    public static WendigoEntity spawnNear(ServerLevel l, ServerPlayer p, double rMin, double rMax) {
        Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
        for (int tries = 0; tries < 24; tries++) {
            double a = Math.atan2(-look.z, -look.x) + (l.random.nextDouble() - 0.5) * (tries < 12 ? 2.2 : 6.2);
            double r = rMin + l.random.nextDouble() * (rMax - rMin);
            double x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r;
            if (!l.hasChunkAt(BlockPos.containing(x, 64, z))) continue;
            BlockPos g = Senses.ground(l, x, z);
            if (!l.getBlockState(g.below()).isSolid() || !l.getBlockState(g).isAir() || !l.getBlockState(g.above(3)).isAir()) continue;
            if (Math.abs(g.getY() - p.getY()) > 20 || Senses.light(l, g) > 7) continue;
            Vec3 at = Vec3.atBottomCenterOf(g);
            boolean visible = false;
            for (ServerPlayer o : l.players()) if (o.distanceToSqr(at) < 120 * 120 && Senses.inSight(o, at.add(0, 2.5, 0)) && o.getViewVector(1f).dot(at.subtract(o.position()).normalize()) > 0.3) visible = true;
            if (visible) continue;
            WendigoEntity w = ModEntities.WENDIGO.get().create(l);
            if (w == null) return null;
            w.moveTo(at.x, at.y, at.z, l.random.nextFloat() * 360f, 0);
            l.addFreshEntity(w);
            w.emerge();
            return w;
        }
        return null;
    }

    public static void forget() { QUIET.clear(); EXPOSED.clear(); }
}
