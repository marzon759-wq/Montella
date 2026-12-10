package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.entity.CorpseEntity;
import com.krolasyon.wendigo.entity.WendigoEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, WendigoMod.MODID);

    public static final RegistryObject<EntityType<WendigoEntity>> WENDIGO = ENTITIES.register("wendigo", () -> EntityType.Builder.<WendigoEntity>of(WendigoEntity::new, MobCategory.MONSTER)
            .sized(0.9f, 3.4f).clientTrackingRange(12).updateInterval(1).build("wendigo"));

    /** what is left of its kills */
    public static final RegistryObject<EntityType<CorpseEntity>> CORPSE = ENTITIES.register("corpse", () -> EntityType.Builder.<CorpseEntity>of(CorpseEntity::new, MobCategory.MISC)
            .sized(1.0f, 0.5f).clientTrackingRange(10).updateInterval(2).build("corpse"));

    public static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e) {
        e.put(WENDIGO.get(), WendigoEntity.attributes(140, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 96.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85).build());
    }

    private ModEntities() {}
}
