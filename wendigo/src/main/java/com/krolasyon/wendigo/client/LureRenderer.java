package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.LureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public final class LureRenderer extends EntityRenderer<LureEntity> {
   public LureRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 0.46F;
   }

   public ResourceLocation getTextureLocation(LureEntity e) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   public void render(LureEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
      LivingEntity animal = e.modelAnimal();
      if (animal != null) {
         float age = (float)e.tickCount + pt;
         animal.tickCount = e.tickCount;
         animal.setPos(e.position());
         float body = animal.yBodyRot;
         if (animal.tickCount < 3 || animal.tickCount % 8 == 0) {
            body = Mth.rotLerp(0.16F, body, yaw);
         }

         animal.yBodyRotO = animal.yBodyRot = body;
         animal.setYRot(body);
         animal.yHeadRotO = animal.yHeadRot = body + Mth.clamp(Mth.wrapDegrees(yaw - body), -72.0F, 72.0F);
         animal.xRotO = 6.0F + 2.0F * Mth.sin(age * 0.092F) - (float)(e.tickCount % 91 < 6 ? 23 : 0);
         animal.setXRot(animal.xRotO);
         ps.pushPose();

         try {
            ps.scale(1.0F, 1.0F + 0.007F * Mth.sin(age * 0.18F), 1.0F);
            EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(animal);
            renderer.render(animal, body, pt, ps, buf, light);
         } finally {
            ps.popPose();
         }

         super.render(e, yaw, pt, ps, buf, light);
      }
   }
}
