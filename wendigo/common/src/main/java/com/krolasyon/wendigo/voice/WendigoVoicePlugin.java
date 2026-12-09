package com.krolasyon.wendigo.voice;

import com.krolasyon.wendigo.WendigoMod;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loaded by Simple Voice Chat, and only when it is installed. It keeps the last few things each player said into their
 * microphone, cut where they paused, and lets the Wendigo say them back from the trees.
 */
@ForgeVoicechatPlugin
public final class WendigoVoicePlugin implements VoicechatPlugin {
    static final String CATEGORY = "wendigo";
    /** a pause this long ends a phrase */
    static final long GAP_MS = 450;
    /** 20 ms frames: keep phrases between 0.6 s and 7 s */
    static final int MIN_FRAMES = 30, MAX_FRAMES = 350;
    static final int KEEP = 10;
    /** forget what was said after half an hour */
    static final long FORGET_MS = 30 * 60 * 1000L;

    static VoicechatApi api;
    static volatile VoicechatServerApi server;

    /** a phrase still being spoken */
    static final class Open { final List<byte[]> frames = new ArrayList<>(); long last; }

    /** a finished phrase */
    record Clip(List<byte[]> frames, long when) {}

    static final Map<UUID, Open> OPEN = new ConcurrentHashMap<>();
    static final Map<UUID, Deque<Clip>> CLIPS = new ConcurrentHashMap<>();
    static final Map<UUID, Clip> LAST_PLAYED = new ConcurrentHashMap<>();

    @Override
    public String getPluginId() { return WendigoMod.MODID; }

    @Override
    public void initialize(VoicechatApi a) {
        api = a;
        VoiceBridge.backend = new Backend();
        WendigoMod.LOG.info("[Wendigo] Simple Voice Chat found: it will learn your voices");
    }

    @Override
    public void registerEvents(EventRegistration reg) {
        reg.registerEvent(VoicechatServerStartedEvent.class, e -> {
            server = e.getVoicechat();
            try {
                VolumeCategory c = server.volumeCategoryBuilder().setId(CATEGORY).setName("Wendigo")
                        .setDescription("The voices in the trees").build();
                server.registerVolumeCategory(c);
            } catch (Throwable t) {
                WendigoMod.LOG.warn("[Wendigo] volume category: {}", t.toString());
            }
        });
        reg.registerEvent(MicrophonePacketEvent.class, WendigoVoicePlugin::heard);
    }

    /** every 20 ms of anyone talking: add it to the phrase they are in, or start a new one after a pause */
    static void heard(MicrophonePacketEvent e) {
        if (e.getSenderConnection() == null || e.getSenderConnection().getPlayer() == null) return;
        if (server == null) server = e.getVoicechat();
        byte[] data = e.getPacket().getOpusEncodedData();
        if (data == null || data.length == 0) return;
        UUID who = e.getSenderConnection().getPlayer().getUuid();
        long now = System.currentTimeMillis();
        VoiceBridge.SPOKE.put(who, now);
        Open o = OPEN.computeIfAbsent(who, k -> new Open());
        synchronized (o) {
            if (!o.frames.isEmpty() && now - o.last > GAP_MS) close(who, o);
            o.frames.add(data);
            o.last = now;
            if (o.frames.size() >= MAX_FRAMES) close(who, o);
        }
    }

    /** must hold o's lock */
    static void close(UUID who, Open o) {
        if (o.frames.size() >= MIN_FRAMES) {
            Deque<Clip> d = CLIPS.computeIfAbsent(who, k -> new ArrayDeque<>());
            synchronized (d) {
                d.addLast(new Clip(List.copyOf(o.frames), o.last));
                while (d.size() > KEEP) d.removeFirst();
            }
        }
        o.frames.clear();
    }

    /** phrases of this speaker that are finished (one still open counts once its speaker has gone quiet) */
    static List<Clip> clips(UUID who) {
        long now = System.currentTimeMillis();
        Open o = OPEN.get(who);
        if (o != null) synchronized (o) { if (!o.frames.isEmpty() && now - o.last > GAP_MS) close(who, o); }
        Deque<Clip> d = CLIPS.get(who);
        if (d == null) return List.of();
        synchronized (d) {
            d.removeIf(c -> now - c.when() > FORGET_MS);
            return new ArrayList<>(d);
        }
    }

    static final class Backend implements VoiceBridge.Backend {
        @Override
        public void injectTest(UUID speaker) {
            // a voice-like phrase: a buzzing 130 Hz fundamental through two vowel formants, syllables 180 ms apart
            OpusEncoder enc = api.createEncoder();
            List<byte[]> frames = new ArrayList<>();
            double ph = 0;
            for (int f = 0; f < 90; f++) {
                short[] s = new short[VoiceFx.FRAME];
                for (int i = 0; i < s.length; i++) {
                    double t = (f * VoiceFx.FRAME + i) / (double) VoiceFx.RATE;
                    double f0 = 130 + 25 * Math.sin(t * 3.0);
                    ph += 2 * Math.PI * f0 / VoiceFx.RATE;
                    double v = 0;
                    for (int h = 1; h < 24; h++) {
                        double fh = f0 * h, g = Math.exp(-Math.pow((fh - 700) / 220, 2)) + 0.6 * Math.exp(-Math.pow((fh - 1200) / 300, 2)) + 0.05;
                        v += Math.sin(ph * h) * g / h;
                    }
                    double syl = Math.max(0, Math.sin(Math.PI * ((t / 0.18) % 1.0)));
                    s[i] = (short) (v * syl * 9000);
                }
                frames.add(enc.encode(s));
            }
            enc.close();
            Deque<Clip> d = CLIPS.computeIfAbsent(speaker, k -> new ArrayDeque<>());
            synchronized (d) { d.addLast(new Clip(frames, System.currentTimeMillis())); }
        }

        @Override
        public boolean hasClips(UUID speaker) { return server != null && !clips(speaker).isEmpty(); }

        @Override
        public boolean play(ServerLevel level, Vec3 at, UUID speaker, UUID listener, float hunger) {
            VoicechatServerApi s = server;
            if (s == null) return false;
            List<Clip> cs = clips(speaker);
            if (cs.isEmpty()) return false;
            Random r = new Random();
            // the newer the better, and not the same one twice running
            Clip last = LAST_PLAYED.get(speaker);
            Clip c = null;
            for (int tries = 0; tries < 4 && (c == null || (c == last && cs.size() > 1)); tries++) {
                int k = cs.size() - 1 - (int) Math.floor(Math.pow(r.nextDouble(), 2) * cs.size());
                c = cs.get(Math.max(0, k));
            }
            LAST_PLAYED.put(speaker, c);

            short[] pcm = decode(c);
            short[] twisted = VoiceFx.twist(pcm, hunger, r);
            if (twisted == null) return false;

            LocationalAudioChannel ch = s.createLocationalAudioChannel(UUID.randomUUID(), s.fromServerLevel(level),
                    s.createPosition(at.x, at.y, at.z));
            if (ch == null) return false;
            ch.setCategory(CATEGORY);
            ch.setDistance(48f);
            // whoever it was stolen from must not hear it, or the trick is given away; unless they are alone with it
            if (!speaker.equals(listener)) ch.setFilter(p -> !p.getUuid().equals(speaker));
            OpusEncoder enc = s.createEncoder();
            AudioPlayer player = s.createAudioPlayer(ch, enc, twisted);
            player.setOnStopped(enc::close);
            player.startPlaying();
            return true;
        }
    }

    static short[] decode(Clip c) {
        OpusDecoder dec = api.createDecoder();
        try {
            short[] out = new short[c.frames().size() * VoiceFx.FRAME];
            int n = 0;
            for (byte[] f : c.frames()) {
                short[] s = dec.decode(f);
                if (s == null) continue;
                if (n + s.length > out.length) out = Arrays.copyOf(out, (n + s.length) * 2);
                System.arraycopy(s, 0, out, n, s.length);
                n += s.length;
            }
            return Arrays.copyOf(out, n);
        } finally {
            dec.close();
        }
    }
}
