package dev.rev.denji;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.FileWriter;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.function.LongSupplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Development only: films the game frame by frame. While it rolls, the clock of client and server moves one frame per picture, however slow the computer is. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
final class StageReel {
   static final int FPS = 30;
   private static final Minecraft MC = Minecraft.getInstance();
   private static final LongSupplier REAL = System::nanoTime;
   private static volatile boolean rolling;
   private static volatile long frozen;
   private static long skew;
   private static int frame, ticks0;
   static int chase = -1;
   /** the pursuit of this fight has been filmed; the clip ends a moment later */
   static boolean chased;
   private static int tail;
   private static Process pipe;
   private static OutputStream out;
   private static FileWriter log;
   private static byte[] row;

   private StageReel() {}

   static void start(String name) {
      try {
         File d = new File(MC.gameDirectory, "reel");
         d.mkdirs();
         int w = MC.getMainRenderTarget().width, h = MC.getMainRenderTarget().height;
         pipe = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra", "-s", w + "x" + h, "-r", "" + FPS, "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-pix_fmt", "yuv420p", name + ".mp4")
            .directory(d).redirectErrorStream(true).redirectOutput(new File(d, name + ".log")).start();
         out = pipe.getOutputStream();
         log = new FileWriter(new File(d, name + ".snd"));
         row = new byte[w * h * 4];
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
      frame = 0;
      ticks0 = MC.getSingleplayerServer().getTickCount();
      frozen = REAL.getAsLong() - skew;
      Util.timeSource = () -> frozen;
      rolling = true;
   }

   static int at() { return frame; }

   static void stop() {
      if (!rolling) return;
      rolling = false;
      skew = REAL.getAsLong() - frozen;
      long s = skew;
      Util.timeSource = () -> REAL.getAsLong() - s;
      try {
         out.close();
         log.close();
         pipe.waitFor();
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
      Stage.log("reel " + frame + " frames");
   }

   @SubscribeEvent
   public static void frame(TickEvent.RenderTickEvent e) {
      if (!rolling || MC.level == null) return;
      if (e.phase == TickEvent.Phase.START) {
         MC.getToasts().clear();
         Entity foe = chase < 0 ? null : MC.level.getEntity(chase);
         if (foe != null && MC.player != null && Cinema.mine() == null) {
            // the player turns to the foe the way a hand on a mouse would
            Vec3 to = foe.position().add(0, foe.getBbHeight() * 0.62, 0).subtract(MC.player.getEyePosition());
            float yaw = (float)Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float)-Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
            MC.player.setYRot(MC.player.getYRot() + Mth.wrapDegrees(yaw - MC.player.getYRot()) * 0.16F);
            MC.player.setXRot(Mth.clamp(Mth.lerp(0.16F, MC.player.getXRot(), pitch), -40, 40));
         }
         return;
      }
      try (NativeImage i = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
         ByteBuffer.wrap(row).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(i.makePixelArray());
         out.write(row);
      } catch (Exception x) {
         Stage.log("reel " + x);
      }
      frame++;
      if (chased && Cinema.mine() == null && ++tail > 24) { tail = 0; chased = false; chase = -1; stop(); return; }
      frozen += 1_000_000_000L / FPS;
      // the server keeps up with the picture
      int due = ticks0 + (int)(frame * 20L / FPS) - 1;
      for (int n = 0; n < 1500 && MC.getSingleplayerServer().getTickCount() < due; n++) {
         try {
            Thread.sleep(1);
         } catch (InterruptedException x) {
            return;
         }
      }
   }

   @SubscribeEvent
   public static void heard(PlaySoundSourceEvent e) {
      if (!rolling) return;
      SoundInstance s = e.getSound();
      try {
         var path = s.getSound().getPath();
         File f = new File(MC.gameDirectory, "reel/snd/" + path.getNamespace() + "_" + path.getPath().replace('/', '_'));
         synchronized (StageReel.class) {
            if (!f.exists()) {
               f.getParentFile().mkdirs();
               try (var in = MC.getResourceManager().open(path)) { Files.copy(in, f.toPath()); }
            }
            var cam = MC.gameRenderer.getMainCamera();
            Vec3 to = new Vec3(s.getX(), s.getY(), s.getZ()).subtract(cam.getPosition());
            double far = s.isRelative() || s.getAttenuation() == SoundInstance.Attenuation.NONE ? 0 : to.length();
            double reach = Math.max(1, s.getVolume()) * s.getSound().getAttenuationDistance();
            double gain = Math.min(1, s.getVolume()) * Math.max(0, 1 - far / reach);
            double pan = far < 0.5 ? 0 : -new Vec3(cam.getLeftVector()).dot(to.normalize());
            log.write(frame + " " + f.getName() + " " + gain + " " + Mth.clamp(s.getPitch(), 0.5F, 2F) + " " + pan + " " + s.isLooping() + "\n");
         }
      } catch (Exception x) {
         Stage.log("heard " + x);
      }
   }
}
