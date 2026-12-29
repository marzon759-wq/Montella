package dev.rev.denji;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Vector4f;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
public final class Cinema {
    static final Minecraft MC = Minecraft.getInstance();
    static final List<Cinema.Play> PLAYS = new ArrayList<>();
    static KeyMapping toggle;
    static boolean film = true;
    static final Field DETACHED = ObfuscationReflectionHelper.findField(Camera.class, "detached");
    static final Method MOVE = ObfuscationReflectionHelper.findMethod(Camera.class, "setPosition", new Class[]{Vec3.class});
    static final Method TURN = ObfuscationReflectionHelper.findMethod(Camera.class, "setRotation", new Class[]{float.class, float.class});
    static float bars;
    static float shake;
    static float shakeDecay = 0.86F;
    static int invert;
    static int invertLen;
    static int title = -1;
    static float white;
    static Component name = Component.empty();
    static int tint = 16777215;
    static Cinema.Shot last;
    static Cinema.Play lastPlay;
    static Cinema.Rite rite;
    static int lastRite = -1000;
    static int clock;
    static final List<Cinema.Rite> others = new ArrayList<>();
    static boolean bare;
    static boolean lit;
    static Cinema.Shot current;
    static float beside;
    static float sideNow = 1.0F;
    static float roomNow = 1.0F;
    static double heading = Double.NaN;
    static int sideWish = 1;
    static int sideAge;
    static long lastFrame;
    static float lift;
    static float climb;
    static Vec3 pivot;
    static float markX = 0.5F;
    static float markY = 0.5F;
    static boolean marked;

    Cinema() {
    }

    static LivingEntity entity(int id) {
        return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity e ? e : null;
    }

    static Cinema.Play playing(Entity e) {
        for (Cinema.Play p : PLAYS) {
            if (p.t >= 0 && (p.scene.actor() == e.getId() || p.scene.victim() == e.getId())) {
                return p;
            }
        }

        return null;
    }

    static boolean stars(Entity e) {
        return !PLAYS.isEmpty() && playing(e) != null;
    }

    static Cinema.Play mine() {
        return !PLAYS.isEmpty() && MC.player != null ? playing(MC.player) : null;
    }

    static boolean filming() {
        Cinema.Play p = mine();
        return film && p == null && rite != null && rite.film;
    }

    static boolean riting() {
        return rite != null && rite.film;
    }

    static void rite(Denji.State s) {
        if (!Sung.is(s.form())) {
            if (!Jin.is(s.form())) {
                if (s.age() == 0
                    && MC.level != null
                    && MC.player != null
                    && (s.move() == Denji.Move.SHIFT || s.move() == Denji.Move.TRANSFORM || s.move() == Denji.Move.AWAKEN)) {
                    LivingEntity e = entity(s.entity());
                    if (e != null && !stars(e)) {
                        Cinema.Rite r = new Cinema.Rite();
                        r.who = s.entity();
                        r.form = s.move() == Denji.Move.SHIFT ? s.target() : (s.move() == Denji.Move.AWAKEN ? 3 : 2);
                        r.reveal = s.move() == Denji.Move.SHIFT ? Release.reveal(s.target()) : (s.move() == Denji.Move.AWAKEN ? 17 : 30);
                        r.length = LuffyView.duration((s.move() == Denji.Move.SHIFT ? Release.length(s.target()) : s.move().length) + 30, r.form);
                        r.yaw = e.yBodyRot;
                        boolean me = e == MC.player;
                        boolean grand = clock - lastRite > 160;
                        CineFX.gather(e, r.form, r.reveal, grand ? 1.0F : 0.6F);
                        if (!me) {
                            others.add(r);
                        } else {
                            r.film = grand && !e.isPassenger();
                            if (grand) {
                                lastRite = clock;
                            }

                            if (r.film) {
                                CineFX.darken(0.62F, r.reveal, r.form);
                            }

                            rite = r;
                        }
                    }
                }
            }
        }
    }

    static boolean turn(Cinema.Rite r) {
        LivingEntity e = entity(r.who);
        if (e != null && e.isAlive() && !stars(e) && ++r.t < r.length) {
            if (r.t == r.reveal) {
                CineFX.reveal(e, r.form, r.film ? 1.0F : 0.6F);
                if (e == MC.player) {
                    quake(r.film ? 1.6F : 0.7F, 20);
                    if (flashes()) {
                        white = Math.max(white, r.film ? 0.8F : 0.25F);
                    }
                }
            }

            if (r.film) {
                Options o = MC.options;
                boolean away = e.hurtTime > 0
                    || r.t > r.length - 28
                        && (
                            o.keyUp.isDown()
                                || o.keyDown.isDown()
                                || o.keyLeft.isDown()
                                || o.keyRight.isDown()
                                || o.keyJump.isDown()
                                || o.keyAttack.isDown()
                        );
                if (away) {
                    r.film = false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    static Cinema.Shot shoot(Cinema.Rite r, float partial) {
        if (Luffy.is(r.form)) {
            return LuffyView.scene(r, partial);
        } else {
            LivingEntity e = entity(r.who);
            if (e == null) {
                return null;
            } else {
                float t = (float)(r.t - 1) + partial;
                float a;
                float d;
                float h;
                float look;
                float fov;
                if (t < (float)r.reveal) {
                    float k = Mth.clamp(t / (float)r.reveal, 0.0F, 1.0F);
                    float s = k * k * (3.0F - 2.0F * k);
                    a = Mth.lerp(s, 62.0F, 14.0F);
                    d = Mth.lerp(s, 4.4F, 1.75F);
                    h = Mth.lerp(s, -0.9F, 0.05F);
                    look = Mth.lerp(s, 1.0F, 1.55F);
                    fov = Mth.lerp(s, 74.0F, 48.0F);
                } else {
                    float k = Mth.clamp((t - (float)r.reveal) / (float)(r.length - r.reveal), 0.0F, 1.0F);
                    float s = 1.0F - (float)Math.pow((double)(1.0F - k), 3.0);
                    a = Mth.lerp(k, 14.0F, -66.0F) - 10.0F * s;
                    d = Mth.lerp(s, 2.6F, 5.4F);
                    h = Mth.lerp(s, -0.7F, 0.9F);
                    look = 1.2F;
                    fov = Mth.lerp(s, 92.0F, 66.0F);
                }

                Vec3 f = e.getPosition(partial).add(0.0, (double)(look * e.getBbHeight()) / 1.8 * (r.form == 3 && t > (float)r.reveal ? 1.2 : 1.0), 0.0);
                double q = Math.toRadians((double)(r.yaw + a));
                Vec3 at = f.add(-Math.sin(q) * (double)d, (double)h, Math.cos(q) * (double)d);
                double room = clear(f, at);
                if (room < 1.0) {
                    at = f.lerp(at, Math.max(0.2, room - 0.08));
                }

                Vec3 w = f.subtract(at);
                return new Cinema.Shot(
                    at,
                    (float)Math.toDegrees(Math.atan2(-w.x, w.z)),
                    (float)(-Math.toDegrees(Math.atan2(w.y, w.horizontalDistance()))),
                    t < (float)r.reveal ? -4.0F : 0.0F,
                    fov
                );
            }
        }
    }

    static float strength() {
        return ((Double)MC.options.screenEffectScale().get()).floatValue();
    }

    static void frame(Vec3 at) {
        if (flashes() && MC.player != null && MC.player.position().distanceToSqr(at) < 196.0) {
            invertLen = 2;
            invert = 2;
        }
    }

    static boolean flashes() {
        return strength() > 0.01F && !(Boolean)MC.options.hideLightningFlash().get();
    }

    static void receive(Saga.Scene s) {
        if (MC.level != null) {
            PLAYS.removeIf(p -> p.scene.actor() == s.actor() || p.scene.victim() == s.victim());
            PLAYS.add(new Cinema.Play(s));
        }
    }

    static void stop(int actor, boolean complete) {
        PLAYS.removeIf(p -> p.scene.actor() == actor && (!complete || Saga.hold == null && p.script.length - p.t >= 30));
    }

    static void clear() {
        PLAYS.clear();
        others.clear();
        rite = null;
        DuelFX.clear();
        white = 0.0F;
        shake = 0.0F;
        bars = 0.0F;
        invert = 0;
        title = -1;
        last = null;
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void tag(RenderNameTagEvent e) {
        if (e.getEntity() instanceof LivingEntity l && stars(l)) {
            e.setResult(Result.DENY);
        }
    }

    @SubscribeEvent
    public static void veil(RenderBlockScreenEffectEvent e) {
        if (mine() != null || filming()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent e) {
        if (e.phase == Phase.END) {
            if (MC.level == null) {
                if (!PLAYS.isEmpty()) {
                    clear();
                }

                CineFX.clear();
            } else {
                if (toggle != null) {
                    while (toggle.consumeClick()) {
                        film = !film;
                        if (MC.player != null) {
                            MC.player.displayClientMessage(Component.translatable(film ? "cinema.denji.on" : "cinema.denji.off"), true);
                        }
                    }
                }

                if (!MC.isPaused()) {
                    clock++;
                    if (rite != null && !turn(rite)) {
                        rite = null;
                    }

                    others.removeIf(r -> !turn(r));
                    shake = shake * shakeDecay;
                    if (shake < 0.01F) {
                        shake = 0.0F;
                    }

                    white = Math.max(0.0F, white - 0.16F);
                    if (invert > 0) {
                        invert--;
                    }

                    if (title >= 0 && ++title > 62) {
                        title = -1;
                    }

                    bars = Mth.clamp(bars + (filming() ? 0.14F : -0.1F), 0.0F, 1.0F);

                    for (Cinema.Play p : List.copyOf(PLAYS)) {
                        if (++p.t >= p.script.length + 4) {
                            PLAYS.remove(p);
                        } else if (p.t < p.script.length) {
                            step(p);
                            if (Saga.hold == null && MC.level.getGameTime() - p.scene.since() - (long)p.t > 6L && p.t + 1 < p.script.length) {
                                p.t++;
                                step(p);
                            }
                        }
                    }

                    CineFX.tick();
                    WangFX.tick();
                }
            }
        }
    }

    static void step(Cinema.Play p) {
        LivingEntity a = p.actor();
        LivingEntity v = p.victim();
        Script.Cut c = p.cut();
        double sank = p.sink;
        p.sink = Script.sink(MC.level, p.cut(), p.script.form, p.actorAt((float)p.t), sank);
        Vec3 a1 = p.actorAt((float)p.t).add(0.0, -p.sink, 0.0);
        Vec3 a0 = p.actorAt((float)(p.t - 1)).add(0.0, -sank, 0.0);
        Vec3 v1 = p.victimAt((float)p.t);
        Vec3 v0 = p.victimAt((float)(p.t - 1));
        if (a != null) {
            ride(a, a0, a1, p.yaw(a1, v1, c.turn), p.t == c.start);
        }

        if (v != null) {
            ride(v, v0, v1, p.yaw(v1, a1, 0.0F), p.t == c.start);
            v.deathTime = 0;
        }

        while (p.cursor < p.script.events.size() && p.script.events.get(p.cursor).t() <= p.t) {
            Script.Ev ev = p.script.events.get(p.cursor++);
            if (ev.t() >= p.t - 3) {
                Vec3 body = v1.add(0.0, v == null ? 1.0 : (double)v.getBbHeight() * 0.55, 0.0);
                screen(p, ev);
                CineFX.event(
                    p,
                    ev,
                    a1,
                    body,
                    ev.at() == null
                        ? (ev.kind() != Script.Kind.VANISH && ev.kind() != Script.Kind.AURA ? body : a1.add(0.0, 1.0, 0.0))
                        : p.ground.pos(ev.at())
                );
            }
        }

        CineFX.accompany(p, c, a1, v0, v1);
    }

    static void ride(LivingEntity e, Vec3 from, Vec3 to, float yaw, boolean cutHere) {
        e.setPos(to.x, to.y, to.z);
        e.xo = e.xOld = from.x;
        e.yo = e.yOld = from.y;
        e.zo = e.zOld = from.z;
        e.setDeltaMovement(Vec3.ZERO);
        e.fallDistance = 0.0F;
        float back = cutHere ? yaw : yaw - Mth.wrapDegrees(yaw - e.yBodyRot);
        e.yBodyRot = yaw;
        e.yBodyRotO = back;
        e.yHeadRot = yaw;
        e.yHeadRotO = back;
        e.setYRot(yaw);
        e.yRotO = back;
        e.setXRot(0.0F);
        e.xRotO = 0.0F;
    }

    static void screen(Cinema.Play p, Script.Ev e) {
        boolean in = p == mine();
        float near = in
            ? 1.0F
            : (MC.player == null ? 0.0F : (float)Mth.clamp(1.0 - MC.player.position().distanceTo(p.victimAt((float)p.t)) / 40.0, 0.0, 1.0) * 0.5F);
        switch (e.kind()) {
            case RUMBLE:
                quake(e.power() * near, e.arg());
                break;
            case INVERT:
                if (in && flashes()) {
                    invert = invertLen = Math.min(p.t >= p.script.fatal() - 1 ? 3 : 2, e.arg());
                }
                break;
            case WHITE:
                if (in && flashes()) {
                    white = Math.max(white, e.power() * (p.script.kind == 0 ? 0.34F : 0.8F));
                }
                break;
            case TITLE:
                if (in && p.scene.kind() == 0 && Finale.has(p.scene.form())) {
                    name = Component.translatable("finale.denji." + p.scene.form());
                    tint = p.color;
                    title = 0;
                }
        }
    }

    static void quake(float power, int ticks) {
        if (!(power < 0.02F)) {
            if (power >= shake) {
                shake = power;
                shakeDecay = (float)Math.pow(0.16, 1.0 / (double)Math.max(2, ticks));
            }
        }
    }

    static ItemStack prop(LivingEntity e, ItemStack held) {
        Cinema.Play p = PLAYS.isEmpty() ? null : playing(e);
        if (p != null && p.scene.form() == 1 && p.scene.actor() == e.getId() && p.cut().clip != null && p.cut().clip.endsWith("c_1_chop")) {
            return p.cut().from < 7.0F ? new ItemStack(Items.IRON_AXE) : ItemStack.EMPTY;
        } else {
            return held;
        }
    }

    static String clip(LivingEntity e) {
        Cinema.Play p = PLAYS.isEmpty() ? null : playing(e);
        bare = p != null && p.scene.actor() == e.getId() && p.cut().bare;
        if (p == null) {
            return DuelFX.clip(e);
        } else {
            Script.Cut c = p.cut();
            if (p.scene.actor() == e.getId()) {
                return c.clip;
            } else {
                return switch (c.pose) {
                    case STAND -> Math.abs(p.victimAt((float)p.t).distanceToSqr(p.victimAt((float)(p.t - 1)))) > 0.01 ? "c_charge_in" : "";
                    case KNEEL -> "c_kneel";
                    case HURT, SLUMP -> "c_struck";
                    case HELD, RISE -> "c_held";
                    case LIE -> "c_lie";
                    default -> "c_flail";
                };
            }
        }
    }

    static float age(LivingEntity e, float partial) {
        Cinema.Play p = playing(e);
        if (p == null) {
            return DuelFX.age(e, partial);
        } else {
            return p.scene.actor() == e.getId() ? Script.age(p.cut(), (float)(p.t - 1) + partial) : ((float)p.t + partial) % 19.9F;
        }
    }

    static boolean hidden(LivingEntity e) {
        Cinema.Play p = PLAYS.isEmpty() ? null : playing(e);
        return p != null && p.scene.actor() == e.getId() && p.cut().hidden;
    }

    static float bend(Script.Cut c, float t) {
        float k = (float)Script.phase(c, t);

        return switch (c.pose) {
            case STAND -> 0.0F;
            case KNEEL -> 0.0F;
            case HURT -> -20.0F;
            case SLUMP -> 26.0F;
            case HELD -> 9.0F;
            case RISE -> 40.0F;
            case LIE -> 88.0F;
            case FLY -> 76.0F;
            case TUMBLE -> 40.0F + c.spin * 360.0F * k;
            case FALL -> 118.0F;
        };
    }

    static void pose(LivingEntity e, PoseStack s, float partial) {
        Cinema.Play p = PLAYS.isEmpty() ? null : playing(e);
        if (p == null) {
            DuelFX.pose(e, s, partial);
        } else {
            Script.Cut c = p.cut();
            float t = (float)(p.t - 1) + partial;
            float turn = 180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
            float y = 0.0F;
            float z = 0.0F;
            float x;
            if (p.scene.actor() == e.getId()) {
                x = -c.tilt;
                if (x == 0.0F) {
                    return;
                }
            } else {
                x = bend(c, t);
                int i = p.script.cuts.indexOf(c);
                float into = Mth.clamp((t - (float)c.start) / 3.0F, 0.0F, 1.0F);
                if (i > 0 && into < 1.0F) {
                    x = Mth.rotLerp(into, bend(p.script.cuts.get(i - 1), (float)c.start), x);
                }

                if (c.pose == Script.Pose.FALL) {
                    y = c.spin * 360.0F * (float)Script.phase(c, t);
                }

                if (c.pose == Script.Pose.HELD || c.pose == Script.Pose.HURT) {
                    z = 5.0F * Mth.sin(((float)p.t + partial) * 0.55F);
                    if (c.pose == Script.Pose.HURT) {
                        s.translate(
                            0.045 * (double)Mth.sin(((float)p.t + partial) * 9.0F), 0.0, 0.045 * (double)Mth.cos(((float)p.t + partial) * 7.0F)
                        );
                    }
                }
            }

            double h = (double)e.getBbHeight() * 0.5;
            boolean body = p.scene.actor() != e.getId();
            double low = !body ? 0.0 : (c.pose == Script.Pose.LIE ? h - (double)e.getBbWidth() * 0.35 : 0.0);
            if (body && c.pose == Script.Pose.KNEEL && !(e instanceof Player) && !(e instanceof Rival) && !(e instanceof Ally)) {
                low = (double)e.getBbHeight() * 0.2;
                x = 22.0F;
            }

            s.translate(0.0, h - low, 0.0);
            s.mulPose(Axis.YP.rotationDegrees(turn));
            s.mulPose(Axis.XP.rotationDegrees(x));
            s.mulPose(Axis.YP.rotationDegrees(y));
            s.mulPose(Axis.ZP.rotationDegrees(z));
            s.mulPose(Axis.YP.rotationDegrees(-turn));
            s.translate(0.0, -h, 0.0);
        }
    }

    static int light(LivingEntity e, int packed) {
        if (!stars(e)) {
            return packed;
        } else {
            int block = LightTexture.block(packed);
            int sky = LightTexture.sky(packed);
            return LightTexture.pack(Math.max(block, 11), sky);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void before(Pre<?, ?> e) {
        LivingEntity who = e.getEntity();
        if (!stars(who)) {
            if (current != null && mine() != null && filming() && who.getBoundingBox().inflate(2.5).contains(current.at)) {
                e.setCanceled(true);
            }
        } else {
            int light = light(who, e.getPackedLight());
            if (light != e.getPackedLight() && !lit) {
                lit = true;

                try {
                    e.getRenderer().render(who, who.getYRot(), e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), light);
                } finally {
                    lit = false;
                }

                e.setCanceled(true);
            } else {
                e.getPoseStack().pushPose();
                pose(who, e.getPoseStack(), e.getPartialTick());
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void after(Post<?, ?> e) {
        if (stars(e.getEntity())) {
            e.getPoseStack().popPose();
        }
    }

    static Vec3 around(Cinema.Play p, Vec3 focus, float deg, float dist, float high) {
        Vec3 d = p.ground.dir();
        double r = Math.toRadians((double)deg);
        double f = Math.cos(r) * (double)dist;
        double s = Math.sin(r) * (double)dist;
        return focus.add(d.x * f - d.z * s, (double)high, d.z * f + d.x * s);
    }

    static double clear(Vec3 from, Vec3 to) {
        double len = from.distanceTo(to);
        if (len < 0.05) {
            return 1.0;
        } else {
            BlockHitResult hit = MC.level.clip(new ClipContext(from, to, Block.VISUAL, Fluid.NONE, MC.player));
            return hit.getType() == Type.MISS ? 1.0 : from.distanceTo(hit.getLocation()) / len;
        }
    }

    static Vec3 focus(Cinema.Play p, Script.Cut c, double k) {
        Vec3 a = p.ground.along(c.actor, k);
        Vec3 v = p.ground.along(c.victim, k);
        return a.lerp(v, (double)c.cam.mix).add(0.0, (double)c.cam.look, 0.0);
    }

    static float[] view(Cinema.Play p, Script.Cut c) {
        return p.views
            .computeIfAbsent(
                c,
                x -> {
                    float[] best = new float[]{0.0F, 1.0F};
                    double most = -1.0;

                    for (float[] o : new float[][]{
                        {0.0F, 1.0F},
                        {0.0F, -1.0F},
                        {0.0F, 1.0F, 0.8F},
                        {22.0F, 1.0F},
                        {-22.0F, 1.0F},
                        {35.0F, 1.0F},
                        {-35.0F, 1.0F},
                        {35.0F, -1.0F},
                        {-35.0F, -1.0F},
                        {75.0F, 1.0F},
                        {-75.0F, 1.0F},
                        {0.0F, 1.0F, 2.5F},
                        {0.0F, -1.0F, 2.5F},
                        {60.0F, 1.0F, 2.5F},
                        {-60.0F, 1.0F, 2.5F},
                        {0.0F, 1.0F, 5.0F},
                        {90.0F, 1.0F, 5.0F},
                        {-90.0F, 1.0F, 5.0F},
                        {180.0F, 1.0F, 5.0F},
                        {0.0F, 1.0F, 9.0F}
                    }) {
                        double room = 0.0;

                        for (double k : new double[]{0.02, 0.5, 0.98}) {
                            Vec3 f = focus(p, c, k);
                            Vec3 still = c.cam.mode == 0 ? f : focus(p, c, c.cam.mode == 1 ? 0.0 : 1.0);
                            float a = (Mth.lerp((float)k, c.cam.a0, c.cam.a1) + o[0]) * o[1];
                            Vec3 eye = around(
                                p,
                                still,
                                a,
                                Mth.lerp((float)k, c.cam.d0, c.cam.d1) * bulk(p, c),
                                Mth.lerp((float)k, c.cam.h0, c.cam.h1) + (o.length > 2 ? o[2] : 0.0F)
                            );
                            room += Math.min(1.0, clear(f, eye)) - crowded(p, c, k, f, eye);
                        }

                        if (o.length > 2) {
                            room -= 0.3 * (double)o[2];
                        }

                        if (room > most + 0.12) {
                            most = room;
                            best = o;
                        }
                    }

                    return best;
                }
            );
    }

    static double crowded(Cinema.Play p, Script.Cut c, double k, Vec3 focus, Vec3 eye) {
        double bad = 0.0;
        Vec3 in = focus.subtract(eye).normalize();

        for (int i = 0; i < 3; i++) {
            if (!MC.level.getBlockState(BlockPos.containing(eye.add(in.scale((double)i * 0.8)))).isAir()) {
                bad += 0.35;
                break;
            }
        }

        Vec3 wide = in.cross(new Vec3(0.0, 1.0, 0.0));
        if (wide.lengthSqr() > 0.01) {
            wide = wide.normalize();
            Vec3 tall = wide.cross(in);
            double far = Math.min(4.0, eye.distanceTo(focus) * 0.7);

            for (int ix = 0; ix < 4; ix++) {
                Vec3 corner = in.add(wide.scale(ix % 2 == 0 ? 0.75 : -0.75)).add(tall.scale(ix < 2 ? 0.3 : -0.25)).scale(far);
                if (clear(eye, eye.add(corner)) < 1.0) {
                    bad += ix < 2 ? 0.22 : 0.14;
                }
            }
        }

        for (LivingEntity e : new LivingEntity[]{p.actor(), p.victim()}) {
            boolean actor = e == p.actor();
            if (e != null && (!actor || !c.hidden)) {
                Vec3 at = p.ground.along(actor ? c.actor : c.victim, k);
                double w = (double)e.getBbWidth() * 0.5;
                AABB box = new AABB(at.x - w, at.y, at.z - w, at.x + w, at.y + (double)e.getBbHeight(), at.z + w);
                if (box.inflate(0.55).contains(eye)) {
                    bad += 0.9;
                } else if ((actor ? (double)c.cam.mix > 0.7 : (double)c.cam.mix < 0.3) && box.clip(eye, focus).isPresent()) {
                    bad += 0.45;
                }
            }
        }

        return bad;
    }

    static float bulk(Cinema.Play p, Script.Cut c) {
        LivingEntity v = p.victim();
        int f = p.script.form;
        float wide = f != 3 && f != 47 ? (f == 48 ? 1.4F : 1.0F) : 1.2F;
        float near = Mth.clamp(c.cam.mix * 2.5F, 0.0F, 1.0F);
        return v == null ? wide : wide * Mth.lerp(near, 1.0F, Mth.clamp(0.55F + 0.25F * Math.max(v.getBbHeight(), v.getBbWidth() * 1.7F), 1.0F, 1.75F));
    }

    static Vec3 open(Vec3 at) {
        for (int i = 0; i < 14; i++) {
            BlockPos q = BlockPos.containing(at);
            if (!MC.level.getBlockState(q).isViewBlocking(MC.level, q)) {
                return at;
            }

            at = new Vec3(at.x, (double)q.getY() + 1.25, at.z);
        }

        return at;
    }

    static Cinema.Shot shoot(Cinema.Play p, float partial) {
        Script.Cut c = p.cut();
        Script.Cam cam = c.cam;
        float t = Math.max((float)(p.t - 1) + partial, (float)c.start);
        double k = Script.phase(c, t);
        float e = (float)Script.ease(Script.Ease.IO, k);
        Vec3 f = focus(p, c, k);
        Vec3 still = cam.mode == 0 ? f : focus(p, c, cam.mode == 1 ? 0.0 : 1.0);
        float[] o = view(p, c);
        Vec3 at = around(
            p,
            still,
            (Mth.lerp(e, cam.a0, cam.a1) + o[0]) * o[1],
            Mth.lerp(e, cam.d0, cam.d1) * bulk(p, c),
            Mth.lerp(e, cam.h0, cam.h1) + (o.length > 2 ? o[2] : 0.0F)
        );
        if (cam.mode == 0) {
            double room = clear(f, at);
            if (room < 1.0) {
                at = f.lerp(at, Math.max(0.18, room - 0.08));
            }
        } else {
            double room = clear(still, at);
            if (room < 1.0) {
                at = still.lerp(at, Math.max(0.3, room - 0.08));
            }
        }

        at = open(at);
        Vec3 d = f.subtract(at);
        float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float)(-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        return new Cinema.Shot(at, yaw, pitch, Mth.lerp(e, cam.r0, cam.r1) * o[1], 68.0F * Mth.lerp(e, cam.fov0, cam.fov1));
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void camera(ComputeCameraAngles e) {
        Cinema.Play p = filming() ? mine() : null;
        float partial = (float)e.getPartialTick();
        if (p == null && filming()) {
            Cinema.Shot s = shoot(rite, partial);
            if (s != null) {
                if (last == null) {
                    last = new Cinema.Shot(
                        e.getCamera().getPosition(), e.getYaw(), e.getPitch(), 0.0F, (float)((Integer)MC.options.fov().get()).intValue()
                    );
                }

                float in = Mth.clamp(((float)(rite.t - 1) + partial) / 7.0F, 0.0F, 1.0F);
                float out = Mth.clamp(((float)(rite.length - rite.t + 1) - partial) / 8.0F, 0.0F, 1.0F);
                in = in * in * (3.0F - 2.0F * in);
                out = out * out * (3.0F - 2.0F * out);
                Cinema.Shot home = out < 1.0F
                    ? new Cinema.Shot(
                        e.getCamera().getPosition(), e.getYaw(), e.getPitch(), 0.0F, (float)((Integer)MC.options.fov().get()).intValue()
                    )
                    : last;
                float k = out < 1.0F ? out : in;
                aim(
                    e,
                    new Cinema.Shot(
                        home.at.lerp(s.at, (double)k),
                        Mth.rotLerp(k, home.yaw, s.yaw),
                        Mth.lerp(k, home.pitch, s.pitch),
                        s.roll * k,
                        Mth.lerp(k, home.fov, s.fov)
                    ),
                    (float)rite.t + partial
                );
            }
        } else if (p == null) {
            current = null;
            last = null;
            lastPlay = null;
            shoulder(e, partial);
            LuffyView.follow(e, partial);
            float s = shake * strength();
            if (s > 0.0F && MC.player != null) {
                float n = (float)MC.player.tickCount + partial;
                e.setRoll(e.getRoll() + 1.1F * s * noise(n * 1.3F, 1));
                e.setPitch(e.getPitch() + 0.9F * s * noise(n * 1.5F, 2));
                e.setYaw(e.getYaw() + 0.7F * s * noise(n * 1.4F, 3));
            }
        } else {
            Cinema.Shot s = shoot(p, partial);
            Script.Cut c = p.cut();
            float into = Mth.clamp(((float)(p.t - 1) + partial - (float)c.start) / (float)(c.cam.flow ? 6 : 1), 0.0F, 1.0F);
            if (lastPlay != p) {
                lastPlay = p;
                last = new Cinema.Shot(
                    e.getCamera().getPosition(), e.getYaw(), e.getPitch(), 0.0F, (float)((Integer)MC.options.fov().get()).intValue()
                );
            }

            if (c.cam.flow && into < 1.0F && last != null) {
                float k = into * into * (3.0F - 2.0F * into);
                s = new Cinema.Shot(
                    last.at.lerp(s.at, (double)k),
                    Mth.rotLerp(k, last.yaw, s.yaw),
                    Mth.lerp(k, last.pitch, s.pitch),
                    s.roll * k,
                    Mth.lerp(k, last.fov, s.fov)
                );
            }

            aim(e, s, (float)p.t + partial);
        }
    }

    static boolean shouldering() {
        return beside > 0.3F;
    }

    static double sight(Vec3 eye, Vec3 foe, double yaw, double side, double back, double high) {
        Vec3 q = eye.add(-Math.cos(yaw) * side - -Math.sin(yaw) * back, high, -Math.sin(yaw) * side - Math.cos(yaw) * back);
        return clear(eye, q) + 0.6 * clear(q, foe);
    }

    static void shoulder(ComputeCameraAngles e, float partial) {
        long now = Util.getNanos();
        float dt = Mth.clamp((float)(now - lastFrame) / 1.0E9F, 0.001F, 0.1F);
        lastFrame = now;
        LocalPlayer me = MC.player;
        if (me != null && MC.level != null) {
            Cinema.Play p = mine();
            LivingEntity foe = p == null ? TargetLock.watched() : (p.scene.actor() == me.getId() ? p.victim() : p.actor());
            CameraType view = MC.options.getCameraType();
            boolean own = view == CameraType.THIRD_PERSON_BACK;
            boolean want = foe != null && MC.getCameraEntity() == me && !me.isSleeping() && (own || p != null && view != CameraType.THIRD_PERSON_FRONT);
            beside = want ? Math.min(1.0F, beside + dt * (float)(p != null ? 7 : 4)) : (own ? Math.max(0.0F, beside - dt * 4.0F) : 0.0F);
            if (beside <= 0.0F) {
                heading = Double.NaN;
                marked = false;
                pivot = null;
                climb = 0.0F;
                lift = 0.0F;
            } else {
                Vec3 eye = me.getEyePosition(partial);
                Vec3 body = foe == null
                    ? eye.add(me.getViewVector(partial).scale(6.0))
                    : foe.getPosition(partial).add(0.0, (double)foe.getBbHeight() * 0.6, 0.0);
                double apart = 0.0;
                if (p != null && foe != null) {
                    Vec3 mid = eye.lerp(body, 0.5);
                    apart = eye.distanceTo(body);
                    pivot = pivot == null ? eye : pivot.lerp(mid, 1.0 - Math.exp((double)(-dt * 9.0F)));
                    eye = pivot;
                } else if (pivot != null) {
                    pivot = pivot.lerp(eye, 1.0 - Math.exp((double)(-dt * 9.0F)));
                    if (pivot.distanceToSqr(eye) < 0.01) {
                        pivot = null;
                    } else {
                        eye = pivot;
                    }
                }

                Vec3 d = body.subtract(eye);
                double flat = d.horizontalDistance();
                double to = p == null
                    ? Math.atan2(-d.x, d.z)
                    : Math.toRadians((double)(p.scene.yaw() + (float)(p.scene.actor() == me.getId() ? 0 : 180)));
                if (Double.isNaN(heading)) {
                    heading = Math.toRadians((double)me.getViewYRot(partial));
                }

                if (flat > 0.55 || p != null) {
                    double off = Mth.wrapDegrees(Math.toDegrees(to - heading));
                    heading = heading + Math.toRadians(off) * (1.0 - Math.exp((double)(-dt) * (p != null ? 5.5 : 10.0)));
                }

                double close = Mth.clamp((7.0 - flat) / 5.5, 0.0, 1.0);
                double far = Math.min(7.0, apart) * 0.32;
                double side = p != null ? 2.7 + far * 0.5 : Mth.lerp(close, 1.25, 2.25);
                double back = p != null ? 3.0 + far : Mth.lerp(close, 3.1, 3.3);
                int kind = Client.form(me.getId());
                if (kind == 3 || kind >= 46 && kind <= 49) {
                    double more = kind != 47 && kind != 48 ? 0.5 : 1.35;
                    side += more;
                    back += more * 0.8;
                }

                double high = (p != null ? 0.45 : Mth.lerp(close, 0.42, 0.7) - Mth.clamp(d.y * 0.18, -1.2, 0.9)) + (double)lift;
                if (++sideAge > 12) {
                    double here = sight(eye, body, heading, side * (double)sideWish, back, high);
                    double there = sight(eye, body, heading, -side * (double)sideWish, back, high);
                    if (there > here + 0.3) {
                        sideWish = -sideWish;
                        sideAge = -40;
                    }
                }

                sideNow = sideNow + ((float)sideWish - sideNow) * (1.0F - (float)Math.exp((double)(-dt * 5.0F)));
                double fx = -Math.sin(heading);
                double fz = Math.cos(heading);
                double rx = -Math.cos(heading);
                double rz = -Math.sin(heading);
                double best = -1.0;
                double up = 0.0;

                for (double c = 0.0; c <= 2.8; c += 0.7) {
                    double free = clear(eye, eye.add(rx * side * (double)sideNow - fx * back, high + c, rz * side * (double)sideNow - fz * back))
                        - c * 0.06;
                    if (free > best + 0.05) {
                        best = free;
                        up = c;
                    }
                }

                climb = climb + ((float)up - climb) * (1.0F - (float)Math.exp((double)(-dt * 6.0F)));
                high += (double)climb;
                Vec3 arm = new Vec3(rx * side * (double)sideNow - fx * back, high, rz * side * (double)sideNow - fz * back);
                double room = 1.0;

                for (int i = 0; i < 5; i++) {
                    Vec3 o = i == 4 ? Vec3.ZERO : new Vec3((i & 1) == 0 ? 0.12 : -0.12, i < 2 ? 0.12 : -0.12, i != 0 && i != 3 ? -0.12 : 0.12);
                    room = Math.min(room, clear(eye.add(o), eye.add(o).add(arm)));
                }

                room = Math.max(0.12, room - (room < 1.0 ? 0.06 : 0.0));
                roomNow = room < (double)roomNow ? (float)room : roomNow + (float)(room - (double)roomNow) * (1.0F - (float)Math.exp((double)(-dt * 4.0F)));
                Vec3 at = eye.add(arm.scale((double)roomNow));
                Vec3 look = p != null ? eye.add(0.0, -0.2, 0.0) : eye.add(0.0, -0.25, 0.0).lerp(body, flat < 0.55 ? 0.5 : 0.62);
                if (p != null) {
                    body = look;
                }

                boolean weeds = false;
                Vec3 ahead = look.subtract(at).normalize();

                for (int i = 0; i < 6; i++) {
                    BlockPos cell = BlockPos.containing(at.add(ahead.scale((double)i * 0.7)).add(0.0, -0.3, 0.0));
                    BlockState plant = MC.level.getBlockState(cell);
                    weeds |= !plant.isAir() && plant.getFluidState().isEmpty() && plant.getCollisionShape(MC.level, cell).isEmpty();
                }

                lift = weeds ? Math.min(1.7F, lift + dt * 5.0F) : Math.max(0.0F, lift - dt * 0.6F);
                Vec3 q = look.subtract(at);
                Vec3 w = body.subtract(at);
                float yaw = Mth.rotLerp(
                    0.45F, (float)Math.toDegrees(Math.atan2(-q.x, q.z)), (float)Math.toDegrees(Math.atan2(-w.x, w.z))
                );
                float pitch = (float)(-Math.toDegrees(Math.atan2(q.y, q.horizontalDistance())));
                float k = beside * beside * (3.0F - 2.0F * beside);
                Vec3 home = e.getCamera().getPosition();
                at = home.lerp(at, (double)k);
                if (k < 1.0F) {
                    double free = clear(eye, at);
                    if (free < 1.0) {
                        at = eye.lerp(at, Math.max(0.1, free - 0.06));
                    }
                }

                yaw = Mth.rotLerp(k, e.getYaw(), yaw);
                pitch = Mth.clamp(Mth.lerp(k, e.getPitch(), pitch), -80.0F, 80.0F);

                try {
                    TURN.invoke(e.getCamera(), yaw, pitch);
                    MOVE.invoke(e.getCamera(), at);
                    DETACHED.setBoolean(e.getCamera(), true);
                } catch (ReflectiveOperationException var58) {
                    throw new IllegalStateException(var58);
                }

                e.setYaw(yaw);
                e.setPitch(pitch);
            }
        } else {
            beside = 0.0F;
        }
    }

    @SubscribeEvent
    public static void mark(RenderLevelStageEvent e) {
        if (e.getStage() == Stage.AFTER_ENTITIES && shouldering()) {
            LivingEntity foe = TargetLock.get();
            marked = false;
            if (foe != null) {
                Vec3 q = foe.getPosition(e.getPartialTick()).add(0.0, (double)foe.getBbHeight() * 0.6, 0.0).subtract(e.getCamera().getPosition());
                Vector4f v = new Vector4f((float)q.x, (float)q.y, (float)q.z, 1.0F)
                    .mul(e.getPoseStack().last().pose())
                    .mul(e.getProjectionMatrix());
                if (!(v.w <= 0.05F)) {
                    markX = 0.5F + 0.5F * v.x / v.w;
                    markY = 0.5F - 0.5F * v.y / v.w;
                    marked = markX > 0.0F && markX < 1.0F && markY > 0.0F && markY < 1.0F;
                }
            }
        }
    }

    static void aim(ComputeCameraAngles e, Cinema.Shot s, float n) {
        float q = shake * strength();
        Vec3 at = s.at
            .add(
                0.11 * (double)q * (double)noise(n * 1.5F, 4), 0.12 * (double)q * (double)noise(n * 1.7F, 5), 0.11 * (double)q * (double)noise(n * 1.6F, 6)
            );
        current = s;
        float yaw = s.yaw + 0.9F * q * noise(n * 1.4F, 3);
        float pitch = s.pitch + 1.0F * q * noise(n * 1.5F, 2);

        try {
            TURN.invoke(e.getCamera(), yaw, pitch);
            MOVE.invoke(e.getCamera(), at);
            DETACHED.setBoolean(e.getCamera(), true);
        } catch (ReflectiveOperationException var8) {
            throw new IllegalStateException(var8);
        }

        e.setYaw(yaw);
        e.setPitch(pitch);
        e.setRoll(s.roll + 1.6F * q * noise(n * 1.3F, 1));
    }

    static float noise(float x, int seed) {
        int i = Mth.floor(x);
        float f = x - (float)i;
        f = f * f * (3.0F - 2.0F * f);
        return Mth.lerp(f, IchigoFX.hash(i * 7 + seed * 131), IchigoFX.hash(i * 7 + 7 + seed * 131)) * 2.0F - 1.0F;
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void lens(ComputeFov e) {
        if (current != null && filming()) {
            e.setFOV((double)current.fov);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void hand(RenderHandEvent e) {
        if (mine() != null || filming()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void outline(net.minecraftforge.client.event.RenderHighlightEvent.Block e) {
        if (mine() != null || filming()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void walk(MovementInputUpdateEvent e) {
        if (mine() != null) {
            Input in = e.getInput();
            in.forwardImpulse = in.leftImpulse = 0.0F;
            in.jumping = in.shiftKeyDown = in.up = in.down = in.left = in.right = false;
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void click(InteractionKeyMappingTriggered e) {
        if (mine() != null) {
            e.setSwingHand(false);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void overlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) {
        if (filming() || bars > 0.35F && film) {
            String id = e.getOverlay().id().getPath();
            if (!id.equals("chat_panel") && !id.equals("subtitles")) {
                e.setCanceled(true);
            }
        }
    }

    static void fill(int color, float alpha, int w, int h) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int bl = color & 0xFF;
        int a = (int)(255.0F * Mth.clamp(alpha, 0.0F, 1.0F));
        b.vertex(0.0, (double)h, 0.0).color(r, g, bl, a).endVertex();
        b.vertex((double)w, (double)h, 0.0).color(r, g, bl, a).endVertex();
        b.vertex((double)w, 0.0, 0.0).color(r, g, bl, a).endVertex();
        b.vertex(0.0, 0.0, 0.0).color(r, g, bl, a).endVertex();
        BufferUploader.drawWithShader(b.end());
    }

    static void rays(int w, int h, int seed, int count, float reach, float width, int color, float alpha) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int bl = color & 0xFF;
        int a = (int)(255.0F * alpha);
        float cx = (float)w * 0.5F;
        float cy = (float)h * 0.5F;
        float far = (float)Math.hypot((double)w, (double)h) * 0.55F;

        for (int i = 0; i < count; i++) {
            float an = ((float)i + IchigoFX.hash(seed + i * 3)) * (float) (Math.PI * 2) / (float)count;
            float in = far * (1.0F - reach * (0.45F + 0.55F * IchigoFX.hash(seed + i * 3 + 1)));
            float half = width * (0.25F + IchigoFX.hash(seed + i * 3 + 2)) * 0.02F;
            b.vertex((double)(cx + Mth.cos(an) * in), (double)(cy + Mth.sin(an) * in), 0.0).color(r, g, bl, 0).endVertex();
            b.vertex((double)(cx + Mth.cos(an + half) * far), (double)(cy + Mth.sin(an + half) * far), 0.0).color(r, g, bl, a).endVertex();
            b.vertex((double)(cx + Mth.cos(an - half) * far), (double)(cy + Mth.sin(an - half) * far), 0.0).color(r, g, bl, a).endVertex();
        }

        BufferUploader.drawWithShader(b.end());
    }

    @SubscribeEvent(
        priority = EventPriority.HIGH
    )
    public static void paint(net.minecraftforge.client.event.RenderGuiEvent.Post e) {
        Cinema.Play p = mine();
        if (p != null || !(bars <= 0.0F) || !(white <= 0.0F) || invert > 0) {
            GuiGraphics g = e.getGuiGraphics();
            g.flush();
            int w = g.guiWidth();
            int h = g.guiHeight();
            float partial = e.getPartialTick();
            RenderSystem.enableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            if (p != null && strength() > 0.01F) {
                Script.Cut c = p.cut();
                float power = c.lines * strength();
                if (power > 0.0F) {
                    RenderSystem.defaultBlendFunc();
                    rays(w, h, p.t / 2 * 97, 84, 0.42F + 0.2F * power, 1.5F, 16777215, 0.5F * power);
                    rays(w, h, p.t / 2 * 97 + 41, 46, 0.36F + 0.2F * power, 1.1F, 329226, 0.55F * power);
                }
            }

            if (invert > 0 && strength() > 0.01F) {
                boolean ink = invert * 2 > invertLen;
                RenderSystem.defaultBlendFunc();
                fill(ink ? 328713 : 16777215, ink ? 0.62F : 0.5F, w, h);
                rays(w, h, (p == null ? clock : p.t) * 53, 70, 0.72F, 2.6F, ink ? 16777215 : 328713, 0.9F);
            }

            RenderSystem.defaultBlendFunc();
            if (white > 0.01F) {
                fill(16777215, Math.max(0.0F, white - 0.16F * partial), w, h);
            }

            RenderSystem.enableCull();
            if (bars > 0.0F) {
                float k = bars * bars * (3.0F - 2.0F * bars);
                int b = Math.round((float)h * 0.105F * k);
                g.fill(0, 0, w, b, -16777216);
                g.fill(0, h - b, w, h, -16777216);
            }

            if (title >= 0) {
                title(g, w, h, (float)title + partial);
            }

            g.flush();
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    static void title(GuiGraphics g, int w, int h, float t) {
        Font f = MC.font;
        String s = name.getString().toUpperCase(Locale.forLanguageTag(MC.getLanguageManager().getSelected().replace('_', '-')));
        float in = IchigoFX.ease(t / 9.0F);
        float out = Mth.clamp((62.0F - t) / 12.0F, 0.0F, 1.0F);
        float scale = Math.min(2.7F, (float)w * 0.62F / (float)Math.max(1, f.width(s)));
        int a = (int)(255.0F * Mth.clamp(in * out, 0.0F, 1.0F));
        if (a >= 8) {
            PoseStack m = g.pose();
            m.pushPose();
            m.translate((float)w * 0.075F - (1.0F - in) * 60.0F + t * 0.16F, (float)h * 0.735F, 0.0F);
            int bar = Math.round(((float)f.width(s) * scale + 26.0F) * in);
            g.fill(-10, -5, -6, Math.round(9.0F * scale) + 5, a << 24 | tint);
            g.fill(-6, Math.round(9.0F * scale) + 3, bar, Math.round(9.0F * scale) + 4, a << 24 | tint);
            m.scale(scale, scale, 1.0F);

            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}}) {
                m.pushPose();
                m.translate((float)d[0] * 0.55F, (float)d[1] * 0.55F, 0.0F);
                g.drawString(f, s, 0, 0, a << 24 | tint & 4144959, false);
                m.popPose();
            }

            m.translate(0.0F, 0.0F, 1.0F);
            g.drawString(f, s, 0, 0, a << 24 | 16777215, false);
            m.popPose();
        }
    }

    static final class Play {
        final Saga.Scene scene;
        final Script script;
        final Script.Ground ground;
        final int color;
        int t = -1;
        int cursor;
        int aura;
        float auraPower;
        final Map<Script.Cut, float[]> views = new HashMap<>();
        double sink;

        Play(Saga.Scene s) {
            this.scene = s;
            this.script = Script.of(s.kind(), s.form(), s.variant());
            this.ground = new Script.Ground(s.at(), s.yaw(), s.dig(), s.lift(), this.script);
            this.color = CineFX.color(s.form());
            this.t = -1;
        }

        LivingEntity actor() {
            return Cinema.entity(this.scene.actor());
        }

        LivingEntity victim() {
            return Cinema.entity(this.scene.victim());
        }

        Script.Cut cut() {
            return this.script.at((float)Math.max(this.t, 0));
        }

        Vec3 actorAt(float tt) {
            Script.Cut c = this.cut();
            return this.ground.along(c.actor, Script.phase(c, Math.max(tt, (float)c.start)));
        }

        Vec3 victimAt(float tt) {
            Script.Cut c = this.cut();
            return this.ground.along(c.victim, Script.phase(c, Math.max(tt, (float)c.start)));
        }

        float yaw(Vec3 a, Vec3 b, float turn) {
            double dx = b.x - a.x;
            double dz = b.z - a.z;
            float y = dx * dx + dz * dz < 0.09 ? this.scene.yaw() : (float)Math.toDegrees(Math.atan2(-dx, dz));
            return Mth.wrapDegrees(y + turn);
        }
    }

    static final class Rite {
        int who;
        int form;
        int reveal;
        int length;
        int t = -1;
        boolean film;
        float yaw;

        Rite() {
        }
    }

    static record Shot(Vec3 at, float yaw, float pitch, float roll, float fov) {
    }
}
