#!/usr/bin/env python3
"""Wendigo 3.0 model + textures, built on top of the 2.1 model (base21/) so its skull, antlers and silhouette stay.

python3 build3.py  -> geo/wendigo.geo.json, textures/entity/wendigo{,_4k,_glowmask}.png, fur/wendigo.json
"""
import json, math, os, sys
import numpy as np
from numba import njit, prange
from PIL import Image
from preview import rot, FACES
HERE = os.path.dirname(os.path.abspath(__file__))
A = HERE + '/../src/main/resources/assets/wendigo/'
B = HERE + '/base21/'
rng = np.random.default_rng(30)
DEN = 23            # texels per model unit in the 4096 atlas

# ---------------------------------------------------------------- load
geo = json.load(open(B + 'wendigo.geo.json'))
G = geo['minecraft:geometry'][0]
OT = np.asarray(Image.open(B + 'wendigo.png').convert('RGBA'), np.float32)
OG = np.asarray(Image.open(B + 'wendigo_glowmask.png').convert('RGBA'), np.float32)
bones = {b['name']: dict(parent=b.get('parent'), pivot=np.array(b['pivot'], float), cubes=[]) for b in G['bones']}


class Cube:
    def __init__(s, c, h, R, uv=None, mat=None, glow=False, tone=0.0, wet=0.0, blood=0.0, axis=None, idx=-1):
        s.c, s.h, s.R, s.uv, s.mat, s.glow, s.tone, s.wet, s.blood, s.idx = np.array(c, float), np.array(h, float), np.array(R, float), uv, mat, glow, tone, wet, blood, idx
        s.eye = 0


def avg(T, uv):
    cs = []
    for u in uv.values():
        x, y = u['uv']; w, h = u['uv_size']
        r = T[int(y):max(int(y) + 1, int(y + h)), int(x):max(int(x) + 1, int(x + w))]
        if r.size: cs.append(r.reshape(-1, 4).mean(0))
    return np.mean(cs, 0)


for b in G['bones']:
    for i, c in enumerate(b.get('cubes', [])):
        inf = c.get('inflate', 0); o = np.array(c['origin'], float) - inf; s = np.array(c['size'], float) + 2 * inf
        ctr = o + s / 2; R = np.eye(3)
        if 'rotation' in c:
            R = rot(c['rotation']); p = np.array(c.get('pivot', ctr), float); ctr = p + R @ (ctr - p)
        col, gl = avg(OT, c['uv']), avg(OG, c['uv'])
        r, g_, bl, al = col
        if al < 250: m = 'saliva'
        elif gl[3] > 1 and max(s) < .8: m = 'keep'
        elif r > 1.75 * g_ and r > 34: m = 'flesh'
        elif r > 92 or (b['name'].startswith('antler') and r > 60): m = 'bone'
        elif r < 14: m = 'void'
        else: m = 'hide'
        bones[b['name']]['cubes'].append(Cube(ctr, s / 2, R, c['uv'], m, gl[3] > 1, idx=i))


def bone(name, parent, pivot):
    if name not in bones: bones[name] = dict(parent=parent, pivot=np.array(pivot, float), cubes=[])
    return bones[name]


def move(src, dst, test):
    keep = []
    for c in bones[src]['cubes']: (bones[dst]['cubes'] if test(c) else keep).append(c)
    bones[src]['cubes'] = keep


# ---------------------------------------------------------------- a longer, more deer-like muzzle
Z0, LONG = -3.9, 1.24
def warp(p):
    p = np.array(p, float)
    if p[2] < Z0:
        k = Z0 - p[2]; p[2] = Z0 - k * LONG
        p[1] -= 0.035 * k * (1 if p[1] > 50.4 else .75)          # the muzzle drops a little towards the nose
        p[0] *= 1 - 0.012 * k
    return p
FACE = ['head', 'jaw', 'tongue', 'tongue_tip', 'cheek_l', 'cheek_r'] + [d + s for d in ('drool_', 'droplet_') for s in 'l r mid'.split()]
for n in FACE:
    b = bones[n]
    if n != 'head': b['pivot'] = warp(b['pivot'])
    for c in b['cubes']:
        lo, hi = c.c - np.abs(c.R) @ c.h, c.c + np.abs(c.R) @ c.h
        if lo[2] < Z0:
            f = np.clip((Z0 - lo[2]) / (hi[2] - lo[2]), 0, 1); S = 1 + (LONG - 1) * f
            e0, e1 = warp([c.c[0], c.c[1], lo[2]]), (warp([c.c[0], c.c[1], hi[2]]))
            if n.startswith('dro'): c.c = warp(c.c); continue
            c.c = np.array([(e0[0] + e1[0]) / 2, (e0[1] + e1[1]) / 2, (e0[2] + e1[2]) / 2])
            for k in range(3): c.h[k] *= 1 + (S - 1) * abs(c.R[2, k]) ** 2

# ---------------------------------------------------------------- upper jaw, eyes
bone('snout', 'head', [0, 52.2, -3.9])
move('head', 'snout', lambda c: c.c[2] < -4.55)
for s, x in (('l', 1), ('r', -1)):
    e = bone('eye_' + s, 'head', [2.33 * x, 52.0, -2.55])
    bones['head']['cubes'] = [c for c in bones['head']['cubes'] if not (c.glow and c.mat == 'keep' and c.c[0] * x > 0 and 51.5 < c.c[1] < 52.6 and c.c[2] > -3.4)]
    ball = Cube([2.33 * x, 52.0, -2.62], [.47, .47, .47], np.eye(3), mat='eye'); ball.eye = 1
    bags = [Cube([2.33 * x, 52.0 + .53 * k, -2.72], [.62, .13, .46], rot([14 * k, 0, -9 * x]), mat='flesh', tone=-.25, wet=1) for k in (1, -1)]
    e['cubes'].append(ball); bones['head']['cubes'] += bags

# ---------------------------------------------------------------- fingers with four links
for s, x in (('l', 1), ('r', -1)):
    for i in range(4):
        f = f'fing{i}_{s}'; z = bones[f]['pivot'][2] + 0
        off = z - (-.85)
        p = f
        for k, (py, pz, px, ids) in enumerate((((12.75, -1.1, 7.85, (2, 3))), ((10.8, -1.72, 7.52, (4, 5, 6))), ((8.75, -2.95, 6.72, (7, 8, 9))))):
            n = f'fing{i}{"bcd"[k]}_{s}'
            # joints follow this finger's own cubes, not the first finger's
            own = [c for c in bones[f]['cubes'] if c.idx in ids]
            top = max(own, key=lambda c: c.c[1]); ax = max(range(3), key=lambda a: top.h[a]); d = top.R[:, ax] * top.h[ax]; d = d if d[1] > 0 else -d
            bone(n, p, top.c + d * .8); move(f, n, lambda c, ids=ids: c.idx in ids); p = n
    t = f'thumb_{s}'; p = t
    for k, ids in enumerate(((2, 3), (4, 5, 6))):
        n = f'thumb{"bc"[k]}_{s}'; own = [c for c in bones[t]['cubes'] if c.idx in ids]
        top = max(own, key=lambda c: c.c[1]); ax = max(range(3), key=lambda a: top.h[a]); d = top.R[:, ax] * top.h[ax]; d = d if d[1] > 0 else -d
        bone(n, p, top.c + d * .8); move(t, n, lambda c, ids=ids: c.idx in ids); p = n
    # hoof rolls about the pastern, ribs breathe, shoulder blades slide
    bone('hoof_' + s, 'foot_' + s, [3 * x, 2.9, 1.9]); move('foot_' + s, 'hoof_' + s, lambda c: c.c[1] < 3.05 and c.c[2] < 2.3)
    bone('ribs_' + s, 'chest', [.6 * x, 42, 2.2])
    move('chest', 'ribs_' + s, lambda c: c.c[0] * x > .35 and c.mat == 'bone' and c.c[2] < 1.6 and 37.5 < c.c[1] < 46.2)
    bone('scap_' + s, 'chest', [3.2 * x, 45.4, 2.6])
    move('chest', 'scap_' + s, lambda c: c.c[0] * x > .8 and c.mat == 'bone' and c.c[2] >= 1.9)

# ---------------------------------------------------------------- flesh laid over the old slabs
def frame(axis, normal):
    y = axis / np.linalg.norm(axis); z = normal - y * (normal @ y); z /= np.linalg.norm(z); x = np.cross(y, z)
    return np.stack([x, y, z], 1)


def strips(parent, a, b, prof, n, mat='flesh', segs=3, thick=.42, twist=.35, bulge=.0, t0=0., t1=1., phase=0., hide=.5, front=None, fbone=None, fr=np.array([0, 0, -1.])):
    """long muscle bellies around the line a->b; prof(t) -> (rx, rz)"""
    a, b = np.array(a, float), np.array(b, float); ax = b - a; L = np.linalg.norm(ax); ax /= L
    ez = fr - ax * (fr @ ax); ez /= np.linalg.norm(ez); ex = np.cross(ax, ez)
    for i in range(n):
        ph = 2 * math.pi * (i + phase) / n; j = rng.uniform(-.05, .05); s0 = t0 + rng.uniform(0, .06); s1 = t1 - rng.uniform(0, .07)
        pts = []
        for k in range(segs + 1):
            u = k / segs; t = s0 + (s1 - s0) * u; rx, rz = prof(t); q = ph + twist * (u - .5) + j
            sw = 1 + bulge * math.sin(math.pi * u)
            pts.append((a + ax * L * t + (ex * math.sin(q) * rx + ez * math.cos(q) * rz) * sw, ex * math.sin(q) / rx + ez * math.cos(q) / rz, (rx + rz) / 2))
        m = mat if rng.random() > hide + .14 else 'hide'
        isf = front is not None and math.cos(ph) > front
        dst = bones[fbone if isf else parent]['cubes']
        for (p, np_, r0), (q_, nq, r1) in zip(pts, pts[1:]):
            d = q_ - p; w = math.pi * (r0 + r1) / n * .62
            tp = .82 if (p is pts[0][0] or q_ is pts[-1][0]) else 1
            dst.append(Cube((p + q_) / 2, [w * tp, np.linalg.norm(d) / 2 * 1.06, thick / 2 * (tp + .1)], frame(d, np_ + nq), mat=m, tone=rng.uniform(-.18, .14), wet=.5))


def shrink(name, ids, k):
    for c in bones[name]['cubes']:
        if c.idx in ids and c.uv is not None:
            a = max(range(3), key=lambda i: c.h[i])
            for i in range(3):
                if i != a: c.h[i] *= k


def lerpprof(*pts):
    ts = [p[0] for p in pts]
    return lambda t: (np.interp(t, ts, [p[1] for p in pts]), np.interp(t, ts, [p[2] for p in pts]))


for s, x in (('l', 1), ('r', -1)):
    X = lambda p: np.array([p[0] * x, p[1], p[2]])
    ids = range(200)
    shrink('arm_' + s, (2, 5, 7, 8), .74); shrink('fore_' + s, (1, 12, 16), .72)
    shrink('thigh_' + s, (0, 1, 2, 3, 6, 7), .78); shrink('shin_' + s, (3, 4, 5), .72); shrink('foot_' + s, (2, 3), .78)
    bone('bicep_' + s, 'arm_' + s, X([6.4, 39, .2])); bone('quad_' + s, 'thigh_' + s, X([2.9, 25.5, -2.2])); bone('calf_' + s, 'shin_' + s, X([3, 18, 0])); bone('cord_' + s, 'fore_' + s, X([7.5, 25, .4]))
    strips('arm_' + s, X([6.0, 46, .7]), X([7.35, 31.3, 1.35]), lerpprof((0, 1.9, 2.1), (.22, 1.75, 1.9), (.5, 1.35, 1.45), (.85, .95, 1.0), (1, 1.0, 1.1)), 9, bulge=.1, front=.25, fbone='bicep_' + s, hide=.45)
    strips('fore_' + s, X([7.4, 31.6, 1.35]), X([7.7, 18.8, .15]), lerpprof((0, 1.15, 1.25), (.25, 1.3, 1.4), (.6, .85, .95), (1, .72, .8)), 8, bulge=.08, hide=.35)
    strips('cord_' + s, X([7.45, 29.5, 1.1]), X([7.7, 18.2, .1]), lerpprof((0, 1.3, 1.45), (1, .85, .98)), 5, mat='sinew', segs=2, thick=.2, twist=.2, hide=0, phase=.3)
    for c in bones['cord_' + s]['cubes']: c.h[0] = .13
    strips('thigh_' + s, X([2.7, 30.3, 1.1]), X([3.0, 21.2, -3.5]), lerpprof((0, 2.1, 2.5), (.3, 2.15, 2.45), (.7, 1.6, 1.75), (1, 1.25, 1.3)), 11, bulge=.1, front=.35, fbone='quad_' + s, hide=.5, thick=.5)
    strips('calf_' + s, X([3.0, 20.6, -3.2]), X([3.0, 12.2, 4.7]), lerpprof((0, 1.35, 1.4), (.28, 1.5, 1.6), (.65, 1.0, 1.0), (1, .72, .72)), 8, bulge=.1, hide=.45)
    strips('foot_' + s, X([3, 11.3, 5.4]), X([3, 3.3, 1.9]), lerpprof((0, 1.1, 1.15), (.4, .8, .85), (1, .95, 1.0)), 6, mat='sinew', segs=2, thick=.3, hide=.4)
    # flank between ribs and hip, buttock
    strips('waist', X([2.2, 31.2, .9]), X([3.4, 38.6, .7]), lerpprof((0, .9, 1.8), (.5, .55, 1.4), (1, 1.0, 1.9)), 6, hide=.6, phase=.25, thick=.35)
    strips('scap_' + s, X([1.2, 45.6, 3.2]), X([4.1, 40.0, 3.1]), lerpprof((0, 1.0, .7), (.5, 1.4, .8), (1, .5, .5)), 5, hide=.7, fr=np.array([0, 0, 1.]), thick=.3)
    # skin drawn tight between the ribs' ends and the back
    for k in range(6):
        y = 38.6 + k * 1.15; r = 4.45 + min(k, 3) * .28
        pts = [np.array([x * r * math.sin(q), y + .35 * math.cos(q), .7 + 2.9 * -math.cos(q)]) for q in (1.25, 1.75, 2.25, 2.75)]
        for p, q in zip(pts, pts[1:]):
            d = q - p; nrm = np.array([(p + q)[0] / 2, 0, (p + q)[2] / 2 - .7])
            bones['ribs_' + s]['cubes'].append(Cube((p + q) / 2, [.27, np.linalg.norm(d) / 2 * 1.08, .2], frame(d, nrm), mat='bone' if k % 5 != 4 else 'flesh', tone=-.32, blood=.2))

# vertebrae: a spinous process, two transverse ones, a disc between
spine = [(29.2, 3.2, 'body'), (30.7, 3.3, 'body'), (32.3, 3.25, 'waist'), (33.9, 3.2, 'waist'), (35.5, 3.25, 'waist'), (37.0, 3.4, 'waist'), (38.6, 3.7, 'chest'), (40.2, 4.0, 'chest'), (41.8, 4.25, 'chest'), (43.4, 4.3, 'chest'), (45.0, 4.1, 'chest')]
for i, (y, z, bn) in enumerate(spine):
    k = 1 + .35 * math.sin(math.pi * i / 10); D = bones[bn]['cubes']
    D.append(Cube([0, y, z - .3], [.5, .5, .55], rot([rng.uniform(-6, 6), 0, 0]), mat='bone', tone=-.12))
    D.append(Cube([rng.uniform(-.06, .06), y - .25, z + .45 * k], [.16, .3, .75 * k], rot([24, 0, rng.uniform(-6, 6)]), mat='bone', tone=.05))
    for x in (1, -1): D.append(Cube([.78 * x, y, z - .15], [.5, .17, .2], rot([0, -18 * x, 12 * x]), mat='bone', tone=-.18))
    D.append(Cube([0, y + .8, z - .4], [.4, .26, .42], np.eye(3), mat='flesh', tone=-.1, wet=1))
# throat cords and a hanging strip of hide
for x in (1, -1):
    strips('neck', [.75 * x, 45.6, -.2], [.9 * x, 50.4, -1.5], lerpprof((0, .55, .6), (1, .4, .45)), 5, segs=3, hide=.3, thick=.24)
strips('neck', [0, 45.4, -.9], [0, 50.2, -2.2], lerpprof((0, .5, .5), (1, .42, .42)), 6, segs=5, mat='flesh', hide=.0, thick=.24, twist=0)
# saliva strands between the jaws: thin, they stretch when the mouth opens
for n, (x, z) in enumerate(((1.05, -7.6), (-1.0, -8.6), (.35, -9.9), (-1.35, -6.2))):
    p = warp([x, 49.25, z / LONG - .7]); bb = bone(f'strand{n}', 'snout', p + [0, .25, 0])
    for k in range(4):
        w = (.1, .055, .05, .085)[k]; bb['cubes'].append(Cube(p + [0, .1 - k * .3, 0], [w / 2, .17, w / 2], np.eye(3), mat='saliva'))
# the back of the skull is round, not a plate
for (x, y, z, hx, hy, hz, rx, rz) in ((0, 53.6, 3.1, 1.55, 1.0, .55, -16, 0), (0, 52.0, 3.35, 1.25, .95, .5, 4, 0), (0, 50.9, 2.9, .95, .55, .6, 30, 0), (1.5, 52.6, 2.85, .7, 1.25, .5, 0, 8), (-1.5, 52.6, 2.85, .7, 1.25, .5, 0, -8), (0, 52.9, 3.75, .2, 1.1, .3, -4, 0), (.85, 51.3, 3.3, .6, .25, .35, 0, -14), (-.85, 51.3, 3.3, .6, .25, .35, 0, 14)):
    bones['head']['cubes'].append(Cube([x, y, z], [hx, hy, hz], rot([rx, 0, rz]), mat='bone', tone=-.1 + rng.uniform(-.06, .06)))
# deeper sockets, gum line and extra uneven teeth
for s, x in (('l', 1), ('r', -1)):
    for k in range(9):
        z = -4.6 - k * .56; xx = x * (1.42 - .035 * k + rng.uniform(-.05, .05)); L = rng.choice([.34, .45, .62, .85], p=[.35, .3, .22, .13]) * (1.25 if k in (6, 7) else 1)
        p = warp([xx, 49.55, z / 1]); bones['snout']['cubes'].append(Cube(p - [0, L * .5 - .1, 0], [.115, L / 2 + .1, .14], rot([rng.uniform(-14, 14), rng.uniform(-20, 20), rng.uniform(-10, 10)]), mat='tooth', tone=rng.uniform(-.3, .05), blood=.5))
        bones['snout']['cubes'].append(Cube(p + [0, .14, 0], [.17, .13, .27], rot([0, 0, 10 * x]), mat='gum', wet=1, tone=rng.uniform(-.2, .1)))
# the small detail is a bone of its own so far-away creatures can drop it
RIGID = {}
for n in list(bones):
    if n.startswith(('dro', 'eye', 'strand', 'tongue', 'fing', 'thumb')): continue
    small = [c for c in bones[n]['cubes'] if max(c.h) < .62 and not c.glow and c.mat not in ('eye',)]
    if len(small) >= 6:
        d = bone(n + '_x', n, bones[n]['pivot']); d['cubes'] = small; bones[n]['cubes'] = [c for c in bones[n]['cubes'] if c not in small]; RIGID[n + '_x'] = n

# ---------------------------------------------------------------- buried faces
def inside(P, cubes, skip):
    r = np.zeros(len(P), bool)
    for c in cubes:
        if c is skip or c.mat == 'saliva': continue
        r |= np.all(np.abs((P - c.c) @ c.R) < c.h - .004, 1)
    return r
groups = {}
for n, b in bones.items(): groups.setdefault(RIGID.get(n, n), []).extend(b['cubes'])
faces = []; culled = 0
AX = {'north': (0, 1, 2, -1), 'south': (0, 1, 2, 1), 'west': (2, 1, 0, 1), 'east': (2, 1, 0, -1), 'up': (0, 2, 1, 1), 'down': (0, 2, 1, -1)}
gr = np.array([(u, v) for u in np.linspace(.06, .94, 5) for v in np.linspace(.06, .94, 5)])
for n, b in bones.items():
    grp = groups[RIGID.get(n, n)]
    for c in b['cubes']:
        c.faces = {}
        for f, cor in FACES.items():
            K = np.array(cor, float) * 2 - 1
            q = [c.c + c.R @ (c.h * k) for k in K]
            P = np.array([q[0] * (1 - u) * (1 - v) + q[1] * u * (1 - v) + q[2] * u * v + q[3] * (1 - u) * v for u, v in gr])
            nrm = c.R[:, AX[f][2]] * AX[f][3]
            if c.uv is not None and f not in c.uv: continue
            if c.mat != 'saliva' and c.mat != 'eye' and inside(P + nrm * .02, grp, c).all(): culled += 1; continue
            c.faces[f] = (q, nrm); faces.append((c, f, n))
print('cubes', sum(len(b['cubes']) for b in bones.values()), 'bones', len(bones), 'faces', len(faces), 'culled', culled)

# ---------------------------------------------------------------- atlas (4096, even sizes so the 2048 one is an exact half)
rects = []
for c, f, n in faces:
    a, b_, *_ = AX[f]; d = DEN * (2.4 if c.mat == 'eye' else 1.5 if n.startswith(('head', 'snout', 'jaw', 'tongue', 'cheek')) else 1)
    e = lambda v: max(2, int(math.ceil(v / 2)) * 2)
    rects.append((e(2 * c.h[a] * d), e(2 * c.h[b_] * d)))
order = sorted(range(len(rects)), key=lambda i: (-rects[i][1], -rects[i][0])); pos = [None] * len(rects); PAD = 2
x = y = 0; row = 0; SZ = 4096
for i in order:
    w, h = rects[i]
    if x + w + PAD > SZ: x = 0; y += row + PAD; row = 0
    if y + h > SZ: raise SystemExit('atlas full')
    pos[i] = (x, y); x += w + PAD; row = max(row, h)
print('atlas used', round((y + row) / SZ, 3))

# ---------------------------------------------------------------- occupancy grid for ambient occlusion
LO = np.array([-26., -1., -16.]); CELL = .22; DIM = (np.array([52., 82., 32.]) / CELL).astype(int)
occ = np.zeros(DIM, np.uint8)
for n, b in bones.items():
    if n.startswith(('dro', 'strand')): continue
    for c in b['cubes']:
        ext = np.abs(c.R) @ c.h; i0 = np.maximum(((c.c - ext - LO) / CELL).astype(int), 0); i1 = np.minimum(((c.c + ext - LO) / CELL).astype(int) + 1, DIM)
        I = np.stack(np.meshgrid(*[np.arange(p, q) for p, q in zip(i0, i1)], indexing='ij'), -1)
        if I.size == 0: continue
        P = (I + .5) * CELL + LO - c.c
        occ[i0[0]:i1[0], i0[1]:i1[1], i0[2]:i1[2]] |= np.all(np.abs(P @ c.R) <= c.h + .05, -1)


@njit(cache=True)
def h3(x, y, z, s):
    n = (x * 374761393 + y * 668265263 + z * 1274126177 + s * 974711) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1103515245) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535.


@njit(cache=True)
def vn(x, y, z, s):
    i, j, k = math.floor(x), math.floor(y), math.floor(z); a, b, c = x - i, y - j, z - k
    a, b, c = a * a * (3 - 2 * a), b * b * (3 - 2 * b), c * c * (3 - 2 * c); r = 0.
    for u in range(2):
        for v in range(2):
            for w in range(2):
                r += h3(int(i) + u, int(j) + v, int(k) + w, s) * (a if u else 1 - a) * (b if v else 1 - b) * (c if w else 1 - c)
    return r


@njit(cache=True)
def fbm(x, y, z, s):
    return (vn(x, y, z, s) * .5 + vn(x * 2.1, y * 2.1, z * 2.1, s + 1) * .28 + vn(x * 4.3, y * 4.3, z * 4.3, s + 2) * .14 + vn(x * 8.9, y * 8.9, z * 8.9, s + 3) * .08)


@njit(cache=True)
def cell(x, y, z, s):
    i, j, k = math.floor(x), math.floor(y), math.floor(z); d1 = d2 = 9.
    for u in range(-1, 2):
        for v in range(-1, 2):
            for w in range(-1, 2):
                a, b, c = int(i) + u, int(j) + v, int(k) + w
                d = math.sqrt((a + h3(a, b, c, s) - x) ** 2 + (b + h3(a, b, c, s + 5) - y) ** 2 + (c + h3(a, b, c, s + 9) - z) ** 2)
                if d < d1: d2 = d1; d1 = d
                elif d < d2: d2 = d
    return d1, d2


nd = 14; k = np.arange(nd) + .5; ph = np.arccos(1 - 2 * k / nd); th = math.pi * (1 + 5 ** .5) * k
DIRS = np.stack([np.cos(th) * np.sin(ph), np.cos(ph), np.sin(th) * np.sin(ph)], 1)


@njit(parallel=True, cache=True)
def paint(P, N, U, V, L, W, Tn, base, mat, wet, blood, tone, occ, LO, CELL, DIRS, seed, rgb):
    """P texel world pos, U metres along the long axis, V across; mat 0 hide 1 flesh 2 bone 3 sinew 4 tooth 5 gum 6 void"""
    for i in prange(len(P)):
        p = P[i]; n = N[i]; m = mat; r, g, b = base[i]
        hit = 0.; tot = 0.
        for d in range(len(DIRS)):
            dx, dy, dz = DIRS[d]; c = dx * n[0] + dy * n[1] + dz * n[2]
            if c < 0: dx, dy, dz, c = -dx, -dy, -dz, -c
            tot += c
            for s in range(1, 9):
                q = .16 + s * .36
                a = int((p[0] + n[0] * .2 + dx * q - LO[0]) / CELL); e = int((p[1] + n[1] * .2 + dy * q - LO[1]) / CELL); f = int((p[2] + n[2] * .2 + dz * q - LO[2]) / CELL)
                if a < 0 or e < 0 or f < 0 or a >= occ.shape[0] or e >= occ.shape[1] or f >= occ.shape[2]: break
                if occ[a, e, f]: hit += c * (1 - s / 10.); break
        ao = 1 - hit / tot
        x, y, z = p; big = fbm(x * .35, y * .35, z * .35, 11); mid = fbm(x * 1.1, y * 1.1, z * 1.1, 21); fine = fbm(x * 4.5, y * 4.5, z * 4.5, 31); gr = vn(x * 13, y * 13, z * 13, 41)
        eu = min(U[i], L - U[i]); ev = min(V[i], W - V[i]); ed = min(eu, ev)
        fib = fbm(V[i] * 7 + seed, U[i] * .9, seed * 1.7, 51)
        light = .86 + .20 * n[1] - .05 * n[2]
        if m == 2 or m == 4:
            t = .80 + .42 * fine + .16 * (fib - .5) + tone; r *= t; g *= t * (.985 + .03 * mid); b *= t * (.95 + .1 * mid)
            pore = vn(x * 9, y * 9, z * 9, 61)
            if pore < .2: k_ = .72; r *= k_; g *= k_ * .97; b *= k_ * .92
            cr = abs(fbm(x * 1.25 + 3, y * 1.25, z * 1.25, 71) - .5); br = abs(fbm(x * 3.1, y * 3.1 + 9, z * 3.1, 81) - .5)
            if cr < .0065 + .005 * (big > .55): r *= .3; g *= .25; b *= .2
            elif cr < .016: r *= .74; g *= .7; b *= .64
            if br < .006 and big > .46: r *= .5; g *= .45; b *= .4
            st = max(0., mid - .52) * 2.6; r *= 1 - .35 * st; g *= 1 - .47 * st; b *= 1 - .62 * st            # old brown stain
            if ed < .07: r = r * 1.18 + 8; g = g * 1.16 + 7; b = b * 1.12 + 5
            mo = max(0., big - .6) * 2.0 * max(0., n[1]); r *= 1 - .3 * mo; g *= 1 - .08 * mo; b *= 1 - .35 * mo                  # moss film on top faces
            if m == 4:
                up = min(1., max(0., U[i] / max(L, .01))); r *= .72 + .4 * up; g *= .60 + .5 * up; b *= .42 + .55 * up
        elif m == 1 or m == 5 or m == 3:
            t = .42 + 1.05 * fib + .25 * (fine - .5) + tone; r *= t; g *= t * (.86 + .3 * fine); b *= t * (.9 + .2 * mid)
            ve = abs(fbm(x * .9, y * .55, z * .9 + 5, 91) - .5)
            if ve < .012: r = r * .5 + 6; g *= .5; b = b * .62 + 9
            fat = max(0., fbm(x * 1.7, y * .7, z * 1.7, 95) - .62) * 4; r += 60 * fat; g += 44 * fat; b += 30 * fat
        elif m == 0:
            d1, d2 = cell(x * 2.6, y * 2.0, z * 2.6, 3); t = .74 + .55 * fine + .25 * (gr - .5) + .2 * (fib - .5) + tone; r *= t; g *= t; b *= t
            if d2 - d1 < .07: r = r * .5 + 7; g *= .42; b *= .42
            elif d2 - d1 < .13: r *= 1.12; g *= 1.08; b *= 1.05
            br_ = max(0., big - .54) * 2.2; r += 26 * br_; g += 3 * br_; b += 12 * br_                                   # bruising
            sc = fbm(x * 1.4, y * 1.4 + 20, z * 1.4, 101)
            if sc > .66: r = r * .7 + 46; g = g * .6 + 7; b = b * .6 + 8                                              # open sores
            elif sc > .635: r *= .55; g *= .5; b *= .5
            mu = max(0., 1 - y / 13) * (.4 + mid); r = r * (1 - .5 * mu) + 48 * mu * .5; g = g * (1 - .5 * mu) + 36 * mu * .5; b = b * (1 - .5 * mu) + 25 * mu * .5
        # fresh and dried blood: muzzle, hands, chest
        w = blood
        dz = z + 8.; dm = math.sqrt(x * x * .6 + (y - 48.3) ** 2 * .35 + dz * dz * .25); w += max(0., 1 - dm / 4.6) * .62
        w += max(0., 1 - abs(y - 9.5) / 9.) * .55 * (abs(x) > 5.2)
        w += max(0., 1 - math.sqrt(x * x + (y - 43) ** 2 * .3 + (z + 3) ** 2) / 4.) * .34
        run = fbm(x * 2.4, y * .55, z * 2.4, 111) * .7 + fbm(x * 6, y * 1.6, z * 6, 121) * .3
        k_ = (w - (1 - run) * .95 + .12) * 5
        if k_ > 0 and m != 6:
            k_ = min(1., k_); dry = min(1., max(0., mid * 1.7 - .35)); lum = .55 + .7 * (r + g + b) / 420
            br, bg, bb = (92 - 44 * dry) * lum, (9 + 8 * dry) * lum, (10 + 3 * dry) * lum; kk = k_ * .82; r += (br - r) * kk; g += (bg - g) * kk; b += (bb - b) * kk
        # wet light
        we = max(wet, .8 * min(1., max(0., k_)) if m != 6 else 0.)
        if we > 0 and m != 6:
            sp = fbm(V[i] * 5 + seed, U[i] * 1.5, seed + z, 131); hl = max(0., sp - .60) * 5 * we * (.5 + .5 * max(0., n[1] + .3)); r += 95 * hl; g += 74 * hl; b += 70 * hl
        gm = max(0., .62 - ao) * 1.2; q = light * (.30 + .78 * ao)
        if m != 6: r *= q * (1 - .1 * gm); g *= q * (1 - .28 * gm); b *= q * (1 - .34 * gm)
        else: r *= .8; g *= .7; b *= .7
        rgb[i, 0] = r; rgb[i, 1] = g; rgb[i, 2] = b


PAL = dict(hide=(58, 47, 43), flesh=(70, 27, 25), bone=(150, 130, 106), sinew=(112, 78, 66), tooth=(176, 156, 116), gum=(92, 24, 28), void=(5, 2, 2))
MID = dict(hide=0, flesh=1, bone=2, sinew=3, tooth=4, gum=5, void=6)
T4 = np.zeros((SZ, SZ, 4), np.float32); G4 = np.zeros((SZ, SZ, 4), np.float32); uvs = {}
Pl, Nl = [], []
import time; t0 = time.time()
for i, (c, f, n) in enumerate(faces):
    w, h = rects[i]; px, py = pos[i]; q, nrm = c.faces[f]
    c.__dict__.setdefault('out', {})[f] = {'uv': [px / 2, py / 2], 'uv_size': [w / 2, h / 2]}
    s = (np.arange(w) + .5) / w; t = (np.arange(h) + .5) / h; S_, T_ = np.meshgrid(s, t)
    old = None
    if c.uv is not None:
        u = c.uv[f]; x0, y0 = u['uv']; uw, uh = u['uv_size']
        fx, fy = x0 + S_ * uw, y0 + T_ * uh
        if c.mat in ('saliva', 'keep'):
            a, b_ = np.clip(fy.astype(int), 0, 2047), np.clip(fx.astype(int), 0, 2047); old = OT[a, b_]; G4[py:py + h, px:px + w] = OG[a, b_]
        else:
            lim = lambda v, lo, hi: np.clip(v, min(lo, hi) + .5, max(min(lo, hi) + .5, max(lo, hi) - .5)) - .5
            fx, fy = lim(fx, x0, x0 + uw), lim(fy, y0, y0 + uh); xi, yi = np.floor(fx).astype(int), np.floor(fy).astype(int); a, b_ = (fx - xi)[..., None], (fy - yi)[..., None]
            g_ = lambda yy, xx: OT[np.clip(yy, 0, 2047), np.clip(xx, 0, 2047)]
            old = (g_(yi, xi) * (1 - a) + g_(yi, xi + 1) * a) * (1 - b_) + (g_(yi + 1, xi) * (1 - a) + g_(yi + 1, xi + 1) * a) * b_
    if c.mat in ('saliva', 'keep'):
        if old is None:
            old = np.zeros((h, w, 4), np.float32); old[:] = (150, 172, 168, 118); old[:, : max(1, w // 3)] = (222, 236, 230, 190)
        T4[py:py + h, px:px + w] = old; continue
    if c.mat == 'eye':
        P = q[0] + S_[..., None] * (q[1] - q[0]) + T_[..., None] * (q[3] - q[0]) - c.c; d = P / np.linalg.norm(P, axis=-1, keepdims=True)
        an = np.arccos(np.clip(-d[..., 2], -1, 1)); az = np.arctan2(d[..., 1], d[..., 0]); st = np.sin(az * 23 + 3 * np.sin(az * 5)) * .5 + .5
        col = np.stack([np.full_like(an, 36), np.full_like(an, 20), np.full_like(an, 17)], -1); v = (np.sin(az * 9 + an * 8) > .93) & (an > .7); col[v] = (92, 14, 12)
        ir = an < .60; heat = np.clip(1 - np.abs(an - .33) / .27, 0, 1) * (.55 + .45 * st); col[ir] = (np.stack([90 + 165 * heat, 14 + 96 * heat ** 2, 6 + 24 * heat ** 3], -1))[ir]
        rim = (an > .54) & (an < .68); col[rim] = (14, 5, 4)
        pu = (np.abs(d[..., 0]) < .075) & (np.abs(d[..., 1]) < .30) & (d[..., 2] < 0); col[pu] = (3, 1, 1)
        sp = np.linalg.norm(P - np.array([-.2, .22, -c.h[2]]), axis=-1) < .065; col[sp] = (235, 200, 170)
        T4[py:py + h, px:px + w, :3] = col; T4[py:py + h, px:px + w, 3] = 255
        gl = np.zeros((h, w, 4)); gl[ir & ~pu, :3] = col[ir & ~pu]; gl[ir & ~pu, 3] = 255; G4[py:py + h, px:px + w] = gl; continue
    a, b_, *_ = AX[f]; W, H = 2 * c.h[a], 2 * c.h[b_]
    P = (q[0] + S_[..., None] * (q[1] - q[0]) + T_[..., None] * (q[3] - q[0])).reshape(-1, 3)
    if H >= W: U, V, L, W_ = (1 - T_) * H, S_ * W, H, W
    else: U, V, L, W_ = S_ * W, T_ * H, W, H
    base = np.empty((w * h, 3), np.float32)
    if old is None: base[:] = PAL[c.mat]
    else:
        pal = np.array(PAL[c.mat], np.float32); o = old.reshape(-1, 4)[:, :3]; m_ = o.mean(0); base[:] = o * .62 + (o / np.maximum(m_, 6) * (m_ * .45 + pal * .55)) * .38
    rgb = np.empty((w * h, 3), np.float32)
    paint(P, np.broadcast_to(nrm, P.shape).copy(), U.ravel(), V.ravel(), L, W_, 0, base, MID[c.mat], c.wet, c.blood, c.tone, occ, LO, CELL, DIRS, float(rng.uniform(0, 50)), rgb)
    T4[py:py + h, px:px + w, :3] = rgb.reshape(h, w, 3); T4[py:py + h, px:px + w, 3] = 255
print('painted', round(time.time() - t0), 's')
T4 = np.clip(T4, 0, 255)


def half(T):
    a = T[..., 3:4]; s = lambda M: M[::2, ::2] + M[1::2, ::2] + M[::2, 1::2] + M[1::2, 1::2]
    al = s(a) / 4; c = s(T[..., :3] * a) / np.maximum(s(a), 1); return np.concatenate([c, al], -1)


tex = A + 'textures/entity/'
def save(T, n): Image.fromarray(np.clip(T + .5, 0, 255).astype(np.uint8), 'RGBA').save(tex + n, optimize=True)
T2 = half(T4); G2 = half(G4); G2[G2[..., 3] < 20] = 0
save(T2, 'wendigo.png'); save(G2, 'wendigo_glowmask.png')
if '--fast' not in sys.argv:
    # the big one is stored with a palette-friendly 7-bit depth: half the file, no visible step
    q = T4.copy(); q[..., :3] = np.round(q[..., :3] / 3) * 3; save(q, 'wendigo_4k.png')


def euler(R):
    b = -math.asin(max(-1, min(1, R[2, 0]))); a = math.atan2(R[2, 1], R[2, 2]); g = math.atan2(R[1, 0], R[0, 0])
    return [round(-math.degrees(a), 3), round(math.degrees(b), 3), round(-math.degrees(g), 3)]


out = []
r4 = lambda v: [round(float(k), 4) for k in v]
for n, b in bones.items():
    e = {'name': n}
    if b['parent']: e['parent'] = b['parent']
    e['pivot'] = r4(b['pivot']); cs = []
    for c in b['cubes']:
        if not c.faces: continue
        d = {'origin': r4(c.c - c.h), 'size': r4(2 * c.h)}; eu = euler(c.R)
        if any(abs(v) > .01 for v in eu): d['rotation'] = eu; d['pivot'] = r4(c.c)
        d['uv'] = c.out; cs.append(d)
    if cs: e['cubes'] = cs
    out.append(e)
G['bones'] = out
json.dump(geo, open(A + 'geo/wendigo.geo.json', 'w'), separators=(',', ':'))

# ---------------------------------------------------------------- fur: a mane, longer back hair and an undercoat
fur = json.load(open(B + 'fur.json')); add = 0
for n, L in fur.items():
    more = []
    for s in L:
        p, nr, d, ln, w, sh, ph = np.array(s[:3]), np.array(s[3:6]), np.array(s[6:9]), *s[9:]
        copies = 1 if n in ('collar', 'neck', 'chest') else 0
        for _ in range(copies):
            j = rng.normal(0, .35, 3); j -= nr * (j @ nr); dd = d + rng.normal(0, .18, 3); dd /= np.linalg.norm(dd); under = rng.random() < .45
            more.append([*np.round(p + j, 3).tolist(), *nr.tolist(), *np.round(dd, 3).tolist(), round(ln * (.5 if under else rng.uniform(.9, 1.35)), 3), round(w * (1.3 if under else .8), 3), int(rng.choice([0, 0, 1, 2])), round(rng.uniform(0, 6.28), 3)])
    L += more; add += len(more)
json.dump(fur, open(A + 'fur/wendigo.json', 'w'), separators=(',', ':'))
print('fur +', add, {f: round(os.path.getsize(tex + f) / 1e6, 1) for f in os.listdir(tex) if f.startswith('wendigo')})
json.dump({n: [b['parent'], r4(b['pivot'])] for n, b in bones.items()}, open(HERE + '/base21/skeleton3.json', 'w'))
