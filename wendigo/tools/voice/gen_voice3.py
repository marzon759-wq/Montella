#!/usr/bin/env python3
"""Synthesises the 3.0 dialogue offline: Supertonic 3 (OpenRAIL-M) for 27 languages, Piper for ca/he/no/th/zh.

  gen_voice3.py OUT_SOUNDS_DIR FX_DIR [lang ...]

voice/<lang>/<line>_{a,b,c}.ogg  a stolen human voice       voice/<lang>/<line>_t.ogg  the same voice, giving way to the creature
own/<lang>/<line>.ogg            the creature speaking       tr also gets its fifteen older lines spoken again"""
import os, subprocess, sys, tempfile, zlib
import numpy as np, soundfile as sf
from scipy import signal
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lines3 import T, HUMAN, OWN
SR = 44100
PIPER = {"ca": "ca/ca_ES/upc_ona/medium/ca_ES-upc_ona-medium", "he": "he/he_IL/saspeech/medium/he_IL-saspeech-medium",
         "no": "no/no_NO/talesyntese/medium/no_NO-talesyntese-medium", "th": "th/th_TH/tsync2/medium/th_TH-tsync2-medium",
         "zh": "zh/zh_CN/huayan/medium/zh_CN-huayan-medium"}
VOICES = {"a": "M1", "b": "F2", "c": "M4"}
OLD_TR = {"help": "Yardım et bana!", "over_here": "Buradayım!", "come_here": "Buraya gel... çabuk.", "found": "Bir şey buldum. Gel de bak.",
          "where": "Neredesin?", "hurt": "Yaralandım... lütfen.", "gone": "Tamam. Artık gitti.", "dont_leave": "Beni burada bırakma.",
          "hear_me": "Beni duyuyor musun?", "cold": "Çok üşüyorum.", "follow": "Sesimi takip et.", "hello": "Merhaba? Orada kimse var mı?",
          "let_in": "Beni içeri al.", "its_me": "Benim. Aç kapıyı."}
OLD_TR_OWN = {"hungry": "Açım.", "see_you": "Seni görüyorum.", "run": "Koş!", "inside": "Artık içerideyim.", "nowhere": "Benden saklanamazsın."}


def ff(x, filt):
    with tempfile.TemporaryDirectory() as d:
        sf.write(d + "/i.wav", x, SR, subtype="FLOAT")
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", d + "/i.wav", "-af", filt, "-ar", str(SR), "-ac", "1", d + "/o.wav"], check=True)
        return sf.read(d + "/o.wav", dtype="float32")[0]


def shift(x, semis, keep_formant=False):
    return ff(x, f"rubberband=pitch={2 ** (semis / 12):.5f}:formant={'preserved' if keep_formant else 'shifted'}:transients=smooth")


def fit(x, n):
    return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))


def trim(x):
    e = np.convolve(np.abs(x), np.ones(400) / 400, "same")
    on = np.where(e > 0.012 * max(1e-6, np.abs(x).max()) / 0.5)[0]
    return x if len(on) == 0 else x[max(0, on[0] - 900):on[-1] + 2600]


def level(x, rms=0.12, peak=0.89):
    on = np.abs(x) > 0.02 * np.abs(x).max()
    x = x * (rms / max(1e-6, np.sqrt(np.mean(x[on] ** 2))))
    return np.tanh(x / peak) * peak


def band(x, lo, hi, o=2):
    return signal.sosfilt(signal.butter(o, [lo, hi], "band", fs=SR, output="sos"), x).astype(np.float32)


def room(x, amount, seed, tail=0.5, damp=3200):
    """the reflections of trunks and undergrowth: sparse, dark, quickly gone"""
    r = np.random.default_rng(seed)
    n = int(SR * tail)
    ir = np.zeros(n, np.float32)
    for _ in range(46):
        t = int(SR * 0.011 + r.random() ** 1.7 * (n - SR * 0.012))
        ir[t] += r.choice([-1, 1]) * np.exp(-3.6 * t / n)
    ir = signal.sosfilt(signal.butter(1, damp, "low", fs=SR, output="sos"), ir)
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
    y = np.concatenate([x, np.zeros(n, np.float32)])
    return y + amount * signal.fftconvolve(y, ir)[:len(y)]


def human(x, seed):
    x = signal.sosfilt(signal.butter(2, 110, "high", fs=SR, output="sos"), x)
    return level(room(x, 0.16, seed)).astype(np.float32)


def creature(x, breath, seed, depth=1.0):
    """one throat, several things speaking through it: a lowered voice, a chest layer an octave under, a dry whisper on top"""
    n = len(x)
    low = fit(shift(x, -3.0 * depth), n)
    chest = fit(shift(x, -8.5 * depth), n)
    env = np.abs(signal.hilbert(band(x, 120, 5000)))
    env = signal.sosfiltfilt(signal.butter(2, 24, "low", fs=SR, output="sos"), env)
    r = np.random.default_rng(seed)
    whisper = band(r.standard_normal(n).astype(np.float32), 1400, 6800) * np.clip(env, 0, None)
    t = np.arange(n) / SR
    fry = 1 - 0.30 * (0.5 + 0.5 * signal.sawtooth(2 * np.pi * np.cumsum(27 + 6 * np.sin(2 * np.pi * 0.9 * t + seed)) / SR, 0.2))
    chest = signal.sosfilt(signal.butter(2, 900, 'low', fs=SR, output='sos'), chest)
    edge = band(x, 1800, 7000)      # the consonants stay the speaker's own, or nobody understands it
    y = low * 0.95 + chest * fry * 0.62 + whisper * 0.24 + edge * 0.45
    y = np.tanh(y * 1.9 / (np.abs(y).max() + 1e-6)) * 0.5
    b = np.resize(breath, n) * 0.07
    return (y + b).astype(np.float32)


def turned(x, breath, seed):
    """begins as a person and ends as something else; the change creeps in instead of being cut"""
    n = len(x)
    c = creature(x, breath, seed)
    c *= np.sqrt(np.mean(x ** 2)) / (np.sqrt(np.mean(c ** 2)) + 1e-6)
    k = np.clip((np.arange(n) / n - 0.38) / 0.42, 0, 1)
    k = k * k * (3 - 2 * k)
    return level(room(x * np.sqrt(1 - k) + c * np.sqrt(k) * 1.15, 0.22, seed)).astype(np.float32)


def save(path, x):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    x = x.copy()
    f = min(len(x) // 4, 700)
    x[:f] *= np.linspace(0, 1, f); x[-f * 3:] *= np.linspace(1, 0, f * 3)
    with tempfile.NamedTemporaryFile(suffix=".wav") as t:
        sf.write(t.name, x, SR)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", t.name, "-ac", "1", "-ar", "32000", "-c:a", "libvorbis", "-q:a", "2.2", path], check=True)


class Speaker:
    def __init__(self, lang):
        self.lang = lang
        if lang in PIPER:
            from huggingface_hub import hf_hub_download
            from piper import PiperVoice
            m = hf_hub_download("rhasspy/piper-voices", PIPER[lang] + ".onnx")
            hf_hub_download("rhasspy/piper-voices", PIPER[lang] + ".onnx.json")
            self.p = PiperVoice.load(m)
        else:
            from supertonic import TTS
            self.p, self.t = None, TTS(intra_op_num_threads=1)
            self.styles = {v: self.t.get_voice_style(s) for v, s in VOICES.items()}
            self.styles["own"] = self.t.get_voice_style("M5")

    def say(self, text, who, speed):
        if self.p:
            from piper import SynthesisConfig
            cfg = SynthesisConfig(length_scale=1.08 / speed)
            ch = list(self.p.synthesize(text, cfg))
            x = np.concatenate([c.audio_float_array for c in ch])
            x = signal.resample_poly(x, SR, ch[0].sample_rate).astype(np.float32)
            semis = {"a": 0, "b": 2.0, "c": -2.4, "own": -1}[who]
            return trim(shift(x, semis) if semis else x)
        np.random.seed(zlib.crc32((self.lang + text + who).encode()) & 0xffffffff)
        w, _ = self.t.synthesize(text, self.styles[who], total_steps=16, speed=speed, lang=self.lang)
        return trim(np.asarray(w, np.float32).reshape(-1))


def main():
    out, fx = sys.argv[1:3]
    breath = np.concatenate([signal.resample_poly(d[0] if d[0].ndim == 1 else d[0].mean(1), SR, d[1]) for d in
                             (sf.read(f"{fx}/breath{i}.ogg", dtype="float32") for i in range(3))]).astype(np.float32)
    only_own = '--own' in sys.argv
    for lang in [a for a in sys.argv[3:] if a[0] != '-'] or list(T):
        s = Speaker(lang)
        lines = dict(zip(HUMAN + OWN, T[lang]))
        hum = {k: lines[k] for k in HUMAN}; own = {k: lines[k] for k in OWN}
        if lang == "tr":
            hum.update(OLD_TR); own.update(OLD_TR_OWN)
        if only_own: hum = {}
        for i, (k, text) in enumerate(hum.items()):
            for v in "abc":
                x = s.say(text, v, 1.0 if k not in ("help", "need_you", "hurt") else 1.08)
                save(f"{out}/voice/{lang}/{k}_{v}.ogg", human(x, i * 3 + ord(v)))
                if v == "abc"[i % 3]:
                    save(f"{out}/voice/{lang}/{k}_t.ogg", turned(x, breath, i))
        for i, (k, text) in enumerate(own.items()):
            x = s.say(text, "own", 0.92)
            save(f"{out}/own/{lang}/{k}.ogg", level(room(creature(x, breath, i + 50), 0.18, i, 0.6, 2800), 0.15))
        print(lang, "done", flush=True)


if __name__ == "__main__":
    main()
