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
         int odd = e.odd();
         boolean dead = odd == LureEntity.FROZEN;
         if (animal.tickCount != e.tickCount) {
            // once a tick: legs that belong to the distance walked, a head that belongs to what is wrong
            double dx = e.getX() - e.xo, dz = e.getZ() - e.zo;
            animal.walkAnimation.update(Math.min(1.0F, (float)Math.sqrt(dx * dx + dz * dz) * 6.0F), 0.4F);
            animal.yBodyRotO = animal.yBodyRot;
            animal.yHeadRotO = animal.yHeadRot;
            animal.xRotO = animal.getXRot();
            animal.yBodyRot = Mth.rotLerp(0.22F, animal.yBodyRot, e.getYRot());
            net.minecraft.world.entity.player.Player p = Minecraft.getInstance().player;
            float at = p == null ? 0.0F : Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(e.getX() - p.getX(), p.getZ() - e.getZ())) - animal.yBodyRot);
            float turn = Mth.wrapDegrees(animal.yHeadRot - animal.yBodyRot);
            float want = 0.0F, speed = 4.0F, pitch = 6.0F;
            switch (odd) {
               case LureEntity.STARE, LureEntity.EYES -> want = Mth.clamp(at, -85.0F, 85.0F);
               // a neck does not go that far round
               case LureEntity.SLOW_TURN -> {
                  want = at;
                  speed = 2.2F;
               }
               case LureEntity.TILT -> {
                  want = Mth.clamp(at, -60.0F, 60.0F);
                  pitch = -24.0F;
               }
               case LureEntity.GRAZE -> pitch = 48.0F;
               case LureEntity.FROZEN -> {
                  want = turn;
                  pitch = animal.getXRot();
               }
               default -> want = 22.0F * Mth.sin(age * 0.03F);
            }

            animal.yHeadRot = animal.yBodyRot + Mth.approach(turn, want, speed);
            animal.setXRot(Mth.approach(animal.getXRot(), pitch, 5.0F));
            animal.tickCount = e.tickCount;
         }

         animal.setPos(e.position());
         float body = Mth.rotLerp(pt, animal.yBodyRotO, animal.yBodyRot);
         ps.pushPose();

         try {
            ps.scale(1.0F, dead ? 1.0F : 1.0F + 0.007F * Mth.sin(age * 0.18F), 1.0F);
            EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(animal);
            renderer.render(animal, body, pt, ps, buf, light);
            if (odd == LureEntity.EYES) {
               eyes(e.shape(), ps, buf, body, Mth.rotLerp(pt, animal.yHeadRotO, animal.yHeadRot) - body, Mth.lerp(pt, animal.xRotO, animal.getXRot()));
            }
         } finally {
            ps.popPose();
         }

         super.render(e, yaw, pt, ps, buf, light);
      }
   }

   /** for a third of a second the eyes are not an animal's */
   private static void eyes(int shape, PoseStack ps, MultiBufferSource buf, float body, float yaw, float pitch) {
      float py = shape == 1 ? 4.0F : (shape == 2 ? 12.0F : 6.0F), pz = shape == 2 ? -6.0F : -8.0F;
      float ey = shape == 1 ? -0.5F : (shape == 2 ? -0.5F : -0.8F), ez = shape == 2 ? -8.05F : -6.65F, ex = shape == 1 || shape == 2 ? 3.0F : 2.2F;
      ps.pushPose();
      ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - body));
      ps.scale(-1.0F, -1.0F, 1.0F);
      ps.translate(0.0F, -1.501F, 0.0F);
      ps.translate(0.0F, py / 16.0F, pz / 16.0F);
      ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
      ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
      var m = ps.last().pose();
      var vc = buf.getBuffer(net.minecraft.client.renderer.RenderType.lightning());

      for (int s = -1; s <= 1; s += 2) {
         float x = s * ex / 16.0F, y = ey / 16.0F, z = ez / 16.0F, h = 0.034F;
         vc.vertex(m, x - h, y - h, z).color(255, 70, 24, 235).endVertex();
         vc.vertex(m, x - h, y + h, z).color(255, 70, 24, 235).endVertex();
         vc.vertex(m, x + h, y + h, z).color(255, 70, 24, 235).endVertex();
         vc.vertex(m, x + h, y - h, z).color(255, 70, 24, 235).endVertex();
      }

      ps.popPose();
   }
}
