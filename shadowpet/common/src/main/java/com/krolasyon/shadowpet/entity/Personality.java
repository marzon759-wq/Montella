package com.krolasyon.shadowpet.entity;

import net.minecraft.util.RandomSource;

/** Chosen once, when a shadow first stands up. It colours the eyes and changes what the shadow likes to do. */
public enum Personality {
    CURIOUS(0.55f, 0.95f, 1.0f),
    PROTECTIVE(0.62f, 0.78f, 1.0f),
    PLAYFUL(1.0f, 0.62f, 0.86f),
    MYSTERIOUS(0.78f, 0.52f, 1.0f);

    public final float r, g, b;

    Personality(float r, float g, float b) { this.r = r; this.g = g; this.b = b; }

    private static final Personality[] ALL = values();

    public static Personality byId(int id) { return id >= 0 && id < ALL.length ? ALL[id] : CURIOUS; }

    public static Personality random(RandomSource r) { return ALL[r.nextInt(ALL.length)]; }

    public static Personality byName(String s) {
        for (Personality p : ALL) if (p.name().equalsIgnoreCase(s)) return p;
        return null;
    }

    public String key() { return "shadowpet.personality." + name().toLowerCase(java.util.Locale.ROOT); }
}
