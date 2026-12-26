package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * What an ordinary blow looks like, for every form its own: the wind of a kick, a crescent of reiatsu, six black bars spinning, a chain of blood.
 * The body's timetable comes from {@link Blows}; this class only paints, the server has already decided who is hurt.
 */
final class Strike {
   private static final Minecraft MC = Minecraft.getInstance();
   private static final Vec3 UP = new Vec3(0, 1, 0);
   private static final Map<LivingEntity, Last> LAST = new WeakHashMap<>();

   private Strike() {}

   /** a crescent's four coats of paint; `dark` means the body is drawn solid and the light only runs round its edge */
   private record Paint(int glow, int body, int inner, int core, boolean dark) {}

   private static final Paint BLUE = new Paint(0x2E8BFF, 0x4FA8FF, 0xBDE6FF, 0xFFFFFF, false);
   private static final Paint PALE = new Paint(0x8FB8FF, 0xBFD8FF, 0xEAF4FF, 0xFFFFFF, false);
   private static final Paint BLACK = new Paint(0xFF1626, 0x050204, 0x050204, 0xFF3A40, true);
   private static final Paint HOLLOW = new Paint(0xFF2A10, 0x120204, 0x3A0408, 0xFFDEDA, true);
   private static final Paint CRIMSON = new Paint(0xFF1020, 0xD00A1A, 0xFF7A70, 0xFFFFFF, false);
   private static final Paint HORIZON = new Paint(0xB8D8FF, 0xE6F2FF, 0xFFFFFF, 0xFFFFFF, false);
   private static final Paint VOID = new Paint(0x3A2C5C, 0x000000, 0x000000, 0x000000, true);
   private static final Paint BAR = new Paint(0xE8142C, 0x060304, 0x060304, 0xE8142C, true);
   private static final Paint GOLD = new Paint(0x7FC4FF, 0xBFE2FF, 0xEAF6FF, 0xFFFFFF, false);
   private static final Paint INKBLUE = new Paint(0x2F7BFF, 0x04060C, 0x04060C, 0x7FC0FF, true);
   private static final Paint BONE = new Paint(0xFF3324, 0xFFF1E6, 0xFFFFFF, 0xFFFFFF, false);
   private static final Paint MOON = new Paint(0xFFFFFF, 0x000000, 0x000000, 0xFFFFFF, true);
   private static final Paint VIOLET = new Paint(0x8A3BFF, 0xA765FF, 0xE3CCFF, 0xFFFFFF, false);
   private static final Paint WIND = new Paint(0xBFC8D0, 0xE8EEF2, 0xFFFFFF, 0xFFFFFF, false);
   private static final Paint GORE = new Paint(0xE01808, 0x8E0A08, 0xC4140C, 0xFFE9E2, false);
   static final IchigoFX.Ink GRANREY = new IchigoFX.Ink(0x1A0430, 0x5A14A8, 0xA02CFF, 0xF0DCFF, 0x9A3CFF);
   private static final IchigoFX.Ink ASH = new IchigoFX.Ink(0x24202A, 0x5A5262, 0xB9AFC4, 0xFFFFFF, 0xD8C8F0);

   private static final class Last { String move = ""; int tick = -1; long born; }

   /** he who strikes, and the directions as he sees them */
   static final class S {
      LivingEntity e; int f; IchigoFX.Ink ink; Vec3 at, look, way, side; boolean own; int aim;
      Vec3 p(double fwd, double up, double right) { return at.add(way.scale(fwd)).add(0, up, 0).add(side.scale(right)); }
      Vec3 eye() { return at.add(0, e.getBbHeight() * 0.72, 0); }
      Vec3 end(double range) {
         Vec3 a = e.getEyePosition().add(0, -0.25, 0), z = a.add(look.scale(range));
         return e.level().clip(new ClipContext(a, z, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation();
      }
      /** the one he is after: the server's word if there is one, else whoever stands in front of him */
      LivingEntity prey(double range) {
         if (e.level().getEntity(aim) instanceof LivingEntity l && l != e && l.isAlive() && l.distanceToSqr(e) < 400) return l;
         LivingEntity best = null;
         double least = 0;
         for (LivingEntity l : around(range)) {
            Vec3 d = l.position().subtract(at);
            double k = d.normalize().dot(way) / (1 + d.length() * 0.2);
            if (k > least) { least = k; best = l; }
         }
         return best;
      }
      List<LivingEntity> around(double range) { return e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(range), l -> l != e && l.isAlive() && !l.isSpectator() && l.distanceToSqr(e) < range * range); }
      Vec3 there(double range, double miss) { LivingEntity l = prey(range); return l == null ? p(miss, 0, 0) : l.position(); }
   }

   // ------------------------------------------------------------------ the clockwork
   static void clear() { LAST.clear(); LuffyFX.clear(); }

   /** the moves whose old drawing this class took over */
   static boolean replaces(String move) {
      return move.startsWith("slash") || switch (move) {
         case "counter", "smash", "punch", "hook", "cyclone", "dive", "rip", "dash", "lunge", "flurry", "wave", "cross", "cero", "burst", "signature", "ultimate", "grip" -> true;
         default -> false;
      };
   }

   static boolean paints(int form) { return Sung.rig(form) || Jin.is(form) || form >= 1 && form <= 3 || form >= 11 && form <= 24 || Nine.is(form) || Luffy.is(form); }

   static void watch(LivingEntity e, int form, String move, float age, int target) {
      if (e == null || !paints(form) || e.isInvisible() || Cinema.stars(e) || MC.player == null || e.distanceToSqr(MC.player) > 6400) return;
      Last l = LAST.computeIfAbsent(e, k -> new Last());
      int t = Mth.floor(age + 0.01F);
      long born = MC.level.getGameTime() - t;
      if (move.isEmpty()) { l.move = ""; l.tick = -1; return; }
      if (!move.equals(l.move) || t < l.tick - 1 || Math.abs(born - l.born) > 6) { l.move = move; l.tick = Math.max(-1, t - 2); l.born = born; }
      if (t <= l.tick) return;
      S s = new S();
      s.e = e;
      s.f = form;
      s.ink = CineFX.ink(form);
      s.at = e.position();
      s.look = e.getViewVector(1);
      s.way = Vec3.directionFromRotation(0, e.getViewYRot(1));
      s.side = new Vec3(-s.way.z, 0, s.way.x);
      s.own = e == MC.getCameraEntity() && MC.options.getCameraType().isFirstPerson();
      s.aim = target;
      for (int i = l.tick + 1; i <= t; i++) at(s, move, i);
      l.tick = t;
   }

   /** what every special move does to the air and the ground around it, whoever makes it */
   private static void force(S s, String m, int t) {
      boolean leap = switch (m) { case "dash", "lunge", "dive", "plunge", "rev_rush", "flurry" -> true; default -> false; };
      boolean cast = switch (m) { case "wave", "cross", "cero", "burst", "signature", "ultimate", "grip", "hook" -> true; default -> false; };
      if (!leap && !cast && !m.equals("counter")) return;
      Vec3 mid = s.p(0, 1.05, 0);
      if (t == 1) {
         if (s.e.onGround()) {
            CineFX.shock(s.at.add(0, 0.08, 0), new Vec3(0, 1, 0), cast ? 3.6F : 2.6F, 11, 0xFFFFFF, s.ink.glow());
            dust(s.at, cast ? 12 : 8, 1.1F);
         }
         if (!s.own) CineFX.flash(mid, 1.1F, s.ink, 6);
      }
      if (leap && t >= 2 && t <= 7 && !s.own) {
         if (t % 2 == 0) CineFX.shock(mid, s.way, 1.5F, 7, 0xFFFFFF, s.ink.glow());
         for (int i = 0; i < CineFX.amount(4); i++) CineFX.spark(mid.add(CineFX.ball().scale(0.7)), s.way.scale(-0.35), 0.045F, 9, 7, i % 2 == 0 ? 0xFFFFFF : s.ink.glow(), 0);
      }
      if (cast && t >= 2 && t <= 9 && !s.own) {
         // power gathers before it goes
         for (int i = 0; i < CineFX.amount(3); i++) {
            Vec3 d = CineFX.ball().normalize().scale(1.8);
            CineFX.spark(mid.add(d), d.scale(-0.14), 0.04F, 7, 9, i % 2 == 0 ? 0xFFFFFF : s.ink.edge(), 0);
         }
      }
      if (m.equals("counter") && t <= 6 && t % 2 == 0) CineFX.ghost(s.e, null, 8, s.ink.glow(), 0.5F);
      if (m.equals("counter") && t == 5) CineFX.cone(s.p(1.4, 1.1, 0), s.way, 2.8F, s.ink);
   }

   private static void at(S s, String m, int t) {
      if (Sung.rig(s.f)) { SungFX.at(s, m, t); return; }
      if (Jin.is(s.f)) { JinFX.at(s, m, t); return; }
      if (m.equals("execution")) { rush(s, t); return; }
      if (Luffy.is(s.f)) { LuffyFX.at(s, m, t); return; }
      force(s, m, t);
      switch (m) {
         case "idle", "guard", "parry", "transform", "revert", "shift", "awaken" -> { return; }
         case "dash", "dodge_left", "dodge_right", "dodge_forward", "dodge_back" -> { step(s, m, t); return; }
         case "wave" -> { if (Nine.is(s.f)) orbitWave(s, t); else wave(s, t); return; }
         case "cross" -> { if (Nine.is(s.f)) orbitCross(s, t); else cross(s, t); return; }
         case "cero" -> { cero(s, t); return; }
         case "burst" -> { if (Nine.is(s.f)) orbitBurst(s, t); else burst(s, t); return; }
         case "signature" -> { if (Nine.is(s.f)) orbitArt(s, t); else art(s, t); return; }
         case "ultimate" -> { if (Nine.is(s.f)) orbitEnd(s, t); else end(s, t); return; }
         case "grip" -> { if (Nine.is(s.f)) { orbitGrip(s, t); return; } m = "lunge"; }
         case "saw_throw" -> { thrownSaw(s, t); m = "hook"; }
         case "plunge" -> m = "smash";
         case "rev_rush" -> { if (t < 12) { step(s, "dash", t); return; } m = "slash5"; t -= 12; }
         case "overdrive" -> { m = t < 10 ? "slash1" : t < 20 ? "slash2" : "smash"; t = t < 10 ? t : t < 20 ? t - 10 : t - 20; }
         default -> {}
      }
      if (m.equals("punch")) { if (t == 4) fist(s, s.p(1.3, 1.35, 0.1), 0.8F); return; }
      if (s.f <= 3 && m.equals("lunge")) { step(s, "dash", t); if (t == 6) fist(s, s.p(1.4, 1.2, 0), 1.0F); return; }
      if (s.f <= 3 && m.equals("hook")) hook(s, t);
      if (s.f == 2 && m.equals("cyclone") && t % 3 == 0 || s.f == 3 && m.equals("cyclone") && t % 2 == 0) grind(s, 1.2F);
      String k = Blows.of(s.f, m, t);
      if (k != null) blow(s, k, m.equals("smash") ? 3 : m.equals("slash5") || m.equals("slash3") || m.equals("counter") ? 2 : 1, m, t);
      if (m.equals("smash") && t == 13) crater(s);
   }

   // ------------------------------------------------------------------ the finisher, live
   private static Vec3 heart(LivingEntity l) { return l.position().add(0, l.getBbHeight() * 0.58, 0); }

   /** nobody films this: every blow of it is painted where it happens, while both of them are still moving */
   private static void rush(S s, int t) {
      int f = s.f;
      int[] beats = Finale.beats(f);
      int i = 0;
      while (i < beats.length && beats[i] < t) i++;
      if (i >= beats.length) return;
      LivingEntity v = s.prey(16);
      Vec3 mid = v == null ? s.p(2.2, 1.1, 0) : heart(v), to = mid.subtract(s.at).multiply(1, 0, 1);
      if (to.lengthSqr() > 0.05) {
         s.way = to.normalize();
         s.side = new Vec3(-s.way.z, 0, s.way.x);
         s.look = mid.subtract(s.eye()).normalize();
      }
      char step = Flow.step(f, i);
      int left = beats[i] - t;
      boolean last = i == beats.length - 1, flash = f >= 14 && !Luffy.is(f) || f == 51 || f == 52 || f == 57 || f >= 58, grand = f == 3 || f >= 14;
      if (t == 1) {
         dust(s.at, grand ? 12 : 7, 1.1F);
         CineFX.shock(s.at.add(0, 0.08, 0), UP, grand ? 3.0F : 1.8F, 9, 0xFFFFFF, Hit.rim(f));
      }
      if (left > 0) {
         // the way to the next one
         if (step == 'f' && left == 4) CineFX.vanish(s.p(0, 1, 0), 0.8F, s.ink);
         if (flash && step != 'c' && !s.own && left % 2 == 1) CineFX.ghost(s.e, null, step == 'f' ? 7 : 5, IchigoFX.mix(Hit.rim(f), 0x140A20, 0.25F), f >= 41 && f < 50 ? 0.12F : 0.24F);
         if (f <= 3 && s.e.onGround()) { dust(s.at, 2, 0.8F); if (f > 1) grind(s, 0.9F); }
         else if (!flash && s.e.onGround() && t % 2 == 0) dust(s.at, 3, 0.8F);
         if (step == 'a' && left == Math.min(7, i == 0 ? 7 : beats[i] - beats[i - 1] - 1)) { CineFX.shock(s.at.add(0, 0.1, 0), UP, 2.4F, 8, 0xFFFFFF, Hit.rim(f)); Hit.lines(s.p(0, 0.6, 0), UP, 1.2F, 12, Hit.rim(f)); }
         if (last && left == 6 && grand) { if (near(s, 20)) CineFX.darken(0.42F, 8, f); if (!s.own) inward(s.p(0.2, 1.2, 0), 2.6F, 6, s.ink); }
         return;
      }
      if (Luffy.is(f)) LuffyFX.rush(s, v, mid, i, last);
      else {
         char hand = Finale.get(f).hands().charAt(i);
         boolean far = step == 'c';
         if (!last) {
            if (far) reach(s, mid, i);
            else blow(s, switch (hand) { case 'L' -> f == 1 || f == 11 ? "KS" : "L"; case 'U' -> "U"; case 'D' -> "O"; case 'B' -> f == 19 ? "KB" : "SP"; case 'W', 'X' -> "X"; case 'P' -> f == 15 || f == 48 ? "CL" : "T"; default -> f == 1 || f == 11 ? "P" : "R"; }, 1 + i % 2, "execution", t);
         } else finish(s, v, mid, far);
      }
      if (last) {
         Cinema.frame(mid);
         quake(s, grand ? 1.5F : 1.0F);
      } else quake(s, 0.3F);
   }

   /** a blow that is not made with the hand: it crosses the space between them */
   private static void reach(S s, Vec3 mid, int i) {
      Vec3 h = s.eye().add(s.look.scale(0.7));
      double lean = i % 2 == 0 ? 0.5 : -0.5;
      switch (s.f) {
         case 16, 22 -> { ray(h, mid, 0.26F, 7, s.ink, false); Hit.star(mid, s.look, 1.1F, 5, 14, Hit.rim(s.f)); }
         case 14, 24 -> moon(s, h, mid, 1.9F, lean, BLACK, 5, false);
         case 13, 21, 23 -> moon(s, h, mid, 2.1F, lean, BLUE, 5, false);
         case 17 -> cutline(mid, 9, s, i, HORIZON, 10);
         case 18 -> { shadow(mid.add(0, -1, 0), 2.4F, 14); cutline(mid, 6, s, i, VOID, 9); }
         case 31, 33 -> { lanceAt(mid.add(round(i * 1.9).scale(2.4)).add(0, 1.6, 0), round(i * 1.9).scale(-1).add(0, -0.66, 0).normalize(), 3.2F, s.f == 31 ? PALE : CRIMSON); Hit.star(mid, s.look, 0.8F, 5, 12, Hit.rim(s.f)); }
         case 41, 42 -> { glass(mid, 0.9F); cutline(mid, 6, s, i, VIOLET, 9); }
         case 43 -> { press(mid.add(0, -1, 0), 1.8, 12); spears(mid, 4 + i, 8); }
         case 44 -> { lanceAt(h, s.look, (float)h.distanceTo(mid) + 1, VIOLET); shock(mid, s.look, 1.8F, 8, 0xFFFFFF, 0xA765FF); }
         case 45 -> { cutline(mid, 6, s, i, HORIZON, 9); shock(mid, UP, 3, 9, 0xFFFFFF, 0xCFC0FF); }
         case 46 -> { shock(h, s.look, 1.6F, 7, 0xFFFFFF, 0x8A3BFF); Hit.star(mid, s.look, 1.2F, 6, 15, 0x9A55FF); CineFX.flash(mid, 0.8F, s.ink, 5); }
         case 47 -> { shards(mid, 1.3F, 14); claw(s, VIOLET, i % 2 == 0 ? 1 : -1, 2.2F); }
         case 48 -> { if (i % 2 == 0) jaws(mid, 1.5F, 10); else ray(mid.add(round(i * 1.05).scale(4)).add(0, 1.4, 0), mid, 0.2F, 6, s.ink, false); }
         default -> { ray(mid.add(round(i * 1.4).scale(4.5)).add(0, 3.2, 0), mid, 0.24F, 7, s.ink, true); shock(mid, UP, 2.6F, 9, 0xFFFFFF, 0x7A4CFF); }
      }
   }

   /** what the last one looks like, and it looks like nobody else's */
   private static void finish(S s, LivingEntity v, Vec3 mid, boolean far) {
      Vec3 foot = CineFX.under(new Vec3(mid.x, v == null ? s.at.y : v.getY(), mid.z)), h = s.eye().add(s.look.scale(0.7));
      int f = s.f, rim = Hit.rim(f);
      Vec3 past = mid.add(s.way.scale(7));
      Hit.star(mid, s.way.add(0, 0.2, 0), f >= 14 || f == 3 ? 2.5F : 1.8F, 7, 20, rim);
      Hit.lines(mid, s.way.add(0, 0.15, 0), 1.9F, 26, rim);
      switch (f) {
         case 1 -> { fist(s, mid, 1.5F); dust(foot, 12, 1.3F); }
         case 2 -> { for (int i = -2; i <= 2; i++) Hit.cut(mid.add(0, i * 0.24, 0), s.side.add(0, i * 0.12 + 0.5, 0), 5.4F, 0.12F, 0xC4100A, i % 2 != 0, i * 0.3F + 0.6F); ring(s, GORE, 0.6, 2.6F, 0.3F); Hit.drops(mid, s.way, 1.8F, 46, 0xB00C08, 0x5A0504); gouge(foot, s.way, 5, 0.7F); }
         case 3 -> { for (int i = 0; i < 6; i++) Hit.cut(mid.add(CineFX.ball().scale(0.4)), s.side.scale(Math.cos(i * 1.05)).add(0, Math.sin(i * 1.05), 0), 6.5F, 0.14F, 0xC4100A, i % 2 == 0, i * 0.3F); Hit.drops(mid, UP, 2.0F, 60, 0xB00C08, 0x5A0504); CineFX.boom(foot, 2.4F, s.ink, true, false); chain(s, h, mid, 9); }
         case 11 -> { fist(s, mid, 1.7F); CineFX.boom(foot, 1.3F, s.ink, false, false); }
         case 12 -> { moon(s, h, mid.add(s.way.scale(2)), 2.8F, 1.3, PALE, 6, false); gouge(foot, s.way, 7, 1.2F); wall(foot, 1.4F, PALE, 12); CineFX.boom(foot, 1.9F, s.ink, false, false); }
         case 13 -> { moon(s, h, past, 3.6F, 1.35, BLUE, 8, true); flames(foot, 3, BLUE); CineFX.boom(foot, 2.0F, s.ink, true, false); }
         case 14 -> { for (int i = 0; i < 7; i++) Hit.cut(mid.add(CineFX.ball().scale(0.5)), CineFX.ball(), 6.5F, 0.08F, rim, true, i * 0.35F); moon(s, h, past, 3.2F, 0.7, BLACK, 7, true); coil(mid, past, 0xFF1626, 12); }
         case 15 -> { claw(s, HOLLOW, 1, 3.0F); claw(s, HOLLOW, -1, 3.0F); flames(foot, 2.8F, HOLLOW); smoke(s, 14, 0x100205, 0xB01208); shock(mid, s.way, 5, 12, 0xFFFFFF, rim); }
         case 16 -> { ray(h, past, 1.0F, 12, s.ink, false); CineFX.boom(foot, 2.6F, s.ink, true, false); shock(mid, s.look, 5, 14, 0xFFFFFF, rim); }
         case 17 -> { for (int i = 0; i < 3; i++) Hit.cut(mid.add(0, 0.5 * (i - 1), 0), s.side, 16 - 3 * i, 0.10F, rim, false, i * 1.4F); shock(mid, UP, 9, 16, 0xFFFFFF, rim); gouge(foot, s.way, 9, 1.0F); }
         case 18 -> { shadow(foot, 5, 26); CineArt.mugetsu(foot, s.way, s.side, 5, 18); Hit.cut(mid, s.side.add(0, 0.7, 0), 12, 0.22F, 0x55437E, true, 0); }
         case 19 -> { bars(s, 5); for (int i = 0; i < 4; i++) Hit.cut(mid, s.side.scale(Math.cos(i * 0.785)).add(0, Math.sin(i * 0.785), 0), 6, 0.15F, rim, true, i * 0.4F); fist(s, mid, 1.4F); }
         case 20 -> { spiral(foot, 3.2F, 16, 0x2F7BFF, 0xFFFFFF); for (int i = 0; i < 5; i++) Hit.cut(mid, CineFX.ball(), 6, 0.10F, rim, true, i * 0.4F); flames(foot, 2.6F, INKBLUE); }
         case 21 -> { moon(s, h, past, 3.0F, 0.785, BLUE, 7, true); moon(s, h, past, 3.0F, -0.785, PALE, 7, true); shock(mid, s.look, 5, 12, 0xFFFFFF, rim); }
         case 22 -> { ray(h, past, 0.7F, 10, s.ink, false); moon(s, h, past, 3.2F, 0.8, BONE, 7, true); CineFX.boom(foot, 2.3F, s.ink, true, false); }
         case 23 -> { moon(s, h, past, 4.6F, 1.4, BLUE, 8, true); gouge(foot, s.way, 12, 1.6F); wall(foot, 2.2F, BLUE, 16); shock(mid, UP, 8, 15, 0xFFFFFF, rim); CineFX.boom(foot, 2.6F, s.ink, true, false); }
         case 24 -> { many(s, 7, 3.0, 0xFF1626, 8); moon(s, h, past, 4.2F, 1.2, MOON, 8, true); flames(foot, 3.4F, BLACK); CineFX.boom(foot, 2.8F, s.ink, true, false); }
         case 41 -> { glass(mid, 2.4F); Hit.cut(mid, s.side.add(0, 0.25, 0), 13, 0.06F, rim, false, 0); Hit.cut(mid, s.side.add(0, -0.5, 0), 9, 0.05F, rim, true, 1.6F); }
         case 42 -> { around(s.e, foot, 6, 2.6, 0x5E38B4, 9); for (int i = 0; i < 6; i++) Hit.cut(mid, round(i * 1.047).add(0, 0.25, 0), 7, 0.05F, rim, i % 2 == 0, i * 0.3F); glass(mid, 1.8F); }
         case 43 -> { CineFX.coffin(foot, 12, 1.0, 3.2); press(foot, 3.4, 20); spears(mid, 14, 10); CineFX.boom(foot, 2.2F, s.ink, true, false); }
         case 44 -> { ray(h, past, 0.55F, 9, s.ink, false); for (int i = 0; i < 5; i++) lanceAt(mid.add(round(i * 1.257).scale(2.6)).add(0, 1.2, 0), round(i * 1.257).scale(-1).add(0, -0.45, 0).normalize(), 3.4F, VIOLET); shock(mid, UP, 5, 12, 0xFFFFFF, rim); }
         case 45 -> { fist(s, mid, 1.8F); for (int i = 0; i < 3; i++) shock(mid.add(s.way.scale(1.6 * i)), s.way, 3.4F + i, 10 + 2 * i, 0xFFFFFF, 0xE3ECFF); eggshell(s.e, 14, true); }
         case 46 -> { fragor(s, h, mid); if (v != null) dissolve(v, 24, 1.3F); }
         case 47 -> { shards(mid, 3.2F, 24); wall(foot, 2.4F, VIOLET, 16); press(foot, 3.2, 18); CineFX.boom(foot, 2.8F, s.ink, true, false); }
         case 48 -> { for (int i = 0; i < 6; i++) ray(mid.add(round(i * 1.047).scale(5)).add(0, 1.8, 0), mid, 0.3F, 8, s.ink, false); jaws(mid, 3.2F, 14); CineFX.boom(foot, 3.2F, s.ink, true, false); }
         default -> { CineFX.pillar(foot, 0.7F, 18, s.ink); press(foot, 4, 20); if (v != null) dissolve(v, 26, 1.2F); shock(mid, UP, 9, 16, 0xFFFFFF, rim); CineFX.boom(foot, 3.0F, s.ink, true, false); }
      }
   }

   // ------------------------------------------------------------------ one blow
   private static Paint paint(S s) {
      return switch (s.f) {
         case 1, 11 -> WIND;
         case 2, 3 -> GORE;
         case 12 -> PALE;
         case 13, 21 -> BLUE;
         case 14 -> BLACK;
         case 15 -> HOLLOW;
         case 16 -> CRIMSON;
         case 17 -> HORIZON;
         case 18 -> VOID;
         case 19 -> BAR;
         case 20 -> INKBLUE;
         case 22 -> BONE;
         case 23 -> GOLD;
         case 24 -> BLACK;
         default -> VIOLET;
      };
   }

   private static void blow(S s, String k, int power, String m, int t) {
      boolean left = k.startsWith("-");
      k = left ? k.substring(1) : k;
      double d = left ? -1 : 1;
      float big = (s.f == 12 || s.f == 13 || s.f == 23 ? 2.5F : s.f == 17 || s.f >= 41 ? 2.0F : 2.15F) + power * 0.22F;
      Paint c = left && s.f == 21 ? PALE : paint(s);
      float w = s.f == 17 || s.f == 41 || s.f == 42 || s.f == 44 ? 0.07F : s.f == 45 || s.f == 14 ? 0.12F : s.f == 12 || s.f == 13 ? 0.34F : 0.24F;
      switch (k) {
         case "R" -> swoosh(s, c, 0.85 * d, big, w, d, 1);
         case "L" -> swoosh(s, c, 0.1 * d, big, w, -d, 1);
         case "H" -> swoosh(s, c, 0.06 * d, big, w, d, 1);
         case "U" -> swoosh(s, c, -0.95 * d, big, w, d, 1);
         case "UL" -> swoosh(s, c, 0.95 * d, big, w, -d, 1);
         case "FL" -> swoosh(s, c, 0.25 * d, big * 1.1F, w * 0.6F, -d, 1);
         case "O" -> swoosh(s, c, 1.5 * d, big, w, d, 1);
         case "SP" -> ring(s, c, 0.08, big, w);
         case "SO" -> ring(s, c, 1.5, big, w);
         case "SS" -> { ring(s, c, 0.12, big, w); ring(s, s.f == 21 ? PALE : c, -0.12, big * 0.82F, w * 0.8F); }
         case "X" -> { swoosh(s, c, 0.78, big, w, 1, 1); swoosh(s, s.f == 21 ? PALE : c, -0.78, big, w, -1, 1); }
         case "XO" -> { swoosh(s, c, 0.3, big, w, -1, 1); swoosh(s, s.f == 21 ? PALE : c, -0.3, big, w, 1, 1); }
         case "DD" -> { swoosh(s, c, 1.38, big, w, 1, 1); swoosh(s, s.f == 21 ? PALE : c, -1.38, big, w, -1, 1); }
         case "T" -> lance(s, c, 3.2F, 0.24 * d);
         case "TT" -> { lance(s, c, 3.2F, 0.28); lance(s, s.f == 21 ? PALE : c, 3.0F, -0.28); }
         case "CL" -> claw(s, c, -d, 1.5F + 0.2F * power);
         case "RIP" -> { claw(s, c, 1, 1.7F); claw(s, c, -1, 1.7F); }
         case "KS", "KR", "KB" -> { swoosh(s, s.f == 19 ? BAR : WIND, 0.12, 1.9F, 0.2F, d, 0.9); fist(s, s.p(1.6, 1.2, 0), 0.6F + 0.25F * power); }
         case "KA" -> { swoosh(s, s.f == 19 ? BAR : WIND, 1.55, 2.0F, 0.22F, 1, 0.9); fist(s, s.p(1.4, 0.6, 0), 0.9F); }
         case "KU" -> { swoosh(s, WIND, 1.55, 2.0F, 0.2F, -1, 0.9); fist(s, s.p(1.2, 1.9, 0), 0.8F); }
         case "HB" -> { fist(s, s.p(1.1, 1.6, 0), 1.0F); if (s.f == 2 || s.f == 3) swoosh(s, GORE, 1.5, 1.7F, 0.2F, 1, 0.4); }
         case "B" -> { shock(s.p(1.2, 1.2, 0), s.way, 2.2F, 9, 0xFFFFFF, s.ink.glow()); CineFX.sparks(s.p(1.2, 1.2, 0), 1.0F, s.ink); }
         default -> { fist(s, s.p(1.4, 1.35, 0.15 * d), 0.7F + 0.25F * power); if (s.f == 17 || s.f >= 41) shock(s.p(1.6, 1.3, 0), s.way, 2.6F, 10, 0xFFFFFF, s.ink.glow()); }
      }
      accent(s, k, power, t);
   }

   /** the thing no other form would leave behind */
   private static void accent(S s, String k, int power, int t) {
      boolean leg = k.startsWith("K");
      switch (s.f) {
         case 2, 3 -> {
            for (int i = 0; i < CineFX.amount(9 + 4 * power); i++) CineFX.spark(s.p(1.3, 1.1 + CineFX.r() * 0.4, CineFX.r() * 0.5), s.way.scale(0.2 + CineFX.R.nextDouble() * 0.3).add(CineFX.ball().scale(0.22)), 0.035F, 1.8F, 8 + CineFX.R.nextInt(7), i % 3 == 0 ? 0xFFFFFF : 0xFF8A3C, 0.03F);
            if (k.equals("KB") || k.equals("KU")) ring(s, GORE, k.equals("KB") ? 0.1 : 1.5, 1.9F, 0.2F);
            LivingEntity l = power > 1 ? s.prey(3.6) : null;
            if (l != null) CineArt.blood(l.position().add(0, l.getBbHeight() * 0.6, 0), 0.8F, s.ink);
            if (s.f == 3 && power > 1) CineFX.ghost(s.e, List.of(s.p(-0.7, 0, 0.8), s.p(-0.7, 0, -0.8)), 6, 0x8A0C06, 0.3F);
         }
         case 12 -> { if (!leg) gouge(s.p(1.2, 0, 0), s.way, 2.2 + power, 0.5F + 0.15F * power); }
         case 13 -> { if (leg) return; embers(s, 5 + 3 * power, 0x57B4FF); if (power > 1) ribbon(s, 0xF4F1E8, 12); }
         case 14 -> {
            CineFX.ghost(s.e, List.of(s.at, s.p(-0.4, 0, CineFX.r() * 0.9)), 6, 0xFF1626, 0.3F);
            if (power > 1) for (int i = 0; i < 4; i++) cutline(s.p(1.8, 1.2, 0).add(CineFX.ball().scale(0.5)), 2.6, s, i, BLACK, 7);
         }
         case 15 -> { smoke(s, 4 + 2 * power, 0x100205, 0xB01208); }
         case 16 -> { if (power > 1) { shock(s.p(1.5, 1.2, 0), s.way, 3.0F, 10, 0xFFFFFF, 0xFF1020); smoke(s, 6, 0x1A0206, 0xD01020); } }
         case 17 -> { cutline(s.p(2.2, 1.25, 0), 4.5 + 2 * power, s, 0, HORIZON, 9); if (power > 1) shock(s.p(2, 1.2, 0), UP, 4 + power, 14, 0xFFFFFF, 0xCFE4FF); }
         case 18 -> { for (int i = 0; i < CineFX.amount(6 + 3 * power); i++) CineFX.puff(s.p(1.3 + CineFX.r() * 0.6, 1.1 + CineFX.r() * 0.5, CineFX.r() * 1.2), new Vec3(CineFX.r() * 0.03, 0.05 + 0.07 * CineFX.R.nextDouble(), CineFX.r() * 0.03), 0.28F, 0.03F, 16 + CineFX.R.nextInt(10), 0x000000, 0.8F); }
         case 19 -> bringer(s, leg ? 1.1F : 0.7F);
         case 20 -> { embers(s, 4 + 2 * power, 0x3F8CFF); if (power > 1) shock(s.p(1.4, 1.1, 0), s.way, 2.6F, 10, 0xFFFFFF, 0x2F7BFF); }
         case 21 -> embers(s, 4 + 2 * power, 0x7FD0FF);
         case 22 -> smoke(s, 3 + 2 * power, 0x3A0608, 0xFF4030);
         case 23 -> embers(s, 6 + 4 * power, 0x9CD2FF);
         case 24 -> {
            prints(s);
            if (power > 1) chain(s, s.p(-0.4, 1.4, 0.4 * (t % 2 == 0 ? 1 : -1)), s.there(5, 4).add(0, 1, 0), 9);
         }
         case 45 -> { CineFX.ghost(s.e, List.of(s.p(0.2, 0, 1.0), s.p(0.2, 0, -1.0)), 6, 0xEFE9FF, 0.4F); cutline(s.p(1.8, 1.2, 0), 5, s, t, VIOLET, 7); }
         case 46 -> { LivingEntity l = s.prey(3.4); if (l != null) dissolve(l, 14, 0.7F); }
         case 47 -> shards(s.p(1.4, 1.2, 0), 1.0F + 0.4F * power, 12);
         case 48 -> { shock(s.p(1.6, 1.4, 0), s.way, 2.8F, 9, 0xFFFFFF, 0xA24BFF); smoke(s, 5, 0x12041E, 0x8A2BFF); }
         case 49 -> { smoke(s, 4, 0x08040E, 0x5A2BB0); shock(s.p(1.6, 1.2, 0), s.way, 2.2F, 9, 0xFFFFFF, 0x7A4CFF); }
         default -> { if (power > 1 && s.f <= 11) dust(s.p(0.6, 0.1, 0), 5, 0.9F); }
      }
   }

   private static void crater(S s) {
      Vec3 at = s.p(1.7, 0, 0);
      float p = s.f == 1 || s.f == 11 ? 1.5F : s.f == 12 || s.f == 13 || s.f == 23 || s.f == 48 ? 2.8F : 2.1F;
      CineFX.boom(at, p, s.ink, s.f > 11 && s.f < 41 && s.f != 17, false);
      quake(s, 0.8F);
      switch (s.f) {
         case 13, 21 -> flames(at, 3, BLUE);
         case 23 -> flames(at, 3, GOLD);
         case 14, 15, 24 -> flames(at, 3, BLACK);
         case 20 -> flames(at, 3, INKBLUE);
         case 12 -> gouge(at, s.way, 7, 1.1F);
         case 43, 49 -> press(at, 3, 16);
         default -> {}
      }
   }

   // ------------------------------------------------------------------ how each of them crosses the ground
   private static void step(S s, String m, int t) {
      boolean dash = m.equals("dash");
      Vec3 mid = s.at.add(0, 1, 0);
      if (s.f <= 3) {
         // feet, not magic: he runs, and what he drags throws sparks
         if (dash && t >= 1 && t <= 9) { dust(s.at, s.f == 3 ? 4 : 2, 0.7F); if (s.f > 1) grind(s, 0.9F); if (s.f == 3) CineFX.ghost(s.e, null, 5, 0x8A0C06, 0.3F); }
         return;
      }
      if (s.f == 11 || s.f == 12) { if (t >= 1 && t <= 7 && t % 2 == 1) dust(s.at, 4, 0.8F); return; }
      if (s.f == 13) { if (t == 1) { dust(s.at, 8, 1.1F); shock(s.at.add(0, 0.1, 0), UP, 1.8F, 8, 0xFFFFFF, 0x9FD0FF); } if (dash && t == 3) ribbon(s, 0xF4F1E8, 14); return; }
      if (s.f == 19 || s.f == 20) {
         if (t == 1 || t == 5) bringer(s, 1.5F);
         if (t > 0 && t < 8) CineFX.ghost(s.e, null, 6, s.f == 19 ? 0xB8F28A : 0x3F8CFF, 0.25F);
         return;
      }
      if (t == 1) {
         if (s.f == 47) shards(mid, 1.7F, 18);
         else if (s.f == 46 || s.f == 43) { CineFX.vanish(mid, 1.0F, s.ink); }
         else CineFX.vanish(mid, s.f == 14 ? 1.3F : 1.0F, s.ink);
      }
      if (t >= 2 && t <= 8 && (t % 2 == 0 || s.f == 14)) CineFX.ghost(s.e, null, s.f == 14 ? 11 : 7, s.f == 14 ? 0xFF1626 : s.f == 17 ? 0xDDEBFF : s.f == 18 ? 0x4A3A70 : s.ink.glow(), s.f == 14 ? 0.5F : 0.35F);
      if (t == 7 && s.f == 47) shards(mid, 1.4F, 16);
      if (s.f == 24 && t <= 9) prints(s);
      if (s.f == 15 && t <= 9) smoke(s, 2, 0x100205, 0xB01208);
   }

   // ------------------------------------------------------------------ Getsuga
   private static void charge(S s, IchigoFX.Ink ink, int len, float w) {
      if (s.own) return;
      LivingEntity e = s.e;
      CineFX.add(len, (b, t) -> {
         Vec3 c = hand(e, b.partial);
         float k = t / len;
         b.board(CineFX.GLOW, c, w * (0.5F + k), 0, ink.glow(), k * 0.7F);
         for (int i = 0; i < 12; i++) {
            float u = (t * 0.11F + IchigoFX.hash(i)) % 1;
            Vec3 d = new Vec3(Math.cos(i * 2.4), IchigoFX.hash(i + 8) * 2 - 1, Math.sin(i * 2.4));
            b.ribbon(CineFX.STREAK, c.add(d.scale(w * 2.2 * (1 - u))), c.add(d.scale(w * 2.2 * (1 - u) + 0.5)), 0.045F, 0, i % 3 == 0 ? 0xFFFFFF : ink.glow(), u * k, 0);
         }
      });
   }

   private static Vec3 hand(LivingEntity e, float partial) {
      float yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
      Vec3 w = Vec3.directionFromRotation(0, yaw);
      return e.getPosition(partial).add(w.scale(0.75)).add(new Vec3(-w.z, 0, w.x).scale(0.35)).add(0, e.getBbHeight() * 0.64, 0);
   }

   private static void wave(S s, int t) {
      if (t == 1) charge(s, s.f == 22 ? s.ink : s.ink, 7, 0.9F);
      if (s.f == 15) {
         // the mask moves faster than his own Getsuga: it is thrown three times before the first has landed
         if (t == 8) moon(s, s.eye(), 20, 2.4F, 0.3, HOLLOW, 10, true);
         if (t == 9 || t == 10) {
            double o = t == 9 ? 3.4 : -3.4;
            Vec3 from = s.p(1.5, 2.2, o);
            CineFX.ghost(s.e, List.of(s.p(1.5, 0.8, o)), 9, 0xFF2A10, 0.55F);
            moon(s, from, s.end(20), 2.0F, t == 9 ? 1.1 : -1.1, HOLLOW, 9, false);
         }
         return;
      }
      if (t != 8) return;
      Vec3 h = s.eye().add(s.look.scale(0.6));
      switch (s.f) {
         case 13 -> { moon(s, h, 20, 3.1F, 0.24, BLUE, 10, true); flames(s.p(1, 0, 0), 1.6F, BLUE); quake(s, 0.5F); }
         case 14 -> { moon(s, h, 20, 2.7F, 1.15, BLACK, 10, true); coil(h, s.end(20), 0xFF1626, 14); }
         case 16 -> { moon(s, h, 20, 3.0F, 1.35, CRIMSON, 10, true); shock(h, s.look, 3.2F, 10, 0xFFFFFF, 0xFF1020); }
         case 17 -> { moon(s, h, 20, 3.4F, 1.52, HORIZON, 10, false); cutline(s.p(3, 1.3, 0), 11, s, 0, HORIZON, 14); shock(s.p(1, 1.2, 0), UP, 9, 18, 0xFFFFFF, 0xCFE4FF); quake(s, 0.7F); }
         case 18 -> { moon(s, h, 20, 3.2F, 0.5, VOID, 11, false); smoke(s, 14, 0x000000, 0x2A2040); }
         case 20 -> { moon(s, h, 20, 3.0F, 0.6, INKBLUE, 10, true); shock(h, s.look, 4.6F, 14, 0xFFFFFF, 0x2F7BFF); quake(s, 0.6F); }
         case 21 -> { moon(s, s.p(0.8, 1.35, -0.4), s.end(20), 2.6F, 0.2, BLUE, 10, true); CineFX.flash(s.p(1.6, 1.35, -0.4), 1.0F, s.ink, 5); }
         case 22 -> moon(s, h, 20, 3.0F, 0.85, BONE, 10, true);
         case 23 -> { moon(s, h, 20, 3.8F, 0.3, GOLD, 10, true); flames(s.p(1, 0, 0), 2, GOLD); quake(s, 0.7F); }
         case 24 -> { moon(s, h, 20, 3.4F, 0.7, MOON, 10, true); hang(s.end(20), 2.6F, 34, 0.7); }
         case 19 -> bars(s, 6);
         default -> { swoosh(s, WIND, 0.1, 2.4F, 0.2F, 1, 1); }
      }
   }

   private static void cross(S s, int t) {
      if (t == 1) charge(s, s.ink, 9, 1.0F);
      Vec3 h = s.eye().add(s.look.scale(0.6));
      if (t == 8) { swoosh(s, paint(s), 0.78, 2.6F, 0.24F, 1, 1); if (s.f == 21) swoosh(s, PALE, -0.78, 2.4F, 0.2F, -1, 1); }
      if (t != 11) return;
      // two crescents nailed together: Getsuga Jujisho
      Paint a = s.f == 22 ? BONE : s.f == 23 ? GOLD : s.f == 24 ? MOON : BLUE, z = s.f == 21 ? PALE : s.f == 23 ? HORIZON : s.f == 24 ? BLACK : a;
      moon(s, h, s.end(23), 3.2F, 0.785, a, 10, true);
      moon(s, h, s.end(23), 3.2F, -0.785, z, 10, false);
      shock(h, s.look, 4.2F, 12, 0xFFFFFF, a.glow);
      CineFX.flash(h.add(s.look), 1.7F, s.ink, 6);
      quake(s, 0.8F);
   }

   private static void cero(S s, int t) {
      LivingEntity e = s.e;
      boolean horn = s.f == 16 || s.f == 22 || s.f == 24;
      IchigoFX.Ink ink = s.f == 22 ? GRANREY : IchigoFX.ink(16);
      Function<CineFX.Brush, Vec3> tip = b -> e.isRemoved() ? null : e.getPosition(b.partial).add(e.getViewVector(b.partial).scale(horn ? 1.0 : 1.2)).add(0, e.getBbHeight() * (horn ? 0.98 : 0.72), 0);
      if (t == 2 && !s.own) CineArt.orb(tip, s.f == 22 ? 1.3F : 1.05F, 14, ink, false);
      if (t == 6 && horn) CineFX.bolt(s.p(0.9, 1.9, 0), ink, 7);
      // his own blood goes into it: that is what makes it a king's
      if (s.f == 22 && t >= 3 && t <= 12 && t % 3 == 0) CineArt.blood(s.p(0.8, 1.9, 0), 0.35F, ink);
      if (t != 16) return;
      Vec3 from = s.eye().add(0, horn ? 0.5 : 0, 0).add(s.look.scale(1.1)), to = s.end(28);
      ray(from, to, s.f == 22 ? 1.5F : s.f == 16 ? 1.35F : 1.1F, 11, ink, s.f == 22);
      shock(from, s.look, 4.0F, 12, 0xFFFFFF, ink.glow());
      if (s.f == 22) moon(s, from, to, 3.4F, 0.2, VIOLET, 9, true);
      CineFX.boom(to, 2.2F, ink, true, false);
      quake(s, 1.0F);
   }

   // ------------------------------------------------------------------ the burst
   private static void burst(S s, int t) {
      LivingEntity e = s.e;
      Vec3 foot = s.at, mid = s.at.add(0, 1, 0);
      if (t == 1 && s.f > 11 && s.f != 17) CineFX.aura(() -> e.isRemoved() ? null : e, s.f == 12 ? 0.6F : 1.1F, 20, s.ink);
      switch (s.f) {
         case 11 -> { if (t == 12) { fist(s, s.p(1.3, 1.2, 0), 1.3F); dust(foot, 10, 1.2F); } }
         case 12 -> { if (t == 12) { Vec3 at = s.p(1.2, 0, 0); CineFX.boom(at, 2.6F, s.ink, true, false); for (int i = 0; i < 5; i++) gouge(at, round(i * 1.2566 + 0.3), 4.6, 0.8F); quake(s, 1); } }
         case 13 -> { if (t == 12) { CineFX.boom(foot, 2.0F, s.ink, true, false); wall(foot, 5.7F, BLUE, 14); quake(s, 1); } }
         case 14 -> {
            if (t == 6) many(s, 7, 4.0, 0xFF1626, 12);
            if (t == 9 || t == 12 || t == 16) { for (int i = 0; i < 7; i++) cutline(mid.add(CineFX.ball().scale(2.6)), 5, s, i + t, BLACK, 7); many(s, 6, 3.0 + t * 0.15, 0xFF1626, 7); }
         }
         case 15 -> { if (t >= 3 && t <= 11 && t % 2 == 1) inward(mid, 4.6F, 6, s.ink); if (t == 12) { wall(foot, 4.4F, HOLLOW, 13); smoke(s, 16, 0x100205, 0xD01A08); quake(s, 0.8F); } }
         case 16 -> { if (t == 12) { CineFX.pillar(foot, 0.50F, 20, s.ink); for (int i = 0; i < 3; i++) shock(mid, new Vec3(Math.sin(i * 2), 1, Math.cos(i * 2)), 6 + 2 * i, 13 + 3 * i, 0xFFFFFF, 0xFF1020); CineFX.boom(foot, 2.8F, s.ink, true, false); quake(s, 1.3F); } }
         case 17 -> { if (t == 9) floating(foot, 5, 26); if (t == 12) { press(foot, 5, 22); shock(mid, UP, 11, 22, 0xFFFFFF, 0xCFE4FF); quake(s, 1.2F); } }
         case 18 -> { if (t == 12) veil(foot, 6.5F, 22); if (t == 19) { press(foot, 4.5, 14); wall(foot, 4.6F, VOID, 12); quake(s, 0.8F); } }
         case 19 -> { if (t == 3 || t == 8) bringer(s, 2.2F); if (t == 12) { for (int i = 0; i < 6; i++) bar(mid, mid.add(round(i * 1.0472).scale(6)), 1.0F, 12, BAR, i, false); shock(mid, UP, 6, 12, 0xFFFFFF, 0xE8142C); } }
         case 20 -> { if (t == 9 || t == 12) shock(mid, UP, t == 9 ? 4 : 5, 10, 0xFFFFFF, 0x2F7BFF); if (t == 16) { CineFX.boom(foot, 3.0F, s.ink, true, false); wall(foot, 6, INKBLUE, 14); shock(mid, UP, 12, 20, 0xFFFFFF, 0x2F7BFF); quake(s, 1.3F); } }
         case 21 -> { if (t == 12) { ring(s, BLUE, 0.1, 3.4F, 0.3F); ring(s, PALE, -0.1, 2.6F, 0.22F); wall(foot, 3.6F, BLUE, 10); } if (t == 16) { for (int i = 0; i < 4; i++) moon(s, mid, mid.add(round(i * 1.5708 + 0.785).scale(7)), 1.7F, i % 2 == 0 ? 0.785 : -0.785, i % 2 == 0 ? BLUE : PALE, 8, false); quake(s, 0.8F); } }
         case 22 -> { if (t == 10) spiral(foot, 5.6F, 18, 0xFF3324, 0xFFF1E6); if (t == 12) { ring(s, BONE, 0.1, 4.6F, 0.4F); CineFX.pillar(foot, 0.40F, 16, s.ink); quake(s, 1); } }
         case 23 -> {
            // two swords laid side by side become one
            if (t == 2) fuse(e, 11);
            if (t == 12) { CineFX.pillar(foot, 0.60F, 22, s.ink); wall(foot, 6.2F, GOLD, 15); CineFX.boom(foot, 2.4F, s.ink, true, false); quake(s, 1.2F); }
         }
         case 24 -> {
            // the clones come out of his shadow, and strike a moment late
            if (t == 4) { shadow(foot, 6.5F, 20); many(s, 8, 5.2, 0xFF1626, 16); }
            if (t == 12) { many(s, 8, 3.0, 0xFF1626, 9); flames(foot, 5.5F, BLACK); quake(s, 0.8F); }
            if (t == 18) { for (int i = 0; i < 9; i++) cutline(mid.add(CineFX.ball().scale(3)), 6, s, i, BLACK, 8); many(s, 8, 1.6, 0xFF1626, 6); quake(s, 1); }
         }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ the art of each form
   private static void art(S s, int t) {
      String k = Blows.of(s.f, "signature", t);
      if (k != null) blow(s, k, 3, "signature", t);
      Vec3 h = s.eye().add(s.look.scale(0.6)), foot = s.at, mid = s.at.add(0, 1, 0);
      LivingEntity e = s.e;
      switch (s.f) {
         case 11 -> { if (t == 12) { shock(s.p(1.8, 1.3, 0), s.way, 3.6F, 11, 0xFFFFFF, 0xE8EEF2); quake(s, 0.7F); } }
         case 12 -> {
            if (t == 2) CineFX.add(8, (b, a) -> b.plane(CineFX.GLOW, hand(e, b.partial).add(s.way.scale(0.4)), s.side.scale(0.55), new Vec3(0, 1.3, 0), 0xCFE0FF, 0.35F * (1 - a / 8)));
            if (t == 10) { swoosh(s, PALE, 1.5, 3.0F, 0.4F, 1, 1); gouge(s.p(1.4, 0, 0), s.way, 6, 1.0F); CineFX.boom(s.p(2, 0, 0), 1.9F, s.ink, false, false); quake(s, 1); }
         }
         case 13 -> { if (t == 12) { Vec3 to = s.p(Math.min(14, reach(s, 14)), 0.4, 0); moon(s, s.p(0.8, 0.6, 0), to, 2.6F, 0, BLUE, 8, true); gouge(s.p(1, 0, 0), s.way, reach(s, 14), 1.0F); CineFX.boom(s.p(1.4, 0, 0), 1.8F, s.ink, true, false); quake(s, 1); } }
         case 14 -> {
            if (t >= 5 && t <= 9) CineFX.ghost(e, null, 14, 0xFF1626, 0.6F);
            if (t == 10) for (int i = 0; i < 8; i++) cutline(foot.add(s.way.scale(-0.9 * i)).add(0, 1.2, 0), 3.4, s, i, BLACK, 10);
         }
         case 15 -> {
            if (t == 3) CineFX.add(8, (b, a) -> { LivingEntity l = s.prey(7.5); Vec3 z = l == null ? s.p(6, 1, 0) : l.getPosition(b.partial).add(0, 1, 0), o = hand(e, b.partial); for (int i = 0; i < 5; i++) b.ribbon(CineFX.STREAK, z.add(round(i * 1.25).scale(0.7)), o, 0.05F, 0.22F, i % 2 == 0 ? 0xFF2A10 : 0xFFD27A, 1 - a / 8, 1 - a / 8); });
            if (t == 14) { swoosh(s, HOLLOW, 0.06, 3.6F, 0.5F, 1, 1); smoke(s, 12, 0x100205, 0xD01A08); quake(s, 0.9F); }
         }
         case 16 -> { if (t >= 10 && t <= 16 && t % 2 == 0) { shock(s.p(0.6, 1.6, 0), s.look, 2 + (t - 10), 12, 0xFFFFFF, 0xFF1020); shock(mid, UP, 3 + (t - 9), 12, 0xFFFFFF, 0xFF1020); } if (t == 10) { smoke(s, 14, 0x1A0206, 0xD01020); floating(foot, 5, 24); quake(s, 1.2F); } }
         case 17 -> {
            // one swing, and the mountain behind you is gone
            if (t == 14) { double r = reach(s, 10); cutline(s.p(r * 0.5, 1.2, 0), r * 1.6, s, 0, HORIZON, 16); sheet(s.p(0.8, 0, 0), s.way, r, 4.6F, HORIZON, 14); gouge(s.p(1, 0, 0), s.way, r, 1.5F); CineFX.boom(s.p(r, 0, 0), 3.0F, s.ink, true, false); shock(mid, UP, 12, 22, 0xFFFFFF, 0xCFE4FF); quake(s, 1.6F); }
         }
         case 18 -> { if (t == 15 || t == 20) { sheet(s.p(0.8, 0, 0), s.way, reach(s, 12), t == 15 ? 5.6F : 3.2F, VOID, 14); quake(s, 1); } }
         case 19 -> { if (t == 6) boomerang(s, reach(s, 11)); if (t == 4) bringer(s, 1.4F); }
         case 20 -> { if (t == 5 || t == 11 || t == 17) { swoosh(s, INKBLUE, t == 5 ? 0.06 : t == 11 ? -0.9 : 1.5, 2.7F, 0.3F, 1, 1); CineFX.ghost(e, List.of(s.p(-1.2, 0, 0), s.p(-2.2, 0, 0)), 8, 0x2F7BFF, 0.4F); if (t == 17) { shock(s.p(2, 1.2, 0), s.way, 5, 14, 0xFFFFFF, 0x2F7BFF); quake(s, 1); } } }
         case 21 -> { if (t == 17) { moon(s, h, h.add(s.way.scale(5)), 2.4F, 0.785, BLUE, 6, false); moon(s, h, h.add(s.way.scale(5)), 2.4F, -0.785, PALE, 6, false); quake(s, 0.8F); } }
         case 22 -> {
            if (t == 1 && !s.own) CineArt.orb(b -> e.isRemoved() ? null : e.getPosition(b.partial).add(e.getViewVector(b.partial).scale(0.9)).add(0, e.getBbHeight(), 0), 0.8F, 7, GRANREY, false);
            if (t == 8) { Vec3 from = s.p(0.9, 1.9, 0), to = s.end(15); ray(from, to, 0.8F, 8, GRANREY, false); CineFX.boom(to, 1.3F, GRANREY, true, false); }
            if (t == 15) { swoosh(s, BONE, 0.78, 3.2F, 0.4F, 1, 1); swoosh(s, BONE, -0.78, 3.2F, 0.4F, -1, 1); quake(s, 0.9F); }
         }
         case 23 -> { if (t == 14) { moon(s, h, s.end(17), 4.6F, 0, GOLD, 8, true); gouge(s.p(1, 0, 0), s.way, reach(s, 17), 1.4F); flames(s.p(1, 0, 0), 2.6F, GOLD); quake(s, 1.4F); } }
         case 24 -> {
            // five chains of his own blood; what they hold, the sword does not miss
            if (t == 6) { LivingEntity l = s.prey(18); Vec3 z = (l == null ? s.end(12) : l.position().add(0, 1, 0)); for (int i = 0; i < 5; i++) chain(s, s.p(-0.5, 1.5 + 0.25 * Math.sin(i * 2), (i - 2) * 0.35), z.add(round(i * 1.2566).scale(0.6)), 15); }
            if (t == 16) { moon(s, h, s.end(18), 3.6F, 0.8, MOON, 7, true); hang(s.end(18), 2.8F, 40, 0.8); quake(s, 1); }
         }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ the last word
   private static void end(S s, int t) {
      Vec3 foot = s.at, mid = foot.add(0, 1, 0), h = s.eye().add(s.look.scale(0.7));
      LivingEntity e = s.e;
      if (t == 1) { CineFX.aura(() -> e.isRemoved() ? null : e, 1.7F, 34, s.ink); if (near(s, 24)) CineFX.darken(s.f == 23 ? 0.55F : 0.9F, 38, s.f); floating(foot, 6, 34); }
      if (t == 23) quake(s, 2);
      switch (s.f) {
         case 18 -> {
            if (t == 4) veil(foot, 3.5F, 20);
            if (t == 23) { CineArt.mugetsu(foot, s.way, s.side, 13, 30); CineFX.boom(s.p(3, 0, 0), 3.4F, s.ink, false, false); }
         }
         case 23 -> {
            if (t == 3) fuse(e, 14);
            if (t == 15) CineFX.pillar(foot, 0.80F, 16, s.ink);
            if (t == 23) { Vec3 to = s.end(31); moon(s, h, to, 7.5F, 0.12, GOLD, 13, true); gouge(s.p(2, 0, 0), s.way, reach(s, 26), 2.0F); flames(s.p(1.5, 0, 0), 5, GOLD); shock(h, s.look, 9, 18, 0xFFFFFF, 0x7FC4FF); }
            if (t == 34) CineFX.boom(s.end(31), 4.5F, s.ink, true, true);
         }
         case 24 -> {
            // the red moon goes out behind him, the clones run back into the blade
            if (t == 2) CineArt.eclipse(b -> foot.add(s.way.scale(-26)).add(0, 21, 0), b -> 5.5F, 36, s.ink);
            if (t == 5 || t == 11) many(s, 9, t == 5 ? 6.5 : 3.6, 0xFF1626, 9);
            if (t == 17) { many(s, 9, 1.2, 0xFF1626, 6); inward(mid, 6, 8, s.ink); }
            if (t == 23) { Vec3 to = s.end(31); moon(s, h, to, 7.2F, 0.75, MOON, 13, true); hang(to.lerp(h, 0.35), 6.5F, 70, 0.75); flames(s.p(1.5, 0, 0), 5, BLACK); shock(h, s.look, 9, 18, 0xFFFFFF, 0xFF1626); }
            if (t == 34) CineFX.boom(s.end(31), 4.5F, s.ink, true, true);
         }
         default -> { if (t == 23) moon(s, h, s.end(31), 5, 0.3, paint(s), 13, true); }
      }
   }

   // ------------------------------------------------------------------ Aizen
   private static void orbitWave(S s, int t) {
      Vec3 h = s.eye().add(s.look.scale(0.6)), to = t == 9 ? s.end(22) : Vec3.ZERO;
      if (t == 2 && s.f != 41 && s.f != 42) charge(s, s.ink, 7, 0.8F);
      if (t != 9) return;
      switch (s.f) {
         case 41 -> { moon(s, h, to, 1.7F, 1.45, VIOLET, 7, false); cutline(s.p(2, 1.4, 0), 7, s, 0, VIOLET, 9); }
         case 42 -> { glass(s.p(1.1, 1.2, 0), 1.6F); CineFX.ghost(s.e, List.of(s.p(1.6, 0, 1.4), s.p(1.6, 0, -1.4)), 14, 0x5E38B4, 0.4F); moon(s, h, to, 1.6F, 0.7, VIOLET, 6, false); }
         case 43 -> { for (int i = 0; i < 4; i++) shock(h.add(s.look.scale(1 + 2.4 * i)), s.look, 1.6F + 0.7F * i, 12 + 2 * i, 0xFFFFFF, 0x8A3BFF); ray(h, to, 0.35F, 7, s.ink, false); quake(s, 0.5F); }
         case 44 -> { lance(s, VIOLET, 5.5F, 0.2); moon(s, h, to, 1.5F, 0.2, VIOLET, 7, false); }
         case 45 -> { ray(h, to, 0.75F, 8, s.ink, false); CineArt.shatter(h, 1.2F, 16, s.ink); CineFX.boom(to, 1.5F, s.ink, true, false); }
         case 46 -> { shock(h, s.look, 3.4F, 12, 0xFFFFFF, 0x8A3BFF); for (int i = 1; i <= 4; i++) CineFX.flash(h.lerp(to, i / 4.0), 1.6F, s.ink, 5 + i); CineFX.boom(to, 2.4F, s.ink, true, false); quake(s, 0.8F); }
         case 47 -> { moon(s, h, to, 4.4F, 0.05, VIOLET, 9, true); sheet(s.p(1, 0, 0), s.way, reach(s, 18), 4, VIOLET, 11); gouge(s.p(1, 0, 0), s.way, reach(s, 18), 1.3F); quake(s, 1.1F); }
         case 48 -> { LivingEntity l = s.prey(22); fragor(s, h, l != null && l.position().add(0, 1, 0).subtract(h).normalize().dot(s.look) > 0.96 ? l.position().add(0, 1, 0) : to); }
         default -> { ray(h, to, 1.0F, 9, IchigoFX.ink(49), true); CineFX.pillar(to, 0.75F, 24, s.ink); CineFX.boom(to, 2.6F, s.ink, true, false); quake(s, 1.1F); }
      }
   }

   private static void orbitCross(S s, int t) {
      String k = Blows.of(s.f, "cross", t);
      if (k == null) return;
      blow(s, k, t == 13 ? 3 : 1, "cross", t);
      if (t != 13) return;
      Vec3 h = s.eye();
      LivingEntity l = s.prey(6);
      switch (s.f) {
         case 41 -> { for (int i = 0; i < 2; i++) cutline(s.p(2.4, 1.2, 0), 9, s, i, VIOLET, 14); if (l != null) CineArt.blood(l.position().add(0, 1, 0), 1.6F, s.ink); }
         case 42 -> { if (l != null) { CineArt.blood(l.position().add(0, 1, 0), 1.2F, s.ink); CineFX.ghost(s.e, List.of(l.position().add(s.way.scale(1.4))), 9, 0x5E38B4, 0.4F); } }
         case 43, 49 -> { Vec3 at = s.there(14, 5); press(at, 3, 16); CineFX.boom(at, 2.0F, s.ink, true, false); quake(s, 0.8F); }
         case 44 -> { moon(s, h, h.add(s.way.scale(reach(s, 14))), 2.0F, 0.785, VIOLET, 7, false); moon(s, h, h.add(s.way.scale(reach(s, 14))), 2.0F, -0.785, VIOLET, 7, false); }
         case 45 -> { for (int i = 0; i < 6; i++) cutline(s.p(2.2, 1.2, 0).add(CineFX.ball().scale(1.2)), 6, s, i, VIOLET, 9); many(s, 5, 2.6, 0xEFE9FF, 7); }
         case 46 -> { for (LivingEntity x : s.around(14)) if (x.position().subtract(s.at).normalize().dot(s.way) > 0.8) dissolve(x, 26, 1.2F); }
         case 47 -> { shards(s.p(2.4, 1.2, 0), 2.6F, 20); ring(s, VIOLET, 0.1, 4.6F, 0.3F); }
         case 48 -> jaws(s.there(14, 4).add(0, 1.2, 0), 2.6F, 16);
         default -> {}
      }
   }

   private static void orbitBurst(S s, int t) {
      Vec3 foot = s.at, mid = foot.add(0, 1, 0);
      LivingEntity e = s.e;
      float r = (float)Nine.radius(s.f);
      if (t == 1 && s.f != 41 && s.f != 42 && s.f != 44) CineFX.aura(() -> e.isRemoved() ? null : e, 1.1F, 22, s.ink);
      switch (s.f) {
         case 41, 44 -> { if (t == 9) danku(s, 16); if (t == 12) { shock(s.p(1.7, 1.3, 0), s.way, 4, 12, 0xFFFFFF, 0xA765FF); quake(s, 0.4F); } }
         case 42 -> { if (t == 4) { glass(mid, 1.8F); many(s, 7, 3.6, 0x5E38B4, 16); } if (t == 12 || t == 19) { many(s, 7, t == 12 ? 2.6 : 4.6, 0x5E38B4, 10); for (int i = 0; i < 6; i++) cutline(mid.add(CineFX.ball().scale(2.4)), 4, s, i, VIOLET, 8); } }
         case 43 -> { if (t == 4) floating(foot, r, 26); if (t >= 3 && t <= 11 && t % 2 == 1) inward(mid, r, 7, s.ink); if (t == 12) { press(foot, r, 22); quake(s, 1); } }
         case 45 -> { if (t == 6) eggshell(e, 6, false); if (t == 12) { eggshell(e, 26, true); CineFX.pillar(foot, 0.45F, 18, s.ink); CineFX.boom(foot, 2.2F, s.ink, true, false); shock(mid, UP, 9, 15, 0xFFFFFF, 0xE3ECFF); quake(s, 1.2F); } }
         case 46 -> { if (t == 2) floating(foot, r, 34); if (t == 12) { shock(mid, UP, r + 2, 16, 0xFFFFFF, 0x8A3BFF); for (LivingEntity l : s.around(r)) dissolve(l, 22, 1); } if (t == 19) { CineFX.boom(foot, 3.2F, s.ink, true, false); quake(s, 1.2F); } }
         case 47 -> { if (t == 12) { wall(foot, r * 0.5F, VIOLET, 22); flames(foot, r * 0.45F, VIOLET); shards(mid, r, 26); shock(mid, UP, r + 3, 18, 0xFFFFFF, 0xC27BFF); quake(s, 1.1F); } }
         case 48 -> { if (t == 6) for (int i = 0; i < 6; i++) jaws(mid.add(round(i * 1.0472).scale(r * 0.75)), 1.7F, 15); if (t == 12 || t == 19) { CineFX.boom(foot, t == 12 ? 2 : 3.2F, s.ink, true, false); quake(s, 1.2F); } }
         default -> { if (t == 8) sphere(e, r, 18); if (t == 12) { press(foot, r, 22); for (LivingEntity l : s.around(r)) dissolve(l, 18, 0.9F); quake(s, 0.9F); } }
      }
   }

   private static void orbitGrip(S s, int t) {
      if (t != 6 && t != 8) return;
      LivingEntity l = s.prey(7);
      Vec3 at = l == null ? s.p(2, 0, 0) : l.position(), mid = at.add(0, 1, 0), palm = s.p(1.0, 1.4, -0.25);
      if (t == 6) { if (s.f == 42 || s.f == 44) { CineFX.vanish(s.at.add(0, 1, 0), 0.8F, s.ink); CineFX.ghost(s.e, List.of(at.add(s.way.scale(1.3))), 14, 0x5E38B4, 0.4F); } else if (s.f == 47) shards(mid, 1.6F, 16); return; }
      switch (s.f) {
         case 41 -> { CineFX.flash(palm, 0.6F, s.ink, 5); shock(palm, s.way, 2.2F, 12, 0xFFFFFF, 0xA765FF); shock(palm, s.way, 5.0F, 18, 0xFFFFFF, 0xCFC0FF); gouge(s.p(-0.8, 0, 0.6), s.way.scale(-1), 3, 0.5F); gouge(s.p(-0.8, 0, -0.6), s.way.scale(-1), 3, 0.5F); }
         case 42, 44 -> { if (l != null) CineArt.blood(mid, 1.0F, s.ink); lanceAt(at.add(s.way.scale(1.2)).add(0, 1.2, 0), s.way.scale(-1), 2.6F, VIOLET); if (s.f == 42) glass(mid, 1.2F); }
         case 43 -> { press(at, 2.2, 22); quake(s, 0.5F); }
         case 45, 46 -> { shock(mid, s.way, 2.6F, 10, 0xFFFFFF, 0xCFC0FF); if (l != null && s.f == 46) dissolve(l, 30, 1.0F); else CineFX.sparks(mid, 1.3F, s.ink); }
         case 47 -> { claw(s, VIOLET, 1, 2.2F); if (l != null) CineArt.blood(mid, 1.8F, s.ink); }
         case 48 -> jaws(mid, 2.0F, 14);
         default -> CineFX.coffin(at, 24, 0.85, 2.7);
      }
   }

   private static void orbitArt(S s, int t) {
      Vec3 foot = s.at, mid = foot.add(0, 1, 0);
      LivingEntity e = s.e, l = t == 14 ? s.prey(15) : null;
      switch (s.f) {
         case 41, 49 -> {
            // "shatter": the world is a sheet of water, then a sheet of glass
            if (t == 4) ripple(foot, 9, 34);
            if (t == 14) { glass(s.p(1.2, 1.3, 0), 2.6F); for (LivingEntity x : s.around(10)) { glass(x.position().add(0, 1.2, 0), 1.3F); CineArt.butterflies(b -> x.isRemoved() ? null : x.getPosition(b.partial).add(0, 1, 0), 1.6F, 46, s.ink); } }
         }
         case 42 -> { if (t >= 10 && t <= 13) CineFX.ghost(e, null, 14, 0x5E38B4, 0.4F); if (t == 14) for (int i = 0; i < 5; i++) cutline(foot.add(s.way.scale(-1.0 * i)).add(0, 1.2, 0), 3.6, s, i, VIOLET, 11); }
         case 43 -> { if (t == 3) floating(foot, 6, 34); if (t == 14) { CineFX.pillar(foot, 0.55F, 24, s.ink); for (LivingEntity x : s.around(7)) press(x.position(), 1.8, 22); shock(mid, UP, 9, 18, 0xFFFFFF, 0x8A3BFF); quake(s, 1.2F); } }
         case 44 -> { if (t == 6) ripple(foot, 6, 24); if (t == 14 && l != null) { glass(l.position().add(0, 1.2, 0), 2.0F); CineFX.ghost(e, List.of(l.position().add(s.way.scale(1.4))), 18, 0x5E38B4, 0.4F); } }
         case 45 -> { if (t == 4) eggshell(e, 60, false); if (t == 14) { CineFX.aura(() -> e.isRemoved() ? null : e, 1.0F, 50, s.ink); shock(mid, UP, 5, 14, 0xFFFFFF, 0xE3ECFF); } }
         case 46 -> { if (t == 14 && l != null) { dissolve(l, 40, 1.5F); for (LivingEntity x : s.around(16)) if (x != l && x.distanceToSqr(l) < 30) dissolve(x, 30, 1.0F); shock(l.position().add(0, 1, 0), UP, 5, 14, 0xFFFFFF, 0x8A3BFF); } }
         case 47 -> { if (t == 14) { shards(mid, 3.4F, 30); wall(foot, 2.4F, VIOLET, 20); shock(foot.add(0, 0.3, 0), UP, 8, 16, 0xFFFFFF, 0xC27BFF); for (int i = 0; i < CineFX.amount(26); i++) CineFX.puff(mid.add(CineFX.ball().scale(2)), CineFX.ball().scale(0.06).add(0, 0.05, 0), 0.14F, 0.0F, 34, 0xF4ECFF, 0.8F); } }
         case 48 -> { if (t == 5) for (int i = 0; i < 6; i++) { Vec3 q = mid.add(s.side.scale((i % 2 == 0 ? 1 : -1) * (1.6 + 0.5 * (i / 2)))).add(0, 0.2 + (i / 2) * 0.9, 0); Vec3 z = q.add(s.way.scale(3.5)); CineFX.add(20, (b, a) -> CineArt.jaw(b, q.lerp(z, Mth.sin(Math.min(1, a / 18) * 3.14F)), s.way, a * 1.6F, 1.0F, s.ink, Math.min(1, a / 4) * Mth.clamp((20 - a) / 4, 0, 1))); } if (t == 14) { shock(mid, UP, 8, 14, 0xFFFFFF, 0xA24BFF); quake(s, 1); } }
         default -> {}
      }
   }

   private static void orbitEnd(S s, int t) {
      LivingEntity e = s.e;
      if (t == 1) { if (near(s, 24)) CineFX.darken(0.7F, 36, s.f); if (s.f >= 43) CineFX.aura(() -> e.isRemoved() ? null : e, 1.3F, 34, s.ink); }
      if (t != 6 && t != 12 && t != 14 && t < 18) return;
      Vec3 at = s.there(18, 6), mid = at.add(0, 1, 0);
      boolean beat = Nine.finalBeat(s.f, t);
      if (beat) quake(s, 0.8F);
      switch (s.f) {
         case 41 -> {
            if (t == 6) ripple(at, 9, 34);
            if (t == 14) around(e, at, 8, 4.2, 0x5E38B4, 14);
            if (beat) { for (int i = 0; i < 3; i++) cutline(mid, 12, s, i * 3 + t, VIOLET, 12); CineArt.blood(mid, 1.6F, s.ink); if (t == 26) glass(mid, 3.4F); }
         }
         case 42 -> { if (t == 14) around(e, at, 5, 3.4, 0x5E38B4, 14); if (t == 18) glass(mid, 2.2F); if (t == 26) { lanceAt(mid.add(0, 0.3, 0).subtract(s.way.scale(1.8)), s.way, 5.5F, VIOLET); glass(mid, 3.0F); CineArt.blood(mid, 2.2F, s.ink); shock(mid, s.way, 5, 13, 0xFFFFFF, 0xA765FF); } }
         case 43 -> { if (t == 6) CineFX.coffin(at, 21, 1.5, 4.6); if (beat) spears(mid, t == 26 ? 16 : 8, 12); if (t == 26) { CineArt.shatter(mid.add(0, 1, 0), 4, 30, s.ink); CineFX.boom(at, 3.4F, s.ink, true, false); CineArt.blood(mid, 2, s.ink); } }
         case 44 -> { if (t == 14) { glass(mid, 2); around(e, at, 4, 2.6, 0x5E38B4, 18); } if (beat) { double a = t * 1.3; lanceAt(mid.add(round(a).scale(2)), round(a).scale(-1), 4, VIOLET); CineArt.blood(mid, 1.1F, s.ink); } if (t == 29) glass(mid, 2.6F); }
         case 45 -> { if (t == 12 || t == 19 || t == 26) { around(e, at, 6, t == 26 ? 1.8 : 3.4, 0xEFE9FF, 7); for (int i = 0; i < 7; i++) cutline(mid.add(CineFX.ball()), 8, s, i + t, VIOLET, 9); } if (t == 26) { CineFX.boom(at, 3.6F, s.ink, true, false); shock(mid, UP, 10, 18, 0xFFFFFF, 0xE3ECFF); CineArt.shatter(mid, 3, 26, s.ink); } }
         case 46 -> {
            // what is thrown at him goes off in his hand, and he is still there
            if (t == 6) floating(at, 7, 34);
            if (t == 14) inward(mid, 7, 12, s.ink);
            if (t == 26) { CineFX.explode(at, 3.0F, s.ink); CineFX.pillar(at, 1.00F, 24, s.ink); }
            if (t == 32) { CineFX.boom(at, 5.5F, s.ink, true, true); shock(mid, UP, 15, 22, 0xFFFFFF, 0x8A3BFF); for (LivingEntity l : s.around(20)) if (l.distanceToSqr(at) < 50) dissolve(l, 30, 1.4F); }
         }
         case 47 -> { if (t == 6) CineFX.coffin(at, 31, 2.9, 8.5); if (beat) spears(mid.add(0, 1.6, 0), 14, 12); if (t == 34) { CineArt.shatter(mid.add(0, 2, 0), 7, 34, s.ink); CineFX.boom(at, 4.8F, s.ink, true, true); shards(mid, 6, 26); } }
         case 48 -> ultrafragor(s, at, t);
         case 49 -> { if (t == 6) { gouge(at.add(-6, 0, 0), new Vec3(1, 0, 0), 12, 1.6F); gouge(at.add(0, 0, -6), new Vec3(0, 0, 1), 12, 1.6F); } if (t == 14) CineFX.dragons(at, 24, s.ink); if (beat) CineFX.boom(at.add(CineFX.r() * 4, 0, CineFX.r() * 4), 2.6F, s.ink, true, false); if (t == 34) CineFX.boom(at, 5.0F, s.ink, true, true); }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ Denji's iron
   private static void hook(S s, int t) {
      if (t != 4 && t != 12) return;
      LivingEntity e = s.e, l = s.prey(12);
      if (t == 12) { grind(s, 1.4F); return; }
      Vec3 miss = s.end(9);
      CineArt.line(b -> e.isRemoved() ? null : hand(e, b.partial), b -> l == null || l.isRemoved() ? miss : l.getPosition(b.partial).add(0, l.getBbHeight() * 0.55, 0), 11, 0.1F, true, 0xB9BEC6, 0x3A3D44, l != null);
   }

   /** the blade of his arm, let go on its chain */
   private static void thrownSaw(S s, int t) {
      if (t != 5) return;
      LivingEntity e = s.e;
      Vec3 from = s.eye(), to = s.end(16);
      Function<CineFX.Brush, Vec3> tip = b -> from.lerp(to, Math.min(1, b.clock / 9));
      CineFX.add(13, (b, a) -> {
         b.clock = a;
         Vec3 q = tip.apply(b);
         float out = Mth.clamp((13 - a) / 4, 0, 1);
         for (int i = 0; i < 14; i++) {
            double an = i * 0.4488 + a * 1.6;
            Vec3 d = s.side.scale(Math.cos(an) * 0.25).add(s.look.scale(Math.cos(an) * 0.6)).add(0, Math.sin(an) * 0.62, 0);
            CineArt.tri(b, q.add(d), 0.16F, (float)an, i % 2 == 0 ? 0xDDE3EA : 0x8E0A08, out);
         }
         b.board(CineFX.GLOW, q, 1.0F, 0, 0xFF5A14, out * 0.6F);
         Vec3 h = hand(e, b.partial);
         b.ribbon(CineFX.STREAK, h, q, 0.07F, 0.07F, 0xC8CDD4, out * 0.9F, out * 0.9F);
      });
   }

   private static void grind(S s, float w) {
      for (int i = 0; i < CineFX.amount(5 * w); i++) CineFX.spark(s.at.add(s.side.scale(i % 2 == 0 ? 0.6 : -0.6)).add(0, 0.12, 0), s.way.scale(-0.2 - CineFX.R.nextDouble() * 0.3).add(CineFX.r() * 0.12, 0.1 + CineFX.R.nextDouble() * 0.2, CineFX.r() * 0.12), 0.035F, 1.7F, 8 + CineFX.R.nextInt(7), i % 3 == 0 ? 0xFFFFFF : 0xFF8A3C, 0.03F);
   }

   // ------------------------------------------------------------------ brushes
   private static Vec3 round(double a) { return new Vec3(Math.cos(a), 0, Math.sin(a)); }
   private static void shock(Vec3 at, Vec3 n, float size, int life, int hot, int cool) { CineFX.shock(at, n, size, life, hot, cool); }
   private static boolean near(S s, double d) { return MC.player != null && s.e.distanceToSqr(MC.player) < d * d; }
   static void quake(S s, float p) { if (near(s, 26)) Cinema.quake(p * (float)Mth.clamp(1.2 - Math.sqrt(s.e.distanceToSqr(MC.player)) / 26, 0.1, 1), 8 + (int)(4 * p)); }
   private static double reach(S s, double far) {
      Vec3 a = s.at.add(0, 1, 0);
      return Math.max(1.2, s.e.level().clip(new ClipContext(a, a.add(s.way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s.e)).getLocation().distanceTo(a));
   }

   private static void dust(Vec3 at, int n, float size) {
      int c = CineFX.dust(CineFX.ground(at), at);
      for (int i = 0; i < CineFX.amount(n); i++) CineFX.puff(at.add(CineFX.r() * 0.5, 0.15, CineFX.r() * 0.5), new Vec3(CineFX.r() * 0.08, 0.03 + 0.05 * CineFX.R.nextDouble(), CineFX.r() * 0.08), 0.35F * size, 0.045F, 14 + CineFX.R.nextInt(10), c, 0.5F);
   }

   private static void embers(S s, int n, int color) {
      for (int i = 0; i < CineFX.amount(n); i++) CineFX.flame(s.p(1.4 + CineFX.r() * 0.7, 1.1 + CineFX.r() * 0.6, CineFX.r() * 1.3), s.way.scale(0.05).add(0, 0.05 + 0.08 * CineFX.R.nextDouble(), 0), 0.24F, 0.008F, 9 + CineFX.R.nextInt(8), color, IchigoFX.mix(color, 0, 0.6F), 0.7F);
   }

   private static void smoke(S s, int n, int dark, int hot) {
      for (int i = 0; i < CineFX.amount(n); i++) {
         Vec3 q = s.p(1.1 + CineFX.r() * 0.8, 1.0 + CineFX.r() * 0.6, CineFX.r() * 1.2), v = s.way.scale(0.04).add(CineFX.r() * 0.03, 0.05 + 0.07 * CineFX.R.nextDouble(), CineFX.r() * 0.03);
         if (i % 2 == 0) CineFX.puff(q, v, 0.26F, 0.03F, 12 + CineFX.R.nextInt(8), dark, 0.75F); else CineFX.flame(q, v, 0.26F, 0.01F, 9 + CineFX.R.nextInt(6), hot, dark, 0.7F);
      }
   }

   /** knuckles meeting something: a hard white star and the air it pushes */
   private static void fist(S s, Vec3 at, float p) {
      Hit.star(at, s.way, 0.5F * p, 5, 11, Hit.rim(s.f));
      CineFX.add(6, (b, t) -> {
         float a = 1 - t / 6;
         for (int i = 0; i < 9; i++) {
            double an = i * 0.698 + 0.2 * IchigoFX.hash(i);
            Vec3 d = s.side.scale(Math.cos(an)).add(0, Math.sin(an), 0).add(s.way.scale(0.35));
            b.ribbon(CineFX.STREAK, at.add(d.scale(p * (0.35 + 0.22 * t))), at.add(d.scale(p * (0.7 + 0.34 * t) + 0.2)), 0.07F * a, 0, i % 3 == 0 ? s.ink.glow() : 0xFFFFFF, a, 0);
         }
      });
      shock(at, s.way, 1.0F + p, 7, 0xFFFFFF, 0xDDE4EA);
   }

   /** the path of one cut, painted as it is made */
   private static void swoosh(S s, Paint c, double tilt, float size, float wide, double dir, double span) {
      Vec3 mid = s.p(0.35, 1.18, 0), way = s.way.add(0, s.look.y * 0.6, 0).normalize(), h = s.side.scale(Math.cos(tilt)).add(0, Math.sin(tilt), 0);
      arc(mid, way, h.scale(dir), size, wide, 1.75 * span, 7, c, s.own);
   }

   private static void ring(S s, Paint c, double tilt, float size, float wide) {
      Vec3 h = s.side.scale(Math.cos(tilt)).add(0, Math.sin(tilt), 0);
      arc(s.p(0, 1.12, 0), s.way, h, size, wide, 3.1, 9, c, s.own);
   }

   private static void arc(Vec3 mid, Vec3 way, Vec3 h, float size, float wide, double span, int life, Paint c, boolean own) {
      int n = (int)(13 * span);
      CineFX.add(life, (b, t) -> {
         // the head runs ahead, the tail burns away behind it
         double head = Math.min(1, (t + 1.2) / 2.6), tail = Mth.clamp((t - 1.4) / (life - 1.8), 0, 1);
         float fade = Mth.clamp((life - t) / 3, 0, 1) * (own ? 0.75F : 1);
         Vec3 lp = null, lo = null, li = null;
         for (int i = 0; i <= n; i++) {
            double k = tail + (head - tail) * i / n, an = (1 - 2 * k) * span * 0.86;
            double thin = Math.pow(Math.sin(Math.PI * Mth.clamp(i / (double)n, 0.0, 1.0)), 0.7) * wide * (1 + 0.6 * size / 2.4);
            Vec3 d = way.scale(Math.cos(an)).add(h.scale(Math.sin(an))), p = mid.add(d.scale(size)), o = mid.add(d.scale(size + thin * 0.35)), in = mid.add(d.scale(size - thin));
            if (lp != null) {
               b.ribbon(CineFX.STREAK, lp, p, wide * 2.6F, wide * 2.6F, c.glow, fade * 0.55F, fade * 0.55F);
               if (c.dark) { b.solid(lo, o, in, li, c.body, fade); b.ribbon(CineFX.STREAK, lo, o, wide * 0.34F, wide * 0.34F, c.core == 0 ? c.glow : c.core, fade, fade); b.ribbon(CineFX.STREAK, li, in, wide * 0.26F, wide * 0.26F, c.glow, fade, fade); }
               else { b.solid(lo, o, in, li, c.body, fade * 0.55F); b.ribbon(CineFX.STREAK, lo, o, wide * 0.6F, wide * 0.6F, c.inner, fade, fade); b.ribbon(CineFX.STREAK, lo, o, wide * 0.28F, wide * 0.28F, c.core, fade, fade); }
            }
            if (lp != null) {
               // the brush was not quite full: ink along the inside, and hairs of it that run on after the stroke
               Vec3 e0 = li.subtract(mid).normalize(), e1 = in.subtract(mid).normalize();
               float edge = (float)(0.10 * thin + 0.008);
               b.solid(li, in, in.subtract(e1.scale(edge)), li.subtract(e0.scale(edge)), 0x07060A, fade * 0.9F);
               for (int j = 0; j < 3; j++) {
                  if (IchigoFX.hash(i / 3 * 7 + j * 31) < 0.4F) continue;
                  double r = thin * (0.45 + 0.42 * j) + 0.05, w = 0.014 + 0.012 * wide;
                  b.solid(li.subtract(e0.scale(r)), in.subtract(e1.scale(r)), in.subtract(e1.scale(r + w)), li.subtract(e0.scale(r + w)), j == 1 ? 0xFFFFFF : c.dark ? 0x07060A : c.glow, fade * (0.85F - 0.2F * j));
               }
            }
            lp = p; lo = o; li = in;
         }
      });
   }

   private static void lance(S s, Paint c, float len, double off) { lanceAt(s.p(0.5, 1.25, off), s.way.add(0, s.look.y * 0.8, 0).normalize(), len, c); }

   private static void lanceAt(Vec3 from, Vec3 way, float len, Paint c) {
      CineFX.add(8, (b, t) -> {
         float a = Mth.clamp((8 - t) / 5, 0, 1), k = IchigoFX.ease(t / 2.5F);
         Vec3 z = from.add(way.scale(len * k)), m = from.add(way.scale(len * 0.25 * Math.min(1, t / 6)));
         b.ribbon(CineFX.STREAK, m, z, 0.16F, 0.42F * a, c.glow, 0, a);
         if (c.dark) b.ribbon(CineFX.SMOKE, m, z, 0.05F, 0.2F * a, c.body, a, a);
         b.ribbon(CineFX.STREAK, m, z, 0.04F, 0.15F * a, c.core == 0 ? c.glow : c.core, a * 0.4F, a);
         b.board(CineFX.FLARE, z, 0.7F * a, 0.5F, 0xFFFFFF, a);
      });
      shock(from.add(way.scale(len * 0.62)), way, 1.2F, 8, 0xFFFFFF, c.glow);
   }

   private static void claw(S s, Paint c, double dir, float size) {
      Vec3 mid = s.p(0.3, 1.2, 0), h = s.side.scale(dir * 0.72).add(0, 0.72, 0);
      for (int i = -1; i <= 1; i++) arc(mid.add(0, i * 0.3, 0).add(s.side.scale(-dir * i * 0.22)), s.way, h, size + 0.12F * Math.abs(i), 0.13F, 1.25, 7, c, s.own);
   }

   /** one clean line, as long as it likes */
   private static void cutline(Vec3 at, double len, S s, int seed, Paint c, int life) {
      double a = seed == 0 ? 0.04 : IchigoFX.hash(seed * 7 + 3) * 3.14;
      Vec3 d = s.side.scale(Math.cos(a)).add(0, Math.sin(a), 0).add(s.way.scale(seed == 0 ? 0 : (IchigoFX.hash(seed + 31) - 0.5) * 0.8)).normalize();
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / 2), o = Mth.clamp((life - t) / (life * 0.7F), 0, 1);
         Vec3 p = at.add(d.scale(-len * 0.5)), q = at.add(d.scale(len * (k - 0.5)));
         Vec3 m = p.lerp(q, 0.5);
         b.ribbon(CineFX.STREAK, p, m, 0, 0.3F * o, c.glow, 0, o);
         b.ribbon(CineFX.STREAK, m, q, 0.3F * o, 0, c.glow, o, 0);
         if (c.dark) { b.ribbon(CineFX.SMOKE, p, m, 0, 0.12F * o, 0, o, o); b.ribbon(CineFX.SMOKE, m, q, 0.12F * o, 0, 0, o, o); }
         else { b.ribbon(CineFX.STREAK, p, m, 0, 0.08F * o, 0xFFFFFF, o, o); b.ribbon(CineFX.STREAK, m, q, 0.08F * o, 0, 0xFFFFFF, o, o); }
      });
   }

   private static void moon(S s, Vec3 from, double range, float size, double lean, Paint c, int life, boolean trench) { moon(s, from, s.end(range), size, lean, c, life, trench); }

   /** a crescent that travels: the Getsuga itself. Two blocks a tick, as the server has it. */
   private static void moon(S s, Vec3 from, Vec3 to, float size, double lean, Paint c, int life, boolean trench) {
      Vec3 line = to.subtract(from);
      double far = line.length();
      if (far < 0.4) return;
      Vec3 way = line.scale(1 / far), x = way.cross(UP), side = (x.lengthSqr() < 0.001 ? s.side : x).normalize(), up = side.cross(way).normalize(), h = up.scale(Math.cos(lean)).add(side.scale(Math.sin(lean)));
      int fly = Math.max(2, (int)Math.min(life, far / 2 + 1));
      CineFX.add(fly + 5, (b, t) -> {
         float k = Math.min(1, (t + 0.4F) / fly), out = Mth.clamp((fly + 5 - t) / 5, 0, 1), z = size * (0.42F + 0.58F * IchigoFX.ease(t / 4));
         Vec3 mid = from.lerp(to, k);
         shape(b, mid, way, h, z, c, out, t);
         b.board(CineFX.GLOW, mid, z * 1.5F, 0, c.glow, out * (c == VOID ? 0.15F : 0.38F));
      }, () -> {});
      int[] n = {0};
      int lit = CineFX.dust(CineFX.ground(from), from);
      CineFX.add(fly, (b, t) -> {}, () -> {
         Vec3 mid = from.lerp(to, Math.min(1, ++n[0] / (double)fly));
         for (int i = 0; i < CineFX.amount(3 + size); i++) {
            Vec3 q = mid.add(h.scale(CineFX.r() * size)).subtract(way.scale(CineFX.R.nextDouble() * size * 0.6));
            if (c.dark && i % 2 == 0) CineFX.puff(q, way.scale(0.12).add(CineFX.ball().scale(0.04)), 0.22F * size * 0.5F, 0.02F, 9 + CineFX.R.nextInt(7), 0x050205, 0.8F);
            else CineFX.flame(q, way.scale(0.14).add(CineFX.ball().scale(0.05)), 0.2F * size * 0.5F, 0.01F, 8 + CineFX.R.nextInt(7), c.dark ? c.glow : c.inner, c.glow, 0.75F);
         }
         if (trench) {
            Vec3 g = new Vec3(mid.x, s.at.y, mid.z);
            BlockState st = CineFX.ground(g);
            if (n[0] % 2 == 0) CineFX.chunk(st, g.add(CineFX.r() * 0.4, 0.2, CineFX.r() * 0.4), new Vec3(CineFX.r() * 0.16, 0.28 + 0.2 * CineFX.R.nextDouble(), CineFX.r() * 0.16), 0.12F + 0.2F * CineFX.R.nextFloat(), 40);
            CineFX.puff(g.add(CineFX.r() * 0.5, 0.2, CineFX.r() * 0.5), new Vec3(CineFX.r() * 0.07, 0.07, CineFX.r() * 0.07), 0.5F, 0.05F, 20, lit, 0.45F);
         }
      });
      if (far < 19) CineFX.add(fly, (b, t) -> {}, () -> { if (n[0] == fly - 1) { CineFX.boom(to, Math.min(2.6F, 0.9F + size * 0.35F), s.ink, true, false); } });
   }

   private static void shape(CineFX.Brush b, Vec3 mid, Vec3 way, Vec3 h, float z, Paint c, float out, float t) {
      for (int layer = 0; layer < 4; layer++) {
         int col = layer == 0 ? c.glow : layer == 1 ? c.body : layer == 2 ? c.inner : c.core;
         if (layer == 3 && c.dark) break;
         float outer = layer == 0 ? 1.1F : 1.0F, deep = layer == 0 ? 0.72F : layer == 1 ? 0.52F : layer == 2 ? 0.32F : 0.12F, a = out * (layer == 0 ? 0.42F : 0.96F);
         Vec3 lo = null, li = null;
         for (int i = 0; i <= 28; i++) {
            double an = (i / 28.0 * 2 - 1) * 1.45, cs = Math.cos(an);
            // the back edge is torn like a flame, the front is a razor
            double thick = deep * Math.pow(Math.max(0, cs), 0.75) * (layer < 2 ? 0.86 + 0.34 * IchigoFX.hash(i * 3 + (int)(t * 1.3)) : 1);
            Vec3 o = mid.add(way.scale(cs * z * outer - z * 0.5)).add(h.scale(Math.sin(an) * z * 1.32 * outer)), in = mid.add(way.scale((cs - thick) * z * outer - z * 0.5)).add(h.scale(Math.sin(an) * z * 1.32 * outer * (1 - thick * 0.22)));
            if (lo != null) {
               b.solid(lo, o, in, li, col, a);
               if (layer == 1 && c.dark) { b.ribbon(CineFX.STREAK, lo, o, 0.1F + 0.045F * z, 0.1F + 0.045F * z, c.core == 0 ? c.glow : c.core, out, out); b.ribbon(CineFX.STREAK, li, in, 0.07F + 0.035F * z, 0.07F + 0.035F * z, c.glow, out * 0.9F, out * 0.9F); }
               if (layer == 3) b.ribbon(CineFX.STREAK, lo, o, 0.07F + 0.03F * z, 0.07F + 0.03F * z, c.core, out, out);
            }
            lo = o;
            li = in;
         }
      }
   }

   /** the black moon it leaves hanging in the sky */
   private static void hang(Vec3 at, float size, int life, double lean) {
      CineFX.add(life, (b, t) -> {
         float a = Math.min(1, t / 6) * Mth.clamp((life - t) / 12, 0, 1);
         Vec3 r = new Vec3(b.right), u = new Vec3(b.up), way = r.scale(Math.cos(lean)).add(u.scale(Math.sin(lean))), h = u.scale(Math.cos(lean)).subtract(r.scale(Math.sin(lean)));
         shape(b, at.add(0, size * 0.6, 0), way, h, size * (0.8F + 0.2F * IchigoFX.ease(t / 10)), MOON, a, t * 0.2F);
      });
   }

   private static void coil(Vec3 from, Vec3 to, int color, int life) {
      Vec3 d = to.subtract(from), n = d.normalize(), x = n.cross(UP), sx = (x.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : x).normalize(), sy = sx.cross(n);
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / 6, 0, 1), k = Math.min(1, t / 8);
         Vec3 l = null;
         for (int i = 0; i <= 50; i++) {
            double q = i / 50.0 * k, an = q * d.length() * 1.1 - t * 0.5, r = 0.25 + 0.4 * q;
            Vec3 p = from.add(d.scale(q)).add(sx.scale(Math.cos(an) * r)).add(sy.scale(Math.sin(an) * r));
            if (l != null) { b.ribbon(CineFX.SMOKE, l, p, 0.1F, 0.1F, 0x050205, a * 0.9F, a * 0.9F); b.ribbon(CineFX.STREAK, l, p, 0.08F, 0.08F, color, a, a); }
            l = p;
         }
      });
   }

   /** a black bar spinning like a propeller */
   private static void bar(Vec3 from, Vec3 to, float size, int life, Paint c, int seed, boolean back) {
      Vec3 way = to.subtract(from).normalize(), x = way.cross(UP).normalize(), y = x.cross(way);
      CineFX.add(life, (b, t) -> {
         double k = t / life; if (back) k = 1 - Math.abs(2 * k - 1);
         float a = Math.min(1, t / 1.5F) * Mth.clamp((life - t) / 2, 0, 1);
         Vec3 mid = from.lerp(to, k);
         for (int j = 0; j < 2; j++) {
            double an = t * 1.25 + seed + j * Math.PI / 2;
            Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an))), e = x.scale(-Math.sin(an)).add(y.scale(Math.cos(an))).scale(size * 0.15);
            Vec3 p = mid.add(d.scale(size)), q = mid.subtract(d.scale(size));
            b.solid(p.add(e), p.subtract(e), q.subtract(e), q.add(e), c.body, a);
            for (Vec3 v : new Vec3[]{e, e.scale(-1)}) b.ribbon(CineFX.STREAK, p.add(v), q.add(v), 0.07F * size + 0.03F, 0.07F * size + 0.03F, c.glow, a, a);
            // the hook at each end: a manji, not a cross
            b.solid(p.add(e), p.add(e.scale(4)), p.add(e.scale(4)).subtract(d.scale(size * 0.28)), p.add(e).subtract(d.scale(size * 0.28)), c.body, a);
            b.solid(q.subtract(e), q.subtract(e.scale(4)), q.subtract(e.scale(4)).add(d.scale(size * 0.28)), q.subtract(e).add(d.scale(size * 0.28)), c.body, a);
            b.ribbon(CineFX.STREAK, p.add(e.scale(4)), p.add(e.scale(4)).subtract(d.scale(size * 0.28)), 0.07F, 0.07F, c.glow, a, a);
            b.ribbon(CineFX.STREAK, q.subtract(e.scale(4)), q.subtract(e.scale(4)).add(d.scale(size * 0.28)), 0.07F, 0.07F, c.glow, a, a);
         }
         b.disc(CineFX.RING, mid, way, size * 1.15F, (float)t, c.glow, a * 0.8F);
      });
   }

   private static void bars(S s, int n) {
      Vec3 from = s.eye().add(s.look.scale(0.8)), to = s.end(20);
      for (int i = 0; i < n; i++) { Vec3 o = s.side.scale(Math.cos(i * 1.0472)).add(0, Math.sin(i * 1.0472), 0); bar(from.add(o.scale(0.5)), to.add(o.scale(1.8)), 0.85F, 11, BAR, i, false); }
      shock(from, s.look, 2.8F, 9, 0xFFFFFF, 0xE8142C);
      quake(s, 0.5F);
   }

   private static void boomerang(S s, double far) {
      Vec3 from = s.p(0.6, 1.2, 0), to = s.p(far, 1.2, 0);
      bar(from, to, 1.6F, 13, BAR, 0, true);
      shock(from, s.way, 2.2F, 8, 0xFFFFFF, 0xE8142C);
   }

   /** the glow under a Fullbringer's feet when the ground itself pushes */
   private static void bringer(S s, float w) {
      Vec3 at = s.at.add(0, 0.06, 0);
      CineFX.add(9, (b, t) -> {
         float a = 1 - t / 9;
         for (int i = -1; i <= 1; i += 2) { Vec3 q = at.add(s.side.scale(i * 0.18)); b.disc(CineFX.RING, q, UP, w * (0.3F + 0.09F * t), t * 0.2F, 0xC8FF9A, a); b.disc(CineFX.GLOW, q, UP, w * 0.7F, 0, 0x8CF05A, a * 0.8F); }
         for (int i = 0; i < 8; i++) { Vec3 d = round(i * 0.785 + 0.3); b.ribbon(CineFX.STREAK, at.add(d.scale(0.2 * w + 0.05 * t)), at.add(d.scale(0.5 * w + 0.11 * t)).add(0, 0.25 * w, 0), 0.05F, 0, 0xE8FFD0, a, 0); }
      });
   }

   private static void chain(S s, Vec3 from, Vec3 to, int life) {
      CineArt.line(b -> from, b -> to, life, 0.11F, true, 0xFF3A2E, 0x7A0410, false);
      CineFX.add(life, (b, t) -> { float a = Mth.clamp((life - t) / 4, 0, 1); Vec3 z = from.lerp(to, IchigoFX.ease(t / 4)); b.ribbon(CineFX.STREAK, from, z, 0.42F, 0.42F, 0xFF1626, a * 0.55F, a * 0.55F); b.board(CineFX.GLOW, z, 0.8F, 0, 0xFF1626, a * 0.8F); });
   }

   /** black flame where he has trodden */
   private static void prints(S s) {
      Vec3 at = s.at.add(s.side.scale(s.e.tickCount % 2 == 0 ? 0.2 : -0.2)).add(0, 0.1, 0);
      for (int i = 0; i < CineFX.amount(2); i++) { CineFX.puff(at, new Vec3(CineFX.r() * 0.01, 0.05, CineFX.r() * 0.01), 0.22F, 0.0F, 18, 0x060204, 0.85F); CineFX.flame(at, new Vec3(0, 0.05, 0), 0.2F, 0, 14, 0xFF1626, 0x1A0206, 0.5F); }
   }

   private static void ribbon(S s, int color, int life) {
      LivingEntity e = s.e;
      List<Vec3> path = new ArrayList<>();
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / 4, 0, 1);
         for (int i = 1; i < path.size(); i++) { Vec3 p = path.get(i - 1), q = path.get(i); double w = 0.09 * Math.min(1, i / 3.0); b.solid(p.add(0, w, 0), q.add(0, w, 0), q.add(0, -w, 0), p.add(0, -w, 0), i % 2 == 0 ? color : IchigoFX.mix(color, 0x9A968A, 0.4F), a); }
      }, () -> { if (!e.isRemoved()) path.add(hand(e, 1).add(CineFX.r() * 0.05, 0.12 * Math.sin(path.size() * 1.1), CineFX.r() * 0.05)); if (path.size() > 9) path.remove(0); });
   }

   static void gouge(Vec3 from, Vec3 way, double len, float w) {
      Vec3 side = new Vec3(-way.z, 0, way.x);
      int life = Math.max(3, (int)(len / 1.8));
      int[] n = {0};
      CineFX.add(life, (b, t) -> {}, () -> {
         for (int j = 0; j < 2; j++) {
            Vec3 q = from.add(way.scale(len * (n[0] + j * 0.5) / life)).add(0, 0.1, 0);
            BlockState g = CineFX.ground(q);
            for (int i = 0; i < CineFX.amount(1.4 + w); i++) CineFX.chunk(g, q.add(side.scale(CineFX.r() * 0.35 * w)), side.scale(CineFX.r() * 0.2 * w).add(way.scale(0.08)).add(0, 0.26 + 0.24 * w * CineFX.R.nextDouble(), 0), 0.1F + 0.22F * w * CineFX.R.nextFloat(), 46);
            CineFX.puff(q, side.scale(CineFX.r() * 0.08).add(0, 0.07, 0), 0.45F * w + 0.2F, 0.05F, 20, CineFX.dust(g, q), 0.5F);
         }
         n[0]++;
      });
      CineFX.add(life + 46, (b, t) -> {
         float a = Mth.clamp((life + 46 - t) / 30, 0, 1);
         Vec3 z = from.add(way.scale(len * Math.min(1, t / life)));
         b.plane(CineFX.CRACK, from.lerp(z, 0.5).add(0, 0.13, 0), side.scale(0.55 * w + 0.15), z.subtract(from).scale(0.55), 0x0A0806, a * 0.9F);
      });
   }

   private static void flames(Vec3 at, float r, Paint c) {
      int[] n = {0};
      CineFX.add(8, (b, t) -> {}, () -> {
         n[0]++;
         for (int i = 0; i < CineFX.amount(8); i++) {
            Vec3 d = round(CineFX.R.nextDouble() * 6.28), q = at.add(d.scale(r * (n[0] / 8.0))).add(0, 0.15, 0);
            if (c.dark && i % 2 == 0) CineFX.puff(q, d.scale(0.08).add(0, 0.13, 0), 0.4F, 0.02F, 14, 0x050205, 0.85F);
            else CineFX.flame(q, d.scale(0.1).add(0, 0.13 + 0.08 * CineFX.R.nextDouble(), 0), 0.45F, 0.01F, 12 + CineFX.R.nextInt(6), c.dark ? c.glow : c.inner, c.glow, 0.85F);
         }
      });
   }

   /** reiatsu standing up in a ring and running outwards */
   private static void wall(Vec3 at, float r, Paint c, int life) {
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / (life * 0.7F)), a = Mth.clamp((life - t) / (life * 0.55F), 0, 1), rr = 0.6F + r * k;
         Vec3 lo = null, hi = null;
         for (int i = 0; i <= 40; i++) {
            Vec3 d = round(i * Math.PI / 20);
            double tall = (0.7 + 1.5 * IchigoFX.hash(i % 40 * 5 + (int)(t * 0.8))) * (1.15 - 0.6 * k);
            Vec3 g = at.add(d.scale(rr)), q = at.add(d.scale(rr * 0.92)).add(0, tall, 0);
            if (lo != null) {
               if (c.dark) b.solid(lo, g, q, hi, c.body, a * 0.92F); else b.solid(lo, g, q, hi, c.body, a * 0.4F);
               b.ribbon(CineFX.STREAK, hi, q, 0.16F, 0.16F, c.dark ? c.glow : c.inner, a, a);
               b.ribbon(CineFX.STREAK, lo, g, 0.4F, 0.4F, c.glow, a, a);
            }
            lo = g;
            hi = q;
         }
      });
      shock(at.add(0, 0.2, 0), UP, r * 1.15F, life, 0xFFFFFF, c.glow);
      flames(at, r, c);
   }

   private static void sheet(Vec3 from, Vec3 way, double len, float tall, Paint c, int life) {
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / 4), a = Mth.clamp((life - t) / (life * 0.6F), 0, 1);
         Vec3 lo = null, hi = null;
         for (int i = 0; i <= 26; i++) {
            Vec3 g = from.add(way.scale(len * k * i / 26)).add(0, -0.3, 0), q = g.add(0, (tall * (0.55 + 0.6 * IchigoFX.hash(i * 7 + (int)t)) * Math.sin(Math.PI * Math.min(1, (i + 3) / 29.0)) + 0.3) * (c.dark ? 1 : 0.8 + 0.2 * a), 0);
            if (lo != null) {
               b.solid(lo, g, q, hi, c.dark ? c.body : c.inner, c.dark ? a : a * 0.45F);
               b.ribbon(CineFX.STREAK, hi, q, 0.2F, 0.2F, c.glow, a, a);
               b.ribbon(CineFX.STREAK, lo, g, 0.5F, 0.5F, c.glow, a, a);
            }
            lo = g;
            hi = q;
         }
      });
   }

   /** a veil of black energy that climbs until there is no sky */
   private static void veil(Vec3 at, float r, int life) {
      CineFX.add(life, (b, t) -> {
         float a = Math.min(1, t / 3) * Mth.clamp((life - t) / 7, 0, 1);
         for (int i = 0; i < 30; i++) {
            float k = (t * 0.06F + IchigoFX.hash(i)) % 1;
            Vec3 q = at.add(round(i * 2.4).scale(r * (0.35 + 0.65 * IchigoFX.hash(i + 40)))).add(0, k * 6, 0);
            double tall = 1.6 + 2.6 * IchigoFX.hash(i + 70);
            b.ribbon(CineFX.SMOKE, q, q.add(0, tall, 0), 0.5F, 0.12F, 0x000000, a * (1 - k), a * (1 - k) * 0.6F);
            b.ribbon(CineFX.STREAK, q.add(0, 0.1, 0), q.add(0, tall * 0.8, 0), 0.1F, 0, 0x6A54A0, a * (1 - k) * 0.7F, 0);
         }
      });
   }

   private static void press(Vec3 at, double r, int life) {
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / (life * 0.7F), 0, 1), k = Math.min(1, t / 3);
         for (int i = 0; i < 26; i++) {
            Vec3 q = at.add(round(i * 2.4).scale(r * Math.sqrt(IchigoFX.hash(i + 5))));
            double y = 5.5 * (1 - (t * 0.22 + IchigoFX.hash(i)) % 1);
            b.ribbon(CineFX.STREAK, q.add(0, y, 0), q.add(0, y + 1.6, 0), 0.09F, 0.02F, i % 3 == 0 ? 0xFFFFFF : 0x9A5CFF, a, 0);
         }
         b.disc(CineFX.RING, at.add(0, 0.12, 0), UP, (float)r * k, 0, 0xA765FF, a);
         b.disc(CineFX.GLOW, at.add(0, 0.12, 0), UP, (float)r * 1.3F * k, 0, 0x5A1EC0, a * 0.7F);
      });
      CineFX.boom(at, (float)Math.min(2.6, 0.8 + r * 0.35), IchigoFX.ink(43), false, false);
   }

   /** the stones around him forget their weight */
   private static void floating(Vec3 at, double r, int life) {
      int[] n = {0};
      CineFX.add(life, (b, t) -> {}, () -> {
         if (n[0]++ % 2 != 0) return;
         Vec3 q = at.add(round(CineFX.R.nextDouble() * 6.28).scale(1.2 + r * CineFX.R.nextDouble())).add(0, 0.15, 0);
         CineFX.Chunk c = CineFX.chunk(CineFX.ground(q), q, new Vec3(0, 0.3 + 0.16 * CineFX.R.nextDouble(), 0), 0.1F + 0.26F * CineFX.R.nextFloat(), 36);
         if (c != null) c.spin *= 0.35F;
      });
   }

   private static void inward(Vec3 mid, float r, int life, IchigoFX.Ink ink) {
      float seed = CineFX.R.nextFloat() * 9;
      CineFX.add(life, (b, t) -> {
         float k = t / life;
         for (int i = 0; i < 20; i++) {
            Vec3 d = round(i * 2.4 + seed).add(0, (IchigoFX.hash(i) - 0.4) * 0.9, 0);
            double q = r * (1 - k * k) * (0.7 + 0.3 * IchigoFX.hash(i + 9));
            b.ribbon(CineFX.STREAK, mid.add(d.scale(q)), mid.add(d.scale(q + 0.9)), 0.07F, 0, i % 3 == 0 ? 0xFFFFFF : ink.glow(), k, 0);
         }
         b.disc(CineFX.RING, mid, UP, r * (1 - k * k), 0, ink.glow(), k * 0.7F);
      });
   }

   private static void spiral(Vec3 at, float r, int life, int a, int c) {
      CineFX.add(life, (b, t) -> {
         float o = Math.min(1, t / 3) * Mth.clamp((life - t) / 6, 0, 1);
         for (int s = 0; s < 4; s++) {
            Vec3 l = null;
            for (int i = 0; i <= 26; i++) {
               double k = i / 26.0, an = k * 5 - t * 0.7 + s * Math.PI / 2;
               Vec3 q = at.add(round(an).scale(r * (0.25 + 0.75 * k) * Math.min(1, t / 5))).add(0, 0.2 + 3.4 * k * k, 0);
               if (l != null) { b.ribbon(CineFX.STREAK, l, q, 0.5F, 0.5F, a, o * 0.8F, o * 0.8F); b.ribbon(CineFX.STREAK, l, q, 0.16F, 0.16F, c, o, o); }
               l = q;
            }
         }
      });
   }

   private static void shadow(Vec3 at, float r, int life) {
      CineFX.add(life, (b, t) -> { float k = IchigoFX.ease(t / 6), a = Mth.clamp((life - t) / 6, 0, 1); b.disc(CineFX.SMOKE, at.add(0, 0.09, 0), UP, r * k * 1.4F, 0.4F, 0x000000, a); b.disc(CineFX.RING, at.add(0, 0.12, 0), UP, r * k, 0, 0xFF1626, a * 0.8F); });
   }

   /** two blades of light laid along each other until there is one */
   private static void fuse(LivingEntity e, int life) {
      CineFX.add(life, (b, t) -> {
         if (e.isRemoved()) return;
         float k = IchigoFX.ease(t / (life * 0.75F)), a = Math.min(1, t / 3);
         Vec3 c = e.getPosition(b.partial).add(0, e.getBbHeight() * 0.7, 0), w = Vec3.directionFromRotation(0, e.yBodyRot), s = new Vec3(-w.z, 0, w.x);
         c = c.add(w.scale(1.0));
         for (int i = -1; i <= 1; i += 2) { Vec3 q = c.add(s.scale(i * 1.1 * (1 - k))); b.ribbon(CineFX.STREAK, q.add(0, -0.6, 0), q.add(0, 1.8, 0), 0.4F, 0.1F, i < 0 ? 0x9FC8FF : 0x7FC4FF, a, a); b.ribbon(CineFX.STREAK, q.add(0, -0.6, 0), q.add(0, 1.8, 0), 0.14F, 0.03F, 0xFFFFFF, a, a); }
         b.board(CineFX.FLARE, c.add(0, 0.6, 0), 2.6F * k * k, 0.4F, 0xEAF6FF, k * k);
      });
   }

   private static void many(S s, int n, double r, int color, int life) { around(s.e, s.at, n, r, color, life); }

   private static void around(LivingEntity e, Vec3 at, int n, double r, int color, int life) {
      List<Vec3> l = new ArrayList<>();
      double o = CineFX.R.nextDouble() * 6.28;
      for (int i = 0; i < n; i++) l.add(at.add(round(o + i * Math.PI * 2 / n).scale(r)));
      CineFX.ghost(e, l, life, color, 0.4F);
   }

   private static void ray(Vec3 from, Vec3 to, float w, int life, IchigoFX.Ink ink, boolean bent) {
      Vec3 d = to.subtract(from), n = d.normalize(), x = n.cross(UP), sx = (x.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : x).normalize(), sy = sx.cross(n);
      CineFX.add(life, (b, t) -> {
         float in = IchigoFX.ease((t + 0.6F) / 2.5F), out = Mth.clamp((life - t) / 5, 0, 1), k = w * (0.5F + 0.5F * in) * out * (1 + 0.1F * Mth.sin(t * 2.7F));
         Vec3 end = from.lerp(to, in), e = end.subtract(from);
         b.ribbon(CineFX.STREAK, from, end, k * 1.9F, k * 2.6F, ink.glow(), 0.8F, 0.9F);
         b.ribbon(CineFX.STREAK, from, end, k * 1.2F, k * 1.7F, ink.flame(), 1, 1);
         b.ribbon(CineFX.STREAK, from, end, k * 0.7F, k * 1.0F, ink.edge(), 1, 1);
         b.ribbon(CineFX.STREAK, from, end, k * 0.4F, k * 0.55F, 0xFFFFFF, 1, 1);
         for (int s = 0; s < (bent ? 4 : 2); s++) {
            Vec3 l = null;
            for (int i = 0; i <= 28; i++) {
               float q = i / 28F, a = q * 17 - t * 1.1F + s * (bent ? 1.571F : 3.142F), r = k * (0.9F + 0.6F * q) * (bent ? 1.3F : 1);
               Vec3 p = from.add(e.scale(q)).add(sx.scale(Math.cos(a) * r)).add(sy.scale(Math.sin(a) * r));
               if (l != null) { if (bent && s % 2 == 0) b.ribbon(CineFX.SMOKE, l, p, 0.12F * w, 0.12F * w, 0x0A0212, out, out); b.ribbon(CineFX.STREAK, l, p, 0.12F * w, 0.12F * w, s == 0 ? 0xFFFFFF : ink.glow(), out, out); }
               l = p;
            }
         }
         b.board(CineFX.FLARE, from, k * 3, t * 0.13F, 0xFFFFFF, out * 0.8F);
         if (in > 0.9F) { b.board(CineFX.GLOW, to, k * 3.6F, 0, ink.glow(), out); b.board(CineFX.GLOW, to, k * 1.8F, 0, 0xFFFFFF, out); }
      });
   }

   // ------------------------------------------------------------------ what only Aizen has
   private static void glass(Vec3 at, float w) {
      CineArt.shatter(at, w, 26, IchigoFX.ink(41));
      CineFX.add(5, (b, t) -> { for (int i = 0; i < 9; i++) { double an = i * 0.7 + IchigoFX.hash(i); Vec3 d = new Vec3(b.right).scale(Math.cos(an)).add(new Vec3(b.up).scale(Math.sin(an))); b.ribbon(CineFX.STREAK, at, at.add(d.scale(w * (0.8 + 0.7 * IchigoFX.hash(i + 4)))), 0.09F, 0, 0xFFFFFF, 1 - t / 5, 0); } });
   }

   private static void ripple(Vec3 at, float r, int life) {
      CineFX.add(life, (b, t) -> { for (int i = 0; i < 4; i++) { float k = t - i * 5; if (k > 0 && k < 24) b.disc(CineFX.RING, at.add(0, 0.09, 0), UP, r * IchigoFX.ease(k / 24), 0, i % 2 == 0 ? 0xFFFFFF : 0xA98CFF, (1 - k / 24) * 0.9F); } b.disc(CineFX.GLOW, at.add(0, 0.07, 0), UP, r, 0, 0x4A2BA0, 0.4F * Math.min(1, t / 6) * Mth.clamp((life - t) / 8, 0, 1)); });
   }

   /** Bakudo 81: a pane of force, square and quite unimpressed */
   private static void danku(S s, int life) {
      Vec3 at = s.p(1.7, 1.45, 0);
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / 3), a = Mth.clamp((life - t) / 5, 0, 1);
         Vec3 x = s.side.scale(2.1 * k), y = new Vec3(0, 1.6 * k, 0);
         b.solid(at.add(x).add(y), at.subtract(x).add(y), at.subtract(x).subtract(y), at.add(x).subtract(y), 0xB79CFF, a * 0.2F);
         for (int i = 0; i <= 6; i++) { double u = i / 3.0 - 1; b.ribbon(CineFX.STREAK, at.add(x.scale(u)).add(y), at.add(x.scale(u)).subtract(y), i % 6 == 0 ? 0.13F : 0.04F, i % 6 == 0 ? 0.13F : 0.04F, i % 6 == 0 ? 0xFFFFFF : 0xB79CFF, a, a); }
         for (int i = 0; i <= 4; i++) { double u = i / 2.0 - 1; b.ribbon(CineFX.STREAK, at.add(y.scale(u)).add(x), at.add(y.scale(u)).subtract(x), i % 4 == 0 ? 0.13F : 0.04F, i % 4 == 0 ? 0.13F : 0.04F, i % 4 == 0 ? 0xFFFFFF : 0xB79CFF, a, a); }
         float q = (t - 3) / 7; if (q > 0 && q < 1) b.disc(CineFX.RING, at, s.way, 2.4F * q, 0, 0xFFFFFF, 1 - q);
      });
   }

   /** flesh that comes too close to him turns to ash and blows away */
   private static void dissolve(LivingEntity l, int life, float w) {
      CineFX.add(life, (b, t) -> { if (!l.isRemoved()) b.board(CineFX.GLOW, l.getPosition(b.partial).add(0, l.getBbHeight() * 0.55, 0), 1.3F, 0, 0x8A3BFF, 0.3F * Mth.clamp((life - t) / 8, 0, 1)); }, () -> {
         if (l.isRemoved()) return;
         for (int i = 0; i < CineFX.amount(4 * w); i++) {
            Vec3 q = l.position().add(CineFX.r() * l.getBbWidth() * 0.55, CineFX.R.nextDouble() * l.getBbHeight(), CineFX.r() * l.getBbWidth() * 0.55);
            if (i % 3 == 0) CineFX.spark(q, new Vec3(CineFX.r() * 0.05, 0.1, CineFX.r() * 0.05), 0.03F, 1.2F, 14, 0xD8C8F0, -0.004F);
            else CineFX.puff(q, new Vec3(CineFX.r() * 0.05 + 0.03, 0.06 + 0.07 * CineFX.R.nextDouble(), CineFX.r() * 0.05), 0.09F + 0.09F * CineFX.R.nextFloat(), 0.0F, 18 + CineFX.R.nextInt(14), i % 2 == 0 ? ASH.body() : 0x17121E, 0.9F);
         }
      });
   }

   private static void shards(Vec3 at, float w, int life) {
      CineArt.shatter(at, w, life, IchigoFX.ink(47));
      for (int i = 0; i < CineFX.amount(8 * w); i++) CineFX.spark(at.add(CineFX.ball().scale(0.4 * w)), CineFX.ball().scale(0.13 * w), 0.06F, 1.6F, 12 + CineFX.R.nextInt(8), i % 3 == 0 ? 0xFFFFFF : 0xC27BFF, 0);
   }

   private static void eggshell(LivingEntity e, int life, boolean broken) {
      if (broken) { CineArt.shatter(e.position().add(0, 1.1, 0), 3.2F, life, IchigoFX.ink(45)); return; }
      CineFX.add(life, (b, t) -> {
         if (e.isRemoved()) return;
         Vec3 c = e.getPosition(b.partial).add(0, 1.05, 0);
         float in = Math.min(1, t / 6), a = Mth.clamp((life - t) / 8, 0, 1);
         boolean own = e == MC.getCameraEntity() && MC.options.getCameraType().isFirstPerson();
         for (int i = 0; i < 34; i++) {
            double y = 1 - 2 * (i + 0.5) / 34, r = Math.sqrt(1 - y * y), an = i * 2.39996 + t * 0.015;
            Vec3 d = new Vec3(Math.cos(an) * r, y * 1.25, Math.sin(an) * r);
            CineArt.tri(b, c.add(d.scale(1.15 + 2.5 * (1 - in))), 0.24F, i, i % 5 == 0 ? 0xCFC4E8 : 0xFFFFFF, a * in * (own ? 0.12F : 0.5F));
         }
      });
   }

   private static void sphere(LivingEntity e, float r, int life) {
      CineFX.add(life, (b, t) -> { if (e.isRemoved()) return; Vec3 c = e.getPosition(b.partial).add(0, 1, 0); float k = IchigoFX.ease(t / 8), a = Mth.clamp((life - t) / 7, 0, 1); for (int i = 0; i < 6; i++) b.disc(CineFX.RING, c, new Vec3(Math.sin(i * 1.05), i % 2 * 0.6, Math.cos(i * 1.05)), r * k, t * 0.06F, i % 2 == 0 ? 0x7A4CFF : 0xE3CCFF, a * 0.8F); b.board(CineFX.GLOW, c, r * k * 1.3F, 0, 0x4A1EB0, a * 0.35F); });
   }

   private static void jaws(Vec3 at, float size, int life) {
      Vec3 way = round(CineFX.R.nextDouble() * 6.28);
      CineFX.add(life, (b, t) -> { float k = Math.min(1, t / 6), a = Math.min(1, t / 3) * Mth.clamp((life - t) / 4, 0, 1); CineArt.jaw(b, at.add(way.scale(-2.4 * (1 - k))), way, t * 1.5F, size, IchigoFX.ink(48), a); });
   }

   private static void spears(Vec3 mid, int n, int life) {
      float seed = CineFX.R.nextFloat() * 9;
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / 3), a = Mth.clamp((life - t) / 4, 0, 1);
         for (int i = 0; i < n; i++) { Vec3 d = round(i * 2.4 + seed).add(0, (IchigoFX.hash(i) - 0.5) * 1.6, 0).normalize(), z = mid.add(d.scale(0.5 + 3.5 * (1 - k))), q = z.add(d.scale(2.6)); b.ribbon(CineFX.SMOKE, z, q, 0.02F, 0.2F, 0x05020A, a, a); b.ribbon(CineFX.STREAK, z, q, 0.05F, 0.16F, 0xA765FF, a, a * 0.5F); }
      });
   }

   /** the small bluish ball, and the column that comes out of it */
   private static void fragor(S s, Vec3 from, Vec3 to) {
      int fly = Math.max(2, (int)(from.distanceTo(to) / 2.2));
      IchigoFX.Ink ink = new IchigoFX.Ink(0x12083A, 0x3A22B8, 0x6A4CFF, 0xEDE6FF, 0x7F6BFF);
      CineFX.add(fly, (b, t) -> { Vec3 q = from.lerp(to, t / fly); b.board(CineFX.GLOW, q, 1.3F, 0, 0x6A4CFF, 1); CineArt.ball(b, q, 0.3F, 0xDCD4FF, 1); b.board(CineFX.RING, q, 0.7F, t, 0xFFFFFF, 1); b.ribbon(CineFX.STREAK, q, q.lerp(from, 0.3), 0.3F, 0, 0x8A6BFF, 1, 0); });
      int[] n = {0};
      CineFX.add(fly + 1, (b, t) -> {}, () -> { if (++n[0] == fly) { CineFX.explode(to, 3.4F, ink); CineFX.pillar(to, 1.20F, 34, ink); shock(to.add(0, 0.5, 0), UP, 11, 20, 0xFFFFFF, 0x7F6BFF); quake(s, 1.4F); } });
   }

   private static void ultrafragor(S s, Vec3 at, int t) {
      Vec3 mid = at.add(0, 1.2, 0);
      if (t == 6) CineFX.add(20, (b, a) -> {
         // six mouths, six balls; they join hands round him
         float k = IchigoFX.ease(a / 12), o = Mth.clamp((20 - a) / 2, 0, 1), r = 6 - 3 * k;
         for (int i = 0; i < 6; i++) { Vec3 q = mid.add(round(i * 1.0472 + a * 0.09).scale(r)); b.board(CineFX.GLOW, q, 1.1F + 0.5F * k, 0, 0x8A2BFF, o); CineArt.ball(b, q, 0.3F, 0xE6D8FF, o); }
         if (a > 11) b.disc(CineFX.RING, mid, UP, r * 1.08F, a * 0.1F, 0xFFFFFF, o);
         if (a > 11) b.disc(CineFX.GLOW, mid, UP, r * 1.5F, 0, 0x6A1EE0, o * 0.7F);
      });
      if (t == 18 || t == 22) { shock(mid, UP, 6, 12, 0xFFFFFF, 0xA24BFF); CineFX.sparks(mid, 2, s.ink); }
      if (t == 19) CineFX.add(9, (b, a) -> { for (int i = 0; i < 3; i++) if (a > i * 2) b.disc(CineFX.RING, mid.add(0, 0.05 * i, 0), UP, 4.5F + 2.6F * i, a * 0.08F * (i - 1), i == 1 ? 0xFFFFFF : 0xA24BFF, 1); });
      if (t == 26) { CineFX.explode(at, 6.5F, s.ink); CineFX.pillar(at, 1.70F, 40, s.ink); shock(mid, UP, 18, 26, 0xFFFFFF, 0xA24BFF); quake(s, 2); }
   }

   // ------------------------------------------------------------------ the same brushes, for the films
   static void stage(String name, Cinema.Play p, Vec3 actor, Vec3 body, Vec3 at, float w, int life, IchigoFX.Ink ink) {
      LivingEntity e = p.actor(), l = p.victim();
      if (e == null || l == null) return;
      S s = new S();
      s.e = e;
      s.f = p.scene.form();
      s.ink = ink;
      s.at = actor;
      Vec3 d = l.position().subtract(actor).multiply(1, 0, 1);
      s.way = d.lengthSqr() < 0.01 ? p.ground.dir() : d.normalize();
      s.look = s.way;
      s.side = new Vec3(-s.way.z, 0, s.way.x);
      s.aim = l.getId();
      Paint c = paint(s);
      Function<CineFX.Brush, Vec3> fist = b -> e.isRemoved() ? null : e.getPosition(b.partial).add(0, e.getBbHeight() * 0.74, 0).add(s.way.scale(0.85));
      switch (name) {
         case "gouge" -> gouge(at, p.ground.dir(), life, w);
         case "moon" -> moon(s, actor.add(0, 1.2, 0), at, w, 0.7, c, life, true);
         case "moonfrom" -> { double a = w * 2.4; Vec3 from = at.add(Math.cos(a) * 9, 1.2 + 2.6 * IchigoFX.hash((int)w), Math.sin(a) * 9); CineFX.ghost(e, List.of(from.add(0, -1.2, 0)), 12, s.ink.glow(), 0.7F); moon(s, from, at, 2.6F, w * 1.1, c, life, false); }
         case "goldmoon" -> { swoosh(s, GOLD, CineFX.r() * 1.2, 2.4F, 0.2F, 1, 1); moon(s, actor.add(0, 1.3, 0), body.add(s.way.scale(2)), w, CineFX.r() * 1.3, GOLD, life, false); }
         case "bigmoon" -> { moon(s, actor.add(0, 1.4, 0).add(s.way.scale(1.5)), at, w, s.f == 24 ? 0.75 : 0.12, s.f == 24 ? MOON : GOLD, life, true); flames(actor.add(s.way.scale(1.5)), w * 0.7F, s.f == 24 ? BLACK : GOLD); }
         case "hang" -> hang(at, w, life, 0.75);
         case "bringer" -> { S q = s; q.at = at; bringer(q, w); }
         case "bars" -> { for (int i = 0; i < 6; i++) { Vec3 o = s.side.scale(Math.cos(i * 1.0472)).add(0, Math.sin(i * 1.0472), 0); bar(actor.add(0, 1.3, 0).add(s.way).add(o.scale(0.6)), body.add(s.way.scale(3)).add(o.scale(1.2)), w, life, BAR, i, false); } }
         case "reiatsu" -> { wall(at, w, c, life); flames(at, w, c); }
         case "blackwall" -> { sheet(at, p.ground.dir(), 26, w, INKBLUE, life); for (int i = -1; i <= 1; i += 2) sheet(at, p.ground.dir().add(s.side.scale(i * 0.35)).normalize(), 20, w * 0.7F, INKBLUE, life); }
         case "clones" -> around(e, at, (int)w, 1.7, 0xFF1626, life);
         case "clonesin" -> {
            float turn = CineFX.R.nextFloat() * 6;
            for (int k = 0; k < 4; k++) { int n = k; int[] wait = {0}; CineFX.add(n * 6 + 1, (b, t) -> {}, () -> { if (wait[0]++ == n * 6) { List<Vec3> q = new ArrayList<>(); for (int i = 0; i < w; i++) q.add(e.position().add(round(turn + i * Math.PI * 2 / w).scale(6 - n * 1.6))); CineFX.ghost(e, q, 7, 0xFF1626, 0.6F); } }); }
         }
         case "bloodchains" -> {
            for (int i = 0; i < 5; i++) {
               Vec3 o = round(i * 1.2566 + 0.4).scale(0.55).add(0, (i - 2) * 0.24, 0), foot = i == 0 ? null : actor.add(round(i * 1.5708 + 0.785).scale(7).add(s.way.scale(4))).add(0, 0.1, 0);
               Function<CineFX.Brush, Vec3> from = foot == null ? fist : b -> foot, to = b -> l.isRemoved() ? null : l.getPosition(b.partial).add(0, l.getBbHeight() * 0.55, 0).add(o);
               CineArt.line(from, to, life, w, true, 0xFF4A3A, 0x8A0410, i < 2);
               CineFX.add(life, (b, t) -> { Vec3 a = from.apply(b), z = to.apply(b); if (a == null || z == null) return; float k = IchigoFX.ease(t / 6), o2 = Mth.clamp((life - t) / 6, 0, 1); b.ribbon(CineFX.STREAK, a, a.lerp(z, k), 0.5F, 0.5F, 0xFF1626, o2 * 0.5F, o2 * 0.5F); b.board(CineFX.GLOW, a.lerp(z, k), 0.9F, 0, 0xFF1626, o2 * 0.7F); });
            }
         }
         case "prints" -> CineFX.add(life, (b, t) -> {}, () -> { if (!e.isRemoved()) { s.at = e.position(); prints(s); prints(s); } });
         case "fuse" -> fuse(e, life);
         case "whiteshell" -> {
            // the white comes off in plates and does not get up again
            for (int i = 0; i < CineFX.amount(34); i++) {
               Vec3 q = actor.add(CineFX.r() * 0.45, 0.4 + 1.5 * CineFX.R.nextDouble(), CineFX.r() * 0.45), v = new Vec3(CineFX.r() * 0.05, 0.02 + 0.06 * CineFX.R.nextDouble(), CineFX.r() * 0.05);
               float z = 0.07F + 0.14F * CineFX.R.nextFloat(), turn = CineFX.R.nextFloat() * 6;
               int hold = CineFX.R.nextInt(10);
               CineFX.add(life, (b, t) -> { float k = Math.max(0, t - hold); CineArt.tri(b, q.add(v.scale(k)).add(0, -0.012 * k * k, 0), z, turn + k * 0.16F, 0xFFFFFF, Mth.clamp((life - t) / 6, 0, 1)); });
            }
            CineFX.add(life, (b, t) -> { if (!e.isRemoved()) b.board(CineFX.GLOW, e.getPosition(b.partial).add(0, 1, 0), 1.6F, 0, 0x101018, 0.5F * (1 - t / life)); });
         }
         case "foeblast" -> { Vec3 from = l.position().add(0, 1.4, 0); IchigoFX.Ink v = new IchigoFX.Ink(0x3A0508, 0xA0101C, 0xFF3040, 0xFFE0D0, 0xFF2030); CineFX.add(life, (b, t) -> { Vec3 a = fist.apply(b); if (a != null) CineArt.beamlet(b, from, from.lerp(a, IchigoFX.ease(t / (life * 0.8F))), w, v, 1); }); }
         case "crush" -> {
            IchigoFX.Ink v = new IchigoFX.Ink(0x3A0508, 0xA0101C, 0xFF3040, 0xFFE0D0, 0xFF2030);
            Vec3 from = l.position().add(0, 1.4, 0);
            CineArt.orb(fist, w, life, v, true);
            CineFX.add(life, (b, t) -> { Vec3 a = fist.apply(b); if (a == null) return; float k = Mth.clamp(1 - t / (life * 0.75F), 0, 1); if (k > 0) CineArt.beamlet(b, from, a.add(s.way.scale(0.5)), w * k, v, 1); for (int i = 0; i < 10; i++) { double an = i * 0.628 + t; Vec3 o = s.side.scale(Math.cos(an)).add(0, Math.sin(an), 0); b.ribbon(CineFX.STREAK, a, a.add(o.scale(1.2 + 2 * IchigoFX.hash(i + (int)t))).subtract(s.way.scale(1.6)), 0.12F, 0, 0xFF6050, k, 0); } });
         }
         case "crushed" -> { Vec3 a = actor.add(0, 1.35, 0).add(s.way.scale(0.85)); CineArt.shatter(a, w, life, ink); shock(a, s.way, 5, 12, 0xFFFFFF, 0x3F8CFF); CineFX.sparks(a, 2, ink); }
         case "brokensword" -> {
            Vec3 a = body.subtract(s.way.scale(0.6)).add(0, 0.5, 0);
            double g = l.getY() - a.y + 0.1;
            CineFX.add(life, (b, t) -> { float o = Mth.clamp((life - t) / 8, 0, 1); double y = Math.max(g, 0.34 * t - 0.034 * t * t); float turn = y > g ? t * 0.8F : 1.2F; Vec3 q = a.add(s.side.scale(0.09 * Math.min(t, 24))).add(0, y, 0), k = s.side.scale(Math.cos(turn)).add(0, y > g ? Math.sin(turn) : 0.06, 0); b.solid(q.subtract(k.scale(0.6)).add(0, 0.05, 0), q.add(k.scale(0.6)), q.add(k.scale(0.45)).add(0, -0.05, 0), q.subtract(k.scale(0.6)).add(0, -0.05, 0), 0xE6EAF0, o); b.ribbon(CineFX.STREAK, q.subtract(k.scale(0.6)), q.add(k.scale(0.6)), 0.03F, 0.03F, 0xFFFFFF, o, o); });
         }
         case "danku" -> { s.at = actor; danku(s, life); }
         case "debris" -> floating(at, w, life);
         case "ash" -> dissolve(l, life, w);
         case "ashcloud" -> {
            for (int i = 0; i < CineFX.amount(90); i++) CineFX.puff(at.add(CineFX.ball().scale(0.7)), CineFX.ball().scale(0.06 * w * CineFX.R.nextDouble()).add(0.03, 0.04, 0), 0.12F + 0.2F * CineFX.R.nextFloat(), 0.004F, life / 2 + CineFX.R.nextInt(life), i % 2 == 0 ? ASH.body() : 0x17121E, 0.9F);
            CineFX.flash(at, w, ink, 8);
         }
         case "foecharge" -> {
            Vec3 from = l.position().add(p.ground.dir().scale(1.4)).add(0, 1.5, 0);
            CineFX.add(life, (b, t) -> { Vec3 q = from.lerp(at, Math.pow(t / life, 1.6)), n = at.subtract(from).normalize(); for (int i = 0; i < 9; i++) { Vec3 z = q.subtract(n.scale(i * 0.9)); float a = 1 - i / 9F; b.board(CineFX.GLOW, z, w * (1.1F - i * 0.08F), i, 0xFF7A20, a); b.board(CineFX.FIRE, z, w * (0.8F - i * 0.05F), t * 0.4F + i, 0xFFB050, a); } b.board(CineFX.FLARE, q, w * 1.7F, t * 0.2F, 0xFFFFFF, 1); b.disc(CineFX.RING, q, n, w * 1.3F, t * 0.3F, 0xFFE0A0, 1); });
         }
         case "blast" -> { IchigoFX.Ink v = new IchigoFX.Ink(0x2A0604, 0xA81A0C, 0xFF4A24, 0xFFFFFF, 0xFF5A34); CineFX.explode(at, w, v); CineFX.pillar(at, w * 0.5F, life, v); }
         case "cutlines" -> { for (int i = 1; i < 10; i++) cutline(body.add(CineFX.ball().scale(1.4)), w, s, i, VIOLET, life); }
         case "shardstep" -> shards(at.add(0, 1, 0), w, life);
         case "sixballs" -> CineFX.add(life, (b, t) -> {
            Vec3 v = l.isRemoved() ? null : l.getPosition(b.partial).add(0, l.getBbHeight() * 0.5, 0);
            if (v == null) return;
            float k = IchigoFX.ease(t / (life * 0.55F)), r = 7 - 3.4F * k, late = Mth.clamp((t - life * 0.55F) / 6, 0, 1), pull = 1 - (float)Math.pow(t / life, 9);
            for (int i = 0; i < 6; i++) {
               Vec3 q = v.add(round(i * 1.0472 + t * 0.06).scale(r * pull));
               float in = Mth.clamp((t - i * 2) / 5, 0, 1);
               b.board(CineFX.GLOW, q, (1.1F + 0.6F * k) * in, 0, 0x7A3BFF, 1);
               CineArt.ball(b, q, 0.36F * in, 0xE0D4FF, 1);
               b.ribbon(CineFX.STREAK, q, v, 0.16F, 0.02F, 0xA24BFF, in * 0.7F, 0);
            }
            for (int i = 0; i < 3; i++) { float a = Mth.clamp((t - life * 0.55F - i * 4) / 4, 0, 1); if (a > 0) { b.disc(CineFX.RING, v.add(0, (i - 1) * 0.5, 0), UP, (r * 1.1F + i * 2.4F) * pull, t * 0.09F * (i - 1), i == 1 ? 0xFFFFFF : 0xA24BFF, a); b.disc(CineFX.GLOW, v, UP, (r * 1.3F + i * 2.6F) * pull, 0, 0x5A1EC0, a * 0.4F); } }
            b.disc(CineFX.RING, v, UP, r * 1.05F * pull, t * 0.1F, 0xFFFFFF, late);
         });
         case "axethrow" -> {
            Vec3 from = actor.add(0, 1.5, 0);
            ItemStack axe = new ItemStack(Items.IRON_AXE);
            CineFX.add(life, (b, t) -> { Vec3 z = l.getPosition(b.partial).add(0, 0.45, 0); float k = Math.min(1, t / 4); item(b, axe, from.lerp(z, k), s.way, k < 1 ? t * 1.9F : 0.6F, 0.9F); });
         }
         case "name" -> {
            String text = l.getDisplayName().getString();
            CineFX.add(life, (b, t) -> {
               // it goes letter by letter, and not in order
               StringBuilder q = new StringBuilder();
               for (int i = 0; i < text.length(); i++) q.append(t > 12 + (IchigoFX.hash(i * 5 + 3) * 0.6F + 0.4F * i / text.length()) * (life - 20) ? ' ' : text.charAt(i));
               if (q.toString().isBlank()) return;
               Matrix4f m = b.at(at);
               m.rotate(MC.gameRenderer.getMainCamera().rotation()).scale(-0.055F * w, -0.055F * w, 0.055F * w);
               float a = Math.min(1, t / 8);
               MultiBufferSource.BufferSource out = MC.renderBuffers().bufferSource();
               MC.font.drawInBatch(q.toString(), -MC.font.width(text) / 2F, 0, (int)(a * 255) << 24 | 0xE01818, false, m, out, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
               out.endBatch();
            });
         }
         default -> {}
      }
   }

   private static void item(CineFX.Brush b, ItemStack i, Vec3 at, Vec3 way, float turn, float size) {
      PoseStack p = new PoseStack();
      p.last().pose().set(b.at(at));
      p.mulPose(Axis.YP.rotation((float)Math.atan2(way.x, way.z) - (float)Math.PI / 2));
      p.mulPose(Axis.ZP.rotation(-turn));
      p.scale(size, size, size);
      MultiBufferSource.BufferSource out = MC.renderBuffers().bufferSource();
      MC.getItemRenderer().renderStatic(i, ItemDisplayContext.FIXED, LevelRenderer.getLightColor(MC.level, BlockPos.containing(at)), OverlayTexture.NO_OVERLAY, p, out, MC.level, 0);
      out.endBatch();
   }
}
