#!/usr/bin/env python3
"""English voices for tools/lines.json, spoken by Kokoro (Apache 2.0), the same synthetic voices the Turkish ones start from.
usage: gen_voices_en.py <dir with kokoro onnx+bin> <raw wav out>"""
import json, os, sys, soundfile as sf
from kokoro_onnx import Kokoro
K, OUT = sys.argv[1:3]; os.makedirs(OUT, exist_ok=True); k = Kokoro(f"{K}/kokoro-v1.0.int8.onnx", f"{K}/voices-v1.0.bin")
WHO = {"inci": ("af_heart", .95, "en-us"), "deniz": ("bf_emma", .82, "en-gb"), "halil": ("bm_george", .86, "en-gb"), "anne": ("af_nicole", .85, "en-us")}
for i, (who, _, en) in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "lines.json"), encoding="utf8")).items():
    if os.path.exists(f"{OUT}/{i}.wav"): continue
    v, s, l = WHO[who]; a, sr = k.create(en.replace("İnci", "Injee"), voice=v, speed=s, lang=l); sf.write(f"{OUT}/{i}.wav", a, sr)
print("done")
