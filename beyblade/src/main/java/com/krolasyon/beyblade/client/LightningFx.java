package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.LightningEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class LightningFx {
    public static final ResourceLocation EYE = V.rl("librabeyblade", "textures/fx/evileye.png");
    private static final float[] VIOLET = new float[]{0.6F, 0.12F, 1.0F};
    private static final float[] LILAC = new float[]{0.85F, 0.6F, 1.0F};
    private static final float[] BLACK = new float[]{0.0F, 0.0F, 0.0F};
    public static final ResourceLocation CHUNK = V.rl("librabeyblade", "textures/fx/arena_chunk.png");

    private LightningFx() {
    }

    public static boolean possessed(BeybladeEntity e) {
        if (e instanceof LightningEntity) {
            return false;
        } else {
            for (LightningEntity l : e.level().getEntitiesOfClass(LightningEntity.class, e.getBoundingBox().inflate(32.0))) {
                if (l.clientAbility == 6 && l.getTargetId() == e.getId()) {
                    float at = l.abilityAge(0.0F);
                    if (at >= 12.0F && at < 132.0F) {
                        return true;
                    }
                }
            }

            return false;
        }
    }

    private static float[] k(float[] c, float k) {
        return new float[]{c[0] * k, c[1] * k, c[2] * k};
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }

    public static void render(
        LightningEntity e, float partial, float t, double ex, double ey, double ez, PoseStack pose, MultiBufferSource buf, Quaternionf cam
    ) {
        boolean was = Fx.dark;
        Fx.dark = false;

        try {
            int ab = e.clientAbility;
            float at = e.abilityAge(partial);
            VertexConsumer vc = Fx.bufT(buf, Fx.SOFT, 0.35F);
            Fx.ring(vc, pose.last().pose(), 0.04F, 0.0F, 1.0F + 0.08F * Mth.sin(t * 0.3F), 32, k(VIOLET, 0.5F), BLACK, 1.0F, 0.0F);
            Fx.alpha = 1.0F;
            if (ab == 6 && at >= 0.0F) {
                possession(e, at, t, partial, ex, ey, ez, pose, buf, cam);
            }

            if (ab == 2 && at >= 0.0F) {
                blackHole(at, t, pose, buf, cam);
            }

            if (ab == 5 && at >= 34.0F) {
                pillar(at - 34.0F, t, pose, buf, cam);
            }

            float bt = t - (float)e.darkBurstTime;
            if (bt >= 0.0F && bt < 36.0F) {
                burst(bt, t, e.burstX - ex, e.burstY - ey, e.burstZ - ez, pose, buf, cam);
            }
        } finally {
            Fx.dark = was;
        }
    }

    private static void possession(
        LightningEntity e, float at, float t, float partial, double ex, double ey, double ez, PoseStack pose, MultiBufferSource buf, Quaternionf cam
    ) {
        Entity tg = e.level().getEntity(e.getTargetId());
        float dur = (float)LightningEntity.L_DURATION[6];
        float fade = Mth.clamp(at / 6.0F, 0.0F, 1.0F) * Mth.clamp((132.0F - at) / 6.0F, 0.0F, 1.0F);
        VertexConsumer vc = Fx.bufT(buf, Fx.WISP, 0.7F * fade);
        Fx.band(vc, pose.last().pose(), 1.1F, 0.0F, 0.4F, 3.2F, 24, k(VIOLET, 1.2F), BLACK, 2.0F, t * 0.05F, 1.0F, -t * 0.08F);
        Fx.alpha = 1.0F;
        if (tg != null && !(at >= dur)) {
            Vec3 tp = new Vec3(
                Mth.lerp((double)partial, tg.xo, tg.getX()) - ex,
                Mth.lerp((double)partial, tg.yo, tg.getY()) - ey,
                Mth.lerp((double)partial, tg.zo, tg.getZ()) - ez
            );
            Vec3 from = new Vec3(0.0, 0.5, 0.0);
            float reach = ease(at / 12.0F);
            Vec3 to = from.lerp(tp.add(0.0, 0.4, 0.0), (double)reach);
            Matrix4f m = pose.last().pose();
            vc = Fx.bufT(buf, Fx.BOLT, 0.9F * fade);
            Fx.beam(vc, m, from, to, 0.35F + 0.1F * Mth.sin(t * 0.9F), k(VIOLET, 1.3F), k(LILAC, 1.2F), 0.6F, -t * 0.25F);
            Fx.alpha = 1.0F;
            vc = Fx.buf(buf, Fx.WISP);
            Fx.beam(vc, m, from, to, 0.9F, k(VIOLET, 0.6F * fade), k(VIOLET, 0.6F * fade), 0.3F, t * 0.1F);
            if (!(at < 12.0F)) {
                float hold = Mth.clamp((at - 12.0F) / 8.0F, 0.0F, 1.0F) * fade;
                pose.pushPose();
                pose.translate(tp.x, tp.y, tp.z);
                vc = Fx.bufT(buf, Fx.WISP, 0.85F * hold);
                Fx.band(
                    vc, pose.last().pose(), 0.75F, 0.0F, 0.35F, 2.4F + 0.3F * Mth.sin(t * 0.4F), 24, k(VIOLET, 1.4F), BLACK, 3.0F, t * 0.07F, 1.5F, -t * 0.12F
                );
                Fx.alpha = 1.0F;
                vc = Fx.buf(buf, Fx.WAVE);
                float pr = 0.6F + 0.25F * Mth.sin(t * 0.5F);
                Fx.ring(vc, pose.last().pose(), 0.05F, pr, pr + 0.5F, 32, BLACK, k(VIOLET, 1.1F * hold), 2.0F, t * 0.05F);
                pose.popPose();
                float open = Mth.clamp((at - 12.0F) / 10.0F, 0.0F, 1.0F);
                vc = Fx.bufT(buf, EYE, hold);
                Fx.billboard(vc, pose, cam, tp.x, tp.y + 1.6 + 0.08 * (double)Mth.sin(t * 0.2F), tp.z, 0.9F * open, 0.0F, new float[]{1.0F, 1.0F, 1.0F});
                Fx.alpha = 1.0F;
                vc = Fx.buf(buf, Fx.FLARE);
                Fx.billboard(vc, pose, cam, tp.x, tp.y + 1.6, tp.z, 1.8F * open, t * 3.0F, k(VIOLET, 0.5F * hold));
            }
        }
    }

    private static void blackHole(float at, float t, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
        float dur = (float)LightningEntity.L_DURATION[2];
        float f = Mth.clamp(at / 12.0F, 0.0F, 1.0F) * Mth.clamp((dur - at) / 12.0F, 0.0F, 1.0F);
        if (!(f <= 0.0F)) {
            Matrix4f m = pose.last().pose();
            VertexConsumer vc = Fx.bufT(buf, Fx.SOFT, 0.95F * f);
            Fx.sphere(vc, m, 1.6F, 0.75F * f, (float) Math.PI, 10, 20, BLACK, 1.0F, 1.0F, 0.0F, 0.0F);
            Fx.alpha = 1.0F;
            vc = Fx.buf(buf, Fx.WAVE);
            Fx.ringAround(vc, m, new Vec3(0.0, 1.6, 0.0), new Vec3(0.25, 1.0, 0.1), 0.7F * f, 1.2F * f, 40, k(VIOLET, 1.5F * f), t * 0.05F);
            vc = Fx.buf(buf, Fx.FLARE);

            for (int arm = 0; arm < 3; arm++) {
                for (int i = 0; i < 14; i++) {
                    float s = (float)i / 13.0F;
                    double r = 6.5 * (1.0 - (double)s) + 0.5;
                    double a = (double)(-t) * 0.12 + (double)arm * Math.PI * 2.0 / 3.0 + (double)s * 4.5;
                    float c = (0.4F + 0.9F * s) * f;
                    Fx.billboard(
                        vc,
                        pose,
                        cam,
                        Math.cos(a) * r,
                        0.15 + 1.45 * (double)s,
                        Math.sin(a) * r,
                        0.9F - 0.4F * s,
                        t * 2.0F + (float)i,
                        k(i % 2 == 0 ? VIOLET : LILAC, c)
                    );
                }
            }
        }
    }

    private static void burst(float bt, float t, double x, double y, double z, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
        float f = 1.0F - bt / 36.0F;
        pose.pushPose();
        pose.translate(x, y, z);
        Matrix4f m = pose.last().pose();
        float r = 0.4F + ease(bt / 14.0F) * 4.2F;
        VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
        Fx.ring(vc, m, 0.08F, r - 1.2F, r, 64, BLACK, k(VIOLET, 1.6F * f), 5.0F, 0.0F);
        vc = Fx.bufT(buf, Fx.SOFT, 0.8F * f);
        Fx.sphere(vc, m, 0.3F, 0.6F + ease(bt / 10.0F) * 2.2F, (float) Math.PI, 10, 20, k(VIOLET, 1.2F), 1.0F, 1.0F, 0.0F, 0.0F);
        Fx.alpha = 1.0F;
        vc = Fx.buf(buf, Fx.FLARE);
        Fx.billboard(vc, pose, cam, 0.0, 0.6, 0.0, 4.0F * f + 1.0F, t * 4.0F, k(LILAC, f));
        pose.popPose();
    }

    private static void pillar(float pt, float t, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
        float grow = ease(pt / 8.0F);
        float f = Mth.clamp((50.0F - pt) / 14.0F, 0.0F, 1.0F);
        if (!(f <= 0.0F)) {
            Matrix4f m = pose.last().pose();
            float top = 60.0F * grow;
            VertexConsumer vc = Fx.bufT(buf, Fx.WISP, 0.95F * f);
            Fx.band(vc, m, 1.4F, 0.0F, 1.1F, top, 32, k(LILAC, 1.6F), k(VIOLET, 1.2F), 3.0F, t * 0.06F, 12.0F, -t * 0.3F);
            Fx.alpha = 1.0F;
            vc = Fx.bufT(buf, Fx.SOFT, 0.6F * f);
            Fx.band(vc, m, 3.2F, 0.0F, 2.6F, top, 32, k(VIOLET, 1.0F), k(VIOLET, 0.5F), 1.0F, 0.0F, 1.0F, 0.0F);
            Fx.alpha = 1.0F;
            vc = Fx.buf(buf, Fx.FLARE);
            Fx.billboard(vc, pose, cam, 0.0, 0.5, 0.0, 6.0F * f, t * 3.0F, k(LILAC, f));
            vc = Fx.buf(buf, Fx.WAVE);

            for (int i = 0; i < 4; i++) {
                float h = (pt * 1.6F + (float)i * 15.0F) % 60.0F * grow;
                Fx.ring(vc, m, h, 1.6F, 3.4F, 32, BLACK, k(VIOLET, 0.9F * f), 3.0F, 0.0F);
            }

            vc = Fx.bufT(buf, CHUNK, 0.95F * f);

            for (int i = 0; i < 16; i++) {
                float h = (pt * (0.35F + 0.03F * (float)(i % 5)) + (float)i * 3.7F) % 24.0F * grow;
                double a = (double)i * 2.39996 + (double)pt * 0.05;
                double r = 1.6 + (double)(i % 4) * 0.6;
                Fx.billboard(
                    vc,
                    pose,
                    cam,
                    Math.cos(a) * r,
                    (double)h,
                    Math.sin(a) * r,
                    0.5F + (float)(i % 3) * 0.25F,
                    pt * (3.0F + (float)i),
                    new float[]{0.55F, 0.45F, 0.7F}
                );
            }

            Fx.alpha = 1.0F;
            if (pt >= 6.0F && pt < 40.0F) {
                float s = (pt - 6.0F) / 34.0F;
                float r = 1.0F + ease(s) * 14.0F;
                vc = Fx.buf(buf, Fx.WAVE);
                Fx.ring(vc, m, 0.12F, r - 2.0F, r, 96, BLACK, k(VIOLET, 1.6F * (1.0F - s)), 8.0F, 0.0F);
            }
        }
    }
}
