import json, os, sys, subprocess, math, glob
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageOps
from scipy import ndimage
from multiprocessing import Pool

W, H, FPS = 1920, 1080, 25
FB = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
GREEN = (110, 240, 60)
DGREEN = (30, 120, 30)
INTRO = 3.5
GAP = 0.6
LEAD = 0.35
TR = 0.45


def _dur(p): return float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", p],
                                         capture_output=True, text=True).stdout)


# ---------- timeline ----------
def rows(f):
    out = []
    for line in open(f, encoding="utf-8"):
        k, n, p, *_ = line.rstrip("\n").split("\t")
        out.append((k, n, int(p or 0)))
    return out


R1, R2 = rows("script.tsv"), rows("script2.tsv")
T = json.load(open("timing.json"))
P1CUT = min(T["part1"]["ends"][15] + 0.45, T["part1"]["starts"][16] - 0.03)  # drop part1 outro paragraph
A2 = _dur("audio/part2a.mp3")
B2 = _dur("audio/part2b.mp3")
S1 = INTRO
S2A = S1 + P1CUT + GAP
S2B = S2A + A2 + GAP
END = S2B + B2 + 4.0
AUDIO = [("audio/part1.mp3", S1, P1CUT), ("audio/part2a.mp3", S2A, A2), ("audio/part2b.mp3", S2B, B2)]

segs = []  # (key, name, power, start, section, rank)
plan = [(R1[:16], "part1", S1), (R2[:9], "part2a", S2A), (R2[9:], "part2b", S2B)]
for rs, part, off in plan:
    st = T[part]["starts"]
    for j, (k, n, p) in enumerate(rs):
        t = off + (st[j] if st[j] is not None else 0) - LEAD
        if j == 0: t = off - (INTRO if part == "part1" else GAP)
        segs.append([k, n, p, max(0.0, t)])
segs[0][3] = 0.0
# sections + ranks
sec, rank = "1. LİG", 0
for s in segs:
    k = s[0]
    if k == "round2": sec, rank = "2. TUR", 0
    elif k == "ultimates": sec, rank = "ULTIMATE", 0
    if s[2] > 0:
        rank += 1
        s += [sec, rank]
    else:
        s += [sec, 0]
bounds = [s[3] for s in segs] + [END]

TITLES = {
    "intro": ("BEN 10", "TÜM UZAYLILAR", "En güçlüden en zayıfa"),
    "round2": ("2. TUR", "LİSTEYE", "giremeyenler"),
    "ultimates": ("ULTIMATE", "FORMLAR", "Ultimatrix'in en güçlüleri"),
    "favs": ("BENİM", "FAVORİLERİM", "Güç her şey değil"),
    "outro": ("SENİN", "FAVORİN?", "Yorumlara yaz • Abone ol"),
}
MONTAGE = {
    "intro": ["alienx", "waybig", "fourarms", "heatblast", "xlr8", "diamondhead"],
    "round2": ["chromastone", "rath", "goop", "cannonbolt", "jetray"],
    "ultimates": ["ult_humungousaur", "ult_bigchill", "ult_swampfire", "ult_cannonbolt"],
    "favs": ["bigchill", "rath", "fourarms"],
    "outro": ["alienx", "fourarms", "rath", "humungousaur"],
}
GAL = json.load(open("gal/meta.json"))
POR = json.load(open("portrait/meta.json")) if os.path.exists("portrait/meta.json") else {}
if os.path.exists("portrait/alienx_key.png"): POR["alienx"] = "portrait/alienx_key.png"


def font(sz): return ImageFont.truetype(FB, sz)


# ---------- assets ----------
def keyed(path):
    if path.endswith("_key.png"): return Image.open(path).convert("RGBA")
    im = Image.open(path).convert("RGBA")
    a = np.array(im).astype(int)
    rgb = a[..., :3]
    border = np.concatenate([rgb[0], rgb[-1], rgb[:, 0], rgb[:, -1]])
    bg = np.median(border, 0)
    if bg.mean() < 100:  # dark backdrop: keep it, feather the edges instead of keying
        im = Image.open(path).convert("RGBA")
        w, h = im.size; m = Image.new("L", (w, h), 0)
        e = max(6, min(w, h) // 12)
        ImageDraw.Draw(m).rounded_rectangle([e, e, w - e, h - e], e * 2, fill=255)
        im.putalpha(m.filter(ImageFilter.GaussianBlur(e * 0.7)))
        im.info["soft"] = True
        return im
    close = np.abs(rgb - bg).sum(-1) < 60
    lab, _ = ndimage.label(close)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    m = np.isin(lab, list(edge))
    alpha = np.where(m, 0, 255).astype(np.uint8)
    alpha = np.array(Image.fromarray(alpha).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(1.2)))
    a[..., 3] = alpha
    im = Image.fromarray(a.astype(np.uint8))
    bb = im.getbbox()
    return im.crop(bb) if bb else im


SCX, SCY, SCW, SCH = 70, 180, 1152, 800
PX0, PX1 = 1270, 1860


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


def background():
    im = Image.new("RGB", (W, H + 120), (8, 14, 10))
    d = ImageDraw.Draw(im)
    s = 60
    for row in range(-1, (H + 120) // int(s * 0.87) + 2):
        for col in range(-1, W // s + 2):
            x = col * s * 1.5 / 1.0 * 0.66 + (row % 2) * s * 0.5
            y = row * s * 0.87
            pts = [(x + s * 0.48 * math.cos(math.radians(60 * i)), y + s * 0.48 * math.sin(math.radians(60 * i))) for i in range(6)]
            d.polygon(pts, outline=(18, 40, 22))
    yy, xx = np.mgrid[0:H + 120, 0:W]
    r = np.sqrt(((xx - W * 0.4) / W) ** 2 + ((yy - H / 2) / H) ** 2)
    glow = np.clip(1 - r * 1.6, 0, 1)[..., None] * np.array([20, 70, 25])
    a = np.clip(np.asarray(im).astype(float) + glow, 0, 255).astype(np.uint8)
    return Image.fromarray(a)


def screen_frame():
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    g = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(g).rounded_rectangle([SCX - 8, SCY - 8, SCX + SCW + 8, SCY + SCH + 8], 34, outline=GREEN + (255,), width=14)
    g = g.filter(ImageFilter.GaussianBlur(14))
    im.alpha_composite(g)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([SCX - 6, SCY - 6, SCX + SCW + 6, SCY + SCH + 6], 30, outline=GREEN, width=7)
    d.rounded_rectangle([SCX - 16, SCY - 16, SCX + SCW + 16, SCY + SCH + 16], 38, outline=(25, 60, 25), width=4)
    return im


MASK = Image.new("L", (W, H), 0)
ImageDraw.Draw(MASK).rounded_rectangle([SCX, SCY, SCX + SCW, SCY + SCH], 28, fill=255)


def header():
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    sym = omni_symbol(96)
    im.alpha_composite(sym, (60, 40))
    d.text((175, 64), "BEN 10 UZAYLILARI", font=font(46), fill=(255, 255, 255), stroke_width=3, stroke_fill=(0, 0, 0))
    d.text((178, 118), "EN GÜÇLÜDEN EN ZAYIFA", font=font(28), fill=GREEN)
    # channel bug
    av = Image.open("../cn-video/avatar_round.png").convert("RGBA").resize((96, 96), Image.LANCZOS)
    d.rounded_rectangle([W - 440, 48, W - 60, 128], 40, fill=(20, 30, 20, 230), outline=GREEN, width=4)
    d.text((W - 238, 88), "İLGİNÇ KONSEPT", font=font(30), fill=(255, 255, 255), anchor="mm")
    im.alpha_composite(av, (W - 500, 40))
    return im


def scanlines():
    a = np.zeros((H, W, 4), np.uint8)
    a[::3, :, 3] = 14
    yy, xx = np.mgrid[0:H, 0:W]
    r = np.sqrt(((xx - W / 2) / (W / 2)) ** 2 + ((yy - H / 2) / (H / 2)) ** 2)
    a[..., 3] = np.maximum(a[..., 3], np.clip((r - 0.8) * 160, 0, 120).astype(np.uint8))
    return Image.fromarray(a, "RGBA")


def fit_scene(path):
    big = (int(SCW * 1.12), int(SCH * 1.12))
    return ImageOps.fit(Image.open(path).convert("RGB"), big, Image.LANCZOS, centering=(0.5, 0.45))


def slides_for(k):
    if k in MONTAGE:
        out = []
        lists = [GAL.get(x, {}).get("files", []) for x in MONTAGE[k]]
        for i in range(3):
            for l in lists:
                if i < len(l): out.append(l[i])
        n = {"intro": 6, "favs": 6}.get(k, 6)
        if k in ("favs",):
            out = [l[i] for l in lists for i in range(2) if i < len(l)]
        return out[:max(n, 4)] if k != "outro" else out[:6]
    fs = list(GAL.get(k, {}).get("files", []))
    if len(fs) < 3 and k.startswith("ult_"):
        fs += GAL.get(k[4:], {}).get("files", [])[:3 - len(fs)]
    return fs


def panel(seg):
    """Static right-side panel (without the animated power bar)."""
    k, name, power, _, section, rank = seg
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = (PX0 + PX1) // 2
    d.rounded_rectangle([PX0, SCY - 16, PX1, SCY + SCH + 16], 34, fill=(12, 22, 14, 225), outline=(40, 90, 40), width=4)
    if k in TITLES:
        a, b, c = TITLES[k]
        im.alpha_composite(omni_symbol(260), (cx - 130, SCY + 90))
        d.text((cx, SCY + 450), a, font=font(84), fill=GREEN, anchor="mm", stroke_width=4, stroke_fill=(0, 0, 0))
        d.text((cx, SCY + 550), b, font=font(64 if len(b) < 11 else 54), fill=(255, 255, 255), anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
        d.text((cx, SCY + 650), c, font=font(32), fill=(200, 230, 200), anchor="mm")
        return im
    # section tag
    tw = d.textlength(section, font=font(30))
    d.rounded_rectangle([cx - tw / 2 - 26, SCY + 4, cx + tw / 2 + 26, SCY + 54], 25, fill=GREEN)
    d.text((cx, SCY + 29), section, font=font(30), fill=(10, 30, 10), anchor="mm")
    # portrait
    if k in POR:
        p = keyed(POR[k])
        p.thumbnail((500, 430), Image.LANCZOS)
        glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        gx, gy = cx - p.width // 2 + 30, SCY + 80 + (430 - p.height)
        sil = Image.new("RGBA", p.size, GREEN + (0,)); sil.putalpha(p.getchannel("A"))
        glow.alpha_composite(sil, (gx, gy)); glow = glow.filter(ImageFilter.GaussianBlur(18))
        if not p.info.get("soft"):
            im.alpha_composite(glow); im.alpha_composite(glow)
        im.alpha_composite(p, (gx, gy))
    # rank badge
    bx, by = PX0 + 20, SCY + 60
    d.ellipse([bx, by, bx + 130, by + 130], fill=(15, 25, 15), outline=GREEN, width=7)
    d.text((bx + 65, by + 68), f"#{rank}", font=font(58 if rank < 10 else 48), fill=(255, 255, 255), anchor="mm")
    # name
    nm = name.upper()
    sz = 60
    while d.textlength(nm, font=font(sz)) > PX1 - PX0 - 40 and sz > 30: sz -= 2
    if " " in nm and sz < 44:
        a, b = nm.split(" ", 1)
        d.text((cx, SCY + 580), a, font=font(40), fill=GREEN, anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
        d.text((cx, SCY + 630), b, font=font(52), fill=(255, 255, 255), anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
    else:
        d.text((cx, SCY + 600), nm, font=font(sz), fill=(255, 255, 255), anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
    d.text((PX0 + 24, SCY + 715), "GÜÇ", font=font(30), fill=(200, 230, 200), anchor="lm")
    return im


def power_bar(im, power, u):
    d = ImageDraw.Draw(im)
    x0, x1, y0 = PX0 + 110, PX1 - 120, SCY + 695
    d.rounded_rectangle([x0, y0, x1, y0 + 40], 20, fill=(25, 40, 25), outline=(60, 110, 60), width=3)
    v = power * (1 - (1 - min(max(u, 0), 1)) ** 3)
    xf = x0 + (x1 - x0) * v / 100
    if xf > x0 + 24:
        col = (int(255 * (1 - power / 100) + 110 * power / 100), int(80 + 160 * power / 100), 60)
        d.rounded_rectangle([x0 + 4, y0 + 4, xf - 4, y0 + 36], 16, fill=col)
        for sx in range(int(x0) + 30, int(xf) - 10, 36):
            d.line([(sx, y0 + 8), (sx - 10, y0 + 32)], fill=tuple(min(255, c + 40) for c in col), width=5)
    d.text((PX1 - 30, y0 + 20), f"{int(round(v))}", font=font(38), fill=(255, 255, 255), anchor="rm")


def init():
    global BG, FRAME, HEAD, SCAN, SYM
    BG, FRAME, HEAD, SCAN = background(), screen_frame(), header(), scanlines()
    SYM = omni_symbol(600)


def ease(x): return 1 - (1 - min(max(x, 0), 1)) ** 3


def omni_flash(a, t, rng):
    """Green Omnitrix-style transformation burst for the first TR seconds."""
    s = 1 - t / TR
    if s <= 0: return a
    f = a.astype(np.float32)
    green = np.array([140, 255, 90], np.float32)
    f = f * (1 - s * 0.85) + green * s * 0.85
    im = Image.fromarray(np.clip(f, 0, 255).astype(np.uint8)).convert("RGBA")
    rr = int(200 + 1400 * (1 - s))
    ring = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse([W / 2 - rr, H / 2 - rr, W / 2 + rr, H / 2 + rr], outline=(255, 255, 255, int(255 * s)), width=40)
    im.alpha_composite(ring.filter(ImageFilter.GaussianBlur(8)))
    if s > 0.35:
        sz = int(300 + 500 * (1 - s))
        sy = SYM.resize((sz, sz), Image.BILINEAR)
        al = sy.getchannel("A").point(lambda v: int(v * min(1, (s - 0.35) * 3)))
        sy.putalpha(al)
        im.alpha_composite(sy, ((W - sz) // 2, (H - sz) // 2))
    return np.asarray(im.convert("RGB"))


def render_segment(i):
    seg = segs[i]
    k = seg[0]; t0 = seg[3]; t1 = bounds[i + 1]
    out = f"build/seg_{i:02d}.mp4"
    if os.path.exists(out): return out
    rng = np.random.default_rng(i)
    slides = [fit_scene(p) for p in slides_for(k)] or [Image.new("RGB", (int(SCW * 1.12), int(SCH * 1.12)), (10, 30, 10))]
    pan = panel(seg)
    n = int(round(t1 * FPS)) - int(round(t0 * FPS))
    dur = n / FPS
    p = subprocess.Popen(["ffmpeg", "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
                          "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p", out],
                         stdin=subprocess.PIPE)
    intro_off = INTRO if i == 0 else 0.0
    body = dur - intro_off
    per = body / len(slides)
    for f in range(n):
        t = f / FPS
        fr = BG.crop((0, int(t * 12) % 104, W, int(t * 12) % 104 + H)).convert("RGBA")
        if i == 0 and t < intro_off:
            # opening sting: Omnitrix dial spins in, then channel name
            u = ease(t / 1.2)
            sz = int(100 + 560 * u)
            sy = SYM.resize((sz, sz), Image.BILINEAR).rotate(-360 * (1 - u), resample=Image.BILINEAR)
            fr.alpha_composite(sy, ((W - sz) // 2, (H - sz) // 2 - 60))
            d = ImageDraw.Draw(fr)
            if t > 1.3:
                al = int(255 * ease((t - 1.3) / 0.6))
                d.text((W / 2, H / 2 + 330), "İLGİNÇ KONSEPT", font=font(80), fill=(255, 255, 255, al), anchor="mm",
                       stroke_width=4, stroke_fill=(0, 0, 0, al))
                d.text((W / 2, H / 2 + 410), "sunar", font=font(36), fill=GREEN + (al,), anchor="mm")
            fr.alpha_composite(SCAN)
            a = np.asarray(fr.convert("RGB"))
            s = (t - (intro_off - 0.25)) / 0.25
            if s > 0:
                a = np.clip(a * (1 - s) + np.array([140, 255, 90]) * s, 0, 255).astype(np.uint8)
            p.stdin.write(a.tobytes()); continue
        tb = t - intro_off
        si = min(len(slides) - 1, int(tb / per))
        u = (tb - si * per) / per
        sc = slides[si]
        z = 1.0 + 0.10 * (u if si % 2 == 0 else 1 - u)
        cw, ch = int(sc.width / z * 0.9), int(sc.height / z * 0.9)
        ox = int((sc.width - cw) * (0.3 + 0.4 * u)); oy = (sc.height - ch) // 2
        crop = sc.crop((ox, oy, ox + cw, oy + ch)).resize((SCW, SCH), Image.BILINEAR).convert("RGBA")
        fl = max(0.0, 1 - (tb - si * per) / 0.2) if si > 0 else 0.0
        if fl > 0:
            crop = Image.blend(crop, Image.new("RGBA", crop.size, (190, 255, 160, 255)), fl * 0.7)
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0)); layer.paste(crop, (SCX, SCY))
        fr.paste(layer, (0, 0), MASK)
        fr.alpha_composite(FRAME)
        # panel slides in from the right
        pin = ease((tb - 0.1) / 0.5)
        if pin < 1:
            shifted = Image.new("RGBA", (W, H), (0, 0, 0, 0)); shifted.alpha_composite(pan, (int(700 * (1 - pin)), 0))
            fr.alpha_composite(shifted)
        else:
            fr.alpha_composite(pan)
        if seg[2] > 0:
            power_bar(fr, seg[2], (tb - 0.6) / 1.6)
        fr.alpha_composite(HEAD)
        fr.alpha_composite(SCAN)
        a = np.asarray(fr.convert("RGB"))
        if i > 0 or t >= intro_off:
            tt = t if i > 0 else tb
            a = omni_flash(a, tt, rng)
        if t > dur - 0.15:
            s = (t - (dur - 0.15)) / 0.15
            a = np.clip(a * (1 - s * 0.8) + np.array([140, 255, 90]) * s * 0.8, 0, 255).astype(np.uint8)
        p.stdin.write(np.ascontiguousarray(a).tobytes())
    p.stdin.close(); p.wait()
    return out


if __name__ == "__main__":
    os.makedirs("build", exist_ok=True)
    only = [int(x) for x in sys.argv[1:]]
    json.dump({"segs": segs, "end": END, "audio": AUDIO}, open("build/timeline.json", "w"), indent=1, ensure_ascii=False)
    if only == [-1]:
        for s in segs: print(f"{s[3]:7.2f} {s[0]:18s} {s[4]} #{s[5]} {s[2]}")
        print("END", END); sys.exit()
    todo = only or list(range(len(segs)))
    with Pool(os.cpu_count(), initializer=init) as pool:
        for r in pool.imap_unordered(render_segment, todo): print("done", r, flush=True)
