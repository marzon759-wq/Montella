package com.krolasyon.wendigo.voice;

import java.util.Random;

/**
 * What it does to a stolen voice before it gives it back: almost right, and wrong in a way you feel before you hear.
 * 48 kHz mono 16-bit PCM in and out, no dependency on the voice chat mod.
 */
public final class VoiceFx {
    private VoiceFx() {}

    public static final int RATE = 48000;
    public static final int FRAME = 960;

    /**
     * hunger 0..1: the hungrier it is, the less it bothers to hide. Calm: a shade slower and lower, a hiccup in the
     * words. Starving: dragged down, with its own breath under it.
     */
    public static short[] twist(short[] pcm, float hunger, Random r) {
        float[] a = toFloat(trim(pcm));
        if (a.length < FRAME * 10) return null;
        // the hiccup: a short piece said again, as if it had to try the word twice
        if (r.nextFloat() < 0.45f + hunger * 0.3f) a = stutter(a, r);
        // slower and lower, more so as it starves
        double speed = 0.97 - hunger * 0.14 - r.nextDouble() * 0.05;
        a = resample(a, speed);
        // a dull, far-off colour: it is not quite in the room with you
        a = lowpass(a, 0.35f + (1 - hunger) * 0.25f);
        // the end of the last word drawn out and left hanging
        if (r.nextFloat() < 0.35f + hunger * 0.4f) a = drawOut(a, r);
        // a little room on it, a cold empty space
        a = echo(a, (int) (RATE * 0.075), 0.28f + hunger * 0.12f);
        if (hunger > 0.6f) a = growlUnder(a, hunger, r);
        fade(a, RATE / 50);
        normalise(a, 0.85f);
        return toShort(pad(a));
    }

    static short[] trim(short[] s) {
        int win = RATE / 50, lo = 0, hi = s.length;
        while (lo + win < hi && rms(s, lo, win) < 260) lo += win;
        while (hi - win > lo && rms(s, hi - win, win) < 260) hi -= win;
        lo = Math.max(0, lo - win * 3);
        hi = Math.min(s.length, hi + win * 5);
        short[] o = new short[hi - lo];
        System.arraycopy(s, lo, o, 0, o.length);
        return o;
    }

    static double rms(short[] s, int at, int n) {
        double e = 0;
        for (int i = at; i < at + n && i < s.length; i++) e += (double) s[i] * s[i];
        return Math.sqrt(e / n);
    }

    static float[] toFloat(short[] s) {
        float[] f = new float[s.length];
        for (int i = 0; i < s.length; i++) f[i] = s[i] / 32768f;
        return f;
    }

    static short[] toShort(float[] f) {
        short[] s = new short[f.length];
        for (int i = 0; i < f.length; i++) s[i] = (short) Math.max(-32767, Math.min(32767, Math.round(f[i] * 32767)));
        return s;
    }

    static float[] pad(float[] a) {
        int n = ((a.length + FRAME - 1) / FRAME) * FRAME;
        float[] o = new float[n];
        System.arraycopy(a, 0, o, 0, a.length);
        return o;
    }

    /** linear resample: speed < 1 is slower and lower */
    static float[] resample(float[] a, double speed) {
        int n = (int) (a.length / speed);
        float[] o = new float[n];
        for (int i = 0; i < n; i++) {
            double p = i * speed;
            int k = (int) p;
            double t = p - k;
            float x0 = a[Math.min(k, a.length - 1)], x1 = a[Math.min(k + 1, a.length - 1)];
            o[i] = (float) (x0 + (x1 - x0) * t);
        }
        return o;
    }

    static float[] lowpass(float[] a, float k) {
        float[] o = new float[a.length];
        float y = 0;
        for (int i = 0; i < a.length; i++) { y += k * (a[i] - y); o[i] = y; }
        return o;
    }

    static float[] stutter(float[] a, Random r) {
        int len = (int) (RATE * (0.09 + r.nextDouble() * 0.12));
        int at = (int) (a.length * (0.08 + r.nextDouble() * 0.35));
        if (at + len >= a.length) return a;
        int times = 1 + r.nextInt(2);
        float[] o = new float[a.length + len * times];
        System.arraycopy(a, 0, o, 0, at + len);
        for (int t = 0; t < times; t++) {
            int dst = at + len * (t + 1);
            for (int i = 0; i < len; i++) {
                float env = Math.min(1f, Math.min(i, len - i) / (RATE * 0.004f));   // no clicks at the seams
                o[dst + i] = a[at + i] * env;
            }
        }
        System.arraycopy(a, at + len, o, at + len * (times + 1), a.length - at - len);
        return o;
    }

    /** the last 120 ms stretched out four times over, sinking as it goes */
    static float[] drawOut(float[] a, Random r) {
        int tail = (int) (RATE * 0.12);
        int end = a.length;
        // find the last loud stretch, not the silence after it
        int win = RATE / 50;
        while (end > tail + win && peak(a, end - win, win) < 0.03f) end -= win;
        if (end < tail * 2) return a;
        float[] piece = new float[tail];
        System.arraycopy(a, end - tail, piece, 0, tail);
        float[] slow = resample(piece, 0.25 + r.nextDouble() * 0.1);
        float[] o = new float[end + slow.length];
        System.arraycopy(a, 0, o, 0, end);
        for (int i = 0; i < slow.length; i++) o[end + i] = slow[i] * (1f - (float) i / slow.length) * 0.9f;
        return o;
    }

    static float peak(float[] a, int at, int n) {
        float m = 0;
        for (int i = at; i < at + n && i < a.length; i++) m = Math.max(m, Math.abs(a[i]));
        return m;
    }

    static float[] echo(float[] a, int delay, float g) {
        float[] o = new float[a.length + delay * 3];
        System.arraycopy(a, 0, o, 0, a.length);
        for (int i = delay; i < o.length; i++) o[i] += o[i - delay] * g;
        return o;
    }

    /** a low, wet breathing under the words: the thing behind the voice */
    static float[] growlUnder(float[] a, float hunger, Random r) {
        float amp = (hunger - 0.6f) * 0.5f;
        double ph = 0;
        float noise = 0;
        for (int i = 0; i < a.length; i++) {
            ph += 2 * Math.PI * (38 + 6 * Math.sin(i / (double) RATE * 3.1)) / RATE;
            noise += 0.02f * ((r.nextFloat() * 2 - 1) - noise);
            float env = Math.min(1f, Math.abs(a[i]) * 6);
            a[i] += (float) (Math.sin(ph) * 0.6 + noise * 8) * amp * env;
        }
        return a;
    }

    static void fade(float[] a, int n) {
        for (int i = 0; i < n && i < a.length; i++) {
            float g = (float) i / n;
            a[i] *= g;
            a[a.length - 1 - i] *= g;
        }
    }

    static void normalise(float[] a, float to) {
        float m = 1e-4f;
        for (float v : a) m = Math.max(m, Math.abs(v));
        float g = Math.min(to / m, 6f);
        for (int i = 0; i < a.length; i++) a[i] *= g;
    }
}
