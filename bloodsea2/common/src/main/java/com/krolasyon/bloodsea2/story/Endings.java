package com.krolasyon.bloodsea2.story;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Three ways out of the Leviathan, chosen by doing them (the first to do one does it for everyone):
 * shore - burn the lighthouse flame at its heart: it convulses, and you wake on a grey real beach with Anna on the radio
 * white - sit down in the empty chair beside Elias
 * tide  - with your Blood at 100, walk into the pool before its heart
 */
public final class Endings {
    public static final String[] ALL = {"shore", "white", "tide"};
    private static final Set<UUID> WAITING = new HashSet<>();

    private Endings() {}

    public static void begin(MinecraftServer s, String id, ServerPlayer by) {
        if (!Story.once(s, "ended")) return;
        Story.world(s).putString("ending", id);
        BloodSea2.LOG.info("[ENDING] {} chose {}", by.getName().getString(), id);
        Story.stage(s, "ending");
        int rgb = id.equals("tide") ? 0x5A0000 : id.equals("white") ? 0xF4F4F0 : 0xFFFFFF;
        for (ServerPlayer p : Story.players(s)) {
            p.setInvulnerable(true);
            switch (id) {
                case "shore" -> {
                    // the flame goes into the heart; the whole of it seizes
                    Story.shake(p, 160);
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("lev_roar"), SoundSource.HOSTILE, 4f, 0.6f);
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("lamp_light"), SoundSource.HOSTILE, 3f, 0.7f);
                    Story.say(p, "x.shore0");
                }
                case "white" -> {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 5, false, false));
                    Story.say(p, "x.white0");
                }
                default -> {
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400, 0, false, false));
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("tide_rise"), SoundSource.HOSTILE, 2f, 0.8f);
                    Story.say(p, "x.tide0");
                }
            }
            Story.fade(p, rgb, 100, 400, 1);
        }
        Story.later(130, () -> {
            for (ServerPlayer p : Story.players(s)) {
                if (id.equals("shore")) {
                    // the real shore: the overworld, at dawn, on the sand
                    ServerLevel ow = s.overworld();
                    BlockPos sp = ow.getSharedSpawnPos();
                    ow.setDayTime(23300);
                    p.teleportTo(ow, sp.getX() + 0.5, ow.getHeight(Heightmap.Types.MOTION_BLOCKING, sp.getX(), sp.getZ()) + 0.1, sp.getZ() + 0.5, 0f, 0f);
                }
                CompoundTag seen = p.getPersistentData().getCompound("bloodsea2_endings");
                seen.putBoolean(id, true);
                p.getPersistentData().put("bloodsea2_endings", seen);
                WAITING.add(p.getUUID());
                Net.toPlayer(p, Msg.of("ending").s("id", id).i("seen", seen.getAllKeys().size()));
            }
        });
    }

    /** the player closed the ending's screen */
    public static void finish(ServerPlayer p) {
        if (!WAITING.remove(p.getUUID())) return;
        MinecraftServer s = p.server;
        p.setInvulnerable(false);
        p.removeAllEffects();
        String id = Story.world(s).getString("ending");
        if (p.level().dimension() != s.overworld().dimension()) {
            ServerLevel ow = s.overworld();
            BlockPos sp = ow.getSharedSpawnPos();
            p.teleportTo(ow, sp.getX() + 0.5, ow.getHeight(Heightmap.Types.MOTION_BLOCKING, sp.getX(), sp.getZ()) + 0.1, sp.getZ() + 0.5, 0f, 0f);
        }
        if (id.equals("shore")) {
            // and the radio in your hand, once more
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("radio_on"), SoundSource.VOICE, 1f, 1f);
            Story.later(30, () -> Story.say(p, "x.shore_after"));
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_RARE, SoundSource.AMBIENT, 0.5f, 1f);
        }
        if (!Story.stage(s).equals("done")) Story.done(s);
    }
}
