package com.krolasyon.wendigo.dev;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Development only (never in the jar): plays a script of commands in a real client.
 *  Each line: "<ticks to wait> <what>" where what is /command, shot NAME, cam X Y Z YAW PITCH, watch DIST YAW HEIGHT FOV,
 *  rec NAME / rec stop, slow MS, lang CODE, fps NAME, seen, quit. */
@Mod.EventBusSubscriber(modid = "wendigo", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DevClient {
    private static final String SCRIPT = System.getenv("WENDIGO_SCRIPT");
    private static final String PRESET = System.getenv().getOrDefault("WENDIGO_WORLD", "flat");
    private static List<String> lines;
    private static int at, wait = -1, menu;
    private static boolean made;
    private static String rec;
    private static int frame;
    private static long fpsStart;
    private static int fpsFrames;
    private static String fpsName;
    static double[] watch;
    static volatile long tickMs = 50;
    private static long lastServer;
    private static final ExecutorService IO = Executors.newFixedThreadPool(2);

    private DevClient() {}

    @SubscribeEvent
    public static void drawn(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) {
        if (rec != null && e.getEntity().getVehicle() instanceof WendigoEntity && frame % 20 == 0) {
            var v = e.getEntity();
            WendigoMod.LOG.info("[DRAWN] {} {} {} pose {} sit {} bed {} at {} beast {}", v.yBodyRotO, v.yBodyRot, e.getPartialTick(), v.getPose(), v.getVehicle().shouldRiderSit(), v.getBedOrientation(), v.position(), v.getVehicle().position());
        }
    }

    /** every sound of a recording, with the time, so that it can be laid under the pictures where it was heard */
    @SubscribeEvent
    public static void sounded(net.minecraftforge.client.event.sound.PlaySoundSourceEvent e) {
        var x = e.getSound();
        if (rec == null || x.getSound() == null) return;
        double d = x.isRelative() ? 0 : Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new net.minecraft.world.phys.Vec3(x.getX(), x.getY(), x.getZ()));
        double far = x.getSound().getAttenuationDistance() * Math.max(1.0, x.getVolume());
        double gain = Math.min(1.0, x.getVolume()) * (x.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE ? 1 : Math.max(0, 1 - d / far));
        WendigoMod.LOG.info("[SND] {} {} {} {}", System.currentTimeMillis(), x.getSound().getPath(), String.format(java.util.Locale.ROOT, "%.3f", gain), String.format(java.util.Locale.ROOT, "%.3f", x.getPitch()));
    }

    /** what is really played, after the language was chosen */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void heard(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        if (SCRIPT != null && e.getSound() != null && e.getSound().getLocation().getPath().contains("own.") | e.getSound().getLocation().getPath().startsWith("voice."))
            WendigoMod.LOG.info("[DEV] HEARD {} -> {}", e.getOriginalSound().getLocation(), e.getSound().getLocation());
    }

    @SubscribeEvent
    public static void server(TickEvent.ServerTickEvent e) throws InterruptedException {
        if (SCRIPT == null || e.phase != TickEvent.Phase.END || tickMs <= 50) return;
        long now = System.currentTimeMillis();
        long left = lastServer + tickMs - now;
        if (left > 0 && left < 2000) Thread.sleep(left);
        lastServer = System.currentTimeMillis();
    }

    static void slow(long ms) {
        tickMs = ms;
        Minecraft mc = Minecraft.getInstance();
        try {
            for (Field f : Minecraft.class.getDeclaredFields()) {
                if (f.getType() != net.minecraft.client.DeltaTracker.Timer.class) continue;
                f.setAccessible(true);
                Object t = f.get(mc);
                for (Field g : t.getClass().getDeclaredFields())
                    if (g.getType() == float.class && java.lang.reflect.Modifier.isFinal(g.getModifiers())) { g.setAccessible(true); g.setFloat(t, ms); }
            }
        } catch (ReflectiveOperationException x) { WendigoMod.LOG.error("[DEV] timer", x); }
    }

    static void server(java.util.function.Consumer<ServerPlayer> f) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return;
        s.execute(() -> { ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID()); if (p != null) f.accept(p); });
    }

    static WendigoEntity beast() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        WendigoEntity best = null;
        for (var x : mc.level.entitiesForRendering())
            if (x instanceof WendigoEntity w && (best == null || w.distanceToSqr(mc.player) < best.distanceToSqr(mc.player))) best = w;
        return best;
    }

    @SubscribeEvent
    public static void camera(net.minecraftforge.client.event.ViewportEvent.ComputeFov e) {
        if (watch != null && watch[3] > 0) e.setFOV(watch[3]);
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent e) {
        if (SCRIPT == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (e.phase == TickEvent.Phase.START) {
            WendigoEntity w = watch == null ? null : beast();
            if (w != null && mc.player != null) {
                float pt = e.getTimer().getGameTimeDeltaPartialTick(true);
                double yaw = Math.toRadians(watch[1] + (watch.length > 4 ? net.minecraft.util.Mth.lerp(pt, w.yBodyRotO, w.yBodyRot) * watch[4] : 0));
                double wx = net.minecraft.util.Mth.lerp(pt, w.xo, w.getX()), wy = net.minecraft.util.Mth.lerp(pt, w.yo, w.getY()), wz = net.minecraft.util.Mth.lerp(pt, w.zo, w.getZ());
                double x = wx - Math.sin(yaw) * watch[0], z = wz + Math.cos(yaw) * watch[0], y = wy + watch[2] - 1.62;
                mc.player.setPos(x, y, z);
                mc.player.xo = mc.player.xOld = x; mc.player.yo = mc.player.yOld = y; mc.player.zo = mc.player.zOld = z;
                double ty = wy + (watch.length > 5 ? watch[5] : 1.9);
                float yr = (float) Math.toDegrees(Math.atan2(-(wx - x), wz - z));
                float xr = (float) -Math.toDegrees(Math.atan2(ty - (y + 1.62), watch[0]));
                mc.player.setYRot(yr); mc.player.yRotO = yr; mc.player.setXRot(xr); mc.player.xRotO = xr;
                mc.player.yHeadRot = mc.player.yHeadRotO = yr;
                mc.player.setDeltaMovement(0, 0, 0);
            }
            return;
        }
        if (fpsName != null) {
            fpsFrames++;
            long dt = System.nanoTime() - fpsStart;
            if (dt > 6_000_000_000L) { WendigoMod.LOG.info("[DEV] FPS {} {}", fpsName, String.format("%.2f", fpsFrames * 1e9 / dt)); fpsName = null; }
        }
        if (rec != null && mc.level != null) {
            NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path to = Path.of(rec, String.format("%05d_%d.jpg", frame++, System.currentTimeMillis()));
            IO.submit(() -> {
                try { img.writeToFile(new File(to.toString().replace(".jpg", ".png"))); } catch (Exception x) { WendigoMod.LOG.error("rec", x); } finally { img.close(); }
            });
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) throws Exception {
        if (SCRIPT == null || e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!made) {
            if (mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) mc.setScreen(new TitleScreen());
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++menu > 10) {
                made = true;
                lines = new ArrayList<>(Files.readAllLines(Path.of(SCRIPT)));
                lines.removeIf(s -> s.isBlank() || s.startsWith("#"));
                mc.options.renderDistance().set(Integer.getInteger("wendigo.rd", 6));
                mc.options.simulationDistance().set(6);
                mc.options.pauseOnLostFocus = false;
                mc.options.enableVsync().set(false);
                String join = System.getenv("WENDIGO_JOIN");
                if (join != null) {
                    net.minecraft.client.gui.screens.ConnectScreen.startConnecting(mc.screen, mc, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(join),
                            new net.minecraft.client.multiplayer.ServerData("test", join, net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null);
                    return;
                }
                String name = "dev" + System.currentTimeMillis();
                LevelSettings ls = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(name, ls, new WorldOptions(20261230L, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(PRESET.equals("flat") ? WorldPresets.FLAT : WorldPresets.NORMAL).createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.player == null || mc.level == null || lines == null) return;
        if (System.getenv("WENDIGO_JOIN") != null && beast() != null && mc.player.tickCount % 5 == 0) {
            WendigoEntity w = beast();
            WendigoMod.LOG.info("[SYNC] {} {} state {} clip {}", System.currentTimeMillis(), String.format("%.2f %.2f %.2f", w.getX(), w.getY(), w.getZ()), w.state(), w.loopAnim());
        }
        if (rec != null && beast() != null) {
            var r = com.krolasyon.wendigo.client.Rig.of(beast());
            if (r.palmError[0] >= 0 || r.palmError[1] >= 0) WendigoMod.LOG.info("[PALM] {} {} {}", String.format("%.3f", r.palmError[0]), String.format("%.3f", r.palmError[1]), String.format("slip %.3f", r.slip));
        }
        if (rec != null && beast() != null && !beast().getPassengers().isEmpty()) {
            WendigoEntity w = beast();
            var v = w.getPassengers().get(0);
            var sv = mc.getSingleplayerServer() == null ? null : mc.getSingleplayerServer().getPlayerList().getPlayer(v.getUUID());
            WendigoMod.LOG.info("[POSE] client {} server {} clip {} body {}", v.getPose(), sv == null ? "?" : sv.getPose() + "/" + sv.getForcedPose(), w.loopAnim(), String.format("w %.0f v %.0f/%.0f y %.0f", w.yBodyRot, ((net.minecraft.world.entity.LivingEntity) v).yBodyRotO, ((net.minecraft.world.entity.LivingEntity) v).yBodyRot, v.getYRot()));
        }
        if (mc.player.isDeadOrDying()) mc.player.respawn();
        if (at >= lines.size()) return;
        String l = lines.get(at);
        int sp = l.indexOf(' ');
        if (wait < 0) wait = Integer.parseInt(l.substring(0, sp));
        if (wait-- > 0) return;
        wait = -1;
        at++;
        run(l.substring(sp + 1).trim());
    }

    private static void run(String c) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        String[] a = c.split("\\s+");
        WendigoMod.LOG.info("[DEV] {}", c);
        if (c.startsWith("/")) { server(p -> p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c.substring(1))); return; }
        switch (a[0]) {
            case "shot" -> Screenshot.grab(mc.gameDirectory, a[1] + ".png", mc.getMainRenderTarget(), x -> {});
            case "hud" -> mc.options.hideGui = !mc.options.hideGui;
            case "slow" -> slow(Long.parseLong(a[1]));
            case "watch" -> { watch = a.length < 4 ? null : java.util.Arrays.stream(a).skip(1).mapToDouble(Double::parseDouble).toArray(); }
            case "cam" -> server(p -> p.teleportTo(p.serverLevel(), Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5])));
            case "fly" -> server(p -> { p.getAbilities().mayfly = true; p.getAbilities().flying = true; p.onUpdateAbilities(); });
            case "rec" -> { if (a[1].equals("stop")) rec = null; else { rec = a[1]; frame = 0; Files.createDirectories(Path.of(rec)); } }
            case "fps" -> { fpsName = a[1]; fpsFrames = 0; fpsStart = System.nanoTime(); }
            case "lang" -> { mc.getLanguageManager().setSelected(a[1]); mc.options.languageCode = a[1]; mc.reloadResourcePacks(); }
            case "code" -> DevBeast.run(a[1], a);
            case "quit" -> { IO.shutdown(); mc.stop(); }
            default -> WendigoMod.LOG.error("[DEV] unknown {}", c);
        }
    }
}
