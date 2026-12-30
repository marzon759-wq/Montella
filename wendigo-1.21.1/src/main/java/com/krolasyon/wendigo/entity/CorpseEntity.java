package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.compat.CorpseBase;
import com.krolasyon.wendigo.game.Gore;
import com.krolasyon.wendigo.registry.ModEntities;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public class CorpseEntity extends CorpseBase {
   public static final int FRESH = 12000;
   public static final int REMAINS = 6000;
   private int age;
   private long lastTick = Long.MIN_VALUE;
   private int bones;
   private boolean done;
   private boolean claimed;
   private int feedTimeout;
   public boolean tasted;
   public int carried;

   public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
      super(type, level);
   }

   public static CorpseEntity of(ServerLevel l, LivingEntity victim) {
      CorpseEntity c = (CorpseEntity)((EntityType)ModEntities.CORPSE.get()).create(l);
      if (c == null) {
         return null;
      } else {
         c.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.yBodyRot, 0.0F);
         if (victim instanceof Player p) {
            c.setKind("player");
            c.setOwner(p.getUUID() + "|" + p.getGameProfile().getName());
         } else {
            c.setKind(EntityType.getKey(victim.getType()).toString());
         }

         if (!c.place(l, victim instanceof Animal && !victim.isBaby())) {
            return null;
         } else {
            Gore.splatter(l, victim.position(), 6, 1.4);
            return c;
         }
      }
   }

   public static CorpseEntity left(ServerLevel l, Vec3 at, String kind, float eaten, float yaw) {
      CorpseEntity c = (CorpseEntity)((EntityType)ModEntities.CORPSE.get()).create(l);
      if (c == null) {
         return null;
      } else {
         c.moveTo(at.x, at.y, at.z, yaw, 0.0F);
         c.setKind(kind);
         c.setEaten(eaten);
         c.tasted = true;
         if (!c.place(l, c.canYield())) {
            return null;
         } else {
            Gore.splatter(l, at, 9, 2.0);
            return c;
         }
      }
   }

   private boolean place(ServerLevel l, boolean eligible) {
      this.lastTick = l.getGameTime();
      if (eligible && l.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
         this.bones = 1 + this.random.nextInt(3);
      }

      return l.addFreshEntity(this);
   }

   public boolean isPerson() {
      return "player".equals(this.getKind());
   }

   private boolean canYield() {
      String var1 = this.getKind();

      return switch (var1) {
         case "", "player", "minecraft:player", "minecraft:villager", "minecraft:wandering_trader" -> false;
         default -> true;
      };
   }

   public String ownerName() {
      String[] parts = this.getOwner().split("\\|", 2);
      return parts.length == 2 ? parts[1] : "";
   }

   public UUID ownerId() {
      try {
         return UUID.fromString(this.getOwner().split("\\|", 2)[0]);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   @Override
   public void setFeeding(boolean feeding) {
      this.feedTimeout = feeding ? 10 : 0;
      super.setFeeding(feeding);
   }

   public void tick() {
      super.tick();
      if (!this.isRemoved()) {
         if (this.level() instanceof ServerLevel server) {
            if (this.feedTimeout > 0 && --this.feedTimeout == 0) {
               this.setFeeding(false);
            }

            if (!this.advance(server)) {
               return;
            }

            if (this.getEaten() >= 1.0F && !this.done) {
               this.finish(server);
            }
         }

         if (this.carried > 0) {
            this.carried--;
         } else {
            Vec3 v = this.getDeltaMovement();
            if (!this.onGround()) {
               v = v.add(0.0, -0.06, 0.0);
            }

            this.move(MoverType.SELF, v);
            this.setDeltaMovement(this.onGround() ? v.multiply(0.25, 0.0, 0.25) : v.multiply(0.5, 0.98, 0.5));
         }

         if (this.level().isClientSide() && this.isFeeding() && this.random.nextInt(3) == 0) {
            Vec3 at = this.position().add(this.random.nextGaussian() * 0.25, 0.3, this.random.nextGaussian() * 0.25);
            if (this.random.nextBoolean()) {
               Item meat = this.meatItem();
               Item scrap = meat != null && this.random.nextInt(3) != 0 ? meat : Items.BONE;
               this.level()
                  .addParticle(
                     new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(scrap)),
                     at.x,
                     at.y,
                     at.z,
                     this.random.nextGaussian() * 0.08,
                     0.18 + (double)this.random.nextFloat() * 0.1,
                     this.random.nextGaussian() * 0.08
                  );
            } else {
               this.level()
                  .addParticle(
                     new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                     at.x,
                     at.y,
                     at.z,
                     this.random.nextGaussian() * 0.1,
                     0.2,
                     this.random.nextGaussian() * 0.1
                  );
            }
         }
      }
   }

   private boolean advance(ServerLevel server) {
      long now = server.getGameTime();
      this.age = CorpseRules.advance(this.age, this.lastTick, now);
      this.lastTick = now;
      if (!this.done && this.age >= 12000) {
         this.done = true;
         this.age -= 12000;
         this.bones = Math.min(this.bones, 1);
         this.setEaten(1.0F);
         this.setFeeding(false);
      }

      if (this.done && this.age >= 6000) {
         this.discard();
         return false;
      } else {
         return true;
      }
   }

   public void finish(ServerLevel server) {
      if (!this.claimed && !this.isRemoved() && !this.done) {
         if (this.advance(server) && !this.done) {
            this.done = true;
            this.age = 0;
            this.setEaten(1.0F);
            this.setFeeding(false);
            int count = this.canYield() && server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) ? this.bones : 0;
            this.bones = Math.min(count, 1);
            Gore.splatter(server, this.position(), 8, 1.8);
            if (count > 1) {
               this.spawnAtLocation(new ItemStack(Items.BONE, count - 1), 0.2F);
            }
         }
      }
   }

   public boolean isDone() {
      return this.done;
   }

   public boolean isPickable() {
      return !this.claimed && !this.isRemoved() && !this.isFeeding() && this.carried <= 0;
   }

   public boolean isAttackable() {
      return this.isPickable();
   }

   public boolean canBeHitByProjectile() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return !(amount <= 0.0F)
            && source.is(DamageTypes.PLAYER_ATTACK)
            && source.getDirectEntity() instanceof Player player
            && source.getEntity() == player
            && !this.isInvulnerableTo(source)
         ? this.harvest(player)
         : false;
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && this.harvest(player)
         ? InteractionResult.sidedSuccess(this.level().isClientSide())
         : InteractionResult.PASS;
   }

   private boolean harvest(Player player) {
      if (this.isPickable() && !this.isInvulnerable() && !player.isSpectator() && player.isAlive() && player.mayBuild() && player.level() == this.level()) {
         if (!(this.level() instanceof ServerLevel server)) {
            return true;
         } else if (player.canInteractWithEntity(this, 0.25) && player.hasLineOfSight(this) && this.advance(server)) {
            this.claimed = true;
            int count = this.bones;
            this.bones = 0;
            if (!player.isCreative() && count > 0 && this.canYield() && server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
               this.spawnAtLocation(new ItemStack(Items.BONE, count), 0.2F);
               Item cut = this.meatItem();
               if (cut != null && !this.done) {
                  int amount = CorpseRules.meat(this.age, this.getEaten(), cut == Items.RABBIT || cut == Items.CHICKEN);
                  if (amount > 0) {
                     this.spawnAtLocation(new ItemStack(cut, amount), 0.2F);
                  }
               }
            }

            server.playSound(
               null,
               this.getX(),
               this.getY(),
               this.getZ(),
               ModSounds.get(this.done ? "crack" : "tear"),
               SoundSource.PLAYERS,
               0.68F,
               0.9F + this.random.nextFloat() * 0.2F
            );
            this.gameEvent(GameEvent.ENTITY_INTERACT, player);
            this.discard();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private Item meatItem() {
      String var1 = this.getKind();

      return switch (var1) {
         case "minecraft:cow", "minecraft:mooshroom" -> Items.BEEF;
         case "minecraft:pig", "minecraft:hoglin" -> Items.PORKCHOP;
         case "minecraft:sheep" -> Items.MUTTON;
         case "minecraft:chicken" -> Items.CHICKEN;
         case "minecraft:rabbit" -> Items.RABBIT;
         default -> null;
      };
   }

   protected void readAdditionalSaveData(CompoundTag t) {
      this.setKind(t.getString("Kind"));
      this.setOwner(t.getString("Owner"));
      this.done = t.getBoolean("Done");
      float eaten = t.getFloat("Eaten");
      this.setEaten(!this.done && Float.isFinite(eaten) ? eaten : 1.0F);
      this.age = Math.max(0, Math.min(t.getInt("Age"), 18000));
      this.tasted = t.getBoolean("Tasted");
      this.lastTick = t.contains("WendigoLastTick", 4) ? t.getLong("WendigoLastTick") : Long.MIN_VALUE;
      this.bones = CorpseRules.boneBudget(this.done, t.contains("WendigoBones", 3), t.getInt("WendigoBones"), this.canYield());
   }

   protected void addAdditionalSaveData(CompoundTag t) {
      t.putString("Kind", this.getKind());
      t.putString("Owner", this.getOwner());
      t.putFloat("Eaten", this.getEaten());
      t.putInt("Age", this.age);
      t.putBoolean("Done", this.done);
      t.putBoolean("Tasted", this.tasted);
      t.putLong("WendigoLastTick", this.lastTick);
      t.putInt("WendigoBones", this.bones);
   }
}
