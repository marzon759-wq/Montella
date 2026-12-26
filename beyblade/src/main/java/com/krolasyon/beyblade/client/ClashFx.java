package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** The light of a hit: a white flash, a pressure ring on the floor, two half shells in the beys' colours and torn air. */
public final class ClashFx {
    private static final float[] NONE = {0.0F, 0.0F, 0.0F};

    private ClashFx() {
    }

    public static void render(BeyRig rig, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
        BeybladeEntity e = rig.e;
        float age = rig.t - (float)e.clashTime;
        boolean heavy = e.clashHeavy;
        float life = heavy ? 18.0F : 10.0F;
        // both beys know about the hit, only the lower id draws it
        if (e.getId() > e.clashOther || age < 0.0F || age > life) {
            return;
        }
        float x = age / life;
        float f = 1.0F - x;
        float g = easeOut(x);
        float[] ca = SpecialClashFx.color(e);
        float[] cb = e.level().getEntity(e.clashOther) instanceof BeybladeEntity o ? SpecialClashFx.color(o) : ca;
        pose.pushPose();
        pose.translate(e.clashX - rig.ex, e.clashY - rig.ey, e.clashZ - rig.ez);
        Matrix4f m = pose.last().pose();
        Vec3 n = new Vec3(e.clashNX, 0.0, e.clashNZ);
        Vec3 side = new Vec3(-n.z, 0.0, n.x);

        float flash = Math.max(0.0F, 1.0F - age / (heavy ? 6.0F : 4.0F));
        if (flash > 0.0F) {
            VertexConsumer vc = Fx.buf(buf, Fx.FLARE);
            float size = (heavy ? 5.2F : 2.2F) * (0.55F + 0.45F * easeOut(age / 3.0F));
            Fx.billboard(vc, pose, cam, 0.0, 0.05, 0.0, size, e.clashTime * 37.0F + age * 5.0F, Fx.c(1.0F, 0.96F, 0.86F, flash));
            Fx.billboard(vc, pose, cam, 0.0, 0.05, 0.0, size * 0.55F, e.clashTime * 61.0F, Fx.c(1.0F, 1.0F, 1.0F, flash));
        }

        VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
        float r = 0.3F + (heavy ? 5.2F : 1.9F) * g;
        float w = (heavy ? 1.1F : 0.5F) * (0.4F + 0.6F * g);
        Fx.ring(vc, m, -0.26F, r - w, r, 48, NONE, Fx.c(1.0F, 0.95F, 0.85F, (heavy ? 1.1F : 0.7F) * f), 6.0F, 0.0F);
        if (heavy) {
            float r2 = 0.3F + 3.4F * easeOut(x * 0.8F);
            Fx.ring(vc, m, -0.22F, r2 - 0.7F, r2, 48, NONE, Fx.c((ca[0] + cb[0]) * 0.5F, (ca[1] + cb[1]) * 0.5F, (ca[2] + cb[2]) * 0.5F, f), 4.0F, 0.4F);
            // each bey's colour is blown back over its own side
            for (int s = -1; s <= 1; s += 2) {
                float[] c = s < 0 ? ca : cb;
                Vec3 at = n.scale(s * (0.15 + 1.1 * g));
                Fx.ringAround(vc, m, at, n, 0.15F + 1.1F * g, 0.5F + 1.75F * g, 32, Fx.c(c[0], c[1], c[2], 1.1F * f * f), 0.0F);
            }
        }

        vc = Fx.buf(buf, Fx.SOFT);
        int streaks = heavy ? 6 : 3;
        float reach = (heavy ? 4.6F : 2.2F) * g + 0.4F;
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < streaks; k++) {
                float spread = (k - (streaks - 1) * 0.5F) / streaks;
                Vec3 prev = side.scale(s * 0.25);
                for (int i = 1; i <= 8; i++) {
                    float u = i / 8.0F;
                    Vec3 p = side.scale(s * (0.25 + u * reach))
                        .add(n.scale(spread * u * reach * 0.9 + Math.sin(u * 3.0F + k) * 0.25 * u))
                        .add(0.0, 0.05 + u * u * (heavy ? 0.9 : 0.4) * (0.3 + 0.7 * (k * 7 % 5) / 4.0), 0.0);
                    float[] base = k % 2 == 0 ? new float[]{0.92F, 0.96F, 1.0F} : s < 0 ? ca : cb;
                    float[] c = Fx.c(base[0], base[1], base[2], f * (1.0F - u * 0.8F) * 0.7F);
                    Fx.beam(vc, m, prev, p, (heavy ? 0.13F : 0.08F) * (1.0F - u * 0.7F), c, c, 1.0F, rig.t * 0.2F);
                    prev = p;
                }
            }
        }
        pose.popPose();
    }

    private static float easeOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }
}
