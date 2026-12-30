package com.krolasyon.wendigo.entity;

import static com.krolasyon.wendigo.entity.Hunter.*;
import static com.krolasyon.wendigo.entity.Moves.*;
import static com.krolasyon.wendigo.mind.Phase.*;
import static com.krolasyon.wendigo.mind.Tree.any;
import static com.krolasyon.wendigo.mind.Tree.seq;
import static com.krolasyon.wendigo.mind.Tree.step;
import static com.krolasyon.wendigo.mind.Tree.unless;
import static com.krolasyon.wendigo.mind.Tree.within;

import com.krolasyon.wendigo.game.Echoes;
import com.krolasyon.wendigo.game.GameSounds;
import com.krolasyon.wendigo.game.Gore;
import com.krolasyon.wendigo.game.Marks;
import com.krolasyon.wendigo.game.Memory;
import com.krolasyon.wendigo.game.Mimicry;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Shelters;
import com.krolasyon.wendigo.mind.Dossier;
import com.krolasyon.wendigo.mind.Phase;
import com.krolasyon.wendigo.mind.Tree;
import com.krolasyon.wendigo.mind.Tree.Status;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/** Everything it knows how to do. The planner strings these together; what worked on somebody is remembered in that player's dossier. */
public final class Tactics {
   static final List<Tactic> ALL = new ArrayList<>();

   private Tactics() {
   }

   public static List<String> names() {
      return ALL.stream().map(t -> t.name).toList();
   }

   private static Tactic add(String name, Phase from, Phase to) {
      Tactic t = new Tactic(name, from, to);
      ALL.add(t);
      return t;
   }

   private static boolean night(Hunter h) {
      return Senses.night(h.level());
   }

   private static BlockPos window(Hunter h) {
      BlockPos b = h.house();
      return b == null ? null : Shelters.window(h.level(), b, h.w.position(), 12, 4);
   }

   private static BlockPos usualDoor(Hunter h) {
      BlockPos b = h.house();
      return b == null ? null : Shelters.find(h.level(), b, h.w.position(), null, 15, 5, false);
   }

   private static BlockPos otherDoor(Hunter h) {
      BlockPos b = h.house();
      BlockPos usual = h.notes().usualDoor();
      return b == null ? null : Shelters.find(h.level(), b, h.w.position(), usual != null ? usual : usualDoor(h), 17, 6, false);
   }

   /** a voice or a noise from where it stands; which one depends on what this player fell for */
   private static void call(Hunter h) {
      ServerPlayer p = h.prey();
      if (p != null) {
         String what = Mimicry.call(h.w, p, h.at(), h.notes());
         if (what != null) {
            h.cue(what, h.w.position());
         }
      }
   }

   private static void crossing(Hunter h, String key) {
      GameSounds.play(h.level(), h.w, key, h.spot == null ? h.w.position() : h.spot);
   }

   static {
      // ------------------------------------------------------------------------------------------- not there, or hardly
      add("stay_away", CALM, SUSPICION).also(SILENCE).gives(GONE).worth(h -> 2.0).does(h -> seq(slip(220), pose("sit_watch", 200, 420, Hunter::sees), pose("sniff", 60, 160)));
      add("forage", CALM, SUSPICION).also(SILENCE).needs(ANIMALS).gives(GONE | UNEASY).worth(h -> 1.2).does(h -> seq(go("prowl", "crouch", 3.0, 260, x -> x.unseen(26.0, 44.0)), once(x -> x.w.startHunt(x.level(), 30.0))));
      add("follow_scent", CALM, ATTACK).also(SILENCE).gives(LOCATED | CLOSE).worth(h -> h.sure() < 0.6F ? 4.0 : -3.0).does(h -> seq(clip("sniff_ground"), once(x -> say(x, "sniff", 1.0F, 0.85F)), within(500, Status.DONE, step("trail", (x, a) -> {
         x.w.pose("prowl", "scent");
         if (x.sees()) {
            return Status.DONE;
         }

         if (a % 12 == 0 && !x.w.getNavigation().moveTo(x.at().x, x.at().y, x.at().z, x.w.pace("prowl")) && a > 60) {
            return Status.FAIL;
         }

         if (a % 70 == 69) {
            say(x, "sniff", 0.7F, 0.9F);
         }

         return x.dist() < 2.5 && x.how() != How.SCENT ? Status.FAIL : Status.RUN;
      }))));
      add("forest_hush", SUSPICION, FOLLOWED).also(SILENCE).gives(UNEASY).worth(h -> h.dist() > 24.0 ? 1.5 : -1.0).does(h -> seq(go("walk", "listen", 2.0, 260, x -> x.unseen(28.0, 44.0)), once(x -> {
         // everything with legs leaves before the sound comes
         for (Animal a : x.level().getEntitiesOfClass(Animal.class, x.w.getBoundingBox().inflate(34.0, 10.0, 34.0), y -> !y.isLeashed() && !y.isPassenger())) {
            Vec3 to = Senses.away(x.level(), a.position(), x.w.position(), 14.0);
            ((PathfinderMob)a).getNavigation().moveTo(to.x, to.y, to.z, 1.35);
         }
      }), pose("listen", 70, 100), clip("howl", x -> say(x, "howl", 4.5F, 0.92F)), slip(140)));
      add("snap_twigs", SUSPICION, FOLLOWED).gives(UNEASY).worth(h -> 1.4).does(h -> seq(go("prowl", "crouch", 2.0, 260, x -> x.unseen(14.0, 26.0)), step("twigs", (x, a) -> {
         x.w.pose("tiptoe", "freeze");
         if (a % 46 == 10) {
            Moves.at(x, x.w.position(), "branch", 1.3F, 0.95F);
         }

         return a > 130 ? Status.DONE : Status.RUN;
      }), slip(120)));
      add("remains", SUSPICION, FOLLOWED).also(SILENCE).needs(HOME | ANIMALS).gives(UNEASY).worth(h -> night(h) ? 1.3 : 0.2).does(h -> seq(once(x -> x.w.leaveRemains = x.home()), once(x -> x.w.startHunt(x.level(), 34.0, true))));
      add("claw_signature", SUSPICION, MANIPULATION).also(SILENCE).needs(HOME | INDOORS).gives(UNEASY | STUDIED).only(h -> Settings.clawMarks && Settings.houseVisits).worth(h -> h.prey() != null && h.prey().isSleeping() ? 4.0 : 0.6)
         .does(h -> seq(toOpening(Tactics::usualDoor), scratch(80), slip(160)));

      // ------------------------------------------------------------------------------------------- being looked at
      add("between_trees", WATCHED, FOLLOWED).also(SUSPICION).gives(STUDIED | UNEASY).worth(h -> h.dist() > 16.0 ? 2.2 : 0.4)
         .does(h -> seq(go("prowl", "crouch", 1.4, 300, x -> x.onShow(20.0, 34.0)), pose("freeze", 160, 420, x -> x.watchedFor() > 12), any(seq(check(Hunter::watched), pose("freeze", 26, 60), clip("head_tilt"), pose("stare", 30, 90)), once(x -> {
         })), slip(200)));
      add("behind_trunk", WATCHED, MANIPULATION).needs(TREES).gives(STUDIED | SHADOWED).worth(h -> 2.0).does(h -> seq(go("skulk", "hide", 1.2, 300, x -> x.trunk(15.0 + x.rnd().nextInt(8))), shy(22, pose(h.rnd().nextBoolean() ? "peek_l" : "peek_r", 220, 520))));
      add("antlers_only", WATCHED, MANIPULATION).also(SUSPICION).gives(STUDIED | UNEASY).worth(h -> 1.6).does(h -> seq(go("stalk", "crouch", 1.3, 300, x -> x.antlersOnly(12.0, 28.0)), clip("antlers_rise"), shy(40, pose("freeze", 140, 320)), slip(120)));
      add("head_tilt", WATCHED, FOLLOWED).gives(STUDIED).worth(h -> h.sees() ? 1.7 : -1.0).does(h -> seq(go("walk", "stare", 1.5, 220, x -> x.onShow(14.0, 24.0)), pose("stare", 60, 140, x -> x.watchedFor() > 20), once(x -> Moves.at(x, x.w.position().add(0.0, 3.0, 0.0), "crack", 1.0F, 0.8F)), clip("head_tilt"), pose("lock_on", 30, 70), slip(160)));
      add("house_vigil", WATCHED, MANIPULATION).also(SILENCE).needs(HOME | INDOORS).gives(STUDIED | HOME).worth(h -> 1.9).does(h -> seq(go("prowl", "crouch", 1.8, 360, x -> {
         BlockPos b = x.house();
         return b == null ? null : x.find(Vec3.atBottomCenterOf(b), 14.0, 24.0, 20, s -> true, s -> Senses.trunkNear(x.level(), BlockPos.containing(s), 3) != null ? 2.0 : 0.0);
      }), pose("sit_watch", 260, 600, x -> x.watchedFor() > 30), clip("sniff_air"), slip(120)));
      add("window_watch", WATCHED, AMBUSH).needs(HOME | INDOORS).gives(STUDIED | UNEASY | UNSEEN).only(h -> Settings.houseVisits).worth(h -> night(h) ? 2.6 : -2.0)
         .does(h -> seq(toOpening(Tactics::window), unless(x -> x.watchedFor() > 34, atOpening("window_watch", 260, 700, x -> {
            if (x.w.tickCount % 90 == 0) {
               say(x, "breath", 0.5F, 0.8F);
            }
         }), seq(clip("head_tilt"), slip(160))), slip(160)));

      // ------------------------------------------------------------------------------------------- being followed
      add("shadow", FOLLOWED, AMBUSH).needs(OUTDOORS | LOCATED).gives(SHADOWED | CLOSE | UNSEEN).worth(h -> 2.2).does(h -> within(700, Status.DONE, step("shadow", (x, a) -> {
         // moves while the back is turned, is a tree while it is not
         if (x.watched()) {
            x.w.getNavigation().stop();
            x.w.pose("freeze", "freeze");
            return x.watchedFor() > 70 ? Status.FAIL : Status.RUN;
         }

         x.w.pose("stalk", "freeze");
         if (a % 8 == 0) {
            Vec3 b = x.at().subtract(x.view().scale(11.0));
            if (x.dist() > 9.0) {
               x.w.getNavigation().moveTo(b.x, b.y, b.z, x.w.pace(x.dist() > 24.0 ? "run" : "stalk"));
            } else {
               x.w.getNavigation().stop();
            }
         }

         return x.sure() < 0.3F ? Status.FAIL : Status.RUN;
      })));
      add("footsteps", FOLLOWED, MANIPULATION).needs(OUTDOORS | LOCATED).gives(SHADOWED | UNEASY).worth(h -> h.vel().length() > 0.05 ? 2.6 : 0.2).does(h -> within(420, Status.DONE, step("footsteps", (x, a) -> {
         // one step too many, right behind: walks when the prey walks and stops a moment after it stops
         x.w.pose("tiptoe", "freeze");
         boolean walks = x.vel().length() > 0.06;
         if (walks && a % 9 == 4 && !x.watched()) {
            footstep(x, x.at().subtract(x.view().scale(4.5)), 0.75F);
         }

         if (!walks && x.mark == null && a > 60) {
            footstep(x, x.at().subtract(x.view().scale(3.6)), 0.8F);
            x.mark = BlockPos.containing(x.at());
         } else if (walks) {
            x.mark = null;
         }

         if (a % 14 == 0) {
            Vec3 b = x.at().subtract(x.view().scale(13.0));
            x.w.getNavigation().moveTo(b.x, b.y, b.z, x.w.pace("stalk"));
         }

         return x.watchedFor() > 40 ? Status.FAIL : Status.RUN;
      })));
      add("through_trees", FOLLOWED, AMBUSH).needs(OUTDOORS | TREES).gives(SHADOWED | UNSEEN).only(h -> Settings.climbing).worth(h -> 1.8).does(h -> seq(go("prowl", "hide", 1.6, 260, x -> x.trunk(12.0)), step("up", (x, a) -> {
         BlockPos t = Senses.trunkNear(x.level(), x.w.blockPosition(), 3);
         if (t == null || a > 260) {
            return a > 60 ? Status.DONE : Status.FAIL;
         }

         Vec3 high = Vec3.atBottomCenterOf(x.mark == null ? x.mark = t : x.mark).add(0.0, 7.0, 0.0);
         x.w.pose("prowl", "hide");
         return x.w.getY() < high.y - 0.2 && (x.w.climbTo(high, true) || a < 12) ? Status.RUN : Status.DONE;
      }), step("canopy", (x, a) -> {
         x.w.cling(true);
         x.w.pose("tree_hug", "tree_hug");
         if (a % 60 == 30) {
            Moves.at(x, x.at().add(x.rnd().nextGaussian() * 6.0, 6.0, x.rnd().nextGaussian() * 6.0), "branch", 1.0F, 0.9F);
         }

         return a > 200 || x.watchedFor() > 30 ? Status.DONE : Status.RUN;
      }), once(x -> x.w.cling(false)), slip(120)));
      add("reposition", FOLLOWED, ATTACK).gives(UNSEEN | SHADOWED).worth(h -> h.watched() ? 3.0 : 0.3).does(h -> seq(go("backstep", "stare", 1.0, 34, x -> x.w.position().add(x.w.position().subtract(x.at()).normalize().scale(2.0))), go("run", "crouch", 2.0, 240, x -> x.behind(12.0, 22.0))));
      add("retreat_feint", FOLLOWED, ATTACK).needs(LOCATED).gives(SHADOWED | UNSEEN | CURIOUS).worth(h -> h.sees() ? 2.0 : -1.0).does(h -> seq(go("walk", "stare", 1.5, 200, x -> x.onShow(11.0, 18.0)), pose("stare", 40, 110, Hunter::watched), clip("leap_back"), go("run", "crouch", 3.0, 200, x -> Senses.away(x.level(), x.w.position(), x.at(), 26.0)), pose("listen", 60, 120), go("skulk", "crouch", 2.0, 400, x -> x.behind(8.0, 14.0))));

      // ------------------------------------------------------------------------------------------- playing with it
      add("call_out", MANIPULATION, ATTACK).also(FOLLOWED).needs(LOCATED).gives(CURIOUS | OUTDOORS).clears(INDOORS).only(h -> h.dist() > 9.0).worth(h -> 1.8 + 2.0 * h.notes().curiosity("voice"))
         .does(h -> seq(go("skulk", "hide", 1.6, 280, x -> x.unseen(15.0, 28.0)), pose("mimic", 24, 40), once(Tactics::call), pose("bait", 130, 170, x -> x.cameCloser(7.0)), any(seq(check(x -> x.cameCloser(3.0)), once(x -> x.score(0.8F)), any(seq(check(Hunter::mayStrike), check(x -> x.dist() < 12.0), strike()), slip(140))), seq(once(Tactics::call), pose("bait_wave", 110, 150, x -> x.cameCloser(6.0)), check(x -> x.cameCloser(3.0))))));
      add("weeping", MANIPULATION, ATTACK).needs(LOCATED | OUTDOORS).gives(CURIOUS | CLOSE).only(h -> Settings.voiceMimic && Memory.human()).worth(h -> 1.2 + 1.6 * h.notes().curiosity("help"))
         .does(h -> seq(go("skulk", "crouch", 1.6, 280, x -> x.onShow(13.0, 24.0)), step("weep", (x, a) -> {
            // a figure on its knees with its back to you
            x.w.pose("kneel_weep", "kneel_weep");
            face(x, x.w.position().scale(2.0).subtract(x.at()), 20.0F);
            if (a % 95 == 12) {
               x.w.speak(a > 100 ? "voice.en.hurt." : "voice.en.help.", 2.4F, 0.97F);
               x.cue("help", x.w.position());
            }

            if (x.dist() < 6.5) {
               return Status.DONE;
            }

            return a > 420 ? Status.FAIL : Status.RUN;
         }), once(x -> {
            x.score(1.0F);
            Moves.at(x, x.w.position().add(0.0, 2.4, 0.0), "crack", 1.4F, 0.7F);
         }), clip("look_back"), any(seq(check(Hunter::mayStrike), strike()), seq(clip("jaw_unhinge", x -> say(x, "throat", 1.4F, 0.8F)), slip(200)))));
      add("false_wound", MANIPULATION, ATTACK).needs(LOCATED | OUTDOORS).gives(CURIOUS | CLOSE).worth(h -> h.notes().melee > 0.3F ? 2.4 : 1.0).does(h -> seq(go("limp", "kneel_wound", 1.5, 200, x -> x.onShow(12.0, 20.0)), pose("kneel_wound", 40, 80, Hunter::watched), once(x -> say(x, "hurt", 1.2F, 0.8F)), step("limp", (x, a) -> {
         x.w.pose("limp", "kneel_wound");
         if (a % 60 == 0) {
            Vec3 to = Senses.away(x.level(), x.w.position(), x.at(), 12.0);
            x.w.getNavigation().moveTo(to.x, to.y, to.z, x.w.pace("limp"));
         }

         if (a % 24 == 0) {
            Gore.stain(x.level(), x.w.getX(), x.w.getY(), x.w.getZ());
         }

         if (a > 60 && x.dist() < 6.0) {
            x.score(1.0F);
            return Status.DONE;
         }

         return a > 360 ? Status.FAIL : Status.RUN;
      }), pose("kneel_wound", 16, 30), strike()));
      add("diversion", MANIPULATION, ATTACK).needs(HOME | INDOORS).gives(CURIOUS | UNSEEN).only(h -> Settings.houseVisits && Settings.gameSounds).worth(h -> 2.0).does(h -> seq(go("prowl", "crouch", 2.4, 360, x -> {
         BlockPos d = usualDoor(x);
         if (d == null) {
            return null;
         }

         Vec3 out = Shelters.outward(x.level(), d, x.at());
         Vec3 s = Vec3.atBottomCenterOf(d).add(out.scale(3.0));
         return new Vec3(s.x, Senses.ground(x.level(), s.x, s.z).getY(), s.z);
      }), once(x -> {
         BlockPos d = usualDoor(x);
         if (d != null) {
            Moves.at(x, Vec3.atCenterOf(d), "knuckle", 1.4F, 0.9F);
            x.cue("knock", Vec3.atCenterOf(d));
         }
      }), go("run", "crouch", 3.0, 240, x -> {
         BlockPos d = otherDoor(x);
         return d == null ? x.unseen(8.0, 14.0) : Vec3.atBottomCenterOf(d).add(Shelters.outward(x.level(), d, x.at()).scale(2.5));
      }), any(seq(check(x -> x.mayStrike() && otherDoor(x) != null), once(x -> x.w.startDoor(otherDoor(x)))), pose("door_listen", 60, 110))));
      add("window_tap", MANIPULATION, ATTACK).needs(HOME | INDOORS).gives(CURIOUS | UNEASY).only(h -> Settings.houseVisits).worth(h -> night(h) ? 2.8 : -2.0).does(h -> seq(toOpening(Tactics::window), atOpening("window_watch", 40, 90, x -> {
      }), once(x -> x.cue("tap", Vec3.atCenterOf(x.mark))), tap(), atOpening("window_watch", 50, 90, x -> {
      }), tap(), any(seq(check(x -> x.mayStrike() && Settings.breakGlass && x.cameCloser(2.0)), smash()), slip(180))));
      add("door_breath", MANIPULATION, AMBUSH).needs(HOME | INDOORS).gives(CURIOUS | UNEASY).only(h -> Settings.houseVisits).worth(h -> night(h) ? 2.4 : -2.0).does(h -> seq(toOpening(Tactics::usualDoor), atOpening("door_listen", 220, 460, x -> {
         if (x.w.tickCount % 54 == 0) {
            say(x, "breath", 0.95F, 0.72F);
         }
      }), any(seq(check(x -> x.rnd().nextInt(3) == 0), scratch(60)), once(x -> {
      })), slip(180)));
      add("roof_steps", MANIPULATION, ATTACK).needs(HOME | INDOORS).gives(CURIOUS | UNEASY | UNSEEN).only(h -> Settings.climbing && Settings.houseVisits).worth(h -> night(h) ? 2.7 : -1.0).does(h -> seq(roof(), pacing(7), pose("roof_edge", 80, 220), any(seq(check(x -> x.mayStrike() && (x.facts() & OUTDOORS) != 0 && x.dist() < 9.0), strike()), once(x -> {
      }))));
      add("whisper", MANIPULATION, AMBUSH).needs(INDOORS | HOME).gives(UNEASY | CURIOUS).only(h -> Settings.voiceMimic).worth(h -> h.prey() != null && h.prey().isSleeping() ? 3.5 : 1.0).does(h -> seq(toOpening(Tactics::window), once(x -> x.w.playAction("whisper")), once(x -> x.w.speakOwn(x.rnd().nextBoolean() ? "sleep_sometime" : (x.notes().nights > 1 ? "yesterday" : "hear_you"), 1.1F)), atOpening("window_watch", 70, 130, x -> {
      }), slip(160)));
      add("animal_decoy", MANIPULATION, ATTACK).also(FOLLOWED).needs(LOCATED | OUTDOORS).gives(CURIOUS | CLOSE).only(h -> Settings.decoys).worth(h -> h.present() != null ? 2.3 : -4.0).does(h -> step("bait", (x, a) -> {
         ServerPlayer p = x.present();
         if (p != null && a % 8 == 0 && x.w.setBait(x.level(), p, false)) {
            return Status.DONE;
         }

         // no good place for it yet: look at a few others before giving the idea up
         if (p == null || a > 40) {
            x.score(-0.1F);
            return Status.FAIL;
         }

         return Status.RUN;
      }));
      add("echo", MANIPULATION, ATTACK).needs(LOCATED).gives(CURIOUS).only(h -> Settings.echoes).worth(h -> 1.6 + h.notes().curiosity("sound")).does(h -> seq(go("skulk", "crouch", 1.8, 260, x -> x.unseen(9.0, 17.0)), once(x -> {
         List<Echoes.Beat> tape = Echoes.select(x.level(), x.w, x.at());
         if (!tape.isEmpty()) {
            x.w.replay(tape, x.w.position().add(0.0, 1.0, 0.0));
            x.cue("sound", x.w.position());
         }
      }), clip("ventriloquy"), pose("crouch", 70, 110, x -> x.cameCloser(4.0)), check(x -> x.cameCloser(2.0))));
      add("household", MANIPULATION, ATTACK).also(FOLLOWED).needs(LOCATED).gives(CURIOUS).only(h -> Settings.gameSounds).worth(h -> 1.9).does(h -> seq(go("skulk", "crouch", 1.8, 260, x -> x.unseen(10.0, 20.0)), once(x -> {
         // the sound of somebody digging, a chest, a door, an animal, a zombie: whatever fits the place
         String k = GameSounds.fitting(x.level(), x.w, x.at(), x.notes());
         x.spot = x.w.position();
         crossing(x, k);
         x.cue("game:" + k, x.w.position());
      }), pose("listen", 110, 160, x -> x.cameCloser(5.0)), check(x -> x.cameCloser(2.0))));
      add("snuff_lights", MANIPULATION, ATTACK).also(FOLLOWED).gives(DARK | UNEASY).only(h -> Settings.douse).worth(h -> (h.facts() & DARK) == 0 ? 3.0 : -3.0).does(h -> seq(go("tiptoe", "crouch", 2.0, 500, x -> x.unseen(6.0, 13.0)), step("snuff", (x, a) -> a == 0 && !x.w.snuff(x.level()) ? Status.FAIL : (a > 30 ? Status.DONE : Status.RUN)), slip(100)));
      add("empty_house", FOLLOWED, AMBUSH).needs(OUTDOORS | HOME).gives(UNEASY | CURIOUS).only(h -> Settings.houseVisits && h.home() != null).worth(h -> h.home() != null && h.at().distanceTo(h.home()) > 22.0 ? 2.0 : -3.0).does(h -> once(x -> {
         BlockPos d = x.notes().usualDoor() != null ? x.notes().usualDoor() : Shelters.find(x.level(), x.notes().home, x.w.position(), null, 14, 5, false);
         if (d != null) {
            x.w.startDoor(d);
            x.w.scout();
         }
      }));
      add("livestock", MANIPULATION, ATTACK).needs(ANIMALS | HOME).gives(CURIOUS | OUTDOORS).clears(INDOORS).only(h -> Settings.baitAnimals).worth(h -> h.home() != null ? 1.9 : -2.0).does(h -> seq(once(x -> x.w.leaveRemains = null), step("maul", (x, a) -> {
         if (a == 0 && !x.w.startHunt(x.level(), 34.0, true)) {
            return Status.FAIL;
         }

         return Status.DONE;
      })));
      add("split_group", MANIPULATION, ATTACK).needs(GROUP | LOCATED).gives(ALONE | CURIOUS).clears(GROUP).only(h -> Settings.voiceMimic).worth(h -> 3.2).does(h -> seq(go("skulk", "hide", 1.8, 320, x -> {
         // on the far side of the others, so that whoever goes, goes alone
         ServerPlayer p = x.prey();
         List<ServerPlayer> all = Senses.playersNear(x.level(), x.at(), 20.0);
         Vec3 mid = all.stream().filter(o -> o != p).map(ServerPlayer::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / Math.max(1, all.size() - 1));
         Vec3 dir = x.at().subtract(mid).multiply(1.0, 0.0, 1.0);
         Vec3 to = x.at().add((dir.lengthSqr() < 0.1 ? x.view() : dir.normalize()).scale(20.0));
         return x.find(to, 0.0, 7.0, 16, s -> !x.visibleAt(s, 2.4), s -> 0.0);
      }), once(Tactics::call), pose("bait", 140, 200, x -> x.cameCloser(8.0)), check(x -> x.cameCloser(4.0))));

      // ------------------------------------------------------------------------------------------- the kill
      add("silent_approach", AMBUSH, ATTACK).needs(OUTDOORS | LOCATED | UNSEEN).gives(STRUCK).worth(h -> h.vel().length() < 0.05 ? 3.0 : 1.4).does(h -> unless(x -> x.watchedFor() > 14, seq(go("stalk", "freeze", 7.0, 500, x -> x.behind(6.0, 9.0)), step("creep", (x, a) -> {
         x.w.pose("tiptoe", "freeze");
         if (a % 6 == 0) {
            x.w.getNavigation().moveTo(x.at().x, x.at().y, x.at().z, x.w.pace("tiptoe") * 1.35);
         }

         return x.dist() < 4.6 && x.sees() ? Status.DONE : (a > 420 ? Status.FAIL : Status.RUN);
      }), strike()), any(seq(check(x -> x.dist() < 9.0), clip("roar_ground", x -> {
         say(x, "roar", 2.4F, 0.92F);
         x.w.tell(2, null);
      }), strike()), seq(pose("freeze", 30, 60), slip(140)))));
      add("cut_off", AMBUSH, ATTACK).needs(OUTDOORS | LOCATED).gives(STRUCK).worth(h -> h.vel().length() > 0.08 ? 3.4 : (h.notes().likelyEscape() == Dossier.TO_HOME ? 1.8 : -1.0)).does(h -> seq(go("run", "crouch", 2.0, 260, x -> x.ahead(5.0)), pose("hide", 60, 200, x -> x.dist() < 7.0 && x.sees()), check(x -> x.dist() < 13.0), strike()));
      add("flank", AMBUSH, ATTACK).needs(OUTDOORS | LOCATED).gives(STRUCK).worth(h -> 1.6).does(h -> seq(go("run", "crouch", 2.0, 260, x -> {
         Vec3 v = x.view();
         int s = x.notes().side == 0 ? 1 : -x.notes().side;
         x.notes().side = s;
         Vec3 c = x.at().add(-v.z * 9.0 * s, 0.0, v.x * 9.0 * s);
         return x.find(c, 0.0, 5.0, 16, y -> !x.visibleAt(y, 2.4), y -> 0.0);
      }), once(x -> Moves.at(x, x.at().add(x.w.position().subtract(x.at()).normalize().scale(-7.0)), "branch", 1.1F, 0.85F)), pose("crouch", 24, 60), strike()));
      add("home_ambush", AMBUSH, ATTACK).also(MANIPULATION).needs(OUTDOORS | HOME).gives(STRUCK | CURIOUS).worth(h -> h.home() == null ? -5.0 : 1.0 + 3.0 * h.notes().expects(Dossier.RETURN, h.level().getDayTime()) + (h.at().distanceTo(h.home()) > 18.0 ? 1.0 : -2.0)).does(h -> seq(go("prowl", "crouch", 2.0, 500, x -> {
         BlockPos d = x.notes().usualDoor();
         Vec3 c = d != null ? Vec3.atBottomCenterOf(d) : x.home();
         return x.find(c, 5.0, 11.0, 24, s -> Senses.light(x.level(), BlockPos.containing(s)) < 8, s -> x.visibleAt(s, 2.4) ? 0.0 : 2.0);
      }), pose("hide", 400, 900, x -> x.sees() && x.dist() < 9.0), check(x -> x.dist() < 14.0), any(seq(check(Hunter::mayStrike), once(x -> x.w.taunt("followed_home")), strike()), seq(clip("ear_turn"), slip(100)))));
      add("mine_ambush", AMBUSH, ATTACK).needs(MINING).gives(STRUCK).worth(h -> h.notes().mine == null ? -5.0 : 3.0).does(h -> seq(go("prowl", "crouch", 2.0, 500, x -> x.notes().mine == null ? null : x.find(Vec3.atBottomCenterOf(x.notes().mine), 4.0, 9.0, 20, s -> true, s -> 0.0)), pose("hide", 500, 1200, x -> x.sees() && x.dist() < 8.0), check(x -> x.dist() < 13.0), strike()));
      add("tree_drop", AMBUSH, ATTACK).needs(OUTDOORS | TREES).gives(STRUCK).only(h -> Settings.climbing).worth(h -> 2.2).does(h -> seq(go("prowl", "hide", 1.8, 260, x -> {
         Vec3 a = x.ahead(6.0);
         BlockPos t = a == null ? null : Senses.trunkNear(x.level(), BlockPos.containing(a), 5);
         return t == null ? x.trunk(8.0) : x.find(Vec3.atBottomCenterOf(t), 1.0, 1.9, 8, s -> true, s -> 0.0);
      }), step("up", (x, a) -> {
         BlockPos t = Senses.trunkNear(x.level(), x.w.blockPosition(), 3);
         if (t == null || a > 200) {
            return a > 40 ? Status.DONE : Status.FAIL;
         }

         x.w.pose("prowl", "hide");
         Vec3 high = Vec3.atBottomCenterOf(x.mark == null ? x.mark = t : x.mark).add(0.0, 5.5, 0.0);
         return x.w.getY() < high.y - 0.2 && (x.w.climbTo(high, true) || a < 12) ? Status.RUN : Status.DONE;
      }), step("wait", (x, a) -> {
         x.w.cling(true);
         x.w.pose("tree_hug", "tree_hug");
         if (x.sees() && x.at().subtract(x.w.position()).horizontalDistance() < 5.5) {
            x.w.cling(false);
            return Status.DONE;
         }

         if (a > 460) {
            x.w.cling(false);
            return Status.FAIL;
         }

         return Status.RUN;
      }), once(x -> {
         Vec3 to = x.at().subtract(x.w.position()).multiply(1.0, 0.0, 1.0);
         x.w.playAction("leap_long");
         x.w.setDeltaMovement(to.scale(0.13).add(0.0, 0.18, 0.0));
         x.w.hasImpulse = true;
      }), step("fall", (x, a) -> a > 3 && x.w.onGround() || a > 40 ? Status.DONE : Status.RUN), strike()));
      add("bluff", AMBUSH, ATTACK).also(MANIPULATION).needs(LOCATED).gives(UNSEEN | CLOSE | CURIOUS).worth(h -> h.sees() && h.dist() < 16.0 ? 2.0 : -2.0).does(h -> seq(go("march", "stare", 6.0, 200, Hunter::at), clip("feint", x -> say(x, "roar", 1.6F, 1.1F)), any(seq(check(x -> !x.watched() && x.mayStrike()), strike()), go("run", "crouch", 2.0, 220, x -> x.behind(10.0, 18.0)))));
      add("back_entry", AMBUSH, ATTACK).needs(HOME | INDOORS).gives(STRUCK).only(h -> Settings.houseVisits).worth(h -> 2.4 + (h.notes().fire > 0.5F ? -1.0 : 0.0)).does(h -> once(x -> {
         BlockPos d = otherDoor(x);
         if (d == null) {
            d = usualDoor(x);
         }

         if (d != null) {
            x.w.startDoor(d);
         }
      }));
      add("window_entry", AMBUSH, ATTACK).needs(HOME | INDOORS).gives(STRUCK).only(h -> Settings.houseVisits && Settings.breakGlass).worth(h -> h.notes().trust("back_entry") < 0.0F ? 3.0 : 1.4).does(h -> seq(toOpening(Tactics::window), atOpening("window_watch", 50, 120, x -> {
      }), smash()));
      add("rush", ATTACK, ATTACK).needs(LOCATED).gives(STRUCK).brave().only(h -> h.dist() < 40.0 && (h.facts() & INDOORS) == 0).worth(h -> h.notes().trust("rush") > 0.2F ? 2.0 : 1.0).does(h -> seq(clip("burst"), once(x -> {
         ServerPlayer p = x.prey();
         if (p != null) {
            x.w.startChase(p, x.dist() > 14.0);
         }
      })));
   }

   /** through the glass, if there is room to follow the hand */
   private static Tree<Hunter> smash() {
      return seq(clip("glass_break", x -> x.w.breakGlass(x.level(), x.mark)), step("in", (x, a) -> {
         if (Shelters.gap(x.level(), x.mark)) {
            x.w.startWindow(x.mark);
            return Status.RUN;
         }

         ServerPlayer p = x.present();
         if (p != null && x.dist() < 5.0) {
            x.w.reachIn(p);
            return a > 30 ? Status.DONE : Status.RUN;
         }

         return a > 20 ? Status.DONE : Status.RUN;
      }), slip(120));
   }
}
