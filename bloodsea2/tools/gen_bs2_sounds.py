#!/usr/bin/env python3
"""The new sounds of Blood Sea II: the radio, the bone ground, the Tide Mother, the Drowned Crew, the Watcher's horn,
the lamps and the flares, being swallowed. Built from the same CC0 sources as the first game's creatures (the MIMIC
recordings), Kokoro TTS voices (Apache-2.0) for the voices in the static and the Drowned's calls, and synthesis.

usage: gen_bs2_sounds.py <tts dir with kokoro.onnx + voices.bin>
Adds to assets/bloodsea2/sounds and rewrites sounds.json (the first game's entries are kept, their subtitles renamed)."""
import json, os, sys
import numpy as np
import soundfile as sf
import gen_creature_sounds as g
from gen_creature_sounds import load, pitch, lp, hp, reverb, mix, fade, norm, brown, drive, trim, slosh, whisperise, SR

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../common/src/main/resources/assets/bloodsea2")
OUT = os.path.join(A, "sounds")
g.TTS = sys.argv[1] if len(sys.argv) > 1 else None
RNG = np.random.default_rng(23)
NEW = {}


def save(name, *variants):
    files = []
    for i, x in enumerate(variants):
        fn = f"{name}{i if len(variants) > 1 else ''}"
        sf.write(os.path.join(OUT, fn + ".ogg"), norm(np.asarray(x, float)).astype(np.float32), SR, format="OGG", subtype="VORBIS")
        files.append(f"bloodsea2:{fn}")
    NEW[name] = {"sounds": files, "subtitle": f"subtitles.bloodsea2.{name}"}
    print("sound", name, len(variants))


def radio(x):
    """a voice through a cheap speaker: narrow band, clipped, with static under it"""
    y = hp(lp(x, 3200), 380)
    y = drive(y * 2.5, 2.0)
    n = len(y)
    st = hp(RNG.standard_normal(n), 2000) * 0.06
    crackle = np.zeros(n)
    for _ in range(int(n / SR * 30)):
        i = RNG.integers(0, n - 50)
        crackle[i:i + 30] += RNG.uniform(-1, 1) * 0.5
    return y + st + crackle


def tone(f0, sec, harm=6, vib=0.0):
    t = np.arange(int(sec * SR)) / SR
    y = np.zeros_like(t)
    for k in range(1, harm + 1):
        y += np.sin(2 * np.pi * f0 * k * t * (1 + vib * np.sin(2 * np.pi * 4.5 * t))) / k ** 1.1
    return y


def gurgle(x):
    """a voice through water in the lungs: wobbling low-pass and bubbles"""
    n = len(x)
    t = np.arange(n) / SR
    y = lp(x, 1400) * (0.7 + 0.3 * np.sin(2 * np.pi * 11 * t))
    y = y + slosh(n / SR)[:n] * 0.25
    return y


def main():
    os.makedirs(OUT, exist_ok=True)
    clicks = [load(f"mm_click{i}") for i in range(3)]
    steps = [load(f"mm_step{i}") for i in range(3)]
    scr0, scr1 = load("mm_scream0"), load("mm_scream1")
    breath = [load("mm_breath0"), load("mm_breath1")]
    whispers = [load(f"mm_whisper{i}") for i in range(3)]
    static = load("fx_radio_static")
    click = load("fx_radio_click")
    fire, lighter = load("fx_fire"), load("fx_lighter")
    emerge, eat = load("mm_emerge"), load("mm_eat0")

    # ---- the radio: static with a woman's voice somewhere in it, and the click of it coming on
    voices = g.tts(["Hello? ... Is anyone there?", "...can anyone hear me... please...", "Hello?... Margaret, come in..."], "af_heart", 0.9) if g.TTS else [brown(2)] * 3
    save("radio_static", *[fade(mix((trim(static, 3.6), 0, 0.5), (radio(v), 0.5, 0.8)), 0.05, 0.4) for v in voices])
    save("radio_on", fade(mix((click, 0, 1.0), (trim(static, 0.6), 0.05, 0.5)), 0.002, 0.15))

    # ---- the bone ground: cracking underfoot
    def crack(seed):
        r = np.random.default_rng(seed)
        parts = []
        for k in range(r.integers(3, 6)):
            c = pitch(clicks[r.integers(0, 3)], r.uniform(0.7, 1.3))
            parts.append((trim(c, 0.12), r.uniform(0, 0.09), r.uniform(0.5, 1.0)))
        thump = lp(r.standard_normal(int(0.08 * SR)), 300) * np.exp(-np.arange(int(0.08 * SR)) / SR * 40)
        parts.append((thump, 0, 0.8))
        return fade(reverb(mix(*parts), 0.6, 0.15), 0.001, 0.05)
    save("bone_crack", *[crack(s) for s in (1, 2, 3, 4)])

    # ---- the Tide Mother
    save("hair_spread", *[fade(lp(mix((whisperise(pitch(w, 0.8)), 0, 0.9), (slosh(2.5), 0, 0.5)), 2500), 0.3, 0.6) for w in whispers[:2]])
    save("tide_rise", fade(reverb(mix((pitch(slosh(5), 0.45), 0, 1.0), (pitch(emerge, 0.5), 0.4, 0.9), (pitch(breath[0], 0.5), 2.2, 0.8), (brown(5), 0, 0.6)), 3.0, 0.35), 0.4, 1.2))
    save("tide_scream", *[fade(reverb(mix((pitch(s, 0.62), 0, 1.0), (pitch(s, 0.5), 0.05, 0.6), (pitch(slosh(2), 0.7), 0, 0.4)), 3.0, 0.4), 0.02, 0.8) for s in (scr0, scr1)])
    save("tide_breath", fade(reverb(mix((pitch(breath[1], 0.55), 0, 1.0), (pitch(breath[0], 0.6), 1.2, 0.8)), 2.0, 0.3), 0.1, 0.6))

    # ---- the Drowned Crew: calls in borrowed voices, through water
    calls = g.tts(["Over here! Quick!", "Help me... I found something!", "Come here... it's me."], "am_michael", 0.85) if g.TTS else [brown(1.5)] * 3
    calls += g.tts(["Over here!", "Help me!"], "af_bella", 0.85) if g.TTS else [brown(1.5)] * 2
    save("drowned_call", *[fade(reverb(gurgle(c), 2.2, 0.4, 2000), 0.02, 0.5) for c in calls])
    save("drowned_turn", fade(reverb(mix(*[(pitch(clicks[k % 3], 0.6 + 0.08 * k), k * 0.07, 1.0) for k in range(9)]), 0.8, 0.2), 0.001, 0.1))
    save("drowned_scream", *[fade(reverb(gurgle(mix((pitch(s, 0.82), 0, 1.0), (pitch(s, 0.7), 0.04, 0.5))), 2.0, 0.35), 0.01, 0.6) for s in (scr0, scr1)])
    save("drowned_step", *[fade(mix((pitch(st, 0.8), 0, 0.9), (trim(slosh(0.5), 0.4), 0, 0.5)), 0.001, 0.1) for st in steps])

    # ---- the Watcher's horn: something very big blowing a very long note across the sky
    t = np.arange(int(4.5 * SR)) / SR
    env = np.clip(t / 1.2, 0, 1) * np.clip((4.5 - t) / 1.0, 0, 1)
    horn = (tone(43.6, 4.5, 10, 0.004) * 0.8 + tone(65.4, 4.5, 8, 0.003) * 0.5 + tone(87.3, 4.5, 6) * 0.25) * env
    horn = drive(lp(horn, 900) * 1.4, 1.6)
    save("horn", fade(reverb(horn, 4.0, 0.45, 1500), 0.3, 1.0))

    # ---- the lamp catching, the flare
    save("lamp_light", fade(reverb(mix((lighter, 0, 0.8), (pitch(trim(fire, 2.5), 0.8), 0.3, 1.0), (lp(brown(2.5), 400), 0.3, 0.8)), 2.5, 0.35), 0.01, 0.8))
    hiss = hp(RNG.standard_normal(int(3.0 * SR)), 2500) * np.exp(-np.arange(int(3.0 * SR)) / SR * 0.3)
    save("flare", fade(mix((hiss, 0, 0.6), (pitch(trim(fire, 3.0), 1.3), 0, 0.9), (click, 0, 0.6)), 0.005, 0.6))

    # ---- being swallowed
    save("swallow", fade(reverb(mix((pitch(eat, 0.35), 0, 1.0), (pitch(slosh(4), 0.4), 0.2, 1.0), (lp(brown(4), 120), 0, 1.0)), 3.0, 0.4, 1200), 0.05, 1.2))

    # ---- a whisper at your ear
    save("whisper", *[fade(hp(pitch(w, 0.9), 700), 0.05, 0.3) for w in whispers])

    # the sounds.json: the first game's entries, kept, with their subtitle keys renamed; then the new ones
    p = os.path.join(A, "sounds.json")
    old = json.load(open(p))
    for k, v in old.items():
        if "subtitle" in v:
            v["subtitle"] = "subtitles.bloodsea2." + k
    old.update(NEW)
    json.dump(old, open(p, "w"), indent=1)


if __name__ == "__main__":
    main()
