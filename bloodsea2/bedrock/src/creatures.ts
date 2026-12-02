// The things of the Red Shore, each with its own rule (ported from the Java mod's state machines), moved by the script:
//   Wreck Isle - the Drowned Crew: they call in a friend's voice; get close and the head turns round first
//   Bone Isle  - the Bone Gatherer: blind, it hears the bone ground crack under you; crouch and it cannot find you
//   Hair Reef  - the Tide Mother: hair spreads round you on the blood, then she rises behind you; land or a flare
//   Eye Isle   - the Watcher: the horn, then the sun opens; anyone it sees is Marked
//   open sea   - the Wake behind rafts at night
import { world, Player, Entity, Vector3, MolangVariableMap } from "@minecraft/server";
import {
    NS, SEA_Y, SURFACE, overworld, setAnim, getAnim, act, sfx, rnd, clamp, wrapDeg, isDay, later, players, running, ws, blockAt, cmd, ps,
} from "./util";
import { regionAt, onBlood } from "./sea";
import { say, voice, card } from "./ui";
import { addBlood } from "./blood";

interface Brain { kind: string; state: string; t: number; life: number; mem: Record<string, any>; }
const BRAINS = new Map<string, Brain>();
const START: Record<string, string> = { drowned: "rise", gatherer: "assemble", tide_mother: "rise", wake: "follow", leviathan: "rise" };
const LOOP: Record<string, Record<string, string>> = {
    drowned: { rise: "rise", stand: "idle", call: "call", turn: "turn", chase: "run", grab: "run", watch: "watch", sink: "sink" },
    gatherer: { assemble: "assemble", stalk: "walk", swipe: "walk" },
    tide_mother: { rise: "rise", loom: "idle", reach: "idle", sink: "sink" },
    wake: { follow: "swim", lunge: "follow", dive: "dive" },
    leviathan: { rise: "rise", roar: "idle", bite: "idle" },
};

function brain(e: Entity): Brain {
    let b = BRAINS.get(e.id);
    if (!b) {
        const kind = e.typeId.replace(`${NS}:`, "");
        b = { kind, state: START[kind] ?? "idle", t: 0, life: 0, mem: {} };
        BRAINS.set(e.id, b);
    }
    return b;
}

export function setState(e: Entity, s: string): void { const b = brain(e); b.state = s; b.t = 0; }
function go(b: Brain, s: string): void { b.state = s; b.t = 0; }

function nearest(e: Entity, r: number): Player | undefined {
    return e.dimension.getPlayers({ location: e.location, maxDistance: r, closest: 1, excludeGameModes: ["spectator" as any, "creative" as any] })[0];
}

function watchedBy(p: Player, e: Entity, cos: number, h = 1): boolean {
    const eye = p.getHeadLocation();
    const to = { x: e.location.x - eye.x, y: e.location.y + h - eye.y, z: e.location.z - eye.z };
    const l = Math.hypot(to.x, to.y, to.z);
    if (l < 1e-3) return true;
    const v = p.getViewDirection();
    return (to.x * v.x + to.y * v.y + to.z * v.z) / l > cos;
}

/** the ground under a point (the top of whatever is solid), searching a little up and down */
function groundY(x: number, y: number, z: number): number {
    const dim = overworld();
    for (let yy = Math.floor(y) + 2; yy > Math.floor(y) - 6; yy--) {
        try {
            const b = dim.getBlock({ x: Math.floor(x), y: yy, z: Math.floor(z) });
            if (b && !b.isAir && !b.typeId.includes("hair") && !b.typeId.includes("vines") && !b.typeId.includes("skull") && !b.typeId.includes("deadbush")) {
                return b.typeId === `${NS}:blood` ? yy + 10 / 16 : yy + 1;
            }
        } catch { return y; }
    }
    return y;
}

function glide(e: Entity, tx: number, tz: number, speed: number, y?: number, turn = 8): number {
    const dx = tx - e.location.x, dz = tz - e.location.z, d = Math.hypot(dx, dz);
    const yaw0 = e.getRotation().y;
    let x = e.location.x, z = e.location.z, yaw = yaw0;
    if (d > 1e-3) {
        const s = Math.min(speed, d);
        x += dx / d * s; z += dz / d * s;
        yaw = yaw0 + clamp(wrapDeg(Math.atan2(dz, dx) * 180 / Math.PI - 90 - yaw0), -turn, turn);
    }
    const yy = y ?? groundY(x, e.location.y, z);
    try { e.teleport({ x, y: yy, z }, { rotation: { x: 0, y: yaw } }); } catch { /* */ }
    return d;
}

function face(e: Entity, p: Vector3, step: number, offset = 0): void {
    const yaw0 = e.getRotation().y;
    const yaw = yaw0 + clamp(wrapDeg(Math.atan2(p.z - e.location.z, p.x - e.location.x) * 180 / Math.PI - 90 + offset - yaw0), -step, step);
    try { e.setRotation({ x: 0, y: yaw }); } catch { /* */ }
}

function strike(p: Player, e: Entity, dmg: number, blood: number, pull = false): void {
    try { p.applyDamage(dmg, { cause: "entityAttack" as any, damagingEntity: e }); } catch { /* */ }
    addBlood(p, blood);
    const dx = p.location.x - e.location.x, dz = p.location.z - e.location.z, d = Math.hypot(dx, dz) || 1;
    try {
        const ride = p.getComponent("minecraft:riding") as any;
        if (ride?.entityRidingOn) (ride.entityRidingOn.getComponent("minecraft:rideable") as any)?.ejectRider(p);
        p.applyKnockback(pull ? -dx / d : dx / d, pull ? -dz / d : dz / d, 0.7, pull ? -0.3 : 0.45);
    } catch { /* */ }
}

/** someone the sea has not yet taken (Blood 75 and over: nearly one of them) */
function prey(p: Player): boolean { return ps(p).blood < 75; }

// ------------------------------------------------------------------ flares
const FLARES = new Map<string, number>();
let tick = 0;

export function lightFlare(p: Player): void {
    FLARES.set(p.id, tick + 300);
    sfx(p.dimension, "flare", p.location, 1.5, 1);
    for (const e of p.dimension.getEntities({ type: `${NS}:tide_mother`, location: p.location, maxDistance: 30 })) driveOff(e);
    endHunt(p);
}

function flareNear(at: Vector3, r: number): boolean {
    for (const p of players()) {
        if ((FLARES.get(p.id) ?? 0) > tick && Math.hypot(p.location.x - at.x, p.location.z - at.z) < r) return true;
    }
    return false;
}

export function flareLeft(p: Player): number { return Math.max(0, (FLARES.get(p.id) ?? 0) - tick); }

// ------------------------------------------------------------------ every tick
export function tickCreatures(): void {
    tick++;
    const dim = overworld();
    for (const p of players()) {
        if ((FLARES.get(p.id) ?? 0) > tick && tick % 2 === 0) {
            const h = p.getHeadLocation(), v = p.getViewDirection();
            try { dim.spawnParticle("minecraft:basic_flame_particle", { x: h.x + v.x * 0.6, y: h.y - 0.3, z: h.z + v.z * 0.6 }); } catch { /* */ }
            try { dim.spawnParticle("minecraft:lava_particle", { x: h.x + v.x * 0.6, y: h.y - 0.2, z: h.z + v.z * 0.6 }); } catch { /* */ }
        }
    }
    for (const e of dim.getEntities({ families: [NS] })) {
        const kind = e.typeId.replace(`${NS}:`, "");
        if (START[kind] === undefined || e.hasTag("scripted")) continue;
        const b = brain(e);
        b.t++; b.life++;
        try { think(e, b); } catch (err) { console.warn(`[bloodsea2] ${kind}: ${err}`); }
        if (!e.isValid()) { BRAINS.delete(e.id); continue; }
        const loop = LOOP[kind]?.[b.state];
        if (loop && getAnim(e) !== loop && !b.mem.acting) setAnim(e, loop);
        if (b.life % 40 === 0 && !e.hasTag("fixed") && !nearest(e, 144)) { e.remove(); BRAINS.delete(e.id); }
    }
}

function action(e: Entity, b: Brain, a: string, ticks: number): void {
    b.mem.acting = true;
    act(e, a);
    later(ticks, () => { b.mem.acting = false; });
}

function think(e: Entity, b: Brain): void {
    switch (b.kind) {
        case "drowned": return drowned(e, b);
        case "gatherer": return gatherer(e, b);
        case "tide_mother": return mother(e, b);
        case "wake": return wake(e, b);
    }
}

// ------------------------------------------------------------------ the Drowned
function drowned(e: Entity, b: Brain): void {
    const p = nearest(e, 70);
    if (!p) return;
    const d = Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z);
    const fixed = e.hasTag("fixed");
    if (b.state !== "sink" && flareNear(e.location, 12)) { go(b, "sink"); sfx(e.dimension, "drowned_scream", e.location, 2, 1.3); return; }
    switch (b.state) {
        case "rise": if (b.t > 40) go(b, "stand"); break;
        case "stand":
            if (!watchedBy(p, e, 0.6)) face(e, p.location, 4, 180);
            if (!fixed && (b.mem.cool = (b.mem.cool ?? 60) - 1) <= 0 && d < 34 && d > 8) { go(b, "call"); b.mem.cool = 200 + Math.random() * 200; }
            if (d < (fixed ? 4.5 : 6.5) && prey(p)) go(b, "turn");
            if (!fixed && b.life > 2400 && d > 40) go(b, "sink");
            break;
        case "call":
            if (b.t === 6) {
                sfx(e.dimension, "drowned_call", e.location, 2.2, rnd(0.9, 1.05));
                const others = players().filter(o => o.id !== p.id);
                const name = others.length ? others[Math.floor(Math.random() * others.length)].name : p.name;
                for (const q of players()) if (Math.hypot(q.location.x - e.location.x, q.location.z - e.location.z) < 40)
                    voice(q, name, others.length ? "...Over here! Quick! / Buraya! Çabuk!" : "...It's me. Come here. / Benim. Buraya gel.");
            }
            if (d < 6.5 && prey(p)) go(b, "turn");
            else if (b.t > 60) go(b, "stand");
            break;
        case "turn":
            if (b.t === 1) sfx(e.dimension, "drowned_turn", e.location, 2, 1);
            if (b.t === 16) {
                face(e, p.location, 360);
                go(b, "chase");
                action(e, b, "scream", 24);
                sfx(e.dimension, "drowned_scream", e.location, 3, rnd(0.9, 1.05));
                if (d < 7) scare(p);
            }
            break;
        case "chase":
            glide(e, p.location.x, p.location.z, 0.27);
            if (b.t % 9 === 0) sfx(e.dimension, "drowned_step", e.location, 1, rnd(0.8, 1));
            if (d < 1.9) { go(b, "grab"); action(e, b, "grab", 14); }
            if (b.t > 320 || d > 40 || !prey(p)) go(b, fixed ? "stand" : "sink");
            break;
        case "grab":
            face(e, p.location, 20);
            if (b.t === 7 && d < 2.8) strike(p, e, 6, 8, true);
            if (b.t > 22) go(b, fixed ? "stand" : Math.random() < 0.33 ? "sink" : "chase");
            break;
        case "watch":
            face(e, p.location, 8);
            if (watchedBy(p, e, 0.97)) b.mem.watched = (b.mem.watched ?? 0) + 1;
            if ((b.mem.watched ?? 0) > 25 || b.t > 700) go(b, "sink");
            break;
        case "sink":
            if (b.t === 1) sfx(e.dimension, "blood_splash", e.location, 1.2, 0.6);
            try { e.teleport({ x: e.location.x, y: e.location.y - 0.05, z: e.location.z }); } catch { /* */ }
            if (b.t > 40) e.remove();
            break;
    }
}

export function alertAll(p: Player): void {
    for (const e of p.dimension.getEntities({ families: [NS], location: p.location, maxDistance: 80 })) {
        const b = BRAINS.get(e.id);
        if (!b) continue;
        if (b.kind === "drowned" && ["stand", "call", "watch", "rise"].includes(b.state)) { go(b, "chase"); action(e, b, "scream", 24); }
        if (b.kind === "gatherer") { b.mem.heard = { x: p.location.x, z: p.location.z }; b.mem.heardAt = b.life; }
    }
}

function scare(p: Player): void {
    try { p.runCommand("camera @s fade time 0.05 0.25 0.3 color 20 0 0"); } catch { /* */ }
}

// ------------------------------------------------------------------ the Bone Gatherer
function gatherer(e: Entity, b: Brain): void {
    const p = nearest(e, 140);
    if (!p) return;
    const isle = ws();
    switch (b.state) {
        case "assemble":
            if (b.t === 2) sfx(e.dimension, "gatherer_assemble", e.location, 3, 0.9);
            if (b.t === 85) { go(b, "stalk"); action(e, b, "roar", 48); sfx(e.dimension, "gatherer_roar", e.location, 4, 0.8); }
            break;
        case "stalk": {
            const fresh = b.life - (b.mem.heardAt ?? -9999) < 100;
            let goal = fresh ? b.mem.heard : b.mem.roam;
            if (!goal || (!fresh && Math.hypot(goal.x - e.location.x, goal.z - e.location.z) < 2)) {
                const a = Math.random() * Math.PI * 2, r = Math.random() * 45;
                const c = b.mem.home ?? { x: e.location.x, z: e.location.z };
                b.mem.home = c;
                goal = b.mem.roam = { x: c.x + Math.cos(a) * r, z: c.z + Math.sin(a) * r };
            }
            glide(e, goal.x, goal.z, fresh ? 0.17 : 0.05);
            if (b.t % (fresh ? 14 : 30) === 0) sfx(e.dimension, "gatherer_step", e.location, 1.6, rnd(0.8, 1));
            const pd = Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z);
            const v = p.getVelocity();
            const still = p.isSneaking || Math.hypot(v.x, v.z) < 0.02;
            if (pd < 4.4 && !still && b.t > 10) { go(b, "swipe"); action(e, b, "swipe", 32); sfx(e.dimension, "gatherer_swipe", e.location, 2, 0.8); }
            break;
        }
        case "swipe":
            face(e, p.location, 10);
            if (b.t === 13 && Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) < 6) strike(p, e, 9, 8);
            if (b.t > 34) go(b, "stalk");
            break;
    }
    void isle;
}

/** a crack of bone underfoot: every Gatherer within r hears where */
export function noise(p: Player, r: number): void {
    for (const e of p.dimension.getEntities({ type: `${NS}:gatherer`, location: p.location, maxDistance: r })) {
        const b = brain(e);
        b.mem.heard = { x: p.location.x, z: p.location.z };
        b.mem.heardAt = b.life;
    }
}

// ------------------------------------------------------------------ the Tide Mother
interface Hunt { t: number; cool: number; hair: Vector3[]; mother?: Entity; }
const HUNTS = new Map<string, Hunt>();

function mother(e: Entity, b: Brain): void {
    const p = (b.mem.prey && world.getEntity(b.mem.prey) as Player) || nearest(e, 60);
    try { e.teleport({ x: e.location.x, y: SEA_Y + 0.2, z: e.location.z }); } catch { /* */ }
    if (!p) { if (b.state !== "sink") go(b, "sink"); }
    if (b.state !== "sink" && flareNear(e.location, 18)) { driveOff(e); return; }
    switch (b.state) {
        case "rise":
            if (p) face(e, p.location, 2);
            if (b.t === 2) sfx(e.dimension, "tide_rise", e.location, 5, 0.85);
            if (b.t > 50) go(b, "loom");
            break;
        case "loom": {
            if (!p) return;
            face(e, p.location, 3);
            if (!onBlood(p)) { driveOff(e); return; }
            const d = Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z);
            if (d > 4) glide(e, p.location.x, p.location.z, 0.09, SEA_Y + 0.2, 3);
            if (b.t === 10) sfx(e.dimension, "tide_breath", e.location, 3, 0.9);
            if (d < 7 && b.t > 20) { go(b, "reach"); action(e, b, "reach", 30); sfx(e.dimension, "tide_scream", e.location, 5, 1); }
            if (b.t > 260) go(b, "sink");
            break;
        }
        case "reach":
            if (!p) return;
            face(e, p.location, 10);
            if (b.t === 12 && Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) < 8.5 && onBlood(p)) { strike(p, e, 9, 20, true); scare(p); }
            if (b.t > 30) go(b, "sink");
            break;
        case "sink":
            try { e.teleport({ x: e.location.x, y: e.location.y - 0.08, z: e.location.z }); } catch { /* */ }
            if (b.t > 70) e.remove();
            break;
    }
}

function driveOff(e: Entity): void {
    const b = brain(e);
    if (b.state === "sink") return;
    act(e, "scream");
    sfx(e.dimension, "tide_scream", e.location, 5, 0.9);
    go(b, "sink");
}

function endHunt(p: Player, said = false): void {
    const h = HUNTS.get(p.id);
    if (!h || (h.t === 0 && !h.hair.length)) return;
    if (h.mother?.isValid()) driveOff(h.mother);
    if (said && h.t >= 3) say(p, "t.land");
    h.mother = undefined;
    h.t = 0;
    h.cool = 25;
}

function tide(p: Player): void {
    const h = HUNTS.get(p.id) ?? { t: 0, cool: 0, hair: [] };
    HUNTS.set(p.id, h);
    const dim = overworld();
    if (h.cool > 0) {
        h.cool--;
        for (let k = 0; k < 24 && h.hair.length; k++) { const q = h.hair.pop()!; cmd(dim, `setblock ${q.x} ${q.y} ${q.z} air replace ${NS}:hair_mat`); }
        return;
    }
    if (!onBlood(p)) { if (h.t > 0) endHunt(p, true); return; }
    h.t++;
    if (h.t === 3) { card(p, "reef"); say(p, "t.hair"); }
    const v = p.getViewDirection();
    const bl = Math.hypot(v.x, v.z) || 1;
    const back = { x: -v.x / bl, z: -v.z / bl };
    if (h.t >= 3 && h.t < 11) {
        const reach = 14 - (h.t - 3) * 1.5;
        for (let k = 0; k < 18; k++) {
            const a = Math.atan2(back.z, back.x) + (Math.random() - 0.5) * (1.2 + h.t * 0.25);
            const r = reach + Math.random() * 6;
            const q = { x: Math.floor(p.location.x + Math.cos(a) * r), y: SEA_Y + 1, z: Math.floor(p.location.z + Math.sin(a) * r) };
            if (blockAt({ x: q.x, y: SEA_Y, z: q.z }) === `${NS}:blood` && blockAt(q) === "minecraft:air") {
                cmd(dim, `setblock ${q.x} ${q.y} ${q.z} ${NS}:hair_mat`);
                h.hair.push(q);
            }
        }
        sfx(dim, "hair_spread", { x: p.location.x + back.x * reach, y: SEA_Y + 1, z: p.location.z + back.z * reach }, 1.5, 0.8 + h.t * 0.04);
    }
    if (h.t === 10 && !h.mother?.isValid()) {
        try {
            const m = dim.spawnEntity(`${NS}:tide_mother`, { x: p.location.x + back.x * 9, y: SEA_Y + 0.2, z: p.location.z + back.z * 9 });
            brain(m).mem.prey = p.id;
            h.mother = m;
        } catch { /* */ }
    }
    if (h.t > 30) endHunt(p);
}

// ------------------------------------------------------------------ the Wake (the first game's), on the open blood at night
function wake(e: Entity, b: Brain): void {
    const p = nearest(e, 110);
    if (!p) return;
    const v = p.getViewDirection();
    const vl = Math.hypot(v.x, v.z) || 1;
    const behind = { x: p.location.x - v.x / vl * 10, z: p.location.z - v.z / vl * 10 };
    switch (b.state) {
        case "follow": {
            const d = glide(e, behind.x, behind.z, 0.2, SEA_Y - 0.3, 4);
            if (b.t % 30 === 0) sfx(e.dimension, "wake_swim", e.location, 1.2, rnd(0.8, 1));
            if (d < 3 && b.t > 200 && Math.random() < 0.02) { go(b, "lunge"); action(e, b, "lunge", 40); sfx(e.dimension, "wake_lunge", e.location, 3, 0.9); }
            if (b.t > 1600) go(b, "dive");
            break;
        }
        case "lunge":
            face(e, p.location, 12);
            if (b.t === 16 && Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) < 7) strike(p, e, 7, 10);
            if (b.t > 40) go(b, "dive");
            break;
        case "dive":
            try { e.teleport({ x: e.location.x, y: e.location.y - 0.06, z: e.location.z }); } catch { /* */ }
            if (b.t > 50) e.remove();
            break;
    }
}

// ------------------------------------------------------------------ the Watcher
let eyeT = 0, eyeNext = 25, eyeOpen = 0, eyeAnim = 0;
const MARKED = new Map<string, number>();

function sunDir(): Vector3 {
    const t = world.getTimeOfDay() % 24000;
    const a = ((t - 6000) / 24000) * Math.PI * 2;
    return { x: -Math.sin(a), y: Math.cos(a), z: 0 };
}

/** every tick: draw the eye over the sun for whoever is on Eye Isle while it is open */
export function tickEye(): void {
    if (eyeAnim <= 0 || tick % 2) return;
    eyeAnim--;
    const open = clamp(Math.min((240 - eyeAnim * 2) / 40, eyeAnim * 2 / 30), 0, 1);
    for (const p of players()) {
        if (regionAt(p.location) !== "eye") continue;
        const d = sunDir();
        const dir = d.y > -0.05 ? d : { x: -d.x, y: -d.y, z: 0 };
        const e = p.getHeadLocation();
        const vars = new MolangVariableMap();
        vars.setFloat("variable.open", open);
        vars.setFloat("variable.size", 7.2);
        try { p.dimension.spawnParticle(`${NS}:watcher`, { x: e.x + dir.x * 28, y: e.y + dir.y * 28, z: e.z + dir.z * 28 }, vars); } catch { /* */ }
    }
}

/** once a second, for the world */
export function watcherSecond(): void {
    const on = players().filter(p => regionAt(p.location) === "eye" && p.getGameMode() !== "creative");
    if (!on.length || ws().lit.eye) { eyeT = 0; if (!ws().lit.eye) eyeNext = 25; return; }
    const dim = overworld();
    if (eyeOpen > 0) {
        eyeOpen--;
        for (const p of on) {
            if (MARKED.has(p.id)) continue;
            let sky = true;
            try { const h = p.getHeadLocation(); sky = !dim.getBlockFromRay(h, { x: 0, y: 1, z: 0 }, { maxDistance: 40 }); } catch { /* */ }
            if (sky) mark(p);
        }
        return;
    }
    if (++eyeT < eyeNext) return;
    eyeT = 0;
    eyeNext = 50 + Math.floor(Math.random() * 40);
    for (const p of on) {
        sfx(dim, "horn", { x: p.location.x, y: p.location.y + 30, z: p.location.z }, 6, 0.6);
        try { p.onScreenDisplay.setTitle({ rawtext: [{ text: "§4" }, { translate: "hud.bs2.eyewarn" }] }, { fadeInDuration: 2, stayDuration: 70, fadeOutDuration: 10, subtitle: " " }); } catch { /* */ }
        card(p, "eye");
    }
    later(80, () => {
        eyeOpen = 12;
        eyeAnim = 120;
        for (const p of players()) if (regionAt(p.location) === "eye") sfx(dim, "watcher_stare", { x: p.location.x, y: p.location.y + 20, z: p.location.z }, 3, 0.7);
    });
}

function mark(p: Player): void {
    MARKED.set(p.id, 60);
    try { p.addEffect("glowing" as any, 1200, { showParticles: false }); } catch { /* */ }
    addBlood(p, 10);
    scare(p);
    later(20, () => say(p, "t.marked"));
    for (let k = 0; k < 3; k++) later(40 + k * 30, () => { const d = drownedNear(p, 14, 22); if (d) { brain(d).state = "chase"; brain(d).t = 0; } });
}

export function marked(p: Player): boolean { return MARKED.has(p.id); }

// ------------------------------------------------------------------ who comes, once a second for each player
export function spawnDrowned(x: number, y: number, z: number, yaw: number, fixed: boolean): Entity | undefined {
    try {
        const e = overworld().spawnEntity(`${NS}:drowned`, { x, y, z });
        e.setRotation({ x: 0, y: yaw });
        if (fixed) { e.addTag("fixed"); brain(e).state = "stand"; }
        return e;
    } catch { return undefined; }
}

function drownedNear(p: Player, rmin: number, rmax: number): Entity | undefined {
    const v = p.getViewDirection();
    for (let k = 0; k < 16; k++) {
        const a = Math.atan2(-v.z, -v.x) + (Math.random() - 0.5) * 3;
        const r = rmin + Math.random() * (rmax - rmin);
        const x = p.location.x + Math.cos(a) * r, z = p.location.z + Math.sin(a) * r;
        const y = groundY(x, p.location.y + 4, z);
        if (y <= SURFACE + 0.5) continue;
        return spawnDrowned(x, y, z, Math.random() * 360, false);
    }
    return undefined;
}

export function watchers(p: Player): void {
    const v = p.getViewDirection();
    const n = 3 + Math.floor(Math.random() * 3);
    for (let k = 0; k < n; k++) {
        const a = Math.atan2(v.z, v.x) + (k - n / 2) * 0.12;
        for (let r = 50; r > 24; r -= 3) {
            const x = p.location.x + Math.cos(a) * r, z = p.location.z + Math.sin(a) * r;
            const y = groundY(x, SEA_Y + 20, z);
            if (y <= SURFACE + 0.5) continue;
            const d = spawnDrowned(x, y, z, 0, false);
            if (d) { brain(d).state = "watch"; brain(d).t = 0; }
            break;
        }
    }
}

function count(p: Player, type: string, r: number): number {
    return p.dimension.getEntities({ type: `${NS}:${type}`, location: p.location, maxDistance: r }).length;
}

export function direct(p: Player): void {
    if (!running() || p.getGameMode() === "creative" || p.getGameMode() === "spectator") return;
    const st = ws().stage;
    if (st === "ending" || st === "rising" || st === "stomach") return;
    const reg = regionAt(p.location);
    const day = isDay();
    const m = MARKED.get(p.id);
    if (m !== undefined) { if (m <= 1) MARKED.delete(p.id); else { MARKED.set(p.id, m - 1); if (m % 5 === 0) alertAll(p); } }
    switch (reg) {
        case "wreck":
            if (!day && count(p, "drowned", 50) < (st === "wake" ? 2 : 3) && Math.random() < 1 / 8) drownedNear(p, 18, 30);
            break;
        case "bone": {
            if (st !== "wake" && count(p, "gatherer", 140) === 0) {
                const v = p.getViewDirection();
                const x = p.location.x + v.x * 34, z = p.location.z + v.z * 34;
                try { overworld().spawnEntity(`${NS}:gatherer`, { x, y: groundY(x, SEA_Y + 20, z), z }); } catch { /* */ }
            }
            // the ground is bone: walking on it cracks it
            if (!p.isSneaking && !p.getComponent("minecraft:riding")) {
                const v = p.getVelocity();
                if (Math.hypot(v.x, v.z) > 0.04) {
                    const under = blockAt({ x: p.location.x, y: p.location.y - 0.5, z: p.location.z });
                    if (under === "minecraft:bone_block" || under.includes("skull") || under.includes("ribs")) {
                        sfx(p.dimension, "bone_crack", p.location, p.isSprinting ? 1.6 : 1, rnd(0.8, 1.2));
                        noise(p, p.isSprinting ? 70 : 45);
                        card(p, "bone");
                    }
                }
            }
            if (!day && count(p, "drowned", 50) < 1 && Math.random() < 1 / 30) drownedNear(p, 20, 30);
            break;
        }
        case "reef": tide(p); break;
        case "eye":
            if (!day && count(p, "drowned", 50) < 2 && Math.random() < 1 / 20) drownedNear(p, 18, 30);
            break;
        default:
            if (!day && onBlood(p) && count(p, "wake", 110) === 0 && Math.random() < 1 / 30) {
                const v = p.getViewDirection();
                try { overworld().spawnEntity(`${NS}:wake`, { x: p.location.x - v.x * 34, y: SEA_Y - 0.3, z: p.location.z - v.z * 34 }); } catch { /* */ }
            }
    }
    if (reg !== "reef") endHunt(p);
}
