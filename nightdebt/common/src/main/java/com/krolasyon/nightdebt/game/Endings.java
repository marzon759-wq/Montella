package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.entity.CrackEntity;
import com.krolasyon.nightdebt.entity.IlmenEntity;
import com.krolasyon.nightdebt.entity.SleeplessEntity;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.net.Net;
import com.krolasyon.nightdebt.story.Story;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** The three ways it ends: the Dawn, the New Keeper, the Long Sleep. Each has its screen, and then the world goes on. */
public final class Endings {
    private Endings() {}

    static int seen(ServerPlayer p, String id) {
        CompoundTag d = p.getPersistentData();
        CompoundTag s = d.getCompound("nightdebt_endings");
        s.putBoolean(id, true);
        d.put("nightdebt_endings", s);
        return s.getAllKeys().size();
    }

    static void screen(ServerPlayer p, String id) {
        Net.toPlayer(p, Msg.of("ending").s("id", id).i("seen", seen(p, id)));
        NightDebt.LOG.info("[ENDING] {} -> {}", p.getName().getString(), id);
    }

    static void clearDark(MinecraftServer s) {
        ServerLevel l = Story.hollow(s);
        BlockPos v = Story.pos(s, "village");
        AABB box = v == null ? null : new AABB(v).inflate(600);
        if (box == null) return;
        for (CrackEntity c : l.getEntitiesOfClass(CrackEntity.class, box)) Cracks.beginClose(c);
        for (SleeplessEntity e : l.getEntitiesOfClass(SleeplessEntity.class, box)) e.discard();
        BlockPos vc = Story.pos(s, "vault");
        if (vc != null) for (IlmenEntity e : l.getEntitiesOfClass(IlmenEntity.class, new AABB(vc).inflate(60))) e.discard();
    }

    static BlockPos front(MinecraftServer s) { return Sets.doorFront(Story.pos(s, "pillar"), Story.pos(s, "village")); }

    static void done(MinecraftServer s, String ending) {
        CompoundTag w = Story.world(s);
        w.putString("stage", "done");
        w.putString("ending", ending);
        w.putInt("debt", 0);
    }

    /** the seal broken: Ilmen is dust, the pillar comes down - and you wake up at home, in your own world */
    public static void dawn(MinecraftServer s) {
        ServerLevel l = Story.hollow(s);
        clearDark(s);
        Sets.unpillar(l, Story.pos(s, "pillar"), k -> {});
        Story.setTimeOf(s, 23800);
        done(s, "dawn");
        List<ServerPlayer> ps = Story.players(s);
        ServerLevel home = s.overworld();
        BlockPos spawn = home.getSharedSpawnPos();
        for (ServerPlayer p : ps) {
            Debt.d(p).putFloat("wake", 0);
            screen(p, "dawn");
            ENDING_THEN.put(p.getUUID(), () -> {
                // the Hollow lets you go: you are lying in the grass at home, and it is morning
                int y = home.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
                p.teleportTo(home, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, p.getYRot(), 0f);
                p.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, spawn, 0f, true, false);
                Story.obj(p, "free", "");
                Debt.sync(p);
            });
        }
    }

    /** the keys taken: the night never ends, and you keep the door, in the Hollow */
    public static void keeper(MinecraftServer s) {
        ServerLevel l = Story.hollow(s);
        clearDark(s);
        BlockPos f = front(s);
        s.overworld().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
        Story.setTimeOf(s, 18000);
        done(s, "keeper");
        for (ServerPlayer p : Story.players(s)) {
            p.teleportTo(l, f.getX() + 0.5, f.getY() + 0.1, f.getZ() + 0.5, 0f, 0f);
            Story.obj(p, "keeper", "");
            Debt.sync(p);
            screen(p, "keeper");
        }
    }

    /** you slept: a new village, the same writing, and the count starts again */
    public static void longSleep(MinecraftServer s) {
        clearDark(s);
        CompoundTag w = Story.world(s);
        w.putBoolean("looped", true);
        w.putString("ending", "sleep");
        w.putString("stage", "done");
        List<ServerPlayer> ps = Story.players(s);
        for (ServerPlayer p : ps) screen(p, "sleep");
        // after the screen: a new morning somewhere else (once, for everyone)
        if (!ps.isEmpty()) ENDING_THEN.put(ps.get(0).getUUID(), () -> Story.start(s));
    }

    static final java.util.Map<java.util.UUID, Runnable> ENDING_THEN = new java.util.HashMap<>();

    /** a player closed the ending screen */
    public static void finish(ServerPlayer p) {
        Runnable r = ENDING_THEN.remove(p.getUUID());
        if (r != null) r.run();
    }
}
