package com.krolasyon.beyblade.client.fx;

import com.krolasyon.beyblade.client.BeyRig;
import com.krolasyon.beyblade.client.Fx;
import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The energy a spinning bey drags around itself. Every kind picks one element from {@link #of}; the element decides the
 * mix of flames, wind bands and arcs. It idles low, rises with speed, and flares up during a special move.
 */
public final class SpinAura {
    public static final ResourceLocation FLAME = V.rl("librabeyblade", "textures/fx/flame.png");
    private static final ResourceLocation FLAME_BODY = V.rl("librabeyblade", "textures/fx/flame_body.png");
    public static final ResourceLocation GALE = V.rl("librabeyblade", "textures/fx/gale.png");
    private static final float[] NONE = {0.0F, 0.0F, 0.0F};
    private static final float RIM = 0.5F;

    /** flames = tongues around the rim, wind = opacity of the wind bands, arcs = lightning arcs, embers = per tick chance. */
    private record Element(int flames, float height, float wind, int arcs, float embers, float[] body, float[] core) {
    }

    private static final Element FIRE = new Element(24, 1.25F, 0.0F, 0, 1.4F, new float[]{1.0F, 0.27F, 0.04F}, new float[]{1.0F, 0.72F, 0.28F});
    private static final Element WIND = new Element(0, 1.15F, 0.8F, 0, 0.0F, new float[]{0.72F, 1.0F, 0.80F}, new float[]{0.95F, 1.0F, 0.96F});
    private static final Element SKY = new Element(9, 0.75F, 0.5F, 0, 0.35F, new float[]{0.22F, 0.55F, 1.0F}, new float[]{0.75F, 0.92F, 1.0F});
    private static final Element STORM = new Element(14, 0.95F, 0.0F, 4, 0.5F, new float[]{0.46F, 0.12F, 1.0F}, new float[]{0.85F, 0.62F, 1.0F});
    private static final Element DUSK = new Element(8, 0.7F, 0.45F, 0, 0.35F, new float[]{0.55F, 0.28F, 1.0F}, new float[]{0.88F, 0.78F, 1.0F});
    private static final Element SOUND = new Element(8, 0.65F, 0.35F, 0, 0.3F, new float[]{0.35F, 0.95F, 0.35F}, new float[]{0.9F, 1.0F, 0.7F});
    private static final Element CHROME = new Element(0, 0.7F, 0.55F, 2, 0.15F, new float[]{0.55F, 0.72F, 1.0F}, new float[]{0.92F, 0.96F, 1.0F});
    private static final Element BLOOD = new Element(12, 0.8F, 0.0F, 2, 0.5F, new float[]{1.0F, 0.06F, 0.10F}, new float[]{1.0F, 0.5F, 0.4F});
    private static final Element BLOOM = new Element(9, 0.7F, 0.35F, 0, 0.4F, new float[]{1.0F, 0.25F, 0.66F}, new float[]{1.0F, 0.8F, 0.92F});

    private SpinAura() {
    }

    private static Element of(BeybladeEntity e) {
        return switch (e.kindId()) {
            case "ldrago" -> FIRE;
            case "leone" -> WIND;
            case "pegasus" -> SKY;
            case "lightning" -> STORM;
            case "eagle" -> DUSK;
            case "libra" -> SOUND;
            case "tempo" -> CHROME;
            case "variares" -> BLOOD;
            case "beffal" -> BLOOM;
            default -> null;
        };
    }

    /** 0 = nothing, about 0.45 = cruising, 1 and up = special move. */
    public static float power(BeybladeEntity e, float t) {
        if (e.getState() != 0) {
            return 0.0F;
        }
        float spin = Mth.clamp((e.spinRatio() - 0.12F) / 0.4F, 0.0F, 1.0F);
        double sp = Math.hypot(e.getX() - e.xo, e.getZ() - e.zo);
        float p = 0.36F + Math.min(0.3F, (float)sp * 0.7F);
        if (e.isShielded() || e.isSpiritActive()) {
            p += 0.35F;
        }
        if (e.clientAbility != 0) {
            p += 0.6F * Mth.clamp((t - e.clientAbilityStart) / 6.0F, 0.0F, 1.0F);
        }
        float hit = t - e.clashTime;
        if (hit >= 0.0F && hit < 12.0F) {
            p += 0.45F * (1.0F - hit / 12.0F);
        }
        return spin * Math.min(1.35F, p);
    }

    public static void tick(BeybladeEntity e) {
        Element el = of(e);
        float p = el == null ? 0.0F : power(e, e.tickCount);
        if (p <= 0.05F || !FxParticles.visible(e.position())) {
            return;
        }
        RandomSource r = e.level().random;
        StadiumEntity st = StadiumEntity.near(e);
        double a = r.nextDouble() * Math.PI * 2.0;
        Vec3 rim = new Vec3(Math.cos(a), 0.0, Math.sin(a));
        Vec3 along = new Vec3(-rim.z, 0.0, rim.x).scale(e.spinDir());
        if (r.nextFloat() < el.embers * p && FxParticles.count(1.0) > 0) {
            FxParticles.ember(
                st, e.getY(), e.position().add(rim.scale(RIM)).add(0.0, 0.15 + 0.4 * r.nextDouble(), 0.0),
                along.scale(0.07).add(rim.scale(0.02)).add(0.0, 0.03 + 0.05 * r.nextDouble() * p, 0.0), 0.10F + 0.08F * r.nextFloat(), 14 + r.nextInt(14), el.body
            );
        }
        if (el.wind > 0.6F && e.onGround() && r.nextFloat() < 0.45F * p) {
            FxParticles.dust(
                st, e.getY(), e.position().add(rim.scale(0.75)).add(0.0, 0.08, 0.0), along.scale(0.13).add(0.0, 0.02, 0.0), 0.2F, 0.6F, 16, 0.32F, new float[]{0.86F, 0.88F, 0.80F}
            );
        }
    }

    public static void render(BeyRig rig, PoseStack pose, MultiBufferSource buf, Quaternionf cam) {
        BeybladeEntity e = rig.e;
        Element el = of(e);
        float t = rig.t;
        float p = el == null ? 0.0F : power(e, t);
        if (p <= 0.02F) {
            return;
        }
        Matrix4f m = pose.last().pose();
        int dir = e.spinDir();
        Vec3 vel = new Vec3(e.getX() - e.xo, 0.0, e.getZ() - e.zo);
        VertexConsumer vc = Fx.buf(buf, Fx.SOFT);
        float glow = 0.5F * p * (0.9F + 0.1F * Mth.sin(t * 0.9F));
        Fx.ring(vc, m, 0.035F, 0.12F, 0.62F + 0.5F * p, 32, Fx.c(el.body[0], el.body[1], el.body[2], glow), NONE, 1.0F, 0.0F);
        if (el.flames > 0) {
            flames(buf, m, cam, el, p, t, dir, vel, e.getId());
        }
        if (el.wind > 0.0F) {
            wind(buf, m, el, p, t, dir);
        }
        if (el.arcs > 0) {
            arcs(buf, m, el, p, t, dir);
        }
    }

    /** Tongues of fire that start on the rim, lean back against the spin and stream away from the direction of travel. */
    private static void flames(MultiBufferSource buf, Matrix4f m, Quaternionf cam, Element el, float p, float t, int dir, Vec3 vel, int seed) {
        Vector3f look = new Vector3f(0.0F, 0.0F, 1.0F).rotate(cam);
        for (int pass = 0; pass < 2; pass++) {
            // the body covers what is behind it, the core only adds light
            VertexConsumer vc = pass == 0 ? Fx.bufT(buf, FLAME_BODY, Mth.clamp(0.4F + 0.55F * p, 0.0F, 0.92F)) : Fx.buf(buf, FLAME);
            float[] c = pass == 0 ? el.body : el.core;
            float bright = pass == 0 ? 1.0F : 0.75F * Mth.clamp(0.45F + 0.6F * p, 0.0F, 1.0F);
            float k = pass == 0 ? 1.0F : 0.6F;
            for (int i = 0; i < el.flames; i++) {
                float rnd = Mth.frac(Mth.sin(i * 12.9898F + seed) * 43758.547F);
                float a = (i + 0.5F * rnd) / el.flames * Mth.TWO_PI + dir * t * 0.21F;
                float breathe = 0.7F + 0.3F * Mth.sin(t * (0.5F + 0.3F * rnd) + i * 2.1F);
                float h = el.height * (0.45F + 0.75F * p) * (0.65F + 0.7F * rnd) * breathe * k;
                float w = (0.34F + 0.12F * rnd) * (0.8F + 0.4F * p) * k;
                float ca = Mth.cos(a);
                float sa = Mth.sin(a);
                // up, trailing the rim, and a little outwards
                Vector3f up = new Vector3f(
                    dir * sa * 0.75F + ca * 0.28F - (float)vel.x * 2.2F, 1.0F, -dir * ca * 0.75F + sa * 0.28F - (float)vel.z * 2.2F
                ).normalize(h);
                Vector3f side = new Vector3f(up).cross(look);
                if (side.lengthSquared() < 1.0E-5F) {
                    continue;
                }
                side.normalize(w * 0.5F);
                float bx = ca * RIM;
                float bz = sa * RIM;
                float by = 0.12F + 0.22F * rnd;
                int frame = Mth.positiveModulo((int)(t * 0.8F) + i * 3, 8);
                float u0 = frame / 8.0F;
                float u1 = u0 + 0.125F;
                float r = c[0] * bright;
                float g = c[1] * bright;
                float b = c[2] * bright;
                for (int s = -1; s <= 1; s += 2) {
                    Fx.v(vc, m, bx - side.x * s, by - side.y * s, bz - side.z * s, r, g, b, u0, 1.0F);
                    Fx.v(vc, m, bx + side.x * s, by + side.y * s, bz + side.z * s, r, g, b, u1, 1.0F);
                    Fx.v(vc, m, bx + side.x * s + up.x, by + side.y * s + up.y, bz + side.z * s + up.z, r, g, b, u1, 0.0F);
                    Fx.v(vc, m, bx - side.x * s + up.x, by - side.y * s + up.y, bz - side.z * s + up.z, r, g, b, u0, 0.0F);
                }
            }
        }
        Fx.alpha = 1.0F;
    }

    /** Torn bands of air circling the bey, opening upwards like the start of a whirlwind. */
    private static void wind(MultiBufferSource buf, Matrix4f m, Element el, float p, float t, int dir) {
        VertexConsumer vc = Fx.bufT(buf, GALE, el.wind * Mth.clamp(p, 0.0F, 1.0F) * 0.75F);
        float h = el.height * (0.45F + 0.75F * p);
        for (int i = 0; i < 3; i++) {
            float r0 = 0.56F + 0.13F * i;
            float spin = -dir * t * (0.075F - 0.014F * i) + i * 0.31F;
            float y = 0.05F + 0.09F * i;
            Fx.band(vc, m, r0, y, r0 + 0.24F + 0.2F * p, y + h * (1.0F - 0.2F * i), 28, i == 1 ? el.core : el.body, el.core, 1.0F, spin, 0.8F, i * 0.37F);
        }
        Fx.alpha = 1.0F;
    }

    private static void arcs(MultiBufferSource buf, Matrix4f m, Element el, float p, float t, int dir) {
        VertexConsumer vc = Fx.buf(buf, Fx.BOLT);
        for (int i = 0; i < el.arcs; i++) {
            float tick = Mth.floor(t * 0.5F + i * 0.37F);
            float rnd = Mth.frac(Mth.sin(tick * 7.13F + i * 31.7F) * 9631.17F);
            if (rnd < 0.35F) {
                continue;
            }
            float a = dir * t * 0.3F + i * Mth.TWO_PI / el.arcs + rnd * 2.0F;
            float len = 0.9F + rnd * 0.7F;
            Vec3 prev = null;
            for (int s = 0; s <= 4; s++) {
                float f = s / 4.0F;
                float b = a + f * len * dir;
                float rr = 0.52F + 0.35F * Mth.sin(f * Mth.PI) * (0.5F + p);
                Vec3 q = new Vec3(Math.cos(b) * rr, 0.25 + 0.5 * Math.sin(f * Math.PI) * rnd, Math.sin(b) * rr);
                if (prev != null) {
                    Fx.beamV(vc, m, prev, q, 0.24F, Fx.c(el.core[0], el.core[1], el.core[2], p), 1.1F, rnd + f);
                }
                prev = q;
            }
        }
    }
}
