package com.krolasyon.wendigo.compat;

import com.krolasyon.wendigo.client.Rig;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.game.Settings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class CreatureModel<T extends CreatureBase> extends GeoModel<T> {
   private final ResourceLocation geo;
   private final ResourceLocation tex;
   private final ResourceLocation anim;
   private final ResourceLocation big;

   public CreatureModel(String kind) {
      this.geo = Compat.rl("geo/" + kind + ".geo.json");
      this.tex = Compat.rl("textures/entity/" + kind + ".png");
      this.big = Compat.rl("textures/entity/" + kind + "_4k.png");
      this.anim = Compat.rl("animations/" + kind + ".animation.json");
   }

   public ResourceLocation getModelResource(T e) {
      return this.geo;
   }

   public ResourceLocation getTextureResource(T e) {
      return Settings.texture4k ? this.big : this.tex;
   }

   public ResourceLocation getAnimationResource(T e) {
      return this.anim;
   }

   public void setCustomAnimations(T e, long id, AnimationState<T> st) {
      EntityModelData d = (EntityModelData)st.getData(DataTickets.ENTITY_MODEL_DATA);
      if (d == null) {
         return;
      }

      if (e instanceof WendigoEntity w) {
         String clip = "";

         for (AnimationController<?> c : w.getAnimatableInstanceCache().getManagerForId(id).getAnimationControllers().values()) {
            if (c.getCurrentAnimation() != null && c.getAnimationState() != AnimationController.State.STOPPED && (clip.isEmpty() || c.getName().equals("action"))) {
               clip = c.getCurrentAnimation().animation().name();
            }
         }

         clip = clip.substring(clip.lastIndexOf('.') + 1);
         Rig.pose(w, n -> (GeoBone)this.getAnimationProcessor().getBone(n), st.getPartialTick(), d.netHeadYaw(), d.headPitch(), clip);
         return;
      }

      float w = e.lookWeight();
      float yaw = Mth.clamp(d.netHeadYaw(), -80.0F, 80.0F) * (float) (Math.PI / 180.0) * w;
      float pitch = Mth.clamp(d.headPitch(), -45.0F, 45.0F) * (float) (Math.PI / 180.0) * w;

      for (String n : e.lookBones()) {
         CoreGeoBone b = this.getAnimationProcessor().getBone(n);
         if (b != null) {
            b.setRotX(b.getRotX() + pitch);
            b.setRotY(b.getRotY() + yaw);
         }
      }
   }
}
