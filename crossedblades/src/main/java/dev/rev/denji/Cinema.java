package dev.rev.denji;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** The client's half of a cinematic: both fighters on the script's rails, the film camera, and everything painted over the picture. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
public final class Cinema {
   static final Minecraft MC = Minecraft.getInstance();
   static final List<Play> PLAYS = new ArrayList<>();
   static KeyMapping toggle;
   static boolean film = true;
   static final Field DETACHED = ObfuscationReflectionHelper.findField(Camera.class, "f_90560_");
   static final Method MOVE = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90581_", Vec3.class);
   static final Method TURN = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90572_", float.class, float.class);

   static float bars, shake, shakeDecay = 0.86F;
   static int invert, invertLen, title = -1;
   static float white;
   static Component name = Component.empty();
   static int tint = 0xFFFFFF;
   static Shot last;
   static Play lastPlay;

   Cinema() {}

   static final class Play {
      final Saga.Scene scene;
      final Script script;
      final Script.Ground ground;
      final int color;
      int t = -1, cursor, aura;
      float auraPower;
      final Map<Script.Cut, float[]> views = new HashMap<>();

      Play(Saga.Scene s) {
         scene = s;
         script = Script.of(s.kind(), s.form(), s.variant());
         ground = new Script.Ground(s.at(), s.yaw(), s.dig(), s.lift(), script);
         color = CineFX.color(s.form());
         t = 0 - 1;
      }

      LivingEntity actor() { return entity(scene.actor()); }
      LivingEntity victim() { return entity(scene.victim()); }
      Script.Cut cut() { return script.at(Math.max(t, 0)); }

      double sink;

      Vec3 actorAt(float tt) {
         Script.Cut c = cut();
         return ground.along(c.actor, Script.phase(c, Math.max(tt, c.start)));
      }

      Vec3 victimAt(float tt) {
         Script.Cut c = cut();
         return ground.along(c.victim, Script.phase(c, Math.max(tt, c.start)));
      }

      float yaw(Vec3 a, Vec3 b, float turn) {
         double dx = b.x - a.x, dz = b.z - a.z;
         float y = dx * dx + dz * dz < 0.09 ? scene.yaw() : (float)Math.toDegrees(Math.atan2(-dx, dz));
         return Mth.wrapDegrees(y + turn);
      }
   }

   record Shot(Vec3 at, float yaw, float pitch, float roll, float fov) {}

   static LivingEntity entity(int id) {
      return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity e ? e : null;
   }

   static Play playing(Entity e) {
      for (Play p : PLAYS) if (p.t >= 0 && (p.scene.actor() == e.getId() || p.scene.victim() == e.getId())) return p;
      return null;
   }

   static boolean stars(Entity e) { return !PLAYS.isEmpty() && playing(e) != null; }

   /** the scene the person at this screen is in */
   static Play mine() { return PLAYS.isEmpty() || MC.player == null ? null : playing(MC.player); }

   /** only a transformation takes the camera and the screen; every fight happens in front of the fighter's own eyes */
   static boolean filming() {
      Play p = mine();
      return film && p == null && rite != null && rite.film;
   }

   // ------------------------------------------------------------------ transformations
   static final class Rite {
      int who, form, reveal, length, t = -1;
      boolean film;
      float yaw;
   }

   static Rite rite;
   static int lastRite = -1000, clock;

   static boolean riting() { return rite != null && rite.film; }

   /** somebody starts to change: gather, burst, and look at what stands there now */
   static void rite(Denji.State s) {
      if (Sung.is(s.form())) return;
      if (Jin.is(s.form())) return;
      if (s.age() != 0 || MC.level == null || MC.player == null || s.move() != Denji.Move.SHIFT && s.move() != Denji.Move.TRANSFORM && s.move() != Denji.Move.AWAKEN) return;
      LivingEntity e = entity(s.entity());
      if (e == null || stars(e)) return;
      Rite r = new Rite();
      r.who = s.entity();
      r.form = s.move() == Denji.Move.SHIFT ? s.target() : s.move() == Denji.Move.AWAKEN ? 3 : 2;
      r.reveal = s.move() == Denji.Move.SHIFT ? Release.reveal(s.target()) : s.move() == Denji.Move.AWAKEN ? 17 : 30;
      r.length = LuffyView.duration((s.move() == Denji.Move.SHIFT ? Release.length(s.target()) : s.move().length) + 30, r.form);
      r.yaw = e.yBodyRot;
      boolean me = e == MC.player;
      // the whole ceremony now and then, not at every change in the middle of a fight
      boolean grand = clock - lastRite > 160;
      CineFX.gather(e, r.form, r.reveal, grand ? 1 : 0.6F);
      if (!me) {
         others.add(r);
         return;
      }
      r.film = grand && !e.isPassenger();
      if (grand) lastRite = clock;
      if (r.film) CineFX.darken(0.62F, r.reveal, r.form);
      rite = r;
   }

   static final List<Rite> others = new ArrayList<>();

   static boolean turn(Rite r) {
      LivingEntity e = entity(r.who);
      if (e == null || !e.isAlive() || stars(e) || ++r.t >= r.length) return false;
      if (r.t == r.reveal) {
         CineFX.reveal(e, r.form, r.film ? 1 : 0.6F);
         if (e == MC.player) {
            quake(r.film ? 1.6F : 0.7F, 20);
            if (flashes()) white = Math.max(white, r.film ? 0.8F : 0.25F);
         }
      }
      if (r.film) {
         var o = MC.options;
         boolean away = e.hurtTime > 0 || r.t > r.length - 28 && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown() || o.keyAttack.isDown());
         if (away) r.film = false;
      }
      return true;
   }

   static Shot shoot(Rite r, float partial) {
      if (Luffy.is(r.form)) return LuffyView.scene(r, partial);
      LivingEntity e = entity(r.who);
      if (e == null) return null;
      float t = r.t - 1 + partial, a, d, h, look, fov;
      if (t < r.reveal) {
         // from the ground up, closer and closer
         float k = Mth.clamp(t / r.reveal, 0, 1), s = k * k * (3 - 2 * k);
         a = Mth.lerp(s, 62, 14);
         d = Mth.lerp(s, 4.4F, 1.75F);
         h = Mth.lerp(s, -0.9F, 0.05F);
         look = Mth.lerp(s, 1.0F, 1.55F);
         fov = Mth.lerp(s, 74, 48);
      } else {
         float k = Mth.clamp((t - r.reveal) / (r.length - r.reveal), 0, 1), s = 1 - (float)Math.pow(1 - k, 3);
         a = Mth.lerp(k, 14, -66) - 10 * s;
         d = Mth.lerp(s, 2.6F, 5.4F);
         h = Mth.lerp(s, -0.7F, 0.9F);
         look = 1.2F;
         fov = Mth.lerp(s, 92, 66);
      }
      Vec3 f = e.getPosition(partial).add(0, look * e.getBbHeight() / 1.8 * (r.form == 3 && t > r.reveal ? 1.2 : 1), 0);
      double q = Math.toRadians(r.yaw + a);
      Vec3 at = f.add(-Math.sin(q) * d, h, Math.cos(q) * d);
      double room = clear(f, at);
      if (room < 1) at = f.lerp(at, Math.max(0.2, room - 0.08));
      Vec3 w = f.subtract(at);
      return new Shot(at, (float)Math.toDegrees(Math.atan2(-w.x, w.z)), (float)-Math.toDegrees(Math.atan2(w.y, w.horizontalDistance())), t < r.reveal ? -4 : 0, fov);
   }

   static float strength() { return MC.options.screenEffectScale().get().floatValue(); }

   /** one drawn frame of negative: only for the last blow of a finisher, and only for those who are there */
   static void frame(Vec3 at) {
      if (flashes() && MC.player != null && MC.player.position().distanceToSqr(at) < 196) invert = invertLen = 2;
   }

   static boolean flashes() { return strength() > 0.01F && !MC.options.hideLightningFlash().get(); }

   // ------------------------------------------------------------------ life of a scene
   static void receive(Saga.Scene s) {
      if (MC.level == null) return;
      PLAYS.removeIf(p -> p.scene.actor() == s.actor() || p.scene.victim() == s.victim());
      PLAYS.add(new Play(s));
   }

   /** a scene that ran to its end on the server may finish here too, if this computer is a little late */
   static void stop(int actor, boolean complete) { PLAYS.removeIf(p -> p.scene.actor() == actor && !(complete && (Saga.hold != null || p.script.length - p.t < 30))); }

   static void clear() {
      PLAYS.clear();
      others.clear();
      rite = null;
      DuelFX.clear();
      bars = shake = white = 0;
      invert = 0;
      title = -1;
      last = null;
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void tag(net.minecraftforge.client.event.RenderNameTagEvent e) {
      if (e.getEntity() instanceof LivingEntity l && stars(l)) e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
   }

   /** being inside the rock for a moment is part of it */
   @SubscribeEvent
   public static void veil(net.minecraftforge.client.event.RenderBlockScreenEffectEvent e) {
      if (mine() != null || filming()) e.setCanceled(true);
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent e) {
      if (e.phase != TickEvent.Phase.END) return;
      if (MC.level == null) {
         if (!PLAYS.isEmpty()) clear();
         CineFX.clear();
         return;
      }
      if (toggle != null) while (toggle.consumeClick()) {
         film = !film;
         if (MC.player != null) MC.player.displayClientMessage(Component.translatable(film ? "cinema.denji.on" : "cinema.denji.off"), true);
      }
      if (MC.isPaused()) return;
      clock++;
      if (rite != null && !turn(rite)) rite = null;
      others.removeIf(r -> !turn(r));
      shake *= shakeDecay;
      if (shake < 0.01F) shake = 0;
      white = Math.max(0, white - 0.16F);
      if (invert > 0) invert--;
      if (title >= 0 && ++title > 62) title = -1;
      bars = Mth.clamp(bars + (filming() ? 0.14F : -0.1F), 0, 1);
      for (Play p : List.copyOf(PLAYS)) {
         if (++p.t >= p.script.length + 4) {
            PLAYS.remove(p);
            continue;
         }
         if (p.t >= p.script.length) continue;
         step(p);
         // a slow computer catches up with the server, two moments at a time
         if (Saga.hold == null && MC.level.getGameTime() - p.scene.since() - p.t > 6 && p.t + 1 < p.script.length) {
            p.t++;
            step(p);
         }
      }
      CineFX.tick();
      WangFX.tick();
   }

   static void step(Play p) {
      LivingEntity a = p.actor(), v = p.victim();
      Script.Cut c = p.cut();
      double sank = p.sink;
      p.sink = Script.sink(MC.level, p.cut(), p.script.form, p.actorAt(p.t), sank);
      Vec3 a1 = p.actorAt(p.t).add(0, -p.sink, 0), a0 = p.actorAt(p.t - 1).add(0, -sank, 0), v1 = p.victimAt(p.t), v0 = p.victimAt(p.t - 1);
      if (a != null) ride(a, a0, a1, p.yaw(a1, v1, c.turn), p.t == c.start);
      if (v != null) {
         ride(v, v0, v1, p.yaw(v1, a1, 0), p.t == c.start);
         v.deathTime = 0;
      }
      while (p.cursor < p.script.events.size() && p.script.events.get(p.cursor).t() <= p.t) {
         Script.Ev ev = p.script.events.get(p.cursor++);
         if (ev.t() < p.t - 3) continue;
         Vec3 body = v1.add(0, v == null ? 1 : v.getBbHeight() * 0.55, 0);
         screen(p, ev);
         CineFX.event(p, ev, a1, body, ev.at() == null ? ev.kind() == Script.Kind.VANISH || ev.kind() == Script.Kind.AURA ? a1.add(0, 1, 0) : body : p.ground.pos(ev.at()));
      }
      CineFX.accompany(p, c, a1, v0, v1);
   }

   static void ride(LivingEntity e, Vec3 from, Vec3 to, float yaw, boolean cutHere) {
      e.setPos(to.x, to.y, to.z);
      e.xo = e.xOld = from.x;
      e.yo = e.yOld = from.y;
      e.zo = e.zOld = from.z;
      e.setDeltaMovement(Vec3.ZERO);
      e.fallDistance = 0;
      float back = cutHere ? yaw : yaw - Mth.wrapDegrees(yaw - e.yBodyRot);
      e.yBodyRot = yaw;
      e.yBodyRotO = back;
      e.yHeadRot = yaw;
      e.yHeadRotO = back;
      e.setYRot(yaw);
      e.yRotO = back;
      e.setXRot(0);
      e.xRotO = 0;
   }

   static void screen(Play p, Script.Ev e) {
      boolean in = p == mine();
      // people standing close feel it too, but nobody takes their camera
      float near = in ? 1 : MC.player == null ? 0 : (float)Mth.clamp(1 - MC.player.position().distanceTo(p.victimAt(p.t)) / 40, 0, 1) * 0.5F;
      switch (e.kind()) {
         case RUMBLE -> quake(e.power() * near, e.arg());
         case INVERT -> {
            if (in && flashes()) invert = invertLen = Math.min(p.t >= p.script.fatal() - 1 ? 3 : 2, e.arg());
         }
         case WHITE -> {
            if (in && flashes()) white = Math.max(white, e.power() * (p.script.kind == Script.FINISHER ? 0.34F : 0.8F));
         }
         case TITLE -> {
            if (in && p.scene.kind() == Script.FINISHER && Finale.has(p.scene.form())) {
               name = Component.translatable("finale.denji." + p.scene.form());
               tint = p.color;
               title = 0;
            }
         }
         default -> {}
      }
   }

   static void quake(float power, int ticks) {
      if (power < 0.02F) return;
      if (power >= shake) {
         shake = power;
         shakeDecay = (float)Math.pow(0.16, 1.0 / Math.max(2, ticks));
      }
   }

   // ------------------------------------------------------------------ bodies
   /** the body asked for last has let go of its sword */
   static boolean bare;

   /** the hatchet he has in hand for as long as it takes to throw it */
   static net.minecraft.world.item.ItemStack prop(LivingEntity e, net.minecraft.world.item.ItemStack held) {
      Play p = PLAYS.isEmpty() ? null : playing(e);
      if (p == null || p.scene.form() != 1 || p.scene.actor() != e.getId() || p.cut().clip == null || !p.cut().clip.endsWith("c_1_chop")) return held;
      return p.cut().from < 7 ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_AXE) : net.minecraft.world.item.ItemStack.EMPTY;
   }

   /** the clip a fighter with one of our models has to show, or null */
   static String clip(LivingEntity e) {
      Play p = PLAYS.isEmpty() ? null : playing(e);
      bare = p != null && p.scene.actor() == e.getId() && p.cut().bare;
      if (p == null) return DuelFX.clip(e);
      Script.Cut c = p.cut();
      if (p.scene.actor() == e.getId()) return c.clip;
      return switch (c.pose) {
         case STAND -> Math.abs(p.victimAt(p.t).distanceToSqr(p.victimAt(p.t - 1))) > 0.01 ? "c_charge_in" : "";
         case KNEEL -> "c_kneel";
         case HURT, SLUMP -> "c_struck";
         case HELD, RISE -> "c_held";
         case LIE -> "c_lie";
         default -> "c_flail";
      };
   }

   static float age(LivingEntity e, float partial) {
      Play p = playing(e);
      if (p == null) return DuelFX.age(e, partial);
      if (p.scene.actor() == e.getId()) return Script.age(p.cut(), p.t - 1 + partial);
      return (p.t + partial) % 19.9F;
   }

   static boolean hidden(LivingEntity e) {
      Play p = PLAYS.isEmpty() ? null : playing(e);
      return p != null && p.scene.actor() == e.getId() && p.cut().hidden;
   }

   static float bend(Script.Cut c, float t) {
      float k = (float)Script.phase(c, t);
      return switch (c.pose) {
         case STAND -> 0;
         case HURT -> -20;
         case FLY -> 76;
         case TUMBLE -> 40 + c.spin * 360 * k;
         case HELD -> 9;
         case FALL -> 118;
         case LIE -> 88;
         case SLUMP -> 26;
         case RISE -> 40;
         case KNEEL -> 0;
      };
   }

   /** throw the body around: call with the stack at the entity's feet, before it is turned */
   static void pose(LivingEntity e, PoseStack s, float partial) {
      Play p = PLAYS.isEmpty() ? null : playing(e);
      if (p == null) {
         DuelFX.pose(e, s, partial);
         return;
      }
      Script.Cut c = p.cut();
      float t = p.t - 1 + partial, turn = 180 - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
      float x, y = 0, z = 0;
      if (p.scene.actor() == e.getId()) {
         x = -c.tilt;
         if (x == 0) return;
      } else {
         x = bend(c, t);
         int i = p.script.cuts.indexOf(c);
         float into = Mth.clamp((t - c.start) / 3, 0, 1);
         if (i > 0 && into < 1) x = Mth.rotLerp(into, bend(p.script.cuts.get(i - 1), c.start), x);
         if (c.pose == Script.Pose.FALL) y = c.spin * 360 * (float)Script.phase(c, t);
         if (c.pose == Script.Pose.HELD || c.pose == Script.Pose.HURT) {
            z = 5 * Mth.sin((p.t + partial) * 0.55F);
            // hit-stop: the body trembles
            if (c.pose == Script.Pose.HURT) s.translate(0.045 * Mth.sin((p.t + partial) * 9), 0, 0.045 * Mth.cos((p.t + partial) * 7));
         }
      }
      double h = e.getBbHeight() * 0.5;
      // lying down, the middle of the body rests on the ground instead of floating at hip height
      boolean body = p.scene.actor() != e.getId();
      double low = !body ? 0 : c.pose == Script.Pose.LIE ? h - e.getBbWidth() * 0.35 : 0;
      // most creatures have no knees to bend: they sink a little and hang their heads
      if (body && c.pose == Script.Pose.KNEEL && !(e instanceof net.minecraft.world.entity.player.Player || e instanceof Rival || e instanceof Ally)) {
         low = e.getBbHeight() * 0.2;
         x = 22;
      }
      s.translate(0, h - low, 0);
      s.mulPose(Axis.YP.rotationDegrees(turn));
      s.mulPose(Axis.XP.rotationDegrees(x));
      s.mulPose(Axis.YP.rotationDegrees(y));
      s.mulPose(Axis.ZP.rotationDegrees(z));
      s.mulPose(Axis.YP.rotationDegrees(-turn));
      s.translate(0, -h, 0);
   }

   static boolean lit;

   /** a lamp for the actors: deep in a cave they still have to be seen */
   static int light(LivingEntity e, int packed) {
      if (!stars(e)) return packed;
      int block = net.minecraft.client.renderer.LightTexture.block(packed), sky = net.minecraft.client.renderer.LightTexture.sky(packed);
      return net.minecraft.client.renderer.LightTexture.pack(Math.max(block, 11), sky);
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   @SuppressWarnings({"unchecked", "rawtypes"})
   public static void before(RenderLivingEvent.Pre<?, ?> e) {
      LivingEntity who = e.getEntity();
      if (!stars(who)) {
         // nobody walks through the picture
         if (current != null && mine() != null && filming() && who.getBoundingBox().inflate(2.5).contains(current.at)) e.setCanceled(true);
         return;
      }
      int light = light(who, e.getPackedLight());
      if (light != e.getPackedLight() && !lit) {
         lit = true;
         try {
            ((net.minecraft.client.renderer.entity.LivingEntityRenderer)e.getRenderer()).render(who, who.getYRot(), e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), light);
         } finally {
            lit = false;
         }
         e.setCanceled(true);
         return;
      }
      e.getPoseStack().pushPose();
      pose(who, e.getPoseStack(), e.getPartialTick());
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void after(RenderLivingEvent.Post<?, ?> e) {
      if (stars(e.getEntity())) e.getPoseStack().popPose();
   }

   // ------------------------------------------------------------------ the camera
   static Vec3 around(Play p, Vec3 focus, float deg, float dist, float high) {
      Vec3 d = p.ground.dir();
      double r = Math.toRadians(deg), f = Math.cos(r) * dist, s = Math.sin(r) * dist;
      return focus.add(d.x * f - d.z * s, high, d.z * f + d.x * s);
   }

   static double clear(Vec3 from, Vec3 to) {
      double len = from.distanceTo(to);
      if (len < 0.05) return 1;
      var hit = MC.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, MC.player));
      return hit.getType() == HitResult.Type.MISS ? 1 : from.distanceTo(hit.getLocation()) / len;
   }

   static Vec3 focus(Play p, Script.Cut c, double k) {
      Vec3 a = p.ground.along(c.actor, k), v = p.ground.along(c.victim, k);
      return a.lerp(v, c.cam.mix).add(0, c.cam.look, 0);
   }

   /** the side of the action with the most room for this cut: degrees to add, and whether to mirror */
   static float[] view(Play p, Script.Cut c) {
      return p.views.computeIfAbsent(c, x -> {
         float[] best = {0, 1};
         double most = -1;
         for (float[] o : new float[][]{{0, 1}, {0, -1}, {0, 1, 0.8F}, {22, 1}, {-22, 1}, {35, 1}, {-35, 1}, {35, -1}, {-35, -1}, {75, 1}, {-75, 1}, {0, 1, 2.5F}, {0, -1, 2.5F}, {60, 1, 2.5F}, {-60, 1, 2.5F}, {0, 1, 5}, {90, 1, 5}, {-90, 1, 5}, {180, 1, 5}, {0, 1, 9}}) {
            double room = 0;
            for (double k : new double[]{0.02, 0.5, 0.98}) {
               Vec3 f = focus(p, c, k);
               Vec3 still = c.cam.mode == 0 ? f : focus(p, c, c.cam.mode == 1 ? 0 : 1);
               float a = (Mth.lerp((float)k, c.cam.a0, c.cam.a1) + o[0]) * o[1];
               Vec3 eye = around(p, still, a, Mth.lerp((float)k, c.cam.d0, c.cam.d1) * bulk(p, c), Mth.lerp((float)k, c.cam.h0, c.cam.h1) + (o.length > 2 ? o[2] : 0));
               room += Math.min(1, clear(f, eye)) - crowded(p, c, k, f, eye);
            }
            // from high above only when there is no other way to see anything
            if (o.length > 2) room -= 0.3 * o[2];
            if (room > most + 0.12) {
               most = room;
               best = o;
            }
         }
         return best;
      });
   }

   /** a lens inside somebody, or behind his back, shows nothing */
   static double crowded(Play p, Script.Cut c, double k, Vec3 focus, Vec3 eye) {
      double bad = 0;
      // grass right in front of the lens
      Vec3 in = focus.subtract(eye).normalize();
      for (int i = 0; i < 3; i++) if (!MC.level.getBlockState(net.minecraft.core.BlockPos.containing(eye.add(in.scale(i * 0.8)))).isAir()) { bad += 0.35; break; }
      // and a bank of earth filling a corner of the picture
      Vec3 wide = in.cross(new Vec3(0, 1, 0));
      if (wide.lengthSqr() > 0.01) {
         wide = wide.normalize();
         Vec3 tall = wide.cross(in);
         double far = Math.min(4, eye.distanceTo(focus) * 0.7);
         for (int i = 0; i < 4; i++) {
            Vec3 corner = in.add(wide.scale(i % 2 == 0 ? 0.75 : -0.75)).add(tall.scale(i < 2 ? 0.3 : -0.25)).scale(far);
            if (clear(eye, eye.add(corner)) < 1) bad += i < 2 ? 0.22 : 0.14;
         }
      }
      for (LivingEntity e : new LivingEntity[]{p.actor(), p.victim()}) {
         boolean actor = e == p.actor();
         if (e == null || actor && c.hidden) continue;
         Vec3 at = p.ground.along(actor ? c.actor : c.victim, k);
         double w = e.getBbWidth() * 0.5;
         net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(at.x - w, at.y, at.z - w, at.x + w, at.y + e.getBbHeight(), at.z + w);
         if (box.inflate(0.55).contains(eye)) bad += 0.9;
         else if ((actor ? c.cam.mix > 0.7 : c.cam.mix < 0.3) && box.clip(eye, focus).isPresent()) bad += 0.45;
      }
      return bad;
   }

   /** step back from a giant */
   static float bulk(Play p, Script.Cut c) {
      LivingEntity v = p.victim();
      int f = p.script.form;
      float wide = f == 3 || f == 47 ? 1.2F : f == 48 ? 1.4F : 1;
      // a portrait of the attacker needs no room for the other one
      float near = Mth.clamp(c.cam.mix * 2.5F, 0, 1);
      return v == null ? wide : wide * Mth.lerp(near, 1, Mth.clamp(0.55F + 0.25F * Math.max(v.getBbHeight(), v.getBbWidth() * 1.7F), 1, 1.75F));
   }

   /** out of the rock, upwards */
   static Vec3 open(Vec3 at) {
      for (int i = 0; i < 14; i++) {
         net.minecraft.core.BlockPos q = net.minecraft.core.BlockPos.containing(at);
         if (!MC.level.getBlockState(q).isViewBlocking(MC.level, q)) return at;
         at = new Vec3(at.x, q.getY() + 1.25, at.z);
      }
      return at;
   }

   static Shot shoot(Play p, float partial) {
      Script.Cut c = p.cut();
      Script.Cam cam = c.cam;
      float t = Math.max(p.t - 1 + partial, c.start);
      double k = Script.phase(c, t);
      float e = (float)Script.ease(Script.Ease.IO, k);
      Vec3 f = focus(p, c, k);
      Vec3 still = cam.mode == 0 ? f : focus(p, c, cam.mode == 1 ? 0 : 1);
      float[] o = view(p, c);
      Vec3 at = around(p, still, (Mth.lerp(e, cam.a0, cam.a1) + o[0]) * o[1], Mth.lerp(e, cam.d0, cam.d1) * bulk(p, c), Mth.lerp(e, cam.h0, cam.h1) + (o.length > 2 ? o[2] : 0));
      if (cam.mode == 0) {
         double room = clear(f, at);
         if (room < 1) at = f.lerp(at, Math.max(0.18, room - 0.08));
      } else {
         // a camera that waits: only make sure it is not inside something
         double room = clear(still, at);
         if (room < 1) at = still.lerp(at, Math.max(0.3, room - 0.08));
      }
      at = open(at);
      Vec3 d = f.subtract(at);
      float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
      return new Shot(at, yaw, pitch, Mth.lerp(e, cam.r0, cam.r1) * o[1], 68 * Mth.lerp(e, cam.fov0, cam.fov1));
   }

   static Shot current;

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void camera(ViewportEvent.ComputeCameraAngles e) {
      Play p = filming() ? mine() : null;
      float partial = (float)e.getPartialTick();
      if (p == null && filming()) {
         Shot s = shoot(rite, partial);
         if (s != null) {
            if (last == null) last = new Shot(e.getCamera().getPosition(), e.getYaw(), e.getPitch(), 0, MC.options.fov().get());
            float in = Mth.clamp((rite.t - 1 + partial) / 7, 0, 1), out = Mth.clamp((rite.length - rite.t + 1 - partial) / 8, 0, 1);
            in = in * in * (3 - 2 * in);
            out = out * out * (3 - 2 * out);
            Shot home = out < 1 ? new Shot(e.getCamera().getPosition(), e.getYaw(), e.getPitch(), 0, MC.options.fov().get()) : last;
            float k = out < 1 ? out : in;
            aim(e, new Shot(home.at.lerp(s.at, k), Mth.rotLerp(k, home.yaw, s.yaw), Mth.lerp(k, home.pitch, s.pitch), s.roll * k, Mth.lerp(k, home.fov, s.fov)), rite.t + partial);
         }
         return;
      }
      if (p == null) {
         current = null;
         last = null;
         lastPlay = null;
         shoulder(e, partial);
         LuffyView.follow(e, partial);
         float s = shake * strength();
         if (s > 0 && MC.player != null) {
            float n = MC.player.tickCount + partial;
            e.setRoll(e.getRoll() + 1.1F * s * noise(n * 1.3F, 1));
            e.setPitch(e.getPitch() + 0.9F * s * noise(n * 1.5F, 2));
            e.setYaw(e.getYaw() + 0.7F * s * noise(n * 1.4F, 3));
         }
         return;
      }
      Shot s = shoot(p, partial);
      Script.Cut c = p.cut();
      // glide in from the player's own eyes at the start, out of the last shot where the script asks for it, and home at the end
      float into = Mth.clamp((p.t - 1 + partial - c.start) / (c.cam.flow ? 6 : 1), 0, 1);
      if (lastPlay != p) {
         lastPlay = p;
         last = new Shot(e.getCamera().getPosition(), e.getYaw(), e.getPitch(), 0, MC.options.fov().get());
      }
      if (c.cam.flow && into < 1 && last != null) {
         float k = into * into * (3 - 2 * into);
         s = new Shot(last.at.lerp(s.at, k), Mth.rotLerp(k, last.yaw, s.yaw), Mth.lerp(k, last.pitch, s.pitch), s.roll * k, Mth.lerp(k, last.fov, s.fov));
      }
      aim(e, s, p.t + partial);
   }

   // ------------------------------------------------------------------ over the shoulder
   /** 0: the game's own camera, 1: beside the fighter, with the other one in the picture */
   static float beside, sideNow = 1, roomNow = 1;
   static double heading = Double.NaN;
   static int sideWish = 1, sideAge;
   static long lastFrame;
   static float lift, climb;
   static Vec3 pivot;
   static float markX = 0.5F, markY = 0.5F;
   static boolean marked;

   static boolean shouldering() { return beside > 0.3F; }

   static double sight(Vec3 eye, Vec3 foe, double yaw, double side, double back, double high) {
      Vec3 q = eye.add(-Math.cos(yaw) * side - -Math.sin(yaw) * back, high, -Math.sin(yaw) * side - Math.cos(yaw) * back);
      return clear(eye, q) + 0.6 * clear(q, foe);
   }

   static void shoulder(ViewportEvent.ComputeCameraAngles e, float partial) {
      long now = net.minecraft.Util.getNanos();
      float dt = Mth.clamp((now - lastFrame) / 1.0E9F, 0.001F, 0.1F);
      lastFrame = now;
      LocalPlayer me = MC.player;
      if (me == null || MC.level == null) { beside = 0; return; }
      Play p = mine();
      LivingEntity foe = p == null ? TargetLock.watched() : p.scene.actor() == me.getId() ? p.victim() : p.actor();
      var view = MC.options.getCameraType();
      boolean own = view == net.minecraft.client.CameraType.THIRD_PERSON_BACK;
      // a grip moves both bodies: nobody wants to see that through his own eyes
      boolean want = foe != null && MC.getCameraEntity() == me && !me.isSleeping() && (own || p != null && !(view == net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
      beside = want ? Math.min(1, beside + dt * (p != null ? 7 : 4)) : own ? Math.max(0, beside - dt * 4) : 0;
      if (beside <= 0) { heading = Double.NaN; marked = false; pivot = null; lift = climb = 0; return; }
      Vec3 eye = me.getEyePosition(partial);
      Vec3 body = foe == null ? eye.add(me.getViewVector(partial).scale(6)) : foe.getPosition(partial).add(0, foe.getBbHeight() * 0.6, 0);
      double apart = 0;
      if (p != null && foe != null) {
         // two bodies that jump about: watch the place between them, from one side, and stay calm
         Vec3 mid = eye.lerp(body, 0.5);
         apart = eye.distanceTo(body);
         pivot = pivot == null ? eye : pivot.lerp(mid, 1 - Math.exp(-dt * 9));
         eye = pivot;
      } else if (pivot != null) {
         // and back to his own shoulder without a jump
         pivot = pivot.lerp(eye, 1 - Math.exp(-dt * 9));
         if (pivot.distanceToSqr(eye) < 0.01) pivot = null; else eye = pivot;
      }
      Vec3 d = body.subtract(eye);
      double flat = d.horizontalDistance();
      double to = p == null ? Math.atan2(-d.x, d.z) : Math.toRadians(p.scene.yaw() + (p.scene.actor() == me.getId() ? 0 : 180));
      if (Double.isNaN(heading)) heading = Math.toRadians(me.getViewYRot(partial));
      // he may be behind you a moment from now: follow quickly, but never jump
      if (flat > 0.55 || p != null) {
         double off = Mth.wrapDegrees(Math.toDegrees(to - heading));
         heading += Math.toRadians(off) * (1 - Math.exp(-dt * (p != null ? 5.5 : 10)));
      }
      double close = Mth.clamp((7 - flat) / 5.5, 0, 1);
      double far = Math.min(7, apart) * 0.32;
      double side = p != null ? 2.7 + far * 0.5 : Mth.lerp(close, 1.25, 2.25), back = p != null ? 3.0 + far : Mth.lerp(close, 3.1, 3.3);
      int kind = Client.form(me.getId());
      if (kind == 3 || kind >= 46 && kind <= 49) {
         // wings and horns need room
         double more = kind == 47 || kind == 48 ? 1.35 : 0.5;
         side += more;
         back += more * 0.8;
      }
      double high = (p != null ? 0.45 : Mth.lerp(close, 0.42, 0.7) - Mth.clamp(d.y * 0.18, -1.2, 0.9)) + lift;
      if (++sideAge > 12) {
         double here = sight(eye, body, heading, side * sideWish, back, high), there = sight(eye, body, heading, -side * sideWish, back, high);
         if (there > here + 0.3) { sideWish = -sideWish; sideAge = -40; }
      }
      sideNow += (sideWish - sideNow) * (1 - (float)Math.exp(-dt * 5));
      double fx = -Math.sin(heading), fz = Math.cos(heading), rx = -Math.cos(heading), rz = -Math.sin(heading);
      // walls close behind him: look over them instead of crowding his back
      double best = -1, up = 0;
      for (double c = 0; c <= 2.8; c += 0.7) {
         double free = clear(eye, eye.add(rx * side * sideNow - fx * back, high + c, rz * side * sideNow - fz * back)) - c * 0.06;
         if (free > best + 0.05) { best = free; up = c; }
      }
      climb += ((float)up - climb) * (1 - (float)Math.exp(-dt * 6));
      high += climb;
      Vec3 arm = new Vec3(rx * side * sideNow - fx * back, high, rz * side * sideNow - fz * back);
      double room = 1;
      for (int i = 0; i < 5; i++) {
         Vec3 o = i == 4 ? Vec3.ZERO : new Vec3((i & 1) == 0 ? 0.12 : -0.12, i < 2 ? 0.12 : -0.12, (i == 0 || i == 3) ? 0.12 : -0.12);
         room = Math.min(room, clear(eye.add(o), eye.add(o).add(arm)));
      }
      room = Math.max(0.12, room - (room < 1 ? 0.06 : 0));
      // in at once, out again slowly
      roomNow = room < roomNow ? (float)room : roomNow + (float)(room - roomNow) * (1 - (float)Math.exp(-dt * 4));
      Vec3 at = eye.add(arm.scale(roomNow));
      // between the two of them, nearer to the rival
      Vec3 look = p != null ? eye.add(0, -0.2, 0) : eye.add(0, -0.25, 0).lerp(body, flat < 0.55 ? 0.5 : 0.62);
      if (p != null) body = look;
      // over the tall grass, not through it
      boolean weeds = false;
      Vec3 ahead = look.subtract(at).normalize();
      for (int i = 0; i < 6; i++) {
         var cell = net.minecraft.core.BlockPos.containing(at.add(ahead.scale(i * 0.7)).add(0, -0.3, 0));
         var plant = MC.level.getBlockState(cell);
         weeds |= !plant.isAir() && plant.getFluidState().isEmpty() && plant.getCollisionShape(MC.level, cell).isEmpty();
      }
      lift = weeds ? Math.min(1.7F, lift + dt * 5) : Math.max(0, lift - dt * 0.6F);
      Vec3 q = look.subtract(at), w = body.subtract(at);
      float yaw = Mth.rotLerp(0.45F, (float)Math.toDegrees(Math.atan2(-q.x, q.z)), (float)Math.toDegrees(Math.atan2(-w.x, w.z)));
      float pitch = (float)-Math.toDegrees(Math.atan2(q.y, q.horizontalDistance()));
      float k = beside * beside * (3 - 2 * beside);
      Vec3 home = e.getCamera().getPosition();
      at = home.lerp(at, k);
      if (k < 1) {
         double free = clear(eye, at);
         if (free < 1) at = eye.lerp(at, Math.max(0.1, free - 0.06));
      }
      yaw = Mth.rotLerp(k, e.getYaw(), yaw);
      pitch = Mth.clamp(Mth.lerp(k, e.getPitch(), pitch), -80, 80);
      try {
         TURN.invoke(e.getCamera(), yaw, pitch);
         MOVE.invoke(e.getCamera(), at);
         DETACHED.setBoolean(e.getCamera(), true);
      } catch (ReflectiveOperationException x) {
         throw new IllegalStateException(x);
      }
      e.setYaw(yaw);
      e.setPitch(pitch);
   }

   /** where the rival stands on the screen */
   @SubscribeEvent
   public static void mark(net.minecraftforge.client.event.RenderLevelStageEvent e) {
      if (e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES || !shouldering()) return;
      LivingEntity foe = TargetLock.get();
      marked = false;
      if (foe == null) return;
      Vec3 q = foe.getPosition(e.getPartialTick()).add(0, foe.getBbHeight() * 0.6, 0).subtract(e.getCamera().getPosition());
      org.joml.Vector4f v = new org.joml.Vector4f((float)q.x, (float)q.y, (float)q.z, 1).mul(e.getPoseStack().last().pose()).mul(e.getProjectionMatrix());
      if (v.w <= 0.05F) return;
      markX = 0.5F + 0.5F * v.x / v.w;
      markY = 0.5F - 0.5F * v.y / v.w;
      marked = markX > 0 && markX < 1 && markY > 0 && markY < 1;
   }

   static void aim(ViewportEvent.ComputeCameraAngles e, Shot s, float n) {
      float q = shake * strength();
      Vec3 at = s.at.add(0.11 * q * noise(n * 1.5F, 4), 0.12 * q * noise(n * 1.7F, 5), 0.11 * q * noise(n * 1.6F, 6));
      current = s;
      float yaw = s.yaw + 0.9F * q * noise(n * 1.4F, 3), pitch = s.pitch + 1.0F * q * noise(n * 1.5F, 2);
      try {
         TURN.invoke(e.getCamera(), yaw, pitch);
         MOVE.invoke(e.getCamera(), at);
         DETACHED.setBoolean(e.getCamera(), true);
      } catch (ReflectiveOperationException x) {
         throw new IllegalStateException(x);
      }
      e.setYaw(yaw);
      e.setPitch(pitch);
      e.setRoll(s.roll + 1.6F * q * noise(n * 1.3F, 1));
   }

   static float noise(float x, int seed) {
      int i = Mth.floor(x);
      float f = x - i;
      f = f * f * (3 - 2 * f);
      return Mth.lerp(f, IchigoFX.hash(i * 7 + seed * 131), IchigoFX.hash(i * 7 + 7 + seed * 131)) * 2 - 1;
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void lens(ViewportEvent.ComputeFov e) {
      if (current != null && filming()) e.setFOV(current.fov);
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void hand(RenderHandEvent e) {
      if (mine() != null || filming()) e.setCanceled(true);
   }

   @SubscribeEvent
   public static void outline(net.minecraftforge.client.event.RenderHighlightEvent.Block e) {
      if (mine() != null || filming()) e.setCanceled(true);
   }

   // ------------------------------------------------------------------ hands off
   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void walk(MovementInputUpdateEvent e) {
      if (mine() == null) return;
      var in = e.getInput();
      in.forwardImpulse = in.leftImpulse = 0;
      in.jumping = in.shiftKeyDown = in.up = in.down = in.left = in.right = false;
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void click(InputEvent.InteractionKeyMappingTriggered e) {
      if (mine() != null) {
         e.setSwingHand(false);
         e.setCanceled(true);
      }
   }

   // ------------------------------------------------------------------ over the picture
   @SubscribeEvent
   public static void overlay(RenderGuiOverlayEvent.Pre e) {
      if (filming() || bars > 0.35F && film) {
         String id = e.getOverlay().id().getPath();
         if (!id.equals("chat_panel") && !id.equals("subtitles")) e.setCanceled(true);
      }
   }

   static void fill(int color, float alpha, int w, int h) {
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder b = Tesselator.getInstance().getBuilder();
      b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      int r = color >> 16 & 255, g = color >> 8 & 255, bl = color & 255, a = (int)(255 * Mth.clamp(alpha, 0, 1));
      b.vertex(0, h, 0).color(r, g, bl, a).endVertex();
      b.vertex(w, h, 0).color(r, g, bl, a).endVertex();
      b.vertex(w, 0, 0).color(r, g, bl, a).endVertex();
      b.vertex(0, 0, 0).color(r, g, bl, a).endVertex();
      BufferUploader.drawWithShader(b.end());
   }

   /** wedges from the edge of the frame towards the middle */
   static void rays(int w, int h, int seed, int count, float reach, float width, int color, float alpha) {
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder b = Tesselator.getInstance().getBuilder();
      b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      int r = color >> 16 & 255, g = color >> 8 & 255, bl = color & 255, a = (int)(255 * alpha);
      float cx = w * 0.5F, cy = h * 0.5F, far = (float)Math.hypot(w, h) * 0.55F;
      for (int i = 0; i < count; i++) {
         float an = (i + IchigoFX.hash(seed + i * 3)) * Mth.TWO_PI / count;
         float in = far * (1 - reach * (0.45F + 0.55F * IchigoFX.hash(seed + i * 3 + 1)));
         float half = width * (0.25F + IchigoFX.hash(seed + i * 3 + 2)) * 0.02F;
         b.vertex(cx + Mth.cos(an) * in, cy + Mth.sin(an) * in, 0).color(r, g, bl, 0).endVertex();
         b.vertex(cx + Mth.cos(an + half) * far, cy + Mth.sin(an + half) * far, 0).color(r, g, bl, a).endVertex();
         b.vertex(cx + Mth.cos(an - half) * far, cy + Mth.sin(an - half) * far, 0).color(r, g, bl, a).endVertex();
      }
      BufferUploader.drawWithShader(b.end());
   }

   @SubscribeEvent(priority = EventPriority.HIGH)
   public static void paint(RenderGuiEvent.Post e) {
      Play p = mine();
      if (p == null && bars <= 0 && white <= 0 && invert <= 0) return;
      GuiGraphics g = e.getGuiGraphics();
      g.flush();
      int w = g.guiWidth(), h = g.guiHeight();
      float partial = e.getPartialTick();
      RenderSystem.enableBlend();
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      if (p != null && strength() > 0.01F) {
         Script.Cut c = p.cut();
         float power = c.lines * strength();
         if (power > 0) {
            RenderSystem.defaultBlendFunc();
            rays(w, h, p.t / 2 * 97, 84, 0.42F + 0.2F * power, 1.5F, 0xFFFFFF, 0.5F * power);
            rays(w, h, p.t / 2 * 97 + 41, 46, 0.36F + 0.2F * power, 1.1F, 0x05060A, 0.55F * power);
         }
      }
         if (invert > 0 && strength() > 0.01F) {
            // the impact frame: one sheet of ink, one of paper, and the strokes that rush at the point of contact
            boolean ink = invert * 2 > invertLen;
            RenderSystem.defaultBlendFunc();
            fill(ink ? 0x050409 : 0xFFFFFF, ink ? 0.62F : 0.5F, w, h);
            rays(w, h, (p == null ? clock : p.t) * 53, 70, 0.72F, 2.6F, ink ? 0xFFFFFF : 0x050409, 0.9F);
         }
      RenderSystem.defaultBlendFunc();
      if (white > 0.01F) fill(0xFFFFFF, Math.max(0, white - 0.16F * partial), w, h);
      RenderSystem.enableCull();
      if (bars > 0) {
         float k = bars * bars * (3 - 2 * bars);
         int b = Math.round(h * 0.105F * k);
         g.fill(0, 0, w, b, 0xFF000000);
         g.fill(0, h - b, w, h, 0xFF000000);
      }
      if (title >= 0) title(g, w, h, title + partial);
      g.flush();
      RenderSystem.enableDepthTest();
      RenderSystem.disableBlend();
   }

   static void title(GuiGraphics g, int w, int h, float t) {
      Font f = MC.font;
      String s = name.getString().toUpperCase(java.util.Locale.forLanguageTag(MC.getLanguageManager().getSelected().replace('_', '-')));
      float in = IchigoFX.ease(t / 9F), out = Mth.clamp((62 - t) / 12F, 0, 1);
      float scale = Math.min(2.7F, w * 0.62F / Math.max(1, f.width(s)));
      int a = (int)(255 * Mth.clamp(in * out, 0, 1));
      if (a < 8) return;
      PoseStack m = g.pose();
      m.pushPose();
      m.translate(w * 0.075F - (1 - in) * 60 + t * 0.16F, h * 0.735F, 0);
      int bar = Math.round((f.width(s) * scale + 26) * in);
      g.fill(-10, -5, -6, Math.round(9 * scale) + 5, a << 24 | tint);
      g.fill(-6, Math.round(9 * scale) + 3, bar, Math.round(9 * scale) + 4, a << 24 | tint);
      m.scale(scale, scale, 1);
      for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}}) {
         m.pushPose();
         m.translate(d[0] * 0.55F, d[1] * 0.55F, 0);
         g.drawString(f, s, 0, 0, a << 24 | tint & 0x3F3F3F, false);
         m.popPose();
      }
      m.translate(0, 0, 1);
      g.drawString(f, s, 0, 0, a << 24 | 0xFFFFFF, false);
      m.popPose();
   }
}
