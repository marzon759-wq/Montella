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

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources", "assets", "wendigo")
SKIN, BONE, FUR, CLAW, TOOTH, MOSS, HOLE, DARK, EYE = range(1, 10)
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
    SKIN: ["#131318", "#18181e", "#1c1c22", "#202027", "#26262e"],
    BONE: ["#9a8f78", "#b2a78e", "#c4b9a0", "#d3c9b0", "#e0d7c0"],
    FUR: ["#070708", "#0e0e10", "#151517", "#1e1d20", "#2a2827"],
    CLAW: ["#060606", "#0e0d0b", "#181512"],
    TOOTH: ["#9c8c64", "#bcae86", "#d2c69e"],
    MOSS: ["#121813", "#1b231d", "#253027", "#323d33"],
    HOLE: ["#020203", "#050506"],
    DARK: ["#0a0a0d", "#101014"],
    EYE: ["#fbfdff"],
}
LIGHT = {"up": 1.18, "north": 1.0, "south": 0.82, "west": 0.92, "east": 0.92, "down": 0.62}
RING = (hexc("#7d93b8") * 0.6).astype(int)


def paint(mat, P, N, LU, LV, n, face, tag):
    x, y, z = P[:, 0], P[:, 1], P[:, 2]
    g = h(x * 2, y * 2, z * 2, mat)
    g2 = h(x * 2 + 0.5, y * 0.7, z * 2 + 0.5, mat + 9)     # streaks: fur and moss hang in vertical runs
    v = g * 0.75 + 0.25 * g2 if mat in (FUR, MOSS) else g
    col = pal(v, PALS[mat])
    if mat == BONE:
        # cracks: dark pixels; a brown stain toward the teeth and the nose
        crack = h(np.floor(x * 2), np.floor(y * 2), np.floor(z * 2), 31) > 0.93
        col = np.where(crack[:, None], hexc("#3a3024"), col)
        stain = (y < 51.2) & (z < -3)
        col = np.where(stain[:, None], col * np.array([0.6, 0.56, 0.5]), col)
    if mat == SKIN:
        # frostbite: grey-blue blotches; the ribs and the bones under the skin catch the light
        frost = h(np.floor(x / 3), np.floor(y / 3), np.floor(z / 3), 17) > 0.93
        col = np.where(frost[:, None], hexc("#2e3442"), col)
        if tag == "rib":
            col = col * 1.55 + 6
        if tag == "belly":
            col = col * 0.7
    if tag == "socket":
        col = np.full_like(col, hexc("#030304"))
    col = col * LIGHT[face]
    # a darker rim round every face of a bigger box: the crisp edges of a Minecraft model
    nu, nv = n
    if nu >= 3 and nv >= 3 and tag != "socket":
        edge = (LU < 1 / nu) | (LU > 1 - 1 / nu) | (LV < 1 / nv) | (LV > 1 - 1 / nv)
        col = np.where(edge[:, None], col * 0.8, col)
    # snow settled on what faces up: shoulders, antlers, skull, collar
    if face == "up" and mat in (SKIN, BONE, FUR, MOSS) and tag != "socket":
        snow = h(x * 2, 3, z * 2, 77) > 0.45
        col = np.where(snow[:, None], pal(h(x * 2, 5, z * 2, 78), ["#aab4c0", "#c6ced8", "#dfe5ec"]), col)
    if mat == EYE:
        col = np.full_like(col, hexc("#fbfdff"))
    return col


def wendigo():
    m = Model("wendigo", paint, res=1, tex_width=256)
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
        m.cbox("waist", (0, 32.2 + k * 1.4, 3.1), (1.2, 0.8, 0.8), SKIN)                    # the spine
    m.box("chest", (-4.5, 37.5, -1.8), (9, 7, 4.8), SKIN)
    for k in range(4):                                                                   # the ribs, bar by bar
        yy = 38.0 + k * 1.5
        w = 3.4 - k * 0.15 if k < 3 else 3.6
        for sx in (1, -1):
            m.box("chest", (0.7 if sx > 0 else -0.7 - w, yy, -2.3), (w, 0.8, 0.6), SKIN, tag="rib")
            m.box("chest", (4.4 if sx > 0 else -4.9, yy, -1.6), (0.5, 0.8, 3.8), SKIN, tag="rib")
    m.box("chest", (-0.5, 38.2, -2.2), (1, 5.4, 0.5), SKIN, tag="rib")                    # breastbone
    m.box("chest", (-6.5, 43.0, -1.5), (13, 3.2, 4.2), SKIN)                             # the shoulder yoke, hunched
    m.box("chest", (-3.5, 43.5, 1.5), (7, 3.2, 2.2), SKIN)                               # hump between the shoulders
    for sx in (1, -1):
        m.rod("chest", (sx * 0.8, 45.4, -1.7), (sx * 5.5, 45.9, -1.2), 0.8, SKIN, tag="rib")  # collarbones
    for k in range(5):
        m.cbox("chest", (0, 38.5 + k * 1.4, 3.2), (1.2, 0.8, 0.8), SKIN)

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
        m.cbox("neck", (0, 47.0 + k * 1.3, 2.4 - k * 0.6), (0.9, 0.8, 0.9), SKIN)

    # ------------------------------------------------------------------ the deer's skull
    m.box("head", (-2.6, 50, -2.6), (5.2, 5.2, 5.4), BONE)                               # cranium
    m.box("head", (-2.9, 53.2, -3.0), (5.8, 1.3, 1.4), BONE)                             # brow ridge over the sockets
    m.box("head", (-1.5, 54.8, -2.4), (3, 1.2, 4.2), BONE)                               # crest between the antlers
    for sx in (1, -1):
        m.box("head", (1.2 if sx > 0 else -2.8, 51.4, -2.85), (1.6, 1.9, 0.4), HOLE, tag="socket")   # the sockets
        m.box("head", (2.45 if sx > 0 else -2.8, 51.4, -2.6), (0.35, 1.9, 1.6), HOLE, tag="socket")
        m.box("head", (1.0 if sx > 0 else -3.1, 50.6, -3.0), (2.1, 0.8, 2.0), BONE)       # cheekbone under each
        m.cbox("head", (sx * 2.2, 55.4, 0), (1.8, 1.0, 1.8), BONE)                         # pedicles
        m.cbox("head", (sx * 2.0, 52.3, -2.85), (0.6, 0.6, 0.3), EYE)                       # a pinprick of cold light
    # the long muzzle, dipping toward the nose
    piv = (0, 52.2, -2.6)
    m.box("head", (-1.6, 50.2, -8.6), (3.2, 2.4, 6.1), BONE, rot=[14, 0, 0], pivot=piv)
    m.box("head", (-1.2, 52.6, -8.2), (2.4, 0.8, 5.6), BONE, rot=[14, 0, 0], pivot=piv)  # the bridge of the nose
    m.box("head", (-1.0, 51.9, -8.75), (2.0, 0.9, 1.3), HOLE, rot=[14, 0, 0], pivot=piv)  # the nasal hole
    for k in range(7):                                                                   # upper teeth, uneven
        zz = -3.0 - k * 0.8
        for sx in (1, -1):
            ln = 0.9 + rng.uniform(0, 0.8) + (0.7 if k == 1 else 0)
            m.box("head", (sx * 1.15 - 0.25, 50.2 - ln, zz - 0.25), (0.5, ln, 0.5), TOOTH, rot=[14, 0, 0], pivot=piv)

    # ------------------------------------------------------------------ the jaw
    for sx in (1, -1):
        m.rod("jaw", (sx * 1.7, 50.6, -1.4), (sx * 1.2, 49.0, -7.8), 0.9, BONE)
    m.box("jaw", (-1.4, 48.6, -8.8), (2.8, 0.9, 1.2), BONE)
    for k in range(6):
        zz = -3.0 - k * 0.8
        for sx in (1, -1):
            xx = sx * (1.55 - k * 0.07)
            ln = 0.7 + rng.uniform(0, 0.6)
            m.box("jaw", (xx - 0.22, 49.6 - k * 0.2, zz - 0.22), (0.45, ln, 0.45), TOOTH)

    # ------------------------------------------------------------------ the antlers: a crown of bars, moss hanging off
    for side, sx in (("l", 1), ("r", -1)):
        b = f"antler_{side}"
        P = lambda x, y, z, sx=sx: np.array([sx * x, y, z])
        beam = [P(2.2, 55.2, 0), P(5.0, 58.0, 0.6), P(8.5, 61.5, 0.9), P(11.0, 65.5, 0.6), P(11.5, 69.5, 0.0), P(10.0, 72.5, -0.6)]
        m.chain(b, beam, 1.5, 0.9, BONE)
        tines = [(1, P(4.2, 61.5, -2.8), 1.0), (2, P(7.0, 67.0, -0.6), 1.0), (2, P(12.5, 63.0, 2.4), 0.9),
                 (3, P(9.0, 70.0, 1.5), 0.9), (3, P(14.5, 68.5, 0.0), 0.8), (4, P(13.5, 73.0, 0.6), 0.7),
                 (1, P(6.5, 57.2, -2.5), 0.8)]
        for i, tip, t in tines:
            a = beam[i] + (beam[i + 1] - beam[i]) * 0.5
            mid = a + (tip - a) * 0.55 + np.array([0, 0.6, 0])
            m.chain(b, [a, mid, tip], t, t * 0.7, BONE)
        for i in range(1, 5):                                                            # moss and sinew in strings
            for j in range(2):
                top = beam[i] + (beam[i + 1] - beam[i]) * (0.3 + 0.4 * j) + np.array([0, -0.4, rng.uniform(-0.4, 0.4)])
                ln = rng.uniform(2.5, 7.5)
                m.rod(b, top, top + np.array([rng.uniform(-0.5, 0.5), -ln, rng.uniform(-0.4, 0.4)]), rng.choice([0.5, 0.7]), MOSS)

    # ------------------------------------------------------------------ arms and hands
    for side, sx in (("l", 1), ("r", -1)):
        S_, E_, W_ = np.array([sx * 6.2, 45.0, 0.6]), np.array([sx * 7.4, 31.5, 1.4]), np.array([sx * 7.7, 18.6, 0.2])
        m.bone(f"arm_{side}", S_, "chest")
        m.bone(f"fore_{side}", E_, f"arm_{side}")
        m.bone(f"hand_{side}", W_, f"fore_{side}")
        m.cbox(f"arm_{side}", S_ + [0, 0.2, 0], (3.0, 3.0, 3.4), SKIN)                     # the shoulder knob
        m.rod(f"arm_{side}", S_, E_, 2.2, SKIN, over=0.4)
        m.cbox(f"arm_{side}", E_ + [0, 0, 0.5], (2.2, 2.0, 2.2), SKIN)                     # the elbow
        m.rod(f"fore_{side}", E_, W_, 1.8, SKIN, over=0.3)
        m.rod(f"fore_{side}", E_ + [0, -1.5, 0.9], W_ + [0, 2.5, 0.8], 0.7, SKIN)          # a tendon down the back
        for k in range(9):                                                               # fur at the wrist
            base = W_ + np.array([sx * rng.uniform(0.3, 0.9), rng.uniform(2.0, 5.0), rng.uniform(-0.6, 1.0)])
            tip = base + np.array([sx * rng.uniform(0.8, 1.8), -rng.uniform(1.0, 2.4), rng.uniform(0, 1.2)])
            m.rod(f"fore_{side}", base, tip, rng.choice([0.6, 0.8]), FUR)
        m.box(f"hand_{side}", (W_[0] - 0.8, W_[1] - 3.6, W_[2] - 1.4), (1.6, 3.8, 2.8), SKIN)   # a long narrow palm
        for k, dz in enumerate((-1.05, -0.35, 0.35, 1.05)):
            K0 = W_ + np.array([0, -3.4, dz])
            fb = m.bone(f"fing{k}_{side}", K0, f"hand_{side}")
            L = 7.6 - abs(dz) * 1.6
            # three joints curling in toward the palm and forward, then a black claw
            p1 = K0 + np.array([sx * 0.15, -L * 0.42, -0.25])
            p2 = p1 + np.array([-sx * 0.35, -L * 0.33, -0.65])
            p3 = p2 + np.array([-sx * 0.55, -L * 0.22, -0.9])
            m.chain(fb, [K0, p1, p2, p3], 0.75, 0.6, SKIN)
            for p in (p1, p2):
                m.cbox(fb, p, (0.8, 0.7, 0.8), SKIN)                                     # knuckles
            m.rod(fb, p3, p3 + (p3 - p2) / np.linalg.norm(p3 - p2) * 1.7, 0.5, CLAW)
        T0 = W_ + np.array([-sx * 0.3, -2.0, -1.4])
        m.bone(f"thumb_{side}", T0, f"hand_{side}")
        t1 = T0 + np.array([-sx * 0.6, -2.0, -0.9])
        t2 = t1 + np.array([-sx * 0.5, -1.4, 0.2])
        m.chain(f"thumb_{side}", [T0, t1, t2], 0.7, 0.6, SKIN)
        m.rod(f"thumb_{side}", t2, t2 + (t2 - t1) / np.linalg.norm(t2 - t1) * 1.4, 0.5, CLAW)

    # ------------------------------------------------------------------ legs and feet
    for side, sx in (("l", 1), ("r", -1)):
        H_, K_, A_ = np.array([sx * 2.6, 29.5, 0.5]), np.array([sx * 2.9, 16.5, -0.8]), np.array([sx * 2.9, 3.4, 0.8])
        m.bone(f"thigh_{side}", H_, "root")
        m.bone(f"shin_{side}", K_, f"thigh_{side}")
        m.bone(f"foot_{side}", A_, f"shin_{side}")
        m.rod(f"thigh_{side}", H_ + [0, 0.8, 0], K_, 2.8, SKIN, over=0.3)
        m.rod(f"thigh_{side}", H_ + [0, -1, 1.2], K_ + [0, 3, 1.0], 1.2, SKIN)             # hamstring
        m.cbox(f"shin_{side}", K_ + [0, 0, -0.5], (2.3, 2.2, 2.1), SKIN)                    # the knee, a knot in a rope
        m.rod(f"shin_{side}", K_, A_, 1.9, SKIN, over=0.3)
        m.rod(f"shin_{side}", K_ + [0, -1.5, 1.0], K_ + [0, -7.0, 1.3], 1.5, SKIN)          # a starved calf
        for k in range(10):
            base = A_ + np.array([sx * rng.uniform(-0.9, 0.9), rng.uniform(1.0, 4.5), rng.uniform(-0.9, 0.9)])
            out = np.array([rng.uniform(-1, 1), -1.0, rng.uniform(-1, 1)])
            out[0] += sx * 0.6
            tip = base + out / np.linalg.norm(out) * rng.uniform(1.4, 2.6)
            m.rod(f"shin_{side}", base, tip, rng.choice([0.6, 0.8]), FUR)
        m.box(f"foot_{side}", (A_[0] - 1.0, 0.8, A_[2] - 1.2), (2.0, 3.0, 2.2), SKIN)       # the heel, off the ground
        m.box(f"foot_{side}", (A_[0] - 1.4, 0, A_[2] - 4.6), (2.8, 1.4, 3.8), SKIN)         # the foot
        for i, dx in enumerate((-0.95, 0.0, 0.95)):
            t0 = np.array([A_[0] + dx, 0.6, A_[2] - 4.4])
            t1 = t0 + np.array([dx * 0.3, -0.1, -1.6])
            m.rod(f"foot_{side}", t0, t1, 0.8, SKIN)
            m.rod(f"foot_{side}", t1, t1 + np.array([dx * 0.1, -0.4, -1.3]), 0.5, CLAW)
    return m


def glowmask():
    p = os.path.join(A, "textures", "entity", "wendigo.png")
    a = np.array(Image.open(p).convert("RGBA")).astype(int)
    eye = (a[..., 0] > 240) & (a[..., 1] > 240) & (a[..., 2] > 240) & (a[..., 3] > 0)
    ring = np.zeros_like(eye)
    g = np.zeros_like(a)
    g[eye | ring] = a[eye | ring]
    Image.fromarray(g.astype(np.uint8), "RGBA").save(os.path.join(A, "textures", "entity", "wendigo_glowmask.png"), optimize=True)
    print("glowing texels", int(eye.sum()), "+ ring", int(ring.sum()))


if __name__ == "__main__":
    wendigo().build(A)
    glowmask()
