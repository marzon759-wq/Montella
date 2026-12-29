package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

/** V34 finisher effects. Motion trails read the drawn bones; everything that says "hit" waits for {@link Kata.Beat}. */
@EventBusSubscriber(modid = "denji", value = Dist.CLIENT)
public final class KataFX {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final int RH = 0, LH = 1, RF = 2, LF = 3, TIP = 4, TAIL = 5, HEAD = 6;
    private static final int WHITE = 0xF4F7FA, INK = 0x0B0B10, BLOOD = 0xD0222E;
    private static final int[] HUE = {0x3FA4F0, 0xE0392F, 0xB9C4D2, 0x35B878, 0x2FD9CF, 0xA9825C, 0xE9EEF2, 0x4FB6D6, 0xE2B24A, 0xC92B34};
    private static final Map<LivingEntity, Track> TRACKS = new WeakHashMap<>();
    private static Track open;
    private static LivingEntity who;
    private static float now;
    private static int level = -1;

    private KataFX() {
    }

    // ------------------------------------------------------------- quality

    static int level() {
        if (level < 0) {
            level = 2;
            try {
                level = Mth.clamp(Integer.parseInt(Files.readString(file()).trim()), 0, 2);
            } catch (Exception e) {
                level = 2;
            }
        }
        return level;
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("crossedblades-efekt.txt");
    }

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent e) {
        var root = Commands.literal("cbefekt");
        String[] n = {"dusuk", "orta", "yuksek"};
        for (int i = 0; i < 3; i++) {
            int k = i;
            root.then(Commands.literal(n[i]).executes(x -> {
                level = k;
                try {
                    Files.writeString(file(), "" + k);
                } catch (Exception ignored) {
                    // the choice still holds for this session
                }
                x.getSource().sendSuccess(() -> Component.literal("Crossed Blades efekt kalitesi: " + n[k]), false);
                return 1;
            }));
        }
        e.getDispatcher().register(root);
    }

    private static float lod(Vec3 at) {
        double d = MC.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        float far = d < 18.0 ? 1.0F : (d < 34.0 ? 0.55F : 0.25F);
        return far * (level() == 2 ? 1.0F : (level() == 1 ? 0.6F : 0.28F));
    }

    private static int many(double n, Vec3 at) {
        return CineFX.amount(n * lod(at));
    }

    /** things close to the lens get thinner so the view stays open */
    private static float veil(Vec3 at) {
        double d = MC.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        return Mth.clamp((float)(d - 0.7) / 2.6F, 0.12F, 1.0F);
    }

    // ------------------------------------------------------------- bones

    static final class Track {
        final Vec3[][] p = new Vec3[7][48];
        final float[] when = new float[48];
        int n;
        float last = -100.0F;
        long shown = -100L;

        Vec3 at(int k) {
            return this.n == 0 ? null : this.p[k][(this.n - 1) % 48];
        }

        boolean fresh() {
            return MC.level != null && MC.level.getGameTime() - this.shown < 3L;
        }

        Vec3 past(int k, float t) {
            Vec3 later = null;
            float lt = 0.0F;
            for (int i = this.n - 1; i >= Math.max(0, this.n - 47); i--) {
                Vec3 q = this.p[k][i % 48];
                float w = this.when[i % 48];
                if (q == null) {
                    return later;
                }
                if (w <= t) {
                    return later == null ? q : q.lerp(later, Mth.clamp((t - w) / Math.max(0.001F, lt - w), 0.0F, 1.0F));
                }
                later = q;
                lt = w;
            }
            return later;
        }
    }

    static void begin(LivingEntity e, boolean on, float time) {
        open = null;
        if (on && LuffyFX.viewed() && MC.level != null && !CineFX.capturing()) {
            who = e;
            now = time;
            open = TRACKS.computeIfAbsent(e, k -> new Track());
            if (Math.abs(time - open.last) > 6.0F) {
                open.n = 0;
            }
        }
    }

    static void end() {
        open = null;
    }

    static void note(PoseStack pose, GeoBone b) {
        Track t = open;
        if (t == null) {
            return;
        }
        String s = b.getName();
        int k = switch (s) {
            case "rightHand" -> RH;
            case "leftHand" -> LH;
            case "rightFoot" -> RF;
            case "leftFoot" -> LF;
            case "yeoui" -> TIP;
            case "sword" -> TAIL;
            case "head" -> HEAD;
            default -> -1;
        };
        if (k < 0) {
            return;
        }
        PoseStack q = new PoseStack();
        q.last().pose().set(pose.last().pose());
        RenderUtils.prepMatrixForBone(q, b);
        float x = b.getPivotX();
        float y = b.getPivotY() - (k == RH || k == LH ? 2.0F : (k == RF || k == LF ? 1.0F : (k == HEAD ? -5.0F : 0.0F)));
        float z = b.getPivotZ() + (k == TIP ? -19.0F : (k == TAIL ? 10.0F : (k == RF || k == LF ? -1.0F : (k == HEAD ? -4.0F : 0.0F))));
        Vec3 p = LuffyFX.world(q.last().pose(), x / 16.0F, y / 16.0F, z / 16.0F);
        if (t.n == 0 || now - t.last > 0.02F) {
            t.n++;
            t.last = now;
            t.when[(t.n - 1) % 48] = now;
            for (int i = 0; i < 7; i++) {
                t.p[i][(t.n - 1) % 48] = t.n > 1 ? t.p[i][(t.n - 2) % 48] : null;
            }
        }
        t.p[k][(t.n - 1) % 48] = p;
        t.shown = MC.level.getGameTime();
    }

    // ------------------------------------------------------------- brushes

    private static float a01(float t, float in, float hold, float out) {
        return Mth.clamp(Math.min(t / Math.max(0.01F, in), (in + hold + out - t) / Math.max(0.01F, out)), 0.0F, 1.0F);
    }

    private static Vec3 side(Vec3 w) {
        Vec3 s = Math.abs(w.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : w.cross(UP);
        return s.normalize();
    }

    private static Vec3 norm(Vec3 v) {
        return v.lengthSqr() < 1.0E-5 ? UP : v.normalize();
    }

    private static void pen(CineFX.Brush b, Vec3 p, Vec3 q, float w0, float w1, int c, float a) {
        Vec3 s = q.subtract(p).cross(p.subtract(b.eye));
        if (a > 0.01F && s.lengthSqr() > 1.0E-9) {
            s = s.normalize();
            b.solid(p.subtract(s.scale(w0)), p.add(s.scale(w0)), q.add(s.scale(w1)), q.subtract(s.scale(w1)), c, a);
        }
    }

    /** a stroke that trails a bone exactly where it was drawn */
    private static void trail(LivingEntity e, int bone, float from, float to, float len, float w, int c, int core, boolean dark) {
        float start = e.tickCount;
        int life = Mth.ceil(to - from + len + 1.0F);
        Track k = TRACKS.computeIfAbsent(e, x -> new Track());
        CineFX.add(life, (b, t) -> {
            if (e.isRemoved() || k.n < 3) {
                return;
            }
            float head = Math.min(e.tickCount + b.partial, start + to - from);
            float tail = Math.max(start, e.tickCount + b.partial - len);
            if (tail >= head) {
                return;
            }
            int m = level() == 0 ? 8 : 16;
            Vec3 l = null;
            for (int i = 0; i <= m; i++) {
                float u = (float)i / m;
                Vec3 q = k.past(bone, Mth.lerp(u, tail, head));
                if (q == null) {
                    return;
                }
                if (l != null && l.distanceToSqr(q) > 1.0E-6 && l.distanceToSqr(q) < 9.0) {
                    float v = veil(q);
                    float w0 = w * (float)Math.sqrt(u - 1.0F / m + 0.001F);
                    float w1 = w * (float)Math.sqrt(u);
                    if (dark) {
                        b.ribbon(CineFX.SMOKE, l, q, w0 * 1.5F, w1 * 1.5F, c, u * 0.75F * v, u * 0.75F * v);
                    } else {
                        b.ribbon(CineFX.STREAK, l, q, w0 * 1.7F, w1 * 1.7F, c, u * 0.7F * v, u * 0.7F * v);
                    }
                    pen(b, l, q, w0 * 0.22F, w1 * 0.22F, core, u * 0.85F * v);
                }
                l = q;
            }
        });
    }

    /** open crescent of moving air; the only thing a missed blow leaves behind */
    private static void split(Vec3 at, Vec3 way, float size, int c) {
        Vec3 n = norm(way);
        Vec3 s = side(n);
        float tilt = CineFX.R.nextFloat() * 1.2F - 0.6F;
        Vec3 u = s.scale(Math.cos(tilt)).add(UP.scale(Math.sin(tilt)));
        CineFX.add(6, (b, t) -> {
            float a = (1.0F - t / 6.0F) * 0.5F * veil(at);
            Vec3 l = null;
            for (int i = 0; i <= 10; i++) {
                double an = (i / 10.0 - 0.5) * 2.0;
                Vec3 q = at.add(u.scale(an * size)).add(n.scale((1.0 - an * an) * size * 0.45 + t * 0.09));
                if (l != null) {
                    float w = 0.05F * size * (float)(1.0 - Math.abs(an));
                    pen(b, l, q, w, w, c, a);
                }
                l = q;
            }
        });
    }

    /** directional contact mark: no flash, no star; a pressed ring, cut lines along the blow, a little matter */
    private static void bite(Vec3 at, Vec3 way, float p, int c, int core) {
        Vec3 n = norm(way);
        Vec3 x = side(n);
        Vec3 y = x.cross(n);
        int seed = CineFX.R.nextInt(9999);
        int life = 5 + (int)(p * 2.0F);
        int m = Math.max(4, many(5.0 + 4.0 * p, at));
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / life);
            float a = (1.0F - t / life) * veil(at);
            b.disc(CineFX.RING, at.add(n.scale(0.1 * p * k)), n, p * (0.28F + 0.62F * k), seed, c, a * 0.75F);
            for (int i = 0; i < m; i++) {
                double an = i * Math.PI * 2.0 / m + IchigoFX.hash(seed + i) * 0.7;
                Vec3 d = norm(x.scale(Math.cos(an)).add(y.scale(Math.sin(an))).scale(0.75).add(n.scale(0.35 + IchigoFX.hash(seed + i * 3))));
                double r0 = p * (0.16 + 0.9 * k);
                double r1 = r0 + p * (0.22 + 0.5 * IchigoFX.hash(seed + i * 7)) * (1.0F - k);
                pen(b, at.add(d.scale(r0)), at.add(d.scale(r1)), 0.03F * p * a, 0.0F, i % 3 == 0 ? c : core, a);
            }
        });
    }

    private static void ring(Vec3 at, Vec3 n, float r0, float r1, int life, int c, float a) {
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / life);
            b.disc(CineFX.RING, at, n, Mth.lerp(k, r0, r1), 0.0F, c, a * (1.0F - t / life) * veil(at));
        });
    }

    private static void beam(Vec3 p, Vec3 q, float w, int life, int c, float grow, boolean dark) {
        CineFX.add(life, (b, t) -> {
            float a = (1.0F - t / life) * veil(p);
            Vec3 e = p.lerp(q, Mth.clamp((t + 1.0F) / Math.max(1.0F, grow), 0.0F, 1.0F));
            Vec3 s = p.lerp(q, 0.7 * IchigoFX.sat((t - grow) / (life - grow + 0.1F)));
            if (!dark) {
                b.ribbon(CineFX.STREAK, s, e, w * 2.4F, w * 1.2F, c, a * 0.5F, a * 0.5F);
            }
            pen(b, s, e, w * a, w * 0.3F * a, dark ? c : IchigoFX.mix(c, 0xFFFFFF, 0.65F), a);
        });
    }

    private static int soil(Vec3 at) {
        return CineFX.dust(CineFX.ground(at), at);
    }

    /** dust that leaves along the floor; spread 1 = all round, 0 = only along way */
    private static void dust(Vec3 at, Vec3 way, double spread, double n, float size, double push) {
        Vec3 g = CineFX.under(at);
        if (CineFX.ground(at) == null) {
            return;
        }
        int c = soil(at);
        double base = Math.atan2(way.z, way.x);
        for (int i = 0; i < many(n, at); i++) {
            double an = base + (CineFX.R.nextDouble() * 2.0 - 1.0) * Math.PI * spread;
            double s = push * (0.45 + 0.75 * CineFX.R.nextDouble());
            Vec3 d = new Vec3(Math.cos(an), 0.0, Math.sin(an));
            CineFX.puff(g.add(d.scale(0.3 * size)).add(0.0, 0.15, 0.0), d.scale(s).add(0.0, 0.015 + 0.03 * CineFX.R.nextDouble(), 0.0), 0.28F * size, 0.035F * size, 16 + CineFX.R.nextInt(14), c, 0.46F);
        }
    }

    private static void rocks(Vec3 at, Vec3 way, double n, float size, double push, double up, double spread) {
        BlockState g = CineFX.ground(at);
        if (g == null) {
            return;
        }
        Vec3 f = CineFX.under(at);
        for (int i = 0; i < many(n, at); i++) {
            // heavy pieces are bigger, slower and lower
            float w = CineFX.R.nextFloat();
            Vec3 d = way.scale(push * (1.25 - w)).add(CineFX.r() * spread * (1.2 - w), up * (1.3 - w), CineFX.r() * spread * (1.2 - w));
            CineFX.chunk(g, f.add(CineFX.r() * 0.6, 0.2, CineFX.r() * 0.6), d, size * (0.45F + 1.1F * w * w), 26 + CineFX.R.nextInt(16));
        }
    }

    /** painted on top of the ground for a while: works the same when world damage is switched off */
    private static void cracks(Vec3 at, float size, int life, int c, float ember) {
        if (CineFX.ground(at) == null) {
            return;
        }
        float s = size * (level() == 0 ? 0.7F : 1.0F);
        List<int[]> cells = new ArrayList<>();
        Vec3 flat = CineFX.under(at);
        float turn = CineFX.R.nextFloat() * 6.28F;
        int[] age = {0};
        CineFX.survey(cells, flat, s);
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / 4.5F);
            float out = Mth.clamp((life - t) / 18.0F, 0.0F, 1.0F);
            b.drape(CineFX.CRACK, cells, flat, s * k, turn, 0.02F, 0x100B08, 0.86F * out);
            if (ember > 0.0F && t < 14.0F) {
                b.drape(CineFX.EMBER, cells, flat, s * k, turn, 0.034F, c, ember * (1.0F - t / 14.0F));
            }
        }, () -> {
            int q = ++age[0];
            if (q == 3 || q == 9) {
                CineFX.survey(cells, flat, s);
            }
        });
    }

    private static void later(int ticks, Runnable r) {
        int[] n = {0};
        CineFX.add(ticks + 1, (b, t) -> {
        }, () -> {
            if (++n[0] == ticks) {
                r.run();
            }
        });
    }

    private static void arcs(Vec3 at, float size, int n, int life, int c0, int c1) {
        int seed = CineFX.R.nextInt(9999);
        int m = Math.max(1, Math.round(n * Math.max(0.35F, lod(at))));
        CineFX.add(life, (b, t) -> {
            int f = (int)(t / 1.5F);
            float a = (1.0F - t / life) * veil(at);
            for (int i = 0; i < m; i++) {
                int q = seed + i * 31 + f * 7;
                if (IchigoFX.hash(q) < 0.25F) {
                    continue;
                }
                Vec3 d = norm(new Vec3(IchigoFX.hash(q + 1) - 0.5, IchigoFX.hash(q + 2) - 0.5, IchigoFX.hash(q + 3) - 0.5));
                Vec3 l = at.add(d.scale(size * 0.25));
                for (int j = 1; j <= 5; j++) {
                    Vec3 z = at.add(d.scale(size * (0.25 + 0.17 * j))).add(new Vec3(IchigoFX.hash(q + j * 5) - 0.5, IchigoFX.hash(q + j * 5 + 1) - 0.5, IchigoFX.hash(q + j * 5 + 2) - 0.5).scale(size * 0.42));
                    pen(b, l, z, 0.05F * size * a, 0.04F * size * a, c1, a);
                    pen(b, l, z, 0.018F * size, 0.012F * size, c0, a);
                    l = z;
                }
            }
        });
    }

    /** the shadow of something big overhead: grows until it lands */
    private static void shadow(LivingEntity v, Vec3 spot, int life, float r) {
        CineFX.add(life, (b, t) -> {
            Vec3 at = v != null && !v.isRemoved() ? v.getPosition(b.partial) : spot;
            Vec3 g = CineFX.under(at).add(0.0, 0.035, 0.0);
            float k = IchigoFX.ease(t / life);
            float a = 0.42F * k * veil(g);
            for (int s = 0; s < 3; s++) {
                float q = r * k * (0.62F + 0.19F * s);
                for (int i = 0; i < 12; i++) {
                    double x = i * Math.PI / 6.0;
                    double y = (i + 1) * Math.PI / 6.0;
                    double z = (i + 0.5) * Math.PI / 6.0;
                    b.solid(g, g.add(Math.cos(x) * q, 0.0, Math.sin(x) * q), g.add(Math.cos(z) * q, 0.0, Math.sin(z) * q), g.add(Math.cos(y) * q, 0.0, Math.sin(y) * q), 0x05050A, a * 0.4F);
                }
            }
        });
    }

    private static void helix(LivingEntity e, float r, float tall, int life, int c, float speed) {
        CineFX.add(life, (b, t) -> {
            Vec3 at = e.getPosition(b.partial);
            float a = a01(t, 2.0F, life - 7.0F, 5.0F) * 0.75F * veil(at.add(0.0, 1.0, 0.0));
            for (int s = 0; s < 2; s++) {
                Vec3 l = null;
                for (int i = 0; i <= 22; i++) {
                    double u = i / 22.0;
                    double an = u * 8.0 + s * Math.PI - t * speed;
                    double q = r * (0.7 + 0.5 * u);
                    Vec3 p = at.add(Math.cos(an) * q, tall * u, Math.sin(an) * q);
                    if (l != null) {
                        float w = 0.05F * (float)Math.sin(Math.PI * u);
                        pen(b, l, p, w, w, c, a);
                    }
                    l = p;
                }
            }
        });
    }

    private static void mist(Vec3 at, double n, float size, int c, double push, double up) {
        for (int i = 0; i < many(n, at); i++) {
            Vec3 d = CineFX.ball();
            CineFX.puff(at.add(d.scale(0.2 * size)), new Vec3(d.x * push, up + Math.abs(d.y) * push * 0.5, d.z * push), 0.2F * size, 0.025F * size, 12 + CineFX.R.nextInt(9), c, 0.42F * veil(at));
        }
    }

    private static void sparks(Vec3 at, Vec3 way, double n, double spread, double speed, int c, int c2, float fall) {
        for (int i = 0; i < many(n, at); i++) {
            CineFX.spark(at, way.scale(speed * (0.5 + 0.7 * CineFX.R.nextDouble())).add(CineFX.ball().scale(spread)), 0.022F, 2.6F, 6 + CineFX.R.nextInt(6), i % 3 == 0 ? c2 : c, fall);
        }
    }

    /** ring of cloud high above; opens (from below r1) or closes again */
    private static void sky(Vec3 at, float r0, float r1, int life, int c, float spin) {
        int m = level() == 0 ? 10 : (level() == 1 ? 18 : 28);
        int seed = CineFX.R.nextInt(999);
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / life);
            float a = a01(t, 6.0F, life - 14.0F, 8.0F) * 0.5F;
            for (int i = 0; i < m; i++) {
                double an = i * Math.PI * 2.0 / m + t * spin;
                double r = Mth.lerp(k, r0, r1) * (0.86 + 0.34 * IchigoFX.hash(seed + i));
                int f = (seed + i) % 4;
                b.board(CineFX.SMOKE, at.add(Math.cos(an) * r, (IchigoFX.hash(seed + i * 3) - 0.5) * 1.1, Math.sin(an) * r), 1.5F + 1.2F * IchigoFX.hash(seed + i * 5), i, c, a, f % 2 * 0.5F, f / 2 * 0.5F, f % 2 * 0.5F + 0.5F, f / 2 * 0.5F + 0.5F);
            }
        });
    }

    /** a dragon made of the last ticks of a limb's own path: body = trail, head = tip */
    private static void dragon(LivingEntity e, int bone, float ticks, float size, int c, int core) {
        Track k = TRACKS.computeIfAbsent(e, x -> new Track());
        float s0 = e.tickCount;
        int life = Mth.ceil(ticks) + 5;
        CineFX.add(life, (b, t) -> {
            float clock = Math.min(e.tickCount + b.partial, s0 + ticks);
            float a = a01(t, 2.0F, ticks - 1.0F, 4.0F);
            Vec3 h = k.past(bone, clock);
            if (h == null || a <= 0.0F) {
                return;
            }
            Vec3 l = null;
            Vec3 back = null;
            for (int i = 0; i <= 18; i++) {
                float u = i / 18.0F;
                Vec3 p = k.past(bone, clock - u * 6.5F);
                if (p == null) {
                    break;
                }
                Vec3 bob = UP.scale(0.09 * size * Math.sin(u * 9.0 - t * 0.9) * u);
                p = p.add(bob);
                if (i == 3) {
                    back = p;
                }
                if (l != null && l.distanceToSqr(p) < 6.0) {
                    float w = size * 0.2F * (float)Math.pow(1.0F - u, 0.7);
                    float v = a * veil(p);
                    b.ribbon(CineFX.STREAK, l, p, w * 1.5F, w * 1.4F, c, v * 0.7F, v * 0.6F);
                    pen(b, l, p, w * 0.5F, w * 0.45F, c, v * 0.8F);
                    pen(b, l, p, w * 0.14F, w * 0.12F, core, v);
                    if (i % 2 == 0) {
                        Vec3 fin = p.add(UP.scale(w * 1.5)).add(p.subtract(l).scale(0.4));
                        pen(b, p, fin, w * 0.3F, 0.0F, c, v);
                    }
                }
                l = p;
            }
            if (back != null) {
                Vec3 f = norm(h.subtract(back));
                Vec3 s = side(f);
                Vec3 up = s.cross(f).normalize();
                float z = size * 0.36F;
                float v = a * veil(h);
                Vec3 nose = h.add(f.scale(z * 1.7));
                // skull, two jaws, horns, whiskers
                b.solid(h.add(s.scale(z * 0.55)), h.add(up.scale(z * 0.55)), h.subtract(s.scale(z * 0.55)), h.subtract(up.scale(z * 0.35)), c, v * 0.8F);
                for (int q = -1; q <= 1; q += 2) {
                    Vec3 cheek = h.add(s.scale(q * z * 0.5));
                    pen(b, cheek, nose.add(up.scale(z * 0.28)), z * 0.22F, z * 0.05F, c, v);
                    pen(b, cheek.subtract(up.scale(z * 0.3)), nose.subtract(up.scale(z * 0.45)), z * 0.15F, z * 0.03F, c, v);
                    pen(b, cheek.add(up.scale(z * 0.4)), cheek.add(up.scale(z * 1.2)).subtract(f.scale(z * 1.5)), z * 0.13F, 0.0F, core, v);
                    pen(b, nose.add(s.scale(q * z * 0.12)), nose.add(s.scale(q * z * 0.95)).subtract(f.scale(z * (1.2 + 0.3 * Math.sin(t)))), z * 0.05F, 0.0F, core, v);
                    b.board(CineFX.GLOW, cheek.add(up.scale(z * 0.28)).add(f.scale(z * 0.4)), z * 0.22F, 0.0F, core, v);
                }
            }
        });
    }

    /** one staff of light travelling its own way; it only shows a path, the hit is reported by the server */
    private static void rod(Vec3 from, Vec3 to, float len, float w, int go, int c) {
        Vec3 d = norm(to.subtract(from));
        CineFX.add(go + 4, (b, t) -> {
            float k = Mth.clamp(t / go, 0.0F, 1.0F);
            k = k * k;
            float a = a01(t, 1.5F, go - 1.0F, 3.5F);
            Vec3 h = from.lerp(to, k);
            Vec3 z = h.subtract(d.scale(len));
            float v = a * veil(h);
            pen(b, z, h, w, w, 0x8E1F22, v);
            pen(b, z, h, w * 0.4F, w * 0.4F, IchigoFX.mix(c, 0xFFFFFF, 0.4F), v * 0.9F);
            for (int i = 0; i < 2; i++) {
                Vec3 q = i == 0 ? h : z;
                pen(b, q, q.add(d.scale(i == 0 ? -len * 0.16 : len * 0.16)), w * 1.35F, w * 1.35F, c, v);
            }
            b.ribbon(CineFX.STREAK, z.subtract(d.scale(len * 1.4 * k)), z, 0.0F, w * 1.6F, c, 0.0F, v * 0.55F);
        });
    }

    private static void halo(LivingEntity e, int life, int c) {
        CineFX.add(life, (b, t) -> {
            float a = a01(t, 5.0F, life - 13.0F, 8.0F);
            float open = 1.0F + 0.9F * IchigoFX.sat((t - life + 14.0F) / 10.0F) * (1.0F - IchigoFX.sat((t - life + 5.0F) / 5.0F));
            Vec3 f = Vec3.directionFromRotation(0.0F, e.getViewYRot(b.partial));
            Vec3 at = e.getPosition(b.partial).add(0.0, 1.62, 0.0).subtract(f.scale(0.55));
            Vec3 s = side(f);
            float v = a * veil(at);
            for (int r = 0; r < 3; r++) {
                double tilt = 0.35 * Math.sin(t * 0.11 + r * 2.1);
                Vec3 x = norm(s.add(f.scale(tilt)));
                Vec3 y = norm(UP.add(f.scale(0.4 * Math.cos(t * 0.09 + r * 1.7))));
                double q = (0.56 + 0.17 * r) * open;
                int m = r == 2 ? 19 : 24;
                Vec3 l = null;
                for (int i = 0; i <= m; i++) {
                    double an = i * Math.PI * 2.0 / m + (r % 2 == 0 ? t : -t) * 0.07;
                    Vec3 p = at.add(x.scale(Math.cos(an) * q)).add(y.scale(Math.sin(an) * q));
                    if (r == 2) {
                        Vec3 o = p.subtract(at).normalize();
                        pen(b, p, p.add(o.scale(0.16 * open)), 0.02F, 0.004F, c, v);
                    } else if (l != null && (open < 1.15F || i % 3 != 0)) {
                        pen(b, l, p, 0.018F, 0.018F, r == 0 ? IchigoFX.mix(c, 0xFFFFFF, 0.5F) : c, v);
                    }
                    l = p;
                }
            }
        });
    }

    // ------------------------------------------------------------- preparation and movement

    /** a ring that closes on a hand and stays with it */
    private static void squeeze(LivingEntity e, int k, int c, int life) {
        CineFX.add(life, (b, t) -> {
            Vec3 g = bone(e, k, e.position().add(0, 1.1, 0));
            float x = Mth.clamp(t / life, 0, 1);
            b.board(CineFX.RING, g, .52F * (1 - x) + .1F, t * .3F, c, (.35F + .5F * x) * veil(g));
            b.board(CineFX.GLOW, g, .1F + .12F * x, 0, c, .7F * x * veil(g));
        });
    }

    /** Jet Gatling: arms too fast to follow, seen as thin after-images that start at the shoulders and stop at the fist line */
    private static void lanes(Strike.S s, int t) {
        for (int n = 0; n < 2; n++) {
            double side = ((t + n) % 2 == 0 ? 1 : -1) * .34;
            Vec3 a = s.p(.25, 1.28, side);
            Vec3 z = s.p(1.75 + .25 * CineFX.R.nextDouble(), .85 + .85 * CineFX.R.nextDouble(), side * .4 + CineFX.r() * .42);
            Vec3 d = norm(z.subtract(a));
            CineFX.add(3, (b, q) -> {
                float x = Mth.clamp(1 - q / 3.0F, 0, 1);
                Vec3 tail = a.lerp(z, Mth.clamp(q / 3.0F, 0, 1) * .7);
                float v = x * veil(a);
                b.ribbon(CineFX.STREAK, tail, z, .05F, .19F, 0xE99A8C, .15F * v, .8F * v);
                b.ribbon(CineFX.STREAK, tail, z, .02F, .07F, WHITE, .1F * v, .7F * v);
                b.disc(CineFX.RING, z.add(d.scale(.05)), d, .13F + .05F * q, 0, 0xF6C8BC, .7F * v);
            });
        }
    }

    private static Vec3 bone(LivingEntity e, int k, Vec3 def) {
        if (Luffy.is(Client.form(e.getId())) && k < 4) {
            LuffyFX.Track t = LuffyFX.track(e);
            return t.fresh() && t.at(k) != null ? t.at(k) : def;
        }
        Track t = TRACKS.get(e);
        return t != null && t.fresh() && t.at(k) != null ? t.at(k) : def;
    }

    static void at(Strike.S s, int t) {
        if (t < 0 || CineFX.capturing()) {
            return;
        }
        LivingEntity e = s.e;
        LivingEntity v = s.prey(20.0);
        Vec3 mid = v == null ? s.p(2.5, 1.0, 0.0) : v.position().add(0.0, v.getBbHeight() * 0.55, 0.0);
        Vec3 d = Kata.flat(mid.subtract(s.at));
        if (d.lengthSqr() > 0.04) {
            s.way = d.normalize();
            s.side = new Vec3(-s.way.z, 0.0, s.way.x);
        }
        if (Luffy.is(s.f)) {
            LuffyFX.Track k = LuffyFX.track(e);
            k.prey = t <= Finale.end(s.f) && v != null ? v.getId() : -1;
            k.aim = t <= Finale.end(s.f) + 3 ? mid : null;
            k.range = 9.0;
            luffy(s, v, mid, t);
        } else {
            mori(s, v, mid, t);
        }
    }

    private static void mori(Strike.S s, LivingEntity v, Vec3 mid, int t) {
        LivingEntity e = s.e;
        int c = HUE[s.f - 98];
        Vec3 foot = s.p(0.0, 0.05, 0.0);
        switch (s.f) {
            case 98 -> {
                if (t == 2) {
                    trail(e, RF, 2, 7, 5, .13F, c, WHITE, false);
                    dust(foot, s.way.scale(-1.0), .35, 5, .8F, .07);
                }
                if (t == 7) trail(e, LF, 7, 12, 5, .15F, c, WHITE, false);
                if (t == 13) dragon(e, RF, 7, 1.25F, c, 0xDDF3FF);
                if (t == 16) dust(foot, s.way, 1, 6, .9F, .1);
            }
            case 99 -> {
                // red pressure gathers in the palms, then every short strike drags it along
                if (t == 2) {
                    squeeze(e, RH, c, 5);
                    squeeze(e, LH, c, 5);
                }
                if (t == 5) trail(e, RH, 5, 8, 3, .09F, c, WHITE, false);
                if (t == 10) trail(e, RH, 10, 13, 3, .09F, c, WHITE, false);
                if (t == 14) trail(e, LF, 14, 16, 3, .07F, c, WHITE, false);
                if (t == 17) trail(e, RF, 17, 20, 4, .1F, c, WHITE, false);
                if (t == 24) trail(e, LF, 24, 28, 5, .15F, c, WHITE, false);
                if (t == 33) mist(bone(e, HEAD, s.eye()).add(s.way.scale(.35)), 3, .7F, 0xE8E8EA, .015, .004);
            }
            case 100 -> {
                if (t == 1) trail(e, TIP, 1, 6, 4, .06F, c, WHITE, false);
                if (t == 6) {
                    trail(e, TIP, 6, 11, 5, .14F, c, WHITE, false);
                    dust(foot, s.way, .3, 6, .8F, .1);
                }
                if (t == 12) {
                    Vec3 g = CineFX.under(bone(e, TIP, s.p(.8, 0, 0)));
                    dust(g, UP, 1, 6, .7F, .08);
                    ring(g.add(0, .06, 0), UP, .2F, 1.3F, 8, c, .5F);
                }
                if (t == 13) trail(e, TAIL, 13, 20, 5, .07F, c, WHITE, false);
                if (t == 29) dust(foot, UP, 1, 7, .9F, .08);
            }
            case 101 -> {
                if (t == 3) dust(foot, s.way.scale(-1.0), .3, 6, .9F, .09);
                if (t == 12) trail(e, TIP, 12, 17, 5, .12F, c, WHITE, false);
                if (t == 18) {
                    // embroidery wakes from the hem to the collar
                    CineFX.add(11, (b, x) -> {
                        Vec3 p = e.getPosition(b.partial);
                        Vec3 l = null;
                        for (int i = 0; i <= 20; i++) {
                            float u = i / 20.0F;
                            double an = u * 7.5 + 1.0 + Math.toRadians(e.yBodyRot);
                            Vec3 q = p.add(Math.cos(an) * .38, .45 + 1.05 * u, Math.sin(an) * .38);
                            float lit = Mth.clamp(1.0F - Math.abs(x / 8.0F - u) * 3.2F, 0.0F, 1.0F);
                            if (l != null) pen(b, l, q, .03F * lit, .03F * lit, IchigoFX.mix(c, 0xFFFFFF, .3F), lit * veil(q));
                            l = q;
                        }
                    });
                }
                if (t == 22) dragon(e, TIP, 7, 1.15F, c, 0xD8FFE6);
            }
            case 102 -> {
                if (t == 1) {
                    // the road that is really run, one stroke, slowly closing into a single line
                    List<Vec3> road = new ArrayList<>();
                    CineFX.add(30, (b, x) -> {
                        float a = a01(x, 1, 21, 7) * .8F;
                        for (int i = 1; i < road.size(); i++) {
                            float in = IchigoFX.sat((x - 19.0F) / 5.0F);
                            Vec3 z = road.get(road.size() - 1);
                            Vec3 p = road.get(i - 1).lerp(z.add(s.way.scale(i * .1)), in);
                            Vec3 q = road.get(i).lerp(z.add(s.way.scale(i * .1 + .1)), in);
                            pen(b, p, q, .035F, .035F, c, a * veil(p));
                            b.ribbon(CineFX.STREAK, p, q, .1F, .1F, c, a * .5F, a * .5F);
                        }
                    }, () -> {
                        if (road.size() < 21) road.add(e.position().add(0, .55, 0));
                    });
                }
                if (t >= 1 && t < 19 && t % 2 == 1) {
                    // the thrusters fire in turn
                    int f = t / 2 % 2 == 0 ? RF : LF;
                    Vec3 p = bone(e, f, foot);
                    for (int i = 0; i < many(3, p); i++) CineFX.flame(p, s.way.scale(-.1).add(CineFX.ball().scale(.05)), .13F, -.008F, 6, 0xD8FFFB, c, .7F);
                }
                if ((t == 3 || t == 7 || t == 12 || t == 17) && level() > 0) CineFX.ghost(e, null, 7, c, .34F);
                if (t == 3) trail(e, RF, 3, 5, 3, .08F, c, WHITE, false);
                if (t == 6) trail(e, LF, 6, 9, 4, .1F, c, WHITE, false);
                if (t == 11) trail(e, RF, 11, 14, 4, .1F, c, WHITE, false);
                if (t == 16) trail(e, RF, 16, 21, 5, .13F, c, WHITE, false);
            }
            case 103 -> {
                if (t == 6) dust(foot, UP, 1, 5, 1.0F, .06);
                if (t == 17 || t == 21) {
                    dust(foot, UP, 1, 7, 1.1F, .07);
                    ring(foot.add(0, .05, 0), UP, 1.6F, .7F, 7, c, .35F);
                }
                if (t == 26) trail(e, TIP, 26, 32, 5, .34F, 0x6E5540, 0xE9D9C4, false);
                if (t == 40) dust(foot, UP, 1, 5, .9F, .05);
            }
            case 104 -> {
                if (t == 4) dust(foot, s.side, .2, 2, .5F, .03);
            }
            case 105 -> {
                if (t == 1) {
                    int j = 0x5FCFA4;
                    CineFX.add(9, (b, x) -> {
                        Vec3 p = bone(e, LH, s.p(.7, 1.3, -.2));
                        Vec3 z = v == null ? mid : v.getPosition(b.partial).add(0, v.getBbHeight() * .55, 0);
                        float a = a01(x, 2, 4, 3) * veil(p);
                        for (int i = 0; i < 5; i++) {
                            Vec3 l = null;
                            for (int q = 0; q <= 9; q++) {
                                double u = q / 9.0;
                                double an = i * 1.257 + u * 3.2 - x * .55;
                                double r = .75 * u * (1.0 - x * .05);
                                Vec3 w = p.lerp(z, u * .75).add(s.side.scale(Math.cos(an) * r)).add(0, Math.sin(an) * r, 0);
                                if (l != null) pen(b, l, w, .02F, .02F, i % 2 == 0 ? j : WHITE, a * (float)(1.0 - u * .7));
                                l = w;
                            }
                        }
                        b.disc(CineFX.RING, p, s.way, .32F - .02F * x, x * .3F, j, a * .8F);
                    });
                }
                if (t >= 2 && t <= 7 && CineFX.ground(mid) != null) {
                    Vec3 g = CineFX.under(mid);
                    for (int i = 0; i < many(2, g); i++) CineFX.puff(g.add(CineFX.r() * .8, .1, CineFX.r() * .8), s.at.add(0, 1.2, 0).subtract(g).scale(.07), .18F, .01F, 10, soil(mid), .35F);
                }
                if (t == 15) trail(e, TIP, 15, 22, 6, .12F, 0x4FB6D6, WHITE, false);
                if (t == 21) dust(foot, UP, 1, 8, .9F, .1);
                if (t == 24) trail(e, LF, 24, 30, 6, .16F, 0x4FB6D6, WHITE, false);
            }
            case 106 -> {
                if (t == 1) halo(e, 47, c);
                if (t == 2) trail(e, TIP, 2, 7, 4, .06F, c, WHITE, false);
                if (t == 2) for (int i = 0; i < 4; i++) {
                    Vec3 o = s.side.scale(i % 2 == 0 ? 3.0 : -3.0).add(0, i < 2 ? 2.7 : -.1, 0).subtract(s.way.scale(1.0));
                    rod(mid.add(o), mid.subtract(o.scale(.22)), 1.5F, .05F, 5, c);
                }
                if (t == 9) for (int i = 0; i < 4; i++) {
                    int q = i;
                    later(1 + i, () -> rod(mid.add((q - 1.5) * .34 * s.side.x, 6.2, (q - 1.5) * .34 * s.side.z), mid.add((q - 1.5) * .34 * s.side.x, -mid.y + s.at.y + .2, (q - 1.5) * .34 * s.side.z), 1.9F, .06F, 5, c));
                }
                if (t == 16) for (int i = 0; i < 4; i++) {
                    int q = i;
                    later(1 + (i + 1) / 2, () -> {
                        Vec3 o = s.side.scale(q % 2 == 0 ? 4.2 : -4.2).add(0, -.5 + q * .34, 0);
                        rod(mid.add(o), mid.subtract(o.scale(.35)), 1.7F, .05F, 5, c);
                    });
                }
                if (t == 21) CineFX.add(10, (b, x) -> {
                    // six staffs close in like the hands of a clock
                    Vec3 z = v == null ? mid : v.getPosition(b.partial).add(0, v.getBbHeight() * .55, 0);
                    float a = a01(x, 2, 4, 4);
                    double r = 2.5 - 2.0 * IchigoFX.ease(x / 7.0F);
                    for (int i = 0; i < 6; i++) {
                        double an = i * Math.PI / 3.0 + x * .32;
                        Vec3 o = s.side.scale(Math.cos(an) * r).add(s.way.scale(Math.sin(an) * r));
                        Vec3 q = z.add(o);
                        Vec3 w = norm(new Vec3(-o.z, 0, o.x)).scale(.55).add(0, .45, 0);
                        pen(b, q.subtract(w), q.add(w), .05F, .05F, 0x8E1F22, a * veil(q));
                        pen(b, q.subtract(w), q.add(w), .02F, .02F, c, a * veil(q));
                    }
                });
                if (t == 33) trail(e, TIP, 33, 38, 5, .13F, c, WHITE, false);
            }
            case 107 -> {
                if (t == 1) CineFX.add(36, (b, x) -> {
                    Vec3 h = bone(e, HEAD, s.eye().add(0, .3, 0));
                    if (!s.own) b.board(CineFX.GLOW, h, .16F + .03F * Mth.sin(x * .4F), 0, 0xE1303A, a01(x, 4, 24, 8) * .7F);
                });
                if (t == 4) trail(e, RF, 4, 8, 5, .13F, BLOOD, WHITE, false);
                if (t == 10 || t == 13) {
                    mist(CineFX.R.nextBoolean() ? foot : foot.add(0, -.1, 0), 6, 1.4F, 0xF2F3F6, .03, .0);
                    ring(foot, UP, .3F, 1.1F, 8, WHITE, .45F);
                }
                if (t == 9) sky(new Vec3(mid.x, s.at.y + 10.5, mid.z), 9.0F, 4.6F, 30, 0xDFE3EA, .035F);
                if (t == 14) trail(e, TIP, 14, 18, 4, .11F, 0x20161A, WHITE, false);
                if (t == 22) trail(e, TIP, 22, 28, 7, .17F, BLOOD, WHITE, false);
                if (t == 30) CineFX.add(8, (b, x) -> {
                    Vec3 p = bone(e, RF, s.p(.6, .4, .1));
                    float a = a01(x, 2, 4, 2) * veil(p);
                    for (int i = 0; i < 6; i++) {
                        double an = i * 1.047 + x * .5;
                        double r = 1.5 * (1.0 - x / 8.5);
                        Vec3 q = p.add(s.side.scale(Math.cos(an) * r)).add(0, Math.sin(an) * r, 0);
                        Vec3 w = p.add(s.side.scale(Math.cos(an + .7) * r * .55)).add(0, Math.sin(an + .7) * r * .55, 0);
                        pen(b, q, w, .0F, .03F, i % 3 == 0 ? BLOOD : (i % 3 == 1 ? WHITE : INK), a);
                    }
                });
                if (t == 34) trail(e, RF, 34, 40, 6, .17F, BLOOD, WHITE, false);
                if (t == 47) dust(foot, UP, 1, 6, .8F, .06);
            }
            default -> {
            }
        }
    }

    private static void luffy(Strike.S s, LivingEntity v, Vec3 mid, int t) {
        LivingEntity e = s.e;
        Vec3 foot = s.p(0.0, 0.05, 0.0);
        LuffyFX.Tone c = LuffyFX.tone(s.f);
        switch (s.f) {
            case 50 -> {
                if (t == 3) {
                    dust(foot, UP, 1, 8, .9F, .1);
                    helix(e, .75F, 2.3F, 27, 0xEAF6F6, .55F);
                }
            }
            case 51 -> {
                if (t == 2) dust(foot, s.way, 1, 5, .9F, .04);
                if (t >= 10 && t <= 20 && t % 3 == 1) for (int i = 0; i < 2; i++) arcs(bone(e, i, s.p(-2.0, 1.2, i == 0 ? .7 : -.7)), .42F, 2, 4, INK, BLOOD);
                if (t == 19) CineFX.add(6, (b, x) -> {
                    // two walls of air close on the target
                    float k = x / 4.0F;
                    float a = a01(x, 1, 3, 2) * .55F * veil(mid);
                    for (int q = -1; q <= 1; q += 2) for (int i = 0; i < 4; i++) {
                        Vec3 l = null;
                        for (int j = 0; j <= 8; j++) {
                            double u = (j / 8.0 - .5) * 2.0;
                            Vec3 p = mid.add(s.side.scale(q * (2.6 - 2.1 * Math.min(1.0F, k) + i * .28 - u * u * .4))).add(0, u * 1.25, 0).subtract(s.way.scale(.6 - i * .15));
                            if (l != null) pen(b, l, p, .05F, .05F, i == 0 ? WHITE : 0xCBD2DA, a * (1 - i * .2F));
                            l = p;
                        }
                    }
                });
            }
            case 52 -> {
                if (t == 1) LuffyFX.steam(s.p(0, .9, 0), many(9, foot), .4F, c);
                if (t == 3) dust(foot, s.way.scale(-1), .3, 7, .9F, .13);
                if (t > 4 && t < 28 && t % 4 == 0) LuffyFX.steam(s.p(-.2, 1.2, 0), 2, .3F, c);
                if (t >= 3 && t <= 23) lanes(s, t);
                if (t == 34) LuffyFX.steam(s.p(0, 1.1, 0), many(6, foot), .45F, c);
            }
            case 53 -> {
                if (t >= 3 && t <= 14) {
                    // the breath can be followed: thumb, shoulder, chest, hip, foot
                    float k = (t - 3) / 11.0F;
                    Vec3 a = k < .4F ? bone(e, 0, s.p(.3, 1.5, .1)).lerp(s.p(0, 1.35, .3), k / .4) : (k < .7F ? s.p(0, 1.35 - (k - .4) * 1.4, .15) : s.p(0, .9, .15).lerp(bone(e, 2, s.p(-.3, .4, .2)), (k - .7) / .3));
                    ring(a, k < .4F ? s.side : UP, .18F, .42F + .3F * k, 5, 0xF3E9DA, .5F);
                }
                if (t == 15) shadow(v, mid, 12, 2.6F);
                if (t == 22) split(mid.add(0, 3.2, 0), UP.scale(-1), 1.8F, WHITE);
                if (t == 36) LuffyFX.steam(bone(e, 2, foot), many(8, foot), .5F, c);
            }
            case 54 -> {
                int n = Finale.index(54, t + 4);
                if (n >= 0) {
                    int h = n % 2 == 0 || n == 3 ? 0 : 1;
                    CineFX.add(6, (b, x) -> {
                        // shadows leave the body and run down to the fist
                        Vec3 to = bone(e, h, s.p(.4, 1.3, h == 0 ? .7 : -.7));
                        float a = a01(x, 1, 3, 2) * .8F;
                        for (int i = 0; i < 5; i++) {
                            Vec3 from = e.getPosition(b.partial).add(Math.cos(i * 1.3) * .7, .2 + i * .42, Math.sin(i * 1.3) * .7);
                            Vec3 p = from.lerp(to, IchigoFX.sat(x / 5.0F - i * .05F));
                            b.ribbon(CineFX.SMOKE, p.lerp(from, .55), p, .02F, .2F, i % 2 == 0 ? 0x131C3A : 0x07080F, 0.0F, a * veil(p));
                        }
                    });
                }
                if (t >= 37 && t < 46 && t % 2 == 0) mist(s.p(0, .8 + (t - 37) * .08, 0), 2, 1.2F, 0x141A30, .01, .06);
            }
            case 55 -> {
                if (t == 4 || t == 9) {
                    ring(foot, UP, .3F, 1.7F, 9, WHITE, .7F);
                    if (t == 4) dust(foot, UP, 1, 10, 1.2F, .16);
                }
                if (t == 15 || t == 20 || t == 25) {
                    // three clicks of the piston
                    Vec3 p = bone(e, 0, s.p(-.4, 1.5, .8));
                    ring(p, s.way, 1.25F, .35F, 5, 0xF0C7C2, .7F);
                    arcs(p, .55F, 3, 6, INK, BLOOD);
                }
                if (t >= 14 && t < 31 && t % 2 == 0) LuffyFX.steam(s.p(-.3, 1.6, t % 4 == 0 ? .5 : -.5), 2, .34F, c);
                if (t == 34) ring(s.p(-.4, 1.2, 0), s.way, .5F, 2.0F, 9, WHITE, .4F);
            }
            case 56 -> {
                if (t == 3) ring(s.p(.2, 1.1, 0), UP, 1.6F, .8F, 7, 0xF6E3D0, .45F);
                if (t >= 13 && t <= 23 && t % 3 == 1) ring(s.p(.5, 1.05, 0), s.way, .9F + (t - 10) * .045F, .3F, 6, 0xF1D3B8, .55F);
            }
            case 57 -> {
                if (t >= 3 && t <= 32) {
                    // corners of the arm: only where the limb really bends
                    LuffyFX.Track k = LuffyFX.track(e);
                    if (k.fresh() && k.knee[0] != null && k.at(0) != null && t % 2 == 0) {
                        arcs(k.knee[0], .34F, 2, 4, INK, BLOOD);
                        ring(k.knee[0], norm(k.at(0).subtract(k.knee[0])), .1F, .42F, 4, 0xE2575F, .5F);
                    }
                }
                if (t == 28) CineFX.add(8, (b, x) -> {
                    LuffyFX.Track k = LuffyFX.track(e);
                    Vec3 h = k.at(0);
                    if (!k.fresh() || h == null || k.knee[0] == null) return;
                    Vec3 f = norm(h.subtract(k.knee[0]));
                    Vec3 r = side(f);
                    Vec3 u = r.cross(f);
                    float a = a01(x, 2, 3, 3) * .75F * veil(h);
                    // the hood opens for a moment
                    Vec3 l = null;
                    for (int i = 0; i <= 14; i++) {
                        double an = i / 14.0 * Math.PI * 2.0;
                        double w = .85 * Math.sin(an) * (1.0 + .35 * Math.cos(an));
                        Vec3 p = h.subtract(f.scale(.45)).add(r.scale(w)).add(u.scale(-Math.cos(an) * 1.0 + .1));
                        if (l != null) {
                            pen(b, l, p, .07F, .07F, INK, a);
                            pen(b, l, p, .025F, .025F, BLOOD, a);
                        }
                        l = p;
                    }
                });
            }
            case 58 -> {
                if (t == 7) {
                    Vec3 g = CineFX.under(foot);
                    CineFX.add(12, (b, x) -> {
                        // the floor is rubber for a moment: rings that roll, no glow
                        for (int i = 0; i < 3; i++) {
                            float r = (x - i * 1.8F) * .55F;
                            if (r > 0) b.disc(CineFX.RING, g.add(0, .07 + .12 * Math.max(0, Math.sin(x * .9 - i)), 0), UP, r, 0, i == 1 ? 0xBFE4F2 : WHITE, (1 - x / 12) * .7F);
                        }
                    });
                }
                if (t == 9) mist(foot, 7, 1.3F, 0xFFFFFF, .05, .01);
                if (t == 16) for (int i = 0; i < 2; i++) mist(bone(e, i, s.p(0, 1.4, i == 0 ? 2 : -2)), 3, 1.1F, 0xFFFFFF, .03, 0);
                if (t >= 30 && t < 38 && t % 2 == 0) mist(s.p(0, .8, 0), 2, .9F, 0xFFFFFF, .03, 0);
            }
            case 59 -> {
                if (t == 2) dust(foot, UP, 1, 14, 1.8F, .12);
                if (t == 12) sky(new Vec3(s.at.x, s.at.y + 15.5, s.at.z), 2.0F, 9.5F, 42, 0xE8EBF1, .012F);
                if (t == 16) shadow(v, mid, 21, 5.2F);
                if (t >= 22 && t < 36 && t % 3 == 0) {
                    Vec3 p = bone(e, 0, s.p(.5, 9, .6));
                    arcs(p, 1.5F + (t - 22) * .06F, 4, 6, INK, BLOOD);
                }
                if (t == 31) ring(bone(e, 0, s.p(.5, 9, .6)), UP, 1.0F, 3.4F, 9, WHITE, .4F);
                if (t == 50) sky(new Vec3(s.at.x, s.at.y + 15.5, s.at.z), 9.0F, 2.0F, 30, 0xE8EBF1, -.012F);
            }
            default -> {
            }
        }
    }

    /** ordinary Jin Mori contacts: the same dry, directional language in the colour of the form */
    static void touch(Vec3 at, Vec3 way, int power, int form) {
        int c = HUE[Mth.clamp(form - 98, 0, 9)];
        Vec3 w = norm(way);
        float p = power >= 3 ? 1.05F : (power == 2 ? 0.72F : 0.5F);
        bite(at, w, p, c, WHITE);
        sparks(at, w, power >= 3 ? 9 : 4, .13, .2, c, WHITE, .02F);
        if (power >= 3) {
            ring(at.add(w.scale(.3)), w, .3F, 1.5F, 7, WHITE, .5F);
            dust(at, w, .4, 6, .9F, .14);
        }
    }

    static int hue(int form) {
        return HUE[Mth.clamp(form - 98, 0, 9)];
    }

    // ------------------------------------------------------------- what the server confirmed

    static void beat(Kata.Beat m, boolean last) {
        LivingEntity a = MC.level.getEntity(m.actor()) instanceof LivingEntity x ? x : null;
        LivingEntity v = MC.level.getEntity(m.victim()) instanceof LivingEntity x ? x : null;
        Vec3 at = m.at();
        Vec3 w = norm(m.dir());
        if (a == null || at.distanceToSqr(MC.player.position()) > 72.0 * 72.0) {
            return;
        }
        boolean near = MC.player.distanceToSqr(at) < 100.0;
        switch (m.kind()) {
            case Kata.MISS -> split(at.subtract(w.scale(0.4)), w, last ? 1.3F : 0.8F, 0xDFE6EC);
            case Kata.BLOCK -> {
                ring(at, w, .2F, last ? 1.1F : .7F, 6, 0xDDE3EA, .7F);
                sparks(at, w.scale(-1), last ? 10 : 6, .16, .12, 0xE8EDF2, 0x9FB0C0, .03F);
            }
            case Kata.GROUND -> ground(m.form(), at, w, v, near);
            case Kata.WALL -> wall(m.form(), at, w);
            case Kata.FLOOR -> floor(m.form(), at, w, near);
            default -> {
                Vec3 h = v == null ? at : at.add(v.getBoundingBox().getCenter().subtract(at).scale(.1));
                if (m.form() >= 98) {
                    mori(m.form(), m.beat(), a, v, h, w);
                } else {
                    luffy(m.form(), m.beat(), a, v, h, w);
                }
                if (last && near) {
                    Cinema.quake(.3F, 5);
                }
            }
        }
    }

    private static void mori(int f, int i, LivingEntity a, LivingEntity v, Vec3 at, Vec3 w) {
        int c = HUE[f - 98];
        Vec3 s = new Vec3(-w.z, 0, w.x);
        switch (f) {
            case 98 -> {
                if (i < 2) bite(at, s.scale(i == 0 ? -1 : 1), .75F, c, WHITE);
                else {
                    Vec3 o = norm(s.scale(-1).add(0, .45, 0).add(w.scale(.4)));
                    bite(at, o, 1.25F, c, WHITE);
                    for (int j = -1; j <= 1; j++) beam(at, at.add(o.scale(3.2 - Math.abs(j))).add(0, j * .5, 0), .07F, 8, c, 2, false);
                    sparks(at, o, 14, .16, .3, c, WHITE, .012F);
                }
            }
            case 99 -> {
                if (i == 0 && v != null) {
                    // pressure points answer one after another: neck, shoulders, hips, knees
                    CineFX.add(20, (b, t) -> {
                        Vec3 p = v.getPosition(b.partial);
                        double hh = v.getBbHeight();
                        double ww = v.getBbWidth() * .5;
                        double[][] q = {{0, .86, 0}, {.8, .74, 3}, {-.8, .74, 4}, {.5, .45, 8}, {-.5, .45, 9}, {.45, .22, 12}, {-.45, .22, 13}};
                        for (double[] z : q) {
                            float x = t - (float)z[2];
                            if (x >= 0 && x < 6) {
                                Vec3 g = p.add(s.scale(z[0] * ww)).add(0, z[1] * hh, 0).subtract(w.scale(ww * .9));
                                b.disc(CineFX.RING, g, w, .07F + .05F * x, 0, c, (1 - x / 6) * veil(g));
                                b.board(CineFX.GLOW, g, .1F, 0, c, (1 - x / 6) * .8F * veil(g));
                            }
                        }
                    });
                } else if (i < 4) {
                    bite(at, i == 2 ? UP : w, i == 1 ? .8F : 1.05F, c, WHITE);
                } else {
                    bite(at, UP.scale(-1), 1.5F, c, WHITE);
                    ring(at.subtract(0, .5, 0), UP, 1.7F, .45F, 6, c, .8F);
                    beam(at.add(0, 1.6, 0), at.subtract(0, .8, 0), .13F, 7, c, 1, false);
                }
            }
            case 100 -> {
                if (i == 0) bite(at, UP, .85F, c, WHITE);
                else {
                    bite(at, w, 1.25F, c, WHITE);
                    Vec3 from = bone(a, RH, a.position().add(0, 1.2, 0));
                    int n = level() == 0 ? 3 : 6;
                    CineFX.add(12, (b, t) -> {
                        // a tunnel of pushed air at the tip
                        for (int j = 0; j < n; j++) {
                            float x = t - j * .7F;
                            if (x > 0 && x < 7) {
                                Vec3 p = at.add(w.scale(j * .75 + x * .12));
                                b.disc(CineFX.RING, p, w, (.34F + .1F * j) * (1 + x * .09F), 0, j % 2 == 0 ? WHITE : c, (1 - x / 7) * .7F * veil(p));
                            }
                        }
                    });
                    beam(from, at.add(w.scale(5)), .05F, 7, WHITE, 1, false);
                    dust(at.add(w), w, .16, 9, 1.0F, .24);
                }
            }
            case 101 -> {
                if (i == 0) {
                    bite(at, w, .9F, 0xD9E2DC, WHITE);
                    dust(a.position(), w, .3, 5, .9F, .12);
                } else if (i == 1) {
                    bite(at, s, .7F, c, WHITE);
                    dust(at, s, .25, 6, .8F, .14);
                } else {
                    bite(at, UP.scale(-1), 1.2F, c, WHITE);
                    // the ink dragon comes apart into scales
                    int seed = CineFX.R.nextInt(999);
                    int n = Math.max(6, many(22, at));
                    CineFX.add(18, (b, t) -> {
                        for (int j = 0; j < n; j++) {
                            Vec3 d = new Vec3(IchigoFX.hash(seed + j) - .5, IchigoFX.hash(seed + j * 3) * .7, IchigoFX.hash(seed + j * 7) - .5);
                            Vec3 p = at.add(d.scale(.4 + 2.6 * IchigoFX.ease(t / 14))).add(0, -.006 * t * t, 0);
                            float z = .07F + .06F * IchigoFX.hash(seed + j * 5);
                            Vec3 u = norm(d).scale(z);
                            Vec3 r = side(d).scale(z * .6 * Math.cos(t * .5 + j));
                            b.solid(p.subtract(u), p.add(r), p.add(u), p.subtract(r), j % 3 == 0 ? c : INK, (1 - t / 18) * veil(p));
                        }
                    });
                }
            }
            case 102 -> {
                if (i < 3) {
                    bite(at, i == 2 ? UP : w, .6F, c, WHITE);
                    arcs(at, .4F, 2, 4, WHITE, c);
                } else {
                    bite(at, w, 1.0F, c, WHITE);
                    beam(at.subtract(w.scale(1.2)), at.add(w.scale(7)), .06F, 10, c, 2, false);
                }
            }
            case 103 -> {
                if (i == 0) {
                    bite(at, w, .95F, 0xCFC3B4, WHITE);
                    dust(a.position(), w.scale(-1), .4, 6, 1.0F, .09);
                } else bite(at, UP.scale(-1), 1.3F, 0x8F7355, 0xE9DCCB);
            }
            case 104 -> {
                // two ticks of nothing, then everything happens behind the target
                CineFX.add(9, (b, t) -> {
                    float k = Mth.clamp(t / 1.5F, 0, 1);
                    float o = 1 - IchigoFX.sat((t - 3) / 6);
                    pen(b, at.subtract(w.scale(.3)), at.add(w.scale(9 * k)), .022F, .006F, 0xFFFFFF, o * veil(at));
                });
                later(3, () -> {
                    Vec3 z = at.add(w.scale(1.3));
                    CineFX.add(8, (b, t) -> {
                        for (int q = -1; q <= 1; q += 2) {
                            Vec3 l = null;
                            for (int j = 0; j <= 8; j++) {
                                double u = j / 8.0;
                                Vec3 p = z.add(w.scale(u * 6)).add(s.scale(q * (.08 + u * (.35 + t * .16))));
                                if (l != null) pen(b, l, p, .035F * (float)(1 - u), .03F * (float)(1 - u), WHITE, (1 - t / 8) * .8F * veil(p));
                                l = p;
                            }
                        }
                    });
                    for (int j = 1; j <= 5; j++) for (int q = -1; q <= 1; q += 2) dust(z.add(w.scale(j * 1.1)), s.scale(q).add(w.scale(.5)), .1, 2.2, .75F, .13);
                });
            }
            case 105 -> {
                if (i == 0) ring(at, w, .9F, .2F, 7, 0x5FCFA4, .7F);
                else if (i == 1) {
                    bite(at, UP, .95F, c, WHITE);
                    ring(at, UP, .3F, 1.3F, 8, c, .6F);
                } else bite(at, UP.scale(-1), 1.2F, c, WHITE);
            }
            case 106 -> {
                if (i < 4) {
                    Vec3[] o = {s, UP.scale(-1), s.scale(-1), UP};
                    bite(at, o[i], i == 3 ? .8F : .6F, c, WHITE);
                } else {
                    bite(at, w, 1.25F, c, WHITE);
                    for (int j = 0; j < 7; j++) {
                        double an = j * .898;
                        Vec3 d = s.scale(Math.cos(an)).add(0, Math.sin(an), 0);
                        beam(at.add(d.scale(.3)), at.add(d.scale(1.0)).add(w.scale(3.6)), .035F, 9, c, 2, false);
                    }
                }
            }
            default -> {
                if (i == 0) bite(at, UP, .9F, BLOOD, WHITE);
                else if (i < 3) {
                    bite(at, i == 1 ? w : s, .85F, i == 1 ? 0x3A2A2E : BLOOD, WHITE);
                    split(at, w, 1.6F, WHITE);
                } else {
                    bite(at, w, 1.5F, BLOOD, WHITE);
                    beam(at, at.add(w.scale(26)), .1F, 13, WHITE, 4, false);
                    beam(at.add(0, .22, 0), at.add(w.scale(24)).add(0, 1.0, 0), .07F, 12, BLOOD, 4, false);
                    beam(at.add(0, -.2, 0), at.add(w.scale(24)).add(0, -.6, 0), .08F, 13, INK, 4, true);
                    sky(new Vec3(at.x, at.y + 8.5, at.z), 2.0F, 11.0F, 24, 0xDFE3EA, .01F);
                }
            }
        }
    }

    private static void luffy(int f, int i, LivingEntity a, LivingEntity v, Vec3 at, Vec3 w) {
        LuffyFX.Tone c = LuffyFX.tone(f);
        Vec3 s = new Vec3(-w.z, 0, w.x);
        boolean last = i == Finale.beats(f).length - 1;
        switch (f) {
            case 50 -> {
                Vec3 d = norm(UP.scale(1.1).add(w.scale(last ? 1.0 : .25)).add(s.scale(i % 2 == 0 ? .5 : -.5).scale(last ? 0 : 1)));
                bite(at, d, last ? 1.15F : .7F, 0xDCEFEF, WHITE);
                if (last) CineFX.add(11, (b, t) -> {
                    for (int q = 0; q < 2; q++) {
                        Vec3 x = side(d);
                        Vec3 y = x.cross(d);
                        Vec3 l = null;
                        for (int j = 0; j <= 20; j++) {
                            double u = j / 20.0 * Math.min(1, (t + 1) / 4);
                            double an = u * 9 + q * Math.PI - t * .4;
                            Vec3 p = at.add(d.scale(u * 4.2)).add(x.scale(Math.cos(an) * (.25 + u * .7))).add(y.scale(Math.sin(an) * (.25 + u * .7)));
                            if (l != null) pen(b, l, p, .04F, .04F, 0xEAF6F6, (1 - t / 11) * .8F * veil(p));
                            l = p;
                        }
                    }
                });
            }
            case 51 -> {
                bite(at, w, 1.4F, 0xB8322F, WHITE);
                arcs(at, 1.0F, 5, 8, INK, BLOOD);
                ring(at.add(w.scale(.4)), w, .5F, 2.6F, 9, WHITE, .6F);
                drag(v, w, 14);
            }
            case 52 -> {
                if (!last) bite(at.add(s.scale(CineFX.r() * .22)).add(0, CineFX.r() * .3, 0), w, .48F, 0xE58F86, WHITE);
                else {
                    bite(at, UP.add(w), 1.15F, 0xE58F86, WHITE);
                    LuffyFX.steam(at, many(12, at), .5F, c);
                    beam(at, at.add(0, 4.4, 0).add(w.scale(2.6)), .1F, 9, 0xF3D6D2, 2, false);
                }
            }
            case 53 -> bite(at, UP.scale(-1), 1.5F, 0xEADCC8, WHITE);
            case 54 -> {
                Vec3 d = i == 0 ? s.scale(-1) : (i == 1 ? s : (i == 2 ? UP : UP.scale(-1).add(w.scale(.4))));
                bite(at, d, last ? 1.4F : 1.0F, 0x27376E, 0xAEBBE6);
                CineFX.add(8, (b, t) -> {
                    Vec3 p = at.subtract(d.scale(.9));
                    Vec3 q = at.add(d.scale(1.0 + t * .1));
                    b.ribbon(CineFX.SMOKE, p, q, .05F, .5F, 0x0A0E1F, 0, (1 - t / 8) * .8F * veil(at));
                });
            }
            case 55 -> {
                bite(at, w, 1.5F, 0xB8322F, WHITE);
                arcs(at, 1.4F, 6, 9, INK, BLOOD);
                for (int j = 0; j < 3; j++) {
                    int q = j;
                    later(1 + j * 2, () -> ring(at.add(w.scale(.5 + q * 1.3)), w, .5F, 1.5F + q * .8F, 9, q == 1 ? 0xE9B9B2 : WHITE, .65F));
                }
                drag(v, w, 8);
            }
            case 56 -> {
                if (i == 0) {
                    for (int j = 0; j < 3; j++) {
                        int q = j;
                        later(1 + j * 2, () -> ring(at, w, .2F, .7F + q * .3F, 6, 0xF1D3B8, .7F));
                    }
                } else {
                    bite(at, norm(w.add(UP)), 1.4F, 0xD98A55, WHITE);
                    if (v != null) CineFX.add(16, (b, t) -> {
                    }, new Runnable() {
                        int n;

                        @Override
                        public void run() {
                            if (++this.n % 3 == 1 && !v.isRemoved()) {
                                ring(v.getBoundingBox().getCenter(), norm(v.getDeltaMovement().add(0, .01, 0)), .8F, .25F, 9, 0xF6E3D0, .6F);
                            }
                        }
                    });
                }
            }
            case 57 -> {
                Vec3 d = i == 0 ? s.scale(-1) : (i == 1 ? s : w);
                bite(at, d, last ? 1.35F : .75F, 0xC2303A, WHITE);
                arcs(at, last ? 1.2F : .6F, last ? 6 : 3, last ? 9 : 5, INK, BLOOD);
            }
            case 58 -> {
                if (i == 0) ring(at, UP, .3F, 1.6F, 9, WHITE, .6F);
                else if (i == 1) {
                    // cymbals: two flat rims meeting on the target, comic stroke marks around
                    CineFX.add(8, (b, t) -> {
                        for (int q = -1; q <= 1; q += 2) b.disc(CineFX.RING, at.add(s.scale(q * (.15 + t * .13))), s, 1.0F + t * .1F, 0, q < 0 ? 0xF6D36B : WHITE, (1 - t / 8) * .75F * veil(at));
                        for (int j = 0; j < 9; j++) {
                            double an = j * .698;
                            Vec3 d = w.scale(Math.cos(an)).add(0, Math.sin(an), 0);
                            pen(b, at.add(d.scale(1.1 + t * .09)), at.add(d.scale(1.45 + t * .12)), .05F * (1 - t / 8), 0, INK, 1 - t / 8);
                        }
                    });
                } else {
                    bite(at, w, 1.2F, 0x9ED8EC, WHITE);
                    if (v != null) CineFX.add(12, (b, t) -> {
                    }, () -> {
                        if (!v.isRemoved()) mist(v.getBoundingBox().getCenter(), 1.2, .9F, 0xFFFFFF, .02, 0);
                    });
                }
            }
            default -> {
                bite(at, UP.scale(-1), 2.2F, 0xD8DCE6, WHITE);
                arcs(at, 2.6F, 7, 12, INK, BLOOD);
            }
        }
    }

    /** two furrows of dust and gravel under a body pushed along the floor */
    private static void drag(LivingEntity v, Vec3 w, int ticks) {
        if (v == null) {
            return;
        }
        Vec3 s = new Vec3(-w.z, 0, w.x);
        CineFX.add(ticks, (b, t) -> {
        }, () -> {
            if (!v.isRemoved() && v.getDeltaMovement().horizontalDistanceSqr() + v.position().subtract(v.xo, v.yo, v.zo).horizontalDistanceSqr() > .02 && CineFX.under(v.position()).y > v.getY() - .6) {
                for (int q = -1; q <= 1; q += 2) {
                    dust(v.position().add(s.scale(q * .25)), s.scale(q).add(w.scale(-.3)), .15, 1.6, .8F, .08);
                }
                rocks(v.position(), w, .7, .16F, .1, .16, .08);
            }
        });
    }

    private static void ground(int f, Vec3 at, Vec3 w, LivingEntity v, boolean near) {
        Vec3 s = new Vec3(-w.z, 0, w.x);
        switch (f) {
            case 99 -> {
                for (int q = -1; q <= 1; q += 2) dust(at, s.scale(q), .12, 9, 1.0F, .24);
                cracks(at, 1.7F, 44, HUE[1], .25F);
            }
            case 105 -> {
                CineFX.add(13, (b, t) -> {
                    // the horizon: thin, low, very wide
                    float k = IchigoFX.ease(t / 11);
                    float a = 1 - t / 13;
                    for (int q = -1; q <= 1; q += 2) {
                        Vec3 l = null;
                        for (int i = 0; i <= 14; i++) {
                            double u = i / 14.0;
                            Vec3 p = at.add(s.scale(q * u * 11 * k)).add(w.scale(k * 1.6 * (1 - u * u))).add(0, .14, 0);
                            if (l != null) {
                                float z = .1F * (float)(1 - u) + .02F;
                                b.ribbon(CineFX.STREAK, l, p, z * 3, z * 3, 0x4FB6D6, a * .6F, a * .6F);
                                pen(b, l, p, z * .5F, z * .5F, WHITE, a);
                            }
                            l = p;
                        }
                    }
                });
                dust(at, UP, 1, 10, 1.1F, .2);
                cracks(at, 2.0F, 46, 0x4FB6D6, .3F);
            }
            case 107 -> {
                for (int i = 0; i < 3; i++) {
                    int q = i;
                    later(1 + i * 2, () -> ring(at.add(0, .12 + q * .1, 0), UP, .8F, 6.5F + q * 1.6F, 15, q == 1 ? BLOOD : WHITE, .6F));
                }
                dust(at, UP, 1, 22, 1.5F, .34);
                cracks(at, 3.6F, 60, BLOOD, .3F);
                hang(at, 14, 3.0, 13);
                if (near) Cinema.quake(.5F, 9);
            }
            case 54 -> {
                dust(at, UP, 1, 10, 1.2F, .16);
                mist(at, 8, 1.6F, 0x141A30, .06, .05);
                cracks(at, 2.2F, 50, 0x27376E, .3F);
            }
            case 56 -> {
                for (int i = 0; i < 2; i++) ring(at.add(0, .08, 0), UP, .3F, 2.4F + i * 1.2F, 10 + i * 4, i == 0 ? 0xF1D3B8 : WHITE, .6F);
                dust(at, UP, 1, 12, 1.2F, .2);
                cracks(at, 2.2F, 50, 0xD98A55, .2F);
            }
            case 58 -> {
                ring(at.add(0, .08, 0), UP, .3F, 2.6F, 11, WHITE, .7F);
                mist(at, 6, 1.0F, 0xFFFFFF, .06, .01);
            }
            case 53, 59, 101, 103 -> dust(at, UP, 1, 6, 1.0F, .14);
            default -> {
                dust(at, w, .55, 8, 1.0F, .15);
                if (v != null && v.getDeltaMovement().horizontalDistanceSqr() > .04) drag(v, w, 6);
            }
        }
    }

    private static void wall(int f, Vec3 at, Vec3 w) {
        int c = f >= 98 ? HUE[f - 98] : 0xDDE2E8;
        ring(at.subtract(w.scale(.08)), w, .3F, 1.9F, 9, WHITE, .6F);
        BlockState g = MC.level.getBlockState(net.minecraft.core.BlockPos.containing(at.add(w.scale(.2))));
        int d = CineFX.dust(g.isAir() ? null : g, at);
        for (int i = 0; i < many(9, at); i++) {
            CineFX.puff(at.add(CineFX.ball().scale(.5)), w.scale(-.07).add(CineFX.ball().scale(.06)), .35F, .035F, 18 + CineFX.R.nextInt(10), d, .5F);
        }
        for (int i = 0; i < many(5, at); i++) {
            CineFX.chunk(g, at.subtract(w.scale(.2)), w.scale(-.14).add(CineFX.ball().scale(.12)), .2F, 26);
        }
        CineFX.add(30, (b, t) -> {
            // radial fractures on the face that was struck
            Vec3 x = side(w);
            Vec3 y = x.cross(w);
            for (int i = 0; i < 9; i++) {
                double an = i * .698 + IchigoFX.hash(i) * .5;
                double r = (.6 + IchigoFX.hash(i * 3) * .8) * Math.min(1, (t + 1) / 3);
                Vec3 p = at.subtract(w.scale(.03));
                Vec3 q = p.add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r));
                pen(b, p, q, .035F, .005F, 0x14100D, Mth.clamp((30 - t) / 12, 0, 1) * .8F);
            }
        });
        sparks(at, w.scale(-1), 4, .1, .12, c, WHITE, .03F);
    }

    /** stones lift, stay for a breath and drop */
    private static void hang(Vec3 at, double n, double r, int still) {
        BlockState g = CineFX.ground(at);
        if (g == null) {
            return;
        }
        for (int i = 0; i < many(n, at); i++) {
            double an = CineFX.R.nextDouble() * 6.283;
            double q = r * (.35 + .65 * CineFX.R.nextDouble());
            float z = .14F + .3F * CineFX.R.nextFloat();
            CineFX.Chunk c = CineFX.chunk(g, CineFX.under(at.add(Math.cos(an) * q, .3, Math.sin(an) * q)).add(0, .2, 0), new Vec3(0, .34 - z * .4, 0), z, still + 34);
            if (c != null) {
                int[] t = {0};
                CineFX.add(still, (b, x) -> {
                }, () -> {
                    // cancel gravity while the air holds them
                    if (++t[0] > 5) {
                        c.v = new Vec3(c.v.x * .7, Math.max(c.v.y * .55, .012), c.v.z * .7);
                    }
                });
            }
        }
    }

    private static void floor(int f, Vec3 at, Vec3 w, boolean near) {
        switch (f) {
            case 101 -> {
                dust(at, UP, 1, 10, 1.1F, .18);
                cracks(at, 2.2F, 50, HUE[3], .35F);
                rocks(at, w, 5, .2F, .06, .24, .12);
            }
            case 103 -> {
                // one fault that walks forward, then the mountain answers
                for (int i = 0; i < 6; i++) {
                    int q = i;
                    later(1 + i, () -> {
                        Vec3 p = at.add(w.scale(q * 1.25)).add(new Vec3(-w.z, 0, w.x).scale((q % 2 == 0 ? .28 : -.28) * q * .4));
                        cracks(p, 2.3F - q * .22F, 70 - q * 4, 0x8F7355, 0);
                        rocks(p, w, 5 - q * .5, .42F - q * .035F, .07, .3, .13);
                        dust(p, w, .5, 5, 1.4F - q * .1F, .1);
                    });
                }
                if (near) Cinema.quake(.55F, 10);
            }
            case 53 -> {
                cracks(at, 3.4F, 70, 0xC9B79C, 0);
                rocks(at, UP, 12, .42F, .02, .36, .16);
                int n = many(26, at);
                int c = soil(at);
                for (int i = 0; i < n; i++) {
                    double an = i * 6.283 / Math.max(1, n);
                    Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an));
                    CineFX.puff(at.add(d.scale(1.6)).add(0, .2, 0), d.scale(.2).add(0, .07, 0), .6F, .055F, 24 + CineFX.R.nextInt(10), c, .5F);
                }
                if (near) Cinema.quake(.6F, 10);
            }
            default -> {
                cracks(at, 6.0F, 90, 0xD8DCE6, .3F);
                later(3, () -> hang(at, 26, 5.0, 16));
                rocks(at, UP, 14, .6F, .02, .42, .3);
                for (int i = 0; i < 3; i++) {
                    int q = i;
                    later(1 + i * 3, () -> ring(at.add(0, .2 + q * .35, 0), UP, 1.0F, 9.0F + q * 3.0F, 18, q == 1 ? 0xC9CEDA : WHITE, .55F));
                }
                CineFX.add(14, (b, t) -> {
                    // the bowl the air is pressed into
                    for (int i = 0; i < 20; i++) {
                        double an = i * .314;
                        Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an));
                        double r = 2.2 + 3.4 * IchigoFX.ease(t / 12);
                        Vec3 p = at.add(d.scale(r * .55)).add(0, .15, 0);
                        Vec3 q = at.add(d.scale(r)).add(0, 1.9 * Math.sin(Math.min(1, t / 7) * 1.57), 0);
                        pen(b, p, q, .07F, .01F, i % 4 == 0 ? BLOOD : WHITE, (1 - t / 14) * .6F * veil(q));
                    }
                });
                dust(at, UP, 1, 34, 2.2F, .4);
                if (near) Cinema.quake(.8F, 14);
            }
        }
    }
}
