package com.krolasyon.beyblade.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A dragon that flies freely: only its head is steered, and the body follows the path the head took, like a real
 * serpent. The path is kept in world space, so the body trails behind as the dragon swoops around (and the bey
 * moves under it). A travelling wave runs down the body on top of that, so it always swims.
 */
public final class DragonPath {
   private final List<Vec3> pts = new ArrayList<>();
   private int owner = -1;

   /** Starts again (a new move): the body unrolls out of the bey under the head. */
   public void reset() {
      this.pts.clear();
   }

   /**
    * Moves the head to {@code head} (world) and returns the spine, head first, relative to {@code origin}.
    * {@code base} is where a fresh dragon rises from.
    */
   public Vec3[] spine(Vec3 head, Vec3 base, Vec3 origin, int n, double length, float t, double wave) {
      if (this.pts.isEmpty() || this.pts.get(0).distanceToSqr(head) > 400.0) {
         this.pts.clear();
         // rising out of the bey: a spiral from the bey up to the head
         int k = 40;
         for (int i = 0; i < k; i++) {
            double s = (double)i / (k - 1);
            double a = s * Math.PI * 3.0;
            Vec3 p = head.lerp(base, s).add(Math.cos(a) * 1.2 * s, -s * 2.0, Math.sin(a) * 1.2 * s);
            this.pts.add(p);
         }
      }
      this.pts.set(0, head);
      if (this.pts.size() < 2 || this.pts.get(1).distanceToSqr(head) > 0.04) {
         this.pts.add(0, head);
      }
      // drop what is past the tail
      double acc = 0.0;
      for (int i = 1; i < this.pts.size(); i++) {
         acc += this.pts.get(i).distanceTo(this.pts.get(i - 1));
         if (acc > length + 2.0 && i < this.pts.size() - 1) {
            this.pts.subList(i + 1, this.pts.size()).clear();
            break;
         }
      }
      // sample n points evenly along the path
      Vec3[] out = new Vec3[n];
      double step = length / (n - 1);
      int seg = 0;
      double segStart = 0.0;
      for (int i = 0; i < n; i++) {
         double want = i * step;
         Vec3 p = null;
         while (seg < this.pts.size() - 1) {
            Vec3 a = this.pts.get(seg);
            Vec3 b = this.pts.get(seg + 1);
            double l = a.distanceTo(b);
            if (want <= segStart + l || seg == this.pts.size() - 2) {
               double f = l < 1.0E-6 ? 0.0 : Mth.clamp((want - segStart) / l, 0.0, 1.0);
               p = a.lerp(b, f);
               if (want > segStart + l) {
                  // past the end of the path: carry on in the same direction
                  Vec3 d = l < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : b.subtract(a).scale(1.0 / l);
                  p = b.add(d.scale(want - segStart - l));
               }
               break;
            }
            segStart += l;
            seg++;
         }
         if (p == null) {
            p = this.pts.get(this.pts.size() - 1);
         }
         out[i] = p;
      }
      // the swimming wave, growing toward the tail
      for (int i = 1; i < n; i++) {
         Vec3 tan = out[Math.min(n - 1, i + 1)].subtract(out[i - 1]);
         if (tan.lengthSqr() < 1.0E-8) {
            continue;
         }
         tan = tan.normalize();
         Vec3 side = tan.cross(new Vec3(0.0, 1.0, 0.0));
         if (side.lengthSqr() < 1.0E-6) {
            side = new Vec3(1.0, 0.0, 0.0);
         }
         side = side.normalize();
         Vec3 up = side.cross(tan).normalize();
         double s = (double)i / (n - 1);
         double amp = wave * Math.pow(s, 0.7);
         out[i] = out[i].add(side.scale(Math.sin(t * 0.32 - s * 11.0) * amp)).add(up.scale(Math.cos(t * 0.27 - s * 8.0) * amp * 0.45));
      }
      for (int i = 0; i < n; i++) {
         out[i] = out[i].subtract(origin);
      }
      return out;
   }

   public int owner() {
      return this.owner;
   }

   public void owner(int ab) {
      this.owner = ab;
   }
}
