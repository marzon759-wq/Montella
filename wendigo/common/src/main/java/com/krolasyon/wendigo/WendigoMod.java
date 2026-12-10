package com.krolasyon.wendigo;

import com.krolasyon.wendigo.game.Events;
import com.krolasyon.wendigo.game.Settings;
import com.krolasyon.wendigo.game.Spawner;
import com.krolasyon.wendigo.registry.ModEntities;
import com.krolasyon.wendigo.registry.ModItems;
import com.krolasyon.wendigo.registry.ModSounds;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** WENDIGO: something too tall and too thin lives in the cold forests now, and it has learned your friends' voices. */
@Mod(WendigoMod.MODID)
public class WendigoMod {
    public static final String MODID = "wendigo";
    public static final Logger LOG = LogManager.getLogger("Wendigo");

    public WendigoMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        com.krolasyon.wendigo.registry.ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(ModEntities::attributes);
        bus.addListener(ModItems::tabs);
        Settings.load();
        MinecraftForge.EVENT_BUS.register(Events.class);
        com.krolasyon.wendigo.compat.Compat.onServerTick(Spawner::tick);
        if (FMLEnvironment.dist == Dist.CLIENT) com.krolasyon.wendigo.client.ClientSetup.init(bus);
    }
}
