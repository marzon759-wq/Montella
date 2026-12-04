package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The blader's mana: when a bey uses a special move, the player who launched it bursts into an aura in the colour
 * of the bey, like the bladers of the anime. A magic circle turns at their feet, flames of mana rise around them,
 * spirals of light climb up and a pillar of light goes up into the sky. In first person only the circle and the
 * particles are drawn, so the screen stays clear.
 */
public final class BladerAura {
   /** How long the aura lasts after a special move starts, in ticks. */
   public static final int LENGTH = 80;

   private BladerAura() {
   }

   /** A special move just started on this bey. */
   public static void start(BeybladeEntity e) {
      if (e.getOwnerId() != null) {
         e.auraTime = e.tickCount;
      }
   }

   private static Player owner(BeybladeEntity e) {
      UUID id = e.getOwnerId();
      return id == null ? null : e.level().getPlayerByUUID(id);
   }

   private static float strength(float age) {
      if (age < 0.0F || age >= LENGTH) {
         return 0.0F;
      }
      float in = Mth.clamp(age / 6.0F, 0.0F, 1.0F);
      float out = Mth.clamp((LENGTH - age) / 22.0F, 0.0F, 1.0F);
      return in * out;
   }

   private static boolean firstPerson(Player p) {
      Minecraft mc = Minecraft.getInstance();
      return mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson();
   }

   /** Every client tick: mana particles around the blader. */
   public static void tick(BeybladeEntity e, float[] col) {
      float age = e.tickCount - e.auraTime;
      float s = strength(age);
      if (s <= 0.0F) {
         return;
      }
      Player p = owner(e);
      if (p == null) {
         return;
      }
      RandomSource r = e.level().getRandom();
      DustParticleOptions dust = new DustParticleOptions(new Vector3f(col[0], col[1], col[2]), 0.8F);
      DustParticleOptions white = new DustParticleOptions(new Vector3f(Math.min(1.0F, col[0] + 0.5F), Math.min(1.0F, col[1] + 0.5F), Math.min(1.0F, col[2] + 0.5F)), 0.6F);
      boolean fp = firstPerson(p);
      int n = (int)((fp ? 2 : 4) * s) + 1;
      for (int i = 0; i < n; i++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double rr = (fp ? 0.9 : 0.45) + r.nextDouble() * 0.6;
         double y = r.nextDouble() * (fp ? 0.6 : 2.0);
         e.level().addParticle(i % 3 == 0 ? white : dust, p.getX() + Math.cos(a) * rr, p.getY() + y, p.getZ() + Math.sin(a) * rr, 0.0, 0.08 + r.nextDouble() * 0.12, 0.0);
      }
      if (r.nextFloat() < 0.25F * s) {
         double a = r.nextDouble() * Math.PI * 2.0;
         e.level().addParticle(ParticleTypes.END_ROD, p.getX() + Math.cos(a) * 0.8, p.getY() + 0.1, p.getZ() + Math.sin(a) * 0.8, 0.0, 0.12 + r.nextDouble() * 0.1, 0.0);
      }
      if (age < 3.0F) {
         // the burst when the mana breaks out
         for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2.0 / 24.0;
            e.level().addParticle(dust, p.getX() + Math.cos(a) * 0.4, p.getY() + 0.2, p.getZ() + Math.sin(a) * 0.4, Math.cos(a) * 0.35, 0.05, Math.sin(a) * 0.35);
         }
      }
   }

   /** Called from the bey's render, with the pose at the bey. */
   public static void render(BeybladeEntity e, float partial, float t, double ex, double ey, double ez, PoseStack pose, MultiBufferSource buf, Quaternionf cam, float[] col) {
      float age = t - e.auraTime;
      float s = strength(age);
      if (s <= 0.0F) {
         return;
      }
      Player p = owner(e);
      if (p == null) {
         return;
      }
      double ox = Mth.lerp(partial, p.xo, p.getX()) - ex;
      double oy = Mth.lerp(partial, p.yo, p.getY()) - ey;
      double oz = Mth.lerp(partial, p.zo, p.getZ()) - ez;
      boolean fp = firstPerson(p);
      float burst = age < 10.0F ? 1.0F - age / 10.0F : 0.0F;
      float[] hot = {Math.min(1.0F, col[0] * 0.6F + 0.45F), Math.min(1.0F, col[1] * 0.6F + 0.45F), Math.min(1.0F, col[2] * 0.6F + 0.45F)};
      float[] none = {0.0F, 0.0F, 0.0F};

      pose.pushPose();
      pose.translate(ox, oy, oz);
      // 1. the magic circle turning at the feet, and the shock ring when the mana breaks out
      pose.pushPose();
      pose.translate(0.0, 0.03, 0.0);
      pose.mulPose(Axis.YP.rotationDegrees(t * 4.0F));
      float cs = 2.6F + 0.15F * Mth.sin(t * 0.4F);
      Fx.groundQuad(Fx.buf(buf, Fx.SIGIL), pose.last().pose(), 0.0F, cs, Fx.c(col[0], col[1], col[2], 1.1F * s));
      pose.popPose();
      Matrix4f m = pose.last().pose();
      VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
      Fx.ring(vc, m, 0.05F, 1.0F, 1.35F, 48, Fx.c(hot[0], hot[1], hot[2], 0.9F * s), none, 6.0F, -t * 0.05F);
      if (burst > 0.0F) {
         float rr = 0.8F + (1.0F - burst) * 5.0F;
         Fx.ring(vc, m, 0.08F, rr - 0.9F, rr, 48, none, Fx.c(hot[0], hot[1], hot[2], 1.4F * burst), 6.0F, 0.0F);
      }
      if (!fp) {
         // 2. flames of mana around the body
         vc = Fx.buf(buf, Fx.WISP);
         for (int layer = 0; layer < 3; layer++) {
            float r0 = 0.62F - layer * 0.1F;
            float h = (2.3F + layer * 0.45F) * (0.85F + 0.15F * Mth.sin(t * 0.5F + layer)) * (1.0F + burst * 0.5F);
            float k = (layer == 0 ? 0.9F : 0.6F) * s;
            Fx.band(vc, m, r0, 0.0F, r0 * 0.55F, h, 18, Fx.c(hot[0], hot[1], hot[2], k), none, 3.0F + layer, t * 0.02F * (layer % 2 == 0 ? 1 : -1), 1.0F, -t * (0.07F + layer * 0.02F));
         }
         // tongues licking upwards
         for (int i = 0; i < 10; i++) {
            float a = i * Mth.TWO_PI / 10.0F + t * 0.05F;
            float flick = 0.5F + 0.5F * Mth.sin(t * 0.9F + i * 2.3F);
            float h = (1.2F + 1.5F * flick) * s;
            float ca = Mth.cos(a), sa = Mth.sin(a);
            float r0 = 0.55F, r1 = 0.3F;
            float w = 0.22F;
            float[] p0 = {ca * r0 - sa * w, 0.1F, sa * r0 + ca * w};
            float[] p1 = {ca * r1 - sa * w * 0.3F, 0.1F + h, sa * r1 + ca * w * 0.3F};
            float[] p2 = {ca * r1 + sa * w * 0.3F, 0.1F + h, sa * r1 - ca * w * 0.3F};
            float[] p3 = {ca * r0 + sa * w, 0.1F, sa * r0 - ca * w};
            Fx.quad(vc, m, p0, p1, p2, p3, 0.0F, -t * 0.1F, 1.0F, 1.0F - t * 0.1F, Fx.c(col[0], col[1], col[2], 1.2F * s), none);
         }
         // 3. spirals of light climbing up
         vc = Fx.buf(buf, Fx.SOFT);
         for (int i = 0; i < 3; i++) {
            Fx.helix(vc, m, 0.0F, 3.0F, 0.95F, 0.35F, t * 0.3F + i * 2.094F, 1.6F, 0.12F, 40, Fx.c(hot[0], hot[1], hot[2], 1.0F * s), none, t * 0.1F);
         }
         // 4. the pillar of light into the sky, and the glow on the blader
         vc = Fx.bufT(buf, Fx.WISP, 0.32F * s);
         Fx.beam(vc, m, new Vec3(0.0, 0.0, 0.0), new Vec3(0.0, 9.0 + burst * 4.0, 0.0), 1.3F + burst, Fx.c(hot[0], hot[1], hot[2], 1.0F), Fx.c(col[0], col[1], col[2], 0.0F), 0.25F, -t * 0.3F);
         Fx.alpha = 1.0F;
         vc = Fx.buf(buf, Fx.FLARE);
         Fx.billboard(vc, pose, cam, 0.0, 1.0, 0.0, (2.6F + burst * 3.0F) * (0.9F + 0.1F * Mth.sin(t * 1.3F)), t * 1.5F, Fx.c(col[0], col[1], col[2], 0.55F * s));
      } else {
         // first person: a low swirl around the feet only
         vc = Fx.buf(buf, Fx.SOFT);
         for (int i = 0; i < 2; i++) {
            Fx.helix(vc, m, 0.0F, 0.5F, 1.3F, 1.1F, t * 0.3F + i * 3.14F, 1.0F, 0.1F, 32, Fx.c(hot[0], hot[1], hot[2], 0.9F * s), none, t * 0.1F);
         }
      }
      pose.popPose();
   }
}
