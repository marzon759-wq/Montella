package com.krolasyon.beyblade.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;

/**
 * What the special moves leave on the stadium floor: sand (Inferno Blast), molten floor (L-Drago's fire), craters
 * (dives, Rock Crusher, Life Destructor, Judgment) and cracked floor (100 Fang Fury and the other slams). The server
 * keeps the list and changes how beys run over each zone ({@link Tactics}); it is sent to the clients as a short
 * string so the floor is drawn changed and chunks fly out when a zone appears.
 */
public final class ArenaZones {
   public static final int SAND = 1;
   public static final int BURN = 2;
   public static final int CRATER = 3;
   public static final int CRACKS = 4;
   private static final int MAX = 16;

   public static final class Zone {
      public final int id;
      public final int type;
      /** Centre relative to the stadium. */
      public final float x;
      public final float z;
      public final float r;
      public final long born;
      public final int life;
      /** Entity id of the bey that made it (it does not suffer from its own zone). */
      public final int owner;

      Zone(int id, int type, float x, float z, float r, long born, int life, int owner) {
         this.id = id;
         this.type = type;
         this.x = x;
         this.z = z;
         this.r = r;
         this.born = born;
         this.life = life;
         this.owner = owner;
      }

      /** 0..1: how much of the zone is there now (grows in, wears away at the end). */
      public float strength(float now) {
         float age = now - (float)this.born;
         if (age < 0.0F || age > (float)this.life) {
            return 0.0F;
         }
         float in = Math.min(1.0F, age / 12.0F);
         float out = Math.min(1.0F, ((float)this.life - age) / Math.min(200.0F, (float)this.life * 0.2F));
         return in * out;
      }

      /** 0 at the centre, 1 at the rim, more than 1 outside. */
      public double dist(double rx, double rz) {
         double dx = rx - this.x;
         double dz = rz - this.z;
         return Math.sqrt(dx * dx + dz * dz) / this.r;
      }
   }

   private final List<Zone> list = new ArrayList<>();
   private int nextId = 1;
   private String encoded = "";

   public List<Zone> all() {
      return this.list;
   }

   /** Server: adds a zone, returns true when the list changed. */
   public void add(int type, double x, double z, double r, long now, int life, int owner) {
      // the same kind of zone on top of an older one replaces it (a small patch never wipes out a bigger one)
      this.list.removeIf(zz -> zz.type == type && zz.dist(x, z) < 0.5 && r >= zz.r * 0.8);
      this.list.add(new Zone(this.nextId++, type, (float)x, (float)z, (float)r, now, life, owner));
      while (this.list.size() > MAX) {
         this.list.remove(0);
      }
   }

   /** Server: drops worn out zones; true if any went. */
   public boolean expire(long now) {
      return this.list.removeIf(z -> now - z.born > (long)z.life);
   }

   public void clear() {
      this.list.clear();
   }

   public String encode() {
      StringBuilder b = new StringBuilder();
      for (Zone z : this.list) {
         b.append(String.format(Locale.ROOT, "%d,%d,%.2f,%.2f,%.2f,%d,%d,%d;", z.id, z.type, z.x, z.z, z.r, z.born, z.life, z.owner));
      }
      return b.toString();
   }

   /** Client: reads the list sent by the server (only when it changed). */
   public void decode(String s) {
      if (s.equals(this.encoded)) {
         return;
      }
      this.encoded = s;
      this.list.clear();
      for (String part : s.split(";")) {
         String[] f = part.split(",");
         if (f.length < 8) {
            continue;
         }
         try {
            this.list.add(new Zone(Integer.parseInt(f[0]), Integer.parseInt(f[1]), Float.parseFloat(f[2]), Float.parseFloat(f[3]), Float.parseFloat(f[4]),
               Long.parseLong(f[5]), Integer.parseInt(f[6]), Integer.parseInt(f[7])));
         } catch (NumberFormatException ignored) {
         }
      }
   }

   /** The strongest zone of a type under a point (relative to the stadium), or null. */
   public Zone at(double rx, double rz, int type, float now, Entity who) {
      Zone best = null;
      double bd = 1.0;
      for (Zone z : this.list) {
         if (z.type != type || (who != null && z.owner == who.getId())) {
            continue;
         }
         double d = z.dist(rx, rz);
         if (d < bd && z.strength(now) > 0.05F) {
            bd = d;
            best = z;
         }
      }
      return best;
   }
}
