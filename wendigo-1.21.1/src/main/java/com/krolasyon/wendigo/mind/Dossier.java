package com.krolasyon.wendigo.mind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the Wendigos of this world have learned about one player. Only ever filled with things one of them perceived. */
public final class Dossier {
   public static final String[] HABITS = {"sleep", "mine", "hunt", "return", "work"};
   public static final int SLEEP = 0;
   public static final int MINE = 1;
   public static final int HUNT = 2;
   public static final int RETURN = 3;
   public static final int WORK = 4;
   public static final String[] ESCAPES = {"home", "up", "water", "fight", "run"};
   public static final int TO_HOME = 0;
   public static final int UP = 1;
   public static final int WATER = 2;
   public static final int FIGHT = 3;
   public static final int RUN = 4;
   private static final int PARTS = 8;

   public BlockPos home;
   public float homeSure;
   public BlockPos mine;
   public float mineSure;
   /** where it goes: 8 block cells, visits fade */
   private final Map<Long, Float> cells = new HashMap<>();
   private final Map<BlockPos, Integer> doors = new LinkedHashMap<>();
   private final float[][] habits = new float[HABITS.length][PARTS];
   public final float[] escapes = new float[ESCAPES.length];
   /** sound -> times tried, came to look, ran away */
   private final Map<String, int[]> sounds = new HashMap<>();
   private final Map<String, float[]> tactics = new HashMap<>();
   private final Map<BlockPos, Long> traps = new LinkedHashMap<>();
   public int trapFalls;
   public int trapsSeen;
   public float melee;
   public float ranged;
   public float shield;
   public float fire;
   public float armour;
   public float alone = 0.5F;
   public int wounds;
   public int kills;
   public int struck;
   public Phase phase = Phase.CALM;
   public int phaseTicks;
   public float tension;
   public int nights;
   public long lastNight = -1L;
   public long lastContact;
   public String lastTactic = "";
   /** which side it came from last, so that it does not repeat itself */
   public int side;
   public int favouriteAnimal;

   // ------------------------------------------------------------------------------------------------ places
   public static long cell(Vec3 p) {
      return BlockPos.asLong(Mth.floor(p.x) >> 3, 0, Mth.floor(p.z) >> 3);
   }

   public void passed(Vec3 p) {
      this.cells.merge(cell(p), 1.0F, Float::sum);
      if (this.cells.size() > 400) {
         this.cells.replaceAll((k, v) -> v * 0.6F);
         this.cells.values().removeIf(v -> v < 1.2F);
      }
   }

   public float traffic(Vec3 p) {
      return this.cells.getOrDefault(cell(p), 0.0F);
   }

   /** the busiest walked cell between two distances of a point: where to wait */
   public Vec3 busiest(Vec3 near, double min, double max) {
      return this.cells
         .entrySet()
         .stream()
         .filter(e -> {
            double d = centre(e.getKey()).subtract(near).horizontalDistance();
            return d >= min && d <= max && e.getValue() > 2.0F;
         })
         .max(Comparator.comparingDouble(Map.Entry::getValue))
         .map(e -> centre(e.getKey()))
         .orElse(null);
   }

   private static Vec3 centre(long c) {
      return new Vec3((BlockPos.getX(c) << 3) + 4.5, 0.0, (BlockPos.getZ(c) << 3) + 4.5);
   }

   public void dwelling(BlockPos p, float weight) {
      if (this.home == null || this.homeSure < 0.05F) {
         this.home = p.immutable();
         this.homeSure = weight;
      } else if (this.home.distSqr(p) < 400.0) {
         this.homeSure = Math.min(1.0F, this.homeSure + weight);
      } else {
         this.homeSure -= weight * 0.7F;
         if (this.homeSure < 0.05F) {
            this.doors.clear();
         }
      }
   }

   public void wentUnder(BlockPos p) {
      if (this.mine == null || this.mine.distSqr(p) < 144.0 || this.mineSure < 0.1F) {
         this.mine = p.immutable();
         this.mineSure = Math.min(1.0F, this.mineSure + 0.25F);
      } else {
         this.mineSure -= 0.2F;
      }
   }

   public void usedDoor(BlockPos p) {
      this.doors.merge(p.immutable(), 1, Integer::sum);
      if (this.doors.size() > 12) {
         this.doors.entrySet().stream().min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).ifPresent(this.doors::remove);
      }
   }

   public BlockPos usualDoor() {
      return this.doors.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
   }

   public int doorUses(BlockPos p) {
      return this.doors.getOrDefault(p, 0);
   }

   // ------------------------------------------------------------------------------------------------ habits
   private static int part(long dayTime) {
      return (int)(Math.floorMod(dayTime, 24000L) / (24000 / PARTS));
   }

   public void habit(int what, long dayTime, float w) {
      float[] h = this.habits[what];
      h[part(dayTime)] = Math.min(20.0F, h[part(dayTime)] + w);
   }

   /** 0..1: how sure it is that the player does this at this time of day */
   public float expects(int what, long dayTime) {
      int p = part(dayTime);
      float sum = 0.0F;

      for (float[] h : this.habits) {
         sum += h[p];
      }

      return sum < 1.0F ? 0.0F : this.habits[what][p] / sum;
   }

   public int likelyEscape() {
      int best = -1;

      for (int i = 0; i < this.escapes.length; i++) {
         if (this.escapes[i] > 1.0F && (best < 0 || this.escapes[i] > this.escapes[best])) {
            best = i;
         }
      }

      return best;
   }

   public void escaped(int how) {
      for (int i = 0; i < this.escapes.length; i++) {
         this.escapes[i] *= 0.92F;
      }

      this.escapes[how]++;
   }

   public void fights(boolean arrow, boolean blocking, boolean flame, float armourPoints) {
      this.melee = Mth.lerp(0.2F, this.melee, arrow ? 0.0F : 1.0F);
      this.ranged = Mth.lerp(0.2F, this.ranged, arrow ? 1.0F : 0.0F);
      this.shield = Mth.lerp(0.2F, this.shield, blocking ? 1.0F : 0.0F);
      this.fire = Mth.lerp(0.15F, this.fire, flame ? 1.0F : 0.0F);
      this.armour = Mth.lerp(0.3F, this.armour, armourPoints / 20.0F);
   }

   // ------------------------------------------------------------------------------------------------ sounds and tactics
   public void sound(String key, int result) {
      int[] s = this.sounds.computeIfAbsent(key, k -> new int[3]);
      s[0]++;
      if (result > 0) {
         s[1]++;
      } else if (result < 0) {
         s[2]++;
      }

      if (s[0] > 40) {
         for (int i = 0; i < 3; i++) {
            s[i] /= 2;
         }
      }
   }

   /** 0..1: chance that this sound makes the player come and look; unknown sounds are worth a try */
   public float curiosity(String key) {
      int[] s = this.sounds.get(key);
      return s == null ? 0.5F : (s[1] + 1.0F) / (s[0] + 2.0F);
   }

   public int triedSound(String key) {
      int[] s = this.sounds.get(key);
      return s == null ? 0 : s[0];
   }

   /** success -1..1; what fails is used less, what works is refined and used again, but never twice in a row */
   public void result(String tactic, float success, long time) {
      float[] t = this.tactics.computeIfAbsent(tactic, k -> new float[3]);
      t[0]++;
      t[1] = Mth.lerp(0.4F, t[1], Mth.clamp(success, -1.0F, 1.0F));
      t[2] = time / 20.0F;
      this.lastTactic = tactic;
   }

   public float trust(String tactic) {
      float[] t = this.tactics.get(tactic);
      return t == null ? 0.25F : t[1];
   }

   public int tried(String tactic) {
      float[] t = this.tactics.get(tactic);
      return t == null ? 0 : (int)t[0];
   }

   /** 1 just used .. 0 long ago */
   public float stale(String tactic, long time) {
      float[] t = this.tactics.get(tactic);
      return t == null ? 0.0F : (float)Math.exp(-Math.max(0.0F, time / 20.0F - t[2]) / 420.0F);
   }

   // ------------------------------------------------------------------------------------------------ traps
   public void trap(BlockPos p, long time, boolean fell) {
      if (this.traps.put(p.immutable(), time) == null) {
         this.trapsSeen++;
      }

      if (fell) {
         this.trapFalls++;
      }

      if (this.traps.size() > 64) {
         this.traps.remove(this.traps.keySet().iterator().next());
      }
   }

   public boolean knownTrap(BlockPos p) {
      return this.traps.containsKey(p);
   }

   public void forgetTrap(BlockPos p) {
      this.traps.remove(p);
   }

   public List<BlockPos> traps() {
      return new ArrayList<>(this.traps.keySet());
   }

   /** how good its eye for this player's traps has become */
   public float suspicion() {
      return Mth.clamp(0.3F + this.trapFalls * 0.18F + this.trapsSeen * 0.04F, 0.0F, 0.96F);
   }

   // ------------------------------------------------------------------------------------------------ saving
   private static void pos(CompoundTag t, String k, BlockPos p) {
      if (p != null) {
         t.putLong(k, p.asLong());
      }
   }

   private static BlockPos pos(CompoundTag t, String k) {
      return t.contains(k) ? BlockPos.of(t.getLong(k)) : null;
   }

   private static ListTag floats(float[] a) {
      ListTag l = new ListTag();

      for (float f : a) {
         l.add(net.minecraft.nbt.FloatTag.valueOf(f));
      }

      return l;
   }

   private static void floats(CompoundTag t, String k, float[] into) {
      ListTag l = t.getList(k, Tag.TAG_FLOAT);

      for (int i = 0; i < into.length && i < l.size(); i++) {
         into[i] = l.getFloat(i);
      }
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      pos(t, "Home", this.home);
      t.putFloat("HomeSure", this.homeSure);
      pos(t, "Mine", this.mine);
      t.putFloat("MineSure", this.mineSure);
      CompoundTag c = new CompoundTag();
      this.cells.forEach((k, v) -> c.putFloat(Long.toString(k), v));
      t.put("Cells", c);
      long[] at = new long[this.doors.size()];
      int[] uses = new int[at.length];
      int i = 0;

      for (Map.Entry<BlockPos, Integer> e : this.doors.entrySet()) {
         at[i] = e.getKey().asLong();
         uses[i++] = e.getValue();
      }

      t.putLongArray("Doors", at);
      t.putIntArray("DoorUses", uses);

      for (int h = 0; h < HABITS.length; h++) {
         t.put("Habit_" + HABITS[h], floats(this.habits[h]));
      }

      t.put("Escapes", floats(this.escapes));
      CompoundTag s = new CompoundTag();
      this.sounds.forEach(s::putIntArray);
      t.put("Sounds", s);
      CompoundTag k = new CompoundTag();
      this.tactics.forEach((n, v) -> k.put(n, floats(v)));
      t.put("Tactics", k);
      t.put("Traps", new LongArrayTag(this.traps.keySet().stream().mapToLong(BlockPos::asLong).toArray()));
      t.putInt("TrapFalls", this.trapFalls);
      t.putInt("TrapsSeen", this.trapsSeen);
      t.put("Fight", floats(new float[]{this.melee, this.ranged, this.shield, this.fire, this.armour, this.alone, this.tension}));
      t.putIntArray("Counts", new int[]{this.wounds, this.kills, this.struck, this.phaseTicks, this.nights, this.side, this.favouriteAnimal});
      t.putString("Phase", this.phase.name());
      t.putLong("LastNight", this.lastNight);
      t.putLong("LastContact", this.lastContact);
      t.putString("LastTactic", this.lastTactic);
      return t;
   }

   public static Dossier load(CompoundTag t) {
      Dossier d = new Dossier();
      d.home = pos(t, "Home");
      d.homeSure = t.getFloat("HomeSure");
      d.mine = pos(t, "Mine");
      d.mineSure = t.getFloat("MineSure");
      CompoundTag c = t.getCompound("Cells");

      for (String k : c.getAllKeys()) {
         try {
            d.cells.put(Long.parseLong(k), c.getFloat(k));
         } catch (NumberFormatException ignored) {
         }
      }

      long[] at = t.getLongArray("Doors");
      int[] uses = t.getIntArray("DoorUses");

      for (int i = 0; i < Math.min(at.length, uses.length); i++) {
         d.doors.put(BlockPos.of(at[i]), uses[i]);
      }

      for (int h = 0; h < HABITS.length; h++) {
         floats(t, "Habit_" + HABITS[h], d.habits[h]);
      }

      floats(t, "Escapes", d.escapes);
      CompoundTag s = t.getCompound("Sounds");

      for (String k : s.getAllKeys()) {
         int[] v = s.getIntArray(k);
         if (v.length == 3) {
            d.sounds.put(k, v);
         }
      }

      CompoundTag k = t.getCompound("Tactics");

      for (String n : k.getAllKeys()) {
         float[] v = new float[3];
         floats(k, n, v);
         d.tactics.put(n, v);
      }

      for (long p : t.getLongArray("Traps")) {
         d.traps.put(BlockPos.of(p), 0L);
      }

      d.trapFalls = t.getInt("TrapFalls");
      d.trapsSeen = t.getInt("TrapsSeen");
      float[] f = {0, 0, 0, 0, 0, 0.5F, 0};
      floats(t, "Fight", f);
      d.melee = f[0];
      d.ranged = f[1];
      d.shield = f[2];
      d.fire = f[3];
      d.armour = f[4];
      d.alone = f[5];
      d.tension = f[6];
      int[] n = t.getIntArray("Counts");
      if (n.length >= 7) {
         d.wounds = n[0];
         d.kills = n[1];
         d.struck = n[2];
         d.phaseTicks = n[3];
         d.nights = n[4];
         d.side = n[5];
         d.favouriteAnimal = n[6];
      }

      try {
         d.phase = Phase.valueOf(t.getString("Phase"));
      } catch (IllegalArgumentException ignored) {
      }

      d.lastNight = t.contains("LastNight") ? t.getLong("LastNight") : -1L;
      d.lastContact = t.getLong("LastContact");
      d.lastTactic = t.getString("LastTactic");
      return d;
   }

   public String describe() {
      StringBuilder b = new StringBuilder();
      b.append("phase=").append(this.phase).append(" nights=").append(this.nights).append(" tension=").append(String.format("%.2f", this.tension));
      if (this.home != null) {
         b.append(" home=").append(this.home.toShortString()).append(String.format("(%.0f%%)", this.homeSure * 100.0F));
      }

      if (this.mine != null) {
         b.append(" mine=").append(this.mine.toShortString());
      }

      b.append(" doors=").append(this.doors.size()).append(" paths=").append(this.cells.size()).append(" traps=").append(this.traps.size()).append('/').append(this.trapFalls);
      int e = this.likelyEscape();
      if (e >= 0) {
         b.append(" flees=").append(ESCAPES[e]);
      }

      this.tactics
         .entrySet()
         .stream()
         .sorted(Comparator.comparingDouble(x -> -x.getValue()[1]))
         .limit(6)
         .forEach(x -> b.append(' ').append(x.getKey()).append(String.format("=%.1f/%d", x.getValue()[1], (int)x.getValue()[0])));
      return b.toString();
   }
}
