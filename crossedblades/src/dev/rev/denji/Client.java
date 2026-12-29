package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "denji",
    value = {Dist.CLIENT}
)
public final class Client {
    static final Map<Integer, Client.View> VIEWS = new HashMap<>();
    static final Map<LivingEntity, Rig> RIGS = new WeakHashMap<>();
    static int clock;
    static int lastSwing = -100;
    static boolean jumpHeld;
    static int airborne;
    static int lastHit = -50;
    static int lastPower;
    static boolean guarding;
    static boolean spatter = true;
    static KeyMapping toggleBlood;
    static final Map<Integer, Client.Debris> INK = new HashMap<>();
    static final Map<Integer, Integer> FREEZE = new HashMap<>();
    static final LinkedHashMap<Denji.Key, KeyMapping> KEYS = new LinkedHashMap<>();
    static final Minecraft MC = Minecraft.getInstance();
    static boolean dodgeHeld;

    public Client() {
    }

    static int stain(int var0) {
        Client.Debris var1 = INK.get(var0);
        return var1 == null ? 0 : (var1.drops >= 7 ? 3 : (var1.drops >= 4 ? 2 : 1));
    }

    static String moving(int id) {
        Client.View v = VIEWS.get(id);
        return v != null && v.packet.move() != Denji.Move.IDLE ? v.packet.move().clip : "";
    }

    static int form(int id) {
        Client.View v = VIEWS.get(id);
        return v == null ? 0 : v.form();
    }

    static boolean running(int var0) {
        Client.View var1 = VIEWS.get(var0);
        return var1 != null && (var1.form() == 2 || var1.form() == 3) && var1.packet.move() != Denji.Move.REVERT;
    }

    static boolean attacking(int var0) {
        Client.View var1 = VIEWS.get(var0);
        return var1 != null && var1.packet.move() != Denji.Move.IDLE && var1.packet.move() != Denji.Move.GUARD;
    }

    /** confirmed contacts of the V34 finishers: a short, light camera answer for the people involved, never a take-over */
    static void beat(Kata.Beat b) {
        if (MC.level != null && MC.player != null) {
            boolean last = b.beat() == Finale.beats(b.form()).length - 1;
            if (b.kind() == Kata.HIT) {
                if (last || b.form() != 52 && b.form() != 102) {
                    FREEZE.put(b.actor(), clock);
                }

                if (b.actor() == MC.player.getId()) {
                    lastHit = clock;
                    lastPower = last ? 2 : 1;
                }
            }

            KataFX.beat(b, last);
        }
    }

    static void contact(Denji.Impact var0) {
        if (MC.level != null && MC.player != null) {
            if (GarouFX.event(var0)) {
                return;
            }

            if (var0.power() >= 100) {
                WangFX.event(var0);
                return;
            }

            int var1 = var0.power();
            int var2 = var0.actor();
            Client.View var3 = VIEWS.get(var2);
            int king = var3 != null ? var3.form() : (MC.level.getEntity(var2) instanceof Rival r ? r.form() : 0);
            if (Wang.is(king) && var1 != 4) {
                WangFX.struck(var0, king);
                FREEZE.put(var2, clock);
                return;
            }

            if (var3 != null && Mirror.is(var3.form())) {
                Hit.blow(var0.position(), var0.direction(), var1, var3.form());
                FREEZE.put(var2, clock);
            } else {
                Hit.blow(var0.position(), var0.direction(), var1, var3 != null ? var3.form() : (MC.level.getEntity(var2) instanceof Rival rx ? rx.form() : 1));
                if (spatter || var1 == 5) {
                    Blood.burst(var0.position(), var0.direction(), var1, var0.seed());
                }

                if (spatter && var1 != 5) {
                    INK.computeIfAbsent(var2, var0x -> new Client.Debris()).apply(var1 == 4 ? 1 : var1);
                }

                if (var1 != 4) {
                    FREEZE.put(var2, clock);
                    if (var2 == MC.player.getId()) {
                        lastHit = clock;
                        lastPower = var1;
                    }
                }
            }
        }
    }

    static float frame(int var0, float var1, float var2) {
        float var3 = (float)(clock - FREEZE.getOrDefault(var0, -100)) + var2;
        return !(var3 < 0.0F) && !(var3 > 3.0F) && !(var1 < var3) ? var1 - (var3 < 1.04F ? var3 * 0.85F : (3.0F - var3) * 0.451F) : var1;
    }

    static void upkeep() {
        Blood.tick();
        if (clock % 6 == 0) {
            for (Entry var1 : VIEWS.entrySet()) {
                if (running((Integer)var1.getKey()) && MC.level.getEntity((Integer)var1.getKey()) instanceof Player var2) {
                    Ignition.ensure(var2);
                }
            }

            for (Rival var6 : MC.level.getEntitiesOfClass(Rival.class, MC.player.getBoundingBox().inflate(20.0))) {
                if (var6.form() == 2 || var6.form() == 3) {
                    Ignition.ensure(var6);
                }
            }

            for (Ally var7 : MC.level.getEntitiesOfClass(Ally.class, MC.player.getBoundingBox().inflate(20.0))) {
                if (var7.form() == 2) {
                    Ignition.ensure(var7);
                }
            }
        }

        if (clock % 20 == 0) {
            Ignition.clean();
            FREEZE.values().removeIf(var0 -> clock - var0 > 6);
            INK.entrySet().removeIf(var0 -> {
                Entity var1x = MC.level.getEntity(var0.getKey());
                if (var1x != null && var1x.isAlive()) {
                    Client.Debris var2x = var0.getValue();
                    if (var1x.isInWaterOrBubble()) {
                        return true;
                    } else {
                        if (var1x.isInWaterRainOrBubble()) {
                            var2x.drops -= 2;
                        } else if (clock >= var2x.expires) {
                            var2x.drops -= 3;
                            var2x.expires = clock + 70;
                        }

                        return var2x.drops < 1;
                    }
                } else {
                    return true;
                }
            });
        }
    }

    static void receive(Denji.State var0) {
        AizenSpeechHUD.receive(var0);
        Cinema.rite(var0);
        if (var0.form() == 0) {
            if (MC.player != null && var0.entity() == MC.player.getId()) {
                TargetLock.clear();
            }

            VIEWS.remove(var0.entity());
            INK.remove(var0.entity());
        } else if (var0.form() == 1 && var0.move() == Denji.Move.IDLE) {
            INK.remove(var0.entity());
            VIEWS.put(var0.entity(), new Client.View(var0, clock));
        } else {
            VIEWS.put(var0.entity(), new Client.View(var0, clock));
        }
    }

    static boolean inFamily(int var0) {
        Client.View var1 = local();
        return var1 != null && Relics.required(var0) == Relics.required(var1.form());
    }

    static Client.View local() {
        return MC.player == null ? null : VIEWS.get(MC.player.getId());
    }

    @SubscribeEvent
    public static void logout(LoggingOut var0) {
        TargetLock.clear();
        AizenSpeechHUD.clear();
        Hypnosis.clear();
        MirrorFX.clear();
        ArtFX.clear();
        VIEWS.clear();
        RIGS.clear();
        lastSwing = -100;
        airborne = 0;
        jumpHeld = false;
        INK.clear();
        FREEZE.clear();
        Blood.clear();
        Cinema.clear();
        CineFX.clear();
        WangFX.reset();
        Strike.clear();
        Ignition.clear();
        guarding = false;
        lastHit = -50;
    }

    static Denji.Key dodge() {
        boolean var0 = MC.options.keyLeft.isDown();
        boolean var1 = MC.options.keyRight.isDown();
        if (var0 != var1) {
            return var0 ? Denji.Key.DODGE_LEFT : Denji.Key.DODGE_RIGHT;
        } else {
            return MC.options.keyUp.isDown() && !MC.options.keyDown.isDown() ? Denji.Key.DODGE_FORWARD : Denji.Key.DODGE_BACK;
        }
    }

    static boolean canCounter() {
        Client.View var0 = local();
        return var0 != null && var0.packet.counterTicks() > var0.elapsed();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent var0) {
        if (var0.phase == Phase.END && MC.player != null && MC.level != null && !MC.isPaused()) {
            clock++;
            upkeep();
            TargetLock.tick(local() != null);
            TargetLock.follow(local());
            strikes();
            boolean var1 = MC.screen == null && MC.options.keyJump.isDown();
            if (var1 && !jumpHeld && airborne >= 2 && local() != null && local().form() >= 12 && !MC.player.getAbilities().flying && !MC.player.isInWaterOrBubble()) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.AIR));
            }

            jumpHeld = var1;
            airborne = MC.player.onGround() ? 0 : airborne + 1;
            boolean var2 = MC.screen == null && local() != null && Ichigo.armed(local().form()) && KEYS.get(Denji.Key.GUARD).isDown();
            boolean dodging = MC.screen == null && local() != null && KEYS.get(Denji.Key.DODGE).isDown();
            Cinema.Play scene = Cinema.mine();
            if (scene != null) {
                if (scene.scene.victim() == MC.player.getId()) {
                    if (var2 && !guarding) {
                        Denji.NET.sendToServer(new Denji.Input(Denji.Key.GUARD));
                    } else if (dodging && !dodgeHeld) {
                        Denji.NET.sendToServer(new Denji.Input(dodge()));
                    }
                }
            } else if (var2 && (!guarding || clock % 6 == 0)) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.GUARD));
            }

            if (!var2 && guarding) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.RELEASE));
            }

            guarding = var2;
            dodgeHeld = dodging;
            if (clock % 200 == 0) {
                VIEWS.keySet().removeIf(var0x -> MC.level.getEntity(var0x) == null);
            }

            if (MC.screen instanceof FormScreen var3 && !var3.validFor(MC.player)) {
                var3.onClose();
            }

            if (Cinema.mine() != null) {
                KEYS.values().forEach(k -> {
                    while (k.consumeClick()) {
                    }
                });
            } else if (MC.screen == null) {
                while (toggleBlood.consumeClick()) {
                    spatter = !spatter;
                    Blood.clear();
                    INK.clear();
                    MC.player.displayClientMessage(Component.translatable(spatter ? "message.denji.blood_on" : "message.denji.blood_off"), true);
                }

                for (Entry var7 : KEYS.entrySet()) {
                    while (((KeyMapping)var7.getValue()).consumeClick()) {
                        if (var7.getKey() != Denji.Key.GUARD) {
                            if (var7.getKey() == Denji.Key.FORMS) {
                                Client.View var5 = local();
                                if (var5 != null) {
                                    MC.setScreen(new FormScreen(var5.packet));
                                } else {
                                    MC.player.displayClientMessage(Component.translatable("relic.hint"), true);
                                }

                                return;
                            }

                            if (var7.getKey() == Denji.Key.START && local() != null && MC.options.keyShift.isDown()) {
                                Denji.NET.sendToServer(new Denji.Input(Denji.Key.BACK));
                            } else if (var7.getKey() == Denji.Key.OFF && MC.options.keyShift.isDown()) {
                                Denji.NET.sendToServer(new Denji.Input(Denji.Key.NEXT_LINK));
                            } else if (local() != null || var7.getKey() == Denji.Key.START) {
                                if (var7.getKey() == Denji.Key.SLASH) {
                                    slash();
                                } else {
                                    Denji.NET.sendToServer(new Denji.Input(var7.getKey() == Denji.Key.DODGE ? dodge() : (Denji.Key)var7.getKey()));
                                }
                            }
                        }
                    }
                }

                if ((!guarding || canCounter())
                    && clock - lastSwing >= 5
                    && (
                        MC.options.keyAttack.isDown() && canSlash()
                            || KEYS.get(Denji.Key.SLASH).isDown() && local() != null && Ichigo.armed(local().form())
                    )) {
                    slash();
                }
            }
        }
    }

    static void strikes() {
        for (Entry<Integer, Client.View> e : VIEWS.entrySet()) {
            if (MC.level.getEntity(e.getKey()) instanceof LivingEntity l) {
                Denji.State p = e.getValue().packet();
                float t = e.getValue().raw(0.0F);
                Strike.watch(
                    l,
                    p.form(),
                    t < (float)(p.move() == Denji.Move.SHIFT && Wang.live(p.target()) ? Release.length(p.target()) : Wang.length(p.form(), p.move()))
                        ? p.move().name().toLowerCase(Locale.ROOT)
                        : "",
                    t,
                    p.target()
                );
            }
        }

        for (Entity ex : MC.level.entitiesForRendering()) {
            if (ex instanceof Rival r) {
                Strike.watch(r, r.form(), r.move(), r.age(0.0F), r.executionTarget());
            } else if (ex instanceof Ally a) {
                Strike.watch(a, a.form(), a.moveName(), a.moveAge(0.0F), -1);
            }
        }
    }

    static boolean canSlash() {
        Client.View var0 = local();
        return var0 != null
            && Ichigo.armed(var0.form())
            && MC.player != null
            && !MC.player.isSpectator()
            && !MC.player.isUsingItem()
            && (MC.hitResult == null || MC.hitResult.getType() != Type.BLOCK);
    }

    static void slash() {
        if ((!guarding || canCounter()) && lastSwing != clock) {
            Denji.NET.sendToServer(new Denji.Input(Denji.Key.SLASH));
            lastSwing = clock;
        }
    }

    @SubscribeEvent
    public static void attack(InteractionKeyMappingTriggered var0) {
        if (var0.isAttack() && canSlash()) {
            var0.setSwingHand(false);
            var0.setCanceled(true);
            slash();
        }
    }

    @SubscribeEvent
    public static void player(Pre var0) {
        Player var1 = var0.getEntity();
        Client.View var2 = VIEWS.get(var1.getId());
        if (var2 != null && !var1.isSpectator() && !var1.isInvisible() && !var1.isSleeping()) {
            var0.setCanceled(true);
            float var3 = var0.getPartialTick();
            float var4 = 180.0F
                - (var2.packet.move().dodge() ? Mth.rotLerp(var3, var1.yHeadRotO, var1.yHeadRot) : Mth.rotLerp(var3, var1.yBodyRotO, var1.yBodyRot));
            PoseStack var5 = var0.getPoseStack();
            if (Cinema.hidden(var1)) {
                return;
            }

            String film = Cinema.clip(var1);
            if (film != null) {
                var4 = 180.0F - Mth.rotLerp(var3, var1.yBodyRotO, var1.yBodyRot);
            }

            var5.pushPose();
            Cinema.pose(var1, var5, var3);
            RuinFX.squash(var1, var5, var3);
            var5.mulPose(Axis.YP.rotationDegrees(var4));
            if (film != null) {
                drawModel(var1, var2.form(), film, Cinema.age(var1, var3), var3, var5, var0.getMultiBufferSource(), Cinema.light(var1, var0.getPackedLight()));
                var5.popPose();
                return;
            }

            if (var1.isFallFlying() || var1.isVisuallySwimming()) {
                var5.translate(0.0, 0.41, 0.96);
                var5.mulPose(Axis.XP.rotationDegrees(-90.0F - var1.getViewXRot(var3)));
            }

            drawModel(var1, var2.form(), var2.move(var3), var2.age(var3), var3, var5, var0.getMultiBufferSource(), var0.getPackedLight());
            if (var2.move(var3).equals("hook")) {
                Entity var6 = var1.level().getEntity(var2.packet.target());
                if (var6 != null) {
                    Vec3 var7 = var6.getPosition(var3).add(0.0, (double)var6.getBbHeight() * 0.55, 0.0).subtract(var1.getPosition(var3));
                    Effects.chain(var5, var0.getMultiBufferSource(), var7.yRot(-var4 * (float) (Math.PI / 180.0)), var2.age(var3));
                }
            }

            var5.popPose();
        }
    }

    static Rig rig(LivingEntity var0, int var1) {
        int var2 = Rig.styleFor(var1);
        Rig var3 = RIGS.get(var0);
        if (var3 == null || var3.style != var2) {
            var3 = new Rig(var2);
            RIGS.put(var0, var3);
        }

        return var3;
    }

    @SubscribeEvent
    public static void worldFX(RenderLevelStageEvent var0) {
        if (var0.getStage() == Stage.AFTER_PARTICLES && MC.player != null && MC.level != null) {
            float var1 = var0.getPartialTick();

            for (Entry var3 : VIEWS.entrySet()) {
                Client.View var4 = (Client.View)var3.getValue();
                Entity var6 = MC.level.getEntity((Integer)var3.getKey());
                if (var6 instanceof LivingEntity) {
                    LivingEntity var5 = (LivingEntity)var6;
                    if (!var5.isInvisible() && !Cinema.stars(var5)) {
                        if (Mirror.is(var4.form())) {
                            Hypnosis.render(var0, var5, var4.packet(), var4.raw(var1));
                            MirrorFX.world(var0, var5, var4.packet(), var4.raw(var1));
                        } else {
                            CombatFX.world(var0, var5, var4.form(), var4.move(var1), var4.age(var1), var4.packet().target());
                            if (Ichigo.is(var4.form()) && Release.is(var4.move(var1))) {
                                IchigoFX.world(var0, var5, var4.form(), var4.move(var1), var4.age(var1));
                            }
                        }
                    }
                }
            }

            for (Entity var8 : MC.level.entitiesForRendering()) {
                if (var8 instanceof Rival var9 && !var9.isInvisible() && !Cinema.stars(var9)) {
                    CombatFX.world(var0, var9, var9.form(), var9.move(), var9.age(var1), var9.executionTarget());
                    if (Ichigo.is(var9.form()) && Release.is(var9.move())) {
                        IchigoFX.world(var0, var9, var9.form(), var9.move(), var9.age(var1));
                    }
                    continue;
                }

                if (var8 instanceof Ally var10 && !var10.isInvisible()) {
                    CombatFX.world(var0, var10, var10.form(), var10.moveName(), var10.moveAge(var1));
                }
            }
        }
    }

    static void drawModel(LivingEntity var0, int var1, String var2, float var3, float var4, PoseStack var5, MultiBufferSource var6, int var7) {
        if (Sung.rig(var1)) {
            SungView.draw(var0, var1, var2, var3, var4, var5, var6, var7);
        } else if (Jin.is(var1)) {
            JinView.draw(var0, var1, var2, var3, var4, var5, var6, var7);
        } else if (Luffy.is(var1)) {
            LuffyView.draw(var0, var1, var2, var3, var4, var5, var6, var7);
        } else {
            float var8 = !Cinema.stars(var0)
                    && (
                        var2.equals("signature")
                            || var2.equals("execution")
                            || var2.equals("flurry")
                            || var2.startsWith("slash")
                            || var2.equals("rip")
                            || var2.equals("cyclone")
                            || var2.equals("counter")
                            || var2.equals("smash")
                    )
                ? frame(var0.getId(), var3, var4)
                : var3;
            Rig var9 = rig(var0, var1);
            if (var1 == 3) {
                var5.pushPose();
                float var10 = apexGrowth(var2, var8);
                var5.scale(1.0F + 0.24F * var10, 1.0F + 0.37F * var10, 1.0F + 0.24F * var10);
            }

            var9.render(var0, var1, var2, var8, var4, var5, var6, var7);
            if (!Mirror.is(var1)) {
                if (Ichigo.is(var1)) {
                    boolean var11 = var2.isEmpty() && var0.isSprinting() && var0.onGround() && var9.stridePhase() >= 0.0F;
                    if (!Strike.replaces(var2) || Cinema.stars(var0)) {
                        IchigoFX.draw(var0, var5, var6, var1, var11 ? "sprint" : var2, var11 ? var9.stridePhase() : var8, var4);
                    }
                } else {
                    if (var2.isEmpty()
                        && (var1 == 2 || var1 == 3)
                        && var0.isSprinting()
                        && var0.onGround()
                        && !var0.isPassenger()
                        && var0.walkAnimation.speed(var4) > 0.62F
                        && var9.stridePhase() >= 0.0F) {
                        Effects.draw(var0, var5, var6, "sprint", var9.stridePhase(), true, var4);
                    } else if (!Strike.replaces(var2) || Cinema.stars(var0)) {
                        Effects.draw(var0, var5, var6, var2, var3, var1 == 2 || var1 == 3, var4);
                    }

                    if (var1 == 3) {
                        var5.popPose();
                    }
                }
            }
        }
    }

    static float apexGrowth(String var0, float var1) {
        float var2 = var0.equals("awaken") ? Mth.clamp((var1 - 17.0F) / 10.0F, 0.0F, 1.0F) : 1.0F;
        return var2 * var2 * (3.0F - 2.0F * var2);
    }

    @SubscribeEvent
    public static void hands(RenderHandEvent var0) {
        Client.View var1 = local();
        if (var1 != null && MC.player != null && !MC.player.isInvisible() && !MC.player.isUsingItem() && !MC.player.isSpectator()) {
            float var2 = var0.getPartialTick();
            if (Ichigo.armed(var1.form()) || var1.move(var2).equals("transform") || var1.move(var2).equals("execution")) {
                var0.setCanceled(true);
                if (var0.getHand() == InteractionHand.MAIN_HAND) {
                    rig(MC.player, var1.form())
                        .hands(
                            var0.getPoseStack(),
                            var0.getMultiBufferSource(),
                            var0.getPackedLight(),
                            var2,
                            var1.form() == 1 && var1.move(var2).equals("execution") ? "human_execution" : var1.move(var2),
                            var1.packet.move() == Denji.Move.GUARD
                                ? (float)(var1.packet.age() + var1.elapsed()) + var2
                                : frame(MC.player.getId(), var1.age(var2), var2),
                            (float)clock + var2
                        );
                    if (var1.move(var2).equals("hook") && MC.level != null && MC.level.getEntity(var1.packet.target()) instanceof LivingEntity var3) {
                        PoseStack var7 = var0.getPoseStack();
                        LocalPlayer var5 = MC.player;
                        Vec3 var6 = var3.getPosition(var2).add(0.0, (double)var3.getBbHeight() * 0.58, 0.0).subtract(var5.getEyePosition(var2));
                        var6 = var6.yRot((var5.getViewYRot(var2) - 180.0F) * (float) (Math.PI / 180.0))
                            .xRot(var5.getViewXRot(var2) * (float) (Math.PI / 180.0));
                        var7.pushPose();
                        var7.translate(0.0, -1.46, 0.0);
                        Effects.chain(var7, var0.getMultiBufferSource(), var6.add(0.0, 1.46, 0.0), var1.age(var2));
                        var7.popPose();
                    }
                }
            }
        }
    }

    static float shake(float var0, float var1) {
        return var0 < var1 ? 0.0F : Math.max(0.0F, 1.0F - (var0 - var1) / 4.0F);
    }

    @SubscribeEvent
    public static void camera(ComputeCameraAngles var0) {
        Client.View var1 = local();
        if (var1 != null && !Cinema.filming() && !MC.options.hideGui && !MC.isPaused()) {
            float var2 = (float)var0.getPartialTick();
            float var3 = var1.age(var2);
            String var5 = var1.move(var2);
            if (Wang.live(var1.form()) || var1.packet.move() == Denji.Move.SHIFT && Wang.live(var1.packet.target())) {
                var0.setRoll(var0.getRoll() + WangLens.lean(var1.packet.move(), var3));
                return;
            }
            float var4 = switch (var5) {
                case "signature" -> {
                    if (Mirror.is(var1.form())) {
                        yield shake(var3, 14.0F) * 0.64F;
                    }

                    yield shake(var3, (float)Signature.contact(var1.form())) * (var1.form() != 23 && var1.form() != 16 ? 0.8F : 1.65F);
                }
                case "awaken" -> 1.8F * shake(var3, 17.0F) + 1.5F * shake(var3, 29.0F);
                case "execution" -> {
                    int var7 = var1.form();
                    int var8 = Finale.beats(var7)[Finale.nearest(var7, var3)];
                    yield (var8 == Finale.end(var7) ? 1.35F + 0.49F * (float)Finale.get(var7).force() : (var7 == 17 ? 0.22F : 0.54F))
                        * shake(var3, (float)var8);
                }
                case "shift" -> shake(var3, (float)Release.reveal(var1.packet.target())) * 1.1F;
                case "ultimate" -> shake(var3, Mirror.is(var1.form()) ? 26.0F : 23.0F) * 2.1F;
                case "cero" -> shake(var3, 16.0F) * 1.5F;
                case "wave" -> shake(var3, Mirror.is(var1.form()) ? 9.0F : 8.0F) * 0.78F;
                case "cross" -> shake(var3, Mirror.is(var1.form()) ? 13.0F : 11.0F) * 0.95F;
                case "burst" -> shake(var3, 12.0F) * 1.18F;
                case "flurry" -> var3 < 21.0F ? shake(var3 % 4.0F, 0.0F) * 0.3F : 0.0F;
                case "transform" -> shake(var3, 16.0F) * 0.63F
                + shake(var3, 24.0F) * 0.52F
                + shake(var3, 30.0F) * 1.44F
                + shake(var3, 37.0F) * 0.64F
                + shake(var3, 41.0F) * 0.72F
                + shake(var3, 46.0F) * 0.84F;
                case "slash4" -> shake(var3, 5.0F) * 0.53F;
                case "slash5" -> shake(var3, 9.0F) * 1.08F;
                case "slash1", "slash2", "hook" -> shake(var3, 4.0F) * 0.45F;
                case "slash3" -> shake(var3, 7.0F) * 0.83F;
                case "cyclone" -> shake(var3 % 8.0F, 4.0F) * 0.45F;
                case "dive" -> shake(var3, 15.0F) * 1.4F;
                case "smash" -> shake(var3, 13.0F) * 1.82F;
                case "counter" -> shake(var3, 7.0F) * 1.32F;
                case "rip" -> {
                    if (var3 > 3.0F && var3 < 26.0F) {
                        yield 0.3F;
                    }

                    yield 0.0F;
                }
                default -> 0.0F;
            };
            int var11 = Release.target(var1.move(var2));
            if (var11 > 0) {
                var4 = shake(var3, (float)Release.reveal(var11)) * (var11 == 15 ? 0.64F : (var11 != 16 && var11 < 23 ? 1.12F : 1.65F));
            }

            var4 += shake((float)(clock - lastHit) + var2, 0.0F) * (lastPower == 5 ? 1.14F : (float)lastPower * 0.26F);
            var4 *= ((Double)MC.options.screenEffectScale().get()).floatValue();
            if (var1.packet.move().dodge() && var3 <= 10.0F) {
                float var12 = switch (var1.packet.move()) {
                    case DODGE_LEFT -> -1.0F;
                    case DODGE_RIGHT -> 1.0F;
                    default -> 0.0F;
                };
                var0.setRoll(var0.getRoll() + var12 * 2.6F * Mth.sin(var3 * 0.314159F) * ((Double)MC.options.screenEffectScale().get()).floatValue());
            }

            if (var4 > 0.0F) {
                var0.setRoll(var0.getRoll() + Mth.sin(3.5F * var3) * var4);
                var0.setPitch(var0.getPitch() + Mth.sin(4.2F * var3) * var4 * 0.65F);
            }
        }
    }

    @SubscribeEvent
    public static void sprintLens(ComputeFovModifierEvent var0) {
        Client.View var1 = local();
        if (var1 != null && Ichigo.armed(var1.form()) && MC.player == var0.getPlayer() && var0.getPlayer().isSprinting()) {
            float var2 = var0.getNewFovModifier();
            if (var2 > 1.18F) {
                var0.setNewFovModifier(1.18F + (var2 - 1.18F) * 0.18F);
            }
        }
    }

    @SubscribeEvent
    public static void lens(ComputeFov var0) {
        Client.View var1 = local();
        if (var1 != null && !Cinema.filming() && var0.usedConfiguredFov() && !MC.isPaused() && !MC.player.isScoping()) {
            float var2 = (float)var0.getPartialTick();
            float var3 = var1.age(var2);
            String var6 = var1.move(var2);
            if (Wang.live(var1.form()) || var1.packet.move() == Denji.Move.SHIFT && Wang.live(var1.packet.target())) {
                var0.setFOV(var0.getFOV() * (1.0 + 0.01 * WangLens.reach(var1, var3) * (Double)MC.options.screenEffectScale().get()));
                return;
            }
            double var4 = switch (var6) {
                case "awaken" -> -8.5 * Math.sin((double)Math.min(var3 / 17.0F, 1.0F) * Math.PI)
                + (double)(8.0F * shake(var3, 17.0F))
                + (double)(5.0F * shake(var3, 29.0F));
                case "execution" -> {
                    int var15 = var1.form();
                    int var9 = Finale.end(var15);
                    int var10 = var15 == 17 ? 14 : (Finale.cast(var15) ? 10 : 7);
                    yield var3 >= (float)var9
                        ? (4.0 + Finale.get(var15).force() * 2.7) * (double)shake(var3, (float)var9)
                        : (
                            var3 >= (float)(var9 - var10)
                                ? -(Finale.cast(var15) ? 7.0 : 5.8) * Math.sin((double)((float)var9 - var3) * Math.PI / (double)var10)
                                : (
                                    var3 < (float)Finale.start(var15)
                                        ? (Finale.cast(var15) ? -2.8 : 3.5) * Math.sin((double)var3 * Math.PI / (double)Finale.start(var15))
                                        : 1.6 * (double)shake(Finale.delta(var15, var3), 0.0F)
                                )
                        );
                }
                case "shift" -> {
                    float var14 = (float)Release.reveal(var1.packet.target());
                    yield -5.4 * Math.sin((double)Math.min(1.0F, var3 / var14) * Math.PI) + (double)(6.0F * shake(var3, var14));
                }
                case "ultimate" -> {
                    int var8 = Mirror.is(var1.form()) ? 26 : 23;
                    yield -7.0 * Math.sin((double)Math.min(1.0F, var3 / (float)var8) * Math.PI) + (double)(7.0F * shake(var3, (float)var8));
                }
                case "cero" -> -4.2 * Math.sin((double)Math.min(1.0F, var3 / 16.0F) * Math.PI) + (double)(5.0F * shake(var3, 16.0F));
                case "transform" -> -5.4 * Math.sin((double)Math.min(1.0F, var3 / 30.0F) * Math.PI)
                + (double)(4.0F * shake(var3, 30.0F))
                + 2.2 * (double)shake(var3, 46.0F);
                case "dash" -> 6.0 * Math.sin((double)var3 * Math.PI / 14.0);
                case "smash" -> -4.0 * Math.sin((double)Math.min(1.0F, var3 / 13.0F) * Math.PI) + (double)(4.0F * shake(var3, 13.0F));
                case "counter" -> 3.6 * (double)shake(var3, 7.0F);
                case "dodge_left", "dodge_right", "dodge_back", "dodge_forward" -> 4.2 * Math.sin((double)var3 * Math.PI / 10.0);
                case "dive" -> 2.9 * Math.sin((double)var3 * Math.PI / 23.0);
                case "slash5" -> -2.1 * Math.sin((double)Math.min(1.0F, var3 / 9.0F) * Math.PI);
                default -> 0.0;
            };
            int var12 = Release.target(var1.move(var2));
            if (var12 > 0) {
                int var13 = Release.reveal(var12);
                double var16 = Math.sin((double)Math.min(var3 / (float)var13, 1.0F) * Math.PI * 0.5);
                var4 = (var3 < (float)var13 ? -6.1 * var16 * var16 : 6.8 * (double)shake(var3, (float)var13))
                    * (var12 == 15 ? 0.65 : (var12 >= 23 ? 1.22 : 1.0));
            }

            var4 -= (double)(shake((float)(clock - lastHit) + var2, 0.0F) * (lastPower == 5 ? 2.4F : 1.15F * (float)lastPower));
            var0.setFOV(var0.getFOV() * (1.0 + var4 * 0.01 * (Double)MC.options.screenEffectScale().get()));
        }
    }

    static void driveHud(GuiGraphics var0, Client.View var1, int var2, int var3) {
        int var4 = var1.form();
        int var5 = var1.packet.drive();
        int var6 = Math.max(0, var1.packet.lockout() - var1.elapsed());
        if (Finale.has(var4)) {
            int var7 = 0xFF000000 | Finale.color(var4);
            Font var8 = MC.font;
            float var9 = var1.raw(0.0F);
            boolean var10 = var1.packet.move() == Denji.Move.EXECUTION && var9 < (float)(Wang.live(var4) ? Wang.length(var4, Denji.Move.EXECUTION) : Kata.length(var4));
            String var11 = name(Denji.Key.EXECUTION) + "  " + Component.translatable("finale.denji." + var4).getString();
            String var12 = var6 > 0 ? (var6 + 19) / 20 + "s" : (MC.player.isCreative() ? "∞" : "70");
            if (var10) {
                var12 = Finale.beats(var4).length + "×";
            }

            int var13 = Math.max(120, var8.width(var11) + var8.width(var12) + 22);
            int var14 = -var13 + 8;
            float var15 = Math.min(var2 < 365 ? 0.7F : 0.84F, (float)var2 * 0.45F / (float)var13);
            PoseStack var16 = var0.pose();
            var16.pushPose();
            var16.translate((float)(var2 - 8), 8.0F, 0.0F);
            var16.scale(var15, var15, 1.0F);
            var0.fill(-var13, 0, 0, 31, -519238119);
            var0.fill(-var13, 0, -var13 + 2, 31, var7);
            var0.drawString(var8, Component.translatable("v5.drive"), var14, 4, -657937, false);
            var0.drawString(var8, var5 + "", -6 - var8.width(var5 + ""), 4, var7, false);
            int var17 = var13 - 14;
            var0.fill(var14, 14, -6, 16, -11910318);
            if (var10) {
                var0.fill(
                    var14, 14, var14 + (int)((float)var17 * var9 / (float)(Wang.live(var4) ? Wang.length(var4, Denji.Move.EXECUTION) : Kata.length(var4))), 16, var7
                );

                for (int var21 : Finale.beats(var4)) {
                    int var22 = var14 + var17 * var21 / (Wang.live(var4) ? Wang.length(var4, Denji.Move.EXECUTION) : Kata.length(var4));
                    var0.fill(var22, 13, var22 + (var21 == Finale.end(var4) ? 3 : 1), 17, var9 >= (float)var21 ? -1 : -7830372);
                }
            } else {
                var0.fill(var14, 14, var14 + var17 * var5 / 100, 16, var7);
                var0.fill(var14 + var17 * 7 / 10, 13, var14 + var17 * 7 / 10 + 1, 17, -462118);
            }

            boolean var23 = var10 || var6 == 0 && (var5 >= 70 || MC.player.isCreative());
            var0.drawString(var8, var11, var14, 19, var23 ? -198932 : -4475712, false);
            var0.drawString(var8, var12, -6 - var8.width(var12), 19, var23 ? var7 : -5397329, false);
            var16.popPose();
        }
    }

    static String name(Denji.Key var0) {
        return KEYS.get(var0).getTranslatedKeyMessage().getString();
    }

    @SubscribeEvent
    public static void hud(Post var0) {
        Client.View var1 = local();
        if (var1 != null && !Cinema.filming() && !MC.options.hideGui && !MC.player.isSpectator() && !MC.options.renderDebug) {
            GuiGraphics var2 = var0.getGuiGraphics();
            int var3 = var2.guiWidth();
            int var4 = var2.guiHeight();
            if (MC.screen == null) {
                TargetLock.hud(var2, var3, var4);
                AizenSpeechHUD.draw(var2, var3, var4);
            }

            float var5 = var0.getPartialTick();
            float var6 = var1.age(var5);
            String var7 = var1.move(var5);
            if (Luffy.exclude(var1.form())) {
                if (var7.equals("execution") && MC.screen == null && (Double)MC.options.screenEffectScale().get() > 0.01) {
                    CombatFX.overlay(var2, var1.form(), var7, var6, var3, var4, MC.options.getCameraType().isFirstPerson());
                }

                if (!(MC.screen instanceof FormScreen)) {
                    FormScreen.hud(var2, var1.packet, var1.elapsed(), var3, var4);
                    driveHud(var2, var1, var3, var4);
                }
            } else {
                if (!(MC.screen instanceof FormScreen)) {
                    if ((Double)MC.options.screenEffectScale().get() > 0.01) {
                        CombatFX.overlay(var2, var1.form(), var7, var6, var3, var4, MC.options.getCameraType().isFirstPerson());
                    }

                    driveHud(var2, var1, var3, var4);
                }

                if (!(MC.screen instanceof FormScreen)) {
                    if ((Double)MC.options.screenEffectScale().get() > 0.01) {
                        if (Ichigo.is(var1.form())) {
                            IchigoFX.screen(var2, var7, var6, var3, var4, var1.form(), MC.options.getCameraType().isFirstPerson());
                        } else {
                            Effects.screen(var2, var7, var6, var3, var4);
                            if (MC.options.getCameraType().isFirstPerson()) {
                                Effects.screenSlash(var2, var7, var6, var3, var4);
                            }
                        }
                    }

                    FormScreen.hud(var2, var1.packet, var1.elapsed(), var3, var4);
                }
            }
        }
    }

    static final class Debris {
        int drops;
        int expires;

        Debris() {
        }

        void apply(int var1) {
            this.drops = Math.min(9, this.drops + var1);
            this.expires = Client.clock + 280;
        }
    }

    @EventBusSubscriber(
        modid = "denji",
        value = {Dist.CLIENT},
        bus = Bus.MOD
    )
    public static final class Registration {
        public Registration() {
        }

        static void bind(RegisterKeyMappingsEvent var0, Denji.Key var1, int var2) {
            KeyMapping var3 = new KeyMapping("key.denji." + var1.name().toLowerCase(Locale.ROOT), var2, "key.categories.denji");
            Client.KEYS.put(var1, var3);
            var0.register(var3);
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent var0) {
            bind(var0, Denji.Key.SIGNATURE, 342);
            bind(var0, Denji.Key.EXECUTION, 46);
            bind(var0, Denji.Key.FORMS, 79);
            bind(var0, Denji.Key.LUNGE, 44);
            bind(var0, Denji.Key.FLURRY, 77);
            bind(var0, Denji.Key.ULTIMATE, 85);
            bind(var0, Denji.Key.START, 82);
            bind(var0, Denji.Key.OFF, 73);
            TargetLock.register(var0);
            bind(var0, Denji.Key.SLASH, 88);
            bind(var0, Denji.Key.DASH, 71);
            bind(var0, Denji.Key.CYCLONE, 72);
            bind(var0, Denji.Key.DIVE, 74);
            bind(var0, Denji.Key.RIP, 75);
            bind(var0, Denji.Key.HOOK, 90);
            bind(var0, Denji.Key.GUARD, 66);
            bind(var0, Denji.Key.DODGE, 67);
            bind(var0, Denji.Key.SMASH, 89);
            Client.toggleBlood = new KeyMapping("key.denji.blood", 78, "key.categories.denji");
            var0.register(Client.toggleBlood);
            Cinema.toggle = new KeyMapping("key.denji.cinema", 297, "key.categories.denji");
            var0.register(Cinema.toggle);
        }

        @SubscribeEvent
        public static void renderer(RegisterRenderers var0) {
            SungView.register(var0);
            AllyRenderer.register(var0);
            RivalRenderer.register(var0);
        }
    }

    static record View(Denji.State packet, int since) {
        int elapsed() {
            return Math.max(0, Client.clock - this.since);
        }

        float raw(float var1) {
            return (float)(this.packet.age() + this.elapsed()) + var1;
        }

        float age(float var1) {
            return CombatBar.phase(this.packet.move(), this.raw(var1));
        }

        String move(float var1) {
            if (this.packet.move() == Denji.Move.GUARD) {
                return "guard";
            } else if (this.packet.move() == Denji.Move.SHIFT) {
                return this.age(var1) < (float)Release.length(this.packet.target()) ? Release.clip(this.packet.target()) : "";
            } else {
                return this.raw(var1) < (float)Wang.length(this.form(), this.packet.move())
                    ? GarouFX.clip(this, CombatBar.clip(this.form(), this.packet.move(), this.raw(var1)))
                    : "";
            }
        }

        int form() {
            return this.packet.form();
        }
    }
}
