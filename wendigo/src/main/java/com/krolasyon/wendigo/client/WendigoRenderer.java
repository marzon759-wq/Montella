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

   protected float getDeathMaxRotation(WendigoEntity e) {
      return 0.0F;
   }

   private static final class EyeLight extends AutoGlowingGeoLayer<WendigoEntity> {
      private static final ResourceLocation MASK = Compat.rl("textures/entity/wendigo_glowmask.png");

      EyeLight(WendigoRenderer renderer) {
         super(renderer);
      }

      protected RenderType getRenderType(WendigoEntity entity) {
         return RenderType.eyes(MASK);
      }
   }
}
