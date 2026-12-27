import com.krolasyon.golazo.model.*; import com.krolasyon.golazo.sim.*;
import org.joml.*; import java.awt.image.*; import java.awt.*; import java.io.*; import javax.imageio.*; import java.lang.Math;
/** A small software renderer to look at the footballer and the movements without starting the game. */
public class Shot {
    static double BX = Double.parseDouble(System.getProperty("bx", ".55")), bx; static int TT;
    static int W = 230, H = 300; static float[] zb; static BufferedImage im; static int ox, oy; static float S = 135, CY = 0, CX = 0;
    static BufferedImage[] tex = new BufferedImage[Mesh.PARTS];
    static final File T = new File("src/main/resources/assets/golazo/textures/entity");
    static BufferedImage load(String s) { try { return ImageIO.read(new File(T, s + ".png")); } catch (Exception e) { return null; } }
    static int[] tint = {0xffffff, 0xffffff, 0xf0f0f0, 0xffffff, 0xffffff, 0xffffff, 0x4a3524, 0x4a3524, 0x4a3524, 0x4a3524, 0x4a3524, 0x4a3524};
    static void tri(float[] o, Mesh m, int a, int b, int c, int part) {
        int[] v = {a, b, c}; float[] X = new float[3], Y = new float[3], Z = new float[3];
        for (int i = 0; i < 3; i++) { X[i] = W / 2f + (o[v[i] * 6] - CX) * S; Y[i] = H - 45 * S / 135 - (o[v[i] * 6 + 1] - CY) * S; Z[i] = o[v[i] * 6 + 2]; }
        float ar = (X[1] - X[0]) * (Y[2] - Y[0]) - (X[2] - X[0]) * (Y[1] - Y[0]); if (Math.abs(ar) < 1e-6) return;
        for (int y = (int) Math.max(0, Math.min(Y[0], Math.min(Y[1], Y[2]))); y <= Math.min(H - 1, Math.max(Y[0], Math.max(Y[1], Y[2]))); y++)
            for (int x = (int) Math.max(0, Math.min(X[0], Math.min(X[1], X[2]))); x <= Math.min(W - 1, Math.max(X[0], Math.max(X[1], X[2]))); x++) {
                float w1 = ((x - X[0]) * (Y[2] - Y[0]) - (X[2] - X[0]) * (y - Y[0])) / ar, w2 = ((X[1] - X[0]) * (y - Y[0]) - (x - X[0]) * (Y[1] - Y[0])) / ar, w0 = 1 - w1 - w2;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;
                float z = w0 * Z[0] + w1 * Z[1] + w2 * Z[2]; if (z < zb[y * W + x]) continue;
                float u = w0 * m.uv[a * 2] + w1 * m.uv[b * 2] + w2 * m.uv[c * 2], t = w0 * m.uv[a * 2 + 1] + w1 * m.uv[b * 2 + 1] + w2 * m.uv[c * 2 + 1];
                int col = 0xffc0a080; BufferedImage q = tex[part]; if (q != null) col = q.getRGB(Math.min(q.getWidth() - 1, (int) ((u - Math.floor(u)) * q.getWidth())), Math.min(q.getHeight() - 1, (int) (t * q.getHeight()))); else if (part == Mesh.NUMBER) continue;
                if ((col >>> 24) < 100) continue;
                float nx = w0 * o[a * 6 + 3] + w1 * o[b * 6 + 3] + w2 * o[c * 6 + 3], ny = w0 * o[a * 6 + 4] + w1 * o[b * 6 + 4] + w2 * o[c * 6 + 4], nz = w0 * o[a * 6 + 5] + w1 * o[b * 6 + 5] + w2 * o[c * 6 + 5];
                float ao = w0 * m.ao[a] + w1 * m.ao[b] + w2 * m.ao[c]; float l = ao * Math.min(1, .42f + .62f * Math.max(0, .3f * nx + .8f * ny + .5f * nz) + .3f * Math.max(0, -.5f * nx + .3f * ny + .6f * nz));
                int r = 0; for (int s = 16; s >= 0; s -= 8) r = r << 8 | (int) ((col >> s & 255) * (tint[part] >> s & 255) / 255 * l);
                zb[y * W + x] = z; im.setRGB(ox + x, oy + y, r);
            }
    }
    public static void main(String[] a) throws Exception {
        String z = System.getProperty("z"); if (z != null) { String[] k = z.split(","); S = Float.parseFloat(k[0]); W = Integer.parseInt(k[1]); H = Integer.parseInt(k[2]); CY = Float.parseFloat(k[3]); }
        String team = a.length > 3 ? a[3] : "turkiye_h"; tex[0] = load("kit_" + team); tex[1] = tex[3] = tex[4] = load("skin_" + System.getProperty("skin", "1_0")); for (int i = 6; i < 12; i++) tex[i] = load("hair"); tex[2] = load("boots");
        String[] want = a[0].split(","); int cols = Integer.parseInt(a[1]);
        int rows = (want.length * 1); im = new BufferedImage(W * cols, H * rows, 1);
        for (int r = 0; r < want.length; r++) {
            String[] q = want[r].split("@"); float yaw = q.length > 1 ? Float.parseFloat(q[1]) : 25; 
            for (int c = 0; c < cols; c++) {
                Body b = new Body(3); Pose p = new Pose(); Rig rig = new Rig(); double v = 0; Act act = Act.NONE; bx = 99; TT = 0; float t = 0; double ds = 0, dy = 0;
                try { v = Double.parseDouble(q[0]); } catch (Exception e) { act = Act.valueOf(q[0].split("/")[0]); if (q[0].contains("/")) dy = Double.parseDouble(q[0].split("/")[1]); ds = 1; }
                if (act == Act.NONE) { int n = 60; for (int i = 0; i < n; i++) b.tick(v, 0, 0, act, 3, 0, 0, 0, false, false, false, false); float cyc = 1.02f + .375f * (float) v; double per = v < .1 ? 20 : cyc / v * 20; double tt = c * per / cols; for (int i = 0; i < (int) tt; i++) b.tick(v, 0, 0, act, 3, 0, 0, 0, false, false, false, false); b.pose(p, (float) (tt - (int) tt), 0, 0, 0); }
                else { double sv = act.name().startsWith("JOY") || act == Act.DIVE || act == Act.THROW || act == Act.SAD || act == Act.BICYCLE || act == Act.DIVING || System.getProperty("still") != null ? 0 : 3; for (int i = 0; i < 40; i++) b.tick(sv, 0, 0, Act.NONE, BX, .13, .14, TT, false, false, false, false); b.pose(p, 1, 0, 0, 0); t = q.length > 2 ? c * Float.parseFloat(q[2]) : (c + .5f) * act.ticks / cols; for (int i = 0; i <= (int) t; i++) { b.tick(sv, 0, 0, act, BX + Math.max(0, i - act.hit) * (act.hit > 0 ? .8 : 0), .13, .14, i, false, false, false, false); b.pose(p, .99f, i, (float) ds, (float) dy); } b.pose(p, t - (int) t, t, (float) ds, (float) dy); bx = act.hit > 0 && t > act.hit ? 99 : BX; }
                rig.pose(p);
                Mesh m = Mesh.LOD[a.length > 4 ? Integer.parseInt(a[4]) : 0]; int hair = Integer.getInteger("hair", 0); rig.thick = Float.parseFloat(System.getProperty("thick", "1")); rig.pose(p); float[] o = new float[m.n * 6], tmp = new float[Rig.N * 12];
                Matrix4f mt = new Matrix4f().rotateX((float) Math.toRadians(12)).rotateY((float) Math.toRadians(yaw - 90 + 90));
                m.skin(rig, mt, o, tmp, hair, 0);
                ox = c * W; oy = r * H; zb = new float[W * H]; java.util.Arrays.fill(zb, -9); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) im.setRGB(ox + x, oy + y, y > H - 45 * S / 135 + CY * S ? 0x3d7a3a : 0x8fb0c8);
                for (int pt = 0; pt < Mesh.PARTS; pt++) { if (pt >= Mesh.HAIR && pt != Mesh.HAIR + hair) continue; int[] k = m.tris[pt]; for (int i = 0; i < k.length; i += 3) tri(o, m, k[i], k[i + 1], k[i + 2], pt); }
                if (bx < 9) { org.joml.Vector3f q3 = mt.transformPosition(new org.joml.Vector3f((float) bx, .13f, .14f)); int R = (int) (.13f * S), X0 = (int) (W / 2f + (q3.x - CX) * S), Y0 = (int) (H - 45 * S / 135 - (q3.y - CY) * S);
                    for (int y = -R; y <= R; y++) for (int x = -R; x <= R; x++) if (x * x + y * y <= R * R && X0 + x >= 0 && X0 + x < W && Y0 + y >= 0 && Y0 + y < H) { float dz = (float) Math.sqrt(R * R - x * x - y * y); if (q3.z + dz / S > zb[(Y0 + y) * W + X0 + x]) { int k = (int) (150 + 100 * (dz - y) / (1.42f * R)); im.setRGB(ox + X0 + x, oy + Y0 + y, k << 16 | k << 8 | k); } } }
                Graphics2D g = im.createGraphics(); g.setColor(Color.BLACK); g.drawString(q[0] + (act == Act.NONE ? "" : String.format(" %.1f", t)), ox + 5, oy + 14);
            }
        }
        ImageIO.write(im, "png", new File(a[2]));
    }
}
