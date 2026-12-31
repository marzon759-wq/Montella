package com.krolasyon.tidebell;

import com.krolasyon.tidebell.entity.CameraEntity;
import com.krolasyon.tidebell.entity.Clockwork;
import com.krolasyon.tidebell.entity.Puppet;
import com.krolasyon.tidebell.net.Net;
import com.krolasyon.tidebell.world.SeaGenerator;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(Tidebell.ID)
public class Tidebell {
    public static final String ID = "tidebell";
    public static final Logger LOG = LogUtils.getLogger();
    public static final ResourceKey<Level> SEA = ResourceKey.create(Registries.DIMENSION, id("dry_sea"));

    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, ID);
    public static final RegistryObject<EntityType<Puppet>> PUPPET = ENTITIES.register("puppet",
            () -> EntityType.Builder.<Puppet>of(Puppet::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(12).updateInterval(1).noSave().build("puppet"));
    public static final RegistryObject<EntityType<Clockwork>> CLOCKWORK = ENTITIES.register("clockwork",
            () -> EntityType.Builder.<Clockwork>of(Clockwork::new, MobCategory.MISC).sized(0.7f, 1.9f).clientTrackingRange(8).updateInterval(2).noSave().fireImmune().build("clockwork"));
    public static final RegistryObject<EntityType<CameraEntity>> CAMERA = ENTITIES.register("camera",
            () -> EntityType.Builder.<CameraEntity>of(CameraEntity::new, MobCategory.MISC).sized(0.01f, 0.01f).noSave().noSummon().build("camera"));

    static { GENERATORS.register("sea", () -> SeaGenerator.CODEC); }

    public Tidebell() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        GENERATORS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(PUPPET.get(), Puppet.attributes().build());
            e.put(CLOCKWORK.get(), Puppet.attributes().build());
        });
        Net.init();
    }

    public static ResourceLocation id(String p) { return new ResourceLocation(ID, p); }
    /** sounds need no registration: the packet carries the name */
    public static SoundEvent sound(String name) { return SoundEvent.createVariableRangeEvent(id(name)); }
    public static boolean inSea(Level l) { return l != null && l.dimension() == SEA; }
}
