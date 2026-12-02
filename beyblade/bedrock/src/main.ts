import { Entity, EntityInventoryComponent, ItemStack, Player, system, world } from "@minecraft/server";
import { Bey, adopt, applyVel, beys, collide, kindByItem, recall, spawnBey, tickBey } from "./bey";
import { KINDS } from "./data.gen";
import { rivalTick, tickDragons, tickMove, useMove } from "./moves";
import { buildStadium, stadiumAt } from "./stadium";
import { playerBeys, showMoves, showWorkbench } from "./ui";
import { restoreSaved, savePending, tickRestore } from "./world";
import { add, mul, norm, v3 } from "./util";

/**
 * Beyblade for Bedrock. Use a bey item to launch it where you look; while it spins, the Special Move item opens the
 * move list and the Recall item calls it back. Rival beys come from the spawn egg. The workbench changes track and tip.
 */

const MAX_PER_PLAYER = 1;

function giveControls(p: Player) {
    const c = (p.getComponent("minecraft:inventory") as EntityInventoryComponent | undefined)?.container;
    if (!c) return;
    for (const id of ["beyblade:special", "beyblade:recall"]) {
        let has = false;
        for (let i = 0; i < c.size; i++) if (c.getItem(i)?.typeId === id) { has = true; break; }
        if (!has) c.addItem(new ItemStack(id, 1));
    }
}

function launch(p: Player, item: ItemStack) {
    const kind = kindByItem(item.typeId);
    if (!kind) return;
    for (const b of playerBeys(p).slice(0, Math.max(0, playerBeys(p).length - MAX_PER_PLAYER + 1))) recall(b);
    const track = (item.getDynamicProperty("beyblade:track") as string) || kind.stock[3];
    const tip = (item.getDynamicProperty("beyblade:tip") as string) || kind.stock[4];
    const dir = norm(p.getViewDirection());
    const at = add(p.getHeadLocation(), mul(v3(dir.x, 0, dir.z), 1.2));
    const b = spawnBey(p.dimension, v3(at.x, at.y - 0.6, at.z), kind.id, track, tip, p, v3(dir.x * 0.9, Math.max(0.05, dir.y * 0.5), dir.z * 0.9));
    if (!b) return;
    const s = stadiumAt(p.dimension.id, at) ?? stadiumAt(p.dimension.id, add(at, mul(dir, 4)));
    if (s) b.stadium = s;
    // the bey leaves the hand (it comes back when it stops or is recalled)
    if (p.getGameMode() !== "creative") {
        const c = (p.getComponent("minecraft:inventory") as EntityInventoryComponent).container!;
        const slot = p.selectedSlotIndex;
        const held = c.getItem(slot);
        if (held && held.typeId === item.typeId) {
            if (held.amount > 1) { held.amount--; c.setItem(slot, held); } else c.setItem(slot, undefined);
        }
    }
    giveControls(p);
}

world.afterEvents.itemUse.subscribe(ev => {
    const p = ev.source;
    const id = ev.itemStack.typeId;
    if (id === "beyblade:special") return showMoves(p);
    if (id === "beyblade:recall") { for (const b of playerBeys(p)) recall(b); return; }
    if ((benchTick.get(p.id) ?? -10) > system.currentTick - 5) return;
    if (kindByItem(id)) launch(p, ev.itemStack);
});

world.afterEvents.itemUseOn.subscribe(ev => {
    if (ev.itemStack.typeId !== "beyblade:stadium") return;
    const p = ev.source;
    buildStadium(p.dimension, add(ev.block.location, v3(0.5, 1, 0.5)));
    if (p.getGameMode() !== "creative") {
        const c = (p.getComponent("minecraft:inventory") as EntityInventoryComponent).container!;
        const held = c.getItem(p.selectedSlotIndex);
        if (held?.typeId === "beyblade:stadium") { if (held.amount > 1) { held.amount--; c.setItem(p.selectedSlotIndex, held); } else c.setItem(p.selectedSlotIndex, undefined); }
    }
});

// the workbench opens when it is used with any item (with the bey to change in hand)
const benchTick = new Map<string, number>();
world.beforeEvents.itemUseOn.subscribe(ev => {
    if (ev.block.typeId !== "beyblade:workbench") return;
    ev.cancel = true;
    const p = ev.source;
    if ((benchTick.get(p.id) ?? -10) > system.currentTick - 5) return;
    benchTick.set(p.id, system.currentTick);
    system.run(() => showWorkbench(p));
});

// commands for map makers and testing:  /scriptevent beyblade:rival pegasus   /scriptevent beyblade:move 2
system.afterEvents.scriptEventReceive.subscribe(ev => {
    const p = ev.sourceEntity as Player | undefined;
    if (!p || p.typeId !== "minecraft:player") return;
    if (ev.id === "beyblade:move") {
        const b = playerBeys(p)[0];
        if (b) useMove(b, Math.max(0, parseInt(ev.message) || 0), true);
    } else if (ev.id === "beyblade:rival") {
        const k = KINDS.find(x => x.id === ev.message.trim()) ?? KINDS[Math.floor(Math.random() * KINDS.length)];
        const d = norm(p.getViewDirection());
        const b = spawnBey(p.dimension, add(p.location, v3(d.x * 4, 0.3, d.z * 4)), k.id, k.stock[3], k.stock[4]);
        if (b) b.stadium = stadiumAt(p.dimension.id, b.e.location);
    }
});

// spawn eggs and beys loaded with the world become rivals / get their state back
const pending = new Set<Entity>();
world.afterEvents.entitySpawn.subscribe(ev => { if (ev.entity.typeId === "beyblade:bey") pending.add(ev.entity); });
world.afterEvents.entityLoad.subscribe(ev => { if (ev.entity.typeId === "beyblade:bey") pending.add(ev.entity); });

let started = false;
system.runInterval(() => {
    if (!started) {
        started = true;
        restoreSaved();
        for (const d of ["overworld", "nether", "the_end"]) {
            try { for (const e of world.getDimension(d).getEntities({ type: "beyblade:bey" })) pending.add(e); } catch { /* */ }
            try { for (const e of world.getDimension(d).getEntities({ type: "beyblade:dragon_spirit" })) e.remove(); } catch { /* */ }
        }
    }
    for (const e of pending) {
        if (e.isValid() && !beys.has(e.id)) {
            adopt(e);
            const b = beys.get(e.id);
            if (b && !b.ownerId) b.stadium = stadiumAt(e.dimension.id, e.location);
        }
    }
    pending.clear();
    const all: Bey[] = [];
    for (const b of beys.values()) { if (b.e.isValid()) all.push(b); else beys.delete(b.e.id); }
    for (const b of all) {
        tickBey(b, all);
        if (!b.e.isValid() || !beys.has(b.e.id)) continue;
        tickMove(b);
        rivalTick(b);
        applyVel(b);
    }
    collide(all.filter(b => b.e.isValid() && beys.has(b.e.id)));
    tickDragons();
    tickRestore();
    if (system.currentTick % 20 === 0) savePending();
}, 1);
