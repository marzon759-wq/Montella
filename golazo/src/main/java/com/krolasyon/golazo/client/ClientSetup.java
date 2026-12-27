package com.krolasyon.golazo.client;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.world.PitchEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Set;

public final class ClientSetup {
    private static final Set<net.minecraft.resources.ResourceLocation> KEEP = Set.of(VanillaGuiOverlay.CHAT_PANEL.id(), VanillaGuiOverlay.DEBUG_TEXT.id(), VanillaGuiOverlay.PLAYER_LIST.id(), VanillaGuiOverlay.SUBTITLES.id(), Golazo.id("hud"));
    private static CrowdSound crowd;

    private ClientSetup() {}

    public static void init(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> { for (var k : Keys.ALL) e.register(k); });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Golazo.PITCH.get(), Renderers.PitchR::new);
            e.registerEntityRenderer(Golazo.BALL.get(), Renderers.BallR::new);
            e.registerEntityRenderer(Golazo.GOAL.get(), Renderers.GoalR::new);
        });
        bus.addListener((RegisterGuiOverlaysEvent e) -> e.registerAboveAll("hud", (gui, g, pt, w, h) -> { if (!(gui.getMinecraft().screen instanceof MenuScreen) && !gui.getMinecraft().options.hideGui) Hud.draw(g, pt, w, h); }));
        MinecraftForge.EVENT_BUS.register(ClientSetup.class);
        Pad.load();
        AutoTest.init();
    }

    public static void openMenu() { Minecraft.getInstance().setScreen(new MenuScreen()); }

    public static void receive(Object m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        int id = m instanceof Net.Snap s ? s.pitch() : m instanceof Net.State s ? s.pitch() : ((Net.Event) m).pitch();
        if (!(mc.level.getEntity(id) instanceof PitchEntity p)) return;
        PitchView v = PitchView.of(p);
        if (m instanceof Net.Snap s) v.snap(s.s());
        else if (m instanceof Net.State s) v.state(s);
        else if (m instanceof Net.Event e) { v.event(e); if (Director.v == v) Hud.event(v, e); sound(v, e); }
    }

    private static void play(String n, float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(new SimpleSoundInstance(Golazo.S.get(n).get().getLocation(), SoundSource.PLAYERS, vol, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    private static void sound(PitchView v, Net.Event e) {
        // from the stand one hears the whole ground; others hear it only close by
        Minecraft mc = Minecraft.getInstance();
        float k = Director.v == v ? 1 : mc.player != null && mc.player.distanceTo(v.pitch) < 110 ? .5f : 0;
        if (k == 0) return;
        RandomSource r = v.pitch.level().random; float x = e.value(), p = .94f + r.nextFloat() * .12f;
        switch (Match.Ev.values()[e.type()]) {
            case KICK -> play(x > .7 ? "kick_hard" : x > .4 ? "kick" : "kick_soft", k * (.45f + x * .55f), p);
            case TOUCH -> play("kick_soft", k * (.10f + x * .16f), p * 1.08f);
            case BOUNCE -> play("bounce", k * x * .7f, p);
            case POST -> play("post", k * (.5f + x * .5f), p);
            case NET -> play("net", k * .8f, p);
            case SAVE -> play("catch", k, p);
            case WHISTLE -> play("whistle", k * .7f, 1);
            case WHISTLE_LONG -> play("whistle_end", k * .8f, 1);
            case GOAL -> { play("crowd_goal", k, 1); }
            case OOH -> { if (x > .7f) play("crowd_ooh", k * .8f, p); else play("crowd_clap", k * .5f, p); }
            case FULLTIME, HALFTIME, RED -> play("crowd_clap", k * .8f, 1);
            default -> { }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        AutoTest.tick();
        Director.tick(mc);
        if (!mc.isPaused()) Hud.tick();
        while (Keys.MENU.consumeClick()) if (mc.screen == null && mc.player != null) openMenu();
        if (mc.level != null && (crowd == null || crowd.isStopped() || !mc.getSoundManager().isActive(crowd)) && CrowdSound.view() != null && mc.level.getGameTime() % 20 == 0) mc.getSoundManager().play(crowd = new CrowdSound());
    }

    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e) { if (e.phase == TickEvent.Phase.START) Pad.frame(Minecraft.getInstance()); if (e.phase == TickEvent.Phase.START) Director.frame(Minecraft.getInstance().isPaused() ? 1 : e.renderTickTime); }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e) { if (Director.active() && e.usedConfiguredFov()) e.setFOV(Director.fov()); }
    @SubscribeEvent public static void hand(RenderHandEvent e) { if (Director.active()) e.setCanceled(true); }
    @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered e) { if (Director.active()) { e.setCanceled(true); e.setSwingHand(false); } }
    @SubscribeEvent public static void wheel(InputEvent.MouseScrollingEvent e) { if (Director.playing()) { Director.wheel(e.getScrollDelta()); e.setCanceled(true); } }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void overlay(RenderGuiOverlayEvent.Pre e) { if (Director.active() && !KEEP.contains(e.getOverlay().id())) e.setCanceled(true); }
    @SubscribeEvent public static void highlight(RenderHighlightEvent.Block e) { if (Director.active()) e.setCanceled(true); }

    /** the murmur of the ground, swelling with the play */
    private static final class CrowdSound extends AbstractTickableSoundInstance {
        CrowdSound() { super(Golazo.S.get("crowd").get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom()); looping = true; delay = 0; volume = .01f; relative = true; attenuation = Attenuation.NONE; }
        static PitchView view() {
            if (Director.v != null) return Director.v;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null) for (PitchEntity p : mc.level.getEntitiesOfClass(PitchEntity.class, mc.player.getBoundingBox().inflate(110))) if (PitchView.of(p).on()) return PitchView.of(p);
            return null;
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            PitchView v = view();
            if (v == null) { volume -= .03f; if (volume <= 0) stop(); return; }
            float want = .30f + .55f * Math.min(1, Math.max(v.mood[0], v.mood[1])); volume += (want - volume) * .06f; pitch = 1 + .05f * Math.min(1, Math.max(v.mood[0], v.mood[1]));
        }
    }
}
