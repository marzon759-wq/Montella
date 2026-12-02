#!/usr/bin/env python3
"""The two new things of Blood Sea II, sculpted as distance fields and painted per voxel (see ckit.py):

  drowned      - a sailor of the Margaret, given back by the sea: bloated in his coat, arms too long, a red knit cap,
                 the wet black hair hanging over his face to the chest, and under it his jaw, out of its socket, hanging
  tide_mother  - the Tide Mother: a gaunt woman three times your height rising out of the blood, a curtain of black
                 hair from her crown to the surface and spreading on it; through a parting in it, a mouth ear to ear

Model pixels, 16 to a block, y up, faces -z. The drowned stand on y = 0; the Tide Mother's y = 0 is the blood."""
import math, os, sys
import numpy as np
from ckit import Creature, fbm, vnoise, ramp
from vox import sphere, ellipsoid, capsule, box, union, smooth_union, cut, chain
from gen_creatures import smin, ssub, P3, wet, blood_drips

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../common/src/main/resources/assets/bloodsea2")


def V(*a):
    return np.array(a, float)


def strands(s, roots, length, r0, r1, seed, sway=1.0, spread=0.0):
    """hanging strands from each root straight down, wandering a little: hair, rags, weed"""
    X, Y, Z = P3(s)
    d = None
    rng = np.random.default_rng(seed)
    for (x, y, z) in roots:
        L = length * rng.uniform(0.7, 1.15)
        pts = []
        px, pz = x, z
        for k in range(6):
            t = k / 5
            px += rng.uniform(-0.5, 0.5) * sway + spread * (x / (abs(x) + 1e-3)) * 0.3 * t
            pz += rng.uniform(-0.3, 0.3) * sway
            pts.append((px, y - L * t, pz))
        c = chain(s, pts, r0, r1)
        d = c if d is None else union(d, c)
    return d


# ============================================================================ the Drowned sailor
def drowned():
    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 3.0, 3)
        n2 = vnoise(x, y, z, 0.9, 4)
        mottle = vnoise(x, y, z, 2.2, 9)
        # skin: drowned grey-blue going to purple where it pooled, white where it peels
        v = 0.25 + 0.5 * n1 + 0.2 * n2
        skin = ramp(v, [(0, "#0e1110"), (0.35, "#262c28"), (0.6, "#3c4440"), (0.82, "#565c52"), (1, "#74705e")])
        bruise = np.clip((mottle - 0.55) * 4, 0, 1)
        skin = skin * (1 - bruise[:, None] * 0.5) + bruise[:, None] * np.array([60, 30, 48]) * 0.5
        veins = np.clip(1 - np.abs(vnoise(x * 1.5, y * 0.4, z * 1.5, 1.6, 11) - 0.5) * 18, 0, 1) * 0.6
        skin = skin * (1 - veins[:, None]) + veins[:, None] * np.array([58, 30, 60])
        coat = ramp(0.3 + 0.5 * n1 + 0.2 * n2, [(0, "#06080c"), (0.5, "#0e141c"), (0.8, "#1a222c"), (1, "#283038")])
        salt = np.clip((vnoise(x, y, z, 0.7, 13) - 0.86) * 5, 0, 1)
        coat = coat * (1 - salt[:, None] * 0.3) + salt[:, None] * np.array([110, 104, 92]) * 0.3
        hair = ramp(n2, [(0, "#050404"), (0.6, "#120c0a"), (1, "#2a1a16")])
        hair += (wet(N) * 40 * np.clip(n2 - 0.4, 0, 1))[:, None] * np.array([1.0, 0.6, 0.6])
        cap = ramp(0.3 + 0.6 * n1, [(0, "#3a0806"), (0.5, "#6a120c"), (1, "#8a2a1a")])
        trous = ramp(0.3 + 0.6 * n1, [(0, "#16140f"), (0.5, "#2e2a22"), (1, "#45402f")])
        dark = ramp(n2, [(0, "#020000"), (1, "#1a0404")])
        teeth = ramp(n2, [(0, "#5a4a30"), (0.6, "#a89870"), (1, "#c8b890")])
        rope = ramp(n1, [(0, "#22180c"), (1, "#4a3a20")])
        brass = ramp(n2, [(0, "#2a200a"), (1, "#5a4818")])
        nail = ramp(n2, [(0, "#0a0808"), (1, "#2a2020")])
        jawb = ramp(n1, [(0, "#5a1a14"), (0.4, "#9a7a62"), (1, "#d0c0a0")])
        table = {1: skin, 2: coat, 3: hair, 4: cap, 5: trous, 6: dark, 7: teeth, 8: rope, 9: brass, 10: nail, 11: jawb}
        out = skin
        for k, c in table.items():
            out = np.where((mat == k)[:, None], c, out)
        # blood from the mouth down the front
        drip = blood_drips(P, 31, 0.55) * np.clip((36 - y) / 10, 0, 1) * np.clip((y - 22) / 4, 0, 1) * (z < 0)
        out = out * (1 - drip[:, None] * 0.8) + drip[:, None] * np.array([90, 6, 8]) * 0.8
        return out * (0.5 + 0.5 * ao)[:, None]

    c = Creature("drowned", paint, 512)
    c.bone("root", (0, 0, 0))
    c.bone("waist", (0, 18, 0), "root")
    c.bone("chest", (0, 26, 0.5), "waist", rotation=[10, 0, 0])
    c.bone("neck", (0, 33.5, 1.5), "chest", rotation=[18, 0, 0])
    c.bone("head", (0, 37, 0), "neck")
    c.bone("jaw", (0, 38, -1.8), "head")
    c.bone("hair", (0, 41, -0.5), "head")

    def torso(s):
        X, Y, Z = P3(s)
        belly = ellipsoid(s, (0, 22.5, -1.0), (5.4, 5.8, 4.8))       # waterlogged
        hips = ellipsoid(s, (0, 18.5, 0), (4.6, 3.4, 3.3))
        d = smin(belly, hips, 2.5)
        coat = d - 0.55
        # the coat is torn: skin shows through the holes; a rope tied round the waist
        holes = (vnoise(X, Y, Z, 2.0, 41) > 0.72)
        rope = np.sqrt((np.sqrt(X ** 2 / 1.1 + (Z + 0.5) ** 2) - 5.0) ** 2 + (Y - 18.6) ** 2) - 0.5
        mat = np.where(holes, 1, 2)
        dd = np.where(holes, d, coat)
        dd = union(dd, rope)
        mat = np.where(rope <= dd + 0.01, 8, mat)
        # hem with rags hanging
        dd = np.where(Y < 15.4, 50.0, dd)
        rags = strands(s, [(x, 15.6, z) for x, z in ((5, -3), (3, -4.5), (-2, -4.8), (-5, -2.5), (6, 2), (-6, 2), (0, 4))], 4.5, 0.6, 0.25, 51)
        dd = union(dd, rags)
        mat = np.where(rags <= dd + 0.01, 2, mat)
        return dd + (fbm(X, Y, Z, 1.6, 42) - 0.5) * 0.35, mat

    def chest(s):
        X, Y, Z = P3(s)
        d = ellipsoid(s, (0, 29.5, 0.8), (5.6, 5.0, 3.9))
        d = smin(d, capsule(s, (-5.6, 32.6, 1.6), (5.6, 32.6, 1.6), 2.3), 2.5)
        d = smin(d, sphere(s, (0, 31, 4.2), 3.0), 2)                  # the hunch
        coat = d - 0.6
        # the coat open at the throat, brass buttons down the front
        open_ = (np.abs(X) < 1.6 + (Y - 26) * 0.25) & (Z < -2) & (Y > 27)
        mat = np.where(open_, 1, 2)
        dd = np.where(open_, d, coat)
        btn = union(*[sphere(s, (2.4, 24 + k * 2.6, -4.6 - 0.1 * k), 0.55) for k in range(3)])
        dd = union(dd, btn)
        mat = np.where(btn <= dd + 0.01, 9, mat)
        # a collar
        collar = capsule(s, (-3.5, 33.8, 0.5), (3.5, 33.8, 0.5), 1.4)
        dd = union(dd, collar)
        mat = np.where(collar <= dd + 0.01, 2, mat)
        return dd + (fbm(X, Y, Z, 1.6, 43) - 0.5) * 0.3, mat

    def neck(s):
        X, Y, Z = P3(s)
        d = capsule(s, (0, 32.5, 1.5), (0, 37.5, -0.2), 1.9, 1.6)
        return d + (fbm(X, Y, Z, 1.0, 44) - 0.5) * 0.2, 1

    def head(s):
        X, Y, Z = P3(s)
        skull = ellipsoid(s, (0.3, 40.2, -0.6), (3.5, 3.9, 3.7))
        skull = smin(skull, ellipsoid(s, (1.6, 41.2, -0.2), (2.4, 2.6, 2.6)), 1.2)   # swollen on one side
        upper = smin(skull, ellipsoid(s, (0, 38.6, -2.6), (2.4, 1.4, 1.6)), 0.8)    # cheekbones, upper teeth row
        d = upper
        mat = np.ones_like(X, dtype=np.int16)
        # the knit cap
        cap = np.maximum(ellipsoid(s, (0.3, 41.4, -0.6), (4.05, 3.9, 4.05)), 41.0 - Y)
        brim = np.maximum(np.abs(np.sqrt((X - 0.3) ** 2 + (Z + 0.6) ** 2) - 3.95) - 0.55, np.abs(Y - 41.6) - 0.75)
        cap = union(cap, brim)
        ribs = (np.sin(np.arctan2(Z + 0.6, X - 0.3) * 18) > 0.4) * 0.15
        cap = cap + ribs
        d = union(d, cap)
        mat = np.where(cap <= d + 0.01, 4, mat)
        # upper teeth just visible
        teeth = union(*[capsule(s, (k * 0.6, 37.8, -3.6 + abs(k) * 0.1), (k * 0.62, 37.0 - 0.2 * (k % 2), -3.6 + abs(k) * 0.1), 0.24, 0.12) for k in range(-3, 4)])
        d = union(d, teeth)
        mat = np.where(teeth <= d + 0.01, 7, mat)
        return d + (fbm(X, Y, Z, 0.9, 45) - 0.5) * 0.2, mat

    def jaw(s):
        X, Y, Z = P3(s)
        # out of its socket: hanging long and open, down past the collarbones
        j = capsule(s, (0, 37.2, -2.8), (0, 30.8, -4.0), 2.1, 1.5)
        inner = capsule(s, (0, 37.4, -3.5), (0, 31.8, -4.7), 1.35, 0.85)
        d = ssub(j, inner, 0.3)
        mat = np.where(inner < 0.9, 6, 11)
        teeth = union(*[capsule(s, (k * 0.55, 31.6 + abs(k) * 0.4, -4.5 + abs(k) * 0.15), (k * 0.55, 32.6 + abs(k) * 0.4, -4.6 + abs(k) * 0.15), 0.24, 0.1) for k in range(-2, 3)])
        d = union(d, teeth)
        mat = np.where(teeth <= d + 0.01, 7, mat)
        # strings of skin from the jaw to the face
        tendons = union(capsule(s, (2.0, 38.0, -1.8), (1.5, 32.4, -3.4), 0.3, 0.2), capsule(s, (-2.0, 38.0, -1.8), (-1.5, 32.4, -3.4), 0.3, 0.2))
        d = union(d, tendons)
        return d + (fbm(X, Y, Z, 0.8, 46) - 0.5) * 0.15, mat

    def hair(s):
        X, Y, Z = P3(s)
        # roots in a ring under the cap's brim, front and sides; long at the front, over the face, down to the chest
        roots = []
        for ring, rr in ((0, 3.9), (1, 3.4)):
            for k in range(30):
                a = -math.pi * 0.97 + (k + ring * 0.5) * (math.pi * 1.94 / 29)
                x, z = 0.3 + math.cos(a) * rr, -0.6 + math.sin(a) * rr
                roots.append((x, 41.3 - ring * 0.4, z))
        # in front a gap over the middle, where the jaw hangs out from under it
        front = [r for r in roots if r[2] < -1.5 and abs(r[0] - 0.3) > 1.7]
        mid = [r for r in roots if r[2] < -1.5 and abs(r[0] - 0.3) <= 1.7]
        back = [r for r in roots if r[2] >= -1.5]
        d = union(strands(s, front, 11.5, 0.7, 0.35, 61, 0.7), strands(s, mid, 4.0, 0.6, 0.3, 63, 0.4), strands(s, back, 8.0, 0.75, 0.4, 62, 0.6))
        # keep the strands outside the face
        d = np.maximum(d, -(ellipsoid(s, (0.3, 39.6, -0.6), (3.3, 3.6, 3.4))))
        return d, 3

    c.part("waist", (-8, 11, -7.5), (8, 26, 7.5), 0.5, torso)
    c.part("chest", (-9.5, 22, -6.5), (9.5, 36.5, 8.5), 0.5, chest)
    c.part("neck", (-3, 31, -2.5), (3, 39, 4), 0.5, neck)
    c.part("head", (-4.8, 35.5, -5), (5.5, 46, 4), 0.33, head)
    c.part("jaw", (-3, 28.5, -6.5), (3, 38.5, -0.5), 0.33, jaw)
    c.part("hair", (-5.5, 28, -6.5), (6, 42.5, 4.5), 0.33, hair)

    for side, sx in (("l", 1), ("r", -1)):
        S, E, W = V(sx * 6.4, 32.6, 1.4), V(sx * 8.4, 22.0, 0.2), V(sx * 8.8, 11.2, -1.4)
        H, K, Ak = V(sx * 2.8, 18.3, 0), V(sx * 3.1, 10.4, -1.0), V(sx * 3.0, 2.6, 0.2)
        c.bone(f"arm_{side}", tuple(S), "chest")
        c.bone(f"fore_{side}", tuple(E), f"arm_{side}")
        c.bone(f"hand_{side}", tuple(W), f"fore_{side}")
        c.bone(f"thigh_{side}", tuple(H), "waist")
        c.bone(f"shin_{side}", tuple(K), f"thigh_{side}")
        c.bone(f"foot_{side}", tuple(Ak), f"shin_{side}")

        def arm(s, S=S, E=E):
            X, Y, Z = P3(s)
            d = capsule(s, tuple(S), tuple(E), 2.0, 1.5)
            sleeve = d - 0.4
            torn = Y < 24 + vnoise(X, Y, Z, 1.0, 70) * 3
            dd = np.where(torn, d, sleeve)
            return dd + (fbm(X, Y, Z, 1.0, 71) - 0.5) * 0.25, np.where(torn, 1, 2)

        def fore(s, E=E, W=W):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(E), tuple(W), 1.45, 1.05), sphere(s, tuple(E), 1.6), 0.6)
            # peeling: flaps of skin hanging off
            flaps = strands(s, [tuple(E + (W - E) * t + V(0, 0, 1.0)) for t in (0.3, 0.55, 0.8)], 2.4, 0.4, 0.15, 72 + int(sx))
            return union(d, flaps) + (fbm(X, Y, Z, 0.8, 73) - 0.5) * 0.2, 1

        def hand(s, W=W, sx=sx):
            X, Y, Z = P3(s)
            palm = ellipsoid(s, tuple(W + V(0, -1.6, -0.2)), (1.3, 1.9, 0.75))
            d = palm
            mat = np.ones_like(X, dtype=np.int16)
            for k in range(4):
                base = W + V(sx * (-0.9 + k * 0.6), -3.2, -0.3)
                tip = base + V(sx * (-0.4 + k * 0.25), -4.6 + abs(k - 1.5) * 0.6, -1.0)
                f = capsule(s, tuple(base), tuple(tip), 0.42, 0.2)
                d = smin(d, f, 0.3)
                nail = sphere(s, tuple(tip + V(0, 0.2, -0.1)), 0.32)
                d = union(d, nail)
                mat = np.where(nail <= d + 0.01, 10, mat)
            thumb = capsule(s, tuple(W + V(-sx * 1.0, -1.2, -0.6)), tuple(W + V(-sx * 1.6, -3.6, -1.4)), 0.45, 0.25)
            d = smin(d, thumb, 0.3)
            return d, mat

        def thigh(s, H=H, K=K):
            X, Y, Z = P3(s)
            d = capsule(s, tuple(H), tuple(K), 2.1, 1.6)
            return d + (fbm(X, Y, Z, 1.0, 74) - 0.5) * 0.25, 5

        def shin(s, K=K, Ak=Ak):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(K), tuple(Ak), 1.6, 1.15), sphere(s, tuple(K), 1.8), 0.5)
            # the trousers in rags at the ankle
            frayed = Y < 4.2 + vnoise(X, Y, Z, 0.7, 75) * 1.6
            return d + (fbm(X, Y, Z, 1.0, 76) - 0.5) * 0.25, np.where(frayed, 1, 5)

        def foot(s, Ak=Ak):
            X, Y, Z = P3(s)
            d = smin(ellipsoid(s, tuple(Ak + V(0, -1.4, -1.5)), (1.6, 1.3, 2.8)), sphere(s, tuple(Ak), 1.25), 0.6)
            d = np.maximum(d, -Y)
            for k in range(4):
                toe = sphere(s, tuple(Ak + V(-1.0 + k * 0.65, -2.0, -4.0)), 0.55)
                d = smin(d, toe, 0.3)
            return d + (fbm(X, Y, Z, 0.7, 77) - 0.5) * 0.15, 1

        c.part(f"arm_{side}", tuple(np.minimum(S, E) - 2.6), tuple(np.maximum(S, E) + 2.6), 0.5, arm)
        c.part(f"fore_{side}", tuple(np.minimum(W, E) - 2.6), tuple(np.maximum(W, E) + 2.6), 0.4, fore)
        c.part(f"hand_{side}", tuple(W + V(-2.6, -9.5, -3.6)), tuple(W + V(2.6, 0.6, 1.6)), 0.25, hand)
        c.part(f"thigh_{side}", tuple(np.minimum(H, K) - 2.6), tuple(np.maximum(H, K) + 2.6), 0.5, thigh)
        c.part(f"shin_{side}", tuple(np.minimum(K, Ak) - 2.2), tuple(np.maximum(K, Ak) + 2.2), 0.5, shin)
        c.part(f"foot_{side}", tuple(Ak + V(-2.2, -2.6, -5.2)), tuple(Ak + V(2.2, 1.6, 1.6)), 0.33, foot)
    return c


# ============================================================================ the Tide Mother
def tide_mother():
    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 7.0, 3)
        n2 = vnoise(x, y, z, 2.0, 4)
        v = 0.3 + 0.5 * n1 + 0.2 * n2
        skin = ramp(v, [(0, "#1e1a1c"), (0.4, "#5a5458"), (0.7, "#86807c"), (1, "#aaa298")])
        veins = np.clip(1 - np.abs(vnoise(x * 1.3, y * 0.35, z * 1.3, 3.0, 11) - 0.5) * 16, 0, 1) * 0.55
        skin = skin * (1 - veins[:, None]) + veins[:, None] * np.array([50, 60, 96])
        # the blood line: everything low on her is soaked red
        soak = np.clip((22 - y) / 18, 0, 1)
        skin = skin * (1 - soak[:, None] * 0.7) + soak[:, None] * np.array([110, 10, 12]) * 0.7
        hair = ramp(n2, [(0, "#040202"), (0.55, "#140606"), (0.8, "#2a0a0a"), (1, "#4a1212")])
        hair += (wet(N) * 50 * np.clip(n2 - 0.45, 0, 1))[:, None] * np.array([1.0, 0.45, 0.45])
        hsoak = np.clip((14 - y) / 14, 0, 1)
        hair = hair * (1 - hsoak[:, None] * 0.6) + hsoak[:, None] * np.array([80, 4, 6]) * 0.6
        dark = ramp(n2, [(0, "#000000"), (1, "#200404")])
        teeth = ramp(n2, [(0, "#6a5a40"), (0.6, "#b8a888"), (1, "#e0d4b8")])
        gum = ramp(n2, [(0, "#3a0808"), (1, "#7a1a1a")])
        nail = ramp(n2, [(0, "#0a0808"), (1, "#3a2a2a")])
        table = {1: skin, 3: hair, 6: dark, 7: teeth, 8: gum, 10: nail}
        out = skin
        for k, c in table.items():
            out = np.where((mat == k)[:, None], c, out)
        return out * (0.45 + 0.55 * ao)[:, None]

    c = Creature("tide_mother", paint, 1024)
    c.bone("root", (0, 0, 0))
    c.bone("body", (0, 0, 0), "root")
    c.bone("chest", (0, 48, 2), "body", rotation=[8, 0, 0])
    c.bone("neck", (0, 84, 4), "chest", rotation=[14, 0, 0])
    c.bone("head", (0, 96, 0), "neck")
    c.bone("jaw", (0, 98, -9), "head")
    c.bone("hair_front", (0, 116, -4), "head")
    c.bone("hair_back", (0, 116, 4), "head")
    c.bone("hair_pool", (0, 0, 0), "root")

    def body(s):
        X, Y, Z = P3(s)
        d = capsule(s, (0, -12, 2), (0, 46, 1), 10, 10.5)
        d = ssub(d, ellipsoid(s, (0, 30, -12), (9, 12, 4)), 3)          # sunken belly
        d = np.maximum(d, -12 - Y)
        return d + (fbm(X, Y, Z, 4, 21) - 0.5) * 0.9, 1

    def chest(s):
        X, Y, Z = P3(s)
        cage = ellipsoid(s, (0, 62, 2), (17, 20, 11))
        ph = Y * 0.55 + np.abs(X) * 0.18
        rib = (0.5 + 0.5 * np.sin(ph)) ** 3 * np.clip((Y - 46) / 6, 0, 1) * np.clip((78 - Y) / 6, 0, 1)
        cage = cage + rib * 1.8
        sh = capsule(s, (-21, 79, 4), (21, 79, 4), 6.5)
        d = smin(cage, sh, 6)
        d = smin(d, capsule(s, (0, 80, -6), (0, 54, -9), 2.2, 1.6), 2)
        for k in range(9):
            d = smin(d, sphere(s, (0, 50 + k * 4.5, 12.5), 2.2), 1.5)     # spine knuckles
        return d + (fbm(X, Y, Z, 4, 22) - 0.5) * 0.9, 1

    def neck(s):
        X, Y, Z = P3(s)
        d = capsule(s, (0, 78, 4), (0, 100, -1), 5.5, 4.4)
        d = smin(d, union(capsule(s, (3, 82, -1), (1.8, 98, -5), 1.5), capsule(s, (-3, 82, -1), (-1.8, 98, -5), 1.5)), 1)
        return d + (fbm(X, Y, Z, 3, 23) - 0.5) * 0.6, 1

    MOUTH_Y = 101.5

    def head(s):
        X, Y, Z = P3(s)
        d = ellipsoid(s, (0, 106, -2), (9.5, 13, 10.5))
        d = smin(d, ellipsoid(s, (0, 100, -6), (8.5, 6, 7.5)), 3)
        # the mouth: ear to ear, lipless; above it the hair covers everything
        mouth = np.maximum(np.abs(Y - MOUTH_Y) - (0.8 + 1.5 * np.clip(1 - (X / 9) ** 2, 0, 1)), -(Z + 4))
        mouth = np.maximum(mouth, np.abs(X) - 9.2)
        d = cut(d, mouth)
        mat = np.where(mouth < 1.0, 8, 1)
        mat = np.where(mouth < 0.6, 6, mat)
        teeth = None
        for row, sy in ((MOUTH_Y + 2.2, -1), (MOUTH_Y - 2.2, 1)):
            for k in range(-8, 9):
                xx = k * 1.05
                zz = -2 - 9.0 * math.sqrt(max(0.0, 1 - (xx / 10.5) ** 2))
                t = capsule(s, (xx, row, zz + 0.6), (xx, row + sy * (1.5 + 0.5 * (k % 2)), zz + 0.4), 0.38, 0.06)
                teeth = t if teeth is None else union(teeth, t)
        d = union(d, teeth)
        mat = np.where(teeth <= d + 0.01, 7, mat)
        return d + (fbm(X, Y, Z, 2.5, 24) - 0.5) * 0.5, mat

    def hair_front(s):
        X, Y, Z = P3(s)
        # a curtain over the face, parted only over the mouth, falling to the surface
        roots = []
        for ring, rr in ((0, 13.2), (1, 12.0)):
            for k in range(36):
                a = -math.pi + 0.05 + (k + ring * 0.5) * ((math.pi - 0.1) / 35)
                x, z = math.cos(a) * rr, -2 + math.sin(a) * (rr + 1.5)
                roots.append((x, 114 - abs(x) * 0.3 - ring, z - 0.6))
        d = strands(s, roots, 112, 0.95, 0.55, 81, 3.0, spread=2.6)
        # the parting over the mouth: the strands swept aside there
        part = np.maximum(np.abs(X) - 6.5, np.abs(Y - MOUTH_Y) - 3.0)
        d = np.maximum(d, -np.where(Z < -6, part, 50.0) - 0.0)
        d = np.maximum(d, -ellipsoid(s, (0, 104, -2), (9.0, 12.5, 10.0)))
        return np.maximum(d, -2 - Y), 3

    def hair_back(s):
        X, Y, Z = P3(s)
        roots = []
        for ring, rr in ((0, 10.8), (1, 9.5)):
            for k in range(30):
                a = 0.05 + (k + ring * 0.5) * ((math.pi - 0.1) / 29)
                roots.append((math.cos(a) * rr, 116 - abs(math.cos(a)) * 3 - ring, -2 + math.sin(a) * rr))
        d = strands(s, roots, 116, 1.1, 0.7, 82, 3.2, spread=3.0)
        scalp = ellipsoid(s, (0, 107.5, -1.8), (10.4, 13.6, 11.4))
        scalp = np.maximum(scalp, -np.maximum(Y - 104, Z + 1))
        d = smin(d, scalp, 1.5)
        return np.maximum(d, -2 - Y), 3

    def hair_pool(s):
        X, Y, Z = P3(s)
        # spreading on the blood round her, in long strands, all the way out
        r = np.sqrt(X ** 2 + Z ** 2)
        a = np.arctan2(Z, X)
        strand = np.abs(np.sin(a * 28 + r * 0.06 + vnoise(X, Y, Z, 6, 90) * 3)) - 0.38
        d = np.maximum(np.abs(Y + 0.3) - 0.5, strand * (2 + r * 0.04))
        d = np.maximum(d, r - 46 - vnoise(X, Y, Z, 9, 91) * 12)
        d = np.maximum(d, 11 - r)
        return d, 3

    c.part("body", (-15, -12, -14), (15, 50, 15), 1.0, body)
    c.part("chest", (-28, 40, -13), (28, 86, 16), 1.0, chest)
    c.part("neck", (-8, 76, -8), (8, 102, 10), 1.0, neck)
    c.part("head", (-12, 90, -15), (12, 121, 10), 0.5, head)
    c.part("hair_front", (-28, -2, -26), (28, 118, 2), 1.0, hair_front)
    c.part("hair_back", (-28, -2, -16), (28, 123, 24), 1.0, hair_back)
    c.part("hair_pool", (-70, -1, -70), (70, 1, 70), 1.0, hair_pool)

    for side, sx in (("l", 1), ("r", -1)):
        S, E, W = V(sx * 22, 79, 4), V(sx * 42, 46, -4), V(sx * 52, 6, -14)
        c.bone(f"arm_{side}", tuple(S), "chest")
        c.bone(f"fore_{side}", tuple(E), f"arm_{side}")
        c.bone(f"hand_{side}", tuple(W), f"fore_{side}")

        def arm(s, S=S, E=E):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(S), tuple(E), 5.0, 3.4), sphere(s, tuple(S), 6), 3)
            d = smin(d, sphere(s, tuple(E), 3.8), 1.5)
            return d + (fbm(X, Y, Z, 3, 31) - 0.5) * 0.7, 1

        def fore(s, E=E, W=W):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(E), tuple(W), 3.3, 2.2), sphere(s, tuple(W), 2.6), 1)
            return d + (fbm(X, Y, Z, 3, 32) - 0.5) * 0.6, 1

        def hand(s, W=W, sx=sx):
            X, Y, Z = P3(s)
            palm = ellipsoid(s, tuple(W + V(0, -2.5, -2.5)), (3.4, 2.0, 3.8))
            d = palm
            mat = np.ones_like(X, dtype=np.int16)
            for k in range(5):
                a = (-0.9 + k * 0.45) * sx
                base = W + V(math.sin(a) * 3, -3.0, -5 - math.cos(a) * 1.5)
                mid = base + V(math.sin(a) * 4, -2.0, -6)
                tip = mid + V(math.sin(a) * 2, -4.5, -3)
                f = union(capsule(s, tuple(base), tuple(mid), 0.95, 0.7), capsule(s, tuple(mid), tuple(tip), 0.7, 0.3))
                d = smin(d, f, 0.8)
                nail = capsule(s, tuple(tip + V(0, 0.8, 0.6)), tuple(tip + V(0, -1.2, -0.6)), 0.4, 0.15)
                d = union(d, nail)
                mat = np.where(nail <= d + 0.01, 10, mat)
            # webbing between the fingers
            web = np.maximum(ellipsoid(s, tuple(W + V(0, -4.5, -9)), (6, 1.2, 6)), -Y + W[1] - 7)
            d = smin(d, web, 0.6)
            return d, mat

        c.part(f"arm_{side}", tuple(np.minimum(S, E) - 7), tuple(np.maximum(S, E) + 7), 1.0, arm)
        c.part(f"fore_{side}", tuple(np.minimum(E, W) - 4.5), tuple(np.maximum(E, W) + 4.5), 1.0, fore)
        c.part(f"hand_{side}", tuple(W + V(-10, -14, -22)), tuple(W + V(10, 3, 4)), 0.5, hand)
    return c


CREATURES = {"drowned": drowned, "tide_mother": tide_mother}

if __name__ == "__main__":
    for n in sys.argv[1:] or list(CREATURES):
        CREATURES[n]().build(A)
