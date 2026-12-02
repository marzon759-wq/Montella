package com.krolasyon.bloodsea2.client;

/** What the client knows of the story (plain numbers, safe to touch from anywhere). */
public final class ClientState {
    public static float blood;
    public static boolean on, marked, cross;
    public static int beams;
    public static final int[][] LAMPS = new int[4][];
    public static int eyeWarn, flare, radio;

    private ClientState() {}

    public static int bloodStage() { return blood >= 100 ? 4 : blood >= 75 ? 3 : blood >= 50 ? 2 : blood >= 25 ? 1 : 0; }
}
