package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class ClashFx {
    private ClashFx() {
    }

    public static void render(BeyRig rig, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
        BeybladeEntity e = rig.e;
        if (e.getId() <= e.clashOther) {
            float age = rig.t - (float)e.clashTime;
            boolean heavy = e.clashHeavy;
            float life = heavy ? 18.0F : 11.0F;
            if (!(age < 0.0F) && !(age > life)) {
                float f = 1.0F - age / life;
                float g = easeOut(age / life);
                Vec3 c = new Vec3(e.clashX - rig.ex, e.clashY - rig.ey, e.clashZ - rig.ez);
                Vec3 axis = new Vec3(e.clashNX, 0.0, e.clashNZ);
                Vec3 perp = new Vec3(-axis.z, 0.0, axis.x);
                float[] ca = rig.glowCol;
                float[] cb = ca;
                if (e.level().getEntity(e.clashOther) instanceof BeybladeEntity ob) {
                    cb = BeyRig.of(ob, rig.partial).glowCol;
                    BeyRig.of(e, rig.partial);
                }

                Matrix4f m = pose.last().pose();
                VertexConsumer vc = Fx.buf(buf, Fx.SOFT);
                int streaks = heavy ? 7 : 4;
                float reach = (heavy ? 5.5F : 2.8F) * g + 0.4F;

                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < streaks; k++) {
                        float spread = ((float)k - (float)(streaks - 1) * 0.5F) / (float)streaks;
                        Vec3 prev = c.add(perp.scale((double)side * 0.25));

                        for (int i = 1; i <= 8; i++) {
                            float u = (float)i / 8.0F;
                            Vec3 p = c.add(perp.scale((double)side * (0.25 + (double)(u * reach))))
                                .add(axis.scale((double)(spread * u * reach) * 0.9 + Math.sin((double)(u * 3.0F + (float)k)) * 0.25 * (double)u))
                                .add(0.0, 0.05 + (double)(u * u) * (heavy ? 0.9 : 0.4) * (0.3 + 0.7 * (double)(k * 7 % 5) / 4.0), 0.0);
                            float al = f * (1.0F - u * 0.7F) * 0.9F;
                            float[] col = k % 2 == 0
                                ? Fx.c(0.92F, 0.96F, 1.0F, al)
                                : Fx.c((ca[0] + cb[0]) * 0.5F, (ca[1] + cb[1]) * 0.5F, (ca[2] + cb[2]) * 0.5F, al);
                            Fx.beam(vc, m, prev, p, (heavy ? 0.16F : 0.1F) * (1.0F - u * 0.6F), col, col, 1.0F, rig.t * 0.2F);
                            prev = p;
                        }
                    }
                }
            }
        }
    }

    private static float easeOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
    }
}
