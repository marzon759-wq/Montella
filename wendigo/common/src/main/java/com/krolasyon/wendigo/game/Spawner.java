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
        Gore.tick();
        ServerLevel l = server.getLevel(Level.OVERWORLD);
        if (l == null || l.getGameTime() % 100 != 0) return;
        if (Settings.spawnRate <= 0 || l.getDifficulty() == Difficulty.PEACEFUL) return;
        boolean night = Senses.night(l) || (Settings.daytime && l.isRaining());
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            boolean cold = Senses.cold(l, p.blockPosition());
            if (!night || !cold) { EXPOSED.merge(p.getUUID(), -100, (a, b) -> Math.max(0, a + b)); continue; }
            int exp = EXPOSED.merge(p.getUUID(), 100, Integer::sum);
            if (exp > 600) omen(l, p, false);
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

    /** game time before which this player will not come across another carcass */
    private static final Map<UUID, Long> OMEN = new HashMap<>();
    private static final String[] CARCASS = {"minecraft:cow", "minecraft:sheep", "minecraft:pig", "minecraft:fox", "minecraft:rabbit",
            "minecraft:wolf", "minecraft:goat", "minecraft:cow", "minecraft:sheep", "minecraft:villager"};

    /**
     * Something it killed earlier, left in the snow ahead of you: a carcass torn open, the blood dragged off into the
     * trees. Whether or not it is anywhere near. Sometimes you hear the last of it being torn.
     */
    public static boolean omen(ServerLevel l, ServerPlayer p, boolean force) {
        if (!force) {
            if (!Settings.omens || Settings.spawnRate <= 0) return false;
            if (l.getGameTime() < OMEN.getOrDefault(p.getUUID(), 0L)) return false;
            if (l.random.nextFloat() > 0.012f * Settings.spawnRate) return false;
            if (!l.getEntitiesOfClass(com.krolasyon.wendigo.entity.CorpseEntity.class, p.getBoundingBox().inflate(48)).isEmpty()) return false;
        }
        Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
        for (int tries = 0; tries < 20; tries++) {
            // ahead of them, a little off the way they are going: they will walk into it
            double a = Math.atan2(look.z, look.x) + (l.random.nextDouble() - 0.5) * (force ? 0.6 : 1.6);
            double r = force ? 7 + l.random.nextDouble() * 3 : 18 + l.random.nextDouble() * 14;
            double x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r;
            if (!l.hasChunkAt(BlockPos.containing(x, 64, z))) continue;
            BlockPos g = Senses.ground(l, x, z);
            if (!l.getBlockState(g.below()).isSolid() || Math.abs(g.getY() - p.getY()) > 8 || Senses.light(l, g) > 7) continue;
            Vec3 at = Vec3.atBottomCenterOf(g);
            String kind = CARCASS[l.random.nextInt(CARCASS.length)];
            // some nights it is not lying on the ground: it is hung up in the trees
            if (Settings.signs && !kind.equals("minecraft:villager") && (force ? hangNext : l.random.nextInt(3) == 0)) {
                BlockPos branch = branch(l, g, 5);
                if (branch != null) {
                    int len = Math.min(3, branch.getY() - Senses.ground(l, branch.getX() + 0.5, branch.getZ() + 0.5).getY() - 3);
                    if (com.krolasyon.wendigo.entity.CorpseEntity.hung(l, branch, len, kind, 0.3f + l.random.nextFloat() * 0.3f, l.random.nextFloat() * 360) == null) return false;
                    if (l.random.nextInt(2) == 0)
                        l.playSound(null, at.x, at.y + 3, at.z, net.minecraft.sounds.SoundEvents.WOOD_STEP, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 0.5f);
                    OMEN.put(p.getUUID(), l.getGameTime() + 20L * 60 * 6);
                    hangNext = false;
                    return true;
                }
            }
            var c = com.krolasyon.wendigo.entity.CorpseEntity.left(l, at, kind, 0.5f + l.random.nextFloat() * 0.45f, l.random.nextFloat() * 360);
            if (c == null) return false;
            double b = l.random.nextDouble() * Math.PI * 2;
            Gore.trail(l, at, at.add(Math.cos(b) * 9, 0, Math.sin(b) * 9));
            if (l.random.nextInt(3) == 0)
                l.playSound(null, at.x, at.y, at.z, com.krolasyon.wendigo.registry.ModSounds.get("tear"), net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, 0.8f);
            OMEN.put(p.getUUID(), l.getGameTime() + 20L * 60 * 6);
            return true;
        }
        return false;
    }

    /** (testing) the next forced omen is hung in a tree */
    public static boolean hangNext;

    /**
     * A branch to hang something from near c: the underside of leaves or a log with open air under it, four to six
     * blocks above the snow, close to a trunk; nearest first. Null if there are no trees.
     */
    public static BlockPos branch(ServerLevel l, BlockPos c, int r) {
        BlockPos best = null;
        double bd = 1e9;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockPos g = Senses.ground(l, c.getX() + x + 0.5, c.getZ() + z + 0.5);
            if (!l.getBlockState(g.below()).isSolid() || Math.abs(g.getY() - c.getY()) > 4) continue;
            for (int y = 1; y <= 6; y++) {
                BlockPos q = g.above(y);
                var s = l.getBlockState(q);
                if (s.isAir()) continue;
                if (y >= 4 && (s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(net.minecraft.tags.BlockTags.LOGS))
                        && Senses.trunkNear(l, g, 2) != null) {
                    double d = x * x + z * z;
                    if (d < bd) { bd = d; best = q; }
                }
                break;
            }
        }
        return best;
    }

    public static void forget() { QUIET.clear(); EXPOSED.clear(); OMEN.clear(); }
}
