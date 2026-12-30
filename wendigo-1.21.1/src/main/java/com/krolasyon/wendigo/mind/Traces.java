package com.krolasyon.wendigo.mind;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The evidence players leave behind: a scent trail and noises. A Wendigo reads only what is near enough to its nose and ears. */
public final class Traces {
   public record Crumb(Vec3 at, long time, float strength) {
   }

   public record Noise(Vec3 at, long serial, double range, String what, UUID by) {
   }

   private static final int LIFE = 2400;
   private static final Map<UUID, Deque<Crumb>> SCENT = new HashMap<>();
   private static final Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, Deque<Noise>> NOISE = new HashMap<>();
   /** ticks until nobody listens any more; set by every living Wendigo, so that nothing is recorded in a world without one */
   private static int listeners;
   private static long serial;

   private Traces() {
   }

   public static void clear() {
      SCENT.clear();
      NOISE.clear();
      listeners = 0;
   }

   public static void attend() {
      listeners = 200;
   }

   public static void tick(MinecraftServer s) {
      if (listeners > 0 && --listeners % 10 == 0) {
         if (listeners == 0) {
            clear();
            return;
         }

         for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!p.isSpectator() && !p.isCreative() && p.isAlive()) {
               leave(p);
            }
         }
      }
   }

   static void leave(ServerPlayer p) {
      if (p.isInWater() || p.getAbilities().flying) {
         return;
      }

      Deque<Crumb> d = SCENT.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
      long now = p.level().getGameTime();
      Crumb last = d.peekLast();
      if (last == null || last.at.distanceToSqr(p.position()) > 4.0 || now - last.time > 200L) {
         float strong = p.isShiftKeyDown() ? 0.55F : 1.0F;
         if (p.getHealth() < p.getMaxHealth() * 0.6F) {
            strong *= 1.6F;
         }

         if (p.level().isRainingAt(p.blockPosition())) {
            strong *= 0.5F;
         }

         d.addLast(new Crumb(p.position(), now, strong));
      }

      while (d.size() > 160 || !d.isEmpty() && now - d.peekFirst().time > LIFE) {
         d.removeFirst();
      }
   }

   /** the freshest crumb the nose reaches, newer than the last one it stood on */
   public static Crumb smell(UUID who, Vec3 nose, long newer, long now) {
      Deque<Crumb> d = SCENT.get(who);
      Crumb best = null;
      if (d != null) {
         for (Crumb c : d) {
            double reach = 13.0 * c.strength * (1.0 - 0.6 * (now - c.time) / LIFE);
            if (c.time > newer && c.at.distanceToSqr(nose) < reach * reach) {
               best = c;
            }
         }
      }

      return best;
   }

   public static void noise(ServerLevel l, Vec3 at, double range, String what, UUID by) {
      if (listeners > 0) {
         Deque<Noise> d = NOISE.computeIfAbsent(l.dimension(), k -> new ArrayDeque<>());
         d.addLast(new Noise(at, ++serial, range, what, by));

         while (d.size() > 64) {
            d.removeFirst();
         }
      }
   }

   /** the number of the latest noise: listening goes on from there */
   public static long latest() {
      return serial;
   }

   public static List<Noise> heard(ServerLevel l, Vec3 ear, long since) {
      List<Noise> out = new ArrayList<>();
      Deque<Noise> d = NOISE.get(l.dimension());
      if (d != null) {
         for (Noise n : d) {
            if (n.serial > since && n.at.distanceToSqr(ear) < n.range * n.range) {
               out.add(n);
            }
         }
      }

      return out;
   }
}
