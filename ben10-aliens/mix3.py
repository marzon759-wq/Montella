import json, subprocess, numpy as np
SR = 44100
tl = json.load(open("build3/timeline.json"))
END = tl["end"]
INTRO = 3.5


def load(p):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-f", "f32le", "-ac", "2", "-ar", str(SR), "-"], capture_output=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, 2)


N = int(END * SR)
voice = np.zeros((N, 2), np.float32)
for p, t, d in tl["audio"]:
    a = load(p)[: int(d * SR)].copy()
    fl = int(0.08 * SR); a[-fl:] *= np.linspace(1, 0, fl)[:, None]
    i = int(t * SR); voice[i:i + len(a)] += a[: N - i]
music = load("audio/music.wav")
music = np.tile(music, (int(np.ceil(N / len(music))), 1))[:N]

t = np.arange(N) / SR
quiet, loud = 10 ** (-24 / 20), 10 ** (-6 / 20)
voice_end = tl["audio"][-1][1] + tl["audio"][-1][2]
g = np.full(N, quiet)
g = np.where(t < INTRO - 0.5, loud, g)
r = (t >= INTRO - 0.5) & (t < INTRO + 0.5); g[r] = loud + (quiet - loud) * (t[r] - (INTRO - 0.5))
r = (t >= voice_end) & (t < voice_end + 1); g[r] = quiet + (loud - quiet) * (t[r] - voice_end)
g[t >= voice_end + 1] = loud
# lift the music a little in the short pauses between aliens
mid = 10 ** (-15 / 20)
P = json.load(open("v4/paras.json"))
for x, y in zip(P, P[1:]):
    g0, g1 = INTRO + x["end"] + 0.15, INTRO + y["start"] - 0.15
    if g1 - g0 < 0.6: continue
    r = (t >= g0) & (t < g1)
    u = np.minimum((t[r] - g0) / 0.3, (g1 - t[r]) / 0.3).clip(0, 1)
    g[r] = quiet + (mid - quiet) * u
mix = voice + music * g[:, None]

# Omnitrix-style transform "zap" at each segment boundary (synthesized)
L = int(0.45 * SR); tt = np.arange(L) / SR
freq = 300 + 2200 * (tt / tt[-1]) ** 2
zap = np.sin(2 * np.pi * np.cumsum(freq) / SR) * np.exp(-tt * 6) * 0.05
zap += np.random.default_rng(3).standard_normal(L) * np.exp(-tt * 14) * 0.02
for s in tl["segs"][1:]:
    i = int(s[2] * SR)
    mix[i:i + L] += zap[: N - i, None].astype(np.float32)
i = int((INTRO - 0.3) * SR); mix[i:i + L] += zap[: N - i, None].astype(np.float32) * 1.5

mix /= max(1.0, np.abs(mix).max() / 0.95)
subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-c:a", "aac", "-b:a", "192k", "build3/mix.m4a"],
               input=mix.astype(np.float32).tobytes(), check=True)
print("mix ok", END)
