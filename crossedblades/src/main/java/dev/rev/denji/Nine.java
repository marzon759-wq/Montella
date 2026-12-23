package dev.rev.denji;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

final class Nine {
   static final int FIRST = 41;
   static final int LAST = 49;
   static final int MAX = 120;
   private static final String XP = "OrbitAttunement";
   private static final Nine.Form[] FORMS = new Nine.Form[]{
      new Nine.Form(0, 7402716, 0.53, 0.98F, 4.0, 54, 1.22F, "deflect"),
      new Nine.Form(8, 12363263, 0.86, 0.9F, 4.75, 50, 1.14F, "lunge"),
      new Nine.Form(18, 13535743, 0.52, 1.05F, 4.0, 66, 0.86F, "wave"),
      new Nine.Form(30, 16769418, 0.67, 0.96F, 5.0, 85, 0.94F, "flurry"),
      new Nine.Form(44, 12058605, 0.33, 1.02F, 5.5, 96, 0.76F, "guard"),
      new Nine.Form(60, 7460351, 0.77, 0.99F, 5.0, 76, 1.23F, "cross"),
      new Nine.Form(78, 16753644, 0.82, 0.95F, 5.75, 70, 1.32F, "burst"),
      new Nine.Form(98, 12684031, 0.46, 1.13F, 5.25, 79, 0.71F, "smash"),
      new Nine.Form(120, 12425471, 0.6, 1.06F, 6.0, 93, 0.83F, "cero")
   };

   private Nine() {
   }

   static boolean is(int var0) {
      return var0 >= 41 && var0 <= 49;
   }

   private static Nine.Form profile(int var0) {
      return FORMS[var0 - 41];
   }

   static int required(int var0) {
      return profile(var0).xp;
   }

   static int color(int var0) {
      return profile(var0).tint;
   }

   static double speed(int var0) {
      return profile(var0).speed;
   }

   static float power(int var0) {
      return profile(var0).power;
   }

   static double radius(int var0) {
      return profile(var0).radius;
   }

   static float pitch(int var0) {
      return profile(var0).pitch;
   }

   static boolean needsAim(int var0, Denji.Move var1) {
      return var1 == Denji.Move.SIGNATURE && (var0 == 44 || var0 == 46);
   }

   static boolean finalBeat(int var0, int var1) {
      return switch (var0) {
         case 41 -> var1 == 26 || var1 == 29 || var1 == 32;
         case 42 -> var1 == 18 || var1 == 26;
         case 43 -> var1 == 14 || var1 == 20 || var1 == 26;
         case 44 -> var1 == 20 || var1 == 23 || var1 == 26 || var1 == 29;
         case 45 -> var1 == 26;
         case 46 -> var1 == 26 || var1 == 32;
         case 47 -> var1 == 20 || var1 == 26 || var1 == 30 || var1 == 34;
         case 48 -> var1 == 18 || var1 == 22 || var1 == 26;
         case 49 -> var1 == 18 || var1 == 22 || var1 == 26 || var1 == 30 || var1 == 34;
         default -> false;
      };
   }

   static int mastery(ServerPlayer var0) {
      return var0.isCreative() ? 120 : Math.max(0, Math.min(120, Ichigo.progress(var0).getInt("OrbitAttunement")));
   }

   static int last(int var0) {
      int var1 = 49;

      while (var1 > 41 && required(var1) > var0) {
         var1--;
      }

      return var1;
   }

   static void reward(ServerPlayer var0, int var1) {
      int var2 = mastery(var0);
      if (var1 > 0 && var2 != 120) {
         int var3 = Math.min(120, var2 + var1);
         Ichigo.progress(var0).putInt("OrbitAttunement", var3);
         if (last(var3) > last(var2)) {
            var0.displayClientMessage(Component.translatable("ichi.open", new Object[]{Component.translatable("ichi.mirror." + last(var3))}), true);
         }
      }
   }

   static int cooldown(int var0, Denji.Move var1) {
      if (!var1.dodge()) {
         return switch (var1) {
            case SIGNATURE -> profile(var0).recovery;
            case DASH -> var0 == 42 ? 16 : (var0 == 45 ? 38 : 24);
            case WAVE -> var0 == 46 ? 23 : (var0 == 49 ? 43 : 32);
            case CROSS -> var0 == 43 ? 46 : 65;
            case BURST -> var0 == 44 ? 82 : (var0 == 45 ? 58 : 71);
            case GRIP -> var0 == 48 ? 55 : 76;
            case FLURRY -> var0 == 44 ? 48 : 76;
            case ULTIMATE -> var0 == 49 ? 220 : (var0 == 41 ? 175 : 200);
            default -> var1.cooldown;
         };
      } else {
         return var0 != 42 && var0 != 47 ? (var0 == 45 ? 25 : 19) : 14;
      }
   }

   static SoundEvent sound(int var0, String var1) {
      return Mirror.sound(var1.equals("signature") ? profile(var0).cue : var1);
   }

   private static record Form(int xp, int tint, double speed, float power, double radius, int recovery, float pitch, String cue) {
   }
}
