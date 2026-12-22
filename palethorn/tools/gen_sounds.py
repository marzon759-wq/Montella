#!/usr/bin/env python3
"""Every sound of the Palethorn, synthesised: torn voices, wet clicks, chitin on stone."""
import os, json, subprocess, numpy as np
from scipy import signal
SR = 44100
H = os.path.dirname(os.path.abspath(__file__)); A = H + "/../src/main/resources/assets/palethorn"
R = np.random.default_rng(66)
T = lambda d: np.arange(int(d * SR)) / SR
cur = lambda d, *k: np.interp(T(d), [p[0] * d for p in k], [p[1] for p in k])


def smooth_noise(n, hz):
    k = max(4, int(n / SR * hz) + 4)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), R.uniform(-1, 1, k))


def band(x, lo, hi, o=2):
    return signal.sosfilt(signal.butter(o, [max(lo, 15), min(hi, 20000)], "band", fs=SR, output="sos"), x)


def low(x, f, o=2): return signal.sosfilt(signal.butter(o, f, "low", fs=SR, output="sos"), x)
def high(x, f, o=2): return signal.sosfilt(signal.butter(o, f, "high", fs=SR, output="sos"), x)


def formant(x, curves):
    """moving resonances, block by block with overlap"""
    n, B = len(x), 1024
    out = np.zeros(n + B); w = np.hanning(B)
    for s in range(0, n - B, B // 2):
        seg = np.fft.rfft(x[s:s + B] * w); f = np.fft.rfftfreq(B, 1 / SR); g = np.full(len(f), 0.02)
        for fc, bw, a in curves:
            c = fc[min(s + B // 2, n - 1)]; g += a / (1 + ((f - c) / bw) ** 2)
        out[s:s + B] += np.fft.irfft(seg * g)
    return out[:n]


def voice(d, f0, rough=0.5, breath=0.3, forms=((600, 90, 1), (1300, 140, .6), (2700, 250, .35)), sub=0.6, shape=1.0):
    n = len(T(d)); f = f0 * (1 + 0.05 * rough * smooth_noise(n, 45) + 0.10 * rough * smooth_noise(n, 11))
    ph = np.cumsum(f) / SR
    saw = 2 * (ph % 1) - 1
    s2 = np.sign(np.sin(np.pi * ph)) * sub * (0.6 + 0.4 * smooth_noise(n, 20))
    chop = np.clip(0.55 + 0.75 * np.sin(2 * np.pi * np.cumsum(23 + 14 * smooth_noise(n, 6)) / SR), 0, 1)       # torn, rattling folds
    x = (saw + s2 + breath * 2 * R.normal(size=n)) * (1 - rough * 0.8 + rough * 0.8 * chop)
    cv = [((np.full(n, c) if np.isscalar(c) else c) * shape, b, a) for c, b, a in forms]
    return formant(x, cv)


def norm(x, p=0.9): return x / (np.abs(x).max() + 1e-9) * p
def drive(x, g): return np.tanh(norm(x) * g)
def env(d, *k): return cur(d, *k)


def room(x, d=0.8, wet=0.25, dark=3500):
    n = int(d * SR); ir = low(R.normal(size=n + 1), dark) * np.exp(-np.arange(n + 1) / SR * 6 / d); ir /= np.sqrt((ir ** 2).sum())
    y = np.concatenate([x, np.zeros(n)]); return y + wet * signal.fftconvolve(x, ir)[:len(y)]


def pad(*xs):
    n = max(map(len, xs)); return sum(np.pad(x, (0, n - len(x))) for x in xs)


def at(x, t): return np.concatenate([np.zeros(int(t * SR)), x])


def click(f=1800, d=0.05, q=8):
    n = len(T(d)); x = R.normal(size=n) * np.exp(-T(d) * 260)
    return sum(a * signal.lfilter(*signal.iirpeak(fc, q, fs=SR), x) for fc, a in ((f, 1), (f * 1.73, .7), (f * 2.9, .4)))


def wet(d, dens=60, lo=500, hi=4500):
    n = len(T(d)); x = np.zeros(n)
    for _ in range(int(d * dens)):
        p = R.integers(0, max(1, n - 2500)); m = R.integers(250, 2200); t = np.arange(m) / SR
        fr = R.uniform(lo, hi) * (1 + R.uniform(-.5, 1.4) * t * 25)
        x[p:p + m] += np.sin(2 * np.pi * np.cumsum(fr) / SR) * np.hanning(m) * R.uniform(.1, 1) ** 2
    return x


def thump(f=70, d=0.5): t = T(d); return np.sin(2 * np.pi * np.cumsum(f * (0.5 + 1.2 * np.exp(-t * 28))) / SR) * np.exp(-t * 9)


def chitin(d=0.22, f=1): t = T(d); return sum(a * np.sin(2 * np.pi * fr * f * t + R.uniform(0, 6)) * np.exp(-t * k) for fr, a, k in ((1430, .5, 48), (2310, .35, 60), (3890, .28, 85), (780, .5, 40))) + 0.5 * high(R.normal(size=len(t)), 2500) * np.exp(-t * 190)


def rattle(d, r0, r1, f=1500):
    x = np.zeros(len(T(d)) + SR // 5); t = 0
    while t < d:
        c = click(f * R.uniform(.8, 1.25)) * R.uniform(.5, 1); p = int(t * SR); x[p:p + len(c)] += c
        t += 1 / np.interp(t / d, [0, 1], [r0, r1]) * R.uniform(.7, 1.35)
    return x[:len(T(d))]


def ambient(i):
    d = (2.2, 2.6, 1.9)[i]
    br = band(R.normal(size=len(T(d))), 350, 2300) * env(d, (0, 0), (.35, .7), (.5, .1), (.62, .5), (1, 0))
    g = voice(d, cur(d, (0, 48), (.5, 62), (1, 42)), .9, .35, ((420, 90, 1), (980, 130, .6), (2300, 300, .3))) * env(d, (0, 0), (.2, .8), (.6, .5), (1, 0))
    return room(norm(br) * .45 + norm(g) * .6 + norm(rattle(d, 9 + 5 * i, 24 - 6 * i)) * .5 * env(d, (0, 0), (.3, 1), (1, .2)) + norm(wet(d, 25)) * .15, .7, .3)


def call(i):
    d = 4.2; k = 1 + .1 * i
    f = cur(d, (0, 150 * k), (.12, 330 * k), (.4, 390 * k), (.7, 300 * k), (1, 120))
    x = voice(d, f, .28, .10, ((cur(d, (0, 500), (.4, 1100), (1, 450)), 120, 1), (cur(d, (0, 1200), (.4, 2300), (1, 1100)), 180, .5)), .35) * env(d, (0, 0), (.1, .7), (.45, 1), (.8, .5), (1, 0))
    y = voice(d, f * .497, .6, .1, ((600, 120, 1),), .8) * env(d, (0, 0), (.2, .5), (.8, .6), (1, 0))
    return low(room(norm(x) * .7 + norm(y) * .5, 3.0, 1.1, 2200), 3800)


def roar(i):
    d = 2.9
    e = env(d, (0, 0), (.10, .25), (.24, 1), (.62, .95), (1, 0))
    a = voice(d, cur(d, (0, 70), (.24, 190), (.5, 170 + 25 * i), (1, 55)), .85, .5, ((cur(d, (0, 400), (.25, 950), (.7, 850), (1, 380)), 150, 1), (cur(d, (0, 1000), (.25, 1900), (1, 900)), 220, .7), (3300, 420, .5)))
    b = voice(d, cur(d, (0, 420), (.24, 1150), (.4, 1320), (.65, 980), (1, 300)), .55, .35, ((1500, 260, 1), (2900, 350, .9), (4600, 600, .5)), .2)
    c = voice(d, cur(d, (0, 35), (.3, 62), (1, 30)), .7, .2, ((180, 70, 1), (420, 100, .6)), .9)
    x = drive(norm(a) * .8 + norm(b) * .55 * env(d, (0, 0), (.22, 1), (.6, .8), (.85, 0)) + norm(c) * .8, 2.6) * e
    return room(x + norm(rattle(d, 30, 14, 1100)) * .25 * env(d, (0, .4), (.2, 0), (.65, 0), (.8, 1), (1, .3)), 1.8, .5, 3000)


def swing(i):
    d = .42; n = R.normal(size=len(T(d)))
    c = cur(d, (0, 500), (.5, 3200 + 500 * i), (1, 700))
    x = formant(n, [(c, 260, 1), (c * 1.9, 400, .5)]) * env(d, (0, 0), (.45, 1), (.6, .7), (1, 0)) ** 1.5
    return pad(norm(x), .25 * norm(at(chitin(.2, 1.4), .02)))


def impale(i):
    t = T(.35)
    x = pad(norm(thump(95, .4)) * .9, norm(high(R.normal(size=len(t)), 900) * np.exp(-t * 34)) * .5, at(norm(wet(.55, 170, 300, 2600) * env(.55, (0, 1), (1, 0))) * .8, .02), norm(chitin(.2, .7)) * .3)
    x = pad(x, *(at(norm(click(900 + 300 * k, .05, 4)) * .5, .02 + .018 * k + R.uniform(0, .01)) for k in range(4)))
    return room(drive(x, 1.6), .3, .15)


def step(i): return room(pad(norm(chitin(.2, .8 + .14 * i)) * .8, norm(thump(130, .12)) * .5, at(norm(chitin(.1, 1.5)) * .2, .03)), .25, .15)


def hurt(i):
    d = .62 + .08 * i
    a = voice(d, cur(d, (0, 330), (.15, 920 + 160 * i), (1, 210)), .7, .45, ((1050, 170, 1), (2300, 260, .8), (3900, 500, .5)))
    b = voice(d, cur(d, (0, 80), (.2, 140), (1, 60)), .8, .2, ((400, 100, 1), (900, 150, .6)))
    return room(drive(norm(a) * .8 + norm(b) * .6, 2.2) * env(d, (0, 0), (.06, 1), (.5, .7), (1, 0)), .6, .3)


def death():
    d = 3.6
    a = voice(d, cur(d, (0, 300), (.08, 1050), (.3, 760), (.6, 260), (1, 60)), .75, .4, ((cur(d, (0, 1200), (.3, 1000), (1, 350)), 170, 1), (2400, 280, .7), (3800, 450, .4)))
    b = voice(d, cur(d, (0, 90), (.2, 150), (1, 28)), .95, .3, ((cur(d, (0, 700), (1, 260)), 110, 1), (1100, 160, .5)))
    x = drive(norm(a) * .75 * env(d, (0, 0), (.04, 1), (.35, .8), (.6, .1), (1, 0)) + norm(b) * .8 * env(d, (0, 0), (.1, .7), (.6, .6), (1, 0)), 2)
    x += norm(rattle(d, 34, 4, 900)) * .5 * env(d, (0, 0), (.45, .2), (.6, 1), (1, .5))
    return room(pad(x, at(norm(thump(55, .7)), 1.12), at(norm(chitin(.3, .6)) * .4, 1.18), at(norm(chitin(.2, .9)) * .3, 1.32)), 1.6, .4, 2600)


def emerge():
    d = 3.2; n = R.normal(size=len(T(d)))
    x = norm(low(n, 110, 3)) * env(d, (0, .1), (.1, 1), (.65, .9), (.8, .3), (1, 0)) + norm(band(R.normal(size=len(n)), 300, 1600) * np.clip(smooth_noise(len(n), 28), 0, 1) ** 2) * .55 * env(d, (0, 0), (.12, 1), (.6, .8), (.8, .15), (1, 0))
    xs = [x] + [at(norm(chitin(.25, .7)) * .5 + 0, t) for t in (.42, .70, 1.0, 1.28, 2.35, 2.55)] + [at(norm(thump(60, .4)) * .8, t) for t in (.40, .68, 1.0, 1.28, 2.35)]
    g = voice(1.6, cur(1.6, (0, 45), (.5, 80), (1, 38)), .9, .3, ((500, 110, 1), (1200, 160, .5))) * env(1.6, (0, 0), (.4, 1), (1, 0))
    return room(drive(pad(*xs, at(norm(g) * .6, 1.4)), 1.3), .8, .25, 2200)


def listen(i):
    d = 1.5
    return room(norm(rattle(d, 7, 38 + 8 * i, 1700)) * env(d, (0, .7), (.7, 1), (1, .2)) + .22 * norm(voice(d, cur(d, (0, 60), (.7, 110), (1, 70)), .8, .4, ((700, 120, 1), (1800, 200, .5)))) * env(d, (0, 0), (.6, 1), (1, 0)), .7, .3)


def slam(i):
    t = T(.7)
    return room(drive(pad(norm(thump(62, .8)), norm(band(R.normal(size=len(t)), 150, 1400) * np.exp(-t * 12)) * .7, norm(chitin(.3, .6)) * .5, at(norm(chitin(.25, .75)) * .4, .025), at(norm(rattle(.5, 40, 12, 700)) * .25, .08)), 1.9), .9, .3, 2500)


def main():
    out = A + "/sounds"; os.makedirs(out, exist_ok=True); js = {}
    for n, f, k, dist in (("ambient", ambient, 3, 24), ("call", call, 2, 80), ("roar", roar, 2, 48), ("swing", swing, 3, 16), ("impale", impale, 3, 20), ("step", step, 4, 24), ("hurt", hurt, 3, 24), ("death", lambda i: death(), 1, 40), ("emerge", lambda i: emerge(), 1, 32), ("listen", listen, 2, 20), ("slam", slam, 2, 32)):
        js[n] = {"subtitle": f"subtitles.palethorn.{n}", "sounds": []}
        for i in range(k):
            x = high(f(i), 28); x = norm(x, .92); e = int(.03 * SR); x[-e:] *= np.linspace(1, 0, e); nm = f"{n}{i + 1}"
            subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "4", f"{out}/{nm}.ogg"], input=x.astype("<f4").tobytes(), check=True)
            js[n]["sounds"].append({"name": f"palethorn:{nm}", "attenuation_distance": dist})
    json.dump(js, open(A + "/sounds.json", "w"), indent=1)


if __name__ == "__main__": main()
