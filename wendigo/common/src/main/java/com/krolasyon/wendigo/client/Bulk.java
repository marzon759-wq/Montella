package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.CreatureBase;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * How a well-fed Wendigo fills out, on top of its animation: a heavier, wider body (the skull kept its own size on the
 * neck), thicker arms and haunches, the antlers spreading wider. The whole creature is scaled up by its renderer as well.
 */
public final class Bulk {
    private Bulk() {}

    /** per creature: how far its back crown has grown out, chasing where its growth says it should be; and when */
    private static final Map<Integer, float[]> CROWN = new HashMap<>();
    public static final int SPINES = 7;

    public static void apply(CreatureBase e, Function<String, GeoBone> bone) {
        float g = e.getGrowth();
        crown(e, g, bone);
        if (g <= 0.001f) return;
        float body = 1 + 0.35f * g;
        xz(bone.apply("body"), body);
        xz(bone.apply("neck"), 1 / body);                  // the body's width stops at the throat: the skull stays a deer's
        xz(bone.apply("arm_l"), 1 + 0.18f * g);
        xz(bone.apply("arm_r"), 1 + 0.18f * g);
        xz(bone.apply("thigh_l"), 1 + 0.32f * g);
        xz(bone.apply("thigh_r"), 1 + 0.32f * g);
        xz(bone.apply("shin_l"), 1 / (1 + 0.32f * g) * (1 + 0.15f * g));
        xz(bone.apply("shin_r"), 1 / (1 + 0.32f * g) * (1 + 0.15f * g));
        all(bone.apply("antler_l"), 1 + 0.45f * g);
        all(bone.apply("antler_r"), 1 + 0.45f * g);
        all(bone.apply("jaw"), 1 + 0.12f * g);
    }

    /**
     * A giant's second crown: it breaks out of the spine over a couple of seconds once it has grown into one, from the
     * small of the back up to the shoulders, each spike a little after the one below; hidden entirely before that.
     */
    private static void crown(CreatureBase e, float g, Function<String, GeoBone> bone) {
        float want = com.krolasyon.wendigo.game.Stage.giant(g);
        float[] c = CROWN.get(e.getId());
        if (c == null) {
            if (CROWN.size() > 64) CROWN.clear();
            CROWN.put(e.getId(), c = new float[]{want, e.tickCount});
        } else if (e.tickCount != (int) c[1]) {
            int dt = Math.max(0, Math.min(20, e.tickCount - (int) c[1]));
            float step = 0.025f * (dt == 0 ? 1 : dt);
            c[0] += Math.max(-step, Math.min(step, want - c[0]));
            c[1] = e.tickCount;
        }
        for (int i = 0; i < SPINES; i++) {
            GeoBone b = bone.apply("spine" + i);
            if (b == null) continue;
            float k = (c[0] - i * 0.06f) / (1f - 0.06f * (SPINES - 1));
            k = Math.max(0f, Math.min(1f, k));
            k = k * k * (3 - 2 * k);
            b.setHidden(k < 0.02f);
            all(b, Math.max(k, 0.001f));
        }
    }

    private static void xz(GeoBone b, float k) {
        if (b == null) return;
        b.setScaleX(k);
        b.setScaleZ(k);
    }

    private static void all(GeoBone b, float k) {
        if (b == null) return;
        b.setScaleX(k);
        b.setScaleY(k);
        b.setScaleZ(k);
    }
}
