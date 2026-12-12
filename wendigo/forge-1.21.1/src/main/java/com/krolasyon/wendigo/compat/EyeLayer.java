package com.krolasyon.wendigo.compat;

import com.krolasyon.wendigo.client.Eyes;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The light in its sockets, coloured by what it has become (client/Eyes): amber while it starves, red once it has fed. */
public class EyeLayer extends AutoGlowingGeoLayer<WendigoEntity> {
    public EyeLayer(GeoRenderer<WendigoEntity> r) { super(r); }

    @Override
    public void render(PoseStack ps, WendigoEntity e, BakedGeoModel model, RenderType rt, MultiBufferSource bs, VertexConsumer vc,
                       float partial, int light, int overlay) {
        RenderType t = getRenderType(e, bs);
        if (t == null) return;
        float[] c = Eyes.tint(e);
        getRenderer().reRender(model, ps, bs, e, t, bs.getBuffer(t), partial, 15728640, OverlayTexture.NO_OVERLAY,
                net.minecraft.util.FastColor.ARGB32.colorFromFloat(1f, c[0], c[1], c[2]));
    }
}
