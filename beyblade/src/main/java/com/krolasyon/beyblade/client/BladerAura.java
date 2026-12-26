package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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

public final class BladerAura {
    public static final int LENGTH = 80;

    private BladerAura() {
    }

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
        if (!(age < 0.0F) && !(age >= 80.0F)) {
            float in = Mth.clamp(age / 6.0F, 0.0F, 1.0F);
            float out = Mth.clamp((80.0F - age) / 22.0F, 0.0F, 1.0F);
            return in * out;
        } else {
            return 0.0F;
        }
    }

    private static boolean firstPerson(Player p) {
        Minecraft mc = Minecraft.getInstance();
        return mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson();
    }

    public static void tick(BeybladeEntity e, float[] col) {
        float age = (float)(e.tickCount - e.auraTime);
        float s = strength(age);
        if (!(s <= 0.0F)) {
            Player p = owner(e);
            if (p != null) {
                RandomSource r = e.level().getRandom();
                DustParticleOptions dust = new DustParticleOptions(new Vector3f(col[0], col[1], col[2]), 0.8F);
                DustParticleOptions white = new DustParticleOptions(
                    new Vector3f(Math.min(1.0F, col[0] + 0.5F), Math.min(1.0F, col[1] + 0.5F), Math.min(1.0F, col[2] + 0.5F)), 0.6F
                );
                boolean fp = firstPerson(p);
                int n = (int)((float)(fp ? 2 : 4) * s) + 1;

                for (int i = 0; i < n; i++) {
                    double a = r.nextDouble() * Math.PI * 2.0;
                    double rr = (fp ? 0.9 : 0.45) + r.nextDouble() * 0.6;
                    double y = r.nextDouble() * (fp ? 0.6 : 2.0);
                    e.level()
                        .addParticle(
                            i % 3 == 0 ? white : dust,
                            p.getX() + Math.cos(a) * rr,
                            p.getY() + y,
                            p.getZ() + Math.sin(a) * rr,
                            0.0,
                            0.08 + r.nextDouble() * 0.12,
                            0.0
                        );
                }

                if (r.nextFloat() < 0.25F * s) {
                    double a = r.nextDouble() * Math.PI * 2.0;
                    e.level()
                        .addParticle(
                            ParticleTypes.END_ROD,
                            p.getX() + Math.cos(a) * 0.8,
                            p.getY() + 0.1,
                            p.getZ() + Math.sin(a) * 0.8,
                            0.0,
                            0.12 + r.nextDouble() * 0.1,
                            0.0
                        );
                }

                if (age < 3.0F) {
                    for (int i = 0; i < 24; i++) {
                        double a = (double)i * Math.PI * 2.0 / 24.0;
                        e.level()
                            .addParticle(
                                dust, p.getX() + Math.cos(a) * 0.4, p.getY() + 0.2, p.getZ() + Math.sin(a) * 0.4, Math.cos(a) * 0.35, 0.05, Math.sin(a) * 0.35
                            );
                    }
                }
            }
        }
    }

    public static void render(
        BeybladeEntity e, float partial, float t, double ex, double ey, double ez, PoseStack pose, MultiBufferSource buf, Quaternionf cam, float[] col
    ) {
        float age = t - (float)e.auraTime;
        float s = strength(age);
        if (!(s <= 0.0F)) {
            Player p = owner(e);
            if (p != null) {
                double ox = Mth.lerp((double)partial, p.xo, p.getX()) - ex;
                double oy = Mth.lerp((double)partial, p.yo, p.getY()) - ey;
                double oz = Mth.lerp((double)partial, p.zo, p.getZ()) - ez;
                boolean fp = firstPerson(p);
                float burst = age < 10.0F ? 1.0F - age / 10.0F : 0.0F;
                float[] hot = new float[]{Math.min(1.0F, col[0] * 0.6F + 0.45F), Math.min(1.0F, col[1] * 0.6F + 0.45F), Math.min(1.0F, col[2] * 0.6F + 0.45F)};
                float[] none = new float[]{0.0F, 0.0F, 0.0F};
                pose.pushPose();
                pose.translate(ox, oy, oz);
                Matrix4f m = pose.last().pose();
                VertexConsumer vc = Fx.buf(buf, Fx.WAVE);
                if (burst > 0.0F) {
                    float rr = 0.8F + (1.0F - burst) * 5.0F;
                    Fx.ring(vc, m, 0.08F, rr - 0.9F, rr, 48, none, Fx.c(hot[0], hot[1], hot[2], 1.4F * burst), 6.0F, 0.0F);
                }

                if (!fp) {
                    vc = Fx.buf(buf, Fx.WISP);

                    for (int layer = 0; layer < 3; layer++) {
                        float r0 = 0.62F - (float)layer * 0.1F;
                        float h = (2.3F + (float)layer * 0.45F) * (0.85F + 0.15F * Mth.sin(t * 0.5F + (float)layer)) * (1.0F + burst * 0.5F);
                        float k = (layer == 0 ? 0.9F : 0.6F) * s;
                        Fx.band(
                            vc,
                            m,
                            r0,
                            0.0F,
                            r0 * 0.55F,
                            h,
                            18,
                            Fx.c(hot[0], hot[1], hot[2], k),
                            none,
                            3.0F + (float)layer,
                            t * 0.02F * (float)(layer % 2 == 0 ? 1 : -1),
                            1.0F,
                            -t * (0.07F + (float)layer * 0.02F)
                        );
                    }

                    for (int i = 0; i < 10; i++) {
                        float a = (float)i * (float) (Math.PI * 2) / 10.0F + t * 0.05F;
                        float flick = 0.5F + 0.5F * Mth.sin(t * 0.9F + (float)i * 2.3F);
                        float h = (1.2F + 1.5F * flick) * s;
                        float ca = Mth.cos(a);
                        float sa = Mth.sin(a);
                        float r0 = 0.55F;
                        float r1 = 0.3F;
                        float w = 0.22F;
                        float[] p0 = new float[]{ca * r0 - sa * w, 0.1F, sa * r0 + ca * w};
                        float[] p1 = new float[]{ca * r1 - sa * w * 0.3F, 0.1F + h, sa * r1 + ca * w * 0.3F};
                        float[] p2 = new float[]{ca * r1 + sa * w * 0.3F, 0.1F + h, sa * r1 - ca * w * 0.3F};
                        float[] p3 = new float[]{ca * r0 + sa * w, 0.1F, sa * r0 - ca * w};
                        Fx.quad(vc, m, p0, p1, p2, p3, 0.0F, -t * 0.1F, 1.0F, 1.0F - t * 0.1F, Fx.c(col[0], col[1], col[2], 1.2F * s), none);
                    }

                    vc = Fx.buf(buf, Fx.SOFT);

                    for (int i = 0; i < 3; i++) {
                        Fx.helix(
                            vc,
                            m,
                            0.0F,
                            3.0F,
                            0.95F,
                            0.35F,
                            t * 0.3F + (float)i * 2.094F,
                            1.6F,
                            0.12F,
                            40,
                            Fx.c(hot[0], hot[1], hot[2], 1.0F * s),
                            none,
                            t * 0.1F
                        );
                    }

                    vc = Fx.bufT(buf, Fx.WISP, 0.32F * s);
                    Fx.beam(
                        vc,
                        m,
                        new Vec3(0.0, 0.0, 0.0),
                        new Vec3(0.0, 9.0 + (double)burst * 4.0, 0.0),
                        1.3F + burst,
                        Fx.c(hot[0], hot[1], hot[2], 1.0F),
                        Fx.c(col[0], col[1], col[2], 0.0F),
                        0.25F,
                        -t * 0.3F
                    );
                    Fx.alpha = 1.0F;
                    vc = Fx.buf(buf, Fx.FLARE);
                    Fx.billboard(
                        vc,
                        pose,
                        cam,
                        0.0,
                        1.0,
                        0.0,
                        (2.6F + burst * 3.0F) * (0.9F + 0.1F * Mth.sin(t * 1.3F)),
                        t * 1.5F,
                        Fx.c(col[0], col[1], col[2], 0.55F * s)
                    );
                } else {
                    vc = Fx.buf(buf, Fx.SOFT);

                    for (int i = 0; i < 2; i++) {
                        Fx.helix(
                            vc, m, 0.0F, 0.5F, 1.3F, 1.1F, t * 0.3F + (float)i * 3.14F, 1.0F, 0.1F, 32, Fx.c(hot[0], hot[1], hot[2], 0.9F * s), none, t * 0.1F
                        );
                    }
                }

                pose.popPose();
            }
        }
    }
}
