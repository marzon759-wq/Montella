package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.entity.CorpseEntity;
import com.krolasyon.wendigo.entity.LureEntity;
import com.krolasyon.wendigo.entity.WendigoEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "wendigo");
   public static final RegistryObject<EntityType<WendigoEntity>> WENDIGO = ENTITIES.register(
      "wendigo", () -> Builder.of(WendigoEntity::new, MobCategory.MONSTER).sized(0.9F, 3.4F).clientTrackingRange(12).updateInterval(1).build("wendigo")
   );
   public static final RegistryObject<EntityType<CorpseEntity>> CORPSE = ENTITIES.register(
      "corpse", () -> Builder.of(CorpseEntity::new, MobCategory.MISC).sized(1.0F, 0.5F).clientTrackingRange(10).updateInterval(2).build("corpse")
   );
   public static final RegistryObject<EntityType<LureEntity>> LURE = ENTITIES.register(
      "lure", () -> Builder.of(LureEntity::new, MobCategory.MISC).sized(0.9F, 1.3F).noSave().noSummon().clientTrackingRange(8).updateInterval(2).build("lure")
   );

   public static void attributes(EntityAttributeCreationEvent e) {
      e.put(
         (EntityType)WENDIGO.get(),
         WendigoEntity.attributes(140.0, 0.3)
            .add(Attributes.ATTACK_DAMAGE, 9.0)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.FOLLOW_RANGE, 96.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
            .build()
      );
   }

   private ModEntities() {
   }
}
