// All sound of the game: a small procedural band (music) and the effects. WebAudio only, no files.
// Instruments are computed once into short buffers, so a note costs one source and one gain node.
import { makeRng, clamp } from './config.js';

// ---------------------------------------------------------------- notation
const PC = { C: 0, D: 2, E: 4, F: 5, G: 7, A: 9, B: 11 };
export function noteToMidi(name) {                 // 'F#5' -> 78
  const m = /^([A-G])([#b]?)(-?\d)$/.exec(name);
  if (!m) throw new Error('bad note ' + name);
  return PC[m[1]] + (m[2] === '#' ? 1 : m[2] === 'b' ? -1 : 0) + (Number(m[3]) + 1) * 12;
}
export const midiToFreq = (m) => 440 * 2 ** ((m - 69) / 12);
// 'E5/2 -/4' -> [{at, midi, len}], length in steps; '-' is a rest.
export function parseBar(text) {
  let at = 0;
  const notes = [];
  for (const tok of text.trim().split(/\s+/)) {
    const [n, l] = tok.split('/');
    if (n !== '-') notes.push({ at, midi: noteToMidi(n), len: +l });
    at += +l;
  }
  return { notes, steps: at };
}
const QUALITY = { '': [0, 4, 7], m: [0, 3, 7], 5: [0, 7], maj7: [0, 4, 7, 11], m7: [0, 3, 7, 10], 6: [0, 4, 7, 9] };
export function parseChord(name) {                 // 'F#m7' -> { root: 6, tones: [0..11] }
  const m = /^([A-G])([#b]?)(.*)$/.exec(name);
  const root = (PC[m[1]] + (m[2] === '#' ? 1 : m[2] === 'b' ? -1 : 0) + 12) % 12;
  return { name, root, tones: QUALITY[m[3]].map((i) => (root + i) % 12) };
}
// `count` chord tones going up from midi note `low`.
export function voicing(chord, low, count) {
  const out = [];
  for (let m = low; out.length < count; m++) if (chord.tones.includes(((m % 12) + 12) % 12)) out.push(m);
  return out;
}
// Rising ladder for seeds: the song's pentatonic, then it keeps dancing on the top three notes.
export function ladderNote(song, combo) {
  const k = Math.max(0, Math.floor(combo) - 1), top = 12;
  const i = k <= top ? k : top - 2 + ((k - top) % 3);
  const p = song.penta;
  return song.ladder + p[i % p.length] + 12 * Math.floor(i / p.length);
}

// ---------------------------------------------------------------- the five songs
// Form of every song: A, A2 (A with another ending), B, A2. Patterns hold one character per step:
// bass R root, 5 fifth, o octave · arp = chord tone index · drums x soft, X accented.
export const SONGS = [
  { // Spring: G major pentatonic, kalimba, sunny walk
    id: 'bahar', step: 60 / 106 / 4, steps: 16, swing: 0.12, tonic: 7, penta: [0, 2, 4, 7, 9], ladder: 67, lead: 'kalimba', lead2: 'celesta', arp: 'kalimba', arpLow: 55, bassLow: 36, padLow: 55,
    mix: { lead: 0.5, arp: 0.2, bass: 0.42, pad: 0.05, drums: 0.5, wet: 0.2 },
    chords: { A: ['G', 'Em', 'C', 'D', 'G', 'Em', 'C D', 'G'], B: ['C', 'G', 'Am', 'Em', 'C', 'G', 'Am D', 'D'] },
    A: ['B4/2 D5/2 G5/4 E5/2 D5/2 B4/4', 'E5/2 G5/2 B5/4 A5/2 G5/2 E5/4', 'G5/3 E5/3 G5/2 A5/4 G5/4', 'A5/3 B5/3 A5/2 D5/6 -/2',
      'B4/2 D5/2 G5/4 E5/2 D5/2 B4/4', 'E5/2 G5/2 B5/4 D6/4 B5/4', 'A5/3 G5/3 E5/2 D5/2 E5/2 A5/4', 'G5/6 D5/2 G5/4 -/4'],
    A2: ['D6/2 B5/2 G5/4 A5/2 B5/2 D5/4', 'E5/2 G5/2 B5/2 G5/2 E5/4 G5/4', 'E5/3 G5/3 A5/2 B5/3 A5/3 D5/2', 'G5/2 B5/2 D6/4 G5/4 -/4'],
    B: ['E5/4 G5/2 E5/2 G5/4 A5/4', 'B5/6 A5/2 G5/4 D5/4', 'E5/4 A5/2 E5/2 A5/4 B5/4', 'G5/8 E5/4 -/4',
      'E5/4 G5/2 A5/2 G5/4 E5/4', 'D6/6 B5/2 G5/4 B5/4', 'A5/2 B5/2 A5/2 E5/2 D5/2 E5/2 A5/4', 'D5/2 E5/2 A5/2 B5/2 D6/4 -/4'],
    bass: ['R.....R.5.....5.', 'R.....5.R...5...'],
    arps: ['..1...2...1...2.', '0.2.1.3.0.2.1.3.'],
    drums: { shaker: 'x.x.X.x.x.x.X.xx', kick: 'x.......x.......', wood: '......x.......x.' },
  },
  { // Summer: D major, marimba over a son clave and a bossa bass
    id: 'yaz', step: 60 / 116 / 4, steps: 16, swing: 0, tonic: 2, penta: [0, 2, 4, 7, 9], ladder: 62, lead: 'marimba', lead2: 'kalimba', arp: 'nylon', arpLow: 54, bassLow: 38, padLow: 54,
    mix: { lead: 0.52, arp: 0.2, bass: 0.42, pad: 0.03, drums: 0.55, wet: 0.13 },
    chords: { A: ['D', 'G', 'A', 'D', 'Bm', 'Em', 'A', 'D'], B: ['G', 'D', 'A', 'Bm', 'G', 'D', 'Em', 'A'] },
    A: ['F#5/3 A5/3 F#5/4 D5/2 E5/2 F#5/2', 'G5/3 B5/3 A5/4 G5/2 F#5/4', 'E5/3 A5/3 C#6/4 B5/2 A5/4', 'F#5/3 D5/3 A4/4 -/2 A4/2 D5/2',
      'F#5/3 B5/3 F#5/4 D5/2 F#5/2 B5/2', 'G5/3 B5/3 E5/4 G5/2 F#5/2 E5/2', 'C#5/3 E5/3 G5/4 F#5/2 E5/2 C#5/2', 'D5/6 F#5/2 A5/2 D6/2 -/4'],
    A2: ['D6/3 B5/3 F#5/4 -/2 F#5/2 B5/2', 'E6/3 B5/3 G5/4 E5/2 F#5/2 G5/2', 'A5/3 G5/3 E5/4 C#5/2 E5/2 A5/2', 'F#5/3 E5/3 D5/6 -/4'],
    B: ['B5/4 -/2 B5/2 A5/2 G5/4 B5/2', 'A5/6 F#5/2 D5/4 -/4', 'E5/2 A5/4 C#6/4 B5/2 A5/4', 'B5/3 F#5/3 D5/2 F#5/4 -/4',
      'B5/2 D6/4 B5/4 A5/2 G5/4', 'F#5/3 A5/3 D6/6 -/4', 'G5/3 B5/3 G5/2 E5/3 F#5/3 G5/2', 'A5/3 C#6/3 E6/4 -/2 C#6/2 A5/2'],
    bass: ['R.....5.5.....R.', 'R..R..5...5.o...'],
    arps: ['..1..2....1..2..', '0..2..1...3.2.1.'],
    drums: { shaker: 'X.xxX.xxX.xxX.xx', kick: 'x.....x.x.......', clave: 'x..x..x...x.x...', congaH: '....x..x....x...', congaL: '..............xx' },
  },
  { // Autumn: A Hüseyni flavour (a slightly low second degree), 9/8 as 2+2+2+3, saz, ney and darbuka
    id: 'sonbahar', step: 0.122, steps: 18, swing: 0, tonic: 9, penta: [0, 3, 5, 7, 10], ladder: 69, lead: 'saz', lead2: 'ney', arp: 'saz', arpLow: 57, bassLow: 36, padLow: 57,
    bend: { 11: -0.2 },
    mix: { lead: 0.5, arp: 0.15, bass: 0.4, pad: 0.05, drums: 0.55, wet: 0.24 },
    chords: { A: ['Am', 'Am', 'G5', 'Am', 'C', 'D5', 'G5', 'Am'], B: ['E5', 'Am', 'D5', 'G5', 'C', 'Am', 'E5', 'Am'] },
    A: ['E5/4 E5/2 F#5/2 G5/2 F#5/2 E5/6', 'D5/2 E5/2 C5/4 D5/2 C5/2 B4/2 A4/4', 'B4/2 D5/2 G5/4 F#5/2 E5/2 D5/6', 'C5/2 D5/2 E5/4 C5/2 B4/2 A4/6',
      'G5/4 G5/2 A5/2 G5/2 F#5/2 E5/6', 'F#5/2 E5/2 D5/4 E5/2 F#5/2 D5/6', 'E5/2 D5/2 B4/4 D5/2 C5/2 B4/6', 'C5/2 B4/2 A4/4 G4/2 B4/2 A4/6'],
    A2: ['A5/4 G5/2 A5/2 B5/2 A5/2 G5/6', 'F#5/2 G5/2 A5/4 F#5/2 E5/2 D5/6', 'G5/2 F#5/2 E5/4 D5/2 B4/2 D5/6', 'C5/2 D5/2 B4/4 C5/2 B4/2 A4/6'],
    B: ['B5/4 A5/2 G5/2 A5/4 E5/6', 'A5/2 G5/2 E5/4 G5/2 F#5/2 E5/6', 'D5/2 F#5/2 A5/4 G5/2 F#5/2 E5/2 F#5/4', 'G5/6 E5/2 D5/4 -/2 D5/4',
      'E5/2 G5/2 C6/4 B5/2 A5/2 G5/6', 'A5/2 G5/2 E5/4 D5/2 C5/2 E5/6', 'D5/2 E5/2 G5/2 E5/2 D5/2 B4/2 D5/6', 'C5/2 B4/2 A4/8 -/6'],
    bass: ['R.......5...R.....', 'R...5...R...R...5.'],
    arps: ['..1...1...1...1.2.', '0.1.2.1.0.1.2.1.0.'],
    drums: { shaker: 'x...x...x...x.x.x.', dum: 'X.......x.........', tek: '....x.......X...x.' },
  },
  { // Winter: F major waltz for a music box, with sleigh bells
    id: 'kis', step: 60 / 126 / 4, steps: 12, swing: 0, tonic: 5, penta: [0, 2, 4, 7, 9], ladder: 65, lead: 'celesta', lead2: 'kalimba', lead2Shift: -12, arp: 'celesta', arpLow: 65, bassLow: 41, padLow: 53,
    mix: { lead: 0.36, arp: 0.13, bass: 0.38, pad: 0.06, drums: 0.4, wet: 0.36 },
    chords: { A: ['F', 'Dm', 'Bb', 'C', 'F', 'Am', 'Bb C', 'F'], B: ['Bb', 'F', 'Gm', 'Dm', 'Bb', 'F', 'Gm', 'C'] },
    A: ['A5/4 C6/4 F6/4', 'E6/4 D6/2 C6/2 A5/4', 'Bb5/4 D6/4 F6/4', 'E6/6 G5/2 C6/4', 'A5/4 C6/4 A6/4', 'G6/4 E6/2 C6/2 E6/4', 'D6/4 Bb5/2 C6/2 E6/2 G6/2', 'F6/8 -/4'],
    A2: ['C6/2 F6/2 A6/4 F6/4', 'E6/2 C6/2 A5/4 C6/4', 'D6/2 F6/2 D6/2 E6/2 C6/2 G5/2', 'A5/2 C6/2 F6/4 -/4'],
    B: ['F6/6 D6/2 Bb5/4', 'C6/8 A5/4', 'Bb5/4 D6/4 G6/4', 'F6/6 E6/2 D6/4', 'D6/4 F6/4 Bb6/4', 'A6/4 F6/2 C6/2 A5/4', 'Bb5/2 D6/2 G6/4 F6/4', 'E6/4 G6/4 C6/4'],
    bass: ['R...........', 'R.......5...'],
    arps: ['....1...2...', '0.1.2.3.2.1.'],
    drums: { bells: 'X...x...x...', kick: 'x...........' },
  },
  { // Stars: C major floating over F, slow, running synth arpeggio
    id: 'yildiz', step: 60 / 92 / 4, steps: 16, swing: 0, tonic: 0, penta: [0, 2, 4, 7, 9], ladder: 60, lead: 'star', lead2: 'celesta', arp: 'star', arpLow: 60, bassLow: 36, padLow: 52,
    mix: { lead: 0.46, arp: 0.16, bass: 0.36, pad: 0.07, drums: 0.36, wet: 0.45 },
    chords: { A: ['Fmaj7', 'G6', 'Em7', 'Am7', 'Fmaj7', 'G6', 'Cmaj7', 'Cmaj7'], B: ['Am7', 'Em7', 'Fmaj7', 'Cmaj7', 'Dm', 'Em7', 'Fmaj7', 'G6'] },
    A: ['E5/6 C5/2 G5/8', 'D5/6 B4/2 G5/4 A5/4', 'B5/8 G5/4 E5/4', 'C6/6 B5/2 G5/8', 'A5/6 G5/2 E5/4 C5/4', 'D5/4 G5/4 B5/4 D6/4', 'E6/8 D6/4 B5/4', 'G5/12 -/4'],
    A2: ['C6/6 A5/2 G5/4 E5/4', 'B5/4 A5/4 G5/4 D5/4', 'E5/6 G5/2 B5/4 D6/4', 'C6/12 -/4'],
    B: ['E5/4 A5/4 C6/8', 'B5/6 A5/2 G5/8', 'A5/4 C6/4 E6/8', 'D6/4 C6/4 G5/8', 'F5/4 A5/4 D6/6 C6/2', 'B5/8 G5/4 E5/4', 'C6/6 A5/2 F5/8', 'G5/4 B5/4 D6/8'],
    bass: ['R.........R.....', 'R.....5...R.....'],
    arps: ['0123432101234321', '0214235402142354'],
    drums: { kick: 'x.......x.......', shaker: '....x.......x...' },
  },
];
for (const s of SONGS) {
  const a = s.A.map(parseBar);
  s.bars = { A: a, A2: a.slice(0, 4).concat(s.A2.map(parseBar)), B: s.B.map(parseBar) };
  const ch = (list) => list.map((b) => b.split(' ').map(parseChord));
  s.harmony = { A: ch(s.chords.A), A2: ch(s.chords.A), B: ch(s.chords.B) };
}
const FORM = ['A', 'A2', 'B', 'A2'];

// ---------------------------------------------------------------- instruments (plain maths -> Float32Array)
export const RATE = 32000;
// Modal instruments: [ratio, level, decay time constant in s]
const MODAL = {
  kalimba: { len: 1.5, click: 0.12, modes: [[1, 0.8, 0.42], [2, 0.14, 0.2], [5.42, 0.13, 0.06], [8.9, 0.05, 0.025]] },
  marimba: { len: 0.9, click: 0.16, modes: [[1, 0.85, 0.2], [3.93, 0.2, 0.05], [9.2, 0.07, 0.018]] },
  celesta: { len: 2, click: 0.04, modes: [[1, 0.62, 0.55], [1.003, 0.2, 0.5], [3, 0.09, 0.25], [6.24, 0.07, 0.08]] },
  star: { len: 1.9, click: 0, soft: 0.012, modes: [[1, 0.42, 0.5], [1.005, 0.36, 0.5], [2.001, 0.16, 0.3], [2.995, 0.1, 0.2], [5.01, 0.04, 0.12]] },
  bass: { len: 1.1, click: 0.03, soft: 0.006, modes: [[1, 0.75, 0.32], [2, 0.3, 0.22], [3, 0.16, 0.13], [4, 0.06, 0.08]] },
};
const STRING = { saz: { len: 1.4, damp: 0.42, keep: 0.45, bright: 0.62, twin: 1.004 }, nylon: { len: 0.9, damp: 0.5, keep: 0.24, bright: 0.35, twin: 0 } };

function ends(buf, soft) {                         // short fades so nothing clicks
  const a = Math.max(8, Math.floor(soft * RATE)), z = Math.floor(0.03 * RATE), n = buf.length;
  for (let i = 0; i < a; i++) buf[i] *= i / a;
  for (let i = 0; i < z; i++) buf[n - 1 - i] *= i / z;
  return buf;
}
function pluck(buf, freq, o, level, rng) {         // Karplus-Strong string
  const P = RATE / freq, b = o.damp, g = 10 ** (-3 / (freq * o.keep * 3.2)), n = buf.length, y = new Float32Array(n);
  let lp = 0;
  const at = (x) => { if (x < 0) return 0; const i = Math.floor(x), f = x - i; return y[i] * (1 - f) + (i + 1 < n ? y[i + 1] : 0) * f; };
  for (let i = 0; i < n; i++) {
    let e = 0;
    if (i < P) { lp += o.bright * (rng() * 2 - 1 - lp); e = lp; }
    y[i] = e + g * ((1 - b) * at(i - P + b) + b * at(i - P + b - 1));
  }
  for (let i = 0; i < n; i++) buf[i] += y[i] * level;
}
export function renderInstrument(name, midi) {
  const freq = midiToFreq(midi), rng = makeRng(midi * 31 + name.length);
  if (STRING[name]) {
    const o = STRING[name], buf = new Float32Array(Math.floor(o.len * RATE));
    pluck(buf, freq, o, 1, rng);
    if (o.twin) pluck(buf, freq * o.twin, o, 0.6, rng);
    let peak = 1e-6;
    for (const v of buf) peak = Math.max(peak, Math.abs(v));
    for (let i = 0; i < buf.length; i++) buf[i] *= 0.8 / peak;
    return ends(buf, 0.0015);
  }
  const o = MODAL[name], n = Math.floor(o.len * RATE), buf = new Float32Array(n);
  const reach = clamp(1.35 - (midi - 60) / 60, 0.7, 1.5);     // low notes ring longer
  for (const [ratio, amp, tau] of o.modes) {
    const f = freq * ratio;
    if (f > RATE * 0.42) continue;
    // Decaying sine by recurrence: cheap enough to run inside the first tap.
    const w = 2 * Math.PI * f / RATE, r = Math.exp(-1 / (tau * reach * RATE)), k = 2 * r * Math.cos(w), r2 = r * r;
    let y1 = 0, y0 = amp * r * Math.sin(w);
    for (let i = 1; i < n; i++) { buf[i] += y0; const y = k * y0 - r2 * y1; y1 = y0; y0 = y; }
  }
  if (o.click) for (let i = 0, lp = 0; i < 260; i++) { lp += 0.35 * (rng() * 2 - 1 - lp); buf[i] += lp * o.click * (1 - i / 260); }
  return ends(buf, o.soft || 0.0012);
}
// Drums. sweep: [from Hz, to Hz, sweep time, decay, level]; noise: [decay, level, highpass 0..1]
const DRUM = {
  shaker: { len: 0.09, noise: [0.022, 0.5, 0.9], soft: 0.008 },
  kick: { len: 0.28, sweep: [130, 52, 0.03, 0.075, 0.9], noise: [0.004, 0.1, 0.2] },
  wood: { len: 0.1, sweep: [980, 900, 0.01, 0.018, 0.4], noise: [0.004, 0.15, 0.3] },
  clave: { len: 0.12, sweep: [1850, 1850, 0.01, 0.022, 0.24] },
  congaH: { len: 0.26, sweep: [370, 318, 0.02, 0.055, 0.5], noise: [0.008, 0.18, 0.2] },
  congaL: { len: 0.34, sweep: [240, 198, 0.03, 0.08, 0.55], noise: [0.008, 0.12, 0.2] },
  dum: { len: 0.4, sweep: [150, 88, 0.03, 0.11, 0.8], noise: [0.008, 0.12, 0.1] },
  tek: { len: 0.14, sweep: [900, 700, 0.01, 0.016, 0.2], noise: [0.026, 0.4, 0.6] },
  bells: { len: 0.24, noise: [0.02, 0.1, 0.95], ring: [[4210, 0.1], [5330, 0.08], [6170, 0.07], [7480, 0.05]] },
};
export function renderDrum(name) {
  const o = DRUM[name], n = Math.floor(o.len * RATE), buf = new Float32Array(n), rng = makeRng(name.length * 977 + n);
  if (o.sweep) { const [a, b, st, dec, lvl] = o.sweep; let ph = 0; for (let i = 0; i < n; i++) { const t = i / RATE; ph += 2 * Math.PI * (b + (a - b) * Math.exp(-t / st)) / RATE; buf[i] += Math.sin(ph) * lvl * Math.exp(-t / dec); } }
  if (o.noise) { const [dec, lvl, hp] = o.noise; let prev = 0; for (let i = 0; i < n; i++) { const w = rng() * 2 - 1; buf[i] += (w - prev * hp) * 0.6 * lvl * Math.exp(-i / RATE / dec); prev = w; } }
  if (o.ring) for (const [f, l] of o.ring) for (let i = 0; i < n; i++) buf[i] += Math.sin(2 * Math.PI * f * i / RATE) * l * Math.exp(-i / RATE / 0.05);
  return ends(buf, o.soft || 0.0006);
}

// ---------------------------------------------------------------- engine: works on a live or an offline context
const MUSIC_VOL = 0.5, SFX_VOL = 0.62, MUSIC_VOICES = 44, SFX_VOICES = 26;

export function createEngine(ctx) {
  const gain = (v, to) => { const g = ctx.createGain(); g.gain.value = v; if (to) g.connect(to); return g; };
  // master fade -> compressor -> speakers
  const comp = ctx.createDynamicsCompressor();
  comp.threshold.value = -16; comp.knee.value = 12; comp.ratio.value = 5; comp.attack.value = 0.004; comp.release.value = 0.18;
  const out = gain(0.8, ctx.destination);
  comp.connect(out);
  const master = gain(1, comp);
  const duckBus = gain(1, master), musicBus = gain(MUSIC_VOL, duckBus), sfxBus = gain(SFX_VOL, master);
  // One shared small room for everything
  const room = ctx.createConvolver();
  {
    const n = Math.floor(ctx.sampleRate * 1.3), ir = ctx.createBuffer(2, n, ctx.sampleRate), rng = makeRng(7);
    for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); let lp = 0; for (let i = 0; i < n; i++) { const t = i / n; lp += (0.55 - 0.45 * t) * (rng() * 2 - 1 - lp); d[i] = lp * (1 - t) ** 3; } }
    room.buffer = ir;
  }
  const roomMusic = gain(1, room), roomSfx = gain(0.16, room);
  room.connect(gain(0.8, master));
  sfxBus.connect(roomSfx);

  // ---- buffers and voices
  const cache = new Map(), rng = makeRng(20251), endsAt = { music: [], sfx: [] };
  function buffer(key, make) {
    let b = cache.get(key);
    if (!b) { const d = make(); b = ctx.createBuffer(1, d.length, RATE); b.getChannelData(0).set(d); cache.set(key, b); }
    return b;
  }
  // Polyphony limit by end times; false = drop the note.
  function room4(kind, t, end) {
    const list = endsAt[kind], max = kind === 'music' ? MUSIC_VOICES : SFX_VOICES;
    let k = 0;
    for (let i = 0; i < list.length; i++) if (list[i] > t) list[k++] = list[i];
    list.length = k;
    if (k >= max) return false;
    list.push(end);
    return true;
  }
  const cleanup = (src, ...nodes) => { src.onended = () => { src.disconnect(); for (const n of nodes) n.disconnect(); }; };
  function sample(kind, buf, rate, t, vol, to, dur = 0) {
    const life = buf.duration / rate, end = t + (dur ? Math.min(life, dur + 0.15) : life);
    if (vol <= 0 || !room4(kind, t, end)) return;
    const s = ctx.createBufferSource(), g = gain(vol, to);
    s.buffer = buf; s.playbackRate.value = rate; s.connect(g);
    if (dur && dur < life) g.gain.setTargetAtTime(0, t + dur, 0.045);
    cleanup(s, g);
    s.start(t); s.stop(end + 0.02);
  }
  function note(kind, inst, midi, t, vol, to, dur) {
    const base = Math.round(midi / 6) * 6;
    sample(kind, buffer(inst + base, () => renderInstrument(inst, base)), 2 ** ((midi - base) / 12), t, vol, to, dur);
  }
  const drum = (kind, name, t, vol, to, rate = 1) => sample(kind, buffer(name, () => renderDrum(name)), rate, t, vol, to);
  // Oscillator with a pitch path [[time, Hz], ...] and a plain envelope
  function tone(kind, type, path, t, dur, vol, to, o = {}) {
    if (!room4(kind, t, t + dur)) return;
    const s = ctx.createOscillator(), g = gain(0, null), extra = [g];
    s.type = type;
    s.frequency.setValueAtTime(path[0][1], t);
    for (let i = 1; i < path.length; i++) s.frequency.exponentialRampToValueAtTime(path[i][1], t + path[i][0]);
    const a = o.attack || 0.006, hold = o.hold || 0;
    g.gain.setValueAtTime(0, t);
    g.gain.linearRampToValueAtTime(vol, t + a);
    if (hold) g.gain.setValueAtTime(vol, t + a + hold);
    g.gain.exponentialRampToValueAtTime(vol * 0.001, t + dur);
    if (o.vib) {
      const l = ctx.createOscillator(), lg = gain(0, s.detune);
      l.frequency.value = o.vib[0]; lg.gain.setValueAtTime(0, t); lg.gain.linearRampToValueAtTime(o.vib[1], t + (o.vib[2] || 0.01));
      l.connect(lg); l.start(t); l.stop(t + dur + 0.02); extra.push(l, lg);
    }
    if (o.lp) {
      const f = ctx.createBiquadFilter(); f.type = 'lowpass'; f.Q.value = o.q || 1;
      f.frequency.setValueAtTime(o.lp[0], t); f.frequency.exponentialRampToValueAtTime(o.lp[1], t + dur);
      s.connect(f); f.connect(g); extra.push(f);
    } else s.connect(g);
    g.connect(to);
    cleanup(s, ...extra);
    s.start(t); s.stop(t + dur + 0.02);
  }
  const hiss = buffer('hiss', () => { const d = new Float32Array(RATE); for (let i = 0; i < RATE; i++) d[i] = rng() * 2 - 1; return d; });
  function noise(t, dur, vol, f0, f1, o = {}) {      // filtered noise, sfx only
    if (!room4('sfx', t, t + dur)) return;
    const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = gain(0, sfxBus);
    s.buffer = hiss; s.loop = true;
    f.type = o.type || 'bandpass'; f.Q.value = o.q || 1;
    f.frequency.setValueAtTime(f0, t); f.frequency.exponentialRampToValueAtTime(f1, t + dur);
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol, t + (o.attack || 0.004));
    g.gain.exponentialRampToValueAtTime(vol * 0.001, t + dur);
    s.connect(f); f.connect(g); cleanup(s, f, g);
    s.start(t, rng() * 0.8); s.stop(t + dur + 0.02);
  }

  // ---- music
  let song = null, songN = 0, wanted = 0, parts = null, bar = 0, step = 0, nextT = 0, stretch = 1, musicOn = true;
  let chordNow = SONGS[0].harmony.A[0][0], chordNext = null, chordNextT = 0;
  function openSong(n, t) {
    if (parts) {                                     // old band fades out while its last notes ring
      const old = parts;
      old.bus.gain.setValueAtTime(1, t); old.bus.gain.linearRampToValueAtTime(0, t + 1.4);
      old.retire = t + 3;
      retired.push(old);
    }
    const first = !song;
    songN = n; song = SONGS[n % SONGS.length]; bar = 0; step = 0;
    stretch = 1 / (1 + 0.035 * Math.min(4, Math.floor(n / SONGS.length)));   // later laps are a bit livelier
    const bus = gain(1, musicBus), nodes = [bus];
    bus.gain.setValueAtTime(first ? 0.0001 : 0.25, t); bus.gain.linearRampToValueAtTime(1, t + (first ? 0.5 : 1.2));
    const m = song.mix, send = gain(m.wet, null), wetIn = gain(1, null);
    bus.connect(send); send.connect(wetIn); wetIn.connect(musicSend); nodes.push(send, wetIn);
    const part = (vol, pan) => {
      const g = gain(vol, null);
      nodes.push(g);
      if (ctx.createStereoPanner && pan) { const p = ctx.createStereoPanner(); p.pan.value = pan; g.connect(p); p.connect(bus); nodes.push(p); } else g.connect(bus);
      return g;
    };
    const padLp = ctx.createBiquadFilter(); padLp.type = 'lowpass'; padLp.frequency.value = 1100; padLp.connect(bus); nodes.push(padLp);
    const pad = gain(m.pad, padLp); nodes.push(pad);
    parts = { bus, nodes, pad, lead: part(m.lead, -0.12), arp: part(m.arp, 0.34), bass: part(m.bass, 0), drums: part(m.drums, -0.2), retire: 0 };
  }
  const retired = [];
  // The room send follows the music switch and the ducking too.
  const musicSend = gain(MUSIC_VOL, roomMusic);

  function playPad(chord, t, dur) {
    for (const m of voicing(chord, song.padLow, Math.min(4, chord.tones.length + 1))) {
      const f = midiToFreq(m + (song.bend?.[m % 12] || 0));
      for (const [d, type] of [[-5, 'triangle'], [6, 'sawtooth']]) {
        if (!room4('music', t, t + dur + 0.7)) return;
        const s = ctx.createOscillator(), g = gain(0, parts.pad), v = type === 'sawtooth' ? 0.35 : 1;
        s.type = type; s.frequency.value = f; s.detune.value = d;
        g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(v, t + Math.min(0.5, dur * 0.4));
        g.gain.setValueAtTime(v, t + dur - 0.05); g.gain.linearRampToValueAtTime(0, t + dur + 0.6);
        s.connect(g); cleanup(s, g); s.start(t); s.stop(t + dur + 0.65);
      }
    }
  }
  function playLead(inst, midi, t, len, vol) {
    const m = midi + (song.bend?.[midi % 12] || 0);
    if (inst === 'ney') {                            // breathy reed flute
      const f = midiToFreq(m), d = Math.max(0.16, len);
      tone('music', 'sine', [[0, f * 0.975], [0.05, f]], t, d + 0.12, vol * 0.5, parts.lead, { attack: 0.045, hold: d * 0.6, vib: [5.2, 16, 0.35] });
      tone('music', 'triangle', [[0, f * 0.975], [0.05, f]], t, d + 0.1, vol * 0.22, parts.lead, { attack: 0.05, hold: d * 0.55, vib: [5.2, 16, 0.35] });
    } else note('music', inst, m, t, vol, parts.lead);
  }
  function playStep(t) {
    const pass = Math.floor(bar / 8), b = bar % 8, sec = FORM[pass % 4], lap = Math.floor(pass / 4), sd = song.step * stretch;
    const chords = song.harmony[sec][b], half = song.steps / chords.length;
    const chord = chords[Math.min(chords.length - 1, Math.floor(step / half))];
    if (step % half === 0) {
      if (chordNext) chordNow = chordNext;
      chordNext = chord; chordNextT = t;
      if (musicOn) playPad(chord, t, half * sd);
    }
    if (!musicOn) return;
    const human = () => rng() * 0.006, vel = () => 0.9 + rng() * 0.16;
    const strong = step === 0 ? 1.08 : step % 4 === 0 ? 1 : 0.88;
    // Melody. The timbre changes for B; the last A gets a soft harmony below, later laps an echo above.
    for (const n of song.bars[sec][b].notes) {
      if (n.at !== step) continue;
      const second = sec === 'B' || (lap % 2 === 1 && pass % 4 === 1), inst = second ? song.lead2 : song.lead;
      const midi = n.midi + (second ? song.lead2Shift || 0 : 0), v = 0.62 * strong * vel();
      playLead(inst, midi, t + human(), n.len * sd, v);
      if (pass % 4 === 3 && n.len >= 3) {
        const low = voicing(chord, midi - 9, 1)[0];
        if (low < midi) note('music', song.lead, low + (song.bend?.[low % 12] || 0), t + human(), v * 0.42, parts.lead);
      }
      if (lap % 2 === 1 && n.len >= 4 && !second) note('music', song.lead, midi + 12, t + sd * 2, v * 0.22, parts.arp);
    }
    // Chord figure: sparse on the first A, running afterwards
    const arp = song.arps[(pass + lap) % 2 === 0 && pass % 4 === 0 ? 0 : 1], a = arp[step];
    if (a !== '.') { const m = voicing(chord, song.arpLow, +a + 1)[+a]; note('music', song.arp, m + (song.bend?.[m % 12] || 0), t + human(), 0.6 * vel() * (step % 4 ? 0.85 : 1), parts.arp); }
    // Bass
    const c = song.bass[(b >> 1) % 2][step];
    if (c !== '.') { let m = voicing({ tones: [chord.root] }, song.bassLow, 1)[0]; if (c === '5') m += m + 7 > song.bassLow + 14 ? -5 : 7; if (c === 'o') m += 12; note('music', 'bass', m, t, 0.75 * vel(), parts.bass, sd * (song.steps > 12 ? 5 : 9)); }
    // Drums: shaker and heartbeat first, the full kit from the second pass, a tiny fill in bar 8
    for (const name in song.drums) {
      const d = song.drums[name][step], full = pass > 0 || name === 'shaker' || name === 'kick' || name === 'dum' || name === 'bells' || b >= 4;
      if (d !== '.' && full) drum('music', name, t + human(), (d === 'X' ? 0.62 : 0.36) * vel(), parts.drums, 0.97 + rng() * 0.06);
    }
    if (b === 7 && step >= song.steps - 4 && song.id !== 'yildiz' && song.id !== 'kis') {
      const f = song.id === 'yaz' ? 'congaH' : song.id === 'sonbahar' ? 'tek' : 'wood';
      drum('music', f, t, 0.16 + 0.05 * (step - song.steps + 4), parts.drums, 0.9 + 0.07 * (step - song.steps + 4));
    }
  }
  // Schedules every step that starts before `until`. Late steps (sleeping tab) are skipped, the grid stays.
  function schedule(until, now) {
    if (!song) { nextT = now + 0.08; openSong(wanted, nextT); }
    while (nextT < until) {
      if (step === 0 && wanted !== songN) {
        const same = wanted % SONGS.length === songN % SONGS.length && Math.floor(wanted / 5) === Math.floor(songN / 5);
        if (!same) openSong(wanted, Math.max(nextT, now));
      }
      const sd = song.step * stretch;
      if (nextT >= now - 0.02) playStep(Math.max(now, nextT + (step % 2 ? song.swing * sd : 0)));
      nextT += sd;
      if (++step >= song.steps) { step = 0; bar++; }
    }
    for (let i = retired.length - 1; i >= 0; i--) if (retired[i].retire < now) { for (const n of retired[i].nodes) n.disconnect(); retired.splice(i, 1); }
  }
  const chordAt = (t) => (chordNext && t >= chordNextT ? chordNext : chordNow);
  const songOr = () => song || SONGS[wanted % SONGS.length];

  // Linear ramp from wherever the value is now (cancelAndHold is missing in some browsers).
  function ramp(p, to, t, time) { const v = p.value; p.cancelScheduledValues(t); p.setValueAtTime(v, t); p.linearRampToValueAtTime(to, t + time); }
  function duck(level, t, hold, back) {
    for (const [p, full] of [[duckBus.gain, 1], [roomMusic.gain, 1]]) {
      ramp(p, level * full, t, 0.12);
      if (hold) { p.setValueAtTime(level * full, t + 0.12 + hold); p.linearRampToValueAtTime(full, t + 0.12 + hold + back); }
    }
  }

  // ---- effects. d = event data, t = time, k = loudness factor
  const ping = (inst, midi, t, vol, dur) => note('sfx', inst, midi, t, vol, sfxBus, dur);
  const swoop = (type, path, t, dur, vol, o) => tone('sfx', type, path, t, dur, vol, sfxBus, o);
  let lastCollect = 0;
  const LAND = {
    dal(t, k, ct) { ping('marimba', ct[0], t, 0.28 * k, 0.22); drum('sfx', 'wood', t, 0.24 * k, sfxBus, 0.62 + rng() * 0.08); },
    hareketli(t, k, ct) { ping('marimba', ct[1], t, 0.26 * k, 0.22); drum('sfx', 'wood', t, 0.24 * k, sfxBus, 0.8 + rng() * 0.08); },
    mantar(t, k) { const f = 170 + rng() * 14; swoop('sine', [[0, f], [0.07, f * 0.8], [0.34, f * 3.1]], t, 0.42, 0.25 * k, { vib: [17, 130], hold: 0.16 }); swoop('triangle', [[0, f * 2], [0.34, f * 5.6]], t, 0.3, 0.07 * k); },
    yaprak(t, k) { noise(t, 0.12, 0.95 * k, 2600, 4200, { q: 0.8 }); noise(t + 0.05, 0.14, 0.6 * k, 4600, 3000, { q: 0.9 }); swoop('sine', [[0, 300], [0.08, 210]], t, 0.1, 0.22 * k); },
    buz(t, k, ct) { ping('celesta', ct[1] + 12, t, 0.2 * k, 0.4); ping('celesta', ct[2] + 12, t + 0.045, 0.14 * k, 0.4); noise(t, 0.05, 0.12 * k, 6500, 5200, { q: 2 }); },
    recine(t, k) { const f = 150 + rng() * 16; swoop('sawtooth', [[0, f], [0.1, f * 0.62], [0.24, f * 1.25]], t, 0.28, 0.45 * k, { lp: [300, 1500], q: 7 }); swoop('sine', [[0, f * 1.6], [0.12, f * 0.8]], t, 0.16, 0.3 * k); },
    yildiz(t, k, ct) { ping('star', ct[2] + 12, t, 0.26 * k, 0.5); ping('star', ct[2] + 24, t + 0.06, 0.12 * k, 0.4); },
  };
  const FX = {
    land(d, t, k) { (LAND[d.kind] || LAND[d.platform?.type] || LAND.dal)(t, k, voicing(chordAt(t), 62, 3)); },
    break(d, t, k) { for (let i = 0; i < 5; i++) noise(t + 0.03 + i * 0.035 + rng() * 0.015, 0.06, (1.3 - i * 0.18) * k, 3600 - i * 480, 2200 - i * 260, { q: 2.2 }); swoop('triangle', [[0, 330], [0.2, 140]], t + 0.03, 0.2, 0.14 * k); },
    collect(d, t, k) {
      const m = ladderNote(songOr(), d.combo || 1), c = voicing(chordAt(t), m + 3, 1)[0], gap = t - lastCollect;
      const v = gap < 0.09 ? 0.6 : 1;                 // magnet streams stay polite
      lastCollect = t;
      ping('kalimba', m + 12, t, 0.4 * v * k, 0.5); ping('celesta', c + 12, t + 0.055, 0.2 * v * k, 0.4);
    },
    power(d, t, k) {
      const ct = voicing(chordAt(t), 60, 6), type = d.type || d.item?.type;
      if (type === 'ucus') { noise(t, 0.9, 0.3 * k, 500, 4200, { q: 1.2, attack: 0.25 }); ct.forEach((m, i) => ping('celesta', m + 12, t + i * 0.065, 0.24 * k, 0.6)); }
      else if (type === 'kalkan') { drum('sfx', 'dum', t, 0.42 * k, sfxBus, 1.3); [0, 1, 2, 3].forEach((i) => ping('marimba', ct[i], t + i * 0.045, 0.34 * k)); swoop('triangle', [[0, midiToFreq(ct[0])], [0.5, midiToFreq(ct[0])]], t, 0.6, 0.18 * k, { attack: 0.08, hold: 0.15 }); }
      else { const f = midiToFreq(ct[0]); swoop('triangle', [[0, f], [0.5, f * 2]], t, 0.62, 0.26 * k, { vib: [11, 90], hold: 0.25 }); [2, 4].forEach((i, j) => ping('star', ct[i] + 12, t + 0.18 + j * 0.14, 0.26 * k, 0.6)); }
    },
    powerEnd(d, t, k) { const ct = voicing(chordAt(t), 60, 3); ping('kalimba', ct[2], t, 0.3 * k, 0.4); ping('kalimba', ct[0], t + 0.12, 0.3 * k, 0.5); },
    stomp(d, t, k) { swoop('sine', [[0, 520], [0.07, 150], [0.24, 620]], t, 0.28, 0.42 * k, { hold: 0.1 }); noise(t, 0.08, 0.32 * k, 1400, 500, { q: 1 }); ping('marimba', voicing(chordAt(t), 72, 1)[0], t + 0.09, 0.36 * k); },
    hit(d, t, k) {
      if (d.shielded) { drum('sfx', 'wood', t, 0.4 * k, sfxBus, 0.7); return; }
      drum('sfx', 'kick', t, 0.6 * k, sfxBus, 1.5); swoop('sawtooth', [[0, 330], [0.18, 90]], t, 0.26, 0.6 * k, { lp: [2600, 700], hold: 0.1 }); noise(t, 0.12, 0.9 * k, 1600, 600);
    },
    shieldBreak(d, t, k) { noise(t, 0.16, 0.34 * k, 5200, 2400, { q: 1.2 }); const ct = voicing(chordAt(t), 72, 4); for (let i = 3; i >= 0; i--) ping('celesta', ct[i] + 7 * (i === 3), t + (3 - i) * 0.05, 0.26 * k, 0.5); drum('sfx', 'tek', t, 0.4 * k, sfxBus, 0.8); },
    death(d, t, k) {
      duck(0.22, t, 1.0, 1.6);
      const s = t + (d.reason === 'enemy' ? 0.16 : 0);   // slide whistle down, then a small "boink"
      swoop('triangle', [[0, 1050], [0.1, 1180], [0.85, 190]], s, 0.95, 0.4 * k, { attack: 0.03, hold: 0.55, vib: [7.5, 65, 0.6] });
      swoop('sine', [[0, 210], [0.05, 150], [0.2, 330]], s + 0.92, 0.26, 0.45 * k, { hold: 0.08 });
      drum('sfx', 'kick', s + 0.92, 0.4 * k, sfxBus, 1.2);
    },
    season(d, t, k) { noise(t, 1.1, 0.2 * k, 700, 7000, { q: 1.4, attack: 0.7 }); for (let i = 0; i < 13; i++) ping('celesta', ladderNote(songOr(), i + 1) + 12, t + i * 0.062, (0.1 + i * 0.011) * k, 0.5); },
    record(d, t, k) {
      const s = songOr(), minor = s.penta.includes(3), base = 60 + s.tonic - (s.tonic > 7 ? 12 : 0);
      const lick = [[0, 0], [0.13, 0], [0.26, minor ? 3 : 4], [0.39, 7], [0.62, minor ? 3 : 4], [0.75, 12]];
      duck(0.55, t, 1.0, 0.8);
      for (const [at, iv] of lick) {
        const f = midiToFreq(base + iv), last = iv === 12, dur = last ? 0.8 : 0.17;
        swoop('sawtooth', [[0, f], [dur, f]], t + at, dur, 0.17 * k, { attack: 0.015, hold: dur * 0.5, lp: [2600, 900] });
        ping('celesta', base + iv + 12, t + at, 0.26 * k, last ? 1 : 0.3);
      }
      ping('celesta', base + 31, t + 0.85, 0.18 * k); ping('celesta', base + 36, t + 0.95, 0.16 * k);
    },
    ui(d, t, k) { ping('marimba', 79, t, 0.3 * k, 0.12); drum('sfx', 'wood', t, 0.16 * k, sfxBus, 1.1); },
    start(d, t, k) { duck(1, t, 0, 0); voicing(chordAt(t), 67, 4).forEach((m, i) => ping('kalimba', m, t + i * 0.075, 0.27 * k)); },
  };

  return {
    schedule,
    play(name, data, t, k = 1) { FX[name]?.(data || {}, t, k); },
    setSeason(n) { wanted = Math.max(0, Math.floor(n) || 0); },
    setMusic(v, t) { musicOn = v; ramp(musicBus.gain, v ? MUSIC_VOL : 0, t, 0.25); ramp(musicSend.gain, v ? MUSIC_VOL : 0, t, 0.25); },
    setSfx(v, t) { ramp(sfxBus.gain, v ? SFX_VOL : 0, t, 0.05); },
    fade(v, t, time) { ramp(master.gain, v, t, time); },
    get info() { return { song: song?.id, bar, step, nextT, voices: endsAt.music.length, sfxVoices: endsAt.sfx.length, retired: retired.length, buffers: cache.size }; },
  };
}

// ---------------------------------------------------------------- public module
export function createAudio(bus) {
  let ctx = null, engine = null, dead = false, music = true, sfx = true, season = 0, paused = false, inRun = false;
  let wokeAt = -1e9, clickAt = -1e9, sleepTimer = 0;
  const wall = () => (typeof performance !== 'undefined' ? performance.now() : Date.now());
  const safe = (f) => { try { return f(); } catch (e) { if (typeof console !== 'undefined') console.warn('ses:', e?.message); } };

  function create() {
    if (ctx || dead) return;
    const AC = globalThis.AudioContext || globalThis.webkitAudioContext;
    if (!AC) { dead = true; return; }
    try {
      try { ctx = new AC({ latencyHint: 'interactive' }); } catch { ctx = new AC(); }
      engine = createEngine(ctx);
      engine.setSeason(season);
      if (!music) engine.setMusic(false, ctx.currentTime);
      if (!sfx) engine.setSfx(false, ctx.currentTime);
      const s = ctx.createBufferSource();             // iOS wants a sound started inside the gesture
      s.buffer = ctx.createBuffer(1, 1, 22050); s.connect(ctx.destination); s.start(0);
      setInterval(tick, 60);
    } catch (e) { dead = true; ctx = engine = null; }
  }
  function resume() {
    if (!ctx || paused || ctx.state === 'running') return;
    wokeAt = wall();
    safe(() => ctx.resume()?.catch?.(() => {}));      // also from iOS "interrupted" after a call
  }
  // While paused the context clock stands still, so the note grid stays in sync by itself.
  function tick() { if (ctx.state === 'running' && !paused) safe(() => engine.schedule(ctx.currentTime + 0.28, ctx.currentTime)); }
  function fx(name, data, k) {
    if (!engine || !sfx || paused) return;
    // Not running yet but just woken: the clock is frozen, the sound comes out with the resume.
    if (ctx.state !== 'running' && wall() - wokeAt > 800) return;
    safe(() => engine.play(name, data, ctx.currentTime + 0.004, k));
  }
  // The first tap anywhere starts the menu music; later taps wake a context the system put to sleep.
  const gesture = () => { if (!paused) { create(); resume(); } };
  if (typeof addEventListener === 'function') for (const e of ['pointerup', 'touchend', 'click', 'keydown']) safe(() => addEventListener(e, gesture, { capture: true, passive: true }));

  for (const name of ['break', 'collect', 'power', 'powerEnd', 'stomp', 'hit', 'shieldBreak', 'season', 'record']) bus.on(name, (d) => fx(name, d));
  bus.on('land', (d) => fx('land', d, inRun ? 1 : 0.3));   // the squirrel also bounces behind the menu
  bus.on('start', () => { inRun = true; fx('start'); });
  bus.on('death', (d) => fx('death', d));
  bus.on('ui', () => { clickAt = wall(); fx('ui'); });

  return {
    unlock() { paused = false; create(); wake(); },
    setMusic(v) { music = !!v; if (engine) safe(() => engine.setMusic(music, ctx.currentTime)); },
    setSfx(v) { sfx = !!v; if (engine) safe(() => engine.setSfx(sfx, ctx.currentTime)); },
    setSeason(n) { season = Math.max(0, Math.floor(n) || 0); if (season === 0) inRun = false; engine?.setSeason(season); },
    setPaused(v) {
      v = !!v;
      if (v === paused) return;
      paused = v;
      if (!ctx) return;
      if (v) {                                         // tiny fade, then stop the clock
        safe(() => engine.fade(0, ctx.currentTime, 0.05));
        clearTimeout(sleepTimer);
        sleepTimer = setTimeout(() => { if (paused) safe(() => ctx.suspend()?.catch?.(() => {})); }, 90);
      } else {
        wake();
        if (wall() - clickAt < 250) fx('ui');          // the click that ended the pause was swallowed
      }
    },
    get debug() { return { state: ctx?.state || 'none', season, ...(engine?.info || {}) }; },
  };
  function wake() { clearTimeout(sleepTimer); if (!ctx) return; resume(); safe(() => engine.fade(1, ctx.currentTime, 0.08)); }
}
