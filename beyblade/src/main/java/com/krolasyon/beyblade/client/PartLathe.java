package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.parts.BeyPart;
import com.krolasyon.beyblade.parts.Loadout;
import com.krolasyon.beyblade.parts.PartType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class PartLathe {
    private static final int SEG = 36;
    private static final float PER_TENTH_MM = 0.0034482758F;
    private static final float WIDE_PARTS = 0.9F;
    private static float WIDE = 0.9F;
    private static float alpha = 1.0F;
    private static int tint;
    private static int tint2;
    private static final float HEX = 0.44F;

    public static int[] stockColors(String kind) {
        return switch (kind) {
            case "ldrago" -> new int[]{3948190, 6975448};
            case "lightning" -> new int[]{2379976, 8364272};
            case "pegasus" -> new int[]{3111128, 13838394};
            case "leone" -> new int[]{3050566, 15790312};
            case "eagle" -> new int[]{8013240, 15787770};
            case "tempo" -> new int[]{10134448, 16053492};
            case "variares" -> new int[]{11876910, 15590352};
            case "beffal" -> new int[]{9060272, 15915263};
            case "libra" -> new int[]{8366138, 15986642};
            default -> new int[]{5923184, 14212324};
        };
    }

    private PartLathe() {
    }

    public static float tipTop(BeyPart.Tip t) {
        return switch (t) {
            case FINAL_DRIVE, FINAL_SURVIVE -> 0.42F;
            case WIDE_DEFENSE, ETERNAL_WIDE_DEFENSE, WIDE_BALL, WIDE_FLAT, WIDE_SEMI_FLAT, GRAVITY_BALL, RUBBER_DEFENSE_FLAT -> 0.38F;
            case BEARING_DRIVE -> 0.4F;
            default -> 0.36F;
        };
    }

    public static float trackHeight(BeyPart track) {
        return track == null ? 0.0F : (float)track.height() * 0.0034482758F;
    }

    public static float wheelBottom(Loadout lo) {
        BeyPart tip = lo.get(PartType.TIP);
        return (tip == null ? 0.05F : tipTop(tip.tip())) + trackHeight(lo.get(PartType.TRACK));
    }

    private static List<PartLathe.P> tipProfile(BeyPart.Tip t, float top) {
        List<PartLathe.P> p = new ArrayList<>();
        p.add(new PartLathe.P(0.08F, top, false));
        p.add(new PartLathe.P(0.3F, top, false, 3, 0.09F));
        p.add(new PartLathe.P(0.31F, top - 0.035F, true, 3, 0.09F));
        p.add(new PartLathe.P(0.3F, top - 0.06F, false, 3, 0.05F));
        switch (t) {
            case FINAL_DRIVE:
            case FINAL_SURVIVE:
                p.add(new PartLathe.P(0.36F, top - 0.02F, false));
                p.add(new PartLathe.P(0.38F, top - 0.12F, false));
                p.add(new PartLathe.P(0.36F, top - 0.2F, false));
                p.add(new PartLathe.P(0.22F, 0.1F, true));
                p.add(new PartLathe.P(t == BeyPart.Tip.FINAL_DRIVE ? 0.16F : 0.08F, 0.01F, true));
                break;
            case WIDE_DEFENSE:
            case ETERNAL_WIDE_DEFENSE:
                p.add(new PartLathe.P(0.42F, top - 0.08F, false));
                p.add(new PartLathe.P(t == BeyPart.Tip.ETERNAL_WIDE_DEFENSE ? 0.46F : 0.44F, top - 0.16F, false));
                p.add(new PartLathe.P(0.32F, 0.1F, true));
                p.add(new PartLathe.P(0.1F, 0.01F, true));
                break;
            case WIDE_BALL:
            case BALL:
                float w = t == BeyPart.Tip.WIDE_BALL ? 0.4F : 0.31F;
                p.add(new PartLathe.P(w, top - 0.1F, false));

                for (int i = 1; i <= 4; i++) {
                    double a = (double)i / 4.0 * Math.PI / 2.0;
                    float y = (float)((double)(top - 0.1F) * Math.cos(a));
                    p.add(new PartLathe.P((float)((double)w * Math.cos(a * 0.85)) * 0.95F, y, i >= 2));
                }
                break;
            case WIDE_FLAT:
                p.add(new PartLathe.P(0.42F, top - 0.08F, false));
                p.add(new PartLathe.P(0.42F, 0.12F, false));
                p.add(new PartLathe.P(0.33F, 0.03F, true));
                p.add(new PartLathe.P(0.3F, 0.0F, true));
                break;
            case WIDE_SEMI_FLAT:
                p.add(new PartLathe.P(0.42F, top - 0.08F, false));
                p.add(new PartLathe.P(0.38F, 0.14F, false));
                p.add(new PartLathe.P(0.22F, 0.03F, true));
                p.add(new PartLathe.P(0.16F, 0.0F, true));
                break;
            case GRAVITY_BALL:
            case RUBBER_BALL:
            case METAL_BALL:
                float bw = t == BeyPart.Tip.GRAVITY_BALL ? 0.36F : 0.31F;
                p.add(new PartLathe.P(bw, top - 0.1F, t == BeyPart.Tip.METAL_BALL));

                for (int i = 1; i <= 5; i++) {
                    double a = (double)i / 5.0 * Math.PI / 2.0;
                    float y = (float)((double)(top - 0.1F) * Math.cos(a));
                    p.add(new PartLathe.P((float)((double)bw * Math.cos(a * 0.85)) * 0.95F, y, i >= 2 || t == BeyPart.Tip.METAL_BALL));
                }
                break;
            case RUBBER_DEFENSE_FLAT:
                p.add(new PartLathe.P(0.34F, top - 0.08F, false));
                p.add(new PartLathe.P(0.34F, 0.18F, false));
                p.add(new PartLathe.P(0.26F, 0.06F, true));
                p.add(new PartLathe.P(0.22F, 0.0F, true));
                break;
            case BEARING_DRIVE:
                p.add(new PartLathe.P(0.3F, top - 0.08F, false));
                p.add(new PartLathe.P(0.3F, 0.2F, false));
                p.add(new PartLathe.P(0.22F, 0.17F, true));
                p.add(new PartLathe.P(0.2F, 0.13F, true));
                p.add(new PartLathe.P(0.12F, 0.06F, false));
                p.add(new PartLathe.P(0.03F, 0.008F, true));
                break;
            case FLAT:
            case METAL_FLAT:
            case EXTREME_FLAT:
                float c = t.contact;
                p.add(new PartLathe.P(0.31F, top - 0.08F, false));
                p.add(new PartLathe.P(0.31F, 0.12F, false));
                p.add(new PartLathe.P(c + 0.03F, 0.03F, true));
                p.add(new PartLathe.P(c, 0.0F, true));
                break;
            case RUBBER_FLAT:
            case RUBBER_SEMI_FLAT:
                p.add(new PartLathe.P(0.31F, top - 0.08F, false));
                p.add(new PartLathe.P(0.31F, 0.16F, false));
                p.add(new PartLathe.P(t.contact + 0.06F, 0.12F, true));
                p.add(new PartLathe.P(t.contact + 0.04F, 0.02F, true));
                p.add(new PartLathe.P(t.contact, 0.0F, true));
                break;
            case SEMI_FLAT:
                p.add(new PartLathe.P(0.3F, top - 0.08F, false));
                p.add(new PartLathe.P(0.28F, 0.14F, false));
                p.add(new PartLathe.P(0.16F, 0.03F, true));
                p.add(new PartLathe.P(t.contact, 0.0F, true));
                break;
            case SHARP:
            case ETERNAL_SHARP:
            case COAT_SHARP:
                p.add(new PartLathe.P(0.3F, top - 0.08F, false));
                p.add(new PartLathe.P(0.27F, 0.17F, false));
                p.add(new PartLathe.P(0.12F, 0.06F, true));
                p.add(new PartLathe.P(0.03F, 0.008F, true));
                break;
            case DEFENSE:
                p.add(new PartLathe.P(0.34F, top - 0.08F, false));
                p.add(new PartLathe.P(0.34F, 0.18F, false));
                p.add(new PartLathe.P(0.22F, 0.06F, true));
                p.add(new PartLathe.P(0.06F, 0.005F, true));
                break;
            case HOLE_FLAT:
                p.add(new PartLathe.P(0.31F, top - 0.08F, false));
                p.add(new PartLathe.P(0.31F, 0.12F, false));
                p.add(new PartLathe.P(0.23F, 0.03F, true));
                p.add(new PartLathe.P(0.2F, 0.0F, true));
                p.add(new PartLathe.P(0.1F, 0.0F, true));
                p.add(new PartLathe.P(0.08F, 0.05F, false));
                p.add(new PartLathe.P(0.0F, 0.05F, false));
                break;
            case RUBBER_SHARP:
            case METAL_SHARP:
                p.add(new PartLathe.P(0.3F, top - 0.08F, false));
                p.add(new PartLathe.P(0.27F, 0.19F, t == BeyPart.Tip.METAL_SHARP));
                p.add(new PartLathe.P(0.14F, 0.07F, true));
                p.add(new PartLathe.P(0.04F, 0.01F, true));
                break;
            case LEFT_RUBBER_FLAT:
                p.add(new PartLathe.P(0.31F, top - 0.08F, false));
                p.add(new PartLathe.P(0.31F, 0.16F, false));
                p.add(new PartLathe.P(t.contact + 0.06F, 0.12F, true));
                p.add(new PartLathe.P(t.contact + 0.04F, 0.02F, true));
                p.add(new PartLathe.P(t.contact, 0.0F, true));
                break;
            case SEMI_DEFENSE:
                p.add(new PartLathe.P(0.34F, top - 0.08F, false));
                p.add(new PartLathe.P(0.32F, 0.16F, false));
                p.add(new PartLathe.P(0.2F, 0.05F, true));
                p.add(new PartLathe.P(0.1F, 0.0F, true));
                break;
            case DEFENSE_SHARP:
                p.add(new PartLathe.P(0.34F, top - 0.08F, false));
                p.add(new PartLathe.P(0.34F, 0.18F, false));
                p.add(new PartLathe.P(0.14F, 0.07F, true));
                p.add(new PartLathe.P(0.04F, 0.008F, true));
                break;
            case QUAKE:
                p.add(new PartLathe.P(0.31F, top - 0.08F, false));
                p.add(new PartLathe.P(0.31F, 0.14F, false));
                p.add(new PartLathe.P(0.24F, 0.05F, true));
                p.add(new PartLathe.P(0.2F, 0.0F, true));
                p.add(new PartLathe.P(0.14F, 0.035F, true));
                p.add(new PartLathe.P(0.08F, 0.0F, true));
                break;
            default:
                p.add(new PartLathe.P(0.3F, top - 0.08F, false));
                p.add(new PartLathe.P(0.1F, 0.02F, true));
        }

        p.add(new PartLathe.P(0.0F, 0.0F, true));
        return p;
    }

    private static List<PartLathe.P> trackProfile(BeyPart track, float bottom, float top) {
        List<PartLathe.P> p = new ArrayList<>();
        p.add(new PartLathe.P(0.1F, top, true));
        p.add(new PartLathe.P(0.4F, top, false, 3, 0.1F));
        p.add(new PartLathe.P(0.4F, top - 0.045F, false, 3, 0.1F));
        p.add(new PartLathe.P(0.44F, top - 0.055F, true));
        p.add(new PartLathe.P(0.44F, top - 0.085F, true));
        p.add(new PartLathe.P(0.29F, top - 0.095F, false, 12, 0.045F));
        float h = top - bottom;
        float fr = 0.0F;
        float fy = 0.0F;
        float ft = 0.04F;
        switch (track.trait()) {
            case BOOST_DISK:
                fr = 0.52F;
                fy = 0.35F;
                ft = 0.06F;
                break;
            case CLAW:
                fr = 0.42F;
                fy = 0.6F;
                break;
            case WING:
                fr = 0.46F;
                fy = 0.45F;
                ft = 0.025F;
                break;
            case UPPER_WING:
                fr = 0.46F;
                fy = 0.75F;
                ft = 0.03F;
                break;
            case TORNADO:
                fr = 0.36F;
                fy = 0.5F;
                ft = 0.06F;
                break;
            case DEFENSE_RING:
                fr = 0.44F;
                fy = 0.22F;
                ft = 0.05F;
                break;
            case RUBBER_RING:
                fr = 0.34F;
                fy = 0.5F;
                ft = 0.08F;
                break;
            case TWIN_HEIGHT:
                fr = 0.36F;
                fy = 0.65F;
                ft = 0.04F;
                break;
            case GRAVITY:
                fr = 0.3F;
                fy = 0.5F;
                ft = 0.2F;
        }

        if (fr > 0.0F && h > 0.2F) {
            float yc = bottom + h * fy;
            p.add(new PartLathe.P(0.29F, yc + ft / 2.0F + 0.03F, false, 12, 0.045F));
            p.add(new PartLathe.P(fr, yc + ft / 2.0F, true));
            p.add(new PartLathe.P(fr, yc - ft / 2.0F, true));
            p.add(new PartLathe.P(0.29F, yc - ft / 2.0F - 0.03F, false, 12, 0.045F));
        }

        p.add(new PartLathe.P(0.29F, bottom + 0.07F, false, 12, 0.045F));
        p.add(new PartLathe.P(0.33F, bottom + 0.05F, false, 3, 0.07F));
        p.add(new PartLathe.P(0.33F, bottom, false, 3, 0.07F));
        p.add(new PartLathe.P(0.1F, bottom, false));
        return p;
    }

    private static List<PartLathe.P> stockTrackProfile(float bottom, float top) {
        List<PartLathe.P> p = new ArrayList<>();
        float h = top - bottom;
        p.add(new PartLathe.P(0.1F, top, true));
        p.add(new PartLathe.P(0.4048F, top, true, -6, 0.0F));
        p.add(new PartLathe.P(0.44F, top - 0.02F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.44F, top - 0.05F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.4136F, top - 0.055F, false, -6, 0.0F));
        float g = bottom + h * 0.45F;
        p.add(new PartLathe.P(0.4136F, g + 0.025F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.3784F, g + 0.012F, true, -6, 0.0F));
        p.add(new PartLathe.P(0.3784F, g - 0.012F, true, -6, 0.0F));
        p.add(new PartLathe.P(0.4136F, g - 0.025F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.4136F, bottom + 0.02F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.3872F, bottom, false, -6, 0.0F));
        p.add(new PartLathe.P(0.1F, bottom, false));
        return p;
    }

    private static List<PartLathe.P> stockTipProfile(BeyPart.Tip t, float top) {
        List<PartLathe.P> lower = tipProfile(t, top);
        List<PartLathe.P> p = new ArrayList<>();
        p.add(new PartLathe.P(0.08F, top, false));
        p.add(new PartLathe.P(0.3872F, top, false, -6, 0.0F));
        p.add(new PartLathe.P(0.4136F, top - 0.015F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.4136F, top - 0.06F, false, -6, 0.0F));
        p.add(new PartLathe.P(0.352F, top - 0.08F, false, -6, 0.0F));

        for (int i = 4; i < lower.size(); i++) {
            PartLathe.P q = lower.get(i);
            if (!(q.y() >= top - 0.08F)) {
                p.add(new PartLathe.P(Math.min(q.r(), 0.352F), q.y(), q.accent(), q.lobes(), q.amp()));
            }
        }

        return p;
    }

    private static PartLathe.Pt c(float r, float y) {
        return new PartLathe.Pt(r, y, false, 0, 0.0F);
    }

    private static PartLathe.Pt a(float r, float y) {
        return new PartLathe.Pt(r, y, true, 0, 0.0F);
    }

    private static PartLathe.Pt h(float r, float y, boolean acc) {
        return new PartLathe.Pt(r, y, acc, -6, 0.0F);
    }

    private static PartLathe.Pt n(float r, float y, boolean acc, int lobes, float amp) {
        return new PartLathe.Pt(r, y, acc, lobes, amp);
    }

    private static PartLathe.Pt[] kindTrack(String kind) {
        return switch (kind) {
            case "pegasus" -> new PartLathe.Pt[]{
            a(0.0F, 8.0F),
            h(4.6F, 8.0F, true),
            h(4.6F, 7.2F, true),
            h(7.2F, 7.2F, false),
            h(7.2F, 4.1F, false),
            h(6.8F, 4.0F, true),
            h(6.8F, 3.5F, true),
            h(7.2F, 3.4F, false),
            h(7.2F, 0.2F, false),
            h(6.8F, 0.0F, false),
            c(0.0F, 0.0F)
        };
            case "ldrago" -> new PartLathe.Pt[]{
            c(0.0F, 11.0F),
            c(8.6F, 11.0F),
            c(8.6F, 4.8F),
            n(8.6F, 4.8F, false, 8, 0.07F),
            n(8.6F, 3.6F, true, 8, 0.07F),
            c(6.0F, 1.2F),
            c(5.4F, 0.0F),
            c(0.0F, 0.0F)
        };
            case "lightning" -> new PartLathe.Pt[]{
            a(0.0F, 8.0F), h(4.8F, 8.0F, true), h(4.8F, 7.2F, true), c(4.4F, 7.0F), c(4.4F, 1.6F), a(5.6F, 1.4F), a(5.6F, 0.4F), c(4.6F, 0.0F), c(0.0F, 0.0F)
        };
            case "leone", "variares" -> new PartLathe.Pt[]{
            a(0.0F, 8.0F),
            h(5.4F, 8.0F, true),
            h(5.4F, 7.2F, true),
            c(4.2F, 7.2F),
            c(4.2F, 5.2F),
            a(6.2F, 5.2F),
            a(6.4F, 4.7F),
            a(6.2F, 4.2F),
            c(4.2F, 4.2F),
            c(4.2F, 0.0F),
            c(0.0F, 0.0F)
        };
            case "eagle", "tempo" -> new PartLathe.Pt[]{
            a(0.0F, 8.0F),
            h(5.4F, 8.0F, true),
            h(5.4F, 7.2F, true),
            c(4.2F, 7.2F),
            c(4.2F, 5.0F),
            a(6.4F, 5.0F),
            a(6.4F, 4.0F),
            c(4.2F, 4.0F),
            c(4.2F, 0.0F),
            c(0.0F, 0.0F)
        };
            case "beffal" -> new PartLathe.Pt[]{a(0.0F, 8.0F), h(5.4F, 8.0F, true), h(5.4F, 7.2F, true), c(4.2F, 7.2F), c(4.2F, 0.0F), c(0.0F, 0.0F)};
            case "libra" -> new PartLathe.Pt[]{
            a(0.0F, 8.0F),
            h(5.2F, 8.0F, true),
            h(5.2F, 7.0F, true),
            c(4.4F, 7.0F),
            c(4.4F, 4.9F),
            n(8.6F, 4.6F, false, 8, 0.07F),
            n(8.6F, 3.6F, true, 8, 0.07F),
            c(5.6F, 1.0F),
            c(4.4F, 1.0F),
            c(4.4F, 0.0F),
            c(0.0F, 0.0F)
        };
            default -> null;
        };
    }

    private static PartLathe.Pt[] kindTip(String kind) {
        return switch (kind) {
            case "pegasus" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F), h(7.2F, 6.0F, false), h(7.2F, 4.6F, false), c(5.4F, 4.4F), c(5.4F, 2.6F), a(4.8F, 2.6F), a(4.8F, 0.7F), a(3.9F, 0.1F), a(0.0F, 0.0F)
        };
            case "ldrago" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F), c(5.4F, 6.0F), c(5.2F, 3.4F), c(4.4F, 3.3F), c(4.4F, 2.2F), a(3.0F, 2.2F), a(1.5F, 1.0F), a(0.5F, 0.2F), a(0.0F, 0.0F)
        };
            case "lightning" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F),
            c(5.4F, 6.0F),
            c(5.2F, 3.6F),
            c(4.6F, 3.4F),
            c(4.4F, 1.8F),
            a(4.6F, 1.6F),
            a(4.6F, 0.3F),
            a(4.2F, 0.0F),
            a(1.8F, 0.0F),
            a(1.6F, 0.9F),
            a(0.0F, 0.9F)
        };
            case "leone", "variares" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F),
            c(6.0F, 6.0F),
            c(6.0F, 4.9F),
            c(7.2F, 4.6F),
            c(7.0F, 3.4F),
            c(6.3F, 2.3F),
            c(5.0F, 1.2F),
            a(3.2F, 0.4F),
            a(1.6F, 0.05F),
            a(0.0F, 0.0F)
        };
            case "eagle", "tempo" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F),
            c(5.2F, 6.0F),
            c(5.2F, 4.4F),
            a(7.6F, 4.4F),
            a(7.6F, 3.0F),
            c(6.0F, 3.0F),
            c(3.0F, 0.8F),
            a(1.0F, 0.6F),
            a(0.3F, 0.0F),
            a(0.0F, 0.0F)
        };
            case "beffal" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F),
            c(5.2F, 6.0F),
            c(5.2F, 4.4F),
            a(8.2F, 4.4F),
            a(8.2F, 3.0F),
            c(6.4F, 3.0F),
            c(3.0F, 0.8F),
            a(1.0F, 0.6F),
            a(0.3F, 0.0F),
            a(0.0F, 0.0F)
        };
            case "libra" -> new PartLathe.Pt[]{
            c(0.0F, 6.0F), c(4.6F, 6.0F), c(4.6F, 3.4F), c(3.8F, 3.3F), c(3.8F, 2.2F), a(2.8F, 2.2F), a(1.4F, 1.0F), a(0.5F, 0.2F), a(0.0F, 0.0F)
        };
            default -> null;
        };
    }

    private static int[] kindColors(String kind) {
        return switch (kind) {
            case "pegasus" -> new int[]{3972070, 2780592, 3972070, 13838906};
            case "ldrago" -> new int[]{3948190, 12068398, 3027072, 13119546};
            case "lightning" -> new int[]{2379976, 8825076, 1981066, 3496136};
            case "leone" -> new int[]{13227734, 15790834, 4173397, 2915901};
            case "variares" -> new int[]{11876910, 15590352, 15590352, 13219992};
            case "eagle" -> new int[]{8013240, 14272752, 8013240, 14272752};
            case "tempo" -> new int[]{10134448, 15790837, 10134448, 15790837};
            case "beffal" -> new int[]{9060272, 15915263, 9060272, 15915263};
            case "libra" -> new int[]{5133148, 3159098, 12173257, 14696588};
            default -> null;
        };
    }

    public static boolean renderKind(PoseStack pose, VertexConsumer vc, int light, int overlay, String kind, boolean track, float y0, float y1) {
        PartLathe.Pt[] pts = track ? kindTrack(kind) : kindTip(kind);
        int[] cl = kindColors(kind);
        if (pts != null && cl != null) {
            float ph = track ? 8.0F : 6.0F;
            List<PartLathe.P> p = new ArrayList<>();

            for (PartLathe.Pt q : pts) {
                p.add(new PartLathe.P(q.r / 16.0F, y0 + (y1 - y0) * q.y / ph, q.acc, q.lobes, q.amp));
            }

            int col = track ? cl[0] : cl[2];
            int acc = track ? cl[1] : cl[3];
            WIDE = 1.0F;
            lathe(pose, vc, light, overlay, p, col, acc);
            float k = (y1 - y0) / ph;
            if (track && kind.equals("pegasus")) {
                for (int i = 0; i < 3; i++) {
                    box(pose, vc, light, overlay, (Math.PI / 6) + (double)i * Math.PI * 2.0 / 3.0, 0.35F, 0.48125F, y0 + 0.6F * k, y0 + 3.0F * k, 0.1F, col);
                }
            } else if (track && kind.equals("beffal")) {
                for (int i = 0; i < 3; i++) {
                    box(pose, vc, light, overlay, (double)i * Math.PI * 2.0 / 3.0, 0.25F, 0.5375F, y0 + 5.0F * k, y0 + 6.2F * k, 0.09375F, acc);
                }
            }

            WIDE = 0.9F;
            return true;
        } else {
            return false;
        }
    }

    public static void renderStock(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo, boolean track, int[] col) {
        tint = col[0];
        tint2 = col[1];
        BeyPart tip = lo.get(PartType.TIP);
        float bottom = tip == null ? 0.05F : tipTop(tip.tip());
        if (track) {
            BeyPart tr = lo.get(PartType.TRACK);
            if (tr != null) {
                int dark = (col[0] >> 16 & 0xFF) * 3 / 5 << 16 | (col[0] >> 8 & 0xFF) * 3 / 5 << 8 | (col[0] & 0xFF) * 3 / 5;
                tint2 = dark;
                lathe(pose, vc, light, overlay, stockTrackProfile(bottom, bottom + trackHeight(tr)), col[0], dark);
            }
        } else if (tip != null) {
            lathe(pose, vc, light, overlay, stockTipProfile(tip.tip(), bottom), col[0], col[1], tip.tip().rubber());
        }

        tint = 0;
        tint2 = 0;
    }

    public static void renderTrack(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo) {
        BeyPart tip = lo.get(PartType.TIP);
        BeyPart track = lo.get(PartType.TRACK);
        float bottom = tip == null ? 0.05F : tipTop(tip.tip());
        if (track != null) {
            float top = bottom + trackHeight(track);
            lathe(pose, vc, light, overlay, trackProfile(track, bottom, top), track.color(), track.color2());

            for (int k = 0; k < 3; k++) {
                double th = (Math.PI / 3) + (double)k * Math.PI * 2.0 / 3.0;
                box(pose, vc, light, overlay, th, 0.27F, 0.335F, bottom + 0.08F, top - 0.1F, 0.035F, pick(true, track.color(), track.color2()));
                box(pose, vc, light, overlay, th - (Math.PI / 3), 0.24F, 0.34F, top - 0.005F, top + 0.045F, 0.05F, pick(false, track.color(), track.color2()));
            }
        }
    }

    private static int pick(boolean accent, int col, int acc) {
        return tint != 0 ? (accent ? tint2 : tint) : (accent ? acc : col);
    }

    private static void box(PoseStack pose, VertexConsumer vc, int light, int overlay, double th, float r0, float r1, float y0, float y1, float w, int c) {
        if (!(y1 <= y0)) {
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            float cr = (float)(c >> 16 & 0xFF) / 255.0F;
            float cg = (float)(c >> 8 & 0xFF) / 255.0F;
            float cb = (float)(c & 0xFF) / 255.0F;
            float ox = (float)Math.cos(th);
            float oz = (float)Math.sin(th);
            float sx = -oz;
            float sz = ox;
            r0 *= WIDE;
            r1 *= WIDE;
            w *= WIDE;
            float[][][] faces = new float[][][]{
                {{r1, -w, y0}, {r1, -w, y1}, {r1, w, y1}, {r1, w, y0}},
                {{r0, w, y0}, {r0, w, y1}, {r0, -w, y1}, {r0, -w, y0}},
                {{r0, -w, y0}, {r0, -w, y1}, {r1, -w, y1}, {r1, -w, y0}},
                {{r1, w, y0}, {r1, w, y1}, {r0, w, y1}, {r0, w, y0}},
                {{r0, -w, y1}, {r0, w, y1}, {r1, w, y1}, {r1, -w, y1}},
                {{r0, w, y0}, {r0, -w, y0}, {r1, -w, y0}, {r1, w, y0}}
            };
            float[][] nrm = new float[][]{{ox, 0.0F, oz}, {-ox, 0.0F, -oz}, {-sx, 0.0F, -ox}, {sx, 0.0F, ox}, {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}};
            float[] shade = new float[]{0.95F, 0.6F, 0.8F, 0.8F, 1.0F, 0.55F};

            for (int i = 0; i < 6; i++) {
                for (float[] v : faces[i]) {
                    float x = ox * v[0] + sx * v[1];
                    float z = oz * v[0] + sz * v[1];
                    VClient.vertex(
                        vc, m, n, x, v[2], z, cr * shade[i], cg * shade[i], cb * shade[i], 1.0F, 0.5F, 0.5F, overlay, light, nrm[i][0], nrm[i][1], nrm[i][2]
                    );
                }
            }
        }
    }

    public static void renderTip(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo) {
        BeyPart tip = lo.get(PartType.TIP);
        if (tip != null) {
            float top = tipTop(tip.tip());
            lathe(pose, vc, light, overlay, tipProfile(tip.tip(), top), tip.color(), tip.color2(), tip.tip().rubber());

            for (int k = 0; k < 3; k++) {
                box(
                    pose,
                    vc,
                    light,
                    overlay,
                    (double)k * Math.PI * 2.0 / 3.0,
                    0.28F,
                    0.36F,
                    top - 0.05F,
                    top - 0.012F,
                    0.045F,
                    pick(true, tip.color(), tip.color2())
                );
            }
        }
    }

    public static void body(
        PoseStack pose, VertexConsumer vc, int light, int overlay, float r0, float r1, float y0, float y1, int col, int acc, float a, int lobes
    ) {
        WIDE = 1.0F;
        alpha = a;
        List<PartLathe.P> p = new ArrayList<>();
        float amp = lobes == 0 ? 0.0F : 0.06F;
        p.add(new PartLathe.P(r0, y1, false));
        p.add(new PartLathe.P(r1, y1, false, lobes, amp));
        p.add(new PartLathe.P(r1, y0 + (y1 - y0) * 0.3F, true, lobes, amp));
        p.add(new PartLathe.P(r1 * 0.96F, y0, true, lobes, amp));
        p.add(new PartLathe.P(r0, y0, false));
        if (r0 > 0.0F) {
            p.add(new PartLathe.P(r0, y1, false));
        }

        lathe(pose, vc, light, overlay, p, col, acc);
        WIDE = 0.9F;
        alpha = 1.0F;
    }

    public static void shaft(PoseStack pose, VertexConsumer vc, int light, int overlay, float y0, float y1) {
        List<PartLathe.P> p = new ArrayList<>();
        p.add(new PartLathe.P(0.0F, y1, false));
        p.add(new PartLathe.P(0.075F, y1, false));

        for (float y = y1 - 0.02F; y > y0 + 0.02F; y -= 0.04F) {
            p.add(new PartLathe.P(0.06F, y, false));
            p.add(new PartLathe.P(0.075F, y - 0.02F, true));
        }

        p.add(new PartLathe.P(0.05F, y0, false));
        p.add(new PartLathe.P(0.0F, y0, false));
        lathe(pose, vc, light, overlay, p, 12173257, 9212572);
    }

    public static void render(PoseStack pose, VertexConsumer vc, int light, int overlay, Loadout lo) {
        BeyPart tip = lo.get(PartType.TIP);
        BeyPart track = lo.get(PartType.TRACK);
        float bottom = tip == null ? 0.05F : tipTop(tip.tip());
        if (track != null) {
            lathe(pose, vc, light, overlay, trackProfile(track, bottom, bottom + trackHeight(track)), track.color(), track.color2());
        }

        if (tip != null) {
            lathe(pose, vc, light, overlay, tipProfile(tip.tip(), bottom), tip.color(), tip.color2());
        }
    }

    private static void lathe(PoseStack pose, VertexConsumer vc, int light, int overlay, List<PartLathe.P> prof, int col, int accent) {
        lathe(pose, vc, light, overlay, prof, col, accent, false);
    }

    private static void lathe(PoseStack pose, VertexConsumer vc, int light, int overlay, List<PartLathe.P> prof, int col, int accent, boolean rubber) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        for (int k = 0; k < prof.size() - 1; k++) {
            PartLathe.P a = prof.get(k);
            PartLathe.P b = prof.get(k + 1);
            int c = tint != 0 ? (b.accent ? tint2 : tint) : (b.accent ? accent : col);
            float cr = (float)(c >> 16 & 0xFF) / 255.0F;
            float cg = (float)(c >> 8 & 0xFF) / 255.0F;
            float cb = (float)(c & 0xFF) / 255.0F;
            float dr = (b.r - a.r) * WIDE;
            boolean lobed = a.lobes != 0 || b.lobes != 0;
            boolean flat = a.lobes < 0 || b.lobes < 0;
            float dy = b.y - a.y;
            int segs = flat ? 48 : (lobed ? 96 : 48);
            float fx = 0.0F;
            float fz = 0.0F;

            for (int i = 0; i < segs; i++) {
                double t0 = (Math.PI * 2) * (double)i / (double)segs;
                double t1 = (Math.PI * 2) * (double)(i + 1) / (double)segs;
                float[][] q = new float[][]{
                    {a.at(t0), a.y, (float)t0, 0.0F}, {b.at(t0), b.y, (float)t0, 1.0F}, {b.at(t1), b.y, (float)t1, 1.0F}, {a.at(t1), a.y, (float)t1, 0.0F}
                };
                if (flat) {
                    double tm = (t0 + t1) * 0.5;
                    double seg = Math.PI / 3;
                    tm = Math.floor(tm / seg) * seg + seg / 2.0;
                    fx = (float)Math.cos(tm);
                    fz = (float)Math.sin(tm);
                }

                for (float[] v : q) {
                    float cos = flat ? fx : (float)Math.cos((double)v[2]);
                    float sin = flat ? fz : (float)Math.sin((double)v[2]);
                    float nx = -dy * cos;
                    float ny = dr;
                    float nz = -dy * sin;
                    float len = (float)Math.sqrt((double)(nx * nx + dr * dr + nz * nz));
                    if (len < 1.0E-5F) {
                        nx = 0.0F;
                        ny = -1.0F;
                        nz = 0.0F;
                        len = 1.0F;
                    }

                    float shade = rubber && b.accent
                        ? 0.62F + 0.1F * (float)Math.sin((double)(v[2] * 18.0F))
                        : (
                            flat
                                ? 0.8F + 0.2F * (float)Math.sin(Math.atan2((double)sin, (double)cos) * 2.0 + 0.6)
                                : 0.85F + 0.15F * (float)Math.sin((double)(v[2] * 4.0F))
                        );
                    VClient.vertex(
                        vc,
                        m,
                        n,
                        v[0] * WIDE * (float)Math.cos((double)v[2]),
                        v[1],
                        v[0] * WIDE * (float)Math.sin((double)v[2]),
                        cr * shade,
                        cg * shade,
                        cb * shade,
                        alpha,
                        v[2] / (float) (Math.PI * 2),
                        v[3],
                        overlay,
                        light,
                        nx / len,
                        ny / len,
                        nz / len
                    );
                }
            }
        }
    }

    private static record P(float r, float y, boolean accent, int lobes, float amp) {
        P(float r, float y, boolean accent) {
            this(r, y, accent, 0, 0.0F);
        }

        float at(double th) {
            if (this.lobes < 0) {
                double seg = (Math.PI * 2) / (double)(-this.lobes);
                double f = th - Math.floor(th / seg) * seg - seg / 2.0;
                return this.r * (float)(Math.cos(seg / 2.0) / Math.cos(f));
            } else {
                return this.lobes == 0 ? this.r : this.r * (1.0F + this.amp * (float)Math.cos((double)this.lobes * th));
            }
        }
    }

    private static final class Pt {
        final float r;
        final float y;
        final boolean acc;
        final int lobes;
        final float amp;

        Pt(float r, float y, boolean acc, int lobes, float amp) {
            this.r = r;
            this.y = y;
            this.acc = acc;
            this.lobes = lobes;
            this.amp = amp;
        }
    }
}
