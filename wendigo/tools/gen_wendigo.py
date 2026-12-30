#!/usr/bin/env python3
"""The Wendigo, built the Minecraft way: hand-placed boxes and bars, a pixel-art texture, one pixel per texel.

Too tall, too thin: a deer's skull for a head, a crown of antlers hung with dead moss, ribs you can count, a sunken belly,
arms that hang past its knees and end in long jointed fingers with black claws, fur at the shoulders, wrists and shins.
Two pinpricks of white light deep in the sockets.

Model pixels, y up, front = -z. Feet on y = 0, top of the skull y = 56, antlers to about y = 72 (3.5 blocks to the skull).
Writes geo/wendigo.geo.json, textures/entity/wendigo.png and textures/entity/wendigo_glowmask.png."""
import os
import numpy as np
from PIL import Image
from mckit import Model
import hdpaint
RES = 4

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources", "assets", "wendigo")
SKIN, BONE, FUR, CLAW, TOOTH, MOSS, HOLE, DARK, EYE, BLOOD, FLESH = range(1, 12)
EYE_L, EYE_R = np.array([2.0, 52.35, -2.85]), np.array([-2.0, 52.35, -2.85])


def h(x, y, z, seed=0):
    """a hash per texel, 0..1: the grain of a pixel-art texture"""
    v = np.sin(np.floor(x * 1.0001) * 12.9898 + np.floor(y * 1.0001) * 78.233 + np.floor(z * 1.0001) * 37.719 + seed * 4.123) * 43758.5453
    return v - np.floor(v)


def hexc(s):
    s = s.lstrip("#")
    return np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)], float)


def pal(v, cols):
    """pick from a palette by v in 0..1 (no blending: pixel art)"""
    cols = np.array([hexc(c) for c in cols])
    i = np.clip((np.asarray(v) * len(cols)).astype(int), 0, len(cols) - 1)
    return cols[i]


PALS = {
    SKIN: ["#140f0c", "#19130f", "#1e1712", "#241b15", "#2b2119"],
    BONE: ["#9a8f78", "#b2a78e", "#c4b9a0", "#d3c9b0", "#e0d7c0"],
    FUR: ["#0d0907", "#140e0a", "#1b130d", "#231910", "#2d2014", "#382818"],
    CLAW: ["#060606", "#0e0d0b", "#181512"],
    TOOTH: ["#9c8c64", "#bcae86", "#d2c69e"],
    MOSS: ["#121813", "#1b231d", "#253027", "#323d33"],
    HOLE: ["#020203", "#050506"],
    DARK: ["#0a0a0d", "#101014"],
    EYE: ["#ffd04a"],
    BLOOD: ["#240303", "#360505", "#4a0808", "#5e0b0b", "#721110"],
    FLESH: ["#3e0f0f", "#561717", "#6e211e", "#853028", "#9a3e33"],
}
GORE = ["#2a0404", "#3e0606", "#540a0a", "#6a100e"]
LIGHT = {"up": 1.18, "north": 1.0, "south": 0.82, "west": 0.92, "east": 0.92, "down": 0.62}
RING = (hexc("#7d93b8") * 0.6).astype(int)


def paint(mat, P, N, LU, LV, n, face, tag):
    x, y, z = P[:, 0], P[:, 1], P[:, 2]
    g = h(x * 2, y * 2, z * 2, mat)
    g2 = h(x * 2 + 0.5, y * 0.7, z * 2 + 0.5, mat + 9)     # streaks: fur and moss hang in vertical runs
    v = g * 0.75 + 0.25 * g2 if mat in (FUR, MOSS) else g
    col = pal(v, PALS[mat])
    if mat == FUR:
        # grizzled: grey-brown guard hairs through the dark undercoat, more on the lighter clumps
        gz = (h(np.floor(x * 2), np.floor(y * 0.7), np.floor(z * 2), 61) > (0.78 if tag == "warm" else 0.9))
        col = np.where(gz[:, None], pal(h(x * 3, y, z * 3, 62), ["#3a2616", "#47301c", "#573a22"]), col)
        if tag == "warm":
            col = col * np.array([1.25, 1.05, 0.85]) + np.array([8, 3, 0])
        if tag == "dark":
            col = col * 0.75
    if mat == BONE:
        # cracks: dark pixels; a brown stain toward the teeth and the nose
        crack = h(np.floor(x * 2), np.floor(y * 2), np.floor(z * 2), 31) > 0.93
        col = np.where(crack[:, None], hexc("#3a3024"), col)
        stain = (y < 51.2) & (z < -3)
        col = np.where(stain[:, None], col * np.array([0.6, 0.56, 0.5]), col)
    if mat == SKIN:
        # frostbite: grey-blue blotches; the ribs and the bones under the skin catch the light
        frost = h(np.floor(x / 3), np.floor(y / 3), np.floor(z / 3), 17) > 0.93
        col = np.where(frost[:, None], hexc("#2c2a2c"), col)
        if tag == "rib":
            col = col * 1.55 + 6
        if tag == "belly":
            col = col * 0.7
    if tag == "deep":
        col = col * 0.45
    if tag == "socket":
        col = np.where((h(x * 3, y * 3, z * 3, 51) > 0.6)[:, None], hexc("#2c0505"), hexc("#030304"))
    # ---------------------------------------------------------------- blood
    bl = np.zeros(len(x), bool)
    if mat == SKIN and tag in (None, "rib") :
        # it has fed: runs of blood from the mouth down the throat and the chest, column by column
        c = h(np.floor(x * 2), 7, np.floor(z * 2), 41)
        bl |= (z < -1.3) & (np.abs(x) < 4.6) & (y > 37) & (y > 47.5 - (c - 0.45) * 16) & (c > 0.45)
    if tag == "hand":
        # soaked to the wrist, darker toward the claws
        bl |= h(x * 2, y * 2, z * 2, 43) > 1.0 - np.clip((19.5 - y) / 9.0, 0, 1) * 1.1
    if tag == "foot":
        bl |= h(x * 2, y * 2, z * 2, 47) > 0.55 + y * 0.12
    if mat == TOOTH:
        bl |= h(x * 3, y * 3, z * 3, 44) > 0.45
    if mat == CLAW:
        bl |= h(x * 3, y * 3, z * 3, 45) > 0.35
    if mat == BONE and tag != "antler":
        # the muzzle and the jaw red with it; tears of blood under each socket
        bl |= (y < 51.0) & (z < -3.2) & (h(x * 2, y * 2, z * 2, 46) > 0.5)
        bl |= (np.abs(np.abs(x) - 2.0) < 0.6) & (y < 51.4) & (y > 49.6) & (z < -2.6) & (h(np.floor(x * 2), 1, 1, 48) > 0.25)
    if mat == BONE and tag == "antler":
        col = col * np.array([0.62, 0.5, 0.38])                                      # old antler, dark as bark against the white skull
        bl |= h(x * 2, y * 2, z * 2, 49) > 0.94
    if bl.any():
        col = np.where(bl[:, None], pal(h(x * 3, y * 3, z * 3, 42), GORE), col)
    col = col * LIGHT[face]
    # a darker rim round every face of a bigger box: the crisp edges of a Minecraft model
    nu, nv = n
    if nu >= 3 and nv >= 3 and tag != "socket":
        edge = (LU < 1 / nu) | (LU > 1 - 1 / nu) | (LV < 1 / nv) | (LV > 1 - 1 / nv)
        col = np.where(edge[:, None], col * 0.8, col)
    # snow settled on what faces up: shoulders, antlers, skull, collar
    if face == "up" and mat in (SKIN, BONE, FUR, MOSS) and tag != "socket":
        snow = (h(x * 2, 3, z * 2, 77) > 0.45) & ~bl & (tag not in ("hand", "foot"))
        col = np.where(snow[:, None], pal(h(x * 2, 5, z * 2, 78), ["#aab4c0", "#c6ced8", "#dfe5ec"]), col)
    if mat == BLOOD:
        # wet: a lit pixel here and there
        wet = h(x * 3, y * 3, z * 3, 50) > 0.9
        col = np.where(wet[:, None], hexc("#8e1c16"), col)
    if mat == EYE:
        col = np.full_like(col, hexc("#ffd04a"))
    return col


STRANDS = {}


def fur(m, rng, bone, a, b, r, n, length=(1.6, 3.6), thick=(0.8, 1.2), out=0.7, down=1.0, rz=None, skip=None, s_rng=(0, 1)):
    """hair growing out of the surface round the line a -> b (radius r, or an ellipse r x rz), hanging down. Not boxes:
    each tuft is a strand the game draws itself (client/Fur.java), so it bends, sways and streams back when it runs."""
    a, b = np.array(a, float), np.array(b, float)
    ax = b - a
    L = np.linalg.norm(ax)
    ax /= L
    u = np.cross(ax, [0, 0, 1.0]) if abs(ax[2]) < 0.9 else np.cross(ax, [1.0, 0, 0])
    u /= np.linalg.norm(u)
    v = np.cross(ax, u)
    rz = r if rz is None else rz
    out_ = STRANDS.setdefault(bone, [])
    for _ in range(int(n * 6)):
        s_ = rng.uniform(*s_rng)
        th = rng.uniform(0, 2 * np.pi)
        rad = np.cos(th) * u + np.sin(th) * v
        if skip is not None and skip(rad, s_):
            continue
        sc = np.cos(th) * r * u + np.sin(th) * rz * v
        base = a + ax * s_ * L + sc * 0.78
        d = rad * out * 0.6 + np.array([rng.uniform(-0.15, 0.15), -down, rng.uniform(-0.15, 0.15)])
        d /= np.linalg.norm(d)
        ln = rng.uniform(*length) * rng.uniform(1.0, 1.5)
        w = rng.uniform(*thick) * 0.55
        shade = rng.choice([0, 0, 0, 1, 2], p=[0.25, 0.25, 0.2, 0.18, 0.12])          # 0 brown, 1 grizzled, 2 warm
        out_.append([round(float(c), 3) for c in (*base, *rad, *d)] + [round(float(ln), 2), round(float(w), 2), int(shade),
                                                                     round(float(rng.uniform(0, 6.283)), 2)])


def write_strands():
    import json
    p = os.path.join(A, "fur", "wendigo.json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w") as f:
        json.dump(STRANDS, f, separators=(",", ":"))
    # the hair card: a tuft of tapering hairs, white (the game tints it root to tip), alpha between them
    W, H = 32, 128
    img = np.zeros((H, W, 4), np.uint8)
    rng = np.random.default_rng(5)
    for _ in range(26):
        x0 = rng.uniform(3, W - 3)
        ln = rng.uniform(0.6, 1.0) * H
        lean = rng.uniform(-6, 6)
        wid = rng.uniform(1.2, 2.6)
        val = rng.uniform(150, 255)
        for yy in range(int(ln)):
            t = yy / ln
            xc = x0 + lean * t * t
            ww = wid * (1 - t * 0.85)
            for xx in range(int(xc - ww - 1), int(xc + ww + 2)):
                if 0 <= xx < W:
                    a = np.clip(ww + 0.5 - abs(xx + 0.5 - xc), 0, 1)
                    if a > 0:
                        v = val * (0.85 + 0.15 * np.sin(yy * 0.9 + x0))
                        img[yy, xx, :3] = np.maximum(img[yy, xx, :3], int(v))
                        img[yy, xx, 3] = max(img[yy, xx, 3], int(a * 255))
    img[:6, :, :3] = np.maximum(img[:6, :, :3], 120)
    img[:6, :, 3] = 255                                                                  # a solid root so the tuft sits in the coat
    Image.fromarray(img, "RGBA").save(os.path.join(A, "textures", "entity", "wendigo_fur.png"))
    print("fur strands", sum(len(v) for v in STRANDS.values()), "on", len(STRANDS), "bones")


def LEG(sx):
    """hip, stifle, hock, fetlock of a deer's hind leg"""
    return (np.array([sx * 2.8, 29.5, 0.8]), np.array([sx * 3.0, 21.0, -3.6]), np.array([sx * 3.0, 11.5, 5.4]),
            np.array([sx * 2.9, 2.0, 1.4]))


def wendigo():
    m = Model("wendigo", hdpaint.paint, res=RES, tex_width=1024)
    rng = np.random.default_rng(1913)

    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 30, 0.5), "root")
    m.bone("waist", (0, 32, 0.5), "body")
    m.bone("chest", (0, 38, 0.5), "waist")
    m.bone("collar", (0, 46, 0.5), "chest")
    m.bone("neck", (0, 46, 0.5), "chest")
    m.bone("head", (0, 50, -0.5), "neck")
    m.bone("jaw", (0, 50.5, -1.5), "head")
    m.bone("antler_l", (2.2, 55, 0), "head")
    m.bone("antler_r", (-2.2, 55, 0), "head")

    # ------------------------------------------------------------------ pelvis, waist, ribcage
    m.box("body", (-3, 27.5, -1.5), (6, 4.5, 4), SKIN)
    for sx in (1, -1):
        m.cbox("body", (sx * 3.1, 30.2, -1.2), (1.2, 1.6, 1.6), SKIN)                     # hip bones jutting
    m.box("waist", (-2, 31.5, -0.5), (4, 7, 3), SKIN, tag="belly")                        # a waist you could ring with a hand
    m.box("waist", (-2.5, 31.5, 0.5), (5, 7, 2.5), SKIN)
    for k in range(5):
        m.cbox("waist", (0, 32.2 + k * 1.4, 3.2), (1.3, 0.9, 1.0), BONE)                    # the spine, through the skin
    m.box("waist", (0.3, 33.0, -0.75), (1.7, 3.2, 0.35), FLESH)                          # a wound in the belly, gnawed
    m.box("waist", (0.7, 33.6, -0.85), (0.8, 1.6, 0.2), BLOOD)
    m.rod("waist", (1.1, 33.2, -0.7), (1.2, 30.6, -0.9), 0.35, BLOOD, over=0.1)
    m.box("chest", (-4.5, 37.5, -1.8), (9, 7, 4.8), SKIN)
    for k in range(4):                                                                   # the ribs, bar by bar
        yy = 38.0 + k * 1.5
        w = 3.4 - k * 0.15 if k < 3 else 3.6
        for sx in (1, -1):
            m.box("chest", (0.7 if sx > 0 else -0.7 - w, yy, -2.3), (w, 0.8, 0.6), SKIN, tag="rib")
            m.box("chest", (4.4 if sx > 0 else -4.9, yy, -1.6), (0.5, 0.8, 3.8), SKIN, tag="rib")
    m.box("chest", (-0.5, 38.2, -2.2), (1, 5.4, 0.5), SKIN, tag="rib")                    # breastbone
    m.box("chest", (-4.0, 37.7, -2.05), (8.0, 6.4, 0.3), FLESH, tag="deep")              # raw meat behind the ribs, in shadow
    m.box("chest", (-4.6, 38.0, -1.4), (0.3, 5.6, 3.2), FLESH)                           # and down the left flank
    for xx, ln in ((-2.6, 2.4), (1.8, 3.4), (3.1, 1.6)):                                 # rags of it hanging below
        m.rod("chest", (xx, 38.2, -2.0), (xx + 0.2, 38.2 - ln, -2.1), 0.45, FLESH, over=0.2)
    m.box("chest", (-6.5, 43.0, -1.5), (13, 3.2, 4.2), SKIN)                             # the shoulder yoke, hunched
    m.box("chest", (-3.5, 43.5, 1.5), (7, 3.2, 2.2), SKIN)                               # hump between the shoulders
    for sx in (1, -1):
        m.rod("chest", (sx * 0.8, 45.4, -1.7), (sx * 5.5, 45.9, -1.2), 0.8, SKIN, tag="rib")  # collarbones
    for k in range(5):
        m.cbox("chest", (0, 38.5 + k * 1.4, 3.2), (1.3, 0.9, 1.0), BONE)
        if k % 2 == 0:
            m.rod("chest", (0, 38.5 + k * 1.4, 3.4), (0, 39.3 + k * 1.4, 4.6), 0.5, BONE, over=0.2)   # spikes of vertebra
    for sx in (1, -1):
        m.box("chest", (sx * 1.2 - (0 if sx > 0 else 2.6), 40.5, 2.9), (2.6, 3.4, 0.5), BONE)  # shoulder blades jutting

    # ------------------------------------------------------------------ fur over the shoulders
    m.box("collar", (-5.5, 45.5, -1.2), (11, 2.2, 5.2), FUR)
    m.box("collar", (-3, 46.5, -1.6), (6, 2.5, 5.6), FUR)
    for i in range(46):
        side = rng.choice([1, -1])
        r = rng.uniform(1.5, 6.4)
        base = np.array([side * r, 46.2 + rng.uniform(0, 1.8), 0.6 + rng.uniform(-2.0, 2.8)])
        out = np.array([side * rng.uniform(0.4, 1.0), rng.uniform(-1.0, 0.3), rng.uniform(-0.3, 0.9)])
        tip = base + out / np.linalg.norm(out) * rng.uniform(1.8, 3.8)
        m.rod("collar", base, tip, rng.choice([0.6, 0.8, 1.0]), FUR)

    # ------------------------------------------------------------------ neck
    m.rod("neck", (0, 45.5, 1.2), (0, 50.5, -0.6), 2.6, SKIN)
    for k in range(3):
        m.cbox("neck", (0, 47.0 + k * 1.3, 2.4 - k * 0.6), (1.1, 0.9, 1.1), BONE)
    m.rod("neck", (0.9, 45.6, -0.4), (0.4, 49.8, -1.8), 0.6, SKIN)                        # the windpipe, standing out
    m.rod("neck", (-0.9, 45.6, -0.4), (-0.4, 49.8, -1.8), 0.6, SKIN)

    # ------------------------------------------------------------------ the deer's skull
    m.box("head", (-2.6, 50, -2.6), (5.2, 5.2, 5.4), BONE)                               # cranium
    m.box("head", (-2.9, 53.2, -3.0), (5.8, 1.3, 1.4), BONE)                             # brow ridge over the sockets
    m.box("head", (-1.5, 54.8, -2.4), (3, 1.2, 4.2), BONE)                               # crest between the antlers
    m.box("head", (-2.2, 50.4, 2.6), (4.4, 3.8, 0.8), BONE)                              # the back of the skull
    m.box("head", (-0.3, 52.0, -2.75), (0.6, 2.6, 0.3), BONE)                            # a seam down the brow
    for sx in (1, -1):
        m.box("head", (0.95 if sx > 0 else -3.05, 51.1, -2.85), (2.1, 2.2, 0.4), HOLE, tag="socket")  # deep sockets
        m.box("head", (2.6 if sx > 0 else -3.0, 51.1, -2.6), (0.4, 2.2, 1.8), HOLE, tag="socket")
        m.box("head", (0.8 if sx > 0 else -3.2, 50.3, -3.05), (2.4, 0.85, 2.2), BONE)     # cheekbone under each
        m.box("head", (2.6 if sx > 0 else -3.0, 49.6, -1.8), (0.4, 1.4, 3.2), BONE)       # the cheek plate back to the hinge
        m.cbox("head", (sx * 2.2, 55.4, 0), (1.9, 1.1, 1.9), BONE)                         # pedicles
        m.cbox("head", (sx * 2.0, 52.1, -2.95), (0.75, 0.6, 0.4), EYE)                      # cold light, deep in
        m.rod("head", (sx * 2.0, 51.3, -3.12), (sx * 2.15, 49.7, -3.15), 0.35, BLOOD, over=0.1)  # it weeps blood
    # the long muzzle, dipping toward the nose
    piv = (0, 52.2, -2.6)
    m.box("head", (-1.6, 50.2, -8.6), (3.2, 2.4, 6.1), BONE, rot=[14, 0, 0], pivot=piv)
    m.box("head", (-1.2, 52.6, -8.2), (2.4, 0.8, 5.6), BONE, rot=[14, 0, 0], pivot=piv)  # the bridge of the nose
    m.box("head", (-1.0, 51.9, -8.75), (2.0, 0.9, 1.3), HOLE, rot=[14, 0, 0], pivot=piv)  # the nasal hole
    m.box("head", (-1.9, 50.0, -6.0), (3.8, 1.0, 3.6), BONE, rot=[14, 0, 0], pivot=piv)  # the upper jaw, wider at the back
    for k in range(8):                                                                   # upper teeth, uneven, long
        zz = -3.0 - k * 0.72
        for sx in (1, -1):
            ln = 1.0 + rng.uniform(0, 0.9) + (1.3 if k == 1 else 0)                      # a fang at the front
            m.box("head", (sx * 1.2 - 0.25, 50.3 - ln, zz - 0.25), (0.5, ln + 0.2, 0.5), TOOTH, rot=[14, 0, 0], pivot=piv)
    for k in range(3):                                                                   # gore strung from the gums
        zz = -4.0 - k * 1.5
        m.rod("head", (0.4 - k * 0.4, 50.3, zz), (0.5 - k * 0.4, 47.8 - k * 0.6, zz - 0.3), 0.35, BLOOD, over=0.2)

    # ------------------------------------------------------------------ the jaw
    for sx in (1, -1):
        m.cbox("jaw", (sx * 1.8, 50.1, -1.9), (0.9, 2.2, 1.6), BONE)                       # the hinge
        m.rod("jaw", (sx * 1.8, 50.4, -1.6), (sx * 1.25, 48.9, -8.0), 1.15, BONE, over=0.3)
        m.rod("jaw", (sx * 1.6, 49.4, -3.2), (sx * 1.3, 48.6, -7.2), 0.7, BLOOD, over=0.2)  # gums, wet
    m.box("jaw", (-1.6, 48.3, -9.0), (3.2, 1.3, 1.6), BONE)                              # the chin
    m.box("jaw", (-1.1, 48.9, -7.6), (2.2, 0.5, 5.2), FLESH)                             # the floor of the mouth
    for k in range(7):
        zz = -3.0 - k * 0.78
        for sx in (1, -1):
            xx = sx * (1.5 - k * 0.06)
            ln = 0.8 + rng.uniform(0, 0.7) + (1.0 if k == 6 else 0)                      # tusks at the chin
            m.box("jaw", (xx - 0.22, 49.3 - k * 0.12, zz - 0.22), (0.45, ln, 0.45), TOOTH)
    # a long dead tongue lolling out over the chin
    m.chain("jaw", [np.array([0, 49.2, -3.2]), np.array([0, 49.1, -7.6]), np.array([0.2, 47.8, -9.9]), np.array([0.5, 45.4, -10.4])],
            1.3, 0.8, FLESH)
    for zz, ln in ((-8.6, 3.6), (-9.6, 5.0)):                                            # drool and blood off the chin
        m.rod("jaw", (-0.9 if zz > -9 else 0.9, 48.6, zz), (-0.95 if zz > -9 else 1.0, 48.6 - ln, zz - 0.2), 0.35, BLOOD, over=0.2)

    # ------------------------------------------------------------------ the antlers: a crown of bars, moss and rags of flesh hanging off
    for side, sx in (("l", 1), ("r", -1)):
        b = f"antler_{side}"
        P = lambda x, y, z, sx=sx: np.array([sx * x, y, z])
        beam = [P(2.2, 55.2, 0), P(5.0, 58.0, 0.6), P(8.5, 61.5, 0.9), P(11.0, 65.5, 0.6), P(11.5, 69.5, 0.0), P(10.0, 72.5, -0.6)]
        m.cbox(b, beam[0] + [0, 0.5, 0], (2.4, 1.2, 2.4), BONE, tag="antler")              # the burr, gnarled
        m.chain(b, beam, 1.7, 1.0, BONE, tag="antler")
        tines = [(1, P(4.2, 61.5, -2.8), 1.0), (2, P(7.0, 67.0, -0.6), 1.0), (2, P(12.5, 63.0, 2.4), 0.9),
                 (3, P(9.0, 70.0, 1.5), 0.9), (3, P(14.5, 68.5, 0.0), 0.8), (4, P(13.5, 73.0, 0.6), 0.7),
                 (1, P(6.5, 57.2, -2.5), 0.8)]
        for i, tip, t in tines:
            a = beam[i] + (beam[i + 1] - beam[i]) * 0.5                                  # rooted on the beam's axis
            mid = a + (tip - a) * 0.55 + np.array([0, 0.6, 0])
            m.cbox(b, a, (t * 1.25, t * 1.25, t * 1.25), BONE, tag="antler")              # a knot where it branches
            m.chain(b, [a, mid, tip], t, t * 0.7, BONE, tag="antler")
        for i in range(1, 5):                                                            # moss and sinew in strings, hung from inside the beam
            for j in range(2):
                top = beam[i] + (beam[i + 1] - beam[i]) * (0.3 + 0.4 * j)
                ln = rng.uniform(2.5, 7.5)
                mat = FLESH if (i + j) % 3 == 0 else MOSS
                m.rod(b, top + [0, 0.3, 0], top + np.array([rng.uniform(-0.5, 0.5), -ln, rng.uniform(-0.4, 0.4)]),
                      rng.choice([0.5, 0.7]), mat, over=0.1)

    # ------------------------------------------------------------------ arms and hands
    for side, sx in (("l", 1), ("r", -1)):
        S_, E_, W_ = np.array([sx * 6.2, 45.0, 0.6]), np.array([sx * 7.4, 31.5, 1.4]), np.array([sx * 7.7, 18.6, 0.2])
        m.bone(f"arm_{side}", S_, "chest")
        m.bone(f"fore_{side}", E_, f"arm_{side}")
        m.bone(f"hand_{side}", W_, f"fore_{side}")
        m.cbox(f"arm_{side}", S_ + [0, 0.2, 0], (3.0, 3.0, 3.4), SKIN)                     # the shoulder knob
        m.cbox(f"arm_{side}", S_ + [sx * 0.6, 1.4, 0.4], (1.2, 1.0, 1.2), BONE)            # the shoulder's bone through the skin
        m.rod(f"arm_{side}", S_, E_, 2.2, SKIN, over=0.4)
        m.rod(f"arm_{side}", S_ + [0, -2.0, -0.9], E_ + [0, 2.5, -0.9], 0.8, SKIN)          # a stringy biceps
        m.cbox(f"arm_{side}", E_ + [0, 0, 0.5], (2.3, 2.3, 2.3), SKIN)                     # the elbow
        m.cbox(f"fore_{side}", E_ + [0, -0.2, 1.6], (1.0, 1.4, 1.0), BONE)                 # the point of the elbow, bare
        m.rod(f"fore_{side}", E_, W_, 1.8, SKIN, over=0.3)
        m.rod(f"fore_{side}", E_ + [0, -1.5, 0.9], W_ + [0, 2.5, 0.8], 0.7, SKIN)          # a tendon down the back
        for k in range(9):                                                               # fur at the wrist, rooted in it
            base = W_ + np.array([sx * rng.uniform(0.0, 0.4), rng.uniform(2.0, 5.0), rng.uniform(-0.3, 0.5)])
            tip = base + np.array([sx * rng.uniform(0.8, 1.8), -rng.uniform(1.0, 2.4), rng.uniform(0, 1.2)])
            m.rod(f"fore_{side}", base, tip, rng.choice([0.6, 0.8]), FUR)
        m.cbox(f"hand_{side}", W_ + [0, 0.2, 0], (2.0, 1.8, 2.4), SKIN, tag="hand")         # the wrist knob
        m.box(f"hand_{side}", (W_[0] - 0.8, W_[1] - 3.6, W_[2] - 1.4), (1.6, 3.8, 2.8), SKIN, tag="hand")   # a long narrow palm
        for k, dz in enumerate((-1.05, -0.35, 0.35, 1.05)):
            m.rod(f"hand_{side}", W_ + [sx * 0.85, -0.3, dz * 0.6], W_ + [sx * 0.85, -3.3, dz], 0.35, SKIN, tag="hand")  # tendons on the back
        for k, dz in enumerate((-1.05, -0.35, 0.35, 1.05)):
            K0 = W_ + np.array([0, -3.4, dz])
            fb = m.bone(f"fing{k}_{side}", K0, f"hand_{side}")
            L = 7.6 - abs(dz) * 1.6
            # three joints curling in toward the palm and forward, then a long hooked claw
            p1 = K0 + np.array([sx * 0.15, -L * 0.42, -0.25])
            p2 = p1 + np.array([-sx * 0.35, -L * 0.33, -0.65])
            p3 = p2 + np.array([-sx * 0.55, -L * 0.22, -0.9])
            m.cbox(fb, K0, (0.95, 0.95, 0.95), SKIN, tag="hand")                          # the knuckle
            m.chain(fb, [K0, p1, p2, p3], 0.75, 0.6, SKIN, tag="hand")
            d = (p3 - p2) / np.linalg.norm(p3 - p2)
            c1 = p3 + d * 1.4
            c2 = c1 + d * 1.0 + np.array([-sx * 0.25, 0.1, -0.6])
            m.chain(fb, [p3, c1, c2], 0.6, 0.42, CLAW, tag="hand")
        T0 = W_ + np.array([-sx * 0.3, -2.0, -1.4])
        m.bone(f"thumb_{side}", T0, f"hand_{side}")
        t1 = T0 + np.array([-sx * 0.6, -2.0, -0.9])
        t2 = t1 + np.array([-sx * 0.5, -1.4, 0.2])
        m.cbox(f"thumb_{side}", T0, (0.9, 0.9, 0.9), SKIN, tag="hand")
        m.chain(f"thumb_{side}", [T0, t1, t2], 0.7, 0.6, SKIN, tag="hand")
        d = (t2 - t1) / np.linalg.norm(t2 - t1)
        m.chain(f"thumb_{side}", [t2, t2 + d * 1.2, t2 + d * 2.0 + np.array([sx * 0.2, 0, -0.4])], 0.55, 0.4, CLAW, tag="hand")

    # ------------------------------------------------------------------ legs: a deer's hind legs, standing on its toes
    # hip -> stifle (the knee, forward) -> hock (high, bent back) -> a long thin cannon bone -> fetlock -> cloven hoof
    for side, sx in (("l", 1), ("r", -1)):
        H_, K_, A_, F_ = LEG(sx)
        m.bone(f"thigh_{side}", H_, "root")
        m.bone(f"shin_{side}", K_, f"thigh_{side}")
        m.bone(f"foot_{side}", A_, f"shin_{side}")
        t, s_, f = f"thigh_{side}", f"shin_{side}", f"foot_{side}"
        m.cbox(t, H_ + [0, 0.2, 0.4], (3.4, 3.0, 3.6), SKIN)                               # the hip joint
        m.rod(t, H_ + [0, 0.8, 0.4], K_, 3.0, SKIN, over=0.3)
        m.rod(t, H_ + [0, -0.5, 2.0], K_ + [0, 2.5, 1.6], 2.6, SKIN)                       # the haunch, heavy at the back
        m.rod(t, H_ + [sx * 1.0, -1.5, -0.4], K_ + [sx * 0.6, 2.0, -0.4], 1.0, SKIN)      # a cord on the outside
        m.cbox(s_, K_, (2.5, 2.5, 2.5), SKIN)                                             # the stifle
        m.cbox(s_, K_ + [0, 0.3, -1.3], (1.3, 1.6, 0.6), BONE)                             # the kneecap, bare
        m.rod(s_, K_, A_, 2.2, SKIN, over=0.3)                                            # the gaskin, down and back
        m.rod(s_, K_ + [0, -1.0, 1.0], A_ + [0, 2.5, -0.3], 1.6, SKIN)                     # its muscle
        m.rod(s_, K_ + [0, -2.0, 1.6], A_ + [0, 0.6, 0.6], 0.6, SKIN)                      # the Achilles' cord
        m.cbox(f, A_, (1.9, 2.0, 1.9), SKIN, tag="foot")                                  # the hock
        m.rod(f, A_ + [0, -0.3, 0.4], A_ + [0, 1.4, 1.7], 0.9, BONE, over=0.2)             # the point of the hock, sharp
        m.rod(f, A_, F_, 1.3, SKIN, over=0.3, tag="foot")                                 # the cannon: long, thin as a stick
        m.rod(f, A_ + [0, -0.8, 0.7], F_ + [0, 1.4, 0.55], 0.5, SKIN, tag="foot")           # a tendon down the back of it
        m.cbox(f, F_, (1.5, 1.5, 1.6), SKIN, tag="foot")                                  # the fetlock
        for dx in (-0.48, 0.48):                                                          # the cloven hoof, two black toes
            p0 = F_ + np.array([dx, -0.4, -0.3])
            p1 = np.array([F_[0] + dx * 1.15, 0.9, F_[2] - 1.5])
            p2 = np.array([F_[0] + dx * 1.25, 0.25, F_[2] - 2.6])
            m.chain(f, [p0, p1], 0.85, 0.85, SKIN, tag="foot")                              # the pastern
            m.box(f, (p1[0] - 0.5, 0.0, p2[2]), (1.0, 1.3, p1[2] - p2[2] + 0.4), CLAW, tag="foot")   # the hoof
            m.rod(f, p1 + [0, 0.1, 0.2], p2 + [0, 0.2, 0], 0.8, CLAW, over=0.1, tag="foot")
        for dx in (-0.5, 0.5):                                                            # dewclaws, behind and above
            d0 = F_ + np.array([dx, 0.0, 0.7])
            m.rod(f, d0, d0 + np.array([dx * 0.3, -0.9, 0.5]), 0.45, CLAW, tag="foot")
    # ------------------------------------------------------------------ a second crown, up its back (only once it is a giant)
    # each one its own bone rooted at its base, so the game can grow them out of the spine one after another
    # (client/Bulk.java scales spine0..spine6 from nothing; hidden until then)
    BACK = [  # parent, base, direction, length, size, tines
        ("waist", (0.0, 33.4, 3.7), (0.0, 0.45, 1.0), 8.0, 0.95, 1),
        ("waist", (0.0, 36.2, 3.8), (0.0, 0.6, 1.0), 11.0, 1.1, 2),
        ("chest", (0.0, 39.4, 4.0), (0.0, 0.75, 0.95), 14.0, 1.25, 2),
        ("chest", (2.0, 42.0, 3.7), (0.6, 0.85, 0.8), 17.0, 1.35, 3),
        ("chest", (-2.0, 42.0, 3.7), (-0.6, 0.85, 0.8), 17.0, 1.35, 3),
        ("chest", (4.0, 44.6, 2.8), (1.0, 0.9, 0.55), 13.0, 1.15, 2),
        ("chest", (-4.0, 44.6, 2.8), (-1.0, 0.9, 0.55), 13.0, 1.15, 2),
    ]
    sr = np.random.default_rng(404)
    for i, (par, base, d, ln, t, nt) in enumerate(BACK):
        b = f"spine{i}"
        base, d = np.array(base, float), np.array(d, float)
        d /= np.linalg.norm(d)
        m.bone(b, base, par)
        side = np.cross(d, [0, 0, 1.0]) if abs(d[2]) < 0.9 else np.cross(d, [1.0, 0, 0])
        side /= np.linalg.norm(side)
        bend = np.array([0, 1.0, -0.25])                                                  # curving up and back over it
        pts = [base - d * 0.6]
        for k in range(1, 5):
            f = k / 4
            pts.append(base + d * ln * f + bend * ln * 0.22 * f * f + side * sr.uniform(-0.4, 0.4))
        m.cbox(b, base, (t * 1.9, t * 1.6, t * 1.9), BONE, tag="antler")                  # the burr where it broke through
        m.chain(b, pts, t * 1.05, t * 0.45, BONE, tag="antler")
        m.rod(b, base + [0, -0.4, -0.2], base + [0, -0.4, 0] + d * 1.2, t * 1.25, FLESH, over=0.1)  # torn skin round it
        m.rod(b, base + d * 0.6, base + d * 0.6 + np.array([sr.uniform(-0.3, 0.3), -2.4, -0.3]), 0.4, BLOOD, over=0.1)
        for j in range(nt):                                                              # tines off the beam
            k = 1 + j
            a_ = pts[k] + (pts[k + 1] - pts[k]) * 0.4
            sd = side * (1 if (i + j) % 2 else -1)
            tip = a_ + sd * ln * 0.28 + np.array([0, ln * 0.22, -0.4])
            m.cbox(b, a_, (t * 0.9, t * 0.9, t * 0.9), BONE, tag="antler")
            m.chain(b, [a_, a_ + (tip - a_) * 0.55 + [0, 0.4, 0], tip], t * 0.6, t * 0.4, BONE, tag="antler")
        top = pts[2]
        m.rod(b, top, top + np.array([sr.uniform(-0.4, 0.4), -sr.uniform(2.5, 5.0), sr.uniform(-0.3, 0.3)]), 0.45,
              MOSS if i % 2 else FLESH, over=0.1)

    # ------------------------------------------------------------------ the pelt: short, bristling, bark-dark fur that follows the frame
    fr = np.random.default_rng(77)
    front = lambda rad, s_: rad[2] < -0.45 and abs(rad[0]) < 0.85           # the ribcage and the gnawed belly stay bare
    # broad hunched shoulders, a lean back, flanks framing the ribs, a narrow waist
    for sx in (1, -1):
        m.cbox("chest", (sx * 5.2, 44.2, 0.9), (4.4, 3.8, 5.0), FUR)                       # the shoulder mass
        m.box("chest", (sx * 4.4 - (0 if sx > 0 else 1.1), 37.6, -1.5), (1.1, 6.0, 4.6), FUR, tag="dark")  # flanks
        m.box("waist", (sx * 2.2 - (0 if sx > 0 else 0.9), 31.6, -0.4), (0.9, 6.5, 3.4), FUR, tag="dark")
    m.box("chest", (-4.8, 37.5, 2.4), (9.6, 8.8, 1.4), FUR, tag="dark")                   # the back, the spine riding up through it
    m.box("waist", (-2.9, 31.5, 2.4), (5.8, 7.0, 1.2), FUR, tag="dark")
    m.box("body", (-3.4, 27.2, -1.3), (6.8, 4.6, 4.5), FUR, tag="dark")
    for bone, y0, y1, r, rz, n in (("collar", 44.0, 47.5, 6.2, 3.2, 60), ("chest", 37.5, 44.0, 5.0, 3.0, 56),
                                   ("waist", 31.5, 37.5, 3.2, 2.4, 36), ("body", 27.0, 31.5, 3.6, 2.6, 30)):
        fur(m, fr, bone, (0, y0, 1.0), (0, y1, 1.0), r + 0.3, int(n * 1.6), length=(2.6, 5.5), thick=(0.8, 1.3), out=0.45, down=0.8, rz=rz + 0.3, skip=front)
    # a bristling ruff round the throat
    m.rod("neck", (0, 45.5, 1.2), (0, 49.0, 0.2), 3.4, FUR, tag="dark")
    fur(m, fr, "neck", (0, 45.8, 1.0), (0, 49.2, 0.0), 2.0, 45, length=(2.4, 4.4), thick=(0.6, 1.0), out=0.9, down=0.5)
    # arms: sinewy, fur-sleeved, brown going amber down the outside of the forearm
    for side, sx in (("l", 1), ("r", -1)):
        S_, E_, W_ = np.array([sx * 6.2, 45.0, 0.6]), np.array([sx * 7.4, 31.5, 1.4]), np.array([sx * 7.7, 18.6, 0.2])
        m.rod(f"arm_{side}", S_ + [0, 0.6, 0], E_, 2.9, FUR, over=0.4)
        m.rod(f"arm_{side}", S_ + [sx * 0.6, -1.5, 0.2], E_ + [sx * 0.4, 3.0, 0.2], 1.6, FUR, tag="warm")   # the outer muscle
        fur(m, fr, f"arm_{side}", S_, E_, 1.4, 26, length=(1.2, 2.4), thick=(0.6, 0.9), out=0.6, down=0.8)
        m.rod(f"fore_{side}", E_, W_ + (E_ - W_) * 0.12, 2.4, FUR, over=0.3, tag="warm")
        fur(m, fr, f"fore_{side}", E_, W_, 1.2, 20, length=(1.0, 2.0), thick=(0.5, 0.8), out=0.6, down=0.8, s_rng=(0, 0.85))
        for k in range(3):                                                              # spines off the back of the elbow
            base = E_ + np.array([0, -0.4 * k, 1.0])
            m.rod(f"fore_{side}", base, base + np.array([sx * 0.4, -1.0, 1.6 - k * 0.3]), 0.7 - k * 0.1, FUR, tag="dark")
    # legs: a thick-furred haunch, a shaggy gaskin, the cannon nearly bare like a deer's
    for side, sx in (("l", 1), ("r", -1)):
        H_, K_, A_, F_ = LEG(sx)
        m.rod(f"thigh_{side}", H_ + [0, 1.0, 0.6], K_ + (H_ - K_) * 0.08, 4.0, FUR, over=0.4)
        fur(m, fr, f"thigh_{side}", H_, K_, 2.0, 34, length=(1.6, 3.2), thick=(0.6, 1.0), out=0.5, down=0.8)
        m.rod(f"shin_{side}", K_ + [0, -0.3, 0.2], A_ + (K_ - A_) * 0.25, 2.7, FUR, over=0.3, tag="warm")
        fur(m, fr, f"shin_{side}", K_, A_, 1.3, 24, length=(1.2, 2.4), thick=(0.5, 0.9), out=0.5, down=0.8, s_rng=(0, 0.8))
        fur(m, fr, f"foot_{side}", A_, F_, 0.6, 8, length=(0.6, 1.2), thick=(0.4, 0.6), out=0.5, down=0.9, s_rng=(0, 0.35))
    return m


def glowmask():
    p = os.path.join(A, "textures", "entity", "wendigo.png")
    a = np.array(Image.open(p).convert("RGBA")).astype(int)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    eye = (r > 150) & (b < 90) & (g > r * 0.42) & (a[..., 3] > 0)
    ring = np.zeros_like(eye)
    g = np.zeros_like(a)
    g[eye | ring] = a[eye | ring]
    Image.fromarray(g.astype(np.uint8), "RGBA").save(os.path.join(A, "textures", "entity", "wendigo_glowmask.png"), optimize=True)
    print("glowing texels", int(eye.sum()), "+ ring", int(ring.sum()))


if __name__ == "__main__":
    wendigo().build(A)
    glowmask()
    write_strands()
