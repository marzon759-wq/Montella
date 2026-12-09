import json, os, sys, subprocess, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageOps
from multiprocessing import Pool

W, H, FPS = 1920, 1080, 25
FB = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
OUT = (25, 20, 35)
INTRO = 4.5
GAP = 0.7
def _dur(p): return float(subprocess.run(["ffprobe","-v","error","-show_entries","format=duration","-of","csv=p=0",p],capture_output=True,text=True).stdout)
P1 = _dur("audio/part1b.mp3")
P2 = _dur("audio/part2b.mp3")
P2START = INTRO + P1 + GAP
END = P2START + P2 + 4.5
TR = 0.35  # transition length

names = {}
for line in open("shows.tsv", encoding="utf-8"):
    k, n, _ = line.rstrip("\n").split("\t")
    names[k] = n
timing = json.load(open("timing.json"))
segs = []
for k, part, t in timing:
    segs.append([k, (INTRO if part == "part1" else P2START) + t])
segs[0][1] = 0.0
bounds = [s[1] for s in segs] + [END]
show_keys = [k for k, _ in segs if k not in ("intro", "cn", "outro")]

def font(sz): return ImageFont.truetype(FB, sz)

# ---------- shared overlays ----------
def scanlines():
    a = np.zeros((H, W, 4), np.uint8)
    a[::3, :, 3] = 28
    yy, xx = np.mgrid[0:H, 0:W]
    r = np.sqrt(((xx - W / 2) / (W / 2)) ** 2 + ((yy - H / 2) / (H / 2)) ** 2)
    v = np.clip((r - 0.75) * 180, 0, 150).astype(np.uint8)
    a[..., 3] = np.maximum(a[..., 3], v)
    return Image.fromarray(a, "RGBA")

def bug():
    m = Image.open("avatar_round.png").resize((120, 120), Image.LANCZOS)
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([W - 470, 40, W - 50, 140], 40, fill=(250, 210, 60, 235), outline=OUT, width=5)
    d.text((W - 250, 90), "İLGİNÇ KONSEPT", font=font(34), fill=(240, 80, 50), anchor="mm", stroke_width=3, stroke_fill=OUT)
    im.alpha_composite(m, (W - 540, 30))
    return im

SCX, SCY, SCW, SCH = 300, 170, 1320, 700  # TV screen area

def tv_frame():
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([SCX - 50, SCY - 45, SCX + SCW + 50, SCY + SCH + 45], 70, fill=(240, 128, 48), outline=OUT, width=10)
    d.rounded_rectangle([SCX - 30, SCY - 30, SCX + 260, SCY - 5], 12, fill=(250, 165, 85))
    d.line([SCX + SCW / 2 - 60, SCY - 45, SCX + SCW / 2 - 200, SCY - 160], fill=OUT, width=10)
    d.line([SCX + SCW / 2 + 60, SCY - 45, SCX + SCW / 2 + 200, SCY - 165], fill=OUT, width=10)
    d.ellipse([SCX + SCW / 2 - 225, SCY - 185, SCX + SCW / 2 - 175, SCY - 135], fill=(240, 80, 60), outline=OUT, width=6)
    d.ellipse([SCX + SCW / 2 + 175, SCY - 190, SCX + SCW / 2 + 225, SCY - 140], fill=(240, 80, 60), outline=OUT, width=6)
    # cut screen hole
    hole = Image.new("L", (W, H), 0)
    ImageDraw.Draw(hole).rounded_rectangle([SCX, SCY, SCX + SCW, SCY + SCH], 45, fill=255)
    a = np.array(im); a[..., 3][np.array(hole) > 0] = 0
    im = Image.fromarray(a)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([SCX, SCY, SCX + SCW, SCY + SCH], 45, outline=OUT, width=10)
    return im

SCREEN_MASK = Image.new("L", (W, H), 0)
ImageDraw.Draw(SCREEN_MASK).rounded_rectangle([SCX, SCY, SCX + SCW, SCY + SCH], 45, fill=255)

PALETTES = [((52, 90, 190), (62, 104, 205)), ((95, 190, 200), (105, 200, 210)), ((240, 128, 48), (248, 150, 70)),
            ((40, 150, 85), (52, 165, 98)), ((150, 70, 170), (165, 85, 185)), ((230, 70, 70), (242, 90, 90))]

def stripes(i):
    c1, c2 = PALETTES[i % len(PALETTES)]
    im = Image.new("RGB", (W + 400, H), c1)
    d = ImageDraw.Draw(im)
    for x in range(-H, W + 400 + H, 100):
        d.polygon([(x, 0), (x + 50, 0), (x + 50 - H, H), (x - H, H)], fill=c2)
    return im

SCENES = json.load(open("scenes/selected.json")) if os.path.exists("scenes/selected.json") else {}

def scene_content(path):
    big = (int(SCW * 1.12), int(SCH * 1.12))
    return ImageOps.fit(Image.open(path).convert("RGB"), big, Image.LANCZOS, centering=(0.5, 0.3))

def screen_content(k, i):
    """Image for the TV screen (oversized for Ken Burns)."""
    big = (int(SCW * 1.12), int(SCH * 1.12))
    if k in ("intro", "outro"):
        bg = Image.open("logo_ilginc_konsept.png").convert("RGB")
        return ImageOps.fit(bg, big, Image.LANCZOS, centering=(0.5, 0.35))
    path = [f for f in os.listdir("img") if f.split(".")[0] == k][0]
    src = Image.open("img/" + path).convert("RGBA")
    blur = ImageOps.fit(src.convert("RGB"), big, Image.LANCZOS).filter(ImageFilter.GaussianBlur(40))
    blur = Image.blend(blur, Image.new("RGB", big, (20, 20, 40)), 0.45)
    # if the source is a logo with transparency use a light card
    alpha = np.array(src)[..., 3]
    if (alpha < 250).mean() > 0.15:
        blur = Image.new("RGB", big, (238, 240, 245))
        d = ImageDraw.Draw(blur)
        for x in range(-big[1], big[0] + big[1], 80):
            d.line([(x, 0), (x - big[1], big[1])], fill=(228, 232, 240), width=30)
    fit = src.copy(); fit.thumbnail((int(big[0] * 0.72), int(big[1] * 0.72)), Image.LANCZOS)
    if fit.width < big[0] * 0.5 and fit.height < big[1] * 0.5:  # upscale small pics
        sc = min(big[0] * 0.68 / src.width, big[1] * 0.68 / src.height)
        fit = src.resize((int(src.width * sc), int(src.height * sc)), Image.LANCZOS)
    blur = blur.convert("RGBA")
    sh = Image.new("RGBA", big, (0, 0, 0, 0))
    blur.alpha_composite(fit, ((big[0] - fit.width) // 2, (big[1] - fit.height) // 2))
    return blur.convert("RGB")

def lower_third(k, idx):
    im = Image.new("RGBA", (W, 200), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if k == "intro":
        title, sub = "CARTOON NETWORK'ÜN ALTIN ÇAĞI", "Türkiye'de izlediğimiz tüm efsaneler"
    elif k == "cn":
        title, sub = "CARTOON NETWORK TÜRKİYE", "2008 • Tamamen Türkçe yayın başlıyor"
    elif k == "outro":
        title, sub = "SENİN FAVORİN HANGİSİYDİ?", "Yorumlara yaz • Abone olmayı unutma"
    else:
        title, sub = names[k].upper().replace("I", "I"), f"{idx} / {len(show_keys)}"
    f = font(64)
    tw = d.textlength(title, font=f)
    w = max(tw + 140, 700)
    d.rounded_rectangle([60, 20, 60 + w, 130], 40, fill=(250, 210, 60), outline=OUT, width=7)
    d.text((60 + w / 2, 76), title, font=f, fill=(240, 80, 50), anchor="mm", stroke_width=4, stroke_fill=OUT)
    d.rounded_rectangle([100, 122, 100 + d.textlength(sub, font=font(34)) + 60, 180], 25, fill=(52, 90, 190), outline=OUT, width=5)
    d.text((130, 151), sub, font=font(34), fill=(255, 255, 255), anchor="lm")
    return im

SCAN = None; BUG = None; TVF = None
def init():
    global SCAN, BUG, TVF
    SCAN, BUG, TVF = scanlines(), bug(), tv_frame()

def ease(x): return 1 - (1 - min(max(x, 0), 1)) ** 3

def render_segment(i):
    k, t0 = segs[i]; t1 = bounds[i + 1]
    out = f"build/seg_{i:02d}.mp4"
    if os.path.exists(out): return out
    rng = np.random.default_rng(i)
    st = stripes(i)
    sc = screen_content(k, i)
    slides = [sc] + [scene_content(p) for p in SCENES.get(k, [])]
    idx = show_keys.index(k) + 1 if k in show_keys else 0
    lt = lower_third(k, idx)
    logo = Image.open("logo_ilginc_konsept.png").convert("RGBA")
    n = int(round(t1 * FPS)) - int(round(t0 * FPS))
    p = subprocess.Popen(["ffmpeg", "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
                          "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p", out],
                         stdin=subprocess.PIPE)
    zin = (i % 2 == 0)
    clip = None
    cp = [c for c in (os.listdir("clips") if os.path.isdir("clips") else []) if c.split(".")[0] == k]
    if cp:
        clip = subprocess.Popen(["ffmpeg", "-v", "error", "-stream_loop", "-1", "-i", "clips/" + cp[0], "-an", "-vf",
                                 f"scale={SCW}:{SCH}:force_original_aspect_ratio=increase,crop={SCW}:{SCH},fps={FPS}",
                                 "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], stdout=subprocess.PIPE)
    for f in range(n):
        t = f / FPS; dur = n / FPS; u = t / dur
        fr = st.crop((int(t * 40) % 100, 0, int(t * 40) % 100 + W, H)).convert("RGBA")
        if k == "intro" and t < INTRO:
            # logo sting: pop in
            s = 0.2 + 0.8 * ease(t / 0.8) + 0.03 * math.sin(t * 6) * (t > 0.8)
            sz = int(820 * s)
            lg = logo.resize((sz, sz), Image.LANCZOS)
            fr.alpha_composite(lg, ((W - sz) // 2, (H - sz) // 2))
            frame = fr
        else:
            # slideshow: logo first, then scenes
            if len(slides) > 1:
                first = min(3.0, dur * 0.3)
                rest = (dur - first) / (len(slides) - 1)
                si = 0 if t < first else min(len(slides) - 1, 1 + int((t - first) / rest))
                ss = 0 if si == 0 else first + (si - 1) * rest
                se = first if si == 0 else ss + rest
                sc = slides[si]; u = (t - ss) / max(se - ss, 0.1)
                flash = max(0.0, 1 - (t - ss) / 0.18) if si > 0 else 0.0
            else:
                flash = 0.0
            z = 1.0 + 0.10 * (u if (zin ^ (len(slides) > 1 and si % 2 == 1)) else 1 - u)
            cw, ch = int(sc.width / z * 0.9), int(sc.height / z * 0.9)
            ox = int((sc.width - cw) * (0.3 + 0.4 * u)); oy = (sc.height - ch) // 2
            if clip is not None:
                buf = clip.stdout.read(SCW * SCH * 3)
                crop = Image.frombytes("RGB", (SCW, SCH), buf).convert("RGBA")
            else:
                crop = sc.crop((ox, oy, ox + cw, oy + ch)).resize((SCW, SCH), Image.BILINEAR).convert("RGBA")
            if flash > 0:
                crop = Image.blend(crop, Image.new("RGBA", crop.size, (255, 255, 255, 255)), flash * 0.8)
            layer = Image.new("RGBA", (W, H), (0, 0, 0, 0)); layer.paste(crop, (SCX, SCY))
            fr.paste(layer, (0, 0), SCREEN_MASK)
            fr.alpha_composite(TVF)
            lt_t = t - (INTRO if k == "intro" else 0)
            slide = ease((lt_t - 0.3) / 0.6)
            fr.alpha_composite(lt, (int(-900 * (1 - slide)), H - 215))
            frame = fr
        frame.alpha_composite(BUG)
        frame.alpha_composite(SCAN)
        a = np.asarray(frame.convert("RGB")).copy()
        # channel-switch static at segment start / end
        s_in = 1 - t / TR if t < TR else 0
        s_out = (t - (dur - 0.12)) / 0.12 if t > dur - 0.12 else 0
        s = max(s_in, s_out) if i > 0 else 0
        if i == 0 and t < 0.3: s = 1 - t / 0.3
        if s > 0:
            noise = rng.integers(0, 255, (H // 4, W // 4), dtype=np.uint8)
            noise = np.repeat(np.repeat(noise, 4, 0), 4, 1)[..., None]
            shift = rng.integers(-60, 60)
            a = np.roll(a, shift, axis=1)
            a = (a * (1 - s) + noise * s).astype(np.uint8)
            bar_y = rng.integers(0, H - 80); a[bar_y:bar_y + 60] = (a[bar_y:bar_y + 60] * 0.5 + 120).astype(np.uint8)
        p.stdin.write(a.tobytes())
    p.stdin.close(); p.wait()
    if clip is not None: clip.kill()
    return out

if __name__ == "__main__":
    os.makedirs("build", exist_ok=True)
    only = [int(x) for x in sys.argv[1:]]
    todo = only or list(range(len(segs)))
    with Pool(os.cpu_count(), initializer=init) as pool:
        for r in pool.imap_unordered(render_segment, todo): print("done", r, flush=True)
    json.dump({"segs": segs, "end": END, "p2start": P2START}, open("build/timeline.json", "w"))
