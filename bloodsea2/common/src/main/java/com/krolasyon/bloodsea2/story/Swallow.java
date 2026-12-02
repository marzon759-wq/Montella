package com.krolasyon.bloodsea2.story;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.entity.LeviathanEntity;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.registry.ModEntities;
import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.Waves;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Where the beams cross, the blood turns. The players are not shown this from somewhere else: they are there, on the
 * raft, when the sea opens and the Leviathan comes up under them, roars, and closes its jaws over everyone.
 */
public final class Swallow {
    private Swallow() {}

    public static void begin(MinecraftServer s) {
        ServerLevel sea = Story.sea(s);
        BloodSea2.LOG.info("[STORY] the Leviathan rises");
        Story.stage(s, "rising");
        Stomach.build(s);
        // the sea turns: a whirl of blood, the light goes, everything shakes
        for (ServerPlayer p : Story.players(s)) {
            Story.shake(p, 260);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 260, 0, false, false));
            Net.toPlayer(p, Msg.of("omen").s("kind", "dread").i("ticks", 400));
            Story.say(p, "s.1");
        }
        for (int t = 0; t < 120; t += 10) {
            int tt = t;
            Story.later(t, () -> {
                for (ServerPlayer p : Story.players(s)) {
                    sea.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, p.getX(), Waves.MEAN, p.getZ(), 60, 8, 0.2, 8, 0.4);
                    sea.playSound(null, p.getX(), p.getY() - 6, p.getZ(), ModSounds.get("lev_heartbeat"), SoundSource.HOSTILE, 3f, 0.5f + tt * 0.002f);
                }
            });
        }
        // it comes up in front of whoever is nearest the crossing
        Story.later(60, () -> {
            ServerPlayer near = null;
            double bd = 1e9;
            for (ServerPlayer p : Story.players(s)) {
                double d = Math.hypot(p.getX() - Regions.DEEP_X, p.getZ() - Regions.DEEP_Z);
                if (d < bd) { bd = d; near = p; }
            }
            if (near == null) return;
            var look = near.getViewVector(1f);
            double lx = look.x, lz = look.z, ll = Math.max(0.01, Math.hypot(lx, lz));
            double x = near.getX() + lx / ll * 26, z = near.getZ() + lz / ll * 26;
            LeviathanEntity lev = ModEntities.LEVIATHAN.get().create(sea);
            if (lev == null) return;
            float yaw = (float) Math.toDegrees(Math.atan2(near.getX() - x, -(near.getZ() - z))) + 180f;
            lev.moveTo(x, Waves.MEAN - 0.1, z, (float) (Math.atan2(near.getZ() - z, near.getX() - x) * 180 / Math.PI) - 90f, 0);
            lev.scripted = true;
            lev.setAnim("rise");
            sea.addFreshEntity(lev);
            sea.playSound(null, x, Waves.MEAN, z, ModSounds.get("lev_rise"), SoundSource.HOSTILE, 10f, 0.8f);
            Story.later(110, () -> {
                lev.setAnim("roar");
                sea.playSound(null, x, Waves.MEAN + 10, z, ModSounds.get("lev_roar"), SoundSource.HOSTILE, 12f, 0.8f);
                for (ServerPlayer p : Story.players(s)) Story.say(p, "s.2");
            });
            Story.later(200, () -> {
                lev.setAnim("bite");
                sea.playSound(null, x, Waves.MEAN + 10, z, ModSounds.get("lev_bite"), SoundSource.HOSTILE, 12f, 0.7f);
            });
            Story.later(218, () -> {
                for (ServerPlayer p : Story.players(s)) {
                    Story.fade(p, 0x000000, 3, 200, 60);
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("swallow"), SoundSource.HOSTILE, 2f, 1f);
                }
            });
            Story.later(240, () -> lev.discard());
            Story.later(260, () -> Stomach.enterAll(s));
        });
    }
}
