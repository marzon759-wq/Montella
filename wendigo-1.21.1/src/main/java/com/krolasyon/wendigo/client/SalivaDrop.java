package com.krolasyon.wendigo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public final class SalivaDrop extends TextureSheetParticle {
   private static final ResourceLocation PEARL = ResourceLocation.fromNamespaceAndPath("minecraft", "block/white_concrete");

   private SalivaDrop(ClientLevel world, double x, double y, double z, int segment, double dx, double dz) {
      super(world, x, y + 0.022 * (double)segment, z);
      this.setSprite((TextureAtlasSprite)Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(PEARL));
      this.setColor(0.86F + (float)segment * 0.05F, 0.84F, 0.74F + (float)segment * 0.045F);
      this.setAlpha(0.82F - 0.12F * (float)segment);
      this.setSize(0.036F, 0.04F);
      this.quadSize = 0.028F - 0.007F * (float)segment;
      this.gravity = 0.71F;
      this.friction = 0.986F;
      this.lifetime = 24;
      this.hasPhysics = true;
      this.setParticleSpeed(dx, -0.053 + 0.013 * (double)segment, dz);
   }

   public static void release(double x, double y, double z) {
      Minecraft game = Minecraft.getInstance();
      if (game.level != null && game.player != null && !(game.player.distanceToSqr(x, y, z) > 1024.0)) {
         ParticleStatus detail = (ParticleStatus)game.options.particles().get();
         if (detail != ParticleStatus.MINIMAL) {
            double dx = game.level.random.nextGaussian() * 0.007;
            double dz = game.level.random.nextGaussian() * 0.007;

            for (int i = 0; i < (detail == ParticleStatus.ALL ? 3 : 1); i++) {
               game.particleEngine.add(new SalivaDrop(game.level, x, y, z, i, dx, dz));
            }
         }
      }
   }

   public void tick() {
      super.tick();
      if (this.onGround) {
         this.remove();
      }
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.TERRAIN_SHEET;
   }
}
