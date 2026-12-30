package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.game.Settings;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * What the keyframes cannot know: where the ground, the wall, the lintel and the victim are. Runs on the client after
 * the clip has posed the skeleton. Everything is per entity, because all Wendigos share one baked model.
 */
public final class Rig {
   private static final Map<WendigoEntity, State> STATES = new WeakHashMap<>();
   /** bones whose pops are smoothed away; the small stuff follows them */
   private static final String[] CORE = {
      "root", "body", "waist", "chest", "neck", "head", "jaw", "arm_l", "arm_r", "fore_l", "fore_r", "hand_l", "hand_r", "thigh_l", "thigh_r", "shin_l", "shin_r", "foot_l", "foot_r", "hoof_l", "hoof_r"
   };
   private static final String[] SIDE = {"l", "r"};
   private static final String[] LOD = {
      "body_x", "waist_x", "chest_x", "collar_x", "neck_x", "head_x", "jaw_x", "snout_x", "antler_l_x", "antler_r_x", "arm_l_x", "arm_r_x", "fore_l_x", "fore_r_x", "hand_l_x", "hand_r_x", "thigh_l_x", "thigh_r_x", "shin_l_x", "shin_r_x", "foot_l_x", "foot_r_x", "hoof_l_x", "hoof_r_x", "calf_l_x", "calf_r_x", "ribs_l_x", "ribs_r_x", "scap_l_x", "scap_r_x", "ear_l_x", "ear_r_x", "cheek_l_x", "cheek_r_x", "heart_x", "bicep_l_x", "bicep_r_x", "quad_l_x", "quad_r_x"
   };
   private static final String[] WET = {"strand0", "strand1", "strand2", "strand3", "drool_l", "drool_r", "drool_mid"};

   private Rig() {
   }

   public static final class State {
      long nanos;
      final float[][] raw = new float[CORE.length][3];
      final float[][] off = new float[CORE.length][3];
      final float[] rootRaw = new float[3];
      final float[] rootOff = new float[3];
      float blend = 1.0F;
      boolean primed;
      String clip = "";
      long clipSince;
      float neckY, neckX, headY, headX, eyeY, eyeX, vNeckY, vHeadY;
      float lean, pitch, bodyYaw, yawRate, speed, antler, vAntler, antlerX, vAntlerX, jaw, vJaw;
      final float[] lift = new float[2];
      float pelvis;
      final Vec3[] footLock = new Vec3[2];
      final Vec3[] handLock = new Vec3[2];
      final float[] footW = new float[2];
      final float[] handW = new float[2];
      final boolean[] down = new boolean[2];
      /** where each hoof touched down since the last look: read by the footprints */
      public final Vec3[] stepped = new Vec3[2];
      /** world position of the last solved palms, for tests and for claw sparks */
      public final Vec3[] palm = new Vec3[2];
      public final Vec3[] hoof = new Vec3[2];
      public final double[] palmError = {-1.0, -1.0};
      public double slip;
      /** nanoTime of the last frame it was drawn in */
      public long seen;
      private Vec3[] lastHoof = new Vec3[2];
      public Vec3 mouth;
   }

   public static State of(WendigoEntity e) {
      return STATES.computeIfAbsent(e, k -> new State());
   }

   private static float wrap(float a) {
      while (a > Mth.PI) {
         a -= Mth.TWO_PI;
      }

      while (a < -Mth.PI) {
         a += Mth.TWO_PI;
      }

      return a;
   }

   private static float approach(float from, float to, float rate, float dt) {
      return from + (to - from) * (1.0F - (float)Math.exp(-rate * dt));
   }

   // ------------------------------------------------------------------------------------------------ the frame
   public static void pose(WendigoEntity e, Function<String, GeoBone> bones, float partial, float headYaw, float headPitch, String clip) {
      State s = of(e);
      long now = System.nanoTime();
      Minecraft mc = Minecraft.getInstance();
      float dt = s.nanos == 0L || mc.isPaused() ? 0.0F : Math.min(0.12F, (float)(now - s.nanos) * 1.0E-9F);
      boolean stale = s.nanos == 0L || now - s.nanos > 700_000_000L;
      s.nanos = now;
      s.seen = now;
      Entity cam = mc.getCameraEntity();
      double dist = cam == null ? 0.0 : Math.sqrt(e.distanceToSqr(cam));
      boolean far = dist > 30.0;

      for (String n : LOD) {
         GeoBone b = bones.apply(n);
         if (b != null) {
            b.setHidden(far);
         }
      }

      for (String n : WET) {
         GeoBone b = bones.apply(n);
         if (b != null) {
            b.setHidden(dist > 20.0);
         }
      }

      if (!clip.equals(s.clip)) {
         s.clip = clip;
         s.clipSince = now;
      }

      if (stale) {
         s.primed = false;
         s.footLock[0] = s.footLock[1] = s.handLock[0] = s.handLock[1] = null;
      }

      if (Settings.smoothing) {
         smooth(s, bones, dt);
      }

      look(e, s, bones, partial, headYaw, headPitch, dt, clip);
      if (dist < 40.0) {
         momentum(e, s, bones, partial, dt);
         Solver k = new Solver(e, bones, partial);
         boolean lying = Math.abs(rot(bones, "root", 2)) + Math.abs(rot(bones, "root", 0)) > 0.35F || e.isDeadOrDying();
         boolean climb = e.clinging();
         if (Settings.footIk && !lying && (e.onGround() || climb)) {
            feet(e, s, k, partial, dt, climb);
         } else {
            s.footLock[0] = s.footLock[1] = null;
            s.pelvis = approach(s.pelvis, 0.0F, 12.0F, dt);
         }

         if (Settings.handIk && !lying) {
            hands(e, s, k, partial, dt, climb, clip, (float)(now - s.clipSince) * 1.0E-9F);
         }

         s.mouth = k.world(k.point("jaw", new Vector3f(0.0F, 49.0F, -9.5F)));

         for (int i = 0; i < 2; i++) {
            s.hoof[i] = k.world(k.point("hoof_" + SIDE[i], new Vector3f(i == 0 ? -3.0F : 3.0F, 0.0F, -0.5F)));
            if (s.palm[i] == null || s.handW[i] <= 0.01F) {
               s.palm[i] = k.world(k.point("hand_" + SIDE[i], new Vector3f(i == 0 ? -7.7F : 7.7F, 15.6F, -0.2F)));
            }

            if (s.footW[i] > 0.9F && s.lastHoof[i] != null && dt > 0.0F) {
               s.slip = Math.max(s.slip * 0.98, s.hoof[i].subtract(s.lastHoof[i]).horizontalDistance());
            }

            s.lastHoof[i] = s.footW[i] > 0.9F ? s.hoof[i] : null;
         }
      }
   }

   private static float rot(Function<String, GeoBone> bones, String n, int axis) {
      GeoBone b = bones.apply(n);
      return b == null ? 0.0F : (axis == 0 ? b.getRotX() : (axis == 1 ? b.getRotY() : b.getRotZ()));
   }

   private static void add(Function<String, GeoBone> bones, String n, float x, float y, float z) {
      GeoBone b = bones.apply(n);
      if (b != null) {
         b.setRotX(b.getRotX() + x);
         b.setRotY(b.getRotY() + y);
         b.setRotZ(b.getRotZ() + z);
      }
   }

   /** when a clip starts or stops mid-move the pose would jump: keep the difference and let it decay instead */
   private static void smooth(State s, Function<String, GeoBone> bones, float dt) {
      float jump = 0.0F;
      float[][] cur = new float[CORE.length][];
      GeoBone root = bones.apply("root");
      if (root == null) {
         return;
      }

      for (int i = 0; i < CORE.length; i++) {
         GeoBone b = bones.apply(CORE[i]);
         cur[i] = b == null ? new float[3] : new float[]{b.getRotX(), b.getRotY(), b.getRotZ()};
         if (s.primed) {
            for (int k = 0; k < 3; k++) {
               jump = Math.max(jump, Math.abs(wrap(cur[i][k] - s.raw[i][k])));
            }
         }
      }

      float[] rp = {root.getPosX(), root.getPosY(), root.getPosZ()};
      float x = 1.0F - s.blend;
      float keep = x * x * (3.0F - 2.0F * x);
      if (s.primed && jump > 0.2F + 8.5F * dt) {
         for (int i = 0; i < CORE.length; i++) {
            for (int k = 0; k < 3; k++) {
               s.off[i][k] = Mth.clamp(wrap(s.raw[i][k] + s.off[i][k] * keep - cur[i][k]), -2.6F, 2.6F);
            }
         }

         for (int k = 0; k < 3; k++) {
            s.rootOff[k] = Mth.clamp(s.rootRaw[k] + s.rootOff[k] * keep - rp[k], -14.0F, 14.0F);
         }

         s.blend = 0.0F;
         keep = 1.0F;
      } else {
         s.blend = Math.min(1.0F, s.blend + dt / 0.24F);
         x = 1.0F - s.blend;
         keep = x * x * (3.0F - 2.0F * x);
      }

      for (int i = 0; i < CORE.length; i++) {
         System.arraycopy(cur[i], 0, s.raw[i], 0, 3);
         if (keep > 0.0F) {
            add(bones, CORE[i], s.off[i][0] * keep, s.off[i][1] * keep, s.off[i][2] * keep);
         }
      }

      System.arraycopy(rp, 0, s.rootRaw, 0, 3);
      if (keep > 0.0F) {
         root.setPosX(rp[0] + s.rootOff[0] * keep);
         root.setPosY(rp[1] + s.rootOff[1] * keep);
         root.setPosZ(rp[2] + s.rootOff[2] * keep);
      }

      s.primed = true;
   }

   /** eyes first, then the skull, then the neck, each at its own pace */
   private static void look(WendigoEntity e, State s, Function<String, GeoBone> bones, float partial, float yaw, float pitch, float dt, String clip) {
      float w = Math.min(1.0F, e.lookWeight() * 2.1F);
      float ty = Mth.clamp(yaw, -95.0F, 95.0F) * Mth.DEG_TO_RAD * w;
      float tx = Mth.clamp(pitch, -55.0F, 55.0F) * Mth.DEG_TO_RAD * w;
      s.neckY = approach(s.neckY, ty * 0.42F, 4.2F, dt);
      s.neckX = approach(s.neckX, tx * 0.35F, 4.2F, dt);
      s.headY = approach(s.headY, ty - s.neckY, 8.5F, dt);
      s.headX = approach(s.headX, tx - s.neckX, 8.5F, dt);
      s.headY = Mth.clamp(s.headY, -1.05F, 1.05F);
      float ey = Mth.clamp(yaw * Mth.DEG_TO_RAD - s.neckY - s.headY, -0.5F, 0.5F);
      float ex = Mth.clamp(pitch * Mth.DEG_TO_RAD - s.neckX - s.headX, -0.35F, 0.35F);
      s.eyeY = approach(s.eyeY, ey, 26.0F, dt);
      s.eyeX = approach(s.eyeX, ex, 26.0F, dt);
      add(bones, "neck", s.neckX, s.neckY, 0.0F);
      add(bones, "head", s.headX, s.headY, 0.0F);
      add(bones, "eye_l", s.eyeX, s.eyeY, 0.0F);
      add(bones, "eye_r", s.eyeX, s.eyeY, 0.0F);
   }

   /** turning, braking and accelerating reach the antlers, the jaw and the spine late */
   private static void momentum(WendigoEntity e, State s, Function<String, GeoBone> bones, float partial, float dt) {
      if (dt <= 0.0F) {
         return;
      }

      float yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
      float rate = Mth.clamp(Mth.wrapDegrees(yaw - s.bodyYaw) / dt, -400.0F, 400.0F) * Mth.DEG_TO_RAD;
      s.bodyYaw = yaw;
      s.yawRate = approach(s.yawRate, rate, 9.0F, dt);
      double dx = e.getX() - e.xo;
      double dz = e.getZ() - e.zo;
      float v = (float)Math.sqrt(dx * dx + dz * dz);
      float before = s.speed;
      s.speed = approach(s.speed, v, 7.0F, dt);
      float acc = Mth.clamp((s.speed - before) / dt, -1.2F, 1.2F);
      s.lean = approach(s.lean, Mth.clamp(s.yawRate * s.speed * 0.55F, -0.28F, 0.28F), 6.0F, dt);
      s.pitch = approach(s.pitch, Mth.clamp(acc * -0.22F, -0.2F, 0.2F), 6.0F, dt);
      add(bones, "body", s.pitch, 0.0F, s.lean * 0.55F);
      add(bones, "chest", s.pitch * 0.4F, -s.yawRate * 0.03F, s.lean * 0.45F);
      int n = Math.max(1, (int)Math.ceil(dt / 0.012F));
      float h = dt / n;

      for (int i = 0; i < n; i++) {
         s.vAntler += (-(s.antler + s.yawRate * 0.045F) * 210.0F - s.vAntler * 7.0F) * h;
         s.antler += s.vAntler * h;
         s.vAntlerX += (-(s.antlerX - acc * 0.05F) * 190.0F - s.vAntlerX * 7.0F) * h;
         s.antlerX += s.vAntlerX * h;
         s.vJaw += (-(s.jaw + s.yawRate * 0.06F) * 330.0F - s.vJaw * 11.0F) * h;
         s.jaw += s.vJaw * h;
      }

      s.antler = Mth.clamp(s.antler, -0.12F, 0.12F);
      s.antlerX = Mth.clamp(s.antlerX, -0.1F, 0.1F);
      s.jaw = Mth.clamp(s.jaw, -0.2F, 0.2F);
      add(bones, "antler_l", s.antlerX, s.antler, s.antler * 0.5F);
      add(bones, "antler_r", s.antlerX, s.antler, s.antler * 0.5F);
      add(bones, "jaw", 0.0F, s.jaw, 0.0F);
      add(bones, "ear_l", 0.0F, s.antler * 2.0F, 0.0F);
      add(bones, "ear_r", 0.0F, s.antler * 2.0F, 0.0F);

      for (int i = 0; i < 4; i++) {
         add(bones, WET[i], -s.pitch * 1.5F - s.antlerX * 3.0F, 0.0F, s.jaw * (1.6F + i * 0.3F));
      }
   }

   // ------------------------------------------------------------------------------------------------ feet
   /** height of whatever can be stood on at x,z, looked for a step above and below the creature */
   static double ground(Level l, double x, double y, double z) {
      BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
      double best = Double.NEGATIVE_INFINITY;

      for (int dy = 1; dy >= -2; dy--) {
         p.set(Mth.floor(x), Mth.floor(y) + dy, Mth.floor(z));
         if (!l.hasChunkAt(p)) {
            return y;
         }

         VoxelShape sh = l.getBlockState(p).getCollisionShape(l, p);
         if (!sh.isEmpty()) {
            double top = sh.max(Direction.Axis.Y, Mth.frac(x), Mth.frac(z));
            if (Double.isFinite(top)) {
               double t = p.getY() + top;
               if (t <= y + 1.15) {
                  best = t;
                  break;
               }
            }
         }
      }

      return best == Double.NEGATIVE_INFINITY ? y : best;
   }

   private static void feet(WendigoEntity e, State s, Solver k, float partial, float dt, boolean climb) {
      double ey = Mth.lerp(partial, e.yo, e.getY());
      Vector3f[] hoof = new Vector3f[2];
      float[] want = new float[2];
      float lowest = 0.0F;

      for (int i = 0; i < 2; i++) {
         hoof[i] = k.point("hoof_" + SIDE[i], k.pivot("hoof_" + SIDE[i]));
         if (!climb) {
            Vec3 w = k.world(hoof[i]);
            float h = (float)Mth.clamp((ground(e.level(), w.x, ey, w.z) - ey) * 16.0, -15.0, 15.0);
            s.lift[i] = approach(s.lift[i], h, 16.0F, dt);
            want[i] = s.lift[i];
            lowest = Math.min(lowest, want[i]);
         }
      }

      s.pelvis = approach(s.pelvis, climb ? 0.0F : lowest * 0.86F, 10.0F, dt);
      GeoBone root = k.bone("root");
      if (root != null && Math.abs(s.pelvis) > 0.01F) {
         root.setPosY(root.getPosY() + s.pelvis);
         k.dirty();
      }

      boolean moving = s.speed > 0.012F;

      for (int i = 0; i < 2; i++) {
         float height = hoof[i].y - 2.9F;
         boolean contact = climb ? false : height < 0.75F;
         Vector3f t = new Vector3f(hoof[i].x, hoof[i].y + want[i], hoof[i].z);
         if (contact && !s.down[i]) {
            Vec3 at = k.world(new Vector3f(t.x, t.y - 2.9F, t.z));
            s.stepped[i] = at;
         }

         s.down[i] = contact;
         if (contact) {
            Vec3 at = k.world(t);
            if (s.footLock[i] == null) {
               s.footLock[i] = at;
            }

            Vec3 lock = new Vec3(s.footLock[i].x, at.y, s.footLock[i].z);
            double err = lock.subtract(at).horizontalDistance();
            // the clip and the ground disagree by a little: the ground wins. By a lot: it is really taking another step
            if (err > (moving ? 0.42 : 0.3)) {
               s.footLock[i] = at;
               s.footW[i] = 0.0F;
            } else {
               s.footW[i] = approach(s.footW[i], 1.0F, 22.0F, dt);
               t = k.model(at.lerp(lock, s.footW[i]));
            }
         } else {
            s.footLock[i] = null;
            s.footW[i] = approach(s.footW[i], 0.0F, 14.0F, dt);
         }

         if (climb) {
            wallFoot(e, s, k, i, t);
         }

         if (t.distance(k.point("hoof_" + SIDE[i], k.pivot("hoof_" + SIDE[i]))) > 0.05F) {
            k.leg(SIDE[i], t);
         }
      }
   }

   private static void wallFoot(WendigoEntity e, State s, Solver k, int i, Vector3f t) {
      Vec3 at = k.world(t);
      Vec3 dir = Vec3.directionFromRotation(0.0F, e.yBodyRot);
      BlockHitResult h = e.level().clip(new ClipContext(at.subtract(dir.scale(0.7)), at.add(dir.scale(0.7)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
      if (h.getType() == HitResult.Type.BLOCK) {
         Vec3 p = h.getLocation().subtract(dir.scale(0.18));
         t.set(k.model(p));
      }
   }

   // ------------------------------------------------------------------------------------------------ hands
   private static float window(float t, float a, float b, float c, float d) {
      return Mth.clamp((t - a) / (b - a), 0.0F, 1.0F) * (1.0F - Mth.clamp((t - c) / (d - c), 0.0F, 1.0F));
   }

   private static void hands(WendigoEntity e, State s, Solver k, float partial, float dt, boolean climb, String clip, float t) {
      BlockPos focus = e.focus();
      Vec3 dir = Vec3.directionFromRotation(0.0F, Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot));
      Entity victim = e.victim();

      for (int i = 0; i < 2; i++) {
         String side = SIDE[i];
         Vector3f palm = k.point("hand_" + side, new Vector3f(i == 0 ? -7.7F : 7.7F, 15.6F, -0.2F));
         Vec3 at = k.world(palm);
         Vec3 want = null;
         float weight = 0.0F;
         float hz = 16.0F;
         if (climb) {
            // the clip opens the hand on the way up and closes it on the way down: hold what it closed on
            Vec3 from = at.subtract(dir.scale(0.9));
            boolean closed = palm.z < -10.6F;
            if (closed) {
               if (s.handLock[i] == null) {
                  BlockHitResult h = e.level().clip(new ClipContext(from, at.add(dir.scale(1.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
                  if (h.getType() == HitResult.Type.BLOCK) {
                     Vec3 p = h.getLocation();
                     // a hold: the seam or the edge nearest to where the hand is anyway
                     double seam = Math.floor(p.y) + 0.96;
                     double y = Math.abs(seam - p.y) < 0.4 ? seam : p.y;
                     s.handLock[i] = new Vec3(p.x, y, p.z).subtract(dir.scale(0.1));
                  }
               }

               if (s.handLock[i] != null) {
                  if (s.handLock[i].distanceTo(at) > 0.95) {
                     s.handLock[i] = null;
                  } else {
                     want = s.handLock[i];
                     weight = 1.0F;
                  }
               }
            } else {
               s.handLock[i] = null;
            }
         } else {
            s.handLock[i] = null;
            if (focus != null) {
               switch (clip) {
                  case "door_enter" -> {
                     if (i == 1) {
                        weight = window(t, 2.35F, 2.8F, 4.7F, 5.15F);
                        want = lintel(e, focus, dir);
                     }
                  }
                  case "window_tap", "door_scratch", "window_watch", "door_listen", "door_peer", "door_open" -> {
                     if (i == 1 || !clip.equals("window_tap") && palm.y > 18.0F) {
                        want = face(e, at, dir);
                        weight = want == null ? 0.0F : Mth.clamp(t * 2.5F, 0.0F, 1.0F);
                     }
                  }
                  case "mantle" -> {
                     weight = window(t, 0.0F, 0.12F, 0.75F, 1.1F);
                     want = edge(e, focus, at, dir);
                  }
                  default -> {
                  }
               }
            }

            if (want == null && victim != null && Settings.grabs) {
               boolean one = clip.equals("lift") || clip.equals("throw") || clip.equals("finish_throat");
               boolean two = clip.equals("grab_two") || clip.equals("slam") || clip.equals("pin") || clip.startsWith("pin_") || clip.equals("finish_break") || clip.equals("shoulder_corpse");
               if (two || one && i == 1) {
                  Vec3 c = victim.getPosition(partial).add(0.0, victim.getBbHeight() * (one ? 0.82 : 0.62), 0.0);
                  Vec3 across = new Vec3(-dir.z, 0.0, dir.x).scale((i == 1 ? 1 : -1) * (one ? 0.0 : victim.getBbWidth() * 0.5));
                  Vec3 p = c.add(across).subtract(dir.scale(one ? 0.18 : 0.02));
                  if (p.distanceTo(at) < 1.1) {
                     want = p;
                     weight = 1.0F;
                     hz = 22.0F;
                  }
               }
            }

            if (want == null && palm.y < 8.0F && e.onGround()) {
               // a hand on the ground follows the ground under that hand
               double ey = Mth.lerp(partial, e.yo, e.getY());
               double g = Mth.clamp(ground(e.level(), at.x, ey, at.z) - ey, -0.9, 0.9);
               want = at.add(0.0, g + s.pelvis / -16.0F, 0.0);
               weight = Mth.clamp((8.0F - palm.y) / 3.0F, 0.0F, 1.0F);
            }
         }

         if (want == null || at.distanceTo(want) > 1.6) {
            weight = 0.0F;
         }

         s.handW[i] = approach(s.handW[i], weight, hz, dt);
         s.palmError[i] = -1.0;
         if (s.handW[i] > 0.01F && want != null) {
            Vector3f goal = k.model(at.lerp(want, s.handW[i]));
            k.arm(side, goal, new Vector3f(i == 0 ? -7.7F : 7.7F, 15.6F, -0.2F));
            Vec3 got = k.world(k.point("hand_" + side, new Vector3f(i == 0 ? -7.7F : 7.7F, 15.6F, -0.2F)));
            s.palm[i] = got;
            if (weight > 0.99F && s.handW[i] > 0.97F) {
               s.palmError[i] = got.distanceTo(want);
            }
         }
      }
   }

   /** the underside edge of the first solid block above the doorway, on the side it is coming from */
   static Vec3 lintel(WendigoEntity e, BlockPos door, Vec3 dir) {
      Level l = e.level();
      BlockPos.MutableBlockPos p = door.mutable();

      for (int i = 0; i < 5; i++) {
         p.move(Direction.UP);
         VoxelShape sh = l.getBlockState(p).getCollisionShape(l, p);
         if (!sh.isEmpty() && !(l.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) {
            double y = p.getY() + sh.min(Direction.Axis.Y);
            Direction f = Direction.getNearest(dir.x, 0.0, dir.z);
            Vec3 n = Vec3.atLowerCornerOf(f.getNormal());
            Vec3 right = new Vec3(-n.z, 0.0, n.x);
            return new Vec3(door.getX() + 0.5, y + 0.07, door.getZ() + 0.5).subtract(n.scale(0.56)).add(right.scale(0.22));
         }
      }

      return null;
   }

   private static Vec3 face(WendigoEntity e, Vec3 at, Vec3 dir) {
      Vec3 a = at.subtract(dir.scale(1.0));
      BlockHitResult h = e.level().clip(new ClipContext(a, a.add(dir.scale(2.2)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, e));
      return h.getType() == HitResult.Type.BLOCK ? h.getLocation().subtract(dir.scale(0.09)) : null;
   }

   private static Vec3 edge(WendigoEntity e, BlockPos top, Vec3 at, Vec3 dir) {
      Direction f = Direction.getNearest(dir.x, 0.0, dir.z);
      double y = top.getY() + 1.02;
      return f.getAxis() == Direction.Axis.X
         ? new Vec3(top.getX() + (f.getStepX() > 0 ? 0.14 : 0.86), y, at.z)
         : new Vec3(at.x, y, top.getZ() + (f.getStepZ() > 0 ? 0.14 : 0.86));
   }

   // ------------------------------------------------------------------------------------------------ geometry
   /** forward and inverse kinematics in the renderer's own model space (1/16 block units) */
   static final class Solver {
      private final Function<String, GeoBone> bones;
      private final Map<GeoBone, Matrix4f> cache = new HashMap<>();
      private final Vec3 pos;
      private final Quaternionf turn;

      Solver(WendigoEntity e, Function<String, GeoBone> bones, float partial) {
         this.bones = bones;
         this.pos = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()) + 0.01, Mth.lerp(partial, e.zo, e.getZ()));
         this.turn = new Quaternionf().rotationY((180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)) * Mth.DEG_TO_RAD);
      }

      GeoBone bone(String n) {
         return this.bones.apply(n);
      }

      void dirty() {
         this.cache.clear();
      }

      Vector3f pivot(String n) {
         GeoBone b = this.bone(n);
         return b == null ? new Vector3f() : new Vector3f(b.getPivotX(), b.getPivotY(), b.getPivotZ());
      }

      Matrix4f matrix(GeoBone b) {
         Matrix4f m = this.cache.get(b);
         if (m == null) {
            m = b.getParent() == null ? new Matrix4f() : new Matrix4f(this.matrix(b.getParent()));
            m.translate(-b.getPosX() + b.getPivotX(), b.getPosY() + b.getPivotY(), b.getPosZ() + b.getPivotZ());
            m.rotateZ(b.getRotZ()).rotateY(b.getRotY()).rotateX(b.getRotX());
            m.translate(-b.getPivotX(), -b.getPivotY(), -b.getPivotZ());
            this.cache.put(b, m);
         }

         return m;
      }

      Vector3f point(String bone, Vector3f p) {
         GeoBone b = this.bone(bone);
         return b == null ? new Vector3f(p) : this.matrix(b).transformPosition(new Vector3f(p));
      }

      Vec3 world(Vector3f m) {
         Vector3f v = this.turn.transform(new Vector3f(m)).div(16.0F);
         return this.pos.add(v.x, v.y, v.z);
      }

      Vector3f model(Vec3 w) {
         Vector3f v = new Vector3f((float)(w.x - this.pos.x), (float)(w.y - this.pos.y), (float)(w.z - this.pos.z)).mul(16.0F);
         return new Quaternionf(this.turn).conjugate().transform(v);
      }

      private Quaternionf rotation(GeoBone b) {
         return b == null ? new Quaternionf() : this.matrix(b).getNormalizedRotation(new Quaternionf());
      }

      private void set(GeoBone b, Quaternionf world) {
         Quaternionf l = this.rotation(b.getParent()).conjugate().mul(world);
         Vector3f a = l.getEulerAnglesZYX(new Vector3f());
         if (Float.isFinite(a.x) && Float.isFinite(a.y) && Float.isFinite(a.z)) {
            b.setRotX(a.x);
            b.setRotY(a.y);
            b.setRotZ(a.z);
         }

         this.dirty();
      }

      /** bend b and aim a so that tip lands on the target; the tip bone keeps the attitude the clip gave it */
      private void two(GeoBone a, GeoBone b, GeoBone tip, Vector3f tipRest, Vector3f target, boolean keep) {
         if (a == null || b == null || tip == null) {
            return;
         }

         Vector3f pa = this.point(a.getName(), new Vector3f(a.getPivotX(), a.getPivotY(), a.getPivotZ()));
         Vector3f pb = this.point(b.getName(), new Vector3f(b.getPivotX(), b.getPivotY(), b.getPivotZ()));
         Vector3f pc = this.point(tip.getName(), tipRest);
         Quaternionf ra = this.rotation(a);
         Quaternionf rb = this.rotation(b);
         Quaternionf rt = this.rotation(tip);
         Vector3f u = new Vector3f(pa).sub(pb);
         Vector3f v = new Vector3f(pc).sub(pb);
         float l1 = u.length();
         float l2 = v.length();
         if (l1 < 0.01F || l2 < 0.01F) {
            return;
         }

         float d = Mth.clamp(new Vector3f(target).sub(pa).length(), Math.abs(l1 - l2) + 0.3F, (l1 + l2) * 0.998F);
         Vector3f axis = new Vector3f(u).cross(v);
         if (axis.lengthSquared() < 1.0E-4F) {
            axis.set(1.0F, 0.0F, 0.0F);
            ra.transform(axis);
         }

         axis.normalize();
         float now = (float)Math.acos(Mth.clamp(u.dot(v) / (l1 * l2), -1.0F, 1.0F));
         float want = (float)Math.acos(Mth.clamp((l1 * l1 + l2 * l2 - d * d) / (2.0F * l1 * l2), -1.0F, 1.0F));
         Quaternionf q1 = new Quaternionf().rotationAxis(want - now, axis.x, axis.y, axis.z);
         Vector3f bent = q1.transform(new Vector3f(v)).add(pb).sub(pa);
         Quaternionf q2 = new Quaternionf().rotationTo(bent, new Vector3f(target).sub(pa));
         this.set(a, new Quaternionf(q2).mul(ra));
         this.set(b, new Quaternionf(q2).mul(q1).mul(rb));
         if (keep) {
            this.set(tip, rt);
         }
      }

      void leg(String side, Vector3f target) {
         GeoBone thigh = this.bone("thigh_" + side);
         GeoBone shin = this.bone("shin_" + side);
         GeoBone foot = this.bone("foot_" + side);
         GeoBone hoof = this.bone("hoof_" + side);
         if (foot == null || hoof == null) {
            return;
         }

         // the metatarsal keeps its slant, so the ankle has to go where the hoof goes
         Quaternionf keep = this.rotation(hoof);
         Vector3f h = this.point("hoof_" + side, this.pivot("hoof_" + side));
         Vector3f ankle = this.point("foot_" + side, this.pivot("foot_" + side));
         this.two(thigh, shin, foot, this.pivot("foot_" + side), new Vector3f(ankle).add(target).sub(h), true);
         this.set(hoof, keep);
      }

      void arm(String side, Vector3f target, Vector3f palm) {
         GeoBone arm = this.bone("arm_" + side);
         GeoBone fore = this.bone("fore_" + side);
         GeoBone hand = this.bone("hand_" + side);
         if (hand == null) {
            return;
         }

         for (int i = 0; i < 2; i++) {
            Vector3f p = this.point("hand_" + side, palm);
            Vector3f wrist = this.point("hand_" + side, this.pivot("hand_" + side));
            this.two(arm, fore, hand, this.pivot("hand_" + side), new Vector3f(wrist).add(target).sub(p), true);
         }
      }
   }
}
