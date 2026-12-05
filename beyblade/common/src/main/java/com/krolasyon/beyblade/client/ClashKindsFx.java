package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** The look of the clash kinds (entity.ClashKinds): the aerial smash, the combo rush and the equal-power burst. */
public final class ClashKindsFx {
   private static final float[] BLACK = new float[]{0.0F, 0.0F, 0.0F};
   private static final float[] WHITE = new float[]{1.0F, 1.0F, 1.0F};

   private ClashKindsFx() {
   }

   private static float ease(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
   }

   private static float[] k(float[] c, float k) {
      return new float[]{c[0] * k, c[1] * k, c[2] * k};
   }

   public static void render(BeybladeEntity e, float partial, float t, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
      float[] col = SpecialClashFx.color(e);
      Matrix4f m = pose.last().pose();
      // aerial smash: the bey is driven into the floor, a dust ring and a crack of light round it
      float aa = t - (float)e.aerialTime;
      if (aa >= 0.0F && aa < 22.0F) {
         float f = 1.0F - aa / 22.0F;
         float r = 0.4F + ease(aa / 10.0F) * 2.6F;
         VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
         Fx.ring(vc, m, 0.06F, r - 0.8F, r, 48, BLACK, k(WHITE, 1.2F * f), 4.0F, 0.0F);
         vc = Fx.bufT(buf, Fx.SMOKE, 0.7F * f);
         Fx.ring(vc, m, 0.15F, r * 0.6F, r * 1.2F, 32, k(new float[]{0.8F, 0.75F, 0.7F}, 1.0F), new float[]{0.4F, 0.38F, 0.35F}, 2.0F, aa * 0.02F);
         Fx.alpha = 1.0F;
         vc = Fx.buf(buf, Fx.FLARE);
         Fx.billboard(vc, pose, cam, 0.0, 0.3, 0.0, 2.4F * f + 0.4F, t * 5.0F, k(WHITE, f));
      }
      // combo rush: one ring of sparks more for every hit in the chain, the colour of the bey
      float ca = t - (float)e.comboFxTime;
      if (ca >= 0.0F && ca < 16.0F && e.comboFxCount >= 2) {
         float f = 1.0F - ca / 16.0F;
         int n = Math.min(e.comboFxCount, 6);
         VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
         for (int i = 0; i < n - 1; i++) {
            float r = 0.6F + i * 0.28F + ease(ca / 8.0F) * 0.6F;
            Fx.ring(vc, m, 0.3F + i * 0.06F, r - 0.12F, r, 40, BLACK, k(col, (1.0F + 0.2F * n) * f), 6.0F, t * 0.1F);
         }
         vc = Fx.buf(buf, Fx.FLARE);
         for (int i = 0; i < n; i++) {
            double a = t * 0.4 + i * Math.PI * 2.0 / n;
            float r = 0.8F + 0.1F * n;
            Fx.billboard(vc, pose, cam, Math.cos(a) * r, 0.45, Math.sin(a) * r, 0.5F + 0.08F * n, t * 6.0F, k(col, 1.3F * f));
         }
      }
      // equal-power burst: a dome of light between the two and a flat shockwave over the floor
      float ea = t - (float)e.eqBurstTime;
      if (ea >= 0.0F && ea < 28.0F) {
         float f = 1.0F - ea / 28.0F;
         float r = 0.5F + ease(ea / 12.0F) * 5.0F;
         VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
         Fx.ring(vc, m, 0.1F, r - 1.0F, r, 64, BLACK, k(col, 1.6F * f), 6.0F, 0.0F);
         Fx.ring(vc, m, 0.12F, r * 0.6F - 0.4F, r * 0.6F, 64, BLACK, k(WHITE, 1.2F * f), 6.0F, 0.0F);
         vc = Fx.bufT(buf, Fx.SOFT, 0.8F * f);
         Fx.sphere(vc, m, 0.3F, 0.5F + ease(ea / 6.0F) * 1.6F, Mth.PI * 0.5F, 6, 20, k(col, 1.3F), 1.0F, 1.0F, 0.0F, 0.0F);
         Fx.alpha = 1.0F;
         vc = Fx.buf(buf, Fx.FLARE);
         Fx.billboard(vc, pose, cam, 0.0, 0.5, 0.0, 5.0F * f + 0.5F, t * 3.0F, k(WHITE, 1.4F * f));
         Fx.billboard(vc, pose, cam, 0.0, 0.5, 0.0, 3.0F * f, -t * 4.0F, k(col, 1.5F * f));
      }
   }
}
