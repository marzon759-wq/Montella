package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public final class GeoDragon {
    public static final ResourceLocation GEO = V.rl("librabeyblade", "geo/ldrago_dragon.geo.json");
    public static final ResourceLocation TEX = V.rl("librabeyblade", "textures/entity/ldrago_dragon.png");
    public static final ResourceLocation TEX_DARK = V.rl("librabeyblade", "textures/entity/lightning_dragon.png");
    public static final float HEAD_SCALE = 0.8F;
    private static final float BODY_HALF = 0.4375F;
    private static final float SEG_LEN = 1.0625F;
    private static final int LIGHT = 15728880;

    private GeoDragon() {
    }

    public static boolean ready() {
        return bone("segment") != null;
    }

    private static void place(PoseStack pose, Vec3 p, Vec3 side, Vec3 up, Vec3 fwd, float sx, float sy, float sz) {
        pose.translate(p.x, p.y, p.z);
        Matrix4f basis = new Matrix4f(
            (float)side.x,
            (float)side.y,
            (float)side.z,
            0.0F,
            (float)up.x,
            (float)up.y,
            (float)up.z,
            0.0F,
            (float)fwd.x,
            (float)fwd.y,
            (float)fwd.z,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            1.0F
        );
        pose.last().pose().mul(basis);
        pose.last().normal().mul(new Matrix3f(basis));
        pose.scale(sx, sy, sz);
    }

    public static Vec3 eye(Vec3 headPos, Vec3 fwd, Vec3 hup, float hs, int sd) {
        Vec3 side = hup.cross(fwd).normalize();
        float k = hs * 0.8F / 16.0F;
        return headPos.add(side.scale(5.7 * (double)k * (double)sd)).add(hup.scale(3.2 * (double)k)).add(fwd.scale(4.9 * (double)k));
    }

    private static GeoBone bone(String name) {
        BakedGeoModel m = (BakedGeoModel)GeckoLibCache.getBakedModels().get(GEO);
        GeoBone var10000 = m == null ? null : (GeoBone)m.getBone(name).orElse(null);
        SpiritSurface.tag(var10000, null, name);
        return var10000;
    }

    private static void cubes(GeoBone b, PoseStack pose, VertexConsumer vc, float r, float g, float bl, float a) {
        if (!SpiritSurface.draw(b, pose, vc, r, g, bl, a, true)) {
            for (GeoCube c : b.getCubes()) {
                pose.pushPose();
                Vec3 pv = c.pivot();
                pose.translate(pv.x / 16.0, pv.y / 16.0, pv.z / 16.0);
                Vec3 rot = c.rotation();
                if (rot.z != 0.0) {
                    pose.mulPose(Axis.ZP.rotation((float)rot.z));
                }

                if (rot.y != 0.0) {
                    pose.mulPose(Axis.YP.rotation((float)rot.y));
                }

                if (rot.x != 0.0) {
                    pose.mulPose(Axis.XP.rotation((float)rot.x));
                }

                pose.translate(-pv.x / 16.0, -pv.y / 16.0, -pv.z / 16.0);
                Matrix4f m = pose.last().pose();
                Matrix3f n = pose.last().normal();

                for (GeoQuad q : c.quads()) {
                    if (q != null) {
                        Vector3f nn = q.normal();

                        for (GeoVertex v : q.vertices()) {
                            Vector3f p = v.position();
                            VClient.vertex(
                                vc, m, n, p.x(), p.y(), p.z(), r, g, bl, a, v.texU(), v.texV(), OverlayTexture.NO_OVERLAY, 15728880, nn.x(), nn.y(), nn.z()
                            );
                        }
                    }
                }

                pose.popPose();
            }
        }
    }

    public static void render(
        PoseStack pose,
        MultiBufferSource buf,
        Vec3[] sp,
        Vec3[] tan,
        Vec3[] nor,
        float[] rad,
        Vec3 fwd,
        Vec3 hup,
        float hs,
        float size,
        float alpha,
        float jaw,
        float t
    ) {
        GeoBone seg = bone(SpiritMotion.select("segment", Fx.dark));
        GeoBone head = bone(SpiritMotion.select("head", Fx.dark));
        GeoBone leg = bone(SpiritMotion.select("leg", Fx.dark));
        GeoBone tail = bone(SpiritMotion.select("tail", Fx.dark));
        if (seg != null && head != null) {
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(Fx.dark ? TEX_DARK : TEX));
            int n = sp.length;

            for (int i = 0; i < n - 1; i++) {
                Vec3 a = sp[i];
                Vec3 b = sp[i + 1];
                Vec3 d = a.subtract(b);
                double len = d.length();
                if (!(len < 1.0E-4)) {
                    Vec3 f = d.scale(1.0 / len);
                    Vec3 up = nor[i].subtract(f.scale(nor[i].dot(f)));
                    if (!(up.lengthSqr() < 1.0E-6)) {
                        up = up.normalize();
                        Vec3 side = up.cross(f);
                        float r = (rad[i] + rad[i + 1]) * 0.5F;
                        pose.pushPose();
                        place(pose, a.add(b).scale(0.5), side, up, f, r / 0.4375F, r / 0.4375F, (float)(len / 1.0625 * 1.18));
                        cubes(seg, pose, vc, 1.0F, 1.0F, 1.0F, alpha);
                        pose.popPose();
                    }
                }
            }

            if (leg != null && !DragonSpirit.neckOnly) {
                int[] at = new int[]{Math.round(0.14F * (float)(n - 1)), Math.round(0.47F * (float)(n - 1))};

                for (int k = 0; k < 2; k++) {
                    int ix = at[k];
                    Vec3 f = tan[ix].scale(-1.0);
                    Vec3 up = nor[ix];
                    Vec3 side = up.cross(f).normalize();

                    for (int sd = -1; sd <= 1; sd += 2) {
                        Vec3 hip = sp[ix].add(side.scale((double)rad[ix] * 0.78 * (double)sd)).subtract(up.scale((double)rad[ix] * 0.35));
                        pose.pushPose();
                        place(pose, hip, side, up, f, 1.0F, 1.0F, 1.0F);
                        pose.mulPose(Axis.ZP.rotation((float)sd * 0.45F));
                        pose.mulPose(Axis.XP.rotation(SpiritMotion.dragon(t * 0.22F + (float)k * 1.7F + (sd > 0 ? 3.14F : 0.0F), 1, Fx.dark) * 0.6F - 0.25F));
                        float ls = rad[ix] / 0.4375F * 0.75F;
                        pose.scale(ls, ls, ls);
                        cubes(leg, pose, vc, 1.0F, 1.0F, 1.0F, alpha);
                        pose.popPose();
                    }
                }
            }

            if (tail != null && !DragonSpirit.neckOnly) {
                Vec3 f = tan[n - 1].scale(-1.0);
                Vec3 up = nor[n - 1];
                Vec3 side = up.cross(f).normalize();
                pose.pushPose();
                float ts = size * 0.8F * (0.85F + 0.15F * SpiritMotion.dragon(t * 0.4F, 2, Fx.dark));
                place(pose, sp[n - 1], side, up, f, ts, ts, ts);
                pose.mulPose(Axis.YP.rotation(SpiritMotion.dragon(t * 0.3F, 3, Fx.dark) * 0.35F));
                cubes(tail, pose, vc, 1.0F, 1.0F, 1.0F, alpha);
                pose.popPose();
            }

            Vec3 side = hup.cross(fwd).normalize();
            float k = hs * 0.8F;
            pose.pushPose();
            place(pose, sp[0], side, hup, fwd, k, k, k);
            cubes(head, pose, vc, 1.0F, 1.0F, 1.0F, alpha);

            for (GeoBone c : head.getChildBones()) {
                pose.pushPose();
                pose.translate(c.getPivotX() / 16.0F, c.getPivotY() / 16.0F, c.getPivotZ() / 16.0F);
                float var10003 = 0.62F;
                pose.mulPose(Axis.XP.rotation(SpiritMotion.jaw(jaw, t, Fx.dark) * 0.62F));
                pose.translate(-c.getPivotX() / 16.0F, -c.getPivotY() / 16.0F, -c.getPivotZ() / 16.0F);
                cubes(c, pose, vc, 1.0F, 1.0F, 1.0F, alpha);
                pose.popPose();
            }

            pose.popPose();
        }
    }
}
