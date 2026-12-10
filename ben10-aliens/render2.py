"""Full-screen version with Turkish dub names: scenes fill the frame, info in a lower third."""
import json, os, sys, subprocess, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageOps
from multiprocessing import Pool

W, H, FPS = 1920, 1080, 25
FB = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
GREEN = (110, 240, 60)
INTRO = 3.5
GAP = 0.6
LEAD = 0.35
TR = 0.45
XF = 0.5  # crossfade between scenes

TRN = {"alienx": "Uzaylı X", "waybig": "Way Big", "humungousaur": "İnsanazor", "fourarms": "Dört Kol",
       "diamondhead": "Elmas Kafa", "heatblast": "Ateştopu", "swampfire": "Çamur Ateş", "bigchill": "Büyük Korku",
       "xlr8": "Şimşek Hız", "upgrade": "Güncelleme", "ghostfreak": "Gölge Hayalet", "echoecho": "Eko Eko",
       "ripjaws": "Yüzen Çene", "ditto": "Ditto", "greymatter": "Gri Madde", "chromastone": "Krom Taş", "rath": "Rath",
       "armodrillo": "Armodrillo", "brainstorm": "Fırtına Beyin", "jetray": "Yüzen Kanat", "cannonbolt": "Yıldırım Gülle",
       "goop": "Tek Hücre", "spidermonkey": "Örümcek Maymun", "wildvine": "Vahşi Asma", "wildmutt": "Yaban Köpek",
       "stinkfly": "Pul Kanat", "upchuck": "Kusmuk"}
for k in list(TRN):
    TRN["ult_" + k] = "Üstün " + TRN[k]


def _dur(p): return float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", p],
                                         capture_output=True, text=True).stdout)


def rows(f):
    out = []
    for line in open(f, encoding="utf-8"):
        k, n, p, *_ = line.rstrip("\n").split("\t")
        out.append((k, int(p or 0)))
    return out


R1, R2 = rows("script.tsv"), rows("script2.tsv")
KEYS = R1[:16] + R2  # 39 paragraphs
T = json.load(open("tr/timing.json"))
PARTS = [("tr/tr1.mp3", "c1", 0, 16), ("tr/tr2.mp3", "c2", 16, 25), ("tr/tr3.mp3", "c3", 25, 39)]
AUDIO = []
segs = []
t = INTRO
for path, name, a, b in PARTS:
    d = _dur(path)
    AUDIO.append((path, t, d))
    st = T[name]["starts"]
    for j, (k, p) in enumerate(KEYS[a:b]):
        s = t + (st[j] if st[j] is not None else 0) - LEAD
        if j == 0: s = t - (INTRO if a == 0 else GAP)
        segs.append([k, p, max(0.0, s)])
    t += d + GAP
END = t - GAP + 4.0
segs[0][2] = 0.0
sec, rank = "1. LİG", 0
for s in segs:
    if s[0] == "round2": sec, rank = "2. TUR", 0
    elif s[0] == "ultimates": sec, rank = "ÜSTÜN FORMLAR", 0
    rank = rank + 1 if s[1] > 0 else rank
    s += [sec, rank if s[1] > 0 else 0]
bounds = [s[2] for s in segs] + [END]

TITLES = {
    "intro": ("BEN 10", "TÜM UZAYLILAR", "En güçlüden en zayıfa"),
    "round2": ("2. TUR", "LİSTEYE GİREMEYENLER", "Ama hak edenler"),
    "ultimates": ("ÜSTÜN", "FORMLAR", "Ultimatrix'in en güçlüleri"),
    "favs": ("BENİM", "FAVORİLERİM", "Güç her şey değil"),
    "outro": ("SENİN", "FAVORİN HANGİSİ?", "Yorumlara yaz • Abone ol"),
}
MONTAGE = {
    "intro": ["alienx", "waybig", "fourarms", "heatblast", "xlr8", "diamondhead"],
    "round2": ["chromastone", "rath", "goop", "cannonbolt", "jetray"],
    "ultimates": ["ult_humungousaur", "ult_bigchill", "ult_swampfire", "ult_cannonbolt"],
    "favs": ["bigchill", "rath", "fourarms"],
    "outro": ["alienx", "fourarms", "rath", "humungousaur"],
}
GAL = json.load(open("gal/meta.json"))


def font(sz): return ImageFont.truetype(FB, sz)


def omni_symbol(sz, col=GREEN, bg=(15, 20, 15)):
    im = Image.new("RGBA", (sz, sz), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([0, 0, sz - 1, sz - 1], fill=(40, 40, 40), outline=(20, 20, 20), width=max(2, sz // 30))
    r = sz * 0.40; c = sz / 2
    d.ellipse([c - r, c - r, c + r, c + r], fill=bg)
    w = r * 0.62
    d.polygon([(c - w, c - r * 0.92), (c + w, c - r * 0.92), (c, c)], fill=col)
    d.polygon([(c - w, c + r * 0.92), (c + w, c + r * 0.92), (c, c)], fill=col)
    return im


def slides_for(k):
    if k in MONTAGE:
        lists = [GAL.get(x, {}).get("files", []) for x in MONTAGE[k]]
        if k == "favs":
            return [l[i] for l in lists for i in range(2) if i < len(l)]
        out = []
        for i in range(3):
            for l in lists:
                if i < len(l): out.append(l[i])
        return out[:6]
    fs = list(GAL.get(k, {}).get("files", []))
    if len(fs) < 3 and k.startswith("ult_"):
        fs += GAL.get(k[4:], {}).get("files", [])[:3 - len(fs)]
    return fs


ZOOM = 1.10


def prep(path):
    """High quality fill to an oversized canvas (for the slow zoom)."""
    im = Image.open(path).convert("RGB")
    big = (int(W * ZOOM), int(H * ZOOM))
    up = big[0] / im.width
    im = ImageOps.fit(im, big, Image.LANCZOS, centering=(0.5, 0.45))
    if up > 1.3:  # soften upscale artifacts, then restore edges
        im = im.filter(ImageFilter.GaussianBlur(0.6)).filter(ImageFilter.UnsharpMask(2.2, 90, 2))
    else:
        im = im.filter(ImageFilter.UnsharpMask(1.2, 50, 2))
    return im


def shade():
    """Bottom gradient for the lower third + light top gradient for the bug."""
    a = np.zeros((H, W, 4), np.uint8)
    y = np.arange(H)
    bot = np.clip((y - H * 0.58) / (H * 0.42), 0, 1) ** 1.4 * 215
    top = np.clip((H * 0.16 - y) / (H * 0.16), 0, 1) * 110
    a[..., 3] = np.maximum(bot, top)[:, None].astype(np.uint8)
    a[..., :3] = (4, 12, 6)
    return Image.fromarray(a, "RGBA")


def bug():
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    av = Image.open("../cn-video/avatar_round.png").convert("RGBA").resize((84, 84), Image.LANCZOS)
    d.rounded_rectangle([W - 400, 46, W - 50, 116], 35, fill=(10, 20, 12, 190), outline=GREEN, width=3)
    d.text((W - 215, 81), "İLGİNÇ KONSEPT", font=font(28), fill=(255, 255, 255), anchor="mm")
    im.alpha_composite(av, (W - 450, 39))
    sym = omni_symbol(70)
    im.alpha_composite(sym, (50, 42))
    d.text((135, 58), "BEN 10 UZAYLILARI", font=font(32), fill=(255, 255, 255), stroke_width=3, stroke_fill=(0, 0, 0))
    d.text((137, 96), "EN GÜÇLÜDEN EN ZAYIFA", font=font(20), fill=GREEN, stroke_width=2, stroke_fill=(0, 0, 0))
    return im


def lower_third(seg):
    k, power, _, section, rank = seg
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if k in TITLES:
        a, b, c = TITLES[k]
        im.alpha_composite(omni_symbol(150), (W // 2 - 75, H - 470))
        d.text((W / 2, H - 260), a, font=font(110), fill=GREEN, anchor="mm", stroke_width=6, stroke_fill=(0, 0, 0))
        d.text((W / 2, H - 155), b, font=font(72), fill=(255, 255, 255), anchor="mm", stroke_width=5, stroke_fill=(0, 0, 0))
        d.text((W / 2, H - 80), c, font=font(36), fill=(215, 240, 210), anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
        return im
    x0, yb = 80, H - 90
    # rank badge
    d.ellipse([x0, yb - 190, x0 + 190, yb], fill=(10, 22, 12, 235), outline=GREEN, width=9)
    d.text((x0 + 95, yb - 92), f"#{rank}", font=font(86 if rank < 10 else 70), fill=(255, 255, 255), anchor="mm")
    tx = x0 + 230
    tw = d.textlength(section, font=font(30))
    d.rounded_rectangle([tx, yb - 190, tx + tw + 44, yb - 142], 24, fill=GREEN)
    d.text((tx + 22, yb - 166), section, font=font(30), fill=(8, 30, 8), anchor="lm")
    nm = TRN[k].upper()
    d.text((tx - 4, yb - 85), nm, font=font(96), fill=(255, 255, 255), anchor="lm", stroke_width=6, stroke_fill=(0, 0, 0))
    d.text((tx, yb - 14), "GÜÇ", font=font(30), fill=(215, 240, 210), anchor="lm", stroke_width=2, stroke_fill=(0, 0, 0))
    return im


BARX0, BARX1 = 80 + 230 + 80, 80 + 230 + 80 + 620


def power_bar(im, power, u):
    d = ImageDraw.Draw(im)
    y0 = H - 90 - 34
    x0, x1 = BARX0, BARX1
    d.rounded_rectangle([x0, y0, x1, y0 + 40], 20, fill=(15, 30, 15, 220), outline=(90, 150, 90), width=3)
    v = power * (1 - (1 - min(max(u, 0), 1)) ** 3)
    xf = x0 + (x1 - x0) * v / 100
    if xf > x0 + 24:
        col = (int(255 * (1 - power / 100) + 110 * power / 100), int(80 + 160 * power / 100), 60)
        d.rounded_rectangle([x0 + 4, y0 + 4, xf - 4, y0 + 36], 16, fill=col)
        for sx in range(int(x0) + 30, int(xf) - 10, 36):
            d.line([(sx, y0 + 8), (sx - 10, y0 + 32)], fill=tuple(min(255, c + 40) for c in col), width=5)
    d.text((x1 + 24, y0 + 20), f"{int(round(v))}", font=font(44), fill=(255, 255, 255), anchor="lm",
           stroke_width=3, stroke_fill=(0, 0, 0))


def init():
    global SHADE, BUG, SYM
    SHADE, BUG, SYM = shade(), bug(), omni_symbol(600)


def ease(x): return 1 - (1 - min(max(x, 0), 1)) ** 3


def omni_flash(a, t):
    s = 1 - t / TR
    if s <= 0: return a
    f = a.astype(np.float32) * (1 - s * 0.85) + np.array([140, 255, 90], np.float32) * s * 0.85
    im = Image.fromarray(np.clip(f, 0, 255).astype(np.uint8)).convert("RGBA")
    rr = int(200 + 1400 * (1 - s))
    ring = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse([W / 2 - rr, H / 2 - rr, W / 2 + rr, H / 2 + rr], outline=(255, 255, 255, int(255 * s)), width=40)
    im.alpha_composite(ring.filter(ImageFilter.GaussianBlur(8)))
    if s > 0.35:
        sz = int(300 + 500 * (1 - s))
        sy = SYM.resize((sz, sz), Image.BILINEAR)
        sy.putalpha(sy.getchannel("A").point(lambda v: int(v * min(1, (s - 0.35) * 3))))
        im.alpha_composite(sy, ((W - sz) // 2, (H - sz) // 2))
    return np.asarray(im.convert("RGB"))


def view(sc, u, idx):
    """Slow Ken Burns crop of a prepared slide, returned at full resolution."""
    z = 1.0 + (ZOOM - 1.0) * (u if idx % 2 == 0 else 1 - u)
    cw, ch = sc.width / z, sc.height / z
    ox = (sc.width - cw) * (0.35 + 0.3 * u); oy = (sc.height - ch) * 0.5
    return sc.transform((W, H), Image.EXTENT, (ox, oy, ox + cw, oy + ch), Image.BICUBIC)


def render_segment(i):
    seg = segs[i]
    k = seg[0]; t0 = seg[2]; t1 = bounds[i + 1]
    out = f"build2/seg_{i:02d}.mp4"
    if os.path.exists(out): return out
    slides = [prep(p) for p in slides_for(k)] or [Image.new("RGB", (int(W * ZOOM), int(H * ZOOM)), (10, 30, 10))]
    lt = lower_third(seg)
    n = int(round(t1 * FPS)) - int(round(t0 * FPS))
    dur = n / FPS
    tmp = out + ".part.mp4"
    p = subprocess.Popen(["ffmpeg", "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
                          "-i", "-", "-c:v", "libx264", "-preset", "medium", "-crf", "17", "-pix_fmt", "yuv420p", tmp],
                         stdin=subprocess.PIPE)
    intro_off = INTRO if i == 0 else 0.0
    per = (dur - intro_off) / len(slides)
    for f in range(n):
        t = f / FPS
        if i == 0 and t < intro_off:
            fr = Image.new("RGBA", (W, H), (8, 16, 10, 255))
            u = ease(t / 1.2)
            sz = int(100 + 560 * u)
            sy = SYM.resize((sz, sz), Image.BICUBIC).rotate(-360 * (1 - u), resample=Image.BICUBIC)
            fr.alpha_composite(sy, ((W - sz) // 2, (H - sz) // 2 - 60))
            d = ImageDraw.Draw(fr)
            if t > 1.3:
                al = int(255 * ease((t - 1.3) / 0.6))
                d.text((W / 2, H / 2 + 330), "İLGİNÇ KONSEPT", font=font(80), fill=(255, 255, 255, al), anchor="mm",
                       stroke_width=4, stroke_fill=(0, 0, 0, al))
                d.text((W / 2, H / 2 + 410), "sunar", font=font(36), fill=GREEN + (al,), anchor="mm")
            a = np.asarray(fr.convert("RGB"))
            s = (t - (intro_off - 0.25)) / 0.25
            if s > 0: a = np.clip(a * (1 - s) + np.array([140, 255, 90]) * s, 0, 255).astype(np.uint8)
            p.stdin.write(a.tobytes()); continue
        tb = t - intro_off
        si = min(len(slides) - 1, int(tb / per))
        u = (tb - si * per) / per
        frame = view(slides[si], u, si)
        # crossfade into the next slide
        into = (si + 1) * per - tb
        if si + 1 < len(slides) and into < XF:
            nxt = view(slides[si + 1], 0.0, si + 1)
            frame = Image.blend(frame, nxt, 1 - into / XF)
        fr = frame.convert("RGBA")
        if k in TITLES:
            fr = Image.blend(fr, Image.new("RGBA", (W, H), (0, 0, 0, 255)), 0.25)
        fr.alpha_composite(SHADE)
        pin = ease((tb - 0.15) / 0.5)
        if pin < 1:
            mv = Image.new("RGBA", (W, H), (0, 0, 0, 0)); mv.alpha_composite(lt, (int(-900 * (1 - pin)), 0) if k not in TITLES else (0, int(300 * (1 - pin))))
            fr.alpha_composite(mv)
        else:
            fr.alpha_composite(lt)
        if seg[1] > 0:
            power_bar(fr, seg[1], (tb - 0.6) / 1.6)
        fr.alpha_composite(BUG)
        a = np.asarray(fr.convert("RGB"))
        if i > 0 or t >= intro_off:
            a = omni_flash(a, t if i > 0 else tb)
        if t > dur - 0.15:
            s = (t - (dur - 0.15)) / 0.15
            a = np.clip(a * (1 - s * 0.8) + np.array([140, 255, 90]) * s * 0.8, 0, 255).astype(np.uint8)
        p.stdin.write(np.ascontiguousarray(a).tobytes())
    p.stdin.close(); p.wait()
    os.replace(tmp, out)
    return out


if __name__ == "__main__":
    os.makedirs("build2", exist_ok=True)
    json.dump({"segs": [[s[0], s[1], s[2], s[3], s[4]] for s in segs], "end": END, "audio": AUDIO},
              open("build2/timeline.json", "w"), indent=1, ensure_ascii=False)
    only = [int(x) for x in sys.argv[1:]]
    if only == [-1]:
        for s in segs: print(f"{s[2]:7.2f} {s[0]:18s} {s[3]} #{s[4]} {s[1]}")
        print("END", END); sys.exit()
    todo = only or list(range(len(segs)))
    with Pool(os.cpu_count(), initializer=init) as pool:
        for r in pool.imap_unordered(render_segment, todo): print("done", r, flush=True)
