package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * The weather it brings. Out in the cold at night a fog comes down; when it is near, the fog closes in and goes grey,
 * snow blows across your view, the wind moans through the trees; when it runs at you your heart is in your ears and
 * the world closes to a few trees around you. When it screams the view shakes.
 */
public final class Dread {
    private Dread() {}

    /** smoothed 0..1: the cold night fog; how near it is; how close it is to catching you */
    static float cold, near, hunt, shake;
    static float coldT, nearT, huntT;
    static int windT, beatT;
    static boolean inCold;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        var p = mc.player;
        inCold = Senses.cold(mc.level, p.blockPosition());
        float night = Senses.night(mc.level) ? 1f : mc.level.isRaining() ? 0.35f : 0f;
        coldT = inCold ? 0.45f + 0.55f * night : 0f;
        nearT = 0f;
        huntT = 0f;
        boolean scream = false;
        double best = 1e9;
        for (WendigoEntity w : mc.level.getEntitiesOfClass(WendigoEntity.class, new AABB(p.blockPosition()).inflate(96))) {
            if (!w.isAlive()) continue;
            double d = w.distanceTo(p);
            best = Math.min(best, d);
            nearT = Math.max(nearT, (float) Mth.clamp(1 - (d - 12) / 80, 0, 1));
            if (w.state() == WendigoEntity.CHASE) huntT = Math.max(huntT, (float) Mth.clamp(1 - (d - 4) / 40, 0, 1));
            if (w.screaming() && d < 64) scream = true;
        }
        cold += (coldT - cold) * 0.01f;
        near += (nearT - near) * 0.02f;
        hunt += (huntT - hunt) * (huntT > hunt ? 0.08f : 0.02f);
        shake = scream ? Math.min(1f, shake + 0.15f) : shake * 0.9f;

        float dread = Math.max(cold * 0.6f, Math.max(near, hunt));
        // snow driven across your view
        if (inCold && dread > 0.15f && !Senses.indoors(mc.level, p.blockPosition())) {
            int n = (int) (dread * 9);
            var r = p.getRandom();
            for (int i = 0; i < n; i++) {
                double x = p.getX() + (r.nextDouble() - 0.5) * 24, y = p.getY() + r.nextDouble() * 10 - 2, z = p.getZ() + (r.nextDouble() - 0.5) * 24;
                mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.18 + r.nextDouble() * 0.1, -0.06, 0.05);
            }
        }
        // the wind
        if (--windT <= 0 && inCold && dread > 0.2f) {
            windT = 240 + p.getRandom().nextInt(80);
            mc.level.playLocalSound(p.getX(), p.getY() + 1, p.getZ(), ModSounds.get("wind"), SoundSource.AMBIENT, 0.25f + dread * 0.5f, 0.9f + p.getRandom().nextFloat() * 0.2f, false);
        }
        // your heart
        if (hunt > 0.25f && --beatT <= 0) {
            beatT = (int) Mth.lerp(hunt, 24, 9);
            mc.level.playLocalSound(p.getX(), p.getY() + 1, p.getZ(), ModSounds.get("heartbeat"), SoundSource.PLAYERS, 0.4f + hunt * 0.6f, 1f, false);
        }
    }

    /** how far you can see: null leaves the game's own fog alone */
    public static float[] fog(float nearPlane, float farPlane) {
        float d = Math.max(cold * 0.75f, Math.max(near, hunt * 1.2f));
        if (d < 0.01f) return null;
        float far = farPlane;
        far = Math.min(far, Mth.lerp(cold * 0.75f, farPlane, 40f));
        far = Math.min(far, Mth.lerp(near, farPlane, 22f));
        far = Math.min(far, Mth.lerp(Math.min(1f, hunt * 1.2f), farPlane, 12f));
        float nr = Math.min(nearPlane, far * 0.05f);
        return new float[]{nr, far};
    }

    public static float[] fogColor(float r, float g, float b) {
        float d = Math.max(cold * 0.75f, Math.max(near, hunt));
        if (d < 0.01f) return null;
        Minecraft mc = Minecraft.getInstance();
        float day = mc.level == null ? 0f : 1f - (Senses.night(mc.level) ? 1f : 0f) * 0.85f;
        float lum = Mth.lerp(day, 0.05f, 0.62f);
        float tr = lum * 0.92f, tg = lum * 0.96f, tb = lum * 1.06f;
        // closer to it, the grey goes colder and darker
        tr *= 1 - 0.35f * hunt;
        tg *= 1 - 0.30f * hunt;
        return new float[]{Mth.lerp(d, r, tr), Mth.lerp(d, g, tg), Mth.lerp(d, b, tb)};
    }

    public static float[] shake(float pt) {
        if (shake < 0.01f) return null;
        long n = System.nanoTime();
        float k = shake * 1.6f;
        return new float[]{(float) Math.sin(n * 4.1e-8) * k, (float) Math.sin(n * 3.3e-8) * k, (float) Math.sin(n * 5.7e-8) * k * 1.4f};
    }
}
