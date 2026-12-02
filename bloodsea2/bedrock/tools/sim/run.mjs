// Plays Blood Sea II's whole story in the stand-in world, the way a player does it (taps on the radio, the cans, the
// lamps, Elias, the heart), to the ending asked for. Prints every warning the script makes and fails on any error.
import { world, system, tick, addPlayer, LOG, SOUNDS, STRUCTS, onStructure, setBlock } from "./mc-server.mjs";
import fs from "fs";

const D = JSON.parse(fs.readFileSync(new URL("./places.json", import.meta.url)));
const NS = "bloodsea2";
const warnings = [];
console.warn = (...a) => { warnings.push(a.join(" ")); };
await import(process.argv[2]);
const ending = process.argv[3] || "shore";

const p = addPlayer();
const W = () => JSON.parse(world._dp[`${NS}:world`] || "{}");
const P = () => JSON.parse(p.dp[`${NS}:p`] || "{}");
const at = (q) => ({ x: q.x + W().ox, y: q.y, z: q.z + W().oz });
// a structure set down puts its story blocks where the Java world had them
onStructure((id) => {
    const w = W();
    const t = [...D.tiles, ...D.stomach].find(t => t.id === id);
    const inside = (q) => q.x >= t.x && q.x < t.x + t.w && q.z >= t.z && q.z < t.z + t.d;
    for (const o of D.places.oil) if (inside(o)) setBlock(o.x + w.ox, o.y, o.z + w.oz, `${NS}:oil_can`);
    for (const [k, l] of Object.entries(D.places.lamps)) if (inside(l)) setBlock(l.x + w.ox, l.y, l.z + w.oz, `${NS}:lamp`);
    if (inside(D.places.radio)) setBlock(D.places.radio.x + w.ox, D.places.radio.y, D.places.radio.z + w.oz, `${NS}:radio`);
});
async function ticks(n) { for (let i = 0; i < n; i++) { tick(); if (i % 10 === 0) await new Promise(r => setTimeout(r, 0)); } }
async function until(cond, max, what) {
    for (let i = 0; i < max; i++) { if (cond()) return true; await ticks(20); }
    throw new Error(`stuck waiting for ${what}; stage=${W().stage} placed=${Object.keys(W().placed || {}).length} at ${JSON.stringify(p.location)}`);
}
const use = (q, typeId) => world.afterEvents.playerInteractWithBlock.fire({ player: p, block: { typeId, location: at(q) } });
const tp = (q) => { p.location = { ...at(q) }; };

world.afterEvents.playerSpawn.fire({ player: p, initialSpawn: true });
await until(() => W().stage === "wake", 50, "start");
await until(() => W().placed && D.tiles.filter(t => t.id.includes(":wreck_")).every(t => W().placed[t.id]), 600, "wreck isle down");
await until(() => Math.abs(p.location.y - D.SEA_Y) < 30 && !p.effects.blindness, 100, "landing on the beach");
console.log("landed at", JSON.stringify(p.location), "items:", p.inv.container.items.filter(Boolean).map(i => i.typeId).join(","));
tp(D.places.radio); use(D.places.radio, `${NS}:radio`);
await until(() => W().obj === "oil", 200, "Anna's first call");
for (const isle of ["wreck", "bone", "reef", "eye"]) {
    tp({ x: D.places.isles[isle].x, y: D.places.isles[isle].g + 1, z: D.places.isles[isle].z });
    await until(() => D.tiles.filter(t => t.id.includes(`:${isle}_`)).every(t => W().placed[t.id]), 900, isle + " down");
    for (const o of D.places.oil.filter(o => o.isle === isle)) { tp(o); use(o, `${NS}:oil_can`); await ticks(10); }
    if ((W().oil[isle] || 0) !== 3) throw new Error("oil on " + isle + ": " + W().oil[isle]);
    tp(D.places.lamps[isle]); use(D.places.lamps[isle], `${NS}:lamp`);
    await until(() => W().lit[isle], 20, isle + " lit");
    console.log("lit", isle, "stage", W().stage);
    await ticks(600);
}
await until(() => W().stage === "deep", 50, "deep");
await until(() => W().obj === "deep", 400, "the deep's objective");
const beams = world.getDimension().getEntities({ type: `${NS}:beam` });
console.log("beams:", beams.length, beams.map(b => b.props[`${NS}:anim`] + "@" + Math.round(b.rot.y)).join(" "));
tp({ x: D.places.deep.x, y: D.SEA_Y + 1, z: D.places.deep.z - 40 });
await until(() => W().stage === "stomach", 600, "swallowed");
console.log("in the stomach at", JSON.stringify(p.location));
const elias = world.getDimension().getEntities({ type: `${NS}:elias` })[0];
if (!elias) throw new Error("no Elias");
tp(D.places.room); world.afterEvents.dataDrivenEntityTrigger.fire({ entity: elias, eventId: `${NS}:spoken` });
if (W().elias !== 1) throw new Error("Elias did not answer");
if (ending === "shore") {
    const slot = p.inv.container.items.findIndex(i => i?.typeId === `${NS}:flame`);
    if (slot < 0) throw new Error("no flame");
    p.selectedSlotIndex = slot;
    tp(D.places.heartFront); use(D.places.heart, `${NS}:heart_flesh`);
} else if (ending === "white") {
    tp(D.places.room); use(D.places.room, "minecraft:oak_stairs");
} else {
    world.afterEvents.playerSpawn.fire; // (keeps the import used)
    p.dp[`${NS}:p`] = JSON.stringify({ ...P(), blood: 100 });
    system.afterEvents.scriptEventReceive.fire({ sourceEntity: p, id: `${NS}:blood`, message: "100" });
    tp({ x: D.places.pool.x + 0.5, y: D.places.pool.y + 0.2, z: D.places.pool.z + 0.5 });
}
await until(() => W().stage === "done", 300, "the ending");
console.log("ENDING", W().ending, "stage", W().stage);
const bad = warnings.filter(w => !w.includes("placed ") && !w.includes("stage ->") && !w.includes("ending "));
console.log("structures loaded:", STRUCTS.length, " sounds:", SOUNDS.size, " warnings:", bad.length);
for (const w of bad.slice(0, 20)) console.log("  WARN", w);
process.exit(bad.length ? 1 : 0);
