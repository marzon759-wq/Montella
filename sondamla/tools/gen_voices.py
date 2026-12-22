#!/usr/bin/env python3
"""Turkish voices for tools/lines.json, made locally with Chatterbox Multilingual (MIT).
The reference voices are synthetic (Kokoro, Apache 2.0): no real person is cloned.
Every take is checked with Whisper; the closest of up to five is kept.
usage: gen_voices.py <model dir> <dir with kokoro onnx+bin> <raw wav out> <worker> <workers> [seed offset]
Lines whose takes all fail are left out and named; run again with another seed."""
import json, os, sys, difflib, re, torch, soundfile as sf
M, K, OUT, W, N = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]), int(sys.argv[5])
SEED = int(sys.argv[6]) if len(sys.argv) > 6 else 0
os.makedirs(OUT, exist_ok=True); torch.set_num_threads(max(1, 4 // N))
REF = {"inci": ("af_heart", 1.0), "deniz": ("bf_emma", .82), "halil": ("bm_george", .85), "anne": ("af_nicole", .9)}
TXT = "I walked along the shore for a long time that evening. The wind had gone quiet, and I could hear nothing but my own breath. I waited there until the light was gone."
refs = {}
from kokoro_onnx import Kokoro
k = Kokoro(f"{K}/kokoro-v1.0.int8.onnx", f"{K}/voices-v1.0.bin")
for n, (v, s) in REF.items():
    refs[n] = f"{OUT}/ref_{n}_{W}.wav"
    a, sr = k.create(TXT, voice=v, speed=s, lang="en-us"); sf.write(refs[n], a, sr)
del k
import perth
if perth.PerthImplicitWatermarker is None: perth.PerthImplicitWatermarker = perth.DummyWatermarker
from chatterbox.mtl_tts import ChatterboxMultilingualTTS
from faster_whisper import WhisperModel
tts = ChatterboxMultilingualTTS.from_local(M, "cpu")
asr = WhisperModel("small", device="cpu", compute_type="int8", cpu_threads=max(1, 4 // N))
norm = lambda t: re.sub(r"[^\wçğıöşü]", "", t.replace("I", "ı").replace("İ", "i").lower()).replace("19", "ondokuz")
L = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "lines.json")))
rep = {}
for who in REF:                       # one voice at a time: the reference is prepared once
    todo = [i for j, i in enumerate(L) if L[i][0] == who and j % N == W and not os.path.exists(f"{OUT}/{i}.wav")]
    if todo: tts.prepare_conditionals(refs[who], exaggeration=.5)
    for i in todo:
        best = (-1, None, "")
        for t in range(5):
            torch.manual_seed(100 * t + 7 + W + SEED)
            try: w = tts.generate(L[i][1], "tr", exaggeration=.5, cfg_weight=.4, temperature=.7).squeeze().numpy()
            except (IndexError, RuntimeError) as e: print(i, t, repr(e)[:90], flush=True); continue               # the model ran away on this take
            if w.ndim != 1 or len(w) < tts.sr * .4: print(i, t, 'too short', w.shape, flush=True); continue
            sf.write(f"{OUT}/tmp{W}.wav", w, tts.sr)
            h = " ".join(s.text for s in asr.transcribe(f"{OUT}/tmp{W}.wav", language="tr")[0])
            r = difflib.SequenceMatcher(None, norm(h), norm(L[i][1])).ratio()
            r -= max(0, len(w) / tts.sr - 1.5 - len(L[i][1]) * .085) * .1   # and not dragging on
            if r > best[0]: best = (r, w, h)
            if r > .93 or (t > 1 and best[0] > .8): break
        if best[1] is None: print(i, 'NO TAKE', flush=True); continue
        sf.write(f"{OUT}/{i}.wav", best[1], tts.sr); print(i, round(best[0], 2), round(len(best[1]) / tts.sr, 1), best[2], flush=True)
print("bitti")
