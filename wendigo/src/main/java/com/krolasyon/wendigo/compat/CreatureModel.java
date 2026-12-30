package com.krolasyon.wendigo.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class CreatureModel<T extends CreatureBase> extends GeoModel<T> {
   private final ResourceLocation geo;
   private final ResourceLocation tex;
   private final ResourceLocation anim;

   public CreatureModel(String kind) {
      this.geo = Compat.rl("geo/" + kind + ".geo.json");
      this.tex = Compat.rl("textures/entity/" + kind + ".png");
      this.anim = Compat.rl("animations/" + kind + ".animation.json");
   }

   public ResourceLocation getModelResource(T e) {
      return this.geo;
   }

   public ResourceLocation getTextureResource(T e) {
      return this.tex;
   }

   public ResourceLocation getAnimationResource(T e) {
      return this.anim;
   }

   public void setCustomAnimations(T e, long id, AnimationState<T> st) {
      String[] bones = e.lookBones();
      if (bones.length != 0) {
         EntityModelData d = (EntityModelData)st.getData(DataTickets.ENTITY_MODEL_DATA);
         if (d != null) {
            float w = e.lookWeight();
            float yaw = Mth.clamp(d.netHeadYaw(), -80.0F, 80.0F) * (float) (Math.PI / 180.0) * w;
            float pitch = Mth.clamp(d.headPitch(), -45.0F, 45.0F) * (float) (Math.PI / 180.0) * w;

            for (int i = 0; i < bones.length; i++) {
               CoreGeoBone b = this.getAnimationProcessor().getBone(bones[i]);
               if (b != null) {
                  b.setRotX(b.getRotX() + pitch);
                  b.setRotY(b.getRotY() + yaw);
               }
            }
         }
      }
   }
}
