"""distance field -> triangles, on a sparse grid"""
import numpy as np
from skimage import measure
import sculpt as sc


def extract(part, lo, hi, vs, clip_x=True):
    lo, hi = np.array(lo, float), np.array(hi, float)
    B = 8
    nb = np.ceil((hi - lo) / (vs * B)).astype(int)
    n = nb * B + 1
    # coarse pass: which blocks can hold the surface
    c = np.stack(np.meshgrid(*[lo[a] + (np.arange(nb[a]) + 0.5) * vs * B for a in range(3)], indexing="ij"), -1).reshape(-1, 3)
    d = sc.field(c, part)
    keep = np.abs(d) < vs * B * 1.15 + 0.02
    vol = np.full(n, 1.0, np.float32)
    dd = d.reshape(nb)
    vol[:-1, :-1, :-1] = np.repeat(np.repeat(np.repeat(np.where(dd < 0, -1, 1), B, 0), B, 1), B, 2)
    idx = np.argwhere(keep.reshape(nb))
    off = np.stack(np.meshgrid(*[np.arange(B + 1)] * 3, indexing="ij"), -1).reshape(-1, 3)
    for s in range(0, len(idx), 400):
        I = (idx[s:s + 400, None, :] * B + off[None]).reshape(-1, 3)
        vol[I[:, 0], I[:, 1], I[:, 2]] = sc.field(lo + I * vs, part)
    v, f, _, _ = measure.marching_cubes(vol, 0.0, spacing=(vs,) * 3)
    return v + lo, f
