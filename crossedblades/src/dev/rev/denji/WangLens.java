package dev.rev.denji;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
final class WangLens {
    private static final Minecraft MC = Minecraft.getInstance();
    private static ShaderInstance shader;
    private static RenderTarget copy;
    private static boolean broken;
    private static final List<WangLens.Wave> waves = new ArrayList<>();
    private static final List<WangLens.Jolt> jolts = new ArrayList<>();
    private static final float[] now = new float[6];
    private static final float[] old = new float[6];
    private static final float[] goal = new float[6];
    private static final int[] hold = new int[6];
    private static final int GRAY = 0;
    private static final int INK = 1;
    private static final int BREAK = 2;
    private static final int RIM = 3;
    private static final int TINT = 4;
    private static final int LINES = 5;
    private static int tint = 16777215;
    private static int lastInk = -100;
    private static int clock;
    private static Vec3 heart = Vec3.ZERO;

    private WangLens() {
    }

    static void clear() {
        waves.clear();
        jolts.clear();
        Arrays.fill(goal, 0.0F);
        Arrays.fill(hold, 0);
    }

    private static double far(Vec3 at) {
        return MC.gameRenderer.getMainCamera().getPosition().distanceTo(at);
    }

    static void ripple(Vec3 at, float far, float power, int life) {
        if (!(far(at) > 90.0) && waves.size() <= 24) {
            WangLens.Wave w = new WangLens.Wave();
            w.at = at;
            w.far = far;
            w.power = power;
            w.life = life;
            waves.add(w);
        }
    }

    static void hole(Vec3 at, float size, int life) {
        ripple(at, size, -1.0F, life);
    }

    private static void set(int i, float how, int ticks) {
        if (how >= goal[i] || hold[i] <= 2) {
            goal[i] = how;
        }

        hold[i] = Math.max(hold[i], ticks);
    }

    static void gray(float how, int ticks) {
        set(0, how, ticks);
    }

    static void thaw() {
        hold[0] = 0;
        hold[2] = 0;
    }

    static void shatter(Vec3 at, float how, int ticks) {
        heart = at;
        set(2, how, ticks);
    }

    static void rim(float how, int ticks) {
        set(3, how, ticks);
    }

    static void tint(int color, float how, int ticks) {
        tint = color;
        set(4, how, ticks);
    }

    static void lines(Vec3 at, float how, int ticks) {
        if (far(at) < 40.0) {
            heart = at;
            set(5, how, ticks);
        }
    }

    static void ink(Vec3 at, int color, int ticks) {
        if (!garou() || GarouTune.flash()) {
            if (!(far(at) > 30.0) && clock - lastInk >= 14 && !((Double)MC.options.screenEffectScale().get() < 0.5)) {
                lastInk = clock;
                if (hold[4] <= 0) {
                    tint = color;
                }

                heart = at;
                now[1] = old[1] = 1.0F;
                set(1, 1.0F, ticks);
                set(5, 0.85F, ticks + 2);
            }
        }
    }

    private static boolean garou() {
        Client.View v = Client.local();
        return v != null && Garou.is(v.form());
    }

    static void jolt(Vec3 at, float power) {
        if (!garou() || GarouTune.shake()) {
            if (!(far(at) > 60.0)) {
                WangLens.Jolt j = new WangLens.Jolt();
                j.at = at;
                j.power = power;
                jolts.add(j);
                if (jolts.size() > 8) {
                    jolts.remove(0);
                }
            }
        }
    }

    static float lean(Denji.Move m, float t) {
        if (m.dodge() && !(t > 10.0F)) {
            float d = m == Denji.Move.DODGE_LEFT ? -1.0F : (m == Denji.Move.DODGE_RIGHT ? 1.0F : 0.0F);
            return d * 2.4F * Mth.sin(t * 0.314159F) * ((Double)MC.options.screenEffectScale().get()).floatValue();
        } else {
            return 0.0F;
        }
    }

    private static double wave(float t, float from, float to) {
        return !(t <= from) && !(t >= to) ? Math.sin((double)((t - from) / (to - from)) * Math.PI) : 0.0;
    }

    static double reach(Client.View v, float t) {
        Denji.Move m = v.packet().move();
        int f = v.form();
        if (!Garou.is(f) && (m != Denji.Move.SHIFT || !Garou.is(v.packet().target()))) {
            switch (m) {
                case SHIFT:
                    int to = Wang.is(v.packet().target()) ? v.packet().target() : f;
                    int at = Wang.REVEAL[to - 63];
                    return -9.0 * Math.pow((double)Math.min(1.0F, t / (float)at), 1.6) * (double)(t < (float)at ? 1 : 0)
                        + 11.0 * Math.exp((double)(-Math.max(0.0F, t - (float)at)) * 0.28) * (double)(t >= (float)at ? 1 : 0);
                case EXECUTION:
                    double q = 0.0;

                    for (int b : Wang.BEATS[f - 63]) {
                        q += -4.0 * wave(t, (float)(b - 7), (float)b) + (t >= (float)b ? 6.0 * Math.exp((double)(-(t - (float)b)) * 0.4) : 0.0);
                    }

                    return Mth.clamp(q, -8.0, 10.0)
                        + (double)(3.0F * Math.min(1.0F, t / 6.0F) * Mth.clamp(((float)Wang.FINISH[f - 63] - t) / 8.0F, 0.0F, 1.0F));
                case DASH:
                    return f == 67 ? (double)(9.0F * Math.min(1.0F, t / 6.0F) * Mth.clamp((40.0F - t) / 6.0F, 0.0F, 1.0F)) : 7.0 * wave(t, 0.0F, 13.0F);
                case ULTIMATE:
                    return -6.0 * wave(t, 0.0F, 14.0F) + 6.0 * wave(t, 12.0F, 24.0F);
                case SMASH:
                    return -4.0 * wave(t, 0.0F, 13.0F) + 5.0 * wave(t, 12.0F, 20.0F);
                case SIGNATURE:
                    return f == 63 ? -5.0 * wave(t, 6.0F, 21.0F) + 7.0 * wave(t, 20.0F, 28.0F) : 3.0 * wave(t, 4.0F, 20.0F);
                case SLASH5:
                case COUNTER:
                case LUNGE:
                    return -2.0 * wave(t, 0.0F, 8.0F) + 4.0 * wave(t, 6.0F, 14.0F);
                default:
                    return m.dodge() ? 4.0 * wave(t, 0.0F, 10.0F) : 0.0;
            }
        } else {
            return hunter(v, m, f, t);
        }
    }

    private static double hunter(Client.View v, Denji.Move m, int f, float t) {
        if (!GarouTune.shake()) {
            return 0.0;
        } else {
            int i = Math.max(0, f - 90);
            if (m == Denji.Move.SHIFT) {
                int to = Garou.is(v.packet().target()) ? v.packet().target() - 90 : i;
                int at = GarouArt.REVEAL[to];
                return t < (float)at
                    ? -(5.0 + 0.8 * (double)to) * Math.pow((double)(t / (float)at), 1.7)
                    : (double)(7 + to) * Math.exp((double)(-(t - (float)at)) * 0.26);
            } else if (m != Denji.Move.EXECUTION) {
                if (m.dodge()) {
                    return 4.0 * wave(t, 0.0F, 10.0F);
                } else {
                    double heavy = f == 95 ? 1.6 : 1.0;
                    switch (m) {
                        case DASH:
                            return (double)(f == 96 ? 10 : 7) * wave(t, 0.0F, 13.0F);
                        case ULTIMATE:
                            return f == 97
                                ? -8.0 * wave(t, 2.0F, 22.0F) + 10.0 * wave(t, 21.0F, 38.0F)
                                : -3.0 * wave(t, 0.0F, 10.0F)
                                    + 7.0
                                        * wave(
                                            t,
                                            (float)(GarouArt.ULTIMATE[i][GarouArt.ULTIMATE[i].length - 1] - 1),
                                            (float)(GarouArt.ULTIMATE[i][GarouArt.ULTIMATE[i].length - 1] + 9)
                                        );
                        case SMASH:
                            return heavy * (-4.0 * wave(t, 0.0F, 13.0F) + 5.0 * wave(t, 12.0F, 20.0F));
                        case SIGNATURE:
                        case BURST:
                            return 3.0 * wave(t, 4.0F, 20.0F);
                        case SLASH5:
                        case COUNTER:
                        case LUNGE:
                        case WAVE:
                            return heavy * (-2.0 * wave(t, 0.0F, 8.0F) + 4.0 * wave(t, 6.0F, 15.0F));
                        default:
                            return 0.0;
                    }
                }
            } else {
                double q = 0.0;
                int[] b = GarouArt.BEATS[i];

                for (int k = 0; k < b.length; k++) {
                    boolean last = k == b.length - 1;
                    double w = last ? 1.0 : (k > 0 && b[k] - b[k - 1] < 5 ? 0.35 : 0.6);
                    q += w * (-4.0 * wave(t, (float)(b[k] - 6), (float)b[k]) + (t >= (float)b[k] ? 6.0 * Math.exp((double)(-(t - (float)b[k])) * 0.45) : 0.0));
                }

                if (f == 97) {
                    q += -7.0 * wave(t, 76.0F, 98.0F) + 10.0 * wave(t, 97.0F, 114.0F);
                }

                return Mth.clamp(q, -8.0, 10.0)
                    + (double)(3.0F * Math.min(1.0F, t / 6.0F) * Mth.clamp(((float)GarouArt.FINISH[i] - t) / 8.0F, 0.0F, 1.0F));
            }
        }
    }

    static void tick() {
        clock++;
        waves.removeIf(w -> ++w.age >= w.life);
        jolts.removeIf(j -> ++j.age > 14);

        for (int i = 0; i < now.length; i++) {
            old[i] = now[i];
            if (hold[i] > 0) {
                hold[i]--;
            } else {
                goal[i] = 0.0F;
            }

            now[i] = now[i] + (goal[i] - now[i]) * (i == 1 ? 1.0F : (i == 2 ? 0.55F : 0.3F));
            if (now[i] < 0.004F) {
                now[i] = 0.0F;
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOW
    )
    public static void camera(ComputeCameraAngles e) {
        if (!jolts.isEmpty() && !MC.isPaused() && !Cinema.filming()) {
            float p = (float)e.getPartialTick();
            float x = 0.0F;
            float y = 0.0F;
            float k = ((Double)MC.options.screenEffectScale().get()).floatValue();

            for (WangLens.Jolt j : jolts) {
                float t = (float)j.age + p;
                float a = j.power * (float)Math.exp((double)(-t * 0.33F)) * (float)Mth.clamp(1.25 - far(j.at) / 48.0, 0.0, 1.0);
                x += Mth.sin(t * 2.6F + 0.9F) * a;
                y += Mth.sin(t * 3.3F) * a;
            }

            x = Mth.clamp(x, -4.0F, 4.0F) * k;
            y = Mth.clamp(y, -3.0F, 3.0F) * k;
            e.setRoll(e.getRoll() + x);
            e.setPitch(e.getPitch() + y * 0.6F);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void stage(RenderLevelStageEvent e) {
        if (e.getStage() == Stage.AFTER_LEVEL && shader != null && !broken && MC.level != null) {
            boolean any = !waves.isEmpty();

            for (int i = 0; i < now.length; i++) {
                any |= now[i] > 0.0F || old[i] > 0.0F;
            }

            float scale = ((Double)MC.options.screenEffectScale().get()).floatValue();
            if (any && !(scale < 0.05F)) {
                try {
                    draw(e, scale);
                } catch (RuntimeException var4) {
                    broken = true;
                    LogUtils.getLogger().warn("denji: the lens is off", var4);
                }
            }
        }
    }

    private static void draw(RenderLevelStageEvent e, float scale) {
        RenderTarget main = MC.getMainRenderTarget();
        if (copy == null) {
            copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        } else if (copy.width != main.width || copy.height != main.height) {
            copy.resize(main.width, main.height, Minecraft.ON_OSX);
        }

        float p = e.getPartialTick();
        Matrix4f all = new Matrix4f(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose());
        Vec3 eye = e.getCamera().getPosition();
        float[][] r = new float[4][4];
        List<WangLens.Wave> best = new ArrayList<>(waves);
        best.sort(Comparator.comparingDouble(w -> (double)(-Math.abs(w.power) * (1.0F - (float)w.age / (float)w.life))));
        int n = 0;

        for (WangLens.Wave w : best) {
            if (n >= 4) {
                break;
            }

            Vector4f c = all.transform(
                new Vector4f((float)(w.at.x - eye.x), (float)(w.at.y - eye.y), (float)(w.at.z - eye.z), 1.0F)
            );
            if (!(c.w < 0.4F)) {
                float block = e.getProjectionMatrix().m11() * 0.5F / c.w;
                float k = ((float)w.age + p) / (float)w.life;
                if (w.power > 0.0F) {
                    float run = (float)(1.0 - Math.pow((double)(1.0F - k), 2.2));
                    r[n][2] = Math.min(1.6F, w.far * run * block);
                    r[n][3] = Math.min(0.075F, w.power * 0.045F * Math.min(1.5F, w.far * block * 2.0F)) * (1.0F - k) * scale;
                } else {
                    float in = Math.min(1.0F, Math.min(((float)w.age + p) / 5.0F, ((float)(w.life - w.age) - p) / 4.0F));
                    r[n][2] = Math.min(0.5F, w.far * block) * Math.max(0.0F, in);
                    r[n][3] = -0.42F * Math.max(0.0F, in) * scale;
                }

                if (r[n][3] != 0.0F) {
                    r[n][0] = c.x / c.w * 0.5F + 0.5F;
                    r[n][1] = c.y / c.w * 0.5F + 0.5F;
                    n++;
                }
            }
        }

        float hx = 0.5F;
        float hy = 0.5F;
        Vector4f h = all.transform(
            new Vector4f((float)(heart.x - eye.x), (float)(heart.y - eye.y), (float)(heart.z - eye.z), 1.0F)
        );
        if (h.w > 0.4F) {
            hx = Mth.clamp(h.x / h.w * 0.5F + 0.5F, -0.2F, 1.2F);
            hy = Mth.clamp(h.y / h.w * 0.5F + 0.5F, -0.2F, 1.2F);
        }

        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, 16384, 9728);
        main.bindWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        shader.setSampler("Scene", copy.getColorTextureId());
        shader.safeGetUniform("Aspect").set((float)main.width / (float)main.height);
        shader.safeGetUniform("Clock").set((float)(clock % 4096) + p);

        for (int i = 0; i < 4; i++) {
            shader.safeGetUniform("Ripple" + i).set(r[i][0], r[i][1], r[i][2], r[i][3]);
        }

        shader.safeGetUniform("Grade").set(v(0, p) * scale, v(1, p), v(2, p) * scale, v(3, p) * scale);
        shader.safeGetUniform("Tint")
            .set((float)(tint >> 16 & 0xFF) / 255.0F, (float)(tint >> 8 & 0xFF) / 255.0F, (float)(tint & 0xFF) / 255.0F, v(4, p) * scale);
        shader.safeGetUniform("Heart").set(hx, hy, v(5, p) * scale, 0.95F);
        RenderSystem.setShader(() -> shader);
        BufferBuilder q = Tesselator.getInstance().getBuilder();
        q.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
        q.vertex(-1.0, -1.0, 0.0).endVertex();
        q.vertex(1.0, -1.0, 0.0).endVertex();
        q.vertex(1.0, 1.0, 0.0).endVertex();
        q.vertex(-1.0, 1.0, 0.0).endVertex();
        BufferUploader.drawWithShader(q.end());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
    }

    private static float v(int i, float p) {
        return Mth.clamp(Mth.lerp(p, old[i], now[i]), 0.0F, 1.0F);
    }

    private static final class Jolt {
        Vec3 at;
        float power;
        int age;

        private Jolt() {
        }
    }

    @EventBusSubscriber(
        modid = "denji",
        value = {Dist.CLIENT},
        bus = Bus.MOD
    )
    static final class Loader {
        Loader() {
        }

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent e) {
            try {
                e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation("denji", "wang_lens"), DefaultVertexFormat.POSITION), s -> {
                    WangLens.shader = s;
                    WangLens.broken = false;
                });
            } catch (Exception var2) {
                WangLens.broken = true;
            }
        }
    }

    private static final class Wave {
        Vec3 at;
        float far;
        float power;
        int age;
        int life;

        private Wave() {
        }
    }
}
