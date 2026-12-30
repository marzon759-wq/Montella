package com.krolasyon.wendigo.entity;

import static com.krolasyon.wendigo.mind.Tree.step;

import com.krolasyon.wendigo.game.Echoes;
import com.krolasyon.wendigo.game.Marks;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Shelters;
import com.krolasyon.wendigo.mind.Tree;
import com.krolasyon.wendigo.mind.Tree.Status;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The steps tactics are made of. */
final class Moves {
   private Moves() {
   }

   static void say(Hunter h, String sound, float vol, float pitch) {
      h.w.playSound(ModSounds.get(sound), vol, pitch * (0.95F + h.rnd().nextFloat() * 0.1F));
   }

   static void at(Hunter h, Vec3 p, String sound, float vol, float pitch) {
      at(h, p, ModSounds.get(sound), vol, pitch);
   }

   static void at(Hunter h, Vec3 p, SoundEvent ev, float vol, float pitch) {
      Echoes.emit(h.level(), p, ev, vol, pitch * (0.96F + h.rnd().nextFloat() * 0.08F));
   }

   /** turn the whole body on the spot */
   static void face(Hunter h, Vec3 at, float speed) {
      float yaw = (float)Math.toDegrees(Math.atan2(h.w.getX() - at.x, at.z - h.w.getZ()));
      float y = Mth.approachDegrees(h.w.getYRot(), yaw, speed);
      h.w.setYRot(y);
      h.w.yBodyRot = y;
      h.w.getLookControl().setLookAt(at.x, at.y + 1.5, at.z, 20.0F, 20.0F);
   }

   /** walk there in that gait; fails when there is no way */
   static Tree<Hunter> go(String gait, String still, double near, int max, Function<Hunter, Vec3> where) {
      return new Tree<>() {
         private Vec3 to;
         private int stuck;
         private int limit;
         private String now;
         private Vec3 via;

         @Override
         protected void enter(Hunter h) {
            this.stuck = 0;
            this.aim(h);
            h.w.pose(gait, still);
         }

         /** never straight across in front of the prey: around it, on the side that is already nearer */
         private void around(Hunter h) {
            this.via = null;
            Vec3 a = h.w.position(), p = h.at();
            Vec3 d = this.to.subtract(a).multiply(1.0, 0.0, 1.0);
            double len = d.length();
            if (len < 10.0 || h.dist() < 9.0 || this.to.distanceTo(p) < 5.5 || h.tactic != null && h.tactic.brave) {
               return;
            }

            Vec3 n = d.scale(1.0 / len);
            double along = p.subtract(a).multiply(1.0, 0.0, 1.0).dot(n);
            Vec3 off = a.add(n.scale(Math.max(0.0, Math.min(len, along)))).subtract(p).multiply(1.0, 0.0, 1.0);
            if (off.length() < 9.0) {
               Vec3 side = off.length() < 0.3 ? new Vec3(-n.z, 0.0, n.x) : off.normalize();
               this.via = h.find(p.add(side.scale(14.0)), 0.0, 4.0, 8, x -> true, x -> 0.0);
            }
         }

         private void aim(Hunter h) {
            this.to = where.apply(h);
            h.spot = this.to;
            this.now = gait;
            if (this.to != null) {
               double v = Math.max(0.02, Math.abs(Clips.of(gait).speed()));
               h.stuckAt = -999;
               this.limit = max + (int)(h.w.position().distanceTo(this.to) * 9.0 + Math.min(9.0, h.w.position().distanceTo(this.to)) / v);
               this.around(h);
               this.limit += this.via == null ? 0 : 160;
            }
         }

         /** a long way is covered at a run while nobody can see or hear it; the last stretch in the gait the plan wants */
         private String gaitFor(Hunter h, double d) {
            double v = Math.abs(Clips.of(gait).speed());
            if (gait.equals("limp") || gait.equals("backstep") || h.watched() || v >= 0.12) {
               return gait;
            } else if (d > 16.0 && h.dist() > 18.0) {
               return "run";
            } else {
               return d > 8.0 && v < 0.08 && h.dist() > 8.0 ? "walk" : gait;
            }
         }

         @Override
         protected Status run(Hunter h) {
            if (this.to == null) {
               // no such place just now; the prey may turn or step out in a moment
               if (this.age % 12 == 0) {
                  this.aim(h);
               }

               return this.to == null && this.age > 40 ? Status.FAIL : Status.RUN;
            }

            double d = h.w.position().distanceTo(this.to);
            String g = this.gaitFor(h, d);
            if (!g.equals(this.now)) {
               this.now = g;
               h.w.pose(g, still);
               h.w.getNavigation().setSpeedModifier(h.w.pace(g));
            }

            if (d < near) {
               h.w.getNavigation().stop();
               return Status.DONE;
            }

            if (this.age > this.limit) {
               return d < near + 2.5 ? Status.DONE : Status.FAIL;
            }

            if (h.w.climbing() || this.stuck >= 3 && this.to.y > h.w.getY() + 1.4) {
               if (h.w.climbTo(this.to, true)) {
                  return Status.RUN;
               }
            }

            if (this.age % 10 == 0 || h.w.getNavigation().isDone()) {
               if (this.via != null && h.w.position().distanceTo(this.via) < 3.0) {
                  this.via = null;
               }

               Vec3 step = this.via == null ? this.to : this.via;
               if (!h.w.getNavigation().moveTo(step.x, step.y, step.z, h.w.pace(this.now)) || h.w.getNavigation().isDone()) {
                  this.via = null;
                  h.stuckAt = h.w.tickCount;
                  if (++this.stuck > 14) {
                     return d < near + 2.5 ? Status.DONE : Status.FAIL;
                  }
               }
            }

            return Status.RUN;
         }

         @Override
         protected void leave(Hunter h) {
            h.w.getNavigation().stop();
         }

         @Override
         public String where() {
            return "go:" + gait;
         }
      };
   }

   /** hold a pose, facing where the prey is believed to be, until something or for a while */
   static Tree<Hunter> pose(String loop, int min, int max, Predicate<Hunter> until) {
      return new Tree<>() {
         private int span;

         @Override
         protected void enter(Hunter h) {
            this.span = min + h.rnd().nextInt(Math.max(1, max - min));
            h.w.getNavigation().stop();
            h.w.pose(loop, loop);
         }

         @Override
         protected Status run(Hunter h) {
            face(h, h.at(), 9.0F);
            return this.age >= this.span || this.age > 8 && until.test(h) ? Status.DONE : Status.RUN;
         }

         @Override
         public String where() {
            return "pose:" + loop;
         }
      };
   }

   static Tree<Hunter> pose(String loop, int min, int max) {
      return pose(loop, min, max, h -> false);
   }

   /** play a clip once and wait for its end; the event runs on its contact frame */
   static Tree<Hunter> clip(String clip, Consumer<Hunter> contact) {
      Clips.Clip c = Clips.of(clip);
      return step("clip:" + clip, (h, a) -> {
         if (a == 0) {
            h.w.getNavigation().stop();
            h.w.playAction(clip);
         }

         if (a == c.contact() && contact != null) {
            contact.accept(h);
         }

         return a >= c.ticks() - 2 ? Status.DONE : Status.RUN;
      });
   }

   static Tree<Hunter> clip(String clip) {
      return clip(clip, null);
   }

   static Tree<Hunter> once(Consumer<Hunter> c) {
      return Tree.once(c);
   }

   static Tree<Hunter> check(Predicate<Hunter> p) {
      return step("check", (h, a) -> p.test(h) ? Status.DONE : Status.FAIL);
   }

   /** the attack proper: from here on the chase takes over */
   static Tree<Hunter> strike() {
      return step("strike", (h, a) -> {
         ServerPlayer p = h.prey();
         if (p != null && (h.sees() || h.dist() < 14.0)) {
            h.w.spring(h.level(), p);
            return Status.RUN;
         }

         return Status.FAIL;
      });
   }

   /** out of sight and away, without a sound */
   static Tree<Hunter> slip(int max) {
      return Tree.within(max, Status.DONE, Tree.any(go("prowl", "crouch", 2.0, max, h -> h.unseen(24.0, 40.0)), go("run", "crouch", 3.0, max, h -> Senses.away(h.level(), h.w.position(), h.at(), 30.0))));
   }

   /** break off and be gone when stared at, the way people are not sure afterwards what they saw */
   static Tree<Hunter> shy(int stare, Tree<Hunter> main) {
      return Tree.unless(h -> h.watchedFor() > stare, main, Tree.seq(clip("head_tilt"), slip(160)));
   }

   /** climb the outside of the house and stand on its roof */
   static Tree<Hunter> roof() {
      return Tree.seq(go("prowl", "crouch", 2.2, 260, h -> {
         BlockPos b = h.house();
         if (b == null || !Settings.climbing) {
            return null;
         }

         Vec3 c = Vec3.atBottomCenterOf(b);
         BlockPos top = Senses.ground(h.level(), b.getX() + 0.5, b.getZ() + 0.5);
         h.mark = top;
         if (top.getY() - b.getY() > 16) {
            return null;
         }

         // the nearest place on the ground next to a wall under a roof edge
         return h.find(new Vec3(c.x, h.w.getY(), c.z), 3.0, 14.0, 40, s -> s.y < top.getY() - 1.5 && wallNear(h, s), s -> -s.distanceTo(c) * 0.15);
      }), step("climb", (h, a) -> {
         if (h.mark == null || a > 420) {
            return Status.FAIL;
         }

         Vec3 t = Vec3.atBottomCenterOf(h.mark);
         if (h.w.onGround() && !h.w.climbing() && h.w.getY() > t.y - 2.6 && a > 10) {
            return Status.DONE;
         }

         h.w.pose("prowl", "crouch");
         if (!h.w.climbTo(t, true)) {
            if (a % 12 == 0) {
               h.w.getNavigation().moveTo(t.x, h.w.getY(), t.z, h.w.pace("prowl"));
            }
         }

         return Status.RUN;
      }));
   }

   static boolean wallNear(Hunter h, Vec3 s) {
      BlockPos b = BlockPos.containing(s).above();

      for (Direction d : Direction.Plane.HORIZONTAL) {
         for (int i = 1; i <= 2; i++) {
            BlockPos q = b.relative(d, i);
            if (h.level().isLoaded(q)
               && h.level().getBlockState(q).isCollisionShapeFullBlock(h.level(), q)
               && !h.level().getBlockState(q).is(net.minecraft.tags.BlockTags.LOGS)
               && h.level().getBlockState(q.above()).isCollisionShapeFullBlock(h.level(), q.above())) {
               return true;
            }
         }
      }

      return false;
   }

   /** somebody walks about up there */
   static Tree<Hunter> pacing(int steps) {
      return new Tree<>() {
         private int left;
         private Vec3 to;

         @Override
         protected void enter(Hunter h) {
            this.left = steps;
            h.w.pose("roof_walk", "roof_edge");
         }

         @Override
         protected Status run(Hunter h) {
            if (this.age % 45 == 0) {
               if (--this.left < 0) {
                  return Status.DONE;
               }

               this.to = h.find(h.w.position(), 1.5, 5.0, 12, s -> Math.abs(s.y - h.w.getY()) < 1.6, s -> -s.distanceTo(h.at()) * 0.4);
               if (this.to != null) {
                  h.w.getNavigation().moveTo(this.to.x, this.to.y, this.to.z, h.w.pace("roof_walk"));
               }
            }

            if (this.age % 19 == 9 && h.w.moving()) {
               BlockPos b = h.w.getOnPos();
               at(h, h.w.position(), h.level().getBlockState(b).getSoundType(h.level(), b, h.w).getStepSound(), 1.5F, 0.6F);
               if (h.rnd().nextInt(4) == 0) {
                  at(h, h.w.position(), "branch", 0.8F, 0.6F);
               }
            }

            return Status.RUN;
         }

         @Override
         public String where() {
            return "pacing";
         }
      };
   }

   /** stand in front of an opening, the face at the wall */
   static Tree<Hunter> toOpening(Function<Hunter, BlockPos> which) {
      return Tree.seq(go("tiptoe", "freeze", 0.75, 700, h -> {
         BlockPos b = which.apply(h);
         h.mark = b;
         if (b == null) {
            return null;
         }

         Vec3 out = Shelters.outward(h.level(), b, h.house() == null ? h.at() : Vec3.atCenterOf(h.house()));
         Vec3 s = Vec3.atBottomCenterOf(b).add(out.scale(1.25));
         return new Vec3(s.x, Senses.ground(h.level(), s.x, s.z).getY(), s.z);
      }), step("settle", (h, a) -> {
         h.w.focus(h.mark);
         face(h, Vec3.atBottomCenterOf(h.mark), 14.0F);
         return a >= 10 ? Status.DONE : Status.RUN;
      }));
   }

   /** like pose, but turned to the wall it stands at */
   static Tree<Hunter> atOpening(String loop, int min, int max, Consumer<Hunter> each) {
      return new Tree<>() {
         private int span;

         @Override
         protected void enter(Hunter h) {
            this.span = min + h.rnd().nextInt(Math.max(1, max - min));
            h.w.pose(loop, loop);
            h.w.focus(h.mark);
         }

         @Override
         protected Status run(Hunter h) {
            if (h.mark == null) {
               return Status.FAIL;
            }

            face(h, Vec3.atBottomCenterOf(h.mark), 14.0F);
            if (h.sees()) {
               h.w.getLookControl().setLookAt(h.at().x, h.at().y + 1.5, h.at().z, 12.0F, 20.0F);
            }

            each.accept(h);
            return this.age >= this.span ? Status.DONE : Status.RUN;
         }

         @Override
         public String where() {
            return "at:" + loop;
         }
      };
   }

   static Tree<Hunter> tap() {
      int[] taps = {11, 14, 16, 19, 27, 30, 32, 35};
      return step("tap", (h, a) -> {
         if (a == 0) {
            h.w.playAction("window_tap");
         }

         for (int t : taps) {
            if (a == t && h.mark != null) {
               at(h, Vec3.atCenterOf(h.mark), h.level().getBlockState(h.mark).getSoundType(h.level(), h.mark, h.w).getHitSound(), 0.85F, 1.7F);
            }
         }

         return a >= 44 ? Status.DONE : Status.RUN;
      });
   }

   static Tree<Hunter> scratch(int ticks) {
      return Tree.seq(atOpening("door_scratch", ticks, ticks + 30, h -> {
         if (h.w.tickCount % 26 == 8) {
            at(h, Vec3.atCenterOf(h.mark), "scrape", 1.1F, 0.8F);
         }

         if (h.w.tickCount % 40 == 0) {
            Marks.claw(h.level(), h.w, h.mark);
         }
      }));
   }

   static void footstep(Hunter h, Vec3 p, float vol) {
      ServerLevel l = h.level();
      BlockPos b = Senses.ground(l, p.x, p.z).below();
      if (l.isLoaded(b)) {
         at(h, new Vec3(p.x, b.getY() + 1.0, p.z), l.getBlockState(b).getSoundType(l, b, h.w).getStepSound(), vol, 0.92F);
      }
   }
}
