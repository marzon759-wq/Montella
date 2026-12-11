package com.krolasyon.wendigo.compat;

import com.krolasyon.wendigo.client.Fur;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Hooks the hand-drawn coat (client/Fur) into GeckoLib: bone poses while the model draws, then the hair after it. */
public class FurLayer extends GeoRenderLayer<WendigoEntity> {
    public FurLayer(GeoRenderer<WendigoEntity> r) { super(r); }

    @Override
    public void renderForBone(PoseStack ps, WendigoEntity e, GeoBone bone, RenderType rt, MultiBufferSource bs, VertexConsumer vc,
                              float partial, int light, int overlay) {
        Fur.capture(bone.getName(), ps.last().pose(), ps.last().normal());
    }

    @Override
    public void render(PoseStack ps, WendigoEntity e, BakedGeoModel model, RenderType rt, MultiBufferSource bs, VertexConsumer vc,
                       float partial, int light, int overlay) {
        Fur.draw(e, bs, partial, light, overlay);
    }
}
