package com.krolasyon.wendigo.entity;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Development only: a real ServerPlayer without a client. It walks with collisions, looks, fights and lives by a little script. */
final class Bot extends ServerPlayer {
   Vec3 goal;
   double speed = 0.2;
   Consumer<Bot> life = b -> {};
   int deaths;
   double fallY;
   boolean immortal;

   private Bot(MinecraftServer s, ServerLevel l, String name) {
      super(s, l, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), net.minecraft.server.level.ClientInformation.createDefault());
   }

   static Bot join(ServerLevel l, Vec3 at, String name) {
      Bot b = new Bot(l.getServer(), l, name);
      b.setPos(at);
      Connection c = new Connection(PacketFlow.SERVERBOUND) {
         @Override
         public void send(net.minecraft.network.protocol.Packet<?> p, net.minecraft.network.PacketSendListener l) {
         }

         @Override
         public void send(net.minecraft.network.protocol.Packet<?> p, net.minecraft.network.PacketSendListener l, boolean flush) {
         }

         @Override
         public void send(net.minecraft.network.protocol.Packet<?> p) {
         }
      };
      new EmbeddedChannel(c);
      l.getServer().getPlayerList().placeNewPlayer(c, b, net.minecraft.server.network.CommonListenerCookie.createInitial(b.getGameProfile(), false));
      b.setGameMode(GameType.SURVIVAL);
      b.teleportTo(l, at.x, at.y, at.z, 0.0F, 0.0F);
      return b;
   }

   /** a client would do this */
   void live() {
      if (this.isRemoved()) {
         return;
      }

      this.life.accept(this);
      if (this.isPassenger() || this.isSleeping()) {
         this.fallY = 0.0;
      } else {
         Vec3 v = Vec3.ZERO;
         Vec3 push = this.getDeltaMovement();
         if (this.goal != null) {
            Vec3 d = this.goal.subtract(this.position()).multiply(1.0, 0.0, 1.0);
            if (d.length() < 0.35) {
               this.goal = null;
            } else {
               v = d.normalize().scale(Math.min(this.speed, d.length()));
               this.look(this.position().add(d.normalize().scale(4.0)).add(0.0, 1.6, 0.0));
            }
         }

         this.fallY = this.onGround() ? -0.08 : Math.max(-2.0, (this.fallY - 0.08) * 0.98);
         if (push.y > 0.05) {
            this.fallY = push.y;
         }

         boolean blocked = this.horizontalCollision && this.onGround() && this.goal != null;
         if (blocked) {
            this.fallY = 0.42;
         }

         this.move(MoverType.SELF, new Vec3(v.x + push.x, this.fallY, v.z + push.z));
         this.setDeltaMovement(push.x * (this.onGround() ? 0.55 : 0.91), 0.0, push.z * (this.onGround() ? 0.55 : 0.91));
         this.serverLevel().getChunkSource().move(this);
      }

      this.doTick();
      if (this.immortal && this.getHealth() < 7.0F) {
         this.setHealth(this.getMaxHealth());
      }

      this.getFoodData().setFoodLevel(18);
   }

   @Override
   public void die(net.minecraft.world.damagesource.DamageSource s) {
      this.deaths++;
      super.die(s);
   }

   void look(Vec3 at) {
      Vec3 d = at.subtract(this.getEyePosition());
      this.setYRot((float)Math.toDegrees(Math.atan2(-d.x, d.z)));
      this.setYHeadRot(this.getYRot());
      this.setXRot((float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
   }

   void go(BlockPos p) {
      this.goal = Vec3.atBottomCenterOf(p);
   }

   void leave() {
      this.server.getPlayerList().remove(this);
   }
}
