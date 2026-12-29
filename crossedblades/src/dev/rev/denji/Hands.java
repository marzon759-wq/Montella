package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

final class Hands {
    private static final Map<String, String> ACTS = new HashMap<>();

    Hands() {
    }

    static float ease(float var0) {
        var0 = Math.max(0.0F, Math.min(1.0F, var0));
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    static void acts(int form, String... all) {
        for (String s : all) {
            ACTS.put(form + s.substring(0, s.indexOf(32)), s.substring(s.indexOf(32) + 1));
        }
    }

    private static void act(String all, char hand, float t, float[] o) {
        if (all != null) {
            for (String s : all.split(";")) {
                if (!s.isEmpty() && s.charAt(0) == hand) {
                    int cut = s.indexOf(45);
                    float from = Float.parseFloat(s.substring(1, cut > 0 ? cut : s.length() - 1));
                    float to = cut > 0 ? Float.parseFloat(s.substring(cut + 1, s.length() - 1)) : from;
                    float k = ease((t - from + 3.2F) / 3.2F) * (1.0F - ease((t - to - 0.6F) / 4.6F));

                    float[] q = switch (s.charAt(s.length() - 1)) {
                        case 'f' -> new float[]{0.86F, 0.34F, 0.1F};
                        case 'l' -> new float[]{0.72F, 0.35F, -0.6F};
                        case 'p' -> new float[]{1.0F, 0.1F, 0.0F};
                        case 'r' -> new float[]{0.72F, 0.35F, 0.95F};
                        case 'u' -> new float[]{0.42F, 1.05F, 0.12F};
                        default -> new float[]{0.62F, -0.18F, 0.25F};
                    };
                    if (k > o[3]) {
                        o[3] = k;
                    }

                    for (int i = 0; i < 3; i++) {
                        o[i] = Math.abs(q[i] * k) > Math.abs(o[i]) ? q[i] * k : o[i];
                    }
                }
            }
        }
    }

    static void hands(Rig rig, PoseStack pose, MultiBufferSource out, int light, float partial, String clip, float age, float time) {
        rig.time = time;
        if (Wang.armed(rig.style)) {
            if (clip.startsWith("shift")) {
                int f = clip.length() > 6 ? Integer.parseInt(clip.substring(6)) : rig.style;
                age *= (float)Release.length(12) / (float)Release.length(f);
                clip = "shift_12";
            } else if (clip.equals("grip")) {
                clip = "lunge";
            } else if (clip.equals("dash") && rig.style == 67) {
                clip = "";
                age = 0.0F;
            }

            IchigoHands.hands(rig, rig.renderer, rig.mesh, rig.weaponSkin, pose, out, light, partial, clip, age, time, 14);
        } else {
            BakedGeoModel model = rig.renderer.getGeoModel().getBakedModel(rig.mesh);
            RenderType skin = RenderType.entityCutoutNoCull(rig.weaponSkin);

            for (int side : new int[]{-1, 1}) {
                GeoBone bone = (GeoBone)model.getBone(side > 0 ? "rightForearm" : "leftForearm").orElse(null);
                if (bone != null) {
                    float[] o = new float[4];
                    if (clip.startsWith("shift")) {
                        int f = clip.length() > 6 ? Integer.parseInt(clip.substring(6)) : rig.style;
                        int at = Release.reveal(f);
                        float k = ease(age / 9.0F) * (1.0F - ease((age - (float)at - 6.0F) / 9.0F));
                        o[1] = 0.9F * k;
                        o[0] = 0.2F * k;
                        o[2] = 0.25F * k;
                        o[3] = k;
                    } else if (clip.equals("guard") && rig.style != 63) {
                        o[3] = ease(age * 0.56F);
                        o[1] = 0.86F * o[3];
                        o[0] = 0.24F * o[3];
                    } else if (clip.equals("parry") && rig.style != 63) {
                        act("R1-4r;L1-4u", (char)(side > 0 ? 'R' : 'L'), age, o);
                    } else {
                        act(ACTS.get(rig.style + clip), (char)(side > 0 ? 'R' : 'L'), age, o);
                    }

                    float sunk = (!clip.startsWith("dodge") && !clip.equals("dash") ? 0.0F : 0.14F) + (rig.style == 63 ? 0.34F : 0.03F) * (1.0F - o[3]);
                    if (!(sunk > 0.33F)) {
                        float breath = 0.009F * (float)Math.sin((double)time * 0.098 + (double)side);
                        float reach = o[0];
                        float lift = o[1];
                        float across = o[2];
                        Vector3f at = new Vector3f(
                            (float)side * (0.305F - 0.17F * reach - 0.08F * lift - 0.36F * across),
                            -0.305F + breath + 0.16F * reach + 0.2F * lift - sunk,
                            -0.55F - 0.27F * reach - 0.02F * lift
                        );
                        Vector3f way = new Vector3f(
                                (float)(-side) * (0.146F + 0.04F * reach + 0.12F * across),
                                0.197F - 0.1F * reach + 0.2F * lift,
                                -0.265F - 0.13F * reach + 0.05F * lift
                            )
                            .normalize();
                        LuffyView.Backup saved = new LuffyView.Backup(bone);
                        pose.pushPose();

                        try {
                            bone.updatePosition(0.0F, 0.0F, 0.0F);
                            bone.updateRotation(0.0F, 0.0F, 0.0F);
                            bone.updateScale(1.0F, 1.0F, 1.0F);
                            pose.translate(at.x, at.y, at.z);
                            pose.mulPose(new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, way.x, way.y, way.z));
                            pose.scale(0.95F, 0.95F, 0.95F);
                            pose.translate(-bone.getPivotX() / 16.0F, (4.79F - bone.getPivotY()) / 16.0F, -bone.getPivotZ() / 16.0F);
                            rig.renderer
                                .renderRecursively(
                                    pose, rig, bone, skin, out, out.getBuffer(skin), true, partial, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F
                                );
                        } finally {
                            pose.popPose();
                            saved.reset();
                        }
                    }
                }
            }
        }
    }

    static {
        acts(
            63,
            "slash1 R4f",
            "slash2 R4r",
            "slash3 R7f",
            "slash4 R5u",
            "slash5 R9f",
            "counter R7p",
            "wave R9p",
            "cross R6-11u;R13d",
            "burst R10d",
            "grip R5-20u",
            "smash ",
            "lunge R6f",
            "flurry R3-16f;R21f",
            "signature R2-18f;R21f",
            "ultimate R8-14u;R28d",
            "execution R8f;R20u;R29u;R46f",
            "guard R2-900f",
            "parry R1-5f"
        );
        acts(
            64,
            "slash1 R4f",
            "slash2 L4r",
            "slash3 L7p;R7p",
            "slash4 R5u",
            "slash5 L6-9u;R6-9u",
            "counter R7p",
            "wave R4-9p",
            "cross L6-12u;R13d",
            "burst R9d;L9d",
            "grip R5p;R8-12u",
            "smash R5u;R13d",
            "lunge R6p",
            "flurry R4f;L7f;R10f;L13f;R16f;L22u;R22u",
            "signature R3u;L3u",
            "ultimate R6-12u;L6-12u;R16d",
            "execution R6f;L10f;R14f;L18f;R22f;L26f;R30f;L34f;R50u;L50u;R72d;L72d"
        );
        acts(
            66,
            "slash1 R4p",
            "slash2 L4r",
            "slash3 ",
            "slash4 R5u",
            "slash5 R5u;R9d;L9d",
            "counter R7p",
            "wave R5-9p;L5-9p",
            "cross R7p;L13p",
            "burst L5-18u;R5-18u",
            "grip L3-9u;R11d",
            "smash R7u;R13d",
            "lunge R6p",
            "flurry R4p;L7p;R10p;L13p;R16p;R20p",
            "signature R11u",
            "ultimate R12-30u;L12-30u;R35d;L35d",
            "execution R6p;L11u;R16p;R22u;L30p;R34u;L38p;R46d;L46d;R52-70u;R76d"
        );
        acts(
            68,
            "slash1 R4r",
            "slash2 R2-4f",
            "slash3 R7l",
            "slash4 R5u",
            "slash5 R6-9p",
            "counter R7f",
            "wave R9r",
            "cross R4-13u",
            "burst R8d",
            "grip R5-30u",
            "smash R6u;R13d",
            "lunge R6r",
            "flurry R3-15u;R21f",
            "signature R2-12u;L2-12u",
            "ultimate R5-12u;L5-12u;R14d",
            "execution R4-22u;R34f;L46f;R58f;L70u;R70u;R84d"
        );
        GarouFX.poses();
    }
}
