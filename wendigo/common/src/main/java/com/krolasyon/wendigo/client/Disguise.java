package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.DisguiseSkin;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What you see when the Wendigo wears someone: that player, drawn by the game's own player renderer, in their own skin
 * and under their own name tag, walking, turning its head and flinching exactly as the creature underneath does.
 */
public final class Disguise {
    private Disguise() {}

    private static final class Shape {
        final String key;
        final RemotePlayer body;
        int tick = Integer.MIN_VALUE;

        Shape(String key, RemotePlayer body) { this.key = key; this.body = body; }
    }

    private static final Map<Integer, Shape> SHAPES = new HashMap<>();
    private static boolean warned;

    /** draw w as the one it is pretending to be; false if it cannot be (and should be drawn as itself) */
    public static boolean render(WendigoEntity w, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        Shape s = shape(w);
        if (s == null) return false;
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(s.body).render(s.body, yaw, partial, ps, buf, light);
            return true;
        } catch (Exception ex) {
            if (!warned) { warned = true; com.krolasyon.wendigo.WendigoMod.LOG.warn("wendigo: could not draw its disguise", ex); }
            return false;
        }
    }

    // ------------------------------------------------------------------ coming apart
    private static final Map<Integer, Integer> TEAR_START = new HashMap<>();

    /** how far along its shape is in coming apart, 0 to 1 (and on past 1 until the server says it is over) */
    public static float tear(WendigoEntity w, float partial) {
        if (w.state() != WendigoEntity.TEAR) { TEAR_START.remove(w.getId()); return -1; }
        int start = TEAR_START.computeIfAbsent(w.getId(), k -> w.tickCount);
        if (w.tickCount < start) { TEAR_START.put(w.getId(), w.tickCount); start = w.tickCount; }
        return (w.tickCount - start + partial) / WendigoEntity.TEAR_TICKS;
    }

    private static float jerk(float age, float seed) {
        return net.minecraft.util.Mth.sin(age * 2.9f + seed * 7.1f) * net.minecraft.util.Mth.sin(age * 1.37f + seed * 3.3f);
    }

    /**
     * The person it wore, coming apart: first they jerk, the head goes back further than a head goes, the arms twist
     * out, the body is stretched and the skin goes the colour of a bruise; then at the burst the pieces of them are
     * thrown off and fall and fade. t runs 0..1 over the whole of it.
     */
    public static void renderTear(WendigoEntity w, float partial, PoseStack ps, MultiBufferSource buf, int light, float t) {
        Shape s = shape(w);
        if (s == null) return;
        try {
            if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(s.body)
                    instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr)) return;
            var m = pr.getModel();
            var tex = pr.getTextureLocation(s.body);
            RemotePlayer b = s.body;
            float burst = (float) WendigoEntity.TEAR_BURST / WendigoEntity.TEAR_TICKS;
            float a = Math.min(1f, t / burst);                                  // the convulsing
            float o = t <= burst ? 0f : Math.min(1f, (t - burst) / (1f - burst)); // the pieces flying
            if (o >= 1f) return;
            float age = w.tickCount + partial;
            float bodyYaw = net.minecraft.util.Mth.rotLerp(partial, w.yBodyRotO, w.yBodyRot);
            float headYaw = net.minecraft.util.Mth.rotLerp(partial, w.yHeadRotO, w.yHeadRot) - bodyYaw;
            float pitch = net.minecraft.util.Mth.lerp(partial, w.xRotO, w.getXRot());

            m.attackTime = 0;
            m.riding = false;
            m.young = false;
            m.crouching = false;
            m.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
            m.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
            m.prepareMobModel(b, 0, 0, partial);
            m.setupAnim(b, 0, 0, age, headYaw, pitch);

            float sh = a * a;
            // the head goes back, too far, and up off the neck
            m.head.xRot = net.minecraft.util.Mth.lerp(a, m.head.xRot, -1.25f) + jerk(age, 1) * 0.3f * sh;
            m.head.zRot += jerk(age, 2) * 0.45f * sh;
            m.head.y -= 3.5f * a;
            m.head.z += 1.5f * a;
            // the back arches, the body wrenches round
            m.body.xRot = -0.3f * a + jerk(age, 3) * 0.12f * sh;
            m.body.yRot += jerk(age, 4) * 0.25f * sh;
            // the arms twist out from it and jerk
            m.rightArm.zRot = 1.15f * a + jerk(age, 5) * 0.3f * sh;
            m.leftArm.zRot = -1.15f * a + jerk(age, 6) * 0.3f * sh;
            m.rightArm.xRot += jerk(age, 7) * 0.9f * sh;
            m.leftArm.xRot += jerk(age, 8) * 0.9f * sh;
            m.rightLeg.zRot = 0.12f * a + jerk(age, 9) * 0.12f * sh;
            m.leftLeg.zRot = -0.12f * a + jerk(age, 10) * 0.12f * sh;

            if (o > 0) {
                // burst: thrown off it, tumbling, and falling
                float e = 1f - (1f - o) * (1f - o);
                float fall = 16f * o * o;
                m.head.y += -9f * e + fall;
                m.head.z += 7f * e;
                m.head.xRot -= 3.2f * o;
                m.body.z += 9f * e;
                m.body.y += fall * 0.8f;
                m.body.xRot += 1.6f * o;
                m.rightArm.x -= 13f * e;
                m.rightArm.y += fall;
                m.rightArm.zRot += 2.4f * o;
                m.leftArm.x += 13f * e;
                m.leftArm.y += fall;
                m.leftArm.zRot -= 2.4f * o;
                m.rightLeg.x -= 6f * e;
                m.rightLeg.z -= 5f * e;
                m.rightLeg.y += fall * 0.4f;
                m.rightLeg.zRot += 1.3f * o;
                m.leftLeg.x += 6f * e;
                m.leftLeg.z -= 5f * e;
                m.leftLeg.y += fall * 0.4f;
                m.leftLeg.zRot -= 1.3f * o;
            }
            m.hat.copyFrom(m.head);
            m.jacket.copyFrom(m.body);
            m.rightSleeve.copyFrom(m.rightArm);
            m.leftSleeve.copyFrom(m.leftArm);
            m.rightPants.copyFrom(m.rightLeg);
            m.leftPants.copyFrom(m.leftLeg);

            float shade = 1f - 0.5f * a;
            float alpha = 1f - o * o;
            ps.pushPose();
            // stretched up out of itself, from the feet
            ps.scale(1f - 0.1f * a, 1f + 0.3f * a, 1f - 0.1f * a);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180f - bodyYaw));
            ps.scale(-1f, -1f, 1f);
            ps.scale(0.9375f, 0.9375f, 0.9375f);
            ps.translate(0f, -1.501f, 0f);
            var vc = buf.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(tex));
            int ov = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
            for (var part : new net.minecraft.client.model.geom.ModelPart[]{m.head, m.hat, m.body, m.jacket, m.rightArm, m.rightSleeve,
                    m.leftArm, m.leftSleeve, m.rightLeg, m.rightPants, m.leftLeg, m.leftPants})
                com.krolasyon.wendigo.compat.Compat.renderPart(part, ps, vc, light, ov, 1f, shade, shade * 0.95f, alpha);
            ps.popPose();
        } catch (Exception ex) {
            if (!warned) { warned = true; com.krolasyon.wendigo.WendigoMod.LOG.warn("wendigo: could not draw its shape coming apart", ex); }
        }
    }

    /** the stand-in for whoever w is wearing, made once and moved along with it every tick */
    private static Shape shape(WendigoEntity w) {
        String d = w.getDisguise();
        String[] f = d.split("\\|", -1);
        if (f.length < 2 || !(w.level() instanceof ClientLevel level)) return null;
        UUID id;
        try {
            id = UUID.fromString(f[0]);
        } catch (IllegalArgumentException ex) {
            return null;
        }
        Shape s = SHAPES.get(w.getId());
        if (s == null || !s.key.equals(d) || s.body.level() != level) {
            if (SHAPES.size() > 32) SHAPES.clear();
            s = new Shape(d, DisguiseSkin.proxy(level, id, f[1], f.length > 2 ? f[2] : "", f.length > 3 ? f[3] : ""));
            SHAPES.put(w.getId(), s);
            follow(s.body, w, true);
            s.tick = w.tickCount;
        } else if (s.tick != w.tickCount) {
            follow(s.body, w, false);
            s.tick = w.tickCount;
        }
        return s;
    }

    /** once a tick: the stand-in moves, turns and walks with the creature */
    private static void follow(RemotePlayer b, WendigoEntity w, boolean first) {
        if (first) {
            b.setPos(w.getX(), w.getY(), w.getZ());
            b.xo = b.xOld = w.getX();
            b.yo = b.yOld = w.getY();
            b.zo = b.zOld = w.getZ();
            b.setYRot(w.getYRot());
            b.yRotO = w.getYRot();
            b.yBodyRot = b.yBodyRotO = w.yBodyRot;
            b.yHeadRot = b.yHeadRotO = w.yHeadRot;
            b.setXRot(w.getXRot());
            b.xRotO = w.getXRot();
        } else {
            b.xo = b.xOld = b.getX();
            b.yo = b.yOld = b.getY();
            b.zo = b.zOld = b.getZ();
            b.setPos(w.getX(), w.getY(), w.getZ());
            b.yRotO = b.getYRot();
            b.setYRot(w.getYRot());
            b.yBodyRotO = b.yBodyRot;
            b.yBodyRot = w.yBodyRot;
            b.yHeadRotO = b.yHeadRot;
            b.yHeadRot = w.yHeadRot;
            b.xRotO = b.getXRot();
            b.setXRot(w.getXRot());
        }
        // the legs swing with how far it walked this tick, as a player's do
        float moved = (float) Math.sqrt((w.getX() - w.xo) * (w.getX() - w.xo) + (w.getZ() - w.zo) * (w.getZ() - w.zo));
        b.walkAnimation.update(Math.min(moved * 4f, 1f), 0.4f);
        b.hurtTime = w.hurtTime;
        b.hurtDuration = w.hurtDuration;
        b.tickCount = w.tickCount;
        b.setOnGround(w.onGround());
    }

    public static void forget(int entityId) { SHAPES.remove(entityId); TEAR_START.remove(entityId); }
}
