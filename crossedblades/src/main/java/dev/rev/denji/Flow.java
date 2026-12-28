package dev.rev.denji;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The fight that does not stop: a key pressed too early is remembered, a blow that has landed runs into the next one,
 * the feet carry the fist to the man, and whoever is thrown is followed. Nothing here plays anything faster than it was made.
 */
final class Flow {
   private Flow() {}

   // ------------------------------------------------------------------ one thing runs into the next
   /** the tick from which the body is free again although the clip still swings out; huge = it is not to be interrupted */
   static int free(Combat c) {
      if (Wang.is(c.form)) return Wang.free(c);
      if (Garou.is(c.form)) return GarouArt.free(c);
      if (Sung.canLink(c)) return Sung.free(c);
      if (Jin.canLink(c)) return 26;
      return switch (c.move) {
         case SHIFT, TRANSFORM, REVERT, AWAKEN -> 1000;
         case SLASH1, SLASH2, PUNCH -> 7;
         case SLASH3, COUNTER -> 10;
         case SLASH4, DASH -> 8;
         case SLASH5 -> 12;
         case LUNGE -> 9;
         case PARRY -> 4;
         case GRIP -> 12;
         case HOOK, CYCLONE -> c.move.length - 2;
         case SMASH, CROSS -> 16;
         case WAVE -> 13;
         case SAW_THROW -> 13;
         case DODGE_BACK, DODGE_FORWARD, DODGE_LEFT, DODGE_RIGHT -> 6;
         case EXECUTION -> Finale.end(c.form) + 3;
         default -> c.move.length - 4;
      };
   }

   static boolean fights(Denji.Key k) {
      return k.name().startsWith("DODGE") || k == Denji.Key.SLASH || k == Denji.Key.EXECUTION || CombatBar.index(k) >= 0;
   }

   private static void drop(Combat c) {
      c.move = Denji.Move.IDLE;
      c.age = 0;
      c.queued = false;
      c.chase = null;
      c.finish = 0;
   }

   /** true = the key is not for this moment, it has been dealt with */
   static boolean hold(Combat c, ServerPlayer p, Denji.Key k) {
      if (c.move == Denji.Move.IDLE || !Ichigo.armed(c.form) && c.form != 1) return false;
      int free = free(c);
      if (free >= 1000) return false;
      if (k == Denji.Key.GUARD) {
         // the blade comes up out of any swing that has not left yet, and out of any that has landed
         if (c.move != Denji.Move.GUARD && c.move != Denji.Move.PARRY && c.move != Denji.Move.ULTIMATE && (c.age <= 2 || c.age >= free - 2)) drop(c);
         return false;
      }
      if (!fights(k) || c.move == Denji.Move.GUARD) return false;
      if (k.name().startsWith("DODGE")) {
         boolean stuck = c.move == Denji.Move.ULTIMATE || c.move == Denji.Move.PARRY && c.age < 2 || c.move.dodge() && c.age < 6;
         if (!stuck && p.tickCount >= c.readyAt[6]) {
            drop(c);
            return false;
         }
         keep(c, p, k);
         return true;
      }
      int slot = CombatBar.index(k);
      if (slot >= 0 && p.tickCount + Math.max(0, free - c.age) < c.readyAt[slot]) return true;
      if (c.age >= free && p.tickCount >= c.parriedUntil) {
         if (c.move != Denji.Move.EXECUTION || c.age > Finale.end(c.form)) {
            drop(c);
            return false;
         }
      }
      keep(c, p, k);
      return true;
   }

   private static void keep(Combat c, ServerPlayer p, Denji.Key k) {
      c.next = k;
      c.nextAt = p.tickCount;
   }

   /** the remembered key, the moment it can be answered */
   static boolean release(Combat c, ServerPlayer p) {
      if (c.next == null) return false;
      if (p.tickCount - c.nextAt > 11 || c.thrownAt >= 0) {
         c.next = null;
         return false;
      }
      if (p.tickCount < c.parriedUntil || c.move != Denji.Move.IDLE && c.age < free(c)) return false;
      if (c.next.name().startsWith("DODGE") && p.tickCount < c.readyAt[6]) return false;
      Denji.Key k = c.next;
      c.next = null;
      c.handle(p, k);
      return true;
   }

   /** a step on the air itself, for those who can stand on it */
   static boolean aloft(Combat c, ServerPlayer p) {
      if (c.form < 12 || c.airSteps >= 2) return false;
      c.airSteps++;
      p.fallDistance = 0;
      return true;
   }

   // ------------------------------------------------------------------ the feet
   private static Vec3 flat(Vec3 v) { return v.multiply(1, 0, 1); }

   private static Vec3 toward(LivingEntity a, LivingEntity b) {
      Vec3 d = flat(b.position().subtract(a.position()));
      return d.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, a.getYRot()) : d.normalize();
   }

   private static boolean loose(ServerPlayer p) {
      return !p.isPassenger() && !p.isFallFlying() && !p.isInWaterOrBubble();
   }

   private static void push(LivingEntity e, Vec3 v) {
      e.setDeltaMovement(v);
      e.hasImpulse = true;
      e.hurtMarked = true;
      if (v.y > -0.4) e.fallDistance = 0;
   }

   /** somebody else is moved: heavier ones less */
   private static void shove(LivingEntity e, Vec3 v) {
      if (e.isPassenger()) return;
      double k = 1 - Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
      if (k > 0.01) push(e, e.getDeltaMovement().lerp(v, k));
   }

   /** a cut begun out of reach arrives in reach, on the ground or after a man in the air */
   static void close(Combat c, ServerPlayer p, int age, int contact) {
      if (age >= contact || p.isCrouching() || !loose(p) || p.getAbilities().flying || p.horizontalCollision && age > 2) return;
      if (age == 1) {
         LivingEntity v = c.ahead(p, c.form == 1 ? 5 : c.form < 12 ? 6 : 7.5);
         c.mark = v == null ? -1 : v.getId();
      }
      if (c.mark < 0 || !(p.level().getEntity(c.mark) instanceof LivingEntity v) || !v.isAlive()) return;
      double gap = flat(v.position().subtract(p.position())).length() - (Luffy.is(c.form) ? 2.6 : 1.75) - v.getBbWidth() * 0.4, dy = v.getY() - p.getY();
      boolean up = dy > 1.1 && dy < (c.form < 12 ? 3.4 : 6) && !v.onGround();
      if (gap < 0.25 && !up) return;
      if (gap < 0.25 && !p.onGround()) gap = 0;
      double top = c.form == 1 ? 0.6 : c.form < 14 ? 0.8 : 1.05;
      Vec3 d = toward(p, v).scale(Mth.clamp(gap / (contact - age + 0.4), 0, top));
      push(p, new Vec3(d.x, up ? Math.min(0.62, dy / (contact - age + 0.5)) : p.getDeltaMovement().y, d.z));
   }

   /** both in the air, and the blow is not the one that sends him off: they stay up there with each other */
   static void hang(Combat c, ServerPlayer p, LivingEntity v, double force) {
      if (force >= 0.55 || p.onGround() || v.onGround() || p.getAbilities().flying || !loose(p) || v.getY() - p.getY() > 3) return;
      Vec3 m = p.getDeltaMovement();
      push(p, new Vec3(m.x * 0.35, 0.24, m.z * 0.35));
      Vec3 way = toward(p, v);
      shove(v, new Vec3(way.x * 0.06, 0.27, way.z * 0.06));
   }

   // ------------------------------------------------------------------ after him
   /** he was sent flying and the key was pressed again: run him down where he is */
   static boolean chase(Combat c, ServerPlayer p, LivingEntity v) {
      if (Combat.defending(v, p) || Combat.slipping(v) || v instanceof Rival r && (r.changing() || r.slipping()) || v.isPassenger()) return false;
      c.queued = false;
      c.begin(p, Denji.Move.DASH);
      c.chase = v.getUUID();
      c.finish = 0;
      c.target = v.getId();
      c.chaseUntil = p.tickCount + 16;
      c.safeUntil = p.tickCount + 60;
      if (v instanceof ServerPlayer q && Combat.players.get(q) != null) Combat.players.get(q).hunted = p.tickCount + 16;
      Flight.forget(v);
      c.sync(p);
      return true;
   }

   /** true = this tick belongs to the hunt */
   static boolean hunt(Combat c, ServerPlayer p) {
      if (c.chase == null) return false;
      boolean over = !(p.serverLevel().getEntity(c.chase) instanceof LivingEntity w) || !w.isAlive() || !loose(p) || w.distanceToSqr(p) > 900;
      if (over) {
         c.chase = null;
         c.finish = 0;
         return false;
      }
      LivingEntity v = (LivingEntity)p.serverLevel().getEntity(c.chase);
      Vec3 way = toward(p, v);
      p.fallDistance = 0;
      if (c.finish == 0) {
         double top = c.form <= 3 || c.form == 11 ? 1.35 : 1.9;
         Vec3 to = v.position().add(v.getDeltaMovement().multiply(1, 0.6, 1)).subtract(way.scale(1.6)).subtract(p.position());
         if (p.position().distanceToSqr(v.position()) < 6.8) {
            arrive(c, p, v);
         } else if (p.tickCount > c.chaseUntil || p.horizontalCollision && c.age > 5) {
            c.chase = null;
            if (c.age >= 8) { drop(c); c.sync(p); }
            return false;
         } else {
            // a man on the ground has to jump for it: up in one go, the rest is the run
            double rise = c.form <= 3 || c.form == 11 ? Mth.clamp(to.y * 0.42, -0.9, 0.72) : Mth.clamp(to.y * 0.6, -1.4, 1.3);
            Vec3 run = flat(to);
            run = run.scale(Math.min(1, top / Math.max(0.01, run.length())));
            push(p, new Vec3(run.x, rise, run.z));
            if (c.age > 11) c.age = 6;
         }
         return true;
      }
      int touch = c.touch();
      if (c.age < touch) {
         // the breath before it: he hangs there, and may still think of something
         push(p, flat(v.position().subtract(way.scale(1.9)).subtract(p.position())).scale(0.35).add(0, Mth.clamp((v.getY() - p.getY()) * 0.3 + 0.075, -0.4, 0.4), 0));
         if (!v.onGround()) shove(v, new Vec3(v.getDeltaMovement().x * 0.4, 0.075, v.getDeltaMovement().z * 0.4));
         return true;
      }
      int kind = c.finish;
      c.chase = null;
      c.finish = 0;
      if (v instanceof Rival r && p.getRandom().nextFloat() < r.reads(Script.PURSUIT) * 0.8F) {
         r.answered(p, p.getRandom().nextBoolean() ? 1 : -1);
         return true;
      }
      if (p.distanceToSqr(v) > 14 || Combat.slipping(v)) return true;
      boolean on = c.hit(p, v, kind == 2 ? 12 : kind == 3 ? 15 : 9, kind == 1 ? 0.3 : 1.05);
      if (!on || !v.isAlive() || Combat.defending(v, p)) return true;
      if (kind == 1) {
         // up again, and again after him
         shove(v, way.scale(0.5).add(0, 0.95, 0));
         window(c, p, v, 4);
      } else if (kind == 2) {
         shove(v, way.scale(0.45).add(0, -1.5, 0));
         Flight.follow(p, v, way, 0.8);
      } else {
         shove(v, way.scale(1.9).add(0, 0.34, 0));
         Flight.follow(p, v, way, 0.75);
      }
      if (kind != 1) {
         c.pursuitUntil = -1;
         c.pursuitReady = p.tickCount + 46;
      }
      return true;
   }

   static void window(Combat c, ServerPlayer p, LivingEntity v, int wait) {
      c.pursued = v.getUUID();
      c.pursuitFrom = p.tickCount + wait;
      c.pursuitUntil = p.tickCount + 34;
      c.pursuitReady = p.tickCount;
   }

   private static void arrive(Combat c, ServerPlayer p, LivingEntity v) {
      java.util.UUID who = c.chase;
      int kind = v.onGround() ? 3 : c.pursuits % 2 == 0 ? 1 : p.getRandom().nextInt(3) == 0 ? 3 : 2;
      c.pursuits++;
      c.begin(p, kind == 1 ? Denji.Move.SLASH4 : kind == 2 ? Denji.Move.SLASH3 : Denji.Move.COUNTER);
      c.chase = who;
      c.finish = kind;
      c.target = v.getId();
      c.sync(p);
      if (v instanceof ServerPlayer q && Combat.players.get(q) != null) Combat.players.get(q).hunted = p.tickCount + 12;
      if (v instanceof Rival r) r.stagger(8);
   }

   /** thrown, and somebody is coming: whoever can, leaves the line of it in mid air */
   static boolean escape(Combat c, ServerPlayer p) {
      if (p.tickCount > c.hunted || c.thrownAt < 0 || !loose(p) || !Ichigo.armed(c.form)) return false;
      c.hunted = -1;
      c.thrownAt = -1;
      c.techBuffer = -100;
      c.parriedUntil = 0;
      c.begin(p, Denji.Move.valueOf(c.techKey.name()));
      push(p, c.facing.scale(c.form <= 3 || c.form == 11 ? 0.8 : 1.15).add(0, 0.3, 0));
      c.untouchable = p.tickCount + 9;
      c.safeUntil = p.tickCount + 50;
      c.counterUntil = p.tickCount + 28;
      c.readyAt[6] = p.tickCount + 14;
      c.gain(p, 12);
      c.sync(p);
      Saga.Gap.send(p, null, Saga.Gap.ROLL, 10, p.position());
      return true;
   }

   // ------------------------------------------------------------------ the finisher, in the middle of the fight
   /** where he strikes from: n in front, f from behind, l and r from the side, a from above, c from where he stands */
   private static final String[] STEP = new String[60];
   /** what it does to the other: . holds him, u up, d down, p away, k closer; the last blow has its own way */
   private static final String[] GIVE = new String[60];

   private static void put(int f, String step, String give) {
      STEP[f] = step;
      GIVE[f] = give;
   }

   static {
      put(1, "nlnn", ".k.x");
      put(2, "nlrnnn", ".k..kx");
      put(3, "nlrnnaa", "..k.u.d");
      put(11, "nlnna", "..kud");
      put(12, "nna", "pud");
      put(13, "nna", "u.d");
      put(14, "nfrflc", ".p...x");
      put(15, "nnfnn", "k..kx");
      put(16, "nccc", "p..x");
      put(17, "nc", ".x");
      put(18, "ncc", "u.x");
      put(19, "nfrnn", "..k.x");
      put(20, "nfrfn", "..u.x");
      put(21, "nlnc", ".ukx");
      put(22, "nnca", "k.ud");
      put(23, "nna", "..d");
      put(24, "nfnfa", ".k.ud");
      put(31, "cccc", "k..x");
      put(32, "nfrflc", "...u.x");
      put(33, "nccc", "u..d");
      put(41, "cffn", "...x");
      put(42, "nffrn", "....x");
      put(43, "ccccc", "k...x");
      put(44, "ccccc", "....x");
      put(45, "nnc", "..x");
      put(46, "cccc", ".u.x");
      put(47, "ncccc", "u...d");
      put(48, "ccccccc", ".u.u..x");
      put(49, "cccccc", "u.u..d");
      put(50, "nlrnn", "..k.x");
      put(51, "nfrna", "..k.d");
      put(52, "nfrfn", "..ukx");
      put(53, "nnnna", "...ud");
      put(54, "nlrna", "..kud");
      put(55, "nfafa", "p.d.d");
      put(56, "nlrnn", "p.k.x");
      put(57, "cccnn", "..k.x");
      put(58, "nfrfn", ".uk.x");
      put(59, "nnnna", "u.k.d");
   }

   static char step(int form, int i) { if (Sung.is(form)) return Sung.stepCode(form, i); if (Jin.is(form)) return Jin.stepCode(form, i); String s = form < 60 ? STEP[form] : null; return s == null || i < 0 || i >= s.length() ? 'n' : s.charAt(i); }
   static char give(int form, int i) { if (Sung.is(form)) return Sung.giveCode(form, i); if (Jin.is(form)) return Jin.giveCode(form, i); String s = form < 60 ? GIVE[form] : null; return s == null || i < 0 || i >= s.length() ? '.' : s.charAt(i); }

   /** the velocity that brings him to the place of blow i in so many ticks, round the other and never through him */
   static Vec3 run(LivingEntity a, LivingEntity v, int form, int i, int left) { return run(a, a.position(), v, form, i, left); }

   private static Vec3 run(LivingEntity a, Vec3 at, LivingEntity v, int form, int i, int left) {
      char s = step(form, i);
      Vec3 out = flat(at.subtract(v.position()));
      double r = out.length(), now = Math.atan2(out.z, out.x), y = v.getY() - at.y;
      double far = Luffy.is(form) && s != 'f' ? form == 59 ? 4.2 : 2.7 : 1.95 + v.getBbWidth() * 0.35, turn = 0;
      switch (s) {
         case 'c' -> far = Mth.clamp(r, 3.4, 6.5);
         case 'l' -> turn = 1.7;
         case 'r' -> turn = -1.7;
         case 'f' -> turn = i % 2 == 0 ? Math.PI : -Math.PI;
         case 'a' -> far = 1.5;
         default -> {}
      }
      // the turn is spread over the ticks that are left of it
      int span = Math.max(1, Math.min(left, 5));
      double ang = left > 5 || s != 'f' && s != 'l' && s != 'r' ? now : now + turn / 5.0;
      double want = r + (far - r) / span;
      if (turn != 0 && left <= 5) want = Math.max(want, 1.7);
      Vec3 goal = v.position().add(Math.cos(ang) * want, 0, Math.sin(ang) * want).add(flat(v.getDeltaMovement()).scale(0.5));
      Vec3 d = flat(goal.subtract(at));
      double top = form == 1 ? 0.62 : form <= 3 || form == 11 ? 0.95 : 1.55;
      if (s == 'c') top = 0.35;
      if (d.length() > top) d = d.normalize().scale(top);
      double up = a.getDeltaMovement().y;
      if (s == 'a') up = left >= 4 ? Math.max(up, Math.min(0.9, (y + 3.0) / 5)) : left <= 1 ? Math.min(0.55 * y, -0.35) : up;
      else if (y > 0.8 && !v.onGround()) up = s == 'c' ? up : Mth.clamp(y / Math.max(1.5, left), 0, 0.8);
      else if (y < -0.8) up = Math.max(-1.1, y / Math.max(1.5, left));
      return new Vec3(d.x, up, d.z);
   }

   /** every tick of it before the last blow */
   static void rush(Combat c, ServerPlayer p, LivingEntity v, int t) {
      int[] beats = Finale.beats(c.form);
      int i = 0;
      while (i < beats.length && beats[i] <= t) i++;
      if (i >= beats.length || !loose(p) || p.getAbilities().flying) return;
      p.fallDistance = 0;
      // his own game moves him and tells us a tick or two later: steer by where he will be, not by where he was
      Vec3 real = new Vec3(p.xo, p.yo, p.zo);
      if (c.path == null || t <= 1 || c.path.distanceToSqr(real) > 20) { c.path = real; c.pushed = Vec3.ZERO; }
      Vec3 q = c.path.lerp(real.add(c.pushed), 0.25);
      c.path = new Vec3(q.x, real.y + (p.onGround() ? 0 : c.pushed.y), q.z);
      c.pushed = run(p, c.path, v, c.form, i, beats[i] - t);
      c.path = c.path.add(c.pushed);
      push(p, c.pushed);
      if (i > 0 && !v.onGround() && !(v instanceof Player) && v.getDeltaMovement().y < 0.05) {
         // what is up stays up until he is done with it
         Vec3 m = v.getDeltaMovement();
         shove(v, new Vec3(m.x * 0.6, Math.max(m.y, 0.03), m.z * 0.6));
      }
   }

   /** what blow i of the finisher does to him */
   static void dealt(LivingEntity a, LivingEntity v, int form, int i, boolean last) {
      Vec3 way = toward(a, v);
      switch (give(form, i)) {
         case 'u' -> shove(v, way.scale(0.12).add(0, 0.62, 0));
         case 'p' -> shove(v, way.scale(0.95).add(0, 0.3, 0));
         case 'k' -> shove(v, way.scale(-0.35).add(0, 0.12, 0));
         case 'd' -> shove(v, way.scale(0.4).add(0, v.onGround() ? 0.5 : -1.5, 0));
         case 'x' -> {}
         default -> shove(v, way.scale(0.07).add(0, v.onGround() ? 0.04 : 0.12, 0));
      }
      if (last && a instanceof ServerPlayer p && give(form, i) == 'd') Flight.follow(p, v, way, 0.95);
   }
}
