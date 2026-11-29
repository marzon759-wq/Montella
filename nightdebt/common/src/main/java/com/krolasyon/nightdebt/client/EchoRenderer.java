package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.entity.EchoEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** An Echo is drawn see-through: its texture carries its own transparency. */
public class EchoRenderer extends CreatureRenderer<EchoEntity> {
    public EchoRenderer(EntityRendererProvider.Context ctx) { super(ctx, "echo", 0.3f); }

    @Override
    public RenderType getRenderType(EchoEntity e, ResourceLocation tex, MultiBufferSource buf, float pt) {
        return RenderType.entityTranslucent(tex);
    }
}
