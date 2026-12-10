"""Original synthesized heroic/action background loop (royalty-free, made from scratch)."""
import numpy as np, subprocess, sys

SR = 44100
TOTAL = float(sys.argv[1]) if len(sys.argv) > 1 else 700
BPM = 112
B8 = 60 / BPM / 2  # eighth note
rng = np.random.default_rng(10)


def f(n): return 440 * 2 ** ((n - 69) / 12)


def tone(n, L, kind="saw", vel=0.5, dec=3.0):
    t = np.arange(int(SR * L)) / SR
    fr = f(n)
    if kind == "saw":
        y = sum((1 / h) * np.sin(2 * np.pi * fr * h * t) * (0.9 ** h) for h in range(1, 12))
    elif kind == "pad":
        y = sum(np.sin(2 * np.pi * fr * (1 + d) * t) for d in (-0.004, 0, 0.005)) / 3
        y += 0.3 * np.sin(2 * np.pi * fr * 2 * t)
    else:  # pluck
        y = np.sin(2 * np.pi * fr * t) + 0.4 * np.sin(2 * np.pi * fr * 2 * t) + 0.15 * np.sin(2 * np.pi * fr * 3 * t)
    env = np.minimum(1, t / (0.004 if kind != "pad" else 0.4)) * np.exp(-t * dec)
    env *= np.clip((L - t) / 0.05, 0, 1)
    return vel * y * env


def kick(L=0.35):
    t = np.arange(int(SR * L)) / SR
    ph = 2 * np.pi * np.cumsum(50 + 90 * np.exp(-t * 30)) / SR
    return 0.9 * np.sin(ph) * np.exp(-t * 9)


def snare(L=0.25):
    t = np.arange(int(SR * L)) / SR
    return (0.5 * rng.normal(0, 1, len(t)) * np.exp(-t * 18) + 0.3 * np.sin(2 * np.pi * 190 * t) * np.exp(-t * 25))


def hat(L=0.06):
    t = np.arange(int(SR * L)) / SR
    n = rng.normal(0, 1, len(t)); n = np.diff(n, prepend=0)
    return 0.15 * n * np.exp(-t * 60)


# D minor: Dm - Bb - F - C  |  Dm - Bb - Gm - A
prog = [(50, [62, 65, 69]), (46, [62, 65, 70]), (41, [60, 65, 69]), (48, [60, 64, 67]),
        (50, [62, 65, 69]), (46, [62, 65, 70]), (43, [62, 67, 70]), (45, [61, 64, 69])]
bar = B8 * 8
loop_len = bar * len(prog)
L = int(SR * loop_len) + SR
mix = np.zeros(L)


def add(y, t):
    i = int(t * SR); mix[i:i + len(y)] += y[:max(0, L - i)]


for b, (root, ch) in enumerate(prog):
    t0 = b * bar
    for c in ch: add(tone(c - 12, bar, "pad", 0.10, 0.2), t0)
    for e in range(8):
        add(tone(root - 12 + (12 if e % 4 == 3 else 0), B8 * 0.9, "saw", 0.12, 6), t0 + e * B8)
    arp = [ch[0] + 12, ch[1] + 12, ch[2] + 12, ch[1] + 12]
    for e in range(8):
        add(tone(arp[e % 4], B8, "pluck", 0.08, 8), t0 + e * B8)
    for beat in range(4):
        add(kick(), t0 + beat * 2 * B8)
        if beat % 2 == 1: add(snare(), t0 + beat * 2 * B8)
    for e in range(8): add(hat(), t0 + e * B8 + (0.0 if e % 2 == 0 else 0.01))

loop = mix[:int(SR * loop_len)]
# simple lowpass to soften
from scipy.signal import lfilter, butter
bb, aa = butter(2, 5000 / (SR / 2))
loop = lfilter(bb, aa, loop)
loop /= np.abs(loop).max() * 1.1
n = int(SR * TOTAL)
out = np.tile(loop, n // len(loop) + 1)[:n]
fade = int(SR * 3)
out[:fade] *= np.linspace(0, 1, fade); out[-fade:] *= np.linspace(1, 0, fade)
st = np.stack([out, out], 1)
pcm = (st * 32767 * 0.9).astype(np.int16)
subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "s16le", "-ar", str(SR), "-ac", "2", "-i", "-", "audio/music.wav"], input=pcm.tobytes())
print("music", TOTAL)
