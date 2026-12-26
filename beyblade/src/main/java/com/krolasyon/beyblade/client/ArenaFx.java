package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.entity.ArenaZones;
import com.krolasyon.beyblade.entity.StadiumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ArenaFx {
    private static final ResourceLocation SAND = tex("arena_sand");
    private static final ResourceLocation BURN = tex("arena_burn");
    private static final ResourceLocation GLOW = tex("arena_glow");
    private static final ResourceLocation CRATER = tex("arena_crater");
    private static final ResourceLocation CHUNK = tex("arena_chunk");
    private static final ResourceLocation CRACKS = tex("cracks");
    private static final float[][] FACES = new float[][]{
        {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}, {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, -1.0F}
    };

    private static ResourceLocation tex(String n) {
        return V.rl("librabeyblade", "textures/fx/" + n + ".png");
    }

    private ArenaFx() {
    }

    static ArenaFx.State state(StadiumEntity st) {
        if (!(st.clientFx instanceof ArenaFx.State)) {
            st.clientFx = new ArenaFx.State();
        }

        return (ArenaFx.State)st.clientFx;
    }

    public static void throwChunk(Entity from, Entity target, float delay, float flight, int k) {
        StadiumEntity st = StadiumEntity.near(from);
        if (st != null) {
            ArenaFx.State s = state(st);
            Random r = new Random((long)from.tickCount * 31L + (long)k);
            double a = r.nextDouble() * Math.PI * 2.0;
            double rr = 0.9 + r.nextDouble() * 1.6;
            ArenaFx.Chunk c = new ArenaFx.Chunk();
            c.x = from.getX() - st.getX() + Math.cos(a) * rr;
            c.z = from.getZ() - st.getZ() + Math.sin(a) * rr;
            c.y = StadiumEntity.surface(Math.sqrt(c.x * c.x + c.z * c.z)) - 0.15;
            c.sx = c.x;
            c.sy = c.y;
            c.sz = c.z;
            c.size = 0.28F + r.nextFloat() * 0.22F;
            c.wx = (r.nextFloat() - 0.5F) * 0.5F;
            c.wy = (r.nextFloat() - 0.5F) * 0.5F;
            c.wz = (r.nextFloat() - 0.5F) * 0.5F;
            c.target = target.getId();
            c.launch = delay;
            c.flight = flight;
            c.side = (k % 2 == 0 ? 1.0F : -1.0F) * (1.0F + (float)(k % 3) * 0.4F);
            c.life = 260.0F;
            s.chunks.add(c);
            Level l = from.level();

            for (int i = 0; i < 6; i++) {
                l.addParticle(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()),
                    st.getX() + c.x,
                    st.getY() + c.sy + 0.2,
                    st.getZ() + c.z,
                    0.0,
                    0.15,
                    0.0
                );
            }
        }
    }

    private static void burst(ArenaFx.State s, StadiumEntity st, ArenaZones.Zone z, Random r) {
        int n = switch (z.type) {
            case 2 -> 8;
            case 3 -> 22;
            case 4 -> 12;
            default -> 0;
        };

        for (int i = 0; i < n; i++) {
            ArenaFx.Chunk c = new ArenaFx.Chunk();
            double a = r.nextDouble() * Math.PI * 2.0;
            double rr = (z.type == 3 ? 0.3 + r.nextDouble() * 0.6 : Math.sqrt(r.nextDouble())) * (double)z.r;
            c.x = (double)z.x + Math.cos(a) * rr;
            c.z = (double)z.z + Math.sin(a) * rr;
            c.y = StadiumEntity.surface(Math.sqrt(c.x * c.x + c.z * c.z)) + 0.1;
            double out = z.type == 3 ? 0.12 + r.nextDouble() * 0.18 : 0.04 + r.nextDouble() * 0.08;
            c.vx = Math.cos(a) * out;
            c.vz = Math.sin(a) * out;
            c.vy = (z.type == 3 ? 0.35 : 0.22) + r.nextDouble() * 0.25;
            c.size = (z.type == 3 ? 0.22F : 0.14F) + r.nextFloat() * 0.25F;
            c.wx = (r.nextFloat() - 0.5F) * 0.6F;
            c.wy = (r.nextFloat() - 0.5F) * 0.6F;
            c.wz = (r.nextFloat() - 0.5F) * 0.6F;
            c.glow = z.type == 2;
            c.life = 220.0F + r.nextFloat() * 160.0F;
            s.chunks.add(c);
        }

        Level l = st.level();
        int dust = z.type == 1 ? 60 : 24;

        for (int i = 0; i < dust; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double rr = Math.sqrt(r.nextDouble()) * (double)z.r;
            double x = (double)z.x + Math.cos(a) * rr;
            double zz = (double)z.z + Math.sin(a) * rr;
            double y = StadiumEntity.surface(Math.sqrt(x * x + zz * zz)) + 0.1;
            l.addParticle(
                new BlockParticleOption(ParticleTypes.BLOCK, z.type == 1 ? Blocks.SAND.defaultBlockState() : Blocks.GRAY_CONCRETE.defaultBlockState()),
                st.getX() + x,
                st.getY() + y,
                st.getZ() + zz,
                Math.cos(a) * 0.1,
                0.2,
                Math.sin(a) * 0.1
            );
        }
    }

    private static void shatter(ArenaFx.State s, StadiumEntity st, ArenaFx.Chunk c, Random r) {
        for (int i = 0; i < 5; i++) {
            ArenaFx.Chunk p = new ArenaFx.Chunk();
            p.x = c.x;
            p.y = c.y;
            p.z = c.z;
            double a = r.nextDouble() * Math.PI * 2.0;
            p.vx = Math.cos(a) * 0.15 + c.vx * 0.2;
            p.vz = Math.sin(a) * 0.15 + c.vz * 0.2;
            p.vy = 0.2 + r.nextDouble() * 0.2;
            p.size = c.size * (0.35F + r.nextFloat() * 0.25F);
            p.wx = (r.nextFloat() - 0.5F) * 0.8F;
            p.wy = (r.nextFloat() - 0.5F) * 0.8F;
            p.wz = (r.nextFloat() - 0.5F) * 0.8F;
            p.life = 160.0F + r.nextFloat() * 120.0F;
            s.chunks.add(p);
        }

        for (int i = 0; i < 10; i++) {
            st.level()
                .addParticle(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()),
                    st.getX() + c.x,
                    st.getY() + c.y,
                    st.getZ() + c.z,
                    (r.nextDouble() - 0.5) * 0.3,
                    0.15,
                    (r.nextDouble() - 0.5) * 0.3
                );
        }

        c.life = 0.0F;
    }

    private static void step(ArenaFx.State s, StadiumEntity st, float dt, float partial) {
        Random r = new Random();
        List<ArenaFx.Chunk> born = new ArrayList<>();

        for (ArenaFx.Chunk c : s.chunks) {
            c.age += dt;
            if (c.target >= 0) {
                Entity tg = st.level().getEntity(c.target);
                if (c.age < c.launch) {
                    float k = Mth.clamp(c.age / Math.max(1.0F, c.launch), 0.0F, 1.0F);
                    c.y = c.sy + 0.15 + 1.1 * Math.sin((double)k * Math.PI * 0.5);
                    c.rot.rotateXYZ(c.wx * dt, c.wy * dt, c.wz * dt);
                } else if (tg == null) {
                    c.target = -1;
                    c.vy = 0.1;
                } else {
                    float f = (c.age - c.launch) / c.flight;
                    double tx = Mth.lerp((double)partial, tg.xo, tg.getX()) - st.getX();
                    double ty = Mth.lerp((double)partial, tg.yo, tg.getY()) - st.getY() + 0.3;
                    double tz = Mth.lerp((double)partial, tg.zo, tg.getZ()) - st.getZ();
                    double fx = c.sx;
                    double fy = c.sy + 1.25;
                    double fz = c.sz;
                    double dx = tx - fx;
                    double dz = tz - fz;
                    double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
                    double sxn = -dz / len;
                    double szn = dx / len;
                    float ff = Math.min(1.0F, f);
                    double swing = (double)c.side * Math.sin((double)ff * Math.PI);
                    double nx = fx + dx * (double)ff + sxn * swing;
                    double ny = fy + (ty - fy) * (double)ff + 0.8 * Math.sin((double)ff * Math.PI);
                    double nz = fz + dz * (double)ff + szn * swing;
                    c.vx = (nx - c.x) / (double)Math.max(dt, 0.05F);
                    c.vy = (ny - c.y) / (double)Math.max(dt, 0.05F);
                    c.vz = (nz - c.z) / (double)Math.max(dt, 0.05F);
                    c.x = nx;
                    c.y = ny;
                    c.z = nz;
                    c.rot.rotateXYZ(c.wx * 3.0F * dt, c.wy * 3.0F * dt, c.wz * 3.0F * dt);
                    if (f >= 1.0F) {
                        born.add(c);
                    }
                }
            } else if (!c.resting) {
                c.vy -= 0.04 * (double)dt;
                c.x = c.x + c.vx * (double)dt;
                c.y = c.y + c.vy * (double)dt;
                c.z = c.z + c.vz * (double)dt;
                c.rot.rotateXYZ(c.wx * dt, c.wy * dt, c.wz * dt);
                double rr = Math.sqrt(c.x * c.x + c.z * c.z);
                double floor = (rr < 11.1 ? StadiumEntity.surface(rr) : StadiumEntity.surface(Math.min(rr, 14.0))) + (double)c.size * 0.4;
                if (c.y < floor) {
                    c.y = floor;
                    if (Math.abs(c.vy) < 0.06) {
                        c.vy = 0.0;
                        c.vx *= 0.7;
                        c.vz *= 0.7;
                        if (c.vx * c.vx + c.vz * c.vz < 1.0E-4) {
                            c.resting = true;
                        }
                    } else {
                        c.vy = -c.vy * 0.35;
                        c.vx *= 0.75;
                        c.vz *= 0.75;
                        c.wx *= 0.7F;
                        c.wy *= 0.7F;
                        c.wz *= 0.7F;
                    }

                    if (rr < 10.5 && rr > 0.05) {
                        c.vx = c.vx - c.x / rr * 0.004 * (double)dt;
                        c.vz = c.vz - c.z / rr * 0.004 * (double)dt;
                    }
                }
            }
        }

        for (ArenaFx.Chunk cx : born) {
            s.chunks.remove(cx);
            cx.target = -1;
            shatter(s, st, cx, r);
        }

        s.chunks.removeIf(cx -> cx.age > cx.life);
    }

    public static void render(StadiumEntity st, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        ArenaFx.State s = state(st);
        float now = (float)st.level().getGameTime() + partial;
        List<ArenaZones.Zone> zones = st.zones.all();
        Random r = new Random();

        for (ArenaZones.Zone z : zones) {
            if (s.seen.add(z.id) && now - (float)z.born < 40.0F) {
                burst(s, st, z, r);
            }
        }

        float dt = s.last < 0.0F ? 0.0F : Mth.clamp(now - s.last, 0.0F, 3.0F);
        s.last = now;
        step(s, st, dt, partial);
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int layer = 0;

        for (ArenaZones.Zone zx : zones) {
            float k = zx.strength(now);
            if (!(k <= 0.0F)) {
                float base = 0.03F * (float)Math.min(layer++, 8);
                float age = now - (float)zx.born;
                float grow = Mth.clamp(age / 25.0F, 0.0F, 1.0F);
                grow = 1.0F - (1.0F - grow) * (1.0F - grow);
                switch (zx.type) {
                    case 1:
                        float swirl = 3.0F * (1.0F - (float)Math.exp((double)(-age / 70.0F)));
                        disc(
                            buf.getBuffer(RenderType.entityTranslucent(SAND)),
                            m,
                            n,
                            zx,
                            zx.r * grow,
                            swirl + (float)zx.id,
                            1.0F,
                            1.0F,
                            1.0F,
                            k,
                            light,
                            0.03F + base,
                            0.045F,
                            now
                        );
                        break;
                    case 2:
                        disc(
                            buf.getBuffer(RenderType.entityTranslucent(BURN)),
                            m,
                            n,
                            zx,
                            zx.r * grow,
                            (float)zx.id * 1.7F,
                            1.0F,
                            1.0F,
                            1.0F,
                            k * 0.95F,
                            light,
                            0.035F + base,
                            0.0F,
                            now
                        );
                        float pulse = 0.65F + 0.35F * Mth.sin(now * 0.15F + (float)zx.id);
                        disc(
                            buf.getBuffer(RenderType.entityTranslucentEmissive(GLOW)),
                            m,
                            n,
                            zx,
                            zx.r * grow,
                            (float)zx.id * 1.7F,
                            1.0F,
                            1.0F,
                            1.0F,
                            k * pulse,
                            15728880,
                            0.045F + base,
                            0.0F,
                            now
                        );
                        break;
                    case 3:
                        disc(
                            buf.getBuffer(RenderType.entityTranslucent(CRATER)),
                            m,
                            n,
                            zx,
                            zx.r * grow,
                            (float)zx.id * 2.3F,
                            1.0F,
                            1.0F,
                            1.0F,
                            k,
                            light,
                            0.05F + base,
                            0.0F,
                            now
                        );
                        break;
                    default:
                        disc(
                            buf.getBuffer(RenderType.entityTranslucent(CRACKS)),
                            m,
                            n,
                            zx,
                            zx.r * grow,
                            (float)zx.id * 0.9F,
                            0.2F,
                            0.2F,
                            0.24F,
                            k,
                            light,
                            0.04F + base,
                            0.0F,
                            now
                        );
                }
            }
        }

        VertexConsumer cv = buf.getBuffer(RenderType.entityCutoutNoCull(CHUNK));

        for (ArenaZones.Zone zxx : zones) {
            if (zxx.type == 3 && !(now - (float)zxx.born < 8.0F)) {
                float k = zxx.strength(now);
                Random rr = new Random((long)zxx.id * 977L);

                for (int i = 0; i < 16; i++) {
                    double a = rr.nextDouble() * Math.PI * 2.0;
                    double d = (double)zxx.r * (0.75 + rr.nextDouble() * 0.3);
                    double x = (double)zxx.x + Math.cos(a) * d;
                    double zz = (double)zxx.z + Math.sin(a) * d;
                    float size = (0.18F + rr.nextFloat() * 0.3F) * k;
                    double y = StadiumEntity.surface(Math.sqrt(x * x + zz * zz)) + (double)size * 0.25;
                    Quaternionf q = new Quaternionf().rotateXYZ(rr.nextFloat() * 0.8F, rr.nextFloat() * 6.28F, rr.nextFloat() * 0.8F);
                    box(cv, pose, x, y, zz, size, q, 0.9F, 0.9F, 0.95F, light);
                }
            }
        }

        for (ArenaFx.Chunk c : s.chunks) {
            if (!c.glow) {
                float fade = Mth.clamp((c.life - c.age) / 40.0F, 0.0F, 1.0F);
                box(cv, pose, c.x, c.y, c.z, c.size * (0.3F + 0.7F * fade), c.rot, 1.0F, 1.0F, 1.0F, light);
            }
        }

        VertexConsumer gv = null;

        for (ArenaFx.Chunk cx : s.chunks) {
            if (cx.glow) {
                if (gv == null) {
                    gv = buf.getBuffer(RenderType.entityTranslucentEmissive(CHUNK));
                }

                float fade = Mth.clamp((cx.life - cx.age) / 40.0F, 0.0F, 1.0F);
                float g = Mth.clamp(1.0F - cx.age / 120.0F, 0.0F, 1.0F);
                box(gv, pose, cx.x, cx.y, cx.z, cx.size * (0.3F + 0.7F * fade), cx.rot, 1.0F, 0.45F + 0.4F * (1.0F - g), 0.2F, 15728880);
            }
        }
    }

    private static void disc(
        VertexConsumer vc,
        Matrix4f m,
        Matrix3f n,
        ArenaZones.Zone z,
        float r,
        float rot,
        float cr,
        float cg,
        float cb,
        float a,
        int light,
        float lift,
        float dune,
        float now
    ) {
        if (!(r < 0.05F)) {
            int G = 14;
            float co = Mth.cos(rot);
            float si = Mth.sin(rot);
            float[][][] p = new float[G + 1][G + 1][];

            for (int i = 0; i <= G; i++) {
                for (int j = 0; j <= G; j++) {
                    float u = (float)i / (float)G * 2.0F - 1.0F;
                    float v = (float)j / (float)G * 2.0F - 1.0F;
                    float x = z.x + (u * co - v * si) * r;
                    float zz = z.z + (u * si + v * co) * r;
                    float d = Math.min(1.0F, (float)Math.sqrt((double)(u * u + v * v)));
                    float y = (float)StadiumEntity.surface(Math.sqrt((double)(x * x + zz * zz))) + lift;
                    if (dune > 0.0F) {
                        float rip = Mth.sin(d * 14.0F + (float)Math.atan2((double)v, (double)u) * 3.0F + now * 0.02F);
                        y += dune * (1.0F - d * d) * (0.6F + 0.4F * rip);
                    }

                    p[i][j] = new float[]{x, y, zz, (u + 1.0F) * 0.5F, (v + 1.0F) * 0.5F};
                }
            }

            for (int i = 0; i < G; i++) {
                for (int j = 0; j < G; j++) {
                    float[][] q = new float[][]{p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j]};

                    for (float[] w : q) {
                        VClient.vertex(vc, m, n, w[0], w[1], w[2], cr, cg, cb, a, w[3], w[4], OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
                    }
                }
            }
        }
    }

    static void box(VertexConsumer vc, PoseStack pose, double x, double y, double z, float s, Quaternionf q, float r, float g, float b, int light) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(q);
        pose.scale(s, s * 0.6F, s * 0.85F);
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        for (int f = 0; f < 6; f++) {
            Vector3f nn = new Vector3f(FACES[f][0], FACES[f][1], FACES[f][2]);
            Vector3f t1 = Math.abs(nn.y) > 0.5F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
            Vector3f t2 = new Vector3f(nn).cross(t1);
            float shade = f == 0 ? 1.0F : (f == 1 ? 0.45F : 0.68F);
            float[][] cs = new float[][]{{-1.0F, -1.0F}, {-1.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, -1.0F}};

            for (float[] c : cs) {
                float px = (nn.x + t1.x * c[0] + t2.x * c[1]) * 0.5F;
                float py = (nn.y + t1.y * c[0] + t2.y * c[1]) * 0.5F;
                float pz = (nn.z + t1.z * c[0] + t2.z * c[1]) * 0.5F;
                VClient.vertex(
                    vc,
                    m,
                    n,
                    px,
                    py,
                    pz,
                    r * shade,
                    g * shade,
                    b * shade,
                    1.0F,
                    (c[0] + 1.0F) * 0.25F + (float)f * 0.1F,
                    (c[1] + 1.0F) * 0.25F,
                    OverlayTexture.NO_OVERLAY,
                    light,
                    nn.x,
                    nn.y,
                    nn.z
                );
            }
        }

        pose.popPose();
    }

    static final class Chunk {
        double x;
        double y;
        double z;
        double vx;
        double vy;
        double vz;
        final Quaternionf rot = new Quaternionf();
        float wx;
        float wy;
        float wz;
        float size;
        float age;
        float life;
        boolean glow;
        boolean resting;
        int target = -1;
        float launch;
        float flight;
        double sx;
        double sy;
        double sz;
        float side;
    }

    static final class State {
        final List<ArenaFx.Chunk> chunks = new ArrayList<>();
        final Set<Integer> seen = new HashSet<>();
        float last = -1.0F;
    }
}
