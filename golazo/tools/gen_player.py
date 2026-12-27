#!/usr/bin/env python3
"""
Sculpts the footballer. Muscles, clothes, face, hair and boots are written as smooth solids (signed distances), turned into
a skin, thinned out for three distances, tied to the bones and shaded with their own soft shadows.
Writes assets/golazo/mesh/player_{0,1,2}.bin.   needs numpy, scipy, scikit-image, fast-simplification
"""
import os, struct, sys
import numpy as np
from skimage.measure import marching_cubes
import fast_simplification as fs
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/golazo/mesh'); os.makedirs(OUT, exist_ok=True)
PARTS = ['KIT', 'SKIN', 'BOOT', 'ARM', 'HAND', 'NUMBER', 'HAIR0', 'HAIR1', 'HAIR2', 'HAIR3', 'HAIR4', 'HAIR5']
HIPS, SPINE, CHEST, NECK, HEAD, UAR, FAR, HAR, UAL, FAL, HAL, THR, SHR, FTR, THL, SHL, FTL = range(17)
PARENT = [-1, 0, 1, 2, 3, 2, 5, 6, 2, 8, 9, 0, 11, 12, 0, 14, 15]
REST = np.array([(0, .97, 0), (0, 1.08, 0), (0, 1.26, 0), (-.012, 1.50, 0), (-.005, 1.585, 0), (-.01, 1.435, .178), (-.01, 1.155, .205), (0, .905, .215), (-.01, 1.435, -.178), (-.01, 1.155, -.205), (0, .905, -.215),
                 (0, .93, .092), (.005, .505, .098), (-.012, .085, .1), (0, .93, -.092), (.005, .505, -.098), (-.012, .085, -.1)])
# the pose it is sculpted in; Rig.BIND in the game must say the same
ARM_OUT, LEG_OUT = np.radians(50), np.radians(7)
def rx(a): c, s = np.cos(a), np.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
ROT = [np.eye(3)] * 17; POS = [None] * 17
for b in range(17):
    p = PARENT[b]
    if p < 0: POS[b] = REST[b]; continue
    POS[b] = POS[p] + ROT[p] @ (REST[b] - REST[p])
    ROT[b] = ROT[p] @ (rx(-ARM_OUT) if b == UAR else rx(ARM_OUT) if b == UAL else rx(-LEG_OUT) if b == THR else rx(LEG_OUT) if b == THL else np.eye(3))
def to_rest(p, b): return (p - POS[b]) @ ROT[b] + REST[b]

# ---------------------------------------------------------------- solids
def ln(v): return np.sqrt((v * v).sum(-1))
def cap(p, a, b, ra, rb, sq=(1, 1, 1)):
    q = np.asarray(sq, float); p = p / q; a = np.asarray(a, float) / q; b = np.asarray(b, float) / q
    d = b - a; t = np.clip(((p - a) @ d) / (d @ d), 0, 1); return (ln(p - a - t[..., None] * d) - (ra + (rb - ra) * t)) * q.min()
def ell(p, c, r, tilt=0):
    q = p - np.asarray(c, float)
    if tilt: cs, sn = np.cos(tilt), np.sin(tilt); q = np.stack([q[..., 0] * cs + q[..., 1] * sn, -q[..., 0] * sn + q[..., 1] * cs, q[..., 2]], -1)
    r = np.asarray(r, float); k0 = ln(q / r); k1 = ln(q / (r * r)); return k0 * (k0 - 1) / np.maximum(k1, 1e-9)
def su(a, b, k): h = np.clip(.5 + .5 * (b - a) / k, 0, 1); return b + (a - b) * h - k * h * (1 - h)
def sm(a, b, k): return -su(-a, -b, k)          # smooth intersection
def cut(a, b, k): return -su(-a, b, k)           # a without b
def smooth(x, a, b): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
_r = np.random.default_rng(5); _L = _r.random((32, 32, 32)).astype(np.float32)
def noise(p):
    i = np.floor(p).astype(int); f = p - i; f = f * f * (3 - 2 * f); o = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1): o = o + _L[(i[..., 0] + a) & 31, (i[..., 1] + b) & 31, (i[..., 2] + c) & 31] * (f[..., 0] if a else 1 - f[..., 0]) * (f[..., 1] if b else 1 - f[..., 1]) * (f[..., 2] if c else 1 - f[..., 2])
    return o - .5
def both(p): q = p.copy(); q[..., 2] = np.abs(q[..., 2]); return q     # the body is the same on both sides

def leg(q):                                   # q: rest coordinates of the right leg
    d = cap(q, (.012, .90, .094), (.018, .56, .098), .082, .056)
    d = su(d, ell(q, (.036, .74, .104), (.056, .17, .060)), .03)            # quadriceps
    d = su(d, ell(q, (.034, .600, .074), (.030, .058, .026)), .018)         # the drop above the knee, inside
    d = su(d, ell(q, (.030, .625, .124), (.028, .070, .024)), .02)          # and outside
    d = su(d, ell(q, (-.040, .72, .096), (.050, .16, .058)), .03)           # hamstrings
    d = su(d, ell(q, (.044, .508, .098), (.025, .034, .026)), .016)         # kneecap
    d = su(d, cap(q, (.006, .505, .098), (-.010, .10, .100), .047, .030), .025)
    d = su(d, ell(q, (.022, .44, .098), (.018, .035, .018)), .015)
    d = su(d, ell(q, (-.040, .375, .078), (.036, .100, .036)), .022)        # calf, two heads
    d = su(d, ell(q, (-.036, .385, .122), (.034, .090, .032)), .022)
    d = su(d, cap(q, (.026, .44, .094), (.016, .15, .098), .021, .015), .02)  # shin
    d = su(d, cap(q, (-.036, .24, .1), (-.050, .09, .1), .017, .011), .02)    # achilles
    for z in (.067, .133): d = su(d, ell(q, (-.010, .100, z), (.015, .018, .010)), .012)
    return d
def arm(q):
    d = cap(q, (-.010, 1.42, .178), (-.010, 1.17, .204), .046, .037)
    d = su(d, ell(q, (-.006, 1.395, .200), (.054, .080, .038)), .03)        # shoulder cap
    d = su(d, ell(q, (.018, 1.270, .194), (.030, .080, .032)), .022)        # biceps
    d = su(d, ell(q, (-.036, 1.290, .200), (.028, .100, .034)), .022)       # triceps
    d = su(d, cap(q, (-.010, 1.155, .205), (.0, .92, .214), .036, .0235, (1, 1, 1)), .02)
    d = su(d, ell(q, (.010, 1.085, .222), (.031, .085, .028)), .02)         # forearm
    d = su(d, ell(q, (-.020, 1.080, .196), (.026, .080, .026)), .02)
    d = su(d, ell(q, (-.044, 1.155, .205), (.014, .020, .015)), .014)       # elbow
    d = su(d, cap(q, (0, .945, .214), (0, .895, .215), .027, .026, (1, 1, .74)), .015)
    return d
def hand(q):
    # loosely closed, fingers forward of the thigh, thumb ahead
    d = cap(q, (.0, .905, .215), (.004, .850, .213), .030, .034, (1, 1, .52))
    for i, x in enumerate((.030, .011, -.009, -.027)):
        l = (.96, 1.05, 1.0, .82)[i]; a = np.array((x, .838, .213)); b = a + np.array((.004, -.036 * l, -.006)); c = b + np.array((.003, -.024 * l, -.017)); e = c + np.array((-.002, -.010 * l, -.018))
        r = .0098 if i < 3 else .0086; f = np.minimum(np.minimum(cap(q, a, b, r * 1.04, r), cap(q, b, c, r, r * .93)), cap(q, c, e, r * .93, r * .82)); d = su(d, f, .006)
    f = np.minimum(cap(q, (.020, .885, .208), (.048, .848, .196), .0135, .0115), cap(q, (.048, .848, .196), (.054, .815, .186), .0115, .0095)); return su(d, f, .010)
def torso(q):
    d = cap(q, (.0, 1.00, .045), (.0, 1.30, .060), .098, .108, (1, 1, 1.05))
    d = su(d, ell(q, (.045, 1.355, .070), (.066, .070, .082)), .04)          # chest
    d = su(d, ell(q, (-.050, 1.300, .090), (.060, .130, .080)), .05)         # back
    d = su(d, cap(q, (-.02, 1.45, .05), (-.012, 1.425, .160), .052, .048), .04)
    d = su(d, ell(q, (-.045, .930, .070), (.082, .090, .080)), .04)          # seat
    d = su(d, ell(q, (.0, .96, .06), (.105, .09, .115)), .04); return d
def shoe(q):
    z = q[..., 2] - .1; x = q[..., 0]; y = q[..., 1]; p = q.copy()
    p[..., 2] = .1 + z - .010 * smooth(x, .02, .17) * -1                     # the last bends inwards
    d = cap(p, (-.058, .046, .1), (.03, .044, .1), .036, .038, (1, 1, .96)); d = su(d, cap(p, (.03, .040, .1), (.122, .030, .102), .040, .031, (1, .92, 1.20)), .02)
    d = su(d, ell(p, (.148, .028, .104), (.042, .024, .038)), .02)            # toe box
    d = su(d, cap(p, (-.012, .075, .1), (-.016, .112, .1), .044, .041, (1, 1, .92)), .018)     # collar round the ankle
    d = su(d, cap(p, (.015, .082, .1), (.085, .056, .1), .027, .024, (1, 1, 1.1)), .02)        # tongue and laces
    for i in range(4): x0 = .022 + i * .017; d = su(d, cap(p, (x0, .106 - i * .0085, .084), (x0, .106 - i * .0085, .116), .0042, .0042), .003)
    d = sm(d, y - (.098 - .20 * np.maximum(0, x - .01)), .008); d = sm(d, .013 - y, .004)
    sole = np.maximum(ell(p, (.045, .014, .102), (.140, .030, .046)), np.abs(y - .014) - .006); d = su(d, sole, .003)
    for x0, z0 in ((-.062, .082), (-.062, .118), (-.035, .080), (-.035, .120), (.075, .072), (.075, .134), (.112, .076), (.112, .130), (.145, .092), (.145, .118)): d = np.minimum(d, cap(p, (x0, .012, z0), (x0, .003, z0), .0062, .0042))
    return d

def head(q):                                   # mirrored
    z = q[..., 2]
    d = ell(q, (-.014, 1.712, 0), (.098, .090, .0765))
    d = su(d, ell(q, (.022, 1.664, 0), (.068, .086, .062)), .035)
    d = su(d, cap(q, (-.012, 1.632, .049), (.058, 1.590, .020), .0155, .0150), .030)     # jaw
    d = su(d, ell(q, (.072, 1.587, 0), (.017, .014, .021)), .020)                        # chin
    d = su(d, ell(q, (.054, 1.662, .044), (.024, .018, .018)), .018)                     # cheekbone
    d = su(d, cap(q, (.081, 1.7065, .008), (.064, 1.7050, .046), .0095, .0085), .014)    # brow
    d = cut(d, ell(q, (.0935, 1.6880, .0315), (.0150, .0118, .0175)), .010)              # socket
    ball = ln(q - np.array((.0700, 1.6870, .0315))) - .01450
    d = su(d, ball, .003)
    lid = cap(q, (.0838, 1.6935, .0225), (.0795, 1.6935, .0415), .0030, .0030); d = su(d, lid, .004)
    lid = cap(q, (.0822, 1.6802, .0235), (.0790, 1.6806, .0405), .0022, .0022); d = su(d, lid, .005)
    d = su(d, cap(q, (.0855, 1.6960, 0), (.1055, 1.6590, 0), .0068, .0088), .013)        # nose
    d = su(d, ln(q - np.array((.1085, 1.6540, 0))) - .0108, .007)
    d = su(d, ell(q, (.0960, 1.6505, .0125), (.0110, .0078, .0068)), .006)
    d = cut(d, ell(q, (.1040, 1.6440, .0068), (.0058, .0040, .0034)), .003)
    d = su(d, ell(q, (.082, 1.6270, 0), (.0145, .016, .028)), .014)                      # muzzle
    d = su(d, cap(q, (.0955, 1.6278, .003), (.0830, 1.6245, .0215), .0046, .0026), .004)
    d = su(d, cap(q, (.0945, 1.6172, 0), (.0835, 1.6215, .0195), .0056, .0028), .004)
    d = cut(d, cap(q, (.1015, 1.6226, 0), (.0870, 1.6228, .0225), .0020, .0014), .0025)
    d = cut(d, ell(q, (.093, 1.6040, 0), (.008, .0045, .015)), .008)                     # under the lip
    e = np.maximum(ell(q, (-.010, 1.6790, .0790), (.0190, .0315, .0110), .22), -ell(q, (-.004, 1.6800, .0885), (.0110, .0215, .0085), .22)); d = su(d, e, .005)
    return d
def neck(q):
    d = cap(q, (-.024, 1.44, 0), (-.012, 1.62, 0), .060, .051); d = su(d, cap(q, (.030, 1.468, .014), (-.024, 1.630, .056), .011, .013), .014)
    d = su(d, ell(q, (.036, 1.545, 0), (.013, .016, .011)), .014); return d

FALL = np.array((0, 0, 0))
def folds(p, k, s): # soft creases: ridged noise pulled along
    a = 1 - 2 * np.abs(noise(p * s)); b = 1 - 2 * np.abs(noise(p * s * 1.9 + 7)); return k * (a * a * .7 + b * b * .3 - .45)
def shirt(p):
    q = both(p); a = to_rest(q, UAR); x, y, z = p[..., 0], p[..., 1], p[..., 2]
    d = cap(q, (.002, 1.02, .030), (.002, 1.30, .045), .120, .124, (1, 1, 1.18))
    d = su(d, ell(q, (.030, 1.345, .030), (.092, .110, .138)), .06); d = su(d, ell(q, (-.046, 1.320, .060), (.078, .135, .115)), .06)
    d = su(d, cap(q, (-.020, 1.446, .030), (-.012, 1.430, .165), .066, .060), .045)
    d = su(d, cap(q, (-.004, .84, .046), (.0, 1.02, .038), .129, .122, (1, 1, 1.12)), .05)                  # hangs over the shorts
    d = su(d, ell(q, (-.040, .895, .060), (.100, .090, .098)), .05)
    sl = cap(a, (-.010, 1.425, .180), (-.010, 1.215, .204), .062, .074, (1, 1, .97)); sl = sm(sl, 1.205 - a[..., 1], .008)
    d = su(d, sl, .04)
    ang = np.arctan2(z, x)
    # hanging folds low down, creases that run from the armpits to the waist, rings on the sleeves
    d = d - smooth(y, 1.28, 1.05) * folds(np.stack([ang * .62 + y * .9, y * .42, ang * 0 + 3], -1), .011, 3.1)
    d = d - smooth(y, .98, 1.10) * smooth(y, 1.40, 1.22) * folds(np.stack([x * .5, y * 1.0 + np.abs(z) * 1.25, x * .8 + np.sign(z) * 3], -1), .011, 8)
    d = d - smooth(np.abs(z), .20, .27) * folds(np.stack([a[..., 0] * .5, a[..., 1] * 1.3 + a[..., 0] * .5, np.sign(z) * 2 + a[..., 2] * .5], -1), .008, 12)
    d = sm(d, .866 + .006 * np.cos(ang * 2) - y, .010)
    nk = cap(q, (-.020, 1.44, 0), (-.013, 1.62, 0), .0690, .0640)
    return su(d, sm(nk - .001, y - (1.519 - .55 * np.maximum(0, x + .005)), .006), .010)                     # collar, lower in front
def collar(p): q = both(p); return cap(q, (-.020, 1.44, 0), (-.013, 1.62, 0), .0690, .0640)
def shorts(p):
    q = both(p); a = to_rest(q, THR)
    d = cap(q, (-.004, .97, .040), (-.006, .90, .052), .112, .116, (1, 1, 1.07))
    d = su(d, ell(q, (-.036, .905, .050), (.088, .100, .098)), .05)
    l = cap(a, (.004, .87, .092), (.008, .575, .114), .099, .110, (1, 1, .97)); l = sm(l, .592 + .006 * np.sin(np.arctan2(a[..., 2] - .1, a[..., 0]) * 2 + 1) - a[..., 1], .010)
    d = su(d, l, .03); y = a[..., 1]; ang = np.arctan2(a[..., 2] - .105, a[..., 0]); s = np.sign(p[..., 2])
    d = d - smooth(y, .88, .70) * folds(np.stack([np.cos(ang) * .55, y * .45, np.sin(ang) * .55 + s * 3], -1), .014, 3.0)
    d = d - smooth(y, .72, .84) * folds(np.stack([p[..., 0] * .6, y * 1.2 + np.abs(p[..., 2]) * -1.5, s * 2 + p[..., 0]], -1), .007, 10)
    return np.maximum(d, p[..., 1] - 1.0)
def sock(p):
    q = both(p); a = to_rest(q, THR); y = a[..., 1]; d = leg(a) - .0045
    d = su(d, cap(a, (.030, .40, .096), (.020, .18, .099), .024, .019, (1, 1, 1.35)) - .004, .012)      # shin pad under it
    d = d - smooth(np.abs(y - .455), .017, .013) * .004                                                 # turned over at the top
    d = d - smooth(y, .20, .12) * folds(np.stack([a[..., 0] * .4, y * 1.5, a[..., 2] * .4], -1), .004, 28)
    return np.maximum(np.maximum(d, y - .468), .07 - y)

# ---- hair: a layer standing off the scalp, thinning out to the hairline
def hairline(ang, side=0):                      # height of the hairline by angle from the front
    a = np.abs(ang); return 1.7430 - .004 * np.cos(a * 6) * (a < .55) - .058 * smooth(a, .72, 1.02) + .020 * smooth(a, 1.20, 1.38) * (1 - smooth(a, 1.62, 1.80)) - .075 * smooth(a, 1.66, 2.15)
def hair(kind):
    def f(p):
        q = both(p); h = head(q); x, y, z = p[..., 0], p[..., 1], p[..., 2]; ang = np.arctan2(z, x + .012); up = smooth(y, 1.715, 1.775)
        e = smooth(y - hairline(ang), -.002, .020)
        st = noise(np.stack([ang * 9, y * 14 + x * 10, x * 9], -1)); cl = noise(p * 95); cl2 = noise(p * 48)
        if kind == 0: t = .006 + .008 * up + .0035 * st                                                      # cropped
        elif kind == 1: t = .005 + up * (.016 + .020 * smooth(x, -.03, .075)) + .007 * noise(np.stack([z * 70 + x * 22, y * 8, x * 12], -1)) * (.4 + up) # swept up in front
        elif kind == 2: t = .005 + .024 * up + .012 * cl2 * (.25 + up) + .007 * cl * (.3 + up)                # curls on top, sides faded
        elif kind == 3: t = .040 + .012 * up + .009 * cl2 + .006 * cl                                         # afro
        elif kind == 4: t = .009 + .005 * up + .0045 * noise(np.stack([z * 85, y * 10, x * 5], -1))           # tied back
        else: t = .011 + .008 * up + .012 * np.abs(np.sin(ang * 13)) * smooth(y, 1.60, 1.70)                  # braids
        d = h - (t + .003) * e + .003
        if kind == 4: d = su(d, ell(p, (-.108, 1.770, 0), (.034, .032, .032)) - .006 * noise(np.stack([z * 90, y * 60, x * 60], -1)), .010)
        if kind == 5:
            for i in range(9):
                a = np.pi + (i - 4) * .30; c = np.array((-.012 + .088 * np.cos(a), 1.69, .078 * np.sin(a))); d = su(d, cap(p, c, c + np.array((np.cos(a) * .020, -.115 + .01 * abs(i - 4), np.sin(a) * .022)), .0125, .0085) - .003 * np.sin(p[..., 1] * 420), .006)
        return np.maximum(d, -(h + .004))
    return f

# ---------------------------------------------------------------- skin on the solids
def mesh(f, lo, hi, cell, target, chunks=1):
    ax = [np.arange(lo[i] - 2 * cell, hi[i] + 2 * cell, cell) for i in range(3)]
    g = np.stack(np.meshgrid(*ax, indexing='ij'), -1); v = np.concatenate([f(s) for s in np.array_split(g, 8)]).astype(np.float32)
    V, F, _, _ = marching_cubes(v, 0, spacing=(cell,) * 3); V = V + np.array([a[0] for a in ax])
    F = F[:, ::-1] if vol(V, F) < 0 else F
    if target < len(F): V, F = fs.simplify(V.astype(np.float32), F.astype(np.int32), target_count=int(target), agg=3)
    return np.asarray(V, float), np.asarray(F, int)
def vol(V, F): a, b, c = V[F[:, 0]], V[F[:, 1]], V[F[:, 2]]; return (a * np.cross(b, c)).sum()
def grad(f, V, e=.0015):
    g = np.stack([f(V + np.eye(3)[i] * e) - f(V - np.eye(3)[i] * e) for i in range(3)], -1); return g / np.maximum(ln(g), 1e-9)[:, None]

def solid_all(p):                                # everything, for the soft shadows
    q = both(p); a, l = to_rest(q, UAR), to_rest(q, THR); d = np.minimum(shirt(p), shorts(p)); d = np.minimum(d, leg(l)); d = np.minimum(d, np.minimum(arm(a), hand(a))); d = np.minimum(d, np.minimum(head(q), neck(q))); return np.minimum(d, shoe(l))
def occlusion(V, N, scale=1):
    o = 0; w = 0
    for i, h in enumerate((.006, .014, .030, .055, .095)):
        h *= scale; k = .75 ** i; o = o + k * np.clip(solid_all(V + N * h) / h, 0, 1); w += k
    return np.clip(.40 + .66 * o / w, 0, 1)

def bones(V, part):
    W = np.zeros((len(V), 17)); q = both(V); r = V[:, 2] > 0; y = V[:, 1]
    if part in ('ARM', 'HAND') or part == 'KIT':
        a = to_rest(q, UAR)
    if part.startswith('HAIR'): W[:, HEAD] = 1; return W
    if part in ('ARM', 'HAND'):
        s = smooth(a[:, 1], 1.205, 1.105); h = smooth(a[:, 1], .930, .885); w = np.stack([1 - s, s * (1 - h), s * h], -1); W[r, UAR:UAR + 3] = w[r]; W[~r, UAL:UAL + 3] = w[~r]; return W
    if part == 'SOCK' or part == 'LEG' or part == 'BOOT':
        a = to_rest(q, THR); s = smooth(a[:, 1], .570, .450); f = smooth(a[:, 1], .125, .065) if part != 'BOOT' else 1 - .55 * smooth(a[:, 1], .085, .125); w = np.stack([1 - s, s * (1 - f), s * f], -1); W[r, THR:THR + 3] = w[r]; W[~r, THL:THL + 3] = w[~r]; return W
    if part == 'SHORTS':
        s = smooth(to_rest(q, THR)[:, 1], .965, .800); side = smooth(V[:, 2], -.035, .035); W[:, HIPS] = 1 - s; W[:, THR] = s * side; W[:, THL] = s * (1 - side); return W
    s1, s2, s3, s4 = smooth(y, 1.00, 1.16), smooth(y, 1.18, 1.34), smooth(y, 1.470, 1.535), smooth(y, 1.545, 1.610)
    W[:, HIPS] = 1 - s1; W[:, SPINE] = s1 * (1 - s2); W[:, CHEST] = s1 * s2 * (1 - s3); W[:, NECK] = s1 * s2 * s3 * (1 - s4); W[:, HEAD] = s1 * s2 * s3 * s4
    if part == 'SHIRT':
        arm_ = smooth(q[:, 2] + .25 * np.maximum(0, y - 1.40), .140, .245); W *= (1 - arm_)[:, None]; W[r, UAR] += arm_[r]; W[~r, UAL] += arm_[~r]
        low = smooth(y, 1.00, .88) * .30; side = smooth(V[:, 2], -.05, .05); W *= (1 - low)[:, None]; W[:, THR] += low * side; W[:, THL] += low * (1 - side)
    return W

U = lambda x, z: (.5 + np.arctan2(z, x) / (2 * np.pi))      # .5 is the front, the right-hand side above it
def flat(z, back, w): return np.where(back, .5 + (np.clip(z, -w, w) + w) / w * .25, (w - np.clip(z, -w, w)) / w * .25) * .996 + .002
def charts(V, F, part):
    """for each corner of each triangle: u, v; and how far u runs before it starts again (0: it does not)"""
    P = V[F]; C = P.mean(1); q = both(P); n = np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0]); back = np.repeat((n[:, 0] < 0)[:, None], 3, 1); y = P[..., 1]; z = P[..., 2]
    if part == 'SHIRT':
        a = to_rest(q, UAR); ca = to_rest(both(C), UAR); on = np.repeat(((ca[:, 1] < 1.40) & (np.abs(C[:, 2]) > .205))[:, None], 3, 1)
        u = np.where(on, U(a[..., 0] + .01, a[..., 2] - .195), flat(z, back, .32)); v = np.where(on, np.interp(-a[..., 1], (-1.42, -1.203), (.502, .618)), np.interp(-y, (-1.53, -.85), (.002, .498)))
        return u, v, np.where(on, 1., 0)
    a = to_rest(q, THR)
    if part == 'SHORTS': return flat(a[..., 2] * np.sign(C[:, 2])[:, None], back, .28), np.interp(-a[..., 1], (-1.0, -.575), (.627, .828)), 0 * y
    if part == 'SOCK': return U(a[..., 0] + .01, a[..., 2] - .1), np.interp(-a[..., 1], (-.470, -.07), (.837, .982)), 0 * y + 1
    if part == 'LEG': return U(a[..., 0] + .005, a[..., 2] - .098), np.interp(-a[..., 1], (-.72, -.42), (.765, .872)), 0 * y + 1
    if part == 'BOOT': return np.clip((a[..., 0] + .10) / .30, .003, .997), np.clip(a[..., 1] / .16, .003, .997), 0 * y
    if part in ('ARM', 'HAND'): a = to_rest(q, UAR); return U(a[..., 0] + .006, a[..., 2] - np.interp(-a[..., 1], (-1.435, -1.155, -.905), (.178, .205, .213))), np.interp(-a[..., 1], (-1.40, -.76), (.885, .996)), 0 * y + 1
    if part == 'HEADNECK': return U(P[..., 0], z), np.interp(-y, (-1.81, -1.44), (.0, .75)), 0 * y + 1
    return U(P[..., 0] + .012, z) * 2, np.interp(-y, (-1.84, -1.50), (0, 1)), 0 * y + 2

def build(level):
    k = (1, .30, .105, .03)[level]; c = (1, 2.0, 3.0, 4.6)[level]
    items = [  # part to draw with, name, solid, box, cell, triangles, hidden inside
        ('KIT', 'SHIRT', shirt, ((-.24, .84, -.46), (.24, 1.56, .46)), .0065, 4200, None),
        ('KIT', 'SHORTS', shorts, ((-.24, .55, -.32), (.24, 1.02, .32)), .0065, 2300, lambda p: shirt(p) + .006),
        ('KIT', 'SOCK', sock, ((-.13, .05, -.32), (.13, .50, .32)), .0050, 1100, lambda p: shoe(to_rest(both(p), THR)) + .004),
        ('SKIN', 'LEG', lambda p: np.maximum(leg(to_rest(both(p), THR)), np.abs(to_rest(both(p), THR)[..., 1] - .55) - .13), ((-.15, .40, -.30), (.15, .72, .30)), .0060, 1000, lambda p: np.minimum(sock(p) + .003, shorts(p) + .02)),
        ('BOOT', 'BOOT', lambda p: shoe(to_rest(both(p), THR)), ((-.14, -.03, -.32), (.24, .18, .32)), .0040, 1700, None),
        ('ARM', 'ARM', lambda p: (lambda a: np.maximum(arm(a), np.maximum(.908 - a[..., 1], a[..., 1] - 1.36)))(to_rest(both(p), UAR)), ((-.10, .95, -.72), (.10, 1.44, .72)), .0060, 1100, lambda p: shirt(p) + .02),
        ('HAND', 'HAND', lambda p: (lambda a: np.maximum(su(hand(a), arm(a), .008), a[..., 1] - .915))(to_rest(both(p), UAR)), ((-.08, .90, -.80), (.10, 1.22, .80)), .0030, 1700, None),
        ('SKIN', 'HEADNECK', lambda p: (lambda q: su(head(q), neck(q), .022))(both(p)), ((-.16, 1.42, -.17), (.16, 1.84, .17)), .0028, 5200, lambda p: shirt(p) + .004),
    ]
    for i, n in enumerate((900, 1300, 1700, 1500, 1300, 1900)): items.append((f'HAIR{i}', f'HAIR{i}', hair(i), ((-.20, 1.50, -.17), (.17, 1.90, .17)), .0036, n, None))
    vs, ts = [], {p: [] for p in PARTS}; n0 = 0
    def add(part, V, N, u, v, W, ao, F):
        nonlocal n0
        o = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, o, 1); w = w / w.sum(1, keepdims=True)
        vs.append((V, N, u, v, o, w, ao)); ts[part].append(F + n0); n0 += len(V)
    for part, name, f, (lo, hi), cell, tris, hide in items:
        t = tris * (k if name != 'HEADNECK' else (1, .22, .06, .02)[level]); t = max(t, (60 if level < 3 else 14) if name not in ('HAND', 'BOOT') else (90 if level < 3 else 24))
        # the features of a face are worth more corners than the back of a neck: that part is thinned by itself
        V, F = mesh(f, lo, hi, cell * c, t)
        if hide is not None:
            h = hide(V) < 0; F = F[~h[F].all(1)]; keep = np.unique(F); m = np.full(len(V), -1); m[keep] = np.arange(len(keep)); V = V[keep]; F = m[F]
        if name == 'SHORTS': # what always hangs under the shirt is left out
            F = F[V[F][..., 1].min(1) < .925]; keep = np.unique(F); m = np.full(len(V), -1); m[keep] = np.arange(len(keep)); V = V[keep]; F = m[F]
        N = grad(f, V, .0015 if level == 0 else .005)
        W = bones(V, name); ao = occlusion(V + N * .001, N)
        if name.startswith('HAIR'): ao = ao * .5 + .5 * smooth(V[:, 1], 1.60, 1.76)
        if name == 'SHIRT': # inside of the sleeves and the hem is dark
            a = to_rest(both(V), UAR); ao = np.where((a[:, 1] < 1.212) & (np.abs(V[:, 2]) > .2) & ((N * (ROT[UAR] @ np.array((0, 1, 0)) * np.stack([1 + 0 * V[:, 0], 1 + 0 * V[:, 0], np.sign(V[:, 2])], -1))).sum(1) < -.8) | (V[:, 1] < .885) & (N[:, 1] < -.7), .16, ao)
        if name == 'SHORTS': a = to_rest(both(V), THR); ao = np.where((a[:, 1] < .610) & (N[:, 1] < -.8), .20, ao)
        u, v, span = charts(V, F, name); wrap = (span > 0) & (u.max(1, keepdims=True) - u < 9) & ((u.max(1) - u.min(1))[:, None] > span / 2) & (u < span / 2); u = np.where(wrap, u + span, u)
        key = np.stack([F.ravel(), np.round(u.ravel() * 4000).astype(int), np.round(v.ravel() * 4000).astype(int)], 1); uq, first, inv = np.unique(key, axis=0, return_index=True, return_inverse=True)
        src = uq[:, 0]; V, N, W, ao = V[src], N[src], W[src], ao[src]; u, v = u.ravel()[first], v.ravel()[first]; F = inv.reshape(-1, 3)
        add(part, V, N, u, v, W, ao, F)
    # the number: a sheet laid on the back of the shirt
    nx, ny = ((10, 9), (5, 4), (3, 2), (2, 1))[level]; g = np.array([(-.30, 1.390 - .235 * j / ny, (i / nx - .5) * .225) for j in range(ny + 1) for i in range(nx + 1)]); p = g.copy()
    for _ in range(60): p[:, 0] += np.maximum(shirt(p) - .0035, -.01) * .8
    N = grad(shirt, p, .004); F = np.array([t for j in range(ny) for i in range(nx) for t in ((j * (nx + 1) + i, (j + 1) * (nx + 1) + i, (j + 1) * (nx + 1) + i + 1), (j * (nx + 1) + i, (j + 1) * (nx + 1) + i + 1, j * (nx + 1) + i + 1))])
    add('NUMBER', p, N, np.array([i / nx for j in range(ny + 1) for i in range(nx + 1)]), np.array([j / ny for j in range(ny + 1) for i in range(nx + 1)]), bones(p, 'SHIRT'), occlusion(p, N), F)
    V, N, u, v, o, w, ao = [np.concatenate([x[i] for x in vs]) for i in range(7)]
    with open(os.path.join(OUT, f'player_{level}.bin'), 'wb') as h:
        h.write(struct.pack('>ii', len(V), len(PARTS)))
        for a in (V, N): h.write(np.round(a * (16000 if a is V else 32000)).astype('>i2').tobytes())
        h.write(np.round(np.stack([u, v], 1) * 15000).astype('>i2').tobytes()); h.write(o.astype('u1').tobytes()); h.write(np.round(w * 255).astype('u1').tobytes()); h.write(np.round(ao * 255).astype('u1').tobytes())
        for p_ in PARTS: F = np.concatenate(ts[p_]); h.write(struct.pack('>i', len(F))); h.write(F.astype('>u2').tobytes())
    return level, len(V), {p_: sum(len(x) for x in ts[p_]) for p_ in PARTS}
if __name__ == '__main__':
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(4) as ex:
        for r in ex.map(build, [int(a) for a in sys.argv[1:]] or (0, 1, 2, 3)): print(*r, sum(r[2].values()))
