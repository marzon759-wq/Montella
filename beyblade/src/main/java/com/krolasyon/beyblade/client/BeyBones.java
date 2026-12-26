package com.krolasyon.beyblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

public final class BeyBones {
    public static final String ROOT = "root";
    public static final String TILT = "tilt";
    public static final String MOTION = "motion";
    public static final String SPIN = "spin";
    public static final String TIP_LAG = "tip_lag";
    public static final String TIP = "tip";
    public static final String TRACK = "track";
    public static final String WHEEL = "wheel";
    public static final String RING = "ring";
    public static final String BOLT = "bolt";
    public static float explode;
    private static final float[] APART = new float[]{3.4F, 2.6F, 1.8F, 0.9F, 0.0F};

    private BeyBones() {
    }

    public static void render(BeyRig rig, String bone, PoseStack pose, MultiBufferSource buf, int light) {
        int slice = switch (bone) {
            case "bolt" -> 0;
            case "ring" -> 1;
            case "wheel" -> 2;
            case "track" -> 3;
            case "tip" -> 4;
            case "motion" -> -2;
            default -> -1;
        };
        if (slice != -1) {
            pose.pushPose();
            pose.scale(0.45F, 0.45F, 0.45F);
            if (slice == -2) {
                if (explode <= 0.0F) {
                    BeyFx.ghosts(rig, pose, buf, light);
                }
            } else {
                if (explode > 0.0F) {
                    pose.translate(0.0F, APART[slice] * explode, 0.0F);
                }

                ModeShift.apply(rig, slice, pose);
                float g = rig.glow + rig.flash * 0.8F + ModeShift.glow(rig, slice);
                rig.mesh.renderSlice(slice, pose, buf, light, rig.overlay, rig.parts, rig.glowCol[0] * g, rig.glowCol[1] * g, rig.glowCol[2] * g);
            }

            pose.popPose();
        }
    }
}
