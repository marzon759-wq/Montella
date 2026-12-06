import {
    Dimension, EnchantmentType, EntityHealthComponent, GameMode, ItemEnchantableComponent, ItemStack, Player, Vector3,
} from "@minecraft/server";
import { add, findSpot, fountain, later, particle, pick, ri, rnd, safe, sound, stacks, tr } from "./util";

/** what an outcome is given: the player who threw, where the die lies, and how strong the roll is (the Black Die: 2) */
export interface Ctx {
    p: Player;
    dim: Dimension;
    die: Vector3;
    power: number;
}

export type Tier = "fail" | "bad" | "odd" | "good" | "crit";
export function tierOf(n: number): Tier {
    if (n === 1) return "fail";
    if (n <= 8) return "bad";
    if (n <= 12) return "odd";
    if (n <= 19) return "good";
    return "crit";
}
export const TIER_COLOR: Record<Tier, string> = { fail: "§4", bad: "§c", odd: "§b", good: "§a", crit: "§6" };
export const TIER_RGB: Record<Tier, [number, number, number]> = {
    fail: [1, 0.1, 0.1], bad: [1, 0.35, 0.3], odd: [0.4, 0.9, 1], good: [0.4, 1, 0.5], crit: [1, 0.85, 0.2],
};

const effect = (p: Player, id: string, ticks: number, amp = 0) =>
    safe("effect " + id, () => p.addEffect(id, ticks, { amplifier: amp, showParticles: true }));

function spawnAround(c: Ctx, id: string, n: number, rmin: number, rmax: number, gap = 4) {
    for (let i = 0; i < n; i++) later(i * gap, () => {
        const at = findSpot(c.dim, c.p.location, rmin, rmax);
        particle(c.dim, "zar:curse", at);
        safe("spawn " + id, () => c.dim.spawnEntity(id, at));
    }, "spawn");
}

function shake(p: Player, strength: number, secs: number) {
    safe("shake", () => p.runCommand(`camerashake add @s ${strength} ${secs} positional`));
}

function enchanted(id: string, list: [string, number][]): ItemStack {
    const s = new ItemStack(id, 1);
    safe("enchant " + id, () => {
        const e = s.getComponent("minecraft:enchantable") as ItemEnchantableComponent | undefined;
        for (const [type, level] of list) safe("enchant " + type, () => e?.addEnchantment({ type: new EnchantmentType(type), level }));
    });
    return s;
}

const GEAR: [string, [string, number][]][] = [
    ["minecraft:diamond_sword", [["sharpness", 4], ["unbreaking", 3], ["looting", 2]]],
    ["minecraft:diamond_pickaxe", [["efficiency", 4], ["unbreaking", 3], ["fortune", 2]]],
    ["minecraft:diamond_axe", [["efficiency", 4], ["sharpness", 3], ["unbreaking", 2]]],
    ["minecraft:bow", [["power", 4], ["infinity", 1], ["unbreaking", 2]]],
    ["minecraft:diamond_chestplate", [["protection", 4], ["unbreaking", 3]]],
    ["minecraft:diamond_helmet", [["protection", 3], ["respiration", 2], ["unbreaking", 2]]],
    ["minecraft:diamond_boots", [["feather_falling", 4], ["protection", 2], ["unbreaking", 2]]],
];

/** the twenty outcomes; index 0 is the roll 1 */
export const OUTCOMES: ((c: Ctx) => void)[] = [
    // 1 Critical Curse: lightning beside you, darkness, and the dead rise
    c => {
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
    },
    // 2 Lit Fuse: TNT at your feet. It is taken away just before it would go off and its blast spares the blocks
    c => {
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
    },
    // 3 Spider Nest: cobwebs where you stand, cave spiders round you
    c => {
        const b = { x: Math.floor(c.p.location.x), y: Math.floor(c.p.location.y), z: Math.floor(c.p.location.z) };
        for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) for (let dy = 0; dy <= 1; dy++) safe("web", () => {
            const bl = c.dim.getBlock({ x: b.x + dx, y: b.y + dy, z: b.z + dz });
            if (bl?.isAir && (Math.abs(dx) + Math.abs(dz) < 2 || Math.random() < 0.6)) bl.setType("minecraft:web");
        });
        sound(c.dim, "mob.spider.say", c.p.location, 1, 0.8);
        spawnAround(c, "minecraft:cave_spider", 3 * c.power, 3, 5, 6);
    },
    // 4 Bag of Chaos: the hotbar is shuffled (the Black Die shuffles the whole inventory)
    c => {
        const inv = (c.p.getComponent("minecraft:inventory") as any)?.container;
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
    },
    // 5 Burning Curse
    c => {
        safe("fire", () => c.p.setOnFire(6 * c.power, true));
        for (let i = 0; i < 6; i++) later(i * 3, () => particle(c.dim, "minecraft:mobflame_single", add(c.p.location, { x: rnd(-0.4, 0.4), y: rnd(0.2, 1.8), z: rnd(-0.4, 0.4) })));
        sound(c.dim, "mob.blaze.shoot", c.p.location, 1, 0.7);
    },
    // 6 Lead Feet
    c => {
        effect(c.p, "slowness", 600, 1 + c.power);
        effect(c.p, "mining_fatigue", 600, c.power);
        sound(c.dim, "random.anvil_land", c.p.location, 0.6, 0.6);
    },
    // 7 Wolf Hunger
    c => {
        effect(c.p, "hunger", 400, 1 + c.power);
        effect(c.p, "nausea", 160);
        sound(c.dim, "mob.wolf.howl", c.p.location, 1, 0.8);
    },
    // 8 Silverfish Swarm
    c => {
        spawnAround(c, "minecraft:silverfish", 6 * c.power, 2, 4, 2);
        sound(c.dim, "dig.stone", c.p.location, 1, 0.6);
    },
    // 9 Sky Voyage: thrown high, then slow falling all the way down
    c => {
        safe("launch", () => c.p.applyKnockback(0, 0, 0, 2.4));
        effect(c.p, "slow_falling", 400);
        sound(c.dim, "mob.enderdragon.flap", c.p.location, 1, 1.2);
        for (let i = 0; i < 8; i++) later(i * 2, () => particle(c.dim, "zar:trail", c.p.location, [0.7, 0.9, 1]));
    },
    // 10 Lost Traveller: somewhere within 150 blocks (overworld only; elsewhere chickens fall instead)
    c => {
        if (c.dim.id !== "minecraft:overworld") return OUTCOMES[10](c);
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
    },
    // 11 Chicken Rain
    c => {
        for (let i = 0; i < 10 * c.power; i++) later(i * 3, () => {
            const a = Math.random() * Math.PI * 2, d = rnd(0, 4);
            const at = add(c.p.location, { x: Math.cos(a) * d, y: rnd(9, 13), z: Math.sin(a) * d });
            safe("chicken", () => c.dim.spawnEntity("minecraft:chicken", at));
            if (i % 2 === 0) sound(c.dim, "mob.chicken.say", c.p.location, 0.8, rnd(0.8, 1.3));
        });
    },
    // 12 Loyal Steed: a tame horse and a saddle
    c => {
        const at = findSpot(c.dim, c.p.location, 2, 3);
        particle(c.dim, "zar:glitter", at);
        const horse = safe("horse", () => c.dim.spawnEntity("minecraft:horse", at));
        later(2, () => {
            if (!horse || !horse.isValid()) return;
            (horse.getComponent("minecraft:tamemount") as any)?.tame(true);
        });
        fountain(c.dim, c.die, [new ItemStack("minecraft:saddle", 1)]);
        sound(c.dim, "mob.horse.idle", at);
    },
    // 13 Wind Feet
    c => {
        effect(c.p, "speed", 1200, 2);
        effect(c.p, "jump_boost", 1200, 1);
        particle(c.dim, "zar:glitter", c.p.location);
        sound(c.dim, "mob.enderdragon.flap", c.p.location, 0.6, 1.6);
    },
    // 14 Feast
    c => {
        const f = c.power;
        const items = [...stacks("minecraft:cooked_beef", ri(4, 6) * f), ...stacks("minecraft:golden_carrot", ri(3, 5) * f),
            ...stacks("minecraft:bread", 3 * f), ...stacks("minecraft:pumpkin_pie", 2 * f)];
        if (Math.random() < 0.35 * f) items.push(new ItemStack("minecraft:cake", 1));
        const each = items.flatMap(s => Array.from({ length: Math.min(s.amount, 3) }, (_, i) => new ItemStack(s.typeId, i < 2 ? 1 : s.amount - 2)));
        fountain(c.dim, c.die, each);
        sound(c.dim, "random.burp", c.p.location);
    },
    // 15 Rain of Wisdom
    c => {
        for (let i = 0; i < 18 * c.power; i++) later(i, () => {
            const orb = safe("orb", () => c.dim.spawnEntity("minecraft:xp_orb", add(c.die, { y: 0.5 })));
            const a = Math.random() * Math.PI * 2;
            safe("orb impulse", () => orb?.applyImpulse({ x: Math.cos(a) * 0.15, y: rnd(0.3, 0.5), z: Math.sin(a) * 0.15 }));
        });
        safe("levels", () => c.p.addLevels(3 * c.power));
        sound(c.dim, "random.levelup", c.p.location);
    },
    // 16 Miner's Pouch
    c => {
        const f = c.power;
        const list: [string, number][] = [["minecraft:iron_ingot", ri(5, 9)], ["minecraft:gold_ingot", ri(3, 6)],
            ["minecraft:emerald", ri(2, 4)], ["minecraft:lapis_lazuli", ri(4, 8)], ["minecraft:redstone", ri(4, 8)]];
        const items: ItemStack[] = [];
        for (const [id, n] of list) for (let k = 0; k < Math.min(3, n * f); k++) items.push(new ItemStack(id, k < 2 ? 1 : n * f - 2));
        items.sort(() => Math.random() - 0.5);
        fountain(c.dim, c.die, items);
        sound(c.dim, "random.orb", c.p.location);
    },
    // 17 Blessing of War
    c => {
        const h = c.p.getComponent("minecraft:health") as EntityHealthComponent | undefined;
        safe("heal", () => h?.setCurrentValue(h.effectiveMax));
        effect(c.p, "strength", 1200, c.power);
        effect(c.p, "resistance", 1200, c.power - 1);
        effect(c.p, "regeneration", 600, c.power);
        effect(c.p, "absorption", 1200, 2 * c.power - 1);
        particle(c.dim, "zar:glitter", c.p.location);
        sound(c.dim, "mob.evocation_illager.prepare_summon", c.p.location, 0.6, 1.4);
    },
    // 18 Enchanted Gift
    c => {
        const items: ItemStack[] = [];
        const pool = [...GEAR].sort(() => Math.random() - 0.5);
        for (let i = 0; i < c.power; i++) items.push(enchanted(pool[i][0], pool[i][1]));
        fountain(c.dim, c.die, items, 8);
        sound(c.dim, "random.anvil_use", c.p.location, 0.6, 1.4);
        particle(c.dim, "zar:glitter", c.die);
    },
    // 19 Diamond Rain: from the sky round you
    c => {
        const n = ri(4, 7) * c.power;
        for (let i = 0; i < n; i++) later(i * 4, () => {
            const a = Math.random() * Math.PI * 2, d = rnd(0.5, 2.5);
            const at = add(c.p.location, { x: Math.cos(a) * d, y: 7, z: Math.sin(a) * d });
            c.dim.spawnItem(new ItemStack("minecraft:diamond", 1), at);
            particle(c.dim, "zar:glitter", at);
            sound(c.dim, "random.orb", c.p.location, 0.5, rnd(1.2, 1.8));
        });
    },
    // 20 Lord of the Dice: a totem, an enchanted golden apple, a treasure, luck, and a party
    c => {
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
        const h = c.p.getComponent("minecraft:health") as EntityHealthComponent | undefined;
        safe("heal", () => h?.setCurrentValue(h.effectiveMax));
        for (let i = 0; i < 5; i++) later(i * 9, () => {
            particle(c.dim, "zar:confetti", add(c.p.location, { x: rnd(-1.5, 1.5), y: 0.2, z: rnd(-1.5, 1.5) }));
            sound(c.dim, i % 2 ? "firework.large_blast" : "firework.blast", c.p.location, 0.8, rnd(0.9, 1.2));
        });
    },
];

export function isCreative(p: Player) {
    return safe("gamemode", () => p.getGameMode() === GameMode.creative) === true;
}

export { pick };
