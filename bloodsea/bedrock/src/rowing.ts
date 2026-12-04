// The oar button: hold it (or tap it, for one stroke) and the raft goes the way you are looking. You sit at the oar
// by yourself if you are on board and not already sitting.
import { world, Player, Entity } from "@minecraft/server";
import { raftOf } from "./sea";
import { setAnim, sfx, wrapDeg, clamp, SURFACE } from "./util";
import { inCut } from "./session";

const HOLD = new Set<string>();
const STROKE = new Map<string, number>();

export function startRow(p: Player): void { HOLD.add(p.id); }
export function stopRow(p: Player): void { HOLD.delete(p.id); }
/** one tap: one stroke (about a second and a half) */
export function stroke(p: Player): void { STROKE.set(p.id, 30); }

let tick = 0;

export function tickRowing(): void {
    tick++;
    for (const p of world.getAllPlayers()) {
        const left = STROKE.get(p.id) ?? 0;
        if (left > 0) STROKE.set(p.id, left - 1);
        if (!HOLD.has(p.id) && left <= 0) continue;
        if (inCut(p)) continue;
        const r = raftOf(p);
        if (!r) continue;
        const riding = (p.getComponent("minecraft:riding") as any)?.entityRidingOn as Entity | undefined;
        if (!riding) {
            if (Math.hypot(r.location.x - p.location.x, r.location.z - p.location.z) < 4) {
                try { (r.getComponent("minecraft:rideable") as any)?.addRider(p); } catch { /* */ }
            }
            continue;
        }
        // the raft turns toward where you look, and goes
        const want = p.getRotation().y;
        const y0 = r.getRotation().y;
        const yaw = y0 + clamp(wrapDeg(want - y0), -2.5, 2.5);
        const a = yaw * Math.PI / 180;
        const sp = 0.22;
        try { r.teleport({ x: r.location.x - Math.sin(a) * sp, y: SURFACE, z: r.location.z + Math.cos(a) * sp }, { rotation: { x: 0, y: yaw } }); } catch { /* */ }
        setAnim(r, "row");
        if (tick % 24 === 0) sfx(r.dimension, "blood_splash", r.location, 0.5, 1.3);
    }
}
