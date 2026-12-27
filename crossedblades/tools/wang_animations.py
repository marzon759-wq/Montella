"""Wang Ling (forms 63 to 68). Six bodies that have nothing in common but the boy:
0 sealed      hands in his pockets; one finger, one tilt of the head, never a second movement
1 cracked     two fingers and a strip of paper; the left arm shakes, it holds something in
2 Jingke      a wooden sword that leaves the hand and comes back to it; long lines, a still left hand behind the back
3 unsealed    feet in the earth, hips first: fists, knees, heels, the whole weight every time
4 sword dao   he stands on a blade, the hand only points, the swords do the work
5 king        does not touch the ground; the hand opens, and the world does the rest
Keys are written with the right hand on +x and turned over when written (see mirror()). Contact ticks are the server's (Wang.java).
usage: wang_animations.py [0..5]"""
import json, os, sys, math
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import jin_engine as J, wang_motion as M
DIR = os.path.join(HERE, '../src/main/resources/assets/denji/animations/wang%d.animation.json')
D = dict; V = J.E.v
N = D(n=0, idle=None)
LEN = D(slash1=10, slash2=10, slash3=14, slash4=12, slash5=18, counter=16, smash=22, lunge=14, flurry=24, dash=14, wave=18, cross=22, burst=24, grip=14, signature=24, ultimate=40)

# a click is an exchange, not a tap: where two blows are written, the server strikes twice (Wang.second)
LONG = [D(slash1=14, slash2=14, slash4=16), D(slash1=14, slash2=14, slash4=16), D(slash2=14), D(slash1=14, slash2=14, slash3=18, slash4=16), D(slash2=14), D(slash1=14, slash2=14)]
BASE = D(LEN)
def flip(p):
    sw = D(ra='la', la='ra', rf='lf', lf='rf', rl='ll', ll='rl', rs='ls', ls='rs'); o = {}
    for k, v in p.items():
        v = V(v)
        if k in ('sw', 'os'): o[k] = v; continue
        o[sw.get(k, k)] = (-v[0], v[1], v[2]) if k in ('hipP', 'shift') else v if k in ('lift', 'grip') else (v[0], -v[1], -v[2])
    return o
def on(p, **k): return D(p, **k)
def turn(p, y, x=0, z=0, **k): return D(p, root=(x, y, z), **k)

# ------------------------------------------------------------------ legs
def split(d=.5, f='l'):
    """one leg forward, the other pushes; d how deep"""
    p = D(rl=(14 + 26 * d, 0, -7), rs=8 + 14 * d, ll=(-22 - 44 * d, 0, 7), ls=20 + 46 * d, hipP=(0, 0, -2 - 4 * d)); return p if f == 'l' else flip(p)
STAND = D(rl=(-3, 0, -5), rs=6, ll=(3, 0, 6), ls=6, hipP=(0, 0, 0))
EASY = D(rl=(2, 0, -4), rs=2, ll=(-9, 10, 9), ls=16, hipP=(.7, 0, 0), hipR=(0, 0, 2.5))
GATHER = D(rl=(-44, 0, -10), rs=80, ll=(-10, 0, 12), ls=56, hipP=(0, 0, 1.2))
WIDE = D(rl=(-22, 0, -28), rs=44, ll=(-22, 0, 28), ls=44, hipP=(0, 0, 0))
KNEE = D(rl=(18, 0, -8), rs=88, ll=(-84, 0, 12), ls=92, hipP=(0, 0, -2))
AIR = D(rl=(10, 0, -5), rs=34, ll=(-24, 0, 6), ls=52, hipP=(0, 0, 0))
HANG = D(rl=(8, 0, -4), rs=14, ll=(-6, 0, 5), ls=26, hipP=(0, 0, 0))

# ------------------------------------------------------------------ hands that rest
def pocket(p, which='rl'):
    q = D(p)
    if 'r' in which: q.update(ra=(17, 14, -13), rf=(-31, 0, 0))
    if 'l' in which: q.update(la=(17, -14, 13), lf=(-31, 0, 0))
    return q
def back(p): return D(p, la=(34, -40, 8), lf=(-52, 0, 0))                      # the left hand behind the back
def sign(p, up=0): return D(p, la=(-62 - up, 34, 6), lf=(-92, 0, 0))            # two fingers before the chest
FREE = D(la=(-14, 0, 14), lf=(-24, 0, 0))

# ------------------------------------------------------------------ blows of the right hand: windup, contact, follow through. '-' in front: the left one
def b(x, y, z=0, k=.8): return D(body=(x, y, z), head=(-x * .62, -y * .92, -z * .6))
BLOW = D(
    flick=(D(b(-2, -8), ra=(-58, 16, 4), rf=-86), D(b(2, 14), ra=(-84, 6, 0), rf=-6), D(b(1, 10), ra=(-78, 8, 0), rf=-22)),
    poke=(D(b(4, -26), ra=(-34, 10, -8), rf=-112), D(b(8, 30), ra=(-90, 2, 0), rf=-2), D(b(6, 24), ra=(-84, 6, 0), rf=-14)),
    tap=(D(b(0, 12), ra=(-50, 30, 10), rf=-100), D(b(3, -14), ra=(-80, -26, -8), rf=-24), D(b(2, -18), ra=(-70, -36, -20), rf=-28)),
    push=(D(b(6, -30), ra=(-20, 0, -26), rf=-118), D(b(12, 26), ra=(-86, 0, -6), rf=-8), D(b(14, 30), ra=(-82, 4, -4), rf=-12)),
    fist=(D(b(8, -46), ra=(22, 24, -18), rf=-124), D(b(20, 44), ra=(-92, 4, 0), rf=-2), D(b(28, 58), ra=(-74, 26, 8), rf=-34)),
    hook=(D(b(8, -62, 6), ra=(-34, -10, -86), rf=-84), D(b(14, 40, -6), ra=(-86, 36, -40), rf=-64), D(b(18, 78, -8), ra=(-74, 74, -14), rf=-78)),
    upper=(D(b(38, -34, 10), ra=(34, 0, -14), rf=-84), D(b(-12, 34, -6), ra=(-146, 4, -4), rf=-36), D(b(-22, 44, -8), ra=(-174, 6, -6), rf=-14)),
    over=(D(b(-26, -40, 4), ra=(-186, 0, -14), rf=-60), D(b(36, 30), ra=(-72, 6, 0), rf=-8), D(b(48, 36), ra=(-40, 14, 6), rf=-14)),
    elbow=(D(b(4, -54), ra=(-30, 0, -50), rf=-130), D(b(16, 56), ra=(-86, 60, -64), rf=-138), D(b(20, 72), ra=(-80, 74, -50), rf=-134)),
    lift=(D(b(22, 14), ra=(-10, 0, -12), rf=-20), D(b(-6, 8), ra=(-112, 0, -10), rf=-46), D(b(-12, 6), ra=(-140, 0, -14), rf=-44)),
    press=(D(b(-8, 0), ra=(-152, 0, -20), rf=-30), D(b(16, 6), ra=(-46, 0, -14), rf=-8), D(b(20, 8), ra=(-34, 0, -14), rf=-8)),
    fling=(D(b(4, 46), ra=(-64, 62, 20), rf=-96), D(b(8, -20), ra=(-90, -18, -20), rf=-8), D(b(10, -44), ra=(-82, -48, -50), rf=-12)),
    snap=(D(b(0, 4), ra=(-96, 20, 0), rf=-58), D(b(-3, 8), ra=(-102, 14, -2), rf=-46), D(b(-2, 6), ra=(-98, 14, -2), rf=-50)),
)
def blow(k, i, legs, other=None, **kw):
    m = k.startswith('-'); p = D(BLOW[k.lstrip('-')][i])
    if m: p = flip(p)
    o = D(other or {})
    for a in (('ra', 'rf') if m else ('la', 'lf')):
        if a in o: p[a] = o[a]
    if not o:
        rest = D(la=(-46, 10, 24), lf=-104) if i != 1 else D(la=(22, -6, 26), lf=-96)   # the other fist goes home as this one leaves
        p.update(flip(rest) if m else rest)
    q = D(legs); q.update(p); q.update(kw); return q
# kicks with the right leg
def kick(k, i, other=None, **kw):
    m = k.startswith('-'); g = D(ra=(-30, 0, -46), rf=-70, la=(-40, 0, 40), lf=-80)
    p = D(toe=(D(b(6, -8), rl=(6, 0, -4), rs=70, ll=(2, 0, 6), ls=14), D(b(-10, 10), rl=(-58, 0, -2), rs=10, ll=(4, 0, 6), ls=12), D(b(-12, 12), rl=(-72, 0, -2), rs=22, ll=(6, 0, 6), ls=12)),
          front=(D(b(-4, -16), rl=(-104, 0, 0), rs=124, ll=(4, 0, 8), ls=18), D(b(-22, 20), rl=(-94, 0, 0), rs=2, ll=(16, 0, 8), ls=14), D(b(-14, 24), rl=(-70, 0, 0), rs=34, ll=(12, 0, 8), ls=18)),
          round=(D(b(4, -44, -8), rl=(-50, 0, -50), rs=110, ll=(0, 0, 10), ls=22), D(b(-16, 30, 26), rl=(-84, 30, -34), rs=6, ll=(10, 0, 14), ls=14), D(b(-10, 60, 20), rl=(-76, 54, -20), rs=40, ll=(8, 0, 14), ls=20)),
          axe=(D(b(-20, 0), rl=(-168, 0, -4), rs=6, ll=(8, 0, 8), ls=12), D(b(30, 6), rl=(-60, 0, -4), rs=4, ll=(16, 0, 8), ls=40), D(b(36, 8), rl=(-40, 0, -4), rs=30, ll=(20, 0, 10), ls=54)),
          knee=(D(b(-10, -20), rl=(20, 0, -6), rs=60, ll=(-14, 0, 8), ls=30), D(b(12, 26), rl=(-112, 0, 0), rs=132, ll=(12, 0, 8), ls=10), D(b(8, 30), rl=(-96, 0, 0), rs=120, ll=(10, 0, 8), ls=14)))[k.lstrip('-')][i]
    q = D(g, hipP=(0, 0, 0)); q.update(p); q = flip(q) if m else q; q.update(other or {}); q.update(kw); return q

# kicks that turn the hips: chamber, contact, the leg on its way home
HK = D(
    low=(D(b(6, -34, -4), rl=(-34, 0, -34), rs=96, ll=(-6, 0, 8), ls=26, hipR=(0, -16, 0)), D(b(-6, 6, 12), rl=(-50, -12, -14), rs=6, ll=(-4, 0, 12), ls=30, hipR=(0, 50, 0)), D(b(2, 10, 8), rl=(-54, 2, -4), rs=56, ll=(-6, 0, 10), ls=30, hipR=(0, 56, 0))),
    high=(D(b(2, -30, -4), rl=(-76, 0, -40), rs=122, ll=(0, 0, 10), ls=16, hipR=(0, -10, 0)), D(b(-26, -8, 26), rl=(-108, -46, -8), rs=4, ll=(4, 0, 12), ls=8, hipR=(-6, 54, 6)), D(b(-14, 2, 16), rl=(-92, -18, -6), rs=88, ll=(0, 0, 12), ls=16, hipR=(0, 62, 4))),
    side=(D(b(4, 4, 0), rl=(-92, 0, -28), rs=128, ll=(-6, 0, 8), ls=26, hipR=(0, 36, 0)), D(b(-4, 0, 36), rl=(-4, 0, -88), rs=3, ll=(2, 0, 12), ls=12, hipR=(0, 98, 6)), D(b(2, 4, 16), rl=(-58, 0, -52), rs=104, ll=(-4, 0, 10), ls=24, hipR=(0, 60, 2))),
    heel=(D(b(18, 10), rl=(-60, 0, -8), rs=112, ll=(-10, 0, 8), ls=34, hipR=(6, 0, 0)), D(b(40, 0), rl=(52, 0, -6), rs=6, ll=(-34, 0, 8), ls=10, hipR=(34, 0, 0)), D(b(22, 0), rl=(-20, 0, -8), rs=96, ll=(-16, 0, 8), ls=30, hipR=(12, 0, 0))),
    rise=(D(b(10, -12), rl=(20, 0, -4), rs=60, ll=(-16, 0, 8), ls=44, hipR=(4, 0, 0)), D(b(-14, 8), rl=(-138, 0, -2), rs=4, ll=(14, 0, 8), ls=6, hipR=(-18, 0, 0)), D(b(-4, 8), rl=(-96, 0, -2), rs=70, ll=(6, 0, 8), ls=16, hipR=(-6, 0, 0))),
    knee=(D(b(-6, -24), rl=(24, 0, -6), rs=64, ll=(-14, 0, 8), ls=34, hipR=(0, -14, 0)), D(b(-14, 10), rl=(-108, 0, 0), rs=128, ll=(12, 0, 8), ls=4, hipR=(-10, 26, 0)), D(b(4, 12), rl=(-78, 0, 0), rs=104, ll=(4, 0, 8), ls=18, hipR=(0, 24, 0))),
)
SWING = (D(ra=(-34, 0, -40), rf=-86, la=(-50, 6, 26), lf=-96), D(ra=(26, 0, -44), rf=-46, la=(-64, 20, 20), lf=-108), D(ra=(-20, 0, -36), rf=-80, la=(-54, 10, 22), lf=-100))
def hk(k, i, arms=None, **kw):
    m = k.startswith('-'); p = D(HK[k.lstrip('-')][i]); p.update(SWING[i] if arms is None else {}); h = V(p['head']); p['head'] = (h[0], max(-78, h[1] - V(p['hipR'])[1] * .85), h[2]); p['hipP'] = (0, 0, 0); p = flip(p) if m else p; p.update(arms or {}); p.update(kw); return p
def toward(p, q, w):
    """part of the way from one pose to another"""
    o = D(p)
    for c in q:
        x, y = V(p.get(c, J.E.REST.get(c) or 0)), V(q[c]); o[c] = tuple(u + (v - u) * w for u, v in zip(x, y))
    return o
def weight(p, x=0, y=0, z=0): s = V(p.get('shift', (0, 0, 0))); return D(p, shift=(s[0] + x, s[1] + y, s[2] + z))

def string(name, beats, end=None, start=None, wrap=None, **kw):
    """one exchange: every blow is loaded out of the one before it. beats: (tick, load, contact, after). returns the pose the next exchange starts from"""
    L = LEN[name]; ks = [(0, D(start, root=(0, 0, 0)))] if start else []; was = 0
    for n, (t, w, h, f) in enumerate(beats):
        tw = t - max(1.5, min(3.2, (t - was) * .5)) if n else t * .48
        ks.append((tw, weight(w, 0, -.9, -1.5))); ks.append((t - .15, weight(h, 0, -.4, 1.9)))
        far = {c: tuple(a + (a - q) * (.05 if c in ('body', 'hipR') else 0) for a, q in zip(V(h[c]), V(w.get(c, h[c])))) for c in ('body', 'hipR') if c in h}
        ks.append((t + .9, weight(D(h, **far), 0, -.5, 2.3))); nx = beats[n + 1][0] if n + 1 < len(beats) else 99
        if nx - t > 4.6 or nx == 99: ks.append((t + min(2.5, (nx - t) * .42), weight(f, 0, -.4, 1.2)))
        was = t
    f = beats[-1][3]
    if end: ks.append((min(L - 2.2, was + 5), end))
    if L - was < 4: ks = [q for q in ks if q[0] < was + 1.2]; kw = D(home=False, **kw); ks.append((L, f))
    go(name, L, ks, wrap=wrap, **D(D(flap=1.4), **kw)); r = D(f); r['root'] = (0, 0, 0); return r

# ------------------------------------------------------------------ sword: where the hand is and where the point looks (right, up, forward)
def sw(p, hand, aim, **k): q = J.pose(D(p, **k), hand=hand, aim=aim); q.pop('sheath', None); return q
GRIP = D(sw=(78, 0, 0))
GONE = D(sw=(78, 0, 0))

def go(name, length, keys, wrap=None, home=True, air=False, **kw):
    g = N['idle']; ks = [(t, D(k)) for t, k in keys]
    if ks[0][0] > 0: ks.insert(0, (0, D(g)))
    if home and ks[-1][0] < length: ks.append((length, D(g, root=V(ks[-1][1].get('root', (0, 0, 0)))) if wrap else D(g)))
    for _, k in ks:
        k.setdefault('hipR', (0, 0, 0)); k.setdefault('root', (0, 0, 0)); k.setdefault('lift', (0, 0, 0)); k.setdefault('hipP', (0, 0, 0))
    if kw.get('loop'): J.clip(name, length, ks, wrap=wrap, air=air, **D(D(flap=1.), **kw)); return
    J.clip(name, length, M.compose(length, ks, air), wrap=wrap, air=True, **D(D(flap=1.), **kw))

def gait(name, length, run, arms, lean, bounce=1., small=1., lift=0):
    leg = [(-58, 22), (-36, 16), (-2, 18), (30, 26), (44, 62), (14, 112), (-38, 104), (-64, 58)] if run else [(-28, 6), (-18, 14), (-2, 8), (14, 8), (24, 22), (8, 52), (-16, 44), (-30, 16)]; ks = []
    for i in range(9):
        r, l = leg[i % 8], leg[(i + 4) % 8]; w = math.sin(i / 4 * math.pi)
        k = D(rl=(r[0] * small, 0, -3), rs=r[1] * small, ll=(l[0] * small, 0, 3), ls=l[1] * small, hipP=(0, 0, 0), hipR=(0, (5 if run else 3) * w * small, 1.4 * w), lift=lift + abs(math.sin(i / 4 * math.pi + .5)) * (2.2 if run else .4) * bounce)
        k.update(arms(w)); k['body'] = (lean, -(9 if run else 4) * w * small, -1.5 * w); k.setdefault('head', (-lean * .8, (9 if run else 4) * w * small, 0)); ks.append((i * length / 8, k))
    go(name, length, ks, home=False, loop=True, flap=1.5 if run else .6, wind=8 if run else 2)

def glide(name, length, pose, amp=1.5, sway=3):
    """carried by something that is not his legs"""
    ks = []
    for i in range(5):
        w = math.sin(i * math.pi / 2); y = V(pose['body']); ks.append((i * length / 4, D(pose, lift=V(pose.get('lift', 0))[0] + amp * .4 * w, body=(y[0] + w, y[1] + sway * .4 * w, y[2] + sway * w))))
    go(name, length, ks, home=False, loop=True, air=True, flap=1.7, wind=12)

def breathe(names, g, deep=1.6, sway=1.2, look=5, lift=0., arm=1.5, air=False):
    N['idle'] = g
    for n, l in names:
        ks = []
        for i in range(9):
            q = i / 8; w = math.sin(q * 2 * math.pi); s = math.sin(q * 2 * math.pi + 1.1); by, h, r, a = V(g['body']), V(g['head']), V(g['ra']), V(g['la'])
            ks.append((q * l, D(g, body=(by[0] + deep * w, by[1] + sway * s, by[2]), head=(h[0] - deep * .6 * w + (2 if .3 < q < .7 else 0), h[1] + look * math.sin(q * 2 * math.pi + 2.2), h[2] + sway * s * .5), ra=(r[0] + arm * w, r[1], r[2] - arm * .4 * w), la=(a[0] + arm * s, a[1], a[2] + arm * .4 * w), lift=V(g.get('lift', 0))[0] + lift * w)))
        go(n, l, ks, home=False, loop=True, flap=.45, air=air, wind=1.5)

def body(run, walk, lean, pose, light=False, float_=None):
    """what every form needs, each in its own manner: run and walk are arm swings, pose() finishes a key with the hands of the form"""
    if run: gait('rev_run', 8, True, run, lean); gait('run', 10, True, run, lean)
    if walk: gait('rev_walk', 13, False, walk, 3); gait('walk', 14, False, walk, 3)
    leap = pose(D(rl=(-70, 0, -8), rs=96, ll=(18, 0, 8), ls=40, **b(14, 8)))
    if light: leap = pose(D(HANG, **b(-4, 6)))
    for a in ('rev_jump', 'jump'): go(a, 18, [(0, D(N['idle'])), (3, D(leap, lift=1)), (9, pose(D(leap, rl=(-50, 0, -8), rs=80, ll=(-20, 0, 8), ls=60, **b(18, -6)) if not light else D(HANG, **b(4, -4)))), (18, pose(D(rl=(-24, 0, -8), rs=38, ll=(-8, 0, 8), ls=34, **b(12, 0)) if not light else D(HANG, **b(6, 0))))], home=False, air=True, flap=2.)
    fl = float_ or pose(D(rl=(-16, 0, -10), rs=44, ll=(10, 0, 10), ls=38, **b(10, 4)))
    ks = [(0, fl), (8, D(fl, body=(V(fl['body'])[0] + 5, V(fl['body'])[1] - 6, 3), rl=(V(fl['rl'])[0] - 8, 0, -10), ll=(V(fl['ll'])[0] + 8, 0, 10))), (16, fl)]; go('rev_float', 16, ks, home=False, loop=True, air=True, flap=2.6, wind=16)
    go('land', 7, [(0, pose(D(GATHER, **b(18 if light else 26, 0)))), (2, pose(D(KNEE if not light else GATHER, **b(22 if light else 36, 0))))], flap=1.4)
    go('land2', 14, [(0, pose(D(KNEE, **b(44, 10)))), (2.5, pose(D(KNEE, **b(56, 14), hipP=(0, 0, -3)))), (6, pose(D(KNEE, **b(48, 8)))), (10, pose(D(split(.3), **b(14, 0))))], flap=2.)
    # three ways to be hit, and one to be thrown
    go('hurt', 8, [(1.2, pose(D(split(.2, 'r'), **b(-16, 24, 8)))), (3.6, pose(D(GATHER, **b(14, 12))))], flap=1.3)
    go('hurt2', 8, [(1.2, pose(D(split(.3), body=(4, -40, -12), head=(6, -34, -10)))), (4, pose(D(STAND, body=(8, -20, -4), head=(4, -10, -4))))], flap=1.3)
    go('hurt3', 8, [(1.5, D(GATHER, body=(46, 0, 0), head=(-10, 0, 0), ra=(-40, 30, 0), rf=-100, la=(-40, -30, 0), lf=-100, sw=N['idle'].get('sw', (78, 0, 0)))), (4.4, D(GATHER, body=(34, 4, 0), head=(-14, 0, 0), ra=(-30, 30, 0), rf=-100, la=(-30, -30, 0), lf=-100, sw=N['idle'].get('sw', (78, 0, 0))))], flap=1.4)
    t = D(rl=(-50, 0, -14), rs=70, ll=(-10, 0, 16), ls=50, body=(-22, 0, 10), head=(20, 0, 0), ra=(-120, 0, -50), rf=-30, la=(-100, 0, 60), lf=-40, sw=N['idle'].get('sw', (78, 0, 0)))
    go('tumble', 14, [(0, turn(t, 0, 0)), (3.5, turn(D(t, body=(10, 20, 0)), 20, -90)), (7, turn(t, 0, -180)), (10.5, turn(D(t, body=(10, -20, 0)), -20, -270)), (14, turn(t, 0, -360))], home=False, air=True, loop=True, flap=2.8)

def dodges(kind, pose):
    if kind == 'tilt':      # the blow passes where the head was
        go('dodge_left', 10, [(1.4, pose(D(EASY, body=(4, 10, 16), head=(0, -8, 26)))), (5.5, pose(D(EASY, body=(3, 8, 14), head=(0, -6, 22)))), (8, pose(D(EASY, body=(1, 2, 3), head=(0, 0, 4))))], flap=.9)
        go('dodge_right', 10, [(1.4, pose(D(EASY, body=(4, -10, -16), head=(0, 8, -26)))), (5.5, pose(D(EASY, body=(3, -8, -14), head=(0, 6, -22)))), (8, pose(D(EASY, body=(1, -2, -3), head=(0, 0, -4))))], flap=.9)
        go('dodge_back', 10, [(1.4, pose(D(split(.1), body=(-26, 0, 0), head=(-6, 0, 0)))), (5.5, pose(D(split(.1), body=(-22, 0, 0), head=(2, 0, 0))))], flap=1.)
        go('dodge_forward', 10, [(1.4, pose(D(split(.3), body=(34, 14, 0), head=(-20, -10, 0)))), (5.5, pose(D(split(.3, 'r'), body=(26, -10, 0), head=(-18, 8, 0))))], flap=1.)
    elif kind == 'spin':
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(2, pose(D(GATHER, **b(16, 30 * s, 10 * s)))), (6, turn(pose(D(split(.2), **b(12, 10 * s))), 220 * s)), (8.4, turn(pose(D(GATHER, **b(14, 0))), 360 * s))], wrap=8.4, flap=1.7)
        go('dodge_back', 10, [(2, pose(D(split(.4), **b(-20, 10)))), (6, pose(D(split(.6, 'r'), **b(18, -14))))], flap=1.6); go('dodge_forward', 10, [(2, pose(D(split(.7), **b(40, 20)))), (6, pose(D(split(.5, 'r'), **b(28, -20))))], flap=1.6)
    elif kind == 'roll':
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(1.4, pose(D(WIDE, **b(26, 10 * s, 24 * s)))), (4.5, pose(D(WIDE, **b(44, -30 * s, 30 * s), hipP=(0, 0, 0)))), (7, pose(D(split(.4), **b(24, -34 * s))))], flap=1.6)
        go('dodge_back', 10, [(1, pose(D(GATHER, **b(20, 0)))), (5, turn(D(rl=(-70, 0, -8), rs=100, ll=(-60, 0, 8), ls=100, body=(24, 0, 0), ra=(-60, 0, -50), la=(-60, 0, 50), lift=9), 0, -190)), (8, turn(pose(D(GATHER, **b(34, 0))), 0, -360))], wrap=8, flap=1.9)
        go('dodge_forward', 10, [(1.5, pose(D(split(.8), **b(50, 20)))), (5, pose(D(split(.9, 'r'), **b(56, -20)))), (7.5, pose(D(GATHER, **b(30, 0))))], flap=1.8)
    else:                   # carried aside, upright, not a step
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(2, pose(D(HANG, body=(4, 20 * s, 22 * s), head=(0, -14 * s, -10 * s), lift=3))), (6.5, pose(D(HANG, body=(4, 10 * s, 12 * s), head=(0, -8 * s, -6 * s), lift=3)))], air=True, flap=1.9)
        go('dodge_back', 10, [(2, pose(D(HANG, body=(-18, 0, 0), head=(12, 0, 0), lift=3))), (6.5, pose(D(HANG, body=(-10, 0, 0), head=(8, 0, 0), lift=3)))], air=True, flap=1.9)
        go('dodge_forward', 10, [(2, pose(D(HANG, body=(34, 0, 0), head=(-22, 0, 0), lift=3))), (6.5, pose(D(HANG, body=(20, 0, 0), head=(-14, 0, 0), lift=3)))], air=True, flap=1.9)

def combo(*c):
    """each blow leaves from where the last one ended. c: (name, contact, windup, hit, follow[, extra keys])"""
    last = None
    for name, t, w, h, f, *more in c:
        ks = [] if last is None else [(0, D(last, root=(0, 0, 0)))]
        ks += [(t * .52, w), (t - .6, D(w, body=tuple(x + (y - x) * .35 for x, y in zip(V(w['body']), V(h['body'])))) if t > 6 else D(h, **{k: w[k] for k in ('rf', 'lf') if k in w})), (t, h), (t + 2.2, f)]
        if more: ks = more[0](ks)
        L = LEN[name]; ks = [k for k in ks if k[0] < L]
        if t + 5.5 < L: ks.append((min(L - 1.6, t + 4.6), D(f, body=tuple(x * .8 for x in V(f['body'])))))
        go(name, L, ks, flap=1.35); last = D(f)

# ================================================================== 0 sealed: "it is late, I would like to go home"
def sealed():
    pk = lambda p: pocket(p); one = lambda p: pocket(p, 'l'); L = D(la=(17, -14, 13), lf=-31)
    breathe((('rev_idle', 50), ('idle', 60)), pocket(D(EASY, body=(2, -4, -1.5), head=(5, 6, 3))), deep=1., sway=.8, look=7, arm=.5)
    body(lambda w: pocket({}), lambda w: pocket({}), 12, pk); dodges('tilt', pk)
    F = lambda k, i, legs=EASY, **kw: blow(k, i, legs, L, **kw)
    go('guard', 32, [(0, F('poke', 1, STAND)), (8, D(F('poke', 1, STAND), body=(7, 28, 0))), (16, F('poke', 1, STAND)), (24, D(F('poke', 1, STAND), body=(9, 31, 0))), (32, F('poke', 1, STAND))], home=False, loop=True, flap=.5)
    go('parry', 8, [(0, F('poke', 1, STAND)), (1.6, F('poke', 0, STAND)), (3.2, F('tap', 1, STAND))], flap=1.1)
    PK = pocket({}); KP = lambda k, i, **kw: hk(k, i, PK, **kw); EZ = D(EASY, body=(3, 6, 0), head=(1, -4, 0))
    e = string('slash1', [(4, F('flick', 0), F('flick', 1), toward(F('flick', 1), pk(EZ), .5)), (8, KP('side', 0), KP('side', 1), KP('side', 2))], pk(EZ))
    # the foot does not touch the ground between the two
    e = string('slash2', [(4, KP('low', 0), KP('low', 1), KP('low', 2)), (8, KP('high', 0), KP('high', 1), KP('high', 2))], pk(EZ), e)
    e = string('slash3', [(7, turn(KP('-heel', 0), 112), turn(KP('-heel', 1), 184), turn(KP('-heel', 2), 236))], turn(pk(EZ), 360), e, wrap=12)
    e = string('slash4', [(5, KP('knee', 0), KP('knee', 1), KP('knee', 2)), (9, KP('-rise', 0), KP('-rise', 1), KP('-rise', 2))], pk(EZ), e)
    string('slash5', [(9, D(F('flick', 0, split(.15, 'r')), ra=(-86, 14, 0), rf=-74, body=(-2, -22, 0), head=(0, 20, 0)), D(F('flick', 1, split(.35, 'r')), ra=(-98, 6, 0), rf=-4, body=(5, 26, 0), head=(-2, -22, 0)), D(F('flick', 2, split(.3, 'r')), ra=(-94, 8, 0), rf=-14))], pk(EZ), e)
    go('counter', 16, [(2.5, pk(D(EASY, body=(6, 24, 14), head=(0, -18, 24)))), (5, D(F('push', 0, split(.2, 'r')), body=(4, 46, 6))), (7, F('push', 1, split(.4, 'r'))), (10, F('push', 2, split(.4, 'r')))], flap=1.2)
    go('dash', 14, [(2, pk(D(split(.3), **b(8, 4)))), (4, pk(D(split(.2, 'r'), **b(3, -4)))), (8, pk(D(split(.25), **b(3, 3)))), (11, pk(D(STAND, **b(2, 0))))], flap=1.8)
    go('wave', 18, [(4, F('flick', 0, STAND)), (7.8, D(F('flick', 0, STAND), rf=-96, body=(-4, -12, 0))), (9, D(F('flick', 1, STAND), ra=(-92, 2, 0), rf=-2)), (10.4, D(F('flick', 1, STAND), ra=(-104, 2, 0), rf=-22, body=(-4, 10, 0))), (13.5, F('flick', 2, STAND))], flap=1.5)
    hold = D(F('snap', 1, STAND), ra=(-90, 10, 0), rf=-30)
    go('cross', 22, [(3, D(F('snap', 0, STAND), body=(-6, -6, 8), head=(2, 4, 12))), (7, hold), (10.5, D(hold, body=(0, 10, 0))), (13, D(F('fling', 1, split(.2, 'r')), ra=(-60, -30, -40), rf=-50, body=(8, -34, -10))), (16, D(F('press', 2, split(.2, 'r')), body=(10, -30, -6)))], flap=1.3)
    go('burst', 24, [(3, pk(D(EASY, body=(-3, -4, 0), head=(-10, 4, 0)))), (6, pk(D(STAND, body=(4, 0, 0), head=(8, 0, 0)))), (12, pk(D(STAND, body=(2, 0, 0), head=(10, 0, 0)))), (19, pk(D(STAND, body=(4, 0, 0), head=(6, 0, 0))))], flap=1.9, wind=14)
    go('grip', 14, [(3, D(F('poke', 1, EASY), ra=(-88, 0, 0), rf=-10)), (6, D(F('snap', 1, EASY), ra=(-70, 8, 0), rf=-92, body=(-4, -10, 0))), (10, D(F('snap', 1, EASY), ra=(-66, 8, 0), rf=-100, body=(-3, -8, 0)))], flap=1.1)
    go('smash', 22, [(5, pk(kick('toe', 0, body=(-3, 0, 0)))), (10, pk(D(b(-6, 0), rl=(-52, 0, -4), rs=66, ll=(3, 0, 6), ls=8))), (12.4, pk(D(b(-4, 0), rl=(-40, 0, -4), rs=40, ll=(3, 0, 6), ls=8))), (13, pk(D(STAND, body=(6, 0, 0), head=(6, 0, 0)))), (17, pk(D(STAND, body=(3, 0, 0), head=(5, 0, 0))))], flap=1.3)
    go('lunge', 14, [(2, pk(D(split(.2), **b(6, 6)))), (4.4, D(F('tap', 0, STAND), body=(0, -6, 0))), (6, D(F('poke', 1, STAND), ra=(-84, -4, -6), rf=-20)), (9.5, D(F('poke', 2, STAND), ra=(-80, -4, -6), rf=-30, head=(4, -14, 8)))], flap=1.3)
    pt = lambda i, x=-90, y=2: D(F('poke', i, split(.12, 'r')), **(D(ra=(x, y, 0)) if i else {}))
    string('flurry', [(4, pt(0), pt(1), pt(2)), (7, KP('low', 0), KP('low', 1), KP('low', 2)), (10, pt(0), pt(1, -104, -4), pt(2)), (13, KP('high', 0), KP('high', 1), KP('high', 2)), (16, pt(0), pt(1, -82, 8), pt(2)), (21, F('snap', 0, EASY), F('snap', 1, EASY), D(F('snap', 1, EASY), body=(-3, 12, 0)))], None, flap=1.2)
    st = D(F('poke', 1, STAND), ra=(-92, 0, 0), rf=-3, body=(2, 22, 0)); go('signature', 24, [(2, st), (10, D(st, body=(3, 24, 0))), (18, st), (20, D(F('flick', 0, STAND), rf=-90)), (21, F('flick', 1, STAND))], flap=.8, wind=6)
    up = D(F('press', 0, STAND), ra=(-170, 0, -8), rf=-8, body=(-8, 0, 0), head=(-14, 0, 0))
    go('ultimate', 40, [(5, D(F('snap', 0, STAND), body=(-2, 0, 0))), (11, up), (23, D(up, ra=(-176, 0, -8), body=(-10, 0, 0))), (26, D(up, ra=(-150, 0, -8))), (28, D(F('press', 1, STAND), ra=(-30, 0, -10), rf=-6, body=(14, 0, 0), head=(4, 0, 0))), (34, D(F('press', 2, STAND), ra=(-24, 0, -10), rf=-10, body=(10, 0, 0)))], flap=1.6, wind=8)
    # The last lesson. a touch; catch him before he has arrived; up; one finger down; home
    sky = D(HANG, lift=2)
    go('execution', 92, [(4, pk(D(split(.1), **b(3, 0)))), (6.5, F('push', 0, STAND)), (8, D(F('poke', 1, STAND), rf=-10, ra=(-78, 0, 0))), (11, F('flick', 2, EASY)), (13.5, pk(D(EASY, body=(2, 0, 0), head=(4, 0, 0)))), (15, pk(D(STAND, body=(0, 150, 0), head=(0, 20, 0)))),
                         (18, D(F('push', 0, STAND), body=(0, -14, 0))), (20, D(F('push', 1, split(.2, 'r')), body=(6, 24, 0))), (26, D(F('push', 1, split(.2, 'r')), body=(5, 22, 0), ra=(-82, 0, -6), rf=-20)), (27, D(F('lift', 0, GATHER))), (28.5, F('lift', 1, STAND)), (31, D(F('lift', 2, STAND), head=(-30, 0, 0))), (35, pk(D(STAND, body=(-4, 0, 0), head=(-34, 0, 0)))),
                         (37, D(F('press', 0, sky), body=(0, 0, 0))), (43, D(F('press', 0, sky), ra=(-168, 0, -8), rf=-70)), (45, D(F('press', 0, sky), ra=(-150, 0, -8), rf=-90)), (46, D(F('press', 1, sky), ra=(-58, 0, -4), rf=-3, body=(26, 0, 0), head=(6, 0, 0))), (52, D(F('press', 2, sky), ra=(-50, 0, -4), rf=-10, body=(20, 0, 0), head=(10, 0, 0))), (58, pk(D(sky, body=(4, 0, 0), head=(16, 0, 0)))), (66, pk(D(GATHER, body=(10, 0, 0), head=(6, 0, 0)))), (70, pk(D(STAND, body=(2, 0, 0), head=(8, 0, 0)))), (80, pk(D(EASY, body=(2, -8, 0), head=(4, -30, 4))))], flap=1.2)

# ================================================================== 1 the seal cracks: paper, two fingers, an arm that shakes
def cracked():
    R = D(ra=(-52, 26, -4), rf=-104); S = lambda p: D(D(p), la=(6, 6, 20), lf=-40, **{k: v for k, v in R.items() if k not in p})
    breathe((('rev_idle', 50), ('idle', 60)), D(D(split(.05, 'r'), hipP=(0, 0, 0)), body=(5, 18, 2), head=(2, -14, -4), ra=(-58, 34, -2), rf=-108, la=(4, 4, 20), lf=-34), deep=1.8, sway=1.4, look=4, arm=1.2)
    arm = lambda w: D(ra=(-50 + 5 * w, 30, -4), rf=-100, la=(40 - 6 * w, 4, 24), lf=-26); body(arm, arm, 26, S); dodges('spin', S)
    A = lambda k, i, legs=split(.3), **kw: blow(k, i, legs, D(la=(20, 0, 34), lf=-50, ra=(-40, 30, 0), rf=-104), **kw)
    w1 = D(split(.15), body=(4, 0, 0), head=(0, 0, 0), ra=(-84, 8, 4), rf=-20, la=(-84, -8, -4), lf=-20)
    go('guard', 32, [(0, w1), (8, D(w1, body=(6, 0, 0))), (16, w1), (24, D(w1, body=(3, 0, 0))), (32, w1)], home=False, loop=True, flap=.9, shake=.5)
    go('parry', 8, [(0, w1), (1.5, D(w1, ra=(-60, 20, 4), rf=-80, la=(-60, -20, -4), lf=-80)), (3, D(w1, body=(12, 0, 0)))], flap=1.3)
    PALM = D(ra=(-62, 24, 2), rf=-62, la=(-46, -20, 0), lf=-84); G = D(split(.3), body=(6, 10, 0), head=(-2, -8, 0), **PALM); K = lambda k, i, **kw: hk(k, i, PALM, **kw)
    e = string('slash1', [(4, A('-push', 0, split(.2)), A('-push', 1, split(.5)), A('-push', 2, split(.45))), (8, A('push', 0, split(.4, 'r')), A('push', 1, split(.8, 'r')), A('push', 2, split(.7, 'r')))], flip(G))
    e = string('slash2', [(4, K('-low', 0), K('-low', 1), K('-low', 2)), (8, blow('elbow', 0, split(.3)), blow('elbow', 1, split(.6)), blow('elbow', 2, split(.55)))], G, e)
    # a full turn; the paper leaves the hand out of the kick
    fl = D(ra=(-88, -30, -50), rf=-10, la=(-88, 30, 50), lf=-10)
    e = string('slash3', [(7, turn(hk('high', 0, PALM), 250), turn(hk('high', 1, fl), 352), turn(hk('high', 2, PALM), 366))], turn(G, 360), e, wrap=11)
    e = string('slash4', [(5, K('-knee', 0), K('-knee', 1), K('-knee', 2)), (9, D(GATHER, body=(26, 0, 0), head=(-14, 0, 0), ra=(-14, 0, -16), rf=-50, la=(-14, 0, 16), lf=-50), D(split(.2), body=(-10, 0, 0), head=(2, 0, 0), ra=(-128, 6, -8), rf=-26, la=(-128, -6, 8), lf=-26, lift=1.4), D(split(.15), body=(-14, 0, 0), head=(-4, 0, 0), ra=(-146, 2, -12), rf=-24, la=(-146, -2, 12), lf=-24, lift=1))], None, e)
    string('slash5', [(9, D(split(.1), body=(-10, 0, 0), head=(6, 0, 0), ra=(-40, 10, -34), rf=-124, la=(-40, -10, 34), lf=-124), D(split(.9), body=(18, 0, 0), head=(-10, 0, 0), ra=(-90, 14, 2), rf=-8, la=(-90, -14, -2), lf=-8), D(split(.8), body=(20, 0, 0), head=(-12, 0, 0), ra=(-84, 20, 4), rf=-22, la=(-84, -20, -4), lf=-22))], G, e)
    go('counter', 16, [(3, w1), (5, D(w1, ra=(-50, 20, 4), rf=-100, la=(-50, -20, -4), lf=-100, body=(-6, 0, 0))), (7, D(split(.6), body=(20, 0, 0), head=(-12, 0, 0), ra=(-92, 4, 0), rf=-4, la=(-92, -4, 0), lf=-4)), (10, D(split(.6), body=(22, 0, 0), head=(-14, 0, 0), ra=(-88, 6, 0), rf=-14, la=(-88, -6, 0), lf=-14))], flap=1.4)
    go('dash', 14, [(2.4, D(A('snap', 0, GATHER), body=(18, 0, 0))), (4, S(D(split(.2), **b(-6, -20)))), (7.5, A('fling', 2, split(.4, 'r')))], flap=1.9)
    go('wave', 18, [(4, A('snap', 0, STAND)), (7.6, D(A('poke', 0, split(.2)), body=(0, -34, 0))), (9, A('push', 1, split(.6))), (12.5, D(A('push', 2, split(.6)), body=(16, 34, 0)))], flap=1.5)
    X = D(split(.3), body=(-6, 0, 0), head=(4, 0, 0), ra=(-140, 30, 30), rf=-30, la=(-140, -30, -30), lf=-30)
    go('cross', 22, [(3.5, D(X, ra=(-60, -30, -50), la=(-60, 30, 50))), (7, D(split(.4), body=(14, 0, 0), head=(-8, 0, 0), ra=(-70, 46, 20), rf=-40, la=(-70, -46, -20), lf=-40)), (10.5, D(split(.4), body=(10, 0, 0), head=(-6, 0, 0), ra=(-74, 40, 20), rf=-50, la=(-74, -40, -20), lf=-50)), (13, D(split(.2, 'r'), body=(-14, 0, 0), head=(10, 0, 0), ra=(-40, -40, -60), rf=-80, la=(-40, 40, 60), lf=-80)), (17, D(split(.2, 'r'), body=(-10, 0, 0), head=(8, 0, 0), ra=(-30, -40, -56), rf=-80, la=(-30, 40, 56), lf=-80))], flap=1.4)
    pray = D(WIDE, body=(6, 0, 0), head=(6, 0, 0), ra=(-66, 30, 8), rf=-84, la=(-66, -30, -8), lf=-84); down = D(KNEE, body=(48, 0, 0), head=(-26, 0, 0), ra=(-60, 10, 0), rf=-6, la=(-60, -10, 0), lf=-6)
    go('burst', 24, [(3.5, pray), (6, down), (11, D(down, body=(46, 0, 0))), (13, D(WIDE, body=(4, 0, 0), head=(0, 0, 0), ra=(-120, -10, -30), rf=-40, la=(-120, 10, 30), lf=-40)), (18, D(WIDE, body=(-6, 0, 0), head=(4, 0, 0), ra=(-150, -10, -26), rf=-30, la=(-150, 10, 26), lf=-30))], flap=1.8, wind=10)
    go('grip', 14, [(3, A('fling', 0, split(.1, 'r'))), (6, A('fling', 1, split(.4, 'r'))), (9.5, D(A('snap', 0, split(.3)), body=(-12, -30, 0), ra=(-40, 0, -30), rf=-110))], flap=1.3)
    go('smash', 22, [(5, D(pray, ra=(-120, 20, 6), la=(-120, -20, -6), body=(-8, 0, 0))), (10, D(WIDE, body=(-18, 0, 0), head=(4, 0, 0), ra=(-178, 8, 4), rf=-16, la=(-178, -8, -4), lf=-16)), (13, D(KNEE, body=(40, 0, 0), head=(-20, 0, 0), ra=(-70, 10, 0), rf=-6, la=(-70, -10, 0), lf=-6)), (17, D(KNEE, body=(36, 0, 0), head=(-18, 0, 0), ra=(-66, 10, 0), rf=-8, la=(-66, -10, 0), lf=-8))], flap=1.5)
    sh = D(split(.9), body=(30, -66, 14), head=(-10, 60, -6), la=(10, 0, 26), lf=-110, ra=(20, 0, -30), rf=-60)
    go('lunge', 14, [(2.5, S(D(GATHER, **b(18, 40)))), (4.6, D(sh, body=(24, -30, 8))), (6, sh), (9, D(sh, body=(28, -72, 12)))], flap=1.7, shake=1.)
    fl = []
    for i, t in enumerate((4, 7, 10, 13, 16, 19)): k = 'fling' if i % 2 == 0 else '-fling'; fl += [(t - 1.6, A(k, 0, split(.2, 'l' if i % 2 else 'r'))), (t, A(k, 1, split(.35, 'l' if i % 2 else 'r')))]
    go('flurry', 24, fl + [(21, A('-fling', 2, split(.35)))], flap=1.5)
    mir = D(w1, ra=(-92, -4, -10), la=(-92, 4, 10), body=(2, 0, 0)); go('signature', 24, [(3, mir), (12, D(mir, body=(5, 0, 0))), (20, mir)], flap=1.2, wind=8, shake=.6)
    go('ultimate', 40, [(5, pray), (12, D(X, body=(-12, 0, 0))), (14, D(split(.4), body=(18, 0, 0), head=(-10, 0, 0), ra=(-88, 20, 4), rf=-8, la=(-88, -20, -4), lf=-8)), (24, D(split(.4), body=(12, 0, 0), head=(-6, 0, 0), ra=(-84, 26, 4), rf=-20, la=(-84, -26, -4), lf=-20)), (28, D(split(.3), body=(6, 0, 0), head=(-2, 0, 0), ra=(-70, 36, 8), rf=-84, la=(-70, -36, -8), lf=-84)), (35, pray)], flap=1.6, wind=8, shake=.5)
    ks = [(2.5, S(D(GATHER, **b(10, 0))))]
    for i in range(8): t = 6 + i * 4; k = ('fling', '-fling', 'push', '-push')[i % 4]; ks += [(t - 1.8, A(k, 0, split(.2, 'lr'[i % 2]))), (t, A(k, 1, split(.4, 'lr'[i % 2])))]
    go('execution', 96, ks + [(38, S(D(STAND, **b(4, -8)))), (43, S(D(split(.2), **b(2, 6)))), (47.5, D(A('push', 0, split(.2)), ra=(-130, 0, -20), rf=-70)), (50, D(A('push', 1, split(.4)), ra=(-108, 2, 0), rf=-6)), (54, D(A('push', 2, split(.4)), ra=(-104, 2, 0))), (58, D(pray, body=(-4, 0, 0))), (66, D(pray, body=(-8, 0, 0), head=(-14, 0, 0), ra=(-86, 28, 8), la=(-86, -28, -8))), (71, D(X, body=(-10, 0, 0))), (72, D(split(.3), body=(14, 0, 0), head=(-6, 0, 0), ra=(-78, 40, 16), rf=-60, la=(-78, -40, -16), lf=-60)), (80, D(split(.2), body=(8, 0, 0), head=(2, 0, 0), ra=(-60, 34, 10), rf=-90, la=(-60, -34, -10), lf=-90)), (88, S(D(STAND, **b(4, 10))))], flap=1.3, shake=.3)

# ================================================================== 2 Jingke: the wooden sword
def jingke():
    B = back; low = lambda p: sw(B(p), (6.2, 13.5, 4.5), (.28, -.42, 1))
    breathe((('rev_idle', 50), ('idle', 60)), low(D(split(.05), hipP=(0, 0, 0), body=(1, 14, 0), head=(2, -12, 0))), deep=1.3, sway=1., look=5, arm=.8)
    trail = lambda p: sw(B(p), (7.4, 14, -4.5), (.35, -.10, -1))
    T = trail(D(**b(30, 14))); body(lambda w: D(ra=T['ra'], rf=T['rf'], sw=T['sw'], la=(34, -40, 8), lf=-52), lambda w: D(ra=N['idle']['ra'], rf=N['idle']['rf'], sw=N['idle']['sw'], la=(34, -40, 8), lf=-52), 30, low); dodges('spin', low)
    cut = lambda legs, by, hand, aim, x=8, z=0, **k: sw(B(D(legs, **b(x, by, z), **k)), hand, aim)
    # over the shoulder, across, out: right to left (H), left to right (G), up (U), down (O), point (T)
    Hw = cut(split(.1, 'r'), -52, (9, 24, -3), (.8, .4, -.7), 2); Hh = cut(split(.6), 24, (1, 22, 13), (-.25, .02, 1), 14); Hf = cut(split(.6), 62, (-7, 18, 6), (-1, -.15, .2), 18)
    Gw = cut(split(.2), 58, (-6, 18, 4), (-1, .1, -.5), 10); Gh = cut(split(.6, 'r'), 0, (2, 21, 13), (.2, .1, 1), 10); Gf = cut(split(.6, 'r'), -48, (10, 23, 4), (1, .3, .1), 6)
    Uw = cut(GATHER, 30, (-3, 11, 5), (-.6, -.7, .2), 34); Uh = cut(split(.3), -6, (3, 25, 13), (.1, .35, 1), 4); Uf = cut(split(.2), -36, (7, 36, 3), (.4, 1, .1), -18, lift=1)
    Ow = cut(split(.2), -12, (3, 37, -2), (.1, .9, -.7), -20); Oh = cut(split(.7), 14, (1, 20, 13), (0, -.05, 1), 30); Of = cut(split(.8), 20, (.4, 11, 11), (0, -.42, 1), 44)
    Tw = cut(split(.1, 'r'), -56, (7, 21, -4), (-.1, .02, 1), 6); Th = cut(split(.95), 46, (1.6, 23, 14.5), (0, 0, 1), 20); Tf = cut(split(.85), 38, (2, 22, 13), (0, .04, 1), 18)
    gd = sw(D(split(.2), **b(4, -14), la=(-70, 30, 10), lf=-80), (4, 23, 9), (-.95, .5, .15))
    go('guard', 32, [(0, gd), (8, D(gd, body=(6, -14, 0))), (16, gd), (24, D(gd, body=(3, -14, 0))), (32, gd)], home=False, loop=True, flap=.5)
    go('parry', 8, [(0, gd), (1.4, D(gd, body=(-4, -10, 0))), (3, Gf)], flap=1.3)
    point = lambda legs, y=0, **k: D(low(D(legs, **b(4, y))), la=(-90, -6, 0), lf=-4, **k)
    carry = lambda k, i, base, **kw: D(hk(k, i, D(ra=base['ra'], rf=base['rf'], la=(-30, -30, 30), lf=-80)), sw=base['sw'], **kw)
    e = string('slash1', [(4, Hw, Hh, Hf)], None)
    e = string('slash2', [(4, Gw, Gh, Gf), (8, carry('-side', 0, Gf), carry('-side', 1, Gf), carry('-side', 2, Gf))], gd, e)
    e = string('slash3', [(7, D(Hw), cut(split(.5), 40, (0, 22, 13), (0, .05, 1), 14), D(point(split(.4), -24)))], None, e)
    e = string('slash4', [(5, Uw, Uh, Uf)], None, e)
    string('slash5', [(9, turn(cut(GATHER, 56, (-6, 15.5, 2.5), (-.35, -.45, -.9), 26), -230), turn(cut(split(.9), -10, (4, 21, 13), (.3, .02, 1), 16), -360), turn(cut(split(.9), -58, (11, 21, 1), (1, .06, -.25), 12), -372))], turn(gd, -360), e, wrap=13)
    go('counter', 16, [(2.6, gd), (4.6, cut(GATHER, 60, (-6, 20, 3), (-1, .1, -.3), 14)), (7, Gh), (9, Gf), (12, D(Gf, body=(4, -40, 0)))], flap=1.6)
    go('dash', 14, [(2, cut(GATHER, 50, (-6, 16, 2.5), (-.35, -.4, -.9), 30)), (4, cut(split(.9), 10, (3, 20, 13), (.2, 0, 1), 40)), (6, cut(split(.9), -46, (10, 20, 1), (1, 0, -.3), 34)), (10, cut(split(.4, 'r'), -40, (10, 19, 0), (1, -.1, -.3), 18))], flap=2.)
    go('wave', 18, [(4.5, Hw), (7.4, D(Hw, body=(-2, -62, 0))), (9, Hh), (10.6, Hf), (14, D(Hf, body=(14, 54, 0)))], flap=1.6)
    go('cross', 22, [(3.6, D(Ow, body=(-10, -44, 6))), (7, cut(split(.6), 20, (-1, 20, 13), (-.3, -.2, 1), 26)), (8.8, cut(split(.6), 50, (-6, 12, 7), (-.7, -.7, .4), 32)), (11, cut(split(.3, 'r'), 46, (-5, 32, -1), (-.4, .9, -.6), -6)), (13, cut(split(.7, 'r'), -4, (3, 20, 13), (.3, -.2, 1), 26)), (15, cut(split(.7, 'r'), -40, (9, 12, 7), (.7, -.7, .4), 30))], flap=1.6)
    seal_ = lambda legs, y=0, x=2: D(sign(D(legs, **b(x, y))), ra=(24, 0, -24), rf=-20, sw=(78, 0, 0))
    go('burst', 24, [(3, D(point(STAND, -10), la=(-40, 30, 10), lf=-110)), (6, seal_(STAND)), (12, D(seal_(STAND), body=(0, 14, 0))), (18, D(seal_(split(.2)), la=(-88, 10, 0), lf=-20, body=(4, -20, 0)))], flap=1.7, wind=8)
    go('grip', 14, [(2.5, seal_(STAND, 20)), (5, point(split(.3), -30)), (9, D(point(split(.1), 14), la=(-60, 20, 20), lf=-116)), (11.5, D(point(STAND, 20), la=(-40, 20, 24), lf=-120))], flap=1.3)
    go('smash', 22, [(4, cut(GATHER, 0, (3, 14, 2), (0, .3, -.9), 34)), (8, D(Ow, lift=9, rl=(20, 0, -8), rs=70, ll=(-30, 0, 10), ls=96)), (11.4, D(Ow, lift=7, rl=(10, 0, -8), rs=60, ll=(-50, 0, 10), ls=80)), (13, D(Of, **{k: KNEE[k] for k in KNEE})), (18, D(Of, **{k: KNEE[k] for k in KNEE}, body=(40, 16, 0)))], flap=1.7)
    go('lunge', 14, [(3, Tw), (4.6, D(Tw, body=(4, -64, 0))), (6, Th), (8, D(Th, body=(22, 50, 0))), (10.5, Tf)], flap=1.7)
    go('flurry', 24, [(2.2, Hw), (4, Hh), (5.4, Hf), (7, Gh), (8.4, Gf), (10, Oh), (11.4, Of), (13, Uh), (14.4, Uf), (16.6, Tw), (19, Th), (21, Tf)], flap=1.6)
    go('signature', 24, [(3, seal_(STAND, 24)), (8, D(seal_(STAND, 30), body=(-4, 30, 0))), (11, point(split(.6), -40)), (17, point(split(.5), -36))], flap=1.5)
    hi = lambda y=0: D(point(STAND, y), la=(-172, 0, 10), lf=-6, body=(-10, y, 0), head=(-12, 0, 0))
    go('ultimate', 40, [(5, seal_(STAND, 10)), (10, hi()), (13, point(split(.4), -30)), (16, hi(16)), (20, D(point(split(.4, 'r'), 30), la=(-80, -50, -20))), (24, hi(-10)), (28, D(point(KNEE, 0), la=(-60, 0, 0), body=(34, 0, 0), head=(-20, 0, 0))), (35, D(point(split(.3), 0), la=(-50, 20, 0), lf=-60))], flap=1.5, wind=6)
    coil = cut(GATHER, 58, (-6, 15.5, 2.5), (-.35, -.45, -.9), 36); out = cut(split(1.), -58, (11.4, 21, 0), (1, .06, -.3), 14); up = cut(STAND, -30, (8, 24, 6), (.8, .6, .3), 0)
    go('execution', 84, [(5, cut(split(.1), 40, (-5, 16.5, 3), (-.4, -.4, -.9), 10)), (12, coil), (23, D(coil, body=(42, 62, 4))), (25, D(coil, body=(46, 66, 4))), (26, cut(split(1.), 4, (3, 21, 13), (.2, 0, 1), 26)), (27.2, out), (33, D(out, body=(12, -54, 0))), (38, up), (44, cut(STAND, 30, (-1, 19, 8), (-.7, .1, -.6), 4)), (47, cut(STAND, 36, (-4.6, 16.6, 4), (-.4, -.4, -.9), 6)), (48, cut(STAND, 36, (-5.6, 15.4, 3), (-.4, -.4, -.9), 7)), (60, cut(STAND, 30, (-5.6, 15.4, 3), (-.4, -.4, -.9), 4)), (72, low(D(STAND, **b(2, 10))))], flap=1.3)

# ================================================================== 3 without the seal
def unsealed():
    F = D(ra=(-34, 14, -22), rf=-84, la=(-46, -14, 22), lf=-88); S = lambda p: D(F, **p)
    breathe((('rev_idle', 50), ('idle', 60)), D(split(.18), body=(16, 16, 0), head=(-8, -14, 0), ra=(4, 6, -30), rf=-36, la=(-14, -6, 30), lf=-44), deep=3.4, sway=1.6, look=3, arm=3.5)
    body(lambda w: D(ra=(62 * w, 0, -14), rf=-86, la=(-62 * w, 0, 14), lf=-86), lambda w: D(ra=(4 + 24 * w, 6, -26), rf=-34, la=(-24 * w, -6, 26), lf=-34), 38, S); dodges('roll', S)
    X = D(split(.3), body=(14, 0, 0), head=(-6, 0, 0), ra=(-92, 36, 0), rf=-96, la=(-92, -36, 0), lf=-96)
    go('guard', 32, [(0, X), (8, D(X, body=(16, 0, 0))), (16, X), (24, D(X, body=(12, 0, 0))), (32, X)], home=False, loop=True, flap=.8); go('parry', 8, [(0, X), (1.5, D(X, body=(4, 0, 0))), (3, D(split(.4), body=(8, 0, 0), head=(-4, 0, 0), ra=(-70, -30, -60), rf=-40, la=(-70, 30, 60), lf=-40))], flap=1.5)
    G = D(split(.32), **b(12, 18), ra=(-54, 24, -10), rf=-112, la=(-70, -14, 10), lf=-92)      # hands up between two blows
    jab = lambda i, l: blow('-fist', i, l, body=((8, 20, 0), (12, -26, 0), (12, -22, 0))[i], head=((-6, -18, 0), (-8, 24, 0), (-8, 20, 0))[i])
    e = string('slash1', [(4, jab(0, split(.2)), jab(1, split(.55)), jab(2, split(.5))), (8, blow('fist', 0, split(.62)), blow('fist', 1, split(.95)), blow('fist', 2, split(.85)))], G)
    e = string('slash2', [(4, hk('low', 0), hk('low', 1), hk('low', 2)), (8, blow('-hook', 0, split(.3, 'r')), blow('-hook', 1, split(.6, 'r')), blow('-hook', 2, split(.6, 'r')))], flip(G), e)
    fist = lambda legs, y, x=8, **k: D(legs, body=(x, y, 6), head=(-4, -y * .5, 0), ra=(-14, 0, -94), rf=-8, la=(-60, 0, 30), lf=-110, **k)
    e = string('slash3', [(5, turn(D(blow('elbow', 0, split(.1)), ra=(-60, 40, -20), rf=-130), -120), turn(fist(split(.35, 'r'), -14), -262), turn(fist(split(.3, 'r'), -24), -290)), (10, turn(hk('-high', 0), -318), turn(hk('-high', 1), -366), turn(hk('-high', 2), -372))], turn(flip(G), -360), e, wrap=13)
    e = string('slash4', [(5, hk('knee', 0), hk('knee', 1, D(ra=(20, 0, -30), rf=-90, la=(-40, 20, 20), lf=-110)), hk('knee', 2)), (9, blow('-upper', 0, split(.5, 'r')), blow('-upper', 1, split(.15, 'r'), lift=2.4), blow('-upper', 2, STAND, lift=3))], None, e)
    ham = D(body=(-34, 0, 0), head=(14, 0, 0), ra=(-196, 14, 6), rf=-44, la=(-196, -14, -6), lf=-44)
    go('slash5', 18, [(0, e), (2.2, D(GATHER, body=(24, 0, 0), head=(-14, 0, 0), ra=(20, 0, -30), rf=-60, la=(20, 0, 30), lf=-60)), (5.6, D(ham, rl=(30, 0, -6), rs=70, ll=(-40, 0, 6), ls=90, lift=7)), (7.4, D(ham, body=(-24, 0, 0), rl=(10, 0, -6), rs=60, ll=(-60, 0, 6), ls=70, lift=5)), (9, D(split(.8), body=(44, 0, 0), head=(-26, 0, 0), ra=(-80, 14, 0), rf=-8, la=(-80, -14, 0), lf=-8, shift=(0, -1, 2))), (10.4, D(split(.8), body=(54, 0, 0), head=(-32, 0, 0), ra=(-50, 14, 0), rf=-14, la=(-50, -14, 0), lf=-14, shift=(0, -2.4, 2))), (13.6, D(split(.6), body=(40, 6, 0), head=(-26, 0, 0), ra=(-30, 14, -8), rf=-40, la=(-34, -14, 8), lf=-40, shift=(0, -1, 1)))], flap=1.7)
    go('counter', 16, [(2.4, D(X)), (5, blow('elbow', 0, split(.2, 'r'))), (7, blow('elbow', 1, split(.8, 'r'))), (10, blow('elbow', 2, split(.8, 'r')))], flap=1.7)
    go('dash', 14, [(1.5, S(D(GATHER, **b(44, 0)))), (4, S(D(split(1.), **b(60, 20)))), (7, S(D(split(1., 'r'), **b(56, -20)))), (10, S(D(split(.7), **b(30, 10))))], flap=2.2, wind=10)
    clap = lambda k, legs, x: D(legs, body=(x, 0, 0), head=(-x * .5, 0, 0), ra=(-88, 24 * k, -70 * (1 - k)), rf=-12, la=(-88, -24 * k, 70 * (1 - k)), lf=-12)
    go('wave', 18, [(4, clap(-.6, split(.1, 'r'), -20)), (7.6, clap(-.8, split(.1, 'r'), -26)), (9, clap(1, split(.7), 24)), (13, clap(.9, split(.7), 20))], flap=1.9)
    go('cross', 22, [(4, hk('knee', 0)), (6.85, hk('knee', 1)), (7.8, hk('knee', 1)), (9.2, hk('knee', 2)), (11, blow('-elbow', 0, split(.3))), (13, blow('-elbow', 1, split(.8), body=(34, -46, 0))), (16, blow('-elbow', 2, split(.8), body=(38, -60, 0)))], flap=1.6)
    st = lambda x, l: S(D(b(x, 0), rl=(-60 * l - 22, 0, -20), rs=60 * l + 44, ll=(-22, 0, 28), ls=44, hipP=(0, 0, 0)))
    go('burst', 24, [(3.6, st(-6, 1)), (6, st(24, 0)), (9.6, st(-4, 1)), (12, st(28, 0)), (15.6, D(st(-10, 1.2), ra=(-120, 0, -50), la=(-120, 0, 50))), (18, D(st(36, 0), ra=(10, 0, -50), rf=-20, la=(10, 0, 50), lf=-20)), (21, D(st(30, 0), ra=(6, 0, -48), la=(6, 0, 48)))], flap=1.9)
    go('grip', 14, [(3, blow('push', 0, split(.2))), (6, D(blow('push', 1, split(.4)), rf=-30)), (8.4, D(blow('fist', 0, split(.2, 'r')), ra=(-60, 0, -40), rf=-100)), (11, blow('over', 1, KNEE)), (12.4, blow('over', 2, KNEE))], flap=1.6)
    go('smash', 22, [(4, S(D(GATHER, **b(40, -20)))), (9, D(kick('axe', 0), lift=5)), (11.8, D(kick('axe', 0), lift=5, body=(-26, 0, 0))), (13, kick('axe', 1)), (17, kick('axe', 2))], flap=1.8)
    go('lunge', 14, [(2.4, D(blow('fist', 0, GATHER), body=(30, -60, 0))), (4.4, D(blow('fist', 0, split(.8)), body=(40, -50, 0))), (6, D(blow('fist', 1, split(1.)), body=(34, 50, 0))), (9, blow('fist', 2, split(1.)))], flap=2.)
    string('flurry', [(4, jab(0, split(.2)), jab(1, split(.55)), jab(2, split(.5))), (7, blow('fist', 0, split(.6)), blow('fist', 1, split(.9)), blow('fist', 2, split(.8))), (10, hk('low', 0), hk('low', 1), hk('low', 2)), (13, blow('-hook', 0, split(.4, 'r')), blow('-hook', 1, split(.65, 'r')), blow('-hook', 2, split(.6, 'r'))),
                      (16, hk('-knee', 0), hk('-knee', 1), hk('-knee', 2)), (19, hk('side', 0), hk('side', 1), hk('side', 2))], G, flap=1.7)
    go('signature', 24, [(4, blow('upper', 0, KNEE)), (8.6, D(blow('upper', 0, KNEE), body=(52, -50, 14))), (11, blow('upper', 1, D(rl=(10, 0, -6), rs=20, ll=(-70, 0, 8), ls=100, hipP=(0, 0, 0)), lift=5)), (13.5, turn(blow('upper', 2, AIR, lift=7), 180)), (18, turn(blow('upper', 2, AIR, lift=5), 360)), (21.5, turn(S(D(GATHER, **b(24, 0))), 360))], wrap=18, flap=2.)
    lift_ = D(WIDE, body=(-14, 0, 0), head=(-10, 0, 0), ra=(-60, -30, -66), rf=-60, la=(-60, 30, 66), lf=-60)
    go('ultimate', 40, [(5, S(D(GATHER, **b(44, 0)))), (10, D(WIDE, body=(30, 0, 0), head=(-10, 0, 0), ra=(-20, 0, -40), rf=-20, la=(-20, 0, 40), lf=-20)), (14, lift_), (26, D(lift_, body=(-20, 0, 0), ra=(-80, -30, -66), la=(-80, 30, 66))), (32, D(lift_, body=(-24, 0, 0), ra=(-170, 0, -30), rf=-20, la=(-170, 0, 30), lf=-20)), (34, D(KNEE, body=(54, 0, 0), head=(-30, 0, 0), ra=(-60, 0, -10), rf=-6, la=(-60, 0, 10), lf=-6)), (37, D(KNEE, body=(50, 0, 0), head=(-28, 0, 0), ra=(-56, 0, -10), la=(-56, 0, 10), rf=-10, lf=-10))], flap=1.9, wind=14, shake=.6)
    air = D(AIR, lift=2); pal = D(HANG, lift=2, body=(-16, 0, 0), head=(-6, 0, 0), ra=(-176, 0, -10), rf=-6, la=(20, 0, 30), lf=-40)
    go('execution', 108, [(3.4, blow('fist', 0, split(.2, 'r'))), (6, blow('fist', 1, split(.9), body=(30, 46, 0))), (8.8, hk('-knee', 0)), (11, hk('-knee', 1)), (13.6, blow('elbow', 0, split(.3, 'r'))), (16, blow('elbow', 1, split(.8, 'r'), body=(30, 50, 0))), (19, blow('-upper', 0, KNEE)), (22, blow('-upper', 1, STAND, lift=2)), (25, blow('-upper', 2, STAND, lift=3)), (27, S(D(air, **b(20, 0)))),
                          (28.6, blow('fist', 0, air)), (30, blow('fist', 1, air)), (32.4, blow('-hook', 0, air)), (34, blow('-hook', 1, air)), (36.4, turn(hk('high', 0, lift=2), 0)), (38, turn(hk('high', 1, lift=2), 360)), (41, turn(blow('push', 0, air), 360)), (44, turn(D(blow('push', 1, air), rf=-30), 360)), (45, turn(D(air, body=(-30, 0, 0), head=(10, 0, 0), ra=(-190, 10, 0), rf=-40, la=(-190, -10, 0), lf=-40), 360)), (46.5, turn(D(air, body=(50, 0, 0), head=(-20, 0, 0), ra=(-60, 10, 0), rf=-8, la=(-60, -10, 0), lf=-8), 360)),
                          (52, turn(D(HANG, lift=2, **b(10, 0), ra=(10, 0, -40), rf=-20, la=(10, 0, 40), lf=-20), 360)), (58, turn(pal, 360)), (65, turn(D(pal, body=(-18, -20, 0), head=(16, 18, 0), la=(-76, 8, 6), lf=-14, rl=(-34, 0, -4), rs=70, ll=(16, 0, 5), ls=34), 360)), (72.6, turn(D(pal, body=(-28, -44, 0), head=(20, 38, 0), la=(-96, 14, 4), lf=-4, rl=(-66, 0, -4), rs=104, ll=(26, 0, 5), ls=48), 360)), (76, turn(D(HANG, lift=2, body=(44, 34, 0), head=(-14, -26, 0), ra=(-70, 0, -6), rf=-2, la=(40, 0, 34), lf=-50, rl=(34, 0, -5), rs=26, ll=(-44, 0, 6), ls=76), 360)), (84, turn(D(HANG, lift=2, body=(30, 0, 0), head=(-6, 0, 0), ra=(-54, 0, -6), rf=-10, la=(20, 0, 30), lf=-40), 360)), (96, turn(S(D(GATHER, **b(24, 0))), 360))], wrap=52, flap=1.7)

# ================================================================== 4 the dao of the sword
def swordway():
    hold = lambda p: sw(D(p), (6.6, 14.5, 3.4), (.3, -.35, 1)); S = lambda p: sign(hold(p)); H = 2.2
    g = S(D(HANG, body=(0, 20, 0), head=(2, -18, 0), lift=H, rl=(6, 0, -4), rs=6, ll=(-14, 0, 5), ls=30)); breathe((('rev_idle', 50), ('idle', 60)), g, deep=1.2, sway=1.2, look=4, lift=1., arm=1., air=True)
    ride = lambda x, y: S(D(rl=(20, 0, -12), rs=30, ll=(-34, 0, 12), ls=40, hipP=(0, 0, 0), body=(x, y, 0), head=(-x * .6, -y * .9, 0), lift=3.5))
    for n, l in (('rev_run', 8), ('run', 10)): glide(n, l, ride(22, 58), 1.2, 3)
    for n, l in (('rev_walk', 13), ('walk', 14)): glide(n, l, D(g, body=(6, 24, 0), lift=H + .6), 1.2, 2)
    body(None, None, 20, S, light=True, float_=ride(4, 50)); dodges('drift', S)
    P = lambda legs, y, x=4, la=(-92, -6, 0), lf=-4, **k: D(hold(D(legs, **b(x, y))), la=la, lf=lf, **D(D(lift=H), **k))
    a = D(split(.2), hipP=(0, 0, 0)); cr = lambda legs, y, hand, aim, x=6, **k: D(sw(D(legs, **b(x, y), la=(20, 0, 34), lf=-60), hand, aim), **D(D(lift=H), **k))
    gd = D(P(HANG, -10), la=(-92, 14, 0), lf=-30); go('guard', 32, [(0, gd), (8, D(gd, body=(6, -10, 0))), (16, gd), (24, D(gd, body=(2, -10, 0))), (32, gd)], home=False, loop=True, air=True, flap=.9); go('parry', 8, [(0, gd), (1.5, D(gd, lf=-80)), (3, P(a, -40, 6, la=(-88, 40, 40), lf=-10))], air=True, flap=1.4)
    A = D(air=True); Ch = lambda i: D(hk('side', i, D(la=(-40, 10, 40), lf=-60)), lift=H)
    def kc(i): q = Ch(i); w = cr(a, 40, (-6, 19, 4), (-1, -.1, .1)); q.update(ra=w['ra'], rf=w['rf'], sw=w['sw']); return q
    e = string('slash1', [(4, cr(a, -54, (9, 25, -3), (.8, .4, -.7)), cr(a, 24, (1, 22, 13), (-.2, 0, 1), 12), cr(a, 60, (-7, 18, 6), (-1, -.15, .2), 14))], None, **A)
    e = string('slash2', [(4, P(a, 30, 0, la=(-60, 30, 10), lf=-110), P(a, -30, 8), P(a, -34, 8, la=(-86, 0, 10))), (8, kc(0), kc(1), kc(2))], gd, e, **A)
    e = string('slash3', [(7, turn(cr(HANG, 50, (-6, 20, 3), (-1, .1, -.3)), -120), turn(cr(HANG, -20, (9, 22, 7), (1, .1, .4), lift=5), -360), turn(cr(HANG, -50, (10, 22, 1), (1, .1, -.3), lift=5), -390))], turn(gd, -360), e, wrap=12, **A)
    e = string('slash4', [(5, P(HANG, 10, 14, la=(-20, 0, 10), lf=-20), P(HANG, -10, -8, la=(-130, 0, 10), lf=-20), P(HANG, -14, -14, la=(-166, 0, 14), lf=-10))], None, e, **A)
    string('slash5', [(9, D(P(HANG, 0, -16, la=(-176, 0, 14), lf=-10, lift=5), ra=(-176, 0, -14), rf=-10, sw=(70, 0, 0)), D(cr(split(.6), 10, (1, 19, 13), (0, -.15, 1), 30), la=(-80, -6, 0), lf=-6, lift=.5), D(cr(split(.6), 16, (.5, 12, 11), (0, -.4, 1), 40), la=(-60, -6, 0), lf=-10, lift=.5))], gd, e, **A)
    go('counter', 16, [(3, gd), (5, P(a, 40, 4, la=(-70, 60, 10), lf=-90)), (7, P(a, -40, 10, la=(-90, 40, 40), lf=-6)), (10.5, P(a, -52, 8, la=(-84, 56, 60), lf=-10))], air=True, flap=1.5)
    go('dash', 40, [(3, ride(-6, 60)), (7, ride(30, 66)), (18, ride(26, 58)), (30, ride(28, 64)), (36, ride(8, 40))], air=True, flap=2.2, wind=20)
    go('wave', 18, [(4.5, cr(a, -60, (9, 27, -4), (.7, .6, -.7), 0)), (7.5, cr(a, -66, (9, 28, -5), (.6, .7, -.7), -4)), (9, cr(split(.5), 16, (1, 21, 13), (-.1, 0, 1), 16)), (11, cr(split(.5), 60, (-7, 14, 6), (-.9, -.4, .2), 20)), (14.5, cr(split(.4), 52, (-7, 14, 6), (-.9, -.4, .2), 16))], air=True, flap=1.7)
    op = lambda k: D(hold(D(HANG, **b(0, 0))), la=(-88, 60 * k, 50 * k), lf=-10, ra=(-88, -60 * k, -50 * k), rf=-10, sw=(80, 0, 0), lift=H)
    go('cross', 22, [(3.6, op(.9)), (7, op(-.2)), (9.6, op(-.35)), (11.4, op(.9)), (13, D(op(-.3), body=(14, 0, 0))), (17, D(op(-.35), body=(12, 0, 0)))], air=True, flap=1.5)
    go('burst', 24, [(4, S(D(HANG, **b(8, 0), lift=H))), (6, P(HANG, 0, -6, la=(-176, 0, 10), lf=-6, lift=4)), (12, turn(P(HANG, 0, -4, la=(-150, 20, 40), lf=-10, lift=5), -200)), (18, turn(P(HANG, 0, 0, la=(-90, 40, 50), lf=-8, lift=4), -360))], wrap=18, air=True, flap=2., wind=10)
    go('grip', 14, [(3, P(HANG, 14, 0, la=(-70, 30, 10), lf=-100)), (6, P(a, -30, 8)), (10, P(HANG, 20, -8, la=(-60, 20, 24), lf=-116))], air=True, flap=1.4)
    go('smash', 22, [(5, P(HANG, 0, -12, la=(-178, 0, 12), lf=-6, lift=6)), (11, P(HANG, 0, -18, la=(-184, 0, 12), lf=-6, lift=8)), (13, P(split(.4), -6, 28, la=(-56, 0, 0), lf=-4, lift=.5)), (17, P(split(.4), -6, 24, la=(-50, 0, 0), lf=-6, lift=.5))], air=True, flap=1.8)
    dart = sw(D(rl=(20, 0, -3), rs=8, ll=(12, 0, 3), ls=10, hipP=(0, 0, 0), body=(74, 10, 0), head=(-58, -6, 0), la=(40, 0, 20), lf=-10, lift=3), (2, 24, 16), (0, .1, 1)); go('lunge', 14, [(3, cr(GATHER, -40, (7, 20, -4), (0, 0, 1), 10)), (4.5, D(dart)), (6, dart), (9.5, D(dart, body=(60, 6, 0)))], air=True, flap=2.2)
    ks = [(2, S(D(HANG, **b(4, 10), lift=H)))]
    for i, t in enumerate((4, 7, 10, 13, 16)): q = (-1) ** i; ks.append((t, P(HANG, -20 * q - 10, 4, la=(-88 - 12 * q, 30 * q, 20 * q + 6), lf=-10)))
    go('flurry', 24, ks + [(18, P(HANG, 10, -4, la=(-70, 30, 20), lf=-110)), (19.4, D(P(HANG, 4, 2, la=(-84, 24, 10), lf=-80))), (21, P(HANG, 0, 0, la=(-80, 26, 10), lf=-86))], air=True, flap=1.5)
    go('signature', 24, [(4, S(D(HANG, **b(0, 20), lift=H + 1))), (8, P(HANG, 0, -10, la=(-170, 0, 20), lf=-10, lift=5)), (11, P(a, -26, 10, lift=4)), (17, P(a, -22, 8, lift=4))], air=True, flap=1.6)
    two = lambda x, ar, li: D(HANG, body=(x, 0, 0), head=(-x * .5, 0, 0), ra=(ar, 0, -16), rf=-10, la=(ar, 0, 16), lf=-10, sw=(74, 0, 0), lift=li)
    go('ultimate', 40, [(4, S(D(HANG, **b(6, 0), lift=H))), (11, two(-16, -176, 6)), (15, P(HANG, -20, 6, lift=6)), (30, P(HANG, -14, 8, la=(-84, -4, 0), lift=6)), (35, S(D(HANG, **b(4, 0), lift=4)))], air=True, flap=1.8, wind=12)
    go('execution', 110, [(3, cr(a, -54, (9, 25, -3), (.8, .4, -.7))), (6, cr(split(.5), 24, (1, 22, 13), (-.2, 0, 1), 14)), (8, cr(split(.5), 56, (-7, 18, 6), (-1, -.15, .2), 16)), (12, P(HANG, 10, 16, la=(-20, 0, 10), lf=-20)), (14, P(HANG, -10, -10, la=(-150, 0, 10), lf=-10, lift=4)), (20, ride(0, 40)), (26, two(-10, -110, 6)), (32, P(HANG, -26, 6, lift=6)), (40, P(HANG, 20, 4, la=(-88, -50, -20), lf=-6, lift=6)), (48, P(HANG, -40, 6, la=(-92, 40, 40), lift=6)), (56, P(HANG, -10, 0, la=(-120, 0, 10), lift=6)), (64, S(D(HANG, **b(0, 0), lift=6))),
                          (72, two(-20, -178, 7)), (81, two(-26, -188, 8)), (84, two(44, -66, 4)), (90, two(38, -58, 4)), (100, S(D(HANG, **b(8, 10), lift=3)))], air=True, flap=1.8, wind=8)

# ================================================================== 5 the immortal king
def king():
    H = 3.; r = D(ra=(2, 0, -16), rf=-16, la=(2, 0, 16), lf=-16); S = lambda p: D(r, **p)
    g = S(D(HANG, body=(-3, 0, 0), head=(4, 0, 0), lift=H)); breathe((('rev_idle', 50), ('idle', 60)), g, deep=.8, sway=.8, look=4, lift=1.4, arm=1.6, air=True)
    for n, l in (('rev_run', 8), ('run', 10)): glide(n, l, S(D(rl=(26, 0, -4), rs=16, ll=(12, 0, 4), ls=30, hipP=(0, 0, 0), body=(28, 0, 0), head=(-22, 0, 0), ra=(36, 0, -20), rf=-10, la=(36, 0, 20), lf=-10, lift=H + .5)), 1., 2)
    for n, l in (('rev_walk', 13), ('walk', 14)): glide(n, l, S(D(HANG, body=(5, 0, 0), head=(-1, 0, 0), lift=H)), 1.2, 1.5)
    body(None, None, 20, S, light=True, float_=S(D(HANG, body=(-6, 0, 0), head=(8, 0, 0), ra=(-14, 0, -40), la=(-14, 0, 40)))); dodges('drift', S)
    def K(k, i, legs=HANG, **kw): return blow(k, i, legs, D(la=(8, 0, 18), lf=-20, ra=(8, 0, -18), rf=-20), **D(D(lift=H), **kw))
    gd = K('push', 1); go('guard', 32, [(0, gd), (8, D(gd, body=(10, 26, 0))), (16, gd), (24, D(gd, body=(12, 24, 0))), (32, gd)], home=False, loop=True, air=True, flap=1.); go('parry', 8, [(0, gd), (1.6, K('push', 0)), (3, K('tap', 1))], air=True, flap=1.4)
    OPEN = D(ra=(-40, 0, -40), rf=-36, la=(-40, 0, 40), lf=-36); hh = lambda k, i, **kw: D(hk(k, i, OPEN), lift=H, **kw); A = D(air=True)
    e = string('slash1', [(4, K('fling', 0), K('fling', 1), K('fling', 2)), (8, K('-push', 0), K('-push', 1), K('-push', 2))], gd, **A)
    e = string('slash2', [(4, K('snap', 0), K('poke', 1), K('poke', 2)), (8, hh('side', 0), hh('side', 1), hh('side', 2))], None, e, **A)
    e = string('slash3', [(7, turn(hh('-high', 0), -200), turn(hh('-high', 1), -356), turn(hh('-high', 2), -376))], turn(gd, -360), e, wrap=11, **A)
    e = string('slash4', [(5, toward(K('lift', 0), hh('knee', 0), .5), D(hh('knee', 1), ra=(-118, 0, -10), rf=-40, la=(-118, 0, 10), lf=-40), K('lift', 2))], None, e, **A)
    string('slash5', [(9, D(K('fist', 0), body=(0, -56, 0)), D(K('fist', 1), body=(12, 44, 0), rl=(30, 0, -4), rs=20, ll=(-50, 0, 6), ls=70), D(K('fist', 1), body=(8, 36, 0), rf=-12))], gd, e, **A)
    go('counter', 16, [(3, gd), (5, K('snap', 0)), (7, K('push', 1, body=(4, 30, 0))), (11, K('push', 2))], air=True, flap=1.4)
    go('dash', 14, [(2, S(D(HANG, body=(4, 0, 0), head=(0, 0, 0), lift=H))), (4, S(D(HANG, body=(-10, 0, 0), head=(6, 0, 0), ra=(-20, 0, -40), la=(-20, 0, 40), lift=H + 1))), (9, S(D(HANG, body=(-4, 0, 0), head=(4, 0, 0), lift=H)))], air=True, flap=2.)
    ball = lambda k, x=0: D(HANG, body=(x, 0, 0), head=(-x * .4, 0, 0), ra=(-74, 10 + 30 * (1 - k), 10), rf=-60 + 40 * k, la=(-74, -10 - 30 * (1 - k), -10), lf=-60 + 40 * k, lift=H)
    go('wave', 18, [(4, ball(0)), (7.6, D(ball(.1, -8), ra=(-60, 34, 10), la=(-60, -34, -10), rf=-96, lf=-96)), (9, ball(1.2, 12)), (13, ball(1., 8))], air=True, flap=1.6)
    go('cross', 22, [(3.6, D(HANG, body=(-6, 0, 0), head=(2, 0, 0), ra=(-80, -40, -60), rf=-10, la=(-80, 40, 60), lf=-10, lift=H)), (7, D(HANG, body=(6, 0, 0), head=(-2, 0, 0), ra=(-88, 20, 0), rf=-14, la=(-88, -20, 0), lf=-14, lift=H)), (13, D(HANG, body=(10, 0, 0), head=(-4, 0, 0), ra=(-84, 40, 20), rf=-40, la=(-84, -40, -20), lf=-40, lift=H)), (17, D(HANG, body=(6, 0, 0), head=(-2, 0, 0), ra=(-80, 40, 20), rf=-60, la=(-80, -40, -20), lf=-60, lift=H))], air=True, flap=1.4)
    go('burst', 24, [(4, D(ball(0), ra=(-90, 30, 8), la=(-90, -30, -8), rf=-90, lf=-90)), (6, D(HANG, body=(-10, 0, 0), head=(4, 0, 0), ra=(-60, -40, -70), rf=-10, la=(-60, 40, 70), lf=-10, lift=H + 2)), (18, D(HANG, body=(-6, 0, 0), head=(4, 0, 0), ra=(-40, -40, -70), rf=-10, la=(-40, 40, 70), lf=-10, lift=H + 2))], air=True, flap=2., wind=12)
    go('grip', 14, [(3, K('push', 0)), (6, K('push', 1)), (10, D(K('snap', 1), ra=(-84, 10, 0), rf=-40))], air=True, flap=1.3)
    go('smash', 22, [(5, D(K('press', 0), ra=(-120, 0, -20))), (11, D(K('press', 0), ra=(-176, 0, -10), body=(-10, 0, 0), lift=H + 2)), (13, D(K('press', 1), ra=(-40, 0, -8), rf=-4)), (18, K('press', 2))], air=True, flap=1.6)
    go('lunge', 14, [(3, S(D(HANG, body=(2, 0, 0), head=(2, 0, 0), lift=H))), (5, K('poke', 0)), (6, K('poke', 1)), (10, K('poke', 2))], air=True, flap=1.6)
    string('flurry', [(4, K('fist', 0), K('fist', 1), K('fist', 2)), (7, K('-fist', 0), K('-fist', 1), K('-fist', 2)), (10, hh('high', 0), hh('high', 1), hh('high', 2)), (13, K('-elbow', 0), K('-elbow', 1), K('-elbow', 2)), (16, hh('side', 0), hh('side', 1), hh('side', 2)), (21, K('snap', 0), K('snap', 1), K('snap', 2))], None, **A)
    go('signature', 24, [(4, K('tap', 0)), (8, turn(K('lift', 1), 0)), (12, D(K('tap', 1), ra=(-94, -20, -10))), (18, D(HANG, body=(-10, 0, 0), head=(2, 0, 0), ra=(-60, -30, -50), rf=-40, la=(-60, 30, 50), lf=-40, lift=H + 2))], air=True, flap=1.8, wind=-6)
    opn = D(HANG, body=(-14, 0, 0), head=(-6, 0, 0), ra=(-80, -40, -80), rf=-10, la=(-80, 40, 80), lf=-10, lift=H + 3)
    go('ultimate', 40, [(5, D(ball(0), ra=(-80, 34, 10), la=(-80, -34, -10), rf=-96, lf=-96)), (11, D(ball(0), ra=(-84, 34, 10), la=(-84, -34, -10), rf=-104, lf=-104, body=(6, 0, 0))), (13, opn), (24, D(opn, body=(-10, 0, 0))), (32, K('snap', 1))], air=True, flap=1.9)
    go('execution', 118, [(3, K('snap', 0)), (6, D(K('snap', 1), ra=(-120, 10, 0))), (12, S(D(HANG, body=(-2, 0, 0), head=(4, 0, 0), lift=H))), (20.6, K('push', 0)), (24, K('push', 1, body=(12, 44, 0))), (26, K('push', 2)),
                          (30.4, hh('side', 0)), (34, hh('side', 1)), (36, hh('side', 2)), (39.5, turn(S(D(HANG, body=(0, -24, 0), lift=H + .5)), -30)), (43, turn(hh('-high', 0), -200)), (46, turn(hh('-high', 1), -358)), (48.4, turn(hh('-high', 2), -372)),
                          (54.4, turn(K('-elbow', 0, lift=H + 1), -360)), (58, turn(D(K('-elbow', 1), body=(14, -52, 0), rl=(30, 0, -4), rs=30, ll=(-60, 0, 5), ls=90, lift=H + 1), -360)), (60.4, turn(K('-elbow', 2, lift=H + 1), -360)), (68, turn(D(opn, lift=H + 2), -360)), (78, turn(D(opn, ra=(-150, -20, -40), la=(-150, 20, 40), body=(-18, 0, 0), lift=H + 4), -360)), (83, turn(D(ball(.3), body=(-10, 0, 0), ra=(-120, 20, 6), la=(-120, -20, -6), lift=H + 4), -360)), (84.5, turn(D(K('press', 1), ra=(-84, 14, 0), rf=-40, body=(10, 10, 0), lift=H + 3), -360)), (88, turn(D(K('press', 1), ra=(-60, 0, -10), rf=-6, body=(14, 6, 0), lift=H + 3), -360)), (100, turn(S(D(HANG, body=(0, 0, 0), head=(6, 0, 0), lift=H + 1)), -360))], wrap=48, air=True, flap=1.2)

# ================================================================== becoming: the choreography belongs to what he turns into, the body to what he was
def shifts(n):
    G = N['idle']; air = n >= 4; k = lambda **p: D(D(G), **p); up = V(G.get('lift', 0))[0]; s = G.get('sw', (78, 0, 0)); A = lambda legs, x, y, ra, rf, la, lf, li=0, h=None: D(legs, body=(x, y, 0), head=h or (-x * .5, -y * .9, 0), ra=ra, rf=rf, la=la, lf=lf, sw=s, lift=li)
    # 63: the hand closes over the light, puts it away in the pocket
    go('shift_63', 46, [(6, A(STAND, -4, 0, (-60, 30, 0), -90, (6, 0, 14), -20, up)), (14, A(STAND, 6, 0, (-70, 40, 4), -110, (-66, -40, -4), -110, up * .5, (16, 0, 0))), (22, A(STAND, 14, 0, (-62, 40, 6), -120, (-60, -40, -6), -120, 0, (24, 0, 0))), (30, pocket(D(EASY, body=(8, 0, 0), head=(14, 0, 0), sw=s))), (38, pocket(D(EASY, body=(-2, 0, 0), head=(-6, 0, 0), sw=s)))], flap=1.2, air=False)
    # 64: he holds his own arm down; it does not help
    c = A(GATHER, 34, -10, (-54, 50, 30), -96, (-20, -10, 14), -60, 0, (10, 6, 0))
    go('shift_64', 58, [(6, A(STAND, 10, -10, (-54, 50, 30), -90, (-10, 0, 16), -40)), (16, c), (24, D(c, body=(44, -6, 4), head=(20, 10, 4))), (29, D(c, body=(48, 0, 0))), (31, A(split(.3), -18, 0, (-40, -20, -60), -50, (-100, 10, 70), -10)), (40, A(split(.3), -10, -14, (-60, 30, 0), -100, (-70, 6, 40), -20)), (50, A(split(.1, 'r'), 4, 12, (-58, 34, -2), -108, (-10, 4, 24), -36))], flap=1.7, wind=12, shake=1.2)
    # 65: the hand is held out to one side, and waits
    o = A(split(.1), -2, -30, (-88, -40, -50), -6, (30, -30, 10), -50, 0, (0, 0, 0))
    go('shift_65', 56, [(8, A(STAND, 2, 0, (-20, 0, -20), -30, (30, -36, 8), -50)), (16, o), (27, D(o, body=(-4, -34, 0))), (30, D(o, ra=(-92, -40, -52), rf=-14, body=(4, -44, 0))), (35, A(split(.5), 10, 40, (-84, 40, 10), -30, (34, -40, 8), -52)), (40, A(split(.5), 12, -46, (-84, -46, -50), -8, (34, -40, 8), -52)), (48, A(split(.2), 2, 0, (-20, 0, -20), -30, (34, -40, 8), -52))], flap=1.8, wind=9)
    # 66: down on one knee, both fists on the ground; then everything at once
    d = A(KNEE, 58, 0, (-56, 0, -8), -10, (-56, 0, 8), -10, 0, (-6, 0, 0))
    go('shift_66', 62, [(6, A(GATHER, 40, 0, (-30, 20, 0), -110, (-30, -20, 0), -110, 0, (20, 0, 0))), (13, d), (26, D(d, body=(64, 0, 0), head=(10, 0, 0))), (31, A(WIDE, -34, 0, (10, -20, -60), -70, (10, 20, 60), -70, 3, (-26, 0, 0))), (44, A(WIDE, -28, 0, (14, -20, -56), -76, (14, 20, 56), -76, 1.5, (-20, 0, 0))), (54, A(split(.3), 18, 14, (4, 6, -30), -50, (-10, -6, 30), -50))], flap=2.2, wind=18, shake=2.2)
    # 67: he lets himself fall backwards, and a blade is there
    go('shift_67', 60, [(7, A(STAND, 0, 0, (-62, 34, 8), -92, (-62, -34, -8), -92)), (15, A(HANG, -20, 0, (-120, -20, -60), -10, (-120, 20, 60), -10, 4, (-10, 0, 0))), (24, turn(A(HANG, -26, 0, (-160, -10, -50), -10, (-160, 10, 50), -10, 9, (-14, 0, 0)), 180)), (31, turn(A(HANG, 6, 0, (-88, -40, -80), -6, (-88, 40, 80), -6, 9), 360)), (42, turn(A(HANG, 4, 14, (-20, 0, -20), -30, (-150, 0, 10), -10, 6), 360)), (52, turn(A(HANG, 2, 18, (-20, 0, -20), -30, (-62, 34, 6), -92, 3.5), 360))], wrap=42, flap=2., wind=14, air=air)
    # 68: nothing moves but the eyelids; the ground goes away under him
    z = A(HANG, 0, 0, (-52, 30, 10), -84, (-52, -30, -10), -84, 2, (12, 0, 0))
    go('shift_68', 66, [(8, D(z, lift=up)), (20, D(z, lift=6)), (31, D(z, lift=12, body=(4, 0, 0), head=(18, 0, 0))), (35, A(HANG, -20, 0, (-84, -40, -86), -6, (-84, 40, 86), -6, 13, (-16, 0, 0))), (48, A(HANG, -14, 0, (-70, -40, -80), -8, (-70, 40, 80), -8, 11, (-10, 0, 0))), (58, A(HANG, -4, 0, (-4, 0, -20), -18, (-4, 0, 20), -18, 5))], flap=1.9, wind=10, air=True)
    J.ANIMS['shift'] = J.ANIMS['shift_%d' % (63 + n)]

def mirror(c):
    swap = D(rightLeg='leftLeg', leftLeg='rightLeg', rightShin='leftShin', leftShin='rightShin', rightFoot='leftFoot', leftFoot='rightFoot'); o = {}
    for q, ch in c['bones'].items(): o[swap.get(q, q)] = {k: ({t: ([-v[0], v[1], v[2]] if k == 'position' else [v[0], -v[1], -v[2]]) for t, v in s.items()}) for k, s in ch.items()}
    return {**c, 'bones': o}

FORMS = (sealed, cracked, jingke, unsealed, swordway, king)
if __name__ == '__main__':
    for n in [int(x) for x in sys.argv[1:]] or range(6):
        J.ANIMS.clear(); N['n'] = n; LEN.update(BASE); LEN.update(LONG[n]); J.HEAVY[0] = False; FORMS[n](); shifts(n)
        geo = json.load(open(os.path.join(HERE, '../src/main/resources/assets/denji/geo/wang%d.geo.json' % n)))['minecraft:geometry'][0]['bones']; has = {x['name'] for x in geo if x.get('cubes')} | {'root', 'hips'}
        out = {}
        for k, c in J.ANIMS.items(): c = mirror(c); c['bones'] = {q: v for q, v in c['bones'].items() if q in has}; out['animation.sung.' + k] = c
        json.dump({'format_version': '1.8.0', 'animations': out}, open(DIR % n, 'w'), separators=(',', ':')); print(n, len(out), os.path.getsize(DIR % n) // 1024, 'KB')
