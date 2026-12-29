package dev.rev.denji;

import java.util.HashMap;
import java.util.Map;

final class Reach {
    private static final Map<String, float[]> ALL = new HashMap<>();

    private Reach() {
    }

    static float of(int form, String move, int limb) {
        if (move.equals("execution") && Kata.is(form)) {
            return Kata.stretch(form, Kata.clock, limb);
        }

        float[] a = ALL.get(form + "." + move);
        return a == null ? 0.0F : a[limb];
    }

    static int limb(int form, String move) {
        float[] a = ALL.get(form + "." + move);
        if (a == null) {
            return -1;
        } else {
            int best = -1;

            for (int i = 0; i < 4; i++) {
                if (a[i] > 1.0F && (best < 0 || a[i] > a[best])) {
                    best = i;
                }
            }

            return best;
        }
    }

    private static void put(String k, double a, double b, double c, double d) {
        ALL.put(k, new float[]{(float)a, (float)b, (float)c, (float)d});
    }

    static {
        put("50.slash1", 0.0, 16.9, 0.0, 0.0);
        put("50.slash2", 23.7, 0.0, 0.0, 0.0);
        put("50.slash3", 0.0, 16.2, 0.0, 0.0);
        put("50.slash4", 0.0, 0.0, 0.0, 25.3);
        put("50.slash5", 34.0, 34.1, 0.0, 0.0);
        put("50.counter", 27.5, 0.0, 0.0, 0.0);
        put("50.smash", 0.0, 0.0, 39.8, 0.0);
        put("50.lunge", 76.6, 0.0, 0.0, 0.0);
        put("50.grip", 0.0, 0.0, 53.4, 0.0);
        put("50.flurry", 29.9, 33.8, 0.0, 0.0);
        put("50.wave", 84.9, 0.0, 0.0, 0.0);
        put("50.cross", 79.5, 79.5, 0.0, 0.0);
        put("50.burst", 41.5, 37.2, 0.0, 0.0);
        put("50.signature", 0.0, 63.0, 0.0, 0.0);
        put("50.ultimate", 82.9, 33.3, 0.0, 0.0);
        put("51.slash1", 22.4, 0.0, 0.0, 0.0);
        put("51.slash2", 0.0, 22.4, 0.0, 0.0);
        put("51.slash3", 24.2, 0.0, 0.0, 0.0);
        put("51.slash4", 0.0, 0.0, 24.5, 0.0);
        put("51.slash5", 17.1, 0.0, 0.0, 0.0);
        put("51.counter", 14.0, 0.0, 0.0, 0.0);
        put("51.smash", 0.0, 0.0, 38.3, 0.0);
        put("51.lunge", 73.5, 0.0, 0.0, 0.0);
        put("51.grip", 0.0, 0.0, 52.0, 0.0);
        put("51.flurry", 29.8, 33.7, 0.0, 0.0);
        put("51.wave", 81.6, 0.0, 0.0, 0.0);
        put("51.cross", 76.3, 76.3, 0.0, 0.0);
        put("51.burst", 41.5, 37.2, 0.0, 0.0);
        put("51.signature", 0.0, 60.7, 0.0, 0.0);
        put("51.ultimate", 123.7, 123.7, 0.0, 0.0);
        put("52.slash1", 16.7, 0.0, 0.0, 0.0);
        put("52.slash2", 0.0, 16.7, 0.0, 0.0);
        put("52.slash3", 0.0, 0.0, 24.1, 0.0);
        put("52.slash4", 0.0, 0.0, 0.0, 24.1);
        put("52.slash5", 32.2, 32.2, 0.0, 0.0);
        put("52.counter", 0.0, 23.0, 0.0, 0.0);
        put("52.smash", 0.0, 0.0, 37.9, 0.0);
        put("52.lunge", 73.0, 0.0, 0.0, 0.0);
        put("52.grip", 0.0, 0.0, 52.2, 0.0);
        put("52.flurry", 29.7, 33.6, 0.0, 0.0);
        put("52.wave", 80.9, 0.0, 0.0, 0.0);
        put("52.cross", 75.3, 75.4, 0.0, 0.0);
        put("52.burst", 41.5, 37.2, 0.0, 3.8);
        put("52.signature", 35.1, 0.0, 0.0, 0.0);
        put("52.ultimate", 106.6, 65.9, 0.0, 0.0);
        put("53.slash1", 11.6, 0.0, 0.0, 0.0);
        put("53.slash2", 0.0, 11.6, 0.0, 0.0);
        put("53.slash3", 22.9, 0.0, 0.0, 0.0);
        put("53.slash4", 0.0, 0.0, 0.0, 25.1);
        put("53.slash5", 15.1, 0.0, 0.0, 0.0);
        put("53.counter", 20.1, 0.0, 0.0, 0.0);
        put("53.smash", 0.0, 0.0, 37.5, 0.0);
        put("53.lunge", 73.2, 0.0, 0.0, 0.0);
        put("53.grip", 0.0, 0.0, 52.3, 0.0);
        put("53.flurry", 28.8, 33.1, 0.0, 0.0);
        put("53.wave", 80.9, 0.0, 0.0, 0.0);
        put("53.cross", 75.7, 76.7, 0.0, 0.0);
        put("53.burst", 41.5, 37.2, 0.0, 0.0);
        put("53.signature", 37.2, 0.0, 0.0, 0.0);
        put("53.ultimate", 101.6, 0.0, 0.0, 0.0);
        put("54.slash1", 0.0, 21.6, 0.0, 0.0);
        put("54.slash2", 0.0, 19.4, 0.0, 0.0);
        put("54.slash3", 0.0, 22.3, 0.0, 0.0);
        put("54.slash4", 0.0, 0.0, 24.4, 0.0);
        put("54.slash5", 32.4, 32.4, 0.0, 0.0);
        put("54.counter", 0.0, 24.9, 0.0, 0.0);
        put("54.smash", 0.0, 0.0, 38.1, 0.0);
        put("54.lunge", 72.1, 0.0, 0.0, 0.0);
        put("54.grip", 0.0, 0.0, 51.5, 0.0);
        put("54.flurry", 28.9, 32.7, 0.0, 0.0);
        put("54.wave", 80.0, 0.0, 0.0, 0.0);
        put("54.cross", 75.7, 75.8, 0.0, 0.0);
        put("54.burst", 41.5, 37.2, 0.0, 0.0);
        put("54.signature", 0.0, 0.0, 0.0, 0.0);
        put("54.ultimate", 82.6, 44.0, 0.0, 0.0);
        put("55.slash1", 19.6, 0.0, 0.0, 0.0);
        put("55.slash2", 0.0, 19.6, 0.0, 0.0);
        put("55.slash3", 0.0, 14.3, 0.0, 0.0);
        put("55.slash4", 0.0, 0.0, 0.0, 25.1);
        put("55.slash5", 14.5, 0.0, 0.0, 0.0);
        put("55.counter", 11.4, 0.0, 0.0, 0.0);
        put("55.smash", 0.0, 0.0, 38.6, 0.0);
        put("55.lunge", 72.6, 0.0, 0.0, 0.0);
        put("55.grip", 0.0, 0.0, 52.6, 0.0);
        put("55.flurry", 27.6, 31.4, 0.0, 0.0);
        put("55.wave", 80.7, 0.0, 0.0, 0.0);
        put("55.cross", 77.6, 77.7, 0.0, 0.0);
        put("55.burst", 41.5, 37.2, 0.0, 0.0);
        put("55.signature", 36.6, 0.0, 0.0, 0.0);
        put("55.ultimate", 123.9, 0.0, 0.0, 0.0);
        put("56.slash1", 11.1, 0.0, 0.0, 0.0);
        put("56.slash2", 0.0, 13.4, 0.0, 0.0);
        put("56.slash3", 14.5, 0.0, 0.0, 0.0);
        put("56.slash4", 19.4, 0.0, 0.0, 0.0);
        put("56.slash5", 33.0, 33.1, 0.0, 0.0);
        put("56.counter", 14.4, 0.0, 0.0, 0.0);
        put("56.smash", 0.0, 0.0, 38.8, 0.0);
        put("56.lunge", 72.0, 0.0, 0.0, 0.0);
        put("56.grip", 0.0, 0.0, 52.3, 0.0);
        put("56.flurry", 27.8, 31.6, 0.0, 0.0);
        put("56.wave", 80.1, 0.0, 0.0, 0.0);
        put("56.cross", 77.1, 77.1, 0.0, 0.0);
        put("56.burst", 41.5, 37.2, 0.0, 0.0);
        put("56.signature", 0.0, 0.0, 0.0, 0.0);
        put("56.ultimate", 0.0, 0.0, 0.0, 0.0);
        put("57.slash1", 22.2, 0.0, 0.0, 0.0);
        put("57.slash2", 0.0, 22.2, 0.0, 0.0);
        put("57.slash3", 0.0, 22.2, 0.0, 0.0);
        put("57.slash4", 22.2, 0.0, 0.0, 0.0);
        put("57.slash5", 32.6, 32.7, 0.0, 0.0);
        put("57.counter", 20.6, 0.0, 0.0, 0.0);
        put("57.smash", 0.0, 0.0, 38.6, 0.0);
        put("57.lunge", 72.8, 0.0, 0.0, 0.0);
        put("57.grip", 0.0, 0.0, 51.3, 0.0);
        put("57.flurry", 29.7, 33.6, 0.0, 0.0);
        put("57.wave", 80.8, 0.0, 0.0, 0.0);
        put("57.cross", 76.5, 76.5, 0.0, 0.0);
        put("57.burst", 41.5, 37.2, 0.0, 0.0);
        put("57.signature", 34.8, 0.0, 0.0, 0.0);
        put("57.ultimate", 124.4, 0.0, 0.0, 0.0);
        put("58.slash1", 0.0, 15.4, 0.0, 0.0);
        put("58.slash2", 13.2, 0.0, 0.0, 0.0);
        put("58.slash3", 25.6, 0.0, 0.0, 0.0);
        put("58.slash4", 0.0, 20.0, 0.0, 0.0);
        put("58.slash5", 16.1, 0.0, 0.0, 0.0);
        put("58.counter", 27.9, 0.0, 0.0, 0.0);
        put("58.smash", 0.0, 0.0, 40.4, 0.0);
        put("58.lunge", 79.5, 0.0, 0.0, 0.0);
        put("58.grip", 0.0, 0.0, 55.5, 0.0);
        put("58.flurry", 29.3, 33.0, 0.0, 0.0);
        put("58.wave", 88.0, 0.0, 0.0, 0.0);
        put("58.cross", 82.3, 82.4, 0.0, 0.0);
        put("58.burst", 41.5, 37.2, 0.0, 3.8);
        put("58.signature", 13.0, 16.5, 0.0, 0.0);
        put("58.ultimate", 127.9, 0.0, 0.0, 0.0);
        put("59.slash1", 0.0, 7.0, 0.0, 0.0);
        put("59.slash2", 6.4, 0.0, 0.0, 0.0);
        put("59.slash3", 12.7, 0.0, 0.0, 0.0);
        put("59.slash4", 0.0, 0.0, 0.0, 6.8);
        put("59.slash5", 7.5, 0.0, 0.0, 0.0);
        put("59.counter", 0.0, 13.0, 0.0, 0.0);
        put("59.smash", 0.0, 0.0, 7.4, 0.0);
        put("59.lunge", 18.7, 0.0, 0.0, 0.0);
        put("59.grip", 0.0, 0.0, 9.6, 0.0);
        put("59.flurry", 7.8, 9.3, 0.0, 0.0);
        put("59.wave", 21.4, 0.0, 0.0, 0.0);
        put("59.cross", 20.9, 20.9, 0.0, 0.0);
        put("59.burst", 9.8, 8.2, 0.0, 0.0);
        put("59.signature", 14.4, 0.0, 0.0, 0.0);
        put("59.ultimate", 47.2, 0.0, 0.0, 0.0);
    }
}
