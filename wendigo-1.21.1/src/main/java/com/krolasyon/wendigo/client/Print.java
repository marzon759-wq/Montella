package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What it leaves in snow, sand and soft ground: only on this client, a flat mark that fades. */
final class Print extends TextureSheetParticle {
   private static final int MOST = 140;
   private static int alive;
   private final float turn;
   private final float strength;
   private final BlockPos under;
   private final BlockState ground;

   private Print(ClientLevel l, Vec3 at, float yaw, boolean hand, float blood, float strength, BlockPos under) {
      super(l, at.x, at.y, at.z);
      this.setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Compat.rl(hand ? "block/print_hand" : "block/print_hoof")));
      this.turn = -yaw * Mth.DEG_TO_RAD;
      this.strength = strength;
      this.under = under;
      this.ground = l.getBlockState(under);
      this.quadSize = hand ? 0.36F : 0.25F;
      this.lifetime = 1300;
      this.hasPhysics = false;
      this.gravity = 0.0F;
      if (blood > 0.0F) {
         this.setColor(1.0F + blood * 2.6F, 0.35F, 0.3F);
      }

      this.alpha = strength;
      alive++;
   }

   /** nothing where the ground is too hard to keep a mark */
   static void leave(ClientLevel l, Vec3 at, float yaw, boolean hand, float blood) {
      if (alive >= MOST) {
         return;
      }

      BlockPos in = BlockPos.containing(at.x, at.y + 0.06, at.z);
      BlockState s = l.getBlockState(in);
      double y;
      BlockPos under;
      float k;
      if (s.is(Blocks.SNOW)) {
         // on the surface one sees, not on the one it stands on
         y = in.getY() + s.getValue(SnowLayerBlock.LAYERS) * 0.125;
         under = in;
         k = 0.95F;
      } else {
         under = BlockPos.containing(at.x, at.y - 0.3, at.z);
         s = l.getBlockState(under);
         k = s.is(BlockTags.SNOW) ? 0.9F : (s.is(BlockTags.SAND) || s.is(Blocks.MUD) || s.is(Blocks.GRAVEL) ? 0.62F : (s.is(BlockTags.DIRT) ? 0.42F : 0.0F));
         if (blood > 0.0F && s.isSolidRender(l, under)) {
            k = Math.max(k, 0.5F + blood * 0.4F);
         }

         if (k <= 0.0F || !s.isSolidRender(l, under)) {
            return;
         }

         y = under.getY() + 1.0;
      }

      if (Math.abs(y - at.y) < 0.4) {
         Minecraft.getInstance().particleEngine.add(new Print(l, new Vec3(at.x, y + 0.008 + (alive % 7) * 0.0007, at.z), yaw, hand, blood, k, under));
      }
   }

   static void forget() {
      alive = 0;
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (++this.age >= this.lifetime || this.age % 20 == 0 && this.level.getBlockState(this.under) != this.ground) {
         this.remove();
      }

      // falling snow and rain fill it sooner
      if (this.level.isRaining() && this.age % 3 == 0) {
         this.age += 2;
      }

      this.alpha = this.strength * Mth.clamp((float)(this.lifetime - this.age) / 400.0F, 0.0F, 1.0F);
   }

   public void remove() {
      if (!this.removed) {
         alive = Math.max(0, alive - 1);
      }

      super.remove();
   }

   public void render(VertexConsumer vc, Camera cam, float pt) {
      Vec3 c = cam.getPosition();
      float px = (float)(this.x - c.x), py = (float)(this.y - c.y), pz = (float)(this.z - c.z);
      if (px * px + pz * pz > 1600.0F) {
         return;
      }

      float sin = Mth.sin(this.turn) * this.quadSize, cos = Mth.cos(this.turn) * this.quadSize;
      int light = this.getLightColor(pt);
      // facing up; v runs from the toes back
      this.corner(vc, px, py, pz, -1, -1, sin, cos, this.getU0(), this.getV1(), light);
      this.corner(vc, px, py, pz, 1, -1, sin, cos, this.getU1(), this.getV1(), light);
      this.corner(vc, px, py, pz, 1, 1, sin, cos, this.getU1(), this.getV0(), light);
      this.corner(vc, px, py, pz, -1, 1, sin, cos, this.getU0(), this.getV0(), light);
   }

   private void corner(VertexConsumer vc, float px, float py, float pz, int side, int ahead, float sin, float cos, float u, float v, int light) {
      // forward of yaw is (sin turn, cos turn)
      float dx = sin * ahead - cos * side, dz = cos * ahead + sin * side;
      vc.addVertex(px + dx, py, pz + dz).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.TERRAIN_SHEET;
   }

   public boolean shouldCull() {
      return false;
   }
}
