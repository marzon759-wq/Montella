// Plays Cursed Dice in the stand-in world: the first-join gift, hundreds of throws of every die, every outcome at
// both strengths, the journal, lost dice, and checks that every text the player can see exists in the language files.
// @ts-nocheck
import "../../src/main";
import { addPlayer, chat, ItemStack, LOG, overworld, tick, world, system } from "./mock.mjs";
import { ANSWERS, SHOWN } from "./mock-ui.mjs";
import { OUTCOMES, byTier, TIERS } from "../../src/outcomes";
import { openBook } from "../../src/book";
import { getStats, getStreak } from "../../src/stats";
import { runOutcome } from "../../src/outcomes";
import * as fs from "fs";

declare const process: any;
const warnings: string[] = [];
const ow = console.warn;
console.warn = (...a) => { warnings.push(a.join(" ")); };
const fail = (m: string) => { console.log("FAIL: " + m); process.exitCode = 1; };
const flush = () => new Promise(r => setTimeout(r, 0));

const p = addPlayer("Ayse");
world.afterEvents.playerSpawn.fire({ player: p, initialSpawn: true });
tick(70);
if (p.inv.count("zar:zar_defteri") !== 1 || p.inv.count("zar:lanetli_zar") !== 1) fail("first-join gift missing");
world.afterEvents.playerSpawn.fire({ player: p, initialSpawn: true });
tick(70);
if (p.inv.count("zar:lanetli_zar") !== 1) fail("gift given twice");

const DICE = ["zar:lanetli_zar", "zar:altin_zar", "zar:kara_zar"];
function throwOne(kind: number) {
    p.selectedSlotIndex = 0;
    p.inv.setItem(0, new ItemStack(DICE[kind], 1));
    world.afterEvents.itemUse.fire({ source: p, itemStack: p.inv.getItem(0) });
}
const counts = new Array(21).fill(0);
let rerolls = 0;
let lastSeen = 0;
for (let kind = 0; kind < 3; kind++) {
    for (let i = 0; i < 120; i++) {
        p.inv.items.fill(undefined);
        p.location = { x: 0.5, y: 0, z: 0.5 };
        throwOne(kind);
        const die = overworld.ents.find(e => e.typeId === "zar:dice");
        if (!die) { fail("no die entity"); break; }
        if (p.inv.count(DICE[kind])) fail("die not taken from the hand");
        // a second throw while it rolls is refused
        p.inv.setItem(1, new ItemStack(DICE[kind], 1)); p.selectedSlotIndex = 1;
        world.afterEvents.itemUse.fire({ source: p, itemStack: p.inv.getItem(1) });
        if (overworld.ents.filter(e => e.typeId === "zar:dice").length !== 1) fail("two dice at once");
        p.inv.setItem(1, undefined); p.selectedSlotIndex = 0;
        let landedT = -1, maxY = 0, bounces = 0, prevVy = 0;
        for (let t = 0; t < 1500 && die.isValid(); t++) {
            tick();
            if (!die.isValid()) break;
            maxY = Math.max(maxY, die.location.y);
            if (die.vel.y > 0 && prevVy <= 0 && t > 2) bounces++;
            prevVy = die.vel.y;
            if (landedT < 0 && die.props["zar:state"] >= 1) landedT = t;
        }
        if (die.isValid()) fail("die never finished");
        if (landedT < 5 || landedT > 115) fail("die landed at tick " + landedT);
        if (getStats(p).lastId === "reroll") rerolls++;
        const s = getStats(p);
        counts[s.last]++;
        if (kind === 2 && ![1, 20].includes(s.last)) fail("black die rolled " + s.last);
        if (kind < 2 && p.inv.count(DICE[kind]) !== 1) fail(`die ${kind} did not come back`);
        if (kind === 2 && p.inv.count(DICE[kind]) !== 0) fail("black die came back");
        if (i === 0) console.log(`kind ${kind}: landed after ${landedT} ticks, rose to ${maxY.toFixed(2)}, bounces ${bounces}`);
        tick(40); // cooldown
        // clear what the outcomes spawned
        for (const e of [...overworld.ents]) if (e !== p) e.remove();
        p.health = 20;
    }
}
const st = getStats(p);
console.log("rolls", st.rolls, "n20", st.n20, "n1", st.n1, "outcomes seen", st.seen.length + "/" + OUTCOMES.length, "re-rolls", rerolls);
console.log("numbers", counts.slice(1).join(","));
if (st.seen.length < 45) fail("too few outcomes seen in 360 throws: " + st.seen.length);
if (st.rolls < 360) fail("rolls counted " + st.rolls); // a re-roll counts twice

// the cooldown: no new throw right after a die is resolved, but one a moment later
throwOne(0);
for (let t = 0; t < 300 && overworld.ents.some(e => e.typeId === "zar:dice"); t++) tick();
tick(1);
throwOne(0);
if (overworld.ents.some(e => e.typeId === "zar:dice")) fail("cooldown did not hold");
tick(40);
throwOne(0);
if (!overworld.ents.some(e => e.typeId === "zar:dice")) fail("could not throw after cooldown");
tick(300);

// every outcome at both strengths, in the overworld and the nether
console.log("tiers:", TIERS.map(t => `${t} ${byTier(t).length}`).join(", "), "total", OUTCOMES.length);
for (const t of TIERS) if (!byTier(t).length) fail("empty tier " + t);
for (const dimId of ["overworld", "nether"]) for (const o of OUTCOMES) for (const power of [1, 2]) {
    const dim = world.getDimension(dimId);
    const before = warnings.length;
    p.dimension = dim;
    p.location = { x: 0.5, y: 0, z: 0.5 };
    for (let i = 0; i < 9; i++) p.inv.setItem(i, new ItemStack(i === 0 ? "minecraft:diamond_sword" : "minecraft:stone", 1));
    p.armor.Head = new ItemStack("minecraft:iron_helmet", 1);
    p.armor.Chest = new ItemStack("minecraft:diamond_chestplate", 1);
    const zombie = dim.spawnEntity("minecraft:cow", { x: 6, y: 0, z: 6 });
    let again = 0;
    runOutcome(o.id, { p, dim, die: { x: 2, y: 0, z: 2 }, power, again: () => again++ });
    tick(1900);
    if (warnings.length > before) fail(`${o.id} x${power} in ${dimId}: ${warnings.slice(before).join(" | ")}`);
    if (o.id === "reroll" && again !== 1) fail("reroll did not ask for another throw");
    if (o.id === "cage" && [...dim.blocks.values()].includes("minecraft:bone_block")) fail("cage never opened");
    for (const e of [...dim.ents]) if (e !== p) e.remove();
    dim.blocks.clear();
}
p.dimension = overworld;
// in the nether the traveller takes an ender step instead
{
    const nether = world.getDimension("nether");
    LOG.length = 0;
    runOutcome("travel", { p, dim: nether, die: { x: 0, y: 0, z: 0 }, power: 1, again: () => 0 });
    tick(60);
    if (LOG.some(l => l.includes("spreadplayers"))) fail("spreadplayers in the nether");
    if (!LOG.some(l => l.includes("mob.endermen.portal"))) fail("no ender step in the nether");
}

// a die left in the world (a session that ended mid-roll) goes back to its owner
{
    p.inv.items.fill(undefined);
    const e = overworld.spawnEntity("zar:dice", { x: 3, y: 0, z: 3 });
    e.setDynamicProperty("zar:owner", p.id);
    e.setDynamicProperty("zar:kind", 1);
    tick(45);
    if (e.isValid()) fail("stray die not collected");
    if (p.inv.count("zar:altin_zar") !== 1) fail("stray die not returned");
}

// streaks: Lucky Streak lifts the next three throws, then wears off
{
    runOutcome("lucky", { p, dim: overworld, die: { x: 0, y: 0, z: 0 }, power: 1, again: () => 0 });
    if (getStreak(p)?.b !== 3) fail("lucky streak not stored");
    for (let i = 0; i < 3; i++) {
        p.inv.items.fill(undefined);
        tick(60);
        throwOne(0);
        for (let t = 0; t < 1500 && overworld.ents.some(e => e.typeId === "zar:dice"); t++) tick();
        if (getStats(p).last < 4) fail("streak throw rolled " + getStats(p).last);
    }
    if (getStreak(p)) fail("streak did not wear off");
}
// the shadow twin wears your gear, and melts away (no drops) when beaten
{
    tick(400); // let the last throws' fountains finish
    for (const e of [...overworld.ents]) if (e !== p) e.remove();
    p.armor.Chest = new ItemStack("minecraft:diamond_chestplate", 1);
    LOG.length = 0;
    runOutcome("shadow", { p, dim: overworld, die: { x: 0, y: 0, z: 0 }, power: 1, again: () => 0 });
    tick(2);
    const z = overworld.ents.find(e => e.tags?.has("zar_shadow"));
    if (!z) fail("no shadow");
    else {
        if (!LOG.some(l => l.includes("slot.armor.chest 0 minecraft:diamond_chestplate"))) fail("shadow did not copy the chestplate");
        z.hp = 5;
        world.afterEvents.entityHurt.fire({ hurtEntity: z });
        if (z.isValid()) fail("beaten shadow still there");
        if (overworld.ents.some(e => e.item)) fail("beaten shadow dropped items");
    }
    for (const e of [...overworld.ents]) if (e !== p) e.remove();
}
// the thief hides an item 18-28 blocks away, and never takes a die or the journal
{
    p.inv.items.fill(undefined);
    p.location = { x: 0.5, y: 0, z: 0.5 };
    p.inv.setItem(0, new ItemStack("zar:lanetli_zar", 1));
    p.inv.setItem(5, new ItemStack("minecraft:golden_apple", 3));
    runOutcome("thief", { p, dim: overworld, die: { x: 0, y: 0, z: 0 }, power: 1, again: () => 0 });
    const hidden = overworld.ents.find(e => e.item?.typeId === "minecraft:golden_apple");
    const d = hidden ? Math.hypot(hidden.location.x - 0.5, hidden.location.z - 0.5) : 0;
    if (!hidden || d < 17 || d > 29) fail("thief hid it at " + d);
    if (p.inv.count("zar:lanetli_zar") !== 1) fail("thief took the die");
    tick(700);
    for (const e of [...overworld.ents]) if (e !== p) e.remove();
}

// the journal: every page
for (const route of [[0, 0], [1, 0], [2, 0], [3, 0], [4, 0], [5, 0], [6, 0], [7, 0], []]) {
    ANSWERS.push(...route);
    openBook(p);
    for (let i = 0; i < 4; i++) await flush();
    system.run(() => { });
    tick(1);
}
console.log("journal pages shown:", SHOWN.length);
if (SHOWN.length < 17) fail("journal pages missing");

// a witch drops a die (sometimes)
{
    let got = 0;
    for (let i = 0; i < 200; i++) {
        const w = overworld.spawnEntity("minecraft:witch", { x: 0, y: 0, z: 0 });
        const n0 = overworld.ents.filter(e => e.item?.typeId === "zar:lanetli_zar").length;
        world.afterEvents.entityDie.fire({ deadEntity: w, damageSource: { damagingEntity: p } });
        got += overworld.ents.filter(e => e.item?.typeId === "zar:lanetli_zar").length - n0;
        w.remove();
    }
    console.log("witch drops in 200:", got);
    if (got < 20 || got > 90) fail("witch drop rate " + got);
}

// every text the player can see must be in the language files
const keys = new Set();
const walk = (o: any) => {
    if (!o || typeof o !== "object") return;
    if (typeof o.translate === "string") keys.add(o.translate);
    for (const v of Object.values(o)) walk(v);
};
walk(chat); walk(p.msgs); walk(p.titles); walk(p.bars); walk(SHOWN);
for (const o of OUTCOMES) { keys.add(`zar.o.${o.id}.name`); keys.add(`zar.o.${o.id}.desc`); }
for (const t of TIERS) keys.add(`zar.tier.${t}`);
for (const code of ["en_US", "tr_TR", "de_DE", "es_ES", "fr_FR", "pt_BR", "ru_RU"]) {
    const txt = fs.readFileSync(`out/RP/texts/${code}.lang`, "utf8");
    const have = new Set(txt.split("\n").map(l => l.split("=")[0]));
    for (const k of keys) if (!have.has(k)) fail(`${code} is missing ${k}`);
}
console.log("texts checked:", keys.size, "keys in 7 languages");
const items = [...(await import("./mock.mjs")).KNOWN_ITEMS].sort();
console.log("items used:", items.join(" "));
if (warnings.length) { console.log("warnings:\n" + [...new Set(warnings)].join("\n")); fail("script warnings"); }
console.log(process.exitCode ? "SOME TESTS FAILED" : "ALL TESTS PASSED");
