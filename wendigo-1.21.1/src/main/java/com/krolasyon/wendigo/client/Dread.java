package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.registry.ModSounds;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Dread {
   static float cold;
   static float near;
   static float hunt;
   static float shake;
   static float bank;
   static float feed;
   static float coldT;
   static float nearT;
   static float huntT;
   static float feedT;
   static int windT;
   static int beatT;
   static boolean inCold;
   static int hush;
   static int recoil;
   static float pressure;
   static WeakReference<ClientLevel> scene = new WeakReference<>(null);

   /** how far the senses can be trusted just now: they come and go, and now and then they lie */
   static float honest;
   static int falseAlarm;
   static int breathT;

   private Dread() {
   }

   static void jolt(float k) {
      if (Settings.cameraShake && k > 0.0F) {
         shake = Math.max(shake, Math.min(0.9F, k));
      }
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null && !mc.isPaused()) {
         if (scene.get() != mc.level) {
            scene = new WeakReference<>(mc.level);
            pressure = 0.0F;
            feed = 0.0F;
            shake = 0.0F;
            bank = 0.0F;
            hunt = 0.0F;
            near = 0.0F;
            cold = 0.0F;
            recoil = 0;
            hush = 0;
            windT = 0;
            beatT = 0;
            falseAlarm = 0;
            Presence.forget();
         }

         LocalPlayer p = mc.player;
         inCold = Senses.cold(mc.level, p.blockPosition());
         float night = Senses.night(mc.level) ? 1.0F : (mc.level.isRaining() ? 0.35F : 0.0F);
         coldT = inCold ? 0.45F + 0.55F * night : 0.0F;
         nearT = 0.0F;
         huntT = 0.0F;
         feedT = 0.0F;
         boolean scream = false;
         float waiting = 0.0F;
         boolean spring = false;

         for (WendigoEntity w : mc.level.getEntitiesOfClass(WendigoEntity.class, new AABB(p.blockPosition()).inflate(96.0))) {
            Presence.tick(w, mc.level, p);
            if (w.isAlive()) {
               double d = (double)w.distanceTo(p);
               if (w.state() == 17 || w.state() == 19 || w.state() == 18 || w.state() == 10 || w.state() == 20 || w.state() == 21 || w.state() == 25) {
                  waiting = Math.max(waiting, (float)Mth.clamp(1.1 - d / 42.0, 0.0, 1.0));
               }

               if (w.state() == 6 && d < 23.0) {
                  spring = true;
               }

               nearT = Math.max(nearT, (float)Mth.clamp(1.0 - (d - 12.0) / 80.0, 0.0, 1.0));
               if (w.state() == 6 || w.state() == 24) {
                  huntT = Math.max(huntT, (float)Mth.clamp(1.0 - (d - 4.0) / 40.0, 0.0, 1.0));
               }

               if (w.screaming() && d < 64.0) {
                  scream = true;
               }

               if (w.state() == 9 || w.state() == 14) {
                  feedT = Math.max(feedT, (float)Mth.clamp(1.0 - (d - 16.0) / 48.0, 0.0, 1.0));
               }
            }
         }

         // a warning that always came would be a radar
         long now = mc.level.getGameTime();
         double q = now / 700.0 + (p.getId() & 63);
         float trust = (float)Mth.clamp(0.5 + Math.sin(q * 1.7) * 0.5 + Math.sin(q * 0.61 + 2.0) * 0.45, 0.0, 1.0);
         honest = honest + (trust - honest) * 0.02F;
         waiting *= honest;
         nearT *= 0.35F + 0.65F * honest;
         if (falseAlarm > 0) {
            falseAlarm--;
            waiting = Math.max(waiting, 0.7F);
         } else if (night > 0.9F && nearT <= 0.0F && Settings.ambience && !Senses.indoors(mc.level, p.blockPosition()) && p.getRandom().nextInt(26000) == 0) {
            falseAlarm = 160 + p.getRandom().nextInt(200);
         }

         if (waiting > 0.27F) {
            hush = 40;
         } else if (hush > 0) {
            hush--;
         }

         if (spring && hush > 0 && recoil == 0) {
            recoil = 11;
            hush = 0;
            beatT = 0;
         }

         if (recoil > 0) {
            recoil--;
         }

         pressure = pressure + (waiting - pressure) * 0.052F;
         if (recoil > 0) {
            shake = Math.max(shake, (float)recoil * 0.052F);
         }

         feed = feed + (feedT - feed) * 0.01F;
         float bankT = inCold && !Senses.indoors(mc.level, p.blockPosition()) ? bank(mc.level.getGameTime()) : 0.0F;
         bank = bank + (bankT - bank) * 0.03F;
         cold = cold + (coldT - cold) * 0.01F;
         near = near + (nearT - near) * 0.02F;
         hunt = hunt + (huntT - hunt) * (huntT > hunt ? 0.08F : 0.02F);
         shake = scream && Settings.cameraShake ? Math.min(0.75F, shake + 0.09F) : shake * 0.86F;
         float dread = Math.max(Math.max(cold * 0.6F, bank * 0.7F), Math.max(near, Math.max(hunt, feed)));
         if (Settings.ambience && inCold && dread > 0.15F && !Senses.indoors(mc.level, p.blockPosition())) {
            int n = (int)(dread * 9.0F);
            RandomSource r = p.getRandom();

            for (int i = 0; i < n; i++) {
               double x = p.getX() + (r.nextDouble() - 0.5) * 24.0;
               double y = p.getY() + r.nextDouble() * 10.0 - 2.0;
               double z = p.getZ() + (r.nextDouble() - 0.5) * 24.0;
               mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.18 + r.nextDouble() * 0.1, -0.06, 0.05);
            }
         }

         if (Settings.coldBreath && inCold && !p.isSpectator() && !p.isUnderWater() && --breathT < 6) {
            // one's own breath, quicker when something is behind
            if (breathT <= 0) {
               breathT = 62 - (int)(30.0F * Math.max(hunt, pressure));
            }

            if (breathT < 6 && breathT % 2 == 0) {
               Vec3 look = p.getViewVector(1.0F);
               Presence.puff(p.getEyePosition().add(look.scale(0.55)).add(0.0, -0.26, 0.0), look.scale(0.03), 0.3F, 14, 0.36F, p.getRandom());
            }
         }

         if (Settings.ambience && hunt > 0.5F) {
            mc.getMusicManager().stopPlaying();
         }

         float wrong = Math.max(Math.max(near, hunt), Math.max(feed, bank * 0.7F));
         if (Settings.ambience && --windT <= 0 && inCold && wrong > 0.3F && !Senses.indoors(mc.level, p.blockPosition())) {
            windT = 900 + p.getRandom().nextInt(900);
            mc.level
               .playLocalSound(
                  p.getX(),
                  p.getY() + 1.0,
                  p.getZ(),
                  ModSounds.get("wind"),
                  SoundSource.AMBIENT,
                  0.15F + wrong * 0.25F,
                  0.9F + p.getRandom().nextFloat() * 0.15F,
                  false
               );
         }

         if (Settings.ambience && pressure > 0.42F && !spring && !p.isSpectator() && --beatT <= 0) {
            beatT = 40 + (int)((1.0F - pressure) * 18.0F);
            mc.level
               .playLocalSound(p.getX(), p.getY() + 1.0, p.getZ(), ModSounds.get("heartbeat"), SoundSource.PLAYERS, 0.14F + pressure * 0.18F, 0.71F, false);
         }

         if (Settings.ambience && hunt > 0.25F && --beatT <= 0) {
            beatT = (int)Mth.lerp(hunt, 24.0F, 9.0F);
            mc.level
               .playLocalSound(p.getX(), p.getY() + 1.0, p.getZ(), ModSounds.get("heartbeat"), SoundSource.PLAYERS, 0.4F + hunt * 0.6F, 1.0F, false);
         }
      }
   }

   static float bank(long t) {
      double x = (double)t / 1200.0;
      double n = Math.sin(x * 0.61 + 1.7) * 0.45 + Math.sin(x * 1.37 + 4.2) * 0.35 + Math.sin(x * 2.93 + 0.3) * 0.2;
      return (float)Mth.clamp((n - 0.42) / 0.25, 0.0, 1.0);
   }

   /** it closes in, and never so far that there is nothing left to see */
   public static float[] fog(float nearPlane, float farPlane) {
      if (!Settings.fog) {
         return null;
      }

      float d = Math.max(Math.max(cold * 0.75F, bank), Math.max(near, Math.max(hunt * 1.2F, feed)));
      if (d < 0.01F) {
         return null;
      } else {
         float far = Math.min(farPlane, Mth.lerp(bank, farPlane, 34.0F));
         far = Math.min(far, Mth.lerp(feed, farPlane, 32.0F));
         far = Math.min(far, Mth.lerp(cold * 0.75F, farPlane, 78.0F));
         far = Math.min(far, Mth.lerp(near, farPlane, 46.0F));
         far = Math.min(far, Mth.lerp(Math.min(1.0F, hunt * 1.2F), farPlane, 30.0F));
         float nr = Math.min(nearPlane, far * 0.05F);
         return new float[]{nr, far};
      }
   }

   public static float[] fogColor(float r, float g, float b) {
      if (!Settings.fog) {
         return null;
      }

      float d = Math.max(Math.max(cold * 0.75F, bank), Math.max(near, Math.max(hunt, feed)));
      if (d < 0.01F) {
         return null;
      } else {
         Minecraft mc = Minecraft.getInstance();
         float day = mc.level == null ? 0.0F : 1.0F - (Senses.night(mc.level) ? 1.0F : 0.0F) * 0.85F;
         float lum = Mth.lerp(day, 0.05F, 0.62F);
         float tr = lum * 0.92F;
         float tg = lum * 0.96F;
         float tb = lum * 1.03F;
         tr *= 1.0F - 0.35F * hunt - pressure * 0.14F;
         tb *= 1.0F - pressure * 0.15F;
         tr += (float)recoil * 0.004F;
         tg *= 1.0F - 0.3F * hunt;
         return new float[]{Mth.lerp(d, r, tr), Mth.lerp(d, g, tg), Mth.lerp(d, b, tb)};
      }
   }

   public static float[] shake(float pt) {
      if (shake < 0.01F) {
         return null;
      } else {
         long n = System.nanoTime();
         float k = shake * 1.6F * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
         return new float[]{(float)Math.sin((double)n * 4.1E-8) * k, (float)Math.sin((double)n * 3.3E-8) * k, (float)Math.sin((double)n * 5.7E-8) * k * 1.4F};
      }
   }
}
