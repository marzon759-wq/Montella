#!/usr/bin/env python3
"""Blood Sea II's blocks and items, painted pixel by pixel: the lighthouse lamp (cold and lit), the oil can, the ship's
radio, the clean water tank, her hair (standing and on the blood), the Leviathan's heart (beating), the flare and
the lighthouse flame; and what the Blood does to the players' skins (four stages, over the skin layout)."""
import json, os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../common/src/main/resources/assets/bloodsea2")
NS = "bloodsea2"
R = np.random.default_rng(5)


def save_png(rel, arr):
    p = os.path.join(A, "textures", rel + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").save(p)


def js(rel, obj):
    p = os.path.join(A, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(obj, open(p, "w"), indent=1)


def noise(h, w, s=1.0):
    return R.standard_normal((h, w)) * s


def rgba(rgb, a=255, h=16, w=16):
    out = np.zeros((h, w, 4))
    out[..., :3] = rgb
    out[..., 3] = a
    return out


# ------------------------------------------------------------------ textures
def lamp(lit):
    t = rgba((40, 36, 30))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            bar = x in (5, 10) or y in (5, 10)
            if edge or bar:
                t[y, x, :3] = (120, 92, 40) if not lit else (200, 160, 70)
            else:
                d = np.hypot(x - 7.5, y - 7.5)
                if lit:
                    k = max(0, 1 - d / 9)
                    t[y, x, :3] = (255, 230 + 25 * k, 150 + 100 * k)
                else:
                    t[y, x, :3] = (70 + d * 2, 80 + d * 2, 82 + d * 2)
                    if (x + y) % 7 == 0:
                        t[y, x, :3] = (130, 140, 145)
    return t


def oil_can():
    t = rgba((0, 0, 0), 0)
    for y in range(16):
        for x in range(16):
            base = np.array([150, 28, 22]) + R.integers(-15, 15)
            if R.random() < 0.18:
                base = np.array([90, 50, 30]) + R.integers(-10, 10)  # rust
            t[y, x] = (*base, 255)
    # the label band
    for x in range(16):
        for y in range(6, 10):
            t[y, x, :3] = (210, 190, 120) if (x % 5) else (60, 40, 20)
    t[0:1, :, :3] = 60
    return t


def radio_tex():
    t = rgba((52, 56, 50))
    t[..., :3] += noise(16, 16, 6)[..., None]
    # the dial and the speaker
    for y in range(3, 8):
        for x in range(2, 9):
            t[y, x, :3] = (200, 170, 90) if y in (3, 7) or x in (2, 8) else (240, 220, 150)
    t[5, 5, :3] = (180, 30, 20)
    for y in range(3, 13):
        for x in range(10, 14):
            t[y, x, :3] = (30, 30, 28) if (x + y) % 2 else (70, 70, 64)
    for x in (3, 6):
        t[10:12, x:x + 2, :3] = (20, 20, 20)
    return t


def tank(top):
    t = rgba((88, 66, 44))
    t[..., :3] += noise(16, 16, 8)[..., None]
    if top:
        for y in range(16):
            for x in range(16):
                if np.hypot(x - 7.5, y - 7.5) < 5.5:
                    t[y, x, :3] = (60, 110, 130)
        return t
    for y in (2, 13):
        t[y, :, :3] = (60, 60, 64)
    t[7:9, 7:9, :3] = (150, 150, 160)
    return t


def hair(mat):
    t = rgba((0, 0, 0), 0)
    for k in range(14):
        x = R.uniform(1, 15)
        for y in range(16):
            xx = int(x + np.sin(y * 0.5 + k) * 1.2)
            if 0 <= xx < 16:
                if mat or y > R.integers(0, 6):
                    c = R.integers(8, 28)
                    t[y, xx] = (c + 18, c, c, 255)
    return t


def heart_frames():
    frames = []
    base = noise(16, 16, 1.0)
    veins = np.zeros((16, 16))
    for k in range(5):
        x, y = R.uniform(0, 16), R.uniform(0, 16)
        for s in range(30):
            ix, iy = int(x) % 16, int(y) % 16
            veins[iy, ix] = 1
            x += R.uniform(-1, 1)
            y += R.uniform(0.2, 1)
    for f, k in enumerate((0.0, 0.6, 1.0, 0.4)):
        t = rgba((0, 0, 0))
        r = 120 + base * 14 + k * 50
        t[..., 0] = r
        t[..., 1] = 14 + base * 4
        t[..., 2] = 22 + base * 4
        t[veins > 0, :3] = (60 + k * 40, 8, 30)
        frames.append(t)
    return np.concatenate(frames, 0)


def flare_item():
    t = rgba((0, 0, 0), 0)
    for i in range(3, 13):
        x, y = i, 15 - i
        for d in (-1, 0, 1):
            if 0 <= x + d < 16:
                t[y, x + d] = (200, 30, 20, 255) if i > 5 else (230, 220, 200, 255)
    t[2:4, 12:14] = (255, 200, 80, 255)
    t[1, 13] = (255, 255, 200, 255)
    return t


def flame_item():
    t = rgba((0, 0, 0), 0)
    # the jar
    for y in range(4, 15):
        for x in range(4, 12):
            if x in (4, 11) or y == 14:
                t[y, x] = (150, 170, 175, 255)
    t[3, 5:11] = (110, 90, 60, 255)
    t[2, 5:11] = (110, 90, 60, 255)
    # the flame inside
    for y in range(6, 14):
        for x in range(5, 11):
            d = abs(x - 7.5) / (1 + (y - 6) * 0.35)
            if d < 1.6:
                k = 1 - d / 1.6
                t[y, x] = (255, 160 + 90 * k, 60 + 150 * k, 255)
    return t


# ------------------------------------------------------------------ what the blood does to a body (64x64 overlays)
HEAD_FACE = (8, 8)


def mutation(n):
    img = np.zeros((64, 64, 4))
    r = np.random.default_rng(300 + n)

    def put(x, y, rgb, a):
        if 0 <= x < 64 and 0 <= y < 64:
            img[y, x, :3] = rgb
            img[y, x, 3] = max(img[y, x, 3], a)

    # 1: red rims round the eyes, a trickle from the nose
    for x in (9, 10, 13, 14):
        put(x, 13, (120, 10, 10), 140)
    put(11, 13, (110, 0, 0), 120)
    put(12, 14, (140, 0, 0), 160)
    # 2: veins up the arms and the neck and face, the eyes red
    if n >= 2:
        regions = [(40, 20, 4, 12), (44, 20, 4, 12), (32, 52, 4, 12), (36, 52, 4, 12), (8, 8, 8, 8), (20, 20, 8, 12)]
        for (x0, y0, w, h) in regions:
            for k in range(3 + n):
                x, y = r.uniform(x0, x0 + w), y0 + h - 1
                while y >= y0:
                    put(int(x), int(y), (70, 0, 10), 200)
                    y -= 1
                    x = min(x0 + w - 1, max(x0, x + r.uniform(-0.7, 0.7)))
        for x in (9, 10, 13, 14):
            put(x, 12, (210, 20, 20), 255)
    # 3: the eyes all red, the mouth wet, gills on the neck, blood down the chin
    if n >= 3:
        for x in (9, 10, 13, 14):
            put(x, 12, (255, 30, 30), 255)
            put(x, 11, (150, 10, 10), 200)
        for x in range(10, 14):
            put(x, 14, (90, 0, 0), 230)
            put(x, 15, (130, 0, 0), 200)
        for y in range(9, 15, 2):
            put(8 + 0, y, (60, 0, 0), 230)
            put(23, y, (60, 0, 0), 230)
        for y in range(20, 24):
            put(22, y, (120, 0, 0), 200)
            put(23, y, (120, 0, 0), 200)
    # 4: the skin itself the colour of the sea
    if n >= 4:
        for y in range(64):
            for x in range(64):
                if img[y, x, 3] < 120:
                    img[y, x, :3] = (90 + r.integers(0, 30), 8, 12)
                    img[y, x, 3] = 120
        for x in (9, 10, 13, 14):
            put(x, 12, (255, 220, 200), 255)
    return img


def main():
    save_png("block/lamp", lamp(False))
    save_png("block/lamp_lit", lamp(True))
    save_png("block/oil_can", oil_can())
    save_png("block/radio", radio_tex())
    save_png("block/water_tank_side", tank(False))
    save_png("block/water_tank_top", tank(True))
    save_png("block/hair", hair(False))
    save_png("block/hair_mat", hair(True))
    save_png("block/heart_flesh", heart_frames())
    json.dump({"animation": {"frametime": 5}}, open(os.path.join(A, "textures/block/heart_flesh.png.mcmeta"), "w"))
    save_png("item/flare", flare_item())
    save_png("item/flame", flame_item())
    for n in range(1, 5):
        save_png(f"entity/mutation_{n}", mutation(n))

    def cube(name, tex=None):
        js(f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{tex or name}"}})

    cube("lamp")
    cube("lamp_lit")
    js("blockstates/lamp.json", {"variants": {"lit=false": {"model": f"{NS}:block/lamp"}, "lit=true": {"model": f"{NS}:block/lamp_lit"}}})
    cube("heart_flesh")
    js("blockstates/heart_flesh.json", {"variants": {"": {"model": f"{NS}:block/heart_flesh"}}})
    js("models/block/water_tank.json", {"parent": "minecraft:block/cube_column", "textures": {"end": f"{NS}:block/water_tank_top", "side": f"{NS}:block/water_tank_side"}})
    js("blockstates/water_tank.json", {"variants": {"": {"model": f"{NS}:block/water_tank"}}})

    def boxmodel(name, tex, frm, to, extra=()):
        faces = {f: {"texture": "#t"} for f in ("north", "south", "east", "west", "up", "down")}
        els = [{"from": frm, "to": to, "faces": faces}] + list(extra)
        js(f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"t": f"{NS}:block/{tex}", "particle": f"{NS}:block/{tex}"}, "elements": els})
        js(f"blockstates/{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})

    faces = {f: {"texture": "#t"} for f in ("north", "south", "east", "west", "up", "down")}
    boxmodel("oil_can", "oil_can", [4, 0, 4], [12, 12, 12],
             [{"from": [9, 12, 6], "to": [11, 15, 8], "faces": faces}, {"from": [5, 12, 7], "to": [8, 13, 9], "faces": faces}])
    boxmodel("radio", "radio", [2, 0, 4], [14, 9, 12], [{"from": [11, 9, 9], "to": [12, 15, 10], "faces": faces}])
    js("models/block/hair.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{NS}:block/hair"}})
    js("blockstates/hair.json", {"variants": {"": {"model": f"{NS}:block/hair"}}})
    js("models/block/hair_mat.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                      "textures": {"t": f"{NS}:block/hair_mat", "particle": f"{NS}:block/hair_mat"},
                                      "elements": [{"from": [0, 0.25, 0], "to": [16, 0.25, 16], "faces": {"up": {"texture": "#t"}, "down": {"texture": "#t"}}}]})
    js("blockstates/hair_mat.json", {"variants": {"": {"model": f"{NS}:block/hair_mat"}}})
    for b in ("lamp", "oil_can", "radio", "water_tank", "heart_flesh"):
        js(f"models/item/{b}.json", {"parent": f"{NS}:block/{b}"})
    for b in ("hair", "hair_mat"):
        js(f"models/item/{b}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:block/{b}"}})
    for i in ("flare", "flame"):
        js(f"models/item/{i}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{i}"}})
    # the first game's blocks no longer in this one
    for old in ("home_door", "maw_core", "mirage_grass", "mirage_leaves", "mirage_log", "mirage_sand", "phantom_wall"):
        for rel in (f"blockstates/{old}.json", f"models/block/{old}.json", f"models/item/{old}.json"):
            p = os.path.join(A, rel)
            if os.path.exists(p):
                os.remove(p)
    print("ok")


if __name__ == "__main__":
    main()
