package dev.rev.denji;

import dev.rev.denji.Finale.Pattern;
import dev.rev.denji.Finale.Shape;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.RegistryObject;

final class Wang {
   static RegistryObject<Item> relic;
   static final int[] COLORS = new int[]{9882367, 16758079, 5240031, 16726351, 16740418, 16768904};
   static final int[] STYLES = new int[]{0, 1, 2, 3, 7, 9};
   static final int[] REACH = new int[]{6, 8, 18, 9, 15, 11};
   static final double[] WIDTH = new double[]{2.9, 5.0, 1.68, 5.0, 4.1, 11.0};
   static final int[] SIZES = new int[]{5, 6, 18, 6, 18, 7};
   static final double[] SPEED = new double[]{0.29, 0.39, 0.52, 0.71, 0.61, 0.73};
   static final float[] POWER = new float[]{1.0F, 0.98F, 1.04F, 1.12F, 1.08F, 1.14F};
   private static final WeakHashMap<Combat, Set<UUID>> held = new WeakHashMap<>();

   static boolean is(int var0) {
      return var0 >= 63 && var0 <= 68;
   }

   static int color(int var0) {
      return COLORS[var0 - 63];
   }

   static int length(int var0) {
      return SIZES[var0 - 63];
   }

   static float power(int var0) {
      return POWER[var0 - 63];
   }

   static double speed(int var0) {
      return SPEED[var0 - 63];
   }

   static int idx(int var0) {
      return STYLES[var0 - 63];
   }

   static boolean armed(int var0) {
      return var0 == 65 || var0 == 67;
   }

   static void register() {
      relic = Relics.ITEMS.register("dao_seal", () -> new Relics.Relic("dao_seal", ChatFormatting.GOLD));
   }

   static void tab(BuildCreativeModeTabContentsEvent var0) {
      var0.accept(relic);
   }

   static boolean holding(Player var0) {
      return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is(relic.get());
   }

   static int xp(ServerPlayer var0) {
      return Math.max(0, Math.min(9999, Ichigo.progress(var0).getInt("DaoHits")));
   }

   static void earn(ServerPlayer var0, int var1) {
      Ichigo.progress(var0).putInt("DaoHits", Math.min(9999, xp(var0) + var1));
   }

   static void activate(Combat var0, ServerPlayer var1) {
      if (Combat.knows(var1, 8) && !var1.isPassenger() && !var1.isFallFlying()) {
         Shade.dismiss(var1);
         var0.clearAction();
         var0.bound = 8;
         var0.energy = Math.max(50, var0.energy);
         Jin.shift(var0, var1, 63);
      }
   }

   static boolean change(ServerPlayer var0, Denji.Key var1) {
      Combat var2 = Combat.players.get(var0);
      if (var2 != null && var2.bound == 8 && is(var2.form)) {
         int var3 = switch (var1) {
            case START -> (var2.form - 62) % 6;
            case BACK -> (var2.form - 58) % 6;
            default -> var1.ordinal() - Denji.Key.FORM_11.ordinal();
         };
         if (var3 >= 0 && var3 < 6) {
            if ((var2.move == Denji.Move.IDLE || var2.move == Denji.Move.SHIFT && var2.age >= 26)
               && var2.form != 63 + var3
               && var0.isAlive()
               && !var0.isSpectator()
               && !var0.isRemoved()
               && !var0.isSleeping()
               && !var0.isPassenger()
               && !var0.isFallFlying()
               && var0.tickCount >= var2.parriedUntil
               && var2.thrownAt < 0
               && !Saga.busy(var0)
               && Combat.knows(var0, 8)) {
               var2.next = null;
               Jin.shift(var2, var0, 63 + var3);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static void patterns(Pattern[] var0) {
      Shape[] var1 = new Shape[]{Shape.SOLO, Shape.CAGE, Shape.LINE, Shape.CRATER, Shape.STAR, Shape.RING};
      String[] var2 = new String[]{"RRP", "RLRP", "RRRRP", "RLRP", "RLRLRP", "LRLRLP"};

      for (int var3 = 0; var3 < 6; var3++) {
         var0[63 + var3] = new Pattern(
            COLORS[var3],
            (double)Math.max(8, REACH[var3]),
            Math.min(3.4, WIDTH[var3]),
            31.0F + (float)var3 * 1.25F,
            1.48 + (double)var3 * 0.105,
            var1[var3],
            var2[var3],
            var3 < 3 ? "sung_swift" : "sung_gate",
            armed(var3 + 63) ? "sung_cut" : "sung_hit",
            var3 == 5 ? "sung_storm" : "sung_crash",
            Sung.BEATS[STYLES[var3]]
         );
      }
   }

   static void pin(Combat var0, ServerPlayer var1, int var2) {
      if (var2 == 13) {
         held.put(var0, new HashSet<>());
      }

      Set var3 = held.get(var0);
      if (var3 != null) {
         for (LivingEntity var5 : var0.nearby(var1, 11.0)) {
            if (var0.move != Denji.Move.ULTIMATE) {
               break;
            }

            if (var2 == 13 && Jin.strike(var0, var1, var5, 6.0F, 0.01)) {
               var3.add(var5.getUUID());
               Combat.slow(var1, var5, 15, 8);
            }

            if (var3.contains(var5.getUUID()) && !var5.isPassenger() && !Combat.defending(var5, var1)) {
               if (var2 == 20) {
                  Jin.strike(var0, var1, var5, 7.0F, 0.01);
               }

               if (var2 == 28) {
                  Jin.strike(var0, var1, var5, 21.0F, 1.68);
               } else {
                  if (var5 instanceof Mob var6) {
                     var6.getNavigation().stop();
                  }

                  var5.setDeltaMovement(Vec3.ZERO);
                  var5.hurtMarked = true;
               }
            }
         }

         if (var2 == 28) {
            held.remove(var0);
         }
      }
   }

   static void bind(Combat var0, ServerPlayer var1, double var2, int var4, float var5, boolean var6) {
      Denji.Move var7 = var0.move;

      for (LivingEntity var9 : var0.nearby(var1, var2)) {
         if (var0.move != var7) {
            break;
         }

         Vec3 var10 = var9.position().subtract(var1.position());
         if ((var6 || !(var10.dot(var0.facing) < 0.45 * var10.length())) && Jin.strike(var0, var1, var9, var5, 0.035)) {
            Combat.slow(var1, var9, var4, 5);
            var9.setDeltaMovement(new Vec3(0.0, 0.055, 0.0));
            var9.hurtMarked = true;
         }
      }
   }

   static void sound(ServerPlayer var0, String var1, float var2) {
      Luffy.at(var0, "sung_" + var1, 0.81F, var2);
   }

   static void rising(Combat var0, ServerPlayer var1) {
      Vec3 var2 = var0.shotOrigin == null ? var1.position() : var0.shotOrigin;
      Vec3 var3 = var2.add(0.0, 0.87, 0.0);
      Vec3 var4 = var1.position().add(var0.facing.scale(4.65)).add(0.0, 1.06, 0.0);

      for (LivingEntity var6 : var0.nearby(var1, 5.8)) {
         if (var0.move != Denji.Move.SIGNATURE) {
            break;
         }

         AABB var7 = var6.getBoundingBox().inflate(1.17);
         if ((var7.contains(var3) || var7.clip(var3, var4).isPresent()) && Jin.strike(var0, var1, var6, 15.0F, 0.045)) {
            var6.setDeltaMovement(var0.facing.scale(0.24).add(0.0, 0.74, 0.0));
            var6.hurtMarked = true;
         }
      }
   }

   static void signature(Combat var0, ServerPlayer var1, int var2) {
      int var3 = var0.form;
      if (var2 == 4) {
         if (var3 == 63) {
            var0.launch(var1, 0.68, 0.025);
         }

         if (var3 == 66) {
            var0.launch(var1, 0.82, 0.05);
         }

         if (var3 == 68) {
            var0.safeUntil = Math.max(var0.safeUntil, var1.tickCount + 10);
         }
      }

      if (var2 == 11) {
         switch (var3) {
            case 63:
               Jin.sweep(var0, var1, 5.4, 1.5, 0.25, 15.0F, 1.62, 0);
               sound(var1, "hit", 1.26F);
               break;
            case 64:
               bind(var0, var1, 8.0, 35, 11.0F, false);
               sound(var1, "system", 1.07F);
               break;
            case 65:
               Jin.sweep(var0, var1, 17.0, 1.05, 0.3, 16.0F, 0.65, 0);
               sound(var1, "pierce", 1.29F);
               break;
            case 66:
               rising(var0, var1);
               sound(var1, "impact_heavy", 0.9F);
               break;
            case 67:
               Jin.sweep(var0, var1, 8.0, 8.0, -1.01, 14.0F, 1.15, 0);
               sound(var1, "cut", 0.91F);
               break;
            case 68:
               Jin.sweep(var0, var1, 9.0, 9.0, -1.01, 11.0F, 0.01, 1);
               sound(var1, "gate", 1.34F);
         }
      }
   }

   static void ultimate(Combat var0, ServerPlayer var1, int var2) {
      int var3 = var0.form;
      int var4 = var3 - 63;
      if (var2 == 8 && var3 == 63) {
         var0.launch(var1, 0.81, 0.025);
      }

      if (var3 == 68 && var2 >= 13 && var2 <= 28) {
         pin(var0, var1, var2);
      }

      if (var2 == 13 || var2 == 20 || var2 == 28) {
         boolean var5 = var2 == 28;
         switch (var3) {
            case 63:
               Jin.sweep(var0, var1, 6.0, 2.9, 0.02, var5 ? 19.0F : 7.0F, var5 ? 2.34 : 0.01, var5 ? 0 : 1);
               break;
            case 64:
               if (!var5) {
                  bind(var0, var1, 8.0, 12, 7.0F, true);
               } else {
                  Jin.sweep(var0, var1, 8.0, 8.0, -1.01, 16.0F, 1.0, 2);
               }
               break;
            case 65:
               Jin.sweep(var0, var1, 18.0, var5 ? 2.15 : 1.65, 0.09, var5 ? 18.0F : 8.0F, var5 ? 1.6 : 0.04, 0);
               break;
            case 66:
               Jin.sweep(var0, var1, 9.0, 9.0, -1.01, var5 ? 21.0F : 7.0F, var5 ? 2.3 : 0.01, var5 ? 0 : (var2 == 13 ? 1 : 2));
               break;
            case 67:
               Jin.sweep(var0, var1, 15.0, 4.1, 0.06, var5 ? 16.0F : 9.0F, var5 ? 1.38 : 0.04, 0);
         }

         sound(
            var1,
            var5 ? (var3 >= 67 ? "storm" : "crash") : (armed(var3) ? "pierce" : (var3 != 64 && var3 != 68 ? "hit" : "system")),
            1.26F - 0.043F * (float)var4 - (var5 ? 0.26F : 0.0F)
         );
      }
   }

   static boolean step(Combat var0, ServerPlayer var1, int var2) {
      int var3 = var0.form;
      switch (var0.move) {
         case SIGNATURE:
            signature(var0, var1, var2);
            break;
         case ULTIMATE:
            ultimate(var0, var1, var2);
            break;
         case WAVE:
            if (var2 == 9) {
               if (var3 == 64) {
                  bind(var0, var1, 11.0, 15, 10.0F, false);
               } else {
                  Jin.sweep(
                     var0,
                     var1,
                     armed(var3) ? 18.0 : (var3 == 63 ? 10.0 : 13.0),
                     var3 == 65 ? 1.15 : (var3 == 67 ? 3.8 : 2.0),
                     0.12,
                     12.0F,
                     var3 == 66 ? 1.52 : 0.51,
                     var3 == 68 ? 1 : 0
                  );
               }

               sound(var1, armed(var3) ? "pierce" : "swift", 1.07F);
            }
            break;
         case BURST:
            if (var2 == 6 || var2 == 12 || var2 == 18) {
               double var4 = 4.35 + 0.62 * (double)(var3 - 63);
               if (var3 == 64 && var2 != 18) {
                  bind(var0, var1, var4, 10, 4.0F, true);
               } else {
                  Jin.sweep(
                     var0, var1, var4, var4, -1.01, var2 == 18 ? 9.0F : 4.0F, var2 == 18 ? 1.16 : 0.03, var2 == 18 ? 0 : (var3 == 66 && var2 == 12 ? 2 : 1)
                  );
               }

               sound(var1, var2 == 18 ? "crash" : "swift", 1.24F - 0.014F * (float)var2);
            }
            break;
         case CROSS:
            if (var2 == 4 && (var3 == 65 || var3 == 66)) {
               var0.launch(var1, 0.64, 0.019);
            }

            if (var2 == 7 || var2 == 13) {
               Jin.sweep(
                  var0, var1, var3 == 67 ? 9.0 : 5.75, 3.0, -0.02, var2 == 7 ? 6.0F : 11.0F, var2 == 7 ? 0.03 : 0.85, var2 == 7 ? 1 : (var3 == 66 ? 2 : 0)
               );
            }
            break;
         case FLURRY:
            if (var2 >= 4 && var2 <= 19 && var2 % 3 == 1) {
               Jin.sweep(var0, var1, armed(var3) ? 6.65 : 5.2, 2.0, 0.0, var2 == 19 ? 7.0F : 3.0F, var2 == 19 ? 0.99 : 0.02, var2 == 19 ? 0 : 1);
               Luffy.at(var1, armed(var3) ? "sung_cut" : "sung_hit", 0.47F, 1.39F - 0.014F * (float)var2);
            }
            break;
         default:
            return false;
      }

      return true;
   }

   static boolean intercept(Combat var0, ServerPlayer var1, int var2) {
      return is(var0.form) && step(var0, var1, var2);
   }
}
