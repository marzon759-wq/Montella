package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

public final class ModeShift {
    public static final float LENGTH = 22.0F;
    private static final float[][] POSE = new float[][]{{0.0F, 0.78F, 1.04F}, {60.0F, 0.95F, 1.0F}, {120.0F, 1.32F, 0.98F}, {30.0F, 1.0F, 1.0F}};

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
        if (x < 0.55F) {
            return 1.0F - x * x / 0.3025F;
        } else {
            float k = (x - 0.775F) / 0.225F;
            float k2 = (x - 0.92F) / 0.08F;
            return x < 0.85F ? Math.max(0.0F, 0.12F * (1.0F - k * k)) : Math.max(0.0F, 0.035F * (1.0F - k2 * k2));
        }
    }

    public static void apply(BeyRig rig, int slice, PoseStack pose) {
        BeybladeEntity e = rig.e;
        int mode = e.getMode();
        float[] to = rel(e, mode);
        float age = rig.t - (float)e.modeTime;
        float rot = to[0];
        float track = to[1];
        float spread = to[2];
        float lift = 0.0F;
        if (age >= 0.0F && age < 22.0F && e.modeFrom >= 0) {
            float[] from = rel(e, e.modeFrom);
            float p = age / 22.0F;
            float turn = Mth.clamp((p - 0.25F) / 0.4F, 0.0F, 1.0F);
            float k = easeOutBack(turn);
            rot = Mth.lerp(k, from[0], to[0]);
            track = Mth.lerp(Mth.clamp(k, 0.0F, 1.1F), from[1], to[1]);
            spread = Mth.lerp(turn, from[2], to[2]);
            float up = p < 0.25F ? Mth.sin(p / 0.25F * (float) (Math.PI / 2)) : (p < 0.6F ? 1.0F : bounce((p - 0.6F) / 0.4F));
            lift = up;
        }

        float[] span = rig.mesh.trackSpan(rig.parts);
        float b = span[0];
        float h = span[1] - span[0];
        if (slice == 3) {
            pose.translate(0.0F, b, 0.0F);
            pose.scale(1.0F, track, 1.0F);
            pose.translate(0.0F, -b, 0.0F);
        } else if (slice != 4) {
            float apart = switch (slice) {
                case 0 -> 0.62F;
                case 1 -> 0.4F;
                default -> 0.2F;
            };
            pose.translate(0.0F, (track - 1.0F) * h + apart * lift, 0.0F);
            if (slice == 2) {
                pose.mulPose(Axis.YP.rotationDegrees(rot));
                pose.scale(spread, 1.0F, spread);
            } else if (slice == 0 && lift > 0.0F) {
                pose.mulPose(Axis.YP.rotationDegrees(-lift * 90.0F));
            }
        }
    }

    public static float glow(BeyRig rig, int slice) {
        BeybladeEntity e = rig.e;
        float age = rig.t - (float)e.modeTime;
        if (e.modeFrom >= 0 && !(age < 0.0F) && !(age >= 30.0F)) {
            float p = age / 22.0F;
            return p < 0.6F ? 0.35F * Mth.clamp(p / 0.25F, 0.0F, 1.0F) : 1.4F * Mth.clamp(1.0F - (age - 13.200001F) / 14.0F, 0.0F, 1.0F);
        } else {
            return 0.0F;
        }
    }
}
