"""Pictures for Wang Ling's effects: seals, charms, swords, brush strokes. All drawn here; nothing is taken from anywhere."""
import os, math, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/denji/textures/fx/')
F = '/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc'
font = lambda s: ImageFont.truetype(F, s)
R = np.random.default_rng(63)

def save(n, a):
    """a: alpha 0..1; the picture itself is white, the paint is chosen in the game"""
    a = np.clip(a, 0, 1); im = np.zeros(a.shape + (4,), np.uint8); im[..., :3] = 255; im[..., 3] = (a * 255).astype(np.uint8)
    Image.fromarray(im).save(OUT + n + '.png', optimize=True)

def noise(h, w, cy, cx, oct=4, wrapy=True):
    """tiling noise"""
    o = np.zeros((h, w)); amp = 1; tot = 0
    for i in range(oct):
        g = R.random((cy, cx)); im = np.tile(g, (3, 3)); im = np.array(Image.fromarray((im * 255).astype(np.uint8)).resize((w * 3, h * 3), Image.BICUBIC), float) / 255
        o += amp * im[h:2 * h, w:2 * w]; tot += amp; amp *= .55; cy *= 2; cx *= 2
    return o / tot

def glow(im, r=6, k=.8):
    a = np.asarray(im, float) / 255; b = np.asarray(im.filter(ImageFilter.GaussianBlur(r)), float) / 255
    return np.clip(a + b * k, 0, 1)

def seal(N=1024):
    im = Image.new('L', (N, N), 0); d = ImageDraw.Draw(im); c = N / 2
    ring = lambda r, w: d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=w)
    ring(498, 7); ring(484, 2); ring(404, 4); ring(394, 2); ring(300, 5); ring(214, 3); ring(204, 1)
    def around(text, r, size):
        f = font(size)
        for i, ch in enumerate(text):
            a = 2 * math.pi * i / len(text); t = Image.new('L', (size * 2, size * 2), 0); ImageDraw.Draw(t).text((size, size), ch, 255, f, anchor='mm')
            t = t.rotate(-math.degrees(a), Image.BICUBIC); x, y = c + math.sin(a) * r, c - math.cos(a) * r
            im.paste(Image.new('L', t.size, 255), (int(x - size), int(y - size)), t)
    around('道可道非常道名可名非常名無名天地之始有名萬物之母', 444, 58)
    around('乾坤震巽坎離艮兌', 252, 64)
    # sixty four hexagrams
    for i in range(64):
        a = 2 * math.pi * i / 64; u = (math.sin(a), -math.cos(a)); v = (math.cos(a), math.sin(a))
        for k in range(6):
            r = 318 + k * 12; h = 11
            for s, e in (((-h, h),) if i >> k & 1 else ((-h, -3), (3, h))):
                d.line((c + u[0] * r + v[0] * s, c + u[1] * r + v[1] * s, c + u[0] * r + v[0] * e, c + u[1] * r + v[1] * e), fill=255, width=5)
    for i in range(8):
        a = math.pi * i / 4 + math.pi / 8; d.line((c + math.sin(a) * 214, c - math.cos(a) * 214, c + math.sin(a) * 300, c - math.cos(a) * 300), fill=255, width=3)
    return im
save('wang_dao', glow(seal(), 7, .7))

def heart(N=512):
    im = Image.new('L', (N, N), 0); d = ImageDraw.Draw(im); c = N / 2; r = 236
    d.pieslice((c - r, c - r, c + r, c + r), 90, 270, fill=235); d.ellipse((c - r / 2, c - r, c + r / 2, c), fill=235); d.ellipse((c - r / 2, c, c + r / 2, c + r), fill=0)
    d.ellipse((c - 34, c - r / 2 - 34, c + 34, c - r / 2 + 34), fill=0); d.ellipse((c - 34, c + r / 2 - 34, c + 34, c + r / 2 + 34), fill=235); d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=9)
    return im
save('wang_taiji', glow(heart(), 7, .6))

def charm(W=128, H=256):
    """a strip of paper: the red script on it. colour picture"""
    y, x = np.mgrid[0:H, 0:W]; n = noise(H, W, 6, 3); im = np.zeros((H, W, 4), np.uint8)
    im[..., 0] = 232 + 20 * (n - .5); im[..., 1] = 206 + 26 * (n - .5); im[..., 2] = 146 + 40 * (n - .5)
    edge = np.minimum.reduce([x - 6, W - 7 - x, y - 5, H - 6 - y]) + (n - .5) * 7; im[..., 3] = np.clip(edge * 90, 0, 255)
    p = Image.fromarray(im); d = ImageDraw.Draw(p); c = (170, 24, 18, 255)
    d.rectangle((15, 14, W - 16, H - 15), outline=c, width=3); d.text((64, 46), '敕', c, font(46), anchor='mm')
    pts = [(64, 72)]
    for i in range(26): pts.append((64 + 30 * math.sin(i * 1.25) * (1 - i / 60), 78 + i * 4.6))
    d.line(pts, fill=c, width=5, joint='curve'); d.text((64, 214), '封', c, font(42), anchor='mm')
    for q in (30, 98): d.ellipse((q - 6, 84, q + 6, 96), outline=c, width=3)
    p.save(OUT + 'wang_charm.png', optimize=True)
charm()

def sword(W=64, H=256):
    """a sword of light, point up: hard white core, soft edge"""
    im = Image.new('L', (W * 2, H * 2), 0); d = ImageDraw.Draw(im); c = W
    d.polygon([(c, 8), (c + 13, 62), (c + 11, 356), (c - 11, 356), (c - 13, 62)], fill=255); d.polygon([(c - 40, 352), (c, 366), (c + 40, 352), (c + 30, 376), (c, 382), (c - 30, 376)], fill=255); d.rectangle((c - 7, 380, c + 7, 470), fill=230); d.ellipse((c - 13, 464, c + 13, 494), fill=255)
    im = im.resize((W, H), Image.LANCZOS); a = np.asarray(im, float) / 255; b = np.asarray(im.filter(ImageFilter.GaussianBlur(5)), float) / 255
    save('wang_sword', np.clip(a * .95 + b * .75, 0, 1))
sword()

def brush(N=512, H=128):
    """one stroke of a dry brush: u along the stroke, v across. v=0 is the sharp outer edge"""
    y, x = np.mgrid[0:H, 0:N]; u = x / N; v = y / H; hair = noise(H, N, 26, 3, 3); fine = noise(H, N, 60, 5, 2)
    body = np.clip((v + .02) * 40, 0, 1) * (1 - v) ** 1.5; dry = np.clip((hair * .6 + fine * .4 - .34 - .30 * v - .18 * (1 - u)) * 6, 0, 1)
    a = np.maximum(body * dry, np.exp(-((v - .07) / .05) ** 2)) * np.clip(u * 5, 0, 1) * np.clip((1 - u) * 14, 0, 1); save('wang_brush', a)
brush()

def flow(N=256):
    """tongues of force, tiles both ways"""
    n = noise(N, N, 3, 8, 4); m = noise(N, N, 2, 12, 3); a = np.clip((np.minimum(n, 1 - np.abs(m - .5) * 1.6) - .40) * 4.2, 0, 1) ** 1.5; save('wang_flow', a)
flow()

def shatter(N=512):
    """space as broken glass: edges bright, faces faint"""
    P = R.random((58, 2)); th = P[:, 0] * 2 * math.pi; r = P[:, 1] ** .62 * 1.02; P = np.stack((r * np.cos(th), r * np.sin(th)), 1)
    y, x = np.mgrid[0:N, 0:N]; q = np.stack((x, y), -1) / N * 2 - 1; d = np.linalg.norm(q[:, :, None] - P[None, None], axis=-1); s = np.sort(d, -1); e = s[..., 1] - s[..., 0]; i = d.argmin(-1)
    rad = np.linalg.norm(q, axis=-1); face = R.random(58)[i] * .34; a = np.maximum(np.clip(1 - e / .014, 0, 1), np.clip(1 - e / .05, 0, 1) * .45); a = np.maximum(a, face); a *= np.clip((1 - rad + (R.random(58)[i] - .5) * .3) * 5, 0, 1); save('wang_glass', a)
    dark = np.clip((.96 - rad + (R.random(58)[i] - .5) * .34) * 30, 0, 1); save('wang_void', dark * (.86 + .14 * R.random(58)[i]))
shatter()

def crack(N=512):
    """a crack that runs from the middle"""
    im = Image.new('L', (N * 2, N * 2), 0); d = ImageDraw.Draw(im)
    def run(x, y, a, w, left):
        while left > 0 and w > .8:
            l = R.uniform(16, 44); a += R.normal(0, .34); nx, ny = x + math.cos(a) * l, y + math.sin(a) * l; d.line((x, y, nx, ny), fill=255, width=max(1, int(w))); x, y = nx, ny; left -= l; w *= .95
            if R.random() < .24: run(x, y, a + R.choice((-1, 1)) * R.uniform(.5, 1.1), w * .6, left * .5)
    for i in range(11): run(N, N, i * 2 * math.pi / 11 + R.normal(0, .15), 17, R.uniform(.62, .98) * N)
    save('wang_rift', glow(im.resize((N, N), Image.LANCZOS), 5, .7))
crack()

def palm(N=768):
    """an open hand modelled out of round parts and lit, so that it has knuckles, a thumb ball and lines; the light of the way runs under the skin"""
    y, x = np.mgrid[0:N, 0:N] / N * 512.
    H = np.zeros((N, N))
    def limb(pts):
        nonlocal H
        part = np.zeros((N, N))
        for (x0, y0, r0), (x1, y1, r1) in zip(pts, pts[1:]):
            t = np.clip(((x - x0) * (x1 - x0) + (y - y0) * (y1 - y0)) / ((x1 - x0) ** 2 + (y1 - y0) ** 2), 0, 1)
            r = r0 + (r1 - r0) * t; part = np.maximum(part, np.sqrt(np.clip(r * r - (x - x0 - (x1 - x0) * t) ** 2 - (y - y0 - (y1 - y0) * t) ** 2, 0, None)))
        k = 9.; m = np.maximum(H, part); H = np.where((H > 0) & (part > 0), m + k * np.exp(-np.abs(H - part) / k) * .4, m)
    limb([(196, 270, 27), (176, 190, 24), (160, 122, 21), (152, 74, 17)])
    limb([(240, 258, 28), (234, 170, 25), (231, 96, 22), (230, 40, 18)])
    limb([(286, 262, 27), (294, 180, 24), (300, 112, 21), (305, 60, 17)])
    limb([(328, 282, 24), (350, 216, 20), (366, 164, 18), (377, 122, 14)])
    limb([(214, 400, 40), (164, 352, 32), (118, 300, 25), (88, 254, 19)])
    limb([(200, 292, 40), (222, 400, 58), (236, 440, 50), (240, 520, 44)]); limb([(330, 300, 36), (310, 390, 56), (282, 440, 50), (276, 520, 44)]); limb([(262, 290, 48), (268, 420, 62)])
    g = np.exp(-(np.arange(-10, 11) / 3.2) ** 2 / 2); g /= g.sum(); B = np.apply_along_axis(np.convolve, 0, np.apply_along_axis(np.convolve, 1, H, g, 'same'), g, 'same')
    gy, gx = np.gradient(B, 512. / N)
    n = 1 / np.sqrt(1 + gx * gx + gy * gy); lit = np.clip((gx * .55 + gy * .5) * n * .9 + n * .52, 0, 1)
    inside = np.asarray(Image.fromarray(((H > 0) * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(2.2)), float) / 255
    crease = Image.new('L', (N, N), 0); d = ImageDraw.Draw(crease); k = N / 512
    def cut(p, w): d.line([(a * k, b * k) for a, b in p], fill=255, width=int(w * k), joint='curve')
    cut([(180, 330), (214, 322), (262, 334), (300, 362), (322, 398)], 4); cut([(346, 326), (312, 336), (262, 318), (226, 290)], 4); cut([(184, 336), (216, 352), (236, 392), (236, 440)], 4)
    for a, b, w in ((166, 150, 20), (180, 208, 23), (231, 122, 21), (236, 190, 24), (299, 138, 20), (292, 200, 23), (361, 178, 17), (344, 232, 19), (140, 326, 24)): cut([(a - w, b + 2), (a, b + 5), (a + w, b)], 3)
    c = np.asarray(crease.filter(ImageFilter.GaussianBlur(2)), float) / 255
    q = noise(N, N, 9, 9); veins = np.clip(1 - np.abs(q - .5) * 16, 0, 1) * inside
    rim = np.clip(inside * (1 - n) * 1.25, 0, 1)
    shade = np.clip(.16 + lit * .62 - c * .34 + veins * .34 + rim * .5, 0, 1)
    fade = np.clip((512 - y) / 110, 0, 1)
    halo = np.asarray(Image.fromarray(((H > 0) * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(14)), float) / 255
    alpha = np.maximum(inside * .93, halo * .45) * fade
    g = (np.where(inside > .3, shade, 1.) * 255).astype('uint8')
    Image.fromarray(np.dstack([g, g, g, (np.clip(alpha, 0, 1) * 255).astype('uint8')]), 'RGBA').save(os.path.join(OUT, 'wang_palm.png'))
palm()

def spiral(N=512):
    y, x = np.mgrid[0:N, 0:N]; p = x / N * 2 - 1; q = y / N * 2 - 1; r = np.hypot(p, q) + 1e-6; a = np.arctan2(q, p); n = noise(N, N, 9, 9)
    w = .5 + .5 * np.cos(3 * a - 9 * np.log(r) + n * 3.2); s = np.clip(w * 1.6 - .55, 0, 1) * np.clip((1 - r) * 2.6, 0, 1) * np.clip((r - .10) * 9, 0, 1); save('wang_spiral', s * (.55 + .7 * n))
spiral()

def arcs(N=512, H=128):
    """four frames of lightning, one under another"""
    im = Image.new('L', (N, H * 4), 0); d = ImageDraw.Draw(im)
    for k in range(4):
        def path(y0, y1, w, x0=0, x1=N, amp=34):
            n = 24; pts = [(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n + (0 if i in (0, n) else R.normal(0, amp * .5))) for i in range(n + 1)]
            pts = [(x, min(H * k + H - 9, max(H * k + 9, y))) for x, y in pts]; d.line(pts, fill=255, width=w, joint='curve'); return pts
        m = path(H * k + H / 2, H * k + H / 2, 6)
        for i in (5, 9, 14, 18): x, y = m[i]; path(y, y + R.choice((-1, 1)) * 44, 2, x, min(N, x + 130), 16)
    save('wang_arcs', glow(im, 5, .9))
arcs()
