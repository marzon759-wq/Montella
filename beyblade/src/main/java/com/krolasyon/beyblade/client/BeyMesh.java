package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.CommonBeybladeEntity;
import com.krolasyon.beyblade.entity.VariaresEntity;
import com.krolasyon.beyblade.parts.BeyPart;
import com.krolasyon.beyblade.parts.Loadout;
import com.krolasyon.beyblade.parts.PartType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class BeyMesh {
    public static final BeyMesh LIBRA = new BeyMesh("libra", 1.3F, 1.46F, 1.0222223F);
    public static final BeyMesh LDRAGO = new BeyMesh("ldrago", 0.98F, 1.18F, 1.1072464F);
    public static final BeyMesh LIGHTNING = new BeyMesh("lightning", "lightning", 0.98F, 1.18F, 1.1072464F);
    public static final BeyMesh LEONE = new BeyMesh("leone", 1.27F, 1.48F, 1.0552148F);
    public static final BeyMesh EAGLE = new BeyMesh("eagle", 1.27F, 1.48F, 1.0434783F);
    public static final BeyMesh PEGASUS = new BeyMesh("pegasus", 1.03F, 1.24F, 1.0484581F);
    private static final BeyMesh[] COMMON = new BeyMesh[10];
    public static final BeyMesh TEMPO = new BeyMesh("tempo", 1.27F, 1.48F, 1.0404859F);
    public static final BeyMesh VARIARES = new BeyMesh("variares", 1.12F, 1.28F, 0.94F);
    public static final BeyMesh BEFFAL = new BeyMesh("beffal", 1.28F, 1.48F, 1.045977F);
    public static final BeyMesh BIGBANG = new BeyMesh("bigbang", 1.3F, 1.5F, 1.05F);
    public static final BeyMesh PHOENIX = new BeyMesh("phoenix", 1.3F, 1.5F, 1.05F);
    public static final BeyMesh INFERNO = new BeyMesh("inferno", 1.3F, 1.5F, 1.05F);
    public final ResourceLocation FACE;
    public final ResourceLocation GLOW;
    public final ResourceLocation PARTS;
    public final float TOP_Y;
    public final float HEIGHT;
    private final String name;
    private final String kind;
    private final float ghostHalf;
    private static final int TOP = 0;
    private static final int SIDE = 1;
    private static final int PART = 2;
    private float[][] groups;
    public static final ResourceLocation PLAIN = V.rl("librabeyblade", "textures/entity/part_plain.png");
    private float[] under;
    private float[] lathe;
    private float wheelBottom;
    private float boltR = 0.3F;
    private float ringR = 0.7F;
    private float[][] ySpans;
    private static final float STOCK_WB = 0.62F;
    private static final float STOCK_TRACK_MIN = 0.2F;
    public static final int S_BOLT = 0;
    public static final int S_RING = 1;
    public static final int S_WHEEL = 2;
    public static final int S_TRACK = 3;
    public static final int S_TIP = 4;
    private float[][] faceSlices;
    private float[][] partSlices;
    private float[][] glowSlices;
    private static BeyMesh ball;
    private static BeyMesh sharp;
    private BeyMesh rushCache;
    private BeyMesh driftCache;

    private float[] ySpan(int slice) {
        if (this.ySpans == null) {
            this.ySpans = new float[5][];

            for (int i = 0; i < 5; i++) {
                float lo = 9.0F;
                float hi = -9.0F;
                float[] d = this.faceSlices[i];

                for (int k = 0; k + 7 < d.length; k += 8) {
                    if (d[k + 6] > 0.5F) {
                        lo = Math.min(lo, d[k + 1]);
                        hi = Math.max(hi, d[k + 1]);
                    }
                }

                this.ySpans[i] = lo > hi ? new float[]{this.TOP_Y - 0.1F, this.TOP_Y} : new float[]{lo, hi};
            }
        }

        return this.ySpans[slice];
    }

    public static BeyMesh common(int variant) {
        int v = Math.floorMod(variant, COMMON.length);
        if (COMMON[v] == null) {
            COMMON[v] = new BeyMesh("common_" + v, "common", 1.07F, 1.26F, 1.04F);
        }

        return COMMON[v];
    }

    public static BeyMesh of(BeybladeEntity e) {
        return e instanceof CommonBeybladeEntity c ? common(c.getVariant()) : of(e.kindId());
    }

    public static BeyMesh forLoadout(Loadout lo, BeyMesh fallback) {
        BeyPart w = lo == null ? null : lo.get(PartType.WHEEL);
        return w == null ? fallback : of(w.mesh());
    }

    public static BeyMesh of(String kind) {
        if (kind.startsWith("common_")) {
            return common(Integer.parseInt(kind.substring(7)));
        } else {
            return switch (kind) {
                case "bigbang" -> BIGBANG;
                case "phoenix" -> PHOENIX;
                case "inferno" -> INFERNO;
                case "pegasus" -> PEGASUS;
                case "tempo" -> TEMPO;
                case "variares" -> VARIARES;
                case "beffal" -> BEFFAL;
                case "eagle" -> EAGLE;
                case "ldrago" -> LDRAGO;
                case "lightning" -> LIGHTNING;
                case "leone" -> LEONE;
                default -> LIBRA;
            };
        }
    }

    private BeyMesh(String name, float topY, float height, float ghostHalf) {
        this(name, name, topY, height, ghostHalf);
    }

    private float[][] groups() {
        if (this.groups == null) {
            float[][] g = new float[3][];

            try (InputStream raw = BeyMesh.class.getResourceAsStream("/assets/librabeyblade/models/" + this.name + "_mesh.bin")) {
                if (raw == null) {
                    throw new IllegalStateException(this.name + "_mesh.bin missing");
                }

                DataInputStream in = new DataInputStream(new BufferedInputStream(raw));
                in.readInt();
                int n = in.readInt();

                for (int i = 0; i < n; i++) {
                    int id = in.readInt();
                    int quads = in.readInt();
                    float[] data = new float[quads * 4 * 8];

                    for (int k = 0; k < data.length; k++) {
                        data[k] = in.readFloat();
                    }

                    if (id >= 0 && id < 3) {
                        g[id] = data;
                    }
                }
            } catch (Exception var12) {
                throw new RuntimeException("Failed to load beyblade mesh " + this.name, var12);
            }

            for (int i = 0; i < 3; i++) {
                if (g[i] == null) {
                    g[i] = new float[0];
                }
            }

            this.groups = g;
        }

        return this.groups;
    }

    public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float r, float g, float b) {
        float[][] gr = this.groups();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(this.FACE));
        emit(pose, vc, gr[0], light, overlay, r, g, b, 1.0F);
        emit(pose, vc, gr[1], light, overlay, r, g, b, 1.0F);
        vc = buffers.getBuffer(RenderType.entityCutoutNoCull(this.PARTS));
        emit(pose, vc, gr[2], light, overlay, r, g, b, 1.0F);
    }

    private void split() {
        if (this.under == null) {
            float[] p = this.groups()[2];
            float wb = -1.0F;

            for (int q = 0; q < p.length; q += 32) {
                boolean narrow = true;
                float maxY = -9.0F;

                for (int v = 0; v < 4; v++) {
                    int o = q + v * 8;
                    if (Math.sqrt((double)(p[o] * p[o] + p[o + 2] * p[o + 2])) > 0.305) {
                        narrow = false;
                    }

                    maxY = Math.max(maxY, p[o + 1]);
                }

                if (narrow) {
                    wb = Math.max(wb, maxY);
                }
            }

            List<Float> u = new ArrayList<>();
            List<Float> l = new ArrayList<>();
            float minUnder = 9.0F;

            for (int q = 0; q < p.length; q += 32) {
                float minY = 9.0F;

                for (int v = 0; v < 4; v++) {
                    minY = Math.min(minY, p[q + v * 8 + 1]);
                }

                List<Float> dst = wb > 0.0F && minY < wb - 1.0E-4F ? l : u;
                if (dst == u) {
                    minUnder = Math.min(minUnder, minY);
                }

                for (int k = 0; k < 32; k++) {
                    dst.add(p[q + k]);
                }
            }

            this.wheelBottom = wb > 0.0F ? wb : (minUnder < 9.0F ? minUnder : 0.86F);
            this.under = toArray(u);
            this.lathe = toArray(l);
        }
    }

    private static float[] toArray(List<Float> l) {
        float[] a = new float[l.size()];

        for (int i = 0; i < a.length; i++) {
            a[i] = l.get(i);
        }

        return a;
    }

    public float lift(Loadout lo) {
        return lo != null && !this.stockBottom(lo) ? PartLathe.wheelBottom(lo) - this.wheelBottom : this.stockDrop();
    }

    public void renderGlowAssembled(PoseStack pose, MultiBufferSource buffers, float r, float g, float b, Loadout lo) {
        float dy = this.lift(lo);
        pose.pushPose();
        pose.translate(0.0F, dy, 0.0F);
        this.renderGlow(pose, buffers, r, g, b);
        pose.popPose();
    }

    public void renderGlow(PoseStack pose, MultiBufferSource buffers, float r, float g, float b) {
        if (!(r <= 0.003F) || !(g <= 0.003F) || !(b <= 0.003F)) {
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(this.GLOW));
            emit(pose, vc, this.groups()[0], 15728880, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
        }
    }

    private static float seam(float[] top, float lo, float hi) {
        int bins = 24;
        int[] h = new int[bins];

        for (int q = 0; q < top.length; q += 32) {
            float r = 0.0F;

            for (int v = 0; v < 4; v++) {
                int o = q + v * 8;
                r += (float)Math.sqrt((double)(top[o] * top[o] + top[o + 2] * top[o + 2]));
            }

            r /= 4.0F;
            int b = (int)((r - lo) / (hi - lo) * (float)bins);
            if (b >= 0 && b < bins) {
                h[b]++;
            }
        }

        int best = bins / 2;

        for (int b = 1; b < bins - 1; b++) {
            if (h[b] < h[best]) {
                best = b;
            }
        }

        return lo + (hi - lo) * ((float)best + 0.5F) / (float)bins;
    }

    public void renderGhostDisc(PoseStack pose, MultiBufferSource buffers, int light, float alpha, float y) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(this.FACE));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float s = this.ghostHalf;
        gv(vc, m, n, -s, y, -s, 0.0F, 0.0F, light, alpha);
        gv(vc, m, n, -s, y, s, 0.0F, 1.0F, light, alpha);
        gv(vc, m, n, s, y, s, 1.0F, 1.0F, light, alpha);
        gv(vc, m, n, s, y, -s, 1.0F, 0.0F, light, alpha);
    }

    private static void gv(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float v, int light, float a) {
        VClient.vertex(vc, m, n, x, y, z, 1.0F, 1.0F, 1.0F, a, u, v, OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
    }

    static void emit(PoseStack pose, VertexConsumer vc, float[] d, int light, int overlay, float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        for (int i = 0; i < d.length; i += 8) {
            VClient.vertex(vc, m, n, d[i], d[i + 1], d[i + 2], r, g, b, a, d[i + 3], d[i + 4], overlay, light, d[i + 5], d[i + 6], d[i + 7]);
        }
    }

    private BeyMesh(String name, String meshName, float topY, float height, float ghostHalf) {
        this.name = meshName;
        this.kind = name;
        this.FACE = V.rl("librabeyblade", "textures/entity/" + faceKey(name, meshName) + "_face.png");
        this.GLOW = V.rl("librabeyblade", "textures/entity/" + name + "_glow.png");
        this.PARTS = V.rl("librabeyblade", "textures/entity/" + name + "_parts.png");
        this.TOP_Y = topY;
        this.HEIGHT = height;
        this.ghostHalf = ghostHalf;
    }

    private boolean stockBottom(Loadout lo) {
        this.split();
        if (this.lathe.length == 0) {
            return false;
        } else {
            String[] st = BeyPart.stock(Stock22.base(this.kind));
            BeyPart tr = lo.get(PartType.TRACK);
            BeyPart tp = lo.get(PartType.TIP);
            return tr != null && tp != null && tr.id().equals(st[3]) && tp.id().equals(st[4]);
        }
    }

    public float[] trackSpan(Loadout lo) {
        this.split();
        if (lo != null && !this.stockBottom(lo)) {
            BeyPart tip = lo.get(PartType.TIP);
            float b = tip == null ? 0.05F : PartLathe.tipTop(tip.tip());
            return new float[]{b, Math.max(b + 0.05F, PartLathe.wheelBottom(lo))};
        } else {
            String[] st = BeyPart.stock(Stock22.base(this.kind));
            BeyPart stockTip = BeyPart.get(st[4]);
            float tipTop = stockTip == null ? 0.36F : PartLathe.tipTop(stockTip.tip());
            return new float[]{tipTop, Math.max(tipTop + 0.05F, this.wheelBottom + this.stockDrop())};
        }
    }

    public float stockDrop() {
        this.split();
        String[] st = BeyPart.stock(Stock22.base(this.kind));
        BeyPart stockTip = BeyPart.get(st[4]);
        float tipTop = stockTip == null ? 0.36F : PartLathe.tipTop(stockTip.tip());
        float target = Math.max(Math.min(this.wheelBottom, 0.62F), tipTop + 0.2F);
        return target - this.wheelBottom;
    }

    private void stockLathe(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Loadout lo, boolean track) {
        if (this == LIGHTNING || this == LEONE) {
            this.slice();
            emit(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(this.PARTS)), this.partSlices[track ? 3 : 4], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else if (Stock22.modeled(this.kind)) {
            this.slice();
            emit(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(this.PARTS)), this.partSlices[track ? 3 : 4], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            this.split();
            float wb = this.wheelBottom + this.stockDrop();
            BeyPart tip = lo.get(PartType.TIP);
            if (tip != null) {
                float tipTop = PartLathe.tipTop(tip.tip());
                VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN));
                if (PartLathe.renderKind(pose, vc, light, overlay, this.kind, track, track ? tipTop : 0.0F, track ? wb : tipTop)) {
                    return;
                }
            }

            float k = wb / Math.max(0.1F, PartLathe.wheelBottom(lo));
            pose.pushPose();
            pose.scale(1.0F, k, 1.0F);
            PartLathe.renderStock(
                pose,
                buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN)),
                light,
                overlay,
                lo,
                track,
                PartLathe.stockColors(this.name.startsWith("common") ? "common" : this.kind)
            );
            pose.popPose();
        }
    }

    public void renderAssembled(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Loadout lo) {
        if (lo != null && !this.stockBottom(lo)) {
            float dy = this.lift(lo);
            pose.pushPose();
            pose.translate(0.0F, dy, 0.0F);
            float[][] gr = this.groups();
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(this.FACE));
            emit(pose, vc, gr[0], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            emit(pose, vc, gr[1], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            vc = buffers.getBuffer(RenderType.entityCutoutNoCull(this.PARTS));
            emit(pose, vc, this.under, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.popPose();
            PartLathe.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN)), light, overlay, lo);
        } else if (lo != null) {
            float[][] gr = this.groups();
            pose.pushPose();
            pose.translate(0.0F, this.stockDrop(), 0.0F);
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(this.FACE));
            emit(pose, vc, gr[0], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            emit(pose, vc, gr[1], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            emit(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(this.PARTS)), this.under, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.popPose();
            this.stockLathe(pose, buffers, light, overlay, lo, true);
            this.stockLathe(pose, buffers, light, overlay, lo, false);
        } else {
            this.renderAssembled(pose, buffers, light, overlay, Loadout.stock(Stock22.base(this.kind)));
        }
    }

    private void slice() {
        if (this.faceSlices == null) {
            this.split();
            float[][] gr = this.groups();
            float boltR = seam(gr[0], 0.2F, 0.42F);
            float ringR = seam(gr[0], 0.52F, 0.86F);
            this.boltR = boltR;
            this.ringR = ringR;
            List<List<Float>> face = new ArrayList<>();
            List<List<Float>> part = new ArrayList<>();
            List<List<Float>> glow = new ArrayList<>();

            for (int i = 0; i < 5; i++) {
                face.add(new ArrayList<>());
                part.add(new ArrayList<>());
                glow.add(new ArrayList<>());
            }

            for (int g = 0; g < 2; g++) {
                float[] d = gr[g];

                for (int q = 0; q < d.length; q += 32) {
                    int dst = 2;
                    if (g == 0) {
                        float r = 0.0F;

                        for (int v = 0; v < 4; v++) {
                            int o = q + v * 8;
                            r += (float)Math.sqrt((double)(d[o] * d[o] + d[o + 2] * d[o + 2]));
                        }

                        r /= 4.0F;
                        dst = r < boltR ? 0 : (r < ringR ? 1 : 2);
                    }

                    boolean wall = g == 0 && Math.abs(d[q + 6]) < 0.2F;
                    float wallTop = -9.0F;
                    if (wall && dst != 2) {
                        for (int v = 0; v < 4; v++) {
                            wallTop = Math.max(wallTop, d[q + v * 8 + 1]);
                        }
                    }

                    for (int k = 0; k < 32; k++) {
                        float val = d[q + k];
                        if (wall && dst != 2 && k % 8 == 1) {
                            val = Math.max(val, wallTop - 0.1F);
                        }

                        face.get(dst).add(val);
                        if (g == 0) {
                            glow.get(dst).add(val);
                        }
                    }
                }
            }

            for (float f : this.under) {
                part.get(2).add(f);
            }

            String[] st = BeyPart.stock(Stock22.base(this.kind));
            BeyPart stockTip = BeyPart.get(st[4]);
            float tipTop = stockTip == null ? 0.36F : PartLathe.tipTop(stockTip.tip());
            float[] l = this.lathe;

            for (int q = 0; q < l.length; q += 32) {
                float y = 0.0F;

                for (int v = 0; v < 4; v++) {
                    y += l[q + v * 8 + 1];
                }

                int dstx = y / 4.0F < tipTop ? 4 : 3;

                for (int k = 0; k < 32; k++) {
                    part.get(dstx).add(l[q + k]);
                }
            }

            float[][] fs = new float[5][];
            float[][] ps = new float[5][];
            float[][] gs = new float[5][];

            for (int i = 0; i < 5; i++) {
                gs[i] = toArray(glow.get(i));
                fs[i] = toArray(face.get(i));
                ps[i] = toArray(part.get(i));
            }

            this.partSlices = ps;
            this.glowSlices = gs;
            this.faceSlices = fs;
        }
    }

    public void renderSlice(int slice, PoseStack pose, MultiBufferSource buffers, int light, int overlay, Loadout lo, float gr, float gg, float gb) {
        this.slice();
        boolean stock = lo == null || this.stockBottom(lo);
        if (slice <= 2) {
            float dy = this.lift(lo);
            pose.pushPose();
            pose.translate(0.0F, dy, 0.0F);
            if (slice == 1) {
                emit(pose, buffers.getBuffer(RenderType.entityTranslucent(this.FACE)), this.faceSlices[slice], light, overlay, 1.0F, 1.0F, 1.0F, 0.82F);
            } else {
                emit(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(this.FACE)), this.faceSlices[slice], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (slice == 0 || slice == 1) {
                float[] yr = this.ySpan(slice);
                int[] col = PartLathe.stockColors(this.name.startsWith("common") ? "common" : this.kind);
                if (slice == 0) {
                    PartLathe.body(
                        pose,
                        buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN)),
                        light,
                        overlay,
                        0.0F,
                        this.boltR * 0.97F,
                        Math.max(yr[0] - 0.08F, yr[1] - 0.17F),
                        yr[1] - 0.012F,
                        col[0],
                        col[1],
                        1.0F,
                        0
                    );
                } else {
                    PartLathe.body(
                        pose,
                        buffers.getBuffer(RenderType.entityTranslucent(PLAIN)),
                        light,
                        overlay,
                        this.boltR,
                        this.ringR * 0.98F,
                        yr[0] - 0.08F,
                        (yr[0] + yr[1]) * 0.5F,
                        col[0],
                        col[1],
                        0.55F,
                        3
                    );
                }
            }

            if (slice == 0) {
                this.split();
                PartLathe.shaft(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN)), light, overlay, this.wheelBottom - 0.3F, this.TOP_Y - 0.12F);
            }

            if (this.partSlices[slice].length > 0) {
                emit(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(this.PARTS)), this.partSlices[slice], light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (gr > 0.003F || gg > 0.003F || gb > 0.003F) {
                emit(pose, buffers.getBuffer(RenderType.eyes(this.GLOW)), this.glowSlices[slice], 15728880, OverlayTexture.NO_OVERLAY, gr, gg, gb, 1.0F);
            }

            pose.popPose();
        } else if (stock && lo == null) {
            this.stockLathe(pose, buffers, light, overlay, Loadout.stock(Stock22.base(this.kind)), slice == 3);
        } else if (stock) {
            this.stockLathe(pose, buffers, light, overlay, lo, slice == 3);
        } else if (slice == 3) {
            PartLathe.renderTrack(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN)), light, overlay, lo);
        } else {
            PartLathe.renderTip(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN)), light, overlay, lo);
        }
    }

    public static BeyMesh deltaMesh(BeyMesh var0, BeybladeEntity var1) {
        if (var0 == VARIARES && var1 instanceof VariaresEntity var2 && var2.deltaStock()) {
            if (var2.getMode() == 1) {
                if (ball == null) {
                    ball = new BeyMesh("variares_ball", "variares_ball", 1.12F, 1.28F, 0.94F);
                }

                return ball;
            }

            if (var2.getMode() == 2) {
                if (sharp == null) {
                    sharp = new BeyMesh("variares_sharp", "variares_sharp", 1.12F, 1.28F, 0.94F);
                }

                return sharp;
            }
        }

        return var0;
    }

    private static String faceKey(String var0, String var1) {
        return !var1.startsWith("rush_") && !var1.startsWith("drift_") ? var0 : var1;
    }

    private BeyMesh turning(float var1) {
        if (var1 >= 0.47F) {
            if (this.rushCache == null) {
                this.rushCache = new BeyMesh(this.kind, "rush_" + this.kind, this.TOP_Y, this.HEIGHT, this.ghostHalf);
            }

            return this.rushCache;
        } else if (var1 > 0.135F) {
            if (this.driftCache == null) {
                this.driftCache = new BeyMesh(this.kind, "drift_" + this.kind, this.TOP_Y, this.HEIGHT, this.ghostHalf);
            }

            return this.driftCache;
        } else {
            return this;
        }
    }

    public static void sweep(BeyRig var0) {
        if (var0.state == 0 && var0.mesh != null) {
            var0.mesh = var0.mesh.turning(var0.ratio);
        }
    }
}
