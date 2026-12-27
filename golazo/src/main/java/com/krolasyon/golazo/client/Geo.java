package com.krolasyon.golazo.client;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.sim.Pitch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Shapes drawn straight into the world: ball, goals, nets, lines, shadows. */
final class Geo {
    static final ResourceLocation WHITE = tex("white"), BALL = tex("ball"), NET = tex("net"), SHADOW = tex("shadow"), LINE = tex("line");
    static final int FULL = 0xF000F0;

    private Geo() {}

    static ResourceLocation tex(String n) { return Golazo.id("textures/entity/" + n + ".png"); }

    static void v(VertexConsumer c, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float v, int rgba, int light, float nx, float ny, float nz) {
        c.vertex(m, x, y, z).color(rgba >> 16 & 255, rgba >> 8 & 255, rgba & 255, rgba >>> 24).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    private static final int SU = 24, SV = 14;
    static void ball(PoseStack ps, MultiBufferSource b, float r, Quaternionf rot, int light) {
        ps.pushPose(); ps.mulPose(rot);
        VertexConsumer c = b.getBuffer(RenderType.entitySolid(BALL));
        Matrix4f m = ps.last().pose(); Matrix3f n = ps.last().normal();
        for (int j = 0; j < SV; j++) for (int i = 0; i < SU; i++) for (int k = 0; k < 4; k++) {
            int ii = i + (k == 1 || k == 2 ? 1 : 0), jj = j + (k > 1 ? 1 : 0);
            double u = ii * Math.PI * 2 / SU, v = jj * Math.PI / SV;
            float x = (float) (Math.sin(v) * Math.cos(u)), y = (float) Math.cos(v), z = (float) (Math.sin(v) * Math.sin(u));
            v(c, m, n, x * r, y * r, z * r, ii / (float) SU, jj / (float) SV, -1, light, x, y, z);
        }
        ps.popPose();
    }

    static void shadow(PoseStack ps, MultiBufferSource b, float x, float y, float z, float w, float d, float turn, int alpha) {
        VertexConsumer c = b.getBuffer(RenderType.entityTranslucent(SHADOW));
        Matrix4f m = ps.last().pose(); Matrix3f n = ps.last().normal();
        float cs = (float) Math.cos(turn), sn = (float) Math.sin(turn);
        for (int k = 0; k < 4; k++) {
            float a = (k == 1 || k == 2 ? 1 : -1) * w, e = (k > 1 ? 1 : -1) * d;
            v(c, m, n, x + a * cs - e * sn, y, z + a * sn + e * cs, (k == 1 || k == 2 ? 1 : 0), k > 1 ? 1 : 0, alpha << 24, FULL, 0, 1, 0);
        }
    }

    /** a round bar from a to b */
    static void bar(VertexConsumer c, PoseStack ps, float ax, float ay, float az, float bx, float by, float bz, float r, int col, int light) {
        Matrix4f m = ps.last().pose(); Matrix3f n = ps.last().normal();
        org.joml.Vector3f d = new org.joml.Vector3f(bx - ax, by - ay, bz - az).normalize(), s = Math.abs(d.y) > .9f ? new org.joml.Vector3f(1, 0, 0) : new org.joml.Vector3f(0, 1, 0), t = new org.joml.Vector3f(d).cross(s).normalize();
        s = new org.joml.Vector3f(t).cross(d).normalize();
        int k = 10;
        for (int i = 0; i < k; i++) {
            double p = i * Math.PI * 2 / k, q = (i + 1) * Math.PI * 2 / k;
            float x0 = (float) (s.x * Math.cos(p) + t.x * Math.sin(p)), y0 = (float) (s.y * Math.cos(p) + t.y * Math.sin(p)), z0 = (float) (s.z * Math.cos(p) + t.z * Math.sin(p));
            float x1 = (float) (s.x * Math.cos(q) + t.x * Math.sin(q)), y1 = (float) (s.y * Math.cos(q) + t.y * Math.sin(q)), z1 = (float) (s.z * Math.cos(q) + t.z * Math.sin(q));
            v(c, m, n, ax + x0 * r, ay + y0 * r, az + z0 * r, 0, 0, col, light, x0, y0, z0); v(c, m, n, ax + x1 * r, ay + y1 * r, az + z1 * r, 1, 0, col, light, x1, y1, z1);
            v(c, m, n, bx + x1 * r, by + y1 * r, bz + z1 * r, 1, 1, col, light, x1, y1, z1); v(c, m, n, bx + x0 * r, by + y0 * r, bz + z0 * r, 0, 1, col, light, x0, y0, z0);
        }
    }

    /**
     * A goal with its line on x = 0 and the net behind, towards +x. The net hangs a little and, for a second after
     * a shot, waves out from where it was hit.
     */
    static void goal(PoseStack ps, MultiBufferSource b, int light, float hitY, float hitZ, float hit, float age, float time) {
        float H = (float) Pitch.BAR, W = (float) Pitch.POST, D = (float) Pitch.NET, r = (float) Pitch.POST_R;
        VertexConsumer c = b.getBuffer(RenderType.entitySolid(WHITE));
        int w = 0xFFF6F6F6, g = 0xFFB9BDC2;
        bar(c, ps, 0, 0, -W, 0, H + r * .5f, -W, r, w, light); bar(c, ps, 0, 0, W, 0, H + r * .5f, W, r, w, light); bar(c, ps, 0, H, -W - r, 0, H, W + r, r, w, light);
        for (int s = -1; s <= 1; s += 2) { bar(c, ps, 0, H, W * s, D * .55f, H - .05f, W * s, .025f, g, light); bar(c, ps, D * .55f, H - .05f, W * s, D, .03f, W * s, .025f, g, light); bar(c, ps, 0, .03f, W * s, D, .03f, W * s, .025f, g, light); }
        bar(c, ps, D, .03f, -W, D, .03f, W, .025f, g, light);
        c = b.getBuffer(RenderType.entityTranslucent(NET));
        float amp = hit * .75f * (float) Math.exp(-age * .09) ;
        // roof, back, then both sides, as sheets of a (across) by t (from the bar down)
        int na = 18, nt = 10;
        for (int j = 0; j < nt; j++) for (int i = 0; i < na; i++) for (int k = 0; k < 4; k++) {
            float a = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) na, t = (j + (k > 1 ? 1 : 0)) / (float) nt;
            float z = (a * 2 - 1) * W, x, y;
            if (t < .3f) { x = t / .3f * D * .55f; y = H - .05f * (t / .3f); } else { float q = (t - .3f) / .7f; x = D * .55f + q * D * .45f; y = (H - .05f) * (1 - q); }
            float loose = (float) (Math.sin(a * Math.PI) * Math.sin(t * Math.PI)), dy = y - hitY, dz = z - hitZ, dd = dy * dy + dz * dz;
            float push = loose * (.05f + .012f * (float) Math.sin(time * .07f + z * 1.7f)) + amp * loose * (float) (Math.exp(-dd * .55) * Math.cos(age * .55 - Math.sqrt(dd) * 1.3));
            x += push * (t < .3f ? .2f : 1); y += t < .3f ? -loose * .12f + push * .35f : 0;
            v(c, ps.last().pose(), ps.last().normal(), x, y, z, a * 15, t * 9, 0xD0FFFFFF, light, 0, 1, 0);
        }
        for (int s = -1; s <= 1; s += 2) for (int j = 0; j < 5; j++) for (int i = 0; i < 5; i++) for (int k = 0; k < 4; k++) {
            float t = (i + (k == 1 || k == 2 ? 1 : 0)) / 5f, q = (j + (k > 1 ? 1 : 0)) / 5f, y = H * (1 - q) * .985f, x = t * (D * .55f + q * D * .45f);
            float loose = (float) (Math.sin(t * Math.PI) * Math.sin(q * Math.PI)), dy = y - hitY, dz = W * s - hitZ;
            float push = loose * .05f + amp * loose * (float) (Math.exp(-(dy * dy + dz * dz) * .5) * Math.cos(age * .55));
            v(c, ps.last().pose(), ps.last().normal(), x, y, (W + push) * s, x * 2, (H - y) * 2, 0xD0FFFFFF, light, 0, 1, 0);
        }
    }

    // ------------------------------------------------------------------ the lines

    private static float[] lines;
    private static void line(java.util.List<float[]> l, double x0, double z0, double x1, double z1) {
        double dx = x1 - x0, dz = z1 - z0, d = Math.hypot(dx, dz), w = .11, ex = dx / d * .06, ez = dz / d * .06; dx = dx / d * w; dz = dz / d * w;
        l.add(new float[]{(float) (x0 - dz - ex), (float) (z0 + dx - ez), (float) (x1 - dz + ex), (float) (z1 + dx + ez), (float) (x1 + dz + ex), (float) (z1 - dx + ez), (float) (x0 + dz - ex), (float) (z0 - dx - ez)});
    }
    private static void arc(java.util.List<float[]> l, double cx, double cz, double r, double a0, double a1, int n) {
        for (int i = 0; i < n; i++) { double a = a0 + (a1 - a0) * i / n, b = a0 + (a1 - a0) * (i + 1) / n; line(l, cx + Math.cos(a) * r, cz + Math.sin(a) * r, cx + Math.cos(b) * r, cz + Math.sin(b) * r); }
    }

    static void lines(PoseStack ps, MultiBufferSource b, int light) {
        if (lines == null) {
            java.util.List<float[]> l = new java.util.ArrayList<>();
            double X = Pitch.HL, Z = Pitch.HW;
            for (int i = 0; i < 10; i++) for (int s = -1; s <= 1; s += 2) line(l, -X + i * X / 5, Z * s, -X + (i + 1) * X / 5, Z * s);
            for (int i = 0; i < 6; i++) for (int s = -1; s <= 1; s++) line(l, X * s, -Z + i * Z / 3, X * s, -Z + (i + 1) * Z / 3);
            arc(l, 0, 0, Pitch.CIRCLE, 0, Math.PI * 2, 56); arc(l, 0, 0, .1, 0, Math.PI * 2, 8);
            for (int s = -1; s <= 1; s += 2) {
                double g = X * s;
                for (double[] q : new double[][]{{Pitch.BOX_X, Pitch.BOX_Z}, {Pitch.SIX_X, Pitch.SIX_Z}}) { line(l, g, -q[1], g - s * q[0], -q[1]); line(l, g, q[1], g - s * q[0], q[1]); line(l, g - s * q[0], -q[1], g - s * q[0], q[1]); }
                arc(l, g - s * Pitch.SPOT, 0, .1, 0, Math.PI * 2, 8);
                double a = Math.acos((Pitch.BOX_X - Pitch.SPOT) / Pitch.CIRCLE), m = s > 0 ? Math.PI : 0;
                arc(l, g - s * Pitch.SPOT, 0, Pitch.CIRCLE, m - a, m + a, 16);
                for (int t = -1; t <= 1; t += 2) { double c = Math.atan2(-t, -s); arc(l, g, Z * t, 1, c - Math.PI / 4, c + Math.PI / 4, 8); }
            }
            lines = new float[l.size() * 8];
            for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, lines, i * 8, 8);
        }
        VertexConsumer c = b.getBuffer(RenderType.entityTranslucent(LINE));
        Matrix4f m = ps.last().pose(); Matrix3f n = ps.last().normal();
        for (int i = 0; i < lines.length; i += 8) for (int k = 0; k < 4; k++)
            v(c, m, n, lines[i + k * 2], .016f, lines[i + k * 2 + 1], k == 1 || k == 2 ? 1 : 0, k > 1 ? 1 : 0, 0xF2FFFFFF, light, 0, 1, 0);
    }
}
