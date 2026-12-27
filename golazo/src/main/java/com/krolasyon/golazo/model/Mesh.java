package com.krolasyon.golazo.model;

import org.joml.Matrix4f;

import java.util.Arrays;

import static com.krolasyon.golazo.model.Rig.*;

/** The footballer's skin: smooth tubes round the bones, each corner tied to one or two of them. Built once in code. */
public final class Mesh {
    /** parts are drawn with their own texture */
    public static final int KIT = 0, SKIN = 1, HAIR = 2, BOOT = 3, ARM = 4, HAND = 5, NUMBER = 6, HAIR2 = 7, PARTS = 8;

    public float[] pos = new float[0], nor, uv = new float[0], wt = new float[0];
    public int[] ba = new int[0], bb = new int[0];
    public final int[][] quads = new int[PARTS][0];
    private final int[] nq = new int[PARTS];
    public int n;

    public static final Mesh HIGH = new Mesh(18, 1), LOW = new Mesh(8, 2);

    private final int step;

    private Mesh(int seg, int step) {
        this.step = step;
        body(seg);
        pos = Arrays.copyOf(pos, n * 3); uv = Arrays.copyOf(uv, n * 2); wt = Arrays.copyOf(wt, n); ba = Arrays.copyOf(ba, n); bb = Arrays.copyOf(bb, n);
        for (int i = 0; i < PARTS; i++) quads[i] = Arrays.copyOf(quads[i], nq[i]);
        normals();
    }

    // ---- building

    private int vert(double x, double y, double z, double u, double v, int a, int b, double w) {
        if (n * 3 + 3 > pos.length) { int c = Math.max(256, n * 2); pos = Arrays.copyOf(pos, c * 3); uv = Arrays.copyOf(uv, c * 2); wt = Arrays.copyOf(wt, c); ba = Arrays.copyOf(ba, c); bb = Arrays.copyOf(bb, c); }
        pos[n * 3] = (float) x; pos[n * 3 + 1] = (float) y; pos[n * 3 + 2] = (float) z; uv[n * 2] = (float) u; uv[n * 2 + 1] = (float) v; ba[n] = a; bb[n] = b; wt[n] = (float) w;
        return n++;
    }

    private void quad(int part, int a, int b, int c, int d) {
        if (nq[part] + 4 > quads[part].length) quads[part] = Arrays.copyOf(quads[part], Math.max(64, quads[part].length * 2));
        int[] q = quads[part]; int k = nq[part];
        q[k] = a; q[k + 1] = b; q[k + 2] = c; q[k + 3] = d; nq[part] = k + 4;
    }

    /** cross-section across the y axis: centre, half depth in front and behind, half width; squareness; texture v; bones and the share of the second */
    private record Ring(double x, double y, double z, double front, double back, double wide, double sq, double v, int a, int b, double w) {}
    private static Ring R(double x, double y, double z, double f, double k, double w, double sq, double v, int a, int b, double s) { return new Ring(x, y, z, f, k, w, sq, v, a, b, s); }

    private void tube(int part, int seg, double u0, double u1, Ring... rs) {
        if (step > 1 && rs.length > 5) { // fewer rings for the distant body
            Ring[] t = new Ring[(rs.length + 2) / 2]; int k = 0;
            for (int i = 0; i < rs.length - 1; i += 2) t[k++] = rs[i];
            t[k++] = rs[rs.length - 1]; rs = Arrays.copyOf(t, k);
        }
        int[] prev = null;
        boolean downwards = rs[0].y > rs[rs.length - 1].y;
        for (Ring r : rs) {
            int[] cur = new int[seg + 1];
            for (int i = 0; i <= seg; i++) {
                // starts at the back, goes round by the right, front, left
                double a = Math.PI + i * 2 * Math.PI / seg, c = Math.cos(a), s = Math.sin(a) * -1;
                double e = 2 / r.sq, cx = Math.signum(c) * Math.pow(Math.abs(c), e), sz = Math.signum(s) * Math.pow(Math.abs(s), e);
                cur[i] = vert(r.x + cx * (c > 0 ? r.front : r.back), r.y, r.z + sz * r.wide, u0 + (u1 - u0) * i / seg, r.v, r.a, r.b, r.w);
            }
            if (prev != null) for (int i = 0; i < seg; i++) { if (downwards) quad(part, prev[i], cur[i], cur[i + 1], prev[i + 1]); else quad(part, prev[i], prev[i + 1], cur[i + 1], cur[i]); }
            prev = cur;
        }
    }

    private void body(int seg) {
        // shirt: from the hem up to the collar. v 0 at the collar to .5 at the hem in the kit picture
        tube(KIT, seg, 0, 1,
                R(.008, .855, 0, .122, .135, .176, 2.3, .50, HIPS, HIPS, 0), R(.008, .90, 0, .121, .134, .173, 2.3, .465, HIPS, HIPS, 0), R(.008, .96, 0, .118, .128, .166, 2.3, .42, HIPS, SPINE, .25),
                R(.008, 1.03, 0, .115, .118, .158, 2.3, .37, HIPS, SPINE, .6), R(.006, 1.10, 0, .115, .113, .157, 2.3, .315, SPINE, CHEST, .15), R(.004, 1.18, 0, .122, .116, .166, 2.35, .255, SPINE, CHEST, .5),
                R(.0, 1.26, 0, .130, .122, .180, 2.4, .195, SPINE, CHEST, .85), R(-.004, 1.33, 0, .130, .124, .191, 2.45, .14, CHEST, CHEST, 0), R(-.008, 1.39, 0, .118, .120, .190, 2.4, .095, CHEST, CHEST, 0),
                R(-.010, 1.435, 0, .100, .108, .172, 2.2, .06, CHEST, CHEST, 0), R(-.011, 1.468, 0, .083, .090, .138, 2.1, .035, CHEST, CHEST, 0), R(-.012, 1.492, 0, .070, .074, .096, 2, .015, CHEST, NECK, .15),
                R(-.012, 1.508, 0, .060, .062, .066, 2, .004, CHEST, NECK, .4), R(-.012, 1.500, 0, .050, .052, .054, 2, 0, CHEST, NECK, .4));
        // shorts: seat, then a leg each. v .69 to .87
        tube(KIT, seg, 0, 1, R(.004, .99, 0, .105, .118, .152, 2.3, .70, HIPS, SPINE, .3), R(.004, .93, 0, .113, .130, .164, 2.3, .72, HIPS, HIPS, 0), R(.002, .87, 0, .112, .132, .170, 2.3, .745, HIPS, HIPS, 0), R(0, .80, 0, .098, .118, .160, 2.4, .765, HIPS, HIPS, 0), R(0, .775, 0, .05, .06, .09, 2, .77, HIPS, HIPS, 0));
        for (int s = 1; s >= -1; s -= 2) {
            boolean r = s > 0;
            int th = r ? THIGH_R : THIGH_L, sh = r ? SHIN_R : SHIN_L, ft = r ? FOOT_R : FOOT_L, ua = r ? UARM_R : UARM_L, fa = r ? FARM_R : FARM_L, ha = r ? HAND_R : HAND_L;
            double z = .092 * s;
            int ls = Math.max(6, seg * 2 / 3);
            tube(KIT, ls + 2, 0, 1, R(0, .93, z * .9, .100, .116, .078, 2.2, .73, HIPS, th, .35), R(.0, .86, z * .98, .108, .122, .090, 2.2, .76, HIPS, th, .75), R(.002, .78, z * 1.05, .110, .114, .095, 2.2, .795, th, th, 0),
                    R(.004, .69, z * 1.08, .110, .108, .096, 2.2, .83, th, th, 0), R(.006, .60, z * 1.10, .110, .106, .096, 2.2, .865, th, th, 0), R(.006, .585, z * 1.10, .104, .10, .090, 2.2, .872, th, th, 0), R(.006, .62, z * 1.08, .085, .085, .075, 2.1, .872, th, th, 0));
            // thigh and knee, bare
            tube(SKIN, ls, 0, 1, R(.004, .70, z * 1.04, .084, .082, .076, 2.1, .52, th, th, 0), R(.006, .62, z * 1.04, .076, .074, .069, 2.1, .58, th, th, 0), R(.008, .565, z * 1.05, .066, .064, .061, 2.1, .62, th, sh, .12), R(.012, .525, z * 1.06, .062, .056, .057, 2.2, .66, th, sh, .35),
                    R(.014, .495, z * 1.07, .058, .053, .055, 2.2, .69, th, sh, .65), R(.010, .46, z * 1.07, .052, .056, .053, 2.1, .73, sh, sh, 0), R(.004, .40, z * 1.07, .048, .062, .053, 2, .78, sh, sh, 0));
            // sock: v .88 to 1
            tube(KIT, ls, 0, 1, R(.006, .455, z * 1.07, .050, .054, .052, 2.1, .885, sh, sh, 0), R(.005, .452, z * 1.07, .058, .061, .059, 2.1, .888, sh, sh, 0), R(.002, .41, z * 1.07, .056, .068, .060, 2.1, .905, sh, sh, 0), R(-.002, .35, z * 1.07, .053, .074, .061, 2.05, .925, sh, sh, 0), R(-.006, .28, z * 1.07, .049, .066, .055, 2, .945, sh, sh, 0),
                    R(-.010, .20, z * 1.075, .043, .049, .044, 2, .965, sh, sh, 0), R(-.012, .14, z * 1.08, .040, .043, .039, 2, .98, sh, ft, .15), R(-.012, .10, z * 1.085, .042, .045, .040, 2, .99, sh, ft, .6), R(-.008, .06, z * 1.085, .044, .046, .040, 2, 1, ft, ft, 0));
            boot(seg, z * 1.09, ft, s);
            // sleeve and arm. The arm starts inside the shoulder
            double az = .178 * s, bz = .206 * s;
            tube(KIT, ls + 1, 0, 1, R(-.010, 1.478, az * .72, .055, .06, .030, 2, .52, CHEST, ua, .2), R(-.010, 1.472, az * .94, .075, .078, .046, 2, .535, CHEST, ua, .45), R(-.010, 1.435, az * 1.06, .078, .080, .060, 2, .56, CHEST, ua, .75), R(-.010, 1.375, az * 1.10, .074, .076, .063, 2, .595, ua, ua, 0),
                    R(-.010, 1.30, az * 1.13, .069, .072, .062, 2, .635, ua, ua, 0), R(-.010, 1.225, az * 1.15, .068, .070, .062, 2, .672, ua, ua, 0), R(-.010, 1.215, az * 1.15, .063, .065, .057, 2, .68, ua, ua, 0), R(-.010, 1.25, az * 1.14, .050, .050, .046, 2, .68, ua, ua, 0));
            tube(ARM, ls, 0, 1, R(-.010, 1.33, az * 1.12, .050, .052, .046, 2, .52, ua, ua, 0), R(-.010, 1.255, az * 1.14, .050, .050, .045, 2, .58, ua, ua, 0), R(-.011, 1.20, bz * .98, .044, .044, .041, 2, .63, ua, fa, .15), R(-.012, 1.155, bz, .039, .043, .040, 2, .67, ua, fa, .5), R(-.008, 1.115, bz * 1.01, .041, .040, .042, 2, .71, ua, fa, .88),
                    R(-.005, 1.06, bz * 1.02, .040, .037, .041, 2, .75, fa, fa, 0), R(-.003, .99, bz * 1.03, .033, .031, .033, 2, .80, fa, fa, 0), R(-.001, .93, bz * 1.035, .028, .027, .024, 2.1, .85, fa, ha, .15), R(0, .90, bz * 1.04, .028, .027, .021, 2.2, .88, fa, ha, .7));
            // palm, fingers curled a little, thumb
            tube(HAND, Math.max(6, ls - 2), 0, 1, R(0, .915, bz * 1.04, .027, .026, .021, 2.2, .86, fa, ha, .5), R(.002, .885, bz * 1.04, .036, .033, .021, 2.4, .89, ha, ha, 0), R(.004, .845, bz * 1.035, .042, .038, .021, 2.6, .92, ha, ha, 0), R(.006, .805, bz * 1.01, .040, .036, .018, 2.6, .95, ha, ha, 0),
                    R(.008, .770, bz * .97, .034, .031, .015, 2.5, .98, ha, ha, 0), R(.009, .748, bz * .93, .020, .018, .010, 2.2, 1, ha, ha, 0), R(.009, .744, bz * .92, .001, .001, .001, 2, 1, ha, ha, 0));
            if (step == 1) tube(HAND, 6, 0, .5, R(.026, .885, bz * 1.02, .012, .012, .012, 2, .88, ha, ha, 0), R(.047, .855, bz * .985, .013, .012, .012, 2, .91, ha, ha, 0), R(.058, .825, bz * .955, .011, .011, .010, 2, .94, ha, ha, 0), R(.060, .805, bz * .94, .003, .003, .003, 2, .96, ha, ha, 0));
        }
        // neck
        tube(SKIN, Math.max(6, seg * 2 / 3), 0, 1, R(-.014, 1.46, 0, .066, .068, .075, 2, .50, CHEST, NECK, .3), R(-.012, 1.51, 0, .054, .060, .059, 2, .47, CHEST, NECK, .7), R(-.008, 1.55, 0, .053, .058, .056, 2, .45, NECK, HEAD, .15), R(-.004, 1.59, 0, .055, .060, .055, 2, .43, NECK, HEAD, .55), R(-.002, 1.63, 0, .055, .062, .052, 2, .42, HEAD, HEAD, 0));
        head(step == 1 ? 26 : 12, step == 1 ? 20 : 9, 0, SKIN, 0);
        head(step == 1 ? 20 : 10, step == 1 ? 12 : 6, 1, HAIR, .011);
        head(step == 1 ? 20 : 10, step == 1 ? 12 : 6, 2, HAIR2, .024);
        if (step == 1) for (int s = -1; s <= 1; s += 2)
            tube(SKIN, 7, .5, .52, R(-.006, 1.655, .073 * s, .006, .006, .004, 2, .27, HEAD, HEAD, 0), R(-.004, 1.665, .079 * s, .014, .012, .007, 2, .26, HEAD, HEAD, 0), R(-.008, 1.69, .082 * s, .017, .016, .007, 2, .25, HEAD, HEAD, 0), R(-.010, 1.707, .080 * s, .014, .015, .006, 2, .24, HEAD, HEAD, 0), R(-.010, 1.715, .076 * s, .003, .003, .003, 2, .23, HEAD, HEAD, 0));
        // the number on the back, a sheet lying just off the shirt
        int nx = step == 1 ? 6 : 3, ny = step == 1 ? 5 : 2;
        int[][] g = new int[ny + 1][nx + 1];
        for (int j = 0; j <= ny; j++) for (int i = 0; i <= nx; i++) {
            double zz = (i / (double) nx - .5) * .24, y = 1.375 - .25 * j / ny, wide = .183, q = 2.4;
            double bk = .122 * Math.pow(1 - Math.pow(Math.min(1, Math.abs(zz) / wide), q), 1 / q) + .006;
            g[j][i] = vert(-bk, y, zz, i / (double) nx, j / (double) ny, SPINE, CHEST, y > 1.3 ? 1 : y > 1.22 ? .85 : y > 1.16 ? .5 : .3);
        }
        for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) quad(NUMBER, g[j][i], g[j + 1][i], g[j + 1][i + 1], g[j][i + 1]);
    }

    private static double bump(double x, double c, double w) { double t = (x - c) / w; return Math.exp(-t * t); }

    /** kind 0 the head itself; 1 short hair, 2 fuller hair: the scalp again, standing off it */
    private void head(int seg, int rows, int kind, int part, double off) {
        double cy = 1.690;
        int[] prev = null;
        for (int j = 0; j <= rows; j++) {
            // from the crown down to the chin
            double t = (double) j / rows, lat = t * Math.PI, y0 = Math.cos(lat), rr = Math.sin(lat);
            int[] cur = new int[seg + 1];
            for (int i = 0; i <= seg; i++) {
                double a = Math.PI + i * 2 * Math.PI / seg, c = Math.cos(a), s = -Math.sin(a);
                double la = lat, yy = y0, r2 = rr;
                if (kind > 0) { // hair stops at the forehead, runs down behind the ears to the neck
                    double f = Math.max(0, c), side = Math.abs(s);
                    double end = 1.06 + (1 - Math.pow(f, .7)) * .62 + Math.max(0, -c) * .56 - .22 * bump(side, 1, .28) * (c > -.35 ? 1 : 0) + (kind == 2 ? .05 : 0);
                    la = t * end; yy = Math.cos(la); r2 = Math.sin(la);
                }
                double face = Math.max(0, c), down = Math.max(0, -yy);
                double depth = c > 0 ? .097 : .100, wide = .0755, high = yy > 0 ? .112 : .124;
                double x = c * r2 * depth, z = s * r2 * wide, y = yy * high;
                // jaw narrows, chin comes forward, back of the head sits high
                z *= 1 - .30 * down * down - .10 * Math.max(0, yy);
                if (c < 0) x *= 1 - .42 * down;
                x += face * face * down * .012;
                z *= 1 + .05 * bump(y, .02, .05);
                if (kind == 0) {
                    double az = Math.abs(z);
                    x += .021 * face * bump(y, -.026, .017) * bump(z, 0, .013) + .011 * face * bump(y, -.002, .022) * bump(z, 0, .011);  // nose
                    x += .006 * face * bump(y, .026, .012) * bump(az, .028, .024);                      // brow
                    x -= .009 * face * bump(y, .008, .013) * bump(az, .031, .015);                      // eyes
                    x += .006 * face * bump(y, -.062, .011) * bump(z, 0, .022);                         // lips
                    x += .008 * face * bump(y, -.108, .018) * bump(z, 0, .024);                         // chin
                    x += .004 * face * bump(y, -.022, .02) * bump(az, .042, .016);                      // cheekbones
                } else {
                    double edge = Math.min(1, (1 - t) * 5 + .15), k = off * edge * (kind == 2 ? 1 + .22 * Math.sin(i * 2.4) * Math.sin(j * 2.1) + .5 * Math.max(0, yy) : 1 + .35 * Math.max(0, yy) * face);
                    double l = Math.sqrt(x * x + y * y + z * z);
                    x += x / l * k; y += y / l * k; z += z / l * k;
                }
                cur[i] = vert(-.002 + x, cy + y, z, (double) i / seg, kind == 0 ? t * .5 : t, HEAD, HEAD, 0);
            }
            if (prev != null) for (int i = 0; i < seg; i++) quad(part, prev[i], cur[i], cur[i + 1], prev[i + 1]);
            prev = cur;
        }
    }

    private void boot(int seg, double z, int b, int s) {
        // slices from heel to toe: x, bottom, top, half width
        double[][] k = {{-.088, .024, .060, .006}, {-.084, .006, .095, .026}, {-.060, .001, .118, .037}, {-.025, .001, .122, .040}, {.020, .002, .100, .041}, {.065, .001, .080, .046}, {.110, .001, .064, .048}, {.150, .003, .052, .041}, {.176, .008, .040, .026}, {.187, .016, .028, .006}};
        int m = Math.max(6, seg * 2 / 3);
        int[] prev = null;
        for (int j = 0; j < k.length; j++) {
            if (step > 1 && j % 2 == 1 && j != k.length - 1) continue;
            double[] q = k[j];
            double cy = (q[1] + q[2]) / 2, hy = (q[2] - q[1]) / 2;
            int[] cur = new int[m + 1];
            for (int i = 0; i <= m; i++) {
                double a = i * 2 * Math.PI / m - Math.PI / 2, c = Math.cos(a), e = Math.sin(a);
                double yy = Math.signum(e) * Math.pow(Math.abs(e), e < 0 ? .55 : 1) * hy, w = q[3] * Math.signum(c) * Math.pow(Math.abs(c), .8) * (e > 0 ? 1 - .25 * e : 1);
                cur[i] = vert(q[0], cy + yy, z + w * 1 + (j > 6 ? -s * .006 : 0), (q[0] + .09) / .28, (double) i / m, b, b, 0);
            }
            if (prev != null) for (int i = 0; i < m; i++) quad(BOOT, prev[i], cur[i], cur[i + 1], prev[i + 1]);
            prev = cur;
        }
    }

    private void normals() {
        nor = new float[n * 3];
        for (int[] q : quads) for (int i = 0; i < q.length; i += 4) {
            int a = q[i] * 3, b = q[i + 1] * 3, c = q[i + 2] * 3, d = q[i + 3] * 3;
            float ux = pos[c] - pos[a], uy = pos[c + 1] - pos[a + 1], uz = pos[c + 2] - pos[a + 2], vx = pos[d] - pos[b], vy = pos[d + 1] - pos[b + 1], vz = pos[d + 2] - pos[b + 2];
            float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            for (int k = 0; k < 4; k++) { int v = q[i + k] * 3; nor[v] += nx; nor[v + 1] += ny; nor[v + 2] += nz; }
        }
        // corners that share a place (the seam, the poles) share a normal
        java.util.Map<Long, float[]> at = new java.util.HashMap<>();
        int[] part = new int[n];
        for (int p = 0; p < PARTS; p++) for (int v : quads[p]) part[v] = p;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < n; i++) {
            long key = (Math.round(pos[i * 3] * 5000) + 4000L) * 100000L * 100000L + (Math.round(pos[i * 3 + 1] * 5000) + 4000L) * 100000L + Math.round(pos[i * 3 + 2] * 5000) + 4000L;
            key = key * 8 + part[i];
            float[] s = at.computeIfAbsent(key, x -> new float[3]);
            if (pass == 0) { s[0] += nor[i * 3]; s[1] += nor[i * 3 + 1]; s[2] += nor[i * 3 + 2]; }
            else {
                float l = (float) Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]);
                if (l < 1e-12f) { nor[i * 3 + 1] = 1; continue; }
                nor[i * 3] = s[0] / l; nor[i * 3 + 1] = s[1] / l; nor[i * 3 + 2] = s[2] / l;
            }
        }
    }

    /** bend the skin to the skeleton; out gets x y z nx ny nz for every corner, turned by m */
    public void skin(Rig rig, Matrix4f m, float[] out, float[] tmp) {
        for (int b = 0; b < Rig.N; b++) {
            Matrix4f s = rig.skin[b];
            int o = b * 12;
            // m * s, rows
            for (int c = 0; c < 4; c++) {
                float x = c == 0 ? s.m00() : c == 1 ? s.m10() : c == 2 ? s.m20() : s.m30(), y = c == 0 ? s.m01() : c == 1 ? s.m11() : c == 2 ? s.m21() : s.m31(), z = c == 0 ? s.m02() : c == 1 ? s.m12() : c == 2 ? s.m22() : s.m32();
                float w = c == 3 ? 1 : 0;
                tmp[o + c] = m.m00() * x + m.m10() * y + m.m20() * z + m.m30() * w;
                tmp[o + 4 + c] = m.m01() * x + m.m11() * y + m.m21() * z + m.m31() * w;
                tmp[o + 8 + c] = m.m02() * x + m.m12() * y + m.m22() * z + m.m32() * w;
            }
        }
        for (int i = 0, k = 0; i < n; i++, k += 3) {
            float x = pos[k], y = pos[k + 1], z = pos[k + 2], a = nor[k], b = nor[k + 1], c = nor[k + 2], w = wt[i], q = 1 - w;
            int A = ba[i] * 12, B = bb[i] * 12, o = k * 2;
            for (int r = 0; r < 3; r++, A += 4, B += 4) {
                float m0 = tmp[A] * q + tmp[B] * w, m1 = tmp[A + 1] * q + tmp[B + 1] * w, m2 = tmp[A + 2] * q + tmp[B + 2] * w, m3 = tmp[A + 3] * q + tmp[B + 3] * w;
                out[o + r] = m0 * x + m1 * y + m2 * z + m3;
                out[o + 3 + r] = m0 * a + m1 * b + m2 * c;
            }
        }
    }
}
