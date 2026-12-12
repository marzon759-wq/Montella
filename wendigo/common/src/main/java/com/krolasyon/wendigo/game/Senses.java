package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.compat.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** What the Wendigo can tell about the world: who is looking at it, where the fire is, where the trees are. */
public final class Senses {
    private Senses() {}

    /** p is looking at e, with nothing in the way; any part of it in view counts */
    public static boolean seenBy(Player p, LivingEntity e) {
        if (p.isSpectator() || !p.isAlive()) return false;
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1f);
        for (double h : new double[]{0.4, 1.7, 3.1}) {
            Vec3 to = e.position().add(0, h, 0).subtract(eye);
            double d = to.length();
            if (d < 0.01) return true;
            if (look.dot(to.scale(1 / d)) > (d < 8 ? 0.45 : 0.72) && clear(p.level(), eye, e.position().add(0, h, 0), p)) return true;
        }
        return false;
    }

    /** glass of any kind: blocks, panes, stained or tinted - a window */
    public static boolean isGlass(BlockState s) {
        return !s.isAir() && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("glass");
    }

    /** nothing but air and glass between a and b: what can be seen through a window */
    public static boolean clearThroughGlass(Level l, Vec3 a, Vec3 b) {
        double len = a.distanceTo(b);
        int n = (int) (len * 6) + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 1; i < n; i++) {
            Vec3 q = a.lerp(b, i / (double) n);
            m.set(Mth.floor(q.x), Mth.floor(q.y), Mth.floor(q.z));
            BlockState s = l.getBlockState(m);
            if (s.isAir() || isGlass(s)) continue;
            var shape = s.getCollisionShape(l, m);
            if (shape.isEmpty()) continue;
            for (var box : shape.toAabbs()) if (box.move(m).contains(q)) return false;
        }
        return true;
    }

    /** p is looking at the point `at`, through a window if need be */
    public static boolean looksAt(Player p, Vec3 at, double cone) {
        Vec3 eye = p.getEyePosition();
        Vec3 to = at.subtract(eye);
        double d = to.length();
        return d < 0.01 || (p.getViewVector(1f).dot(to.scale(1 / d)) > cone && clearThroughGlass(p.level(), eye, at));
    }

    /** no player within r could see the point `at` (at head height of something tall) if they looked */
    public static boolean nobodySees(ServerLevel l, Vec3 at, double r) {
        for (ServerPlayer o : playersNear(l, at, r)) {
            Vec3 eye = o.getEyePosition();
            for (double h : new double[]{0.5, 2.5}) {
                Vec3 q = at.add(0, h, 0);
                Vec3 to = q.subtract(eye);
                double d = to.length();
                if (d < 1 || (o.getViewVector(1f).dot(to.scale(1 / d)) > 0.25 && clearThroughGlass(l, eye, q))) return false;
            }
        }
        return true;
    }

    /** nothing solid between a and b */
    public static boolean clear(Level l, Vec3 a, Vec3 b, Entity who) {
        return l.clip(new ClipContext(a, b, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
    }

    /** could p see this spot if they turned round (only walls and trunks hide it) */
    public static boolean inSight(Player p, Vec3 at) {
        return clear(p.level(), p.getEyePosition(), at, p);
    }

    public static boolean isFire(BlockState s) {
        return s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK)
                || ((s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE)) && s.getValue(CampfireBlock.LIT));
    }

    /** a fire burns within r blocks of pos (it does not go near fire) */
    public static boolean fireNear(Level l, BlockPos pos, int r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = -2; y <= 2; y++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            m.set(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
            if (isFire(l.getBlockState(m))) return true;
        }
        return false;
    }

    /** something burning in a hand: a torch, a lantern, a lighter */
    public static boolean holdsFire(Player p) {
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if (s.is(Items.TORCH) || s.is(Items.SOUL_TORCH) || s.is(Items.LANTERN) || s.is(Items.SOUL_LANTERN) || s.is(Items.FLINT_AND_STEEL)
                    || s.is(Items.FIRE_CHARGE) || s.is(Items.CAMPFIRE) || s.is(Items.LAVA_BUCKET)) return true;
        }
        return p.isOnFire();
    }

    public static int light(Level l, BlockPos p) { return l.getBrightness(LightLayer.BLOCK, p); }

    /** cold enough for it: snowy and taiga biomes */
    public static boolean cold(Level l, BlockPos p) {
        return Settings.anyBiome || Compat.temperature(l, p) <= 0.35f;
    }

    public static boolean night(Level l) {
        long t = l.getDayTime() % 24000L;
        return t > 12800 && t < 23200;
    }

    /** under a roof: no sky above */
    public static boolean indoors(Level l, BlockPos p) { return !l.canSeeSky(p.above()); }

    /** the players of this world near a point */
    public static List<ServerPlayer> playersNear(ServerLevel l, Vec3 c, double r) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : l.players())
            if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.position().distanceToSqr(c) < r * r) out.add(p);
        return out;
    }

    /** a spot to stand on at x, z: the top of the ground, under the leaves */
    public static BlockPos ground(ServerLevel l, double x, double z) {
        BlockPos p = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
        return p;
    }

    /** the nearest tree trunk within r of a point, or null */
    public static BlockPos trunkNear(Level l, BlockPos c, int r) {
        BlockPos best = null;
        double bd = 1e9;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = 0; y <= 2; y++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            if (!l.getBlockState(m).is(BlockTags.LOGS)) continue;
            double d = x * x + z * z;
            if (d < bd) { bd = d; best = m.immutable().atY(c.getY()); }
        }
        return best;
    }

    /**
     * Where to wait next: a spot about `dist` from the player, behind a trunk as the player sees it, preferring the
     * player's back and somewhere close to where it is now. Null if the forest offers nothing.
     */
    public static Vec3 cover(ServerLevel l, LivingEntity self, Player p, double dist) {
        Vec3 pp = p.position();
        Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
        Vec3 best = null;
        double bs = -1e9;
        for (int i = 0; i < 14; i++) {
            double a = i / 14.0 * Math.PI * 2 + self.getRandom().nextDouble() * 0.3;
            Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 c = pp.add(dir.scale(dist));
            BlockPos g = ground(l, c.x, c.z);
            BlockPos trunk = trunkNear(l, g, 4);
            if (trunk == null) continue;
            Vec3 tc = Vec3.atBottomCenterOf(trunk);
            Vec3 away = tc.subtract(pp).multiply(1, 0, 1).normalize();
            Vec3 spot = tc.add(away.scale(1.3));
            BlockPos sg = ground(l, spot.x, spot.z);
            if (Math.abs(sg.getY() - g.getY()) > 4 || !l.getBlockState(sg.below()).isSolid()) continue;
            Vec3 s = Vec3.atBottomCenterOf(sg);
            double score = -look.dot(dir) * 3                                                 // behind them
                    - s.distanceTo(self.position()) * 0.08                                     // not a long way round
                    + (inSight(p, s.add(0, 2.5, 0)) ? -4 : 2)                                  // hidden by the trunk
                    + (Senses.light(l, sg) < 7 ? 1 : -3);
            if (score > bs) { bs = score; best = s; }
        }
        return best;
    }

    /** a point r away from `from`, on the side away from `danger` */
    public static Vec3 away(ServerLevel l, Vec3 from, Vec3 danger, double r) {
        Vec3 d = from.subtract(danger).multiply(1, 0, 1);
        if (d.lengthSqr() < 1e-4) d = new Vec3(1, 0, 0);
        d = d.normalize();
        Vec3 t = from.add(d.scale(r));
        BlockPos g = ground(l, t.x, t.z);
        return Vec3.atBottomCenterOf(g);
    }

    public static double angleTo(Vec3 a, Vec3 b) { return Mth.atan2(b.z - a.z, b.x - a.x); }
}
