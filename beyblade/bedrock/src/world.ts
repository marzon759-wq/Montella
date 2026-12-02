import { Block, BlockPermutation, Dimension, Entity, Vector3, system, world } from "@minecraft/server";
import { particle, ringOf, shake, sound } from "./fx";
import { add, clamp, hlen, mul, norm, rnd, sub, v3 } from "./util";

/**
 * Special moves hit the world, as in the Java mod: craters, tornadoes that tear up grass and leaves and carry mobs,
 * shock waves that flatten plants and break glass, magma and sand fields. Every changed block comes back by itself
 * after about 30 seconds (outer ring first); pending changes are saved so a reload puts them back too.
 * Containers and unbreakable blocks are never touched. The workbench has a switch to turn block changes off.
 */
export type Style = "earth" | "fire" | "sand" | "star" | "storm";

interface Change { dim: string; x: number; y: number; z: number; old: string; states: Record<string, any>; at: number; now: string }
const changes = new Map<string, Change>();
const KEY = "beyblade:pending";
const NEVER = ["chest", "barrel", "shulker", "furnace", "hopper", "dispenser", "dropper", "bedrock", "barrier", "command", "structure", "portal",
    "spawner", "beacon", "end_", "water", "lava", "beyblade:workbench", "sign", "bed", "door", "jigsaw", "frame", "lectern", "campfire", "smoker"];
const PLANT = ["grass", "fern", "flower", "poppy", "dandelion", "tulip", "orchid", "allium", "azure", "daisy", "cornflower", "lily", "rose",
    "sapling", "bush", "snow_layer", "leaves", "vine", "wheat", "carrots", "potatoes", "beetroot", "sweet_berry", "seagrass", "kelp", "dead_bush", "peony", "lilac", "sunflower"];

export function worldDamageOn() {
    return world.getDynamicProperty("beyblade:nodamage") !== true;
}

export function setWorldDamage(on: boolean) {
    world.setDynamicProperty("beyblade:nodamage", !on);
}

const keyOf = (dim: string, x: number, y: number, z: number) => `${dim}|${x}|${y}|${z}`;

function editable(b: Block) {
    const id = b.typeId;
    if (id === "minecraft:air") return false;
    for (const n of NEVER) if (id.includes(n)) return false;
    try { if (b.getComponent("inventory")) return false; } catch { /* ignore */ }
    return true;
}

const isPlant = (b: Block) => PLANT.some(p => b.typeId.includes(p)) && !b.typeId.includes("grass_block") && !b.typeId.includes("grass_path");

/** replaces a block until the restore time */
export function setTemp(dim: Dimension, pos: Vector3, toId: string, ticks: number): boolean {
    if (!worldDamageOn()) return false;
    const x = Math.floor(pos.x), y = Math.floor(pos.y), z = Math.floor(pos.z);
    let b: Block | undefined;
    try { b = dim.getBlock(v3(x, y, z)); } catch { return false; }
    if (!b || !editable(b) || b.typeId === toId) return false;
    const k = keyOf(dim.id, x, y, z);
    const prev = changes.get(k);
    const perm = b.permutation;
    try {
        b.setPermutation(BlockPermutation.resolve(toId));
    } catch { return false; }
    changes.set(k, { dim: dim.id, x, y, z, old: prev ? prev.old : perm.type.id, states: prev ? prev.states : perm.getAllStates(), at: system.currentTick + ticks, now: toId });
    return true;
}

function restoreOne(c: Change, fx: boolean) {
    try {
        const dim = world.getDimension(c.dim);
        const b = dim.getBlock(v3(c.x, c.y, c.z));
        if (!b) return false;
        if (b.typeId === c.now || b.typeId === "minecraft:air" || b.typeId === "minecraft:fire") {
            b.setPermutation(BlockPermutation.resolve(c.old, c.states));
            if (fx && c.old !== "minecraft:air") particle(dim, "beyblade:puff", v3(c.x + 0.5, c.y + 1, c.z + 0.5));
        }
        return true;
    } catch { return false; }
}

export function tickRestore() {
    const now = system.currentTick;
    let budget = 48;
    for (const [k, c] of changes) {
        if (budget <= 0) break;
        if (c.at <= now) {
            if (restoreOne(c, true) || now - c.at > 600) changes.delete(k);
            budget--;
        }
    }
}

export function savePending() {
    try { world.setDynamicProperty(KEY, JSON.stringify([...changes.values()])); } catch { /* too large: keep going */ }
}

export function restoreSaved() {
    const s = world.getDynamicProperty(KEY);
    if (typeof s !== "string") return;
    try {
        for (const c of JSON.parse(s) as Change[]) restoreOne(c, false);
    } catch { /* ignore */ }
    world.setDynamicProperty(KEY, "[]");
}

function surface(dim: Dimension, x: number, y: number, z: number): Block | undefined {
    for (let dy = 3; dy >= -4; dy--) {
        try {
            const b = dim.getBlock(v3(x, y + dy, z));
            if (b && b.typeId !== "minecraft:air" && !isPlant(b) && !b.isLiquid) return b;
        } catch { return undefined; }
    }
    return undefined;
}

function rim(style: Style, was: string) {
    switch (style) {
        case "fire": return Math.random() < 0.35 ? "minecraft:magma" : "minecraft:blackstone";
        case "sand": return "minecraft:sandstone";
        case "star": return Math.random() < 0.12 ? "minecraft:amethyst_block" : "minecraft:coarse_dirt";
        case "storm": return Math.random() < 0.3 ? "minecraft:cobblestone" : "minecraft:coarse_dirt";
        default: return was.includes("dirt") || was.includes("grass") ? "minecraft:coarse_dirt" : (Math.random() < 0.5 ? "minecraft:cobblestone" : "minecraft:gravel");
    }
}

/** a bowl blown out of the ground, scorched rim in the move's style, dirt thrown up */
export function crater(dim: Dimension, c: Vector3, radius: number, depth: number, style: Style) {
    sound(dim, "beyblade.crater", c, 3, 0.9);
    sound(dim, "beyblade.debris", c, 2, 1);
    particle(dim, "minecraft:huge_explosion_emitter", add(c, v3(0, 0.4, 0)));
    shake(dim, c, 1.2, 0.8, 40);
    ringOf(dim, "beyblade:dust", c, 0.5, 1, 0.1);
    for (let i = 0; i < 30; i++) {
        const a = Math.random() * Math.PI * 2, r = Math.random() * radius;
        particle(dim, style === "fire" ? "beyblade:fire" : style === "sand" ? "beyblade:sand" : "minecraft:large_explosion",
            add(c, v3(Math.cos(a) * r, rnd(0.2, 2), Math.sin(a) * r)));
    }
    if (style === "star") for (let i = 0; i < 10; i++) particle(dim, "beyblade:star", add(c, v3(rnd(-2, 2), rnd(0.5, 2.5), rnd(-2, 2))));
    if (!worldDamageOn()) return;
    const r = Math.ceil(radius + 1);
    const cx = Math.floor(c.x), cy = Math.floor(c.y), cz = Math.floor(c.z);
    for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++) {
        const d = Math.sqrt(dx * dx + dz * dz);
        if (d > radius + 1) continue;
        const top = surface(dim, cx + dx, cy, cz + dz);
        if (!top) continue;
        const delay = 600 + Math.round((radius + 1 - d) * 12) + Math.floor(rnd(0, 40));
        const above = top.above();
        if (above && isPlant(above)) setTemp(dim, above.location, "minecraft:air", delay);
        if (d <= radius) {
            const h = Math.round(depth * (1 - (d / radius) ** 2) + 0.35);
            for (let k = 0; k < h; k++) setTemp(dim, v3(top.x, top.y - k, top.z), "minecraft:air", delay + k * 4);
            if (h > 0 && style !== "earth") setTemp(dim, v3(top.x, top.y - h, top.z), style === "fire" ? "minecraft:magma" : style === "sand" ? "minecraft:sandstone" : "minecraft:coarse_dirt", delay + 8);
        } else if (Math.random() < 0.75) {
            setTemp(dim, top.location, rim(style, top.typeId), delay);
        }
    }
}

/** one tick of a tornado: lifts and spins mobs, items and beys, tears up plants and leaves */
export function tornado(dim: Dimension, caster: Entity, c: Vector3, radius: number, height: number, strength: number, outward: boolean, t: number, ownerId?: string) {
    for (const e of dim.getEntities({ location: c, maxDistance: radius + 1 })) {
        if (e.id === caster.id || e.id === ownerId || e.typeId === "beyblade:dragon_spirit") continue;
        if (e.typeId === "minecraft:player" && ((e as any).getGameMode?.() === "creative" || (e as any).getGameMode?.() === "spectator")) continue;
        const rel = sub(e.location, c);
        const d = hlen(rel);
        if (d > radius) continue;
        const dir = d < 0.01 ? v3(1, 0, 0) : v3(rel.x / d, 0, rel.z / d);
        const tan = v3(-dir.z, 0, dir.x);
        let k = strength * (1 - d / radius * 0.6);
        if (e.typeId === "beyblade:bey") k *= 0.5;
        const imp = outward ? add(add(mul(dir, 0.35 * k), mul(tan, 0.2 * k)), v3(0, 0.15 * k, 0))
            : add(add(mul(dir, -0.1 * k), mul(tan, 0.3 * k)), v3(0, e.location.y < c.y + height * 0.8 ? 0.14 * k : 0, 0));
        try { if (e.typeId !== "minecraft:player") e.applyImpulse(imp); else e.applyKnockback(imp.x, imp.z, hlen(imp) * 1.2, imp.y); } catch { /* ignore */ }
    }
    for (let i = 0; i < 5; i++) {
        const a = t * 0.45 + i * 1.256;
        const y = (t * 0.7 + i * 1.3) % height;
        const rr = radius * (0.35 + 0.65 * y / height);
        particle(dim, "beyblade:puff", add(c, v3(Math.cos(a) * rr, y, Math.sin(a) * rr)));
    }
    if (t % 20 === 0) sound(dim, "beyblade.tornado", c, 2.2, rnd(0.9, 1.1));
    if (t % 3 === 0 && worldDamageOn()) {
        for (let n = 0; n < 5; n++) {
            const a = Math.random() * Math.PI * 2, r = Math.random() * radius;
            const x = Math.floor(c.x + Math.cos(a) * r), z = Math.floor(c.z + Math.sin(a) * r);
            for (let dy = 4; dy >= -2; dy--) {
                let b: Block | undefined;
                try { b = dim.getBlock(v3(x, Math.floor(c.y) + dy, z)); } catch { break; }
                if (b && isPlant(b)) { if (setTemp(dim, b.location, "minecraft:air", 300 + Math.floor(rnd(0, 200)))) particle(dim, "beyblade:puff", b.location); break; }
            }
        }
    }
}

/** shock wave ring: plants flattened, glass shattered, things pushed away */
export function shockwave(dim: Dimension, caster: Entity, c: Vector3, radius: number, color: [number, number, number] = [0.9, 0.95, 1]) {
    sound(dim, "beyblade.shockwave", c, 2.6, 0.9);
    particle(dim, "beyblade:ring", add(c, v3(0, 0.15, 0)), { color, size: radius * 1.6 });
    ringOf(dim, "beyblade:dust", c, radius * 0.3, 6, 0.1);
    shake(dim, c, 0.6, 0.5, radius * 3);
    const r = Math.ceil(radius);
    if (worldDamageOn()) {
        for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz > r * r) continue;
            for (let dy = -1; dy <= 2; dy++) {
                let b: Block | undefined;
                try { b = dim.getBlock(v3(Math.floor(c.x) + dx, Math.floor(c.y) + dy, Math.floor(c.z) + dz)); } catch { continue; }
                if (b && (isPlant(b) || b.typeId.includes("glass"))) setTemp(dim, b.location, "minecraft:air", 300 + Math.floor(rnd(0, 200)));
            }
        }
    }
    for (const e of dim.getEntities({ location: c, maxDistance: radius })) {
        if (e.id === caster.id || e.typeId === "beyblade:dragon_spirit") continue;
        const rel = sub(e.location, c);
        const d = hlen(rel);
        if (d < 0.01) continue;
        const k = 0.6 * (1 - d / radius);
        try { if (e.typeId !== "minecraft:player") e.applyImpulse(v3(rel.x / d * k, 0.25 * k, rel.z / d * k)); else e.applyKnockback(rel.x / d, rel.z / d, k * 1.5, 0.3 * k); } catch { /* ignore */ }
    }
}

/** plants laid flat around a point (clash wind) */
export function flatten(dim: Dimension, c: Vector3, radius: number) {
    if (!worldDamageOn()) return;
    const r = Math.ceil(radius);
    for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++) {
        if (dx * dx + dz * dz > radius * radius) continue;
        for (let dy = -1; dy <= 1; dy++) {
            let b: Block | undefined;
            try { b = dim.getBlock(v3(Math.floor(c.x) + dx, Math.floor(c.y) + dy, Math.floor(c.z) + dz)); } catch { continue; }
            if (b && isPlant(b) && !b.typeId.includes("leaves")) setTemp(dim, b.location, "minecraft:air", 300 + Math.floor(rnd(0, 200)));
        }
    }
}

/** the ground turns to the move's material (magma for fire, sand for Inferno Blast) */
export function field(dim: Dimension, c: Vector3, radius: number, style: Style, perTick: number) {
    for (let n = 0; n < perTick; n++) {
        const a = Math.random() * Math.PI * 2, r = Math.sqrt(Math.random()) * radius;
        const top = surface(dim, Math.floor(c.x + Math.cos(a) * r), Math.floor(c.y), Math.floor(c.z + Math.sin(a) * r));
        if (!top) continue;
        const to = style === "fire" ? (Math.random() < 0.35 ? "minecraft:magma" : "minecraft:blackstone") : style === "sand" ? "minecraft:sand" : "minecraft:coarse_dirt";
        const above = top.above();
        if (above && isPlant(above)) setTemp(dim, above.location, "minecraft:air", 600);
        if (setTemp(dim, top.location, to, 600 + Math.floor(rnd(0, 120)))) {
            particle(dim, style === "fire" ? "beyblade:fire" : "beyblade:sand", add(top.location, v3(0.5, 1, 0.5)));
        }
    }
}

/** a rising column of sand / fire / light (visual) */
export function pillar(dim: Dimension, c: Vector3, radius: number, height: number, style: Style, t: number) {
    const id = style === "sand" ? "beyblade:sand" : style === "fire" ? "beyblade:fire" : style === "star" ? "beyblade:star" : "beyblade:puff";
    for (let i = 0; i < 4; i++) {
        const a = t * 0.6 + i * 1.57;
        const y = (t * 0.9 + i * 2.3) % height;
        particle(dim, id, add(c, v3(Math.cos(a) * radius, y, Math.sin(a) * radius)));
    }
}

export const _test = { changes, clamp, norm };
