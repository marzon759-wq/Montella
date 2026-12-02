import { Dimension, Entity, ItemStack, Player, Vector3, system, world } from "@minecraft/server";
import { KINDS, PARTS, PART_NAMES, TIPS, TIP_TOP, TRACKS, TRACK_H } from "./data.gen";
import { colorOf, particle, shake, sound } from "./fx";
import { add, clamp, flat, hdist, hlen, mul, norm, rnd, sub, v3 } from "./util";
import { flatten } from "./world";

/**
 * A spinning bey: the entity plus its battle state. The Java BeybladeEntity in short: spin and spin decay, tip physics
 * (rubber grips and wears, sharp holds the centre...), seeking the opponent, the flower pattern, stadium slope and
 * ring out, clashes with the sideways wind, burst finish and sleep out.
 */
export type Kind = (typeof KINDS)[number];

export interface Bey {
    e: Entity;
    kind: Kind;
    kindIndex: number;
    ownerId?: string;
    track: string;
    tip: string;
    spin: number;
    max: number;
    state: number;          // 0 battle, 1 sleep out, 2 recall, 3 burst
    stateT: number;
    age: number;
    phase: number;
    target?: Entity;
    lastHeavy: number;
    move?: { id: number; t: number; dur: number; data: any };
    cooldown: number[];
    lastSpecial: number;
    buffUntil: number;
    stun: number;
    actn: number;
    left: boolean;
    stats: { atk: number; def: number; sta: number; spd: number; w: number };
    stadium?: { x: number; y: number; z: number; r: number };
    lastProps: Record<string, number | boolean>;
    clashCd: number;
    /** the horizontal velocity the script wants; Bedrock's ground friction is undone every tick (see applyVel) */
    vel: Vector3;
    /** a vertical velocity to set this tick (special moves), else gravity is left alone */
    vy?: number;
    lastPos: Vector3;
    wallCd: number;
}

export const beys = new Map<string, Bey>();
export const OPENING_LOCK = 200;
export const RIVAL_GAP = 400;
export const COOLDOWN_SCALE = 2.5;
const TIPFAM = (t: string) => {
    const f = PARTS[t]?.f ?? {};
    if (f.rubber) return 1;
    if (f.ball) return 2;
    if (f.free) return 3;
    if (f.sharp) return 4;
    return 5;
};

export const kindIndexOf = (id: string) => KINDS.findIndex(k => k.id === id);
export const kindByItem = (item: string) => KINDS.find(k => "beyblade:" + k.item === item);

function sumStats(kind: Kind, track: string, tip: string) {
    const ids = [kind.stock[0], kind.stock[1], kind.stock[2], track, tip];
    const s = { atk: 0, def: 0, sta: 0, spd: 0, w: 0 };
    for (const id of ids) {
        const p = PARTS[id];
        if (!p) continue;
        s.atk += p.atk; s.def += p.def; s.sta += p.sta; s.spd += p.spd; s.w += p.w;
    }
    return s;
}

const mulOf = (stat: number) => clamp(1 + (stat - 35) / 140, 0.7, 1.5);

// ------------------------------------------------------------------ tip physics (Java TipPhysics)
function tipFlags(tip: string) {
    const p = PARTS[tip];
    return { ...(p?.f ?? {}), tip: p?.tip ?? "FLAT" } as any;
}

function groundFriction(f: any) {
    if (f.rubber) return f.sharp ? 0.957 : 0.966;
    if (f.metal) return f.sharp ? 0.944 : 0.969;
    if (f.tip === "QUAKE") return 0.962;
    if (f.sharp) return f.free ? 0.938 : 0.942;
    if (f.ball) return 0.952;
    if (f.defense) return 0.947;
    if (f.tip.includes("FLAT")) return 0.962;
    return 0.955;
}

function drive(f: any, ratio: number, left: boolean) {
    let d = 0;
    if (f.rubber) {
        d = f.sharp ? 0.0018 : f.ball ? 0.0024 : 0.0058;
        d *= 0.55 + 0.45 * ratio;
        if (f.tip === "LEFT_RUBBER_FLAT" && left) d *= 1.3;
    } else if (f.tip === "EXTREME_FLAT") d = 0.0062;
    else if (f.metal && !f.sharp) d = f.ball ? 0.0016 : 0.0048;
    else if (f.tip.includes("FLAT")) d = 0.0038;
    else if (f.tip.includes("SEMI")) d = 0.0022;
    else if (f.ball) d = 0.001;
    return d * Math.max(0.2, ratio) * 2.2;
}

function decayMul(f: any) {
    if (f.free) return 0.86;
    if (f.rubber) return f.sharp ? 1.04 : 1.12;
    if (f.tip === "QUAKE") return 1.15;
    if (f.tip === "EXTREME_FLAT") return 1.08;
    if (f.sharp) return f.metal ? 0.88 : 0.92;
    return f.metal ? 1.03 : 1.0;
}

function knockMul(f: any) {
    if (f.tip === "RUBBER_DEFENSE_FLAT") return 0.86;
    if (f.wide || f.defense) return 0.9;
    if (f.ball) return 0.94;
    if (f.rubber) return 0.95;
    return f.sharp ? 1.05 : 1.0;
}

const steadiness = (f: any) => (f.free ? 0.7 : f.sharp ? 0.8 : f.ball ? 0.85 : f.wide ? 0.75 : f.rubber ? 1.15 : 1.0);

// ------------------------------------------------------------------ spawning
export function spawnBey(dim: Dimension, at: Vector3, kindId: string, track: string, tip: string, owner?: Player, vel?: Vector3): Bey | undefined {
    const ki = kindIndexOf(kindId);
    if (ki < 0) return undefined;
    const kind = KINDS[ki];
    let e: Entity;
    try { e = dim.spawnEntity("beyblade:bey", at); } catch { return undefined; }
    const stats = sumStats(kind, track, tip);
    const max = 1000 * mulOf(stats.sta) * (0.9 + 0.1 * mulOf(stats.w / 3));
    const b: Bey = {
        e, kind, kindIndex: ki, ownerId: owner?.id, track, tip, spin: max, max, state: 0, stateT: 0, age: 0, phase: Math.random() * 6,
        lastHeavy: -100, cooldown: kind.moves.map(() => 0), lastSpecial: -10000, buffUntil: 0, stun: 0, actn: 0, left: kind.left, stats,
        lastProps: {}, clashCd: 0, vel: v3(0, 0, 0), lastPos: at, wallCd: 0,
    };
    e.setDynamicProperty("beyblade:data", JSON.stringify({ kind: kind.id, track, tip, owner: owner?.id ?? "", max }));
    applyLook(b);
    beys.set(e.id, b);
    if (vel) setVelocity(b, vel);
    playAction(b, "launch");
    sound(dim, "beyblade.launch", at, 1.4, 1);
    sound(dim, "beyblade.spin_loop", at, 0.6, 1);
    return b;
}

/** re-adopt beys that were saved with the world */
export function adopt(e: Entity) {
    if (beys.has(e.id)) return;
    const raw = e.getDynamicProperty("beyblade:data");
    let d: any = null;
    try { d = typeof raw === "string" ? JSON.parse(raw) : null; } catch { d = null; }
    const kind = KINDS.find(k => k.id === d?.kind) ?? KINDS[Math.floor(Math.random() * KINDS.length)];
    const track = d?.track ?? kind.stock[3], tip = d?.tip ?? kind.stock[4];
    const stats = sumStats(kind, track, tip);
    const max = d?.max ?? 1000;
    const b: Bey = {
        e, kind, kindIndex: KINDS.indexOf(kind), ownerId: d?.owner || undefined, track, tip, spin: max * 0.8, max, state: 0, stateT: 0, age: 40,
        phase: 0, lastHeavy: -100, cooldown: kind.moves.map(() => 0), lastSpecial: -10000, buffUntil: 0, stun: 0, actn: 0, left: kind.left, stats,
        lastProps: {}, clashCd: 0, vel: v3(0, 0, 0), lastPos: e.location, wallCd: 0,
    };
    if (!d) e.setDynamicProperty("beyblade:data", JSON.stringify({ kind: kind.id, track, tip, owner: "", max }));
    applyLook(b);
    beys.set(e.id, b);
}

function setProp(b: Bey, id: string, v: number | boolean, eps = 0) {
    const old = b.lastProps[id];
    if (old !== undefined && (typeof v === "boolean" ? old === v : Math.abs((old as number) - (v as number)) <= eps)) return;
    try { b.e.setProperty(id, v); b.lastProps[id] = v; } catch { /* ignore */ }
}

export function applyLook(b: Bey) {
    const tt = TIP_TOP[b.tip] ?? 2.6;
    const th = TRACK_H[b.track] ?? 3.6;
    setProp(b, "beyblade:kind", b.kindIndex);
    setProp(b, "beyblade:track", Math.max(0, TRACKS.indexOf(b.track)));
    setProp(b, "beyblade:tip", Math.max(0, TIPS.indexOf(b.tip)));
    setProp(b, "beyblade:left", b.left);
    setProp(b, "beyblade:free", !!tipFlags(b.tip).free);
    setProp(b, "beyblade:tipfam", TIPFAM(b.tip));
    setProp(b, "beyblade:tiptop", tt);
    setProp(b, "beyblade:lift", clamp(tt + th - b.kind.wheelBottom, -20, 40));
    setProp(b, "beyblade:steady", steadiness(tipFlags(b.tip)));
}

const ACTIONS = ["hit_light", "hit_heavy", "hit_wall", "land", "launch", "evade", "shield_hit", "grind", "special_clash", "spirit", "xtreme_dash", "rail",
    "sp_awaken", "sp_dive", "sp_drill", "sp_dash", "sp_vortex", "sp_guard", "sp_steal", "sp_levitate", "sp_finisher", "sp_upper"];

export function playAction(b: Bey, name: string) {
    const i = ACTIONS.indexOf(name);
    if (i < 0) return;
    b.actn = (b.actn + 1) % 1000;
    try { b.e.setProperty("beyblade:act", i + 1); b.e.setProperty("beyblade:actn", b.actn); } catch { /* ignore */ }
}

export const ratioOf = (b: Bey) => clamp(b.spin / b.max, 0, 1);
export const isEnemy = (a: Bey, o: Bey) => a !== o && (a.ownerId === undefined || o.ownerId === undefined || a.ownerId !== o.ownerId);
export const ownerOf = (b: Bey): Player | undefined => b.ownerId ? world.getAllPlayers().find(p => p.id === b.ownerId) : undefined;
export const attackMul = (b: Bey) => mulOf(b.stats.atk) * (system.currentTick < b.buffUntil && b.kind.buff === 1 ? 1.25 : 1);
export const guardMul = (b: Bey) => (system.currentTick < b.buffUntil && b.kind.buff === 2 ? 0.6 : 1) / mulOf(b.stats.def);

export function damageSpin(b: Bey, amount: number) {
    if (b.state !== 0) return;
    let taken = amount * guardMul(b);
    if (tipFlags(b.tip).free) taken *= 0.86;
    b.spin -= taken;
}

// ------------------------------------------------------------------ velocity
/** sets the velocity a bey should have (y too); applied once at the end of its tick */
export function setVelocity(b: Bey, v: Vector3) {
    b.vel = v3(v.x, 0, v.z);
    b.vy = v.y;
}

/** gives the entity the velocity the script wants, whatever friction did to it since the last tick */
export function applyVel(b: Bey) {
    if (b.state !== 0 || !b.e.isValid()) { b.vy = undefined; return; }
    try {
        const cur = b.e.getVelocity();
        b.e.applyImpulse(v3(b.vel.x - cur.x, b.vy === undefined ? 0 : b.vy - cur.y, b.vel.z - cur.z));
    } catch { /* ignore */ }
    b.vy = undefined;
}

/** pushes any entity; a bey keeps the push in its own velocity */
export function push(e: Entity, imp: Vector3) {
    const b = beys.get(e.id);
    if (b) {
        b.vel = add(b.vel, v3(imp.x, 0, imp.z));
        if (Math.abs(imp.y) > 0.005) {
            if (b.vy !== undefined) b.vy += imp.y;
            else try { e.applyImpulse(v3(0, imp.y, 0)); } catch { /* */ }
        }
        return;
    }
    try {
        if (e.typeId === "minecraft:player") e.applyKnockback(imp.x, imp.z, hlen(imp) * 1.3, Math.max(0, imp.y));
        else e.applyImpulse(imp);
    } catch { /* ignore */ }
}

// ------------------------------------------------------------------ per tick
export function tickBey(b: Bey, all: Bey[]) {
    const e = b.e;
    if (!e.isValid()) { beys.delete(e.id); return; }
    b.age++;
    b.stateT++;
    if (b.clashCd > 0) b.clashCd--;
    const dim = e.dimension;
    const f = tipFlags(b.tip);
    if (b.state !== 0) {
        if (b.state === 2) return recallTick(b);
        if (b.stateT > 70) finishDefeat(b);
        return;
    }
    // spin decay
    const ratio = ratioOf(b);
    b.spin -= 0.6 * decayMul(f) / mulOf(b.stats.sta) * (e.isInWater ? 4 : 1);
    if (b.spin <= 0) return defeat(b);
    // target
    if (!b.target || !b.target.isValid() || b.age % 20 === 0) {
        let best: Bey | undefined, bd = 24;
        for (const o of all) {
            if (o === b || o.state !== 0 || !isEnemy(b, o) || o.e.dimension.id !== dim.id) continue;
            const d = hdist(o.e.location, e.location);
            if (d < bd) { bd = d; best = o; }
        }
        b.target = best?.e;
    }
    // movement. The script keeps its own velocity (b.vel): Bedrock slows every entity on the ground to about half its
    // speed each tick, so reading the velocity back would make beys crawl. applyVel() sets it again after the move code.
    const pos = e.location;
    const moved = hlen(sub(pos, b.lastPos));
    const want = hlen(b.vel);
    b.lastPos = pos;
    let onGround = true;
    try { onGround = e.isOnGround; } catch { /* */ }
    if (b.wallCd > 0) b.wallCd--;
    if (want > 0.12 && moved < want * 0.3 && b.age > 3 && !b.move && b.wallCd <= 0) {
        // ran into a block: bounce off it like off a stadium wall
        b.vel = mul(b.vel, -0.5);
        b.wallCd = 8;
        playAction(b, "hit_wall");
        sound(dim, "beyblade.wall_hit", pos, 1, rnd(0.9, 1.1));
        particle(dim, "beyblade:spark", add(pos, v3(0, 0.3, 0)));
    }
    let nv = v3(b.vel.x, 0, b.vel.z);
    if (b.move === undefined && b.stun <= 0) {
        if (onGround) nv = mul(nv, groundFriction(f));
        const spd = mulOf(b.stats.spd) * (0.55 + 0.45 * ratio);
        const dr = drive(f, ratio, b.left);
        if (dr > 0) {
            b.phase += 0.07 * (b.left ? -1 : 1);
            nv = add(nv, v3(Math.cos(b.phase) * dr, 0, Math.sin(b.phase) * dr));
        }
        if (f.tip === "QUAKE" && b.age % 9 === 0) {
            const a = Math.random() * Math.PI * 2;
            nv = add(nv, v3(Math.cos(a) * 0.05, 0, Math.sin(a) * 0.05));
            particle(dim, "minecraft:critical_hit_emitter", e.location);
        }
        if (b.target) {
            const to = flat(sub(b.target.location, e.location));
            const d = hlen(to);
            const want = f.sharp && !f.rubber ? 0.012 : 0.03;
            if (d > 0.5) nv = add(nv, mul(norm(to), want * spd));
        } else {
            const home = b.stadium ? v3(b.stadium.x, e.location.y, b.stadium.z) : (ownerOf(b)?.location ?? e.location);
            const to = flat(sub(home, e.location));
            if (hlen(to) > 3) nv = add(nv, mul(norm(to), 0.02));
        }
    } else if (b.stun > 0) {
        b.stun--;
        nv = mul(nv, 0.9);
    }
    // stadium slope: a pull toward the centre, and ring out past the wall
    if (b.stadium) {
        const to = sub(v3(b.stadium.x, 0, b.stadium.z), flat(e.location));
        const r = hlen(to);
        if (r > b.stadium.r + 1.2 || Math.abs(e.location.y - b.stadium.y) > 6) {
            sound(dim, "beyblade.defeat", e.location, 1.2, 1);
            return defeat(b);
        }
        nv = add(nv, mul(norm(to), 0.011 * clamp(r / b.stadium.r, 0, 1)));
    }
    const sp = hlen(nv);
    const cap = b.move ? 2.8 : 0.75;
    if (sp > cap) nv = mul(nv, cap / sp);
    b.vel = nv;
    // trail and tip effects
    if (sp > 0.25 && b.age % 2 === 0) particle(dim, "beyblade:trail", add(e.location, v3(0, 0.35, 0)), { color: colorOf(b.kind.base) });
    if (onGround && sp > 0.16 && b.age % 3 === 0) {
        if (f.rubber) particle(dim, "minecraft:basic_smoke_particle", e.location);
        else if (f.metal) particle(dim, "beyblade:spark", e.location);
    }
    // synced visuals
    if (b.age % 4 === 0) setProp(b, "beyblade:ratio", Math.round(ratio * 50) / 50, 0.01);
    if (b.age % 2 === 0) {
        setProp(b, "beyblade:lx", clamp(nv.z * 1.6, -1, 1), 0.04);
        setProp(b, "beyblade:lz", clamp(-nv.x * 1.6, -1, 1), 0.04);
        setProp(b, "beyblade:wob", clamp((b.lastHeavy > system.currentTick - 10 ? 0.6 : 0), 0, 1), 0.05);
    }
    if (b.age % 30 === 0 && ratio > 0.1) sound(dim, "beyblade.spin_loop", e.location, 0.35 + ratio * 0.4, 0.8 + ratio * 0.5);
}

// ------------------------------------------------------------------ clashes
export function collide(all: Bey[]) {
    for (let i = 0; i < all.length; i++) {
        const a = all[i];
        if (!a.e.isValid() || a.state === 2) continue;
        for (let j = i + 1; j < all.length; j++) {
            const o = all[j];
            if (!o.e.isValid() || o.state === 2 || o.e.dimension.id !== a.e.dimension.id) continue;
            const pa = a.e.location, pb = o.e.location;
            if (Math.abs(pa.y - pb.y) > 0.7) continue;
            const d = hdist(pa, pb);
            if (d >= 1.0 || d < 1e-4) continue;
            resolve(a, o, d);
        }
    }
}

function resolve(a: Bey, o: Bey, d: number) {
    const n = norm(flat(sub(o.e.location, a.e.location)));
    const va = a.vel, vb = o.vel;
    const rel = (va.x - vb.x) * n.x + (va.z - vb.z) * n.z;
    const sep = (1.0 - d) * 0.5 + 0.02;
    const fight = isEnemy(a, o) && a.state === 0 && o.state === 0;
    // separate and bounce
    const ka = knockMul(tipFlags(a.tip)), kb = knockMul(tipFlags(o.tip));
    const impulse = Math.max(0, rel) * 1.1 + sep;
    push(a.e, mul(n, -impulse * ka));
    push(o.e, mul(n, impulse * kb));
    if (!fight || a.clashCd > 0 || o.clashCd > 0) {
        if (fight && rel > -0.05) {
            damageSpin(a, 0.7 * attackMul(o));
            damageSpin(o, 0.7 * attackMul(a));
        }
        return;
    }
    if (rel < 0.05) return;
    a.clashCd = o.clashCd = 6;
    const impact = rel + 0.15;
    const heavy = impact > 0.55 || Math.random() < 0.08 * (attackMul(a) + attackMul(o));
    const toO = (heavy ? 55 : 18) * impact * attackMul(a);
    const toA = (heavy ? 55 : 18) * impact * attackMul(o);
    damageSpin(o, toO);
    damageSpin(a, toA);
    // spin steal: opposite spin, the left spinner drinks some of it (L-Drago)
    if (a.left !== o.left) {
        const thief = a.left ? a : o;
        thief.spin = Math.min(thief.max, thief.spin + (thief === a ? toO : toA) * 0.4);
    }
    if (heavy) { a.lastHeavy = system.currentTick; o.lastHeavy = system.currentTick; }
    playAction(a, heavy ? "hit_heavy" : "hit_light");
    playAction(o, heavy ? "hit_heavy" : "hit_light");
    clashFx(a, o, n, heavy, impact);
}

/** the gust thrown out sideways by a hit, the energies meeting, dust and sparks; light things blown away */
function clashFx(a: Bey, o: Bey, n: Vector3, heavy: boolean, impact: number) {
    const dim = a.e.dimension;
    const c = add(add(a.e.location, mul(n, 0.45)), v3(0, 0.38, 0));
    const perp = v3(-n.z, 0, n.x);
    sound(dim, heavy ? "beyblade.clash_heavy" : "beyblade.clash", c, heavy ? 2.2 : 1.4, rnd(0.8, 1.1));
    sound(dim, "beyblade.clash_wind", c, heavy ? 2 : 0.9, rnd(0.85, 1.15));
    particle(dim, "beyblade:wind", c, { dir: perp });
    particle(dim, "beyblade:wind", c, { dir: mul(perp, -1) });
    particle(dim, "beyblade:flash", add(c, mul(n, -0.15)), { color: colorOf(a.kind.base) });
    particle(dim, "beyblade:flash", add(c, mul(n, 0.15)), { color: colorOf(o.kind.base) });
    particle(dim, "beyblade:spark", c);
    if (heavy) {
        particle(dim, "beyblade:wind", c, { dir: perp });
        particle(dim, "beyblade:wind", c, { dir: mul(perp, -1) });
        particle(dim, "beyblade:dust", add(c, v3(0, -0.3, 0)));
        particle(dim, "beyblade:ring", add(c, v3(0, -0.3, 0)), { color: [0.9, 0.95, 1], size: 8 });
        particle(dim, "minecraft:large_explosion", c);
        shake(dim, c, 0.35 + Math.min(0.6, impact * 0.4), 0.35, 22);
        flatten(dim, c, 2.5 + impact * 1.5);
    }
    const r = heavy ? 6.5 : 3.5;
    const power = heavy ? 1 + Math.min(1, impact) : 0.45;
    for (const e of dim.getEntities({ location: c, maxDistance: r })) {
        if (e.typeId === "beyblade:bey" || e.typeId === "beyblade:dragon_spirit") continue;
        const rel = flat(sub(e.location, c));
        const dd = hlen(rel);
        if (dd < 0.01) continue;
        const side = Math.sign(rel.x * perp.x + rel.z * perp.z) || 1;
        const k = power * (1 - dd / r) * (e.id === a.ownerId || e.id === o.ownerId ? 0.35 : 0.8);
        const push = add(mul(perp, side * 0.6), mul(rel, 0.4 / dd));
        try {
            if (e.typeId === "minecraft:player") e.applyKnockback(push.x, push.z, k * 1.4, 0.15 * k);
            else e.applyImpulse(add(mul(push, k), v3(0, 0.12 * k, 0)));
        } catch { /* ignore */ }
    }
}

// ------------------------------------------------------------------ defeat
export function defeat(b: Bey) {
    if (b.state !== 0) return;
    b.move = undefined;
    const burst = system.currentTick - b.lastHeavy < 10;
    b.state = burst ? 3 : 1;
    b.stateT = 0;
    b.spin = 0;
    setProp(b, "beyblade:state", b.state);
    setProp(b, "beyblade:ratio", 0);
    const dim = b.e.dimension;
    sound(dim, "beyblade.defeat", b.e.location, 1.2, 1);
    if (burst) {
        sound(dim, "beyblade.clash_heavy", b.e.location, 2, 0.7);
        particle(dim, "beyblade:flash", add(b.e.location, v3(0, 0.4, 0)), { color: [1, 1, 1] });
        shake(dim, b.e.location, 0.5, 0.4, 20);
    }
    b.vel = v3(0, 0, 0);
    try { b.e.clearVelocity(); } catch { /* ignore */ }
}

function finishDefeat(b: Bey) {
    const owner = ownerOf(b);
    if (owner) giveBack(owner, b);
    else particle(b.e.dimension, "beyblade:puff", b.e.location);
    beys.delete(b.e.id);
    try { b.e.remove(); } catch { /* ignore */ }
}

export function recall(b: Bey) {
    if (b.state === 2) return;
    b.move = undefined;
    b.state = 2;
    b.stateT = 0;
    setProp(b, "beyblade:state", 2);
}

function recallTick(b: Bey) {
    const owner = ownerOf(b);
    if (!owner || owner.dimension.id !== b.e.dimension.id) return finishDefeat(b);
    const to = sub(add(owner.location, v3(0, 1.2, 0)), b.e.location);
    const d = Math.sqrt(to.x * to.x + to.y * to.y + to.z * to.z);
    if (d < 1.2 || b.stateT > 80) return finishDefeat(b);
    try {
        b.e.teleport(add(b.e.location, mul(to, Math.min(1, 0.9 / d))));
    } catch { /* ignore */ }
}

/** the bey item back in the owner's inventory, with its parts written on it */
export function beyItem(kind: Kind, track: string, tip: string): ItemStack {
    const it = new ItemStack("beyblade:" + kind.item, 1);
    try {
        it.setDynamicProperty("beyblade:track", track);
        it.setDynamicProperty("beyblade:tip", tip);
    } catch { /* ignore */ }
    it.setLore(["§7Track: §f" + partName(track), "§7Tip: §f" + partName(tip)]);
    return it;
}


export const partName = (id: string) => (PART_NAMES[id] ?? id).split(" (")[0].replace(" Spin Track", "").replace(" Performance Tip", "");

function giveBack(p: Player, b: Bey) {
    const inv = p.getComponent("minecraft:inventory") as any;
    const stack = beyItem(b.kind, b.track, b.tip);
    try {
        const left = inv?.container?.addItem(stack);
        if (left) p.dimension.spawnItem(left, p.location);
    } catch { p.dimension.spawnItem(stack, p.location); }
    sound(p.dimension, "beyblade.catch", p.location, 1, 1);
}
