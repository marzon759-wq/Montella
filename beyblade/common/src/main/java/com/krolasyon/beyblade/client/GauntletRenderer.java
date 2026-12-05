package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.item.GauntletItem;
import com.krolasyon.beyblade.item.LibraItem;
import com.krolasyon.beyblade.parts.Loadout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Ryuga's gauntlet: a dark leather bracer with a red band and gold claw plates, and the bey it carries mounted on the
 * back of the wrist, its face outwards. Modelled along +Y (the forearm), the bey on +Z.
 */
public class GauntletRenderer extends BlockEntityWithoutLevelRenderer {
   private static GauntletRenderer instance;
   private static final int LEATHER = 0x2B211C;
   private static final int LEATHER_HI = 0x46362C;
   private static final int RED = 0xB3202C;
   private static final int GOLD = 0xD6AE48;
   private static final int STEEL = 0x8C929C;

   public static GauntletRenderer get() {
      if (instance == null) {
         instance = new GauntletRenderer();
      }
      return instance;
   }

   private GauntletRenderer() {
      super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
   }

   /** Item transform per display, then the gauntlet in its own space (centre at origin, 1 unit = 1 block). */
   private static float place(ItemDisplayContext ctx, PoseStack pose, float time) {
      switch (ctx) {
         case GUI -> {
            pose.mulPose(Axis.XP.rotationDegrees(-25.0F));
            pose.mulPose(Axis.YP.rotationDegrees(-35.0F + 15.0F * Mth.sin(time * 0.03F)));
            pose.mulPose(Axis.ZP.rotationDegrees(-40.0F));
            return 1.05F;
         }
         case GROUND -> {
            return 0.7F;
         }
         case FIXED -> {
            pose.mulPose(Axis.ZP.rotationDegrees(-45.0F));
            return 1.1F;
         }
         case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
            // round the wrist (item +Y is the arm's front, +Z up the arm), the bey on the outer side of the arm
            pose.translate(0.0, -0.125, 0.14);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.YP.rotationDegrees(ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND ? -90.0F : 90.0F));
            return 0.9F;
         }
         case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
            // the forearm reaching into the screen, the bey on top
            boolean left = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            pose.translate(left ? 0.15 : -0.15, 0.0, 0.1);
            pose.mulPose(Axis.XP.rotationDegrees(-75.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(left ? -15.0F : 15.0F));
            return 0.9F;
         }
         default -> {
            return 0.8F;
         }
      }
   }

   @Override
   public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
      Minecraft mc = Minecraft.getInstance();
      float time = (float)(mc.level != null ? mc.level.getGameTime() : 0L) + VClient.partialTick();
      pose.pushPose();
      pose.translate(0.5, 0.5, 0.5);
      float s = place(ctx, pose, time);
      pose.scale(s, s, s);
      VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(BeyMesh.PLAIN));
      Matrix4f m = pose.last().pose();
      Matrix3f n = pose.last().normal();
      // the bracer: a dark leather tube, wider at the elbow end, a red band and a gold rim at the wrist
      tube(vc, m, n, light, overlay, -0.22F, 0.22F, 0.2F, 0.22F, LEATHER, LEATHER_HI);
      tube(vc, m, n, light, overlay, -0.22F, -0.16F, 0.21F, 0.21F, GOLD, GOLD);
      tube(vc, m, n, light, overlay, 0.0F, 0.07F, 0.218F, 0.22F, RED, RED);
      tube(vc, m, n, light, overlay, 0.18F, 0.22F, 0.23F, 0.23F, GOLD, GOLD);
      // gold claw plates along the back of the arm, one over the other like scales
      for (int i = 0; i < 2; i++) {
         float y0 = -0.17F + i * 0.17F;
         box(vc, m, n, light, overlay, -0.09F, y0, 0.2F, 0.09F, y0 + 0.13F, 0.255F, GOLD);
         box(vc, m, n, light, overlay, -0.035F, y0 + 0.09F, 0.25F, 0.035F, y0 + 0.17F, 0.28F, GOLD);
      }
      // the steel cradle the bey sits in
      box(vc, m, n, light, overlay, -0.13F, -0.13F, 0.24F, 0.13F, 0.13F, 0.3F, STEEL);
      // the bey on the back of the wrist, face out
      ItemStack bey = GauntletItem.docked(mc.level, stack);
      if (!bey.isEmpty() && bey.getItem() instanceof LibraItem li) {
         pose.pushPose();
         pose.translate(0.0, 0.0, 0.3);
         pose.mulPose(Axis.XP.rotationDegrees(90.0F));
         float bs = 0.24F;
         pose.scale(bs, bs, bs);
         Loadout parts = Loadout.of(bey);
         BeyMesh mesh = BeyMesh.forLoadout(parts, BeyMesh.of(li.kind()));
         mesh.renderAssembled(pose, buf, light, overlay, parts);
         pose.popPose();
      }
      pose.popPose();
   }

   private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int overlay, float x, float y, float z, int col, float shade, float nx, float ny, float nz) {
      float r = ((col >> 16) & 255) / 255.0F * shade;
      float g = ((col >> 8) & 255) / 255.0F * shade;
      float b = (col & 255) / 255.0F * shade;
      VClient.vertex(vc, m, n, x, y, z, r, g, b, 1.0F, 0.5F, 0.5F, overlay, light, nx, ny, nz);
   }

   /** An octagonal tube along Y with end caps. */
   private static void tube(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int overlay, float y0, float y1, float r0, float r1, int col, int col2) {
      int seg = 12;
      for (int i = 0; i < seg; i++) {
         float a0 = (float)(i * Math.PI * 2.0 / seg);
         float a1 = (float)((i + 1) * Math.PI * 2.0 / seg);
         float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
         float cm = Mth.cos((a0 + a1) * 0.5F), sm = Mth.sin((a0 + a1) * 0.5F);
         float shade = 0.7F + 0.3F * Math.max(0.0F, sm);
         int c = i % 2 == 0 ? col : col2;
         v(vc, m, n, light, overlay, c0 * r0, y0, s0 * r0, c, shade, cm, 0.0F, sm);
         v(vc, m, n, light, overlay, c0 * r1, y1, s0 * r1, c, shade, cm, 0.0F, sm);
         v(vc, m, n, light, overlay, c1 * r1, y1, s1 * r1, c, shade, cm, 0.0F, sm);
         v(vc, m, n, light, overlay, c1 * r0, y0, s1 * r0, c, shade, cm, 0.0F, sm);
         // end rings (open in the middle: the arm goes through)
         float ri = 0.16F;
         v(vc, m, n, light, overlay, c0 * r1, y1, s0 * r1, col, 0.8F, 0.0F, 1.0F, 0.0F);
         v(vc, m, n, light, overlay, c0 * ri, y1, s0 * ri, col, 0.8F, 0.0F, 1.0F, 0.0F);
         v(vc, m, n, light, overlay, c1 * ri, y1, s1 * ri, col, 0.8F, 0.0F, 1.0F, 0.0F);
         v(vc, m, n, light, overlay, c1 * r1, y1, s1 * r1, col, 0.8F, 0.0F, 1.0F, 0.0F);
         v(vc, m, n, light, overlay, c0 * r0, y0, s0 * r0, col, 0.6F, 0.0F, -1.0F, 0.0F);
         v(vc, m, n, light, overlay, c1 * r0, y0, s1 * r0, col, 0.6F, 0.0F, -1.0F, 0.0F);
         v(vc, m, n, light, overlay, c1 * ri, y0, s1 * ri, col, 0.6F, 0.0F, -1.0F, 0.0F);
         v(vc, m, n, light, overlay, c0 * ri, y0, s0 * ri, col, 0.6F, 0.0F, -1.0F, 0.0F);
      }
   }

   private static void box(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int overlay, float x0, float y0, float z0, float x1, float y1, float z1, int col) {
      // +Z (outside)
      v(vc, m, n, light, overlay, x0, y0, z1, col, 1.0F, 0, 0, 1);
      v(vc, m, n, light, overlay, x1, y0, z1, col, 1.0F, 0, 0, 1);
      v(vc, m, n, light, overlay, x1, y1, z1, col, 1.0F, 0, 0, 1);
      v(vc, m, n, light, overlay, x0, y1, z1, col, 1.0F, 0, 0, 1);
      // -Z
      v(vc, m, n, light, overlay, x0, y0, z0, col, 0.5F, 0, 0, -1);
      v(vc, m, n, light, overlay, x0, y1, z0, col, 0.5F, 0, 0, -1);
      v(vc, m, n, light, overlay, x1, y1, z0, col, 0.5F, 0, 0, -1);
      v(vc, m, n, light, overlay, x1, y0, z0, col, 0.5F, 0, 0, -1);
      // +X / -X
      v(vc, m, n, light, overlay, x1, y0, z0, col, 0.75F, 1, 0, 0);
      v(vc, m, n, light, overlay, x1, y1, z0, col, 0.75F, 1, 0, 0);
      v(vc, m, n, light, overlay, x1, y1, z1, col, 0.75F, 1, 0, 0);
      v(vc, m, n, light, overlay, x1, y0, z1, col, 0.75F, 1, 0, 0);
      v(vc, m, n, light, overlay, x0, y0, z0, col, 0.75F, -1, 0, 0);
      v(vc, m, n, light, overlay, x0, y0, z1, col, 0.75F, -1, 0, 0);
      v(vc, m, n, light, overlay, x0, y1, z1, col, 0.75F, -1, 0, 0);
      v(vc, m, n, light, overlay, x0, y1, z0, col, 0.75F, -1, 0, 0);
      // +Y / -Y
      v(vc, m, n, light, overlay, x0, y1, z0, col, 0.9F, 0, 1, 0);
      v(vc, m, n, light, overlay, x0, y1, z1, col, 0.9F, 0, 1, 0);
      v(vc, m, n, light, overlay, x1, y1, z1, col, 0.9F, 0, 1, 0);
      v(vc, m, n, light, overlay, x1, y1, z0, col, 0.9F, 0, 1, 0);
      v(vc, m, n, light, overlay, x0, y0, z0, col, 0.6F, 0, -1, 0);
      v(vc, m, n, light, overlay, x1, y0, z0, col, 0.6F, 0, -1, 0);
      v(vc, m, n, light, overlay, x1, y0, z1, col, 0.6F, 0, -1, 0);
      v(vc, m, n, light, overlay, x0, y0, z1, col, 0.6F, 0, -1, 0);
   }
}
