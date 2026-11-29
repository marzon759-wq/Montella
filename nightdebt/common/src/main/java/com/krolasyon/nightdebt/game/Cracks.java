package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.entity.CrackEntity;
import com.krolasyon.nightdebt.entity.EchoEntity;
import com.krolasyon.nightdebt.registry.ModBlocks;
import com.krolasyon.nightdebt.registry.ModEntities;
import com.krolasyon.nightdebt.registry.ModItems;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.story.Story;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Crack Shadows: pieces of night standing in the daylight. They open where the debt is heavy; inside them torches die,
 * sound dies, and things of the dark walk about at noon. Some of them hold a faded copy of a house you built. A Seal
 * Lantern set down inside one closes it, and leaves shards of night behind.
 */
public final class Cracks {
    private Cracks() {}

    static final int CLOSE_TICKS = 200;

    public static List<CrackEntity> around(ServerLevel l, Vec3 at, double r) {
        return l.getEntitiesOfClass(CrackEntity.class, new AABB(at, at).inflate(r), e -> e.isAlive());
    }

    /** the crack a point stands in, if any */
    public static CrackEntity at(ServerLevel l, Vec3 p) {
        for (CrackEntity c : around(l, p, 24)) if (c.contains(p.x, p.y, p.z)) return c;
        return null;
    }

    /** open a crack, on the ground near a place */
    public static CrackEntity open(ServerLevel l, double x, double z, boolean house, ServerPlayer owner) {
        int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        CrackEntity c = ModEntities.CRACK.get().create(l);
        if (c == null) return null;
        c.moveTo(Mth.floor(x) + 0.5, y + 1, Mth.floor(z) + 0.5, 0, 0);
        c.radius(house ? 13f : 8f + l.random.nextFloat() * 3f);
        c.house = house;
        l.addFreshEntity(c);
        l.playSound(null, c.getX(), c.getY(), c.getZ(), ModSounds.get("crack_open"), SoundSource.AMBIENT, 4f, 0.8f);
        if (house && owner != null) {
            BlockPos at = BlockPos.containing(c.getX(), y, c.getZ());
            BlockPos door = Sets.memoryHouse(l, at, owner);
            // and who you were, standing at its door
            EchoEntity e = ModEntities.ECHO.get().create(l);
            if (e != null) {
                e.moveTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5, l.random.nextFloat() * 360, 0);
                e.restrictTo(door, 6);
                e.addTag("nightdebt_keep");
                e.setPersistenceRequired();
                l.addFreshEntity(e);
            }
        }
        NightDebt.LOG.info("[CRACK] opened at {} {} {} house={}", c.getBlockX(), c.getBlockY(), c.getBlockZ(), house);
        return c;
    }

    public static void tick(CrackEntity c) {
        ServerLevel l = (ServerLevel) c.level();
        float r = c.radius();
        BlockPos cp = c.blockPosition();
        if (c.b() > 0) {
            c.b(c.b() + 1);
            if (c.b() % 10 == 0) l.sendParticles(ParticleTypes.END_ROD, c.getX(), c.getY() + 1, c.getZ(), 6, r * 0.4, 1.5, r * 0.4, 0.05);
            if (c.b() >= CLOSE_TICKS) shut(c);
            return;
        }
        // the light goes out in it
        if (c.age % 20 == 3) killLights(l, c);
        if (c.age % 10 == 0) {
            if (Lanterns.near(l, cp, (int) Math.max(3, r - 1), null) != null) beginClose(c);
            l.sendParticles(ParticleTypes.SQUID_INK, c.getX(), c.getY() + 0.5, c.getZ(), 4, r * 0.5, 1.2, r * 0.5, 0.005);
        }
        if (c.age % 80 == 0) for (ServerPlayer p : l.players()) if (p.distanceToSqr(c) < (r + 16) * (r + 16))
            l.playSound(null, c.getX(), c.getY(), c.getZ(), ModSounds.get("crack_hum"), SoundSource.AMBIENT, 1.2f, 0.9f + l.random.nextFloat() * 0.1f);
        // the ground round it rots: the grass dies, the flowers go, night stone comes up through the soil
        if (c.age % 60 == 30) rot(l, c);
        // the dark's own come up into it, at noon too
        if (c.age % 300 == 150) {
            ServerPlayer p = (ServerPlayer) l.getNearestPlayer(c, 48);
            if (p != null && !Story.talking(p)) {
                int have = l.getEntitiesOfClass(Mob.class, c.getBoundingBox().inflate(r), m -> m.getTags().contains("nightdebt_crack")).size();
                if (have < 2 + Debt.debt(p) / 3) spawnInside(l, c, p);
            }
        }
        // left alone long enough, far from everyone, it sinks back
        if (c.age > 20 * 60 * 25 && l.getNearestPlayer(c, 160) == null) shut(c);
    }

    static void rot(ServerLevel l, CrackEntity c) {
        float r = c.radius() * 1.4f;
        for (int k = 0; k < 4; k++) {
            double a = l.random.nextDouble() * Math.PI * 2, d = Math.sqrt(l.random.nextDouble()) * r;
            int x = Mth.floor(c.getX() + Math.cos(a) * d), z = Mth.floor(c.getZ() + Math.sin(a) * d);
            int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            BlockPos g = new BlockPos(x, y, z);
            BlockState s = l.getBlockState(g);
            BlockState above = l.getBlockState(g.above());
            if (!above.isAir() && above.canBeReplaced()) l.setBlock(g.above(), Blocks.AIR.defaultBlockState(), 3);
            if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL)) {
                BlockState to = l.random.nextInt(10) == 0 ? ModBlocks.NIGHT_STONE.get().defaultBlockState()
                        : l.random.nextBoolean() ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.ROOTED_DIRT.defaultBlockState();
                l.setBlock(g, to, 3);
            }
        }
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(c) < (r + 6) * (r + 6) && c.age > 1200 && Story.once(p, "saw_rot")) Story.say(p, "think.rot");
    }

    static void spawnInside(ServerLevel l, CrackEntity c, ServerPlayer p) {
        float r = c.radius() * 0.7f;
        double a = l.random.nextDouble() * Math.PI * 2;
        double x = c.getX() + Math.cos(a) * r * l.random.nextDouble(), z = c.getZ() + Math.sin(a) * r * l.random.nextDouble();
        int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        EntityType<? extends Mob> t = switch (l.random.nextInt(4)) {
            case 0 -> EntityType.SKELETON;
            case 1 -> EntityType.SPIDER;
            case 2 -> ModEntities.ECHO.get();
            default -> EntityType.ZOMBIE;
        };
        Mob m = t.create(l);
        if (m == null) return;
        m.moveTo(x, y, z, l.random.nextFloat() * 360, 0);
        m.addTag("nightdebt_crack");
        m.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 10, 0, false, false));
        if (t == EntityType.SKELETON) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.BOW));
        l.addFreshEntity(m);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 1, z, 12, 0.3, 0.6, 0.3, 0.01);
    }

    static void killLights(ServerLevel l, CrackEntity c) {
        int r = (int) Math.ceil(c.radius());
        BlockPos cp = c.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = -6; y <= 8; y++)
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) {
                    m.set(cp.getX() + x, cp.getY() + y, cp.getZ() + z);
                    if (!c.contains(m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5)) continue;
                    BlockState s = l.getBlockState(m);
                    int kind = -1;
                    BlockState dead = null;
                    if (s.is(Blocks.TORCH) || s.is(Blocks.SOUL_TORCH)) { kind = s.is(Blocks.TORCH) ? 0 : 2; dead = ModBlocks.DEAD_TORCH.get().defaultBlockState(); }
                    else if (s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH)) {
                        kind = (s.is(Blocks.WALL_TORCH) ? 10 : 20) + s.getValue(WallTorchBlock.FACING).get2DDataValue();
                        dead = ModBlocks.DEAD_WALL_TORCH.get().defaultBlockState().setValue(com.krolasyon.nightdebt.block.FacingBlock.FACING, s.getValue(WallTorchBlock.FACING));
                    } else if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) {
                        l.setBlock(m, s.setValue(CampfireBlock.LIT, false), 3);
                        continue;
                    }
                    if (dead == null) continue;
                    c.deadTorches.add(m.immutable());
                    c.torchKinds.add(kind);
                    l.setBlock(m, dead, 3);
                    l.sendParticles(ParticleTypes.SMOKE, m.getX() + 0.5, m.getY() + 0.7, m.getZ() + 0.5, 6, 0.05, 0.1, 0.05, 0.01);
                }
    }

    public static void beginClose(CrackEntity c) {
        if (c.b() > 0) return;
        c.b(1);
        ServerLevel l = (ServerLevel) c.level();
        l.playSound(null, c.getX(), c.getY(), c.getZ(), ModSounds.get("seal"), SoundSource.BLOCKS, 3f, 1f);
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(c) < 40 * 40) Story.say(p, "think.sealed");
    }

    static void shut(CrackEntity c) {
        ServerLevel l = (ServerLevel) c.level();
        for (int i = 0; i < c.deadTorches.size(); i++) {
            BlockPos p = c.deadTorches.get(i);
            int k = c.torchKinds.get(i);
            BlockState s = l.getBlockState(p);
            if (!s.is(ModBlocks.DEAD_TORCH.get()) && !s.is(ModBlocks.DEAD_WALL_TORCH.get())) continue;
            BlockState back = k == 0 ? Blocks.TORCH.defaultBlockState() : k == 2 ? Blocks.SOUL_TORCH.defaultBlockState()
                    : (k < 20 ? Blocks.WALL_TORCH : Blocks.SOUL_WALL_TORCH).defaultBlockState()
                    .setValue(WallTorchBlock.FACING, net.minecraft.core.Direction.from2DDataValue(k % 10));
            l.setBlock(p, back, 3);
        }
        for (Mob m : l.getEntitiesOfClass(Mob.class, c.getBoundingBox().inflate(c.radius() + 4), m -> m.getTags().contains("nightdebt_crack"))) {
            l.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 10, 0.3, 0.5, 0.3, 0.01);
            m.discard();
        }
        boolean sealed = c.b() >= CLOSE_TICKS;
        if (sealed) {
            for (int i = 0; i < 2; i++) {
                ItemEntity ie = new ItemEntity(l, c.getX(), c.getY() + 0.5, c.getZ(), new ItemStack(ModItems.NIGHT_SHARD.get()));
                l.addFreshEntity(ie);
            }
            ServerPlayer p = (ServerPlayer) l.getNearestPlayer(c, 64);
            if (p != null) Story.onSealed(p);
        }
        NightDebt.LOG.info("[CRACK] shut at {} sealed={}", c.blockPosition(), sealed);
        c.discard();
    }

    /** once a second, while the cracks are part of the story: keep as many open as the debt calls for */
    public static void director(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        if (l.dimension() != net.minecraft.world.level.Level.OVERWORLD || Story.talking(p)) return;
        int want = Math.min(5, 1 + Debt.debt(p) / 2);
        int have = around(l, p.position(), 200).size();
        if (have >= want || l.random.nextInt(25) != 0) return;
        long t = l.getDayTime() % 24000L;
        if (t > 12500 && t < 23500 && l.random.nextInt(3) != 0) return;
        double a = l.random.nextDouble() * Math.PI * 2, d = 45 + l.random.nextDouble() * 45;
        double x = p.getX() + Math.cos(a) * d, z = p.getZ() + Math.sin(a) * d;
        if (!l.getFluidState(BlockPos.containing(x, Sets.height(l, Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) - 1, z)).isEmpty()) return;
        open(l, x, z, l.random.nextInt(4) == 0, p);
    }
}
