"""Makes the sounds of Cursed Dice from nothing (numpy synthesis), as .ogg files in tools/sounds/.
Run once; build_packs.py copies them into the resource pack. A name ending in _1, _2 ... is one of several
variations the game picks between at random."""
import os
import subprocess
import wave

import numpy as np

SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
DST = os.path.join(HERE, "sounds")
rng = np.random.default_rng(20)


def t_(dur):
    return np.arange(int(SR * dur)) / SR


def env(n, a, d):
    """attack a seconds, exponential decay with time constant d"""
    t = np.arange(n) / SR
    e = np.exp(-np.maximum(t - a, 0) / d)
    if a > 0:
        e = np.where(t < a, t / a, e)
    return e


def lowpass(x, cutoff):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    X *= 1 / (1 + (f / cutoff) ** 4)
    return np.fft.irfft(X, len(x))


def bandpass(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    X *= (1 / (1 + (lo / np.maximum(f, 1)) ** 4)) * (1 / (1 + (f / hi) ** 4))
    return np.fft.irfft(X, len(x))


def reverb(x, size=1.2, mix=0.25):
    n = int(SR * size)
    ir = rng.normal(0, 1, n) * np.exp(-np.arange(n) / (SR * size / 5))
    ir = lowpass(ir, 6000)
    ir /= np.sqrt(np.sum(ir ** 2))
    L = len(x) + n
    y = np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(ir, L), L)
    out = np.zeros(L)
    out[:len(x)] += x * (1 - mix)
    out += y * mix
    return out


def click(freqs, dur=0.12, decay=0.02, noise=0.6, pitch=1.0):
    """a hard little object hitting wood or stone: a few damped modes and a burst of noise"""
    t = t_(dur)
    x = np.zeros_like(t)
    for i, f in enumerate(freqs):
        x += np.sin(2 * np.pi * f * pitch * t + rng.uniform(0, 6)) * np.exp(-t / (decay / (1 + i * 0.4))) / (1 + i * 0.5)
    nb = rng.normal(0, 1, len(t)) * np.exp(-t / 0.004) * noise
    x += bandpass(nb, 1500, 9000)
    return x


def bell(f, dur, decay=0.6, bright=1.0):
    t = t_(dur)
    partials = [(1, 1), (2.76, 0.5 * bright), (5.4, 0.25 * bright), (8.9, 0.12 * bright), (2.0, 0.3)]
    x = sum(a * np.sin(2 * np.pi * f * r * t) * np.exp(-t / (decay / (1 + r * 0.25))) for r, a in partials)
    return x * env(len(t), 0.002, 10)


def place(buf, x, at):
    i = int(at * SR)
    end = min(len(buf), i + len(x))
    buf[i:end] += x[:end - i]


def write(name, x, gain=0.9):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    # fade the tail so nothing clicks
    n = min(len(x) // 10, 2000)
    x[-n:] *= np.linspace(1, 0, n)
    os.makedirs(DST, exist_ok=True)
    wav = os.path.join(DST, name + ".wav")
    with wave.open(wav, "w") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "5",
                    os.path.join(DST, name + ".ogg")], check=True)
    os.remove(wav)


def rattle(n, span, pitch=1.0):
    buf = np.zeros(int(SR * (span + 0.2)))
    for i in range(n):
        at = (i / n) ** 1.3 * span + rng.uniform(0, 0.02)
        c = click([2400, 3900, 6100], dur=0.06, decay=0.008, noise=0.8, pitch=pitch * rng.uniform(0.85, 1.2))
        place(buf, c * rng.uniform(0.25, 0.7) * (1 - i / (n + 2)), at)
    return buf


def main():
    # throw: a whoosh and the die rattling in the hand
    for k in range(2):
        d = 0.6
        t = t_(d)
        wh = rng.normal(0, 1, len(t))
        sweep = np.sin(np.pi * np.clip(t / d, 0, 1)) ** 2
        wh = bandpass(wh, 500 + k * 200, 3500) * sweep * 0.6
        x = wh.copy()
        place(x, rattle(5, 0.18, pitch=1.1 + k * 0.1) * 0.8, 0.0)
        write(f"throw_{k + 1}", reverb(x, 0.6, 0.15))
    # clack: one bounce on the ground
    for k in range(4):
        p = [0.8, 0.92, 1.05, 1.18][k]
        x = click([1700, 2900, 4700, 7200], dur=0.25, decay=0.03, noise=0.7, pitch=p)
        x += click([420, 760], dur=0.25, decay=0.03, noise=0, pitch=p) * 0.5
        write(f"clack_{k + 1}", reverb(x, 0.4, 0.12))
    # land: a heavier knock and a short roll to a stop
    for k in range(2):
        x = np.zeros(int(SR * 0.9))
        place(x, click([900, 1600, 2700, 4100], dur=0.3, decay=0.04, noise=0.9, pitch=0.9 + k * 0.1), 0)
        place(x, click([300, 520], dur=0.3, decay=0.05, noise=0, pitch=1), 0)
        place(x, rattle(7, 0.35, pitch=1.3) * 0.5, 0.06)
        write(f"land_{k + 1}", reverb(x, 0.5, 0.15))
    # reveal: a shimmer rising to the number
    x = np.zeros(int(SR * 2.2))
    for i, f in enumerate([523.25, 659.25, 783.99, 1046.5, 1318.5]):
        place(x, bell(f, 1.6, 0.5, 0.8) * 0.5, i * 0.06)
    sh = rng.normal(0, 1, int(SR * 1.0))
    sh = bandpass(sh, 6000, 14000) * np.sin(np.pi * np.linspace(0, 1, len(sh))) ** 2 * 0.15
    place(x, sh, 0)
    write("reveal", reverb(x, 1.6, 0.35))
    # crit: a bright fanfare of bells (major), a choir-ish pad and sparkle
    x = np.zeros(int(SR * 4.0))
    for i, f in enumerate([392.0, 523.25, 659.25, 783.99]):
        place(x, bell(f, 3.0, 1.2, 1.0) * 0.6, i * 0.11)
    chord = [523.25, 659.25, 783.99, 1046.5]
    pad_t = t_(3.0)
    pad = sum(np.sin(2 * np.pi * f * pad_t + 0.3 * np.sin(2 * np.pi * 5 * pad_t)) for f in chord)
    pad *= np.minimum(pad_t / 0.4, 1) * np.exp(-np.maximum(pad_t - 1.2, 0) / 0.6) * 0.18
    place(x, pad, 0.45)
    for i in range(18):
        place(x, bell(rng.uniform(2000, 4200), 0.4, 0.12, 0.3) * 0.18, 0.4 + i * 0.08 + rng.uniform(0, 0.04))
    write("crit", reverb(x, 2.2, 0.35))
    # fail: a low drone, a tritone bell toll and a rumble
    x = np.zeros(int(SR * 4.0))
    dt = t_(3.6)
    drone = (np.sin(2 * np.pi * 55 * dt) + 0.6 * np.sin(2 * np.pi * 58.3 * dt) + 0.4 * np.sin(2 * np.pi * 77.8 * dt))
    drone *= np.minimum(dt / 0.2, 1) * np.exp(-dt / 1.6) * 0.7
    place(x, drone, 0)
    place(x, bell(146.8, 3.2, 1.4, 1.3) * 0.7, 0.05)
    place(x, bell(207.6, 3.0, 1.2, 1.3) * 0.5, 0.08)
    rum = lowpass(rng.normal(0, 1, int(SR * 2.5)), 180) * np.exp(-t_(2.5) / 0.8) * 2.5
    place(x, rum, 0)
    write("fail", reverb(x, 2.5, 0.4))
    # good: two quick rising notes
    x = np.zeros(int(SR * 1.6))
    place(x, bell(880, 1.2, 0.4, 0.7), 0)
    place(x, bell(1318.5, 1.2, 0.5, 0.7), 0.09)
    write("good", reverb(x, 1.0, 0.3))
    # bad: two falling, sour notes
    x = np.zeros(int(SR * 1.8))
    place(x, bell(311.1, 1.4, 0.6, 1.2), 0)
    place(x, bell(220.0, 1.4, 0.7, 1.2) + bell(233.1, 1.4, 0.7, 1.0) * 0.6, 0.14)
    write("bad", reverb(x, 1.2, 0.3))
    # shatter: the black die cracking to dust
    x = np.zeros(int(SR * 1.4))
    for i in range(14):
        place(x, click([3200, 5100, 7900], dur=0.1, decay=0.012, noise=1.0, pitch=rng.uniform(0.7, 1.5)) * rng.uniform(0.3, 1),
              i * 0.025 + rng.uniform(0, 0.02))
    dust = bandpass(rng.normal(0, 1, int(SR * 1.0)), 2000, 9000) * np.exp(-t_(1.0) / 0.3) * 0.3
    place(x, dust, 0.05)
    write("shatter", reverb(x, 0.9, 0.25))
    # back: a soft pop as the die returns to the hand
    x = bell(1567.98, 0.5, 0.12, 0.4) * 0.6
    x += click([1200, 2100], dur=0.5, decay=0.01, noise=0.2) * 0.4
    write("back", reverb(x, 0.5, 0.2))
    print("sounds in", DST, sorted(os.listdir(DST)))


if __name__ == "__main__":
    main()
