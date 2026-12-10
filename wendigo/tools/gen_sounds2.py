#!/usr/bin/env python3
"""The Wendigo's sounds, second take: built from real recordings instead of oscillators.

Sources (all CC0, from OpenGameArt; see CREDITS-SOUNDS.txt): bear and gorilla growls, troll roars and grunts, a deep
monster roar, human screams, ghost breath and moans, wet squish and slurp impacts, creature vocal packs.
Every sound is pitched down and slowed (a bigger throat), layered with a lower copy of itself, roughened and put in a
cold forest's reverb, so it reads as one living thing, not as a synthesizer.

    python3 gen_sounds2.py <dir with the CC0 downloads> <dir with the TTS models and work/ wavs>

Writes assets/wendigo/sounds/fx/*.ogg, re-treats voice/ and own/ from the raw TTS takes, and rewrites sounds.json.
"""
import json
import os
import subprocess
import sys

import numpy as np
from scipy.signal import butter, fftconvolve, resample_poly, sosfiltfilt

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../common/src/main/resources/assets/wendigo")
SND = os.path.join(A, "sounds")
SRC = sys.argv[1] if len(sys.argv) > 1 else "."
TTS = sys.argv[2] if len(sys.argv) > 2 else "."
WORK = os.path.join(TTS, "work")
SR = 44100
rng = np.random.default_rng(1913)

sys.path.insert(0, HERE)
import gen_sounds as old  # noqa: E402  the steps, the wind and the heartbeat stay as they were
old.WORK = WORK
old.TTS = TTS


# ---------------------------------------------------------------------------- plumbing
def load(p):
    r = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", os.path.join(SRC, p), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                       capture_output=True, check=True)
    return np.frombuffer(r.stdout, np.float32).astype(np.float64)


def ffx(x, af):
    """run x through an ffmpeg audio filter chain"""
    r = subprocess.run(["ffmpeg", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-af", af,
                        "-ar", str(SR), "-ac", "1", "-f", "f32le", "-"], input=x.astype(np.float32).tobytes(), capture_output=True, check=True)
    return np.frombuffer(r.stdout, np.float32).astype(np.float64)


def rb(x, pitch, tempo=1.0, formant="shifted"):
    x = fade(x, 0.004, 0.03)
    """rubberband: a natural pitch shift (formant 'shifted' = a bigger body, 'preserved' = the same mouth, lower)"""
    return ffx(x, f"rubberband=pitch={pitch}:tempo={tempo}:formant={formant}:pitchq=quality:transients=mixed")


def tape(x, f):
    """slower and lower together, like a tape run slow: f < 1"""
    up, down = int(round(1000 / f)), 1000
    return resample_poly(x, up, down)


def filt(x, kind, f, order=4):
    sos = butter(order, f, btype=kind, fs=SR, output="sos")
    return sosfiltfilt(sos, x)


lp = lambda x, f: filt(x, "lowpass", f)
hp = lambda x, f: filt(x, "highpass", f)
bp = lambda x, lo, hi: filt(x, "bandpass", [lo, hi])


def sat(x, d):
    m = np.max(np.abs(x)) + 1e-9
    return np.tanh(d * x / m) / np.tanh(d) * m


def norm(x, peak=0.9):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def fade(x, a=0.01, r=0.08):
    x = x.copy()
    na, nr = int(a * SR), int(r * SR)
    if na: x[:na] *= np.linspace(0, 1, na)
    if nr: x[-nr:] *= np.linspace(1, 0, nr)
    return x


def verb(x, t60=1.6, wet=0.3, pre=0.018, dark=3500):
    """a cold forest: no walls, trunks everywhere; a diffuse scatter, then a long tail that darkens as it dies"""
    n = int(t60 * SR * 1.2)
    t = np.arange(n) / SR
    env = np.exp(-6.9 * t / t60)
    bright = lp(rng.standard_normal(n), dark)
    dull = lp(rng.standard_normal(n), dark / 4)
    k = np.clip(t / (t60 * 0.5), 0, 1)                                 # highs die first, as they do outdoors
    ir = (bright * (1 - k) + dull * k * 1.6) * env
    for d in (0.011, 0.023, 0.037, 0.061):                              # the nearest trunks: soft smeared bursts
        i, m = int(d * SR), int(0.006 * SR)
        ir[i:i + m] += lp(rng.standard_normal(m), dark) * np.hanning(m) * 1.5
    ir[: int(pre * SR)] = 0
    ir /= np.sqrt(np.sum(ir ** 2))
    w = fftconvolve(x, ir)[: len(x) + n]
    dry = np.concatenate([x, np.zeros(len(w) - len(x))])
    out = dry * (1 - wet) + norm(w, np.max(np.abs(x))) * wet
    return trim_tail(out, -50)


def trim_tail(x, db=-60):
    thr = np.max(np.abs(x)) * 10 ** (db / 20)
    idx = np.where(np.abs(x) > thr)[0]
    return x[: idx[-1] + 1] if len(idx) else x


def mix(*parts):
    """parts: (signal, gain, offset seconds)"""
    n = max(int(o * SR) + len(s) for s, g, o in parts)
    out = np.zeros(n)
    for s, g, o in parts:
        i = int(o * SR)
        out[i:i + len(s)] += fade(s, 0.004, min(0.04, len(s) / SR / 4)) * g
    return out


def segments(x, thr_db=-34, min_len=0.22, gap=0.12, pad=0.03):
    """split a take into its separate events, by the silences between them"""
    hop = int(0.01 * SR)
    rms = np.sqrt(np.convolve(x ** 2, np.ones(hop) / hop, "same"))[::hop]
    on = rms > np.max(rms) * 10 ** (thr_db / 20)
    segs, i = [], 0
    while i < len(on):
        if on[i]:
            j = i
            while j < len(on) and (on[j] or np.any(on[j:j + int(gap * 100)])):
                j += 1
            if (j - i) / 100 >= min_len:
                a, b = max(0, (i - int(pad * 100)) * hop), min(len(x), (j + int(pad * 100)) * hop)
                segs.append(x[a:b])
            i = j
        i += 1
    return segs


def loudest(segs, k):
    return sorted(segs, key=lambda s: -np.sqrt(np.mean(s ** 2)) * min(len(s) / SR, 1.5))[:k]


def tremolo(x, f, depth):
    t = np.arange(len(x)) / SR
    return x * (1 - depth + depth * (0.5 + 0.5 * np.sin(2 * np.pi * f * t + rng.uniform(0, 6))))


def fit(x, n):
    return np.concatenate([x, np.zeros(max(0, n - len(x)))])[:n]


def save(name, x, lufs=-16):
    out = os.path.join(SND, name + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    x = fade(norm(x, 0.95), 0.004, 0.05)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-af", f"loudnorm=I={lufs}:TP=-1.0:LRA=11", "-ar", str(SR), "-c:a", "libvorbis", "-q:a", "4", out],
                   input=x.astype(np.float32).tobytes(), check=True)


# ---------------------------------------------------------------------------- the sources
def sources():
    S = {}
    S["troll_roars"] = loudest(segments(load("troll-roars.ogg")), 6)
    S["troll_idle"] = segments(load("troll-idle-noises.ogg"))
    S["troll_scrap"] = segments(load("scrapped-troll-sounds.ogg"))
    S["deep_roar"] = load("monster_roar.wav")
    sc = load("screams_0.ogg")
    S["screams"] = loudest(segments(sc, thr_db=-18, gap=0.05), 4)
    if len(S["screams"]) < 2:
        h = len(sc) // 4
        S["screams"] = [sc[k * h:(k + 1) * h] for k in range(4)]
    S["scream_f"] = load("female_scream_1.ogg")
    S["scream_hi"] = load("high_pitch_scream.mp3")
    S["bear"] = [load("x_bear/flac/bear_01.flac"), load("x_bear/flac/bear_02.flac")]
    S["gorilla_roar"] = load("x_gorilla/flac/gorilla_roar.flac")
    S["gorilla_snarl"] = [load(f"x_gorilla/flac/gorilla_snarl_0{i}.flac") for i in range(1, 5)]
    S["gorilla_grunt"] = load("x_gorilla/flac/gorilla_grunt.flac")
    S["ghostbreath"] = load("ghostbreath.flac")
    S["moans"] = [load(f"x_qubodup-GhostMoans/qubodup-GhostMoans/wav/qubodup-GhostMoan0{i}.wav") for i in range(1, 6)]
    S["wet"] = segments(load("im.mp3"), thr_db=-30, min_len=0.1)
    c1, c2 = "x_80-CC0-creature-SFX_0/", "x_80-CC0-creature-sfx-2/"
    S["breath"] = [load(c1 + "breath.ogg"), load(c2 + "breath_02.ogg"), load(c2 + "snore_02.ogg")]
    S["nose"] = load(c1 + "nose.ogg")
    S["eat"] = [load(c1 + f"eat_0{i}.ogg") for i in range(1, 5)]
    S["hurt"] = [load(c1 + f"hurt_0{i}.ogg") for i in range(1, 6)] + [load(c2 + f"die_0{i}.ogg") for i in range(1, 5)]
    S["monster"] = [load(f"x_monster_-_starninjas/monster.{i}.ogg") for i in range(1, 17)]
    S["clicky"] = [load(c2 + "attack_05.ogg"), load(c2 + "attack_01.ogg"), load(c1 + "misc_03.ogg")]
    for k, v in S.items():
        n = len(v) if isinstance(v, list) else 1
        print(f"  {k}: {n}")
    return S


# ---------------------------------------------------------------------------- the sounds
def scream(S, i):
    """its shriek: a human scream dragged down and doubled with a beast's throat under it"""
    base = [S["scream_hi"], S["screams"][0], np.concatenate([S["scream_f"], S["screams"][1] * 0.8])][i]
    base = hp(base, 150)
    p = [0.74, 0.68, 0.8][i]
    a = rb(base, p, 0.85)
    b = rb(base, p * 1.015, 0.85)                                   # a second throat a hair off: the chorus that is wrong
    low = lp(rb(base, p * 0.5, 0.85), 1800)
    roar = tape(S["troll_roars"][i], 0.82)
    n = max(len(a), len(b))
    x = mix((a, 1.0, 0), (b, 0.7, 0.013), (low, 0.55, 0), (fit(roar, n), 0.35, 0.05))
    x = sat(hp(x, 90), 2.4)
    return verb(x, 2.4, 0.33)


def roar(S, i):
    r = S["troll_roars"][[0, 2, 4][i]]
    a = tape(r, 0.76)
    b = lp(rb(r, 0.55, 0.76 ** -1 * 0.76), 1400)
    b = fit(tape(r, 0.55), len(a))
    sub = lp(fit(S["deep_roar"][int(0.4 * SR):], len(a)), 260)
    g = fit(tape(S["gorilla_roar"], 0.72), len(a))
    x = mix((a, 1.0, 0), (lp(b, 1500), 0.55, 0), (sub, 0.6, 0), (g, 0.3, 0.02))
    x = sat(x, 2.0)
    return verb(x, 1.9, 0.27)


def growl(S, i):
    src = [S["bear"][0], S["bear"][1], S["gorilla_snarl"][1], max(S["troll_idle"], key=len)][i]
    a = tape(src, [0.72, 0.7, 0.66, 0.78][i])
    low = lp(fit(rb(src, 0.5), len(a)), 600)
    x = mix((a, 1.0, 0), (low, 0.45, 0))
    x = tremolo(lp(x, 2600), rng.uniform(7, 11), 0.28)             # the rattle in its chest
    return verb(sat(x, 1.6), 0.9, 0.18)


def breath(S, i):
    if i == 0:
        x = tape(bp(S["ghostbreath"], 100, 2600), 0.85)
    elif i == 1:
        out_ = tape(S["breath"][0], 0.7)
        in_ = out_[::-1] * 0.7
        x = mix((in_, 1, 0), (out_, 1, len(in_) / SR + 0.25), (in_, 0.8, len(in_) / SR * 2 + 0.9), (out_, 0.9, len(in_) / SR * 3 + 1.1))
    else:
        x = mix((tape(S["breath"][2], 0.72), 1, 0), (tape(S["breath"][1], 0.7), 0.8, 0.9))
    rattle = fit(lp(tape(S["bear"][i % 2], 0.6), 900), len(x))
    x = mix((x, 1.0, 0), (rattle, 0.12, 0))
    return verb(x, 0.8, 0.2)


def sniff(S, i):
    parts, t = [], 0.0
    for k in range(3 + i % 2):
        s = tape(S["nose"], rng.uniform(0.78, 0.92))
        parts.append((s, rng.uniform(0.7, 1.0), t))
        t += len(s) / SR + rng.uniform(0.08, 0.2)
    exhale = tape(S["breath"][1], 0.65)
    parts.append((exhale, 0.6, t + 0.3))
    return verb(mix(*parts), 0.6, 0.15)


def whisper(S, i):
    """not words: a moan from far off, swelling up out of its own echo"""
    m = S["moans"][[0, 2, 4][i]]
    m = rb(hp(m, 250), 0.86, 0.9)
    swell = verb(m[::-1][: int(1.2 * SR)], 1.6, 0.8)[::-1]          # the echo arrives before the sound
    x = mix((swell, 0.6, 0), (m, 1.0, len(swell) / SR - 0.1))
    return verb(lp(x, 4000), 2.0, 0.35)


def hurt(S, i):
    src = S["hurt"][[1, 5, 7][i]]
    a = tape(src, 0.62)
    snarl = fit(tape(S["gorilla_snarl"][i], 0.75), len(a) + int(0.3 * SR))
    x = mix((a, 1.0, 0), (snarl, 0.45, 0.02), (lp(rb(src, 0.5), 900), 0.4, 0))
    return verb(sat(x, 2.2), 0.8, 0.2)


def death(S, i):
    r = tape(max(S["troll_roars"], key=len), 0.6)
    sc = rb(hp([S["scream_f"], S["scream_hi"]][i], 150), 0.55, 0.7)
    sc = sc * np.linspace(1, 0, len(sc)) ** 1.5
    moan = rb(S["moans"][1 + i], 0.7, 0.8)
    x = mix((r, 1.0, 0), (sc, 0.5, 0.25), (lp(moan, 2000), 0.4, len(r) / SR * 0.6))
    return verb(sat(x, 1.7), 2.6, 0.4)


def grains(S, n, lo=1400):
    """little hard ticks out of the wet impacts and the creature clicks: teeth, knuckles"""
    out = []
    for k in range(n):
        if k % 2 and S["clicky"]:
            g = S["clicky"][k % len(S["clicky"])][: int(0.05 * SR)]
        else:
            w = S["wet"][k % len(S["wet"])]
            on = int(np.argmax(np.abs(w) > np.max(np.abs(w)) * 0.3))
            g = w[on: on + int(rng.uniform(0.02, 0.045) * SR)]
        out.append(fade(hp(g, lo), 0.0005, 0.01))
    return out


def clack(S, i):
    """its jaw going, fast and uneven, like teeth chattering in the cold"""
    gs = grains(S, 18 + i * 4)
    parts, t = [], 0.0
    for k, g in enumerate(gs):
        parts.append((tape(g, rng.uniform(0.8, 1.05)), rng.uniform(0.5, 1.0), t))
        t += rng.uniform(0.045, 0.09) * (1.6 if k % 7 == 6 else 1)
    under = fit(lp(tape(S["breath"][0], 0.6), 700), int((t + 0.3) * SR))
    return verb(mix(*parts, (under, 0.25, 0)), 0.7, 0.22)


def crack(S, i):
    """a bone giving, or a branch under a weight"""
    w = S["wet"][[1, 3, 5][i] % len(S["wet"])]
    on = int(np.argmax(np.abs(w) > np.max(np.abs(w)) * 0.3))
    hit = w[on: on + int(0.25 * SR)]
    snap = sum((fit(g, int(0.08 * SR)) for g in grains(S, 3, 900)), np.zeros(int(0.08 * SR)))
    x = mix((tape(hit, 0.9), 0.8, 0), (snap, 1.0, 0.0), (snap[::-1] * 0.4, 1.0, 0.05))
    return verb(sat(x, 2.0), 0.9, 0.25)


def eat(S, i):
    """tearing and chewing: wet bites, a crunch, the breath between"""
    parts, t = [], 0.0
    for k in range(3):
        w = tape(S["wet"][(i * 3 + k) % len(S["wet"])], rng.uniform(0.75, 0.9))
        parts.append((w, 1.0, t))
        e = tape(S["eat"][(i + k) % 4], 0.68)
        parts.append((e, 0.7, t + 0.05))
        if k == 1:
            parts.append((crack(S, i % 3), 0.45, t + 0.15))
        t += len(w) / SR * rng.uniform(0.55, 0.8)
    grunt = fit(lp(tape(S["gorilla_grunt"], 0.7), 1200), int((t + 0.5) * SR))
    parts.append((grunt[int(rng.uniform(0, 1.0) * SR):], 0.25, 0))
    return verb(sat(mix(*parts), 1.5), 0.7, 0.18)


def tear(S, i):
    """flesh pulled off bone"""
    a = tape(max(S["wet"], key=len) if i == 0 else S["wet"][(i * 2) % len(S["wet"])], 0.7)
    b = tape(S["wet"][(i * 2 + 3) % len(S["wet"])], 0.8)
    x = mix((a, 1.0, 0), (b, 0.8, 0.12), (crack(S, (i + 1) % 3), 0.6, 0.2), (lp(rb(a, 0.5), 700), 0.4, 0))
    return verb(sat(x, 1.8), 0.8, 0.2)


def stinger(S, i):
    """the scare: a scream sucked backwards out of the dark, then the roar"""
    sc = scream(S, i)
    swell = verb(sc[::-1][: int(1.4 * SR)], 2.2, 0.7)[::-1]
    swell *= np.linspace(0.2, 1, len(swell)) ** 2
    hit = roar(S, i)
    x = mix((swell, 0.8, 0), (hit, 1.0, len(swell) / SR - 0.05), (sc[: int(0.9 * SR)], 0.5, len(swell) / SR))
    return fade(x[: int(4.6 * SR)], 0.01, 0.8)


# ---------------------------------------------------------------------------- the stolen voices
# A friend's words in its mouth: slower, lower, wavering, with a second throat an octave under the first and a wet
# double a hair behind. Still words you can follow; never quite a person.
MIMIC = ("[0:a]aformat=channel_layouts=mono,aresample=44100,highpass=f=90,asplit=3[a][b][c];"
         "[a]rubberband=pitch=0.88:tempo=0.9:formant=shifted:pitchq=quality,vibrato=f=4.5:d=0.12[m];"
         "[b]rubberband=pitch=0.45:tempo=0.9:formant=shifted,lowpass=f=900,volume=0.42[o];"
         "[c]rubberband=pitch=0.9:tempo=0.9:formant=preserved,adelay=38,volume=0.45,tremolo=f=9:d=0.4[d];"
         "[m][o][d]amix=inputs=3:duration=longest:normalize=0,acompressor=threshold=0.1:ratio=4,"
         "aeval=tanh(2.2*val(0))/tanh(2.2),lowpass=f=5200,apad=pad_dur=0.8,"
         "aecho=0.8:0.6:60|150|320|540:0.3|0.22|0.14|0.08,loudnorm=I=-17:TP=-1.5[x]")
OWNCHAIN = ("[0:a]aformat=channel_layouts=mono,aresample=44100,asplit=3[a][b][c];"
            "[a]rubberband=pitch=0.6:tempo=0.75:formant=shifted:pitchq=quality,vibrato=f=3:d=0.2[m];"
            "[b]rubberband=pitch=0.38:tempo=0.75:formant=shifted,volume=0.8[o];"
            "[c]rubberband=pitch=0.75:tempo=0.75,volume=0.3,areverse,aecho=0.8:0.6:40:0.5,areverse[r];"
            "[m][o][r]amix=inputs=3:duration=longest:normalize=0,aeval=tanh(3*val(0))/tanh(3),lowpass=f=3200,"
            "apad=pad_dur=0.9,aecho=0.8:0.6:90|210|400:0.35|0.2|0.12,loudnorm=I=-17:TP=-1.5[x]")


def treat(src, out_name, chain, pre=""):
    out = os.path.join(SND, out_name + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    flt = chain if not pre else chain.replace("[0:a]aformat=channel_layouts=mono,aresample=44100,",
                                              f"[0:a]aformat=channel_layouts=mono,{pre},aresample=44100,")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", src, "-filter_complex", flt, "-map", "[x]", "-c:a", "libvorbis",
                    "-q:a", "3", "-ac", "1", "-ar", "44100", out], check=True)


def voices():
    """The Turkish lines are spoken by Kokoro (Apache-2.0) too, through its Turkish phonemes, in the same three
    voices as the English; a little foreign, which suits something that only learned the words by listening."""
    import soundfile as sf
    k = old.kokoro()
    for key, (en, tr) in old.LINES.items():
        for v, (kv, sp) in old.EN_VOICES.items():
            treat(os.path.join(WORK, f"en_{key}_{v}.wav"), f"voice/en/{key}_{v}", MIMIC)
            w = os.path.join(WORK, f"ktr_{key}_{v}.wav")
            if not os.path.exists(w):
                smp, sr = k.create(tr, voice=kv, speed=sp * 0.95, lang="tr")
                sf.write(w, smp, sr)
            treat(w, f"voice/tr/{key}_{v}", MIMIC)
    for key, (en, tr) in old.OWN.items():
        treat(os.path.join(WORK, f"own_en_{key}.wav"), f"own/en/{key}", OWNCHAIN)
        w = os.path.join(WORK, f"kown_tr_{key}.wav")
        if not os.path.exists(w):
            smp, sr = k.create(tr, voice="am_onyx", speed=0.8, lang="tr")
            sf.write(w, smp, sr)
        treat(w, f"own/tr/{key}", OWNCHAIN)


# ---------------------------------------------------------------------------- all of it
FX = {
    "scream": (scream, 3, 96, -13), "roar": (roar, 3, 56, -14), "growl": (growl, 4, 24, -17), "breath": (breath, 3, 12, -20),
    "sniff": (sniff, 3, 16, -19), "whisper": (whisper, 3, 18, -21), "hurt": (hurt, 3, 24, -15), "death": (death, 2, 56, -14),
    "clack": (clack, 3, 20, -18), "crack": (crack, 3, 24, -16), "eat": (eat, 4, 20, -17), "tear": (tear, 3, 22, -16),
    "stinger": (stinger, 2, 16, -13),
}
KEEP = {"step": (old.footstep, 4, 20), "wind": (old.wind, 1, 16), "heartbeat": (old.heartbeat, 1, 8)}


def main():
    S = sources()
    events = {}
    for name, (fn, n, reach, lufs) in FX.items():
        files = []
        for i in range(n):
            save(f"fx/{name}{i}", fn(S, i), lufs)
            files.append(f"wendigo:fx/{name}{i}")
        ev = {"sounds": [{"name": f, "attenuation_distance": reach} for f in files], "subtitle": f"subtitles.wendigo.{name}"}
        if name == "stinger":
            ev["sounds"] = [{"name": f} for f in files]
        events[name] = ev
        print("made", name, n)
    for name, (fn, n, reach) in KEEP.items():
        files = []
        for i in range(n):
            old.save(f"fx/{name}{i}", fn(i) if name == "step" else fn())
            files.append(f"wendigo:fx/{name}{i}")
        ev = {"sounds": [{"name": f, "attenuation_distance": reach} for f in files], "subtitle": f"subtitles.wendigo.{name}"}
        if name in ("wind", "heartbeat"):
            ev["sounds"] = [{"name": f, "stream": name == "wind"} for f in files]
        events[name] = ev
    voices()
    for key in old.LINES:
        for lang in ("en", "tr"):
            for v in old.EN_VOICES:
                events[f"voice.{lang}.{key}.{v}"] = {"sounds": [{"name": f"wendigo:voice/{lang}/{key}_{v}", "attenuation_distance": 80}],
                                                    "subtitle": "subtitles.wendigo.voice"}
    for key in old.OWN:
        for lang in ("en", "tr"):
            events[f"own.{lang}.{key}"] = {"sounds": [{"name": f"wendigo:own/{lang}/{key}", "attenuation_distance": 48}],
                                           "subtitle": "subtitles.wendigo.own"}
    with open(os.path.join(A, "sounds.json"), "w") as f:
        json.dump(events, f, indent=1)
    print(len(events), "sound events")


if __name__ == "__main__":
    main()
