import { Dimension, MolangVariableMap, Vector3, world } from "@minecraft/server";
import { add, v3 } from "./util";

/** particles, sounds and camera shake; every call is guarded so a missing effect never breaks a battle */
export function particle(dim: Dimension, id: string, at: Vector3, vars?: { color?: [number, number, number]; dir?: Vector3; size?: number }) {
    try {
        let m: MolangVariableMap | undefined;
        if (vars) {
            m = new MolangVariableMap();
            if (vars.color) m.setColorRGB("variable.color", { red: vars.color[0], green: vars.color[1], blue: vars.color[2] });
            if (vars.dir) m.setVector3("variable.dir", vars.dir);
            if (vars.size !== undefined) m.setFloat("variable.size", vars.size);
        }
        dim.spawnParticle(id, at, m);
    } catch { /* unloaded chunk */ }
}

export function sound(dim: Dimension, id: string, at: Vector3, volume = 1, pitch = 1) {
    try { dim.playSound(id, at, { volume, pitch }); } catch { /* ignore */ }
}

/** shake the camera of players near a point (Bedrock /camerashake) */
export function shake(dim: Dimension, at: Vector3, strength: number, seconds: number, range = 20) {
    const s = Math.min(4, Math.max(0.05, strength)).toFixed(2);
    for (const p of dim.getPlayers({ location: at, maxDistance: range })) {
        try { p.runCommandAsync(`camerashake add @s ${s} ${seconds.toFixed(2)} positional`); } catch { /* ignore */ }
    }
}

export function ringOf(dim: Dimension, id: string, c: Vector3, r: number, n: number, y = 0.1, vars?: Parameters<typeof particle>[3]) {
    for (let i = 0; i < n; i++) {
        const a = (i / n) * Math.PI * 2;
        particle(dim, id, add(c, v3(Math.cos(a) * r, y, Math.sin(a) * r)), vars);
    }
}

export const COLORS: Record<string, [number, number, number]> = {
    libra: [0.55, 1.0, 0.45], ldrago: [1.0, 0.15, 0.28], leone: [0.3, 1.0, 0.45], eagle: [0.7, 0.4, 1.0], pegasus: [0.4, 0.75, 1.0],
    tempo: [0.6, 0.8, 1.0], variares: [1.0, 0.2, 0.1], beffal: [1.0, 0.35, 0.75],
};
export const colorOf = (base: string): [number, number, number] => COLORS[base] ?? [0.9, 0.9, 0.9];

export function broadcastSound(id: string, at: Vector3, dimId = "overworld", vol = 1, pitch = 1) {
    sound(world.getDimension(dimId), id, at, vol, pitch);
}
