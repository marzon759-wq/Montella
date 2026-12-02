package com.krolasyon.bloodsea2;

import com.krolasyon.bloodsea2.compat.Compat;
import com.krolasyon.bloodsea2.compat.ServerCompat;
import com.krolasyon.bloodsea2.compat.WorldCompat;
import com.krolasyon.bloodsea2.game.SeaEvents;
import com.krolasyon.bloodsea2.registry.ModBlocks;
import com.krolasyon.bloodsea2.registry.ModFluids;
import com.krolasyon.bloodsea2.registry.ModItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** BLOOD SEA: an endless ocean of blood under a white sun and a blood moon. */
@Mod(BloodSea2.MODID)
public class BloodSea2 {
    public static final String MODID = "bloodsea2";
    public static final Logger LOG = LogManager.getLogger("BloodSea2");

    public BloodSea2() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        com.krolasyon.bloodsea2.registry.ModProps.init();
        ModFluids.FLUID_TYPES.register(bus);
        ModFluids.FLUIDS.register(bus);
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        com.krolasyon.bloodsea2.registry.ModEntities.ENTITIES.register(bus);
        com.krolasyon.bloodsea2.registry.ModSounds.SOUNDS.register(bus);
        bus.addListener(com.krolasyon.bloodsea2.registry.ModEntities::attributes);
        WorldCompat.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Compat::initNetwork));
        ServerCompat.init();
        MinecraftForge.EVENT_BUS.register(SeaEvents.class);
        if (FMLEnvironment.dist == Dist.CLIENT) com.krolasyon.bloodsea2.client.ClientSetup.init(bus);
    }
}
