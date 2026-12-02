// Each player's Blood (0..100): how much of the sea has got into them. It rises on and in the blood, from wounds,
// when Marked; clean water and lighting a lamp bring it down.
//   25 the edges of sight run red, whispers;  50 the blood stops burning, the body shows it;
//   75 breathe in it, the sun weakens you, the Drowned let you pass;  100 the Tide calls, and a third way out opens
import { Player } from "@minecraft/server";
import { ps, savePs, isDay, later, playTo, running, overworld } from "./util";
import { onBlood } from "./sea";
import { say, card } from "./ui";

export function stage(v: number): number { return v >= 100 ? 4 : v >= 75 ? 3 : v >= 50 ? 2 : v >= 25 ? 1 : 0; }

export function blood(p: Player): number { return ps(p).blood ?? 0; }

export function setBlood(p: Player, v: number): void { ps(p).blood = Math.max(0, Math.min(100, v)); savePs(p); }

export function addBlood(p: Player, n: number): void {
    if (p.getGameMode() === "creative" || p.getGameMode() === "spectator") return;
    const s = ps(p);
    const before = s.blood ?? 0;
    s.blood = Math.max(0, Math.min(100, before + n));
    savePs(p);
    const s0 = stage(before), s1 = stage(s.blood);
    if (s1 > s0) {
        playTo(p, "heartbeat_near", 1.4, 0.7);
        try { p.onScreenDisplay.setTitle({ rawtext: [{ text: "§4" }, { translate: "hud.bs2.blood" }, { text: ` ${s1 * 25}` }] }, { fadeInDuration: 5, stayDuration: 40, fadeOutDuration: 15, subtitle: " " }); } catch { /* */ }
        later(60, () => say(p, `b.${s1}`));
    }
    if (n > 0 && before === 0) later(40, () => card(p, "blood"));
}

/** the clean water tank in the wheelhouse */
export function drink(p: Player): void {
    const s = ps(p);
    const t = Date.now();
    if (t - (s.drank ?? 0) < 60000) { try { p.onScreenDisplay.setActionBar({ translate: "bs2.bar.tank_wait" }); } catch { /* */ } return; }
    s.drank = t;
    savePs(p);
    addBlood(p, -25);
    playTo(p, "blood_splash", 0.5, 1.6);
    try { p.onScreenDisplay.setActionBar({ translate: "bs2.bar.drank", with: [String(Math.round(blood(p)))] }); } catch { /* */ }
}

/** once a second */
export function bloodSecond(p: Player): void {
    if (!running() || p.getGameMode() === "creative" || p.getGameMode() === "spectator") return;
    const v = blood(p), st = stage(v);
    if (onBlood(p)) {
        addBlood(p, 1.2);
        if (st < 2) { try { p.addEffect("poison", 60, { amplifier: 0, showParticles: false }); } catch { /* */ } }
        if (st >= 3) { try { p.addEffect("water_breathing", 260, { showParticles: false }); p.addEffect("night_vision", 260, { showParticles: false }); } catch { /* */ } }
    }
    if (st >= 3 && isDay()) {
        let sky = true;
        try { sky = !overworld().getBlockFromRay(p.getHeadLocation(), { x: 0, y: 1, z: 0 }, { maxDistance: 40 }); } catch { /* */ }
        if (sky) { try { p.addEffect("weakness", 60, { showParticles: false }); if (st >= 4) p.addEffect("slowness", 60, { showParticles: false }); } catch { /* */ } }
    }
    // the red at the edges of your sight, in pulses
    if (st >= 1 && Math.random() < 0.08 * st) {
        const k = 40 + st * 25;
        try { p.runCommand(`camera @s fade time 0.4 0.2 0.8 color ${k} 0 0`); } catch { /* */ }
    }
    if (st >= 1 && Math.random() < (st >= 3 ? 1 / 40 : 1 / 90)) playTo(p, "whisper", 0.8, 0.8);
    if (st >= 2 && Math.random() < 1 / 60) { try { p.addEffect("nausea", 100, { showParticles: false }); } catch { /* */ } }
    if (st >= 4 && !isDay() && Math.random() < 1 / 30) playTo(p, "tide_breath", 0.8, 0.8);
}
