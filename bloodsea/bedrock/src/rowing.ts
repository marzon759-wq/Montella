// The oar button: hold it (or tap it, for one stroke) and the raft goes the way you are looking. You sit at the oar
// by yourself if you are near the raft and not already sitting. The raft is pushed (not moved by teleports), so it
// glides smoothly on every screen.
import { world, Player, Entity } from "@minecraft/server";
import { raftOf } from "./sea";
import { setAnim, sfx, wrapDeg, clamp } from "./util";
import { inCut } from "./session";

const HOLD = new Set<string>();
const STROKE = new Map<string, number>();
const SPEED = 0.2;   // blocks a tick at full stroke

export function startRow(p: Player): void { HOLD.add(p.id); }
export function stopRow(p: Player): void { HOLD.delete(p.id); }
/** one tap: one stroke (about a second and a half) */
export function stroke(p: Player): void { STROKE.set(p.id, 30); }
export function rowing(p: Player): boolean { return HOLD.has(p.id) || (STROKE.get(p.id) ?? 0) > 0; }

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
            if (Math.hypot(r.location.x - p.location.x, r.location.z - p.location.z) < 5) {
                try { (r.getComponent("minecraft:rideable") as any)?.addRider(p); } catch { /* */ }
            }
            continue;
        }
        // the raft turns toward where you look, a little each tick, and is pushed forward
        const want = p.getRotation().y;
        const y0 = r.getRotation().y;
        const yaw = y0 + clamp(wrapDeg(want - y0), -2.5, 2.5);
        try { r.setRotation({ x: 0, y: yaw }); } catch { /* */ }
        const a = yaw * Math.PI / 180;
        const tx = -Math.sin(a) * SPEED, tz = Math.cos(a) * SPEED;
        try {
            const v = r.getVelocity();
            r.applyImpulse({ x: (tx - v.x) * 0.5, y: 0, z: (tz - v.z) * 0.5 });
        } catch { /* */ }
        setAnim(r, "row");
        if (tick % 24 === 0) sfx(r.dimension, "blood_splash", r.location, 0.5, 1.3);
    }
}
