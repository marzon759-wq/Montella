package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.rev.denji.LuffyView.Backup;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

final class Hands {
   static float ease(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   static float peak(float var0, float var1) {
      return ease((var0 - var1 + 3.7F) * 0.27F) * ease((var1 + 4.8F - var0) * 0.262F);
   }

   static void hands(Rig var0, PoseStack var1, MultiBufferSource var2, int var3, float var4, String var5, float var6, float var7) {
      var0.time = var7;
      if (Wang.armed(var0.style)) {
         IchigoHands.hands(
            var0,
            var0.renderer,
            var0.mesh,
            var0.weaponSkin,
            var1,
            var2,
            var3,
            var4,
            var5.equals("shift") ? "shift_12" : (var5.equals("grip") ? "lunge" : var5),
            var6,
            var7,
            14
         );
      } else {
         BakedGeoModel var8 = var0.renderer.getGeoModel().getBakedModel(var0.mesh);
         RenderType var9 = RenderType.entityCutoutNoCull(var0.weaponSkin);

         for (int var13 : new int[]{-1, 1}) {
            GeoBone var14 = (GeoBone)var8.getBone(var13 > 0 ? "rightForearm" : "leftForearm").orElse(null);
            if (var14 != null) {
               Backup var15 = new Backup(var14);
               boolean var16 = var13 == 1;
               float var17 = 0.0F;
               float var18 = 0.0F;
               switch (var5) {
                  case "shift":
                     var18 = ease(var6 * 0.16F) * ease((34.0F - var6) * 0.12F);
                     break;
                  case "parry":
                  case "guard":
                     var18 = ease(var6 * 0.56F);
                     break;
                  case "ultimate":
                     var17 = Math.max(peak(var6, 13.0F), Math.max(peak(var6, 20.0F), peak(var6, 28.0F)));
                     break;
                  case "burst":
                     var17 = Math.max(peak(var6, 6.0F), Math.max(peak(var6, 12.0F), peak(var6, 18.0F)));
                     break;
                  case "flurry":
                     for (int var27 = var16 ? 4 : 7; var27 <= 19; var27 += 6) {
                        var17 = Math.max(var17, peak(var6, (float)var27));
                     }
                     break;
                  case "execution":
                     int[] var21 = Sung.BEATS[Wang.idx(var0.style)];

                     for (int var29 = 0; var29 < var21.length; var29++) {
                        if (var29 % 2 == 0 == var16 || var29 == var21.length - 1) {
                           var17 = Math.max(var17, peak(var6, (float)var21[var29]));
                        }
                     }
                     break;
                  case "grip":
                     var17 = peak(var6, var16 ? 11.0F : 6.0F);
                     break;
                  case "cross":
                     var17 = peak(var6, var16 ? 7.0F : 13.0F);
                     break;
                  case "signature":
                     var17 = var16 ? peak(var6, 11.0F) : 0.0F;
                     var18 = var16 ? 0.0F : 0.48F * peak(var6, 9.0F);
                     break;
                  case "wave":
                     var17 = peak(var6, 9.0F);
                     break;
                  case "smash":
                     var17 = peak(var6, 13.0F);
                     break;
                  case "slash2":
                     var17 = var16 ? 0.0F : peak(var6, 4.0F);
                     break;
                  case "slash4":
                     var17 = var16 ? 0.0F : peak(var6, 5.0F);
                     break;
                  case "slash1":
                  case "lunge":
                  case "slash3":
                  case "slash5":
                  case "counter":
                     float var10000;
                     if (var16) {
                        var10000 = peak(var6, switch (var5) {
                           case "slash1" -> 4.0F;
                           case "slash5" -> 9.0F;
                           case "lunge" -> 6.0F;
                           default -> 7.0F;
                        });
                     } else {
                        var10000 = 0.0F;
                     }

                     var17 = var10000;
               }

               float var19 = 0.009F * (float)Math.sin((double)var7 * 0.098 + (double)var13);
               float var26 = !var5.startsWith("dodge") && !var5.equals("dash") ? 0.0F : 0.14F;
               Vector3f var28 = new Vector3f(
                  (float)var13 * (0.305F - 0.201F * var17 - 0.145F * var18),
                  -0.305F + var19 + 0.224F * var17 + 0.173F * var18 - var26,
                  -0.55F - 0.27F * var17 + 0.052F * var18
               );
               Vector3f var30 = new Vector3f((float)(-var13) * (0.146F + 0.039F * var17), 0.197F - 0.068F * var17 + 0.134F * var18, -0.265F - 0.09F * var17)
                  .normalize();
               var1.pushPose();

               try {
                  var14.updatePosition(0.0F, 0.0F, 0.0F);
                  var14.updateRotation(0.0F, 0.0F, 0.0F);
                  var14.updateScale(1.0F, 1.0F, 1.0F);
                  var1.translate(var28.x, var28.y, var28.z);
                  var1.mulPose(new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, var30.x, var30.y, var30.z));
                  var1.scale(0.95F, 0.95F, 0.95F);
                  var1.translate(-var14.getPivotX() / 16.0F, (4.79F - var14.getPivotY()) / 16.0F, -var14.getPivotZ() / 16.0F);
                  var0.renderer
                     .renderRecursively(var1, var0, var14, var9, var2, var2.getBuffer(var9), true, var4, var3, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
               } finally {
                  var1.popPose();
                  var15.reset();
               }
            }
         }
      }
   }
}
