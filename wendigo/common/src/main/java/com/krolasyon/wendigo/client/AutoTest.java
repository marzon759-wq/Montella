package com.krolasyon.wendigo.client;

/** Hooks for automated test runs (-Dwendigo.test=...); does nothing in normal play. */
public final class AutoTest {
    private AutoTest() {}

    static final String MODE = System.getProperty("wendigo.test");

    public static void tick() {
        if (MODE == null) return;
        AutoTestRun.tick(MODE);
    }
}
