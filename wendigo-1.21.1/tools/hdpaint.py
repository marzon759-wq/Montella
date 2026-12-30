"""A painted, high-resolution texture for the Wendigo: hair by the strand, bone with its pores, stains and cracks,
leathery skin, wet blood. Same signature as gen_wendigo.paint; works on any texel density."""
import numpy as np

SKIN, BONE, FUR, CLAW, TOOTH, MOSS, HOLE, DARK, EYE, BLOOD, FLESH = range(1, 12)


def _hash(ix, iy, iz, seed):
    v = np.sin(ix * 127.1 + iy * 311.7 + iz * 74.7 + seed * 19.19) * 43758.5453
    return v - np.floor(v)


def vn(x, y, z, seed=0):
    """smooth value noise 0..1"""
    ix, iy, iz = np.floor(x), np.floor(y), np.floor(z)
    fx, fy, fz = x - ix, y - iy, z - iz
    ux, uy, uz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)
    out = 0
    for dx in (0, 1):
        wx = ux if dx else 1 - ux
        for dy in (0, 1):
            wy = uy if dy else 1 - uy
            for dz in (0, 1):
                wz = uz if dz else 1 - uz
                out = out + wx * wy * wz * _hash(ix + dx, iy + dy, iz + dz, seed)
    return out


def fbm(x, y, z, seed=0, oct=4):
    a, f, s, t = 0.5, 1.0, 0, 0
    for o in range(oct):
        s = s + a * vn(x * f, y * f, z * f, seed + o * 7)
        t += a
        a *= 0.5
        f *= 2.03
    return s / t


def C(s):
    s = s.lstrip("#")
    return np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)], float)


def lerp(a, b, t):
    t = np.clip(t, 0, 1)[:, None]
    return a * (1 - t) + b * t


def ramp(t, *cols):
    """a smooth gradient through the colours"""
    cols = [C(c) for c in cols]
    t = np.clip(t, 0, 0.9999) * (len(cols) - 1)
    i = np.floor(t).astype(int)
    f = (t - i)[:, None]
    A = np.array(cols)
    return A[i] * (1 - f) + A[np.minimum(i + 1, len(cols) - 1)] * f


def sstep(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


LIGHT = {"up": 1.12, "north": 1.0, "south": 0.88, "west": 0.94, "east": 0.94, "down": 0.7}


def hair(x, y, z, seed, dense=1.0):
    """strands hanging along y: 0 in the gaps between them .. 1 on a lit hair"""
    s1 = vn(x * 7 * dense, y * 0.55, z * 7 * dense, seed)
    s2 = vn(x * 15 * dense, y * 1.1, z * 15 * dense, seed + 3)
    s3 = vn(x * 30 * dense, y * 2.0, z * 30 * dense, seed + 5)
    return np.clip(0.5 * s1 + 0.3 * s2 + 0.2 * s3, 0, 1)


def paint(mat, P, N, LU, LV, n, face, tag, res=4):
    x, y, z = P[:, 0], P[:, 1], P[:, 2]
    k = len(x)
    big = fbm(x * 0.35, y * 0.35, z * 0.35, mat * 3 + 1, 3)
    if mat == FUR or mat == MOSS:
        hr = hair(x, y, z, 11 if mat == FUR else 21)
        clump = fbm(x * 0.9, y * 0.25, z * 0.9, 13, 3)
        v = sstep(0.25, 0.85, hr * 0.75 + clump * 0.35)
        if mat == FUR:
            col = ramp(v, "#050403", "#0f0a07", "#1a120c", "#281b12", "#3a2a1c")
            guard = sstep(0.7, 0.8, hair(x + 3.3, y, z - 1.7, 17, 1.4)) * sstep(0.45, 0.6, big)
            col = lerp(col, ramp(vn(x * 3, y, z * 3, 18), "#5c4a3a", "#7a6957", "#8f8172"), guard * 0.85)   # grizzled guard hairs
            if tag == "warm":
                col = col * np.array([1.3, 1.08, 0.82]) + np.array([6, 2, 0])
            elif tag == "dark":
                col = col * 0.7
            elif tag == "grey":
                col = lerp(col, col.mean(1, keepdims=True).repeat(3, 1) * 1.25, np.full(k, 0.5))
        else:
            col = ramp(v, "#0b0f0b", "#172017", "#263226", "#3a4838")
    elif mat == SKIN:
        wr = np.abs(vn(x * 2.2, y * 4.0, z * 2.2, 31) - 0.5)                         # wrinkles, mostly across the limbs
        mott = fbm(x * 0.8, y * 0.8, z * 0.8, 32, 4)
        col = ramp(mott, "#120d0b", "#1b1411", "#251b16", "#30241d")
        col = col * (0.75 + 0.25 * sstep(0.0, 0.08, wr))[:, None]
        pores = vn(x * 18, y * 18, z * 18, 33)
        col = col * (0.92 + 0.12 * pores)[:, None]
        frost = sstep(0.62, 0.72, fbm(x * 0.3, y * 0.3, z * 0.3, 34, 3))
        col = lerp(col, C("#4a4a52"), frost * 0.45)
        if tag == "rib":
            col = lerp(col * 1.5 + 6, C("#857560"), np.full(k, 0.35))                 # bone ridges under a thin hide
        if tag == "belly":
            col = col * 0.7
    elif mat == BONE:
        if tag == "antler":
            groove = np.abs(vn(x * 6, y * 0.8, z * 6, 41) - 0.5)
            col = ramp(fbm(x * 0.7, y * 0.5, z * 0.7, 42, 4), "#2e2218", "#4a3726", "#6a543c", "#8c7656")
            col = col * (0.7 + 0.3 * sstep(0.0, 0.12, groove))[:, None]
            tipl = sstep(64, 72, y)                                                     # the tines bleach toward the ends
            col = lerp(col, C("#c9bc9e"), tipl * 0.6)
        else:
            col = ramp(fbm(x * 0.6, y * 0.6, z * 0.6, 43, 4), "#a3977c", "#c2b699", "#d9cfb6", "#ebe4d0")
            stain = sstep(0.5, 0.75, fbm(x * 0.4, y * 0.4, z * 0.4, 44, 3))
            col = lerp(col, col * np.array([0.72, 0.62, 0.48]), stain * 0.8)
            pores = vn(x * 22, y * 22, z * 22, 45)
            col = col * (0.9 + 0.12 * pores)[:, None]
            crack = 1 - sstep(0.0, 0.025, np.abs(fbm(x * 1.2, y * 1.2, z * 1.2, 46, 3) - 0.5))
            col = lerp(col, C("#3a2e22"), crack * 0.9)
            col = lerp(col, col * 0.6, sstep(51.5, 49.5, y) * (z < -3).astype(float))   # brown toward the teeth
    elif mat == TOOTH:
        col = ramp(fbm(x * 2, y * 2, z * 2, 51, 3), "#6e5c3a", "#a8956a", "#cfc29a", "#e2d8b8")
        col = col * (0.85 + 0.15 * vn(x * 12, y * 3, z * 12, 52))[:, None]
    elif mat == CLAW:
        col = ramp(vn(x * 4, y * 4, z * 4, 53), "#050404", "#0f0c0a", "#1c1611")
        gloss = sstep(0.82, 0.9, vn(x * 3, y * 9, z * 3, 54))
        col = lerp(col, C("#4d4540"), gloss * 0.6)
    elif mat == FLESH:
        mar = fbm(x * 1.5, y * 1.5, z * 1.5, 61, 4)
        col = ramp(mar, "#3a0d0b", "#5c1714", "#7e241d", "#9c3a2c")
        fat = 1 - sstep(0.0, 0.05, np.abs(vn(x * 2.5, y * 2.5, z * 2.5, 62) - 0.5))
        col = lerp(col, C("#b8907a"), fat * 0.45)
        if tag == "deep":
            col = col * 0.22                                                    # a dark hollow behind the ribs
    elif mat == BLOOD:
        col = ramp(fbm(x * 2, y * 1, z * 2, 63, 3), "#1e0202", "#360505", "#520909", "#6c0e0c")
        wet = sstep(0.86, 0.93, vn(x * 6, y * 6, z * 6, 64))
        col = lerp(col, C("#b0342a"), wet * 0.7)
    elif mat == HOLE:
        col = ramp(vn(x * 3, y * 3, z * 3, 65), "#010101", "#070506")
    elif mat == DARK:
        col = ramp(vn(x * 3, y * 3, z * 3, 66), "#08080a", "#111114")
    else:
        # an iris of light: white-hot in the middle, amber, then burnt orange at the rim
        r = np.hypot(LU - 0.5, LV - 0.5) * 2
        col = ramp(r, "#fff4c0", "#ffd04a", "#e08a1c", "#a8500e")
    if tag == "socket":
        col = ramp(fbm(x * 3, y * 3, z * 3, 67, 2), "#020202", "#120303", "#2a0505")

    # ---------------------------------------------------------------- blood where it has fed
    bl = np.zeros(k)
    if mat == SKIN and tag in (None, "rib"):
        runs = vn(x * 2.5, 3, z * 2.5, 71)
        bl = np.maximum(bl, sstep(0.6, 0.7, runs) * (z < -1.3) * (np.abs(x) < 1.8) * sstep(38, 41, y) * (y > 47.5 - (runs - 0.5) * 14))
    if tag == "hand":
        bl = np.maximum(bl, sstep(0.0, 0.4, fbm(x * 1.5, y * 1.5, z * 1.5, 72, 3) - 1 + np.clip((20 - y) / 9.0, 0, 1) * 1.1))
    if tag == "foot" and mat != CLAW:
        bl = np.maximum(bl, sstep(0.5, 0.7, fbm(x * 1.5, y * 1.5, z * 1.5, 73, 3) + 0.25 - y * 0.12))
    if mat == TOOTH:
        bl = np.maximum(bl, sstep(0.5, 0.65, fbm(x * 2, y * 2, z * 2, 74, 3)))
    if mat == CLAW and tag != "foot":
        bl = np.maximum(bl, sstep(0.45, 0.6, fbm(x * 2, y * 2, z * 2, 75, 3)) * 0.8)
    if mat == BONE and tag != "antler":
        bl = np.maximum(bl, (y < 51.0) * (z < -3.2) * sstep(0.5, 0.62, fbm(x * 1.5, y * 1.5, z * 1.5, 76, 3)))
        tear = (np.abs(np.abs(x) - 2.0) < 0.45) * (y < 51.4) * (y > 49.4) * (z < -2.6)
        bl = np.maximum(bl, tear * 0.9)
    if mat == BONE and tag == "antler":
        bl = np.maximum(bl, sstep(0.68, 0.75, fbm(x, y, z, 77, 3)) * 0.85)
    if mat == FUR:
        bl = np.maximum(bl, sstep(0.7, 0.78, fbm(x * 0.7, y * 0.5, z * 0.7, 78, 3)) * (z < 0) * 0.8)   # matted with it in front
    if bl.any():
        blood = ramp(fbm(x * 2, y, z * 2, 79, 3), "#220303", "#3e0606", "#5a0a09", "#741210")
        wet = sstep(0.88, 0.94, vn(x * 7, y * 7, z * 7, 80))
        blood = lerp(blood, C("#a33026"), wet * 0.6)
        col = lerp(col, blood, bl)

    if mat != EYE:
        col = col * LIGHT[face]
        # soft occlusion toward every edge of a face: boxes sit into each other instead of floating
        nu, nv = n
        du = np.minimum(LU, 1 - LU) * nu / res
        dv = np.minimum(LV, 1 - LV) * nv / res
        d = np.minimum(du if nu / res >= 1.5 else np.full(k, 9.0), dv if nv / res >= 1.5 else np.full(k, 9.0))
        col = col * (0.72 + 0.28 * sstep(0.0, 0.9, d))[:, None]
        # snow settled on what faces up
        if face == "up" and mat in (SKIN, BONE, FUR, MOSS) and tag not in ("socket", "hand", "foot"):
            sn = sstep(0.45, 0.6, fbm(x * 0.8, y, z * 0.8, 81, 4)) * (1 - bl)
            col = lerp(col, ramp(vn(x * 4, y, z * 4, 82), "#a9b3bf", "#cfd6de", "#eef2f6"), sn)
    return col
