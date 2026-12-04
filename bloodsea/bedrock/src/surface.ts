// The surface of the blood, as in the Java game: a swell that moves. One sheet of rippling blood follows each player
// (snapped to its own grid, so the waves stay put in the world while the sheet moves with you); the blood blocks
// under it are what you stand and float on.
import { world, Player, Entity } from "@minecraft/server";
import { SURFACE, active } from "./util";
import { raftOf } from "./sea";

const SHEETS = new Map<string, Entity>();
const CELL = 3;   // the sheet snaps to the tile size, so its tiles land where tiles were

export function tickSurface(): void {
    const dim = world.getDimension("overworld");
    for (const p of world.getAllPlayers()) {
        let e = SHEETS.get(p.id);
        const near = p.location.y > SURFACE - 30 && p.location.y < SURFACE + 90 && active(p);
        if (!near) { if (e?.isValid()) e.remove(); SHEETS.delete(p.id); continue; }
        const x = Math.floor(p.location.x / CELL) * CELL, z = Math.floor(p.location.z / CELL) * CELL;
        if (!e || !e.isValid()) {
            for (const old of dim.getEntities({ type: "bloodsea:surface", location: p.location, maxDistance: 8 })) old.remove();
            try { e = dim.spawnEntity("bloodsea:surface", { x, y: SURFACE, z }); SHEETS.set(p.id, e); } catch { continue; }
        }
        if (Math.abs(e.location.x - x) > 0.01 || Math.abs(e.location.z - z) > 0.01) {
            try { e.teleport({ x, y: SURFACE, z }); } catch { /* */ }
        }
        // the blood lies flat around the raft
        const r = raftOf(p);
        const rx = r ? r.location.x - x : 1000, rz = r ? r.location.z - z : 1000;
        try {
            if (Math.abs(((e.getProperty("bloodsea:rx") as number) ?? 0) - rx) > 0.05) e.setProperty("bloodsea:rx", Math.max(-1000, Math.min(1000, rx)));
            if (Math.abs(((e.getProperty("bloodsea:rz") as number) ?? 0) - rz) > 0.05) e.setProperty("bloodsea:rz", Math.max(-1000, Math.min(1000, rz)));
        } catch { /* */ }
    }
    for (const [id, e] of SHEETS) if (!world.getAllPlayers().some(p => p.id === id)) { if (e.isValid()) e.remove(); SHEETS.delete(id); }
}

/** sheets left behind by a closed game */
export function sweepSheets(): void {
    const dim = world.getDimension("overworld");
    const mine = new Set([...SHEETS.values()].map(e => e.id));
    for (const e of dim.getEntities({ type: "bloodsea:surface" })) if (!mine.has(e.id)) e.remove();
}
