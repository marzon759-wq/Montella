package dev.rev.denji;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
final class CineFX {
    private static final Minecraft MC = Minecraft.getInstance();
    static final RandomSource R = RandomSource.create();
    private static final int PUFFS = 900;
    private static final int CHUNKS = 170;
    private static final int STREAKS = 700;
    private static final List<CineFX.Puff> puffs = new ArrayList<>();
    private static final List<CineFX.Streak> streaks = new ArrayList<>();
    private static final List<CineFX.Chunk> chunks = new ArrayList<>();
    private static final List<CineFX.Fx> live = new ArrayList<>();
    private static final List<CineFX.Ghost> ghosts = new ArrayList<>();
    private static float dark;
    private static float darkO;
    private static float darkGoal;
    private static int darkTicks;
    private static int darkTint;
    private static int keep;
    private static boolean capturing;
    private static final IchigoFX.Ink BLOOD = new IchigoFX.Ink(2753283, 10095112, 14686216, 16771554, 15738900);
    static final RenderType GLOW = CineFX.Paints.of("glow", true);
    static final RenderType RING = CineFX.Paints.of("ring", true);
    static final RenderType STREAK = CineFX.Paints.of("streak", true);
    static final RenderType FLARE = CineFX.Paints.of("flare", true);
    static final RenderType FIRE = CineFX.Paints.of("smoke", true);
    static final RenderType SMOKE = CineFX.Paints.of("smoke", false);
    static final RenderType CRACK = CineFX.Paints.of("crack", false);
    static final RenderType EMBER = CineFX.Paints.of("crack", true);
    private static final RenderType SILHOUETTE = CineFX.Ghosts.TYPE;
    private static final BufferSource CANVAS = canvas();
    private static double ease = 1.0;

    private CineFX() {
    }

    static IchigoFX.Ink ink(int form) {
        return form <= 3 ? BLOOD : IchigoFX.ink(form);
    }

    static int color(int form) {
        return ink(form).glow();
    }

    private static BufferSource canvas() {
        LinkedHashMap<RenderType, BufferBuilder> m = new LinkedHashMap<>();

        for (RenderType t : new RenderType[]{SMOKE, CRACK, IchigoFX.Paint.PEN, SILHOUETTE, EMBER, FIRE, GLOW, RING, STREAK, FLARE}) {
            if (t == IchigoFX.Paint.PEN) {
                for (RenderType w : WangFX.DARK) {
                    m.put(w, new BufferBuilder(16384));
                }

                for (RenderType w : GarouFX.DARK) {
                    m.put(w, new BufferBuilder(16384));
                }
            }

            m.put(t, new BufferBuilder(65536));
        }

        for (RenderType w : WangFX.LIGHT) {
            m.put(w, new BufferBuilder(16384));
        }

        for (RenderType w : GarouFX.LIGHT) {
            m.put(w, new BufferBuilder(16384));
        }

        return MultiBufferSource.immediateWithBuffers(m, new BufferBuilder(4096));
    }

    static CineFX.Fx add(int life, final CineFX.Draw d) {
        CineFX.Fx f = new CineFX.Fx() {
            @Override
            void draw(CineFX.Brush b, float t) {
                d.at(b, t);
            }
        };
        f.life = life;
        live.add(f);
        return f;
    }

    static CineFX.Fx add(int life, final CineFX.Draw d, final Runnable each) {
        CineFX.Fx f = new CineFX.Fx() {
            @Override
            void draw(CineFX.Brush b, float t) {
                d.at(b, t);
            }

            @Override
            void tick() {
                each.run();
            }
        };
        f.life = life;
        live.add(f);
        return f;
    }

    static double smooth(double k) {
        return k * k * (3.0 - 2.0 * k);
    }

    static double r() {
        return R.nextDouble() * 2.0 - 1.0;
    }

    static Vec3 ball() {
        Vec3 v;
        do {
            v = new Vec3(r(), r(), r());
        } while (v.lengthSqr() > 1.0 || v.lengthSqr() < 0.01);

        return v;
    }

    private static void breathe() {
        int fps = MC.getFps();
        double want = fps > 0 && fps < 50 ? (fps >= 36 ? 0.7 : (fps >= 24 ? 0.45 : 0.28)) : 1.0;
        ease = ease + (want - ease) * 0.08;
    }

    static int amount(double n) {
        ParticleStatus s = (ParticleStatus)MC.options.particles().get();
        double k = n * (s == ParticleStatus.ALL ? 1.0 : (s == ParticleStatus.DECREASED ? 0.6 : 0.3)) * ease;
        return (int)k + (R.nextDouble() < k - (double)((int)k) ? 1 : 0);
    }

    private static float shade(Vec3 p) {
        BlockPos b = BlockPos.containing(p.x, p.y + 0.6, p.z);
        float sky = (float)Math.max(0, MC.level.getBrightness(LightLayer.SKY, b) - MC.level.getSkyDarken()) / 15.0F;
        float lamp = (float)MC.level.getBrightness(LightLayer.BLOCK, b) / 15.0F;
        return Mth.clamp(0.26F + 0.74F * Math.max(sky, lamp), 0.0F, 1.0F);
    }

    static int dim(int c, float k) {
        return (int)((float)(c >> 16 & 0xFF) * k) << 16 | (int)((float)(c >> 8 & 0xFF) * k) << 8 | (int)((float)(c & 0xFF) * k);
    }

    static void puff(Vec3 p, Vec3 v, float size, float grow, int life, int color, float alpha) {
        if (puffs.size() < 900) {
            CineFX.Puff q = new CineFX.Puff();
            q.p = q.o = p;
            q.v = v;
            q.size = size;
            q.grow = grow;
            q.life = life;
            q.color = q.to = color;
            q.alpha = alpha;
            q.frame = R.nextInt(4);
            q.turn = R.nextFloat() * 6.28F;
            q.spin = (R.nextFloat() - 0.5F) * 0.09F;
            q.rise = 0.004F;
            puffs.add(q);
        }
    }

    static void flame(Vec3 p, Vec3 v, float size, float grow, int life, int color, int to, float alpha) {
        if (puffs.size() < 900) {
            puff(p, v, size, grow, life, color, alpha);
            CineFX.Puff q = puffs.get(puffs.size() - 1);
            q.fire = true;
            q.to = to;
            q.rise = 0.012F;
        }
    }

    static void spark(Vec3 p, Vec3 v, float w, float len, int life, int color, float fall) {
        if (streaks.size() < 700) {
            CineFX.Streak s = new CineFX.Streak();
            s.p = s.o = p;
            s.v = v;
            s.w = w;
            s.len = len;
            s.life = life;
            s.color = color;
            s.fall = fall;
            streaks.add(s);
        }
    }

    static Vec3 under(Vec3 at) {
        MutableBlockPos q = new MutableBlockPos();

        for (int i = 0; i <= 12; i++) {
            BlockState s = MC.level.getBlockState(q.set(Mth.floor(at.x), Mth.floor(at.y + 0.4) - i, Mth.floor(at.z)));
            if (!s.isAir() && s.isCollisionShapeFullBlock(MC.level, q)) {
                return new Vec3(at.x, Math.min(at.y, (double)q.getY() + 1.02), at.z);
            }
        }

        return at;
    }

    static BlockState ground(Vec3 at) {
        MutableBlockPos q = new MutableBlockPos();

        for (int i = 0; i <= 7; i++) {
            BlockState s = MC.level.getBlockState(q.set(Mth.floor(at.x), Mth.floor(at.y + 0.4) - i, Mth.floor(at.z)));
            if (!s.isAir() && s.getFluidState().isEmpty() && s.isCollisionShapeFullBlock(MC.level, q)) {
                return s;
            }
        }

        return null;
    }

    static int dust(BlockState s, Vec3 at) {
        if (s != null && s.is(Blocks.GRASS_BLOCK)) {
            s = Blocks.DIRT.defaultBlockState();
        }

        int c = s == null ? 9077624 : s.getMapColor(MC.level, BlockPos.containing(at)).col;
        return dim(IchigoFX.mix(c, 12169378, 0.62F), shade(at.add(0.0, 1.0, 0.0)));
    }

    static CineFX.Chunk chunk(BlockState s, Vec3 p, Vec3 v, float size, int life) {
        if (chunks.size() < 170 && s != null && s.getRenderShape() == RenderShape.MODEL) {
            CineFX.Chunk c = new CineFX.Chunk();
            c.state = s;
            c.p = c.o = p;
            c.v = v;
            c.size = size;
            c.life = life;
            Vec3 a = ball().normalize();
            c.axis = new Vector3f((float)a.x, (float)a.y, (float)a.z);
            c.spin = 10.0F + R.nextFloat() * 26.0F;
            c.light = LevelRenderer.getLightColor(MC.level, BlockPos.containing(p.x, p.y + 1.0, p.z));
            chunks.add(c);
            return c;
        } else {
            return null;
        }
    }

    static void quake(Saga.Quake q) {
        if (MC.level != null && MC.player != null) {
            List<BlockState> what = new ArrayList<>();

            for (int id : q.blocks()) {
                what.add(Block.stateById(id));
            }

            if (!q.crater()) {
                int n = amount((double)Math.min(4, what.size()));

                for (int i = 0; i < n; i++) {
                    BlockState s = what.get(R.nextInt(what.size()));
                    Vec3 v = q.way().scale(-0.16 + R.nextDouble() * 0.5).add(ball().scale(0.3)).add(0.0, 0.24 + R.nextDouble() * 0.3, 0.0);
                    chunk(s, q.at().add(ball().scale((double)q.radius() * 0.7)), v, 0.14F + R.nextFloat() * 0.5F, 30 + R.nextInt(24));
                    if (i % 2 == 0) {
                        puff(
                            q.at().add(ball()),
                            q.way().scale(-0.05).add(ball().scale(0.09)),
                            0.7F,
                            0.07F,
                            26 + R.nextInt(16),
                            dust(s, q.at()),
                            0.55F
                        );
                    }
                }
            } else {
                slabs(q.at(), q.radius(), what);
                if (!what.isEmpty()) {
                    int n = amount(Math.min(26.0, 6.0 + (double)q.radius() * 2.6));

                    for (int ix = 0; ix < n; ix++) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        double out = 0.12 + R.nextDouble() * 0.4;
                        chunk(
                            what.get(R.nextInt(what.size())),
                            q.at().add(Math.cos(a) * (double)q.radius() * 0.5, 0.4, Math.sin(a) * (double)q.radius() * 0.5),
                            new Vec3(Math.cos(a) * out, 0.35 + R.nextDouble() * (0.45 + (double)q.radius() * 0.05), Math.sin(a) * out),
                            0.16F + R.nextFloat() * R.nextFloat() * 0.75F,
                            40 + R.nextInt(30)
                        );
                    }
                }
            }
        }
    }

    private static void slabs(Vec3 at, float radius, List<BlockState> what) {
        int n = amount((double)Mth.clamp((int)(radius * 2.4F), 6, 20));

        for (int ring = 0; ring < 1; ring++) {
            for (int i = 0; i < n; i++) {
                double a = ((double)i + R.nextDouble() * 0.7) * Math.PI * 2.0 / (double)n;
                double far = (double)radius * (0.93 + (double)ring * 0.42) + R.nextDouble() * 0.7;
                Vec3 p = at.add(Math.cos(a) * far, 0.0, Math.sin(a) * far);
                double y = CineFX.Saga2.floor(p.x, at.y + 2.5, p.z);
                if (!Double.isNaN(y) && !(Math.abs(y - at.y) > 4.0)) {
                    BlockState s = !what.isEmpty() && R.nextInt(3) != 0 ? what.get(R.nextInt(what.size())) : ground(new Vec3(p.x, y, p.z));
                    float size = (0.75F + R.nextFloat() * 0.8F) * (ring == 0 ? 1.0F : 0.62F) * Math.min(1.5F, 0.7F + radius * 0.07F);
                    CineFX.Chunk c = chunk(s, new Vec3(p.x, y - (double)size * 0.12, p.z), Vec3.ZERO, size, 46 + R.nextInt(34));
                    if (c != null) {
                        c.slab = c.still = true;
                        c.yaw = (float)(-Math.toDegrees(a)) + 90.0F + (float)r() * 16.0F;
                        c.lean = 28.0F + R.nextFloat() * 34.0F - (float)(ring * 10);
                        c.light = LevelRenderer.getLightColor(MC.level, BlockPos.containing(p.x, y + 0.5, p.z));
                    }
                }
            }
        }
    }

    static void survey(List<int[]> cells, Vec3 mid, float size) {
        cells.clear();
        MutableBlockPos q = new MutableBlockPos();
        int r = Mth.ceil(size);
        int bx = Mth.floor(mid.x);
        int by = Mth.floor(mid.y);
        int bz = Mth.floor(mid.z);

        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z <= r * r + 2) {
                    for (int y = 4; y >= -9; y--) {
                        BlockState s = MC.level.getBlockState(q.set(bx + x, by + y, bz + z));
                        if (!s.isAir()) {
                            VoxelShape shape = s.getCollisionShape(MC.level, q);
                            if (!shape.isEmpty()) {
                                if (y < 4) {
                                    cells.add(new int[]{bx + x, bz + z, (int)Math.round(((double)(by + y) + shape.max(Axis.Y)) * 16.0)});
                                }
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    static void boom(Vec3 at, float power, IchigoFX.Ink ink, boolean full, boolean huge) {
        BlockState g = ground(at);
        int c = dust(g, at);
        if (g != null) {
            int n = amount((double)(8.0F + power * (float)(huge ? 11 : 5)));

            for (int i = 0; i < n; i++) {
                double a = ((double)i + R.nextDouble()) * Math.PI * 2.0 / (double)n;
                double s = (0.16 + 0.12 * R.nextDouble()) * Math.sqrt((double)power) * (huge ? 1.7 : 1.15);
                puff(
                    at.add(Math.cos(a) * (double)power * 0.4, 0.3 + R.nextDouble() * 0.6, Math.sin(a) * (double)power * 0.4),
                    new Vec3(Math.cos(a) * s, 0.02 + R.nextDouble() * 0.05, Math.sin(a) * s),
                    0.5F + power * 0.1F,
                    0.05F + power * 0.008F,
                    22 + R.nextInt(18) + (huge ? 34 : 0),
                    dim(c, 0.82F + R.nextFloat() * 0.25F),
                    huge ? 0.72F : 0.52F
                );
            }

            if (full) {
                n = amount((double)(3.0F + power * (huge ? 8.0F : 2.5F)));

                for (int i = 0; i < n; i++) {
                    puff(
                        at.add(ball().scale((double)power * 0.35)),
                        new Vec3(r() * 0.12, 0.1 + R.nextDouble() * (0.12 + (double)power * 0.045), r() * 0.12),
                        0.6F + power * 0.12F,
                        0.06F,
                        24 + R.nextInt(22) + (huge ? 40 : 0),
                        dim(c, 0.62F + R.nextFloat() * 0.35F),
                        huge ? 0.66F : 0.48F
                    );
                }
            }

            float size = Math.min(9.5F, power * (full ? 2.0F : 2.5F));
            float turn = R.nextFloat() * 6.28F;
            Vec3 flat = new Vec3(at.x, (double)Mth.floor(at.y + 0.3) + 0.03, at.z);
            List<int[]> cells = new ArrayList<>();
            int[] age = new int[]{0};
            survey(cells, flat, size);
            add(full ? 80 : 60, (b, t) -> {
                float k = IchigoFX.ease(t / 4.0F);
                float out = Mth.clamp((full ? 80.0F - t : 60.0F - t) / 24.0F, 0.0F, 1.0F);
                b.drape(CRACK, cells, flat, size * k, turn, 0.02F, 1051400, 0.9F * out);
                if (t < 16.0F) {
                    b.drape(EMBER, cells, flat, size * k, turn, 0.035F, ink.glow(), (huge ? 0.8F : 0.4F) * Mth.clamp(1.0F - t / 16.0F, 0.0F, 1.0F));
                }
            }, () -> {
                int now = ++age[0];
                if (now == 3 || now == 7 || now == 12) {
                    survey(cells, flat, size);
                }
            });
        }

        if (huge) {
            flash(at.add(0.0, 0.6, 0.0), power * 2.2F, ink, 12);
        } else {
            Hit.star(at.add(0.0, 0.5, 0.0), new Vec3(0.0, 1.0, 0.0), 0.7F + 0.55F * power, 6, 17, ink.glow());
            Hit.lines(at.add(0.0, 0.3, 0.0), new Vec3(0.0, 1.0, 0.0), 0.6F + 0.45F * power, 14, ink.glow());
        }

        shock(at.add(0.0, 0.35, 0.0), new Vec3(0.0, 1.0, 0.0), power * (huge ? 3.4F : 2.5F), huge ? 22 : 13, 16777215, ink.glow());
        int n = amount((double)(8.0F + power * 4.0F));

        for (int i = 0; i < n; i++) {
            Vec3 d = ball();
            spark(
                at.add(0.0, 0.5, 0.0),
                new Vec3(d.x, Math.abs(d.y) + 0.2, d.z).scale(0.45 + (double)power * 0.07),
                0.05F,
                2.4F,
                12 + R.nextInt(14),
                i % 3 == 0 ? 16777215 : ink.glow(),
                0.045F
            );
        }
    }

    static void explode(Vec3 at, float power, IchigoFX.Ink ink) {
        boom(at, power, ink, true, true);
        Vec3 mid = at.add(0.0, (double)power * 0.4, 0.0);
        int n = amount((double)(30.0F + power * 5.0F));

        for (int i = 0; i < n; i++) {
            Vec3 d = ball();
            d = new Vec3(d.x, Math.abs(d.y) * 1.25, d.z);
            flame(
                mid.add(d.scale((double)power * 0.3)),
                d.scale(0.16 + (double)power * 0.055),
                0.9F + power * 0.17F,
                0.09F,
                20 + R.nextInt(18),
                IchigoFX.mix(ink.edge(), ink.flame(), R.nextFloat()),
                ink.dark(),
                0.9F
            );
        }

        add(26, (b, t) -> {
            float k = IchigoFX.ease(t / 10.0F);
            float a = Mth.clamp(1.0F - (t - 4.0F) / 20.0F, 0.0F, 1.0F);
            b.board(GLOW, mid, power * (0.6F + 2.4F * k), 0.0F, ink.glow(), a);
            b.board(GLOW, mid, power * (0.4F + 1.3F * k), 0.0F, 16777215, a * a);
            b.board(FLARE, mid, power * (1.2F + 3.6F * k), 0.35F, ink.edge(), a * a);
        });
        add(
            20,
            (b, t) -> {
                float k = IchigoFX.ease(t / 20.0F);
                float a = 1.0F - t / 20.0F;

                for (int ix = 0; ix < 4; ix++) {
                    b.disc(
                        RING,
                        mid,
                        new Vec3(Math.sin((double)ix * 2.1), Math.cos((double)ix * 1.3) * 0.8, Math.cos((double)ix * 2.1)),
                        power * (0.6F + 2.4F * k),
                        (float)ix,
                        ix % 2 == 0 ? ink.glow() : 16777215,
                        a * 0.55F
                    );
                }
            }
        );
    }

    static void flash(Vec3 at, float size, IchigoFX.Ink ink, int life) {
        float turn = R.nextFloat() * 3.0F;
        add(life, (b, t) -> {
            float a = 1.0F - t / (float)life;
            b.board(GLOW, at, size * (0.7F + 0.5F * IchigoFX.ease(t / (float)life)), 0.0F, ink.glow(), a);
            b.board(FLARE, at, size * (1.5F + 0.4F * t / (float)life), turn, 16777215, a * a);
            b.board(GLOW, at, size * 0.45F, 0.0F, 16777215, a);
        });
    }

    static void shock(Vec3 at, Vec3 normal, float size, int life, int hot, int cool) {
        add(life, (b, t) -> {
            float k = IchigoFX.ease(t / (float)life);
            float a = 1.0F - t / (float)life;
            b.disc(RING, at, normal, size * (0.12F + 0.88F * k), 0.0F, hot, a);
            b.disc(RING, at, normal, size * (0.1F + 0.72F * k), 1.0F, cool, a * 0.8F);
        });
    }

    static void cone(Vec3 at, Vec3 way, float size, IchigoFX.Ink ink) {
        Vec3 n = way.normalize();

        for (int i = 0; i < 4; i++) {
            int j = i;
            add(
                9 + i * 2,
                (b, t) -> {
                    float life = (float)(9 + j * 2);
                    float k = IchigoFX.ease(t / life);
                    b.disc(
                        RING,
                        at.add(n.scale(-0.2 + (double)j * 0.9 * (0.3 + (double)k))),
                        n,
                        size * (0.25F + 0.75F * k) * (1.0F - (float)j * 0.17F),
                        0.0F,
                        j == 0 ? 16777215 : ink.glow(),
                        (1.0F - t / life) * 0.9F
                    );
                }
            );
        }
    }

    static void sparks(Vec3 at, float power, IchigoFX.Ink ink) {
        int n = amount((double)(14.0F * power));

        for (int i = 0; i < n; i++) {
            spark(
                at.add(ball().scale(0.15)),
                ball().scale(0.35 + 0.35 * R.nextDouble()).add(0.0, 0.12, 0.0),
                0.035F,
                1.6F,
                8 + R.nextInt(10),
                i % 2 == 0 ? 16777215 : ink.glow(),
                0.035F
            );
        }
    }

    static void slash(Vec3 at, Vec3 view, float power, int count, IchigoFX.Ink ink) {
        Vec3 n = view.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : view.normalize();
        Vec3 x = n.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 side = (x.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : x).normalize();
        Vec3 up = side.cross(n).normalize();

        for (int i = 0; i < count; i++) {
            double a = count == 1 && power >= 5.0F ? 0.12 : R.nextDouble() * Math.PI;
            Vec3 dir = side.scale(Math.cos(a)).add(up.scale(Math.sin(a))).add(n.scale(r() * 0.35)).normalize();
            Vec3 mid = at.add(ball().scale(count == 1 ? 0.1 : (double)power * 0.28));
            float len = power * (count == 1 ? 1.8F : 1.0F + R.nextFloat() * 0.7F);
            float wait = count > 3 ? (float)i * 0.35F : (float)i * 1.2F;
            float w = 0.045F + power * 0.028F;
            float life = (float)(9 + (power >= 5.0F ? 5 : 0));
            add((int)(life + wait) + 1, (b, t0) -> {
                float t = t0 - wait;
                if (!(t < 0.0F) && !(t > life)) {
                    float grow = IchigoFX.ease(t / 2.2F);
                    float thin = 1.0F - IchigoFX.sat((t - 2.0F) / (life - 2.0F));
                    Vec3 p = mid.subtract(dir.scale((double)len));
                    Vec3 q = mid.add(dir.scale((double)(len * (2.0F * grow - 1.0F))));
                    Vec3 c = p.lerp(q, 0.5);

                    for (int s = 0; s < 2; s++) {
                        Vec3 end = s == 0 ? p : q;
                        b.ribbon(STREAK, c, end, w * 5.0F * thin, 0.0F, ink.glow(), 0.85F * thin, 0.2F * thin);
                        b.ribbon(STREAK, c, end, w * 2.2F * thin, 0.0F, ink.edge(), 1.0F, 0.6F);
                        b.ribbon(STREAK, c, end, w * thin, 0.0F, 16777215, 1.0F, 1.0F);
                    }
                }
            });
        }

        int n2 = amount((double)(count * 3));

        for (int i = 0; i < n2; i++) {
            spark(at.add(ball().scale(0.4)), ball().scale(0.5), 0.03F, 2.0F, 7 + R.nextInt(6), ink.edge(), 0.01F);
        }
    }

    static void bolt(Vec3 at, IchigoFX.Ink ink, int life) {
        Vec3 from = at.add(r() * 7.0, 15.0 + R.nextDouble() * 6.0, r() * 7.0);
        int seed = R.nextInt(9999);
        add(
            life,
            (b, t) -> {
                float a = t < 1.0F ? 1.0F : (1.0F - t / (float)life) * (((int)t & 1) == 0 ? 1.0F : 0.55F);
                Matrix4f m = b.at(at);
                Vec3 d = from.subtract(at);
                VertexConsumer q = b.out.getBuffer(IchigoFX.Paint.PEN);
                NineFX.bolt(q, m, ink, (float)d.x, (float)d.y, (float)d.z, 0.0F, 0.0F, 0.0F, seed + (int)(t / 2.0F), 0.13F, a);
                NineFX.bolt(
                    q,
                    m,
                    ink,
                    (float)d.x,
                    (float)d.y,
                    (float)d.z,
                    (float)(d.z * 0.2),
                    0.0F,
                    (float)(d.x * 0.2),
                    seed + 77 + (int)(t / 2.0F),
                    0.06F,
                    a * 0.8F
                );
                b.board(GLOW, at, 2.6F, 0.0F, ink.glow(), a * 0.8F);
            }
        );
        sparks(at, 0.8F, ink);
    }

    static void pillar(Vec3 at, float power, int life, IchigoFX.Ink ink) {
        float tall = 16.0F + power * 22.0F;
        add(
            life,
            (b, t) -> {
                float in = IchigoFX.ease(t / 5.0F);
                float out = Mth.clamp(((float)life - t) / ((float)life * 0.55F), 0.0F, 1.0F);
                float w = power * 1.5F * (0.35F + 0.65F * in) * (0.25F + 0.75F * out) * (1.0F + 0.08F * Mth.sin(t * 2.3F));
                Vec3 foot = b.behind(at, 0.9);
                Vec3 top = foot.add(0.0, (double)(tall * in), 0.0);
                Vec3 mid = foot.add(0.0, (double)(tall * in) * 0.4, 0.0);
                b.ribbon(STREAK, foot, mid, w * 2.6F, w * 2.3F, ink.glow(), out * 0.8F, out * 0.6F);
                b.ribbon(STREAK, mid, top, w * 2.3F, w * 0.5F, ink.glow(), out * 0.6F, 0.0F);
                b.ribbon(STREAK, foot, mid, w * 1.3F, w * 1.1F, ink.edge(), out, out * 0.8F);
                b.ribbon(STREAK, mid, top, w * 1.1F, 0.0F, ink.edge(), out * 0.8F, 0.0F);
                b.ribbon(STREAK, foot, mid, w * 0.6F, w * 0.4F, 16777215, out, out);

                for (int i = 0; i < 5; i++) {
                    float k = (t * 0.045F + (float)i / 5.0F) % 1.0F;
                    b.disc(
                        RING,
                        at.add(0.0, (double)tall * 0.6 * (double)k, 0.0),
                        new Vec3(0.0, 1.0, 0.0),
                        w * (1.7F + 1.6F * k),
                        0.0F,
                        ink.glow(),
                        out * (1.0F - k) * 0.8F
                    );
                }

                b.disc(GLOW, at.add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), w * 5.0F, 0.0F, ink.glow(), out * 0.8F);
            },
            () -> {
                for (int i = 0; i < amount((double)(3.0F * power)); i++) {
                    double a = R.nextDouble() * 6.28;
                    double d = (double)power * (1.0 + R.nextDouble() * 1.4);
                    spark(
                        at.add(Math.cos(a) * d, R.nextDouble() * 2.0, Math.sin(a) * d),
                        new Vec3(0.0, 0.6 + R.nextDouble() * 0.9, 0.0),
                        0.05F,
                        2.2F,
                        14 + R.nextInt(8),
                        ink.glow(),
                        -0.01F
                    );
                }
            }
        );
    }

    static void aura(Cinema.Play p, float power, int life, IchigoFX.Ink ink) {
        aura(() -> p.t < p.script.length && !p.cut().hidden ? p.actor() : null, power, life, ink);
    }

    static void gather(LivingEntity e, int form, int ticks, float power) {
        IchigoFX.Ink ink = ink(form);
        aura(() -> e.isRemoved() ? null : e, 0.7F + 1.1F * power, ticks + 26, ink);
        add(
            ticks,
            (b, t) -> {
                Vec3 mid = e.getPosition(b.partial).add(0.0, (double)e.getBbHeight() * 0.55, 0.0);
                float k = t / (float)ticks;

                for (int i = 0; i < 22; i++) {
                    float u = (t * 0.055F + IchigoFX.hash(i + 90)) % 1.0F;
                    float an = (float)i * 2.4F;
                    float y = IchigoFX.hash(i + 140) * 2.4F - 0.9F;
                    Vec3 d = new Vec3((double)Mth.cos(an), (double)y * 0.55, (double)Mth.sin(an));
                    double far = 4.6 * (double)(1.0F - u * u);
                    b.ribbon(
                        STREAK,
                        mid.add(d.scale(far)),
                        mid.add(d.scale(far + 0.9 * (double)u + 0.2)),
                        0.05F,
                        0.0F,
                        i % 3 == 0 ? 16777215 : ink.glow(),
                        u * power,
                        0.0F
                    );
                }

                b.board(GLOW, mid, 0.5F + 2.4F * k * k, 0.0F, ink.glow(), k * 0.8F * power);
                b.board(FLARE, mid, 0.4F + 2.2F * k * k, t * 0.06F, 16777215, k * k * 0.7F * power);
            }
        );
    }

    static void reveal(LivingEntity e, int form, float power) {
        IchigoFX.Ink ink = ink(form);
        Vec3 at = e.position();
        boom(at, 2.6F * power, ink, false, power > 0.9F);
        pillar(at, 0.95F * power, 26, ink);
        Vec3 mid = at.add(0.0, 1.0, 0.0);
        cone(mid, new Vec3(0.0, 1.0, 0.0), 4.5F * power, ink);
        BlockState g = ground(at);

        for (int i = 0; i < amount((double)(16.0F * power)); i++) {
            double a = R.nextDouble() * 6.28;
            double d = 1.2 + R.nextDouble() * 2.0;
            chunk(
                g,
                at.add(Math.cos(a) * d, 0.3, Math.sin(a) * d),
                new Vec3(Math.cos(a) * 0.13, 0.4 + R.nextDouble() * 0.35, Math.sin(a) * 0.13),
                0.1F + R.nextFloat() * 0.26F,
                50
            );
        }

        if (power > 0.9F) {
            bolt(at.add(2.4, 0.0, 1.0), ink, 9);
            bolt(at.add(-2.0, 0.0, -1.8), ink, 11);
        }
    }

    static void dusk(float how, int ticks, int tint) {
        darkGoal = how;
        keep = ticks;
        darkTicks = ticks;
        darkTint = tint;
    }

    static void darken(float how, int ticks, int form) {
        darkGoal = how;
        darkTicks = ticks;
        darkTint = IchigoFX.mix(0, ink(form).dark(), 0.22F);
    }

    static void aura(Supplier<LivingEntity> who, float power, int life, IchigoFX.Ink ink) {
        int[] n = new int[]{0};
        add(
            life,
            (b, t) -> {
                LivingEntity e = who.get();
                if (e != null) {
                    float a = Math.min(1.0F, t / 5.0F) * Mth.clamp(((float)life - t) / 8.0F, 0.0F, 1.0F);
                    float beat = 1.0F + 0.1F * Mth.sin(t * 1.9F);
                    Vec3 at = e.getPosition(b.partial);
                    Vec3 mid = at.add(0.0, (double)e.getBbHeight() * 0.55, 0.0);
                    b.board(GLOW, b.behind(mid, 0.9), (1.7F + power * 0.75F) * beat, 0.0F, ink.glow(), a * 0.6F);
                    double near = mid.distanceToSqr(b.eye);
                    b.disc(
                        RING,
                        at.add(0.0, 0.1, 0.0),
                        new Vec3(0.0, 1.0, 0.0),
                        (1.1F + power) * (0.4F + t * 0.09F % 1.0F),
                        0.0F,
                        ink.glow(),
                        a * (1.0F - t * 0.09F % 1.0F)
                    );

                    for (int i = 0; i < 9; i++) {
                        float k = (t * (0.055F + 0.02F * IchigoFX.hash(i)) + IchigoFX.hash(i + 50)) % 1.0F;
                        float an = (float)i * 2.4F + t * 0.05F;
                        float d = 0.5F + 0.22F * power * IchigoFX.hash(i + 9);
                        Vec3 q = at.add((double)(Mth.cos(an) * d), 0.1 + (double)k * 2.3, (double)(Mth.sin(an) * d));
                        b.ribbon(
                            STREAK,
                            q,
                            q.add((double)Mth.cos(an) * -0.12, 0.8 + (double)power * 0.5 * (double)(1.0F - k), (double)Mth.sin(an) * -0.12),
                            0.24F * (1.0F - k * 0.6F),
                            0.0F,
                            i % 3 == 0 ? ink.edge() : ink.glow(),
                            a * (1.0F - k) * (q.add(0.0, mid.y - q.y, 0.0).distanceToSqr(b.eye) < near ? 0.28F : 0.9F),
                            0.0F
                        );
                    }
                }
            },
            () -> {
                LivingEntity e = who.get();
                if (e != null) {
                    Vec3 at = e.position();

                    for (int i = 0; i < amount(1.6 * (double)power); i++) {
                        flame(
                            at.add(r() * 0.55, 0.2 + R.nextDouble() * 1.5, r() * 0.55),
                            new Vec3(r() * 0.03, 0.09 + R.nextDouble() * 0.12, r() * 0.03),
                            0.34F,
                            0.015F,
                            10 + R.nextInt(8),
                            ink.flame(),
                            ink.dark(),
                            0.5F
                        );
                    }

                    if (++n[0] % 3 == 0 && power > 1.2F) {
                        BlockState g = ground(at);
                        double a = R.nextDouble() * 6.28;
                        double d = 1.0 + R.nextDouble() * 2.6;
                        CineFX.Chunk c = chunk(
                            g,
                            at.add(Math.cos(a) * d, 0.1, Math.sin(a) * d),
                            new Vec3(0.0, 0.36 + R.nextDouble() * 0.14, 0.0),
                            0.1F + R.nextFloat() * 0.22F,
                            34
                        );
                        if (c != null) {
                            c.spin *= 0.4F;
                        }
                    }
                }
            }
        );
    }

    private static Vec3 muzzle(LivingEntity e, Vec3 to, float partial) {
        Vec3 a = e.getPosition(partial).add(0.0, (double)e.getBbHeight() * 0.78, 0.0);
        Vec3 d = to.subtract(a);
        return a.add(d.normalize().scale(1.05));
    }

    private static void beam(Cinema.Play p, Vec3 to, float w, int life, IchigoFX.Ink ink) {
        add(
            life,
            (b, t) -> {
                LivingEntity e = p.actor();
                if (e != null) {
                    Vec3 from = muzzle(e, to, b.partial);
                    float in = IchigoFX.ease(t / 4.0F);
                    float out = Mth.clamp(((float)life - t) / 6.0F, 0.0F, 1.0F);
                    float k = w * (0.5F + 0.5F * in) * out * (1.0F + 0.09F * Mth.sin(t * 2.7F));
                    Vec3 end = from.lerp(to, (double)in);
                    Vec3 d = end.subtract(from);
                    Vec3 n = d.normalize();
                    Vec3 x = n.cross(new Vec3(0.0, 1.0, 0.0));
                    Vec3 sx = (x.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : x).normalize();
                    Vec3 sy = sx.cross(n);
                    b.ribbon(STREAK, from, end, k * 2.1F, k * 3.1F, ink.glow(), 0.75F, 0.85F);
                    b.ribbon(STREAK, from, end, k * 1.35F, k * 2.0F, ink.flame(), 0.95F, 1.0F);
                    b.ribbon(STREAK, from, end, k * 0.85F, k * 1.25F, ink.edge(), 1.0F, 1.0F);
                    b.ribbon(STREAK, from, end, k * 0.5F, k * 0.75F, 16777215, 1.0F, 1.0F);

                    for (int s = 0; s < 3; s++) {
                        Vec3 last = null;

                        for (int i = 0; i <= 26; i++) {
                            float q = (float)i / 26.0F;
                            float a = q * 15.0F - t * 0.9F + (float)s * 2.094F;
                            float rr = k * (0.8F + 0.5F * q);
                            Vec3 pt = from.add(d.scale((double)q))
                                .add(sx.scale(Math.cos((double)a) * (double)rr))
                                .add(sy.scale(Math.sin((double)a) * (double)rr));
                            if (last != null) {
                                b.ribbon(STREAK, last, pt, 0.13F * w, 0.13F * w, s == 0 ? 16777215 : ink.glow(), out, out);
                            }

                            last = pt;
                        }
                    }

                    for (int i = 0; i < 6; i++) {
                        float q = (t * 0.075F + (float)i / 6.0F) % 1.0F;
                        b.disc(
                            RING,
                            from.add(d.scale((double)q)),
                            n,
                            k * (1.2F + 2.0F * q),
                            0.0F,
                            i % 2 == 0 ? 16777215 : ink.glow(),
                            out * (1.0F - q) * 0.9F
                        );
                    }

                    b.board(GLOW, from, k * 3.2F, 0.0F, ink.glow(), out);
                    b.board(FLARE, from, k * 4.6F, t * 0.13F, 16777215, out * 0.8F);
                    if (in > 0.9F) {
                        b.board(GLOW, to, k * (4.4F + 0.05F * t), 0.0F, ink.glow(), out);
                        b.board(GLOW, to, k * 2.4F, 0.0F, 16777215, out);
                    }
                }
            },
            () -> {
                for (int i = 0; i < amount(7.0); i++) {
                    double a = R.nextDouble() * 6.28;
                    double s = 0.35 + R.nextDouble() * 0.5;
                    Vec3 v = new Vec3(Math.cos(a) * s, 0.1 + R.nextDouble() * 0.45, Math.sin(a) * s);
                    if (i % 2 == 0) {
                        spark(to.add(0.0, 0.4, 0.0), v.scale(1.7), 0.06F, 2.5F, 14, ink.glow(), 0.03F);
                    } else {
                        puff(to.add(v.scale(2.0)), v, 1.1F, 0.09F, 30 + R.nextInt(14), dust(ground(to), to), 0.55F);
                    }
                }

                BlockState g = ground(to);

                for (int ix = 0; ix < amount(2.0); ix++) {
                    chunk(
                        g, to.add(r() * 3.0, 0.4, r() * 3.0), new Vec3(r() * 0.4, 0.5 + R.nextDouble() * 0.5, r() * 0.4), 0.15F + R.nextFloat() * 0.45F, 60
                    );
                }
            }
        );
    }

    static void wave(Vec3 from, Vec3 to, float power, int life, boolean cross, IchigoFX.Ink ink) {
        Vec3 way = to.subtract(from).normalize();
        Vec3 side0 = way.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 side = (side0.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : side0).normalize();
        Vec3 up = side.cross(way).normalize();
        float R0 = 1.6F + power * 0.62F;
        add(
            life + 5,
            (b, t) -> {
                float k = t / (float)life;
                float out = Mth.clamp(((float)(life + 5) - t) / 5.0F, 0.0F, 1.0F);
                float size = R0 * (0.45F + 0.55F * IchigoFX.ease(t / 5.0F));
                Vec3 mid = from.lerp(to, (double)Math.min(1.0F, k)).add(up.scale((double)size * 0.45));

                for (int w = 0; w < (cross ? 2 : 1); w++) {
                    double lean = cross ? (w == 0 ? 0.75 : -0.75) : 0.22;
                    Vec3 h = up.scale(Math.cos(lean)).add(side.scale(Math.sin(lean)));

                    for (int layer = 0; layer < 4; layer++) {
                        int c = layer == 0 ? ink.glow() : (layer == 1 ? ink.dark() : (layer == 2 ? ink.flame() : 16777215));
                        float outer = layer == 0 ? 1.16F : (layer == 1 ? 1.04F : 1.0F);
                        float deep = layer == 0 ? 0.75F : (layer == 1 ? 0.56F : (layer == 2 ? 0.34F : 0.13F));
                        float a = out * (layer == 0 ? 0.4F : 0.97F);
                        Vec3 lo = null;
                        Vec3 li = null;

                        for (int i = 0; i <= 26; i++) {
                            double an = ((double)i / 26.0 * 2.0 - 1.0) * 1.42;
                            double thick = (double)deep * Math.pow(Math.cos(an), 0.8);
                            Vec3 o = mid.add(way.scale(Math.cos(an) * (double)size * (double)outer - (double)size * 0.4))
                                .add(h.scale(Math.sin(an) * (double)size * 1.35 * (double)outer));
                            Vec3 in = mid.add(way.scale((Math.cos(an) - thick) * (double)size * (double)outer - (double)size * 0.4))
                                .add(h.scale(Math.sin(an) * (double)size * 1.35 * (double)outer * (1.0 - thick * 0.25)));
                            if (lo != null) {
                                b.solid(lo, o, in, li, c, a);
                            }

                            lo = o;
                            li = in;
                        }
                    }
                }

                b.board(GLOW, mid, size * 2.1F, 0.0F, ink.glow(), out * 0.6F);

                for (int i = 0; i < 9; i++) {
                    Vec3 q = mid.add(side.scale(((double)IchigoFX.hash(i * 5) - 0.5) * (double)size * 1.3))
                        .add(up.scale(((double)IchigoFX.hash(i * 5 + 1) - 0.35) * (double)size * 2.0));
                    b.ribbon(
                        STREAK,
                        q,
                        q.subtract(way.scale((double)size * (1.5 + (double)(2.0F * IchigoFX.hash(i * 5 + 2))))),
                        0.16F,
                        0.02F,
                        i % 2 == 0 ? ink.edge() : ink.glow(),
                        out * 0.9F,
                        0.0F
                    );
                }
            }
        );
        add(
            life + 40,
            (b, t) -> {
                float k = Math.min(1.0F, t / (float)life);
                float a = Mth.clamp(((float)(life + 40) - t) / 36.0F, 0.0F, 1.0F);
                Vec3 end = from.lerp(to, (double)k);
                Vec3 lift = new Vec3(0.0, 0.15, 0.0);
                b.plane(
                    STREAK, from.lerp(end, 0.5).add(lift), side.scale(0.5 + (double)power * 0.09), end.subtract(from).scale(0.5), ink.glow(), a
                );
            }
        );
    }

    static void coffin(Vec3 at, int life, double w, double tall) {
        IchigoFX.Ink ink = IchigoFX.ink(43);
        add(
            life,
            (b, t) -> {
                float g = IchigoFX.ease(t / 15.0F);
                float out = Mth.clamp(((float)life - t) / 5.0F, 0.0F, 1.0F);
                float y = (float)tall * g;
                Vec3[] c = new Vec3[]{at.add(-w, 0.0, -w), at.add(w, 0.0, -w), at.add(w, 0.0, w), at.add(-w, 0.0, w)};
                Vec3 h = new Vec3(0.0, (double)y, 0.0);
                float solid = IchigoFX.sat((t - 6.0F) / 8.0F);

                for (int i = 0; i < 4; i++) {
                    Vec3 p = c[i];
                    Vec3 q = c[(i + 1) % 4];
                    b.solid(p, q, q.add(h), p.add(h), i % 2 == 0 ? 459789 : 853783, (0.35F + 0.6F * solid) * out);
                }

                if (g > 0.98F) {
                    b.solid(c[0].add(h), c[1].add(h), c[2].add(h), c[3].add(h), 1182240, 0.95F * out);
                }

                for (int i = 0; i < 4; i++) {
                    Vec3 p = c[i];
                    Vec3 q = c[(i + 1) % 4];
                    b.ribbon(STREAK, p, p.add(h), 0.22F, 0.22F, ink.glow(), out, out);
                    b.ribbon(STREAK, p.add(h), q.add(h), 0.2F, 0.2F, ink.glow(), out, out);

                    for (int j = 0; j < 4; j++) {
                        float k = (t * 0.03F + (float)j * 0.25F) % 1.0F;
                        Vec3 a1 = p.lerp(q, 0.05).add(0.0, (double)(y * k), 0.0);
                        Vec3 a2 = p.lerp(q, 0.95).add(0.0, (double)(y * k), 0.0);
                        b.ribbon(STREAK, a1, a2, 0.06F, 0.06F, ink.flame(), out * solid * 0.7F * (1.0F - k), out * solid * 0.7F * (1.0F - k));
                    }
                }

                b.disc(RING, at.add(0.0, 0.08, 0.0), new Vec3(0.0, 1.0, 0.0), 5.5F * g, t * 0.03F, ink.glow(), out);
                b.disc(RING, at.add(0.0, 0.1, 0.0), new Vec3(0.0, 1.0, 0.0), 7.5F * g, -t * 0.02F, ink.flame(), out * 0.7F);
            },
            () -> {
                double a = R.nextDouble() * 6.28;

                for (int i = 0; i < amount(2.0); i++) {
                    flame(
                        at.add(Math.cos(a + (double)(i * 2)) * w * 1.2, R.nextDouble() * tall, Math.sin(a + (double)(i * 2)) * w * 1.2),
                        new Vec3(0.0, 0.08, 0.0),
                        0.6F,
                        0.02F,
                        20,
                        ink.flame(),
                        328202,
                        0.5F
                    );
                }
            }
        );
    }

    static void rod(Vec3 at, int i, int life, IchigoFX.Ink ink) {
        double a = (double)i * 2.39996;
        double up = (double)i * 0.618 % 1.0 * 1.4 - 0.35;
        Vec3 way = new Vec3(Math.cos(a), up, Math.sin(a)).normalize();
        add(life, (b, t) -> {
            float k = IchigoFX.sat(t / 3.0F);
            float out = Mth.clamp(((float)life - t) / 5.0F, 0.0F, 1.0F);
            Vec3 tip = at.add(way.scale((double)(9.0F * (1.0F - k * k)) - 0.7));
            Vec3 tail = tip.add(way.scale(4.2));
            b.ribbon(STREAK, tip, tail, 0.42F, 0.42F, ink.glow(), out, out * 0.6F);
            b.ribbon(STREAK, tip, tail, 0.2F, 0.2F, ink.edge(), out, out);
            b.ribbon(STREAK, tip, tail, 0.09F, 0.09F, 16777215, out, out);
            float r = (t - 3.0F) / 7.0F;
            if (r > 0.0F && r < 1.0F) {
                b.disc(RING, at.add(way.scale(0.8)), way, 0.4F + 1.8F * r, 0.0F, ink.edge(), 1.0F - r);
            }

            b.board(GLOW, tail, 0.8F, 0.0F, ink.glow(), out * 0.8F);
        });
    }

    static void dragons(Vec3 at, int life, IchigoFX.Ink ink) {
        add(life + 6, (b, t) -> {
            Matrix4f m = b.at(at).scale(2.1F);
            VertexConsumer q = b.out.getBuffer(IchigoFX.Paint.PEN);

            for (int i = 0; i < 5; i++) {
                NineFX.dragon(q, m, t * 0.92F, i, 1.0F, 4.6F);
            }

            b.board(GLOW, at.add(0.0, 4.0, 0.0), 13.0F, 0.0F, ink.glow(), 0.35F * Math.min(1.0F, t / 8.0F));
        }, () -> {
            for (int i = 0; i < amount(5.0); i++) {
                double a = R.nextDouble() * 6.28;
                Vec3 p = at.add(Math.cos(a) * 8.5, 0.3, Math.sin(a) * 8.5);
                puff(p, new Vec3(Math.cos(a) * 0.1, 0.12, Math.sin(a) * 0.1), 1.0F, 0.07F, 30, dust(ground(p), p), 0.6F);
                if (i % 2 == 0) {
                    chunk(ground(p), p, new Vec3(r() * 0.2, 0.5 + R.nextDouble() * 0.5, r() * 0.2), 0.2F + R.nextFloat() * 0.5F, 60);
                }
            }
        });
    }

    static void vanish(Vec3 at, float power, IchigoFX.Ink ink) {
        float seed = R.nextFloat() * 6.0F;
        add(
            8,
            (b, t) -> {
                float a = 1.0F - t / 8.0F;

                for (int ix = 0; ix < 10; ix++) {
                    float an = seed + (float)ix * 2.4F;
                    float d = 0.15F + 0.5F * IchigoFX.hash(ix + 3);
                    float tall = (0.7F + 1.6F * IchigoFX.hash(ix + 13)) * power;
                    Vec3 p = at.add((double)(Mth.cos(an) * d), -0.9 + 1.7 * (double)IchigoFX.hash(ix + 21), (double)(Mth.sin(an) * d));
                    b.ribbon(
                        STREAK,
                        p,
                        p.add(0.0, (double)tall * (0.4 + 0.6 * (double)a), 0.0),
                        0.07F * a,
                        0.01F,
                        ix % 3 == 0 ? 16777215 : (ix % 3 == 1 ? ink.edge() : ink.glow()),
                        a,
                        a * 0.4F
                    );
                }

                b.disc(RING, at.add(0.0, -0.9, 0.0), new Vec3(0.0, 1.0, 0.0), 0.5F + 1.7F * power * IchigoFX.ease(t / 8.0F), 0.0F, 16777215, a * 0.7F);
            }
        );
        int c = dust(ground(at), at);

        for (int i = 0; i < amount(7.0); i++) {
            puff(
                at.add(r() * 0.4, -0.7 + R.nextDouble() * 0.5, r() * 0.4),
                new Vec3(r() * 0.13, 0.02, r() * 0.13),
                0.4F,
                0.035F,
                14 + R.nextInt(8),
                IchigoFX.mix(c, 16777215, 0.35F),
                0.5F
            );
        }
    }

    static void ghost(LivingEntity e, List<Vec3> more, int life, int color, float alpha) {
        if (e != null && ghosts.size() <= 14) {
            CineFX.Ghost g = new CineFX.Ghost();
            g.who = e;
            g.at = new Vec3(e.xo, e.yo, e.zo);
            g.more = more;
            g.life = life;
            g.color = color;
            float pale = (float)((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 765.0F;
            g.alpha = pale > 0.6F ? Math.min(alpha, 0.24F) : alpha;
            if (pale > 0.6F) {
                g.color = IchigoFX.mix(color, 5910720, color != 14543871 && (color >> 8 & 0xFF) <= (color & 0xFF) ? 0.45F : 0.0F);
            }

            ghosts.add(g);
        }
    }

    static boolean capturing() {
        return capturing;
    }

    private static void trace(CineFX.Ghost g, float partial) {
        CineFX.Tracer t = new CineFX.Tracer();
        CineFX.Tracer none = new CineFX.Tracer();
        capturing = true;

        try {
            PoseStack s = new PoseStack();
            MC.getEntityRenderDispatcher()
                .getRenderer(g.who)
                .render(
                    g.who,
                    g.who.getYRot(),
                    partial,
                    s,
                    type -> type.mode() == Mode.QUADS && type.format() == DefaultVertexFormat.NEW_ENTITY && !type.toString().contains("glint") ? t : none,
                    15728880
                );
        } catch (RuntimeException var8) {
            t.n = 0;
        } finally {
            capturing = false;
        }

        g.shape = Arrays.copyOf(t.data, t.n - t.n % 12);
    }

    private static void draw(CineFX.Brush b, CineFX.Ghost g) {
        float t = (float)g.age + b.partial;
        float a = g.alpha * Mth.clamp(1.0F - t / (float)g.life, 0.0F, 1.0F);
        if (!(a <= 0.01F)) {
            VertexConsumer q = b.out.getBuffer(SILHOUETTE);
            List<Vec3> where = g.more == null ? List.of(g.at) : g.more;

            for (int k = 0; k < where.size(); k++) {
                Matrix4f m = b.at(where.get(k));
                if (g.more != null) {
                    m.rotateY((float)k * 1.9F);
                }

                for (int i = 0; i + 2 < g.shape.length; i += 3) {
                    IchigoFX.pt(q, m, g.shape[i], g.shape[i + 1], g.shape[i + 2], g.color, a);
                }
            }
        }
    }

    static void event(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, Vec3 at) {
        IchigoFX.Ink ink = ink(p.scene.form());
        LivingEntity a = p.actor();
        LivingEntity v = p.victim();
        Vec3 way = body.subtract(actor.add(0.0, 1.0, 0.0));
        Vec3 dir = way.horizontalDistanceSqr() < 0.01 ? p.ground.dir() : way.normalize();
        switch (e.kind()) {
            case HIT:
                flash(body, 0.9F + 4.0F * e.power(), ink, 5);
                sparks(body, 0.5F + 3.0F * e.power(), ink);
                break;
            case BOOM:
                boom(at, e.power(), ink, e.arg() == 0, false);
                if (!p.ground.dig() && e.arg() == 0) {
                    pretend(at, e.power());
                }
                break;
            case FINAL:
                if (Sung.is(p.scene.form())) {
                    SungFX.end(at, dir, e.power(), p.scene.form(), ink);
                } else {
                    explode(at, Jin.is(p.scene.form()) ? e.power() * 0.45F : e.power(), ink);
                }

                if (!p.ground.dig()) {
                    pretend(at, e.power());
                }
                break;
            case SHOCK:
                Vec3 n = e.arg() == 0
                    ? new Vec3(0.0, 1.0, 0.0)
                    : (e.arg() == 3 ? dir.add(0.0, -1.0, 0.0) : (p.cut().pose == Script.Pose.FLY ? p.ground.dir() : dir));
                shock(at, n, e.power(), 9 + (int)Math.min(14.0F, e.power()), 16777215, ink.glow());
                if (e.arg() != 0 && e.power() > 2.0F) {
                    cone(at, n, e.power() * 0.85F, ink);
                }
                break;
            case VANISH:
                vanish(at, e.power(), ink);
                if (e.at() == null) {
                    ghost(a, null, 9, ink.glow(), 0.5F);
                }
                break;
            case AURA:
                aura(p, e.power(), e.arg(), ink);
                break;
            case SLASH:
                Vec3 look = MC.gameRenderer.getMainCamera().getPosition().subtract(body);
                slash(body, look, e.power(), Math.max(1, e.arg()), ink);
                break;
            case BOLT:
                bolt(at, ink, Math.max(4, e.arg()));
                break;
            case BEAM:
                beam(p, at, e.power(), e.arg(), p.scene.form() == 22 ? Strike.GRANREY : ink);
                break;
            case WAVE:
                wave(actor.add(0.0, 0.4, 0.0), at.add(0.0, 0.4, 0.0), e.power(), Math.max(4, e.arg()), p.scene.form() == 21, ink);
                break;
            case PILLAR:
                pillar(at, e.power(), e.arg(), ink);
                break;
            case DOME:
                if (p == Cinema.mine()) {
                    darken(Math.min(0.86F, 0.6F * e.power()), e.arg(), p.scene.form());
                }
                break;
            case CLONES:
                List<Vec3> many = new ArrayList<>();

                for (int i = 0; i < 4; i++) {
                    double an = R.nextDouble() * 6.28;
                    many.add(body.add(Math.cos(an) * 2.5, -0.9 + r() * 1.3, Math.sin(an) * 2.5));
                }

                ghost(a, many, Math.max(4, e.arg()), ink.glow(), 0.55F);
                break;
            case COFFIN:
                coffin(at, e.arg(), 2.7, 7.4);
                break;
            case RODS:
                rod(at, (int)e.power(), e.arg(), ink);
                break;
            case ART:
                CineArt.play(p, e, actor, body, at, ink);
                break;
            case DRAGONS:
                dragons(at, e.arg(), ink);
                break;
            case SPARKS:
                sparks(body, e.power() * 1.4F, ink);
        }
    }

    private static void pretend(Vec3 at, float power) {
        BlockState g = ground(at);
        if (g != null) {
            quake(new Saga.Quake(at, new Vec3(0.0, -1.0, 0.0), power, true, new int[]{Block.getId(g)}));
        }
    }

    static void accompany(Cinema.Play p, Script.Cut c, Vec3 actor, Vec3 v0, Vec3 v1) {
        IchigoFX.Ink ink = ink(p.scene.form());
        LivingEntity v = p.victim();
        LivingEntity a = p.actor();
        Vec3 d = v1.subtract(v0);
        double speed = d.length();
        if (p.t > c.start && speed > 0.45 && v != null) {
            Vec3 mid = v1.add(0.0, (double)v.getBbHeight() * 0.5, 0.0);
            if (p.t % 2 == 0) {
                shock(mid, d, 1.3F + (float)Math.min(2.2, speed * 0.7), 8, 16777215, ink.glow());
            }

            for (int i = 0; i < amount(4.0); i++) {
                Vec3 q = mid.subtract(d.scale(R.nextDouble())).add(ball().scale(0.45));
                spark(q, d.scale(0.12), 0.05F, 7.0F, 7, i % 2 == 0 ? 16777215 : ink.glow(), 0.0F);
                if (i % 2 == 0) {
                    puff(q, d.scale(0.05).add(ball().scale(0.04)), 0.45F, 0.05F, 20 + R.nextInt(10), dim(15131096, shade(q)), 0.4F);
                }
            }

            BlockState g = MC.level.getBlockState(BlockPos.containing(v1.x, v1.y - 0.5, v1.z));
            if (!g.isAir() && g.getFluidState().isEmpty()) {
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 side = d.normalize().cross(new Vec3(0.0, 1.0, 0.0)).scale((double)s * 0.22);

                    for (int ix = 0; ix < amount(2.0); ix++) {
                        puff(
                            v1.add(0.0, 0.3, 0.0).subtract(d.scale(R.nextDouble())),
                            side.add(0.0, 0.08 + R.nextDouble() * 0.1, 0.0),
                            0.8F,
                            0.08F,
                            30 + R.nextInt(14),
                            dust(g, v1),
                            0.62F
                        );
                    }
                }
            }
        }

        if (a != null && p.t > c.start) {
            Vec3 m = new Vec3(a.getX() - a.xo, a.getY() - a.yo, a.getZ() - a.zo);
            if (m.length() > 0.9 && !c.hidden) {
                for (int ix = 0; ix < amount(6.0); ix++) {
                    Vec3 q = actor.add(0.0, 1.0, 0.0).subtract(m.scale(R.nextDouble())).add(ball().scale(0.4));
                    flame(q, m.scale(0.05), 0.55F, 0.02F, 10 + R.nextInt(6), ink.flame(), ink.dark(), 0.75F);
                    spark(q, m.scale(0.1), 0.06F, 8.0F, 7, ink.edge(), 0.0F);
                }

                if (!Jin.is(p.scene.form()) && !Sung.is(p.scene.form())) {
                    ghost(a, null, 7, ink.glow(), 0.42F);
                }
            }
        }

        if (c.pose == Script.Pose.LIE && c.tilt != 0.0F && p.t % 2 == 0) {
            sparks(v1.add(0.0, 0.4, 0.0), 0.6F, ink);
        }
    }

    static void clear() {
        puffs.clear();
        streaks.clear();
        chunks.clear();
        live.clear();
        ghosts.clear();
        darkO = 0.0F;
        dark = 0.0F;
        darkTicks = 0;
    }

    static void tick() {
        breathe();
        darkO = dark;
        if (darkTicks > 0) {
            darkTicks--;
        } else if (Cinema.mine() != null && Cinema.mine().script.kind == 0 && Cinema.mine().t < Cinema.mine().script.fatal()) {
            BlockPos here = MC.player.blockPosition();
            darkGoal = 0.2F * Mth.clamp((float)(MC.level.getMaxLocalRawBrightness(here) - 4) / 8.0F, 0.0F, 1.0F);
            darkTicks = 2;
            darkTint = IchigoFX.mix(0, ink(Cinema.mine().script.form).dark(), 0.22F);
        }

        if (keep > 0) {
            keep--;
        } else if (Cinema.mine() == null && !Cinema.riting()) {
            darkTicks = 0;
        }

        dark = dark + ((darkTicks > 0 ? darkGoal : 0.0F) - dark) * 0.24F;
        if (dark < 0.004F) {
            dark = 0.0F;
        }

        puffs.removeIf(q -> {
            q.o = q.p;
            q.p = q.p.add(q.v);
            q.v = q.v.scale((double)q.drag).add(0.0, (double)q.rise, 0.0);
            q.size = q.size + q.grow;
            q.grow *= 0.94F;
            q.turn = q.turn + q.spin;
            return ++q.age >= q.life;
        });
        streaks.removeIf(s -> {
            s.o = s.p;
            s.p = s.p.add(s.v);
            s.v = s.v.scale(0.93).add(0.0, (double)(-s.fall), 0.0);
            return ++s.age >= s.life;
        });
        chunks.removeIf(c -> {
            c.o = c.p;
            c.turnO = c.turn;
            if (!c.still) {
                c.v = c.v.scale(c.lift > 0.0F ? 0.93 : 0.985).add(0.0, -0.052 + (double)(c.life - c.age > 16 ? c.lift : 0.0F), 0.0);
                c.turn = c.turn + c.spin;
                Vec3 n = c.p.add(c.v);
                BlockPos q = BlockPos.containing(n.x, n.y - (double)c.size * 0.4, n.z);
                if (!MC.level.getBlockState(q).getCollisionShape(MC.level, q).isEmpty()) {
                    if (c.v.y < -0.22) {
                        c.v = new Vec3(c.v.x * 0.5, -c.v.y * 0.32, c.v.z * 0.5);
                        c.spin *= 0.55F;
                        if (c.size > 0.4F) {
                            puff(c.p, new Vec3(0.0, 0.02, 0.0), 0.4F, 0.05F, 16, dust(c.state, c.p), 0.45F);
                        }
                    } else {
                        c.v = Vec3.ZERO;
                        c.still = true;
                    }
                } else {
                    c.p = n;
                }
            }

            return ++c.age >= c.life || c.p.y < (double)(MC.level.getMinBuildHeight() - 20);
        });

        for (int i = live.size() - 1; i >= 0; i--) {
            if (++live.get(i).age >= live.get(i).life) {
                live.remove(i);
            }
        }

        for (CineFX.Fx f : List.copyOf(live)) {
            f.tick();
        }

        ghosts.removeIf(g -> ++g.age >= g.life);
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent e) {
        if (MC.level != null) {
            if (e.getStage() == Stage.AFTER_CUTOUT_BLOCKS) {
                LuffyFX.view(e.getPoseStack().last().pose());
                float d = Mth.lerp(e.getPartialTick(), darkO, dark);
                if (d > 0.01F) {
                    night(d);
                }
            } else if (e.getStage() == Stage.AFTER_ENTITIES) {
                if (!chunks.isEmpty()) {
                    rubble(e);
                }
            } else if (e.getStage() == Stage.AFTER_PARTICLES) {
                if (live.isEmpty() && puffs.isEmpty() && streaks.isEmpty() && ghosts.isEmpty()) {
                    return;
                }

                paint(e);
            }
        }
    }

    private static void night(float alpha) {
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        PoseStack s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        int r = darkTint >> 16 & 0xFF;
        int g = darkTint >> 8 & 0xFF;
        int b = darkTint & 0xFF;
        int a = (int)(255.0F * alpha);
        BufferBuilder q = Tesselator.getInstance().getBuilder();
        q.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        q.vertex(-1.0, -1.0, 0.0).color(r, g, b, a).endVertex();
        q.vertex(1.0, -1.0, 0.0).color(r, g, b, a).endVertex();
        q.vertex(1.0, 1.0, 0.0).color(r, g, b, a).endVertex();
        q.vertex(-1.0, 1.0, 0.0).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(q.end());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        s.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    private static void rubble(RenderLevelStageEvent e) {
        PoseStack s = e.getPoseStack();
        Vec3 eye = e.getCamera().getPosition();
        BufferSource out = MC.renderBuffers().bufferSource();
        float partial = e.getPartialTick();
        boolean wang = MC.player != null && Client.local() != null && Wang.live(Client.local().form());
        Vec3 sight = wang ? MC.player.getPosition(partial).add(0.0, 1.2, 0.0).subtract(eye) : Vec3.ZERO;

        for (CineFX.Chunk c : chunks) {
            Vec3 p = c.o.lerp(c.p, (double)partial);
            if (!(p.distanceToSqr(eye) > 16384.0) && e.getFrustum().isVisible(new AABB(p, p).inflate((double)c.size))) {
                float t = (float)c.age + partial;
                float k = Mth.clamp(((float)c.life - t) / 14.0F, 0.0F, 1.0F);
                if (!c.slab) {
                    k *= (float)Mth.clamp((p.distanceTo(eye) - 1.2 - (double)c.size) / 1.8, 0.0, 1.0);
                }

                if (wang) {
                    double far = sight.lengthSqr();
                    double u = far < 0.01 ? 0.0 : Mth.clamp(p.subtract(eye).dot(sight) / far, 0.0, 1.0);
                    k *= (float)Mth.clamp(
                        (
                                p.add(0.0, c.slab ? (double)c.size * 0.2 : 0.0, 0.0).distanceTo(eye.add(sight.scale(u)))
                                    - (double)c.size * 0.75
                                    - 0.25
                                    - 0.8 * (1.0 - u)
                            )
                            / 0.8,
                        0.0,
                        1.0
                    );
                }

                if (!(k <= 0.0F)) {
                    s.pushPose();
                    s.translate(p.x - eye.x, p.y - eye.y, p.z - eye.z);
                    if (c.slab) {
                        float up = IchigoFX.ease(t / 4.0F);
                        s.translate(0.0, (double)(-c.size) * 0.9 * (double)(1.0F - up) - (double)(c.size * (1.0F - k)), 0.0);
                        s.mulPose(com.mojang.math.Axis.YP.rotationDegrees(c.yaw));
                        s.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-c.lean * up));
                        s.scale(c.size, c.size, c.size);
                    } else {
                        s.mulPose(new Quaternionf().rotationAxis((float)Math.toRadians((double)Mth.lerp(partial, c.turnO, c.turn)), c.axis));
                        s.scale(c.size * k, c.size * k, c.size * k);
                    }

                    s.translate(-0.5, -0.5, -0.5);
                    MC.getBlockRenderer().renderSingleBlock(c.state, s, out, c.light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
                    s.popPose();
                }
            }
        }

        out.endBatch();
    }

    private static void paint(RenderLevelStageEvent e) {
        CineFX.Brush b = new CineFX.Brush(e);

        for (CineFX.Ghost g : ghosts) {
            if (g.shape == null) {
                trace(g, b.partial);
            }
        }

        puffs.sort((x, y) -> Double.compare(y.p.distanceToSqr(b.eye), x.p.distanceToSqr(b.eye)));

        for (CineFX.Puff q : puffs) {
            if (!q.fire) {
                float t = ((float)q.age + b.partial) / (float)q.life;
                float a = q.alpha * Math.min(1.0F, t * 9.0F) * (1.0F - t * t);
                Vec3 p = q.o.lerp(q.p, (double)b.partial);
                a *= Mth.clamp((float)(p.distanceTo(b.eye) - (double)q.size * 0.8) / 3.2F, 0.0F, 1.0F);
                b.board(
                    SMOKE,
                    p,
                    q.size + q.grow * b.partial,
                    q.turn + q.spin * b.partial,
                    q.color,
                    a,
                    (float)(q.frame & 1) * 0.5F,
                    (float)(q.frame >> 1) * 0.5F,
                    (float)(q.frame & 1) * 0.5F + 0.5F,
                    (float)(q.frame >> 1) * 0.5F + 0.5F
                );
            }
        }

        b.out.endBatch(SMOKE);

        for (CineFX.Ghost gx : ghosts) {
            draw(b, gx);
        }

        for (CineFX.Fx f : List.copyOf(live)) {
            f.draw(b, (float)f.age + b.partial);
        }

        for (CineFX.Puff qx : puffs) {
            if (qx.fire) {
                float t = ((float)qx.age + b.partial) / (float)qx.life;
                float a = qx.alpha * Math.min(1.0F, t * 9.0F) * (1.0F - t);
                Vec3 p = qx.o.lerp(qx.p, (double)b.partial);
                a *= Mth.clamp((float)(p.distanceTo(b.eye) - (double)qx.size * 0.6) / 2.5F, 0.0F, 1.0F);
                b.board(
                    FIRE,
                    p,
                    qx.size + qx.grow * b.partial,
                    qx.turn,
                    IchigoFX.mix(qx.color, qx.to, t),
                    a,
                    (float)(qx.frame & 1) * 0.5F,
                    (float)(qx.frame >> 1) * 0.5F,
                    (float)(qx.frame & 1) * 0.5F + 0.5F,
                    (float)(qx.frame >> 1) * 0.5F + 0.5F
                );
            }
        }

        for (CineFX.Streak s : streaks) {
            float t = ((float)s.age + b.partial) / (float)s.life;
            Vec3 p = s.o.lerp(s.p, (double)b.partial);
            b.ribbon(STREAK, p, p.subtract(s.v.scale((double)s.len)), s.w * (1.0F - t * 0.6F), s.w * 0.2F, s.color, 1.0F - t * t, 0.0F);
        }

        b.out.endBatch();
    }

    static final class Brush {
        final Matrix4f m;
        final Vec3 eye;
        final BufferSource out = CineFX.CANVAS;
        final Vector3f right;
        final Vector3f up;
        final float partial;
        float clock;

        Brush(RenderLevelStageEvent e) {
            this.m = e.getPoseStack().last().pose();
            Camera c = e.getCamera();
            this.eye = c.getPosition();
            this.right = new Vector3f(c.getLeftVector()).negate();
            this.up = new Vector3f(c.getUpVector());
            this.partial = e.getPartialTick();
        }

        void v(VertexConsumer b, double x, double y, double z, float u, float v, int c, float a) {
            b.vertex(this.m, (float)(x - this.eye.x), (float)(y - this.eye.y), (float)(z - this.eye.z))
                .color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, (int)(255.0F * Mth.clamp(a, 0.0F, 1.0F)))
                .uv(u, v)
                .endVertex();
        }

        void board(RenderType t, Vec3 p, float size, float turn, int c, float a) {
            this.board(t, p, size, turn, c, a, 0.0F, 0.0F, 1.0F, 1.0F);
        }

        void board(RenderType t, Vec3 p, float size, float turn, int c, float a, float u0, float v0, float u1, float v1) {
            if (!(a < 0.006F) && !(size <= 0.0F)) {
                float s = Mth.sin(turn) * size;
                float k = Mth.cos(turn) * size;
                float rx = this.right.x * k + this.up.x * s;
                float ry = this.right.y * k + this.up.y * s;
                float rz = this.right.z * k + this.up.z * s;
                float ux = this.up.x * k - this.right.x * s;
                float uy = this.up.y * k - this.right.y * s;
                float uz = this.up.z * k - this.right.z * s;
                VertexConsumer b = this.out.getBuffer(t);
                this.v(b, p.x - (double)rx - (double)ux, p.y - (double)ry - (double)uy, p.z - (double)rz - (double)uz, u0, v1, c, a);
                this.v(b, p.x + (double)rx - (double)ux, p.y + (double)ry - (double)uy, p.z + (double)rz - (double)uz, u1, v1, c, a);
                this.v(b, p.x + (double)rx + (double)ux, p.y + (double)ry + (double)uy, p.z + (double)rz + (double)uz, u1, v0, c, a);
                this.v(b, p.x - (double)rx + (double)ux, p.y - (double)ry + (double)uy, p.z - (double)rz + (double)uz, u0, v0, c, a);
            }
        }

        Vec3 behind(Vec3 p, double far) {
            Vec3 d = p.subtract(this.eye).multiply(1.0, 0.0, 1.0);
            return d.lengthSqr() < 0.01 ? p : p.add(d.normalize().scale(far));
        }

        void drape(RenderType t, List<int[]> cells, Vec3 mid, float size, float turn, float lift, int c, float a) {
            if (!(a < 0.006F) && !(size < 0.1F)) {
                VertexConsumer b = this.out.getBuffer(t);
                float k = Mth.cos(turn) / size * 0.5F;
                float s = Mth.sin(turn) / size * 0.5F;

                for (int[] q : cells) {
                    double x = (double)q[0] - mid.x;
                    double z = (double)q[1] - mid.z;
                    double y = (double)q[2] / 16.0 + (double)lift;
                    if (!(Math.abs(x + 0.5) > (double)(size + 1.0F)) && !(Math.abs(z + 0.5) > (double)(size + 1.0F))) {
                        for (int i = 0; i < 4; i++) {
                            int dx = i != 1 && i != 2 ? 0 : 1;
                            int dz = i >= 2 ? 1 : 0;
                            double px = x + (double)dx;
                            double pz = z + (double)dz;
                            this.v(
                                b,
                                (double)(q[0] + dx),
                                y,
                                (double)(q[1] + dz),
                                Mth.clamp((float)(0.5 + px * (double)k + pz * (double)s), 0.0F, 1.0F),
                                Mth.clamp((float)(0.5 - px * (double)s + pz * (double)k), 0.0F, 1.0F),
                                c,
                                a
                            );
                        }
                    }
                }
            }
        }

        void plane(RenderType t, Vec3 p, Vec3 x, Vec3 y, int c, float a) {
            if (!(a < 0.006F)) {
                VertexConsumer b = this.out.getBuffer(t);
                this.v(b, p.x - x.x - y.x, p.y - x.y - y.y, p.z - x.z - y.z, 0.0F, 1.0F, c, a);
                this.v(b, p.x + x.x - y.x, p.y + x.y - y.y, p.z + x.z - y.z, 1.0F, 1.0F, c, a);
                this.v(b, p.x + x.x + y.x, p.y + x.y + y.y, p.z + x.z + y.z, 1.0F, 0.0F, c, a);
                this.v(b, p.x - x.x + y.x, p.y - x.y + y.y, p.z - x.z + y.z, 0.0F, 0.0F, c, a);
            }
        }

        void disc(RenderType t, Vec3 p, Vec3 normal, float size, float turn, int c, float a) {
            Vec3 n = normal.normalize();
            Vec3 x = Math.abs(n.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            Vec3 y = n.cross(x).normalize();
            double k = Math.cos((double)turn) * (double)size;
            double s = Math.sin((double)turn) * (double)size;
            this.plane(t, p, x.scale(k).add(y.scale(s)), y.scale(k).subtract(x.scale(s)), c, a);
        }

        void ribbon(RenderType t, Vec3 a, Vec3 b, float w0, float w1, int c, float a0, float a1) {
            Vec3 d = b.subtract(a);
            Vec3 look = a.add(b).scale(0.5).subtract(this.eye);
            Vec3 s = d.cross(look);
            if (!(s.lengthSqr() < 1.0E-9)) {
                s = s.normalize();
                VertexConsumer q = this.out.getBuffer(t);
                this.v(q, a.x - s.x * (double)w0, a.y - s.y * (double)w0, a.z - s.z * (double)w0, 0.0F, 1.0F, c, a0);
                this.v(q, a.x + s.x * (double)w0, a.y + s.y * (double)w0, a.z + s.z * (double)w0, 1.0F, 1.0F, c, a0);
                this.v(q, b.x + s.x * (double)w1, b.y + s.y * (double)w1, b.z + s.z * (double)w1, 1.0F, 0.0F, c, a1);
                this.v(q, b.x - s.x * (double)w1, b.y - s.y * (double)w1, b.z - s.z * (double)w1, 0.0F, 0.0F, c, a1);
            }
        }

        void solid(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha) {
            VertexConsumer q = this.out.getBuffer(IchigoFX.Paint.PEN);

            for (Vec3 p : new Vec3[]{a, b, c, d}) {
                IchigoFX.pt(
                    q,
                    this.m,
                    (float)(p.x - this.eye.x),
                    (float)(p.y - this.eye.y),
                    (float)(p.z - this.eye.z),
                    color,
                    alpha
                );
            }
        }

        Matrix4f at(Vec3 p) {
            return new Matrix4f(this.m)
                .translate((float)(p.x - this.eye.x), (float)(p.y - this.eye.y), (float)(p.z - this.eye.z));
        }
    }

    static final class Chunk {
        Vec3 p;
        Vec3 o;
        Vec3 v;
        BlockState state;
        float size;
        float spin;
        float turn;
        float turnO;
        float lift;
        Vector3f axis;
        int age;
        int life;
        int light;
        boolean still;
        boolean slab;
        float lean;
        float yaw;

        Chunk() {
        }
    }

    interface Draw {
        void at(CineFX.Brush var1, float var2);
    }

    abstract static class Fx {
        int age;
        int life;

        Fx() {
        }

        abstract void draw(CineFX.Brush var1, float var2);

        void tick() {
        }
    }

    private static final class Ghost {
        LivingEntity who;
        float[] shape;
        Vec3 at;
        List<Vec3> more;
        float yaw;
        int age;
        int life;
        int color;
        float alpha;

        private Ghost() {
        }
    }

    private static final class Ghosts extends RenderType {
        static final RenderType TYPE = create(
            "denji_ghost",
            DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS,
            65536,
            false,
            true,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(CULL).setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
        );

        private Ghosts() {
            super("denji_ghost", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 256, false, false, () -> {
            }, () -> {
            });
        }
    }

    static final class Paints extends RenderType {
        private Paints() {
            super("denji_cine", DefaultVertexFormat.POSITION_COLOR_TEX, Mode.QUADS, 256, false, false, () -> {
            }, () -> {
            });
        }

        static RenderType of(String tex, boolean add) {
            return create(
                "denji_cine_" + tex + (add ? "_add" : ""),
                DefaultVertexFormat.POSITION_COLOR_TEX,
                Mode.QUADS,
                65536,
                false,
                false,
                CompositeState.builder()
                    .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorTexShader))
                    .setTextureState(new TextureStateShard(new ResourceLocation("denji", "textures/fx/" + tex + ".png"), true, false))
                    .setCullState(NO_CULL)
                    .setTransparencyState(add ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
            );
        }
    }

    private static final class Puff {
        Vec3 p;
        Vec3 o;
        Vec3 v;
        float size;
        float grow;
        float turn;
        float spin;
        float alpha;
        float drag = 0.88F;
        float rise;
        int age;
        int life;
        int color;
        int frame;
        int to;
        boolean fire;

        private Puff() {
        }
    }

    private static final class Saga2 {
        private Saga2() {
        }

        static double floor(double x, double y, double z) {
            MutableBlockPos q = new MutableBlockPos();

            for (int i = 0; i < 9; i++) {
                BlockState s = CineFX.MC.level.getBlockState(q.set(Mth.floor(x), Mth.floor(y) - i, Mth.floor(z)));
                if (!s.getCollisionShape(CineFX.MC.level, q).isEmpty()) {
                    return i == 0 ? Double.NaN : (double)q.getY() + s.getCollisionShape(CineFX.MC.level, q).max(Axis.Y);
                }
            }

            return Double.NaN;
        }
    }

    private static final class Streak {
        Vec3 p;
        Vec3 o;
        Vec3 v;
        float w;
        float len;
        float fall;
        int age;
        int life;
        int color;

        private Streak() {
        }
    }

    private static final class Tracer implements VertexConsumer {
        float[] data = new float[4096];
        int n;

        private Tracer() {
        }

        public VertexConsumer vertex(double x, double y, double z) {
            if (this.n + 3 > this.data.length) {
                if (this.data.length > 524288) {
                    return this;
                }

                this.data = Arrays.copyOf(this.data, this.data.length * 2);
            }

            this.data[this.n++] = (float)x;
            this.data[this.n++] = (float)y;
            this.data[this.n++] = (float)z;
            return this;
        }

        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        public VertexConsumer uv(float u, float v) {
            return this;
        }

        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        public void endVertex() {
        }

        public void defaultColor(int r, int g, int b, int a) {
        }

        public void unsetDefaultColor() {
        }
    }
}
