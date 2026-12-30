package com.krolasyon.wendigo.voice;

import com.krolasyon.wendigo.WendigoMod;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class VoiceBridge {
   static volatile VoiceBridge.Backend backend;
   static final ConcurrentHashMap<UUID, Long> SPOKE = new ConcurrentHashMap<>();

   private VoiceBridge() {
   }

   public static boolean available() {
      return backend != null;
   }

   public static boolean hasClips(UUID speaker) {
      return backend != null && backend.hasClips(speaker);
   }

   public static boolean play(ServerLevel level, Vec3 at, UUID speaker, UUID listener, float hunger) {
      VoiceBridge.Backend b = backend;
      if (b == null) {
         return false;
      } else {
         try {
            return b.play(level, at, speaker, listener, hunger);
         } catch (Throwable var7) {
            WendigoMod.LOG.warn("[Wendigo] voice playback failed: {}", var7.toString());
            return false;
         }
      }
   }

   public static boolean injectTest(UUID speaker) {
      VoiceBridge.Backend b = backend;
      if (b == null) {
         return false;
      } else {
         b.injectTest(speaker);
         return true;
      }
   }

   public static boolean spokeWithin(UUID p, long ms) {
      Long t = SPOKE.get(p);
      return t != null && System.currentTimeMillis() - t < ms;
   }

   public interface Backend {
      boolean hasClips(UUID var1);

      boolean play(ServerLevel var1, Vec3 var2, UUID var3, UUID var4, float var5);

      void injectTest(UUID var1);
   }
}
