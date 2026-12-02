package com.krolasyon.bloodsea2.game;

import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.registry.ModFluids;
import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.story.Story;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Each player's Blood: how much of the sea has got into them (0..100). It rises in the blood, from the sea's things'
 * wounds, under red rain and when the Watcher marks you; clean water, sleep and lighting a lamp bring it down.
 *
 * 25  the edges of your sight run red, and something whispers
 * 50  it shows: veins up your arms and face, red eyes; the blood no longer burns you
 * 75  you breathe in it; the sun weakens you; your heart tells you when something is near; the Drowned let you pass
 * 100 the Tide calls you every night - and a third way out opens
 */
public final class Blood {
    private Blood() {}

    static CompoundTag d(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        if (!t.contains("bloodsea2_blood")) t.put("bloodsea2_blood", new CompoundTag());
        return t.getCompound("bloodsea2_blood");
    }

    public static float level(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound("bloodsea2_blood");
        return t.getFloat("v");
    }

    public static int stage(float v) { return v >= 100 ? 4 : v >= 75 ? 3 : v >= 50 ? 2 : v >= 25 ? 1 : 0; }

    /** development: set it outright, creative or not */
    public static void set(ServerPlayer p, float v) {
        d(p).putFloat("v", Math.max(0, Math.min(100, v)));
        sync(p);
    }

    public static void add(ServerPlayer p, float n) {
        if (p.isCreative() || p.isSpectator()) return;
        float before = level(p);
        float v = Math.max(0, Math.min(100, before + n));
        d(p).putFloat("v", v);
        int s0 = stage(before), s1 = stage(v);
        if (s1 > s0) {
            Net.toPlayer(p, Msg.of("bloodup").i("stage", s1));
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("heartbeat_near"), SoundSource.PLAYERS, 1.4f, 0.7f);
            Story.later(60, () -> Story.say(p, "b." + s1));
            if (s1 == 1) Story.later(140, () -> Story.card(p, "blood"));
        }
        if (n > 0 && before == 0 && !d(p).getBoolean("told")) {
            d(p).putBoolean("told", true);
            Story.later(40, () -> Story.card(p, "blood"));
        }
        sync(p);
    }

    public static void sync(ServerPlayer p) {
        Net.toPlayer(p, Msg.of("blood").f("v", level(p)).b("on", Story.running(p.server) && SeaEvents.inSea(p)));
    }

    /** the clean water tank in the wheelhouse */
    public static void drink(ServerPlayer p) {
        long now = p.level().getGameTime();
        if (now - d(p).getLong("drank") < 1200) {
            Net.toPlayer(p, Msg.of("bar").s("key", "bs2.bar.tank_wait").s("a", ""));
            return;
        }
        d(p).putLong("drank", now);
        add(p, -25);
        p.getFoodData().eat(2, 0.2f);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1f, 1f);
        Net.toPlayer(p, Msg.of("bar").s("key", "bs2.bar.drank").s("a", String.valueOf((int) level(p))));
    }

    /** a night slept through: some of it comes out of you */
    public static void slept(ServerPlayer p) { add(p, -30); }

    /** once a second, for a player in the sea */
    public static void tick(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        float v = level(p);
        int st = stage(v);
        boolean inBlood = p.isInFluidType(ModFluids.BLOOD_TYPE.get());
        if (inBlood) {
            add(p, 1.4f);
            if (st < 2) {
                // it burns, until it is part of you
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, false));
                if (!d(p).getBoolean("burnt")) {
                    d(p).putBoolean("burnt", true);
                    p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
                }
            }
            if (st >= 3) {
                p.setAirSupply(p.getMaxAirSupply());
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false));
            }
        } else d(p).putBoolean("burnt", false);
        boolean day = com.krolasyon.bloodsea2.world.SeaTime.isDay(p.serverLevel());
        boolean sky = p.serverLevel().canSeeSky(BlockPos.containing(p.getEyePosition()));
        if (st >= 3 && day && sky) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
            if (st >= 4) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false));
        }
        if (st >= 1 && p.getRandom().nextInt(st >= 3 ? 40 : 90) == 0) Net.toPlayer(p, Msg.of("whisper"));
        // your heart knows before you do
        if (st >= 3 && p.tickCount % 40 < 20) {
            var near = p.serverLevel().getEntitiesOfClass(com.krolasyon.bloodsea2.entity.SeaCreature.class, p.getBoundingBox().inflate(40));
            if (!near.isEmpty()) Net.toPlayer(p, Msg.of("heart").f("d", (float) near.get(0).distanceTo(p)));
        }
        // at 100, at night, the Tide calls: the sea pulls at you
        if (st >= 4 && !day && p.getRandom().nextInt(30) == 0) {
            Net.toPlayer(p, Msg.of("tide"));
            p.serverLevel().sendParticles(ParticleTypes.FALLING_DRIPSTONE_LAVA, p.getX(), p.getY() + 1.8, p.getZ(), 8, 0.3, 0.2, 0.3, 0);
        }
    }
}
