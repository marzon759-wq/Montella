package dev.rev.denji;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

final class Ruin {
    private Ruin() {
    }

    static void tell(ServerLevel l, Vec3 at, double far, Object packet) {
        Denji.NET.send(PacketDistributor.NEAR.with(TargetPoint.p(at.x, at.y, at.z, far, l.dimension())), packet);
    }

    static void show(ServerPlayer p, Vec3 at, Vec3 way, double reach, double size, int kind, int color) {
        tell(p.serverLevel(), at, 160.0, new Ruin.Sweep(p.getId(), at, way, (float)reach, (float)size, kind, color));
    }

    private static boolean loaded(ServerLevel l, int x, int z) {
        return l.hasChunk(x >> 4, z >> 4);
    }

    private static int ground(ServerLevel l, int x, int z) {
        return l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static double share() {
        return GarouTune.earth();
    }

    static void cleave(ServerPlayer p, Vec3 from, Vec3 dir, double reach, double half, int tall, int color) {
        Vec3 d = dir.multiply(1.0, 0.0, 1.0);
        if (!(d.lengthSqr() < 1.0E-4)) {
            d = d.normalize();
            show(p, from, d, reach, (double)Math.min(tall, 26), 0, color);
            double k = share();
            ServerLevel l = p.serverLevel();
            if (!(k <= 0.02) && Destruction.permitted(p, l)) {
                reach *= k;
                Vec3 side = new Vec3(-d.z, 0.0, d.x);
                int feet = Mth.floor(from.y + 0.01);
                List<BlockPos> gone = new ArrayList<>();
                Set<Long> seen = new HashSet<>();
                List<BlockPos> rim = new ArrayList<>();
                int trees = 0;

                for (double s = 2.0; s < reach; s += 0.5) {
                    double wide = half * Math.min(1.0, 0.55 + s / 9.0) * Math.min(1.0, (reach - s) / 6.0 + 0.35);
                    double lean = Math.min(3.2, (double)tall * 0.07) * Math.min(1.0, s / 12.0);

                    for (double w = -wide - 0.4 - lean; w <= wide + 0.4 + lean; w += 0.5) {
                        int x = Mth.floor(from.x + d.x * s + side.x * w);
                        int z = Mth.floor(from.z + d.z * s + side.z * w);
                        if (seen.add(BlockPos.asLong(x, 0, z)) && loaded(l, x, z)) {
                            int top = ground(l, x, z) - 1;
                            int from0 = feet + (int)Math.max(0.0, (Math.abs(w) - wide - 0.4) / 0.07);
                            if (from0 <= feet || top >= from0) {
                                if (top >= feet) {
                                    for (int y = Math.min(top + 14, feet + tall); y >= from0; y--) {
                                        BlockPos q = new BlockPos(x, y, z);
                                        BlockState b = l.getBlockState(q);
                                        if (!b.isAir()) {
                                            if (b.is(BlockTags.LOGS)) {
                                                if (trees < 14 && fell(p, q, d.add(side.scale(w < 0.0 ? -1.2 : 1.2)))) {
                                                    trees++;
                                                }
                                            } else {
                                                gone.add(q);
                                            }
                                        }
                                    }

                                    if (rim.size() < 40 && Math.abs(w) > wide - 0.7) {
                                        rim.add(new BlockPos(x, Math.min(top, feet + tall), z));
                                    }
                                } else {
                                    gone.add(new BlockPos(x, top, z));
                                }

                                for (int yx = Math.max(top, feet) + 1; yx < Math.max(top, feet) + 12 && trees < 14; yx++) {
                                    BlockPos q = new BlockPos(x, yx, z);
                                    if (l.getBlockState(q).is(BlockTags.LOGS)) {
                                        if (fell(p, q, d.add(side.scale(w < 0.0 ? -1.2 : 1.2)))) {
                                            trees++;
                                        }
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }

                int i = 0;

                for (int n = 0; i < rim.size() && n < 7; n++) {
                    BlockPos q = rim.get(i);
                    Vec3 out = Vec3.atCenterOf(q).subtract(from);
                    double wx = out.dot(side);
                    rock(
                        l,
                        q,
                        1 + l.random.nextInt(2),
                        side.scale(Math.signum(wx) * (0.18 + 0.16 * l.random.nextDouble()))
                            .add(d.scale(0.12))
                            .add(0.0, 0.34 + 0.22 * l.random.nextDouble(), 0.0)
                    );
                    i += Math.max(1, rim.size() / 7);
                }

                Destruction.queue(p, l, gone);
            }
        }
    }

    static void reap(ServerPlayer p, Vec3 from, Vec3 dir, double reach, double wide, int thick, int color) {
        Vec3 d = dir.multiply(1.0, 0.0, 1.0);
        if (!(d.lengthSqr() < 1.0E-4)) {
            d = d.normalize();
            show(p, from.add(0.0, 1.1, 0.0), d, reach, wide, 1, color);
            double k = share();
            ServerLevel l = p.serverLevel();
            if (!(k <= 0.02) && Destruction.permitted(p, l)) {
                reach *= k;
                Vec3 side = new Vec3(-d.z, 0.0, d.x);
                int y0 = Mth.floor(from.y + 1.01);
                int trees = 0;
                List<BlockPos> gone = new ArrayList<>();
                Set<Long> seen = new HashSet<>();

                for (double s = 1.5; s < reach; s += 0.7) {
                    double w1 = wide * Math.min(1.0, 0.35 + 1.1 * s / reach);

                    for (double w = -w1; w <= w1; w += 0.7) {
                        int x = Mth.floor(from.x + d.x * s + side.x * w);
                        int z = Mth.floor(from.z + d.z * s + side.z * w);
                        if (seen.add(BlockPos.asLong(x, 0, z)) && loaded(l, x, z)) {
                            for (int y = y0 - 5; y < y0 + 14 && trees < 26; y++) {
                                BlockPos q = new BlockPos(x, y, z);
                                if (l.getBlockState(q).is(BlockTags.LOGS)) {
                                    if (fell(
                                        p, q.above(l.getBlockState(q.above()).is(BlockTags.LOGS) ? 1 : 0), d.add(side.scale(w / wide * 0.6))
                                    )) {
                                        trees++;
                                    }
                                    break;
                                }
                            }

                            for (int yx = y0; yx < y0 + thick; yx++) {
                                BlockPos q = new BlockPos(x, yx, z);
                                BlockState b = l.getBlockState(q);
                                if (!b.isAir() && !b.is(BlockTags.LOGS)) {
                                    gone.add(q);
                                }
                            }
                        }
                    }
                }

                Destruction.queue(p, l, gone);
            }
        }
    }

    static void bore(ServerPlayer p, Vec3 from, Vec3 dir, double reach, double radius, int color) {
        if (!(dir.lengthSqr() < 1.0E-4)) {
            Vec3 d = dir.normalize();
            show(p, from, d, reach, radius, 2, color);
            double k = share();
            ServerLevel l = p.serverLevel();
            if (!(k <= 0.02) && Destruction.permitted(p, l)) {
                radius *= Math.max(0.5, k);
                int feet = Math.abs(d.y) < 0.3 ? Mth.floor(p.getY() + 0.01) : Integer.MIN_VALUE;
                int r = Mth.ceil(radius);
                List<BlockPos> gone = new ArrayList<>();
                Set<Long> seen = new HashSet<>();

                for (double s = 1.5; s < reach * k; s++) {
                    Vec3 m = from.add(d.scale(s));
                    BlockPos c = BlockPos.containing(m);
                    if (!loaded(l, c.getX(), c.getZ())) {
                        break;
                    }

                    for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
                        if (q.getY() >= feet) {
                            Vec3 o = Vec3.atCenterOf(q).subtract(from);
                            if (o.subtract(d.scale(o.dot(d))).lengthSqr() < radius * radius
                                && loaded(l, q.getX(), q.getZ())
                                && !l.getBlockState(q).isAir()
                                && seen.add(q.asLong())) {
                                gone.add(q.immutable());
                            }
                        }
                    }
                }

                Destruction.queue(p, l, gone);
            }
        }
    }

    static void crater(ServerPlayer p, Vec3 at, double radius, int color) {
        show(p, at, new Vec3(0.0, 1.0, 0.0), radius * 1.5, radius, 6, color);
        double k = share();
        ServerLevel l = p.serverLevel();
        if (!(k <= 0.02) && Destruction.permitted(p, l)) {
            radius *= k;
            int r = Mth.ceil(radius);
            int bx = Mth.floor(at.x);
            int bz = Mth.floor(at.z);
            int base = Mth.floor(at.y + 0.3);
            // Jin Mori and Luffy: smaller debris, so that the blow stays readable
            Combat who = Combat.players.get(p);
            boolean mild = who != null && who.bound != 0 && Kata.is(who.form);
            int rocks = 0;
            int trees = 0;
            double depth = Math.min(7.0, radius * 0.42);
            List<int[]> columns = new ArrayList<>();

            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if ((double)(x * x + z * z) < radius * radius) {
                        columns.add(new int[]{x, z, x * x + z * z});
                    }
                }
            }

            columns.sort(Comparator.comparingInt(cx -> cx[2]));
            List<BlockPos> gone = new ArrayList<>();

            for (int[] c : columns) {
                int x = bx + c[0];
                int zx = bz + c[1];
                if (loaded(l, x, zx)) {
                    double q2 = (double)c[2] / (radius * radius);
                    int top = ground(l, x, zx) - 1;
                    int floor = Math.min(base, top) - (int)Math.round(depth * (1.0 - q2)) + 1;
                    int high = Math.max(base, Math.min(top + 10, base + (int)(radius * 1.4 * Math.sqrt(1.0 - q2)) + 2));

                    for (int y = high; y >= floor; y--) {
                        BlockPos q = new BlockPos(x, y, zx);
                        BlockState b = l.getBlockState(q);
                        if (!b.isAir()) {
                            if (b.is(BlockTags.LOGS) && trees < 10) {
                                if (fell(p, q, new Vec3((double)c[0], 0.0, (double)c[1]))) {
                                    trees++;
                                }
                            } else {
                                gone.add(q);
                            }
                        }
                    }

                    if (q2 > 0.3 && rocks < (mild ? 2 : 9) && l.random.nextInt(Math.max(1, columns.size() / 14)) == 0) {
                        rocks++;
                        rock(
                            l,
                            new BlockPos(x, Math.min(top, base + 4), zx),
                            mild ? 1 : 1 + l.random.nextInt(2),
                            new Vec3((double)c[0], 0.0, (double)c[1])
                                .normalize()
                                .scale(0.22 + 0.2 * l.random.nextDouble())
                                .add(0.0, 0.62 + 0.4 * l.random.nextDouble(), 0.0)
                        );
                    }
                }
            }

            Destruction.queue(p, l, gone);
        }
    }

    static boolean fell(ServerPlayer p, BlockPos cut, Vec3 way) {
        ServerLevel l = p.serverLevel();
        if (Destruction.permitted(p, l) && l.mayInteract(p, cut)) {
            ArrayDeque<BlockPos> open = new ArrayDeque<>();
            Set<BlockPos> tree = new LinkedHashSet<>();
            open.add(cut);
            tree.add(cut);
            int logs = 0;
            int leaves = 0;

            while (!open.isEmpty() && tree.size() < 420) {
                BlockPos a = open.poll();
                boolean trunk = l.getBlockState(a).is(BlockTags.LOGS);
                if (trunk) {
                    logs++;
                } else {
                    leaves++;
                }

                for (BlockPos q : BlockPos.betweenClosed(a.offset(-1, trunk ? 0 : -1, -1), a.offset(1, 1, 1))) {
                    if (q.getY() >= cut.getY() && q.distManhattan(cut) <= 26 && !tree.contains(q)) {
                        BlockState b = l.getBlockState(q);
                        boolean log = b.is(BlockTags.LOGS);
                        boolean leaf = b.getBlock() instanceof LeavesBlock && !(Boolean)b.getValue(LeavesBlock.PERSISTENT);
                        if (trunk && log
                            || leaf
                                && (
                                    trunk
                                        || (Integer)b.getValue(LeavesBlock.DISTANCE)
                                            > (l.getBlockState(a).getBlock() instanceof LeavesBlock ? (Integer)l.getBlockState(a).getValue(LeavesBlock.DISTANCE) : 0)
                                )) {
                            BlockPos i = q.immutable();
                            tree.add(i);
                            open.add(i);
                        }
                    }
                }
            }

            if (leaves < 4) {
                return false;
            } else {
                int n = Math.min(tree.size(), 255);
                int i = 0;
                int[] cells = new int[n * 2];
                int skip = Math.max(1, tree.size() / n);

                for (BlockPos qx : tree) {
                    if (i < n) {
                        cells[i * 2] = pack(qx.getX() - cut.getX(), qx.getY() - cut.getY(), qx.getZ() - cut.getZ());
                        cells[i * 2 + 1] = Block.getId(l.getBlockState(qx));
                        i++;
                    }

                    l.setBlock(qx, Blocks.AIR.defaultBlockState(), 50);
                }

                tell(l, Vec3.atCenterOf(cut), 128.0, new Ruin.Lump(cut, way.multiply(1.0, 0.0, 1.0).normalize(), 0, cells));
                return true;
            }
        } else {
            return false;
        }
    }

    static int pack(int x, int y, int z) {
        return x + 32 | y + 32 << 7 | z + 32 << 14;
    }

    static void rock(ServerLevel l, BlockPos at, int size, Vec3 way) {
        List<Integer> cells = new ArrayList<>();

        for (BlockPos q : BlockPos.betweenClosed(at.offset(-size, -size, -size), at.offset(size, 0, size))) {
            BlockState b = l.getBlockState(q);
            int x = q.getX() - at.getX();
            int y = q.getY() - at.getY() + size / 2;
            int z = q.getZ() - at.getZ();
            if (b.isCollisionShapeFullBlock(l, q) && !((double)(x * x) + (double)(y * y) * 1.4 + (double)(z * z) > (double)(size * size) + 1.4)) {
                cells.add(pack(x, y, z));
                cells.add(Block.getId(b));
            }
        }

        if (cells.size() >= 4) {
            tell(l, Vec3.atCenterOf(at), 128.0, new Ruin.Lump(at.above(), way, 1, cells.stream().mapToInt(Integer::intValue).toArray()));
        }
    }

    static record Lump(BlockPos at, Vec3 way, int kind, int[] cells) {
        static final int TREE = 0;
        static final int ROCK = 1;

        void write(FriendlyByteBuf b) {
            b.writeBlockPos(this.at);
            b.writeFloat((float)this.way.x);
            b.writeFloat((float)this.way.y);
            b.writeFloat((float)this.way.z);
            b.writeByte(this.kind);
            b.writeVarIntArray(this.cells);
        }

        static Ruin.Lump read(FriendlyByteBuf b) {
            return new Ruin.Lump(b.readBlockPos(), new Vec3((double)b.readFloat(), (double)b.readFloat(), (double)b.readFloat()), b.readByte(), b.readVarIntArray(1024));
        }

        static void accept(Ruin.Lump l, Supplier<Context> c) {
            c.get().enqueueWork(() -> RuinFX.lump(l));
            c.get().setPacketHandled(true);
        }
    }

    static record Sweep(int who, Vec3 at, Vec3 way, float reach, float size, int kind, int color) {
        static final int UPRIGHT = 0;
        static final int LEVEL = 1;
        static final int BEAM = 2;
        static final int RUBBER = 3;
        static final int SQUASH = 4;
        static final int THUNDER = 5;
        static final int DOME = 6;
        static final int EYES = 7;

        void write(FriendlyByteBuf b) {
            b.writeInt(this.who);
            b.writeDouble(this.at.x);
            b.writeDouble(this.at.y);
            b.writeDouble(this.at.z);
            b.writeFloat((float)this.way.x);
            b.writeFloat((float)this.way.y);
            b.writeFloat((float)this.way.z);
            b.writeFloat(this.reach);
            b.writeFloat(this.size);
            b.writeByte(this.kind);
            b.writeInt(this.color);
        }

        static Ruin.Sweep read(FriendlyByteBuf b) {
            return new Ruin.Sweep(
                b.readInt(),
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
                new Vec3((double)b.readFloat(), (double)b.readFloat(), (double)b.readFloat()),
                b.readFloat(),
                b.readFloat(),
                b.readByte(),
                b.readInt()
            );
        }

        static void accept(Ruin.Sweep s, Supplier<Context> c) {
            c.get().enqueueWork(() -> RuinFX.sweep(s));
            c.get().setPacketHandled(true);
        }
    }
}
