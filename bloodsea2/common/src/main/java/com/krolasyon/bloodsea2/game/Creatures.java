package com.krolasyon.bloodsea2.game;

import com.krolasyon.bloodsea2.entity.*;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.registry.ModBlocks;
import com.krolasyon.bloodsea2.registry.ModEntities;
import com.krolasyon.bloodsea2.registry.ModProps;
import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.story.Story;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.Regions.Region;
import com.krolasyon.bloodsea2.world.SeaShape;
import com.krolasyon.bloodsea2.world.SeaTime;
import com.krolasyon.bloodsea2.world.Waves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Who comes, where and when. Each island has its one thing and its one rule:
 *   Wreck Isle - the Drowned Crew, at night (and one in the Margaret's hold by day)
 *   Bone Isle  - the Bone Gatherer, blind, hearing the bone ground crack under you
 *   Hair Reef  - the Tide Mother: her hair spreads round you on the blood, then she rises behind you
 *   Eye Isle   - the Watcher: the sun opens; anyone it sees is Marked
 * and on the open blood between, the first game's things: the Wake behind rafts at night, the Name Caller on the
 * sandbars, the Changer pretending to be a barrel.
 */
public final class Creatures {
    private Creatures() {}

    static final class Hunt { int t, cool; final List<BlockPos> hair = new ArrayList<>(); TideMotherEntity mother; }

    private static final Map<UUID, Hunt> HUNTS = new HashMap<>();
    private static final Map<UUID, Integer> MARKED = new HashMap<>();
    private static int eyeT = 0, eyeNext = 25, eyeOpen = 0;

    /** called every 20 ticks for a player in the sea */
    public static void tick(ServerPlayer p, ServerLevel lvl) {
        if (p.isCreative() || p.isSpectator() || !Story.running(p.server) || com.krolasyon.bloodsea2.story.Stomach.inside(p)) return;
        String st = Story.stage(p.server);
        if (st.equals("ending") || st.equals("rising")) return;
        Region r = Regions.at(p.getX(), p.getZ());
        boolean day = SeaTime.isDay(lvl);
        boolean early = st.equals("wake");
        switch (r) {
            case WRECK -> {
                // at night they come up out of the sand, one by one, round whoever is on the island
                int want = day ? 0 : early ? 2 : 3;
                if (count(lvl, p, ModEntities.DROWNED.get(), 50) < want && lvl.random.nextInt(8) == 0) drownedNear(lvl, p, 18, 30);
                // and one waits in the hold all day long
                if (day && count(lvl, p, ModEntities.DROWNED.get(), 70) == 0 && lvl.random.nextInt(4) == 0
                        && Math.hypot(p.getX() - 0, p.getZ() - 36) < 50)
                    spawnDrowned(lvl, -14.5, SeaShape.holdFloorY() + 1, 36.5, 90f, false);
            }
            case BONE -> {
                if (!early && count(lvl, p, ModEntities.GATHERER.get(), 140) == 0) {
                    Vec3 look = flat(p.getViewVector(1f));
                    Vec3 at = p.position().add(look.scale(34));
                    GathererEntity g = ModEntities.GATHERER.get().create(lvl);
                    if (g != null) {
                        g.moveTo(at.x, Math.max(Waves.MEAN - 0.1, lvl.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(at.x), Mth.floor(at.z))), at.z, 0, 0);
                        lvl.addFreshEntity(g);
                    }
                }
                crack(p, lvl);
                if (!day && count(lvl, p, ModEntities.DROWNED.get(), 50) < 1 && lvl.random.nextInt(30) == 0) drownedNear(lvl, p, 20, 30);
            }
            case REEF -> tide(p, lvl);
            case EYE -> {
                if (!day && count(lvl, p, ModEntities.DROWNED.get(), 50) < 2 && lvl.random.nextInt(20) == 0) drownedNear(lvl, p, 18, 30);
            }
            case OPEN, DEEP -> {
                boolean onBlood = p.getVehicle() != null || TideMotherEntity.onBlood(p);
                if (!day && onBlood && count(lvl, p, ModEntities.WAKE.get(), 110) == 0 && lvl.random.nextInt(30) == 0) spawn(lvl, p, "wake");
                if (!day && count(lvl, p, ModEntities.CALLER.get(), 120) == 0 && lvl.random.nextInt(80) == 0) spawn(lvl, p, "caller");
            }
        }
        if (r != Region.REEF) endHunt(p, lvl, false);
        // the Changer: at night, by a barrel, a barrel that was not there
        if (!day && p.getVehicle() == null && count(lvl, p, ModEntities.CHANGER.get(), 40) == 0 && lvl.random.nextInt(240) == 0) spawn(lvl, p, "changer");
        // the Watcher
        Integer m = MARKED.get(p.getUUID());
        if (m != null) {
            if (m <= 1) { MARKED.remove(p.getUUID()); Net.toPlayer(p, Msg.of("marked").b("on", false)); }
            else {
                MARKED.put(p.getUUID(), m - 1);
                if (m % 5 == 0) for (SeaCreature c : lvl.getEntitiesOfClass(SeaCreature.class, p.getBoundingBox().inflate(80))) c.alert(p);
            }
        }
    }

    // ================================================================== the Watcher: once a second, for the world
    public static void worldTick(net.minecraft.server.MinecraftServer s) {
        ServerLevel lvl = Story.sea(s);
        if (lvl == null || !Story.running(s)) return;
        List<ServerPlayer> onEye = new ArrayList<>();
        for (ServerPlayer p : Story.players(s)) if (Regions.at(p.getX(), p.getZ()) == Region.EYE && !p.isCreative()) onEye.add(p);
        if (onEye.isEmpty()) { eyeT = 0; if (eyeNext < 99999) eyeNext = 25; return; }
        if (eyeOpen > 0) {
            eyeOpen--;
            for (ServerPlayer p : onEye) {
                boolean sky = lvl.canSeeSky(BlockPos.containing(p.getEyePosition()));
                if (sky && !MARKED.containsKey(p.getUUID())) mark(p, lvl);
            }
            return;
        }
        if (++eyeT < eyeNext) return;
        eyeT = 0;
        eyeNext = 50 + lvl.random.nextInt(40);
        // the horn, then the sky opens
        for (ServerPlayer p : onEye) {
            lvl.playSound(null, p.getX(), p.getY() + 30, p.getZ(), ModSounds.get("horn"), SoundSource.HOSTILE, 6f, 0.6f);
            Net.toPlayer(p, Msg.of("eyewarn").i("ticks", 80));
            Story.card(p, "eye");
        }
        Story.later(80, () -> {
            eyeOpen = 12;
            for (ServerPlayer p : Story.players(s))
                if (Regions.at(p.getX(), p.getZ()) == Region.EYE) {
                    Net.toPlayer(p, Msg.of("eye").i("ticks", 240));
                    lvl.playSound(null, p.getX(), p.getY() + 20, p.getZ(), ModSounds.get("watcher_stare"), SoundSource.HOSTILE, 3f, 0.7f);
                }
        });
    }

    static void mark(ServerPlayer p, ServerLevel lvl) {
        MARKED.put(p.getUUID(), 60);
        p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1200, 0, false, false));
        Blood.add(p, 10);
        Net.toPlayer(p, Msg.of("marked").b("on", true));
        Net.toPlayer(p, Msg.of("scare").i("ticks", 6));
        lvl.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("heartbeat_near"), SoundSource.HOSTILE, 2f, 0.6f);
        Story.later(20, () -> Story.say(p, "t.marked"));
        // the crew come up the cliffs for you
        for (int k = 0; k < 3; k++) Story.later(40 + k * 30, () -> {
            DrownedEntity d = drownedNear(lvl, p, 14, 22);
            if (d != null) d.alert(p);
        });
    }

    // ================================================================== Bone Isle: the ground cracks
    static void crack(ServerPlayer p, ServerLevel lvl) {
        if (p.isCrouching() || p.getVehicle() != null || !p.onGround()) return;
        double sp = p.getDeltaMovement().horizontalDistanceSqr();
        boolean moving = sp > 0.002 || p.walkDist - p.walkDistO > 0.01;
        if (!moving && !p.isSprinting()) return;
        Block under = lvl.getBlockState(p.getOnPos()).getBlock();
        Block at = lvl.getBlockState(p.blockPosition()).getBlock();
        boolean bone = under == net.minecraft.world.level.block.Blocks.BONE_BLOCK || ModProps.isProp(at) || ModProps.isProp(under);
        if (!bone) return;
        lvl.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("bone_crack"), SoundSource.PLAYERS, p.isSprinting() ? 1.6f : 1.0f, 0.8f + lvl.random.nextFloat() * 0.4f);
        noise(p, p.isSprinting() ? 70 : 45);
        Story.card(p, "bone");
    }

    /** p made a sound: everything that hears, within r, knows where */
    public static void noise(ServerPlayer p, double r) {
        for (GathererEntity g : p.serverLevel().getEntitiesOfClass(GathererEntity.class, p.getBoundingBox().inflate(r))) g.hear(p.position());
    }

    // ================================================================== the Hair Reef: the Tide Mother
    static void tide(ServerPlayer p, ServerLevel lvl) {
        Hunt h = HUNTS.computeIfAbsent(p.getUUID(), k -> new Hunt());
        if (h.cool > 0) { h.cool--; clearSome(lvl, h, 6); return; }
        if (!TideMotherEntity.onBlood(p)) {
            // on land: she lets go
            if (h.t > 0) endHunt(p, lvl, true);
            return;
        }
        h.t++;
        if (h.t == 3) {
            Story.card(p, "reef");
            Story.say(p, "t.hair");
        }
        if (h.t >= 3 && h.t < 11) {
            // the hair: spreading over the blood toward you from behind
            Vec3 back = flat(p.getViewVector(1f)).scale(-1);
            double reach = 14 - (h.t - 3) * 1.5;
            for (int k = 0; k < 22; k++) {
                double a = Math.atan2(back.z, back.x) + (lvl.random.nextDouble() - 0.5) * (1.2 + h.t * 0.25);
                double rr = reach + lvl.random.nextDouble() * 6;
                BlockPos q = BlockPos.containing(p.getX() + Math.cos(a) * rr, Regions.SEA + 1, p.getZ() + Math.sin(a) * rr);
                if (lvl.getBlockState(q).isAir() && lvl.getBlockState(q.below()).getBlock() == ModBlocks.BLOOD.get()) {
                    lvl.setBlock(q, ModBlocks.HAIR_MAT.get().defaultBlockState(), 2);
                    h.hair.add(q);
                }
            }
            lvl.playSound(null, p.getX() + back.x * reach, Waves.MEAN, p.getZ() + back.z * reach, ModSounds.get("hair_spread"), SoundSource.HOSTILE, 1.5f, 0.8f + h.t * 0.04f);
        }
        if (h.t == 10 && (h.mother == null || h.mother.isRemoved())) {
            Vec3 back = flat(p.getViewVector(1f)).scale(-1);
            TideMotherEntity m = ModEntities.TIDE_MOTHER.get().create(lvl);
            if (m != null) {
                Vec3 at = p.position().add(back.scale(9));
                m.moveTo(at.x, Waves.MEAN - 0.3, at.z, (float) (Mth.atan2(p.getZ() - at.z, p.getX() - at.x) * Mth.RAD_TO_DEG) - 90f, 0);
                m.prey = p;
                lvl.addFreshEntity(m);
                h.mother = m;
            }
        }
        if (h.t > 30) endHunt(p, lvl, false);
    }

    static void endHunt(ServerPlayer p, ServerLevel lvl, boolean driven) {
        Hunt h = HUNTS.get(p.getUUID());
        if (h == null || (h.t == 0 && h.hair.isEmpty())) return;
        if (h.mother != null && !h.mother.isRemoved()) h.mother.driveOff();
        if (driven && h.t >= 3) Story.say(p, "t.land");
        h.mother = null;
        h.t = 0;
        h.cool = 25;
    }

    static void clearSome(ServerLevel lvl, Hunt h, int n) {
        for (int k = 0; k < n * 4 && !h.hair.isEmpty(); k++) {
            BlockPos q = h.hair.remove(h.hair.size() - 1);
            if (lvl.getBlockState(q).getBlock() == ModBlocks.HAIR_MAT.get()) lvl.removeBlock(q, false);
        }
    }

    /** a flare burns: every hunt near it ends */
    public static void flare(ServerPlayer p) {
        ServerLevel lvl = p.serverLevel();
        for (TideMotherEntity m : lvl.getEntitiesOfClass(TideMotherEntity.class, p.getBoundingBox().inflate(30))) m.driveOff();
        for (ServerPlayer q : lvl.players()) if (q.distanceTo(p) < 30) endHunt(q, lvl, false);
    }

    // ================================================================== the Drowned
    public static DrownedEntity spawnDrowned(ServerLevel lvl, double x, double y, double z, float yaw, boolean fixed) {
        DrownedEntity d = ModEntities.DROWNED.get().create(lvl);
        if (d == null) return null;
        d.moveTo(x, y, z, yaw, 0);
        d.fixed = fixed;
        d.go(fixed ? DrownedEntity.STAND : DrownedEntity.RISE);
        lvl.addFreshEntity(d);
        return d;
    }

    /** one comes up out of the ground somewhere near p, out of sight if it can */
    static DrownedEntity drownedNear(ServerLevel lvl, ServerPlayer p, double rmin, double rmax) {
        Vec3 look = flat(p.getViewVector(1f));
        for (int k = 0; k < 16; k++) {
            double a = Math.atan2(-look.z, -look.x) + (lvl.random.nextDouble() - 0.5) * 3.0;
            double rr = rmin + lvl.random.nextDouble() * (rmax - rmin);
            int x = Mth.floor(p.getX() + Math.cos(a) * rr), z = Mth.floor(p.getZ() + Math.sin(a) * rr);
            int y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= Regions.SEA + 1) continue;
            if (lvl.getBlockState(new BlockPos(x, y - 1, z)).getBlock() == ModBlocks.BLOOD.get()) continue;
            return spawnDrowned(lvl, x + 0.5, y, z + 0.5, lvl.random.nextFloat() * 360f, false);
        }
        return null;
    }

    /** the watchers omen: three to five of them at the edge of the land, all looking at you */
    public static void watchers(ServerPlayer p, ServerLevel lvl) {
        Vec3 look = flat(p.getViewVector(1f));
        int n = 3 + lvl.random.nextInt(3);
        for (int k = 0; k < n; k++) {
            double a = Math.atan2(look.z, look.x) + (k - n / 2.0) * 0.12;
            for (double rr = 50; rr > 24; rr -= 3) {
                int x = Mth.floor(p.getX() + Math.cos(a) * rr), z = Mth.floor(p.getZ() + Math.sin(a) * rr);
                int y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y <= Regions.SEA + 1 && lvl.getBlockState(new BlockPos(x, y - 1, z)).getBlock() != ModBlocks.BLOOD.get()) continue;
                DrownedEntity d = spawnDrowned(lvl, x + 0.5, y, z + 0.5, 0, false);
                if (d != null) d.watch();
                break;
            }
        }
    }

    /** a lamp is lit: the thing on that island answers */
    public static void lampLit(ServerLevel lvl, Regions.Isle isle) {
        BlockPos c = new BlockPos(isle.x(), Regions.SEA + 4, isle.z());
        if (isle == Regions.BONE) for (GathererEntity g : lvl.getEntitiesOfClass(GathererEntity.class, new AABB(c).inflate(150))) {
            g.playAction("roar");
            lvl.playSound(null, g.getX(), g.getY() + 6, g.getZ(), ModSounds.get("gatherer_roar"), SoundSource.HOSTILE, 6f, 0.7f);
        }
        if (isle == Regions.REEF) lvl.playSound(null, c, ModSounds.get("tide_scream"), SoundSource.HOSTILE, 8f, 0.7f);
        if (isle == Regions.EYE) eyeNext = 99999;   // the Watcher closes for good
        if (isle == Regions.WRECK) lvl.playSound(null, c, ModSounds.get("drowned_scream"), SoundSource.HOSTILE, 6f, 0.6f);
    }

    // ================================================================== helpers
    private static int count(ServerLevel lvl, ServerPlayer p, EntityType<?> t, double r) {
        return lvl.getEntities(t, new AABB(p.blockPosition()).inflate(r), e -> true).size();
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : h.normalize();
    }

    /** put one of the open sea's things where it should come from; false if there was nowhere */
    public static boolean spawn(ServerLevel lvl, ServerPlayer p, String kind) {
        Vec3 look = flat(p.getViewVector(1f));
        double sea = Waves.MEAN - 0.1;
        switch (kind) {
            case "wake" -> {
                Vec3 at = p.position().subtract(look.scale(34));
                WakeEntity w = ModEntities.WAKE.get().create(lvl);
                if (w == null) return false;
                w.moveTo(at.x, sea, at.z, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90f, 0);
                return lvl.addFreshEntity(w);
            }
            case "caller" -> {
                double a = lvl.random.nextDouble() * Math.PI * 2;
                Vec3 at = p.position().add(Math.cos(a) * 40, 0, Math.sin(a) * 40);
                CallerEntity c = ModEntities.CALLER.get().create(lvl);
                if (c == null) return false;
                c.moveTo(at.x, Math.max(sea, lvl.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(at.x), Mth.floor(at.z))), at.z, 0, 0);
                return lvl.addFreshEntity(c);
            }
            case "gatherer" -> {
                Vec3 at = p.position().add(look.scale(30));
                GathererEntity g = ModEntities.GATHERER.get().create(lvl);
                if (g == null) return false;
                g.moveTo(at.x, Math.max(sea, lvl.getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(at.x), Mth.floor(at.z))), at.z, 0, 0);
                return lvl.addFreshEntity(g);
            }
            case "drowned" -> { return drownedNear(lvl, p, 8, 14) != null; }
            case "tide_mother" -> {
                Vec3 at = p.position().add(look.scale(10));
                TideMotherEntity m = ModEntities.TIDE_MOTHER.get().create(lvl);
                if (m == null) return false;
                m.moveTo(at.x, sea - 0.2, at.z, (float) (Mth.atan2(-look.z, -look.x) * Mth.RAD_TO_DEG) - 90f, 0);
                return lvl.addFreshEntity(m);
            }
            case "changer" -> {
                for (int k = 0; k < 24; k++) {
                    double a = Math.atan2(-look.z, -look.x) + (lvl.random.nextDouble() - 0.5) * 2.0;
                    double rr = 3 + lvl.random.nextDouble() * 4;
                    BlockPos b = BlockPos.containing(p.getX() + Math.cos(a) * rr, p.getY() + 1, p.getZ() + Math.sin(a) * rr);
                    for (int dy = 0; dy < 4; dy++) {
                        BlockPos f = b.below(dy);
                        if (lvl.getBlockState(f).isAir() && lvl.getBlockState(f.above()).isAir() && lvl.getBlockState(f.below()).isFaceSturdy(lvl, f.below(), net.minecraft.core.Direction.UP)) {
                            ChangerEntity c = ModEntities.CHANGER.get().create(lvl);
                            if (c == null) return false;
                            c.moveTo(f.getX() + 0.5, f.getY(), f.getZ() + 0.5, lvl.random.nextFloat() * 360f, 0);
                            return lvl.addFreshEntity(c);
                        }
                    }
                }
                return false;
            }
            case "leviathan" -> {
                Vec3 at = p.position().add(look.scale(28));
                LeviathanEntity l = ModEntities.LEVIATHAN.get().create(lvl);
                if (l == null) return false;
                l.moveTo(at.x, sea, at.z, (float) (Mth.atan2(-look.z, -look.x) * Mth.RAD_TO_DEG) - 90f, 0);
                return lvl.addFreshEntity(l);
            }
        }
        return false;
    }
}
