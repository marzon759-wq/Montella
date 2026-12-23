"""Paints the pictures the cinematics' light and dust are made of."""
import numpy as np, os
from PIL import Image, ImageDraw, ImageFilter
D = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/denji/textures/fx/'); os.makedirs(D, exist_ok=True)
rng = np.random.default_rng(7)
def save(name, a, rgb=None):
    a = np.clip(a, 0, 1); out = np.full(a.shape + (4,), 255, np.uint8)
    if rgb is not None: out[..., :3] = np.clip(rgb, 0, 255)[..., None]
    out[..., 3] = (a * 255).astype(np.uint8); Image.fromarray(out).save(D + name + '.png', optimize=True)
def grid(n):
    y, x = np.mgrid[0:n, 0:n]; x = (x + .5) / n * 2 - 1; y = (y + .5) / n * 2 - 1; return x, y, np.hypot(x, y)
def noise(n, cell, s):
    out = np.zeros((n, n)); amp = 1; tot = 0; r = np.random.default_rng(s)
    while cell >= 2:
        k = max(2, n // cell + 1); g = Image.fromarray((r.random((k, k)) * 255).astype(np.uint8)).resize((n, n), Image.BICUBIC)
        out += np.asarray(g) / 255 * amp; tot += amp; amp *= .55; cell //= 2
    return out / tot
x, y, r = grid(128); save('glow', np.clip(1 - r, 0, 1) ** 2.1)
# a shock ring: a hard bright lip, a soft body inside, torn a little
x, y, r = grid(256); th = np.arctan2(y, x); n = noise(256, 32, 3)
edge = np.exp(-((r - .93) / .022) ** 2) + .55 * np.exp(-((r - .84) / .05) ** 2) * (n > .42) + np.where(r < .93, np.clip((r - .45) / .48, 0, 1) ** 3 * .45, 0)
save('ring', edge * (r < .995) * (.72 + .5 * (n - .5)))
x, y, r = grid(64); save('streak', np.clip(1 - np.abs(x), 0, 1) ** 1.5)
x, y, r = grid(256); th = np.arctan2(y, x)
f = sum(np.clip(1 - np.abs(np.sin((th - a) / 2 * 1)) * w, 0, 1) ** 3 * np.clip(1 - r / l, 0, 1) for a, w, l in [(i * np.pi / 6 + rng.random() * .3, 26 + rng.random() * 30, .5 + .5 * rng.random()) for i in range(12)])
save('flare', f + np.clip(1 - r * 2.4, 0, 1) ** 2)
# four curls of smoke with hard, drawn edges
S = 256; atlas_a = np.zeros((S * 2, S * 2)); atlas_c = np.zeros((S * 2, S * 2))
for i in range(4):
    x, y, r = grid(S); a = np.zeros((S, S)); lit = np.zeros((S, S)); q = np.random.default_rng(20 + i)
    for _ in range(26):
        an, d = q.random() * 6.28, q.random() ** .6 * .52; R = .2 + .2 * q.random()
        cx, cy = np.cos(an) * d, np.sin(an) * d; k = np.hypot(x - cx, y - cy) / R
        body = np.clip((1 - k) * 5, 0, 1); a = np.maximum(a, body); shade = np.clip(1 - np.hypot(x - cx + .35 * R, y - cy + .5 * R) / R / 1.25, 0, 1); lit = np.where(body > .5, .62 + .38 * shade, lit)
    n = noise(S, 48, 40 + i); a *= np.clip((n - .22) * 4, 0, 1) * np.clip((1 - r) * 4, 0, 1)
    a = np.asarray(Image.fromarray((a * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(2.2))) / 255; lit = np.asarray(Image.fromarray((np.clip(lit, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(3))) / 255
    oy, ox = (i // 2) * S, (i % 2) * S; atlas_a[oy:oy+S, ox:ox+S] = a * .92; atlas_c[oy:oy+S, ox:ox+S] = np.clip(lit * (.86 + .28 * n), .5, 1)
im = Image.fromarray(np.dstack([(atlas_c * 255).astype(np.uint8)] * 3 + [(atlas_a * 255).astype(np.uint8)])); im.resize((256, 256), Image.LANCZOS).save(D + 'smoke.png', optimize=True)
# cracks that branch as they run out
N = 1024; im = Image.new('L', (N, N)); d = ImageDraw.Draw(im); q = np.random.default_rng(11)
def crack(x, y, a, w, left):
    while left > 0 and w > .8:
        s = 10 + q.random() * 22; a += (q.random() - .5) * .9; nx, ny = x + np.cos(a) * s, y + np.sin(a) * s
        if np.hypot(nx - N / 2, ny - N / 2) > N * .49: return
        d.line((x, y, nx, ny), fill=255, width=max(1, int(w))); d.ellipse((nx - w / 2, ny - w / 2, nx + w / 2, ny + w / 2), fill=255)
        if q.random() < .17: crack(nx, ny, a + q.choice([-1, 1]) * (.5 + q.random() * .6), w * .6, left * .55)
        x, y = nx, ny; left -= s; w *= .955
for i in range(17): crack(N / 2, N / 2, i * 2 * np.pi / 17 + q.random() * .25, 17 + q.random() * 9, N * (.3 + .2 * q.random()))
for R in (90, 190, 310):
    for i in range(9):
        a = q.random() * 6.28; pts = [(N / 2 + np.cos(a + t * .06) * R * (1 + .06 * q.random()), N / 2 + np.sin(a + t * .06) * R * (1 + .06 * q.random())) for t in range(int(4 + q.random() * 7))]; d.line(pts, fill=230, width=5)
im.resize((256, 256), Image.LANCZOS).save('/tmp/x.png') if False else None
a = np.asarray(im.resize((512, 512), Image.LANCZOS)) / 255; x, y, r = grid(512); save('crack', np.maximum(a, np.clip(.75 - r * 2.6, 0, .55)) * np.clip((1 - r) * 5, 0, 1))
print(os.listdir(D))
