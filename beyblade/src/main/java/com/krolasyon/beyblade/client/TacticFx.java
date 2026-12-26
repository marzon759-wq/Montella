package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.krolasyon.beyblade.entity.Tactics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class TacticFx {
    private TacticFx() {
    }

    public static void render(BeybladeEntity e, float t, double ex, double ey, double ez, PoseStack pose, MultiBufferSource buf, float[] col) {
        StadiumEntity st = e.tacticStadium;
        if (st != null) {
            Matrix4f m = pose.last().pose();
            float g = Tactics.circleGlow(e);
            if (g > 0.0F) {
                double cx = st.getX() - ex;
                double cz = st.getZ() - ez;
                double r = Math.sqrt(cx * cx + cz * cz);
                double a0 = Math.atan2(-cz, -cx);
                int dir = e.spinDir();
                double span = 2.2 * (double)g;
                int N = 18;
                VertexConsumer vc = Fx.buf(buf, Fx.SOFT);
                Vec3 prev = null;

                for (int i = 0; i <= N; i++) {
                    double a = a0 + (double)dir * span * (double)i / (double)N;
                    double x = cx + Math.cos(a) * r;
                    double z = cz + Math.sin(a) * r;
                    double y = StadiumEntity.surface(r) + st.getY() - ey + 0.2;
                    Vec3 p = new Vec3(x, y, z);
                    if (prev != null) {
                        float f0 = 1.0F - (float)(i - 1) / (float)N;
                        float f1 = 1.0F - (float)i / (float)N;
                        Fx.beam(vc, m, prev, p, 0.5F * g, Fx.c(col[0], col[1], col[2], g * f0), Fx.c(col[0], col[1], col[2], g * f1), 1.0F, -t * 0.2F);
                        Fx.beam(vc, m, prev, p, 0.18F * g, Fx.c(1.0F, 1.0F, 1.0F, g * f0), Fx.c(1.0F, 1.0F, 1.0F, g * f1), 1.0F, -t * 0.2F);
                    }

                    prev = p;
                }
            }

            float h = Tactics.centerGlow(e);
            if (h > 0.0F) {
                VertexConsumer vc = Fx.buf(buf, Fx.SOFT);
                float pulse = 0.75F + 0.25F * Mth.sin(t * 0.25F);
                Fx.ring(vc, m, 0.04F, 1.3F, 1.7F, 40, Fx.c(col[0], col[1], col[2], h * pulse), 1.0F, 0.0F);
                Fx.ring(vc, m, 0.03F, 3.7F, 4.0F, 56, Fx.c(col[0], col[1], col[2], h * 0.35F), 1.0F, 0.0F);
                vc = Fx.buf(buf, Fx.SIGIL);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation(t * 0.02F));
                Fx.groundQuad(vc, pose.last().pose(), 0.035F, 1.6F, Fx.c(col[0], col[1], col[2], 0.55F * h));
                pose.popPose();
            }
        }
    }
}
