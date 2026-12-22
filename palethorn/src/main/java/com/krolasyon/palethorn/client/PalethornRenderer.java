package com.krolasyon.palethorn.client;

import com.krolasyon.palethorn.Config;
import com.krolasyon.palethorn.Palethorn;
import com.krolasyon.palethorn.entity.PalethornEntity;
import com.krolasyon.palethorn.rig.Animator;
import com.krolasyon.palethorn.rig.MeshData;
import com.krolasyon.palethorn.rig.Skinner;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStream;

/** Draws the sculpted body: poses it, bends the mesh, and lays a moving wet sheen over the blades and the raw flesh. */
public class PalethornRenderer extends EntityRenderer<PalethornEntity> {
    private static final ResourceLocation SKIN = Palethorn.rl("textures/entity/palethorn.png"), SKIN_FAR = Palethorn.rl("textures/entity/palethorn_far.png");
    private final MeshData mesh;
    private final float[] pos, nor, out, outN;
    private final int[] sheen;

    public PalethornRenderer(EntityRendererProvider.Context c) {
        super(c);
        shadowRadius = 0.9f;
        try (InputStream in = c.getResourceManager().open(Palethorn.rl("models/mesh/palethorn.mesh.gz"))) {
            mesh = MeshData.read(in);
        } catch (IOException e) {
            throw new IllegalStateException("Palethorn mesh is missing", e);
        }
        int n = 0;
        for (MeshData.Lod l : mesh.lods) n = Math.max(n, l.verts);
        pos = new float[n * 3];
        nor = new float[n * 3];
        out = new float[n * 3];
        outN = new float[n * 3];
        sheen = new int[n];
    }

    @Override
    public ResourceLocation getTextureLocation(PalethornEntity e) { return SKIN; }

    private Animator animator(PalethornEntity e) {
        if (e.animator != null) return e.animator;
        Animator a = new Animator(mesh, (ax, ay, az, bx, by, bz, hit) -> {
            BlockHitResult r = e.level().clip(new ClipContext(new Vec3(ax, ay, az), new Vec3(bx, by, bz), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
            if (r.getType() == HitResult.Type.MISS) return false;
            Vec3 p = r.getLocation();
            hit[0] = p.x;
            hit[1] = p.y;
            hit[2] = p.z;
            return true;
        }, e.getUUID().getLeastSignificantBits());
        a.steps = (limb, x, y, z, speed) -> step(e, x, y, z, speed);
        return e.animator = a;
    }

    private static void step(PalethornEntity e, double x, double y, double z, float speed) {
        if (e.isSilent() || !e.isAlive()) return;
        float v = Mth.clamp(0.35f + speed * 0.09f, 0.35f, 1.1f);
        e.level().playLocalSound(x, y, z, Palethorn.S_STEP.get(), e.getSoundSource(), v, 0.85f + e.getRandom().nextFloat() * 0.3f, false);
        BlockState s = e.level().getBlockState(BlockPos.containing(x, y - 0.1, z));
        if (s.isAir()) return;
        for (int i = 0; i < 3 + speed; i++)
            e.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), x, y + 0.05, z, (e.getRandom().nextDouble() - 0.5) * 0.2, 0.12, (e.getRandom().nextDouble() - 0.5) * 0.2);
    }

    @Override
    public void render(PalethornEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        Animator a = animator(e);
        a.x = Mth.lerp(pt, e.xOld, e.getX());
        a.y = Mth.lerp(pt, e.yOld, e.getY());
        a.z = Mth.lerp(pt, e.zOld, e.getZ());
        a.bodyYaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot);
        a.headYaw = Mth.wrapDegrees(Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot) - a.bodyYaw);
        a.headPitch = Mth.lerp(pt, e.xRotO, e.getXRot());
        a.crouching = e.isLow();
        a.climbing = e.isClimbing();
        a.airborne = e.inAir();
        a.frenzy = e.isFrenzied();
        a.action = e.action();
        a.actionTime = e.actionTime(pt);
        a.hurtTime = e.hurtAge(pt);
        Entity t = e.aim();
        a.hasAim = t != null;
        if (t != null) {
            a.aimX = Mth.lerp(pt, t.xOld, t.getX());
            a.aimY = Mth.lerp(pt, t.yOld, t.getY()) + t.getBbHeight() * 0.55;
            a.aimZ = Mth.lerp(pt, t.zOld, t.getZ());
        }
        a.update((e.tickCount + pt) / 20.0);

        Vec3 cam = entityRenderDispatcher.camera != null ? entityRenderDispatcher.camera.getPosition() : Vec3.ZERO;
        int far = Config.DETAIL_DISTANCE.get();
        boolean near = cam.distanceToSqr(a.x, a.y + 1.5, a.z) < far * far;
        MeshData.Lod m = mesh.lods[near ? 0 : 1];
        Skinner.skin(m, a.skin, pos, nor);

        ps.pushPose();
        ps.translate(a.ox - a.x, a.oy - a.y, a.oz - a.z);
        ps.mulPose(a.frame);
        place(m, ps.last().pose(), ps.last().normal());
        ps.popPose();

        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(near ? SKIN : SKIN_FAR));
        int over = OverlayTexture.pack(0, OverlayTexture.v(e.hurtTime > 0));
        float[] uv = m.uv;
        for (int q : m.quad)
            vc.vertex(out[q * 3], out[q * 3 + 1], out[q * 3 + 2], 1, 1, 1, 1, uv[q * 2], uv[q * 2 + 1], over, light, outN[q * 3], outN[q * 3 + 1], outN[q * 3 + 2]);
        if (near && Config.SHEEN.get() && !e.isInvisible()) sheen(e, a, m, buf, light, cam, ps);
        super.render(e, yaw, pt, ps, buf, light);
    }

    private void place(MeshData.Lod m, Matrix4f p, Matrix3f n) {
        float a = p.m00(), b = p.m10(), c = p.m20(), d = p.m30(), e = p.m01(), f = p.m11(), g = p.m21(), h = p.m31(), i = p.m02(), j = p.m12(), k = p.m22(), l = p.m32();
        for (int v = 0, o = 0; v < m.verts; v++, o += 3) {
            float x = pos[o], y = pos[o + 1], z = pos[o + 2];
            out[o] = a * x + b * y + c * z + d;
            out[o + 1] = e * x + f * y + g * z + h;
            out[o + 2] = i * x + j * y + k * z + l;
            x = nor[o]; y = nor[o + 1]; z = nor[o + 2];
            outN[o] = n.m00 * x + n.m10 * y + n.m20 * z;
            outN[o + 1] = n.m01 * x + n.m11 * y + n.m21 * z;
            outN[o + 2] = n.m02 * x + n.m12 * y + n.m22 * z;
        }
    }

    /** highlights that slide over the wet parts as it moves, as bright as the place is lit */
    private void sheen(PalethornEntity e, Animator a, MeshData.Lod m, MultiBufferSource buf, int light, Vec3 cam, PoseStack ps) {
        float day = 1 - e.level().getSkyDarken() / 11f * 0.75f;
        float lum = Math.max(LightTexture.block(light) / 15f, LightTexture.sky(light) / 15f * day);
        lum = 0.10f + 0.90f * lum * lum;
        Quaternionf inv = a.frame.conjugate(new Quaternionf());
        Vector3f eye = inv.transform(new Vector3f((float) (cam.x - a.ox), (float) (cam.y - a.oy), (float) (cam.z - a.oz)));
        Vector3f l1 = inv.transform(new Vector3f(0.3f, 1, -0.55f).normalize()), l2 = inv.transform(new Vector3f(-0.45f, 0.7f, 0.65f).normalize());
        for (int v = 0, o = 0; v < m.verts; v++, o += 3) {
            float g = m.gloss[v];
            sheen[v] = 0;
            if (g < 0.3f) continue;
            float vx = eye.x - pos[o], vy = eye.y - pos[o + 1], vz = eye.z - pos[o + 2];
            float il = Mth.invSqrt(vx * vx + vy * vy + vz * vz);
            vx *= il; vy *= il; vz *= il;
            float nx = nor[o], ny = nor[o + 1], nz = nor[o + 2];
            float face = nx * vx + ny * vy + nz * vz;
            if (face <= 0) continue;
            float s = spec(nx, ny, nz, vx, vy, vz, l1) + 0.8f * spec(nx, ny, nz, vx, vy, vz, l2);
            float rim = 1 - face;
            s = s * 0.85f + rim * rim * rim * 0.16f;
            sheen[v] = Mth.clamp((int) (s * (g - 0.2f) * lum * 255), 0, 220);
        }
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        int[] q = m.quad;
        for (int i = 0; i < q.length; i += 4) {
            if (sheen[q[i]] + sheen[q[i + 1]] + sheen[q[i + 2]] + sheen[q[i + 3]] < 8) continue;
            for (int k = 0; k < 4; k++) {
                int v = q[i + k];
                vc.vertex(out[v * 3], out[v * 3 + 1], out[v * 3 + 2]).color(205, 210, 235, sheen[v]).endVertex();
            }
        }
    }

    private static float spec(float nx, float ny, float nz, float vx, float vy, float vz, Vector3f l) {
        float hx = vx + l.x, hy = vy + l.y, hz = vz + l.z;
        float d = (nx * hx + ny * hy + nz * hz) * Mth.invSqrt(hx * hx + hy * hy + hz * hz);
        if (d <= 0) return 0;
        d *= d; d *= d; d *= d; d *= d;       // ^16
        return d * d;
    }
}
