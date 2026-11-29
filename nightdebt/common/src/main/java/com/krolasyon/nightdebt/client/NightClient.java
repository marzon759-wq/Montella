package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.ClientCompat;
import com.krolasyon.nightdebt.entity.CrackEntity;
import com.krolasyon.nightdebt.registry.ModEntities;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The world as the debt makes you see and hear it: a darker sky, nearer fog, sounds that come out wrong, stars at noon,
 * a bed creaking where there are no beds; and, when you have been awake too long, things that are not there.
 */
public final class NightClient {
    private NightClient() {}

    static final RandomSource R = RandomSource.create();
    static int t, nextCreak = 1200, nextStars = 2400, starsT, nextFake = 600, nextFakeMob = 900, debtPulse, blinkT, nextBlink = 200;
    static float crack, crackO, stars, starsO, veil, veilO;
    static boolean saidStars, saidCreak;
    static final List<int[]> FAKES = new ArrayList<>();

    public static void debtRose() { debtPulse = 60; }
    public static int debtPulse() { return debtPulse; }

    /** how dark the sky's veil is (0..1) */
    public static float veil(float pt) { return Mth.lerp(pt, veilO, veil); }
    /** how bright the stars are at a time they should not be (0..1) */
    public static float stars(float pt) { return Mth.lerp(pt, starsO, stars); }
    /** how far inside a crack the camera is (0..1) */
    public static float crackDark(float pt) { return Mth.lerp(pt, crackO, crack); }

    public static float blink(float pt) {
        if (blinkT <= 0) return 0;
        float k = blinkT / 8f;
        return Mth.sin(k * Mth.PI);
    }

    static boolean live() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null && ClientState.on;
    }

    static boolean inVault() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ClientState.vault || mc.level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
        return Sets.inVault(new net.minecraft.core.BlockPos(ClientState.vx, ClientState.vy, ClientState.vz), mc.player.getX(), mc.player.getY(), mc.player.getZ());
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        crackO = crack; starsO = stars; veilO = veil;
        if (mc.level == null || mc.player == null) { FAKES.clear(); return; }
        t++;
        if (debtPulse > 0) debtPulse--;
        // inside a crack?
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        float inside = 0;
        for (CrackEntity c : mc.level.getEntitiesOfClass(CrackEntity.class, mc.player.getBoundingBox().inflate(30))) {
            double s = c.size();
            if (s <= 0.1) continue;
            double dx = cam.x - c.getX(), dy = (cam.y - c.getY()) * 0.8, dz = cam.z - c.getZ();
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            inside = Math.max(inside, (float) Mth.clamp((s - d) / 3.0 + 0.0, 0, 1));
        }
        crack = Mth.approach(crack, inside, 0.08f);
        long day = mc.level.getDayTime() % 24000L;
        boolean isDay = day < 12500 || day > 23500;
        float daylight = isDay ? 1f : 0f;
        // the sky thins as the debt grows
        // the Hollow's own light is never quite right, and it gets worse with the debt
        float want = ClientState.on ? Math.min(0.66f, 0.14f + ClientState.debt * 0.075f) * daylight : 0f;
        if (crack > 0) want = Math.max(want, 0.92f * crack);
        veil = Mth.approach(veil, want, 0.01f);
        // stars at noon, now and then
        if (starsT > 0) starsT--;
        if (live() && isDay && ClientState.debt >= 2 && --nextStars <= 0) {
            nextStars = 2400 + R.nextInt(3600) - ClientState.debt * 100;
            starsT = 160 + R.nextInt(100);
            if (!saidStars) { saidStars = true; StoryHud.say("think.stars"); }
        }
        float sw = (starsT > 0 ? 0.9f : 0f);
        if (crack > 0) sw = Math.max(sw, crack);
        stars = Mth.approach(stars, sw, 0.02f);
        // the lids come down by themselves when you are this tired
        if (blinkT > 0) blinkT--;
        if (live() && ClientState.wake > 80 && --nextBlink <= 0) { blinkT = 8; nextBlink = 120 + R.nextInt(240); }
        eyesTick(mc);
        if (ClientState.on) heart(mc);
        if (!live() || inVault()) { clearFakes(); return; }
        // a bed creaks, far off
        if (ClientState.debt >= 1 && --nextCreak <= 0) {
            nextCreak = 1400 + R.nextInt(2400) - Math.min(900, ClientState.debt * 80);
            Vec3 p = around(mc, 14, 24);
            mc.level.playLocalSound(p.x, p.y, p.z, ModSounds.get("creak"), SoundSource.AMBIENT, 1.2f, 0.85f + R.nextFloat() * 0.3f, false);
            if (!saidCreak && R.nextInt(2) == 0) { saidCreak = true; StoryHud.say("think.creak"); }
        }
        // the tired mind fills the quiet: blocks breaking, steps, a groan, the whisper
        if (ClientState.wake > 55 && --nextFake <= 0) {
            nextFake = 300 + R.nextInt(600) - (int) (ClientState.wake * 2);
            Vec3 p = around(mc, 5, 14);
            SoundEvent[] fakes = {SoundEvents.STONE_BREAK, SoundEvents.GRAVEL_BREAK, SoundEvents.ZOMBIE_AMBIENT, SoundEvents.WOODEN_DOOR_OPEN,
                    SoundEvents.SKELETON_STEP, SoundEvents.CREEPER_PRIMED, ModSounds.get("whisper"), SoundEvents.GRASS_STEP, SoundEvents.CHEST_OPEN};
            SoundEvent s = fakes[R.nextInt(fakes.length)];
            mc.level.playLocalSound(p.x, p.y, p.z, s, SoundSource.HOSTILE, 0.9f, 0.9f + R.nextFloat() * 0.2f, false);
        }
        // and, past that, things standing at the edge of your eye
        if (ClientState.wake > 72 && --nextFakeMob <= 0) {
            nextFakeMob = 600 + R.nextInt(900) - (int) (ClientState.wake * 3);
            fakeMob(mc);
        }
        tickFakes(mc);
    }

    /** a point on the ground some way round the player, behind them more often than not */
    static Vec3 around(Minecraft mc, double r0, double r1) {
        float yaw = mc.player.getYRot();
        double a = Math.toRadians(yaw + 90 + 180 + (R.nextDouble() - 0.5) * 220);
        double d = r0 + R.nextDouble() * (r1 - r0);
        return new Vec3(mc.player.getX() + Math.cos(a) * d, mc.player.getY() + 0.5, mc.player.getZ() + Math.sin(a) * d);
    }

    static int nextId = -424242;

    /** something stands at the side of your view; look at it and it is gone */
    static void fakeMob(Minecraft mc) {
        float yaw = mc.player.getYRot();
        double side = R.nextBoolean() ? 1 : -1;
        double a = Math.toRadians(yaw + 90 + side * (45 + R.nextDouble() * 25));
        double d = 12 + R.nextDouble() * 10;
        double x = mc.player.getX() + Math.cos(a) * d, z = mc.player.getZ() + Math.sin(a) * d;
        int y = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        if (Math.abs(y - mc.player.getY()) > 8) return;
        EntityType<?> type = R.nextInt(3) == 0 ? EntityType.ZOMBIE : R.nextBoolean() ? ModEntities.ECHO.get() : ModEntities.SLEEPLESS.get();
        Entity e = type.create(mc.level);
        if (e == null) return;
        int id = nextId--;
        e.setId(id);
        e.moveTo(x, y, z, (float) Math.toDegrees(Math.atan2(mc.player.getZ() - z, mc.player.getX() - x)) - 90f, 0);
        e.setYHeadRot(e.getYRot());
        e.setSilent(true);
        ClientCompat.addClientEntity(mc.level, e);
        FAKES.add(new int[]{id, 0});
    }

    static void tickFakes(Minecraft mc) {
        for (int i = FAKES.size() - 1; i >= 0; i--) {
            int[] f = FAKES.get(i);
            f[1]++;
            Entity e = mc.level.getEntity(f[0]);
            boolean seen = false;
            if (e != null) {
                Vec3 to = e.position().add(0, 1, 0).subtract(mc.player.getEyePosition()).normalize();
                seen = mc.player.getViewVector(1f).dot(to) > 0.9;
            }
            if (e == null || seen || f[1] > 140) {
                if (e != null) {
                    for (int k = 0; k < 12; k++) mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, e.getX() + R.nextGaussian() * 0.2, e.getY() + R.nextDouble() * 2, e.getZ() + R.nextGaussian() * 0.2, 0, 0.02, 0);
                    mc.level.removeEntity(f[0], Entity.RemovalReason.DISCARDED);
                }
                FAKES.remove(i);
            }
        }
    }

    static void clearFakes() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) for (int[] f : FAKES) mc.level.removeEntity(f[0], Entity.RemovalReason.DISCARDED);
        FAKES.clear();
    }

    // ------------------------------------------------------------------ eyes in the dark, and a heart that knows before you do
    /** pairs of eyes: x, y, z, age, life, blink phase */
    static final List<double[]> EYES = new ArrayList<>();
    static int nextEyes = 400, beatT;

    static void eyesTick(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1f);
        for (int i = EYES.size() - 1; i >= 0; i--) {
            double[] e = EYES.get(i);
            e[3]++;
            Vec3 to = new Vec3(e[0], e[1], e[2]).subtract(eye);
            double d = to.length();
            // look straight at them, or come close, and they are not there
            if (e[3] > e[4] || d < 8 || look.dot(to.normalize()) > 0.985) EYES.remove(i);
        }
        if (!live() || inVault() || ClientState.act < 1) return;
        long day = mc.level.getDayTime() % 24000L;
        boolean dark = (day > 13000 && day < 23000) || mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, mc.player.blockPosition()) < 6;
        if (!dark || --nextEyes > 0) return;
        nextEyes = 300 + R.nextInt(500) - Math.min(250, ClientState.debt * 50);
        for (int tries = 0; tries < 8; tries++) {
            float yaw = mc.player.getYRot() + (R.nextBoolean() ? 1 : -1) * (35 + R.nextFloat() * 40);
            double a = Math.toRadians(yaw + 90), d = 14 + R.nextDouble() * 16;
            double x = mc.player.getX() + Math.cos(a) * d, z = mc.player.getZ() + Math.sin(a) * d;
            int y = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            if (Math.abs(y - mc.player.getY()) > 10) continue;
            var bp = net.minecraft.core.BlockPos.containing(x, y + 1, z);
            if (mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, bp) > 4) continue;
            EYES.add(new double[]{x, y + 1.5 + R.nextDouble() * 0.6, z, 0, 200 + R.nextInt(200), R.nextDouble() * 6});
            break;
        }
    }

    /** the eyes as little quads facing the camera: x, y, z, r, g, b, a per vertex, relative to the camera */
    public static float[] eyeQuads(Vec3 cam, float pt) {
        if (EYES.isEmpty()) return null;
        float[] out = new float[EYES.size() * 2 * 4 * 7];
        int o = 0;
        for (double[] e : EYES) {
            double age = e[3] + pt;
            float fade = (float) Math.min(1, Math.min(age / 30.0, (e[4] - age) / 20.0));
            // they blink, slowly
            double bl = Math.sin(age * 0.05 + e[5]);
            float open = bl > 0.96 ? 0.2f : 1f;
            Vec3 c = new Vec3(e[0], e[1], e[2]).subtract(cam);
            Vec3 f = c.normalize();
            Vec3 right = new Vec3(-f.z, 0, f.x).normalize();
            Vec3 up = right.cross(f).normalize();
            for (int k = -1; k <= 1; k += 2) {
                Vec3 m = c.add(right.scale(k * 0.16));
                double hw = 0.07, hh = 0.045 * open;
                double[][] corners = {{-hw, -hh}, {hw, -hh}, {hw, hh}, {-hw, hh}};
                for (double[] q : corners) {
                    Vec3 v = m.add(right.scale(q[0])).add(up.scale(q[1]));
                    out[o++] = (float) v.x; out[o++] = (float) v.y; out[o++] = (float) v.z;
                    out[o++] = 0.95f; out[o++] = 0.92f; out[o++] = 0.8f; out[o++] = 0.9f * fade;
                }
            }
        }
        return out;
    }

    /** your heart speeds up before you have seen what is near */
    static void heart(Minecraft mc) {
        if (beatT > 0) { beatT--; return; }
        var near = mc.level.getEntitiesOfClass(com.krolasyon.nightdebt.entity.SleeplessEntity.class, mc.player.getBoundingBox().inflate(20), e -> e.getId() >= 0);
        if (near.isEmpty()) return;
        double d = near.get(0).distanceTo(mc.player);
        beatT = (int) Mth.clamp(d * 1.6, 9, 32);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.get("heartbeat"), 1f, (float) Mth.clamp(1.4 - d / 30, 0.4, 1.2)));
    }

    // ------------------------------------------------------------------ fog
    /** {near, far} for the terrain fog, or null to leave it */
    public static float[] fog(float near, float far) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        if (inVault()) return new float[]{2f, Math.min(far, 46f)};
        if (!ClientState.on && crack <= 0) return null;
        float k = 1f - Math.min(0.5f, ClientState.debt * 0.05f);
        float f = far * k;
        float n = Math.min(near, f * (0.8f - Math.min(0.45f, ClientState.debt * 0.05f)));
        if (crack > 0) {
            f = Mth.lerp(crack, f, 9f);
            n = Mth.lerp(crack, n, 0f);
        }
        return new float[]{n, Math.max(8f, f)};
    }

    /** the fog's colour, darkened */
    public static float[] fogColor(float r, float g, float b) {
        if (inVault()) return new float[]{0.01f, 0.01f, 0.03f};
        float v = Math.max(veil(1f) * 0.8f, crack);
        if (v <= 0) return null;
        float k = 1f - v;
        return new float[]{r * k + 0.01f * v, g * k + 0.01f * v, b * k + 0.03f * v};
    }

    // ------------------------------------------------------------------ sound
    /** sounds come out wrong: a little off pitch with the debt, and inside a crack, almost nothing at all */
    public static SoundInstance sound(SoundInstance s) {
        if (s == null || s instanceof TickableSoundInstance || s.isRelative() || s.getSource() == SoundSource.MUSIC
                || s.getSource() == SoundSource.MASTER || s.getSource() == SoundSource.VOICE) return s;
        if (!ClientState.on || inVault()) return s;
        float vol = 1f, pitch = 1f;
        if (crack > 0.3f) vol = 0.18f;
        if (ClientState.debt >= 2) pitch = 1f + (R.nextFloat() - 0.6f) * Math.min(0.35f, ClientState.debt * 0.035f);
        if (vol == 1f && pitch == 1f) return s;
        return new Bent(s, vol, pitch);
    }

    /** a sound with its volume and pitch bent */
    static final class Bent implements SoundInstance {
        final SoundInstance s;
        final float vol, pitch;

        Bent(SoundInstance s, float vol, float pitch) { this.s = s; this.vol = vol; this.pitch = pitch; }

        @Override public net.minecraft.resources.ResourceLocation getLocation() { return s.getLocation(); }
        @Override public net.minecraft.client.sounds.WeighedSoundEvents resolve(net.minecraft.client.sounds.SoundManager m) { return s.resolve(m); }
        @Override public net.minecraft.client.resources.sounds.Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return s.isLooping(); }
        @Override public boolean isRelative() { return s.isRelative(); }
        @Override public int getDelay() { return s.getDelay(); }
        @Override public float getVolume() { return s.getVolume() * vol; }
        @Override public float getPitch() { return s.getPitch() * pitch; }
        @Override public double getX() { return s.getX(); }
        @Override public double getY() { return s.getY(); }
        @Override public double getZ() { return s.getZ(); }
        @Override public Attenuation getAttenuation() { return s.getAttenuation(); }
        @Override public boolean canStartSilent() { return s.canStartSilent(); }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }
}
