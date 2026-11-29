package com.krolasyon.nightdebt;

import com.krolasyon.nightdebt.compat.Compat;
import com.krolasyon.nightdebt.compat.ServerCompat;
import com.krolasyon.nightdebt.game.Events;
import com.krolasyon.nightdebt.registry.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** NIGHT DEBT: every night you sleep through is kept somewhere under the world, and one day it comes due. */
@Mod(NightDebt.MODID)
public class NightDebt {
    public static final String MODID = "nightdebt";
    public static final Logger LOG = LogManager.getLogger("NightDebt");

    public NightDebt() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(ModEntities::attributes);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Compat::initNetwork));
        ServerCompat.init();
        MinecraftForge.EVENT_BUS.register(Events.class);
        if (FMLEnvironment.dist == Dist.CLIENT) com.krolasyon.nightdebt.client.ClientSetup.init(bus);
    }
}
