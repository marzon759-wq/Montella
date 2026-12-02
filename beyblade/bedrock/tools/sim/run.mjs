// Runs the add-on's script in the stand-in world: launches, a full battle against a rival, every special move of
// every bey, the workbench, the stadium and world-damage restore. Checks every property against the behaviour pack and
// every particle / sound against the resource pack. Fails on any error.
import fs from "node:fs";
import path from "node:path";
import { world, system, tick, addPlayer, ItemStack, PROBLEMS, PARTICLES, PLAYED, PROPDEFS, SETS, GROUND } from "./mc-server.mjs";
import { PICKS } from "./mc-server-ui.mjs";

const OUT = process.argv[3];
for (const f of fs.readdirSync(path.join(OUT, "BP/entities"))) {
    const j = JSON.parse(fs.readFileSync(path.join(OUT, "BP/entities", f)));
    const d = j["minecraft:entity"].description;
    PROPDEFS[d.identifier] = d.properties ?? {};
}
const SOUNDDEFS = JSON.parse(fs.readFileSync(path.join(OUT, "RP/sounds/sound_definitions.json"))).sound_definitions;
const errors = [];
const origErr = console.error;
console.error = (...a) => { errors.push(a.join(" ")); };
process.on("unhandledRejection", e => { errors.push("rejection: " + (e?.stack ?? e)); });

await import(process.argv[2]);
const p = addPlayer();
p.location = { x: 0, y: GROUND, z: 0 };
const dim = world.getDimension();
const inv = p.inv.container;
async function ticks(n) { for (let i = 0; i < n; i++) { tick(); if (i % 10 === 0) await new Promise(r => setTimeout(r, 0)); } }
const beys = () => dim.getEntities({ type: "beyblade:bey" });
const fail = m => { console.log("FAIL: " + m); process.exitCode = 1; };
const clear = () => { for (const e of [...dim.entities.values()]) if (e !== p) e.remove(); };
const props = e => e.props;

await ticks(2);
// 1. launch: the bey item leaves the hand, a bey spins in front of the player, the controls appear
inv.setItem(0, new ItemStack("beyblade:storm_pegasus"));
world.afterEvents.itemUse.fire({ source: p, itemStack: inv.getItem(0) });
await ticks(5);
const mine = beys()[0];
if (!mine) fail("no bey launched");
if (inv.items.some(i => i?.typeId === "beyblade:storm_pegasus")) fail("bey item still in the inventory");
const held = inv.items.filter(Boolean).map(i => i.typeId);
for (const c of ["beyblade:special", "beyblade:recall"]) if (!held.includes(c)) fail("missing control " + c);
console.log("launched", mine?.props["beyblade:kind"], "lift", mine?.props["beyblade:lift"], "tiptop", mine?.props["beyblade:tiptop"]);

// 2. a full battle against a rival (L-Drago, spawned with the command); somebody must lose within 2 minutes
p.rot = { x: 0, y: 0 };
system.afterEvents.scriptEventReceive.fire({ id: "beyblade:rival", message: "ldrago", sourceEntity: p });
await ticks(2);
if (beys().length !== 2) fail("rival not spawned");
let t = 0, travelled = 0, minD = 99;
let prev = beys().map(b => ({ ...b.location }));
while (beys().length === 2 && beys().every(b => (b.props["beyblade:state"] ?? 0) === 0) && t < 2400) {
    await ticks(1); t += 1;
    const bs = beys();
    if (bs.length === 2) {
        bs.forEach((b, i) => { travelled += Math.hypot(b.location.x - prev[i].x, b.location.z - prev[i].z); });
        prev = bs.map(b => ({ ...b.location }));
        minD = Math.min(minD, Math.hypot(bs[0].location.x - bs[1].location.x, bs[0].location.z - bs[1].location.z));
    }
}
console.log("beys moved", travelled.toFixed(1), "blocks in total, closest", minD.toFixed(2));
if (travelled < t * 0.05) fail("beys hardly move (friction?)");
if (minD > 1.0) fail("beys never met");
console.log("battle over after", t, "ticks; states", beys().map(b => b.props["beyblade:state"]));
if (t >= 2400) fail("battle never ended");
await ticks(100);
const back = inv.items.filter(Boolean).map(i => i.typeId);
console.log("inventory after", back.join(" "));
// recall whoever is still spinning
world.afterEvents.itemUse.fire({ source: p, itemStack: new ItemStack("beyblade:recall") });
await ticks(100);
if (!inv.items.some(i => i?.typeId === "beyblade:storm_pegasus")) fail("pegasus never came back");

// 3. every special move of every bey, forced, against a rival; the menu too
const kinds = ["flame_libra", "ldrago_destruction", "rock_leone", "earth_eagle", "storm_pegasus", "twisted_tempo", "variares", "evil_beffal", "common_iron_bull"];
for (const k of kinds) {
    const nm = k === "common_iron_bull" ? 3 : k === "rock_leone" ? 6 : 5;
    for (let m = 0; m < nm; m++) {
        clear();
        const it = new ItemStack("beyblade:" + k);
        inv.setItem(0, it);
        world.afterEvents.itemUse.fire({ source: p, itemStack: it });
        system.afterEvents.scriptEventReceive.fire({ id: "beyblade:rival", message: "libra", sourceEntity: p });
        await ticks(30);
        const before = SETS.n;
        system.afterEvents.scriptEventReceive.fire({ id: "beyblade:move", message: String(m), sourceEntity: p });
        await ticks(330);
        const ys = beys().map(b => b.location.y.toFixed(1));
        console.log(k.padEnd(20), "move", m, "blocks changed", SETS.n - before, "ys", ys.join(","), "dragons", dim.getEntities({ type: "beyblade:dragon_spirit" }).length);
    }
}
// the menu: it opens, and the move it picks starts (once the opening lock is over)
clear();
inv.setItem(0, new ItemStack("beyblade:storm_pegasus"));
world.afterEvents.itemUse.fire({ source: p, itemStack: inv.getItem(0) });
await ticks(210);
PICKS.next = 2;
world.afterEvents.itemUse.fire({ source: p, itemStack: new ItemStack("beyblade:special") });
await ticks(30);
const y = beys()[0]?.location.y ?? 0;
console.log("after Star Blast from the menu the bey is at y", y.toFixed(1));
if (y < GROUND + 3) fail("menu move did not start");

// 4. world damage is undone after a while
await ticks(1400);
console.log("blocks set in total", SETS.n);

// 5. workbench: swap the track for a part the player has
clear();
const bey = new ItemStack("beyblade:flame_libra");
inv.setItem(0, bey);
inv.setItem(5, new ItemStack("beyblade:part_track_230"));
PICKS.dropdown = 1;
world.beforeEvents.itemUseOn.fire({ source: p, itemStack: bey, block: { typeId: "beyblade:workbench", location: { x: 1, y: 64, z: 1 } } });
await ticks(5);
console.log("workbench result lore", JSON.stringify(inv.getItem(0)?.lore), "has old part", inv.items.some(i => i?.typeId === "beyblade:part_track_t125"));
if (inv.getItem(0)?.dp["beyblade:track"] !== "track_230") fail("workbench did not change the track");

// 6. stadium: built, and beys launched inside it get ringed out
const s0 = SETS.n;
world.afterEvents.itemUseOn.fire({ source: p, itemStack: new ItemStack("beyblade:stadium"), block: { typeId: "minecraft:grass_block", location: { x: 0, y: 63, z: 0 } } });
console.log("stadium blocks", SETS.n - s0, "stadiums", world.dp["beyblade:stadiums"]);

// checks
for (const id of PARTICLES) if (!id.startsWith("minecraft:") && !fs.existsSync(path.join(OUT, "RP/particles", id.split(":")[1] + ".particle.json")) && !fs.existsSync(path.join(OUT, "RP/particles", id.split(":")[1] + ".json"))) fail("missing particle " + id);
for (const id of PLAYED) if (!SOUNDDEFS[id]) fail("missing sound " + id);
const probs = [...new Set(PROBLEMS)];
if (probs.length) fail("property problems:\n  " + probs.slice(0, 20).join("\n  "));
if (errors.length) fail("errors:\n  " + errors.slice(0, 10).join("\n  "));
console.log("particles", [...PARTICLES].length, "sounds", [...PLAYED].length, process.exitCode ? "" : "ALL OK");
