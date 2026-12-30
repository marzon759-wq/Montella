package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.mind.Dossier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/** The sounds of the game itself, done by something that has listened: little sequences, almost right. */
public final class GameSounds {
   private record Bit(int at, SoundEvent ev, float vol, float pitch, double walk) {
   }

   public static final String[] KINDS = {"steps", "dig", "build", "chest", "door", "eat", "villager", "zombie", "skeleton", "spider", "animal", "hurt", "neighbour"};

   private GameSounds() {
   }

   private static SoundType ground(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y - 0.4, at.z);
      return l.getBlockState(p).getSoundType(l, p, null);
   }

   /** what would make this player come: what worked before, and what fits here */
   public static String fitting(ServerLevel l, WendigoEntity w, Vec3 near, Dossier notes) {
      BlockPos b = BlockPos.containing(near);
      boolean in = l.isLoaded(b) && Senses.indoors(l, b.above());
      boolean deep = l.isLoaded(b) && Senses.ground(l, b.getX(), b.getZ()).getY() - b.getY() > 8;
      String best = "steps";
      double top = -1.0;

      for (String k : KINDS) {
         double fit = switch (k) {
            case "dig" -> deep ? 2.0 : 0.9;
            case "chest", "door" -> in ? 1.6 : 0.6;
            case "build" -> in ? 1.1 : 0.7;
            case "zombie", "skeleton", "spider" -> deep ? 1.4 : 0.7;
            case "animal", "villager" -> deep ? 0.1 : 1.3;
            case "neighbour" -> 1.2;
            default -> 1.0;
         };
         double v = fit * (0.35 + notes.curiosity("game:" + k)) * (0.4 + w.getRandom().nextDouble());
         if (v > top) {
            top = v;
            best = k;
         }
      }

      return best;
   }

   public static void play(ServerLevel l, WendigoEntity w, String kind, Vec3 at) {
      RandomSource r = w.getRandom();
      List<Bit> s = new ArrayList<>();
      SoundType g = ground(l, at);
      switch (kind) {
         case "steps" -> {
            for (int i = 0; i < 9; i++) {
               s.add(new Bit(i * 6 + (i > 6 ? 4 : 0), g.getStepSound(), 0.55F, g.getPitch() * 0.97F, 0.8 * i));
            }
         }
         case "dig" -> {
            for (int i = 0; i < 3; i++) {
               for (int k = 0; k < 5; k++) {
                  s.add(new Bit(i * 26 + k * 4, SoundEvents.STONE_HIT, 0.5F, 0.5F, 0.0));
               }

               s.add(new Bit(i * 26 + 21, SoundEvents.STONE_BREAK, 1.0F, 0.8F, 0.0));
            }
         }
         case "build" -> {
            for (int i = 0; i < 5; i++) {
               s.add(new Bit(i * 9 + r.nextInt(3), SoundEvents.WOOD_PLACE, 1.0F, 0.8F, 0.0));
            }
         }
         case "chest" -> {
            s.add(new Bit(0, SoundEvents.CHEST_OPEN, 0.7F, 0.95F, 0.0));
            s.add(new Bit(38, SoundEvents.CHEST_CLOSE, 0.7F, 0.93F, 0.0));
         }
         case "door" -> {
            s.add(new Bit(0, SoundEvents.WOODEN_DOOR_OPEN, 1.0F, 0.94F, 0.0));
            s.add(new Bit(17, SoundEvents.WOODEN_DOOR_CLOSE, 1.0F, 0.94F, 0.0));

            for (int i = 0; i < 4; i++) {
               s.add(new Bit(24 + i * 7, SoundEvents.WOOD_STEP, 0.6F, 0.95F, 0.7 * i));
            }
         }
         case "eat" -> {
            for (int i = 0; i < 6; i++) {
               s.add(new Bit(i * 4, SoundEvents.GENERIC_EAT, 0.7F, 0.95F + r.nextFloat() * 0.1F, 0.0));
            }

            s.add(new Bit(27, SoundEvents.PLAYER_BURP, 0.6F, 0.92F, 0.0));
         }
         case "villager" -> {
            s.add(new Bit(0, SoundEvents.VILLAGER_AMBIENT, 1.0F, 0.93F, 0.0));
            s.add(new Bit(40, SoundEvents.VILLAGER_NO, 1.0F, 0.88F, 0.0));
         }
         case "zombie" -> {
            s.add(new Bit(0, SoundEvents.ZOMBIE_AMBIENT, 1.0F, 0.9F, 0.0));
            s.add(new Bit(12, SoundEvents.ZOMBIE_STEP, 0.4F, 1.0F, 0.0));
            s.add(new Bit(24, SoundEvents.ZOMBIE_STEP, 0.4F, 1.0F, 0.5));
         }
         case "skeleton" -> {
            s.add(new Bit(0, SoundEvents.SKELETON_AMBIENT, 1.0F, 0.92F, 0.0));
            s.add(new Bit(30, SoundEvents.SKELETON_STEP, 0.4F, 1.0F, 0.0));
         }
         case "spider" -> s.add(new Bit(0, SoundEvents.SPIDER_AMBIENT, 1.0F, 0.9F, 0.0));
         case "animal" -> {
            SoundEvent[] v = {SoundEvents.COW_AMBIENT, SoundEvents.SHEEP_AMBIENT, SoundEvents.CHICKEN_AMBIENT, SoundEvents.PIG_AMBIENT, SoundEvents.WOLF_WHINE};
            SoundEvent e = v[r.nextInt(v.length)];
            s.add(new Bit(0, e, 1.0F, 0.95F, 0.0));
            // the second one comes too soon and a little too low
            s.add(new Bit(33, e, 1.0F, 0.84F, 0.0));
         }
         case "hurt" -> {
            s.add(new Bit(0, SoundEvents.PLAYER_HURT, 1.0F, 1.0F, 0.0));

            for (int i = 0; i < 6; i++) {
               s.add(new Bit(6 + i * 4, g.getStepSound(), 0.6F, g.getPitch(), 1.0 * i));
            }

            s.add(new Bit(34, SoundEvents.PLAYER_HURT, 1.0F, 0.93F, 6.0));
         }
         default -> {
            // whatever lives around here, vanilla or from another mod, in its own voice
            Mob m = l.getEntitiesOfClass(Mob.class, w.getBoundingBox().inflate(40.0, 12.0, 40.0), x -> !(x instanceof WendigoEntity)).stream().findAny().orElse(null);
            SoundEvent e = m == null ? null : voice(m.getType());
            if (e == null) {
               play(l, w, "animal", at);
               return;
            }

            s.add(new Bit(0, e, 1.0F, 0.93F, 0.0));
            s.add(new Bit(44, e, 1.0F, 0.86F, 0.0));
         }
      }

      Vec3 dir = Vec3.directionFromRotation(0.0F, r.nextFloat() * 360.0F);

      for (Bit b : s) {
         w.after(b.at, () -> {
            Vec3 p = at.add(dir.scale(b.walk)).add(0.0, 0.6, 0.0);
            Echoes.emit(l, p, b.ev, b.vol * 1.35F, b.pitch * (0.98F + r.nextFloat() * 0.04F));
         });
      }
   }

   private static SoundEvent voice(EntityType<?> t) {
      ResourceLocation id = EntityType.getKey(t);
      return ForgeRegistries.SOUND_EVENTS.getValue(Compat.rl(id.getNamespace(), "entity." + id.getPath() + ".ambient"));
   }
}
