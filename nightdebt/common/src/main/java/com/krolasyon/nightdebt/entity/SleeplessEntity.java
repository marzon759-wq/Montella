package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.CreatureBase;
import com.krolasyon.nightdebt.game.Lanterns;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.story.Story;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Sleepless: what grew out of every night that was slept through. It cannot be hurt. It never blinks. It only
 * moves while nobody is looking at it, and when you turn round it is somewhere else, caught in some new pose. A Seal
 * Lantern keeps it off, burning or carried.
 */
public class SleeplessEntity extends CreatureBase {
    public static final int IDLE = 0, CREEP = 1, RUSH = 2, FROZEN = 3;
    private static final String[] FREEZES = {"freeze_a", "freeze_b", "freeze_c", "freeze_d"};
    private int cooldown, stepT, unseen;
    private boolean wasWatched;
    /** set by a cutscene: stand where it is put */
    public boolean scripted;

    public SleeplessEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    @Override public String kind() { return "sleepless"; }

    /** how far it has grown on the nights owed (0..15), kept in the high bits of the synched state */
    public int mutation() { return getState() >> 8; }
    public void mutation(int m) { setState((getState() & 0xFF) | (Math.min(15, Math.max(0, m)) << 8)); }
    void pose(int s) { setState((getState() & ~0xFF) | s); }

    /** the lights it has put out on its way, to be lit again when it is gone */
    private final java.util.List<net.minecraft.core.BlockPos> doused = new java.util.ArrayList<>();
    private final java.util.List<net.minecraft.world.level.block.state.BlockState> dousedWas = new java.util.ArrayList<>();

    @Override
    public void remove(RemovalReason why) {
        if (!level().isClientSide) for (int i = 0; i < doused.size(); i++) {
            var b = doused.get(i);
            var now = level().getBlockState(b);
            if (now.is(com.krolasyon.nightdebt.registry.ModBlocks.DEAD_TORCH.get()) || now.is(com.krolasyon.nightdebt.registry.ModBlocks.DEAD_WALL_TORCH.get()))
                level().setBlock(b, dousedWas.get(i), 3);
        }
        super.remove(why);
    }

    /** torches near it go out as it passes */
    void douse() {
        var c = blockPosition();
        var m = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int y = -1; y <= 3; y++) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            var s = level().getBlockState(m);
            net.minecraft.world.level.block.state.BlockState dead = null;
            if (s.is(net.minecraft.world.level.block.Blocks.TORCH) || s.is(net.minecraft.world.level.block.Blocks.SOUL_TORCH))
                dead = com.krolasyon.nightdebt.registry.ModBlocks.DEAD_TORCH.get().defaultBlockState();
            else if (s.is(net.minecraft.world.level.block.Blocks.WALL_TORCH) || s.is(net.minecraft.world.level.block.Blocks.SOUL_WALL_TORCH))
                dead = com.krolasyon.nightdebt.registry.ModBlocks.DEAD_WALL_TORCH.get().defaultBlockState().setValue(com.krolasyon.nightdebt.block.FacingBlock.FACING, s.getValue(net.minecraft.world.level.block.WallTorchBlock.FACING));
            if (dead == null) continue;
            doused.add(m.immutable());
            dousedWas.add(s);
            level().setBlock(m, dead, 3);
            ((net.minecraft.server.level.ServerLevel) level()).sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, m.getX() + 0.5, m.getY() + 0.7, m.getZ() + 0.5, 8, 0.05, 0.1, 0.05, 0.01);
            var pl = level().getNearestPlayer(this, 24);
            if (pl instanceof ServerPlayer sp && doused.size() == 1) com.krolasyon.nightdebt.story.Story.say(sp, "sl.torch");
        }
    }

    @Override
    public String loopAnim() {
        int s = getState() & 0xFF;
        if (s >= FROZEN) return FREEZES[(s - FROZEN) % FREEZES.length];
        return s == CREEP ? "creep" : s == RUSH ? "rush" : "idle";
    }

    @Override public String[] actionNames() { return new String[]{"reach", "vanish", "head_snap"}; }
    @Override public boolean holds(String a) { return a.equals("reach") || a.equals("vanish") || a.equals("head_snap"); }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amt);
        return false;
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected void pushEntities() {}

    /** a player is looking at it, with nothing in the way */
    public static boolean seenBy(ServerPlayer p, net.minecraft.world.entity.LivingEntity e) {
        if (p.isSpectator()) return true;
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1f);
        // any part of it in view counts: head, middle or feet
        for (double h : new double[]{0.3, 1.4, 2.6}) {
            Vec3 to = e.position().add(0, h, 0).subtract(eye);
            double d = to.length();
            if (d < 0.01) return true;
            if (look.dot(to.scale(1 / d)) > (d < 6 ? 0.35 : 0.62) && p.hasLineOfSight(e)) return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || scripted) return;
        ServerPlayer p = (ServerPlayer) level().getNearestPlayer(this, 128);
        if (p == null || p.isCreative() || p.isSpectator()) { pose(IDLE); getNavigation().stop(); return; }
        if (cooldown > 0) cooldown--;
        double d = distanceTo(p);
        boolean watched = seenBy(p, this);
        if (watched) {
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (!wasWatched) {
                pose(FROZEN + random.nextInt(FREEZES.length));
                if (unseen > 30 && d < 18) level().playSound(null, getX(), getY(), getZ(), ModSounds.get("sleepless_sting"), SoundSource.HOSTILE, 0.9f, 0.9f + random.nextFloat() * 0.2f);
            }
            unseen = 0;
            wasWatched = true;
            return;
        }
        wasWatched = false;
        unseen++;
        // too far to matter: it is simply nearer the next time you look
        if (d > 56) { behind(p, 26 + random.nextInt(10)); return; }
        // the lanterns: it will not come within their light
        var lamp = Lanterns.near(level(), blockPosition(), 7, p);
        if (lamp != null) {
            Vec3 away = position().subtract(lamp).normalize().scale(6).add(position());
            getNavigation().moveTo(away.x, away.y, away.z, 1.0);
            pose(CREEP);
            return;
        }
        if (Lanterns.near(level(), p.blockPosition(), 6, p) != null && d < 10) {
            // it waits at the edge of the light, facing you
            getNavigation().stop();
            lookAt(p, 360, 360);
            pose(IDLE);
            return;
        }
        boolean rush = d > 14;
        double grow = 1 + mutation() * 0.05;
        getNavigation().moveTo(p, (rush ? 1.9 : 1.15) * grow);
        if (tickCount % 10 == 0) douse();
        pose(rush ? RUSH : CREEP);
        lookAt(p, 30, 30);
        if (++stepT % (rush ? 5 : 11) == 0 && d < 24)
            level().playSound(null, getX(), getY(), getZ(), ModSounds.get("sleepless_step"), SoundSource.HOSTILE, rush ? 0.7f : 0.45f, 0.8f + random.nextFloat() * 0.3f);
        if (d < 1.9 && cooldown == 0) strike(p);
    }

    void strike(ServerPlayer p) {
        cooldown = 120;
        p.hurt(damageSources().magic(), 7f);
        level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("sleepless_sting"), SoundSource.HOSTILE, 1.4f, 0.6f);
        com.krolasyon.nightdebt.net.Net.toPlayer(p, com.krolasyon.nightdebt.net.Msg.of("scare").i("ticks", 14));
        com.krolasyon.nightdebt.game.Debt.addWake(p, 15);
        // and it is gone, until you next look away
        behind(p, 22 + random.nextInt(12));
    }

    /** put it where the player is not looking, some way off, on the ground */
    public void behind(ServerPlayer p, double dist) {
        Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
        if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
        double a = Math.atan2(look.z, look.x) + Math.PI + (random.nextDouble() - 0.5) * 1.6;
        double x = p.getX() + Math.cos(a) * dist, z = p.getZ() + Math.sin(a) * dist;
        int y;
        int top = com.krolasyon.nightdebt.world.Sets.height((ServerLevel) level(), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        // underground (the vault, a cave) it stays on your level, not up on the surface
        y = p.getY() < top - 6 ? (int) p.getY() : top;
        moveTo(x, y, z, (float) (Math.toDegrees(Math.atan2(p.getZ() - z, p.getX() - x)) - 90), 0);
        getNavigation().stop();
        pose(IDLE);
    }
}
