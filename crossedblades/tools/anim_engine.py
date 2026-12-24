"""The engine behind every generated clip.
Keys are in ticks. Angles: arm/leg x negative = forward and up; body x positive = lean forward; shin x positive = bent knee."""
import math

CH = ['hipP', 'hipR', 'body', 'head', 'ra', 'rf', 'la', 'lf', 'rl', 'rs', 'll', 'ls', 'sw', 'root', 'rfoot', 'lfoot', 'os']
REST = dict(hipP=(0, 0, 0), hipR=(0, 0, 0), body=(4, 0, 0), head=(-2, 0, 0), ra=(8, 0, -10), rf=(-18, 0, 0), la=(8, 0, 10), lf=(-18, 0, 0),
            rl=(-3, 0, -5), rs=(8, 0, 0), ll=(-3, 0, 5), ls=(8, 0, 0), sw=(52, -20, -8), root=(0, 0, 0), rfoot=None, lfoot=None, os=(52, 20, 8))
BONE = dict(hipR='hips', body='body', head='head', ra='rightArm', rf='rightForearm', la='leftArm', lf='leftForearm', rl='rightLeg', rs='rightShin',
            ll='leftLeg', ls='leftShin', sw='sword', root='root', rfoot='rightFoot', lfoot='leftFoot', os='offSword')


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
PREFIX = ['animation.cinema.']


def clip(name, length, keys, air=False, loop=False, shake=0.0, flap=None, wrap=None):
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
        if c == 'root' and wrap:
            w = int(wrap * 2); a, b2 = key(val[c][:w + 1] + [val[c][w]] * (N - w)), key([val[c][w]] * w + val[c][w:])
            off = [360 * round(x / 360) for x in val[c][w]]
            q = {k: x for k, x in a.items() if float(k) < w / 40}
            q['%.4f' % (w / 40)] = [round(x, 2) for x in val[c][w]]; q['%.4f' % (w / 40 + .001)] = [round(x - o, 2) for x, o in zip(val[c][w], off)]
            q.update({k: [round(x - o, 2) for x, o in zip(z, off)] for k, z in b2.items() if float(k) > w / 40 + .002})
            bones.setdefault(b, {})['rotation'] = q; continue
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
    ANIMS[PREFIX[0] + name] = {'loop': loop, 'animation_length': length / 20, 'bones': bones}


