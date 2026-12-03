package com.krolasyon.shadowpet.client;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.compat.ClientCompat;
import com.krolasyon.shadowpet.compat.Compat;
import com.krolasyon.shadowpet.entity.Personality;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Eyes (they blink), the markings of each stage, the aura and the Ancient shadow's shards. All full-bright. */
public class ShadowGlowLayer extends RenderLayer<ShadowEntity, ShadowModel> {
    private static final ResourceLocation[] GLOW = {Compat.rl("textures/entity/shadow_glow_1.png"), Compat.rl("textures/entity/shadow_glow_2.png"), Compat.rl("textures/entity/shadow_glow_3.png")};
    private static final ResourceLocation RUNES = Compat.rl("textures/entity/shadow_runes.png");
    private static final ResourceLocation AURA = Compat.rl("textures/entity/shadow_aura.png");
    private static final ResourceLocation SHARD = Compat.rl("textures/entity/shadow_shard.png");
    private static final int FULL = 0xF000F0;
    private final HumanoidModel<ShadowEntity> aura;

    public ShadowGlowLayer(RenderLayerParent<ShadowEntity, ShadowModel> parent, HumanoidModel<ShadowEntity> aura) {
        super(parent);
        this.aura = aura;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, ShadowEntity e, float limbSwing, float limbAmount, float pt, float age, float headYaw, float headPitch) {
        if (e.isInvisible()) return;
        ShadowModel m = getParentModel();
        Personality p = e.personality();
        int st = Mth.clamp(e.stage(), 1, 3);
        boolean dark = e.flag(ShadowEntity.F_DARK);
        float k = (st == 1 ? 0.75f : st == 2 ? 0.9f : 1f) * ShadowConfig.EYE_GLOW.get().floatValue();
        if (dark) k = Math.min(1.5f, k * 1.25f);
        if (e.flag(ShadowEntity.F_ALERT)) k *= 0.85f + 0.4f * Math.abs(Mth.sin(age * 0.9f));
        if (e.flag(ShadowEntity.F_STORM) && (int) age % 37 < 2) k *= 0.3f;
        // it blinks, now and then, each shadow on its own rhythm
        int cycle = 97 + Math.floorMod(e.getId() * 31, 60);
        if (Math.floorMod((int) age + e.getId() * 13, cycle) < 3) k *= 0.08f;
        float fade = m.ta;
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(GLOW[st - 1]));
        m.draw(ps, vc, FULL, OverlayTexture.NO_OVERLAY, p.r * k * fade, p.g * k * fade, p.b * k * fade, 1f);
        if (st >= 3) {
            float pulse = (0.55f + 0.25f * Mth.sin(age * 0.08f)) * ShadowConfig.EYE_GLOW.get().floatValue() * fade;
            m.draw(ps, buf.getBuffer(RenderType.eyes(RUNES)), FULL, OverlayTexture.NO_OVERLAY, 1.0f * pulse, 0.74f * pulse, 0.3f * pulse, 1f);
        }
        if (ShadowConfig.AURA.get() && (st >= 2 || dark)) {
            m.copyPropertiesTo(aura);
            // additive, so it must stay faint: a haze round the silhouette, never a coat of paint over it
            boolean bright = e.flag(ShadowEntity.F_BRIGHT);
            float a = (st == 1 ? 0.2f : st == 2 ? 0.3f : 0.3f) * (dark ? 1.15f : bright ? 0.55f : 1f) * fade;
            float r, g, b;
            if (st >= 3) { r = 0.5f; g = 0.3f; b = 0.12f; } else { r = 0.25f + p.r * 0.2f; g = 0.12f + p.g * 0.12f; b = 0.45f + p.b * 0.2f; }
            float f = age * 0.01f;
            VertexConsumer av = buf.getBuffer(RenderType.energySwirl(AURA, f % 1f, (f * 0.5f) % 1f));
            ClientCompat.renderModel(aura, ps, av, FULL, OverlayTexture.NO_OVERLAY, r * a, g * a, b * a, 1f);
        }
        if (st >= 3) shards(ps, buf, age, fade);
    }

    /** three little gold shards circling above an Ancient shadow's head */
    private void shards(PoseStack ps, MultiBufferSource buf, float age, float fade) {
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(SHARD));
        PoseStack.Pose pose = ps.last();
        float pulse = (0.7f + 0.3f * Mth.sin(age * 0.15f)) * fade;
        float r = 1.0f * pulse, g = 0.78f * pulse, b = 0.35f * pulse;
        for (int i = 0; i < 3; i++) {
            float an = age * 0.05f + i * (float) (Math.PI * 2 / 3);
            float cx = Mth.cos(an) * 0.55f, cz = Mth.sin(an) * 0.55f, cy = -0.72f + Mth.sin(age * 0.1f + i * 2f) * 0.06f;
            float s = 0.055f, h = 0.11f;
            float[][] v = {{cx, cy - h, cz}, {cx + s, cy, cz}, {cx, cy, cz + s}, {cx - s, cy, cz}, {cx, cy, cz - s}, {cx, cy + h, cz}};
            int[][] faces = {{0, 1, 2}, {0, 2, 3}, {0, 3, 4}, {0, 4, 1}, {5, 2, 1}, {5, 3, 2}, {5, 4, 3}, {5, 1, 4}};
            for (int[] f : faces) {
                float[] p0 = v[f[0]], p1 = v[f[1]], p2 = v[f[2]];
                ClientCompat.vert(vc, pose, p0[0], p0[1], p0[2], r, g, b, 1f, 0f, 0f, FULL, 0f, 1f, 0f);
                ClientCompat.vert(vc, pose, p1[0], p1[1], p1[2], r, g, b, 1f, 1f, 0f, FULL, 0f, 1f, 0f);
                ClientCompat.vert(vc, pose, p2[0], p2[1], p2[2], r, g, b, 1f, 1f, 1f, FULL, 0f, 1f, 0f);
                ClientCompat.vert(vc, pose, p2[0], p2[1], p2[2], r, g, b, 1f, 0f, 1f, FULL, 0f, 1f, 0f);
            }
        }
    }
}
