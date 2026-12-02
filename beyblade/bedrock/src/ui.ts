import { ItemStack, Player, system } from "@minecraft/server";
import { ActionFormData, ModalFormData } from "@minecraft/server-ui";
import { Bey, beyItem, beys, kindByItem, partName } from "./bey";
import { TIPS, TRACKS } from "./data.gen";
import { cooldownLeft, useMove } from "./moves";
import { setWorldDamage, worldDamageOn } from "./world";

const secs = (ticks: number) => Math.ceil(ticks / 20) + "s";

export function playerBeys(p: Player): Bey[] {
    return [...beys.values()].filter(b => b.ownerId === p.id && b.state === 0 && b.e.isValid());
}

/** the special move menu (the Java mod uses keys; on phones a menu is easier) */
export function showMoves(p: Player) {
    const b = playerBeys(p)[0];
    if (!b) return;
    const f = new ActionFormData().title(b.kind.title);
    const ids: number[] = [];
    b.kind.moves.forEach((m, i) => {
        const cd = cooldownLeft(b, i);
        f.button((cd > 0 ? "§8" : "§l") + m.name + (cd > 0 ? "\n§7" + secs(cd) : ""));
        ids.push(i);
    });
    f.show(p).then(r => {
        if (r.canceled || r.selection === undefined) return;
        useMove(b, ids[r.selection]);
    }).catch(() => { /* busy */ });
}

function countOf(p: Player, id: string) {
    const c = (p.getComponent("minecraft:inventory") as any)?.container;
    let n = 0;
    if (!c) return 0;
    for (let i = 0; i < c.size; i++) { const it = c.getItem(i); if (it?.typeId === id) n += it.amount; }
    return n;
}

function take(p: Player, id: string) {
    const c = (p.getComponent("minecraft:inventory") as any)?.container;
    if (!c) return false;
    for (let i = 0; i < c.size; i++) {
        const it = c.getItem(i);
        if (it?.typeId !== id) continue;
        if (it.amount > 1) { it.amount--; c.setItem(i, it); } else c.setItem(i, undefined);
        return true;
    }
    return false;
}

function give(p: Player, it: ItemStack) {
    const c = (p.getComponent("minecraft:inventory") as any)?.container;
    const left = c?.addItem(it);
    if (left) p.dimension.spawnItem(left, p.location);
}

/** the workbench: swap the track and tip of the bey in your hand with parts you own */
export function showWorkbench(p: Player) {
    const inv = (p.getComponent("minecraft:inventory") as any)?.container;
    const slot = p.selectedSlotIndex;
    const held: ItemStack | undefined = inv?.getItem(slot);
    const kind = held ? kindByItem(held.typeId) : undefined;
    const form = new ModalFormData().title("Beyblade Workbench");
    if (!kind) {
        form.toggle("World damage from special moves", worldDamageOn());
        form.show(p).then(r => { if (!r.canceled && r.formValues) setWorldDamage(!!r.formValues[0]); }).catch(() => { /* */ });
        return;
    }
    const curTrack = (held!.getDynamicProperty("beyblade:track") as string) ?? kind.stock[3];
    const curTip = (held!.getDynamicProperty("beyblade:tip") as string) ?? kind.stock[4];
    const tracks = [curTrack, ...TRACKS.filter(t => t !== curTrack && countOf(p, "beyblade:part_" + t) > 0)];
    const tips = [curTip, ...TIPS.filter(t => t !== curTip && countOf(p, "beyblade:part_" + t) > 0)];
    form.dropdown("Spin Track", tracks.map(partName), 0);
    form.dropdown("Performance Tip", tips.map(partName), 0);
    form.toggle("World damage from special moves", worldDamageOn());
    form.show(p).then(r => {
        if (r.canceled || !r.formValues) return;
        system.run(() => {
            const now: ItemStack | undefined = inv.getItem(slot);
            if (!now || now.typeId !== held!.typeId) return;
            let track = curTrack, tip = curTip;
            const nt = tracks[r.formValues![0] as number], np = tips[r.formValues![1] as number];
            if (nt !== curTrack && take(p, "beyblade:part_" + nt)) { give(p, new ItemStack("beyblade:part_" + curTrack, 1)); track = nt; }
            if (np !== curTip && take(p, "beyblade:part_" + np)) { give(p, new ItemStack("beyblade:part_" + curTip, 1)); tip = np; }
            inv.setItem(slot, beyItem(kind, track, tip));
            setWorldDamage(!!r.formValues![2]);
            p.playSound("beyblade.shield_up");
        });
    }).catch(() => { /* */ });
}
