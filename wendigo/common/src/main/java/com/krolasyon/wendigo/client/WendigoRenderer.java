package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.CreatureModel;
import com.krolasyon.wendigo.entity.WendigoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Wendigo: its model, its painted skin, and the two points of light in its sockets that show in the dark. */
public class WendigoRenderer extends GeoEntityRenderer<WendigoEntity> {
    public WendigoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CreatureModel<>("wendigo"));
        this.shadowRadius = 0.8f;
        addRenderLayer(new com.krolasyon.wendigo.compat.FurLayer(this));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** it does not tip over and go red when it dies: it has its own way of going */
    @Override
    protected float getDeathMaxRotation(WendigoEntity e) { return 0f; }
}
