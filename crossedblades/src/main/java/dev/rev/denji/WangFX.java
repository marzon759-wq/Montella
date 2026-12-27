package dev.rev.denji;

import dev.rev.denji.Strike.S;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class WangFX {
   static final Vec3 Y = new Vec3(0.0, 1.0, 0.0);
   static final int WHITE = 16776175;

   static Vec3 mix(Vec3 var0, Vec3 var1, double var2) {
      return var0.scale(Math.cos(var2)).add(var1.scale(Math.sin(var2)));
   }

   static float clamp(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }

   static void seal(Vec3 var0, Vec3 var1, Vec3 var2, float var3, int var4, int var5, boolean var6) {
      Vec3 var7 = var1.cross(var2).normalize();
      CineFX.add(
         var5,
         (var8, var9) -> {
            float var10 = var9 / (float)var5;
            float var11 = clamp(var9 * 0.43F) * clamp((1.0F - var10) * 3.7F);
            float var12 = var3 * (0.45F + 0.55F * clamp(var9 * 0.21F) + var10 * 0.08F);
            float var13 = var6 ? -0.027F * var9 : 0.055F * var9;
            var8.disc(CineFX.RING, var0, var1, var12, var13, var4, var11 * 0.94F);
            var8.disc(CineFX.RING, var0, var1, var12 * 0.636F, -var13, 16776175, var11 * 0.83F);
            int var14 = var6 ? 24 : 8;

            for (int var15 = 0; var15 < var14; var15++) {
               double var16 = (Math.PI * 2) * (double)var15 / (double)var14 + (double)var13;
               Vec3 var18 = mix(var2, var7, var16);
               Vec3 var19 = mix(var7, var2, -var16);
               if (var6) {
                  Vec3 var33 = SungFX.along(var0, var18, (double)var12 * 0.966);
                  var8.ribbon(
                     CineFX.STREAK,
                     SungFX.along(var0, var18, (double)var12 * (var15 % 2 == 0 ? 0.77 : 0.86)),
                     var33,
                     0.012F * var12,
                     0.019F * var12,
                     var4,
                     var11,
                     var11
                  );
               } else {
                  for (int var20 = 0; var20 < 3; var20++) {
                     Vec3 var21 = SungFX.along(var0, var18, (double)var12 * (0.71 + 0.089 * (double)var20));
                     int var22 = (var15 >> var20 & 1) + 1;

                     for (int var23 = 0; var23 < var22; var23++) {
                        double var24 = var22 != 1 && var23 != 0 ? 0.022 : -0.162;
                        double var26 = var22 != 1 && var23 != 1 ? -0.022 : 0.162;
                        Vec3 var28 = SungFX.along(var21, var19, (double)var12 * var24);
                        Vec3 var29 = SungFX.along(var21, var19, (double)var12 * var26);
                        var8.solid(
                           SungFX.along(var28, var18, 0.017 * (double)var12),
                           SungFX.along(var29, var18, 0.017 * (double)var12),
                           SungFX.along(var29, var18, -0.017 * (double)var12),
                           SungFX.along(var28, var18, -0.017 * (double)var12),
                           var15 % 2 == 1 ? var4 : 16776175,
                           0.87F * var11
                        );
                     }
                  }
               }
            }

            if (var6) {
               for (int var30 = 0; var30 < 2; var30++) {
                  double var31 = var30 == 0 ? (double)var10 * 5.7 : 1.5 + (double)(var10 * 20.0F);
                  Vec3 var32 = SungFX.along(var0, mix(var2, var7, -var31), (double)var12 * (var30 == 0 ? 0.45 : 0.76));
                  var8.ribbon(CineFX.STREAK, var0, var32, var12 * 0.05F, var12 * 0.01F, var4, var11, var11);
               }

               var8.board(CineFX.FLARE, var0, var12 * 0.27F, -var13, 16776175, var11);
            }
         }
      );
   }

   static void blade(Vec3 var0, Vec3 var1, Vec3 var2, int var3, int var4, int var5, float var6) {
      Vec3 var7 = var1.subtract(var0).normalize();
      Vec3 var8 = var7.cross(var2).cross(var7).normalize();
      CineFX.add(
         var4 + var5 + 4,
         (var8x, var9) -> {
            float var10 = var9 - (float)var4;
            if (!(var10 < 0.0F)) {
               float var11 = clamp(var10 / (float)var5);
               float var12 = clamp(var10 * 0.68F + 0.07F) * clamp(((float)(var5 + 4) - var10) * 0.25F);
               Vec3 var13 = var0.lerp(var1, (double)(var11 * var11));
               Vec3 var14 = SungFX.along(var13, var7, -1.3 * (double)var6);
               Vec3 var15 = SungFX.along(var13, var7, -0.34 * (double)var6);
               Vec3 var16 = SungFX.along(var15, var8, 0.083 * (double)var6);
               Vec3 var17 = SungFX.along(var15, var8, -0.083 * (double)var6);
               var8x.ribbon(CineFX.GLOW, var14, var13, var6 * 0.33F, var6 * 0.14F, var3, var12 * 0.92F, var12 * 0.89F);
               var8x.solid(var13, var16, SungFX.along(var14, var8, 0.06 * (double)var6), var14, 16776175, var12);
               var8x.solid(var13, var14, SungFX.along(var14, var8, -0.06 * (double)var6), var17, var3, var12);
               var8x.ribbon(
                  CineFX.STREAK, SungFX.along(var14, var7, -0.5 * (double)var6), var14, 0.038F * var6, 0.066F * var6, 16776175, var12, var12
               );
               var8x.ribbon(
                  CineFX.STREAK,
                  SungFX.along(var14, var8, -0.28 * (double)var6),
                  SungFX.along(var14, var8, 0.28 * (double)var6),
                  0.053F * var6,
                  0.053F * var6,
                  var3,
                  var12,
                  var12
               );
               var8x.ribbon(CineFX.STREAK, var0, var14, 0.024F, 0.108F * var6, var3, 0.025F * var12, 0.85F * var12);
               var8x.board(CineFX.FLARE, var13, 0.39F * var6, var11 * 1.6F, 16776175, var12 * 0.85F);
            }
         }
      );
   }

   static void rain(S var0, Vec3 var1, int var2, int var3, boolean var4) {
      for (int var5 = 0; var5 < var2; var5++) {
         double var6 = (Math.PI * 2) * (double)var5 / (double)var2;
         Vec3 var8 = mix(var0.side, var0.way, var6);
         Vec3 var9 = SungFX.along(var1, var8, var4 ? 1.3 + (double)(var5 % 3) * 0.73 : 0.2 + (double)(var5 % 3) * 0.27);
         Vec3 var10 = SungFX.along(var1, var8, var4 ? 3.5 : 1.1).add(0.0, 4.85 + (double)(var5 % 3) * 0.7, 0.0);
         blade(var10, var9, var0.side, var3, var5 % 4, 5, 1.14F);
      }
   }

   static void burst(Vec3 var0, Vec3 var1, int var2, float var3) {
      CineFX.shock(var0, var1, var3 * 2.04F, 9, 16776175, var2);
      Hit.star(var0, var1, 0.79F * var3, 6, 8, var2);

      for (int var4 = 0; var4 < CineFX.amount((double)(11.0F * var3)); var4++) {
         Vec3 var5 = CineFX.ball().normalize().scale((double)var3 * (0.22 + 0.018 * (double)(var4 % 7)));
         CineFX.spark(var0, var5, 0.045F, 5.0F, 7 + var4 % 6, var4 % 3 == 0 ? 16776175 : var2, 0.006F);
      }
   }

   static void beam(Vec3 var0, Vec3 var1, float var2, int var3, int var4) {
      CineFX.add(var4, (var5, var6) -> {
         float var7 = var6 / (float)var4;
         float var8 = 1.0F - var7;
         Vec3 var9 = var0.lerp(var1, (double)clamp(var6 * 0.7F + 0.14F));
         var5.ribbon(CineFX.GLOW, var0, var9, var2 * var8, var2 * 0.75F * var8, var3, 0.89F * var8, var8);
         var5.ribbon(CineFX.STREAK, var0, var9, var2 * 0.19F * var8, var2 * 0.09F * var8, 16776175, var8, var8);
         var5.board(CineFX.FLARE, var9, var2 * var8, var7 * 5.0F, var3, var8);
      });
   }

   static void strike(S var0, int var1, boolean var2, float var3) {
      float var4 = var2 ? var3 * 1.25F : var3;
      if (Wang.armed(var0.f)) {
         SungFX.swing(var0, (char)(var2 ? 'O' : (var1 % 2 == 0 ? 'R' : 'L')), var4, 0.0F, 0.0, null);
      } else {
         Vec3 var5 = var0.p(0.97, 1.13, (double)(var1 % 2 == 0 ? 1 : -1) * 0.2);
         CineFX.shock(var5, var0.way, var4, 5, 16776175, Wang.color(var0.f));
         Hit.lines(var5, var0.way, var4 * 0.78F, 7, Wang.color(var0.f));
         if (var2) {
            burst(var0.p(1.46, 1.2, 0.0), var0.way, Wang.color(var0.f), var4);
         }
      }
   }

   static void special(S var0, int var1, boolean var2) {
      int var3 = var0.f;
      int var4 = Wang.color(var3);
      Vec3 var5 = var0.p(0.18, 1.08, 0.0);
      if (var1 == 2) {
         if (var3 == 64 || var3 == 68) {
            seal(var0.p(1.0, 1.23, 0.0), var0.way, var0.side, var2 ? 1.84F : 0.91F, var4, var2 ? 20 : 12, var3 == 68);
         }

         if (var2 || var3 >= 66) {
            seal(var0.p(0.0, 0.085, 0.0), Y, var0.side, var2 ? 3.05F : 1.55F, var4, var2 ? 30 : 15, false);
         }

         if (var3 == 65 || var3 == 67) {
            for (int var6 = -2; var6 <= 2; var6++) {
               if (var6 != 0) {
                  blade(
                     var0.p(-0.6, 1.5 + (double)Math.abs(var6) * 0.44, (double)var6 * 0.55),
                     var0.p(2.5, 1.24, (double)var6 * 0.22),
                     var0.side,
                     var4,
                     Math.abs(var6),
                     8,
                     0.72F
                  );
               }
            }
         }
      }

      if (var3 == 67 && var2 && (var1 == 6 || var1 == 13 || var1 == 21)) {
         rain(var0, var0.there(15.0, 6.0), 10, var4, true);
      }

      if (var3 == 68 && var2 && var1 == 11) {
         seal(var0.p(0.0, 0.06, 0.0), Y, var0.side, 9.2F, var4, 23, true);
         seal(var0.p(0.0, 4.15, 0.0), Y, var0.side, 4.3F, var4, 20, false);

         for (LivingEntity var7 : var0.around(11.0).stream().limit(12L).toList()) {
            seal(var7.position().add(0.0, 0.7, 0.0), Y, var0.side, 0.93F, var4, 17, true);
         }
      }

      if (var2 ? var1 == 13 || var1 == 20 || var1 == 28 : var1 == 11) {
         boolean var13 = var1 == 28 || !var2;
         float var14 = var2 ? (var13 ? 1.78F : 1.25F) : 1.09F;
         Vec3 var8 = var0.there((double)Wang.REACH[var3 - 63], 3.25).add(0.0, 1.04, 0.0);
         switch (var3) {
            case 63:
               strike(var0, var1, var13, var14);

               for (int var18 = 0; var18 < 3; var18++) {
                  CineFX.shock(var0.p(1.2 + (double)var18 * 1.24, 1.08, 0.0), var0.way, var14 * (1.43F + (float)var18 * 0.39F), 7 + var18 * 2, 16776175, var4);
               }

               beam(var5, var8, var14 * 0.48F, var4, 6);
               break;
            case 64:
               seal(var8, Y, var0.side, var14 * 1.8F, var4, 12, false);

               for (int var17 = 0; var17 < 6; var17++) {
                  Vec3 var20 = SungFX.along(var8, mix(var0.side, var0.way, Math.PI * (double)var17 / 3.0), 1.25).add(0.0, -1.0, 0.0);
                  beam(var20, var20.add(0.0, 2.5, 0.0), 0.34F, var4, 9);
               }

               if (var13) {
                  burst(var8, Y, var4, var14);
               }
               break;
            case 65:
               Vec3 var16 = var0.end(18.0);
               beam(var5, var16, var14 * 0.76F, var4, 10);
               blade(var5, var16, var0.side, var4, 0, 3, var14);
               SungFX.crescent(var0, 17.0, 1.54F * var14, var1 == 20 ? -0.36 : 0.43, 8);
               if (var13) {
                  burst(var8, var0.way, var4, var14);
               }
               break;
            case 66:
               burst(var5, Y, var4, var14 * 1.33F);

               for (int var15 = 0; var15 < 6; var15++) {
                  Vec3 var19 = mix(var0.way, var0.side, (double)var15 * Math.PI / 3.0 + (double)var1 * 0.19);
                  Vec3 var11 = var0.p(0.0, 0.075, 0.0);
                  SungFX.rift(var11, var19, var14 * 3.59F, 12, var3, (float)(var15 % 2));
                  SungFX.bolt(var5, SungFX.along(var11, var19, (double)var14 * 2.25), var4, 0.19F * var14, 6);
               }
               break;
            case 67:
               SungFX.swing(var0, 'W', 1.5F, 0.0F, 0.22, null);
               if (!var2) {
                  rain(var0, var0.at, 12, var4, true);
               }

               if (var13) {
                  seal(var8, Y, var0.side, 3.5F, var4, 11, false);
                  burst(var8, Y, var4, var14);
               }
               break;
            case 68:
               if (!var2) {
                  seal(var0.p(0.0, 0.09, 0.0), Y, var0.side, 6.9F, var4, 12, true);
               }

               if (var13 && var2) {
                  beam(var5.add(0.0, 9.0, 0.0), var5, 1.74F, var4, 13);
               }

               CineFX.shock(var5, Y, var13 ? 9.5F : 5.8F, 13, 16776175, var4);

               for (int var9 = 0; var9 < 8; var9++) {
                  Vec3 var10 = SungFX.along(var5, mix(var0.way, var0.side, (double)var9 * Math.PI / 4.0), 6.8);
                  if (var13 && var2) {
                     beam(var5, var10, 0.38F, var4, 8);
                  } else {
                     blade(var10, var5, Y, var4, 0, 5, 0.64F);
                  }
               }
         }
      }
   }

   static void at(S var0, String var1, int var2) {
      if (var2 >= 0 && !CineFX.capturing()) {
         int var3 = var0.f;
         int var4 = Wang.color(var3);
         if ((var1.startsWith("dodge") || var1.equals("dash") || var1.equals("lunge")) && var2 >= 1 && var2 <= 6 && var2 % 2 == 1) {
            if (!var0.own) {
               CineFX.ghost(var0.e, null, 6, var4, 0.32F);
            }

            for (byte var5 = -1; var5 <= 1; var5 += 2) {
               beam(var0.p(-1.29, 0.8, (double)var5 * 0.32), var0.p(0.14, 0.86, (double)var5 * 0.32), 0.17F, var4, 4);
            }
         }

         switch (var1) {
            case "shift":
               if (var2 == 2) {
                  seal(var0.p(0.0, 0.067, 0.0), Y, var0.side, 1.85F, var4, 24, false);
               }

               if (var2 == 9 && var3 != 63) {
                  seal(var0.p(-0.57, 1.25, 0.0), var0.way, var0.side, 1.38F, var4, 16, var3 == 68);
               }

               if (var2 == 12 && Wang.armed(var3)) {
                  for (int var12 = 0; var12 < 6; var12++) {
                     Vec3 var14 = SungFX.along(var0.at, mix(var0.way, var0.side, Math.PI * (double)var12 / 3.0), 1.32);
                     blade(var14, var14.add(0.0, 2.62, 0.0), var0.side, var4, var12 % 3, 7, 0.83F);
                  }
               }

               if (var2 == 19) {
                  CineFX.shock(var0.p(0.0, 0.28, 0.0), Y, 3.2F, 10, 16776175, var4);

                  for (int var13 = 0; var13 < 15; var13++) {
                     CineFX.spark(
                        SungFX.along(var0.at, mix(var0.side, var0.way, (double)var13 * 2.4), 0.76),
                        new Vec3(0.0, 0.12 + 0.025 * (double)(var13 % 4), 0.0),
                        0.04F,
                        6.0F,
                        12,
                        var4,
                        -0.007F
                     );
                  }
               }
               break;
            case "guard":
            case "parry":
               if (var2 == 1) {
                  seal(var0.p(0.83, 1.15, 0.0), var0.way, var0.side, var1.equals("guard") ? 0.74F : 1.16F, var4, 9, false);
               }
               break;
            case "ultimate":
            case "signature":
               special(var0, var2, var1.equals("ultimate"));
               break;
            case "slash1":
            case "slash2":
            case "slash3":
            case "slash4":
            case "slash5":
            case "counter":
            case "lunge":
            case "smash":
               byte var11 = switch (var1) {
                  case "slash1", "slash2" -> 4;
                  case "slash3", "counter" -> 7;
                  case "slash4" -> 5;
                  case "slash5" -> 9;
                  case "smash" -> 13;
                  default -> 6;
               };
               if (var2 == var11 - 1) {
                  strike(var0, var11 + var1.charAt(var1.length() - 1), var11 >= 9, var11 == 13 ? 1.32F : 0.86F);
               }

               if (var2 == 13 && var1.equals("smash")) {
                  SungFX.rift(var0.p(1.0, 0.08, 0.0), var0.way, 4.45F, 11, var3, 0.0F);
               }
               break;
            case "cross":
               if (var2 == 6 || var2 == 12) {
                  strike(var0, var2 / 6, var2 == 12, 1.14F);
               }
               break;
            case "flurry":
               if (var2 >= 3 && var2 <= 18 && var2 % 3 == 0) {
                  strike(var0, var2, var2 == 18, 0.86F);
               }
               break;
            case "burst":
               if (var2 == 6 || var2 == 12 || var2 == 18) {
                  CineFX.shock(var0.eye(), Y, var2 == 18 ? 5.9F : 3.8F, 9, 16776175, var4);
                  if (Wang.armed(var3)) {
                     SungFX.swing(var0, 'W', 1.18F, 0.0F, 0.1 * (double)var2, null);
                  } else {
                     seal(var0.p(0.0, 0.1, 0.0), Y, var0.side, 1.0F + (float)var2 * 0.21F, var4, 10, false);
                  }
               }
               break;
            case "wave":
               if (var2 == 8) {
                  if (Wang.armed(var3)) {
                     SungFX.crescent(var0, 18.0, 1.94F, 0.24, 8);
                  } else {
                     seal(var0.p(1.0, 1.15, 0.0), var0.way, var0.side, 0.87F, var4, 8, false);
                     beam(var0.eye(), var0.end(var3 == 63 ? 10.0 : 13.0), 0.87F, var4, 8);
                  }
               }
               break;
            case "grip":
               if (var2 == 6) {
                  Vec3 var10 = var0.there(14.0, 5.0).add(0.0, 1.0, 0.0);
                  beam(var10, var0.eye(), 0.42F, var4, 7);
                  seal(var10, Y, var0.side, 1.0F, var4, 8, false);
               }

               if (var2 == 10) {
                  strike(var0, var2, true, 0.98F);
               }
               break;
            case "execution":
               int[] var7 = Sung.BEATS[Wang.idx(var3)];

               for (int var8 = 0; var8 < var7.length; var8++) {
                  if (var2 == var7[var8] - 1) {
                     boolean var9 = var8 == var7.length - 1;
                     strike(var0, var8, var9, 1.23F);
                     if (var9) {
                        special(var0, 28, true);
                     } else if (var8 == 0) {
                        seal(var0.p(1.0, 0.11, 0.0), Y, var0.side, 2.6F, var4, var7[var7.length - 1], var3 == 68);
                     }
                  }
               }
         }
      }
   }
   static void event(Denji.Impact e) {}
}
