package com.krolasyon.wendigo.voice;

import java.util.Random;

public final class VoiceFx {
   public static final int RATE = 48000;
   public static final int FRAME = 960;

   private VoiceFx() {
   }

   public static short[] twist(short[] pcm, float hunger, Random r) {
      float[] a = toFloat(trim(pcm));
      if (a.length < 9600) {
         return null;
      } else {
         if (r.nextFloat() < 0.45F + hunger * 0.3F) {
            a = stutter(a, r);
         }

         double speed = 0.97 - (double)hunger * 0.14 - r.nextDouble() * 0.05;
         a = resample(a, speed);
         a = lowpass(a, 0.35F + (1.0F - hunger) * 0.25F);
         if (r.nextFloat() < 0.35F + hunger * 0.4F) {
            a = drawOut(a, r);
         }

         a = echo(a, 3600, 0.28F + hunger * 0.12F);
         if (hunger > 0.6F) {
            a = growlUnder(a, hunger, r);
         }

         fade(a, 960);
         normalise(a, 0.85F);
         return toShort(pad(a));
      }
   }

   static short[] trim(short[] s) {
      int win = 960;
      int lo = 0;
      int hi = s.length;

      while (lo + win < hi && rms(s, lo, win) < 260.0) {
         lo += win;
      }

      while (hi - win > lo && rms(s, hi - win, win) < 260.0) {
         hi -= win;
      }

      lo = Math.max(0, lo - win * 3);
      hi = Math.min(s.length, hi + win * 5);
      short[] o = new short[hi - lo];
      System.arraycopy(s, lo, o, 0, o.length);
      return o;
   }

   static double rms(short[] s, int at, int n) {
      double e = 0.0;

      for (int i = at; i < at + n && i < s.length; i++) {
         e += (double)s[i] * (double)s[i];
      }

      return Math.sqrt(e / (double)n);
   }

   static float[] toFloat(short[] s) {
      float[] f = new float[s.length];

      for (int i = 0; i < s.length; i++) {
         f[i] = (float)s[i] / 32768.0F;
      }

      return f;
   }

   static short[] toShort(float[] f) {
      short[] s = new short[f.length];

      for (int i = 0; i < f.length; i++) {
         s[i] = (short)Math.max(-32767, Math.min(32767, Math.round(f[i] * 32767.0F)));
      }

      return s;
   }

   static float[] pad(float[] a) {
      int n = (a.length + 960 - 1) / 960 * 960;
      float[] o = new float[n];
      System.arraycopy(a, 0, o, 0, a.length);
      return o;
   }

   static float[] resample(float[] a, double speed) {
      int n = (int)((double)a.length / speed);
      float[] o = new float[n];

      for (int i = 0; i < n; i++) {
         double p = (double)i * speed;
         int k = (int)p;
         double t = p - (double)k;
         float x0 = a[Math.min(k, a.length - 1)];
         float x1 = a[Math.min(k + 1, a.length - 1)];
         o[i] = (float)((double)x0 + (double)(x1 - x0) * t);
      }

      return o;
   }

   static float[] lowpass(float[] a, float k) {
      float[] o = new float[a.length];
      float y = 0.0F;

      for (int i = 0; i < a.length; i++) {
         y += k * (a[i] - y);
         o[i] = y;
      }

      return o;
   }

   static float[] stutter(float[] a, Random r) {
      int len = (int)(48000.0 * (0.09 + r.nextDouble() * 0.12));
      int at = (int)((double)a.length * (0.08 + r.nextDouble() * 0.35));
      if (at + len >= a.length) {
         return a;
      } else {
         int times = 1 + r.nextInt(2);
         float[] o = new float[a.length + len * times];
         System.arraycopy(a, 0, o, 0, at + len);

         for (int t = 0; t < times; t++) {
            int dst = at + len * (t + 1);

            for (int i = 0; i < len; i++) {
               float env = Math.min(1.0F, (float)Math.min(i, len - i) / 192.00002F);
               o[dst + i] = a[at + i] * env;
            }
         }

         System.arraycopy(a, at + len, o, at + len * (times + 1), a.length - at - len);
         return o;
      }
   }

   static float[] drawOut(float[] a, Random r) {
      int tail = 5760;
      int end = a.length;
      int win = 960;

      while (end > tail + win && peak(a, end - win, win) < 0.03F) {
         end -= win;
      }

      if (end < tail * 2) {
         return a;
      } else {
         float[] piece = new float[tail];
         System.arraycopy(a, end - tail, piece, 0, tail);
         float[] slow = resample(piece, 0.25 + r.nextDouble() * 0.1);
         float[] o = new float[end + slow.length];
         System.arraycopy(a, 0, o, 0, end);

         for (int i = 0; i < slow.length; i++) {
            o[end + i] = slow[i] * (1.0F - (float)i / (float)slow.length) * 0.9F;
         }

         return o;
      }
   }

   static float peak(float[] a, int at, int n) {
      float m = 0.0F;

      for (int i = at; i < at + n && i < a.length; i++) {
         m = Math.max(m, Math.abs(a[i]));
      }

      return m;
   }

   static float[] echo(float[] a, int delay, float g) {
      float[] o = new float[a.length + delay * 3];
      System.arraycopy(a, 0, o, 0, a.length);

      for (int i = delay; i < o.length; i++) {
         o[i] += o[i - delay] * g;
      }

      return o;
   }

   static float[] growlUnder(float[] a, float hunger, Random r) {
      float amp = (hunger - 0.6F) * 0.5F;
      double ph = 0.0;
      float noise = 0.0F;

      for (int i = 0; i < a.length; i++) {
         ph += (Math.PI * 2) * (38.0 + 6.0 * Math.sin((double)i / 48000.0 * 3.1)) / 48000.0;
         noise += 0.02F * (r.nextFloat() * 2.0F - 1.0F - noise);
         float env = Math.min(1.0F, Math.abs(a[i]) * 6.0F);
         a[i] += (float)(Math.sin(ph) * 0.6 + (double)(noise * 8.0F)) * amp * env;
      }

      return a;
   }

   static void fade(float[] a, int n) {
      for (int i = 0; i < n && i < a.length; i++) {
         float g = (float)i / (float)n;
         a[i] *= g;
         a[a.length - 1 - i] = a[a.length - 1 - i] * g;
      }
   }

   static void normalise(float[] a, float to) {
      float m = 1.0E-4F;

      for (float v : a) {
         m = Math.max(m, Math.abs(v));
      }

      float g = Math.min(to / m, 6.0F);

      for (int i = 0; i < a.length; i++) {
         a[i] *= g;
      }
   }
}
