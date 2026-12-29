// Shared constants and helpers. No Three.js import here: the pure modules (level, player) run in node.
export const TRUNK_R = 3;        // trunk radius
export const ORBIT_R = 4.6;      // everything playable sits on this cylinder
export const GRAVITY = 26;
export const JUMP_V = 13;        // normal bounce: rises 3.25 units
export const BOOST_V = 21;       // mushroom: rises ~8.5
export const RESIN_V = 10.5;     // sticky resin: rises ~2.1
export const STOMP_V = 14;
export const FLY_V = 13;         // constant climb while the dandelion carries you
export const PLAYER_HALF_W = 0.32;
export const PLAYER_H = 0.9;
export const FALL_LIMIT = 8;     // dead when this far below the highest point the camera reached

export const DUR = { ucus: 2.4, miknatis: 9, zaman: 6, cilgin: 7 }; // seconds; kalkan lasts until hit

// v2 moves
export const AIRJUMP_V = 11.5;   // tap in the air, once per landing
export const SLAM_V = 30;        // flick down: dive at this speed
export const SLAM_BOUNCE_V = 15; // bounce after a slam on an ordinary platform
export const CLIMB_V = 7;        // on a vine
export const WIND_V = 11;        // speed limit inside a wind column
export const BASE_HP = 3;

// v2 boss arena: once per season. A ring floor at arenaY(n), a thorn barrier ARENA_H above it until the boss is beaten.
export const ARENA_AT = 52;
export const ARENA_H = 11;
export const arenaY = (n) => n * 70 + ARENA_AT;
export const BOSSES = ['salyangoz', 'kralice', 'kont', 'yeti', 'ejder'];   // by season index
export const BOSS_NAMES = { salyangoz: 'Salyangoz Kral', kralice: 'Kraliçe Arı', kont: 'Baykuş Kontu', yeti: 'Buz Yetisi', ejder: 'Ay Ejderi' };

// The tree's seasons, bottom to top. After the last one they repeat (harder).
export const SEASON_H = 70;      // world units per season
export const SEASONS = [
  { id: 'bahar',    name: 'İlkbahar', sky: ['#ffd9e6', '#8fd3ff'], fog: '#ffe3ec', bark: '#8a5a44', leaf: ['#ff9ec4', '#ffc7dc', '#8fd45f'], accent: '#ff5f9e', light: '#fff2e0', ambient: '#ffe0ef' },
  { id: 'yaz',      name: 'Yaz',      sky: ['#fff3a8', '#2bb5f0'], fog: '#c9f0ff', bark: '#7a4f2e', leaf: ['#3fae49', '#6fd04f', '#b5e550'], accent: '#ffb300', light: '#fff6cf', ambient: '#c8f0d8' },
  { id: 'sonbahar', name: 'Sonbahar', sky: ['#ffcf7a', '#e0603f'], fog: '#ffc58a', bark: '#6b3d2a', leaf: ['#ff7a1f', '#e8432e', '#ffc23d'], accent: '#ffd23f', light: '#ffd9a0', ambient: '#ffbf98' },
  { id: 'kis',      name: 'Kış',      sky: ['#dff3ff', '#6f8fd0'], fog: '#d5e8fa', bark: '#6d6a80', leaf: ['#ffffff', '#cfe9ff', '#8fc3ee'], accent: '#38c6ff', light: '#f2f8ff', ambient: '#bcd2f5' },
  { id: 'yildiz',   name: 'Yıldızlar', sky: ['#7a3fa8', '#0d0b3a'], fog: '#35206e', bark: '#4a3a86', leaf: ['#7df9ff', '#ff7df0', '#ffe97d'], accent: '#7df9ff', light: '#d8ccff', ambient: '#8a78e0' },
];
export const seasonNumber = (y) => Math.max(0, Math.floor(y / SEASON_H));     // 0,1,2... never wraps
export const seasonAt = (y) => SEASONS[seasonNumber(y) % SEASONS.length];
// Smooth blend near a border: {a, b, t}. t is 0 until the last 12 units of a season.
export function seasonBlend(y) {
  const n = seasonNumber(y), into = Math.max(0, y) - n * SEASON_H;
  const t = Math.min(1, Math.max(0, (into - (SEASON_H - 12)) / 12));
  return { a: SEASONS[n % SEASONS.length], b: SEASONS[(n + 1) % SEASONS.length], t: t * t * (3 - 2 * t) };
}

export const TAU = Math.PI * 2;
export const wrapAngle = (a) => a - TAU * Math.round(a / TAU);   // to -PI..PI
export const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
export const lerp = (a, b, t) => a + (b - a) * t;
export const damp = (a, b, k, dt) => lerp(a, b, 1 - Math.exp(-k * dt));
// Angle -> world. The camera is outside looking in, so a growing theta moves RIGHT on screen.
export const polar = (theta, r = ORBIT_R) => ({ x: Math.sin(theta) * r, z: Math.cos(theta) * r });
export function makeRng(seed) {     // mulberry32
  let s = seed >>> 0;
  return () => { s = (s + 0x6d2b79f5) | 0; let t = Math.imul(s ^ (s >>> 15), 1 | s); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}

// Tiny event bus
export function createBus() {
  const m = new Map();
  return {
    on(e, f) { (m.get(e) || m.set(e, []).get(e)).push(f); },
    emit(e, d = {}) { for (const f of m.get(e) || []) f(d); },
  };
}
