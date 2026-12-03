package com.krolasyon.shadowpet.registry;

import com.krolasyon.shadowpet.ShadowPet;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ShadowPet.MODID);

    public static final RegistryObject<EntityType<ShadowEntity>> SHADOW = ENTITIES.register("shadow", () -> EntityType.Builder.<ShadowEntity>of(ShadowEntity::new, MobCategory.MISC)
            .sized(0.6f, 1.8f).clientTrackingRange(10).updateInterval(2).fireImmune().noSummon().build("shadow"));

    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(SHADOW.get(), PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
    }

    private ModEntities() {}
}
