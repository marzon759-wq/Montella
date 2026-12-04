package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

/**
 * The parts of the bey follow its mode, like the mode change gimmicks of the Metal series: the fusion wheel turns
 * to another position over the energy ring, and the spin track goes lower (attack) or higher (stamina). The native
 * mode of each bey is its stock look. When the blader changes mode, the face bolt, energy ring and wheel lift
 * apart, the wheel turns to its new position and the track changes height, then they click back into place with a
 * flash of the bey's glow.
 */
public final class ModeShift {
   /** Ticks of the change animation. */
   public static final float LENGTH = 22.0F;
   /** Per mode: wheel turn (degrees), track height factor, wheel spread. Attack, defense, stamina, balance. */
   private static final float[][] POSE = {
      {0.0F, 0.78F, 1.04F},
      {60.0F, 0.95F, 1.0F},
      {120.0F, 1.32F, 0.98F},
      {30.0F, 1.0F, 1.0F}
   };

   private ModeShift() {
   }

   private static float[] pose(int mode) {
      return POSE[Mth.clamp(mode, 0, 3)];
   }

   private static float[] rel(BeybladeEntity e, int mode) {
      float[] p = pose(mode);
      float[] n = pose(e.nativeMode());
      return new float[]{p[0] - n[0], p[1] / n[1], p[2] / n[2]};
   }

   private static float easeOutBack(float x) {
      float c1 = 1.9F;
      float c3 = c1 + 1.0F;
      float k = x - 1.0F;
      return 1.0F + c3 * k * k * k + c1 * k * k;
   }

   private static float bounce(float x) {
      // falls back into place and bounces twice
      if (x < 0.55F) {
         return 1.0F - x * x / 0.3025F;
      }
      float k = (x - 0.775F) / 0.225F;
      float k2 = (x - 0.92F) / 0.08F;
      return x < 0.85F ? Math.max(0.0F, 0.12F * (1.0F - k * k)) : Math.max(0.0F, 0.035F * (1.0F - k2 * k2));
   }

   /** Moves the pose for this part (pose in mesh units, at the spin bone). */
   public static void apply(BeyRig rig, int slice, PoseStack pose) {
      BeybladeEntity e = rig.e;
      int mode = e.getMode();
      float[] to = rel(e, mode);
      float age = rig.t - e.modeTime;
      float rot = to[0];
      float track = to[1];
      float spread = to[2];
      float lift = 0.0F;
      if (age >= 0.0F && age < LENGTH && e.modeFrom >= 0) {
         float[] from = rel(e, e.modeFrom);
         float p = age / LENGTH;
         // turn and change height in the middle of the animation, with a little overshoot
         float turn = Mth.clamp((p - 0.25F) / 0.4F, 0.0F, 1.0F);
         float k = easeOutBack(turn);
         rot = Mth.lerp(k, from[0], to[0]);
         track = Mth.lerp(Mth.clamp(k, 0.0F, 1.1F), from[1], to[1]);
         spread = Mth.lerp(turn, from[2], to[2]);
         // apart while it turns: up in the first quarter, held, then dropped back with a bounce
         float up = p < 0.25F ? Mth.sin(p / 0.25F * Mth.HALF_PI) : (p < 0.6F ? 1.0F : bounce((p - 0.6F) / 0.4F));
         lift = up;
      }
      float[] span = rig.mesh.trackSpan(rig.parts);
      float b = span[0];
      float h = span[1] - span[0];
      if (slice == BeyMesh.S_TRACK) {
         pose.translate(0.0F, b, 0.0F);
         pose.scale(1.0F, track, 1.0F);
         pose.translate(0.0F, -b, 0.0F);
      } else if (slice != BeyMesh.S_TIP) {
         float apart = switch (slice) {
            case BeyMesh.S_BOLT -> 0.62F;
            case BeyMesh.S_RING -> 0.4F;
            default -> 0.2F;
         };
         pose.translate(0.0F, (track - 1.0F) * h + apart * lift, 0.0F);
         if (slice == BeyMesh.S_WHEEL) {
            pose.mulPose(Axis.YP.rotationDegrees(rot));
            pose.scale(spread, 1.0F, spread);
         } else if (slice == BeyMesh.S_BOLT && lift > 0.0F) {
            // the face bolt is turned out and back in
            pose.mulPose(Axis.YP.rotationDegrees(-lift * 90.0F));
         }
      }
   }

   /** Extra glow when the parts click back into place. */
   public static float glow(BeyRig rig, int slice) {
      BeybladeEntity e = rig.e;
      float age = rig.t - e.modeTime;
      if (e.modeFrom < 0 || age < 0.0F || age >= LENGTH + 8.0F) {
         return 0.0F;
      }
      float p = age / LENGTH;
      if (p < 0.6F) {
         return 0.35F * Mth.clamp(p / 0.25F, 0.0F, 1.0F);
      }
      return 1.4F * Mth.clamp(1.0F - (age - LENGTH * 0.6F) / 14.0F, 0.0F, 1.0F);
   }
}
