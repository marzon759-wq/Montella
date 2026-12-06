import { Dimension, Entity, ItemStack, MolangVariableMap, Player, RawMessage, system, Vector3 } from "@minecraft/server";

export const rnd = (a: number, b: number) => a + Math.random() * (b - a);
export const ri = (a: number, b: number) => Math.floor(rnd(a, b + 1));
export const pick = <T>(arr: T[]): T => arr[Math.floor(Math.random() * arr.length)];
export const add = (a: Vector3, b: Partial<Vector3>): Vector3 => ({ x: a.x + (b.x ?? 0), y: a.y + (b.y ?? 0), z: a.z + (b.z ?? 0) });

/** a message in the player's own language: the key from the .lang files, %1 %2 ... filled from args */
export function tr(key: string, ...args: (string | number | RawMessage)[]): RawMessage {
    if (!args.length) return { rawtext: [{ translate: key }] };
    return { rawtext: [{ translate: key, with: { rawtext: args.map(a => (typeof a === "object" ? a : { text: String(a) })) } }] };
}
export const join = (...parts: RawMessage[]): RawMessage => ({ rawtext: parts });

/** run a piece of game logic; a failure is logged, never thrown into the tick loop */
export function safe<T>(what: string, fn: () => T): T | undefined {
    try {
        return fn();
    } catch (e) {
        console.warn(`[zar] ${what}: ${e}`);
        return undefined;
    }
}

export function later(ticks: number, fn: () => void, what = "later") {
    system.runTimeout(() => safe(what, fn), ticks);
}

export function particle(dim: Dimension, id: string, at: Vector3, rgb?: [number, number, number]) {
    safe("particle " + id, () => {
        if (rgb) {
            const m = new MolangVariableMap();
            m.setFloat("variable.r", rgb[0]);
            m.setFloat("variable.g", rgb[1]);
            m.setFloat("variable.b", rgb[2]);
            dim.spawnParticle(id, at, m);
        } else dim.spawnParticle(id, at);
    });
}

export function sound(dim: Dimension, id: string, at: Vector3, volume = 1, pitch = 1) {
    safe("sound " + id, () => dim.playSound(id, at, { volume, pitch }));
}

/** a free place to stand near base: air at the feet and head, something solid under it */
export function findSpot(dim: Dimension, base: Vector3, rmin: number, rmax: number): Vector3 {
    for (let tries = 0; tries < 16; tries++) {
        const a = Math.random() * Math.PI * 2, d = rnd(rmin, rmax);
        const x = Math.floor(base.x + Math.cos(a) * d), z = Math.floor(base.z + Math.sin(a) * d);
        const y0 = Math.floor(base.y);
        for (const dy of [0, 1, -1, 2, -2, 3, -3]) {
            const y = y0 + dy;
            const ok = safe("spot", () => {
                const feet = dim.getBlock({ x, y, z }), head = dim.getBlock({ x, y: y + 1, z }), under = dim.getBlock({ x, y: y - 1, z });
                return !!feet && !!head && !!under && feet.isAir && head.isAir && !under.isAir && !under.isLiquid;
            });
            if (ok) return { x: x + 0.5, y, z: z + 0.5 };
        }
    }
    return { x: base.x, y: base.y, z: base.z };
}

/** items burst out of a point one after another, like a fountain */
export function fountain(dim: Dimension, at: Vector3, stacks: ItemStack[], every = 2, strength = 1) {
    stacks.forEach((s, i) => later(i * every, () => {
        const e = dim.spawnItem(s, add(at, { y: 0.4 }));
        const a = Math.random() * Math.PI * 2, h = rnd(0.08, 0.2) * strength;
        safe("fountain impulse", () => e.applyImpulse({ x: Math.cos(a) * h, y: rnd(0.3, 0.45) * strength, z: Math.sin(a) * h }));
        if (i % 3 === 0) sound(dim, "random.pop", at, 0.5, rnd(0.9, 1.6));
    }, "fountain"));
}

/** split a count of one item into stacks of at most 64 */
export function stacks(id: string, count: number): ItemStack[] {
    const out: ItemStack[] = [];
    while (count > 0) {
        const n = Math.min(64, count);
        out.push(new ItemStack(id, n));
        count -= n;
    }
    return out;
}

export function giveOrDrop(p: Player, s: ItemStack) {
    let left: ItemStack | undefined = s;
    try {
        const inv = p.getComponent("minecraft:inventory") as any;
        left = inv.container.addItem(s);
    } catch (e) {
        console.warn(`[zar] give: ${e}`);
    }
    if (left) safe("drop", () => p.dimension.spawnItem(left!, p.location));
}

export function isValid(e: Entity | undefined): e is Entity {
    return !!e && safe("valid", () => e.isValid()) === true;
}
