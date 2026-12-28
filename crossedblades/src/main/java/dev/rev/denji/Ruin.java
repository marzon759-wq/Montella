package dev.rev.denji;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Blows that change the land. A cut that opens a hill from top to bottom and leaves a road through it; a level cut that fells every tree it meets;
 * a beam that bores its own tunnel; a crater whose floor can be walked out of. The work is handed to Destruction, which spreads it over the ticks.
 */
final class Ruin {
   private Ruin() {}

   /** what the clients are told: a handful of blocks that go on moving after they have left the world */
   record Lump(BlockPos at, Vec3 way, int kind, int[] cells) {
      static final int TREE = 0, ROCK = 1;
      void write(FriendlyByteBuf b) { b.writeBlockPos(at); b.writeFloat((float)way.x); b.writeFloat((float)way.y); b.writeFloat((float)way.z); b.writeByte(kind); b.writeVarIntArray(cells); }
      static Lump read(FriendlyByteBuf b) { return new Lump(b.readBlockPos(), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readByte(), b.readVarIntArray(1024)); }
      static void accept(Lump l, java.util.function.Supplier<NetworkEvent.Context> c) { c.get().enqueueWork(() -> RuinFX.lump(l)); c.get().setPacketHandled(true); }
   }
   /** a sheet of force that runs over the land, or the land itself moving like rubber */
   record Sweep(int who, Vec3 at, Vec3 way, float reach, float size, int kind, int color) {
      static final int UPRIGHT = 0, LEVEL = 1, BEAM = 2, RUBBER = 3, SQUASH = 4, THUNDER = 5, DOME = 6, EYES = 7;
      void write(FriendlyByteBuf b) { b.writeInt(who); b.writeDouble(at.x); b.writeDouble(at.y); b.writeDouble(at.z); b.writeFloat((float)way.x); b.writeFloat((float)way.y); b.writeFloat((float)way.z); b.writeFloat(reach); b.writeFloat(size); b.writeByte(kind); b.writeInt(color); }
      static Sweep read(FriendlyByteBuf b) { return new Sweep(b.readInt(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readFloat(), b.readFloat(), b.readByte(), b.readInt()); }
      static void accept(Sweep s, java.util.function.Supplier<NetworkEvent.Context> c) { c.get().enqueueWork(() -> RuinFX.sweep(s)); c.get().setPacketHandled(true); }
   }

   static void tell(ServerLevel l, Vec3 at, double far, Object packet) {
      Denji.NET.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(at.x, at.y, at.z, far, l.dimension())), packet);
   }
   static void show(ServerPlayer p, Vec3 at, Vec3 way, double reach, double size, int kind, int color) { tell(p.serverLevel(), at, 160, new Sweep(p.getId(), at, way, (float)reach, (float)size, kind, color)); }

   private static boolean loaded(ServerLevel l, int x, int z) { return l.hasChunk(x >> 4, z >> 4); }
   private static int ground(ServerLevel l, int x, int z) { return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); }
   private static double share() { return GarouTune.earth(); }

   /**
    * A cut from the sky to the ground along his way. Whatever stands higher than his feet is opened, so that one can walk through between the two
    * halves; the ground itself only gets a groove two deep, with a step on either side.
    */
   static void cleave(ServerPlayer p, Vec3 from, Vec3 dir, double reach, double half, int tall, int color) {
      Vec3 d = dir.multiply(1, 0, 1);
      if (d.lengthSqr() < 1.0E-4) return;
      d = d.normalize();
      show(p, from, d, reach, Math.min(tall, 26), Sweep.UPRIGHT, color);
      double k = share();
      ServerLevel l = p.serverLevel();
      if (k <= 0.02 || !Destruction.permitted(p, l)) return;
      reach *= k;
      Vec3 side = new Vec3(-d.z, 0, d.x);
      int feet = Mth.floor(from.y + 0.01);
      List<BlockPos> gone = new ArrayList<>();
      Set<Long> seen = new HashSet<>();
      List<BlockPos> rim = new ArrayList<>();
      int trees = 0;
      for (double s = 2; s < reach; s += 0.5) {
         double wide = half * Math.min(1, 0.55 + s / 9) * Math.min(1, (reach - s) / 6 + 0.35);
         double lean = Math.min(3.2, tall * 0.07) * Math.min(1, s / 12);
         for (double w = -wide - 0.4 - lean; w <= wide + 0.4 + lean; w += 0.5) {
            int x = Mth.floor(from.x + d.x * s + side.x * w), z = Mth.floor(from.z + d.z * s + side.z * w);
            if (!seen.add(BlockPos.asLong(x, 0, z)) || !loaded(l, x, z)) continue;
            int top = ground(l, x, z) - 1;
            // the two halves lean away from each other
            int from0 = feet + (int)Math.max(0, (Math.abs(w) - wide - 0.4) / 0.07);
            if (from0 > feet && top < from0) continue;
            if (top >= feet) {
               // the higher it stands the wider it gapes
               for (int y = Math.min(top + 14, feet + tall); y >= from0; y--) {
                  BlockPos q = new BlockPos(x, y, z);
                  BlockState b = l.getBlockState(q);
                  if (b.isAir()) continue;
                  if (b.is(BlockTags.LOGS)) { if (trees < 14 && fell(p, q, d.add(side.scale(w < 0 ? -1.2 : 1.2)))) trees++; continue; }
                  gone.add(q);
               }
               if (rim.size() < 40 && Math.abs(w) > wide - 0.7) rim.add(new BlockPos(x, Math.min(top, feet + tall), z));
            } else gone.add(new BlockPos(x, top, z));
            for (int y = Math.max(top, feet) + 1; y < Math.max(top, feet) + 12 && trees < 14; y++) {
               BlockPos q = new BlockPos(x, y, z);
               if (l.getBlockState(q).is(BlockTags.LOGS)) { if (fell(p, q, d.add(side.scale(w < 0 ? -1.2 : 1.2)))) trees++; break; }
            }
         }
      }
      for (int i = 0, n = 0; i < rim.size() && n < 7; i += Math.max(1, rim.size() / 7), n++) {
         BlockPos q = rim.get(i);
         Vec3 out = Vec3.atCenterOf(q).subtract(from);
         double w = out.dot(side);
         rock(l, q, 1 + l.random.nextInt(2), side.scale(Math.signum(w) * (0.18 + 0.16 * l.random.nextDouble())).add(d.scale(0.12)).add(0, 0.34 + 0.22 * l.random.nextDouble(), 0));
      }
      Destruction.queue(p, l, gone);
   }

   /** a level cut, as wide as a field: trees fall away from it, a hill keeps a slit through it that one can look along */
   static void reap(ServerPlayer p, Vec3 from, Vec3 dir, double reach, double wide, int thick, int color) {
      Vec3 d = dir.multiply(1, 0, 1);
      if (d.lengthSqr() < 1.0E-4) return;
      d = d.normalize();
      show(p, from.add(0, 1.1, 0), d, reach, wide, Sweep.LEVEL, color);
      double k = share();
      ServerLevel l = p.serverLevel();
      if (k <= 0.02 || !Destruction.permitted(p, l)) return;
      reach *= k;
      Vec3 side = new Vec3(-d.z, 0, d.x);
      int y0 = Mth.floor(from.y + 1.01), trees = 0;
      List<BlockPos> gone = new ArrayList<>();
      Set<Long> seen = new HashSet<>();
      for (double s = 1.5; s < reach; s += 0.7) {
         double w1 = wide * Math.min(1, 0.35 + 1.1 * s / reach);
         for (double w = -w1; w <= w1; w += 0.7) {
            int x = Mth.floor(from.x + d.x * s + side.x * w), z = Mth.floor(from.z + d.z * s + side.z * w);
            if (!seen.add(BlockPos.asLong(x, 0, z)) || !loaded(l, x, z)) continue;
            // on a slope the cut follows the trunks, not his own height
            for (int y = y0 - 5; y < y0 + 14 && trees < 26; y++) {
               BlockPos q = new BlockPos(x, y, z);
               if (l.getBlockState(q).is(BlockTags.LOGS)) { if (fell(p, q.above(l.getBlockState(q.above()).is(BlockTags.LOGS) ? 1 : 0), d.add(side.scale(w / wide * 0.6)))) trees++; break; }
            }
            for (int y = y0; y < y0 + thick; y++) {
               BlockPos q = new BlockPos(x, y, z);
               BlockState b = l.getBlockState(q);
               if (!b.isAir() && !b.is(BlockTags.LOGS)) gone.add(q);
            }
         }
      }
      Destruction.queue(p, l, gone);
   }

   /** straight through whatever is in the way; the floor stays level when he shoots level */
   static void bore(ServerPlayer p, Vec3 from, Vec3 dir, double reach, double radius, int color) {
      if (dir.lengthSqr() < 1.0E-4) return;
      Vec3 d = dir.normalize();
      show(p, from, d, reach, radius, Sweep.BEAM, color);
      double k = share();
      ServerLevel l = p.serverLevel();
      if (k <= 0.02 || !Destruction.permitted(p, l)) return;
      radius *= Math.max(0.5, k);
      int feet = Math.abs(d.y) < 0.3 ? Mth.floor(p.getY() + 0.01) : Integer.MIN_VALUE, r = Mth.ceil(radius);
      List<BlockPos> gone = new ArrayList<>();
      Set<Long> seen = new HashSet<>();
      for (double s = 1.5; s < reach * k; s += 1) {
         Vec3 m = from.add(d.scale(s));
         BlockPos c = BlockPos.containing(m);
         if (!loaded(l, c.getX(), c.getZ())) break;
         for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (q.getY() < feet) continue;
            Vec3 o = Vec3.atCenterOf(q).subtract(from);
            if (o.subtract(d.scale(o.dot(d))).lengthSqr() < radius * radius && loaded(l, q.getX(), q.getZ()) && !l.getBlockState(q).isAir() && seen.add(q.asLong())) gone.add(q.immutable());
         }
      }
      Destruction.queue(p, l, gone);
   }

   /** a bowl as wide as a village square, and the rock that comes out of it */
   static void crater(ServerPlayer p, Vec3 at, double radius, int color) {
      show(p, at, new Vec3(0, 1, 0), radius * 1.5, radius, Sweep.DOME, color);
      double k = share();
      ServerLevel l = p.serverLevel();
      if (k <= 0.02 || !Destruction.permitted(p, l)) return;
      radius *= k;
      int r = Mth.ceil(radius), bx = Mth.floor(at.x), bz = Mth.floor(at.z), base = Mth.floor(at.y + 0.3), rocks = 0, trees = 0;
      double depth = Math.min(7, radius * 0.42);
      List<int[]> columns = new ArrayList<>();
      for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z < radius * radius) columns.add(new int[]{x, z, x * x + z * z});
      columns.sort(java.util.Comparator.comparingInt(c -> c[2]));
      List<BlockPos> gone = new ArrayList<>();
      for (int[] c : columns) {
         int x = bx + c[0], z = bz + c[1];
         if (!loaded(l, x, z)) continue;
         double q2 = c[2] / (radius * radius);
         int top = ground(l, x, z) - 1, floor = Math.min(base, top) - (int)Math.round(depth * (1 - q2)) + 1;
         int high = Math.max(base, Math.min(top + 10, base + (int)(radius * 1.4 * Math.sqrt(1 - q2)) + 2));
         for (int y = high; y >= floor; y--) {
            BlockPos q = new BlockPos(x, y, z);
            BlockState b = l.getBlockState(q);
            if (b.isAir()) continue;
            if (b.is(BlockTags.LOGS) && trees < 10) { if (fell(p, q, new Vec3(c[0], 0, c[1]))) trees++; continue; }
            gone.add(q);
         }
         if (q2 > 0.3 && rocks < 9 && l.random.nextInt(Math.max(1, columns.size() / 14)) == 0) {
            rocks++;
            rock(l, new BlockPos(x, Math.min(top, base + 4), z), 1 + l.random.nextInt(2), new Vec3(c[0], 0, c[1]).normalize().scale(0.22 + 0.2 * l.random.nextDouble()).add(0, 0.62 + 0.4 * l.random.nextDouble(), 0));
         }
      }
      Destruction.queue(p, l, gone);
   }

   /** the whole tree above the cut comes down in one piece */
   static boolean fell(ServerPlayer p, BlockPos cut, Vec3 way) {
      ServerLevel l = p.serverLevel();
      if (!Destruction.permitted(p, l) || !l.mayInteract(p, cut)) return false;
      ArrayDeque<BlockPos> open = new ArrayDeque<>();
      Set<BlockPos> tree = new java.util.LinkedHashSet<>();
      open.add(cut);
      tree.add(cut);
      int logs = 0, leaves = 0;
      while (!open.isEmpty() && tree.size() < 420) {
         BlockPos a = open.poll();
         boolean trunk = l.getBlockState(a).is(BlockTags.LOGS);
         if (trunk) logs++; else leaves++;
         for (BlockPos q : BlockPos.betweenClosed(a.offset(-1, trunk ? 0 : -1, -1), a.offset(1, 1, 1))) {
            if (q.getY() < cut.getY() || q.distManhattan(cut) > 26 || tree.contains(q)) continue;
            BlockState b = l.getBlockState(q);
            boolean log = b.is(BlockTags.LOGS), leaf = b.getBlock() instanceof LeavesBlock && !b.getValue(LeavesBlock.PERSISTENT);
            if (trunk && log || leaf && (trunk || b.getValue(LeavesBlock.DISTANCE) > (l.getBlockState(a).getBlock() instanceof LeavesBlock ? l.getBlockState(a).getValue(LeavesBlock.DISTANCE) : 0))) { BlockPos i = q.immutable(); tree.add(i); open.add(i); }
         }
      }
      // a beam in somebody's house has no leaves
      if (leaves < 4) return false;
      int n = Math.min(tree.size(), 255), i = 0;
      int[] cells = new int[n * 2];
      int skip = Math.max(1, tree.size() / n);
      for (BlockPos q : tree) {
         if (i < n) { cells[i * 2] = pack(q.getX() - cut.getX(), q.getY() - cut.getY(), q.getZ() - cut.getZ()); cells[i * 2 + 1] = Block.getId(l.getBlockState(q)); i++; }
         l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
      }
      tell(l, Vec3.atCenterOf(cut), 128, new Lump(cut, way.multiply(1, 0, 1).normalize(), Lump.TREE, cells));
      return true;
   }

   static int pack(int x, int y, int z) { return x + 32 | y + 32 << 7 | z + 32 << 14; }

   /** a boulder: what lies around this place, torn out in one piece and thrown */
   static void rock(ServerLevel l, BlockPos at, int size, Vec3 way) {
      List<Integer> cells = new ArrayList<>();
      for (BlockPos q : BlockPos.betweenClosed(at.offset(-size, -size, -size), at.offset(size, 0, size))) {
         BlockState b = l.getBlockState(q);
         int x = q.getX() - at.getX(), y = q.getY() - at.getY() + size / 2, z = q.getZ() - at.getZ();
         if (!b.isCollisionShapeFullBlock(l, q) || x * x + y * y * 1.4 + z * z > size * size + 1.4) continue;
         cells.add(pack(x, y, z));
         cells.add(Block.getId(b));
      }
      if (cells.size() >= 4) tell(l, Vec3.atCenterOf(at), 128, new Lump(at.above(), way, Lump.ROCK, cells.stream().mapToInt(Integer::intValue).toArray()));
   }
}
