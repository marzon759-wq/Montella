package com.krolasyon.shadowpet.client;

import com.krolasyon.shadowpet.compat.TintModel;
import com.krolasyon.shadowpet.entity.Anim;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * A player-shaped body (wide or slim arms, like its owner) with the shadow's own poses laid over the vanilla walk.
 * Every pose is blended in and out by weight, and the pose that was interrupted fades away under the new one, so it
 * never snaps from one thing to the next.
 */
public class ShadowModel extends TintModel<ShadowEntity> {
    private static final float PI = (float) Math.PI;
    private final ModelPart[] parts;
    private final float[] a = new float[36], b = new float[36];

    public ShadowModel(ModelPart root, boolean slim) {
        super(root, slim);
        this.hat.visible = false;
        this.jacket.visible = false;
        this.leftSleeve.visible = false;
        this.rightSleeve.visible = false;
        this.leftPants.visible = false;
        this.rightPants.visible = false;
        this.parts = new ModelPart[]{head, body, rightArm, leftArm, rightLeg, leftLeg};
    }

    @Override
    public void setupAnim(ShadowEntity e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        this.crouching = false;
        this.riding = false;
        super.setupAnim(e, limbSwing, limbAmount, age, headYaw, headPitch);
        float pt = Mth.clamp(age - e.tickCount, 0f, 1f);

        float pw = e.prevWeight(pt);
        if (pw > 0.001f) {
            snap(a);
            pose(e, e.clientPrevAnim(), e.prevTime(), pt);
            blend(a, pw);
        }
        float cw = e.animWeight(pt);
        if (cw > 0.001f) {
            snap(b);
            pose(e, e.clientAnim(), e.animTime(pt), pt);
            blend(b, cw);
        }
        // it breathes, slowly
        float br = Mth.sin(age * 0.07f + e.getId()) * 0.03f;
        head.xRot += br;
        rightArm.zRot += br * 0.6f;
        leftArm.zRot -= br * 0.6f;
    }

    private void snap(float[] to) {
        for (int i = 0; i < 6; i++) {
            ModelPart p = parts[i];
            int k = i * 6;
            to[k] = p.x; to[k + 1] = p.y; to[k + 2] = p.z; to[k + 3] = p.xRot; to[k + 4] = p.yRot; to[k + 5] = p.zRot;
        }
    }

    /** move every part from the saved pose towards the one just set, by w */
    private void blend(float[] from, float w) {
        for (int i = 0; i < 6; i++) {
            ModelPart p = parts[i];
            int k = i * 6;
            p.x = Mth.lerp(w, from[k], p.x);
            p.y = Mth.lerp(w, from[k + 1], p.y);
            p.z = Mth.lerp(w, from[k + 2], p.z);
            p.xRot = Mth.lerp(w, from[k + 3], p.xRot);
            p.yRot = Mth.lerp(w, from[k + 4], p.yRot);
            p.zRot = Mth.lerp(w, from[k + 5], p.zRot);
        }
    }

    private static float bell(float t, float dur) { return Mth.sin(PI * Mth.clamp(t / dur, 0f, 1f)); }

    private static float smooth(float x) { x = Mth.clamp(x, 0f, 1f); return x * x * (3 - 2 * x); }

    private void crouch(float k) {
        body.xRot = Mth.lerp(k, body.xRot, 0.5f);
        rightArm.xRot += 0.4f * k;
        leftArm.xRot += 0.4f * k;
        rightLeg.z = Mth.lerp(k, rightLeg.z, 4.0f);
        leftLeg.z = Mth.lerp(k, leftLeg.z, 4.0f);
        rightLeg.y = Mth.lerp(k, rightLeg.y, 12.2f);
        leftLeg.y = Mth.lerp(k, leftLeg.y, 12.2f);
        head.y = Mth.lerp(k, head.y, 4.2f);
        body.y = Mth.lerp(k, body.y, 3.2f);
        rightArm.y = Mth.lerp(k, rightArm.y, 5.2f);
        leftArm.y = Mth.lerp(k, leftArm.y, 5.2f);
    }

    private void still() {
        rightArm.xRot = 0; rightArm.yRot = 0; rightArm.zRot = 0;
        leftArm.xRot = 0; leftArm.yRot = 0; leftArm.zRot = 0;
        rightLeg.xRot = 0; leftLeg.xRot = 0;
    }

    /** point the right arm (and the head) at a block */
    private void pointAt(ShadowEntity e, float pt) {
        BlockPos p = e.pointPos();
        if (p.equals(BlockPos.ZERO)) { rightArm.xRot = -PI / 2; return; }
        double ex = Mth.lerp(pt, e.xo, e.getX()), ey = Mth.lerp(pt, e.yo, e.getY()) + 1.35, ez = Mth.lerp(pt, e.zo, e.getZ());
        double dx = p.getX() + 0.5 - ex, dy = p.getY() + 0.5 - ey, dz = p.getZ() + 0.5 - ez;
        float bodyYaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot);
        float yawTo = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float rel = Mth.clamp(Mth.wrapDegrees(yawTo - bodyYaw), -80f, 80f) * PI / 180f;
        float pitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        rightArm.xRot = -PI / 2 - pitch;
        rightArm.yRot = rel;
        rightArm.zRot = 0;
    }

    private void pose(ShadowEntity e, Anim anim, float t, float pt) {
        switch (anim) {
            case SIT -> {
                rightArm.xRot = -0.63f; leftArm.xRot = -0.63f;
                rightArm.zRot = 0.1f; leftArm.zRot = -0.1f;
                rightLeg.xRot = -1.41f; rightLeg.yRot = 0.31f; rightLeg.zRot = 0.08f;
                leftLeg.xRot = -1.41f; leftLeg.yRot = -0.31f; leftLeg.zRot = -0.08f;
            }
            case CROUCH -> { crouch(1f); rightArm.xRot -= 0.5f; leftArm.xRot -= 0.3f; }
            case STRETCH -> {
                float k = bell(t, 50);
                rightArm.xRot = -2.9f * k; leftArm.xRot = -2.9f * k;
                rightArm.zRot = 0.35f * k; leftArm.zRot = -0.35f * k;
                body.xRot = -0.12f * k; head.xRot = -0.5f * k;
            }
            case LOOK_AROUND -> { head.yRot = Mth.sin(t * 0.11f) * 1.0f; head.xRot = Mth.sin(t * 0.05f) * 0.15f - 0.05f; }
            case WAVE -> {
                rightArm.zRot = 2.5f + Mth.sin(t * 0.7f) * 0.45f; rightArm.xRot = -0.2f; rightArm.yRot = 0;
                head.zRot = Mth.sin(t * 0.35f) * 0.08f;
            }
            case POINT -> { pointAt(e, pt); leftArm.xRot = 0.1f; }
            case GRIP -> {
                pointAt(e, pt);
                leftArm.xRot = -1.3f; leftArm.yRot = 0.3f;
                body.xRot = 0.2f;
                rightArm.zRot = Mth.sin(t * 2.2f) * 0.06f;
            }
            case SCARED -> {
                body.xRot = 0.25f; head.xRot = 0.3f;
                rightArm.xRot = -2.0f; rightArm.yRot = -0.5f; rightArm.zRot = 0;
                leftArm.xRot = -2.0f; leftArm.yRot = 0.5f; leftArm.zRot = 0;
                body.zRot = Mth.sin(t * 2.5f) * 0.03f;
            }
            case HIDE -> { crouch(1f); head.yRot += Mth.sin(t * 0.06f) * 0.35f; rightArm.xRot = -1.0f; }
            case SINK, RISE, SUNK -> { rightArm.zRot = 0.5f; leftArm.zRot = -0.5f; head.xRot = 0.2f; }
            case HEAD_TURN -> {
                float k = t < 15 ? 0 : t < 35 ? smooth((t - 15) / 20f) : t < 50 ? 1 : smooth(1 - (t - 50) / 18f);
                head.yRot += PI * k;
                head.zRot = 0.15f * k;
                still();
            }
            case STORM -> {
                head.xRot = -0.9f;
                rightArm.xRot = -2.6f; leftArm.xRot = -2.6f;
                rightArm.zRot = 0.5f + Mth.sin(t * 3f) * 0.05f; leftArm.zRot = -0.5f - Mth.sin(t * 3.3f) * 0.05f;
            }
            case FLINCH -> {
                float k = 1 - t / 14f;
                body.xRot = -0.3f * k; head.xRot = -0.3f * k;
                rightArm.xRot = -1.4f * k; leftArm.xRot = -1.4f * k;
                rightArm.zRot = 0.3f * k; leftArm.zRot = -0.3f * k;
            }
            case BOW -> {
                float k = t < 10 ? smooth(t / 10f) : t < 28 ? 1 : smooth(1 - (t - 28) / 12f);
                crouch(k);
                body.xRot = 0.75f * k; head.xRot = 0.4f * k;
                rightArm.xRot = -0.9f * k; rightArm.yRot = -0.6f * k;
                leftArm.xRot = 0.5f * k;
            }
            case SALUTE -> {
                rightArm.xRot = -2.2f; rightArm.yRot = 0; rightArm.zRot = -0.6f;
                leftArm.xRot = 0; leftArm.zRot = -0.05f;
                head.xRot = -0.05f;
            }
            case HOP -> {
                float ph = (t % 15f) / 15f;
                float up = Mth.sin(PI * ph);
                rightArm.zRot = 1.2f * up + 0.1f; leftArm.zRot = -1.2f * up - 0.1f;
                rightLeg.xRot = 0.2f * up; leftLeg.xRot = -0.2f * up;
            }
            case TILT -> {
                head.zRot = 0.45f; head.xRot -= 0.1f;
                rightArm.xRot = -1.7f; rightArm.yRot = -0.45f; rightArm.zRot = 0;
            }
            case EVOLVE -> {
                float k = bell(t, 100);
                rightArm.zRot = 1.5f * k + Mth.sin(t * 0.3f) * 0.05f; leftArm.zRot = -1.5f * k;
                rightArm.xRot = 0; leftArm.xRot = 0;
                head.xRot = -0.6f * k;
                rightLeg.zRot = 0.15f * k; leftLeg.zRot = -0.15f * k;
                rightLeg.xRot = 0; leftLeg.xRot = 0;
            }
            case LEVITATE -> {
                rightLeg.xRot = -1.45f; rightLeg.yRot = 0.6f; rightLeg.zRot = 0;
                leftLeg.xRot = -1.45f; leftLeg.yRot = -0.6f; leftLeg.zRot = 0;
                rightArm.xRot = -0.45f; rightArm.zRot = 0.3f; leftArm.xRot = -0.45f; leftArm.zRot = -0.3f;
                head.xRot = 0.2f + Mth.sin(t * 0.08f) * 0.05f;
            }
            case SPLIT -> { rightArm.zRot = 0.6f; leftArm.zRot = -0.6f; head.zRot = Mth.sin(t * 0.2f) * 0.1f; }
            case SCAN -> {
                int step = (int) (t / 8);
                float target = ((step * 37) % 7 - 3) * 0.35f;
                head.yRot = target;
                head.xRot = ((step * 13) % 5 - 2) * 0.08f;
            }
            case STARE -> { still(); head.zRot = 0.12f; }
            case SHIVER -> {
                body.zRot = Mth.sin(t * 3.1f) * 0.06f; head.zRot = Mth.sin(t * 2.3f) * 0.08f;
                rightArm.xRot = -0.9f; rightArm.yRot = -0.7f; rightArm.zRot = 0;
                leftArm.xRot = -0.9f; leftArm.yRot = 0.7f; leftArm.zRot = 0;
            }
            case DODGE -> {
                float k = 1 - t / 14f;
                body.zRot = 0.5f * k; head.zRot = 0.3f * k;
                rightArm.zRot = 0.8f * k; leftArm.zRot = -0.4f * k;
            }
            case GUARD -> {
                rightArm.zRot = 1.35f; leftArm.zRot = -1.35f; rightArm.xRot = -0.25f; leftArm.xRot = -0.25f;
                rightArm.yRot = 0; leftArm.yRot = 0;
                rightLeg.zRot = 0.12f; leftLeg.zRot = -0.12f; rightLeg.xRot = 0; leftLeg.xRot = 0;
                body.xRot = 0.1f;
            }
            case FLAT -> {
                still();
                rightArm.zRot = 0.2f; leftArm.zRot = -0.2f;
                head.xRot = 0; head.yRot = 0;
            }
            case MOURN -> {
                crouch(1f);
                rightLeg.xRot = -1.35f; rightLeg.z = 1.5f;
                leftLeg.xRot = 0.5f;
                head.xRot = 0.7f;
                rightArm.xRot = -0.35f; leftArm.xRot = -0.35f;
            }
            default -> { }
        }
    }
}
