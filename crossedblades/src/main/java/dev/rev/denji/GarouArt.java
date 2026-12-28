package dev.rev.denji;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

/**
 * How Garou fights, decided on the server. Eight bodies, eight ways: what lands, when, and what it does to the other.
 * Nothing here holds the player: every string can be left (free), and every blow asks first what the other is doing.
 * The ticks are those of tools/garou_animations.py.
 */
final class GarouArt {
   private GarouArt() {}

   static final int[] FINISH = {100, 96, 98, 104, 98, 110, 114, 126}, RITE = {46, 50, 56, 52, 56, 62, 64, 74}, REVEAL = {20, 24, 31, 29, 31, 33, 37, 44};
   static final int[][] BEATS = {{8, 14, 20, 30, 34, 38, 42, 46, 72}, {6, 10, 16, 22, 28, 34, 41, 45, 49, 53, 57, 71}, {8, 12, 15, 18, 26, 29, 32, 35, 38, 41, 44, 52, 58, 70}, {28, 32, 36, 40, 44, 70},
      {10, 14, 17, 20, 23, 26, 29, 32, 35, 38, 41, 44, 62, 72}, {14, 24, 40, 48, 76}, {8, 11, 14, 17, 22, 60, 63, 66, 69, 73, 88}, {10, 18, 24, 30, 36, 56, 66, 98}};
   /** contacts of the five cuts and of the answer, form by form */
   static final int[][][] CUTS = {
      {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 10}}, {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 11}}, {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 11}}, {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 11}},
      {{3, 6, 9}, {3, 6, 9}, {5, 8, 12}, {4, 8}, {8}, {5, 8, 11}}, {{6}, {6}, {8}, {7}, {11}, {7, 12}}, {{4, 6, 8, 10}, {4, 8}, {7, 12}, {5, 9}, {9}, {5, 8, 11}}, {{4, 8}, {4, 8}, {7, 12}, {5, 9}, {9}, {7}}};
   static final int[][] FLURRY = {{4, 6, 8, 10, 12, 14, 17, 21}, {4, 6, 8, 10, 13, 15, 17, 21}, {4, 6, 8, 10, 12, 14, 17, 21}, {4, 7, 10, 13, 16, 20}, {3, 5, 7, 9, 11, 13, 15, 17, 21}, {5, 9, 14, 20}, {4, 6, 8, 10, 12, 14, 17, 21}, {4, 7, 10, 13, 16, 21}};
   static final int[][] ULTIMATE = {{8, 11, 14, 17, 20, 23, 26, 33}, {8, 12, 16, 20, 24, 32}, {8, 11, 14, 17, 20, 23, 31}, {12, 16, 20, 32}, {8, 10, 12, 14, 16, 19, 21, 23, 25, 32}, {13, 20, 29}, {14, 17, 20, 23, 33}, {22, 24, 26, 28, 30, 32, 34}};

   static final int WILD = 223, ART = 210, GUARD = 211, BREAK = 212, CATCH = 213, PERFECT = 214, DEFLECT = 215, GATE = 216, ADAPT = 217, BEAM = 218, NUKE = 219, STAR = 220, VOLLEY = 221, CLASH = 222;

   static int length(int f, Denji.Move m) {
      return switch (m) {
         case EXECUTION -> FINISH[f - 90];
         case SHIFT -> RITE[f - 90];
         case SLASH1, SLASH2, DASH, LUNGE -> 14;
         case SLASH3, SLASH5, COUNTER, WAVE -> f == 95 && m == Denji.Move.SLASH5 ? 20 : 18;
         case SLASH4, GRIP -> 16;
         case ULTIMATE -> 42;
         case PARRY -> 10;
         default -> m.length;
      };
   }

   static int cut(Denji.Move m) { return switch (m) { case SLASH1 -> 0; case SLASH2 -> 1; case SLASH3 -> 2; case SLASH4 -> 3; case SLASH5 -> 4; case COUNTER -> 5; default -> -1; }; }

   /** the ticks in which something lands: the painter asks for them too */
   static int[] beats(int f, Denji.Move m) {
      int i = f - 90, k = cut(m);
      if (k >= 0) return CUTS[i][k];
      return switch (m) {
         case FLURRY -> FLURRY[i];
         case ULTIMATE -> ULTIMATE[i];
         case EXECUTION -> BEATS[i];
         case WAVE -> new int[]{9};
         case CROSS -> new int[]{7, 13};
         case BURST -> i == 1 ? new int[]{12, 15, 18} : i == 5 ? new int[]{6, 12, 18} : i == 7 ? new int[]{18} : new int[]{6, 9, 12, 15, 18};
         case GRIP -> new int[]{6, 11};
         case SMASH -> new int[]{13};
         case LUNGE -> new int[]{6};
         case SIGNATURE -> i == 0 ? new int[]{20} : i == 1 || i == 7 ? new int[]{11, 15} : i == 2 ? new int[]{6, 9, 13} : new int[]{11};
         default -> new int[0];
      };
   }

   /** from when the body is free again */
   static int free(Combat c) {
      int f = c.form, k = cut(c.move);
      if (k >= 0) { int[] b = CUTS[f - 90][k]; return b[b.length - 1] + (k == 4 || f == 95 ? 3 : 2); }
      return switch (c.move) {
         case SHIFT -> c.form == c.target ? REVEAL[c.target - 90] + 8 : 1000;
         case EXECUTION -> BEATS[f - 90][BEATS[f - 90].length - 1] + (f == 97 ? 14 : 6);
         case PARRY -> 3;
         case DASH -> 7;
         case LUNGE -> 9;
         case GRIP -> 13;
         case SMASH -> 16;
         case WAVE -> 12;
         case CROSS -> 15;
         case BURST -> 20;
         case FLURRY -> 22;
         case SIGNATURE -> Garou.mem(c).clone != null ? 20 : f == 90 ? 22 : f == 91 || f == 97 || f == 92 ? 17 : 14;
         case ULTIMATE -> f == 97 ? 36 : 35;
         case DODGE_BACK, DODGE_FORWARD, DODGE_LEFT, DODGE_RIGHT -> 6;
         default -> c.move.length - 3;
      };
   }

   // ------------------------------------------------------------------ what is heard
   /** two or three layers for a blow that lands: flesh, weight, and what is his own */
   static void contact(Combat c, LivingEntity v, int how) {
      speaks = c.form;
      int n = c.age + v.getId();
      switch (c.form) {
         case 90 -> { snd(v, n % 2 == 0 ? "lf_punch" : "wang_hit2", 0.6F, 1.25F); if (how >= 2) snd(v, "wang_palm", 0.45F + 0.15F * how, 1.2F); }
         case 91 -> { snd(v, n % 2 == 0 ? "wang_hit" : "wang_hit2", 0.75F, 0.95F); if (how >= 3) { snd(v, "wang_heavy", 0.7F, 1.15F); snd(v, "wang_bones", 0.5F, 1.2F); } }
         case 92 -> { snd(v, "sung_hit", 0.7F, 1.05F); if (how >= 2) snd(v, "wang_hit", 0.6F, 0.9F); if (how >= 3) snd(v, "sung_pierce", 0.55F, 0.85F); }
         case 93 -> { snd(v, "wang_hit2", 0.75F, 1.1F); if (how >= 3) { snd(v, "wang_heavy", 0.75F, 1.05F); snd(v, "wang_gust", 0.5F, 1.4F); } }
         case 94 -> { snd(v, "wang_hit", 0.7F, 1.35F); if (how >= 3) { snd(v, "wang_heavy", 0.85F, 1.2F); snd(v, "wang_crack", 0.45F, 1.4F); } }
         case 95 -> { snd(v, "lf_hammer", 0.8F, 0.85F); snd(v, "wang_heavy", 0.6F + 0.15F * how, 0.82F); if (how >= 3) snd(v, "wang_bones", 0.6F, 0.75F); }
         case 96 -> { snd(v, n % 2 == 0 ? "lf_punch" : "wang_hit", 0.75F, 0.95F); if (how >= 3) snd(v, "wang_heavy", 0.85F, 1); }
         default -> { snd(v, "wang_hit", 0.65F, 0.8F); if (how >= 2) snd(v, "wang_heavy", 0.6F, 0.85F); if (how >= 3) snd(v, "wang_gravity", 0.45F, 1.5F); }
      }
   }
   /** the moves are heard when something happens in them (see step); only what has no tick of its own is here */
   static void cue(ServerPlayer p, int f, String n, float vol) {
      if (Garou.is(f)) speaks = f;
      switch (n) {
         case "guard" -> snd(p, f == 90 ? "wang_whoosh" : f >= 95 ? "wang_stomp" : "sung_swift", 0.35F * vol, 1.3F);
         case "deflect", "parry" -> { snd(p, "wang_stop", 0.8F * vol, f == 95 ? 0.8F : f == 90 ? 1.35F : 1.1F); if (f == 90) snd(p, "wang_palm", 0.5F, 1.5F); if (f >= 95) snd(p, "wang_heavy", 0.4F, 1.3F); }
         case "hit" -> snd(p, "wang_hit2", 0.7F * vol, 1);
         case "impact_heavy" -> snd(p, "wang_heavy", 0.8F * vol, 1);
         default -> { if (n.startsWith("dodge")) snd(p, f == 97 ? "wang_blink" : f == 96 ? "wang_gust" : f == 95 ? "wang_step" : "wang_dodge", 0.7F * vol, f == 94 ? 1.3F : 1); else if (n.equals("dash") || n.equals("lunge")) snd(p, f == 92 ? "wang_step" : f == 97 ? "wang_blink" : "wang_whoosh", 0.7F * vol, 0.95F); }
      }
   }
   /** fist against fist */
   static void clashed(Combat c, ServerPlayer p, Vec3 at, Vec3 way) { if (Garou.is(c.form)) Wang.fx(p, -1, at, way, CLASH, c.form); }

   // ------------------------------------------------------------------ what he keeps in mind while he fights
   static final class Mind {
      LivingEntity prey;
      Vec3 from = Vec3.ZERO, aim = Vec3.ZERO;
      float stored;
      int stops, wild, slipReady, lastHurt = -100, gate = -100;
      boolean stand, armor;
      final Map<UUID, Integer> wear = new HashMap<>();
      final Set<Integer> seen = new HashSet<>();
   }
   private static final Map<Combat, Mind> MINDS = new WeakHashMap<>();
   static Mind mind(Combat c) { return MINDS.computeIfAbsent(c, x -> new Mind()); }

   static void art(Combat c, ServerPlayer p, LivingEntity v, Vec3 at, Vec3 dir, int phase) { Wang.fx(p, v == null ? -1 : v.getId(), at, dir, ART, c.move.ordinal() << 8 | phase); }
   /** every form speaks with its own things: the same event is water for one, stone for another and starlight for the last */
   private static final List<Map<String, String>> VOICE = new ArrayList<>();
   private static int speaks = 90;
   static {
      for (String form : new String[]{
         "palm tide,gust water,whoosh water,hit jab,hit2 jab,punch jab,heavy blow,stop turn,dodge water,step scrape,charge swell,sky tide",
         "hit jab,hit2 rend,heavy blow,bones bone,cut claw,whoosh swing,air swing,step scrape,roar howl,dodge swing,stop turn,gust claw",
         "cut claw,hit rend,hit2 rend,bones bone,heavy blow,whoosh claw,roar howl,step scrape,pierce rend,dodge claw,stop turn,gust vortex,punch rend",
         "gust spin,hit2 drill,hit jab,heavy drill,hole vortex,whoosh spin,step scrape,stop turn,dodge spin,roar howl,punch jab",
         "hit jab,hit2 void,heavy void,cut spark,swift spark,crack void,blink afterimage,dodge afterimage,thunder void,stop turn,step afterimage,punch jab,pierce spark",
         "heavy hammer,hammer hammer,hit hammer,hit2 hammer,bones bone,stomp quake,fissure quake,step tread,gust swing,whoosh swing,stop turn,dodge tread,roar howl",
         "gust flap,heavy blow,hit jab,hit2 blow,punch jab,bones bone,whoosh flap,stop turn,dodge flap,step flap,roar howl,stomp quake",
         "hit star,hit2 star,heavy star,portal gate,sky nova,cutspace ray,charge swell,blink gate,whoosh swing,stop turn,dodge gate,dao swell,hole vortex"}) {
         Map<String, String> m = new HashMap<>();
         for (String q : form.split(",")) m.put(q.substring(0, q.indexOf(' ')), "garou_" + q.substring(q.indexOf(' ') + 1));
         VOICE.add(m);
      }
   }
   static final String[] SOUNDS = Arrays.stream("swing jab blow bone scrape turn strain heart water tide claw rend growl howl spin drill vortex spark void afterimage quake hammer tread flap dive star gate swell ray nova".split(" ")).map(x -> "garou_" + x).toArray(String[]::new);
   private static void snd(LivingEntity e, String n, float vol, float pitch) {
      n = VOICE.get(speaks - 90).getOrDefault(n.substring(n.indexOf('_') + 1), n);
      Luffy.at(e, n, vol, Math.max(0.55F, 0.55F * pitch + 0.45F) * (0.96F + e.getRandom().nextFloat() * 0.08F)); }
   private static boolean hot(int t, int... at) { for (int a : at) if (a == t) return true; return false; }
   private static int which(int t, int[] at) { for (int i = 0; i < at.length; i++) if (at[i] == t) return i; return -1; }
   private static LivingEntity first(List<LivingEntity> l) { return l.isEmpty() ? null : l.get(0); }

   // ------------------------------------------------------------------ one blow, and what the other was doing when it came
   /** weight 1 = a jab, 2 = a blow, 3 = one that is meant. true = it landed and he lives */
   static boolean land(Combat c, ServerPlayer p, LivingEntity v, float dmg, int weight) {
      Mind m = mind(c);
      Vec3 w = Wang.to(p, v);
      if (Combat.defending(v, p) && c.move != Denji.Move.EXECUTION) {
         // a guard is not a wall: it wears, and then it goes
         int need = v instanceof Player ? 7 : 5, n = m.wear.merge(v.getUUID(), weight + (c.form == 95 ? 1 : 0), Integer::sum);
         Vec3 at = v.position().subtract(w.scale(v.getBbWidth() * 0.5 + 0.25)).add(0, v.getBbHeight() * 0.65, 0);
         if (n < need) {
            Wang.fx(p, v.getId(), at, w, GUARD, n);
            snd(v, c.form >= 95 ? "wang_stop" : "sung_guard", 0.75F, 1.1F + n * 0.06F);
            Wang.shove(v, w.scale(0.12 + 0.1 * weight));
            return false;
         }
         m.wear.remove(v.getUUID());
         Wang.fx(p, v.getId(), at, w, BREAK, weight);
         snd(v, "wang_shatter", 0.9F, 1.15F);
         snd(v, "wang_heavy", 0.7F, 1.2F);
         if (v instanceof ServerPlayer q && Combat.players.get(q) != null) { Combat o = Combat.players.get(q); o.clearAction(); o.parriedUntil = q.tickCount + 16; o.sync(q); }
         if (v instanceof Rival r) r.stagger(18);
         if (v instanceof Player q) q.disableShield(true);
         Flow.window(c, p, v, 3);
      }
      float k = 1;
      // he walks into it: his own way is added to the fist
      double closing = -new Vec3(v.getX() - v.xo, 0, v.getZ() - v.zo).dot(w);
      if (closing > 0.1) k += (float)Math.min(0.32, closing * 0.7) * (c.form == 90 ? 1.5F : 1);
      boolean caught = v instanceof ServerPlayer q && Combat.players.get(q) != null && winding(Combat.players.get(q)) || v instanceof Rival r && winding(r);
      if (caught) {
         k += 0.24F;
         Wang.fx(p, v.getId(), Wang.mid(v), w, CATCH, weight);
         if (v instanceof Rival r) r.stagger(9);
      } else if (v.getLookAngle().multiply(1, 0, 1).normalize().dot(w) > 0.55) k += 0.14F;      // from behind
      if (c.form == 91 && v.getHealth() < v.getMaxHealth() * 0.4F) k += 0.16F;                   // blood in the water
      if (c.form == 92) k += m.wild * 0.0025F;
      if (!Wang.hit(c, p, v, dmg * k)) return false;
      m.prey = v;
      if (c.form == 92 && Garou.mem(c).clone == null) { int had = m.wild / 20; m.wild = Math.min(100, m.wild + 3 + weight); if (m.wild / 20 != had) { Wang.fx(p, -1, p.position(), Wang.way(p), WILD, m.wild); if (m.wild >= 60) { speaks = 92; snd(p, "garou_growl", 0.8F, 1); } } if (p.getHealth() < p.getMaxHealth()) p.heal(0.12F + m.wild * 0.004F); }
      return true;
   }
   private static boolean winding(Combat o) { int t = o.touch(); return t > 0 ? o.age < t && o.age > 0 : (o.move == Denji.Move.WAVE || o.move == Denji.Move.CROSS || o.move == Denji.Move.ULTIMATE || o.move == Denji.Move.SIGNATURE) && o.age < 9; }
   private static boolean winding(Rival r) { String n = r.move(); return n != null && (n.startsWith("slash") || n.equals("smash") || n.equals("lunge") || n.equals("wave")) && r.due() > 0 && r.due() <= 8; }

   private static void move(Combat c, ServerPlayer p, LivingEntity v, Vec3 d) {
      Wang.shove(v, d);
      if (d.y >= 0.6) Flow.window(c, p, v, 3);
   }
   /** whoever stands before him */
   private static boolean on(Combat c, ServerPlayer p, double range, double wide, double cos, float dmg, int weight, double fwd, double up) { return on(c, p, range, wide, cos, dmg, weight, v -> move(c, p, v, Wang.to(p, v).scale(fwd).add(0, up, 0))); }
   private static boolean on(Combat c, ServerPlayer p, double range, double wide, double cos, float dmg, int weight, Consumer<LivingEntity> then) {
      c.lastImpact = -1;
      boolean any = false;
      for (LivingEntity v : Wang.front(c, p, range, wide, cos)) if (land(c, p, v, dmg, weight)) { any = true; then.accept(v); }
      return any;
   }
   /** whoever stands round him */
   private static void all(Combat c, ServerPlayer p, Vec3 at, double range, float dmg, int weight, Consumer<LivingEntity> then) {
      c.lastImpact = -1;
      for (LivingEntity v : Wang.round(c, p, at, range)) if (land(c, p, v, dmg, weight)) then.accept(v);
   }
   /** a blow after which he flies, through what stands there */
   private static boolean off(Combat c, ServerPlayer p, double range, double wide, double cos, float dmg, Vec3 dir, double speed, int ticks, float crash, double crater) {
      c.lastImpact = -1;
      boolean any = false;
      for (LivingEntity v : Wang.front(c, p, range, wide, cos)) any |= off(c, p, v, dmg, dir, speed, ticks, crash, crater);
      return any;
   }
   private static boolean off(Combat c, ServerPlayer p, LivingEntity v, float dmg, Vec3 dir, double speed, int ticks, float crash, double crater) {
      if (!(v instanceof Player) && Wang.movable(v)) { float k = Ichigo.multiplier(c.form) * 1.6F, left = v.getHealth(); if (left > 2 && dmg * k >= left) dmg = (left - 1) / k; }
      if (!land(c, p, v, dmg, 3)) return false;
      Wang.fling(c, p, v, dir, speed, ticks, crash, crater);
      return true;
   }
   /** the feet carry the next blow to where the last one has left him */
   private static void after(Combat c, ServerPlayer p, double reach, double top) {
      LivingEntity v = mind(c).prey;
      if (v == null || !v.isAlive() || v.level() != p.level() || p.isCrouching()) v = first(Wang.front(c, p, reach + 5, 3, 0.2));
      if (v == null || p.distanceToSqr(v) > 90) return;
      double gap = p.distanceTo(v) - 1.6 - v.getBbWidth() * 0.4, dy = v.getY() - p.getY();
      if (gap < 0.2 && Math.abs(dy) < 0.7) return;
      Vec3 w = Wang.to(p, v).scale(Mth.clamp(gap * 0.45, -0.1, top));
      Wang.push(p, new Vec3(w.x, !p.onGround() || dy > 0.8 ? Mth.clamp(dy * 0.4 + 0.06, -0.7, 0.8) : p.getDeltaMovement().y, w.z));
   }
   private static void lie(ServerPlayer p, double k) { Wang.push(p, new Vec3(p.getDeltaMovement().x * k, p.getDeltaMovement().y, p.getDeltaMovement().z * k)); }

   // ------------------------------------------------------------------ somebody strikes at him
   static void began(Combat c, ServerPlayer p, Denji.Move m) {
      Mind q = mind(c);
      q.prey = null; q.seen.clear(); q.stops = 0; q.stored = 0; q.stand = false;
      q.armor = c.form == 95 && m != Denji.Move.GUARD && !m.dodge();
      q.from = p.position();
      q.aim = Wang.way(p);
      if (m == Denji.Move.DASH) Wang.push(p, new Vec3(p.getDeltaMovement().x * 0.3, Math.max(0, p.getDeltaMovement().y), p.getDeltaMovement().z * 0.3));
      if (m.dodge()) {
         double k = switch (c.form) { case 91, 92 -> 1.05; case 94 -> 0.8; case 95 -> 0.62; case 96 -> 1.15; case 97 -> 0; default -> 0.88; };
         Wang.push(p, c.facing.scale(k).add(0, c.form == 96 && !p.onGround() ? 0.16 : Math.min(0, p.getDeltaMovement().y), 0));
      }
   }

   /** true = this blow has been dealt with */
   static boolean avoid(LivingAttackEvent e) {
      if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
      Combat c = Combat.players.get(p);
      if (c == null || !Garou.is(c.form) || Saga.busy(p)) return false;
      var d = e.getSource().getDirectEntity();
      if (!(d instanceof LivingEntity) && !(d instanceof Projectile)) return false;
      LivingEntity by = e.getSource().getEntity() instanceof LivingEntity l && l != p ? l : null;
      if (by == null || Wang.still(by)) return false;
      Mind m = mind(c);
      Vec3 from = Wang.flat(d.position().subtract(p.position())).normalize(), face = Wang.way(p);
      boolean seen = from.dot(face) > 0.05;
      // the river takes the blow, turns it, and keeps what was in it
      if (c.form == 90 && c.move == Denji.Move.SIGNATURE && Garou.mem(c).clone == null && c.age >= 1 && c.age <= 17 && seen) {
         e.setCanceled(true);
         m.stops++;
         m.stored = Math.min(26, m.stored + e.getAmount());
         Wang.fx(p, by.getId(), p.position().add(from.scale(0.95)).add(0, 1.35, 0), from, DEFLECT, m.stops);
         snd(p, "wang_palm", 0.7F, 1.35F);
         if (d instanceof Projectile) Wang.reflect(c, p, 3.4);
         else if (Wang.enemy(c, p, by)) {
            // past him, and off his balance
            Vec3 side = Wang.right(from).scale(m.stops % 2 == 0 ? 0.42 : -0.42);
            Wang.shove(by, side.subtract(from.scale(0.34)));
            if (by instanceof Rival r) r.stagger(8);
            m.prey = by;
         }
         c.energy = Math.min(100, c.energy + 6);
         c.gain(p, 14);
         c.sync(p);
         return true;
      }
      // out of the way in the last moment: the other strikes air and he stands where it hurts
      if (c.move.dodge() && c.age <= 3 && !m.seen.contains(-1)) {
         e.setCanceled(true);
         m.seen.add(-1);
         c.counterUntil = p.tickCount + 34;
         c.untouchable = p.tickCount + 9;
         c.readyAt[6] = Math.min(c.readyAt[6], p.tickCount + 7);
         c.energy = Math.min(100, c.energy + 12);
         c.gain(p, 18);
         Wang.fx(p, by.getId(), p.position().add(0, 1.1, 0), c.facing, PERFECT, c.form);
         snd(p, c.form == 97 ? "wang_blink" : "wang_dodge", 1, 1.25F);
         if (by instanceof Rival r) r.stagger(9);
         if (d instanceof LivingEntity && by.distanceToSqr(p) < 30 && Wang.enemy(c, p, by) && (c.form == 91 || c.form == 94 || c.form == 97)) Wang.behind(p, by, 1.5);
         c.sync(p);
         return true;
      }
      // he has seen it before, or he is faster than it: a hand, a shoulder, half a step
      int key = Garou.key(by, d), known = Garou.seen(p, key);
      int need = c.form >= 97 ? 2 : c.form == 94 ? 3 : c.form >= 95 ? 6 : 5, wait = c.form == 97 ? 34 : c.form == 94 ? 40 : 70;
      if ((c.move == Denji.Move.IDLE || c.move.clip.startsWith("slash") && c.age >= free(c)) && known >= need && p.tickCount >= m.slipReady && c.energy >= 8 && c.thrownAt < 0 && p.tickCount >= c.parriedUntil && (seen || c.form >= 94)) {
         e.setCanceled(true);
         m.slipReady = p.tickCount + wait;
         c.energy -= 8;
         c.counterUntil = p.tickCount + 24;
         Garou.sight(p, key, 1);
         Vec3 at = p.position().add(from.scale(0.8)).add(0, 1.35, 0);
         Wang.fx(p, by.getId(), at, from, ADAPT, Math.min(20, known));
         snd(p, c.form == 97 ? "wang_portal" : "wang_dodge", 0.7F, 1.3F);
         if (d instanceof Projectile) Wang.reflect(c, p, 3.4);
         if (c.form == 97 && d instanceof LivingEntity && Wang.enemy(c, p, by)) {
            // his fist goes into a hole in the air, and comes out behind his own head
            Wang.fx(p, by.getId(), at, from, GATE, 2);
            Wang.later(c, p, 3, () -> { if (by.isAlive() && Wang.hit(c, p, by, Math.min(12, 3 + e.getAmount()))) Wang.shove(by, from.scale(-0.35).add(0, 0.1, 0)); });
         }
         c.begin(p, p.getRandom().nextBoolean() ? Denji.Move.DODGE_LEFT : Denji.Move.DODGE_RIGHT);
         m.stand = true;
         m.seen.add(-1);
         Wang.push(p, new Vec3(0, Math.min(0, p.getDeltaMovement().y), 0));
         c.sync(p);
         return true;
      }
      return false;
   }

   /** what gets through is less for him who knows it, or who is a mountain */
   static float soften(Combat c, ServerPlayer p, int known) {
      float k = 1 - Math.min(c.form == 97 ? 0.55F : 0.24F + 0.028F * (c.form - 90), known * (c.form == 97 ? 0.055F : 0.026F));
      if (mind(c).armor && c.move != Denji.Move.IDLE) k *= 0.62F;
      return k;
   }

   /** every tick, whatever he does */
   /** a server that forbids flying throws out whoever hangs in the air for four seconds: being held up by him, or by his own wings, is not flying */
   private static final java.lang.reflect.Field ALOFT = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.server.network.ServerGamePacketListenerImpl.class, "f_9737_");
   private static void aloft(LivingEntity e) {
      if (e instanceof ServerPlayer p) try { ALOFT.setInt(p.connection, 0); } catch (IllegalAccessException x) { throw new IllegalStateException(x); }
   }

   static void pulse(Combat c, ServerPlayer p) {
      if (Garou.is(c.form)) speaks = c.form;
      if (!Garou.is(c.form)) return;
      if (c.move != Denji.Move.IDLE) { aloft(p); aloft(Wang.mark(c, p)); }
      else if (c.form == 96) aloft(p);
      Mind m = mind(c);
      if (c.form == 92) { if (m.wild > 0 && p.tickCount % 12 == 0 && p.tickCount - p.getLastHurtMobTimestamp() > 100) { m.wild -= 2; if (m.wild % 20 < 2) Wang.fx(p, -1, p.position(), Wang.way(p), WILD, m.wild); } } else m.wild = 0;
      if (c.form == 96 && !p.onGround() && !p.isCrouching() && !p.isFallFlying() && !p.getAbilities().flying && !p.isInWaterOrBubble() && c.thrownAt < 0 && c.move == Denji.Move.IDLE && p.getDeltaMovement().y < -0.24) {
         // the wings carry what falls
         Vec3 d = p.getDeltaMovement();
         p.setDeltaMovement(d.x, -0.24, d.z);
         p.hurtMarked = p.tickCount % 3 == 0;
         p.fallDistance = 0;
      }
      if (c.form == 97) p.fallDistance = Math.min(p.fallDistance, 1);
      if (p.tickCount % 120 == 0) m.wear.keySet().removeIf(id -> !(p.serverLevel().getEntity(id) instanceof LivingEntity v) || !v.isAlive());
      if (p.tickCount % 60 == 0) m.wear.replaceAll((k, n) -> Math.max(0, n - 1));
   }

   // ------------------------------------------------------------------ the clockwork
   static boolean step(Combat c, ServerPlayer p, int t) {
      Denji.Move m = c.move;
      Mind q = mind(c);
      if (m == Denji.Move.SHIFT) { rite(c, p, t); return true; }
      if (m == Denji.Move.EXECUTION) { finish(c, p, q, t); return true; }
      if (m == Denji.Move.PARRY) return true;
      if (m.dodge()) { slip(c, p, q, t); return true; }
      if (t == 1 && m != Denji.Move.DASH) q.prey = first(Wang.front(c, p, 9, 3, 0.2));
      int[] b = beats(c.form, m);
      int n = which(t, b);
      if (which(t + 2, b) >= 0 && (c.form != 97 || m == Denji.Move.WAVE)) whoosh(p, c.form, m, which(t + 2, b));
      for (int i = 0; i < b.length; i++) if ((i > 0 || m == Denji.Move.SMASH) && (t == b[i] - 2 || t == b[i] - 1) && b[i] - (i > 0 ? b[i - 1] : 0) > 1 && (cut(m) >= 0 || m == Denji.Move.CROSS || m == Denji.Move.FLURRY || m == Denji.Move.ULTIMATE && c.form != 97 && c.form != 95) && c.form != 97) after(c, p, 5, m == Denji.Move.ULTIMATE ? 1.1 : 0.75);
      if (n >= 0) c.struck.clear();
      switch (c.form) {
         case 90 -> water(c, p, q, m, t, n);
         case 91 -> hunt(c, p, q, m, t, n);
         case 92 -> claws(c, p, q, m, t, n);
         case 93 -> coil(c, p, q, m, t, n);
         case 94 -> still(c, p, q, m, t, n);
         case 95 -> mountain(c, p, q, m, t, n);
         case 96 -> wings(c, p, q, m, t, n);
         default -> cosmos(c, p, q, m, t, n);
      }
      return true;
   }

   private static void whoosh(ServerPlayer p, int f, Denji.Move m, int n) {
      if (n % 3 == 2 && p.onGround() && f < 96) snd(p, "garou_scrape", 0.3F, f == 95 ? 0.6F : 1);
      String s = switch (f) { case 90 -> "wang_whoosh"; case 91 -> "lf_air"; case 92 -> "sung_cut"; case 93 -> "wang_gust"; case 94 -> "sung_swift"; case 95 -> "wang_gust"; case 96 -> "wang_gust"; default -> "wang_whoosh"; };
      if (f == 92 && n % 2 == 1 || f == 94 && n % 2 == 0) s = "wang_whoosh";
      snd(p, s, 0.46F + 0.05F * Math.min(3, n), f == 95 ? 0.72F : f == 94 ? 1.45F : 1.05F + 0.09F * (n % 4));
   }

   private static void slip(Combat c, ServerPlayer p, Mind q, int t) {
      if (q.stand) return;
      if (c.form == 97) { if (t == 1) Wang.blink(p, p.position().add(c.facing.scale(5.5)), null); return; }
      if (t >= 2 && t <= 6 && !p.horizontalCollision) {
         double k = new double[]{0.84, 0.77, 0.56, 0.35, 0.15}[t - 2] * switch (c.form) { case 91, 92, 96 -> 1.16; case 94 -> 0.8; case 95 -> 0.7; default -> 0.95; };
         Vec3 d = c.facing.scale(k);
         if (c.form == 90) d = d.yRot((t - 4) * 0.22F);                       // round it, not away from it
         if (c.form == 91) d = d.yRot(t % 2 == 0 ? 0.5F : -0.5F);              // no line that could be read
         Wang.push(p, d.add(0, Math.min(0, p.getDeltaMovement().y), 0));
      }
      if (c.form == 95 && t == 5) { Wang.ground(c, p, Wang.floor(p.serverLevel(), p.position(), 2), 1.2, null, 0); }
   }

   // ------------------------------------------------------------------ becoming
   private static void rite(Combat c, ServerPlayer p, int t) {
      int f = c.target;
      if (!Garou.is(f)) return;
      int at = REVEAL[f - 90];
      speaks = f;
      if (t == 3) snd(p, "garou_strain", 0.8F, f >= 95 ? 0.7F : 1);
      if (t < at && t % 9 == 4) snd(p, "garou_heart", 0.5F + 0.02F * t, f >= 95 ? 0.7F : 1);
      if (f == 92 && t == 12 || f == 91 && t == 9 || f == 95 && t == 10) snd(p, "garou_growl", 0.9F, f == 95 ? 0.6F : 1);
      if (f == 96 && hot(t, 20, 27)) snd(p, "garou_flap", 0.8F, 1);
      if (f == 97 && t == 6) snd(p, "garou_swell", 1, 1);
      c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);
      ServerLevel l = p.serverLevel();
      if (t == 1) snd(p, f >= 95 ? "wang_bones" : "wang_charge", 0.9F, f == 97 ? 0.7F : 0.9F);
      if (t < at) {
         if (p.onGround()) Wang.push(p, Vec3.ZERO);
         else Wang.push(p, new Vec3(0, Math.max(-0.1, p.getDeltaMovement().y), 0));
         if (f == 92 && hot(t, 12, 18, 23)) snd(p, "wang_bones", 1, 1.2F - t * 0.01F);
         if (f == 94 && hot(t, 18, 26)) snd(p, "wang_crack", 0.8F, 0.9F);
         if (f == 95 && hot(t, 14, 18, 22, 26)) { snd(p, "wang_bones", 1.1F, 0.95F - t * 0.008F); Wang.ground(c, p, Wang.floor(l, p.position(), 2), 1.3 + t * 0.03, null, 0); }
         if (f == 96 && hot(t, 18, 24, 28, 33)) snd(p, "wang_bones", 0.9F, 1.15F);
         if (f == 97 && t == 18) snd(p, "wang_halt", 0.8F, 0.8F);
         if (f == 97 && t == 36) snd(p, "wang_hole", 1, 0.9F);
         if (f >= 94 && t % 6 == 0) for (LivingEntity v : Wang.round(c, p, p.position(), 4 + t * 0.12)) { Combat.slow(p, v, 12, 2); if (f == 97) Wang.shove(v, Wang.to(p, v).scale(-0.12)); }
      }
      if (t != at) return;
      c.form = f;
      c.nextForm = f;
      c.sprint(p);
      mind(c).wild = 0;
      snd(p, new String[]{"wang_gust", "wang_roar", "wang_roar", "wang_gust", "wang_thunder", "wang_sky", "wang_gust", "wang_cutspace"}[f - 90], 1.1F, f == 91 ? 1.25F : f == 92 ? 0.85F : 1);
      snd(p, f >= 94 ? "wang_sky" : "wang_heavy", f >= 95 ? 1.2F : 0.75F, f == 97 ? 0.75F : 1);
      double r = 4.2 + (f - 90) * 0.7;
      for (LivingEntity v : Wang.round(c, p, p.position(), r)) Wang.shove(v, Wang.to(p, v).scale(f == 90 ? 0.4 : 0.7 + 0.06 * (f - 90)).add(0, f == 90 ? 0.08 : 0.36, 0));
      if (f == 95) Wang.ground(c, p, Wang.floor(l, p.position().add(Wang.way(p).scale(-3)), 4), 2.6, null, 0);
      if (f == 97 || f == 94) Destruction.carve(p, l, Wang.floor(l, p.position().add(Wang.way(p).scale(-4)), 4), 1.8, 0.8, new Vec3(0, -1, 0), true);
      Garou.memory(p);
      c.sync(p);
   }

   // ================================================================== 90: water that breaks rock
   private static void water(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      switch (m) {
         case SLASH1 -> { if (n == 0) on(c, p, 4.4, 2.2, 0, 5, 1, v -> Wang.shove(v, s.scale(-0.2).add(w.scale(-0.06)))); if (n == 1) on(c, p, 4.8, 1.8, 0.05, 6, 1, 0.42, 0.06); }
         case SLASH2 -> { if (n == 0) on(c, p, 4.4, 2.2, 0, 5, 1, v -> Wang.shove(v, s.scale(0.2).subtract(w.scale(0.1)))); if (n == 1) on(c, p, 4.4, 1.7, 0.05, 7, 2, 0.34, 0.08); }
         case SLASH3 -> {
            // round him, and up from below
            if (t >= 2 && t <= 5 && q.prey != null && p.distanceToSqr(q.prey) < 16) Wang.push(p, Wang.right(Wang.to(p, q.prey)).scale(0.34).add(0, p.getDeltaMovement().y, 0));
            if (n == 0) all(c, p, p.position(), 3.9, 6, 1, v -> Wang.shove(v, Wang.to(p, v).scale(-0.12)));
            if (n == 1) on(c, p, 4.8, 2, -0.1, 9, 2, 0.14, 0.82);
         }
         case SLASH4 -> { if (n == 0) on(c, p, 4.6, 1.9, 0, 5, 1, v -> Wang.root(p, v, 6)); if (n == 1) on(c, p, 4.6, 1.9, 0, 8, 2, 0.12, 0.94); }
         case SLASH5 -> { if (n == 0) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); snd(p, "wang_palm", 1, 0.95F); off(c, p, 5.2, 2.2, 0, 15, w.add(0, 0.12, 0), 2.1, 12, 7, 2.1); } }
         case COUNTER -> {
            // turned aside, the elbow into the belly, the foot under the chin; after that he is in the air and yours
            if (t == 2 && q.prey != null && p.distanceToSqr(q.prey) < 12) Wang.shove(q.prey, s.scale(-0.3));
            if (n == 0) { snd(p, "lf_punch", 0.9F, 0.8F); on(c, p, 4.6, 2, -0.1, 11, 2, v -> Wang.root(p, v, 5)); }
            if (n == 1) on(c, p, 4.8, 2, -0.1, 13, 3, 0.16, 1.12);
         }
         case DASH -> { if (t >= 2 && t <= 7 && !p.horizontalCollision) { Wang.push(p, q.aim.scale(t < 5 ? 1.02 : 0.6).add(Wang.right(q.aim).scale(Math.sin(t * 1.25) * 0.3)).add(0, Math.min(0.02, p.getDeltaMovement().y), 0)); swept(c, p, q, 1.5, 7, v -> Wang.shove(v, s.scale(p.getRandom().nextBoolean() ? 0.3 : -0.3).add(0, 0.12, 0))); } if (t == 2) c.untouchable = Math.max(c.untouchable, p.tickCount + 4); }
         case WAVE -> { if (n == 0) { snd(p, "wang_gust", 1, 1.15F); Wang.bolt(c, p, p.position().add(w.scale(0.9)).add(0, 1.05, 0), Wang.aim(c, p, 22), 1.55, 13, 1.35, 0, (v, at) -> { if (land(c, p, v, 11, 2)) Wang.shove(v, w.scale(0.9).add(s.scale(0.25)).add(0, 0.26, 0)); return true; }, null); } }
         case CROSS -> { if (n == 0) on(c, p, 4.8, 2, 0, 8, 2, v -> Wang.shove(v, w.scale(-0.1))); if (n == 1) off(c, p, 5, 2.4, -0.2, 13, w.add(0, 0.16, 0), 1.6, 9, 5, 1.6); }
         case BURST -> {
            // he is the middle of the river: it goes round him, everyone goes with it, and then it lets go
            if (t == 2) art(c, p, null, p.position(), w, 0);
            if (t >= 4 && t < 18) for (LivingEntity v : Wang.round(c, p, p.position(), 6)) { Vec3 d = Wang.to(p, v); double far = p.distanceTo(v); Wang.shove(v, Wang.right(d).scale(0.46).subtract(d.scale((far - 3) * 0.14)).add(0, v.onGround() ? 0.05 : 0.02, 0)); }
            if (n >= 0 && n < 4) all(c, p, p.position(), 5.6, 3.5F, 1, v -> {});
            if (n == 4) { snd(p, "wang_palm", 1, 0.8F); art(c, p, null, p.position(), w, 1); all(c, p, p.position(), 6.2, 9, 3, v -> move(c, p, v, Wang.to(p, v).scale(1.05).add(0, 0.42, 0))); }
         }
         case GRIP -> {
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 5, 1.9, 0)); q.prey = v != null && land(c, p, v, 5, 2) ? v : null; if (v != null) snd(v, "wang_stop", 0.7F, 1.2F); }
            if (t > 6 && t < 11 && q.prey != null) Wang.hold(q.prey, p.position().add(w.scale(1.3)).add(0, (t - 6) * 0.22, 0));
            if (n == 1 && q.prey != null) { art(c, p, q.prey, Wang.mid(q.prey), w.scale(-1), 0); snd(p, "wang_gust", 0.9F, 1); if (land(c, p, q.prey, 9, 3)) Wang.fling(c, p, q.prey, w.scale(-1).add(0, 0.3, 0), 1.7, 9, 8, 2.4); }
         }
         case SMASH -> {
            leap(c, p, q, t, 0.62, -1.1);
            if (n == 0) { quake(c, p, w, 1.5, 2.8, 20, 4, 0.55); }
         }
         case LUNGE -> { if (t <= 5) after(c, p, 9, 1.35); if (n == 0) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); on(c, p, 5, 1.9, 0, 13, 3, 1.05, 0.2); } }
         case FLURRY -> { if (n >= 0 && n < 7) on(c, p, 5, 2.3, -0.1, n == 6 ? 4 : 2.6F, 1, v -> Wang.shove(v, s.scale(n % 2 == 0 ? 0.13 : -0.13).add(0, 0.03, 0))); if (n == 7) off(c, p, 5.2, 2.3, 0, 8, w.add(0, 0.15, 0), 1.8, 10, 5, 1.6); }
         case SIGNATURE -> {
            if (t <= 17) { Wang.reflect(c, p, 3.2); if (t == 1) art(c, p, null, p.position(), w, 0); lie(p, 0.6); }
            if (t == 18 && q.prey != null && p.distanceToSqr(q.prey) < 40) after(c, p, 6, 1.2);
            if (n == 0) { art(c, p, q.prey, p.position().add(w).add(0, 1.3, 0), w, 1 + Math.min(4, q.stops)); snd(p, "wang_palm", 1.2F, 0.75F); off(c, p, 5.6, 2.6, -0.1, 11 + q.stored * 1.1F, w.add(0, 0.14, 0), 1.9 + 0.12 * q.stops, 13, 6 + q.stops * 2, 2 + 0.4 * q.stops); }
         }
         case ULTIMATE -> {
            // the Fist of Flowing Water, Crushed Rock: he never stands where the other looks
            if (t >= 7 && t < 26 && t % 3 == 0 && q.prey != null && p.distanceToSqr(q.prey) < 25) Wang.push(p, Wang.right(Wang.to(p, q.prey)).scale(t % 2 == 0 ? 0.3 : -0.3).add(Wang.to(p, q.prey).scale(Mth.clamp((p.distanceTo(q.prey) - 1.9) * 0.3, -0.1, 0.5))));
            if (n >= 0 && n < 7) on(c, p, 5.4, 2.8, -0.2, 4, 1, v -> { Wang.root(p, v, 5); Wang.shove(v, s.scale(n % 2 == 0 ? 0.16 : -0.16).add(0, 0.05, 0)); });
            if (t == 28) { snd(p, "wang_charge", 0.7F, 1.4F); }
            if (n == 7) { art(c, p, q.prey, p.position().add(w).add(0, 1.3, 0), w, 0); snd(p, "wang_sky", 1, 1.2F); snd(p, "lf_punch", 1.2F, 0.6F); off(c, p, 6.5, 2.8, -0.1, 21, w.add(0, 0.14, 0), 2.8, 18, 11, 3.6); }
         }
         default -> {}
      }
   }

   /** up, and down on him */
   private static void leap(Combat c, ServerPlayer p, Mind q, int t, double up, double down) {
      if (t == 3) { LivingEntity v = q.prey = Wang.prey(c, p, 11); Vec3 w = v == null ? Wang.way(p).scale(3) : Wang.flat(v.position().subtract(p.position())); double far = Math.min(8, Math.max(0, w.length() - 1.7)); q.aim = w.normalize().scale(far / 9.5); Wang.push(p, q.aim.add(0, up, 0)); c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40); }
      if (t > 3 && t < 11) Wang.push(p, q.aim.add(0, p.getDeltaMovement().y, 0));
      if (t == 11 || t == 12) Wang.push(p, q.aim.scale(0.5).add(0, down, 0));
   }
   private static void quake(Combat c, ServerPlayer p, Vec3 w, double ahead, double crater, float dmg, double range, double up) {
      Vec3 at = Wang.floor(p.serverLevel(), p.position().add(w.scale(ahead)), 6);
      snd(p, "wang_stomp", 1, 1);
      all(c, p, at, range, dmg, 3, v -> move(c, p, v, Wang.flat(v.position().subtract(at)).normalize().scale(0.3).add(0, up, 0)));
      Wang.ground(c, p, at, crater, null, 0);
   }
   /** everybody he runs through, once */
   private static void swept(Combat c, ServerPlayer p, Mind q, double wide, float dmg, Consumer<LivingEntity> then) {
      for (LivingEntity v : Wang.round(c, p, p.position(), wide)) if (q.seen.add(v.getId())) { c.lastImpact = -1; if (land(c, p, v, dmg, 2)) then.accept(v); }
   }

   // ================================================================== 91: the hunter
   private static void hunt(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      switch (m) {
         case SLASH1 -> { if (n >= 0) on(c, p, 4.7, 2.5, -0.05, n == 0 ? 6 : 7, 1 + n, v -> Wang.shove(v, s.scale(n == 0 ? -0.2 : 0.2).add(w.scale(0.2)).add(0, 0.05, 0))); }
         case SLASH2 -> { if (n == 0) on(c, p, 4.3, 1.8, 0, 7, 2, 0.05, 0.2); if (n == 1) on(c, p, 4.7, 2, 0, 8, 2, 0.2, -0.3); }
         case SLASH3 -> { if (n == 0) all(c, p, p.position(), 4.2, 6, 1, v -> { Wang.shove(v, new Vec3(0, 0.34, 0)); if (v instanceof Mob) Wang.root(p, v, 5); }); if (n == 1) all(c, p, p.position(), 4.4, 9, 3, v -> move(c, p, v, Wang.to(p, v).scale(0.95).add(0, 0.34, 0))); }
         case SLASH4 -> { if (n == 0) on(c, p, 4.4, 1.8, 0, 6, 1, 0.04, 0.05); if (t == 6) Wang.push(p, w.scale(-0.12).add(0, 0.46, 0)); if (n == 1) on(c, p, 4.8, 1.9, -0.1, 9, 2, 0.12, 1.0); }
         case SLASH5 -> { if (n == 0) { art(c, p, null, p.position().add(w.scale(1.2)).add(0, 1.2, 0), w, 0); snd(p, "sung_cut", 1, 0.85F); off(c, p, 5, 2.8, -0.1, 16, w.add(0, 0.18, 0), 1.9, 11, 7, 2); } }
         case COUNTER -> { if (t == 3 && q.prey != null && p.distanceToSqr(q.prey) < 20) Wang.behind(p, q.prey, 1.4); if (n == 0) on(c, p, 4.6, 2.1, -0.1, 11, 2, 0.02, 0.25); if (n == 1) off(c, p, 5, 2.4, -0.1, 13, w.add(0, 0.12, 0), 2.1, 11, 7, 2); }
         case DASH -> { if (t >= 2 && t <= 8 && !p.horizontalCollision) { Wang.push(p, q.aim.yRot((t / 2 % 2 == 0 ? 0.62F : -0.62F) * (t > 6 ? 0.3F : 1)).scale(1.24).add(0, Math.min(0.02, p.getDeltaMovement().y), 0)); swept(c, p, q, 1.7, 8, v -> Wang.shove(v, new Vec3(0, 0.22, 0))); } }
         case WAVE -> { if (n == 0) { snd(p, "wang_heavy", 0.9F, 1.3F); art(c, p, null, p.position().add(w).add(0, 1.2, 0), w, 0); Vec3 a = p.position().add(w.scale(0.8)).add(0, 1.2, 0), d = Wang.aim(c, p, 16); c.lastImpact = -1; for (LivingEntity v : Wang.along(c, p, a, a.add(d.scale(11)), 1.3)) if (land(c, p, v, 13, 3)) Wang.shove(v, d.scale(1.25 - 0.05 * p.distanceTo(v)).add(0, 0.24, 0)); if (Destruction.permitted(p, p.serverLevel())) for (int i = 2; i < 10; i += 2) Destruction.carve(p, p.serverLevel(), Wang.floor(p.serverLevel(), a.add(d.scale(i)), 2), 1.2, 0.6, d, false); } }
         case CROSS -> { if (n == 0) on(c, p, 5, 2, 0, 8, 2, 0.05, 0.4); if (n == 1) off(c, p, 5.2, 2.8, -0.2, 13, w.add(s.scale(0.5)).add(0, 0.18, 0), 1.7, 9, 6, 1.7); }
         case BURST -> { if (t == 10) { snd(p, "wang_roar", 1.1F, 1.15F); } if (n >= 0) { art(c, p, null, p.position(), w, n); all(c, p, p.position(), 5 + n * 1.6, n == 0 ? 7 : 4, 2, v -> { Combat.slow(p, v, 24, 2); move(c, p, v, Wang.to(p, v).scale(0.45 + 0.24 * n).add(0, 0.22, 0)); if (v instanceof Mob x && !(v instanceof Rival)) x.getNavigation().stop(); }); } }
         case GRIP -> {
            if (t <= 5) after(c, p, 9, 1.2);
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 4.8, 1.9, 0)); q.prey = v != null && land(c, p, v, 5, 2) ? v : null; }
            if (t > 6 && t < 11 && q.prey != null) Wang.hold(q.prey, p.position().add(w.scale(1.1)));
            if (t == 9 && q.prey != null) { c.lastImpact = -1; snd(p, "wang_bones", 0.7F, 1.2F); land(c, p, q.prey, 7, 2); }
            if (t == 13 && q.prey != null) { c.lastImpact = -1; if (land(c, p, q.prey, 6, 3)) Wang.fling(c, p, q.prey, w.scale(0.4).add(0, -1, 0), 2, 6, 6, 1.9); }
         }
         case SMASH -> { leap(c, p, q, t, 0.7, -1.35); if (n == 0) { quake(c, p, w, 1.3, 2.2, 21, 3.4, 0.28); snd(p, "wang_bones", 1, 0.9F); } }
         case LUNGE -> { if (t <= 5) after(c, p, 11, 1.7); if (n == 0) on(c, p, 5, 2.4, -0.1, 13, 2, v -> { Wang.shove(v, w.scale(0.5).add(0, 0.16, 0)); if (v instanceof Rival r) r.stagger(7); }); }
         case FLURRY -> { if (n >= 0 && n < 7) on(c, p, 4.9, 2.7, -0.2, 2.8F, 1, v -> Wang.shove(v, s.scale(n % 2 == 0 ? -0.18 : 0.18).add(w.scale(0.06)).add(0, n == 2 ? 0.2 : 0.02, 0))); if (n == 7) off(c, p, 5.2, 2.6, -0.1, 9, w.add(0, 0.2, 0), 1.9, 10, 6, 1.7); }
         case SIGNATURE -> {
            // where he does not look
            if (t == 2) { q.prey = Wang.prey(c, p, 14); snd(p, "wang_step", 1, 1.2F); }
            if (t == 6) { if (q.prey != null) Wang.behind(p, q.prey, 1.5); else Wang.push(p, w.scale(1.3)); }
            if (n == 0) { snd(p, "sung_cut", 1, 0.9F); on(c, p, 5, 2.4, -0.1, 14, 3, v -> Wang.root(p, v, 14)); c.energy = Math.min(100, c.energy + 5); }
            if (n == 1) off(c, p, 5.2, 2.4, -0.1, 11, w.add(0, 0.2, 0), 1.9, 10, 6, 2);
         }
         case ULTIMATE -> {
            if (n >= 0 && n < 4) { LivingEntity v = q.prey != null && q.prey.isAlive() ? q.prey : Wang.prey(c, p, 12); if (v != null && p.distanceToSqr(v) < 200) { q.prey = v; if (n > 0) Wang.blink(p, v.position().add(Wang.to(p, v).yRot(n % 2 == 0 ? 1.7F : -1.7F).scale(1.7)), v); } on(c, p, 5.2, 2.8, -0.3, 6, 2, x -> Wang.root(p, x, 7)); }
            if (n == 4) all(c, p, p.position(), 5.4, 7, 2, v -> move(c, p, v, new Vec3(0, 0.85, 0)));
            if (t == 27) Wang.push(p, w.scale(0.1).add(0, 0.62, 0));
            if (t == 31) Wang.push(p, w.scale(0.2).add(0, -1.3, 0));
            if (n == 5) { art(c, p, q.prey, p.position(), w, 0); snd(p, "wang_roar", 0.8F, 1.3F); c.lastImpact = -1; for (LivingEntity v : Wang.round(c, p, p.position().add(w), 5.4)) if (land(c, p, v, 20, 3)) Wang.fling(c, p, v, w.scale(0.5).add(0, -1, 0), 2.6, 9, 9, 3.2); Wang.ground(c, p, Wang.floor(p.serverLevel(), p.position().add(w.scale(1.4)), 6), 2.8, null, 0); }
         }
         default -> {}
      }
   }

   // ================================================================== 92: claws
   private static void claws(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      switch (m) {
         case SLASH1 -> { if (n >= 0) on(c, p, 4.9, 2.6, -0.1, 6 + n, 1 + n, v -> Wang.shove(v, w.scale(0.22 + 0.16 * n).add(s.scale(n == 0 ? 0.12 : -0.12)).add(0, 0.05, 0))); }
         case SLASH2 -> { if (n == 0) on(c, p, 4.8, 2.4, 0, 8, 2, 0.06, 0.1); if (n == 1) on(c, p, 4.8, 1.8, 0, 7, 2, 0.75, 0.16); }
         case SLASH3 -> { if (n == 0) all(c, p, p.position(), 4.4, 7, 1, v -> Wang.shove(v, Wang.to(p, v).scale(-0.1).add(0, 0.12, 0))); if (n == 1) { Wang.push(p, w.scale(0.3).add(0, 0.2, 0)); all(c, p, p.position(), 4.7, 9, 2, v -> move(c, p, v, Wang.to(p, v).scale(0.75).add(0, 0.4, 0))); } }
         case SLASH4 -> { if (n >= 0) on(c, p, 4.8, 2.2, -0.05, 6 + 2 * n, 1 + n, 0.1, n == 0 ? 0.3 : 0.96); }
         case SLASH5 -> { if (t == 4) Wang.push(p, w.scale(0.42).add(0, 0.44, 0)); if (t == 8) Wang.push(p, w.scale(0.5).add(0, -0.8, 0)); if (n == 0) { art(c, p, null, p.position().add(w.scale(1.4)).add(0, 1, 0), w, 0); snd(p, "sung_cut", 1.1F, 0.7F); off(c, p, 5.2, 2.8, -0.1, 17, w.add(0, -0.25, 0), 2, 9, 7, 2.4); } }
         case COUNTER -> { if (n == 0) on(c, p, 4.7, 2.3, -0.1, 11, 2, 0.04, 0.3); if (n == 1) all(c, p, p.position(), 5, 13, 3, v -> move(c, p, v, Wang.to(p, v).scale(1.15).add(0, 0.4, 0))); }
         case DASH -> { if (t == 2) Wang.push(p, q.aim.scale(1.3).add(0, 0.3, 0)); if (t > 2 && t <= 8 && !p.horizontalCollision) { Wang.push(p, q.aim.scale(1.28).add(0, p.getDeltaMovement().y, 0)); swept(c, p, q, 1.9, 8, v -> Wang.shove(v, q.aim.scale(0.5).add(0, 0.2, 0))); } }
         case WAVE -> { if (n == 0) { snd(p, "sung_cut", 1, 0.75F); for (int i = -1; i <= 1; i++) { Vec3 d = Wang.aim(c, p, 20).yRot(i * 0.2F); Wang.bolt(c, p, p.position().add(w.scale(0.9)).add(0, 1.1, 0), d, 1.7, 11, 0.8, 1, (v, at) -> { if (land(c, p, v, 7, 2)) Wang.shove(v, d.scale(0.45).add(0, 0.4, 0)); return true; }, null); } } }
         case CROSS -> { if (n == 0) on(c, p, 5.2, 2.7, -0.05, 8, 2, v -> { Wang.root(p, v, 5); Wang.shove(v, w.scale(-0.08)); }); if (n == 1) { art(c, p, null, p.position().add(w.scale(1.4)).add(0, 1.2, 0), w, 0); off(c, p, 5.3, 2.8, -0.1, 14, w.add(0, 0.34, 0), 1.8, 10, 6, 1.8); } }
         case BURST -> {
            if (t == 3) { art(c, p, null, p.position(), w, 0); snd(p, "wang_gust", 1.1F, 0.85F); }
            if (t >= 4 && t < 18) storm(c, p, 6.4, 0.24);
            if (n >= 0) { snd(p, "sung_cut", 0.6F, 1 + 0.08F * n); all(c, p, p.position(), 5.6, n == 4 ? 7 : 4, 2, v -> { if (n == 4) move(c, p, v, Wang.to(p, v).scale(1.1).add(0, 0.7, 0)); }); }
         }
         case GRIP -> {
            if (t <= 5) after(c, p, 9, 1.3);
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 4.9, 1.9, 0)); q.prey = v != null && land(c, p, v, 6, 2) ? v : null; }
            if (t > 6 && t < 11 && q.prey != null) Wang.hold(q.prey, p.position().add(w.scale(1.1)).add(0, t < 10 ? 1.3 : 0, 0));
            if (n == 1 && q.prey != null) { c.lastImpact = -1; if (land(c, p, q.prey, 11, 3)) Wang.fling(c, p, q.prey, new Vec3(w.x * 0.1, -1, w.z * 0.1), 2.2, 6, 7, 2.4); snd(p, "wang_bones", 0.9F, 1); }
         }
         case SMASH -> { leap(c, p, q, t, 0.74, -1.5); if (n == 0) { quake(c, p, w, 1.4, 2.7, 22, 3.9, 0.4); art(c, p, null, p.position().add(w.scale(1.4)), w, 0); } }
         case LUNGE -> { if (t == 3) { q.prey = Wang.prey(c, p, 12); Vec3 d = q.prey == null ? w : Wang.to(p, q.prey); Wang.push(p, d.scale(q.prey == null ? 1.1 : Math.min(1.7, p.distanceTo(q.prey) * 0.3)).add(0, 0.28, 0)); } if (t == 4 || t == 5) after(c, p, 9, 1.5); if (n == 0) on(c, p, 5, 2.4, -0.1, 14, 2, v -> { Wang.shove(v, w.scale(0.4).add(0, -0.1, 0)); Wang.root(p, v, 7); }); }
         case FLURRY -> { if (n >= 0 && n < 7) { snd(p, "sung_cut", 0.4F, 1.1F + 0.05F * n); on(c, p, 5, 2.7, -0.2, 2.8F, 1, v -> Wang.shove(v, w.scale(0.07).add(s.scale(n % 2 == 0 ? 0.14 : -0.14)).add(0, 0.04, 0))); } if (n == 7) { art(c, p, null, p.position().add(w.scale(1.4)).add(0, 1.2, 0), w, 0); off(c, p, 5.3, 2.8, -0.1, 9, w.add(0, 0.2, 0), 1.9, 10, 6, 1.8); } }
         case SIGNATURE -> { if (n >= 0) { art(c, p, null, p.position().add(w.scale(1.4)).add(0, 1.2, 0), w, n); snd(p, "sung_cut", 0.9F, 1.05F - 0.12F * n); if (n < 2) on(c, p, 5.2, 2.8, -0.1, 7, 2, 0.1, 0.1); else off(c, p, 5.5, 2.8, -0.1, 14, w.add(0, 0.2, 0), 2.1, 11, 7, 2.1); } }
         case ULTIMATE -> {
            // the Whirlwind Iron Cutting Fist: he is the wind
            if (n == 0 || n == 1) on(c, p, 5.4, 2.8, -0.1, 6, 2, v -> Wang.root(p, v, 5));
            if (t == 12) { art(c, p, null, p.position(), w, 0); snd(p, "wang_gust", 1.4F, 0.7F); }
            if (t >= 13 && t < 25) { storm(c, p, 8, 0.4); if (q.prey != null && p.distanceToSqr(q.prey) < 80) Wang.push(p, Wang.to(p, q.prey).scale(Math.min(0.5, Math.max(0, p.distanceTo(q.prey) - 1.4) * 0.3)).add(0, 0.1, 0)); }
            if (n >= 2 && n < 6) { snd(p, "sung_cut", 0.9F, 0.9F + 0.08F * n); all(c, p, p.position().add(0, 0.6, 0), 6.6, 5, 2, v -> {}); }
            if (t == 26) Wang.push(p, w.scale(0.15).add(0, 0.6, 0));
            if (t == 30) Wang.push(p, w.scale(0.2).add(0, -1.5, 0));
            if (n == 6) { art(c, p, q.prey, p.position().add(w.scale(1.4)), w, 1); c.lastImpact = -1; for (LivingEntity v : Wang.round(c, p, p.position().add(w), 6)) if (land(c, p, v, 21, 3)) Wang.fling(c, p, v, new Vec3(w.x * 0.2, -1, w.z * 0.2), 2.8, 10, 9, 3.4); Wang.ground(c, p, Wang.floor(p.serverLevel(), p.position().add(w.scale(1.3)), 6), 3, null, 0); }
         }
         default -> {}
      }
   }
   /** everything goes round him, and up */
   private static void storm(Combat c, ServerPlayer p, double range, double up) {
      for (LivingEntity v : Wang.round(c, p, p.position(), range)) {
         Vec3 d = Wang.to(p, v);
         double far = p.distanceTo(v), high = v.getY() - p.getY();
         Wang.shove(v, Wang.right(d).scale(0.62).subtract(d.scale((far - 2.4) * 0.2)).add(0, high < 1.6 ? up : -0.05, 0));
         v.fallDistance = 0;
      }
   }

   // ================================================================== 93: everything turns
   private static void coil(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      switch (m) {
         case SLASH1 -> { if (n == 0) on(c, p, 4.8, 1.8, 0, 6, 1, v -> Wang.shove(v, s.scale(0.18).subtract(w.scale(0.06)))); if (n == 1) all(c, p, p.position(), 4.4, 7, 2, v -> Wang.shove(v, Wang.to(p, v).scale(0.3).add(Wang.right(Wang.to(p, v)).scale(0.3)).add(0, 0.08, 0))); }
         case SLASH2 -> { if (n == 0) on(c, p, 4.8, 2.4, -0.1, 7, 2, 0.12, 0.14); if (n == 1) all(c, p, p.position(), 4.6, 8, 2, v -> Wang.shove(v, Wang.right(Wang.to(p, v)).scale(-0.5).add(Wang.to(p, v).scale(0.3)).add(0, 0.16, 0))); }
         case SLASH3 -> { if (n == 0) on(c, p, 4.4, 2, -0.1, 7, 2, v -> Wang.shove(v, w.scale(-0.14))); if (n == 1) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); on(c, p, 5.2, 1.9, 0, 10, 3, 0.95, 0.3); } }
         case SLASH4 -> { if (n == 0) all(c, p, p.position(), 4.2, 6, 1, v -> Wang.root(p, v, 5)); if (n == 1) { Wang.push(p, w.scale(0.1).add(0, 0.5, 0)); art(c, p, null, p.position(), w, 0); all(c, p, p.position(), 4, 9, 2, v -> move(c, p, v, new Vec3(0, 1.02, 0))); } }
         case SLASH5 -> { if (n == 0) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); snd(p, "wang_gust", 1, 0.8F); off(c, p, 5.6, 1.9, 0, 16, w.add(0, 0.1, 0), 2.4, 13, 7, 2.3); } }
         case COUNTER -> { if (n == 0) on(c, p, 4.6, 2, -0.1, 10, 2, v -> Wang.root(p, v, 5)); if (n == 1) all(c, p, p.position(), 4.8, 14, 3, v -> move(c, p, v, Wang.to(p, v).scale(0.4).add(0, 0.95, 0))); }
         case DASH -> { if (t >= 2 && t <= 8 && !p.horizontalCollision) { Wang.push(p, q.aim.scale(1.34).add(Wang.right(q.aim).scale(Math.cos(t * 1.4) * 0.24)).add(0, Math.min(0.03, p.getDeltaMovement().y), 0)); swept(c, p, q, 1.7, 8.5F, v -> Wang.shove(v, q.aim.scale(0.7).add(0, 0.2, 0))); } }
         case WAVE -> { if (n == 0) { snd(p, "wang_gust", 1, 0.95F); Vec3 d = Wang.aim(c, p, 24); Map<Integer, Integer> hits = new HashMap<>(); Wang.bolt(c, p, p.position().add(w).add(0, 1.2, 0), d, 1.25, 18, 1.5, 2, (v, at) -> { Wang.later(c, p, 1, () -> drill(c, p, v, d, 4, 3.4F)); return true; }, null); } }
         case CROSS -> { if (n == 0) on(c, p, 5.2, 2, 0, 8, 2, v -> Wang.shove(v, w.scale(-0.2).add(0, 0.08, 0))); if (n == 1) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); off(c, p, 5.4, 2, -0.1, 14, w.add(0, 0.16, 0), 1.9, 10, 6, 1.9); } }
         case BURST -> {
            if (t == 3) { q.aim = p.position().add(w.scale(2.6)); art(c, p, null, q.aim, w, 0); snd(p, "wang_hole", 0.8F, 1.3F); }
            if (t >= 5 && t < 18) for (LivingEntity v : Wang.round(c, p, q.aim, 9)) { Vec3 d = Wang.flat(v.position().subtract(q.aim)); double far = Math.max(0.2, d.length()); d = d.normalize(); Wang.shove(v, d.scale(-Math.min(0.62, far * 0.24)).add(Wang.right(d).scale(0.4)).add(0, 0.05, 0)); }
            if (n >= 0 && n < 4) all(c, p, q.aim, 4, 3.5F, 1, v -> {});
            if (n == 4) { art(c, p, null, q.aim, w, 1); snd(p, "wang_heavy", 0.9F, 1.1F); all(c, p, q.aim, 5, 10, 3, v -> move(c, p, v, new Vec3(0, 0.9, 0).add(Wang.to(p, v).scale(0.35)))); }
         }
         case GRIP -> {
            if (t == 2) q.prey = Wang.prey(c, p, 9);
            if (t >= 3 && t < 6 && q.prey != null && !Combat.defending(q.prey, p)) Wang.shove(q.prey, Wang.to(p, q.prey).scale(-0.7).add(0, 0.05, 0));
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 4.9, 2, 0)); q.prey = v != null && land(c, p, v, 5, 2) ? v : null; }
            if (t > 6 && t < 12 && q.prey != null) { double a = (t - 6) * 1.2; Wang.hold(q.prey, p.position().add(w.scale(Math.cos(a) * 1.9)).add(s.scale(Math.sin(a) * 1.9)).add(0, 0.35, 0)); }
            if (t == 12 && q.prey != null) { c.lastImpact = -1; if (land(c, p, q.prey, 10, 3)) Wang.fling(c, p, q.prey, w.add(0, 0.18, 0), 2.1, 11, 7, 2.1); }
         }
         case SMASH -> { leap(c, p, q, t, 0.68, -1.5); if (n == 0) { art(c, p, null, p.position().add(w.scale(1.2)), w, 0); quake(c, p, w, 1.2, 3.1, 21, 4, 0.75); } }
         case LUNGE -> { if (t <= 5) after(c, p, 11, 1.6); if (n == 0) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); on(c, p, 5.2, 1.8, 0, 13, 3, 0.95, 0.2); } }
         case FLURRY -> { if (n >= 0 && n < 5) on(c, p, 4.9, 2.8, -0.3, 3.8F, 1, v -> Wang.shove(v, Wang.right(Wang.to(p, v)).scale(n % 2 == 0 ? 0.26 : -0.26).add(0, 0.06, 0))); if (n == 5) { art(c, p, null, p.position().add(w).add(0, 1.3, 0), w, 0); off(c, p, 5.5, 2, -0.1, 10, w.add(0, 0.16, 0), 2.1, 11, 6, 1.9); } }
         case SIGNATURE -> {
            // it falls into itself; what is in it falls too
            if (t == 2) { q.aim = Wang.floor(p.serverLevel(), p.position().add(w.scale(2.4)), 3); art(c, p, null, q.aim.add(0, 1.2, 0), w, 0); snd(p, "wang_hole", 1, 1); }
            if (t >= 3 && t < 11) for (LivingEntity v : Wang.round(c, p, q.aim, 11)) Wang.hold(v, v.position().lerp(q.aim.add(0, 0.7, 0), 0.4));
            if (n == 0) { art(c, p, null, q.aim.add(0, 1.2, 0), w, 1); snd(p, "wang_shatter", 0.8F, 0.9F); snd(p, "wang_heavy", 1.1F, 0.8F); c.lastImpact = -1; for (LivingEntity v : Wang.round(c, p, q.aim, 4.4)) off(c, p, v, 16, w.add(0, 0.2, 0), 2.2, 12, 8, 2.6); }
         }
         case ULTIMATE -> {
            // Cross Fang Dragon Slayer Fist: he becomes the drill
            if (t >= 4 && t < 12) for (LivingEntity v : Wang.round(c, p, p.position().add(w.scale(2)), 9)) Wang.shove(v, p.position().add(w.scale(2)).subtract(v.position()).scale(0.16).multiply(1, 0, 1).add(0, 0.05, 0));
            if (t == 3) { art(c, p, null, p.position().add(w.scale(2)).add(0, 1, 0), w, 0); snd(p, "wang_hole", 0.9F, 1.2F); }
            if (n >= 0 && n < 3) on(c, p, 5.4, 2.8, -0.3, 7, 2, v -> Wang.root(p, v, 7));
            if (t == 24) snd(p, "wang_charge", 1, 1.1F);
            if (t == 30) { q.aim = w; art(c, p, q.prey, p.position().add(0, 1.2, 0), w, 1); snd(p, "wang_roar", 1.1F, 1); }
            if (t >= 30 && t <= 37) {
               // through everybody who stands in the way, and they come with him
               if (!p.horizontalCollision) Wang.push(p, q.aim.scale(t < 36 ? 1.45 : 0.5).add(0, Math.min(0.05, p.getDeltaMovement().y), 0));
               for (LivingEntity v : Wang.round(c, p, p.position().add(q.aim.scale(1.2)), 2.8)) { c.lastImpact = -1; if (land(c, p, v, t == 37 ? 10 : 2.2F, 3)) { if (t < 37) Wang.hold(v, p.position().add(q.aim.scale(2.6)).add(0, 0.4, 0)); else Wang.fling(c, p, v, q.aim.add(0, 0.16, 0), 2.6, 14, 9, 3.2); } }
               if (Destruction.permitted(p, p.serverLevel())) Destruction.carve(p, p.serverLevel(), p.position().add(q.aim.scale(2)).add(0, 1.2, 0), 1.7, 1.2, q.aim, false);
            }
         }
         default -> {}
      }
   }
   /** it bores: many small ones in the same place */
   private static void drill(Combat c, ServerPlayer p, LivingEntity v, Vec3 d, int times, float dmg) {
      Wang.job(p.serverLevel(), k -> {
         if (!Wang.present(c, p) || !v.isAlive() || k > times * 2) return true;
         if (k % 2 == 1) { c.lastImpact = -1; if (land(c, p, v, dmg, 1)) Wang.shove(v, d.scale(k >= times * 2 - 1 ? 0.95 : 0.16).add(0, k >= times * 2 - 1 ? 0.32 : 0.1, 0)); }
         return false;
      });
   }

   // ================================================================== 94: he has seen it already
   private static void still(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      switch (m) {
         case SLASH1, SLASH2 -> { if (n >= 0) on(c, p, 5, 2, 0, n == 2 ? 7 : 4, n == 2 ? 2 : 1, n == 2 ? 0.42 : 0.04, n == 2 ? 0.08 : 0.03); }
         case SLASH3 -> { if (n == 0) on(c, p, 5, 2, 0, 6, 1, 0.05, 0.04); if (n > 0) all(c, p, p.position(), 4.4, n == 2 ? 8 : 6, n, v -> move(c, p, v, Wang.to(p, v).scale(n == 2 ? 0.95 : 0.06).add(0, n == 2 ? 0.36 : 0.06, 0))); }
         case SLASH4 -> { if (n >= 0) on(c, p, 4.9, 2, 0, 6 + 3 * n, 1 + n, 0.1, n == 0 ? 0.1 : 1.05); }
         case SLASH5 -> { if (n == 0) { art(c, p, null, p.position().add(w).add(0, 1.35, 0), w, 0); snd(p, "wang_thunder", 0.6F, 1.4F); off(c, p, 5.6, 2, 0, 17, w.add(0, 0.1, 0), 2.7, 13, 8, 2.4); } }
         case COUNTER -> { if (t == 2 && q.prey != null) Wang.root(p, q.prey, 6); if (n == 0) on(c, p, 4.8, 2, -0.1, 9, 2, 0.02, 0.03); if (n == 1) on(c, p, 4.8, 2, -0.1, 8, 2, 0.05, 0.06); if (n == 2) on(c, p, 5, 2, -0.1, 11, 3, 0.18, 1.16); }
         case DASH -> { if (t == 2) { LivingEntity v = Wang.prey(c, p, 16); snd(p, "wang_blink", 0.9F, 1.2F); art(c, p, v, p.position(), w, 0); if (v != null) Wang.behind(p, v, 1.6); else Wang.blink(p, p.position().add(w.scale(9)), null); } if (t == 3) swept(c, p, q, 2, 8, v -> Wang.root(p, v, 5)); }
         case WAVE -> { if (n == 0) { Vec3 a = p.position().add(w.scale(0.7)).add(0, 1.35, 0), d = Wang.aim(c, p, 26); snd(p, "wang_cutspace", 0.8F, 1.25F); art(c, p, null, a, d.scale(20), 0); c.lastImpact = -1; for (LivingEntity v : Wang.along(c, p, a, a.add(d.scale(20)), 1.1)) if (land(c, p, v, 14, 3)) Wang.shove(v, d.scale(0.8).add(0, 0.22, 0)); } }
         case CROSS -> { if (n == 0) { art(c, p, null, p.position().add(w.scale(1.2)).add(0, 1, 0), w, 0); on(c, p, 5.2, 2, 0, 9, 2, v -> move(c, p, v, new Vec3(0, 1.0, 0))); } if (t == 11 && q.prey != null) after(c, p, 9, 1.2); if (n == 1) on(c, p, 5.6, 2.4, -0.3, 13, 3, v -> { Wang.fling(c, p, v, w.add(0, 0.5, 0), 2, 9, 7, 2); }); }
         case BURST -> {
            // one after the other, all of them, before the first has fallen
            if (n >= 0 && n < 4) {
               List<LivingEntity> l = Wang.round(c, p, p.position(), 8);
               if (!l.isEmpty()) { LivingEntity v = l.get(n % l.size()); art(c, p, v, Wang.mid(v), Wang.to(p, v), n); c.lastImpact = -1; snd(v, "sung_swift", 0.7F, 1.3F); if (land(c, p, v, 6, 2)) Wang.root(p, v, 9); }
            }
            if (n == 4) { snd(p, "wang_thunder", 0.9F, 1.1F); art(c, p, null, p.position(), w, 5); all(c, p, p.position(), 8, 10, 3, v -> move(c, p, v, Wang.to(p, v).scale(0.85).add(0, 0.62, 0))); }
         }
         case GRIP -> {
            if (n == 0) { LivingEntity v = Wang.prey(c, p, 9); if (v != null && p.distanceToSqr(v) > 9) Wang.blink(p, v.position().subtract(Wang.to(p, v).scale(1.5 + v.getBbWidth() * 0.5)), v); q.prey = v != null && land(c, p, v, 6, 2) ? v : null; if (v != null) { art(c, p, v, Wang.mid(v), w, 0); snd(v, "wang_thunder", 0.6F, 1.5F); } }
            if (t > 6 && t < 11 && q.prey != null) Wang.hold(q.prey, p.position().add(w.scale(1.3)).add(0, 0.7, 0));
            if (n == 1 && q.prey != null) { c.lastImpact = -1; if (land(c, p, q.prey, 11, 3)) Wang.fling(c, p, q.prey, w.add(0, -0.3, 0), 2.4, 11, 7, 2.2); }
         }
         case SMASH -> { if (t == 3) { q.prey = Wang.prey(c, p, 14); if (q.prey != null) Wang.blink(p, q.prey.position().subtract(w.scale(1.2)).add(0, 3.2, 0), q.prey); else Wang.push(p, w.scale(0.3).add(0, 0.7, 0)); } if (t > 3 && t < 11) Wang.hover(p, 0.05); if (t == 11 || t == 12) Wang.push(p, new Vec3(0, -1.8, 0)); if (n == 0) { art(c, p, null, p.position().add(w.scale(1.2)), w, 0); quake(c, p, w, 1.2, 3.2, 23, 4, 0.6); snd(p, "wang_thunder", 0.8F, 0.9F); } }
         case LUNGE -> {
            // he has gone through him, and the blow comes afterwards
            if (t == 5) { q.prey = Wang.prey(c, p, 14); q.from = p.position(); }
            if (n == 0) { if (q.prey != null) { LivingEntity v = q.prey; Vec3 d = Wang.to(p, v); if (p.distanceToSqr(v) < 200) { Wang.blink(p, v.position().add(d.scale(2.2 + v.getBbWidth() * 0.5)), null); art(c, p, v, q.from.add(0, 1.2, 0), p.position().subtract(q.from), 0); Wang.root(p, v, 6); Wang.later(c, p, 4, () -> { c.lastImpact = -1; if (v.isAlive() && land(c, p, v, 14, 3)) move(c, p, v, d.scale(0.4).add(0, 0.42, 0)); }); } } else Wang.push(p, w.scale(1.5)); }
         }
         case FLURRY -> { if (n >= 0 && n < 8) on(c, p, 5.2, 2.4, -0.1, 2.7F, 1, v -> { Wang.root(p, v, 3); }); if (n == 8) { art(c, p, null, p.position().add(w).add(0, 1.35, 0), w, 0); off(c, p, 5.6, 2.2, -0.1, 10, w.add(0, 0.12, 0), 2.5, 12, 7, 2.1); } }
         case SIGNATURE -> {
            // one finger. then nothing. then everything
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 6, 1.7, 0)); if (v != null) { art(c, p, v, Wang.mid(v), w, 0); snd(v, "sung_pierce", 1, 1.2F); mind(c).wear.put(v.getUUID(), 9); if (land(c, p, v, 9, 3)) { Wang.root(p, v, 15); Wang.later(c, p, 13, () -> { if (!v.isAlive()) return; c.lastImpact = -1; art(c, p, v, Wang.mid(v), w, 1); snd(v, "wang_detonate", 1, 1.1F); off(c, p, v, 15, w.add(0, 0.2, 0), 1.9, 10, 6, 2); }); } } }
         }
         case ULTIMATE -> {
            // the Monster Calamity God Slayer Fist: ten that are one
            if (t == 2) { snd(p, "wang_charge", 0.9F, 1.3F); q.prey = Wang.prey(c, p, 14); if (q.prey != null && p.distanceToSqr(q.prey) > 12) Wang.blink(p, q.prey.position().subtract(Wang.to(p, q.prey).scale(1.7 + q.prey.getBbWidth() * 0.5)), q.prey); }
            if (n >= 0 && n < 9) on(c, p, 5.8, 2.8, -0.2, 3.6F, 1, v -> { Wang.root(p, v, 7); Wang.shove(v, new Vec3(0, 0.05, 0)); });
            if (n == 9) { art(c, p, q.prey, p.position().add(w).add(0, 1.35, 0), w, 0); snd(p, "wang_sky", 1.3F, 1.1F); snd(p, "wang_thunder", 1, 0.8F); off(c, p, 7, 3, -0.1, 24, w.add(0, 0.13, 0), 3.2, 20, 12, 4.2); }
         }
         default -> {}
      }
   }

   // ================================================================== 95: weight
   private static void mountain(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1 -> { if (n == 0) { snd(p, "wang_stomp", 0.6F, 1.1F); on(c, p, 5.2, 2.8, 0, 13, 3, 0.85, 0.2); } }
         case SLASH2 -> { if (n == 0) on(c, p, 5.2, 3, -0.25, 13, 3, v -> move(c, p, v, s.scale(-0.7).add(w.scale(0.35)).add(0, 0.22, 0))); }
         case SLASH3 -> { if (n == 0) { on(c, p, 5.4, 3, -0.2, 16, 3, 1.15, 0.28); Wang.ground(c, p, Wang.floor(l, p.position().add(w.scale(1.4)), 3), 1.3, null, 0); } }
         case SLASH4 -> { if (n == 0) { snd(p, "wang_heavy", 0.8F, 1); on(c, p, 5.2, 2.6, -0.1, 15, 3, 0.12, 1.28); } }
         case SLASH5 -> { if (n == 0) { quake(c, p, w, 2, 3.4, 19, 4.6, 0.6); art(c, p, null, p.position().add(w.scale(2)), w, 0); } }
         case COUNTER -> { if (n == 0) { on(c, p, 4.8, 2.6, -0.1, 9, 3, v -> Wang.root(p, v, 7)); snd(p, "wang_bones", 0.8F, 0.9F); } if (n == 1) { snd(p, "wang_heavy", 1.1F, 0.8F); off(c, p, 5.6, 3, -0.1, 18, w.add(0, 0.14, 0), 2.7, 14, 10, 3.2); } }
         case DASH, LUNGE -> {
            // walls are no reason to go round
            boolean on = m == Denji.Move.DASH ? t >= 3 && t <= 10 : t >= 3 && t <= 8;
            if (on) {
               Vec3 d = m == Denji.Move.LUNGE && q.prey != null && p.distanceToSqr(q.prey) < 140 && t < 5 ? q.aim = Wang.to(p, q.prey) : q.aim;
               if (Destruction.permitted(p, l)) for (int i = 1; i <= 2; i++) Destruction.carve(p, l, p.position().add(d.scale(i * 1.1)).add(0, 1.3, 0), 1.5, 1.1, d, false);
               Wang.push(p, d.scale(m == Denji.Move.DASH ? 1.05 : 1.2).add(0, Math.min(0, p.getDeltaMovement().y), 0));
               if (t % 3 == 0) { snd(p, "wang_stomp", 0.8F, 0.9F); art(c, p, null, Wang.floor(l, p.position(), 2), d, t); }
               for (LivingEntity v : Wang.round(c, p, p.position().add(d.scale(0.8)), 2.2)) { if (q.seen.add(v.getId())) { c.lastImpact = -1; land(c, p, v, m == Denji.Move.DASH ? 10 : 14, 3); } if (!Combat.defending(v, p)) Wang.shove(v, d.scale(1.35).add(0, 0.14, 0)); }
            }
            if (m == Denji.Move.LUNGE && t == 8) for (LivingEntity v : Wang.front(c, p, 4.4, 2.6, -0.1)) if (q.seen.contains(v.getId())) Wang.fling(c, p, v, q.aim.add(0, 0.14, 0), 2.1, 10, 7, 2.3);
         }
         case WAVE -> { if (n == 0) { LivingEntity v = Wang.prey(c, p, 17); Vec3 d = v == null ? w : Wang.to(p, v); snd(p, "wang_fissure", 1.2F, 0.85F); art(c, p, null, p.position().add(w.scale(1.4)), d, 0); Wang.ground(c, p, Wang.floor(l, p.position().add(w.scale(1.4)), 3), 2, null, 0); Wang.fissure(c, p, p.position().add(d.scale(2)), d, 16, 2, 1.7, 14, 0.9, true); } }
         case CROSS -> { if (n == 0) { on(c, p, 5.2, 2.8, 0, 12, 3, v -> Wang.root(p, v, 7)); Wang.ground(c, p, Wang.floor(l, p.position().add(w.scale(1.6)), 3), 1.5, null, 0); } if (n == 1) { snd(p, "wang_heavy", 1.1F, 0.85F); off(c, p, 5.6, 3, -0.2, 17, s.scale(-0.4).add(w).add(0, 0.16, 0), 2.3, 12, 9, 2.7); } }
         case BURST -> { if (n >= 0) { snd(p, "wang_stomp", 1.2F, 0.95F - 0.08F * n); double r = 5 + n * 2; Vec3 at = Wang.floor(l, p.position(), 2); art(c, p, null, at, w, n); all(c, p, at, r, 7 + n * 3, 2 + n / 2, v -> move(c, p, v, Wang.to(p, v).scale(0.18 + 0.2 * n).add(0, n == 2 ? 0.95 : 0.42, 0))); Wang.ground(c, p, at.add(w.scale(1.2)), n == 2 ? 3.4 : 1.4, null, 0); } }
         case GRIP -> {
            if (t <= 5) after(c, p, 8, 0.8);
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 5, 2.4, 0)); q.prey = v != null && land(c, p, v, 6, 3) ? v : null; if (q.prey != null) snd(p, "wang_bones", 1, 0.85F); }
            if (t > 6 && t < 10 && q.prey != null) Wang.hold(q.prey, p.position().add(w.scale(0.9)).add(0, (t - 6) * 0.65, 0));
            if (n == 1 && q.prey != null) { c.lastImpact = -1; Vec3 at = p.position().add(w.scale(1.8)); art(c, p, q.prey, at, w, 0); if (land(c, p, q.prey, 15, 3)) Wang.fling(c, p, q.prey, new Vec3(w.x * 0.3, -1, w.z * 0.3), 2.6, 7, 8, 3.2); }
         }
         case SMASH -> { leap(c, p, q, t, 0.82, -2); if (n == 0) { art(c, p, null, p.position().add(w.scale(1.4)), w, 0); quake(c, p, w, 1.4, 4.6, 27, 5.6, 0.75); snd(p, "wang_sky", 0.8F, 1.1F); } }
         case FLURRY -> { if (n == 0 || n == 1) { snd(p, "wang_stomp", 0.5F, 1.1F); on(c, p, 5.3, 2.9, -0.1, 7, 3, 0.3, 0.12); } if (n == 2) on(c, p, 5.3, 2.8, -0.1, 7, 3, 0.1, 0.7); if (n == 3) { quake(c, p, w, 1.8, 3, 12, 4.4, 0.55); art(c, p, null, p.position().add(w.scale(1.8)), w, 0); } }
         case SIGNATURE -> { if (t == 8) snd(p, "wang_charge", 0.8F, 0.7F); if (n == 0) { Vec3 at = Wang.floor(l, p.position().add(w.scale(1.6)), 3); art(c, p, null, at, w, 0); snd(p, "wang_sky", 1.3F, 0.85F); all(c, p, at, 9.5, 19, 3, v -> move(c, p, v, Wang.to(p, v).scale(0.35).add(0, 1.05, 0))); Wang.ground(c, p, at, 5.2, null, 0); } }
         case ULTIMATE -> {
            // he opens the ground under everybody
            if (t == 4) { snd(p, "wang_roar", 1.4F, 0.6F); art(c, p, null, p.position(), w, 0); for (LivingEntity v : Wang.round(c, p, p.position(), 9)) { Combat.slow(p, v, 24, 3); if (v instanceof Rival r) r.stagger(8); } }
            if (n == 0 || n == 1) { Vec3 at = Wang.floor(l, p.position().add(s.scale(n == 0 ? 0.6 : -0.6)), 3); snd(p, "wang_stomp", 1.3F, 0.8F); art(c, p, null, at, w, 1 + n); all(c, p, at, 7, 7, 3, v -> move(c, p, v, new Vec3(0, 0.62, 0).subtract(Wang.to(p, v).scale(0.12)))); Wang.ground(c, p, at, 1.6, null, 0); }
            if (t == 22) Wang.push(p, w.scale(0.25).add(0, 0.72, 0));
            if (t == 27 || t == 28) Wang.push(p, w.scale(0.2).add(0, -1.8, 0));
            if (n == 2) { LivingEntity v = Wang.prey(c, p, 20); Vec3 d = v == null ? w : Wang.to(p, v), at = Wang.floor(l, p.position().add(w.scale(1.5)), 4); art(c, p, v, at, d, 3); snd(p, "wang_sky", 1.8F, 0.7F); all(c, p, at, 6, 25, 3, x -> move(c, p, x, d.scale(0.6).add(0, 0.95, 0))); Wang.ground(c, p, at, 5.4, null, 0); for (int i = -1; i <= 1; i++) Wang.fissure(c, p, at.add(d.scale(3)), d.yRot(i * 0.42F), i == 0 ? 22 : 14, 2.2, 2.4, 13, 1, true); }
         }
         default -> {}
      }
   }

   // ================================================================== 96: four arms and the sky
   private static void wings(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1 -> { if (n >= 0) on(c, p, 5, 2.6, -0.05, n == 3 ? 6 : 3.4F, n == 3 ? 2 : 1, v -> Wang.shove(v, n == 3 ? w.scale(0.42).add(0, 0.08, 0) : s.scale(n % 2 == 0 ? -0.1 : 0.1).add(0, 0.03, 0))); }
         case SLASH2 -> { if (n >= 0) on(c, p, 5, 2.4, 0, 7, 2, 0.2 + 0.4 * n, 0.08); }
         case SLASH3 -> { if (n == 0) all(c, p, p.position(), 4.8, 7, 2, v -> Wang.shove(v, Wang.to(p, v).scale(-0.1).add(0, 0.2, 0))); if (n == 1) all(c, p, p.position(), 5, 10, 3, v -> move(c, p, v, Wang.to(p, v).scale(0.9).add(0, 0.45, 0))); }
         case SLASH4 -> { if (n == 0) { on(c, p, 5, 2.4, -0.1, 10, 2, 0.05, 1.12); Wang.push(p, w.scale(0.06).add(0, 0.94, 0)); c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60); art(c, p, null, p.position(), w, 0); } if (n == 1) on(c, p, 5, 2.6, -0.4, 6, 1, 0.05, 0.5); }
         case SLASH5 -> { if (t == 4) Wang.push(p, w.scale(0.3).add(0, 0.4, 0)); if (n == 0) { art(c, p, null, p.position().add(w.scale(1.3)).add(0, 1.2, 0), w, 0); off(c, p, 5.4, 2.8, -0.1, 17, p.onGround() ? w.add(0, 0.14, 0) : w.add(0, -0.7, 0), 2.3, 12, 8, 2.5); } }
         case COUNTER -> { if (n == 0) on(c, p, 4.8, 2.4, -0.1, 8, 2, 0.02, 0.05); if (n == 1) on(c, p, 5, 2.4, -0.1, 9, 2, 0.05, 0.1); if (n == 2) { on(c, p, 5, 2.4, -0.1, 11, 3, 0.1, 1.2); Wang.push(p, new Vec3(0, 0.6, 0)); } }
         case DASH -> { if (t >= 2 && t <= 8 && !p.horizontalCollision) { Vec3 d = p.onGround() && p.getXRot() > -12 ? Wang.way(p) : p.getLookAngle(); Wang.push(p, d.scale(1.42).add(0, t == 2 ? 0.16 : 0, 0)); p.fallDistance = 0; c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60); swept(c, p, q, 2, 9, v -> Wang.shove(v, d.scale(0.6).add(0, 0.34, 0))); } if (t == 2) art(c, p, null, p.position(), w, 0); }
         case WAVE -> { if (t == 3 && p.onGround()) Wang.push(p, new Vec3(0, 0.36, 0)); if (n == 0) { snd(p, "wang_gust", 1.2F, 0.8F); for (int i = -2; i <= 2; i++) { Vec3 d = Wang.aim(c, p, 26).yRot(i * 0.16F); Wang.bolt(c, p, p.position().add(w).add(0, 1.4, 0), d, 1.9, 13, 0.85, 3, (v, at) -> { if (land(c, p, v, 6, 2)) Wang.shove(v, d.scale(0.4).add(0, 0.2, 0)); return true; }, null); } } }
         case CROSS -> {
            if (t == 5) after(c, p, 9, 1.4);
            if (n == 0) on(c, p, 5.2, 2.6, -0.1, 9, 2, 0.12, 0.98);
            if (t == 8) { Wang.push(p, w.scale(0.1).add(0, 0.9, 0)); c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60); }
            if (t == 11 && q.prey != null && p.distanceToSqr(q.prey) < 60) Wang.push(p, q.prey.position().add(0, 0.5, 0).subtract(p.position()).scale(0.4));
            if (n == 1) { art(c, p, null, p.position().add(w).add(0, 0.8, 0), w.add(0, -0.8, 0), 0); off(c, p, 5.6, 2.8, -0.4, 14, w.scale(0.5).add(0, -1, 0), 2.6, 12, 8, 2.6); }
         }
         case BURST -> { if (t == 3) { art(c, p, null, p.position(), w, 0); snd(p, "wang_gust", 1.3F, 0.75F); } if (t >= 4 && t < 18) { storm(c, p, 7.6, 0.5); if (t < 12) Wang.push(p, new Vec3(p.getDeltaMovement().x * 0.5, 0.16, p.getDeltaMovement().z * 0.5)); } if (n >= 0) all(c, p, p.position(), 6.6, n == 4 ? 9 : 3.6F, 2, v -> { if (n == 4) move(c, p, v, Wang.to(p, v).scale(1.3).add(0, 0.8, 0)); }); if (n == 4) { art(c, p, null, p.position(), w, 1); snd(p, "wang_gust", 1.2F, 1); } }
         case GRIP -> {
            // all four take hold, and the wings do the rest
            if (t <= 5) after(c, p, 9, 1.3);
            if (n == 0) { LivingEntity v = first(Wang.front(c, p, 5.2, 2.2, 0)); q.prey = v != null && land(c, p, v, 6, 3) ? v : null; }
            if (t >= 6 && t < 11 && q.prey != null) { Wang.push(p, new Vec3(0, 0.92, 0)); Wang.hold(q.prey, p.position().add(w.scale(1.1)).add(0, 0.9, 0)); c.safeUntil = Math.max(c.safeUntil, p.tickCount + 70); if (t == 7) snd(p, "wang_gust", 1, 1); }
            if (n == 1 && q.prey != null) { c.lastImpact = -1; art(c, p, q.prey, Wang.mid(q.prey), new Vec3(0, -1, 0), 0); if (land(c, p, q.prey, 9, 3)) Wang.fling(c, p, q.prey, w.scale(0.25).add(0, -1, 0), 3, 14, 11, 3.4); Wang.push(p, new Vec3(0, 0.2, 0)); }
         }
         case SMASH -> { if (t == 3) { leap(c, p, q, t, 1.0, -2.2); } else leap(c, p, q, t, 1.0, -2.2); if (n == 0) { art(c, p, null, p.position().add(w.scale(1.2)), w, 0); quake(c, p, w, 1.2, 3.8, 23, 5, 0.7); snd(p, "wang_sky", 0.7F, 1.2F); } }
         case LUNGE -> { if (t == 3) { q.prey = Wang.prey(c, p, 16); snd(p, "wang_gust", 1, 1.1F); } if (t >= 3 && t <= 7) { Vec3 d = q.prey != null && p.distanceToSqr(q.prey) > 5 ? Wang.mid(q.prey).subtract(p.position().add(0, 0.9, 0)).normalize() : p.getLookAngle(); if (q.prey == null || p.distanceToSqr(q.prey) > 5) Wang.push(p, d.scale(1.75)); c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60); } if (n == 0 || t == 7 && q.seen.isEmpty()) { if (on(c, p, 5.2, 2.6, -0.2, 14, 3, 1.05, 0.34)) q.seen.add(1); } }
         case FLURRY -> { if (n >= 0 && n < 7) { on(c, p, 5.2, 2.8, -0.2, 3, 1, v -> { Wang.shove(v, new Vec3(0, n == 5 ? 0.42 : 0.05, 0)); }); if (n == 5) Wang.push(p, new Vec3(0, 0.36, 0)); } if (n == 7) { art(c, p, null, p.position().add(w.scale(1.3)).add(0, 1.2, 0), w, 0); off(c, p, 5.6, 2.8, -0.2, 11, w.add(0, p.onGround() ? 0.16 : -0.3, 0), 2.2, 12, 7, 2.2); } }
         case SIGNATURE -> {
            if (t == 4) { Wang.push(p, new Vec3(0, 0.95, 0)); c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60); art(c, p, null, p.position(), w, 0); all(c, p, p.position(), 5.4, 6, 2, v -> move(c, p, v, new Vec3(0, 0.8, 0))); }
            if (t > 6 && t < 11) Wang.hover(p, 0.03);
            if (n == 0) { snd(p, "wang_gust", 1.6F, 0.7F); Vec3 d = Wang.aim(c, p, 20); art(c, p, null, p.position().add(0, 1.2, 0), d, 1); Wang.reflect(c, p, 7); c.lastImpact = -1; for (LivingEntity v : Wang.round(c, p, p.position().add(d.scale(6)), 8)) if (Wang.mid(v).subtract(p.position()).normalize().dot(d) > 0.25 && land(c, p, v, 15, 3)) Wang.fling(c, p, v, d.add(0, 0.06, 0), 2.2, 11, 8, 2.4); }
         }
         case ULTIMATE -> {
            // up with him, where there is nothing to hold on to
            if (t == 5) { q.prey = Wang.prey(c, p, 12); if (q.prey != null && p.distanceToSqr(q.prey) > 8) Wang.blink(p, q.prey.position().subtract(Wang.to(p, q.prey).scale(1.6 + q.prey.getBbWidth() * 0.5)), q.prey); }
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 80);
            if (t == 6) { q.from = p.position(); art(c, p, null, p.position(), w, 0); snd(p, "wang_gust", 1.4F, 0.8F); if (q.prey != null && !land(c, p, q.prey, 6, 3) && Combat.defending(q.prey, p)) q.prey = null; }
            if (t >= 6 && t < 13) { Wang.push(p, new Vec3(0, 1.15, 0)); if (q.prey != null) Wang.hold(q.prey, p.position().add(w.scale(1.5)).add(0, 1.2, 0)); }
            if (t >= 13 && t < 30) { Wang.hover(p, 0.045); if (q.prey != null && q.prey.isAlive()) Wang.hold(q.prey, p.position().add(w.scale(1.7)).add(0, 0.1, 0)); }
            if (n >= 0 && n < 4) on(c, p, 5.4, 2.8, -0.4, 5, 2, v -> {});
            if (t == 30 || t == 31) Wang.push(p, w.scale(0.2).add(0, 0.12, 0));
            if (n == 4) { art(c, p, q.prey, p.position().add(w), new Vec3(0, -1, 0), 1); snd(p, "wang_sky", 1.2F, 1); c.lastImpact = -1; for (LivingEntity v : Wang.round(c, p, p.position().add(w), 5)) if (land(c, p, v, 17, 3)) Wang.fling(c, p, v, w.scale(0.16).add(0, -1, 0), 3.8, 20, 16, 5.4); Wang.push(p, new Vec3(0, -1.6, 0)); }
         }
         default -> {}
      }
   }

   // ================================================================== 97: the universe lifts a hand
   /** a hole here, a fist there */
   private static void gate(Combat c, ServerPlayer p, LivingEntity v, float dmg, int turn, int weight, Consumer<LivingEntity> then) {
      if (v == null || !v.isAlive()) return;
      Vec3 d = Vec3.directionFromRotation(0, p.getYRot() + turn), at = Wang.mid(v).subtract(d.scale(1.5 + v.getBbWidth() * 0.5));
      Wang.fx(p, v.getId(), at, d, GATE, weight);
      snd(v, "wang_portal", 0.6F, 1.25F);
      c.lastImpact = -1;
      if (land(c, p, v, dmg, weight)) then.accept(v);
   }
   /** it splits, and what comes of it splits again */
   static void fission(Combat c, ServerPlayer p, Vec3 at, double r, float dmg, double crater, int stages) {
      Wang.fx(p, -1, at, Wang.way(p), NUKE, (int)(r * 10) | stages << 8);
      Wang.snd(p.level(), at, "sky", stages > 0 ? 1.3F : 0.6F, stages > 0 ? 0.9F : 1.4F);
      c.lastImpact = -1;
      for (LivingEntity v : Wang.round(c, p, at, r)) if (land(c, p, v, dmg, 3)) move(c, p, v, Wang.flat(v.position().subtract(at)).normalize().scale(0.8).add(0, 0.5, 0));
      if (crater > 0) Destruction.carve(p, p.serverLevel(), Wang.floor(p.serverLevel(), at, 3), crater, crater * 0.42, new Vec3(0, -1, 0), true);
      if (stages <= 0) return;
      Vec3 w = Wang.way(p);
      for (int i = 0; i < 3; i++) { Vec3 o = at.add(w.yRot((i - 1) * 1.15F).scale(r * 0.95)).add(0, i == 1 ? 0.8 : -0.2, 0); Wang.later(c, p, 4 + i * 2, () -> fission(c, p, o, r * 0.55, dmg * 0.4F, 0, stages - 1)); }
   }
   private static void ray(Combat c, ServerPlayer p, Mind q, int t, float dmg, double wide) {
      Vec3 a = p.position().add(0, 1.35, 0).add(q.aim.scale(1.1));
      // it can be led, slowly: it is heavy
      q.aim = q.aim.lerp(p.getLookAngle(), 0.16).normalize();
      double far = 44;
      Vec3 b = a.add(q.aim.scale(far));
      if (t % 2 == 0) {
         var h = p.level().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
         boolean wall = h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
         int gone = 0;
         if (wall && Destruction.permitted(p, p.serverLevel())) gone = Destruction.carve(p, p.serverLevel(), h.getLocation().add(q.aim.scale(0.8)), 2.4, 2, q.aim, true);
         if (wall) b = h.getLocation();
         c.lastImpact = -1;
         for (LivingEntity v : Wang.along(c, p, a, b, wide)) if (land(c, p, v, dmg, 2)) { Wang.shove(v, q.aim.scale(0.75).add(0, 0.12, 0)); }
         Wang.fx(p, -1, a, b.subtract(a), BEAM, t);
      }
   }
   private static void cosmos(Combat c, ServerPlayer p, Mind q, Denji.Move m, int t, int n) {
      Vec3 w = Wang.way(p), s = Wang.right(w), hand = p.position().add(w.scale(1.1)).add(0, 1.45, 0);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1 -> { if (n >= 0) on(c, p, 5.4, 2.2, 0, 8, 2, 0.1 + 0.5 * n, 0.08); }
         case SLASH2 -> { if (n == 0) on(c, p, 5.2, 2.6, -0.1, 7, 1, v -> Wang.shove(v, s.scale(-0.34))); if (n == 1) on(c, p, 5.4, 2, 0, 10, 2, 0.85, 0.16); }
         case SLASH3 -> { if (n == 0) on(c, p, 5.4, 2.2, 0, 10, 2, v -> Wang.shove(v, w.scale(-0.12))); if (n == 1) all(c, p, p.position(), 5, 10, 3, v -> move(c, p, v, Wang.to(p, v).scale(0.9).add(0, 0.4, 0))); }
         case SLASH4 -> { if (n == 0) on(c, p, 5.2, 2.2, 0, 7, 1, 0.02, 0.1); if (n == 1) { art(c, p, null, hand, w, 0); on(c, p, 5.4, 2.4, -0.1, 10, 3, 0.1, 1.12); } }
         case SLASH5 -> { if (n == 0) { art(c, p, null, hand, w, 0); snd(p, "wang_heavy", 1, 0.8F); off(c, p, 6, 2.4, 0, 19, w.add(0, 0.1, 0), 3, 15, 10, 3); } }
         case COUNTER -> { if (t == 2 && q.prey != null) Wang.root(p, q.prey, 8); if (n == 0) { art(c, p, null, hand, w, 0); snd(p, "wang_cutspace", 0.9F, 1); off(c, p, 6, 2.4, -0.1, 23, w.add(0, 0.12, 0), 2.8, 14, 10, 3); } }
         case DASH -> { if (t == 3) { LivingEntity v = Wang.prey(c, p, 24); if (v != null) Wang.blink(p, v.position().subtract(Wang.to(p, v).scale(1.9 + v.getBbWidth() * 0.5)), v); else Wang.blink(p, p.position().add(p.getLookAngle().scale(12)), null); } }
         case WAVE -> { if (n == 0) { snd(p, "wang_charge", 0.5F, 1.4F); Vec3 d = Wang.aim(c, p, 24); LivingEntity v = Wang.prey(c, p, 13); Vec3 at = v != null ? Wang.mid(v) : p.getEyePosition().add(d.scale(6)); fission(c, p, at, 3.4, 14, 2.4, 1); } }
         case CROSS -> {
            // two that turn about each other until they are one
            if (t == 2) { q.prey = Wang.prey(c, p, 18); q.aim = q.prey == null ? p.position().add(w.scale(7)).add(0, 1, 0) : Wang.mid(q.prey); Wang.fx(p, q.prey == null ? -1 : q.prey.getId(), q.aim, w, STAR, 11); snd(p, "wang_dao", 0.8F, 1.2F); }
            if (t > 3 && t < 13) for (LivingEntity v : Wang.round(c, p, q.aim, 6)) Wang.shove(v, q.aim.subtract(Wang.mid(v)).scale(0.12).add(0, 0.05, 0));
            if (n == 0) all(c, p, q.aim.subtract(0, 1, 0), 4, 6, 2, v -> {});
            if (n == 1) fission(c, p, q.aim, 4, 15, 2.8, 0);
         }
         case BURST -> {
            if (t == 5) { q.aim = p.position(); Vec3 at = q.aim; art(c, p, null, at, w, 0); snd(p, "wang_gravity", 1, 0.85F); }
            if (t >= 6 && t < 18) for (LivingEntity v : Wang.round(c, p, q.aim, 10)) { double high = v.getY() - q.aim.y; Wang.shove(v, new Vec3(0, high < 3.4 ? 0.26 : 0.08, 0)); v.fallDistance = 0; Combat.slow(p, v, 8, 3); if (v instanceof Rival r) r.stagger(4); }
            if (t >= 6 && t < 18) for (Projectile x : l.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(9), x -> x.getOwner() != p)) { x.setDeltaMovement(x.getDeltaMovement().scale(0.2)); x.hurtMarked = true; }
            if (n == 0) { art(c, p, null, q.aim, w, 1); snd(p, "wang_gravity", 1.2F, 0.6F); c.lastImpact = -1; for (LivingEntity v : Wang.round(c, p, q.aim, 10)) if (land(c, p, v, 12, 3)) Wang.fling(c, p, v, new Vec3(0, -1, 0), 2.6, 7, 9, 2.2); }
         }
         case GRIP -> {
            // the Gravity Knuckle: it is not the hand that holds him
            if (n == 0) { LivingEntity v = Wang.prey(c, p, 17); q.prey = v != null && land(c, p, v, 5, 3) ? v : null; if (v != null) { art(c, p, v, Wang.mid(v), w, 0); snd(v, "wang_gravity", 0.8F, 1.2F); } }
            if (t > 6 && t < 11 && q.prey != null) { LivingEntity v = q.prey; Wang.hold(v, v.position().lerp(p.position().add(w.scale(4)).add(0, 2.6, 0), 0.35)); }
            if (n == 1 && q.prey != null) { c.lastImpact = -1; art(c, p, q.prey, Wang.mid(q.prey), new Vec3(0, -1, 0), 1); if (land(c, p, q.prey, 13, 3)) Wang.fling(c, p, q.prey, w.scale(0.15).add(0, -1, 0), 3.2, 12, 10, 3.6); }
         }
         case SMASH -> { if (t == 4) { q.aim = Wang.floor(l, Wang.spot(c, p, 19), 10); Wang.fx(p, -1, q.aim, w, STAR, 0x100 | 9); snd(p, "wang_charge", 0.8F, 0.8F); } if (n == 0) { snd(p, "wang_sky", 1.4F, 0.8F); art(c, p, null, q.aim, w, 0); all(c, p, q.aim, 5.4, 26, 3, v -> move(c, p, v, Wang.flat(v.position().subtract(q.aim)).normalize().scale(0.5).add(0, 0.8, 0))); Wang.ground(c, p, q.aim, 4.6, null, 0); } }
         case LUNGE -> { if (t == 3) { q.prey = Wang.prey(c, p, 20); if (q.prey != null) Wang.behind(p, q.prey, 1.7); else Wang.push(p, w.scale(1.6)); } if (n == 0) { art(c, p, null, hand, w, 0); on(c, p, 5.6, 2.2, -0.1, 16, 3, 1.1, 0.24); } }
         case FLURRY -> {
            if (t == 1) q.prey = Wang.prey(c, p, 16);
            if (n >= 0 && n < 5) { if (q.prey != null) gate(c, p, q.prey, 4.4F, new int[]{70, -80, 160, 20, -140}[n], 1, v -> Wang.root(p, v, 5)); else on(c, p, 5.4, 2.4, 0, 4, 1, 0.05, 0.04); }
            if (n == 5) { if (q.prey != null && p.distanceToSqr(q.prey) > 30) gate(c, p, q.prey, 11, 0, 3, v -> Wang.fling(c, p, v, w.add(0, 0.2, 0), 2.2, 11, 7, 2.2)); else { art(c, p, null, hand, w, 0); off(c, p, 6, 2.4, -0.1, 11, w.add(0, 0.14, 0), 2.3, 12, 8, 2.4); } }
         }
         case SIGNATURE -> {
            // the Hyperspace Gate
            if (t == 3) q.prey = Wang.prey(c, p, 26);
            if (t == 5) { Wang.fx(p, q.prey == null ? -1 : q.prey.getId(), hand.add(w.scale(0.3)), w, GATE, 0); snd(p, "wang_portal", 1, 0.9F); }
            if (n == 0) gate(c, p, q.prey, 14, 180, 3, v -> Wang.shove(v, w.scale(-0.3).add(0, 0.62, 0)));
            if (n == 1) gate(c, p, q.prey, 13, 0, 3, v -> Wang.fling(c, p, v, w.add(0, -0.4, 0), 2.6, 12, 9, 2.8));
         }
         case ULTIMATE -> {
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
            if (t == 3) { snd(p, "wang_charge", 1.2F, 0.7F); art(c, p, null, hand, w, 0); }
            if (t == 21) { q.aim = p.getLookAngle(); LivingEntity v = Wang.prey(c, p, 40); if (v != null) q.aim = Wang.mid(v).subtract(p.position().add(0, 1.35, 0)).normalize(); snd(p, "wang_detonate", 1.4F, 0.7F); snd(p, "wang_sky", 1.4F, 0.8F); art(c, p, null, hand, q.aim, 1); }
            if (t >= 22 && t <= 34) { ray(c, p, q, t, 5.4F, 1.9); if (t % 4 == 0) snd(p, "wang_cutspace", 0.7F, 0.6F); }
         }
         default -> {}
      }
   }

   // ================================================================== Ç: the fight goes on, only nobody can look away
   private static void finish(Combat c, ServerPlayer p, Mind q, int t) {
      int f = c.form - 90, end = BEATS[f][BEATS[f].length - 1];
      LivingEntity v = Wang.mark(c, p);
      if (v == null && t < end) { Wang.over(c, p); return; }
      c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
      p.fallDistance = 0;
      if (t == 1) snd(p, "wang_charge", 0.7F, 1.2F);
      if (v == null || t > end + 14) { if (!p.onGround() && p.getDeltaMovement().y < -0.6 && f != 7) Wang.push(p, new Vec3(0, -0.6, 0)); return; }
      Vec3 w = Wang.to(p, v), h = Wang.way(p);
      ServerLevel l = p.serverLevel();
      int n = which(t, BEATS[f]);
      if (n >= 0) c.lastImpact = -1;
      if (which(t + 2, BEATS[f]) >= 0 && f != 7) whoosh(p, c.form, Denji.Move.EXECUTION, which(t + 2, BEATS[f]));
      if (t == 2 && f != 7 && p.distanceTo(v) > 3) Wang.blink(p, v.position().subtract(w.scale(1.7 + v.getBbWidth() * 0.5)), v);
      Vec3 fore = p.position().add(h.scale(1.55 + v.getBbWidth() * 0.4));
      if (n >= 0) art(c, p, v, Wang.mid(v), h, n);
      switch (f) {
         case 0 -> {      // the falls run upwards
            if (t < 20) { if (t > 2) Wang.hold(v, fore); after(c, p, 5, 0.6); }
            if (n == 0) { Wang.chip(c, p, v, 4); snd(v, "wang_palm", 0.8F, 1.3F); }
            if (n == 1) { if (Wang.slipped(c, p, v)) return; Wang.chip(c, p, v, 6); }
            if (n == 2) { Wang.chip(c, p, v, 7); snd(v, "wang_heavy", 0.8F, 1.3F); Wang.fling(c, p, v, new Vec3(0, 1, 0), 1.35, 9, 0, 0); }
            if (t == 27) { Wang.FLUNG.remove(v.getUUID()); Wang.blink(p, v.position().subtract(w.scale(1.6)).subtract(0, 0.2, 0), v); }
            if (t >= 27 && t < 52) { Wang.hover(p, 0.16); Wang.hold(v, fore.add(0, 0.2, 0)); }
            if (n >= 3 && n <= 7) { Wang.chip(c, p, v, 3.4F); snd(v, n % 2 == 0 ? "wang_hit" : "wang_hit2", 0.9F, 1 + n * 0.05F); }
            if (t >= 52 && t < 68) { Wang.hover(p, t < 60 ? 0.42 : 0.05); Wang.hold(v, p.position().add(h.scale(1)).subtract(0, 1.7, 0)); }
            if (t == 64 && Wang.slipped(c, p, v)) return;
            if (t == 69) { Wang.fling(c, p, v, new Vec3(0, -1, 0), 3, 9, 0, 0); }
            if (t >= 69 && t < 72) { Vec3 to = v.position().subtract(h.scale(1)).subtract(p.position()); Wang.push(p, new Vec3(to.x * 0.5, Math.max(-3, to.y * 0.6 - 0.4), to.z * 0.5)); }
            if (n == 8) { Wang.FLUNG.remove(v.getUUID()); Vec3 at = Wang.floor(l, v.position(), 12); Wang.blink(p, at.subtract(h), v); snd(v, "wang_sky", 1.6F, 1); snd(v, "wang_palm", 1.4F, 0.6F); Wang.hit(c, p, v, 30); Wang.ground(c, p, at, 5.6, v, 12); }
         }
         case 1 -> {      // round and round, then the teeth
            if (n >= 0 && n < 6) { if (n > 1) Wang.blink(p, v.position().add(w.yRot(n % 2 == 0 ? 2 : -2).scale(1.7 + v.getBbWidth() * 0.4)), v); Wang.root(p, v, 9); Wang.chip(c, p, v, 3.6F); snd(v, "sung_cut", 0.9F, 0.9F + 0.06F * n); }
            if (n == 4 && Wang.slipped(c, p, v)) return;
            if (t >= 38 && t < 57) { Vec3 d = h; Wang.push(p, d.scale(1.05).add(0, Math.min(0, p.getDeltaMovement().y), 0)); Wang.hold(v, p.position().add(d.scale(2.4)).subtract(0, 0.25, 0)); if (t % 3 == 0) { Destruction.carve(p, l, Wang.floor(l, v.position(), 3), 1.4, 1, d, true); snd(v, "wang_fissure", 0.8F, 1.2F); } }
            if (n >= 6 && n < 10) Wang.chip(c, p, v, 3);
            if (n == 10) { Wang.chip(c, p, v, 5); Wang.fling(c, p, v, new Vec3(h.x * 0.2, 1, h.z * 0.2), 1.5, 9, 0, 0); snd(v, "wang_heavy", 1, 1.2F); }
            if (t == 64) { Wang.FLUNG.remove(v.getUUID()); Wang.blink(p, v.position().subtract(w.scale(1.1)).add(0, 1.4, 0), v); snd(p, "wang_roar", 1, 1.3F); if (Wang.slipped(c, p, v)) return; }
            if (t >= 64 && t < 69) { Wang.hover(p, 0.05); Wang.hold(v, p.position().add(h.scale(1.1)).subtract(0, 1.3, 0)); }
            if (t == 69) { Wang.push(p, new Vec3(0, -2.4, 0)); Wang.fling(c, p, v, new Vec3(0, -1, 0), 3, 8, 0, 0); }
            if (n == 11) { Wang.FLUNG.remove(v.getUUID()); Vec3 at = Wang.floor(l, v.position(), 12); Wang.blink(p, at.subtract(h.scale(1.1)), v); snd(v, "wang_sky", 1.4F, 1.1F); snd(v, "wang_bones", 1.4F, 0.8F); Wang.hit(c, p, v, 31); Wang.ground(c, p, at, 5, v, 12); }
         }
         case 2 -> {      // he is on him, then he is a storm, then he bites
            if (t < 8 && t > 2) after(c, p, 9, 1.3);
            if (n == 0) { Wang.chip(c, p, v, 5); Wang.ground(c, p, Wang.floor(l, v.position(), 3), 1.8, v, 0); snd(v, "wang_stomp", 1, 1); }
            if (t >= 8 && t < 22) { Wang.root(p, v, 3); Wang.hold(v, fore.subtract(h.scale(0.4)).subtract(0, 0.2, 0)); }
            if (n >= 1 && n <= 3) { Wang.chip(c, p, v, 4); snd(v, "sung_cut", 1, 0.8F + 0.08F * n); if (n == 3 && Wang.slipped(c, p, v)) return; }
            if (t == 24) { snd(p, "wang_gust", 1.5F, 0.7F); art(c, p, null, p.position(), h, 100); }
            if (t >= 24 && t < 47) { storm(c, p, 8, 0.3); Wang.push(p, new Vec3(0, t < 34 ? 0.17 : 0.03, 0)); double a = t * 0.75; Wang.hold(v, p.position().add(Math.cos(a) * 1.8, 0.4, Math.sin(a) * 1.8)); }
            if (n >= 4 && n <= 10) { Wang.chip(c, p, v, 2.6F); snd(v, "sung_cut", 0.8F, 0.9F + 0.05F * n); for (LivingEntity o : Wang.round(c, p, p.position(), 5.6)) if (o != v) Wang.hit(c, p, o, 3); }
            if (t == 48) { Wang.fling(c, p, v, new Vec3(0, -1, 0), 2.6, 7, 0, 0); Wang.push(p, new Vec3(0, -1.8, 0)); }
            if (n == 11) { Wang.FLUNG.remove(v.getUUID()); Vec3 at = Wang.floor(l, v.position(), 8); Wang.blink(p, at.subtract(h.scale(1.2)), v); Wang.chip(c, p, v, 6); Wang.ground(c, p, at, 3.2, v, 6); }
            if (t > 52 && t < 62) Wang.root(p, v, 4);
            if (n == 12) { Wang.chip(c, p, v, 6); snd(v, "wang_bones", 1.4F, 0.9F); }
            if (t == 62) { Wang.push(p, new Vec3(0, 0.5, 0)); Wang.shove(v, new Vec3(0, 0.55, 0)); if (Wang.slipped(c, p, v)) return; }
            if (n == 13) { snd(v, "sung_cut", 1.5F, 0.6F); snd(v, "wang_sky", 1.3F, 1.1F); Wang.hit(c, p, v, 30); Wang.fling(c, p, v, h.add(0, 0.16, 0), 2.6, 14, 0, 4); }
         }
         case 3 -> {      // everything within reach becomes one roar
            if (t == 4) { art(c, p, null, p.position().add(h.scale(3)).add(0, 1.2, 0), h, 100); snd(p, "wang_hole", 1.2F, 0.9F); }
            if (t >= 4 && t < 27) { double a = t * 0.55, r = Math.max(1.7, 6 - t * 0.17); Wang.hold(v, p.position().add(Math.cos(a) * r, 1.1, Math.sin(a) * r)); for (LivingEntity o : Wang.round(c, p, p.position(), 10)) if (o != v) Wang.shove(o, Wang.to(p, o).scale(-0.3).add(Wang.right(Wang.to(p, o)).scale(0.3))); }
            if (t >= 27 && t < 48) { Wang.root(p, v, 4); if (n > 0) Wang.blink(p, v.position().add(w.yRot(2.2F).scale(1.8)), v); }
            if (n >= 0 && n < 5) { Wang.chip(c, p, v, 4.5F); snd(v, "wang_hit2", 1, 0.9F + 0.06F * n); if (n == 3 && Wang.slipped(c, p, v)) return; }
            if (t == 49 && p.distanceTo(v) < 5) Wang.shove(v, h.scale(0.7).add(0, 0.2, 0));
            if (t >= 52 && t < 70) { Wang.root(p, v, 4); Wang.hold(v, p.position().add(h.scale(4.4)).add(0, 0.5, 0)); }
            if (t == 54) snd(p, "wang_charge", 1.4F, 0.9F);
            if (t == 64 && Wang.slipped(c, p, v)) return;
            if (n == 5) { q.aim = h; snd(p, "wang_roar", 1.8F, 0.75F); snd(p, "wang_sky", 1.5F, 0.9F); Wang.hit(c, p, v, 31); }
            if (t >= 70 && t < 82) { Wang.push(p, q.aim.scale(1.4).add(0, 0.02, 0)); Wang.hold(v, p.position().add(q.aim.scale(3)).add(0, 0.4, 0)); Destruction.carve(p, l, p.position().add(q.aim.scale(2.4)).add(0, 0.8, 0), 2, 1.6, q.aim, false); for (LivingEntity o : Wang.round(c, p, p.position(), 3.4)) if (o != v && q.seen.add(o.getId()) && Wang.hit(c, p, o, 12)) Wang.shove(o, Wang.to(p, o).add(0, 0.5, 0)); }
            if (t == 82) Wang.fling(c, p, v, q.aim.add(0, 0.2, 0), 2.4, 12, 6, 3.6);
         }
         case 4 -> {      // it is over before the first one hurts
            if (n == 0) { Wang.chip(c, p, v, 2); snd(p, "wang_stop", 0.8F, 1.3F); }
            if (t > 2 && t < 48) { Wang.root(p, v, 4); Wang.hold(v, fore.add(0, Math.min(0.5, t * 0.02), 0)); }
            if (n >= 1 && n <= 11) { Wang.chip(c, p, v, 1.9F); if (n % 3 == 0) Wang.blink(p, v.position().add(w.yRot(n % 2 == 0 ? 1.5F : 2.6F).scale(1.7)), v); snd(v, n % 2 == 0 ? "lf_punch" : "wang_hit2", 0.8F, 1.1F + 0.03F * n); if (n == 7 && Wang.slipped(c, p, v)) return; }
            if (t >= 48 && t < 72) { Wang.root(p, v, 4); Wang.hold(v, p.position().add(h.scale(1.7))); }
            if (t == 50) snd(p, "wang_halt", 0.8F, 1.2F);
            if (n == 12) { if (Wang.slipped(c, p, v)) return; Wang.chip(c, p, v, 4); snd(v, "wang_palm", 1, 0.8F); }
            if (n == 13) { snd(v, "wang_thunder", 1.5F, 0.8F); snd(v, "wang_sky", 1.6F, 1); Wang.hit(c, p, v, 33); Wang.fling(c, p, v, h.add(0, 0.1, 0), 3.7, 22, 0, 6); for (int i = 1; i < 9; i++) Destruction.carve(p, l, Wang.floor(l, p.position().add(h.scale(i * 2)), 3), 1.5, 1.4, h, true); }
         }
         case 5 -> {      // the ground is his other fist
            if (t == 8) { snd(p, "wang_roar", 1.6F, 0.6F); Combat.slow(p, v, 20, 5); }
            if (t < 24) Wang.root(p, v, 4);
            if (n == 0) { Vec3 at = Wang.floor(l, p.position(), 3); snd(p, "wang_stomp", 1.5F, 0.7F); Wang.chip(c, p, v, 5); Wang.ground(c, p, at, 2.4, v, 0); Wang.shove(v, new Vec3(0, 0.6, 0).subtract(w.scale(0.1))); }
            if (t > 18 && t < 24) after(c, p, 6, 0.9);
            if (n == 1) { if (Wang.slipped(c, p, v)) return; Wang.chip(c, p, v, 8); snd(v, "wang_heavy", 1.3F, 0.8F); Wang.fling(c, p, v, w.add(0, 0.16, 0), 2, 6, 0, 0); q.aim = w; }
            if (t == 31) { Wang.FLUNG.remove(v.getUUID()); Wang.blink(p, v.position().subtract(q.aim.scale(1.8)), v); }
            // by the leg: up, over, down, and once more
            if (t >= 34 && t < 56) { double u = t < 40 ? (t - 34) / 6.0 : t < 48 ? (t - 40) / 8.0 : (t - 48) / 8.0; int k = t < 40 ? 0 : t < 48 ? 1 : 2; Vec3 side = h.scale(k % 2 == 0 ? 1 : -1); double a = Math.PI * u; Wang.hold(v, p.position().add(side.scale(k == 0 ? 1.9 * u : 2 * -Math.cos(a) * -1)).add(0, 3.4 * Math.sin(a), 0)); }
            if (n == 2 || n == 3) { Vec3 at = Wang.floor(l, v.position(), 5); Wang.chip(c, p, v, 7); snd(v, "wang_heavy", 1.4F, 0.85F); Wang.ground(c, p, at, 3, v, 6); if (n == 3 && Wang.slipped(c, p, v)) return; }
            if (t == 57) { Wang.fling(c, p, v, new Vec3(0, 1, 0), 1.6, 10, 0, 0); snd(p, "wang_gust", 1.2F, 0.7F); }
            if (t == 64) Wang.push(p, new Vec3(0, 1.1, 0));
            if (t >= 68 && t < 74) { Wang.FLUNG.remove(v.getUUID()); Wang.hover(p, 0.03); Wang.hold(v, p.position().add(h.scale(1.2)).subtract(0, 0.8, 0)); }
            if (t == 71 && Wang.slipped(c, p, v)) return;
            if (t == 74) { Wang.fling(c, p, v, new Vec3(0, -1, 0), 3.8, 9, 0, 0); Wang.push(p, new Vec3(0, -2.8, 0)); }
            if (n == 4) { Wang.FLUNG.remove(v.getUUID()); Vec3 at = Wang.floor(l, v.position(), 14); Wang.blink(p, at.subtract(h.scale(1.4)), v); snd(v, "wang_sky", 2, 0.7F); Wang.hit(c, p, v, 34); Wang.ground(c, p, at, 8, v, 16); for (int i = 0; i < 5; i++) Wang.fissure(c, p, at.add(h.yRot(i * 1.257F).scale(4)), h.yRot(i * 1.257F), 9, 1.8, 1.6, 8, 0.7, true); }
         }
         case 6 -> {      // the sky is where he lives
            if (t < 22) { if (t > 2) Wang.hold(v, fore); if (n >= 0) { Wang.chip(c, p, v, 3.2F); snd(v, "wang_hit2", 0.9F, 1 + 0.06F * n); } }
            if (n == 4) { if (Wang.slipped(c, p, v)) return; snd(p, "wang_gust", 1.5F, 0.8F); q.from = p.position(); }
            if (t >= 23 && t < 56) { double up = Math.min(1.25, 0.4 + (t - 23) * 0.05); if (p.getY() - q.from.y > 24) up = 0.05; Wang.push(p, new Vec3(0, up, 0)); Wang.hold(v, p.position().add(h.scale(1.35)).add(0, up, 0)); if (t % 7 == 0) snd(p, "wang_gust", 1, 0.9F); }
            if (t >= 56 && t < 75) { Wang.hover(p, 0.05); Wang.hold(v, p.position().add(h.scale(1.6)).add(0, 0.1, 0)); }
            if (n >= 5 && n <= 8) { Wang.chip(c, p, v, 3.6F); snd(v, "wang_hit", 1, 1 + 0.05F * n); if (n == 7 && Wang.slipped(c, p, v)) return; }
            if (n == 9) { Wang.chip(c, p, v, 2); }
            if (t >= 75 && t < 88) { double left = p.getY() - Wang.floor(l, p.position(), 60).y; Wang.push(p, new Vec3(0, -Math.min(3.4, Math.max(0.3, left / Math.max(1, 88 - t))), 0)); Wang.hold(v, p.position().add(h.scale(0.7)).subtract(0, 2.4, 0)); }
            if (n == 10) { Vec3 at = Wang.floor(l, v.position(), 30); Wang.blink(p, at.subtract(h.scale(1.2)), v); snd(v, "wang_sky", 2, 0.85F); Wang.hit(c, p, v, 33); Wang.ground(c, p, at, 7.4, v, 14); }
         }
         default -> {     // it was decided when he looked up
            Vec3 a = p.position().add(0, 1.35, 0);
            if (t < 98) Combat.slow(p, v, 6, 4);
            if (t == 4) { snd(p, "wang_halt", 1, 0.7F); art(c, p, null, p.position(), h, 100); if (p.distanceTo(v) > 9) Wang.blink(p, v.position().subtract(w.scale(5)), v); }
            if (n == 0) { Wang.chip(c, p, v, 4); snd(v, "wang_flick", 1, 0.7F); Wang.fling(c, p, v, w.add(0, 0.1, 0), 1.2, 6, 0, 0); }
            if (t == 16) { Wang.FLUNG.remove(v.getUUID()); q.from = v.position(); }
            if (t >= 16 && t < 40) Wang.hold(v, q.from.add(0, 1.2 + (t - 16) * 0.05, 0));
            if (n >= 1 && n <= 4) { int yaw = new int[]{0, 90, 180, -90, 45}[n]; Vec3 d = Vec3.directionFromRotation(0, p.getYRot() + yaw); Wang.fx(p, v.getId(), Wang.mid(v).subtract(d.scale(1.7)), d, GATE, 3); snd(v, "wang_portal", 1, 1 + 0.08F * n); snd(v, "wang_heavy", 0.9F, 1.1F); Wang.chip(c, p, v, 4.5F); q.from = q.from.add(d.scale(0.8)); if (n == 3 && Wang.slipped(c, p, v)) return; }
            if (t == 42) { snd(v, "wang_gravity", 1.3F, 0.7F); art(c, p, v, Wang.mid(v), h, 101); }
            if (t >= 42 && t < 66) Wang.hold(v, p.position().add(h.scale(5)).add(0, 2.6 + (t > 50 ? 0.6 : 0), 0));
            if (n == 5) { Wang.chip(c, p, v, 6); snd(v, "wang_bones", 1.3F, 0.8F); snd(v, "wang_gravity", 1, 1); }
            if (n == 6) { Wang.chip(c, p, v, 2); snd(p, "wang_portal", 1.3F, 0.7F); q.from = p.position().add(h.scale(14)).add(0, 9, 0); art(c, p, v, Wang.mid(v), h, 102); if (Wang.movable(v)) { if (v instanceof ServerPlayer x) x.connection.teleport(q.from.x, q.from.y, q.from.z, x.getYRot(), x.getXRot()); else v.teleportTo(q.from.x, q.from.y, q.from.z); } else q.from = v.position(); }
            if (t > 66 && t < 98) Wang.hold(v, q.from);
            if (t > 66) { Vec3 d = Wang.mid(v).subtract(a).normalize(); q.aim = d; }
            if (t == 76) { snd(p, "wang_charge", 1.6F, 0.6F); art(c, p, null, a.add(h), h, 103); }
            if (t == 92 && Wang.slipped(c, p, v)) return;
            if (n == 7) { snd(p, "wang_sky", 2, 0.6F); snd(p, "wang_detonate", 1.6F, 0.6F); q.aim = Wang.mid(v).subtract(a).normalize(); Wang.hit(c, p, v, 38); }
            if (t >= 98 && t <= 110) { Vec3 from = a.add(q.aim.scale(1.1)); Wang.fx(p, -1, from, q.aim.scale(52), BEAM, t % 2 == 0 ? t : t | 1); if (v.isAlive()) Wang.shove(v, q.aim.scale(1.8)); if (t % 3 == 0) for (LivingEntity o : Wang.along(c, p, from, from.add(q.aim.scale(52)), 2.4)) if (o != v) Wang.hit(c, p, o, 9); }
            if (t == 111) { Vec3 at = v.isAlive() ? Wang.mid(v) : a.add(q.aim.scale(30)); Wang.fx(p, -1, at, q.aim, NUKE, 90 | 2 << 8); Wang.snd(l, at, "sky", 3, 0.7F); }
         }
      }
   }
}
