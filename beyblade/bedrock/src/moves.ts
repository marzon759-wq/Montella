import { Entity, EntityQueryOptions, Vector3, system } from "@minecraft/server";
import { Bey, COOLDOWN_SCALE, OPENING_LOCK, RIVAL_GAP, beys, damageSpin, isEnemy, playAction, ratioOf } from "./bey";
import { colorOf, particle, ringOf, shake, sound } from "./fx";
import { add, clamp, flat, hdist, hlen, mul, norm, rnd, sub, v3 } from "./util";
import { Style, crater, field, pillar, shockwave, tornado } from "./world";

/**
 * Special moves. Every bey's moves (same names as the Java mod) are built from archetypes that follow how they
 * look in the anime: Star Blast shoots Pegasus into the sky and down like a shooting star, Storm Bringer is a tornado
 * that lifts the opponent, Inferno Blast turns the ground to sand, L-Drago's moves bring its dragon out...
 */
type Arch = "aura" | "wall" | "dash" | "dive" | "tornado" | "storm" | "drill" | "shock" | "steal" | "judgment" | "lightning" | "freeze"
    | "beam" | "finisher" | "rewind" | "mirage" | "upper";

interface Spec { a: Arch; dur?: number; p?: any; anim: string; dragon?: boolean }

const S = (a: Arch, anim: string, p: any = {}, dur?: number, dragon?: boolean): Spec => ({ a, anim, p, dur, dragon });

export const MOVES: Record<string, Spec[]> = {
    libra: [S("shock", "sp_vortex", { at: [10, 20, 30], r: 5, dmg: 30, color: [0.55, 1, 0.45] }, 46), S("aura", "sp_guard"),
        S("drill", "sp_drill", {}, 84), S("beam", "sp_dash", {}, 62), S("judgment", "sp_finisher", {}, 112)],
    ldrago: [S("aura", "sp_awaken", {}, undefined, true), S("steal", "sp_steal", { r: 9 }, 100, true),
        S("dive", "sp_dive", { h: 16, style: "fire", r: 4.5, dmg: 150 }, 130, true), S("dash", "sp_dash", { n: 2, fire: true }, 54, true),
        S("finisher", "sp_finisher", { style: "fire", roar: true }, 84, true)],
    leone: [S("wall", "sp_guard"), S("dash", "sp_dash", { n: 4 }, 54), S("upper", "sp_upper", {}, 60),
        S("shock", "sp_drill", { at: [5, 25, 45, 65], r: 6, dmg: 35, crater: "earth", color: [0.4, 1, 0.5] }, 92),
        S("tornado", "sp_vortex", { r: 5.5, h: 14, k: 1.1 }, 250), S("tornado", "sp_vortex", { r: 8, h: 22, k: 1.3, rain: true }, 282)],
    eagle: [S("aura", "sp_awaken"), S("tornado", "sp_vortex", { r: 3, h: 6, k: 0.8 }, 60), S("dive", "sp_dive", { h: 18, style: "earth", r: 3.5, dmg: 120 }, 84),
        S("dash", "sp_dash", { n: 1 }, 70), S("tornado", "sp_finisher", { r: 6, h: 16, k: 1.2, dive: true }, 124)],
    pegasus: [S("aura", "sp_awaken"), S("storm", "sp_vortex", {}, 100), S("dive", "sp_dive", { h: 24, style: "star", r: 4.5, dmg: 150 }, 84),
        S("dash", "sp_dash", { n: 3 }, 64), S("dive", "sp_finisher", { h: 30, style: "star", r: 5, dmg: 170 }, 110)],
    tempo: [S("freeze", "sp_levitate", { r: 14, all: true }, 100), S("rewind", "sp_levitate", {}, 52),
        S("shock", "sp_vortex", { at: [8, 20, 32, 44], r: 5, dmg: 25, color: [0.6, 0.8, 1] }, 56), S("aura", "sp_awaken"),
        S("finisher", "sp_finisher", { style: "star", freeze: true }, 116)],
    variares: [S("aura", "sp_awaken"), S("lightning", "sp_dash", { n: 1 }, 40), S("dash", "sp_dash", { n: 1, guard: true }, 36),
        S("tornado", "sp_vortex", { r: 4, h: 7, k: 0.9, sparks: true }, 64), S("lightning", "sp_finisher", { n: 3, crater: true }, 80)],
    beffal: [S("aura", "sp_guard"), S("freeze", "sp_levitate", { r: 10, target: true }, 50), S("tornado", "sp_vortex", { r: 4, h: 8, k: 0.7, feathers: true }, 110),
        S("mirage", "sp_levitate", {}, 40), S("judgment", "sp_finisher", { requiem: true }, 84)],
    common: [S("dash", "sp_dash", { n: 1 }, 30), S("aura", "sp_guard"), S("upper", "sp_upper", {}, 40)],
};

const specOf = (b: Bey, id: number): Spec | undefined => MOVES[b.kind.base]?.[id];
const durOf = (b: Bey, id: number) => specOf(b, id)?.dur ?? (b.kind.moves[id]?.dur || 60);

// ------------------------------------------------------------------ starting a move
export function cooldownLeft(b: Bey, id: number) {
    return Math.max(0, b.cooldown[id] - system.currentTick);
}

export function canUse(b: Bey, id: number, forced = false): boolean {
    if (b.state !== 0 || !specOf(b, id)) return false;
    if (forced) return true;
    if (b.age < OPENING_LOCK) return false;
    if (b.move) return false;
    return cooldownLeft(b, id) <= 0;
}

export function useMove(b: Bey, id: number, forced = false): boolean {
    if (!canUse(b, id, forced)) return false;
    const spec = specOf(b, id)!;
    const now = system.currentTick;
    b.cooldown[id] = now + Math.round((b.kind.moves[id]?.cd ?? 600) * COOLDOWN_SCALE);
    b.lastSpecial = now;
    const dim = b.e.dimension;
    playAction(b, spec.anim);
    sound(dim, "beyblade.cut_in", b.e.location, 1.2, 0.9);
    sound(dim, "beyblade.aura", b.e.location, 1.5, 1);
    shake(dim, b.e.location, 0.25, 0.3, 30);
    // the bey's spirit rises behind it (L-Drago's is the 3D dragon)
    if (!spec.dragon) particle(dim, "beyblade:spirit_" + (b.kind.base === "common" ? "libra" : b.kind.base), add(b.e.location, v3(0, 2.2, 0)), { color: colorOf(b.kind.base), size: 3 });
    ringOf(dim, "beyblade:flash", b.e.location, 0.8, 6, 0.4, { color: colorOf(b.kind.base) });
    if (spec.a === "aura" || spec.a === "wall") {
        b.buffUntil = now + Math.round(170 * 1.5);
        if (spec.dragon) summonDragon(b, Math.round(170 * 1.5), false);
        return true;
    }
    b.move = { id, t: 0, dur: durOf(b, id), data: { base: b.e.location } };
    if (spec.dragon) summonDragon(b, b.move.dur + 10, !!spec.p.roar);
    return true;
}

/** rival beys use their moves on their own, but not too often */
export function rivalTick(b: Bey) {
    if (b.ownerId || b.state !== 0 || b.move || !b.target) return;
    if (system.currentTick - b.lastSpecial < RIVAL_GAP || b.age < OPENING_LOCK) return;
    if (hdist(b.target.location, b.e.location) > 12 || Math.random() > 1 / 110) return;
    const id = Math.floor(Math.random() * b.kind.moves.length);
    useMove(b, id);
}

// ------------------------------------------------------------------ the dragon
const dragons = new Map<string, { d: Entity; until: number }>();

function summonDragon(b: Bey, ticks: number, roar: boolean) {
    const old = dragons.get(b.e.id);
    if (old && old.d.isValid()) {
        old.until = system.currentTick + ticks;
        try { old.d.setProperty("beyblade:mode", roar ? 1 : 0); } catch { /* */ }
        return;
    }
    try {
        const d = b.e.dimension.spawnEntity("beyblade:dragon_spirit", b.e.location);
        d.setProperty("beyblade:mode", roar ? 1 : 0);
        dragons.set(b.e.id, { d, until: system.currentTick + ticks });
        sound(b.e.dimension, "beyblade.dragon_roar", b.e.location, 2.2, 1);
    } catch { /* ignore */ }
}

export function tickDragons() {
    for (const [id, s] of dragons) {
        const b = beys.get(id);
        if (!b || !b.e.isValid() || system.currentTick > s.until || b.state !== 0 || !s.d.isValid()) {
            try { if (s.d.isValid()) { particle(s.d.dimension, "beyblade:flash", s.d.location, { color: [1, 0.2, 0.3] }); s.d.remove(); } } catch { /* */ }
            dragons.delete(id);
            continue;
        }
        const look = b.target?.isValid() ? b.target.location : add(b.e.location, v3(0, 0, 1));
        try { s.d.teleport(b.e.location, { facingLocation: v3(look.x, b.e.location.y, look.z) }); } catch { /* */ }
        if (system.currentTick % 6 === 0) particle(b.e.dimension, "beyblade:fire", add(b.e.location, v3(rnd(-2, 2), rnd(0.5, 3), rnd(-2, 2))));
    }
}

// ------------------------------------------------------------------ while a move runs
function enemies(b: Bey, r: number, at?: Vector3): Entity[] {
    const c = at ?? b.e.location;
    const out: Entity[] = [];
    const q: EntityQueryOptions = { location: c, maxDistance: r };
    for (const e of b.e.dimension.getEntities(q)) {
        if (e.id === b.e.id || e.id === b.ownerId || e.typeId === "beyblade:dragon_spirit" || e.typeId === "minecraft:item") continue;
        if (e.typeId === "beyblade:bey") {
            const o = beys.get(e.id);
            if (!o || !isEnemy(b, o) || o.state !== 0) continue;
        } else if (!(e as any).getComponent?.("minecraft:health")) continue;
        out.push(e);
    }
    return out;
}

function hit(b: Bey, e: Entity, spin: number, hearts: number, push?: Vector3) {
    if (e.typeId === "beyblade:bey") {
        const o = beys.get(e.id);
        if (o) {
            damageSpin(o, spin);
            o.lastHeavy = system.currentTick;
            playAction(o, "hit_heavy");
        }
    } else {
        try { e.applyDamage(hearts, { cause: "entityAttack" as any, damagingEntity: b.e }); } catch { /* */ }
    }
    if (push) {
        try { if (e.typeId === "minecraft:player") e.applyKnockback(push.x, push.z, hlen(push) * 1.5, push.y); else e.applyImpulse(push); } catch { /* */ }
    }
}

function setVel(b: Bey, v: Vector3) {
    try {
        const cur = b.e.getVelocity();
        b.e.applyImpulse(v3(v.x - cur.x, v.y - cur.y, v.z - cur.z));
    } catch { /* */ }
}

function impact(b: Bey, style: Style, r: number, dmg: number) {
    const c = b.e.location;
    crater(b.e.dimension, c, r, r * 0.55, style);
    shockwave(b.e.dimension, b.e, c, r * 2, colorOf(b.kind.base));
    for (const e of enemies(b, r + 1.5)) {
        const rel = norm(flat(sub(e.location, c)));
        hit(b, e, dmg, 10, add(mul(rel, 0.6), v3(0, 0.6, 0)));
    }
}

/** the shooting star / meteor dive: up into the sky, hang above the target, then straight down */
function dive(b: Bey, m: any, p: any) {
    const t = m.t;
    const dim = b.e.dimension;
    const target = b.target?.isValid() ? b.target.location : m.data.base;
    if (t === 1) { sound(dim, "beyblade.sky_launch", b.e.location, 2.4, 1); shockwave(dim, b.e, b.e.location, 4, colorOf(b.kind.base)); }
    if (t < 18) {
        const dy = m.data.base.y + p.h - b.e.location.y;
        setVel(b, v3(0, clamp(dy * 0.25, 0.25, 1.8), 0));
        particle(dim, p.style === "star" ? "beyblade:star" : p.style === "fire" ? "beyblade:fire" : "beyblade:puff", b.e.location);
    } else if (t < 40) {
        const above = v3(target.x, m.data.base.y + p.h, target.z);
        setVel(b, mul(sub(above, b.e.location), 0.15));
        if (t % 4 === 0) sound(dim, "beyblade.star_chime", b.e.location, 1.4, 1 + (t - 18) * 0.03);
        particle(dim, "beyblade:spirit_" + b.kind.base, add(b.e.location, v3(0, 1, 0)), { color: colorOf(b.kind.base), size: 4 });
        if (p.style === "star") particle(dim, "beyblade:ring", add(target, v3(0, 0.1, 0)), { color: [1, 0.85, 0.4], size: 6 });
    } else if (!m.data.landed) {
        if (t === 40) { sound(dim, "beyblade.meteor_dive", b.e.location, 2.6, 1); m.data.aim = target; }
        const to = sub(m.data.aim, b.e.location);
        const l = Math.sqrt(to.x * to.x + to.y * to.y + to.z * to.z);
        setVel(b, l > 0.001 ? mul(to, Math.min(2.6, l) / l) : v3(0, -1, 0));
        particle(dim, p.style === "fire" ? "beyblade:fire" : "beyblade:trail", b.e.location, { color: colorOf(b.kind.base) });
        if (l < 1.3 || t > 70 || ((b.e as any).isOnGround && t > 44)) {
            m.data.landed = true;
            impact(b, p.style ?? "earth", p.r ?? 4, p.dmg ?? 120);
            sound(dim, "beyblade.meteor_impact", b.e.location, 2.8, 1);
            m.t = Math.max(m.t, m.dur - 12);
        }
    }
}

export function tickMove(b: Bey) {
    const m = b.move;
    if (!m) {
        if (system.currentTick < b.buffUntil) auraTick(b);
        return;
    }
    if (b.state !== 0) { b.move = undefined; return; }
    m.t++;
    const spec = specOf(b, m.id)!;
    const p = spec.p ?? {};
    const dim = b.e.dimension;
    const c = b.e.location;
    const t = m.t;
    const col = colorOf(b.kind.base);
    switch (spec.a) {
        case "dash": {
            const n = p.n ?? 1;
            const seg = Math.max(8, Math.floor(m.dur / n));
            const k = t % seg;
            if (k === 1) { m.data.hits = new Set(); sound(dim, "beyblade.charge", c, 1.6, 1.1); }
            const tgt = b.target?.isValid() ? b.target.location : add(c, v3(rnd(-3, 3), 0, rnd(-3, 3)));
            const d = norm(flat(sub(tgt, c)));
            if (k < seg * 0.3) setVel(b, mul(d, 0.05));
            else setVel(b, add(mul(d, 1.35), v3(0, -0.1, 0)));
            particle(dim, "beyblade:trail", add(c, v3(0, 0.35, 0)), { color: col });
            if (p.fire) field(dim, c, 1.5, "fire", 1);
            for (const e of enemies(b, 1.4)) {
                if (m.data.hits.has(e.id)) continue;
                m.data.hits.add(e.id);
                hit(b, e, 70, 6, add(mul(d, 0.9), v3(0, 0.3, 0)));
                sound(dim, "beyblade.clash_heavy", c, 2, 1.1);
                particle(dim, "beyblade:flash", c, { color: col });
                shake(dim, c, 0.4, 0.3, 20);
            }
            break;
        }
        case "dive":
            dive(b, m, p);
            break;
        case "storm": {
            // Storm Bringer: Pegasus circles the opponent and whips up a tornado that lifts it, then drops it
            if (t === 1) { sound(dim, "beyblade.storm_cloud", c, 2, 1); m.data.eye = b.target?.isValid() ? b.target.location : c; }
            if (b.target?.isValid() && t < 70) m.data.eye = add(m.data.eye, mul(sub(b.target.location, m.data.eye), 0.08));
            const eye = m.data.eye as Vector3;
            if (t < 80) {
                const a = t * 0.55 * (b.left ? -1 : 1);
                const rr = Math.min(2.8, 0.6 + t * 0.08);
                const want = add(eye, v3(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                const dv = flat(sub(want, c));
                setVel(b, v3(dv.x * 0.55, 0, dv.z * 0.55));
                if (t > 8) tornado(dim, b.e, eye, 4.2, 12, 0.8 + t / 100, false, t, b.ownerId);
                if (t > 14 && t % 16 === 0) { particle(dim, "beyblade:lightning", add(eye, v3(rnd(-1, 1), 4, rnd(-1, 1)))); sound(dim, "beyblade.thunder_strike", eye, 1.2, 1.2); }
            } else if (t === 80) {
                shockwave(dim, b.e, eye, 6, col);
                for (const e of enemies(b, 6, eye)) hit(b, e, 90, 8, v3(0, -1.2, 0));
            }
            break;
        }
        case "tornado": {
            const center = c;
            tornado(dim, b.e, center, p.r ?? 4, p.h ?? 8, p.k ?? 1, false, t, b.ownerId);
            if (p.feathers && t % 4 === 0) particle(dim, "beyblade:feather", add(center, v3(0, 2, 0)), { color: col });
            if (p.sparks && t % 3 === 0) particle(dim, "beyblade:spark", add(center, v3(rnd(-2, 2), rnd(0.5, 3), rnd(-2, 2))));
            if (p.rain && t === 1) { try { dim.runCommandAsync("weather thunder 400"); } catch { /* */ } }
            if (t % 10 === 0) for (const e of enemies(b, p.r ?? 4)) hit(b, e, 8, 1);
            if (p.dive && t === m.dur - 30) { m.data.base = c; m.data.diveT = 0; }
            if (p.dive && t > m.dur - 30) {
                if (t === m.dur - 6) impact(b, "earth", 4, 120);
            }
            break;
        }
        case "drill": {
            // Inferno Blast: drills in, the ground turns to sand and erupts into a sand tornado, then the dive
            if (t === 1) sound(dim, "beyblade.inferno_drill", c, 1.4, 1);
            if (t < 24) {
                setVel(b, v3(0, -0.05, 0));
                field(dim, c, 4, "sand", 4);
                pillar(dim, c, 1, 2 + t * 0.15, "sand", t);
                for (const e of enemies(b, 9)) {
                    const pull = norm(flat(sub(c, e.location)));
                    try { if (e.typeId !== "minecraft:player") e.applyImpulse(mul(pull, 0.06)); } catch { /* */ }
                }
            } else if (t < 52) {
                if (t === 24) sound(dim, "beyblade.inferno_tornado", c, 2, 1);
                const dy = m.data.base.y + 6 - c.y;
                setVel(b, v3(0, clamp(dy * 0.12, -0.6, 0.6), 0));
                const base = v3(c.x, m.data.base.y, c.z);
                pillar(dim, base, 2.4, 9, "sand", t);
                pillar(dim, base, 1.6, 9, "fire", t);
                tornado(dim, b.e, base, 3.5, 9, 0.8, false, t, b.ownerId);
            } else if (!m.data.landed) {
                const aim = b.target?.isValid() ? b.target.location : m.data.base;
                const d = flat(sub(aim, c));
                setVel(b, v3(d.x * 0.14, -1.5, d.z * 0.14));
                if ((b.e as any).isOnGround || t > 76) {
                    m.data.landed = true;
                    impact(b, "sand", 4, 140);
                    sound(dim, "beyblade.inferno_impact", c, 2.5, 1);
                }
            }
            break;
        }
        case "shock": {
            for (const at of p.at ?? []) {
                if (t === at) {
                    const r = (p.r ?? 5) + (at - (p.at[0] ?? 0)) * 0.05;
                    shockwave(dim, b.e, c, r, p.color ?? col);
                    sound(dim, "beyblade.sonic_wave", c, 1.6, 0.9 + at * 0.005);
                    for (const e of enemies(b, r)) hit(b, e, p.dmg ?? 25, 4, add(mul(norm(flat(sub(e.location, c))), 0.6), v3(0, 0.2, 0)));
                    if (p.crater && at === p.at[0]) crater(dim, c, 3, 2, p.crater);
                }
            }
            setVel(b, v3(0, 0, 0));
            break;
        }
        case "steal":
        case "judgment": {
            const r = p.r ?? 12;
            if (spec.a === "judgment" && t === 1) sound(dim, "beyblade.judgment_start", c, 2, 1);
            const end = spec.a === "judgment" ? m.dur - 26 : m.dur;
            if (t > 10 && t < end) {
                tornado(dim, b.e, c, Math.min(r, 6), 5, 0.6, false, t, b.ownerId);
                for (const e of enemies(b, r)) {
                    if (e.typeId === "beyblade:bey") {
                        const o = beys.get(e.id);
                        if (o) { const dd = Math.min(5, o.spin); damageSpin(o, dd); b.spin = Math.min(b.max, b.spin + dd * 0.6); }
                    } else if (t % 10 === 0) hit(b, e, 0, 2);
                    if (t % 5 === 0) particle(dim, "beyblade:trail", add(e.location, v3(0, 0.6, 0)), { color: col });
                }
                if (t % 20 === 0) sound(dim, "beyblade.drain", c, 1.2, 1);
            }
            if (spec.a === "judgment" && t === end) {
                sound(dim, "beyblade.judgment_strike", c, 2.5, p.requiem ? 0.7 : 1);
                shockwave(dim, b.e, c, 12, col);
                crater(dim, c, p.requiem ? 3 : 2.5, 1.4, p.requiem ? "earth" : "star");
                for (const e of enemies(b, 14)) { hit(b, e, 130, 10, v3(0, 0.5, 0)); particle(dim, "beyblade:beam", e.location, { color: col }); }
            }
            break;
        }
        case "lightning": {
            const n = p.n ?? 1;
            const step = Math.max(6, Math.floor((m.dur - 10) / n));
            if (t % step === 5 && t < m.dur - 4) {
                const at = b.target?.isValid() ? b.target.location : add(c, v3(rnd(-3, 3), 0, rnd(-3, 3)));
                particle(dim, "beyblade:lightning", add(at, v3(0, 3.5, 0)));
                particle(dim, "beyblade:flash", at, { color: [0.8, 0.9, 1] });
                sound(dim, "beyblade.thunder_strike", at, 2, 1.2);
                shake(dim, at, 0.6, 0.4, 24);
                for (const e of enemies(b, 2.5, at)) hit(b, e, 60, 6, v3(0, 0.4, 0));
                if (p.crater && t + step >= m.dur - 4) crater(dim, at, 4, 2.5, "storm");
            }
            break;
        }
        case "freeze": {
            if (t === 1) sound(dim, "beyblade.time_stop", c, 2, 1);
            const list = p.target ? (b.target?.isValid() ? [b.target] : []) : enemies(b, p.r ?? 12);
            for (const e of list) {
                if (e.typeId === "beyblade:bey") { const o = beys.get(e.id); if (o) { o.stun = 2; setVel(o, v3(0, 0, 0)); } }
                else { try { e.addEffect("slowness", 10, { amplifier: 10, showParticles: false }); } catch { /* */ } }
                if (t % 5 === 0) particle(dim, "minecraft:portal_reverse_particle", add(e.location, v3(0, 0.5, 0)));
            }
            if (t % 10 === 0) particle(dim, "beyblade:ring", add(c, v3(0, 0.2, 0)), { color: col, size: (p.r ?? 10) * 1.5 });
            break;
        }
        case "beam": {
            if (t === 1) sound(dim, "beyblade.buster_charge", c, 1.5, 1);
            if (t < 30) { setVel(b, v3(0, clamp(m.data.base.y + 2.4 - c.y, -0.4, 0.4) * 0.2, 0)); break; }
            if (t === 30) sound(dim, "beyblade.buster_fire", c, 2, 1);
            if (!b.target?.isValid()) break;
            const to = sub(add(b.target.location, v3(0, 0.4, 0)), add(c, v3(0, 0.35, 0)));
            const l = Math.sqrt(to.x * to.x + to.y * to.y + to.z * to.z);
            for (let i = 0; i < l; i += 0.6) particle(dim, "beyblade:trail", add(add(c, v3(0, 0.35, 0)), mul(to, i / l)), { color: col });
            if (t % 4 === 0) hit(b, b.target, 14, 2, mul(norm(flat(to)), 0.1));
            if (t % 5 === 0) particle(dim, "minecraft:sonic_explosion", b.target.location);
            break;
        }
        case "finisher": {
            if (t === 1) sound(dim, "beyblade.judgment_start", c, 2, 1);
            if (p.freeze) for (const e of enemies(b, 14)) if (e.typeId === "beyblade:bey") { const o = beys.get(e.id); if (o) o.stun = 2; }
            if (t < 30) {
                setVel(b, v3(0, clamp(m.data.base.y + 8 - c.y, -0.6, 0.8) * 0.25, 0));
                if (p.style === "fire") field(dim, m.data.base, 4, "fire", 2);
            } else if (t < 50) {
                const tgt = b.target?.isValid() ? b.target.location : m.data.base;
                setVel(b, mul(sub(v3(tgt.x, m.data.base.y + 8, tgt.z), c), 0.15));
                if (t % 4 === 0) shake(dim, c, 0.3, 0.3, 30);
            } else if (!m.data.landed) {
                const tgt = b.target?.isValid() ? b.target.location : m.data.base;
                const to = sub(tgt, c);
                const l = Math.sqrt(to.x * to.x + to.y * to.y + to.z * to.z);
                setVel(b, l > 0.01 ? mul(to, Math.min(2.4, l) / l) : v3(0, -1, 0));
                if (l < 1.3 || t > m.dur - 14) {
                    m.data.landed = true;
                    impact(b, p.style ?? "earth", 5, 170);
                    shockwave(dim, b.e, c, 12, col);
                    if (p.style === "fire") field(dim, c, 6, "fire", 30);
                }
            }
            break;
        }
        case "upper": {
            if (t === 1) m.data.hits = new Set();
            const tgt = b.target?.isValid() ? b.target.location : c;
            const d = norm(flat(sub(tgt, c)));
            if (t < m.dur * 0.6) setVel(b, add(mul(d, 1.1), v3(0, 0.05, 0)));
            for (const e of enemies(b, 1.4)) {
                if (m.data.hits.has(e.id)) continue;
                m.data.hits.add(e.id);
                hit(b, e, 80, 6, v3(d.x * 0.3, 1.1, d.z * 0.3));
                shockwave(dim, b.e, c, 4, col);
            }
            break;
        }
        case "rewind": {
            if (t === 1) { sound(dim, "beyblade.rewind", c, 2, 1); m.data.from = b.spin; }
            if (t % 3 === 0) ringOf(dim, "beyblade:star", c, 1.2, 4, 0.5);
            b.spin = Math.min(b.max, b.spin + b.max * 0.006);
            break;
        }
        case "mirage": {
            if (t % 8 === 1) {
                const a = Math.random() * Math.PI * 2;
                particle(dim, "beyblade:spirit_beffal", add(c, v3(0, 1.2, 0)), { color: col, size: 2 });
                try { b.e.teleport(add(c, v3(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5))); } catch { /* */ }
                sound(dim, "beyblade.feather_whirl", c, 1.2, 1.3);
            }
            break;
        }
        default:
            break;
    }
    if (m.t >= m.dur) b.move = undefined;
}

function auraTick(b: Bey) {
    const dim = b.e.dimension;
    const spec = b.kind.base;
    if (system.currentTick % 5 === 0) particle(dim, "beyblade:trail", add(b.e.location, v3(rnd(-0.4, 0.4), rnd(0.2, 0.9), rnd(-0.4, 0.4))), { color: colorOf(spec) });
    if (spec === "leone") tornado(dim, b.e, b.e.location, 3.2, 4, 0.9, true, system.currentTick, b.ownerId);
}

export const _arch = (b: Bey, id: number) => specOf(b, id)?.a;
export const ratio = ratioOf;
