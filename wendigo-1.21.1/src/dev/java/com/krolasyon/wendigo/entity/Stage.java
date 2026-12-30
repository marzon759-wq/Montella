package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.mind.Phase;
import com.krolasyon.wendigo.mind.Tree;
import com.krolasyon.wendigo.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Development only: puts the beast and a stand-in player through one scene in front of the camera. */
@Mod.EventBusSubscriber(modid = "wendigo")
public final class Stage {
   private static WendigoEntity w;
   private static Bot bot;
   private static Vec3 climb;
   private static boolean hold;
   private static LureEntity lure;
   private static boolean face;
   private static Vec3 spot;
   private static float spotYaw;

   private Stage() {
   }

   private static double n(String[] a, int i) {
      return Double.parseDouble(a[i]);
   }

   private static Vec3 v(String[] a, int i) {
      return new Vec3(n(a, i), n(a, i + 1), n(a, i + 2));
   }

   private static void act(Tactic t) {
      hold = face = false;
      spot = null;
      w.setNoAi(false);
      w.focusOn(bot);
      w.mind().begin(t);
   }

   /** a[0] is "code", a[1] the verb */
   public static void run(ServerLevel l, String[] a) {
      switch (a[1]) {
         case "beast" -> {
            if (w != null) {
               w.discard();
            }

            w = ModEntities.WENDIGO.get().create(l);
            Vec3 p = v(a, 2);
            float yaw = (float)n(a, 5);
            w.moveTo(p.x, p.y, p.z, yaw, 0.0F);
            w.yBodyRot = w.yBodyRotO = w.yHeadRot = w.yHeadRotO = yaw;
            w.setPersistenceRequired();
            l.addFreshEntity(w);
            hold = true;
            climb = null;
            face = false;
            spot = p;
            spotYaw = yaw;
         }
         case "loop" -> w.pose(a[2], a[2]);
         case "bot" -> {
            if (bot == null) {
               bot = Bot.join(l, v(a, 2), "Steve");
               bot.immortal = true;
            } else {
               bot.stopRiding();
               bot.setPos(v(a, 2));
            }

            bot.goal = null;
         }
         case "botgo" -> bot.goal = v(a, 2);
         case "botlook" -> bot.look(w.getEyePosition());
         case "free" -> {
            hold = false;
            spot = null;
         }
         case "hold" -> {
            hold = true;
            spot = w.position();
            spotYaw = w.yBodyRot;
         }
         case "face" -> face = a[2].equals("on");
         case "play" -> w.playAction(a[2]);
         case "walk" -> {
            Vec3 to = v(a, 2);
            String go = a[5], still = a.length > 6 ? a[6] : "idle";
            act(new Tactic("stage", Phase.CALM, Phase.CALM).does(h -> Moves.go(go, still, 1.0, 400, x -> to)));
         }
         case "tactic" -> act(Tactics.ALL.stream().filter(t -> t.name.equals(a[2])).findFirst().orElseThrow());
         case "open" -> {
            BlockPos at = BlockPos.containing(v(a, 2));
            String loop = a[5];
            act(new Tactic("stage", Phase.CALM, Phase.CALM).brave().does(h -> {
               h.mark = at;
               return Tree.seq(Moves.once(x -> x.mark = at), Moves.atOpening(loop, 90, 91, x -> {
               }), Moves.tap(), Moves.atOpening(loop, 200, 201, x -> {
               }));
            }));
         }
         case "pace" -> act(new Tactic("roof_steps", Phase.CALM, Phase.CALM).brave().does(h -> Moves.pacing(6)));
         case "lure" -> {
            LureEntity b = LureEntity.place(l, w, l.players().get(0), v(a, 2), Integer.parseInt(a[5]));
            lure = b;
            try {
               java.lang.reflect.Field f = WendigoEntity.class.getDeclaredField("bait");
               f.setAccessible(true);
               f.set(w, b);
            } catch (ReflectiveOperationException e) {
               WendigoMod.LOG.error("[STAGE]", e);
            }

            w.state(17);
         }
         case "door" -> {
            hold = false;
            w.focusOn(bot);
            w.startDoor(BlockPos.containing(v(a, 2)));
            if (a.length > 5) {
               w.scout();
            }
         }
         case "climb" -> {
            climb = v(a, 2);
            w.focusOn(bot);
         }
         case "blow" -> {
            hold = face = false;
            w.focusOn(bot);
            w.state(WendigoEntity.CHASE);
            w.strikes().start(Strikes.blow(a[2]), bot, 0.3F, e -> true);
         }
         case "chase" -> {
            hold = false;
            w.focusOn(bot);
            w.startChase(bot, false);
         }
         default -> WendigoMod.LOG.error("[STAGE] what is {}", a[1]);
      }
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent e) {
      if (e.phase != TickEvent.Phase.END) {
         return;
      }

      if (bot != null) {
         bot.live();
      }

      if (w != null && w.isAlive()) {
         w.setNoAi(hold);
         if (hold) {
            w.state(lure != null && lure.isAlive() ? 17 : WendigoEntity.PLAN);
            if (spot != null) {
               w.getNavigation().stop();
               w.setPos(spot);
               w.setDeltaMovement(0.0, -0.08, 0.0);
               w.setYRot(spotYaw);
               w.yBodyRot = w.yHeadRot = spotYaw;
            }
         }

         if (climb != null) {
            hold = false;
            w.state(WendigoEntity.PLAN);
            w.mind().pause(100);
            w.climbTo(climb, true);
         }

         if (face && bot != null) {
            Trials.Scene.face(w, bot.position());
         }
      }
   }
}
