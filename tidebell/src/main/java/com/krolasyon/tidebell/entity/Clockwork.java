package com.krolasyon.tidebell.entity;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.combat.Combat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The wind-up crew, and the Admiral. Readable wind-ups, a poise bar that breaks into a stagger, and at most two at once on the player. */
public class Clockwork extends Puppet {
    public enum Kind { // rig, life, poise, speed, pause between attacks
        DECKHAND("deckhand", 26, 16, .24, 34), GUNNER("gunner", 18, 10, .22, 50), BRUTE("brute", 62, 40, .2, 44), ADMIRAL("sarkac", 190, 52, .27, 30);
        final String rig; final int hp, poise, rest; final double speed;
        Kind(String r, int hp, int p, double s, int rest) { rig = r; this.hp = hp; poise = p; speed = s; this.rest = rest; }
    }
    /** anim, tick it lands, total length, reach, half arc, damage, lunge, can it be blocked */
    record Move(String anim, int at, int len, double reach, double arc, float dmg, double lunge, boolean block) {}
    static final Move SLASH = new Move("e_slash", 14, 24, 2.9, 60, 4, .35, true), SMASH = new Move("e_smash", 22, 38, 4.6, 75, 8, .3, false), THRUST = new Move("e_thrust", 14, 26, 4.2, 35, 5, .95, true),
            SHOOT = new Move("e_shoot", 29, 40, 26, 8, 5, 0, true), ADM_SLASH = new Move("e_slash", 14, 22, 3.6, 70, 5, .5, true), PULSE = new Move("b_pulse", 25, 40, 0, 0, 5, 0, false);

    private Kind kind = Kind.DECKHAND;
    private Move move; private int moveT, rest, stagger, side = 1; private float poise = 16;
    private int ringT = -1; private Vec3 ringAt; private int chain, calls;
    public boolean defeated;

    public Clockwork(EntityType<? extends Clockwork> t, Level l) { super(t, l); }
    public Clockwork kind(Kind k) {
        kind = k; rig(k.rig); getAttribute(Attributes.MAX_HEALTH).setBaseValue(k.hp); setHealth(k.hp); getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(k.speed); poise = k.poise;
        rest = 20 + random.nextInt(30); side = random.nextBoolean() ? 1 : -1; refreshDimensions(); return this;
    }
    public Kind kind() { return kind; }
    @Override public EntityDimensions getDimensions(Pose p) { return switch (rig()) { case "brute" -> EntityDimensions.scalable(1.4f, 2.8f); case "sarkac" -> EntityDimensions.scalable(.8f, 2.3f); default -> super.getDimensions(p); }; }
    @Override protected boolean staged() { return false; }
    public boolean attacking() { return move != null && move != PULSE; }
    public boolean staggered() { return stagger > 0; }
    public int phase() { float f = getHealth() / getMaxHealth(); return f > .66f ? 1 : f > .33f ? 2 : 3; }

    private void sfx(String s, float v, float p) { level().playSound(null, getX(), getY() + 1, getZ(), Tidebell.sound("sfx." + s), SoundSource.HOSTILE, v, p); }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        ring();
        ServerPlayer t = Combat.target(this);
        if (defeated || t == null || isDeadOrDying()) { getNavigation().stop(); setSpeed(0); setXxa(0); setZza(0); return; }
        if (stagger > 0) { getNavigation().stop(); xxa = zza = 0; setSpeed(0); if (tickCount % 6 == 0) sparks(3); if (--stagger == 0) { poise = kind.poise; rest = 12; } return; }
        double d = Math.sqrt(distanceToSqr(t));
        if (move != null) { attack(t, d); return; }
        turn(t, 30);
        if (rest > 0) rest--;
        boolean ranged = kind == Kind.GUNNER, sees = hasLineOfSight(t);
        boolean turnToHit = rest <= 0 && (ranged ? Combat.shooters(this) < 1 && sees : Combat.attackers(this) < 2);
        if (ranged) {
            if (turnToHit && d < 22 && d > 3) { start(SHOOT); return; }
            if (turnToHit && d <= 3) { start(SLASH); return; }
            if (d > 14 || !sees) getNavigation().moveTo(t, 1); else { getNavigation().stop(); getMoveControl().strafe(d < 7 ? -.6f : 0, side * .35f); if (random.nextInt(60) == 0) side = -side; }
            return;
        }
        if (kind == Kind.ADMIRAL && phase() >= 2 && rest <= 0 && random.nextInt(phase() == 3 ? 4 : 5) == 0) { start(PULSE); return; }
        double want = kind == Kind.BRUTE ? 3.6 : kind == Kind.ADMIRAL ? 3.9 : 2.7;
        if (turnToHit && d < want) { start(kind == Kind.BRUTE ? SMASH : kind == Kind.ADMIRAL ? (random.nextBoolean() ? ADM_SLASH : THRUST) : random.nextInt(4) == 0 ? THRUST : SLASH); return; }
        if (turnToHit || d > 6) getNavigation().moveTo(t, d > 9 ? 1.35 : 1.1);
        else { getNavigation().stop(); getMoveControl().strafe(d < 3.6 ? -.5f : .1f, side * .4f); if (random.nextInt(50) == 0) side = -side; }
    }
    private void turn(ServerPlayer t, float max) { float y = (float) Math.toDegrees(Math.atan2(-(t.getX() - getX()), t.getZ() - getZ())); float n = Mth.approachDegrees(getYRot(), y, max); setYRot(n); yBodyRot = n; yHeadRot = n; }
    private void start(Move m) { move = m; moveT = 0; getNavigation().stop(); xxa = zza = 0; anim(m.anim); sfx("gears", .5f, kind == Kind.BRUTE ? .6f : 1.1f); if (m == PULSE) sfx("rewind", 1.2f, .8f); }

    private void attack(ServerPlayer t, double d) {
        moveT++; xxa = zza = 0; setSpeed(0);
        if (moveT < move.at - 2) turn(t, move == SHOOT ? 14 : 12);
        if (moveT == move.at - 5 && move != PULSE) { Vec3 p = getEyePosition().add(getLookAngle().scale(.5)); ((ServerLevel) level()).sendParticles(move.block ? ParticleTypes.END_ROD : ParticleTypes.FLAME, p.x, p.y + .4, p.z, move.block ? 2 : 10, .1, .1, .1, .02); }   // the tell: white can be parried, fire must be dodged
        if (moveT == move.at - 2 && move.lunge > 0) { Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(Math.min(move.lunge, Math.max(0, d - 1.2) * .5)); setDeltaMovement(f.x, .05, f.z); }
        if (moveT == move.at) {
            if (move == PULSE) { ringT = 0; ringAt = position(); sfx("pulse", 2, 1); }
            else if (move == SHOOT) { sfx("shot", 1.4f, 1); Vec3 a = getEyePosition().add(Vec3.directionFromRotation(0, getYRot()).scale(1.2)), v = t.getEyePosition().subtract(0, .4, 0).subtract(a); for (double k = 0; k < v.length(); k += .7) { Vec3 q = a.add(v.normalize().scale(k)); ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, q.x, q.y, q.z, 1, 0, 0, 0, 0); } ((ServerLevel) level()).sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, a.x, a.y, a.z, 4, .1, .1, .1, .01); if (hasLineOfSight(t)) Combat.strike(t, this, move.dmg, true); }
            else {
                sfx(move == SMASH ? "explosion" : "swing", move == SMASH ? .5f : .9f, move == SMASH ? 1.4f : .8f);
                if (move == SMASH) { Vec3 q = position().add(Vec3.directionFromRotation(0, getYRot()).scale(3)); ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, q.x, q.y + .2, q.z, 26, 1.2, .1, 1.2, .08); Combat.shake((ServerLevel) level(), q, 1); }
                double a = Math.toDegrees(Math.atan2(-(t.getX() - getX()), t.getZ() - getZ()));
                if (distanceTo(t) < move.reach && Math.abs(Mth.wrapDegrees(a - getYRot())) < move.arc) Combat.strike(t, this, move.dmg, move.block);
            }
        }
        if (move == null) return;                                                          // parried: the stagger already cut the move short
        if (moveT >= move.len) {
            boolean again = kind == Kind.ADMIRAL && move != PULSE && chain < phase() && d < 6; move = null;
            if (again) { chain++; start(chain % 2 == 0 ? ADM_SLASH : THRUST); moveT = 4; } else { chain = 0; rest = kind.rest + random.nextInt(20) - (kind == Kind.ADMIRAL ? phase() * 5 : 0); }
        }
    }
    /** the stopped-time wave: jump over it or roll through it */
    private void ring() {
        if (ringT < 0) return;
        double r = ++ringT * .55; ServerLevel l = (ServerLevel) level(); int n = (int) (r * 7) + 6;
        for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n; l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ringAt.x + Math.cos(a) * r, ringAt.y + .15, ringAt.z + Math.sin(a) * r, 1, 0, .05, 0, 0); }
        ServerPlayer t = Combat.target(this);
        if (t != null && t.getY() < ringAt.y + .55 && Math.abs(Math.hypot(t.getX() - ringAt.x, t.getZ() - ringAt.z) - r) < .8 && Combat.strike(t, this, PULSE.dmg, false)) ringT = 99;
        if (r > 22) ringT = -1;
    }
    public void sparks(int n) { ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * .65, getZ(), n * 2, .25, .3, .25, .2); ((ServerLevel) level()).sendParticles(ParticleTypes.WAX_ON, getX(), getY() + getBbHeight() * .6, getZ(), n, .3, .3, .3, 1); }
    public void stagger(int ticks) { if (kind == Kind.ADMIRAL) ticks = ticks * 2 / 3; move = null; chain = 0; stagger = ticks; anim("stagger"); sfx("breakdown", .6f, 1.5f); sparks(8); }

    /** a blow from the player; returns true if it broke this one's poise */
    public boolean blow(ServerPlayer p, float dmg, float poiseDmg, Vec3 push) {
        if (isDeadOrDying() || defeated) return false;
        if (stagger > 0) dmg *= 1.8f;
        invulnerableTime = 0; sfx("hit", 1, .9f + random.nextFloat() * .2f); sparks(4); setDeltaMovement(getDeltaMovement().add(push.scale(kind == Kind.BRUTE ? .25 : kind == Kind.ADMIRAL ? .4 : 1)));
        if (kind == Kind.ADMIRAL) { int before = phase(); if (getHealth() - dmg < 1) { setHealth(1); defeated = true; move = null; ringT = -1; anim("yield"); return true; } setHealth(getHealth() - dmg); if (phase() != before) { calls = phase(); rest = 0; } }
        else hurt(damageSources().playerAttack(p), dmg);
        if (stagger <= 0 && !isDeadOrDying()) { poise -= poiseDmg; if (poise <= 0) { stagger(40); return true; } }
        return false;
    }
    /** the phase just entered, once */
    public int newPhase() { int c = calls; calls = 0; return c; }

    @Override public void die(DamageSource s) { super.die(s); if (level().isClientSide) return; move = null; anim("break"); sfx("breakdown", 1.2f, kind == Kind.BRUTE ? .7f : 1); sparks(16); }
    @Override protected void tickDeath() { if (++deathTime >= 50 && !level().isClientSide) { ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY() + .3, getZ(), 12, .4, .2, .4, .02); remove(RemovalReason.KILLED); } }
}
