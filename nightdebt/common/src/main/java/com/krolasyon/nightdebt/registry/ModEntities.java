package com.krolasyon.nightdebt.registry;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.entity.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NightDebt.MODID);

    public static final RegistryObject<EntityType<SleeplessEntity>> SLEEPLESS = ENTITIES.register("sleepless", () -> EntityType.Builder.<SleeplessEntity>of(SleeplessEntity::new, MobCategory.MISC)
            .sized(0.8f, 2.9f).clientTrackingRange(16).updateInterval(1).fireImmune().build("sleepless"));
    public static final RegistryObject<EntityType<IlmenEntity>> ILMEN = ENTITIES.register("ilmen", () -> EntityType.Builder.<IlmenEntity>of(IlmenEntity::new, MobCategory.MISC)
            .sized(0.9f, 2.6f).clientTrackingRange(16).updateInterval(2).fireImmune().build("ilmen"));
    public static final RegistryObject<EntityType<EchoEntity>> ECHO = ENTITIES.register("echo", () -> EntityType.Builder.<EchoEntity>of(EchoEntity::new, MobCategory.MONSTER)
            .sized(0.6f, 2.0f).clientTrackingRange(10).updateInterval(2).fireImmune().build("echo"));
    public static final RegistryObject<EntityType<AwakeVillagerEntity>> AWAKE = ENTITIES.register("awake_villager", () -> EntityType.Builder.<AwakeVillagerEntity>of(AwakeVillagerEntity::new, MobCategory.MISC)
            .sized(0.6f, 2.0f).clientTrackingRange(10).updateInterval(2).build("awake_villager"));
    public static final RegistryObject<EntityType<SleepwalkerEntity>> SLEEPWALKER = ENTITIES.register("sleepwalker", () -> EntityType.Builder.<SleepwalkerEntity>of(SleepwalkerEntity::new, MobCategory.MONSTER)
            .sized(0.6f, 2.0f).clientTrackingRange(10).updateInterval(2).build("sleepwalker"));
    public static final RegistryObject<EntityType<CrackEntity>> CRACK = ENTITIES.register("crack", () -> EntityType.Builder.<CrackEntity>of(CrackEntity::new, MobCategory.MISC)
            .sized(1f, 1f).clientTrackingRange(16).updateInterval(10).fireImmune().build("crack"));

    public static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e) {
        e.put(SLEEPLESS.get(), SleeplessEntity.attributes(1000, 0.3).build());
        e.put(ILMEN.get(), IlmenEntity.attributes(1000, 0.2).build());
        e.put(ECHO.get(), EchoEntity.attributes(24, 0.27)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 4.0)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.2).build());
        e.put(AWAKE.get(), AwakeVillagerEntity.attributes(40, 0.22).build());
        e.put(SLEEPWALKER.get(), SleepwalkerEntity.attributes(20, 0.2).add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 3.0).build());
    }

    private ModEntities() {}
}
