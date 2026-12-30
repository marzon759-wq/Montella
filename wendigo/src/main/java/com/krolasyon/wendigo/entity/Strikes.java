package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.game.Gore;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Its blows and its grip. A blow is wind-up, contact, recovery. It aims during the wind-up only, commits a moment before
 * the contact frame, and hurts what is really in the way of the claws on that frame and not before.
 */
final class Strikes {
   enum Kind {
      HIT,
      PULL,
      SEIZE,
      PIN
   }

   record Blow(String clip, Kind kind, double min, double max, double reach, double arc, int targets, float power, double push, double lift, double leap, boolean heavy, int... at) {
   }

   private static final double WIDE = -0.1;
   private static final double SIDE = 0.35;
   private static final double AHEAD = 0.72;
   static final Blow[] ALL = {
      new Blow("swipe_l", Kind.HIT, 0.0, 3.1, 3.2, SIDE, 1, 1.0F, 0.5, 0.0, 0.0, false, 7),
      new Blow("swipe_r", Kind.HIT, 0.0, 3.1, 3.2, SIDE, 1, 1.0F, 0.5, 0.0, 0.0, false, 7),
      new Blow("backhand", Kind.HIT, 0.0, 3.1, 3.2, WIDE, 2, 0.9F, 1.0, 0.1, 0.0, false, 8),
      new Blow("bite", Kind.HIT, 0.0, 1.9, 2.3, AHEAD, 1, 1.05F, 0.2, 0.0, 0.0, false, 6),
      new Blow("lunge", Kind.HIT, 2.6, 4.8, 3.6, AHEAD, 1, 1.25F, 0.7, 0.05, 0.32, true, 9),
      new Blow("ambush", Kind.HIT, 3.0, 5.6, 3.6, AHEAD, 1, 1.25F, 0.7, 0.05, 0.41, true, 10),
      new Blow("maul", Kind.HIT, 0.0, 2.7, 3.1, AHEAD, 1, 0.64F, 0.15, 0.0, 0.0, true, 13, 26),
      new Blow("rake_combo", Kind.HIT, 0.0, 3.0, 3.2, SIDE, 1, 0.48F, 0.15, 0.0, 0.06, false, 9, 16, 24),
      new Blow("sweep", Kind.HIT, 0.0, 3.3, 3.6, WIDE, 5, 0.95F, 1.1, 0.15, 0.0, true, 12),
      new Blow("overhead", Kind.HIT, 0.0, 3.2, 3.3, AHEAD, 2, 1.45F, 0.3, 0.0, 0.0, true, 12),
      new Blow("gore", Kind.HIT, 1.2, 4.2, 3.4, AHEAD, 2, 1.3F, 1.0, 0.42, 0.3, true, 13),
      new Blow("uppercut", Kind.HIT, 0.0, 2.8, 3.0, AHEAD, 1, 1.1F, 0.35, 0.55, 0.0, true, 10),
      new Blow("hook_drag", Kind.PULL, 2.2, 4.4, 4.3, AHEAD, 1, 0.7F, 0.0, 0.0, 0.0, false, 11),
      new Blow("grab_two", Kind.SEIZE, 0.0, 2.8, 2.9, AHEAD, 1, 0.25F, 0.0, 0.0, 0.08, false, 12),
      new Blow("pounce", Kind.PIN, 2.4, 6.0, 2.9, AHEAD, 1, 0.8F, 0.0, 0.0, 0.46, true, 15),
      new Blow("stoop_strike", Kind.HIT, 0.0, 2.6, 2.9, AHEAD, 1, 1.0F, 0.4, 0.0, 0.0, false, 11)
   };
   private static final List<String> PLAIN = List.of("swipe_l", "swipe_r", "backhand", "bite", "lunge", "ambush");

   static final int NONE = 0;
   static final int LIFT = 1;
   static final int PIN = 2;

   private final WendigoEntity w;
   private Blow now;
   private int t;
   private UUID target;
   private boolean committed;
   private float power;
   private Predicate<LivingEntity> may;
   private int cool;
   private final Deque<String> last = new ArrayDeque<>();
   /** landed blows of the current blow, for tests and for the chase */
   int landed;

   // the grip
   private UUID held;
   private int mode;
   private int g;
   private String act = "";
   private int actT;
   private int bites;
   private int struggle;
   private int struggleCd;
   float hurtWhileHolding;
   private UUID thrown;
   private int flight;
   private Vec3 flightDir = Vec3.ZERO;

   Strikes(WendigoEntity w) {
      this.w = w;
   }

   static Blow blow(String clip) {
      for (Blow b : ALL) {
         if (b.clip.equals(clip)) {
            return b;
         }
      }

      return null;
   }

   boolean busy() {
      return this.now != null;
   }

   String current() {
      return this.now == null ? (this.act.isEmpty() ? "" : this.act) : this.now.clip;
   }

   boolean holding() {
      return this.mode != NONE;
   }

   int mode() {
      return this.mode;
   }

   boolean ready() {
      return this.now == null && this.cool <= 0 && this.mode == NONE;
   }

   void rest(int ticks) {
      this.cool = Math.max(this.cool, ticks);
   }

   void cancel() {
      this.now = null;
      this.target = null;
   }

   /** which blow fits: distance, who else is in reach, armour, shield, wounds, what it did last */
   Blow pick(LivingEntity v, Predicate<LivingEntity> may) {
      if (this.w.low()) {
         return blow("stoop_strike");
      }

      double d = gap(v);
      List<LivingEntity> near = this.w.level().getEntitiesOfClass(LivingEntity.class, this.w.getBoundingBox().inflate(3.4, 1.0, 3.4), may);
      var notes = this.w.mind().notes();
      float armour = v.getArmorValue() / 20.0F;
      boolean shield = v.isBlocking() || notes != null && v instanceof Player && notes.shield > 0.4F;
      float health = v.getHealth() / v.getMaxHealth();
      boolean under = Senses.indoors(this.w.level(), this.w.blockPosition().above(2));
      Blow best = null;
      double top = -1.0E9;

      for (Blow b : ALL) {
         if (d < b.min - 0.2 || d > b.max || b.clip.equals("stoop_strike") || !Settings.mauling && !PLAIN.contains(b.clip)) {
            continue;
         }

         if ((b.kind == Kind.SEIZE || b.kind == Kind.PIN) && (!Settings.grabs || !(v instanceof Player) || v.isPassenger() || near.size() > 2)) {
            continue;
         }

         double s = this.w.getRandom().nextDouble() * 2.4;
         int back = 0;

         for (String x : this.last) {
            s -= x.equals(b.clip) ? 3.0 / (1 + back) : 0.0;
            back++;
         }

         s += b.clip.equals("sweep") || b.clip.equals("backhand") ? (near.size() - 1) * 1.8 - (near.size() < 2 ? 0.8 : 0.0) : 0.0;
         s += switch (b.kind) {
            case SEIZE -> shield ? 1.8 : (armour > 0.5F ? 1.0 : 0.2);
            case PIN -> health < 0.6F ? 1.4 : 0.4;
            case PULL -> shield || d > 3.2 ? 1.4 : 0.0;
            default -> 0.0;
         };
         s += shield && (b.clip.equals("overhead") || b.clip.equals("gore")) ? 1.2 : 0.0;
         s -= under && (b.clip.equals("overhead") || b.clip.equals("uppercut") || b.clip.equals("pounce")) ? 3.0 : 0.0;
         s += v.isSleeping() && b.clip.equals("maul") ? 3.0 : 0.0;
         if (s > top) {
            top = s;
            best = b;
         }
      }

      return best;
   }

   /** from the skin of one to the skin of the other */
   double gap(LivingEntity v) {
      return Math.max(0.0, v.position().subtract(this.w.position()).horizontalDistance() - v.getBbWidth() * 0.5);
   }

   void start(Blow b, LivingEntity v, float power, Predicate<LivingEntity> may) {
      this.now = b;
      this.t = 0;
      this.target = v.getUUID();
      this.committed = false;
      this.power = power;
      this.may = may;
      this.landed = 0;
      this.w.getNavigation().stop();
      this.w.playAction(b.clip);
      this.w.playSound(ModSounds.get(b.heavy ? "throat" : "growl"), b.heavy ? 1.1F : 0.7F, 0.84F + this.w.getRandom().nextFloat() * 0.18F);
      this.last.addFirst(b.clip);

      while (this.last.size() > 4) {
         this.last.removeLast();
      }

      this.cool = Clips.of(b.clip).ticks() + 6;
   }

   private LivingEntity living(UUID id) {
      return id != null && ((ServerLevel)this.w.level()).getEntity(id) instanceof LivingEntity v && v.isAlive() ? v : null;
   }

   void tick(ServerLevel l) {
      if (this.cool > 0) {
         this.cool--;
      }

      this.fly(l);
      if (this.mode != NONE) {
         this.grip(l);
         return;
      }

      if (this.now == null) {
         return;
      }

      LivingEntity v = this.living(this.target);
      this.t++;
      int first = this.now.at[0];
      if (v != null && !this.committed) {
         float yaw = (float)Math.toDegrees(Math.atan2(this.w.getX() - v.getX(), v.getZ() - this.w.getZ()));
         float y = Mth.approachDegrees(this.w.getYRot(), yaw, 24.0F);
         this.w.setYRot(y);
         this.w.yBodyRot = y;
         this.w.getLookControl().setLookAt(v, 40.0F, 30.0F);
      }

      if (this.t == first - 4) {
         this.committed = true;
         if (this.now.leap > 0.0 && this.w.onGround()) {
            double d = v == null ? 2.0 : this.gap(v);
            Vec3 f = Vec3.directionFromRotation(0.0F, this.w.yBodyRot).scale(this.now.leap * Mth.clamp(d / 3.4, 0.25, 1.25));
            this.w.setDeltaMovement(f.x, this.now.kind == Kind.PIN || this.now.clip.equals("ambush") ? 0.22 : 0.05, f.z);
         }
      }

      for (int i = 0; i < this.now.at.length; i++) {
         if (this.t == this.now.at[i]) {
            this.contact(l, i);
            if (this.now == null) {
               return;
            }

            // a second swing aims again
            this.committed = i == this.now.at.length - 1;
         }
      }

      if (this.t >= this.now.at[this.now.at.length - 1] + 5) {
         this.now = null;
      }
   }

   boolean inWay(LivingEntity v, double reach, double arc) {
      Vec3 to = v.position().subtract(this.w.position());
      double y = to.y;
      if (y > 3.6 || y < -1.8 - v.getBbHeight() || this.gap(v) > reach) {
         return false;
      }

      Vec3 f = Vec3.directionFromRotation(0.0F, this.w.yBodyRot);
      Vec3 h = to.multiply(1.0, 0.0, 1.0);
      if (h.lengthSqr() > 0.5 && f.dot(h.normalize()) < arc) {
         return false;
      }

      Vec3 mid = v.position().add(0.0, v.getBbHeight() * 0.6, 0.0);
      double chest = Math.min(2.2, this.w.getBbHeight() * 0.7);
      return Senses.solidBetween(this.w.level(), this.w.position().add(0.0, chest, 0.0), mid, this.w) == null
         || Senses.solidBetween(this.w.level(), this.w.position().add(0.0, Math.min(1.2, chest), 0.0), mid, this.w) == null;
   }

   private void contact(ServerLevel l, int swing) {
      Blow b = this.now;
      LivingEntity aim = this.living(this.target);
      List<LivingEntity> hit = new ArrayList<>(l.getEntitiesOfClass(LivingEntity.class, this.w.getBoundingBox().inflate(b.reach + 0.5, 1.6, b.reach + 0.5), v -> v != this.w && v.isAlive() && (v == aim || this.may.test(v))));
      hit.removeIf(v -> !this.inWay(v, b.reach, b.arc));
      hit.sort(Comparator.comparingDouble(v -> v == aim ? -1.0 : this.w.distanceToSqr(v)));
      l.playSound(null, this.w.getX(), this.w.getY() + 2.0, this.w.getZ(), ModSounds.get("swing"), SoundSource.HOSTILE, 0.9F, (b.heavy ? 0.72F : 0.95F) + this.w.getRandom().nextFloat() * 0.1F);
      if (b.clip.equals("overhead")) {
         this.thud(l, this.w.position().add(Vec3.directionFromRotation(0.0F, this.w.yBodyRot).scale(2.0)));
      }

      int n = 0;

      for (LivingEntity v : hit) {
         if (n >= b.targets) {
            break;
         }

         if (v instanceof Player p && !this.w.dares(l, p)) {
            continue;
         }

         if (this.wound(l, v, b.power * this.power * (n == 0 ? 1.0F : 0.75F), b.heavy)) {
            n++;
            this.landed++;
            if (v.isAlive()) {
               this.push(v, b);
               if (n == 1 && swing == b.at.length - 1 && (b.kind == Kind.SEIZE || b.kind == Kind.PIN) && v instanceof Player p && Settings.grabs) {
                  this.now = null;
                  this.seize(l, p, b.kind == Kind.PIN ? PIN : LIFT);
                  return;
               }
            }
         } else if (v instanceof Player p && p.isBlocking() && b.heavy) {
            p.getCooldowns().addCooldown(p.getUseItem().getItem(), 70);
            p.stopUsingItem();
            l.broadcastEntityEvent(p, (byte)30);
         }
      }

      this.w.afterBlow(l, b.clip, n, aim);
   }

   private void push(LivingEntity v, Blow b) {
      Vec3 out = v.position().subtract(this.w.position()).multiply(1.0, 0.0, 1.0);
      out = out.lengthSqr() < 1.0E-3 ? Vec3.directionFromRotation(0.0F, this.w.yBodyRot) : out.normalize();
      double keep = 1.0 - v.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
      if (b.kind == Kind.PULL) {
         v.setDeltaMovement(out.scale(-0.85 * keep).add(0.0, 0.16, 0.0));
      } else {
         v.setDeltaMovement(v.getDeltaMovement().scale(0.3).add(out.scale(b.push * keep)).add(0.0, (b.lift + 0.12) * keep, 0.0));
      }

      v.hurtMarked = true;
      if (b.heavy) {
         v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
      }
   }

   private float base() {
      return (float)(this.w.getAttributeValue(Attributes.ATTACK_DAMAGE) * Settings.damage);
   }

   private boolean wound(ServerLevel l, LivingEntity v, float mult, boolean heavy) {
      if (!v.hurt(this.w.damageSources().mobAttack(this.w), this.base() * mult)) {
         return false;
      }

      Gore.burst(l, v, this.w, heavy);
      this.w.tell(1, v);
      return true;
   }

   private void thud(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y - 0.4, at.z);
      l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(p)), at.x, at.y + 0.1, at.z, 28, 0.6, 0.1, 0.6, 0.12);
      l.playSound(null, at.x, at.y, at.z, ModSounds.get("thud"), SoundSource.HOSTILE, 1.3F, 0.8F);
      this.w.tell(2, null);
   }

   // ------------------------------------------------------------------------------------------------ the grip
   boolean seize(ServerLevel l, Player p, int how) {
      if (p.isPassenger() || this.w.isVehicle()) {
         return false;
      }

      this.held = p.getUUID();
      this.w.grasp(how, p);
      if (!p.startRiding(this.w, true)) {
         this.w.grasp(NONE, null);
         return false;
      }

      this.mode = how;
      this.g = this.actT = this.bites = this.struggle = 0;
      this.struggleCd = 8;
      this.hurtWhileHolding = 0.0F;
      this.act = "";
      this.w.state(WendigoEntity.GRIP);
      this.w.getNavigation().stop();
      if (how == PIN) {
         this.thud(l, p.position());
      } else {
         this.play("lift");
      }

      p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
      return true;
   }

   private void play(String a) {
      this.act = a;
      this.actT = 0;
      this.w.playAction(a);
   }

   void release(boolean reeling) {
      LivingEntity v = this.living(this.held);
      this.mode = NONE;
      this.act = "";
      this.held = null;
      this.w.grasp(NONE, null);
      if (v != null && v.getVehicle() == this.w) {
         v.stopRiding();
      }

      this.cool = 30;
      if (reeling) {
         this.w.act("stagger", 26);
      }
   }

   private boolean canFinish(LivingEntity v) {
      return Settings.finishers
         && this.w.level().getDifficulty() != Difficulty.EASY
         && v.getHealth() + v.getAbsorptionAmount() <= Math.max(6.0F, v.getMaxHealth() * 0.35F);
   }

   private void kill(ServerLevel l, LivingEntity v) {
      this.release(false);
      v.invulnerableTime = 0;
      l.playSound(null, v.getX(), v.getY() + 1.0, v.getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.8F, 0.8F);
      l.playSound(null, v.getX(), v.getY() + 1.0, v.getZ(), ModSounds.get("tear"), SoundSource.HOSTILE, 1.6F, 0.9F);
      Gore.burst(l, v, this.w, true);
      this.w.tell(3, v);
      v.hurt(this.w.damageSources().mobAttack(this.w), 400.0F);
      this.w.afterBlow(l, "finish", 1, v);
   }

   private void grip(ServerLevel l) {
      LivingEntity v = this.living(this.held);
      this.g++;
      if (v == null || v.isRemoved() || v instanceof Player p && (p.isCreative() || p.isSpectator())) {
         this.release(false);
         this.w.state(WendigoEntity.STALK);
         return;
      }

      if (this.struggleCd > 0) {
         this.struggleCd--;
      }

      if (v.getVehicle() != this.w) {
         // every press of the sneak key is a jerk against the grip
         if (this.struggleCd == 0) {
            this.struggle++;
            this.struggleCd = 6;
         }

         if (this.struggle >= (this.mode == PIN ? 9 : 7) || v.distanceTo(this.w) > 4.0F) {
            this.escape(l, v);
            return;
         }

         v.startRiding(this.w, true);
      }

      if (this.hurtWhileHolding >= 9.0F || this.w.isOnFire()) {
         this.escape(l, v);
         return;
      }

      this.w.getNavigation().stop();
      this.w.setDeltaMovement(0.0, this.w.getDeltaMovement().y, 0.0);
      this.actT++;
      if (this.mode == PIN) {
         this.pinned(l, v);
      } else {
         this.lifted(l, v);
      }
   }

   private void escape(ServerLevel l, LivingEntity v) {
      this.release(true);
      l.playSound(null, this.w.getX(), this.w.getY() + 2.5, this.w.getZ(), ModSounds.get("hurt"), SoundSource.HOSTILE, 1.8F, 0.92F);
      Vec3 out = v.position().subtract(this.w.position()).multiply(1.0, 0.0, 1.0);
      v.setDeltaMovement((out.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, this.w.yBodyRot) : out.normalize()).scale(0.55).add(0.0, 0.2, 0.0));
      v.hurtMarked = true;
      this.w.state(WendigoEntity.CHASE);
   }

   private void pinned(ServerLevel l, LivingEntity v) {
      if (this.act.isEmpty()) {
         if (this.g > 16 && this.actT > 14) {
            this.play(this.canFinish(v) ? "finish_floor" : (this.bites % 2 == 0 ? "pin_rake" : "pin_bite"));
         }

         return;
      }

      Clips.Clip c = Clips.of(this.act);
      if (this.actT == c.contact()) {
         if (this.act.equals("finish_floor")) {
            this.kill(l, v);
            return;
         }

         v.invulnerableTime = 0;
         this.wound(l, v, this.act.equals("pin_bite") ? 0.62F : 0.48F, true);
         this.bites++;
      }

      if (this.actT >= c.ticks()) {
         this.act = "";
         this.actT = 0;
         if (this.bites >= 3 && !this.canFinish(v)) {
            // it lets go on purpose: a hunt that is over is over
            this.release(false);
            this.w.act("leap_back", 14);
            this.w.state(WendigoEntity.CHASE);
         }
      }
   }

   private void lifted(ServerLevel l, LivingEntity v) {
      Clips.Clip c = Clips.of(this.act);
      if (this.actT == c.contact()) {
         Vec3 f = Vec3.directionFromRotation(0.0F, this.w.yBodyRot);
         switch (this.act) {
            case "lift" -> {
               v.invulnerableTime = 0;
               this.wound(l, v, 0.4F, false);
               this.w.playSound(ModSounds.get("roar"), 1.6F, 0.9F);
            }
            case "throw" -> {
               this.release(false);
               v.setPos(this.w.getX() + f.x * 1.3, this.w.getY() + 1.3, this.w.getZ() + f.z * 1.3);
               v.setDeltaMovement(f.scale(1.25).add(0.0, 0.34, 0.0));
               v.hurtMarked = true;
               this.thrown = v.getUUID();
               this.flight = 22;
               this.flightDir = f;
               this.w.playSound(ModSounds.get("swing"), 1.4F, 0.7F);
               this.w.state(WendigoEntity.CHASE);
               this.w.afterBlow(l, "throw", 1, v);
               return;
            }
            case "slam" -> {
               this.release(false);
               v.setPos(this.w.getX() + f.x * 1.35, this.w.getY() + 0.05, this.w.getZ() + f.z * 1.35);
               v.invulnerableTime = 0;
               this.wound(l, v, 1.15F, true);
               this.thud(l, v.position());
               l.playSound(null, v.getX(), v.getY(), v.getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.4F, 0.8F);
               v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false));
               this.w.state(WendigoEntity.CHASE);
               this.w.afterBlow(l, "slam", 1, v);
               return;
            }
            case "finish_throat", "finish_break" -> {
               this.kill(l, v);
               return;
            }
            default -> {
            }
         }
      }

      if (this.act.equals("lift") && this.actT >= c.ticks() - 2) {
         String next = this.canFinish(v) ? (this.w.getRandom().nextBoolean() ? "finish_throat" : "finish_break") : (this.wallAhead(l) || this.w.getRandom().nextInt(3) > 0 ? "throw" : "slam");
         this.play(next);
      } else if (this.actT > c.ticks() + 4) {
         this.release(false);
         this.w.state(WendigoEntity.CHASE);
      }
   }

   /** it likes to throw people at things */
   private boolean wallAhead(ServerLevel l) {
      Vec3 a = this.w.position().add(0.0, 1.6, 0.0);
      return Senses.solidBetween(l, a, a.add(Vec3.directionFromRotation(0.0F, this.w.yBodyRot).scale(7.0)), this.w) != null;
   }

   private void fly(ServerLevel l) {
      if (this.flight > 0) {
         LivingEntity v = this.living(this.thrown);
         if (v == null) {
            this.flight = 0;
            return;
         }

         this.flight--;
         Vec3 mid = v.position().add(0.0, v.getBbHeight() * 0.5, 0.0);
         if (this.flight < 19 && Senses.solidBetween(l, mid, mid.add(this.flightDir.scale(0.75)), v) != null) {
            this.flight = 0;
            v.invulnerableTime = 0;
            v.hurt(this.w.damageSources().mobAttack(this.w), this.base() * 0.55F);
            v.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
            l.playSound(null, v.getX(), v.getY() + 1.0, v.getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.5F, 0.75F);
            this.thud(l, v.position());
         } else if (v.onGround() && this.flight < 14) {
            this.flight = 0;
         }
      }
   }

   /** where the victim is held, in front of and above the feet of the Wendigo */
   Vec3 hold(int mode, int t) {
      return mode == PIN ? new Vec3(0.0, 0.05, 1.15) : new Vec3(0.0, 0.25 + 1.12 * Mth.clamp((t - 2) / 13.0, 0.0, 1.0), 1.05);
   }
}
