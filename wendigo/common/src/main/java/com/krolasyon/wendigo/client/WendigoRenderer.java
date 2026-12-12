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

    /** the bigger it has grown on what it has eaten, the bigger it is drawn */
    @Override
    public void render(WendigoEntity e, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack ps,
                       net.minecraft.client.renderer.MultiBufferSource buf, int light) {
        float k = e.sizeScale();
        float t = Disguise.tear(e, partial);
        if (t >= 0 && e.isDisguised()) {
            // found out: the shape comes apart, and it unfolds out of the middle of it
            Disguise.renderTear(e, partial, ps, buf, light, t);
            float burst = (float) WendigoEntity.TEAR_BURST / WendigoEntity.TEAR_TICKS;
            if (t < burst) { this.shadowRadius = 0.5f; return; }
            float o = Math.min(1f, (t - burst) / (1f - burst));
            // out of a person's size up to its own, overshooting a little as it straightens
            float c = 1.7f, q = o - 1f;
            k *= 0.4f + 0.6f * (1f + (c + 1f) * q * q * q + c * q * q);
        } else if (e.isDisguised()) {
            // someone it has eaten, walking toward you
            this.shadowRadius = 0.5f;
            if (Disguise.render(e, yaw, partial, ps, buf, light)) return;
        }
        this.shadowRadius = 0.8f * k;
        ps.pushPose();
        ps.scale(k, k, k);
        super.render(e, yaw, partial, ps, buf, light);
        ps.popPose();
    }

    /** it does not tip over and go red when it dies: it has its own way of going */
    @Override
    protected float getDeathMaxRotation(WendigoEntity e) { return 0f; }
}
