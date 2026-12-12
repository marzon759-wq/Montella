package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.CreatureBase;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.function.Function;

/**
 * How a well-fed Wendigo fills out, on top of its animation: a heavier, wider body (the skull kept its own size on the
 * neck), thicker arms and haunches, the antlers spreading wider. The whole creature is scaled up by its renderer as well.
 */
public final class Bulk {
    private Bulk() {}

    public static void apply(CreatureBase e, Function<String, GeoBone> bone) {
        float g = e.getGrowth();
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
