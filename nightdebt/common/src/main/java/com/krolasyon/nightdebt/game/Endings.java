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
import net.minecraft.server.level.ServerLevel;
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

    static void clearDark(ServerPlayer p) {
        ServerLevel ow = p.server.overworld();
        for (CrackEntity c : ow.getEntitiesOfClass(CrackEntity.class, p.getBoundingBox().inflate(400))) Cracks.beginClose(c);
        for (ServerLevel l : p.server.getAllLevels())
            for (SleeplessEntity e : l.getEntitiesOfClass(SleeplessEntity.class, new AABB(p.blockPosition()).inflate(400))) e.discard();
    }

    static BlockPos front(ServerPlayer p) {
        CompoundTag s = Story.st(p);
        return Sets.doorFront(BlockPos.of(s.getLong("pillar")), BlockPos.of(s.getLong("village")));
    }

    /** the seal broken: Ilmen is dust, the vault is empty, the pillar comes down, the sun comes up */
    public static void dawn(ServerPlayer p) {
        ServerLevel ow = p.server.overworld();
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        if (vault != null) for (IlmenEntity e : vault.getEntitiesOfClass(IlmenEntity.class, new AABB(Sets.VAULT_C).inflate(60))) e.discard();
        clearDark(p);
        BlockPos f = front(p);
        p.teleportTo(ow, f.getX() + 0.5, f.getY() + 0.1, f.getZ() + 4.5, 0f, 0f);
        for (IlmenEntity e : ow.getEntitiesOfClass(IlmenEntity.class, new AABB(f).inflate(40))) e.discard();
        Sets.unpillar(ow, BlockPos.of(Story.st(p).getLong("pillar")), k -> {});
        ow.setDayTime(ow.getDayTime() / 24000L * 24000L + 24000L - 200L);
        ow.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, p.server);
        Debt.d(p).putInt("debt", 0);
        Debt.d(p).putFloat("wake", 0);
        Story.st(p).putString("stage", "done");
        Story.st(p).putString("ending", "dawn");
        Story.obj(p, "free");
        Debt.sync(p);
        screen(p, "dawn");
    }

    /** the keys taken: the night never ends, and you keep the door */
    public static void keeper(ServerPlayer p) {
        ServerLevel ow = p.server.overworld();
        clearDark(p);
        BlockPos f = front(p);
        p.teleportTo(ow, f.getX() + 0.5, f.getY() + 0.1, f.getZ() + 0.5, 0f, 0f);
        ow.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
        ow.setDayTime(ow.getDayTime() / 24000L * 24000L + 18000L);
        Debt.d(p).putInt("debt", 0);
        Story.st(p).putString("stage", "done");
        Story.st(p).putString("ending", "keeper");
        Story.obj(p, "keeper");
        Debt.sync(p);
        screen(p, "keeper");
    }

    /** you slept: a new village, the same writing, and the count starts again */
    public static void longSleep(ServerPlayer p) {
        clearDark(p);
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        if (vault != null) for (IlmenEntity e : vault.getEntitiesOfClass(IlmenEntity.class, new AABB(Sets.VAULT_C).inflate(60))) e.discard();
        Story.st(p).putBoolean("looped", true);
        Story.st(p).putString("ending", "sleep");
        screen(p, "sleep");
        // after the screen: a new morning somewhere else
        ENDING_THEN.put(p.getUUID(), () -> Story.start(p));
    }

    static final java.util.Map<java.util.UUID, Runnable> ENDING_THEN = new java.util.HashMap<>();

    /** the player closed the ending screen */
    public static void finish(ServerPlayer p) {
        Runnable r = ENDING_THEN.remove(p.getUUID());
        if (r != null) r.run();
        else if (p.level().dimension() != Level.OVERWORLD) {
            BlockPos f = front(p);
            p.teleportTo(p.server.overworld(), f.getX() + 0.5, f.getY() + 0.1, f.getZ() + 0.5, 0f, 0f);
        }
    }
}
