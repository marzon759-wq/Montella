package com.krolasyon.palethorn.rig;

import com.krolasyon.palethorn.rig.Clip.Ease;

/** Everything the animal performs. Walking, running, climbing, crouching and standing still are not here: they are worked out live. */
public final class Clips {
    private Clips() {}

    public static final Clip STAB_R = stab(), STAB_L = STAB_R.mirrored(), SLAM = slam(), ROAR = roar(), IMPALE = impale(),
            LEAP = leap(), HURT = hurt(), DEATH = death(), EMERGE = emerge(), BURROW = EMERGE.reversed(true), LISTEN = listen();

    private static final Clip[] ALL = {null, STAB_R, STAB_L, SLAM, ROAR, IMPALE, LEAP, HURT, DEATH, EMERGE, BURROW, LISTEN};
    public static final String[] NAMES = {"none", "stab_r", "stab_l", "slam", "roar", "impale", "leap", "hurt", "death", "emerge", "burrow", "listen"};

    public static Clip byId(int id) { return id > 0 && id < ALL.length ? ALL[id] : null; }

    /** one blade cocks back like a mantis and shoots through; lands at 0.45 s */
    private static Clip stab() {
        return new Clip(1.05f, false)
                .tip(1, 0, 0, -0.84f, 0, 0.98f, 0.1f, 1.4f, -0.45f)
                .tip(1, 0.24f, 1, -0.85f, 3.35f, 1.15f, 0.05f, -0.65f, -1.2f, 0, Ease.OUT)
                .tip(1, 0.35f, 1, -0.90f, 3.55f, 0.95f, 0.05f, -0.60f, -1.2f)
                .tip(1, 0.45f, 1, -0.05f, 1.15f, 2.7f, -0.25f, 0.62f, -1.1f, 1, Ease.IN)
                .tip(1, 0.60f, 1, -0.02f, 1.05f, 2.75f, -0.25f, 0.62f, -1.1f, 1, Ease.OUT)
                .tip(1, 0.80f, 0.7f, -0.70f, 1.0f, 1.6f, -0.1f, 1.1f, -0.7f)
                .tip(1, 1.05f, 0, -0.84f, 0, 0.98f, 0.1f, 1.4f, -0.45f)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.33f, -10, -24, -8, Ease.OUT).bone("chest", 0.45f, 20, 26, 6, Ease.IN).bone("chest", 0.62f, 22, 28, 6).bone("chest", 1.05f, 0, 0, 0)
                .bone("spine2", 0, 0, 0, 0).bone("spine2", 0.33f, -8, -10, 0, Ease.OUT).bone("spine2", 0.45f, 12, 10, 0, Ease.IN).bone("spine2", 0.62f, 12, 10, 0).bone("spine2", 1.05f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.33f, -8, 14, 0).bone("neck1", 0.45f, -20, -16, 0, Ease.IN).bone("neck1", 0.62f, -20, -16, 0).bone("neck1", 1.05f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.33f, 0, 0.06f, -0.22f, Ease.OUT).root(0.45f, 0, -0.16f, 0.42f, Ease.IN).root(0.62f, 0, -0.18f, 0.45f).root(1.05f, 0, 0, 0)
                .jaw(0, 0).jaw(0.35f, 14).jaw(0.47f, 38).jaw(0.7f, 20).jaw(1.05f, 0);
    }

    /** rears up on its hind blades and drives both arms into the ground; lands at 0.70 s */
    private static Clip slam() {
        Clip c = new Clip(1.55f, false);
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? 1 : -1;
            c.tip(s, 0, 0, 0.84f * x, 0, 0.98f, -0.1f * x, 1.4f, -0.45f)
                    .tip(s, 0.36f, 1, 1.05f * x, 4.55f, 0.75f, -0.18f * x, -1.2f, -0.55f, 0, Ease.OUT)
                    .tip(s, 0.56f, 1, 1.00f * x, 4.85f, 0.25f, -0.15f * x, -1.2f, -0.35f)
                    .tip(s, 0.70f, 1, 0.34f * x, -0.12f, 2.55f, 0.22f * x, 1.1f, -0.95f, 0.45f, Ease.IN)
                    .tip(s, 1.02f, 1, 0.34f * x, -0.14f, 2.55f, 0.22f * x, 1.1f, -0.95f, 0.45f, Ease.SMOOTH)
                    .tip(s, 1.30f, 0.6f, 0.80f * x, 0.75f, 1.5f, 0, 1.2f, -0.6f)
                    .tip(s, 1.55f, 0, 0.84f * x, 0, 0.98f, -0.1f * x, 1.4f, -0.45f);
        }
        return c.bone("pelvis", 0, 0, 0, 0).bone("pelvis", 0.52f, -14, 0, 0, Ease.OUT).bone("pelvis", 0.70f, 20, 0, 0, Ease.IN).bone("pelvis", 1.05f, 20, 0, 0).bone("pelvis", 1.55f, 0, 0, 0)
                .bone("spine2", 0, 0, 0, 0).bone("spine2", 0.52f, -24, 0, 0, Ease.OUT).bone("spine2", 0.70f, 20, 0, 0, Ease.IN).bone("spine2", 1.05f, 18, 0, 0).bone("spine2", 1.55f, 0, 0, 0)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.52f, -22, 0, 0, Ease.OUT).bone("chest", 0.70f, 16, 0, 0, Ease.IN).bone("chest", 1.05f, 14, 0, 0).bone("chest", 1.55f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.52f, 24, 0, 0).bone("neck1", 0.74f, -34, 0, 0, Ease.IN).bone("neck1", 1.05f, -30, 0, 0).bone("neck1", 1.55f, 0, 0, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 0.52f, 10, 0, 0).bone("head", 0.74f, -16, 0, 0).bone("head", 1.05f, -14, 0, 0).bone("head", 1.55f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.52f, 0, 0.30f, -0.30f, Ease.OUT).root(0.70f, 0, -0.42f, 0.30f, Ease.IN).root(0.80f, 0, -0.34f, 0.30f).root(1.05f, 0, -0.36f, 0.30f).root(1.55f, 0, 0, 0)
                .jaw(0, 0).jaw(0.4f, 32).jaw(0.70f, 48).jaw(1.0f, 24).jaw(1.55f, 0)
                .shake(0.68f, 0).shake(0.72f, 0.9f).shake(1.0f, 0);
    }

    private static Clip roar() {
        Clip c = new Clip(2.7f, false);
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? 1 : -1;
            c.tip(s, 0, 0, 0.84f * x, 0, 0.98f, -0.1f * x, 1.4f, -0.45f)
                    .tip(s, 0.35f, 1, 0.95f * x, 0.9f, 1.25f, -0.1f * x, 1.3f, -0.6f)
                    .tip(s, 0.75f, 1, 1.95f * x, 3.15f, 1.0f, -0.95f * x, -0.55f, -0.95f, 0, Ease.OUT)
                    .tip(s, 1.95f, 1, 2.10f * x, 3.45f, 0.75f, -1.0f * x, -0.65f, -0.8f)
                    .tip(s, 2.40f, 0.7f, 1.10f * x, 0.8f, 1.2f, -0.1f * x, 1.3f, -0.6f)
                    .tip(s, 2.7f, 0, 0.84f * x, 0, 0.98f, -0.1f * x, 1.4f, -0.45f);
        }
        return c.bone("pelvis", 0, 0, 0, 0).bone("pelvis", 0.3f, 8, 0, 0).bone("pelvis", 0.75f, -10, 0, 0, Ease.OUT).bone("pelvis", 2.0f, -10, 0, 0).bone("pelvis", 2.7f, 0, 0, 0)
                .bone("spine2", 0, 0, 0, 0).bone("spine2", 0.3f, 14, 0, 0).bone("spine2", 0.75f, -18, 0, 0, Ease.OUT).bone("spine2", 2.0f, -14, 0, 0).bone("spine2", 2.7f, 0, 0, 0)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.3f, 12, 0, 0).bone("chest", 0.75f, -16, 0, 0, Ease.OUT).bone("chest", 2.0f, -12, 0, 0).bone("chest", 2.7f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.3f, 18, 0, 0).bone("neck1", 0.8f, 16, 0, 0).bone("neck1", 1.3f, 14, 14, 6).bone("neck1", 1.8f, 16, -14, -6).bone("neck1", 2.7f, 0, 0, 0)
                .bone("neck2", 0, 0, 0, 0).bone("neck2", 0.3f, 10, 0, 0).bone("neck2", 0.8f, 6, 0, 0).bone("neck2", 2.0f, 6, 0, 0).bone("neck2", 2.7f, 0, 0, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 0.3f, 16, 0, 0).bone("head", 0.8f, -14, 0, 0, Ease.OUT).bone("head", 2.0f, -12, 0, 0).bone("head", 2.7f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.3f, 0, -0.30f, -0.1f).root(0.75f, 0, 0.12f, 0.05f, Ease.OUT).root(2.0f, 0, 0.08f, 0.1f).root(2.7f, 0, 0, 0)
                .jaw(0, 0).jaw(0.4f, 5).jaw(0.75f, 58).jaw(1.9f, 62).jaw(2.4f, 8).jaw(2.7f, 0)
                .shake(0.6f, 0).shake(0.85f, 1).shake(1.8f, 1).shake(2.2f, 0);
    }

    /** runs the right blade through its prey (0.45 s), lifts it to its face, holds it there (to 2.6 s) and throws it off (2.75 s) */
    private static Clip impale() {
        return new Clip(3.3f, false)
                .tip(1, 0, 0, -0.84f, 0, 0.98f, 0.1f, 1.4f, -0.45f)
                .tip(1, 0.30f, 1, -0.80f, 0.75f, -0.15f, -0.05f, 1.1f, -0.7f, 0, Ease.OUT)
                .tip(1, 0.45f, 1, -0.05f, 1.35f, 2.75f, -0.30f, 0.20f, -1.3f, 1, Ease.IN)
                .tip(1, 0.65f, 1, -0.05f, 1.45f, 2.75f, -0.30f, 0.10f, -1.3f, 1, Ease.OUT)
                .tip(1, 1.05f, 1, -0.05f, 3.05f, 2.15f, -0.35f, -0.42f, -1.2f, 1, Ease.SMOOTH)
                .tip(1, 2.55f, 1, -0.05f, 3.10f, 2.10f, -0.35f, -0.42f, -1.2f, 1, Ease.SMOOTH)
                .tip(1, 2.78f, 1, 1.10f, 2.00f, 2.40f, -0.90f, 0.05f, -1.0f, 0, Ease.IN)
                .tip(1, 3.00f, 0.7f, 0.60f, 0.8f, 1.6f, -0.5f, 1.0f, -0.7f)
                .tip(1, 3.3f, 0, -0.84f, 0, 0.98f, 0.1f, 1.4f, -0.45f)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.3f, 6, -26, 0, Ease.OUT).bone("chest", 0.45f, 14, 24, 0, Ease.IN).bone("chest", 1.05f, -8, 10, 8).bone("chest", 2.5f, -8, 6, 8).bone("chest", 2.78f, 8, 40, 0, Ease.IN).bone("chest", 3.3f, 0, 0, 0)
                .bone("spine2", 0, 0, 0, 0).bone("spine2", 0.3f, 8, -8, 0).bone("spine2", 0.45f, 10, 8, 0, Ease.IN).bone("spine2", 1.05f, -10, 0, 0).bone("spine2", 2.5f, -10, -6, 0).bone("spine2", 2.78f, 6, 16, 0, Ease.IN).bone("spine2", 3.3f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.45f, -14, -14, 0).bone("neck1", 1.1f, 0, 0, 0).bone("neck1", 1.7f, 12, -4, 0).bone("neck1", 2.4f, 14, 0, 0).bone("neck1", 2.78f, 0, -20, 0).bone("neck1", 3.3f, 0, 0, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 0.45f, -10, 0, 0).bone("head", 1.1f, -14, 0, 0).bone("head", 1.5f, -14, 0, 26, Ease.OUT).bone("head", 1.62f, -14, 0, -20, Ease.OUT).bone("head", 2.4f, -10, 0, -16).bone("head", 3.3f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.3f, 0, -0.35f, -0.25f, Ease.OUT).root(0.45f, 0, -0.30f, 0.40f, Ease.IN).root(1.05f, 0, 0.10f, 0.05f).root(2.5f, 0, 0.10f, 0.05f).root(2.78f, 0, -0.10f, 0.25f, Ease.IN).root(3.3f, 0, 0, 0)
                .jaw(0, 0).jaw(0.45f, 34).jaw(1.0f, 10).jaw(1.7f, 14).jaw(2.0f, 55).jaw(2.6f, 58).jaw(3.1f, 0)
                .shake(1.9f, 0).shake(2.05f, 0.7f).shake(2.5f, 0.7f).shake(2.7f, 0);
    }

    /** the gather before the jump; the jump itself is the airborne pose of the live layer. Leaves the ground at 0.40 s */
    private static Clip leap() {
        return new Clip(0.75f, false)
                .bone("pelvis", 0, 0, 0, 0).bone("pelvis", 0.36f, 18, 0, 0).bone("pelvis", 0.48f, -6, 0, 0, Ease.IN).bone("pelvis", 0.75f, 0, 0, 0)
                .bone("spine2", 0, 0, 0, 0).bone("spine2", 0.36f, 18, 0, 0).bone("spine2", 0.48f, -14, 0, 0, Ease.IN).bone("spine2", 0.75f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.36f, -34, 0, 0).bone("neck1", 0.75f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.36f, 0, -0.80f, -0.30f).root(0.48f, 0, 0.10f, 0.1f, Ease.IN).root(0.75f, 0, 0, 0)
                .jaw(0, 0).jaw(0.36f, 12).jaw(0.5f, 52).jaw(0.75f, 40)
                .shake(0.15f, 0).shake(0.33f, 0.35f).shake(0.4f, 0);
    }

    private static Clip hurt() {
        return new Clip(0.45f, false)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.08f, -14, 14, 10, Ease.OUT).bone("chest", 0.45f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.08f, -16, 22, 0, Ease.OUT).bone("neck1", 0.45f, 0, 0, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 0.10f, -18, 16, 22, Ease.OUT).bone("head", 0.45f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.08f, 0, -0.10f, -0.14f, Ease.OUT).root(0.45f, 0, 0, 0)
                .jaw(0, 0).jaw(0.08f, 40).jaw(0.45f, 0);
    }

    /** arches back, the arms give way, the chest hits the ground, and the legs draw in like a dead spider's */
    private static Clip death() {
        Clip c = new Clip(3.4f, true);
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? 1 : -1;
            float d = s * 0.10f;
            c.tip(s, 0, 0, 0.84f * x, 0, 0.98f, -0.1f * x, 1.4f, -0.45f)
                    .tip(s, 0.40f + d, 1, 1.40f * x, 2.70f, 1.5f, -0.6f * x, -0.2f, -1.2f, 0, Ease.OUT)
                    .tip(s, 1.05f + d, 1, 1.95f * x, 0.02f, 1.25f, -1.1f * x, 0.75f, -0.5f, 0, Ease.IN)
                    .tip(s, 1.80f + d, 1, 2.25f * x, 0.04f, 1.30f, -1.35f * x, 0.30f, -0.5f)
                    .tip(s, 2.70f, 1, 0.75f * x, 0.10f, 1.75f, 0.45f * x, 0.32f, -1.3f)
                    .tip(s, 2.82f, 1, 0.95f * x, 0.16f, 1.75f, 0.45f * x, 0.34f, -1.3f)
                    .tip(s, 3.4f, 1, 0.55f * x, 0.08f, 1.65f, 0.60f * x, 0.24f, -1.3f);
            c.tip(s + 2, 0, 0, 0.84f * x, 0, -0.98f, -0.24f * x, 1.42f, 0.38f)
                    .tip(s + 2, 0.95f, 0, 0.84f * x, 0, -0.98f, -0.24f * x, 1.42f, 0.38f)
                    .tip(s + 2, 1.55f + d, 1, 1.70f * x, 0.04f, -1.35f, -1.1f * x, 0.70f, 0.6f)
                    .tip(s + 2, 3.0f, 1, 1.15f * x, 0.06f, -1.55f, -0.6f * x, 0.45f, 1.25f)
                    .tip(s + 2, 3.4f, 1, 1.05f * x, 0.06f, -1.50f, -0.55f * x, 0.42f, 1.25f);
        }
        return c.bone("pelvis", 0, 0, 0, 0).bone("pelvis", 0.4f, -14, 0, 0, Ease.OUT).bone("pelvis", 1.15f, 38, 0, 6, Ease.IN).bone("pelvis", 3.4f, 44, 0, 10)
                .bone("spine2", 0, 0, 0, 0).bone("spine2", 0.4f, -26, 0, 0, Ease.OUT).bone("spine2", 1.15f, 24, 6, 6, Ease.IN).bone("spine2", 3.4f, 22, 8, 8)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.4f, -22, 8, 0, Ease.OUT).bone("chest", 1.15f, 14, 0, 8, Ease.IN).bone("chest", 3.4f, 12, 0, 12)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.4f, -6, 0, 0).bone("neck1", 1.10f, -40, 0, 0).bone("neck1", 1.45f, -8, 10, 0, Ease.IN).bone("neck1", 3.4f, -4, 14, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 0.4f, -26, 0, 0, Ease.OUT).bone("head", 1.10f, -20, 0, 0).bone("head", 1.45f, 8, 0, 20, Ease.IN).bone("head", 2.3f, -10, 10, 24).bone("head", 3.4f, 6, 14, 34)
                .root(0, 0, 0, 0).root(0.4f, 0, 0.12f, -0.10f, Ease.OUT).root(1.15f, 0, -1.42f, 0.10f, Ease.IN).root(1.28f, 0, -1.34f, 0.12f).root(1.45f, 0, -1.46f, 0.12f).root(3.4f, 0, -1.52f, 0.12f)
                .jaw(0, 0).jaw(0.35f, 60).jaw(1.1f, 48).jaw(1.5f, 20).jaw(2.3f, 34).jaw(3.4f, 14)
                .shake(0.1f, 0).shake(0.3f, 0.8f).shake(0.9f, 0.4f).shake(1.15f, 1).shake(1.5f, 0).shake(2.6f, 0.3f).shake(3.0f, 0);
    }

    /** blades break the soil first, find a hold, and drag the rest out after them */
    private static Clip emerge() {
        Clip c = new Clip(3.2f, false);
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? 1 : -1, d = s * 0.28f;
            c.tip(s, 0, 1, 0.45f * x, -0.35f, 0.75f, 0, -1.4f, -0.1f)
                    .tip(s, 0.20f + d, 1, 0.45f * x, -0.30f, 0.75f, 0, -1.4f, -0.1f)
                    .tip(s, 0.42f + d, 1, 0.55f * x, 1.55f, 0.85f, -0.05f * x, -1.4f, -0.2f, 0, Ease.OUT)
                    .tip(s, 0.75f + d, 1, 0.62f * x, 1.35f, 1.00f, -0.05f * x, -1.4f, -0.4f)
                    .tip(s, 1.00f + d, 1, 0.92f * x, 0.0f, 1.25f, -0.55f * x, 0.75f, -1.1f, 0, Ease.IN)
                    .tip(s, 1.7f, 1, 0.92f * x, 0.0f, 1.20f, -0.50f * x, 0.9f, -1.0f)
                    .tip(s, 2.4f, 1, 0.88f * x, 0.0f, 1.05f, -0.1f * x, 1.4f, -0.5f)
                    .tip(s, 3.2f, 0, 0.84f * x, 0, 0.98f, -0.1f * x, 1.4f, -0.45f);
            c.tip(s + 2, 0, 1, 0.4f * x, -4.2f, -0.6f, -0.24f * x, 1.42f, 0.38f)
                    .tip(s + 2, 1.3f, 1, 0.45f * x, -3.0f, -0.6f, -0.24f * x, 1.42f, 0.38f)
                    .tip(s + 2, 2.05f + d * 0.8f, 1, 0.75f * x, 0.75f, -0.75f, -0.24f * x, 1.42f, 0.38f)
                    .tip(s + 2, 2.35f + d * 0.8f, 1, 0.84f * x, 0.0f, -0.98f, -0.24f * x, 1.42f, 0.38f, 0, Ease.IN)
                    .tip(s + 2, 3.2f, 0, 0.84f * x, 0, -0.98f, -0.24f * x, 1.42f, 0.38f);
        }
        return c.root(0, 0, -4.3f, 0).root(0.9f, 0, -3.7f, 0).root(1.25f, 0, -3.3f, 0).root(2.2f, 0, -0.35f, 0.1f).root(2.6f, 0, -0.45f, 0.05f).root(3.2f, 0, 0, 0)
                .bone("chest", 0, 0, 0, 0).bone("chest", 1.5f, 14, 10, 0).bone("chest", 1.9f, 14, -10, 0).bone("chest", 2.4f, 16, 0, 0).bone("chest", 3.2f, 0, 0, 0)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 1.6f, -10, 0, 0).bone("neck1", 2.4f, 16, 0, 0).bone("neck1", 3.2f, 0, 0, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 1.5f, -20, 0, 0).bone("head", 2.4f, 14, 0, 0).bone("head", 2.62f, 6, 0, 30, Ease.OUT).bone("head", 3.2f, 0, 0, 0)
                .jaw(0, 0).jaw(1.3f, 10).jaw(1.7f, 40).jaw(2.4f, 6).jaw(3.2f, 0)
                .shake(0.2f, 0).shake(0.5f, 0.5f).shake(2.1f, 0.5f).shake(2.5f, 0);
    }

    /** goes still, cranes and tips its head: it has heard something */
    private static Clip listen() {
        return new Clip(2.6f, false)
                .bone("neck1", 0, 0, 0, 0).bone("neck1", 0.5f, -12, 10, 0).bone("neck1", 1.3f, -12, 10, 0).bone("neck1", 1.42f, -10, -18, 0, Ease.OUT).bone("neck1", 2.2f, -10, -18, 0).bone("neck1", 2.6f, 0, 0, 0)
                .bone("head", 0, 0, 0, 0).bone("head", 0.5f, -14, 8, 34, Ease.OUT).bone("head", 0.62f, -14, 8, 26).bone("head", 1.3f, -14, 8, 28).bone("head", 1.42f, -12, -10, -38, Ease.OUT).bone("head", 2.2f, -12, -10, -34).bone("head", 2.6f, 0, 0, 0)
                .bone("chest", 0, 0, 0, 0).bone("chest", 0.6f, -6, 6, 0).bone("chest", 1.5f, -6, -8, 0).bone("chest", 2.6f, 0, 0, 0)
                .root(0, 0, 0, 0).root(0.5f, 0, 0.08f, 0).root(2.2f, 0, 0.08f, 0).root(2.6f, 0, 0, 0)
                .jaw(0, 0).jaw(0.7f, 6).jaw(1.0f, 0).jaw(1.7f, 8).jaw(2.6f, 0);
    }
}
