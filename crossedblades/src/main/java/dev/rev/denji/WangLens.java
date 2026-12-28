package dev.rev.denji;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * What his strength does to seeing itself: air that is pushed aside, space that breaks, time without colour, the one frame of ink when a blow lands.
 * The finished picture is copied once and drawn again through one small shader, and only while there is something to bend.
 */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
final class WangLens {
   private static final Minecraft MC = Minecraft.getInstance();
   private static ShaderInstance shader;
   private static RenderTarget copy;
   private static boolean broken;

   private WangLens() {}

   @EventBusSubscriber(modid = "denji", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
   static final class Loader {
      @SubscribeEvent
      public static void shaders(RegisterShadersEvent e) {
         try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation("denji", "wang_lens"), DefaultVertexFormat.POSITION), s -> { shader = s; broken = false; });
         } catch (Exception x) {
            // a graphics driver that will not have it loses the bending of the air, nothing else
            broken = true;
         }
      }
   }

   private static final class Wave { Vec3 at; float far, power; int age, life; }
   private static final class Jolt { Vec3 at; float power; int age; }
   private static final List<Wave> waves = new ArrayList<>();
   private static final List<Jolt> jolts = new ArrayList<>();
   private static final float[] now = new float[6], old = new float[6], goal = new float[6];
   private static final int[] hold = new int[6];
   private static final int GRAY = 0, INK = 1, BREAK = 2, RIM = 3, TINT = 4, LINES = 5;
   private static int tint = 0xFFFFFF, lastInk = -100, clock;
   private static Vec3 heart = Vec3.ZERO;

   static void clear() {
      waves.clear();
      jolts.clear();
      java.util.Arrays.fill(goal, 0);
      java.util.Arrays.fill(hold, 0);
   }

   private static double far(Vec3 at) { return MC.gameRenderer.getMainCamera().getPosition().distanceTo(at); }

   /** the air runs outwards from a place; far in blocks */
   static void ripple(Vec3 at, float far, float power, int life) {
      if (far(at) > 90 || waves.size() > 24) return;
      Wave w = new Wave();
      w.at = at; w.far = far; w.power = power; w.life = life;
      waves.add(w);
   }
   /** a place that swallows the light round it */
   static void hole(Vec3 at, float size, int life) { ripple(at, size, -1, life); }

   private static void set(int i, float how, int ticks) { if (how >= goal[i] || hold[i] <= 2) goal[i] = how; hold[i] = Math.max(hold[i], ticks); }
   static void gray(float how, int ticks) { set(GRAY, how, ticks); }
   static void thaw() { hold[GRAY] = 0; hold[BREAK] = 0; }
   static void shatter(Vec3 at, float how, int ticks) { heart = at; set(BREAK, how, ticks); }
   static void rim(float how, int ticks) { set(RIM, how, ticks); }
   static void tint(int color, float how, int ticks) { tint = color; set(TINT, how, ticks); }
   static void lines(Vec3 at, float how, int ticks) { if (far(at) < 40) { heart = at; set(LINES, how, ticks); } }
   /** the frame of ink: two ticks, never twice in a row, and not at all for those who have turned effects down */
   static void ink(Vec3 at, int color, int ticks) {
      if (garou() && !GarouTune.flash()) return;
      if (far(at) > 30 || clock - lastInk < 14 || MC.options.screenEffectScale().get() < 0.5) return;
      lastInk = clock;
      if (hold[TINT] <= 0) tint = color;
      heart = at;
      now[INK] = old[INK] = 1;
      set(INK, 1, ticks);
      set(LINES, 0.85F, ticks + 2);
   }
   /** his own switches, while he is Garou */
   private static boolean garou() { Client.View v = Client.local(); return v != null && Garou.is(v.form()); }
   static void jolt(Vec3 at, float power) {
      if (garou() && !GarouTune.shake()) return;
      if (far(at) > 60) return;
      Jolt j = new Jolt();
      j.at = at; j.power = power;
      jolts.add(j);
      if (jolts.size() > 8) jolts.remove(0);
   }

   /** he leans into what he slips past */
   static float lean(Denji.Move m, float t) {
      if (!m.dodge() || t > 10) return 0;
      float d = m == Denji.Move.DODGE_LEFT ? -1 : m == Denji.Move.DODGE_RIGHT ? 1 : 0;
      return d * 2.4F * Mth.sin(t * 0.314159F) * MC.options.screenEffectScale().get().floatValue();
   }

   private static double wave(float t, float from, float to) { return t <= from || t >= to ? 0 : Math.sin((t - from) / (to - from) * Math.PI); }
   /** how far the picture opens or closes, in hundredths */
   static double reach(Client.View v, float t) {
      Denji.Move m = v.packet().move();
      int f = v.form();
      if (Garou.is(f) || m == Denji.Move.SHIFT && Garou.is(v.packet().target())) return hunter(v, m, f, t);
      switch (m) {
         case SHIFT -> { int to = Wang.is(v.packet().target()) ? v.packet().target() : f, at = Wang.REVEAL[to - 63]; return -9 * Math.pow(Math.min(1, t / at), 1.6) * (t < at ? 1 : 0) + 11 * Math.exp(-Math.max(0, t - at) * 0.28) * (t >= at ? 1 : 0); }
         case EXECUTION -> { double q = 0; for (int b : Wang.BEATS[f - 63]) q += -4 * wave(t, b - 7, b) + (t >= b ? 6 * Math.exp(-(t - b) * 0.4) : 0); return Mth.clamp(q, -8, 10) + 3 * Math.min(1, t / 6) * Mth.clamp((Wang.FINISH[f - 63] - t) / 8, 0, 1); }
         case DASH -> { return f == 67 ? 9 * Math.min(1, t / 6) * Mth.clamp((40 - t) / 6, 0, 1) : 7 * wave(t, 0, 13); }
         case ULTIMATE -> { return -6 * wave(t, 0, 14) + 6 * wave(t, 12, 24); }
         case SMASH -> { return -4 * wave(t, 0, 13) + 5 * wave(t, 12, 20); }
         case SIGNATURE -> { return f == 63 ? -5 * wave(t, 6, 21) + 7 * wave(t, 20, 28) : 3 * wave(t, 4, 20); }
         case SLASH5, COUNTER, LUNGE -> { return -2 * wave(t, 0, 8) + 4 * wave(t, 6, 14); }
         default -> { return m.dodge() ? 4 * wave(t, 0, 10) : 0; }
      }
   }

   private static double hunter(Client.View v, Denji.Move m, int f, float t) {
      if (!GarouTune.shake()) return 0;
      int i = Math.max(0, f - 90);
      if (m == Denji.Move.SHIFT) { int to = Garou.is(v.packet().target()) ? v.packet().target() - 90 : i, at = GarouArt.REVEAL[to]; return t < at ? -(5 + 0.8 * to) * Math.pow(t / at, 1.7) : (7 + to) * Math.exp(-(t - at) * 0.26); }
      if (m == Denji.Move.EXECUTION) {
         double q = 0;
         int[] b = GarouArt.BEATS[i];
         for (int k = 0; k < b.length; k++) { boolean last = k == b.length - 1; double w = last ? 1 : k > 0 && b[k] - b[k - 1] < 5 ? 0.35 : 0.6; q += w * (-4 * wave(t, b[k] - 6, b[k]) + (t >= b[k] ? 6 * Math.exp(-(t - b[k]) * 0.45) : 0)); }
         if (f == 97) q += -7 * wave(t, 76, 98) + 10 * wave(t, 97, 114);
         return Mth.clamp(q, -8, 10) + 3 * Math.min(1, t / 6) * Mth.clamp((GarouArt.FINISH[i] - t) / 8, 0, 1);
      }
      if (m.dodge()) return 4 * wave(t, 0, 10);
      double heavy = f == 95 ? 1.6 : 1;
      switch (m) {
         case DASH -> { return (f == 96 ? 10 : 7) * wave(t, 0, 13); }
         case ULTIMATE -> { return f == 97 ? -8 * wave(t, 2, 22) + 10 * wave(t, 21, 38) : -3 * wave(t, 0, 10) + 7 * wave(t, GarouArt.ULTIMATE[i][GarouArt.ULTIMATE[i].length - 1] - 1, GarouArt.ULTIMATE[i][GarouArt.ULTIMATE[i].length - 1] + 9); }
         case SMASH -> { return heavy * (-4 * wave(t, 0, 13) + 5 * wave(t, 12, 20)); }
         case SIGNATURE, BURST -> { return 3 * wave(t, 4, 20); }
         case SLASH5, COUNTER, LUNGE, WAVE -> { return heavy * (-2 * wave(t, 0, 8) + 4 * wave(t, 6, 15)); }
         default -> { return 0; }
      }
   }

   static void tick() {
      clock++;
      waves.removeIf(w -> ++w.age >= w.life);
      jolts.removeIf(j -> ++j.age > 14);
      for (int i = 0; i < now.length; i++) {
         old[i] = now[i];
         if (hold[i] > 0) hold[i]--;
         else goal[i] = 0;
         now[i] += (goal[i] - now[i]) * (i == INK ? 1 : i == BREAK ? 0.55F : 0.3F);
         if (now[i] < 0.004F) now[i] = 0;
      }
   }

   @SubscribeEvent(priority = EventPriority.LOW)
   public static void camera(ViewportEvent.ComputeCameraAngles e) {
      if (jolts.isEmpty() || MC.isPaused() || Cinema.filming()) return;
      float p = (float)e.getPartialTick(), x = 0, y = 0, k = MC.options.screenEffectScale().get().floatValue();
      for (Jolt j : jolts) {
         float t = j.age + p, a = j.power * (float)Math.exp(-t * 0.33F) * (float)Mth.clamp(1.25 - far(j.at) / 48, 0, 1);
         x += Mth.sin(t * 2.6F + 0.9F) * a;
         y += Mth.sin(t * 3.3F) * a;
      }
      x = Mth.clamp(x, -4, 4) * k;
      y = Mth.clamp(y, -3, 3) * k;
      e.setRoll(e.getRoll() + x);
      e.setPitch(e.getPitch() + y * 0.6F);
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void stage(RenderLevelStageEvent e) {
      if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shader == null || broken || MC.level == null) return;
      boolean any = !waves.isEmpty();
      for (int i = 0; i < now.length; i++) any |= now[i] > 0 || old[i] > 0;
      float scale = MC.options.screenEffectScale().get().floatValue();
      if (!any || scale < 0.05F) return;
      try {
         draw(e, scale);
      } catch (RuntimeException x) {
         broken = true;
         com.mojang.logging.LogUtils.getLogger().warn("denji: the lens is off", x);
      }
   }

   private static void draw(RenderLevelStageEvent e, float scale) {
      RenderTarget main = MC.getMainRenderTarget();
      if (copy == null) copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
      else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
      float p = e.getPartialTick();
      Matrix4f all = new Matrix4f(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose());
      Vec3 eye = e.getCamera().getPosition();
      float[][] r = new float[4][4];
      List<Wave> best = new ArrayList<>(waves);
      best.sort(java.util.Comparator.comparingDouble(w -> -Math.abs(w.power) * (1 - w.age / (float)w.life)));
      int n = 0;
      for (Wave w : best) {
         if (n >= 4) break;
         Vector4f c = all.transform(new Vector4f((float)(w.at.x - eye.x), (float)(w.at.y - eye.y), (float)(w.at.z - eye.z), 1));
         if (c.w < 0.4F) continue;
         // half the height of the picture is this many blocks at that distance
         float block = e.getProjectionMatrix().m11() * 0.5F / c.w, k = (w.age + p) / w.life;
         if (w.power > 0) {
            float run = (float)(1 - Math.pow(1 - k, 2.2));
            r[n][2] = Math.min(1.6F, w.far * run * block);
            r[n][3] = Math.min(0.075F, w.power * 0.045F * Math.min(1.5F, w.far * block * 2)) * (1 - k) * scale;
         } else {
            float in = Math.min(1, Math.min((w.age + p) / 5, (w.life - w.age - p) / 4));
            r[n][2] = Math.min(0.5F, w.far * block) * Math.max(0, in);
            r[n][3] = -0.42F * Math.max(0, in) * scale;
         }
         if (r[n][3] == 0) continue;
         r[n][0] = c.x / c.w * 0.5F + 0.5F;
         r[n][1] = c.y / c.w * 0.5F + 0.5F;
         n++;
      }
      float hx = 0.5F, hy = 0.5F;
      Vector4f h = all.transform(new Vector4f((float)(heart.x - eye.x), (float)(heart.y - eye.y), (float)(heart.z - eye.z), 1));
      if (h.w > 0.4F) { hx = Mth.clamp(h.x / h.w * 0.5F + 0.5F, -0.2F, 1.2F); hy = Mth.clamp(h.y / h.w * 0.5F + 0.5F, -0.2F, 1.2F); }

      GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
      GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
      GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
      main.bindWrite(true);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableBlend();
      RenderSystem.disableCull();
      shader.setSampler("Scene", copy.getColorTextureId());
      shader.safeGetUniform("Aspect").set(main.width / (float)main.height);
      shader.safeGetUniform("Clock").set((clock % 4096) + p);
      for (int i = 0; i < 4; i++) shader.safeGetUniform("Ripple" + i).set(r[i][0], r[i][1], r[i][2], r[i][3]);
      shader.safeGetUniform("Grade").set(v(GRAY, p) * scale, v(INK, p), v(BREAK, p) * scale, v(RIM, p) * scale);
      shader.safeGetUniform("Tint").set((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, v(TINT, p) * scale);
      shader.safeGetUniform("Heart").set(hx, hy, v(LINES, p) * scale, 0.95F);
      RenderSystem.setShader(() -> shader);
      BufferBuilder q = Tesselator.getInstance().getBuilder();
      q.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
      q.vertex(-1, -1, 0).endVertex();
      q.vertex(1, -1, 0).endVertex();
      q.vertex(1, 1, 0).endVertex();
      q.vertex(-1, 1, 0).endVertex();
      BufferUploader.drawWithShader(q.end());
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.defaultBlendFunc();
   }

   private static float v(int i, float p) { return Mth.clamp(Mth.lerp(p, old[i], now[i]), 0, 1); }
}
