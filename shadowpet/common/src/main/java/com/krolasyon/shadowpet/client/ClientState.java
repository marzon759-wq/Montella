package com.krolasyon.shadowpet.client;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.net.Msg;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;

/** What the client knows about its own shadow (for the menu) and the Shadow Mark it draws. */
public final class ClientState {
    private ClientState() {}

    public static boolean has, on, present, hidden, rescueOn, gripOn, dark, bright;
    public static int stage = 1, xp, from, next, pers, mode, cdScout, cdMark, cdGrip, cdRescue;
    public static String name = "";
    private static int clock, receivedAt;

    private static BlockPos mark;
    private static String markDim = "";
    private static int markLeft, markTotal;

    public static void handle(Msg m) {
        switch (m.type) {
            case "status" -> {
                has = true;
                on = m.b("on"); present = m.b("present"); hidden = m.b("hidden");
                stage = m.i("stage"); xp = m.i("xp"); from = m.i("from"); next = m.i("next");
                pers = m.i("pers"); mode = m.i("mode");
                cdScout = m.i("cdScout"); cdMark = m.i("cdMark"); cdGrip = m.i("cdGrip"); cdRescue = m.i("cdRescue");
                rescueOn = m.b("rescue"); gripOn = m.b("grip"); dark = m.b("dark"); bright = m.b("bright");
                name = m.s("name");
                receivedAt = clock;
            }
            case "mark" -> {
                int t = m.i("t");
                if (t <= 0) { mark = null; markLeft = 0; return; }
                mark = new BlockPos(m.i("x"), m.i("y"), m.i("z"));
                markDim = m.s("dim");
                markLeft = markTotal = t;
            }
            default -> { }
        }
    }

    /** a cooldown counted down since the server told us */
    public static int left(int ticks) { return Math.max(0, ticks - (clock - receivedAt)); }

    public static int markSecondsLeft() { return mark == null ? 0 : markLeft / 20; }

    public static double markDistance(Minecraft mc) {
        return mark == null || mc.player == null ? -1 : Math.sqrt(mark.distToCenterSqr(mc.player.position()));
    }

    public static void reset() {
        has = false;
        mark = null;
        markLeft = 0;
    }

    static void tick(Minecraft mc) {
        clock++;
        if (mark == null || mc.level == null || mc.player == null) return;
        if (--markLeft <= 0) { mark = null; return; }
        if (!mc.level.dimension().location().toString().equals(markDim)) return;
        if (mark.distToCenterSqr(mc.player.position()) > 160 * 160) return;
        ShadowConfig.Particles lvl = ShadowConfig.PARTICLES.get();
        int every = lvl == ShadowConfig.Particles.ALL ? 2 : 5;
        if (clock % every != 0) return;
        var r = mc.level.random;
        double x = mark.getX() + 0.5, y = mark.getY() + 1.05, z = mark.getZ() + 0.5;
        float life = Math.min(1f, markLeft / 60f);
        if (r.nextFloat() > life) return;
        // a thin rising column, and a slow dark ring at its foot
        mc.level.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, x + (r.nextDouble() - 0.5) * 0.15, y + r.nextDouble() * 0.5, z + (r.nextDouble() - 0.5) * 0.15, 0, 0.09, 0);
        double a = clock * 0.15;
        mc.level.addAlwaysVisibleParticle(ParticleTypes.REVERSE_PORTAL, true, x + Math.cos(a) * 0.7, y, z + Math.sin(a) * 0.7, 0, 0.02, 0);
        if (lvl == ShadowConfig.Particles.ALL) mc.level.addAlwaysVisibleParticle(ParticleTypes.REVERSE_PORTAL, true, x - Math.cos(a) * 0.7, y, z - Math.sin(a) * 0.7, 0, 0.02, 0);
    }
}
