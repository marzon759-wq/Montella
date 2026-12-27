package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.sim.Ball;
import com.krolasyon.golazo.sim.Pitch;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** A ball anyone can kick about, anywhere: the same physics as in a match, against the blocks of the world. */
public class BallEntity extends Entity {
    public final Ball ball = new Ball();
    private final Map<Integer, Vec3> feet = new HashMap<>();
    private int cool, scored;
    // client
    public final Quaternionf rot = new Quaternionf(), rot0 = new Quaternionf();
    private double lx, ly, lz; private int steps;

    public BallEntity(EntityType<?> t, Level l) { super(t, l); blocksBuilding = false; }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean isPickable() { return true; }
    @Override public float getPickRadius() { return .25f; }
    @Override public ItemStack getPickResult() { return new ItemStack(Golazo.BALL_ITEM.get()); }
    @Override public void lerpTo(double x, double y, double z, float a, float b, int n, boolean t) { lx = x; ly = y; lz = z; steps = 2; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) { clientTick(); return; }
        if (cool > 0) cool--;
        if (scored > 0) scored--;
        ball.x = getX(); ball.y = getY() + Ball.R; ball.z = getZ();
        push();
        ball.clearHits();
        BlockPos in = blockPosition();
        boolean wet = level().getFluidState(in).is(FluidTags.WATER);
        var goals = level().getEntitiesOfClass(GoalEntity.class, getBoundingBox().inflate(7));
        int n = ball.speed() > 8 ? 10 : 6;
        double dt = 1 / 20.0 / n;
        for (int i = 0; i < n; i++) {
            double px = ball.x, py = ball.y, pz = ball.z;
            ball.fly(dt);
            if (wet) { double top = in.getY() + level().getFluidState(in).getHeight(level(), in); if (ball.y < top) { ball.vy += 22 * dt; double k = Math.exp(-3 * dt); ball.vx *= k; ball.vy *= k; ball.vz *= k; } }
            blocks(dt);
            for (GoalEntity g : goals) if (g.meet(ball, px, py, pz) && scored == 0) goal(g);
        }
        if (ball.bounceHit > 1.5) sound("bounce", (float) Math.min(1, ball.bounceHit / 10), .9f + random.nextFloat() * .2f);
        if (ball.postHit > 2) sound("post", (float) Math.min(1.4, ball.postHit / 12), 1);
        if (ball.netHit > 2) sound("net", .8f, 1);
        if (Double.isNaN(ball.x)) { ball.set(getX(), getY() + .5, getZ()); }
        setPos(ball.x, ball.y - Ball.R, ball.z);
        setDeltaMovement(ball.vx / 20, ball.vy / 20, ball.vz / 20);
        if (getY() < level().getMinBuildHeight() - 32) discard();
    }

    private void sound(String s, float v, float p) { level().playSound(null, getX(), getY(), getZ(), Golazo.S.get(s).get(), SoundSource.PLAYERS, v, p); }

    private void blocks(double dt) {
        double r = Ball.R;
        AABB box = new AABB(ball.x - r - .02, ball.y - r - .02, ball.z - r - .02, ball.x + r + .02, ball.y + r + .02, ball.z + r + .02);
        boolean floor = false;
        for (VoxelShape s : level().getBlockCollisions(this, box)) for (AABB a : s.toAabbs()) {
            double cx = Pitch.clamp(ball.x, a.minX, a.maxX), cy = Pitch.clamp(ball.y, a.minY, a.maxY), cz = Pitch.clamp(ball.z, a.minZ, a.maxZ);
            double dx = ball.x - cx, dy = ball.y - cy, dz = ball.z - cz, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > r + .012) continue;
            if (d < 1e-6) { // inside a block: out by the nearest way, usually up
                double up = a.maxY - ball.y, e = Math.min(Math.min(ball.x - a.minX, a.maxX - ball.x), Math.min(ball.z - a.minZ, a.maxZ - ball.z));
                if (up <= e + .3) { ball.y = a.maxY + r; ball.vy = Math.abs(ball.vy) * .3; floor = true; }
                else if (ball.x - a.minX == e) { ball.x = a.minX - r; ball.bounce(-1, 0, 0, .5, .4); } else if (a.maxX - ball.x == e) { ball.x = a.maxX + r; ball.bounce(1, 0, 0, .5, .4); }
                else if (ball.z - a.minZ == e) { ball.z = a.minZ - r; ball.bounce(0, 0, -1, .5, .4); } else { ball.z = a.maxZ + r; ball.bounce(0, 0, 1, .5, .4); }
                continue;
            }
            dx /= d; dy /= d; dz /= d;
            if (dy > .9) { floor = true; ball.ground(a.maxY, dt, .62, 1.2); }
            else {
                if (d < r) { ball.x += dx * (r - d); ball.y += dy * (r - d); ball.z += dz * (r - d); }
                double vn = -(ball.vx * dx + ball.vy * dy + ball.vz * dz);
                if (vn > 0) { ball.bounceHit = Math.max(ball.bounceHit, vn); ball.bounce(dx, dy, dz, .62, .4); }
            }
        }
        if (!floor) ball.onGround = false;
    }

    /** running into the ball takes it along */
    private void push() {
        var near = level().getEntities(this, getBoundingBox().inflate(1.6, .8, 1.6), e -> e.isAlive() && e.isPushable() && !e.isSpectator());
        for (Entity e : near) {
            Vec3 at = e.position(), was = feet.put(e.getId(), at);
            if (was == null) continue;
            double vx = (at.x - was.x) * 20, vz = (at.z - was.z) * 20, sp = Math.hypot(vx, vz);
            double dx = ball.x - at.x, dz = ball.z - at.z, d = Math.hypot(dx, dz), w = e.getBbWidth() / 2 + Ball.R + .12;
            if (d > w || ball.y > e.getY() + 1.6 || ball.y < e.getY() - .2 || cool > 0 || sp > 40) continue;
            if (d < .01) { dx = 1; dz = 0; d = 1; }
            dx /= d; dz /= d;
            double toward = vx * dx + vz * dz;
            if (toward > .3) {
                // mostly where the feet are going, a little where they hit it, a stride ahead
                double ux = vx / sp * .8 + dx * .2, uz = vz / sp * .8 + dz * .2, v = sp * 1.22 + .8;
                if (ball.vx * ux + ball.vz * uz < v) { ball.vx = ux * v; ball.vz = uz * v; if (ball.y < e.getY() + .4) ball.vy = Math.max(ball.vy, 0); ball.rollSpin(); if (tickCount % 3 == 0) sound("kick_soft", .25f, 1); }
            } else { double vn = ball.vx * dx + ball.vz * dz; if (vn < 0) { ball.vx -= dx * vn * 1.3; ball.vz -= dz * vn * 1.3; } }
        }
        if (tickCount % 40 == 0) feet.keySet().removeIf(id -> { Entity e = level().getEntity(id); return e == null || e.distanceToSqr(this) > 25; });
    }

    /** shoot: where one looks; faster on the run; moving sideways bends it */
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (src.getEntity() instanceof Player p) { kick(p, p.isSprinting() ? 28 : 20, .16); return true; }
        if (src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) { Vec3 f = src.getSourcePosition(); if (f != null) { Vec3 d = position().subtract(f).normalize().scale(16); ball.vx += d.x; ball.vy += 7; ball.vz += d.z; ball.onGround = false; } }
        return false;
    }

    @Override public boolean skipAttackInteraction(Entity e) { if (e instanceof Player p && !level().isClientSide) hurt(p.damageSources().playerAttack(p), 1); return true; }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide) {
            if (p.isShiftKeyDown()) { if (!p.getInventory().add(new ItemStack(Golazo.BALL_ITEM.get()))) spawnAtLocation(Golazo.BALL_ITEM.get()); discard(); }
            else kick(p, 11, 0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void kick(Player p, double v, double lift) {
        Vec3 l = p.getLookAngle();
        double yaw = Math.atan2(l.z, l.x), el = Pitch.clamp(Math.asin(l.y) + .45, 0, 1.2);
        if (lift == 0) el = 0; else el = Math.max(lift, el);
        Vec3 was = feet.get(p.getId());
        double side = was == null ? 0 : (p.getX() - was.x) * -Math.sin(yaw) + (p.getZ() - was.z) * Math.cos(yaw);
        ball.vx = v * Math.cos(el) * Math.cos(yaw); ball.vz = v * Math.cos(el) * Math.sin(yaw); ball.vy = v * Math.sin(el);
        ball.wx = ball.wz = 0; ball.wy = Pitch.clamp(side * 500, -60, 60);
        if (el == 0) ball.rollSpin();
        ball.onGround = false; cool = 6;
        p.swing(InteractionHand.MAIN_HAND, true);
        sound(v > 24 ? "kick_hard" : v > 14 ? "kick" : "kick_soft", 1, .95f + random.nextFloat() * .1f);
    }

    private void goal(GoalEntity g) {
        scored = 80;
        sound("crowd_goal", 1, 1);
        if (level() instanceof ServerLevel s) {
            s.sendParticles(net.minecraft.core.particles.ParticleTypes.FIREWORK, g.getX(), g.getY() + 2.6, g.getZ(), 60, 2, .4, 2, .12);
            for (ServerPlayer p : s.players()) if (p.distanceToSqr(this) < 48 * 48) p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("golazo.goal").withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD)));
        }
    }

    private void clientTick() {
        double ox = getX(), oz = getZ(), oy = getY();
        if (steps > 0) { setPos(ox + (lx - ox) / steps, oy + (ly - oy) / steps, oz + (lz - oz) / steps); steps--; }
        rot0.set(rot);
        roll(rot, getX() - ox, getZ() - oz);
    }

    /** turn as a ball rolling that far would */
    public static void roll(Quaternionf q, double dx, double dz) {
        double d = Math.hypot(dx, dz);
        if (d < 1e-5) return;
        float a = (float) Math.min(1.25, d / Ball.R);
        q.premul(new Quaternionf().rotateAxis(a, (float) (dz / d), 0, (float) (-dx / d))).normalize();
    }
}
