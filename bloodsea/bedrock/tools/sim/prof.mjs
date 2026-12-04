import { world, tick, addPlayer } from "./mc-server.mjs";
console.warn = () => {};
await import("./bundle.mjs");
const p = addPlayer();
world.afterEvents.playerSpawn.fire({ player: p, initialSpawn: true });
for (let i = 0; i < 600; i++) { tick(); if (i % 10 === 0) await new Promise(r => setTimeout(r, 0)); }
const N = 2000; let worst = 0; const t0 = performance.now();
for (let i = 0; i < N; i++) { const a = performance.now(); tick(); const d = performance.now() - a; if (d > worst) worst = d; if (i % 10 === 0) await new Promise(r => setTimeout(r, 0)); }
console.log("stage", JSON.parse(p.dp["bloodsea:st"]).stage, "avg ms/tick", ((performance.now() - t0) / N).toFixed(3), "worst", worst.toFixed(2), "cmds", world.getDimension().commands.length);
const c = {}; for (const x of world.getDimension().commands) { const k = x.split(" ").slice(0,2).join(" "); c[k] = (c[k]||0)+1; }
console.log(Object.entries(c).sort((a,b)=>b[1]-a[1]).slice(0,15));
process.exit(0);
