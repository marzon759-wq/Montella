// The game closed in the middle of the opening scene (or the ending's): when the world opens again the player must be
// free to move, seen, with the hud back, and the story must go on.
import { world, tick, addPlayer } from "./mc-server.mjs";
console.warn = () => {};
await import("./bundle.mjs");
for (const [stg, want] of [["wake", "oar"], ["ending", "ending"]]) {
    const p = addPlayer();
    p.dp["bloodsea:st"] = JSON.stringify({ stage: stg, t: 0, x0: 0, z0: 0, began: true, dest: "hope" });
    world.afterEvents.playerSpawn.fire({ player: p, initialSpawn: true });
    for (let i = 0; i < 400; i++) { tick(); if (i % 10 === 0) await new Promise(r => setTimeout(r, 0)); }
    const cmds = world.getDimension().commands;
    const freed = cmds.includes("inputpermission set @s movement enabled") && cmds.includes("hud @s reset");
    const s = JSON.parse(p.dp["bloodsea:st"]).stage;
    console.log(`reload in '${stg}': freed=${freed} stage now=${s}`, (freed && (s === want || s === "done" || (want === "oar" && s === "rowing"))) ? "OK" : "FAIL");
}
process.exit(0);
