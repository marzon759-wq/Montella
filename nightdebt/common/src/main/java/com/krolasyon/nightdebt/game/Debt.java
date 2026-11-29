package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.net.Net;
import com.krolasyon.nightdebt.registry.ModItems;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.story.Story;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

/**
 * The two numbers that run the game.
 *
 * NIGHT DEBT belongs to the world, shared by everyone in it: +1 for every night slept through. The more is owed, the
 * darker the sky, the closer the fog, the more the cracks, the bigger the things of the night - and the more the
 * players themselves change: pale, veined, red-eyed, hands shaking, the sun too bright for them, the dark too easy.
 *
 * WAKEFULNESS is each player's own: how long they have gone without sleep. High, and they see and hear what is not
 * there; full, and they pass out where they stand (and the night they lose counts too).
 */
public final class Debt {
    private Debt() {}

    static final float WAKE_PER_SEC = 100f / (30 * 60);

    /** a player's own numbers */
    public static CompoundTag d(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        if (!t.contains("nightdebt_debt")) t.put("nightdebt_debt", new CompoundTag());
        return t.getCompound("nightdebt_debt");
    }

    public static int debt(MinecraftServer s) { return Story.world(s).getInt("debt"); }
    public static int debt(ServerPlayer p) { return debt(p.server); }
    public static float wake(ServerPlayer p) { return d(p).getFloat("wake"); }

    /** how far the players have changed (0..5) */
    public static int mutation(MinecraftServer s) { return Math.min(5, debt(s)); }

    public static void setDebt(MinecraftServer s, int n) {
        int before = debt(s);
        Story.world(s).putInt("debt", Math.max(0, n));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) sync(p);
        if (n > before) for (ServerPlayer p : Story.players(s)) Net.toPlayer(p, Msg.of("debtup").i("from", before).i("to", n));
    }

    public static void setDebt(ServerPlayer p, int n) { setDebt(p.server, n); }

    public static void addWake(ServerPlayer p, float n) { d(p).putFloat("wake", Math.max(0, Math.min(100, wake(p) + n))); }

    public static void sync(ServerPlayer p) {
        Msg m = Msg.of("debt").i("debt", debt(p)).f("wake", wake(p)).i("act", Story.act(p)).b("on", Story.running(p) && Story.inHollow(p));
        var v = Story.pos(p, "vault");
        if (v != null) m.b("vault", true).i("vx", v.getX()).i("vy", v.getY()).i("vz", v.getZ());
        Net.toPlayer(p, m);
    }

    /** a night was slept through, by the world */
    public static void nightSlept(MinecraftServer s) {
        int n = debt(s) + 1;
        setDebt(s, n);
        NightDebt.LOG.info("[DEBT] a night slept: debt {}", n);
        for (ServerPlayer p : Story.players(s)) {
            d(p).putFloat("wake", 0);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("count"), SoundSource.AMBIENT, 0.9f, 1f);
            if (n >= 2 && !d(p).getBoolean("nameless")) {
                d(p).putBoolean("nameless", true);
                p.getInventory().add(new ItemStack(ModItems.NAMELESS.get()));
                Story.later(200, () -> Story.say(p, "think.nameless"));
            } else if (n > 1) Story.later(60, () -> Story.say(p, "think.debt"));
            if (n == 1) Story.later(80, () -> Story.card(p, "debt"));
            if (n == 2) Story.later(300, () -> Story.card(p, "mutation"));
        }
    }

    public static void tincture(ServerPlayer p) {
        setDebt(p.server, debt(p) - 1);
        addWake(p, -35);
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        sync(p);
    }

    /** once a second for each player in the story */
    public static void tick(ServerPlayer p) {
        if (!Story.running(p) || !Story.inHollow(p)) { sync(p); return; }
        boolean counting = !Story.inVault(p) && !p.isSleeping();
        if (counting) {
            float before = wake(p);
            addWake(p, WAKE_PER_SEC * (1 + 0.05f * debt(p)));
            float w = wake(p);
            if (before < 70 && w >= 70) Story.say(p, "think.tired");
            if (w >= 100) passOut(p);
        }
        mutate(p);
        sync(p);
    }

    /** what the owed nights do to a body */
    static void mutate(ServerPlayer p) {
        int m = mutation(p.server);
        if (m <= 0 || p.isCreative() || p.isSpectator()) return;
        long day = p.serverLevel().getDayTime() % 24000L;
        boolean sun = day < 12500 && p.serverLevel().canSeeSky(p.blockPosition().above());
        if (m >= 3) {
            // the eyes have stopped closing: the sun is too much for them
            if (sun) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
        }
        if (m >= 4 && sun) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false));
        if (m >= 4 && p.tickCount % 400 < 20) p.causeFoodExhaustion(1.5f);
    }

    /** the body takes the sleep it was refused */
    static void passOut(ServerPlayer p) {
        NightDebt.LOG.info("[DEBT] {} passed out", p.getName().getString());
        Story.say(p, "think.passout");
        Net.toPlayer(p, Msg.of("passout").i("ticks", 120));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("passout"), SoundSource.PLAYERS, 1f, 1f);
        d(p).putFloat("wake", 25);
        Story.later(70, () -> {
            var ow = p.server.overworld();
            long t = ow.getDayTime();
            long day = t % 24000L;
            ow.setDayTime(t - day + (day < 1000 ? 1000 : 24000 + 1000));
            nightSlept(p.server);
            Story.onSlept(p.server);
        });
    }
}
