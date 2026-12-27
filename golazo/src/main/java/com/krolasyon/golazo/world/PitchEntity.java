package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.sim.Team;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/** Stands on the centre spot. Draws lines, goals and boards, and carries the match that is being played. */
public class PitchEntity extends Entity {
    public Match match;
    private boolean night;
    private int over, empty;
    /** client: what has been received about the match */
    public Object view;

    public PitchEntity(EntityType<?> t, Level l) { super(t, l); noCulling = true; noPhysics = true; }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 260 * 260; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(300); }
    @Override public boolean isPickable() { return false; }

    public void start(Team home, Team away, int secondsPerHalf, int level) {
        match = new Match(home, away, secondsPerHalf, random.nextLong());
        match.level = level;
        over = empty = 0;
    }

    public void join(ServerPlayer p, int side) { if (match != null) { match.join(p.getUUID(), side); sendState(); } }
    public void leave(UUID id) { if (match != null) match.leave(id); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount % 100 == 1) for (PitchEntity o : level().getEntitiesOfClass(PitchEntity.class, getBoundingBox().inflate(3))) if (o != this && o.getId() < getId() && match == null) { discard(); return; }
        if (match == null) return;
        match.tick();
        boolean state = match.tick % 10 == 0;
        for (Match.Event e : match.events) {
            if (e.type() != Match.Ev.TOUCH && e.type() != Match.Ev.KICK && e.type() != Match.Ev.BOUNCE) state = true;
            Net.CH.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new Net.Event(getId(), e.type().ordinal(), e.side(), e.player(), (float) e.value()));
        }
        match.events.clear();
        Net.CH.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new Net.Snap(getId(), Snapshot.of(match)));
        if (state) sendState();
        if (match.phase == Match.Phase.FULLTIME) over++;
        empty = level().getNearestPlayer(this, 160) == null ? empty + 1 : 0;
        if (over > 20 * 60 || empty > 200) stop();
    }

    public void stop() {
        match = null;
        Net.CH.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new Net.State(getId(), null, -1));
    }

    private void sendState() {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel s)) return;
        for (ServerPlayer p : s.players()) {
            if (p.distanceToSqr(this) > 300 * 300) continue;
            int me = -1;
            for (var h : match.humans) if (h.key.equals(p.getUUID())) me = h.who == null ? 100 + h.side : h.who.id;
            Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new Net.State(getId(), Snapshot.state(match), me));
        }
    }
}
