// All sound of the game: a small procedural band (music) and the effects. WebAudio only, no files.
// Instruments are computed once into short buffers, so a note costs one source and one gain node.
import { makeRng, clamp, DUR } from './config.js';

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
// Sections of 8 bars: A, A2 (A with another ending), B, C; see FORMS. Patterns hold one character per step:
// bass R root, 5 fifth, o octave · arp = chord tone index · drums x soft, X accented · hot = drums of the top level
// counter = a second voice, led smoothly through the chords (c = new note).
export const SONGS = [
  { // Spring: G major pentatonic, kalimba, sunny walk
    id: 'bahar', step: 60 / 106 / 4, steps: 16, swing: 0.12, tonic: 7, penta: [0, 2, 4, 7, 9], ladder: 67, lead: 'kalimba', lead2: 'celesta', arp: 'kalimba', arpLow: 55, bassLow: 36, padLow: 55,
    mix: { lead: 0.5, arp: 0.2, bass: 0.42, pad: 0.05, drums: 0.5, wet: 0.2 },
    chords: { A: ['G', 'Em', 'C', 'D', 'G', 'Em', 'C D', 'G'], B: ['C', 'G', 'Am', 'Em', 'C', 'G', 'Am D', 'D'], C: ['Em', 'C', 'G', 'D', 'Em', 'C', 'Am D', 'G'] },
    C: ['E5/3 G5/3 B5/2 B5/4 A5/2 G5/2', 'E5/3 G5/3 E6/2 E6/4 D6/4', 'B5/3 D6/3 B5/2 G5/4 D5/4', 'A5/3 B5/3 A5/2 D5/4 E5/2 A5/2', 'E5/3 G5/3 B5/2 B5/4 A5/2 G5/2', 'E5/3 G5/3 E6/2 D6/4 B5/4', 'A5/2 E5/2 A5/2 B5/2 D6/4 A5/4', 'G5/8 -/8'],
    counter: { inst: 'flute', low: 64, rhythm: 'c.....c.c.......' }, hot: { tamb: '..x...x...x...x.', snare: '....x.......x...' },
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
    chords: { A: ['D', 'G', 'A', 'D', 'Bm', 'Em', 'A', 'D'], B: ['G', 'D', 'A', 'Bm', 'G', 'D', 'Em', 'A'], C: ['Bm', 'G', 'D', 'A', 'Bm', 'G', 'A', 'D'] },
    C: ['-/2 B5/2 D6/2 B5/2 F#5/4 B5/4', '-/2 B5/2 D6/2 B5/2 G5/4 D5/4', '-/2 A5/2 D6/2 A5/2 F#5/4 A5/4', 'E5/3 A5/3 C#6/2 E6/4 -/4', '-/2 B5/2 D6/2 F#6/2 D6/4 B5/4', '-/2 B5/2 D6/2 B5/2 G5/2 A5/2 B5/4', 'C#6/3 B5/3 A5/2 G5/2 E5/2 C#5/4', 'D5/3 F#5/3 A5/2 D6/8'],
    counter: { inst: 'brass', low: 62, rhythm: 'c..c..c.........' }, hot: { tamb: 'x.x.x.x.x.x.x.x.', snare: '....x.......x..x' },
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
    mix: { lead: 0.95, arp: 0.34, bass: 0.32, pad: 0.06, drums: 0.6, wet: 0.24 },
    chords: { A: ['Am', 'Am', 'G5', 'Am', 'C', 'D5', 'G5', 'Am'], B: ['E5', 'Am', 'D5', 'G5', 'C', 'Am', 'E5', 'Am'], C: ['Am', 'G5', 'C', 'D5', 'Am', 'G5', 'E5', 'Am'] },
    C: ['A4/2 C5/2 E5/4 A5/4 G5/2 E5/4', 'G4/2 B4/2 D5/4 G5/4 F#5/2 D5/4', 'C5/2 E5/2 G5/4 C6/4 B5/2 G5/4', 'A5/4 F#5/4 D5/4 E5/2 F#5/4', 'E5/2 A5/2 C6/4 B5/2 A5/2 G5/6', 'G5/2 F#5/2 D5/4 F#5/2 E5/2 D5/6', 'E5/2 D5/2 B4/4 D5/2 E5/2 B4/6', 'C5/2 B4/2 A4/14'],
    counter: { inst: 'strings', low: 60, rhythm: 'c.......c...c.....' }, hot: { tamb: 'x...x...x...x...x.', snare: '....x.......x...x.' },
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
    mix: { lead: 0.44, arp: 0.18, bass: 0.36, pad: 0.06, drums: 0.4, wet: 0.36 },
    chords: { A: ['F', 'Dm', 'Bb', 'C', 'F', 'Am', 'Bb C', 'F'], B: ['Bb', 'F', 'Gm', 'Dm', 'Bb', 'F', 'Gm', 'C'], C: ['Dm', 'Bb', 'F', 'C', 'Dm', 'Bb', 'C', 'F'] },
    C: ['D6/2 F6/2 A6/4 F6/4', 'Bb5/2 D6/2 F6/4 D6/4', 'A5/2 C6/2 F6/4 C6/4', 'G5/2 C6/2 E6/4 G6/4', 'A6/6 F6/2 D6/4', 'F6/6 D6/2 Bb5/4', 'C6/2 D6/2 E6/2 G6/2 E6/4', 'F6/8 -/4'],
    counter: { inst: 'strings', low: 65, rhythm: 'c.......c...' }, hot: { tamb: '....x...x...', shaker: 'x.x.x.x.x.x.' },
    A: ['A5/4 C6/4 F6/4', 'E6/4 D6/2 C6/2 A5/4', 'Bb5/4 D6/4 F6/4', 'E6/6 G5/2 C6/4', 'A5/4 C6/4 A6/4', 'G6/4 E6/2 C6/2 E6/4', 'D6/4 Bb5/2 C6/2 E6/2 G6/2', 'F6/8 -/4'],
    A2: ['C6/2 F6/2 A6/4 F6/4', 'E6/2 C6/2 A5/4 C6/4', 'D6/2 F6/2 D6/2 E6/2 C6/2 G5/2', 'A5/2 C6/2 F6/4 -/4'],
    B: ['F6/6 D6/2 Bb5/4', 'C6/8 A5/4', 'Bb5/4 D6/4 G6/4', 'F6/6 E6/2 D6/4', 'D6/4 F6/4 Bb6/4', 'A6/4 F6/2 C6/2 A5/4', 'Bb5/2 D6/2 G6/4 F6/4', 'E6/4 G6/4 C6/4'],
    bass: ['R...........', 'R.......5...'],
    arps: ['....1...2...', '0.1.2.3.2.1.'],
    drums: { bells: 'X...x...x...', kick: 'x...........' },
  },
  { // Stars: C major floating over F, slow, running synth arpeggio
    id: 'yildiz', step: 60 / 92 / 4, steps: 16, swing: 0, tonic: 0, penta: [0, 2, 4, 7, 9], ladder: 60, lead: 'star', lead2: 'celesta', arp: 'star', arpLow: 60, bassLow: 36, padLow: 52,
    mix: { lead: 0.58, arp: 0.21, bass: 0.34, pad: 0.07, drums: 0.36, wet: 0.45 },
    chords: { A: ['Fmaj7', 'G6', 'Em7', 'Am7', 'Fmaj7', 'G6', 'Cmaj7', 'Cmaj7'], B: ['Am7', 'Em7', 'Fmaj7', 'Cmaj7', 'Dm', 'Em7', 'Fmaj7', 'G6'], C: ['Dm', 'G6', 'Cmaj7', 'Am7', 'Dm', 'G6', 'Em7', 'Am7'] },
    C: ['F5/4 A5/4 D6/4 C6/4', 'B5/6 A5/2 G5/8', 'E5/4 G5/4 C6/4 B5/4', 'A5/12 G5/4', 'D6/4 C6/4 A5/4 F5/4', 'G5/4 A5/4 B5/8', 'E6/6 D6/2 B5/4 G5/4', 'A5/12 -/4'],
    counter: { inst: 'strings', low: 64, rhythm: 'c.......c.......' }, hot: { snare: '........x.......', tamb: '..x...x...x...x.' },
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
  s.bars = { A: a, A2: a.slice(0, 4).concat(s.A2.map(parseBar)), B: s.B.map(parseBar), C: s.C.map(parseBar) };
  const ch = (list) => list.map((b) => b.split(' ').map(parseChord));
  s.harmony = { A: ch(s.chords.A), A2: ch(s.chords.A), B: ch(s.chords.B), C: ch(s.chords.C) };
}
export const FORMS = [['A', 'A2', 'B', 'A2'], ['C', 'A', 'C', 'B']];   // two song forms, taking turns

// ---------------------------------------------------------------- boss themes
// One motif (question + answer) per boss in scale degrees, moved along the chord roots like a sequence.
const MINOR = [0, 2, 3, 5, 7, 8, 11];
const BOSS = {
  salyangoz: { bpm: 132, tonic: 7, scale: MINOR, lead: 'brass', q: '0/4 4/2 4/2 3/2 2/2 4/4', a: '4/3 3/1 2/2 1/2 0/4 0/4' },       // pompous march
  kralice: { bpm: 158, tonic: 11, scale: MINOR, lead: 'strings', q: '4/1 3/1 2/1 3/1 4/2 7/2 4/1 3/1 2/1 3/1 2/2 0/2', a: '0/1 1/1 2/1 1/1 2/1 3/1 4/2 5/2 4/2 2/4' },   // buzzing
  kont: { bpm: 140, tonic: 2, scale: MINOR, lead: 'organ', q: '0/3 -1/1 0/4 2/2 1/2 0/2 -1/2', a: '4/6 5/2 4/2 3/2 2/2 1/2' },       // haunted organ
  yeti: { bpm: 126, tonic: 0, scale: MINOR, lead: 'brass', q: '0/4 0/2 2/2 0/4 3/2 2/2', a: '4/2 4/2 3/4 2/2 1/2 0/4' },             // heavy steps
  ejder: { bpm: 150, tonic: 4, scale: [0, 1, 4, 5, 7, 8, 10], lead: 'ney', q: '0/2 1/2 2/3 1/3 0/2 4/4', a: '4/2 5/2 4/2 3/2 2/2 1/2 0/4', walk: { A: [0, 0, 1, 0, 3, 1, 0, 1], B: [3, 1, 0, 0, 3, 1, 6, 1] } },   // Hicaz dragon
};
export const BOSS_SONGS = {};
for (const id in BOSS) {
  const o = BOSS[id], base = 60 + o.tonic + (o.tonic < 4 ? 12 : 0), A = o.walk?.A || [0, 0, 5, 3, 0, 0, 5, 4], B = o.walk?.B || [5, 3, 0, 4, 5, 3, 4, 4];
  const pitch = (d) => base + o.scale[((d % 7) + 7) % 7] + 12 * Math.floor(d / 7);
  const line = (walk, flip) => walk.map((root, i) => {
    const up = root > 3 ? root - 7 : root, notes = [];
    let at = 0;
    for (const tok of ((i + flip) % 2 ? o.a : o.q).split(' ')) { const [d, l] = tok.split('/'); notes.push({ at, midi: pitch(+d + up), len: +l }); at += +l; }
    return { notes, steps: at };
  });
  const chords = (walk) => walk.map((root) => [{ name: id + root, root: (o.tonic + o.scale[root]) % 12, tones: [0, 2, 4].map((k) => (o.tonic + o.scale[(root + k) % 7]) % 12) }]);
  BOSS_SONGS[id] = {
    id, boss: true, step: 60 / o.bpm / 4, steps: 16, swing: 0, tonic: o.tonic, penta: o.scale[2] === 3 ? [0, 3, 5, 7, 8] : [0, 1, 5, 7, 10], ladder: 60 + o.tonic, lead: o.lead, lead2: o.lead, arp: 'nylon', arpLow: 55, bassLow: 36, padLow: 52,
    mix: { lead: 0.62, arp: 0.24, bass: 0.36, pad: 0.12, drums: 0.56, counter: 0.3, wet: 0.2 },
    bars: { A: line(A, 0), A2: line(A, 0), B: line(B, 1), C: line(B, 0) }, harmony: { A: chords(A), A2: chords(A), B: chords(B), C: chords(B) },
    counter: { inst: 'strings', low: 62, rhythm: 'c.......c.......' },
    bass: ['R.R.R.o.R.R.5.o.', 'R.RRR.o.R.RR5.5.'], arps: ['0.1.2.1.0.1.2.1.', '0121012101210121'],
    drums: { kick: 'X..x..x.X..x..x.', snare: '....X.......X..x', shaker: 'x.x.x.x.x.x.x.x.' }, hot: { tom: '..x..x....x..xxx', tamb: '..X...X...X...X.' },
  };
}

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
  snare: { len: 0.18, sweep: [250, 180, 0.015, 0.03, 0.3], noise: [0.045, 0.5, 0.5] },
  tamb: { len: 0.12, noise: [0.03, 0.22, 0.95], ring: [[5120, 0.05], [6890, 0.05], [8450, 0.04]] },
  tom: { len: 0.4, sweep: [230, 118, 0.04, 0.11, 0.85], noise: [0.01, 0.16, 0.2] },
  boom: { len: 0.9, sweep: [118, 40, 0.07, 0.24, 1], noise: [0.05, 0.4, 0.05] },
  crash: { len: 1.4, noise: [0.38, 0.5, 0.85], ring: [[3170, 0.02], [4630, 0.02]] },
  cricket: { len: 0.05, sweep: [4300, 4300, 0.01, 0.02, 0.4], soft: 0.01 },
  bells: { len: 0.24, noise: [0.02, 0.1, 0.95], ring: [[4210, 0.1], [5330, 0.08], [6170, 0.07], [7480, 0.05]] },
};
export function renderDrum(name) {
  const o = DRUM[name], n = Math.floor(o.len * RATE), buf = new Float32Array(n), rng = makeRng(name.length * 977 + n);
  if (o.sweep) { const [a, b, st, dec, lvl] = o.sweep; let ph = 0; for (let i = 0; i < n; i++) { const t = i / RATE; ph += 2 * Math.PI * (b + (a - b) * Math.exp(-t / st)) / RATE; buf[i] += Math.sin(ph) * lvl * Math.exp(-t / dec); } }
  if (o.noise) { const [dec, lvl, hp] = o.noise; let prev = 0; for (let i = 0; i < n; i++) { const w = rng() * 2 - 1; buf[i] += (w - prev * hp) * 0.6 * lvl * Math.exp(-i / RATE / dec); prev = w; } }
  if (o.ring) for (const [f, l] of o.ring) for (let i = 0; i < n; i++) buf[i] += Math.sin(2 * Math.PI * f * i / RATE) * l * Math.exp(-i / RATE / 0.05);
  return ends(buf, o.soft || 0.0006);
}

// Sustained voices: seamless 2 s loops, harmonics rounded to the loop's 0.5 Hz grid. spread = chorus copies in Hz.
const LOOP = {
  pad: { h: [1, 0.4, 0.28, 0.14, 0.08, 0.04], spread: [-1, 1] },
  strings: { h: [1, 0.6, 0.45, 0.32, 0.22, 0.16, 0.1, 0.07], spread: [-1.5, 1] },
  brass: { h: [0.75, 1, 0.8, 0.55, 0.4, 0.26, 0.18, 0.12, 0.08], spread: [0] },
  flute: { h: [1, 0.24, 0.1, 0.03], spread: [0], air: 0.03 },
  ney: { h: [1, 0.5, 0.3, 0.1, 0.07], spread: [0], air: 0.07 },
  organ: { h: [1, 0.7, 0.45, 0.4, 0, 0.3, 0, 0.2], spread: [0, 1] },
};
export function renderLoop(name, midi) {
  const o = LOOP[name], n = RATE * 2, d = new Float64Array(n), rng = makeRng(midi * 17 + name.length), out = new Float32Array(n);
  for (let k = 0; k < o.h.length; k++) for (const s of o.spread) {
    const f = Math.round((midiToFreq(midi) * (k + 1) + s) * 2) / 2;
    if (!o.h[k] || f > RATE * 0.4) continue;
    const w = 2 * Math.PI * f / RATE, c = 2 * Math.cos(w), ph = rng() * 6.283;
    let y1 = Math.sin(ph - w), y0 = Math.sin(ph);
    for (let i = 0; i < n; i++) { d[i] += y0 * o.h[k]; const y = c * y0 - y1; y1 = y0; y0 = y; }
  }
  let peak = 1e-6;
  for (let i = 0; i < n; i++) peak = Math.max(peak, Math.abs(d[i]));
  for (let i = 0; i < n; i++) out[i] = d[i] * 0.7 / peak + (o.air ? (rng() - 0.5) * o.air : 0);
  return out;
}

// ---------------------------------------------------------------- engine: works on a live or an offline context
const MUSIC_VOL = 0.5, SFX_VOL = 0.62, AMB_VOL = 0.5, MUSIC_VOICES = 24, SFX_VOICES = 16;

export function createEngine(ctx, seed = 0) {
  const gain = (v, to) => { const g = ctx.createGain(); g.gain.value = v; if (to) g.connect(to); return g; };
  const biquad = (type, f, q, to) => { const b = ctx.createBiquadFilter(); b.type = type; b.frequency.value = f; b.Q.value = q; if (to) b.connect(to); return b; };
  // master fade -> compressor -> speakers
  const comp = ctx.createDynamicsCompressor();
  comp.threshold.value = -16; comp.knee.value = 12; comp.ratio.value = 5; comp.attack.value = 0.004; comp.release.value = 0.18;
  comp.connect(gain(0.8, ctx.destination));
  const master = gain(1, comp);
  const duckBus = gain(1, master), muffle = biquad('lowpass', 16000, 0.5, duckBus), musicBus = gain(MUSIC_VOL, muffle);
  const sfxBus = gain(SFX_VOL, master), ambBus = gain(AMB_VOL, master);
  // One shared small room for everything
  const room = ctx.createConvolver();
  {
    const n = Math.floor(ctx.sampleRate * 1.3), ir = ctx.createBuffer(2, n, ctx.sampleRate), rng = makeRng(7);
    for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); let lp = 0; for (let i = 0; i < n; i++) { const t = i / n; lp += (0.55 - 0.45 * t) * (rng() * 2 - 1 - lp); d[i] = lp * (1 - t) ** 3; } }
    room.buffer = ir;
  }
  room.connect(gain(0.8, master));
  sfxBus.connect(gain(0.16, room)); ambBus.connect(gain(0.3, room));
  const roomMusic = gain(1, room), musicSend = gain(MUSIC_VOL, roomMusic);   // follows the music switch and the ducking
  // One vibrato for all sustained voices
  const lfo = ctx.createOscillator(), vibrato = gain(0.007);
  lfo.frequency.value = 5.3; lfo.connect(vibrato); lfo.start();

  // ---- buffers and voices
  const cache = new Map(), rng = makeRng(20251 + seed), live = { music: [], sfx: [] };
  let cap = SFX_VOICES, lost = 0;                    // small sounds lower it, so the important ones get through
  function buffer(key, make) {
    let b = cache.get(key);
    if (!b) { const d = make(); b = ctx.createBuffer(1, d.length, RATE); b.getChannelData(0).set(d); cache.set(key, b); }
    return b;
  }
  const instBuf = (inst, base) => buffer(inst + base, () => (LOOP[inst] ? renderLoop : renderInstrument)(inst, base));
  const drumBuf = (name) => buffer(name, () => renderDrum(name));
  // Polyphony limit: counts the voices sounding at t. false = drop the note.
  function free(kind, t, end) {
    const list = live[kind], max = kind === 'music' ? MUSIC_VOICES : cap;
    let k = 0, on = 0;
    for (const v of list) if (v[1] > t) { list[k++] = v; if (v[0] <= t + 0.01) on++; }
    list.length = k;
    if (on >= max) { lost++; return false; }
    list.push([t, end]);
    return true;
  }
  const cleanup = (src, ...nodes) => { src.onended = () => { src.disconnect(); for (const n of nodes) n.disconnect(); }; };
  function sample(kind, buf, rate, t, vol, to, dur = 0) {
    const life = buf.duration / rate, cut = dur && dur < life, end = t + (cut ? Math.min(life, dur + 0.2) : life);
    if (vol <= 0 || !free(kind, t, end)) return;
    const s = ctx.createBufferSource(), g = gain(vol, to);
    s.buffer = buf; s.playbackRate.value = rate; s.connect(g);
    if (cut) g.gain.setTargetAtTime(0, t + dur, 0.045);
    cleanup(s, g);
    s.start(t); s.stop(end + 0.02);
  }
  // Sustained note from a loop: attack, hold, release
  function sustain(kind, inst, midi, t, dur, vol, to, o = {}) {
    const a = o.a ?? 0.03, rel = o.r ?? 0.12, base = Math.round(midi / 6) * 6, r = 2 ** ((midi - base) / 12);
    if (vol <= 0 || !free(kind, t, t + dur + rel)) return;
    const s = ctx.createBufferSource(), g = gain(0, to), hold = Math.max(a, dur);
    s.buffer = instBuf(inst, base); s.loop = true;
    if (o.slide) { s.playbackRate.setValueAtTime(r * o.slide, t); s.playbackRate.linearRampToValueAtTime(r, t + 0.06); } else s.playbackRate.value = r;
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol, t + a);
    if (o.fall) g.gain.linearRampToValueAtTime(vol * o.fall, t + hold); else g.gain.setValueAtTime(vol, t + hold);
    g.gain.linearRampToValueAtTime(0, t + hold + rel);
    s.connect(g);
    if (o.vib) vibrato.connect(s.playbackRate);
    s.onended = () => { if (o.vib) try { vibrato.disconnect(s.playbackRate); } catch { /* already gone */ } s.disconnect(); g.disconnect(); };
    s.start(t, rng() * 1.5); s.stop(t + hold + rel + 0.02);
  }
  const SUNG = { flute: { a: 0.05, r: 0.12, vib: 1 }, ney: { a: 0.05, r: 0.1, vib: 1, slide: 0.975 }, strings: { a: 0.05, r: 0.16, vib: 1 }, brass: { a: 0.022, r: 0.07, fall: 0.65 }, organ: { a: 0.012, r: 0.06 } };
  function note(kind, inst, midi, t, vol, to, dur) {
    if (LOOP[inst]) { sustain(kind, inst, midi, t, Math.max(0.07, (dur || 0.4) * 0.92), vol * 0.85, to, SUNG[inst]); return; }
    const base = Math.round(midi / 6) * 6;
    sample(kind, instBuf(inst, base), 2 ** ((midi - base) / 12), t, vol, to, dur);
  }
  const drum = (kind, name, t, vol, to, rate = 1) => sample(kind, drumBuf(name), rate, t, vol, to);
  // Oscillator with a pitch path [[time, Hz], ...] and a plain envelope (effects only)
  function tone(type, path, t, dur, vol, o = {}, to = sfxBus) {
    if (!free('sfx', t, t + dur)) return;
    const s = ctx.createOscillator(), g = gain(0), extra = [g];
    s.type = type;
    s.frequency.setValueAtTime(path[0][1], t);
    for (let i = 1; i < path.length; i++) s.frequency.exponentialRampToValueAtTime(path[i][1], t + path[i][0]);
    const a = o.attack || 0.006, hold = o.hold || 0;
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol, t + a);
    if (hold) g.gain.setValueAtTime(vol, t + a + hold);
    g.gain.exponentialRampToValueAtTime(vol * 0.001, t + dur);
    if (o.vib) {
      const l = ctx.createOscillator(), lg = gain(0, s.detune);
      l.frequency.value = o.vib[0]; lg.gain.setValueAtTime(0, t); lg.gain.linearRampToValueAtTime(o.vib[1], t + (o.vib[2] || 0.01));
      l.connect(lg); l.start(t); l.stop(t + dur + 0.02); extra.push(l, lg);
    }
    if (o.lp) {
      const f = biquad(o.shape || 'lowpass', o.lp[0], o.q || 1, g);
      f.frequency.setValueAtTime(o.lp[0], t); f.frequency.exponentialRampToValueAtTime(o.lp[1], t + dur);
      s.connect(f); extra.push(f);
    } else s.connect(g);
    g.connect(to);
    cleanup(s, ...extra);
    s.start(t); s.stop(t + dur + 0.02);
  }
  const hiss = buffer('hiss', () => { const d = new Float32Array(RATE * 3); for (let i = 0; i < d.length; i++) d[i] = rng() * 2 - 1; for (let i = 0; i < 800; i++) d[d.length - 1 - i] *= i / 800, d[i] *= i / 800; return d; });
  function noise(t, dur, vol, f0, f1, o = {}, to = sfxBus) {   // filtered noise burst (effects only)
    if (!free('sfx', t, t + dur)) return;
    const s = ctx.createBufferSource(), g = gain(0, to), f = biquad(o.type || 'bandpass', f0, o.q || 1, g);
    s.buffer = hiss; s.loop = true;
    f.frequency.setValueAtTime(f0, t); f.frequency.exponentialRampToValueAtTime(f1, t + dur);
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol, t + (o.attack || 0.004));
    g.gain.exponentialRampToValueAtTime(vol * 0.001, t + dur);
    s.connect(f); cleanup(s, f, g);
    s.start(t, rng() * 2); s.stop(t + dur + 0.02);
  }
  // Buffers the effects need, computed one per tick so the first use never stutters.
  const todo = [];
  for (const n in DRUM) todo.push(() => drumBuf(n));
  for (const i of ['kalimba', 'celesta', 'marimba', 'star']) for (const m of [60, 66, 72, 78, 84, 90]) todo.push(() => instBuf(i, m));
  for (const m of [60, 66, 72, 78]) todo.push(() => instBuf('brass', m));

  // ---- music state
  let song = null, songN = 0, wanted = 0, boss = null, key = '', parts = null, bar = 0, step = 0, nextT = 0, opened = seed, gap = 0;
  let musicOn = true, sfxOn = true, heat = 0.3, level = 0, fever = false, phase = 1, shift = 0, counterAt = 0;
  let chordNow = SONGS[0].harmony.A[0][0], chordNext = null, chordNextT = 0;
  const retired = [];
  function closeSong(t, time) {
    if (!parts) return;
    parts.bus.gain.setValueAtTime(1, t); parts.bus.gain.linearRampToValueAtTime(0, t + time);
    parts.retire = t + time + 1.6;
    retired.push(parts);
    parts = null;
  }
  function openSong(t) {                             // the old band fades out while its last notes ring
    const first = !song;
    closeSong(t, boss ? 0.3 : 1.4);
    song = boss ? BOSS_SONGS[boss] : SONGS[wanted % SONGS.length];
    songN = wanted; key = wantKey(); step = 0; bar = boss ? -1 : 0; phase = 1; shift = 0; opened++;
    const bus = gain(1, musicBus), nodes = [bus], m = song.mix;
    if (!boss) { bus.gain.setValueAtTime(first ? 0.0001 : 0.25, t); bus.gain.linearRampToValueAtTime(1, t + (first ? 0.5 : 1.2)); }
    const wetIn = gain(m.wet, musicSend);
    bus.connect(wetIn); nodes.push(wetIn);
    const part = (vol, pan) => {
      const g = gain(vol);
      nodes.push(g);
      if (ctx.createStereoPanner && pan) { const p = ctx.createStereoPanner(); p.pan.value = pan; g.connect(p); p.connect(bus); nodes.push(p); } else g.connect(bus);
      return g;
    };
    const padLp = biquad('lowpass', 1300, 0.7, bus), pad = gain(m.pad * 1.6, padLp);
    parts = { bus, nodes, pad, lead: part(m.lead, -0.12), arp: part(m.arp, 0.34), bass: part(m.bass, 0), drums: part(m.drums, -0.2), counter: part(m.counter ?? 0.4, 0.3), retire: 0 };
    // Dotted-eighth echo behind melody and arpeggio
    const echo = ctx.createDelay(1), back = gain(0.32), dull = biquad('lowpass', 2200, 0.5, echo), send = gain(boss ? 0.12 : 0.22, dull);
    echo.delayTime.value = Math.min(0.9, song.step * 3); echo.connect(back); back.connect(dull); echo.connect(bus);
    parts.lead.connect(send); parts.arp.connect(send);
    nodes.push(padLp, pad, echo, back, dull, send);
  }
  const wantKey = () => (boss ? 'b' + boss : 's' + (wanted % SONGS.length) + ':' + Math.floor(wanted / SONGS.length));
  // Later laps are livelier; fever and an angry boss push the tempo.
  const tempo = () => 1 / ((1 + (song.boss ? 0 : 0.035 * Math.min(4, Math.floor(songN / SONGS.length)))) * (fever ? 1.14 : 1) * (phase > 1 ? 1.12 : 1));
  const bent = (m) => m + shift + (song.bend?.[m % 12] || 0);

  function playStep(t, sd) {
    if (bar < 0) return bossIntro(t, sd);
    const pass = Math.floor(bar / 8), b = bar % 8, lap = Math.floor(pass / 4), form = FORMS[(opened + lap) % 2], sec = form[pass % 4];
    const chords = song.harmony[sec][b], half = song.steps / chords.length;
    const chord = chords[Math.min(chords.length - 1, Math.floor(step / half))];
    if (step === 0) {
      level = song.boss ? (phase > 1 ? 3 : 2) : fever ? 3 : heat < 0.28 ? 0 : heat < 0.5 ? 1 : heat < 0.74 ? 2 : 3;
      if (level === 0 && pass > 0 && heat > 0.12) level = 1;
    }
    if (step % half === 0) { if (chordNext) chordNow = chordNext; chordNext = chord; chordNextT = t; }
    if (!musicOn) return;
    const human = () => rng() * 0.006, vel = () => 0.9 + rng() * 0.16;
    const strong = step === 0 ? 1.08 : step % 4 === 0 ? 1 : 0.88;
    // Melody. The timbre changes for B; the last section gets a soft harmony, the top level an octave.
    let sung = -1;
    for (const n of song.bars[sec][b].notes) {
      if (n.at <= step && n.at + n.len > step) sung = n.midi % 12;
      if (n.at !== step) continue;
      const second = sec === 'B' || (lap % 2 === 1 && pass % 4 === 1), inst = second ? song.lead2 : song.lead;
      const midi = n.midi + (second ? song.lead2Shift || 0 : 0), v = 0.62 * strong * vel();
      note('music', inst, bent(midi), t + human(), v, parts.lead, n.len * sd + (LOOP[inst] ? 0 : 0.55));
      if (pass % 4 === 3 && n.len >= 3 && !song.boss) { const low = voicing(chord, midi - 9, 1)[0]; if (low < midi) note('music', song.lead, bent(low), t + human(), v * 0.42, parts.lead, n.len * sd + 0.3); }
      if (level === 3 && n.len >= 2) note('music', song.boss ? 'star' : 'celesta', bent(midi) + (midi > 80 ? 0 : 12), t, v * 0.26, parts.lead, 0.4);
    }
    // Bass
    const c = song.bass[(b >> 1) % 2][step];
    if (c !== '.') { let m = voicing({ tones: [chord.root] }, song.bassLow, 1)[0]; if (c === '5') m += m + 7 > song.bassLow + 14 ? -5 : 7; if (c === 'o') m += 12; note('music', 'bass', m + shift, t, 0.75 * vel(), parts.bass, sd * (song.boss ? 2 : song.steps > 12 ? 5 : 9)); }
    if (step % half === 0) for (const m of voicing(chord, song.padLow, Math.min(4, chord.tones.length + 1))) sustain('music', 'pad', bent(m), t, half * sd, 0.55, parts.pad, { a: Math.min(0.5, half * sd * 0.4), r: 0.5 });
    // Chord figure: sparse while calm, running afterwards; fever adds a bright one on top
    const a = song.arps[level === 0 ? 0 : song.boss && phase < 2 ? 0 : 1][step];
    if (a !== '.') note('music', song.arp, bent(voicing(chord, song.arpLow, +a + 1)[+a]), t + human(), 0.6 * vel() * (step % 4 ? 0.85 : 1), parts.arp, song.boss ? 0.25 : 0.6);
    if (fever) { const i = [0, 2, 1, 3, 2, 4, 3, 5][(bar * song.steps + step) % 8]; note('music', step % 2 ? 'kalimba' : 'star', bent(voicing(chord, 72, i + 1)[i]), t, step % 2 ? 0.45 : 0.6, parts.arp, 0.2); }
    // Second voice: the nearest chord tone that moves and does not double the melody
    const cr = song.counter.rhythm;
    if (level >= 2 && cr[step] === 'c') {
      let len = 1; while (step + len < song.steps && cr[step + len] !== 'c') len++;
      const opts = voicing(chord, song.counter.low, 5).filter((m) => m % 12 !== sung), cost = (m) => Math.abs(m - (counterAt || song.counter.low + 6)) + (m === counterAt ? 3 : 0);
      if (opts.length) { counterAt = opts.reduce((p, m) => (cost(m) < cost(p) ? m : p)); note('music', song.counter.inst, bent(counterAt), t, 0.8, parts.counter, len * sd); }
    }
    // Drums by level; fills lead into the next section
    const left = song.steps - step, fill = b === 7 ? left <= 8 && level > 0 : b === 3 && left <= 4 && level > 1;
    for (const name in song.drums) {
      const d = song.drums[name][step], core = name === 'shaker' || name === 'kick' || name === 'dum' || name === 'bells';
      if (d !== '.' && (core || level > 0)) drum('music', name, t + human(), (d === 'X' ? 0.62 : 0.36) * vel() * (level ? 1 : 0.75), parts.drums, 0.97 + rng() * 0.06);
    }
    if (level === 3) for (const name in song.hot) { const d = song.hot[name][step]; if (d !== '.') drum('music', name, t + human(), (d === 'X' ? 0.55 : 0.38) * vel(), parts.drums, 0.97 + rng() * 0.06); }
    if (fill) {
      const kit = { yaz: ['congaH', 'congaL'], sonbahar: ['tek', 'dum'], kis: ['bells', 'bells'], yildiz: ['tom', 'tom'] }[song.id] || (song.boss ? ['snare', 'tom'] : ['wood', 'tom']);
      const hit = left > 4 ? left % 2 === 0 : true;
      if (hit) drum('music', kit[left % 3 === 0 ? 1 : 0], t, 0.2 + 0.22 * (1 - left / 8), parts.drums, 0.86 + 0.05 * (left % 4));
    }
    if (step === 0 && b === 0 && bar > 0 && level > 0) drum('music', 'crash', t, song.boss ? 0.3 : 0.05 * level, parts.drums);
  }
  function bossIntro(t, sd) {                        // one bar: a blow, silence, a growing drum roll
    const root = voicing({ tones: [song.tonic] }, 43, 1)[0];
    if (step === 0) { chordNow = chordNext = song.harmony.A[0][0]; chordNextT = t; }
    if (!musicOn) return;
    if (step === 0 || step === 6) { drum('music', 'boom', t, 0.6, parts.drums); for (const iv of [0, 7, 12]) sustain('music', 'brass', root + iv, t, sd * 4, 0.35, parts.lead, { a: 0.02, r: 0.3, fall: 0.3 }); }
    if (step === 0) drum('music', 'crash', t, 0.3, parts.drums);
    if (step >= 8) drum('music', step % 4 === 3 ? 'snare' : 'tom', t, 0.18 + (step - 8) * 0.06, parts.drums, 0.8 + (step - 8) * 0.04);
  }
  // Schedules every step that starts before `until`. Late steps (sleeping tab) are skipped, the grid stays.
  function schedule(until, now) {
    if (!song) { nextT = now + 0.08; openSong(nextT); }
    while (nextT < until) {
      if (key !== wantKey() && (step === 0 || boss || song.boss)) {   // seasons wait for the bar line, bosses do not
        const at = Math.max(nextT, now);
        if (gap) closeSong(at, 0.35);
        nextT = at + gap; gap = 0;
        openSong(nextT);
      }
      if (step === 0 && phase > 1) shift = 2;
      const sd = song.step * tempo();
      if (nextT >= now - 0.02) playStep(Math.max(now, nextT + (step % 2 ? song.swing * sd : 0)), sd);
      nextT += sd;
      if (++step >= song.steps) { step = 0; bar++; }
    }
    for (let i = retired.length - 1; i >= 0; i--) if (retired[i].retire < now) { for (const n of retired[i].nodes) n.disconnect(); retired.splice(i, 1); }
    ambience(now);
    if (todo.length) todo.pop()();
  }
  const chordAt = (t) => { const c = chordNext && t >= chordNextT ? chordNext : chordNow; return shift ? { tones: c.tones.map((x) => (x + shift) % 12) } : c; };
  const homeSong = () => SONGS[wanted % SONGS.length], songOr = () => song || homeSong();

  // ---- season ambience: one filtered noise loop that breathes, plus small calls now and then
  const AMB = {                                     // [filter, Hz, q, level, breath Hz, breath depth], seconds between calls
    bahar: { bed: ['bandpass', 900, 0.5, 0.014, 0.13, 0.5], every: [1.6, 4.5] }, yaz: { bed: ['lowpass', 620, 0.4, 0.05, 0.11, 0.75], every: [1.2, 2.6] },
    sonbahar: { bed: ['bandpass', 520, 0.9, 0.05, 0.17, 0.7], every: [1.5, 4] }, kis: { bed: ['bandpass', 1500, 0.7, 0.012, 0.09, 0.6], every: [2.5, 6] },
    yildiz: { bed: ['bandpass', 300, 1.5, 0.04, 0.07, 0.6], every: [1.2, 3.5] },
  };
  let bed = null, bedId = '', callT = 0;
  function ambience(now) {
    const id = homeSong().id;
    if (id !== bedId) {
      if (bed) { const o = bed; ramp(o.vol.gain, 0, now, 2, o.level); o.src.stop(now + 2.1); o.wave.stop(now + 2.1); }
      const [type, f, q, lvl, hz, deep] = AMB[id].bed, vol = gain(0, ambBus), swell = gain(1, vol), filter = biquad(type, f, q, swell);
      const src = ctx.createBufferSource(), wave = ctx.createOscillator(), depth = gain(deep, swell.gain);
      src.buffer = hiss; src.loop = true; src.playbackRate.value = 0.9; src.connect(filter);
      wave.frequency.value = hz; wave.connect(depth);
      vol.gain.setValueAtTime(0, now); vol.gain.linearRampToValueAtTime(lvl * 3, now + 2);
      cleanup(src, filter, swell, vol, wave, depth);
      src.start(now); wave.start(now);
      bed = { src, wave, vol, level: lvl * 3 }; bedId = id; callT = now + 1;
    }
    if (now < callT) return;
    const [lo, hi] = AMB[id].every, t = now + 0.05, far = 0.4 + rng() * 0.6;
    callT = now + lo + rng() * (hi - lo);
    if (!sfxOn || boss) return;
    cap = 8;
    if (id === 'bahar') { const f = 2300 + rng() * 1500, n = 2 + Math.floor(rng() * 4), up = rng() > 0.5; for (let i = 0; i < n; i++) tone('sine', [[0, f], [0.05, f * (up ? 1.25 : 0.82)], [0.09, f * 1.05]], t + i * 0.13, 0.1, 0.05 * far, {}, ambBus); }
    else if (id === 'yaz') for (let i = 0; i < 4; i++) sample('sfx', drumBuf('cricket'), 1 + rng() * 0.02, t + i * 0.062, 0.1 * far, ambBus);
    else if (id === 'sonbahar') { noise(t, 0.5, 0.12 * far, 2600, 4200, { q: 0.8, attack: 0.18 }, ambBus); noise(t + 0.35, 0.3, 0.08 * far, 5000, 3200, { q: 1, attack: 0.08 }, ambBus); }
    else if (id === 'kis') for (let i = 0; i < 3; i++) sample('sfx', drumBuf('bells'), 0.9 + rng() * 0.1, t + i * 0.24, 0.16 * far, ambBus);
    else { const p = homeSong().penta; for (let i = 0; i < 3; i++) note('sfx', 'star', 84 + p[Math.floor(rng() * 5)], t + i * 0.17, 0.09 * far, ambBus, 0.6); }
    cap = SFX_VOICES;
  }

  // Linear ramp from wherever the value is now (cancelAndHold is missing in some browsers).
  function ramp(p, to, t, time, from = p.value) { p.cancelScheduledValues(t); p.setValueAtTime(from, t); p.linearRampToValueAtTime(to, t + time); }
  function duck(lvl, t, hold, back) {
    for (const p of [duckBus.gain, roomMusic.gain]) { ramp(p, lvl, t, 0.12); if (hold) { p.setValueAtTime(lvl, t + 0.12 + hold); p.linearRampToValueAtTime(1, t + 0.12 + hold + back); } }
  }
  function dull(hz, t, hold) {                       // music heard through a pillow; hold 0 = open again
    const p = muffle.frequency, v = Math.max(200, p.value);
    p.cancelScheduledValues(t); p.setValueAtTime(v, t); p.exponentialRampToValueAtTime(hz, t + 0.25);
    if (hold) { p.setValueAtTime(hz, t + 0.25 + hold); p.exponentialRampToValueAtTime(16000, t + 0.9 + hold); }
  }

  // ---- effects. d = event data, t = time, k = loudness factor
  const ping = (inst, midi, t, vol, dur) => note('sfx', inst, midi, t, vol, sfxBus, dur);
  const hit = (name, t, vol, rate) => drum('sfx', name, t, vol, sfxBus, rate);
  let lastCollect = 0, lastBarrier = -1;
  const boing = (t, k, f) => { tone('sine', [[0, f], [0.07, f * 0.8], [0.34, f * 3.1]], t, 0.42, 0.25 * k, { vib: [17, 130], hold: 0.16 }); tone('triangle', [[0, f * 2], [0.34, f * 5.6]], t, 0.3, 0.07 * k); };
  const tock = (t, k, midi, rate) => { ping('marimba', midi, t, 0.28 * k, 0.22); hit('wood', t, 0.24 * k, rate + rng() * 0.08); };
  const LAND = {
    dal(t, k, ct) { tock(t, k, ct[0], 0.62); },
    hareketli(t, k, ct) { tock(t, k, ct[1], 0.8); },
    cark(t, k, ct) { tock(t, k, ct[2], 0.95); hit('tamb', t, 0.14 * k, 0.8); },
    catlak(t, k, ct) { tock(t, k * 0.8, ct[0], 0.5); noise(t + 0.02, 0.07, 0.5 * k, 2400, 1500, { q: 2.5 }); },
    halka(t, k, ct) { hit('dum', t, 0.4 * k, 0.8); ping('marimba', ct[0], t, 0.2 * k, 0.2); },
    mantar(t, k) { boing(t, k, 170 + rng() * 14); },
    yay(t, k, ct) { boing(t, k * 0.8, 250 + rng() * 14); ping('kalimba', ct[2] + 12, t + 0.06, 0.16 * k, 0.3); },
    bulut(t, k, ct) { noise(t, 0.32, 0.4 * k, 900, 380, { q: 0.6, attack: 0.05 }); ping('star', ct[1], t + 0.04, 0.16 * k, 0.3); },
    yaprak(t, k) { noise(t, 0.12, 0.95 * k, 2600, 4200, { q: 0.8 }); noise(t + 0.05, 0.14, 0.6 * k, 4600, 3000, { q: 0.9 }); tone('sine', [[0, 300], [0.08, 210]], t, 0.1, 0.22 * k); },
    buz(t, k, ct) { ping('celesta', ct[1] + 12, t, 0.2 * k, 0.4); ping('celesta', ct[2] + 12, t + 0.045, 0.14 * k, 0.4); noise(t, 0.05, 0.12 * k, 6500, 5200, { q: 2 }); },
    recine(t, k) { const f = 150 + rng() * 16; tone('sawtooth', [[0, f], [0.1, f * 0.62], [0.24, f * 1.25]], t, 0.28, 0.45 * k, { lp: [300, 1500], q: 7 }); tone('sine', [[0, f * 1.6], [0.12, f * 0.8]], t, 0.16, 0.3 * k); },
    yildiz(t, k, ct) { ping('star', ct[2] + 12, t, 0.26 * k, 0.5); ping('star', ct[2] + 24, t + 0.06, 0.12 * k, 0.4); },
  };
  const run = (inst, midis, t, gapT, vol, dur) => midis.forEach((m, i) => ping(inst, m, t + i * gapT, vol, dur));
  const heart = (t, k) => { hit('dum', t, 0.4 * k, 1); hit('dum', t + 0.14, 0.3 * k, 1.1); run('kalimba', voicing(chordAt(t), 67, 3), t + 0.1, 0.09, 0.3 * k, 0.6); sustain('sfx', 'flute', voicing(chordAt(t), 76, 1)[0], t + 0.3, 0.25, 0.16 * k, sfxBus, SUNG.flute); };
  const FX = {
    land(d, t, k) { (LAND[d.kind] || LAND[d.platform?.type] || LAND.dal)(t, k, voicing(chordAt(t), 62, 3)); },
    break(d, t, k) {
      if (d.slam) { hit('snare', t, 0.5 * k, 0.6); hit('wood', t, 0.6 * k, 0.45); for (let i = 0; i < 4; i++) hit('wood', t + 0.07 + i * 0.05 + rng() * 0.02, (0.32 - i * 0.05) * k, 0.6 + rng() * 0.6); noise(t, 0.22, 0.8 * k, 1800, 700, { q: 0.8 }); return; }
      for (let i = 0; i < 5; i++) noise(t + 0.03 + i * 0.035 + rng() * 0.015, 0.06, (1.3 - i * 0.18) * k, 3600 - i * 480, 2200 - i * 260, { q: 2.2 });
      tone('triangle', [[0, 330], [0.2, 140]], t + 0.03, 0.2, 0.14 * k);
    },
    collect(d, t, k) {
      const type = d.item?.type;
      if (type === 'kalp') { heart(t, k); return; }
      if (type === 'altin') { const c = voicing(chordAt(t), 72, 5); run('celesta', c, t, 0.055, 0.3 * k, 0.9); run('kalimba', c.slice(2), t + 0.06, 0.055, 0.24 * k, 0.5); hit('tamb', t, 0.3 * k, 1.1); hit('tamb', t + 0.28, 0.2 * k, 1.2); return; }
      const m = ladderNote(songOr(), d.combo || 1) + shift, c = voicing(chordAt(t), m + 3, 1)[0], v = t - lastCollect < 0.09 ? 0.6 : 1;   // magnet streams stay polite
      lastCollect = t;
      ping('kalimba', m + 12, t, 0.4 * v * k, 0.5); ping('celesta', c + 12, t + 0.055, 0.2 * v * k, 0.4);
    },
    power(d, t, k) {
      const ct = voicing(chordAt(t), 60, 6), type = d.type || d.item?.type;
      if (type === 'ucus') { noise(t, 0.9, 0.3 * k, 500, 4200, { q: 1.2, attack: 0.25 }); run('celesta', ct.map((m) => m + 12), t, 0.065, 0.24 * k, 0.6); }
      else if (type === 'kalkan') { hit('dum', t, 0.42 * k, 1.3); run('marimba', ct.slice(0, 4), t, 0.045, 0.32 * k); tone('triangle', [[0, midiToFreq(ct[0])], [0.5, midiToFreq(ct[0])]], t, 0.6, 0.16 * k, { attack: 0.08, hold: 0.15 }); }
      else if (type === 'zaman') { dull(620, t, DUR.zaman - 0.5); for (let i = 0; i < 4; i++) hit('clave', t + i * 0.2, (0.5 - i * 0.08) * k, i % 2 ? 0.62 : 0.8); tone('triangle', [[0, 880], [0.8, 220]], t, 0.85, 0.2 * k, { attack: 0.03, hold: 0.4, vib: [6, 40] }); }
      else if (type === 'kalp') heart(t, k);
      else { const f = midiToFreq(ct[0]); tone('triangle', [[0, f], [0.5, f * 2]], t, 0.62, 0.26 * k, { vib: [11, 90], hold: 0.25 }); [2, 4].forEach((i, j) => ping('star', ct[i] + 12, t + 0.18 + j * 0.14, 0.26 * k, 0.6)); }
    },
    powerEnd(d, t, k) { if (d.type === 'zaman') dull(16000, t, 0); const ct = voicing(chordAt(t), 60, 3); ping('kalimba', ct[2], t, 0.3 * k, 0.4); ping('kalimba', ct[0], t + 0.12, 0.3 * k, 0.5); },
    airjump(d, t, k) { noise(t, 0.16, 0.5 * k, 900, 3200, { q: 1, attack: 0.03 }); tone('sine', [[0, 420], [0.11, 840]], t, 0.15, 0.2 * k, { hold: 0.04 }); },
    slamStart(d, t, k) { tone('triangle', [[0, 1250], [0.2, 420]], t, 0.22, 0.2 * k, { hold: 0.1 }); noise(t, 0.22, 0.4 * k, 3000, 900, { q: 1.2, attack: 0.05 }); },
    slamLand(d, t, k) { hit('boom', t, 0.55 * k, 1.25); hit('tom', t, 0.4 * k, 0.8); noise(t, 0.2, 0.7 * k, 1300, 350, { q: 0.7 }); ping('marimba', voicing(chordAt(t), 55, 1)[0], t, 0.4 * k); },
    mode(d, t, k) {
      if (d.mode === 'fici') { hit('tom', t, 0.45 * k, 0.75); hit('wood', t, 0.4 * k, 0.5); for (let i = 0; i < 4; i++) hit('clave', t + 0.12 + i * 0.06, 0.2 * k, 0.5 + i * 0.06); }
      else if (d.mode === 'sarmasik') { noise(t, 0.2, 0.6 * k, 1700, 3400, { q: 1, attack: 0.03 }); const c = voicing(chordAt(t), 67, 2); ping('nylon', c[0], t, 0.4 * k, 0.4); ping('nylon', c[1], t + 0.08, 0.4 * k, 0.5); }
      else if (d.mode === 'kovuk') { noise(t, 1.1, 0.7 * k, 260, 1500, { q: 2.2, attack: 0.45 }); tone('sine', [[0, 190], [0.5, 110], [1.05, 340]], t, 1.1, 0.25 * k, { attack: 0.1, hold: 0.7, vib: [9, 60] }); }
      else if (d.from === 'kovuk') { tone('sine', [[0, 260], [0.07, 900]], t, 0.11, 0.45 * k, { hold: 0.03 }); noise(t, 0.15, 0.5 * k, 1500, 3000); }
      else if (d.from === 'sarmasik') noise(t, 0.18, 0.4 * k, 1500, 3600, { q: 1, attack: 0.03 });
    },
    barrelFire(d, t, k) { hit('boom', t, 0.6 * k, 1.6); hit('kick', t, 0.5 * k, 1.4); tone('sine', [[0, 170], [0.06, 620]], t, 0.12, 0.4 * k, { hold: 0.03 }); noise(t, 0.45, 0.6 * k, 900, 3600, { q: 0.8 }); },
    chest(d, t, k) {
      tone('sawtooth', [[0, 210], [0.12, 260], [0.2, 340]], t, 0.24, 0.2 * k, { lp: [900, 1800], q: 5, shape: 'bandpass', vib: [31, 160] }); hit('wood', t, 0.5 * k, 0.6);
      const c = voicing(chordAt(t), 67, 7); run('celesta', c, t + 0.16, 0.05, 0.24 * k, 0.6); hit('tamb', t + 0.2, 0.3 * k, 1); hit('tamb', t + 0.42, 0.24 * k, 1.1);
    },
    fever(d, t, k) {
      const c = voicing(chordAt(t), 60, 8);
      if (d.on) { hit('crash', t, 0.3 * k, 1.2); run('star', c, t, 0.045, 0.24 * k, 0.5); for (const m of c.slice(0, 3)) sustain('sfx', 'brass', m, t + 0.3, 0.45, 0.13 * k, sfxBus, SUNG.brass); noise(t, 0.6, 0.35 * k, 800, 6000, { q: 1, attack: 0.35 }); }
      else run('star', c.slice(0, 5).reverse(), t, 0.07, 0.2 * k, 0.4);
    },
    stomp(d, t, k) { tone('sine', [[0, 520], [0.07, 150], [0.24, 620]], t, 0.28, 0.4 * k, { hold: 0.1 }); noise(t, 0.08, 0.32 * k, 1400, 500, { q: 1 }); ping('marimba', voicing(chordAt(t), 72, 1)[0], t + 0.09, 0.34 * k); },
    hit(d, t, k) {
      if (d.shielded) { hit('wood', t, 0.4 * k, 0.7); return; }
      hit('kick', t, 0.6 * k, 1.5); noise(t, 0.12, 0.7 * k, 1600, 600); dull(900, t, 0.5);
      // "ay!": a squeaky little vowel
      tone('sawtooth', [[0, 620], [0.07, 880], [0.26, 430]], t + 0.03, 0.3, 0.55 * k, { lp: [1500, 800], q: 3, shape: 'bandpass', hold: 0.14, vib: [14, 40] });
      tone('triangle', [[0, 620], [0.07, 880], [0.26, 430]], t + 0.03, 0.28, 0.16 * k, { hold: 0.12 });
    },
    shieldBreak(d, t, k) { noise(t, 0.16, 0.34 * k, 5200, 2400, { q: 1.2 }); run('celesta', voicing(chordAt(t), 72, 4).reverse(), t, 0.05, 0.26 * k, 0.5); hit('tek', t, 0.4 * k, 0.8); },
    rescue(d, t, k) {                                // rubber squeaks, then a sigh of relief
      for (let i = 0; i < 3; i++) { const f = 700 + i * 170; tone('sawtooth', [[0, f], [0.05, f * 1.45], [0.1, f * 1.2]], t + i * 0.13, 0.12, 0.3 * k, { lp: [2200, 2600], q: 4, shape: 'bandpass', vib: [38, 90] }); }
      noise(t + 0.1, 0.5, 0.35 * k, 500, 2200, { q: 1, attack: 0.2 }); const c = voicing(chordAt(t), 64, 4); run('kalimba', [c[1], c[2], c[3]], t + 0.45, 0.1, 0.32 * k, 0.6);
    },
    mission(d, t, k) { const s = songOr(), b = 72 + ((s.tonic + 5) % 12) - 5 + shift, th = s.penta.includes(4) ? 4 : 3; duck(0.6, t, 0.5, 0.6); run('celesta', [b, b + th, b + 7, b + 12], t, 0.1, 0.34 * k, 0.8); run('marimba', [b - 12, b - 5, b], t, 0.15, 0.26 * k); hit('tamb', t + 0.3, 0.35 * k, 1); },
    bossStart(d, t, k) { duck(0.75, t, 0.2, 0.5); tone('sawtooth', [[0, 95], [0.25, 150], [1, 62]], t, 1.1, 0.4 * k, { lp: [420, 900], q: 4, attack: 0.08, hold: 0.6, vib: [23, 140] }); noise(t, 0.9, 0.6 * k, 380, 200, { q: 1.4, attack: 0.1 }); },
    bossAttack(d, t, k) {                            // warning: two rising calls, pitch by the kind of attack
      let h = 0; for (const c of String(d.kind || '')) h = (h * 7 + c.charCodeAt(0)) % 5;
      const m = 60 + (songOr().tonic % 12) + [0, 3, 5, 7, 8][h] + shift, f = midiToFreq(m > 72 ? m - 12 : m);
      for (let i = 0; i < 2; i++) tone('sawtooth', [[0, f], [0.12, f * 1.42]], t + i * 0.16, 0.16, 0.24 * k, { lp: [1300, 2600], q: 2, hold: 0.07 });
      noise(t, 0.4, 0.3 * k, 400, 1500, { q: 2, attack: 0.25 });
    },
    bossImpact(d, t, k) { hit('boom', t, 0.5 * k, 1.1); hit('tom', t, 0.35 * k, 0.6); noise(t, 0.3, 0.6 * k, 900, 260, { q: 0.7 }); },
    bossHit(d, t, k) { hit('boom', t, 0.55 * k, 1.5); hit('snare', t, 0.4 * k, 0.7); tone('sawtooth', [[0, 420], [0.08, 560], [0.4, 130]], t, 0.42, 0.42 * k, { lp: [1800, 500], q: 3, hold: 0.18, vib: [19, 120] }); run('marimba', voicing(chordAt(t), 72, 2), t + 0.05, 0.06, 0.34 * k); },
    bossDown(d, t, k) {
      const s = homeSong(), b = 60 + ((s.tonic + 5) % 12) - 5, th = s.penta.includes(4) ? 4 : 3, brass = (iv, at, dur, v) => sustain('sfx', 'brass', b + iv, t + at, dur, v * k, sfxBus, SUNG.brass);
      hit('boom', t, 0.5 * k, 1); hit('crash', t, 0.3 * k);
      for (const [at, iv, dur] of [[0.25, 7, 0.1], [0.4, 7, 0.1], [0.55, 7, 0.1], [0.7, 12, 0.34], [1.1, 7, 0.14], [1.28, 12, 0.9]]) { brass(iv, at, dur, 0.24); brass(iv - (iv === 7 ? 7 - th : 5), at, dur, 0.15); }
      brass(12 + th, 1.28, 0.9, 0.17); hit('dum', t + 0.7, 0.4 * k); hit('boom', t + 1.28, 0.4 * k, 1.2); hit('crash', t + 1.28, 0.26 * k, 1.1);
      run('celesta', [12, 12 + th, 19, 24, 24 + th, 31].map((iv) => b + iv), t + 1.34, 0.07, 0.2 * k, 0.8);
    },
    barrierHit(d, t, k) { if (t - lastBarrier < 0.15 && t >= lastBarrier) return; lastBarrier = t; tone('square', [[0, 190], [0.12, 120]], t, 0.18, 0.2 * k, { lp: [2600, 700], vib: [60, 300] }); noise(t, 0.12, 0.4 * k, 4200, 2200, { q: 2 }); hit('tek', t, 0.3 * k, 0.9); },
    death(d, t, k) {
      duck(0.22, t, 1.0, 1.6); dull(16000, t, 0);
      const s = t + (d.reason === 'enemy' ? 0.16 : 0);   // slide whistle down, then a small "boink"
      tone('triangle', [[0, 1050], [0.1, 1180], [0.85, 190]], s, 0.95, 0.4 * k, { attack: 0.03, hold: 0.55, vib: [7.5, 65, 0.6] });
      tone('sine', [[0, 210], [0.05, 150], [0.2, 330]], s + 0.92, 0.26, 0.45 * k, { hold: 0.08 });
      hit('kick', s + 0.92, 0.4 * k, 1.2);
    },
    season(d, t, k) { noise(t, 1.1, 0.2 * k, 700, 7000, { q: 1.4, attack: 0.7 }); for (let i = 0; i < 13; i++) ping('celesta', ladderNote(songOr(), i + 1) + 12, t + i * 0.062, (0.1 + i * 0.011) * k, 0.5); },
    record(d, t, k) {
      const s = songOr(), third = s.penta.includes(4) ? 4 : 3, base = 60 + s.tonic - (s.tonic > 7 ? 12 : 0);
      duck(0.55, t, 1.0, 0.8);
      for (const [at, iv] of [[0, 0], [0.13, 0], [0.26, third], [0.39, 7], [0.62, third], [0.75, 12]]) { const dur = iv === 12 ? 0.6 : 0.12; sustain('sfx', 'brass', base + iv, t + at, dur, 0.24 * k, sfxBus, SUNG.brass); ping('celesta', base + iv + 12, t + at, 0.26 * k, iv === 12 ? 1 : 0.3); }
      ping('celesta', base + 31, t + 0.85, 0.18 * k); ping('celesta', base + 36, t + 0.95, 0.16 * k);
    },
    ui(d, t, k) {
      if (d.name === 'upgrade' || d.name === 'buy') { run('kalimba', voicing(chordAt(t), 67, 4), t, 0.06, 0.3 * k, 0.5); hit('tamb', t, 0.35 * k, 1.1); hit('tamb', t + 0.22, 0.25 * k, 1.25); return; }
      ping('marimba', 79, t, 0.3 * k, 0.12); hit('wood', t, 0.16 * k, 1.1);
    },
    start(d, t, k) { duck(1, t, 0, 0); dull(16000, t, 0); run('kalimba', voicing(chordAt(t), 67, 4), t, 0.075, 0.27 * k); },
  };
  const SMALL = { land: 9, collect: 9, break: 12, barrierHit: 10, bossImpact: 12 };

  return {
    schedule,
    play(name, data, t, k = 1) { cap = SMALL[name] || SFX_VOICES; try { FX[name]?.(data || {}, t, k); } finally { cap = SFX_VOICES; } },
    setSeason(n) { wanted = Math.max(0, Math.floor(n) || 0); },
    setBoss(id, pause = 0) { boss = id ? (BOSS_SONGS[id] ? id : 'salyangoz') : null; gap = pause; phase = 1; },
    setPhase(n) { phase = n; },
    setFever(v) { fever = !!v; },
    setHeat(v) { heat = v; },
    thin() { if (!song?.boss) level = 0; },          // after a hit the band drops to the bare tune at once
    setMusic(v, t) { musicOn = v; ramp(musicBus.gain, v ? MUSIC_VOL : 0, t, 0.25); ramp(musicSend.gain, v ? MUSIC_VOL : 0, t, 0.25); },
    setSfx(v, t) { sfxOn = v; ramp(sfxBus.gain, v ? SFX_VOL : 0, t, 0.05); ramp(ambBus.gain, v ? AMB_VOL : 0, t, 0.3); },
    fade(v, t, time) { ramp(master.gain, v, t, time); },
    voicesAt(t) { let n = 0; for (const k in live) for (const v of live[k]) if (v[0] <= t && v[1] > t) n++; return n; },
    get info() { return { song: song?.id, bar, step, nextT, level, phase, fever, voices: live.music.length, sfxVoices: live.sfx.length, retired: retired.length, buffers: cache.size, lost }; },
  };
}

// ---------------------------------------------------------------- public module
export function createAudio(bus) {
  let ctx = null, engine = null, dead = false, music = true, sfx = true, season = 0, paused = false, inRun = false;
  let wokeAt = -1e9, clickAt = -1e9, sleepTimer = 0;
  let combo = 0, comboAt = 0, high = 0, calm = 0, thrill = 0, last = 0;   // what the band listens to
  const wall = () => (typeof performance !== 'undefined' ? performance.now() : Date.now());
  const safe = (f) => { try { return f(); } catch (e) { if (typeof console !== 'undefined') console.warn('ses:', e?.message); } };

  function create() {
    if (ctx || dead) return;
    const AC = globalThis.AudioContext || globalThis.webkitAudioContext;
    if (!AC) { dead = true; return; }
    try {
      try { ctx = new AC({ latencyHint: 'interactive' }); } catch { ctx = new AC(); }
      engine = createEngine(ctx, Math.floor(Math.random() * 1000));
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
  // Intensity 0..1 from combo, height inside the season, later laps and recent action; a hit empties it for a while.
  function heat(dt) {
    if (wall() - comboAt > 4000) combo = Math.max(0, combo - dt * 3);
    calm = Math.max(0, calm - dt / 12); thrill = Math.max(0, thrill - dt / 10);
    if (!inRun) return 0.3;
    return Math.min(1, Math.max(0, 0.12 + Math.min(1, combo / 14) * 0.45 + Math.min(1, Math.max(0, high - season * 70) / 70) * 0.35 + Math.min(0.2, season * 0.04) + thrill * 0.25) * (1 - calm));
  }
  // While paused the context clock stands still, so the note grid stays in sync by itself.
  function tick() {
    if (ctx.state !== 'running' || paused) return;
    const now = ctx.currentTime, dt = Math.min(0.5, now - last);
    last = now;
    safe(() => { engine.setHeat(heat(dt)); engine.schedule(now + 0.28, now); });
  }
  function fx(name, data, k) {
    if (!engine || !sfx || paused) return;
    // Not running yet but just woken: the clock is frozen, the sound comes out with the resume.
    if (ctx.state !== 'running' && wall() - wokeAt > 800) return;
    safe(() => engine.play(name, data, ctx.currentTime + 0.004, k));
  }
  function wake() { clearTimeout(sleepTimer); if (!ctx) return; resume(); safe(() => engine.fade(1, ctx.currentTime, 0.08)); }
  // The first tap anywhere starts the menu music; later taps wake a context the system put to sleep.
  const gesture = () => { if (!paused) { create(); resume(); } };
  if (typeof addEventListener === 'function') for (const e of ['pointerup', 'touchend', 'click', 'keydown']) safe(() => addEventListener(e, gesture, { capture: true, passive: true }));

  // First what the band has to know, then the sound itself.
  const hear = {
    land(d) { high = Math.max(high, d.y || 0); }, collect(d) { combo = d.combo || 0; comboAt = wall(); },
    stomp() { thrill = Math.min(1, thrill + 0.4); }, chest() { thrill = 1; }, slamLand() { thrill = Math.min(1, thrill + 0.15); },
    hit(d) { if (!d.shielded) { calm = 1; combo = thrill = 0; engine?.thin(); } }, rescue() { calm = 1; combo = 0; engine?.thin(); },
    fever(d) { engine?.setFever(d.on); }, start() { inRun = true; combo = calm = thrill = high = 0; },
    bossStart(d) { engine?.setBoss(d.id); }, bossHit(d) { if (d.hp <= 1) engine?.setPhase(2); },
    bossDown() { engine?.setBoss(null, 2.3); thrill = 1; }, death() { engine?.setFever(false); engine?.setBoss(null, 1.2); calm = 1; },
  };
  for (const name of ['land', 'break', 'collect', 'power', 'powerEnd', 'stomp', 'hit', 'shieldBreak', 'season', 'record', 'start', 'death', 'airjump', 'slamStart', 'slamLand', 'mode', 'barrelFire',
    'chest', 'fever', 'bossStart', 'bossAttack', 'bossImpact', 'bossHit', 'bossDown', 'barrierHit', 'rescue', 'mission', 'ui']) {
    bus.on(name, (d) => {
      if (name === 'ui') clickAt = wall();
      hear[name]?.(d || {});
      fx(name, d, name === 'land' && !inRun ? 0.3 : 1);   // the squirrel also bounces behind the menu
    });
  }

  return {
    unlock() { paused = false; create(); wake(); },
    setMusic(v) { music = !!v; if (engine) safe(() => engine.setMusic(music, ctx.currentTime)); },
    setSfx(v) { sfx = !!v; if (engine) safe(() => engine.setSfx(sfx, ctx.currentTime)); },
    setSeason(n) {
      season = Math.max(0, Math.floor(n) || 0);
      engine?.setSeason(season);
      if (season === 0) { inRun = false; engine?.setBoss(null, 0); engine?.setFever(false); }   // a new run or the menu
    },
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
    get debug() { return { state: ctx?.state || 'none', season, live: engine?.voicesAt(ctx.currentTime) || 0, ...(engine?.info || {}) }; },
  };
}
