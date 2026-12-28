package dev.rev.denji;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.registries.RegistryObject;

public final class Garou {
   static final int[] COST = new int[]{0, 12, 32, 60, 100, 155, 225, 320};
   static final int[] RGB = new int[]{5822719, 16734276, 16755287, 6289630, 10456319, 16734527, 16284382, 9215487};
   static final int[] ROUTE = new int[]{0, 1, 2, 3, 4, 5, 7, 9};
   static final double[] REACH = new double[]{7.0, 7.8, 8.0, 10.0, 12.0, 11.0, 14.0, 21.0};
   static RegistryObject<Item> relic;
   static final Map<Combat, Garou.Memory> memories = new WeakHashMap<>();
   static final Set<Combat> simulations = Collections.newSetFromMap(new WeakHashMap<>());

   static boolean is(int var0) {
      return var0 >= 90 && var0 <= 97;
   }

   static int idx(int var0) {
      return ROUTE[var0 - 90];
   }

   static int color(int var0) {
      return RGB[var0 - 90];
   }

   static int length(int var0) {
      return var0 >= 95 ? 7 : 5;
   }

   static float power(int var0) {
      return 0.97F + 0.032F * (float)(var0 - 90);
   }

   static double speed(int var0) {
      return 0.34 + 0.067 * (double)(var0 - 90);
   }

   static void patterns(Finale.Pattern[] var0) {
      Finale.Shape[] var1 = new Finale.Shape[]{
         Finale.Shape.SOLO,
         Finale.Shape.CAGE,
         Finale.Shape.LINE,
         Finale.Shape.CRATER,
         Finale.Shape.STAR,
         Finale.Shape.RING,
         Finale.Shape.FAN,
         Finale.Shape.CROSS
      };

      for (int var2 = 0; var2 < 8; var2++) {
         int var3 = var2 + 90;
         int[] var4 = Sung.BEATS[idx(var3)];
         var0[var3] = new Finale.Pattern(
            color(var3),
            7.8 + 0.61 * (double)var2,
            1.75 + 0.27 * (double)var2,
            31.0F + (float)var2 * 1.25F,
            1.46 + 0.086 * (double)var2,
            var1[var2],
            "RLLRLR".substring(0, var4.length - 1) + "P",
            "sung_swift",
            "lf_punch",
            var2 < 5 ? "sung_crash" : "sung_storm",
            var4
         );
      }
   }

   static void register() {
      relic = Relics.ITEMS.register("hunter_wrap", () -> new Relics.Relic("hunter_wrap", ChatFormatting.AQUA));
      MinecraftForge.EVENT_BUS.addListener(Garou::damage);
   }

   static void tab(BuildCreativeModeTabContentsEvent var0) {
      var0.accept(relic);
   }

   static boolean holding(Player var0) {
      return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is((Item)relic.get());
   }

   static void activate(Combat var0, ServerPlayer var1) {
      if (Combat.knows(var1, 9) && !var1.isPassenger() && !var1.isFallFlying()) {
         Shade.dismiss(var1);
         var0.clearAction();
         var0.bound = 9;
         var0.energy = Math.max(50, var0.energy);
         memories.remove(var0);
         Jin.shift(var0, var1, 90);
      }
   }

   static int xp(ServerPlayer var0) {
      return Math.min(9999, Math.max(0, Ichigo.progress(var0).getInt("HunterXP")));
   }

   static int tier(int var0) {
      int var1 = 0;

      while (var1 < 7 && var0 >= COST[var1 + 1]) {
         var1++;
      }

      return var1;
   }

   static void tell(ServerPlayer var0, String var1, Object... var2) {
      var0.displayClientMessage(Component.translatable("garou." + var1, var2), true);
   }

   static void earn(ServerPlayer var0, int var1) {
      if (var1 > 0) {
         int var2 = xp(var0);
         int var3 = Math.min(9999, var2 + var1);
         Ichigo.progress(var0).putInt("HunterXP", var3);
         if (tier(var3) > tier(var2)) {
            tell(var0, "unlock", Component.translatable("sung.form." + (90 + tier(var3))));
            Luffy.at(var0, "sung_system", 0.58F, 1.16F);
         }
      }
   }

   static boolean change(ServerPlayer var0, Denji.Key var1) {
      Combat var2 = Combat.players.get(var0);
      if (var2 == null || var2.bound != 9 || !is(var2.form)) {
         return false;
      } else if (var1 == Denji.Key.SIGNATURE && var0.isShiftKeyDown() && known(var0) == 0) {
         tell(var0, "empty");
         return true;
      } else {
         boolean var3 = var1 == Denji.Key.START || var1 == Denji.Key.BACK;
         if (var3 || var1.ordinal() >= Denji.Key.FORM_11.ordinal() && var1.ordinal() <= Denji.Key.FORM_18.ordinal()) {
            if ((var2.move == Denji.Move.IDLE || var2.move == Denji.Move.SHIFT && var2.age >= 26)
               && var0.isAlive()
               && !var0.isSpectator()
               && !var0.isRemoved()
               && !var0.isSleeping()
               && !var0.isPassenger()
               && !var0.isFallFlying()
               && var0.tickCount >= var2.parriedUntil
               && var2.thrownAt < 0
               && !Saga.busy(var0)
               && !Wang.still(var0)
               && Combat.knows(var0, 9)) {
               int var4 = var0.isCreative() ? 7 : tier(xp(var0));
               int var5 = var3
                  ? Math.floorMod(var2.form - 90 + (var1 == Denji.Key.START ? 1 : -1), var4 + 1)
                  : var1.ordinal() - Denji.Key.FORM_11.ordinal();
               if (var5 <= var4 && (!var3 || var4 != 0)) {
                  if (var2.form != 90 + var5) {
                     var2.next = null;
                     Jin.shift(var2, var0, 90 + var5);
                  }

                  return true;
               } else {
                  int var6 = Math.max(1, var5);
                  tell(var0, "locked", Component.translatable("sung.form." + (90 + var6)), xp(var0), COST[var6]);
                  return true;
               }
            } else {
               return true;
            }
         } else {
            return false;
         }
      }
   }

   static boolean simulated(Combat var0) {
      return simulations.contains(var0);
   }

   static boolean acting(Combat var0, ServerPlayer var1) {
      if (simulated(var0) && var1.isAlive() && !var1.isRemoved()) {
         Combat var2 = Combat.players.get(var1);
         return var2 != null && var2.bound == 9 && is(var2.form) && mem(var2).clone == var0 && var2.move == Denji.Move.SIGNATURE;
      } else {
         return false;
      }
   }

   static Garou.Memory mem(Combat var0) {
      return memories.computeIfAbsent(var0, var0x -> new Garou.Memory());
   }

   static boolean eligible(int var0, Denji.Move var1) {
      if (var0 == 0) {
         return var1 == Denji.Move.SMASH
            || var1 == Denji.Move.WAVE
            || var1 == Denji.Move.BURST
            || var1 == Denji.Move.CROSS;
      } else if (!Ichigo.armed(var0) || Ranks.is(var0) || var0 == 80) {
         return false;
      } else if (var1 == Denji.Move.SIGNATURE && Sung.army(var0) && !Wang.is(var0)) {
         return false;
      } else {
         return switch (var1) {
            case WAVE, CROSS, BURST, GRIP, FLURRY, SMASH, LUNGE, SIGNATURE, CYCLONE, RIP, DIVE, REV_RUSH, HOOK, PLUNGE -> true;
            case CERO -> Ichigo.is(var0);
            case SAW_THROW -> var0 == 2 || var0 == 3;
            default -> false;
         };
      }
   }

   static int known(ServerPlayer var0) {
      int var1 = Ichigo.progress(var0).getInt("GarouTechnique");
      int var2 = var1 & 0xFF;
      int var3 = var1 >>> 8;
      return var1 > 0 && var3 <= 97 && var2 < Denji.Move.values().length && eligible(var3, Denji.Move.values()[var2]) ? var1 : 0;
   }

   static String tech(int var0, Denji.Move var1) {
      if (Sung.is(var0)) {
         return "sung." + var0 + "." + var1.clip;
      } else if (var0 == 2 || var0 == 3) {
         return "ichi.saw." + var1.clip;
      } else if (Nine.is(var0)) {
         return "ichi.orbit." + var1.clip + switch (var1) {
            case WAVE, CROSS, BURST, GRIP, SIGNATURE -> "." + var0;
            default -> "";
         };
      } else if (Mirror.is(var0)) {
         return "ichi.mirror." + var1.clip + (var1 != Denji.Move.WAVE && var1 != Denji.Move.BURST ? "" : "." + var0);
      } else if (Ichigo.is(var0)) {
         if (var1 != Denji.Move.WAVE) {
            if (var1 == Denji.Move.SIGNATURE) {
               return "ichi.art." + var0;
            } else {
               return var1 == Denji.Move.BURST ? "ichi.pulse." + var0 : "ichi." + var1.clip;
            }
         } else {
            return "ichi." + (var0 <= 12 ? "shortwave" : (var0 == 19 ? "greenwave" : (var0 >= 14 && var0 <= 18 ? "black" : "wave")));
         }
      } else if (Jin.is(var0)) {
         return "jin." + var0 + "." + var1.clip;
      } else {
         return Luffy.is(var0) ? "luffy." + var0 + "." + var1.clip : "garou." + (var0 == 0 ? "mob." : "move.") + var1.clip;
      }
   }

   static void learn(ServerPlayer var0, int var1, Denji.Move var2) {
      if (eligible(var1, var2)) {
         int var3 = var1 << 8 | var2.ordinal();
         if (known(var0) != var3) {
            Ichigo.progress(var0).putInt("GarouTechnique", var3);
            MutableComponent var4 = Component.translatable(tech(var1, var2));
            tell(var0, "learn", var4);
            Luffy.at(var0, "sung_system", 0.41F, 1.48F);
            Wang.fx(var0, -1, var0.position().add(0.0, 1.53, 0.0), var0.getLookAngle(), 240, var3);
         }
      }
   }

   static void observe(Combat var0, ServerPlayer var1, Denji.Move var2) {
      if (eligible(var0.form, var2)) {
         for (Entry var4 : Combat.players.entrySet()) {
            Combat var5 = (Combat)var4.getValue();
            ServerPlayer var6 = (ServerPlayer)var4.getKey();
            if (var5 != var0
               && var6 != null
               && is(var5.form)
               && var5.bound == 9
               && var6.isAlive()
               && var5.lockId == var1.getId()
               && var1.getUUID().equals(var5.lockUUID)
               && var1.level() == var6.level()
               && !(var6.distanceToSqr(var1) > 576.0)
               && var6.hasLineOfSight(var1)
               && !var6.isAlliedTo(var1)) {
               learn(var6, var0.form, var2);
            }
         }
      }
   }

   static void damage(LivingDamageEvent var0) {
      if (!(var0.getAmount() <= 0.0F) && var0.getSource().getEntity() instanceof LivingEntity var1 && var1 != var0.getEntity()) {
         if (var1 instanceof ServerPlayer var12 && is(Combat.current(var12)) && !(var0.getEntity() instanceof ArmorStand)) {
            var0.setAmount(var0.getAmount() * (1.0F + 0.012F * (float)tier(xp(var12))));
            Combat var3 = Combat.players.get(var12);
            if (var3 != null && var3.move == Denji.Move.SIGNATURE && mem(var3).clone != null && var12.tickCount - var3.lastReward >= 3) {
               var3.lastReward = var12.tickCount;
               earn(var12, 2);
               var3.gain(var12, 10);
            }
         }

         if (var0.getEntity() instanceof ServerPlayer var13 && is(Combat.current(var13)) && !var13.isAlliedTo(var1)) {
            Combat var15 = Combat.players.get(var13);
            Garou.Memory var4 = mem(var15);
            int var5 = var13.tickCount;
            var4.stack = var4.victim == var1.getId() && var5 - var4.lastHit <= 70 ? Math.min(5, var4.stack + 1) : 0;
            var4.victim = var1.getId();
            var4.lastHit = var5;
            var0.setAmount(var0.getAmount() * (1.0F - (float)var4.stack * (0.022F + 0.003F * (float)(var15.form - 90))));
            if (var1 instanceof ServerPlayer var6) {
               Combat var8 = Combat.players.get(var6);
               if (var8 != null) {
                  learn(var13, var8.form, var8.move);
               }
            } else if (var1 instanceof Rival var7) {
               for (Denji.Move var11 : Denji.Move.values()) {
                  if (var11.clip.equals(var7.move())) {
                     learn(var13, var7.form(), var11);
                     break;
                  }
               }
            } else if (var1 instanceof Mob) {
               Denji.Move var17 = var1 instanceof Spider
                  ? Denji.Move.CROSS
                  : (
                     var1 instanceof Creeper
                        ? Denji.Move.BURST
                        : (var0.getSource().getDirectEntity() instanceof Projectile ? Denji.Move.WAVE : Denji.Move.SMASH)
                  );
               if (known(var13) < 256 || var13.isShiftKeyDown()) {
                  learn(var13, 0, var17);
               }
            }

            if (var5 - var4.lastReward >= 12) {
               earn(var13, 1);
               var4.lastReward = var5;
            }

            return;
         }
      }
   }

   static void began(Combat var0, ServerPlayer var1, Denji.Move var2) {
      Garou.Memory var3 = mem(var0);
      var3.echo = 0;
      var3.clone = null;
      var0.shotOrigin = var1.position();
      int var4 = var0.form - 90;
      if (var2 == Denji.Move.SHIFT) {
         Wang.fx(var1, -1, var1.position(), var0.facing, 243, known(var1));
      }

      if (var2 == Denji.Move.DASH) {
         var0.launch(var1, 0.93 + 0.095 * (double)var4, var4 == 6 ? 0.21 : 0.045);
         var0.safeUntil = Math.max(var0.safeUntil, var1.tickCount + 2 + var4 / 3);
      }

      if (var2 == Denji.Move.GUARD) {
         Luffy.at(var1, "sung_guard", 0.44F, 1.29F);
      }

      if (var2 == Denji.Move.SIGNATURE && var1.isShiftKeyDown() && known(var1) > 0) {
         var3.echo = known(var1);
         Combat var5 = var3.clone = new Combat();
         simulations.add(var5);
         var5.form = var3.echo >>> 8;
         var5.move = Denji.Move.values()[var3.echo & 0xFF];
         var5.target = var0.lockId;
         var5.lockId = var0.lockId;
         var5.lockUUID = var0.lockUUID;
         var5.facing = var0.facing;
         if (Wang.is(var5.form)) {
            Wang.began(var5, var1, var5.move);
         }

         var5.shotOrigin = var0.shotOrigin;
         var5.shotAim = var1.getLookAngle();
         var5.lastReward = var1.tickCount + 100;
         var5.drive = 100;
         Wang.fx(var1, -1, var1.position().add(0.0, 1.1, 0.0), var0.facing, 241, var3.echo);
      }
   }

   static void echo(Combat var0, ServerPlayer var1, Garou.Memory var2, int var3) {
      Combat var4 = var2.clone;
      int var5 = var4.form;
      Denji.Move var6 = var4.move;
      var4.age = var3;
      if (var3 == 7) {
         Wang.fx(var1, -1, var1.position().add(0.0, 1.15, 0.0), var0.facing, 242, var2.echo);
      }

      if (var5 == 0) {
         if (var3 == 5 && var6 == Denji.Move.CROSS) {
            var0.launch(var1, 0.78, 0.33);
         }

         if (var3 == 10) {
            if (var6 == Denji.Move.BURST) {
               Jin.sweep(var0, var1, 6.0, 6.0, -1.1, 15.0F, 1.36, 0);
            } else if (var6 == Denji.Move.WAVE) {
               Jin.sweep(var0, var1, 19.0, 0.84, 0.1, 14.0F, 0.4, 0);
            } else {
               Jin.sweep(
                  var0, var1, 4.7, 3.0, -0.11, 14.0F, var6 == Denji.Move.CROSS ? 0.1 : 1.16, var6 == Denji.Move.CROSS ? 2 : 0
               );
            }
         }
      } else if (var6 == Denji.Move.SAW_THROW) {
         var4.sawShot(var1, var3);
      } else {
         if (var6 == Denji.Move.SIGNATURE) {
            if (Ichigo.is(var5)) {
               if (var3 == 1) {
                  var4.art = new Signature(var1, var5, var4.facing);
               }

               var4.special(var1, var3);
               return;
            }

            if (Nine.is(var5)) {
               var4.orbitArt(var1, var3);
               return;
            }

            if (is(var5)) {
               attack(var4, var1, var3);
               return;
            }

            if (Mirror.is(var5)
               || Jin.is(var5)
               || Luffy.is(var5)
               || Sung.is(var5) && !Wang.is(var5) && !Sung.army(var5)) {
               var4.prismMove(var1, var3);
               return;
            }
         }

         if (var6 == Denji.Move.WAVE
            || var6 == Denji.Move.CROSS
            || var6 == Denji.Move.BURST
            || var6 == Denji.Move.CERO) {
            if (Ichigo.is(var5)) {
               if (var6 == Denji.Move.BURST) {
                  var4.pressure(var1, var3);
               } else {
                  var4.ranged(var1, var3);
               }

               return;
            }

            if (Nine.is(var5)) {
               if (var6 == Denji.Move.WAVE && var3 == 9 || var6 == Denji.Move.CROSS && var3 == 13) {
                  var4.orbitRay(var1, var6 == Denji.Move.CROSS);
               }

               if (var6 == Denji.Move.BURST && (var3 == 12 || var3 == 19 && (var5 == 42 || var5 == 46 || var5 == 48))) {
                  var4.orbitPulse(var1, var3);
               }

               return;
            }

            if (Mirror.is(var5) || Jin.is(var5) || Luffy.is(var5) || Sung.is(var5) && !is(var5)) {
               var4.prismMove(var1, var3);
               return;
            }

            if (is(var5)) {
               attack(var4, var1, var3);
               return;
            }
         }

         if (var6 != Denji.Move.FLURRY
            || !Jin.is(var5) && !Luffy.is(var5) && (!Sung.is(var5) || Wang.is(var5) || is(var5))) {
            if (var6 != Denji.Move.GRIP && var6 != Denji.Move.HOOK) {
               if (var6 != Denji.Move.FLURRY
                  && var6 != Denji.Move.RIP
                  && var6 != Denji.Move.CYCLONE
                  && var6 != Denji.Move.REV_RUSH) {
                  if (var6 != Denji.Move.PLUNGE && var6 != Denji.Move.DIVE) {
                     if (var6 == Denji.Move.LUNGE) {
                        if (var3 <= 4) {
                           var0.launch(var1, 0.58, 0.02);
                        }

                        if (var3 == 6) {
                           Jin.sweep(var0, var1, 4.65, 2.5, 0.4, 13.0F, 0.67, 0);
                        }
                     } else if (var6 == Denji.Move.SMASH) {
                        if (var3 == 13) {
                           Jin.sweep(var0, var1, 4.65, 4.0, 0.02, 21.0F, 1.55, 0);
                        }
                     } else if (var3 == 11) {
                        Jin.sweep(var0, var1, Sung.is(var5) ? 8.0 : 5.6, 3.0, 0.01, 16.0F, 0.82, 0);
                     }
                  } else {
                     if (var3 == 2) {
                        var0.launch(var1, 0.46, 0.68);
                     }

                     if (var3 == 9) {
                        var1.fallDistance = 0.0F;
                        var0.launch(var1, 0.35, -1.0);
                     }

                     if (var3 == 13) {
                        Jin.sweep(var0, var1, 5.0, 5.0, -1.1, 16.0F, 1.08, 0);
                     }
                  }
               } else {
                  if (var3 == 2 && var6 == Denji.Move.REV_RUSH) {
                     var0.launch(var1, 1.3, 0.06);
                  }

                  if (var3 >= 4 && var3 <= 19 && var3 % 3 == 1) {
                     Jin.sweep(
                        var0,
                        var1,
                        4.65,
                        4.65,
                        var6 == Denji.Move.CYCLONE ? -1.1 : 0.0,
                        var3 == 19 ? 7.0F : 2.7F,
                        var3 == 19 ? 1.0 : 0.04,
                        var3 == 19 ? 0 : 1
                     );
                  }
               }
            } else if (var3 == 6 || var3 == 11) {
               Jin.sweep(var0, var1, var3 == 6 ? 14.0 : 5.0, 1.85, 0.18, var3 == 6 ? 6.0F : 11.0F, 0.12, var3 == 6 ? 1 : 2);
            }
         } else {
            var4.prismMove(var1, var3);
         }
      }
   }

   static void impact(Combat var0, ServerPlayer var1, LivingEntity var2, int var3) {
      if (var0.lastImpact != var1.tickCount && !Combat.defending(var2, var1)) {
         var0.lastImpact = var1.tickCount;
         Luffy.at(
            var2,
            var3 >= 3 ? "sung_impact_heavy" : (var0.age % 2 == 0 ? "lf_punch" : "wang_hit2"),
            var3 >= 3 ? 0.94F : 0.67F,
            1.13F - 0.03F * (float)(var0.form - 90) + 0.02F * (float)(var0.age % 5)
         );
         if (var3 >= 3) {
            Luffy.at(var2, var0.form == 97 ? "sung_gate" : "wang_hit", 0.48F, 0.86F);
         }
      }
   }

   static boolean sound(ServerPlayer var0, String var1, float var2) {
      int var3 = Combat.current(var0);
      if (!is(var3)) {
         return false;
      } else {
         String var4 = switch (var1) {
            case "shift" -> var3 == 97 ? "sung_gate" : (var3 >= 94 ? "sung_crash" : "sung_swift");
            case "ultimate" -> var3 == 97 ? "sung_storm" : "sung_gate";
            case "guard", "parry" -> "sung_guard";
            case "signature", "wave" -> "sung_swift";
            default -> "wang_whoosh";
         };
         if (!var1.startsWith("slash")) {
            Luffy.at(var0, var4, var2 * 0.72F, 1.13F - 0.035F * (float)(var3 - 90));
         }

         return true;
      }
   }

   static boolean step(Combat var0, ServerPlayer var1, int var2) {
      Denji.Move var3 = var0.move;
      int var4 = var0.form - 90;
      if (var3 == Denji.Move.SIGNATURE && mem(var0).clone != null) {
         echo(var0, var1, mem(var0), var2);
         return true;
      } else if (var3.clip.startsWith("slash")
         || var3 == Denji.Move.COUNTER
         || var3 == Denji.Move.SMASH
         || var3 == Denji.Move.LUNGE) {
         if (var2 == Combat.contactTime(var3) - 2) {
            Luffy.at(var1, "wang_whoosh", 0.57F, 1.25F - 0.055F * (float)(var3.ordinal() % 6));
         }

         return false;
      } else if (var3 == Denji.Move.SHIFT) {
         if (var2 == 23 && known(var1) != 0) {
            tell(var1, "memory", Component.translatable(tech(known(var1) >>> 8, Denji.Move.values()[known(var1) & 0xFF])));
         }

         if (var2 == 22) {
            var0.nextForm = 0;
            Luffy.at(var1, var4 < 3 ? "sung_guard" : (var4 < 7 ? "sung_crash" : "sung_storm"), 0.83F, 1.12F - 0.04F * (float)var4);
            var0.sync(var1);
         }

         return true;
      } else {
         return attack(var0, var1, var2);
      }
   }

   static void force(Combat var0, ServerPlayer var1, double var2, double var4, float var6, double var7, int var9) {
      Jin.sweep(var0, var1, var2, var4, var4 >= var2 ? -1.1 : -0.02, var6, var7, var9);
   }

   static boolean attack(Combat var0, ServerPlayer var1, int var2) {
      int var3 = var0.form - 90;
      boolean var4 = var3 == 7;
      boolean var5 = var3 == 3 || var3 == 6;
      double var6 = 4.1 + (double)var3 * 0.29;
      switch (var0.move) {
         case WAVE:
            if (var2 == 9) {
               force(var0, var1, REACH[var3], var5 ? 2.7 : 1.32, 11.0F + (float)var3 * 0.51F, var3 == 5 ? 1.42 : 0.68, var3 == 2 ? 2 : 0);
               Luffy.at(var1, var4 ? "sung_storm" : "sung_pierce", 0.9F, 1.26F - 0.055F * (float)var3);
            }
            break;
         case CROSS:
            if (var2 == 4 && (var3 == 1 || var3 == 4 || var3 == 6)) {
               var0.launch(var1, 0.7, var3 == 6 ? 0.22 : 0.03);
            }

            if (var2 == 7 || var2 == 13) {
               force(
                  var0,
                  var1,
                  var4 ? 10.0 : var6 + 1.0,
                  var5 ? 4.0 : 2.62,
                  var2 == 7 ? 5.0F : 11.0F,
                  var2 == 7 ? 0.02 : 0.93,
                  var2 == 7 ? 1 : (var3 != 2 && var3 != 4 ? 0 : 2)
               );
            }
            break;
         case BURST:
            if (var2 == 6 || var2 == 12 || var2 == 18) {
               boolean var15 = var2 == 18;
               double var16 = var3 == 5 ? 8.5 : var6 + 0.65;
               force(var0, var1, var16, var16, var15 ? 9.0F : 4.0F, var15 ? 1.3 : 0.02, var15 ? 0 : (var5 ? 2 : 1));
               Luffy.at(var1, var15 ? "sung_crash" : "wang_whoosh", 0.76F, 1.16F - 0.012F * (float)var2);
            }
            break;
         case GRIP:
            if (var2 == 6) {
               force(var0, var1, var4 ? 16.0 : var6 + 2.0, 1.6, 5.0F, 0.03, 1);
            }

            if (var2 == 11) {
               force(var0, var1, var6, 2.35, 9.0F, 0.73, var3 % 2 == 0 ? 2 : 0);
            }
            break;
         case FLURRY:
            if (var2 >= 4 && var2 <= 19 && var2 % 3 == 1) {
               boolean var14 = var2 == 19;
               force(var0, var1, var4 ? 8.0 : var6, var5 ? 4.1 : 2.3, var14 ? 7.0F : 2.65F, var14 ? 1.1 : 0.01, var14 ? 0 : 1);
               Luffy.at(var1, "wang_whoosh", 0.53F, 1.5F - 0.019F * (float)var2);
            }
            break;
         case SMASH:
         case LUNGE:
         case CYCLONE:
         case RIP:
         case DIVE:
         case REV_RUSH:
         case HOOK:
         case PLUNGE:
         case CERO:
         case SAW_THROW:
         default:
            return false;
         case SIGNATURE:
            if (var2 == 3 && var3 == 0) {
               var0.safeUntil = var1.tickCount + 7;
            }

            if (var2 == 5 && (var3 == 1 || var3 == 4 || var3 == 6)) {
               var0.launch(var1, var3 == 6 ? 0.86 : 0.79, var3 == 6 ? 0.26 : 0.03);
            }

            if (var2 == 6 && (var3 == 3 || var4)) {
               double var13 = var4 ? 11.0 : 6.0;
               force(var0, var1, var13, var13, 4.0F, 0.01, 1);
            }

            if (var2 == 11) {
               switch (var3) {
                  case 0:
                     force(var0, var1, 4.9, 3.4, 13.0F, 1.3, 0);
                     break;
                  case 1:
                     force(var0, var1, 5.7, 2.1, 15.0F, 0.6, 0);
                     var0.energy = Math.min(100, var0.energy + 4);
                     break;
                  case 2:
                     force(var0, var1, 5.3, 3.6, 13.0F, 0.19, 2);
                     break;
                  case 3:
                     force(var0, var1, 6.0, 6.0, 12.0F, 1.13, 0);
                     break;
                  case 4:
                     force(var0, var1, 6.3, 2.4, 16.0F, 0.9, 0);
                     var0.safeUntil = var1.tickCount + 3;
                     break;
                  case 5:
                     force(var0, var1, 7.4, 5.1, 17.0F, 1.68, 0);
                     break;
                  case 6:
                     force(var0, var1, 6.8, 6.8, 9.0F, 0.1, 2);
                     break;
                  case 7:
                     force(var0, var1, 14.0, 3.7, 15.0F, 1.24, 0);
               }

               Luffy.at(var1, var3 < 3 ? "lf_punch" : (var4 ? "sung_gate" : "sung_crash"), 0.82F, 0.94F);
            }

            if (var2 == 14 && var3 == 6) {
               force(var0, var1, 7.0, 7.0, 8.0F, 1.31, 0);
            }
            break;
         case DASH:
            if (var2 >= 2 && var2 <= 6) {
               Sung.swept(var0, var1, var2 < 5 ? 1.65 : 2.8, 0.92, 6.5F + (float)var3 * 0.42F, 0.22);
            }
            break;
         case ULTIMATE:
            if (var2 == 8 && (var3 == 1 || var3 == 4 || var3 == 6)) {
               var0.launch(var1, 0.68, var3 == 6 ? 0.19 : 0.04);
            }

            if (var2 == 13 || var2 == 20 || var2 == 28) {
               boolean var8 = var2 == 28;

               double var9 = switch (var3) {
                  case 0 -> 5.75;
                  case 1 -> 7.1;
                  case 2 -> 6.8;
                  case 3 -> 8.5;
                  case 4 -> 10.0;
                  case 5 -> 9.0;
                  case 6 -> 10.6;
                  default -> var8 ? 27.0 : 12.0;
               };
               double var11 = var3 != 3 && var3 != 5 && var3 != 6 && (!var4 || var8) ? (var3 == 4 ? 2.9 : 4.2) : var9;
               force(
                  var0,
                  var1,
                  var9,
                  var11,
                  var8 ? (float)(17 + var3) : 7.0F + (float)var3 * 0.27F,
                  var8 ? 1.24 + 0.115 * (double)var3 : 0.035,
                  var8 ? 0 : ((var3 != 2 || var2 != 13) && (var3 != 6 || var2 != 20) ? 1 : 2)
               );
               Luffy.at(var1, var8 ? (var4 ? "sung_storm" : "sung_crash") : "sung_impact_heavy", var8 ? 1.0F : 0.7F, 1.17F - (float)var2 * 0.012F);
            }
      }

      return true;
   }

   static final class Memory {
      int victim = -1;
      int lastHit = -100;
      int stack;
      int lastReward = -100;
      int echo;
      Combat clone;
   }
}
