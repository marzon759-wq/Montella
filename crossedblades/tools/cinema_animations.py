"""Builds animations/cinema.animation.json: the body language of the cinematics, shared by every rig (they have the same bones).
Keys are in ticks. Angles: arm/leg x negative = forward and up; body x positive = lean forward; shin x positive = bent knee."""
import json, math, os

OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/denji/animations/cinema.animation.json')
CH = ['hipP', 'hipR', 'body', 'head', 'ra', 'rf', 'la', 'lf', 'rl', 'rs', 'll', 'ls', 'sw', 'root', 'rfoot', 'lfoot']
REST = dict(hipP=(0, 0, 0), hipR=(0, 0, 0), body=(4, 0, 0), head=(-2, 0, 0), ra=(8, 0, -10), rf=(-18, 0, 0), la=(8, 0, 10), lf=(-18, 0, 0),
            rl=(-3, 0, -5), rs=(8, 0, 0), ll=(-3, 0, 5), ls=(8, 0, 0), sw=(52, -20, -8), root=(0, 0, 0), rfoot=None, lfoot=None)
BONE = dict(hipR='hips', body='body', head='head', ra='rightArm', rf='rightForearm', la='leftArm', lf='leftForearm', rl='rightLeg', rs='rightShin',
            ll='leftLeg', ls='leftShin', sw='sword', root='root', rfoot='rightFoot', lfoot='leftFoot')


def v(x):
    return (x, 0, 0) if isinstance(x, (int, float)) else tuple(x)


def pchip(ts, ys, t):
    """monotone cubic: no drifting past a key unless a key says so"""
    n = len(ts)
    if n == 1 or t <= ts[0]: return ys[0]
    if t >= ts[-1]: return ys[-1]
    d = [(ys[i + 1] - ys[i]) / (ts[i + 1] - ts[i]) for i in range(n - 1)]
    m = [d[0]] + [0 if d[i - 1] * d[i] <= 0 else 2 * d[i - 1] * d[i] / (d[i - 1] + d[i]) for i in range(1, n - 1)] + [d[-1]]
    i = max(k for k in range(n - 1) if ts[k] <= t)
    h = ts[i + 1] - ts[i]; s = (t - ts[i]) / h
    return (2*s**3-3*s**2+1)*ys[i] + (s**3-2*s**2+s)*h*m[i] + (-2*s**3+3*s**2)*ys[i+1] + (s**3-s**2)*h*m[i+1]


ANIMS = {}


def clip(name, length, keys, air=False, loop=False, shake=0.0, flap=None):
    """keys: list of (tick, {channel: value}); a channel holds what it had until a key names it again"""
    track = {c: [] for c in CH}
    for t, k in keys:
        for c, x in k.items(): track[c].append((t, v(x)))
    for c in CH:
        if not track[c] and REST[c] is not None: track[c] = [(0, REST[c])]
        elif track[c] and track[c][0][0] > 0: track[c].insert(0, (0, REST[c] or (0, 0, 0)))
    N = int(length * 2)
    val = {c: [tuple(pchip([a for a, _ in track[c]], [b[i] for _, b in track[c]], j / 2) for i in range(3)) for j in range(N + 1)] for c in CH if track[c]}
    if shake:
        for j in range(N + 1):
            w = math.sin(j * 2.9) * shake
            val['body'][j] = (val['body'][j][0] + w, val['body'][j][1] + w * .6, val['body'][j][2])
            for c in ('ra', 'la'): val[c][j] = (val[c][j][0] + w * 1.3, val[c][j][1], val[c][j][2] + w)
    for foot, leg, shin in (('rfoot', 'rl', 'rs'), ('lfoot', 'll', 'ls')):
        if foot not in val:
            val[foot] = [((34 if air else -(val['hipR'][j][0] + val[leg][j][0] + val[shin][j][0])), 0, 0) for j in range(N + 1)]
            val[foot] = [(max(-55, min(50, a)), b, c) for a, b, c in val[foot]]
    bones = {}
    tt = lambda j: ('%.3f' % (j / 40)).rstrip('0').rstrip('.') or '0.0'
    def key(seq, eps=.6):
        """only the frames a straight line between its neighbours would miss"""
        keep = [0]; i = 0
        while i < N:
            j = min(N, i + 1)
            while j < N and all(abs(seq[i][a] + (seq[j + 1][a] - seq[i][a]) * (m - i) / (j + 1 - i) - seq[m][a]) <= eps for m in range(i + 1, j + 1) for a in range(3)): j += 1
            keep.append(j); i = j
        return {(tt(j) if '.' in tt(j) else tt(j) + '.0'): [round(x, 2) for x in seq[j]] for j in sorted(set(keep))}
    for c, b in BONE.items():
        if c == 'root' and not track['root'][1:] and track['root'][0][1] == (0, 0, 0): continue
        bones.setdefault(b, {})['rotation'] = key(val[c])
    bones['hips']['position'] = key(val['hipP'], .04)
    # cloth: hangs behind what the hips and the air do
    fl = flap if flap is not None else (1.0 if air else 0.35)
    lag = [0.0]; turn = [0.0]
    for j in range(1, N + 1):
        dv = (val['body'][j][0] - val['body'][j-1][0]) * 1.6 + (val['ll'][j][0] - val['ll'][j-1][0]) * .3
        dt = (val['body'][j][1] - val['body'][j-1][1] + val['hipR'][j][1] - val['hipR'][j-1][1] + val['root'][j][1] - val['root'][j-1][1])
        lag.append(max(-40, min(40, lag[-1] * .78 + dv))); turn.append(max(-45, min(45, turn[-1] * .8 - dt * .8)))
    def cl(base, amp, ph, side=0):
        o = []
        for j in range(N + 1):
            w = math.sin(j * .62 + ph) * amp + math.sin(j * 1.13 + ph * 2) * amp * .4
            o.append((base[0] + w + lag[j] * (.55 if side == 0 else .1), turn[j] * .5, base[2] + (w * side) + turn[j] * .35 * abs(side)))
        return o
    f = [min(val['rl'][j][0], val['ll'][j][0]) for j in range(N + 1)]
    front = cl((0, 0, 0), 5 * fl + 2, 0)
    bones['skirtFront'] = {'rotation': key([(min(4, f[j] * .72 + front[j][0] * .5 - 10 * fl), front[j][1], front[j][2]) for j in range(N + 1)])}
    back = [max(val['rl'][j][0], val['ll'][j][0], 0) for j in range(N + 1)]
    bones['skirtBack'] = {'rotation': key([(min(120, 10 + 46 * fl + back[j] * .7 + abs(x[0]) * .6), x[1], x[2]) for j, x in enumerate(cl((0, 0, 0), 9 * fl + 2, 1))])}
    bones['skirtRight'] = {'rotation': key(cl((6, 0, -12 - 20 * fl), 5 * fl + 1, 2, -1))}
    bones['skirtLeft'] = {'rotation': key(cl((6, 0, 12 + 20 * fl), 5 * fl + 1, 3, 1))}
    bones['scarf'] = {'rotation': key([(8 + 38 * fl + x[0], x[1], x[2]) for x in cl((0, 0, 0), 10 * fl + 3, 1.6)])}
    for i in range(1, 5): bones['scarf%d' % i] = {'rotation': key([(-(3 + 6 * fl) + math.sin(j * .5 - i * .9) * (5 + 9 * fl) + lag[j] * .3, math.sin(j * .37 - i) * 8 * fl + turn[j] * .4, 0) for j in range(N + 1)])}
    bones['chain'] = {'rotation': key([(math.sin(j * .7) * 14 + lag[j], 0, math.sin(j * .5) * 12 + turn[j] * .6) for j in range(N + 1)])}
    for b, p in (('tie', 0), ('tieTip', 1), ('cord', 2)): bones[b] = {'rotation': key([(-(6 + 26 * fl) + math.sin(j * .8 + p) * (4 + 10 * fl) - abs(lag[j]) * .3, 0, math.sin(j * .55 + p) * 6 + turn[j] * .4) for j in range(N + 1)])}
    for b, p, a in (('fringe', 0, 5), ('crown', 1, 4), ('mane', 2, 9)): bones[b] = {'rotation': key([(math.sin(j * .75 + p) * a * (.3 + fl) + (8 * fl if b == 'mane' else 0) + lag[j] * .15, 0, turn[j] * .2) for j in range(N + 1)])}
    # Denji's extras: the saws run, the second pair of arms copies the first a moment late
    for s in ('headSaw', 'rightSaw', 'leftSaw', 'extraRightSaw', 'extraLeftSaw'):
        ax = 2 if s == 'headSaw' else 1; am = .36 if s == 'headSaw' else .31
        for q, sg in (('A', 1), ('B', -1)):
            p = {}
            for i in range(int(length / 20 / .08333) + 1):
                for dt, w in ((0, 1), (.0823, -1)):
                    x = [0, 0, 0]; x[ax] = round(sg * w * am, 3); p['%.5f' % (i * .08333 + dt)] = x
            bones[s + q] = {'position': p}
    def late(c, dx, dz):
        return key([(val[c][max(0, j - 2)][0] * .86 + dx, val[c][max(0, j - 2)][1], val[c][max(0, j - 2)][2] * 1.25 + dz) for j in range(N + 1)])
    bones['extraRightArm'] = {'rotation': late('ra', 14, -16)}; bones['extraRightForearm'] = {'rotation': late('rf', -8, 0)}
    bones['extraLeftArm'] = {'rotation': late('la', 14, 16)}; bones['extraLeftForearm'] = {'rotation': late('lf', -8, 0)}
    bones['jaw'] = {'rotation': key([(10 + 6 * math.sin(j * .9) + abs(shake) * 7, 0, 0) for j in range(N + 1)])}
    if 'offSword' not in bones:
        bones['offSword'] = {'rotation': key([(52, 20, 8) for j in range(N + 1)])}
    ANIMS['animation.cinema.' + name] = {'loop': loop, 'animation_length': length / 20, 'bones': bones}


# ---------------------------------------------------------------- standing in the air, arms loose, one knee up
clip('c_hover', 40, [(0, dict(hipP=(0, 0, 0), body=(6, -8, 0), head=(12, 8, 0), ra=(16, 0, -26), rf=-32, la=(12, 0, 24), lf=-30, rl=(-34, 0, -4), rs=62, ll=(8, 0, 5), ls=24, sw=(58, -10, -10))),
                     (20, dict(hipP=(0, 1.4, 0), body=(3, -5, 0), head=(14, 6, 0), ra=(11, 0, -31), rf=-26, la=(8, 0, 29), lf=-25, rl=(-29, 0, -4), rs=54, ll=(12, 0, 5), ls=20)),
                     (40, dict(hipP=(0, 0, 0), body=(6, -8, 0), head=(12, 8, 0), ra=(16, 0, -26), rf=-32, la=(12, 0, 24), lf=-30, rl=(-34, 0, -4), rs=62, ll=(8, 0, 5), ls=24))], air=True, loop=True, flap=.8)

LOW = dict(hipP=(0, -4.6, 1.5), hipR=(0, -24, 0), body=(34, -18, 0), head=(-26, 38, 0), ra=(38, -20, -28), rf=-86, la=(-34, 24, 12), lf=-62, rl=(-10, -6, -14), rs=56, ll=(-62, 12, 10), ls=66, sw=(70, -30, -20))
clip('c_charge', 22, [(0, {}), (5, dict(LOW, hipP=(0, -2, 1), body=(20, -10, 0))), (13, LOW),
                      (22, dict(LOW, hipP=(0, -5.8, 2.4), body=(42, -26, 0), head=(-34, 46, 0), ra=(52, -26, -32), rf=-98, la=(-44, 30, 10)))], shake=.9, flap=.7)

clip('c_roar', 28, [(0, LOW), (4, dict(hipP=(0, -4, 0), hipR=(0, 0, 0), body=(-26, 0, 0), head=(-34, 0, 0), ra=(-8, 0, -74), rf=-66, la=(-8, 0, 74), lf=-66, rl=(-24, 0, -20), rs=42, ll=(-24, 0, 20), ls=42, sw=(40, 0, -20))),
                    (9, dict(hipP=(0, -5, 0), body=(-34, 0, 0), head=(-40, 0, 0), ra=(-14, 0, -84), rf=-74, la=(-14, 0, 84), lf=-74)),
                    (22, dict(hipP=(0, -4.6, 0), body=(-30, 0, 0), head=(-38, 0, 0), ra=(-10, 0, -80), rf=-70, la=(-10, 0, 80), lf=-70)),
                    (28, dict(hipP=(0, -3, 0), body=(8, 0, 0), head=(4, 0, 0), ra=(12, 0, -34), rf=-42, la=(12, 0, 34), lf=-42, rl=(-14, 0, -12), rs=26, ll=(-14, 0, 12), ls=26))], shake=2.2, flap=1)

# an unhurried walk: twenty ticks to the double step
W = []
for i in range(9):
    a = math.pi * i / 4 * 2 / 2; s = math.sin(a * 1)
    t = i * 5; ph = 2 * math.pi * t / 20
    s, c = math.sin(ph), math.cos(ph)
    W.append((t, dict(hipP=(0, -.35 + .45 * abs(s) * -1, 0), hipR=(0, 5 * s, 0), body=(1, -7 * s, 0), head=(3, 4 * s, 0), ra=(20 * s + 3, 0, -8), rf=(-14 + 6 * s, 0, 0), la=(-20 * s + 3, 0, 8), lf=(-14 - 6 * s, 0, 0),
                      rl=(-24 * s, 0, -2), rs=(8 + 30 * max(0, c if s <= .1 else 0), 0, 0), ll=(24 * s, 0, 2), ls=(8 + 30 * max(0, -c if s >= -.1 else 0), 0, 0), sw=(66, -30, -6))))
clip('c_walk', 40, W, loop=True, flap=.4)

clip('c_raise', 22, [(0, dict(ra=(8, 0, -10), la=(8, 0, 10))), (4, dict(body=(8, -12, 0), head=(4, 10, 0), ra=(18, 0, -16), rf=-60, la=(-20, 0, 14), lf=-70)),
                     (8, dict(hipP=(0, -.6, 0), hipR=(0, 10, 0), body=(-8, 14, 0), head=(-2, -20, 0), ra=(4, 0, -24), rf=-30, la=(-104, -10, 6), lf=-12, rl=(8, 0, -8), rs=12, ll=(-16, 0, 6), ls=16)),
                     (14, dict(body=(-10, 16, 0), head=(-6, -22, 0), la=(-122, -8, 8), lf=-8, ra=(8, 0, -28))), (22, dict(body=(-9, 15, 0), head=(-5, -21, 0), la=(-118, -8, 8), lf=-9))], flap=.8)

clip('c_haymaker', 14, [(0, dict(hipR=(0, -18, 0), body=(12, -26, 0), head=(-6, 36, 0), ra=(40, -20, -46), rf=-104, la=(-54, 20, 6), lf=-64, rl=(18, 0, -8), rs=34, ll=(-38, 0, 8), ls=40, hipP=(0, -2.4, 1), sw=(80, 0, -30))),
                        (3, dict(hipR=(0, -34, 0), body=(8, -42, 4), head=(-4, 66, 0), ra=(58, -30, -62), rf=-116, la=(-70, 26, 6), lf=-44, hipP=(0, -3.6, 2))),
                        (6, dict(hipR=(0, 34, 0), body=(24, 46, -6), head=(-8, -66, 0), ra=(-92, 4, -4), rf=-2, la=(46, -10, 26), lf=-92, rl=(30, 0, -8), rs=22, ll=(-56, 0, 8), ls=52, hipP=(0, -4.4, -4), sw=(80, 0, 0))),
                        (8, dict(hipR=(0, 38, 0), body=(28, 52, -8), head=(-10, -72, 0), ra=(-96, 14, 2), rf=-1, hipP=(0, -4.8, -5))),
                        (14, dict(hipR=(0, 26, 0), body=(20, 34, -4), head=(-8, -50, 0), ra=(-70, 26, 4), rf=-34, la=(24, 0, 20), lf=-70, hipP=(0, -3.4, -3)))], flap=.7)

clip('c_uppercut', 14, [(0, dict(hipR=(0, -20, 0), body=(34, -24, -6), head=(-24, 40, 0), ra=(44, 0, -22), rf=-70, la=(-46, 20, 8), lf=-84, rl=(-10, 0, -10), rs=62, ll=(-64, 0, 10), ls=84, hipP=(0, -6, 1), sw=(80, 0, -20))),
                        (4, dict(hipR=(0, -30, 0), body=(42, -34, -10), head=(-30, 56, 0), ra=(60, 0, -26), rf=-62, hipP=(0, -7.6, 1.4))),
                        (7, dict(hipR=(0, 28, 0), body=(-20, 34, 10), head=(-24, -34, 0), ra=(-158, 0, -4), rf=-26, la=(34, 0, 26), lf=-86, rl=(14, 0, -6), rs=8, ll=(-20, 0, 6), ls=18, hipP=(0, .6, -2), sw=(70, 0, 0))),
                        (9, dict(body=(-28, 40, 12), head=(-30, -38, 0), ra=(-174, 0, -4), rf=-10, rl=(20, 0, -6), rs=6, ll=(-52, 0, 6), ls=78, hipP=(0, 2.4, -2))),
                        (14, dict(hipR=(0, 18, 0), body=(-18, 26, 8), head=(-20, -28, 0), ra=(-150, 0, -10), rf=-22, ll=(-34, 0, 6), ls=52, hipP=(0, 1, -1)))], flap=.9)

# a hand on the throat: strain, then a slow lift
clip('c_grab', 28, [(0, dict(body=(26, -20, 0), head=(-10, 26, 0), ra=(-60, 0, -20), rf=-60, la=(20, 0, 34), lf=-50, rl=(-40, 0, -6), rs=70, ll=(4, 0, 8), ls=40, sw=(80, 0, 0))),
                    (2, dict(body=(18, 26, 0), head=(-4, -26, 0), ra=(-88, 6, 2), rf=-2, la=(40, 0, 44), lf=-40)),
                    (10, dict(body=(8, 30, 0), head=(4, -30, 0), ra=(-92, 6, 2), rf=-1, la=(30, 0, 40), lf=-60)),
                    (20, dict(body=(-4, 34, 0), head=(12, -34, 0), ra=(-104, 6, 2), rf=-1, rl=(-46, 0, -6), rs=76)), (28, dict(body=(-10, 30, 0), head=(14, -30, 0), ra=(-108, 4, 0), rf=-4))], air=True, shake=.5)

# arms out, whirling: the scene turns the victim, the body follows with three full turns
S = dict(body=(-14, 0, 0), head=(6, 0, 0), ra=(-86, 8, 6), rf=-4, la=(-86, -8, -6), lf=-4, rl=(-30, 0, -14), rs=58, ll=(-10, 0, 14), ls=46, sw=(20, 0, 0))
clip('c_spin', 17, [(0, dict(S)), (17, dict(S, body=(-24, 0, 0), ra=(-94, 6, 4), la=(-94, -6, -4)))], air=True, flap=1.3)

clip('c_throw', 14, [(0, dict(body=(-24, -30, 0), head=(-6, 34, 0), ra=(-168, 0, -24), rf=-50, la=(-150, 0, 20), lf=-54, rl=(10, 0, -10), rs=60, ll=(-20, 0, 10), ls=70, sw=(30, 0, 0))),
                     (3, dict(body=(-34, -34, 0), head=(-12, 38, 0), ra=(-190, 0, -20), rf=-62, la=(-176, 0, 18), lf=-66)),
                     (6, dict(body=(46, 22, 0), head=(-22, -20, 0), ra=(-66, 10, 4), rf=-6, la=(-60, -6, 0), lf=-10, rl=(20, 0, -10), rs=40, ll=(-46, 0, 10), ls=76)),
                     (9, dict(body=(58, 30, 0), head=(-30, -26, 0), ra=(-36, 14, 10), rf=-6, la=(-24, 0, 6), lf=-22)),
                     (14, dict(body=(38, 18, 0), head=(-14, -14, 0), ra=(-10, 0, -14), rf=-26, la=(8, 0, 24), lf=-36, rl=(0, 0, -8), rs=40, ll=(-30, 0, 8), ls=58))], air=True, flap=1.2)

clip('c_drag', 18, [(0, dict(body=(16, -20, 0), head=(-10, 24, 0), ra=(-40, 0, -30), rf=-80, la=(20, 0, 24), lf=-60, rl=(20, 0, -6), rs=30, ll=(-40, 0, 6), ls=44, hipP=(0, -2, 0), sw=(80, 0, 0))),
                    (6, dict(hipR=(0, 10, 0), body=(58, 24, 0), head=(-46, -24, 0), ra=(-46, 6, -6), rf=-3, la=(64, 0, 46), lf=-30, rl=(34, 0, -8), rs=46, ll=(-66, 0, 8), ls=70, hipP=(0, -5.6, -2))),
                    (9, dict(rl=(-60, 0, -8), rs=66, ll=(36, 0, 8), ls=40, body=(62, 20, 0))), (12, dict(rl=(34, 0, -8), rs=46, ll=(-66, 0, 8), ls=70, body=(58, 26, 0))),
                    (15, dict(rl=(-60, 0, -8), rs=66, ll=(36, 0, 8), ls=40, body=(62, 20, 0))),
                    (18, dict(rl=(34, 0, -8), rs=46, ll=(-66, 0, 8), ls=70, hipP=(0, -5.6, -2), hipR=(0, 10, 0), body=(58, 26, 0), head=(-46, -24, 0), ra=(-46, 6, -6), la=(70, 0, 50), lf=-26))], flap=1.2)

# left, right, left, right
B = [(0, dict(hipP=(0, -3, 0), body=(16, 0, 0), ra=(-20, 0, -20), rf=-110, la=(-20, 0, 20), lf=-110, rl=(16, 0, -10), rs=34, ll=(-40, 0, 10), ls=42, head=(-8, 0, 0), sw=(100, 0, 0)))]
for i in range(15):
    t = 4 + i * 2; r = i % 2 == 0
    q = dict(ra=(-90, 6, 0) if r else (22, 0, -34), rf=-3 if r else -122, la=(22, 0, 34) if r else (-90, -6, 0), lf=-122 if r else -3, body=(20, 34 if r else -34, 0), head=(-10, -34 if r else 34, 0), hipR=(0, 12 if r else -12, 0))
    B.append((t, q))
clip('c_barrage', 34, B, flap=.8)

clip('c_still', 24, [(0, dict(body=(10, 24, 0), head=(-2, -14, 0), ra=(-64, 30, -24), rf=-8, la=(26, 0, 22), lf=-30, rl=(24, 0, -8), rs=26, ll=(-44, 0, 8), ls=46, hipP=(0, -3.6, 0), sw=(72, 0, -10))),
                     (6, dict(ra=(-50, 34, -34), body=(12, 26, 0))),
                     (16, dict(body=(2, 6, 0), head=(4, -8, 0), ra=(6, 10, -24), rf=-10, la=(8, 0, 12), lf=-16, rl=(6, 0, -6), rs=10, ll=(-10, 0, 6), ls=14, hipP=(0, -.8, 0), sw=(74, -6, -8))),
                     (24, dict(body=(-1, 2, 0), head=(6, -4, 0), ra=(4, 4, -18), rf=-10))], flap=.6)

clip('c_sheathe', 26, [(0, dict(body=(26, 34, 0), head=(-12, -24, 0), ra=(-74, 40, -30), rf=-6, la=(30, 0, 14), lf=-60, rl=(32, 0, -8), rs=30, ll=(-60, 0, 8), ls=60, hipP=(0, -5, 0), sw=(76, 0, -10))),
                       (6, dict(ra=(-60, 46, -40))), (12, dict(body=(10, 10, 0), head=(0, -8, 0), ra=(-66, -34, 20), rf=-84, la=(20, 0, 8), lf=-74, sw=(-30, -30, 0), hipP=(0, -2, 0), rl=(14, 0, -8), rs=16, ll=(-24, 0, 8), ls=26)),
                       (20, dict(body=(4, -10, 0), head=(6, 8, 0), ra=(-34, -40, 24), rf=-92, la=(18, 0, 6), lf=-78, sw=(-60, -30, 0), hipP=(0, -.6, 0), rl=(4, 0, -6), rs=8, ll=(-8, 0, 6), ls=10)),
                       (26, dict(body=(2, -8, 0), head=(8, 6, 0), ra=(-30, -40, 24)))], flap=.5)

clip('c_charge_air', 26, [(0, dict(body=(-10, 0, 0), head=(6, 0, 0), ra=(10, 0, -50), rf=-60, la=(10, 0, 50), lf=-60, rl=(-20, 0, -8), rs=50, ll=(4, 0, 8), ls=30, sw=(60, 0, 0))),
                          (8, dict(body=(-30, -24, 0), head=(16, 30, 0), ra=(-164, 0, -40), rf=-78, la=(-50, 10, 20), lf=-50, rl=(-46, 0, -8), rs=90, ll=(16, 0, 8), ls=60)),
                          (22, dict(body=(-40, -32, 0), head=(24, 40, 0), ra=(-178, 0, -44), rf=-92, la=(-62, 14, 18), lf=-36, rl=(-58, 0, -8), rs=104, ll=(22, 0, 8), ls=74)),
                          (26, dict(body=(-44, -36, 0), head=(26, 44, 0), ra=(-184, 0, -46), rf=-98))], air=True, shake=1.1, flap=1.5)

clip('c_blade_up', 28, [(0, dict(body=(10, -10, 0), ra=(10, 0, -30), rf=-40, la=(10, 0, 30), lf=-40, rl=(-14, 0, -8), rs=30, ll=(6, 0, 8), ls=24, sw=(60, 0, 0))),
                        (9, dict(body=(-16, -6, 0), head=(4, 6, 0), ra=(-172, -14, 10), rf=-24, la=(-168, 14, -14), lf=-34, rl=(-30, 0, -8), rs=52, ll=(12, 0, 8), ls=36, sw=(20, 0, 0))),
                        (24, dict(body=(-26, -8, 0), head=(12, 8, 0), ra=(-186, -16, 12), rf=-36, la=(-182, 16, -16), lf=-46, sw=(-8, 0, 0))), (28, dict(body=(-30, -8, 0), ra=(-190, -16, 12), rf=-40, la=(-186, 16, -16), lf=-50))], air=True, shake=.9, flap=1.4)

clip('c_cannon', 31, [(0, dict(body=(10, 0, 0), ra=(20, 0, -30), rf=-60, la=(20, 0, 30), lf=-60, rl=(-10, 0, -10), rs=26, ll=(10, 0, 10), ls=20, sw=(50, 0, 0))),
                      (8, dict(body=(-14, -24, 0), head=(4, 28, 0), ra=(30, -20, -40), rf=-104, la=(24, 10, 30), lf=-110)),
                      (22, dict(body=(-24, -34, 0), head=(12, 40, 0), ra=(44, -24, -46), rf=-116, la=(34, 14, 34), lf=-118)),
                      (26, dict(body=(22, 6, 0), head=(-6, -4, 0), ra=(-84, -12, 6), rf=-8, la=(-84, 12, -6), lf=-8, rl=(14, 0, -12), rs=24, ll=(-26, 0, 12), ls=40)),
                      (27, dict(body=(10, 6, 0), ra=(-86, -12, 6), rf=-14, la=(-86, 12, -6), lf=-14)), (31, dict(body=(14, 6, 0), ra=(-86, -12, 6), rf=-8, la=(-86, 12, -6), lf=-8))], air=True, shake=1.4, flap=1.6)

clip('c_dive', 28, [(0, dict(root=(0, 0, 0), body=(20, 0, 0), ra=(30, 0, -50), rf=-30, la=(30, 0, 50), lf=-30, rl=(-40, 0, -4), rs=80, ll=(-10, 0, 4), ls=60, sw=(60, 0, 0))),
                    (4, dict(root=(-28, 0, 0), body=(24, 0, 0), head=(-4, 0, 0), ra=(70, 0, -60), rf=-16, la=(70, 0, 60), lf=-16, rl=(-60, 0, -2), rs=4, ll=(-20, 0, 6), ls=96)),
                    (11, dict(root=(-34, 0, 0), body=(28, 0, 0), ra=(84, 0, -64), la=(84, 0, 64), rl=(-66, 0, -2), rs=0)),
                    (12, dict(root=(0, 0, 0), hipP=(0, -8.6, 0), body=(46, 0, 0), head=(-34, 0, 0), ra=(-30, 0, -30), rf=-20, la=(40, 0, 60), lf=-20, rl=(-84, 0, -8), rs=100, ll=(20, 0, 14), ls=84)),
                    (20, dict(hipP=(0, -8.2, 0), body=(40, 0, 0), head=(-26, 0, 0))), (28, dict(hipP=(0, -5, 0), body=(24, 0, 0), head=(-10, 0, 0), ra=(0, 0, -20), la=(16, 0, 34), rl=(-60, 0, -8), rs=72, ll=(8, 0, 12), ls=60))], air=True, flap=1.8)

clip('c_fall_fist', 28, [(0, dict(root=(20, 0, 0), body=(-20, -30, 0), head=(4, 36, 0), ra=(-180, 0, -40), rf=-90, la=(-60, 10, 14), lf=-30, rl=(20, 0, -8), rs=70, ll=(-30, 0, 8), ls=80, sw=(90, 0, 0))),
                         (8, dict(root=(44, 0, 0), body=(-24, -36, 0), ra=(-190, 0, -44), rf=-96)),
                         (11, dict(root=(30, 0, 0), body=(50, 30, 0), head=(-40, -24, 0), ra=(-60, 8, 0), rf=-2, la=(60, 0, 50), lf=-40)),
                         (12, dict(root=(0, 0, 0), hipP=(0, -9, 0), body=(68, 26, 0), head=(-50, -20, 0), ra=(-62, 8, 0), rf=-2, la=(76, 0, 46), lf=-30, rl=(4, 0, -12), rs=96, ll=(-88, 0, 12), ls=104)),
                         (20, dict(body=(64, 24, 0), hipP=(0, -8.7, 0))), (28, dict(hipP=(0, -5, 0), body=(34, 12, 0), head=(-18, -10, 0), ra=(-24, 0, -8), rf=-14, la=(30, 0, 24), lf=-30, rl=(4, 0, -10), rs=60, ll=(-58, 0, 10), ls=66))], air=True, flap=1.8)

clip('c_fist', 14, [(0, dict(body=(0, 14, 0), head=(2, -14, 0), ra=(4, 0, -16), la=(-108, -6, 4), lf=-10)), (3, dict(la=(-104, -6, 4), lf=-46, body=(4, 18, 0))),
                    (6, dict(la=(-88, -6, 6), lf=-66, body=(8, 20, 0), head=(6, -18, 0))), (14, dict(la=(-84, -6, 6), lf=-70))], shake=.8, flap=.7)

clip('c_slam_ground', 24, [(0, dict(ra=(8, 0, -10), la=(8, 0, 10))), (8, dict(body=(-26, 0, 0), head=(-6, 0, 0), ra=(-172, 0, -14), rf=-30, la=(-172, 0, 14), lf=-30, hipP=(0, .4, 0), rl=(6, 0, -10), rs=8, ll=(-6, 0, 10), ls=8, sw=(20, 0, 0))),
                           (12, dict(body=(-32, 0, 0), ra=(-182, 0, -14), la=(-182, 0, 14))),
                           (14, dict(body=(74, 0, 0), head=(-56, 0, 0), ra=(-52, 0, -10), rf=-2, la=(-52, 0, 10), lf=-2, hipP=(0, -8.6, 0), rl=(0, 0, -14), rs=94, ll=(-86, 0, 14), ls=100)), (24, dict(body=(70, 0, 0), hipP=(0, -8.4, 0)))], shake=.6, flap=1)

clip('c_land', 12, [(0, dict(body=(14, 0, 0), ra=(20, 0, -50), rf=-30, la=(20, 0, 50), lf=-30, rl=(-20, 0, -8), rs=20, ll=(-10, 0, 8), ls=20)), (6, dict(body=(10, 0, 0), ra=(-20, 0, -60), la=(-20, 0, 60), rl=(-34, 0, -8), rs=30, ll=(-14, 0, 8), ls=24)),
                    (9, dict(body=(50, 0, 0), head=(-36, 0, 0), ra=(20, 0, -44), la=(20, 0, 44), hipP=(0, -7.4, 0), rl=(-78, 0, -10), rs=92, ll=(6, 0, 12), ls=80)), (12, dict(body=(34, 0, 0), head=(-22, 0, 0), hipP=(0, -5, 0), rl=(-58, 0, -10), rs=66, ll=(0, 0, 10), ls=56))], flap=1.2)

clip('c_hammer', 16, [(0, dict(body=(-20, 0, 0), head=(4, 0, 0), ra=(-150, -10, 14), rf=-40, la=(-150, 10, -14), lf=-40, rl=(10, 0, -8), rs=60, ll=(-10, 0, 8), ls=70, sw=(20, 0, 0))),
                      (6, dict(body=(-44, 0, 0), head=(14, 0, 0), ra=(-196, -12, 16), rf=-70, la=(-196, 12, -16), lf=-70, rl=(26, 0, -8), rs=80, ll=(10, 0, 8), ls=90)),
                      (9, dict(body=(56, 0, 0), head=(-30, 0, 0), ra=(-62, -12, 16), rf=-4, la=(-62, 12, -16), lf=-4, rl=(-30, 0, -8), rs=50, ll=(-54, 0, 8), ls=70)),
                      (12, dict(body=(66, 0, 0), ra=(-36, -10, 14), la=(-36, 10, -14))), (16, dict(body=(40, 0, 0), head=(-10, 0, 0), ra=(-10, 0, -10), rf=-20, la=(-10, 0, 10), lf=-20))], air=True, flap=1.3)

# ---------------------------------------------------------------- and the one it happens to
clip('c_struck', 20, [(0, dict(body=(34, 0, 0), head=(20, 0, 0), ra=(-50, 0, -20), rf=-20, la=(-50, 0, 20), lf=-20, rl=(-40, 0, -8), rs=20, ll=(-46, 0, 8), ls=24)), (20, dict(body=(36, 0, 0), head=(22, 0, 0)))], air=True, shake=1.2)
clip('c_held', 20, [(0, dict(body=(-6, 0, 0), head=(-24, 0, 0), ra=(-120, -30, 10), rf=-80, la=(-120, 30, -10), lf=-80, rl=(-14, 0, -6), rs=30, ll=(8, 0, 6), ls=24)), (10, dict(rl=(8, 0, -6), rs=24, ll=(-14, 0, 6), ls=32, head=(-28, 6, 0))),
                    (20, dict(rl=(-14, 0, -6), rs=30, ll=(8, 0, 6), ls=24, head=(-24, 0, 0)))], air=True, shake=.8)
clip('c_flail', 20, [(0, dict(body=(-18, 0, 0), head=(-14, 0, 0), ra=(-70, 0, -70), rf=-20, la=(-50, 0, 80), lf=-24, rl=(-30, 0, -14), rs=30, ll=(14, 0, 14), ls=40)), (10, dict(ra=(-40, 0, -88), la=(-84, 0, 62), rl=(6, 0, -14), rs=46, ll=(-26, 0, 14), ls=24)),
                     (20, dict(ra=(-70, 0, -70), la=(-50, 0, 80), rl=(-30, 0, -14), rs=30, ll=(14, 0, 14), ls=40))], air=True, flap=1.4)
clip('c_lie', 20, [(0, dict(body=(0, 0, 0), head=(-6, 26, 0), ra=(-4, 0, -52), rf=-16, la=(-12, 0, 44), lf=-24, rl=(-6, 0, -12), rs=14, ll=(-2, 0, 9), ls=4)), (20, {})], flap=0)

import sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cinema_forms import make
make(clip, math)

json.dump({'format_version': '1.8.0', 'animations': ANIMS}, open(OUT, 'w'), separators=(',', ':'))
print(len(ANIMS), 'clips', os.path.getsize(OUT) // 1024, 'KB')
