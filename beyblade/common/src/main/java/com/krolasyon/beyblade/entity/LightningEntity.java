package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.registry.ModItems;
import com.krolasyon.beyblade.registry.ModSounds;
import com.krolasyon.beyblade.world.WorldImpact;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Lightning L-Drago 100HF: Ryuga's left-spin dragon before it became Destruction. The same moves as L-Drago, burning
 * violet with the dark power, and a sixth one: Dark Power, which takes hold of the rival, drains it, throws it at its
 * own allies and ends in a dark blast.
 */
public class LightningEntity extends LDragoEntity {
   public static final int DR_DARK = 6;
   public static final int[] L_DURATION = new int[]{0, 0, 100, 170, 54, 84, 150};
   public static final int[] L_COOLDOWN = new int[]{0, 600, 500, 700, 400, 900, 1000};
   /** Possession: the dark power reaches the rival, holds it, then bursts. */
   public static final int DK_GRAB = 12;
   public static final int DK_BURST = 128;
   public static final byte EV_DARK = 116;
   public static final byte EV_DARK_BURST = 117;
   private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.55F, 0.08F, 0.95F), 1.6F);
   private static final DustParticleOptions LILAC = new DustParticleOptions(new Vector3f(0.85F, 0.55F, 1.0F), 1.2F);
   private static final DustParticleOptions VOID = new DustParticleOptions(new Vector3f(0.08F, 0.0F, 0.14F), 2.0F);
   /** Client: when the possession started and when it burst. */
   public int darkTime = -1000;
   public int darkBurstTime = -1000;
   public double burstX;
   public double burstY;
   public double burstZ;

   public LightningEntity(EntityType<? extends LightningEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public String kindId() {
      return "lightning";
   }

   @Override
   public String abilityKey(int id) {
      return "ability.librabeyblade.lightning." + id;
   }

   @Override
   public int abilityCount() {
      return 6;
   }

   @Override
   public int duration(int id) {
      return L_DURATION[id];
   }

   @Override
   public int cooldown(int id) {
      return L_COOLDOWN[id];
   }

   @Override
   public boolean requiresTarget(int id) {
      return id == 4 || id == 5 || id == 6;
   }

   @Override
   protected ItemStack defaultItem() {
      return new ItemStack((ItemLike)ModItems.LIGHTNING.get());
   }

   @Override
   protected ParticleOptions crimsonDust() {
      return VIOLET;
   }

   @Override
   protected ParticleOptions emberDust() {
      return LILAC;
   }

   @Override
   protected ParticleOptions flameParticle() {
      return ParticleTypes.DRAGON_BREATH;
   }

   // ------------------------------------------------------------------ the dark power always at work
   /** Strong, but not as strong as L-Drago Destruction (see LDragoEntity.dragoPower). */
   @Override
   protected float dragoPower() {
      return 1.2F;
   }

   @Override
   public float incomingMul() {
      return 0.86F;
   }

   @Override
   public boolean ldragoEffects() {
      return true;
   }

   /** Every clash, the dark power steals the rival's spin: what it takes flows into Lightning, in a violet stream. */
   @Override
   protected void stealOnClash(BeybladeEntity other, float dealt, float taken) {
      float steal = 6.0F + dealt * 0.4F;
      other.damageSpin(steal, this);
      this.healSpin(steal * 0.9F + taken * 0.3F);
      ServerLevel sl = (ServerLevel)this.level();
      Vec3 from = other.position().add(0.0, 0.4, 0.0);
      Vec3 to = this.position().add(0.0, 0.4, 0.0);
      for (int i = 0; i <= 6; i++) {
         Vec3 p = from.lerp(to, i / 6.0);
         Px.send(sl, i % 2 == 0 ? VIOLET : VOID, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
      }
      if (this.random.nextInt(3) == 0) {
         this.play((SoundEvent)ModSounds.DRAIN.get(), 0.9F, 0.8F);
      }
   }

   /**
    * Lightning's power reaches the sky: when it uses a move, the weather turns to a storm, and for its greatest moves
    * lightning strikes all round the stadium.
    */
   private void storm(int ab, int t) {
      ServerLevel sl = (ServerLevel)this.level();
      if (t == 1) {
         sl.setWeatherParameters(0, 900, true, true);
      }
      boolean big = ab == 5 || ab == DR_DARK || ab == 3;
      if (big && t % 14 == 7) {
         double a = this.random.nextDouble() * Math.PI * 2.0;
         double r = 6.0 + this.random.nextDouble() * 10.0;
         double x = this.getX() + Math.cos(a) * r;
         double z = this.getZ() + Math.sin(a) * r;
         net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(sl);
         if (bolt != null) {
            bolt.moveTo(x, sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z)), z);
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
         }
         Px.send(sl, VIOLET, x, this.getY() + 1.0, z, 20, 0.5, 1.5, 0.5, 0.0);
      }
      if (big && t % 4 == 0) {
         // the wind of the dark power tears at everything round it
         for (Entity o : this.enemiesWithin(8.0)) {
            if (o instanceof BeybladeEntity b && o != this.target) {
               Vec3 in = flat(this.position().subtract(b.position()));
               if (in.lengthSqr() > 1.0E-4) {
                  b.setDeltaMovement(b.getDeltaMovement().add(new Vec3(-in.z, 0.0, in.x).normalize().scale(0.05 * this.spinDir())));
               }
            }
         }
      }
   }

   @Override
   protected boolean tickAbility(int ab, int t, @Nullable Player owner) {
      this.storm(ab, t);
      if (ab != DR_DARK) {
         return super.tickAbility(ab, t, owner);
      }
      ServerLevel sl = (ServerLevel)this.level();
      if (this.target == null || !this.target.isAlive()) {
         if (t < DK_GRAB) {
            this.endAbilityEarly();
         }
         return true;
      }
      Entity tg = this.target;
      if (t == 1) {
         this.play((SoundEvent)ModSounds.DRAGON_ROAR.get(), 2.2F, 0.6F);
         this.play((SoundEvent)ModSounds.AURA.get(), 1.6F, 0.6F);
      }
      // Lightning slows down and gathers the darkness while the possession lasts
      this.setDeltaMovement(this.getDeltaMovement().multiply(0.75, 1.0, 0.75));
      if (t < DK_GRAB) {
         Vec3 from = this.position().add(0.0, 0.5, 0.0);
         Vec3 to = tg.position().add(0.0, 0.4, 0.0);
         Vec3 p = from.lerp(to, t / (double)DK_GRAB);
         Px.send(sl, VIOLET, p.x, p.y, p.z, 6, 0.15, 0.15, 0.15, 0.0);
         return true;
      }
      if (t == DK_GRAB) {
         // the darkness reaches the rival's blader too
         if (tg instanceof BeybladeEntity tb && tb.getOwner() != null) {
            tb.getOwner().addEffect(new MobEffectInstance(MobEffects.DARKNESS, DK_BURST - DK_GRAB + 20, 0));
         }
         this.play((SoundEvent)ModSounds.DRAIN.get(), 2.0F, 0.5F);
         this.level().broadcastEntityEvent(this, EV_DARK);
      }
      if (t < DK_BURST) {
         if (t % 3 == 0) {
            Px.send(sl, ParticleTypes.WITCH, tg.getX(), tg.getY() + 0.5, tg.getZ(), 4, 0.35, 0.35, 0.35, 0.0);
            Px.send(sl, VOID, tg.getX(), tg.getY() + 0.3, tg.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
         }
         if (t % 20 == DK_GRAB % 20) {
            this.play((SoundEvent)ModSounds.DRAIN.get(), 1.2F, 0.6F);
         }
         if (tg instanceof BeybladeEntity b) {
            // drained: the rival's spin flows into Lightning
            b.damageSpin(1.8F, this);
            this.healSpin(1.3F);
            // and it is no longer its blader's: it is thrown at its own allies, or reels round the bowl
            BeybladeEntity mate = null;
            double best = 100.0;
            for (Entity o : this.enemiesWithin(24.0)) {
               if (o != b && o instanceof BeybladeEntity ob && ob.isAlive()) {
                  double d = ob.distanceToSqr(b);
                  if (d < best) {
                     best = d;
                     mate = ob;
                  }
               }
            }
            Vec3 v = b.getDeltaMovement();
            if (mate != null) {
               Vec3 to = flat(mate.position().subtract(b.position()));
               if (to.lengthSqr() > 1.0E-4) {
                  b.setDeltaMovement(v.add(to.normalize().scale(0.07)));
               }
               if (best < 1.4 && t % 10 == 0) {
                  mate.damageSpin(9.0F, this);
                  mate.setDeltaMovement(mate.getDeltaMovement().add(flat(mate.position().subtract(b.position())).normalize().scale(0.5)));
                  this.play((SoundEvent)ModSounds.CLASH_HEAVY.get(), 1.4F, 0.7F);
               }
            } else if (t % 5 == 0) {
               double a = this.random.nextDouble() * Math.PI * 2.0;
               b.setDeltaMovement(v.add(Math.cos(a) * 0.22, 0.0, Math.sin(a) * 0.22));
            }
         } else if (tg instanceof LivingEntity l) {
            if (t % 20 == 0) {
               l.hurt(this.damageSources().indirectMagic(this, owner), 2.0F);
               l.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
               l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
               l.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
               this.healSpin(4.0F);
            }
         }
         return true;
      }
      if (t == DK_BURST) {
         // the darkness inside the rival bursts
         this.play((SoundEvent)ModSounds.METEOR_IMPACT.get(), 2.2F, 0.7F);
         this.play((SoundEvent)ModSounds.SHOCKWAVE.get(), 1.8F, 0.8F);
         this.level().broadcastEntityEvent(this, EV_DARK_BURST);
         Vec3 c = tg.position();
         Px.send(sl, ParticleTypes.DRAGON_BREATH, c.x, c.y + 0.5, c.z, 60, 1.2, 0.5, 1.2, 0.05);
         Px.send(sl, VIOLET, c.x, c.y + 0.6, c.z, 40, 1.5, 0.8, 1.5, 0.0);
         WorldImpact.shockwave(sl, this, c, 6.0);
         AnimeMoves.zone(this, c, ArenaZones.CRACKS, 3.5, 1200);
         AnimeMoves.zone(this, c, ArenaZones.CRATER, 2.2, 1200);
         for (Entity o : this.enemiesWithin(30.0)) {
            double d = o.distanceTo(tg);
            if (d > 4.0) {
               continue;
            }
            float k = (float)(1.0 - d / 4.0);
            Vec3 out = flat(o.position().subtract(c));
            out = out.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
            if (o instanceof BeybladeEntity b) {
               b.damageSpin(o == tg ? 32.0F : 14.0F * k, this);
               b.setDeltaMovement(b.getDeltaMovement().add(out.scale(0.4 + 0.5 * k)).add(0.0, 0.25, 0.0));
            } else if (o instanceof LivingEntity l) {
               l.hurt(this.damageSources().indirectMagic(this, owner), 6.0F * Math.max(0.4F, k));
               l.knockback(1.2 * k, -out.x, -out.z);
            }
         }
      }
      return true;
   }

   /** Arena marks of Lightning's moves (AnimeMoves). */
   static void arena(BeybladeEntity e, ServerLevel l, int ab, int t, Vec3 c) {
      if (ab == 5 && t == 40) {
         // Life Destructor: the violet pillar's shockwave tears up the whole bowl
         StadiumEntity st = StadiumEntity.near(e);
         if (st != null) {
            st.addZone(ArenaZones.CRACKS, st.getX(), st.getZ(), 10.0, 1400, e);
         } else {
            AnimeMoves.zone(e, ArenaZones.CRACKS, 9.0, 1400);
         }
         WorldImpact.shockwave(l, e, c, 14.0);
      }
   }

   @Override
   public void handleEntityEvent(byte id) {
      if (id == EV_DARK) {
         this.darkTime = this.tickCount;
      } else if (id == EV_DARK_BURST) {
         this.darkBurstTime = this.tickCount;
         Entity t = this.level().getEntity(this.getTargetId());
         Entity at = t != null ? t : this;
         this.burstX = at.getX();
         this.burstY = at.getY();
         this.burstZ = at.getZ();
      } else {
         super.handleEntityEvent(id);
      }
   }

   @Override
   protected void clientAbilityParticles(int ab, float at, Level lv) {
      if (ab != DR_DARK) {
         super.clientAbilityParticles(ab, at, lv);
         return;
      }
      // dark smoke rising off Lightning while it holds the rival
      for (int i = 0; i < 2; i++) {
         double a = this.random.nextDouble() * Math.PI * 2.0;
         Px.add(lv, i == 0 ? VOID : VIOLET, this.getX() + Math.cos(a) * 0.6, this.getY() + 0.3, this.getZ() + Math.sin(a) * 0.6, 0.0, 0.06, 0.0);
      }
   }
}
