"""Kadın anlatıcı (VoxCPM2, Apache-2.0). python3 voices.py <çıktı klasörü> [liste]
Replikler js dosyalarından okunur; dosya adı metnin özetidir. anlatici.wav aynı modelin tarifle tasarladığı
yapay sestir, gerçek kişi taklidi yoktur. Var olan dosyalar atlanır."""
import re, sys, os, json, subprocess, tempfile
HERE = os.path.dirname(os.path.abspath(__file__)); JS = os.path.join(HERE, '..', 'js'); REF = os.path.join(HERE, 'anlatici.wav'); OUT = sys.argv[1]
STYLE = '(warm low intimate voice, slow and tender storyteller, cinematic film narration)'
def key(t):
    h = 5381
    for c in map(ord, t): h = (h * 33 ^ c) & 0xffffffff
    return format(h, 'x')
def lines():
    o = []; S = {f: open(f'{JS}/{f}.js', encoding='utf8').read() for f in ('gemi', 'koz', 'agir', 'fener')}; g = S['gemi']; a, b = g.index('export class Son '), len(g)
    for s in (g[:a], S['koz'], S['agir'], S['fener'], g[a:b]): o += [t for t in re.findall(r"(?:text|agir|koz|fener): '([^']{9,})'", s) if t not in o]
    return o
def index():
    d = {f[:-4]: round(float(subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', f'{OUT}/{f}'], capture_output=True, text=True).stdout), 2) for f in sorted(os.listdir(OUT)) if f.endswith('.mp3')}
    k = {key(t) for t in lines()}; d = {a: b for a, b in d.items() if a in k}; json.dump(d, open(f'{OUT}/liste.json', 'w')); print(len(d), '/', len(k), 'ses listelendi')
def main():
    import torch, soundfile as sf; torch.set_num_threads(4)
    from voxcpm import VoxCPM
    m = VoxCPM.from_pretrained('openbmb/VoxCPM2', load_denoiser=False, optimize=False); L = lines(); seed = int(os.environ.get('TOHUM', 7)); print(len(L), 'replik', flush=True)
    for t in L:
        o = f'{OUT}/{key(t)}.mp3'
        if os.path.exists(o): continue
        torch.manual_seed(seed); w = m.generate(text=STYLE + t, reference_wav_path=REF, cfg_value=2.0, inference_timesteps=10)
        with tempfile.NamedTemporaryFile(suffix='.wav') as f:
            sf.write(f.name, w, m.tts_model.sample_rate); cut = 'silenceremove=start_periods=1:start_threshold=-48dB,areverse,silenceremove=start_periods=1:start_threshold=-48dB,areverse'
            subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', f.name, '-af', cut + ',highpass=f=70,loudnorm=I=-18:TP=-2,aresample=44100', '-ac', '1', '-b:a', '96k', o], check=True)
        print(key(t), round(len(w) / m.tts_model.sample_rate, 1), t[:50], flush=True)
    index()
if __name__ == '__main__': os.makedirs(OUT, exist_ok=True); index() if 'liste' in sys.argv else main()
