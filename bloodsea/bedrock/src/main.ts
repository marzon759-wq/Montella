// Blood Sea for Bedrock: the wiring. Everything runs from here: the clocks, the events, the story.
import { world, system, Player, Entity } from "@minecraft/server";
import { tickClock, active, st, save, setAnim } from "./util";
import { defineCuts } from "./cuts.gen";
import { tickUi, showMap } from "./ui";
import { tickSessions, inCut, skipCut } from "./session";
import { keepSea, bloodTick, cratesTouch, haul, raftOf } from "./sea";
import { tickPips, onPetted, callPip } from "./pip";
import { tickCreatures, directCreatures, alertAll } from "./creatures";
import { tickWatcher, eye } from "./watcher";
import { tickMusic } from "./music";
import { tickOmens, forceOmen, tickRain, sweepGhosts } from "./omens";
import { tickRowing, startRow, stopRow, stroke } from "./rowing";
import { tickSurface, sweepSheets } from "./surface";
import { tickStory, onJoin, onRespawn, onCrate, onPet, jump, resetStory, start, firstPerson, giveControls } from "./story";

defineCuts();

let ticks = 0;

system.runInterval(() => {
    ticks++;
    tickClock();
    tickUi();
    tickSessions();
    tickPips();
    tickCreatures();
    tickWatcher(p => alertAll(p));
    tickRain();
    for (const p of world.getAllPlayers()) bloodTick(p, inCut(p));
    // the blood is laid a little at a time, often, so the game never stops to lay a lot of it at once
    if (ticks % 5 === 0) keepSea();
    tickRowing();
    tickSurface();
    if (ticks % 20 === 0) {
        tickMusic();
        for (const p of world.getAllPlayers()) {
            if (!active(p)) continue;
            const cut = inCut(p);
            try { tickStory(p); } catch (e) { console.warn("[bloodsea] story: " + e); }
            try { directCreatures(p, cut); } catch (e) { console.warn("[bloodsea] creatures: " + e); }
            try { tickOmens(p, cut); } catch (e) { console.warn("[bloodsea] omens: " + e); }
            if (!cut) cratesTouch(p, onCrate);
            if (!cut && st(p).eye_free && Math.random() < 1 / 150) eye(p, 160);
        }
    }
    if (ticks % 200 === 0) sweepGhosts();
    if (ticks === 40) sweepSheets();
    if (ticks % 600 === 20) { try { world.getDimension("overworld").runCommand("weather clear"); world.getDimension("overworld").runCommand("gamerule doweathercycle false"); } catch { /* */ } }
    // the raft rows when it is rowed
    if (ticks % 5 === 0) for (const p of world.getAllPlayers()) {
        const r = raftOf(p);
        if (!r) continue;
        const v = r.getVelocity();
        setAnim(r, Math.hypot(v.x, v.z) > 0.02 ? "row" : "idle");
    }
}, 1);

world.afterEvents.playerSpawn.subscribe(ev => {
    if (ev.initialSpawn) onJoin(ev.player);
    else onRespawn(ev.player);
});

// the touch controls
world.afterEvents.itemUse.subscribe(ev => {
    const p = ev.source as Player;
    switch (ev.itemStack.typeId) {
        case "bloodsea:sea_map": showMap(p); break;
        case "bloodsea:ctl_skip": skipCut(p); break;
        case "bloodsea:ctl_oar": {
            if (inCut(p)) break;
            const r = raftOf(p);
            if (!r) break;
            const rideable = r.getComponent("minecraft:rideable") as any;
            if (p.getComponent("minecraft:riding")) { try { rideable?.ejectRider(p); } catch { /* */ } }
            else if (Math.hypot(r.location.x - p.location.x, r.location.z - p.location.z) < 6) { try { rideable?.addRider(p); } catch { /* */ } }
            break;
        }
        case "bloodsea:ctl_pip": callPip(p, onPet); break;
        case "bloodsea:ctl_row": stroke(p); break;
    }
});

// the oar button, held
world.afterEvents.itemStartUse.subscribe(ev => { if (ev.itemStack?.typeId === "bloodsea:ctl_row") startRow(ev.source as Player); });
world.afterEvents.itemStopUse.subscribe(ev => { if (ev.itemStack?.typeId === "bloodsea:ctl_row") stopRow(ev.source as Player); });
world.afterEvents.itemReleaseUse.subscribe(ev => { if (ev.itemStack?.typeId === "bloodsea:ctl_row") stopRow(ev.source as Player); });

world.afterEvents.dataDrivenEntityTrigger.subscribe(ev => {
    const e: Entity = ev.entity;
    if (ev.eventId === "bloodsea:petted") onPetted(e, onPet);
    if (ev.eventId === "bloodsea:hauled") {
        const p = e.dimension.getPlayers({ location: e.location, maxDistance: 8, closest: 1 })[0];
        if (p) haul(p, e, onCrate);
    }
});

// development and help: /scriptevent bloodsea:<what> [arg]
system.afterEvents.scriptEventReceive.subscribe(ev => {
    const p = ev.sourceEntity as Player | undefined;
    if (!p || p.typeId !== "minecraft:player") return;
    switch (ev.id) {
        case "bloodsea:start": resetStory(p); start(p); break;
        case "bloodsea:stage": jump(p, ev.message.trim()); break;
        case "bloodsea:omen": forceOmen(p, ev.message.trim()); break;
        case "bloodsea:eye": eye(p, Number(ev.message) || 200); break;
        case "bloodsea:fp": firstPerson(p); break;
        case "bloodsea:controls": giveControls(p); break;
    }
});
