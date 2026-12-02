// The story of the Red Shore, for Bedrock: the same as the Java mod's, everything happening in the world in front of
// the players, shared by everyone in it (one radio, one set of lighthouses, one Leviathan).
import { world, Player, Entity, Vector3, ItemStack, EntityInventoryComponent } from "@minecraft/server";
import { PLACES } from "./places.gen";
import { LINES } from "./lines.gen";
import {
    NS, SEA_Y, overworld, ws, saveWs, running, once, flag, at, rel, later, players, sfx, playTo, cmd, setAnim, act, ps, savePs,
    same, blockAt, isDay,
} from "./util";
import { ISLES, Isle, regionAt, queueIslands, queueStomach, stomachReady, islandsReady, groundNear, onBlood } from "./sea";
import { say, sayAll, card, cardAll, title, showObjective, welcome, endingCard, radioForm } from "./ui";
import { addBlood, blood, setBlood, drink } from "./blood";
import { spawnDrowned, watchers } from "./creatures";

function ticks(...keys: string[]): number { let t = 0; for (const k of keys) t += (LINES[k]?.[1] ?? 60) + 10; return t; }

/** lines one after another, to everyone */
function lines(gap: number, ...keys: string[]): void {
    let t = 0;
    for (const k of keys) { later(t + 1, () => sayAll(k)); t += (LINES[k]?.[1] ?? 60) + gap; }
}

/** Anna on the radio: the click and the static, then her voice */
function radio(...keys: string[]): void {
    for (const p of players()) playTo(p, "radio_on", 0.9, 1);
    later(14, () => lines(10, ...keys));
}

function obj(key: string, arg = ""): void {
    const w = ws();
    w.obj = key; w.objArg = arg;
    saveWs();
    for (const p of players()) showObjective(p);
}

function stage(s: string): void { ws().stage = s; saveWs(); console.warn(`[bloodsea2] stage -> ${s}`); }

// ================================================================== the beginning
export function start(): void {
    const w = ws();
    if (w.stage !== "") return;
    const sp = world.getDefaultSpawnLocation();
    w.ox = Math.floor(sp.x / 16) * 16;
    w.oz = Math.floor(sp.z / 16) * 16 + 2048;      // well away from where the world began
    stage("wake");
    queueIslands();
    try { world.setTimeOfDay(23200); } catch { /* */ }
    obj("wake");
    for (const p of players()) arrive(p);
}

/** a player comes into the story: held in the dark over the sea until Wreck Isle is down, then on its beach */
export function arrive(p: Player): void {
    welcome(p, () => {
        title(p, { translate: "bs2.wake.title" }, { translate: "bs2.wake.sub" });
        const hold = at({ x: -3.5, y: SEA_Y + 40, z: 26.5 });
        try { p.teleport(hold); } catch { /* */ }
        try { p.addEffect("slow_falling", 200000, { showParticles: false }); p.addEffect("blindness", 200000, { showParticles: false }); } catch { /* */ }
        const wait = (n: number) => {
            if (!p.isValid()) return;
            if (!islandsReady("wreck") && n < 400) {
                try { p.teleport(hold); } catch { /* */ }
                later(20, () => wait(n + 1));
                return;
            }
            land(p);
        };
        wait(0);
    });
}

function land(p: Player): void {
    const i = players().indexOf(p);
    const spot = groundNear(at({ x: -3.5 + (i % 4) * 2.2, y: SEA_Y + 40, z: 26.5 - Math.floor(i / 4) * 2 }));
    try { p.teleport(spot, { rotation: { x: 10, y: 150 } }); } catch { /* */ }
    try { p.removeEffect("slow_falling"); p.removeEffect("blindness"); } catch { /* */ }
    cmd(p, `spawnpoint @s ${Math.floor(spot.x)} ${Math.floor(spot.y)} ${Math.floor(spot.z)}`);
    cmd(p, "camera @s fade time 0.1 2.5 3 color 0 0 0");
    try { p.addEffect("nausea", 120, { showParticles: false }); p.addEffect("slowness", 140, { amplifier: 2, showParticles: false }); } catch { /* */ }
    give(p, `${NS}:radio_item`, 1);
    give(p, "minecraft:bread", 4);
    pip();
    if (ws().stage === "wake" && !flag("woke")) {
        once("woke");
        later(120, () => lines(20, "w.1", "w.2"));
        later(120 + ticks("w.1", "w.2") + 30, () => { if (!flag("radio")) { sayAll("w.3"); obj("radio"); } });
    } else later(60, () => { say(p, "w.join"); showObjective(p); });
    // the app this is brought to you by, once, quietly, in the chat
    later(900, () => {
        const s = ps(p);
        if (s.app || !p.isValid()) return;
        s.app = true; savePs(p);
        try { p.sendMessage({ rawtext: [{ text: "§7" }, { translate: "bs2.app.by" }, { text: " §eplay.google.com/store/apps/details?id=com.kyvix.photoeditor" }] }); } catch { /* */ }
    });
}

function give(p: Player, item: string, n: number): void {
    try { (p.getComponent("minecraft:inventory") as EntityInventoryComponent).container?.addItem(new ItemStack(item, n)); } catch { /* */ }
}

function pip(): Entity | undefined {
    const dim = overworld();
    const found = dim.getEntities({ type: `${NS}:pip` })[0];
    if (found) return found;
    try { return dim.spawnEntity(`${NS}:pip`, groundNear(at({ x: -8.5, y: SEA_Y + 20, z: 33.5 }))); } catch { return undefined; }
}

// ================================================================== the things the players touch
export function useBlock(p: Player, b: { typeId: string; location: Vector3 }): void {
    if (!running()) return;
    const t = b.typeId;
    if (t === `${NS}:radio`) return onRadio(p);
    if (t === `${NS}:oil_can`) return onOil(p, b.location);
    if (t === `${NS}:lamp`) return onLamp(p, b.location);
    if (t === `${NS}:water_tank`) return drink(p);
    if (t === `${NS}:heart_flesh` && ws().stage === "stomach") {
        const held = (p.getComponent("minecraft:inventory") as EntityInventoryComponent).container?.getItem(p.selectedSlotIndex);
        if (held?.typeId === `${NS}:flame`) ending("shore", p);
        else { sfx(p.dimension, "lev_heartbeat", b.location, 3, 1.2); try { p.onScreenDisplay.setActionBar({ translate: "bs2.bar.heart" }); } catch { /* */ } }
        return;
    }
    if (ws().stage === "stomach" && same(b.location, at(PLACES.room))) return ending("white", p);
}

function onRadio(p: Player): void {
    if (once("radio")) {
        const keys = ["a.1", "a.2", "a.3", "a.4", "a.5", "a.6", "a.7"];
        radio(...keys);
        later(ticks(...keys) + 20, () => {
            if (ws().stage === "wake" && !ws().lit.wreck) obj("oil", `§e${ws().oil.wreck ?? 0}/3`);
            for (const q of players()) { give(q, `${NS}:flare`, 3); card(q, "lighthouse"); }
            later(320, () => cardAll("flare"));
        });
        return;
    }
    const w = ws();
    const n = ISLES.filter(i => w.lit[i]).length;
    const k = w.stage === "wake" ? "r.wake" : w.stage === "lights" ? `r.lights${Math.min(3, n)}` : w.stage === "deep" ? "r.deep" : "r.static";
    if (once("radio_" + Math.floor(Date.now() / 15000))) radio(k);
}

function onOil(p: Player, pos: Vector3): void {
    const r = rel(pos);
    const o = PLACES.oil.find(c => c.x === Math.floor(r.x) && c.z === Math.floor(r.z));
    cmd(overworld(), `setblock ${Math.floor(pos.x)} ${Math.floor(pos.y)} ${Math.floor(pos.z)} air`);
    sfx(p.dimension, "blood_splash", pos, 0.8, 1.4);
    if (!o) return;
    const w = ws();
    const key = `${o.x},${o.z}`;
    if (w.taken[key]) return;
    w.taken[key] = true;
    w.oil[o.isle] = (w.oil[o.isle] ?? 0) + 1;
    saveWs();
    const n = w.oil[o.isle];
    for (const q of players()) { try { q.sendMessage({ translate: `hud.${NS}.oil`, with: [p.name, String(n)] }); } catch { /* */ } }
    if (n >= 3) { sayAll("t.oil3"); obj("lamp", `isle.${o.isle}`); }
    else refreshObj();
}

function onLamp(p: Player, pos: Vector3): void {
    const r = rel(pos);
    const isle = ISLES.find(i => Math.abs(PLACES.lamps[i].x - Math.floor(r.x)) <= 1 && Math.abs(PLACES.lamps[i].z - Math.floor(r.z)) <= 1);
    if (!isle || ws().lit[isle]) return;
    if (!flag("radio")) { say(p, "t.lamp_cold"); return; }
    if ((ws().oil[isle] ?? 0) < 3) { try { p.onScreenDisplay.setActionBar({ translate: "bs2.bar.need_oil", with: [String(ws().oil[isle] ?? 0)] }); } catch { /* */ } return; }
    light(isle);
}

// ================================================================== the lamps and their beams
function light(isle: Isle): void {
    const w = ws();
    w.lit[isle] = true;
    saveWs();
    const lp = at(PLACES.lamps[isle]);
    const dim = overworld();
    cmd(dim, `setblock ${lp.x} ${lp.y} ${lp.z} ${NS}:lamp ["${NS}:lit"=true]`);
    sfx(dim, "lamp_light", lp, 3, 1);
    beam(isle);
    const n = ISLES.filter(i => w.lit[i]).length;
    for (const p of players()) {
        title(p, { translate: "bs2.title.lit", with: [String(n), "4"] }, { translate: `isle.${isle}` });
        addBlood(p, -10);
    }
    if (isle === "wreck" && w.stage === "wake") {
        stage("lights");
        const keys = ["l.1", "l.2", "l.3", "l.4", "l.5"];
        later(80, () => radio(...keys));
        later(80 + ticks(...keys) + 30, () => { refreshObj(); raftAtWreck(); cardAll("raft"); });
        return;
    }
    if (n >= 4) { later(100, deep); return; }
    later(80, () => { radio(`l.lit${Math.min(3, n)}`); refreshObj(); });
}

function beam(isle: Isle): Entity | undefined {
    const dim = overworld();
    const lp = at(PLACES.lamps[isle]);
    for (const e of dim.getEntities({ type: `${NS}:beam`, location: lp, maxDistance: 3 })) return e;
    try { const e = dim.spawnEntity(`${NS}:beam`, { x: lp.x + 0.5, y: lp.y + 0.5, z: lp.z + 0.5 }); e.addTag(isle); return e; } catch { return undefined; }
}

/** all four lit: the beams stop sweeping and bend toward the Deep */
function crossBeams(): void {
    const deepAt = at(PLACES.deep);
    for (const i of ISLES) {
        const e = beam(i);
        if (!e) continue;
        setAnim(e, "hold");
        const dx = deepAt.x - e.location.x, dz = deepAt.z - e.location.z;
        try { e.setRotation({ x: 0, y: -Math.atan2(dx, dz) * 180 / Math.PI }); } catch { /* */ }
    }
}

function refreshObj(): void {
    const w = ws();
    if (w.stage === "wake") { obj("oil", `§e${w.oil.wreck ?? 0}/3`); return; }
    if (w.stage !== "lights") return;
    obj("lights", (["bone", "reef", "eye"] as Isle[]).map(i => w.lit[i] ? "§a✔" : `§e${w.oil[i] ?? 0}/3`).join("|"));
}

function raftAtWreck(): void {
    const dim = overworld();
    const p = at({ x: -6.5, y: SEA_Y, z: 52.5 });
    if (dim.getEntities({ type: `${NS}:raft`, location: p, maxDistance: 40 }).length) return;
    try { dim.spawnEntity(`${NS}:raft`, { x: p.x, y: SEA_Y + 0.7, z: p.z }); } catch { /* */ }
}

// ================================================================== the Deep
function deep(): void {
    stage("deep");
    crossBeams();
    queueStomach();
    for (const p of players()) give(p, `${NS}:flame`, 1);
    radio("d.1", "d.2", "d.3");
    const t = ticks("d.1", "d.2", "d.3") + 40;
    later(t, () => { for (const p of players()) playTo(p, "radio_on", 1, 0.7); later(20, () => sayAll("d.elias")); });
    later(t + 150, () => radio("d.4", "d.5", "d.6"));
    later(t + 150 + ticks("d.4", "d.5", "d.6") + 20, () => { obj("deep"); cardAll("flame"); });
}

function rise(): void {
    stage("rising");
    const dim = overworld();
    for (const p of players()) {
        cmd(p, "camera @s shake add 0.6 12 positional");
        try { p.addEffect("darkness", 260, { showParticles: false }); } catch { /* */ }
        say(p, "s.1");
    }
    later(60, () => {
        const deepAt = at(PLACES.deep);
        const near = players().sort((a, b) => Math.hypot(a.location.x - deepAt.x, a.location.z - deepAt.z) - Math.hypot(b.location.x - deepAt.x, b.location.z - deepAt.z))[0];
        if (!near) return;
        const v = near.getViewDirection();
        const vl = Math.hypot(v.x, v.z) || 1;
        const pos = { x: near.location.x + v.x / vl * 26, y: SEA_Y, z: near.location.z + v.z / vl * 26 };
        let lev: Entity | undefined;
        try { lev = dim.spawnEntity(`${NS}:leviathan`, pos); lev.addTag("scripted"); lev.setRotation({ x: 0, y: Math.atan2(near.location.z - pos.z, near.location.x - pos.x) * 180 / Math.PI - 90 }); } catch { /* */ }
        setAnim(lev, "rise");
        sfx(dim, "lev_rise", pos, 10, 0.8);
        later(110, () => { setAnim(lev, "roar"); sfx(dim, "lev_roar", pos, 12, 0.8); sayAll("s.2"); });
        later(200, () => { setAnim(lev, "bite"); sfx(dim, "lev_bite", pos, 12, 0.7); });
        later(218, () => { for (const p of players()) { cmd(p, "camera @s fade time 0.15 10 3 color 0 0 0"); playTo(p, "swallow", 2, 1); } });
        later(240, () => { try { lev?.remove(); } catch { /* */ } });
        later(260, enterStomach);
    });
}

// ================================================================== the stomach
let stomachT = 0;

function enterStomach(): void {
    if (!stomachReady()) { later(20, enterStomach); return; }
    stage("stomach");
    stomachT = 0;
    for (const p of players()) inStomach(p);
    const dim = overworld();
    const room = at(PLACES.room);
    // Pip runs ahead to the white room and lies on the bed; Elias is in his chair, as he has always been
    const c = pip();
    if (c) { try { c.teleport({ x: room.x - 1.5, y: room.y + 0.6, z: room.z - 2.5 }); setAnim(c, "sleep"); c.addTag("scripted"); } catch { /* */ } }
    try {
        const e = dim.spawnEntity(`${NS}:elias`, { x: room.x + 0.5, y: room.y + 0.8, z: room.z - 1.5 });
        e.setRotation({ x: 0, y: 90 });
        setAnim(e, "sit");
    } catch { /* */ }
    const l = at(PLACES.landing);
    for (let k = 0; k < 3; k++) spawnDrowned(l.x + 52 + k * 4, l.y, l.z + (k - 1) * 5, k * 120, true);
    obj("stomach");
    later(80, () => lines(20, "m.1", "m.2"));
    later(400, () => cardAll("stomach"));
}

export function inStomach(p: Player): void {
    const l = at(PLACES.landing);
    try { p.teleport({ x: l.x + Math.random() * 2, y: l.y + 0.2, z: l.z + 0.5 }, { rotation: { x: 20, y: -90 } }); } catch { /* */ }
    cmd(p, `spawnpoint @s ${Math.floor(l.x)} ${Math.floor(l.y)} ${Math.floor(l.z)}`);
    cmd(p, "camera @s fade time 0.1 2 4 color 0 0 0");
    try { p.addEffect("nausea", 160, { showParticles: false }); } catch { /* */ }
    cmd(p, `fog @s push ${NS}:fog_close ${NS}_stomach`);
}

function stomachSecond(): void {
    stomachT++;
    const dim = overworld();
    const l = rel(at(PLACES.landing)), room = PLACES.room, heart = PLACES.heart, pool = PLACES.pool;
    // the wave of digestion: after a minute it walks up the gullet, as far as the white room's passage
    const wave = Math.min(room.x - 6 - l.x, (stomachT - 60) * 1.0);
    if (stomachT % 45 === 0) for (const p of players()) { cmd(p, "camera @s shake add 0.4 2 positional"); playTo(p, "stomach", 2, 0.75); }
    if (stomachT % 4 === 0) sfx(dim, "lev_heartbeat", at(heart), 3, 0.9);
    if (stomachT === 60) sayAll("m.wave");
    for (const p of players()) {
        const r = rel(p.location);
        const x = r.x - l.x;
        if (wave > 0 && x < wave) {
            try { p.applyDamage(3); } catch { /* */ }
            addBlood(p, 4);
            try { p.onScreenDisplay.setActionBar({ translate: "bs2.bar.acid" }); } catch { /* */ }
        }
        if (Math.abs(r.x - room.x) < 7 && r.z < room.z + 12 && once("white_room")) { sayAll("m.white"); sfx(dim, "monitor_beep", at(room), 1.5, 1); }
        if (r.x > heart.x - 20 && once("heart")) { sayAll("m.heart"); later((LINES["m.heart"]?.[1] ?? 60) + 20, () => cardAll("end")); }
        if (Math.abs(r.x - pool.x - 0.5) < 3.2 && Math.abs(r.z - pool.z - 0.5) < 3.2 && r.y < pool.y + 1.2) {
            if (blood(p) >= 100) ending("tide", p);
            else { try { p.applyDamage(2); p.onScreenDisplay.setActionBar({ translate: "bs2.bar.pool", with: [String(Math.round(blood(p)))] }); } catch { /* */ } }
        }
    }
    if (stomachT % 2 === 0) sfx(dim, "monitor_beep", at(room), 0.7, 1);
}

/** speaking to Elias */
export function talkElias(p: Player): void {
    const w = ws();
    const n = w.elias ?? 0;
    w.elias = n + 1;
    saveWs();
    const k = n === 0 ? "e.1" : n === 1 ? "e.2" : n === 2 ? "e.3" : "e.4";
    sayAll(k);
    if (n === 0) later((LINES[k]?.[1] ?? 60) + 30, () => cardAll("elias"));
}

// ================================================================== the endings
function ending(id: string, by: Player): void {
    if (!once("ended")) return;
    const w = ws();
    w.ending = id;
    stage("ending");
    console.warn(`[bloodsea2] ending ${id} by ${by.name}`);
    const rgb = id === "tide" ? "90 0 0" : "240 240 235";
    for (const p of players()) {
        if (id === "shore") { cmd(p, "camera @s shake add 0.8 6 positional"); sfx(p.dimension, "lev_roar", p.location, 4, 0.6); say(p, "x.shore0"); }
        else if (id === "white") say(p, "x.white0");
        else { sfx(p.dimension, "tide_rise", p.location, 2, 0.8); say(p, "x.tide0"); }
        cmd(p, `camera @s fade time 5 6 2 color ${rgb}`);
    }
    later(130, () => {
        for (const p of players()) {
            cmd(p, `fog @s remove ${NS}_stomach`);
            const sp = world.getDefaultSpawnLocation();
            try {
                const y = p.dimension.getTopmostBlock({ x: sp.x, z: sp.z })?.location.y ?? 80;
                p.teleport({ x: sp.x + 0.5, y: y + 1, z: sp.z + 0.5 });
            } catch { /* */ }
            cmd(p, `spawnpoint @s ${Math.floor(sp.x)} ${Math.floor(sp.y)} ${Math.floor(sp.z)}`);
            if (id === "shore") try { world.setTimeOfDay(23300); } catch { /* */ }
            const s = ps(p);
            s.endings = s.endings ?? {};
            s.endings[id] = true;
            savePs(p);
            later(60, () => endingCard(p, id, Object.keys(s.endings!).length, () => {
                if (id === "shore") { playTo(p, "radio_on", 1, 1); later(30, () => say(p, "x.shore_after")); }
            }));
        }
        stage("done");
    });
}

// ================================================================== once a second
export function storySecond(): void {
    const w = ws();
    if (!running()) return;
    const dim = overworld();
    // the radio on the wreck, crackling, until someone answers
    if (w.stage === "wake" && !flag("radio") && Math.floor(Date.now() / 1000) % 12 === 0) sfx(dim, "radio_static", at(PLACES.radio), 2.5, 1);
    // the oil cans glint for whoever is near
    if (w.stage === "wake" || w.stage === "lights") for (const o of PLACES.oil) {
        if (w.taken[`${o.x},${o.z}`]) continue;
        const q = at(o);
        if (players().some(p => Math.hypot(p.location.x - q.x, p.location.z - q.z) < 40) && Math.random() < 0.5)
            try { dim.spawnParticle(`${NS}:glint`, { x: q.x + 0.5, y: q.y + 0.9, z: q.z + 0.5 }); } catch { /* */ }
    }
    for (const p of players()) {
        if (p.location.y < SEA_Y - 140 && w.stage !== "stomach" && w.stage !== "ending") continue;
        const reg = regionAt(p.location);
        // a first visit to an island: what lives there and its one rule
        if ((w.stage === "lights" || w.stage === "deep") && reg !== "open" && reg !== "deep" && reg !== "wreck" && once("arrive_" + reg)) {
            radio("i." + reg);
            later(ticks("i." + reg) + 30, () => cardAll(reg));
        }
        if (w.stage === "deep") {
            const d = Math.hypot(p.location.x - at(PLACES.deep).x, p.location.z - at(PLACES.deep).z);
            if (d < 70 && once("rise")) rise();
            else if (d < 160 && Math.random() < 0.33) { cmd(p, "camera @s shake add 0.25 1 positional"); sfx(dim, "lev_heartbeat", { x: p.location.x, y: p.location.y - 10, z: p.location.z }, 2, 0.6); }
        }
        // omens now and then
        if ((w.stage === "lights" || w.stage === "deep") && Math.random() < 1 / 150) {
            const k = Math.floor(Math.random() * 4);
            if (k === 0) { sfx(dim, "omen_bell", { x: p.location.x + 60, y: p.location.y, z: p.location.z }, 7, 0.95); later(50, () => say(p, "omen.bell")); }
            else if (k === 1) { playTo(p, "whisper", 1.2, 0.8); later(10, () => say(p, "omen.whisper")); }
            else if (k === 2 && regionAt(p.location) !== "open") { watchers(p); later(60, () => say(p, "omen.watchers")); }
            else { sfx(dim, "omen_moan", { x: p.location.x, y: p.location.y - 10, z: p.location.z }, 5, 0.9); cmd(p, "camera @s shake add 0.3 3 positional"); }
        }
    }
    if (w.stage === "stomach") stomachSecond();
}

/** the radio in your hand: what now (and on an island still dark, where its oil is) */
export function radioItem(p: Player): void {
    const reg = regionAt(p.location);
    const hint = (reg === "wreck" || reg === "bone" || reg === "reef" || reg === "eye") && !ws().lit[reg] ? `obj.bs2.hint.${reg}` : undefined;
    radioForm(p, hint);
}

/** someone joins (or the world is new) */
export function onJoin(p: Player): void {
    const w = ws();
    if (w.stage === "") { later(60, start); return; }
    if (!running()) return;
    if (w.stage === "stomach") later(40, () => inStomach(p));
    else if (p.location.y < SEA_Y - 60) later(40, () => arrive(p));
    else later(40, () => showObjective(p));
    for (const i of ISLES) if (w.lit[i]) beam(i);
}

/** dying out here: back on the beach (or in the gullet) */
export function onRespawn(p: Player): void {
    if (!running()) return;
    later(20, () => {
        if (ws().stage === "stomach") return;
        if (p.location.y < SEA_Y - 60) land(p);
        say(p, "t.died");
    });
}

/** /scriptevent bloodsea2:stage <name>: development */
export function jump(p: Player, s: string): void {
    const w = ws();
    if (!running()) start();
    if (s === "lights") { w.flags.radio = true; w.oil.wreck = 3; saveWs(); light("wreck"); }
    if (s === "deep") { w.flags.radio = true; for (const i of ISLES) { w.oil[i] = 3; if (!w.lit[i]) { w.lit[i] = true; const lp = at(PLACES.lamps[i]); cmd(overworld(), `setblock ${lp.x} ${lp.y} ${lp.z} ${NS}:lamp ["${NS}:lit"=true]`); beam(i); } } saveWs(); stage("lights"); deep(); }
    if (s === "rise" && w.stage === "deep" && once("rise")) rise();
    if (s.startsWith("blood")) setBlood(p, Number(s.slice(5)) || 0);
    void onBlood; void isDay; void blockAt; void act;
}
