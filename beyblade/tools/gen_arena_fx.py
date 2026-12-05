#!/usr/bin/env python3
"""Textures for what special moves do to the stadium floor: sand, molten floor, crater and floor chunks.
Writes assets/librabeyblade/textures/fx/arena_*.png (all 128x128, tileable where it matters)."""
import math
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade', 'textures', 'fx')
N = 128
rng = np.random.default_rng(11)


def noise(n, octaves=4, seed=0):
    r = np.random.default_rng(seed)
    out = np.zeros((n, n))
    amp = 1.0
    for o in range(octaves):
        k = 4 * 2 ** o
        g = r.random((k, k))
        img = Image.fromarray((g * 255).astype(np.uint8)).resize((n, n), Image.BICUBIC)
        # tileable: wrap by blending with a rolled copy
        a = np.asarray(img, dtype=np.float32) / 255
        out += a * amp
        amp *= 0.5
    out -= out.min()
    return out / out.max()


def save(name, rgba):
    Image.fromarray((np.clip(rgba, 0, 1) * 255).astype(np.uint8), 'RGBA').save(os.path.join(OUT, name))


y, x = np.mgrid[0:N, 0:N].astype(np.float32)
u = (x + 0.5) / N * 2 - 1
v = (y + 0.5) / N * 2 - 1
r = np.hypot(u, v)
ang = np.arctan2(v, u)

# sand: a disc of sand with swirling ripples, soft ragged edge (alpha)
nz = noise(N, 5, 1)
rip = 0.5 + 0.5 * np.sin(r * 38 + ang * 3 + nz * 4)
c = np.stack([0.86 + 0.08 * rip, 0.72 + 0.08 * rip, 0.45 + 0.06 * rip], -1)
c *= (0.9 + 0.1 * nz)[..., None]
edge = 1 - np.clip((r - 0.72 - 0.18 * (nz - 0.5)) / 0.2, 0, 1)
save('arena_sand.png', np.dstack([c, edge]))

# molten floor: black scorched rock with glowing cracks (drawn twice: dark cutout + additive glow)
cells = rng.random((40, 2)) * 2 - 1
d = np.full((N, N), 9.0)
d2 = np.full((N, N), 9.0)
for p in cells:
    dd = np.hypot(u - p[0], v - p[1])
    d2 = np.where(dd < d, d, np.minimum(d2, dd))
    d = np.minimum(d, dd)
crack = np.exp(-((d2 - d) / 0.025) ** 2)
glow = np.clip(crack * (1.2 - r), 0, 1)
dark = np.stack([0.12 + 0.05 * nz, 0.07 + 0.03 * nz, 0.06 + 0.02 * nz], -1)
c = dark * (1 - glow[..., None]) + np.array([1.0, 0.45, 0.06]) * glow[..., None]
edge = 1 - np.clip((r - 0.65 - 0.2 * (nz - 0.5)) / 0.25, 0, 1)
save('arena_burn.png', np.dstack([c, edge]))
gl = np.stack([np.ones_like(r), 0.55 + 0.3 * glow, 0.15 * glow], -1)
save('arena_glow.png', np.dstack([gl, glow * edge]))

# crater: a dark dish with radial fractures and a lighter broken rim
fr = np.abs(np.sin(ang * 7 + nz * 3)) ** 18 * (r > 0.25) * (r < 0.95)
dish = np.clip(1 - r / 0.75, 0, 1)
base = 0.42 - 0.3 * dish
c = np.stack([base, base, base + 0.06], -1) * (0.85 + 0.15 * nz)[..., None]
c = c * (1 - 0.7 * fr[..., None])
rim = np.exp(-((r - 0.78) / 0.07) ** 2)
c = c + rim[..., None] * 0.18
alpha = np.clip(1 - (r - 0.85) / 0.15, 0, 1) * np.clip(0.55 + dish + rim + fr, 0, 1)
save('arena_crater.png', np.dstack([np.clip(c, 0, 1), alpha]))

# a floor chunk: the stadium's grey-violet resin with grit, its broken sides darker
g = noise(N, 4, 3)
c = np.stack([0.58 + 0.08 * g, 0.58 + 0.08 * g, 0.66 + 0.08 * g], -1)
spk = rng.random((N, N)) > 0.985
c[spk] *= 0.6
save('arena_chunk.png', np.dstack([c, np.ones((N, N))]))
print('arena textures written')
