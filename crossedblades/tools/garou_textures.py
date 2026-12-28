"""Garou's paints: everything is computed here, no picture from elsewhere. usage: garou_textures.py"""
import os
import numpy as np
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/denji/textures/fx/')
R = np.random.default_rng(97)
def noise(n, base, octaves=5, fall=.55, ay=1):
    """tileable value noise"""
    o = np.zeros((n, n)); amp = 1; tot = 0
    for k in range(octaves):
        c = base * 2 ** k; cy = max(1, int(c * ay)); g = R.random((cy, c)); y, x = np.mgrid[0:n, 0:n] / n; x = x * c; y = y * cy
        i, j = x.astype(int), y.astype(int); u, v = x - i, y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); a = lambda p, q: g[q % cy, p % c]
        o += amp * ((a(i, j) * (1 - u) + a(i + 1, j) * u) * (1 - v) + (a(i, j + 1) * (1 - u) + a(i + 1, j + 1) * u) * v); tot += amp; amp *= fall
    o /= tot; return (o - o.min()) / (o.max() - o.min())
def save(name, a, rgb=None):
    a = np.clip(a, 0, 1); c = np.ones(a.shape + (3,)) if rgb is None else np.clip(rgb, 0, 1)
    Image.fromarray((np.dstack([c, a]) * 255).astype(np.uint8), 'RGBA').save(OUT + name + '.png')
def stars(n, count, big, rgb):
    for _ in range(count):
        x, y = R.integers(0, n, 2); s = R.random() ** 6; col = np.array([[1, 1, 1], [.75, .85, 1], [.95, .8, 1]][R.integers(3)]); rgb[y, x] += col * (.35 + .65 * s)
    for _ in range(big):
        x, y = R.integers(0, n, 2); l = R.integers(3, 9)
        for d in range(-l, l + 1):
            f = (1 - abs(d) / (l + 1)) ** 2
            rgb[y, (x + d) % n] += f; rgb[(y + d) % n, x] += f
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1): rgb[(y + dy) % n, (x + dx) % n] += .7
n = 512
y, x = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1; r = np.hypot(x, y); an = np.arctan2(y, x)
# the sky inside his body, and in the tails of his blows: tiles in both directions
f1, f2, f3 = noise(n, 3), noise(n, 4), noise(n, 5, 6)
veil = np.clip((f1 * .6 + f3 * .4 - .42) * 2.6, 0, 1) ** 1.5; band = np.clip(1 - np.abs(f2 - .5) * 7, 0, 1) ** 2 * veil
rgb = np.zeros((n, n, 3)) + veil[..., None] * np.array([.20, .16, .62]) + (veil * f2)[..., None] * np.array([.42, .10, .50]) + band[..., None] * np.array([.35, .62, .85])
stars(n, 900, 26, rgb); save('garou_cosmos', np.ones((n, n)), rgb)
# a galaxy seen from above
arm = np.zeros((n, n))
for k in range(2): arm += np.exp(-((np.angle(np.exp(1j * (an - 4.6 * np.log(r + .06) - k * np.pi))) / (.42 + .25 * r)) ** 2))
dust = noise(n, 6, 5); g = arm * (.35 + 1.1 * dust) * np.exp(-r * 2.1) * 1.9 + np.exp(-(r / .11) ** 2) * 1.3 + np.exp(-(r / .3) ** 2) * .35; g *= np.clip((1 - r) * 4, 0, 1)
spk = np.zeros((n, n, 3)); stars(n, 1100, 9, spk); spk *= (np.exp(-r * 1.6) * np.clip((1 - r) * 3, 0, 1))[..., None]
warm = np.exp(-(r / .24) ** 2)[..., None]; col = warm * np.array([1, .95, .98]) + (1 - warm) * np.array([.55, .55, 1]) * (1 - .5 * dust[..., None]) + (1 - warm) * dust[..., None] * np.array([.75, .35, .8])
save('garou_galaxy', g + spk.max(2), np.clip(col + spk, 0, 1))
# running water: long threads that part and join; u along, v across, tiles along u
u = np.linspace(0, 1, n, endpoint=False)[None, :]; v = np.linspace(-1, 1, n)[:, None]; w = np.zeros((n, n))
for k in range(16):
    c = R.uniform(-.75, .75); ph = R.random() * 6.28; m = R.integers(1, 4); amp = R.uniform(.04, .16); th = R.uniform(.012, .06); path = c + amp * np.sin(2 * np.pi * m * u + ph) + .05 * np.sin(2 * np.pi * (m + 2) * u + ph * 2)
    w += np.exp(-((v - path) / th) ** 2) * (.45 + .55 * np.sin(2 * np.pi * R.integers(1, 3) * u + ph) ** 2)
body = np.exp(-(v / .62) ** 4) * (.28 + .5 * noise(n, 4, 4, ay=2)); save('garou_water', body + w * .8 * np.exp(-(v / .85) ** 6))
# a torn stroke of air: hairs that start and end where they like
h = np.zeros((n, n))
for k in range(150):
    c = R.normal(0, .36); a0 = R.uniform(-.05, .35) + abs(c) * .3; a1 = R.uniform(.72, 1.05) - abs(c) * .22; t = np.clip((u - a0) / max(.05, a1 - a0), 0, 1)
    h += np.exp(-((v - c - .05 * np.sin(u * 5 + k)) / R.uniform(.004, .022)) ** 2) * np.sin(np.pi * t) ** .6 * R.uniform(.25, .9)
save('garou_tear', np.clip(h, 0, 1))
# a vortex: eight blades of current winding into the middle
s = np.zeros((n, n))
for k, (m, tw, wd) in enumerate([(5, 3.4, .30), (8, 4.6, .14), (3, 2.6, .5)]): s += np.clip(np.cos(m * (an - tw * np.log(r + .05))) - (1 - wd * 2), 0, 1) / (wd * 2) * [.6, .5, .3][k]
save('garou_vortex', s * (.5 + .7 * noise(n, 8, 4)) * np.clip((1 - r) * 3.2, 0, 1) * np.clip(r * 5, 0, 1) ** .7)
# the inside of a beam: filaments along it, tiles along u
b = np.exp(-(v / .20) ** 2) * .9 + np.exp(-(v / .5) ** 2) * .3 * (.5 + noise(n, 5, 4, ay=6))
for k in range(30):
    ph = R.random() * 6.28; m = R.integers(1, 5); a = R.uniform(.1, .62); b += np.exp(-((v - a * np.sin(2 * np.pi * m * u + ph)) / .012) ** 2) * .5 * (.5 + .5 * np.sin(2 * np.pi * m * u + ph * 3))
save('garou_beam', b * np.exp(-(v / .8) ** 8))
# the frame in which it lands: a star of ink strokes, open in the middle
st = np.zeros((n, n))
for k in range(34):
    a = k / 34 * 2 * np.pi + R.normal(0, .06); d = np.angle(np.exp(1j * (an - a))); r0 = R.uniform(.12, .34); r1 = R.uniform(.55, 1) if k % 3 else 1; t = np.clip((r - r0) / (r1 - r0), 0, 1); st = np.maximum(st, (np.abs(d) * r < .035 * (1 - t) ** 1.2 * (1 if k % 3 else 1.7)) * (r > r0) * (r < r1))
im = Image.fromarray((st * 255).astype(np.uint8)).resize((256, 256), Image.LANCZOS); save('garou_star', np.asarray(im) / 255.)
# three tears of a claw
c3 = np.zeros((n, n)); nz = noise(n, 9, 4)
for k in (-1, 0, 1):
    cx = k * .42 + .10 * np.cos(v.T[None, 0] if False else 0); t = np.clip((x + .92) / 1.84, 0, 1); wd = .075 * np.sin(np.pi * t ** 1.5) * (1 - .25 * abs(k)); d = np.abs(y - k * .40 - .16 * (x ** 2 - .4)); c3 = np.maximum(c3, np.clip((wd - d + .015 * (nz - .5)) / .018, 0, 1))
save('garou_claw', c3)
# pressure: a thick torn ring with weight on its outer side
q = noise(n, 5, 5); e = (r - .80 - .07 * (q - .5)); save('garou_press', np.clip(np.where(e < 0, np.exp(e * 9), np.exp(-(e / .035) ** 2)), 0, 1) * (.45 + .75 * q) * np.clip((1 - r) * 12, 0, 1))
