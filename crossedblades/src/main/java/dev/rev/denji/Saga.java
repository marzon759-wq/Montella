package dev.rev.denji;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/** The server's half of a cinematic: it moves both fighters along the script, deals the damage and breaks the ground. */
public final class Saga {
   /** what the fight around the scene has to do when it hits and when it ends */
   interface Host {
      /** deal this share of the technique's damage; last = the killing blow, with everything around it */
      void strike(LivingEntity victim, float share, boolean last);

      void done(boolean complete);
   }

   private static final List<Saga> ACTIVE = new ArrayList<>();
   /** development: keeps the server from running ahead of a slow camera */
   static java.util.function.IntPredicate hold;
   private final LivingEntity actor, victim;
   private final Script script;
   private final Script.Ground ground;
   private final Host host;
   private final ServerLevel level;
   private int t;
   private int cursor;
   private boolean dealing, fallen;
   private final boolean actorFly, victimFly;
   private Vec3 lastVictim;
   /** the answer: open for a moment before the last blow */
   private boolean open, spent;
   private int willAnswer = -1, early = -100;
   /** development: Rivals always (1) or never (-1) find the gap */
   static int luck;

   private Saga(ServerLevel level, LivingEntity actor, LivingEntity victim, Script script, Script.Ground ground, Host host) {
      this.level = level;
      this.actor = actor;
      this.victim = victim;
      this.script = script;
      this.ground = ground;
      this.host = host;
      this.actorFly = actor instanceof ServerPlayer p && p.getAbilities().mayfly;
      this.victimFly = victim instanceof ServerPlayer p && p.getAbilities().mayfly;
      this.lastVictim = victim.position();
   }

   static Saga of(LivingEntity e) {
      for (Saga s : ACTIVE) if (s.actor == e || s.victim == e) return s;
      return null;
   }

   static boolean busy(LivingEntity e) { return !ACTIVE.isEmpty() && of(e) != null; }

   /** true once the scene is running; false = no room, or someone is already in one */
   static boolean start(int kind, int form, int variant, LivingEntity actor, LivingEntity victim, Host host) {
      if (!(actor.level() instanceof ServerLevel level) || victim.level() != level || busy(actor) || busy(victim)) return false;
      if (!actor.isAlive() || !victim.isAlive() || actor.isPassenger() || victim.isPassenger() || victim.isVehicle() && victim.getPassengers().stream().anyMatch(ServerPlayer.class::isInstance)) return false;
      if (victim.getBbWidth() > 3.2F || victim instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) return false;
      Vec3 way = victim.position().subtract(actor.position()).multiply(1, 0, 1);
      way = way.lengthSqr() < 0.04 ? Vec3.directionFromRotation(0, actor.getYRot()) : way.normalize();
      float yaw = (float)Math.toDegrees(Math.atan2(-way.x, way.z));
      boolean dig = Destruction.permitted(actor, level);
      Vec3[] a = anchors(level, kind, actor, victim, way, dig);
      if (a == null) return false;
      Script script = Script.of(kind, form, variant);
      Script.Ground flat = new Script.Ground(a, yaw, dig, null, script);
      float[] lift = new float[script.marks().size()];
      for (int i = 0; i < lift.length; i++) {
         Script.Pt m = script.marks().get(i);
         Vec3 q = flat.pos(m);
         double base = a[m.at()].y;
         if (l(level, q)) lift[i] = (float)Mth.clamp(floor(level, q.x, base, q.z, base) - base, -5, 7);
      }
      Script.Ground g = new Script.Ground(a, yaw, dig, lift, script);
      Saga saga = new Saga(level, actor, victim, script, g, host);
      ACTIVE.add(saga);
      actor.stopUsingItem();
      victim.stopUsingItem();
      victim.ejectPassengers();
      Scene packet = new Scene(actor.getId(), victim.getId(), kind, form, variant, yaw, dig, a, lift, level.getGameTime());
      saga.tell(packet);
      return true;
   }

   private static boolean l(ServerLevel level, Vec3 q) { return level.isLoaded(BlockPos.containing(q)); }

   private void tell(Object packet) {
      Denji.NET.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(ground.at()[Script.V].x, ground.at()[Script.V].y, ground.at()[Script.V].z, 160, level.dimension())), packet);
   }

   // ------------------------------------------------------------------ finding the stage
   private static boolean solid(ServerLevel l, double x, double y, double z) {
      BlockPos p = BlockPos.containing(x, y, z);
      BlockState s = l.getBlockState(p);
      return !s.getCollisionShape(l, p).isEmpty();
   }

   /** the floor near a height: up out of rock, or down through air */
   static double floor(ServerLevel l, double x, double y, double z, double other) {
      int by = Mth.floor(y + 0.01);
      if (solid(l, x, by, z)) {
         for (int i = 1; i <= 14; i++) if (!solid(l, x, by + i, z) && !solid(l, x, by + i + 1, z)) return by + i;
         return other;
      }
      for (int i = 1; i <= 26 && by - i > l.getMinBuildHeight(); i++) {
         BlockPos p = BlockPos.containing(x, by - i, z);
         if (solid(l, x, by - i, z)) return p.getY() + Math.min(1.0, l.getBlockState(p).getCollisionShape(l, p).max(net.minecraft.core.Direction.Axis.Y));
         if (!l.getFluidState(p).isEmpty()) return p.getY() + 0.6;
      }
      return other;
   }

   private static double reach(ServerLevel l, LivingEntity who, Vec3 from, Vec3 way, double max) {
      double best = max;
      for (double h : new double[]{0.5, 1.4}) {
         Vec3 a = from.add(0, h, 0);
         var hit = l.clip(new ClipContext(a, a.add(way.scale(max + 1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
         if (hit.getType() != HitResult.Type.MISS) best = Math.min(best, Math.sqrt(a.distanceToSqr(hit.getLocation())) - 1);
      }
      return best;
   }

   private static Vec3[] anchors(ServerLevel l, int kind, LivingEntity actor, LivingEntity victim, Vec3 way, boolean dig) {
      Vec3 p = actor.position(), v = victim.position();
      if (kind == Script.FINISHER) {
         p = new Vec3(p.x, floor(l, p.x, p.y, p.z, p.y), p.z);
         v = new Vec3(v.x, floor(l, v.x, v.y, v.z, v.y), v.z);
      }
      double far = kind == Script.FINISHER ? 18 : 12;
      if (!dig) far = Math.max(2.5, reach(l, actor, v, way, far));
      Vec3 w = v.add(way.scale(far));
      if (!l.isLoaded(BlockPos.containing(w)) || !l.getWorldBorder().isWithinBounds(BlockPos.containing(w))) w = v.add(way.scale(far = 2.5));
      w = new Vec3(w.x, floor(l, w.x, v.y, w.z, v.y), w.z);
      // too deep a drop or too high a cliff would tear the shot apart
      if (Math.abs(w.y - v.y) > 16) w = new Vec3(w.x, v.y, w.z);

      Vec3 side = way.yRot((float)Math.toRadians(actor.getRandom().nextBoolean() ? 42 : -42));
      double more = 9;
      if (!dig) more = Math.max(0, reach(l, actor, w, side, more));
      Vec3 g = w.add(side.scale(more));
      if (!l.isLoaded(BlockPos.containing(g)) || !l.getWorldBorder().isWithinBounds(BlockPos.containing(g))) g = w;
      g = new Vec3(g.x, floor(l, g.x, w.y, g.z, w.y), g.z);
      if (Math.abs(g.y - w.y) > 14) g = w;

      Vec3 mid = v.lerp(w, 0.6);
      double high = 20;
      int rock = 0;
      double clear = high;
      for (int i = 3; i <= high + 4; i++) {
         if (solid(l, mid.x, w.y + i, mid.z)) {
            if (clear == high) clear = i - 3;
            rock++;
         }
      }
      if (rock > 0 && (!dig || rock > 7)) high = Math.max(4.5, clear);
      high = Math.min(high, l.getMaxBuildHeight() + 30 - w.y);
      Vec3 s = new Vec3(mid.x, Math.max(w.y, v.y) + high, mid.z);
      return new Vec3[]{p, v, w, s, g};
   }

   // ------------------------------------------------------------------ playing
   private void place(LivingEntity e, Vec3 at, float yaw) {
      e.setPos(at.x, at.y, at.z);
      e.setDeltaMovement(Vec3.ZERO);
      e.fallDistance = 0;
      e.setYRot(yaw);
      e.setYBodyRot(yaw);
      e.setYHeadRot(yaw);
      if (e instanceof ServerPlayer p) {
         p.noPhysics = true;
         p.getAbilities().mayfly = true;
      }
   }

   private double sink;

   private boolean step() {
      if (!actor.isAlive() || actor.isRemoved() || actor.level() != level || !fallen && (victim.isRemoved() || victim.level() != level || !victim.isAlive())
         || actor instanceof ServerPlayer p && p.hasDisconnected() || victim instanceof ServerPlayer q && q.hasDisconnected()) {
         close(false);
         return false;
      }
      Script.Cut c = script.at(t);
      double k = Script.phase(c, t);
      Vec3 a = ground.along(c.actor, k), v = ground.along(c.victim, k);
      sink = Script.sink(level, c, script.form, a, sink);
      a = a.add(0, -sink, 0);
      if (c.drill && ground.dig()) {
         Vec3 from = script.at(t - 1) == c ? ground.along(c.victim, Script.phase(c, t - 1)) : v;
         double len = from.distanceTo(v);
         for (double d = 0; d <= len; d += 1.3) {
            Vec3 at = from.lerp(v, len < 0.01 ? 1 : d / len);
            Destruction.carve(actor, level, at.add(0, victim.getBbHeight() * 0.5, 0), 1.7, 1.45, v.subtract(from), false);
         }
         if (c.actor.a().at() != c.actor.b().at()) Destruction.carve(actor, level, a.add(0, 0.9, 0), 1.6, 1.4, v.subtract(from), false);
      }
      place(actor, a, face(a, v, c.turn));
      if (!fallen || !(victim instanceof ServerPlayer) && !victim.isRemoved()) place(victim, v, face(v, a, 0));
      lastVictim = v;
      if (gap(a, v)) return false;
      while (cursor < script.events.size() && script.events.get(cursor).t() <= t) {
         fire(script.events.get(cursor++), a, v);
         if (!ACTIVE.contains(this)) return false;
      }
      if (++t >= script.length) {
         close(true);
         return false;
      }
      return true;
   }

   // ------------------------------------------------------------------ the answer
   /** just before the end there is a gap, for whoever sees it. true = the scene is over */
   private boolean gap(Vec3 a, Vec3 v) {
      if (spent || fallen) return false;
      int from = script.opening(), to = script.fatal();
      if (t == from) {
         open = true;
         tell(new Gap(actor.getId(), victim.getId(), Gap.OPEN, to - from, Vec3.ZERO));
         if (victim instanceof Rival r) {
            float chance = luck != 0 ? luck : r.reads(script.kind);
            if (r.getRandom().nextFloat() < chance) willAnswer = from + 2 + r.getRandom().nextInt(Math.max(1, to - from - 3));
         }
      }
      if (t >= to) {
         open = false;
         spent = true;
      }
      if (open && t == willAnswer) {
         answer(actor.distanceToSqr(victim) < 20 && victim.getRandom().nextFloat() < 0.6F ? 0 : victim.getRandom().nextBoolean() ? 1 : -1);
         return true;
      }
      return false;
   }

   /** the one who is being beaten pressed something */
   static void answer(ServerPlayer p, Denji.Key key) {
      Saga s = of(p);
      if (s == null || s.victim != p || s.spent || !p.isAlive()) return;
      boolean guard = key == Denji.Key.GUARD, dodge = key.name().startsWith("DODGE");
      if (!guard && !dodge) return;
      if (!s.open) {
         // whoever only hammers the key misses the moment
         if (s.t > s.script.opening() - 14) s.early = s.t;
         return;
      }
      if (s.t - s.early < 9) return;
      s.answer(guard ? 0 : key == Denji.Key.DODGE_LEFT ? -1 : 1);
   }

   /** hand 0: blade against blade; -1/1: a step to the side on a gust of air */
   private void answer(int hand) {
      spent = true;
      open = false;
      Vec3 a = actor.position(), v = victim.position();
      Vec3 way = v.subtract(a).multiply(1, 0, 1);
      way = way.lengthSqr() < 0.04 ? ground.dir() : way.normalize();
      Vec3 right = new Vec3(-way.z, 0, way.x);
      close(false);
      v = victim.position();
      boolean near = a.distanceToSqr(v) < 49;
      if (hand == 0) {
         if (near) settle(actor, v.subtract(way.scale(2.4)));
         push(actor, way.scale(-0.85).add(0, 0.3, 0));
         push(victim, way.scale(0.42).add(0, 0.1, 0));
         Vec3 mid = victim.getEyePosition().subtract(way.scale(0.9)).add(0, -0.15, 0);
         Denji.effect(victim, actor.getId(), mid, way.scale(-1).add(0, 0.4, 0), 5);
         if (script.kind == Script.FINISHER && ground.dig()) Destruction.carve(victim, level, v.add(0, -0.2, 0), 3, 1.1, new Vec3(0, -1, 0), true);
         tell(new Gap(actor.getId(), victim.getId(), Gap.BLADE, 0, mid));
      } else {
         Vec3 to = v.add(right.scale(hand * 3.4)).subtract(way.scale(0.6));
         if (level.clip(new ClipContext(v.add(0, 1, 0), to.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, victim)).getType() != HitResult.Type.MISS) to = v.subtract(right.scale(hand * 3.4)).subtract(way.scale(0.6));
         settle(victim, to);
         // his blow comes down where the other one was
         if (near) settle(actor, v.subtract(way.scale(0.6)));
         if (ground.dig()) Destruction.carve(actor, level, v, script.kind == Script.FINISHER ? 4.2 : 2.6, 1.6, new Vec3(0, -1, 0), true);
         push(victim, right.scale(hand * 0.35));
         tell(new Gap(actor.getId(), victim.getId(), hand < 0 ? Gap.LEFT : Gap.RIGHT, 0, v));
      }
      face(actor, victim);
      face(victim, actor);
      if (actor instanceof ServerPlayer p) Combat.countered(p, hand == 0 ? 20 : 16);
      if (actor instanceof Rival r) r.countered(hand == 0 ? 22 : 17);
      if (victim instanceof ServerPlayer p) Combat.answered(p, hand == 0);
      if (victim instanceof Rival r) r.answered(actor, hand);
   }

   private void settle(LivingEntity e, Vec3 near) {
      if (e.isRemoved() || !e.isAlive() || e.level() != level) return;
      Vec3 at = safe(e, near);
      if (e instanceof ServerPlayer p) {
         if (!p.hasDisconnected()) p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
      } else e.setPos(at.x, at.y, at.z);
   }

   private static void push(LivingEntity e, Vec3 v) {
      e.setDeltaMovement(v);
      e.hurtMarked = true;
      e.hasImpulse = true;
   }

   private static void face(LivingEntity e, LivingEntity to) {
      Vec3 d = to.position().subtract(e.position());
      if (d.horizontalDistanceSqr() < 0.01 || e.isRemoved()) return;
      float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
      if (e instanceof ServerPlayer p) {
         if (!p.hasDisconnected()) p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 0);
      } else {
         e.setYRot(yaw);
         e.setYBodyRot(yaw);
         e.setYHeadRot(yaw);
      }
   }

   private float face(Vec3 a, Vec3 b, float turn) {
      double dx = b.x - a.x, dz = b.z - a.z;
      float yaw = dx * dx + dz * dz < 0.09 ? ground.yaw() : (float)Math.toDegrees(Math.atan2(-dx, dz));
      return Mth.wrapDegrees(yaw + turn);
   }

   private void fire(Script.Ev e, Vec3 a, Vec3 v) {
      Vec3 at = VoiceMix.source(e.at() == null ? v.add(0, victim.getBbHeight() * 0.55, 0) : ground.pos(e.at()), e, a);
      switch (e.kind()) {
         case HIT -> deal(e.power(), false);
         case BOOM -> {
            // arg 1/2: a wave through the air near the ground, only cracks it
            if (ground.dig()) Destruction.carve(actor, level, at, e.power(), e.arg() == 0 ? e.power() * 0.62 : 1.0, new Vec3(0, -1, 0), true);
         }
         case FINAL -> {
            if (ground.dig()) Destruction.carve(actor, level, at, e.power(), e.power() * 0.6, new Vec3(0, -1, 0), true);
            deal(1, true);
         }
         case END -> deal(1, true);
         case WAVE -> {
            if (ground.dig() && e.at().at() != Script.S) {
               Vec3 way = at.subtract(a);
               for (double d = 3; d < way.length(); d += 2.2) Destruction.carve(actor, level, a.add(way.normalize().scale(d)).add(0, 0.2, 0), 1.9, 1.9, way, false);
            }
         }
         case SOUND -> {
            float vol = e.cue().startsWith("cine") ? 3.2F : 2.0F;
            level.playSound(null, at.x, at.y, at.z, Denji.sound(e.cue()), VoiceMix.bus(e), VoiceMix.level(vol, e, script), Mth.clamp(e.power(), 0.5F, 2F));
         }
         default -> {}
      }
   }

   private void deal(float share, boolean last) {
      dealing = true;
      try {
         host.strike(victim, share, last);
      } finally {
         dealing = false;
         // the story goes on over the body
         if (last && !victim.isAlive()) fallen = true;
      }
   }

   private void release(LivingEntity e, boolean fly, Vec3 near) {
      if (e.isRemoved() || e.level() != level) return;
      if (e instanceof ServerPlayer q && !q.isAlive()) {
         q.getAbilities().mayfly = fly;
         return;
      }
      Vec3 at = safe(e, near);
      if (e instanceof ServerPlayer p) {
         p.noPhysics = p.isSpectator();
         p.getAbilities().mayfly = fly;
         if (!p.hasDisconnected()) p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
      } else e.setPos(at.x, at.y, at.z);
      e.setDeltaMovement(Vec3.ZERO);
      e.fallDistance = 0;
   }

   private Vec3 safe(LivingEntity e, Vec3 near) {
      for (int r = 0; r <= 4; r++) {
         for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
            double x = near.x + r * 1.2 * Math.cos(i * Math.PI / 4), z = near.z + r * 1.2 * Math.sin(i * Math.PI / 4);
            double y = floor(level, x, near.y + 0.2, z, Double.NaN);
            if (Double.isNaN(y)) continue;
            Vec3 q = new Vec3(x, y + 0.01, z);
            if (level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(q))) return q;
         }
      }
      for (int up = 0; up < 40; up++) {
         Vec3 q = near.add(0, up, 0);
         if (level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(q))) return q;
      }
      return near;
   }

   private void close(boolean complete) {
      if (!ACTIVE.remove(this)) return;
      release(actor, actorFly, actor.position());
      release(victim, victimFly, lastVictim);
      tell(new Stop(actor.getId(), complete));
      host.done(complete);
      // he lies there now: the quick ones are up before the next blow
      if (complete && victim.isAlive() && !victim.isRemoved()) {
         if (victim instanceof ServerPlayer p) Combat.floored(p, actor);
         if (victim instanceof Rival r) r.landed(actor);
      }
   }

   // ------------------------------------------------------------------ events
   @SubscribeEvent
   public static void tick(TickEvent.LevelTickEvent e) {
      if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || ACTIVE.isEmpty()) return;
      for (Saga s : List.copyOf(ACTIVE)) if (s.level == l && (hold == null || !hold.test(s.t))) s.step();
   }

   /** nobody in a scene thinks, falls or walks by himself */
   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void living(LivingEvent.LivingTickEvent e) {
      if (ACTIVE.isEmpty() || e.getEntity().level().isClientSide || e.getEntity() instanceof ServerPlayer) return;
      Saga s = of(e.getEntity());
      if (s != null) {
         if (e.getEntity().hurtTime > 0) e.getEntity().hurtTime--;
         if (e.getEntity().invulnerableTime > 0) e.getEntity().invulnerableTime--;
         e.setCanceled(true);
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void guard(LivingAttackEvent e) {
      if (ACTIVE.isEmpty() || e.getEntity().level().isClientSide || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
      Saga s = of(e.getEntity());
      if (s != null && !(s.dealing && e.getEntity() == s.victim)) e.setCanceled(true);
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void fall(LivingFallEvent e) {
      if (!ACTIVE.isEmpty() && !e.getEntity().level().isClientSide && busy(e.getEntity())) e.setCanceled(true);
   }

   private static void end(java.util.function.Predicate<Saga> which) {
      for (Saga s : List.copyOf(ACTIVE)) if (which.test(s)) s.close(false);
   }

   /** before the player is written to disk */
   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void leave(PlayerEvent.PlayerLoggedOutEvent e) {
      end(s -> s.actor == e.getEntity() || s.victim == e.getEntity());
   }

   @SubscribeEvent
   public static void unload(LevelEvent.Unload e) {
      ACTIVE.removeIf(s -> s.level == e.getLevel());
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent e) { end(s -> true); }

   @SubscribeEvent
   public static void changed(PlayerEvent.PlayerChangedDimensionEvent e) {
      end(s -> s.actor == e.getEntity() || s.victim == e.getEntity());
   }

   // ------------------------------------------------------------------ packets
   record Scene(int actor, int victim, int kind, int form, int variant, float yaw, boolean dig, Vec3[] at, float[] lift, long since) {
      void write(FriendlyByteBuf b) {
         b.writeVarInt(actor);
         b.writeVarInt(victim);
         b.writeByte(kind);
         b.writeByte(form);
         b.writeByte(variant);
         b.writeFloat(yaw);
         b.writeBoolean(dig);
         for (Vec3 v : at) {
            b.writeDouble(v.x);
            b.writeDouble(v.y);
            b.writeDouble(v.z);
         }
         b.writeByte(lift.length);
         for (float f : lift) b.writeFloat(f);
         b.writeLong(since);
      }

      static Scene read(FriendlyByteBuf b) {
         int a = b.readVarInt(), v = b.readVarInt(), k = b.readByte(), f = b.readByte(), n = b.readByte();
         float yaw = b.readFloat();
         boolean dig = b.readBoolean();
         Vec3[] at = new Vec3[5];
         for (int i = 0; i < 5; i++) at[i] = new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
         float[] lift = new float[b.readUnsignedByte()];
         for (int i = 0; i < lift.length; i++) lift[i] = b.readFloat();
         return new Scene(a, v, k, f, n, yaw, dig, at, lift, b.readLong());
      }

      static void accept(Scene s, Supplier<NetworkEvent.Context> c) {
         c.get().enqueueWork(() -> Cinema.receive(s));
         c.get().setPacketHandled(true);
      }
   }

   record Stop(int actor, boolean complete) {
      static void accept(Stop s, Supplier<NetworkEvent.Context> c) {
         c.get().enqueueWork(() -> Cinema.stop(s.actor, s.complete));
         c.get().setPacketHandled(true);
      }
   }

   /** a moment between two fighters that every screen near them should show; see the constants */
   record Gap(int actor, int victim, int what, int ticks, Vec3 at) {
      static final int OPEN = 0, BLADE = 1, LEFT = 2, RIGHT = 3, THROWN = 4, DOWN = 5, ROLL = 6, UP = 7;

      void write(FriendlyByteBuf b) {
         b.writeVarInt(actor);
         b.writeVarInt(victim);
         b.writeByte(what);
         b.writeByte(ticks);
         b.writeDouble(at.x);
         b.writeDouble(at.y);
         b.writeDouble(at.z);
      }

      static Gap read(FriendlyByteBuf b) { return new Gap(b.readVarInt(), b.readVarInt(), b.readByte(), b.readByte(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble())); }

      static void accept(Gap g, Supplier<NetworkEvent.Context> c) {
         c.get().enqueueWork(() -> DuelFX.receive(g));
         c.get().setPacketHandled(true);
      }

      static void send(LivingEntity who, LivingEntity by, int what, int ticks, Vec3 at) {
         Denji.NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> who), new Gap(by == null ? -1 : by.getId(), who.getId(), what, ticks, at));
      }
   }

   /** the ground broke here: pieces of it to throw around */
   record Quake(Vec3 at, Vec3 way, float radius, boolean crater, int[] blocks) {
      void write(FriendlyByteBuf b) {
         b.writeDouble(at.x);
         b.writeDouble(at.y);
         b.writeDouble(at.z);
         b.writeFloat((float)way.x);
         b.writeFloat((float)way.y);
         b.writeFloat((float)way.z);
         b.writeFloat(radius);
         b.writeBoolean(crater);
         b.writeVarIntArray(blocks);
      }

      static Quake read(FriendlyByteBuf b) {
         return new Quake(new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readFloat(), b.readBoolean(), b.readVarIntArray(64));
      }

      static void accept(Quake q, Supplier<NetworkEvent.Context> c) {
         c.get().enqueueWork(() -> CineFX.quake(q));
         c.get().setPacketHandled(true);
      }
   }
}
