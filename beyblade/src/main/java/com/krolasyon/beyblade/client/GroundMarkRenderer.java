package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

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

    public ResourceLocation getTextureLocation(GroundMarkEntity e) {
        return CRACKS;
    }

    public void render(GroundMarkEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        float k = e.strength(partial);
        if (!(k <= 0.0F)) {
            float age = (float)e.tickCount + partial;
            float grow = Mth.clamp(age / 8.0F, 0.0F, 1.0F);
            grow = 1.0F - (1.0F - grow) * (1.0F - grow);
            float r = e.radius() * grow;
            float rot = e.getYRot() * (float) (Math.PI / 180.0);
            Level l = e.level();
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            switch (e.markType()) {
                case 1:
                    disc(buf.getBuffer(RenderType.entityTranslucent(SAND)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k, light, 0.02F);
                    break;
                case 2:
                    disc(buf.getBuffer(RenderType.entityTranslucent(BURN)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k * 0.95F, light, 0.025F);
                    float pulse = 0.65F + 0.35F * Mth.sin(age * 0.15F + (float)e.getId());
                    disc(
                        buf.getBuffer(RenderType.entityTranslucentEmissive(GLOW)),
                        m,
                        n,
                        e,
                        r,
                        rot,
                        1.0F,
                        1.0F,
                        1.0F,
                        k * pulse * Mth.clamp(1.0F - age / 400.0F, 0.0F, 1.0F),
                        15728880,
                        0.035F
                    );
                    break;
                case 3:
                    disc(buf.getBuffer(RenderType.entityTranslucent(CRATER)), m, n, e, r, rot, 1.0F, 1.0F, 1.0F, k, light, 0.03F);
                    break;
                default:
                    disc(buf.getBuffer(RenderType.entityTranslucent(CRACKS)), m, n, e, r, rot, 0.2F, 0.2F, 0.24F, k, light, 0.02F);
            }

            if (e.markType() == 3 || e.markType() == 4 && e.radius() >= 1.5F) {
                BlockPos below = BlockPos.containing(e.getX(), e.getY() - 0.5, e.getZ());
                BlockState s = l.getBlockState(below);
                int col = !s.is(Blocks.GRASS_BLOCK) && !s.is(Blocks.PODZOL) && !s.is(Blocks.MYCELIUM) ? s.getMapColor(l, below).col : 9069636;
                float cr = (float)(col >> 16 & 0xFF) / 255.0F;
                float cg = (float)(col >> 8 & 0xFF) / 255.0F;
                float cb = (float)(col & 0xFF) / 255.0F;
                VertexConsumer cv = buf.getBuffer(RenderType.entityCutoutNoCull(CHUNK));
                Random rr = new Random((long)e.getId() * 977L);
                int count = e.markType() == 3 ? 14 : 6;

                for (int i = 0; i < count; i++) {
                    double a = rr.nextDouble() * Math.PI * 2.0;
                    double d = (double)e.radius() * (0.7 + rr.nextDouble() * 0.35);
                    double x = Math.cos(a) * d;
                    double z = Math.sin(a) * d;
                    float size = (0.14F + rr.nextFloat() * 0.24F) * k * grow;
                    double y = ground(e, x, z) + (double)size * 0.25;
                    Quaternionf q = new Quaternionf().rotateXYZ(rr.nextFloat() * 0.8F, rr.nextFloat() * 6.28F, rr.nextFloat() * 0.8F);
                    ArenaFx.box(cv, pose, x, y, z, size, q, cr, cg, cb, light);
                }
            }
        }
    }

    private static double ground(GroundMarkEntity e, double x, double z) {
        Level l = e.level();
        double wx = e.getX() + x;
        double wz = e.getZ() + z;
        int by = Mth.floor(e.getY());

        for (int dy = 1; dy >= -2; dy--) {
            BlockPos p = BlockPos.containing(wx, (double)(by + dy - 1), wz);
            BlockState s = l.getBlockState(p);
            if (!s.isAir() && s.isSolidRender(l, p)) {
                return (double)p.getY() + 1.0 - e.getY();
            }
        }

        return 0.0;
    }

    private static void disc(
        VertexConsumer vc, Matrix4f m, Matrix3f n, GroundMarkEntity e, float r, float rot, float cr, float cg, float cb, float a, int light, float lift
    ) {
        if (!(r < 0.05F)) {
            int G = 10;
            float co = Mth.cos(rot);
            float si = Mth.sin(rot);
            float[][][] p = new float[G + 1][G + 1][];

            for (int i = 0; i <= G; i++) {
                for (int j = 0; j <= G; j++) {
                    float u = (float)i / (float)G * 2.0F - 1.0F;
                    float v = (float)j / (float)G * 2.0F - 1.0F;
                    float x = (u * co - v * si) * r;
                    float z = (u * si + v * co) * r;
                    float y = (float)ground(e, (double)x, (double)z) + lift;
                    p[i][j] = new float[]{x, y, z, (u + 1.0F) * 0.5F, (v + 1.0F) * 0.5F};
                }
            }

            for (int i = 0; i < G; i++) {
                for (int j = 0; j < G; j++) {
                    float[][] q = new float[][]{p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j]};

                    for (float[] w : q) {
                        VClient.vertex(vc, m, n, w[0], w[1], w[2], cr, cg, cb, a, w[3], w[4], OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
                    }
                }
            }
        }
    }
}
