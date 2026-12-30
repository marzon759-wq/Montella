package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

final class WallGrip {
   private Direction face;
   private int climbing;
   private int rest;
   private int approach;
   private int crest;
   private double baseY;
   private Vec3 destination;

   void release(WendigoEntity w) {
      if (this.face != null) {
         this.rest = w.tickCount + 36;
         this.face = null;
      }

      w.flag(512, false);
      this.climbing = this.approach = this.crest = 0;
   }

   private static boolean wall(WendigoEntity w, ServerLevel l, Direction face, double reach, double dy) {
      Vec3 step = Vec3.atLowerCornerOf(face.getNormal()).scale(reach);
      Vec3 point = w.position().add(step).add(0.0, dy, 0.0);
      BlockPos pos = BlockPos.containing(point);
      return l.hasChunkAt(pos) && !(l.getBlockState(pos).getBlock() instanceof DoorBlock) && !l.getBlockState(pos).getCollisionShape(l, pos).isEmpty();
   }

   boolean travel(WendigoEntity w, ServerLevel l, Vec3 goal, boolean needHeight) {
      if (Settings.climbing && goal != null && !w.isInWater() && !w.isPassenger() && !w.isVehicle() && !w.isOnFire()) {
         Vec3 delta = goal.subtract(w.position());
         if (this.face == null) {
            if (this.rest > w.tickCount || !w.onGround() || delta.horizontalDistanceSqr() > 529.0 || !needHeight && !w.horizontalCollision && !w.getNavigation().isDone()) {
               return false;
            }

            if (delta.horizontalDistanceSqr() < 0.03) {
               return false;
            }

            Vec3 dir = delta.multiply(1.0, 0.0, 1.0).normalize();
            Direction best = null;
            double nearest = 8.0;

            for (Direction d : Plane.HORIZONTAL) {
               Vec3 axis = Vec3.atLowerCornerOf(d.getNormal());
               if (!(dir.dot(axis) < 0.54)) {
                  for (int i = 1; i <= 5; i++) {
                     if (wall(w, l, d, (double)i, 0.41)) {
                        if (wall(w, l, d, (double)i, 1.35) && (double)i <= nearest) {
                           best = d;
                           nearest = (double)i;
                        }
                        break;
                     }
                  }
               }
            }

            if (best == null) {
               return false;
            }

            this.face = best;
            this.destination = goal;
            this.baseY = w.getY();
         }

         Vec3 normal = Vec3.atLowerCornerOf(this.face.getNormal());
         boolean hold = wall(w, l, this.face, 0.68, 0.05) || wall(w, l, this.face, 0.68, 1.12);
         if (this.climbing == 0 && !hold) {
            if (++this.approach <= 44 && !(this.destination.distanceToSqr(goal) > 196.0)) {
               Vec3 target = w.position().add(normal.scale(1.8));
               w.getNavigation().stop();
               w.getMoveControl().setWantedPosition(target.x, w.getY(), target.z, 1.1);
               return true;
            } else {
               this.release(w);
               return false;
            }
         } else if (this.climbing <= 145
            && !(w.getY() - this.baseY > 19.0)
            && (this.climbing <= 14 || !(w.getY() < this.baseY + 0.4))
            && l.noCollision(w, w.getBoundingBox().move(0.0, 0.17, 0.0))) {
            w.getNavigation().stop();
            w.getLookControl().setLookAt(w.getX() + normal.x * 2.0, w.getEyeY() + 1.6, w.getZ() + normal.z * 2.0, 60.0F, 40.0F);
            w.setYRot(this.face.toYRot());
            w.yBodyRot = w.getYRot();
            w.fallDistance = 0.0F;
            if (hold && this.crest == 0) {
               w.flag(512, true);
               if (this.climbing++ % 12 == 0) {
                  w.playSound(ModSounds.get(this.climbing % 24 < 12 ? "knuckle" : "branch"), 0.64F, 0.69F);
               }

               w.setDeltaMovement(normal.scale(0.105).add(0.0, 0.154, 0.0));
               return true;
            } else if (++this.crest <= 6) {
               w.setDeltaMovement(normal.scale(0.19).add(0.0, this.crest == 1 ? 0.1 : Math.max(-0.1, w.getDeltaMovement().y), 0.0));
               if (this.crest == 1) {
                  w.playSound(ModSounds.get("breath"), 1.0F, 0.68F);
               }

               return true;
            } else {
               this.release(w);
               return false;
            }
         } else {
            this.release(w);
            return false;
         }
      } else {
         this.release(w);
         return false;
      }
   }
}
