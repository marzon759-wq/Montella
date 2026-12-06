import { Player } from "@minecraft/server";

/** what the Dice Journal remembers about a player, kept on the player */
export interface Stats {
    rolls: number;
    n20: number;
    n1: number;
    seen: string[]; // outcome ids
    last: number;
    lastId: string;
}

const KEY = "zar:stats";
// the first version kept seen outcomes as bits of a number, bit n-1 for the roll n
const OLD_IDS = ["curse", "tnt", "spiders", "chaos", "burn", "lead", "hunger", "silverfish", "sky", "travel", "chickens",
    "steed", "wind", "feast", "wisdom", "miner", "war", "gift", "diamonds", "lord"];

export function getStats(p: Player): Stats {
    const base: Stats = { rolls: 0, n20: 0, n1: 0, seen: [], last: 0, lastId: "" };
    try {
        const raw = p.getDynamicProperty(KEY);
        if (typeof raw === "string") {
            const s = { ...base, ...JSON.parse(raw) };
            if (typeof s.seen === "number") {
                const bits = s.seen;
                s.seen = OLD_IDS.filter((_, i) => bits & (1 << i));
            }
            if (!Array.isArray(s.seen)) s.seen = [];
            return s;
        }
    } catch {
        /* a broken value starts over */
    }
    return base;
}

export function saveStats(p: Player, s: Stats) {
    p.setDynamicProperty(KEY, JSON.stringify(s));
}

/** a streak: b is added to each of the next n throws */
export interface Streak {
    b: number;
    n: number;
}

export function getStreak(p: Player): Streak | undefined {
    try {
        const raw = p.getDynamicProperty("zar:streak");
        if (typeof raw === "string") {
            const s = JSON.parse(raw) as Streak;
            if (s.n > 0 && s.b) return s;
        }
    } catch {
        /* none */
    }
    return undefined;
}

export function setStreak(p: Player, s: Streak | undefined) {
    p.setDynamicProperty("zar:streak", s && s.n > 0 ? JSON.stringify(s) : undefined);
}
