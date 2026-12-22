"""small ray-cast preview renderer (embree)"""
import numpy as np, trimesh
from PIL import Image
from trimesh.ray.ray_pyembree import RayMeshIntersector


def nrm(v):
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)


def render(V, F, color, yaw=-35, pitch=6, dist=8, ty=1.8, target=None, w=600, h=900, fov=30, gloss=True, vn=None, ground=0.0, nao=10):
    m = trimesh.Trimesh(V, F, process=False)
    vn = m.vertex_normals if vn is None else vn
    R = RayMeshIntersector(m)
    T = np.array(target if target is not None else (0, ty, 0), float)
    y, p = np.radians(yaw), np.radians(pitch)
    cam = T + dist * np.array([np.sin(y) * np.cos(p), np.sin(p), np.cos(y) * np.cos(p)])
    fw = nrm(T - cam); rt = nrm(np.cross(fw, [0, 1, 0])); up = np.cross(rt, fw)
    k = np.tan(np.radians(fov) / 2)
    yy, xx = np.mgrid[0:h, 0:w]
    D = nrm(fw + rt * ((xx - w / 2) / (h / 2) * k)[..., None] + up * (-(yy - h / 2) / (h / 2) * k)[..., None]).reshape(-1, 3)
    O = np.tile(cam, (len(D), 1))
    loc, ri, ti = R.intersects_location(O, D, multiple_hits=False)
    bg = np.array([0.085, 0.09, 0.105]) * np.linspace(1.1, 0.8, h)[:, None, None]
    img = np.broadcast_to(bg, (h, w, 3)).reshape(-1, 3).copy()
    L1, L2, L3 = nrm(np.array([-0.55, 0.9, 0.75])), nrm(np.array([0.9, 0.35, -0.6])), nrm(np.array([0.4, 0.2, 1.]))
    # ground
    gh = D[:, 1] < -1e-4
    tg = np.where(gh, (ground - O[:, 1]) / np.where(gh, D[:, 1], 1), 1e9)
    hit = np.zeros(len(D), bool); hit[ri] = True
    gi = np.where(gh & ~hit & (tg < 14))[0]
    if len(gi):
        gp = O[gi] + D[gi] * tg[gi, None]
        sh = R.intersects_any(gp + [0, 1e-3, 0], np.tile(L1, (len(gi), 1)))
        fall = np.exp(-np.linalg.norm(gp, axis=1) / 5)[:, None]
        img[gi] = img[gi] * (1 - fall * .6) + np.array([0.13, 0.135, 0.15]) * fall * .6 * np.where(sh, 0.35, 1.0)[:, None] * 1.6
    if len(ri):
        tri = m.triangles[ti]
        b = np.clip(trimesh.triangles.points_to_barycentric(tri, loc), 0, 1)
        N = nrm((vn[F[ti]] * b[..., None]).sum(1))
        rng = np.random.default_rng(1)
        ao = np.zeros(len(loc))
        for _ in range(nao):
            d = nrm(N + nrm(rng.normal(size=N.shape)) * 0.98)
            l2, r2, _ = R.intersects_location(loc + N * 0.004, d, multiple_hits=False)
            o = np.ones(len(loc)); dd = np.linalg.norm(l2 - loc[r2], axis=1); o[r2] = np.clip(dd / 0.45, 0, 1); ao += o
        ao /= max(nao, 1)
        C = color(loc, N, ao if nao else np.ones(len(loc)), ti, b) if color.__code__.co_argcount == 5 else color(loc, N, ao)
        C, G = C
        s1 = R.intersects_any(loc + N * 0.006, np.tile(L1, (len(loc), 1)))
        dif = 0.30 + 0.95 * np.clip(N @ L1, 0, 1) * np.where(s1, 0.15, 1) + 0.30 * np.clip(N @ L2, 0, 1) + 0.15 * np.clip(N @ L3, 0, 1)
        lin = C ** 2.0 * dif[:, None]
        for L, a in ((L1, 1 - s1 * 0.9), (L2, 0.7)):
            H = nrm(L - D[ri])
            lin += (np.clip((N * H).sum(1), 0, 1) ** 45 * G * a * 0.55)[:, None]
        img[ri] = np.clip(lin, 0, 1) ** 0.5
    return Image.fromarray((np.clip(img.reshape(h, w, 3), 0, 1) * 255).astype(np.uint8))


def sheet(ims):
    W = sum(i.width for i in ims); H = max(i.height for i in ims)
    o = Image.new("RGB", (W, H)); x = 0
    for i in ims:
        o.paste(i, (x, 0)); x += i.width
    return o
