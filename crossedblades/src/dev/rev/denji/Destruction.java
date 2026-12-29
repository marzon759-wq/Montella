package dev.rev.denji;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class Destruction {
    private static Key<BooleanValue> terrain;
    private static final int BUDGET = 260;
    private static final Map<ServerLevel, ArrayDeque<Destruction.Job>> JOBS = new WeakHashMap<>();

    private Destruction() {
    }

    public static void register() {
        if (terrain == null) {
            terrain = GameRules.register("denjiTerrainDamage", Category.PLAYER, BooleanValue.create(true));
        }
    }

    private static boolean allowed(ServerPlayer var0, ServerLevel var1) {
        GameType var2 = var0.gameMode.getGameModeForPlayer();
        GameRules var3 = var1.getGameRules();
        return terrain != null
            && var3.getBoolean(terrain)
            && var3.getBoolean(GameRules.RULE_MOBGRIEFING)
            && (var2 == GameType.SURVIVAL || var2 == GameType.CREATIVE)
            && var0.mayBuild()
            && var0.isAlive()
            && !var0.isRemoved()
            && !var0.isSpectator()
            && ForgeEventFactory.getMobGriefingEvent(var1, var0);
    }

    private static boolean inside(ServerLevel var0, BlockPos var1) {
        return var0.isInWorldBounds(var1) && var0.isLoaded(var1) && var0.getWorldBorder().isWithinBounds(var1);
    }

    private static void crater(ServerPlayer var0, ServerLevel var1, BlockHitResult var2, double var3) {
        Vec3 into = Vec3.atLowerCornerOf(var2.getDirection().getNormal()).scale(-1.0);
        carve(var0, var1, var2.getLocation(), 1.15 + 1.75 * var3, 0.9 + 1.0 * var3, into, true);
    }

    private static boolean garou(LivingEntity who) {
        if (who instanceof ServerPlayer p && Combat.players.get(p) != null && Garou.is(Combat.players.get(p).form)) {
            return true;
        }

        return false;
    }

    static boolean permitted(LivingEntity who, ServerLevel level) {
        if (who instanceof ServerPlayer p) {
            return allowed(p, level);
        } else {
            GameRules rules = level.getGameRules();
            return terrain != null && rules.getBoolean(terrain) && rules.getBoolean(GameRules.RULE_MOBGRIEFING) && ForgeEventFactory.getMobGriefingEvent(level, who);
        }
    }

    private static boolean soft(ServerLevel level, BlockPos pos, BlockState s) {
        if (!s.isAir() && !s.hasBlockEntity() && s.getFluidState().isEmpty() && !s.is(Blocks.STORAGE_BLOCKS)) {
            float hard = s.getDestroySpeed(level, pos);
            return hard >= 0.0F && hard <= 3.6F;
        } else {
            return false;
        }
    }

    private static boolean delicate(ServerLevel level, BlockPos pos) {
        MutableBlockPos q = new MutableBlockPos();

        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(q.setWithOffset(pos, d));
            if (s.hasBlockEntity() || !s.getFluidState().isEmpty()) {
                return true;
            }
        }

        return false;
    }

    static int carve(LivingEntity who, ServerLevel level, Vec3 at, double radius, double depth, Vec3 way, boolean crater) {
        if (permitted(who, level) && Double.isFinite(at.x + at.y + at.z)) {
            Vec3 n = way.lengthSqr() < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : way.normalize();
            radius = Math.min(radius, 11.0);
            if (garou(who)) {
                double k = GarouTune.earth();
                if (k <= 0.02) {
                    return 0;
                }

                radius *= k;
                depth *= k;
            }

            List<BlockPos> gone = new ArrayList<>();
            if (n.y < -0.7 && crater) {
                bowl(level, at, radius, Math.min(depth, 4.2), gone);
            } else {
                tunnel(level, at, radius, depth, n, gone);
            }

            int[] kinds = new int[12];
            int seen = 0;

            for (int i = 0; i < gone.size() && seen < kinds.length; i += Math.max(1, gone.size() / 14)) {
                BlockState s = level.getBlockState(gone.get(i));
                if (s.isCollisionShapeFullBlock(level, gone.get(i))) {
                    kinds[seen++] = Block.getId(s);
                }
            }

            if (!gone.isEmpty()) {
                JOBS.computeIfAbsent(level, x -> new ArrayDeque<>()).add(new Destruction.Job(who, gone));
            }

            if (crater || !gone.isEmpty() && level.getGameTime() % 3L == 0L) {
                Denji.NET
                    .send(
                        PacketDistributor.NEAR.with(TargetPoint.p(at.x, at.y, at.z, 96.0, level.dimension())),
                        new Saga.Quake(at, n, (float)radius, crater, Arrays.copyOf(kinds, seen))
                    );
            }

            return gone.size();
        } else {
            return 0;
        }
    }

    private static void bowl(ServerLevel level, Vec3 at, double radius, double depth, List<BlockPos> gone) {
        int r = Mth.ceil(radius);
        int bx = Mth.floor(at.x);
        int bz = Mth.floor(at.z);
        int top = Mth.floor(at.y + 0.3);
        depth = Math.min(depth, radius * 0.46);
        MutableBlockPos q = new MutableBlockPos();
        List<int[]> columns = new ArrayList<>();

        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double k = Math.sqrt((double)(x * x + z * z)) / radius;
                if (k < 1.0) {
                    columns.add(new int[]{x, z, (int)Math.round(k * 1000.0)});
                }
            }
        }

        columns.sort(Comparator.comparingInt(cx -> cx[2]));

        for (int[] c : columns) {
            double k = (double)c[2] / 1000.0;
            int floor = top - (int)Math.round(depth * (1.0 - k * k));
            int high = top + 1 + (int)Math.round(radius * 0.55 * Math.sqrt(1.0 - k * k));

            for (int y = high; y >= floor; y--) {
                q.set(bx + c[0], y, bz + c[1]);
                if (inside(level, q) && soft(level, q, level.getBlockState(q))) {
                    gone.add(q.immutable());
                }
            }
        }
    }

    private static void tunnel(ServerLevel level, Vec3 at, double radius, double depth, Vec3 n, List<BlockPos> gone) {
        int r = Mth.ceil(Math.max(radius, depth)) + 1;
        int feet = Math.abs(n.y) < 0.55 ? Mth.floor(at.y - 0.92) : Integer.MIN_VALUE;
        BlockPos mid = BlockPos.containing(at);

        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-r, -r, -r), mid.offset(r, r, r))) {
            if (q.getY() >= feet) {
                Vec3 d = Vec3.atCenterOf(q).subtract(at);
                double along = d.dot(n);
                double across = d.subtract(n.scale(along)).lengthSqr();
                if (across / (radius * radius) + along * along / (depth * depth) < 1.0 && inside(level, q) && soft(level, q, level.getBlockState(q))) {
                    gone.add(q.immutable());
                }
            }
        }

        gone.sort(Comparator.comparingInt(qx -> -qx.getY()));
    }

    private static void dig(ServerLevel level, LivingEntity who, BlockPos q) {
        BlockState s = level.getBlockState(q);
        ServerPlayer p = who instanceof ServerPlayer x ? x : null;
        if (soft(level, q, s) && !delicate(level, q) && s.canEntityDestroy(level, q, who)) {
            if (p == null || level.mayInteract(p, q) && ForgeHooks.onBlockBreakEvent(level, p.gameMode.getGameModeForPlayer(), p, q) >= 0) {
                if (level.getBlockState(q) == s) {
                    if (s.is(Blocks.ORES)) {
                        level.destroyBlock(q, p == null || !p.isCreative());
                    } else {
                        level.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 50);
                    }

                    BlockPos up = q.above();
                    BlockState over = level.getBlockState(up);
                    if (!over.isAir() && over.getFluidState().isEmpty() && !over.hasBlockEntity()) {
                        if (over.getBlock() instanceof FallingBlock) {
                            level.scheduleTick(up, over.getBlock(), 2);
                        } else if (over.getCollisionShape(level, up).isEmpty() && !over.canSurvive(level, up)) {
                            level.setBlock(up, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 50);
                        }
                    }
                }
            }
        }
    }

    static void queue(LivingEntity who, ServerLevel level, List<BlockPos> gone) {
        gone.removeIf(q -> !inside(level, q) || !soft(level, q, level.getBlockState(q)));
        if (!gone.isEmpty()) {
            JOBS.computeIfAbsent(level, x -> new ArrayDeque<>()).add(new Destruction.Job(who, gone));
        }
    }

    static void work(ServerLevel level) {
        ArrayDeque<Destruction.Job> jobs = JOBS.get(level);
        if (jobs != null) {
            float load = level.getServer().getAverageTickTime();
            int left = load < 22.0F ? 520 : (load < 38.0F ? 260 : 86);
            jobs.removeIf(jx -> jx.who.level() != level || jx.next >= jx.gone.size());

            while (left > 0 && !jobs.isEmpty()) {
                int each = Math.max(20, left / jobs.size());

                for (Destruction.Job j : jobs) {
                    for (int i = 0; i < each && left > 0 && j.next < j.gone.size(); i++) {
                        dig(level, j.who, j.gone.get(j.next++));
                        left--;
                    }
                }

                jobs.removeIf(jx -> jx.next >= jx.gone.size());
            }

            if (jobs.isEmpty()) {
                JOBS.remove(level);
            }
        }
    }

    public static void impact(ServerPlayer var0, Vec3 var1, Vec3 var2, double var3) {
        if (Double.isFinite(var1.lengthSqr() + var2.lengthSqr() + var3) && !(var0.distanceToSqr(var1) > 2304.0)) {
            ServerLevel var5 = var0.serverLevel();
            double var6 = Mth.clamp(var3, 0.0, 1.0);
            Vec3 var8 = var2.lengthSqr() < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : var2.normalize();
            Vec3 var9 = var1.subtract(var8.scale(0.54));
            Vec3 var10 = var1.add(var8.scale(1.22));
            if (inside(var5, BlockPos.containing(var9)) && inside(var5, BlockPos.containing(var10))) {
                BlockHitResult var11 = var5.clip(new ClipContext(var9, var10, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, var0));
                boolean var12 = var11.getType() == Type.BLOCK && !var11.isInside();
                Direction var13 = var12 ? var11.getDirection() : Direction.getNearest(-var8.x, -var8.y, -var8.z);
                Vec3 var14 = var12 ? var11.getLocation().relative(var13, 0.11) : var1;
                BlockState var15 = var12 ? var5.getBlockState(var11.getBlockPos()) : null;
                if (var12 && var6 >= 0.27 && allowed(var0, var5)) {
                    crater(var0, var5, var11, var6);
                }

                float var16 = 0.98F - (float)var6 * 0.26F + var5.random.nextFloat() * 0.08F;
                var5.playSound(
                    null, var14.x, var14.y, var14.z, Denji.sound("v5_break"), SoundSource.PLAYERS, (float)(0.52 + 0.29 * var6), var16
                );
                if (var15 != null && !var15.isAir()) {
                    SoundType var17 = var15.getSoundType(var5, var11.getBlockPos(), var0);
                    var5.playSound(null, var14.x, var14.y, var14.z, var17.getBreakSound(), SoundSource.BLOCKS, 0.74F, var16);
                    var5.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, var15),
                        var14.x,
                        var14.y,
                        var14.z,
                        12 + (int)(13.0 * var6),
                        0.26,
                        0.2,
                        0.26,
                        0.23 + var6 * 0.19
                    );
                }

                var5.sendParticles(ParticleTypes.SMOKE, var14.x, var14.y, var14.z, 3 + (int)(var6 * 3.0), 0.2, 0.14, 0.2, 0.12);
                var5.sendParticles(ParticleTypes.SMOKE, var14.x, var14.y, var14.z, 12, 0.23, 0.16, 0.23, 0.36);
                Vec3 var29 = Vec3.atLowerCornerOf(var13.getNormal());
                Vec3 var18 = var13.getAxis() == Axis.X ? new Vec3(0.0, 0.0, 1.0) : new Vec3(1.0, 0.0, 0.0);
                Vec3 var19 = var29.cross(var18);
                int var20 = 6 + (int)(var6 * 4.0);
                double var21 = var5.random.nextDouble() * Math.PI;

                for (int var23 = 0; var23 < var20; var23++) {
                    double var24 = var21 + (double)var23 * ((Math.PI * 2) / (double)var20);
                    Vec3 var26 = var18.scale(Math.cos(var24)).add(var19.scale(Math.sin(var24)));
                    Vec3 var27 = var14.add(var26.scale(0.23 + 0.41 * var6));
                    Vec3 var28 = var26.scale(0.17 + 0.26 * var6).add(var29.scale(0.04 + var5.random.nextDouble() * 0.13));
                    var5.sendParticles(
                        ParticleTypes.SMOKE, var27.x, var27.y, var27.z, 0, var28.x, var28.y, var28.z, 1.0
                    );
                }
            }
        }
    }

    private static final class Job {
        final LivingEntity who;
        final List<BlockPos> gone;
        int next;

        Job(LivingEntity who, List<BlockPos> gone) {
            this.who = who;
            this.gone = gone;
        }
    }
}
