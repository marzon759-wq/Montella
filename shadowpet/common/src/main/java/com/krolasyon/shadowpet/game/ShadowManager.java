package com.krolasyon.shadowpet.game;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.entity.Anim;
import com.krolasyon.shadowpet.entity.Mode;
import com.krolasyon.shadowpet.entity.ShadowBrain;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.krolasyon.shadowpet.net.Msg;
import com.krolasyon.shadowpet.net.Net;
import com.krolasyon.shadowpet.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * One shadow per player, raised and kept by the server. Shadows are never written to the world: this is the only
 * place that creates them, so there is never more than one per player, never one without an owner, and a lost one
 * (an unloaded chunk, a portal, /kill) simply reforms beside its owner a moment later.
 */
public final class ShadowManager {
    private static final Map<UUID, ShadowEntity> SHADOWS = new HashMap<>();
    private static final Map<UUID, Integer> WAIT = new HashMap<>();

    private ShadowManager() {}

    public static ShadowEntity get(ServerPlayer p) {
        ShadowEntity s = SHADOWS.get(p.getUUID());
        return s != null && !s.isRemoved() ? s : null;
    }

    public static void serverTick(MinecraftServer server) {
        boolean on = ShadowConfig.ENABLED.get();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (on) tickPlayer(p);
            else despawn(p.getUUID());
        }
        if (!SHADOWS.isEmpty() && server.getTickCount() % 100 == 0) {
            Iterator<Map.Entry<UUID, ShadowEntity>> it = SHADOWS.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                if (server.getPlayerList().getPlayer(e.getKey()) == null) { e.getValue().discard(); it.remove(); }
            }
            WAIT.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
    }

    private static void tickPlayer(ServerPlayer p) {
        ShadowData d = ShadowData.of(p);
        UUID id = p.getUUID();
        if (!d.enabled() || p.isSpectator()) { despawn(id); return; }
        if (!d.hasPersonality()) d.personalityOrRoll(p.getRandom());

        ServerLevel want = wantedLevel(p, d);
        ShadowEntity s = SHADOWS.get(id);
        if (s != null && (s.isRemoved() || s.level() != want)) {
            if (!s.isRemoved()) s.discard();
            SHADOWS.remove(id);
            s = null;
            WAIT.putIfAbsent(id, 30);
        }
        if (s == null) {
            int w = WAIT.getOrDefault(id, 40) - 1;
            if (w > 0) { WAIT.put(id, w); return; }
            if (!p.isAlive() || want == null) { WAIT.put(id, 20); return; }
            s = spawn(p, d, want);
            if (s == null) { WAIT.put(id, 40); return; }
            WAIT.remove(id);
            SHADOWS.put(id, s);
            if (!d.greeted()) {
                d.setGreeted();
                p.sendSystemMessage(Component.translatable("shadowpet.greet", Component.translatable(d.personality().key()).withStyle(ChatFormatting.LIGHT_PURPLE))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        s.setOwner(p);

        // a name tag sticks: remember it for the next time it rises
        if (p.tickCount % 20 == 0) {
            String name = s.hasCustomName() ? s.getCustomName().getString() : "";
            if (!name.equals(d.name())) d.setName(name);
        }
    }

    private static ServerLevel wantedLevel(ServerPlayer p, ShadowData d) {
        if (d.mode() == Mode.STAY && d.stayPos() != null) {
            ResourceLocation dim = ResourceLocation.tryParse(d.stayDim());
            for (ServerLevel l : p.server.getAllLevels()) if (l.dimension().location().equals(dim)) return l;
        }
        return p.serverLevel();
    }

    private static ShadowEntity spawn(ServerPlayer p, ShadowData d, ServerLevel level) {
        Vec3 pos;
        if (d.mode() == Mode.STAY && d.stayPos() != null) {
            BlockPos sp = d.stayPos();
            if (!level.isLoaded(sp)) return null;
            pos = Vec3.atBottomCenterOf(sp);
        } else {
            if (level != p.level()) return null;
            BlockPos near = ShadowBrain.findNear(level, p.position(), 1.5, 3.0, p.getRandom(), 20);
            pos = near != null ? Vec3.atBottomCenterOf(near) : p.position();
        }
        ShadowEntity s = ModEntities.SHADOW.get().create(level);
        if (s == null) return null;
        s.moveTo(pos.x, pos.y, pos.z, p.getYRot() + 180f, 0f);
        s.setYHeadRot(p.getYRot() + 180f);
        s.setOwner(p);
        s.setStage(d.stage());
        s.setPersonality(d.personalityOrRoll(p.getRandom()));
        s.setMode(d.mode());
        if (!d.name().isEmpty()) s.setCustomName(Component.literal(d.name()));
        if (d.hidden()) s.setHidden(true);
        else s.playAnim(Anim.RISE);
        level.addFreshEntity(s);
        return s;
    }

    public static void despawn(UUID id) {
        ShadowEntity s = SHADOWS.remove(id);
        if (s != null && !s.isRemoved()) s.discard();
        WAIT.remove(id);
    }

    public static void clear() {
        for (ShadowEntity s : SHADOWS.values()) if (!s.isRemoved()) s.discard();
        SHADOWS.clear();
        WAIT.clear();
    }

    /** the owner killed something hostile with its shadow nearby */
    public static void onKill(ServerPlayer p, LivingEntity victim) {
        ShadowEntity s = get(p);
        if (s == null || s.level() != victim.level() || s.distanceToSqr(victim) > 32 * 32) return;
        ShadowData d = ShadowData.of(p);
        int give = d.killXpAllowed(p.level().getGameTime(), 3, 15);
        if (give > 0) Abilities.addXp(s, p, d, give);
    }

    public static void onLogin(ServerPlayer p) {
        ShadowData d = ShadowData.of(p);
        d.sanitize(p.level().getGameTime());
        BlockPos m = d.markPos();
        long left = d.markUntil() - p.level().getGameTime();
        if (m != null && left > 0)
            Net.send(p, Msg.of("mark").i("x", m.getX()).i("y", m.getY()).i("z", m.getZ()).i("t", (int) left).s("dim", d.markDim()));
        WAIT.put(p.getUUID(), 40);
    }

    // ================================================================== orders

    public static void command(ServerPlayer p, String action, boolean quiet) {
        ShadowData d = ShadowData.of(p);
        ShadowEntity s = get(p);
        switch (action) {
            case "follow" -> setMode(p, d, s, Mode.FOLLOW);
            case "stay" -> setMode(p, d, s, Mode.STAY);
            case "protect" -> setMode(p, d, s, Mode.PROTECT);
            case "scout" -> Abilities.scout(p, d, s);
            case "mark" -> Abilities.markLook(p, d, s);
            case "vanish" -> {
                if (d.hidden()) break;
                d.setHidden(true);
                if (s != null) s.brain().vanish();
                Abilities.bar(p, "shadowpet.vanish");
            }
            case "appear" -> {
                if (!d.hidden()) break;
                d.setHidden(false);
                if (s != null && s.level() == p.level()) s.brain().appear(p);
                Abilities.bar(p, "shadowpet.appear");
            }
            default -> { return; }
        }
        sendStatus(p);
    }

    private static void setMode(ServerPlayer p, ShadowData d, ShadowEntity s, Mode m) {
        d.setMode(m);
        if (m == Mode.STAY) d.setStay(s != null ? s.blockPosition() : p.blockPosition(), (s != null ? s.level() : p.level()).dimension().location().toString());
        else d.clearStay();
        if (s != null) {
            s.setMode(m);
            s.brain().onOrder(m);
        }
        Abilities.bar(p, "shadowpet.order." + m.name().toLowerCase(java.util.Locale.ROOT));
    }

    public static void sendStatus(ServerPlayer p) {
        ShadowData d = ShadowData.of(p);
        ShadowEntity s = get(p);
        long now = p.level().getGameTime();
        int st = d.stage();
        Net.send(p, Msg.of("status")
                .b("on", d.enabled() && ShadowConfig.ENABLED.get())
                .b("present", s != null)
                .i("stage", st).i("xp", d.xp())
                .i("from", st == 1 ? 0 : Abilities.need(st - 1)).i("next", Abilities.need(st))
                .i("pers", d.personality().ordinal()).i("mode", d.mode().ordinal()).b("hidden", d.hidden())
                .i("cdScout", (int) d.remaining("scout", now)).i("cdMark", (int) d.remaining("mark", now))
                .i("cdGrip", (int) d.remaining("grip", now)).i("cdRescue", (int) d.remaining("rescue", now))
                .b("rescue", ShadowConfig.ALLOW_RESCUE.get()).b("grip", ShadowConfig.ALLOW_GRIP.get())
                .b("dark", s != null && s.flag(ShadowEntity.F_DARK)).b("bright", s != null && s.flag(ShadowEntity.F_BRIGHT))
                .s("name", d.name()));
    }
}
