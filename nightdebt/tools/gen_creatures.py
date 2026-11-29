"""The things of NIGHT DEBT, sculpted as distance fields (one field per bone), voxelised and painted texel by texel.

sleepless      - born of the nights you skipped: too tall, too thin, wrapped in a bedsheet; two lidless eyes that never close
ilmen          - the Keeper, last of the Sealers: a hooded robe, a cracked porcelain mask with a keyhole, a staff and its lantern
echo           - a shadow of who you were: your shape, smeared, two white eyes, smoke coming off its edges
awake_villager - a villager who will not sleep: hollow cheeks, red eyes, a candle shaking in both hands
"""
import os, sys
import numpy as np
import ckit
from ckit import Creature, fbm, vnoise, ramp
from vox import sphere, ellipsoid, capsule, box, union, smooth_union, cut, chain, arc

A = os.path.join(os.path.dirname(__file__), "..", "common", "src", "main", "resources", "assets", "nightdebt")
CREATURES = {}


def smin(a, b, k): return smooth_union(a, b, k)
def ssub(a, b, k): return -smooth_union(-a, b, k)
def P3(s): return s.X, s.Y, s.Z


def shade(out, ao, lo=0.45):
    return out * (lo + (1 - lo) * np.clip(ao, 0, 1.1))[:, None]


# ============================================================================ the Sleepless
def sleepless():
    EYE = {1: np.array([1.05, 40.6, -2.05]), -1: np.array([-1.05, 40.6, -2.05])}

    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 2.2, 301)
        n2 = vnoise(x, y, z, 0.4, 302)
        skin = ramp(0.6 * n1 + 0.4 * n2, [(0, "#4a5058"), (0.5, "#7c848c"), (1, "#a8b0b4")])
        # veins under the skin, darker where it is stretched thin
        vein = np.clip((np.abs(vnoise(x * 1.4, y * 0.6, z * 1.4, 1.0, 303) - 0.5) < 0.035).astype(float) * 0.8, 0, 1)
        skin = skin * (1 - vein[:, None] * 0.45) + np.array([[40, 52, 70]]) * vein[:, None] * 0.45
        sheet = ramp(0.5 * n1 + 0.5 * vnoise(x * 0.3, y * 2.5, z * 0.3, 1.0, 304), [(0, "#4a463e"), (0.5, "#7a7466"), (1, "#a49c88")])
        # old stains on the sheet, the shape of a sleeper
        stain = np.clip((fbm(x, y, z, 6, 305) - 0.58) * 3.5, 0, 0.6)[:, None]
        sheet = sheet * (1 - stain) + np.array([[96, 84, 64]]) * stain
        seam = ramp(n2, [(0, "#2a1c1c"), (1, "#5a3a38")])
        nails = ramp(n2, [(0, "#1c1c20"), (1, "#3a3a40")])
        out = skin
        for m_, col in ((2, sheet), (3, seam), (4, nails)):
            out = np.where((mat == m_)[:, None], col, out)
        # the eyes: white, wet, a pinprick pupil, a raw red rim
        side = np.where(x > 0, 1, -1)
        ex = np.where(side > 0, EYE[1][0], EYE[-1][0])
        r = np.sqrt((x - ex) ** 2 + (y - EYE[1][1]) ** 2)
        eye = ramp(np.clip(r / 1.05, 0, 1), [(0, "#050505"), (0.12, "#050505"), (0.16, "#d8d4cc"), (0.82, "#e8e2d8"), (0.92, "#8a2020"), (1, "#5a1010")])
        out = np.where((mat == 5)[:, None], eye, out)
        return np.where((mat == 5)[:, None], out, shade(out, ao, 0.4))

    c = Creature("sleepless", paint, 1024)
    c.bone("root", (0, 0, 0))
    c.bone("hips", (0, 21.5, 0), "root")
    c.bone("spine", (0, 25.0, 0.4), "hips")
    c.bone("chest", (0, 30.0, 0.8), "spine")
    c.bone("neck", (0, 35.2, 0.2), "chest")
    c.bone("head", (0, 38.0, -0.4), "neck")
    c.bone("shroud", (0, 35.0, 0.5), "chest")
    c.bone("tatters", (0, 22.0, 1.0), "hips")

    def hips(s):
        X, Y, Z = P3(s)
        d = ellipsoid(s, (0, 21.6, 0.3), (2.6, 1.8, 1.7))
        d = d + (fbm(X, Y, Z, 1.2, 306) - 0.5) * 0.25
        return d, 1

    def spine(s):
        X, Y, Z = P3(s)
        # a starved belly: ribs pressing through
        d = capsule(s, (0, 22.5, 0.5), (0, 28.5, 0.9), 1.9, 2.2)
        ribs = np.sin(Y * 3.4) * 0.12 * (Y > 25.5)
        return d + ribs + (fbm(X, Y, Z, 1.0, 307) - 0.5) * 0.22, 1

    def chest(s):
        X, Y, Z = P3(s)
        d = ellipsoid(s, (0, 31.2, 0.9), (3.4, 3.0, 2.0))
        d = smin(d, capsule(s, (-3.6, 33.6, 0.9), (3.6, 33.6, 0.9), 1.2), 1.0)
        ribs = np.sin(Y * 3.2) * 0.14 * (Z < 0) * (Y < 33)
        return d + ribs + (fbm(X, Y, Z, 1.0, 308) - 0.5) * 0.25, 1

    def neck(s):
        X, Y, Z = P3(s)
        # too long, a little bent forward
        d = chain(s, [(0, 34.5, 0.6), (0, 36.2, 0.2), (0, 38.2, -0.3)], 0.95, 0.8)
        return d + (fbm(X, Y, Z, 0.8, 309) - 0.5) * 0.15, 1

    def head(s):
        X, Y, Z = P3(s)
        skull = ellipsoid(s, (0, 41.2, 0.2), (2.3, 3.4, 2.5))
        skull = smin(skull, ellipsoid(s, (0, 38.9, -0.6), (1.5, 1.6, 1.7)), 1.0)     # a long narrow jaw
        # deep sockets the eyes bulge out of
        for sx in (1, -1):
            skull = ssub(skull, ellipsoid(s, tuple(EYE[sx] + [0, 0, -0.3]), (1.2, 1.15, 0.9)), 0.3)
        eyes = union(*[ellipsoid(s, tuple(EYE[sx]), (1.0, 1.0, 0.75)) for sx in (1, -1)])
        # no mouth: a seam of stitched skin across where it should be
        seam = np.maximum(box(s, (0, 38.4, -1.95), (0.95, 0.12, 0.35)), -box(s, (0, 38.4, -2.4), (2, 1, 0.12)))
        stitches = union(*[box(s, (sx * 0.32 * k, 38.4, -2.05), (0.07, 0.38, 0.12)) for k in (0, 1, 2) for sx in (1, -1)])
        d = union(skull, eyes, seam, stitches)
        mat = np.where(eyes <= d + 0.01, 5, np.where(union(seam, stitches) <= d + 0.01, 3, 1))
        return d, mat

    def shroud(s):
        """a bedsheet over the shoulders, wrapped once round, hanging open at the front"""
        X, Y, Z = P3(s)
        r = np.sqrt(X ** 2 + (Z - 0.9) ** 2)
        hang = 3.9 + np.clip((34.5 - Y) * 0.06, 0, 1.2)
        d = np.abs(r - hang) - 0.25
        d = np.maximum(d, Y - 35.6 + 0.35 * np.abs(X))
        tear = 22.5 + vnoise(X * 0.6, 0, Z * 0.6, 1.0, 310) * 6
        d = np.maximum(d, tear - Y)
        # open at the front: a slit wide at the bottom
        d = np.maximum(d, -(np.abs(X) - (0.4 + np.clip(33 - Y, 0, 9) * 0.28)) * (Z < 0.9) - 50 * (Z >= 0.9))
        holes = vnoise(X * 1.4, Y * 1.4, Z * 1.4, 1.0, 311) > 0.8
        d = np.where(holes, 50.0, d)
        return d, 2

    def tatters(s):
        X, Y, Z = P3(s)
        r = np.sqrt(X ** 2 + (Z - 1.0) ** 2)
        d = np.abs(r - 3.6) - 0.22
        strip = np.abs(np.sin(np.arctan2(Z - 1.0, X) * 7)) > 0.45
        bottom = 13.0 + vnoise(X * 0.9, 0, Z * 0.9, 1.0, 312) * 7
        d = np.where(strip, d, 50.0)
        d = np.maximum(d, np.maximum(Y - 22.8, bottom - Y))
        d = np.maximum(d, -(Z - 0.6))      # only at the back and sides
        return d, 2

    c.part("hips", (-3.2, 19.4, -2), (3.2, 23.8, 2.6), 0.33, hips)
    c.part("spine", (-2.6, 21.8, -1.8), (2.6, 30, 3.4), 0.33, spine)
    c.part("chest", (-5.2, 27.6, -1.6), (5.2, 35, 3.4), 0.33, chest)
    c.part("neck", (-1.4, 33.8, -1.6), (1.4, 39.0, 1.8), 0.25, neck)
    c.part("head", (-2.8, 36.6, -3.2), (2.8, 45, 3.0), 0.2, head)
    c.part("shroud", (-5.6, 21.5, -4.0), (5.6, 36.2, 5.8), 0.33, shroud)
    c.part("tatters", (-4.4, 12, -3.4), (4.4, 23.2, 5.2), 0.33, tatters)

    for side, sx in (("l", 1), ("r", -1)):
        S_, E_, W_ = np.array([sx * 4.0, 33.4, 0.9]), np.array([sx * 4.6, 25.6, 1.2]), np.array([sx * 4.4, 17.8, 0.4])
        H_, K_, A_ = np.array([sx * 1.5, 21.0, 0.3]), np.array([sx * 1.7, 11.2, -1.4]), np.array([sx * 1.6, 1.6, 0.6])
        c.bone(f"arm_{side}", tuple(S_), "chest")
        c.bone(f"fore_{side}", tuple(E_), f"arm_{side}")
        c.bone(f"hand_{side}", tuple(W_), f"fore_{side}")
        c.bone(f"thigh_{side}", tuple(H_), "hips")
        c.bone(f"shin_{side}", tuple(K_), f"thigh_{side}")
        c.bone(f"foot_{side}", tuple(A_), f"shin_{side}")

        def arm(s, S_=S_, E_=E_):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(S_), tuple(E_), 0.95, 0.7), sphere(s, tuple(S_), 1.15), 0.5)
            d = smin(d, sphere(s, tuple(E_), 0.85), 0.3)       # a knob of an elbow
            return d + (fbm(X, Y, Z, 0.8, 313) - 0.5) * 0.15, 1

        def fore(s, E_=E_, W_=W_):
            X, Y, Z = P3(s)
            d = capsule(s, tuple(E_), tuple(W_), 0.72, 0.5)
            return d + (fbm(X, Y, Z, 0.8, 314) - 0.5) * 0.12, 1

        def hand(s, W_=W_, sx=sx):
            X, Y, Z = P3(s)
            palm = ellipsoid(s, tuple(W_ + [0, -1.0, -0.1]), (0.3, 1.0, 0.65))
            d = palm
            nails = 50.0
            # four fingers far too long, each with a dark nail
            for k, dz in enumerate((-0.55, -0.18, 0.18, 0.55)):
                ln = 4.4 - abs(dz) * 1.6
                tip = W_ + [sx * 0.15, -1.6 - ln, dz * 1.3 - 0.4]
                f = chain(s, [tuple(W_ + [0, -1.6, dz]), tuple(W_ + [sx * 0.1, -1.6 - ln * 0.55, dz * 1.15 - 0.2]), tuple(tip)], 0.24, 0.13)
                d = smin(d, f, 0.15)
                nails = np.minimum(nails, ellipsoid(s, tuple(tip), (0.16, 0.32, 0.16)))
            thumb = capsule(s, tuple(W_ + [0, -0.7, -0.55]), tuple(W_ + [-sx * 0.2, -2.4, -1.3]), 0.22, 0.13)
            d = smin(d, thumb, 0.15)
            d2 = union(d, nails)
            return d2, np.where(nails <= d2 + 0.01, 4, 1)

        def thigh(s, H_=H_, K_=K_):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(H_), tuple(K_), 1.15, 0.8), sphere(s, tuple(H_ + [0, 0.3, 0]), 1.3), 0.6)
            return d + (fbm(X, Y, Z, 0.9, 315) - 0.5) * 0.18, 1

        def shin(s, K_=K_, A_=A_):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(K_), tuple(A_), 0.85, 0.6), sphere(s, tuple(K_), 0.95), 0.3)
            return d + (fbm(X, Y, Z, 0.9, 316) - 0.5) * 0.15, 1

        def foot(s, A_=A_, sx=sx):
            X, Y, Z = P3(s)
            d = capsule(s, tuple(A_ + [0, 0.4, 0.3]), tuple(A_ + [0, -1.0, -0.4]), 0.65, 0.6)
            for dx in (-0.45, -0.15, 0.15, 0.45):
                d = smin(d, capsule(s, tuple(A_ + [dx, -1.2, -0.8]), tuple(A_ + [dx * 1.3, -1.35, -3.6]), 0.24, 0.16), 0.2)
            d = np.maximum(d, -(Y - 0.0))
            return d, 1

        c.part(f"arm_{side}", tuple(np.minimum(S_, E_) - 1.6), tuple(np.maximum(S_, E_) + 1.6), 0.3, arm)
        c.part(f"fore_{side}", tuple(np.minimum(E_, W_) - 1.2), tuple(np.maximum(E_, W_) + 1.2), 0.25, fore)
        c.part(f"hand_{side}", tuple(W_ - [1.2, 7.6, 3.0]), tuple(W_ + [1.2, 0.4, 1.2]), 0.18, hand)
        c.part(f"thigh_{side}", tuple(np.minimum(H_, K_) - 1.6), tuple(np.maximum(H_, K_) + 1.6), 0.3, thigh)
        c.part(f"shin_{side}", tuple(np.minimum(K_, A_) - 1.3), tuple(np.maximum(K_, A_) + 1.3), 0.3, shin)
        c.part(f"foot_{side}", tuple(A_ - [1.2, 1.7, 4.2]), tuple(A_ + [1.2, 1.2, 1.2]), 0.2, foot)
    return c


# ============================================================================ Ilmen, the Keeper
def ilmen():
    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 2.0, 321)
        n2 = vnoise(x, y, z, 0.35, 322)
        weave = vnoise(x * 2.5, y * 5, z * 2.5, 1.0, 323)
        robe = ramp(0.45 * n1 + 0.55 * weave, [(0, "#0e0c1c"), (0.5, "#1c1a36"), (1, "#2c2a52")])
        # seal glyphs sewn in silver along the hems and down the front
        g = (np.abs(np.sin(x * 2.1) * np.sin(y * 1.7)) > 0.82) & (((y % 6) < 0.8) | ((np.abs(x) < 0.9) & (z < 0)))
        robe = np.where(g[:, None], ramp(n2, [(0, "#6a6a7a"), (1, "#b8b8c8")]), robe)
        mask = ramp(0.7 * n2 + 0.3 * n1, [(0, "#b8b0a0"), (0.6, "#e4dccc"), (1, "#f4eee2")])
        crack = np.abs(vnoise(x * 2, y * 2, z * 2, 1.0, 324) - 0.5) < 0.04
        mask = np.where(crack[:, None], np.array([[255, 196, 90]]), mask)         # light leaking through the cracks
        beard = ramp(0.6 * vnoise(x * 0.4, y * 3, z * 0.4, 1.0, 325) + 0.4 * n2, [(0, "#5a5a54"), (1, "#c8c4b8")])
        skin = ramp(n1, [(0, "#8a7c70"), (1, "#c4b4a4")])
        wood = ramp(0.5 * vnoise(x * 0.3, y * 2, z * 0.3, 1, 326) + 0.5 * n2, [(0, "#1c120a"), (1, "#4a3220")])
        metal = ramp(n2, [(0, "#2a2620"), (0.6, "#6a5a3a"), (1, "#a8925a")])
        flame = ramp(n2, [(0, "#ff9a30"), (1, "#fff0b0")])
        keyhole = np.array([[8, 6, 4]])
        out = robe
        for m_, col in ((2, mask), (3, beard), (4, skin), (5, wood), (6, metal), (7, flame)):
            out = np.where((mat == m_)[:, None], col, out)
        out = np.where((mat == 8)[:, None], keyhole, out)
        glow = (mat == 7) | ((mat == 2) & crack)
        return np.where(glow[:, None], out, shade(out, ao, 0.42))

    c = Creature("ilmen", paint, 1024)
    c.bone("root", (0, 0, 0))
    c.bone("robe", (0, 18.0, 0), "root")
    c.bone("chest", (0, 22.0, 0.4), "robe")
    c.bone("neck", (0, 30.5, 0.4), "chest")
    c.bone("head", (0, 32.0, 0.2), "neck")
    c.bone("hood", (0, 35.0, 0.8), "head")
    c.bone("beard", (0, 30.8, -1.8), "head")
    c.bone("keys", (2.4, 18.2, -1.6), "robe")

    def robe(s):
        X, Y, Z = P3(s)
        # a long cone of cloth, flaring to the ground, heavy folds
        r = np.sqrt(X ** 2 + (Z - 0.3) ** 2)
        rad = 2.6 + np.clip(22 - Y, 0, 22) * 0.16
        fold = np.sin(np.arctan2(Z, X) * 9 + Y * 0.15) * 0.25
        d = r - rad - fold
        d = np.maximum(d, np.maximum(-Y + 0.2, Y - 22.5))
        hem = vnoise(X * 0.8, 0, Z * 0.8, 1.0, 327) * 1.2
        d = np.maximum(d, -(Y - hem * 0.6))
        belt = np.where(np.abs(Y - 18.4) < 0.5, r - rad - 0.25, 50.0)
        d2 = union(d, belt)
        return d2, np.where(belt <= d2 + 0.01, 6, 1)

    def chest(s):
        X, Y, Z = P3(s)
        d = ellipsoid(s, (0, 25.6, 0.4), (3.3, 4.2, 2.3))
        d = smin(d, capsule(s, (-3.8, 28.8, 0.5), (3.8, 28.8, 0.5), 1.35), 1.3)
        # a mantle over the shoulders
        mantle = np.maximum(ellipsoid(s, (0, 28.2, 0.5), (5.0, 2.6, 3.2)), -(Y - 26.6))
        d = smin(d, mantle, 0.6)
        return d + (fbm(X, Y, Z, 1.0, 328) - 0.5) * 0.25, 1

    def neck(s):
        return capsule(s, (0, 29.8, 0.5), (0, 32.0, 0.3), 1.0, 0.95), 4

    def head(s):
        X, Y, Z = P3(s)
        face = ellipsoid(s, (0, 33.4, 0.3), (2.0, 2.5, 2.2))
        # the mask: a smooth shell over the face, a keyhole where the eyes should be
        mask = np.maximum(ellipsoid(s, (0, 33.5, 0.0), (2.2, 2.7, 2.4)), Z - 0.2)
        hole = union(ellipsoid(s, (0, 34.4, -2.2), (0.45, 0.45, 0.6)), box(s, (0, 33.4, -2.2), (0.22, 0.9, 0.6)))
        mask = ssub(mask, hole, 0.05)
        dark = np.maximum(union(ellipsoid(s, (0, 34.4, -1.9), (0.4, 0.4, 0.3)), box(s, (0, 33.4, -1.9), (0.18, 0.85, 0.3))), -50)
        d = union(face, mask, dark)
        mat = np.where(dark <= d + 0.01, 8, np.where(mask <= d + 0.01, 2, 4))
        return d, mat

    def hood(s):
        X, Y, Z = P3(s)
        outer = ellipsoid(s, (0, 34.6, 0.9), (2.9, 3.4, 3.1))
        inner = ellipsoid(s, (0, 34.0, -0.3), (2.35, 2.9, 2.6))
        d = np.maximum(outer, -inner)
        d = np.maximum(d, -(Z + 1.9 - np.clip(Y - 34, 0, 9) * 0.3))      # open at the face
        point = capsule(s, (0, 37.2, 1.6), (0, 38.6, 3.2), 1.2, 0.3)       # its tip falls back
        d = smin(d, point, 0.6)
        return d, 1

    def beard(s):
        X, Y, Z = P3(s)
        d = chain(s, [(0, 31.2, -1.9), (0, 28.6, -2.6), (0, 25.4, -2.4), (0, 23.0, -1.9)], 1.2, 0.25)
        d = d + (vnoise(X * 1.5, Y * 0.5, Z * 1.5, 1.0, 329) - 0.5) * 0.5
        return d, 3

    def keys(s):
        X, Y, Z = P3(s)
        ring = np.abs(np.sqrt((X - 2.4) ** 2 + (Y - 17.6) ** 2) - 0.7) - 0.12
        ring = np.maximum(ring, np.abs(Z + 1.7) - 0.12)
        ks = 50.0
        for k, a in enumerate((-0.5, 0.0, 0.5)):
            base = np.array([2.4 + np.sin(a) * 0.7, 17.0, -1.7])
            tip = base + [np.sin(a) * 0.5, -2.2, 0]
            ks = np.minimum(ks, union(capsule(s, tuple(base), tuple(tip), 0.14), box(s, tuple(tip + [0.25, 0.2, 0]), (0.25, 0.12, 0.1))))
        d = union(ring, ks)
        return d, 6

    c.part("robe", (-7, 0, -6.5), (7, 23, 7), 0.33, robe)
    c.part("chest", (-5.6, 20.5, -2.6), (5.6, 31.5, 3.8), 0.33, chest)
    c.part("neck", (-1.3, 29.4, -1.0), (1.3, 32.6, 1.8), 0.25, neck)
    c.part("head", (-2.6, 30.5, -2.8), (2.6, 36.4, 2.8), 0.2, head)
    c.part("hood", (-3.4, 30.8, -2.4), (3.4, 39.2, 4.6), 0.25, hood)
    c.part("beard", (-1.8, 22.0, -4.0), (1.8, 31.8, -0.6), 0.25, beard)
    c.part("keys", (1.2, 14.0, -2.2), (3.8, 18.8, -1.2), 0.12, keys)

    for side, sx in (("l", 1), ("r", -1)):
        S_, E_, W_ = np.array([sx * 4.4, 28.6, 0.6]), np.array([sx * 5.6, 23.0, -0.2]), np.array([sx * 5.2, 18.6, -1.6])
        c.bone(f"arm_{side}", tuple(S_), "chest")
        c.bone(f"fore_{side}", tuple(E_), f"arm_{side}")
        c.bone(f"hand_{side}", tuple(W_), f"fore_{side}")

        def arm(s, S_=S_, E_=E_):
            X, Y, Z = P3(s)
            d = smin(capsule(s, tuple(S_), tuple(E_), 1.4, 1.5), sphere(s, tuple(S_), 1.6), 0.6)
            return d + (fbm(X, Y, Z, 1.0, 330) - 0.5) * 0.2, 1

        def fore(s, E_=E_, W_=W_):
            X, Y, Z = P3(s)
            # a wide sleeve, hanging open at the wrist
            d = capsule(s, tuple(E_), tuple(W_), 1.4, 1.9)
            d = np.maximum(d, -capsule(s, tuple(W_ + [0, 0.6, 0.4]), tuple(W_ + [0, -1, 0.9]), 1.2))
            return d + (fbm(X, Y, Z, 1.0, 331) - 0.5) * 0.2, 1

        def hand(s, W_=W_):
            X, Y, Z = P3(s)
            palm = ellipsoid(s, tuple(W_ + [0, -1.0, 0]), (0.45, 0.9, 0.7))
            fing = capsule(s, tuple(W_ + [0, -1.5, 0]), tuple(W_ + [0, -2.8, -0.3]), 0.36, 0.22)
            return smin(palm, fing, 0.3), 4

        c.part(f"arm_{side}", tuple(np.minimum(S_, E_) - 2.2), tuple(np.maximum(S_, E_) + 2.2), 0.33, arm)
        c.part(f"fore_{side}", tuple(np.minimum(E_, W_) - 2.4), tuple(np.maximum(E_, W_) + 2.4), 0.33, fore)
        c.part(f"hand_{side}", tuple(W_ - [1.2, 3.6, 1.4]), tuple(W_ + [1.2, 0.4, 1.2]), 0.2, hand)

    # the staff in the right hand, and the lantern hanging from its crook
    W = np.array([-5.2, 18.6, -1.6])
    c.bone("staff", tuple(W + [0, -1.2, -0.3]), "hand_r")
    c.bone("lantern", (-5.2, 44.0, -3.2), "staff")

    def staff(s):
        X, Y, Z = P3(s)
        shaft = capsule(s, (-5.2, 0.2, -1.9), (-5.2, 43.0, -1.9), 0.42, 0.38)
        crook = chain(s, [(-5.2, 43.0, -1.9), (-5.2, 45.6, -2.2), (-5.2, 46.0, -3.6), (-5.2, 45.0, -3.2)], 0.38, 0.3)
        d = union(shaft, crook) + (vnoise(X, Y * 0.3, Z, 1.0, 332) - 0.5) * 0.12
        return d, 5

    def lantern(s):
        X, Y, Z = P3(s)
        c0 = np.array([-5.2, 41.4, -3.2])
        frame = np.maximum(box(s, tuple(c0), (1.0, 1.4, 1.0)), -box(s, tuple(c0), (0.82, 1.6, 0.82)))
        frame = np.minimum(frame, np.maximum(box(s, tuple(c0), (1.0, 1.4, 1.0)), -box(s, tuple(c0), (1.2, 1.2, 0.82))))
        frame = np.minimum(frame, np.maximum(box(s, tuple(c0), (1.0, 1.4, 1.0)), -box(s, tuple(c0), (0.82, 1.2, 1.2))))
        caps = union(box(s, tuple(c0 + [0, 1.5, 0]), (1.15, 0.2, 1.15)), box(s, tuple(c0 + [0, -1.5, 0]), (1.15, 0.2, 1.15)))
        chainl = capsule(s, tuple(c0 + [0, 1.7, 0]), (-5.2, 44.4, -3.2), 0.12)
        flame = ellipsoid(s, tuple(c0 + [0, -0.2, 0]), (0.4, 0.75, 0.4))
        d = union(frame, caps, chainl, flame)
        return d, np.where(flame <= d + 0.01, 7, 6)

    c.part("staff", (-6.2, 0, -4.6), (-4.2, 46.8, -1.0), 0.25, staff)
    c.part("lantern", (-6.6, 39.4, -4.6), (-3.8, 44.8, -1.8), 0.14, lantern)
    return c


# ============================================================================ an Echo
def echo():
    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 1.6, 341)
        static = vnoise(x * 3, y * 9, z * 3, 1.0, 342)          # horizontal bands, like a bad copy
        body = ramp(0.5 * n1 + 0.5 * static, [(0, "#030306"), (0.6, "#0c0e18"), (1, "#1e2440")])
        edge = np.clip(1.0 - np.clip(ao, 0, 1.0), 0, 1)
        body = body + np.array([[40, 60, 120]]) * (edge[:, None] * 0.6)
        eye = np.array([[235, 240, 255]])
        out = np.where((mat == 2)[:, None], eye, body)
        smoke = ramp(n1, [(0, "#10121c"), (1, "#2a3050")])
        out = np.where((mat == 3)[:, None], smoke, out)
        return out

    c = Creature("echo", paint, 1024)
    c.bone("root", (0, 0, 0))
    c.bone("body", (0, 12.0, 0), "root")
    c.bone("head", (0, 24.0, 0), "body")
    c.bone("wisps", (0, 24.0, 2.0), "body")
    for side, sx in (("l", 1), ("r", -1)):
        c.bone(f"arm_{side}", (sx * 5.0, 22.0, 0), "body")
        c.bone(f"leg_{side}", (sx * 1.9, 12.0, 0), "root")

    def rough(s, d, seed):
        X, Y, Z = P3(s)
        return d + (vnoise(X * 1.2, Y * 1.2, Z * 1.2, 1.0, seed) - 0.5) * 0.5

    def body(s):
        return rough(s, box(s, (0, 18.0, 0), (3.6, 5.6, 1.8)) - 0.35, 343), 1

    def head(s):
        X, Y, Z = P3(s)
        # your head, a little too big and set a little off
        h = box(s, (0.4, 28.4, 0.1), (4.1, 4.1, 4.1)) - 0.5
        h = rough(s, h, 344)
        eyes = union(box(s, (2.0, 28.0, -4.3), (1.0, 0.6, 0.35)), box(s, (-1.3, 28.0, -4.3), (1.0, 0.6, 0.35)))
        d = union(h, eyes)
        return d, np.where(eyes <= d + 0.01, 2, 1)

    def wisps(s):
        X, Y, Z = P3(s)
        d = 50.0
        for k in range(6):
            a = k * 1.05
            p0 = (np.cos(a) * 3.0, 20.0 + (k % 3) * 3.2, 1.6 + np.sin(a) * 0.4)
            p1 = (np.cos(a) * 4.2, 22.5 + (k % 3) * 3.2, 5.5 + k * 0.4)
            d = np.minimum(d, capsule(s, p0, p1, 0.55, 0.08))
        return rough(s, d, 345), 3

    c.part("body", (-4.6, 11.4, -2.8), (4.6, 24.6, 2.8), 0.3, body)
    c.part("head", (-4.4, 23.8, -4.8), (5.2, 33.2, 4.6), 0.3, head)
    c.part("wisps", (-5.4, 18.5, 0.5), (5.4, 31, 8.8), 0.3, wisps)
    for side, sx in (("l", 1), ("r", -1)):
        def arm(s, sx=sx):
            return rough(s, box(s, (sx * 6.0, 17.0, 0), (1.8, 5.6, 1.8)) - 0.3, 346), 1

        def leg(s, sx=sx):
            return rough(s, box(s, (sx * 1.9, 6.0, 0), (1.85, 6.0, 1.85)) - 0.3, 347), 1
        c.part(f"arm_{side}", (sx * 6.0 - 2.6, 10.6, -2.6), (sx * 6.0 + 2.6, 23.4, 2.6), 0.3, arm)
        c.part(f"leg_{side}", (sx * 1.9 - 2.6, 0, -2.6), (sx * 1.9 + 2.6, 12.6, 2.6), 0.3, leg)
    return c


# ============================================================================ an Awake villager
def awake_villager():
    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 1.8, 361)
        n2 = vnoise(x, y, z, 0.35, 362)
        skin = ramp(0.6 * n1 + 0.4 * n2, [(0, "#6a5040"), (0.5, "#9a7a62"), (1, "#b89478")])
        # the hollows: under the eyes and in the cheeks, grey-purple
        hollow = np.clip(1.3 - np.sqrt(((np.abs(x) - 1.6) / 1.8) ** 2 + ((y - 25.9) / 1.0) ** 2), 0, 1) * (z < -2.5)
        skin = skin * (1 - hollow[:, None] * 0.5) + np.array([[60, 40, 60]]) * hollow[:, None] * 0.5
        robe = ramp(0.5 * n1 + 0.5 * vnoise(x * 2, y * 4, z * 2, 1, 363), [(0, "#2a1c12"), (0.5, "#4a3422"), (1, "#5e4430")])
        stain = np.clip((fbm(x, y, z, 4, 364) - 0.6) * 3, 0, 0.5)[:, None]
        robe = robe * (1 - stain) + np.array([[20, 14, 10]]) * stain
        brow = ramp(n2, [(0, "#1a1410"), (1, "#2e241c")])
        wax = ramp(n2, [(0, "#c8bc9c"), (1, "#ece4cc")])
        flame = ramp(n2, [(0, "#ff8a20"), (1, "#fff4c0")])
        out = skin
        for m_, col in ((2, robe), (3, brow), (5, wax), (6, flame)):
            out = np.where((mat == m_)[:, None], col, out)
        # eyes: bloodshot whites, a red iris
        side = np.where(x > 0, 1, -1)
        r = np.sqrt((x - side * 1.6) ** 2 + (y - 27.0) ** 2)
        eye = ramp(np.clip(r / 0.9, 0, 1), [(0, "#100404"), (0.25, "#100404"), (0.3, "#c01818"), (0.6, "#8a1010"), (0.7, "#e8c8c0"), (1, "#c89088")])
        out = np.where((mat == 4)[:, None], eye, out)
        glow = (mat == 6) | (mat == 4)
        return np.where(glow[:, None], out, shade(out, ao, 0.42))

    c = Creature("awake_villager", paint, 1024)
    c.bone("root", (0, 0, 0))
    c.bone("body", (0, 12.0, 0), "root")
    c.bone("head", (0, 24.0, 0), "body")
    c.bone("arms", (0, 21.0, -1.0), "body")
    c.bone("candle", (0, 17.0, -6.0), "arms")
    c.bone("leg_l", (2.0, 12.0, 0), "root")
    c.bone("leg_r", (-2.0, 12.0, 0), "root")

    def body(s):
        X, Y, Z = P3(s)
        d = box(s, (0, 18.0, 0), (4.0, 6.2, 3.0)) - 0.4
        # a robe that hangs lower behind, gaunt shoulders
        d = smin(d, box(s, (0, 9.6, 0.4), (4.1, 3.2, 3.1)) - 0.3, 0.6)
        return d + (fbm(X, Y, Z, 1.2, 365) - 0.5) * 0.35, 2

    def head(s):
        X, Y, Z = P3(s)
        h = box(s, (0, 29.0, 0), (4.0, 5.0, 4.0)) - 0.6
        # hollow cheeks
        for sx in (1, -1):
            h = ssub(h, ellipsoid(s, (sx * 3.4, 26.0, -3.0), (1.2, 1.6, 1.4)), 0.6)
        nose = capsule(s, (0, 27.4, -4.0), (0, 25.0, -5.6), 1.05, 0.95)
        brow = box(s, (0, 28.5, -4.5), (3.3, 0.4, 0.3))
        eyes = union(*[ellipsoid(s, (sx * 1.6, 27.0, -4.45), (0.95, 0.8, 0.35)) for sx in (1, -1)])
        d = union(smin(h, nose, 0.4), brow, eyes)
        mat = np.where(eyes <= d + 0.01, 4, np.where(brow <= d + 0.01, 3, 1))
        return d, mat

    def arms(s):
        X, Y, Z = P3(s)
        # villager arms folded in front, here clutched up to hold the candle
        d = box(s, (0, 17.6, -4.4), (4.2, 1.6, 1.7)) - 0.3
        d = smin(d, capsule(s, (4.0, 21.0, -1.0), (3.6, 17.6, -4.2), 1.5), 0.5)
        d = smin(d, capsule(s, (-4.0, 21.0, -1.0), (-3.6, 17.6, -4.2), 1.5), 0.5)
        hands = union(ellipsoid(s, (1.1, 17.6, -6.1), (1.0, 1.1, 0.9)), ellipsoid(s, (-1.1, 17.6, -6.1), (1.0, 1.1, 0.9)))
        d2 = union(d, hands)
        return d2, np.where(hands <= d2 + 0.01, 1, 2)

    def candle(s):
        X, Y, Z = P3(s)
        wax = capsule(s, (0, 17.0, -6.4), (0, 21.4, -6.4), 0.75, 0.6)
        drip = union(*[capsule(s, (np.cos(a) * 0.65, 21.2, -6.4 + np.sin(a) * 0.65), (np.cos(a) * 0.72, 19.6 - k, -6.4 + np.sin(a) * 0.72), 0.2, 0.25)
                       for k, a in enumerate((0.4, 2.2, 4.1))])
        flame = ellipsoid(s, (0, 22.4, -6.4), (0.35, 0.8, 0.35))
        d = union(wax, drip, flame)
        return d, np.where(flame <= d + 0.01, 6, 5)

    def leg(sx):
        def f(s):
            return box(s, (sx * 2.0, 6.0, 0), (1.9, 6.0, 1.9)) - 0.3, 2
        return f

    c.part("body", (-4.8, 5.8, -3.8), (4.8, 24.8, 4.2), 0.3, body)
    c.part("head", (-4.8, 23.4, -7.2), (4.8, 34.6, 4.8), 0.25, head)
    c.part("arms", (-6.0, 15.4, -8.4), (6.0, 22.8, 0.8), 0.25, arms)
    c.part("candle", (-1.4, 16.4, -7.8), (1.4, 23.6, -5.0), 0.15, candle)
    c.part("leg_l", (0, 0, -2.4), (4.4, 12.4, 2.4), 0.3, leg(1))
    c.part("leg_r", (-4.4, 0, -2.4), (0, 12.4, 2.4), 0.3, leg(-1))
    return c


# ============================================================================ a Sleepwalker
def sleepwalker():
    """someone who went to sleep and never stopped walking: a long stained nightgown, bare grey feet, a nightcap,
    the eyes sewn shut with black thread, the mouth a little open, as if counting"""
    def paint(mat, P, ao, N, tag):
        x, y, z = P[:, 0], P[:, 1], P[:, 2]
        n1 = fbm(x, y, z, 1.8, 371)
        n2 = vnoise(x, y, z, 0.4, 372)
        skin = ramp(0.6 * n1 + 0.4 * n2, [(0, "#6e7270"), (0.5, "#9aa09c"), (1, "#bcc2bc")])
        gown = ramp(0.5 * n1 + 0.5 * vnoise(x * 0.4, y * 3, z * 0.4, 1, 373), [(0, "#4e4a42"), (0.5, "#7a7466"), (1, "#9a9484")])
        # what it has walked through: mud at the hem, something darker down the front
        mud = np.clip((8 - y) / 6, 0, 1) * (0.4 + 0.6 * n2)
        gown = gown * (1 - mud[:, None] * 0.7) + np.array([[52, 40, 30]]) * mud[:, None] * 0.7
        stain = np.clip((fbm(x, y, z, 3, 374) - 0.62) * 4, 0, 0.7) * (z < 0)
        gown = gown * (1 - stain[:, None]) + np.array([[70, 30, 26]]) * stain[:, None]
        cap = ramp(n2, [(0, "#5a5e78"), (1, "#8a8eaa")])
        thread = np.array([[12, 10, 12]])
        mouth = np.array([[20, 8, 10]])
        out = skin
        for m_, col in ((2, gown), (3, cap)):
            out = np.where((mat == m_)[:, None], col, out)
        out = np.where((mat == 4)[:, None], thread, out)
        out = np.where((mat == 5)[:, None], mouth, out)
        return shade(out, ao, 0.42)

    c = Creature("sleepwalker", paint, 1024)
    c.bone("root", (0, 0, 0))
    c.bone("body", (0, 12.0, 0), "root")
    c.bone("hem", (0, 12.0, 0), "body")
    c.bone("neck", (0, 23.5, 0), "body")
    c.bone("head", (0, 24.5, -0.3), "neck")
    c.bone("cap", (0, 30.0, 0.2), "head")
    for side, sx in (("l", 1), ("r", -1)):
        c.bone(f"arm_{side}", (sx * 4.2, 22.0, 0), "body")
        c.bone(f"leg_{side}", (sx * 1.7, 12.0, 0), "root")

    def body(s):
        X, Y, Z = P3(s)
        chest = ellipsoid(s, (0, 19.5, 0), (3.6, 4.4, 2.2))
        chest = smin(chest, capsule(s, (-3.9, 22.2, 0), (3.9, 22.2, 0), 1.1), 0.8)
        folds = np.sin(np.arctan2(Z, X) * 7 + Y * 0.3) * 0.15
        return chest + folds + (fbm(X, Y, Z, 1.0, 375) - 0.5) * 0.2, 2

    def hem(s):
        X, Y, Z = P3(s)
        r = np.sqrt(X ** 2 + Z ** 2 * 1.5)
        rad = 3.0 + np.clip(16 - Y, 0, 16) * 0.12
        folds = np.sin(np.arctan2(Z, X) * 9 + Y * 0.2) * 0.3
        d = r - rad - folds
        bottom = 3.0 + vnoise(X * 0.7, 0, Z * 0.7, 1.0, 376) * 2.0
        d = np.maximum(d, np.maximum(bottom - Y, Y - 16.5))
        # a gown is not solid: hollow it so the legs show from below
        d = np.maximum(d, -(r - rad + 0.6))
        return d, 2

    def neck(s):
        return capsule(s, (0, 22.8, 0), (0, 25.0, -0.2), 0.9, 0.8), 1

    def head(s):
        X, Y, Z = P3(s)
        h = ellipsoid(s, (0, 27.6, -0.3), (2.5, 3.0, 2.6))
        h = smin(h, ellipsoid(s, (0, 25.8, -1.2), (1.6, 1.3, 1.6)), 0.8)
        nose = capsule(s, (0, 27.6, -2.7), (0, 26.6, -3.1), 0.35, 0.3)
        h = smin(h, nose, 0.3)
        # the sewn eyes: shut lids, black thread across them
        thread = 50.0
        for sx in (1, -1):
            h = ssub(h, ellipsoid(s, (sx * 1.0, 28.2, -2.65), (0.75, 0.35, 0.45)), 0.25)
            for k in (-0.45, 0, 0.45):
                thread = np.minimum(thread, box(s, (sx * 1.0 + k, 28.2, -2.45), (0.08, 0.45, 0.1)))
        mouth = ellipsoid(s, (0, 25.6, -2.3), (0.55, 0.45, 0.35))
        h = ssub(h, mouth, 0.2)
        inner = ellipsoid(s, (0, 25.6, -2.0), (0.45, 0.35, 0.3))
        d = union(h, thread, inner)
        mat = np.where(thread <= d + 0.01, 4, np.where(inner <= d + 0.01, 5, 1))
        return d, mat

    def cap(s):
        X, Y, Z = P3(s)
        base = np.maximum(ellipsoid(s, (0, 29.2, 0.0), (2.75, 2.2, 2.85)), 28.6 - Y)
        tail = chain(s, [(0, 31.0, 0.3), (0.6, 32.2, 1.6), (1.6, 31.6, 3.0), (2.2, 30.0, 3.4)], 1.3, 0.35)
        bob = sphere(s, (2.2, 29.6, 3.4), 0.55)
        return union(smin(base, tail, 0.5), bob), 3

    c.part("body", (-5.4, 14.5, -2.8), (5.4, 23.8, 2.8), 0.3, body)
    c.part("hem", (-6.0, 2.5, -5.0), (6.0, 17, 5.0), 0.3, hem)
    c.part("neck", (-1.2, 22.0, -1.4), (1.2, 25.8, 1.2), 0.25, neck)
    c.part("head", (-2.8, 24.2, -3.6), (2.8, 31, 2.6), 0.2, head)
    c.part("cap", (-3.0, 28.2, -3.0), (3.4, 33.2, 4.2), 0.25, cap)
    for side, sx in (("l", 1), ("r", -1)):
        def arm(s, sx=sx):
            X, Y, Z = P3(s)
            # a thin bare arm hanging straight, a long-fingered hand at the end
            d = capsule(s, (sx * 4.3, 21.8, 0), (sx * 4.5, 13.5, 0), 0.9, 0.65)
            hand = ellipsoid(s, (sx * 4.5, 12.6, 0), (0.45, 1.0, 0.75))
            for dz in (-0.45, -0.15, 0.15, 0.45):
                hand = smin(hand, capsule(s, (sx * 4.5, 12.0, dz), (sx * 4.55, 10.0, dz * 1.1), 0.2, 0.13), 0.12)
            sleeve = np.maximum(capsule(s, (sx * 4.3, 22.0, 0), (sx * 4.4, 18.5, 0), 1.25, 1.3), -(Y - 18.3))
            sleeve = np.maximum(sleeve, -capsule(s, (sx * 4.3, 22.0, 0), (sx * 4.4, 17.5, 0), 0.95, 0.95))
            d2 = union(smin(d, hand, 0.25), sleeve)
            return d2, np.where(sleeve <= d2 + 0.01, 2, 1)

        def leg(s, sx=sx):
            X, Y, Z = P3(s)
            d = capsule(s, (sx * 1.7, 12.0, 0), (sx * 1.7, 1.2, 0.1), 0.95, 0.7)
            foot = capsule(s, (sx * 1.7, 0.6, 0.4), (sx * 1.7, 0.5, -1.8), 0.6, 0.5)
            d = smin(d, foot, 0.4)
            return np.maximum(d, -Y), 1
        c.part(f"arm_{side}", (sx * 4.4 - 1.8, 9.2, -1.8), (sx * 4.4 + 1.8, 23.6, 1.8), 0.2, arm)
        c.part(f"leg_{side}", (sx * 1.7 - 1.4, 0, -2.8), (sx * 1.7 + 1.4, 12.6, 1.5), 0.25, leg)
    return c


CREATURES.update(sleepless=sleepless, ilmen=ilmen, echo=echo, awake_villager=awake_villager, sleepwalker=sleepwalker)

if __name__ == "__main__":
    for n in sys.argv[1:] or list(CREATURES):
        CREATURES[n]().build(A)


def echo_alpha():
    """an Echo is half there: its smoke see-through, its eyes not"""
    from PIL import Image
    p = os.path.join(A, "textures", "entity", "echo.png")
    im = Image.open(p).convert("RGBA")
    a = np.array(im)
    lum = a[..., :3].mean(axis=2)
    on = a[..., 3] > 0
    a[..., 3] = np.where(on, np.where(lum > 200, 255, 150), 0)
    Image.fromarray(a, "RGBA").save(p)


if __name__ == "__main__" and (not sys.argv[1:] or "echo" in sys.argv[1:]):
    echo_alpha()
