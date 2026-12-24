"""Reworks the Luffy clips that came with 21.0.0: timing, weight, rubber and follow-through, a different fight for every form.
usage: luffy_polish.py <folder with the original luffyNN.animation.json> <resources root> <Reach.java>
Clip lengths and names never change; every blow lands on the tick at which the server decides it."""
import json, math, sys, os
SRC, RES, REACH = sys.argv[1:4]
OUT = RES + '/assets/denji/animations/luffy%d.animation.json'
P = 'animation.luffy.'
LEN = dict(slash1=10, slash2=10, slash3=14, slash4=12, slash5=18, counter=16, smash=22, lunge=14, grip=14, wave=18, cross=22, signature=24, ultimate=40)
HIT = dict(slash1=4, slash2=4, slash3=7, slash4=5, slash5=9, counter=7, smash=13, lunge=6, grip=6, wave=10, cross=12, signature=11, ultimate=24)
SRCHIT = dict(HIT, c_haymaker=6.6, c_uppercut=6, c_fist=6.8, c_hammer=7.6, c_throw=7)
# which of his own clips each form strings together; ~ is the same clip with the other hand
FIGHT = {
 50: 'slash1 slash2 c_uppercut slash4 slash5 counter',
 51: 'slash2 ~slash2 slash3 ~slash4 c_hammer c_haymaker',
 52: '~slash1 slash1 ~slash4 slash4 slash5 ~slash3',
 53: 'c_haymaker ~c_haymaker slash3 slash4 c_hammer c_fist',
 54: '~slash2 c_throw ~slash3 ~slash4 slash5 ~counter',
 55: 'c_fist ~c_fist c_uppercut slash4 c_hammer c_haymaker',
 56: 'c_haymaker slash1 ~c_uppercut c_fist slash5 c_hammer',
 57: 'slash2 ~slash2 ~slash3 slash3 slash5 c_fist',
 58: 'c_uppercut c_haymaker slash3 c_throw c_hammer counter',
 59: 'slash1 ~slash1 c_haymaker slash4 c_hammer c_uppercut'}
# snap: ticks the strike takes; hold: ticks it stays out; wind: how far he leans back; squash; wobble of the limb; hair
FEEL = {
 50: (1.5, 1.5, 1.18, .035, 1.5, 1.0), 51: (1.3, 1.6, 1.12, .02, .8, .9), 52: (.9, .9, 1.10, .02, .6, 1.3), 53: (1.8, 2.2, 1.30, .04, 1.1, 1.0),
 54: (1.2, 1.5, 1.20, .02, .7, 1.0), 55: (1.4, 1.8, 1.22, .06, 1.2, 1.1), 56: (1.9, 2.4, 1.25, .07, 1.0, .8), 57: (.8, 1.1, 1.14, .02, .9, 1.4),
 58: (1.4, 1.6, 1.35, .10, 2.4, 1.5), 59: (2.0, 2.2, 1.28, .08, 1.6, 1.3)}
BASE = dict(right=5., left=5.)
NEUTRAL = dict(rotation=(0, 0, 0), position=(0, 0, 0), scale=(1, 1, 1))
clamp = lambda x, a, b: max(a, min(b, x))
smooth = lambda k: (lambda k: k * k * (3 - 2 * k))(clamp(k, 0, 1))

class Chan:
    def __init__(s, k):
        if isinstance(k, dict):
            s.t = [float(t) * 20 for t in k]; s.v = [list(map(float, v)) for v in k.values()]
            o = sorted(range(len(s.t)), key=lambda i: s.t[i]); s.t = [s.t[i] for i in o]; s.v = [s.v[i] for i in o]
        else:
            k = k if isinstance(k, list) else [k] * 3
            s.t = [0.]; s.v = [list(map(float, k))]
    def at(s, x):
        t = s.t
        if x <= t[0]: return s.v[0]
        if x >= t[-1]: return s.v[-1]
        lo, hi = 0, len(t) - 1
        while hi - lo > 1:
            m = (lo + hi) // 2
            if t[m] <= x: lo = m
            else: hi = m
        k = (x - t[lo]) / (t[hi] - t[lo])
        return [a + (b - a) * k for a, b in zip(s.v[lo], s.v[hi])]

def load(c): return {b: {n: Chan(k) for n, k in d.items()} for b, d in c['bones'].items()}
def flip(name): return name.replace('left', '\0').replace('right', 'left').replace('\0', 'right').replace('Left', '\0').replace('Right', 'Left').replace('\0', 'Right')
def mirror(c):
    o = {}
    for b, d in c.items():
        e = {}
        for n, ch in d.items():
            k = Chan([0, 0, 0]); k.t = ch.t
            k.v = [[v[0], -v[1], -v[2]] if n == 'rotation' else [-v[0], v[1], v[2]] if n == 'position' else v for v in ch.v]
            e[n] = k
        o[flip(b)] = e
    return o
def get(c, b, n, x):
    d = c.get(b)
    return list(d[n].at(x)) if d and n in d else list(NEUTRAL[n])

def pack(series):
    """drop every key a straight line can do without"""
    eps = dict(rotation=.35, position=.045, scale=.012)
    out = {}
    for b, d in series.items():
        e = {}
        for n, pts in d.items():
            tol = eps[n]; keep = {0, len(pts) - 1}; todo = [(0, len(pts) - 1)]
            while todo:
                i, j = todo.pop()
                if j - i < 2: continue
                (t0, v0), (t1, v1) = pts[i], pts[j]; worst, at = tol, -1
                for m in range(i + 1, j):
                    k = (pts[m][0] - t0) / (t1 - t0); q = max(abs(a + (z - a) * k - v) for a, z, v in zip(v0, v1, pts[m][1]))
                    if q > worst: worst, at = q, m
                if at > 0: keep.add(at); todo += [(i, at), (at, j)]
            ks = sorted(keep); r = [[round(x, 3 if n == 'scale' else 2) + 0. for x in pts[i][1]] for i in ks]
            if all(max(abs(a - z) for a, z in zip(v, r[0])) < tol * .5 for v in r):
                if n == 'scale' and max(abs(x - 1) for x in r[0]) < .002 and b not in KEEPSCALE: continue
                e[n] = r[0]
            else: e[n] = {f'{pts[i][0] / 20:.4f}'.rstrip('0').rstrip('.') or '0': v for i, v in zip(ks, r)}
        if e: out[b] = e
    return out
KEEPSCALE = set()

LIMBS = [(s, a, b, h, u, l, w) for s, w in (('right', 0), ('left', 0)) for a, b, h, u, l in (('Arm', 'Forearm', 'Hand', 'UpperSkin', 'LowerSkin'), ('Leg', 'Shin', 'Foot', 'ThighSkin', 'ShinSkin'))]
def base(a): return 5. if a == 'Arm' else 6.7

def grid(length, hit=None):
    g = {round(i * .5, 3) for i in range(int(length * 2) + 1)}
    if hit is not None: g |= {round(hit - 2.5 + i * .125, 3) for i in range(41) if 0 <= hit - 2.5 + i * .125 <= length}
    g.add(float(length))
    return sorted(g)

def spring(form, times, frames, loop=False):
    """hat, hair and clouds are not nailed to him: they arrive a moment later and swing past"""
    hair = FEEL[form][5]
    def drive(f): 
        r = [0, 0, 0]
        for b, w in (('body', 1), ('head', .8), ('hips', .6)):
            q = f.get(b, {}).get('rotation', (0, 0, 0)); r = [x + w * y for x, y in zip(r, q)]
        p = f.get('hips', {}).get('position', (0, 0, 0))
        return r + [p[1] * 3]
    d = [drive(f) for f in frames]
    x = [0.] * 4; v = [0.] * 4; out = []
    reps = 3 if loop else 1
    for rep in range(reps):
        for i, t in enumerate(times):
            if i:
                dt = t - times[i - 1]; n = max(1, int(dt / .125)); h = dt / n
                push = [(a - b) / dt for a, b in zip(d[i], d[i - 1])]
                for _ in range(n):
                    for j in range(4):
                        v[j] += (-.42 * x[j] - .42 * v[j] - .30 * push[j]) * h; x[j] += v[j] * h
            if rep == reps - 1: out.append([a * hair for a in x])
    end = times[-1]
    for i, t in enumerate(times):
        fade = 1 if loop else min(1, (end - t) / 2.5)
        a = [q * fade for q in out[i]]
        if loop: # the last frame has to meet the first
            k = i / (len(times) - 1); a = [q - k * (z - s) for q, z, s in zip(a, out[-1], out[0])]
        c = lambda q, m: m * math.tanh(q / m)
        for b, wr, lim in (('hat', .55, 13), ('mane', .3, 6), ('fringe', .35, 6), ('crown', .22, 5), ('cloudLeft', .8, 24), ('cloudRight', .8, 24)):
            if b not in BONES[form]: continue
            f = frames[i].setdefault(b, {}); r = f.get('rotation', [0, 0, 0])
            f['rotation'] = [r[0] + c(a[0] * wr, lim), r[1] + c(a[1] * wr * .5, lim), r[2] + c(a[2] * wr + a[1] * wr * .25, lim)]
            if b == 'hat': p = f.get('position', [0, 0, 0]); f['position'] = [p[0], p[1] + clamp(a[3] * .05, 0, 1.1), p[2]]

def stretch(f, side, a, b, h, u, l, factor, add):
    """longer or shorter by the same rule for joint and skin"""
    B = base(a)
    for joint, skin in ((b, u), (h, l)):
        p = f.setdefault(side + joint, {}).setdefault('position', [0, 0, 0]); d = -p[1]; n = d * factor + add
        n = max(n, -B * .4)
        s = f.setdefault(side + skin, {}).setdefault('scale', [1, 1, 1]); r = (B + n) / max(1, B + d)
        t = 1 / math.sqrt(clamp(r, .6, 1.5)) if abs(add) > 1e-6 and d < 3 else 1
        p[1] = -n; f[side + skin]['scale'] = [s[0] * t, s[1] * r, s[2] * t]

def strike(form, name, src, hit0, stance, length, hit, combo):
    """one blow: lean back, wait, let go, stay, come home wobbling"""
    snap, hold, wind, squash, wob, _ = FEEL[form]
    if name in ('smash', 'ultimate', 'cross'): snap *= 1.25; hold *= 1.3
    l0 = max(ch.t[-1] for d in src.values() for ch in d.values())
    snap = min(snap, hit * .42); hold = min(hold, (length - hit) * .34)
    lead = min(2.3, hit0 * .5)
    def warp(t):
        if t < hit - snap: k = t / (hit - snap); return (hit0 - lead) * (1 - (1 - k) ** 1.9)
        if t < hit: k = (t - hit + snap) / snap; return hit0 - lead + lead * k ** 1.7
        if t < hit + hold: return hit0 + 1.0 * (t - hit) / hold
        k = (t - hit - hold) / (length - hit - hold); return hit0 + 1.0 + (l0 - hit0 - 1.0) * (k ** 1.15 * .35 + smooth(k) * .65)
    times = grid(length, hit); frames = []
    first = {(b, n): ch.at(0) for b, d in src.items() for n, ch in d.items()}
    names = {(b, n) for b, d in src.items() for n in d} | {(b, n) for b, d in stance.items() for n in d}
    reach = {}
    for s, a, b, h, u, l, _ in LIMBS:
        reach[s + a] = max([0] + [max(0, -get(src, s + b, 'position', hit0 + q)[1]) + max(0, -get(src, s + h, 'position', hit0 + q)[1]) for q in (-1, -.5, 0, .5, 1)])
    for t in times:
        x = clamp(warp(t), 0, l0); f = {}
        into = smooth(t / min(1.5, hit * .4)); outof = smooth((length - t) / min(4, length - hit - hold)) if combo else 1
        back = smooth(t / max(.1, hit - snap)) * (1 - smooth((t - hit + snap) / snap))
        for b, n in names:
            v = get(src, b, n, x); st = get(stance, b, n, 0)
            if combo:
                w = into * outof; o = [p + (q - p) * w for p, q in zip(st, v)]
            else: o = v
            if n != 'scale' and b in ('body', 'hips', 'head', 'rightArm', 'leftArm'):
                g = 1 + (wind - 1) * back * (1 if b in ('body', 'hips') else .35)
                o = [p + (q - p) * g for p, q in zip(st, o)]
                if b == 'hips' and n == 'position': o[1] = max(o[1], -7)
            f.setdefault(b, {})[n] = o
        # the whole man gathers himself and shoots out
        k = back * -squash + smooth((t - hit + snap) / snap) * math.exp(-max(0, t - hit) / 2.2) * squash * 1.15
        if t > hit + hold: k += -squash * .5 * math.sin((t - hit - hold) * 1.5) * math.exp(-(t - hit - hold) / 2.6)
        k *= min(1, (length - t) / 2)
        if name not in ('smash',):
            q = f.setdefault('hips', {}).get('scale', [1, 1, 1]); f['hips']['scale'] = [q[0] * (1 - k * .55), q[1] * (1 + k), q[2] * (1 - k * .55)]
        for s, a, b, h, u, l, _ in LIMBS:
            R = reach[s + a]
            if R < 4: continue
            now = max(0, -f.get(s + b, {}).get('position', [0, 0, 0])[1]) + max(0, -f.get(s + h, {}).get('position', [0, 0, 0])[1])
            fac = 1 + .10 * wob * math.exp(-max(0, t - hit) / 1.1) * math.sin(max(0, t - hit) * 2.4) if t >= hit else 1
            if combo and a == 'Arm': fac = 1 - .55 * back   # a short blow is not wound up through the ground
            add = 0
            if t > hit + hold and now < R * .45:
                q = t - hit - hold; add = -wob * .8 * math.sin(q * 1.75) * math.exp(-q / 3.4) * min(1, (length - t) / 2)
            stretch(f, s, a, b, h, u, l, fac, add)
            if form in (53, 59) and a == 'Arm': # the fist is blown up before it leaves, and lets the air go afterwards
                g = 1 + (1.25 if form == 53 else .8) * smooth((t - hit * .25) / (hit * .55)) * (1 - smooth((t - hit - hold) / 4))
                q = f.setdefault(s + h, {}).get('scale', [1, 1, 1])
                if max(q) < 1.6: f[s + h]['scale'] = [z * g for z in q]; skin = f[s + l]['scale']; e = 1 + (g - 1) * .45; f[s + l]['scale'] = [skin[0] * e, skin[1], skin[2] * e]
        frames.append(f)
    spring(form, times, frames)
    series = {}
    for t, f in zip(times, frames):
        for b, d in f.items():
            for n, v in d.items(): series.setdefault(b, {}).setdefault(n, []).append((t, v))
    return series

def follow(form, name, c, loop):
    """clips whose timing is right already: only the loose things and the weight"""
    length = c['animation_length'] * 20; src = load(c); times = grid(length)
    cuts = sorted({round(t, 3) for d in src.values() for ch in d.values() for t in ch.t if t <= length})
    step = []
    for t in cuts:
        if not step or t - step[-1] > .3: step.append(t)
    times = sorted(set(times) | set(step)) if not loop else times
    frames = [{b: {n: list(ch.at(t)) for n, ch in d.items()} for b, d in src.items()} for t in times]
    squash = FEEL[form][3]
    if loop:
        turns = max(1, round(length / 27)) if name in ('idle', 'rev_idle', 'guard') else 2
        for t, f in zip(times, frames):
            k = math.sin(2 * math.pi * turns * t / length)
            amp = squash * (.32 if name in ('idle', 'rev_idle', 'guard') else .55)
            q = f.setdefault('hips', {}).get('scale', [1, 1, 1]); f['hips']['scale'] = [q[0] * (1 - amp * k * .5), q[1] * (1 + amp * k), q[2] * (1 - amp * k * .5)]
    elif name in ('land', 'hurt', 'parry', 'dash', 'dodge_left', 'dodge_right', 'dodge_forward', 'dodge_back'):
        for t, f in zip(times, frames):
            k = -math.exp(-t / 2) * math.cos(t * 1.3) * squash * 1.6 * min(1, (length - t) / 2) * min(1, t / .8)
            if name == 'dash': k = -k
            q = f.setdefault('hips', {}).get('scale', [1, 1, 1]); f['hips']['scale'] = [q[0] * (1 - k * .55), q[1] * (1 + k), q[2] * (1 - k * .55)]
    spring(form, times, frames, loop)
    series = {}
    for t, f in zip(times, frames):
        for b, d in f.items():
            for n, v in d.items(): series.setdefault(b, {}).setdefault(n, []).append((t, v))
    return series

BONES = {}; table = []
for form in range(50, 60):
    whole = json.load(open(f'{SRC}/luffy{form}.animation.json')); A = whole['animations']
    geo = json.load(open(f'{RES}/assets/denji/geo/luffy{form}.geo.json'))['minecraft:geometry'][0]['bones']
    BONES[form] = {b['name'] for b in geo}
    KEEPSCALE = {b for c in A.values() for b, d in c['bones'].items() if 'scale' in d}
    clips = {k[len(P):]: load(c) for k, c in A.items()}
    new = {}
    fight = dict(zip(('slash1', 'slash2', 'slash3', 'slash4', 'slash5', 'counter'), FIGHT[form].split()))
    for k, c in A.items():
        n = k[len(P):]; L = c['animation_length'] * 20
        if n in HIT:
            assert abs(L - LEN[n]) < .01, (form, n, L)
            pick = fight.get(n, n); s = clips[pick.lstrip('~')]; s = mirror(s) if pick[0] == '~' else s
            series = strike(form, n, s, SRCHIT[pick.lstrip('~')], clips[n], LEN[n], HIT[n], n in fight and pick != n)
        elif n in ('c_struck', 'c_held', 'c_flail', 'c_lie', 'c_choke', 'c_wrench', 'c_catch', 'c_deflect', 'c_recoil', 'c_roll', 'c_slip', 'c_kneel'): new[k] = c; continue
        else: series = follow(form, n, c, bool(c.get('loop')))
        new[k] = dict(c, bones=pack(series))
        # how far each limb goes, for the one who draws it
        if n in HIT or n in ('flurry', 'burst'):
            r = []
            for i, (j, h) in enumerate((('rightForearm', 'rightHand'), ('leftForearm', 'leftHand'), ('rightShin', 'rightFoot'), ('leftShin', 'leftFoot'))):
                span = range(len(series.get(h, {}).get('position', [])))
                pk = max([0] + [max(0, -series[j]['position'][q][1][1]) + max(0, -series[h]['position'][q][1][1]) for q in span if n not in HIT or abs(series[h]['position'][q][0] - HIT[n]) < 1.6]) if j in series and 'position' in series[j] else 0
                r.append(round(pk, 1))
            table.append((form, n, r))
    whole['animations'] = new
    json.dump(whole, open(OUT % form, 'w'), separators=(',', ':'), ensure_ascii=False)
    print(form, len(new), 'clips', os.path.getsize(OUT % form) // 1024, 'KB')
with open(REACH, 'w') as o:
    o.write('package dev.rev.denji;\n\nimport java.util.HashMap;\nimport java.util.Map;\n\n/** Written by tools/luffy_polish.py: how far, in model units, each clip lets a limb out at the moment it strikes. Right fist, left fist, right foot, left foot. */\nfinal class Reach {\n   private static final Map<String, float[]> ALL = new HashMap<>();\n\n   private Reach() {}\n\n   static float of(int form, String move, int limb) {\n      float[] a = ALL.get(form + "." + move);\n      return a == null ? 0 : a[limb];\n   }\n\n   /** the limb that does it, or -1 */\n   static int limb(int form, String move) {\n      float[] a = ALL.get(form + "." + move);\n      if (a == null) return -1;\n      int best = -1;\n      for (int i = 0; i < 4; i++) if (a[i] > 1 && (best < 0 || a[i] > a[best])) best = i;\n      return best;\n   }\n\n   private static void put(String k, double a, double b, double c, double d) { ALL.put(k, new float[]{(float)a, (float)b, (float)c, (float)d}); }\n\n   static {\n')
    for f, n, r in table: o.write(f'      put("{f}.{n}", {r[0]}, {r[1]}, {r[2]}, {r[3]});\n')
    o.write('   }\n}\n')
