// Blood Sea II for Bedrock: the wiring. The clocks, the events, the story.
import { world, system, Player, Entity } from "@minecraft/server";
import { tickClock, ws, running, players, NS, setAnim, isDay } from "./util";
import { tickUi } from "./ui";
import { keepSea, tickTiles, regionAt, onBlood } from "./sea";
import { tickCreatures, tickEye, watcherSecond, direct, lightFlare, flareLeft, marked } from "./creatures";
import { bloodSecond, blood, setBlood } from "./blood";
import { storySecond, onJoin, onRespawn, useBlock, talkElias, jump, radioItem, start } from "./story";
import { title } from "./ui";

let ticks = 0;
const REGION = new Map<string, string>();

/** the action bar when nobody is talking: your Blood, the flare in your hand, being Marked */
function status(p: Player): any {
    if (!running() || p.location.y < 100) return undefined;
    const b = Math.round(blood(p));
    const col = b < 25 ? "§7" : b < 50 ? "§c" : b < 75 ? "§4" : "§4§l";
    const rows: any[] = [{ text: `${col}❤ ` }, { translate: "hud.bs2.blood" }, { text: ` ${b}§r` }];
    const f = flareLeft(p);
    if (f > 0) rows.push({ text: "   §6✦ " }, { translate: "hud.bs2.flare" }, { text: ` ${Math.ceil(f / 20)}` });
    if (marked(p)) rows.push({ text: "   §4" }, { translate: "hud.bs2.marked" });
    return { rawtext: rows };
}

system.runInterval(() => {
    ticks++;
    tickClock();
    tickUi(status);
    tickTiles();
    tickCreatures();
    tickEye();
    if (ticks % 20 === 0) {
        keepSea();
        try { storySecond(); } catch (e) { console.warn("[bloodsea2] story: " + e); }
        try { watcherSecond(); } catch (e) { console.warn("[bloodsea2] watcher: " + e); }
        for (const p of players()) {
            if (!running()) continue;
            try { bloodSecond(p); } catch (e) { console.warn("[bloodsea2] blood: " + e); }
            try { direct(p); } catch (e) { console.warn("[bloodsea2] creatures: " + e); }
            // the name of the island as you reach it
            const r = regionAt(p.location);
            if (p.location.y > 150 && REGION.get(p.id) !== r) {
                const was = REGION.get(p.id);
                REGION.set(p.id, r);
                if (was !== undefined && r !== "open") title(p, { rawtext: [{ text: "§c" }, { translate: `bs2.region.${r}` }] }, { translate: `bs2.region.${r}.sub` });
            }
        }
    }
    // the raft rows when it is rowed; Pip follows whoever is nearest
    if (ticks % 5 === 0) {
        const dim = world.getDimension("overworld");
        for (const r of dim.getEntities({ type: `${NS}:raft` })) { const v = r.getVelocity(); setAnim(r, Math.hypot(v.x, v.z) > 0.02 ? "row" : "idle"); }
        for (const c of dim.getEntities({ type: `${NS}:pip` })) pipTick(c);
    }
}, 1);

function pipTick(c: Entity): void {
    if (c.hasTag("scripted")) return;
    const p = c.dimension.getPlayers({ location: c.location, closest: 1, maxDistance: 64 })[0];
    if (!p) return;
    const ride = (p.getComponent("minecraft:riding") as any)?.entityRidingOn as Entity | undefined;
    const target = ride ?? p;
    const dx = target.location.x - c.location.x, dz = target.location.z - c.location.z, d = Math.hypot(dx, dz);
    if (d > 40) { try { c.teleport({ x: p.location.x - 1, y: p.location.y, z: p.location.z - 1 }); } catch { /* */ } return; }
    if (ride && d < 30) { try { c.teleport({ x: ride.location.x - 1.2, y: ride.location.y + 0.7, z: ride.location.z - 1.2 }); setAnim(c, "sit"); } catch { /* */ } return; }
    if (d > 3) {
        const s = Math.min(0.55, d - 2.5);
        try { c.teleport({ x: c.location.x + dx / d * s, y: target.location.y, z: c.location.z + dz / d * s }, { rotation: { x: 0, y: Math.atan2(dz, dx) * 180 / Math.PI - 90 } }); } catch { /* */ }
        setAnim(c, d > 8 ? "run" : "walk");
    } else setAnim(c, isDay() ? "sit" : "sleep");
}

world.afterEvents.playerSpawn.subscribe(ev => {
    if (ev.initialSpawn) onJoin(ev.player);
    else onRespawn(ev.player);
});

world.afterEvents.playerInteractWithBlock.subscribe(ev => {
    try { useBlock(ev.player, ev.block); } catch (e) { console.warn("[bloodsea2] use: " + e); }
});

world.afterEvents.itemUse.subscribe(ev => {
    const p = ev.source as Player;
    if (ev.itemStack.typeId === `${NS}:radio_item`) radioItem(p);
    if (ev.itemStack.typeId === `${NS}:flare`) {
        if (flareLeft(p) > 0) return;
        lightFlare(p);
        if (p.getGameMode() !== "creative") system.run(() => { try { p.runCommand(`clear @s ${NS}:flare 0 1`); } catch { /* */ } });
    }
});

world.afterEvents.dataDrivenEntityTrigger.subscribe(ev => {
    const e = ev.entity;
    if (ev.eventId === `${NS}:spoken`) {
        const p = e.dimension.getPlayers({ location: e.location, maxDistance: 8, closest: 1 })[0];
        if (p) talkElias(p);
    }
    if (ev.eventId === `${NS}:petted`) { try { e.dimension.playSound(`${NS}.pip_purr`, e.location); } catch { /* */ } }
});

// development and help: /scriptevent bloodsea2:<what> [arg]
system.afterEvents.scriptEventReceive.subscribe(ev => {
    const p = ev.sourceEntity as Player | undefined;
    if (!p || p.typeId !== "minecraft:player") return;
    switch (ev.id) {
        case `${NS}:start`: start(); break;
        case `${NS}:stage`: jump(p, ev.message.trim()); break;
        case `${NS}:blood`: setBlood(p, Number(ev.message) || 0); break;
        case `${NS}:where`: p.sendMessage(`${regionAt(p.location)} stage=${ws().stage} onBlood=${onBlood(p)}`); break;
    }
});
