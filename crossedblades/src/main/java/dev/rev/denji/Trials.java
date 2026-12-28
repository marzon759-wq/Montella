package dev.rev.denji;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Nobody is given a form for counting to a number: each has to be come by the way it was in the story, one after the other. A trial is a handful of
 * deeds; where the story says that he had to fall first, the last of them is to be struck down, and he gets up as somebody else.
 */
@EventBusSubscriber(modid = "denji")
public final class Trials {
   enum Kind { SLAY, UNDEAD, ENDER, BIG, BOSS, RIVAL, NETHERKILL, COLDKILL, SKY, NIGH, FINISH, PARRY, DODGE, STREAK, HURT, RUN, STILL, HIGH, DEEP, COLD, NIGHT, END, EYE, STAR, REBIRTH }

   record Step(Kind kind, int need) {}
   private static final Map<Integer, Step[]> OF = new HashMap<>();
   /** in the order in which he comes by them, which is not always the order of the menu */
   private static final int[][] LADDER = {
      {}, {1, 2, 3}, {11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24}, {31, 32, 33}, {41, 42, 43, 44, 45, 46, 47, 48, 49},
      {50, 52, 53, 54, 51, 55, 57, 56, 58, 59}, {60, 61, 62}, {70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 81, 82}, {63, 64, 65, 66, 67, 68}, {90, 91, 92, 93, 94, 95, 96, 97}
   };

   private static void put(int form, Object... s) {
      Step[] all = new Step[s.length / 2];
      for (int i = 0; i < all.length; i++) all[i] = new Step((Kind)s[i * 2], (Integer)s[i * 2 + 1]);
      OF.put(form, all);
   }
   static {
      // Denji is cut to pieces, and Pochita becomes his heart
      put(2, Kind.SLAY, 12, Kind.REBIRTH, 1);
      put(3, Kind.SLAY, 60, Kind.BIG, 8, Kind.RIVAL, 3, Kind.REBIRTH, 1);
      // Rukia's sword; Urahara's cellar; three days for Bankai; the mask; the roof of Las Noches; the Dangai; ...
      put(12, Kind.SLAY, 15, Kind.UNDEAD, 8);
      put(13, Kind.DODGE, 15, Kind.PARRY, 5, Kind.BIG, 3);
      put(14, Kind.STILL, 60, Kind.STREAK, 20, Kind.RIVAL, 1);
      put(15, Kind.NIGH, 6, Kind.UNDEAD, 25, Kind.HURT, 80);
      put(16, Kind.RIVAL, 2, Kind.REBIRTH, 1);
      put(17, Kind.STILL, 180, Kind.STREAK, 30, Kind.BIG, 12);
      put(18, Kind.RIVAL, 3, Kind.BOSS, 1, Kind.FINISH, 6);
      put(19, Kind.SLAY, 40, Kind.RUN, 1500);
      put(20, Kind.PARRY, 20, Kind.HURT, 120, Kind.RIVAL, 2);
      put(21, Kind.HIGH, 90, Kind.SLAY, 60, Kind.STAR, 1);
      put(22, Kind.NIGH, 12, Kind.UNDEAD, 50, Kind.RIVAL, 3);
      put(23, Kind.BOSS, 1, Kind.STREAK, 40, Kind.RIVAL, 4);
      put(24, Kind.BOSS, 2, Kind.FINISH, 15, Kind.REBIRTH, 1);
      put(32, Kind.STREAK, 15, Kind.PARRY, 8);
      put(33, Kind.NIGHT, 90, Kind.FINISH, 6, Kind.RIVAL, 3);
      // the betrayal; Hueco Mundo; the Hogyoku, which answers to whoever is pushed far enough
      put(42, Kind.SLAY, 20, Kind.RIVAL, 1);
      put(43, Kind.NIGHT, 60, Kind.ENDER, 10);
      put(44, Kind.PARRY, 15, Kind.STREAK, 25);
      put(45, Kind.EYE, 8, Kind.HURT, 100);
      put(46, Kind.NIGH, 8, Kind.BIG, 10, Kind.STILL, 90);
      put(47, Kind.HIGH, 120, Kind.RIVAL, 3, Kind.FINISH, 8);
      put(48, Kind.STAR, 1, Kind.REBIRTH, 1);
      put(49, Kind.DEEP, 240, Kind.HURT, 250, Kind.RIVAL, 5);
      // Blueno; the giant's thumb; Moria's shadows; two years with Rayleigh; Doflamingo; Katakuri; the banquet; Kaido's club; the drums
      put(52, Kind.RUN, 1200, Kind.STREAK, 12);
      put(53, Kind.BIG, 5, Kind.SLAY, 30);
      put(54, Kind.UNDEAD, 40, Kind.NIGHT, 60);
      put(51, Kind.STILL, 120, Kind.DODGE, 20, Kind.PARRY, 15);
      put(55, Kind.BIG, 12, Kind.PARRY, 20, Kind.RIVAL, 2);
      put(57, Kind.DODGE, 40, Kind.STREAK, 30, Kind.RIVAL, 3);
      put(56, Kind.HURT, 200, Kind.FINISH, 8);
      put(58, Kind.RIVAL, 5, Kind.HURT, 200, Kind.REBIRTH, 1);
      put(59, Kind.BOSS, 1, Kind.FINISH, 12, Kind.STREAK, 35);
      // seven years of snow; the writing in the dark
      put(61, Kind.COLD, 180, Kind.SLAY, 40, Kind.PARRY, 15);
      put(62, Kind.DEEP, 240, Kind.NIGH, 10, Kind.RIVAL, 5);
      // the double dungeon; the daily quest; the knight; the shadows; the red gate; the castle; Kargalgan; the needle in the heart
      put(71, Kind.SLAY, 6, Kind.REBIRTH, 1);
      put(72, Kind.RUN, 2500, Kind.SLAY, 30);
      put(73, Kind.BIG, 5, Kind.STREAK, 20);
      put(74, Kind.UNDEAD, 50, Kind.RIVAL, 1);
      put(75, Kind.COLDKILL, 25, Kind.COLD, 60);
      put(76, Kind.NETHERKILL, 50, Kind.BIG, 10);
      put(77, Kind.RIVAL, 3, Kind.FINISH, 8);
      put(78, Kind.BOSS, 1, Kind.REBIRTH, 1);
      put(79, Kind.SLAY, 150, Kind.RIVAL, 4, Kind.BOSS, 1);
      put(81, Kind.HURT, 300, Kind.RIVAL, 5, Kind.STAR, 1);
      put(82, Kind.END, 180, Kind.BOSS, 2);
      // a talisman wears out from what it has to hold
      put(64, Kind.HURT, 60, Kind.SLAY, 25);
      put(65, Kind.BIG, 6, Kind.STREAK, 20);
      put(66, Kind.NIGH, 8, Kind.PARRY, 20, Kind.RIVAL, 2);
      put(67, Kind.HIGH, 150, Kind.STREAK, 35, Kind.FINISH, 8);
      put(68, Kind.END, 180, Kind.BOSS, 1, Kind.RIVAL, 5);
      // the hunter; the blood; the limiter; beaten by a hero and up again; ...; and the hand held out from the sky
      put(91, Kind.SLAY, 25, Kind.DODGE, 15);
      put(92, Kind.HURT, 100, Kind.NIGH, 6);
      put(93, Kind.PARRY, 20, Kind.STREAK, 25, Kind.RIVAL, 1);
      put(94, Kind.BIG, 12, Kind.REBIRTH, 1);
      put(95, Kind.HURT, 200, Kind.RIVAL, 3, Kind.SLAY, 80);
      put(96, Kind.SKY, 20, Kind.HIGH, 120, Kind.RIVAL, 4);
      put(97, Kind.BOSS, 1, Kind.RIVAL, 5, Kind.REBIRTH, 1);
   }

   private Trials() {}

   static int family(int f) {
      for (int b = 1; b < LADDER.length; b++) for (int x : LADDER[b]) if (x == f) return b;
      return 0;
   }
   /** his place on the ladder: what a form asks for */
   static int required(int f) {
      int[] l = LADDER[family(f)];
      for (int i = 0; i < l.length; i++) if (l[i] == f) return i;
      return 0;
   }
   static int top(int bound) { return Math.max(0, LADDER[bound].length - 1); }
   static int rank(ServerPlayer p, int bound) {
      if (bound < 1 || bound >= LADDER.length) return 0;
      return p.isCreative() ? top(bound) : Math.min(top(bound), tag(p, bound).getInt("rank"));
   }
   static boolean open(ServerPlayer p, int f) { return rank(p, family(f)) >= required(f); }
   static int next(int bound, int rank) { return bound < 1 || bound >= LADDER.length || rank >= top(bound) ? 0 : LADDER[bound][rank + 1]; }

   private static CompoundTag tag(ServerPlayer p, int bound) {
      CompoundTag all = Ichigo.progress(p);
      if (!all.contains("CrossedTrials", 10)) all.put("CrossedTrials", new CompoundTag());
      CompoundTag t = all.getCompound("CrossedTrials");
      String k = "b" + bound;
      if (!t.contains(k, 10)) t.put(k, new CompoundTag());
      return t.getCompound(k);
   }

   // ---- the keys

   private static Denji.Key key(int f) {
      if (f <= 3) return f == 1 ? Denji.Key.HUMAN : f == 2 ? Denji.Key.HYBRID : Denji.Key.AWAKEN;
      if (Ichigo.is(f)) return Denji.Key.valueOf("FORM_" + f);
      if (f >= 31 && f <= 33) return Denji.Key.valueOf("PRISM_" + f);
      if (Nine.is(f)) return Denji.Key.valueOf("ORBIT_" + f);
      int i = Luffy.is(f) ? f - 50 : Jin.is(f) ? f - 60 : Wang.is(f) ? f - 63 : Garou.is(f) ? f - 90 : Sung.idx(f);
      return Denji.Key.values()[Denji.Key.FORM_11.ordinal() + i];
   }
   private static int[] menu(int bound) { return LADDER[bound].clone(); }

   /** what this key may do: itself, another form further on, or nothing at all */
   static Denji.Key gate(ServerPlayer p, Combat c, Denji.Key k) {
      if (c == null || c.bound == 0 || c.form == 0 || p.isCreative()) return k;
      int b = c.bound;
      int[] all = menu(b);
      java.util.Arrays.sort(all);
      if (k == Denji.Key.START || k == Denji.Key.BACK) {
         int at = java.util.Arrays.binarySearch(all, c.form);
         if (at < 0) return k;
         for (int i = 1; i < all.length; i++) {
            int f = all[Math.floorMod(at + (k == Denji.Key.START ? i : -i), all.length)];
            if (open(p, f)) return b == 1 ? k : key(f);
         }
         tell(p, b);
         return null;
      }
      for (int f : all) if (k == key(f) && !open(p, f)) { tell(p, b); return null; }
      return k;
   }

   /** what he is still short of */
   static void tell(ServerPlayer p, int bound) {
      int f = next(bound, rank(p, bound));
      if (f == 0) return;
      p.displayClientMessage(Component.translatable("trial.locked", Component.literal(name(f)), line(p, bound, f)), true);
      send(p, bound);
   }
   static String name(int f) { return f <= 3 ? Component.translatable("ichi.denji." + f).getString() : Ichigo.name(f); }
   private static Component title(int f) {
      if (f <= 3) return Component.translatable("ichi.denji." + f);
      if (Mirror.is(f)) return Component.translatable("ichi.mirror." + f);
      if (Ichigo.is(f)) return Component.literal(Ichigo.NAME[f - 11]);
      return Component.translatable((Luffy.is(f) ? "luffy.form." : Jin.is(f) ? "jin.form." : "sung.form.") + f);
   }
   private static MutableComponent line(ServerPlayer p, int bound, int f) {
      MutableComponent m = Component.empty();
      Step[] s = OF.get(f);
      int[] n = tag(p, bound).getIntArray("steps");
      boolean first = true;
      for (int i = 0; i < s.length; i++) {
         int have = i < n.length ? n[i] : 0;
         if (have >= s[i].need) continue;
         if (!first) m.append("  •  ");
         first = false;
         m.append(Component.translatable("trial." + s[i].kind.name().toLowerCase(java.util.Locale.ROOT), have, s[i].need));
      }
      return m;
   }

   // ---- the deeds

   private static final Map<UUID, Integer> TURN = new HashMap<>();
   private static final Map<UUID, Vec3> STOOD = new HashMap<>();
   private static final Map<UUID, Double> RAN = new HashMap<>();
   private static final Map<UUID, Integer> SENT = new HashMap<>();

   static void did(ServerPlayer p, Kind kind, int by) {
      Combat c = Combat.players.get(p);
      if (c == null || c.bound == 0 || c.form == 0 || p.isCreative() || p.isSpectator()) return;
      int f = next(c.bound, rank(p, c.bound));
      if (f == 0) return;
      Step[] s = OF.get(f);
      CompoundTag t = tag(p, c.bound);
      int[] n = java.util.Arrays.copyOf(t.getIntArray("steps"), s.length);
      for (int i = 0; i < s.length; i++) {
         if (s[i].kind != kind || n[i] >= s[i].need) continue;
         int was = n[i];
         n[i] = by == 0 ? 0 : Math.min(s[i].need, n[i] + by);
         if (n[i] == was) return;
         t.putIntArray("steps", n);
         boolean full = n[i] >= s[i].need;
         boolean loud = full || (kind == Kind.STREAK || kind == Kind.HURT || kind == Kind.RUN || kind.ordinal() >= Kind.STILL.ordinal() ? n[i] / Math.max(1, s[i].need / 5) != was / Math.max(1, s[i].need / 5) : true) && by > 0;
         if (loud) {
            p.displayClientMessage(Component.translatable(full ? "trial.step" : "trial.now", title(f), Component.translatable("trial." + kind.name().toLowerCase(java.util.Locale.ROOT), n[i], s[i].need)), true);
            if (full) p.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 0.8F);
         }
         if (full || p.tickCount - SENT.getOrDefault(p.getUUID(), -99) > 20 || p.tickCount < SENT.getOrDefault(p.getUUID(), 0)) send(p, c.bound);
         if (ready(s, n, false)) rise(p, c, f);
         return;
      }
   }
   /** everything done; with the last fall still to come, or without counting it */
   private static boolean ready(Step[] s, int[] n, boolean butOne) {
      for (int i = 0; i < s.length; i++) if (n[i] < s[i].need && !(butOne && s[i].kind == Kind.REBIRTH)) return false;
      return true;
   }

   private static void rise(ServerPlayer p, Combat c, int f) {
      CompoundTag t = tag(p, c.bound);
      t.putInt("rank", required(f));
      t.remove("steps");
      p.sendSystemMessage(Component.translatable("trial.won", title(f)).withStyle(net.minecraft.ChatFormatting.GOLD));
      TURN.put(p.getUUID(), f);
      send(p, c.bound);
      c.sync(p);
   }

   /** he becomes it there and then, as soon as his hands are free */
   private static void turn(ServerPlayer p, Combat c, int f) {
      if (family(f) != c.bound || c.form == 0 || c.form == f) return;
      if (f == 2) { if (c.form == 1) c.begin(p, Denji.Move.TRANSFORM); return; }
      if (f == 3) { c.drive = 100; if (c.form == 1) c.begin(p, Denji.Move.TRANSFORM); else c.begin(p, Denji.Move.AWAKEN); return; }
      if (Luffy.is(f) || Jin.is(f) || Sung.is(f)) { Jin.shift(c, p, f); return; }
      c.next = null;
      c.nextForm = f;
      c.chain = 0;
      c.lastSwitch = p.tickCount;
      c.counterUntil = -1;
      c.begin(p, Denji.Move.SHIFT);
   }

   @SubscribeEvent
   public static void tick(TickEvent.PlayerTickEvent e) {
      if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive()) return;
      Combat c = Combat.players.get(p);
      if (c == null || c.bound == 0 || c.form == 0) { STOOD.remove(p.getUUID()); return; }
      Integer f = TURN.get(p.getUUID());
      if (f != null && c.move == Denji.Move.IDLE && !Saga.busy(p) && !p.isPassenger() && !p.isFallFlying() && p.tickCount >= c.parriedUntil && c.thrownAt < 0) { TURN.remove(p.getUUID()); turn(p, c, f); }
      Vec3 was = STOOD.put(p.getUUID(), p.position());
      if (was == null) { send(p, c.bound); return; }
      // whatever changed it, the menu never shows yesterday's state
      if (p.tickCount % 20 == 0 && !java.util.Objects.equals(KNOWN.get(p.getUUID()), state(p, c.bound))) send(p, c.bound);
      double d = p.position().subtract(was).horizontalDistance();
      if (p.onGround() && p.isSprinting() && d < 2) {
         double ran = RAN.merge(p.getUUID(), d, Double::sum);
         if (ran >= 5) { RAN.put(p.getUUID(), ran - 5); did(p, Kind.RUN, 5); }
      }
      if (p.tickCount % 20 == 0 && p.isShiftKeyDown() && d < 0.01 && c.move == Denji.Move.IDLE) {
         Level l = p.level();
         BlockPos q = p.blockPosition();
         did(p, Kind.STILL, 1);
         if (q.getY() >= 140 && l.canSeeSky(q)) did(p, Kind.HIGH, 1);
         if (q.getY() < 0 && l.dimension() == Level.OVERWORLD) did(p, Kind.DEEP, 1);
         if (l.getBiome(q).value().coldEnoughToSnow(q)) did(p, Kind.COLD, 1);
         if (l.dimension() == Level.OVERWORLD && l.isNight() && l.canSeeSky(q)) did(p, Kind.NIGHT, 1);
         if (l.dimension() == Level.END) did(p, Kind.END, 1);
         offer(p, c, Kind.EYE, Items.ENDER_EYE);
         offer(p, c, Kind.STAR, Items.NETHER_STAR);
      }
   }
   /** held in the hand and taken in */
   private static void offer(ServerPlayer p, Combat c, Kind kind, Item what) {
      ItemStack s = p.getMainHandItem().is(what) ? p.getMainHandItem() : p.getOffhandItem();
      if (!s.is(what)) return;
      int f = next(c.bound, rank(p, c.bound));
      if (f == 0 || p.isCreative()) return;
      Step[] all = OF.get(f);
      int[] n = java.util.Arrays.copyOf(tag(p, c.bound).getIntArray("steps"), all.length);
      for (int i = 0; i < all.length; i++) if (all[i].kind == kind && n[i] < all[i].need) {
         s.shrink(1);
         p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, p.getX(), p.getY(1), p.getZ(), 40, 0.5, 0.6, 0.5, 0.4);
         did(p, kind, 1);
         return;
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void hurt(LivingDamageEvent e) {
      if (e.getAmount() <= 0 || e.isCanceled()) return;
      LivingEntity v = e.getEntity();
      if (v instanceof ServerPlayer p && e.getSource().getEntity() instanceof LivingEntity a && a != p) {
         did(p, Kind.STREAK, 0);
         did(p, Kind.HURT, Math.max(1, Math.round(e.getAmount())));
      }
      if (e.getSource().getEntity() instanceof ServerPlayer p && v != p && worthy(v)) did(p, Kind.STREAK, 1);
   }
   private static boolean worthy(LivingEntity v) { return v instanceof Enemy || v instanceof Rival || v instanceof IronGolem || v instanceof ServerPlayer q && Toll.fighter(q); }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void fall(LivingDeathEvent e) {
      if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
      Combat c = Combat.players.get(p);
      if (c == null || c.bound == 0 || c.form == 0 || p.isCreative()) return;
      int f = next(c.bound, rank(p, c.bound));
      if (f == 0) return;
      Step[] s = OF.get(f);
      int[] n = java.util.Arrays.copyOf(tag(p, c.bound).getIntArray("steps"), s.length);
      if (s[s.length - 1].kind != Kind.REBIRTH || !ready(s, n, true)) return;
      // this is where the story turns
      e.setCanceled(true);
      p.setHealth(p.getMaxHealth());
      p.clearFire();
      p.removeAllEffects();
      p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
      p.setDeltaMovement(0, 0.1, 0);
      if (!Saga.busy(p)) c.clearAction();
      ServerLevel l = p.serverLevel();
      for (LivingEntity v : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), v -> v != p && c.valid(p, v))) {
         Vec3 out = v.position().subtract(p.position()).multiply(1, 0, 1).normalize();
         v.setDeltaMovement(out.scale(1.1).add(0, 0.5, 0));
         v.hurtMarked = true;
      }
      Ruin.show(p, p.position(), new Vec3(0, 1, 0), 14, 8, Ruin.Sweep.DOME, Ichigo.color(f));
      p.server.getPlayerList().broadcastSystemMessage(Component.translatable("trial.reborn", p.getDisplayName(), title(f)), false);
      rise(p, c, f);
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void death(LivingDeathEvent e) {
      LivingEntity v = e.getEntity();
      if (e.isCanceled() || !(e.getSource().getEntity() instanceof ServerPlayer p) || v == p || !worthy(v)) return;
      Combat c = Combat.players.get(p);
      if (c == null || c.bound == 0) return;
      did(p, Kind.SLAY, 1);
      if (v.getMobType() == MobType.UNDEAD) did(p, Kind.UNDEAD, 1);
      if (v instanceof EnderMan) did(p, Kind.ENDER, 1);
      if (v.getMaxHealth() >= 40) did(p, Kind.BIG, 1);
      if (v instanceof WitherBoss || v instanceof EnderDragon || v instanceof Warden || v instanceof ElderGuardian) did(p, Kind.BOSS, 1);
      if (v instanceof Rival || v instanceof ServerPlayer) did(p, Kind.RIVAL, 1);
      if (v.level().dimension() == Level.NETHER) did(p, Kind.NETHERKILL, 1);
      if (v.level().getBiome(v.blockPosition()).value().coldEnoughToSnow(v.blockPosition())) did(p, Kind.COLDKILL, 1);
      if (!p.onGround() && !p.isInWater()) did(p, Kind.SKY, 1);
      if (p.getHealth() <= p.getMaxHealth() * 0.35F) did(p, Kind.NIGH, 1);
      if (c.move == Denji.Move.EXECUTION) did(p, Kind.FINISH, 1);
   }

   /** a parry that caught something, a sidestep in front of somebody who meant it */
   static void began(Combat c, ServerPlayer p, Denji.Move m) {
      if (m == Denji.Move.PARRY) did(p, Kind.PARRY, 1);
      else if (m.dodge()) for (net.minecraft.world.entity.Mob v : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(7), v -> worthy(v) && v.getTarget() == p)) { did(p, Kind.DODGE, 1); break; }
   }

   // ---- by command

   static int grant(ServerPlayer p, boolean all) {
      for (int b = 1; b < LADDER.length; b++) {
         CompoundTag t = tag(p, b);
         t.putInt("rank", all ? top(b) : 0);
         t.remove("steps");
      }
      Combat c = Combat.players.get(p);
      if (c != null && c.bound != 0) { send(p, c.bound); c.sync(p); }
      return 1;
   }

   // ---- what the menu shows

   record Note(int bound, int form, int[] steps) {
      static Note mine = new Note(0, 0, new int[0]);
      void write(FriendlyByteBuf b) { b.writeByte(bound); b.writeByte(form); b.writeVarIntArray(steps); }
      static Note read(FriendlyByteBuf b) { return new Note(b.readByte(), b.readByte(), b.readVarIntArray(16)); }
      static void accept(Note n, Supplier<NetworkEvent.Context> c) { c.get().enqueueWork(() -> mine = n); c.get().setPacketHandled(true); }

      List<Component> lines() {
         List<Component> out = new ArrayList<>();
         Step[] s = OF.get(form);
         if (s == null) return out;
         for (int i = 0; i < s.length; i++) {
            int have = i < steps.length ? steps[i] : 0;
            out.add(Component.translatable("trial." + s[i].kind.name().toLowerCase(java.util.Locale.ROOT), have, s[i].need).withStyle(have >= s[i].need ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.WHITE));
         }
         return out;
      }
   }
   private static final Map<UUID, Integer> KNOWN = new HashMap<>();
   private static int state(ServerPlayer p, int bound) { return (bound * 31 + rank(p, bound)) * 31 + java.util.Arrays.hashCode(tag(p, bound).getIntArray("steps")); }
   static void send(ServerPlayer p, int bound) {
      SENT.put(p.getUUID(), p.tickCount);
      KNOWN.put(p.getUUID(), state(p, bound));
      int f = next(bound, rank(p, bound));
      Denji.NET.send(PacketDistributor.PLAYER.with(() -> p), new Note(bound, f, f == 0 ? new int[0] : java.util.Arrays.copyOf(tag(p, bound).getIntArray("steps"), OF.get(f).length)));
   }
   static Component heading(int f) { return title(f); }
   static int[] needs(int f) { Step[] s = OF.get(f); return s == null ? new int[0] : java.util.Arrays.stream(s).mapToInt(Step::need).toArray(); }
}
