#!/usr/bin/env python3
"""Generates every texture of Shadow Pet (deterministic: same output every run).

  python3 tools/gen_textures.py

Writes into common/src/main/resources/assets/shadowpet/textures/entity/ and the mod logo.
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common/src/main/resources")
OUT = os.path.join(RES, "assets/shadowpet/textures/entity")
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(1337)

# player skin layout (64x64): (u, v, w, h, d) of each base box
BOXES = {
    "head": (0, 0, 8, 8, 8),
    "body": (16, 16, 8, 12, 4),
    "rarm": (40, 16, 4, 12, 4),
    "rleg": (0, 16, 4, 12, 4),
    "larm": (32, 48, 4, 12, 4),
    "lleg": (16, 48, 4, 12, 4),
}


def faces(u, v, w, h, d):
    """the six faces of a box in a Minecraft texture: name -> (x0, y0, x1, y1)"""
    return {
        "top": (u + d, v, u + d + w, v + d),
        "bottom": (u + d + w, v, u + d + 2 * w, v + d),
        "right": (u, v + d, u + d, v + d + h),
        "front": (u + d, v + d, u + d + w, v + d + h),
        "left": (u + d + w, v + d, u + 2 * d + w, v + d + h),
        "back": (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


def noise(n, octaves=4, seed=0):
    r = np.random.default_rng(seed)
    out = np.zeros((n, n))
    amp, tot = 1.0, 0.0
    for o in range(octaves):
        s = 2 ** (o + 2)
        g = r.random((s + 1, s + 1))
        g[-1, :] = g[0, :]
        g[:, -1] = g[:, 0]
        img = Image.fromarray((g * 255).astype(np.uint8)).resize((n + n // s, n + n // s), Image.BICUBIC)
        a = np.asarray(img, dtype=float)[:n, :n] / 255.0
        out += a * amp
        tot += amp
        amp *= 0.5
    return out / tot


def body():
    img = np.zeros((64, 64, 4), dtype=np.uint8)
    n = noise(64, 4, 7)
    for name, (u, v, w, h, d) in BOXES.items():
        for fname, (x0, y0, x1, y1) in faces(u, v, w, h, d).items():
            for y in range(y0, y1):
                for x in range(x0, x1):
                    edge = x in (x0, x1 - 1) or y in (y0, y1 - 1)
                    val = 150 + 60 * n[y, x] + (45 if edge else 0)
                    a = 238
                    if name in ("rleg", "lleg") and fname not in ("top", "bottom"):
                        # the feet dissolve into wisps
                        k = y - y0
                        a = [238, 238, 238, 238, 236, 232, 226, 210, 190, 150, 105, 60][min(k, 11)]
                        if k >= 9 and (x + k) % 3 == 0:
                            a = max(20, a - 50)
                    if name in ("rleg", "lleg") and fname == "bottom":
                        a = 40
                    if name in ("rarm", "larm") and fname not in ("top", "bottom") and y - y0 >= 10:
                        a = 200
                    img[y, x] = (min(255, int(val)), min(255, int(val)), min(255, int(val * 1.05)), a)
    Image.fromarray(img, "RGBA").save(os.path.join(OUT, "shadow_body.png"))


def put(img, x, y, v):
    img[y, x] = (v, v, v, 255)


def glow(stage):
    img = np.zeros((64, 64, 4), dtype=np.uint8)
    hx, hy = 8, 8  # head front
    if stage == 1:
        for x in (1, 2, 5, 6):
            put(img, hx + x, hy + 4, 235)
    elif stage == 2:
        for x in (1, 2, 5, 6):
            put(img, hx + x, hy + 4, 255)
        put(img, hx + 1, hy + 5, 90)
        put(img, hx + 6, hy + 5, 90)
        # faint veins down the chest and arms
        bx, by = 20, 20
        for y in range(1, 11):
            put(img, bx + 3 + (y // 4) % 2, by + y, 38 + (y % 3) * 6)
        for (ax, ay) in ((44, 20), (36, 52)):
            for y in range(3, 10):
                put(img, ax + 1 + (y // 3) % 2, ay + y, 30)
    else:
        for x in (1, 2, 5, 6):
            put(img, hx + x, hy + 4, 255)
            put(img, hx + x, hy + 3, 110)
        put(img, hx + 2, hy + 5, 120)
        put(img, hx + 5, hy + 5, 120)
    Image.fromarray(img, "RGBA").save(os.path.join(OUT, f"shadow_glow_{stage}.png"))


def runes():
    img = np.zeros((64, 64, 4), dtype=np.uint8)
    # a third eye on the forehead
    put(img, 11, 9, 200)
    put(img, 12, 9, 200)
    # a sigil on the chest
    cx, cy = 23, 24
    for (dx, dy) in ((0, -2), (1, -1), (2, 0), (1, 1), (0, 2), (-1, 1), (-2, 0), (-1, -1)):
        x = cx + dx + (1 if dx > 0 else 0)
        put(img, x, cy + dy, 210)
    put(img, 23, 24, 255)
    put(img, 24, 24, 255)
    for y in range(27, 31):
        put(img, 23 + (y % 2), y, 120)
    # bands on the arms and legs, all round
    for name, row, val in (("rarm", 7, 190), ("larm", 7, 190), ("rleg", 5, 140), ("lleg", 5, 140)):
        u, v, w, h, d = BOXES[name]
        for fname in ("front", "right", "left", "back"):
            x0, y0, x1, y1 = faces(u, v, w, h, d)[fname]
            for x in range(x0, x1):
                if (x - x0) % 2 == 0 or name in ("rarm", "larm"):
                    put(img, x, y0 + row, val)
    # a line down the back
    bx0, by0, bx1, by1 = faces(*BOXES["body"])["back"]
    for y in range(by0 + 1, by1 - 1):
        if y % 3:
            put(img, (bx0 + bx1) // 2, y, 120)
    Image.fromarray(img, "RGBA").save(os.path.join(OUT, "shadow_runes.png"))


def aura():
    n = noise(64, 5, 21)
    m = noise(64, 3, 99)
    v = np.clip((n * 0.7 + m * 0.6 - 0.45) * 2.4, 0, 1) ** 1.6
    a = (v * 255).astype(np.uint8)
    img = np.stack([a, a, a, np.full_like(a, 255)], axis=-1)
    Image.fromarray(img, "RGBA").save(os.path.join(OUT, "shadow_aura.png"))


def shard():
    img = Image.new("RGBA", (16, 16), (255, 255, 255, 255))
    img.save(os.path.join(OUT, "shadow_shard.png"))


def logo():
    S = 512
    bg = np.zeros((S, S, 3))
    yy, xx = np.mgrid[0:S, 0:S] / S
    bg[..., 0] = 0.10 + 0.20 * (1 - yy)
    bg[..., 1] = 0.06 + 0.10 * (1 - yy)
    bg[..., 2] = 0.16 + 0.30 * (1 - yy)
    img = Image.fromarray((bg * 255).astype(np.uint8), "RGB").convert("RGBA")
    d = ImageDraw.Draw(img)
    # the owner, lit, on the left; the shadow standing up beside them
    def figure(ox, oy, s, col):
        d.rectangle([ox - 4 * s, oy - 32 * s, ox + 4 * s, oy - 24 * s], fill=col)
        d.rectangle([ox - 4 * s, oy - 24 * s, ox + 4 * s, oy - 12 * s], fill=col)
        d.rectangle([ox - 8 * s, oy - 24 * s, ox - 4 * s, oy - 12 * s], fill=col)
        d.rectangle([ox + 4 * s, oy - 24 * s, ox + 8 * s, oy - 12 * s], fill=col)
        d.rectangle([ox - 4 * s, oy - 12 * s, ox, oy], fill=col)
        d.rectangle([ox, oy - 12 * s, ox + 4 * s, oy], fill=col)
    ground = 430
    d.rectangle([0, ground, S, S], fill=(24, 18, 34, 255))
    # cast shadow on the ground, rising into the standing shadow
    d.polygon([(150, ground), (190, ground), (330, ground + 50), (300, ground + 60)], fill=(8, 6, 12, 255))
    figure(170, ground, 9, (150, 140, 175, 255))
    glow_l = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_l)
    gd.ellipse([250, 120, 470, 460], fill=(140, 80, 220, 90))
    glow_l = glow_l.filter(ImageFilter.GaussianBlur(40))
    img = Image.alpha_composite(img, glow_l)
    d = ImageDraw.Draw(img)
    figure(360, ground + 10, 10, (10, 8, 16, 255))
    # eyes
    for ex in (340, 368):
        d.rectangle([ex, 162, ex + 14, 168], fill=(205, 175, 255, 255))
    img = img.resize((256, 256), Image.LANCZOS)
    img.save(os.path.join(RES, "shadowpet_logo.png"))


if __name__ == "__main__":
    body()
    for s in (1, 2, 3):
        glow(s)
    runes()
    aura()
    shard()
    logo()
    print("textures written to", OUT)
