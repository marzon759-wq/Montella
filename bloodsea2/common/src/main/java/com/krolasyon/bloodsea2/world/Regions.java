package com.krolasyon.bloodsea2.world;

/**
 * The map of the Red Shore: a chain of islands in the endless blood. Wreck Isle in the middle, where the Margaret ran
 * aground; Bone Isle to the north; the Hair Reef to the east; Eye Isle to the west; and to the south the Deep, where
 * the four beams cross and something waits under them. Between them, open sea.
 */
public final class Regions {
    public enum Region { OPEN, WRECK, BONE, REEF, EYE, DEEP }

    public static final int SEA = 62;     // the top of the blood
    public static final int MIN_Y = -64;

    /** an island: its middle, its size, and where its lighthouse stands */
    public record Isle(Region region, int x, int z, double r, int lx, int lz) {
        public double dist(double px, double pz) { return Math.sqrt((px - x) * (px - x) + (pz - z) * (pz - z)); }
    }

    public static final Isle WRECK = new Isle(Region.WRECK, 0, 0, 46, 4, -26);
    public static final Isle BONE = new Isle(Region.BONE, 0, -430, 60, 0, -462);
    public static final Isle REEF = new Isle(Region.REEF, 430, 120, 24, 430, 120);
    public static final Isle EYE = new Isle(Region.EYE, -430, 120, 58, -462, 128);
    public static final Isle[] ISLES = {WRECK, BONE, REEF, EYE};
    /** the order the lighthouses are lit in the story (any order works; this is the order the radio suggests) */
    public static final Isle[] LIGHTS = {WRECK, BONE, REEF, EYE};

    /** where the beams cross, and the Leviathan rises */
    public static final int DEEP_X = 0, DEEP_Z = 460;
    /** the outer islets of the Hair Reef, around its lighthouse islet */
    public static final double[][] REEF_ISLETS = {
            {470, 70, 11}, {492, 150, 12}, {448, 196, 10}, {380, 178, 9}, {372, 92, 12}, {420, 40, 9}};

    private Regions() {}

    public static Isle isle(Region r) {
        for (Isle i : ISLES) if (i.region() == r) return i;
        return null;
    }

    public static Isle isle(String key) {
        for (Isle i : ISLES) if (key(i.region()).equals(key)) return i;
        return null;
    }

    /** the region at a block column */
    public static Region at(double x, double z) {
        for (Isle i : ISLES) {
            double reach = i == REEF ? 140 : i.r() + 70;
            if (i.dist(x, z) < reach) return i.region();
        }
        if (Math.sqrt((x - DEEP_X) * (x - DEEP_X) + (z - DEEP_Z) * (z - DEEP_Z)) < 130) return Region.DEEP;
        return Region.OPEN;
    }

    public static String key(Region r) { return r.name().toLowerCase(); }

    /** distance from the middle of the sea */
    public static double dist(double x, double z) { return Math.sqrt(x * x + z * z); }
}
