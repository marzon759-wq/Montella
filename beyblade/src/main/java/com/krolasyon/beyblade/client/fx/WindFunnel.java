package com.krolasyon.beyblade.client.fx;

import com.krolasyon.beyblade.client.Fx;
import com.krolasyon.beyblade.compat.V;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A tornado built from three things: torn wind shells that turn faster near the narrow foot, clouds of dust carried
 * around the outside, and rocks caught in the updraft. The axis bends, so the whole column snakes while it turns.
 */
public final class WindFunnel {
    private static final ResourceLocation ROCK = V.rl("minecraft", "textures/block/cobblestone.png");
    private static final int SLICES = 36;
    private static final float[] FOOT = {0.62F, 0.57F, 0.49F};
    private static final float[] MID = {0.74F, 0.76F, 0.75F};
    private static final float[] TOP = {0.90F, 0.92F, 0.94F};

    private WindFunnel() {
    }

    private static float hash(int n) {
        return Mth.frac(Mth.sin(n * 12.9898F) * 43758.547F);
    }

    private static float[] shade(float f, float k) {
        float[] c = f < 0.35F ? Fx.lerp(f / 0.35F, FOOT, MID) : Fx.lerp((f - 0.35F) / 0.65F, MID, TOP);
        return new float[]{c[0] * k, c[1] * k, c[2] * k};
    }

    /**
     * @param foot radius on the ground, @param mouth radius at the top, @param sway how far the axis bends (blocks)
     * @param dir  +1 / -1 turning sense, @param light 0..1 brightness of the place
     */
    public static void draw(
        PoseStack pose, MultiBufferSource buf, Quaternionf cam, Vec3 base, float height, float foot, float mouth, float sway, float t, int seed, int dir, float fade, float light
    ) {
        if (height < 0.2F || fade <= 0.01F) {
            return;
        }
        Matrix4f m = pose.last().pose();
        float[][] ax = new float[SLICES + 1][2];
        float[] rad = new float[SLICES + 1];
        for (int j = 0; j <= SLICES; j++) {
            float f = j / (float)SLICES;
            float bend = sway * (0.12F + f * f);
            ax[j][0] = (float)base.x + bend * Mth.sin(t * 0.08F - f * 4.2F + seed * 1.9F) + 0.25F * bend * Mth.sin(t * 0.21F - f * 9.0F);
            ax[j][1] = (float)base.z + bend * Mth.cos(t * 0.067F - f * 3.7F + seed * 1.3F) + 0.25F * bend * Mth.cos(t * 0.19F - f * 8.0F);
            float flare = 0.22F * (float)Math.exp(-f * 22.0F);
            float bulge = 1.0F + 0.10F * Mth.sin(f * 15.0F - t * 0.42F + seed);
            rad[j] = (foot + (mouth - foot) * ((float)Math.pow(f, 1.45) + flare)) * bulge * (0.55F + 0.45F * fade);
        }
        int seg = Mth.clamp((int)(mouth * 3.0F) + 18, 24, 48);
        for (int layer = 0; layer < 4; layer++) {
            float rs = 0.70F + 0.16F * layer;
            float a = (layer == 0 ? 0.95F : 0.80F - 0.13F * layer) * fade;
            float speed = 0.115F - 0.018F * layer;
            VertexConsumer vc = Fx.bufT(buf, SpinAura.GALE, a);
            shell(vc, m, base, ax, rad, height, rs, seg, dir * t * speed + layer * 0.27F, 1.1F - 0.15F * layer, light * (0.62F + 0.13F * layer), layer * 0.23F - t * 0.012F, dir);
            Fx.alpha = 1.0F;
        }
        clouds(buf, m, cam, base, ax, rad, height, foot, mouth, t, seed, dir, fade, light);
        rocks(buf, m, base, ax, rad, height, foot, t, seed, dir, fade, light);
    }

    private static void shell(
        VertexConsumer vc, Matrix4f m, Vec3 base, float[][] ax, float[] rad, float height, float rs, int seg, float turn, float slant, float light, float vOff, int dir
    ) {
        for (int j = 0; j < SLICES; j++) {
            float f0 = j / (float)SLICES;
            float f1 = (j + 1) / (float)SLICES;
            float y0 = (float)base.y + f0 * height;
            float y1 = (float)base.y + f1 * height;
            float r0 = rad[j] * rs;
            float r1 = rad[j + 1] * rs;
            for (int i = 0; i < seg; i++) {
                float a0 = i * Mth.TWO_PI / seg;
                float a1 = (i + 1) * Mth.TWO_PI / seg;
                // darker on one side: gives the column volume without real lights
                float s0 = light * (0.80F + 0.20F * Mth.cos(a0 - 0.8F));
                float s1 = light * (0.80F + 0.20F * Mth.cos(a1 - 0.8F));
                float u0 = i / (float)seg - turn;
                float u1 = (i + 1) / (float)seg - turn;
                // the texture climbs as it goes round, so the streaks read as a spiral
                float v0 = f0 * 4.0F + vOff;
                float v1 = f1 * 4.0F + vOff;
                float c0 = dir * slant * f0;
                float c1 = dir * slant * f1;
                float w0 = i / (float)seg;
                float w1 = (i + 1) / (float)seg;
                point(vc, m, ax[j], r0, a0, y0, shade(f0, s0), u0 + c0, v0 - dir * w0);
                point(vc, m, ax[j + 1], r1, a0, y1, shade(f1, s0), u0 + c1, v1 - dir * w0);
                point(vc, m, ax[j + 1], r1, a1, y1, shade(f1, s1), u1 + c1, v1 - dir * w1);
                point(vc, m, ax[j], r0, a1, y0, shade(f0, s1), u1 + c0, v0 - dir * w1);
            }
        }
    }

    private static void point(VertexConsumer vc, Matrix4f m, float[] ax, float r, float a, float y, float[] c, float u, float v) {
        Fx.v(vc, m, ax[0] + Mth.cos(a) * r, y, ax[1] + Mth.sin(a) * r, c[0], c[1], c[2], u, v);
    }

    private static void clouds(
        MultiBufferSource buf, Matrix4f m, Quaternionf cam, Vec3 base, float[][] ax, float[] rad, float height, float foot, float mouth, float t, int seed, int dir, float fade, float light
    ) {
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(cam);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(cam);
        VertexConsumer vc = Fx.bufT(buf, FxParticles.PUFF, 1.0F);
        int skirt = FxParticles.count(26);
        int body = FxParticles.count(44);
        for (int i = 0; i < skirt + body; i++) {
            float rnd = hash(i + seed * 101);
            float rnd2 = hash(i * 7 + 13 + seed);
            boolean low = i < skirt;
            float life = Mth.frac(t * (low ? 0.022F : 0.011F) * (0.7F + 0.6F * rnd) + rnd2);
            float f = low ? 0.05F * life : 0.03F + 0.95F * life;
            int j = Math.min(SLICES, (int)(f * SLICES));
            float r = low ? foot * (1.1F + 1.9F * life) + 0.3F : rad[j] * (0.92F + 0.2F * rnd);
            float a = dir * t * (low ? 0.22F : 0.34F - 0.17F * f) + rnd * Mth.TWO_PI + i * 2.4F;
            float size = low ? foot * (0.9F + 1.3F * life) + 0.35F : rad[j] * (0.55F + 0.4F * rnd2) + 0.25F;
            float alpha = (low ? 0.75F : 0.42F) * Mth.sin(life * Mth.PI) * fade;
            float[] c = shade(f, light * (0.92F + 0.12F * rnd));
            int frame = 1 + (int)(life * 7.0F);
            float u = (frame % 4) * 0.25F;
            float v = (frame / 4) * 0.25F;
            Vector3f o = new Vector3f(ax[j][0] + Mth.cos(a) * r, (float)base.y + f * height + (low ? 0.15F + size * 0.22F : 0.0F), ax[j][1] + Mth.sin(a) * r);
            float q = rnd2 * Mth.TWO_PI + dir * t * 0.03F;
            Vector3f rx = new Vector3f(right).mul(Mth.cos(q)).add(new Vector3f(up).mul(Mth.sin(q)));
            Vector3f ry = new Vector3f(up).mul(Mth.cos(q)).sub(new Vector3f(right).mul(Mth.sin(q)));
            FxParticles.quad(vc, m, o, rx, ry, size, size, u, v, u + 0.25F, v + 0.25F, c[0], c[1], c[2], alpha);
        }
    }

    private static void rocks(
        MultiBufferSource buf, Matrix4f m, Vec3 base, float[][] ax, float[] rad, float height, float foot, float t, int seed, int dir, float fade, float light
    ) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(ROCK));
        int n = FxParticles.count(18);
        for (int i = 0; i < n; i++) {
            float rnd = hash(i * 3 + 5 + seed * 17);
            float life = Mth.frac(t * 0.009F * (0.7F + 0.8F * rnd) + i / (float)n);
            float f = life * 0.8F;
            int j = Math.min(SLICES, (int)(f * SLICES));
            float a = dir * t * (0.36F - 0.18F * f) + i * 2.4F;
            float r = rad[j] * (1.05F + 0.25F * rnd);
            float size = (0.10F + 0.16F * rnd) * (0.7F + 0.45F * foot) * Mth.sin(life * Mth.PI) * fade;
            FxParticles.cube(
                vc, m, new Vector3f(ax[j][0] + Mth.cos(a) * r, (float)base.y + f * height + 0.2F, ax[j][1] + Mth.sin(a) * r), size, t * 0.3F + i, light
            );
        }
    }
}
