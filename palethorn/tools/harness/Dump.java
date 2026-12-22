import com.krolasyon.palethorn.rig.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;

/** Poses the animal without the game: java Dump mesh.gz out.bin case... ; a case is clip@time, walk:speed@time, crouch:speed@time, climb:speed@time, air@0, stairs@t, stand */
public class Dump {
    public static void main(String[] a) throws Exception {
        MeshData m = MeshData.read(Files.newInputStream(Path.of(a[0])));
        MeshData.Lod l = m.lods[0];
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(a[1])))) {
            o.writeInt(a.length - 2); o.writeInt(l.verts); o.writeInt(l.quads);
            for (float f : l.uv) o.writeFloat(f);
            for (float f : l.gloss) o.writeFloat(f);
            for (int q : l.quad) o.writeInt(q);
            for (int c = 2; c < a.length; c++) {
                String s = a[c].split("@")[0]; float t = a[c].contains("@") ? Float.parseFloat(a[c].split("@")[1]) : 1;
                String kind = s.split(":")[0]; float sp = s.contains(":") ? Float.parseFloat(s.split(":")[1]) : 0;
                boolean climb = kind.equals("climb"), stairs = kind.equals("stairs");
                Animator an = new Animator(m, (ax, ay, az, bx, by, bz, out) -> {
                    double dx = bx - ax, dy = by - ay, dz = bz - az;
                    if (climb) { if (az >= 0.5) { out[0]=ax;out[1]=ay;out[2]=az; return true; } if (bz < 0.5) return false; double k = (0.5 - az) / dz; out[0] = ax + dx * k; out[1] = ay + dy * k; out[2] = 0.5; return true; }
                    for (int i = 0; i <= 200; i++) { double k = i / 200.0, z = az + dz * k, y = ay + dy * k; double g = stairs ? Math.max(0, Math.floor(z * 1) * 0.5) : 0;
                        if (y <= g) { out[0] = ax + dx * k; out[1] = g; out[2] = z; return true; } }
                    return false; }, 7);
                int id = 0; for (int i = 0; i < Clips.NAMES.length; i++) if (Clips.NAMES[i].equals(kind)) id = i;
                an.hasAim = kind.startsWith("stab") || kind.equals("slam") || kind.equals("impale"); an.aimX = 0; an.aimY = 1.0; an.aimZ = 2.6;
                if (kind.equals("impale") && t > 0.7) { an.aimY = 3.0; an.aimZ = 2.0; }
                an.crouching = kind.equals("crouch"); an.climbing = climb; an.airborne = kind.equals("air");
                double T = 1.5 + t, dt = 1 / 60.0;
                for (double u = 0; u <= T; u += dt) {
                    if (climb) an.y = u * sp; else an.z = u * sp;
                    if (stairs) an.y = Math.max(0, Math.floor(an.z) * 0.5);
                    if (id > 0 && u >= 1.5) { an.action = id; an.actionTime = (float) (u - 1.5); }
                    an.update(u);
                }
                float[] p = new float[l.verts * 3], n = new float[l.verts * 3];
                Skinner.skin(l, an.skin, p, n);
                org.joml.Vector3f v = new org.joml.Vector3f();
                for (int i = 0; i < l.verts; i++) { an.frame.transform(v.set(p[i*3], p[i*3+1], p[i*3+2])); o.writeFloat((float)(v.x + an.ox - an.x)); o.writeFloat((float)(v.y + an.oy - an.y)); o.writeFloat((float)(v.z + an.oz - an.z)); }
                for (int i = 0; i < l.verts; i++) { an.frame.transform(v.set(n[i*3], n[i*3+1], n[i*3+2])); o.writeFloat(v.x); o.writeFloat(v.y); o.writeFloat(v.z); }
            }
        }
    }
}
