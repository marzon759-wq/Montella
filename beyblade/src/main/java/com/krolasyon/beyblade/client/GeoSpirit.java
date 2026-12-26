package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public final class GeoSpirit {
    public static final ResourceLocation PEGASUS_GEO = V.rl("librabeyblade", "geo/pegasus_spirit.geo.json");
    public static final ResourceLocation PEGASUS_TEX = V.rl("librabeyblade", "textures/entity/pegasus_spirit.png");
    public static final ResourceLocation LION_GEO = V.rl("librabeyblade", "geo/leone_lion.geo.json");
    public static final ResourceLocation LION_TEX = V.rl("librabeyblade", "textures/entity/leone_lion.png");
    public static final ResourceLocation EAGLE_GEO = V.rl("librabeyblade", "geo/eagle_spirit.geo.json");
    public static final ResourceLocation EAGLE_TEX = V.rl("librabeyblade", "textures/entity/eagle_spirit.png");
    private static final float EAGLE_SPAN = 4.8F;
    private static final int LIGHT = 15728880;
    private static final float PX = 0.0625F;
    public static boolean preview;

    private GeoSpirit() {
    }

    public static boolean pegasusReady() {
        return bone(PEGASUS_GEO, "body") != null;
    }

    public static boolean eagleReady() {
        return bone(EAGLE_GEO, "body") != null;
    }

    public static boolean lionReady() {
        return bone(LION_GEO, "body") != null;
    }

    private static float side(GeoBone b) {
        float sx = 0.0F;

        for (GeoCube c : b.getCubes()) {
            for (GeoQuad q : c.quads()) {
                if (q != null) {
                    for (GeoVertex v : q.vertices()) {
                        sx += v.position().x();
                    }
                }
            }
        }

        return sx >= 0.0F ? 1.0F : -1.0F;
    }

    private static void face(PoseStack pose, Quaternionf cam, boolean flip, float scale) {
        Vector3f look = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
        float yaw = (float)Math.atan2((double)(-look.x()), (double)(-look.z())) + (flip ? -0.75F : 0.75F);
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.scale(scale, scale, scale);
    }

    private static void at(PoseStack pose, float x, float y, float z) {
        pose.translate(x * 0.0625F, y * 0.0625F, z * 0.0625F);
    }

    public static void pegasus(
        MultiBufferSource buf, PoseStack pose, Quaternionf cam, double x, double y, double z, float size, float alpha, float t, boolean flip
    ) {
        if (!(alpha <= 0.01F) && !(size <= 0.01F)) {
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(PEGASUS_TEX));
            pose.pushPose();
            pose.translate(x, y + (double)(size / 3.2F * 0.6F), z);
            face(pose, cam, flip, size / 3.2F);
            float a = Mth.clamp(alpha, 0.0F, 1.0F);
            drawPegasus(pose, t, (b, p) -> cubes(b, p, vc, 1.0F, 1.0F, 1.0F, 0.92F * a));
            pose.scale(1.05F, 1.04F, 1.04F);
            drawPegasus(pose, t, (b, p) -> cubes(b, p, vc, 0.45F, 0.75F, 1.0F, 0.2F * a));
            pose.popPose();
        }
    }

    public static void lion(MultiBufferSource buf, PoseStack pose, Quaternionf cam, double x, double y, double z, float size, float alpha, float t) {
        if (!(alpha <= 0.01F) && !(size <= 0.01F)) {
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(LION_TEX));
            pose.pushPose();
            pose.translate(x, y + (double)(size / 2.4F * 1.05F), z);
            face(pose, cam, false, size / 2.4F);
            float a = Mth.clamp(alpha, 0.0F, 1.0F);
            drawLion(pose, t, (b, p) -> cubes(b, p, vc, 1.0F, 1.0F, 1.0F, 0.95F * a));
            pose.scale(1.05F, 1.04F, 1.04F);
            drawLion(pose, t, (b, p) -> cubes(b, p, vc, 0.35F, 1.0F, 0.4F, 0.16F * a));
            pose.popPose();
        }
    }

    public static void eagle(MultiBufferSource buf, PoseStack pose, double x, double y, double z, float span, float alpha, float t, float beat) {
        if (!(alpha <= 0.01F) && !(span <= 0.01F)) {
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(EAGLE_TEX));
            pose.pushPose();
            pose.translate(x, y, z);
            Vector3f look = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
            float yaw = (float)Math.atan2((double)(-look.x()), (double)(-look.z())) + 0.35F * Mth.sin(t * 0.02F);
            pose.mulPose(Axis.YP.rotation(yaw));
            pose.mulPose(Axis.XP.rotation(-0.9F));
            pose.mulPose(Axis.ZP.rotation(0.18F * Mth.sin(t * 0.05F)));
            float sc = span / 4.8F;
            pose.scale(sc, sc, sc);
            float a = Mth.clamp(alpha, 0.0F, 1.0F);
            drawEagle(pose, t, beat, (b, p) -> cubes(b, p, vc, 1.0F, 1.0F, 1.0F, 0.94F * a));
            pose.scale(1.05F, 1.05F, 1.04F);
            drawEagle(pose, t, beat, (b, p) -> cubes(b, p, vc, 0.6F, 0.45F, 1.0F, 0.22F * a));
            pose.popPose();
        }
    }

    private static void drawEagle(PoseStack pose, float t, float beat, GeoSpirit.Pass d) {
        ResourceLocation g = EAGLE_GEO;
        float wb = t * 0.32F;
        float k = Mth.clamp(beat, 0.0F, 1.0F);
        float flap = 0.1F + k * 0.55F * Mth.sin(wb) + (1.0F - k) * 0.04F * Mth.sin(t * 0.1F);
        float outer = 0.1F + k * 0.4F * Mth.sin(wb - 0.9F);
        float rise = -Mth.sin(wb) * 1.2F * k;
        pose.pushPose();
        at(pose, 0.0F, rise, 0.0F);
        d.draw(bone(g, "body"), pose);
        pose.pushPose();
        at(pose, 0.0F, 0.9F, 8.3F);
        pose.mulPose(Axis.YP.rotation(Mth.sin(t * 0.045F) * 0.3F));
        pose.mulPose(Axis.XP.rotation(0.25F + Mth.sin(t * 0.07F) * 0.06F));
        d.draw(bone(g, "head"), pose);
        pose.popPose();
        pose.pushPose();
        at(pose, 0.0F, 0.6F, -8.6F);
        pose.mulPose(Axis.XP.rotation(-0.08F + Mth.sin(wb + 1.0F) * 0.08F * k));
        pose.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.05F) * 0.15F));
        d.draw(bone(g, "tail"), pose);
        pose.popPose();
        GeoBone leg = bone(g, "leg");

        for (int sd = -1; sd <= 1; sd += 2) {
            pose.pushPose();
            at(pose, (float)sd * 1.9F, -2.4F, -4.0F);
            pose.mulPose(Axis.XP.rotation(-1.1F));
            d.draw(leg, pose);
            pose.popPose();
        }

        for (String sfx : new String[]{"a", "b"}) {
            GeoBone in = bone(g, "wing_in_" + sfx);
            GeoBone out = bone(g, "wing_out_" + sfx);
            if (in != null && out != null) {
                float sd = side(in);
                pose.pushPose();
                at(pose, sd * 3.2F, 1.8F, 3.0F);
                pose.mulPose(Axis.ZP.rotation(sd * flap));
                pose.mulPose(Axis.YP.rotation(sd * (0.08F + 0.06F * k * Mth.sin(wb + 0.5F))));
                d.draw(in, pose);
                at(pose, sd * 14.0F, 0.0F, 0.0F);
                pose.mulPose(Axis.ZP.rotation(sd * outer));
                d.draw(out, pose);
                pose.popPose();
            }
        }

        pose.popPose();
    }

    private static GeoBone bone(ResourceLocation geo, String name) {
        BakedGeoModel m = (BakedGeoModel)GeckoLibCache.getBakedModels().get(geo);
        GeoBone var10000 = m == null ? null : (GeoBone)m.getBone(name).orElse(null);
        SpiritSurface.tag(var10000, geo, name);
        return var10000;
    }

    private static void cubes(GeoBone b, PoseStack pose, VertexConsumer vc, float r, float g, float bl, float a) {
        if (!SpiritSurface.draw(b, pose, vc, r, g, bl, a, false)) {
            if (b != null) {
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
    }

    private static void drawPegasus(PoseStack pose, float t, GeoSpirit.Pass d) {
        ResourceLocation g = PEGASUS_GEO;
        float ph = t * 0.42F;
        float bob = SpiritMotion.wave(ph * 2.0F, 1) * 0.7F;
        pose.pushPose();
        at(pose, 0.0F, bob, 0.0F);
        pose.mulPose(Axis.XP.rotation(-0.12F + SpiritMotion.wave(ph * 2.0F + 0.6F, 2) * 0.05F));
        d.draw(bone(g, "body"), pose);
        pose.pushPose();
        at(pose, 0.0F, 2.5F, 9.5F);
        pose.mulPose(Axis.XP.rotation(SpiritMotion.wave(ph * 2.0F - 0.8F, 3) * 0.1F - 0.05F));
        d.draw(bone(g, "head"), pose);
        pose.popPose();
        float[][] legs = new float[][]{
            {-2.4F, -2.5F, 8.0F, 0.0F, 1.0F}, {2.4F, -2.5F, 8.0F, 0.35F, 1.0F}, {-2.6F, -2.0F, -9.5F, 3.3F, -1.0F}, {2.6F, -2.0F, -9.5F, 3.7F, -1.0F}
        };
        GeoBone thigh = bone(g, "thigh");
        GeoBone shin = bone(g, "shin");

        for (float[] l : legs) {
            float p = ph + l[3];
            pose.pushPose();
            at(pose, l[0], l[1], l[2]);
            pose.mulPose(Axis.XP.rotation(SpiritMotion.wave(p, 4) * 0.75F * l[4] - 0.1F));
            d.draw(thigh, pose);
            at(pose, 0.0F, -7.6F, 0.0F);
            float bend = Math.max(0.0F, SpiritMotion.wave(p + 1.3F, 5));
            pose.mulPose(Axis.XP.rotation(l[4] > 0.0F ? bend * 1.3F : -bend * 0.9F));
            d.draw(shin, pose);
            pose.popPose();
        }

        pose.pushPose();
        at(pose, 0.0F, 3.0F, -12.5F);
        pose.mulPose(Axis.YP.rotation(SpiritMotion.wave(t * 0.13F, 6) * 0.25F));
        pose.mulPose(Axis.XP.rotation(0.15F + SpiritMotion.wave(ph * 2.0F, 7) * 0.12F));
        d.draw(bone(g, "tail"), pose);
        pose.popPose();
        float wb = t * 0.3F;
        float flap = 0.3F + 0.65F * SpiritMotion.wave(wb, 8);
        float outer = 0.15F + 0.35F * SpiritMotion.wave(wb - 0.9F, 9);

        for (String sfx : new String[]{"a", "b"}) {
            GeoBone in = bone(g, "wing_in_" + sfx);
            GeoBone out = bone(g, "wing_out_" + sfx);
            if (in != null && out != null) {
                float sd = side(in);
                pose.pushPose();
                at(pose, sd * 2.8F, 4.2F, 5.0F);
                pose.mulPose(Axis.ZP.rotation(sd * flap));
                pose.mulPose(Axis.YP.rotation(sd * (0.25F + 0.1F * SpiritMotion.wave(wb + 0.5F, 10))));
                d.draw(in, pose);
                at(pose, sd * 11.0F, 0.0F, 0.0F);
                pose.mulPose(Axis.ZP.rotation(sd * outer));
                d.draw(out, pose);
                pose.popPose();
            }
        }

        pose.popPose();
    }

    private static void drawLion(PoseStack pose, float t, GeoSpirit.Pass d) {
        ResourceLocation g = LION_GEO;
        float ph = t * 0.38F;
        float roar = Mth.clamp(0.5F + 0.5F * SpiritMotion.wave(t * 0.14F, 21), 0.0F, 1.0F);
        roar = roar * roar * (3.0F - 2.0F * roar);
        pose.pushPose();
        at(pose, 0.0F, Math.abs(SpiritMotion.wave(ph, 22)) * 1.2F, 0.0F);
        pose.mulPose(Axis.XP.rotation(SpiritMotion.wave(ph * 2.0F, 23) * 0.06F));
        d.draw(bone(g, "body"), pose);
        pose.pushPose();
        at(pose, 0.0F, 2.5F, 11.5F);
        pose.mulPose(Axis.XP.rotation(-0.3F * roar + SpiritMotion.wave(ph * 2.0F, 24) * 0.05F));
        d.draw(bone(g, "head"), pose);
        pose.pushPose();
        at(pose, 0.0F, -3.4F, 0.5F);
        pose.mulPose(Axis.XP.rotation(0.08F + 0.75F * roar));
        d.draw(bone(g, "jaw"), pose);
        pose.popPose();
        pose.pushPose();
        float shake = 1.0F + 0.06F * roar * SpiritMotion.wave(t * 1.7F, 25) + 0.03F * SpiritMotion.wave(t * 0.5F, 26);
        pose.mulPose(Axis.ZP.rotation(SpiritMotion.wave(t * 0.21F, 27) * 0.06F));
        pose.scale(shake, shake, 1.0F);
        d.draw(bone(g, "mane"), pose);
        pose.popPose();
        pose.popPose();
        float[][] legs = new float[][]{
            {-3.8F, -2.5F, 7.5F, 0.0F, 1.0F}, {3.8F, -2.5F, 7.5F, 0.3F, 1.0F}, {-3.6F, -2.0F, -8.5F, 2.9F, -1.0F}, {3.6F, -2.0F, -8.5F, 3.2F, -1.0F}
        };
        GeoBone thigh = bone(g, "thigh");
        GeoBone shin = bone(g, "shin");

        for (float[] l : legs) {
            float p = ph + l[3];
            pose.pushPose();
            at(pose, l[0], l[1], l[2]);
            pose.mulPose(Axis.XP.rotation(SpiritMotion.wave(p, 28) * 0.65F));
            d.draw(thigh, pose);
            at(pose, 0.0F, -7.2F, 0.0F);
            float bend = Math.max(0.0F, SpiritMotion.wave(p + 1.2F, 29));
            pose.mulPose(Axis.XP.rotation(l[4] > 0.0F ? bend * 1.1F : -bend * 0.8F));
            d.draw(shin, pose);
            pose.popPose();
        }

        pose.pushPose();
        at(pose, 0.0F, 2.5F, -12.0F);
        pose.mulPose(Axis.YP.rotation(SpiritMotion.wave(t * 0.17F, 30) * 0.45F));
        pose.mulPose(Axis.XP.rotation(-0.35F + SpiritMotion.wave(t * 0.23F, 31) * 0.25F));
        d.draw(bone(g, "tail"), pose);
        pose.popPose();
        pose.popPose();
    }

    private interface Pass {
        void draw(GeoBone var1, PoseStack var2);
    }
}
