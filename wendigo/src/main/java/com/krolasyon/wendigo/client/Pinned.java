package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.client.event.RenderLivingEvent;

/** A player lying without a bed is always drawn with the head to the west. Under the beast it lies the way the beast faces. */
final class Pinned {
   private static LivingEntity turned;

   private Pinned() {
   }

   static void before(RenderLivingEvent.Pre<?, ?> e) {
      if (!e.isCanceled() && e.getEntity().hasPose(Pose.SLEEPING) && e.getEntity().getVehicle() instanceof WendigoEntity w) {
         turned = e.getEntity();
         e.getPoseStack().pushPose();
         e.getPoseStack().mulPose(Axis.YP.rotationDegrees(90.0F - Mth.rotLerp(e.getPartialTick(), w.yBodyRotO, w.yBodyRot)));
      }
   }

   static void after(RenderLivingEvent.Post<?, ?> e) {
      if (turned != null && turned == e.getEntity()) {
         turned = null;
         e.getPoseStack().popPose();
      }
   }
}
