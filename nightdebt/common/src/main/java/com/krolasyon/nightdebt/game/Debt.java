package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.net.Net;
import com.krolasyon.nightdebt.registry.ModItems;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.story.Story;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * The two numbers that run the game. NIGHT DEBT: every night you sleep through is kept, +1 each time; the more you
 * owe, the darker the sky, the closer the fog, the more the cracks. WAKEFULNESS: how long you have gone without sleep;
 * high, and you start to see and hear what is not there; full, and you pass out where you stand (and that counts too).
 */
public final class Debt {
    private Debt() {}

    /** how long it takes to go from rested to falling over: about forty real minutes */
    static final float WAKE_PER_SEC = 100f / (40 * 60);

    public static CompoundTag d(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        if (!t.contains("nightdebt_debt")) t.put("nightdebt_debt", new CompoundTag());
        return t.getCompound("nightdebt_debt");
    }

    public static int debt(ServerPlayer p) { return d(p).getInt("debt"); }
    public static float wake(ServerPlayer p) { return d(p).getFloat("wake"); }

    public static void setDebt(ServerPlayer p, int n) { d(p).putInt("debt", Math.max(0, n)); sync(p); }

    public static void addWake(ServerPlayer p, float n) { d(p).putFloat("wake", Math.max(0, Math.min(100, wake(p) + n))); }

    public static void sync(ServerPlayer p) {
        Msg m = Msg.of("debt").i("debt", debt(p)).f("wake", wake(p)).i("act", Story.act(p)).b("on", Story.running(p));
        var v = Story.pos(p, "vault");
        if (v != null) m.b("vault", true).i("vx", v.getX()).i("vy", v.getY()).i("vz", v.getZ());
        Net.toPlayer(p, m);
    }

    /** a night was slept through */
    public static void slept(ServerPlayer p) {
        int n = debt(p) + 1;
        d(p).putInt("debt", n);
        d(p).putFloat("wake", 0);
        d(p).putInt("slept", d(p).getInt("slept") + 1);
        NightDebt.LOG.info("[DEBT] {} slept: debt {}", p.getName().getString(), n);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("count"), SoundSource.AMBIENT, 0.9f, 1f);
        if (n >= 2 && !d(p).getBoolean("nameless")) {
            d(p).putBoolean("nameless", true);
            p.getInventory().add(new ItemStack(ModItems.NAMELESS.get()));
            Story.later(200, () -> Story.say(p, "think.nameless"));
        } else if (n > 1) Story.later(60, () -> Story.say(p, "think.debt"));
        sync(p);
    }

    public static void tincture(ServerPlayer p) {
        d(p).putInt("debt", Math.max(0, debt(p) - 1));
        addWake(p, -35);
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        sync(p);
    }

    /** once a second for each player in the story */
    public static void tick(ServerPlayer p) {
        if (!Story.running(p)) return;
        boolean counting = !Story.inVault(p) && !p.isSleeping() && p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD;
        if (counting) {
            float before = wake(p);
            addWake(p, WAKE_PER_SEC * (1 + 0.05f * debt(p)));
            float w = wake(p);
            if (before < 70 && w >= 70) Story.say(p, "think.tired");
            if (w >= 100) passOut(p);
        }
        sync(p);
    }

    /** the body takes the sleep it was refused */
    static void passOut(ServerPlayer p) {
        NightDebt.LOG.info("[DEBT] {} passed out", p.getName().getString());
        Story.say(p, "think.passout");
        Net.toPlayer(p, Msg.of("passout").i("ticks", 120));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("passout"), SoundSource.PLAYERS, 1f, 1f);
        Story.later(70, () -> {
            long t = p.serverLevel().getDayTime();
            long day = t % 24000L;
            // you wake when the body decides: the next morning
            p.serverLevel().setDayTime(t - day + (day < 1000 ? 1000 : 24000 + 1000));
            slept(p);
            d(p).putFloat("wake", 25);
            Story.onSlept(p);
        });
    }
}
