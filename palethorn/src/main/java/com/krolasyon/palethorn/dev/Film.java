package com.krolasyon.palethorn.dev;

import com.krolasyon.palethorn.Palethorn;
import com.krolasyon.palethorn.entity.PalethornEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Timer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/** Development only: films the game at 60 pictures a second however slow the machine is, and plays the player. */
final class Film {
    private static final int SUB = 3;
    private static final Semaphore TICKS = new Semaphore(0);
    private static volatile boolean on;
    private static int sub, frame;
    private static Process ffmpeg;
    private static WritableByteChannel pipe;
    private static ByteBuffer buf;
    private static PrintWriter sounds;
    static String bot = "off";
    private static float aimYaw, aimPitch, vYaw, vPitch;
    private static int strafe = 1, botTick;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (on && e.phase == TickEvent.Phase.START) try { TICKS.tryAcquire(20, TimeUnit.SECONDS); } catch (InterruptedException x) { Thread.currentThread().interrupt(); }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent e) -> { if (e.phase == TickEvent.Phase.START) look(); else if (on) grab(); });
        MinecraftForge.EVENT_BUS.addListener((PlaySoundSourceEvent e) -> {
            if (!on) return;
            var s = e.getSound(); var c = Minecraft.getInstance().gameRenderer.getMainCamera(); Vec3 p = c.getPosition();
            sounds.printf(java.util.Locale.ROOT, "%d %s %.3f %.3f %d %b %.2f %.2f %.2f %.2f %.2f %.2f %.1f%n", frame, s.getSound().getLocation(), s.getVolume(), s.getPitch(), s.getSound().getAttenuationDistance(),
                    s.isRelative() || s.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, s.getX(), s.getY(), s.getZ(), p.x, p.y, p.z, c.getYRot());
            sounds.flush();
        });
        try {
            var f = Minecraft.class.getDeclaredField("timer"); f.setAccessible(true);
            f.set(Minecraft.getInstance(), new Timer(20, 0) {
                @Override public int advanceTime(long ms) {
                    if (!on) return super.advanceTime(ms);
                    sub = (sub + 1) % SUB; partialTick = sub / (float) SUB; tickDelta = 1f / SUB;
                    return sub == 0 ? 1 : 0;
                }
            });
        } catch (ReflectiveOperationException x) { throw new RuntimeException(x); }
    }

    static void start(String out) {
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getMainRenderTarget().width, h = mc.getMainRenderTarget().height;
        try {
            ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", w + "x" + h, "-framerate", "60", "-i", "-", "-vf", "vflip", "-c:v", "libx264", "-preset", "veryfast", "-crf", "15", "-pix_fmt", "yuv420p", out + ".mkv")
                    .redirectErrorStream(true).redirectOutput(new java.io.File(out + ".ff.log")).start();
            pipe = Channels.newChannel(ffmpeg.getOutputStream());
            sounds = new PrintWriter(out + ".sounds.txt");
        } catch (java.io.IOException x) { throw new RuntimeException(x); }
        buf = org.lwjgl.BufferUtils.createByteBuffer(w * h * 4);
        frame = 0; sub = 0; TICKS.drainPermits(); on = true;
    }

    static void stop() {
        if (!on) return;
        on = false; TICKS.release(1000);
        try { pipe.close(); ffmpeg.waitFor(); } catch (Exception x) { Palethorn.LOG.error("film", x); }
        sounds.close(); TICKS.drainPermits();
        Palethorn.LOG.info("[T] film frames={}", frame);
    }

    private static void grab() {
        var t = Minecraft.getInstance().getMainRenderTarget();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, t.frameBufferId);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1); GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0);
        buf.clear();
        GL11.glReadPixels(0, 0, t.width, t.height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        try { while (buf.hasRemaining()) pipe.write(buf); } catch (java.io.IOException x) { Palethorn.LOG.error("film", x); on = false; }
        frame++;
    }

    // ------------------------------------------------------------------ the player
    private static PalethornEntity prey(LocalPlayer p) {
        PalethornEntity best = null;
        for (var e : Minecraft.getInstance().level.entitiesForRendering())
            if (e instanceof PalethornEntity c && c.isAlive() && (best == null || c.distanceTo(p) < best.distanceTo(p))) best = c;
        return best;
    }

    static boolean preyAlive() { return prey(Minecraft.getInstance().player) != null; }

    static void bot(String s) {
        bot = s; LocalPlayer p = Minecraft.getInstance().player;
        aimYaw = p.getYRot(); aimPitch = p.getXRot();
        String[] k = s.split(" ");
        if (k.length > 1) aimYaw = Float.parseFloat(k[1]);
        if (k.length > 2) aimPitch = Float.parseFloat(k[2]);
    }

    /** the head turns like a hand moves a mouse: a damped spring, every picture */
    private static void look() {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (p == null || bot.equals("off") || !on) return;
        PalethornEntity c = prey(p);
        String m = bot.split(" ")[0];
        if (c != null && (m.equals("fight") || m.equals("back") || m.equals("watch"))) {
            Vec3 d = c.getPosition(mc.getFrameTime()).add(0, c.getBbHeight() * 0.62, 0).subtract(p.getEyePosition(mc.getFrameTime()));
            aimYaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90; aimPitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        } else if (c != null && m.equals("flee")) {
            Vec3 d = p.position().subtract(c.position()); aimYaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90; aimPitch = 4;
        }
        float dt = 1f / 60, w = m.equals("walk") ? 4 : 9;
        float ey = Mth.wrapDegrees(aimYaw - p.getYRot()), ep = aimPitch - p.getXRot();
        vYaw += (w * w * ey - 2 * w * vYaw) * dt; vPitch += (w * w * ep - 2 * w * vPitch) * dt;
        p.setYRot(p.getYRot() + vYaw * dt); p.setXRot(Mth.clamp(p.getXRot() + vPitch * dt, -89, 89));
    }

    static void tick() {
        if (on) TICKS.release();
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (p == null || !on) return;
        Options o = mc.options; String m = bot.split(" ")[0]; PalethornEntity c = prey(p);
        boolean f = false, b = false, l = false, r = false, s = false, j = false;
        botTick++;
        switch (m) {
            case "walk" -> f = true;
            case "run", "flee" -> { f = s = true; j = botTick % 24 == 0; }
            case "back" -> b = true;
            case "fight" -> {
                if (c == null) break;
                double d = Math.sqrt(Mth.square(c.getX() - p.getX()) + Mth.square(c.getZ() - p.getZ()));
                if (botTick % 34 == 0) strafe = -strafe;
                f = d > 2.9; s = d > 6; b = d < 2.0; l = strafe > 0; r = !l;
                float ready = p.getAttackStrengthScale(0);
                boolean facing = Math.abs(Mth.wrapDegrees(aimYaw - p.getYRot())) < 14;
                boolean hit = mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() == c;
                if (ready >= 1 && (facing && hit || p.isPassenger())) { mc.gameMode.attack(p, c); p.swing(InteractionHand.MAIN_HAND); }
                else if (facing && d > 3.6 && d < 6.5 && p.onGround() && !p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem())) { mc.gameMode.useItem(p, InteractionHand.MAIN_HAND); p.swing(InteractionHand.MAIN_HAND); }
            }
            default -> { }
        }
        if ((f || l || r || b) && p.horizontalCollision && p.onGround()) j = true;
        if (p.isInWater()) j = true;
        o.keyUp.setDown(f); o.keyDown.setDown(b); o.keyLeft.setDown(l); o.keyRight.setDown(r); o.keySprint.setDown(s); o.keyJump.setDown(j);
    }

    /** go x z  |  biome name : puts the player on the ground there */
    static void travel(String to) {
        Minecraft mc = Minecraft.getInstance(); var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        srv.execute(() -> {
            var sl = srv.overworld(); var sp = srv.getPlayerList().getPlayer(id); BlockPos at;
            if (to.matches("-?\\d+ -?\\d+")) at = new BlockPos(Integer.parseInt(to.split(" ")[0]), 64, Integer.parseInt(to.split(" ")[1]));
            else {
                var k = ResourceKey.create(Registries.BIOME, new ResourceLocation(to));
                var found = sl.findClosestBiome3d(h -> h.is(k), sp.blockPosition(), 6400, 32, 64);
                if (found == null) { Palethorn.LOG.info("[T] no {}", to); return; }
                at = found.getFirst();
            }
            sl.getChunk(at);
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            sp.teleportTo(at.getX() + 0.5, y, at.getZ() + 0.5);
            Palethorn.LOG.info("[T] {} at {} {} {}", to, at.getX(), y, at.getZ());
        });
    }
}
