"""Cut the v4 voice parts into paragraphs and join them with short pauses -> v4/voice.wav + v4/paras.json."""
import json, subprocess, numpy as np
SR = 44100
PAUSE = 2.2


def load(p):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True).stdout
    return np.frombuffer(raw, np.float32)


keys = [l.split("\t")[0] for l in open("v4/script.tsv", encoding="utf-8")]
T = json.load(open("v4/timing.json"))
pieces = []  # (key, audio)
for n, (a, b) in zip(("c1", "c2", "c3"), ((0, 12), (12, 24), (24, 36))):
    au = load(f"v4/v{n[1]}.mp3"); st, en = T[n]["starts"], T[n]["ends"]
    for j in range(b - a):
        s0 = 0.0 if j == 0 else (en[j - 1] + st[j]) / 2
        s1 = len(au) / SR if j == b - a - 1 else (en[j] + st[j + 1]) / 2
        s0 = max(s0, st[j] - 0.12); s1 = min(s1, en[j] + 0.30)
        pieces.append((keys[a + j], au[int(s0 * SR):int(s1 * SR)].copy()))
        if a + j == 0:
            pieces.append(("rules", load("v4/rules.mp3").copy()))
out, meta, t = [], [], 0.0
fl = int(0.03 * SR)
for k, x in pieces:
    x[:fl] *= np.linspace(0, 1, fl); x[-fl:] *= np.linspace(1, 0, fl)
    if out:
        out.append(np.zeros(int(PAUSE * SR), np.float32)); t += PAUSE
    meta.append({"key": k, "start": round(t, 3), "end": round(t + len(x) / SR, 3)})
    out.append(x); t += len(x) / SR
v = np.concatenate(out)
subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "v4/voice.wav"], input=v.tobytes(), check=True)
json.dump(meta, open("v4/paras.json", "w"), indent=1)
print(len(meta), "paragraphs", round(t, 1), "s")
