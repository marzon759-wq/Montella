package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.entity.WendigoEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.PlayLevelSoundEvent.AtEntity;
import net.minecraftforge.event.PlayLevelSoundEvent.AtPosition;
import net.minecraftforge.registries.ForgeRegistries;

public final class Echoes {
   private static final Map<ServerLevel, Deque<Echoes.Sample>> levels = new WeakHashMap<>();
   private static boolean replaying;

   private Echoes() {
   }

   public static void clear() {
      levels.clear();
   }

   public static void listen(PlayLevelSoundEvent event) {
      if (!replaying
         && Settings.echoes
         && event.getSound() != null
         && event.getLevel() instanceof ServerLevel l
         && l.getServer().isSameThread()
         && !(event.getNewVolume() <= 0.0F)
         && event.getSource() != SoundSource.MUSIC
         && event.getSource() != SoundSource.RECORDS
         && event.getSource() != SoundSource.VOICE) {
         Vec3 origin = event instanceof AtPosition a ? a.getPosition() : (event instanceof AtEntity e ? e.getEntity().position() : null);
         if (origin != null) {
            hear(l, origin, (SoundEvent)event.getSound().value(), event.getNewPitch(), event.getNewVolume());
         }
      }
   }

   public static void hear(ServerLevel l, Vec3 at, SoundEvent sound, float pitch, float volume) {
      if (Settings.echoes && !replaying && sound != null) {
         ResourceLocation id = ForgeRegistries.SOUND_EVENTS.getKey(sound);
         if (id != null
            && !id.getNamespace().equals("wendigo")
            && !id.getPath().contains("music")
            && !id.getPath().startsWith("ui.")
            && !id.getPath().startsWith("empty")) {
            Deque<Echoes.Sample> q = levels.computeIfAbsent(l, key -> new ArrayDeque<>());
            Echoes.Sample prev = q.peekLast();
            long now = l.getGameTime();
            if (prev == null || !prev.id.equals(id) || !(prev.at.distanceToSqr(at) < 4.0) || now - prev.time >= 3L) {
               q.addLast(new Echoes.Sample(id, at, now, Math.max(0.55F, Math.min(1.7F, pitch)), Math.max(0.45F, Math.min(1.8F, volume))));

               while (q.size() > 192) {
                  q.removeFirst();
               }
            }
         }
      }
   }

   public static List<Echoes.Beat> select(ServerLevel l, WendigoEntity w, Vec3 victim) {
      Deque<Echoes.Sample> q = levels.get(l);
      if (Settings.echoes && q != null) {
         long now = l.getGameTime();

         while (!q.isEmpty() && now - q.peekFirst().time > 2400L) {
            q.removeFirst();
         }

         Echoes.Sample best = null;
         double score = -1.0;

         for (Echoes.Sample s : q) {
            if (!(s.at.distanceToSqr(w.position()) > 3136.0) && now - s.time >= 5L) {
               String path = s.id.getPath();
               double weight = (!path.contains("door") && !path.contains("chest") && !path.contains("hurt") && !path.contains("step") ? 1.0 : 2.4)
                  * (s.at.distanceToSqr(victim) < 64.0 ? 1.65 : 1.0)
                  / (1.0 + (double)(now - s.time) / 800.0);
               double k = weight * (double)w.getRandom().nextFloat();
               if (k > score) {
                  best = s;
                  score = k;
               }
            }
         }

         if (best == null) {
            return List.of();
         } else {
            List<Echoes.Beat> sequence = new ArrayList<>();
            sequence.add(new Echoes.Beat(0, best));

            for (Echoes.Sample sx : q) {
               int dt = (int)(sx.time - best.time);
               if (dt > 42 || sequence.size() == 4) {
                  break;
               }

               if (dt - sequence.get(sequence.size() - 1).delay >= 4 && sx.at.distanceToSqr(best.at) < 36.0) {
                  sequence.add(new Echoes.Beat(dt, sx));
               }
            }

            return sequence;
         }
      } else {
         return List.of();
      }
   }

   public static boolean play(ServerLevel l, Vec3 at, Echoes.Sample sample, float twist) {
      SoundEvent ev = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(sample.id());
      if (ev != null && Settings.echoes) {
         emit(l, at, ev, Math.max(1.25F, sample.volume), sample.pitch * twist);
         return true;
      } else {
         return false;
      }
   }

   public static void emit(ServerLevel l, Vec3 at, SoundEvent ev, float volume, float pitch) {
      boolean prev = replaying;
      replaying = true;

      try {
         l.playSound(null, at.x, at.y, at.z, ev, SoundSource.HOSTILE, volume, pitch);
      } finally {
         replaying = prev;
      }
   }

   public static record Beat(int delay, Echoes.Sample sample) {
   }

   public static record Sample(ResourceLocation id, Vec3 at, long time, float pitch, float volume) {
   }
}
