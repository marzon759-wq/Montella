package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** What reflexes look like: the gap before the last blow, blades that turn each other aside, falling, and being up again before the dust. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
public final class DuelFX {
   private static final Minecraft MC = Minecraft.getInstance();
   private static final Map<Integer, Act> ACTS = new HashMap<>();

   /** a body doing something no move describes */
   private static final class Act {
      String clip, during;
      int what, t, life;
      Vec3 way = Vec3.ZERO;
   }

   /** the ring that closes on the moment */
   private static int cue = -1, cueLen;
   private static boolean falling, held;
   private static String word;
   private static int wordAt = -1, wordColor;

   private DuelFX() {}

   static void clear() {
      ACTS.clear();
      cue = wordAt = -1;
   }

   private static LivingEntity entity(int id) { return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity e ? e : null; }

   private static String moving(LivingEntity e) {
      if (e instanceof Rival r) return r.move();
      return e instanceof Player ? Client.moving(e.getId()) : "";
   }

   private static void act(LivingEntity e, String clip, int what, int life, Vec3 way) {
      if (e == null) return;
      Act a = new Act();
      a.clip = clip;
      a.what = what;
      a.life = life;
      a.way = way;
      ACTS.put(e.getId(), a);
   }

   private static void say(String key, int color) {
      word = key;
      wordAt = 0;
      wordColor = color;
   }

   static void receive(Saga.Gap g) {
      if (MC.level == null || MC.player == null) return;
      LivingEntity a = entity(g.actor()), v = entity(g.victim());
      boolean me = g.victim() == MC.player.getId() && Client.form(g.victim()) > 0, mine = g.actor() == MC.player.getId();
      if (v == null) return;
      Vec3 at = v.position(), way = a == null || a == v ? v.getLookAngle().scale(-1) : at.subtract(a.position());
      way = way.multiply(1, 0, 1);
      way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, v.getYRot()).scale(-1) : way.normalize();
      IchigoFX.Ink ink = CineFX.ink(form(v)), theirs = CineFX.ink(form(a));
      switch (g.what()) {
         case Saga.Gap.OPEN -> {
            if (me) {
               cue = 0;
               cueLen = g.ticks();
               falling = false;
               held = true;
            }
            if (a != null) glint(a, g.ticks(), theirs);
         }
         case Saga.Gap.BLADE -> {
            act(v, "c_deflect", g.what(), 13, way);
            act(a, "c_recoil", g.what(), 17, way);
            Vec3 q = g.at();
            CineFX.flash(q, 3.4F, IchigoFX.GOLD, 7);
            CineFX.flash(q, 2.0F, ink, 10);
            CineFX.sparks(q, 3.2F, IchigoFX.GOLD);
            CineFX.sparks(q, 1.8F, theirs);
            CineFX.shock(q, way, 5.5F, 13, 0xFFFFFF, ink.glow());
            CineFX.shock(at.add(0, 0.12, 0), new Vec3(0, 1, 0), 6.5F, 15, 0xFFFFFF, ink.glow());
            CineFX.cone(q, way.scale(-1).add(0, 0.25, 0), 3.2F, ink);
            star(q, 9);
            dust(at, 26, 0.36);
            Cinema.quake(near(q, 1.5F), 12);
            if (me) {
               cue = -1;
               say("duel.denji.deflected", 0xFFE9A8);
            }
            if (mine) say("duel.denji.broken", 0xFF6A5A);
         }
         case Saga.Gap.LEFT, Saga.Gap.RIGHT -> {
            Vec3 side = new Vec3(-way.z, 0, way.x).scale(g.what() == Saga.Gap.LEFT ? -1 : 1);
            act(v, "c_slip", g.what(), 11, side);
            Vec3 old = g.at().add(0, 1, 0);
            // the air he pushed off from is still standing there
            CineFX.ghost(v, List.of(g.at(), g.at().add(side.scale(1.1)), g.at().add(side.scale(2.2))), 13, ink.glow(), 0.6F);
            for (int i = 0; i < 3; i++) CineFX.shock(old.add(side.scale(i * 0.9)), side, 2.6F - i * 0.5F, 9 + i * 3, 0xFFFFFF, ink.edge());
            CineFX.cone(old, side.scale(-1), 3.0F, IchigoFX.GOLD);
            for (int i = 0; i < CineFX.amount(26); i++) {
               Vec3 q = old.add(CineFX.ball().scale(0.8)).add(side.scale(CineFX.R.nextDouble() * 2.6));
               CineFX.spark(q, side.scale(0.5), 0.05F, 11, 9, i % 3 == 0 ? ink.glow() : 0xFFFFFF, 0);
            }
            dust(g.at(), 30, 0.42);
            Cinema.quake(near(old, 0.9F), 8);
            if (me) {
               cue = -1;
               say("duel.denji.slipped", 0xBFF4FF);
            }
            if (mine) say("duel.denji.missed", 0xFF6A5A);
         }
         case Saga.Gap.THROWN -> {
            act(v, "c_flail", g.what(), g.ticks(), way);
            CineFX.shock(at.add(0, 1, 0), way, 3.4F, 10, 0xFFFFFF, theirs.glow());
            CineFX.cone(at.add(0, 1, 0), way, 2.6F, theirs);
            if (me) {
               cue = 0;
               cueLen = 60;
               falling = true;
               held = false;
            }
         }
         case Saga.Gap.DOWN -> {
            act(v, "c_lie", g.what(), g.ticks(), way);
            dust(at, 20, 0.26);
            CineFX.shock(at.add(0, 0.1, 0), new Vec3(0, 1, 0), 2.6F, 9, 0xFFFFFF, 0xCFC6B6);
            if (me) {
               cue = 0;
               cueLen = g.ticks();
               falling = held = false;
            }
         }
         case Saga.Gap.ROLL -> {
            act(v, "c_roll", g.what(), 9, way);
            dust(at, 22, 0.34);
            CineFX.ghost(v, null, 10, ink.glow(), 0.6F);
            CineFX.shock(at.add(0, 0.4, 0), new Vec3(0, 1, 0), 3.2F, 9, 0xFFFFFF, ink.edge());
            if (me) {
               cue = -1;
               say("duel.denji.up", 0xBFF4FF);
            }
         }
         default -> {}
      }
   }

   private static int form(LivingEntity e) {
      if (e instanceof Rival r) return r.form();
      return e == null ? 1 : Math.max(1, Client.form(e.getId()));
   }

   private static float near(Vec3 at, float power) { return power * (float)Mth.clamp(1.2 - Math.sqrt(MC.player.position().distanceToSqr(at)) / 24, 0, 1); }

   private static void dust(Vec3 at, int n, double speed) {
      BlockState s = CineFX.ground(at);
      int c = s == null ? 0xD8D2C4 : CineFX.dust(s, at);
      for (int i = 0; i < CineFX.amount(n); i++) {
         double an = i * 2.399;
         CineFX.puff(at.add(Math.cos(an) * 0.4, 0.15, Math.sin(an) * 0.4), new Vec3(Math.cos(an) * speed, 0.03 + 0.05 * CineFX.R.nextDouble(), Math.sin(an) * speed), 0.5F, 0.07F, 20 + CineFX.R.nextInt(12), c, 0.55F);
      }
   }

   /** four long points of light where steel met steel */
   private static void star(Vec3 at, int life) {
      CineFX.add(life, (b, t) -> {
         float k = t / life, a = 1 - k * k;
         for (int i = 0; i < 4; i++) {
            double an = 0.35 + i * Math.PI / 2;
            double far = (i % 2 == 0 ? 4.6 : 2.6) * IchigoFX.ease(Math.min(1, t / 3));
            Vec3 d = new Vec3(b.right.x * Math.cos(an) + b.up.x * Math.sin(an), b.right.y * Math.cos(an) + b.up.y * Math.sin(an), b.right.z * Math.cos(an) + b.up.z * Math.sin(an)).scale(far);
            b.ribbon(CineFX.STREAK, at, at.add(d), 0.24F * (1 - k), 0.01F, 0xFFFFFF, a, 0);
         }
         b.board(CineFX.FLARE, at, 2.4F * (1 - k * 0.5F), t * 0.05F, 0xFFF3C8, a);
      });
   }

   /** the opening, for whoever is looking: his weapon catches the light, and the air draws in around him */
   private static void glint(LivingEntity a, int life, IchigoFX.Ink ink) {
      CineFX.add(life, (b, t) -> {
         Vec3 q = a.getPosition(b.partial).add(0, a.getBbHeight() * 0.72, 0);
         float k = Mth.clamp(t / life, 0, 1), in = Mth.clamp(t / 2, 0, 1);
         b.board(CineFX.FLARE, q, (0.7F + 1.6F * (1 - k)) * in, 0.4F + t * 0.03F, 0xFFFFFF, 0.95F);
         b.board(CineFX.GLOW, q, 1.3F, 0, ink.glow(), 0.5F * in);
         b.board(CineFX.RING, q, 0.5F + 2.6F * (1 - k), 0, ink.edge(), 0.9F * in);
      });
   }

   // ------------------------------------------------------------------ bodies
   private static Act of(LivingEntity e) { return ACTS.isEmpty() ? null : ACTS.get(e.getId()); }

   static String clip(LivingEntity e) {
      Act a = of(e);
      return a == null ? null : a.clip;
   }

   static float age(LivingEntity e, float partial) {
      Act a = of(e);
      if (a == null) return 0;
      float t = Math.max(0, a.t - 1 + partial);
      return a.what == Saga.Gap.THROWN || a.what == Saga.Gap.DOWN ? t % 19.9F : t;
   }

   static void pose(LivingEntity e, PoseStack s, float partial) {
      Act a = of(e);
      if (a == null) return;
      float t = Math.max(0, a.t - 1 + partial), x, low = 0, h = e.getBbHeight() * 0.5F;
      float turn = 180 - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
      switch (a.what) {
         case Saga.Gap.THROWN -> x = Mth.lerp(Mth.clamp(t / 5, 0, 1), 0, 66);
         case Saga.Gap.DOWN -> {
            float up = Mth.clamp((a.life - t) / 4, 0, 1);
            x = 88 * up;
            low = (h - e.getBbWidth() * 0.35F) * up;
         }
         case Saga.Gap.ROLL -> {
            float k = Mth.clamp(t / 7, 0, 1);
            x = -360 * k;
            low = 0.42F * Mth.sin(k * Mth.PI);
         }
         default -> { return; }
      }
      s.translate(0, h - low, 0);
      s.mulPose(Axis.YP.rotationDegrees(turn));
      s.mulPose(Axis.XP.rotationDegrees(x));
      s.mulPose(Axis.YP.rotationDegrees(-turn));
      s.translate(0, -h, 0);
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent e) {
      if (e.phase != TickEvent.Phase.END || MC.isPaused()) return;
      if (MC.level == null || MC.player == null) {
         clear();
         return;
      }
      if (wordAt >= 0 && ++wordAt > 24) wordAt = -1;
      if (cue >= 0 && (++cue >= cueLen || held && Cinema.mine() == null)) cue = -1;
      ACTS.entrySet().removeIf(x -> {
         LivingEntity b = entity(x.getKey());
         Act a = x.getValue();
         if (b == null || !b.isAlive() || ++a.t >= a.life || a.t > 1 && Cinema.stars(b)) return true;
         String now = moving(b);
         // whatever he starts next is more important
         if (a.t == 3) a.during = now;
         if (a.t > 3 && !now.isEmpty() && !now.equals(a.during)) return true;
         if (a.what == Saga.Gap.THROWN) {
            if (a.t > 4 && b.onGround()) return true;
            Vec3 m = new Vec3(b.getX() - b.xo, b.getY() - b.yo, b.getZ() - b.zo), q = b.position().add(0, 0.9, 0);
            if (m.length() > 0.25) {
               if (a.t % 3 == 0) CineFX.shock(q, m, 1.5F, 7, 0xFFFFFF, 0xDDE6EE);
               for (int i = 0; i < CineFX.amount(3); i++) CineFX.puff(q.add(CineFX.ball().scale(0.4)), m.scale(0.1), 0.35F, 0.05F, 16, 0xE8E4DC, 0.45F);
            }
         }
         return false;
      });
   }

   // ------------------------------------------------------------------ over the picture
   @SubscribeEvent
   public static void paint(RenderGuiEvent.Post e) {
      if (MC.player == null || MC.options.hideGui || cue < 0 && wordAt < 0) return;
      GuiGraphics g = e.getGuiGraphics();
      int w = g.guiWidth(), h = g.guiHeight();
      float partial = e.getPartialTick();
      Font f = MC.font;
      if (cue >= 0) {
         boolean scene = held;
         String guard = Client.name(Denji.Key.GUARD), dodge = Client.name(Denji.Key.DODGE);
         Component line = scene
            ? Component.literal("[" + guard + "] ").append(Component.translatable("duel.denji.deflect")).append("   [" + dodge + "] ").append(Component.translatable("duel.denji.slip"))
            : Component.literal("[" + dodge + "] ").append(Component.translatable(falling ? "duel.denji.land" : "duel.denji.rise"));
         int y = Math.round(h * 0.7F), cx = w / 2, half = f.width(line) / 2 + 8;
         float left = 1 - (cue + partial) / cueLen;
         int color = scene ? 0xFFFFE08A : falling ? 0xFFB8C4CC : 0xFFBFF4FF;
         g.fill(cx - half, y - 5, cx + half, y + 13, 0xA00A0B10);
         g.drawString(f, line, cx - half + 8, y, color, true);
         if (!falling) {
            int bar = Math.round((half - 1) * Mth.clamp(left, 0, 1));
            g.fill(cx - bar, y + 14, cx + bar, y + 16, color);
         }
      }
      if (wordAt >= 0) {
         String s = Component.translatable(word).getString();
         float t = wordAt + partial, in = IchigoFX.ease(Math.min(1, t / 4)), out = Mth.clamp((24 - t) / 7, 0, 1);
         int a = (int)(255 * out);
         if (a < 8) return;
         float scale = 1.9F + 1.2F * (1 - in);
         PoseStack m = g.pose();
         m.pushPose();
         m.translate(w / 2F, h * 0.27F, 0);
         m.scale(scale, scale, 1);
         g.drawString(f, s, -f.width(s) / 2, 0, a << 24 | wordColor, true);
         m.popPose();
      }
   }
}
