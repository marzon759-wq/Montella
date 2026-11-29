package com.krolasyon.nightdebt.client;

/** What the client knows of the player's story (plain numbers, safe to touch from common code). */
public final class ClientState {
    public static int debt, act;
    public static float wake;
    public static boolean on;

    private ClientState() {}
}
