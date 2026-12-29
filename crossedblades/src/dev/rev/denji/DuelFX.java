package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
public final class DuelFX {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<Integer, DuelFX.Act> ACTS = new HashMap<>();
    private static int cue = -1;
    private static int cueLen;
    private static boolean falling;
    private static boolean held;
    private static String word;
    private static int wordAt = -1;
    private static int wordColor;

    private DuelFX() {
    }

    static void clear() {
        ACTS.clear();
        wordAt = -1;
        cue = -1;
    }

    private static LivingEntity entity(int id) {
        return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity e ? e : null;
    }

    private static String moving(LivingEntity e) {
        if (e instanceof Rival r) {
            return r.move();
        } else {
            return e instanceof Player ? Client.moving(e.getId()) : "";
        }
    }

    private static void act(LivingEntity e, String clip, int what, int life, Vec3 way) {
        if (e != null) {
            DuelFX.Act a = new DuelFX.Act();
            a.clip = clip;
            a.what = what;
            a.life = life;
            a.way = way;
            ACTS.put(e.getId(), a);
        }
    }

    private static void say(String key, int color) {
        word = key;
        wordAt = 0;
        wordColor = color;
    }

    static void receive(Saga.Gap g) {
        if (MC.level != null && MC.player != null) {
            LivingEntity a = entity(g.actor());
            LivingEntity v = entity(g.victim());
            boolean me = g.victim() == MC.player.getId() && Client.form(g.victim()) > 0;
            boolean mine = g.actor() == MC.player.getId();
            if (v != null) {
                Vec3 at = v.position();
                Vec3 way = a != null && a != v ? at.subtract(a.position()) : v.getLookAngle().scale(-1.0);
                way = way.multiply(1.0, 0.0, 1.0);
                way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, v.getYRot()).scale(-1.0) : way.normalize();
                IchigoFX.Ink ink = CineFX.ink(form(v));
                IchigoFX.Ink theirs = CineFX.ink(form(a));
                switch (g.what()) {
                    case 0:
                        if (me) {
                            cue = 0;
                            cueLen = g.ticks();
                            falling = false;
                            held = true;
                        }

                        if (a != null) {
                            glint(a, g.ticks(), theirs);
                        }
                        break;
                    case 1:
                        act(v, "c_deflect", g.what(), 13, way);
                        act(a, "c_recoil", g.what(), 17, way);
                        Vec3 q = g.at();
                        CineFX.flash(q, 3.4F, IchigoFX.GOLD, 7);
                        CineFX.flash(q, 2.0F, ink, 10);
                        CineFX.sparks(q, 3.2F, IchigoFX.GOLD);
                        CineFX.sparks(q, 1.8F, theirs);
                        CineFX.shock(q, way, 5.5F, 13, 16777215, ink.glow());
                        CineFX.shock(at.add(0.0, 0.12, 0.0), new Vec3(0.0, 1.0, 0.0), 6.5F, 15, 16777215, ink.glow());
                        CineFX.cone(q, way.scale(-1.0).add(0.0, 0.25, 0.0), 3.2F, ink);
                        star(q, 9);
                        dust(at, 26, 0.36);
                        Cinema.quake(near(q, 1.5F), 12);
                        if (me) {
                            cue = -1;
                            say("duel.denji.deflected", 16771496);
                        }

                        if (mine) {
                            say("duel.denji.broken", 16738906);
                        }
                        break;
                    case 2:
                    case 3:
                        Vec3 side = new Vec3(-way.z, 0.0, way.x).scale(g.what() == 2 ? -1.0 : 1.0);
                        act(v, "c_slip", g.what(), 11, side);
                        Vec3 old = g.at().add(0.0, 1.0, 0.0);
                        CineFX.ghost(v, List.of(g.at(), g.at().add(side.scale(1.1)), g.at().add(side.scale(2.2))), 13, ink.glow(), 0.6F);

                        for (int i = 0; i < 3; i++) {
                            CineFX.shock(old.add(side.scale((double)i * 0.9)), side, 2.6F - (float)i * 0.5F, 9 + i * 3, 16777215, ink.edge());
                        }

                        CineFX.cone(old, side.scale(-1.0), 3.0F, IchigoFX.GOLD);

                        for (int i = 0; i < CineFX.amount(26.0); i++) {
                            Vec3 qx = old.add(CineFX.ball().scale(0.8)).add(side.scale(CineFX.R.nextDouble() * 2.6));
                            CineFX.spark(qx, side.scale(0.5), 0.05F, 11.0F, 9, i % 3 == 0 ? ink.glow() : 16777215, 0.0F);
                        }

                        dust(g.at(), 30, 0.42);
                        Cinema.quake(near(old, 0.9F), 8);
                        if (me) {
                            cue = -1;
                            say("duel.denji.slipped", 12580095);
                        }

                        if (mine) {
                            say("duel.denji.missed", 16738906);
                        }
                        break;
                    case 4:
                        act(v, "c_flail", g.what(), g.ticks(), way);
                        CineFX.shock(at.add(0.0, 1.0, 0.0), way, 3.4F, 10, 16777215, theirs.glow());
                        CineFX.cone(at.add(0.0, 1.0, 0.0), way, 2.6F, theirs);
                        if (me) {
                            cue = 0;
                            cueLen = 60;
                            falling = true;
                            held = false;
                        }
                        break;
                    case 5:
                        act(v, "c_lie", g.what(), g.ticks(), way);
                        dust(at, 20, 0.26);
                        CineFX.shock(at.add(0.0, 0.1, 0.0), new Vec3(0.0, 1.0, 0.0), 2.6F, 9, 16777215, 13616822);
                        if (me) {
                            cue = 0;
                            cueLen = g.ticks();
                            held = false;
                            falling = false;
                        }
                        break;
                    case 6:
                        act(v, "c_roll", g.what(), 9, way);
                        dust(at, 22, 0.34);
                        CineFX.ghost(v, null, 10, ink.glow(), 0.6F);
                        CineFX.shock(at.add(0.0, 0.4, 0.0), new Vec3(0.0, 1.0, 0.0), 3.2F, 9, 16777215, ink.edge());
                        if (me) {
                            cue = -1;
                            say("duel.denji.up", 12580095);
                        }
                }
            }
        }
    }

    private static int form(LivingEntity e) {
        if (e instanceof Rival r) {
            return r.form();
        } else {
            return e == null ? 1 : Math.max(1, Client.form(e.getId()));
        }
    }

    private static float near(Vec3 at, float power) {
        return power * (float)Mth.clamp(1.2 - Math.sqrt(MC.player.position().distanceToSqr(at)) / 24.0, 0.0, 1.0);
    }

    private static void dust(Vec3 at, int n, double speed) {
        BlockState s = CineFX.ground(at);
        int c = s == null ? 14209732 : CineFX.dust(s, at);

        for (int i = 0; i < CineFX.amount((double)n); i++) {
            double an = (double)i * 2.399;
            CineFX.puff(
                at.add(Math.cos(an) * 0.4, 0.15, Math.sin(an) * 0.4),
                new Vec3(Math.cos(an) * speed, 0.03 + 0.05 * CineFX.R.nextDouble(), Math.sin(an) * speed),
                0.5F,
                0.07F,
                20 + CineFX.R.nextInt(12),
                c,
                0.55F
            );
        }
    }

    private static void star(Vec3 at, int life) {
        CineFX.add(
            life,
            (b, t) -> {
                float k = t / (float)life;
                float a = 1.0F - k * k;

                for (int i = 0; i < 4; i++) {
                    double an = 0.35 + (double)i * Math.PI / 2.0;
                    double far = (i % 2 == 0 ? 4.6 : 2.6) * (double)IchigoFX.ease(Math.min(1.0F, t / 3.0F));
                    Vec3 d = new Vec3(
                            (double)b.right.x * Math.cos(an) + (double)b.up.x * Math.sin(an),
                            (double)b.right.y * Math.cos(an) + (double)b.up.y * Math.sin(an),
                            (double)b.right.z * Math.cos(an) + (double)b.up.z * Math.sin(an)
                        )
                        .scale(far);
                    b.ribbon(CineFX.STREAK, at, at.add(d), 0.24F * (1.0F - k), 0.01F, 16777215, a, 0.0F);
                }

                b.board(CineFX.FLARE, at, 2.4F * (1.0F - k * 0.5F), t * 0.05F, 16774088, a);
            }
        );
    }

    private static void glint(LivingEntity a, int life, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            Vec3 q = a.getPosition(b.partial).add(0.0, (double)a.getBbHeight() * 0.72, 0.0);
            float k = Mth.clamp(t / (float)life, 0.0F, 1.0F);
            float in = Mth.clamp(t / 2.0F, 0.0F, 1.0F);
            b.board(CineFX.FLARE, q, (0.7F + 1.6F * (1.0F - k)) * in, 0.4F + t * 0.03F, 16777215, 0.95F);
            b.board(CineFX.GLOW, q, 1.3F, 0.0F, ink.glow(), 0.5F * in);
            b.board(CineFX.RING, q, 0.5F + 2.6F * (1.0F - k), 0.0F, ink.edge(), 0.9F * in);
        });
    }

    private static DuelFX.Act of(LivingEntity e) {
        return ACTS.isEmpty() ? null : ACTS.get(e.getId());
    }

    static String clip(LivingEntity e) {
        DuelFX.Act a = of(e);
        return a == null ? null : a.clip;
    }

    static float age(LivingEntity e, float partial) {
        DuelFX.Act a = of(e);
        if (a == null) {
            return 0.0F;
        } else {
            float t = Math.max(0.0F, (float)(a.t - 1) + partial);
            return a.what != 4 && a.what != 5 ? t : t % 19.9F;
        }
    }

    static void pose(LivingEntity e, PoseStack s, float partial) {
        DuelFX.Act a = of(e);
        if (a != null) {
            float t = Math.max(0.0F, (float)(a.t - 1) + partial);
            float low = 0.0F;
            float h = e.getBbHeight() * 0.5F;
            float turn = 180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
            float x;
            switch (a.what) {
                case 4:
                    x = Mth.lerp(Mth.clamp(t / 5.0F, 0.0F, 1.0F), 0.0F, 66.0F);
                    break;
                case 5:
                    float up = Mth.clamp(((float)a.life - t) / 4.0F, 0.0F, 1.0F);
                    x = 88.0F * up;
                    low = (h - e.getBbWidth() * 0.35F) * up;
                    break;
                case 6:
                    float k = Mth.clamp(t / 7.0F, 0.0F, 1.0F);
                    x = -360.0F * k;
                    low = 0.42F * Mth.sin(k * (float) Math.PI);
                    break;
                default:
                    return;
            }

            s.translate(0.0F, h - low, 0.0F);
            s.mulPose(Axis.YP.rotationDegrees(turn));
            s.mulPose(Axis.XP.rotationDegrees(x));
            s.mulPose(Axis.YP.rotationDegrees(-turn));
            s.translate(0.0F, -h, 0.0F);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent e) {
        if (e.phase == Phase.END && !MC.isPaused()) {
            if (MC.level != null && MC.player != null) {
                if (wordAt >= 0 && ++wordAt > 24) {
                    wordAt = -1;
                }

                if (cue >= 0 && (++cue >= cueLen || held && Cinema.mine() == null)) {
                    cue = -1;
                }

                ACTS.entrySet().removeIf(x -> {
                    LivingEntity b = entity(x.getKey());
                    DuelFX.Act a = x.getValue();
                    if (b != null && b.isAlive() && ++a.t < a.life && (a.t <= 1 || !Cinema.stars(b))) {
                        String now = moving(b);
                        if (a.t == 3) {
                            a.during = now;
                        }

                        if (a.t > 3 && !now.isEmpty() && !now.equals(a.during)) {
                            return true;
                        } else {
                            if (a.what == 4) {
                                if (a.t > 4 && b.onGround()) {
                                    return true;
                                }

                                Vec3 m = new Vec3(b.getX() - b.xo, b.getY() - b.yo, b.getZ() - b.zo);
                                Vec3 q = b.position().add(0.0, 0.9, 0.0);
                                if (m.length() > 0.25) {
                                    if (a.t % 3 == 0) {
                                        CineFX.shock(q, m, 1.5F, 7, 16777215, 14542574);
                                    }

                                    for (int i = 0; i < CineFX.amount(3.0); i++) {
                                        CineFX.puff(q.add(CineFX.ball().scale(0.4)), m.scale(0.1), 0.35F, 0.05F, 16, 15262940, 0.45F);
                                    }
                                }
                            }

                            return false;
                        }
                    } else {
                        return true;
                    }
                });
            } else {
                clear();
            }
        }
    }

    @SubscribeEvent
    public static void paint(Post e) {
        if (MC.player != null && !MC.options.hideGui && (cue >= 0 || wordAt >= 0)) {
            GuiGraphics g = e.getGuiGraphics();
            int w = g.guiWidth();
            int h = g.guiHeight();
            float partial = e.getPartialTick();
            Font f = MC.font;
            if (cue >= 0) {
                boolean scene = held;
                String guard = Client.name(Denji.Key.GUARD);
                String dodge = Client.name(Denji.Key.DODGE);
                Component line = scene
                    ? Component.literal("[" + guard + "] ")
                        .append(Component.translatable("duel.denji.deflect"))
                        .append("   [" + dodge + "] ")
                        .append(Component.translatable("duel.denji.slip"))
                    : Component.literal("[" + dodge + "] ").append(Component.translatable(falling ? "duel.denji.land" : "duel.denji.rise"));
                int y = Math.round((float)h * 0.7F);
                int cx = w / 2;
                int half = f.width(line) / 2 + 8;
                float left = 1.0F - ((float)cue + partial) / (float)cueLen;
                int color = scene ? -8054 : (falling ? -4668212 : -4197121);
                g.fill(cx - half, y - 5, cx + half, y + 13, -1609954544);
                g.drawString(f, line, cx - half + 8, y, color, true);
                if (!falling) {
                    int bar = Math.round((float)(half - 1) * Mth.clamp(left, 0.0F, 1.0F));
                    g.fill(cx - bar, y + 14, cx + bar, y + 16, color);
                }
            }

            if (wordAt >= 0) {
                String s = Component.translatable(word).getString();
                float t = (float)wordAt + partial;
                float in = IchigoFX.ease(Math.min(1.0F, t / 4.0F));
                float out = Mth.clamp((24.0F - t) / 7.0F, 0.0F, 1.0F);
                int a = (int)(255.0F * out);
                if (a < 8) {
                    return;
                }

                float scale = 1.9F + 1.2F * (1.0F - in);
                PoseStack m = g.pose();
                m.pushPose();
                m.translate((float)w / 2.0F, (float)h * 0.27F, 0.0F);
                m.scale(scale, scale, 1.0F);
                g.drawString(f, s, -f.width(s) / 2, 0, a << 24 | wordColor, true);
                m.popPose();
            }
        }
    }

    private static final class Act {
        String clip;
        String during;
        int what;
        int t;
        int life;
        Vec3 way = Vec3.ZERO;

        private Act() {
        }
    }
}
