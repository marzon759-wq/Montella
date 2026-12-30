package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Getting up a wall by hand: walk to it, reach, pull at a steady pace while hands and hooves take turns, get both hands on
 * the edge, haul the body over. Eaves are swung out around. The body never passes through a block; everything is a push.
 */
final class WallGrip {
   private static final double REACH = 3.75;
   private Direction face;
   private int climbing;
   private int rest;
   private int approach;
   private double baseY;
   private Vec3 destination;
   private BlockPos top;
   private int over;
   private double startY;
   private int swing;

   void release(WendigoEntity w) {
      if (this.face != null) {
         this.rest = w.tickCount + 36;
         this.face = null;
         if (this.over > 0) {
            w.focus(null);
         }
      }

      w.flag(512, false);
      this.climbing = this.approach = this.over = this.swing = 0;
      this.top = null;
   }

   boolean active() {
      return this.face != null;
   }

   private static boolean solid(ServerLevel l, BlockPos pos) {
      return l.hasChunkAt(pos) && !(l.getBlockState(pos).getBlock() instanceof DoorBlock) && !l.getBlockState(pos).getCollisionShape(l, pos).isEmpty();
   }

   private static boolean wall(WendigoEntity w, ServerLevel l, Direction face, double reach, double dy) {
      return solid(l, BlockPos.containing(w.position().add(Vec3.atLowerCornerOf(face.getNormal()).scale(reach)).add(0.0, dy, 0.0)));
   }

   /** off the wall and at something below, pushing with both legs */
   boolean kick(WendigoEntity w, ServerLevel l, Vec3 at) {
      if (this.face == null || this.climbing < 12 || this.over > 0) {
         return false;
      }

      Vec3 d = at.subtract(w.position());
      double flat = d.horizontalDistance();
      if (d.y > -1.2 || flat < 2.4 || flat > 9.0) {
         return false;
      }

      double fall = Math.sqrt(2.0 * (-d.y + 0.6) / 0.075);
      w.playAction("wall_kick");
      this.release(w);
      w.setDeltaMovement(d.multiply(1.0, 0.0, 1.0).normalize().scale(Math.min(0.95, flat / fall * 1.25)).add(0.0, 0.26, 0.0));
      w.playSound(ModSounds.get("growl"), 1.6F, 1.05F);
      return true;
   }

   boolean travel(WendigoEntity w, ServerLevel l, Vec3 goal, boolean needHeight) {
      if (!Settings.climbing || goal == null || w.isInWater() || w.isPassenger() || w.isVehicle() || w.isOnFire()) {
         this.release(w);
         return false;
      }

      if (this.over > 0) {
         return this.haul(w, l);
      }

      if (this.face == null && !this.find(w, l, goal, needHeight)) {
         return false;
      }

      Vec3 normal = Vec3.atLowerCornerOf(this.face.getNormal());
      boolean hold = wall(w, l, this.face, 0.68, 0.05) || wall(w, l, this.face, 0.68, 1.12);
      if (this.climbing == 0 && !hold) {
         if (++this.approach <= 44 && !(this.destination.distanceToSqr(goal) > 196.0)) {
            Vec3 target = w.position().add(normal.scale(1.8));
            w.getNavigation().stop();
            w.getMoveControl().setWantedPosition(target.x, w.getY(), target.z, w.state() == 6 ? 1.1 : 0.7);
            return true;
         }

         this.release(w);
         return false;
      }

      if (this.climbing > 320 || w.getY() - this.baseY > 19.0 || this.climbing > 24 && w.getY() < this.baseY + 0.4) {
         this.release(w);
         return false;
      }

      w.getNavigation().stop();
      w.getLookControl().setLookAt(w.getX() + normal.x * 2.0, w.getEyeY() + 1.6, w.getZ() + normal.z * 2.0, 60.0F, 40.0F);
      w.setYRot(this.face.toYRot());
      w.yBodyRot = w.getYRot();
      w.fallDistance = 0.0F;
      double pace = w.state() == 6 ? 0.099 : 0.077;
      if (this.swing == 0 && !l.noCollision(w, w.getBoundingBox().move(0.0, 0.17, 0.0))) {
         // eaves: is there room to hang out from under them?
         Vec3 out = normal.scale(-1.08);
         if (!l.noCollision(w, w.getBoundingBox().move(out)) || !l.noCollision(w, w.getBoundingBox().move(out).expandTowards(0.0, 2.2, 0.0))) {
            this.release(w);
            return false;
         }

         this.swing = 1;
      }

      this.climbing++;
      w.flag(512, true);
      if (this.climbing % 13 == 1) {
         w.playSound(ModSounds.get(this.climbing % 26 < 13 ? "knuckle" : "branch"), 0.64F, 0.69F);
      }

      if (this.swing > 0 && this.swing <= 12) {
         this.swing++;
         w.setDeltaMovement(normal.scale(-0.095).add(0.0, 0.0, 0.0));
         return true;
      }

      if (this.swing == 0 && !hold) {
         this.release(w);
         return false;
      }

      // both hands can reach the edge: over it goes
      BlockPos edge = this.edge(w, l);
      if (edge != null) {
         this.top = edge;
         this.over = 1;
         this.startY = w.getY();
         w.flag(512, false);
         w.focus(edge);
         w.playAction("mantle");
         return this.haul(w, l);
      }

      // stay in line with a single trunk or pillar
      Vec3 side = new Vec3(-normal.z, 0.0, normal.x);
      BlockPos wall = BlockPos.containing(w.position().add(normal.scale(0.68)).add(0.0, 1.12, 0.0));
      double off = Vec3.atCenterOf(wall).subtract(w.position()).dot(side);
      boolean lone = !solid(l, wall.relative(this.face.getClockWise())) || !solid(l, wall.relative(this.face.getCounterClockWise()));
      w.setDeltaMovement(normal.scale(this.swing > 0 ? 0.0 : 0.105).add(0.0, pace, 0.0).add(lone ? side.scale(Math.max(-0.04, Math.min(0.04, off))) : Vec3.ZERO));
      return true;
   }

   private boolean find(WendigoEntity w, ServerLevel l, Vec3 goal, boolean needHeight) {
      Vec3 delta = goal.subtract(w.position());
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
         if (dir.dot(Vec3.atLowerCornerOf(d.getNormal())) >= 0.54) {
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
      return true;
   }

   /** the block whose upper edge both hands can take, with room for the body above it */
   private BlockPos edge(WendigoEntity w, ServerLevel l) {
      Vec3 normal = Vec3.atLowerCornerOf(this.face.getNormal());
      Vec3 in = w.position().add(normal.scale(0.75));

      for (int i = Mth.floor(w.getY() + REACH + 0.05) - 1; i >= Mth.floor(w.getY() + 0.9); i--) {
         BlockPos p = BlockPos.containing(in.x, i, in.z);
         if (solid(l, p)) {
            double up = p.getY() + l.getBlockState(p).getCollisionShape(l, p).max(Direction.Axis.Y);
            Vec3 stand = new Vec3(w.getX() + normal.x * 0.95, up + 0.02, w.getZ() + normal.z * 0.95);
            boolean room = l.noCollision(w, w.getType().getDimensions().makeBoundingBox(stand)) && l.noCollision(w, w.getBoundingBox().move(0.0, up + 0.02 - w.getY(), 0.0));
            return room ? p : null;
         }
      }

      return null;
   }

   /** how far the feet are below the edge while the hands stay on it; the clip was made to the same curve */
   private static double below(double t) {
      if (t < 7.0) {
         return REACH;
      } else if (t < 16.0) {
         return Mth.lerp(ease((t - 7.0) / 9.0), REACH, 2.62);
      } else {
         return t < 23.0 ? Mth.lerp(ease((t - 16.0) / 7.0), 2.62, 1.37) : Mth.lerp(ease((t - 23.0) / 6.0), 1.37, -0.06);
      }
   }

   private static double ease(double k) {
      double c = Mth.clamp(k, 0.0, 1.0);
      return c * c * (3.0 - 2.0 * c);
   }

   private boolean haul(WendigoEntity w, ServerLevel l) {
      Vec3 normal = Vec3.atLowerCornerOf(this.face.getNormal());
      if (!solid(l, this.top) || this.over > 40) {
         this.release(w);
         return false;
      }

      w.getNavigation().stop();
      w.setYRot(this.face.toYRot());
      w.yBodyRot = w.getYRot();
      w.fallDistance = 0.0F;
      double edge = this.top.getY() + l.getBlockState(this.top).getCollisionShape(l, this.top).max(Direction.Axis.Y);
      double want = Math.max(this.startY, edge - below(this.over));
      double dy = Mth.clamp(want - w.getY(), -0.05, 0.34);
      boolean up = w.getY() > edge - 0.02;
      w.setDeltaMovement(normal.scale(up ? 0.17 : (this.swing > 0 ? 0.0 : 0.06)).add(0.0, dy, 0.0));
      if (this.over == 7) {
         w.playSound(ModSounds.get("branch"), 0.8F, 0.6F);
      } else if (this.over == 18) {
         w.playSound(ModSounds.get("breath"), 1.0F, 0.68F);
      }

      if (++this.over > 35 && up) {
         w.playSound(ModSounds.get("step"), 1.0F, 0.75F);
         this.release(w);
         return false;
      }

      return true;
   }
}
