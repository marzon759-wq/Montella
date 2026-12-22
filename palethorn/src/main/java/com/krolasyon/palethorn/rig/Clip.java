package com.krolasyon.palethorn.rig;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A keyframed performance. It moves the body bones (rotations in degrees, x = lean forward, y = turn to its left,
 * z = roll its left side up), the root (blocks) and the tips of the blades: a tip key gives the place of the tip and the
 * way the blade lies (from tip to wrist) in the space of the animal, and a weight, 0 = standing on the ground.
 */
public final class Clip {
    /** how a key is approached: smooth, accelerating, slowing, linear */
    public enum Ease { SMOOTH, IN, OUT, LINEAR }

    /** t, then the values */
    private record Key(float t, Ease e, float[] v) {}

    public final float length;
    public final boolean hold;
    private final Map<String, List<Key>> bones = new HashMap<>();
    @SuppressWarnings("unchecked") private final List<Key>[] tips = new List[4];
    private final List<Key> root = new ArrayList<>(), jaw = new ArrayList<>(), shake = new ArrayList<>();

    public Clip(float length, boolean hold) {
        this.length = length;
        this.hold = hold;
    }

    public Clip bone(String b, float t, float x, float y, float z, Ease e) {
        bones.computeIfAbsent(b, k -> new ArrayList<>()).add(new Key(t, e, new float[]{x, y, z}));
        return this;
    }

    public Clip bone(String b, float t, float x, float y, float z) { return bone(b, t, x, y, z, Ease.SMOOTH); }

    public Clip root(float t, float x, float y, float z, Ease e) { root.add(new Key(t, e, new float[]{x, y, z})); return this; }

    public Clip root(float t, float x, float y, float z) { return root(t, x, y, z, Ease.SMOOTH); }

    /** how far the mouth is open, degrees */
    public Clip jaw(float t, float deg) { jaw.add(new Key(t, Ease.SMOOTH, new float[]{deg})); return this; }

    /** how hard the whole body trembles */
    public Clip shake(float t, float a) { shake.add(new Key(t, Ease.SMOOTH, new float[]{a})); return this; }

    /** limb 0 = front left, 1 = front right, 2 = hind left, 3 = hind right; aim: how much the tip goes for the victim instead */
    public Clip tip(int limb, float t, float w, float x, float y, float z, float dx, float dy, float dz, float aim, Ease e) {
        if (tips[limb] == null) tips[limb] = new ArrayList<>();
        tips[limb].add(new Key(t, e, new float[]{x, y, z, dx, dy, dz, w, aim}));
        return this;
    }

    public Clip tip(int limb, float t, float w, float x, float y, float z, float dx, float dy, float dz) {
        return tip(limb, t, w, x, y, z, dx, dy, dz, 0, Ease.SMOOTH);
    }

    private static boolean sample(List<Key> k, float t, float[] out) {
        if (k == null || k.isEmpty()) return false;
        Key a = k.get(0);
        if (t <= a.t) { System.arraycopy(a.v, 0, out, 0, a.v.length); return true; }
        for (int i = 1; i < k.size(); i++) {
            Key b = k.get(i);
            if (t <= b.t) {
                float f = (t - a.t) / Math.max(1e-5f, b.t - a.t);
                f = switch (b.e) {
                    case SMOOTH -> f * f * (3 - 2 * f);
                    case IN -> f * f * f;
                    case OUT -> 1 - (1 - f) * (1 - f) * (1 - f);
                    case LINEAR -> f;
                };
                for (int j = 0; j < a.v.length; j++) out[j] = a.v[j] + (b.v[j] - a.v[j]) * f;
                return true;
            }
            a = b;
        }
        System.arraycopy(a.v, 0, out, 0, a.v.length);
        return true;
    }

    public boolean sampleBone(String b, float t, float[] out) { return sample(bones.get(b), t, out); }
    public boolean sampleRoot(float t, float[] out) { return sample(root, t, out); }
    public boolean sampleTip(int l, float t, float[] out) { return sample(tips[l], t, out); }
    public float sampleJaw(float t, float[] tmp) { return sample(jaw, t, tmp) ? tmp[0] : 0; }
    public float sampleShake(float t, float[] tmp) { return sample(shake, t, tmp) ? tmp[0] : 0; }

    /** the same with left and right swapped */
    public Clip mirrored() {
        Clip c = new Clip(length, hold);
        bones.forEach((n, ks) -> {
            String m = n.endsWith("_l") ? n.substring(0, n.length() - 1) + "r" : n.endsWith("_r") ? n.substring(0, n.length() - 1) + "l" : n;
            for (Key k : ks) c.bone(m, k.t, k.v[0], -k.v[1], -k.v[2], k.e);
        });
        for (Key k : root) c.root(k.t, -k.v[0], k.v[1], k.v[2], k.e);
        c.jaw.addAll(jaw);
        c.shake.addAll(shake);
        for (int i = 0; i < 4; i++)
            if (tips[i] != null) for (Key k : tips[i])
                c.tip(i ^ 1, k.t, k.v[6], -k.v[0], k.v[1], k.v[2], -k.v[3], k.v[4], k.v[5], k.v[7], k.e);
        return c;
    }

    /** the same backwards */
    public Clip reversed(boolean hold) {
        Clip c = new Clip(length, hold);
        bones.forEach((n, ks) -> c.bones.put(n, rev(ks)));
        c.root.addAll(rev(root));
        c.jaw.addAll(rev(jaw));
        c.shake.addAll(rev(shake));
        for (int i = 0; i < 4; i++) if (tips[i] != null) c.tips[i] = rev(tips[i]);
        return c;
    }

    private List<Key> rev(List<Key> ks) {
        List<Key> o = new ArrayList<>();
        for (int i = ks.size() - 1; i >= 0; i--) {
            Ease e = i + 1 < ks.size() ? ks.get(i + 1).e : Ease.SMOOTH;
            o.add(new Key(length - ks.get(i).t, e == Ease.IN ? Ease.OUT : e == Ease.OUT ? Ease.IN : e, ks.get(i).v));
        }
        return o;
    }

    static Vector3f vec(float[] v, int o) { return new Vector3f(v[o], v[o + 1], v[o + 2]); }
}
