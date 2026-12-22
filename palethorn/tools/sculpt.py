"""Palethorn sculpt: the creature as a distance field built from swept muscles, plus its skin as a function of position.

Units are blocks, y up, the creature faces +z, its left is +x. Only the left half is sculpted; it is mirrored later.
"""
import numpy as np
from numba import njit, prange

UP, FWD, SIDE = np.array([0, 1., 0]), np.array([0, 0, 1.]), np.array([1., 0, 0])


def nrm(v):
    v = np.asarray(v, float)
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)


# ---------------------------------------------------------------- joints of the bind pose (left side)
J = dict(
    pelvis=(0, 1.98, -0.46), spine1=(0, 2.26, -0.50), spine2=(0, 2.60, -0.42), chest=(0, 2.88, -0.20),
    neck1=(0, 3.06, 0.10), neck2=(0, 3.10, 0.34), head=(0, 3.15, 0.53), jaw=(0, 3.10, 0.565),
    clav=(0.10, 3.00, -0.02), arm=(0.33, 2.90, 0.05), fore=(0.60, 2.06, 0.20), blade=(0.73, 1.40, 0.52), tip=(0.84, 0.0, 0.98),
    thigh=(0.17, 1.96, -0.44), shin=(0.50, 1.44, 0.08), hock=(0.60, 1.42, -0.60), htip=(0.84, 0.0, -0.98),
)
J = {k: np.array(v, float) for k, v in J.items()}

HC = np.array([0, 3.30, 0.70])            # centre of the skull
HF = nrm([0, -0.50, 0.86])                # where the face points
HU = nrm(np.cross(HF, SIDE))              # crown direction


def catmull(pts, n):
    P = np.asarray(pts, float)
    P = np.vstack([2 * P[0] - P[1], P, 2 * P[-1] - P[-2]])
    out = []
    m = len(P) - 3
    for t in np.linspace(0, m, n):
        i = min(int(t), m - 1)
        u = t - i
        a, b, c, d = P[i], P[i + 1], P[i + 2], P[i + 3]
        out.append(0.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (3 * b - a - 3 * c + d) * u ** 3))
    return np.array(out)


class Curves:
    def __init__(self):
        self.seg, self.info = [], []

    def add(self, name, pts, a, b, side, k=0.05, n=None, diamond=0.0):
        """a swept ellipse: a = half width along `side`, b = half depth across it; k = how softly it melts into the rest"""
        pts = np.asarray(pts, float)
        n = n or max(8, 7 * (len(pts) - 1))
        C = catmull(pts, n)
        ts = np.linspace(0, len(pts) - 1, n)
        A = np.interp(ts, range(len(pts)), a)
        B = np.interp(ts, range(len(pts)), b)
        side = np.asarray(side, float)
        if side.ndim == 1:
            side = np.tile(side, (len(pts), 1))
        S = np.stack([np.interp(ts, range(len(pts)), side[:, i]) for i in range(3)], -1)
        T = nrm(np.gradient(C, axis=0))
        S = nrm(S - (S * T).sum(-1, keepdims=True) * T)
        L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(C, axis=0), axis=1))])
        cid = len(self.info)
        self.info.append(dict(name=name, k=k, len=L[-1], C=C, S=S, T=T, A=A, B=B, L=L))
        for i in range(n - 1):
            self.seg.append([cid, *C[i], *C[i + 1], *S[i], *S[i + 1], A[i], A[i + 1], B[i], B[i + 1], L[i], L[i + 1], diamond])
        return cid

    def done(self):
        self.S = np.array(self.seg, float)
        self.K = np.array([i["k"] for i in self.info])
        self.id = {i["name"]: n for n, i in enumerate(self.info)}


@njit(fastmath=True, parallel=True, cache=True)
def _eval(P, S, K, full):
    n, nc = len(P), len(K)
    D = np.empty(n)
    CD = np.empty((n if full else 1, nc))
    CS = np.zeros((n if full else 1, nc))
    CT = np.zeros((n if full else 1, nc))
    for i in prange(n):
        px, py, pz = P[i]
        cd = np.full(nc, 1e9)
        for j in range(len(S)):
            s = S[j]
            c = int(s[0])
            abx, aby, abz = s[4] - s[1], s[5] - s[2], s[6] - s[3]
            qx, qy, qz = px - s[1], py - s[2], pz - s[3]
            L2 = abx * abx + aby * aby + abz * abz + 1e-12
            t = min(1.0, max(0.0, (qx * abx + qy * aby + qz * abz) / L2))
            qx -= t * abx; qy -= t * aby; qz -= t * abz
            r2 = qx * qx + qy * qy + qz * qz
            mr = max(max(s[13], s[14]), max(s[15], s[16])) * 1.05
            if r2 > (max(0.0, cd[c]) + mr) ** 2:
                continue
            L = L2 ** 0.5
            tx, ty, tz = abx / L, aby / L, abz / L
            sx, sy, sz = s[7] + (s[10] - s[7]) * t, s[8] + (s[11] - s[8]) * t, s[9] + (s[12] - s[9]) * t
            ux, uy, uz = ty * sz - tz * sy, tz * sx - tx * sz, tx * sy - ty * sx
            a, b = s[13] + (s[14] - s[13]) * t, s[15] + (s[16] - s[15]) * t
            x = qx * sx + qy * sy + qz * sz
            y = qx * ux + qy * uy + qz * uz
            z = qx * tx + qy * ty + qz * tz
            per = (x * x + y * y) ** 0.5
            k = ((x / a) ** 2 + (y / b) ** 2) ** 0.5
            if s[19] > 0:
                k = k * (1 - s[19]) + (abs(x) / a + abs(y) / b) * s[19]
            k = (k * k + (z / min(a, b)) ** 2) ** 0.5      # rounded ends
            r = r2 ** 0.5
            r = (qx * qx + qy * qy + qz * qz) ** 0.5
            d = r - r / k if k > 1e-6 else -min(a, b)
            if d < cd[c]:
                cd[c] = d
                if full:
                    CS[i, c] = s[17] + (s[18] - s[17]) * t
                    CT[i, c] = np.arctan2(y / b, x / a)
        d = cd[0]
        for c in range(1, nc):
            k = K[c]
            h = max(k - abs(d - cd[c]), 0.0) / k
            d = min(d, cd[c]) - h * h * h * k / 6
        D[i] = d
        if full:
            CD[i] = cd
    return D, CD, CS, CT


def build_curves():
    c = Curves()
    j = J
    out = nrm([1, 0, 0])
    # ---- torso: narrow waist, deep ribcage, hunched shoulders
    c.add("torso", [(0, 2.05, -0.46), (0, 2.12, -0.48), (0, 2.28, -0.48), (0, 2.52, -0.42), (0, 2.74, -0.28), (0, 2.92, -0.08), (0, 3.00, 0.12), (0, 3.02, 0.24)],
          [0.135, 0.150, 0.118, 0.135, 0.205, 0.235, 0.185, 0.11], [0.095, 0.115, 0.105, 0.14, 0.215, 0.225, 0.16, 0.10], SIDE, 0.06, 56)
    # ---- neck and skull
    c.add("neck", [(0, 2.97, 0.10), (0, 3.06, 0.28), (0, 3.12, 0.44), (0, 3.20, 0.60)], [0.135, 0.092, 0.080, 0.085], [0.13, 0.095, 0.085, 0.08], SIDE, 0.06, 20)
    for i, x in enumerate((0.055, 0.028)):   # tendons
        c.add(f"tendon{i}", [(x * 2.6, 2.90, 0.18), (x * 1.7, 2.98, 0.36), (x * 1.5, 3.08, 0.52), (x * 1.3, 3.14, 0.62)], [0.016] * 4, [0.022] * 4, SIDE, 0.025, 14)
    us = np.linspace(-1, 1, 11)
    prof = np.sqrt(np.clip(1 - us ** 2, 0.0, 1)) + 0.02
    c.add("cranium", [HC + HU * (0.052 + 0.132 * t) - HF * (0.035 + 0.02 * t) for t in us], 0.150 * prof, 0.168 * prof, SIDE, 0.05, 30)
    c.add("occiput", [HC - HF * 0.06 + HU * 0.02, HC - HU * 0.07 - HF * 0.035], [0.118, 0.085], [0.115, 0.085], SIDE, 0.06, 6)
    c.add("face", [HC + HU * 0.01 + HF * 0.055, HC - HU * 0.09 + HF * 0.065, HC - HU * 0.19 + HF * 0.055, HC - HU * 0.245 + HF * 0.05],
          [0.125, 0.108, 0.076, 0.045], [0.10, 0.092, 0.072, 0.045], SIDE, 0.05, 16)
    c.add("brow", [HC + HF * 0.150 + HU * -0.005 + SIDE * 0.012, HC + HF * 0.128 + HU * 0.022 + SIDE * 0.075, HC + HF * 0.06 + HU * 0.02 + SIDE * 0.13], [0.026, 0.028, 0.02], [0.022, 0.024, 0.02], HU, 0.03, 12)
    c.add("cheek", [HC + HF * 0.13 - HU * 0.075 + SIDE * 0.03, HC + HF * 0.10 - HU * 0.085 + SIDE * 0.08, HC + HF * 0.02 - HU * 0.05 + SIDE * 0.115], [0.022, 0.028, 0.02], [0.02, 0.024, 0.02], HU, 0.035, 12)
    # ---- shoulder girdle
    c.add("trap", [(0.02, 3.12, 0.16), (0.14, 3.07, 0.02), (0.29, 2.99, -0.01), (0.37, 2.90, 0.03)], [0.055, 0.085, 0.10, 0.09], [0.06, 0.07, 0.085, 0.085], FWD, 0.07, 18)
    c.add("scapula", [(0.13, 3.02, -0.16), (0.20, 2.86, -0.30), (0.17, 2.66, -0.38)], [0.085, 0.08, 0.03], [0.05, 0.05, 0.025], SIDE, 0.05, 14)
    for i in range(5):   # stringy chest muscle, fanning from the breastbone to the arm
        q = i / 4
        c.add(f"pec{i}", [(0.022, 2.93 - 0.24 * q, 0.165 - 0.02 * q), (0.17, 2.90 - 0.15 * q, 0.150 - 0.012 * q), (0.31, 2.90 - 0.05 * q, 0.085 - 0.02 * q)], [0.028, 0.030, 0.022], [0.026, 0.026, 0.022], UP, 0.022, 12)
    c.add("lat", [(0.32, 2.80, 0.0), (0.225, 2.60, -0.17), (0.13, 2.30, -0.40)], [0.04, 0.045, 0.02], [0.05, 0.06, 0.03], SIDE, 0.05, 16)
    # ---- ribs, wrapping round and dropping forward
    for i in range(9):
        f = i / 8
        base = np.array([0, 2.90 - 0.60 * f, -0.10 - 0.33 * f + 0.02 * np.sin(f * 3)])
        w = 0.232 - 0.10 * f ** 1.4
        dep = 0.185 - 0.065 * f
        axis = nrm([0, 0.80, 0.60]) if f < 0.5 else nrm([0, 0.93, 0.36])
        fr = nrm(np.cross(SIDE, axis))    # towards the belly
        pts = [base + SIDE * w * np.sin(a) + fr * dep * np.cos(a) - axis * 0.09 * np.cos(a) for a in np.linspace(0.25, 2.6, 7)]
        r = 0.017 - 0.004 * f
        c.add(f"rib{i}", pts, [r] * 7, [r * 1.1] * 7, axis, 0.022, 22)
    # ---- pelvis crest
    c.add("iliac", [(0.05, 2.10, -0.56), (0.15, 2.09, -0.50), (0.175, 1.98, -0.38)], [0.035, 0.045, 0.03], [0.035, 0.04, 0.03], FWD, 0.045, 12)
    # ---- arm: long, wiry, ending in a blade
    a0, a1, a2, a3 = j["arm"], j["fore"], j["blade"], j["tip"]
    e = nrm([0.35, 0, -1])   # elbow points back
    c.add("deltoid", [a0 + (-0.04, 0.06, -0.01), a0 + (0.045, -0.06, 0.0), a0 * 0.62 + a1 * 0.38 + (0.03, 0, 0.0)], [0.075, 0.098, 0.028], [0.08, 0.098, 0.035], FWD, 0.05, 14)
    c.add("upper", [a0, a0 * .75 + a1 * .25, a0 * .45 + a1 * .55, a0 * .15 + a1 * .85, a1], [0.085, 0.078, 0.068, 0.062, 0.066], [0.09, 0.084, 0.072, 0.062, 0.070], FWD, 0.045, 28)
    c.add("triceps", [a0 + (0, -0.12, -0.075), a0 * .5 + a1 * .5 + e * 0.055, a1 + e * 0.03], [0.03, 0.046, 0.022], [0.03, 0.04, 0.022], FWD, 0.035, 14)
    c.add("fore", [a1, a1 * .8 + a2 * .2, a1 * .5 + a2 * .5, a1 * .2 + a2 * .8, a2, a2 * .8 + a3 * .2],
          [0.066, 0.082, 0.078, 0.062, 0.054, 0.04], [0.066, 0.090, 0.080, 0.062, 0.056, 0.04], FWD, 0.045, 30)
    c.add("blade", [a1 * .1 + a2 * .9, a2 * .96 + a3 * .04, a2 * .78 + a3 * .22 + e * -0.012, a2 * .5 + a3 * .5, a2 * .2 + a3 * .8, a3],
          [0.040, 0.050, 0.058, 0.048, 0.031, 0.004], [0.034, 0.040, 0.040, 0.034, 0.022, 0.004], nrm(a2 - a3 + FWD * 2), 0.03, 34, 0.5)
    sp = nrm(a1 - a2) * 0.55 + e * 0.52 + UP * 0.45
    c.add("elbow", [a1 * .72 + a2 * .28 + e * .03, a1 + e * 0.055 + UP * 0.02, a1 + sp * 0.42 + e * .03, a1 + sp * 0.95], [0.036, 0.044, 0.028, 0.003], [0.030, 0.036, 0.020, 0.003], e, 0.04, 22, 0.35)
    # ---- hind leg: folded thigh, knee forward, hock back, blade down
    h0, h1, h2, h3 = j["thigh"], j["shin"], j["hock"], j["htip"]
    c.add("thigh", [h0 + (0, 0.02, 0), h0 * .7 + h1 * .3 + (0.02, 0.01, 0), h0 * .35 + h1 * .65 + (0.01, 0, 0), h1], [0.105, 0.125, 0.112, 0.088], [0.12, 0.145, 0.125, 0.092], SIDE, 0.06, 26)
    c.add("ham", [h0 + (0.02, -0.06, -0.06), h0 * .5 + h1 * .5 + (0.0, -0.09, -0.06), h1 * .8 + h2 * .2 + (0, -0.02, 0)], [0.05, 0.062, 0.035], [0.05, 0.06, 0.035], SIDE, 0.045, 14)
    c.add("knee", [h1 + (0, 0.015, -0.03), h1 + (0.005, -0.03, 0.015)], [0.088, 0.078], [0.09, 0.08], SIDE, 0.045, 5)
    c.add("shin", [h1, h1 * .72 + h2 * .28 + (0, -0.018, 0), h1 * .4 + h2 * .6 + (0, -0.01, 0), h2], [0.080, 0.086, 0.066, 0.064], [0.080, 0.090, 0.066, 0.064], SIDE, 0.045, 24)
    c.add("hblade", [h2 + (0, 0.02, 0), h2 * .88 + h3 * .12, h2 * .7 + h3 * .3 + (0.01, 0, -0.01), h2 * .42 + h3 * .58, h2 * .16 + h3 * .84, h3],
          [0.066, 0.062, 0.056, 0.044, 0.028, 0.004], [0.066, 0.056, 0.040, 0.032, 0.021, 0.004], nrm(h2 - h3 - FWD * 2), 0.04, 36, 0.4)
    bk = nrm([0.1, 0, -1])
    c.add("hspike", [h2 * .9 + h3 * .1 + bk * .02, h2 + bk * 0.045, h2 + UP * 0.27 + bk * 0.075, h2 + UP * 0.60 + bk * 0.055], [0.034, 0.042, 0.026, 0.003], [0.03, 0.036, 0.018, 0.003], bk, 0.04, 22, 0.35)
    c.done()
    return c


CV = build_curves()
BLADES = ("blade", "elbow", "hblade", "hspike")


def smin(a, b, k):
    h = np.maximum(k - np.abs(a - b), 0) / k
    return np.minimum(a, b) - h ** 3 * k / 6


def headlocal(P):
    q = P - HC
    return q @ SIDE, q @ HU, q @ HF


def mouth_cut(P):
    """< 0 inside the wedge that belongs to the lower jaw"""
    x, u, f = headlocal(P)
    # lip line: from the front of the face, rising a little to the corners, back to the hinge
    lip = -0.150 + 0.030 * np.clip(x / 0.09, 0, 1.4) ** 2 - 0.10 * np.clip(0.04 - f, 0, 1)
    return np.maximum(u - lip, -(f + 0.045))


def cavity(P):
    x, u, f = headlocal(P)
    return (np.sqrt((x / 0.056) ** 2 + ((u + 0.135) / 0.058) ** 2 + ((f - 0.050) / 0.082) ** 2) - 1) * 0.05


def field(P, part="body"):
    """the distance field of a part: 'body' (all but the jaw) or 'jaw'"""
    P = np.asarray(P, float).reshape(-1, 3)
    d, _, _, _ = _eval(P, CV.S, CV.K, False)
    near = np.linalg.norm(P - (HC - HU * 0.12), axis=1) < 0.3
    if near.any():
        q = P[near]
        x, u, f = headlocal(q)
        dd = d[near]
        # the pit in the middle of the face, and the scowl folding in around it
        r = np.sqrt(x ** 2 + ((u + 0.045)) ** 2)
        front = np.clip((f - 0.05) / 0.05, 0, 1)
        dd = dd + front * (0.050 * np.exp(-(r / 0.024) ** 2) + 0.010 * np.exp(-(r / 0.05) ** 2))
        a = np.arctan2(u + 0.045, x)
        fold = 0.5 + 0.5 * np.cos(a * 9 + 6 * r / 0.1)
        dd = dd + front * 0.0065 * fold * np.exp(-((r - 0.065) / 0.035) ** 2)
        m = mouth_cut(q)
        c = cavity(q)
        dd = np.maximum(dd, -c)
        dd = np.maximum(dd, m + 0.0012) if part == "jaw" else np.maximum(dd, -(m - 0.0012))
        d = d.copy()
        d[near] = dd
    if part == "jaw":
        d = np.where(near, d, 1.0)
    return d


def grad(P, part="body", e=0.004):
    g = np.empty_like(P)
    for a in range(3):
        o = np.zeros(3); o[a] = e
        g[:, a] = field(P + o, part) - field(P - o, part)
    return nrm(g)


# ================================================================ noise
_T = {}


def vnoise(P, scale, seed=0):
    if seed not in _T:
        _T[seed] = np.random.default_rng(seed + 77).random((64, 64, 64))
    t = _T[seed]
    q = P / scale + 100
    i = np.floor(q).astype(int)
    f = q - i
    f = f * f * (3 - 2 * f)
    o = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                o = o + w * t[(i[:, 0] + dx) & 63, (i[:, 1] + dy) & 63, (i[:, 2] + dz) & 63]
    return o


def fbm(P, scale, seed=0, o=4):
    v = a = 0
    for k in range(o):
        v = v + vnoise(P, scale / 2 ** k, seed + k) * 0.5 ** k
        a += 0.5 ** k
    return v / a


def sstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ================================================================ skin
GROUP = {}
for _n, _i in CV.id.items():
    GROUP[_i] = ("head" if _n in ("cranium", "occiput", "face", "brow", "cheek") else "neck" if _n in ("neck", "tendon0", "tendon1") else
                 "arm" if _n in ("deltoid", "upper", "triceps") else "fore" if _n == "fore" else "blade" if _n == "blade" else
                 "elbow" if _n == "elbow" else "thigh" if _n in ("thigh", "ham", "knee") else "shin" if _n == "shin" else
                 "hblade" if _n == "hblade" else "hspike" if _n == "hspike" else "torso")
GN = ["head", "neck", "torso", "arm", "fore", "blade", "elbow", "thigh", "shin", "hblade", "hspike"]
MAIN = dict(head="cranium", neck="neck", torso="torso", arm="upper", fore="fore", blade="blade", elbow="elbow", thigh="thigh", shin="shin", hblade="hblade", hspike="hspike")


def regions(P):
    """soft membership of every point in the body regions, and its place (length along, angle round) on each"""
    _, CD, CS, CT = _eval(P, CV.S, CV.K, True)
    W = np.zeros((len(P), len(GN)))
    G = np.stack([CD[:, [i for i in GROUP if GROUP[i] == g]].min(1) for g in GN], 1)
    W = np.exp(-(G - G.min(1, keepdims=True)) / 0.012)
    W /= W.sum(1, keepdims=True)
    S = np.stack([CS[:, CV.id[MAIN[g]]] / CV.info[CV.id[MAIN[g]]]["len"] for g in GN], 1)
    T = np.stack([CT[:, CV.id[MAIN[g]]] for g in GN], 1)
    LN = np.array([CV.info[CV.id[MAIN[g]]]["len"] for g in GN])
    return W, S, T, LN


def lamella(s, sharp=3.0):
    """overlapping plates: a slow rise and a sudden drop, 0..1"""
    f = s - np.floor(s)
    return f ** 0.8 * (1 - sstep(0.86, 1.0, f))


def relief(P, W, S, T, LN):
    """fine relief of the skin, in blocks"""
    gi = {g: i for i, g in enumerate(GN)}
    w = lambda g: W[:, gi[g]]
    s = lambda g: S[:, gi[g]] * LN[gi[g]]
    th = lambda g: T[:, gi[g]]
    warp = (fbm(P, 0.16, 5, 3) - 0.5)
    fine = fbm(P, 0.022, 9, 3) - 0.5
    h = np.zeros(len(P))
    lim = lambda g, step, k, amp, bend: w(g) * amp * lamella((s(g) + warp * 0.055 + bend * np.cos(th(g) * k)) / step)
    a = 0.0105
    h += lim("arm", 0.034, 2, a, 0.022)
    h += lim("fore", 0.030, 2, a, 0.024) * (1 - sstep(0.72, 0.98, S[:, gi["fore"]]))
    h += lim("thigh", 0.036, 2, a, 0.02)
    h += lim("shin", 0.032, 2, a, 0.018)
    h += lim("torso", 0.040, 1, a * 0.95, 0.03)
    h += lim("neck", 0.026, 3, a * 0.6, 0.02)
    h += w("hblade") * a * lamella((s("hblade") + warp * .05) / 0.03) * (1 - sstep(0.10, 0.26, S[:, gi["hblade"]]))
    # long muscle strands running down the limbs, cutting the plates
    for g, n in (("arm", 7), ("fore", 6), ("thigh", 7), ("shin", 6), ("neck", 8), ("torso", 7)):
        st = 0.5 + 0.5 * np.cos(th(g) * n + warp * 7 + s(g) * 2)
        h += w(g) * 0.0085 * st ** 0.6
    # the pale old skin: loose vertical wrinkles
    x, u, f = headlocal(P)
    q = P * np.array([1, 0.33, 1]) + (warp * 0.06)[:, None]
    wr = 1 - np.abs(2 * vnoise(q, 0.020, 31) - 1)
    wr2 = 1 - np.abs(2 * vnoise(q, 0.045, 33) - 1)
    h_old = 0.0075 * wr ** 2 + 0.008 * wr2 ** 2 + 0.004 * fine
    # the scowl
    r = np.sqrt(x ** 2 + (u + 0.045) ** 2)
    an = np.arctan2(u + 0.045, np.abs(x))
    scowl = (0.5 + 0.5 * np.cos(an * 17 + r * 70 + warp * 5)) * sstep(0.145, 0.06, r) * sstep(0.0, 0.05, f)
    crown = sstep(0.0, 0.10, u)
    h_head = 0.0065 * crown + 0.003 + h_old * (0.55 - 0.40 * crown) + scowl * 0.0075
    old = np.clip(pale(P, W, S, T), 0, 1)
    old_t = old * (1 - w("head"))
    h = h * (1 - 0.80 * old_t) + h_old * old_t
    h = h * (1 - w("head")) + h_head * w("head")
    # blades: hard, with long scratches and a few chips
    bl = blackness(P, W, S)
    ang = sum(w(g) * th(g) for g in ("blade", "hblade", "elbow", "hspike", "fore"))
    al = sum(w(g) * s(g) for g in ("blade", "hblade", "elbow", "hspike", "fore"))
    scr = vnoise(np.stack([ang * 0.08, al * 0.10, ang * 0 + 3], -1), 0.012, 41)
    facet = vnoise(np.stack([ang * 0.10, al * 0.55, ang * 0 + 7], -1), 0.07, 43)
    h = h * (1 - bl) + bl * (0.003 * scr + 0.010 * facet)
    return h + 0.0016 * fine


def pale(P, W, S, T):
    """how much of the bleached outer hide covers this spot"""
    gi = {g: i for i, g in enumerate(GN)}
    w = lambda g: W[:, gi[g]]
    s = lambda g: S[:, gi[g]]
    n = fbm(P, 0.20, 21, 4) - 0.5
    back = sstep(-0.02, 0.10, (P - J["chest"]) @ nrm([0, 0.55, -0.83]) + 0.05 + n * 0.25)   # behind and above the chest
    side = sstep(0.03, 0.17, np.abs(P[:, 0]))
    v = w("head") * 1.0
    v = v + w("neck") * 0.30 * sstep(3.02, 3.16, P[:, 1])
    v = v + w("torso") * np.maximum(back, 0.8 * sstep(2.86, 3.0, P[:, 1]) * side) * sstep(2.05, 2.45, P[:, 1] + n * 0.2)
    v = v + w("arm") * sstep(0.62, 0.16, s("arm") + n * 0.5) * (0.6 + 0.4 * sstep(-0.1, 0.1, P[:, 0] - 0.33 - 0.32 * s("arm")))
    v = v + w("thigh") * sstep(0.95, 0.35, s("thigh") + n * 0.6) * sstep(-0.09, 0.06, P[:, 0] - 0.17 - 0.33 * s("thigh") + n * 0.1) * 0.95
    v = v + w("shin") * 0.18 * sstep(0.5, 0.0, s("shin") + n)
    return np.clip(v + n * 0.25 * (v > 0.02), 0, 1)


def blackness(P, W, S):
    gi = {g: i for i, g in enumerate(GN)}
    w = lambda g: W[:, gi[g]]
    s = lambda g: S[:, gi[g]]
    n = fbm(P * np.array([1, 0.3, 1]), 0.10, 51, 3) - 0.5
    v = w("blade") * sstep(-0.02, 0.16, s("blade") + n * 0.18)
    v = v + w("fore") * sstep(0.74, 1.02, s("fore") + n * 0.25)
    v = v + w("hblade") * sstep(0.12, 0.40, s("hblade") + n * 0.25)
    v = v + w("elbow") * sstep(0.34, 0.62, s("elbow") + n * 0.2)
    v = v + w("hspike") * sstep(0.26, 0.55, s("hspike") + n * 0.2)
    return np.clip(v, 0, 1)


def redness(P, W, S):
    gi = {g: i for i, g in enumerate(GN)}
    w = lambda g: W[:, gi[g]]
    s = lambda g: S[:, gi[g]]
    n = fbm(P, 0.12, 61, 3) - 0.5
    v = w("arm") * 0.75 * sstep(0.55, 1.05, s("arm") + n * 0.4)
    v = v + w("fore") * (0.55 + 0.5 * sstep(0.15, 0.8, s("fore")))
    v = v + w("blade") + w("elbow") * 0.95 + w("hspike") * 0.7
    v = v + w("hblade") * sstep(0.0, 0.2, s("hblade") + n * 0.1) * 0.75
    v = v + w("shin") * 0.35 * sstep(0.5, 1, s("shin") + n * 0.3)
    v = v + w("torso") * 0.35 * sstep(0.52, 0.66, vnoise(P, 0.13, 63)) + w("neck") * 0.35
    return np.clip(v, 0, 1)


def mix(a, b, t):
    return a * (1 - t[:, None]) + b * t[:, None]


C_ = lambda *v: np.array(v, float) / 255


def skin(P, N, ao=None, mouth=None):
    """sRGB colour 0..1 with the fine relief lit into it, and gloss 0..1"""
    W, S, T, LN = regions(P)
    h = relief(P, W, S, T, LN)
    e = 0.0022
    t1 = nrm(np.cross(N, np.where(np.abs(N[:, 1:2]) < 0.9, UP, SIDE)))
    t2 = np.cross(N, t1)
    def rh(o):
        q = P + o * e
        w, s, t, l = regions(q)
        return relief(q, w, s, t, l)
    g1, g2 = (rh(t1) - h) / e, (rh(t2) - h) / e
    ND = nrm(N - (t1 * g1[:, None] + t2 * g2[:, None]) * 0.9)
    # a soft light from above and in front, relative to what the smooth surface would get
    Ld = nrm([0.35, 0.85, 0.40])
    lit = np.clip((ND @ Ld) - (N @ Ld), -0.9, 0.9)
    n1, n2 = fbm(P, 0.09, 71, 4), fbm(P, 0.03, 73, 3)
    cav = np.clip(h / 0.017, 0, 1)
    p, bl, rd = pale(P, W, S, T), blackness(P, W, S), redness(P, W, S)
    flesh = mix(np.tile(C_(58, 40, 50), (len(P), 1)), np.tile(C_(134, 108, 116), (len(P), 1)), np.clip(0.25 + 0.75 * cav + (n1 - .5) * .8, 0, 1))
    red = mix(np.tile(C_(58, 12, 18), (len(P), 1)), np.tile(C_(140, 38, 44), (len(P), 1)), np.clip(0.15 + 0.8 * cav + (n1 - .5), 0, 1))
    old = mix(np.tile(C_(150, 128, 128), (len(P), 1)), np.tile(C_(226, 214, 200), (len(P), 1)), np.clip(0.30 + 0.75 * cav + (n1 - .5) * .9, 0, 1))
    col = mix(flesh, red, rd * (0.85 + 0.3 * (n2 - .5)))
    pv = np.clip(p + (cav - 0.55) * 0.5 * (p > 0.05) * (p < 0.9), 0, 1)
    col = mix(col, old, pv)
    # veins and bruises under the pale hide
    vein = sstep(0.055, 0.0, np.abs(vnoise(P + (n1[:, None] - .5) * 0.05, 0.075, 81) - 0.5)) * p
    col = mix(col, np.tile(C_(118, 76, 96), (len(P), 1)), vein * 0.38)
    bruise = sstep(0.58, 0.78, vnoise(P, 0.11, 83)) * p
    col = mix(col, np.tile(C_(146, 104, 116), (len(P), 1)), bruise * 0.45)
    crev = sstep(0.45, 0.05, cav) * (1 - bl)
    col *= (1 - 0.62 * crev)[:, None]
    col *= (1 + lit * np.where(p > 0.5, 0.95, 1.15))[:, None]
    # chitin
    x, u, f = headlocal(P)
    chit = mix(np.tile(C_(13, 10, 17), (len(P), 1)), np.tile(C_(42, 32, 50), (len(P), 1)), np.clip((n1 - 0.4) * 1.8, 0, 1))
    chit = mix(chit, np.tile(C_(96, 14, 24), (len(P), 1)), sstep(0.75, 0.2, bl) * 0.9)
    spec = np.clip(ND @ nrm([0.55, 0.55, 0.62]), 0, 1) ** 14
    chit = chit * (1 + lit * 0.9)[:, None] + (spec * 0.30)[:, None] * C_(190, 190, 215)
    col = mix(col, chit, bl)
    # the pit and the mouth
    hw = W[:, 0]
    r = np.sqrt(x ** 2 + (u + 0.045) ** 2)
    pit = sstep(0.034, 0.014, r) * (f > 0.05) * hw
    col = mix(col, np.tile(C_(9, 5, 8), (len(P), 1)), pit)
    ring = np.exp(-((r - 0.05) / 0.03) ** 2) * (f > 0.05) * hw
    col = mix(col, col * C_(190, 150, 150), ring * 0.75)
    ins = sstep(0.004, -0.002, np.abs(cavity(P)) - 0.004) * hw * (cavity(P) > -0.02)
    ins = np.maximum(ins, sstep(0.004, 0.001, np.abs(mouth_cut(P)) ) * hw * (np.linalg.norm(P - HC + HU * 0.12, axis=1) < 0.2) * (np.abs(N @ HU) > 0.6))
    gum = mix(np.tile(C_(38, 4, 10), (len(P), 1)), np.tile(C_(128, 24, 34), (len(P), 1)), n2)
    col = mix(col, gum, ins)
    gloss = np.clip(bl * 1.0 + ins * 0.8 + rd * 0.35 + (1 - p) * 0.22 + pit * 0.6 + 0.05, 0, 1)
    if ao is not None:
        col = col * (np.clip(ao, 0, 1) ** 1.15)[:, None]
        col = mix(col, col * C_(255, 205, 215), 1 - np.clip(ao, 0, 1))
    return np.clip(col, 0, 1), gloss
