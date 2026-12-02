package com.krolasyon.bloodsea2.story;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.entity.ActorEntity;
import com.krolasyon.bloodsea2.entity.PipEntity;
import com.krolasyon.bloodsea2.game.Blood;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.registry.ModBlocks;
import com.krolasyon.bloodsea2.registry.ModItems;
import com.krolasyon.bloodsea2.registry.ModProps;
import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.world.Noise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Inside the Leviathan. A gullet of flesh that runs down and on, a chamber of the bones of everything it swallowed
 * before, and off to one side - where nothing white should be - a clean white hospital room with a man in a chair.
 * At the end, its heart. It is a real place you walk through; the stomach squeezes behind you as you go.
 *
 * Built under the open sea far to the east, in the stone, a slice at a time while the players sail to the Deep.
 */
public final class Stomach {
    private Stomach() {}

    /** where it is: local x runs along the gullet from 0 (where you land) to LEN (the heart) */
    public static final int OX = 3000, OY = -40, OZ = 0, LEN = 150;
    /** the side passage to the white room leaves the gullet here */
    static final int ROOM_X = 96;
    static final int HEART_X = 136;

    static double cz(double x) { return 10 * Math.sin(x / 23.0); }
    static double cy(double x) { return 3 * Math.sin(x / 17.0) - Math.max(0, x - 100) * 0.12; }
    static double r(double x) { return 4.6 + 1.3 * Math.sin(x / 7.0); }

    /** inside (<0) or outside: the gullet, the chambers, the passage */
    static double field(double x, double y, double z) {
        double ty = cy(x), tz = cz(x);
        double f = Math.sqrt((y - ty) * (y - ty) * 1.4 + (z - tz) * (z - tz)) - r(x);
        f = Math.min(f, sphere(x, y, z, 4, 1, 8.5, 9));                  // where you land
        f = Math.min(f, sphere(x, y, z, 60, 0, 11, 11.5));               // the bone chamber
        f = Math.min(f, sphere(x, y, z, HEART_X, 1, 13, 13.5));          // the heart's chamber
        // the side passage toward the white room: narrowing as it goes
        double px = ROOM_X, pz0 = cz(ROOM_X);
        if (z < pz0 && z > pz0 - 22) {
            double t = (pz0 - z) / 22.0;
            double rr = 3.2 - t * 0.9;
            f = Math.min(f, Math.sqrt((x - px) * (x - px) + (y - cy(px) + 1) * (y - cy(px) + 1) * 1.6) - rr);
        }
        if (x < 0 || x > LEN + 6) f = Math.max(f, 0.5);
        return f + Noise.value(x * 1.0, z + y * 3, 4, 77) * 0.8;
    }

    static double sphere(double x, double y, double z, double cx, double dy, double R, double Rz) {
        double ty = cy(cx) + dy, tz = cz(cx);
        return Math.sqrt((x - cx) * (x - cx) + (y - ty) * (y - ty) * 1.6 + (z - tz) * (z - tz) * (R / Rz) * (R / Rz)) - R;
    }

    static BlockPos at(int lx, int ly, int lz) { return new BlockPos(OX + lx, OY + ly, OZ + lz); }

    /** the white room: its middle, on its floor */
    static BlockPos room() { return at(ROOM_X, (int) Math.floor(cy(ROOM_X)) - 2, (int) Math.floor(cz(ROOM_X)) - 27); }

    // ================================================================== building it
    private static int buildX = -1;
    private static boolean built;

    public static void build(MinecraftServer s) {
        if (Story.world(s).getBoolean("stomach_built")) { built = true; return; }
        if (buildX < 0) buildX = -8;
    }

    public static boolean ready(MinecraftServer s) { return built || Story.world(s).getBoolean("stomach_built"); }

    static void serverTick(MinecraftServer s) {
        if (buildX >= -8 && !built) {
            ServerLevel l = Story.sea(s);
            for (int k = 0; k < 2 && buildX <= LEN + 8; k++) slice(l, buildX++);
            if (buildX > LEN + 8) {
                furnish(l);
                built = true;
                buildX = -1;
                Story.world(s).putBoolean("stomach_built", true);
                BloodSea2.LOG.info("[STOMACH] built");
            }
        }
        if (Story.stage(s).equals("stomach") && s.getTickCount() % 5 == 0) tick(s);
    }

    private static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static void slice(ServerLevel l, int x) {
        l.getChunk(new BlockPos(OX + x, OY, OZ));
        BlockState flesh = ModBlocks.FLESH.get().defaultBlockState(), clot = ModBlocks.CLOT.get().defaultBlockState();
        for (int z = -40; z <= 24; z++) {
            l.getChunk(new BlockPos(OX + x, OY, OZ + z));
            for (int y = -22; y <= 20; y++) {
                double f = field(x, y, z);
                if (f > 3) continue;
                BlockPos p = at(x, y, z);
                if (f < 0) {
                    set(l, p, Blocks.AIR.defaultBlockState());
                    continue;
                }
                double n = Noise.rand(OX + x, y * 131 + z, 51);
                BlockState w = n < 0.1 ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : n < 0.13 ? clot : n < 0.137 ? Blocks.SHROOMLIGHT.defaultBlockState() : flesh;
                if (f < 1.2 && Noise.rand(OX + x, y * 7 + z, 52) < 0.02) w = Blocks.BONE_BLOCK.defaultBlockState();
                set(l, p, w);
            }
        }
        // the floor: bones, the wet of it, and veins hanging
        for (int z = -40; z <= 24; z++)
            for (int y = -21; y <= 19; y++) {
                if (field(x, y, z) >= 0 || field(x, y - 1, z) < 0) continue;
                double n = Noise.rand(OX + x, z * 17 + y, 53);
                BlockPos p = at(x, y, z);
                if (n < 0.06) set(l, p, prop(pick(n * 100), x + z));
                else if (n < 0.08) set(l, p.below(), clot);
                // something above: a vein hanging down
                if (field(x, y + 1, z) < 0 && field(x, y + 4, z) >= 0 && Noise.rand(OX + x, z, 54) < 0.03)
                    set(l, p.above(3), Blocks.WEEPING_VINES_PLANT.defaultBlockState());
            }
    }

    static final String[] PROPS = {"skull", "skull_side", "ribs", "bone_pile", "hand", "spine", "skeleton", "ribcage", "skull_heap"};

    static String pick(double n) { return PROPS[(int) Math.floor(n) % PROPS.length]; }

    static BlockState prop(String name, int salt) {
        Direction[] d = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        return ModProps.get(name).defaultBlockState().setValue(com.krolasyon.bloodsea2.block.BonePropBlock.FACING, d[Math.floorMod(salt, 4)]);
    }

    /** the things in it: the white room, the heart, what it ate */
    static void furnish(ServerLevel l) {
        whiteRoom(l);
        heart(l);
        // in the bone chamber: the ones it ate before, standing, facing the walls
        for (int k = 0; k < 14; k++) {
            int x = 60 + (int) ((Noise.rand(k, 1, 60) - 0.5) * 16), z = (int) cz(60) + (int) ((Noise.rand(k, 2, 60) - 0.5) * 16);
            BlockPos f = floorAt(l, x, z);
            if (f != null) set(l, f, prop(k % 3 == 0 ? "skull_heap" : k % 3 == 1 ? "skeleton" : "ribcage", k));
        }
        // a raft: Elias' raft, from before, broken across the chamber
        for (int i = -3; i <= 3; i++) {
            BlockPos f = floorAt(l, 52 + i, (int) cz(52) + 3 + (i % 2));
            if (f != null) set(l, f, i == 0 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X) : Blocks.SPRUCE_SLAB.defaultBlockState());
        }
    }

    static BlockPos floorAt(ServerLevel l, int x, int z) {
        for (int y = 19; y >= -21; y--) if (field(x, y, z) < 0 && field(x, y - 1, z) >= 0) return at(x, y, z);
        return null;
    }

    /** a small white room: a bed, a monitor, a drip, a window full of light, two chairs */
    static void whiteRoom(ServerLevel l) {
        BlockPos o = room();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = -5; x <= 5; x++) for (int y = -1; y <= 5; y++) for (int z = -5; z <= 5; z++) {
            boolean shell = Math.abs(x) == 5 || Math.abs(z) == 5 || y == -1 || y == 5;
            set(l, o.offset(x, y, z), shell ? white : air);
        }
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) set(l, o.offset(x, -1, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int x = -2; x <= 2; x += 2) set(l, o.offset(x, 5, 0), Blocks.SEA_LANTERN.defaultBlockState());
        // the doorway, toward the gullet (north side is +z here: the passage comes from +z)
        for (int y = 0; y <= 2; y++) set(l, o.offset(0, y, 5), air);
        for (int y = 0; y <= 2; y++) for (int z = 6; z <= 10; z++) for (int x = -1; x <= 1; x++) {
            // the passage just outside the door turns from flesh to tile
            BlockPos q = o.offset(x, y, z);
            if (Math.abs(x) <= 0 || y < 2) set(l, q, air);
        }
        for (int z = 6; z <= 10; z++) for (int x = -1; x <= 1; x++)
            set(l, o.offset(x, -1, z), Noise.rand(x, z, 61) < (10 - z) / 5.0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : ModBlocks.FLESH.get().defaultBlockState());
        // the bed (white), the window of white light behind it
        set(l, o.offset(-2, 0, -3), Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        set(l, o.offset(-2, 0, -2), Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        for (int x = -3; x <= 1; x++) for (int y = 1; y <= 3; y++) {
            set(l, o.offset(x, y, -5), Blocks.WHITE_STAINED_GLASS.defaultBlockState());
            set(l, o.offset(x, y, -6), Blocks.SEA_LANTERN.defaultBlockState());
        }
        // the monitor and the drip
        set(l, o.offset(-4, 0, -3), Blocks.IRON_BARS.defaultBlockState());
        set(l, o.offset(-4, 1, -3), Blocks.BLACK_CONCRETE.defaultBlockState());
        set(l, o.offset(-3, 0, -1), Blocks.IRON_BARS.defaultBlockState());
        set(l, o.offset(-3, 1, -1), Blocks.IRON_BARS.defaultBlockState());
        set(l, o.offset(-3, 2, -1), Blocks.END_ROD.defaultBlockState());
        // the two chairs, by the bed: his, and an empty one
        set(l, o.offset(0, 0, -2), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        set(l, o.offset(0, 0, 0), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        set(l, o.offset(3, 0, -4), Blocks.OAK_SLAB.defaultBlockState());
        set(l, o.offset(3, 1, -4), Blocks.POTTED_POPPY.defaultBlockState());
    }

    public static BlockPos landing() { return at(5, (int) cy(5), (int) cz(5)); }

    public static BlockPos roomPos() { return room(); }

    public static BlockPos heartPos() { return heartCentre(); }

    /** the floor just in front of the heart */
    public static BlockPos heartFront(ServerLevel l) {
        BlockPos f = floorAt(l, HEART_X - 3, (int) cz(HEART_X) + 4);
        return f == null ? heartCentre().west(5) : f;
    }

    static BlockPos chair() { return room().offset(0, 0, 0); }

    /** sitting on the chamber's floor, half sunk into it, so it can be reached */
    static BlockPos heartCentre() {
        BlockPos f = floorAt(null, HEART_X + 3, (int) Math.floor(cz(HEART_X)));
        return f != null ? f.above(2) : at(HEART_X + 3, (int) Math.floor(cy(HEART_X)) - 6, (int) Math.floor(cz(HEART_X)));
    }

    /** its heart: a great knot of red, veined, beating, with a pool of blood before it */
    static void heart(ServerLevel l) {
        BlockPos c = heartCentre();
        for (int x = -6; x <= 6; x++) for (int y = -6; y <= 7; y++) for (int z = -6; z <= 6; z++) {
            double d = Math.sqrt(x * x * 1.1 + (y - 0.5) * (y - 0.5) * 0.8 + z * z);
            double n = Noise.value(x, y * 3 + z, 2.5, 70) * 0.9;
            if (d + n < 4.6) set(l, c.offset(x, y, z), d < 3.5 ? ModBlocks.HEART.get().defaultBlockState()
                    : Noise.rand(x, y * 9 + z, 71) < 0.3 ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : ModBlocks.HEART.get().defaultBlockState());
            // great vessels up into the roof
            if ((Math.abs(x - 1) + Math.abs(z)) <= 1 && y > 3) set(l, c.offset(x, y, z), Blocks.CRIMSON_HYPHAE.defaultBlockState());
            if ((Math.abs(x + 2) + Math.abs(z - 1)) <= 1 && y > 3) set(l, c.offset(x, y, z), Blocks.CRIMSON_HYPHAE.defaultBlockState());
        }
        // the pool, in front of it (toward where you come from)
        BlockState blood = ModBlocks.BLOOD.get().defaultBlockState();
        BlockPos f = floorAt(l, HEART_X - 8, (int) cz(HEART_X));
        if (f != null) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            if (x * x + z * z > 10) continue;
            BlockPos q = f.offset(x, -1, z);
            set(l, q.below(), ModBlocks.FLESH.get().defaultBlockState());
            set(l, q, blood);
            set(l, q.above(), Blocks.AIR.defaultBlockState());
        }
        if (f != null) {
            CompoundTag w = Story.world(l.getServer());
            w.putInt("pool_x", f.getX()); w.putInt("pool_y", f.getY() - 1); w.putInt("pool_z", f.getZ());
        }
    }

    // ================================================================== going in
    public static void enterAll(MinecraftServer s) {
        if (!ready(s)) {
            // not finished yet (a very fast crossing): wait for it in the dark
            Story.later(20, () -> enterAll(s));
            return;
        }
        Story.stage(s, "stomach");
        CompoundTag w = Story.world(s);
        w.putInt("wave", 0);
        w.putInt("stomach_t", 0);
        ServerLevel l = Story.sea(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) arrive(p);
        // Pip comes too, and Elias is where he has always been
        PipEntity pip = Story.pip(l);
        BlockPos land = floorAt(l, 6, (int) cz(6));
        if (pip != null && land != null) {
            pip.stopRiding();
            pip.teleportTo(land.getX() + 1.5, land.getY() + 0.1, land.getZ() + 0.5);
            pip.walkToStory(new net.minecraft.world.phys.Vec3(room().getX() + 0.5, room().getY(), room().getZ() + 3.5));
        }
        BlockPos ch = room().offset(0, 0, -2);
        ActorEntity e = Story.actor(l, ch.getX() + 0.5, ch.getY() + 0.8, ch.getZ() + 0.5, 90f, "sit");
        if (e != null) e.addTag("bloodsea2_elias");
        Story.obj(s, "stomach", "", at(HEART_X, (int) cy(HEART_X), (int) cz(HEART_X)));
        Story.later(80, () -> Story.lines(s, 20, "m.1", "m.2"));
        Story.later(400, () -> Story.cardAll(s, "stomach"));
        // the Drowned it ate, standing in the bone chamber with their backs to you
        for (int k = 0; k < 3; k++) {
            BlockPos q = floorAt(l, 56 + k * 4, (int) cz(60) + (k - 1) * 5);
            if (q != null) com.krolasyon.bloodsea2.game.Creatures.spawnDrowned(l, q.getX() + 0.5, q.getY(), q.getZ() + 0.5, k * 120f, true);
        }
    }

    public static void arrive(ServerPlayer p) {
        ServerLevel l = Story.sea(p.server);
        BlockPos land = floorAt(l, 4 + l.random.nextInt(3), (int) cz(5) + l.random.nextInt(3) - 1);
        if (land == null) land = at(4, 0, 0);
        if (p.isPassenger()) p.stopRiding();
        p.teleportTo(l, land.getX() + 0.5, land.getY() + 0.1, land.getZ() + 0.5, -90f, 20f);
        p.setRespawnPosition(com.krolasyon.bloodsea2.game.SeaEvents.SEA, land, -90f, true, false);
        Story.fade(p, 0x000000, 1, 40, 80);
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, false));
        Story.sendObj(p);
    }

    static double local(ServerPlayer p) { return p.getX() - OX; }

    public static boolean inside(ServerPlayer p) { return Math.abs(p.getX() - OX - LEN / 2.0) < LEN / 2.0 + 20 && Math.abs(p.getZ() - OZ) < 60 && p.getY() < 10; }

    // ================================================================== while inside: it squeezes behind you
    static void tick(MinecraftServer s) {
        CompoundTag w = Story.world(s);
        int t = w.getInt("stomach_t") + 5;
        w.putInt("stomach_t", t);
        ServerLevel l = Story.sea(s);
        // the wave of digestion starts after a minute and walks up the gullet, as far as the white room's passage
        double wave = Math.min(ROOM_X - 6, (t - 1200) * 0.05);
        if (t % 900 == 0) for (ServerPlayer p : Story.players(s)) {
            Story.shake(p, 50);
            l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("stomach"), SoundSource.HOSTILE, 2f, 0.7f + l.random.nextFloat() * 0.2f);
        }
        if (t % 80 == 0) for (ServerPlayer p : Story.players(s))
            l.playSound(null, heartCentre(), ModSounds.get("lev_heartbeat"), SoundSource.HOSTILE, 3f, 0.9f);
        if (t == 1200) Story.sayAll(s, "m.wave");
        if (wave > 0 && t % 10 == 0) {
            int wx = (int) wave;
            for (int dz = -6; dz <= 6; dz += 2) for (int dy = -4; dy <= 4; dy += 2)
                l.sendParticles(ParticleTypes.DRIPPING_LAVA, OX + wx, OY + cy(wx) + dy, OZ + cz(wx) + dz, 2, 0.5, 0.5, 0.5, 0);
            l.playSound(null, OX + wx, OY + cy(wx), OZ + cz(wx), ModSounds.get("blood_splash"), SoundSource.HOSTILE, 1.5f, 0.5f);
        }
        for (ServerPlayer p : Story.players(s)) {
            if (!inside(p)) continue;
            double x = local(p);
            if (wave > 0 && x < wave && t % 20 == 0) {
                p.hurt(p.damageSources().magic(), 3f);
                Blood.add(p, 4);
                Net.toPlayer(p, Msg.of("bar").s("key", "bs2.bar.acid").s("a", ""));
            }
            if (x > ROOM_X - 6 && x < ROOM_X + 6 && p.getZ() < OZ + cz(ROOM_X) - 4 && Story.once(s, "white_room")) {
                Story.sayAll(s, "m.white");
                l.playSound(null, room(), ModSounds.get("monitor_beep"), SoundSource.BLOCKS, 1.5f, 1f);
            }
            if (x > HEART_X - 16 && Story.once(s, "heart")) {
                Story.sayAll(s, "m.heart");
                Story.later(Lines.ticks("m.heart") + 20, () -> Story.cardAll(s, "end"));
            }
            // the pool by the heart
            if (w.contains("pool_x") && Math.abs(p.getX() - w.getInt("pool_x") - 0.5) < 3.2 && Math.abs(p.getZ() - w.getInt("pool_z") - 0.5) < 3.2
                    && p.getY() < w.getInt("pool_y") + 1.2) {
                if (Blood.level(p) >= 100) Endings.begin(s, "tide", p);
                else if (t % 20 == 0) {
                    p.hurt(p.damageSources().magic(), 2f);
                    Net.toPlayer(p, Msg.of("bar").s("key", "bs2.bar.pool").s("a", String.valueOf((int) Blood.level(p))));
                }
            }
        }
        // the monitor in the white room, beeping on
        if (t % 40 == 0) l.playSound(null, room(), ModSounds.get("monitor_beep"), SoundSource.BLOCKS, 0.7f, 1f);
    }

    // ================================================================== what can be done in here
    static boolean use(ServerPlayer p, BlockPos pos) {
        MinecraftServer s = p.server;
        if (!Story.stage(s).equals("stomach")) return false;
        Block b = p.level().getBlockState(pos).getBlock();
        if (b == ModBlocks.HEART.get()) {
            BloodSea2.LOG.info("[STOMACH] heart touched by {} holding {}", p.getName().getString(), p.getMainHandItem());
            if (p.getMainHandItem().is(ModItems.FLAME.get()) || p.getOffhandItem().is(ModItems.FLAME.get())) {
                Endings.begin(s, "shore", p);
            } else {
                p.level().playSound(null, pos, ModSounds.get("lev_heartbeat"), SoundSource.HOSTILE, 3f, 1.2f);
                Net.toPlayer(p, Msg.of("bar").s("key", "bs2.bar.heart").s("a", ""));
            }
            return true;
        }
        if (pos.equals(chair())) {
            Endings.begin(s, "white", p);
            return true;
        }
        return false;
    }

    /** speaking to Elias */
    public static void talk(ServerPlayer p, ActorEntity e) {
        CompoundTag w = Story.world(p.server);
        int n = w.getInt("elias_talk");
        w.putInt("elias_talk", n + 1);
        String k = n == 0 ? "e.1" : n == 1 ? "e.2" : n == 2 ? "e.3" : "e.4";
        Story.sayAll(p.server, k);
        p.level().playSound(null, e.getX(), e.getY() + 1, e.getZ(), SoundEvents.CAT_PURR, SoundSource.NEUTRAL, 0.6f, 1f);
        BloodSea2.LOG.info("[STORY] Elias spoken to ({})", n + 1);
        if (n == 0) Story.later(Lines.ticks(k) + 30, () -> Story.cardAll(p.server, "elias"));
    }

    static boolean near(ServerPlayer p, AABB box) { return box.contains(p.position()); }
}
