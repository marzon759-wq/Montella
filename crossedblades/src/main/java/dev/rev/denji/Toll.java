package dev.rev.denji;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * What a blow costs. Nobody has more hearts than before; the hearts simply last: every ordinary blow on a fighter takes a small, bounded part of
 * them, and the finisher, which has to be earned, takes the great part.
 */
@EventBusSubscriber(modid = "denji")
public final class Toll {
   /** of all his hearts: what a finisher takes from a fighter, and from anything else that lives */
   static final float FINISH = 0.5F, SLAY = 70.0F, SLAY_PART = 0.35F;
   private static final class Tab { UUID victim, last; float paid; int since, ended = -999; }
   private static final Map<UUID, Tab> TABS = new HashMap<>();
   private static final Map<LivingEntity, Integer> FIGHTING = new WeakHashMap<>();
   /** the last blow of a finisher is being struck right now */
   static boolean closing;

   private Toll() {}

   static boolean fighter(LivingEntity e) {
      if (e instanceof Rival) return true;
      Combat c = e instanceof ServerPlayer p ? Combat.players.get(p) : null;
      return c != null && c.bound != 0 && c.form != 0;
   }

   /** the tick of the last blow of the finisher he is in the middle of; the filmed ones say it themselves */
   static int last(Combat c) {
      int[] b = Garou.is(c.form) ? GarouArt.BEATS[c.form - 90] : Wang.is(c.form) ? Wang.BEATS[c.form - 63] : null;
      return b != null ? b[b.length - 1] : Finale.end(c.form);
   }

   static float whole(LivingEntity v) { return fighter(v) ? v.getMaxHealth() * FINISH : Math.max(SLAY, v.getMaxHealth() * SLAY_PART); }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void damage(LivingDamageEvent e) {
      LivingEntity v = e.getEntity();
      if (v.level().isClientSide || e.getAmount() <= 0) return;
      LivingEntity from = e.getSource().getEntity() instanceof LivingEntity x && x != v ? x : null;
      Combat c = from instanceof ServerPlayer p ? Combat.players.get(p) : null;
      if (from != null) { FIGHTING.put(v, v.tickCount); FIGHTING.put(from, from.tickCount); }
      if (c != null && c.bound != 0 && c.move == Denji.Move.EXECUTION && (v.getId() == c.target || v.getUUID().equals(c.finishId))) {
         e.setAmount(finisher(c, (ServerPlayer)from, v, e.getAmount()));
         return;
      }
      if (!fighter(v) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
      float k = v instanceof Rival ? 0.16F : from == null ? 0.6F : fighter(from) && from instanceof Player ? 0.2F : 0.22F;
      float top = from == null ? 0.4F : c != null && c.move == Denji.Move.ULTIMATE ? 0.12F : Saga.busy(v) ? 0.08F : 0.05F;
      float amount = Math.min(e.getAmount() * k, v.getMaxHealth() * top);
      e.setAmount(from == null ? amount : wind(v, amount));
   }

   private static final class Wind { float left = 1; int at; }
   private static final Map<LivingEntity, Wind> WIND = new WeakHashMap<>();
   /** a flurry is worth a flurry, not thirty blows: what he can lose in a short time is bounded, and what goes beyond it only grazes */
   private static float wind(LivingEntity v, float amount) {
      Wind w = WIND.computeIfAbsent(v, x -> new Wind());
      float pool = v.getMaxHealth() * 0.13F;
      if (v.tickCount < w.at) w.left = 1;
      w.left = Math.min(1, w.left + (v.tickCount - w.at) * 0.0095F);
      w.at = v.tickCount;
      float full = Math.min(amount, w.left * pool);
      w.left -= full / pool;
      return full + (amount - full) * 0.12F;
   }

   private static float finisher(Combat c, ServerPlayer p, LivingEntity v, float raw) {
      Tab t = TABS.computeIfAbsent(p.getUUID(), x -> new Tab());
      if (!v.getUUID().equals(t.victim) || p.tickCount - t.since > 400 || p.tickCount < t.since) { t.victim = v.getUUID(); t.paid = 0; t.since = p.tickCount; }
      float whole = whole(v);
      // what is still rolling after the last blow only grazes him: the price has been paid
      if (p.tickCount >= t.ended && p.tickCount - t.ended < 60 && v.getUUID().equals(t.last)) return Math.min(Math.min(raw * 0.1F, whole * 0.02F), Math.max(0, v.getHealth() - 1));
      // the filmed ones say when; the others know their own last beat
      boolean end = closing || !Saga.busy(p) && c.age >= last(c);
      float amount;
      if (end) {
         amount = Math.max(whole * 0.3F, whole - t.paid);
         t.victim = null;
         t.last = v.getUUID();
         t.ended = p.tickCount;
      } else {
         // on the way there every blow is felt, but the last heart waits for the last blow
         amount = Math.min(Math.min(Math.max(raw * 0.4F, whole * 0.035F), whole * 0.09F), Math.max(0, whole * 0.55F - t.paid));
         amount = Math.min(amount, Math.max(0, v.getHealth() - 1));
         t.paid += amount;
      }
      return amount;
   }

   /** in the middle of a fight wounds close slowly */
   @SubscribeEvent
   public static void heal(LivingHealEvent e) {
      LivingEntity v = e.getEntity();
      if (!v.level().isClientSide && fighter(v) && v.tickCount - FIGHTING.getOrDefault(v, -9999) < 160 && v.tickCount >= FIGHTING.getOrDefault(v, 0)) e.setAmount(e.getAmount() * 0.35F);
   }
}
