package dev.rev.denji;

import dev.rev.denji.CineFX.Brush;
import dev.rev.denji.IchigoFX.Ink;
import dev.rev.denji.IchigoFX.Paint;
import dev.rev.denji.Strike.S;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class GarouFX {
   static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   static final int PEARL = 15990271;
   static final int[] SHADE = new int[]{1197211, 9704242, 8927018, 741998, 3478423, 9377579, 6818121, 2627669};
   static final Map<LivingEntity, Integer> echoes = new WeakHashMap<>();
   static final Map<LivingEntity, Integer> copies = new WeakHashMap<>();

   static float cap(double var0) {
      return (float)Math.max(0.0, Math.min(1.0, var0));
   }

   static double rand(int var0) {
      double var1 = Math.sin((double)var0 * 152.261 + 19.187) * 4711.439;
      return var1 - Math.floor(var1);
   }

   static Vec3 off(Vec3 var0, Vec3 var1, double var2) {
      return var0.add(var1.scale(var2));
   }

   static Vec3 axis(Vec3 var0) {
      return Math.abs(var0.y) > 0.965 ? new Vec3(1.0, 0.0, 0.0) : var0.cross(UP).normalize();
   }

   static Vec3 loc(Vec3 var0, Vec3 var1, Vec3 var2, double var3, double var5) {
      return off(off(var0, var1, var5 * Math.cos(var3)), var2, var5 * Math.sin(var3));
   }

   static void edge(Brush var0, Vec3 var1, Vec3 var2, float var3, float var4, int var5, float var6) {
      var0.ribbon(Paint.PEN, var1, var2, var3, var4, var5, 0.82F * var6, 0.9F * var6);
      var0.ribbon(CineFX.GLOW, var1, var2, var3 * 3.8F, var4 * 3.8F, var5, 0.6F * var6, 0.75F * var6);
      var0.ribbon(CineFX.STREAK, var1, var2, 0.45F * var3, 0.42F * var4, 15990271, 0.83F * var6, var6);
   }

   static void spray(Vec3 var0, Vec3 var1, float var2, int var3, int var4, int var5) {
      Vec3 var6 = axis(var1);
      Vec3 var7 = var6.cross(var1);

      for (int var8 = 0; var8 < var4; var8++) {
         Vec3 var9 = loc(var1.scale(rand(var8 - var5) * 0.5 - 0.17), var6, var7, (double)var8 * 2.4 + (double)var5, 0.065 + 0.36 * rand(var8 + var5));
         CineFX.spark(
            var0, var9.scale((double)var2), 0.016F + 0.035F * (float)rand(var8 + 28), 0.24F * var2, 5 + var8 % 7, var8 % 3 == 1 ? 15990271 : var3, 0.018F
         );
      }
   }

   static void stream(Vec3 var0, Vec3 var1, Vec3 var2, int var3, float var4, float var5, int var6, int var7, int var8) {
      int var9 = Garou.color(var3);
      int var10 = SHADE[var3 - 90];
      Vec3 var11 = off(var2.scale(Math.cos((double)var5)), UP, Math.sin((double)var5));
      Vec3 var12 = var1.cross(var11).normalize();
      CineFX.add(
         var7,
         (var10x, var11x) -> {
            float var12x = cap((double)(var11x / (float)var7));
            float var13 = 1.0F - (float)Math.pow((double)(1.0F - cap((double)var12x * 1.75)), 2.0);
            float var14 = cap(((double)var12x - 0.16) / 0.84);
            float var15 = cap((double)(1.0F - var12x) * 2.2);
            double var16 = (double)var4 * (0.81 + 0.27 * (double)var12x);
            Vec3 var18 = null;
            Vec3 var19 = null;
            Vec3 var20 = null;

            for (int var21 = 0; var21 <= 23; var21++) {
               double var22 = (double)var21 / 23.0;
               double var24 = (double)var14 + (double)(var13 - var14) * var22;
               double var26 = (double)var6 * (var24 - 0.53) * (var8 == 2 ? 5.7 : 3.82);
               double var28 = var16 * (0.87 + 0.14 * Math.sin(var24 * 2.8) + 0.036 * Math.sin(var24 * 10.7 + (double)var8));
               float var30 = (float)Math.pow(Math.max(0.0, Math.sin(Math.PI * var22)), 0.7);
               float var31 = var30 * var4 * (var8 == 1 ? 0.115F : 0.19F) * (1.0F - var12x * 0.45F);
               Vec3 var32 = off(var0, var12, (double)var4 * (0.06 * Math.sin(var24 * 5.4) + (double)var8 * 0.035));
               Vec3 var33 = loc(var32, var1, var11, var26, var28);
               Vec3 var34 = loc(var32, var1, var11, var26, var28 - (double)var31);
               Vec3 var35 = loc(
                  off(var32, var12, 0.035 * Math.sin(19.0 * var24 - (double)var11x * 0.32)), var1, var11, var26, var28 + (double)var31 * 0.27 + 0.03
               );
               if (var18 != null) {
                  var10x.solid(var19, var18, var33, var34, var10, 0.6F * var15 * var30);
                  var10x.solid(var18, var20, var35, var33, var9, 0.44F * var15 * var30);
                  float var36 = 0.004F + var30 * var4 * 0.029F;
                  edge(var10x, var18, var33, var36, var36, var9, var15);
                  var10x.ribbon(Paint.PEN, var20, var35, 0.009F, 0.011F, 15990271, var30 * var15, var30 * var15);
                  if (var21 % 4 == 0 && (double)var12x < 0.8) {
                     var10x.board(CineFX.FLARE, var35, var36 * 3.7F, var11x + (float)var21, var9, 0.76F * var15 * var30);
                  }
               }

               var18 = var33;
               var19 = var34;
               var20 = var35;
            }
         }
      );
   }

   static void halo(Vec3 var0, Vec3 var1, float var2, int var3, int var4, boolean var5) {
      Vec3 var6 = var1.normalize();
      Vec3 var7 = axis(var6);
      Vec3 var8 = var7.cross(var6).normalize();
      CineFX.add(
         var3,
         (var8x, var9) -> {
            float var10 = cap((double)(var9 / (float)var3));
            float var11 = cap((double)(6.0F * var10)) * cap((double)(4.0F * (1.0F - var10)));
            float var12 = var2 * (float)Math.pow(Math.max(0.0, Math.sin((double)var10 * Math.PI)), 0.36);
            var8x.disc(CineFX.RING, var0, var6, 2.0F * var12, var9 * 0.052F, var4, 0.83F * var11);
            Vec3 var13 = null;

            for (int var14 = 0; var14 <= 36; var14++) {
               double var15 = Math.PI * (double)var14 / 18.0;
               Vec3 var17 = loc(var0, var7, var8, var15, (double)var12 * (0.967 + 0.028 * Math.sin(var15 * 4.0 - (double)var9 * 0.7)));
               if (var13 != null) {
                  if (var5) {
                     var8x.solid(var0, var13, var17, var0, 591906, 0.89F * var11);
                  }

                  edge(var8x, var13, var17, 0.025F * var12, 0.03F * var12, var14 % 5 == 0 ? 16750053 : var4, var11);
                  if (var14 % 3 == 1) {
                     var8x.board(
                        CineFX.FLARE,
                        loc(var0, var7, var8, var15 + (double)var9 * 0.105, (double)var12 * (1.1 + 0.09 * Math.cos((double)var14))),
                        0.11F * var12,
                        var9 * 0.13F,
                        15990271,
                        0.79F * var11
                     );
                  }
               }

               var13 = var17;
            }

            if (var5) {
               for (int var18 = 0; var18 < 28; var18++) {
                  Vec3 var19 = loc(var0, var7, var8, (double)var18 * 2.39 + (double)var9 * 0.033, (double)var12 * (0.1 + 0.81 * rand(var18)));
                  var8x.board(CineFX.FLARE, off(var19, var6, -0.018), var12 * (0.04F + 0.073F * (float)rand(var18 + 48)), (float)var18 * 0.6F, var4, var11);
               }
            }
         }
      );
   }

   static void galaxy(Vec3 var0, int var1, int var2, float var3) {
      CineFX.add(
         var2,
         (var4, var5) -> {
            float var6 = cap((double)(var5 / (float)var2));
            float var7 = cap((double)(var6 * 7.0F)) * cap((double)((1.0F - var6) * 3.0F));

            for (int var8 = 0; var8 < 58; var8++) {
               double var9 = (0.5 + 2.0 * rand(var8 + 27)) * (double)var3 * (1.17 - 0.45 * Math.sin((double)var6 * Math.PI));
               double var11 = (double)var8 * 2.399 + (double)var5 * 0.078;
               Vec3 var13 = var0.add(
                  Math.cos(var11) * var9, ((double)(var8 * 37 % 58) / 58.0 - 0.34) * 2.67 * (double)var3 + (double)var6 * 0.85, Math.sin(var11) * var9
               );
               float var14 = var3 * (0.042F + (float)rand(var8) * 0.144F);
               var4.board(CineFX.GLOW, var13, var14 * 2.0F, 0.0F, var8 % 3 == 1 ? 15745279 : var1, 0.63F * var7);
               var4.board(CineFX.FLARE, var13, var14, (float)var8 + var5 * 0.036F, 15990271, var7);
               if (var8 % 6 == 1) {
                  var4.ribbon(
                     CineFX.STREAK, var13, var13.add(Math.sin(var11) * 0.27, 0.05, -Math.cos(var11) * 0.27), 0.015F, 0.0F, var1, 0.82F * var7, 0.0F
                  );
               }
            }
         }
      );
   }

   static void beam(Vec3 var0, Vec3 var1, int var2, float var3, int var4, boolean var5) {
      Vec3 var6 = var1.subtract(var0).normalize();
      Vec3 var7 = axis(var6);
      Vec3 var8 = var7.cross(var6).normalize();
      if (!(var6.length() < 0.1)) {
         CineFX.add(
            var4,
            (var9x, var10) -> {
               float var11 = cap((double)(var10 / (float)var4));
               float var12 = cap((double)var11 * 4.3);
               float var13 = cap((double)(1.0F - var11) * 1.66);
               float var14 = var3 * (0.47F + 0.53F * var13);
               Vec3 var15 = var0.lerp(var1, (double)var12);
               Vec3 var16 = var0.lerp(var15, var5 ? 0.0 : (double)cap(((double)var11 - 0.23) * 1.54));
               var9x.ribbon(CineFX.GLOW, var16, var15, var14 * 7.0F, var14 * 5.0F, var2, 0.88F * var13, 0.71F * var13);
               edge(var9x, var16, var15, var14 * 1.45F, var14 * 0.85F, var2, var13);
               var9x.ribbon(Paint.PEN, var16, var15, 0.46F * var14, 0.33F * var14, 15990271, var13, var13);

               for (int var17 = 0; var17 < (var5 ? 4 : 2); var17++) {
                  Vec3 var18 = null;

                  for (int var19 = 0; var19 <= 23; var19++) {
                     double var20 = (double)var19 / 23.0;
                     double var22 = var20 * (double)(var5 ? 17 : 10) + (double)var17 * (var5 ? 1.57 : Math.PI) - (double)var10 * 0.64;
                     Vec3 var24 = loc(
                        var16.lerp(var15, var20), var7, var8, var22, (double)var14 * (0.56 + 0.53 * Math.sin(Math.PI * var20) + 0.3 * rand(var19))
                     );
                     if (var18 != null) {
                        var9x.ribbon(CineFX.STREAK, var18, var24, var14 * 0.091F, var14 * 0.11F, var17 % 2 == 1 ? var2 : 15990271, var13, var13);
                     }

                     var18 = var24;
                  }
               }

               var9x.board(CineFX.FLARE, var15, var14 * 3.3F, var10 * 0.14F, 15990271, var13);
               var9x.disc(CineFX.RING, var16.lerp(var15, (double)var11), var6, 4.42F * var14, var10 * 0.31F, 15990271, var13);
            }
         );
         if (var5) {
            halo(var0, var6, 1.2F, var4, var2, false);
            halo(var1, var6, 1.96F, var4, var2, false);

            for (int var9 = 0; var9 < 3; var9++) {
               SungFX.bolt(var0, loc(var1, var7, var8, 2.1 * (double)var9, 1.2), var9 == 0 ? 16746984 : var2, 0.065F, var4 - 3 + var9);
            }
         }
      }
   }

   static void crack(Vec3 var0, int var1, float var2) {
      Vec3 var3 = var0.add(0.0, 0.081, 0.0);
      CineFX.shock(var3, UP, var2 * 1.68F, 10, 15990271, var1);

      for (int var4 = 0; var4 < 7; var4++) {
         double var5 = (double)var4 * 2.39;
         SungFX.rift(
            var3, new Vec3(Math.cos(var5), 0.0, Math.sin(var5)), var2 * (float)(0.65 + 0.32 * rand(var4)), 13, 95, (float)(var4 % 3) * 0.72F
         );
      }
   }

   static void blow(Vec3 var0, Vec3 var1, int var2, int var3) {
      Vec3 var4 = var1.normalize();
      if (var4.length() < 0.5) {
         var4 = UP;
      }

      float var5 = var2 >= 3 ? 1.37F : (var2 == 2 ? 0.96F : 0.67F);
      int var6 = Garou.color(var3);
      spray(var0, var4, var5, var6, var2 >= 3 ? 23 : 10, var2 + var3);
      CineFX.shock(var0, var4, 1.19F * var5, 7, 15990271, var6);
      CineFX.add(6, (var4x, var5x) -> {
         float var6x = cap((double)(1.0F - var5x / 6.0F));
         var4x.board(CineFX.FLARE, var0, 1.16F * var5 * var6x, (float)var2 * 0.77F, var6, var6x);
         var4x.board(CineFX.FLARE, var0, 0.69F * var5 * var6x, (float)var2 * 1.3F, 15990271, var6x);
      });
      if (var2 >= 3) {
         CineFX.cone(var0, var4, var5, SungView.ink(var3));
         if (var3 == 97) {
            galaxy(var0, var6, 11, 0.84F);
         } else if (var3 == 95) {
            crack(var0.add(0.0, -0.91, 0.0), var6, 2.2F);
         }
      }
   }

   static void presence(LivingEntity var0, int var1, boolean var2) {
      if (!var2 && var1 >= 94) {
         Vec3 var3 = var0.position().add(0.0, 1.1, 0.0);
         if (var1 == 97 && var0.tickCount % 7 == 0) {
            galaxy(var3, Garou.color(var1), 9, 0.48F);
         }

         if (var0.tickCount % 3 == 0) {
            CineFX.spark(var3, new Vec3(0.0, 0.125, 0.025), 0.032F, 0.19F, 8, Garou.color(var1), -0.004F);
         }
      }
   }

   static boolean event(Denji.Impact var0) {
      if (var0.power() < 240 || var0.power() > 243) {
         return false;
      } else if (Client.MC.level == null) {
         return true;
      } else {
         if ((var0.power() == 240 || var0.power() == 243)
            && Client.MC.player != null
            && Client.MC.player.getId() == var0.actor()) {
            copies.put(Client.MC.player, var0.seed());
         }

         if (var0.power() == 243) {
            return true;
         } else {
            int var1 = var0.seed() >>> 8;
            int var2 = var1 == 0 ? 12255195 : Ichigo.color(var1);
            Vec3 var3 = var0.position();
            Vec3 var4 = var0.direction();
            if (var0.power() == 240) {
               CineFX.shock(var3, var4, 0.9F, 8, var2, 15990271);
               spray(var3, var4, 0.49F, var2, 7, var1);
            }

            if (var0.power() == 241) {
               if (Client.MC.level.getEntity(var0.actor()) instanceof LivingEntity var5) {
                  echoes.put(var5, var5.tickCount + 21);
               }

               halo(var3, var4, 0.85F, 10, var2, false);
               galaxy(var3, var2, 9, 0.51F);
            }

            if (var0.power() == 242) {
               int var8 = var0.seed() & 0xFF;
               Denji.Move var9 = Denji.Move.values()[var8];
               switch (var9) {
                  case WAVE:
                  case CROSS:
                  case CERO:
                  case SAW_THROW:
                     float var7 = var9 == Denji.Move.CERO ? 25.0F : 12.0F;
                     beam(
                        var3,
                        off(var3, var4, (double)var7),
                        var2,
                        var9 == Denji.Move.CERO ? 0.63F : 0.28F,
                        12,
                        var9 == Denji.Move.CERO
                     );
                     if (var9 == Denji.Move.CROSS) {
                        CineFX.shock(off(var3, var4, 3.0), var4, 2.9F, 9, var2, 15990271);
                     }
                     break;
                  case BURST:
                  case CYCLONE:
                     CineFX.shock(var3, UP, 8.0F, 12, 15990271, var2);
                     spray(var3, UP, 1.82F, var2, 23, var8);
                     break;
                  case GRIP:
                  case HOOK:
                     beam(off(var3, var4, 8.0), var3, var2, 0.23F, 7, false);
                     break;
                  default:
                     CineFX.cone(var3, var4, 1.6F, new Ink(1253684, var2, var2, 15990271, var2));
                     spray(var3, var4, 1.44F, var2, 18, var1);
               }
            }

            return true;
         }
      }
   }

   static void at(S var0, String var1, int var2) {
      if (var2 >= 0 && !CineFX.capturing()) {
         int var3 = var0.f;
         int var4 = var3 - 90;
         int var5 = Garou.color(var3);
         Vec3 var6 = var0.p(0.2, 1.17, 0.0);
         Vec3 var7 = var0.p(0.66, 1.16, 0.0);
         Vec3 var8 = var0.way;
         Vec3 var9 = var0.side;
         if (var2 % 3 == 0) {
            presence(var0.e, var3, var0.own);
         }

         if (var1.startsWith("shift")) {
            if (var2 == 2) {
               CineFX.shock(var0.at, UP, 2.1F, 13, var5, 15990271);
               if (var4 == 7) {
                  galaxy(var6, var5, 31, 1.7F);
               }
            }

            if (var2 == 8 || var2 == 14 || var2 == 19) {
               stream(var6, var8, var9, var3, 1.08F + 0.044F * (float)var2, 0.052F * (float)(var2 - 11), var2 == 14 ? -1 : 1, 10, 2);
               if (var4 >= 4) {
                  halo(var0.p(-0.37, 1.26, 0.0), var8, 0.3F + (float)var2 * 0.065F, 9, var5, var4 == 7);
               }
            }

            if (var2 == 22) {
               blow(var6, UP, 3, var3);
               CineFX.shock(var0.at, UP, 5.1F, 14, var5, 15990271);
               if (var4 == 5) {
                  crack(var0.at, var5, 3.6F);
               }
            }
         } else {
            if ((var1.startsWith("dodge") || var1.equals("dash") || var1.equals("lunge")) && (var2 == 1 || var2 == 4 || var2 == 6)) {
               if (!var0.own) {
                  CineFX.ghost(var0.e, null, 6, var5, 0.35F);
               }

               Vec3 var10 = var0.e.getDeltaMovement().normalize();
               if (var10.length() < 0.1) {
                  var10 = var8;
               }

               for (byte var11 = -1; var11 <= 1; var11 += 2) {
                  beam(var0.p(-0.13, 0.85, 0.34 * (double)var11), off(var0.p(0.0, 0.89, 0.37 * (double)var11), var10, -1.25), var5, 0.062F, 4, false);
               }

               if (var2 == 1 && var3 == 97) {
                  halo(var6, var8, 0.94F, 8, var5, true);
               }
            }

            if (!var1.equals("guard") && !var1.equals("parry")) {
               if (!var1.equals("signature") || echoes.getOrDefault(var0.e, -1) < var0.e.tickCount) {
                  if (var1.equals("execution")) {
                     int[] var22 = Sung.BEATS[Garou.idx(var3)];

                     for (int var26 = 0; var26 < var22.length; var26++) {
                        if (var2 == var22[var26] - 1) {
                           boolean var29 = var26 == var22.length - 1;
                           Vec3 var31 = var0.there(10.0, 2.8);
                           stream(
                              var6,
                              var8,
                              var9,
                              var3,
                              var29 ? 2.18F : 1.29F,
                              (float)Math.sin((double)var26 * 1.6 + (double)var4),
                              var26 % 2 == 0 ? 1 : -1,
                              6,
                              var4 % 3
                           );
                           if (!var0.own) {
                              CineFX.ghost(var0.e, null, 5, var5, 0.3F);
                           }

                           if (var29) {
                              if (var3 == 97) {
                                 beam(var7, var31, var5, 0.75F, 12, true);
                              } else if (var3 == 95) {
                                 crack(var0.at, var5, 4.4F);
                              } else {
                                 CineFX.shock(var31, var8, 4.2F, 12, 15990271, var5);
                              }
                           } else if (var3 == 97 || var3 == 94) {
                              halo(var31, var8, 0.8F, 6, var5, false);
                           }
                        }
                     }
                  } else {
                     byte var21 = switch (var1) {
                        case "slash1", "slash2" -> 4;
                        case "slash3", "counter" -> 7;
                        case "slash4" -> 5;
                        case "slash5", "wave" -> 9;
                        case "smash" -> 13;
                        case "lunge" -> 6;
                        default -> -10;
                     };
                     if (var2 == var21 - 2) {
                        boolean var23 = var1.equals("slash2") || var1.equals("slash4");
                        stream(
                           var6,
                           var8,
                           var9,
                           var3,
                           var21 > 7 ? 1.72F : 1.29F,
                           var1.equals("smash") ? -1.35F : (var1.equals("slash3") ? 1.2F : (var23 ? 0.38F : -0.48F)),
                           var23 ? -1 : 1,
                           7,
                           var4 == 0 ? 0 : 1
                        );
                     }

                     if (var1.equals("smash") && var2 == 13) {
                        if (var4 == 5) {
                           crack(var0.p(2.0, 0.0, 0.0), var5, 3.2F);
                        } else {
                           CineFX.cone(var7, var8, 1.56F, var0.ink);
                        }
                     }

                     if (var1.equals("wave") && var2 == 9) {
                        beam(var7, var0.end(Garou.REACH[var4]), var5, var4 == 7 ? 0.41F : 0.24F, 10, false);
                        if (var4 == 0 || var4 == 3) {
                           stream(var0.p(1.42, 1.3, 0.0), var8, var9, var3, 1.7F, 0.3F, -1, 8, 0);
                        }
                     }

                     if (var1.equals("cross") && (var2 == 5 || var2 == 11) || var1.equals("grip") && (var2 == 4 || var2 == 9)) {
                        stream(var6, var8, var9, var3, 1.7F, var2 <= 5 ? 0.83F : -0.83F, var2 <= 5 ? 1 : -1, 7, 1);
                        if (var1.equals("grip") && var2 == 4) {
                           beam(var0.there(8.0, 5.0), var7, var5, 0.15F, 7, false);
                        }
                     }

                     if (var1.equals("burst") && var2 >= 5 && var2 <= 17 && var2 % 6 == 5) {
                        stream(var6, var8, var9, var3, (float)var2 * 0.097F + 1.0F, var2 == 11 ? -0.34F : 0.16F, var2 == 11 ? -1 : 1, 8, 2);
                        CineFX.shock(var0.at, UP, 2.0F + (float)var2 * 0.25F, 9, 15990271, var5);
                     }

                     if (var1.equals("flurry") && var2 >= 3 && var2 <= 18 && var2 % 3 == 0) {
                        int var24 = var2 % 2 == 0 ? 1 : -1;
                        beam(
                           var0.p(0.16, 1.25, 0.35 * (double)var24),
                           var0.p(2.62, 1.06 + 0.26 * Math.sin((double)var2), -0.23 * (double)var24),
                           var5,
                           0.18F,
                           5,
                           false
                        );
                        stream(var6, var8, var9, var3, 1.17F, 0.55F * (float)var24, var24, 5, 1);
                     }

                     if (var1.equals("signature") || var1.equals("ultimate")) {
                        boolean var25 = var1.equals("ultimate");
                        if (var2 == 3) {
                           if (var4 == 7) {
                              galaxy(var6, var5, var25 ? 32 : 15, 1.31F);
                              halo(var0.p(1.2, 1.33, 0.0), var8, var25 ? 1.12F : 0.68F, var25 ? 23 : 11, var5, true);
                           } else if (var4 == 3 || var4 == 0) {
                              stream(var6, var8, var9, var3, 1.67F, 0.08F, -1, 10, 2);
                           } else if (var4 == 5) {
                              CineFX.shock(var0.at, UP, 2.34F, 8, var5, 15990271);
                           } else if (var4 == 6) {
                              for (int var15 : new int[]{-1, 1}) {
                                 stream(var6, var8, var9, var3, 2.21F, (float)var15 * 0.71F, var15, 8, 0);
                              }
                           } else if (!var0.own) {
                              CineFX.ghost(var0.e, null, 8, var5, 0.39F);
                           }
                        }

                        boolean var28 = var25 ? var2 == 12 || var2 == 19 || var2 == 27 : var2 == 10 || var4 == 6 && var2 == 13;
                        if (var28) {
                           boolean var30 = var2 == 27;
                           int var32 = var2 != 19 && var2 != 13 ? 1 : -1;
                           float var33 = var30 ? 2.44F : 1.54F;
                           Vec3 var16 = var0.there(12.0, 4.2);
                           switch (var4) {
                              case 0:
                                 stream(var6, var8, var9, var3, var33, 0.39F * (float)var32, var32, 9, 0);
                                 stream(var6, var8, var9, var3, var33 * 0.88F, -0.43F * (float)var32, -var32, 7, 0);
                                 break;
                              case 1:
                                 if (!var0.own) {
                                    CineFX.ghost(var0.e, null, 7, var5, 0.51F);
                                 }

                                 beam(var7, var16, var5, 0.34F, 7, false);
                                 spray(var16, var8, 1.25F, var5, 18, var2);
                                 break;
                              case 2:
                                 for (int var37 = -1; var37 <= 1; var37++) {
                                    stream(off(var6, var9, (double)var37 * 0.25), var8, var9, var3, var33, 0.84F * (float)var32, var32, 7, 1);
                                 }
                                 break;
                              case 3:
                                 for (int var36 = 0; var36 < 3; var36++) {
                                    stream(var6, var8, var9, var3, var33 + (float)var36 * 0.21F, (float)var36 * 0.5F - 0.5F, var32, 8, 2);
                                 }
                                 break;
                              case 4:
                                 halo(var16, var8, var33 * 0.67F, 9, var5, false);

                                 for (int var35 = 0; var35 < 3; var35++) {
                                    SungFX.bolt(var0.p(0.48, 1.1, 0.32 * (double)var35 - 0.32), var16, var5, 0.061F, 8);
                                 }
                                 break;
                              case 5:
                                 crack(var0.p(1.9, 0.0, 0.0), var5, var30 ? 5.0F : 3.0F);
                                 stream(var7, var8, var9, var3, var33, -1.35F, 1, 8, 0);
                                 break;
                              case 6:
                                 for (int var20 : new int[]{-1, 1}) {
                                    beam(var0.p(-0.3, 2.13, 1.2 * (double)var20), var16, var5, 0.22F, 7, false);
                                    stream(var6, var8, var9, var3, var33, (float)var20 * 0.64F, var20, 7, 1);
                                 }
                                 break;
                              case 7:
                                 if (var30) {
                                    beam(var7, var0.end(27.0), var5, 0.97F, 16, true);
                                    galaxy(var7, 16744684, 14, 1.52F);
                                 } else {
                                    Vec3 var17 = var0.p(1.33, 1.17, (double)var32 * 1.13);
                                    halo(var17, var8, 0.93F, 9, var5, true);
                                    halo(var16, var8, 1.2F, 10, var5, true);
                                    beam(var17, var16, var5, 0.39F, 8, false);
                                 }
                           }

                           CineFX.shock(var16, var8, var30 ? 4.38F : 1.9F, 10, 15990271, var5);
                           if (var30) {
                              CineFX.cone(var7, var8, 2.31F, var0.ink);
                           }
                        }
                     }
                  }
               }
            } else {
               if (var2 == 1) {
                  halo(var7, var8, var1.equals("guard") ? 0.65F : 1.21F, 9, var5, false);
               }

               if (var2 == 2 && var1.equals("parry")) {
                  spray(var7, var8, 1.41F, var5, 17, var3);
                  stream(var7, var8, var9, var3, 1.0F, 0.9F, -1, 6, 1);
               }
            }
         }
      }
   }
}
