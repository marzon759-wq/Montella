package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.ArenaZones;
import com.krolasyon.beyblade.entity.GroundMarkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Draws a {@link GroundMarkEntity}: the same cracks, craters and scorch marks the stadium floor gets, laid over the
 * terrain (each point of the mark sits on the block below it), with broken stones round a crater in the colour of
 * the ground. Nothing in the world is changed.
 */
public class GroundMarkRenderer extends EntityRenderer<GroundMarkEntity> {
   private static final ResourceLocation SAND = tex("arena_sand");
   private static final ResourceLocation BURN = tex("arena_burn");
   private static final ResourceLocation GLOW = tex("arena_glow");
   private static final ResourceLocation CRATER = tex("arena_crater");
   private static final ResourceLocation CHUNK = tex("arena_chunk");
   private static final ResourceLocation CRACKS = tex("cracks");

   private static ResourceLocation tex(String n) {
      return V.rl("librabeyblade", "textures/fx/" + n + ".png");
   }

   public GroundMarkRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 0.0F;
   }

   @Override
   public ResourceLocation getTextureLocation(GroundMarkEntity e) {
      return CRACKS;
   }

   @Override
   public void render(GroundMarkEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
      float k = e.strength(partial);
      if (k <= 0.0F) {
         return;
      }
      float age = e.tickCount + partial;
      float grow = Mth.clamp(age / 8.0F, 0.0F, 1.0F);
      grow = 1.0F - (1.0F - grow) * (1.0F - grow);
      float r = e.radius() * grow;
      float rot = e.getYRot() * Mth.DEG_TO_RAD;
      Level l = e.level();
      Matrix4f m = pose.last().pose();
      Matrix3f n = pose.last().normal();
      switch (e.markType()) {
         case ArenaZones.CRATER -> disc(buf.getBuffer(RenderType.entityTranslucent(CRATER)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k, light, 0.03F);
         case ArenaZones.BURN -> {
            disc(buf.getBuffer(RenderType.entityTranslucent(BURN)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k * 0.95F, light, 0.025F);
            float pulse = 0.65F + 0.35F * Mth.sin(age * 0.15F + e.getId());
            disc(buf.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k * pulse * Mth.clamp(1.0F - age / 400.0F, 0.0F, 1.0F),
               15728880, 0.035F);
         }
         case ArenaZones.SAND -> disc(buf.getBuffer(RenderType.entityTranslucent(SAND)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k, light, 0.02F);
         default -> disc(buf.getBuffer(RenderType.entityTranslucent(CRACKS)), m, n, e, r, rot, 0.2F, 0.2F, 0.24F, k, light, 0.02F);
      }
      if (e.markType() == ArenaZones.CRATER || e.markType() == ArenaZones.CRACKS && e.radius() >= 1.5F) {
         // broken stones lying round it, the colour of the ground they came out of
         BlockPos below = BlockPos.containing(e.getX(), e.getY() - 0.5, e.getZ());
         BlockState s = l.getBlockState(below);
         // broken grass shows the earth under it
         int col = s.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.PODZOL)
            || s.is(net.minecraft.world.level.block.Blocks.MYCELIUM) ? 0x8A6444 : s.getMapColor(l, below).col;
         float cr = ((col >> 16) & 255) / 255.0F;
         float cg = ((col >> 8) & 255) / 255.0F;
         float cb = (col & 255) / 255.0F;
         VertexConsumer cv = buf.getBuffer(RenderType.entityCutoutNoCull(CHUNK));
         Random rr = new Random(e.getId() * 977L);
         int count = e.markType() == ArenaZones.CRATER ? 14 : 6;
         for (int i = 0; i < count; i++) {
            double a = rr.nextDouble() * Math.PI * 2.0;
            double d = e.radius() * (0.7 + rr.nextDouble() * 0.35);
            double x = Math.cos(a) * d;
            double z = Math.sin(a) * d;
            float size = (0.14F + rr.nextFloat() * 0.24F) * k * grow;
            double y = ground(e, x, z) + size * 0.25;
            Quaternionf q = new Quaternionf().rotateXYZ(rr.nextFloat() * 0.8F, rr.nextFloat() * 6.28F, rr.nextFloat() * 0.8F);
            ArenaFx.box(cv, pose, x, y, z, size, q, cr, cg, cb, light);
         }
      }
   }

   /** Height of the ground below a point of the mark (relative to the mark). */
   private static double ground(GroundMarkEntity e, double x, double z) {
      Level l = e.level();
      double wx = e.getX() + x;
      double wz = e.getZ() + z;
      int by = Mth.floor(e.getY());
      for (int dy = 1; dy >= -2; dy--) {
         BlockPos p = BlockPos.containing(wx, by + dy - 1, wz);
         BlockState s = l.getBlockState(p);
         if (!s.isAir() && s.isSolidRender(l, p)) {
            return p.getY() + 1.0 - e.getY();
         }
      }
      return 0.0;
   }

   private static void disc(VertexConsumer vc, Matrix4f m, Matrix3f n, GroundMarkEntity e, float r, float rot, float cr, float cg, float cb, float a, int light, float lift) {
      if (r < 0.05F) {
         return;
      }
      int G = 10;
      float co = Mth.cos(rot);
      float si = Mth.sin(rot);
      float[][][] p = new float[G + 1][G + 1][];
      for (int i = 0; i <= G; i++) {
         for (int j = 0; j <= G; j++) {
            float u = (float)i / G * 2.0F - 1.0F;
            float v = (float)j / G * 2.0F - 1.0F;
            float x = (u * co - v * si) * r;
            float z = (u * si + v * co) * r;
            float y = (float)ground(e, x, z) + lift;
            p[i][j] = new float[]{x, y, z, (u + 1.0F) * 0.5F, (v + 1.0F) * 0.5F};
         }
      }
      for (int i = 0; i < G; i++) {
         for (int j = 0; j < G; j++) {
            float[][] q = {p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j]};
            for (float[] w : q) {
               VClient.vertex(vc, m, n, w[0], w[1], w[2], cr, cg, cb, a, w[3], w[4], OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
            }
         }
      }
   }
}
