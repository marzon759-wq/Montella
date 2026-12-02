// Shared pieces: where the sea is (its origin in this world), the clock, the world's story and each player's own
// numbers, animations, sounds, commands.
import { world, system, Player, Entity, Vector3, Dimension, RawMessage } from "@minecraft/server";
import { ANIMS } from "./anims.gen";
import { SEA_Y } from "./places.gen";

export const NS = "bloodsea2";
export { SEA_Y };
/** where things resting on the blood stand (its collision is 10/16 of a block) */
export const SURFACE = SEA_Y + 10 / 16;

export function overworld(): Dimension { return world.getDimension("overworld"); }

export function v3(x: number, y: number, z: number): Vector3 { return { x, y, z }; }
export function flatDist(a: Vector3, b: Vector3): number { return Math.hypot(a.x - b.x, a.z - b.z); }
export function dist(a: Vector3, b: Vector3): number { return Math.hypot(a.x - b.x, a.y - b.y, a.z - b.z); }
export function clamp(x: number, a: number, b: number): number { return x < a ? a : x > b ? b : x; }
export function wrapDeg(a: number): number { a = a % 360; if (a >= 180) a -= 360; if (a < -180) a += 360; return a; }
export function rnd(a: number, b: number): number { return a + Math.random() * (b - a); }
export function facing(yaw: number): Vector3 { const a = yaw * Math.PI / 180; return { x: -Math.sin(a), y: 0, z: Math.cos(a) }; }
export function yawTo(a: Vector3, b: Vector3): number { return Math.atan2(b.z - a.z, b.x - a.x) * 180 / Math.PI - 90; }

// ------------------------------------------------------------------ the clock
let clock = 0;
const LATER: { at: number; fn: () => void }[] = [];

export function later(ticks: number, fn: () => void): void { LATER.push({ at: clock + Math.max(1, ticks), fn }); }

export function tickClock(): void {
    clock++;
    for (let i = LATER.length - 1; i >= 0; i--) {
        if (LATER[i].at <= clock) {
            const f = LATER[i].fn;
            LATER.splice(i, 1);
            try { f(); } catch (e) { console.warn("[bloodsea2] later: " + e); }
        }
    }
}

export function now(): number { return clock; }

// ------------------------------------------------------------------ the world's story (shared by everyone)
export interface WorldState {
    stage: string;                       // "" (not begun), wake, lights, deep, rising, stomach, ending, done
    ox: number; oz: number;              // the sea's origin: Java's (0, 0) is here
    flags: Record<string, boolean>;
    oil: Record<string, number>;
    taken: Record<string, boolean>;
    lit: Record<string, boolean>;
    placed: Record<string, boolean>;     // the island tiles already laid down
    obj: string; objArg: string;
    elias: number;
    ending?: string;
}

let WS: WorldState | undefined;

export function ws(): WorldState {
    if (!WS) {
        const raw = world.getDynamicProperty(`${NS}:world`);
        WS = typeof raw === "string" ? JSON.parse(raw) as WorldState
            : { stage: "", ox: 0, oz: 0, flags: {}, oil: {}, taken: {}, lit: {}, placed: {}, obj: "", objArg: "", elias: 0 };
    }
    return WS!;
}

export function saveWs(): void { if (WS) world.setDynamicProperty(`${NS}:world`, JSON.stringify(WS)); }

export function running(): boolean { const s = ws().stage; return s !== "" && s !== "done"; }

export function once(flag: string): boolean {
    const w = ws();
    if (w.flags[flag]) return false;
    w.flags[flag] = true;
    saveWs();
    return true;
}

export function flag(f: string): boolean { return !!ws().flags[f]; }

/** a place given relative to the sea's origin (the generated tables) -> this world */
export function at(p: { x: number; y: number; z: number }): Vector3 { const w = ws(); return { x: p.x + w.ox, y: p.y, z: p.z + w.oz }; }
/** a point in this world -> relative to the sea's origin */
export function rel(p: Vector3): Vector3 { const w = ws(); return { x: p.x - w.ox, y: p.y, z: p.z - w.oz }; }

// ------------------------------------------------------------------ each player's own numbers
export interface PState { blood: number; cards: Record<string, boolean>; app?: boolean; welcomed?: boolean; drank?: number; endings?: Record<string, boolean>; }
const PCACHE = new Map<string, PState>();

export function ps(p: Player): PState {
    let s = PCACHE.get(p.id);
    if (!s) {
        const raw = p.getDynamicProperty(`${NS}:p`);
        s = typeof raw === "string" ? JSON.parse(raw) as PState : { blood: 0, cards: {} };
        PCACHE.set(p.id, s);
    }
    return s!;
}

export function savePs(p: Player): void { const s = PCACHE.get(p.id); if (s) p.setDynamicProperty(`${NS}:p`, JSON.stringify(s)); }

export function players(): Player[] { return world.getAllPlayers(); }

// ------------------------------------------------------------------ entities, animations
export function kindOf(e: Entity): string { return e.typeId.replace(`${NS}:`, ""); }

export function animIndex(kind: string, anim: string): number {
    const list = ANIMS[kind];
    if (!list) return 0;
    const i = list.findIndex(a => a[0] === anim);
    return i < 0 ? 0 : i;
}

export function animLength(kind: string, anim: string): number {
    const a = ANIMS[kind]?.find(x => x[0] === anim);
    return a ? a[1] : 20;
}

export function setAnim(e: Entity | undefined, anim: string): void {
    if (!e || !e.isValid()) return;
    try { e.setProperty(`${NS}:anim`, animIndex(kindOf(e), anim)); } catch { /* not ours */ }
}

export function getAnim(e: Entity): string {
    try { return ANIMS[kindOf(e)]?.[e.getProperty(`${NS}:anim`) as number]?.[0] ?? ""; } catch { return ""; }
}

/** a one-shot animation, then back to what it was doing */
export function act(e: Entity | undefined, action: string, back?: string): void {
    if (!e || !e.isValid()) return;
    const was = back ?? getAnim(e);
    setAnim(e, action);
    later(animLength(kindOf(e), action), () => { if (e.isValid() && getAnim(e) === action) setAnim(e, was); });
}

export function sfx(dim: Dimension, sound: string, p: Vector3, volume = 1, pitch = 1): void {
    try { dim.playSound(`${NS}.${sound}`, p, { volume, pitch }); } catch { /* unloaded */ }
}

export function playTo(p: Player, sound: string, volume = 1, pitch = 1): void {
    try { p.playSound(`${NS}.${sound}`, { volume, pitch }); } catch { /* gone */ }
}

export function cmd(target: Player | Dimension, c: string): boolean {
    try { (target as any).runCommand(c); return true; } catch { return false; }
}

export function particle(dim: Dimension, id: string, p: Vector3): void {
    try { dim.spawnParticle(id, p); } catch { /* unloaded */ }
}

export function tr(key: string, ...with_: string[]): RawMessage {
    return with_.length ? { translate: key, with: with_ } : { translate: key };
}

export function isDay(): boolean { const t = world.getTimeOfDay() % 24000; return t < 12600 || t > 23400; }

export function blockAt(p: Vector3): string {
    try { return overworld().getBlock({ x: Math.floor(p.x), y: Math.floor(p.y), z: Math.floor(p.z) })?.typeId ?? ""; } catch { return ""; }
}

export function same(a: Vector3, b: Vector3): boolean {
    return Math.floor(a.x) === Math.floor(b.x) && Math.floor(a.y) === Math.floor(b.y) && Math.floor(a.z) === Math.floor(b.z);
}

export { system };
