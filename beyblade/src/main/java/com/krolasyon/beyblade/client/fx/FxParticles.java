package com.krolasyon.beyblade.client.fx;

import com.krolasyon.beyblade.client.Fx;
import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Small client-only particle engine for the battle effects: soft dust, sparks that bounce, embers and tumbling debris.
 * It lives outside the entity renderers, so dust stays in the air after the bey that raised it has moved on.
 */
@Mod.EventBusSubscriber(modid = "librabeyblade", value = Dist.CLIENT)
public final class FxParticles {
    public static final ResourceLocation PUFF = tex("puff");
    public static final ResourceLocation SPARK = tex("spark");
    private static final ResourceLocation CHUNK = tex("arena_chunk");
    private static final int CAP = 2600;
    private static final double RANGE = 72.0;
    private static final List<P> LIVE = new ArrayList<>();
    private static ClientLevel level;

    enum Kind { DUST, SPARK, EMBER, DEBRIS }

    /** One particle. Factory methods below fill in what each kind needs. */
    public static final class P {
        final Kind kind;
        double x, y, z, xo, yo, zo, vx, vy, vz;
        float size, sizeEnd, alpha = 1.0F, r = 1.0F, g = 1.0F, b = 1.0F, light = 1.0F;
        float drag = 0.92F, gravity, rot, spin, wob;
        int age, life;
        double floor = Double.NEGATIVE_INFINITY;
        StadiumEntity stadium;

        P(Kind kind) {
            this.kind = kind;
        }

        double floorAt() {
            if (this.stadium == null) {
                return this.floor;
            }
            double r = Math.hypot(this.x - this.stadium.getX(), this.z - this.stadium.getZ());
            return r > 13.3 ? this.floor : this.stadium.getY() + StadiumEntity.surface(r) + 0.02;
        }

        boolean tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (++this.age >= this.life) {
                return false;
            }
            this.vy -= this.gravity;
            this.x += this.vx;
            this.y += this.vy;
            this.z += this.vz;
            if (this.kind == Kind.EMBER) {
                this.x += 0.018 * Math.sin(this.age * 0.55 + this.wob);
                this.z += 0.018 * Math.cos(this.age * 0.48 + this.wob);
            }
            this.vx *= this.drag;
            this.vy *= this.drag;
            this.vz *= this.drag;
            double f = this.floorAt() + (this.kind == Kind.DUST ? this.sizeAt(0.0F) * 0.22 : this.size * 0.5);
            if (this.y < f) {
                this.y = f;
                if (this.gravity > 0.0F) {
                    this.vy = this.vy < -0.05 ? -this.vy * 0.45 : 0.0;
                    this.vx *= 0.7;
                    this.vz *= 0.7;
                    this.spin *= 0.6F;
                }
            }
            this.rot += this.spin;
            return true;
        }

        float sizeAt(float partial) {
            float k = Mth.clamp((this.age + partial) / this.life, 0.0F, 1.0F);
            return Mth.lerp(1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k), this.size, this.sizeEnd);
        }
    }

    private FxParticles() {
    }

    private static ResourceLocation tex(String n) {
        return V.rl("librabeyblade", "textures/fx/" + n + ".png");
    }

    /** Scales every burst with the player's own particle setting. */
    public static int count(double n) {
        ParticleStatus s = Minecraft.getInstance().options.particles().get();
        double k = s == ParticleStatus.ALL ? 1.0 : s == ParticleStatus.DECREASED ? 0.5 : 0.2;
        return (int)Math.ceil(n * k);
    }

    public static boolean visible(Vec3 p) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(p) < RANGE * RANGE;
    }

    private static P add(Kind kind, StadiumEntity st, double floor, double x, double y, double z, double vx, double vy, double vz) {
        ClientLevel now = Minecraft.getInstance().level;
        if (now != level) {
            LIVE.clear();
            level = now;
        }
        P p = new P(kind);
        p.stadium = st;
        p.floor = floor;
        p.x = p.xo = x;
        p.y = p.yo = y;
        p.z = p.zo = z;
        p.vx = vx;
        p.vy = vy;
        p.vz = vz;
        if (now != null) {
            if (LIVE.size() >= CAP) {
                LIVE.remove(0);
            }
            LIVE.add(p);
        }
        return p;
    }

    public static float lightAt(double x, double y, double z) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return 1.0F;
        }
        BlockPos bp = BlockPos.containing(x, y + 0.4, z);
        float sky = level.getBrightness(LightLayer.SKY, bp) / 15.0F * (1.0F - level.getSkyDarken() / 15.0F);
        float block = level.getBrightness(LightLayer.BLOCK, bp) / 15.0F;
        return 0.22F + 0.78F * Math.max(sky, block);
    }

    public static P dust(StadiumEntity st, double floor, Vec3 at, Vec3 v, float from, float to, int life, float alpha, float[] col) {
        RandomSource r = Minecraft.getInstance().level.random;
        P p = add(Kind.DUST, st, floor, at.x, at.y, at.z, v.x, v.y, v.z);
        float shade = 0.88F + 0.12F * r.nextFloat();
        p.light = lightAt(at.x, at.y, at.z);
        p.r = col[0] * shade;
        p.g = col[1] * shade;
        p.b = col[2] * shade;
        p.size = from;
        p.sizeEnd = to;
        p.life = Math.max(4, (int)(life * (0.75F + 0.5F * r.nextFloat())));
        p.alpha = alpha;
        p.drag = 0.86F;
        p.rot = r.nextFloat() * 360.0F;
        p.spin = (r.nextFloat() - 0.5F) * 5.0F;
        return p;
    }

    public static P spark(StadiumEntity st, double floor, Vec3 at, Vec3 v, float width, int life, float[] col) {
        P p = add(Kind.SPARK, st, floor, at.x, at.y, at.z, v.x, v.y, v.z);
        p.r = col[0];
        p.g = col[1];
        p.b = col[2];
        p.size = p.sizeEnd = width;
        p.life = Math.max(3, (int)(life * (0.6F + 0.7F * Minecraft.getInstance().level.random.nextFloat())));
        p.drag = 0.93F;
        p.gravity = 0.022F;
        return p;
    }

    public static P ember(StadiumEntity st, double floor, Vec3 at, Vec3 v, float size, int life, float[] col) {
        P p = add(Kind.EMBER, st, floor, at.x, at.y, at.z, v.x, v.y, v.z);
        p.r = col[0];
        p.g = col[1];
        p.b = col[2];
        p.size = size;
        p.sizeEnd = size * 0.3F;
        p.life = life;
        p.drag = 0.95F;
        p.gravity = -0.0035F;
        p.wob = Minecraft.getInstance().level.random.nextFloat() * 6.28F;
        return p;
    }

    public static P debris(StadiumEntity st, double floor, Vec3 at, Vec3 v, float size, int life) {
        RandomSource r = Minecraft.getInstance().level.random;
        P p = add(Kind.DEBRIS, st, floor, at.x, at.y, at.z, v.x, v.y, v.z);
        p.size = size;
        p.sizeEnd = size;
        p.life = life;
        p.drag = 0.98F;
        p.gravity = 0.038F;
        p.light = lightAt(at.x, at.y, at.z);
        p.rot = r.nextFloat() * 360.0F;
        p.spin = (r.nextFloat() - 0.5F) * 50.0F;
        return p;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !LIVE.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != level) {
                LIVE.clear();
            } else if (!mc.isPaused()) {
                LIVE.removeIf(p -> !p.tick());
            }
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty() || Minecraft.getInstance().level != level) {
            return;
        }
        float partial = VClient.partialTick();
        Vec3 cam = e.getCamera().getPosition();
        Quaternionf q = e.getCamera().rotation();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(q);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(q);
        MultiBufferSource.BufferSource buf = Minecraft.getInstance().renderBuffers().bufferSource();
        Matrix4f m = new Matrix4f();
        List<P> dust = new ArrayList<>();
        VertexConsumer solid = buf.getBuffer(RenderType.entityCutoutNoCull(CHUNK));
        for (P p : LIVE) {
            if (p.kind == Kind.DUST) {
                dust.add(p);
            } else if (p.kind == Kind.DEBRIS) {
                debris(solid, m, p, cam, partial);
            }
        }
        // far to near, so overlapping clouds blend correctly
        dust.sort((a, b) -> Double.compare(dist(b, cam), dist(a, cam)));
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(PUFF));
        for (P p : dust) {
            puff(vc, m, p, cam, right, up, partial);
        }
        buf.endBatch(RenderType.entityTranslucentEmissive(PUFF));
        vc = buf.getBuffer(RenderType.entityTranslucentEmissive(SPARK));
        for (P p : LIVE) {
            if (p.kind == Kind.SPARK) {
                streak(vc, m, p, cam, partial);
            }
        }
        vc = buf.getBuffer(RenderType.eyes(Fx.FLARE));
        for (P p : LIVE) {
            if (p.kind == Kind.EMBER) {
                float k = 1.0F - (p.age + partial) / p.life;
                float s = p.sizeAt(partial);
                quad(vc, m, pos(p, cam, partial), right, up, s, s, 0.0F, 0.0F, 1.0F, 1.0F, p.r * k, p.g * k, p.b * k, 1.0F);
            }
        }
        buf.endBatch();
    }

    private static double dist(P p, Vec3 c) {
        double x = p.x - c.x;
        double y = p.y - c.y;
        double z = p.z - c.z;
        return x * x + y * y + z * z;
    }

    private static Vector3f pos(P p, Vec3 cam, float partial) {
        return new Vector3f(
            (float)(Mth.lerp(partial, p.xo, p.x) - cam.x), (float)(Mth.lerp(partial, p.yo, p.y) - cam.y), (float)(Mth.lerp(partial, p.zo, p.z) - cam.z)
        );
    }

    private static void puff(VertexConsumer vc, Matrix4f m, P p, Vec3 cam, Vector3f right, Vector3f up, float partial) {
        float k = Mth.clamp((p.age + partial) / p.life, 0.0F, 0.999F);
        int frame = (int)(k * 16.0F);
        float u = (frame % 4) * 0.25F;
        float v = (frame / 4) * 0.25F;
        float a = p.alpha * Math.min(1.0F, (p.age + partial) / 1.5F) * (1.0F - k * k * 0.75F);
        float c = Mth.cos((p.rot + p.spin * partial) * Mth.DEG_TO_RAD);
        float s = Mth.sin((p.rot + p.spin * partial) * Mth.DEG_TO_RAD);
        Vector3f rx = new Vector3f(right).mul(c).add(new Vector3f(up).mul(s));
        Vector3f ry = new Vector3f(up).mul(c).sub(new Vector3f(right).mul(s));
        float sz = p.sizeAt(partial);
        quad(vc, m, pos(p, cam, partial), rx, ry, sz, sz, u, v, u + 0.25F, v + 0.25F, p.r * p.light, p.g * p.light, p.b * p.light, a);
    }

    static void quad(
        VertexConsumer vc, Matrix4f m, Vector3f o, Vector3f rx, Vector3f ry, float w, float h, float u0, float v0, float u1, float v1, float r, float g, float b, float a
    ) {
        float hw = w * 0.5F;
        float hh = h * 0.5F;
        vert(vc, m, o.x - rx.x * hw - ry.x * hh, o.y - rx.y * hw - ry.y * hh, o.z - rx.z * hw - ry.z * hh, r, g, b, a, u0, v1);
        vert(vc, m, o.x + rx.x * hw - ry.x * hh, o.y + rx.y * hw - ry.y * hh, o.z + rx.z * hw - ry.z * hh, r, g, b, a, u1, v1);
        vert(vc, m, o.x + rx.x * hw + ry.x * hh, o.y + rx.y * hw + ry.y * hh, o.z + rx.z * hw + ry.z * hh, r, g, b, a, u1, v0);
        vert(vc, m, o.x - rx.x * hw + ry.x * hh, o.y - rx.y * hw + ry.y * hh, o.z - rx.z * hw + ry.z * hh, r, g, b, a, u0, v0);
    }

    static void vert(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, float g, float b, float a, float u, float v) {
        VClient.vertex(
            vc, m, null, x, y, z, Mth.clamp(r, 0.0F, 1.0F), Mth.clamp(g, 0.0F, 1.0F), Mth.clamp(b, 0.0F, 1.0F), Mth.clamp(a, 0.0F, 1.0F), u, v,
            OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0.0F, 1.0F, 0.0F
        );
    }

    /** A glowing line along the flight path: white hot when fresh, then the spark's own colour, then dark red. */
    private static void streak(VertexConsumer vc, Matrix4f m, P p, Vec3 cam, float partial) {
        Vector3f head = pos(p, cam, partial);
        Vector3f dir = new Vector3f((float)p.vx, (float)p.vy, (float)p.vz);
        float sp = dir.length();
        if (sp < 1.0E-3F) {
            return;
        }
        dir.div(sp);
        float len = Mth.clamp(sp * 2.4F, 0.06F, 1.5F);
        Vector3f side = new Vector3f(dir).cross(new Vector3f(head));
        if (side.lengthSquared() < 1.0E-6F) {
            return;
        }
        side.normalize().mul(p.size * 0.5F);
        float k = (p.age + partial) / p.life;
        float hot = Math.max(0.0F, 1.0F - k * 2.2F);
        float f = 1.0F - k * k;
        float r = p.r + (1.0F - p.r) * hot;
        float g = p.g * (1.0F - 0.5F * k) + (1.0F - p.g) * hot;
        float b = p.b * (1.0F - 0.7F * k) + (1.0F - p.b) * hot * 0.8F;
        float tx = head.x - dir.x * len;
        float ty = head.y - dir.y * len;
        float tz = head.z - dir.z * len;
        for (int s = -1; s <= 1; s += 2) {
            vert(vc, m, tx - side.x * s, ty - side.y * s, tz - side.z * s, r, g, b, f, 0.0F, 0.0F);
            vert(vc, m, tx + side.x * s, ty + side.y * s, tz + side.z * s, r, g, b, f, 0.0F, 1.0F);
            vert(vc, m, head.x + side.x * s, head.y + side.y * s, head.z + side.z * s, r, g, b, f, 1.0F, 1.0F);
            vert(vc, m, head.x - side.x * s, head.y - side.y * s, head.z - side.z * s, r, g, b, f, 1.0F, 0.0F);
        }
    }

    private static final float[][] CUBE = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private static void debris(VertexConsumer vc, Matrix4f m, P p, Vec3 cam, float partial) {
        float left = p.life - p.age - partial;
        cube(vc, m, pos(p, cam, partial), p.size * Mth.clamp(left / 8.0F, 0.0F, 1.0F), (p.rot + p.spin * partial) * Mth.DEG_TO_RAD, p.light);
    }

    /** A rough little rock, flat shaded per face. */
    static void cube(VertexConsumer vc, Matrix4f m, Vector3f o, float size, float rot, float light) {
        Quaternionf q = new Quaternionf().rotateXYZ(rot, rot * 0.7F, rot * 0.4F);
        float h = size * 0.5F;
        for (float[] f : CUBE) {
            Vector3f n = new Vector3f(f[0], f[1], f[2]);
            Vector3f a = new Vector3f(f[1], f[2], f[0]).rotate(q).mul(h);
            Vector3f b = new Vector3f(f[2], f[0], f[1]).rotate(q).mul(h * 0.8F);
            n.rotate(q);
            float s = light * (0.62F + 0.38F * Math.max(0.0F, n.y));
            Vector3f c = n.mul(h).add(o);
            for (int i = 0; i < 4; i++) {
                int sa = i == 0 || i == 3 ? -1 : 1;
                int sb = i < 2 ? -1 : 1;
                vert(vc, m, c.x + a.x * sa + b.x * sb, c.y + a.y * sa + b.y * sb, c.z + a.z * sa + b.z * sb, s * 0.8F, s * 0.78F, s * 0.76F, 1.0F, sa * 0.5F + 0.5F, sb * 0.5F + 0.5F);
            }
        }
    }
}
