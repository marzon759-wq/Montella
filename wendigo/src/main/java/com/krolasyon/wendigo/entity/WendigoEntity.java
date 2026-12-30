package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.compat.CreatureBase;
import com.krolasyon.wendigo.game.Echoes;
import com.krolasyon.wendigo.game.Gore;
import com.krolasyon.wendigo.game.Memory;
import com.krolasyon.wendigo.game.Mimicry;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Shelters;
import com.krolasyon.wendigo.registry.ModItems;
import com.krolasyon.wendigo.registry.ModSounds;
import com.krolasyon.wendigo.voice.VoiceBridge;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.ForgeEventFactory;

public class WendigoEntity extends CreatureBase {
   public static final int ROAM = 0;
   public static final int STALK = 1;
   public static final int HIDE = 2;
   public static final int STARE = 3;
   public static final int MIMIC = 4;
   public static final int CIRCLE = 5;
   public static final int CHASE = 6;
   public static final int FLEE = 7;
   public static final int CROUCH = 8;
   public static final int FEED = 9;
   public static final int KNOCK = 10;
   public static final int BECKON = 11;
   public static final int EMERGE = 12;
   public static final int HUNT = 13;
   public static final int CARRY = 14;
   static final int PATIENCE = 3600;
   public static final int SCREAMING = 256;
   static final boolean DEBUG = System.getProperty("wendigo.test") != null;
   private static final String[] ACTIONS = new String[]{
      "scream",
      "roar",
      "swipe_l",
      "swipe_r",
      "lunge",
      "grab",
      "head_snap",
      "head_turn",
      "twitch",
      "flinch",
      "notice",
      "point",
      "leap_back",
      "rise",
      "drop",
      "emerge",
      "clack",
      "duck",
      "laugh",
      "knock",
      "warning",
      "counter",
      "recoil",
      "ear_snap",
      "bite",
      "backhand",
      "ambush",
      "maul",
      "feint",
      "ventriloquy",
      "stoop_strike"
   };
   private UUID targetId;
   private int stateTicks;
   private int think;
   private int seenTicks;
   private int unseenTicks;
   private int busy;
   private int scream;
   private int mimicCd = 160;
   private int screamCd;
   private int attackCd;
   private int douseCd;
   private int knockCd;
   private int ambientCd = 100;
   private int actCd;
   private int noTarget;
   private int hits;
   private int fleeT;
   private int knocks;
   private int knockClock;
   private float aggression;
   private boolean provoked;
   private boolean scareDone;
   private boolean quad;
   private Vec3 goal;
   private int goalAge;
   private String lure;
   private int lureT;
   private double lureFrom;
   private BlockPos door;
   private int voiceSeed;
   private final Map<UUID, Integer> wary = new HashMap<>();
   private final Map<String, Integer> learned = new HashMap<>();
   private final Map<UUID, Integer> known = new HashMap<>();
   private double lastD = -1.0;
   private int approachT;
   private UUID feedOn;
   private int feedT;
   private int dragT;
   private UUID preyId;
   private int huntT;
   private int huntCd = 800;
   private UUID carryId;
   private int carryT;
   private int struggle;
   private int struggleCd;
   private float carryDmg;
   private Vec3 lair;
   public static final int BAIT = 17;
   public static final int FLANK = 18;
   public static final int ECHO = 19;
   public static final int ENTRY = 20;
   public static final int BLUFF = 21;
   public static final int BRACE = 22;
   public static final int UNBRACE = 23;
   public static final int RAMPAGE = 24;
   public static final int CLING = 512;
   public static final int LOW = 1024;
   public static final int SCRAPING = 2048;
   public int lastDrip = -1;
   private boolean flattened;
   private int lowUntil;
   private int nextPlan = 120;
   private int nextDecoy;
   private int nextBluff;
   private int lastPlan = -1;
   private int planStart;
   private int launchUntil;
   private int quietAt;
   private int moving;
   private int doorAttempt;
   private int lastStep;
   private int waiting;
   private int maulCount;
   private int patrolAfter;
   private Vec3 soundPoint;
   private Vec3 ambushSpot;
   private Vec3 sampled;
   private Vec3 heading = Vec3.ZERO;
   private Vec3 exitPoint;
   private double initialDistance;
   private BlockPos alternate;
   private BlockPos visited;
   private boolean openedIt;
   private boolean scouting;
   private final WallGrip grip = new WallGrip();
   private LureEntity bait;
   private List<Echoes.Beat> tape = List.of();
   private int beat;
   private final LinkedHashMap<UUID, CompoundTag> profiles = new LinkedHashMap<>(16, 0.75F, true);
   private static final String[] REST = new String[]{"idle", "listen", "look", "scent", "sniff", "rattle"};
   private double gait;
   private boolean inStride;
   private int gazeEvent;
   private int stepVariant;
   private int lastState = -1;
   public static final int DEFEND = 15;
   public static final int SEARCH = 16;
   private UUID attackerId;
   private Vec3 lastContact;
   private int enemyUnseen;
   private int soundCd;
   private int counterWindup;
   private int trackLost;
   private int huntWindup;
   private UUID swingAt;
   private String attackClip;
   private int contactDelay;
   private int lastFireScan = -100;
   private boolean cachedFire;
   private BlockPos fireCenter;
   private boolean justAlerted;
   private int circleSign = 1;
   private Vec3 doorwayAxis;
   private int raidQuiet;
   private int raidSwings;
   private int raidHitIn;
   private int nextRaidLine;
   private UUID marked;
   private UUID remainingFood;
   private Vec3 raidOrigin;
   private boolean sweeping;

   public EntityDimensions getDimensions(Pose pose) {
      return this.flattened ? EntityDimensions.scalable(0.59F, 1.57F) : super.getDimensions(pose);
   }

   private void resize(boolean low) {
      if (this.flattened != low) {
         this.flattened = low;
         this.refreshDimensions();
      }
   }

   private void duckFor(int ticks) {
      this.lowUntil = Math.max(this.lowUntil, this.tickCount + ticks);
      this.flag(1024, true);
      this.resize(true);
   }

   private void posture() {
      if (this.level().isClientSide) {
         this.resize((this.getState() & 1024) != 0);
      } else {
         if (this.flattened
            && this.state() != 20
            && this.tickCount >= this.lowUntil
            && this.level().noCollision(this, super.getDimensions(this.getPose()).makeBoundingBox(this.position()))) {
            this.flag(1024, false);
            this.resize(false);
         }
      }
   }

   private CompoundTag profile(ServerPlayer p) {
      CompoundTag data = this.profiles.computeIfAbsent(p.getUUID(), k -> new CompoundTag());
      if (this.profiles.size() > 16) {
         this.profiles.remove(this.profiles.keySet().iterator().next());
      }

      return data;
   }

   private void record(ServerPlayer p, int plan, int delta) {
      CompoundTag data = this.profile(p);
      String key = "P" + plan;
      data.putInt(key, Math.max(-4, Math.min(5, data.getInt(key) + delta)));
      if (plan == 17 && this.bait != null && delta > 0) {
         data.putInt("Favorite", this.bait.shape() + 1);
      }
   }

   private void resetPlan() {
      if (this.bait != null && !this.bait.isRemoved() && this.level() instanceof ServerLevel l) {
         this.bait.shatter(l, false);
      }

      this.bait = null;
      this.tape = List.of();
      this.beat = 0;
      this.soundPoint = this.ambushSpot = null;
      this.waiting = 0;
      this.planStart = 0;
      this.goal = null;
   }

   private void observe(ServerLevel l, ServerPlayer p, boolean seen, double distance) {
      if (this.tickCount % 5 == 0) {
         if (this.sampled != null) {
            Vec3 delta = p.position().subtract(this.sampled).multiply(1.0, 0.0, 1.0);
            if (delta.lengthSqr() < 12.0 && (this.hasLineOfSight(p) || p.isSprinting() && distance < 22.0)) {
               this.heading = this.heading.scale(0.58).add(delta.scale(0.42));
               this.moving = delta.lengthSqr() > 0.16 ? Math.min(50, this.moving + 2) : Math.max(0, this.moving - 2);
               if (Settings.echoes
                  && !p.isShiftKeyDown()
                  && p.onGround()
                  && delta.lengthSqr() > 0.23
                  && this.tickCount - this.lastStep >= (p.isSprinting() ? 5 : 10)
                  && distance < 40.0) {
                  BlockPos floor = p.getOnPos();
                  BlockState st = l.getBlockState(floor);
                  if (!st.isAir()) {
                     Echoes.hear(l, p.position(), st.getSoundType(l, floor, p).getStepSound(), 0.99F, 0.74F);
                  }

                  this.lastStep = this.tickCount;
               }
            } else {
               this.heading = this.heading.scale(0.6);
               this.moving = 0;
            }
         }

         this.sampled = p.position();
         if (seen && this.seenTicks >= 15) {
            this.quietAt = this.tickCount + 25;
         }
      }
   }

   private Vec3 site(ServerLevel l, ServerPlayer p, boolean visible, boolean lead) {
      Vec3 view = p.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
      if (view.lengthSqr() < 0.5) {
         view = Vec3.directionFromRotation(0.0F, p.getYRot());
      }

      Vec3 lateral = new Vec3(-view.z, 0.0, view.x);
      Vec3 prediction = lead ? this.heading.scale(4.6) : Vec3.ZERO;
      if (prediction.length() > 7.0) {
         prediction = prediction.normalize().scale(7.0);
      }

      Vec3 best = null;
      double high = -10000.0;
      int side = this.profile(p).getInt("Side");
      if (side == 0) {
         side = this.random.nextBoolean() ? 1 : -1;
      }

      for (int i = 0; i < 20; i++) {
         double radius = visible ? (double)(8 + this.random.nextInt(8)) : (double)(5 + this.random.nextInt(6));
         double forward = visible ? radius : (lead ? 2.0 : -1.5) + (double)this.random.nextInt(7) - 3.0;
         double cross = visible ? this.random.nextGaussian() * 2.75 : radius * (double)(i < 14 ? side : -side);
         Vec3 trial = p.position().add(view.scale(forward)).add(lateral.scale(cross)).add(prediction);
         if (l.hasChunkAt(BlockPos.containing(trial))) {
            BlockPos at = Senses.ground(l, trial.x, trial.z);
            if (l.getWorldBorder().isWithinBounds(at)
               && !(Math.abs((double)at.getY() - p.getY()) > 4.0)
               && l.getFluidState(at).isEmpty()
               && l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP)
               && !Senses.isFire(l.getBlockState(at.below()))) {
               Vec3 pos = Vec3.atBottomCenterOf(at);
               if (l.noCollision(this, EntityDimensions.scalable(0.93F, visible ? 1.55F : 3.4F).makeBoundingBox(pos))) {
                  boolean sight = Senses.inSight(p, pos.add(0.0, visible ? 0.8 : 2.45, 0.0));
                  if (!visible || sight && !(view.dot(pos.subtract(p.position()).normalize()) < 0.62)) {
                     double score = -this.distanceToSqr(pos) * 0.012 - (double)Senses.light(l, at) * 0.24 + this.random.nextDouble() * 1.2;
                     if (visible) {
                        score -= Math.abs(cross) * 0.4;
                     } else {
                        if (!sight) {
                           score += 8.0;
                        }

                        if (i < 14) {
                           score += 3.0;
                        }

                        if (this.bait != null && pos.distanceToSqr(this.bait.position()) < 16.0 || pos.distanceToSqr(p.position()) < 17.0) {
                           continue;
                        }

                        if (this.position().lerp(pos, 0.5).distanceToSqr(p.position()) < 18.0) {
                           score -= 19.0;
                        }
                     }

                     if (score > high) {
                        high = score;
                        best = pos;
                     }
                  }
               }
            }
         }
      }

      if (best != null && !visible) {
         this.profile(p).putInt("Side", best.subtract(p.position()).dot(lateral) > 0.0 ? -1 : 1);
      }

      return best;
   }

   public boolean ownsLure(LureEntity e) {
      return this.bait == e && this.state() == 17;
   }

   public boolean lureNow(ServerPlayer p) {
      if (this.level() instanceof ServerLevel l
         && this.isAlive()
         && !this.isNoAi()
         && Settings.decoys
         && !p.isSpectator()
         && !p.isCreative()
         && p.isAlive()
         && p.level() == l
         && this.state() != 14
         && this.state() != 9
         && this.state() != 15
         && this.state() != 13
         && this.state() != 17
         && this.state() != 20
         && this.state() < 22) {
         if (this.state() == 19 || this.state() == 18 || this.state() == 21) {
            this.state(1);
         }

         if (!this.setBait(l, p, true)) {
            return false;
         }

         this.targetId = p.getUUID();
         this.busy = this.scream = 0;
         this.flag(256, false);
         this.swingAt = null;
         return true;
      }

      return false;
   }

   private boolean setBait(ServerLevel l, ServerPlayer p, boolean forceSheep) {
      Vec3 place = this.site(l, p, true, false);
      if (place != null && !Senses.fireNear(l, BlockPos.containing(place), 2)) {
         int fav = this.profile(p).getInt("Favorite");
         int kind = forceSheep ? 0 : (fav > 0 && this.random.nextBoolean() ? fav - 1 : (this.random.nextInt(4) < 2 ? 0 : 1 + this.random.nextInt(2)));
         LureEntity animal = LureEntity.place(l, this, p, place, kind);
         if (animal == null) {
            return false;
         } else {
            this.resetPlan();
            this.bait = animal;
            this.nextDecoy = this.tickCount + 850 + this.random.nextInt(480);
            this.beginTactic(l, p, 17, place);
            return true;
         }
      } else {
         return false;
      }
   }

   private void beginTactic(ServerLevel l, ServerPlayer p, int which, Vec3 cue) {
      this.state(which);
      this.planStart = this.tickCount;
      this.lastPlan = which;
      this.soundPoint = cue;
      this.initialDistance = p.position().distanceTo(cue);
      this.getNavigation().stop();
      this.goal = null;
      this.lure = null;
      this.lureT = 0;
      this.ambushSpot = this.site(l, p, false, which == 18);
      this.mimicCd = 340;
      this.ambientCd = 240;
      if (which == 19) {
         this.playAction("ventriloquy");
      }

      if (which == 21) {
         this.playAction("feint");
         this.playSound(ModSounds.get("throat"), 1.35F, 0.82F);
         this.nextBluff = this.tickCount + 600;
      }
   }

   private boolean scheme(ServerLevel l, ServerPlayer p, boolean seen, boolean fire, boolean torch, boolean alone, double d) {
      int s = this.state();
      if (s != 17 && s != 19 && s != 18 && s != 21) {
         if (s != 10
            && s != 20
            && s != 6
            && s != 16
            && s != 7
            && !this.provoked
            && !fire
            && !(d > 42.0)
            && !(d < 4.0)
            && this.tickCount >= this.nextPlan
            && this.tickCount % 10 == 0
            && (!Senses.indoors(l, p.blockPosition()) || this.hasLineOfSight(p))) {
            this.nextPlan = this.tickCount + 80;
            CompoundTag data = this.profile(p);
            if (seen && this.seenTicks >= 25 && !torch && d < 12.0 && this.tickCount > this.nextBluff && data.getInt("P21") > -3) {
               this.beginTactic(l, p, 21, p.position());
               return true;
            } else if (!seen && this.quietAt <= this.tickCount && !(d < 8.0)) {
               List<Echoes.Beat> samples = Echoes.select(l, this, p.position());
               double top = -1000.0;
               int chosen = 18;

               for (int tactic : new int[]{17, 19, 18}) {
                  if ((tactic != 17 || Settings.decoys && this.tickCount >= this.nextDecoy && (alone || !(d < 15.0))) && (tactic != 19 || !samples.isEmpty())) {
                     double weight = (double)data.getInt("P" + tactic) * 1.25 + this.random.nextDouble() * 4.7 - (double)(tactic == this.lastPlan ? 4 : 0);
                     if (tactic == 17) {
                        weight += (double)((this.lastPlan == -1 ? 4 : 1) + (this.moving < 5 ? 1 : 0));
                     }

                     if (tactic == 19) {
                        weight += !torch && alone ? 1.0 : 3.0;
                     }

                     if (tactic == 18) {
                        weight += this.moving > 9 ? 4.0 : (double)(this.aggression * 2.0F);
                     }

                     if (weight > top) {
                        top = weight;
                        chosen = tactic;
                     }
                  }
               }

               if (chosen == 17 && this.setBait(l, p, false)) {
                  return true;
               } else if (chosen != 19 && (chosen != 17 || samples.isEmpty())) {
                  this.beginTactic(l, p, 18, p.position());
                  return true;
               } else {
                  this.tape = samples;
                  Vec3 side = p.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
                  Vec3 cue = p.position().add(side.scale(6.0)).add(-side.z * 4.0, 1.0, side.x * 4.0);
                  this.beginTactic(l, p, 19, cue);
                  return true;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         int age = this.tickCount - this.planStart;
         if (!fire && (!torch || !(d < 9.0)) && !(d > 64.0) && !this.isOnFire() && (s != 17 || Settings.decoys && this.bait != null && !this.bait.isRemoved())) {
            if (s == 21) {
               this.getNavigation().stop();
               if (age == 10) {
                  this.playSound(ModSounds.get("clack"), 1.25F, 0.69F);
               }

               if (age < 30) {
                  return true;
               } else if (d < 8.0 && !p.isBlocking() && !torch && this.hasLineOfSight(p)) {
                  this.spring(l, p, true);
                  return true;
               } else {
                  this.record(p, 21, -1);
                  this.resetPlan();
                  this.beginTactic(l, p, 18, p.position());
                  return true;
               }
            } else {
               if (s == 19) {
                  while (this.beat < this.tape.size() && age >= this.tape.get(this.beat).delay() + 3) {
                     Echoes.Beat frame = this.tape.get(this.beat++);
                     Echoes.play(l, this.soundPoint, frame.sample(), this.beat == this.tape.size() ? 0.82F : 1.0F);
                  }

                  if (age == 52) {
                     this.playSound(ModSounds.get("drool"), 0.6F, 0.94F);
                  }
               }

               double baitDist = p.position().distanceTo(this.soundPoint);
               boolean investigates = this.initialDistance - baitDist > 3.4;
               if (s == 17 && this.bait.disturbed() && baitDist > 6.0) {
                  this.record(p, 17, -2);
                  this.bait.shatter(l, true);
                  this.resetPlan();
                  this.beginTactic(l, p, 18, p.position());
                  return true;
               } else {
                  boolean ready = s == 17
                     ? baitDist < 3.8 || this.bait.disturbed() || investigates && baitDist < 6.5
                     : (s == 19 ? age > 36 && (investigates || baitDist < 3.4) : age > 46 && d < 12.0 && (!seen || this.moving > 8));
                  if (ready || age > 25 && d < 4.2 && this.hasLineOfSight(p)) {
                     if (!torch && !fire) {
                        this.spring(l, p, true);
                     } else {
                        this.resetPlan();
                        this.startFlee(p, 95);
                     }

                     return true;
                  } else if (age > (s == 17 ? 360 : (s == 18 ? 180 : 212)) || seen && this.seenTicks > 78 && age > 76) {
                     this.record(p, s, investigates ? 1 : -1);
                     this.resetPlan();
                     this.nextPlan = this.tickCount + 85 + this.random.nextInt(90);
                     if (seen && d < 9.0) {
                        this.startFlee(p, 72);
                     } else {
                        this.state(1);
                        this.aggression = Math.min(1.45F, this.aggression + 0.23F);
                     }

                     return true;
                  } else {
                     if (s == 17 && age == 110 && Settings.voiceMimic && !investigates) {
                        Echoes.emit(l, this.soundPoint, ModSounds.get("voice.en.help." + this.voice()), 1.45F, 0.89F);
                     }

                     if ((s != 19 || age > 46) && (s != 17 || age > 42)) {
                        if (s == 18 && age % 40 == 0 && this.moving > 4) {
                           this.ambushSpot = this.site(l, p, false, true);
                        }

                        if (this.ambushSpot == null || !(this.distanceToSqr(this.ambushSpot) > 2.4)) {
                           this.getNavigation().stop();
                           if (++this.waiting == 36 && s == 18) {
                              Echoes.emit(l, p.position().add(p.getViewVector(1.0F).scale(-5.0)), ModSounds.get("branch"), 0.86F, 0.79F);
                           }
                        } else if (age % 12 == 0
                           && !this.getNavigation().moveTo(this.ambushSpot.x, this.ambushSpot.y, this.ambushSpot.z, s == 18 ? 1.16 : 0.93)) {
                           this.ambushSpot = this.site(l, p, false, s == 18);
                        }

                        return true;
                     } else {
                        this.getNavigation().stop();
                        return true;
                     }
                  }
               }
            }
         } else {
            this.resetPlan();
            this.nextPlan = this.tickCount + 165;
            this.startFlee(p, 60);
            return true;
         }
      }
   }

   private void spring(ServerLevel l, ServerPlayer p, boolean success) {
      int s = this.state();
      this.record(p, s, success ? 2 : -1);
      if (this.bait != null) {
         this.bait.shatter(l, true);
      }

      this.resetPlan();
      this.nextPlan = this.tickCount + 350;
      this.aggression = Math.min(1.5F, this.aggression + 0.42F);
      this.targetId = p.getUUID();
      this.hits = 0;
      this.trackLost = 0;
      this.lastContact = p.position();
      this.swingAt = null;
      this.state(6);
      this.launchUntil = this.tickCount + 96;
      this.getNavigation().stop();
      this.playSound(ModSounds.get("reveal"), 1.8F, 0.85F + this.random.nextFloat() * 0.18F);
      if (!this.flattened && (double)p.distanceTo(this) < 5.35 && this.hasLineOfSight(p)) {
         this.pounce(p);
      } else {
         this.playAction("head_snap");
         this.getNavigation().moveTo(p, 1.46);
      }
   }

   private void pounce(ServerPlayer p) {
      this.launchUntil = 0;
      Vec3 forward = p.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
      this.getNavigation().stop();
      if (this.onGround()) {
         this.setDeltaMovement(forward.scale(0.41).add(0.0, 0.22, 0.0));
      }

      this.attackClip = "ambush";
      this.contactDelay = 10;
      this.attackCd = 30;
      this.swingAt = p.getUUID();
      this.act(this.attackClip, 18);
   }

   public WendigoEntity(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
      Compat.stepHeight(this, 1.1F);
      this.xpReward = 40;
      if (this.getNavigation() instanceof GroundPathNavigation g) {
         g.setCanOpenDoors(false);
         g.setCanPassDoors(true);
      }

      this.voiceSeed = level.random.nextInt(3);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
   }

   @Override
   public String kind() {
      return "wendigo";
   }

   @Override
   public String[] actionNames() {
      return ACTIONS;
   }

   @Override
   public boolean holds(String a) {
      return a.equals("death") || a.equals("brace") || a.equals("unbrace");
   }

   @Override
   public String[] lookBones() {
      return new String[]{"neck", "head"};
   }

   @Override
   public float lookWeight() {
      if (this.isDeadOrDying() || this.state() == 22 || this.state() == 23 || (this.getState() & 1024) != 0) {
         return 0.0F;
      } else if (this.screaming()) {
         return 0.25F;
      } else if ((this.getState() & 3584) != 0) {
         return 0.055F;
      } else {
         return switch (this.state()) {
            case 6, 13, 15 -> 0.38F;
            default -> 0.43F;
            case 9 -> 0.12F;
            case 10, 12 -> 0.25F;
            case 14 -> 0.19F;
         };
      }
   }

   public int state() {
      return this.getState() & 0xFF;
   }

   public boolean screaming() {
      return (this.getState() & 256) != 0;
   }

   public float aggression() {
      return this.aggression;
   }

   public String voice() {
      return ModSounds.VOICES[this.voiceSeed];
   }

   void state(int s) {
      if (this.state() != s) {
         if (this.state() == 10) {
            this.flag(2048, false);
         }

         if (this.state() == 17 || this.state() == 19 || this.state() == 18 || this.state() == 21) {
            this.resetPlan();
         }

         if (s != 6 && s != 16) {
            this.grip.release(this);
         }

         this.stateTicks = 0;
      }

      this.setState(this.getState() & -256 | s);
   }

   void flag(int f, boolean on) {
      this.setState(on ? this.getState() | f : this.getState() & ~f);
   }

   @Override
   public double strideRate(String clip) {
      double reference = switch (clip) {
         case "sprint" -> 0.27;
         case "run" -> 0.2;
         case "walk" -> 0.09;
         case "circle" -> 0.08;
         case "stalk" -> 0.069;
         case "skulk" -> 0.055;
         case "carry" -> 0.125;
         case "drag" -> 0.075;
         case "crawl" -> 0.06;
         case "slither" -> 0.054;
         case "stoop_step" -> 0.05;
         case "encircle" -> 0.046;
         default -> 0.0;
      };
      return reference == 0.0 ? 1.0 : Math.max(0.68, Math.min(this.gait / reference, 1.49));
   }

   @Override
   public String loopAnim() {
      if (this.isDeadOrDying()) {
         return "death";
      } else {
         int s = this.state();
         if ((this.getState() & 512) != 0) {
            return "climb";
         } else if ((this.getState() & 2048) != 0) {
            return "scrape";
         } else if (s == 22) {
            return "brace";
         } else if (s == 23) {
            return "unbrace";
         } else if ((this.getState() & 1024) != 0) {
            return this.inStride ? "stoop_step" : "stoop_idle";
         } else {
            if (s != this.lastState) {
               this.lastState = s;
               this.stepVariant = Math.floorMod(this.getId() * 31 + this.tickCount / 31, 6);
            }

            int rhythm = this.tickCount / 144 + this.getId() & 1;

            return switch (s) {
               case 1 -> !this.inStride
               ? (this.stepVariant < 2 ? "listen" : "crouch")
               : (this.stepVariant == 0 ? "crawl" : (this.stepVariant <= 2 ? "skulk" : "stalk"));
               case 2 -> "hide";
               case 3 -> rhythm == 0 ? "lock_on" : "stare";
               case 4 -> this.stepVariant < 3 ? "bait" : "mimic";
               case 5 -> this.inStride ? "circle" : "stare";
               case 6, 13, 15 -> this.inStride ? "sprint" : "crouch";
               case 7 -> this.inStride ? "run" : "crouch";
               case 8 -> rhythm == 0 ? "crouch" : "scent";
               case 9 -> this.inStride ? "drag" : (rhythm == 0 ? "feed" : "rend");
               case 10 -> this.inStride ? "walk" : "door_wait";
               case 11 -> "beckon";
               case 12 -> "crouch";
               case 14 -> this.inStride ? "carry" : "hold";
               case 16 -> this.inStride ? "skulk" : "listen";
               case 17 -> this.inStride ? "encircle" : "decoy";
               case 18 -> this.inStride ? "encircle" : "hide";
               case 19, 21 -> this.inStride ? "encircle" : "crouch";
               case 20 -> this.inStride ? "stoop_step" : "stoop_idle";
               default -> this.inStride ? "walk" : REST[Math.floorMod(this.tickCount / 160 + this.getId(), REST.length)];
               case 24 -> this.inStride ? "run" : "lock_on";
            };
         }
      }
   }

   private boolean nearFlame(ServerLevel l, BlockPos center) {
      if (this.fireCenter == null || this.tickCount - this.lastFireScan >= 8 || center.distSqr(this.fireCenter) > 2.0) {
         this.lastFireScan = this.tickCount;
         this.fireCenter = center.immutable();
         this.cachedFire = Senses.fireNear(l, center, 5);
      }

      return this.cachedFire;
   }

   private static boolean isPet(LivingEntity e) {
      if (e instanceof TamableAnimal t && t.isTame() || e instanceof AbstractHorse h && h.isTamed()) {
         return true;
      }

      return false;
   }

   private boolean validThreat(LivingEntity m) {
      return m != this
         && !(m instanceof Player)
         && !(m instanceof WendigoEntity)
         && !(m instanceof ArmorStand)
         && m.level() == this.level()
         && m.isAlive()
         && !m.isSpectator()
         && !this.isAlliedTo(m)
         && this.distanceToSqr(m) < 2304.0;
   }

   private void retaliate(ServerLevel l, LivingEntity m) {
      if (this.state() == 14) {
         this.dropCarried(l, false);
      }

      if (this.state() == 9) {
         this.leaveFood(l);
      }

      if (this.scream > 0) {
         this.scream = 0;
         this.flag(256, false);
      }

      boolean fresh = this.state() != 15 || !m.getUUID().equals(this.attackerId);
      this.attackerId = m.getUUID();
      if (fresh) {
         this.counterWindup = 0;
         this.attackCd = Math.min(this.attackCd, 7);
         this.getNavigation().stop();
         this.state(15);
         this.stateTicks = 0;
         this.busy = 0;
         this.preyId = null;
         this.goal = null;
         this.swingAt = null;
         this.getLookControl().setLookAt(m, 65.0F, 50.0F);
         boolean distant = this.distanceToSqr(m) > 100.0;
         this.act(distant ? "roar" : (this.distanceToSqr(m) < 16.0 ? "recoil" : "warning"), distant ? 21 : (this.distanceToSqr(m) < 16.0 ? 5 : 13));
         this.playSound(ModSounds.get(distant ? "roar" : "growl"), 1.2F, 0.78F + this.random.nextFloat() * 0.12F);
      }

      this.lastContact = m.position();
      this.enemyUnseen = 0;
   }

   private void finishDefence() {
      this.getNavigation().stop();
      this.attackerId = null;
      this.counterWindup = 0;
      this.lastContact = null;
      this.goal = null;
      this.enemyUnseen = 0;
      this.state(1);
      this.busy = 0;
      this.actCd = 45;
      this.huntCd = Math.max(this.huntCd, 360);
      this.aggression = Math.min(0.7F, this.aggression);
   }

   private void defend(ServerLevel l) {
      if (this.attackerId != null && l.getEntity(this.attackerId) instanceof LivingEntity m && this.validThreat(m) && this.stateTicks <= 280 && !this.isOnFire()) {
         boolean visible = this.hasLineOfSight(m);
         if (visible) {
            this.lastContact = m.position();
            this.enemyUnseen = 0;
         } else {
            this.enemyUnseen++;
         }

         if (this.enemyUnseen <= 65 && this.lastContact != null && (this.stateTicks % 12 != 1 || !Senses.fireNear(l, m.blockPosition(), 3))) {
            this.getLookControl()
               .setLookAt(this.lastContact.x, this.lastContact.y + (double)m.getBbHeight() * 0.73, this.lastContact.z, 50.0F, 40.0F);
            if (this.counterWindup > 0) {
               this.getNavigation().stop();
               if (--this.counterWindup == 0
                  && visible
                  && this.distanceToSqr(m) < 13.5424
                  && m.hurt(this.damageSources().mobAttack(this), (float)(12.0 * Settings.damage))) {
                  m.knockback(0.55, this.getX() - m.getX(), this.getZ() - m.getZ());
                  this.playSound(ModSounds.get("tear"), 1.2F, 1.02F);
               }
            } else if (this.busy <= 0) {
               if (visible && this.distanceToSqr(m) < 9.610000000000001) {
                  this.getNavigation().stop();
                  if (this.attackCd <= 0) {
                     this.act("counter", 14);
                     this.counterWindup = 7;
                     this.attackCd = 22;
                  }
               } else if (this.stateTicks % 6 == 0 || this.getNavigation().isDone() && this.stateTicks % 3 == 0) {
                  this.getNavigation().moveTo(this.lastContact.x, this.lastContact.y, this.lastContact.z, 1.32);
               }
            }
         } else {
            this.finishDefence();
         }
      } else {
         this.finishDefence();
      }
   }

   private void alarmNeighbours(ServerLevel l) {
      int budget = 12;
      boolean panic = false;
      IronGolem guard = null;

      for (Mob m : l.getEntitiesOfClass(
         Mob.class,
         this.getBoundingBox().inflate(16.0, 8.0, 16.0),
         e -> e.isAlive()
               && !e.isNoAi()
               && !e.isPassenger()
               && !e.isLeashed()
               && (e instanceof AbstractVillager || e instanceof IronGolem || e instanceof Animal)
      )) {
         double d = this.distanceToSqr(m);
         if (m instanceof IronGolem) {
            IronGolem g = (IronGolem)m;
            if (d < 196.0 && g.getTarget() == null && g.hasLineOfSight(this) && !g.isAlliedTo(this)) {
               guard = g;
            }
         } else {
            boolean townsfolk = m instanceof AbstractVillager;
            if ((townsfolk || !(d > 81.0) && !isPet(m) && m.getTarget() == null && budget > 4)
               && budget > 0
               && !(d > 256.0)
               && !m.isAlliedTo(this)
               && m.hasLineOfSight(this)) {
               if (townsfolk) {
                  panic = true;
                  if (m.isSleeping()) {
                     m.stopSleeping();
                  }

                  if (m instanceof Villager v) {
                     v.getBrain().setMemoryWithExpiry(MemoryModuleType.NEAREST_HOSTILE, this, 54L);
                     v.getBrain().setMemoryWithExpiry(MemoryModuleType.HURT_BY_ENTITY, this, 50L);
                     v.getBrain().setActiveActivityIfPossible(Activity.PANIC);
                  }
               }

               if (m instanceof PathfinderMob) {
                  PathfinderMob walker = (PathfinderMob)m;
                  if (m.getNavigation().isDone() || m.getNavigation().getTargetPos() == null || !(m.getNavigation().getTargetPos().distSqr(this.blockPosition()) > d + 8.0)) {
                     budget--;
                     Vec3 safe = LandRandomPos.getPosAway(walker, townsfolk ? 12 : 9, 4, this.position());
                     if (safe != null && !(this.distanceToSqr(safe) <= d)) {
                        if (m instanceof Villager v) {
                           v.getBrain().setMemoryWithExpiry(MemoryModuleType.WALK_TARGET, new WalkTarget(safe, 0.78F, 1), 42L);
                        }

                        m.getNavigation().moveTo(safe.x, safe.y, safe.z, townsfolk ? 0.8 : 1.22);
                     }
                  }
               }
            }
         }
      }

      if (guard != null && panic) {
         guard.setTarget(this);
      }

      if (panic && !this.justAlerted) {
         if (this.state() == 0 && this.actCd <= 0) {
            this.act("ear_snap", 11);
            this.actCd = 60;
         }

         this.justAlerted = true;
      } else if (!panic) {
         this.justAlerted = false;
      }
   }

   private void search(ServerLevel l, ServerPlayer p, double dist, boolean torch, boolean fire) {
      if (fire || torch && dist < 10.0 || dist > 65.0) {
         this.startFlee(p, 90);
      } else if (this.hasLineOfSight(p)) {
         this.lastContact = p.position();
         this.trackLost = 0;
         this.getNavigation().stop();
         this.state(6);
      } else {
         if (p.isSprinting() && !p.isShiftKeyDown() && dist < 17.0 && this.stateTicks % 10 == 0) {
            this.lastContact = p.position();
         }

         if (this.lastContact != null && this.stateTicks <= 116) {
            this.getLookControl().setLookAt(this.lastContact.x, this.lastContact.y + 1.0, this.lastContact.z, 24.0F, 18.0F);
            if (this.stateTicks % 12 == 1 && this.distanceToSqr(this.lastContact) > 3.0 && this.stateTicks < 78) {
               this.getNavigation().moveTo(this.lastContact.x, this.lastContact.y, this.lastContact.z, 1.04);
            }

            if (this.distanceToSqr(this.lastContact) < 3.0 || this.stateTicks >= 78) {
               this.getNavigation().stop();
            }

            if (this.stateTicks == 42) {
               this.act("ear_snap", 10);
               this.playSound(ModSounds.get("sniff"), 1.12F, 0.78F);
            }

            if (this.stateTicks == 79) {
               this.playAction("rise");
            }

            if (this.stateTicks == 91 && this.soundCd <= 0) {
               this.playSound(ModSounds.get("clack"), 0.8F, 0.76F);
               this.soundCd = 220;
            }
         } else {
            this.aggression *= 0.76F;
            this.goal = null;
            this.state(1);
            this.mimicCd = Math.max(this.mimicCd, 160);
         }
      }
   }

   void act(String a, int hold) {
      this.playAction(a);
      this.busy = Math.max(this.busy, hold);
   }

   public void tick() {
      this.posture();
      double oldX = this.getX();
      double oldZ = this.getZ();
      super.tick();
      double dx = this.getX() - oldX;
      double dz = this.getZ() - oldZ;
      double advance = Math.sqrt(dx * dx + dz * dz);
      if (this.level().isClientSide && advance < 1.0E-5) {
         advance = Math.hypot(this.getX() - this.xo, this.getZ() - this.zo);
      }

      this.gait = this.gait * 0.58 + Math.min(0.65, advance) * 0.42;
      this.inStride = this.gait > (this.inStride ? 0.021 : (this.flattened ? 0.033 : 0.055));
      if (!this.level().isClientSide && this.isAlive() && !this.isNoAi()) {
         this.brain((ServerLevel)this.level());
         if (DEBUG && this.tickCount % 20 == 0) {
            ServerPlayer p = this.target((ServerLevel)this.level());
            WendigoMod.LOG
               .info(
                  "[WENDIGO] state={} anim={} hunger={} dist={} seen={} hp={} lure={} learned={}",
                  this.state(),
                  this.loopAnim(),
                  String.format("%.2f", this.aggression),
                  p == null ? -1 : (int)this.distanceTo(p),
                  p != null && Senses.seenBy(p, this) ? 1 : 0,
                  (int)this.getHealth(),
                  this.lure,
                  this.learned
               );
         }
      }
   }

   ServerPlayer target(ServerLevel l) {
      if (this.targetId == null) {
         return null;
      } else {
         Player p = l.getPlayerByUUID(this.targetId);
         ServerPlayer sp;
         return p instanceof ServerPlayer && (sp = (ServerPlayer)p).isAlive() && !sp.isSpectator() && !sp.isCreative() && sp.distanceTo(this) < 160.0F ? sp : null;
      }
   }

   ServerPlayer choose(ServerLevel l) {
      ServerPlayer best = null;
      double bs = -1.0E9;
      List<ServerPlayer> all = Senses.playersNear(l, this.position(), 128.0);

      for (ServerPlayer p : all) {
         int near = 0;

         for (ServerPlayer o : all) {
            if (o != p && o.distanceTo(p) < 16.0F) {
               near++;
            }
         }

         double d = (double)(-this.distanceTo(p)) * 0.05
            - (double)(near * 3)
            - (double)Senses.light(l, p.blockPosition()) * 0.3
            - (double)(Senses.holdsFire(p) ? 3 : 0)
            - (double)this.wary.getOrDefault(p.getUUID(), 0).intValue() * 1.5
            + (double)(p.getUUID().equals(this.targetId) ? 2 : 0);
         double d2 = VoiceBridge.spokeWithin(p.getUUID(), 8000L) && this.distanceTo(p) < 48.0F ? 2.5 : 0.0;
         double s = d + d2;
         if (s > bs) {
            bs = s;
            best = p;
         }
      }

      return best;
   }

   void brain(ServerLevel l) {
      this.stateTicks++;
      if (this.busy > 0) {
         this.busy--;
      }

      this.mimicCd--;
      this.screamCd--;
      this.attackCd--;
      this.douseCd--;
      this.knockCd--;
      this.ambientCd--;
      this.actCd--;
      this.huntCd--;
      this.soundCd--;
      if ((this.tickCount + this.getId()) % 14 == 0) {
         this.alarmNeighbours(l);
      }

      if (this.swingAt != null) {
         this.finishSwing(l);
      }

      if (this.state() == 15) {
         this.defend(l);
      } else if (this.state() == 22 || this.state() == 23 || this.state() == 20) {
         this.passage(l, this.target(l));
      } else if (this.state() == 24) {
         this.raid(l);
      } else {
         if (this.lureT > 0) {
            this.lureT--;
         }

         if (this.scream > 0) {
            this.getNavigation().stop();
            if (--this.scream == 0) {
               this.flag(256, false);
               this.act("drop", 10);
            }
         } else if (this.state() == 12) {
            this.getNavigation().stop();
            if (this.stateTicks > 60) {
               this.state(1);
            }
         } else if (this.state() == 14) {
            this.carry(l);
         } else {
            ServerPlayer p = this.target(l);
            if (this.state() == 9) {
               this.feed(l, p);
            } else if (this.state() == 13) {
               this.hunt(l);
            } else {
               ServerPlayer c;
               if ((p == null || this.tickCount % 60 == 0 && this.state() != 6 && this.state() != 16 && this.state() != 10 && this.state() < 17)
                  && (c = this.choose(l)) != null
                  && c != p) {
                  if (this.state() >= 17 || this.state() == 10) {
                     this.state(1);
                  }

                  p = c;
                  this.sampled = null;
                  this.heading = Vec3.ZERO;
                  this.moving = 0;
                  this.goal = null;
                  this.lastD = -1.0;
                  this.approachT = 0;
                  this.seenTicks = this.unseenTicks = 0;
                  this.lastContact = c.position();
                  this.trackLost = 0;
                  this.targetId = c.getUUID();
                  if (this.state() != 6 && this.distanceTo(c) < 48.0F && this.actCd <= 0) {
                     this.act("notice", 10);
                     this.actCd = 100;
                  }
               }

               if (p == null) {
                  if (this.state() >= 17 || this.state() == 10 || this.state() == 6 || this.state() == 16) {
                     this.state(0);
                  }

                  this.targetId = null;
                  if (this.huntCd > 0 || this.tickCount % 40 != 0 || !this.startHunt(l, 40.0)) {
                     if (++this.noTarget > 1800) {
                        this.discard();
                     } else {
                        this.roam(l);
                     }
                  }
               } else {
                  this.noTarget = 0;
                  int acquainted = this.known.merge(p.getUUID(), 1, Integer::sum);
                  if (this.state() != 16 && (this.state() != 6 || this.trackLost == 0)) {
                     this.getLookControl().setLookAt(p, 20.0F, 20.0F);
                  }

                  double d = (double)this.distanceTo(p);
                  boolean seen = Senses.seenBy(p, this);
                  this.seenTicks = seen ? this.seenTicks + 1 : 0;
                  this.unseenTicks = seen ? 0 : this.unseenTicks + 1;
                  boolean fire = this.nearFlame(l, p.blockPosition());
                  boolean torch = Senses.holdsFire(p);
                  this.observe(l, p, seen, d);
                  int others = 0;

                  for (ServerPlayer o : Senses.playersNear(l, p.position(), 14.0)) {
                     if (o != p) {
                        others++;
                     }
                  }

                  boolean alone = others == 0;
                  boolean dark = Senses.light(l, p.blockPosition()) < 8;
                  if (!Settings.daytime && !Senses.night(l) && !l.isThundering()) {
                     boolean anySee = false;

                     for (ServerPlayer ox : Senses.playersNear(l, this.position(), 96.0)) {
                        anySee |= Senses.seenBy(ox, this);
                     }

                     if (!anySee && d > 20.0) {
                        this.vanish(l);
                        return;
                     }

                     if (this.state() != 7) {
                        this.startFlee(p, 200);
                     }
                  }

                  if (this.tickCount % (this.unseenTicks > 40 ? 30 : 80) == 0 && this.getHealth() < this.getMaxHealth()) {
                     this.heal(1.0F);
                  }

                  this.aggression = this.aggression + (alone ? 2.8E-4F : 8.0E-5F) * (dark ? 1.5F : 0.6F) * (this.provoked ? 2.0F : 1.0F);
                  this.aggression = Math.min(1.5F, this.aggression);
                  if (this.lure != null && this.lureT == 0) {
                     if (this.lureFrom - d > 6.0) {
                        this.learned.merge(this.lure, 1, Integer::sum);
                        if (this.lure.indexOf(58) < 0 && !this.lure.equals("real") && !this.lure.equals("creature") && !this.lure.equals("sound")) {
                           this.learned.merge("voice", 1, Integer::sum);
                        }

                        this.aggression += 0.12F;
                     }

                     this.lure = null;
                  }

                  if (this.busy > 0) {
                     this.getNavigation().stop();
                  } else {
                     if (Settings.houseVisits
                        && (this.state() == 6 || this.state() == 16)
                        && this.knockCd <= 0
                        && d < 27.0
                        && Senses.indoors(l, p.blockPosition())
                        && !Senses.indoors(l, this.blockPosition())
                        && !fire
                        && !torch) {
                        BlockPos entry = Shelters.find(l, p.blockPosition(), this.position(), null, 15, 5, false);
                        if (entry != null && entry.distSqr(this.blockPosition()) < 225.0) {
                           this.startDoor(entry);
                           return;
                        }

                        this.knockCd = 18;
                     }

                     if (this.state() == 10) {
                        this.knock(l, p, d);
                     } else {
                        if (this.state() == 6 || this.state() == 16) {
                           if (!this.flattened && d <= 12.0 && this.tickCount % 6 == 0 && p.getY() < this.getY() + 1.35 && !this.isVehicle()) {
                              Vec3 dir = p.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
                              Vec3 near = this.position().add(dir.scale(1.24));
                              if (!l.noCollision(this, this.getBoundingBox().move(dir.scale(1.24)))
                                 && l.noCollision(this, EntityDimensions.scalable(0.59F, 1.57F).makeBoundingBox(near))) {
                                 this.duckFor(52);
                              }
                           }

                           Vec3 climbTo = this.hasLineOfSight(p) ? p.position() : this.lastContact;
                           boolean elevated = climbTo != null && climbTo.y > this.getY() + 1.4;
                           if (!fire
                              && !torch
                              && (elevated || this.stateTicks > 60 || (this.getState() & 512) != 0)
                              && this.grip.travel(this, l, climbTo, elevated)) {
                              return;
                           }
                        }

                        this.grip.release(this);
                        if (this.state() == 16
                           && Settings.houseVisits
                           && this.knockCd <= 0
                           && d < 36.0
                           && this.stateTicks >= 24
                           && Senses.indoors(l, p.blockPosition())
                           && !this.hasLineOfSight(p)
                           && !torch
                           && !fire) {
                           BlockPos entrance = Shelters.find(l, p.blockPosition(), this.position(), null, 17, 6, true);
                           if (entrance != null) {
                              this.startDoor(entrance);
                              return;
                           }

                           this.knockCd = 90;
                        }

                        if (this.state() == 16) {
                           this.search(l, p, d, torch, fire);
                        } else {
                           if (this.state() != 7
                              && this.state() != 6
                              && this.state() < 17
                              && Settings.houseVisits
                              && this.knockCd <= 0
                              && d < 60.0
                              && Senses.indoors(l, p.blockPosition())
                              && (!this.hasLineOfSight(p) || !Senses.indoors(l, this.blockPosition()) || d > 7.0)) {
                              BlockPos entrance = Shelters.find(l, p.blockPosition(), this.position(), this.visited, 18, 6, true);
                              if (entrance == null && this.visited != null) {
                                 entrance = Shelters.find(l, p.blockPosition(), this.position(), null, 18, 6, true);
                              }

                              if (entrance != null) {
                                 this.startDoor(entrance);
                                 return;
                              }

                              this.knockCd = 110;
                           }

                           if (Settings.houseVisits
                              && this.state() < 17
                              && this.state() != 7
                              && this.state() != 6
                              && !seen
                              && d > 14.0
                              && d < 58.0
                              && this.tickCount >= this.patrolAfter
                              && this.knockCd <= 0
                              && !Senses.indoors(l, p.blockPosition())
                              && this.tickCount % 20 == 0) {
                              this.patrolAfter = this.tickCount + 340;
                              BlockPos empty = Shelters.find(l, this.blockPosition(), this.position(), this.visited, 16, 5, false);
                              if (empty != null && empty.distSqr(p.blockPosition()) < 2025.0) {
                                 this.startDoor(empty);
                                 this.scouting = true;
                                 return;
                              }
                           }

                           if (!this.scheme(l, p, seen, fire, torch, alone, d)) {
                              if (this.state() == 6
                                 || this.state() == 7
                                 || this.huntCd > 0
                                 || seen
                                 || !(d > 24.0)
                                 || acquainted >= 3600 && !(this.aggression < 0.5F)
                                 || this.random.nextInt(200) != 0
                                 || !this.startHunt(l, 36.0)) {
                                 boolean patient = !this.provoked && acquainted < 1640 && this.aggression < 1.12F;
                                 switch (this.state()) {
                                    case 6:
                                       this.chase(l, p, d, fire, torch, alone);
                                       break;
                                    case 7:
                                       this.flee(l, p, d);
                                       break;
                                    default:
                                       this.stalk(l, p, d, seen, fire, torch, alone, dark, patient);
                                 }

                                 this.lastD = d;
                                 this.sounds(l, p, d, seen);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   void stalk(ServerLevel l, ServerPlayer p, double d, boolean seen, boolean fire, boolean torch, boolean alone, boolean dark, boolean patient) {
      int wariness = this.wary.getOrDefault(p.getUUID(), 0);
      int n = this.approachT = this.lastD > 0.0 && this.lastD - d > 0.05 ? this.approachT + 1 : Math.max(0, this.approachT - 2);
      if (this.approachT <= 12 || !(d < 18.0) || !patient && !(this.aggression < 1.0F)) {
         if (seen) {
            this.getNavigation().stop();
            if (this.seenTicks == 1 || this.state() != 3 && this.state() != 2 && this.state() != 8) {
               this.gazeEvent = 68 + this.random.nextInt(43);
               if (d < 7.0 && !this.scareDone) {
                  this.scareDone = true;
                  l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("stinger"), SoundSource.HOSTILE, 1.0F, 1.0F);
                  if (!fire && !torch && !patient && this.aggression > 0.9F) {
                     this.startChase(p, true);
                     return;
                  }

                  this.act("leap_back", 12);
                  this.startFlee(p, 70);
                  return;
               }

               BlockPos trunk = Senses.trunkNear(l, this.blockPosition(), 2);
               float r = this.random.nextFloat();
               if (trunk != null && r < 0.6F) {
                  this.state(2);
               } else if (r < 0.75F && this.actCd <= 0) {
                  this.act("duck", 16);
                  this.state(8);
                  this.actCd = 60;
               } else {
                  this.state(3);
               }
            }

            if (this.seenTicks == this.gazeEvent) {
               String[] uncanny = new String[]{"head_snap", "twitch", "point", "head_turn", "clack", "ear_snap", "warning", "laugh"};
               String a = uncanny[this.random.nextInt(uncanny.length)];
               if (a.equals("laugh")) {
                  if (Memory.human() && Settings.voiceMimic) {
                     this.playSound(ModSounds.get("voice.en.laugh." + this.voice()), 1.7F, 0.79F);
                  } else {
                     a = "clack";
                  }
               }

               this.act(a, a.equals("head_turn") ? 52 : (a.equals("point") ? 48 : (a.equals("warning") ? 25 : (a.equals("laugh") ? 40 : 16))));
               if (a.equals("warning")) {
                  this.playSound(ModSounds.get("hollow"), 1.25F, 0.92F);
               }

               if (a.equals("head_snap") || a.equals("head_turn")) {
                  l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2F, 0.9F);
               }

               if (a.equals("clack")) {
                  l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("clack"), SoundSource.HOSTILE, 1.2F, 1.0F);
               }
            }

            if (this.seenTicks > 200) {
               if (d < 12.0 && !patient && this.aggression > 0.9F && !fire && !torch) {
                  this.startChase(p, false);
               } else {
                  this.startFlee(p, 60);
                  this.seenTicks = 0;
               }
            }
         } else if (this.state() != 3 && this.state() != 2 && this.state() != 8 || this.unseenTicks >= 10) {
            if (p.isSprinting() && !p.isShiftKeyDown() && d < 30.0 && this.unseenTicks > 22 && this.soundCd <= 0 && !fire && !torch && this.actCd <= 0) {
               this.state(8);
               this.act("ear_snap", 13);
               this.getNavigation().stop();
               this.playSound(ModSounds.get("sniff"), 0.89F, 0.84F);
               this.soundCd = 340 + this.random.nextInt(160);
               this.goal = null;
               this.actCd = 60;
            } else if (!patient
               && d < (double)(6.0F + this.aggression * 4.0F)
               && this.aggression > 0.75F
               && !fire
               && !torch
               && (alone || this.aggression > 1.1F)
               && dark) {
               this.startChase(p, false);
            } else if (!patient && this.aggression >= 1.0F && !fire && !torch && alone && d < 40.0 && this.screamCd <= 0) {
               this.startChase(p, true);
            } else {
               boolean bright = Senses.light(l, p.blockPosition()) >= 10;
               if (!fire && !bright && alone) {
                  if (this.mimicCd <= 0 && d > 14.0 && d < 52.0 && this.unseenTicks > 40) {
                     this.mimic(l, p, d, 700);
                  } else if ((this.state() == 4 || this.state() == 11) && this.stateTicks < 60) {
                     this.getNavigation().stop();
                  } else if (this.lure != null && d > 10.0) {
                     this.getNavigation().stop();
                     this.state(8);
                  } else {
                     double want = (double)Math.max(patient ? 18.0F : 10.0F, 32.0F - this.aggression * 16.0F + (float)Math.min(16, wariness * 4));
                     if (this.goal != null && this.position().distanceToSqr(this.goal) < 2.25 && this.goalAge < 100 && d < 48.0) {
                        this.goalAge++;
                        this.getNavigation().stop();
                        if (this.state() != 2 && this.state() != 8) {
                           this.state(Senses.trunkNear(l, this.blockPosition(), 2) != null ? 2 : 8);
                        }
                     } else {
                        if (this.goal == null || ++this.goalAge > 120 || this.position().distanceTo(this.goal) < 1.5) {
                           this.goal = Senses.cover(l, this, p, want);
                           this.goalAge = 0;
                           if (this.goal == null) {
                              this.goal = Senses.away(l, p.position(), p.position().add(p.getViewVector(1.0F)), want);
                           }
                        }

                        if (this.position().distanceTo(this.goal) > 1.5) {
                           if (this.goalAge % 10 == 0) {
                              this.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, d > 50.0 ? 1.25 : 0.85);
                           }

                           this.state(d > 50.0 ? 0 : 1);
                        } else {
                           this.getNavigation().stop();
                           this.state(this.random.nextInt(3) == 0 ? 2 : 8);
                        }
                     }
                  }
               } else {
                  if (this.state() != 5) {
                     this.circleSign = this.random.nextBoolean() ? 1 : -1;
                  }

                  this.state(5);
                  this.circle(l, p, (double)(22 + Math.min(12, wariness * 3)));
                  if (Settings.douse && this.douseCd <= 0 && ForgeEventFactory.getMobGriefingEvent(l, this)) {
                     this.douseCd = this.douse(l) ? 300 + this.random.nextInt(300) : 24;
                  }

                  if (this.mimicCd <= 0 && d > 16.0 && d < 56.0) {
                     this.mimic(l, p, d, 400);
                  }
               }
            }
         }
      } else {
         this.approachT = 0;
         if (this.actCd <= 0) {
            this.act(this.random.nextBoolean() ? "leap_back" : "duck", 12);
            this.actCd = 40;
         }

         if (this.random.nextInt(3) == 0) {
            l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("clack"), SoundSource.HOSTILE, 1.0F, 0.9F);
         }

         this.startFlee(p, 50 + this.random.nextInt(60));
      }
   }

   void circle(ServerLevel l, ServerPlayer p, double r) {
      if (this.stateTicks % 12 == 0 || this.getNavigation().isDone()) {
         if (this.stateTicks > 0 && this.stateTicks % 150 == 0 && this.random.nextBoolean()) {
            this.circleSign = -this.circleSign;
         }

         double a = Senses.angleTo(p.position(), this.position()) + 0.4 * (double)this.circleSign;
         Vec3 t = p.position().add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
         if (l.hasChunkAt(BlockPos.containing(t))) {
            BlockPos g = Senses.ground(l, t.x, t.z);
            if (Senses.fireNear(l, g, 4) || Senses.light(l, g) > 9) {
               double var9;
               t = p.position().add(Math.cos(var9 = a + 0.6 * (double)this.circleSign) * (r + 6.0), 0.0, Math.sin(var9) * (r + 6.0));
               if (!l.hasChunkAt(BlockPos.containing(t))) {
                  return;
               }

               g = Senses.ground(l, t.x, t.z);
            }

            this.getNavigation().moveTo((double)g.getX() + 0.5, (double)g.getY(), (double)g.getZ() + 0.5, 0.9);
         }
      }
   }

   void mimic(ServerLevel l, ServerPlayer p, double d, int cd) {
      this.getNavigation().stop();
      String what = Mimicry.call(this, p, this.learned);
      this.mimicCd = cd + this.random.nextInt(cd);
      if (what == null) {
         l.playSound(
            null,
            this.getX(),
            this.getY() + 2.5,
            this.getZ(),
            ModSounds.get(this.random.nextBoolean() ? "breath" : "growl"),
            SoundSource.HOSTILE,
            1.4F,
            0.85F + this.random.nextFloat() * 0.15F
         );
      } else {
         this.lure = what.startsWith("voice:") ? what.substring(6) : (!what.equals("real") && !what.equals("creature") && !what.equals("sound") ? null : what);
         this.lureT = 160;
         this.lureFrom = d;
         this.state(this.random.nextInt(3) == 0 ? 11 : 4);
      }
   }

   boolean douse(ServerLevel l) {
      BlockPos c = this.blockPosition();
      MutableBlockPos m = new MutableBlockPos();

      for (int y = -1; y <= 3; y++) {
         for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
               m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
               if (l.hasChunkAt(m)) {
                  BlockState s = l.getBlockState(m);
                  if (AbstractCandleBlock.isLit(s) && Senses.clear(l, this.getEyePosition(), Vec3.atCenterOf(m), this)) {
                     AbstractCandleBlock.extinguish(null, s, l, m.immutable());
                     this.playSound(ModSounds.get("breath"), 1.06F, 0.66F);
                     return true;
                  }

                  if ((
                        s.is(Blocks.TORCH)
                           || s.is(Blocks.WALL_TORCH)
                           || s.is(Blocks.SOUL_TORCH)
                           || s.is(Blocks.SOUL_WALL_TORCH)
                           || s.is(Blocks.LANTERN)
                           || s.is(Blocks.SOUL_LANTERN)
                     )
                     && Senses.clear(l, this.getEyePosition(), Vec3.atCenterOf(m), this)
                     && l.destroyBlock(m, true, this)) {
                     l.playSound(null, m, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 0.7F);
                     l.playSound(null, m, ModSounds.get("whisper"), SoundSource.HOSTILE, 0.8F, 1.0F);
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private void startDoor(BlockPos pos) {
      this.resetPlan();
      this.scouting = false;
      this.door = pos;
      this.knocks = this.knockClock = 0;
      this.openedIt = false;
      this.doorAttempt = 0;
      this.alternate = null;
      this.state(10);
   }

   private void failDoor(ServerLevel l, ServerPlayer p) {
      if (p != null && Settings.houseVisits && this.doorAttempt++ == 0) {
         this.alternate = Shelters.find(l, p.blockPosition(), this.position(), this.door, 21, 7, true);
         if (this.alternate != null) {
            this.door = this.alternate;
            this.knockClock = this.knocks = this.stateTicks = 0;
            this.openedIt = false;
            this.getNavigation().stop();
            this.state(10);
            return;
         }
      }

      this.visited = this.door;
      this.door = null;
      this.knockCd = 240;
      this.state(1);
      this.getNavigation().stop();
   }

   private void faceDoor() {
      float yaw = (float)Math.toDegrees(Math.atan2(-this.doorwayAxis.x, this.doorwayAxis.z));
      this.setYRot(yaw);
      this.setYHeadRot(yaw);
      this.yBodyRot = yaw;
      this.getLookControl().setLookAt(this.getX() + this.doorwayAxis.x * 2.0, this.getEyeY(), this.getZ() + this.doorwayAxis.z * 2.0);
   }

   private void guide(Vec3 step) {
      this.getNavigation().stop();
      this.setZza(0.0F);
      this.setXxa(0.0F);
      this.setDeltaMovement(step.x, this.getDeltaMovement().y, step.z);
   }

   private boolean beginEntry(ServerLevel l, ServerPlayer p, Vec3 outside) {
      BlockState s = l.getBlockState(this.door);
      if (!Shelters.open(s)) {
         if (!Shelters.toggle(l, this.door, this, true)) {
            return false;
         }

         this.openedIt = true;
      }

      this.doorwayAxis = outside.scale(-1.0);
      this.exitPoint = Vec3.atBottomCenterOf(this.door).add(this.doorwayAxis.scale(1.35));
      this.flag(2048, false);
      this.guide(Vec3.ZERO);
      this.faceDoor();
      this.swingAt = null;
      this.busy = 0;
      if (this.flattened && l.noCollision(this, super.getDimensions(this.getPose()).makeBoundingBox(this.position()))) {
         this.flag(1024, false);
         this.resize(false);
      }

      if (Shelters.wood(s) && !this.flattened) {
         this.state(22);
      } else {
         this.duckFor(6);
         this.state(20);
      }

      return true;
   }

   void knock(ServerLevel l, ServerPlayer p, double d) {
      if (Settings.houseVisits
         && this.door != null
         && l.hasChunkAt(this.door)
         && Shelters.entrance(l.getBlockState(this.door))
         && this.stateTicks <= 400
         && !(d > 72.0)) {
         Vec3 dc = Vec3.atBottomCenterOf(this.door);
         if (this.scouting && Senses.indoors(l, p.blockPosition()) && p.blockPosition().distSqr(this.door) < 81.0) {
            this.scouting = false;
         }

         Vec3 out = this.scouting ? Shelters.outside(l, this.door, this.position()).scale(-1.0) : Shelters.outside(l, this.door, p.position());
         Vec3 spot = dc.add(out.scale(1.9));
         BlockState frame = l.getBlockState(this.door);
         if (!Senses.indoors(l, p.blockPosition()) && this.hasLineOfSight(p) && d < 8.0) {
            this.knockCd = 540;
            this.startChase(p, false);
         } else if (!(this.position().distanceTo(spot) > 1.07) && !(Math.abs(spot.y - this.getY()) > 0.51)) {
            this.grip.release(this);
            this.getNavigation().stop();
            Vec3 offset = spot.subtract(this.position()).multiply(1.0, 0.0, 1.0);
            if (offset.lengthSqr() > 1.6E-4 && Math.abs(spot.y - this.getY()) < 0.51) {
               this.guide(offset.scale(Math.min(0.76, 0.097 / offset.length())));
            } else {
               this.guide(Vec3.ZERO);
               this.doorwayAxis = out.scale(-1.0);
               this.faceDoor();
               if (!this.scouting && Shelters.open(frame)) {
                  if (!this.beginEntry(l, p, out)) {
                     this.failDoor(l, p);
                  }
               } else {
                  int t = this.knockClock++;
                  int last = this.doorAttempt == 0 ? 30 : 38;
                  if (t == 10 || t == 18 || t == last) {
                     this.act("knock", 1);
                  }

                  if (t == 12 || t == 20 || t == last + 2) {
                     l.playSound(
                        null,
                        this.door.above(),
                        ModSounds.get("knuckle"),
                        SoundSource.HOSTILE,
                        t == 20 ? 0.69F : 0.98F,
                        0.93F + this.random.nextFloat() * 0.14F
                     );
                  }

                  if (this.scouting && t == 49) {
                     this.visited = this.door;
                     this.knockCd = 140;
                     Echoes.emit(l, dc.subtract(out).add(0.0, 1.0, 0.0), SoundEvents.CHEST_OPEN, 1.35F, 0.82F);
                     if (Settings.douse && this.douseCd <= 0 && ForgeEventFactory.getMobGriefingEvent(l, this) && this.douse(l)) {
                        this.douseCd = 430;
                     }

                     this.door = null;
                     this.state(1);
                     this.nextPlan = this.tickCount + 68;
                  } else {
                     if (t == 65) {
                        this.knocks++;
                        if (!Settings.voiceMimic) {
                           this.playSound(ModSounds.get("hollow"), 0.81F, 0.94F);
                        } else {
                           Echoes.emit(
                              l,
                              dc.add(0.0, 1.0, 0.0),
                              ModSounds.get("voice.en." + (this.random.nextBoolean() ? "let_in" : "its_me") + "." + this.voice()),
                              1.4F,
                              0.94F
                           );
                        }
                     }

                     if (t == 100) {
                        this.flag(2048, true);
                        this.playSound(ModSounds.get("throat"), 1.0F, 0.81F);
                        if (this.doorAttempt == 0 && this.random.nextInt(3) == 0) {
                           BlockPos second = Shelters.find(l, p.blockPosition(), this.position(), this.door, 17, 5, false);
                           if (second != null && second.distSqr(this.door) > 9.0) {
                              this.doorAttempt++;
                              this.door = second;
                              this.knockClock = 46;
                              this.knocks = this.stateTicks = 0;
                              this.flag(2048, false);
                              return;
                           }
                        }
                     }

                     if (t == 111 || t == 131) {
                        l.playSound(null, this.door, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.44F, 0.76F);
                     }

                     if (t >= 141 && (!Settings.houseVisits || this.nearFlame(l, p.blockPosition()) || !this.beginEntry(l, p, out))) {
                        this.failDoor(l, p);
                     }
                  }
               }
            }
         } else if ((this.getState() & 512) == 0 && !(spot.y > this.getY() + 1.4) || !this.grip.travel(this, l, spot, true)) {
            this.grip.release(this);
            this.knockClock = 0;
            if (this.stateTicks > 160 && this.getNavigation().isDone() && this.position().distanceTo(spot) > 2.0) {
               this.failDoor(l, p);
            } else {
               if (this.stateTicks % 12 == 1 && !this.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1) && this.stateTicks > 20) {
                  this.duckFor(52);
               }
            }
         }
      } else {
         this.failDoor(l, p);
      }
   }

   private void passage(ServerLevel l, ServerPlayer p) {
      if (this.state() == 23) {
         this.guide(Vec3.ZERO);
         this.faceDoor();
         if (this.stateTicks >= 17) {
            this.startRaid(l, p);
         }
      } else if (Settings.houseVisits
         && this.door != null
         && this.exitPoint != null
         && l.hasChunkAt(this.door)
         && this.stateTicks <= 90
         && Shelters.open(l.getBlockState(this.door))) {
         Vec3 mid = Vec3.atBottomCenterOf(this.door);
         this.faceDoor();
         if (this.state() == 22) {
            this.guide(Vec3.ZERO);
            if (this.stateTicks == 11) {
               l.playSound(null, this.door.above(2), SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 1.25F, 0.67F);
               this.playSound(ModSounds.get("knuckle"), 0.75F, 0.76F);
            }

            if (this.stateTicks >= 27) {
               this.duckFor(5);
               this.state(20);
            }
         } else {
            this.duckFor(2);
            double along = this.position().subtract(mid).dot(this.doorwayAxis);
            if (along < 1.07) {
               Vec3 correction = mid.add(this.doorwayAxis.scale(along)).subtract(this.position()).multiply(1.0, 0.0, 1.0);
               double speed = 0.062 + 0.01 * Math.sin((double)this.stateTicks * Math.PI / 6.0);
               this.guide(this.doorwayAxis.scale(speed).add(correction.scale(0.74)));
            } else {
               this.guide(Vec3.ZERO);
               if (this.openedIt && l.getEntitiesOfClass(LivingEntity.class, new AABB(this.door).expandTowards(0.0, 1.0, 0.0).inflate(0.02)).isEmpty()) {
                  Shelters.toggle(l, this.door, this, false);
               }

               this.visited = this.door;
               this.door = null;
               this.knockCd = 520;
               if (Settings.douse && this.douseCd <= 0 && ForgeEventFactory.getMobGriefingEvent(l, this) && this.douse(l)) {
                  this.douseCd = 300;
               }

               if (l.noCollision(this, super.getDimensions(this.getPose()).makeBoundingBox(this.position()))) {
                  this.flag(1024, false);
                  this.resize(false);
                  this.state(23);
               } else {
                  this.startRaid(l, p);
               }
            }
         }
      } else {
         this.guide(Vec3.ZERO);
         this.failDoor(l, p);
      }
   }

   private void startRaid(ServerLevel l, ServerPlayer p) {
      if (p == null || !(this.distanceToSqr(p) < 49.0) || !this.nearFlame(l, p.blockPosition()) && !Senses.holdsFire(p)) {
         this.raidOrigin = this.position();
         this.raidQuiet = this.raidSwings = this.raidHitIn = 0;
         this.marked = this.remainingFood = null;
         this.swingAt = null;
         this.state(24);
         this.attackCd = 13;
         this.nextRaidLine = this.tickCount + 61;
         this.playSound(ModSounds.get("drool"), 1.0F, 0.88F);
         if (Settings.voiceMimic) {
            this.playSound(ModSounds.get("own.en.inside"), 1.6F, 1.0F);
            if (!this.flattened) {
               this.act("ventriloquy", 15);
            }
         }
      } else {
         this.startFlee(p, 92);
      }
   }

   private boolean insideTarget(ServerLevel l, LivingEntity v) {
      if (v != null
         && v != this
         && v.isAlive()
         && !v.isRemoved()
         && !v.isSpectator()
         && !v.isInvulnerable()
         && !this.isAlliedTo(v)
         && !isPet(v)
         && !(v.position().distanceToSqr(this.raidOrigin) > 144.0)
         && !(Math.abs(v.getY() - this.raidOrigin.y) > 3.1)) {
         if (v instanceof ServerPlayer player ? player.isCreative() : !(v instanceof AbstractVillager) && !(v instanceof Animal)) {
            return false;
         }

         if (Senses.indoors(l, v.blockPosition())
            && (this.visited == null || !(v.position().subtract(Vec3.atBottomCenterOf(this.visited)).dot(this.doorwayAxis) < 0.36))) {
            ClipContext ray = new ClipContext(
               this.position().add(0.0, Math.min(1.32, (double)this.getBbHeight() * 0.75), 0.0),
               v.position().add(0.0, (double)v.getBbHeight() * 0.6, 0.0),
               Block.COLLIDER,
               Fluid.NONE,
               this
            );
            return l.clip(ray).getType() == Type.MISS;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private LivingEntity findOccupant(ServerLevel l) {
      LivingEntity best = null;
      double score = Double.MAX_VALUE;

      for (LivingEntity v : l.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(12.0, 3.5, 12.0), e -> this.insideTarget(l, e))) {
         double d = (double)this.distanceTo(v) + (v instanceof ServerPlayer ? 0.0 : (v instanceof AbstractVillager ? 1.5 : 4.0));
         if (d < score) {
            score = d;
            best = v;
         }
      }

      return best;
   }

   private void raidBlow(ServerLevel l, LivingEntity v, boolean secondary) {
      if (!(this.distanceToSqr(v) > (secondary ? 5.76 : 8.12))
         && this.insideTarget(l, v)
         && (!(v instanceof Player player) || !Senses.holdsFire(player))
         && !this.nearFlame(l, v.blockPosition())) {
         float damage = (float)(this.getAttributeValue(Attributes.ATTACK_DAMAGE) * Settings.damage * (secondary ? 0.88 : 1.46));
         if (v.hurt(this.damageSources().mobAttack(this), damage)) {
            Gore.burst(l, v, this, !secondary);
            if (v.isAlive()) {
               v.knockback(0.29, this.getX() - v.getX(), this.getZ() - v.getZ());
               v.hurtMarked = true;
               if (v instanceof Player) {
                  v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 48, 0, false, false));
               }
            } else {
               if (v.getUUID().equals(this.marked)) {
                  this.marked = null;
               }

               if (!secondary) {
                  this.attackCd = 6;
               }

               this.playSound(ModSounds.get("clack"), 1.25F, 0.82F);
            }
         }
      }
   }

   private void endRaid(ServerLevel l) {
      this.marked = null;
      this.raidHitIn = 0;
      this.getNavigation().stop();
      this.state(1);
      if (this.remainingFood != null
         && l.getEntity(this.remainingFood) instanceof CorpseEntity corpse
         && corpse.isAlive()
         && !corpse.isDone()
         && this.distanceToSqr(corpse) < 100.0) {
         this.feedOn(corpse);
      } else {
         ServerPlayer p = this.target(l);
         if (p != null && Senses.indoors(l, p.blockPosition()) && !this.hasLineOfSight(p)) {
            BlockPos next = Shelters.find(l, p.blockPosition(), this.position(), this.visited, 14, 5, false);
            if (next != null && (this.visited == null || next.distSqr(p.blockPosition()) < this.visited.distSqr(p.blockPosition()))) {
               this.startDoor(next);
            }
         }
      }

      this.remainingFood = null;
   }

   private void raid(ServerLevel l) {
      if (Settings.houseVisits
         && this.raidOrigin != null
         && this.stateTicks <= 600
         && !(this.position().distanceToSqr(this.raidOrigin) > 169.0)
         && !this.isOnFire()
         && (Settings.daytime || Senses.night(l) || l.isThundering())) {
         LivingEntity victim = this.marked != null && l.getEntity(this.marked) instanceof LivingEntity v ? v : null;
         if (this.raidHitIn > 0) {
            this.getNavigation().stop();
            if (victim != null) {
               this.getLookControl().setLookAt(victim, 60.0F, 24.0F);
            }

            if (--this.raidHitIn == 0 && victim != null && this.insideTarget(l, victim)) {
               Vec3 axis = victim.position().subtract(this.position()).normalize();
               this.raidBlow(l, victim, false);
               if (this.sweeping) {
                  int budget = 2;

                  for (LivingEntity side : l.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.42, 1.0, 2.42))) {
                     if (side != victim && axis.dot(side.position().subtract(this.position()).normalize()) > 0.12 && this.insideTarget(l, side)) {
                        this.raidBlow(l, side, true);
                        if (--budget == 0) {
                           break;
                        }
                     }
                  }
               }
            }
         } else {
            if (victim == null || !this.insideTarget(l, victim)) {
               if (this.stateTicks % 4 != 1) {
                  return;
               }

               victim = this.findOccupant(l);
               if (victim == null) {
                  this.marked = null;
                  this.getNavigation().stop();
                  if ((this.raidQuiet += 4) >= 48) {
                     this.endRaid(l);
                  }

                  return;
               }

               this.raidQuiet = 0;
               this.marked = victim.getUUID();
               if (victim.isSleeping()) {
                  victim.stopSleeping();
               }
            }

            if (this.remainingFood != null && this.tickCount >= this.nextRaidLine && Settings.voiceMimic) {
               this.playSound(ModSounds.get("own.en.nowhere"), 1.5F, 0.98F);
               this.nextRaidLine = this.tickCount + 200;
            }

            if (victim instanceof ServerPlayer player && (Senses.holdsFire(player) || this.nearFlame(l, player.blockPosition()))) {
               this.startFlee(player, 110);
               return;
            }

            this.getLookControl().setLookAt(victim, 60.0F, 32.0F);
            if (this.busy <= 0) {
               if (this.distanceToSqr(victim) > 5.6) {
                  if ((this.stateTicks % 5 == 1 || this.getNavigation().isDone()) && !this.getNavigation().moveTo(victim, this.flattened ? 0.62 : 1.14)) {
                     this.getMoveControl().setWantedPosition(victim.getX(), victim.getY(), victim.getZ(), 0.73);
                  }
               } else {
                  this.getNavigation().stop();
                  float toward = (float)Math.toDegrees(Math.atan2(this.getX() - victim.getX(), victim.getZ() - this.getZ()));
                  float yaw = Mth.approachDegrees(this.getYRot(), toward, 36.0F);
                  this.setYRot(yaw);
                  this.yBodyRot = yaw;
                  if (this.attackCd <= 0 && !(Math.abs(Mth.wrapDegrees(yaw - toward)) > 12.0F)) {
                     this.sweeping = Settings.mauling && this.raidSwings % 3 == 1;
                     String clip = this.flattened
                        ? "stoop_strike"
                        : (this.sweeping ? "backhand" : (!Settings.mauling ? "swipe_r" : (this.raidSwings % 3 == 0 ? "maul" : "ambush")));
                     this.raidHitIn = this.flattened ? 11 : (this.sweeping ? 8 : (clip.equals("maul") ? 13 : 10));
                     this.attackCd = this.raidHitIn + 10;
                     this.act(clip, this.raidHitIn + 3);
                     this.raidSwings++;
                     this.playSound(ModSounds.get("throat"), 0.56F, 0.89F + this.random.nextFloat() * 0.18F);
                  }
               }
            }
         }
      } else {
         this.endRaid(l);
      }
   }

   void startChase(ServerPlayer p, boolean withScream) {
      this.targetId = p.getUUID();
      this.hits = 0;
      this.lastContact = p.position();
      this.trackLost = 0;
      this.swingAt = null;
      this.goal = null;
      this.state(6);
      if (withScream && this.screamCd <= 0) {
         this.screamCd = 1800;
         this.scream = 50;
         this.flag(256, true);
         this.playAction("scream");
         this.level()
            .playSound(
               null,
               this.getX(),
               this.getY() + 3.0,
               this.getZ(),
               ModSounds.get("scream"),
               SoundSource.HOSTILE,
               6.0F,
               0.95F + this.random.nextFloat() * 0.1F
            );
      } else {
         this.act("drop", 8);
         this.level().playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 2.5F, 1.0F);
      }
   }

   void chase(ServerLevel l, ServerPlayer p, double d, boolean fire, boolean torch, boolean alone) {
      if (!fire && (!torch || !(d < 9.0) || !Senses.seenBy(p, this))) {
         if (this.stateTicks <= 600 && !(d > 70.0)) {
            boolean eyesOn = this.hasLineOfSight(p);
            if (!eyesOn && (!p.isSprinting() || p.isShiftKeyDown() || !(d < 17.0))) {
               if (++this.trackLost >= 16) {
                  this.state(16);
                  this.getNavigation().stop();
                  return;
               }
            } else {
               this.lastContact = p.position();
               this.trackLost = 0;
            }

            if (!this.flattened && this.launchUntil > this.tickCount && eyesOn && d < 5.25 && this.attackCd <= 0) {
               this.pounce(p);
            } else {
               if (eyesOn) {
                  if (this.stateTicks % 5 == 0 || this.getNavigation().isDone()) {
                     this.getNavigation().moveTo(p, d > 6.0 ? 1.45 : 1.15);
                  }
               } else if (this.lastContact != null && this.stateTicks % 5 == 0) {
                  this.getNavigation().moveTo(this.lastContact.x, this.lastContact.y, this.lastContact.z, 1.26);
               }

               if (!this.flattened
                  && d < 3.0
                  && this.attackCd <= 0
                  && this.hits >= 1
                  && Settings.kidnap
                  && alone
                  && !torch
                  && p.getVehicle() == null
                  && !Senses.indoors(l, p.blockPosition())
                  && this.random.nextInt(3) == 0
                  && eyesOn) {
                  this.kidnap(l, p);
               } else {
                  if (d < 3.35 && this.attackCd <= 0 && eyesOn) {
                     if (Settings.mauling && !this.flattened && d < 2.65 && this.random.nextInt(4) == 0) {
                        this.maulCount = 0;
                        this.attackClip = "maul";
                        this.contactDelay = 13;
                        this.swingAt = p.getUUID();
                        this.attackCd = 46;
                        this.getNavigation().stop();
                        this.act("maul", 38);
                        this.playSound(ModSounds.get("throat"), 1.1F, 0.84F);
                        return;
                     }

                     String var10001;
                     if (d > 2.65) {
                        var10001 = "lunge";
                     } else if (d < 1.6 && this.random.nextBoolean()) {
                        var10001 = "bite";
                     } else {
                        switch (this.random.nextInt(3)) {
                           case 0:
                              var10001 = "swipe_l";
                              break;
                           case 1:
                              var10001 = "swipe_r";
                              break;
                           default:
                              var10001 = "backhand";
                        }
                     }

                     this.attackClip = var10001;
                     String var9 = this.attackClip;

                     this.contactDelay = switch (var9) {
                        case "lunge" -> 9;
                        case "bite" -> 6;
                        default -> 7;
                     };
                     this.swingAt = p.getUUID();
                     this.attackCd = 23;
                     this.getNavigation().stop();
                     this.act(this.attackClip, this.contactDelay + 5);
                  }
               }
            }
         } else {
            this.startFlee(p, 100);
         }
      } else {
         this.act("leap_back", 18);
         l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("hurt"), SoundSource.HOSTILE, 1.2F, 1.2F);
         this.aggression *= 0.5F;
         this.startFlee(p, 80);
      }
   }

   private void finishSwing(ServerLevel l) {
      if (this.state() == 6 && l.getPlayerByUUID(this.swingAt) instanceof ServerPlayer p && p.isAlive() && !p.isCreative() && !p.isSpectator()) {
         this.getLookControl().setLookAt(p, 35.0F, 30.0F);
         if (--this.contactDelay <= 0) {
            this.swingAt = null;
            boolean lunging = "lunge".equals(this.attackClip) || "ambush".equals(this.attackClip);
            boolean tearing = "maul".equals(this.attackClip);
            if (!((double)this.distanceTo(p) > (lunging ? 4.0 : 3.55)) && this.hasLineOfSight(p) && !Senses.holdsFire(p) && !this.nearFlame(l, p.blockPosition())) {
               float base = (float)(this.getAttributeValue(Attributes.ATTACK_DAMAGE) * Settings.damage);
               if (p.hurt(this.damageSources().mobAttack(this), tearing ? base * 0.64F : (lunging ? base * 1.25F : base))) {
                  Gore.burst(l, p, this, tearing || lunging);
                  if (p.isAlive()) {
                     if (tearing && this.maulCount++ == 0) {
                        this.swingAt = p.getUUID();
                        this.contactDelay = 13;
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 0, false, false));
                     } else {
                        this.hits++;
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, true));
                        if (this.hits == 2) {
                           p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, true));
                        }

                        p.knockback("backhand".equals(this.attackClip) ? 0.8 : 0.56, this.getX() - p.getX(), this.getZ() - p.getZ());
                        p.hurtMarked = true;
                        l.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), ModSounds.get("growl"), SoundSource.HOSTILE, 1.5F, 1.1F);
                        if (this.hits >= 3 || this.hits >= 2 && Senses.playersNear(l, p.position(), 14.0).size() > 1) {
                           this.aggression = 0.15F;
                           this.startFlee(p, 120);
                           if (Settings.voiceMimic && this.random.nextBoolean() && Memory.human()) {
                              this.playSound(ModSounds.get("own.en." + ModSounds.OWN[this.random.nextInt(3)]), 3.0F, 1.0F);
                           }
                        }
                     }
                  }
               }
            }
         }
      } else {
         this.swingAt = null;
      }
   }

   void startFlee(ServerPlayer p, int ticks) {
      this.state(7);
      this.fleeT = ticks;
      this.goal = Senses.away((ServerLevel)this.level(), this.position(), p.position(), 56.0);
      this.provoked = false;
   }

   void flee(ServerLevel l, ServerPlayer p, double d) {
      if (this.goal == null || this.stateTicks % 40 == 0) {
         this.goal = Senses.away(l, this.position(), p.position(), 40.0);
      }

      this.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, 1.5);
      if (--this.fleeT <= 0 && (d > 44.0 || this.stateTicks > 400)) {
         this.state(1);
         this.goal = null;
         this.mimicCd = Math.min(this.mimicCd, 200);
         this.scareDone = false;
      }
   }

   void roam(ServerLevel l) {
      if (this.goal == null || this.stateTicks % 200 == 0 || this.position().distanceTo(this.goal) < 2.0) {
         this.goal = Senses.away(
            l, this.position(), this.position().add(this.random.nextGaussian(), 0.0, this.random.nextGaussian()), (double)(12 + this.random.nextInt(12))
         );
         this.stateTicks = 1;
      }

      this.state(0);
      this.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, 0.7);
   }

   void vanish(ServerLevel l) {
      l.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), ModSounds.get("whisper"), SoundSource.HOSTILE, 1.0F, 0.8F);
      this.discard();
   }

   void sounds(ServerLevel l, ServerPlayer p, double d, boolean seen) {
      if (this.ambientCd <= 0 && this.state() != 10 && this.state() != 4 && this.state() != 11) {
         this.ambientCd = 140 + this.random.nextInt(265);
         if (!seen && d > 17.0 && d < 43.0 && (this.state() == 1 || this.state() == 5 || this.state() == 8) && this.soundCd <= 0) {
            boolean atTree = Senses.trunkNear(l, this.blockPosition(), 4) != null;
            String cue = atTree && this.random.nextBoolean() ? "branch" : "hollow";
            l.playSound(
               null,
               this.getX(),
               this.getY() + (cue.equals("branch") ? 0.14 : 2.66),
               this.getZ(),
               ModSounds.get(cue),
               SoundSource.HOSTILE,
               1.58F,
               0.88F + this.random.nextFloat() * 0.17F
            );
            this.soundCd = 380 + this.random.nextInt(160);
         } else {
            int s = this.state();
            String snd = s == 6
               ? "growl"
               : (
                  s != 3 && s != 2
                     ? (s == 8 ? "breath" : (d < 20.0 ? (this.random.nextBoolean() ? "breath" : "sniff") : (this.random.nextInt(4) == 0 ? "growl" : null)))
                     : (this.random.nextBoolean() ? "clack" : "breath")
               );
            if (snd != null) {
               l.playSound(
                  null,
                  this.getX(),
                  this.getY() + 3.0,
                  this.getZ(),
                  ModSounds.get(snd),
                  SoundSource.HOSTILE,
                  1.0F,
                  0.9F + this.random.nextFloat() * 0.2F
               );
            }

            if (s == 0 && this.random.nextInt(3) == 0 && this.actCd <= 0) {
               this.act("sniff".equals(snd) ? "notice" : "head_snap", 10);
               this.actCd = 200;
            }
         }
      }
   }

   boolean startHunt(ServerLevel l, double r) {
      return this.startHunt(l, r, false);
   }

   boolean startHunt(ServerLevel l, double r, boolean anywhere) {
      LivingEntity best = null;
      double bd = 1.0E9;

      for (LivingEntity e2 : l.getEntitiesOfClass(
         LivingEntity.class,
         this.getBoundingBox().inflate(r),
         e -> e.isAlive()
               && !isPet(e)
               && !e.isAlliedTo(this)
               && (e instanceof Animal || e instanceof AbstractVillager || e instanceof Monster && !(e instanceof Creeper))
               && !(e instanceof WendigoEntity)
               && !Senses.fireNear(l, e.blockPosition(), 4)
      )) {
         double dd;
         if (this.hasLineOfSight(e2) && (anywhere || Senses.playersNear(l, e2.position(), 14.0).isEmpty()) && (dd = this.distanceToSqr(e2)) < bd) {
            bd = dd;
            best = e2;
         }
      }

      this.huntCd = 1200 + this.random.nextInt(1800);
      if (best == null) {
         return false;
      } else {
         this.preyId = best.getUUID();
         this.huntT = 0;
         this.huntWindup = 0;
         this.goal = null;
         this.state(13);
         return true;
      }
   }

   void hunt(ServerLevel l) {
      Entity e = this.preyId == null ? null : l.getEntity(this.preyId);
      LivingEntity prey;
      if (e instanceof LivingEntity && (prey = (LivingEntity)e).isAlive() && ++this.huntT <= 600 && !(this.distanceTo(prey) > 64.0F)) {
         double d = (double)this.distanceTo(prey);
         this.getLookControl().setLookAt(prey, 30.0F, 30.0F);
         if (this.huntWindup > 0) {
            if (--this.huntWindup == 0 && d < 3.5 && this.hasLineOfSight(prey)) {
               if (prey.hurt(this.damageSources().mobAttack(this), (float)(16.0 * Settings.damage))) {
                  Gore.burst(l, prey, this, true);
               }

               l.playSound(
                  null,
                  prey.getX(),
                  prey.getY() + 1.0,
                  prey.getZ(),
                  ModSounds.get("tear"),
                  SoundSource.HOSTILE,
                  1.4F,
                  0.9F + this.random.nextFloat() * 0.2F
               );
            }
         } else {
            if (this.huntT % 5 == 0) {
               this.getNavigation().moveTo(prey, d > 8.0 ? 1.4 : 1.2);
            }

            if (d < 3.2 && this.attackCd <= 0 && this.hasLineOfSight(prey)) {
               boolean bite = d < 2.25;
               this.act(bite ? "bite" : "swipe_l", 11);
               this.huntWindup = bite ? 6 : 7;
               this.attackCd = 20;
            }
         }
      } else {
         this.preyId = null;
         this.state(1);
      }
   }

   public boolean huntNow() {
      this.huntCd = 0;
      return this.startHunt((ServerLevel)this.level(), 64.0, true);
   }

   public boolean grabNow(ServerPlayer p) {
      if (p.getVehicle() != null) {
         return false;
      } else {
         this.kidnap((ServerLevel)this.level(), p);
         return this.state() == 14;
      }
   }

   public void feedOn(CorpseEntity c) {
      if (this.state() == 24) {
         this.remainingFood = c.getUUID();
      } else if (this.state() != 14 && this.state() != 15) {
         this.feedOn = c.getUUID();
         this.feedT = 0;
         this.dragT = 0;
         this.preyId = null;
         this.state(9);
      }
   }

   CorpseEntity food(ServerLevel l) {
      Entity e = this.feedOn == null ? null : l.getEntity(this.feedOn);
      CorpseEntity c;
      return e instanceof CorpseEntity && (c = (CorpseEntity)e).isAlive() && !c.isDone() ? c : null;
   }

   void feed(ServerLevel l, ServerPlayer p) {
      CorpseEntity c = this.food(l);
      if (c == null) {
         this.leaveFood(l);
      } else {
         this.feedT++;
         double d = p == null ? 1.0E9 : (double)this.distanceTo(p);
         if (this.dragT > 0) {
            this.dragT--;
            c.setFeeding(false);
            Vec3 fwd = Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(1.1);
            Vec3 from = c.position();
            c.carried = 3;
            c.setPos(this.getX() + fwd.x, this.getY(), this.getZ() + fwd.z);
            if (this.random.nextInt(5) == 0) {
               Gore.trail(l, from, c.position());
            }

            if (this.goal != null && !(this.position().distanceTo(this.goal) < 2.0) && this.dragT != 0) {
               this.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, 1.15);
            } else {
               this.dragT = 0;
               this.goal = null;
               this.getNavigation().stop();
            }
         } else {
            double cd = (double)this.distanceTo(c);
            if (cd > 2.4) {
               c.setFeeding(false);
               this.getNavigation().moveTo(c.getX(), c.getY(), c.getZ(), 1.0);
               if (this.feedT > 400) {
                  this.leaveFood(l);
               }
            } else {
               this.getNavigation().stop();
               this.getLookControl().setLookAt(c.getX(), c.getY(), c.getZ());
               c.setFeeding(true);
               c.setEaten(c.getEaten() + (c.isPerson() ? 0.0015625F : 0.0027777778F));
               this.aggression = Math.max(0.0F, this.aggression - 0.0025F);
               if (this.feedT % 60 == 12) {
                  this.playSound(ModSounds.get("drool"), 0.8F, 0.86F);
               }

               if (this.feedT % 24 == 0) {
                  String snd = this.random.nextInt(3) == 0 ? "tear" : "eat";
                  l.playSound(
                     null,
                     c.getX(),
                     c.getY() + 0.5,
                     c.getZ(),
                     ModSounds.get(snd),
                     SoundSource.HOSTILE,
                     1.6F,
                     0.85F + this.random.nextFloat() * 0.2F
                  );
                  if (this.random.nextInt(4) == 0) {
                     l.playSound(null, c.getX(), c.getY() + 0.5, c.getZ(), ModSounds.get("crack"), SoundSource.HOSTILE, 1.2F, 0.9F);
                  }
               }

               if (this.random.nextInt(50) == 0) {
                  Gore.splatter(l, c.position(), 1, 1.2);
               }

               if (!c.tasted && c.getEaten() >= 0.45F) {
                  this.taste(c);
               }

               if (c.getEaten() >= 1.0F) {
                  c.finish(l);
                  this.leaveFood(l);
                  l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("breath"), SoundSource.HOSTILE, 1.4F, 0.8F);
               } else {
                  if (p != null && d < 16.0 && (Senses.seenBy(p, this) || d < 8.0)) {
                     if ((this.provoked || this.aggression > 1.2F) && !Senses.holdsFire(p)) {
                        this.leaveFood(l);
                        this.startChase(p, d > 8.0);
                     } else {
                        this.act("notice", 10);
                        l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("growl"), SoundSource.HOSTILE, 1.8F, 0.85F);
                        this.dragT = 160;
                        this.goal = Senses.away(l, this.position(), p.position(), 26.0);
                     }
                  }
               }
            }
         }
      }
   }

   void taste(CorpseEntity c) {
      c.tasted = true;
      if (c.isPerson()) {
         UUID id = c.ownerId();
         if (id != null) {
            Memory.ateHuman(id, c.ownerName(), Mimicry.said(id));
         }
      } else {
         Memory.ate(c.getKind());
      }

      if (DEBUG) {
         WendigoMod.LOG.info("[WENDIGO] tasted {} -> {}", c.getKind(), Memory.describe());
      }
   }

   void leaveFood(ServerLevel l) {
      CorpseEntity c = this.food(l);
      if (c != null) {
         c.setFeeding(false);
         if (!c.tasted && c.getEaten() >= 0.3F) {
            this.taste(c);
         }
      }

      this.feedOn = null;
      this.dragT = 0;
      this.goal = null;
      if (this.state() == 9) {
         this.state(1);
      }
   }

   void kidnap(ServerLevel l, ServerPlayer p) {
      this.swingAt = null;
      this.act("grab", 16);
      if (p.startRiding(this, true)) {
         this.carryId = p.getUUID();
         this.carryT = 0;
         this.struggle = 0;
         this.carryDmg = 0.0F;
         Vec3 others = Vec3.ZERO;
         int n = 0;

         for (ServerPlayer o : Senses.playersNear(l, this.position(), 128.0)) {
            if (o != p) {
               others = others.add(o.position());
               n++;
            }
         }

         Vec3 from = n > 0 ? others.scale(1.0 / (double)n) : p.position().add(p.getViewVector(1.0F));
         this.lair = Senses.away(l, this.position(), from, (double)(56 + this.random.nextInt(20)));
         this.state(14);
         p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 280, 0, false, false));
         l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("roar"), SoundSource.HOSTILE, 2.5F, 0.9F);
         if (DEBUG) {
            WendigoMod.LOG.info("[WENDIGO] took {} toward {}", p.getGameProfile().getName(), this.lair);
         }
      }
   }

   ServerPlayer carried(ServerLevel l) {
      if (this.carryId == null) {
         return null;
      } else {
         Player p = l.getPlayerByUUID(this.carryId);
         ServerPlayer sp;
         return p instanceof ServerPlayer && (sp = (ServerPlayer)p).isAlive() && !sp.isSpectator() ? sp : null;
      }
   }

   void carry(ServerLevel l) {
      ServerPlayer v = this.carried(l);
      if (v != null && this.lair != null) {
         this.carryT++;
         if (this.struggleCd > 0) {
            this.struggleCd--;
         }

         if (v.getVehicle() != this) {
            if (this.struggleCd == 0) {
               this.struggle++;
               this.struggleCd = 10;
               this.act(this.random.nextBoolean() ? "flinch" : "twitch", 4);
            }

            if (this.struggle >= 12 || v.distanceTo(this) > 4.0F) {
               this.dropCarried(l, false);
               l.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("hurt"), SoundSource.HOSTILE, 2.0F, 0.9F);
               this.startFlee(v, 60);
               return;
            }

            v.startRiding(this, true);
         }

         this.getNavigation().moveTo(this.lair.x, this.lair.y, this.lair.z, 1.4);
         if (this.carryT % 50 == 0) {
            l.playSound(
               null,
               this.getX(),
               this.getY() + 3.0,
               this.getZ(),
               ModSounds.get(this.random.nextBoolean() ? "breath" : "growl"),
               SoundSource.HOSTILE,
               1.5F,
               0.9F
            );
         }

         if (this.carryT % 100 == 0) {
            v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false));
         }

         if (this.position().distanceTo(this.lair) < 3.5
            || this.carryT > 600
            || this.carryT > 60
               && this.getNavigation().isDone()
               && this.position().distanceTo(this.lair) > 6.0
               && this.carryT % 40 == 0
               && this.random.nextInt(3) == 0) {
            this.dropCarried(l, true);
            this.targetId = v.getUUID();
            this.aggression = 0.55F;
            this.known.put(v.getUUID(), Math.max(this.known.getOrDefault(v.getUUID(), 0), 3600));
            this.startFlee(v, 60);
         }
      } else {
         this.dropCarried(l, false);
         this.state(1);
      }
   }

   void dropCarried(ServerLevel l, boolean atLair) {
      ServerPlayer v = this.carried(l);
      this.carryId = null;
      this.lair = null;
      this.getNavigation().stop();
      if (v != null) {
         if (v.getVehicle() == this) {
            v.stopRiding();
         }

         if (atLair) {
            v.hurt(this.damageSources().mobAttack(this), 3.0F);
            v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, true));
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1, false, true));
            this.act("leap_back", 12);
         }
      }

      if (this.state() == 14) {
         this.state(1);
      }
   }

   protected void positionRider(Entity e, MoveFunction f) {
      if (this.hasPassenger(e)) {
         Vec3 fwd = Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(0.85);
         Vec3 next = this.position().add(fwd.x, 1.35, fwd.z);
         if (!this.level().noCollision(e, e.getBoundingBox().move(next.subtract(e.position())))) {
            fwd = Vec3.ZERO;
         }

         f.accept(e, this.getX() + fwd.x, this.getY() + 1.35, this.getZ() + fwd.z);
      }
   }

   protected boolean canAddPassenger(Entity e) {
      return this.getPassengers().isEmpty() && e instanceof Player;
   }

   public boolean hurt(DamageSource src, float amt) {
      if (!src.is(DamageTypeTags.IS_FALL) && !src.is(DamageTypeTags.IS_DROWNING) && !src.is(DamageTypeTags.IS_FREEZING)) {
         boolean burn = src.is(DamageTypeTags.IS_FIRE);
         if (burn) {
            amt *= 2.5F;
         }

         boolean r;
         if ((r = super.hurt(src, amt)) && !this.level().isClientSide && this.isAlive()) {
            Entity by = src.getEntity();
            if (by instanceof LivingEntity m && this.validThreat(m) && !this.isNoAi()) {
               this.retaliate((ServerLevel)this.level(), m);
               return r;
            }

            if (this.state() == 15 && (burn || by instanceof ServerPlayer)) {
               this.finishDefence();
            }

            if ((this.state() == 20 || this.state() >= 22) && !burn && this.getHealth() >= this.getMaxHealth() * 0.35F) {
               if (by instanceof ServerPlayer defender) {
                  this.targetId = defender.getUUID();
                  this.provoked = true;
               }

               return r;
            }

            if (this.state() >= 17 && by instanceof ServerPlayer) {
               this.state(1);
            }

            if (this.state() == 14) {
               this.carryDmg += amt;
               if (burn || this.carryDmg >= 10.0F) {
                  ServerPlayer v = this.carried((ServerLevel)this.level());
                  this.dropCarried((ServerLevel)this.level(), false);
                  this.level()
                     .playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 3.0F, 1.2F);
                  if (by instanceof ServerPlayer sp2) {
                     this.startFlee(sp2, 200);
                  } else if (v != null) {
                     this.startFlee(v, 200);
                  }

                  return r;
               }
            }

            if (this.state() == 14) {
               if (this.actCd <= 0) {
                  this.act("recoil", 6);
                  this.actCd = 20;
               }

               return r;
            }

            if (this.state() == 9) {
               this.leaveFood((ServerLevel)this.level());
            }

            if (by instanceof ServerPlayer sp) {
               this.targetId = sp.getUUID();
               this.wary.merge(sp.getUUID(), src.getDirectEntity() != by ? 2 : 1, Integer::sum);
               this.provoked = true;
            }

            if (this.actCd <= 0 || burn) {
               this.act(this.random.nextBoolean() ? "flinch" : "twitch", 6);
               this.actCd = 20;
            }

            if (!burn && !(this.getHealth() < this.getMaxHealth() * 0.35F)) {
               if (by instanceof ServerPlayer sp && this.state() != 6 && this.state() != 7) {
                  if (!(this.aggression > 0.3F) && !(this.distanceTo(sp) < 6.0F)) {
                     this.act("leap_back", 14);
                     this.startFlee(sp, 100);
                  } else {
                     this.startChase(sp, this.distanceTo(sp) > 10.0F);
                  }
               }
            } else {
               if (by instanceof ServerPlayer sp3) {
                  this.act("leap_back", 14);
                  this.startFlee(sp3, 300);
               }

               this.level().playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), ModSounds.get("scream"), SoundSource.HOSTILE, 3.0F, 1.25F);
            }
         }

         return r;
      } else {
         return false;
      }
   }

   public void die(DamageSource src) {
      if (this.level() instanceof ServerLevel server) {
         this.resetPlan();
         this.grip.release(this);
         if (this.state() == 14) {
            this.dropCarried(server, false);
         }

         if (this.state() == 9) {
            this.leaveFood(server);
         }
      }

      super.die(src);
      if (!this.level().isClientSide) {
         this.spawnAtLocation(new ItemStack((ItemLike)ModItems.ANTLER.get(), 1 + this.random.nextInt(2)));
         this.spawnAtLocation(new ItemStack(Items.BONE, 2 + this.random.nextInt(3)));
         if (this.random.nextBoolean()) {
            this.spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH, 1 + this.random.nextInt(3)));
         }
      }
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime >= 66 && !this.level().isClientSide()) {
         this.level().broadcastEntityEvent(this, (byte)60);
         this.remove(RemovalReason.KILLED);
      }
   }

   protected SoundEvent getHurtSound(DamageSource s) {
      return ModSounds.get("hurt");
   }

   protected SoundEvent getDeathSound() {
      return ModSounds.get("death");
   }

   protected SoundEvent getAmbientSound() {
      return null;
   }

   protected void playStepSound(BlockPos pos, BlockState st) {
      float v = this.state() != 1 && this.state() != 8 ? (this.state() != 6 && this.state() != 24 ? 0.5F : 0.9F) : 0.25F;
      this.playSound(ModSounds.get("step"), v, 0.85F + this.random.nextFloat() * 0.2F);
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   public boolean isPushable() {
      return this.state() != 6 && this.state() != 24;
   }

   public int getMaxHeadYRot() {
      return 70;
   }

   public void emerge() {
      this.state(12);
      this.playAction("emerge");
      this.level().playSound(null, this.getX(), this.getY() + 0.5, this.getZ(), ModSounds.get("branch"), SoundSource.HOSTILE, 1.74F, 0.93F);
   }

   public void addAdditionalSaveData(CompoundTag t) {
      super.addAdditionalSaveData(t);
      t.putBoolean("UnderCover", this.flattened);
      CompoundTag people = new CompoundTag();
      this.profiles.forEach((id, values) -> people.put(id.toString(), values.copy()));
      t.put("Stalking", people);
      t.putFloat("Hunger", this.aggression);
      t.putInt("Voice", this.voiceSeed);
      CompoundTag lt = new CompoundTag();
      this.learned.forEach((arg_0, arg_1) -> lt.putInt(arg_0, arg_1));
      t.put("Learned", lt);
   }

   public void readAdditionalSaveData(CompoundTag t) {
      super.readAdditionalSaveData(t);
      if (t.getBoolean("UnderCover")) {
         this.duckFor(20);
      }

      CompoundTag people = t.getCompound("Stalking");
      this.profiles.clear();

      for (String key : people.getAllKeys()) {
         if (this.profiles.size() >= 16) {
            break;
         }

         try {
            this.profiles.put(UUID.fromString(key), people.getCompound(key).copy());
         } catch (IllegalArgumentException var6) {
         }
      }

      this.aggression = t.getFloat("Hunger");
      this.voiceSeed = Math.floorMod(t.getInt("Voice"), 3);
      CompoundTag lt = t.getCompound("Learned");

      for (String k : lt.getAllKeys()) {
         this.learned.put(k, lt.getInt(k));
      }
   }
}
