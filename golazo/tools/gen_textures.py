#!/usr/bin/env python3
"""Draws every picture in the mod: kits, faces, hair, boots, ball, stadium blocks, boards, crowd, icons."""
import os, json, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/golazo/textures')
rng = np.random.default_rng(7)
def out(im, name):
    p = os.path.join(R, name + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p, optimize=True)
def font(sz):
    for f in ('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', '/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf'):
        if os.path.exists(f): return ImageFont.truetype(f, sz)
    return ImageFont.load_default(sz)
def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
def smooth_noise(w, h, cx, cy, wrap=True):
    a = rng.random((cy, cx)).astype(np.float32)
    if wrap: a = np.concatenate([a, a[:, :1]], 1)
    im = Image.fromarray((a * 255).astype(np.uint8)).resize((w + (w // cx if wrap else 0), h), Image.BICUBIC)
    return np.asarray(im)[:, :w].astype(np.float32) / 255
def fbm(w, h, c, o=4):
    t = np.zeros((h, w), np.float32); a = 1; s = 0
    for i in range(o):
        t += a * smooth_noise(w, h, c * 2 ** i, max(1, c * 2 ** i * h // w)); s += a; a *= .5
    return t / s
def shade(im, m):
    a = np.asarray(im.convert('RGB')).astype(np.float32) * m[..., None]
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))

# ------------------------------------------------------------------ kits
N = 512
folds = 1 + (fbm(N, N, 5, 3) - .5) * .20
weave = 1 + ((np.add.outer(np.arange(N), np.arange(N)) % 4 < 2) - .5) * .028
def kit(name, main, trim, shorts, socks, pattern, extra=None, long_sleeve=False):
    im = Image.new('RGB', (N, N), rgb(main)); d = ImageDraw.Draw(im); T, M, S, K = rgb(trim), rgb(main), rgb(shorts), rgb(socks); X = rgb(extra if extra is not None else trim)
    Y = lambda v: int(v * N)
    if pattern == 'stripes':
        for i in range(0, N, 64): d.rectangle([i + 16, 0, i + 47, Y(.5)], fill=T)
    if pattern == 'band':
        d.rectangle([0, Y(.19), N, Y(.255)], fill=T); d.rectangle([0, Y(.262), N, Y(.268)], fill=T)
    if pattern == 'halves': d.rectangle([N // 4 + 40, 0, N // 2 - 58, Y(.5)], fill=X); d.rectangle([N // 2 + 58, 0, 3 * N // 4 - 40, Y(.5)], fill=X)
    if pattern == 'sides':
        for c in (.25, .75): d.rectangle([Y(c) - 17, Y(.1), Y(c) + 17, Y(.5)], fill=T)
    if pattern == 'sash': d.polygon([(N // 2 - 120, Y(.02)), (N // 2 - 50, Y(.02)), (N // 2 + 120, Y(.5)), (N // 2 + 50, Y(.5))], fill=T)
    if pattern == 'zigzag':
        for y in range(10, Y(.5), 26):
            for x in range(0, N, 32): d.line([(x, y), (x + 16, y + 11), (x + 32, y)], fill=X, width=5)
    if pattern == 'fade':
        for y in range(Y(.5)):
            t = max(0, y / Y(.5) * 1.5 - .55); d.line([(0, y), (N, y)], fill=tuple(int(M[i] + (X[i] - M[i]) * min(1, t) * .8) for i in range(3)))
    if pattern == 'pin':
        for i in range(0, N, 16): d.line([(i, 0), (i, Y(.5))], fill=tuple(int(M[k] * .88 + T[k] * .12) for k in range(3)), width=3)
    d.rectangle([0, 0, N, Y(.028)], fill=T)                                   # collar
    d.polygon([(N // 2 - 26, Y(.02)), (N // 2 + 26, Y(.02)), (N // 2, Y(.062))], fill=T)
    d.rectangle([0, Y(.488), N, Y(.5)], fill=T)
    # a plain shield on the heart, a small mark on the other side
    cx, cy = Y(.575), Y(.135)
    d.polygon([(cx - 13, cy - 14), (cx + 13, cy - 14), (cx + 13, cy + 4), (cx, cy + 18), (cx - 13, cy + 4)], fill=(236, 236, 236), outline=(40, 40, 40))
    d.polygon([(cx - 9, cy - 10), (cx + 9, cy - 10), (cx + 9, cy + 3), (cx, cy + 13), (cx - 9, cy + 3)], fill=T if T != (255, 255, 255) else M)
    d.line([(Y(.40), cy + 5), (Y(.425), cy - 7), (Y(.437), cy + 5)], fill=T if pattern != 'stripes' else (30, 30, 30), width=4)
    # sleeves, shorts, socks
    d.rectangle([0, Y(.51), N, Y(.69)], fill=M)
    if pattern == 'stripes':
        for i in range(0, N, 128): d.rectangle([i + 32, Y(.51), i + 95, Y(.69)], fill=T)
    d.rectangle([0, Y(.655), N, Y(.69)], fill=T)
    d.rectangle([0, Y(.69), N, Y(.88)], fill=S)
    for c in (.25, .75): d.rectangle([Y(c) - 12, Y(.70), Y(c) + 12, Y(.88)], fill=T if T != S else M)
    d.rectangle([0, Y(.862), N, Y(.875)], fill=T if T != S else M)
    d.rectangle([0, Y(.88), N, N], fill=K)
    d.rectangle([0, Y(.89), N, Y(.898)], fill=T if T != K else M); d.rectangle([0, Y(.904), N, Y(.910)], fill=T if T != K else M)
    m = folds * weave
    v = np.arange(N) / N
    m *= (1 - .10 * np.clip((v - .3) / .2, 0, 1) * (v < .5))[:, None]
    # seams under the arms
    for c in (.25, .75): m[:Y(.5), Y(c) - 1:Y(c) + 1] *= .82
    out(shade(im, m).resize((256, 256), Image.LANCZOS), 'entity/kit_' + name)
W, B = 0xF7F7F7, 0x151515
KITS = {
 'turkiye': [(0xD90F1B, W, 0xD90F1B, 0xD90F1B, 'band'), (W, 0xD90F1B, W, W, 'band')],
 'brazil': [(0xFFD90F, 0x0B8F45, 0x2146A8, W, 'plain'), (0x2146A8, 0xFFD90F, W, 0x2146A8, 'fade', 0x0C2C78)],
 'argentina': [(0x78B4E2, W, B, W, 'stripes'), (0x1B2350, 0x78B4E2, 0x1B2350, 0x1B2350, 'fade', 0x5D4A9C)],
 'france': [(0x1D2E6E, W, W, 0xC8102E, 'pin', 0x3C55A8), (W, 0x1D2E6E, 0x1D2E6E, W, 'sash')],
 'germany': [(W, B, B, W, 'sides'), (0x20342B, 0xD8C27A, 0x20342B, 0x20342B, 'zigzag', 0x2E4A3D)],
 'spain': [(0xC1121F, 0xFFC61A, 0x1D2A5E, 0xC1121F, 'sides'), (0xBFE3E8, 0xC1121F, 0xBFE3E8, 0xBFE3E8, 'pin')],
 'england': [(W, 0x1B2A5B, 0x1B2A5B, W, 'plain'), (0xB3152A, W, W, 0xB3152A, 'fade', 0x6E0B1A)],
 'italy': [(0x1B5DBE, W, W, 0x1B5DBE, 'zigzag', 0x174FA3), (W, 0x1B5DBE, 0x1B5DBE, W, 'sash')],
 'portugal': [(0xB3122A, 0xF2C230, 0x0A6B3B, 0xB3122A, 'halves', 0x0A6B3B), (W, 0x0A6B3B, W, W, 'band')],
 'netherlands': [(0xFF6A00, B, W, 0xFF6A00, 'zigzag', 0xE85C00), (0x1E3F8F, 0xFF6A00, 0x1E3F8F, 0x1E3F8F, 'pin')],
 'japan': [(0x1B2C94, W, W, 0x1B2C94, 'zigzag', 0x2B45C4), (W, 0xD0142C, W, W, 'pin')],
 'nigeria': [(0x0E9A52, W, W, 0x0E9A52, 'zigzag', 0x0A6E3A), (W, 0x0E9A52, 0x0E9A52, W, 'zigzag', 0xDDEEE2)],
}
for n, (h, a) in KITS.items():
    kit(n + '_h', *h); kit(n + '_a', *a)
kit('referee', 0x16181C, 0xF2D21B, 0x16181C, 0x16181C, 'pin')
kit('keeper_h', 0xD7F04A, 0x1C1C1C, 0x1C1C1C, 0xD7F04A, 'fade', 0x3FA648)
kit('keeper_a', 0xFF7AB0, 0x2A1440, 0x2A1440, 0xFF7AB0, 'fade', 0x7A2C9A)

# ------------------------------------------------------------------ faces and skin
tones = [(241, 200, 172), (214, 162, 124), (156, 104, 72), (96, 62, 44)]
def skin(t, f):
    n = 512; base = np.array(tones[t], np.float32)
    a = np.ones((n, n, 3), np.float32) * base
    a *= (1 + (fbm(n, n, 12, 4) - .5) * .13)[..., None]
    im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)); 
    ov = Image.new('RGBA', (n, n)); d = ImageDraw.Draw(ov)
    dk = tuple(int(c * .55) for c in tones[t]); hair = [(38, 26, 18), (22, 18, 16), (92, 62, 32), (20, 16, 14)][f] if t < 2 else (18, 14, 12)
    # looking at the picture, the middle of the face is u = .5; the eyes lie at v = .25
    def P(u, v): return (int((.5 + u) * n), int((.25 + v) * n))
    # soft shadows: sockets, under nose, lip and chin, cheeks
    sh = Image.new('L', (n, n)); q = ImageDraw.Draw(sh)
    for s in (-1, 1): q.ellipse([P(s * .068 - .036, -.026), P(s * .068 + .036, .012)], fill=120)
    q.ellipse([P(-.022, .040), P(.022, .056)], fill=140); q.ellipse([P(-.035, .083), P(.035, .097)], fill=90)
    for s in (-1, 1): q.ellipse([P(s * .115 - .03, .025), P(s * .115 + .03, .1)], fill=50)
    sh = sh.filter(ImageFilter.GaussianBlur(7)); im = Image.composite(Image.new('RGB', (n, n), tuple(int(c * .62) for c in tones[t])), im, sh)
    ch = Image.new('L', (n, n)); q = ImageDraw.Draw(ch)
    for s in (-1, 1): q.ellipse([P(s * .095 - .035, .015), P(s * .095 + .035, .06)], fill=60)
    im = Image.composite(Image.new('RGB', (n, n), tuple(int(c * k) for c, k in zip(tones[t], (1.02, .78, .74)))), im, ch.filter(ImageFilter.GaussianBlur(12)))
    # stubble or beard
    if f in (1, 3):
        b = Image.new('L', (n, n)); q = ImageDraw.Draw(b); k = 170 if f == 1 else 105
        q.polygon([P(-.20, .0), P(-.15, .045), P(-.055, .055), P(0, .052), P(.055, .055), P(.15, .045), P(.20, .0), P(.17, .15), P(.08, .185), P(-.08, .185), P(-.17, .15)], fill=k)
        q.ellipse([P(-.036, .062), P(.036, .084)], fill=20)
        nz = (rng.random((n, n)) * 90 - 45); bb = np.clip(np.asarray(b.filter(ImageFilter.GaussianBlur(5))).astype(np.float32) + nz * (np.asarray(b) > 10), 0, 255).astype(np.uint8)
        im = Image.composite(Image.new('RGB', (n, n), hair), im, Image.fromarray(bb))
    iris = [(70, 45, 28), (60, 40, 25), (70, 110, 140), (55, 80, 50)][f] if t < 2 else (48, 30, 20)
    for s in (-1, 1):
        x = s * .067
        d.ellipse([P(x - .024, -.0145), P(x + .024, .0085)], fill=(238, 234, 228)); d.ellipse([P(x - .0108, -.0135), P(x + .0108, .0085)], fill=iris); d.ellipse([P(x - .005, -.008), P(x + .005, .003)], fill=(8, 8, 8)); d.ellipse([P(x + .001, -.009), P(x + .005, -.005)], fill=(255, 255, 255))
        d.arc([P(x - .027, -.017), P(x + .027, .014)], 185, 355, fill=(25, 16, 12), width=4)
        d.line([P(x - s * .030, -.030), P(x + s * .004, -.040), P(x + s * .036, -.027)], fill=hair, width=9 if f != 2 else 7, joint='curve')
        d.ellipse([P(s * .0125 - .005, .0415), P(s * .0125 + .005, .047)], fill=tuple(int(c * .4) for c in tones[t]))
    lip = tuple(int(c * k) for c, k in zip(tones[t], (.82, .58, .56)))
    d.ellipse([P(-.033, .063), P(.033, .073)], fill=lip); d.ellipse([P(-.029, .069), P(.029, .082)], fill=tuple(min(255, int(c * 1.1)) for c in lip)); d.line([P(-.034, .071), P(0, .0725), P(.034, .071)], fill=dk, width=3)
    im = Image.alpha_composite(im.convert('RGBA'), ov.filter(ImageFilter.GaussianBlur(.9))).convert('RGB')
    # the scalp under the hair takes its colour
    sc = np.zeros((n, n), np.float32); u = np.abs(np.arange(n) / n - .5) * 2
    lim = .145 + .07 * np.clip(u * 2.2, 0, 1) + .09 * np.clip((u - .5) * 2, 0, 1)
    for x in range(n): sc[:, x] = np.clip((lim[x] - np.arange(n) / n) * 40, 0, 1)
    a = np.asarray(im).astype(np.float32); a = a * (1 - .75 * sc[..., None]) + np.array(hair, np.float32) * .75 * sc[..., None]
    # legs and arms: muscle, knees, elbows, a little hair
    v = np.arange(n) / n; uu = np.arange(n) / n
    knee = np.exp(-((v - .675) / .018) ** 2)[:, None] * np.exp(-((uu - .5) / .14) ** 2)[None]
    a *= (1 - .13 * knee)[..., None]
    if t < 3:
        legs = ((v > .56) & (v < .80))[:, None] * (rng.random((n, n)) > .985); a *= (1 - .3 * legs)[..., None]
    out(Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).resize((256, 256), Image.LANCZOS), f'entity/skin_{t}_{f}')
for t in range(4):
    for f in range(4): skin(t, f)
# keeper's sleeves and gloves, tinted when drawn
a = np.ones((256, 256, 3), np.float32) * 225; a *= (1 + (fbm(256, 256, 8, 3) - .5) * .25)[..., None]; im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)); d = ImageDraw.Draw(im)
d.rectangle([0, 214, 256, 256], fill=(245, 245, 245)); d.rectangle([0, 214, 256, 222], fill=(30, 30, 30))
for i in range(0, 256, 32): d.line([(i, 224), (i, 256)], fill=(60, 60, 60), width=3)
out(im, 'entity/keeper_arms')
# hair: strands
n = 128; st = rng.random((1, n)); st = np.repeat(st, n, 0) * .45 + fbm(n, n, 16, 3) * .75; st = np.clip(.45 + st * .75, 0, 1.2)
out(Image.fromarray(np.clip(np.repeat((st * 200)[..., None], 3, 2), 0, 255).astype(np.uint8)), 'entity/hair')
# boots
im = Image.new('RGB', (128, 128), (228, 228, 228)); d = ImageDraw.Draw(im)
d.rectangle([0, 0, 128, 34], fill=(60, 60, 60)); d.rectangle([0, 34, 128, 40], fill=(255, 255, 255)); d.rectangle([0, 112, 128, 128], fill=(60, 60, 60))
d.polygon([(30, 100), (52, 42), (62, 42), (44, 100)], fill=(40, 40, 40)); d.polygon([(52, 100), (68, 42), (74, 42), (62, 100)], fill=(40, 40, 40))
for x in range(52, 88, 7): d.line([(x, 60), (x + 4, 84)], fill=(250, 250, 250), width=2)
out(im, 'entity/boots')
# shirt numbers, one picture each: 0-22 cells in a strip of 12 numbers used
nums = list(range(0, 23)); C = 128; im = Image.new('RGBA', (C * 8, C * 3)); d = ImageDraw.Draw(im); f = font(112)
for i in nums:
    s = str(i); w = d.textlength(s, font=f); x, y = i % 8 * C, i // 8 * C
    t = Image.new('RGBA', (int(w) + 24, 150)); q = ImageDraw.Draw(t); q.text((12, 6), s, font=f, fill=(255, 255, 255, 255), stroke_width=5, stroke_fill=(0, 0, 0, 255)); bb = t.getbbox(); t = t.crop(bb); t = t.resize((min(C - 6, int(t.width * (C - 4) / t.height)), C - 4), Image.LANCZOS); im.paste(t, (x + (C - t.width) // 2, y + 2))
out(im, 'entity/numbers'); 


# ------------------------------------------------------------------ ball: the faces of a truncated icosahedron
phi = (1 + 5 ** .5) / 2
ico = np.array([(0, s, t * phi) for s in (1, -1) for t in (1, -1)] + [(s, t * phi, 0) for s in (1, -1) for t in (1, -1)] + [(t * phi, 0, s) for s in (1, -1) for t in (1, -1)], float); ico /= np.linalg.norm(ico[0])
hexs = []
for i in range(12):
    for j in range(i + 1, 12):
        for k in range(j + 1, 12):
            if min(ico[i] @ ico[j], ico[j] @ ico[k], ico[i] @ ico[k]) > .4: c = ico[i] + ico[j] + ico[k]; hexs.append(c / np.linalg.norm(c))
faces = np.concatenate([ico / 2.32744, np.array(hexs) / 2.26728])
w, h = 1024, 512; u = (np.arange(w) + .5) / w * 2 * np.pi; v = (np.arange(h) + .5) / h * np.pi
D = np.stack([np.sin(v)[:, None] * np.cos(u), np.repeat(np.cos(v)[:, None], w, 1), np.sin(v)[:, None] * np.sin(u)], -1)
q = D @ faces.T; o = np.sort(q, -1); who = q.argmax(-1); gap = (o[..., -1] - o[..., -2]) / .4303
a = np.where((who < 12)[..., None], np.array([28., 30, 38]), np.array([244., 244, 241]))
c = (D * (faces / np.linalg.norm(faces, axis=1)[:, None])[who]).sum(-1)
ring = (who < 12) & (c > .965); a[ring] = [214, 28, 44]
accent = (who >= 12) & (c > .972) ; a[accent & (c < .982)] = [40, 110, 210]
seam = np.clip(gap / .012, 0, 1); a *= (.35 + .65 * seam)[..., None]; a *= (1 + (fbm(w, h, 32, 3) - .5) * .08)[..., None]
out(Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).resize((512, 256), Image.LANCZOS), 'entity/ball')

# ------------------------------------------------------------------ net, shadow, boards
im = Image.new('RGBA', (64, 64)); d = ImageDraw.Draw(im)
for i in (0, 16, 32, 48): d.line([(i, 0), (i, 64)], fill=(245, 245, 245, 235), width=2); d.line([(0, i), (64, i)], fill=(245, 245, 245, 235), width=2)
out(im, 'entity/net')
g = np.add.outer((np.arange(64) - 31.5) ** 2, (np.arange(64) - 31.5) ** 2) ** .5 / 31.5
s = np.zeros((64, 64, 4), np.uint8); s[..., 3] = (np.clip(1 - g, 0, 1) ** .8 * 255); out(Image.fromarray(s), 'entity/shadow')
out(Image.new('RGB', (8, 8), (255, 255, 255)), 'entity/white')
prof = np.clip((8 - np.abs(np.arange(16) - 7.5)) / 2.6, 0, 1); a = np.zeros((16, 16, 4), np.uint8); a[..., :3] = 255; a[..., 3] = (prof * 255)[:, None]; out(Image.fromarray(a), 'entity/line')
ads = [('GOLAZO', 0x101828, 0xFFD400), ('KRAFT SPOR', 0x0B5D3B, 0xFFFFFF), ('CREEPER COLA', 0x1FA336, 0x0A1A0A), ('ELMAS BANK', 0x0E7C9B, 0xE8FFFF), ('REDSTONE TV', 0x8C0E0E, 0xFFFFFF), ('ENDER AIR', 0x2A0F4A, 0xE6B8FF), ('NETHER GRILL', 0xD8480A, 0xFFF2D8), ('FAIR PLAY', 0xF2F2F2, 0x123A8C)]
im = Image.new('RGB', (512, 64 * len(ads))); d = ImageDraw.Draw(im); f = font(44)
for i, (t, bg, fg) in enumerate(ads):
    y = i * 64; d.rectangle([0, y, 512, y + 63], fill=rgb(bg)); w = d.textlength(t, font=f); d.text(((512 - w) / 2, y + 4), t, font=f, fill=rgb(fg)); d.rectangle([18, y + 24, 60, y + 38], fill=rgb(fg)); d.rectangle([452, y + 24, 494, y + 38], fill=rgb(fg))
a = np.asarray(im).astype(np.float32); a[::4] *= .86; a[:, ::4] *= .9; out(Image.fromarray(a.astype(np.uint8)), 'entity/boards')

# ------------------------------------------------------------------ the crowd: 8 people sitting, the same 8 on their feet with arms up. Shirts are white, coloured when drawn
im = Image.new('RGBA', (64 * 8, 96 * 4)); shirt = Image.new('RGBA', im.size); S = 4
def person(i, up):
    big = Image.new('RGBA', (64 * S, 96 * S)); bs = Image.new('RGBA', big.size); d = ImageDraw.Draw(big); q = ImageDraw.Draw(bs)
    r = np.random.default_rng(i * 9 + 3); sk = tones[[0, 1, 0, 1, 2, 0, 1, 3][i]]; hr = [(40, 28, 20), (20, 18, 16), (110, 74, 40), (30, 26, 26), (16, 14, 12), (150, 120, 80), (60, 50, 46), (14, 12, 12)][i]
    c = lambda *a: [v * S for v in a]
    top = 34 if up else 40
    d.rounded_rectangle(c(20, 72, 44, 96), 4 * S, fill=(44, 52, 78) if i % 2 else (58, 58, 62))
    q.rounded_rectangle(c(17, top, 47, 78), 9 * S, fill=(255, 255, 255)); q.rectangle(c(30, top + 2, 34, 78), fill=(214, 214, 214) if i % 3 else (255, 255, 255))
    for s in (-1, 1):
        if up:
            q.line(c(32 + s * 13, top + 8, 32 + s * 22, top - 8), fill=(235, 235, 235), width=9 * S); d.line(c(32 + s * 22, top - 8, 32 + s * (20 + i % 3 * 3), 8), fill=sk, width=6 * S); d.ellipse(c(32 + s * (20 + i % 3 * 3) - 4, 3, 32 + s * (20 + i % 3 * 3) + 4, 12), fill=sk)
        else:
            q.line(c(32 + s * 14, top + 8, 32 + s * 17, 66), fill=(230, 230, 230), width=8 * S); d.line(c(32 + s * 17, 66, 32 + s * 6, 76), fill=sk, width=6 * S)
    d.rectangle(c(29, top - 6, 35, top + 4), fill=tuple(int(v * .8) for v in sk)); d.ellipse(c(23, top - 24, 41, top - 1), fill=sk); d.pieslice(c(22, top - 26, 42, top - 4), 180, 360, fill=hr)
    d.ellipse(c(27, top - 14, 29, top - 12), fill=(20, 20, 20)); d.ellipse(c(35, top - 14, 37, top - 12), fill=(20, 20, 20))
    if up: d.ellipse(c(29, top - 9, 35, top - 4), fill=(90, 30, 30))
    else: d.line(c(29, top - 7, 35, top - 7), fill=(120, 60, 50), width=S)
    if i in (2, 6): d.rectangle(c(21, top - 1, 43, top + 5), fill=(240, 240, 240))
    return big.resize((64, 96), Image.LANCZOS), bs.resize((64, 96), Image.LANCZOS)
for i in range(8):
    for up in (0, 1):
        b, s = person(i, up); im.paste(b, (i * 64, up * 96)); im.paste(s, (i * 64, 192 + up * 96))
a = np.asarray(im).copy(); a[..., 3] = np.where(a[..., 3] > 110, 255, 0); out(Image.fromarray(a), 'entity/crowd')

# ------------------------------------------------------------------ blocks
def grass(base, seed, n=64):
    r = np.random.default_rng(seed); a = np.ones((n, n, 3), np.float32) * base; im = Image.fromarray(a.astype(np.uint8)); d = ImageDraw.Draw(im)
    for _ in range(1500):
        x, y = r.integers(0, n, 2); l = r.integers(2, 6); k = .78 + r.random() * .42; c = tuple(int(min(255, v * k)) for v in base); dx = r.integers(-1, 2)
        for ox in (-n, 0, n):
            for oy in (-n, 0, n): d.line([(x + ox, y + oy), (x + ox + dx, y + oy - l)], fill=c)
    return im
for i in range(3):
    out(grass((66, 134, 48), i), f'block/pitch_light_{i}'); out(grass((50, 112, 38), 10 + i), f'block/pitch_dark_{i}')
out(grass((58, 104, 46), 30), 'block/runoff')
def concrete(c, seed):
    a = np.ones((32, 32, 3), np.float32) * c; a *= (1 + (fbm(32, 32, 8, 3) - .5) * .16)[..., None]; a[0] *= 1.1; a[-1] *= .85; return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
out(concrete((150, 153, 158), 1), 'block/stand'); out(concrete((92, 96, 104), 1), 'block/stand_dark')
a = np.asarray(concrete((226, 230, 234), 1)).copy(); a[:, :2] = (a[:, :2] * .8); a[:, 15:17] = (a[:, 15:17] * .88); out(Image.fromarray(a), 'block/roof')
im = Image.new('RGB', (32, 32), (214, 214, 214)); d = ImageDraw.Draw(im); d.rectangle([0, 0, 31, 31], outline=(170, 170, 170)); d.rectangle([4, 4, 27, 27], outline=(236, 236, 236)); d.rectangle([12, 14, 19, 17], fill=(120, 120, 120))
for n_, c in (('red', (200, 28, 36)), ('white', (232, 232, 236)), ('blue', (30, 72, 170)), ('gray', (96, 100, 108))):
    out(Image.fromarray(np.clip(np.asarray(im).astype(np.float32) / 214 * np.array(c), 0, 255).astype(np.uint8)), 'block/seat_' + n_)
im = Image.new('RGB', (32, 32), (70, 74, 80)); d = ImageDraw.Draw(im)
for x in (0, 16):
    for y in (0, 16): d.ellipse([x + 2, y + 2, x + 13, y + 13], fill=(255, 253, 240), outline=(190, 200, 210))
out(im, 'block/floodlight')

# ------------------------------------------------------------------ item icons
def ball_icon(n):
    y, x = np.mgrid[0:n, 0:n]; X = (x + .5) / n * 2 - 1; Y = 1 - (y + .5) / n * 2; r2 = X * X + Y * Y; Z = np.sqrt(np.clip(.86 - r2, 0, 1)); L = np.stack([X, Y, Z], -1); L /= np.linalg.norm(L, axis=-1, keepdims=True) + 1e-9
    a1, a2 = .5, .35; rx = np.array([[1, 0, 0], [0, math.cos(a1), -math.sin(a1)], [0, math.sin(a1), math.cos(a1)]]); q = (L @ rx) @ faces.T; w = q.argmax(-1); o = np.sort(q, -1); g = (o[..., -1] - o[..., -2]) / .4303
    c = np.where((w < 12)[..., None], np.array([30., 32, 40]), np.array([246., 246, 244])) * (.4 + .6 * np.clip(g / .04, 0, 1))[..., None] * (.5 + .55 * np.clip(L @ np.array([-.4, .7, .6]), 0, 1))[..., None]
    A = np.zeros((n, n, 4)); A[..., :3] = np.clip(c, 0, 255); A[..., 3] = np.clip((.86 - r2) * n / 3, 0, 1) * 255; return Image.fromarray(A.astype(np.uint8))
out(ball_icon(256).resize((64, 64), Image.LANCZOS), 'item/ball')
im = Image.new('RGBA', (64, 64)); d = ImageDraw.Draw(im); 
for i in range(12, 53, 5): d.line([(i, 16), (i, 50)], fill=(210, 210, 210, 150)); 
for i in range(16, 51, 5): d.line([(10, i), (54, i)], fill=(210, 210, 210, 150))
d.line([(8, 54), (8, 13), (55, 13), (55, 54)], fill=(250, 250, 250), width=5); out(im, 'item/goal')
im = Image.new('RGBA', (64, 64)); d = ImageDraw.Draw(im); d.ellipse([4, 24, 38, 58], fill=(206, 32, 40), outline=(90, 10, 14), width=2); d.polygon([(20, 24), (58, 14), (60, 26), (34, 36)], fill=(206, 32, 40), outline=(90, 10, 14)); d.ellipse([15, 35, 27, 47], fill=(60, 8, 10)); d.arc([8, 6, 30, 28], 150, 330, fill=(230, 200, 60), width=3); out(im, 'item/whistle')
# logo and icon
im = Image.new('RGBA', (512, 128)); d = ImageDraw.Draw(im); f = font(92); d.text((98, 8), 'G LAZO', font=f, fill=(255, 255, 255), stroke_width=5, stroke_fill=(12, 40, 22)); im.alpha_composite(ball_icon(256).resize((84, 84), Image.LANCZOS), (170, 24)); out(im, 'gui/logo')
print('ok')
