package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.registry.ModEntities;
import com.krolasyon.wendigo.voice.VoiceBridge;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class Events {
   private Events() {
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent e) {
      Mimicry.reset();
      Spawner.forget();
      Memory.load(e.getServer());
      Camp.onServerStarted(e.getServer());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void died(LivingDeathEvent var0) {
      CorpseEvents.died(var0);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void drops(LivingDropsEvent var0) {
      CorpseEvents.drops(var0);
   }

   @SubscribeEvent
   public static void chat(ServerChatEvent e) {
      if (Settings.chatMimic) {
         Mimicry.heardChat(e.getPlayer(), e.getRawText());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void sound(PlayLevelSoundEvent e) {
      Echoes.listen(e);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void broke(BreakEvent e) {
      if (e.getLevel() instanceof ServerLevel l) {
         Echoes.hear(l, Vec3.atCenterOf(e.getPos()), e.getState().getSoundType(l, e.getPos(), e.getPlayer()).getBreakSound(), 1.0F, 1.0F);
      }
   }

   @SubscribeEvent
   public static void ate(Finish e) {
      if (e.getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel l && e.getItem().getUseAnimation() == UseAnim.EAT) {
         Echoes.hear(l, p.position(), SoundEvents.PLAYER_BURP, 1.0F, 0.8F);
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            Commands.literal("wendigo")
               .then(Commands.literal("plan").requires(s -> s.hasPermission(2))
                  .then(Commands.argument("name", StringArgumentType.word())
                     .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(com.krolasyon.wendigo.entity.Tactics.names(), b))
                     .executes(c -> plan(c.getSource(), StringArgumentType.getString(c, "name")))))
               .then(Commands.literal("phase").requires(s -> s.hasPermission(2))
                  .then(Commands.argument("name", StringArgumentType.word())
                     .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                        java.util.Arrays.stream(com.krolasyon.wendigo.mind.Phase.values()).map(x -> x.name().toLowerCase(java.util.Locale.ROOT)), b))
                     .executes(c -> phase(c.getSource(), StringArgumentType.getString(c, "name")))))
         );
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("wendigo")
               .then(((LiteralArgumentBuilder)Commands.literal("lure").requires(src -> src.hasPermission(2))).executes(context -> {
                  CommandSourceStack src = (CommandSourceStack)context.getSource();
                  ServerPlayer p = src.getPlayerOrException();
                  List<WendigoEntity> nearby = p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(64.0));
                  nearby.sort(Comparator.comparingDouble(wx -> wx.distanceToSqr(p)));

                  for (WendigoEntity w : nearby) {
                     if (w.lureNow(p)) {
                        src.sendSuccess(() -> Component.translatable("wendigo.cmd.lure"), false);
                        return 1;
                     }
                  }

                  src.sendFailure(Component.translatable("wendigo.cmd.nolure"));
                  return 0;
               }))
         );
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                   "wendigo"
                                                )
                                                .then(
                                                   ((LiteralArgumentBuilder)Commands.literal("summon").requires(s -> s.hasPermission(2)))
                                                      .executes(c -> summon((CommandSourceStack)c.getSource(), false))
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("here").requires(s -> s.hasPermission(2)))
                                                   .executes(c -> summon((CommandSourceStack)c.getSource(), true))
                                             ))
                                          .then(((LiteralArgumentBuilder)Commands.literal("remove").requires(s -> s.hasPermission(2))).executes(c -> {
                                             int n = 0;

                                             for (ServerLevel l : ((CommandSourceStack)c.getSource()).getServer().getAllLevels()) {
                                                for (WendigoEntity w : l.getEntities(ModEntities.WENDIGO.get(), x -> true)) {
                                                   w.discard();
                                                   n++;
                                                }
                                             }

                                             int k = n;
                                             ((CommandSourceStack)c.getSource())
                                                .sendSuccess(() -> Component.translatable("wendigo.cmd.removed", new Object[]{k}), true);
                                             return n;
                                          })))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("anim").requires(s -> s.hasPermission(2)))
                                             .then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                                                String a = StringArgumentType.getString(c, "name");
                                                Vec3 pos = ((CommandSourceStack)c.getSource()).getPosition();

                                                for (WendigoEntity w : ((CommandSourceStack)c.getSource())
                                                   .getLevel()
                                                   .getEntitiesOfClass(WendigoEntity.class, new AABB(pos, pos).inflate(24.0))) {
                                                   w.setAnim(a.equals("none") ? "" : a);
                                                }

                                                return 1;
                                             }))
                                       ))
                                    .then(((LiteralArgumentBuilder)Commands.literal("memory").requires(s -> s.hasPermission(2))).executes(c -> {
                                       ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(Memory.describe() + known((CommandSourceStack)c.getSource())), false);
                                       return 1;
                                    })))
                                 .then(((LiteralArgumentBuilder)Commands.literal("forget").requires(s -> s.hasPermission(2))).executes(c -> {
                                    Memory.forget();
                                    Mimicry.reset();
                                    com.krolasyon.wendigo.mind.Archive.of(((CommandSourceStack)c.getSource()).getServer()).forget();
                                    com.krolasyon.wendigo.mind.Traces.clear();
                                    ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(Memory.describe()), true);
                                    return 1;
                                 })))
                              .then(((LiteralArgumentBuilder)Commands.literal("omen").requires(s -> s.hasPermission(2))).executes(c -> {
                                 ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayer();
                                 return p != null && Spawner.omen(p.serverLevel(), p, true) ? 1 : 0;
                              })))
                           .then(((LiteralArgumentBuilder)Commands.literal("hunt").requires(s -> s.hasPermission(2))).executes(c -> {
                              Vec3 pos = ((CommandSourceStack)c.getSource()).getPosition();
                              int n = 0;

                              for (WendigoEntity w : ((CommandSourceStack)c.getSource())
                                 .getLevel()
                                 .getEntitiesOfClass(WendigoEntity.class, new AABB(pos, pos).inflate(64.0))) {
                                 n += w.huntNow() ? 1 : 0;
                              }

                              return n;
                           })))
                        .then(((LiteralArgumentBuilder)Commands.literal("grab").requires(s -> s.hasPermission(2))).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayer();
                           if (p == null) {
                              return 0;
                           } else {
                              int n = 0;

                              for (WendigoEntity w : p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(32.0))) {
                                 if (w.grabNow(p)) {
                                    n++;
                                    break;
                                 }
                              }

                              return n;
                           }
                        })))
                     .then(Commands.literal("settings").executes(c -> {
                        ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(Settings.describe()), false);
                        return 1;
                     })))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("voice").requires(s -> s.hasPermission(2)))
                           .executes(c -> voice((CommandSourceStack)c.getSource(), false)))
                        .then(Commands.literal("test").executes(c -> voice((CommandSourceStack)c.getSource(), true)))
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("set").requires(s -> s.hasPermission(2)))
                     .then(Commands.argument("name", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Settings.names(), b)).then(Commands.argument("value", StringArgumentType.word()).executes(c -> {
                        boolean ok = Settings.set(StringArgumentType.getString(c, "name"), StringArgumentType.getString(c, "value"));
                        if (ok) {
                           if (StringArgumentType.getString(c, "name").equals("realVoice") && Settings.realVoice) {
                              c.getSource().getServer().getPlayerList().getPlayers().forEach(Events::tellVoices);
                           }

                           ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(Settings.describe()), true);
                        } else {
                           ((CommandSourceStack)c.getSource()).sendFailure(Component.translatable("wendigo.cmd.bad"));
                        }

                        return ok ? 1 : 0;
                     })))
               )
         );
   }

   /** nobody's voice is used without them knowing */
   private static void tellVoices(ServerPlayer p) {
      if (com.krolasyon.wendigo.voice.VoiceBridge.available()) {
         p.sendSystemMessage(Component.translatable("wendigo.voice.notice").withStyle(net.minecraft.ChatFormatting.GOLD));
      }
   }

   @SubscribeEvent
   public static void joined(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
      if (Settings.realVoice && e.getEntity() instanceof ServerPlayer p) {
         tellVoices(p);
      }
   }

   /** what it has learned about whoever asks */
   private static String known(CommandSourceStack src) {
      ServerPlayer p = src.getPlayer();
      return p == null ? "" : "\n" + com.krolasyon.wendigo.mind.Archive.of(src.getServer()).about(p.getUUID()).describe();
   }

   private static WendigoEntity nearest(CommandSourceStack src) {
      Vec3 pos = src.getPosition();
      return src.getLevel()
         .getEntitiesOfClass(WendigoEntity.class, new AABB(pos, pos).inflate(96.0))
         .stream()
         .min(Comparator.comparingDouble(w -> w.distanceToSqr(pos)))
         .orElse(null);
   }

   private static int plan(CommandSourceStack src, String name) {
      WendigoEntity w = nearest(src);
      ServerPlayer p = src.getPlayer();
      if (w == null || p == null) {
         return 0;
      }

      w.focusOn(p);
      if (!w.mind().force(name)) {
         src.sendFailure(Component.literal(String.join(", ", com.krolasyon.wendigo.entity.Tactics.names())));
         return 0;
      }

      src.sendSuccess(() -> Component.literal(w.mind().doing()), false);
      return 1;
   }

   private static int phase(CommandSourceStack src, String name) {
      WendigoEntity w = nearest(src);
      ServerPlayer p = src.getPlayer();
      if (w == null || p == null) {
         return 0;
      }

      w.focusOn(p);
      try {
         w.mind().enter(com.krolasyon.wendigo.mind.Phase.valueOf(name.toUpperCase(java.util.Locale.ROOT)));
      } catch (IllegalArgumentException var5) {
         src.sendFailure(Component.literal(java.util.Arrays.toString(com.krolasyon.wendigo.mind.Phase.values())));
         return 0;
      }

      src.sendSuccess(() -> Component.literal(w.mind().phase().name()), false);
      return 1;
   }

   static int voice(CommandSourceStack src, boolean test) {
      ServerPlayer p = src.getPlayer();
      if (p == null) {
         return 0;
      } else if (!VoiceBridge.available()) {
         src.sendFailure(Component.translatable("wendigo.cmd.novoice"));
         return 0;
      } else {
         if (test) {
            VoiceBridge.injectTest(p.getUUID());
         }

         if (!VoiceBridge.hasClips(p.getUUID())) {
            src.sendFailure(Component.translatable("wendigo.cmd.noclips"));
            return 0;
         } else {
            List<WendigoEntity> ws = p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(64.0));
            Vec3 at = ws.isEmpty()
               ? p.position().add(p.getViewVector(1.0F).scale(-8.0)).add(0.0, 2.0, 0.0)
               : ws.stream().min(Comparator.comparingDouble(w -> (double)w.distanceTo(p))).get().position().add(0.0, 2.6, 0.0);
            boolean ok = VoiceBridge.play(p.serverLevel(), at, p.getUUID(), p.getUUID(), 0.5F);
            WendigoMod.LOG.info("[Wendigo] voice playback {} at {}", ok ? "started" : "failed", at);
            if (ok) {
               src.sendSuccess(() -> Component.translatable("wendigo.cmd.voice"), false);
            }

            return ok ? 1 : 0;
         }
      }
   }

   static int summon(CommandSourceStack src, boolean here) {
      ServerPlayer p = src.getPlayer();
      if (p == null) {
         return 0;
      } else {
         ServerLevel l = p.serverLevel();
         WendigoEntity w;
         if (here) {
            Vec3 at = p.position().add(p.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize().scale(8.0));
            BlockPos g = Senses.ground(l, at.x, at.z);
            w = (WendigoEntity)((EntityType)ModEntities.WENDIGO.get()).create(l);
            if (w == null) {
               return 0;
            }

            w.moveTo((double)g.getX() + 0.5, (double)g.getY(), (double)g.getZ() + 0.5, p.getYRot() + 180.0F, 0.0F);
            l.addFreshEntity(w);
            w.emerge();
         } else {
            w = Spawner.spawnNear(l, p, 28.0, 44.0);
         }

         if (w == null) {
            src.sendFailure(Component.translatable("wendigo.cmd.nospot"));
            return 0;
         } else {
            src.sendSuccess(() -> Component.translatable("wendigo.cmd.summoned"), true);
            return 1;
         }
      }
   }
}
