// node test/audio.test.js — the score and the instruments, without a browser
import assert from 'node:assert';
import { SONGS, BOSS_SONGS, FORMS, RATE, noteToMidi, midiToFreq, parseChord, voicing, ladderNote, renderInstrument, renderDrum, renderLoop, createAudio } from '../js/audio.js';
import { createBus, BOSSES } from '../js/config.js';

assert.equal(noteToMidi('A4'), 69);
assert.equal(noteToMidi('Bb5'), 82);
assert.deepEqual(voicing(parseChord('C'), 60, 4), [60, 64, 67, 72]);
const SCALE = { bahar: [7, 9, 11, 2, 4], yaz: [2, 4, 6, 7, 9, 11, 1], sonbahar: [9, 11, 0, 2, 4, 6, 7], kis: [5, 7, 9, 10, 0, 2, 4], yildiz: [0, 2, 4, 5, 7, 9, 11] };
for (const s of SONGS) {
  for (const [name, bars] of Object.entries(s.bars)) {
    assert.equal(bars.length, 8, s.id + name);
    bars.forEach((b, i) => {
      assert.equal(b.steps, s.steps, `${s.id} ${name} bar ${i + 1}`);
      for (const n of b.notes) assert(SCALE[s.id].includes(n.midi % 12), `${s.id} ${name} bar ${i + 1} note ${n.midi}`);
    });
    assert.equal(s.harmony[name].length, 8);
  }
  for (const p of [...s.bass, ...s.arps, ...Object.values(s.drums), ...Object.values(s.hot), s.counter.rhythm]) assert.equal(p.length, s.steps, s.id + ' ' + p);
  for (let c = 1; c < 13; c++) assert(ladderNote(s, c + 1) > ladderNote(s, c));
  for (let c = 1; c < 200; c++) assert(ladderNote(s, c) <= 98 && SCALE[s.id].includes(ladderNote(s, c) % 12));
}
// Instruments are in tune: the best autocorrelation period near the expected one
for (const inst of ['kalimba', 'marimba', 'celesta', 'star', 'bass', 'saz', 'nylon']) for (const m of inst === 'bass' ? [36, 48] : [60, 72, 84]) {
  const d = renderInstrument(inst, m), P = RATE / midiToFreq(m), at = 1600;
  let peak = 0; for (const v of d) { assert(Number.isFinite(v)); peak = Math.max(peak, Math.abs(v)); }
  assert(peak > 0.3 && peak < 1.25, inst + m + ' peak ' + peak);
  const c = (lag) => { let s = 0; for (let i = at; i < at + 4000; i++) { const x = i + lag, k = Math.floor(x), f = x - k; s += d[i] * (d[k] * (1 - f) + d[k + 1] * f); } return s; };
  let best = 0, bv = -1e9; const K = 8;            // over several periods for precision
  for (let q = 0.97; q < 1.03; q += 0.0005) { const v = c(P * K * q); if (v > bv) { bv = v; best = q; } }
  const cents = -1200 * Math.log2(best);
  assert(Math.abs(cents) < 9, `${inst} ${m} off by ${cents.toFixed(1)} cents`);
}
for (const s of SONGS) for (const n of Object.keys(s.drums)) assert(renderDrum(n).every(Number.isFinite));
for (const id of BOSSES) {
  const s = BOSS_SONGS[id];
  for (const f of FORMS.flat()) { assert.equal(s.bars[f].length, 8); for (const b of s.bars[f]) { assert.equal(b.steps, 16, id); for (const n of b.notes) assert(n.midi >= 55 && n.midi <= 90, id + n.midi); } }
}
for (const inst of ['pad', 'strings', 'brass', 'flute', 'ney', 'organ']) {   // loops have no step at the seam
  const d = renderLoop(inst, 60);
  let big = 0; for (let i = 1; i < d.length; i++) big = Math.max(big, Math.abs(d[i] - d[i - 1]));
  assert(Math.abs(d[0] - d[d.length - 1]) <= big * 1.01, inst + ' seam');
}
// No WebAudio at all: everything is a silent no-op
const bus = createBus(), a = createAudio(bus);
a.setMusic(false); a.setSfx(true); a.setSeason(12); a.setPaused(true); a.setPaused(false); a.unlock();
for (const e of ['land', 'break', 'collect', 'power', 'powerEnd', 'stomp', 'hit', 'shieldBreak', 'death', 'season', 'record', 'start', 'ui', 'bossStart', 'bossHit', 'bossDown', 'fever', 'rescue', 'mode', 'chest']) bus.emit(e);
console.log('audio ok');
