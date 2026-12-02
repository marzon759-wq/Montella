// The sea and the islands. The blood is one layer of blocks high over the world, laid round wherever the players go;
// the islands, the Margaret, the lighthouses and the stomach are the Java world's own blocks, brought over as
// structures and set down tile by tile (each tile's chunks held loaded while it goes down).
import { Player, Vector3 } from "@minecraft/server";
import { PLACES, TILES, STOMACH_TILES } from "./places.gen";
import { NS, SEA_Y, overworld, ws, saveWs, at, rel, cmd, players, blockAt, running } from "./util";

export type Isle = "wreck" | "bone" | "reef" | "eye";
export const ISLES: Isle[] = ["wreck", "bone", "reef", "eye"];

/** which island (or the open sea, or the Deep) a point in the world is on */
export function regionAt(p: Vector3): Isle | "deep" | "open" {
    const r = rel(p);
    for (const k of ISLES) {
        const i = PLACES.isles[k];
        const reach = k === "reef" ? 140 : i.r + 70;
        if (Math.hypot(r.x - i.x, r.z - i.z) < reach) return k;
    }
    if (Math.hypot(r.x - PLACES.deep.x, r.z - PLACES.deep.z) < 130) return "deep";
    return "open";
}

/** standing on the blood, or in it, or on a raft on it */
export function onBlood(p: Player): boolean {
    if ((p.getComponent("minecraft:riding") as any)?.entityRidingOn?.typeId === `${NS}:raft`) return true;
    const l = p.location;
    const below = blockAt({ x: l.x, y: l.y - 0.2, z: l.z });
    const inside = blockAt(l);
    return below === `${NS}:blood` || inside === `${NS}:blood`;
}

// ------------------------------------------------------------------ the blood, laid round the players
const DONE = new Set<string>();

export function keepSea(): void {
    if (!running()) return;
    const dim = overworld();
    let n = 0;
    for (const p of players()) {
        if (p.dimension.id !== "minecraft:overworld" || p.location.y < SEA_Y - 120) continue;
        const cx = Math.floor(p.location.x / 16), cz = Math.floor(p.location.z / 16);
        for (let r = 0; r <= 5 && n < 8; r++)
            for (let dx = -r; dx <= r && n < 8; dx++)
                for (let dz = -r; dz <= r && n < 8; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) !== r) continue;
                    const k = `${cx + dx},${cz + dz}`;
                    if (DONE.has(k)) continue;
                    const x0 = (cx + dx) * 16, z0 = (cz + dz) * 16;
                    let probe;
                    try { probe = dim.getBlock({ x: x0 + 8, y: SEA_Y, z: z0 + 8 }); } catch { probe = undefined; }
                    if (!probe) continue;
                    if (cmd(dim, `fill ${x0} ${SEA_Y} ${z0} ${x0 + 15} ${SEA_Y} ${z0 + 15} ${NS}:blood replace air`) || probe.typeId !== "minecraft:air") DONE.add(k);
                    n++;
                }
    }
}

// ------------------------------------------------------------------ the islands, tile by tile
interface Job { id: string; x: number; y: number; z: number; w: number; d: number; t: number; key: string; }
let job: Job | undefined;
const QUEUE: { id: string; x: number; y: number; z: number; w: number; d: number; h: number }[] = [];
let queued = false;

/** queue every tile not yet down, nearest the players first (the stomach's only when asked) */
export function queueIslands(): void {
    if (queued) return;
    queued = true;
    const w = ws();
    const ps = players();
    const near = (t: { x: number; z: number; w: number; d: number }) => {
        let best = 1e9;
        for (const p of ps) best = Math.min(best, Math.hypot(t.x + w.ox + t.w / 2 - p.location.x, t.z + w.oz + t.d / 2 - p.location.z));
        return best;
    };
    QUEUE.push(...TILES.filter(t => !w.placed[t.id]).sort((a, b) => near(a) - near(b)));
}

export function queueStomach(): void {
    const w = ws();
    for (const t of STOMACH_TILES) if (!w.placed[t.id]) QUEUE.unshift(t);
}

export function stomachReady(): boolean { const w = ws(); return STOMACH_TILES.every(t => w.placed[t.id]); }
export function islandsReady(isle: string): boolean { const w = ws(); return TILES.filter(t => t.id.includes(`:${isle}_`)).every(t => w.placed[t.id]); }

/** every tick: one tile at a time - hold its chunks, wait, set it down, let go */
export function tickTiles(): void {
    const dim = overworld();
    const w = ws();
    if (!job) {
        const t = QUEUE.shift();
        if (!t) return;
        if (w.placed[t.id]) return;
        const x = t.x + w.ox, z = t.z + w.oz;
        job = { id: t.id, x, y: t.y, z, w: t.w, d: t.d, t: 0, key: "bs2tile" };
        cmd(dim, `tickingarea remove ${job.key}`);
        cmd(dim, `tickingarea add ${x} ${t.y} ${z} ${x + t.w - 1} ${t.y} ${z + t.d - 1} ${job.key} true`);
        return;
    }
    job.t++;
    if (job.t < 30 || job.t % 10 !== 0) return;
    let ok = false;
    try { ok = !!dim.getBlock({ x: job.x, y: job.y, z: job.z }) && !!dim.getBlock({ x: job.x + job.w - 1, y: job.y, z: job.z + job.d - 1 }); } catch { ok = false; }
    if (ok && cmd(dim, `structure load ${job.id} ${job.x} ${job.y} ${job.z}`)) {
        w.placed[job.id] = true;
        saveWs();
        cmd(dim, `tickingarea remove ${job.key}`);
        console.warn(`[bloodsea2] placed ${job.id}`);
        job = undefined;
        return;
    }
    if (job.t > 600) {
        // could not: try it again later
        console.warn(`[bloodsea2] could not place ${job.id} yet`);
        QUEUE.push(TILES.find(t => t.id === job!.id) ?? STOMACH_TILES.find(t => t.id === job!.id)!);
        cmd(dim, `tickingarea remove ${job.key}`);
        job = undefined;
    }
}

export function tilesLeft(): number { return QUEUE.length + (job ? 1 : 0); }

/** a point on the ground of an island (its middle, or near a place), for putting people */
export function groundNear(p: Vector3): Vector3 {
    const dim = overworld();
    for (let y = SEA_Y + 70; y > SEA_Y - 6; y--) {
        try {
            const b = dim.getBlock({ x: Math.floor(p.x), y, z: Math.floor(p.z) });
            if (b && !b.isAir && b.typeId !== `${NS}:hair` && !b.typeId.includes("vines")) return { x: Math.floor(p.x) + 0.5, y: y + 1, z: Math.floor(p.z) + 0.5 };
        } catch { /* */ }
    }
    return { x: p.x, y: SEA_Y + 1, z: p.z };
}

export { at };
