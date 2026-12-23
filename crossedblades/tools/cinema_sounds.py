"""Synthesises the cinematics' own sounds from scratch: no samples, nobody else's recording."""
import numpy as np, os, subprocess, wave, tempfile, json, sys
A = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/denji/'); SR = 44100; rng = np.random.default_rng(3)
def t(s): return np.arange(int(SR * s)) / SR
def lp(x, c):
    c = np.broadcast_to(np.asarray(c, float), x.shape); k = 1 - np.exp(-2 * np.pi * c / SR); y = np.empty_like(x); s = 0.0
    for i in range(len(x)): s += k[i] * (x[i] - s); y[i] = s
    return y
def noise(n): return rng.standard_normal(n)
def sweep(f): return np.sin(2 * np.pi * np.cumsum(f) / SR)
def tail(x, secs, damp, mix):
    n = int(SR * secs); ir = noise(n) * np.exp(-np.arange(n) / SR * damp); ir = lp(ir, 2600); ir /= np.sqrt((ir ** 2).sum()); m = len(x) + n
    w = np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m); y = np.zeros(m); y[:len(x)] = x; return y + w * mix
def out(name, x):
    x = x - x.mean(); x = np.tanh(x / np.abs(x).max() * 2.1); x *= .94 / np.abs(x).max(); f = int(SR * .012); x[-f:] *= np.linspace(1, 0, f)
    with tempfile.NamedTemporaryFile(suffix='.wav') as w:
        with wave.open(w.name, 'wb') as q: q.setnchannels(1); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w.name, '-c:a', 'libvorbis', '-q:a', '5', '-map_metadata', '-1', A + 'sounds/' + name + '.ogg'], check=True)
    print(name, round(len(x) / SR, 2), 's')
# boom: a crack, a chest-deep drop, rubble
T = t(1.5); x = 1.5 * sweep(34 + 120 * np.exp(-T * 13)) * np.exp(-T * 3.4) + 1.1 * lp(noise(len(T)), 200 + 5200 * np.exp(-T * 20)) * np.exp(-T * 6.5) * 2.2 + .8 * noise(len(T)) * np.exp(-T * 90)
for _ in range(34):
    a = int(SR * (.12 + 1.0 * rng.random())); n = int(SR * .05); x[a:a+n] += (lp(noise(n), 700 + 1700 * rng.random()) * np.exp(-np.arange(n) / SR * 70) * .55 * (1 - a / SR / 1.6))[:len(x) - a]
out('cine_boom', tail(x, 1.3, 3.6, .55))
# sonic: air torn open
T = t(.75); x = lp(noise(len(T)), 500 + 9500 * np.exp(-T * 9)) * (np.exp(-T * 6) + .5 * np.exp(-((T - .06) / .03) ** 2)) * 1.6 + sweep(70 + 260 * np.exp(-T * 18)) * np.exp(-T * 8); out('cine_sonic', tail(x, .8, 5, .4))
# vanish: a short breath inwards, a snap
T = t(.34); e = np.clip(T / .13, 0, 1) ** 3 * (T < .13) + np.exp(-(T - .13) * 26) * (T >= .13); n = noise(len(T)); x = (n - lp(n, 1500 + 3500 * np.clip(T / .13, 0, 1))) * e * .8 + sweep(1500 - 1150 * np.clip((T - .1) / .1, 0, 1)) * np.exp(-((T - .14) / .035) ** 2) * .55; out('cine_vanish', tail(x, .35, 11, .3))
# riser: a note that will not settle
T = t(1.5); k = T / 1.5; x = sum(sweep(f * (1 + .85 * k ** 2)) for f in (55, 82.6, 110.7, 165.3)) * .32 * k ** 1.4 + lp(noise(len(T)), 250 + 5200 * k ** 2) * k ** 2.4 * 1.3; x *= 1 + .35 * np.sin(2 * np.pi * np.cumsum(6 + 16 * k) / SR); x *= np.clip((1.5 - T) / .05, 0, 1); out('cine_riser', x)
# rumble: the ground, for a while
T = t(2.4); n = noise(len(T)); x = lp(lp(n, 130), 130) * 7 * (1 + .6 * np.sin(2 * np.pi * 5.3 * T + np.sin(T * 7))) + .7 * sweep(41 + 5 * np.sin(T * 9)); x *= np.clip(T / .12, 0, 1) * np.clip((2.4 - T) / 1.5, 0, 1)
for _ in range(60):
    a = int(SR * 2.1 * rng.random()); m = int(SR * .06); x[a:a+m] += (lp(noise(m), 500 + 1200 * rng.random()) * np.exp(-np.arange(m) / SR * 60) * 1.1)[:len(x) - a]
out('cine_rumble', x)
P = A + 'sounds.json'; j = json.load(open(P)); raw = open(P).read()
for n in ('cine_boom', 'cine_sonic', 'cine_vanish', 'cine_riser', 'cine_rumble'): j[n] = {'subtitle': 'subtitles.denji.' + n, 'sounds': [{'name': 'denji:' + n, 'attenuation_distance': 64}]}
json.dump(j, open(P, 'w'), indent=2 if '\n  ' in raw else None, ensure_ascii=False)
