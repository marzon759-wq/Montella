package dev.rev.denji;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A fighter never gives the game's own "oof". Its hurt, death and fist sounds are silenced on him, and if the blow
 * did not already bring one of the mod's impacts with it (a zombie, an arrow, a fall) one is played in its place.
 */
@Mod.EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
final class HitSound {
   private static final Pattern HURT = Pattern.compile("entity\\.(player|generic)\\.(hurt.*|death)");
   private static final Pattern FIST = Pattern.compile("entity\\.player\\.attack\\..+");
   private static final Pattern FALL = Pattern.compile("entity\\.(player|generic)\\.(small_fall|big_fall)");
   private static final Pattern IMPACT = Pattern.compile("(.+_)?(hit|impact_heavy|parry|deflect|guard|smash|crash|hammer|punch|hilt|wall|barrage|pierce|clash|break|flick|tap|woodhit|steelhit|hit2|bones|cutspace)");

   private record Heard(Vec3 at, int tick) {}
   private record Owed(LivingEntity who, boolean dead, int tick) {}

   private static final List<Heard> IMPACTS = new ArrayList<>();
   private static final Map<Integer, Owed> OWED = new HashMap<>();
   private static int now;

   private HitSound() {}

   static int form(Entity e) {
      return e instanceof Rival r ? r.form() : e instanceof Ally a ? a.form() : e instanceof Shade s ? s.kind() : e instanceof Player ? Client.form(e.getId()) : 0;
   }

   /** the one the sound belongs to: the nearest body that could have made it, or null if that is not a fighter */
   private static LivingEntity owner(Vec3 at, boolean player, double reach) {
      LivingEntity best = null;
      double near = reach * reach;
      for (LivingEntity e : Minecraft.getInstance().level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach + 1))) {
         if (player != e instanceof Player) continue;
         double d = e.position().distanceToSqr(at);
         if (d < near) {
            near = d;
            best = e;
         }
      }
      return form(best) == 0 ? null : best;
   }

   private static boolean fighterNear(Vec3 at, double reach) {
      for (LivingEntity e : Minecraft.getInstance().level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach))) {
         if (form(e) != 0) return true;
      }
      return false;
   }

   @SubscribeEvent
   public static void heard(PlaySoundEvent event) {
      SoundInstance s = event.getOriginalSound();
      if (s == null || event.getSound() == null || Minecraft.getInstance().level == null || s.isRelative()) return;
      String space = s.getLocation().getNamespace(), name = s.getLocation().getPath();
      Vec3 at = new Vec3(s.getX(), s.getY(), s.getZ());
      if (space.equals("denji")) {
         if (IMPACT.matcher(name).matches()) IMPACTS.add(new Heard(at, now));
      } else if (space.equals("minecraft")) {
         if (HURT.matcher(name).matches()) {
            LivingEntity who = owner(at, name.startsWith("entity.player"), 4);
            if (who == null) return;
            event.setSound(null);
            boolean dead = name.endsWith("death");
            OWED.merge(who.getId(), new Owed(who, dead, now), (a, b) -> new Owed(a.who, a.dead || b.dead, a.tick));
         } else if (FIST.matcher(name).matches() && fighterNear(at, 4)) {
            event.setSound(null);
         } else if (FALL.matcher(name).matches() && Wang.live(form(owner(at, name.startsWith("entity.player"), 2)))) {
            event.setSound(null); // Wang Ling's landings have their own sound
         }
      }
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent event) {
      if (event.phase != TickEvent.Phase.END) return;
      now++;
      if (Minecraft.getInstance().level == null) {
         OWED.clear();
         IMPACTS.clear();
         return;
      }
      // the mod's own impact leaves the server right after the hurt sound: give it one tick to arrive
      for (Iterator<Owed> it = OWED.values().iterator(); it.hasNext(); ) {
         Owed o = it.next();
         if (now - o.tick < 2) continue;
         it.remove();
         Vec3 at = o.who.position().add(0, o.who.getBbHeight() * 0.58, 0);
         if (IMPACTS.stream().noneMatch(h -> h.at.distanceToSqr(at) < 25)) land(o, at);
      }
      IMPACTS.removeIf(h -> now - h.tick > 4);
   }

   private static void land(Owed o, Vec3 at) {
      DamageSource source = o.who.getLastDamageSource();
      Entity by = source == null ? null : source.getEntity();
      int form = form(by) != 0 ? form(by) : form(o.who);
      boolean blow = by != null;
      String sound = Audio30.fallback(Luffy.is(form) ? (o.dead ? "lf_hammer" : "lf_punch")
         : Sung.rig(form) ? (o.dead ? "sung_impact_heavy" : "sung_hit")
         : !blow || form < 4 ? (o.dead ? "impact_heavy" : "hit")
         : Nine.is(form) ? (o.dead ? "aizen_impact_heavy" : "aizen_hit")
         : o.dead ? "ichi_impact_heavy" : "ichi_hit", form, o.dead);
      // burning, drowning and the like tick on and on: only a dull thud
      float volume = o.dead ? 0.85F : blow ? 0.75F : 0.42F;
      var random = o.who.getRandom();
      Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(Denji.sound(sound), SoundSource.PLAYERS, volume,
         0.95F + random.nextFloat() * 0.1F, net.minecraft.util.RandomSource.create(random.nextLong()), at.x, at.y, at.z));
   }
}
