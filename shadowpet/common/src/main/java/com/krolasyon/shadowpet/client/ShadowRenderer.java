package com.krolasyon.shadowpet.client;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.compat.ClientCompat;
import com.krolasyon.shadowpet.compat.Compat;
import com.krolasyon.shadowpet.entity.Anim;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the shadow: a dark, slightly see-through silhouette in its owner's shape, lit evenly so it reads as a shadow
 * in sunlight and as a deeper, bluish shape in the dark. Glowing eyes, markings, aura and shards are the layer's job.
 */
public class ShadowRenderer extends MobRenderer<ShadowEntity, ShadowModel> {
    public static final ResourceLocation BODY = Compat.rl("textures/entity/shadow_body.png");
    private final ShadowModel wide, slim;

    public ShadowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ShadowModel(ctx.bakeLayer(ModelLayers.PLAYER), false), 0f);
        this.wide = this.model;
        this.slim = new ShadowModel(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new ShadowGlowLayer(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR))));
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowEntity e) { return BODY; }

    @Override
    protected RenderType getRenderType(ShadowEntity e, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(BODY);
    }

    @Override protected int getBlockLightLevel(ShadowEntity e, BlockPos p) { return 15; }
    @Override protected int getSkyLightLevel(ShadowEntity e, BlockPos p) { return 15; }

    /** how high above (or below) the ground the body is for the current poses */
    static float lift(ShadowEntity e, float pt) {
        return liftOf(e.clientAnim(), e.animTime(pt), e.animWeight(pt)) + liftOf(e.clientPrevAnim(), e.prevTime(), e.prevWeight(pt));
    }

    private static float liftOf(Anim a, float t, float w) {
        if (w <= 0.001f) return 0f;
        return w * switch (a) {
            case SIT -> -0.62f;
            case MOURN -> -0.3f;
            case HOP -> Math.abs(Mth.sin((float) Math.PI * (t % 15f) / 15f)) * 0.45f;
            case LEVITATE -> 0.45f + Mth.sin(t * 0.1f) * 0.06f;
            case EVOLVE -> Mth.sin((float) Math.PI * Mth.clamp(t / 100f, 0f, 1f)) * 0.9f;
            case FLAT -> 0.02f;
            default -> 0f;
        };
    }

    @Override
    public void render(ShadowEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (e.isInvisible()) return;
        this.model = ClientCompat.slimSkin(e.ownerId()) ? slim : wide;
        boolean dark = e.flag(ShadowEntity.F_DARK);
        float alpha = ShadowConfig.OPACITY.get().floatValue();
        if (ShadowConfig.HIDE_FIRST_PERSON_CLOSE.get()) {
            var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
            double d = cam.getPosition().distanceTo(e.getPosition(pt).add(0, 1.0, 0));
            if (d < 1.6) alpha *= (float) Math.max(0.15, (d - 0.4) / 1.2);
        }
        if (dark) model.tr = 0.16f; else model.tr = 0.045f;
        model.tg = dark ? 0.14f : 0.04f;
        model.tb = dark ? 0.24f : 0.065f;
        model.ta = alpha;
        ps.pushPose();
        ps.translate(0, lift(e, pt), 0);
        super.render(e, yaw, pt, ps, buf, light);
        // Ancient shadows can stand in two places at once, for a moment
        float sw = e.clientAnim() == Anim.SPLIT ? e.animWeight(pt) : 0f;
        if (sw > 0.01f) {
            float t = e.animTime(pt);
            float off = Mth.sin((float) Math.PI * Mth.clamp(t / 60f, 0, 1)) * 0.75f * sw;
            float by = (float) Math.toRadians(Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot));
            float rx = Mth.cos(by), rz = Mth.sin(by);
            model.ta = alpha * 0.35f * sw;
            for (int side = -1; side <= 1; side += 2) {
                ps.pushPose();
                ps.translate(rx * off * side, 0, rz * off * side);
                super.render(e, yaw, pt, ps, buf, light);
                ps.popPose();
            }
            model.ta = alpha;
        }
        ps.popPose();
    }

    @Override
    protected void scale(ShadowEntity e, PoseStack ps, float pt) {
        ps.scale(0.9375f, 0.9375f, 0.9375f);
        float sq = squash(e.clientAnim(), e.animTime(pt), e.animWeight(pt)) * squash2(e, pt);
        if (sq < 0.999f) {
            float spread = 1f + (1f - sq) * 0.6f;
            ps.scale(spread, sq, spread);
        }
        float flat = flatWeight(e, pt);
        if (flat > 0.001f) {
            ps.mulPose(Axis.XP.rotationDegrees(-90f * flat));
            ps.scale(1f, 1f, 1f - 0.7f * flat);
        }
        if (e.clientAnim() == Anim.EVOLVE) {
            float t = e.animTime(pt);
            float spin = t < 80 ? t * t * 0.09f : 576f + (t - 80) * 5f;
            ps.mulPose(Axis.YP.rotationDegrees(spin * e.animWeight(pt)));
        }
    }

    private static float flatWeight(ShadowEntity e, float pt) {
        float w = 0f;
        if (e.clientAnim() == Anim.FLAT) w += e.animWeight(pt);
        if (e.clientPrevAnim() == Anim.FLAT) w += e.prevWeight(pt);
        return Math.min(1f, w);
    }

    /** sinking into the ground and rising out of it */
    private static float squash(Anim a, float t, float w) {
        return switch (a) {
            case SINK -> 1f - 0.95f * smooth(t / 20f);
            case RISE -> 0.05f + 0.95f * smooth(t / 20f);
            case SUNK -> 1f - 0.95f * Math.min(1f, w * 2);
            default -> 1f;
        };
    }

    private static float squash2(ShadowEntity e, float pt) {
        float w = e.prevWeight(pt);
        if (w <= 0f) return 1f;
        Anim p = e.clientPrevAnim();
        if (p == Anim.SUNK || p == Anim.SINK) return 1f - 0.95f * w;
        return 1f;
    }

    private static float smooth(float x) { x = Mth.clamp(x, 0f, 1f); return x * x * (3 - 2 * x); }
}
