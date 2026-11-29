#!/usr/bin/env python3
"""The sounds of the Night Debt, synthesised (mono, so the game can place them in the world)."""
import os, subprocess, tempfile, wave
import numpy as np
from scipy import signal

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "common", "src", "main", "resources", "assets", "nightdebt", "sounds")
rng = np.random.default_rng(77)


def T(d): return np.arange(int(d * SR)) / SR


def lp(x, fc, o=2): b, a = signal.butter(o, fc / (SR / 2), "low"); return signal.lfilter(b, a, x)
def hp(x, fc, o=2): b, a = signal.butter(o, fc / (SR / 2), "high"); return signal.lfilter(b, a, x)
def bp(x, lo, hi, o=2): b, a = signal.butter(o, [lo / (SR / 2), hi / (SR / 2)], "band"); return signal.lfilter(b, a, x)


def verb(x, sec=1.5, wet=0.3, damp=3000):
    n = int(sec * SR)
    ir = rng.normal(0, 1, n) * np.exp(-np.arange(n) / SR * 5 / sec)
    ir = lp(ir, damp)
    y = signal.fftconvolve(x, ir)[: len(x) + n]
    y = y / (np.abs(y).max() + 1e-9) * np.abs(x).max()
    out = np.zeros(len(y))
    out[: len(x)] += x * (1 - wet)
    return out + y * wet


def norm(x, peak=0.85):
    x = x - np.mean(x)
    return x / (np.abs(x).max() + 1e-9) * peak


def fade(x, a=0.005, r=0.05):
    n = len(x); ai, ri = int(a * SR), int(r * SR)
    e = np.ones(n)
    if ai: e[:ai] = np.linspace(0, 1, ai)
    if ri: e[-ri:] = np.linspace(1, 0, ri)
    return x * e


def write(x, name):
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tf:
        w = wave.open(tf.name, "wb")
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
        w.close()
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tf.name, "-c:a", "libvorbis", "-q:a", "4", os.path.join(OUT, name + ".ogg")], check=True)
        os.unlink(tf.name)


# ------------------------------------------------------------------ the sounds
def creak(seed):
    """an old bed frame taking a weight: a stick-slip squeal through wood"""
    r = np.random.default_rng(seed)
    d = 0.9 + r.random() * 0.6
    t = T(d)
    f = 180 + 90 * np.sin(2 * np.pi * (0.6 + r.random()) * t) + 40 * r.random()
    # stick-slip: a pulse train whose rate wanders
    ph = np.cumsum(f) / SR
    pulses = (np.diff(np.floor(ph), prepend=0) > 0).astype(float)
    src = signal.lfilter([1], [1, -0.97], pulses * (0.6 + 0.4 * r.random(len(t))))
    body = sum(bp(src, fc * 0.9, fc * 1.1) * g for fc, g in ((420, 1), (950, 0.6), (1900, 0.35), (2800, 0.2)))
    env = np.sin(np.pi * np.clip(t / d, 0, 1)) ** 0.6
    return norm(verb(fade(body * env, 0.02, 0.1), 1.2, 0.25), 0.7)


def whisper(seed):
    """breath shaped into syllables nobody quite says"""
    r = np.random.default_rng(seed)
    d = 1.8
    t = T(d)
    noise = r.normal(0, 1, len(t))
    out = np.zeros(len(t))
    k = 0.05
    while k < d - 0.2:
        ln = 0.12 + r.random() * 0.18
        i0, i1 = int(k * SR), int((k + ln) * SR)
        seg = noise[i0:i1]
        f1, f2 = 400 + r.random() * 500, 1200 + r.random() * 1400
        s = bp(seg, f1 * 0.8, f1 * 1.2) + 0.7 * bp(seg, f2 * 0.85, f2 * 1.15) + 0.4 * hp(seg, 4000)
        s *= np.sin(np.pi * np.linspace(0, 1, len(s))) ** 1.5
        out[i0:i1] += s
        k += ln + 0.03 + r.random() * 0.1
    return norm(verb(out, 2.0, 0.45, 5000), 0.6)


def sl_step(seed):
    """a bare, too-long foot set down slowly on the ground: a soft knock and the click of joints"""
    r = np.random.default_rng(seed)
    t = T(0.5)
    thud = lp(r.normal(0, 1, len(t)), 220) * np.exp(-t * 18)
    clicks = np.zeros(len(t))
    for k in range(2 + r.integers(0, 3)):
        i = int((0.02 + r.random() * 0.15) * SR)
        c = hp(r.normal(0, 1, 300), 2500) * np.exp(-np.arange(300) / 40)
        clicks[i:i + 300] += c * (0.4 + r.random() * 0.4)
    return norm(fade(thud * 1.2 + clicks * 0.5, 0.002, 0.05), 0.7)


def sl_sting(seed):
    """the turn-round: a smear of strings and breath rising into a shriek, cut off"""
    r = np.random.default_rng(seed)
    d = 1.6
    t = T(d)
    out = np.zeros(len(t))
    for k in range(7):
        f0 = 300 * 2 ** (r.random() * 1.5)
        f = f0 * (1 + 0.8 * (t / d) ** 2)
        saw = signal.sawtooth(2 * np.pi * np.cumsum(f) / SR)
        out += bp(saw, f0 * 0.8, f0 * 6) * (0.5 + r.random() * 0.5)
    breath = hp(r.normal(0, 1, len(t)), 1500) * 0.5
    env = np.clip(t / 0.05, 0, 1) * np.where(t < d - 0.15, 1, np.clip((d - t) / 0.15, 0, 1)) * (0.5 + 0.5 * t / d)
    return norm(verb((out + breath) * env, 1.4, 0.35), 0.9)


def crack_hum():
    """what a piece of night sounds like: almost nothing - a low pressure, beating"""
    d = 4.0
    t = T(d)
    x = np.sin(2 * np.pi * 41 * t) + 0.8 * np.sin(2 * np.pi * 43.5 * t) + 0.3 * np.sin(2 * np.pi * 82.3 * t)
    x += 0.15 * lp(rng.normal(0, 1, len(t)), 150)
    x *= 0.6 + 0.4 * np.sin(2 * np.pi * 0.5 * t)
    return norm(fade(x, 0.4, 0.8), 0.7)


def crack_open():
    """a deep tearing, like fabric the size of a field"""
    d = 3.0
    t = T(d)
    tear = bp(rng.normal(0, 1, len(t)), 60, 900) * (1 + 3 * (rng.random(len(t)) > 0.995))
    boom = np.sin(2 * np.pi * (55 - 20 * t / d) * t) * np.exp(-t * 1.2)
    env = np.clip(t / 0.3, 0, 1) * np.exp(-t * 0.9)
    return norm(verb(tear * env * 0.6 + boom, 2.5, 0.4, 1500), 0.9)


def seal():
    """the lantern takes: a glass chime that rises, and a breath let out"""
    d = 3.0
    t = T(d)
    out = np.zeros(len(t))
    for k, f in enumerate([880, 1318.5, 1760, 2637]):
        i = int(k * 0.12 * SR)
        tt = t[: len(t) - i]
        out[i:] += np.sin(2 * np.pi * f * tt) * np.exp(-tt * 2.2) * (1 - k * 0.15)
    out += 0.25 * bp(rng.normal(0, 1, len(t)), 300, 2000) * np.exp(-((t - 1.2) / 0.5) ** 2)
    return norm(verb(out, 2.5, 0.4, 6000), 0.8)


def heartbeat():
    t = T(1.0)
    beat = lambda t0: np.sin(2 * np.pi * 52 * (t - t0)) * np.exp(-np.clip(t - t0, 0, None) * 16) * (t > t0)
    return norm(lp(beat(0.0) + 0.7 * beat(0.28), 200), 0.9)


def scrawl():
    """a finger dragging wet across plaster, four strokes"""
    d = 2.0
    t = T(d)
    out = np.zeros(len(t))
    for k, (a, b) in enumerate([(0.05, 0.45), (0.55, 0.85), (0.95, 1.35), (1.45, 1.9)]):
        i0, i1 = int(a * SR), int(b * SR)
        n = rng.normal(0, 1, i1 - i0)
        s = bp(n, 700 + 200 * k, 3500) * np.sin(np.pi * np.linspace(0, 1, i1 - i0)) ** 0.7
        s *= 0.7 + 0.3 * np.sin(np.linspace(0, 40, i1 - i0)) ** 2
        out[i0:i1] += s
    return norm(verb(out, 0.8, 0.2), 0.75)


def pillar_rise():
    """stone pushing up out of the world, a long way off"""
    d = 7.0
    t = T(d)
    grind = lp(rng.normal(0, 1, len(t)), 260) * (1 + 0.5 * np.sin(2 * np.pi * 7 * t))
    rumble = np.sin(2 * np.pi * (30 + 6 * t / d) * t)
    env = np.clip(t / 1.0, 0, 1) * np.clip((d - t) / 1.5, 0, 1)
    return norm(verb((grind * 0.8 + rumble) * env, 3.0, 0.5, 900), 0.9)


def toll():
    """the Vault's bell: low, the overtones of a bell that is too big"""
    d = 7.0
    t = T(d)
    f = 98
    x = (np.sin(2 * np.pi * f * t) * np.exp(-t * 0.6) + 0.6 * np.sin(2 * np.pi * f * 2.4 * t) * np.exp(-t * 1.1)
         + 0.4 * np.sin(2 * np.pi * f * 3.9 * t) * np.exp(-t * 1.8) + 0.25 * np.sin(2 * np.pi * f * 5.3 * t) * np.exp(-t * 2.6)
         + 0.4 * np.sin(2 * np.pi * f * 0.5 * t) * np.exp(-t * 0.4))
    x[:200] *= np.linspace(0, 1, 200)
    return norm(verb(x, 4.0, 0.45, 2000), 0.9)


def talk(i):
    """a murmured syllable for the typed lines"""
    n = int(SR * 0.065)
    t = np.arange(n) / SR
    f0 = [150, 165, 140][i]
    f = f0 * (1 + 0.06 * np.exp(-t * 60))
    ph = 2 * np.pi * np.cumsum(f) / SR
    vowel = [(700, 1200), (500, 1700), (400, 900)][i]
    out = np.zeros(n)
    for fc, bw, g in ((vowel[0], 90, 1.0), (vowel[1], 140, 0.5)):
        for k in range(1, 14):
            out += g * np.exp(-((k * f - fc) / bw) ** 2) * np.sin(k * ph)
    out += 0.15 * sum(np.sin(k * ph) / k ** 1.2 for k in range(1, 14))
    env = np.minimum(1, t / 0.006) * np.exp(-t * 38)
    return norm(out * env, 0.55)


def passout():
    """falling asleep where you stand: the world's sound sinking into a long low tone"""
    d = 4.0
    t = T(d)
    x = np.sin(2 * np.pi * (220 * np.exp(-t * 0.8) + 40) * t) * np.exp(-t * 0.5)
    x += 0.4 * lp(rng.normal(0, 1, len(t)), 2000 * np.exp(-1) + 100) * np.exp(-t * 1.5)
    return norm(fade(x, 0.05, 1.0), 0.7)


def echo(seed):
    """an Echo glitching: a voice cut into slices, played back wrong"""
    r = np.random.default_rng(seed)
    t = T(0.8)
    src = signal.sawtooth(2 * np.pi * (120 + 30 * np.sin(2 * np.pi * 3 * t)) * t) + 0.3 * r.normal(0, 1, len(t))
    src = bp(src, 300, 2500)
    out = np.zeros(len(t))
    sl = int(0.04 * SR)
    for k in range(0, len(t) - sl, sl):
        j = r.integers(0, len(t) - sl)
        out[k:k + sl] = src[j:j + sl] * (1 if r.random() > 0.2 else 0) * np.hanning(sl)
    return norm(verb(out, 0.6, 0.3), 0.7)


def count():
    """'one': a low, close, toneless syllable and a click like a counter turning"""
    d = 1.4
    t = T(d)
    n = rng.normal(0, 1, len(t))
    voice = (bp(n, 250, 450) + 0.6 * bp(n, 700, 900) + 0.3 * bp(n, 2300, 2600)) * np.exp(-((t - 0.35) / 0.18) ** 2)
    hum = np.sin(2 * np.pi * 70 * t) * np.exp(-((t - 0.35) / 0.25) ** 2) * 0.6
    click = np.zeros(len(t))
    i = int(0.75 * SR)
    click[i:i + 400] = hp(rng.normal(0, 1, 400), 1500) * np.exp(-np.arange(400) / 60)
    return norm(verb(voice + hum + click * 0.6, 1.2, 0.35, 2500), 0.85)


def knock(seed):
    """knuckles on a wooden wall, three times, from outside"""
    r = np.random.default_rng(seed)
    t = T(0.25)
    hit = lp(r.normal(0, 1, len(t)), 900) * np.exp(-t * 60) + np.sin(2 * np.pi * (180 + r.random() * 30) * t) * np.exp(-t * 40)
    return norm(verb(bp(hit, 80, 2500), 0.4, 0.15, 2500), 0.85)


if __name__ == "__main__":
    for i in range(2): write(knock(60 + i), f"knock{i + 1}")
    for i in range(3): write(creak(10 + i), f"creak{i + 1}")
    for i in range(2): write(whisper(20 + i), f"whisper{i + 1}")
    for i in range(3): write(sl_step(30 + i), f"sl_step{i + 1}")
    for i in range(2): write(sl_sting(40 + i), f"sl_sting{i + 1}")
    for i in range(3): write(talk(i), f"talk{i + 1}")
    for i in range(2): write(echo(50 + i), f"echo{i + 1}")
    write(crack_hum(), "crack_hum"); write(crack_open(), "crack_open"); write(seal(), "seal"); write(heartbeat(), "heartbeat")
    write(scrawl(), "scrawl"); write(pillar_rise(), "pillar_rise"); write(toll(), "toll"); write(passout(), "passout"); write(count(), "count")
    print("sounds written")
