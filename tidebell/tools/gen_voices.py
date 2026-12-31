"""Voices every line with Piper (free, offline). Usage: gen_voices.py <folder with the .onnx voices>"""
import sys, os, json, subprocess, wave
from concurrent.futures import ThreadPoolExecutor
from piper import PiperVoice, SynthesisConfig
from story_lines import LINES
V = sys.argv[1]
HERE = os.path.dirname(os.path.abspath(__file__))
RES = HERE + "/../src/main/resources/assets/tidebell"
os.makedirs(RES + "/sounds/voice", exist_ok=True); os.makedirs(HERE + "/raw", exist_ok=True)
# speaker: model, pace, pitch, extra filter
CAST = {
 "cakir":    ("dfki", 0.98, 1.00, "bass=g=2:f=150,acompressor"),
 "nil":      ("dfki", 0.94, 1.34, "highpass=f=190,treble=g=3"),
 "lodos":    ("dfki", 0.90, 0.86, "bass=g=5:f=170,vibrato=f=5.5:d=0.18,acrusher=bits=10:mix=0.12"),
 "sarkac":   ("dfki", 1.16, 0.76, "bass=g=5:f=110,aecho=0.8:0.6:23|41:0.35|0.22"),
 "anlatici": ("dfki", 1.12, 0.93, "aecho=0.9:0.5:60:0.15"),
}
voices = {}
def one(k):
    who, tr, _ = LINES[k]; model, pace, pitch, fx = CAST[who]
    raw = f"{HERE}/raw/{k}.wav"
    with wave.open(raw, "wb") as w:
        voices[model].synthesize_wav(tr, w, syn_config=SynthesisConfig(length_scale=pace * pitch))
    out = f"{RES}/sounds/voice/{k}.ogg"
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", raw, "-af",
        f"asetrate=22050*{pitch},aresample=44100,{fx},silenceremove=start_periods=1:start_threshold=-45dB,loudnorm=I=-16:TP=-1.5",
        "-ar", "44100", "-ac", "1", "-c:a", "libvorbis", "-q:a", "4", out], check=True)
    d = float(subprocess.check_output(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", out]))
    return k, d
for m in {c[0] for c in CAST.values()}: voices[m] = PiperVoice.load(f"{V}/{m}.onnx")
with ThreadPoolExecutor(4) as ex: dur = dict(ex.map(one, LINES))
json.dump({k: {"who": LINES[k][0], "ticks": int(dur[k] * 20) + 9} for k in LINES}, open(RES + "/lines.json", "w"), indent=0)
print(len(dur), "lines,", round(sum(dur.values())), "s")
