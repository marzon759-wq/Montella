import { Player } from "@minecraft/server";

/** what the Dice Journal remembers about a player: kept on the player, so it travels with them between worlds' saves */
export interface Stats {
    rolls: number;
    n20: number;
    n1: number;
    seen: number; // bit n-1 set: outcome n has been seen
    last: number;
}

const KEY = "zar:stats";

export function getStats(p: Player): Stats {
    const base: Stats = { rolls: 0, n20: 0, n1: 0, seen: 0, last: 0 };
    try {
        const raw = p.getDynamicProperty(KEY);
        if (typeof raw === "string") return { ...base, ...JSON.parse(raw) };
    } catch {
        /* a broken value starts over */
    }
    return base;
}

export function saveStats(p: Player, s: Stats) {
    p.setDynamicProperty(KEY, JSON.stringify(s));
}

export const seenCount = (s: Stats) => {
    let n = 0;
    for (let i = 0; i < 20; i++) if (s.seen & (1 << i)) n++;
    return n;
};
