package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.ClientCompat;
import com.krolasyon.nightdebt.compat.Compat;
import com.krolasyon.nightdebt.entity.CrackEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A piece of night: nested shells of dark, thicker toward the middle, their edges never quite still. */
public class CrackRenderer extends EntityRenderer<CrackEntity> {
    static final ResourceLocation WHITE = Compat.rl("textures/misc/white.png");

    public CrackRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override public ResourceLocation getTextureLocation(CrackEntity e) { return WHITE; }

    @Override
    public boolean shouldRender(CrackEntity e, Frustum f, double x, double y, double z) {
        return e.distanceToSqr(x, y, z) < 220 * 220;
    }

    @Override
    public void render(CrackEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float s = e.size();
        if (s < 0.2f) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(WHITE));
        float time = (e.tickCount + pt) * 0.03f;
        PoseStack.Pose pose = ps.last();
        final int U = 24, V = 14;
        for (int shell = 0; shell < 4; shell++) {
            float r = s * (1f - shell * 0.12f);
            float a = 0.3f + shell * 0.12f;
            for (int i = 0; i < V; i++) {
                for (int j = 0; j < U; j++) {
                    float[][] q = new float[4][];
                    int[][] ij = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                    for (int k = 0; k < 4; k++) {
                        float th = ij[k][0] / (float) V * Mth.PI, ph = ij[k][1] / (float) U * Mth.TWO_PI;
                        // a wobble that moves round it, so the edge is never quite where you think
                        float wob = 1f + 0.06f * Mth.sin(ph * 3 + time * 2 + shell) * Mth.sin(th * 4 + time * 1.3f) + 0.03f * Mth.sin(ph * 7 - time * 3);
                        float x = Mth.sin(th) * Mth.cos(ph), y = Mth.cos(th) * 1.25f, z = Mth.sin(th) * Mth.sin(ph);
                        q[k] = new float[]{x * r * wob, y * r * wob * 0.8f + r * 0.15f, z * r * wob, x, y, z};
                    }
                    for (float[] v : q)
                        ClientCompat.vert(vc, pose, v[0], v[1], v[2], 0.0f, 0.0f, 0.02f, a, 0.5f, 0.5f, 0xF000F0, v[3], v[4], v[5]);
                }
            }
        }
    }
}
