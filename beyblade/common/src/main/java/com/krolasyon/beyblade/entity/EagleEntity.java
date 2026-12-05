package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.registry.ModItems;
import com.krolasyon.beyblade.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class EagleEntity extends BeybladeEntity {
   public static final int EA_EYE = 1;
   public static final int EA_FEATHER = 2;
   public static final int EA_TALON = 3;
   public static final int EA_WING = 4;
   public static final int EA_SKY = 5;
   public static final int EA_ESCAPE = 6;
   public static final int[] EA_DURATION = new int[]{0, 0, 60, 150, 70, 124, 44};
   public static final int[] EA_COOLDOWN = new int[]{0, 600, 450, 650, 550, 1100, 360};
   /** Uplift (ability 3): the longest push to the edge, and the climb up the wall with the rival on top. */
   public static final int U_PUSH_MAX = 34;
   public static final int U_LIFT = 14;
   /** Escape (ability 6): ticks in the air, and the highest point of the jump. */
   public static final int E_FLIGHT = 30;
   public static final double E_HEIGHT = 4.5;
   public static final int EYE_TICKS = 200;
   public static final int F_GATHER = 20;
   public static final int F_GAP = 12;
   public static final int F_BURSTS = 3;
   public static final int F_COUNT = 16;
   public static final int F_LIFE = 11;
   public static final float F_SPEED = 0.9F;
   public static final int T_SWOOP = 10;
   public static final int T_SWOOP_END = 26;
   public static final int T_CARRY = 32;
   public static final double T_LIFT = 7.0;
   public static final int W_OPEN = 8;
   public static final int W_CLOSE = 62;
   public static final double W_RADIUS = 3.3;
   public static final int S_DESCEND = 20;
   public static final int S_LANCES = 27;
   public static final int S_STEP = 3;
   public static final int S_FALL = 8;
   public static final int S_SCREECH = 104;
   public static final double S_RANGE = 14.0;
   public static final byte EV_DODGE = 90;
   public static final byte EV_GRAB = 91;
   public static final byte EV_SLAM = 92;
   public static final byte EV_SCREECH = 93;
   public static final byte EV_LIFT = 94;
   public static final byte EV_ESCAPE = 95;
   public static final byte EV_LAUNCH = 96;
   private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.6F, 0.3F, 1.0F), 1.3F);
   private static final DustParticleOptions SILVER = new DustParticleOptions(new Vector3f(0.9F, 0.9F, 1.0F), 1.0F);
   private final Set<Integer>[] burstHits = new Set[]{new HashSet(), new HashSet(), new HashSet()};
   private final Map<Integer, Integer> wingHit = new HashMap<>();
   private int grabTick = -1;
   public int dodgeTime = -1000;
   public int grabTime = -1000;
   public int slamTime = -1000;
   public int screechTime = -1000;
   public double dodgeX;
   public double dodgeY;
   public double dodgeZ;
   /** Client: when the climb with the rival on top began, when it was thrown into the sky, when Eagle took off. */
   public int liftTime = -1000;
   public int launchTime = -1000;
   public int escapeTime = -1000;
   public double escFromX;
   public double escFromY;
   public double escFromZ;
   // server: the uplift's phase and the escape's path
   private int upPhase;
   private int upMark;
   private Vec3 upDir = new Vec3(1.0, 0.0, 0.0);
   private double upCx;
   private double upCz;
   private boolean upArena;
   @Nullable
   private Entity lifted;
   private Vec3 escFrom = Vec3.ZERO;
   private Vec3 escTo = Vec3.ZERO;

   public EagleEntity(EntityType<? extends EagleEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public int nativeMode() {
      return 2;
   }

   @Override
   public String kindId() {
      return "eagle";
   }

   @Override
   public String abilityKey(int id) {
      return "ability.librabeyblade.eagle." + id;
   }

   @Override
   public int duration(int id) {
      return EA_DURATION[id];
   }

   @Override
   public int cooldown(int id) {
      return EA_COOLDOWN[id];
   }

   @Override
   public int buffAbility() {
      return 1;
   }

   @Override
   public int buffTicks() {
      return 200;
   }

   @Override
   public boolean requiresTarget(int id) {
      return id == 3;
   }

   @Override
   public int abilityCount() {
      return 6;
   }

   @Override
   public boolean buffReflects() {
      return false;
   }

   @Override
   public double buffSpeedMul() {
      return this.isShielded() ? 1.5 : 1.12;
   }

   @Override
   public float incomingMul() {
      return 0.9F;
   }

   @Override
   protected ItemStack defaultItem() {
      return new ItemStack((ItemLike)ModItems.EAGLE.get());
   }

   @Override
   protected float clientSpinSpeed(int ab, float at, float speed) {
      if (ab == 4) {
         return 105.0F;
      } else {
         return ab == 2 ? 90.0F : speed;
      }
   }

   @Override
   protected void onBuffStart(@Nullable Player owner) {
      this.play((SoundEvent)ModSounds.EAGLE_SCREECH.get(), 1.6F, 1.1F);
      Px.send((ServerLevel)this.level(), VIOLET, this.getX(), this.getY() + 0.6, this.getZ(), 30, 0.6, 0.4, 0.6, 0.0);
   }

   @Override
   public boolean tryDodge(BeybladeEntity attacker) {
      if (this.getAbility() == EA_ESCAPE && this.abilityTicks <= E_FLIGHT + 2) {
         // in the air: nothing can touch it
         return true;
      }
      if (!this.isShielded()) {
         return super.tryDodge(attacker);
      } else if (this.random.nextFloat() >= 0.5F) {
         return false;
      } else {
         Vec3 away = flat(this.position().subtract(attacker.position()));
         away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
         Vec3 side = new Vec3(-away.z, 0.0, away.x).scale(this.random.nextBoolean() ? 1.3 : -1.3).add(away.scale(0.5));
         this.level().broadcastEntityEvent(this, (byte)90);
         if (this.level().noCollision(this, this.getBoundingBox().move(side))) {
            this.setPos(this.getX() + side.x, this.getY(), this.getZ() + side.z);
         }

         this.setDeltaMovement(this.getDeltaMovement().add(side.scale(0.15)));
         this.play((SoundEvent)ModSounds.FEATHER_BURST.get(), 0.7F, 1.5F);
         return true;
      }
   }

   @Override
   protected boolean tickAbility(int ab, int t, @Nullable Player owner) {
      ServerLevel sl = (ServerLevel)this.level();
      switch (ab) {
         case 2:
            if (t == 1) {
               this.play((SoundEvent)ModSounds.FEATHER_WHIRL.get(), 1.6F, 1.0F);

               for (Set<Integer> s : this.burstHits) {
                  s.clear();
               }
            }

            this.hover(0.6, 0.25);

            for (int i = 0; i < 3; i++) {
               int age = t - (20 + i * 12);
               if (age == 0) {
                  this.play((SoundEvent)ModSounds.FEATHER_BURST.get(), 1.6F, 0.9F + (float)i * 0.15F);
               }

               if (age >= 0 && age < 11) {
                  double front = 0.8 + (double)((float)age * 0.9F);

                  for (Entity exx : this.enemiesWithin(front + 0.6)) {
                     double d = Math.sqrt(flat(exx.position().subtract(this.position())).lengthSqr());
                     if (!(d < front - 1.2) && this.burstHits[i].add(exx.getId())) {
                        Vec3 out = flat(exx.position().subtract(this.position()));
                        out = out.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
                        if (exx instanceof BeybladeEntity b) {
                           b.damageSpin(32.0F, this);
                           b.setDeltaMovement(b.getDeltaMovement().add(out.scale(0.35)));
                        } else if (exx instanceof LivingEntity l) {
                           l.hurt(this.damageSources().indirectMagic(this, owner), 3.0F);
                           l.knockback(0.5, -out.x, -out.z);
                        }

                        Px.send(sl, SILVER, exx.getX(), exx.getY() + 0.5, exx.getZ(), 6, 0.2, 0.2, 0.2, 0.0);
                     }
                  }
               }
            }

            return true;
         case 3:
            return this.uplift(t, owner, sl);
         case 6:
            return this.escape(t, owner, sl);
         case 4:
            if (t == 1) {
               this.wingHit.clear();
               this.play((SoundEvent)ModSounds.WING_BLADE.get(), 1.8F, 1.0F);
            }

            if (t == 38) {
               this.play((SoundEvent)ModSounds.WING_BLADE.get(), 1.4F, 1.15F);
            }

            if (this.target != null && t > 8 && t < 62) {
               Vec3 d = flat(this.target.position().subtract(this.position()));
               if (d.lengthSqr() > 1.0) {
                  this.setDeltaMovement(this.getDeltaMovement().scale(0.6).add(d.normalize().scale(0.18)));
               }
            } else {
               this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, 1.0, 0.7));
            }

            if (t >= 8 && t < 62) {
               for (Entity ex : this.enemiesWithin(3.8)) {
                  Integer last = this.wingHit.get(ex.getId());
                  if (last == null || t - last >= 8) {
                     this.wingHit.put(ex.getId(), t);
                     Vec3 relx = flat(ex.position().subtract(this.position()));
                     Vec3 out = relx.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : relx.normalize();
                     Vec3 tang = new Vec3(out.z, 0.0, -out.x);
                     if (ex instanceof BeybladeEntity b) {
                        b.damageSpin(42.0F, this);
                        b.setDeltaMovement(b.getDeltaMovement().add(tang.scale(0.55)).add(out.scale(0.35)).add(0.0, 0.1, 0.0));
                     } else if (ex instanceof LivingEntity l) {
                        l.hurt(this.damageSources().indirectMagic(this, owner), 6.0F);
                        l.knockback(0.9, -out.x, -out.z);
                     }

                     Px.send(sl, ParticleTypes.SWEEP_ATTACK, ex.getX(), ex.getY() + 0.5, ex.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                     Px.send(sl, ParticleTypes.ELECTRIC_SPARK, ex.getX(), ex.getY() + 0.5, ex.getZ(), 10, 0.2, 0.2, 0.2, 0.3);
                     this.play((SoundEvent)ModSounds.CLASH.get(), 1.0F, 1.3F);
                  }
               }
            }

            return true;
         case 5:
            if (t == 1) {
               this.play((SoundEvent)ModSounds.EAGLE_SCREECH.get(), 2.4F, 0.8F);
            }

            if (t == 20) {
               this.play((SoundEvent)ModSounds.LANCE_RAIN.get(), 2.2F, 1.0F);
            }

            if (t < 112) {
               this.hover(1.5, 0.2);
            } else {
               this.setNoGravity(false);
            }

            int rel = t - 20 - 8;
            if (rel >= 0 && rel % 3 == 0 && rel / 3 < 27) {
               Entity tgt = this.lanceTarget(rel / 3);
               if (tgt != null) {
                  if (tgt instanceof BeybladeEntity b) {
                     b.damageSpin(26.0F, this);
                     b.setDeltaMovement(b.getDeltaMovement().add(0.0, 0.2, 0.0));
                  } else if (tgt instanceof LivingEntity l) {
                     l.invulnerableTime = 0;
                     l.hurt(this.damageSources().indirectMagic(this, owner), 4.0F);
                  }

                  Px.send(sl, ParticleTypes.END_ROD, tgt.getX(), tgt.getY() + 0.3, tgt.getZ(), 8, 0.2, 0.1, 0.2, 0.15);
               }
            }

            if (t == 104) {
               this.play((SoundEvent)ModSounds.EAGLE_SCREECH.get(), 2.6F, 0.7F);
               this.level().broadcastEntityEvent(this, (byte)93);

               for (Entity e : this.enemiesWithin(14.0)) {
                  Vec3 out = flat(e.position().subtract(this.position()));
                  out = out.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
                  if (e instanceof BeybladeEntity b) {
                     b.damageSpin(60.0F, this);
                     b.setDeltaMovement(b.getDeltaMovement().add(out.scale(0.6)));
                  } else if (e instanceof LivingEntity l) {
                     l.hurt(this.damageSources().indirectMagic(this, owner), 6.0F);
                     l.knockback(1.0, -out.x, -out.z);
                  }
               }
            }

            return true;
         default:
            return false;
      }
   }

   // ------------------------------------------------------------------ ability 3: the uplift
   /**
    * Eagle charges the rival, drives it to the edge of the bowl, gets under it and climbs the wall with the rival
    * riding on top, then throws it high into the sky; it comes crashing back down.
    */
   private boolean uplift(int t, @Nullable Player owner, ServerLevel sl) {
      Entity tg = this.target;
      if (t == 1) {
         this.upPhase = 0;
         this.play((SoundEvent)ModSounds.EAGLE_SCREECH.get(), 1.8F, 1.0F);
         StadiumEntity st = StadiumEntity.near(this);
         this.upArena = st != null;
         if (st != null) {
            this.upCx = st.getX();
            this.upCz = st.getZ();
         }
      }
      if (tg == null || !tg.isAlive()) {
         this.release();
         if (this.upPhase < 3) {
            this.endAbilityEarly();
         }
         return true;
      }
      switch (this.upPhase) {
         case 0 -> {
            // the charge
            if (t == 3) {
               this.play((SoundEvent)ModSounds.SKY_DIVE.get(), 1.4F, 1.2F);
            }
            Vec3 d = flat(tg.position().subtract(this.position()));
            double len = d.length();
            if (len < 1.3) {
               this.upPhase = 1;
               this.upMark = t;
               Vec3 out = this.upArena ? flat(tg.position().subtract(new Vec3(this.upCx, tg.getY(), this.upCz))) : d;
               if (out.lengthSqr() < 0.04) {
                  out = d.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : d;
               }
               this.upDir = out.normalize();
               this.play((SoundEvent)ModSounds.CLASH_HEAVY.get(), 1.4F, 1.2F);
               this.level().broadcastEntityEvent(this, EV_GRAB);
               this.hit(tg, 18.0F, 3.0F, owner);
            } else if (t > 30) {
               this.endAbilityEarly();
            } else {
               Vec3 v = d.scale(Math.min(1.0, 0.95 / len));
               this.setDeltaMovement(v.x, this.getDeltaMovement().y, v.z);
            }
         }
         case 1 -> {
            // drive it to the edge of the bowl, Eagle right behind it
            int k = t - this.upMark;
            Vec3 tv = this.upDir.scale(0.5);
            tg.setDeltaMovement(tv.x, tg.getDeltaMovement().y, tv.z);
            tg.hurtMarked = true;
            Vec3 behind = flat(tg.position().subtract(this.upDir.scale(0.85)).subtract(this.position()));
            this.setDeltaMovement(behind.x * 0.8 + tv.x, this.getDeltaMovement().y, behind.z * 0.8 + tv.z);
            if (k % 2 == 0) {
               Vec3 m = this.position().add(tg.position()).scale(0.5);
               Px.send(sl, ParticleTypes.ELECTRIC_SPARK, m.x, m.y + 0.4, m.z, 3, 0.1, 0.1, 0.1, 0.2);
               Px.send(sl, ParticleTypes.CLOUD, this.getX(), this.getY() + 0.1, this.getZ(), 1, 0.1, 0.0, 0.1, 0.01);
            }
            if (k % 6 == 0) {
               this.hit(tg, 4.0F, 0.0F, owner);
               this.play((SoundEvent)ModSounds.GRIND.get(), 1.0F, 1.3F);
            }
            double r = this.upArena ? Math.hypot(tg.getX() - this.upCx, tg.getZ() - this.upCz) : 0.0;
            boolean edge = this.upArena ? r > StadiumEntity.BOWL_R - 1.6 : k >= 16;
            if (edge || k >= U_PUSH_MAX) {
               // at the wall: Eagle gets under it
               this.upPhase = 2;
               this.upMark = t;
               this.lifted = tg;
               tg.setNoGravity(true);
               this.setNoGravity(true);
               this.level().broadcastEntityEvent(this, EV_LIFT);
               this.play((SoundEvent)ModSounds.WING_BLADE.get(), 1.6F, 0.9F);
               this.play((SoundEvent)ModSounds.WALL_HIT.get(), 1.4F, 0.8F);
            }
         }
         case 2 -> {
            // up the wall, the rival riding on top of Eagle
            int k = t - this.upMark;
            double out = k < U_LIFT / 2 ? 0.06 : 0.0;
            this.setDeltaMovement(this.upDir.x * out, 0.42, this.upDir.z * out);
            tg.setPos(this.getX(), this.getY() + 0.75, this.getZ());
            tg.setDeltaMovement(this.getDeltaMovement());
            tg.hurtMarked = true;
            tg.fallDistance = 0.0F;
            Px.send(sl, VIOLET, this.getX(), this.getY() + 0.2, this.getZ(), 3, 0.25, 0.1, 0.25, 0.0);
            Px.send(sl, ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 1, 0.1, 0.0, 0.1, 0.02);
            if (k % 4 == 0) {
               this.hit(tg, 3.0F, 0.0F, owner);
            }
            if (k >= U_LIFT) {
               // the throw: the rival goes up into the sky, Eagle drops back into the bowl
               this.upPhase = 3;
               this.upMark = t;
               this.release();
               Vec3 in = this.upDir.scale(-0.2);
               tg.setDeltaMovement(in.x, 1.3, in.z);
               tg.hurtMarked = true;
               this.hit(tg, 30.0F, 3.0F, owner);
               if (tg instanceof BeybladeEntity b) {
                  b.stun(40);
               }
               this.setNoGravity(false);
               this.setDeltaMovement(this.upDir.x * -0.35, 0.05, this.upDir.z * -0.35);
               this.level().broadcastEntityEvent(this, EV_LAUNCH);
               this.play((SoundEvent)ModSounds.SKY_LAUNCH.get(), 1.8F, 1.1F);
               this.play((SoundEvent)ModSounds.EAGLE_SCREECH.get(), 2.0F, 1.2F);
               Px.send(sl, ParticleTypes.EXPLOSION, tg.getX(), tg.getY(), tg.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
               Px.send(sl, SILVER, tg.getX(), tg.getY(), tg.getZ(), 30, 0.4, 0.2, 0.4, 0.0);
            }
         }
         case 3 -> {
            // it falls back out of the sky and crashes into the bowl
            int k = t - this.upMark;
            if (k > 6 && (tg.onGround() || tg.getDeltaMovement().y > -0.02 && tg.getDeltaMovement().y < 0.02 && k > 20)) {
               this.upPhase = 4;
               this.play((SoundEvent)ModSounds.METEOR_IMPACT.get(), 1.8F, 1.2F);
               this.level().broadcastEntityEvent(this, EV_SLAM);
               if (tg instanceof BeybladeEntity b) {
                  b.damageSpin(90.0F, this);
                  b.stun(25);
               } else if (tg instanceof LivingEntity l) {
                  l.hurt(this.damageSources().indirectMagic(this, owner), 8.0F);
               }
               Px.send(sl, ParticleTypes.EXPLOSION, tg.getX(), tg.getY() + 0.2, tg.getZ(), 2, 0.4, 0.1, 0.4, 0.0);
               Px.send(sl, ParticleTypes.CLOUD, tg.getX(), tg.getY() + 0.1, tg.getZ(), 20, 0.8, 0.1, 0.8, 0.05);
               AnimeMoves.zone(this, tg.position(), ArenaZones.CRATER, 2.0, 900);
               this.abilityTicks = Math.max(this.abilityTicks, EA_DURATION[3] - 12);
            }
         }
         default -> {
         }
      }
      return true;
   }

   private void hit(Entity tg, float spin, float hearts, @Nullable Player owner) {
      if (tg instanceof BeybladeEntity b) {
         b.damageSpin(spin, this);
      } else if (hearts > 0.0F && tg instanceof LivingEntity l) {
         l.hurt(this.damageSources().indirectMagic(this, owner), hearts);
      }
   }

   /** Lets go of the rival held up on top. */
   private void release() {
      if (this.lifted != null) {
         this.lifted.setNoGravity(false);
         this.lifted = null;
      }
   }

   @Override
   protected void endAbility() {
      this.release();
      super.endAbility();
   }

   // ------------------------------------------------------------------ ability 6: the escape
   /**
    * Eagle's escape: it leaps up off the floor and glides away from the rival in a high arc over the bowl, nothing
    * can touch it in the air, and it lands far away with a gust of its wings.
    */
   private boolean escape(int t, @Nullable Player owner, ServerLevel sl) {
      if (t == 1) {
         this.escFrom = this.position();
         // away from the nearest rival, staying in the bowl
         Entity near = null;
         double best = 1.0E9;
         for (Entity o : this.enemiesWithin(16.0)) {
            double d = o.distanceToSqr(this);
            if (d < best) {
               best = d;
               near = o;
            }
         }
         Vec3 away = near != null ? flat(this.position().subtract(near.position())) : Vec3.ZERO;
         if (away.lengthSqr() < 1.0E-4) {
            double a = this.random.nextDouble() * Math.PI * 2.0;
            away = new Vec3(Math.cos(a), 0.0, Math.sin(a));
         }
         away = away.normalize();
         // a curve: half to the side, so it swoops round the rival rather than straight back
         Vec3 side = new Vec3(-away.z, 0.0, away.x).scale(this.random.nextBoolean() ? 0.5 : -0.5);
         Vec3 to = this.position().add(away.add(side).normalize().scale(6.5));
         StadiumEntity st = StadiumEntity.near(this);
         if (st != null) {
            Vec3 c = new Vec3(st.getX(), to.y, st.getZ());
            Vec3 rel = flat(to.subtract(c));
            double max = StadiumEntity.BOWL_R - 2.5;
            if (rel.length() > max) {
               to = c.add(rel.normalize().scale(max));
            }
         }
         this.escTo = new Vec3(to.x, this.getY(), to.z);
         this.level().broadcastEntityEvent(this, EV_ESCAPE);
         this.play((SoundEvent)ModSounds.EAGLE_SCREECH.get(), 1.8F, 1.3F);
         this.play((SoundEvent)ModSounds.WING_BLADE.get(), 1.4F, 1.4F);
         Px.send(sl, ParticleTypes.CLOUD, this.getX(), this.getY() + 0.1, this.getZ(), 16, 0.6, 0.05, 0.6, 0.05);
         Px.send(sl, SILVER, this.getX(), this.getY() + 0.3, this.getZ(), 20, 0.5, 0.2, 0.5, 0.0);
      }
      if (t <= E_FLIGHT) {
         double f = t / (double)E_FLIGHT;
         Vec3 p = this.escFrom.lerp(this.escTo, f * f * (3.0 - 2.0 * f)).add(0.0, Math.sin(f * Math.PI) * E_HEIGHT, 0.0);
         this.setNoGravity(true);
         this.setDeltaMovement(p.subtract(this.position()));
         this.fallDistance = 0.0F;
         if (t % 2 == 0) {
            Px.send(sl, VIOLET, this.getX(), this.getY() + 0.3, this.getZ(), 3, 0.2, 0.1, 0.2, 0.0);
         }
         if (t == E_FLIGHT / 2) {
            this.play((SoundEvent)ModSounds.WING_BLADE.get(), 1.2F, 1.6F);
         }
         return true;
      }
      if (t == E_FLIGHT + 1) {
         // the landing: a gust of the wings throws back whatever is near
         this.setNoGravity(false);
         this.setDeltaMovement(this.getDeltaMovement().multiply(0.3, 0.0, 0.3));
         this.play((SoundEvent)ModSounds.FEATHER_BURST.get(), 1.4F, 1.0F);
         this.play((SoundEvent)ModSounds.LAND.get(), 1.2F, 0.9F);
         for (int i = 0; i < 20; i++) {
            double a = i / 20.0 * Math.PI * 2.0;
            Px.send(sl, ParticleTypes.CLOUD, this.getX() + Math.cos(a) * 0.6, this.getY() + 0.1, this.getZ() + Math.sin(a) * 0.6, 1, 0.0, 0.0, 0.0, 0.0);
         }
         for (Entity o : this.enemiesWithin(2.8)) {
            Vec3 out = flat(o.position().subtract(this.position()));
            out = out.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
            if (o instanceof BeybladeEntity b) {
               b.damageSpin(12.0F, this);
               b.setDeltaMovement(b.getDeltaMovement().add(out.scale(0.5)));
            } else if (o instanceof LivingEntity l) {
               l.knockback(0.6, -out.x, -out.z);
            }
         }
         // a fresh burst of spin from the landing
         this.healSpin(10.0F);
      }
      return true;
   }

   @Nullable
   public Entity lanceTarget(int k) {
      List<Entity> list = new ArrayList<>(this.enemiesWithin(14.0));
      if (list.isEmpty()) {
         return null;
      } else {
         list.sort(Comparator.comparingInt(Entity::getId));
         return list.get(k % list.size());
      }
   }

   @Override
   public void handleEntityEvent(byte id) {
      switch (id) {
         case 90:
            this.dodgeTime = this.tickCount;
            this.dodgeX = this.getX();
            this.dodgeY = this.getY();
            this.dodgeZ = this.getZ();

            for (int i = 0; i < 14; i++) {
               Px.add(
                  this.level(),
                  i % 2 == 0 ? VIOLET : SILVER,
                  this.getX(),
                  this.getY() + 0.4,
                  this.getZ(),
                  this.random.nextGaussian() * 0.15,
                  0.08,
                  this.random.nextGaussian() * 0.15
               );
            }
            break;
         case 91:
            this.grabTime = this.tickCount;
            break;
         case 92:
            this.slamTime = this.tickCount;
            this.clientScar(3.0F);
            break;
         case 93:
            this.screechTime = this.tickCount;
            break;
         case EV_LIFT:
            this.liftTime = this.tickCount;
            break;
         case EV_LAUNCH:
            this.launchTime = this.tickCount;
            break;
         case EV_ESCAPE:
            this.escapeTime = this.tickCount;
            this.escFromX = this.getX();
            this.escFromY = this.getY();
            this.escFromZ = this.getZ();
            break;
         default:
            super.handleEntityEvent(id);
      }
   }

   @Override
   protected void clientBuffParticles(Level lv) {
      if (this.random.nextInt(2) == 0) {
         double a = this.random.nextDouble() * Math.PI * 2.0;
         Px.add(
            lv,
            VIOLET,
            this.getX() + Math.cos(a) * 0.5,
            this.getY() + 0.5,
            this.getZ() + Math.sin(a) * 0.5,
            -this.getDeltaMovement().x * 0.3,
            0.02,
            -this.getDeltaMovement().z * 0.3
         );
      }
   }

   @Override
   protected void clientAbilityParticles(int ab, float at, Level lv) {
      switch (ab) {
         case 2:
            if (at < 20.0F) {
               double ax = this.random.nextDouble() * Math.PI * 2.0;
               Px.add(
                  lv,
                  SILVER,
                  this.getX() + Math.cos(ax) * 2.5,
                  this.getY() + 0.6,
                  this.getZ() + Math.sin(ax) * 2.5,
                  -Math.cos(ax) * 0.2,
                  0.0,
                  -Math.sin(ax) * 0.2
               );
            }
            break;
         case 3:
            Px.add(lv, VIOLET, this.getX(), this.getY() + 0.3, this.getZ(), 0.0, -0.05, 0.0);
            break;
         case 4:
            if (at > 8.0F && at < 62.0F) {
               double ax = this.random.nextDouble() * Math.PI * 2.0;
               Px.add(
                  lv,
                  ParticleTypes.ELECTRIC_SPARK,
                  this.getX() + Math.cos(ax) * 3.3,
                  this.getY() + 0.4,
                  this.getZ() + Math.sin(ax) * 3.3,
                  0.0,
                  0.05,
                  0.0
               );
            }
            break;
         case 5:
            double a = this.random.nextDouble() * Math.PI * 2.0;
            double r = this.random.nextDouble() * 14.0;
            Px.add(
               lv,
               VIOLET,
               this.abilityX + Math.cos(a) * r,
               this.abilityY + 6.0 + this.random.nextDouble() * 6.0,
               this.abilityZ + Math.sin(a) * r,
               0.0,
               -0.1,
               0.0
            );
      }
   }

   public static AABB unused() {
      return new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
   }

   public static float clamp01(float x) {
      return Mth.clamp(x, 0.0F, 1.0F);
   }
}
