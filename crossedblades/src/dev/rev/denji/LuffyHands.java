package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

final class LuffyHands {
    private static final float SIZE = 0.77F;

    private LuffyHands() {
    }

    private static float ease(float k) {
        k = Mth.clamp(k, 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    private static float blow(float t, float hit, float hold, float end) {
        float snap = Math.min(1.8F, hit * 0.42F);
        if (t < hit - snap) {
            return -ease(t / (hit - snap));
        } else if (t < hit) {
            return -1.0F + 2.0F * (float)Math.pow((double)((t - hit + snap) / snap), 1.6);
        } else if (t < hit + hold) {
            return 1.0F + 0.07F * Mth.sin((t - hit) * 3.0F) * (float)Math.exp((double)(-(t - hit)));
        } else {
            float k = (t - hit - hold) / Math.max(1.0F, end - hit - hold);
            return k >= 1.0F
                ? 0.0F
                : (float)((double)(1.0F - ease(k * 1.7F)) - 0.16 * Math.sin((double)(k * 14.0F)) * Math.exp((double)(-k * 4.0F)) * (double)(1.0F - k));
        }
    }

    // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    static void hands(Rig rig, PoseStack pose, MultiBufferSource out, int light, float partial, String m, float t, float time) {
        BakedGeoModel model = rig.renderer.getGeoModel().getBakedModel(rig.mesh);
        LocalPlayer p = Minecraft.getInstance().player;
        int f = rig.style;
        boolean kata = m.equals("execution") && Kata.is(f);
        char lead = kata ? Kata.limb(f, t) : ' ';
        int limb = kata ? (lead == 'P' ? 0 : "RLKJ".indexOf(lead)) : Reach.limb(f, m);
        float walk = p == null ? 0.0F : Math.min(1.0F, p.walkAnimation.speed(partial));
        float step = p == null ? 0.0F : p.walkAnimation.position(partial) * 0.6662F;
        boolean guard = m.equals("guard") || m.equals("block") || m.equals("parry");
        boolean both = lead == 'P' || m.equals("cross") || !kata && limb < 2 && limb >= 0 && Reach.of(f, m, 0) > 9.0F && Reach.of(f, m, 1) > 9.0F;
        float hit = kata ? (lead == 'B' ? -1.0F : (float)Finale.beats(f)[Finale.nearest(f, t)]) : (float)LuffyView.contact(m);

        float far = switch (m) {
            case "lunge", "wave", "signature", "ultimate" -> 4.6F;
            case "cross" -> 3.6F;
            case "flurry" -> 2.4F;
            case "execution" -> f == 52 || f == 54 ? 2.4F : 3.8F;
            default -> 1.75F;
        };

        float end = switch (m) {
            case "slash1", "slash2" -> 10.0F;
            case "slash3", "lunge", "grip" -> 14.0F;
            case "slash4" -> 12.0F;
            case "counter" -> 16.0F;
            case "smash", "cross" -> 22.0F;
            case "ultimate" -> 40.0F;
            case "burst", "flurry", "signature" -> 24.0F;
            case "execution" -> hit + (f == 59 || f == 55 ? 14.0F : 8.0F);
            default -> 18.0F;
        };
        boolean big = f == 53 || f == 59;
        List<LuffyView.Backup> kept = new ArrayList<>();
        boolean var34 = false /* VF: Semaphore variable */;

        try {
            var34 = true;

            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1.0F : -1.0F;
                float k = 0.0F;
                if (m.equals("flurry") && t < 21.0F) {
                    float u = (t + (float)i * 1.1F) / 2.2F % 1.0F;
                    k = t < 3.0F ? -ease(t / 3.0F) : (u < 0.45F ? u / 0.45F : 1.0F - (u - 0.45F) / 0.55F) * ease((21.0F - t) / 3.0F);
                } else if (m.equals("burst")) {
                    k = 0.55F * ease(t / 4.0F) * ease((22.0F - t) / 5.0F);
                } else if (kata && limb >= 0 && limb < 2 && !both && f != 55 && f != 59) {
                    // every fist keeps its own beats: wind up, land, spring back
                    for (int q = 0; q < Finale.beats(f).length; q++) {
                        if (Kata.plan(f).hands.charAt(q) == "RL".charAt(i)) {
                            float d = t - (float)Finale.beats(f)[q];
                            k += d < 0.0F ? Math.max(0.0F, 1.0F + d / 2.2F) : Math.max(0.0F, 1.0F - d / 3.2F);
                        }
                    }

                    k = Math.min(1.0F, k);
                } else if (hit > 0.0F && !guard && !m.equals("shift") && limb < 2 && limb >= 0) {
                    if (!both && i != limb) {
                        k = -0.35F * ease(t / hit) * ease((end - t) / 5.0F);
                    } else {
                        k = blow(t, hit, m.equals("ultimate") ? 4.0F : (m.startsWith("slash") ? 1.0F : 2.5F), end);
                    }
                } else if (limb >= 2) {
                    k = -0.4F * ease(t / Math.max(1.0F, hit)) * ease((end - t) / 5.0F);
                }

                float breath = Mth.sin(time * 0.11F + (float)i) * 0.008F;
                float sw = side * walk * Mth.sin(step) * 0.035F;
                Vector3f elbow = new Vector3f(side * (0.47F + 0.02F * walk), -0.62F + breath, -0.32F);
                Vector3f fist = new Vector3f(side * 0.33F, -0.34F + breath + 0.5F * Math.abs(sw), -0.62F - sw);
                if (guard) {
                    float g = m.equals("parry") ? 1.0F - ease((t - 4.0F) / 4.0F) : ease(t / 2.0F);
                    fist.lerp(new Vector3f(side * 0.13F, -0.13F, -0.52F - (m.equals("parry") ? 0.16F * (float)Math.exp((double)(-t * 0.6F)) : 0.0F)), g);
                    elbow.lerp(new Vector3f(side * 0.44F, -0.5F, -0.42F), g);
                } else if (m.equals("shift")) {
                    float g = ease(t / 6.0F) * (1.0F - ease((t - 30.0F) / 3.0F));
                    float o = ease((t - 31.0F) / 2.0F) * (1.0F - ease((t - 44.0F) / 7.0F));
                    fist.lerp(new Vector3f(side * (0.2F + 0.006F * Mth.sin(time * 2.4F)), -0.26F, -0.5F), g)
                        .lerp(new Vector3f(side * 0.62F, -0.12F, -0.7F), o);
                } else if (m.equals("burst")) {
                    float an = t * 0.75F + (i == 0 ? 0.0F : (float) Math.PI);
                    fist.lerp(new Vector3f(Mth.sin(an) * 2.2F, -0.32F, -0.9F - 0.9F * Math.abs(Mth.cos(an))), ease(k * 2.0F));
                } else if (m.equals("dash") || m.startsWith("dodge_")) {
                    float g = ease(t / 2.0F) * ease((9.0F - t) / 4.0F);
                    fist.add(side * 0.12F * g, -0.1F * g, 0.18F * g);
                }

                if (k < 0.0F) {
                    fist.lerp(new Vector3f(side * 0.52F, -0.3F, -0.16F), -k * 0.9F);
                    elbow.add(0.0F, 0.0F, 0.12F * -k);
                } else if (k > 0.0F && !m.equals("burst")) {
                    float sx = m.equals("flurry")
                        ? side * 0.05F + 0.42F * (IchigoFX.hash((int)((t + (float)i * 1.1F) / 2.2F) * 7 + i) - 0.5F)
                        : side * (both ? 0.16F : 0.02F);
                    float sy = m.equals("flurry") ? -0.12F + 0.4F * (IchigoFX.hash((int)((t + (float)i * 1.1F) / 2.2F) * 5 + i + 60) - 0.5F) : -0.1F;
                    Vector3f to = new Vector3f(sx * far * 0.6F, sy * far * 0.5F, -far);
                    fist.lerp(to, k);
                    if (f == 57 && k < 0.95F) {
                        fist.add(side * 0.5F * Mth.sin(k * (float) Math.PI), 0.2F * Mth.sin(k * (float) (Math.PI * 2)), 0.0F);
                    }
                }

                float swell = 1.0F;
                if (hit > 0.0F && limb >= 0 && limb < 2 && (both || i == limb) && !m.equals("shift")) {
                    swell += (big ? 1.05F : 0.18F) * ease((t - hit * 0.3F) / (hit * 0.5F)) * (1.0F - ease((t - hit - 3.0F) / 5.0F));
                }

                float d = t - hit;
                boolean haki = f >= 55 && f <= 57 || kata && f == 59 && t > 20.0F || f == 51 && hit > 0.0F && t < end - 3.0F || f == 59 && m.equals("ultimate");
                limb(
                    rig,
                    model,
                    pose,
                    out,
                    light,
                    partial,
                    i == 0 ? "right" : "left",
                    false,
                    elbow,
                    fist,
                    swell,
                    haki,
                    kept,
                    hit > 0.0F && d > 2.0F && d < 9.0F && k >= 0.0F && k < 0.5F ? 0.05F * Mth.sin(d * 2.0F) : 0.0F
                );
            }

            if (limb >= 2) {
                if (t < end - 1.0F) {
                    String sidex = limb == 2 ? "right" : "left";
                    float s = limb == 2 ? 1.0F : -1.0F;
                    float in = ease(t / Math.max(1.0F, hit * 0.6F));
                    float off = ease((t - hit - 3.0F) / Math.max(1.0F, end - hit - 4.0F));
                    Vector3f knee = new Vector3f(s * 0.3F, -0.75F, -0.45F);
                    Vector3f foot;
                    if (m.equals("smash") || kata) {
                        float up = ease(t / (hit - 2.0F));
                        float down = ease((t - hit + 2.0F) / 2.0F);
                        foot = new Vector3f(s * 0.12F, Mth.lerp(down, Mth.lerp(up, -0.9F, 1.5F), -0.95F), -1.7F);
                    } else if (m.equals("grip")) {
                        float w = Mth.clamp((t - hit + 2.6F) / 5.2F, 0.0F, 1.0F);
                        float an = Mth.lerp(ease(w), 1.5F, -1.5F) * s;
                        foot = new Vector3f(Mth.sin(an) * 3.4F, -0.42F, -0.7F - 2.7F * Mth.cos(an));
                    } else {
                        foot = new Vector3f(s * 0.1F, -0.22F, -0.6F - 1.5F * Math.max(0.0F, blow(t, hit, 1.4F, end)));
                    }

                    float drop = 1.3F * (1.0F - in + off);
                    knee.y -= drop;
                    foot.y -= drop;
                    limb(rig, model, pose, out, light, partial, sidex, true, knee, foot, 1.0F, f >= 55 && f <= 57 || f == 51, kept, 0.0F);
                    var34 = false;
                } else {
                    var34 = false;
                }
            } else {
                var34 = false;
            }
        } finally {
            if (var34) {
                for (int i = kept.size() - 1; i >= 0; i--) {
                    kept.get(i).reset();
                }
            }
        }

        for (int i = kept.size() - 1; i >= 0; i--) {
            kept.get(i).reset();
        }
    }

    private static GeoBone neutral(BakedGeoModel model, String name, List<LuffyView.Backup> kept) {
        GeoBone b = (GeoBone)model.getBone(name).orElse(null);
        if (b == null) {
            return null;
        } else {
            kept.add(new LuffyView.Backup(b));
            b.updateRotation(0.0F, 0.0F, 0.0F);
            b.updatePosition(0.0F, 0.0F, 0.0F);
            b.updateScale(1.0F, 1.0F, 1.0F);
            return b;
        }
    }

    private static void limb(
        Rig rig,
        BakedGeoModel model,
        PoseStack pose,
        MultiBufferSource out,
        int light,
        float partial,
        String side,
        boolean leg,
        Vector3f from,
        Vector3f to,
        float swell,
        boolean haki,
        List<LuffyView.Backup> kept,
        float wobble
    ) {
        GeoBone root = neutral(model, side + (leg ? "Shin" : "Forearm"), kept);
        GeoBone skin = neutral(model, side + (leg ? "ShinSkin" : "LowerSkin"), kept);
        GeoBone tip = neutral(model, side + (leg ? "Foot" : "Hand"), kept);
        if (root != null && skin != null && tip != null) {
            for (String n : leg ? new String[]{"HakiShin", "HakiFoot"} : new String[]{"Haki", "HakiFist"}) {
                GeoBone h = neutral(model, side + n, kept);
                if (h != null && !haki) {
                    h.updateScale(1.0E-4F, 1.0E-4F, 1.0E-4F);
                }
            }

            float unit = 0.048125F;
            float base = leg ? 6.7F : 5.0F;
            Vector3f d = to.sub(from, new Vector3f());
            float len = Math.max(0.06F, d.length()) / unit;
            d.normalize();
            float slim = 1.0F / (float)Math.sqrt((double)Mth.clamp(len / base, 1.0F, 2.2F));
            skin.updateScale(slim * (1.0F + (swell - 1.0F) * 0.35F), len / base, slim * (1.0F + (swell - 1.0F) * 0.35F));
            tip.updatePosition(0.0F, base - len, 0.0F);
            tip.updateScale(swell, swell, swell);
            pose.pushPose();
            pose.translate(from.x, from.y + wobble, from.z);
            pose.mulPose(new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, d.x, d.y, d.z));
            pose.scale(0.77F, 0.77F, 0.77F);
            pose.translate(-root.getPivotX() / 16.0F, -root.getPivotY() / 16.0F, -root.getPivotZ() / 16.0F);
            RenderType type = RenderType.entityCutoutNoCull(rig.weaponSkin);
            rig.renderer
                .renderRecursively(pose, rig, root, type, out, out.getBuffer(type), true, partial, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            pose.popPose();
        }
    }
}
