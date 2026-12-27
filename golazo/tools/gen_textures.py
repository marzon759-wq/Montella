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
# kits, skins and the keepers' arms are painted by gen_people.py
tones = [(241, 200, 172), (214, 162, 124), (156, 104, 72), (96, 62, 44)]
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
