package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Shelters;
import com.krolasyon.wendigo.mind.Archive;
import com.krolasyon.wendigo.mind.Dossier;
import com.krolasyon.wendigo.mind.Phase;
import com.krolasyon.wendigo.registry.ModEntities;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Development only: checks played in a real dedicated server world, several scenes at once and far apart, as fast as the
 * machine allows. WENDIGO_TRIALS selects by name prefix ("all" for everything). Prints "[TRIAL] PASS|FAIL name: detail".
 */
@Mod.EventBusSubscriber(modid = "wendigo", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Trials {
   private static final String RUN = System.getenv("WENDIGO_TRIALS");
   private static final int LANES = Integer.parseInt(System.getenv().getOrDefault("WENDIGO_LANES", "10"));
   static final List<Scene> QUEUE = new ArrayList<>();
   private static final Scene[] LANE = new Scene[LANES];
   private static boolean ready;
   private static int pass, fail, warm;
   private static final List<String> FAILED = new ArrayList<>();
   private static long busyNanos, began;
   private static final java.util.Set<Integer> CLEAN = new java.util.HashSet<>();

   /** one scene: its own patch of world, players and Wendigo */
   abstract static class Scene {
      final String name;
      final int limit;
      ServerLevel l;
      BlockPos o;
      int t;
      final List<Bot> bots = new ArrayList<>();
      final List<WendigoEntity> beasts = new ArrayList<>();
      boolean over;
      final Map<Integer, Vec3> before = new HashMap<>();
      int stuck, leaps, worstStuck;
      String where = "", lastState = "";
      final List<String> story = new ArrayList<>();
      final Map<String, Integer> clips = new LinkedHashMap<>();
      final Map<String, Integer> states = new LinkedHashMap<>();
      final Map<String, Integer> plans = new LinkedHashMap<>();

      Scene(String name, int limit) {
         this.name = name;
         this.limit = limit;
      }

      abstract void build();

      abstract void tick();

      void timeout() {
         this.check("time", false, "not finished in " + this.limit + " ticks; " + this.trace());
      }

      String trace() {
         WendigoEntity w = this.beasts.isEmpty() ? null : this.beasts.get(0);
         return w == null ? "" : "state " + w.state() + " " + w.mind().doing() + " at " + this.rel(w.position()) + " clips " + this.clips.keySet() + " states " + this.states;
      }

      static String why(WendigoEntity w) {
         return w.why == null ? "" : "<" + w.why + ">";
      }

      String rel(Vec3 v) {
         return String.format("(%.1f %.1f %.1f)", v.x - this.o.getX(), v.y - this.o.getY(), v.z - this.o.getZ());
      }

      void check(String what, boolean ok, String detail) {
         String line = this.name + "." + what + ": " + detail;
         if (ok) {
            pass++;
            WendigoMod.LOG.info("[TRIAL] PASS {}", line);
         } else {
            fail++;
            FAILED.add(line);
            WendigoMod.LOG.info("[TRIAL] STORY {}", this.story.size() > 40 ? this.story.subList(this.story.size() - 40, this.story.size()) : this.story);
            WendigoMod.LOG.info("[TRIAL] FAIL {}", line);
         }
      }

      void done() {
         this.over = true;
      }

      // ---- building
      BlockPos at(int x, int y, int z) {
         return this.o.offset(x, y, z);
      }

      Vec3 pos(double x, double y, double z) {
         return new Vec3(this.o.getX() + x, this.o.getY() + y, this.o.getZ() + z);
      }

      void set(int x, int y, int z, BlockState s) {
         this.l.setBlock(this.at(x, y, z), s, 18);
      }

      void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
         for (BlockPos p : BlockPos.betweenClosed(this.at(x0, y0, z0), this.at(x1, y1, z1))) {
            this.l.setBlock(p, b.defaultBlockState(), 18);
         }
      }

      void door(int x, int y, int z, Block b, Direction face) {
         BlockState s = b.defaultBlockState().setValue(DoorBlock.FACING, face);
         this.set(x, y, z, s);
         this.set(x, y + 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
      }

      /** a box of a house: inner size w x d, given ceiling height, door in the middle of the south wall (+z), glass in the others */
      void house(int w, int d, int h, Block wall, Block door, boolean glass) {
         this.fill(-1, 0, -1, w, h, d, wall);
         this.fill(0, 0, 0, w - 1, h - 1, d - 1, Blocks.AIR);
         this.fill(0, -1, 0, w - 1, -1, d - 1, Blocks.OAK_PLANKS);
         int m = w / 2;
         if (door != null) {
            this.door(m, 0, d, door, Direction.NORTH);
         }

         if (glass) {
            this.set(-1, 1, d / 2, Blocks.GLASS.defaultBlockState());
            this.set(w, 1, d / 2, Blocks.GLASS.defaultBlockState());
         }
      }

      void tree(int x, int z, int h) {
         this.fill(x - 2, h - 2, z - 2, x + 2, h, z + 2, Blocks.SPRUCE_LEAVES);
         this.fill(x - 1, h + 1, z - 1, x + 1, h + 1, z + 1, Blocks.SPRUCE_LEAVES);
         this.fill(x, 0, z, x, h, z, Blocks.SPRUCE_LOG);
      }

      void forest(int r, int clear, int step) {
         for (int x = -r; x <= r; x += step) {
            for (int z = -r; z <= r; z += step) {
               int jx = x + Math.floorMod(x * 31 + z * 17, 3) - 1, jz = z + Math.floorMod(x * 13 + z * 7, 3) - 1;
               if (jx * jx + jz * jz > clear * clear) {
                  this.tree(jx, jz, 7 + Math.floorMod(x + z * 3, 4));
               }
            }
         }
      }

      Bot bot(double x, double y, double z) {
         Bot b = Bot.join(this.l, this.pos(x, y, z), "t" + Math.abs(this.name.hashCode() % 1000000) + "_" + this.bots.size());
         Archive.of(this.l.getServer()).about(b.getUUID());
         this.bots.add(b);
         return b;
      }

      WendigoEntity beast(double x, double y, double z) {
         WendigoEntity w = ModEntities.WENDIGO.get().create(this.l);
         Vec3 p = this.pos(x, y, z);
         w.moveTo(p.x, p.y, p.z, 0.0F, 0.0F);
         w.setPersistenceRequired();
         this.l.addFreshEntity(w);
         this.beasts.add(w);
         return w;
      }

      <T extends Mob> T mob(EntityType<T> type, double x, double y, double z) {
         T m = type.create(this.l);
         Vec3 p = this.pos(x, y, z);
         m.moveTo(p.x, p.y, p.z, 0.0F, 0.0F);
         m.setPersistenceRequired();
         this.l.addFreshEntity(m);
         return m;
      }

      static void face(WendigoEntity w, Vec3 at) {
         float yaw = (float)Math.toDegrees(Math.atan2(w.getX() - at.x, at.z - w.getZ()));
         w.setYRot(yaw);
         w.yBodyRot = yaw;
         w.setYHeadRot(yaw);
      }

      boolean saw(int state) {
         return this.states.containsKey("" + state);
      }

      /** it must never stand inside a block, and never be somewhere it did not walk to */
      private void watch() {
         for (WendigoEntity w : this.beasts) {
            if (w.isRemoved() || w.isDeadOrDying()) {
               continue;
            }

            Vec3 was = this.before.put(w.getId(), w.position());
            if (was != null && was.distanceTo(w.position()) > 1.9) {
               this.leaps++;
               this.where = "jumped " + this.rel(was) + "->" + this.rel(w.position()) + " " + this.trace();
            }

            if (!this.l.noCollision(w, w.getBoundingBox().deflate(0.03))) {
               if (++this.stuck > this.worstStuck) {
                  this.worstStuck = this.stuck;
                  this.where = "inside a block at " + this.rel(w.position()) + " box " + w.getBbHeight() + " " + this.trace();
               }
            } else {
               this.stuck = 0;
            }

            String now = w.state() + (w.state() == WendigoEntity.PLAN ? "=" + w.mind().doing().replaceAll("/.*", "") : "");
            if (this.beasts.get(0) == w && !now.equals(this.lastState)) {
               this.lastState = now;
               this.story.add(this.t + ":" + now + "@" + this.rel(w.position()) + why(w));
            }

            this.states.merge("" + w.state(), 1, Integer::sum);
            this.plans.merge(w.mind().doing().replaceAll("/.*", ""), 1, Integer::sum);
         }
      }

      private void close() {
         if (!this.beasts.isEmpty()) {
            this.check("body", this.leaps == 0 && this.worstStuck <= 2, this.leaps == 0 && this.worstStuck <= 2 ? "never inside a block, never teleported" : this.leaps + " jumps, " + this.worstStuck + " ticks stuck; " + this.where);
         }

         this.bots.forEach(Bot::leave);
         BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

         for (int cx = -4; cx <= 4; cx++) {
            for (int cz = -4; cz <= 4; cz++) {
               var ch = this.l.getChunk((this.o.getX() >> 4) + cx, (this.o.getZ() >> 4) + cz);
               int x0 = ch.getPos().getMinBlockX(), z0 = ch.getPos().getMinBlockZ();

               for (int y = -64; y < -20; y++) {
                  if (y >= -48 && ch.getSection(ch.getSectionIndex(y)).hasOnlyAir()) {
                     continue;
                  }

                  BlockState want = (y == -64 ? Blocks.BEDROCK : (y < -61 ? Blocks.DIRT : (y == -61 ? Blocks.GRASS_BLOCK : Blocks.AIR))).defaultBlockState();

                  for (int i = 0; i < 256; i++) {
                     p.set(x0 + (i & 15), y, z0 + (i >> 4));
                     if (ch.getBlockState(p) != want) {
                        this.l.setBlock(p, want, 18);
                     }
                  }
               }
            }
         }

         for (Entity e : this.l.getEntities((Entity)null, new AABB(this.o).inflate(120.0), x -> true)) {
            e.discard();
         }
      }
   }

   private Trials() {
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent e) throws Exception {
      if (RUN == null) {
         return;
      }

      MinecraftServer s = e.getServer();
      if (e.phase == TickEvent.Phase.START) {
         began = System.nanoTime();
         return;
      }

      ServerLevel l = s.overworld();
      if (!ready) {
         ready = true;
         l.noSave = true;
         s.setDifficulty(Difficulty.NORMAL, true);
         GameRules g = l.getGameRules();
         g.getRule(GameRules.RULE_DAYLIGHT).set(false, s);
         g.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
         g.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
         g.getRule(GameRules.RULE_FALL_DAMAGE).set(false, s);
         l.setDayTime(18000L);
         Settings.spawnRate = 0;
         Settings.omens = false;
         TrialList.fill();
         String[] want = RUN.split(",");
         QUEUE.removeIf(x -> !RUN.equals("all") && Arrays.stream(want).noneMatch(x.name::startsWith));
         String part = System.getenv("WENDIGO_PART");
         if (part != null) {
            int k = Integer.parseInt(part.substring(0, 1)), n = Integer.parseInt(part.substring(2));
            List<Scene> mine = new ArrayList<>();

            for (int i = k; i < QUEUE.size(); i += n) {
               mine.add(QUEUE.get(i));
            }

            QUEUE.clear();
            QUEUE.addAll(mine);
         }

         WendigoMod.LOG.info("[TRIAL] {} scenes", QUEUE.size());
      }

      if (++warm < 20) {
         return;
      }

      boolean any = false;

      for (int i = 0; i < LANES; i++) {
         Scene c = LANE[i];
         if (c == null && !QUEUE.isEmpty()) {
            c = LANE[i] = QUEUE.remove(0);
            c.l = l;
            c.o = new BlockPos(1000 + i * 600, -60, 1000);
            for (int x = -4; x <= 4; x++) {
               for (int z = -4; z <= 4; z++) {
                  if (CLEAN.add(i * 100 + (x + 4) * 10 + z + 4)) {
                     l.setChunkForced((c.o.getX() >> 4) + x, (c.o.getZ() >> 4) + z, true);
                     l.getChunk((c.o.getX() >> 4) + x, (c.o.getZ() >> 4) + z);
                  }
               }
            }

            try {
               c.build();
            } catch (Throwable x) {
               WendigoMod.LOG.error("[TRIAL] build", x);
               c.check("build", false, x.toString());
               c.over = true;
            }
         }

         if (c != null) {
            any = true;

            try {
               if (!c.over) {
                  c.t++;
                  c.bots.forEach(Bot::live);
                  c.watch();
                  c.tick();
                  if (!c.over && c.t >= c.limit) {
                     c.timeout();
                     c.over = true;
                  }
               }
            } catch (Throwable x) {
               WendigoMod.LOG.error("[TRIAL] tick " + c.name, x);
               c.check("crash", false, x.toString());
               c.over = true;
            }

            if (c.over) {
               c.close();
               LANE[i] = null;
            }
         }
      }

      busyNanos += System.nanoTime() - began;
      if (!any && QUEUE.isEmpty()) {
         WendigoMod.LOG.info("[TRIAL] RESULT {} passed, {} failed, tactics known {}, average server tick {} ms", pass, fail, Tactics.ALL.size(), String.format("%.2f", busyNanos / 1e6 / Math.max(1, warm)));
         FAILED.forEach(x -> WendigoMod.LOG.info("[TRIAL] FAILED {}", x));
         s.halt(false);
         return;
      }

      if (!"1".equals(System.getenv("WENDIGO_REALTIME"))) {
         Field f = MinecraftServer.class.getDeclaredField("nextTickTimeNanos");
         f.setAccessible(true);
         f.setLong(s, Util.getNanos() - 50_000_000L);
      }
   }

}
