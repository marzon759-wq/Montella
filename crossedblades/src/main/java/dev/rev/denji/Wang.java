package dev.rev.denji;

import dev.rev.denji.Finale.Pattern;
import dev.rev.denji.Finale.Shape;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;

/**
 * Wang Ling. Everything he does is decided here, on the server; the clients are told where it happened and paint it (WangFX).
 * What outlives a move (a thrown man, a sword that hunts, a field, stopped time) is a job of the world, not of the move.
 */
@Mod.EventBusSubscriber(modid = "denji")
final class Wang {
   static RegistryObject<Item> relic;
   static final int[] COLORS = {0x9CDCFF, 0xF0402E, 0x4FF0A8, 0xF0263C, 0xFF7A3A, 0xE8D8FF};
   static final int[] STYLES = {0, 1, 2, 3, 7, 9};
   static final int[] REACH = {6, 8, 18, 9, 15, 11};
   static final int[] SIZES = {5, 6, 18, 6, 18, 7};
   static final double[] SPEED = {0.29, 0.39, 0.52, 0.71, 0.61, 0.73};
   static final float[] POWER = {1.0F, 0.98F, 1.04F, 1.12F, 1.08F, 1.14F};
   /** how long the choreography of each finisher and of each change is, and the tick in which the new one is there */
   static final int[] FINISH = {92, 96, 84, 108, 110, 118}, RITE = {46, 58, 56, 62, 60, 66}, REVEAL = {20, 30, 29, 31, 31, 35};
   static final int[][] BEATS = {{8, 20, 29, 46}, {6, 10, 14, 18, 22, 26, 30, 34, 50, 72}, {26, 48}, {6, 11, 16, 22, 30, 34, 38, 46, 76}, {6, 14, 32, 40, 48, 56, 84}, {24, 34, 46, 58, 84}};

   // what the clients are told: above the powers of ordinary blows
   static final int OUT = 100, IN = 101, FREEZE = 102, THAW = 103, SLOW = 104, FLICK = 105, TRAIL = 106, WALL = 107, CRASH = 108, CHARM = 109, BLAST = 110, BOLT = 111, FIELD = 112, SWORD = 113, MARK = 114,
      ERUPT = 115, LINK = 116, LINE = 117, PALM = 118, STOP = 119, REFLECT = 120, HOLD = 121, RIFT = 122, STORED = 123, HOLE = 124, COLUMN = 125, PORTAL = 126, HALT = 127, RESUME = 128, REWIND = 129,
      STAMP = 130, CAGE = 131, SKY = 132, ORBIT = 133, HUNT = 134, INK = 135, SHIELD = 136, CHAIN = 137, TILT = 138, TWIN = 139, GIANT = 140, RIVER = 141, SHATTER = 142, DAO = 143, SHOVE = 144, END = 145;

   static final String[] FX = Arrays.stream(("flick tap hit hit2 heavy sky whoosh gust step blink appear dodge stop reflect palm press stomp fissure charm seal chain crack detonate wood woodhit draw sheath fly steel steelhit swords rain blaze "
      + "roar thunder bones gravity lift tick halt resume rewind cutspace shatter portal hole dao charge rite0 rite1 rite2 rite3 rite4 rite5").split(" ")).map(s -> "wang_" + s).toArray(String[]::new);

   static String[] append(String[] a) {
      String[] b = Arrays.copyOf(a, a.length + FX.length);
      System.arraycopy(FX, 0, b, a.length, FX.length);
      return b;
   }

   static boolean is(int f) { return f >= 63 && f <= 68; }
   static int color(int f) { return COLORS[f - 63]; }
   static int length(int f) { return SIZES[f - 63]; }
   static float power(int f) { return POWER[f - 63]; }
   static double speed(int f) { return SPEED[f - 63]; }
   static int idx(int f) { return STYLES[f - 63]; }
   static boolean armed(int f) { return f == 65 || f == 67; }

   /** how long a move of his is; for everybody else what it always was */
   static int length(int form, Denji.Move m) {
      if (!is(form)) return m.length;
      if (m == Denji.Move.EXECUTION) return FINISH[form - 63];
      if (m == Denji.Move.DASH && form == 67) return 40;
      if (second(form, m) > 0) return m == Denji.Move.SLASH3 ? 18 : m == Denji.Move.SLASH4 ? 16 : 14;
      return m.length;
   }

   /** the tick of the other half of an exchange: the kick after the hand, the hand after the kick; 0 where one blow is all there is */
   static int second(int form, Denji.Move m) {
      return switch (m) {
         case SLASH1 -> form == 63 || form == 64 || form == 66 || form == 68 ? 8 : 0;
         case SLASH2 -> is(form) ? 8 : 0;
         case SLASH3 -> form == 66 ? 10 : 0;
         case SLASH4 -> form == 63 || form == 64 || form == 66 ? 9 : 0;
         default -> 0;
      };
   }
   /** the second blow finds whom the first one found, and closes the distance the first one made */
   private static void second(Combat c, ServerPlayer p, Denji.Move m, int t) {
      int at = second(c.form, m);
      if (at == 0) return;
      Vec3 w = way(p);
      if (t == at - 3) { LivingEntity v = first(front(c, p, 6, 2.6, 0)); if (v != null && p.distanceToSqr(v) > 5.3) push(p, w.scale(Math.min(0.62, (p.distanceTo(v) - 1.9) * 0.3)).add(0, p.getDeltaMovement().y, 0)); }
      if (t == at - 2) snd(p, c.form == 66 ? "gust" : "whoosh", 0.6F, 1.15F);
      if (t != at) return;
      c.struck.clear();
      c.lastImpact = -1;
      List<LivingEntity> l = m == Denji.Move.SLASH3 ? round(c, p, p.position(), 4.8) : front(c, p, c.form == 68 ? 6 : 5, 2.4, -0.05);
      for (LivingEntity v : l) {
         if (!hit(c, p, v, m == Denji.Move.SLASH4 ? 8 : m == Denji.Move.SLASH3 ? 9 : 6)) continue;
         if (c.form == 64) mark(c, p, v, 1);
         if (m == Denji.Move.SLASH4) { shove(v, w.scale(0.12).add(0, c.form == 66 ? 1.0 : 0.88, 0)); Flow.window(c, p, v, 4); }
         else if (m == Denji.Move.SLASH3) shove(v, w.scale(0.9).add(0, 0.3, 0));
         else shove(v, w.scale(m == Denji.Move.SLASH1 ? 0.34 : 0.46).add(0, 0.08, 0));
      }
   }

   /** from when the body is free again: nothing is played faster for it, the next thing simply takes over */
   static int free(Combat c) {
      int f = c.form;
      return switch (c.move) {
         case SHIFT -> c.form == c.target ? REVEAL[c.target - 63] + 6 : 1000;
         case EXECUTION -> BEATS[f - 63][BEATS[f - 63].length - 1] + 5;
         case SLASH1, SLASH2 -> second(f, c.move) > 0 ? 10 : 6;
         case SLASH3 -> f == 66 ? 12 : 10;
         case COUNTER -> 10;
         case SLASH4 -> second(f, c.move) > 0 ? 11 : 8;
         case SLASH5 -> 12;
         case PARRY -> 3;
         case DASH -> f == 67 ? 7 : f == 66 ? 8 : 6;
         case LUNGE -> 9;
         case GRIP -> f == 66 ? 13 : 9;
         case SMASH -> 16;
         case WAVE -> 12;
         case CROSS -> 16;
         case BURST -> f == 66 ? 20 : 11;
         case SIGNATURE -> f == 63 ? 22 : f == 64 ? 8 : f == 66 ? 14 : 14;
         case ULTIMATE -> f == 65 || f == 63 ? 31 : f == 66 ? 37 : f == 64 ? 22 : 18;
         case FLURRY -> 22;
         case DODGE_BACK, DODGE_FORWARD, DODGE_LEFT, DODGE_RIGHT -> 6;
         default -> c.move.length - 3;
      };
   }

   static void register() { relic = Relics.ITEMS.register("dao_seal", () -> new Relics.Relic("dao_seal", ChatFormatting.GOLD)); }
   static void tab(BuildCreativeModeTabContentsEvent e) { e.accept(relic); }
   static boolean holding(Player p) { return p != null && p.isAlive() && !p.isSpectator() && !p.isRemoved() && p.getMainHandItem().is(relic.get()); }
   static int xp(ServerPlayer p) { return Math.max(0, Math.min(9999, Ichigo.progress(p).getInt("DaoHits"))); }
   static void earn(ServerPlayer p, int n) { Ichigo.progress(p).putInt("DaoHits", Math.min(9999, xp(p) + n)); }

   static void activate(Combat c, ServerPlayer p) {
      if (Combat.knows(p, 8) && !p.isPassenger() && !p.isFallFlying()) {
         Shade.dismiss(p);
         c.clearAction();
         c.bound = 8;
         c.energy = Math.max(50, c.energy);
         Jin.shift(c, p, 63);
      }
   }

   static boolean change(ServerPlayer p, Denji.Key k) {
      Combat c = Combat.players.get(p);
      if (c == null || c.bound != 8 || !is(c.form)) return false;
      int n = switch (k) {
         case START -> (c.form - 62) % 6;
         case BACK -> (c.form - 58) % 6;
         default -> k.ordinal() - Denji.Key.FORM_11.ordinal();
      };
      if (n < 0 || n >= 6) return false;
      if ((c.move == Denji.Move.IDLE || c.move != Denji.Move.EXECUTION && c.age >= free(c)) && c.form != 63 + n && p.isAlive() && !p.isSpectator() && !p.isRemoved() && !p.isSleeping() && !p.isPassenger() && !p.isFallFlying()
         && p.tickCount >= c.parriedUntil && c.thrownAt < 0 && !Saga.busy(p) && !still(p) && Combat.knows(p, 8)) {
         // he is still the one he was until the seal gives
         c.next = null;
         c.nextForm = 63 + n;
         c.chain = 0;
         c.lastSwitch = p.tickCount;
         c.counterUntil = -1;
         c.begin(p, Denji.Move.SHIFT);
      }
      return true;
   }

   static void patterns(Pattern[] all) {
      Shape[] shape = {Shape.CRATER, Shape.CAGE, Shape.LINE, Shape.CRATER, Shape.STAR, Shape.RING};
      double[] reach = {9, 14, 14, 9, 16, 18};
      for (int i = 0; i < 6; i++) {
         int[] b = BEATS[i];
         String hands = "RL".repeat(b.length).substring(0, b.length - 1) + "P";
         all[63 + i] = new Pattern(COLORS[i], reach[i], 3.4, 31.0F + i * 1.25F, 1.48 + i * 0.105, shape[i], hands, "wang_charge", "wang_heavy", "wang_sky", b);
      }
   }

   // ------------------------------------------------------------------ jobs of the world
   interface Act { boolean run(int t); }
   private static final class Job { Act act; int t; }
   private static final Map<ServerLevel, List<Job>> JOBS = new WeakHashMap<>();

   static void job(ServerLevel l, Act a) {
      Job j = new Job();
      j.act = a;
      JOBS.computeIfAbsent(l, x -> new ArrayList<>()).add(j);
   }

   private static void later(Combat c, ServerPlayer p, int ticks, Runnable r) {
      job(p.serverLevel(), t -> {
         if (!present(c, p)) return true;
         if (t < ticks) return false;
         r.run();
         return true;
      });
   }

   private static boolean present(Combat c, ServerPlayer p) { return Garou.acting(c, p) || p.isAlive() && !p.isRemoved() && Combat.players.get(p) == c && (is(c.form) || Garou.is(c.form)); }

   @SubscribeEvent
   public static void world(TickEvent.LevelTickEvent e) {
      if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l)) return;
      List<Job> js = JOBS.get(l);
      if (js != null) {
         for (Job j : List.copyOf(js)) if (j.act.run(++j.t)) js.remove(j);
         if (js.isEmpty()) JOBS.remove(l);
      }
      if (!HALTS.isEmpty()) {
         long now = l.getGameTime();
         for (Halt h : List.copyOf(HALTS.values())) if (h.level == l && (now >= h.until || h.who.isRemoved() || !h.who.isAlive())) thaw(h);
         PINS.removeIf(q -> q.level == l && q.tick(now));
      }
   }

   @SubscribeEvent
   public static void unload(LevelEvent.Unload e) {
      if (e.getLevel() instanceof ServerLevel l) {
         JOBS.remove(l);
         HALTS.values().removeIf(h -> h.level == l);
         PINS.removeIf(q -> q.level == l);
      }
   }

   // ------------------------------------------------------------------ one man's own things
   private static final class Body {
      int ward, wardUntil = -1, charges, tiltReady, caught = -1;
      boolean stand;
      final Map<UUID, Integer> marks = new HashMap<>(), open = new HashMap<>();
      final Set<UUID> linked = new HashSet<>();
      int linkUntil = -1;
      final ArrayDeque<Snap> past = new ArrayDeque<>();
      Vec3 from = Vec3.ZERO, aim = Vec3.ZERO;
      LivingEntity prey;
      final List<LivingEntity> many = new ArrayList<>();
   }
   private record Snap(Vec3 at, float health, Map<Integer, Vec3> others) {}
   private static final Map<Combat, Body> BODIES = new WeakHashMap<>();
   private static Body body(Combat c) { return BODIES.computeIfAbsent(c, x -> new Body()); }

   // ------------------------------------------------------------------ telling and sounding
   static void fx(LivingEntity by, int target, Vec3 at, Vec3 dir, int code, int data) {
      Denji.NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> by), new Denji.Impact(by.getId(), target, at, dir, code, data));
   }
   private static void fx(ServerPlayer p, LivingEntity v, int code, int data) { fx(p, v.getId(), v.position(), Vec3.ZERO, code, data); }

   static void snd(LivingEntity e, String n, float vol, float pitch) { snd(e.level(), e.position().add(0, 1, 0), n, vol, pitch); }
   static void snd(net.minecraft.world.level.Level l, Vec3 at, String n, float vol, float pitch) {
      l.playSound(null, at.x, at.y, at.z, Denji.sound("wang_" + n), SoundSource.PLAYERS, vol, pitch * (0.97F + l.random.nextFloat() * 0.06F));
   }

   /** the common names other parts of the mod ask for */
   static boolean sound(Combat c, ServerPlayer p, String n, float vol) {
      String s = switch (n) {
         case "deflect", "parry", "guard", "counter" -> "stop";
         case "hit" -> "hit";
         case "impact_heavy" -> "heavy";
         case "dodge", "dodge_left", "dodge_right", "dodge_forward", "dodge_back" -> c.form == 68 ? "blink" : "dodge";
         case "shift" -> "rite" + (Mth.clamp(c.nextForm, 63, 68) - 63);
         default -> null;   // the move itself knows when it is heard
      };
      if (n.equals("counter")) return true;
      if (s != null) snd(p, s, vol * (n.equals("shift") ? 1.0F : 0.85F), 1);
      return true;
   }

   static void impact(Combat c, ServerPlayer p, LivingEntity v, int how) {
      if (c.lastImpact == p.tickCount || Combat.defending(v, p)) return;
      c.lastImpact = p.tickCount;
      boolean blade = armed(c.form);
      String s = switch (c.form) {
         case 63 -> how >= 3 ? "flick" : "tap";
         case 64 -> "hit";
         case 65 -> "woodhit";
         case 66 -> how >= 3 ? "bones" : c.age % 2 == 0 ? "hit" : "hit2";
         case 67 -> "steelhit";
         default -> how >= 3 ? "cutspace" : "hit2";
      };
      snd(v, s, how >= 3 ? 1.0F : 0.82F, blade ? 0.95F + 0.05F * (c.age % 4) : 1);
   }

   // ------------------------------------------------------------------ hands, feet, places
   private static Vec3 flat(Vec3 v) { return v.multiply(1, 0, 1); }
   private static Vec3 way(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }
   private static Vec3 right(Vec3 w) { return new Vec3(-w.z, 0, w.x); }
   private static Vec3 mid(LivingEntity v) { return v.position().add(0, v.getBbHeight() * 0.55, 0); }
   private static Vec3 to(LivingEntity a, LivingEntity b) { Vec3 d = flat(b.position().subtract(a.position())); return d.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, a.getYRot()) : d.normalize(); }
   private static Vec3 point(ServerPlayer p, double range) {
      Vec3 a = p.getEyePosition();
      return p.level().clip(new ClipContext(a, a.add(p.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
   }
   private static Vec3 floor(ServerLevel l, Vec3 at, double deep) {
      BlockHitResult h = l.clip(new ClipContext(at.add(0, 0.6, 0), at.add(0, -deep, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
      return h.getType() == HitResult.Type.BLOCK ? h.getLocation() : at;
   }

   private static void push(LivingEntity e, Vec3 v) {
      e.setDeltaMovement(v);
      e.hasImpulse = true;
      e.hurtMarked = true;
      if (v.y > -0.4) e.fallDistance = 0;
   }
   /** 0 = a mountain, 1 = a feather */
   private static double light(LivingEntity v) {
      if (v.isPassenger()) return 0;
      return Mth.clamp((1 - v.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) / Math.max(1, v.getBbWidth() * 0.7), 0, 1);
   }
   private static boolean movable(LivingEntity v) { return light(v) > 0.05 && !Combat.elusive(v) && !still(v); }
   private static void shove(LivingEntity v, Vec3 d) { if (movable(v)) push(v, d.scale(Math.max(0.35, light(v)))); }

   private static LivingEntity prey(Combat c, ServerPlayer p, double range) {
      for (int id : new int[]{c.lockId, c.acquire(p)})
         if (id >= 0 && p.level().getEntity(id) instanceof LivingEntity l && p.distanceToSqr(l) <= range * range && c.valid(p, l)) return l;
      return c.ahead(p, range);
   }
   private static Vec3 spot(Combat c, ServerPlayer p, double range) {
      LivingEntity v = prey(c, p, range);
      return v != null ? v.position() : floor(p.serverLevel(), point(p, range), 14);
   }
   /** everyone before him: how far, how wide, how much of the circle */
   private static List<LivingEntity> front(Combat c, ServerPlayer p, double range, double wide, double cos) {
      Vec3 w = way(p);
      List<LivingEntity> r = c.nearby(p, range + 1);
      r.removeIf(v -> {
         Vec3 d = flat(v.position().subtract(p.position()));
         double n = Math.max(0, d.length() - v.getBbWidth() * 0.5);
         return n > range || Math.abs(v.getY() - p.getY()) > 3.6 || d.length() > 0.9 && d.normalize().dot(w) < cos || Math.abs(d.x * w.z - d.z * w.x) > wide + v.getBbWidth() * 0.5;
      });
      r.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
      return r;
   }
   private static List<LivingEntity> round(Combat c, ServerPlayer p, Vec3 at, double range) {
      return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(range, Math.max(3, range * 0.7), range), v -> flat(v.position().subtract(at)).length() <= range + v.getBbWidth() * 0.5 && enemy(c, p, v));
   }
   /** as Combat.valid, only that he need not be in sight: what is thrown or sealed is still his */
   private static boolean enemy(Combat c, ServerPlayer p, LivingEntity v) {
      if (v == p || !v.isAlive() || v.isSpectator() || Shade.friendly(p, v) || v instanceof Ally || v instanceof net.minecraft.world.entity.decoration.ArmorStand || p.isAlliedTo(v)) return false;
      if (v instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()) return false;
      return !(v instanceof Player q) || p.canHarmPlayer(q) && !q.isCreative();
   }
   private static List<LivingEntity> along(Combat c, ServerPlayer p, Vec3 a, Vec3 b, double wide) {
      return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(wide + 1), v -> {
         AABB x = v.getBoundingBox().inflate(wide);
         return (x.contains(a) || x.clip(a, b).isPresent()) && enemy(c, p, v);
      });
   }

   // ------------------------------------------------------------------ the blow
   /** one blow. In stopped time it is only remembered. true = it landed and he lives */
   static boolean hit(Combat c, ServerPlayer p, LivingEntity v, float dmg) {
      if (!present(c, p) || !v.isAlive()) return false;
      Body b = body(c);
      if (b.open.getOrDefault(v.getUUID(), -1) > p.tickCount) dmg *= 1.35F;
      Halt h = HALTS.get(v.getUUID());
      if (h != null) {
         h.debt += dmg;
         h.count++;
         fx(p, v, STORED, h.count);
         snd(v, "tap", 0.5F, 0.7F + 0.06F * Math.min(8, h.count));
         return true;
      }
      if (v instanceof Rival r && r.slipping() || Combat.slipping(v)) return false;
      if (!Jin.strike(c, p, v, dmg, 0)) return false;
      if (p.tickCount < b.linkUntil && b.linked.contains(v.getUUID())) {
         float share = dmg * 0.45F;
         b.linkUntil = -b.linkUntil;   // not back and forth for ever
         for (UUID id : b.linked) if (!id.equals(v.getUUID()) && p.serverLevel().getEntity(id) instanceof LivingEntity o && o.isAlive() && o.distanceToSqr(v) < 900 && enemy(c, p, o)) {
            fx(p, v.getId(), o.position(), Vec3.ZERO, LINK, o.getId() | 0x40000000);
            Jin.strike(c, p, o, share, 0);
         }
         b.linkUntil = -b.linkUntil;
      }
      if (v instanceof Rival r) r.stagger(5);
      Flow.hang(c, p, v, 0);
      return true;
   }

   /** a blow after which he flies: the last of him is left for the place where he comes down */
   private static boolean send(Combat c, ServerPlayer p, LivingEntity v, float dmg, Vec3 dir, double speed, int ticks, float crash, double crater) {
      if (!(v instanceof Player) && !still(v) && movable(v)) {
         float k = Ichigo.multiplier(c.form), left = v.getHealth();
         if (left > 2 && dmg * k >= left) dmg = (left - 1) / k;
      }
      Halt h = HALTS.get(v.getUUID());
      if (!hit(c, p, v, dmg)) return false;
      if (h != null) {
         h.after = () -> fling(c, p, v, dir, speed, ticks, crash, crater);
         return true;
      }
      fling(c, p, v, dir, speed, ticks, crash, crater);
      return true;
   }

   private static final Map<UUID, Object> FLUNG = new HashMap<>();

   /** he flies, through whatever stands there, and leaves a hole where he ends */
   static void fling(Combat c, ServerPlayer p, LivingEntity v, Vec3 dir, double speed0, int ticks0, float dmg, double crater) {
      if (!v.isAlive() || !movable(v)) return;
      boolean human = v instanceof Player;
      double k = Math.max(0.45, light(v)), speed = Math.min(human ? 1.7 : 4, speed0 * k);
      int ticks = human ? Math.min(9, ticks0) : ticks0;
      Vec3 d = dir.normalize();
      Object token = new Object();
      FLUNG.put(v.getUUID(), token);
      Flight.forget(v);
      if (v instanceof ServerPlayer q) Combat.thrown(q, p);
      if (v instanceof Mob m) m.getNavigation().stop();
      if (v instanceof Rival r) r.stagger(12);
      fx(p, v.getId(), v.position(), d.scale(speed), TRAIL, ticks);
      push(v, d.scale(speed).add(0, 0.08, 0));
      if (d.y < 0.7) Flow.window(c, p, v, 4);
      ServerLevel l = p.serverLevel();
      int[] walls = {0};
      job(l, t -> {
         if (FLUNG.get(v.getUUID()) != token) return true;
         if (!v.isAlive() || v.isRemoved() || v.level() != l || !present(c, p) || Combat.slipping(v)) { FLUNG.remove(v.getUUID()); return true; }
         if (still(v)) return false;
         v.fallDistance = 0;
         Vec3 m = mid(v), ahead = m.add(d.scale(speed * 1.3 + v.getBbWidth() * 0.6));
         BlockHitResult h = l.clip(new ClipContext(m, ahead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, v));
         boolean floor = d.y < -0.3 && (v.onGround() || h.getType() == HitResult.Type.BLOCK), wall = !floor && (h.getType() == HitResult.Type.BLOCK || v.horizontalCollision && t > 1);
         if (wall) {
            int gone = 0;
            if (walls[0]++ < 5 && Destruction.permitted(p, l)) for (double far = 0.4; far <= speed + 1.8; far += 0.9) gone += Destruction.carve(p, l, m.add(d.scale(far)), Math.max(1.5, v.getBbWidth()), 1.1, d, false);
            fx(p, v.getId(), h.getType() == HitResult.Type.BLOCK ? h.getLocation() : m, d, WALL, 1);
            snd(v, "fissure", 0.9F, 1.1F);
            if (gone == 0) { FLUNG.remove(v.getUUID()); crash(c, p, v, h.getType() == HitResult.Type.BLOCK ? h.getLocation().subtract(d.scale(0.5)) : m, dmg, crater * 0.7); return true; }
            hit(c, p, v, 1.5F);
         }
         if (floor || t >= ticks) {
            FLUNG.remove(v.getUUID());
            if (floor || d.y < 0.5 && crater > 0 && !l.noCollision(v, v.getBoundingBox().expandTowards(0, -3.2, 0))) crash(c, p, v, floor(l, v.position(), 5), dmg, crater);
            else push(v, d.scale(speed * 0.35));
            return true;
         }
         if (!human || t % 2 == 0) push(v, d.scale(speed * (1 - 0.35 * t / ticks)).add(0, 0.08, 0));
         return false;
      });
   }

   private static void crash(Combat c, ServerPlayer p, LivingEntity v, Vec3 at, float dmg, double crater) {
      push(v, new Vec3(0, 0.3, 0));
      if (dmg > 0) hit(c, p, v, dmg);
      if (v instanceof Rival r) r.landed(p);
      ground(c, p, at, crater, v, dmg * 0.4F);
   }

   /** the earth answers: a bowl, a ring that runs out, whoever stands near is lifted off his feet */
   private static void ground(Combat c, ServerPlayer p, Vec3 at, double crater, LivingEntity but, float dmg) {
      if (crater <= 0) return;
      ServerLevel l = p.serverLevel();
      if (crater >= 1.6) Destruction.carve(p, l, at, crater, crater * 0.42, new Vec3(0, -1, 0), true);
      fx(p, but == null ? -1 : but.getId(), at, new Vec3(0, -1, 0), CRASH, (int)(crater * 10));
      snd(l, at, crater >= 5 ? "sky" : crater >= 2.6 ? "heavy" : "stomp", (float)Math.min(3, 0.8 + crater * 0.26), crater >= 5 ? 1 : 1.05F);
      if (dmg > 0.4F) for (LivingEntity o : round(c, p, at, crater * 1.1)) if (o != but) {
         Vec3 d = flat(o.position().subtract(at));
         if (hit(c, p, o, dmg)) shove(o, d.normalize().scale(0.5).add(0, 0.5, 0));
      }
   }

   private static void root(ServerPlayer p, LivingEntity v, int ticks) {
      Combat.slow(p, v, ticks, 6);
      if (v instanceof Mob m) m.getNavigation().stop();
      if (v instanceof Rival r) r.stagger(Math.min(12, ticks));
      if (movable(v)) push(v, new Vec3(0, Math.min(0, v.getDeltaMovement().y), 0));
   }

   /** he hangs where you want him */
   private static void hold(LivingEntity v, Vec3 at) {
      if (!movable(v)) return;
      Vec3 d = at.subtract(v.position());
      double top = v instanceof Player ? 1.1 : 2.6;
      d = d.scale(0.55);
      if (d.length() > top) d = d.normalize().scale(top);
      push(v, d.add(0, 0.08, 0));
      v.fallDistance = 0;
      if (v instanceof Mob m) m.getNavigation().stop();
      if (v instanceof Rival r) r.stagger(4);
   }

   /** gone here, there there. He keeps looking where he looks, unless he is to face somebody */
   static boolean blink(ServerPlayer p, Vec3 want, LivingEntity face) {
      ServerLevel l = p.serverLevel();
      Vec3 old = p.position(), at = null;
      if (p.isPassenger() || !Double.isFinite(want.lengthSqr())) return false;
      search:
      for (double y : new double[]{0, 0.6, 1.1, 2, -0.6, 3})
         for (double q : new double[]{0, 0.25, 0.5, 0.75}) {
            Vec3 w = want.lerp(old, q).add(0, y, 0);
            if (l.isInWorldBounds(net.minecraft.core.BlockPos.containing(w)) && l.getWorldBorder().isWithinBounds(w.x, w.z) && l.noCollision(p, p.getBoundingBox().move(w.subtract(old)).deflate(0.05))) { at = w; break search; }
         }
      if (at == null || at.distanceToSqr(old) < 0.05) return false;
      fx(p, p.getId(), old, at.subtract(old), OUT, 0);
      if (face != null) {
         Vec3 d = mid(face).subtract(at.add(0, p.getEyeHeight(), 0));
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float)Mth.clamp(-Math.toDegrees(Math.atan2(d.y, Math.max(0.1, Math.hypot(d.x, d.z)))), -60, 60);
         p.connection.teleport(at.x, at.y, at.z, yaw, pitch);
         p.setYBodyRot(yaw);
         p.setYHeadRot(yaw);
      } else p.connection.teleport(at.x, at.y, at.z, 0, 0, EnumSet.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT));
      push(p, Vec3.ZERO);
      p.fallDistance = 0;
      Combat c = Combat.players.get(p);
      if (c != null) { c.safeUntil = Math.max(c.safeUntil, p.tickCount + 45); c.facing = way(p); c.path = null; }
      fx(p, p.getId(), at, at.subtract(old), IN, 0);
      snd(l, at, "blink", 0.8F, 1);
      return true;
   }
   private static boolean behind(ServerPlayer p, LivingEntity v, double far) { return blink(p, v.position().add(to(p, v).scale(far + v.getBbWidth() * 0.5)), v); }

   private static void hover(ServerPlayer p, double y) {
      push(p, new Vec3(p.getDeltaMovement().x * 0.5, y, p.getDeltaMovement().z * 0.5));
      p.fallDistance = 0;
      Combat c = Combat.players.get(p);
      if (c != null) c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
   }

   // ------------------------------------------------------------------ time
   static final class Halt {
      LivingEntity who; ServerLevel level; long until; UUID by; float debt; int count; Vec3 speed; Runnable after;
   }
   static final Map<UUID, Halt> HALTS = new LinkedHashMap<>();
   private static final Map<UUID, Long> IMMUNE = new HashMap<>();
   /** on the client: who stands still, and until when; negative = only two ticks of three are taken from him */
   static final Map<Integer, Long> STILL = new HashMap<>(), LAZY = new HashMap<>();
   private static final Map<UUID, Long> SLOWED = new HashMap<>();
   private static final class Pin {
      Entity e; ServerLevel level; Vec3 at, v; long until; boolean grav;
      boolean tick(long now) {
         if (e.isRemoved()) return true;
         if (now >= until) { e.setDeltaMovement(v); e.setNoGravity(grav); e.hurtMarked = true; return true; }
         e.setPos(at);
         e.setDeltaMovement(Vec3.ZERO);
         if (e instanceof PrimedTnt t) t.setFuse(t.getFuse() + 1);
         return false;
      }
   }
   private static final List<Pin> PINS = new ArrayList<>();

   static boolean still(LivingEntity v) { return HALTS.containsKey(v.getUUID()); }

   /** his time stops. A person is let go soon, and cannot be stopped again at once */
   static boolean freeze(Combat c, ServerPlayer p, LivingEntity v, int ticks) {
      long now = p.level().getGameTime();
      if (v == p || Combat.elusive(v)) return false;
      if (v instanceof Player) {
         if (IMMUNE.getOrDefault(v.getUUID(), 0L) > now) return false;
         ticks = Math.min(ticks, 28);
         IMMUNE.put(v.getUUID(), now + ticks + 90);
      }
      Halt h = HALTS.get(v.getUUID());
      if (h == null) {
         h = new Halt();
         h.who = v;
         h.level = p.serverLevel();
         h.by = p.getUUID();
         h.speed = v.getDeltaMovement();
         HALTS.put(v.getUUID(), h);
      }
      h.until = Math.max(h.until, now + ticks);
      if (v instanceof ServerPlayer q) { Combat o = Combat.players.get(q); if (o != null && o.move == Denji.Move.EXECUTION) o.clearAction(); }
      v.setDeltaMovement(Vec3.ZERO);
      v.hurtMarked = true;
      fx(p, v, FREEZE, (int)(h.until - now));
      return true;
   }

   private static void thaw(Halt h) {
      HALTS.remove(h.who.getUUID());
      LivingEntity v = h.who;
      if (v.isRemoved() || !v.isAlive()) return;
      push(v, h.speed.scale(0.4));
      ServerPlayer p = h.level.getServer().getPlayerList().getPlayer(h.by);
      Combat c = p == null ? null : Combat.players.get(p);
      if (p == null || c == null || p.level() != h.level) {
         Denji.NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> v), new Denji.Impact(v.getId(), v.getId(), v.position(), Vec3.ZERO, THAW, 0));
         return;
      }
      fx(p, v, THAW, h.count);
      if (h.debt > 0 && is(c.form)) {
         // everything that was done to him happens now, at once
         float d = Math.min(h.debt, v instanceof Player ? 60 : 200);
         if (h.after != null && !(v instanceof Player) && v.getHealth() > 2) d = Math.min(d, (v.getHealth() - 1) / Ichigo.multiplier(c.form));
         if (Jin.strike(c, p, v, d, 0)) {
            if (h.after != null) h.after.run();
            else shove(v, to(p, v).scale(0.7).add(0, 0.5, 0));
         }
      }
   }
   private static void resume(ServerPlayer p) { for (Halt h : List.copyOf(HALTS.values())) if (h.by.equals(p.getUUID())) thaw(h); for (Pin q : PINS) q.until = 0; }

   /** the whole world round a place */
   private static List<LivingEntity> halt(Combat c, ServerPlayer p, Vec3 at, double range, int ticks) {
      List<LivingEntity> r = new ArrayList<>();
      for (LivingEntity v : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(range), v -> v != p && v.isAlive() && v.distanceToSqr(at) < range * range && !(v instanceof Player q && !enemy(c, p, q)) && !p.isAlliedTo(v)))
         if (r.size() < 80 && freeze(c, p, v, ticks)) r.add(v);
      long now = p.level().getGameTime();
      for (Entity e : p.level().getEntities(p, new AABB(at, at).inflate(range), e -> (e instanceof Projectile || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.item.FallingBlockEntity || e instanceof PrimedTnt) && !e.isRemoved())) {
         if (PINS.size() > 160 || PINS.stream().anyMatch(q -> q.e == e)) continue;
         Pin q = new Pin();
         q.e = e; q.level = p.serverLevel(); q.at = e.position(); q.v = e.getDeltaMovement(); q.until = now + ticks; q.grav = e.isNoGravity();
         e.setNoGravity(true);
         e.setDeltaMovement(Vec3.ZERO);
         e.hurtMarked = true;
         PINS.add(q);
      }
      fx(p, -1, at, new Vec3(range, 0, 0), HALT, ticks);
      return r;
   }

   @SubscribeEvent
   public static void living(LivingEvent.LivingTickEvent e) {
      LivingEntity v = e.getEntity();
      if (v.level().isClientSide) {
         if (STILL.isEmpty() && LAZY.isEmpty()) return;
         long now = v.level().getGameTime();
         if (STILL.getOrDefault(v.getId(), 0L) > now || LAZY.getOrDefault(v.getId(), 0L) > now && now % 3 != 0) e.setCanceled(true);
         return;
      }
      if (HALTS.isEmpty() && SLOWED.isEmpty()) return;
      if (still(v)) { e.setCanceled(true); return; }
      Long s = SLOWED.get(v.getUUID());
      if (s == null) return;
      long now = v.level().getGameTime();
      if (s <= now) SLOWED.remove(v.getUUID());
      else if (now % 3 != 0) e.setCanceled(true);
   }

   /** his own fire, not the world's: a little every half second, and it goes out by itself */
   private static void burn(Combat c, ServerPlayer p, LivingEntity v, int ticks) {
      fx(p, v, HUNT, ticks);
      job(p.serverLevel(), t -> { if (!v.isAlive() || t > ticks || !present(c, p)) return true; if (t % 10 == 5) hit(c, p, v, 1); return false; });
   }

   private static void lazy(ServerPlayer p, LivingEntity v, int ticks) {
      if (v instanceof Player) { Combat.slow(p, v, ticks, 3); v.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 2, false, false)); return; }
      Long old = SLOWED.put(v.getUUID(), p.level().getGameTime() + ticks);
      if (old == null || old - p.level().getGameTime() < 4) fx(p, v, SLOW, ticks + 6);
   }

   // ------------------------------------------------------------------ things that fly on their own
   private interface Met { /** true = it goes on */ boolean at(LivingEntity v, Vec3 where); }

   /** straight on; kind: 0 air, 1 silence, 2 crescent, 3 burning crescent, 4 strip of paper */
   private static void bolt(Combat c, ServerPlayer p, Vec3 from, Vec3 dir, double speed, int ticks, double wide, int kind, Met met, Consumer<Vec3> end) {
      Vec3 d = dir.normalize().scale(speed);
      Set<Integer> seen = new HashSet<>();
      ServerLevel l = p.serverLevel();
      fx(p, -1, from, d, BOLT, ticks | kind << 8);
      job(l, t -> {
         if (!present(c, p)) return true;
         Vec3 a = from.add(d.scale(t - 1)), b = from.add(d.scale(t));
         BlockHitResult h = l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
         boolean wall = h.getType() == HitResult.Type.BLOCK;
         for (LivingEntity v : along(c, p, a, wall ? h.getLocation() : b, wide)) if (seen.add(v.getId()) && !met.at(v, mid(v))) { fx(p, -1, mid(v), d, END, kind); return true; }
         for (Projectile x : l.getEntitiesOfClass(Projectile.class, new AABB(a, b).inflate(wide), x -> x.getOwner() != p)) x.discard();   // what comes the other way is swept out of the air
         if (wall || t >= ticks) { Vec3 at = wall ? h.getLocation() : b; fx(p, -1, at, d, END, kind | (wall ? 16 : 0)); if (end != null && wall) end.accept(at); return true; }
         return false;
      });
   }

   /** after him, wherever he goes; kind: 0 paper, 1 the wooden sword, 2 a sword of light, 3 a chain */
   private static void seek(Combat c, ServerPlayer p, Vec3 from, LivingEntity v, int ticks, int kind, Runnable there) {
      fx(p, v.getId(), from, Vec3.ZERO, SWORD, ticks | kind << 8);
      later(c, p, ticks, () -> { if (v.isAlive() && v.level() == p.level()) there.run(); });
   }

   /** what flies at him turns round and goes home */
   private static int reflect(Combat c, ServerPlayer p, double range) {
      int n = 0;
      for (Projectile x : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(range), x -> x.getOwner() != p && x.isAlive() && x.getDeltaMovement().lengthSqr() > 0.01)) {
         Vec3 at = x.position();
         if (x.getDeltaMovement().dot(mid(p).subtract(at)) < 0) continue;
         Entity home = x.getOwner();
         Vec3 d = (home != null && home.level() == p.level() ? home.position().add(0, home.getBbHeight() * 0.6, 0).subtract(at) : x.getDeltaMovement().scale(-1)).normalize();
         x.setOwner(p);
         x.setDeltaMovement(d.scale(2.1));
         if (x instanceof AbstractHurtingProjectile f) { f.xPower = d.x * 0.1; f.yPower = d.y * 0.1; f.zPower = d.z * 0.1; }
         x.hasImpulse = true;
         x.hurtMarked = true;
         fx(p, -1, at, d, REFLECT, 0);
         snd(p.level(), at, "reflect", 0.9F, 1);
         n++;
      }
      return n;
   }

   // ------------------------------------------------------------------ somebody strikes at him
   /** true = this blow has been dealt with */
   static boolean avoid(LivingAttackEvent e) {
      if (still(e.getEntity()) && !(e.getSource().getEntity() instanceof ServerPlayer)) { /* a stopped man can still be hurt by the world */ }
      if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
      Combat c = Combat.players.get(p);
      if (c == null || !is(c.form) || Saga.busy(p)) return false;
      Entity d = e.getSource().getDirectEntity();
      if (!(d instanceof LivingEntity) && !(d instanceof Projectile)) return false;
      LivingEntity by = e.getSource().getEntity() instanceof LivingEntity l && l != p ? l : null;
      if (d instanceof LivingEntity l && still(l)) { e.setCanceled(true); return true; }
      Body b = body(c);
      Vec3 face = way(p), from = flat(d.position().subtract(p.position())).normalize();
      boolean seen = from.dot(face) > 0.1;
      // the finger
      if (c.form == 63 && (c.move == Denji.Move.SIGNATURE && c.age <= 18 || c.move == Denji.Move.CROSS && c.age <= 7) && seen && by != null) {
         e.setCanceled(true);
         Vec3 tip = p.position().add(face.scale(1.05)).add(0, 1.4, 0);
         if (d instanceof Projectile) { reflect(c, p, 3.4); return true; }
         fx(p, by.getId(), tip, from, STOP, 0);
         snd(p, "stop", 1.1F, 1);
         if (by.distanceToSqr(p) < 36 && enemy(c, p, by)) {
            b.caught = by.getId();
            if (c.move == Denji.Move.SIGNATURE) { freeze(c, p, by, 9); c.age = 17; }
            else root(p, by, 14);
         }
         c.energy = Math.min(100, c.energy + 14);
         c.gain(p, 25);
         c.sync(p);
         return true;
      }
      // the paper that is a mirror
      if (c.form == 64 && p.tickCount < b.wardUntil && b.ward == 64 && by != null) {
         e.setCanceled(true);
         fx(p, by.getId(), p.position().add(from.scale(1.2)).add(0, 1.3, 0), from, SHIELD, 64);
         snd(p, "reflect", 1, 0.9F);
         if (d instanceof Projectile) reflect(c, p, 3.4);
         else if (enemy(c, p, by) && hit(c, p, by, Math.min(24, 5 + e.getAmount() * 1.6F))) { mark(c, p, by, 1); shove(by, from.scale(1.1).add(0, 0.4, 0)); }
         c.counterUntil = p.tickCount + 24;
         if (--b.charges <= 0) b.wardUntil = -1;
         c.sync(p);
         return true;
      }
      // the swords that go round him
      if (armed(c.form) && p.tickCount < b.wardUntil && b.ward == c.form && b.charges > 0) {
         e.setCanceled(true);
         b.charges--;
         fx(p, by == null ? -1 : by.getId(), p.position().add(from.scale(1.3)).add(0, 1.2, 0), from, SHIELD, c.form);
         snd(p, c.form == 65 ? "woodhit" : "steelhit", 1, 1.2F);
         if (d instanceof Projectile) reflect(c, p, 3.4);
         else if (by != null && c.form == 67 && enemy(c, p, by)) seek(c, p, p.position().add(0, 2.4, 0), by, 5, 2, () -> hit(c, p, by, 7));
         c.counterUntil = p.tickCount + 20;
         c.sync(p);
         return true;
      }
      // he tilts his head
      if (c.form == 63 && c.move == Denji.Move.IDLE && by != null && p.tickCount >= b.tiltReady && c.energy >= 10 && c.thrownAt < 0 && p.tickCount >= c.parriedUntil) {
         e.setCanceled(true);
         b.tiltReady = p.tickCount + 55;
         c.energy -= 10;
         c.begin(p, p.getRandom().nextBoolean() ? Denji.Move.DODGE_LEFT : Denji.Move.DODGE_RIGHT);
         b.stand = true;
         push(p, new Vec3(0, Math.min(0, p.getDeltaMovement().y), 0));
         c.counterUntil = p.tickCount + 26;
         fx(p, by.getId(), p.getEyePosition(), from, TILT, 0);
         c.sync(p);
         return true;
      }
      return false;
   }

   static void began(Combat c, ServerPlayer p, Denji.Move m) {
      Body b = body(c);
      b.stand = false;
      b.prey = null;
      b.many.clear();
      if (m != Denji.Move.CROSS && m != Denji.Move.SIGNATURE) b.caught = -1;
      if (m == Denji.Move.DASH) push(p, new Vec3(p.getDeltaMovement().x * 0.3, Math.max(0, p.getDeltaMovement().y), p.getDeltaMovement().z * 0.3));
      if (m.dodge()) push(p, c.form == 68 ? Vec3.ZERO : c.facing.scale(c.form == 63 ? 0.62 : 0.89).add(0, Math.min(0, p.getDeltaMovement().y), 0));
      if (m == Denji.Move.GUARD) snd(p, c.form == 65 ? "wood" : c.form == 67 ? "steel" : "whoosh", 0.4F, 1.2F);
   }

   /** what a foe has stuck to him */
   private static void mark(Combat c, ServerPlayer p, LivingEntity v, int n) {
      int k = Math.min(8, body(c).marks.merge(v.getUUID(), n, Integer::sum));
      body(c).marks.put(v.getUUID(), k);
      fx(p, v, CHARM, k);
   }
   private static boolean tear(Combat c, ServerPlayer p, LivingEntity v) {
      Integer k = body(c).marks.remove(v.getUUID());
      if (k == null || !v.isAlive()) return false;
      fx(p, v, BLAST, k);
      snd(v, "detonate", 0.7F + 0.08F * k, 1.1F - 0.03F * k);
      if (hit(c, p, v, 3.2F * k)) shove(v, to(p, v).scale(0.25 + 0.06 * k).add(0, 0.25 + 0.05 * k, 0));
      return true;
   }
   private static void tearAll(Combat c, ServerPlayer p, double range) {
      for (UUID id : List.copyOf(body(c).marks.keySet())) if (p.serverLevel().getEntity(id) instanceof LivingEntity v && v.distanceToSqr(p) < range * range) tear(c, p, v);
   }

   private static void field(Combat c, ServerPlayer p, Supplier<Vec3> at, double range, int ticks, int kind, java.util.function.BiConsumer<LivingEntity, Integer> each, Runnable end) {
      fx(p, -1, at.get(), new Vec3(range, 0, 0), FIELD, ticks | kind << 12);
      job(p.serverLevel(), t -> {
         if (!present(c, p)) return true;
         for (LivingEntity v : round(c, p, at.get(), range)) each.accept(v, t);
         if (t < ticks) return false;
         if (end != null) end.run();
         return true;
      });
   }

   // ------------------------------------------------------------------ the clockwork
   private static boolean hot(int t, int... at) { for (int a : at) if (a == t) return true; return false; }
   private static LivingEntity first(List<LivingEntity> l) { return l.isEmpty() ? null : l.get(0); }

   /** every tick he is who he is, whatever he does */
   static void pulse(Combat c, ServerPlayer p) {
      if (!is(c.form)) return;
      Body b = body(c);
      if (c.form == 68 && p.tickCount % 4 == 0 && !(c.move == Denji.Move.SIGNATURE && c.age >= 8)) {
         Map<Integer, Vec3> o = new HashMap<>();
         for (LivingEntity v : round(c, p, p.position(), 18)) if (o.size() < 24) o.put(v.getId(), v.position());
         b.past.addLast(new Snap(p.position(), p.getHealth(), o));
         while (b.past.size() > 20) b.past.removeFirst();
      } else if (c.form != 68 && !b.past.isEmpty()) b.past.clear();
      if (p.tickCount % 100 == 0) {
         b.marks.keySet().removeIf(id -> !(p.serverLevel().getEntity(id) instanceof LivingEntity v) || !v.isAlive());
         b.open.values().removeIf(x -> x < p.tickCount);
      }
   }

   static boolean intercept(Combat c, ServerPlayer p, int t) { return is(c.form) && step(c, p, t); }

   static boolean step(Combat c, ServerPlayer p, int t) {
      Denji.Move m = c.move;
      Body b = body(c);
      if (m == Denji.Move.SHIFT) { rite(c, p, t); return true; }
      if (m == Denji.Move.EXECUTION) { finish(c, p, b, t); return true; }
      if (m == Denji.Move.PARRY) return true;
      if (m.dodge()) { slip(c, p, b, t); return true; }
      if (m.clip.startsWith("slash") && t == Combat.contactTime(m) - 2 || t == 5 && (m == Denji.Move.COUNTER || m == Denji.Move.WAVE)) {
         String s = switch (c.form) { case 63 -> "whoosh"; case 64 -> "charm"; case 65 -> "wood"; case 66 -> "gust"; case 67 -> "steel"; default -> "whoosh"; };
         snd(p, s, 0.62F, 1.05F);
      }
      second(c, p, m, t);
      switch (c.form) {
         case 63 -> calm(c, p, b, m, t);
         case 64 -> seals(c, p, b, m, t);
         case 65 -> wood(c, p, b, m, t);
         case 66 -> loose(c, p, b, m, t);
         case 67 -> swords(c, p, b, m, t);
         default -> king(c, p, b, m, t);
      }
      return true;
   }

   private static void slip(Combat c, ServerPlayer p, Body b, int t) {
      if (b.stand) return;
      if (c.form == 68) {
         if (t == 1) blink(p, p.position().add(c.facing.scale(5.5)), null);
         return;
      }
      if (t == 1 && c.form == 64) { fx(p, -1, p.position(), Vec3.ZERO, TWIN, 64); snd(p, "charm", 0.5F, 1.2F); }
      if (t >= 2 && t <= 6 && !p.horizontalCollision) {
         double k = new double[]{0.84, 0.77, 0.56, 0.35, 0.15}[t - 2] * (c.form == 63 ? 0.72 : c.form == 66 ? 1.15 : 1);
         push(p, c.facing.scale(k).add(0, Math.min(0, p.getDeltaMovement().y), 0));
      }
   }

   // ------------------------------------------------------------------ the seal gives way
   private static void rite(Combat c, ServerPlayer p, int t) {
      int f = c.target;
      if (!is(f)) return;
      int at = REVEAL[f - 63];
      c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);
      if (t < at) {
         if (p.onGround()) push(p, new Vec3(0, 0, 0));
         if (t % 6 == 0) for (LivingEntity v : round(c, p, p.position(), 4 + t * 0.15)) { Combat.slow(p, v, 14, f >= 66 ? 3 : 1); if (f == 66) shove(v, to(p, v).scale(0.16)); }
      }
      if (t != at) return;
      c.form = f;
      c.nextForm = f;
      c.sprint(p);
      Body b = body(c);
      b.wardUntil = -1;
      double r = 4.5 + (f - 63) * 0.9;
      for (LivingEntity v : round(c, p, p.position(), r)) {
         if (f == 68) freeze(c, p, v, 24);
         else shove(v, to(p, v).scale(f == 63 ? 0.25 : 0.95).add(0, f == 63 ? 0 : 0.42, 0));
      }
      if (f >= 66) Destruction.carve(p, p.serverLevel(), floor(p.serverLevel(), p.position().add(way(p).scale(-4)), 4), 1.6, 0.8, new Vec3(0, -1, 0), true);
      c.sync(p);
   }

   // ================================================================== 63: his hands stay in his pockets
   private static void calm(Combat c, ServerPlayer p, Body b, Denji.Move m, int t) {
      Vec3 w = way(p);
      switch (m) {
         case SLASH1 -> { if (t == 4) { LivingEntity v = first(front(c, p, 4.4, 1.6, 0.1)); if (v != null && hit(c, p, v, 7)) { fx(p, v.getId(), mid(v), w, FLICK, 0); shove(v, w.scale(0.12).add(0, 0.04, 0)); } } }
         case SLASH2 -> { if (t == 4) for (LivingEntity v : front(c, p, 4, 2.4, -0.1)) if (hit(c, p, v, 6)) shove(v, w.scale(0.06)); }
         case SLASH3 -> { if (t == 7) { LivingEntity v = first(front(c, p, 4.4, 1.5, 0.1)); if (v != null && hit(c, p, v, 10)) { root(p, v, 24); b.open.put(v.getUUID(), p.tickCount + 60); fx(p, v, MARK, 24); } } }
         case SLASH4 -> { if (t == 5) for (LivingEntity v : front(c, p, 4.2, 1.8, 0.05)) if (hit(c, p, v, 6)) shove(v, new Vec3(0, 0.12, 0)); }
         case SLASH5 -> { if (t == 9) { LivingEntity v = first(front(c, p, 4.8, 1.7, 0.05)); if (v != null) { fx(p, v.getId(), mid(v), w, FLICK, 2); if (send(c, p, v, 16, w.add(0, 0.13, 0), 2.35, 14, 8, 2.6)) snd(v, "flick", 1.2F, 1); } } }
         case COUNTER -> { if (t == 7) for (LivingEntity v : front(c, p, 4.8, 1.8, 0)) { fx(p, v.getId(), mid(v), w, SHOVE, 1); send(c, p, v, 20, w.add(0, 0.1, 0), 2.0, 10, 6, 2); snd(v, "palm", 1, 1); } }
         case DASH -> { if (t == 3) { LivingEntity v = prey(c, p, 14); snd(p, "step", 0.8F, 1); if (v != null) behind(p, v, 1.7); else blink(p, p.position().add(w.scale(9)), null); } }
         case WAVE -> {
            if (t == 9) {
               snd(p, "gust", 1, 1);
               bolt(c, p, p.getEyePosition().add(0, -0.3, 0).add(w.scale(0.8)), aim(c, p, 28), 1.8, 16, 1.0, 0, (v, at) -> { if (hit(c, p, v, 12)) shove(v, w.scale(1.45).add(0, 0.3, 0)); snd(v, "palm", 0.9F, 1.1F); return false; }, null);
            }
         }
         case CROSS -> {
            if (t == 7) { b.prey = b.caught >= 0 && p.level().getEntity(b.caught) instanceof LivingEntity x ? x : first(front(c, p, 4.6, 1.7, 0.1)); if (b.prey != null) { fx(p, b.prey.getId(), p.position().add(w.scale(1.1)).add(0, 1.4, 0), w, STOP, 1); snd(p, "stop", 0.8F, 1.1F); hit(c, p, b.prey, 5); } }
            if (b.prey != null && t >= 7 && t < 13) hold(b.prey, p.position().add(w.scale(1.5)).add(0, (t - 7) * 0.2, 0));
            if (t == 13 && b.prey != null) { Vec3 d = w.scale(-1).add(right(w).scale(0.35)).add(0, 0.42, 0); fx(p, b.prey.getId(), mid(b.prey), d, SHOVE, 0); send(c, p, b.prey, b.caught >= 0 ? 22 : 15, d, 1.7, 10, 9, 2.6); snd(p, "gust", 1, 0.9F); }
         }
         case BURST -> {
            if (t == 10) {
               Vec3 at = p.position();
               snd(p, "gravity", 0.9F, 1.1F);
               for (LivingEntity v : round(c, p, at, 7)) hit(c, p, v, 7);
               field(c, p, () -> at, 7, 44, 0, (v, k) -> { if (k % 5 == 1) { Combat.slow(p, v, 12, 5); if (v instanceof Rival r) r.stagger(5); } if (movable(v) && !v.onGround()) push(v, new Vec3(v.getDeltaMovement().x * 0.4, -0.9, v.getDeltaMovement().z * 0.4)); if (k % 14 == 0) hit(c, p, v, 2.5F); }, null);
            }
         }
         case GRIP -> {
            if (t == 6 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
               fx(p, v, HOLD, 22);
               snd(p, "lift", 0.9F, 1);
               if (hit(c, p, v, 5)) job(p.serverLevel(), k -> {
                  if (!present(c, p) || !v.isAlive() || k > 22 || k > 4 && c.move != Denji.Move.GRIP && c.move != Denji.Move.IDLE) return true;
                  hold(v, p.position().add(way(p).scale(2.1)).add(0, 0.55, 0));
                  return false;
               });
            }
         }
         case SMASH -> {
            if (t == 13) {
               snd(p, "stomp", 0.9F, 1.1F);
               LivingEntity v = prey(c, p, 13);
               fissure(c, p, p.position().add(w.scale(1.2)), v == null ? w : to(p, v), v == null ? 9 : (int)Math.min(12, flat(v.position().subtract(p.position())).length()), 1.5, 1.3, 17, 0.95, false);
            }
         }
         case LUNGE -> {
            if (t == 3) { b.prey = prey(c, p, 13); if (b.prey != null) behind(p, b.prey, 1.4); else push(p, w.scale(0.9)); }
            if (t == 6) { LivingEntity v = b.prey != null ? b.prey : first(front(c, p, 4.4, 1.6, 0)); if (v != null && v.distanceToSqr(p) < 30 && hit(c, p, v, 11)) { snd(v, "tap", 1, 0.9F); root(p, v, 16); b.open.put(v.getUUID(), p.tickCount + 90); fx(p, v, MARK, 90); } }
         }
         case FLURRY -> {
            if (hot(t, 4, 7, 10, 13, 16)) {
               List<LivingEntity> l = front(c, p, 4.8, 2.4, -0.2);
               for (LivingEntity v : l.subList(0, Math.min(3, l.size()))) if (hit(c, p, v, 2)) { root(p, v, 8); if (!b.many.contains(v)) b.many.add(v); fx(p, v, MARK, 24 - t); }
            }
            if (t == 21) { snd(p, "flick", 1, 1.1F); for (LivingEntity v : List.copyOf(b.many)) if (v.isAlive() && v.distanceToSqr(p) < 400) { fx(p, v, BLAST, 5); snd(v, "detonate", 0.8F, 1.2F); if (hit(c, p, v, 15)) shove(v, to(p, v).scale(0.9).add(0, 0.5, 0)); } }
         }
         case SIGNATURE -> {
            if (t <= 18) { reflect(c, p, 3.4); if (t == 2) fx(p, -1, p.position().add(w.scale(1.05)).add(0, 1.4, 0), w, SHIELD, 63); }
            if (t == 21) {
               LivingEntity v = b.caught >= 0 && p.level().getEntity(b.caught) instanceof LivingEntity x && x.isAlive() ? x : first(front(c, p, 5.2, 1.8, 0.1));
               if (v != null) {
                  Halt h = HALTS.get(v.getUUID());
                  if (h != null) { h.speed = Vec3.ZERO; thaw(h); }
                  fx(p, v.getId(), mid(v), w, FLICK, 3);
                  snd(v, "flick", 1.3F, 0.8F);
                  snd(v, "heavy", 1.1F, 1);
                  send(c, p, v, b.caught >= 0 ? 30 : 19, w.add(0, 0.12, 0), 2.9, 18, 12, 3.6);
               } else snd(p, "flick", 0.8F, 1);
               b.caught = -1;
            }
         }
         case ULTIMATE -> {
            if (t == 11) { b.aim = floor(p.serverLevel(), spot(c, p, 20), 10); fx(p, -1, b.aim, w, PALM, 17 | 65 << 8); snd(p, "charge", 0.9F, 0.9F); }
            if (t >= 17 && t < 28 && b.aim != Vec3.ZERO) for (LivingEntity v : round(c, p, b.aim, 6.5)) Combat.slow(p, v, 6, 5);
            if (t == 28) palm(c, p, b.aim, 6.5, 32, 5);
         }
         default -> {}
      }
   }

   private static Vec3 aim(Combat c, ServerPlayer p, double range) {
      LivingEntity v = prey(c, p, range);
      return v == null ? p.getLookAngle() : mid(v).subtract(p.getEyePosition().add(0, -0.3, 0)).normalize();
   }

   private static void palm(Combat c, ServerPlayer p, Vec3 at, double r, float dmg, double crater) {
      snd(p.level(), at, "palm", 2, 0.7F);
      for (LivingEntity v : round(c, p, at, r)) if (hit(c, p, v, dmg)) shove(v, flat(v.position().subtract(at)).normalize().scale(0.35).add(0, 0.65, 0));
      ground(c, p, at, crater, null, 0);
   }

   /** the crack that runs through the earth and throws up whoever stands on it */
   private static void fissure(Combat c, ServerPlayer p, Vec3 from, Vec3 d, int far, double wide, double deep, float dmg, double up, boolean open) {
      ServerLevel l = p.serverLevel();
      Set<Integer> seen = new HashSet<>();
      Vec3[] at = {floor(l, from, 3)};
      fx(p, -1, at[0], d.scale(far), INK, open ? 1 : 0);
      job(l, t -> {
         if (!present(c, p)) return true;
         for (int i = 0; i < 2; i++) {
            Vec3 n = floor(l, at[0].add(d).add(0, 1.2, 0), 4);
            at[0] = n;
            for (LivingEntity v : round(c, p, n, wide)) if (Math.abs(v.getY() - n.y) < 2.4 && seen.add(v.getId())) {
               fx(p, v.getId(), v.position(), new Vec3(0, 1, 0), ERUPT, open ? 1 : 0);
               snd(v, "fissure", 0.9F, 1);
               if (hit(c, p, v, dmg)) { shove(v, d.scale(0.2).add(0, up, 0)); Flow.window(c, p, v, 5); }
            }
            if (open && (t * 2 + i) % 3 == 0) Destruction.carve(p, l, n, 1.7, deep, new Vec3(0, -1, 0), true);
         }
         if (t * 2 < far) return false;
         if (!open) { fx(p, -1, at[0], new Vec3(0, 1, 0), ERUPT, 2); Destruction.carve(p, l, at[0], 1.9, deep, new Vec3(0, -1, 0), true); }
         return true;
      });
   }

   // ================================================================== 64: paper and cinnabar
   private static void seals(Combat c, ServerPlayer p, Body b, Denji.Move m, int t) {
      Vec3 w = way(p);
      switch (m) {
         case SLASH1 -> { if (t == 4) { LivingEntity v = first(front(c, p, 4.6, 1.7, 0.05)); if (v != null && hit(c, p, v, 6)) { mark(c, p, v, 1); snd(v, "charm", 0.8F, 1); } } }
         case SLASH2 -> { if (t == 4) for (LivingEntity v : front(c, p, 4.6, 2.8, -0.1)) if (hit(c, p, v, 7)) mark(c, p, v, 1); }
         case SLASH3 -> { if (t == 7) for (int i = -1; i <= 1; i++) bolt(c, p, p.position().add(0, 1.3, 0), w.add(right(w).scale(i * 0.24)), 1.3, 9, 0.6, 4, (v, at) -> { if (hit(c, p, v, 6)) mark(c, p, v, 1); return false; }, null); }
         case SLASH4 -> { if (t == 5) for (LivingEntity v : front(c, p, 4.6, 2, 0)) if (hit(c, p, v, 6)) { mark(c, p, v, 1); snd(v, "seal", 0.7F, 1.3F); shove(v, new Vec3(0, 0.12, 0)); } }
         case SLASH5 -> { if (t == 9) { snd(p, "seal", 1, 1.1F); for (LivingEntity v : front(c, p, 5, 2.6, 0)) if (hit(c, p, v, 9)) { mark(c, p, v, 1); shove(v, w.scale(0.9).add(0, 0.35, 0)); } tearAll(c, p, 22); } }
         case COUNTER -> { if (t == 7) { fx(p, -1, p.position().add(w.scale(1.6)), w, SHIELD, 1); snd(p, "seal", 1, 1); for (LivingEntity v : front(c, p, 5.2, 2.6, 0)) { mark(c, p, v, 2); send(c, p, v, 17, w.add(0, 0.12, 0), 1.7, 8, 5, 1.8); } } }
         case DASH -> {
            if (t == 3) {
               Vec3 trap = p.position();
               if (blink(p, trap.add(w.scale(9)), null)) {
                  snd(p, "charm", 0.8F, 0.9F);
                  boolean[] shut = {false};
                  field(c, p, () -> trap, 2.3, 70, 5, (v, k) -> { if (!shut[0]) { shut[0] = true; root(p, v, 34); mark(c, p, v, 2); fx(p, v, CHAIN, 34); snd(v, "chain", 1, 1); hit(c, p, v, 4); } }, null);
               }
            }
         }
         case WAVE -> {
            if (t == 9) bolt(c, p, p.position().add(0, 1.3, 0).add(w.scale(0.9)), aim(c, p, 28), 1.35, 20, 1.1, 1, (v, at) -> { if (hit(c, p, v, 10)) hush(p, v); mark(c, p, v, 1); snd(v, "seal", 1, 0.9F); return false; }, null);
         }
         case CROSS -> {
            if (t == 7) {
               LivingEntity v = prey(c, p, 14);
               if (v != null) for (LivingEntity o : round(c, p, v.position(), 5)) if (b.many.size() < 4) { b.many.add(o); fx(p, o, CHAIN, 26); root(p, o, 26); snd(o, "chain", 1, 1); hit(c, p, o, 5); }
            }
            if (t > 7 && t < 13) for (LivingEntity v : b.many) hold(v, v.position().add(0, 0.12, 0));
            if (t == 13) for (LivingEntity v : b.many) if (v.isAlive()) { snd(v, "seal", 1, 0.9F); fx(p, v, BLAST, 3); if (hit(c, p, v, 14)) { mark(c, p, v, 2); shove(v, to(v, p).scale(Math.min(1.3, v.distanceTo(p) * 0.16)).add(0, 0.25, 0)); } }
         }
         case BURST -> {
            if (t == 9) {
               Vec3 at = p.position();
               snd(p, "seal", 1.2F, 0.8F);
               field(c, p, () -> at, 9, 80, 2, (v, k) -> {
                  double r = flat(v.position().subtract(at)).length();
                  if (r > 7.2 && r < 8.8) { shove(v, flat(at.subtract(v.position())).normalize().scale(0.75).add(0, 0.12, 0)); if (k % 6 == 0) { hit(c, p, v, 3); snd(v, "reflect", 0.5F, 1.2F); } }
                  if (k % 16 == 8) { hit(c, p, v, 3); mark(c, p, v, 1); }
               }, null);
            }
         }
         case GRIP -> {
            if (t == 5 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
               List<LivingEntity> l = round(c, p, v.position(), 9);
               l.sort(java.util.Comparator.comparingDouble(v::distanceToSqr));
               b.linked.clear();
               for (LivingEntity o : l.subList(0, Math.min(4, l.size()))) {
                  b.linked.add(o.getUUID());
                  fx(p, v.getId(), o.position(), Vec3.ZERO, LINK, o.getId());
                  mark(c, p, o, 1);
                  if (o != v) shove(o, to(o, v).scale(Math.min(1, o.distanceTo(v) * 0.14)).add(0, 0.2, 0));
               }
               b.linkUntil = p.tickCount + 170;
               snd(v, "chain", 1, 0.9F);
               if (hit(c, p, v, 6)) shove(v, to(v, p).scale(Math.min(1.5, v.distanceTo(p) * 0.18)).add(0, 0.24, 0));
            }
         }
         case SMASH -> {
            if (t == 5) { b.aim = floor(p.serverLevel(), spot(c, p, 11), 8); fx(p, -1, b.aim, w, STAMP, 8 | 40 << 8); }
            if (t == 13) { snd(p.level(), b.aim, "seal", 1.6F, 0.6F); for (LivingEntity v : round(c, p, b.aim, 4)) if (hit(c, p, v, 21)) { root(p, v, 22); mark(c, p, v, 2); } ground(c, p, b.aim, 3, null, 0); }
         }
         case LUNGE -> {
            if (t >= 2 && t <= 5) push(p, w.scale(1.15).add(0, Math.min(0.02, p.getDeltaMovement().y), 0));
            if (t == 6) { snd(p, "crack", 1, 1); if (p.getHealth() > 6 && !p.isCreative()) p.setHealth(p.getHealth() - 2); for (LivingEntity v : front(c, p, 4.8, 1.9, 0)) { fx(p, v.getId(), mid(v), w, BLAST, 4); send(c, p, v, 18, w.add(0, 0.1, 0), 1.9, 9, 7, 2.4); mark(c, p, v, 1); } }
         }
         case FLURRY -> {
            if (hot(t, 4, 7, 10, 13, 16)) {
               List<LivingEntity> l = round(c, p, p.position().add(w.scale(5)), 7);
               l.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
               for (LivingEntity v : l.subList(0, Math.min(3, l.size()))) seek(c, p, p.position().add(right(w).scale(t % 2 == 0 ? 0.7 : -0.7)).add(0, 1.4, 0), v, 4, 0, () -> { if (hit(c, p, v, 3)) mark(c, p, v, 1); });
               snd(p, "charm", 0.6F, 1.1F);
            }
            if (t == 22) tearAll(c, p, 24);
         }
         case SIGNATURE -> { if (t == 3) { b.ward = 64; b.charges = 3; b.wardUntil = p.tickCount + 80; fx(p, p.getId(), p.position(), w, ORBIT, 80 | 64 << 8); snd(p, "charm", 1, 0.8F); } }
         case ULTIMATE -> {
            if (t == 12) { b.aim = floor(p.serverLevel(), spot(c, p, 18), 8); fx(p, -1, b.aim, w, CAGE, 48); snd(p, "seal", 1.4F, 0.7F); }
            if (t == 14) for (LivingEntity v : round(c, p, b.aim, 5.5)) { freeze(c, p, v, 46); hit(c, p, v, 22); mark(c, p, v, 2); }
            if (t == 14) { Vec3 at = b.aim; later(c, p, 46, () -> { snd(p.level(), at, "sky", 1.6F, 1.1F); fx(p, -1, at, w, BLAST, 12); ground(c, p, at, 4, null, 0); }); }
         }
         default -> {}
      }
   }

   /** for a while he has neither breath nor art */
   private static void hush(ServerPlayer p, LivingEntity v) {
      fx(p, v, MARK, 60);
      if (v instanceof ServerPlayer q) {
         Combat o = Combat.players.get(q);
         if (o != null) {
            o.energy = Math.max(0, o.energy - 35);
            o.drive = Math.max(0, o.drive - 15);
            for (int i = 0; i < o.readyAt.length; i++) if (i != 6) o.readyAt[i] = Math.max(o.readyAt[i], q.tickCount + 45);
            o.sync(q);
         }
      } else {
         root(p, v, 22);
         v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2, false, false), p);
      }
   }

   // ================================================================== 65: Jingke
   private static void wood(Combat c, ServerPlayer p, Body b, Denji.Move m, int t) {
      Vec3 w = way(p);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1 -> { if (t == 4) for (LivingEntity v : front(c, p, 5.4, 3, -0.1)) if (hit(c, p, v, 7)) shove(v, right(w).scale(0.25)); }
         case SLASH2 -> { if (t == 4) for (LivingEntity v : front(c, p, 5.4, 3, -0.1)) if (hit(c, p, v, 8)) shove(v, right(w).scale(-0.25)); }
         case SLASH3 -> {
            if (t == 7) {
               snd(p, "fly", 0.8F, 1);
               fx(p, -1, p.position().add(0, 1.2, 0), w.scale(10), TRAIL, 0x100 | 10);
               Set<Integer> out = new HashSet<>(), back = new HashSet<>();
               job(l, k -> {
                  if (!present(c, p) || k > 10) return true;
                  double r = k <= 5 ? k * 2 : (10 - k) * 2;
                  for (LivingEntity v : along(c, p, p.position().add(0, 1.1, 0).add(w.scale(Math.max(0, r - 2))), p.position().add(0, 1.1, 0).add(w.scale(r + 0.5)), 0.9)) if ((k <= 5 ? out : back).add(v.getId())) if (hit(c, p, v, 6) && k > 5) shove(v, w.scale(-0.45).add(0, 0.12, 0));
                  return false;
               });
            }
         }
         case SLASH4 -> { if (t == 5) { LivingEntity v = prey(c, p, 10); if (v != null) { fx(p, v, ERUPT, 4); if (hit(c, p, v, 9)) { shove(v, new Vec3(0, 0.88, 0)); Flow.window(c, p, v, 4); } } } }
         case SLASH5 -> { if (t == 9) line(c, p, p.position().add(0, 1.1, 0), w, 13, 1.1, 7, 17, 1.0); }
         case COUNTER -> { if (t == 7) { List<LivingEntity> v = front(c, p, 5.6, 2.2, 0); Vec3 a = p.position(); if (!v.isEmpty()) { blink(p, a.add(w.scale(Math.min(8, v.get(0).distanceTo(p) + 3))), null); snd(p, "draw", 1, 1); } line(c, p, a.add(0, 1.1, 0), w, 8, 1.4, 4, 21, 0.9); } }
         case DASH -> { if (t == 4) { Vec3 a = p.position(); double far = Math.min(10, a.distanceTo(p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(w.scale(10)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().subtract(0, p.getEyeHeight(), 0))); snd(p, "draw", 0.9F, 1.1F); if (blink(p, a.add(w.scale(Math.max(1, far - 0.6))), null)) line(c, p, a.add(0, 1.1, 0), w, (int)far + 1, 1.3, 5, 11, 0.3); } }
         case WAVE -> { if (t == 9) { snd(p, "fly", 1, 0.9F); bolt(c, p, p.position().add(0, 1.1, 0), aim(c, p, 28), 1.7, 15, 1.6, 2, (v, at) -> { hit(c, p, v, 12); return true; }, null); } }
         case CROSS -> {
            if (t == 7 || t == 13) { for (LivingEntity v : front(c, p, 6.2, 3, -0.1)) if (hit(c, p, v, t == 7 ? 9 : 10) && t == 7) root(p, v, 10); snd(p, "wood", 0.8F, 1.1F); }
            if (t == 13) { LivingEntity v = prey(c, p, 9); if (v != null) { Vec3 q = v.position().add(to(p, v).scale(2.4)); fx(p, v.getId(), q, to(v, p).scale(-1), TWIN, 65); later(c, p, 3, () -> { if (hit(c, p, v, 9)) shove(v, w.scale(-0.3).add(0, 0.55, 0)); }); } }
         }
         case BURST -> { if (t == 8) shield(c, p, b, 65, 4); }
         case GRIP -> {
            if (t == 5 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
               snd(p, "fly", 0.9F, 1.2F);
               seek(c, p, p.position().add(0, 1.3, 0), v, 4, 1, () -> { if (hit(c, p, v, 9)) job(l, k -> { if (!v.isAlive() || k > 9) return true; Vec3 q = p.position().add(way(p).scale(2.2)); if (movable(v)) { Vec3 d = q.subtract(v.position()); push(v, d.scale(0.34).add(0, 0.1, 0)); } return false; }); });
            }
         }
         case SMASH -> {
            if (t == 13) {
               LivingEntity n = prey(c, p, 11);
               Vec3 d = n == null ? w : to(p, n), a = p.position().add(d.scale(1.4));
               fx(p, -1, a.add(0, 0.2, 0), d.scale(11), LINE, 2);
               snd(p, "heavy", 1, 1.15F);
               for (LivingEntity v : along(c, p, a.add(0, 1, 0), a.add(d.scale(10)).add(0, 1, 0), 1.2)) if (hit(c, p, v, 22)) shove(v, d.scale(0.35).add(0, 0.55, 0));
               for (int i = 0; i < 5; i++) Destruction.carve(p, l, floor(l, a.add(d.scale(i * 2.1)), 3), 1.5, 1.4, new Vec3(0, -1, 0), true);
            }
         }
         case LUNGE -> { if (t == 2) b.from = p.position(); if (t >= 3 && t <= 5) push(p, w.scale(1.5).add(0, Math.min(0.02, p.getDeltaMovement().y), 0)); if (t == 6) { fx(p, -1, p.position().add(0, 1.2, 0), w.scale(8), LINE, 3); snd(p, "draw", 0.8F, 1.25F); for (LivingEntity v : along(c, p, b.from.add(0, 1.1, 0), p.position().add(0, 1.1, 0).add(w.scale(7)), 0.7)) if (hit(c, p, v, 15)) { root(p, v, 8); shove(v, w.scale(0.5)); } } }
         case FLURRY -> { if (hot(t, 4, 7, 10, 13, 19)) { snd(p, "wood", 0.7F, 1.0F + t * 0.02F); for (LivingEntity v : front(c, p, 5.8, 3, -0.1)) if (hit(c, p, v, t == 19 ? 11 : 4)) { if (t == 19) shove(v, w.scale(1.1).add(0, 0.42, 0)); else root(p, v, 5); } } }
         case SIGNATURE -> {
            if (t == 11) {
               fx(p, p.getId(), p.position(), w, ORBIT, 110 | 1 << 8);
               snd(p, "fly", 1, 0.8F);
               Vec3[] at = {p.position().add(0, 2.6, 0)};
               job(l, k -> {
                  if (!present(c, p) || k > 110) return true;
                  if (k % 11 == 0) {
                     List<LivingEntity> o = round(c, p, p.position(), 15);
                     o.removeIf(v -> !p.hasLineOfSight(v));
                     o.sort(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(at[0]) * (v.getId() == c.lockId ? 0.1 : 1)));
                     if (!o.isEmpty()) { LivingEntity v = o.get(0); seek(c, p, at[0], v, 7, 1, () -> { if (hit(c, p, v, 5.5F)) shove(v, new Vec3(0, 0.16, 0)); }); at[0] = mid(v).add(p.getRandom().nextGaussian() * 1.6, 2, p.getRandom().nextGaussian() * 1.6); }
                  }
                  return false;
               });
            }
         }
         case ULTIMATE -> {
            if (hot(t, 9, 16, 24)) { b.aim = floor(l, spot(c, p, 22), 8); fx(p, -1, b.aim, t == 9 ? right(w) : t == 16 ? right(w).scale(-1) : w, GIANT, t == 24 ? 65 << 8 | 2 : 65 << 8 | (t == 9 ? 0 : 1)); snd(p, "fly", 1.1F, 0.65F); }
            if (hot(t, 13, 20, 28)) { boolean e = t == 28; for (LivingEntity v : round(c, p, b.aim, 5.2)) if (hit(c, p, v, e ? 22 : 11)) { if (e) shove(v, new Vec3(0, 0.7, 0)); else root(p, v, 7); } snd(p.level(), b.aim, "woodhit", 1.4F, 0.6F); if (e) ground(c, p, b.aim, 4, null, 0); }
         }
         default -> {}
      }
   }

   /** the cut is made; only afterwards does the world notice */
   private static void line(Combat c, ServerPlayer p, Vec3 a, Vec3 d, double far, double wide, int wait, float dmg, double force) {
      List<LivingEntity> hit = along(c, p, a, a.add(d.scale(far)), wide);
      fx(p, -1, a, d.scale(far), LINE, wait << 8);
      for (LivingEntity v : hit) root(p, v, wait + 2);
      later(c, p, wait, () -> { snd(p, "sheath", 0.8F, 1.1F); for (LivingEntity v : hit) if (v.isAlive() && hit(c, p, v, dmg)) shove(v, d.scale(force).add(0, force * 0.42, 0)); });
   }

   private static void shield(Combat c, ServerPlayer p, Body b, int kind, int n) {
      b.ward = kind;
      b.charges = n;
      b.wardUntil = p.tickCount + 110;
      fx(p, p.getId(), p.position(), way(p), ORBIT, 110 | kind << 8);
      snd(p, kind == 65 ? "fly" : "swords", 1, 1);
      job(p.serverLevel(), k -> {
         if (!present(c, p) || c.form != kind || b.charges <= 0 || p.tickCount >= b.wardUntil) { b.wardUntil = -1; if (present(c, p)) fx(p, p.getId(), p.position(), Vec3.ZERO, ORBIT, 0); return true; }
         if (k % 10 == 0) for (LivingEntity v : round(c, p, p.position(), 3.4)) if (hit(c, p, v, 3)) shove(v, to(p, v).scale(0.4).add(0, 0.12, 0));
         return false;
      });
   }

   // ================================================================== 66: nothing holds it back
   private static void loose(Combat c, ServerPlayer p, Body b, Denji.Move m, int t) {
      Vec3 w = way(p);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1 -> { if (t == 4) for (LivingEntity v : front(c, p, 4.6, 1.9, 0)) if (hit(c, p, v, 6)) shove(v, w.scale(0.1)); }
         case SLASH2 -> { if (t == 4) for (LivingEntity v : front(c, p, 4.6, 2.3, -0.1)) if (hit(c, p, v, 6)) shove(v, w.scale(0.06)); }
         case SLASH3 -> { if (t == 5) for (LivingEntity v : round(c, p, p.position(), 4.6)) if (hit(c, p, v, 7)) shove(v, to(p, v).scale(0.1)); }
         case SLASH4 -> { if (t == 5) for (LivingEntity v : front(c, p, 4.4, 1.9, 0)) if (hit(c, p, v, 7)) shove(v, new Vec3(0, 0.14, 0)); }
         case SLASH5 -> { if (t == 9) { List<LivingEntity> f = front(c, p, 5, 2.3, 0); for (LivingEntity v : f) if (v.onGround()) { if (hit(c, p, v, 17)) shove(v, w.scale(1.5).add(0, 0.45, 0)); } else send(c, p, v, 17, w.scale(0.45).add(0, -1, 0), 2.4, 14, 9, 3); ground(c, p, floor(l, p.position().add(w.scale(2)), 4), 2, null, 0); } }
         case COUNTER -> { if (t == 7) for (LivingEntity v : front(c, p, 5, 2, 0)) { fx(p, v.getId(), mid(v), w, SHOVE, 2); send(c, p, v, 23, w.add(0, 0.12, 0), 2.5, 11, 9, 3); snd(v, "bones", 1, 0.9F); } }
         case DASH -> {
            if (t == 1) snd(p, "whoosh", 1, 0.85F);
            if (t <= 5) { push(p, w.scale(t <= 3 ? 1.85 : 1).add(0, Math.max(-0.1, Math.min(0.1, p.getLookAngle().y * 0.6)), 0)); for (LivingEntity v : round(c, p, p.position(), 2)) if (c.struck.add(v.getId()) && hit(c, p, v, 7)) shove(v, w.scale(0.9).add(0, 0.4, 0)); }
         }
         case WAVE -> {
            if (t == 9) {
               snd(p, "roar", 1, 1);
               bolt(c, p, p.position().add(0, 1.2, 0), aim(c, p, 26), 2.1, 11, 2.0, 5, (v, at) -> { if (hit(c, p, v, 13)) shove(v, w.scale(1.6).add(0, 0.36, 0)); return true; }, at -> { for (double q = 0; q < 3; q++) Destruction.carve(p, l, at.add(w.scale(q)), 2, 1.1, w, false); });
            }
         }
         case CROSS -> {
            if (t == 3) push(p, w.scale(0.85));
            if (t == 7) { b.many.addAll(front(c, p, 4.4, 2, 0)); for (LivingEntity v : b.many) if (hit(c, p, v, 9)) { shove(v, w.scale(0.12).add(0, 0.42, 0)); snd(v, "bones", 0.7F, 1.2F); } }
            if (t == 13) for (LivingEntity v : front(c, p, 5, 2.4, 0)) send(c, p, v, 16, w.scale(1).add(0, -0.12, 0), 2.0, 9, 8, 2.6);
         }
         case BURST -> { if (hot(t, 6, 12, 18)) { int i = t / 6 - 1; double r = 5 + i * 3; Vec3 at = floor(l, p.position(), 3); ground(c, p, at, new double[]{1.3, 1.5, 3}[i], null, 0); fx(p, -1, at, new Vec3(r, 0, 0), ERUPT, 3); for (LivingEntity v : round(c, p, at, r)) if (Math.abs(v.getY() - p.getY()) < 3 && hit(c, p, v, i == 2 ? 12 : 5)) shove(v, to(p, v).scale(i == 2 ? 0.7 : 0.1).add(0, 0.38 + i * 0.22, 0)); } }
         case GRIP -> {
            if (t == 3 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) { b.prey = v; fx(p, v, HOLD, 9); snd(p, "gravity", 0.9F, 1.3F); }
            if (b.prey != null && t > 3 && t < 11) hold(b.prey, p.position().add(w.scale(1.5)).add(0, t > 7 ? 1.1 : 0.4, 0));
            if (t == 7 && b.prey != null) hit(c, p, b.prey, 5);
            if (t == 11 && b.prey != null && b.prey.distanceToSqr(p) < 40) send(c, p, b.prey, 17, w.scale(0.4).add(0, -1, 0), 2.4, 8, 6, 3.2);
         }
         case SMASH -> { if (t == 13) { snd(p, "heavy", 1.2F, 0.9F); LivingEntity v = prey(c, p, 15); fissure(c, p, p.position().add(w.scale(1.6)), v == null ? w : to(p, v), 14, 2.1, 1.8, 21, 0.9, true); } }
         case LUNGE -> {
            if (t == 2) b.prey = prey(c, p, 13);
            if (t == 5 && b.prey != null) { Vec3 a = p.position(), d = to(p, b.prey); blink(p, b.prey.position().subtract(d.scale(1.6 + b.prey.getBbWidth() * 0.5)), b.prey); fx(p, -1, a.add(0, 1.2, 0), p.position().subtract(a), RIVER, 66 << 8 | 6); }
            else if (t >= 3 && t <= 5) push(p, w.scale(1.4));
            if (t == 6) { snd(p, "thunder", 1, 1); for (LivingEntity v : b.prey != null ? List.of(b.prey) : front(c, p, 4.8, 1.8, 0)) if (v.distanceToSqr(p) < 30) { Vec3 d = to(p, v); fx(p, v.getId(), mid(v), d, SHOVE, 3); send(c, p, v, 18, d.add(0, 0.1, 0), 2.3, 10, 8, 2.6); } }
         }
         case FLURRY -> { if (hot(t, 4, 7, 10, 13, 16, 19)) { boolean e = t == 19; for (LivingEntity v : front(c, p, 4.9, 2.4, -0.1)) if (e) send(c, p, v, 13, w.add(0, 0.14, 0), 2.2, 10, 8, 2.8); else if (hit(c, p, v, 4)) { root(p, v, 4); shove(v, w.scale(0.2).add(0, 0.05, 0)); } if (!e && t % 2 == 0) push(p, w.scale(0.3)); } }
         case SIGNATURE -> {
            if (t == 3) c.untouchable = Math.max(c.untouchable, p.tickCount + 9);
            if (t == 9) snd(p, "blaze", 1, 1);
            if (t == 11) { for (LivingEntity v : front(c, p, 5, 2.4, -0.1)) if (hit(c, p, v, 15)) { burn(c, p, v, 60); fling(c, p, v, new Vec3(0, 1, 0), 1.5, 6, 0, 0); Flow.window(c, p, v, 5); b.prey = v; } }
            if (t == 12 && b.prey != null) { push(p, new Vec3(0, 1.25, 0)); c.safeUntil = p.tickCount + 60; }
         }
         case ULTIMATE -> {
            if (t == 12) { b.aim = floor(l, spot(c, p, 14), 6); fx(p, -1, b.aim, w, COLUMN, 66 << 8 | 22); snd(p, "gravity", 1.4F, 0.7F); b.many.addAll(round(c, p, b.aim, 9)); }
            if (t >= 14 && t < 34) { int i = 0; for (LivingEntity v : b.many) if (v.isAlive()) { double a = i++ * 2.4; hold(v, b.aim.add(Math.cos(a) * Math.min(3, i * 0.6), Math.min(5.5, (t - 13) * 0.5), Math.sin(a) * Math.min(3, i * 0.6))); if (t == 20 || t == 26) hit(c, p, v, 5); } }
            if (t == 34) { for (LivingEntity v : b.many) if (v.isAlive()) send(c, p, v, 9, new Vec3(0, -1, 0), 3.2, 12, 15, 1.4); Vec3 at = b.aim; later(c, p, 2, () -> ground(c, p, at, 6, null, 0)); }
         }
         default -> {}
      }
   }

   // ================================================================== 67: a sky full of swords
   private static void swords(Combat c, ServerPlayer p, Body b, Denji.Move m, int t) {
      Vec3 w = way(p);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1, SLASH2 -> { if (t == 4) { double s = m == Denji.Move.SLASH1 ? 1 : -1; for (LivingEntity v : front(c, p, 5.6, 3, -0.1)) if (hit(c, p, v, 7)) shove(v, right(w).scale(0.2 * s)); LivingEntity v = prey(c, p, 11); if (v != null) seek(c, p, p.position().add(right(w).scale(1.6 * s)).add(0, 2.2, 0), v, 5, 2, () -> hit(c, p, v, 3)); } }
         case SLASH3 -> { if (t == 7) for (LivingEntity v : round(c, p, p.position(), 5)) if (hit(c, p, v, 11)) shove(v, to(p, v).scale(0.45).add(0, 0.2, 0)); }
         case SLASH4 -> { if (t == 5) { LivingEntity v = prey(c, p, 11); if (v != null) { fx(p, v, ERUPT, 5); if (hit(c, p, v, 9)) { shove(v, new Vec3(0, 0.95, 0)); Flow.window(c, p, v, 4); } } } }
         case SLASH5 -> { if (t == 9) { LivingEntity v = prey(c, p, 12); snd(p, "swords", 0.8F, 1.2F); if (v != null) for (int i = 0; i < 3; i++) { int k = i; Vec3 q = v.position().add(Math.cos(i * 2.09) * 5, 4, Math.sin(i * 2.09) * 5); seek(c, p, q, v, 4 + i, 2, () -> { if (hit(c, p, v, 6.5F) && k == 2) shove(v, w.scale(1.2).add(0, 0.45, 0)); }); } } }
         case COUNTER -> { if (t == 7) for (LivingEntity v : front(c, p, 6, 2.8, 0)) { send(c, p, v, 20, w.add(0, 0.16, 0), 1.7, 8, 6, 2); seek(c, p, p.position().add(0, 3, 0), v, 7, 2, () -> hit(c, p, v, 4)); } }
         case DASH -> {
            if (t == 1) { snd(p, "fly", 1, 1); fx(p, p.getId(), p.position(), w, TRAIL, 0x200 | 40); }
            Vec3 d = p.getLookAngle();
            push(p, new Vec3(d.x, Mth.clamp(d.y, -0.7, 0.62), d.z).normalize().scale(t < 5 ? 0.6 + t * 0.12 : 1.12).add(0, t < 4 && p.onGround() ? 0.22 : 0, 0));
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);
            for (LivingEntity v : round(c, p, p.position(), 1.9)) if (Math.abs(v.getY() - p.getY()) < 2.2 && c.struck.add(v.getId()) && hit(c, p, v, 8)) shove(v, w.scale(0.8).add(0, 0.42, 0));
            if (p.horizontalCollision && t > 6 || p.isInWater()) c.age = Math.max(c.age, 39);
         }
         case WAVE -> { if (t == 9) { snd(p, "blaze", 0.9F, 1.1F); bolt(c, p, p.position().add(0, 1.2, 0), aim(c, p, 30), 1.55, 18, 2.0, 3, (v, at) -> { if (hit(c, p, v, 12)) burn(c, p, v, 80); return true; }, at -> ground(c, p, at, 1.6, null, 0)); } }
         case CROSS -> { if (t == 7 || t == 13) { LivingEntity n = prey(c, p, 10); Vec3 at = n == null ? p.position().add(w.scale(4)) : n.position(); fx(p, n == null ? -1 : n.getId(), at.add(0, 1.1, 0), t == 7 ? right(w) : right(w).scale(-1), RIFT, 67 << 8 | (t == 13 ? 1 : 0)); snd(p, "steel", 1, 1); for (LivingEntity v : round(c, p, at, 2.8)) if (hit(c, p, v, t == 7 ? 9 : 14)) { if (t == 7) root(p, v, 8); else shove(v, w.scale(0.5).add(0, 0.5, 0)); } } }
         case BURST -> { if (t == 8) shield(c, p, b, 67, 4); }
         case GRIP -> {
            if (t == 5 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
               snd(p, "chain", 1, 1.1F);
               seek(c, p, p.position().add(0, 1.4, 0), v, 4, 3, () -> { if (hit(c, p, v, 7)) job(l, k -> { if (!v.isAlive() || k > 10 || !present(c, p)) return true; if (movable(v)) push(v, p.position().add(way(p).scale(2.4)).add(0, 0.5, 0).subtract(v.position()).scale(0.34).add(0, 0.08, 0)); return false; }); });
            }
         }
         case SMASH -> {
            if (t == 6) { b.aim = floor(l, spot(c, p, 14), 8); fx(p, -1, b.aim, w, GIANT, 67 << 8 | 2); snd(p, "fly", 1, 0.6F); }
            if (t == 13) { for (LivingEntity v : round(c, p, b.aim, 4.6)) if (hit(c, p, v, 22)) shove(v, flat(v.position().subtract(b.aim)).normalize().scale(0.5).add(0, 0.6, 0)); ground(c, p, b.aim, 3.4, null, 0); }
         }
         case LUNGE -> { if (t == 2) { b.from = p.position(); LivingEntity v = prey(c, p, 14); b.aim = v == null ? w : mid(v).subtract(mid(p)).normalize(); snd(p, "fly", 1, 1.2F); } if (t >= 3 && t <= 6) push(p, b.aim.scale(1.9)); if (t == 7) { fx(p, -1, b.from.add(0, 1.1, 0), p.position().subtract(b.from), RIVER, 67 << 8 | 8); for (LivingEntity v : along(c, p, b.from.add(0, 1, 0), p.position().add(0, 1, 0).add(b.aim.scale(2.5)), 1.2)) if (hit(c, p, v, 16)) shove(v, w.scale(0.9).add(0, 0.4, 0)); push(p, b.aim.scale(0.4)); } }
         case FLURRY -> {
            if (t == 4) { b.many.addAll(round(c, p, p.position().add(w.scale(4)), 5.5)); snd(p, "steel", 0.6F, 1.4F); }
            if (hot(t, 19, 20, 21, 22)) { boolean e = t == 22; for (LivingEntity v : b.many) if (v.isAlive()) { fx(p, v, RIFT, 67 << 8 | (t - 19)); if (hit(c, p, v, e ? 10 : 5) && e) shove(v, to(p, v).scale(0.8).add(0, 0.5, 0)); } if (t == 19) snd(p, "swords", 1, 1.3F); }
         }
         case SIGNATURE -> {
            if (t == 4) { fx(p, p.getId(), p.position(), w, ORBIT, 8 | 2 << 8); snd(p, "swords", 0.9F, 1); }
            if (t == 11) for (int i = 0; i < 8; i++) { int k = i; later(c, p, 1 + i * 2, () -> { List<LivingEntity> o = round(c, p, p.position(), 17); o.removeIf(v -> !p.hasLineOfSight(v)); o.sort(java.util.Comparator.comparingDouble(v -> v.getId() == c.lockId ? 0 : p.distanceToSqr(v))); if (o.isEmpty()) return; LivingEntity v = o.get(k % Math.min(3, o.size())); double a = k * 0.785; Vec3 h = right(way(p)); seek(c, p, p.position().add(h.scale(Math.cos(a) * 1.9)).add(0, 1.6 + Math.sin(a) * 1.9, 0), v, 7, 2, () -> hit(c, p, v, 4)); }); }
         }
         case ULTIMATE -> {
            if (t == 13) {
               Vec3 at = floor(l, spot(c, p, 22), 10);
               snd(p.level(), at, "rain", 2, 1);
               field(c, p, () -> at, 9, 32, 3, (v, k) -> { if (k > 5 && (k + v.getId()) % 5 == 0) { if (hit(c, p, v, 5)) Combat.slow(p, v, 10, 3); } }, () -> { for (LivingEntity v : round(c, p, at, 9)) if (hit(c, p, v, 14)) shove(v, new Vec3(0, 0.7, 0)); ground(c, p, at, 4.6, null, 0); });
            }
         }
         default -> {}
      }
   }

   // ================================================================== 68: the world does as he says
   private static void king(Combat c, ServerPlayer p, Body b, Denji.Move m, int t) {
      Vec3 w = way(p);
      ServerLevel l = p.serverLevel();
      switch (m) {
         case SLASH1 -> { if (t == 4) { LivingEntity n = prey(c, p, 9); Vec3 at = n == null ? p.position().add(w.scale(4)) : n.position(); fx(p, n == null ? -1 : n.getId(), at.add(0, 1.1, 0), right(w), RIFT, 68 << 8); snd(l, at, "cutspace", 0.8F, 1.15F); for (LivingEntity v : round(c, p, at, 2.2)) if (hit(c, p, v, 8)) shove(v, w.scale(0.2)); } }
         case SLASH2 -> { if (t == 4) { LivingEntity v = prey(c, p, 9); if (v != null) { fx(p, v.getId(), mid(v), w, FLICK, 4); if (hit(c, p, v, 8)) root(p, v, 6); } } }
         case SLASH3 -> { if (t == 7) { snd(p, "gravity", 0.7F, 1.4F); for (LivingEntity v : front(c, p, 8, 3, 0)) { fx(p, v.getId(), mid(v), right(w), SHOVE, 4); send(c, p, v, 11, right(w).add(w.scale(0.2)).add(0, 0.12, 0), 1.6, 6, 5, 1.6); } } }
         case SLASH4 -> { if (t == 5) { LivingEntity n = prey(c, p, 10); Vec3 at = n == null ? p.position().add(w.scale(3)) : n.position(); fx(p, -1, at, new Vec3(3, 0, 0), COLUMN, 68 << 8 | 12); snd(l, at, "lift", 0.9F, 1); for (LivingEntity v : round(c, p, at, 3.2)) if (hit(c, p, v, 9)) { shove(v, new Vec3(0, 1.05, 0)); Flow.window(c, p, v, 4); } } }
         case SLASH5 -> { if (t == 7) { LivingEntity v = prey(c, p, 13); b.prey = v; if (v != null) { Vec3 d = to(p, v); fx(p, v.getId(), v.position().add(d.scale(2.3)).add(0, 1.2, 0), d.scale(-1), PORTAL, 1); fx(p, -1, p.position().add(w.scale(1.3)).add(0, 1.3, 0), w, PORTAL, 0); snd(v, "portal", 1, 1); } } if (t == 9 && b.prey != null && hit(c, p, b.prey, 18)) { snd(b.prey, "bones", 1, 1); shove(b.prey, to(b.prey, p).scale(Math.min(1.7, 0.5 + p.distanceTo(b.prey) * 0.12)).add(0, 0.5, 0)); } }
         case COUNTER -> { if (t == 7) for (LivingEntity v : front(c, p, 7, 2.6, 0)) { freeze(c, p, v, 14); send(c, p, v, 21, w.add(0, 0.15, 0), 2.1, 10, 7, 2.4); snd(v, "halt", 0.7F, 1.3F); } }
         case DASH -> { if (t == 3) { LivingEntity v = c.lockId >= 0 ? prey(c, p, 26) : null; if (v != null) behind(p, v, 1.9); else { Vec3 a = p.getEyePosition(), z = point(p, 24); blink(p, z.subtract(p.getLookAngle().scale(0.8)).subtract(0, z.y < a.y - 0.5 ? 0 : p.getEyeHeight() * 0.8, 0), null); } } }
         case WAVE -> {
            if (t == 9) {
               Vec3 a = p.position().add(0, 1.2, 0), d = aim(c, p, 18);
               fx(p, -1, a, d.scale(16), RIFT, 68 << 8 | 9);
               snd(p, "cutspace", 1, 0.8F);
               for (LivingEntity v : along(c, p, a, a.add(d.scale(16)), 2)) if (hit(c, p, v, 13)) { fx(p, v.getId(), mid(v), d, PORTAL, 2); Vec3 q = p.position().add(w.scale(2.6)); if (movable(v) && !(v instanceof Player) && l.noCollision(v, v.getBoundingBox().move(q.subtract(v.position())))) { v.teleportTo(q.x, q.y, q.z); root(p, v, 14); } else shove(v, to(v, p).scale(1.3).add(0, 0.2, 0)); }
            }
         }
         case CROSS -> {
            if (t == 5) { b.prey = prey(c, p, 13); if (b.prey != null) { Vec3 d = to(p, b.prey); fx(p, b.prey.getId(), b.prey.position().add(d.scale(2.2)), d.scale(-1), TWIN, 68); snd(b.prey, "appear", 1, 1); } }
            if ((t == 7 || t == 13) && b.prey != null && b.prey.isAlive()) { LivingEntity v = b.prey; fx(p, v.getId(), mid(v), t == 7 ? w : right(w), RIFT, 68 << 8 | 1); if (hit(c, p, v, t == 7 ? 10 : 15)) { if (t == 7) root(p, v, 8); else shove(v, right(w).scale(0.8).add(0, 0.6, 0)); } }
         }
         case BURST -> {
            if (t == 8) {
               Vec3 at = floor(l, spot(c, p, 12), 6);
               snd(l, at, "tick", 1.2F, 0.8F);
               field(c, p, () -> at, 8, 110, 4, (v, k) -> { lazy(p, v, 6); if (k % 28 == 1) hit(c, p, v, 4); }, null);
               job(l, k -> { if (k > 110) return true; for (Projectile x : l.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(8), x -> x.getOwner() != p)) if (x.getDeltaMovement().length() > 0.22) { x.setDeltaMovement(x.getDeltaMovement().normalize().scale(0.18)); x.hurtMarked = true; } return false; });
            }
         }
         case GRIP -> {
            if (t == 6) {
               Vec3 at = p.level().getEntity(c.target) instanceof LivingEntity v ? mid(v).add(0, 0.8, 0) : p.getEyePosition().add(w.scale(6));
               fx(p, -1, at, w, HOLE, 34);
               snd(l, at, "hole", 1.4F, 1);
               job(l, k -> {
                  if (!present(c, p)) return true;
                  for (LivingEntity v : round(c, p, at.subtract(0, 1, 0), 8.5)) { if (movable(v)) { Vec3 d = at.subtract(mid(v)); double r = Math.max(0.4, d.length()); push(v, v.getDeltaMovement().scale(0.6).add(d.normalize().scale(Math.min(0.55, 1.5 / r)))); } if (k % 7 == 0) hit(c, p, v, 2.5F); if (k == 34 && hit(c, p, v, 11)) shove(v, mid(v).subtract(at).normalize().scale(1.1).add(0, 0.4, 0)); }
                  return k >= 34;
               });
            }
         }
         case SMASH -> {
            if (t == 6) { b.aim = floor(l, spot(c, p, 18), 10); fx(p, -1, b.aim, new Vec3(4.2, 0, 0), COLUMN, 67 << 8 | 30); snd(l, b.aim, "gravity", 1.2F, 0.7F); }
            if (t == 13) { for (LivingEntity v : round(c, p, b.aim, 4.4)) if (hit(c, p, v, 22) && movable(v)) push(v, new Vec3(0, -2, 0)); ground(c, p, b.aim, 4.2, null, 0); Vec3 at = b.aim; field(c, p, () -> at, 4.4, 30, 1, (v, k) -> { Combat.slow(p, v, 6, 6); if (movable(v)) push(v, new Vec3(0, -1, 0)); if (k % 10 == 0) hit(c, p, v, 2); }, null); }
         }
         case LUNGE -> {
            if (t == 3) { b.prey = prey(c, p, 15); if (b.prey != null) { freeze(c, p, b.prey, 8); snd(b.prey, "tick", 1, 1.2F); } }
            if (t == 5) { if (b.prey != null) behind(p, b.prey, 1.7); else blink(p, p.position().add(w.scale(8)), null); }
            if (t == 6 && b.prey != null) { Vec3 d = way(p); fx(p, b.prey.getId(), mid(b.prey), d, RIFT, 68 << 8 | 2); send(c, p, b.prey, 17, d.add(0, 0.14, 0), 1.9, 9, 7, 2.2); }
         }
         case FLURRY -> {
            if (t == 3) { LivingEntity n = prey(c, p, 11); if (n != null) for (LivingEntity v : round(c, p, n.position(), 3.4)) { b.many.add(v); freeze(c, p, v, 18); } if (n != null) snd(n, "halt", 0.8F, 1.3F); }
            if (hot(t, 4, 7, 10, 13, 16)) for (LivingEntity v : b.many) if (v.isAlive()) { fx(p, v.getId(), mid(v), Vec3.ZERO, RIFT, 68 << 8 | 3 + t % 4); hit(c, p, v, t == 16 ? 10 : 4.5F); }
            if (t == 21) for (LivingEntity v : b.many) snd(v, "shatter", 0.8F, 1.2F);
         }
         case SIGNATURE -> {
            if (t == 8) { snd(p, "rewind", 1.2F, 1); fx(p, p.getId(), p.position(), Vec3.ZERO, REWIND, b.past.size()); }
            if (t == 12 && !b.past.isEmpty()) {
               Snap s = b.past.peekFirst();
               for (Map.Entry<Integer, Vec3> e : s.others().entrySet()) if (l.getEntity(e.getKey()) instanceof LivingEntity v && enemy(c, p, v) && v.distanceToSqr(p) < 900 && v.distanceToSqr(e.getValue()) < 900) {
                  hit(c, p, v, 8);
                  if (!(v instanceof Player) && movable(v)) { fx(p, v.getId(), v.position(), e.getValue().subtract(v.position()), REWIND, 0); v.teleportTo(e.getValue().x, e.getValue().y, e.getValue().z); }
                  root(p, v, 20);
               }
               if (s.health() > p.getHealth()) p.setHealth(Math.min(s.health(), p.getHealth() + 10));
               p.clearFire();
               blink(p, s.at(), null);
               b.past.clear();
            }
         }
         case ULTIMATE -> {
            if (t == 13) {
               snd(p, "halt", 1.6F, 1);
               Vec3 at = p.position();
               List<LivingEntity> all = halt(c, p, at, 24, 105);
               for (LivingEntity v : all) if (enemy(c, p, v)) hit(c, p, v, 12);
               later(c, p, 99, () -> { fx(p, -1, at, new Vec3(24, 0, 0), RESUME, 0); snd(p, "resume", 1.6F, 1); });
               for (int i = 1; i < 5; i++) later(c, p, i * 20, () -> snd(p, "tick", 0.7F, 1));
            }
         }
         default -> {}
      }
   }

   // ================================================================== Ç
   private static LivingEntity mark(Combat c, ServerPlayer p) { return p.level().getEntity(c.target) instanceof LivingEntity v && v.getUUID().equals(c.finishId) && v.isAlive() && v.distanceToSqr(p) < 6400 ? v : null; }
   /** until the last blow he is left his last breath */
   private static boolean chip(Combat c, ServerPlayer p, LivingEntity v, float dmg) {
      if (!(v instanceof Player) && !still(v)) dmg = Math.min(dmg, Math.max(0.1F, (v.getHealth() - 1) / Ichigo.multiplier(c.form)));
      return hit(c, p, v, dmg);
   }
   private static void over(Combat c, ServerPlayer p) {
      resume(p);
      c.move = Denji.Move.IDLE;
      c.age = 0;
      c.target = -1;
      c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
      c.sync(p);
   }
   /** he found the gap */
   private static boolean slipped(Combat c, ServerPlayer p, LivingEntity v) {
      if (v instanceof Rival r && p.getRandom().nextFloat() < r.reads(Script.FINISHER)) {
         FLUNG.remove(v.getUUID());
         r.answered(p, p.getRandom().nextBoolean() ? 1 : -1);
      } else if (!(v instanceof ServerPlayer q && (Combat.slipping(q) || Combat.defending(q, p)))) return false;
      c.finisherReady = p.tickCount + 120;
      snd(v, "dodge", 1, 1);
      over(c, p);
      return true;
   }

   private static void finish(Combat c, ServerPlayer p, Body b, int t) {
      int f = c.form, end = BEATS[f - 63][BEATS[f - 63].length - 1];
      LivingEntity v = mark(c, p);
      if (v == null && t < end) { over(c, p); return; }
      c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
      p.fallDistance = 0;
      if (t == 1) snd(p, "charge", 1, 1);
      if (v == null || t > end + 1) { if (f == 63 || f == 66 || f == 67) if (!p.onGround() && p.getDeltaMovement().y < -0.55) push(p, new Vec3(0, -0.55, 0)); return; }
      Vec3 w = to(p, v);
      ServerLevel l = p.serverLevel();
      if (t == 2 && f != 68 && p.distanceTo(v) > (f == 64 ? 6 : f == 65 ? 5 : 2.6)) blink(p, v.position().subtract(w.scale(f == 64 ? 4.5 : f == 65 ? 4 : 1.8 + v.getBbWidth() * 0.5)), v);
      switch (f) {
         case 63 -> {
            if (t < 8) root(p, v, 4);
            if (t == 8) { b.aim = w; fx(p, v.getId(), mid(v), w, FLICK, 3); snd(v, "tap", 1.2F, 0.7F); snd(v, "heavy", 1, 1.2F); chip(c, p, v, 6); fling(c, p, v, w.add(0, 0.07, 0), 2.7, 13, 0, 0); }
            if (t == 15) { FLUNG.remove(v.getUUID()); blink(p, v.position().add(b.aim.scale(5)), v); }
            if (t > 15 && t < 20) shove(v, p.position().add(way(p).scale(1.5)).subtract(v.position()).scale(1.0 / (21 - t)).add(0, 0.08, 0));
            if (t == 20) { if (slipped(c, p, v)) return; snd(v, "stop", 1.2F, 0.8F); fx(p, v.getId(), mid(v), way(p), STOP, 1); chip(c, p, v, 6); }
            if (t >= 20 && t < 28) hold(v, p.position().add(way(p).scale(1.25)).add(0, 0.5, 0));
            if (t == 28) { snd(p, "gust", 1.2F, 0.9F); chip(c, p, v, 5); fling(c, p, v, new Vec3(0, 1, 0), 2.5, 8, 0, 0); }
            if (t == 36) { FLUNG.remove(v.getUUID()); blink(p, v.position().add(way(p).scale(-1.1)).add(0, 1.6, 0), v); b.from = p.position(); }
            if (t >= 36 && t < 46) { hover(p, 0.085); hold(v, p.position().add(way(p).scale(1.2)).add(0, -0.9, 0)); }
            if (t == 42 && slipped(c, p, v)) return;
            if (t == 46) { fx(p, v.getId(), mid(v), new Vec3(0, -1, 0), FLICK, 3); snd(v, "flick", 2, 0.6F); snd(v, "sky", 1.6F, 1.1F); hit(c, p, v, 9); fling(c, p, v, new Vec3(0, -1, 0), 3.6, 16, 27, 8); push(p, new Vec3(0, 0.25, 0)); }
         }
         case 64 -> {
            if (t == 1) b.from = v.position();
            if (t >= 4 && t < 72) hold(v, b.from.add(0, Math.min(2.2, t * 0.09), 0));
            for (int i = 0; i < 8; i++) if (t == 6 + i * 4) { fx(p, v, CAGE, 0x1000 | i << 8 | 72 - t); snd(v, i % 2 == 0 ? "chain" : "seal", 1, 0.9F + i * 0.05F); chip(c, p, v, 2.4F); }
            if (t == 38) { fx(p, v.getId(), b.from, w, SKY, 64 << 8 | 40); snd(p, "dao", 1.3F, 1.1F); }
            if (t == 46) blink(p, v.position().subtract(w.scale(1.5 + v.getBbWidth() * 0.5)).subtract(0, 1.2, 0), v);
            if (t == 48 && slipped(c, p, v)) return;
            if (t == 50) { chip(c, p, v, 5); mark(c, p, v, 8); snd(v, "seal", 1.6F, 0.7F); }
            if (t == 60) snd(v, "charge", 1.2F, 0.8F);
            if (t == 72) { body(c).marks.remove(v.getUUID()); Vec3 at = floor(l, v.position(), 6); fx(p, v.getId(), mid(v), w, BLAST, 20); snd(v, "detonate", 2, 0.6F); snd(v, "sky", 2, 1); hit(c, p, v, 31); for (LivingEntity o : round(c, p, at, 8)) if (o != v && hit(c, p, o, 12)) shove(o, flat(o.position().subtract(at)).normalize().scale(0.8).add(0, 0.6, 0)); ground(c, p, at, 6.5, v, 0); }
         }
         case 65 -> {
            if (t < 48) root(p, v, 4);
            if (t == 12) { fx(p, v.getId(), v.position(), w, INK, 0x100 | 38); snd(p, "halt", 0.7F, 0.8F); }
            if (t == 23 && slipped(c, p, v)) return;
            if (t == 26) { b.from = p.position(); b.aim = w; snd(p, "draw", 1.6F, 0.8F); blink(p, v.position().add(w.scale(4.5 + v.getBbWidth())), null); fx(p, v.getId(), b.from.add(0, 1.2, 0), w.scale(20), LINE, 22 << 8 | 1); }
            if (t == 47) snd(p, "sheath", 1.5F, 1);
            if (t == 48) {
               snd(v, "cutspace", 2, 0.7F); snd(v, "sky", 1.4F, 1.2F);
               List<LivingEntity> all = along(c, p, b.from.add(0, 1.1, 0), b.from.add(b.aim.scale(22)).add(0, 1.1, 0), 2);
               for (int i = 1; i < 10; i++) { Vec3 g = floor(l, b.from.add(b.aim.scale(i * 2.2)), 4); Destruction.carve(p, l, g, 1.7, 1.7, new Vec3(0, -1, 0), true); }
               if (hit(c, p, v, 44)) shove(v, right(b.aim).scale(0.6).add(0, 0.8, 0));
               for (LivingEntity o : all) if (o != v && hit(c, p, o, 20)) shove(o, right(b.aim).scale(0.6).add(0, 0.6, 0));
            }
         }
         case 66 -> {
            if (t < 22) { if (t > 2) hold(v, p.position().add(way(p).scale(1.7 + v.getBbWidth() * 0.4)).add(0, t > 16 ? 0.4 : 0, 0)); }
            if (hot(t, 6, 11, 16)) { chip(c, p, v, 4); fx(p, v.getId(), mid(v), w, SHOVE, 2); snd(v, "bones", 0.9F, 1.1F); }
            if (t == 22) { chip(c, p, v, 5); snd(v, "heavy", 1, 1); fling(c, p, v, new Vec3(0, 1, 0), 2.3, 7, 0, 0); ground(c, p, floor(l, p.position(), 3), 2, v, 0); }
            if (t == 29) { FLUNG.remove(v.getUUID()); blink(p, v.position().subtract(w.scale(1.6)), v); }
            if (t >= 29 && t < 46) { hover(p, 0.08); hold(v, p.position().add(way(p).scale(1.6)).add(0, 0.1, 0)); }
            if (hot(t, 30, 34, 38)) { chip(c, p, v, 4); fx(p, v.getId(), mid(v), way(p), SHOVE, 3); snd(v, "hit", 1, 0.9F); }
            if (t == 42 && slipped(c, p, v)) return;
            if (t == 46) { chip(c, p, v, 7); snd(v, "bones", 1.3F, 0.8F); fling(c, p, v, way(p).scale(0.25).add(0, -1, 0), 3.4, 14, 0, 4); }
            if (t > 46 && t < 76) { hover(p, t < 58 ? 0.32 : 0.04); root(p, v, 4); }
            if (t == 58) { b.aim = floor(l, v.position(), 20); fx(p, v.getId(), b.aim, w, PALM, 18 | 120 << 8 | 66 << 16); snd(p, "roar", 1.6F, 0.8F); }
            if (t == 76) { palm(c, p, b.aim, 10, 32, 9); snd(l, b.aim, "sky", 3, 0.8F); }
         }
         case 67 -> {
            if (t < 14) root(p, v, 4);
            if (t == 6) { chip(c, p, v, 4); }
            if (t == 14) { chip(c, p, v, 4); b.from = floor(l, v.position(), 6); }
            if (t >= 14 && t < 84) hold(v, b.from.add(0, Math.min(6, (t - 13) * 0.6), 0));
            if (t == 18) { snd(p, "swords", 1.4F, 1); fx(p, v.getId(), b.from, w, SKY, 67 << 8 | 70); }
            if (t >= 18 && t < 86) hover(p, p.getY() < b.from.y + 5 ? 0.3 : 0.02);
            if (hot(t, 28, 36, 44, 52)) fx(p, v.getId(), p.position().add(0, 9, 0), v.position().subtract(p.position()), RIVER, 1 << 8 | 4 + t % 5);
            if (hot(t, 32, 40, 48, 56)) { chip(c, p, v, 4); snd(v, "steelhit", 1.1F, 1); }
            if (t == 62 && slipped(c, p, v)) return;
            if (t == 70) { fx(p, v.getId(), v.position(), new Vec3(0, -1, 0), GIANT, 67 << 8 | 3); snd(p, "rain", 1.5F, 0.8F); }
            if (t == 84) { snd(v, "swords", 2, 0.7F); hit(c, p, v, 12); fling(c, p, v, new Vec3(0, -1, 0), 3.4, 14, 24, 8); for (LivingEntity o : round(c, p, b.from, 9)) if (o != v && hit(c, p, o, 14)) shove(o, new Vec3(0, 0.8, 0)); }
         }
         default -> {
            if (t == 4 && slipped(c, p, v)) return;
            if (t == 6) { b.aim = v.position(); snd(p, "halt", 2, 1); halt(c, p, p.position(), 26, 80); freeze(c, p, v, 80); }
            if (t == 12) { fx(p, v.getId(), b.aim, w, DAO, 74); snd(p, "dao", 1.6F, 0.9F); }
            if (hot(t, 24, 34, 46, 58)) { int i = t == 24 ? 0 : t == 34 ? 1 : t == 46 ? 2 : 3; fx(p, v.getId(), mid(v), w, RIFT, 68 << 8 | 3 + i); snd(v, "cutspace", 1, 0.8F + i * 0.08F); hit(c, p, v, 6); }
            if (t == 66) { fx(p, v.getId(), v.position().add(0, 2, 0), w, SHATTER, 20); snd(v, "crack", 1.6F, 0.8F); }
            if (t == 30 || t == 40 || t == 52 || t == 62 || t == 74) snd(p, "tick", 0.9F, 1);
            if (t == 84) {
               fx(p, -1, p.position(), new Vec3(26, 0, 0), RESUME, 1);
               snd(p, "resume", 2, 1); snd(v, "shatter", 2, 0.8F); snd(v, "sky", 2, 0.9F);
               resume(p);
               if (v.isAlive()) { hit(c, p, v, 28); fling(c, p, v, w.scale(0.6).add(0, 0.8, 0), 1.6, 8, 0, 0); }
               for (LivingEntity o : round(c, p, b.aim, 9)) if (o != v && hit(c, p, o, 16)) shove(o, flat(o.position().subtract(b.aim)).normalize().scale(0.9).add(0, 0.7, 0));
               ground(c, p, floor(l, b.aim, 6), 9, v, 0);
            }
         }
      }
   }
}
