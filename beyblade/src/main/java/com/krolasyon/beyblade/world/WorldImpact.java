package com.krolasyon.beyblade.world;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.GroundMarkEntity;
import com.krolasyon.beyblade.entity.Px;
import com.krolasyon.beyblade.registry.ModBlocks;
import com.krolasyon.beyblade.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
    modid = "librabeyblade"
)
public final class WorldImpact {
    public static final Key<BooleanValue> WORLD_DAMAGE = GameRules.register("beybladeWorldDamage", Category.MISC, BooleanValue.create(false));
    private static final int RESTORE = 600;
    private static final int FLAGS = 18;
    private static final Map<ResourceKey<Level>, LinkedHashMap<BlockPos, WorldImpact.Change>> CHANGES = new HashMap<>();

    private WorldImpact() {
    }

    public static void init() {
    }

    private static boolean allowed(ServerLevel l) {
        return l.getGameRules().getBoolean(WORLD_DAMAGE);
    }

    private static boolean editable(ServerLevel l, BlockPos p, BlockState s) {
        return !s.hasBlockEntity() && !(s.getDestroySpeed(l, p) < 0.0F) && !s.is((Block)ModBlocks.STADIUM_BARRIER.get())
            ? !s.is(Blocks.WATER) && !s.is(Blocks.LAVA)
            : false;
    }

    public static boolean setTemp(ServerLevel l, BlockPos p, BlockState to, int ticks) {
        if (allowed(l) && l.isLoaded(p)) {
            BlockState s = l.getBlockState(p);
            if (s != to && editable(l, p, s)) {
                LinkedHashMap<BlockPos, WorldImpact.Change> m = CHANGES.computeIfAbsent(l.dimension(), k -> new LinkedHashMap<>());
                BlockPos key = p.immutable();
                WorldImpact.Change prev = m.get(key);
                BlockState orig = prev != null ? prev.old() : s;
                BlockPos up = key.above();
                if (to.isAir() && l.getBlockState(up).getBlock() instanceof FallingBlock) {
                    setTemp(l, up, Blocks.AIR.defaultBlockState(), ticks + 5);
                }

                l.setBlock(key, to, 18);
                m.put(key, new WorldImpact.Change(orig, to, l.getGameTime() + (long)ticks));
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static void restoreOne(ServerLevel l, BlockPos p, WorldImpact.Change c, boolean fx) {
        BlockState cur = l.getBlockState(p);
        if (cur == c.now() || cur.isAir() || cur.is(Blocks.FIRE)) {
            l.setBlock(p, c.old(), 19);
            if (fx && !c.old().isAir()) {
                Px.send(
                    l,
                    new BlockParticleOption(ParticleTypes.BLOCK, c.old()),
                    (double)p.getX() + 0.5,
                    (double)p.getY() + 1.0,
                    (double)p.getZ() + 0.5,
                    3,
                    0.3,
                    0.1,
                    0.3,
                    0.05
                );
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent e) {
        if (e.phase == Phase.END && e.level instanceof ServerLevel l) {
            LinkedHashMap<BlockPos, WorldImpact.Change> m = CHANGES.get(l.dimension());
            if (m != null && !m.isEmpty()) {
                long now = l.getGameTime();
                int budget = 64;
                Iterator<Entry<BlockPos, WorldImpact.Change>> it = m.entrySet().iterator();

                while (it.hasNext() && budget > 0) {
                    Entry<BlockPos, WorldImpact.Change> en = it.next();
                    if (en.getValue().restoreAt() <= now) {
                        restoreOne(l, en.getKey(), en.getValue(), true);
                        it.remove();
                        budget--;
                    }
                }
            }
        }
    }

    private static void restoreAll(ServerLevel l) {
        LinkedHashMap<BlockPos, WorldImpact.Change> m = CHANGES.remove(l.dimension());
        if (m != null) {
            List<Entry<BlockPos, WorldImpact.Change>> list = new ArrayList<>(m.entrySet());

            for (int i = list.size() - 1; i >= 0; i--) {
                restoreOne(l, list.get(i).getKey(), list.get(i).getValue(), false);
            }
        }
    }

    @SubscribeEvent
    public static void onUnload(Unload e) {
        if (e.getLevel() instanceof ServerLevel l) {
            restoreAll(l);
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        for (ServerLevel l : e.getServer().getAllLevels()) {
            restoreAll(l);
        }
    }

    @Nullable
    public static BlockPos ground(ServerLevel l, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y + 0.5, z);

        for (int i = 0; i < 6; i++) {
            BlockState s = l.getBlockState(p);
            if (!s.isAir() && s.isSolidRender(l, p)) {
                return p;
            }

            p = p.below();
        }

        return null;
    }

    private static void sound(ServerLevel l, Vec3 c, SoundEvent s, float vol, float pitch) {
        l.playSound(null, c.x, c.y, c.z, s, SoundSource.NEUTRAL, vol, pitch);
    }

    private static boolean isPlant(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty() && !s.is(Blocks.FIRE) && !s.is(Blocks.SOUL_FIRE)
            ? s.is(BlockTags.REPLACEABLE)
                || s.is(BlockTags.FLOWERS)
                || s.is(BlockTags.SAPLINGS)
                || s.is(BlockTags.REPLACEABLE_BY_TREES)
                || s.is(BlockTags.CROPS)
            : false;
    }

    public static void crater(ServerLevel l, Vec3 c, double radius, double depth, WorldImpact.Style style) {
        BlockPos g = ground(l, c.x, c.y, c.z);
        sound(l, c, (SoundEvent)ModSounds.CRATER.get(), 3.0F, 0.8F + l.random.nextFloat() * 0.2F);
        sound(l, c, (SoundEvent)ModSounds.DEBRIS.get(), 2.0F, 1.0F);
        Px.send(l, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.3, c.z, 1, 0.0, 0.0, 0.0, 0.0);
        Px.send(l, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.3, c.z, 20, radius * 0.4, 0.3, radius * 0.4, 0.02);
        if (g != null) {
            if (!allowed(l)) {
                GroundMarkEntity.markOutside(l, c, 3, radius + 0.5, 900);
                if (style == WorldImpact.Style.FIRE) {
                    GroundMarkEntity.markOutside(l, c, 2, radius + 1.0, 700);
                }
            }

            int r = Mth.ceil(radius + 1.0);

            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt((double)(dx * dx + dz * dz));
                    if (!(d > radius + 1.0)) {
                        BlockPos col = g.offset(dx, 0, dz);
                        BlockPos top = surface(l, col);
                        if (top != null) {
                            BlockState topState = l.getBlockState(top);
                            int delay = 600 + (int)((radius + 1.0 - d) * 12.0) + l.random.nextInt(40);
                            if (!(d <= radius)) {
                                if (l.random.nextFloat() < 0.75F) {
                                    setTemp(l, top, rimBlock(style, l, topState), delay);
                                }

                                BlockPos above = top.above();
                                if (isPlant(l.getBlockState(above))) {
                                    setTemp(l, above, Blocks.AIR.defaultBlockState(), delay);
                                }
                            } else {
                                int h = (int)Math.round(depth * (1.0 - d / radius * (d / radius)) + 0.35);

                                for (int k = 0; k < h; k++) {
                                    BlockPos p = top.below(k);
                                    BlockState s = l.getBlockState(p);
                                    if (setTemp(l, p, Blocks.AIR.defaultBlockState(), delay + k * 4) && k == 0 && l.random.nextInt(3) == 0) {
                                        Px.send(
                                            l,
                                            new BlockParticleOption(ParticleTypes.BLOCK, s),
                                            (double)p.getX() + 0.5,
                                            (double)p.getY() + 0.8,
                                            (double)p.getZ() + 0.5,
                                            6,
                                            0.3,
                                            0.3,
                                            0.3,
                                            0.6
                                        );
                                    }
                                }

                                BlockPos above = top.above();
                                if (isPlant(l.getBlockState(above))) {
                                    setTemp(l, above, Blocks.AIR.defaultBlockState(), delay);
                                }

                                BlockPos floor = top.below(Math.max(0, h));
                                if (h > 0 && style != WorldImpact.Style.EARTH) {
                                    setTemp(l, floor, floorBlock(style, l), delay + 8);
                                }
                            }
                        }
                    }
                }
            }

            BlockState dirt = l.getBlockState(g);
            if (!dirt.isAir()) {
                Px.send(l, new BlockParticleOption(ParticleTypes.BLOCK, dirt), c.x, c.y + 0.5, c.z, (int)(60.0 * radius), radius * 0.5, 0.5, radius * 0.5, 0.9);
                Px.send(
                    l,
                    new BlockParticleOption(ParticleTypes.FALLING_DUST, dirt),
                    c.x,
                    c.y + 2.5,
                    c.z,
                    (int)(30.0 * radius),
                    radius * 0.7,
                    1.5,
                    radius * 0.7,
                    0.0
                );
            }

            switch (style) {
                case FIRE:
                    Px.send(l, ParticleTypes.LAVA, c.x, c.y + 0.3, c.z, 30, radius * 0.5, 0.2, radius * 0.5, 0.0);
                    break;
                case SAND:
                    Px.send(
                        l,
                        new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()),
                        c.x,
                        c.y + 3.0,
                        c.z,
                        120,
                        radius,
                        2.5,
                        radius,
                        0.0
                    );
                    break;
                case STAR:
                    Px.send(l, ParticleTypes.END_ROD, c.x, c.y + 0.5, c.z, 80, radius * 0.4, 1.0, radius * 0.4, 0.3);
                    break;
                case STORM:
                    Px.send(l, ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 0.5, c.z, 60, radius * 0.5, 0.5, radius * 0.5, 0.6);
            }
        }
    }

    @Nullable
    private static BlockPos surface(ServerLevel l, BlockPos col) {
        BlockPos p = col.above(2);

        for (int i = 0; i < 6; i++) {
            BlockState s = l.getBlockState(p);
            if (!s.isAir() && !isPlant(s) && s.isSolidRender(l, p)) {
                return p;
            }

            p = p.below();
        }

        return null;
    }

    private static BlockState rimBlock(WorldImpact.Style style, ServerLevel l, BlockState was) {
        return switch (style) {
            case FIRE -> l.random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            case SAND -> Blocks.SANDSTONE.defaultBlockState();
            case STAR -> l.random.nextInt(9) == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
            case STORM -> l.random.nextInt(3) == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
            default -> !was.is(BlockTags.DIRT) && !was.is(Blocks.GRASS_BLOCK)
            ? (l.random.nextBoolean() ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState())
            : Blocks.COARSE_DIRT.defaultBlockState();
        };
    }

    private static BlockState floorBlock(WorldImpact.Style style, ServerLevel l) {
        return switch (style) {
            case FIRE -> Blocks.MAGMA_BLOCK.defaultBlockState();
            case SAND -> Blocks.SANDSTONE.defaultBlockState();
            case STAR -> Blocks.COARSE_DIRT.defaultBlockState();
            default -> Blocks.COARSE_DIRT.defaultBlockState();
        };
    }

    public static void tornado(ServerLevel l, Entity caster, Vec3 c, double radius, double height, double strength, boolean outward, int t) {
        AABB box = new AABB(c.x - radius, c.y - 1.0, c.z - radius, c.x + radius, c.y + height, c.z + radius);
        Player owner = caster instanceof BeybladeEntity b ? b.getOwner() : null;

        for (Entity e : l.getEntities(caster, box, x -> x != owner && (!(x instanceof Player px) || !px.isSpectator() && !px.isCreative()))) {
            Vec3 rel = new Vec3(e.getX() - c.x, 0.0, e.getZ() - c.z);
            double d = rel.length();
            if (!(d > radius)) {
                Vec3 dir = d < 0.01 ? new Vec3(1.0, 0.0, 0.0) : rel.scale(1.0 / d);
                Vec3 tan = new Vec3(-dir.z, 0.0, dir.x);
                double k = strength * (1.0 - d / radius * 0.6);
                Vec3 v;
                if (outward) {
                    v = dir.scale(0.35 * k).add(tan.scale(0.2 * k)).add(0.0, 0.18 * k, 0.0);
                } else {
                    double lift = e.getY() < c.y + height * 0.8 ? 0.16 * k : -0.02;
                    v = dir.scale(-0.1 * k).add(tan.scale(0.32 * k)).add(0.0, lift, 0.0);
                }

                if (e instanceof BeybladeEntity) {
                    v = v.scale(0.5);
                }

                e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(v));
                e.hurtMarked = true;
                e.fallDistance = 0.0F;
                if (e instanceof ItemEntity) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0.0, 0.04, 0.0));
                }
            }
        }

        for (int i = 0; i < 6; i++) {
            double a = (double)t * 0.45 + (double)i * Math.PI / 3.0;
            double y = ((double)t * 0.7 + (double)i * 1.3) % height;
            double rr = radius * (0.35 + 0.65 * y / height);
            Px.send(l, ParticleTypes.CLOUD, c.x + Math.cos(a) * rr, c.y + y, c.z + Math.sin(a) * rr, 1, 0.05, 0.05, 0.05, 0.02);
        }

        if (t % 2 == 0) {
            Px.send(l, ParticleTypes.POOF, c.x, c.y + 0.2, c.z, 4, radius * 0.5, 0.1, radius * 0.5, 0.05);
        }

        if (t % 20 == 0) {
            sound(l, c, (SoundEvent)ModSounds.TORNADO.get(), 2.2F, 0.9F + l.random.nextFloat() * 0.2F);
        }

        if (t % 3 == 0) {
            for (int n = 0; n < 6; n++) {
                double a = l.random.nextDouble() * Math.PI * 2.0;
                double rr = l.random.nextDouble() * radius;
                BlockPos col = BlockPos.containing(c.x + Math.cos(a) * rr, c.y, c.z + Math.sin(a) * rr);

                for (int dy = 4; dy >= -2; dy--) {
                    BlockPos p = col.above(dy);
                    BlockState s = l.getBlockState(p);
                    if (isPlant(s) || s.is(BlockTags.LEAVES)) {
                        if (setTemp(l, p, Blocks.AIR.defaultBlockState(), 300 + l.random.nextInt(200))) {
                            Px.send(
                                l,
                                new BlockParticleOption(ParticleTypes.BLOCK, s),
                                (double)p.getX() + 0.5,
                                (double)p.getY() + 0.5,
                                (double)p.getZ() + 0.5,
                                8,
                                0.3,
                                0.3,
                                0.3,
                                0.4
                            );
                        }
                        break;
                    }
                }
            }
        }
    }

    public static void shockwave(ServerLevel l, Entity caster, Vec3 c, double radius) {
        sound(l, c, (SoundEvent)ModSounds.SHOCKWAVE.get(), 2.6F, 0.9F);
        if (!allowed(l)) {
            GroundMarkEntity.markOutside(l, c, 4, Math.min(3.5, 1.0 + radius * 0.25), 700);
        }

        int r = Mth.ceil(radius);

        for (int i = 0; i < 48; i++) {
            double a = (double)i / 48.0 * Math.PI * 2.0;
            Px.send(l, ParticleTypes.SWEEP_ATTACK, c.x + Math.cos(a) * radius * 0.8, c.y + 0.3, c.z + Math.sin(a) * radius * 0.8, 1, 0.0, 0.0, 0.0, 0.0);
            Px.send(l, ParticleTypes.CLOUD, c.x + Math.cos(a) * radius, c.y + 0.2, c.z + Math.sin(a) * radius, 1, 0.0, 0.0, 0.0, 0.05);
        }

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz <= r * r) {
                    for (int dy = -2; dy <= 3; dy++) {
                        BlockPos p = BlockPos.containing(c.x + (double)dx, c.y + (double)dy, c.z + (double)dz);
                        BlockState s = l.getBlockState(p);
                        if ((isPlant(s) || s.is(BlockTags.IMPERMEABLE) || s.is(Blocks.GLASS_PANE) || s.is(BlockTags.LEAVES) && dy >= 1)
                            && setTemp(l, p, Blocks.AIR.defaultBlockState(), 300 + l.random.nextInt(200))) {
                            Px.send(
                                l,
                                new BlockParticleOption(ParticleTypes.BLOCK, s),
                                (double)p.getX() + 0.5,
                                (double)p.getY() + 0.5,
                                (double)p.getZ() + 0.5,
                                5,
                                0.3,
                                0.3,
                                0.3,
                                0.3
                            );
                        }
                    }
                }
            }
        }

        Player owner = caster instanceof BeybladeEntity b ? b.getOwner() : null;

        for (Entity e : l.getEntities(caster, new AABB(c, c).inflate(radius, 3.0, radius), x -> x != owner)) {
            Vec3 rel = new Vec3(e.getX() - c.x, 0.0, e.getZ() - c.z);
            double d = rel.length();
            if (d < radius && d > 0.01 && (e instanceof LivingEntity || e instanceof ItemEntity)) {
                e.setDeltaMovement(e.getDeltaMovement().add(rel.scale(0.6 / d * (1.0 - d / radius))).add(0.0, 0.25, 0.0));
                e.hurtMarked = true;
            }
        }
    }

    public static void flatten(ServerLevel l, Vec3 c, double radius) {
        int r = Mth.ceil(radius);

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (!((double)(dx * dx + dz * dz) > radius * radius)) {
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos p = BlockPos.containing(c.x + (double)dx, c.y + (double)dy, c.z + (double)dz);
                        BlockState s = l.getBlockState(p);
                        if (isPlant(s) && setTemp(l, p, Blocks.AIR.defaultBlockState(), 300 + l.random.nextInt(200))) {
                            Px.send(
                                l,
                                new BlockParticleOption(ParticleTypes.BLOCK, s),
                                (double)p.getX() + 0.5,
                                (double)p.getY() + 0.3,
                                (double)p.getZ() + 0.5,
                                4,
                                0.3,
                                0.1,
                                0.3,
                                0.3
                            );
                        }
                    }
                }
            }
        }
    }

    public static void field(ServerLevel l, Vec3 c, double radius, WorldImpact.Style style, int perTick) {
        if (!allowed(l)) {
            GroundMarkEntity.markOutside(l, c, style == WorldImpact.Style.SAND ? 1 : (style == WorldImpact.Style.FIRE ? 2 : 4), radius + 0.5, 600);
        } else {
            for (int n = 0; n < perTick; n++) {
                double a = l.random.nextDouble() * Math.PI * 2.0;
                double rr = Math.sqrt(l.random.nextDouble()) * radius;
                BlockPos top = surface(l, BlockPos.containing(c.x + Math.cos(a) * rr, c.y, c.z + Math.sin(a) * rr));
                if (top != null) {
                    BlockState to = switch (style) {
                        case FIRE -> l.random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
                        case SAND -> Blocks.SAND.defaultBlockState();
                        case STAR -> Blocks.CALCITE.defaultBlockState();
                        default -> Blocks.COARSE_DIRT.defaultBlockState();
                    };
                    BlockPos above = top.above();
                    if (isPlant(l.getBlockState(above))) {
                        setTemp(l, above, Blocks.AIR.defaultBlockState(), 600);
                    }

                    if (setTemp(l, top, to, 600 + l.random.nextInt(120))) {
                        Px.send(
                            l,
                            new BlockParticleOption(ParticleTypes.BLOCK, to),
                            (double)top.getX() + 0.5,
                            (double)top.getY() + 1.0,
                            (double)top.getZ() + 0.5,
                            4,
                            0.3,
                            0.1,
                            0.3,
                            0.1
                        );
                        if (style == WorldImpact.Style.FIRE) {
                            Px.send(
                                l, ParticleTypes.FLAME, (double)top.getX() + 0.5, (double)top.getY() + 1.1, (double)top.getZ() + 0.5, 2, 0.2, 0.05, 0.2, 0.02
                            );
                        }
                    }
                }
            }
        }
    }

    public static void pillar(ServerLevel l, Vec3 c, double radius, double height, WorldImpact.Style style, int t) {
        for (int i = 0; i < 10; i++) {
            double a = (double)t * 0.6 + (double)i * Math.PI * 0.2;
            double y = ((double)t * 0.9 + (double)i * 0.9) % height;
            double rr = radius * (0.6 + 0.4 * Math.sin(y));
            double x = c.x + Math.cos(a) * rr;
            double z = c.z + Math.sin(a) * rr;
            switch (style) {
                case FIRE:
                    Px.send(l, ParticleTypes.FLAME, x, c.y + y, z, 2, 0.05, 0.05, 0.05, 0.02);
                    break;
                case SAND:
                    Px.send(l, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), x, c.y + y, z, 2, 0.1, 0.1, 0.1, 0.1);
                    break;
                case STAR:
                    Px.send(l, ParticleTypes.END_ROD, x, c.y + y, z, 1, 0.05, 0.05, 0.05, 0.01);
                    break;
                default:
                    Px.send(l, ParticleTypes.CLOUD, x, c.y + y, z, 1, 0.05, 0.05, 0.05, 0.01);
            }
        }
    }

    private static record Change(BlockState old, BlockState now, long restoreAt) {
    }

    public static enum Style {
        EARTH,
        FIRE,
        SAND,
        STAR,
        STORM;
    }
}
