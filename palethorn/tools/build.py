#!/usr/bin/env python3
"""Palethorn: sculpt -> low-poly skinned mesh + baked skin.   python3 build.py [texture size] [--preview out.png]

Writes models/palethorn.mesh and textures/entity/palethorn.png into the mod's resources.
"""
import os, sys, struct, gzip, time
import multiprocessing as mp
import numpy as np
import fast_simplification, trimesh, xatlas
from scipy import ndimage
from PIL import Image
import sculpt as sc, mesher
from sculpt import J, nrm, sstep, UP, FWD, SIDE

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "../src/main/resources/assets/palethorn")
t0 = time.time()
log = lambda *a: print(f"[{time.time() - t0:5.1f}s]", *a, flush=True)

# ================================================================ skeleton
BONES = [("root", None, (0, 0, 0)), ("pelvis", "root", J["pelvis"]), ("spine1", "pelvis", J["spine1"]), ("spine2", "spine1", J["spine2"]),
         ("chest", "spine2", J["chest"]), ("neck1", "chest", J["neck1"]), ("neck2", "neck1", J["neck2"]), ("head", "neck2", J["head"]), ("jaw", "head", J["jaw"])]
for sd in "lr":
    m = np.array([1 if sd == "l" else -1, 1, 1])
    for n, p in (("clav", "chest"), ("arm", "clav_"), ("fore", "arm_"), ("blade", "fore_"), ("tip", "blade_"), ("thigh", "pelvis"), ("shin", "thigh_"), ("hock", "shin_"), ("htip", "hock_")):
        BONES.append((f"{n}_{sd}", p + sd if p.endswith("_") else p, J[n] * m))
BI = {b[0]: i for i, b in enumerate(BONES)}
MIRROR = np.array([BI[n[:-1] + "r"] if n.endswith("_l") else i for i, (n, _, _) in enumerate(BONES)])


def weights(P, part):
    W = np.zeros((len(P), len(BONES)))
    if part == "jaw":
        W[:, BI["jaw"]] = 1
        return W
    _, CD, _, _ = sc._eval(P, sc.CV.S, sc.CV.K, True)
    names = [i["name"] for i in sc.CV.info]
    grp = dict(arm=("deltoid", "upper", "triceps", "fore", "blade"), espike=("elbow",), leg=("thigh", "ham", "knee", "shin", "hblade"), hspike=("hspike",),
               neck=("neck", "tendon0", "tendon1"), head=("cranium", "occiput", "face", "brow", "cheek"))
    used = {n for g in grp.values() for n in g}
    grp["torso"] = tuple(n for n in names if n not in used)
    keys = list(grp)
    D = np.stack([CD[:, [names.index(n) for n in grp[k]]].min(1) for k in keys], 1)
    G = np.exp(-(D - D.min(1, keepdims=True)) / 0.028)
    G[G < 0.04] = 0
    G /= G.sum(1, keepdims=True)
    G = {k: G[:, i] for i, k in enumerate(keys)}

    def split(chain, pts, rad):
        """share between the bones of a chain, handing over around the plane that halves each joint"""
        out = []
        rest = np.ones(len(P))
        for i in range(len(chain)):
            if i == len(chain) - 1:
                out.append(rest); break
            a, j, b = pts[i], pts[i + 1], pts[i + 2]
            pl = nrm(nrm(j - a) + nrm(b - j))
            t = sstep(-rad[i], rad[i], (P - j) @ pl)
            out.append(rest * (1 - t))
            rest = rest * t
        return list(zip(chain, out))

    for k, sh in (("arm", split(["arm_l", "fore_l", "blade_l"], [J["arm"], J["fore"], J["blade"], J["tip"]], [0.075, 0.06])),
                  ("leg", split(["thigh_l", "shin_l", "hock_l"], [J["thigh"], J["shin"], J["hock"], J["htip"]], [0.075, 0.06])),
                  ("torso", split(["pelvis", "spine1", "spine2", "chest", "neck1"], [np.array([0, 1.7, -0.4]), J["spine1"] - (0, .1, 0), J["spine2"] - (0, .12, -.01), J["chest"] - (0, .08, .03), J["neck1"], J["neck2"]], [0.12, 0.15, 0.14, 0.08])),
                  ("neck", split(["chest", "neck1", "neck2", "head"], [J["chest"], J["neck1"], J["neck2"], J["head"], sc.HC], [0.09, 0.09, 0.07]))):
        for b, w in sh:
            W[:, BI[b]] += G[k] * w
    W[:, BI["fore_l"]] += G["espike"]
    W[:, BI["hock_l"]] += G["hspike"]
    W[:, BI["head"]] += G["head"]
    # the shoulder blade carries the skin around it
    sh = sstep(0.10, 0.27, P[:, 0]) * sstep(2.58, 2.84, P[:, 1])
    mv = W[:, BI["chest"]] * sh * 0.8
    W[:, BI["chest"]] -= mv
    W[:, BI["clav_l"]] += mv
    hip = W[:, BI["arm_l"]] * sstep(0.10, -0.03, np.linalg.norm(P - J["arm"], axis=1) - 0.03) * 0.35
    W[:, BI["arm_l"]] -= hip
    W[:, BI["clav_l"]] += hip
    # keep the four strongest
    o = np.argsort(-W, 1)[:, 4:]
    np.put_along_axis(W, o, 0, 1)
    return W / W.sum(1, keepdims=True)


# ================================================================ thorns
def surface(o, d, lo=0.0, hi=0.45):
    ts = np.linspace(lo, hi, 90)
    v = sc.field(o + d * ts[:, None])
    i = np.argmax(v > 0)
    return o + d * ts[i]


class Thorns:
    def __init__(self):
        self.V, self.N, self.S, self.F, self.K, self.root = [], [], [], [], [], []
        self.n = 0

    def add(self, base, d, length, r, kind, bend=None, sides=5, rings=3):
        d = nrm(d); bend = np.zeros(3) if bend is None else np.asarray(bend, float)
        a = nrm(np.cross(d, UP if abs(d[1]) < 0.9 else FWD)); b = np.cross(d, a)
        st = self.n
        for k in range(rings):
            t = k / rings
            c = base - d * r * 0.6 + d * (length + r * 0.6) * t + bend * length * t * t
            rr = r * (1 - t) ** 0.85 * (1 + 0.5 * (k == 0))
            for i in range(sides + 1):
                n = a * np.cos(i / sides * 2 * np.pi) + b * np.sin(i / sides * 2 * np.pi)
                self.V.append(c + n * rr); self.N.append(nrm(n + d * 0.15)); self.S.append(t)
        self.V.append(base + d * length + bend * length); self.N.append(d); self.S.append(1.0)
        s1 = sides + 1
        for k in range(rings - 1):
            for i in range(sides):
                p = st + k * s1 + i
                self.F += [[p, p + 1, p + s1 + 1], [p, p + s1 + 1, p + s1]]
        top = st + rings * s1
        for i in range(sides):
            self.F.append([st + (rings - 1) * s1 + i, st + (rings - 1) * s1 + i + 1, top])
        cnt = top + 1 - st
        self.K += [kind] * cnt; self.root += [base] * cnt
        self.n = top + 1

    def arrays(self):
        return [np.array(x) for x in (self.V, self.N, self.S, self.F, self.K, self.root)]


def make_thorns():
    rng = np.random.default_rng(5)
    mid, side = Thorns(), Thorns()
    info = {i["name"]: i for i in sc.CV.info}
    # the long ivory needles down the spine
    C = np.vstack([info["torso"]["C"][4:-4], info["neck"]["C"][5:-7]]); T = nrm(np.gradient(C, axis=0))
    L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(C, axis=0), axis=1))]); L /= L[-1]
    for i, f in enumerate(np.linspace(0.03, 0.97, 17)):
        c = np.array([np.interp(f, L, C[:, a]) for a in range(3)]); t = nrm([np.interp(f, L, T[:, a]) for a in range(3)])
        d = nrm(np.cross(SIDE, t)); d = d if d[2] < 0 or d[1] > 0.5 else -d
        if (d @ np.array([0, 0.6, -0.8])) < 0:
            d = -d
        ln = (0.10 + 0.235 * np.sin(np.pi * np.clip((f - 0.02) / 0.96, 0, 1)) ** 0.8) * rng.uniform(0.85, 1.12)
        b = surface(c, d)
        mid.add(b - d * 0.012, d + UP * 0.10 + SIDE * rng.uniform(-.06, .06), ln, 0.0155, 0, bend=(-t if t[1] < 0 else t) * 0.16 + (0, .05, 0), sides=5, rings=4)

    def row(name, lo, hi, n, dirfn, l0, l1, r, kind=1, lean=0.5):
        I = info[name]
        for f in np.linspace(lo, hi, n):
            x = f * (len(I["C"]) - 1)
            g = lambda A: np.array([np.interp(x, range(len(A)), A[:, a]) for a in range(3)])
            c, t = g(I["C"]), nrm(g(I["T"]))
            d = np.asarray(dirfn(f), float); d = nrm(d - (d @ t) * t)
            side.add(surface(c, d) - d * 0.006, d + t * lean, np.interp(f, [lo, (lo + hi) / 2, hi], [l0, l1, l0]) * rng.uniform(.8, 1.2), r, kind, sides=3, rings=2)

    row("thigh", 0.12, 0.92, 11, lambda f: (0.25, -0.3, -1), 0.035, 0.062, 0.011, lean=-0.4)
    row("thigh", 0.2, 0.9, 8, lambda f: (0.9, 0.8, 0.2), 0.02, 0.036, 0.008, lean=0.5)
    row("shin", 0.15, 0.85, 7, lambda f: (0.1, -1, 0), 0.02, 0.036, 0.009, lean=0.4)
    row("torso", 0.12, 0.62, 10, lambda f: (0.22, -0.1, 1), 0.035, 0.066, 0.010, lean=-0.4)
    row("torso", 0.16, 0.7, 9, lambda f: (0.55, 0.0, -1), 0.03, 0.05, 0.010, lean=0.4)
    row("fore", 0.05, 0.8, 10, lambda f: (0.3, 0, -1), 0.022, 0.045, 0.009, lean=0.5)
    row("upper", 0.45, 0.95, 6, lambda f: (0.2, 0, -1), 0.018, 0.034, 0.008, lean=0.5)
    # teeth: needles along both lips (kind 2 = upper, 3 = lower)
    for i, a in enumerate(np.linspace(0.10, 1.15, 7)):
        p = sc.HC + SIDE * 0.066 * np.sin(a) + sc.HF * (0.050 + 0.066 * np.cos(a)) - sc.HU * 0.134
        side.add(p, -sc.HU - sc.HF * 0.15, 0.044 - 0.012 * (i % 2), 0.0055, 2, sides=3, rings=2)
        p = sc.HC + SIDE * 0.060 * np.sin(a + .07) + sc.HF * (0.050 + 0.058 * np.cos(a + .07)) - sc.HU * 0.160
        side.add(p, sc.HU - sc.HF * 0.10, 0.038 - 0.010 * (i % 2), 0.0055, 3, sides=3, rings=2)
    return mid.arrays(), side.arrays()


def thorn_weights(K, R):
    W = weights(R * np.array([1, 1, 1.]), "body")
    # a thorn is rigid: each takes the weights of the skin at its root; teeth go with their jaw
    W[K == 2] = 0; W[K == 2, BI["head"]] = 1
    W[K == 3] = 0; W[K == 3, BI["jaw"]] = 1
    return W


def thorn_color(P, s, k):
    n = sc.fbm(P, 0.02, 91, 2)
    red, ivory, dark = sc.C_(96, 18, 26), sc.C_(222, 202, 176), sc.C_(26, 14, 22)
    a = np.where((k == 0)[:, None], sc.mix(np.tile(red, (len(P), 1)), np.tile(ivory, (len(P), 1)), sstep(0.18, 0.75, s + (n - .5) * .3)),
                 sc.mix(np.tile(sc.C_(88, 42, 54), (len(P), 1)), np.tile(sc.C_(168, 134, 122), (len(P), 1)), sstep(0.1, 0.9, s)))
    a = np.where((k >= 2)[:, None], sc.mix(np.tile(sc.C_(110, 60, 44), (len(P), 1)), np.tile(sc.C_(226, 212, 176), (len(P), 1)), sstep(0.0, 0.5, s)), a)
    return a * (0.75 + 0.5 * n)[:, None], np.full(len(P), 0.5)


# ================================================================ assembling a level of detail
def simplify(v, f, target):
    v, f = fast_simplification.simplify(v.astype(np.float32), f.astype(np.int32), target_count=target, agg=4)
    m = trimesh.Trimesh(v, f, process=True)
    m.update_faces(m.nondegenerate_faces()); m.remove_unreferenced_vertices()
    v, f = np.array(m.vertices, float), np.array(m.faces)
    e = np.sort(np.vstack([f[:, [0, 1]], f[:, [1, 2]], f[:, [2, 0]]]), 1)
    u, c = np.unique(e, axis=0, return_counts=True)
    v[np.unique(u[c == 1]), 0] = 0.0          # the seam sits exactly on the mirror plane
    v[:, 0] = np.maximum(v[:, 0], 0)
    return v, f


def lod(raw, nb, nj, thorns):
    parts = []   # V N W F kind s
    for name, n in (("body", nb), ("jaw", nj)):
        v, f = simplify(*raw[name], n)
        N = sc.grad(v, name, 0.006)
        fn = trimesh.Trimesh(v, f, process=False).vertex_normals
        N = np.where(((N * fn).sum(1) < 0.3)[:, None], fn, N)
        N[v[:, 0] < 1e-6, 0] = 0
        parts.append((v, nrm(N), weights(v, name), f, np.full(len(v), -1 if name == "body" else -2), np.zeros(len(v))))
    (mv, mn, ms, mf, mk, mr), (sv, sn, ss, sf, sk, sr) = thorns
    parts.append((sv, sn, thorn_weights(sk, sr), sf, sk, ss))
    half = len(parts)
    parts.append((mv, mn, thorn_weights(mk, mr), mf, mk, ms))
    o = 0; out = [[] for _ in range(6)]; tri_mid = []
    for i, (v, n, w, f, k, s) in enumerate(parts):
        for a, b in zip(out, (v, n, w, f + o, k, s)):
            a.append(b)
        tri_mid.append(np.full(len(f), i >= half)); o += len(v)
    return [np.concatenate(x) for x in out] + [np.concatenate(tri_mid)]


def mirror(V, N, W, F, K, S, mid):
    """half + mid parts -> the whole animal; returns also, for every vertex, the vertex it copies"""
    half = F[~mid]
    MW = np.zeros_like(W); np.add.at(MW.T, MIRROR, W.T)
    n = len(V)
    F2 = np.vstack([F, half[:, ::-1] + n])
    V2, N2, W2 = np.vstack([V, V * [-1, 1, 1]]), np.vstack([N, N * [-1, 1, 1]]), np.vstack([W, MW])
    src = np.concatenate([np.arange(n)] * 2)
    used = np.unique(F2); re = np.full(2 * n, -1); re[used] = np.arange(len(used))
    return V2[used], N2[used], W2[used], re[F2], src[used]


def quads(F, V, N):
    """pair neighbouring triangles into quads (the game draws quads: 0-1-2 and 2-3-0), so half the vertices are sent"""
    e = {}
    for i, t in enumerate(F):
        for a in range(3):
            e.setdefault((min(t[a], t[a - 2]), max(t[a], t[a - 2])), []).append((i, a))
    used = np.zeros(len(F), bool); q = []
    deg = np.array([sum(len(e[(min(t[a], t[a - 2]), max(t[a], t[a - 2]))]) == 2 for a in range(3)) for t in F])
    for i in np.argsort(deg, kind="stable"):
        if used[i]: continue
        t = F[i]; done = False
        for a in range(3):
            for j, b in e[(min(t[a], t[a - 2]), max(t[a], t[a - 2]))]:
                if j != i and not used[j]:
                    x, y, z = t[a], t[a - 2], t[a - 1]           # shared edge x-y, z opposite
                    u = F[j]; w = u[b - 1]
                    if u[b] != y or u[b - 2] != x: continue      # different winding
                    q.append([y, z, x, w]); used[i] = used[j] = done = True; break
            if done: break
        if not done:
            used[i] = True; q.append([t[0], t[1], t[2], t[2]])
    return np.array(q)


# ================================================================ baking
def _one_thread():
    import numba
    numba.set_num_threads(1)


def _bake(a):
    P, N, ao, k, s = a
    col = np.zeros((len(P), 3)); g = np.zeros(len(P))
    b = k < 0
    if b.any():
        col[b], g[b] = sc.skin(P[b], N[b], ao[b])
    t = ~b
    if t.any():
        c, gg = thorn_color(P[t], s[t], k[t]); col[t] = c * (0.45 + 0.55 * ao[t])[:, None]; g[t] = gg
    return col, g


def bake(V, N, F, K, S, UV, size, scene):
    from trimesh.ray.ray_pyembree import RayMeshIntersector
    hit = -np.ones((size, size), int); B = np.zeros((size, size, 3))
    uv = UV * size
    for i, t in enumerate(F):
        p = uv[t]
        x0, y0 = np.floor(p.min(0) - 1).astype(int); x1, y1 = np.ceil(p.max(0) + 1).astype(int)
        x0, y0 = max(x0, 0), max(y0, 0); x1, y1 = min(x1, size - 1), min(y1, size - 1)
        yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
        q = np.stack([xx + .5, yy + .5], -1) - p[0]
        a, b = p[1] - p[0], p[2] - p[0]; den = a[0] * b[1] - a[1] * b[0]
        if abs(den) < 1e-9: continue
        l1 = (q[..., 0] * b[1] - q[..., 1] * b[0]) / den; l2 = (a[0] * q[..., 1] - a[1] * q[..., 0]) / den; l0 = 1 - l1 - l2
        eps = 0.8 / max(np.sqrt(abs(den)), 1)
        m = np.minimum(np.minimum(l0, l1), l2)
        ok = m >= -min(eps, 0.6)
        old = hit[y0:y1 + 1, x0:x1 + 1]
        w = ok & ((old < 0) | (m >= 0))
        old[w] = i; B[y0:y1 + 1, x0:x1 + 1][w] = np.stack([l0, l1, l2], -1)[w]
    mask = hit >= 0
    T = F[hit[mask]]; b = np.clip(B[mask], 0, 1); b /= b.sum(1, keepdims=True)
    P, Nn, s = (V[T] * b[..., None]).sum(1), nrm((N[T] * b[..., None]).sum(1)), (S[T] * b).sum(1); k = K[T[:, 0]]
    log("texels", len(P))
    R = RayMeshIntersector(trimesh.Trimesh(*scene, process=False))
    rng = np.random.default_rng(1); ao = np.zeros(len(P)); n = 14
    for _ in range(n):
        d = nrm(Nn + nrm(rng.normal(size=Nn.shape)) * 0.98)
        l, r, _ = R.intersects_location(P + Nn * 0.008, d, multiple_hits=False)
        o = np.ones(len(P)); o[r] = np.clip(np.linalg.norm(l - P[r], axis=1) / 0.35, 0, 1); ao += o
    aoimg = np.zeros((size, size)); aoimg[mask] = ao / n
    wt = ndimage.gaussian_filter(mask.astype(float), 1.6); ao = (ndimage.gaussian_filter(aoimg, 1.6) / np.maximum(wt, 1e-6))[mask]
    log("ao")
    ch = np.array_split(np.arange(len(P)), max(4, len(P) // 60000))
    with mp.get_context('spawn').Pool(4, _one_thread) as p:
        out = p.map(_bake, [(P[c], Nn[c], ao[c], k[c], s[c]) for c in ch], chunksize=1)
    img = np.zeros((size, size, 3)); img[mask] = np.concatenate([o[0] for o in out])
    G = np.zeros((size, size)); G[mask] = np.concatenate([o[1] for o in out])
    near = ndimage.distance_transform_edt(~mask, return_distances=False, return_indices=True)
    # the game multiplies the skin by its own shading, which never reaches full light on a body: lift the middle tones
    return np.clip(img[tuple(near)], 0, 1) ** 0.80 * 1.06, G[tuple(near)]


def main():
    size = int(sys.argv[1]) if len(sys.argv) > 1 and sys.argv[1].isdigit() else 2048
    raw = {"body": mesher.extract("body", (0, -0.05, -1.25), (1.05, 3.75, 1.15), 0.0125), "jaw": mesher.extract("jaw", (0, 2.9, 0.4), (0.25, 3.4, 1.0), 0.008)}
    log("sculpted", {k: len(v[1]) for k, v in raw.items()})
    th = make_thorns()
    lods = []; texs = []
    for li, (nb, nj) in enumerate(((11500, 600), (2600, 160))):
        V, N, W, F, K, S, mid = lod(raw, nb, nj, th)
        sz = size if li == 0 else size // 4
        at = xatlas.Atlas(); at.add_mesh(V.astype(np.float32), F.astype(np.uint32), N.astype(np.float32))
        co = xatlas.ChartOptions(); co.max_cost = 4.0; co.normal_deviation_weight = 1.2; co.max_iterations = 2
        po = xatlas.PackOptions(); po.resolution = sz; po.padding = 2; po.bilinear = True
        at.generate(chart_options=co, pack_options=po); vm, idx, uv = at[0]
        log("atlas", at.width, at.height, "charts", at.chart_count)
        uv = uv.astype(float) * [at.width, at.height] / max(at.width, at.height)
        V, N, W, K, S = V[vm], N[vm], W[vm], K[vm], S[vm]
        F = idx.astype(int)
        sceneV, _, _, sceneF, _ = mirror(V, N, W, F, K, S, mid)
        ss = 1 if li == 0 else 3                      # the far skin is small: paint it large and average it down
        img, G = bake(V, N, F, K, S, uv, sz * ss, (sceneV, sceneF))
        im = Image.fromarray((np.clip(img, 0, 1) * 255 + .5).astype(np.uint8))
        texs.append(im if ss == 1 else im.resize((sz, sz), Image.BOX)); G = G[ss // 2::ss, ss // 2::ss]
        V2, N2, W2, F2, src = mirror(V, N, W, F, K, S, mid)
        uv2 = uv[src]
        px = np.clip((uv2 * sz).astype(int), 0, sz - 1); gl = G[px[:, 1], px[:, 0]]
        Q = quads(F2, V2, N2)
        log(f"lod{li}: {len(V2)} vertices, {len(F2)} triangles, {len(Q)} quads")
        lods.append((V2, N2, uv2, gl, W2, Q, F2))
    # ---------------- write
    b = bytearray(b"PTH1") + struct.pack(">i", len(BONES))
    for n, p, v in BONES:
        b += struct.pack(">B", len(n)) + n.encode() + struct.pack(">i3f", BI[p] if p else -1, *v)
    b += struct.pack(">i", len(lods))
    for V, N, uv, gl, W, Q, _ in lods:
        o = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, o, 1); w /= w.sum(1, keepdims=True)
        wi = np.round(w * 255).astype(int); wi[:, 0] += 255 - wi.sum(1); o = np.where(wi > 0, o, 0)
        b += struct.pack(">ii", len(V), len(Q))
        b += V.astype(">f4").tobytes() + N.astype(">f4").tobytes() + uv.astype(">f4").tobytes() + (np.clip(gl, 0, 1) * 255).astype(np.uint8).tobytes()
        b += o.astype(np.uint8).tobytes() + wi.astype(np.uint8).tobytes() + Q.astype(">i4").tobytes()
    os.makedirs(f"{ASSETS}/models/mesh", exist_ok=True); os.makedirs(f"{ASSETS}/textures/entity", exist_ok=True)
    with open(f"{ASSETS}/models/mesh/palethorn.mesh.gz", "wb") as f:
        f.write(gzip.compress(bytes(b), 9, mtime=0))
    for t, n in zip(texs, ("", "_far")):
        t.save(f"{ASSETS}/textures/entity/palethorn{n}.png", optimize=True)
    log("written", os.path.getsize(f"{ASSETS}/models/mesh/palethorn.mesh.gz") // 1024, "KB mesh,", os.path.getsize(f"{ASSETS}/textures/entity/palethorn.png") // 1024, "KB skin")
    if "--preview" in sys.argv:
        import render
        def view(i, **k):
            L = lods[i]; T = np.asarray(texs[i], float) / 255; size = len(T)
            V, N, uv, gl, W, Q, F = L
            def color(P, n, ao, ti, bb):
                u = (uv[F[ti]] * bb[..., None]).sum(1); p = np.clip((u * size).astype(int), 0, size - 1)
                return T[p[:, 1], p[:, 0]], (gl[F[ti]] * bb).sum(1)
            return render.render(V, F, color, vn=N, nao=0, **k)
        ims = [view(0, yaw=-38, pitch=6, dist=8.2, ty=1.8, w=600, h=900), view(0, yaw=-25, pitch=-4, dist=2.6, target=(0, 3.0, 0.4), w=600, h=900),
               view(0, yaw=150, pitch=8, dist=6.2, ty=2.0, w=500, h=900), view(1, yaw=-38, pitch=6, dist=8.2, ty=1.8, w=500, h=900)]
        render.sheet(ims).save(sys.argv[sys.argv.index("--preview") + 1]); log("preview")


if __name__ == "__main__":
    main()
