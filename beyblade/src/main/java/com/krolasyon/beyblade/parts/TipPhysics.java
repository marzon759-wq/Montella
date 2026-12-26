package com.krolasyon.beyblade.parts;

public final class TipPhysics {
    private TipPhysics() {
    }

    public static double groundFriction(BeyPart.Tip t) {
        if (t.rubber()) {
            return t.sharp() ? 0.957 : 0.966;
        } else if (t.metal()) {
            return t.sharp() ? 0.944 : 0.969;
        } else if (t == BeyPart.Tip.QUAKE) {
            return 0.962;
        } else if (t.sharp()) {
            return t.freeSpin() ? 0.938 : 0.942;
        } else if (t.ball()) {
            return 0.952;
        } else if (t.defense()) {
            return 0.947;
        } else {
            return t.flat() ? 0.962 : 0.955;
        }
    }

    public static double drive(BeyPart.Tip t, float ratio, int spinDir) {
        double d;
        if (t.rubber()) {
            d = t.sharp() ? 0.0018 : (t.ball() ? 0.0024 : 0.0058);
            d *= 0.55 + 0.45 * (double)ratio;
            if (t == BeyPart.Tip.LEFT_RUBBER_FLAT && spinDir < 0) {
                d *= 1.3;
            }
        } else if (t == BeyPart.Tip.EXTREME_FLAT) {
            d = 0.0062;
        } else if (t.metal() && !t.sharp()) {
            d = t.ball() ? 0.0016 : 0.0048;
        } else if (t.flat()) {
            d = 0.0038;
        } else if (t == BeyPart.Tip.SEMI_FLAT || t == BeyPart.Tip.WIDE_SEMI_FLAT || t == BeyPart.Tip.RUBBER_SEMI_FLAT) {
            d = 0.0022;
        } else if (t.ball()) {
            d = 0.001;
        } else {
            d = 0.0;
        }

        return d * Math.max(0.2, (double)ratio);
    }

    public static float decay(BeyPart.Tip t) {
        if (t.freeSpin()) {
            return 0.86F;
        } else if (t.rubber()) {
            return t.sharp() ? 1.04F : 1.12F;
        } else if (t == BeyPart.Tip.QUAKE) {
            return 1.15F;
        } else if (t == BeyPart.Tip.EXTREME_FLAT) {
            return 1.08F;
        } else if (t.sharp()) {
            return t.metal() ? 0.88F : 0.92F;
        } else {
            return t.metal() ? 1.03F : 1.0F;
        }
    }

    public static double knock(BeyPart.Tip t) {
        if (t == BeyPart.Tip.RUBBER_DEFENSE_FLAT) {
            return 0.86;
        } else if (t.wide() || t.defense()) {
            return 0.9;
        } else if (t == BeyPart.Tip.GRAVITY_BALL || t == BeyPart.Tip.METAL_BALL) {
            return 0.92;
        } else if (t.ball()) {
            return 0.96;
        } else if (t.rubber()) {
            return 0.95;
        } else {
            return t.sharp() ? 1.05 : 1.0;
        }
    }

    public static boolean grippy(BeyPart.Tip t) {
        return t.rubber() || t.flat() || t == BeyPart.Tip.FINAL_DRIVE;
    }

    public static boolean point(BeyPart.Tip t) {
        return t.sharp() || t.ball();
    }
}
