package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.CorpseEntity;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A body on the snow: the creature (or the person, in their own skin) it was, on its side, gone red, with pieces of
 * it missing as it is eaten, and around it the scraps: torn meat, then bones. At the end only the bones are left.
 */
public class CorpseRenderer extends EntityRenderer<CorpseEntity> {
    /** a stand-in of each body, made once: the game's own model of that creature draws it */
    private static final Map<Integer, Entity> PROXY = new HashMap<>();
    /** the stand-in being drawn now, and how much of it is gone (for the limbs) */
    static LivingEntity current;
    static float currentEaten;
    private static boolean warned;

    public CorpseRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.5f;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(CorpseEntity e) { return TextureAtlas.LOCATION_BLOCKS; }

    @Override
    public void render(CorpseEntity c, float yaw, float pt, PoseStack pose, MultiBufferSource buf, int light) {
        if (c.getHang() > 0) { renderHung(c, pt, pose, buf, light); super.render(c, yaw, pt, pose, buf, light); return; }
        float eaten = c.getEaten();
        // lie on the snow, not in it: a thin layer of snow has no floor to stand on
        pose.pushPose();
        pose.translate(0, lift(c), 0);
        if (eaten < 1f) {
            Entity px = proxy(c);
            if (px instanceof LivingEntity le) {
                le.deathTime = 19;                       // on its side, and red
                le.hurtTime = 0;
                le.yBodyRot = le.yBodyRotO = c.getYRot();
                le.yHeadRot = le.yHeadRotO = c.getYRot() + 25;
                le.setYRot(c.getYRot());
                le.setXRot(30);
                pose.pushPose();
                if (!(le instanceof net.minecraft.world.entity.player.Player)) pose.scale(1f, 1f - 0.45f * eaten, 1f);
                current = le;
                currentEaten = eaten;
                try {
                    Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(le).render(le, c.getYRot(), pt, pose, buf, light);
                } catch (Exception ex) {
                    if (!warned) { warned = true; com.krolasyon.wendigo.WendigoMod.LOG.warn("corpse of {} could not be drawn", c.getKind(), ex); }
                } finally {
                    current = null;
                }
                pose.popPose();
            }
        }
        // the scraps round it
        RandomSource r = RandomSource.create(c.getUUID().getLeastSignificantBits());
        int meat = 1 + (int) (eaten * 4), bones = (int) (eaten * 4) + (eaten >= 1f ? 3 : 0);
        var items = Minecraft.getInstance().getItemRenderer();
        for (int i = 0; i < meat + bones; i++) {
            boolean bone = i >= meat;
            if (!bone && eaten >= 1f && i > 0) continue;
            ItemStack st = new ItemStack(bone ? Items.BONE : (i % 3 == 2 ? Items.ROTTEN_FLESH : Items.BEEF));
            pose.pushPose();
            pose.translate(r.nextGaussian() * 0.7, 0.04 + i * 0.002, r.nextGaussian() * 0.7);
            pose.mulPose(Axis.YP.rotationDegrees(r.nextFloat() * 360));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            float s = bone ? 0.75f + r.nextFloat() * 0.3f : 0.7f + r.nextFloat() * 0.2f;
            pose.scale(s, s, s);
            items.renderStatic(st, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, c.level(), i);
            pose.popPose();
        }
        pose.popPose();
        super.render(c, yaw, pt, pose, buf, light);
    }

    /**
     * Hung head down from a branch by a strip of gut, turning a little in the wind; opened, red. The stand-in is drawn
     * hurt (red) but upright, and turned over so the hind end is up at the gut and the head hangs down.
     */
    void renderHung(CorpseEntity c, float pt, PoseStack pose, MultiBufferSource buf, int light) {
        int len = c.getHang();
        float t = c.tickCount + pt;
        long seed = c.getUUID().getLeastSignificantBits();
        float sway = (float) Math.sin(t * 0.045 + (seed & 31)) * 4f;
        float turn = (float) Math.sin(t * 0.021 + (seed & 15)) * 14f;
        pose.pushPose();
        // swing from the branch
        pose.translate(0, len, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(sway));
        pose.mulPose(Axis.XP.rotationDegrees(sway * 0.5f));
        pose.translate(0, -len, 0);
        // the gut
        var blocks = Minecraft.getInstance().getBlockRenderer();
        var gut = com.krolasyon.wendigo.registry.ModBlocks.SINEW.get().defaultBlockState();
        for (int i = 0; i < len; i++) {
            pose.pushPose();
            pose.translate(-0.5, i, -0.5);
            blocks.renderSingleBlock(gut, pose, buf, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        Entity px = proxy(c);
        if (px instanceof LivingEntity le && c.getEaten() < 1f) {
            le.deathTime = 0;
            le.hurtTime = 10;                    // red
            le.yBodyRot = le.yBodyRotO = 0;
            le.yHeadRot = le.yHeadRotO = 0;
            le.setYRot(0);
            le.setXRot(0);
            float h = le.getBbHeight(), w = le.getBbWidth();
            pose.mulPose(Axis.YP.rotationDegrees(c.getYRot() + turn));
            // the body runs nose to tail along z: stood on its nose, the tail end is about half its length up
            float half = Math.max(w * 0.85f, h * 0.55f);
            pose.translate(0, -half - 0.05f, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.translate(0, -h * 0.5f, 0);
            current = le;
            currentEaten = c.getEaten();
            try {
                Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(le).render(le, 0, pt, pose, buf, light);
            } catch (Exception ex) {
                if (!warned) { warned = true; com.krolasyon.wendigo.WendigoMod.LOG.warn("corpse of {} could not be drawn", c.getKind(), ex); }
            } finally {
                current = null;
                le.hurtTime = 0;
            }
        }
        pose.popPose();
    }

    static double lift(CorpseEntity c) {
        var st = c.level().getBlockState(c.blockPosition());
        if (st.is(net.minecraft.world.level.block.Blocks.SNOW)) return st.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) * 0.125 - Math.max(0, c.getY() - c.getBlockY());
        if (st.getBlock() instanceof com.krolasyon.wendigo.block.BloodBlock) return st.getShape(c.level(), c.blockPosition()).max(net.minecraft.core.Direction.Axis.Y) - Math.max(0, c.getY() - c.getBlockY());
        return 0;
    }

    static Entity proxy(CorpseEntity c) {
        if (PROXY.size() > 96) PROXY.clear();
        Entity e = PROXY.get(c.getId());
        if (e != null) return e;
        if (!(c.level() instanceof ClientLevel l)) return null;
        try {
            if (c.isPerson()) {
                UUID id = c.ownerId();
                e = new RemotePlayer(l, new GameProfile(id == null ? UUID.randomUUID() : id, c.ownerName()));
            } else {
                e = EntityType.byString(c.getKind()).map(t -> t.create(l)).orElse(null);
            }
        } catch (Exception ex) {
            e = null;
        }
        if (e == null) return null;
        // far out of the world, so nothing (a name tag) is drawn for it by distance
        e.setPos(c.getX(), -10000, c.getZ());
        PROXY.put(c.getId(), e);
        return e;
    }

    /** pieces gone: an arm, a leg, the other leg, the other arm, the head */
    public static void before(LivingEntity e, EntityModel<?> m) {
        if (e != current || !(m instanceof HumanoidModel<?> h)) return;
        float k = currentEaten;
        h.leftArm.visible = k < 0.2f;
        h.rightLeg.visible = k < 0.4f;
        h.leftLeg.visible = k < 0.6f;
        h.rightArm.visible = k < 0.78f;
        h.head.visible = k < 0.92f;
        h.hat.visible = h.head.visible;
        if (m instanceof PlayerModel<?> pm) {
            pm.leftSleeve.visible = h.leftArm.visible;
            pm.rightSleeve.visible = h.rightArm.visible;
            pm.leftPants.visible = h.leftLeg.visible;
            pm.rightPants.visible = h.rightLeg.visible;
        }
    }

    public static void after(LivingEntity e, EntityModel<?> m) {
        if (e != current || !(m instanceof HumanoidModel<?> h)) return;
        h.leftArm.visible = h.rightArm.visible = h.leftLeg.visible = h.rightLeg.visible = h.head.visible = h.hat.visible = true;
        if (m instanceof PlayerModel<?> pm) pm.leftSleeve.visible = pm.rightSleeve.visible = pm.leftPants.visible = pm.rightPants.visible = true;
    }
}
