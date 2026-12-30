package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.block.BloodBlock;
import com.krolasyon.wendigo.entity.CorpseEntity;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CorpseRenderer extends EntityRenderer<CorpseEntity> {
   private final LinkedHashMap<UUID, CorpseRenderer.Cached> bodies = new LinkedHashMap<>(32, 0.75F, true);
   private static LivingEntity current;
   private static float currentEaten;
   private static CorpseRenderer.Visibility mask;
   private static boolean warned;

   public CorpseRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 0.35F;
   }

   public ResourceLocation getTextureLocation(CorpseEntity e) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   public void render(CorpseEntity c, float yaw, float pt, PoseStack pose, MultiBufferSource buf, int light) {
      float eaten = c.getEaten();
      pose.pushPose();

      try {
         pose.translate(0.0, lift(c), 0.0);
         pose.mulPose(Axis.YP.rotationDegrees(180.0F - c.getYRot()));
         if (eaten < 1.0F) {
            LivingEntity body = this.proxy(c);
            if (body != null) {
               drawBody(c, body, eaten, pose, buf, light);
            }
         } else {
            this.bodies.remove(c.getUUID());
         }

         drawRemains(c, eaten, pose, buf, light);
      } finally {
         pose.popPose();
      }

      super.render(c, yaw, pt, pose, buf, light);
   }

   private static void drawBody(CorpseEntity c, LivingEntity body, float eaten, PoseStack base, MultiBufferSource buf, int light) {
      body.deathTime = body.hurtTime = 0;
      body.yBodyRot = body.yBodyRotO = 180.0F;
      body.yHeadRot = body.yHeadRotO = 192.0F;
      body.setYRot(180.0F);
      body.setXRot(17.0F);
      body.xRotO = 17.0F;
      float lift = Mth.clamp(body.getBbWidth() * 0.376F, 0.095F, 0.4F);
      if (body instanceof RemotePlayer) {
         lift = 0.27F;
      }

      float flatten = 1.0F - 0.37F * eaten;
      PoseStack pose = new PoseStack();
      pose.last().pose().set(base.last().pose());
      pose.last().normal().set(base.last().normal());
      pose.translate(body.getBbHeight() * 0.48F, lift * flatten + 0.012F, 0.0F);
      pose.scale(1.0F, flatten, 1.0F);
      pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
      pose.mulPose(Axis.YP.rotationDegrees((c.getUUID().getLeastSignificantBits() & 1L) == 0L ? 5.0F : -5.0F));
      LivingEntity old = current;
      float oldEaten = currentEaten;
      CorpseRenderer.Visibility oldMask = mask;
      current = body;
      currentEaten = eaten;
      mask = null;
      CorpseRenderer.Visibility shared = null;

      try {
         EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
         if (renderer instanceof LivingEntityRenderer<?, ?> living && living.getModel() instanceof HumanoidModel<?> humanoid) {
            shared = new CorpseRenderer.Visibility(humanoid);
         }

         renderer.render(body, 180.0F, 0.0F, pose, buf, light);
      } catch (Exception var20) {
         if (!warned) {
            warned = true;
            WendigoMod.LOG.warn("Could not render remains of {}", c.getKind(), var20);
         }
      } finally {
         if (mask != null) {
            mask.restore();
         }

         if (shared != null) {
            shared.restore();
         }

         current = old;
         currentEaten = oldEaten;
         mask = oldMask;
      }
   }

   static Item scrap(String kind, float eaten) {
      if (!(eaten < 0.1F) && !(eaten >= 0.85F)) {
         return switch (kind) {
            case "minecraft:cow", "minecraft:mooshroom" -> Items.BEEF;
            case "minecraft:pig", "minecraft:hoglin" -> Items.PORKCHOP;
            case "minecraft:sheep" -> Items.MUTTON;
            case "minecraft:chicken" -> Items.CHICKEN;
            case "minecraft:rabbit" -> Items.RABBIT;
            default -> null;
         };
      } else {
         return null;
      }
   }

   private static void drawRemains(CorpseEntity c, float eaten, PoseStack pose, MultiBufferSource buf, int light) {
      Item meat = scrap(c.getKind(), eaten);
      int boneCount = eaten >= 1.0F ? 8 : Math.min(5, (int)(eaten * 6.0F));
      if (boneCount != 0 || meat != null) {
         int seed = c.getUUID().hashCode();
         float side = (seed & 1) == 0 ? 1.0F : -1.0F;
         String kindName = c.getKind();

         float size = switch (kindName) {
            case "minecraft:rabbit", "minecraft:chicken" -> 0.51F;
            case "minecraft:fox", "minecraft:wolf" -> 0.76F;
            default -> 1.0F;
         };
         ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
         if (meat != null) {
            scatter(
               renderer,
               new ItemStack(meat),
               c,
               pose,
               buf,
               light,
               seed,
               0.03F * size,
               side * 0.46F * size,
               0.034F,
               (float)seed % 70.0F,
               (0.44F - 0.2F * eaten) * size
            );
         }

         if (boneCount != 0) {
            ItemStack bone = new ItemStack(Items.BONE);

            for (int i = 0; i < boneCount; i++) {
               float across = (i & 1) == 0 ? side : -side;

               float x = switch (i / 2) {
                  case 0 -> 0.51F;
                  case 1 -> -0.44F;
                  case 2 -> across * 0.22F;
                  default -> -0.1F;
               };

               float z = switch (i / 2) {
                  case 0, 1 -> across * 0.325F;
                  case 2 -> 0.028F;
                  default -> across * 0.161F;
               };

               float angle = switch (i / 2) {
                  case 0 -> 45.0F + across * 39.0F;
                  case 1 -> 45.0F - across * 34.0F;
                  case 2 -> 45.0F;
                  default -> 135.0F + across * 15.0F;
               };
               float jitter = ((float)(Integer.rotateLeft(seed, i * 4) & 15) - 7.5F) / 7.5F;
               float length = i < 4 ? 0.49F : (i < 6 ? 0.54F : 0.32F);
               scatter(
                  renderer,
                  bone,
                  c,
                  pose,
                  buf,
                  light,
                  seed + i,
                  (x + jitter * 0.057F) * size,
                  (z + jitter * 0.038F) * size,
                  0.022F + (float)i * 0.002F,
                  angle + jitter * 8.0F,
                  length * size
               );
            }
         }
      }
   }

   private static void scatter(
      ItemRenderer items,
      ItemStack piece,
      CorpseEntity c,
      PoseStack pose,
      MultiBufferSource buf,
      int light,
      int seed,
      float x,
      float z,
      float y,
      float angle,
      float size
   ) {
      pose.pushPose();

      try {
         pose.translate(x, y, z);
         pose.mulPose(Axis.YP.rotationDegrees(angle));
         pose.mulPose(Axis.XP.rotationDegrees(90.0F));
         pose.scale(size, size, size);
         items.renderStatic(piece, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, c.level(), seed);
      } finally {
         pose.popPose();
      }
   }

   static double lift(CorpseEntity c) {
      BlockState st = c.level().getBlockState(c.blockPosition());
      double offset = Math.max(0.0, c.getY() - (double)c.getBlockY());
      if (st.is(Blocks.SNOW)) {
         return Math.max(0.0, (double)((Integer)st.getValue(SnowLayerBlock.LAYERS)).intValue() * 0.125 - offset);
      } else {
         if (st.getBlock() instanceof BloodBlock) {
            VoxelShape shape = st.getShape(c.level(), c.blockPosition());
            if (!shape.isEmpty()) {
               return Math.max(0.0, shape.max(net.minecraft.core.Direction.Axis.Y) - offset);
            }
         }

         return 0.0;
      }
   }

   private LivingEntity proxy(CorpseEntity c) {
      if (c.level() instanceof ClientLevel level && !c.getKind().isBlank()) {
         UUID key = c.getUUID();
         CorpseRenderer.Cached cached = this.bodies.get(key);
         if (cached != null && cached.kind.equals(c.getKind()) && cached.owner.equals(c.getOwner())) {
            LivingEntity body = cached.ref.get();
            if (body != null && body.level() == level) {
               return body;
            }
         }

         this.bodies.remove(key);

         try {
            Entity e;
            if (c.isPerson()) {
               UUID id = c.ownerId();
               e = new RemotePlayer(level, new GameProfile(id == null ? key : id, c.ownerName()));
            } else {
               e = EntityType.byString(c.getKind()).map(t -> t.create(level)).orElse(null);
            }

            if (e instanceof LivingEntity body) {
               body.setPos(c.getX(), -10000.0, c.getZ());
               if (this.bodies.size() >= 64) {
                  this.bodies.remove(this.bodies.keySet().iterator().next());
               }

               this.bodies.put(key, new CorpseRenderer.Cached(c.getKind(), c.getOwner(), new WeakReference<>(body)));
               return body;
            }

            return null;
         } catch (Exception var7) {
            return null;
         }
      }

      return null;
   }

   public static void before(LivingEntity entity, EntityModel<?> model) {
      if (entity == current && entity != null && model instanceof HumanoidModel<?> h && mask == null) {
         mask = new CorpseRenderer.Visibility(h);
         float k = currentEaten;
         h.leftArm.visible &= k < 0.2F;
         h.rightLeg.visible &= k < 0.4F;
         h.leftLeg.visible &= k < 0.6F;
         h.rightArm.visible &= k < 0.78F;
         h.head.visible &= k < 0.92F;
         h.hat.visible = h.hat.visible & h.head.visible;
         if (model instanceof PlayerModel<?> p) {
            p.leftSleeve.visible = p.leftSleeve.visible & h.leftArm.visible;
            p.rightSleeve.visible = p.rightSleeve.visible & h.rightArm.visible;
            p.leftPants.visible = p.leftPants.visible & h.leftLeg.visible;
            p.rightPants.visible = p.rightPants.visible & h.rightLeg.visible;
         }

         return;
      }
   }

   public static void after(LivingEntity entity, EntityModel<?> model) {
      if (entity == current && mask != null) {
         mask.restore();
         mask = null;
      }
   }

   private static record Cached(String kind, String owner, WeakReference<LivingEntity> ref) {
   }

   static final class Visibility {
      private final ModelPart[] parts;
      private int visible;

      Visibility(HumanoidModel<?> h) {
         this.parts = h instanceof PlayerModel<?> p
            ? new ModelPart[]{
               h.leftArm,
               h.rightArm,
               h.leftLeg,
               h.rightLeg,
               h.head,
               h.hat,
               h.body,
               p.leftSleeve,
               p.rightSleeve,
               p.leftPants,
               p.rightPants,
               p.jacket
            }
            : new ModelPart[]{h.leftArm, h.rightArm, h.leftLeg, h.rightLeg, h.head, h.hat, h.body};

         for (int i = 0; i < this.parts.length; i++) {
            if (this.parts[i].visible) {
               this.visible |= 1 << i;
            }
         }
      }

      void restore() {
         for (int i = 0; i < this.parts.length; i++) {
            this.parts[i].visible = (this.visible & 1 << i) != 0;
         }
      }
   }
}
