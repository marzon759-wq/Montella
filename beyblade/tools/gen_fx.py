"""Procedural effect textures (dust, flame, wind). Everything is generated from noise, no source images."""
import os, numpy as np
from PIL import Image
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/librabeyblade/textures/fx/')
rng = np.random.default_rng(7)

def noise(h, w, cy, cx, seed):
    """Tileable value noise with cy*cx cells."""
    g = np.random.default_rng(seed).random((cy, cx))
    y = np.arange(h) * cy / h; x = np.arange(w) * cx / w
    y0 = y.astype(int); x0 = x.astype(int)
    fy = (y - y0)[:, None]; fx = (x - x0)[None, :]
    fy = fy * fy * (3 - 2 * fy); fx = fx * fx * (3 - 2 * fx)
    a = g[y0 % cy][:, x0 % cx]; b = g[y0 % cy][:, (x0 + 1) % cx]
    c = g[(y0 + 1) % cy][:, x0 % cx]; d = g[(y0 + 1) % cy][:, (x0 + 1) % cx]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy

def fbm(h, w, cy, cx, seed, octaves=4):
    s = 0; amp = 1; tot = 0
    for o in range(octaves):
        s = s + amp * noise(h, w, cy << o, cx << o, seed + o); tot += amp; amp *= .55
    return s / tot

def sm(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)

def save(name, rgb, a):
    im = np.dstack([rgb if rgb.ndim == 3 else np.dstack([rgb] * 3), a])
    Image.fromarray((np.clip(im, 0, 1) * 255).astype('uint8'), 'RGBA').save(OUT + name + '.png', optimize=True)

def puff():
    n = 128; sheet = np.zeros((n * 4, n * 4)); shade = np.ones((n * 4, n * 4))
    yy, xx = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1
    for f in range(16):
        k = f / 15
        d = np.zeros((n, n)); r = np.random.default_rng(3)
        for b in range(22):                      # a cloud is a pile of soft balls that drift apart
            ang = b * 2.4; rad = (b / 22) ** .5 * (.50 + .20 * k); s = .24 + .16 * r.random()
            d = np.maximum(d, 1 - np.hypot(xx - np.cos(ang) * rad, yy - np.sin(ang) * rad) / s)
        nz = fbm(n, n, 4, 4, 40, 5)
        body = sm(.02, .5, d * .95 + (nz - .5) * .75 - k * .10)
        holes = sm(k * .95 - .30, k * .95 + .12, nz + (1 - np.hypot(xx, yy)) * .25)
        a = body * holes * sm(1.0, .72, np.hypot(xx, yy))
        lit = .70 + .30 * sm(.6, -.7, yy + (nz - .5) * 1.3)     # light from above
        y, x = divmod(f, 4); sheet[y*n:y*n+n, x*n:x*n+n] = a; shade[y*n:y*n+n, x*n:x*n+n] = lit
    save('puff', shade, sheet)

def flame():
    """8 frames side by side; additive, so the shape lives in rgb."""
    h, w, F = 256, 128, 8; out = np.zeros((h, w * F))
    yy, xx = np.mgrid[0:h, 0:w]; v = 1 - yy / (h - 1); u = xx / (w - 1) * 2 - 1
    big = fbm(h, w, 4, 2, 90, 4); fine = fbm(h, w, 8, 4, 120, 3)
    for f in range(F):
        s = f * h // F
        b = np.roll(big, -s, 0); g = np.roll(fine, -2 * s, 0)
        bend = (b - .5) * .9 * v + .16 * np.sin(6.283 * (f / F + v * .9)) * v
        width = .62 * (1 - v) ** .75 * sm(-.02, .16, v) + .02
        d = 1 - np.abs(u + bend) / width
        i = sm(0, .85, d + (g - .55) * 1.1 * (v + .15)) * sm(1.0, .55, v) * sm(0, .05, v)
        out[:, f*w:f*w+w] = i * sm(1, .8, np.abs(u))
    save('flame', out, np.ones_like(out))
    save('flame_body', np.ones_like(out), sm(.04, .75, out))

def gale():
    """Tileable torn wind streaks, slanted by the mesh, with real gaps in the alpha."""
    n = 256
    base = fbm(n, n, 10, 1, 200, 4); cloud = fbm(n, n, 4, 3, 230, 5)
    lines = fbm(n, n, 32, 1, 260, 2)
    a = sm(.40, .72, base * .55 + cloud * .45) * (.55 + .45 * sm(.35, .7, lines))
    rgb = .55 + .45 * sm(.3, .75, base * .5 + lines * .5)
    save('gale', rgb, a)

def spark():
    h, w = 32, 128; yy, xx = np.mgrid[0:h, 0:w]
    u = xx / (w - 1); v = np.abs(yy / (h - 1) * 2 - 1)
    wd = .08 + .75 * u ** 1.6 * sm(1, .9, u)
    i = np.exp(-(v / wd) ** 2 * 3) * u ** 1.1 * sm(1, .92, u) * sm(1, .8, v)
    save('spark', np.ones_like(i), i ** .75)

puff(); flame(); gale(); spark()
