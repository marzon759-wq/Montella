import {
    Dimension, EnchantmentType, Entity, EntityHealthComponent, EquipmentSlot, GameMode, ItemEnchantableComponent, ItemStack,
    Player, Vector3, WeatherType, world,
} from "@minecraft/server";
import { getStreak, setStreak } from "./stats";
import { add, findSpot, fountain, giveOrDrop, later, particle, pick, ri, rnd, safe, sound, stacks, tr } from "./util";

/** what an outcome is given: the player who threw, where the die lies, how strong the roll is (the Black Die: 2), and
 * again(): throw the same die once more when this outcome is over */
export interface Ctx {
    p: Player;
    dim: Dimension;
    die: Vector3;
    power: number;
    again: () => void;
}

export type Tier = "fail" | "bad" | "odd" | "good" | "great" | "crit";
export const TIERS: Tier[] = ["fail", "bad", "odd", "good", "great", "crit"];
export function tierOf(n: number): Tier {
    if (n <= 1) return "fail";
    if (n <= 8) return "bad";
    if (n <= 12) return "odd";
    if (n <= 16) return "good";
    if (n <= 19) return "great";
    return "crit";
}
export const TIER_COLOR: Record<Tier, string> = { fail: "§4", bad: "§c", odd: "§b", good: "§a", great: "§e", crit: "§6" };
export const TIER_RGB: Record<Tier, [number, number, number]> = {
    fail: [1, 0.1, 0.1], bad: [1, 0.35, 0.3], odd: [0.4, 0.9, 1], good: [0.4, 1, 0.5], great: [1, 1, 0.4], crit: [1, 0.85, 0.2],
};

const effect = (e: Entity, id: string, ticks: number, amp = 0) =>
    safe("effect " + id, () => e.addEffect(id, ticks, { amplifier: Math.max(0, Math.min(255, amp)), showParticles: true }));

const overworld = (c: Ctx) => c.dim.id === "minecraft:overworld";

function spawnAround(c: Ctx, id: string, n: number, rmin: number, rmax: number, gap = 4, life = 0, dy = 0): void {
    for (let i = 0; i < n; i++) later(i * gap, () => {
        const at = add(findSpot(c.dim, c.p.location, rmin, rmax), { y: dy });
        particle(c.dim, "zar:curse", at);
        const e = safe("spawn " + id, () => c.dim.spawnEntity(id, at));
        // creatures that would stay for ever (spirits, phantoms by day) leave after a while
        if (e && life) later(life, () => { if (e.isValid()) e.remove(); });
    }, "spawn");
}

function shake(p: Player, strength: number, secs: number) {
    safe("shake", () => p.runCommand(`camerashake add @s ${strength} ${secs} positional`));
}

function enchanted(id: string, list: [string, number][], n = 1): ItemStack {
    const s = new ItemStack(id, n);
    safe("enchant " + id, () => {
        const e = s.getComponent("minecraft:enchantable") as ItemEnchantableComponent | undefined;
        for (const [type, level] of list) safe("enchant " + type, () => e?.addEnchantment({ type: new EnchantmentType(type), level }));
    });
    return s;
}

/** single items of each stack, so a fountain has many pieces in the air */
function pieces(list: [string, number][], max = 3): ItemStack[] {
    const out: ItemStack[] = [];
    for (const [id, n] of list) {
        if (n <= 0) continue;
        const k = Math.min(max, n);
        for (let i = 0; i < k; i++) out.push(new ItemStack(id, i < k - 1 ? 1 : n - (k - 1)));
    }
    return out.sort(() => Math.random() - 0.5);
}

function heal(p: Player) {
    const h = p.getComponent("minecraft:health") as EntityHealthComponent | undefined;
    safe("heal", () => h?.setCurrentValue(h.effectiveMax));
}

function equip(p: Player) {
    return p.getComponent("minecraft:equippable") as any;
}

function inventory(p: Player): any {
    return (p.getComponent("minecraft:inventory") as any)?.container;
}

/** a melody of note-block sounds: [semitones above F#4, ticks to wait after] */
function melody(c: Ctx, notes: [number, number][], instrument = "note.harp") {
    let t = 0;
    for (const [n, d] of notes) {
        later(t, () => sound(c.dim, instrument, c.p.location, 1, Math.pow(2, n / 12)));
        t += d;
    }
    return t;
}

const GEAR: [string, [string, number][]][] = [
    ["minecraft:diamond_sword", [["sharpness", 4], ["unbreaking", 3], ["looting", 2]]],
    ["minecraft:diamond_pickaxe", [["efficiency", 4], ["unbreaking", 3], ["fortune", 2]]],
    ["minecraft:diamond_axe", [["efficiency", 4], ["sharpness", 3], ["unbreaking", 2]]],
    ["minecraft:bow", [["power", 4], ["infinity", 1], ["unbreaking", 2]]],
    ["minecraft:diamond_chestplate", [["protection", 4], ["unbreaking", 3]]],
    ["minecraft:diamond_helmet", [["protection", 3], ["respiration", 2], ["unbreaking", 2]]],
    ["minecraft:diamond_boots", [["feather_falling", 4], ["protection", 2], ["unbreaking", 2]]],
    ["minecraft:diamond_leggings", [["protection", 3], ["unbreaking", 3]]],
    ["minecraft:trident", [["loyalty", 3], ["impaling", 3], ["unbreaking", 2]]],
];

const KEEP = ["zar:lanetli_zar", "zar:altin_zar", "zar:kara_zar", "zar:zar_defteri", "zar:ugur_tilsimi"];

export interface Outcome {
    id: string;
    tier: Tier;
    run: (c: Ctx) => void;
}

const L: Outcome[] = [];
const def = (id: string, tier: Tier, run: (c: Ctx) => void) => L.push({ id, tier, run });
export function runOutcome(id: string, c: Ctx) {
    const o = L.find(x => x.id === id);
    if (o) o.run(c);
}

// ================================================================ 1: critical curses
def("curse", "fail", c => {
    const at = findSpot(c.dim, c.p.location, 2, 3);
    safe("lightning", () => c.dim.spawnEntity("minecraft:lightning_bolt", at));
    shake(c.p, 0.7, 1.5);
    effect(c.p, "darkness", 220);
    effect(c.p, "weakness", 400, c.power - 1);
    particle(c.dim, "zar:curse", c.p.location);
    later(10, () => {
        spawnAround(c, "minecraft:zombie", 2 * c.power, 4, 7);
        spawnAround(c, "minecraft:skeleton", 2 * c.power, 5, 8);
    });
});

// your own armour and weapon, on a zombie with your name. What it drops when it dies is cleared away: no copies
def("shadow", "fail", c => {
    const eq = equip(c.p);
    const slots: [EquipmentSlot, string][] = [[EquipmentSlot.Head, "slot.armor.head"], [EquipmentSlot.Chest, "slot.armor.chest"],
        [EquipmentSlot.Legs, "slot.armor.legs"], [EquipmentSlot.Feet, "slot.armor.feet"], [EquipmentSlot.Mainhand, "slot.weapon.mainhand"]];
    for (let i = 0; i < c.power; i++) later(i * 20, () => {
        const at = findSpot(c.dim, c.p.location, 3, 4);
        particle(c.dim, "zar:curse", at);
        particle(c.dim, "zar:curse", add(at, { y: 1 }));
        const z = c.dim.spawnEntity("minecraft:zombie", at);
        z.nameTag = `§8✦ ${c.p.name} ✦`;
        z.addTag("zar_shadow");
        const copied: string[] = [];
        for (const [slot, cmd] of slots) {
            const it: ItemStack | undefined = safe("shadow eq", () => eq?.getEquipment(slot));
            const id = it?.typeId ?? (slot === EquipmentSlot.Mainhand ? "minecraft:iron_sword" : undefined);
            if (!id || KEEP.includes(id)) continue;
            if (safe("shadow item", () => z.runCommand(`replaceitem entity @s ${cmd} 0 ${id}`))) copied.push(id);
        }
        z.setDynamicProperty("zar:copied", JSON.stringify(copied));
        effect(z, "speed", 2400, 0);
        effect(z, "fire_resistance", 2400, 0);
        effect(z, "strength", 2400, 0);
        effect(z, "health_boost", 2400, 2);
        effect(z, "resistance", 2400, 0);
        sound(c.dim, "mob.zombie.unfect", at, 1, 0.6);
        later(1800, () => { if (z.isValid()) { particle(c.dim, "zar:curse", z.location); z.remove(); } });
    });
    c.p.onScreenDisplay.setActionBar(tr("zar.msg.shadow", c.p.name));
});

// bone walls round you for ten seconds, and the dead gather outside
def("cage", "fail", c => {
    const b = { x: Math.floor(c.p.location.x), y: Math.floor(c.p.location.y), z: Math.floor(c.p.location.z) };
    const placed: Vector3[] = [];
    for (let dy = 0; dy <= 2; dy++) for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) {
        const wall = dy < 2 ? Math.abs(dx) === 1 || Math.abs(dz) === 1 : true;
        if (!wall) continue;
        const l = { x: b.x + dx, y: b.y + dy, z: b.z + dz };
        safe("cage", () => {
            const bl = c.dim.getBlock(l);
            if (bl?.isAir) {
                bl.setType("minecraft:bone_block");
                placed.push(l);
            }
        });
    }
    sound(c.dim, "random.anvil_land", c.p.location, 0.8, 0.5);
    effect(c.p, "darkness", 240);
    later(120, () => {
        spawnAround(c, "minecraft:zombie", 2 * c.power, 3, 5, 5);
        spawnAround(c, "minecraft:husk", c.power, 3, 5, 5);
    });
    later(200, () => {
        for (const l of placed) safe("uncage", () => {
            const bl = c.dim.getBlock(l);
            if (bl?.typeId === "minecraft:bone_block") bl.setType("minecraft:air");
        });
        sound(c.dim, "dig.stone", c.p.location, 1, 0.5);
        particle(c.dim, "zar:curse", c.p.location);
    });
});

def("jinx", "fail", c => {
    setStreak(c.p, { b: -3 * c.power, n: 3 });
    particle(c.dim, "zar:curse", c.p.location);
    effect(c.p, "bad_omen", 1200, 0);
    sound(c.dim, "mob.wither.ambient", c.p.location, 0.5, 1.4);
});

def("wither", "fail", c => {
    effect(c.p, "wither", 120 + 60 * c.power, c.power - 1);
    effect(c.p, "slowness", 200, 1);
    shake(c.p, 0.4, 1);
    particle(c.dim, "zar:curse", c.p.location);
    sound(c.dim, "mob.wither.shoot", c.p.location, 1, 0.7);
});

// ================================================================ 2-8: curses
// TNT at your feet. It is taken away just before it would go off, and its blast spares the blocks
def("tnt", "bad", c => {
    const spots = [c.p.location];
    for (let i = 1; i < c.power * 2; i++) spots.push(findSpot(c.dim, c.p.location, 2, 3));
    c.p.onScreenDisplay.setTitle(tr("zar.title.run"), { fadeInDuration: 0, stayDuration: 30, fadeOutDuration: 10, subtitle: "" });
    for (const at of spots) {
        const tnt = safe("tnt", () => c.dim.spawnEntity("minecraft:tnt", at));
        later(74, () => {
            if (!tnt || !tnt.isValid()) return;
            const l = tnt.location;
            tnt.remove();
            c.dim.createExplosion(l, 3.2, { breaksBlocks: false, causesFire: false });
        });
    }
});

def("spiders", "bad", c => {
    const b = { x: Math.floor(c.p.location.x), y: Math.floor(c.p.location.y), z: Math.floor(c.p.location.z) };
    for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) for (let dy = 0; dy <= 1; dy++) safe("web", () => {
        const bl = c.dim.getBlock({ x: b.x + dx, y: b.y + dy, z: b.z + dz });
        if (bl?.isAir && (Math.abs(dx) + Math.abs(dz) < 2 || Math.random() < 0.6)) bl.setType("minecraft:web");
    });
    sound(c.dim, "mob.spider.say", c.p.location, 1, 0.8);
    spawnAround(c, "minecraft:cave_spider", 3 * c.power, 3, 5, 6);
});

def("chaos", "bad", c => {
    const inv = inventory(c.p);
    if (!inv) return;
    const n = c.power > 1 ? inv.size : 9;
    const items: any[] = [];
    for (let i = 0; i < n; i++) items.push(inv.getItem(i));
    for (let i = items.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [items[i], items[j]] = [items[j], items[i]];
    }
    for (let i = 0; i < n; i++) inv.setItem(i, items[i]);
    effect(c.p, "nausea", 100);
    sound(c.dim, "armor.equip_generic", c.p.location, 1, 0.6);
    particle(c.dim, "zar:curse", c.p.location);
});

def("burn", "bad", c => {
    safe("fire", () => c.p.setOnFire(6 * c.power, true));
    for (let i = 0; i < 8; i++) later(i * 3, () => particle(c.dim, "minecraft:basic_flame_particle", add(c.p.location, { x: rnd(-0.4, 0.4), y: rnd(0.2, 1.8), z: rnd(-0.4, 0.4) })));
    sound(c.dim, "mob.blaze.shoot", c.p.location, 1, 0.7);
});

def("lead", "bad", c => {
    effect(c.p, "slowness", 600, 1 + c.power);
    effect(c.p, "mining_fatigue", 600, c.power);
    sound(c.dim, "random.anvil_land", c.p.location, 0.6, 0.6);
});

def("hunger", "bad", c => {
    effect(c.p, "hunger", 400, 1 + c.power);
    effect(c.p, "nausea", 160);
    sound(c.dim, "mob.wolf.howl", c.p.location, 1, 0.8);
});

def("silverfish", "bad", c => {
    spawnAround(c, "minecraft:silverfish", 6 * c.power, 2, 4, 2);
    sound(c.dim, "dig.stone", c.p.location, 1, 0.6);
});

def("antigrav", "bad", c => {
    effect(c.p, "levitation", 50 + 20 * c.power, 3);
    sound(c.dim, "mob.shulker.shoot", c.p.location, 1, 0.8);
    for (let i = 0; i < 6; i++) later(i * 6, () => particle(c.dim, "zar:trail", c.p.location, [0.8, 0.6, 1]));
});

def("vex", "bad", c => {
    spawnAround(c, "minecraft:vex", 3 * c.power, 2, 4, 5, 600, 1);
    sound(c.dim, "mob.evocation_illager.prepare_summon", c.p.location, 1, 0.8);
});

def("phantoms", "bad", c => {
    for (let i = 0; i < 3 * c.power; i++) later(i * 8, () => {
        const a = Math.random() * Math.PI * 2;
        const at = add(c.p.location, { x: Math.cos(a) * 4, y: 12, z: Math.sin(a) * 4 });
        const e = safe("phantom", () => c.dim.spawnEntity("minecraft:phantom", at));
        if (e) later(1200, () => { if (e.isValid()) e.remove(); });
    });
    sound(c.dim, "mob.phantom.swoop", c.p.location, 1, 0.8);
});

def("witch", "bad", c => {
    spawnAround(c, "minecraft:witch", c.power, 4, 6, 10);
    sound(c.dim, "mob.witch.ambient", c.p.location);
});

def("blind", "bad", c => {
    effect(c.p, "blindness", 300 + 100 * c.power);
    for (let i = 0; i < 5; i++) later(i * 50 + ri(0, 20), () => {
        const a = Math.random() * Math.PI * 2;
        sound(c.dim, i % 2 ? "ambient.cave" : "mob.warden.heartbeat", add(c.p.location, { x: Math.cos(a) * 4, z: Math.sin(a) * 4 }), 1, rnd(0.7, 1));
    });
    if (c.power > 1) spawnAround(c, "minecraft:zombie", 3, 5, 7, 20);
});

// the tool in your hand ages (never past one use left); nothing in hand that wears: lead feet instead
def("rust", "bad", c => {
    const inv = inventory(c.p);
    const slot = c.p.selectedSlotIndex;
    const it: ItemStack | undefined = inv?.getItem(slot);
    const dur = it ? (it.getComponent("minecraft:durability") as any) : undefined;
    if (!it || !dur || !dur.maxDurability) return runOutcome("lead", c);
    dur.damage = Math.min(dur.maxDurability - 1, dur.damage + Math.floor(dur.maxDurability * 0.3 * c.power));
    inv.setItem(slot, it);
    sound(c.dim, "random.break", c.p.location, 0.8, 0.7);
    particle(c.dim, "zar:curse", c.p.location);
});

// one item is stolen and hidden 18-28 blocks away; sparks lead the way for half a minute
def("thief", "bad", c => {
    const inv = inventory(c.p);
    if (!inv) return;
    const full: number[] = [];
    for (let i = 0; i < inv.size; i++) {
        const it = inv.getItem(i);
        if (it && !KEEP.includes(it.typeId)) full.push(i);
    }
    if (!full.length) return runOutcome("hunger", c);
    const slot = pick(full);
    const it: ItemStack = inv.getItem(slot);
    inv.setItem(slot, undefined);
    const to = findSpot(c.dim, c.p.location, 18, 28);
    const e = c.dim.spawnItem(it, add(to, { y: 0.2 }));
    sound(c.dim, "mob.fox.screech", c.p.location, 1, 1.3);
    c.p.sendMessage(tr("zar.msg.thief"));
    for (let k = 0; k < 30; k++) later(k * 20, () => {
        if (!e.isValid()) return;
        const from = c.p.location, goal = e.location;
        const dx = goal.x - from.x, dz = goal.z - from.z, d = Math.hypot(dx, dz);
        if (d < 2) return;
        for (let s = 1; s <= 4; s++) {
            const f = Math.min(d, s * 1.6) / d;
            particle(c.dim, "zar:trail", { x: from.x + dx * f, y: from.y + 1, z: from.z + dz * f }, [1, 0.9, 0.3]);
        }
        particle(c.dim, "zar:glitter", add(goal, { y: 0.5 }));
    });
});

// ================================================================ 9-12: oddities
def("sky", "odd", c => {
    safe("launch", () => c.p.applyKnockback(0, 0, 0, 2.4));
    effect(c.p, "slow_falling", 400);
    sound(c.dim, "mob.enderdragon.flap", c.p.location, 1, 1.2);
    for (let i = 0; i < 8; i++) later(i * 2, () => particle(c.dim, "zar:trail", c.p.location, [0.7, 0.9, 1]));
});

def("travel", "odd", c => {
    if (!overworld(c)) return runOutcome("blink", c);
    particle(c.dim, "zar:curse", c.p.location);
    sound(c.dim, "mob.shulker.teleport", c.p.location);
    safe("spread", () => c.p.runCommand("spreadplayers ~ ~ 0 150 @s"));
    later(2, () => {
        effect(c.p, "blindness", 30);
        effect(c.p, "nausea", 80);
        effect(c.p, "slow_falling", 100);
        sound(c.dim, "mob.endermen.portal", c.p.location);
        particle(c.dim, "zar:reveal", c.p.location, [0.7, 0.4, 1]);
    });
});

def("chickens", "odd", c => {
    for (let i = 0; i < 10 * c.power; i++) later(i * 3, () => {
        const a = Math.random() * Math.PI * 2, d = rnd(0, 4);
        safe("chicken", () => c.dim.spawnEntity("minecraft:chicken", add(c.p.location, { x: Math.cos(a) * d, y: rnd(9, 13), z: Math.sin(a) * d })));
        if (i % 2 === 0) sound(c.dim, "mob.chicken.say", c.p.location, 0.8, rnd(0.8, 1.3));
    });
});

def("blink", "odd", c => {
    const v = c.p.getViewDirection();
    const h = Math.hypot(v.x, v.z) || 1;
    const from = c.p.location;
    const target = { x: from.x + (v.x / h) * 10, y: from.y, z: from.z + (v.z / h) * 10 };
    const to = findSpot(c.dim, target, 0, 2);
    particle(c.dim, "zar:reveal", add(from, { y: 1 }), [0.7, 0.3, 1]);
    safe("blink", () => c.p.teleport(to, { keepVelocity: false }));
    sound(c.dim, "mob.endermen.portal", to);
    particle(c.dim, "zar:reveal", add(to, { y: 1 }), [0.7, 0.3, 1]);
});

def("swap", "odd", c => {
    const near = safe("near", () => c.dim.getEntities({
        location: c.p.location, maxDistance: 32, closest: 6,
        excludeTypes: ["minecraft:player", "minecraft:item", "minecraft:xp_orb", "zar:dice", "minecraft:arrow", "minecraft:lightning_bolt", "minecraft:tnt"],
        excludeFamilies: ["inanimate"],
    })) ?? [];
    const other = near.find(e => e.id !== c.p.id);
    if (!other) return runOutcome("blink", c);
    const a = { ...c.p.location }, b = { ...other.location };
    particle(c.dim, "zar:reveal", add(a, { y: 1 }), [0.4, 0.9, 1]);
    particle(c.dim, "zar:reveal", add(b, { y: 1 }), [0.4, 0.9, 1]);
    safe("swap me", () => c.p.teleport(b));
    safe("swap it", () => other.teleport(a));
    sound(c.dim, "mob.endermen.portal", a);
    sound(c.dim, "mob.endermen.portal", b);
});

def("reroll", "odd", c => {
    c.p.onScreenDisplay.setActionBar(tr("zar.msg.again"));
    c.again();
});

def("timeskip", "odd", c => {
    safe("time", () => c.p.runCommand("time add 12000"));
    sound(c.dim, "beacon.activate", c.p.location, 1, 0.6);
    particle(c.dim, "zar:glitter", c.p.location);
});

def("storm", "odd", c => {
    if (!overworld(c)) return runOutcome("disco", c);
    safe("weather", () => c.dim.setWeather(WeatherType.Thunder, 2400));
    for (let i = 0; i < 6 * c.power; i++) later(15 + i * 12, () => {
        const a = Math.random() * Math.PI * 2, d = rnd(9, 16);
        const at = findSpot(c.dim, add(c.p.location, { x: Math.cos(a) * d, z: Math.sin(a) * d }), 0, 1);
        safe("bolt", () => c.dim.spawnEntity("minecraft:lightning_bolt", at));
    });
});

def("disco", "odd", c => {
    const end = melody(c, [[1, 3], [5, 3], [8, 3], [13, 3], [8, 3], [5, 3], [1, 3], [5, 3], [8, 3], [13, 3], [17, 6], [13, 6]], "note.bell");
    for (let i = 0; i < 6; i++) later(i * 6, () => particle(c.dim, "zar:confetti", add(c.p.location, { x: rnd(-2, 2), y: 0.1, z: rnd(-2, 2) })));
    // the world spins: a full turn in sixteen steps
    for (let i = 1; i <= 16; i++) later(i * 2, () => {
        const r = c.p.getRotation();
        c.p.teleport(c.p.location, { rotation: { x: r.x, y: r.y + 22.5 } });
    });
    const dyes = ["red", "orange", "yellow", "lime", "light_blue", "blue", "purple", "magenta", "pink", "cyan"];
    later(end, () => fountain(c.dim, c.die, Array.from({ length: 6 }, () => new ItemStack(`minecraft:${pick(dyes)}_dye`, 1))));
});

def("pumpkin", "odd", c => {
    const eq = equip(c.p);
    const old: ItemStack | undefined = safe("helmet", () => eq?.getEquipment(EquipmentSlot.Head));
    if (old && KEEP.includes(old.typeId)) return runOutcome("chickens", c);
    if (old) giveOrDrop(c.p, old);
    safe("pumpkin", () => eq?.setEquipment(EquipmentSlot.Head, new ItemStack("minecraft:carved_pumpkin", 1)));
    sound(c.dim, "armor.equip_generic", c.p.location, 1, 0.8);
    particle(c.dim, "zar:confetti", c.p.location);
});

def("fakecreeper", "odd", c => {
    const v = c.p.getViewDirection();
    const behind = add(c.p.location, { x: -v.x * 2, y: 1, z: -v.z * 2 });
    sound(c.dim, "random.fuse", behind, 1.2, 1);
    later(32, () => {
        particle(c.dim, "zar:confetti", behind);
        sound(c.dim, "random.pop", behind, 1, 0.8);
        c.p.onScreenDisplay.setTitle(" ", { fadeInDuration: 0, stayDuration: 40, fadeOutDuration: 10, subtitle: tr("zar.msg.joke") });
        if (c.power > 1) fountain(c.dim, behind, stacks("minecraft:gunpowder", 6));
    });
});

def("garden", "odd", c => {
    const flowers = ["minecraft:poppy", "minecraft:dandelion", "minecraft:cornflower", "minecraft:oxeye_daisy",
        "minecraft:azure_bluet", "minecraft:allium", "minecraft:lily_of_the_valley", "minecraft:blue_orchid"];
    let grown = 0;
    for (let i = 0; i < 40 * c.power; i++) {
        const a = Math.random() * Math.PI * 2, d = rnd(1, 7);
        const x = Math.floor(c.p.location.x + Math.cos(a) * d), z = Math.floor(c.p.location.z + Math.sin(a) * d);
        for (const dy of [0, 1, -1, 2, -2]) {
            const y = Math.floor(c.p.location.y) + dy;
            const ok = safe("flower", () => {
                const here = c.dim.getBlock({ x, y, z }), under = c.dim.getBlock({ x, y: y - 1, z });
                if (!here?.isAir || !under || !/grass|dirt|podzol|moss/.test(under.typeId)) return false;
                const f = pick(flowers);
                try {
                    here.setType(f);
                } catch {
                    here.setType(Math.random() < 0.5 ? "minecraft:red_flower" : "minecraft:yellow_flower");
                }
                return true;
            });
            if (ok) {
                grown++;
                if (grown % 4 === 0) particle(c.dim, "zar:glitter", { x: x + 0.5, y, z: z + 0.5 });
                break;
            }
        }
    }
    if (!grown) return runOutcome("birthday", c);
    sound(c.dim, "random.levelup", c.p.location, 0.6, 1.6);
});

def("fish", "odd", c => {
    const kinds = ["minecraft:cod", "minecraft:salmon", "minecraft:tropicalfish", "minecraft:pufferfish"];
    for (let i = 0; i < 8 * c.power; i++) later(i * 3, () => {
        const a = Math.random() * Math.PI * 2, d = rnd(0, 4);
        safe("fish", () => c.dim.spawnEntity(pick(kinds), add(c.p.location, { x: Math.cos(a) * d, y: rnd(8, 12), z: Math.sin(a) * d })));
    });
    sound(c.dim, "random.splash", c.p.location);
});

def("frogs", "odd", c => {
    spawnAround(c, "minecraft:frog", 4 * c.power, 2, 4, 3);
    for (let i = 0; i < 8; i++) later(20 + i * 7, () => sound(c.dim, "mob.frog.ambient", c.p.location, 1, rnd(0.8, 1.3)));
});

def("birthday", "odd", c => {
    // Happy Birthday, on the harp
    const t = melody(c, [[1, 3], [1, 3], [3, 6], [1, 6], [6, 6], [5, 12], [1, 3], [1, 3], [3, 6], [1, 6], [8, 6], [6, 12]]);
    for (let i = 0; i < 4; i++) later(i * 12, () => particle(c.dim, "zar:confetti", add(c.p.location, { x: rnd(-1.5, 1.5), y: 0.1, z: rnd(-1.5, 1.5) })));
    later(t, () => {
        fountain(c.dim, c.die, [new ItemStack("minecraft:cake", 1), ...stacks("minecraft:firework_rocket", 3 * c.power)]);
        sound(c.dim, "firework.large_blast", c.p.location);
    });
});

// ================================================================ 13-16: rewards
def("wind", "good", c => {
    effect(c.p, "speed", 1200, 2);
    effect(c.p, "jump_boost", 1200, 1);
    particle(c.dim, "zar:glitter", c.p.location);
    sound(c.dim, "mob.enderdragon.flap", c.p.location, 0.6, 1.6);
});

def("feast", "good", c => {
    const f = c.power;
    const list: [string, number][] = [["minecraft:cooked_beef", ri(4, 6) * f], ["minecraft:golden_carrot", ri(3, 5) * f],
        ["minecraft:bread", 3 * f], ["minecraft:pumpkin_pie", 2 * f], ["minecraft:cake", Math.random() < 0.35 * f ? 1 : 0]];
    fountain(c.dim, c.die, pieces(list));
    sound(c.dim, "random.burp", c.p.location);
});

def("wisdom", "good", c => {
    for (let i = 0; i < 18 * c.power; i++) later(i, () => {
        const orb = safe("orb", () => c.dim.spawnEntity("minecraft:xp_orb", add(c.die, { y: 0.5 })));
        const a = Math.random() * Math.PI * 2;
        safe("orb impulse", () => orb?.applyImpulse({ x: Math.cos(a) * 0.15, y: rnd(0.3, 0.5), z: Math.sin(a) * 0.15 }));
    });
    safe("levels", () => c.p.addLevels(3 * c.power));
    sound(c.dim, "random.levelup", c.p.location);
});

def("miner", "good", c => {
    const f = c.power;
    fountain(c.dim, c.die, pieces([["minecraft:iron_ingot", ri(5, 9) * f], ["minecraft:gold_ingot", ri(3, 6) * f],
        ["minecraft:emerald", ri(2, 4) * f], ["minecraft:lapis_lazuli", ri(4, 8) * f], ["minecraft:redstone", ri(4, 8) * f]]));
    sound(c.dim, "random.orb", c.p.location);
});

def("steed", "good", c => {
    for (let i = 0; i < c.power; i++) {
        const at = findSpot(c.dim, c.p.location, 2, 3);
        particle(c.dim, "zar:glitter", at);
        const horse = safe("horse", () => c.dim.spawnEntity("minecraft:horse", at));
        later(2, () => { if (horse?.isValid()) (horse.getComponent("minecraft:tamemount") as any)?.tame(true); });
        sound(c.dim, "mob.horse.idle", at);
    }
    fountain(c.dim, c.die, [new ItemStack("minecraft:saddle", c.power)]);
});

def("golem", "good", c => {
    for (let i = 0; i < c.power; i++) {
        const at = findSpot(c.dim, c.p.location, 2, 4);
        particle(c.dim, "zar:glitter", at);
        safe("golem", () => c.dim.spawnEntity("minecraft:iron_golem", at));
    }
    sound(c.dim, "mob.irongolem.repair", c.p.location);
});

def("sea", "good", c => {
    effect(c.p, "water_breathing", 6000 * c.power);
    effect(c.p, "night_vision", 6000 * c.power);
    effect(c.p, "conduit_power", 6000 * c.power);
    particle(c.dim, "zar:reveal", c.p.location, [0.3, 0.7, 1]);
    sound(c.dim, "conduit.activate", c.p.location);
});

const LOOT: [string, number, number, number][] = [ // id, min, max, chance
    ["minecraft:iron_ingot", 3, 8, 0.9], ["minecraft:gold_ingot", 2, 6, 0.7], ["minecraft:diamond", 1, 3, 0.35],
    ["minecraft:emerald", 2, 5, 0.6], ["minecraft:bread", 3, 6, 0.7], ["minecraft:golden_apple", 1, 2, 0.3],
    ["minecraft:name_tag", 1, 1, 0.25], ["minecraft:saddle", 1, 1, 0.2], ["minecraft:ender_pearl", 2, 4, 0.4],
    ["minecraft:arrow", 8, 16, 0.5], ["minecraft:experience_bottle", 4, 8, 0.5], ["minecraft:music_disc_cat", 1, 1, 0.15],
    ["minecraft:obsidian", 2, 6, 0.3], ["minecraft:tnt", 1, 3, 0.2],
];
def("chest", "good", c => {
    const at = findSpot(c.dim, c.p.location, 1.5, 2.5);
    const bl = c.dim.getBlock(at);
    if (!bl?.isAir) return runOutcome("miner", c);
    bl.setType("minecraft:chest");
    const inv = (bl.getComponent("minecraft:inventory") as any)?.container;
    const free = Array.from({ length: inv?.size ?? 0 }, (_, i) => i).sort(() => Math.random() - 0.5);
    for (const [id, a, b, p] of LOOT) {
        if (Math.random() > p * (c.power > 1 ? 1.5 : 1) || !free.length) continue;
        safe("loot", () => inv.setItem(free.pop(), new ItemStack(id, ri(a, b))));
    }
    particle(c.dim, "zar:glitter", add(at, { y: 0.5 }));
    particle(c.dim, "zar:reveal", add(at, { y: 1 }), [1, 0.85, 0.3]);
    sound(c.dim, "random.chestopen", at);
});

def("wood", "good", c => {
    const f = c.power;
    fountain(c.dim, c.die, pieces([["minecraft:oak_log", 16 * f], ["minecraft:birch_log", 8 * f], ["minecraft:oak_planks", 32 * f],
        ["minecraft:oak_sapling", 3], ["minecraft:cherry_sapling", 2], ["minecraft:apple", 3 * f]], 2));
    sound(c.dim, "dig.wood", c.p.location);
});

def("pig", "good", c => {
    const at = findSpot(c.dim, c.p.location, 2, 3);
    const pig = safe("pig", () => c.dim.spawnEntity("minecraft:pig", at));
    later(2, () => { if (pig?.isValid()) safe("saddle", () => pig.triggerEvent("minecraft:on_saddled")); });
    fountain(c.dim, c.die, [new ItemStack("minecraft:carrot_on_a_stick", 1)]);
    particle(c.dim, "zar:glitter", at);
    sound(c.dim, "mob.pig.say", at);
});

def("snow", "good", c => {
    if (c.dim.id === "minecraft:nether") return runOutcome("golem", c);
    for (let i = 0; i < 2 * c.power; i++) {
        const at = findSpot(c.dim, c.p.location, 2, 3);
        particle(c.dim, "zar:glitter", at);
        safe("snow golem", () => c.dim.spawnEntity("minecraft:snow_golem", at));
    }
    sound(c.dim, "random.levelup", c.p.location, 0.5, 1.8);
});

def("honey", "good", c => {
    fountain(c.dim, c.die, pieces([["minecraft:honey_bottle", ri(4, 6) * c.power], ["minecraft:honeycomb", 6 * c.power]]));
    spawnAround(c, "minecraft:bee", 3, 2, 3, 4);
});

// ================================================================ 17-19: great rewards
def("war", "great", c => {
    heal(c.p);
    effect(c.p, "strength", 1200, c.power);
    effect(c.p, "resistance", 1200, c.power - 1);
    effect(c.p, "regeneration", 600, c.power);
    effect(c.p, "absorption", 1200, 2 * c.power - 1);
    particle(c.dim, "zar:glitter", c.p.location);
    sound(c.dim, "mob.evocation_illager.prepare_summon", c.p.location, 0.6, 1.4);
});

def("gift", "great", c => {
    const pool = [...GEAR].sort(() => Math.random() - 0.5);
    fountain(c.dim, c.die, pool.slice(0, c.power).map(([id, e]) => enchanted(id, e)), 8);
    sound(c.dim, "random.anvil_use", c.p.location, 0.6, 1.4);
    particle(c.dim, "zar:glitter", c.die);
});

def("diamonds", "great", c => {
    const n = ri(4, 7) * c.power;
    for (let i = 0; i < n; i++) later(i * 4, () => {
        const a = Math.random() * Math.PI * 2, d = rnd(0.5, 2.5);
        const at = add(c.p.location, { x: Math.cos(a) * d, y: 7, z: Math.sin(a) * d });
        c.dim.spawnItem(new ItemStack("minecraft:diamond", 1), at);
        particle(c.dim, "zar:glitter", at);
        sound(c.dim, "random.orb", c.p.location, 0.5, rnd(1.2, 1.8));
    });
});

def("emeralds", "great", c => {
    fountain(c.dim, c.die, pieces([["minecraft:emerald", ri(10, 20) * c.power]], 10), 2, 1.2);
    sound(c.dim, "mob.villager.yes", c.p.location);
});

def("crown", "great", c => {
    const crowns = Array.from({ length: c.power }, () => enchanted("minecraft:golden_helmet",
        [["protection", 4], ["unbreaking", 3], ["mending", 1], ["respiration", 3], ["aqua_affinity", 1]]));
    fountain(c.dim, c.die, crowns, 8);
    for (let i = 0; i < 3; i++) later(i * 6, () => particle(c.dim, "zar:glitter", add(c.die, { y: 1 })));
    sound(c.dim, "random.levelup", c.p.location, 1, 0.8);
});

def("debris", "great", c => {
    fountain(c.dim, c.die, pieces([["minecraft:ancient_debris", ri(2, 3) * c.power], ["minecraft:netherite_scrap", 2 * c.power]]));
    particle(c.dim, "zar:curse", c.die);
    sound(c.dim, "random.anvil_land", c.p.location, 0.6, 1.2);
});

def("enchanting", "great", c => {
    fountain(c.dim, c.die, [new ItemStack("minecraft:enchanting_table", 1), ...stacks("minecraft:bookshelf", 15),
        ...stacks("minecraft:lapis_lazuli", 16 * c.power)], 4);
    safe("levels", () => c.p.addLevels(10 * c.power));
    sound(c.dim, "random.levelup", c.p.location);
});

def("lucky", "great", c => {
    setStreak(c.p, { b: 3 + 2 * (c.power - 1), n: 3 });
    effect(c.p, "luck", 6000, c.power - 1);
    particle(c.dim, "zar:glitter", c.p.location);
    sound(c.dim, "random.orb", c.p.location, 1, 0.6);
});

def("dragonblade", "great", c => {
    fountain(c.dim, c.die, Array.from({ length: c.power }, () => enchanted("minecraft:diamond_sword",
        [["sharpness", 5], ["fire_aspect", 2], ["unbreaking", 3], ["mending", 1]])), 8);
    for (let i = 0; i < 6; i++) later(i * 3, () => particle(c.dim, "minecraft:basic_flame_particle", add(c.die, { x: rnd(-0.5, 0.5), y: rnd(0.3, 1.2), z: rnd(-0.5, 0.5) })));
    sound(c.dim, "mob.enderdragon.growl", c.p.location, 0.5, 1.2);
});

// ================================================================ 20: miracles
function party(c: Ctx, bursts = 5) {
    for (let i = 0; i < bursts; i++) later(i * 9, () => {
        particle(c.dim, "zar:confetti", add(c.p.location, { x: rnd(-1.5, 1.5), y: 0.2, z: rnd(-1.5, 1.5) }));
        sound(c.dim, i % 2 ? "firework.large_blast" : "firework.blast", c.p.location, 0.8, rnd(0.9, 1.2));
    });
}

def("lord", "crit", c => {
    const items: ItemStack[] = [];
    for (let i = 0; i < c.power; i++) {
        items.push(new ItemStack("minecraft:totem_of_undying", 1), new ItemStack("minecraft:enchanted_golden_apple", 1));
        const roll = Math.random();
        if (roll < 0.35) items.push(new ItemStack("minecraft:netherite_ingot", 1));
        else if (roll < 0.6) items.push(new ItemStack("minecraft:diamond_block", 1));
        else if (roll < 0.72) items.push(new ItemStack("minecraft:elytra", 1));
        else if (roll < 0.86) items.push(new ItemStack("minecraft:enchanted_golden_apple", 2));
        else items.push(...stacks("minecraft:diamond", 12));
    }
    fountain(c.dim, c.die, items, 6, 1.1);
    effect(c.p, "luck", 12000, c.power - 1);
    heal(c.p);
    party(c);
});

def("flight", "crit", c => {
    fountain(c.dim, c.die, [new ItemStack("minecraft:elytra", 1), ...stacks("minecraft:firework_rocket", 32 * c.power)], 6, 1.1);
    party(c, 3);
    sound(c.dim, "mob.enderdragon.flap", c.p.location, 1, 1.4);
});

def("immortal", "crit", c => {
    fountain(c.dim, c.die, [new ItemStack("minecraft:totem_of_undying", 2 * c.power)]);
    heal(c.p);
    effect(c.p, "resistance", 1200, 4);
    effect(c.p, "fire_resistance", 1200);
    effect(c.p, "regeneration", 600, 2);
    effect(c.p, "health_boost", 6000, 1 + c.power);
    party(c, 3);
    sound(c.dim, "random.totem", c.p.location);
});

def("hoard", "crit", c => {
    fountain(c.dim, c.die, pieces([["minecraft:netherite_ingot", 2 * c.power], ["minecraft:diamond", 16 * c.power],
        ["minecraft:gold_block", 4 * c.power]], 6), 3, 1.2);
    party(c, 4);
    sound(c.dim, "mob.enderdragon.growl", c.p.location, 0.6, 0.8);
});

def("hero", "crit", c => {
    effect(c.p, "village_hero", 24000, 1 + c.power);
    fountain(c.dim, c.die, [new ItemStack("minecraft:emerald_block", 3 * c.power)]);
    party(c, 3);
    sound(c.dim, "mob.villager.yes", c.p.location);
});

export const OUTCOMES: readonly Outcome[] = L;
export const byTier = (t: Tier) => L.filter(o => o.tier === t);

/** the outcome a roll of n brings: one of its tier, and one the player has not seen yet three times as often */
export function chooseOutcome(n: number, seen: string[]): Outcome {
    const pool = byTier(tierOf(n));
    const weights = pool.map(o => (seen.includes(o.id) ? 1 : 3));
    let r = Math.random() * weights.reduce((a, b) => a + b, 0);
    for (let i = 0; i < pool.length; i++) {
        r -= weights[i];
        if (r <= 0) return pool[i];
    }
    return pool[pool.length - 1];
}

export function isCreative(p: Player) {
    return safe("gamemode", () => p.getGameMode() === GameMode.creative) === true;
}

/** a shadow twin never dies with its copied gear: when it is nearly beaten it melts into smoke (and leaves experience) */
export function shadowHurt(e: Entity) {
    const h = e.getComponent("minecraft:health") as EntityHealthComponent | undefined;
    if (!h || h.currentValue > 8) return;
    const at = e.location, dim = e.dimension;
    particle(dim, "zar:curse", at);
    particle(dim, "zar:curse", add(at, { y: 1 }));
    sound(dim, "mob.wither.death", at, 0.4, 1.6);
    e.remove();
    for (let i = 0; i < 6; i++) safe("orb", () => dim.spawnEntity("minecraft:xp_orb", add(at, { y: 0.5 })));
}

export { getStreak, world };
