"""Showcase pictures for Cursed Dice (images/): the dice drawn from the same textures the game uses.
Run after build_packs.py (it reads out/RP)."""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
sys.path.insert(0, HERE)
from lang import STRINGS  # noqa: E402

RP = os.path.join(ROOT, "out", "RP")
DST = os.path.join(ROOT, "images")
S = 4
FONT_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONT_R = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"


def strip(s):
    out, skip = [], False
    for ch in s:
        if skip:
            skip = False
            continue
        if ch == "§":
            skip = True
            continue
        out.append(ch)
    return "".join(out)


def coeffs(dst, src):
    """perspective coefficients that map output points dst to input points src"""
    m = []
    for (x, y), (u, v) in zip(dst, src):
        m.append([x, y, 1, 0, 0, 0, -u * x, -u * y])
        m.append([0, 0, 0, x, y, 1, -v * x, -v * y])
    A = np.array(m, float)
    b = np.array([c for p in src for c in p], float)
    return np.linalg.solve(A, b)


def face(atlas, i, n=None):
    T = 8 * S
    f = atlas.crop((i * T, 0, (i + 1) * T, T)).copy()
    if n:
        u, v = ((n - 1) % 8) * 8 * S, (8 + ((n - 1) // 8) * 8) * S
        f.alpha_composite(atlas.crop((u, v, u + T, v + T)))
    return f


def shade(img, k):
    a = np.array(img).astype(np.float32)
    a[..., :3] *= k
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def iso_die(kind, n, size, tilt=0.5):
    """the die seen from above and to the side, its number on top, size = edge length in pixels"""
    atlas = Image.open(os.path.join(RP, "textures", "entity", "zar", f"{kind}.png")).convert("RGBA")
    ss = 2
    s = size * ss
    W = int(s * 2.6) + 8
    out = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    ex = np.array([0.866 * s, tilt * s])
    ez = np.array([-0.866 * s, tilt * s])
    ey = np.array([0, -s])
    C = np.array([W / 2, W / 2])

    def P(x, y, z):
        return tuple(C + x * ex + z * ez + y * ey)
    T = 8 * S
    quads = [
        # (texture, corners for texture (0,0) (T,0) (T,T) (0,T)), brightness
        (face(atlas, 4, n), [P(0, 1, 1), P(0, 1, 0), P(1, 1, 0), P(1, 1, 1)], 1.0),
        (face(atlas, 2), [P(1, 1, 1), P(1, 1, 0), P(1, 0, 0), P(1, 0, 1)], 0.78),
        (face(atlas, 1), [P(0, 1, 1), P(1, 1, 1), P(1, 0, 1), P(0, 0, 1)], 0.6),
    ]
    # shift so the cube sits in the image: the top corner P(0,1,0) is the highest point
    for tex, pts, k in quads:
        c = coeffs(pts, [(0, 0), (T, 0), (T, T), (0, T)])
        warped = shade(tex, k).transform((W, W), Image.PERSPECTIVE, tuple(c), Image.NEAREST)
        mask = Image.new("L", (W, W), 0)
        ImageDraw.Draw(mask).polygon(pts, fill=255)
        layer = Image.new("RGBA", (W, W), (0, 0, 0, 0))
        layer.paste(warped, (0, 0), mask)
        out.alpha_composite(layer)
    out = out.resize((W // ss, W // ss), Image.LANCZOS)
    return out.crop(out.getbbox())


def upper(s, lang):
    if lang == "tr":
        s = s.replace("i", "İ").replace("ı", "I")
    return s.upper()


def cap(s, lang):
    return upper(s[:1], lang) + s[1:]


def background(w, h, c1=(58, 14, 74), c2=(10, 4, 16)):
    yy, xx = np.mgrid[0:h, 0:w]
    r = np.sqrt(((xx - w / 2) / (w / 2)) ** 2 + ((yy - h * 0.45) / (h / 1.4)) ** 2)
    r = np.clip(r, 0, 1)[..., None]
    a = np.array(c1) * (1 - r) + np.array(c2) * r
    noise = np.random.default_rng(1).normal(0, 3, (h, w, 1))
    img = Image.fromarray(np.clip(a + noise, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    # a few drifting sparks
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(4)
    for _ in range(90):
        x, y = rng.integers(0, w), rng.integers(0, h)
        s = rng.integers(1, 4)
        d.rectangle([x, y, x + s, y + s], fill=(255, 200, 255, int(rng.integers(40, 140))))
    return img


def glow_text(img, xy, text, size, fill, glow, anchor="mm", font=FONT_B, stroke=4):
    f = ImageFont.truetype(font, size)
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).text(xy, text, font=f, fill=glow, anchor=anchor, stroke_width=stroke + 6, stroke_fill=glow)
    img.alpha_composite(layer.filter(ImageFilter.GaussianBlur(14)))
    ImageDraw.Draw(img).text(xy, text, font=f, fill=fill, anchor=anchor, stroke_width=stroke, stroke_fill=(20, 6, 26))


def put_die(img, die, cx, cy):
    sh = Image.new("RGBA", img.size, (0, 0, 0, 0))
    w, h = die.size
    ImageDraw.Draw(sh).ellipse([cx - w * 0.45, cy + h * 0.42, cx + w * 0.45, cy + h * 0.58], fill=(0, 0, 0, 150))
    img.alpha_composite(sh.filter(ImageFilter.GaussianBlur(12)))
    img.alpha_composite(die, (int(cx - w / 2), int(cy - h / 2)))


def halo(img, cx, cy, r, col):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
    img.alpha_composite(layer.filter(ImageFilter.GaussianBlur(r * 0.45)))


def cover(lang):
    W, H = 1280, 720
    img = background(W, H)
    halo(img, 300, 430, 150, (150, 60, 220, 90))
    halo(img, 640, 400, 190, (255, 60, 80, 70))
    halo(img, 980, 430, 150, (255, 200, 60, 90))
    put_die(img, iso_die("black", 1, 150), 300, 440)
    put_die(img, iso_die("cursed", 13, 200), 640, 400)
    put_die(img, iso_die("golden", 20, 150), 980, 440)
    title = upper(strip(STRINGS["pack.name"][lang]), lang)
    glow_text(img, (W / 2, 110), title, 92, (240, 210, 255), (170, 60, 255, 200))
    glow_text(img, (W / 2, 655), strip(STRINGS["pack.description"][lang]), 30, (235, 225, 245), (0, 0, 0, 0), stroke=2,
              font=FONT_R)
    return img.convert("RGB")


def outcome_tiers():
    import re
    src = open(os.path.join(ROOT, "src", "outcomes.ts"), encoding="utf-8").read()
    return re.findall(r'def\("([a-z]+)", "([a-z]+)"', src)


TIER_NAMES = {"fail": "zar.tier.fail", "bad": "zar.tier.bad", "odd": "zar.tier.odd", "good": "zar.tier.good",
              "great": "zar.tier.great", "crit": "zar.tier.crit"}
TIER_COLS = {"fail": (255, 70, 70), "bad": (255, 130, 120), "odd": (110, 220, 255), "good": (120, 240, 140),
             "great": (255, 240, 110), "crit": (255, 200, 50)}


def outcome_table(lang):
    items = outcome_tiers()
    W = 1280
    # three columns; each tier is a block of a header and its names
    groups = [(t, [i for i, tt in items if tt == t]) for t in TIER_NAMES]
    cols = [[groups[0], groups[1]], [groups[2], groups[5]], [groups[3], groups[4]]]
    H = 180 + max(sum(70 + len(g[1]) * 40 for g in c) for c in cols) + 30
    img = background(W, H)
    title = upper({"tr": "60 sonuç", "en": "60 outcomes"}[lang].replace("60", str(len(items))), lang)
    glow_text(img, (W / 2, 80), title, 64, (240, 210, 255), (170, 60, 255, 200))
    d = ImageDraw.Draw(img)
    fh = ImageFont.truetype(FONT_B, 28)
    fn = ImageFont.truetype(FONT_R, 24)
    for ci, col in enumerate(cols):
        x = 50 + ci * 410
        y = 170
        for t, ids in col:
            c = TIER_COLS[t]
            d.rounded_rectangle([x, y, x + 380, y + 50 + len(ids) * 40], 14, fill=(20, 8, 28, 210), outline=c + (140,), width=2)
            d.text((x + 18, y + 10), strip(STRINGS[TIER_NAMES[t]][lang]), font=fh, fill=c)
            for k, oid in enumerate(ids):
                d.text((x + 26, y + 56 + k * 40), "✦  " + strip(STRINGS[f"zar.o.{oid}.name"][lang]), font=fn, fill=(232, 224, 240))
            y += 70 + len(ids) * 40
    return img.convert("RGB")


def dice_lineup(lang):
    W, H = 1280, 720
    img = background(W, H, (30, 16, 44), (8, 4, 12))
    names = [("cursed", 7, "lanetli_zar", (230, 120, 255)), ("golden", 18, "altin_zar", (255, 210, 60)),
             ("black", 20, "kara_zar", (190, 120, 255))]
    descs = ["zar.book.d.cursed", "zar.book.d.golden", "zar.book.d.black"]
    fd = ImageFont.truetype(FONT_R, 21)
    d = ImageDraw.Draw(img)
    for i, (kind, n, item, col) in enumerate(names):
        cx = 230 + i * 410
        halo(img, cx, 260, 120, col + (70,))
        put_die(img, iso_die(kind, n, 140), cx, 260)
        glow_text(img, (cx, 430), strip(STRINGS[f"item.zar.{item}"][lang]), 40, col, (0, 0, 0, 0), stroke=3)
        text = cap(strip(STRINGS[descs[i]][lang]).split(":", 1)[1].strip(), lang)
        words, lines, cur = text.split(), [], ""
        for w in words:
            if d.textlength(cur + " " + w, font=fd) > 330:
                lines.append(cur)
                cur = w
            else:
                cur = (cur + " " + w).strip()
        lines.append(cur)
        for k, line in enumerate(lines):
            d.text((cx, 480 + k * 30), line, font=fd, fill=(225, 215, 235), anchor="mm")
    charm = Image.open(os.path.join(RP, "textures", "items", "zar_tilsim.png")).convert("RGBA").resize((64, 64), Image.NEAREST)
    img.alpha_composite(charm, (W // 2 - 300, 610))
    t = strip(STRINGS["zar.book.d.charm"][lang])
    d.text((W // 2 - 220, 642), t, font=ImageFont.truetype(FONT_R, 22), fill=(150, 240, 160), anchor="lm")
    return img.convert("RGB")


def main():
    os.makedirs(DST, exist_ok=True)
    for lang in ("tr", "en"):
        cover(lang).save(os.path.join(DST, f"kapak_{lang}.png"))
        outcome_table(lang).save(os.path.join(DST, f"sonuclar_{lang}.png"))
        dice_lineup(lang).save(os.path.join(DST, f"zarlar_{lang}.png"))
    print("images in", DST, sorted(os.listdir(DST)))


if __name__ == "__main__":
    main()
