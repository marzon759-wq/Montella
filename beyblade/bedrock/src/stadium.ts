import { Dimension, Vector3, world } from "@minecraft/server";
import { sound, particle } from "./fx";
import { v3 } from "./util";

/**
 * The stadium: a bowl of smooth stone with a quartz rim, built where the item is used. Beys launched inside it get
 * the slope pull to the centre and can be rung out over the wall, like the Java stadium block.
 */
export interface Stadium { x: number; y: number; z: number; r: number; dim: string }

const KEY = "beyblade:stadiums";
let cache: Stadium[] | undefined;

export function stadiums(): Stadium[] {
    if (cache) return cache;
    try { cache = JSON.parse((world.getDynamicProperty(KEY) as string) ?? "[]"); } catch { cache = []; }
    return cache!;
}

function save() {
    try { world.setDynamicProperty(KEY, JSON.stringify(stadiums().slice(-32))); } catch { /* ignore */ }
}

export function stadiumAt(dim: string, p: Vector3): Stadium | undefined {
    for (const s of stadiums()) {
        if (s.dim !== dim) continue;
        const dx = p.x - s.x, dz = p.z - s.z;
        if (dx * dx + dz * dz <= (s.r + 0.5) ** 2 && p.y > s.y - 2 && p.y < s.y + 5) return s;
    }
    return undefined;
}

/** builds the bowl with its floor at y (the block above the clicked one) */
export function buildStadium(dim: Dimension, c: Vector3, r = 9): Stadium {
    const cx = Math.floor(c.x), cy = Math.floor(c.y), cz = Math.floor(c.z);
    const set = (x: number, y: number, z: number, id: string) => { try { dim.getBlock(v3(x, y, z))?.setType(id); } catch { /* unloaded */ } };
    for (let dx = -r - 1; dx <= r + 1; dx++) {
        for (let dz = -r - 1; dz <= r + 1; dz++) {
            const d = Math.sqrt(dx * dx + dz * dz);
            if (d > r + 1.5) continue;
            const x = cx + dx, z = cz + dz;
            // the bowl rises one block every few blocks toward the rim
            const h = d < r * 0.45 ? 0 : d < r * 0.75 ? 1 : d < r + 0.5 ? 2 : 3;
            set(x, cy - 1, z, "minecraft:smooth_stone");
            for (let y = 0; y < h; y++) set(x, cy + y, z, d > r + 0.5 ? "minecraft:quartz_block" : y === h - 1 ? "minecraft:smooth_stone_slab" : "minecraft:smooth_stone");
            for (let y = h; y < 6; y++) set(x, cy + y, z, "minecraft:air");
        }
    }
    set(cx, cy - 1, cz, "minecraft:glowstone");
    const s: Stadium = { x: cx + 0.5, y: cy, z: cz + 0.5, r, dim: dim.id };
    const list = stadiums().filter(o => o.dim !== s.dim || Math.hypot(o.x - s.x, o.z - s.z) > r);
    list.push(s);
    cache = list;
    save();
    sound(dim, "beyblade.land", c, 1.5, 0.8);
    particle(dim, "beyblade:ring", v3(s.x, cy + 0.2, s.z), { color: [0.9, 0.95, 1], size: r * 2 });
    return s;
}
