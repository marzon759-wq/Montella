package com.krolasyon.shadowpet;

import com.krolasyon.shadowpet.compat.Compat;
import com.krolasyon.shadowpet.compat.ServerCompat;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.krolasyon.shadowpet.game.ShadowEvents;
import com.krolasyon.shadowpet.registry.ModEntities;
import com.krolasyon.shadowpet.registry.ModSounds;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.Consumer;

/** SHADOW PET: your shadow gets up off the ground and lives beside you. */
@Mod(ShadowPet.MODID)
public class ShadowPet {
    public static final String MODID = "shadowpet";
    public static final Logger LOG = LogManager.getLogger("ShadowPet");

    /** set by the client: open the shadow's menu (right-click on your own shadow). Does nothing on a server. */
    public static Consumer<ShadowEntity> openMenu = e -> {};

    public ShadowPet() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ShadowConfig.register();
        ModEntities.ENTITIES.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(ModEntities::attributes);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Compat::initNetwork));
        ServerCompat.init();
        MinecraftForge.EVENT_BUS.register(ShadowEvents.class);
        if (FMLEnvironment.dist == Dist.CLIENT) com.krolasyon.shadowpet.client.ClientSetup.init(bus);
    }
}
