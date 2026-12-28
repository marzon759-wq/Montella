package dev.rev.denji;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Gear 5: his body gives way to every blow and springs back, and what he touches becomes as he is. The ground swells and throws people into the air,
 * whoever falls on it bounces, arrows come back, and a thunderbolt is something one can take hold of.
 */
@EventBusSubscriber(modid = "denji")
public final class Rubber {
   private Rubber() {}
   private static final class Field { Vec3 at; double r; int until; ServerPlayer owner; }
   private static final Map<ServerLevel, List<Field>> FIELDS = new WeakHashMap<>();
   private static final Map<LivingEntity, Double> FALLING = new WeakHashMap<>();
   private static final Map<LivingEntity, Integer> SPRUNG = new WeakHashMap<>();

   static boolean is(int f) { return f == 58 || f == 59; }
   static boolean is(LivingEntity e) {
      Combat c = e instanceof ServerPlayer p ? Combat.players.get(p) : null;
      return c != null && c.bound == 5 && is(c.form);
   }

   /** the whole land round this place is rubber for a while */
   private static void field(ServerPlayer p, Vec3 at, double r, int ticks) {
      Field f = new Field();
      f.at = at; f.r = r; f.owner = p; f.until = (int)(p.serverLevel().getGameTime() + ticks);
      List<Field> all = FIELDS.computeIfAbsent(p.serverLevel(), x -> new ArrayList<>());
      all.removeIf(x -> x.owner == p);
      all.add(f);
   }

   /** a wave runs through the ground; those who stand on it learn what a trampoline is */
   private static void wave(Combat c, ServerPlayer p, Vec3 at, double r, double lift, float damage) {
      Ruin.show(p, at, new Vec3(0, 1, 0), r, 0.5 + r * 0.09, Ruin.Sweep.RUBBER, 0xFFF6E0);
      for (LivingEntity v : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, 4, r))) {
         if (v == p || !c.valid(p, v) || v.position().distanceToSqr(at) > r * r) continue;
         if (damage > 0 && !c.hit(p, v, damage, 0)) continue;
         Vec3 out = v.position().subtract(at).multiply(1, 0, 1);
         out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.35);
         v.setDeltaMovement(out.add(0, lift, 0));
         v.hurtMarked = true;
         squash(p, v, 0.8);
      }
   }
   static void squash(ServerPlayer by, LivingEntity who, double how) {
      Ruin.tell(by.serverLevel(), who.position(), 96, new Ruin.Sweep(who.getId(), who.position(), new Vec3(0, 1, 0), 0, (float)how, Ruin.Sweep.SQUASH, 0));
   }

   static void step(Combat c, ServerPlayer p, int t) {
      if (c.bound != 5 || !is(c.form)) return;
      ServerLevel l = p.serverLevel();
      double k = c.form == 59 ? 1.35 : 1;
      if (c.move == Denji.Move.SHIFT && t == 34 || c.move == Denji.Move.ULTIMATE && t == 24 && c.form == 58) { field(p, p.position(), 15 * k, 220); wave(c, p, p.position(), 13 * k, 0.75, 0); }
      if (c.move == Denji.Move.BURST) {
         // he takes the ground like a blanket and shakes it
         if (t == 7) { Luffy.at(p, "lf_spring", 0.9F, 0.9F); field(p, p.position(), 14 * k, 180); wave(c, p, p.position(), 7 * k, 0.55, 4); }
         if (t == 17) { Luffy.at(p, "lf_bounce", 1, 0.8F); wave(c, p, p.position(), 14 * k, 1.15, 8); }
      }
      if (c.move == Denji.Move.SMASH && t == 13) wave(c, p, p.position().add(c.facing.scale(3 * k)), 8 * k, 0.8, 0);
      // Kaminari: the bolt comes when he reaches for it, and then it is a spear
      if (c.move == Denji.Move.SIGNATURE && c.form == 58) {
         if (t == 3) { Ruin.show(p, p.position().add(0, 26, 0), p.position().add(0, 2.4, 0), 9, 0.9, Ruin.Sweep.THUNDER, 0xBFD8FF); Luffy.at(p, "wang_thunder", 1.1F, 1.2F); }
         if (t == 11) {
            LivingEntity v = l.getEntity(c.lockId) instanceof LivingEntity x && c.valid(p, x) && x.distanceToSqr(p) < 1024 ? x : null;
            if (v == null) for (LivingEntity o : c.nearby(p, 26)) {
               Vec3 to = o.getBoundingBox().getCenter().subtract(p.getEyePosition());
               if (to.normalize().dot(p.getLookAngle()) > (o.distanceToSqr(p) < 25 ? 0.5 : 0.86) && (v == null || o.distanceToSqr(p) < v.distanceToSqr(p))) v = o;
            }
            Vec3 end = v != null ? v.getBoundingBox().getCenter() : p.getEyePosition().add(p.getLookAngle().scale(26));
            Ruin.show(p, p.position().add(0, 2.1, 0).add(c.facing.scale(0.7)), end, 11, 1.3, Ruin.Sweep.THUNDER, 0xBFD8FF);
            Luffy.at(p, "wang_thunder", 1.4F, 0.9F);
            if (v != null && c.hit(p, v, 21, 1.1)) { squash(p, v, 1.1); Combat.slow(p, v, 24, 3); }
         }
      }
      if (c.move == Denji.Move.DASH && t == 2) squash(p, p, -0.9);
      if ((c.move == Denji.Move.SLASH5 || c.move == Denji.Move.CROSS) && t == 5) squash(p, p, 0.5);
   }

   /** every blow of his leaves the other one swinging like a jelly */
   static void struck(ServerPlayer p, LivingEntity v, double force) { if (is(p)) squash(p, v, 0.45 + Math.min(0.75, force * 0.5)); }

   @SubscribeEvent(priority = EventPriority.HIGH)
   public static void arrow(ProjectileImpactEvent e) {
      if (!(e.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult h) || !(h.getEntity() instanceof ServerPlayer p) || !is(p)) return;
      Projectile a = e.getProjectile();
      if (a.getOwner() == p || a.level().isClientSide) return;
      LivingEntity shooter = a.getOwner() instanceof LivingEntity x ? x : null;
      double v = Math.max(1.2, a.getDeltaMovement().length() * 1.15);
      Vec3 back = shooter != null ? shooter.getBoundingBox().getCenter().subtract(a.position()).normalize().add(0, 0.06, 0) : a.getDeltaMovement().normalize().scale(-1);
      a.setOwner(p);
      a.setDeltaMovement(back.scale(v));
      a.setPos(a.position().add(back.scale(1.1)));
      if (a instanceof AbstractArrow s) s.setBaseDamage(s.getBaseDamage() * 1.3);
      a.hurtMarked = true;
      squash(p, p, 0.8);
      Luffy.at(p, "lf_bounce", 0.9F, 1.1F);
      e.setCanceled(true);
   }

   /** flattened, stretched, eyes on stalks: a blow does less to rubber, and it comes back at the one who gave it */
   @SubscribeEvent(priority = EventPriority.LOW)
   public static void soft(LivingDamageEvent e) {
      if (!(e.getEntity() instanceof ServerPlayer p) || !is(p) || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
      e.setAmount(e.getAmount() * 0.8F);
      if (p.tickCount - SPRUNG.getOrDefault(p, -99) < 7) return;
      SPRUNG.put(p, p.tickCount);
      squash(p, p, 0.9);
      Ruin.tell(p.serverLevel(), p.position(), 96, new Ruin.Sweep(p.getId(), p.position(), new Vec3(0, 1, 0), 0, 1, Ruin.Sweep.EYES, 0));
      if (e.getSource().getDirectEntity() instanceof LivingEntity v && v != p && !Saga.busy(p) && v.distanceToSqr(p) < 36) {
         Vec3 out = v.position().subtract(p.position()).multiply(1, 0, 1).normalize();
         v.setDeltaMovement(out.scale(0.9).add(0, 0.32, 0));
         v.hurtMarked = true;
         squash(p, v, 0.7);
         Luffy.at(p, "lf_bounce", 0.8F, 1.25F);
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGH)
   public static void land(LivingFallEvent e) {
      if (e.getEntity().level().isClientSide) return;
      if (is(e.getEntity()) || FALLING.containsKey(e.getEntity())) e.setCanceled(true);
   }

   @SubscribeEvent
   public static void world(TickEvent.LevelTickEvent e) {
      if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l)) return;
      for (ServerPlayer p : l.players()) if (is(p)) {
         Combat c = Combat.players.get(p);
         boolean stride = p.onGround() && p.getDeltaMovement().horizontalDistanceSqr() + sq(p.getX() - p.xo) + sq(p.getZ() - p.zo) > 0.012;
         // he runs, and the land runs in waves under him
         if (stride && p.tickCount % 7 == 0 && c.move == Denji.Move.IDLE) Ruin.show(p, p.position(), new Vec3(0, 1, 0), c.form == 59 ? 5 : 3.4, c.form == 59 ? 0.6 : 0.36, Ruin.Sweep.RUBBER, 0xFFF6E0);
         bounce(l, p, p, 0.52);
      }
      List<Field> all = FIELDS.get(l);
      if (all == null) return;
      all.removeIf(f -> f.until < l.getGameTime() || f.owner.isRemoved() || !is(f.owner));
      for (Field f : all) {
         Combat c = Combat.players.get(f.owner);
         for (LivingEntity v : l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(f.at, f.at).inflate(f.r, 9, f.r))) if (v != f.owner && c != null && c.valid(f.owner, v)) bounce(l, f.owner, v, 0.62);
      }
      if (all.isEmpty()) FIELDS.remove(l);
   }
   private static double sq(double x) { return x * x; }

   /** what comes down goes up again, a little less high every time */
   private static void bounce(ServerLevel l, ServerPlayer by, LivingEntity v, double keep) {
      if (!v.onGround()) { double y = v.getDeltaMovement().y; if (y < -0.32 && !v.isInWater() && !(v instanceof ServerPlayer q && q.getAbilities().flying)) FALLING.put(v, Math.max(-y, fallen(v))); return; }
      Double was = FALLING.remove(v);
      if (was == null || Saga.busy(v) || v.isShiftKeyDown()) return;
      double up = Math.min(1.3, was * keep);
      if (up < 0.26) return;
      v.setDeltaMovement(v.getDeltaMovement().multiply(0.9, 0, 0.9).add(0, up, 0));
      v.hurtMarked = true;
      v.fallDistance = 0;
      Ruin.show(by, v.position(), new Vec3(0, 1, 0), 2.4 + up * 2.5, 0.25 + up * 0.5, Ruin.Sweep.RUBBER, 0xFFF6E0);
      squash(by, v, Math.min(1.1, 0.4 + up * 0.6));
      Luffy.at(v, "lf_bounce", 0.55F, 1.35F - (float)up * 0.35F);
   }
   /** a player's own speed stays with his client: the server only knows how far he has come down */
   private static double fallen(LivingEntity v) { return v instanceof ServerPlayer ? Math.min(2, Math.sqrt(v.fallDistance * 0.16)) : 0; }
}
