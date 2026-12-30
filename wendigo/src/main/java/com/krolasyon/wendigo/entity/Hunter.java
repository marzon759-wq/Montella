package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Shelters;
import com.krolasyon.wendigo.mind.Archive;
import com.krolasyon.wendigo.mind.Dossier;
import com.krolasyon.wendigo.mind.Phase;
import com.krolasyon.wendigo.mind.Traces;
import com.krolasyon.wendigo.mind.Tree;
import com.krolasyon.wendigo.mind.Tree.Status;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/**
 * The mind of one Wendigo. It decides from a belief about where its prey is, never from the prey's real position:
 * the belief comes from sight, hearing, scent, and guesses out of the dossier, and it fades.
 */
public final class Hunter {
   // facts the planner reasons with
   public static final int HOME = 1;
   public static final int INDOORS = 1 << 1;
   public static final int OUTDOORS = 1 << 2;
   public static final int ALONE = 1 << 3;
   public static final int DARK = 1 << 4;
   public static final int UNSEEN = 1 << 5;
   public static final int CLOSE = 1 << 6;
   public static final int CURIOUS = 1 << 7;
   public static final int UNEASY = 1 << 8;
   public static final int STRUCK = 1 << 9;
   public static final int STUDIED = 1 << 10;
   public static final int SHADOWED = 1 << 11;
   public static final int TREES = 1 << 12;
   public static final int GROUP = 1 << 13;
   public static final int ANIMALS = 1 << 14;
   public static final int MINING = 1 << 15;
   public static final int GONE = 1 << 16;
   public static final int LOCATED = 1 << 17;

   public enum How {
      SIGHT,
      SOUND,
      SCENT,
      GUESS
   }

   final WendigoEntity w;
   private UUID id;
   private Dossier notes;
   private Vec3 at = Vec3.ZERO;
   private Vec3 vel = Vec3.ZERO;
   private double floor;
   private float sure;
   private How how = How.GUESS;
   private boolean sees;
   private boolean watched;
   private int watchedFor;
   private int unwatchedFor;
   private long sniffed;
   private long heardUntil;
   private Vec3 lastSample;
   private boolean wasIn;
   private int seenSince;

   Tactic tactic;
   /** when a plan last found no way to where it wanted to be */
   int stuckAt = -999;

   boolean blocked() {
      return this.w.tickCount - this.stuckAt < 60;
   }

   private Tree<Hunter> plan;
   private final Deque<Tactic> route = new ArrayDeque<>();
   private Status ended;
   private int planAge;
   private int rest = 60;
   private float score;
   private int struckAtStart;
   private int hurtAtStart;
   int hurts;
   private final Deque<String> recent = new ArrayDeque<>();
   private String cueKey;
   private Vec3 cueAt;
   private double cueDist;
   private int cueT;
   /** scratch for the running tactic */
   Vec3 spot;
   BlockPos mark;

   Hunter(WendigoEntity w) {
      this.w = w;
   }

   // ------------------------------------------------------------------------------------------------ belief
   ServerLevel level() {
      return (ServerLevel)this.w.level();
   }

   RandomSource rnd() {
      return this.w.getRandom();
   }

   public Dossier notes() {
      return this.notes;
   }

   public Vec3 at() {
      return this.at;
   }

   Vec3 eye() {
      return this.at.add(0.0, 1.62, 0.0);
   }

   Vec3 vel() {
      return this.vel;
   }

   public float sure() {
      return this.sure;
   }

   How how() {
      return this.how;
   }

   public boolean sees() {
      return this.sees;
   }

   /** the prey is looking at it, and it knows, because it sees the prey's face */
   boolean watched() {
      return this.watched;
   }

   int watchedFor() {
      return this.watchedFor;
   }

   int unwatchedFor() {
      return this.unwatchedFor;
   }

   double dist() {
      return this.w.position().distanceTo(this.at);
   }

   ServerPlayer prey() {
      return this.w.target(this.level());
   }

   /** for code that has to act on the player itself: only what is in reach of its senses right now */
   ServerPlayer present() {
      ServerPlayer p = this.prey();
      return p != null && this.sees ? p : null;
   }

   public Phase phase() {
      return this.notes == null ? Phase.CALM : this.notes.phase;
   }

   void meet(ServerPlayer p) {
      if (!p.getUUID().equals(this.id)) {
         this.drop();
         this.id = p.getUUID();
         this.notes = Settings.learning ? Archive.of(p.server).about(this.id) : new Dossier();
         this.w.traps().about(this.notes);
         // it only knows that somebody is out there, roughly where
         double err = Math.min(14.0, this.w.distanceTo(p) * 0.3);
         this.at = p.position().add(this.rnd().nextGaussian() * err, 0.0, this.rnd().nextGaussian() * err);
         this.sure = 0.45F;
         this.how = How.SCENT;
         this.vel = Vec3.ZERO;
         this.sees = this.watched = false;
         this.watchedFor = this.unwatchedFor = 0;
         this.lastSample = null;
         this.heardUntil = Traces.latest();
         this.sniffed = this.level().getGameTime() - 1200L;
      }
   }

   void drop() {
      this.abandon();
      this.id = null;
      this.notes = null;
      this.w.traps().about(null);
   }

   private boolean sight(ServerPlayer p) {
      double d = this.w.distanceTo(p);
      double reach = p.isInvisible() ? 5.0 : 58.0;
      if (p.isShiftKeyDown()) {
         reach *= 0.55;
      }

      if (d > reach) {
         return false;
      }

      if (d > 5.0) {
         Vec3 look = Vec3.directionFromRotation(0.0F, this.w.getYHeadRot());
         Vec3 to = p.position().subtract(this.w.position()).multiply(1.0, 0.0, 1.0).normalize();
         if (look.dot(to) < -0.18) {
            return false;
         }
      }

      return this.w.hasLineOfSight(p);
   }

   /** every tick, whatever it is doing */
   void sense(ServerPlayer p) {
      this.meet(p);
      Traces.attend();
      ServerLevel l = this.level();
      long now = l.getGameTime();
      if (this.w.tickCount % 2 == 0) {
         this.sees = this.sight(p);
      }

      if (this.sees) {
         Vec3 move = this.lastSample == null ? Vec3.ZERO : p.position().subtract(this.lastSample).multiply(1.0, 0.0, 1.0);
         this.lastSample = p.position();
         if (move.lengthSqr() < 1.0) {
            this.vel = this.vel.scale(0.85).add(move.scale(0.15));
         }

         this.at = p.position();
         this.sure = 1.0F;
         this.how = How.SIGHT;
         this.seenSince = 0;
         this.sniffed = now;
         this.watched = Senses.seenBy(p, this.w);
         this.study(l, p);
      } else {
         this.seenSince++;
         this.watched = false;
         this.lastSample = null;
         if (this.seenSince < 50) {
            this.at = this.at.add(this.vel);
         }

         this.sure *= this.sure > 0.35F ? 0.9975F : 0.9992F;
         this.listen(l);
         if (this.w.tickCount % 10 == 0) {
            this.smell(l, now);
            if (this.sure < 0.22F) {
               this.guess(l);
            }

            if (this.w.distanceTo(p) < 3.6F && !p.isShiftKeyDown()) {
               // that close it hears the heart
               this.at = p.position();
               this.sure = 0.95F;
               this.how = How.SOUND;
            }
         }
      }

      this.watchedFor = this.watched ? this.watchedFor + 1 : 0;
      this.unwatchedFor = this.watched ? 0 : this.unwatchedFor + 1;
      this.cueCheck();
      if (this.w.tickCount % 20 == 0) {
         this.floor = this.at.y;
      }

      this.pace(l, p);
   }

   private void listen(ServerLevel l) {
      for (Traces.Noise n : Traces.heard(l, this.w.getEyePosition(), this.heardUntil)) {
         boolean mine = this.id.equals(n.by());
         if (n.by() != null && !mine) {
            continue;
         }

         double d = n.at().distanceTo(this.w.position());
         if (d > n.range() * 0.55 && !Senses.clear(l, this.w.getEyePosition(), n.at().add(0.0, 0.8, 0.0), this.w)) {
            continue;
         }

         if (n.by() == null && (this.sure > 0.4F || n.at().distanceToSqr(this.at) > 400.0)) {
            continue;
         }

         double err = d * 0.1;
         this.at = n.at().add(this.rnd().nextGaussian() * err, 0.0, this.rnd().nextGaussian() * err);
         this.vel = this.vel.scale(0.4);
         this.sure = Math.max(this.sure, mine ? 0.82F : 0.5F);
         this.how = How.SOUND;
         this.overheard(l, n);
      }

      this.heardUntil = Traces.latest();
   }

   /** what a noise teaches */
   private void overheard(ServerLevel l, Traces.Noise n) {
      long t = l.getDayTime();
      BlockPos p = BlockPos.containing(n.at());
      switch (n.what()) {
         case "break", "place" -> {
            boolean deep = Senses.ground(l, p.getX(), p.getZ()).getY() - p.getY() > 7;
            this.notes.habit(deep ? Dossier.MINE : Dossier.WORK, t, 0.2F);
         }
         case "door" -> {
            for (BlockPos q : new BlockPos[]{p, p.below()}) {
               if (Shelters.wood(l.getBlockState(q))) {
                  this.notes.usedDoor(q);
                  this.notes.dwelling(q, 0.05F);
                  break;
               }
            }
         }
         case "hunt" -> this.notes.habit(Dossier.HUNT, t, 0.5F);
         default -> {
         }
      }
   }

   private void smell(ServerLevel l, long now) {
      Traces.Crumb c = Traces.smell(this.id, this.w.position(), this.sniffed, now);
      if (c != null) {
         this.sniffed = c.time();
         float fresh = 1.0F - (float)(now - c.time()) / 2400.0F;
         float s = 0.35F + 0.45F * fresh;
         if (this.sure < s + 0.1F) {
            this.at = c.at();
            this.vel = Vec3.ZERO;
            this.sure = s;
            this.how = How.SCENT;
         }
      }
   }

   /** nothing seen, heard or smelled: go by what it knows of this player */
   private void guess(ServerLevel l) {
      long t = l.getDayTime();
      Vec3 g = null;
      if (this.notes.mine != null && this.notes.expects(Dossier.MINE, t) > 0.5F && this.rnd().nextInt(3) == 0) {
         g = Vec3.atBottomCenterOf(this.notes.mine);
      } else if (this.notes.home != null && this.notes.homeSure > 0.15F && (Senses.night(l) || this.rnd().nextBoolean())) {
         g = Vec3.atBottomCenterOf(this.notes.home);
      } else {
         Vec3 b = this.notes.busiest(this.w.position(), 8.0, 90.0);
         if (b != null) {
            g = new Vec3(b.x, this.w.getY(), b.z);
         }
      }

      if (g != null && l.isLoaded(BlockPos.containing(g)) && g.distanceTo(this.w.position()) < 120.0) {
         this.at = g;
         this.sure = 0.3F;
         this.how = How.GUESS;
      }
   }

   /** watching teaches it habits */
   private void study(ServerLevel l, ServerPlayer p) {
      if ((this.w.tickCount + this.w.getId()) % 20 != 0) {
         return;
      }

      long t = l.getDayTime();
      BlockPos b = p.blockPosition();
      this.notes.passed(p.position());
      this.notes.lastContact = l.getGameTime();
      boolean in = Senses.indoors(l, b);
      int roof = Senses.ground(l, b.getX(), b.getZ()).getY() - b.getY();
      if (p.isSleeping()) {
         this.notes.dwelling(b, 0.4F);
         this.notes.habit(Dossier.SLEEP, t, 1.0F);
      } else if (in && roof < 9) {
         this.notes.dwelling(b, 0.02F);
      }

      if (in && !this.wasIn) {
         if (roof >= 7) {
            this.notes.wentUnder(b);
            this.notes.habit(Dossier.MINE, t, 0.6F);
         } else {
            this.notes.habit(Dossier.RETURN, t, 1.0F);
         }
      }

      this.wasIn = in;
      int near = 0;

      for (ServerPlayer o : Senses.playersNear(l, p.position(), 14.0)) {
         near += o == p ? 0 : 1;
      }

      this.notes.alone = Mth.lerp(0.03F, this.notes.alone, near == 0 ? 1.0F : 0.0F);
   }

   // ------------------------------------------------------------------------------------------------ dread director
   private void pace(ServerLevel l, ServerPlayer p) {
      Dossier n = this.notes;
      n.phaseTicks++;
      long day = l.getDayTime() / 24000L;
      if (n.lastNight != day && Senses.night(l)) {
         n.lastNight = day;
         n.nights++;
      }

      boolean dark = Senses.light(l, BlockPos.containing(this.at)) < 8;
      n.tension = Mth.clamp(n.tension + (n.phase == Phase.SILENCE || n.phase == Phase.CALM ? -2.0E-4F : (this.watched ? 6.0E-4F : 1.2E-4F) * (dark ? 1.4F : 0.7F)), 0.0F, 1.0F);
      if (this.w.tickCount % 20 != 0) {
         return;
      }

      if (!Settings.dreadPhases) {
         if (n.phase != Phase.SILENCE && n.phase.ordinal() < Phase.MANIPULATION.ordinal()) {
            this.enter(Phase.MANIPULATION);
         }
      }

      if (n.phase == Phase.ATTACK && this.w.busyHunting()) {
         return;
      }

      // somebody who keeps coming back alive is hurried along; somebody new gets the long version
      double hurry = 1.0 + Math.min(1.2, n.nights * 0.15) + (this.w.aggression() > 1.0F ? 0.6 : 0.0);
      if (n.phaseTicks * hurry > n.phase.stay && this.rnd().nextInt(12) == 0) {
         switch (n.phase) {
            case ATTACK -> this.enter(Phase.SILENCE);
            // sometimes it goes without ever attacking; sometimes it comes back when that seemed over
            case AMBUSH -> this.enter(this.rnd().nextInt(5) == 0 ? Phase.SILENCE : Phase.ATTACK);
            case SILENCE -> this.enter(this.rnd().nextInt(4) == 0 ? Phase.AMBUSH : (this.rnd().nextBoolean() ? Phase.WATCHED : Phase.FOLLOWED));
            case MANIPULATION -> this.enter(n.nights < 2 && Settings.dreadPhases && this.rnd().nextInt(3) == 0 ? Phase.SILENCE : Phase.AMBUSH);
            default -> this.enter(n.phase.next());
         }
      }
   }

   public void enter(Phase ph) {
      if (this.notes != null && this.notes.phase != ph) {
         this.notes.phase = ph;
         this.notes.phaseTicks = 0;
         this.route.clear();
         if (ph == Phase.SILENCE) {
            this.notes.tension *= 0.4F;
         }
      }
   }

   /** may it start a fight on its own now? */
   boolean mayStrike() {
      return this.notes != null && (this.notes.phase == Phase.AMBUSH || this.notes.phase == Phase.ATTACK);
   }

   // ------------------------------------------------------------------------------------------------ cause and effect of sounds
   /** remember that it made this sound there, and see what the prey does about it */
   void cue(String key, Vec3 at) {
      this.cueKey = key;
      this.cueAt = at;
      this.cueDist = this.at.distanceTo(at);
      this.cueT = 130;
   }

   private void cueCheck() {
      if (this.cueT > 0 && --this.cueT == 0 && this.cueKey != null && this.notes != null) {
         if (this.sure > 0.5F) {
            double d = this.at.distanceTo(this.cueAt);
            this.notes.sound(this.cueKey, d < this.cueDist - 3.0 ? 1 : (d > this.cueDist + 5.0 ? -1 : 0));
         }

         this.cueKey = null;
      }
   }

   boolean cameCloser(double by) {
      return this.cueAt != null && this.sure > 0.4F && this.at.distanceTo(this.cueAt) < this.cueDist - by;
   }

   // ------------------------------------------------------------------------------------------------ planning
   public int facts() {
      ServerLevel l = this.level();
      int f = 0;
      BlockPos b = BlockPos.containing(this.at);
      boolean loaded = l.isLoaded(b);
      boolean in = loaded && Senses.indoors(l, b.above());
      f |= in ? INDOORS : OUTDOORS;
      if (this.notes.home != null && this.notes.homeSure > 0.25F || in && loaded && Shelters.find(l, b, this.w.position(), null, 14, 5, false) != null) {
         f |= HOME;
      }

      if (loaded && Senses.ground(l, b.getX(), b.getZ()).getY() - b.getY() > 8) {
         f |= MINING;
      }

      int others = 0;

      for (ServerPlayer o : Senses.playersNear(l, this.at, 16.0)) {
         others += o.getUUID().equals(this.id) ? 0 : 1;
      }

      f |= others == 0 ? ALONE : GROUP;
      if (loaded && Senses.light(l, b) < 9) {
         f |= DARK;
      }

      if (!this.watched) {
         f |= UNSEEN;
      }

      if (this.dist() < 16.0) {
         f |= CLOSE;
      }

      if (this.sure > 0.42F) {
         f |= LOCATED;
      }

      if (Senses.trunkNear(l, this.w.blockPosition(), 6) != null || loaded && Senses.trunkNear(l, b, 6) != null) {
         f |= TREES;
      }

      if (!l.getEntitiesOfClass(Animal.class, this.w.getBoundingBox().inflate(28.0, 8.0, 28.0), Animal::isAlive).isEmpty()) {
         f |= ANIMALS;
      }

      return f;
   }

   private int goal() {
      return switch (this.notes.phase) {
         case CALM, SILENCE -> GONE;
         case SUSPICION -> UNEASY;
         case WATCHED -> STUDIED;
         case FOLLOWED -> SHADOWED;
         case MANIPULATION -> CURIOUS;
         case AMBUSH, ATTACK -> STRUCK;
      };
   }

   /** what a tactic is worth here and now */
   double utility(Tactic t) {
      long now = this.level().getGameTime();
      double u = t.worth.applyAsDouble(this);
      u += this.notes.trust(t.name) * 1.8;
      u -= this.notes.stale(t.name, now) * 3.2;
      int back = 0;

      for (String r : this.recent) {
         if (r.equals(t.name)) {
            u -= 5.0 / (1 + back);
         }

         back++;
      }

      return u + this.rnd().nextDouble() * 1.6;
   }

   private record Node(int facts, double cost, List<Tactic> path) {
   }

   /** the cheapest chain of tactics that turns what is into what this phase wants */
   /** never the same thing twice running, unless there is nothing else at all */
   List<Tactic> reason(int facts, int goal) {
      List<Tactic> way = this.reason(facts, goal, this.recent.peekFirst());
      return way.isEmpty() ? this.reason(facts, goal, null) : way;
   }

   private List<Tactic> reason(int facts, int goal, String last) {
      Map<Tactic, Double> price = new HashMap<>();

      for (Tactic t : Tactics.ALL) {
         if (t.allowed(this) && t.phases.contains(this.notes.phase)) {
            price.put(t, Mth.clamp(6.0 - this.utility(t), 0.4, 14.0));
         }
      }

      PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::cost));
      Map<Integer, Double> best = new HashMap<>();
      open.add(new Node(facts, 0.0, List.of()));
      int budget = 220;

      while (!open.isEmpty() && budget-- > 0) {
         Node n = open.poll();
         if ((n.facts & goal) != 0 && !n.path.isEmpty()) {
            return n.path;
         }

         if (n.path.size() < 4) {
            for (Map.Entry<Tactic, Double> e : price.entrySet()) {
               Tactic t = e.getKey();
               if ((n.facts & t.needs) == t.needs && !n.path.contains(t) && !(n.path.isEmpty() && t.name.equals(last))) {
                  int f = n.facts & ~t.clears | t.gives;
                  double c = n.cost + e.getValue();
                  if (c < best.getOrDefault(f, 1.0E9)) {
                     best.put(f, c);
                     List<Tactic> path = new ArrayList<>(n.path);
                     path.add(t);
                     open.add(new Node(f, c, path));
                  }
               }
            }
         }
      }

      return List.of();
   }

   private void choose() {
      int f = this.facts();
      if (this.route.isEmpty() || (f & this.route.peek().needs) != this.route.peek().needs || !this.route.peek().phases.contains(this.notes.phase)) {
         this.route.clear();
         this.route.addAll(this.reason(f, this.goal()));
      }

      Tactic t = this.route.poll();
      if (t == null) {
         this.rest = 40;
      } else {
         this.begin(t);
      }
   }

   void begin(Tactic t) {
      this.tactic = t;
      this.plan = t.make.apply(this);
      this.planAge = 0;
      this.ended = null;
      this.score = 0.0F;
      this.struckAtStart = this.notes.struck;
      this.hurtAtStart = this.hurts;
      this.spot = null;
      this.mark = null;
      this.w.state(WendigoEntity.PLAN);
   }

   public boolean force(String name) {
      for (Tactic t : Tactics.ALL) {
         if (t.name.equals(name) && this.notes != null) {
            this.abandon();
            this.route.clear();
            this.begin(t);
            return true;
         }
      }

      return false;
   }

   /** no new plan for a while */
   void pause(int ticks) {
      this.abandon();
      this.rest = Math.max(this.rest, ticks);
   }

   void score(float s) {
      this.score = s;
   }

   private void finish(Status s) {
      if (this.tactic != null && this.notes != null) {
         float r = this.score != 0.0F ? this.score : (s == Status.DONE ? 0.35F : -0.45F);
         if (this.notes.struck > this.struckAtStart) {
            r = 1.0F;
         } else if (this.hurts > this.hurtAtStart) {
            r = Math.min(r, -0.6F);
         }

         // nothing was learned from a plan that never got under way
         if (s != Status.FAIL || this.planAge > 60 || r > 0.0F) {
            this.notes.result(this.tactic.name, r, this.level().getGameTime());
         }

         this.recent.addFirst(this.tactic.name);

         while (this.recent.size() > 6) {
            this.recent.removeLast();
         }

         if (s == Status.FAIL) {
            this.route.clear();
         }
      }

      if (this.plan != null) {
         this.plan.stop(this);
      }

      this.tactic = null;
      this.plan = null;
      this.w.pose("", "");
      this.w.focus(null);
      this.rest = 24 + this.rnd().nextInt(60);
   }

   void abandon() {
      if (this.plan != null) {
         this.finish(Status.FAIL);
      }
   }

   public String doing() {
      return this.tactic == null ? "-" : this.tactic.name + "/" + (this.plan == null ? "?" : this.plan.where());
   }

   List<String> ahead() {
      return this.route.stream().map(t -> t.name).toList();
   }

   /** called when nothing more urgent runs; true when the plan has control */
   boolean tick(ServerPlayer p, boolean fire, boolean torch) {
      if (this.plan != null && this.w.state() != WendigoEntity.PLAN) {
         // a step handed over to the chase, the door or the bait, and that is over now
         this.finish(this.notes.struck > this.struckAtStart ? Status.DONE : (this.ended == null ? Status.FAIL : this.ended));
         if (this.w.state() >= 17) {
            return false;
         }
      }

      if (this.plan == null) {
         if (--this.rest > 0) {
            return false;
         }

         this.choose();
         if (this.plan == null) {
            return false;
         }
      }

      this.planAge++;
      if (this.planAge > 2400 || this.dist() > 150.0) {
         this.finish(Status.FAIL);
         return false;
      }

      if (this.sees && (torch && this.dist() < 8.0 || fire && this.dist() < 10.0) && !this.tactic.brave) {
         this.finish(Status.FAIL);
         this.w.startFlee(p, 80);
         return true;
      }

      // it is being walked up to
      if (this.sees && this.dist() < 5.0 && this.watchedFor > 6 && !this.tactic.brave) {
         boolean fight = this.mayStrike() || this.w.aggression() > 1.1F;
         this.finish(Status.FAIL);
         if (fight) {
            this.w.startChase(p, false);
         } else {
            this.w.act("leap_back", 12);
            this.w.startFlee(p, 70);
         }

         return true;
      }

      Status s = this.plan.tick(this);
      if (this.w.state() != WendigoEntity.PLAN) {
         this.ended = s == Status.RUN ? null : s;
         return true;
      }

      if (s != Status.RUN) {
         this.finish(s);
      }

      return true;
   }

   // ------------------------------------------------------------------------------------------------ places
   /** where the prey probably looks */
   Vec3 view() {
      ServerPlayer p = this.present();
      Vec3 v = p != null ? p.getViewVector(1.0F).multiply(1.0, 0.0, 1.0) : this.vel;
      if (v.lengthSqr() < 1.0E-4) {
         v = this.w.position().subtract(this.at).multiply(1.0, 0.0, 1.0);
      }

      return v.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : v.normalize();
   }

   boolean visibleAt(Vec3 pos, double height) {
      return Senses.clear(this.level(), this.eye(), pos.add(0.0, height, 0.0), this.w);
   }

   boolean stands(Vec3 pos) {
      ServerLevel l = this.level();
      BlockPos b = BlockPos.containing(pos);
      return l.isLoaded(b)
         && l.getWorldBorder().isWithinBounds(b)
         && l.getFluidState(b).isEmpty()
         && l.getBlockState(b.below()).isFaceSturdy(l, b.below(), Direction.UP)
         && !Senses.isFire(l.getBlockState(b.below()))
         && l.noCollision(this.w, EntityDimensions.scalable(0.9F, 3.4F).makeBoundingBox(pos));
   }

   /** a standing place on the surface around a point, the best of a few tries */
   Vec3 find(Vec3 around, double min, double max, int tries, Predicate<Vec3> ok, java.util.function.ToDoubleFunction<Vec3> value) {
      Vec3 best = null;
      double top = -1.0E9;
      double a0 = this.rnd().nextDouble() * Math.PI * 2.0;

      for (int i = 0; i < tries; i++) {
         double a = a0 + i * 2.399963;
         double r = min + (max - min) * this.rnd().nextDouble();
         double x = around.x + Math.cos(a) * r;
         double z = around.z + Math.sin(a) * r;
         if (this.level().isLoaded(BlockPos.containing(x, 64.0, z))) {
            Vec3 s = Vec3.atBottomCenterOf(Senses.ground(this.level(), x, z));
            if (Math.abs(s.y - around.y) < 9.0 && this.stands(s) && ok.test(s)) {
               double v = value.applyAsDouble(s) - s.distanceTo(this.w.position()) * 0.05 - Senses.light(this.level(), BlockPos.containing(s)) * 0.3 + this.rnd().nextDouble();
               if (v > top) {
                  top = v;
                  best = s;
               }
            }
         }
      }

      return best;
   }

   Vec3 unseen(double min, double max) {
      Vec3 view = this.view();
      return this.find(this.at, min, max, 18, s -> !this.visibleAt(s, 2.4), s -> -3.0 * view.dot(s.subtract(this.at).normalize()));
   }

   Vec3 behind(double min, double max) {
      Vec3 view = this.view();
      return this.find(this.at, min, max, 20, s -> view.dot(s.subtract(this.at).normalize()) < -0.35, s -> this.visibleAt(s, 2.4) ? 0.0 : 2.0);
   }

   /** seen, but far off, framed by trees if there are any */
   Vec3 onShow(double min, double max) {
      Vec3 view = this.view();
      return this.find(
         this.at,
         min,
         max,
         22,
         s -> this.visibleAt(s, 2.6) && view.dot(s.subtract(this.at).normalize()) > 0.2,
         s -> Senses.trunkNear(this.level(), BlockPos.containing(s), 2) != null ? 3.0 : 0.0
      );
   }

   /** only what is above two and a half blocks shows */
   Vec3 antlersOnly(double min, double max) {
      return this.find(this.at, min, max, 28, s -> this.visibleAt(s, 3.3) && !this.visibleAt(s, 1.8), s -> 0.0);
   }

   Vec3 trunk(double dist) {
      ServerPlayer p = this.prey();
      return p == null ? null : Senses.cover(this.level(), this.w, p, this.at, this.view(), dist);
   }

   /** on its way, before it gets there */
   Vec3 ahead(double secs) {
      Vec3 dir = this.vel.lengthSqr() > 0.002 ? this.vel.normalize() : null;
      double run = this.vel.length() * 20.0 * secs;
      Vec3 aim = dir == null ? null : this.at.add(dir.scale(Mth.clamp(run, 9.0, 26.0)));
      if (aim == null && this.notes.home != null && this.notes.homeSure > 0.2F) {
         Vec3 h = Vec3.atBottomCenterOf(this.notes.home);
         Vec3 to = h.subtract(this.at);
         aim = to.length() < 10.0 ? h : this.at.add(to.normalize().scale(Math.min(24.0, to.length() * 0.6)));
      }

      if (aim == null) {
         aim = this.notes.busiest(this.at, 8.0, 40.0);
      }

      if (aim == null) {
         return null;
      }

      Vec3 a = new Vec3(aim.x, this.at.y, aim.z);
      return this.find(a, 0.0, 7.0, 16, s -> !this.visibleAt(s, 2.4), s -> -s.distanceTo(a) * 0.2);
   }

   Vec3 home() {
      return this.notes.home != null && this.notes.homeSure > 0.15F ? Vec3.atBottomCenterOf(this.notes.home) : null;
   }

   /** the house the prey is in, or its home */
   BlockPos house() {
      BlockPos b = BlockPos.containing(this.at);
      return this.level().isLoaded(b) && Senses.indoors(this.level(), b.above()) ? b : this.notes.home;
   }
}
