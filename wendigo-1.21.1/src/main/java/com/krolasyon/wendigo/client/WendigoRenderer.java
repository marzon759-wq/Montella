package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.compat.CreatureModel;
import com.krolasyon.wendigo.compat.FurLayer;
import com.krolasyon.wendigo.entity.WendigoEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class WendigoRenderer extends GeoEntityRenderer<WendigoEntity> {
   public WendigoRenderer(Context ctx) {
      super(ctx, new CreatureModel("wendigo"));
      this.shadowRadius = 0.8F;
      this.addRenderLayer(new FurLayer(this));
      this.addRenderLayer(new WendigoRenderer.EyeLight(this));
   }

   /** the only parts with anything on the glow mask: the rest of the body is not drawn a second time for it */
   private static final java.util.Set<String> LIT = java.util.Set.of(
      "eye_l", "eye_r", "snout", "jaw", "tongue_tip", "drool_l", "drool_r", "drool_mid", "droplet_l", "droplet_r", "droplet_mid"
   );
   private boolean glowPass;

   @Override
   public void renderCubesOfBone(
      com.mojang.blaze3d.vertex.PoseStack ps, software.bernie.geckolib.cache.object.GeoBone bone, com.mojang.blaze3d.vertex.VertexConsumer vc,
      int light, int overlay, int colour
   ) {
      if (!this.glowPass || LIT.contains(bone.getName())) {
         super.renderCubesOfBone(ps, bone, vc, light, overlay, colour);
      }
   }

   protected float getDeathMaxRotation(WendigoEntity e) {
      return 0.0F;
   }

   private static final class EyeLight extends AutoGlowingGeoLayer<WendigoEntity> {
      private static final ResourceLocation MASK = Compat.rl("textures/entity/wendigo_glowmask.png");

      private final WendigoRenderer owner;

      EyeLight(WendigoRenderer renderer) {
         super(renderer);
         this.owner = renderer;
      }

      @Override
      public void render(
         com.mojang.blaze3d.vertex.PoseStack ps, WendigoEntity e, software.bernie.geckolib.cache.object.BakedGeoModel model, RenderType type,
         net.minecraft.client.renderer.MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer vc, float partial, int light, int overlay
      ) {
         this.owner.glowPass = true;

         try {
            super.render(ps, e, model, type, buffers, vc, partial, light, overlay);
         } finally {
            this.owner.glowPass = false;
         }
      }

      protected RenderType getRenderType(WendigoEntity entity, net.minecraft.client.renderer.MultiBufferSource buffers) {
         return RenderType.eyes(MASK);
      }
   }
}
