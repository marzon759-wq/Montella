package com.krolasyon.shadowpet.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/** A player shaped model whose colour can be darkened for the body pass (Forge 1.20.1). */
public class TintModel<T extends LivingEntity> extends PlayerModel<T> {
    public float tr = 1f, tg = 1f, tb = 1f, ta = 1f;

    public TintModel(ModelPart root, boolean slim) { super(root, slim); }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        super.renderToBuffer(ps, vc, light, overlay, r * tr, g * tg, b * tb, a * ta);
    }

    /** draw with exactly this colour, ignoring the tint (glow layers) */
    public void draw(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        super.renderToBuffer(ps, vc, light, overlay, r, g, b, a);
    }
}
