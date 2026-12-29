package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
public final class RuinFX {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final List<RuinFX.Piece> PIECES = new ArrayList<>();
    private static final Map<LivingEntity, float[]> JELLY = new WeakHashMap<>();
    private static final List<RuinFX.Sheet> SHEETS = new ArrayList<>();
    private static final RandomSource DICE = RandomSource.create(7L);

    private RuinFX() {
    }

    static void lump(Ruin.Lump l) {
        if (MC.level != null && MC.player != null && PIECES.size() <= 44) {
            Set<Integer> all = new HashSet<>();

            for (int i = 0; i + 1 < l.cells().length; i += 2) {
                all.add(l.cells()[i]);
            }

            List<int[]> keep = new ArrayList<>();

            for (int i = 0; i + 1 < l.cells().length; i += 2) {
                int c = l.cells()[i];
                if (!all.contains(c + 1)
                    || !all.contains(c - 1)
                    || !all.contains(c + 128)
                    || !all.contains(c - 128)
                    || !all.contains(c + 16384)
                    || !all.contains(c - 16384)) {
                    keep.add(new int[]{c, l.cells()[i + 1]});
                }
            }

            RuinFX.Piece p = new RuinFX.Piece();
            p.what = new BlockState[keep.size()];
            p.cells = new int[keep.size()];

            for (int ix = 0; ix < keep.size(); ix++) {
                p.cells[ix] = keep.get(ix)[0];
                p.what[ix] = Block.stateById(keep.get(ix)[1]);
            }

            if (p.what.length != 0) {
                p.kind = l.kind();
                p.root = l.at();
                p.at = p.o = Vec3.atBottomCenterOf(l.at());
                p.way = l.way().lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : l.way();
                p.v = l.kind() == 1 ? l.way() : Vec3.ZERO;
                p.life = l.kind() == 0 ? 74 + CineFX.R.nextInt(20) : 110;
                p.spin = l.kind() == 0 ? 0.35F : (4.0F + 7.0F * CineFX.R.nextFloat()) * (float)(CineFX.R.nextBoolean() ? 1 : -1);
                int top = MC.level.getHeight(Types.WORLD_SURFACE, l.at().getX(), l.at().getZ());
                p.light = l.at().getY() > top - 20
                    ? LevelRenderer.getLightColor(MC.level, l.at().atY(top + 1))
                    : LevelRenderer.getLightColor(MC.level, l.at().above());
                PIECES.add(p);
            }
        }
    }

    private static void dust(Vec3 at, int n, double spread, float size) {
        BlockState g = CineFX.ground(at);
        int c = CineFX.dust(g, at);

        for (int i = 0; i < CineFX.amount((double)n); i++) {
            CineFX.puff(
                at.add(CineFX.r() * spread, 0.3 + CineFX.R.nextDouble() * 0.6, CineFX.r() * spread),
                new Vec3(CineFX.r() * 0.12, 0.03 + CineFX.R.nextDouble() * 0.07, CineFX.r() * 0.12),
                size,
                0.05F,
                24 + CineFX.R.nextInt(18),
                c,
                0.5F
            );
        }
    }

    /** world effects of Luffy take the tone of the form, not the warm menu colour */
    private static int tint(Ruin.Sweep s) {
        Client.View v = Client.VIEWS.get(s.who());
        if (v == null || v.form() < 50 || v.form() > 59) {
            return s.color();
        }
        return switch (v.form()) {
            case 51, 55, 57 -> 0xC2324E;
            case 52 -> 0xE99A8C;
            case 54 -> 0x4A7CE0;
            case 56 -> 0xB8523E;
            case 58, 59 -> 0xBFE4F2;
            default -> 0xDCE8E6;
        };
    }

    static void sweep(Ruin.Sweep s) {
        if (MC.level != null && MC.player != null) {
            Vec3 at = s.at();
            Vec3 d = s.way();
            int col = tint(s);
            double far = MC.player.position().distanceTo(at);
            switch (s.kind()) {
                case 0:
                    upright(at, d.normalize(), s.reach(), Math.min(s.size(), 22.0F), col);
                    break;
                case 1:
                    level(at, d.normalize(), s.reach(), s.size(), col);
                    break;
                case 2:
                    beam(at, d.normalize(), s.reach(), s.size(), col);
                    break;
                case 3:
                    wave(at, s.reach(), s.size());
                    break;
                case 4:
                    if (MC.level.getEntity(s.who()) instanceof LivingEntity e) {
                        JELLY.put(e, new float[]{0.0F, s.size()});
                    }
                    break;
                case 5:
                    thunder(at, d, s.size(), (int)s.reach(), col);
                    break;
                case 6:
                    dome(at, s.size(), col);
                    break;
                case 7:
                    if (MC.level.getEntity(s.who()) instanceof LivingEntity e) {
                        eyes(e);
                    }
            }

            if (s.kind() <= 2 && far < 60.0) {
                CineFX.flash(at.add(0.0, 1.2, 0.0), 1.4F, new IchigoFX.Ink(1052688, col, col, 16777215, col), 5);
            }
        }
    }

    private static void upright(Vec3 at, Vec3 d, float reach, float tall, int col) {
        Vec3 side = new Vec3(-d.z, 0.0, d.x);
        int life = 18 + (int)(reach / 6.0F);
        float run = reach / 11.0F;
        CineFX.add(
            life,
            (b, t) -> {
                float front = Math.min(reach, run * t);
                float tail = Math.max(0.0F, front - 16.0F);
                float a = Mth.clamp(((float)life - t) / 9.0F, 0.0F, 1.0F);
                int n = 8;

                for (int i = 0; i < n && a > 0.0F; i++) {
                    float k0 = (float)i / (float)n;
                    float k1 = (float)(i + 1) / (float)n;
                    Vec3 p0 = at.add(d.scale((double)Mth.lerp(k0, tail, front)));
                    Vec3 p1 = at.add(d.scale((double)Mth.lerp(k1, tail, front)));
                    double h0 = (double)tall * Math.sin(Math.PI * Math.pow((double)k0, 1.7));
                    double h1 = (double)tall * Math.sin(Math.PI * Math.pow((double)k1, 1.7));
                    float a0 = a * k0;
                    float a1 = a * k1;
                    WangFX.quad(
                        b,
                        CineFX.STREAK,
                        p0.add(0.0, h0, 0.0),
                        p1.add(0.0, h1, 0.0),
                        p1.add(0.0, -0.4, 0.0),
                        p0.add(0.0, -0.4, 0.0),
                        0.5F,
                        0.5F,
                        0.5F,
                        0.5F,
                        col,
                        a0 * 0.55F,
                        a1 * 0.55F
                    );
                    Vec3 q0 = p0.add(0.0, h0, 0.0);
                    Vec3 q1 = p1.add(0.0, h1, 0.0);
                    b.ribbon(CineFX.STREAK, q0, q1, 1.3F, 1.3F, col, a0, a1);
                    b.ribbon(CineFX.STREAK, q0, q1, 0.4F, 0.4F, 16777215, a0, a1);
                }

                float g = Mth.clamp(((float)life - t) / (float)life, 0.0F, 1.0F);
                b.ribbon(
                    CineFX.STREAK,
                    at.add(d.scale(1.5)).add(0.0, 0.15, 0.0),
                    at.add(d.scale((double)front)).add(0.0, 0.15, 0.0),
                    0.5F,
                    0.9F,
                    col,
                    g * 0.5F,
                    g * 0.8F
                );
            }
        );
        along(at, d, reach, run, life, (p, i) -> {
            for (int k = -1; k <= 1; k += 2) {
                dust(CineFX.under(p.add(side.scale((double)k * 1.6)).add(0.0, 3.0, 0.0)), 2, 0.6, 1.1F);
            }
        });
    }

    private static void level(Vec3 at, Vec3 d, float reach, float wide, int col) {
        int life = 20 + (int)(reach / 8.0F);
        float run = reach / 9.0F;
        double open = Math.atan2((double)wide, (double)reach);
        Vec3 side = new Vec3(-d.z, 0.0, d.x);
        CineFX.add(
            life,
            (b, t) -> {
                float r1 = Math.min(reach, run * t);
                float r0 = Math.max(0.5F, r1 - 7.0F - r1 * 0.2F);
                float a = Mth.clamp(((float)life - t) / 10.0F, 0.0F, 1.0F);
                int n = 14;

                for (int i = 0; i < n; i++) {
                    double x0 = Mth.lerp((double)i / (double)n, -open, open);
                    double x1 = Mth.lerp((double)(i + 1) / (double)n, -open, open);
                    Vec3 u = d.scale(Math.cos(x0)).add(side.scale(Math.sin(x0)));
                    Vec3 v = d.scale(Math.cos(x1)).add(side.scale(Math.sin(x1)));
                    WangFX.quad(
                        b,
                        CineFX.STREAK,
                        at.add(u.scale((double)r0)),
                        at.add(v.scale((double)r0)),
                        at.add(v.scale((double)r1)),
                        at.add(u.scale((double)r1)),
                        0.03F,
                        0.5F,
                        0.5F,
                        0.5F,
                        col,
                        a * 0.5F,
                        a * 0.5F
                    );
                    b.ribbon(CineFX.STREAK, at.add(u.scale((double)r1)), at.add(v.scale((double)r1)), 0.9F, 0.9F, col, a, a);
                    b.ribbon(CineFX.STREAK, at.add(u.scale((double)r1)), at.add(v.scale((double)r1)), 0.28F, 0.28F, 16777215, a, a);
                }
            }
        );
    }

    private static void beam(Vec3 at, Vec3 d, float reach, float r, int col) {
        int life = 16;
        CineFX.add(life, (b, t) -> {
            float k = Math.min(1.0F, t / 3.0F);
            float a = Mth.clamp(((float)life - t) / 9.0F, 0.0F, 1.0F);
            float w = r * (0.55F + 0.45F * a);
            Vec3 end = at.add(d.scale((double)(reach * k)));
            b.ribbon(CineFX.STREAK, at.add(d.scale(1.2)), end, w * 1.5F, w * 1.7F, col, a * 0.7F, a * 0.35F);
            b.ribbon(CineFX.STREAK, at.add(d.scale(1.2)), end, w * 0.55F, w * 0.6F, 16777215, a * 0.9F, a * 0.5F);

            for (int i = 0; i < 6; i++) {
                float q = ((float)i + 0.5F * t / (float)life) / 6.0F;
                if (q < k) {
                    b.disc(CineFX.RING, at.add(d.scale((double)(reach * q))), d, w * (1.3F + 0.8F * t / (float)life), 0.0F, col, a * 0.55F);
                }
            }
        });
        along(at, d, reach, reach / 5.0F, 6, (p, i) -> dust(CineFX.under(p), 3, (double)r * 0.7, 1.2F));
    }

    private static void dome(Vec3 at, float r, int col) {
        int life = 22;
        CineFX.shock(at.add(0.0, 0.4, 0.0), new Vec3(0.0, 1.0, 0.0), r * 2.1F, life, 16777215, col);
        CineFX.shock(at.add(0.0, 1.6, 0.0), new Vec3(0.0, 1.0, 0.0), r * 1.5F, life - 6, col, col);

        for (int i = 0; i < CineFX.amount(10.0 + (double)r * 2.4); i++) {
            double x = (double)i * 2.4;
            double q = (double)r * (0.75 + 0.3 * CineFX.R.nextDouble());
            Vec3 p = CineFX.under(at.add(Math.cos(x) * q, 2.5, Math.sin(x) * q));
            BlockState g = CineFX.ground(p);
            CineFX.puff(
                p.add(0.0, 0.4, 0.0),
                new Vec3(Math.cos(x) * 0.24, 0.06, Math.sin(x) * 0.24),
                1.3F + r * 0.06F,
                0.07F,
                30 + CineFX.R.nextInt(22),
                CineFX.dust(g, p),
                0.55F
            );
        }
    }

    private static void thunder(Vec3 from, Vec3 to, float w, int life, int col) {
        Vec3 d = to.subtract(from);
        int n = Math.max(5, Math.min(14, (int)(d.length() / 1.8)));
        double wild = Math.min(1.0, d.length() / 14.0);
        int seed = CineFX.R.nextInt(9999);
        CineFX.add(
            life,
            (b, t) -> {
                float a = 1.0F - t / (float)life;
                Random r = new Random((long)(seed + (int)t / 2));
                Vec3 p = from;

                for (int ix = 1; ix <= n; ix++) {
                    Vec3 q = from.add(d.scale((double)ix / (double)n));
                    if (ix < n) {
                        q = q.add((r.nextDouble() - 0.5) * 2.4 * wild, (r.nextDouble() - 0.5) * 1.8 * wild, (r.nextDouble() - 0.5) * 2.4 * wild);
                    }

                    b.ribbon(CineFX.STREAK, p, q, w * 0.5F, w * 0.5F, col, a, a);
                    b.ribbon(CineFX.STREAK, p, q, w * 0.16F, w * 0.16F, 16777215, a, a);
                    if (ix < n && ix % 2 == 0) {
                        b.ribbon(
                            CineFX.STREAK,
                            q,
                            q.add((r.nextDouble() - 0.5) * 5.0, (r.nextDouble() - 0.6) * 4.0, (r.nextDouble() - 0.5) * 5.0),
                            w * 0.22F,
                            0.03F,
                            col,
                            a * 0.8F,
                            0.0F
                        );
                    }

                    p = q;
                }

                b.board(CineFX.GLOW, to, 2.4F * w + 1.2F * a, 0.0F, col, a * 0.8F);
                b.board(CineFX.FLARE, to, 1.9F * w, t, 16777215, a * a);
            }
        );

        for (int i = 0; i < CineFX.amount(18.0); i++) {
            CineFX.spark(to, CineFX.ball().scale(0.55), 0.05F, 2.0F, 12, i % 2 == 0 ? 16777215 : col, 0.02F);
        }
    }

    private static void eyes(LivingEntity e) {
        int life = 13;
        CineFX.add(
            life,
            (b, t) -> {
                if (e.isAlive() && (e != MC.player || !MC.options.getCameraType().isFirstPerson())) {
                    float k = Mth.sin((float) Math.PI * Math.min(1.0F, t / (float)life));
                    float y = (float)Math.toRadians((double)Mth.rotLerp(b.partial, e.yBodyRotO, e.yBodyRot));
                    Vec3 f = new Vec3((double)(-Mth.sin(y)), 0.0, (double)Mth.cos(y));
                    Vec3 s = new Vec3(f.z, 0.0, -f.x);
                    Vec3 up = new Vec3(0.0, 1.0, 0.0);
                    Vec3 head = e.getPosition(b.partial).add(0.0, (double)e.getBbHeight() * 0.86, 0.0).add(f.scale(0.24));

                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 root = head.add(s.scale((double)i * 0.11));
                        Vec3 c = root.add(f.scale(0.75 * (double)k))
                            .add(s.scale((double)i * 0.12 * (double)k))
                            .add(0.0, 0.08 * (double)k * (double)Mth.sin(t * 1.9F), 0.0);
                        float r = 0.09F + 0.12F * k;
                        Vec3 w = s.scale(0.03);
                        b.solid(root.add(w), c.add(w), c.subtract(w), root.subtract(w), 15981771, 1.0F);

                        for (int j = 0; j < 4; j++) {
                            double a0 = (double)j * Math.PI / 2.0;
                            double a1 = a0 + (Math.PI / 4);
                            double a2 = a0 + (Math.PI / 2);

                            for (int q = 0; q < 3; q++) {
                                float z = q == 0 ? r * 1.18F : (q == 1 ? r : r * 0.34F);
                                Vec3 m = c.add(f.scale(0.02 * (double)q));
                                b.solid(
                                    m,
                                    m.add(s.scale(Math.cos(a0) * (double)z)).add(up.scale(Math.sin(a0) * (double)z)),
                                    m.add(s.scale(Math.cos(a1) * (double)z)).add(up.scale(Math.sin(a1) * (double)z)),
                                    m.add(s.scale(Math.cos(a2) * (double)z)).add(up.scale(Math.sin(a2) * (double)z)),
                                    q == 1 ? 16777215 : 1445908,
                                    1.0F
                                );
                            }
                        }
                    }
                }
            }
        );
    }

    private static void along(Vec3 at, Vec3 d, float reach, float run, int life, RuinFX.At f) {
        int[] n = new int[]{0};
        CineFX.add(life, (b, t) -> {
        }, () -> {
            for (int i = 0; i < 2; i++) {
                double s = (double)run * ((double)n[0] + (double)i * 0.5);
                if (s > 1.5 && s < (double)reach) {
                    f.at(at.add(d.scale(s)), n[0]);
                }
            }

            n[0]++;
        });
    }

    private static void wave(Vec3 at, float r, float high) {
        if (SHEETS.size() > 12) {
            SHEETS.remove(0);
        }

        RuinFX.Sheet s = new RuinFX.Sheet();
        s.at = at;
        s.r = Math.min(r, 20.0F);
        s.high = high;
        s.life = (int)(12.0F + s.r * 1.3F);
        int n = Mth.ceil(s.r);
        int bx = Mth.floor(at.x);
        int by = Mth.floor(at.y + 0.2);
        int bz = Mth.floor(at.z);
        MutableBlockPos q = new MutableBlockPos();

        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                if (!((float)(x * x + z * z) > s.r * s.r)) {
                    for (int y = 3; y >= -5; y--) {
                        BlockState b = MC.level.getBlockState(q.set(bx + x, by + y, bz + z));
                        if (b.isCollisionShapeFullBlock(MC.level, q)) {
                            if (y != 3 && b.getRenderShape() == RenderShape.MODEL) {
                                RuinFX.Tile t = new RuinFX.Tile();
                                t.x = bx + x;
                                t.z = bz + z;
                                t.y = (double)(by + y) + 1.004;
                                List<BakedQuad> quads = MC.getBlockRenderer().getBlockModel(b).getQuads(b, Direction.UP, DICE, ModelData.EMPTY, null);
                                t.s = quads.isEmpty() ? MC.getBlockRenderer().getBlockModel(b).getParticleIcon(ModelData.EMPTY) : quads.get(0).getSprite();
                                t.color = !quads.isEmpty() && quads.get(0).isTinted()
                                    ? MC.getBlockColors().getColor(b, MC.level, q, quads.get(0).getTintIndex())
                                    : 16777215;
                                t.light = LevelRenderer.getLightColor(MC.level, q.above());
                                s.tiles.add(t);
                            }
                            break;
                        }
                    }
                }
            }
        }

        SHEETS.add(s);
    }

    private static double lift(RuinFX.Sheet s, double x, double z, float t) {
        double d = Math.hypot(x - s.at.x, z - s.at.z);
        double k = (double)(t / (float)s.life);
        double front = (double)s.r * k * 1.15;
        double w = 1.1 + (double)s.r * 0.11;
        if (d > (double)s.r) {
            return 0.0;
        } else {
            double edge = Math.min(1.0, ((double)s.r - d) / 2.0);
            double u = (d - front) / w;
            edge *= Mth.clamp((d - 0.4) / 2.0, 0.15, 1.0);
            double main = Math.exp(-u * u);
            double after = d < front ? 0.45 * Math.exp(-Math.pow((d - front + w * 2.6) / w, 2.0)) : 0.0;
            return (double)s.high * (main + after) * edge * (1.0 - 0.65 * k);
        }
    }

    private static double ride(LivingEntity e, float partial) {
        double up = 0.0;

        for (RuinFX.Sheet s : SHEETS) {
            if (Math.abs(e.getY() - s.at.y) < 3.0) {
                up = Math.max(up, lift(s, e.getX(), e.getZ(), (float)s.age + partial));
            }
        }

        return up;
    }

    private static void sheets(RenderLevelStageEvent e) {
        Vec3 eye = e.getCamera().getPosition();
        BufferSource out = MC.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer v = out.getBuffer(type);
        Pose pose = e.getPoseStack().last();

        for (RuinFX.Sheet s : SHEETS) {
            float t = (float)s.age + e.getPartialTick();

            for (RuinFX.Tile q : s.tiles) {
                double c = lift(s, (double)q.x + 0.5, (double)q.z + 0.5, t);
                if (!(c < 0.03)) {
                    for (int i = 0; i < 4; i++) {
                        double x0 = (double)q.x + (double)(i & 1) * 0.5;
                        double z0 = (double)q.z + (double)(i >> 1) * 0.5;
                        double[][] p = new double[][]{{x0, z0}, {x0, z0 + 0.5}, {x0 + 0.5, z0 + 0.5}, {x0 + 0.5, z0}};
                        double h0 = lift(s, x0, z0, t);
                        double hx = lift(s, x0 + 0.5, z0, t) - h0;
                        double hz = lift(s, x0, z0 + 0.5, t) - h0;
                        float shade = Mth.clamp((float)(0.94 + hx * 0.5 + hz * 0.28), 0.5F, 1.0F);
                        int r = (int)((float)(q.color >> 16 & 0xFF) * shade);
                        int g = (int)((float)(q.color >> 8 & 0xFF) * shade);
                        int b = (int)((float)(q.color & 0xFF) * shade);

                        for (double[] w : p) {
                            double y = q.y + lift(s, w[0], w[1], t);
                            v.vertex(pose.pose(), (float)(w[0] - eye.x), (float)(y - eye.y), (float)(w[1] - eye.z))
                                .color(r, g, b, 255)
                                .uv(q.s.getU((w[0] - (double)q.x) * 16.0), q.s.getV((w[1] - (double)q.z) * 16.0))
                                .overlayCoords(OverlayTexture.NO_OVERLAY)
                                .uv2(q.light)
                                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                                .endVertex();
                        }
                    }
                }
            }
        }

        out.endBatch(type);
    }

    static void squash(LivingEntity e, PoseStack s, float partial) {
        if (!SHEETS.isEmpty() && e.onGround()) {
            s.translate(0.0, ride(e, partial), 0.0);
        }

        Client.View me = e instanceof Player ? Client.VIEWS.get(e.getId()) : null;
        if (me != null && Rubber.is(me.form())) {
            float go = Math.min(1.0F, e.walkAnimation.speed(partial));
            float t = (float)e.tickCount + partial;
            float up = e.onGround() ? 0.0F : Mth.clamp((float)Math.abs(e.getY() - e.yo) * 0.35F, 0.0F, 0.3F);
            float y = 1.0F + up + 0.02F * Mth.sin(t * 0.16F) + 0.09F * go * Mth.sin(e.walkAnimation.position(partial) * 1.3F);
            float w = 1.0F / Mth.sqrt(y);
            s.scale(w, y, w);
        }

        float[] j = JELLY.get(e);
        if (j != null) {
            float t = j[0] + partial;
            float a = j[1] * (float)Math.exp((double)(-t * 0.17F)) * Mth.cos(t * 0.95F);
            float y = Mth.clamp(1.0F - 0.52F * a, 0.42F, 1.75F);
            float w = 1.0F / Mth.sqrt(y);
            s.scale(w, y, w);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOW
    )
    public static void before(Pre<?, ?> e) {
        if (!e.isCanceled() && !Cinema.lit && (JELLY.containsKey(e.getEntity()) || !SHEETS.isEmpty() && e.getEntity().onGround())) {
            squash(e.getEntity(), e.getPoseStack(), e.getPartialTick());
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent e) {
        if (e.phase == Phase.END && !MC.isPaused()) {
            if (MC.level == null) {
                PIECES.clear();
                SHEETS.clear();
                JELLY.clear();
            } else {
                JELLY.values().removeIf(j -> ++j[0] > 24.0F);
                SHEETS.removeIf(s -> ++s.age >= s.life);
                PIECES.removeIf(px -> ++px.age > px.life);

                for (RuinFX.Piece p : PIECES) {
                    p.o = p.at;
                    p.turnO = p.turn;
                    if (p.kind == 0) {
                        BlockPos under = BlockPos.containing(p.at.x, p.at.y - 0.2, p.at.z);
                        if (p.age > 3 && MC.level.getBlockState(under).getCollisionShape(MC.level, under).isEmpty()) {
                            p.v = new Vec3(p.way.x * 0.05, Math.max(-1.6, p.v.y - 0.06), p.way.z * 0.05);
                            p.at = p.at.add(p.v);
                        } else {
                            if (p.v.y < -0.4) {
                                dust(p.at.add(0.0, 0.6, 0.0), 5, 1.4, 1.2F);
                            }

                            p.v = Vec3.ZERO;
                        }

                        if (p.turn < 86.0F) {
                            p.spin *= 1.17F;
                            p.turn = p.turn + p.spin;
                            if (p.turn >= 86.0F) {
                                p.turn = 86.0F;
                                Vec3 d = p.way.normalize();

                                for (int i = 1; i <= 4; i++) {
                                    dust(CineFX.under(p.at.add(d.scale((double)i * 1.7)).add(0.0, 1.5, 0.0)), 3, 0.9, 1.1F);
                                }

                                MC.level.playLocalSound(p.at.x, p.at.y, p.at.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.4F, 0.5F, false);
                            }
                        }
                    } else if (p.age < p.life) {
                        p.v = p.v.add(0.0, -0.045, 0.0);
                        p.at = p.at.add(p.v);
                        p.turn = p.turn + p.spin;
                        if (p.v.y < 0.0) {
                            BlockPos q = BlockPos.containing(p.at);
                            if (!MC.level.getBlockState(q).getCollisionShape(MC.level, q).isEmpty() || p.at.y < (double)MC.level.getMinBuildHeight()) {
                                p.age = p.life;
                                dust(p.at.add(0.0, 1.0, 0.0), 6, 1.0, 1.4F);

                                for (int i = 0; i < CineFX.amount(8.0); i++) {
                                    CineFX.chunk(
                                        p.what[CineFX.R.nextInt(p.what.length)],
                                        p.at.add(CineFX.ball()),
                                        new Vec3(CineFX.r() * 0.3, 0.2 + CineFX.R.nextDouble() * 0.3, CineFX.r() * 0.3),
                                        0.25F + CineFX.R.nextFloat() * 0.45F,
                                        26 + CineFX.R.nextInt(20)
                                    );
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent e) {
        if (MC.level != null && e.getStage() == Stage.AFTER_ENTITIES) {
            if (!SHEETS.isEmpty()) {
                sheets(e);
            }

            if (!PIECES.isEmpty()) {
                PoseStack s = e.getPoseStack();
                Vec3 eye = e.getCamera().getPosition();
                BufferSource out = MC.renderBuffers().bufferSource();
                float partial = e.getPartialTick();

                for (RuinFX.Piece p : PIECES) {
                    Vec3 at = p.o.lerp(p.at, (double)partial);
                    if (!(at.distanceToSqr(eye) > 22500.0) && e.getFrustum().isVisible(new AABB(at, at).inflate(p.kind == 0 ? 14.0 : 4.0))) {
                        float gone = Mth.clamp(((float)(p.life - p.age) - partial) / 12.0F, 0.0F, 1.0F);
                        float turn = Mth.lerp(partial, p.turnO, p.turn);
                        if (p.kind == 1) {
                            gone *= (float)Mth.clamp((at.distanceTo(eye) - 3.0) / 3.0, 0.0, 1.0);
                        }

                        if (!(gone <= 0.0F)) {
                            s.pushPose();
                            s.translate(
                                at.x - eye.x,
                                at.y - eye.y - (p.kind == 0 ? (double)(1.0F - gone) * 1.4 : 0.0),
                                at.z - eye.z
                            );
                            Vec3 d = p.way.multiply(1.0, 0.0, 1.0).normalize();
                            if (d.lengthSqr() < 0.5) {
                                d = new Vec3(1.0, 0.0, 0.0);
                            }

                            s.mulPose(new Quaternionf().rotationAxis((float)Math.toRadians((double)turn), (float)d.z, 0.0F, (float)(-d.x)));
                            if (p.kind == 1) {
                                s.scale(gone, gone, gone);
                            }

                            s.translate(-0.5, 0.0, -0.5);

                            for (int i = 0; i < p.cells.length; i++) {
                                BlockState b = p.what[i];
                                if (b.getRenderShape() == RenderShape.MODEL) {
                                    int c = p.cells[i];
                                    s.pushPose();
                                    s.translate((float)((c & 127) - 32), (float)((c >> 7 & 127) - 32), (float)((c >> 14 & 127) - 32));
                                    BakedModel model = MC.getBlockRenderer().getBlockModel(b);
                                    int hue = MC.getBlockColors().getColor(b, MC.level, p.root, 0);

                                    for (RenderType r : model.getRenderTypes(b, DICE, ModelData.EMPTY)) {
                                        MC.getBlockRenderer()
                                            .getModelRenderer()
                                            .renderModel(
                                                s.last(),
                                                out.getBuffer(RenderTypeHelper.getEntityRenderType(r, false)),
                                                b,
                                                model,
                                                (float)(hue >> 16 & 0xFF) / 255.0F,
                                                (float)(hue >> 8 & 0xFF) / 255.0F,
                                                (float)(hue & 0xFF) / 255.0F,
                                                p.light,
                                                OverlayTexture.NO_OVERLAY,
                                                ModelData.EMPTY,
                                                r
                                            );
                                    }

                                    s.popPose();
                                }
                            }

                            s.popPose();
                        }
                    }
                }

                out.endBatch();
            }
        }
    }

    private interface At {
        void at(Vec3 var1, int var2);
    }

    private static final class Piece {
        BlockState[] what;
        int[] cells;
        Vec3 at;
        Vec3 o;
        Vec3 v;
        Vec3 way;
        BlockPos root;
        int kind;
        int age;
        int life;
        int light;
        float turn;
        float turnO;
        float spin;
        double floor;

        private Piece() {
        }
    }

    private static final class Sheet {
        Vec3 at;
        float r;
        float high;
        int age;
        int life;
        List<RuinFX.Tile> tiles = new ArrayList<>();

        private Sheet() {
        }
    }

    private static final class Tile {
        int x;
        int z;
        double y;
        TextureAtlasSprite s;
        int color;
        int light;

        private Tile() {
        }
    }
}
