import { Dimension, Entity, EquipmentSlot, ItemStack, Player, system, Vector3, world } from "@minecraft/server";
import { chooseOutcome, Ctx, isCreative, OUTCOMES, TIER_COLOR, TIER_RGB, tierOf } from "./outcomes";
import { getStats, getStreak, saveStats, setStreak } from "./stats";
import { add, giveOrDrop, isValid, join, later, particle, ri, rnd, safe, sound, tr } from "./util";

export const DICE = ["zar:lanetli_zar", "zar:altin_zar", "zar:kara_zar"];
const KIND_RGB: [number, number, number][] = [[1, 0.4, 0.5], [1, 0.85, 0.3], [0.75, 0.4, 1]];
export const CHARM = "zar:ugur_tilsimi";
const COOLDOWN = 30; // ticks after a die is resolved before the same player can throw again

type Phase = "air" | "landed" | "reveal" | "outcome" | "done";
interface Roll {
    e: Entity;
    dim: Dimension;
    owner: string;
    kind: number;
    t: number;
    phase: Phase;
    phaseT: number;
    bounces: number;
    airVel: Vector3;
    wasGround: boolean;
    ground: number;
    result: number;
    raws: number[];
    bonus: number;
    streak: number;
    streakLeft: number;
    again: boolean;
    refunded: boolean;
}

const rolls = new Map<string, Roll>(); // by the die's entity id
const byPlayer = new Map<string, string>(); // player id -> die entity id
const ready = new Map<string, number>(); // player id -> the tick they may throw again

function playerById(id: string): Player | undefined {
    return world.getPlayers().find(p => p.id === id);
}

function hasCharm(p: Player): boolean {
    return safe("charm", () => {
        const eq = p.getComponent("minecraft:equippable") as any;
        return eq?.getEquipment(EquipmentSlot.Offhand)?.typeId === CHARM;
    }) === true;
}

/** the die leaves the hand */
export function throwDie(p: Player, kind: number) {
    const now = system.currentTick;
    if (byPlayer.has(p.id) && rolls.has(byPlayer.get(p.id)!)) {
        p.onScreenDisplay.setActionBar(tr("zar.msg.busy"));
        return;
    }
    if ((ready.get(p.id) ?? 0) > now) {
        p.onScreenDisplay.setActionBar(tr("zar.msg.cooldown"));
        return;
    }
    // take one die out of the hand (not in creative)
    if (!isCreative(p)) {
        const inv = (p.getComponent("minecraft:inventory") as any)?.container;
        const slot = p.selectedSlotIndex;
        const held: ItemStack | undefined = inv?.getItem(slot);
        if (!held || held.typeId !== DICE[kind]) return;
        if (held.amount > 1) {
            held.amount -= 1;
            inv.setItem(slot, held);
        } else inv.setItem(slot, undefined);
    }
    const dir = p.getViewDirection();
    const head = p.getHeadLocation();
    const at = { x: head.x + dir.x * 0.7, y: head.y - 0.35 + dir.y * 0.5, z: head.z + dir.z * 0.7 };
    const e = p.dimension.spawnEntity("zar:dice", at);
    e.setProperty("zar:kind", kind);
    e.setProperty("zar:state", 0);
    e.setProperty("zar:face", ri(1, 20));
    e.setDynamicProperty("zar:owner", p.id);
    e.setDynamicProperty("zar:kind", kind);
    const up = Math.max(dir.y, -0.3);
    e.applyImpulse({ x: dir.x * 0.5, y: up * 0.45 + 0.28, z: dir.z * 0.5 });
    sound(p.dimension, "zar.throw", p.location, 1, rnd(0.9, 1.1));
    p.onScreenDisplay.setActionBar(tr("zar.ab.rolling"));
    const r: Roll = {
        e, dim: p.dimension, owner: p.id, kind, t: 0, phase: "air", phaseT: 0, bounces: 0, airVel: { x: 0, y: 0, z: 0 },
        wasGround: false, ground: 0, result: 0, raws: [], bonus: 0, streak: 0, streakLeft: 0, again: false, refunded: false,
    };
    rolls.set(e.id, r);
    byPlayer.set(p.id, e.id);
}

function decide(r: Roll, p: Player | undefined) {
    const charm = p ? hasCharm(p) : false;
    if (r.kind === 2) {
        // the Black Die: all or nothing; the charm tips it a little
        const win = Math.random() < (charm ? 0.6 : 0.5);
        r.raws = [win ? 20 : 1];
        r.bonus = 0;
        r.result = r.raws[0];
        return;
    }
    r.raws = r.kind === 1 ? [ri(1, 20), ri(1, 20)] : [ri(1, 20)];
    r.bonus = charm ? 2 : 0;
    // a lucky or cursed streak from an earlier throw
    const st = p ? getStreak(p) : undefined;
    r.streak = 0;
    if (p && st) {
        r.streak = st.b;
        r.streakLeft = st.n - 1;
        setStreak(p, { b: st.b, n: st.n - 1 });
    }
    r.result = Math.max(1, Math.min(20, Math.max(...r.raws) + r.bonus + r.streak));
}

function setPhase(r: Roll, ph: Phase) {
    r.phase = ph;
    r.phaseT = 0;
}

function land(r: Roll) {
    const p = playerById(r.owner);
    decide(r, p);
    safe("land", () => {
        r.e.clearVelocity();
        r.e.setProperty("zar:face", r.result);
        r.e.setProperty("zar:state", 1);
    });
    sound(r.dim, "zar.land", r.e.location);
    setPhase(r, "landed");
}

function reveal(r: Roll) {
    const tier = tierOf(r.result);
    const col = TIER_COLOR[tier];
    safe("reveal", () => {
        r.e.setProperty("zar:state", 2);
        r.e.nameTag = `${col}§l${r.result}`;
    });
    const at = add(r.e.location, { y: 0.4 });
    particle(r.dim, "zar:reveal", at, TIER_RGB[tier]);
    sound(r.dim, "zar.reveal", at, 1, tier === "crit" ? 1.15 : tier === "fail" ? 0.75 : 1);
    const p = playerById(r.owner);
    if (!p) return;
    let line;
    if (r.kind === 1) line = tr("zar.ab.golden", r.raws[0], r.raws[1], `${col}§l${r.result}`);
    else line = tr("zar.ab.roll", `${col}§l${r.result}`);
    if (r.bonus) line = join(line, { text: " " }, tr("zar.ab.charm", r.bonus));
    if (r.streak) line = join(line, { text: " " }, tr("zar.ab.streak", r.streak > 0 ? `+${r.streak}` : `${r.streak}`, r.streakLeft));
    if (r.kind === 2) line = join(line, { text: "  " }, tr("zar.title.double"));
    p.onScreenDisplay.setActionBar(line);
}

function resolve(r: Roll) {
    const p = playerById(r.owner);
    const n = r.result;
    const tier = tierOf(n);
    const col = TIER_COLOR[tier];
    if (!p) return;
    const stats = getStats(p);
    const o = chooseOutcome(n, stats.seen);
    const name = tr(`zar.o.${o.id}.name`);
    const power = r.kind === 2 ? 2 : 1;
    // the title: the number, and the name of what happens
    const sub = tier === "crit" ? join(tr("zar.title.crit"), { text: "§r§7 - " }, name)
        : tier === "fail" ? join(tr("zar.title.fail"), { text: "§r§7 - " }, name)
            : join({ text: col }, name);
    p.onScreenDisplay.setTitle(`${col}§l${n}`, { fadeInDuration: 2, stayDuration: 50, fadeOutDuration: 12, subtitle: sub });
    const snd = { crit: "zar.crit", fail: "zar.fail", great: "zar.good", good: "zar.good", bad: "zar.bad", odd: "zar.reveal" }[tier];
    p.playSound(snd, { volume: 1 });
    if (tier === "crit") {
        particle(r.dim, "zar:confetti", r.e.location);
        world.sendMessage(tr("zar.chat.crit", p.name));
    } else if (tier === "fail") {
        particle(r.dim, "zar:curse", p.location);
        world.sendMessage(tr("zar.chat.fail", p.name));
    } else if (tier === "good" || tier === "great") particle(r.dim, "zar:glitter", p.location);
    world.sendMessage(tr("zar.chat.roll", p.name, tr(`item.zar.${["lanetli_zar", "altin_zar", "kara_zar"][r.kind]}`), `${col}${n}`, name));

    const ctx: Ctx = {
        p, dim: p.dimension, die: r.dim.id === p.dimension.id ? r.e.location : p.location, power,
        again: () => { r.again = true; },
    };
    safe(`outcome ${o.id}`, () => o.run(ctx));

    // the journal
    const isNew = !stats.seen.includes(o.id);
    stats.rolls++;
    if (n === 20) stats.n20++;
    if (n === 1) stats.n1++;
    stats.last = n;
    stats.lastId = o.id;
    if (isNew) stats.seen.push(o.id);
    saveStats(p, stats);
    if (isNew) later(50, () => {
        const total = OUTCOMES.length, found = stats.seen.filter(id => OUTCOMES.some(x => x.id === id)).length;
        p.sendMessage(tr("zar.msg.new", name, found, total));
        p.playSound("random.orb", { volume: 0.6, pitch: 1.5 });
        if (found === total) {
            p.sendMessage(tr("zar.msg.all"));
            p.playSound("zar.crit");
        }
    });
}

/** "Roll Again": the die jumps up from where it lies and the whole throw starts over */
function rollAgain(r: Roll) {
    r.again = false;
    safe("again", () => {
        r.e.nameTag = "";
        r.e.setProperty("zar:state", 0);
        r.e.applyImpulse({ x: rnd(-0.1, 0.1), y: 0.5, z: rnd(-0.1, 0.1) });
    });
    sound(r.dim, "zar.throw", r.e.location, 1, 1.2);
    Object.assign(r, { t: 0, bounces: 0, ground: 0, wasGround: false, airVel: { x: 0, y: 0, z: 0 } });
    setPhase(r, "air");
}

function finish(r: Roll) {
    const at = r.e.location;
    const p = playerById(r.owner);
    if (r.kind === 2) {
        particle(r.dim, "zar:shatter", add(at, { y: 0.3 }));
        sound(r.dim, "zar.shatter", at);
        p?.sendMessage(tr("zar.msg.shatter"));
    } else {
        particle(r.dim, "zar:reveal", add(at, { y: 0.3 }), KIND_RGB[r.kind]);
        if (p) {
            giveOrDrop(p, new ItemStack(DICE[r.kind], 1));
            p.playSound("zar.back", { volume: 0.8 });
            p.onScreenDisplay.setActionBar(tr("zar.msg.back"));
        } else r.dim.spawnItem(new ItemStack(DICE[r.kind], 1), at);
    }
    r.refunded = true;
    safe("remove", () => r.e.remove());
}

/** the die was lost before it could be resolved (unloaded, removed, the owner left): give it back */
function refund(r: Roll, at?: Vector3) {
    if (r.refunded) return;
    r.refunded = true;
    const p = playerById(r.owner);
    const s = new ItemStack(DICE[r.kind], 1);
    if (p) {
        giveOrDrop(p, s);
        p.sendMessage(tr("zar.msg.lost"));
    } else if (at) safe("refund drop", () => r.dim.spawnItem(s, at));
}

function step(r: Roll) {
    r.t++;
    r.phaseT++;
    const e = r.e;
    switch (r.phase) {
        case "air": {
            const v = e.getVelocity();
            const og = e.isOnGround;
            if (r.t % 2 === 0) particle(r.dim, "zar:trail", add(e.location, { y: 0.25 }), KIND_RGB[r.kind]);
            if (r.t % 3 === 0) e.setProperty("zar:face", ri(1, 20));
            if (!og) r.airVel = v;
            if (og && !r.wasGround) {
                // touching down: a bounce or two before it settles
                const vy = r.airVel.y;
                if (r.bounces < 2 && vy < (r.bounces ? -0.09 : -0.15)) {
                    r.bounces++;
                    const k = r.bounces === 1 ? 0.5 : 0.35;
                    e.applyImpulse({ x: r.airVel.x * 0.35, y: Math.min(0.4, -vy * k), z: r.airVel.z * 0.35 });
                    sound(r.dim, "zar.clack", e.location, 0.9, rnd(0.9, 1.15));
                } else sound(r.dim, "zar.clack", e.location, 0.6, rnd(1.0, 1.2));
            }
            r.ground = og ? r.ground + 1 : 0;
            r.wasGround = og;
            const inLiquid = safe("liquid", () => e.dimension.getBlock(e.location)?.isLiquid) === true;
            if (r.ground >= 5 || r.t > 110 || (inLiquid && r.t > 25)) land(r);
            break;
        }
        case "landed":
            if (r.phaseT >= 14) {
                reveal(r);
                setPhase(r, "reveal");
            }
            break;
        case "reveal":
            if (r.phaseT >= 26) {
                resolve(r);
                setPhase(r, "outcome");
            }
            break;
        case "outcome":
            if (r.again && r.phaseT >= 30) rollAgain(r);
            else if (r.phaseT >= 45) {
                finish(r);
                setPhase(r, "done");
            }
            break;
    }
}

function forget(id: string, r: Roll) {
    rolls.delete(id);
    if (byPlayer.get(r.owner) === id) byPlayer.delete(r.owner);
    ready.set(r.owner, system.currentTick + COOLDOWN);
}

export function startDice() {
    system.runInterval(() => {
        for (const [id, r] of rolls) {
            if (!isValid(r.e)) {
                if (r.phase !== "done") refund(r);
                forget(id, r);
                continue;
            }
            if (r.phase === "done") {
                forget(id, r);
                continue;
            }
            const ok = safe("step", () => {
                step(r);
                return true;
            });
            if (!ok) {
                // something went badly wrong with this die: never leave the player without it
                const at = safe("loc", () => r.e.location);
                refund(r, at);
                safe("remove", () => r.e.remove());
                forget(id, r);
            }
        }
    }, 1);

    // dice left over from a session that ended mid-roll (or in chunks that just loaded) go back as items
    system.runInterval(() => {
        for (const dimId of ["overworld", "nether", "the_end"]) {
            const dim = safe("dim", () => world.getDimension(dimId));
            if (!dim) continue;
            for (const e of safe("scan", () => dim.getEntities({ type: "zar:dice" })) ?? []) {
                if (rolls.has(e.id)) continue;
                safe("stray die", () => {
                    const kind = Number(e.getDynamicProperty("zar:kind") ?? e.getProperty("zar:kind") ?? 0);
                    const owner = String(e.getDynamicProperty("zar:owner") ?? "");
                    const s = new ItemStack(DICE[kind] ?? DICE[0], 1);
                    const p = playerById(owner);
                    if (p) giveOrDrop(p, s);
                    else dim.spawnItem(s, e.location);
                    e.remove();
                });
            }
        }
    }, 40);
}
