package com.krolasyon.beyblade.compat;

import com.krolasyon.beyblade.client.BeyBones;
import com.krolasyon.beyblade.client.BeyFx;
import com.krolasyon.beyblade.client.BeyRig;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class BeyGeoRenderer extends GeoEntityRenderer<BeybladeEntity> {
    public static final ResourceLocation GEO = V.rl("librabeyblade", "geo/beyblade.geo.json");
    public static final ResourceLocation ANIM = V.rl("librabeyblade", "animations/beyblade.animation.json");
    public static final ResourceLocation TEX = V.rl("librabeyblade", "textures/entity/part_plain.png");

    public BeyGeoRenderer(Context ctx) {
        super(ctx, new BeyGeoRenderer.Model());
        this.shadowRadius = 0.42F;
        this.shadowStrength = 0.8F;
        this.addRenderLayer(new BeyGeoRenderer.PartsLayer(this));
    }

    public void render(BeybladeEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        BeyRig rig = BeyRig.of(e, partial);
        BeyFx.before(rig, pose, buf, light);
        super.render(e, yaw, partial, pose, buf, light);
        BeyFx.after(rig, pose, buf, light, this.entityRenderDispatcher.cameraOrientation());
    }

    protected void applyRotations(BeybladeEntity e, PoseStack pose, float age, float yaw, float partial) {
    }

    protected void applyRotations(BeybladeEntity e, PoseStack pose, float age, float yaw, float partial, float nativeScale) {
    }

    public RenderType getRenderType(BeybladeEntity e, ResourceLocation tex, MultiBufferSource buf, float partial) {
        return RenderType.entityCutoutNoCull(tex);
    }

    public static class Model extends GeoModel<BeybladeEntity> {
        public ResourceLocation getModelResource(BeybladeEntity e) {
            return BeyGeoRenderer.GEO;
        }

        public ResourceLocation getTextureResource(BeybladeEntity e) {
            return BeyGeoRenderer.TEX;
        }

        public ResourceLocation getAnimationResource(BeybladeEntity e) {
            return BeyGeoRenderer.ANIM;
        }

        public void setCustomAnimations(BeybladeEntity e, long id, AnimationState<BeybladeEntity> st) {
            BeyRig rig = BeyRig.of(e, st.getPartialTick());
            rig.apply(this.bone("root"), this.bone("tilt"), this.bone("spin"), this.bone("tip_lag"));
        }

        private GeoBone bone(String n) {
            return this.getAnimationProcessor().getBone(n);
        }
    }

    public static class PartsLayer extends GeoRenderLayer<BeybladeEntity> {
        public PartsLayer(GeoRenderer<BeybladeEntity> r) {
            super(r);
        }

        public void renderForBone(
            PoseStack pose, BeybladeEntity e, GeoBone bone, RenderType type, MultiBufferSource buf, VertexConsumer vc, float partial, int light, int overlay
        ) {
            BeyBones.render(BeyRig.of(e, partial), bone.getName(), pose, buf, light);
        }
    }
}
