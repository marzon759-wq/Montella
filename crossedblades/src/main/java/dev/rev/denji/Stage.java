package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Development only, never packed into the jar: with DENJI_STAGE set the client makes a world, plays the listed scenes and photographs them. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
public final class Stage {
   private static final String PLAN = System.getProperty("denji.stage", "");
   private static final Minecraft MC = Minecraft.getInstance();
   private static final List<Object[]> CUES = new ArrayList<>();
   private static int at, clock, every, count;
   private static boolean made;
   private static String tag = "";
   private static volatile boolean starting;
   private static int stuck;
   private static int settle;
   private static int victim = -1;
   private static long lastShot = -1;
   private static int waited;
   private static final List<net.minecraft.core.BlockPos> homes = new ArrayList<>();

   private static void cue(int wait, Runnable r) {
      at += wait;
      CUES.add(new Object[]{at, r});
   }

   private static void server(Consumer<ServerPlayer> f) {
      var s = MC.getSingleplayerServer();
      s.execute(() -> {
         try {
            f.accept(s.getPlayerList().getPlayers().get(0));
         } catch (Throwable t) {
            log("SERVER FAIL " + t);
            t.printStackTrace();
         }
      });
   }

   private static void cmd(String c) { server(p -> p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c)); }

   static void log(String s) { System.out.println("[STAGE] " + s); }

   private static Object call(Object o, String name, Class<?>[] t, Object... a) {
      try {
         Method m = Combat.class.getDeclaredMethod(name, t);
         m.setAccessible(true);
         return m.invoke(o, a);
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   }

   @SuppressWarnings("unchecked")
   private static Combat combat(ServerPlayer p) {
      try {
         var f = Combat.class.getDeclaredField("players");
         f.setAccessible(true);
         return ((java.util.Map<ServerPlayer, Combat>)f.get(null)).computeIfAbsent(p, x -> new Combat());
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   }

   private static void set(Object o, String name, Object v) {
      try {
         var f = Combat.class.getDeclaredField(name);
         f.setAccessible(true);
         f.set(o, v);
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   }

   private static Object get(Object o, String name) {
      try {
         var f = Combat.class.getDeclaredField(name);
         f.setAccessible(true);
         return f.get(o);
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   }

   private static void set2(Object o, String name, Object v) throws ReflectiveOperationException {
      var f = Rival.class.getDeclaredField(name);
      f.setAccessible(true);
      f.set(o, v);
   }

   private static void become(ServerPlayer p, int form) {
      Ichigo.progress(p).putInt("CrossedBladesLinks", 1022);
      Combat c = combat(p);
      call(c, "clearAction", new Class[0]);
      set(c, "bound", form <= 3 ? 1 : form <= 24 ? 2 : form <= 33 ? 3 : form <= 49 ? 4 : form <= 59 ? 5 : form <= 62 ? 6 : Wang.is(form) ? 8 : Garou.is(form) ? 9 : 7);
      set(c, "finisherReady", 0);
      set(c, "pursuitReady", 0);
      if (Luffy.is(form)) Luffy.shift(c, p, form); else if (Sung.is(form)) { Shade.dismiss(p); Ichigo.progress(p).putInt("ShadowDeployment", 0); Jin.shift(c, p, form); } else call(c, "choose", new Class[]{ServerPlayer.class, int.class}, p, form);
   }

   private static int asked = -1;
   private static LivingEntity foe(ServerPlayer p, String kind, double far) {
      Vec3 d = Vec3.directionFromRotation(0, p.getYRot()).scale(far);
      if (kind.startsWith("rival")) {
         Rival r = Rival.spawn(p, Integer.parseInt(kind.substring(5)));
         if (r != null) r.moveTo(p.getX() + d.x, p.getY(), p.getZ() + d.z, p.getYRot() + 180, 0);
         return r;
      }
      EntityType<?> t = kind.equals("golem") ? EntityType.IRON_GOLEM : kind.equals("villager") ? EntityType.VILLAGER : kind.equals("husk") ? EntityType.HUSK : EntityType.ZOMBIE;
      Mob m = (Mob)t.create(p.serverLevel());
      m.moveTo(p.getX() + d.x, Saga.floor(p.serverLevel(), p.getX() + d.x, p.getY(), p.getZ() + d.z, p.getY()), p.getZ() + d.z, p.getYRot() + 180, 0);
      m.setNoAi(true);
      p.serverLevel().addFreshEntity(m);
      return m;
   }

   private static void roll(String name, int step) {
      tag = name;
      every = step;
      count = 0;
   }

   private static void place(ServerPlayer p, int n, String where) {
      double x = p.getX(), z = p.getZ();
      if (n >= 0) {
         var l = p.serverLevel();
         var src = l.getChunkSource();
         if (homes.isEmpty()) {
            for (int r = 0; r < 60 && homes.size() < 14; r++) for (int q = -r; q <= r; q++) for (int side = 0; side < 4 && homes.size() < 14; side++) {
               int cx = 64 * (side < 2 ? q : side == 2 ? r : -r), cz = 64 * (side < 2 ? (side == 0 ? r : -r) : q);
               boolean ok = true;
               for (int k = 0; k < 13 && ok; k++) {
                  int bx = cx + (k == 0 ? 0 : (int)(Math.cos(k * 1.05) * (k < 7 ? 22 : 44))), bz = cz + (k == 0 ? 0 : (int)(Math.sin(k * 1.05) * (k < 7 ? 22 : 44)));
                  ok = src.getGenerator().getBiomeSource().getNoiseBiome(bx >> 2, 18, bz >> 2, src.randomState().sampler()).is(net.minecraft.world.level.biome.Biomes.PLAINS);
               }
               if (ok) homes.add(new net.minecraft.core.BlockPos(cx, 0, cz));
            }
            log("homes " + homes.size());
         }
         x = homes.get(n % homes.size()).getX() + 0.5;
         z = homes.get(n % homes.size()).getZ() + 0.5;
      }
      p.serverLevel().getChunkAt(net.minecraft.core.BlockPos.containing(x, 80, z));
      double y = p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
      if (where.equals("cave")) {
         y = 30;
         for (int i = -4; i <= 8; i++) for (int j = -4; j <= 4; j++) for (int k = 0; k < 5; k++) p.serverLevel().setBlock(net.minecraft.core.BlockPos.containing(x + j, y + k, z + i), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
      }
      p.teleportTo(p.serverLevel(), x, y, z, 0, 0);
      p.setHealth(p.getMaxHealth());
   }

   static {
      if (!PLAN.isEmpty()) {
         cue(100, () -> {
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doWeatherCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doImmediateRespawn true");
            cmd("gamerule randomTickSpeed 0");
            cmd("gamerule announceAdvancements false");
            cmd("gamerule sendCommandFeedback false");
            cmd("time set 3000");
            cmd("gamemode survival");
            cmd("effect give @s resistance 9999 4 true");
            Saga.hold = t -> {
               Cinema.Play p = Cinema.mine();
               return p == null ? t > 0 && waited++ < 60 : t > p.t + 1 && waited++ < 3000;
            };
         });
         int n = 0;
         cue(160, () -> server(p -> place(p, 0, "")));
         for (String s : PLAN.split(",")) {
            String[] a = s.split("\\.");
            int id = n++;
            if (a[0].equals("sheet")) {
               cue(10, () -> MC.setScreen(new Sheet(Integer.parseInt(a[1]), a.length > 2 ? Integer.parseInt(a[2]) : -1)));
               cue(30, () -> photo("sheet_" + a[1] + (a.length > 2 ? "_" + a[2] : "")));
               cue(5, () -> MC.setScreen(null));
            } else if (a[0].equals("menu")) {
               // menu.<form>: the form menu, before and after each of its three switches has been clicked
               int f = Integer.parseInt(a[1]);
               cue(20, () -> server(p -> { place(p, id, ""); p.setGameMode(GameType.SURVIVAL); Trials.grant(p, false); become(p, f); for (Trials.Kind k : Trials.Kind.values()) if (k != Trials.Kind.REBIRTH) Trials.did(p, k, 5); }));
               cue(20, () -> settle = 1500);
               cue(60, () -> {
                  try { var q = Client.View.class.getDeclaredField("packet"); q.setAccessible(true); for (var k : FormScreen.class.getDeclaredConstructors()) { k.setAccessible(true); MC.setScreen((FormScreen)k.newInstance(q.get(Client.local()))); } }
                  catch (Exception x) { log("menu " + x); }
               });
               cue(20, () -> photo("menu_" + f + "_0"));
               if (Garou.is(f)) {
               cue(5, () -> { FormScreen m = (FormScreen)MC.screen; log("switches " + GarouTune.level() + GarouTune.shake() + GarouTune.flash()); for (int u : new int[]{170, 230, 275}) log("click " + m.mouseClicked(m.left + u * m.scale, m.top + 221 * m.scale, 0)); log("switches " + GarouTune.level() + GarouTune.shake() + GarouTune.flash()); });
               cue(10, () -> photo("menu_" + f + "_1"));
               cue(5, () -> { FormScreen m = (FormScreen)MC.screen; for (int u : new int[]{170, 170, 170, 230, 275}) m.mouseClicked(m.left + u * m.scale, m.top + 221 * m.scale, 0); log("switches " + GarouTune.level() + GarouTune.shake() + GarouTune.flash()); MC.setScreen(null); });
               } else cue(5, () -> MC.setScreen(null));
            } else if (a[0].equals("rite")) {
               int f = Integer.parseInt(a[1]);
               cue(20, () -> server(p -> place(p, id, "")));
               cue(60, () -> server(p -> become(p, f <= 3 ? f - 1 : f <= 24 ? (f == 11 ? 12 : 11) : Garou.is(f) ? (f == 90 ? 91 : f - 1) : Wang.is(f) ? (f == 63 ? 64 : f == 90 ? 91 : f - 1) : f == 41 ? 42 : f > 41 ? 41 : 31)));
               cue(30, () -> {
                  roll("rite_" + f, 6);
                  server(p -> {
                     Combat c = combat(p);
                     set(c, "nextForm", f);
                     call(c, "begin", new Class[]{ServerPlayer.class, Denji.Move.class}, p, f == 2 ? Denji.Move.TRANSFORM : f == 3 ? Denji.Move.AWAKEN : Denji.Move.SHIFT);
                  });
               });
               cue(110, () -> every = 0);
            } else if (a[0].equals("reelrite")) {
               // reelrite.<form>.<place>: the change into a form as one film with its sounds
               int f = Integer.parseInt(a[1]);
               cue(20, () -> { StageReel.chase = -1; StageReel.chased = false; server(p -> { place(p, Integer.parseInt(a[2]), ""); become(p, f == 63 ? 64 : f == 90 ? 91 : f - 1); }); });
               cue(60, () -> settle = 1500);
               cue(20, () -> { MC.gui.getChat().clearMessages(true); MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); MC.player.setXRot(-6); StageReel.start(String.format("%02d_rite_%d", id, f)); });
               cue(12, () -> server(p -> { Combat c = combat(p); set(c, "nextForm", f); call(c, "begin", new Class[]{ServerPlayer.class, Denji.Move.class}, p, Denji.Move.SHIFT); }));
               cue(100, () -> StageReel.stop());
               cue(20, () -> MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            } else if (a[0].equals("reel")) {
               // reel.<form>.<ticks of fighting>.<foe>.<keys joined with +>.<place>
               int f = Integer.parseInt(a[1]), fight = Integer.parseInt(a[2]);
               String[] all = fight > 0 && a.length > 4 ? a[4].split("[+]") : new String[0];
               // a list that ends in EXECUTION is one unbroken take: the fight, then the finisher
               boolean end = all.length > 0 && all[all.length - 1].equals("EXECUTION");
               String[] keys = end ? java.util.Arrays.copyOf(all, all.length - 1) : all;
               int war = end ? fight - (Wang.live(f) ? 168 : 90) : fight;
               boolean[] filmed = {false};
               cue(1, () -> { MC.options.keyUp.setDown(false); MC.options.keySprint.setDown(false); MC.options.autoJump().set(true); cmd("gamerule denjiTerrainDamage " + !end); });
               cue(20, () -> { StageReel.chase = -1; server(p -> { place(p, a.length > 5 ? Integer.parseInt(a[5]) : id, ""); become(p, f); p.getInventory().setItem(0, f == 1 ? new net.minecraft.world.item.ItemStack(Relics.POCHITA.get()) : net.minecraft.world.item.ItemStack.EMPTY); }); });
               cue(60, () -> settle = 1500);
               cue(5, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                  p.setYRot(0);
                  p.removeAllEffects();
                  p.setInvulnerable(true);
                  p.getFoodData().eat(20, 1);
                  LivingEntity v = foe(p, a[3], fight > 0 ? 7 : 3);
                  if (fight > 0) {
                     v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
                     v.setHealth(400);
                     if (v instanceof Mob m) m.setNoAi(false);
                  } else {
                     ((Mob)v).setNoAi(true);
                     v.setHealth(Math.min(v.getHealth(), 30));
                  }
                  victim = v.getId();
               }));
               cue(12, () -> {
                  tag = "reel";
                  waited = 0;
                  StageReel.chase = victim;
                  StageReel.chased = false;
                  MC.gui.getChat().clearMessages(true);
                  MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                  StageReel.start(String.format("%02d_%d", id, f));
               });
               for (int t = 0; t < fight; t += 2) {
                  int tt = t;
                  cue(2, () -> {
                     StageReel.chase = Boolean.getBoolean("denji.blind") ? -1 : victim; // the server may name him late
                     if (Cinema.mine() != null) StageReel.chased = true;
                     if (StageReel.chased) { MC.options.keyUp.setDown(false); return; }
                     var foe = MC.level.getEntity(victim);
                     if (end && tt == war) cmd("gamerule denjiTerrainDamage true");
                     boolean go = foe != null && Cinema.mine() == null && !(filmed[0] && Wang.live(f)) && foe.distanceTo(MC.player) > 2.6;
                     MC.options.keyUp.setDown(go);
                     MC.options.keySprint.setDown(go);
                     int now = keys.length == 0 ? -1 : tt * (keys.length + 1) / war - 1, was = keys.length == 0 ? -1 : (tt - 2) * (keys.length + 1) / war - 1;
                     server(p -> {
                        if (p.isAlive()) p.setHealth(p.getMaxHealth());
                        set(combat(p), "blood", 100);
                        set(combat(p), "energy", 100);
                        if (end) set(combat(p), "pursuitReady", p.tickCount + 100);
                        if (end && tt >= war) {
                           if (!filmed[0] && tt >= war + 8 && p.serverLevel().getEntity(victim) instanceof LivingEntity v && !Saga.busy(p)
                              && p.distanceTo(v) < 5 && p.onGround() && v.onGround()) {
                              v.setHealth(30);
                              call(combat(p), "clearAction", new Class[0]);
                              set(combat(p), "drive", 100);
                              set(combat(p), "finisherReady", 0);
                              v.setHealth(300);
                              Combat.input(p, Denji.Key.EXECUTION);
                              filmed[0] = combat(p).move == Denji.Move.EXECUTION;
                              log("finisher " + f + " " + filmed[0] + " film=" + Saga.busy(p) + " his=" + (v instanceof Rival rr ? rr.move() : ""));
                           }
                           return;
                        }
                        if (now >= 0 && now < keys.length && now != was) {
                           // MOB and BURN are no keys: a blow and a hurt that come from outside the mod
                           if (keys[now].equals("MOB") || keys[now].equals("BURN")) {
                              boolean mob = keys[now].equals("MOB");
                              var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.level());
                              z.setPos(p.position());
                              var how = mob ? p.damageSources().mobAttack(z) : p.damageSources().onFire();
                              p.setInvulnerable(false);
                              p.setHealth(p.getMaxHealth());
                              p.invulnerableTime = 0;
                              log(keys[now] + " frame " + StageReel.at() + " " + p.hurt(how, 2) + " " + (p.serverLevel().getEntity(victim) instanceof LivingEntity v && v.hurt(how, 2)));
                           } else if (keys[now].startsWith("RANK")) Ichigo.progress(p).putInt("ShadowDeployment", Integer.parseInt(keys[now].substring(4)));
                           else Combat.input(p, Denji.Key.valueOf(keys[now]));
                        }
                        else if (now >= 0 && now < keys.length && !keys[now].equals("SLASH") && !keys[now].equals("MOB") && !keys[now].equals("BURN") && !keys[now].startsWith("RANK") && asked != now * 1000 + id) {
                           // the key is held until he gets round to it
                           String m = combat(p).move.name();
                           if (m.equals("IDLE") || m.startsWith("SLASH")) Combat.input(p, Denji.Key.valueOf(keys[now]));
                           else asked = now * 1000 + id;
                        }
                        else if (tt > 10 && tt % 6 == 0) Combat.input(p, Denji.Key.SLASH);
                     });
                  });
               }
               if (fight > 0) cue(1, () -> { MC.options.keyUp.setDown(false); MC.options.keySprint.setDown(false); });
               if (fight == 0) cue(2, () -> {
                  starting = true;
                  server(p -> {
                     LivingEntity v = (LivingEntity)p.serverLevel().getEntity(victim);
                     p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
                     set(combat(p), "drive", 100);
                     Combat.input(p, Denji.Key.EXECUTION);
                     log("reel " + s + " busy=" + Saga.busy(p) + " foe=" + v.position().subtract(p.position()));
                     if (!Saga.busy(p)) starting = false;
                  });
               });
               cue(8, () -> { StageReel.stop(); StageReel.chase = -1; });
            } else if (a[0].equals("dig")) {
               cue(20, () -> server(p -> place(p, Integer.parseInt(a[1]), "")));
               cue(60, () -> settle = 1500);
               for (int i = 0; i < 4; i++) {
                  int k = i;
                  cue(20, () -> server(p -> {
                     var l = p.serverLevel();
                     double x = p.getX() + 24 * k + 8, z = p.getZ() + 14;
                     Vec3 at = new Vec3(x, Saga.floor(l, x, p.getY() + 6, z, p.getY() + 6), z);
                     long t0 = System.nanoTime();
                     Destruction.carve(p, l, at, 7 + k, 1.6, new Vec3(0, -1, 0), true);
                     long t1 = System.nanoTime();
                     StringBuilder cost = new StringBuilder();
                     for (int w = 0; w < 6; w++) { long q = System.nanoTime(); Destruction.work(l); cost.append(String.format(" %.1f", (System.nanoTime() - q) / 1e6)); }
                     int worst = 0;
                     // the steepest step anywhere in the crater
                     for (int i1 = -10; i1 <= 10; i1++) for (int j1 = -10; j1 <= 10; j1++) {
                        int h = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int)x + i1, (int)z + j1), h2 = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int)x + i1 + 1, (int)z + j1);
                        if (Math.abs(h - h2) > worst) worst = Math.abs(h - h2);
                     }
                     log(String.format("dig r=%d plan=%.1fms ticks=%s step=%d", 7 + k, (t1 - t0) / 1e6, cost, worst));
                  }));
               }
               cue(10, () -> {});
            } else if (a[0].equals("duel")) {
               // duel.<form>.<rival form>.<ticks>.<place>: a player with quick hands against a rival who fights back
               int f = Integer.parseInt(a[1]), len = Integer.parseInt(a[3]);
               cue(20, () -> { MC.options.keyUp.setDown(false); MC.options.keySprint.setDown(false); MC.options.autoJump().set(false); server(p -> { place(p, Integer.parseInt(a[4]), ""); become(p, f); p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY); }); });
               cue(60, () -> settle = 1500);
               cue(5, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                  p.setYRot(0); p.setInvulnerable(false); p.removeAllEffects();
                  p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);
                  p.setHealth(40);
                  LivingEntity v = foe(p, "rival" + a[2], 6);
                  v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(900);
                  v.setHealth(900);
                  ((Rival)v).setTarget(p);
                  victim = v.getId();
               }));
               cue(14, () -> {
                  tag = "combo"; waited = 0; StageReel.chase = -1; StageReel.chased = false;
                  MC.gui.getChat().clearMessages(true);
                  MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                  TargetLock.confirm(victim);
                  StageReel.start(String.format("%02d_duel_%d_%s", id, f, a[2]));
               });
               String[] was = {"", ""};
               int[] n0 = {0, 0};
               for (int t = 0; t < len; t++) {
                  int tt = t;
                  cue(1, () -> {
                     if (tt == len - 1) { StageReel.stop(); MC.options.keyUp.setDown(false); TargetLock.clear(); return; }
                     var foe = MC.level.getEntity(victim);
                     Cinema.Play scene = Cinema.mine();
                     MC.options.keyUp.setDown(foe != null && scene == null && foe.distanceTo(MC.player) > 3);
                     if (scene != null && scene.scene.victim() == MC.player.getId() && scene.t == scene.script.opening() + 4) Denji.NET.sendToServer(new Denji.Input(tt % 2 == 0 ? Denji.Key.GUARD : Denji.Key.DODGE_LEFT));
                     server(p -> {
                        Combat c = combat(p);
                        Rival r = (Rival)p.serverLevel().getEntity(victim);
                        if (r == null) return;
                        set(c, "energy", 100); set(c, "drive", 100); p.setHealth(40);
                        String now = get(c, "move") + (Saga.busy(p) ? " SAGA" : "") + ((int)get(c, "thrownAt") >= 0 ? " THROWN" : "") + ((int)get(c, "techUntil") > p.tickCount ? " DOWN" : "") + ((int)get(c, "streak") > 1 && p.tickCount - (int)get(c, "streakAt") < 50 ? " x" + get(c, "streak") : "");
                        String his = r.move();
                        if (!now.equals(was[0]) || !his.equals(was[1])) log(String.format("t%d me=%s rival=%s d=%.1f hp=%.0f/%.0f", tt, now, his, p.distanceTo(r), p.getHealth(), r.getHealth()));
                        was[0] = now; was[1] = his;
                        if (Saga.busy(p)) return;
                        if ((int)get(c, "thrownAt") >= 0 || (int)get(c, "techUntil") > p.tickCount) { if (tt % 3 == 0) Combat.input(p, Denji.Key.DODGE_LEFT); return; }
                        int left = r.due();
                        if ((left == 2 || left == 3) && n0[0] == 0) { n0[0] = 7; Combat.input(p, Denji.Key.GUARD); return; }
                        if (n0[0] > 0 && --n0[0] == 0) Combat.input(p, Denji.Key.RELEASE);
                        if (n0[0] > 0) return;
                        String[] keys = {"SLASH", "SLASH", "SLASH", "CYCLONE", "SLASH", "SLASH", "DASH", "HOOK", "SLASH", "DIVE", "SLASH"};
                        if ((int)get(c, "counterUntil") > p.tickCount) Combat.input(p, Denji.Key.SLASH);
                        else if (tt % 9 == 0 && tt > 20) { try { Combat.input(p, Denji.Key.valueOf(keys[n0[1]++ % keys.length])); } catch (IllegalArgumentException x) { Combat.input(p, Denji.Key.SLASH); } }
                     });
                  });
               }
            } else if (a[0].equals("grab")) {
               // grab.<form>.<kind><variant>.<foe>.<place>[.<answer>]; answer: guard, left, right, by (the rival does it to the player), none
               int f = Integer.parseInt(a[1]), kind = a[2].charAt(0) - '0', var = a[2].charAt(1) - '0';
               String how = a.length > 5 ? a[5] : "none";
               boolean by = how.startsWith("by");
               cue(20, () -> { MC.options.keyUp.setDown(false); MC.options.keySprint.setDown(false); server(p -> { place(p, Integer.parseInt(a[4]), ""); become(p, by ? 41 : f); p.getInventory().setItem(0, by || f != 1 ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(Relics.POCHITA.get())); }); });
               cue(60, () -> settle = 1500);
               cue(5, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                  p.setYRot(0); p.setInvulnerable(true); p.removeAllEffects();
                  LivingEntity v = foe(p, by ? "rival" + f : a[3], 4.5);
                  ((Mob)v).setNoAi(true);
                  v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
                  v.setHealth(400);
                  victim = v.getId();
               }));
               cue(14, () -> {
                  tag = "combo"; waited = 0; StageReel.chase = -1; StageReel.chased = false;
                  MC.gui.getChat().clearMessages(true);
                  MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                  TargetLock.confirm(victim);
                  StageReel.start(String.format("%02d_%d_%s_%s", id, f, a[2], how));
               });
               int[] begun = {0};
               cue(18, () -> server(p -> {
                  Mob v = (Mob)p.serverLevel().getEntity(victim);
                  Saga.luck = how.startsWith("rival") ? 1 : -1;
                  begun[0] = p.tickCount;
                  if (by) {
                     v.setNoAi(false);
                     boolean ok = false;
                     try {
                        v.setTarget(p);
                        if (kind == 0) { var m = Rival.class.getDeclaredMethod("film"); m.setAccessible(true); set2(v, "locked", p); ok = (boolean)m.invoke(v); }
                        else { var m = Rival.class.getDeclaredMethod("live", int.class, int.class, LivingEntity.class, float.class); m.setAccessible(true); ok = (boolean)m.invoke(v, kind, var, p, 18F); }
                     } catch (Exception x) { log("by " + x); }
                     v.setNoAi(true);
                     log("grab " + s + " " + ok);
                  } else log("grab " + s + " " + call(combat(p), "film", new Class[]{ServerPlayer.class, LivingEntity.class, int.class, int.class}, p, v, kind, var));
               }));
               int len = Script.of(kind, f, var).length + 34;
               for (int t = 0; t < len; t++) {
                  int tt = t;
                  cue(1, () -> {
                     if (tt == len - 1) { StageReel.stop(); Saga.luck = 0; TargetLock.clear(); return; }
                     if (!by || how.equals("by")) return;
                     Cinema.Play p = Cinema.mine();
                     Script q = Script.of(kind, f, var);
                     if (p != null && p.t == q.opening() + 4) Denji.NET.sendToServer(new Denji.Input(how.equals("byguard") ? Denji.Key.GUARD : how.equals("byleft") ? Denji.Key.DODGE_LEFT : Denji.Key.DODGE_RIGHT));
                  });
               }
            } else if (a[0].equals("moves") || a[0].equals("eyes")) {
               // moves.<form>.<foe>.<place>[.<move+move>]: every ordinary move once, seen from the side
               int f = Integer.parseInt(a[1]);
               String list = a.length > 4 ? a[4] : f == 1 ? "punch+punch+punch+saw_throw+plunge" : f <= 3 ? "slash1+slash2+slash3+slash4+slash5+counter+smash+hook+cyclone+dive+rip+dash+saw_throw+rev_rush+plunge+overdrive"
                  : "slash1+slash2+slash3+slash4+slash5+counter+smash+lunge+flurry+dash+wave+cross+burst+signature" + (f == 16 || f == 15 || f == 22 || f == 24 ? "+cero" : "") + (f == 18 || f >= 23 ? "+ultimate" : "") + (f > 30 ? "+grip" : "");
               String[] mv = list.split("[+]");
               Vec3[] home = new Vec3[2];
               cue(1, () -> cmd("gamerule denjiTerrainDamage false"));
               cue(20, () -> server(p -> { place(p, Integer.parseInt(a[3]), ""); become(p, f); p.getInventory().setItem(0, f == 1 ? new net.minecraft.world.item.ItemStack(Relics.POCHITA.get()) : net.minecraft.world.item.ItemStack.EMPTY); }));
               cue(60, () -> settle = 1500);
               cue(5, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                  p.setYRot(0); p.setInvulnerable(true); p.removeAllEffects();
                  LivingEntity v = foe(p, a[2], 2.7);
                  v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); v.setHealth(1000);
                  victim = v.getId(); home[0] = p.position(); home[1] = v.position();
               }));
               cue(12, () -> {
                  var eye = new net.minecraft.world.entity.decoration.ArmorStand(MC.level, 0, 0, 0);
                  Vec3 h = MC.player.position(), e0 = h.add(-4.0, 0.6, -2.2); while (!MC.level.getBlockState(net.minecraft.core.BlockPos.containing(e0.add(0, 1.2, 0))).isAir() && e0.y < h.y + 6) e0 = e0.add(0, 0.5, 0); Vec3 e = e0, to = h.add(0, 1.2, 2.4).subtract(e.add(0, eye.getEyeHeight(), 0));
                  float yaw = (float)Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float)-Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
                  eye.absMoveTo(e.x, e.y, e.z, yaw, pitch); eye.setYHeadRot(yaw); eye.yHeadRotO = yaw; eye.yBodyRot = yaw;
                  MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                  MC.options.hideGui = true;
                  if (a[0].equals("moves")) MC.setCameraEntity(eye); else MC.options.hideGui = false;
                  StageReel.start(String.format("%02d_%d", id, f));
               });
               for (String m : mv) {
                  Denji.Move move = Denji.Move.valueOf(m.toUpperCase());
                  cue(1, () -> server(p -> {
                     Combat c = combat(p);
                     call(c, "clearAction", new Class[0]);
                     p.connection.teleport(home[0].x, home[0].y, home[0].z, 0, 0);
                     p.setDeltaMovement(Vec3.ZERO);
                     if (p.serverLevel().getEntity(victim) instanceof LivingEntity v) { v.teleportTo(home[1].x, home[1].y, home[1].z + (m.equals("wave") || m.equals("cero") || m.equals("ultimate") || f >= 50 && (m.equals("lunge") || m.equals("grip")) ? 5 : 0)); v.setDeltaMovement(Vec3.ZERO); v.setHealth(1000); v.removeAllEffects(); }
                  }));
                  cue(3, () -> { log("move " + f + " " + m + " @" + StageReel.at()); server(p -> { Combat c = combat(p); set(c, "energy", 100); set(c, "blood", 100); set(c, "target", victim);
                     if (move == Denji.Move.EXECUTION && p.serverLevel().getEntity(victim) instanceof Mob v) { v.setNoAi(false); v.goalSelector.removeAllGoals(g -> true); v.targetSelector.removeAllGoals(g -> true); set(c, "finishId", v.getUUID()); set(c, "lostSight", 0); }
                     call(c, "begin", new Class[]{ServerPlayer.class, Denji.Move.class}, p, move); }); });
                  cue(Wang.length(f, move) + 3, () -> {});
               }
               cue(8, () -> { StageReel.stop(); MC.setCameraEntity(MC.player); MC.options.hideGui = false; });
            } else if (a[0].equals("feat")) {
               // feat.<form>.<move>[.<place>] : a hill and a wood are built, the blow is struck, and what is left is walked through
               int f = Integer.parseInt(a[1]);
               Denji.Move move = Denji.Move.valueOf(a[2].toUpperCase());
               cue(1, () -> cmd("gamerule denjiTerrainDamage true"));
               cue(8, () -> server(p -> { place(p, a.length > 3 ? Integer.parseInt(a[3]) : id, ""); become(p, f); p.getInventory().clearContent(); }));
               cue(30, () -> server(p -> {
                  var l = p.serverLevel(); int bx = p.getBlockX(), bz = p.getBlockZ(), by = p.getBlockY();
                  for (int x = -24; x <= 24; x++) for (int z = 10; z <= 58; z++) {
                     double r = Math.hypot(x, z - 34), h = r > 24 ? 0 : 24 * Math.pow(Math.cos(r / 24 * Math.PI / 2), 1.3) + 1.6 * Math.sin(x * 0.7) * Math.cos(z * 0.6);
                     int g = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx + x, bz + z);
                     for (int y = g; y < by + h; y++) l.setBlock(new net.minecraft.core.BlockPos(bx + x, y, bz + z), (y + 1 >= by + h ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : y + 4 >= by + h ? net.minecraft.world.level.block.Blocks.DIRT : net.minecraft.world.level.block.Blocks.STONE).defaultBlockState(), 2);
                  }
                  for (int i = 0; i < 26; i++) { int x = bx - 20 + i * 37 % 41, z = bz + 7 + i * 13 % 34; p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "place feature minecraft:oak " + x + " " + l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + " " + z); }
               }));
               cue(60, () -> settle = 1500);
               cue(5, () -> {
                  Vec3 h = MC.player.position(), e = h.add(-17, 13, -13), to = h.add(2, 5, 16).subtract(e);
                  var eye = new net.minecraft.world.entity.decoration.ArmorStand(MC.level, 0, 0, 0);
                  float yaw = (float)Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float)-Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
                  eye.absMoveTo(e.x, e.y, e.z, yaw, pitch); eye.setYHeadRot(yaw); eye.yHeadRotO = yaw; eye.yBodyRot = yaw;
                  MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); MC.options.hideGui = true; MC.setCameraEntity(eye);
                  StageReel.start(String.format("%02d_%d_%s", id, f, a[2]));
               });
               cue(4, () -> { log("move " + f + " " + a[2] + " @" + StageReel.at()); server(p -> { Combat c = combat(p); set(c, "energy", 100); set(c, "blood", 100); p.setYRot(0); p.setXRot(0); p.setInvulnerable(true); call(c, "begin", new Class[]{ServerPlayer.class, Denji.Move.class}, p, move); }); });
               double[] worst = {0};
               cue(90, () -> server(p -> { for (long t : p.server.tickTimes) worst[0] = Math.max(worst[0], t / 1e6); }));
               cue(1, () -> { StageReel.stop(); MC.setCameraEntity(MC.player); MC.options.hideGui = false; server(p -> {
                  // can one walk straight on, a step of one block at a time?
                  var l = p.serverLevel(); int far = 0; double y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ());
                  for (int w = 1; w < 60; w++) { int g = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ() + w); if (Math.abs(g - y) > 1) break; y = g; far = w; }
                  log(String.format("feat %d %s worst %.1f ms walk %d of 59", f, a[2], worst[0], far));
               }); });
            } else if (a[0].equals("ttk")) {
               // ttk.<form>.<rival form>[.pass] : how long a fight lasts, nobody healed, nobody spared
               int f = Integer.parseInt(a[1]); boolean pass = a.length > 3;
               cue(1, () -> { cmd("difficulty normal"); cmd("gamerule doMobSpawning false"); });
               cue(8, () -> server(p -> { place(p, id, ""); become(p, f); p.getInventory().clearContent(); p.setGameMode(GameType.SURVIVAL); }));
               cue(20, () -> settle = 1500);
               cue(10, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                  p.setInvulnerable(false); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
                  LivingEntity v = foe(p, "rival" + a[2], 5); ((Rival)v).setTarget(p); victim = v.getId();
                  log(String.format("ttk %d-%s start me=%.0f rival=%.0f", f, a[2], p.getMaxHealth(), v.getMaxHealth()));
               }));
               boolean[] over = {false};
               for (int t = 0; t < 1300; t++) { int tt = t; cue(1, () -> { if (!over[0]) server(p -> {
                  if (over[0]) return;
                  LivingEntity v = p.serverLevel().getEntity(victim) instanceof LivingEntity x ? x : null;
                  if (v == null || !v.isAlive() || !p.isAlive() || p.getHealth() < 1.5F || tt == 1299 || tt % 300 == 299) {
                     log(String.format("ttk %d-%s%s t=%.1fs me=%.1f rival=%.1f", f, a[2], pass ? " pass" : "", tt / 20.0, p.getHealth(), v == null ? 0 : v.getHealth()));
                     if (tt % 300 != 299 || tt == 1299) { over[0] = true; if (v != null) v.discard(); p.setHealth(p.getMaxHealth()); at = at; return; }
                  }
                  if (pass || Saga.busy(p)) return;
                  p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
                  if (p.distanceTo(v) > 3 && tt % 10 == 0) p.connection.teleport(p.getX() + (v.getX() - p.getX()) * 0.5, Math.max(p.getY(), v.getY()), p.getZ() + (v.getZ() - p.getZ()) * 0.5, p.getYRot(), p.getXRot());
                  Denji.Key[] k = {Denji.Key.SLASH, Denji.Key.SLASH, Denji.Key.SLASH, Denji.Key.CYCLONE, Denji.Key.SLASH, Denji.Key.SLASH, Denji.Key.HOOK, Denji.Key.SLASH, Denji.Key.DIVE, Denji.Key.SLASH, Denji.Key.ULTIMATE};
                  if (tt % 9 == 0) Combat.input(p, k[tt / 9 % k.length]);
               }); }); }
            } else if (a[0].equals("fin")) {
               // fin.<form>.<foe> : what the finisher takes
               int f = Integer.parseInt(a[1]);
               cue(8, () -> server(p -> { place(p, id, ""); become(p, f); p.getInventory().clearContent(); p.setGameMode(GameType.SURVIVAL); p.setInvulnerable(true); Saga.luck = -1; }));
               cue(20, () -> settle = 1500);
               cue(10, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                  LivingEntity v = foe(p, a[2], 3); victim = v.getId(); v.setHealth(v.getMaxHealth());
                  if (v instanceof Mob m) { m.setNoAi(false); m.goalSelector.removeAllGoals(g -> true); m.targetSelector.removeAllGoals(g -> true); }
                  p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
                  set(combat(p), "drive", 100); set(combat(p), "energy", 100); set(combat(p), "target", victim);
                  log("fin " + f + " " + a[2] + " start " + v.getMaxHealth() + " busy " + Saga.busy(p) + " " + get(combat(p), "move"));
               }));
               boolean[] told = {false};
               for (int q = 0; q < 12; q++) cue(5, () -> server(p -> { if (!told[0] && !(p.serverLevel().getEntity(victim) instanceof LivingEntity x && x.getHealth() < x.getMaxHealth()) && combat(p).move == Denji.Move.IDLE && !Saga.busy(p)) { set(combat(p), "drive", 100); set(combat(p), "finisherReady", 0); Combat.input(p, Denji.Key.EXECUTION); } }));
               for (int q = 0; q < 60; q++) cue(q == 0 ? 60 : 8, () -> server(p -> { if (told[0] || Saga.busy(p) || combat(p).move == Denji.Move.EXECUTION) return; told[0] = true; LivingEntity v = p.serverLevel().getEntity(victim) instanceof LivingEntity x ? x : null; log("fin " + f + " " + a[2] + " left " + (v == null || !v.isAlive() ? "dead" : v.getHealth() + "/" + v.getMaxHealth())); }));
            } else if (a[0].equals("reborn")) {
               // reborn.<form before>.<form after> : the gate, the fall and the rising
               int f = Integer.parseInt(a[1]), g = Integer.parseInt(a[2]);
               cue(1, () -> { cmd("difficulty normal"); cmd("gamerule doMobSpawning false"); });
               cue(8, () -> server(p -> { place(p, id, ""); become(p, f); p.setGameMode(GameType.SURVIVAL); p.setInvulnerable(false);
                  int b = Trials.family(g); Trials.grant(p, false); int[] had = Trials.needs(g).clone(); had[had.length - 1] = 0;
                  var t = Ichigo.progress(p).getCompound("CrossedTrials").getCompound("b" + b); t.putInt("rank", Trials.required(g) - 1); t.putIntArray("steps", had); Trials.send(p, b); }));
               cue(20, () -> settle = 1500);
               cue(20, () -> server(p -> { LivingEntity z = foe(p, "husk", 3);
                  log("reborn before form=" + combat(p).form + " open=" + Trials.open(p, g) + " next=" + Trials.gate(p, combat(p), Denji.Key.START));
                  Combat.input(p, Denji.Key.START); log("reborn after key form=" + combat(p).form + " nextForm=" + combat(p).nextForm + " move=" + combat(p).move);
                  if (combat(p).move != Denji.Move.IDLE) call(combat(p), "clearAction", new Class[0]);
                  call(combat(p), "choose", new Class[]{ServerPlayer.class, int.class}, p, f); }));
               cue(70, () -> server(p -> { LivingEntity z = foe(p, "husk", 3); call(combat(p), "clearAction", new Class[0]); p.removeAllEffects(); p.setHealth(1); p.invulnerableTime = 0; log("reborn hurt " + p.hurt(p.damageSources().mobAttack(z), 400) + " hp=" + p.getHealth() + " move=" + combat(p).move); }));
               cue(10, () -> count = 0);
               cue(120, () -> server(p -> log("reborn end alive=" + p.isAlive() + " hp=" + p.getHealth() + " form=" + combat(p).form + " open=" + Trials.open(p, g) + " rank=" + Trials.rank(p, Trials.family(g)))));
            } else if (a[0].equals("copy")) {
               // copy.<garou form>.<form-MOVE+form-MOVE...>: what he has learned from others, each once, with what it did to the one before him
               int f = Integer.parseInt(a[1]);
               cue(20, () -> server(p -> { place(p, 5, ""); become(p, f); p.getInventory().clearContent(); }));
               cue(60, () -> settle = 1500);
               cue(5, () -> { MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); StageReel.start(String.format("%02d_copy_%d", id, f)); });
               for (String m : a[2].split("[+]")) {
                  int form = Integer.parseInt(m.substring(0, m.indexOf('-')));
                  Denji.Move move = Denji.Move.valueOf(m.substring(m.indexOf('-') + 1));
                  float[] was = {0, 0};
                  Vec3[] from = {null};
                  cue(4, () -> server(p -> {
                     p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48)).forEach(x -> { if (x != p) x.discard(); });
                     call(combat(p), "clearAction", new Class[0]);
                     p.setYRot(0); p.setXRot(0); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 0);
                     p.setInvulnerable(true);
                     LivingEntity v = foe(p, "husk", 3.2);
                     v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); v.setHealth(1000);
                     if (v instanceof Mob live) { live.setNoAi(false); live.goalSelector.removeAllGoals(g -> true); live.targetSelector.removeAllGoals(g -> true); }
                     victim = v.getId(); from[0] = v.position();
                     Ichigo.progress(p).putInt("GarouTechnique", form << 8 | move.ordinal());
                     Ichigo.progress(p).putIntArray("GarouTechniques", new int[]{form << 8 | move.ordinal()});
                  }));
                  cue(4, () -> { log("move " + f + " c" + form + "_" + move + " @" + StageReel.at()); server(p -> {
                     Combat c = combat(p); set(c, "energy", 100); set(c, "blood", 100); set(c, "target", victim);
                     p.setShiftKeyDown(true);
                     call(c, "begin", new Class[]{ServerPlayer.class, Denji.Move.class}, p, Denji.Move.SIGNATURE);
                     p.setShiftKeyDown(false);
                  }); });
                  cue(46, () -> server(p -> { if (p.serverLevel().getEntity(victim) instanceof LivingEntity v) log(String.format("copy %d %d %s damage=%.1f pushed=%.1f", f, form, move, 1000 - v.getHealth(), v.position().distanceTo(from[0]))); else log("copy " + form + " " + move + " gone"); }));
               }
               cue(8, () -> StageReel.stop());
            } else if (a[0].equals("combo")) {
               int f = Integer.parseInt(a[1]);
               cue(20, () -> server(p -> { place(p, id, ""); become(p, f); }));
               cue(60, () -> server(p -> victim = foe(p, a[2], 2.5).getId()));
               cue(20, () -> roll("combo_" + f, 4));
               for (int i = 0; i < 26; i++) cue(5, () -> server(p -> {
                  if (p.serverLevel().getEntity(victim) instanceof LivingEntity v && !Saga.busy(p)) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
                  Combat.input(p, Denji.Key.SLASH);
               }));
               cue(70, () -> { every = 0; server(p -> log("combo end victim=" + p.serverLevel().getEntity(victim) + " player=" + p.position())); });
            } else {
               int f = Integer.parseInt(a[0]);
               String who = a.length > 1 ? a[1] : "golem", where = a.length > 2 ? a[2] : "";
               int step = a.length > 3 ? Integer.parseInt(a[3]) : 5;
               cue(20, () -> { cmd("gamerule denjiTerrainDamage " + !where.equals("nodig")); server(p -> { place(p, id, where); become(p, f); }); });
               cue(60, () -> settle = 1500);
               cue(5, () -> server(p -> {
                  p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, p.getBoundingBox().inflate(48)).forEach(net.minecraft.world.entity.Entity::discard);
                  LivingEntity v = foe(p, who.startsWith("by") ? "rival" + who.substring(2) : who, 3);
                  victim = v.getId();
                  if (where.equals("night")) p.serverLevel().setDayTime(18000);
               }));
               cue(10, () -> {
                  MC.gui.getChat().clearMessages(true);
                  waited = 0;
                  roll(f + "_" + who + where, step);
                  starting = true;
                  server(p -> {
                     LivingEntity v = (LivingEntity)p.serverLevel().getEntity(victim);
                     p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
                     if (who.startsWith("by")) {
                        ((Rival)v).setTarget(p);
                        try {
                           Method m = Rival.class.getDeclaredMethod("film");
                           m.setAccessible(true);
                           log("rival film " + m.invoke(v));
                        } catch (Exception e) {
                           throw new RuntimeException(e);
                        }
                     } else {
                        set(combat(p), "drive", 100);
                        Combat.input(p, Denji.Key.EXECUTION);
                     }
                     log("scene " + s + " busy=" + Saga.busy(p) + " hp=" + v.getHealth() + "/" + v.getMaxHealth());
                     if (!Saga.busy(p)) starting = false;
                  });
               });
               cue(40, () -> {
                  every = 0;
                  server(p -> {
                     var v = p.serverLevel().getEntity(victim);
                     log("end " + s + " busy=" + Saga.busy(p) + " player=" + p.position() + " hp=" + p.getHealth() + " wall=" + p.isInWall() + " noPhysics=" + p.noPhysics + " fly=" + p.getAbilities().mayfly
                        + " victim=" + (v == null ? "gone" : v.position() + " hp=" + ((LivingEntity)v).getHealth()));
                     if (v != null) v.discard();
                     p.serverLevel().setDayTime(3000);
                  });
               });
            }
         }
         cue(20, () -> {
            log("done");
            MC.stop();
         });
      }
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent e) {
      if (PLAN.isEmpty() || e.phase != TickEvent.Phase.END) return;
      if (!made) {
         if (MC.screen instanceof TitleScreen && MC.getOverlay() == null) {
            made = true;
            if (PLAN.startsWith("reel")) MC.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0);
            MC.options.renderDistance().set(6);
            MC.options.pauseOnLostFocus = false;
            MC.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(PLAN.startsWith("reel") ? 1.0 : 0.0);
            String name = "stage" + System.currentTimeMillis();
            LevelSettings ls = new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            MC.createWorldOpenFlows().createFreshLevel(name, ls, new WorldOptions(20261129L, true, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).createWorldDimensions());
         }
         return;
      }
      if (MC.level == null || MC.player == null) return;
      if (Cinema.mine() != null) starting = false;
      if (!tag.startsWith("combo") && (Cinema.mine() != null || starting && ++stuck < 400)) return;
      stuck = 0;
      // the picture only counts once the land around the stage has been built
      if (settle > 0) {
         MC.player.setYRot(MC.player.getYRot() + 6); // sections are only built once they have been looked at
         settle = settle < 1320 && MC.levelRenderer.hasRenderedAllChunks() ? 0 : settle - 1;
         if (settle > 0) return;
      }
      clock++;
      while (!CUES.isEmpty() && (int)CUES.get(0)[0] <= clock) ((Runnable)CUES.remove(0)[1]).run();
   }

   @SubscribeEvent
   public static void frame(TickEvent.RenderTickEvent e) {
      if (PLAN.isEmpty() || e.phase != TickEvent.Phase.END || every <= 0 || MC.level == null) return;
      Cinema.Play p = Cinema.mine();
      if (p == null && !tag.startsWith("combo") && !tag.startsWith("rite")) return;
      long k = p != null ? p.t / every : clock / every;
      if (k == lastShot) return;
      lastShot = k;
      photo(tag + "_" + String.format("%04d", p != null ? p.t : 5000 + count));
      count++;
   }

   private static void photo(String name) {
      File f = new File(MC.gameDirectory, "stage/" + name + ".png");
      f.getParentFile().mkdirs();
      try (NativeImage i = Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
         i.writeToFile(f);
      } catch (Exception x) {
         log("photo " + x);
      }
   }

   private static final class Sheet extends Screen {
      private final String[] all;
      private final int[] len;
      private final int form, part;
      private final Rig[][] rigs = new Rig[9][6];

      Sheet(int form, int part) {
         super(Component.empty());
         this.form = form;
         this.part = part;
         java.util.List<String> n = new ArrayList<>();
         java.util.List<Integer> l = new ArrayList<>();
         try (var r = new java.io.InputStreamReader(Stage.class.getResourceAsStream("/assets/denji/animations/cinema.animation.json"))) {
            for (var e : com.google.gson.JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("animations").entrySet()) {
               String k = e.getKey().substring(e.getKey().lastIndexOf('.') + 1);
               if (part >= 0 ? k.matches("c_[a-z].*") : k.startsWith("c_" + form + "_")) { n.add(k); l.add(Math.round(e.getValue().getAsJsonObject().get("animation_length").getAsFloat() * 20)); }
            }
         } catch (java.io.IOException x) {
            throw new RuntimeException(x);
         }
         all = n.toArray(new String[0]);
         len = l.stream().mapToInt(x -> x).toArray();
      }

      @Override
      public void render(GuiGraphics g, int mx, int my, float d) {
         g.fill(0, 0, width, height, 0xFF6E7684);
         float cw = width / 9F, ch = height / 6F;
         for (int c = 0; c < 9; c++) {
            int id = Math.max(0, part) * 9 + c;
            if (id >= all.length) break;
            g.drawString(font, all[id], (int)(c * cw) + 2, 2, -1);
            for (int r = 0; r < 6; r++) {
               if (rigs[c][r] == null) {
                  rigs[c][r] = new Rig(form);
                  rigs[c][r].preview = true;
               }
               PoseStack s = g.pose();
               s.pushPose();
               s.translate((c + 0.5) * cw, (r + 0.86) * ch, 200);
               float z = ch * 0.36F;
               s.scale(z, z, -z);
               s.mulPose(Axis.ZP.rotationDegrees(180));
               s.mulPose(Axis.XP.rotationDegrees(-8));
               s.mulPose(Axis.YP.rotationDegrees(-128));
               Lighting.setupForEntityInInventory();
               rigs[c][r].render(MC.player, form, all[id], len[id] * r / 5F * 0.999F, 0, s, g.bufferSource(), 0xF000F0);
               g.flush();
               s.popPose();
            }
         }
      }
   }
}
