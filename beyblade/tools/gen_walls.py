#!/usr/bin/env python3
"""Gives each bey mesh solid side walls along the outline of its face texture.

The top of each bey is a height field textured with a top view of the bey, with the gaps between the claws and
blades cut out by the texture's alpha. Seen from the side, those cut-outs looked like paper. This adds vertical walls
on every edge between an opaque and a transparent texel, from the top surface down to the wheel's underside, so
claws, wings and fangs read as solid parts. The walls go into the top group (group 0), so they split into bolt,
ring and wheel with the rest of the face and turn, bounce and burst with their part.

Idempotent: a mesh that already has walls carries an empty marker group (id 9) and is skipped.
Usage: tools/gen_walls.py [names...]   (default: every bey mesh except the shared common one)
"""
import struct
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/librabeyblade"
NAMES = ["libra", "ldrago", "leone", "eagle", "pegasus", "tempo", "variares", "beffal", "bigbang", "phoenix", "inferno"]
N = 128          # outline grid over the texture (must divide the texture size)
MARK = 9


def load(p):
    d = p.read_bytes()
    magic, n = struct.unpack(">ii", d[:8])
    o = 8
    groups = []
    for _ in range(n):
        gid, q = struct.unpack(">ii", d[o:o + 8])
        o += 8
        a = np.array(struct.unpack(f">{q * 32}f", d[o:o + q * 128]), dtype=np.float32).reshape(-1, 4, 8)
        o += q * 128
        groups.append((gid, a))
    return magic, groups


def save(p, magic, groups):
    out = bytearray(struct.pack(">ii", magic, len(groups)))
    for gid, a in groups:
        out += struct.pack(">ii", gid, len(a))
        out += struct.pack(f">{a.size}f", *a.reshape(-1).tolist())
    p.write_bytes(bytes(out))


def walls(name, top, side):
    img = np.asarray(Image.open(ROOT / f"textures/entity/{name}_face.png").convert("RGBA"))
    H, W = img.shape[:2]
    alpha = img[..., 3].astype(np.float32) / 255.0
    v = top.reshape(-1, 8)
    # texture mapping of the top: u = k x + 0.5, v = k z + 0.5
    A = np.c_[v[:, 0], np.ones(len(v))]
    k, b = np.linalg.lstsq(A, v[:, 3], rcond=None)[0]
    rmax = float(np.sqrt(v[:, 0] ** 2 + v[:, 2] ** 2).max())
    bottom = float(side.reshape(-1, 8)[:, 1].min())
    # height of the top surface on the grid (nearest vertex per cell, then fill holes from neighbours)
    hgt = np.full((N, N), np.nan, dtype=np.float32)
    ci = np.clip((v[:, 3] * N).astype(int), 0, N - 1)
    cj = np.clip((v[:, 4] * N).astype(int), 0, N - 1)
    for i, j, y in zip(ci, cj, v[:, 1]):
        if np.isnan(hgt[j, i]) or y > hgt[j, i]:
            hgt[j, i] = y
    for _ in range(N):
        m = np.isnan(hgt)
        if not m.any():
            break
        pad = np.pad(hgt, 1, constant_values=np.nan)
        nb = np.stack([pad[:-2, 1:-1], pad[2:, 1:-1], pad[1:-1, :-2], pad[1:-1, 2:]])
        fill = np.nanmax(np.where(np.isnan(nb), -9, nb), axis=0)
        hgt[m & (fill > -9)] = fill[m & (fill > -9)]
    # opaque cells (and the texel inside each with the most alpha, to sample its colour)
    cell = H // N
    a4 = alpha[: N * cell, : N * cell].reshape(N, cell, N, cell)
    mean = a4.mean(axis=(1, 3))
    best = a4.transpose(0, 2, 1, 3).reshape(N, N, -1).argmax(axis=2)
    u_c = (np.arange(N) + 0.5) / N
    xs = (u_c - b) / k
    X, Z = np.meshgrid(xs, xs)
    inside = np.sqrt(X ** 2 + Z ** 2) < rmax - 0.012
    solid = (mean > 0.5) & inside

    def uv(j, i):
        bb = best[j, i]
        return ((i * cell + bb % cell + 0.5) / W, (j * cell + bb // cell + 0.5) / H)

    quads = []
    step = 1.0 / N / k

    def wall(j, i, x0, z0, x1, z1, nx, nz):
        y = float(hgt[j, i])
        if not (y > bottom + 0.02):
            return
        if np.hypot((x0 + x1) / 2, (z0 + z1) / 2) > rmax - 0.02:
            return
        uu, vv = uv(j, i)
        q = [
            [x0, y, z0, uu, vv, nx, 0.0, nz],
            [x0, bottom, z0, uu, vv, nx, 0.0, nz],
            [x1, bottom, z1, uu, vv, nx, 0.0, nz],
            [x1, y, z1, uu, vv, nx, 0.0, nz],
        ]
        quads.append(q)

    for j in range(N):
        for i in range(N):
            if not solid[j, i]:
                continue
            x0 = (i / N - b) / k
            z0 = (j / N - b) / k
            x1, z1 = x0 + step, z0 + step
            if i + 1 >= N or not solid[j, i + 1]:
                wall(j, i, x1, z0, x1, z1, 1.0, 0.0)
            if i == 0 or not solid[j, i - 1]:
                wall(j, i, x0, z1, x0, z0, -1.0, 0.0)
            if j + 1 >= N or not solid[j + 1, i]:
                wall(j, i, x1, z1, x0, z1, 0.0, 1.0)
            if j == 0 or not solid[j - 1, i]:
                wall(j, i, x0, z0, x1, z0, 0.0, -1.0)
    return np.array(quads, dtype=np.float32).reshape(-1, 4, 8)


def main():
    names = sys.argv[1:] or NAMES
    for name in names:
        p = ROOT / f"models/{name}_mesh.bin"
        magic, groups = load(p)
        if any(g == MARK for g, _ in groups):
            print(name, "already has walls")
            continue
        top = next(a for g, a in groups if g == 0)
        side = next(a for g, a in groups if g == 1)
        w = walls(name, top, side)
        groups = [(g, np.concatenate([a, w]) if g == 0 else a) for g, a in groups]
        groups.append((MARK, np.zeros((0, 4, 8), dtype=np.float32)))
        save(p, magic, groups)
        print(name, "walls", len(w))


if __name__ == "__main__":
    main()
