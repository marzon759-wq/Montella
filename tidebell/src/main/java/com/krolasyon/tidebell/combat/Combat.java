package com.krolasyon.tidebell.combat;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.entity.Clockwork;
import com.krolasyon.tidebell.net.Net;
import com.krolasyon.tidebell.story.Story;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The player's side of a fight. The server decides everything; the client only asks. */
public final class Combat {
    public static final float MAX_ST = 100;
    public static final class State {
        public float st = MAX_ST; public int balms = 3, pistol, busy, combo, comboT, block = -1, safe, stWait, hitT = -1, healT = -1; public boolean armed, down;
        String hit; String queued; float yaw; int sent = -1;
    }
    /** falls in a row at one fight: every fall softens the next try a little, down to half */
    public static final Map<UUID, Integer> FALLS = new HashMap<>();
    private static final Map<UUID, State> S = new HashMap<>();
    public static State of(ServerPlayer p) { return S.computeIfAbsent(p.getUUID(), k -> new State()); }
    public static void reset(ServerPlayer p, boolean armed) { State s = new State(); s.armed = armed; S.put(p.getUUID(), s); p.setHealth(p.getMaxHealth()); }

    public static ServerPlayer target(Clockwork c) {
        ServerPlayer best = null; double d = 48 * 48;
        for (var q : c.level().players()) if (q instanceof ServerPlayer p && !p.isSpectator() && Story.fighting(p) && !of(p).down && c.distanceToSqr(p) < d) { d = c.distanceToSqr(p); best = p; }
        return best;
    }
    private static List<Clockwork> around(net.minecraft.world.entity.Entity e, double r) { return e.level().getEntitiesOfClass(Clockwork.class, e.getBoundingBox().inflate(r), c -> !c.isDeadOrDying() && !c.defeated); }
    public static int attackers(Clockwork me) { return (int) around(me, 16).stream().filter(c -> c != me && c.attacking() && c.kind() != Clockwork.Kind.GUNNER).count(); }
    public static int shooters(Clockwork me) { return (int) around(me, 30).stream().filter(c -> c != me && c.attacking() && c.kind() == Clockwork.Kind.GUNNER).count(); }

    public static void sfx(ServerPlayer p, String s, float v, float pitch) { p.level().playSound(null, p.getX(), p.getY() + 1, p.getZ(), Tidebell.sound("sfx." + s), SoundSource.PLAYERS, v, pitch); }
    public static void anim(ServerPlayer p, String a) { Net.near(p, "anim", t -> { t.putInt("e", p.getId()); t.putString("a", a); }); }
    public static void shake(ServerLevel l, Vec3 at, float k) { for (ServerPlayer p : l.players()) { double d = p.position().distanceTo(at); if (d < 24) Net.to(p, "shake", t -> t.putFloat("k", (float) (k * (1 - d / 24)))); } }

    /** what the client asked for */
    public static void ask(ServerPlayer p, String what, float yaw) {
        State s = of(p); if (!s.armed || s.down || !Story.canAct(p)) return; s.yaw = yaw;
        if (what.equals("unblock")) { s.block = -1; return; }
        if (what.equals("block")) { if (s.busy <= 3) { s.block = 0; s.busy = 0; anim(p, "block"); } return; }
        if (what.equals("roll")) { if (s.st < 18 || (s.busy > 0 && s.hitT > 0 && s.hitT < 3)) return; spend(s, 18); s.block = -1; s.hitT = -1; s.healT = -1; s.queued = null; s.busy = 11; s.safe = 9; anim(p, "roll"); sfx(p, "roll", .8f, 1); return; }
        if (s.busy > 0) { if (s.busy < 9 && (what.equals("light") || what.equals("heavy"))) s.queued = what; return; }
        switch (what) {
            case "light" -> { if (s.st < 6) return; spend(s, 9); s.combo = s.comboT > 0 ? s.combo % 3 + 1 : 1; s.hit = "slash" + s.combo; s.hitT = s.combo == 3 ? 8 : 5; s.busy = s.combo == 3 ? 17 : 9; s.comboT = 26; s.block = -1; anim(p, s.hit); sfx(p, "swing", .8f, 1); if (s.combo == 3) sfx(p, "effort", .7f, 1); }
            case "heavy" -> { if (s.st < 30) return; spend(s, 32); s.hit = "heavy"; s.hitT = 12; s.busy = 23; s.block = -1; anim(p, "heavy"); sfx(p, "swing_heavy", 1, 1); sfx(p, "effort", .9f, .9f); }
            case "shoot" -> { if (s.pistol > 0) return; s.hit = "shoot"; s.hitT = 5; s.busy = 15; s.pistol = 160; s.block = -1; anim(p, "shoot"); }
            case "heal" -> { if (s.balms <= 0 || p.getHealth() >= p.getMaxHealth()) return; s.balms--; s.healT = 16; s.busy = 26; anim(p, "heal"); }
        }
    }
    private static void spend(State s, float v) { s.st = Math.max(0, s.st - v); s.stWait = 16; }

    public static void tick(ServerPlayer p) {
        State s = of(p);
        if (s.busy > 0) s.busy--; if (s.safe > 0) s.safe--; if (s.comboT > 0) s.comboT--; if (s.block >= 0) s.block++;
        if (s.pistol > 0 && --s.pistol == 0) sfx(p, "reload", .7f, 1);
        if (s.stWait > 0) s.stWait--; else s.st = Math.min(MAX_ST, s.st + (s.block >= 0 ? .5f : 1.7f));
        if (s.healT > 0 && --s.healT == 0) { p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 9)); sfx(p, "heal", 1, 1); ((ServerLevel) p.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 12, .4, .6, .4, 0); }
        if (s.hitT > 0 && --s.hitT == 0) land(p, s);
        if (s.busy == 0 && s.queued != null) { String q = s.queued; s.queued = null; ask(p, q, s.yaw); }
        int k = Objects.hash((int) s.st, s.balms, s.pistol / 4, (int) (p.getHealth() * 2), s.armed);
        if (k != s.sent) { s.sent = k; Net.to(p, "vitals", t -> { t.putFloat("st", s.st / MAX_ST); t.putInt("balm", s.balms); t.putFloat("gun", 1 - s.pistol / 160f); t.putFloat("hp", p.getHealth() / p.getMaxHealth()); t.putBoolean("armed", s.armed); }); }
    }

    private static double off(ServerPlayer p, Clockwork c, float yaw) { return Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(c.getX() - p.getX()), c.getZ() - p.getZ())) - yaw)); }
    private static void land(ServerPlayer p, State s) {
        if (s.hit.equals("shoot")) {
            sfx(p, "shot", 1.3f, 1.1f); shake((ServerLevel) p.level(), p.position(), .5f); ServerLevel l = (ServerLevel) p.level(); Vec3 a = p.getEyePosition().add(Vec3.directionFromRotation(0, s.yaw).scale(.9)); l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, a.x, a.y - .2, a.z, 3, .05, .05, .05, .01); l.sendParticles(ParticleTypes.FLAME, a.x, a.y - .2, a.z, 6, .05, .05, .05, .05);
            around(p, 24).stream().filter(c -> off(p, c, s.yaw) < 14 && p.hasLineOfSight(c)).min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(c -> { Vec3 v = c.getEyePosition().subtract(a); for (double k = 0; k < v.length(); k += .8) { Vec3 q = a.add(v.normalize().scale(k)); l.sendParticles(ParticleTypes.CRIT, q.x, q.y - .2, q.z, 1, 0, 0, 0, 0); } c.blow(p, 11, 26, v.normalize().scale(.4)); });
            return;
        }
        boolean heavy = s.hit.equals("heavy"), third = s.hit.equals("slash3"); double reach = heavy ? 4.3 : third ? 3.9 : 3.5, arc = heavy ? 180 : third ? 55 : 80; float dmg = heavy ? 13 : third ? 10 : 6, po = heavy ? 24 : third ? 14 : 6; boolean any = false;
        for (Clockwork c : around(p, 5)) if (p.distanceTo(c) - c.getBbWidth() / 2 < reach && (off(p, c, s.yaw) < arc || p.distanceTo(c) < 1.2)) { Vec3 v = c.position().subtract(p.position()).multiply(1, 0, 1).normalize(); c.blow(p, dmg, po, v.scale(heavy ? .7 : third ? .5 : .18).add(0, .06, 0)); any = true; }
        if (any) { Net.to(p, "shake", t -> t.putFloat("k", heavy || third ? .7f : .3f)); s.st = Math.min(MAX_ST, s.st + 3); }
    }

    /** an enemy's blow arrives; true if it hurt */
    public static boolean strike(ServerPlayer p, Clockwork by, float dmg, boolean canBlock) {
        State s = of(p); if (s.down || s.safe > 0 || !Story.fighting(p)) return false;
        float face = p.getYRot(); double a = Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(by.getX() - p.getX()), by.getZ() - p.getZ())) - face));
        if (canBlock && s.block >= 0 && a < 100) {
            if (s.block <= 7) { sfx(p, "parry", 1.2f, 1); anim(p, "parry"); s.busy = 0; s.block = 1; s.st = Math.min(MAX_ST, s.st + 20); ((ServerLevel) p.level()).sendParticles(ParticleTypes.FLASH, p.getX(), p.getY() + 1.3, p.getZ(), 1, 0, 0, 0, 0); Net.to(p, "shake", t -> t.putFloat("k", .6f)); Net.to(p, "parried", t -> {}); if (by.kind() != Clockwork.Kind.GUNNER || by.distanceTo(p) < 5) by.stagger(44); return false; }
            spend(s, dmg * 5); sfx(p, "clang", 1, 1); by.sparks(3); if (s.st > 0) { Net.to(p, "shake", t -> t.putFloat("k", .3f)); return false; }
            s.block = -1; dmg *= .6f;                                                    // the guard breaks
        }
        dmg *= Math.max(.5f, 1 - .15f * FALLS.getOrDefault(p.getUUID(), 0));
        s.hitT = -1; s.healT = -1; s.queued = null; s.busy = 6; s.safe = 10; s.combo = 0; s.block = -1;
        Vec3 v = p.position().subtract(by.position()).multiply(1, 0, 1).normalize(); p.setDeltaMovement(v.x * .4, .12, v.z * .4); p.hurtMarked = true; sfx(p, "hurt", 1, 1); Net.to(p, "hurt", t -> {});
        if (p.getHealth() - dmg <= 0) { p.setHealth(1); s.down = true; FALLS.merge(p.getUUID(), 1, Integer::sum); anim(p, "dead"); Story.fell(p); } else { p.setHealth(p.getHealth() - dmg); anim(p, "hurt"); }
        return true;
    }
}
