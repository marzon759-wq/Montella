package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.story.Story;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.SeaShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.*;

/**
 * Development only: can a player on foot actually get to everything? A walk over the generated blocks (step up one,
 * drop three, two blocks of headroom, ladders climbable) from each island's middle to its oil cans, its lighthouse's
 * lamp, and on Wreck Isle the radio.
 */
public final class Reach {
    private Reach() {}

    static boolean solid(ServerLevel l, BlockPos p) {
        var s = l.getBlockState(p);
        return !s.getCollisionShape(l, p).isEmpty() && s.getBlock() != com.krolasyon.bloodsea2.registry.ModBlocks.BLOOD.get();
    }

    static boolean free(ServerLevel l, BlockPos p) { return !solid(l, p); }

    static boolean ladder(ServerLevel l, BlockPos p) { return l.getBlockState(p).is(net.minecraft.tags.BlockTags.CLIMBABLE); }

    /** feet at p: room for a body, and something to stand on (or a ladder, or blood to wade in) */
    static boolean stand(ServerLevel l, BlockPos p) {
        if (!free(l, p) || !free(l, p.above())) return false;
        return solid(l, p.below()) || ladder(l, p) || l.getBlockState(p).getBlock() == com.krolasyon.bloodsea2.registry.ModBlocks.BLOOD.get();
    }

    static Set<BlockPos> walk(ServerLevel l, BlockPos start, int radius, int limit) {
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> q = new ArrayDeque<>();
        BlockPos s0 = start;
        for (int dy = 0; dy < 30 && !stand(l, s0); dy++) s0 = s0.above();
        q.add(s0);
        seen.add(s0);
        while (!q.isEmpty() && seen.size() < limit) {
            BlockPos p = q.poll();
            List<BlockPos> next = new ArrayList<>();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos h = p.relative(d);
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos c = h.above(dy);
                    if (dy == 1 && (!free(l, p.above(2)))) continue;   // a step up needs headroom where you are
                    if (stand(l, c)) { next.add(c); break; }
                    if (dy <= 0 && !free(l, c)) break;
                }
            }
            if (ladder(l, p) || ladder(l, p.above())) next.add(p.above());
            for (BlockPos c : next) {
                if (Math.abs(c.getX() - start.getX()) > radius || Math.abs(c.getZ() - start.getZ()) > radius) continue;
                if (seen.add(c)) q.add(c);
            }
        }
        return seen;
    }

    static boolean touches(Set<BlockPos> walked, BlockPos target) {
        for (BlockPos p : walked) {
            double dx = p.getX() + 0.5 - (target.getX() + 0.5), dz = p.getZ() + 0.5 - (target.getZ() + 0.5), dy = p.getY() + 1.6 - (target.getY() + 0.5);
            if (dx * dx + dy * dy + dz * dz < 4.0 * 4.0) return true;
        }
        return false;
    }

    public static void run(MinecraftServer s) {
        ServerLevel l = Story.sea(s);
        int bad = 0;
        for (Regions.Isle i : Regions.ISLES) {
            String k = Regions.key(i.region());
            for (int cx = (i.x() - 90) >> 4; cx <= (i.x() + 90) >> 4; cx++) for (int cz = (i.z() - 90) >> 4; cz <= (i.z() + 90) >> 4; cz++) l.getChunk(cx, cz);
            int sx = i == Regions.REEF ? i.x() + 14 : i.x();
            BlockPos mid = new BlockPos(sx, SeaShape.groundAt(sx, i.z()) + 1, i.z());
            Set<BlockPos> w = walk(l, mid, i == Regions.REEF ? 30 : 90, 400000);
            BloodSea2.LOG.info("[REACH] {}: {} places to stand from the middle", k, w.size());
            for (SeaShape.Oil o : SeaShape.OIL) {
                if (!o.isle().equals(k)) continue;
                BlockPos c = SeaShape.oilPos(o);
                boolean can = l.getBlockState(c).getBlock() == com.krolasyon.bloodsea2.registry.ModBlocks.OIL_CAN.get();
                Set<BlockPos> w2 = w;
                if (i == Regions.REEF) w2 = walk(l, new BlockPos(o.x(), c.getY(), o.z()).above(), 20, 20000);   // islets: you land by raft
                boolean ok = can && touches(w2, c);
                if (!ok) bad++;
                BloodSea2.LOG.info("[REACH] oil {} at {}: block={} reachable={}", k, c, can, ok);
            }
            BlockPos lamp = SeaShape.lampPos(i);
            boolean lampOk = touches(w, lamp);
            if (!lampOk) bad++;
            BloodSea2.LOG.info("[REACH] lamp {} at {}: reachable={} (block {})", k, lamp, lampOk, l.getBlockState(lamp).getBlock());
            if (i == Regions.WRECK) {
                boolean r = touches(w, SeaShape.radioPos());
                if (!r) bad++;
                BloodSea2.LOG.info("[REACH] radio at {}: reachable={}", SeaShape.radioPos(), r);
            }
        }
        BloodSea2.LOG.info("[REACH] done: {} problems", bad);
    }
}
