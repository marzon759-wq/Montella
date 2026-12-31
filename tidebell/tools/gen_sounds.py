"""All music and effects are synthesised here from scratch: original tunes, no samples."""
import numpy as np, os, subprocess, json, zlib
from scipy.signal import butter, sosfilt, fftconvolve
from scipy.io import wavfile
from concurrent.futures import ProcessPoolExecutor
SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = HERE + "/../src/main/resources/assets/tidebell/sounds"
rng = np.random.default_rng(7)
def seed(name):
    global rng; rng = np.random.default_rng(zlib.crc32(name.encode()))
def T(d): return np.arange(int(d * SR)) / SR
def filt(x, kind, f, o=2): return sosfilt(butter(o, np.array(f) / (SR / 2), kind, output="sos"), x)
def noise(d): return rng.standard_normal(int(d * SR))
def env(d, a, r): t = T(d); return np.minimum(1, t / a) * np.exp(-np.maximum(0, t - a) / r)
def verb(x, d=1.6, mix=0.25, lp=4000):
    ir = filt(noise(d) * np.exp(-T(d) * 5 / d), "low", lp); ir /= np.sqrt((ir ** 2).sum())
    w = fftconvolve(x, ir)
    y = np.zeros(len(w)); y[:len(x)] = x * (1 - mix); return y + w * mix
def add(buf, x, t, g=1.0):
    i = int(t * SR); 
    if i >= len(buf): return
    n = min(len(x), len(buf) - i); buf[i:i + n] += x[:n] * g
def metal(d, fs, r, seedv=0):
    t = T(d); return sum(np.sin(2 * np.pi * f * t + i) * np.exp(-t * (1 + i * .5) / r) / (1 + i * .35) for i, f in enumerate(fs))
_pl = {}
def pluck(f, d=1.6, bright=0.5):
    k = (round(f, 2), d, bright)
    if k in _pl: return _pl[k]
    n = int(SR / f); b = filt(noise(n / SR + .01), "low", 1500 + 7000 * bright)[:n]; b -= b.mean()
    out = np.empty(int(d * SR)); c = b.copy(); damp = 0.996 - 0.0000025 * f * (2 - bright)
    for i in range(0, len(out), n):
        m = min(n, len(out) - i); out[i:i + m] = c[:m]; c = damp * 0.5 * (c + np.roll(c, 1))
    out /= np.abs(out).max(); _pl[k] = out; return out
def bow(f, d, vib=5.2, dark=1200):
    t = T(d); ph = 2 * np.pi * np.cumsum(f * (1 + .004 * np.sin(2 * np.pi * vib * t) * np.minimum(1, t))) / SR
    x = sum(np.sin(k * ph) / k for k in range(1, 9)) + sum(np.sin(k * ph * 1.004) / k for k in range(1, 6))
    a = min(.35, d * .3); e = np.minimum(1, t / a) * np.minimum(1, (d - t) / a)
    return filt(x, "low", dark) * e * .3
def drum(f=62, d=.6, snap=.3):
    t = T(d); return np.sin(2 * np.pi * (f * t + 26 * (1 - np.exp(-t * 28)) / 10)) * np.exp(-t * 7) + snap * filt(noise(d), "band", [900, 5000]) * np.exp(-t * 60)
def tek(d=.12): return filt(noise(d), "band", [1800, 7500]) * np.exp(-T(d) * 55)
def tick(): return metal(.08, [2300, 3900, 5200], .012)
def bell(f=110, d=7):
    t = T(d); return sum(a * np.sin(2 * np.pi * f * r * t) * np.exp(-t / (d * q)) for r, a, q in [(.5, .5, .45), (1, 1, .35), (1.19, .7, .28), (1.5, .4, .2), (2, .6, .18), (2.74, .35, .1), (3.76, .25, .06), (5.4, .2, .03)])
D = 146.83                                                  # D hijaz: D Eb F# G A Bb C
SC = [0, 1, 4, 5, 7, 8, 10]
def n(i, o=0): return D * 2 ** ((SC[i % 7] + 12 * (i // 7 + o)) / 12)
def loopwrap(x, L):                                         # fold the tail onto the start: a clean loop
    m = int(L * SR); y = x[:m].copy(); tail = x[m:m * 2]; y[:len(tail)] += tail; return y

def m_explore():
    b = 60 / 78; bars = 16; L = bars * 4 * b; x = np.zeros(int((L + 5) * SR))
    mel = [(0,1.5,4),(1.5,.5,5),(2,2,4),(4,1,3),(5,1,2),(6,2,1),(8,1.5,2),(9.5,.5,3),(10,1,4),(11,1,2),(12,1,1),(13,3,0),
           (16,1.5,7),(17.5,.5,8),(18,2,7),(20,1,6),(21,1,5),(22,2,4),(24,1,5),(25,1,4),(26,1,3),(27,1,2),(28,1,1),(29,3,0)]
    for rep in (0, 32):
        for s, d, i in mel:
            add(x, pluck(n(i, 1), 2.2, .55), (s + rep) * b, .42)
            if rep: add(x, bow(n(i), d * b * 1.1), (s + rep) * b, .30)
    for bar in range(bars):
        r = [0, 0, 3, 0, 5, 3, 1, 0][bar % 8]
        add(x, bow(n(r, -1), 4 * b * 1.1, dark=500), bar * 4 * b, .55)
        for q, st in [(0, 0), (1.5, 4), (2.5, 7), (3.5, 4)]: add(x, pluck(n(r + st, -1), 1.8, .3), (bar * 4 + q) * b, .32)
        add(x, drum(), bar * 4 * b, .45); add(x, tek(), (bar * 4 + 2.5) * b, .12); add(x, tek(), (bar * 4 + 3.5) * b, .08)
    return loopwrap(verb(x, 2.6, .3), L)
def m_combat(boss=False):
    bpm = 152 if boss else 138; e = 60 / bpm / 2; bars = 16; L = bars * 9 * e; x = np.zeros(int((L + 4) * SR))   # 9/8: 2+2+2+3
    riff = [0, 0, 4, 3, 2, 1, 2, 1, 0]; alt = [7, 7, 6, 5, 4, 5, 4, 2, 1]
    for bar in range(bars):
        r = ([0, 0, 1, 0, 3, 3, 1, 0] if not boss else [0, 1, 0, 1, 4, 3, 1, 0])[bar % 8]; t0 = bar * 9 * e
        for q in (0, 2, 4, 6): add(x, drum(58 if boss else 66, .5, .5), t0 + q * e, .75 if q in (0, 6) else .5)
        for q in range(9): add(x, tek(), t0 + q * e, .2 if q in (3, 8) else .09)
        for q in range(9): add(x, pluck(n((alt if bar % 4 == 3 else riff)[q] + r), .7, .8), t0 + q * e, .4)
        for q in (0, 4, 6): add(x, bow(n(r, -1), 2.2 * e, dark=900), t0 + q * e, .7)
        if bar >= 8:
            for s, d, i in [(0, 4, 4), (4, 2, 5), (6, 3, [4, 3, 2, 1][bar % 4])]: add(x, bow(n(i + r, 1), d * e, dark=2600), t0 + s * e, .33)
        if boss:
            for q in range(18): add(x, tick(), t0 + q * e / 2, .12)
            if bar % 4 == 0: add(x, bell(73.4, 5), t0, .45)
    return loopwrap(np.tanh(verb(x, 1.2, .16) * .8), L)
def m_sad():
    b = 60 / 58; L = 32 * b; x = np.zeros(int((L + 6) * SR))
    for s, d, i in [(0,3,4),(3,1,3),(4,4,2),(8,2,3),(10,2,1),(12,4,0),(16,3,7),(19,1,5),(20,4,4),(24,2,2),(26,2,1),(28,4,0)]:
        add(x, bow(n(i), d * b * 1.15, 4.6, 1800), s * b, .5); add(x, pluck(n(i, 1), 2.5, .2), s * b, .22)
    for bar, r in enumerate([0, 5, 3, 0, 3, 0, 1, 0]):
        add(x, bow(n(r, -1), 4.4 * b, dark=420), bar * 4 * b, .6)
        for q in range(4): add(x, pluck(n(r + [0, 4, 7, 4][q]), 2.4, .15), (bar * 4 + q) * b, .2)
    return loopwrap(verb(x, 3.2, .38), L)
def m_end():
    b = 60 / 84; L = 64 * b; x = np.zeros(int((L + 6) * SR)); M = [0, 2, 4, 5, 7, 9, 11]
    def g(i, o=0): return D * 2 ** ((M[i % 7] + 12 * (i // 7 + o)) / 12)       # the same tune, turned to major
    mel = [(0,1.5,4),(1.5,.5,5),(2,2,4),(4,1,3),(5,1,2),(6,2,1),(8,1.5,2),(9.5,.5,3),(10,1,4),(11,1,2),(12,1,1),(13,3,0)]
    for rep in range(4):
        for s, d, i in mel:
            t = (s + rep * 16) * b
            add(x, pluck(g(i + (2 if rep == 2 else 0), 1), 2.2, .7), t, .4); add(x, bow(g(i), d * b * 1.15, dark=2400), t, .2 + .1 * rep)
            if rep > 1: add(x, bow(g(i + 2), d * b * 1.15, dark=2000), t, .22)
        for bar, r in enumerate([0, 3, 4, 0]):
            t = (rep * 16 + bar * 4) * b
            add(x, bow(g(r, -1), 4.4 * b, dark=800), t, .6)
            for q in range(8): add(x, pluck(g(r + [0, 2, 4, 7, 4, 2, 4, 2][q]), 1.2, .5), t + q * b / 2, .2)
            for q in (0, 1.5, 2): add(x, drum(), t + q * b, .25 + .1 * rep)
    return loopwrap(verb(x, 2.4, .28), L)
def clang(p=1., d=.9): return verb(metal(d, [p * f for f in (1170, 1930, 2810, 3770, 5230, 6890)], .13) + 2 * filt(noise(d), "high", 3000) * np.exp(-T(d) * 90), .5, .15, 8000)
def whoosh(d=.32, lo=500, hi=3800):
    x = noise(d); t = T(d); e = np.sin(np.pi * t / d) ** 2; y = np.zeros_like(x); k = 8
    for j in range(k):
        f = lo + (hi - lo) * np.sin(np.pi * (j + .5) / k); w = np.clip(1 - np.abs(t / d * k - j - .5), 0, 1); y += filt(x, "band", [f * .7, f * 1.3]) * w
    return y * e
def boom(d=2.4): t = T(d); return np.tanh(3 * (np.sin(2 * np.pi * (38 * t + 5 * (1 - np.exp(-t * 14)))) * np.exp(-t * 2.6) + filt(noise(d), "low", 900) * np.exp(-t * 4.5) + .5 * noise(d) * np.exp(-t * 40)))
def shot(): return verb(np.tanh(4 * (noise(.5) * np.exp(-T(.5) * 34) + 1.4 * np.sin(2 * np.pi * 95 * T(.5)) * np.exp(-T(.5) * 18))), 1.4, .3)
def gears(d, rate, f=1500):
    x = np.zeros(int(d * SR))
    for k in range(int(d * rate)): add(x, metal(.06, [f * rng.uniform(.9, 1.1), f * 1.9, f * 2.7], .01), k / rate, rng.uniform(.6, 1))
    return x
def step(kind):
    d = .22; t = T(d)
    if kind == "sand": return filt(noise(d), "band", [600, 4200]) * np.minimum(1, t / .02) * np.exp(-t * 26) + .3 * np.sin(2 * np.pi * 70 * t) * np.exp(-t * 40)
    if kind == "brass": return .5 * metal(d, [420, 910, 1730], .03) + np.sin(2 * np.pi * 85 * t) * np.exp(-t * 35)
    return np.sin(2 * np.pi * rng.uniform(110, 140) * t) * np.exp(-t * 38) + .5 * filt(noise(d), "band", [300, 1800]) * np.exp(-t * 60)
def hum(f0, f1, d, breath=.25):                               # a wordless vocal effort
    t = T(d); f = np.linspace(f0, f1, len(t)); ph = 2 * np.pi * np.cumsum(f) / SR
    src = sum(np.sin(k * ph) / k for k in range(1, 24)) + breath * noise(d)
    return (filt(src, "band", [450, 850]) + .6 * filt(src, "band", [1000, 1500]) + .3 * filt(src, "low", 300)) * np.sin(np.pi * np.clip(t / d, 0, 1) ** .6)
def wind():
    L = 12; x = noise(L + 2); t = T(L + 2); lfo = .55 + .45 * np.sin(2 * np.pi * t / L * 2) * np.sin(2 * np.pi * t / L * 3 + 1)
    y = filt(x, "band", [180, 700]) * lfo + .35 * filt(x, "band", [900, 1500]) * lfo ** 3
    f = int(2 * SR); m = int(L * SR); z = y[:m].copy(); r = np.linspace(0, 1, f); z[:f] = z[:f] * r + y[m:m + f] * (1 - r); return z
def sea():
    d = 12; t = T(d); return filt(noise(d), "low", 1400) * np.minimum(1, t / 6) ** 2 * np.minimum(1, (d - t) / 3) + .5 * filt(noise(d), "band", [2000, 7000]) * np.minimum(1, t / 8) ** 3 * np.minimum(1, (d - t) / 3)
def fall():
    x = gears(1.1, 26, 900) * np.linspace(1, .2, int(1.1 * SR)); add(x, clang(.5), .45, .8); add(x, boom(.5), .5, .5); return x
def rewind(): x = gears(1.4, 34, 1900) * np.linspace(.2, 1, int(1.4 * SR)); return x + .4 * hum(90, 220, 1.4, .1)[:len(x)]
J = {
 "music/explore": m_explore, "music/combat": m_combat, "music/boss": lambda: m_combat(True), "music/sad": m_sad, "music/ending": m_end,
 "ambient/wind": wind, "ambient/clocks": lambda: verb(np.concatenate([np.pad(tick() * a, (0, SR - len(tick()))) for a in (1, .7) * 4]), 1, .3)[:8 * SR],
 "sfx/clang1": clang, "sfx/clang2": lambda: clang(1.18), "sfx/clang3": lambda: clang(.86), "sfx/parry": lambda: verb(clang(1.5, 1.6)[:SR] + .8 * bell(880, 1.0)[:SR], 1.2, .3),
 "sfx/swing1": whoosh, "sfx/swing2": lambda: whoosh(.28, 700, 4600), "sfx/swing_heavy": lambda: whoosh(.55, 200, 2200),
 "sfx/hit1": lambda: clang(.6, .4)[:int(.4 * SR)] * .7 + np.pad(drum(90, .3, 1), (0, int(.1 * SR)))[:int(.4 * SR)], "sfx/hit2": lambda: clang(.7, .4)[:int(.4 * SR)] * .7 + np.pad(drum(80, .3, 1), (0, int(.1 * SR)))[:int(.4 * SR)],
 "sfx/hurt1": lambda: hum(190, 120, .28), "sfx/hurt2": lambda: hum(170, 130, .34), "sfx/effort1": lambda: hum(150, 185, .2, .5), "sfx/effort2": lambda: hum(165, 140, .24, .5),
 "sfx/shot": shot, "sfx/reload": lambda: np.concatenate([gears(.3, 14, 1200), clang(.9, .3)[:int(.3 * SR)] * .4]), "sfx/cannon": lambda: verb(boom(), 3, .35), "sfx/explosion": lambda: verb(boom(3), 2.5, .3),
 "sfx/roll": lambda: whoosh(.4, 250, 1300), "sfx/heal": lambda: verb(sum(np.pad(pluck(n(i, 1), 1.2, .4), (int(k * .09 * SR), int((.4 - k * .09) * SR))) for k, i in enumerate((0, 2, 4, 7))), 1.2, .3),
 "sfx/gears": lambda: gears(.7, 22), "sfx/rewind": rewind, "sfx/breakdown": fall, "sfx/bell": lambda: verb(bell(98, 9), 3, .3), "sfx/bell_dull": lambda: filt(bell(98, 2), "low", 300) * np.exp(-T(2) * 4), "sfx/sea": sea,
 "sfx/chapter": lambda: verb(bell(147, 4) * .6 + np.pad(bow(n(0, -1), 3, dark=600), (0, SR)), 2, .3), "sfx/ui": lambda: tick() , "sfx/pulse": lambda: verb(np.tanh(2 * hum(70, 40, 1.0, .1)) + bell(146, 1.0) * .4, 1.2, .3),
 **{f"sfx/step_{k}{i}": (lambda k=k: step(k)) for k in ("sand", "wood", "brass") for i in (1, 2, 3)},
}
def run(k):
    seed(k); x = np.asarray(J[k](), float); pk = np.abs(x).max(); x = x / pk * (.62 if k.startswith("music") else .3 if k.startswith("ambient") else .85)
    if not k.startswith(("music", "ambient")): x[-300:] *= np.linspace(1, 0, 300)
    p = f"{OUT}/{k}.ogg"; os.makedirs(os.path.dirname(p), exist_ok=True); w = f"{HERE}/raw/{k.replace('/', '_')}.wav"
    wavfile.write(w, SR, (x * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", w, "-ac", "1", "-c:a", "libvorbis", "-q:a", "4", p], check=True)
    return k, len(x) / SR
if __name__ == "__main__":
    with ProcessPoolExecutor(4) as ex: r = dict(ex.map(run, J))
    from story_lines import LINES
    ev = {}
    def e(name, files, stream=False): ev[name] = {"sounds": [{"name": "tidebell:" + f, "stream": stream} for f in files]}
    for k in J:
        g, s = k.split("/")
        if g != "sfx": e(f"{g}.{s}", [k], True)
        else:
            base = s.rstrip("123"); e("sfx." + base, [q for q in J if q.startswith("sfx/") and q[4:].rstrip("123") == base])
    for k in LINES: e("voice." + k, ["voice/" + k], True)
    json.dump(ev, open(OUT + "/../sounds.json", "w"), indent=0); print(len(ev), "events;", {k: round(v) for k, v in r.items() if k.startswith("music")})
