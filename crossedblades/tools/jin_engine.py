"""Jin Mu-Won's clips. Poses are keyed like everywhere else (tools/anim_engine.py); what is new is what happens between them:
the feet stay on the ground by themselves, the left hand finds the hilt or the scabbard, the blade can be told where to point,
and cloth, sash and hair are swung by a spring instead of a sine."""
import json, math, os
import numpy as np
import anim_engine as E

BONE = dict(E.BONE); CH = E.CH
PIV = dict(hips=(0, 15, 0), body=(0, 17, 0), ra=(3.56, 25.1, 0), rf=(3.67, 20.8, 0), la=(-3.56, 25.1, 0), lf=(-3.67, 20.8, 0),
           rl=(1.54, 15, 0), rs=(1.54, 8.2, 0), rfoot=(1.54, 1.7, 0), ll=(-1.54, 15, 0), ls=(-1.54, 8.2, 0), lfoot=(-1.54, 1.7, 0))
PIV = {k: np.array(p, float) for k, p in PIV.items()}
HAND = {'r': np.array((3.67, 16., 0)), 'l': np.array((-3.67, 16., 0))}


def rot(r):
    x, y, z = (math.radians(-r[0]), math.radians(r[1]), math.radians(-r[2]))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array(((cz*cy, cz*sy*sx-sz*cx, cz*sy*cx+sz*sx), (sz*cy, sz*sy*sx+cz*cx, sz*sy*cx-cz*sx), (-sy, cy*sx, cy*cx)))


def euler(M):
    y = math.asin(max(-1, min(1, -M[2][0])))
    return (-math.degrees(math.atan2(M[2][1], M[2][2])), math.degrees(y), -math.degrees(math.atan2(M[1][0], M[0][0])))


def near(a, b):
    """the turn that is closest to the last one: euler angles have two names for everything"""
    best = None
    for c in (a, (a[0] + 180, 180 - a[1], a[2] + 180)):
        c = tuple(x + 360 * round((y - x) / 360) for x, y in zip(c, b))
        d = sum((x - y) ** 2 for x, y in zip(c, b))
        if best is None or d < best[0]: best = (d, c)
    return best[1]


def torso(p):
    """without the root: where the chest is"""
    H = rot(p['hipR']); hp = PIV['hips'] + np.array(p['hipP'], float)
    B = H @ rot(p['body']); bp = hp + H @ (PIV['body'] - PIV['hips'])
    return H, hp, B, bp


def arm(B, bp, up, fore, side):
    a, f = ('ra', 'rf') if side == 'r' else ('la', 'lf')
    A = B @ rot(up); ap = bp + B @ (PIV[a] - PIV['body'])
    F = A @ rot(fore); fp = ap + A @ (PIV[f] - PIV[a])
    return F, fp + F @ (HAND[side] - PIV[f])


def reach(B, bp, target, side, up, fore):
    """bring a hand to a place, staying as close as possible to the pose it had"""
    q = np.array([*up, fore[0]], float); q0 = q.copy()
    def err(q): return np.concatenate((arm(B, bp, q[:3], (q[3], 0, 0), side)[1] - target, (q - q0) * .006))
    for _ in range(9):
        e = err(q); J = np.array([(err(q + d) - e) / .5 for d in np.eye(4) * .5]).T
        s = np.linalg.lstsq(np.vstack((J, np.eye(4) * .02)), -np.concatenate((e, np.zeros(4))), rcond=None)[0]
        q = q + np.clip(s, -26, 26); q[3] = min(-3, max(-150, q[3]))
    return tuple(q[:3]), (q[3], 0, 0)


def look(d, up=(0, 1, 0)):
    """a frame whose -z runs along d"""
    z = -np.array(d, float); z /= np.linalg.norm(z); x = np.cross(up, z)
    if np.linalg.norm(x) < .05: x = np.cross((0, 0, 1), z)
    x /= np.linalg.norm(x); return np.array((x, np.cross(z, x), z)).T


def foot(p, H, hp, s):
    l, k, f = ('rl', 'rs', 'rfoot') if s == 'r' else ('ll', 'ls', 'lfoot')
    L = H @ rot(p[l]); lp = hp + H @ (PIV[l] - PIV['hips']); S = L @ rot(p[k]); sp = lp + L @ (PIV[k] - PIV[l]); fp = sp + S @ (PIV[f] - PIV[k])
    F = S @ rot(p[f]); return min((fp + F @ (np.array((PIV[f][0], 0, z)) - PIV[f]))[1] for z in (-2.6, 1.3))


ANIMS = {}
# a cape is a scarf with a cloak hanging from it: two joints that must not fold it over his head
CAPE = dict(scarf=(.42, 24, 20), cloak=(.62, 34, 26))
HEAVY = [False]
# rest angle, how strongly motion drags it, stiffness, damping, how much the wind plays with it
CLOTH = dict(scarf=(9, 1.0, .10, .30, 5), cloak=(8, .8, .09, .30, 4), sash=(10, 1.0, .12, .30, 5), tail=(14, 1.25, .085, .26, 5), mane=(3, .35, .16, .4, 2), fringe=(0, .3, .22, .45, 2), crown=(0, .12, .3, .5, 1),
             skirtBack=(12, .8, .13, .34, 3), skirtRight=(5, .5, .14, .36, 2), skirtLeft=(5, .5, .14, .36, 2), sheath=(-9, .25, .3, .5, .6))


def clip(name, length, keys, air=False, loop=False, shake=0., flap=.8, wrap=None, two=False, hilt=0., wind=0.):
    """two: the left hand holds the hilt, for as long as channel 'grip' says (0..1). channel 'lift' takes him off the ground."""
    track = {c: [] for c in CH + ['lift', 'grip']}
    for t, k in keys:
        for c, x in k.items(): track[c].append((t, E.v(x)))
    rest = dict(E.REST, lift=(0, 0, 0), grip=(1. if two else 0, 0, 0))
    for c in track:
        if not track[c] and rest[c] is not None: track[c] = [(0, rest[c])]
        elif track[c] and track[c][0][0] > 0: track[c].insert(0, (0, rest[c] or (0, 0, 0)))
    N = int(length * 2)
    aims = [(t, x) for t, x in track['sw']]
    val = {c: [tuple(E.pchip([a for a, _ in track[c]], [b[i] for _, b in track[c]], j / 2) for i in range(3)) for j in range(N + 1)] for c in track if track[c]}
    frames = []
    la = None
    for j in range(N + 1):
        p = {c: list(val[c][j]) for c in val}
        if shake:
            w = math.sin(j * 2.9) * shake; p['body'][0] += w; p['ra'][0] += w * 1.3
        if p['hipP'][1] > 0: p['lift'][0] += p['hipP'][1]
        for f, l, k in (('rfoot', 'rl', 'rs'), ('lfoot', 'll', 'ls')):
            if f not in val:
                a = -(p['hipR'][0] + p[l][0] + p[k][0]) if not air else 30
                p[f] = [max(-52, min(48, a)), 0, 0]
        H, hp, B, bp = torso(p)
        if not air:
            low = min(foot(p, H, hp, 'r'), foot(p, H, hp, 'l')); p['hipP'][1] += p['lift'][0] - low
            H, hp, B, bp = torso(p)
        g = p['grip'][0]
        if g > .02:
            F, h = arm(B, bp, p['ra'], p['rf'], 'r'); d = F @ rot(p['sw']) @ np.array((0, 0, 1.)); at = h + d * 2.3
            up, fo = (la if la is not None else ((p['ra'][0], 38, 12), (-60, 0, 0)))
            up, fo = reach(B, bp, at, 'l', up, fo); la = (up, fo)
            p['la'] = [a + (b - a) * g for a, b in zip(p['la'], up)]; p['lf'] = [p['lf'][0] + (fo[0] - p['lf'][0]) * g, 0, 0]
        else: la = None
        frames.append(p)
    bones = {}
    tt = lambda j: ('%.3f' % (j / 40)).rstrip('0').rstrip('.') if j else '0.0'
    tt2 = lambda j: tt(j) if '.' in tt(j) else tt(j) + '.0'
    def pack(seq, eps):
        keep = [0]; i = 0
        while i < N:
            j = min(N, i + 1)
            while j < N and all(abs(seq[i][a] + (seq[j + 1][a] - seq[i][a]) * (m - i) / (j + 1 - i) - seq[m][a]) <= eps for m in range(i + 1, j + 1) for a in range(3)): j += 1
            keep.append(j); i = j
        return {tt2(j): [round(float(x), 2) for x in seq[j]] for j in sorted(set(keep))}
    for c, b in BONE.items():
        if c in ('root', 'os'): continue
        bones[b] = {'rotation': pack([f[c] for f in frames], .45)}
    bones['hips']['position'] = pack([f['hipP'] for f in frames], .04)
    R = [f['root'] for f in frames]
    if any(abs(x) > .1 for r in R for x in r):
        # a somersault turns round the belt, not round the soles
        c = np.array((0, 15., 0)); pos = [tuple(c - rot(r) @ c) if abs(r[0]) + abs(r[2]) > .1 else (0, 0, 0) for r in R]
        out = {}; w = int(wrap * 2) if wrap else None
        if w is None or w >= N: out = pack(R, .8)
        else:
            off = [360 * round(x / 360) for x in R[w]]
            a = pack(R[:w + 1] + [R[w]] * (N - w), .8); b2 = pack([R[w]] * w + R[w:], .8)
            out = {k: x for k, x in a.items() if float(k) < w / 40 - 1e-6}
            out['%.4f' % (w / 40)] = [round(x, 2) for x in R[w]]; out['%.4f' % (w / 40 + .001)] = [round(x - o, 2) for x, o in zip(R[w], off)]
            out.update({k: [round(x - o, 2) for x, o in zip(z, off)] for k, z in b2.items() if float(k) > w / 40 + .002})
        bones['root'] = {'rotation': out}
        if any(abs(x) > .02 for q in pos for x in q): bones['root']['position'] = pack(pos, .05)
    # cloth and hair: masses on springs, dragged by the turn of the chest, by its lean, and by the ground he covers
    for b, (base, drag, k, d, w) in CLOTH.items():
        x = vx = z = vz = 0.; seq = []; top, wide = 88, 62
        if HEAVY[0] and b in CAPE: m, top, wide = CAPE[b]; drag *= m; w *= .7
        for warm in range(2 if loop else 1):
            seq = []
            for j in range(N + 1):
                f, o = frames[j], frames[max(0, j - 1)]
                yaw = f['root'][1] + f['hipR'][1] + f['body'][1] - o['root'][1] - o['hipR'][1] - o['body'][1]
                nod = f['body'][0] + f['root'][0] - o['body'][0] - o['root'][0]
                step = -(f['hipP'][2] - o['hipP'][2]) * 5 - (f['hipP'][1] - o['hipP'][1]) * 3
                gust = wind + flap * 7
                vx += -k * x - d * vx + drag * (.30 * abs(yaw) ** .85 + .55 * nod + step * .5) + k * (gust + math.sin(j * .55 + len(b)) * w * .5)
                vz += -k * z - d * vz - drag * .62 * max(-40, min(40, yaw)) + k * math.sin(j * .41 + len(b) * 2) * w * .5
                x += vx; z += vz
                # soft stops: the last third of the way gets harder and harder
                if x > top: x = top; vx *= -.2
                if x < -12: x = -12; vx *= -.2
                if abs(z) > wide: z = math.copysign(wide, z); vz *= -.2
                lean = f['body'][0] * (.55 if b in ('scarf', 'tail', 'mane') else 0)
                if b == 'skirtBack': seq.append((max(-4, base + x * .8 + max(f['rl'][0], f['ll'][0], 0) * .7), z * .25, z * .5))
                elif b == 'skirtRight': seq.append((base + x * .3, 0, min(6, -8 - x * .3 + z * .4)))
                elif b == 'skirtLeft': seq.append((base + x * .3, 0, max(-6, 8 + x * .3 + z * .4)))
                elif b == 'sheath': seq.append((base + x * .5, z * .35 - 8, 0))
                else: seq.append((max(-10, base + x - lean), z * .55, z * .8))
        if loop:
            for j in range(9): q = j / 9; seq[N - 8 + j] = tuple(a + (b2 - a) * q for a, b2 in zip(seq[N - 8 + j], seq[0]))
        bones[b] = {'rotation': pack(seq, .8)}
    bones['skirtFront'] = {'rotation': pack([(min(4, min(f['rl'][0], f['ll'][0]) * .78 - 4 * flap), f['body'][1] * .06, 0) for f in frames], .8)}
    ANIMS[name] = {'loop': loop, 'animation_length': length / 20, 'bones': bones}


def pose(p, hand=None, aim=None, up=(0, 1, 0), left=None):
    """finish a key: put the right hand somewhere (right, up, forward), point the blade, put the left hand somewhere"""
    q = {k: tuple(E.v(x)) for k, x in E.REST.items() if x is not None}; q.update({k: tuple(E.v(x)) for k, x in p.items()})
    _, _, B, bp = torso(q)
    conv = lambda t: np.array((t[0], t[1], -t[2]), float)
    if hand: q['ra'], q['rf'] = reach(B, bp, conv(hand) + (0, q['hipP'][1], 0), 'r', q['ra'], q['rf'])
    if left: q['la'], q['lf'] = reach(B, bp, conv(left) + (0, q['hipP'][1], 0), 'l', q['la'], q['lf'])
    if aim:
        F, _ = arm(B, bp, q['ra'], q['rf'], 'r'); q['sw'] = near(euler(F.T @ look(conv(aim), up)), (70, 0, 0))
    out = dict(p); out.update(ra=q['ra'], rf=q['rf'], sw=q['sw'])
    if left: out.update(la=q['la'], lf=q['lf'])
    return out
