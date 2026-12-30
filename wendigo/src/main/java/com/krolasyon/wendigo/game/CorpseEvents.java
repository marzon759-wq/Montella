package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.entity.CorpseEntity;
import com.krolasyon.wendigo.entity.WendigoEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

final class CorpseEvents {
   private static final Map<LivingEntity, Long> REPLACED = new WeakHashMap<>();

   private CorpseEvents() {
   }

   static void died(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (!event.isCanceled()
         && victim.level() instanceof ServerLevel level
         && (!(victim instanceof TamableAnimal pet) || !pet.isTame())
         && (!(victim instanceof AbstractHorse horse) || !horse.isTamed())
         && event.getSource().getEntity() instanceof WendigoEntity w
         && (victim instanceof Animal || victim instanceof AbstractVillager || victim instanceof Player)) {
         CorpseEntity corpse = CorpseEntity.of(level, victim);
         if (corpse != null) {
            w.feedOn(corpse);
            if (!(victim instanceof Player)) {
               REPLACED.put(victim, level.getGameTime());
               Gore.removeLater(victim);
            }
         }
      }
   }

   static void drops(LivingDropsEvent event) {
      if (event.getSource().getEntity() instanceof WendigoEntity && event.getEntity().level() instanceof ServerLevel level) {
         Long tick = REPLACED.remove(event.getEntity());
         if (tick != null && tick == level.getGameTime()) {
            event.getDrops().removeIf(drop -> recoveredFromBody(drop.getItem().getItem()));
         }
      }
   }

   private static boolean recoveredFromBody(Item item) {
      return item == Items.BONE
         || item == Items.BEEF
         || item == Items.COOKED_BEEF
         || item == Items.PORKCHOP
         || item == Items.COOKED_PORKCHOP
         || item == Items.MUTTON
         || item == Items.COOKED_MUTTON
         || item == Items.CHICKEN
         || item == Items.COOKED_CHICKEN
         || item == Items.RABBIT
         || item == Items.COOKED_RABBIT;
   }
}
