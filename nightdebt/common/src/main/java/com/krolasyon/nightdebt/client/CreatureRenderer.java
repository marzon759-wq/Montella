package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.CreatureBase;
import com.krolasyon.nightdebt.compat.CreatureModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Draws any creature of the Night Debt from its kind's model, painted texture and animations. */
public class CreatureRenderer<T extends CreatureBase> extends GeoEntityRenderer<T> {
    public CreatureRenderer(EntityRendererProvider.Context ctx, String kind, float shadow) {
        super(ctx, new CreatureModel<>(kind));
        this.shadowRadius = shadow;
    }

    /** what has fed on many owed nights is bigger: the Sleepless and the Echoes grow with the debt */
    @Override
    public void render(T e, float yaw, float pt, com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buf, int light) {
        float s = e instanceof com.krolasyon.nightdebt.entity.SleeplessEntity sl ? 1f + sl.mutation() * 0.035f
                : e instanceof com.krolasyon.nightdebt.entity.EchoEntity ec ? 1f + ec.mutation() * 0.02f : 1f;
        if (s == 1f) { super.render(e, yaw, pt, ps, buf, light); return; }
        ps.pushPose();
        ps.scale(s, s, s);
        super.render(e, yaw, pt, ps, buf, light);
        ps.popPose();
    }

    /** the dead do not fall over and turn red: they have their own ways of going */
    @Override
    protected float getDeathMaxRotation(T e) { return 0f; }
}
