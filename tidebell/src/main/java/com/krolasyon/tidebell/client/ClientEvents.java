package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.entity.Clockwork;
import com.krolasyon.tidebell.net.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.Set;

@Mod.EventBusSubscriber(modid = Tidebell.ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static KeyMapping key(String n, int k) { return new KeyMapping("key.tidebell." + n, k, "key.categories.tidebell"); }
    public static final KeyMapping HEAVY = key("heavy", GLFW.GLFW_KEY_R), ROLL = key("roll", GLFW.GLFW_KEY_LEFT_ALT), SHOOT = key("shoot", GLFW.GLFW_KEY_G), HEAL = key("heal", GLFW.GLFW_KEY_H);

    @Mod.EventBusSubscriber(modid = Tidebell.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(Tidebell.PUPPET.get(), PuppetRenderer::new); e.registerEntityRenderer(Tidebell.CLOCKWORK.get(), PuppetRenderer::new); e.registerEntityRenderer(Tidebell.CAMERA.get(), net.minecraft.client.renderer.entity.NoopRenderer::new); }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(HEAVY); e.register(ROLL); e.register(SHOOT); e.register(HEAL); }
        @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent e) { e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> Rig.reload()); }
    }

    static int wait; private static int lunge; private static float lungeK; private static boolean blocking;
    static boolean on() { Minecraft mc = Minecraft.getInstance(); return mc.player != null && Tidebell.inSea(mc.level); }
    static boolean free() { Minecraft mc = Minecraft.getInstance(); return on() && !CutPlayer.active() && !StoryHud.loading && mc.screen == null; }
    static void ask(String w) { LocalPlayer p = Minecraft.getInstance().player; Net.up(w, d -> d.putFloat("yaw", p.getYRot())); }

    /** the server accepted a move: step into it, towards whoever is in front */
    static void acted(String a) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (a.startsWith("slash") || a.equals("heavy")) {
            Clockwork c = p.level().getEntitiesOfClass(Clockwork.class, p.getBoundingBox().inflate(6), q -> q.isAlive()).stream().filter(q -> Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(q.getX() - p.getX()), q.getZ() - p.getZ())) - p.getYRot())) < 60).min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
            double d = c == null ? 3 : c.distanceTo(p) - 1.7; Vec3 v = c == null ? Vec3.directionFromRotation(0, p.getYRot()) : c.position().subtract(p.position()).multiply(1, 0, 1).normalize(); v = v.scale(Mth.clamp(d * .22, 0, a.equals("slash3") ? .6 : .42)); p.setDeltaMovement(v.x, p.getDeltaMovement().y, v.z);
        }
    }
    public static void roll() {
        LocalPlayer p = Minecraft.getInstance().player; if (!StoryHud.armed || StoryHud.st < .18f || !p.onGround()) return; float f = p.input.forwardImpulse, s = p.input.leftImpulse; if (f == 0 && s == 0) f = -1;
        float yaw = p.getYRot() - (float) Math.toDegrees(Math.atan2(s, f)); Vec3 v = Vec3.directionFromRotation(0, yaw).scale(.82); p.setDeltaMovement(v.x, .08, v.z); Mover.of(p).yaw = yaw; ask("roll");
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft mc = Minecraft.getInstance(); AutoTest.tick(); if (mc.isPaused()) return;
        if (mc.player == null) { if (CutPlayer.active() || !StoryHud.goal.isEmpty()) { StoryHud.reset(); } wait = 0; return; }
        StoryHud.tick(); if (!on()) return;
        mc.getMusicManager().stopPlaying(); Music.wind(true); CutPlayer.tick();
        if (StoryHud.loading && mc.screen == null && mc.level.hasChunk(mc.player.chunkPosition().x, mc.player.chunkPosition().z)) { if (++wait == 50 || wait > 50 && wait % 40 == 0) Net.up("ready", d -> {}); }
        if (CutPlayer.active()) { boolean h = mc.screen == null && InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_SPACE); StoryHud.skip = h ? StoryHud.skip + .05f : 0; if (StoryHud.skip >= 1) { StoryHud.skip = 0; Net.up("skip", d -> {}); } }
        else if (mc.options.getCameraType() == CameraType.FIRST_PERSON) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        while (HEAVY.consumeClick()) if (free()) ask("heavy"); while (ROLL.consumeClick()) if (free()) roll(); while (SHOOT.consumeClick()) if (free()) ask("shoot"); while (HEAL.consumeClick()) if (free()) ask("heal");
        if (blocking && !(mc.options.keyUse.isDown() && free()) && !AutoTest.on()) block(false);
    }
    public static void block(boolean b) { if (b == blocking) return; blocking = b; ask(b ? "block" : "unblock"); if (!b) { LocalPlayer p = Minecraft.getInstance().player; if (Mover.of(p).playing().equals("block")) Mover.of(p).play(p, "none", p.tickCount); } }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Pre e) { if (!free() || e.getAction() != 1) return; Options o = Minecraft.getInstance().options; if (o.keyAttack.matchesMouse(e.getButton())) ask("light"); if (o.keyUse.matchesMouse(e.getButton())) block(true); }
    @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered e) { if (on()) { e.setCanceled(true); e.setSwingHand(false); } }
    @SubscribeEvent public static void move(MovementInputUpdateEvent e) {
        if (!on()) return; var i = e.getInput(); LocalPlayer p = (LocalPlayer) e.getEntity(); AutoTest.input(i);
        String a = Mover.of(p).playing(); if (CutPlayer.active() || StoryHud.loading || a.equals("dead")) { i.forwardImpulse = i.leftImpulse = 0; i.jumping = i.shiftKeyDown = i.up = i.down = i.left = i.right = false; return; }
        float k = a.startsWith("slash") || a.equals("heavy") || a.equals("shoot") || a.equals("roll") ? .15f : a.equals("block") || a.equals("heal") ? .45f : 1; i.forwardImpulse *= k; i.leftImpulse *= k; if (k < 1) { i.jumping = false; p.setSprinting(false); }
    }

    @SubscribeEvent public static void player(RenderPlayerEvent.Pre e) { if (!Tidebell.inSea(e.getEntity().level())) return; e.setCanceled(true); boolean cut = CutPlayer.active(); Mover.render(e.getEntity(), "cakir", StoryHud.armed && (!cut || Mover.of(e.getEntity()).playing().equals("guard")), StoryHud.fight && !cut, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick()); }
    @SubscribeEvent public static void hand(RenderHandEvent e) { if (on()) e.setCanceled(true); }
    private static final Set<net.minecraft.resources.ResourceLocation> HIDE = Set.of(VanillaGuiOverlay.PLAYER_HEALTH.id(), VanillaGuiOverlay.FOOD_LEVEL.id(), VanillaGuiOverlay.ARMOR_LEVEL.id(), VanillaGuiOverlay.EXPERIENCE_BAR.id(), VanillaGuiOverlay.HOTBAR.id(), VanillaGuiOverlay.CROSSHAIR.id(), VanillaGuiOverlay.ITEM_NAME.id(), VanillaGuiOverlay.AIR_LEVEL.id(), VanillaGuiOverlay.VIGNETTE.id(), VanillaGuiOverlay.POTION_ICONS.id());
    @SubscribeEvent public static void overlay(RenderGuiOverlayEvent.Pre e) { if (on() && HIDE.contains(e.getOverlay().id())) e.setCanceled(true); }
    @SubscribeEvent public static void gui(RenderGuiEvent.Post e) { if (on() || StoryHud.loading) StoryHud.draw(e.getGuiGraphics(), e.getPartialTick()); }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e) { if (!on()) return; float s = StoryHud.shakeNow(0); if (s > 0) { double t = (Minecraft.getInstance().level.getGameTime() + e.getPartialTick()) * 2.7; e.setPitch(e.getPitch() + (float) Math.sin(t * 1.3) * s * 2); e.setRoll((float) Math.sin(t) * s * 2.4f); e.setYaw(e.getYaw() + (float) Math.cos(t * 1.7) * s * 1.2f); } }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e) { if (CutPlayer.active() && e.usedConfiguredFov()) e.setFOV(CutPlayer.fov((float) e.getPartialTick())); }
    @SubscribeEvent public static void sound(PlaySoundEvent e) { if (on() && e.getSound() != null && e.getSound().getLocation().getNamespace().equals("minecraft") && e.getSound().getLocation().getPath().endsWith(".step")) e.setSound(null); }
    @SubscribeEvent public static void out(ClientPlayerNetworkEvent.LoggingOut e) { CutPlayer.stop(); StoryHud.reset(); Music.play(""); Music.wind(false); blocking = false; }
}
