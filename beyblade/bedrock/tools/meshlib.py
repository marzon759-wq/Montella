"""Reads the Java mod's beyblade meshes (*_mesh.bin) and renders the top of a bey into images (colour + height)."""
import math
import os
import struct

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
JA = os.path.abspath(os.path.join(HERE, '..', '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade'))


def load_mesh(name):
    d = open(os.path.join(JA, 'models', name + '_mesh.bin'), 'rb').read()
    o = 0
    _, n = struct.unpack_from('>ii', d, o)
    o += 8
    g = {}
    for _ in range(n):
        gid, q = struct.unpack_from('>ii', d, o)
        o += 8
        arr = np.frombuffer(d, dtype='>f4', count=q * 32, offset=o).astype(np.float32).reshape(q, 4, 8)
        o += q * 32 * 4
        g[gid] = arr
    return g


def load_tex(path):
    im = Image.open(path).convert('RGBA')
    return np.asarray(im).astype(np.float32) / 255.0


def raster_top(quads, tex, size=512, extent=1.06):
    """Orthographic top-down render of textured quads: returns rgba image (size x size) and height map (nan = empty)."""
    col = np.zeros((size, size, 4), np.float32)
    hgt = np.full((size, size), -np.inf, np.float32)
    th, tw = tex.shape[:2]
    def to_px(x, z):
        return (x + extent) / (2 * extent) * size, (z + extent) / (2 * extent) * size
    for q in quads:
        for tri in ((0, 1, 2), (0, 2, 3)):
            v = q[list(tri)]
            px, pz = to_px(v[:, 0], v[:, 2])
            x0, x1 = int(max(0, np.floor(px.min()))), int(min(size - 1, np.ceil(px.max())))
            z0, z1 = int(max(0, np.floor(pz.min()))), int(min(size - 1, np.ceil(pz.max())))
            if x1 < x0 or z1 < z0:
                continue
            xs, zs = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(z0, z1 + 1) + 0.5)
            d = (pz[1] - pz[2]) * (px[0] - px[2]) + (px[2] - px[1]) * (pz[0] - pz[2])
            if abs(d) < 1e-9:
                continue
            a = ((pz[1] - pz[2]) * (xs - px[2]) + (px[2] - px[1]) * (zs - pz[2])) / d
            b = ((pz[2] - pz[0]) * (xs - px[2]) + (px[0] - px[2]) * (zs - pz[2])) / d
            c = 1 - a - b
            m = (a >= -1e-4) & (b >= -1e-4) & (c >= -1e-4)
            if not m.any():
                continue
            y = a * v[0, 1] + b * v[1, 1] + c * v[2, 1]
            u = a * v[0, 3] + b * v[1, 3] + c * v[2, 3]
            w = a * v[0, 4] + b * v[1, 4] + c * v[2, 4]
            zi, xi = np.nonzero(m)
            gz, gx = zi + z0, xi + x0
            yy = y[m]
            better = yy > hgt[gz, gx]
            gz, gx, yy = gz[better], gx[better], yy[better]
            tu = np.clip((u[m][better] % 1.0) * tw, 0, tw - 1).astype(int)
            tv = np.clip((w[m][better] % 1.0) * th, 0, th - 1).astype(int)
            hgt[gz, gx] = yy
            col[gz, gx] = tex[tv, tu]
    hgt[~np.isfinite(hgt)] = np.nan
    return col, hgt
