package com.krolasyon.palethorn.client;

import com.krolasyon.palethorn.Palethorn;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Palethorn.PALETHORN.get(), PalethornRenderer::new);
            e.registerEntityRenderer(Palethorn.NEEDLE_ENTITY.get(), ThrownItemRenderer::new);
        });
        if (System.getProperty("palethorn.autotest") != null) {
            try {       // the test driver is not part of the released jar
                Class.forName("com.krolasyon.palethorn.dev.AutoTest").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException ex) {
                Palethorn.LOG.warn("no test driver in this build");
            }
        }
    }
}
