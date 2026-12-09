package com.krolasyon.wendigo.voice;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The seam between the Wendigo and Simple Voice Chat. Nothing here touches the voice chat mod: when it is installed,
 * {@link WendigoVoicePlugin} plugs a backend in; when it is not, everything here simply says no.
 */
public final class VoiceBridge {
    private VoiceBridge() {}

    /** what the voice chat side can do for us */
    public interface Backend {
        /** has it caught anything worth repeating from this player? */
        boolean hasClips(UUID speaker);

        /**
         * Say back, from `at`, something `speaker` said into their microphone, twisted a little. `listener` is the one
         * it is meant for; the speaker does not hear their own voice unless they are the listener.
         */
        boolean play(ServerLevel level, Vec3 at, UUID speaker, UUID listener, float hunger);

        /** for testing without a microphone: put a made-up phrase in this player's mouth */
        void injectTest(UUID speaker);
    }

    static volatile Backend backend;
    /** when each player last spoke into their microphone (ms) */
    static final ConcurrentHashMap<UUID, Long> SPOKE = new ConcurrentHashMap<>();

    public static boolean available() { return backend != null; }

    public static boolean hasClips(UUID speaker) { return backend != null && backend.hasClips(speaker); }

    public static boolean play(ServerLevel level, Vec3 at, UUID speaker, UUID listener, float hunger) {
        Backend b = backend;
        if (b == null) return false;
        try {
            return b.play(level, at, speaker, listener, hunger);
        } catch (Throwable t) {
            com.krolasyon.wendigo.WendigoMod.LOG.warn("[Wendigo] voice playback failed: {}", t.toString());
            return false;
        }
    }

    public static boolean injectTest(UUID speaker) {
        Backend b = backend;
        if (b == null) return false;
        b.injectTest(speaker);
        return true;
    }

    /** did this player talk in the last `ms` milliseconds? (it hears you) */
    public static boolean spokeWithin(UUID p, long ms) {
        Long t = SPOKE.get(p);
        return t != null && System.currentTimeMillis() - t < ms;
    }
}
