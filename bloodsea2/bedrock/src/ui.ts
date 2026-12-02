// What the player reads: lines spoken (Anna on the radio, your own thoughts) on the action bar with a murmur per
// speaker, the rule cards in the chat, big titles, the radio in your hand (what to do now), the welcome (once, with
// the app it is brought to you by), the end card.
import { Player, system, world } from "@minecraft/server";
import { ActionFormData, FormCancelationReason } from "@minecraft/server-ui";
import { LINES } from "./lines.gen";
import { NS, later, playTo, ps, savePs, ws, players, tr } from "./util";

const COLOUR: Record<string, string> = { you: "§f", anna: "§6", elias: "§b", voice: "§4" };
const PITCH: Record<string, number> = { you: 1.0, anna: 1.4, elias: 0.85, voice: 0.55 };

interface Line { key: string; until: number; next: number; who?: string; text?: string; }
const SPEAKING = new Map<string, Line>();
let tick = 0;

/** a line on the action bar, kept up while it is "spoken" */
export function say(p: Player, key: string): void {
    const L = LINES[key];
    const ticks = L ? L[1] : 60;
    const speaker = L ? L[0] : "you";
    SPEAKING.set(p.id, { key, until: tick + ticks + 30, next: tick });
    const murmur = Math.min(ticks, Math.max(20, ticks * 0.6));
    for (let i = 0; i < murmur; i += 3)
        later(i + 1, () => { if (p.isValid()) playTo(p, "talk_blip", speaker === "anna" ? 0.25 : 0.32, (PITCH[speaker] ?? 1) * (0.94 + Math.random() * 0.12)); });
}

export function sayAll(key: string): void { for (const p of players()) say(p, key); }

/** a voice that is not a line: a name called, a whisper */
export function voice(p: Player, who: string, text: string, ticks = 70): void {
    SPEAKING.set(p.id, { key: "", until: tick + ticks, next: tick, who, text });
}

export function speaking(p: Player): boolean { const l = SPEAKING.get(p.id); return !!l && l.until > tick; }

/** every tick: the current line, or (when nothing is said) the player's Blood and what is on them */
export function tickUi(status: (p: Player) => any): void {
    tick++;
    for (const p of world.getAllPlayers()) {
        const l = SPEAKING.get(p.id);
        if (l && tick > l.until) SPEAKING.delete(p.id);
        if (l && tick <= l.until) {
            if (tick < l.next) continue;
            l.next = tick + 20;
            try {
                if (l.key) {
                    const sp = LINES[l.key]?.[0] ?? "you";
                    p.onScreenDisplay.setActionBar({ rawtext: [{ text: COLOUR[sp] ?? "§f" }, { translate: `speaker.bs2.${sp}` }, { text: "§r: §f" }, { translate: `line.bs2.${l.key}` }] });
                } else p.onScreenDisplay.setActionBar({ rawtext: [{ text: "§4" + (l.who ?? "???") + "§r: §7" }, { text: l.text ?? "" }] });
            } catch { /* not ready */ }
            continue;
        }
        if (tick % 20 === 0) { try { const s = status(p); if (s) p.onScreenDisplay.setActionBar(s); } catch { /* */ } }
    }
}

/** a rule, explained once: in the chat, so it can be read again */
export function card(p: Player, key: string): void {
    const s = ps(p);
    if (s.cards[key]) return;
    s.cards[key] = true;
    savePs(p);
    const rows: any[] = [{ text: "\n§c§l" }, { translate: `card.bs2.${key}.title` }, { text: "§r" }];
    for (let i = 1; i <= 3; i++) rows.push({ text: "\n§7• §f" }, { translate: `card.bs2.${key}.${i}` });
    try { p.sendMessage({ rawtext: rows }); } catch { /* */ }
    try { p.onScreenDisplay.setTitle({ rawtext: [{ text: "§c" }, { translate: `card.bs2.${key}.title` }] }, { fadeInDuration: 5, stayDuration: 50, fadeOutDuration: 15, subtitle: " " }); } catch { /* */ }
    playTo(p, "radio_on", 0.4, 1.4);
}

export function cardAll(key: string): void { for (const p of players()) card(p, key); }

export function title(p: Player, t: any, sub?: any): void {
    try { p.onScreenDisplay.setTitle(t, { fadeInDuration: 10, stayDuration: 70, fadeOutDuration: 20, subtitle: sub ?? " " }); } catch { /* */ }
}

/** the objective changed: shown once as a subtitle, and kept for the radio */
export function showObjective(p: Player): void {
    const w = ws();
    if (!w.obj) return;
    try {
        p.onScreenDisplay.setTitle(" ", { subtitle: { rawtext: [{ text: "§c" }, { translate: "hud.bs2.objective" }, { text: ": §f" }, objective()] },
            fadeInDuration: 10, stayDuration: 100, fadeOutDuration: 20 });
    } catch { /* */ }
}

export function objective(): any {
    const w = ws();
    return { translate: `obj.bs2.${w.obj}`, with: w.objArg ? w.objArg.split("|").map(a => a.startsWith("isle.") ? { translate: a } : { text: a }) : [] } as any;
}

/** the radio in your hand: what to do now, and where the oil is on this island */
export function radioForm(p: Player, hint?: string): void {
    const rows: any[] = [{ text: "§c§l" }, { translate: "hud.bs2.objective" }, { text: "§r\n" }, objective()];
    if (hint) rows.push({ text: "\n\n§7" }, { translate: hint });
    new ActionFormData().title({ translate: `ui.${NS}.radio.title` }).body({ rawtext: rows } as any).button({ translate: `ui.${NS}.radio.close` })
        .show(p as any).catch(() => { /* shut */ });
}

/** once per player: what this is, and the app it is brought to you by - one tap and it is gone */
export function welcome(p: Player, then: () => void): void {
    const s = ps(p);
    if (s.welcomed) { then(); return; }
    s.welcomed = true;
    savePs(p);
    const f = new ActionFormData().title({ translate: `ui.${NS}.welcome.title` }).body({ translate: `ui.${NS}.welcome.body` })
        .button({ translate: `ui.${NS}.welcome.start` }, `textures/items/${NS}/radio`);
    const show = (tries: number) => {
        f.show(p as any).then(r => {
            if (r.canceled && r.cancelationReason === FormCancelationReason.UserBusy && tries < 60) { system.runTimeout(() => show(tries + 1), 10); return; }
            then();
        }).catch(() => then());
    };
    show(0);
}

/** the end card of an ending */
export function endingCard(p: Player, id: string, seen: number, then: () => void): void {
    const rows: any[] = [{ text: "§c§l" }, { translate: `bs2.ending.${id}.title` }, { text: "§r\n\n" }];
    for (let i = 0; i < 4; i++) rows.push({ translate: `bs2.ending.${id}.${i}` }, { text: "\n\n" });
    rows.push({ text: "§7" }, { translate: "bs2.ending.label", with: [String(seen), "3"] });
    rows.push({ text: "\n\n§7by Kyvix Photo Editor" });
    const f = new ActionFormData().title({ translate: `bs2.ending.${id}.title` }).body({ rawtext: rows }).button({ translate: `ui.${NS}.ending.close` });
    const show = (tries: number) => {
        f.show(p as any).then(r => {
            if (r.canceled && r.cancelationReason === FormCancelationReason.UserBusy && tries < 60) { system.runTimeout(() => show(tries + 1), 10); return; }
            then();
        }).catch(() => then());
    };
    show(0);
}

export { tr };
