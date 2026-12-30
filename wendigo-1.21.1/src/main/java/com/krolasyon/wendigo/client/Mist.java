package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/** Breath in cold air. */
final class Mist extends TextureSheetParticle {
   private final float size;

   Mist(ClientLevel l, Vec3 at, Vec3 v, float size, int life) {
      super(l, at.x, at.y, at.z);
      this.setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Compat.rl("block/breath")));
      this.setParticleSpeed(v.x, v.y, v.z);
      this.size = size * 0.3F;
      this.quadSize = this.size * 0.4F;
      this.lifetime = life;
      this.friction = 0.93F;
      this.gravity = -0.004F;
      this.hasPhysics = false;
      this.roll = this.oRoll = l.random.nextFloat() * Mth.TWO_PI;
      this.alpha = 0.0F;
   }

   public void tick() {
      super.tick();
      float t = (float)this.age / this.lifetime;
      this.quadSize = this.size * (0.4F + t * 1.1F);
      this.alpha = Math.min(1.0F, t * 5.0F) * (1.0F - t) * 0.6F;
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.TERRAIN_SHEET;
   }
}
