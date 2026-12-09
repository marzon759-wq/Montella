"""Original melancholic/nostalgic piano loop, synthesized (royalty-free)."""
import numpy as np, subprocess, sys

SR = 44100
dur_total = float(sys.argv[1]) if len(sys.argv) > 1 else 400
rng = np.random.default_rng(7)


def note_freq(n):  # midi -> Hz
    return 440 * 2 ** ((n - 69) / 12)


def piano(n, length, vel=0.6):
    f = note_freq(n)
    t = np.arange(int(SR * length)) / SR
    y = np.zeros_like(t)
    for h, a in enumerate([1, .55, .3, .18, .1, .06, .035], 1):
        fh = f * h * (1 + 0.0004 * h * h)  # slight inharmonicity
        y += a * np.sin(2 * np.pi * fh * t + rng.uniform(0, 6.28)) * np.exp(-t * (1.2 + 0.9 * h) * (f / 440) ** 0.3)
    att = np.minimum(1, t / 0.006)
    rel = np.minimum(1, (length - t) / 0.25)
    return vel * y * att * np.clip(rel, 0, 1)


# A minor, wistful: Am - F - C - G / Am - F - Dm - E
prog = [
    (57, [57, 60, 64], [69, 72, 76]),
    (53, [53, 57, 60], [69, 72, 77]),
    (48, [55, 60, 64], [67, 72, 76]),
    (55, [55, 59, 62], [67, 71, 74]),
    (57, [57, 60, 64], [69, 72, 76]),
    (53, [53, 57, 60], [65, 69, 72]),
    (50, [53, 57, 62], [65, 69, 74]),
    (52, [56, 59, 64], [68, 71, 76]),
]
melody = [  # (bar, beat offset in 8ths, midi, len in 8ths)
    [(0, 76, 3), (3, 74, 1), (4, 72, 4)],
    [(0, 72, 2), (2, 74, 2), (4, 76, 2), (6, 77, 2)],
    [(0, 79, 4), (4, 76, 4)],
    [(0, 74, 6), (6, 71, 2)],
    [(0, 76, 3), (3, 74, 1), (4, 72, 2), (6, 71, 2)],
    [(0, 69, 4), (4, 72, 4)],
    [(0, 74, 3), (3, 72, 1), (4, 71, 2), (6, 72, 2)],
    [(0, 71, 8)],
]
bpm = 72
e8 = 60 / bpm / 2
bar = e8 * 8
loop_len = bar * len(prog)
loop = np.zeros(int(SR * (loop_len + 4)))


def add(sig, start):
    i = int(start * SR)
    loop[i:i + len(sig)] += sig[: len(loop) - i]


for b, (bass, mid, hi) in enumerate(prog):
    t0 = b * bar
    add(piano(bass - 12, bar * 1.3, .55), t0)
    arp = [mid[0], mid[1], mid[2], hi[0], mid[2], mid[1], hi[1], mid[2]]
    for k, n in enumerate(arp):
        add(piano(n, e8 * 3, .22 + .05 * (k == 0)), t0 + k * e8 + rng.uniform(0, .01))
    for off, n, ln in melody[b]:
        add(piano(n, e8 * ln + .6, .34), t0 + off * e8)

# fold tail into start for a seamless loop
tail = loop[int(loop_len * SR):]
loop = loop[: int(loop_len * SR)].copy()
loop[: len(tail)] += tail

reps = int(np.ceil(dur_total / loop_len))
y = np.tile(loop, reps)[: int(dur_total * SR)]

# simple reverb: convolve with decaying noise IR
ir_len = int(SR * 2.2)
ir = rng.standard_normal(ir_len) * np.exp(-np.arange(ir_len) / SR * 3.2)
ir[0] = 0
from numpy.fft import rfft, irfft
nfft = 1 << int(np.ceil(np.log2(len(y) + ir_len)))
wet = irfft(rfft(y, nfft) * rfft(ir, nfft), nfft)[: len(y)]
y = y + 0.035 * wet
# warm low-pass (one-pole)
from scipy.signal import lfilter
y = lfilter([0.35], [1, -0.65], y)
y = y / np.max(np.abs(y)) * 0.8
fade = int(SR * 3)
y[:fade] *= np.linspace(0, 1, fade); y[-fade:] *= np.linspace(1, 0, fade)
st = np.stack([y, np.roll(y, int(SR * 0.012))], 1).astype(np.float32)
subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-",
                "-c:a", "pcm_s16le", "audio/music.wav"], input=st.tobytes(), check=True)
print("loop", round(loop_len, 1), "s; total", dur_total)
