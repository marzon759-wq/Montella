package com.krolasyon.palethorn.dev;

import com.krolasyon.palethorn.Palethorn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;

/** Development only, left out of the jar: runs a script (wait n | cmd ... | shot name | key fwd on|off | log | quit) in a throwaway flat world. */
public final class AutoTest {
    private static final ArrayDeque<String> LINES = new ArrayDeque<>();
    private static int wait = 40;
    private static boolean made;

    public static void init() throws java.io.IOException {
        for (String l : Files.readAllLines(Path.of(System.getProperty("palethorn.autotest")))) if (!l.isBlank() && !l.startsWith("#")) LINES.add(l.trim());
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> { if (e.phase == TickEvent.Phase.END) { Film.tick(); tick(); } });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!made) {
            if (mc.screen == null || mc.getOverlay() != null || --wait > 0) return;
            made = true;
            Film.init();
            if (System.getenv("PALETHORN_WORLD") != null) { mc.createWorldOpenFlows().loadLevel(new TitleScreen(), System.getenv("PALETHORN_WORLD")); wait = 60; return; }
            boolean flat = System.getenv("PALETHORN_SEED") == null; long seed = flat ? 1962L : Long.parseLong(System.getenv("PALETHORN_SEED"));
            mc.options.pauseOnLostFocus = false;
            mc.options.gamma().set(1.0);
            mc.options.autoJump().set(true);
            mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
            LevelSettings ls = new LevelSettings("t" + System.currentTimeMillis(), GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(ls.levelName(), ls, new WorldOptions(seed, !flat, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(flat ? WorldPresets.FLAT : WorldPresets.NORMAL).createWorldDimensions());
            wait = 60;
            return;
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen)) mc.setScreen(null);
        while (--wait <= 0) {
            String l = LINES.poll();
            if (l == null) { mc.stop(); return; }
            String[] a = l.split(" ", 2);
            switch (a[0]) {
                case "wait" -> { wait = Integer.parseInt(a[1]); return; }
                case "cmd" -> { var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID(); srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.getPlayerList().getPlayer(id).createCommandSourceStack().withPermission(4).withSuppressedOutput(), a[1])); }
                case "shot" -> Screenshot.grab(mc.gameDirectory, a[1] + ".png", mc.getMainRenderTarget(), c -> {});
                case "gui" -> mc.options.hideGui = a[1].equals("off");
                case "key" -> { String[] k = a[1].split(" "); (switch (k[0]) { case "use" -> mc.options.keyUse; case "sprint" -> mc.options.keySprint; default -> mc.options.keyUp; }).setDown(k[1].equals("on")); }
                case "persp" -> mc.options.setCameraType(net.minecraft.client.CameraType.values()[Integer.parseInt(a[1])]);
                case "rec" -> { String[] k = a[1].split(" "); for (int i = Integer.parseInt(k[1]); i > 0; i--) { LINES.addFirst("wait 1"); LINES.addFirst("shot " + k[0] + "_" + String.format("%04d", i)); } }
                case "watch" -> { String[] k = a[1].split(" "); int n = Integer.parseInt(k[1]);
                    for (int i = n; i > 0; i--) { if (k.length > 2) LINES.addFirst("shot " + k[0] + i); LINES.addFirst("log " + k[0] + i); LINES.addFirst("wait 10"); } }
                case "respawn" -> mc.player.respawn();
                case "log" -> { var srv = mc.getSingleplayerServer(); String tag = a.length > 1 ? a[1] : ""; srv.execute(() -> srv.overworld().getAllEntities().forEach(e -> { if (e instanceof com.krolasyon.palethorn.entity.PalethornEntity p) {
                    var n = p.getNavigation(); var path = n.getPath();
                    Palethorn.LOG.info("[T] {} pos={} act={} low={} climb={} hp={} fps={} tgt={} path={} me={}", tag, String.format("%.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()), p.action(), p.isLow(), p.isClimbing(), p.getHealth(), mc.getFps(),
                            p.getTarget() != null, path == null ? "none" : path.getNextNodeIndex() + "/" + path.getNodeCount() + (path.canReach() ? "" : "!"), String.format("%.1f %.1f %.1f hp %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getHealth())); } })); }
                case "cam" -> { if (a[1].equals("off")) { mc.setCameraEntity(mc.player); break; } String[] k = a[1].split(" "); var c = new net.minecraft.world.entity.decoration.ArmorStand(mc.level, 0, 0, 0);
                    c.moveTo(Double.parseDouble(k[0]), Double.parseDouble(k[1]) - c.getEyeHeight(), Double.parseDouble(k[2]), Float.parseFloat(k[3]), Float.parseFloat(k[4])); c.setYHeadRot(c.getYRot()); c.yHeadRotO = c.getYRot(); c.setOldPosAndRot(); mc.setCameraEntity(c); }
                case "untildead" -> { int n = Integer.parseInt(a[1]); if (n > 0 && Film.preyAlive()) { LINES.addFirst("untildead " + (n - 1)); wait = 1; return; } }
                case "clean" -> { mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.getToasts().clear(); mc.gui.getChat().clearMessages(true); }
                case "go" -> Film.travel(a[1]);
                case "bot" -> Film.bot(a[1]);
                case "film" -> { if (a[1].equals("stop")) Film.stop(); else Film.start(a[1]); }
                case "quit" -> { mc.stop(); return; }
                default -> Palethorn.LOG.warn("[T] ? {}", l);
            }
        }
    }
}
