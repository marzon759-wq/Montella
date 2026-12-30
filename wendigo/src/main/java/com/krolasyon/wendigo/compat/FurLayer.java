package com.krolasyon.wendigo.compat;

import com.krolasyon.wendigo.client.Fur;
import com.krolasyon.wendigo.client.SalivaDrop;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class FurLayer extends GeoRenderLayer<WendigoEntity> {
   public FurLayer(GeoRenderer<WendigoEntity> r) {
      super(r);
   }

   public void renderForBone(
      PoseStack ps, WendigoEntity e, GeoBone bone, RenderType rt, MultiBufferSource bs, VertexConsumer vc, float partial, int light, int overlay
   ) {
      if (bone.getName().startsWith("droplet_")) {
         boolean ready = bone.isTrackingMatrices();
         bone.setTrackingMatrices(true);
         if (ready
            && !e.isDeadOrDying()
            && !Minecraft.getInstance().isPaused()
            && e.tickCount % (e.state() != 6 && e.state() != 9 && e.state() < 22 ? 8 : 4) == 0
            && e.lastDrip != e.tickCount) {
            if (bone.getName().equals(switch ((e.tickCount + e.getId()) % 3) {
               case 0 -> "droplet_l";
               case 1 -> "droplet_r";
               default -> "droplet_mid";
            })) {
               Vector3d tip = bone.getWorldPosition();
               if (e.distanceToSqr(tip.x, tip.y, tip.z) < 36.0) {
                  e.lastDrip = e.tickCount;
                  SalivaDrop.release(tip.x, tip.y - 0.03, tip.z);
               }
            }
         }
      }

      Fur.capture(bone.getName(), ps.last().pose(), ps.last().normal());
   }

   public void render(
      PoseStack ps, WendigoEntity e, BakedGeoModel model, RenderType rt, MultiBufferSource bs, VertexConsumer vc, float partial, int light, int overlay
   ) {
      Fur.draw(e, bs, partial, light, overlay);
   }
}
