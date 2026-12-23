package dev.rev.denji;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

final class Mirror {
   private Mirror() {
   }

   static boolean is(int var0) {
      return var0 >= 31 && var0 <= 33 || Nine.is(var0);
   }

   static int required(int var0) {
      return Nine.is(var0) ? Nine.required(var0) : (var0 == 32 ? 10 : (var0 == 33 ? 30 : 0));
   }

   static String title(int var0) {
      return Component.translatable("ichi.mirror." + var0).getString();
   }

   static int mastery(ServerPlayer var0) {
      return var0.isCreative() ? 30 : Math.max(0, Math.min(30, Ichigo.progress(var0).getInt("PrismFocus")));
   }

   static int last(int var0) {
      return var0 >= 30 ? 33 : (var0 >= 10 ? 32 : 31);
   }

   static void reward(ServerPlayer var0, int var1) {
      int var2 = mastery(var0);
      if (!var0.isCreative() && var2 < 30) {
         int var3 = Math.min(30, var2 + var1);
         Ichigo.progress(var0).putInt("PrismFocus", var3);
         if (last(var3) > last(var2)) {
            var0.displayClientMessage(Component.translatable("ichi.open", new Object[]{Component.translatable("ichi.mirror." + last(var3))}), true);
         }
      }
   }

   static int color(int var0) {
      return Nine.is(var0) ? Nine.color(var0) : (var0 == 31 ? 4517877 : (var0 == 32 ? 12817663 : 16764514));
   }

   static double speed(int var0) {
      return Nine.is(var0) ? Nine.speed(var0) : (var0 == 31 ? 0.55 : (var0 == 32 ? 0.78 : 0.4));
   }

   static float power(int var0) {
      return Nine.is(var0) ? Nine.power(var0) : (var0 == 31 ? 0.98F : (var0 == 32 ? 0.9F : 1.09F));
   }

   static Denji.Move skill(Denji.Key var0) {
      return switch (var0) {
         case DASH -> Denji.Move.DASH;
         case CYCLONE -> Denji.Move.WAVE;
         case DIVE -> Denji.Move.CROSS;
         case RIP -> Denji.Move.BURST;
         case HOOK -> Denji.Move.GRIP;
         case SMASH -> Denji.Move.SMASH;
         case DODGE -> Denji.Move.DODGE_BACK;
         case LUNGE -> Denji.Move.LUNGE;
         case FLURRY -> Denji.Move.FLURRY;
         case ULTIMATE -> Denji.Move.ULTIMATE;
         case SIGNATURE -> Denji.Move.SIGNATURE;
         default -> Denji.Move.IDLE;
      };
   }

   static int cost(Denji.Move var0) {
      return switch (var0) {
         case WAVE -> 12;
         case CROSS -> 20;
         case GRIP -> 16;
         case BURST -> 18;
         case FLURRY -> 14;
         case ULTIMATE -> 56;
         case SIGNATURE -> 18;
         default -> 0;
      };
   }

   static int cooldown(int var0, Denji.Move var1) {
      if (Nine.is(var0)) {
         return Nine.cooldown(var0, var1);
      } else {
         return switch (var1) {
            case WAVE -> var0 == 31 ? 28 : 42;
            case CROSS -> 72;
            case GRIP -> 84;
            case BURST -> var0 == 33 ? 58 : 80;
            case FLURRY -> var0 == 32 ? 58 : 85;
            case ULTIMATE -> 200;
            case SIGNATURE -> var0 == 31 ? 55 : 90;
            case DASH -> var0 == 32 ? 18 : 30;
            default -> var1.dodge() ? (var0 == 32 ? 15 : 21) : var1.cooldown;
         };
      }
   }

   static SoundEvent sound(String var0) {
      String var1 = switch (var0) {
         case "shift" -> "mirror_shift";
         case "signature" -> "ichi_deflect";
         case "parry", "guard" -> "ichi_guard";
         case "grip" -> "ichi_lunge";
         case "execution" -> "ichi_smash";
         default -> "ichi_" + var0;
      };
      return Denji.sound(var1);
   }
}
