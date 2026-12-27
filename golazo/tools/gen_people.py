#!/usr/bin/env python3
"""Paints skins and kits straight onto the sculpted body: every dot of the picture knows where on the footballer it lies."""
import os, sys, colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_player as G
from teams import TEAMS
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/golazo/textures/entity')
rng = np.random.default_rng(11); S = G.smooth
def save(a, name, colors=160): Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).quantize(colors, dither=Image.Dither.FLOYDSTEINBERG).save(os.path.join(T, name + '.png'), optimize=True)
def fb(p, o=4): return sum(G.noise(p * 2 ** i + i * 5) * .5 ** i for i in range(o))
def gb(p, c, w): d = (p - c) / w; return np.exp(-(d * d).sum(-1))

# ---------------------------------------------------------------- where the dots of the head picture lie
N = 512; HV = 384
u = (np.arange(N) + .5) / N; y = 1.81 - (np.arange(HV) + .5) / HV * .37; A, Y = np.meshgrid((u - .5) * 2 * np.pi, y); R = np.full(A.shape, .22)
_h = lambda q: G.su(G.head(q), G.neck(q), .022)
P = np.stack([np.cos(A) * R, Y, np.sin(A) * R], -1)
for _ in range(40): R = np.maximum(R - np.clip(_h(G.both(P)), -.01, .02) * .8, .001); P = np.stack([np.cos(A) * R, Y, np.sin(A) * R], -1)
Q = G.both(P); x, z = Q[..., 0], Q[..., 2]; front = S(x, .0, .05); LEFT = P[..., 2] < 0

TONES = [(236, 190, 160), (208, 154, 116), (150, 98, 66), (94, 60, 42)]
#        beard: 0 none 1 shadow 2 short 3 full 4 moustache and chin; brow weight; iris; freckles; age
FACES = [(1, 1.0, (92, 60, 34), 0), (0, .85, (62, 96, 128), 1), (2, 1.15, (66, 42, 26), 0), (3, 1.2, (74, 50, 30), 0), (0, 1.0, (58, 92, 62), 0), (4, 1.1, (58, 36, 22), 0)]
HAIRC = [(46, 32, 22), (112, 78, 44), (28, 21, 17), (36, 25, 18), (72, 48, 30), (22, 17, 14)]
def skin(t, f):
    beard, bw, iris, freck = FACES[f]; base = np.array(TONES[t], float); hair = np.array(HAIRC[f] if t < 2 else (20, 15, 12), float); iris = np.array(iris if t < 2 else (52, 32, 20), float)
    a = np.ones((HV, N, 3)) * base; mix = lambda a, c, m: a + (np.asarray(c, float) - a) * np.clip(m, 0, 1)[..., None]
    a *= (1 + .07 * fb(P * 60) + .05 * fb(P * 210, 2))[..., None]
    red, dark = base * (1.02, .74, .68), base * (.62, .50, .46)
    a = mix(a, red, .42 * gb(Q, (.070, 1.655, .042), (.03, .020, .020)) + .38 * gb(Q, (.108, 1.654, 0), (.02, .012, .012)) + .45 * S(z, .072, .084) * (y[:, None] < 1.715) + .15 * gb(Q, (.075, 1.590, 0), (.03, .012, .02)))
    a = mix(a, dark, .34 * gb(Q, (.078, 1.6775, .030), (.03, .0060, .014)) + .30 * gb(Q, (.085, 1.6955, .020), (.03, .008, .009)) + .22 * gb(Q, (.090, 1.640, .024), (.03, .013, .0040)) + .20 * gb(Q, (.09, 1.606, 0), (.03, .0035, .016)) + .8 * gb(Q, (.104, 1.6440, .0068), (.012, .0028, .0030)))
    if freck: n = G.noise(P * 420); a = mix(a, base * (.78, .62, .50), .7 * S(n, .24, .34) * (gb(Q, (.085, 1.662, .024), (.05, .015, .030)) > .3))
    # scalp and beard: roots showing through the skin
    grain = .75 + .9 * G.noise(P * 700) + .5 * G.noise(P * 330); ang = np.arctan2(Q[..., 2], Q[..., 0] + .012)
    sc = S(Y - G.hairline(ang), -.006, .006); a = mix(a, hair, sc * (.80 + .3 * grain * (1 - .5)))
    jaw = S(Y, 1.662 - .020 * front, 1.640 - .020 * front) * S(Y, 1.545, 1.566) * S(x, -.012, .008); lipz = gb(Q, (.093, 1.6222, 0), (.05, .0105, .0245))
    m = {0: 0 * jaw, 1: .24 * jaw, 2: .62 * jaw, 3: .95 * jaw}.get(beard, 0 * jaw)
    tache = gb(Q, (.09, 1.6365, .010), (.05, .0062, .0190)); goat = gb(Q, (.085, 1.593, 0), (.05, .018, .021))
    if beard in (2, 3): m = np.maximum(m, tache * (1.0 if beard == 3 else .7))
    if beard == 1: m = np.maximum(m, tache * .28)
    if beard == 4: m = np.maximum(tache * 1.0, goat * 1.1) + .10 * jaw
    a = mix(a, hair, m * (1 - np.clip(lipz * 1.7 - .25, 0, 1)) * np.clip(grain, .25, 1.15))
    # lips
    lip = np.minimum(G.cap(Q, (.0955, 1.6278, .003), (.0830, 1.6245, .0215), .0046, .0024), G.cap(Q, (.0945, 1.6172, 0), (.0835, 1.6215, .0195), .0056, .0026)); lc = base * ((.80, .53, .50) if t < 2 else (.86, .62, .60))
    a = mix(a, lc, .85 * S(lip, .0022, -.0004)); a = mix(a, dark * .45, .9 * S(np.abs(Y - 1.6227 - .001 * S(z, .010, .02)), .0016, .0004) * S(z, .0232, .0205) * front)
    # eyes: white, iris, pupil, a glint; the lashes and the crease above
    ez, ey = (z - .0312) / .0122, (Y - 1.6868); op = (ey < .0050 * np.sqrt(np.clip(1 - ez ** 2, 0, 1)) + .0004) & (ey > -.0048 * np.sqrt(np.clip(1 - ez ** 2, 0, 1))) & (np.abs(ez) < 1) & (x > .03)
    w = np.ones_like(a) * (232, 226, 218) * (1 - .30 * S(np.abs(ez), .5, 1.0))[..., None] * (1 - .28 * S(ey, .0015, .005))[..., None]; r = np.hypot(z - .0312, ey - .0003)
    w = mix(w, iris * (.62 + .75 * S(r, .0012, .0046))[..., None] if False else iris, S(r, .0055, .0047)); w = mix(w, iris * .4, S(np.abs(r - .0050), .0009, .0002)); w = mix(w, (8, 7, 7), S(r, .0028, .0021))
    gl = np.hypot(P[..., 2] * np.where(LEFT, -1, 1) - .0312 - np.where(LEFT, -.0016, .0016), ey - .0019); w = mix(w, (255, 255, 255), S(gl, .0013, .0007)); a = np.where(op[..., None], w, a)
    lash = np.abs(ey - .0052 * np.sqrt(np.clip(1 - ez ** 2, 0, 1)) - .0004); a = mix(a, hair * .35, .92 * S(lash, .0016, .0005) * (np.abs(ez) < 1.04) * front); low = np.abs(ey + .0050 * np.sqrt(np.clip(1 - ez ** 2, 0, 1))); a = mix(a, dark * .7, .55 * S(low, .0012, .0003) * (np.abs(ez) < .95) * front)
    a = mix(a, dark * .8, .45 * S(np.abs(Y - 1.6962 + .010 * ((z - .031) / .02) ** 2 * .35), .0014, .0003) * S(np.abs(z - .031), .0155, .011) * front)
    # brows, hair by hair
    t0 = np.clip((z - .0125) / .034, 0, 1); by = 1.7075 + .0050 * np.sin(t0 * 2.3) - .0050 * t0 ** 2; bh = .0040 * bw * (1 - .62 * t0 ** 1.6)
    b = S(np.abs(Y - by), bh + .0013, bh - .0012) * S(z, .0098, .0135) * S(z, .0485, .0440) * front; b *= .84 + .5 * G.noise(np.stack([P[..., 2] * 520 + Y * 300, Y * 160, 0 * Y], -1)); a = mix(a, hair * .85, b)
    # legs, arms and hands below
    M = np.ones((N - HV, N, 3)) * base; vv = (np.arange(HV, N) + .5) / N; uu = u[None]; n = np.stack(list(np.meshgrid(np.cos((u - .5) * 6.283) * 2.2, vv * 30, indexing='xy')) + [np.repeat((np.sin((u - .5) * 6.283) * 2.2)[None], N - HV, 0)], -1)
    M *= (1 + .10 * fb(n * 1.3) + .05 * fb(n * 6, 2))[..., None]; g = lambda c, wv, cu, wu: np.exp(-((vv - c) / wv) ** 2)[:, None] * np.exp(-((uu - cu) / wu) ** 2)
    kn = np.interp(.508, (.42, .72), (.872, .765)); M = mix(M, red * .92, .40 * g(kn, .010, .5, .12) + .3 * g(.885 + (1.40 - 1.155) / .64 * .111, .006, .0, .16) + .3 * g(.885 + (1.40 - 1.155) / .64 * .111, .006, 1.0, .16))
    ha = vv > .885 + (1.40 - .90) / .64 * .111; M = mix(M, red, .22 * np.repeat(ha[:, None], N, 1))
    if t < 3: M = mix(M, hair, .16 * (rng.random((N - HV, N)) > .965) * np.repeat(((vv < .872) | (vv > .925) & ~ha)[:, None], N, 1))
    save(np.concatenate([a, M]), f'skin_{t}_{f}', 200)

# ---------------------------------------------------------------- kits
K = 1024; H = 512
def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
_w = rng.random((K, K)); WEAVE = 1 + ((np.add.outer(np.arange(K) // 2, np.arange(K) // 2) % 2) - .5) * .030 + (_w - .5) * .03
def crest(d, cx, cy, r, shape, m, t, k):
    e = (30, 30, 34)
    if shape % 3 == 0: pts = [(cx - r, cy - r), (cx + r, cy - r), (cx + r, cy + r * .25), (cx, cy + r * 1.35), (cx - r, cy + r * .25)]; d.polygon(pts, fill=t, outline=e, width=3); d.polygon([(cx, cy - r + 4), (cx + r - 4, cy - r + 4), (cx + r - 4, cy + r * .2), (cx, cy + r * 1.15)], fill=k)
    elif shape % 3 == 1: d.ellipse([cx - r * 1.1, cy - r * 1.1, cx + r * 1.1, cy + r * 1.1], fill=t, outline=e, width=3); d.ellipse([cx - r * .66, cy - r * .66, cx + r * .66, cy + r * .66], fill=k); d.rectangle([cx - r * .12, cy - r * .5, cx + r * .12, cy + r * .5], fill=t)
    else: d.polygon([(cx, cy - r * 1.3), (cx + r, cy - r * .5), (cx + r, cy + r * .5), (cx, cy + r * 1.3), (cx - r, cy + r * .5), (cx - r, cy - r * .5)], fill=k, outline=e, width=3); d.polygon([(cx, cy - r * .7), (cx + r * .6, cy + r * .4), (cx - r * .6, cy + r * .4)], fill=t)
def kit(name, main, trim, shorts, socks, pattern, extra=None, shape=0, sponsor=None):
    M, C, SH, SK = rgb(main), rgb(trim), rgb(shorts), rgb(socks); X = rgb(extra) if extra is not None else C; dk = lambda c, k: tuple(int(v * k) for v in c); lum = lambda c: .3 * c[0] + .6 * c[1] + .1 * c[2]
    im = Image.new('RGB', (K, K), M); d = ImageDraw.Draw(im); V = lambda v: int(v * K); m2p = 512 / .64
    # both faces of the shirt: metres from the middle and height
    for side in (0, 1):
        ox = 256 + side * 512; Xp = lambda w: ox + w * m2p; Yp = lambda h: (1.53 - h) / .68 * 512; box = lambda a, b, c, e, f: d.rectangle([max(side * 512, Xp(a)), Yp(b), min(side * 512 + 511, Xp(c)), Yp(e)], fill=f)
        if pattern == 'stripes':
            for i in range(-5, 6, 2): box(i * .042 - .021, 1.53, i * .042 + .021, .85, C)
        elif pattern == 'thin':
            for i in range(-12, 13): box(i * .026 - .004, 1.53, i * .026 + .004, .85, C)
        elif pattern == 'hoops':
            for i in range(0, 8): box(-.33, 1.50 - i * .096, .33, 1.452 - i * .096, C)
        elif pattern == 'band': box(-.33, 1.300, .33, 1.205, C); box(-.33, 1.194, .33, 1.184, C)
        elif pattern == 'halves': box(0, 1.53, .33, .85, X)
        elif pattern == 'third': box(-.33, 1.53, -.055, .85, X)
        elif pattern == 'centre': box(-.050, 1.53, .050, .85, C); box(-.062, 1.53, -.056, .85, C); box(.056, 1.53, .062, .85, C)
        elif pattern == 'sash': d.polygon([(Xp(-.20), Yp(1.50)), (Xp(-.09), Yp(1.50)), (Xp(.22), Yp(.92)), (Xp(.11), Yp(.92))], fill=C)
        elif pattern == 'chevron':
            for k in range(2): d.polygon([(Xp(-.33), Yp(1.40 - k * .07)), (Xp(0), Yp(1.25 - k * .07)), (Xp(.33), Yp(1.40 - k * .07)), (Xp(.33), Yp(1.365 - k * .07)), (Xp(0), Yp(1.215 - k * .07)), (Xp(-.33), Yp(1.365 - k * .07))], fill=C)
        elif pattern == 'yoke': box(-.33, 1.53, .33, 1.385, X); box(-.33, 1.385, .33, 1.375, C)
        elif pattern == 'check':
            for i in range(-8, 8):
                for j in range(17):
                    if (i + j) % 2: box(i * .042, 1.53 - j * .042, i * .042 + .042, 1.53 - (j + 1) * .042, C)
        elif pattern in ('zigzag', 'fade', 'camo'):
            yy, xx = np.mgrid[0:512, 0:512]; a = np.asarray(im).copy(); t = {'zigzag': (np.abs((xx % 48) - 24) + yy) % 40 < 13, 'camo': fb(np.stack([xx * .022, yy * .022, 0 * xx], -1), 3) > .06}.get(pattern)
            t = np.clip((yy - 150) / 330, 0, 1) if t is None else t.astype(float); s0 = side * 512; a[:512, s0:s0 + 512] = a[:512, s0:s0 + 512] * (1 - t[..., None]) + np.array(X) * t[..., None]; im.paste(Image.fromarray(a.astype(np.uint8))); d = ImageDraw.Draw(im)
        # side panels, and the hem
        if pattern in ('plain', 'sides', 'fade', 'centre'):
            for s in (-1, 1): d.polygon([(Xp(s * .158), Yp(1.30)), (Xp(s * .33), Yp(1.30)), (Xp(s * .33), Yp(.85)), (Xp(s * .135), Yp(.85))], fill=C if pattern == 'sides' else dk(M, .86))
        box(-.33, .880, .33, .85, C)
        if side == 0:
            q = M if pattern not in ('stripes', 'check', 'hoops') else (245, 245, 245) if lum(M) < 128 else (24, 24, 28); inv = (245, 245, 245) if lum(M) < 150 else (24, 24, 30)
            crest(d, Xp(.082), Yp(1.375), 21, shape, M, (240, 240, 240) if lum(C) < 200 else C, X if X != (247, 247, 247) else dk(M, .6))
            bx, by = Xp(-.085), Yp(1.375); d.polygon([(bx - 16, by + 9), (bx - 2, by - 12), (bx + 2, by - 6), (bx - 5, by + 9)], fill=inv); d.polygon([(bx + 1, by + 9), (bx + 9, by - 3), (bx + 17, by + 9)], fill=inv)
            if sponsor:
                f = G_font(44); w = d.textlength(sponsor, font=f); yb = Yp(1.262)
                if pattern in ('stripes', 'check', 'hoops', 'thin', 'zigzag', 'camo', 'halves', 'third', 'centre'): d.rectangle([Xp(0) - w / 2 - 12, yb - 27, Xp(0) + w / 2 + 12, yb + 27], fill=M); inv = (245, 245, 245) if lum(M) < 150 else (24, 24, 30)
                d.text((Xp(0) - w / 2, yb - 26), sponsor, font=f, fill=inv)
    # sleeves
    d.rectangle([0, V(.5), K, V(.6245)], fill=X if pattern in ('yoke',) else M)
    if pattern == 'stripes':
        for i in range(0, K, 128): d.rectangle([i, V(.5), i + 63, V(.6245)], fill=C)
    if pattern == 'hoops': d.rectangle([0, V(.53), K, V(.57)], fill=C)
    if pattern == 'halves': d.rectangle([0, V(.5), K, V(.6245)], fill=C if X == M else dk(X, 1))
    for s in (.75, .25):
        for k in (-1, 0, 1): d.rectangle([V(s) + k * 17 - 5, V(.5), V(s) + k * 17 + 5, V(.603)], fill=C if pattern in ('plain', 'fade', 'sides', 'centre', 'chevron') else dk(M, .9) if pattern not in ('stripes', 'hoops', 'halves', 'yoke') else M if pattern == 'plain' else C)
    d.rectangle([0, V(.603), K, V(.6245)], fill=C)
    # shorts, front and back
    d.rectangle([0, V(.6245), K, V(.833)], fill=SH); st = C if C != SH else M if M != SH else dk(SH, .75)
    for e in (0, 512, 1024): d.rectangle([e - 58, V(.64), e + 58, V(.833)], fill=st); d.rectangle([e - 40, V(.64), e + 40, V(.833)], fill=SH); d.rectangle([e - 10, V(.64), e + 10, V(.833)], fill=st)
    d.rectangle([0, V(.812), K, V(.818)], fill=dk(SH, .84)); crest(d, 256 + 118, V(.785), 13, shape, SH, (240, 240, 240), st); d.line([(256, V(.64)), (256, V(.72))], fill=dk(SH, .7), width=3); d.line([(768, V(.64)), (768, V(.74))], fill=dk(SH, .7), width=3)
    # socks
    d.rectangle([0, V(.833), K, V(.986)], fill=SK); sk = C if C != SK else M if M != SK else dk(SK, .7)
    d.rectangle([0, V(.8415), K, V(.8465)], fill=sk); d.rectangle([0, V(.8505), K, V(.8555)], fill=sk); d.rectangle([0, V(.955), K, V(.986)], fill=dk(SK, .90))
    for i in range(0, K, 12): d.line([(i, V(.862)), (i, V(.986))], fill=dk(SK, .94), width=3)
    d.rectangle([0, V(.986), K, K], fill=C); im.paste(Image.new('RGB', (K, 512), C), (0, 0), COLLAR)
    a = np.asarray(im).astype(float) * WEAVE[..., None]
    # seams: shoulders, sides, sleeve ends
    for yv in (.6005,): a[V(yv) - 1:V(yv) + 1] *= .8
    im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).resize((H, H), Image.LANCZOS); im.quantize(96, dither=Image.Dither.NONE).save(os.path.join(T, 'kit_' + name + '.png'), optimize=True)
def collar_mask():
    """where the ribbed collar lies in the pictures of front and back"""
    o = np.zeros((256, 512), bool); yy = 1.53 - (np.arange(256) + .5) / 256 * .68; zz = ((np.arange(256) + .5) / 256 - .5) * .64
    for side in (0, 1):
        z, y = np.meshgrid(zz if side else -zz, yy[:64]); x = np.full(z.shape, -.3 if side else .3)
        for _ in range(60): x += np.clip(G.shirt(np.stack([x, y, z], -1)), -.02, .02) * (.7 if side else -.7)
        p = np.stack([x, y, z], -1); o[:64, side * 256:side * 256 + 256] = (G.collar(p) < .0085) | (np.abs(x) > .35)
    return Image.fromarray((o * 255).astype(np.uint8)).resize((K, 512), Image.BICUBIC)
COLLAR = collar_mask()
def G_font(sz):
    from PIL import ImageFont
    return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', sz)

def arms():
    """keepers: long sleeves down to the wrist, then gloves"""
    im = Image.new('RGB', (512, 512), (238, 238, 238)); d = ImageDraw.Draw(im); wr = int((.885 + (1.40 - .925) / .64 * .111) * 512)
    for i in range(0, 512, 9): d.line([(i, 0), (i, wr)], fill=(228, 228, 228), width=2)
    d.rectangle([0, wr - 4, 512, wr], fill=(120, 120, 120)); d.rectangle([0, wr, 512, wr + 6], fill=(25, 25, 28)); d.rectangle([0, wr + 6, 512, 512], fill=(250, 250, 250))
    for i in range(0, 512, 64): d.rectangle([i, wr + 9, i + 26, 512], fill=(40, 120, 235))
    im.save(os.path.join(T, 'keeper_arms.png'), optimize=True)

if __name__ == '__main__':
    arms()
    from concurrent.futures import ProcessPoolExecutor
    for f in os.listdir(T):
        if f.startswith(('kit_', 'skin_')): os.remove(os.path.join(T, f))
    jobs = []
    with ProcessPoolExecutor(4) as ex:
        for t in range(4):
            for f in range(6): jobs.append(ex.submit(skin, t, f))
        for i, tm in enumerate(TEAMS):
            jobs.append(ex.submit(kit, tm['id'] + '_h', *tm['home'], shape=i, sponsor=tm.get('sponsor'))); jobs.append(ex.submit(kit, tm['id'] + '_a', *tm['away'], shape=i, sponsor=tm.get('sponsor')))
        jobs.append(ex.submit(kit, 'referee', 0x16181C, 0xF2D21B, 0x16181C, 0x16181C, 'plain')); jobs.append(ex.submit(kit, 'keeper_h', 0xC9F03A, 0x1C1C1C, 0x1C1C1C, 0xC9F03A, 'zigzag', 0x9CD024, 1)); jobs.append(ex.submit(kit, 'keeper_a', 0xFF7AB0, 0x2A1440, 0x2A1440, 0xFF7AB0, 'camo', 0xE0509A, 2))
        for j in jobs: j.result()
    print(len(jobs), 'pictures')
