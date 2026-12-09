import json, subprocess, numpy as np
SR = 44100
tl = json.load(open("build/timeline.json"))
END, P2S = tl["end"], tl["p2start"]
INTRO = 4.5

def load(p):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-f", "f32le", "-ac", "2", "-ar", str(SR), "-"], capture_output=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, 2)

N = int(END * SR)
voice = np.zeros((N, 2), np.float32)
for p, t in [("audio/part1b.mp3", INTRO), ("audio/part2b.mp3", P2S)]:
    a = load(p); i = int(t * SR); voice[i:i + len(a)] += a[: N - i]
import os
music = load("audio/bg_music.mp3" if os.path.exists("audio/bg_music.mp3") else "audio/music.wav")
music = np.tile(music, (int(np.ceil(N / len(music))), 1))[:N]

# music gain: louder in intro / end card, soft under the voice (smooth)
t = np.arange(N) / SR
voice_end = END - 4.5
g = np.full(N, 10 ** (-23 / 20))
loud = 10 ** (-9 / 20)
g = np.where(t < INTRO - 0.5, loud, g)
ramp = (t >= INTRO - 0.5) & (t < INTRO + 0.5)
g[ramp] = loud + (10 ** (-23 / 20) - loud) * (t[ramp] - (INTRO - 0.5))
ramp2 = (t >= voice_end) & (t < voice_end + 1)
g[ramp2] = 10 ** (-23 / 20) + (loud - 10 ** (-23 / 20)) * (t[ramp2] - voice_end)
g[t >= voice_end + 1] = loud
mix = voice + music * g[:, None]

# channel-switch static sfx
rng = np.random.default_rng(1)
for k, s in tl["segs"]:
    L = int(0.3 * SR); i = int(s * SR)
    nz = rng.standard_normal(L).astype(np.float32) * np.linspace(1, 0, L) ** 1.5 * 0.05
    nz = np.convolve(nz, np.ones(3) / 3, "same")
    mix[i:i + L] += nz[: N - i, None]

mix /= max(1.0, np.abs(mix).max() / 0.95)
subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-c:a", "aac", "-b:a", "192k", "build/mix.m4a"],
               input=mix.astype(np.float32).tobytes(), check=True)
print("mix ok", END)
