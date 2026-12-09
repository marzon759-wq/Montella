#!/usr/bin/env python3
"""Every sound of the Wendigo: its own (synthesised here from noise and oscillators) and the voices it steals.

The stolen voices are recorded with text-to-speech (Kokoro for English, Piper for Turkish), then made wrong: a little
too slow, a little too low, a second throat an octave under the first, and the trees around it.

usage: gen_sounds.py <tts dir with kokoro-v1.0.onnx, voices-v1.0.bin, tr_TR-dfki-medium.onnx>
Writes assets/wendigo/sounds/*.ogg, assets/wendigo/sounds.json and the line list in tools/lines.json."""
import json, os, subprocess, sys, wave
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../common/src/main/resources/assets/wendigo")
SND = os.path.join(A, "sounds")
TTS = sys.argv[1] if len(sys.argv) > 1 else "."
WORK = os.path.join(TTS, "work")
SR = 44100
rng = np.random.default_rng(7)

# key: (English, Turkish). Each is recorded in three stolen voices: a (a man), b (a woman), c (a child).
LINES = {
    "help": ("Help me!", "Yardım et bana!"),
    "over_here": ("Over here!", "Buradayım!"),
    "come_here": ("Come here... quickly.", "Buraya gel... çabuk."),
    "found": ("I found something. Come and look.", "Bir şey buldum. Gel de bak."),
    "where": ("Where are you?", "Neredesin?"),
    "hurt": ("I'm hurt... please.", "Yaralandım... lütfen."),
    "gone": ("It's okay. It's gone now.", "Tamam. Artık gitti."),
    "dont_leave": ("Don't leave me here.", "Beni burada bırakma."),
    "hear_me": ("Can you hear me?", "Beni duyuyor musun?"),
    "cold": ("I'm so cold.", "Çok üşüyorum."),
    "follow": ("Follow my voice.", "Sesimi takip et."),
    "hello": ("Hello? Is someone there?", "Merhaba? Orada kimse var mı?"),
    "let_in": ("Let me in.", "Beni içeri al."),
    "its_me": ("It's me. Open up.", "Benim. Aç kapıyı."),
    "laugh": ("Ha ha ha. Ha ha.", "Ha ha ha. Ha ha."),
}
# its own voice, when it stops pretending
OWN = {
    "hungry": ("So... hungry.", "Çok... açım."),
    "see_you": ("I see you.", "Seni görüyorum."),
    "run": ("Run.", "Kaç."),
}
EN_VOICES = {"a": ("am_michael", 0.92), "b": ("af_bella", 0.95), "c": ("af_sky", 1.0)}
# Turkish has one voice; the others are it pitched (rate factor, a woman's and a child's register)
TR_PITCH = {"a": 1.0, "b": 1.32, "c": 1.55}


def ff(args):
    r = subprocess.run(["ffmpeg", "-y", "-loglevel", "error"] + args, capture_output=True, text=True)
    if r.returncode:
        raise RuntimeError(r.stderr)


def save(name, x, sr=SR):
    """float mono -> ogg"""
    x = np.asarray(x, float)
    peak = np.max(np.abs(x)) or 1
    x = x / peak * 0.92
    tmp = os.path.join(WORK, name.replace("/", "_") + ".wav")
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(sr)
        w.writeframes((x * 32767).astype(np.int16).tobytes())
    out = os.path.join(SND, name + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    ff(["-i", tmp, "-c:a", "libvorbis", "-q:a", "3", "-ac", "1", out])


# ============================================================================ synthesis helpers
def tt(d):
    return np.arange(int(d * SR)) / SR


def env(n, a, r, sus=1.0):
    e = np.ones(n) * sus
    ai, ri = max(1, int(a * SR)), max(1, int(r * SR))
    e[:ai] = np.linspace(0, sus, ai)
    e[-ri:] *= np.linspace(1, 0, ri)
    return e


def lp(x, cut):
    """one-pole low pass, cut in Hz (a sweep is fine: cut can be an array)"""
    if np.ndim(cut) == 0:
        from scipy.signal import lfilter
        a = 1 - np.exp(-2 * np.pi * float(cut) / SR)
        return lfilter([a], [1, -(1 - a)], x)
    cut = np.broadcast_to(np.asarray(cut, float), x.shape)
    a = 1 - np.exp(-2 * np.pi * cut / SR)
    y = np.zeros_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc += a[i] * (x[i] - acc)
        y[i] = acc
    return y


def bp(x, lo, hi):
    return lp(x, hi) - lp(x, lo)


def noise(n):
    return rng.normal(0, 1, n)


def saw(f, t):
    ph = np.cumsum(np.broadcast_to(f, t.shape)) / SR
    return 2 * (ph % 1) - 1


def sine(f, t):
    ph = np.cumsum(np.broadcast_to(f, t.shape)) / SR
    return np.sin(2 * np.pi * ph)


def dist(x, k):
    return np.tanh(x * k) / np.tanh(k)


def reverb(x, wet=0.35, size=1.0):
    """a cheap forest: a few smeared echoes"""
    y = x.copy()
    for d, g in ((0.031, 0.5), (0.047, 0.42), (0.071, 0.36), (0.113, 0.28), (0.171, 0.2), (0.263, 0.13)):
        k = int(d * size * SR)
        s = np.zeros_like(x)
        s[k:] = x[:-k] * g
        y += lp(s, 3000) * wet
    return y


# ============================================================================ its own sounds
def growl(d=2.2, f0=48, rough=1.0):
    t = tt(d)
    f = f0 * (1 + 0.08 * np.sin(2 * np.pi * 0.7 * t) + 0.03 * noise(len(t)).cumsum() / np.sqrt(len(t)))
    am = 0.6 + 0.4 * np.abs(np.sin(2 * np.pi * (9 + 3 * np.sin(t * 2)) * t))     # a rattle in the throat
    x = (saw(f, t) * 0.7 + saw(f * 1.51, t) * 0.25) * am
    x = lp(x, 700) + bp(noise(len(t)), 150, 1200) * 0.35 * rough * am
    x = dist(x * 2, 2.2)
    return reverb(x * env(len(t), 0.25, 0.6), 0.25)


def breath(d=2.8):
    t = tt(d)
    inhale = bell_env(t, 0.0, 0.9, 1.2) * bp(noise(len(t)), 600, 3200) * 0.8
    exhale = bell_env(t, 1.4, 1.7, 2.7) * (bp(noise(len(t)), 200, 1600) + 0.5 * lp(saw(70 + 10 * t, t), 400) * 0.5)
    return reverb(dist((inhale + exhale) * 1.5, 1.5), 0.2)


def bell_env(t, a, b, c):
    up = np.clip((t - a) / max(1e-6, b - a), 0, 1)
    down = np.clip((c - t) / max(1e-6, c - b), 0, 1)
    return np.where(t < b, up, down) ** 1.5


def clicks(d=1.3, rate=14, jitter=0.3):
    """bone on bone: the teeth chattering"""
    n = int(d * SR)
    x = np.zeros(n)
    tpos = 0.02
    while tpos < d - 0.05:
        i = int(tpos * SR)
        k = int(0.012 * SR)
        c = noise(k) * np.exp(-np.linspace(0, 9, k))
        c = bp(c, 900, 5000) + np.sin(2 * np.pi * rng.uniform(1800, 2600) * np.arange(k) / SR) * np.exp(-np.linspace(0, 12, k)) * 0.8
        x[i:i + k] += c * rng.uniform(0.5, 1.0)
        tpos += 1 / rate * rng.uniform(1 - jitter, 1 + jitter)
    return reverb(x, 0.3)


def crack(d=0.45):
    """a joint, or a neck, going too far"""
    n = int(d * SR)
    x = np.zeros(n)
    for k in range(rng.integers(4, 8)):
        i = int(rng.uniform(0, 0.12) * SR)
        m = int(0.02 * SR)
        x[i:i + m] += bp(noise(m), 400, 6000) * np.exp(-np.linspace(0, 7, m)) * rng.uniform(0.4, 1)
    x[:int(0.05 * SR)] += lp(noise(int(0.05 * SR)), 300) * 0.8
    return reverb(dist(x * 2, 3), 0.25, 0.6)


def scream(d=2.6, f0=520, top=1450, wide=1.0):
    """the shriek: several throats, none of them human, sliding up and tearing"""
    t = tt(d)
    shape = np.clip(t / 0.25, 0, 1) * np.clip((d - t) / 0.9, 0, 1)
    sweep = f0 + (top - f0) * (1 - np.exp(-t * 3.0))
    x = 0
    for k, det in enumerate((1.0, 1.013, 0.987, 1.5, 0.502)):
        vib = 1 + 0.025 * np.sin(2 * np.pi * (6 + k) * t + k) + 0.01 * np.sin(2 * np.pi * 31 * t)
        x = x + saw(sweep * det * vib, t) * (0.5 if det in (1.5, 0.502) else 1.0)
    x = bp(x, 300, 5200) + bp(noise(len(t)), 1500, 7000) * 0.7 * wide
    x = dist(x * 1.8, 3)
    return reverb(x * shape, 0.45, 1.6)


def footstep(i):
    """a long foot coming down in snow: a soft thud and the crunch of the crust"""
    d = 0.32
    t = tt(d)
    crunch = np.zeros(len(t))
    for k in range(18):
        p = int(rng.uniform(0.005, 0.12) * SR)
        m = int(0.008 * SR)
        crunch[p:p + m] += noise(m) * rng.uniform(0.2, 1)
    crunch = bp(crunch, 700 + i * 120, 4500)
    thud = lp(noise(len(t)), 160) * np.exp(-t * 28) * 3.0
    return (crunch * np.exp(-t * 12) + thud) * env(len(t), 0.003, 0.08)


def wind(d=14.0):
    """the cold: a low moan through bare trees that swells and dies away, made to loop"""
    t = tt(d)
    base = noise(len(t))
    swell = 0.55 + 0.45 * np.sin(2 * np.pi * t / d) ** 2
    cut = 300 + 500 * (0.5 + 0.5 * np.sin(2 * np.pi * t / d * 2 + 1))
    x = lp(base, cut) * 2.5 + bp(base, 600, 900) * 0.4 * swell
    whistle = sine(380 + 60 * np.sin(2 * np.pi * t / d * 3), t) * 0.05 * swell
    x = (x + whistle) * swell
    fade = int(0.5 * SR)
    x[:fade] *= np.linspace(0, 1, fade)
    x[-fade:] *= np.linspace(1, 0, fade)
    return x


def heartbeat():
    t = tt(1.0)
    beat = lambda at: lp(np.sin(2 * np.pi * 52 * (t - at)) * np.exp(-np.clip(t - at, 0, None) * 18) * (t >= at), 200)
    return beat(0.02) + 0.7 * beat(0.27)


def stinger(d=2.0):
    """a hit for the moment you turn round and it is there"""
    t = tt(d)
    x = 0
    for f in (55, 58.3, 110, 233, 247, 466):
        x = x + saw(f * (1 - 0.06 * t), t)
    x = lp(x, 2200 * np.exp(-t * 1.2) + 200) + bp(noise(len(t)), 2000, 8000) * np.exp(-t * 6) * 2
    return reverb(dist(x * np.exp(-t * 1.4), 2), 0.5, 1.8)


def whisper(d=2.4):
    """breath shaped into almost-words"""
    t = tt(d)
    n = noise(len(t))
    x = 0
    for k in range(5):
        fc = rng.uniform(900, 3200)
        mod = 0.5 + 0.5 * np.sin(2 * np.pi * rng.uniform(2, 6) * t + rng.uniform(0, 6))
        x = x + bp(n, fc * 0.85, fc * 1.15) * mod
    syl = np.clip(np.sin(2 * np.pi * 3.1 * t) + 0.3, 0, 1)
    return reverb(x * syl * env(len(t), 0.2, 0.5), 0.5, 1.4)


def sniff():
    t = tt(0.9)
    x = 0
    for a in (0.0, 0.18, 0.36):
        x = x + bp(noise(len(t)), 1200, 5000) * bell_env(t, a, a + 0.05, a + 0.14)
    return reverb(x, 0.2)


def hurt():
    t = tt(0.7)
    return reverb(dist((saw(380 - 200 * t, t) + saw(560 - 260 * t, t) * 0.6) * env(len(t), 0.01, 0.4) + bp(noise(len(t)), 800, 4000) * np.exp(-t * 5), 2.5), 0.3)


def death():
    a = scream(1.4, 700, 900, 0.6) * 0.8
    g = growl(2.4, 38, 1.4)
    out = np.zeros(int(3.4 * SR))
    out[:len(a)] += a
    out[int(0.9 * SR):int(0.9 * SR) + len(g)] += g * np.linspace(1, 0.2, len(g))
    return out


# ============================================================================ the stolen voices
def kokoro():
    from kokoro_onnx import Kokoro
    return Kokoro(os.path.join(TTS, "kokoro-v1.0.onnx"), os.path.join(TTS, "voices-v1.0.bin"))


def piper_tr():
    from piper import PiperVoice
    return PiperVoice.load(os.path.join(TTS, "tr_TR-dfki-medium.onnx"))


def raw_en(k, text, voice, speed, out):
    import soundfile as sf
    s, sr = k.create(text, voice=voice, speed=speed, lang="en-us")
    sf.write(out, s, sr)


def raw_tr(v, text, out):
    with wave.open(out, "wb") as w:
        v.synthesize_wav(text, w)


# the treatment: wrong, but only just. A slightly slow pitch, a second throat an octave down, the trees around it
MIMIC = ("[0:a]aformat=channel_layouts=mono,aresample=44100,asplit=2[a][b];"
         "[a]asetrate=44100*0.97,aresample=44100,lowpass=f=6000,highpass=f=110[m];"
         "[b]asetrate=44100*0.5,aresample=44100,atempo=2.0,lowpass=f=900,volume=0.22[o];"
         "[m][o]amix=inputs=2:duration=longest:normalize=0,apad=pad_dur=0.5,"
         "aecho=0.8:0.55:70|160|290:0.28|0.18|0.1,loudnorm=I=-17:TP=-1.5[x]")
OWNCHAIN = ("[0:a]aformat=channel_layouts=mono,aresample=44100,asplit=3[a][b][c];"
            "[a]asetrate=44100*0.62,aresample=44100,atempo=1.25[m];"
            "[b]asetrate=44100*0.45,aresample=44100,atempo=1.7,volume=0.8[o];"
            "[c]asetrate=44100*0.78,aresample=44100,atempo=1.0,volume=0.25,areverse,aecho=0.8:0.6:40:0.5,areverse[r];"
            "[m][o][r]amix=inputs=3:duration=longest:normalize=0,lowpass=f=3500,apad=pad_dur=0.7,"
            "aecho=0.8:0.6:90|210:0.35|0.2,acrusher=bits=10:mix=0.25,loudnorm=I=-17:TP=-1.5[x]")


def treat(src, out_name, chain, pre=""):
    out = os.path.join(SND, out_name + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    flt = chain if not pre else chain.replace("[0:a]aformat=channel_layouts=mono,aresample=44100,", f"[0:a]aformat=channel_layouts=mono,{pre},aresample=44100,")
    ff(["-i", src, "-filter_complex", flt, "-map", "[x]", "-c:a", "libvorbis", "-q:a", "3", "-ac", "1", "-ar", "44100", out])


def voices():
    k, trv = kokoro(), piper_tr()
    made = []
    for key, (en, tr) in LINES.items():
        for v, (kv, sp) in EN_VOICES.items():
            w = os.path.join(WORK, f"en_{key}_{v}.wav")
            raw_en(k, en, kv, sp, w)
            treat(w, f"voice/en/{key}_{v}", MIMIC)
            made.append(f"voice.en.{key}.{v}")
        w = os.path.join(WORK, f"tr_{key}.wav")
        raw_tr(trv, tr, w)
        for v, pitch in TR_PITCH.items():
            pre = "" if pitch == 1.0 else f"asetrate=22050*{pitch},aresample=22050,atempo={1 / pitch:.4f}"
            treat(w, f"voice/tr/{key}_{v}", MIMIC, pre)
            made.append(f"voice.tr.{key}.{v}")
    for key, (en, tr) in OWN.items():
        w = os.path.join(WORK, f"own_en_{key}.wav")
        raw_en(k, en, "am_onyx", 0.8, w)
        treat(w, f"own/en/{key}", OWNCHAIN)
        w = os.path.join(WORK, f"own_tr_{key}.wav")
        raw_tr(trv, tr, w)
        treat(w, f"own/tr/{key}", OWNCHAIN)
    return made


# ============================================================================ sounds.json
def main():
    os.makedirs(WORK, exist_ok=True)
    os.makedirs(SND, exist_ok=True)
    fx = {
        "growl": [lambda: growl(2.2, 48), lambda: growl(1.8, 56, 1.3), lambda: growl(2.6, 42, 0.8)],
        "breath": [breath, lambda: breath(3.2)],
        "clack": [clicks, lambda: clicks(0.9, 18)],
        "crack": [crack, crack, crack],
        "scream": [scream, lambda: scream(2.2, 600, 1700)],
        "roar": [lambda: scream(1.3, 260, 520, 0.5), lambda: scream(1.2, 300, 600, 0.6)],
        "step": [lambda i=i: footstep(i) for i in range(4)],
        "wind": [wind],
        "heartbeat": [heartbeat],
        "stinger": [stinger],
        "whisper": [whisper, whisper, whisper],
        "sniff": [sniff, sniff],
        "hurt": [hurt, hurt],
        "death": [death],
    }
    events = {}
    # how far each kind carries (blocks): voices and the scream are meant to be heard across a forest
    reach = {"scream": 96, "roar": 48, "growl": 24, "breath": 12, "clack": 20, "crack": 20, "step": 20, "wind": 16,
             "heartbeat": 8, "stinger": 16, "whisper": 14, "sniff": 16, "hurt": 24, "death": 48}
    for name, makers in fx.items():
        files = []
        for i, mk in enumerate(makers):
            save(f"fx/{name}{i}", mk())
            files.append(f"wendigo:fx/{name}{i}")
        ev = {"sounds": [{"name": f, "attenuation_distance": reach[name]} for f in files], "subtitle": f"subtitles.wendigo.{name}"}
        if name in ("wind", "heartbeat", "stinger"):
            ev["sounds"] = [{"name": f, "stream": name == "wind"} for f in files]
        events[name] = ev
    made = voices()
    for e in made:
        _, lang, key, v = e.split(".")
        events[e] = {"sounds": [{"name": f"wendigo:voice/{lang}/{key}_{v}", "attenuation_distance": 80}], "subtitle": "subtitles.wendigo.voice"}
    for key in OWN:
        for lang in ("en", "tr"):
            events[f"own.{lang}.{key}"] = {"sounds": [{"name": f"wendigo:own/{lang}/{key}", "attenuation_distance": 48}], "subtitle": "subtitles.wendigo.own"}
    with open(os.path.join(A, "sounds.json"), "w") as f:
        json.dump(events, f, indent=1)
    with open(os.path.join(HERE, "lines.json"), "w") as f:
        json.dump({"lines": list(LINES), "voices": list(EN_VOICES), "own": list(OWN), "fx": list(fx)}, f)
    print(len(events), "sound events")


if __name__ == "__main__":
    main()
