#!/usr/bin/env python3
"""Synthesises every sound: kicks, whistle, post, net and a stadium full of people. Nothing is recorded."""
import os, json, subprocess, wave
import numpy as np
from concurrent.futures import ThreadPoolExecutor
SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, '..', 'src/main/resources/assets/golazo'); OUT = os.path.join(A, 'sounds'); os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(3)
T = lambda s: np.arange(int(s * SR)) / SR
def band(x, lo, hi, roll=.25):
    f = np.fft.rfftfreq(len(x), 1 / SR); X = np.fft.rfft(x)
    g = 1 / (1 + (lo / np.maximum(f, 1)) ** (2 / roll)) / (1 + (f / hi) ** (2 / roll)); return np.fft.irfft(X * g, len(x))
def noise(s): return rng.standard_normal(int(s * SR))
def write(name, x, peak=.89):
    x = x / (np.abs(x).max() + 1e-9) * peak; p = f'/tmp/{name}.wav'
    with wave.open(p, 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', p, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(OUT, name + '.ogg')], check=True); os.remove(p)
def kick(f0, f1, dur, slap, body):
    t = T(dur); f = f1 + (f0 - f1) * np.exp(-t * 45); x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * body)
    x += .35 * np.sin(2 * np.pi * np.cumsum(f * 2.3) / SR) * np.exp(-t * body * 1.8)
    x += slap * band(noise(dur), 900, 5200) * np.exp(-t * 95) * 1.1; x += slap * .5 * band(noise(dur), 250, 1200) * np.exp(-t * 48); x[:40] *= np.linspace(0, 1, 40); return x
def whistle(parts):
    out = []
    for d, gap in parts:
        t = T(d); trill = 1 + .022 * np.sin(2 * np.pi * 31 * t); env = np.minimum(1, t / .015) * np.minimum(1, (d - t) / .04); am = .72 + .28 * np.sin(2 * np.pi * 31 * t + .6)
        x = sum(a * np.sin(2 * np.pi * np.cumsum(f * trill) / SR) for f, a in ((2790, 1), (3015, .8), (5600, .22))); x += .22 * band(noise(d), 2300, 4200); out += [x * env * am, np.zeros(int(gap * SR))]
    x = np.concatenate(out + [np.zeros(SR // 2)]); e = np.zeros_like(x)
    for d, g in ((.061, .16), (.13, .10), (.22, .06)): k = int(d * SR); e[k:] += g * x[:-k]
    return x + e
def voices(dur, n, f_lo, f_hi, vowel, swell, spread=.5, vib=4.5):
    """many people calling: buzzy tones through the resonances of a vowel, none quite together"""
    t = T(dur); N = len(t); mix = np.zeros(N)
    for i in range(n):
        f = np.exp(rng.uniform(np.log(f_lo), np.log(f_hi))); start = rng.uniform(0, spread); drift = np.interp(t, np.linspace(0, dur, 7), rng.normal(1, .035, 7))
        fr = f * drift * (1 + .012 * np.sin(2 * np.pi * rng.uniform(vib - 1, vib + 1) * t + rng.uniform(0, 6))); ph = np.cumsum(fr) / SR + rng.random(); s = (ph % 1) * 2 - 1
        mix += s * np.clip((t - start) / .18, 0, 1) * swell(np.clip(t - start * .5, 0, None)) * rng.uniform(.4, 1)
    F = np.fft.rfft(mix); fq = np.fft.rfftfreq(N, 1 / SR); g = sum(a * np.exp(-((fq - c) / w) ** 2) for c, w, a in vowel) + .015; return np.fft.irfft(F * g * (fq > 120), N)
AH = [(760, 170, 1), (1220, 220, .75), (2600, 420, .28), (3500, 600, .12)]; OH = [(470, 130, 1), (840, 170, .7), (2500, 400, .12)]
def loop(x, f):
    k = int(f * SR); y = x[:-k].copy(); w = np.sqrt(np.linspace(0, 1, k)); y[:k] = y[:k] * w + x[-k:] * w[::-1]; return y
def claps(dur, n, env):
    x = np.zeros(int(dur * SR) + 3000); c = [band(noise(.03), 700, 3800) * np.exp(-T(.03) * 190) for _ in range(12)]; at = rng.uniform(0, dur, n * 3); keep = rng.random(n * 3) < env(at)
    for a in at[keep][:n]: k = int(a * SR); q = c[rng.integers(12)] * rng.uniform(.3, 1); x[k:k + len(q)] += q
    return x[:int(dur * SR)]
def hall(x, amount=.35):
    n = int(1.3 * SR); ir = rng.standard_normal(n) * np.exp(-np.arange(n) / SR * 4.2); ir = band(ir, 200, 3200); L = len(x) + n; y = np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(ir, L), L)[:len(x)]; return x + y / (np.abs(y).max() + 1e-9) * np.abs(x).max() * amount
def crowd():
    d = 13.0; t = T(d); m = band(noise(d), 260, 900) + .5 * band(noise(d), 900, 2400); lfo = 1 + .22 * np.interp(t, np.linspace(0, d, 24), rng.normal(0, 1, 24)); bed = m * lfo
    v = voices(d, 46, 110, 330, OH, lambda q: np.ones_like(q), .01); x = bed / bed.std() + .75 * v / v.std()
    # a far-off drum and a chant that never quite gets going
    drum = np.zeros_like(x)
    for k in range(26):
        for o in (0, .25) if k % 4 == 3 else (0,):
            a = int((k * .5 + o) * SR); s = T(.28); h = np.sin(2 * np.pi * (72 + 50 * np.exp(-s * 40)) * s) * np.exp(-s * 13); e = min(len(x), a + len(h)); drum[a:e] += h[:e - a]
    return loop(hall(x + 1.5 * drum + .5 * claps(d, 700, lambda a: a * 0 + 1) / .1 * .1, .25), 1.0)
def goal():
    d = 7.5; sw = lambda q: np.minimum(1, q / .25) * np.exp(-np.maximum(0, q - 2.6) * .55); t = T(d); v = voices(d, 130, 140, 520, AH, sw, .45); r = band(noise(d), 350, 3200) * np.minimum(1, t / .3) * np.exp(-np.maximum(0, t - 2.4) * .5)
    return hall(v / v.std() + .8 * r / r.std() + 1.4 * claps(d, 4500, lambda a: np.clip((a - 1) / 2, 0, 1)), .4) * np.minimum(1, (d - t) / 1.2)
def ooh():
    d = 2.6; t = T(d); v = voices(d, 90, 120, 340, OH, lambda q: np.minimum(1, q / .2) * np.exp(-np.maximum(0, q - .7) * 1.7), .22); r = band(noise(d), 250, 1500) * np.minimum(1, t / .3) * np.exp(-np.maximum(0, t - .7) * 1.6); return hall(v / v.std() + .5 * r / r.std(), .35) * np.minimum(1, (d - t) / .6)
def post():
    t = T(1.3); return sum(a * np.sin(2 * np.pi * f * t + p) * np.exp(-t * k) for f, a, k, p in ((412, 1, 5, 0), (1103, .7, 7, 1), (1987, .4, 10, 2), (3120, .22, 15, 0), (4730, .1, 22, 1))) + .8 * band(noise(1.3), 500, 5000) * np.exp(-t * 80)
def net():
    t = T(.55); return band(noise(.55), 1500, 7500) * (np.exp(-t * 11) * np.minimum(1, t / .012)) * (1 + .5 * np.sin(2 * np.pi * 23 * t)) + .3 * band(noise(.55), 200, 900) * np.exp(-t * 26)
J = {'kick_soft': kick(150, 82, .16, .28, 34), 'kick': kick(190, 76, .24, .55, 24), 'kick_hard': kick(240, 66, .34, .95, 17), 'bounce': kick(170, 98, .2, .12, 27), 'catch': kick(210, 120, .16, .8, 36),
     'post': post(), 'net': net(), 'whistle': whistle([(.42, 0)]), 'whistle_end': whistle([(.35, .16), (.35, .16), (1.05, 0)]), 'crowd': crowd(), 'crowd_goal': goal(), 'crowd_ooh': ooh(), 'crowd_clap': hall(claps(3.4, 2200, lambda a: np.minimum(1, a / .3) * np.clip((3.2 - a) / 2, 0, 1)), .3)}
with ThreadPoolExecutor(4) as ex: list(ex.map(lambda k: write(k, J[k], .6 if k == 'crowd' else .89), J))
json.dump({k: {'category': 'ambient' if k == 'crowd' else 'player', 'subtitle': 'subtitles.golazo.' + k, 'sounds': [{'name': 'golazo:' + k, 'stream': k in ('crowd', 'crowd_goal')}]} for k in J}, open(os.path.join(A, 'sounds.json'), 'w'), indent=1)
print({k: round(len(v) / SR, 1) for k, v in J.items()})
