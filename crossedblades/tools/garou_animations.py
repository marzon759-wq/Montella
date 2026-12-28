"""Garou (forms 90 to 97). One man who learned everybody's way of fighting, eight bodies that carry it differently:
0 human      water: open hands that turn a blow aside before they return it, a hunter's low breath
1 red        a beast on two legs: low, crooked, never twice from the same side
2 half       claws first; he runs on all fours and tears the air
3 spiral     nothing goes straight: every blow is wound up from the heel and let go turning
4 awakened   almost still; three blows where another man has one
5 horned     weight: one blow, and the ground with it
6 winged     two pairs of arms that do different things, and wings that carry both
7 cosmic     utterly calm; the hand is lifted, the rest is done by the universe
Keys are written with the right hand on +x and turned over when written. Contact ticks are the server's (Garou.BEAT).
usage: garou_animations.py [0..7]"""
import json, os, sys, math
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import jin_engine as J, wang_motion as M, wang_animations as W
from wang_animations import D, V, N, LEN, b, split, turn, STAND, EASY, GATHER, WIDE, KNEE, AIR, HANG, BLOW, HK, SWING, toward, weight, go, gait, glide, breathe
DIR = os.path.join(HERE, '../src/main/resources/assets/denji/animations/garou%d.animation.json')

# ------------------------------------------------------------------ more body than the others have: hands, a second pair of arms, wings
MORE = dict(rh='rightHand', lh='leftHand', xa='rightExtraArm', xf='rightExtraForearm', xh='rightExtraHand', ya='leftExtraArm', yf='leftExtraForearm', yh='leftExtraHand',
            rw='rightWing', rt='rightWingTip', lw='leftWing', lt='leftWingTip')
J.BONE.update(MORE); J.E.CH += list(MORE) + ['ro', 'lo', 'grow']
J.E.REST.update({k: (0, 0, 0) for k in MORE}, ro=(.15, 0, 0), lo=(.15, 0, 0), grow=(1, 1, 1))
# the wrist and the second pair come late: that is the whip in it
M.LEAD.update(rh=-.5, lh=-.5, xa=-.35, ya=-.35, xf=-.5, yf=-.5, rw=-.3, lw=-.3, rt=-1.1, lt=-1.1)
J.CLOTH.update(sash=(6, .8, .13, .32, 3), leftBelt=(9, 1.25, .1, .25, 6), rightBelt=(9, 1.15, .09, .24, 6), mane=(3, .42, .17, .38, 2), fringe=(0, .34, .2, .42, 2), crown=(0, .16, .28, .48, 1))
SWAP = dict(ra='la', rf='lf', rl='ll', rs='ls', rh='lh', xa='ya', xf='yf', xh='yh', rw='lw', rt='lt', ro='lo'); SWAP.update({b_: a for a, b_ in SWAP.items()})
def flip(p):
    o = {}
    for k, v in p.items():
        v = V(v)
        if k in ('sw', 'os'): continue
        o[SWAP.get(k, k)] = v if k in ('ro', 'lo', 'lift', 'grip', 'grow') else (-v[0], v[1], v[2]) if k in ('hipP', 'shift') else (v[0], -v[1], -v[2])
    return o
W.flip = flip
_clip = J.clip
def clip(name, length, keys, **kw):
    """fingers and muscle: a fist is the hand at rest, an open hand is the same fingers let out"""
    fixed = []
    for t, k in keys:      # a loop is written as it stands, so where the weight is goes straight to the hips
        k = dict(k)
        if 'shift' in k: h, q = V(k.get('hipP', (0, 0, 0))), V(k.pop('shift')); k['hipP'] = (h[0] + q[0], h[1] + q[1], h[2] - q[2])
        fixed.append((t, k))
    keys = fixed; _clip(name, length, keys, **kw); bones = J.ANIMS[name]['bones']
    def track(c):
        ks = [(t, V(k[c])) for t, k in keys if c in k] or [(0, J.E.REST[c])]; n = int(length * 2)
        return [tuple(J.E.pchip([t for t, _ in ks], [x[i] for _, x in ks], max(0, min(length, j / 2))) for i in range(3)) for j in range(n + 1)]
    def write(bone, kind, seq):
        seq = [tuple(round(x, 3) for x in s) for s in seq]; out = {}
        for j, s in enumerate(seq):
            if 0 < j < len(seq) - 1 and all(abs((seq[j - 1][i] + seq[j + 1][i]) / 2 - s[i]) < (.004 if kind == 'scale' else .3) and seq[j - 1] == s or seq[j - 1] == s == seq[j + 1] for i in range(3)): continue
            out['%.3f' % (j / 40)] = list(s)
        bones.setdefault(bone, {})[kind] = out
    for side, c, m in (('right', 'ro', 1), ('left', 'lo', -1)):
        q = track(c)
        for pre in ('', 'Extra'):
            write(side + pre + 'Fore', 'scale', [(1 - .1 * max(0, o), 1 + 1.25 * o, 1 - .12 * max(0, o)) for o, _, _ in q]); write(side + pre + 'Rear', 'scale', [(1 - .1 * max(0, o), 1 + 1.1 * o, 1 - .12 * max(0, o)) for o, _, _ in q])
            write(side + pre + 'Fore', 'rotation', [(9 * s, 0, m * (u - 9 * o)) for o, u, s in q]); write(side + pre + 'Rear', 'rotation', [(-9 * s, 0, m * (u * 1.1 - 9 * o)) for o, u, s in q]); write(side + pre + 'Thumb', 'rotation', [(16 * o * (1 - s), 0, m * (-14 * o + u * .3)) for o, u, s in q])
    g = track('grow')
    if any(abs(x - 1) > .004 for s in g for x in s):
        write('rightArm', 'scale', [(a, 1 + (a - 1) * .3, a) for a, _, _ in g]); write('leftArm', 'scale', [(a, 1 + (a - 1) * .3, a) for a, _, _ in g]); write('body', 'scale', [(c, 1 + (c - 1) * .4, c) for _, c, _ in g])
        for w in ('rightWing', 'leftWing', 'rightExtraArm', 'leftExtraArm'): write(w, 'scale', [(max(.002, z),) * 3 for _, _, z in g])
J.clip = clip

FIST = D(ro=(0, 0, 0), lo=(0, 0, 0)); OPEN = D(ro=(1, 0, .3), lo=(1, 0, .3)); BLADE = D(ro=(1.05, 0, -.4), lo=(1.05, 0, -.4)); CLAW = D(ro=(.85, 34, 1.6), lo=(.85, 34, 1.6)); LOOSE = D(ro=(.55, 16, .4), lo=(.55, 16, .4))
def wings(up=0, back=0, tip=0, tipb=0, r=None): return D(rw=(0, back, -up), rt=(0, tipb, -tip), lw=(0, -back, up), lt=(0, -tipb, tip))
def four(a=(-24, 0, -40), f=-74, l=None, lf=None): l = l or (a[0], -a[1], -a[2]); return D(xa=a, xf=f, ya=l, yf=f if lf is None else lf)

# ------------------------------------------------------------------ blows nobody else has. wind up, contact, follow through; right hand
P1, C1 = (1, 0, .3), (.85, 34, 1.6)
BLOW.update(
    palm=(D(b(4, -36), ra=(-26, 24, -28), rf=-122, rh=(-30, 0, 0), ro=P1), D(b(13, 38), ra=(-90, 4, -2), rf=-4, rh=(-74, 0, 0), ro=P1), D(b(16, 46), ra=(-82, 14, -2), rf=-18, rh=(-60, 0, 0), ro=P1)),
    outer=(D(b(6, 30, 0), ra=(-66, 58, 18), rf=-98, rh=(20, 0, 0), ro=P1), D(b(4, -12, 4), ra=(-88, -22, -22), rf=-44, rh=(-24, 0, 0), ro=P1), D(b(4, -34, 6), ra=(-74, -58, -46), rf=-34, rh=(-34, 0, 0), ro=P1)),
    inner=(D(b(0, -42, 6), ra=(-82, -44, -52), rf=-36, rh=(-10, 0, 0), ro=P1), D(b(6, 14, 0), ra=(-86, 26, -4), rf=-58, rh=(16, 0, 0), ro=P1), D(b(10, 38, -4), ra=(-58, 58, 14), rf=-78, rh=(26, 0, 0), ro=P1)),
    rising=(D(b(36, -30, 8), ra=(24, 0, -18), rf=-56, rh=(-20, 0, 0), ro=P1), D(b(-10, 32, -6), ra=(-138, 4, -6), rf=-26, rh=(-66, 0, 0), ro=P1), D(b(-18, 42, -8), ra=(-168, 6, -8), rf=-12, rh=(-50, 0, 0), ro=P1)),
    rip=(D(b(-18, -46, 12), ra=(-164, -18, -46), rf=-54, rh=(-34, 0, 0), ro=C1), D(b(26, 26, -10), ra=(-80, 8, -10), rf=-18, rh=(18, 0, 0), ro=C1), D(b(44, 58, -16), ra=(-22, 46, 12), rf=-34, rh=(30, 0, 0), ro=C1)),
    rake=(D(b(10, -68, 6), ra=(-74, -62, -70), rf=-28, rh=(-30, 0, 0), ro=C1), D(b(18, 30, -4), ra=(-88, 20, -32), rf=-16, rh=(10, 0, 0), ro=C1), D(b(22, 76, -8), ra=(-66, 82, -8), rf=-52, rh=(26, 0, 0), ro=C1)),
    gut=(D(b(42, -44, 16), ra=(26, 0, -34), rf=-34, rh=(-20, 0, 0), ro=C1), D(b(2, 32, -8), ra=(-108, 12, -20), rf=-22, rh=(14, 0, 0), ro=C1), D(b(-20, 54, -14), ra=(-170, 26, -12), rf=-18, rh=(26, 0, 0), ro=C1)),
    drill=(D(b(2, -70, 10), ra=(8, 46, -44), rf=(-132, -110, 0)), D(b(20, 58, -8), ra=(-92, -4, 0), rf=(-2, 170, 0)), D(b(28, 74, -10), ra=(-80, 14, 4), rf=(-16, 230, 0))),
    back=(D(b(8, 66, 2), ra=(-66, 74, 14), rf=-116), D(b(4, -34, -2), ra=(-90, -38, -34), rf=-10), D(b(4, -66, -4), ra=(-74, -78, -56), rf=-14)),
    hay=(D(b(-6, -78, 14), ra=(-14, -44, -98), rf=-66), D(b(30, 44, -8), ra=(-90, 14, -18), rf=-4), D(b(48, 74, -12), ra=(-52, 44, 2), rf=-22)),
    maul=(D(b(-30, -22, 4), ra=(-196, 0, -22), rf=-48), D(b(42, 26, -4), ra=(-66, 6, -2), rf=-4), D(b(58, 34, -6), ra=(-30, 12, 4), rf=-10)),
    jab=(D(b(8, -18), ra=(-44, 24, -10), rf=-124), D(b(11, 24), ra=(-90, 0, 0), rf=-1), D(b(9, 10), ra=(-64, 16, -6), rf=-84)),
    lay=(D(b(-1, -10), ra=(-40, 14, -8), rf=-84, rh=(-10, 0, 0), ro=(.6, 10, 0)), D(b(2, 12), ra=(-86, 4, -2), rf=-14, rh=(-40, 0, 0), ro=(.7, 6, .2)), D(b(1, 10), ra=(-80, 6, -2), rf=-24, rh=(-34, 0, 0), ro=(.7, 6, .2))),
)
REST2 = [None]     # how the idle hands of the present form look
def blow(k, i, legs, other=None, **kw):
    m = k.startswith('-'); p = D(BLOW[k.lstrip('-')][i]); p = flip(p) if m else p; o = D(other or {})
    for a in (('ra', 'rf', 'rh', 'ro') if m else ('la', 'lf', 'lh', 'lo')):
        if a in o: p[a] = o[a]
    if not o:
        rest = [D(la=(-54, 12, 20), lf=-98), D(la=(20, -8, 26), lf=-92), D(la=(-10, 0, 26), lf=-96)][i]; p.update(flip(rest) if m else rest)
    q = D(REST2[0] or {}); q.update(legs); q.update(p); q.update(kw); return q
def hk(k, i, arms=None, **kw): q = D(REST2[0] or {}); q.update(W.hk(k, i, arms, **kw)); return q
HK.update(     # sweep: down on one hand, the leg along the ground; axe: over the top; flash: over his own head; fly: both feet off the ground, the knee tucked
    sweep=(D(b(26, -30, -6), rl=(-40, 0, -50), rs=96, ll=(-62, 0, 10), ls=112, hipR=(0, -30, 0)), D(b(30, 0, 18), rl=(-62, 6, -34), rs=4, ll=(-66, 0, 12), ls=118, hipR=(0, 40, 0)), D(b(28, 10, 12), rl=(-60, 30, -10), rs=20, ll=(-64, 0, 12), ls=112, hipR=(0, 70, 0))),
    axe=(D(b(-22, 0), rl=(-160, 0, -4), rs=8, ll=(8, 0, 8), ls=10, hipR=(-14, 0, 0)), D(b(26, 6), rl=(-62, 0, -4), rs=4, ll=(8, 0, 8), ls=34, hipR=(8, 0, 0)), D(b(34, 8), rl=(-34, 0, -4), rs=30, ll=(10, 0, 10), ls=50, hipR=(10, 0, 0))),
    back=(D(b(16, 40, 0), rl=(-70, 0, -10), rs=120, ll=(-10, 0, 10), ls=30, hipR=(8, -30, 0)), D(b(34, -8, 4), rl=(66, 0, -4), rs=3, ll=(-26, 0, 8), ls=12, hipR=(30, 10, 0)), D(b(20, -20, 0), rl=(0, 0, -8), rs=80, ll=(-12, 0, 8), ls=26, hipR=(12, 20, 0))),
)
def chain(name, items, start=None, end=None, wrap=None, home=True, **kw):
    """(tick, pose) is a pose; (tick, load, contact, after) is a blow, loaded out of whatever came before it and run through"""
    L = LEN[name]; ks = [(0, D(start, root=(0, 0, 0)))] if start else []; was = 0; f = None
    beats = [x[0] for x in items]
    for n, it in enumerate(items):
        t = it[0]; nx = beats[n + 1] if n + 1 < len(items) else 99
        if len(it) == 2: ks.append(it); was = t; f = it[1]; continue
        _, w, h, f = it; tw = t - max(1.4, min(3.4, (t - was) * .52)) if n else t * .5
        if tw > was + .4 or not n: ks.append((tw, weight(w, 0, -.9, -1.5)))
        ks.append((t - .15, weight(h, 0, -.4, 1.9))); far = {c: tuple(a + (a - q) * .05 for a, q in zip(V(h[c]), V(w.get(c, h[c])))) for c in ('body', 'hipR') if c in h}
        if nx - t > 1.8: ks.append((t + .9, weight(D(h, **far), 0, -.5, 2.3)))
        if nx - t > 4.4: ks.append((t + min(2.6, (nx - t) * .42), weight(f, 0, -.4, 1.2)))
        was = t
    if end: ks.append((min(L - 2.4, was + 5), end))
    if home and L - was < 4: ks = [q for q in ks if q[0] < was + 1.2] + [(L, f)]; home = False
    ks = sorted({round(t, 2): k for t, k in ks if t <= L}.items()); go(name, L, ks, wrap=wrap, home=home, **D(D(flap=1.4), **kw)); r = D(f); r['root'] = (0, 0, 0); return r
def B(t, k, l0, l1=None, l2=None, other=None, **kw): l1 = l1 or l0; l2 = l2 or l1; return (t, blow(k, 0, l0, other, **kw), blow(k, 1, l1, other, **kw), blow(k, 2, l2, other, **kw))
def K(t, k, arms=None, **kw): return (t, hk(k, 0, arms, **kw), hk(k, 1, arms, **kw), hk(k, 2, arms, **kw))
def T(it, *ys, x=0):
    """the same blow in a turning body: one yaw for each of its poses"""
    ys = list(ys) + [ys[-1]] * 3; return (it[0],) + tuple(turn(p, y, x) for p, y in zip(it[1:], ys))
def both(legs, x, ra, rf, rh=(0, 0, 0), o=None, h=None, **k): ra = V(ra); q = D(REST2[0] or {}); q.update(D(legs, body=(x, 0, 0), head=h or (-x * .5, 0, 0), ra=ra, rf=rf, la=(ra[0], -ra[1], -ra[2]), lf=rf, rh=rh, lh=rh)); q.update(o or {}); q.update(k); return q
def A(legs, body, ra, rf, la, lf, h=None, **k): q = D(REST2[0] or {}); q.update(D(legs, body=body, head=h or (-body[0] * .5, -body[1] * .9, -body[2] * .5), ra=ra, rf=rf, la=la, lf=lf)); q.update(k); return q
LOWS = D(rl=(-52, 0, -26), rs=84, ll=(-48, 0, 26), ls=80, hipP=(0, 0, 0)); LOWF = D(rl=(4, 0, -14), rs=62, ll=(-86, 0, 12), ls=88, hipP=(0, 0, -1))
TUCK = D(rl=(-96, 0, -8), rs=120, ll=(-88, 0, 8), ls=114, hipP=(0, 0, 0)); DIVE = D(rl=(26, 0, -4), rs=10, ll=(14, 0, 5), ls=26, hipP=(0, 0, 0)); PLANT = D(rl=(-30, 0, -20), rs=54, ll=(-46, 0, 22), ls=60, hipP=(0, 0, 0))
BASE = dict(slash1=14, slash2=14, slash3=18, slash4=16, slash5=18, counter=18, smash=22, lunge=14, flurry=24, dash=14, wave=18, cross=22, burst=24, grip=16, signature=24, ultimate=42, clash=10)

# ------------------------------------------------------------------ what every body needs, each in its own manner
def common(S, mode, lean, leap, hang, heavy=False, air=False, li=0.):
    """S finishes a key with the hands of the form"""
    for a in ('rev_jump', 'jump'): go(a, 18, [(0, D(N['idle'])), (2.6, S(D(GATHER, **b(26, 0), lift=0))), (4.6, D(leap, lift=1)), (10, toward(leap, hang, .6)), (18, hang)], home=False, air=True, flap=2.)
    ks = [(0, hang), (5, weight(D(hang, body=(V(hang['body'])[0] + 6, V(hang['body'])[1] - 7, 3), rl=(V(hang['rl'])[0] - 10, 0, -10), ll=(V(hang['ll'])[0] + 9, 0, 10)))), (11, D(hang, body=(V(hang['body'])[0] - 3, V(hang['body'])[1] + 6, -3))), (16, hang)]; go('rev_float', 16, ks, home=False, loop=True, air=True, flap=2.6, wind=16)
    go('land', 7, [(0, S(D(GATHER, **b(22, 0)))), (2, S(D(LOWS if heavy else KNEE, **b(34, 6)))), (4.4, S(D(GATHER, **b(18, 2))))], flap=1.4)
    # out of a fall over the shoulder and onto his feet again; a heavy body stops where it falls
    if air: go('land2', 14, [(0, S(D(HANG, **b(-20, 14), lift=1))), (3, S(D(HANG, **b(-8, -10), lift=.6))), (8, S(D(HANG, **b(4, 0), lift=li)))], air=True, flap=2.)
    elif heavy: go('land2', 14, [(0, S(D(LOWS, **b(40, 0)))), (2, S(A(KNEE, (66, 10, 0), (-70, 0, -14), -10, (-60, 0, 20), -20))), (6, S(A(KNEE, (60, 6, 0), (-66, 0, -14), -14, (-50, 0, 20), -40))), (10, S(D(split(.4), **b(22, 0))))], flap=2.)
    else: go('land2', 14, [(0, S(D(GATHER, **b(30, 12)))), (1.4, turn(A(TUCK, (52, 16, 14), (-120, 30, 0), -40, (-60, -30, 10), -100, lift=1), 0, -50)), (4.4, turn(A(TUCK, (60, 6, 4), (-80, 30, 0), -110, (-80, -30, 0), -110, lift=.4), 0, -190)), (7, turn(S(D(KNEE, **b(48, 6))), 0, -352)), (10, turn(S(D(split(.55), **b(24, 0))), 0, -360))], wrap=8.4, flap=2.2)
    go('hurt', 8, [(1.1, S(D(split(.3, 'r'), **b(-18, 34, 10)))), (3.6, S(D(GATHER, **b(16, 12))))], flap=1.4)
    go('hurt2', 8, [(1.1, S(D(split(.35), body=(6, -46, -14), head=(8, -44, -14)))), (4, S(D(split(.2), body=(12, -20, -4), head=(4, -10, -4))))], flap=1.4)
    go('hurt3', 8, [(1.3, A(GATHER, (52, 0, 0), (-44, 34, 0), -104, (-40, -34, 0), -104, h=(-16, 0, 0))), (4.4, A(GATHER, (34, 4, 0), (-30, 30, 0), -100, (-30, -30, 0), -100))], flap=1.4)
    t = A(D(rl=(-50, 0, -14), rs=70, ll=(-10, 0, 16), ls=50, hipP=(0, 0, 0)), (-26, 0, 10), (-124, 0, -54), -26, (-104, 0, 64), -34, h=(22, 0, 0)); q = {k: V(x) for k, x in t.items()}
    go('tumble', 14, [(0, turn(t, 0, 0)), (3.5, turn(D(t, body=(16, 26, 0), ra=(-60, 0, -80), rl=(-80, 0, -10)), 26, -90, 8)), (7, turn(D(t, la=(-150, 0, 40)), 0, -180)), (10.5, turn(D(t, body=(10, -26, 0), la=(-50, 0, 80), ll=(-60, 0, 10)), -26, -270, -8)), (14, turn(t, 0, -360))], home=False, air=True, loop=True, flap=2.8)
    # thrown against something that does not give way: it takes his breath, he peels off it and falls to his feet
    w = A(D(rl=(-20, 0, -24), rs=30, ll=(-6, 0, 26), ls=20, hipP=(0, 0, 0)), (-20, 0, 0), (-70, -30, -96), -30, (-70, 30, 96), -30, h=(-26, 0, 0), lift=1.4)
    go('wall', 16, [(0, w), (1.6, D(w, body=(6, 0, 0), head=(34, 6, 0), ra=(-30, 0, -70), la=(-30, 0, 70))), (5, D(w, body=(14, 6, 4), head=(24, 0, 6), ra=(0, 0, -34), la=(0, 0, 34), lift=1)), (10, S(D(LOWS, **b(40, 6)))), (13, S(D(split(.3), **b(16, 0))))], home=True, air=True, flap=2.)
    go('clash', 10, [(1, blow('hay', 1, split(.8, 'r'))), (2.6, D(blow('hay', 1, split(.8, 'r')), body=(20, 34, -6))), (4, S(D(split(.7), **b(-24, -20, 6)))), (7, S(D(GATHER, **b(20, 0))))], flap=1.8)

def slip(kind, S):
    if kind == 'water':       # he turns round the blow as a door turns, the hands never stop
        for n, s in (('left', 1), ('right', -1)):
            g = lambda p: p if s > 0 else flip(p)
            go('dodge_' + n, 10, [(1.6, g(blow('outer', 0, LOWF))), (4, turn(g(blow('outer', 1, split(.5), body=(18, -20, 16))), 150 * s)), (6.4, turn(g(blow('outer', 2, split(.35, 'r'), body=(20, -30, 6))), 300 * s)), (8.4, turn(S(D(split(.3), **b(16, 6 * s))), 360 * s))], wrap=8.4, flap=1.7)
        go('dodge_back', 10, [(1.4, A(split(.3), (-34, 10, 0), (-70, 10, -20), -60, (-60, -10, 20), -70, **OPEN)), (4.6, A(split(.7, 'r'), (10, -20, 6), (-50, 0, -30), -60, (-66, 0, 14), -60, **OPEN)), (7.6, S(D(split(.5, 'r'), **b(20, -10))))], flap=1.6)
        go('dodge_forward', 10, [(1.4, A(LOWF, (46, 20, 10), (-40, 10, -10), -80, (-90, 0, 6), -30, **OPEN)), (4.6, A(split(.9, 'r'), (52, -24, -10), (-94, 0, -4), -20, (10, 0, 30), -50, **OPEN)), (7.6, S(D(split(.4), **b(24, 0))))], flap=1.7)
    elif kind == 'beast':     # he drops out of sight
        for n, s in (('left', 1), ('right', -1)):
            g = lambda p: p if s > 0 else flip(p)
            go('dodge_' + n, 10, [(1.4, g(A(LOWS, (60, 20, 26), (-60, 0, -30), -30, (-70, 0, 40), -20, **CLAW))), (4, turn(g(A(WIDE, (66, -30, 34), (-50, 0, -60), -20, (-84, 0, 20), -12, **CLAW)), 40 * s)), (7, S(D(split(.7), **b(44, -30 * s))))], flap=1.8)
        go('dodge_back', 10, [(1, S(D(LOWS, **b(40, 0)))), (4.6, turn(D(A(TUCK, (30, 0, 0), (-90, 0, -40), -40, (-90, 0, 40), -40, **CLAW), lift=9), 0, 180)), (7.6, turn(S(D(LOWS, **b(50, 0))), 0, 360))], wrap=7.6, flap=2.)
        go('dodge_forward', 10, [(1.4, A(LOWF, (70, 0, 0), (-120, 0, -10), -20, (20, 0, 40), -30, **CLAW)), (4.6, A(split(1., 'r'), (76, 0, 0), (20, 0, -40), -30, (-124, 0, 10), -20, **CLAW)), (7.6, S(D(split(.7), **b(46, 0))))], flap=2.)
    elif kind == 'wheel':     # over one hand
        for n, s in (('left', 1), ('right', -1)):
            g = lambda p: p if s > 0 else flip(p); w = D(rl=(-20, 0, -50), rs=20, ll=(-20, 0, 50), ls=20, hipP=(0, 0, 0))
            go('dodge_' + n, 10, [(1.2, S(D(LOWS, **b(40, 0, 20 * s)))), (3.4, turn(both(w, 8, (-150, 0, -50), -10, o=CLAW, lift=3), 0, 0, 120 * s)), (5.4, turn(both(w, 8, (-170, 0, -40), -10, o=CLAW, lift=4), 0, 0, 220 * s)), (8, turn(S(D(LOWS, **b(46, 0))), 0, 0, 360 * s))], wrap=8, flap=2.)
        go('dodge_back', 10, [(1.2, both(LOWS, -20, (-150, 0, -20), -20, o=CLAW)), (3.6, turn(both(HANG, -30, (-184, 0, -10), -6, o=CLAW, lift=6), 0, 160)), (7.6, turn(S(D(LOWS, **b(54, 0))), 0, 360))], wrap=7.6, flap=2.)
        go('dodge_forward', 10, [(1.4, both(LOWS, 74, (-120, 0, -16), -20, o=CLAW)), (4.4, both(D(DIVE, lift=3), 80, (-160, 0, -10), -10, o=CLAW)), (7.4, S(D(LOWS, **b(60, 0))))], flap=2.)
    elif kind == 'drill':     # in a coil, never in a line
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(1.4, S(D(GATHER, **b(20, 50 * s, 14 * s)))), (4.4, turn(both(D(split(.3), lift=2), 14, (-60, 60, 10), -110), 260 * s, 0, 24 * s)), (6.8, turn(both(D(split(.4), lift=.6), 16, (-50, 30, -30), -90), 520 * s, 0, 8 * s)), (8.6, turn(S(D(GATHER, **b(18, 0))), 720 * s))], wrap=8.6, flap=2.2)
        go('dodge_back', 10, [(1.4, S(D(GATHER, **b(24, -40)))), (5, turn(both(D(split(.5, 'r'), lift=2), 10, (-60, 50, 0), -110), -230)), (8, turn(S(D(split(.4), **b(18, 0))), -360))], wrap=8, flap=2.); go('dodge_forward', 10, [(1.4, S(D(GATHER, **b(40, 50)))), (5, turn(both(D(split(.7), lift=1), 40, (-60, 50, 0), -110), 230)), (8, turn(S(D(split(.5), **b(26, 0))), 360))], wrap=8, flap=2.)
    elif kind == 'still':     # the blow passes where he was; nobody saw him go
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(1, S(D(split(.12), body=(4, 26 * s, 20 * s), head=(0, -24 * s, 6 * s)))), (4.6, S(D(split(.12, 'r'), body=(5, 18 * s, 13 * s), head=(0, -16 * s, 4 * s)))), (7.6, S(D(STAND, body=(3, 4 * s, 2 * s), head=(0, -4 * s, 0))))], flap=1.3)
        go('dodge_back', 10, [(1, S(D(split(.15), body=(-32, 4, 0), head=(2, 0, 0)))), (4.6, S(D(split(.2, 'r'), body=(-20, -4, 0), head=(10, 0, 0))))], flap=1.3); go('dodge_forward', 10, [(1, S(D(split(.5), body=(34, 24, 0), head=(-26, -18, 0)))), (4.6, S(D(split(.6, 'r'), body=(28, -18, 0), head=(-20, 14, 0))))], flap=1.4)
    elif kind == 'bull':      # he does not slip, he shoulders the air out of the way; the feet plough
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(1.8, S(D(WIDE, **b(24, 40 * s, 24 * s)))), (5, S(D(LOWS, **b(40, 20 * s, 30 * s)))), (8, S(D(WIDE, **b(26, 0, 4 * s))))], flap=1.5)
        go('dodge_back', 10, [(1.8, S(D(split(.6), **b(-14, 0)))), (5, S(D(LOWF, **b(42, 0)))), (8, S(D(WIDE, **b(26, 0))))], flap=1.5); go('dodge_forward', 10, [(1.8, S(D(split(.7), **b(56, 50, 0)))), (5, S(D(split(.9, 'r'), **b(60, 44, 0)))), (8, S(D(WIDE, **b(30, 0))))], flap=1.6)
    elif kind == 'wing':      # one beat of the wings
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(1.4, S(D(HANG, body=(20, 10 * s, 10 * s), head=(-14, 0, 0), lift=1, **wings(58, 6, 24)))), (4, S(D(HANG, body=(14, 24 * s, 46 * s), head=(0, -14 * s, -34 * s), lift=3, **wings(-34, 10, -20)))), (7.6, S(D(HANG, body=(10, 6 * s, 14 * s), head=(-4, 0, -8 * s), lift=2, **wings(16, 0, 10))))], air=True, flap=2.)
        go('dodge_back', 10, [(1.4, S(D(HANG, **b(20, 0), lift=1, **wings(56, 0, 20)))), (4, S(D(HANG, body=(-30, 0, 0), head=(22, 0, 0), lift=3, **wings(10, -46, 0, -20)))), (7.6, S(D(HANG, body=(-8, 0, 0), head=(6, 0, 0), lift=2, **wings(20, 0))))], air=True, flap=2.); go('dodge_forward', 10, [(1.4, S(D(HANG, **b(10, 0), lift=1, **wings(60, 0, 24)))), (4, S(D(DIVE, **b(66, 0), lift=3, **wings(-30, 34, -20, 20)))), (7.6, S(D(HANG, **b(30, 0), lift=2, **wings(20, 0))))], air=True, flap=2.)
    else:                     # space is moved, not he
        for n, s in (('left', 1), ('right', -1)): go('dodge_' + n, 10, [(2, S(D(HANG, body=(2, 12 * s, 9 * s), head=(0, -10 * s, -6 * s), lift=1.6))), (6.4, S(D(HANG, body=(2, 6 * s, 4 * s), head=(0, -5 * s, -3 * s), lift=1.6)))], air=True, flap=1.6)
        go('dodge_back', 10, [(2, S(D(HANG, body=(-10, 0, 0), head=(8, 0, 0), lift=1.6))), (6.4, S(D(HANG, body=(-6, 0, 0), head=(5, 0, 0), lift=1.6)))], air=True, flap=1.6); go('dodge_forward', 10, [(2, S(D(HANG, body=(18, 0, 0), head=(-14, 0, 0), lift=1.6))), (6.4, S(D(HANG, body=(10, 0, 0), head=(-8, 0, 0), lift=1.6)))], air=True, flap=1.6)

def block(X, Y):
    go('guard', 32, [(0, X), (8, D(X, body=(V(X['body'])[0] + 2.5, V(X['body'])[1] + 1, 0))), (16, X), (24, D(X, body=(V(X['body'])[0] - 1.5, V(X['body'])[1] - 1, 0))), (32, X)], home=False, loop=True, flap=.8, air='lift' in X); go('parry', 8, [(0, X), (1.3, weight(D(X, body=(V(X['body'])[0] - 9, V(X['body'])[1], 0)), 0, -.6, -1.6)), (3.2, Y)], flap=1.6, air='lift' in X)
def idle(g, deep, sway, look, arm, lift=0., air=False): breathe((('rev_idle', 50), ('idle', 60)), g, deep=deep, sway=sway, look=look, arm=arm, lift=lift, air=air)
def runs(run, walk, lean, small=1., bounce=1., wl=3, ws=1., ex=None):
    f = lambda a: (lambda w: D(REST2[0] or {}, **a(w)))
    gait('rev_run', 8, True, f(run), lean, bounce, small); gait('run', 10, True, f(run), lean, bounce, small); gait('rev_walk', 13, False, f(walk), wl, 1., ws); gait('walk', 14, False, f(walk), wl, 1., ws)
def gallop(name, length, reach=1.):
    """hands down, feet through them, and off the ground in between"""
    H = lambda pitch, x, ra, rf, la, lf, rl, rs, ll, ls, li, hd: D(REST2[0] or {}, hipR=(pitch, 0, 0), body=(x, 0, 0), head=(hd, 0, 0), ra=(ra, 0, -12), rf=rf, la=(la, 0, 12), lf=lf, rl=(rl, 0, -8), rs=rs, ll=(ll, 0, 8), ls=ls, lift=li, hipP=(0, 0, 0), rh=(-40, 0, 0), lh=(-40, 0, 0), **CLAW)
    k = [(0, H(16, 70, -104, -4, -92, -12, -104 * reach, 70, -92 * reach, 80, 0, -62)), (.22, H(22, 64, -62, -4, -48, -10, -76, 62, -58, 52, .2, -64)), (.5, H(20, 44, 6, -50, -12, -44, 12, 18, 0, 26, 2.2, -50)), (.75, H(8, 50, -146, -22, -130, -34, 10, 62, -4, 74, 3., -44)), (1, H(16, 70, -104, -4, -92, -12, -104 * reach, 70, -92 * reach, 80, 0, -62))]
    go(name, length, [(t * length, p) for t, p in k], home=False, loop=True, flap=1.7, wind=12)

# ================================================================== 0 human: water that breaks rock
def human():
    S0 = D(ra=(-52, 16, -12), rf=-62, rh=(-22, 0, 0), la=(-26, -4, 16), lf=-88, lh=(-16, 0, 0), ro=P1, lo=P1); REST2[0] = D(ro=P1, lo=P1); S = lambda p: D(S0, **p)
    idle(D(split(.24, 'r'), body=(12, -20, 0), head=(-7, 18, 0), ra=(-62, 10, -14), rf=-44, rh=(-30, 0, 0), la=(-18, -8, 16), lf=-84, lh=(-26, 0, 0), ro=P1, lo=P1), 2.6, 2., 3, 3.4)
    runs(lambda w: D(ra=(38 + 9 * w, 8, -20), rf=-20, la=(38 - 9 * w, -8, 20), lf=-20, rh=(-14, 0, 0), lh=(-14, 0, 0)), lambda w: D(ra=(6 + 16 * w, 0, -12), rf=-26, la=(6 - 16 * w, 0, 12), lf=-26, ro=(.5, 14, 0), lo=(.5, 14, 0)), 32)
    common(S, 'm', 20, A(D(rl=(-78, 0, -8), rs=100, ll=(14, 0, 8), ls=36, hipP=(0, 0, 0)), (12, 12, 0), (-90, 0, -24), -40, (20, 0, 34), -40), A(AIR, (10, 6, 0), (-46, 0, -50), -40, (-30, 0, 44), -50)); slip('water', S)
    X = A(split(.3, 'r'), (10, -14, 0), (-84, 6, -8), -50, (-60, -20, 6), -100, rh=(-40, 0, 0), lh=(-40, 0, 0)); block(X, blow('outer', 1, split(.4, 'r')))
    e = chain('slash1', [B(4, 'outer', split(.2, 'r'), split(.4, 'r')), B(8, '-palm', split(.3), split(.8))])
    e = chain('slash2', [B(4, '-inner', split(.4), split(.4)), B(8, 'elbow', split(.3, 'r'), split(.75, 'r'))], start=e)
    e = chain('slash3', [T(B(6, '-outer', LOWF, LOWS), 0, 90, 150), T(B(11, 'rising', KNEE, split(.5, 'r')), 230, 350, 362)], start=e, wrap=13.5, end=turn(S(split(.3, 'r')), 360))
    e = chain('slash4', [K(5, 'low'), B(9, '-rising', KNEE, split(.2), lift=0)], start=e)
    pour = lambda k: both(split(.2 + .6 * k), -6 + 22 * k, (-40 - 48 * k, 34 - 30 * k, -20), -120 + 114 * k, (-74, 0, 0))
    chain('slash5', [(2.4, A(GATHER, (10, -30, 6), (-10, -20, -50), -40, (-100, 10, 20), -50)), (5.6, A(GATHER, (0, -14, 0), (20, 0, -30), -110, (4, 0, 30), -120)), (8.8, pour(1)), (10.4, weight(pour(1.04), 0, 0, 1.4)), (13, pour(.8))], start=e, flap=1.6)
    # turn it aside, the elbow into the belly, the foot under the chin
    chain('counter', [(2.6, blow('outer', 1, split(.4, 'r'), body=(8, -30, 8))), B(6, 'elbow', LOWF, split(.9, 'r')), K(10, '-rise')], flap=1.7)
    go('dash', 14, [(1.6, A(LOWF, (40, 30, 10), (-60, 40, 0), -60, (30, 0, 30), -50)), (4.4, A(split(1.), (46, -30, -10), (-94, -6, -8), -14, (44, 0, 30), -20)), (7.4, A(split(1., 'r'), (40, 26, 8), (40, 0, -30), -24, (-90, 6, 8), -20)), (10.4, S(D(split(.6, 'r'), **b(22, -10))))], flap=2.1, wind=10)
    go('wave', 18, [(3, A(LOWS, (28, -50, 12), (30, -10, -40), -30, (-30, 0, 30), -80)), (6.6, A(LOWS, (22, -70, 16), (40, -20, -52), -20, (-40, 10, 30), -80)), (9, A(split(.8), (12, 34, -8), (-96, -4, -10), -10, (10, 0, 40), -50, rh=(-30, 0, 0))), (11.4, A(split(.8), (6, 66, -12), (-110, 50, -30), -14, (24, 0, 44), -40, rh=(-10, 0, 0))), (14.4, S(D(split(.4), **b(12, 20))))], flap=1.9)
    chain('cross', [B(7, 'elbow', split(.2, 'r'), split(.8, 'r')), T(B(13, '-elbow', GATHER, split(.8)), 180, 350, 362)], wrap=16, flap=1.8)
    ci = lambda q, y: turn(A(LOWS, (14, 0, 0), (-70, 40 * q, -20), -30, (-70, 40 * q, 20), -30, rh=(-50, 0, 0), lh=(-50, 0, 0)), y)
    go('burst', 24, [(3, A(LOWS, (30, -30, 0), (-40, 40, 0), -90, (-40, -40, 0), -90)), (6, ci(1, 120)), (9, ci(-1, 240)), (12, ci(1, 360)), (15, ci(-1, 540)), (18, turn(both(LOWS, 20, (-70, -40, -60), -8, (-70, 0, 0)), 720)), (21, turn(S(D(split(.3), **b(14, 0))), 720))], wrap=21, flap=2.2)
    go('grip', 16, [(2.6, blow('outer', 0, split(.3, 'r'))), (6, A(split(.6, 'r'), (16, 20, 0), (-88, 6, 0), -14, (-84, -10, 4), -40, ro=(0, 0, 0))), (8.4, A(LOWF, (34, -50, 0), (-80, -30, -20), -70, (-70, 0, 0), -80, ro=(0, 0, 0), lo=(0, 0, 0))), (11, turn(A(split(.6), (56, -30, 0), (-60, 0, 0), -20, (-56, 0, 0), -30, ro=(0, 0, 0), lo=(0, 0, 0)), -170)), (13, turn(S(D(split(.4), **b(30, 0))), -180))], home=False, wrap=15.8, flap=1.8)
    go('smash', 22, [(3, S(D(LOWS, **b(46, -20)))), (7, D(blow('maul', 0, D(TUCK)), lift=8, ro=(0, 0, 0))), (11.2, D(blow('maul', 0, D(TUCK), body=(-38, -34, 8)), lift=7, ro=(0, 0, 0))), (13, D(blow('maul', 1, KNEE), ro=(0, 0, 0))), (14.4, D(blow('maul', 2, KNEE), ro=(0, 0, 0))), (18, D(blow('maul', 2, KNEE, body=(50, 24, 0)), ro=(0, 0, 0)))], flap=1.9)
    chain('lunge', [B(6, 'palm', LOWF, split(1., 'r'))], flap=2.)
    chain('flurry', [B(4, 'palm', split(.3), split(.5, 'r')), B(6, '-palm', split(.5, 'r')), B(8, 'inner', split(.5, 'r')), B(10, '-rising', split(.4), split(.3)), B(12, 'palm', split(.4, 'r')), B(14, '-elbow', split(.4), split(.7)), K(17, 'side'), B(20.6, '-palm', GATHER, split(.9))], flap=1.7)
    # the hands draw one circle after the other: whatever comes in goes out again somewhere else
    fl = lambda q, legs=LOWS: A(legs, (10, 24 * math.sin(q), 6 * math.cos(q)), (-74 + 26 * math.cos(q), 30 * math.sin(q), -16 - 14 * math.sin(q)), -52 - 18 * math.sin(q), (-74 - 26 * math.cos(q), 30 * math.sin(q), 16 - 14 * math.sin(q)), -52 + 18 * math.sin(q), rh=(-36, 0, 0), lh=(-36, 0, 0))
    go('signature', 24, [(2 + i * 2, fl(i * 1.3)) for i in range(8)] + [(18.4, blow('palm', 0, split(.3))), (20, blow('palm', 1, split(.8, 'r')))], flap=1.8, wind=6)
    chain('ultimate', [(4, fl(0)), B(8, 'inner', split(.3, 'r')), B(11, '-outer', split(.3)), B(14, 'palm', split(.4, 'r')), B(17, '-palm', split(.5)), B(20, 'elbow', split(.4, 'r'), split(.7, 'r')), B(23, '-rising', KNEE, split(.3)), K(26, 'side'), (29.6, D(blow('hay', 0, LOWF), ro=(0, 0, 0))), (33, D(blow('fist', 1, split(1., 'r')), ro=(0, 0, 0))), (35.4, D(blow('fist', 2, split(1., 'r')), ro=(0, 0, 0)))], flap=1.8, wind=8)
    up = D(AIR, lift=1.6); chain('execution', [B(8, 'outer', split(.3, 'r')), B(14, 'elbow', LOWF, split(.9, 'r')), K(20, '-rise'), (24, S(D(LOWS, **b(44, 0)))), (27, turn(both(D(DIVE, lift=2), -10, (-150, 0, -20), -20), 120)), T(B(30, 'rising', up), 200, 360, 380), T(B(34, '-rising', up), 420, 540, 560), T(B(38, 'palm', up), 600, 720, 740), T(B(42, '-palm', up), 780, 900, 920), T(K(46, 'high', lift=2), 960, 1080, 1090),
        (52, turn(both(D(TUCK, lift=2), 20, (-60, 40, 0), -110), 1200, -120)), (58, turn(both(D(HANG, lift=2), -20, (-186, 0, -14), -20), 1440, -360)), (67, turn(D(blow('maul', 0, D(TUCK, lift=2), body=(-38, -30, 0)), ro=(0, 0, 0)), 1440, -360)), (72, turn(D(blow('maul', 1, KNEE), ro=(0, 0, 0)), 1440, -360)), (75, turn(D(blow('maul', 2, KNEE), ro=(0, 0, 0)), 1440, -360)), (84, turn(D(blow('maul', 2, KNEE, body=(44, 20, 0)), ro=(0, 0, 0)), 1440, -360)), (92, turn(S(split(.3, 'r')), 1440, -360))], wrap=93, flap=1.9, wind=6)

# ================================================================== 1 red: the hunter hunts
def red():
    S0 = D(ra=(-34, -12, -34), rf=-46, rh=(-24, 0, 0), la=(-46, 14, 34), lf=-40, lh=(-24, 0, 0), **CLAW); REST2[0] = CLAW; S = lambda p: D(S0, **p)
    idle(D(split(.5), body=(34, 14, 4), head=(-26, -12, -8), ra=(-16, -6, -32), rf=-26, rh=(-20, 0, 0), la=(-34, 4, 26), lf=-22, lh=(-20, 0, 0), **CLAW), 4., 3.4, 8, 5.)
    runs(lambda w: D(ra=(-28 + 56 * w, -10, -28), rf=-26, la=(-28 - 56 * w, 10, 28), lf=-26, rh=(-24, 0, 0), lh=(-24, 0, 0)), lambda w: D(ra=(-14 + 20 * w, -8, -26), rf=-24, la=(-14 - 20 * w, 8, 26), lf=-24), 54, 1.05, 1.1, 26, 1.1)
    common(S, 'm', 40, A(D(rl=(-100, 0, -14), rs=120, ll=(24, 0, 10), ls=50, hipP=(0, 0, 0)), (40, 0, 0), (-150, 0, -30), -40, (-130, 0, 40), -50), A(D(TUCK, rl=(-60, 0, -14), rs=90), (34, 0, 0), (-110, -10, -44), -40, (-90, 10, 50), -40)); slip('beast', S)
    X = both(D(split(.6)), 38, (-96, 30, -4), -84, (-20, 0, 0)); block(X, blow('rake', 1, split(.7, 'r'), body=(26, 10, 0)))
    e = chain('slash1', [B(4, 'rake', split(.5), split(.8, 'r')), B(8, '-rip', split(.4, 'r'), split(.9))])
    e = chain('slash2', [K(4, 'knee'), B(8, '-maul', split(.4, 'r'), split(.9))], start=e)
    e = chain('slash3', [T(K(6, 'sweep'), 0, 120, 200), T(K(11, 'high', lift=3), 300, 380, 420)], start=e, wrap=14, end=turn(S(split(.6)), 360))
    e = chain('slash4', [B(5, 'elbow', LOWF, split(.7, 'r'), body=(30, 50, 0)), (6.6, S(D(LOWS, **b(40, 0)))), (9, turn(both(D(rl=(-130, 0, -4), rs=6, ll=(-70, 0, 8), ls=80, hipP=(0, 0, 0), lift=5), -10, (-60, 0, -70), -20), 0, 80)), (11.6, turn(both(D(TUCK, lift=6), 20, (-60, 0, -60), -40), 0, 260)), (14.4, turn(S(D(LOWS, **b(46, 0))), 0, 360))], start=e, wrap=14.4, home=True, flap=2.)
    snap = lambda k, legs, x: both(legs, x, (-92, -70 + 94 * k, -30), -20 - 20 * k)
    chain('slash5', [(3, S(D(LOWF, **b(60, 0)))), (6.4, snap(0, split(.4), 10)), (8.9, snap(1, split(1.), 44)), (10.6, snap(1.1, split(1.), 50)), (13.6, snap(.8, split(.8), 40))], start=e, flap=1.8)
    chain('counter', [(2.4, A(LOWS, (70, 30, 24), (-40, 0, -50), -30, (-70, 0, 30), -20)), T(B(6, 'gut', LOWF, split(.6, 'r')), 60, 180, 190), T(B(11, '-rip', split(.3, 'r'), split(.9)), 260, 360, 364)], wrap=14, flap=2.)
    go('dash', 14, [(1.4, A(LOWF, (66, 30, 20), (-120, 0, -20), -30, (30, 0, 30), -30)), (4, A(split(1., 'r'), (64, -30, -26), (30, 0, -40), -30, (-120, 0, 20), -30)), (7, A(split(1.), (62, 30, 22), (-120, 0, -20), -30, (30, 0, 30), -30)), (10.4, S(D(split(.8), **b(48, 0))))], flap=2.3, wind=12)
    chain('wave', [(4, D(blow('hay', 0, LOWF), ro=(0, 0, 0))), (7.6, D(blow('hay', 0, LOWF, body=(2, -92, 18)), ro=(0, 0, 0))), (9, D(blow('hay', 1, split(1., 'r')), ro=(0, 0, 0))), (11, D(blow('hay', 2, split(1., 'r')), ro=(0, 0, 0)))], flap=2.)
    chain('cross', [B(7, 'gut', LOWF, split(.7, 'r')), T(B(13, '-rake', split(.3, 'r'), split(.9)), 180, 352, 370)], wrap=16.4, flap=1.9)
    go('burst', 24, [(4, both(LOWS, 58, (-30, 40, 0), -110)), (10, both(LOWS, 66, (-40, 50, 0), -120)), (12, both(WIDE, -34, (-50, -50, -90), -24, h=(-34, 0, 0))), (18, both(WIDE, -28, (-44, -46, -84), -30, h=(-28, 0, 0))), (21, S(D(split(.5), **b(30, 0))))], flap=2.2)
    go('grip', 16, [(3, S(D(LOWF, **b(54, -20)))), (6, both(split(.8), 24, (-104, 10, -14), -24)), (9, both(D(rl=(-116, 0, 0), rs=132, ll=(10, 0, 8), ls=6, hipP=(0, 0, 0)), 18, (-70, 14, -20), -70)), (11, both(D(rl=(-116, 0, 0), rs=132, ll=(12, 0, 8), ls=4, hipP=(0, 0, 0)), 26, (-60, 14, -20), -76)), (13, both(split(.7), 58, (-40, 0, -10), -20))], flap=1.8)
    go('smash', 22, [(3, S(D(LOWS, **b(60, 0)))), (7, turn(both(D(TUCK, lift=9), 20, (-150, 0, -30), -60), 0, -120)), (11, turn(both(D(TUCK, lift=7), -34, (-190, 0, -16), -50), 0, -350)), (13, turn(both(KNEE, 58, (-70, 6, 0), -6, (10, 0, 0)), 0, -360)), (18, turn(both(KNEE, 52, (-60, 10, 0), -16), 0, -360))], wrap=13.6, flap=2.1)
    chain('lunge', [(2.4, S(D(LOWF, **b(70, -20)))), B(6, 'rip', D(split(.8)), split(1., 'r'))], flap=2.2)
    chain('flurry', [B(4, 'rake', split(.5), split(.7, 'r')), B(6, '-rake', split(.6, 'r'), split(.7)), B(8, 'gut', split(.6), split(.5, 'r')), K(10.4, '-knee'), B(12.6, 'elbow', split(.4, 'r'), split(.7, 'r')), B(14.6, '-rip', split(.5, 'r'), split(.8)), T(K(17, 'sweep'), 60, 200, 260), T(B(20.6, 'rip', LOWF, split(1., 'r')), 330, 360, 364)], wrap=22.6, flap=1.9)
    chain('signature', [(2, A(LOWS, (74, 0, 20), (-60, 0, -30), -20, (-70, 0, 40), -20)), (4.4, A(DIVE, (70, 40, 0), (30, 0, -30), -20, (30, 0, 30), -20)), B(11, 'rip', D(LOWF), split(1., 'r')), B(15, '-rip', split(.4, 'r'), split(.9))], flap=2.1)
    chain('ultimate', [(4, S(D(LOWS, **b(66, 20)))), B(8, 'rake', split(.6), split(1., 'r')), B(12, '-rake', split(.6, 'r'), split(1.)), B(16, 'gut', split(.6), split(1., 'r')), B(20, '-rip', split(.6, 'r'), split(1.)), T(B(24, 'rake', split(.6), split(1., 'r')), 180, 360, 370), (28, turn(both(D(TUCK, lift=6), -30, (-190, 0, -30), -40), 360)), (32, turn(both(split(1.), 56, (-64, 30, 0), -10), 360)), (35, turn(both(split(1.), 60, (-30, 50, 10), -30), 360))], wrap=39, flap=2., wind=10)
    dg = lambda x=0: A(split(1.), (54, 40 + x, 0), (-60, -30, -40), -10, (30, 0, 40), -40, h=(-34, -30, 0))
    chain('execution', [B(6, 'rake', split(.6), split(.9, 'r')), B(10, '-rip', split(.4, 'r'), split(.9)), (13, S(D(LOWS, **b(74, 0)))), T(B(16, 'rake', split(.9), split(1., 'r')), 0, 60, 90), T(B(22, '-rake', split(.9, 'r'), split(1.)), 120, 200, 230), T(B(28, 'gut', split(.9), split(1., 'r')), 270, 340, 360), T(B(34, '-rip', split(.9, 'r'), split(1.)), 420, 520, 540), (38, turn(S(D(LOWF, **b(60, 0))), 700)), (41, turn(dg(), 720)), (45, turn(flip(D(dg(4), ra=(30, 0, -40), la=(-60, 30, 40))), 720)), (49, turn(dg(), 720)), (53, turn(dg(6), 720)),
        (56, turn(blow('gut', 1, split(.5, 'r')), 720)), (59, turn(blow('gut', 2, STAND), 720)), (62, turn(S(D(LOWS, **b(66, 0))), 720)), (65, turn(both(D(DIVE, lift=2), 0, (-180, -20, -30), -20), 720)), (69, turn(both(D(TUCK, lift=2), -40, (-196, -24, -40), -40), 720)), (70.6, turn(both(D(KNEE), 60, (-66, 16, 0), -6), 720)), (74, turn(both(KNEE, 64, (-40, 40, 10), -20), 720)), (84, turn(both(KNEE, 50, (-30, 30, 0), -30, h=(-44, 0, 0)), 720))], wrap=90, flap=2., wind=8)

# ================================================================== 2 half monster: what is left of the man holds on by a bandage
def half():
    S0 = D(ra=(-40, -10, -40), rf=-40, rh=(-30, 0, 0), la=(-30, 10, 44), lf=-50, lh=(-30, 0, 0), **CLAW); REST2[0] = CLAW; S = lambda p: D(S0, **p)
    idle(D(LOWS, body=(52, 8, -4), head=(-44, -8, 6), ra=(-44, 0, -20), rf=-16, rh=(-20, 0, 0), la=(-34, 0, 26), lf=-30, lh=(-10, 0, 0), **CLAW), 5., 4., 12, 4.)
    gallop('rev_run', 8, 1.); gallop('run', 10, .92)
    f = lambda w: D(CLAW, ra=(-40 + 26 * w, 0, -18), rf=-16, la=(-40 - 26 * w, 0, 18), lf=-16, rh=(-20, 0, 0), lh=(-20, 0, 0)); gait('rev_walk', 13, False, f, 50, 1., 1.15); gait('walk', 14, False, f, 50, 1., 1.15)
    common(S, 'm', 50, both(D(TUCK), 60, (-140, 0, -20), -30), both(D(TUCK, rl=(-50, 0, -20), rs=80, ll=(-70, 0, 20)), 46, (-120, -10, -40), -30)); slip('wheel', S)
    X = both(LOWS, 40, (-104, 36, 0), -80, (20, 0, 0)); block(X, both(LOWS, 20, (-80, -40, -60), -20))
    e = chain('slash1', [B(4, 'rip', LOWF, split(.8, 'r')), B(8, '-rip', split(.4, 'r'), split(.9))])
    sci = lambda k, legs, x: both(legs, x, (-100 + 20 * k, -66 + 110 * k, -40 + 30 * k), -16 - 20 * k)
    e = chain('slash2', [(2, sci(0, split(.4), 6)), (3.9, sci(1, split(.8), 40)), (4.9, sci(1.1, split(.8), 44)), K(8, 'back')], start=e)
    e = chain('slash3', [T(B(6, 'rake', LOWS), 0, 200, 260), T(B(11, '-rake', D(TUCK, lift=3), D(split(.6), lift=2)), 420, 700, 720)], start=e, wrap=13.6, end=turn(S(LOWS), 720), flap=2.)
    e = chain('slash4', [B(5, 'gut', LOWS, split(.6, 'r')), B(9, '-gut', LOWS, D(split(.2), lift=2))], start=e)
    chain('slash5', [(2.6, S(D(LOWS, **b(70, 0)))), (6, both(D(TUCK, lift=7), 0, (-190, -10, -40), -50)), (7.6, both(D(TUCK, lift=6), -20, (-196, -14, -46), -50)), (9, both(LOWF, 66, (-60, 20, 0), -8)), (11.4, both(LOWF, 72, (-20, 40, 10), -20))], start=e, flap=1.9)
    chain('counter', [(2.4, X), B(6, '-gut', LOWS, split(.6)), T(B(11, 'rake', LOWS, split(.9, 'r')), 200, 356, 370)], wrap=14, flap=2.)
    go('dash', 14, [(1.4, both(LOWS, 74, (-110, 0, -10), -10)), (4, both(D(DIVE, lift=2), 70, (-160, 0, -10), -10)), (7, both(D(LOWS), 76, (-90, 0, -10), -10)), (10.4, S(D(LOWS, **b(60, 0))))], flap=2.4, wind=12)
    chain('wave', [(3.4, S(D(LOWS, **b(74, -40)))), (7.2, blow('gut', 0, LOWS, body=(66, -60, 20))), (9, blow('gut', 1, split(.9, 'r'))), (10.8, blow('gut', 2, split(.7, 'r'), lift=1)), (14, S(D(split(.5), **b(20, 30))))], flap=2.)
    chain('cross', [(5, sci(0, LOWF, 0)), (6.9, sci(1, split(.9), 44)), (8, sci(1.12, split(.9), 48)), (11, D(sci(1.12, LOWS, 60), ra=(-70, 60, 20), la=(-70, -60, -20))), (12.9, sci(-.1, split(.9, 'r'), -6)), (15, sci(-.2, split(.9, 'r'), -14))], flap=1.9)
    sp = lambda y, li, k=0: turn(both(D(split(.3), lift=li), 20 + k, (-88, -50, -80), -8, (0, 0, 0)), y, 0, 8)
    go('burst', 24, [(3, S(D(LOWS, **b(60, -50))))] + [(6 + i * 3, sp(300 * (i + 1), 1.5 + i * .4, 4 * (i % 2))) for i in range(5)] + [(21, turn(S(D(LOWS, **b(60, 0))), 1800))], wrap=21, flap=2.6, wind=10)
    go('grip', 16, [(3, S(D(LOWF, **b(60, -30)))), (6, A(split(.9, 'r'), (20, 40, 0), (-104, 0, -6), -8, (10, 0, 40), -60)), (8.6, A(split(.6, 'r'), (-14, 20, 0), (-150, 0, -10), -20, (0, 0, 40), -60)), (11, A(LOWF, (76, 20, 0), (-50, 0, -4), -6, (-20, 0, 40), -60)), (13.4, A(LOWF, (74, 20, 0), (-46, 0, -4), -10, (-20, 0, 40), -60))], flap=1.8)
    go('smash', 22, [(3, S(D(LOWS, **b(74, 0)))), (7, both(D(DIVE, lift=9), -20, (-180, -20, -30), -30)), (11.2, both(D(TUCK, lift=8), -40, (-196, -20, -40), -60)), (13, both(LOWS, 80, (-60, 10, -10), -6)), (18, both(LOWS, 74, (-50, 14, -14), -14))], flap=2.1)
    chain('lunge', [(2.6, both(LOWS, 78, (-60, 0, -10), -20)), (4.6, both(D(DIVE, lift=3), 60, (-170, -10, -30), -20)), (6, both(D(split(.9), lift=1), 50, (-90, 20, 0), -10)), (8.6, both(split(.9), 60, (-40, 40, 0), -20))], flap=2.2)
    chain('flurry', [B(4, 'rip', LOWF, split(.7, 'r')), B(6, '-rip', split(.5, 'r'), split(.7)), B(8, 'rake', split(.5), split(.7, 'r')), B(10, '-rake', split(.5, 'r'), split(.7)), B(12, 'gut', split(.5), split(.5, 'r')), B(14, '-gut', split(.5, 'r'), split(.5)), T(B(17, 'rake', LOWS), 100, 330, 360), (19, turn(sci(0, split(.5), -10), 360)), (20.8, turn(sci(1, split(1.), 50), 360)), (22.4, turn(sci(1.1, split(1.), 54), 360))], wrap=23.4, flap=2.)
    chain('signature', [B(6, 'rip', LOWF, split(.8, 'r')), B(9, '-rip', split(.5, 'r'), split(.8)), (11, D(blow('hay', 0, LOWF), **CLAW)), (13, D(blow('hay', 1, split(1., 'r')), **CLAW)), (15.6, D(blow('hay', 2, split(1., 'r')), **CLAW))], flap=1.9)
    chain('ultimate', [(3, S(D(LOWS, **b(76, 0)))), B(8, 'rip', LOWF, split(.8, 'r')), B(11, '-rip', split(.5, 'r'), split(.8))] + [(14 + 3 * i, sp(330 * (i + 1), 1 + i * .8, 6 * (i % 2))) for i in range(4)] + [(27, turn(both(D(TUCK, lift=6), -40, (-196, -20, -40), -50), 1440)), (31, turn(both(LOWS, 76, (-60, 26, 0), -6), 1440)), (35, turn(both(LOWS, 74, (-40, 40, 0), -16), 1440))], wrap=38, flap=2.4, wind=12)
    ride = lambda k, i: D(blow(k, i, KNEE), lift=0)
    chain('execution', [(4, both(LOWS, 78, (-60, 0, -10), -20)), (6.4, both(D(DIVE, lift=3), 56, (-170, -10, -30), -20)), (8, both(LOWF, 66, (-70, 10, 0), -10))] + [(12, ride('rip', 0), ride('rip', 1), ride('rip', 2)), (15, ride('-rip', 0), ride('-rip', 1), ride('-rip', 2)), (18, ride('rip', 0), ride('rip', 1), ride('rip', 2)), (22, S(D(LOWS, **b(70, -40))))] + [(26 + 3 * i, sp(330 * (i + 1), 2, 6 * (i % 2))) for i in range(7)]
        + [(48, turn(both(D(TUCK, lift=1), 40, (-60, 30, 0), -100), 2160 + 160)), (52, turn(both(LOWS, 78, (-60, 0, -14), -10), 2520)), (58, turn(both(LOWS, 82, (-60, 0, -14), -16, h=(-60, 0, 0)), 2520)), (62, turn(both(D(DIVE, lift=2), 60, (-170, -20, -40), -20), 2520)), (67, turn(sci(-.1, D(DIVE, lift=2), 0), 2520)), (70, turn(sci(1.1, D(split(1.), lift=.5), 54), 2520)), (74, turn(sci(1.25, D(LOWF), 64), 2520)), (86, turn(both(LOWS, 60, (-30, 0, -30), -20, h=(-60, 10, 0)), 2520))], wrap=92, flap=2.3, wind=10)

# ================================================================== 3 spiral: heel, hip, shoulder, knuckle, all of it turning
def spiral():
    S0 = D(ra=(-56, 26, -14), rf=(-84, -40, 0), la=(-30, -26, 20), lf=(-104, 40, 0), ro=(.3, 10, 0), lo=(.3, 10, 0)); REST2[0] = D(ro=(.3, 10, 0), lo=(.3, 10, 0)); S = lambda p: D(S0, **p)
    idle(D(split(.34, 'r'), body=(12, -34, 0), head=(-6, 32, 0), ra=(-68, 16, -16), rf=(-50, -40, 0), rh=(-10, 0, 0), la=(-6, -20, 20), lf=(-106, 40, 0), ro=P1, lo=(0, 0, 0)), 2.4, 4., 4, 5.)
    runs(lambda w: D(ra=(10 + 50 * w, 34 * w, -20), rf=(-70, 60 * w, 0), la=(10 - 50 * w, 34 * w, 20), lf=(-70, 60 * w, 0)), lambda w: D(ra=(4 + 20 * w, 12 * w, -14), rf=(-34, 20 * w, 0), la=(4 - 20 * w, 12 * w, 14), lf=(-34, 20 * w, 0)), 30, .96)
    common(S, 'm', 20, turn(both(TUCK, 20, (-60, 50, 0), -110), 0), A(AIR, (12, 26, 0), (-70, 40, -10), -70, (-30, -40, 30), -80)); slip('drill', S)
    X = A(split(.4, 'r'), (12, -20, 0), (-88, 26, -8), (-64, 60, 0), (-76, -26, 6), (-90, -60, 0)); block(X, A(split(.5, 'r'), (10, 26, 0), (-84, -20, -30), (-40, 160, 0), (-60, 30, 20), (-90, 90, 0)))
    e = chain('slash1', [B(4, 'drill', split(.2), split(.6, 'r')), T(B(8, '-back', split(.4, 'r'), split(.8)), 160, 348, 362)], wrap=11, end=turn(S(split(.3)), 360))
    e = chain('slash2', [K(4, 'high'), T(K(8, '-high', lift=1), 60, 340, 366)], start=e, wrap=11, end=turn(S(split(.3, 'r')), 360))
    e = chain('slash3', [T(B(6, '-elbow', GATHER, split(.6)), -100, 0, 20), T(B(11, 'drill', LOWF, split(.9, 'r')), 200, 360, 364)], start=e, wrap=14, end=turn(S(split(.3, 'r')), 360))
    e = chain('slash4', [T(K(5, 'sweep'), 0, 160, 260), T(B(9, 'upper', LOWS, D(HANG, lift=3)), 300, 700, 720), (12, turn(blow('upper', 2, D(HANG, lift=4)), 1000)), (14.6, turn(S(D(GATHER, **b(20, 0))), 1080))], start=e, wrap=14.6, home=True, flap=2.1)
    coil = blow('drill', 0, LOWF, body=(8, -96, 14)); chain('slash5', [(3.4, toward(S(split(.3)), coil, .7)), (7, coil), (8.9, weight(blow('drill', 1, split(1., 'r')), 0, 0, 1.5)), (11, blow('drill', 2, split(1., 'r')))], start=e, flap=1.8)
    chain('counter', [(2.6, blow('outer', 1, split(.4, 'r'))), T(B(6, '-elbow', GATHER, split(.7)), 90, 350, 360), T(K(11, 'high', lift=1), 500, 700, 730)], wrap=14.6, flap=2.)
    dr = lambda y, li=1.: turn(A(DIVE, (76, 0, 0), (-170, 10, 0), (-10, 90, 0), (30, 0, 20), -30, h=(-50, 0, 0), lift=li), y)
    go('dash', 14, [(1.6, blow('drill', 0, LOWF, body=(30, -60, 0))), (4.4, A(DIVE, (72, 20, 0), (-168, 4, -6), (-8, 120, 0), (30, 0, 20), -30, lift=2)), (7, A(DIVE, (72, -20, 0), (-168, 4, -6), (-8, 420, 0), (30, 0, 20), -30, lift=2)), (10.4, S(D(split(.7), rf=(-60, 360, 0), **b(30, 0))))], flap=2.4, wind=14)
    go('wave', 18, [(3.4, turn(both(GATHER, 14, (-60, 50, 0), -110), -90)), (6.6, turn(blow('drill', 0, LOWF), 200)), (9, turn(blow('drill', 1, split(.9, 'r')), 360)), (11.6, turn(blow('drill', 2, split(.9, 'r')), 366)), (15, turn(S(split(.4, 'r')), 360))], wrap=16, flap=2.1)
    chain('cross', [T(B(7, 'drill', LOWF, split(.8, 'r')), 0, 0, 10), T(B(13, '-drill', split(.3, 'r'), split(.9)), 200, 360, 366)], wrap=17, flap=2.)
    vo = lambda y, k: turn(both(split(.25), 10, (-50 - 40 * k, 50 - 90 * k, -10 - 50 * k), -100 + 80 * k, (-40, 0, 0), o=OPEN), y)
    go('burst', 24, [(3, vo(-60, 0)), (6, vo(200, .8)), (9, vo(440, .1)), (12, vo(700, .9)), (15, vo(960, .1)), (18, turn(both(LOWS, 30, (-76, -30, -50), -10, (-60, 0, 0), o=OPEN), 1080)), (21, turn(S(split(.3)), 1080))], wrap=21, flap=2.4, wind=8)
    go('grip', 16, [(3, both(split(.3), 0, (-80, 10, -40), -60, o=OPEN)), (6, turn(both(split(.5), 20, (-90, 20, 0), -30, o=FIST), 0)), (8.6, turn(both(D(split(.3)), 0, (-96, 10, -10), -20, o=FIST), 260)), (11, turn(both(split(.7), 30, (-84, 0, -6), -10, o=OPEN), 540)), (13.4, turn(S(split(.4)), 720))], wrap=13.6, flap=2.2)
    go('smash', 22, [(3, S(D(LOWS, **b(40, -40)))), (7, turn(blow('drill', 0, D(TUCK, lift=8)), 200)), (11.2, turn(blow('drill', 0, D(TUCK, lift=8), body=(-20, -70, 0)), 700)), (13, turn(A(KNEE, (66, 30, 0), (-60, 0, 0), (-4, 200, 0), (10, 0, 40), -60), 720)), (18, turn(A(KNEE, (62, 34, 0), (-56, 0, 0), (-10, 230, 0), (0, 0, 40), -60), 720))], wrap=13.6, flap=2.2)
    chain('lunge', [T(B(6, 'drill', LOWF, split(1., 'r')), -60, 0, 4)], flap=2.2)
    chain('flurry', [B(4, 'palm', split(.4), split(.5, 'r')), T(B(7, '-back', split(.4, 'r'), split(.6)), 160, 350, 366), T(B(10, 'inner', split(.5)), 380, 400, 420), T(B(13, '-palm', split(.4), split(.6)), 560, 710, 726), T(K(16.4, 'high', lift=1), 800, 1060, 1086), T(B(20.4, 'drill', LOWF, split(1., 'r')), 1290, 1440, 1444)], wrap=22.4, flap=2.1)
    pull = lambda k, y=0: both(D(split(.3), hipP=(0, 0, 0)), 4 + 10 * k, (-86 + 30 * k, -50 + 86 * k, -40 + 30 * k), -14 - 84 * k, (-50, 0, 0), o=OPEN)
    chain('signature', [(3.4, pull(0)), (6, pull(.1)), (9, pull(1)), B(11, 'drill', LOWF, split(.9, 'r')), (15, blow('drill', 2, split(.9, 'r')))], flap=2.)
    chain('ultimate', [(4, pull(0)), (8, turn(pull(1), 200)), T(B(12, 'drill', LOWF, split(.8, 'r')), 300, 360, 366), T(K(16, 'high', lift=1), 420, 700, 726), T(B(20, '-drill', split(.4, 'r'), split(.9)), 900, 1080, 1086), (25, turn(coil, 1080)), (29.4, turn(D(coil, body=(16, -104, 16)), 1080)), (32, turn(blow('drill', 1, split(1., 'r')), 1080)), (35.6, turn(D(blow('drill', 1, split(1., 'r')), rf=(-2, 520, 0)), 1080))], wrap=38, flap=2.1, wind=10)
    chain('execution', [(4, pull(0)), (12, pull(.2)), (20, turn(pull(1), 180)), T(B(28, 'drill', LOWF, split(.8, 'r')), 300, 360, 366), T(B(32, '-back', split(.4, 'r'), split(.7)), 500, 710, 726), T(K(36, 'sweep'), 800, 1000, 1080), T(B(40, 'upper', LOWS, D(STAND, lift=1)), 1140, 1440, 1460), T(K(44, 'high', lift=2), 1600, 1790, 1806), (49, turn(S(D(LOWS, **b(40, -60))), 1800)), (55, turn(coil, 1800)), (66, turn(D(coil, body=(20, -112, 18), rf=(-136, -260, 0)), 1800)), (70, turn(blow('drill', 1, split(1., 'r')), 1800)), (76, turn(D(blow('drill', 1, D(DIVE, lift=1), body=(60, 40, 0), ra=(-150, 0, 0)), rf=(-2, 700, 0)), 1800)), (84, turn(D(blow('drill', 1, split(1., 'r')), rf=(-2, 1060, 0)), 1800)), (92, turn(D(S(split(.6)), rf=(-60, 1080, 0)), 1800))], wrap=98, flap=2.2, wind=10)

# ================================================================== 4 awakened: he has seen it already
def awakened():
    S0 = D(ra=(-8, 0, -20), rf=-30, rh=(-10, 0, 0), la=(-10, 0, 20), lf=-34, lh=(-10, 0, 0), ro=(.6, 22, .6), lo=(.6, 22, .6)); REST2[0] = D(ro=(.6, 22, .6), lo=(.6, 22, .6)); S = lambda p: D(S0, **p)
    idle(D(split(.1), body=(3, 10, 0), head=(6, -8, -3), ra=(4, 0, -18), rf=-20, la=(0, 0, 18), lf=-26, ro=(.6, 24, .5), lo=(.6, 24, .5)), 1.6, 1., 3, 1.4)
    runs(lambda w: D(ra=(44 + 5 * w, 0, -14), rf=-8, la=(44 - 5 * w, 0, 14), lf=-8), lambda w: D(ra=(4 + 10 * w, 0, -16), rf=-18, la=(4 - 10 * w, 0, 16), lf=-18), 36, .82, .5, 2, .92)
    common(S, 'm', 16, A(D(rl=(-54, 0, -6), rs=80, ll=(16, 0, 6), ls=22, hipP=(0, 0, 0)), (4, 8, 0), (20, 0, -26), -30, (24, 0, 26), -30), A(HANG, (4, 6, 0), (10, 0, -30), -24, (12, 0, 30), -28)); slip('still', S)
    one = D(la=(6, 0, 16), lf=-24); X = A(split(.14, 'r'), (2, -14, 0), (-82, 10, -4), -70, (6, 0, 16), -24, rh=(-50, 0, 0), ro=P1); block(X, blow('outer', 1, split(.2, 'r'), one, body=(2, -8, 0)))
    # three where there is time for one. the shoulders hardly move
    J3 = lambda t, k, d=.3, s='r', **kw: B(t, k, split(d * .6, s), split(d, s), **kw)
    e = chain('slash1', [J3(3, 'jab'), J3(6, '-jab', s='l'), J3(9, 'fist', .7)]); e = chain('slash2', [K(3, 'low'), J3(6, '-elbow', s='l'), K(9, 'side')], start=e)
    e = chain('slash3', [J3(5, 'palm'), T(B(8, '-back', split(.2, 'r'), split(.4)), 200, 350, 362), T(K(12, 'high'), 400, 712, 726)], start=e, wrap=15, end=turn(S(split(.2)), 720))
    e = chain('slash4', [J3(4, '-hook', s='l'), K(8, 'rise')], start=e); st = D(la=(8, 0, 16), lf=-30)
    chain('slash5', [(3, blow('fist', 0, split(.2), st, body=(2, -30, 0))), (6.8, blow('fist', 0, split(.3), st, body=(0, -40, 0))), (8, blow('fist', 1, split(.8, 'r'), st, body=(10, 36, 0))), (9.6, blow('fist', 1, split(.8, 'r'), st, body=(12, 42, 0))), (13, blow('fist', 1, split(.7, 'r'), st, body=(8, 34, 0)))], start=e, flap=1.7)
    chain('counter', [(2, D(X, body=(2, -26, 6))), J3(5, '-elbow', .6, 'l'), J3(8, 'palm', .6), K(11, '-rise')], flap=1.8)
    go('dash', 14, [(1, S(D(GATHER, **b(20, 0)))), (3, A(split(.9), (34, 10, 0), (50, 0, -12), -6, (50, 0, 12), -6)), (7, A(split(.9, 'r'), (30, -10, 0), (50, 0, -12), -6, (50, 0, 12), -6)), (10, S(D(split(.3), **b(10, 0))))], flap=2.3, wind=12)
    chain('wave', [(4, blow('fist', 0, split(.3), st, body=(2, -50, 4))), (7.8, blow('fist', 0, split(.3), st, body=(0, -58, 4))), (9, blow('fist', 1, split(.8, 'r'), st)), (13, blow('fist', 1, split(.8, 'r'), st, body=(16, 38, 0)))], flap=1.9)
    chain('cross', [B(7, 'gut', KNEE, split(.5, 'r'), ro=(1, 0, 0)), T(K(13, 'rise', lift=2), 200, 360, 360)], wrap=17, flap=1.9)
    chain('burst', [J3(4, 'jab'), J3(6, '-jab', s='l'), T(J3(8, 'back'), 90, 170, 190), T(J3(10, '-back', s='l'), 220, 270, 290), T(J3(12, 'jab'), 330, 360, 380), T(K(14.4, 'high'), 440, 540, 560), (18, turn(both(split(.4), 14, (-70, -40, -70), -14, (-50, 0, 0), o=OPEN), 720)), (21, turn(S(split(.2)), 720))], wrap=21, home=True, flap=2.1)
    go('grip', 16, [(3, S(D(split(.2), **b(6, -20)))), (6, A(split(.6, 'r'), (12, 30, 0), (-92, 2, 0), -6, (6, 0, 16), -30, ro=C1)), (9, A(split(.4, 'r'), (-4, 24, 0), (-126, 2, -6), -20, (6, 0, 16), -30, ro=C1)), (11, A(split(.8, 'r'), (40, 30, 0), (-70, 2, 0), -4, (10, 0, 20), -40, ro=C1)), (13, A(split(.6, 'r'), (30, 26, 0), (-64, 2, 0), -10, (10, 0, 20), -40))], flap=1.6)
    go('smash', 22, [(3, S(D(GATHER, **b(24, 0)))), (6, D(blow('maul', 0, D(HANG, lift=10)), **FIST)), (11.4, D(blow('maul', 0, D(TUCK, lift=9), body=(-32, -24, 0)), **FIST)), (13, D(blow('maul', 1, KNEE), **FIST)), (18, D(blow('maul', 1, KNEE, body=(46, 26, 0)), **FIST))], flap=2.)
    chain('lunge', [(3, S(D(STAND, **b(4, 0)))), (4.6, blow('palm', 0, split(.5), st)), (6, blow('palm', 1, split(1., 'r'), st)), (9.4, blow('palm', 1, split(.9, 'r'), st, body=(10, 30, 0)))], flap=2.)
    chain('flurry', [J3(3, 'jab'), J3(5, '-jab', s='l'), J3(7, 'jab'), J3(9, '-hook', s='l'), K(11, 'knee'), J3(13, '-palm', .4, 'l'), J3(15, 'elbow', .5), K(17.4, '-side'), (19.4, blow('fist', 0, split(.3), st)), (21, blow('fist', 1, split(1., 'r'), st)), (22.6, blow('fist', 1, split(1., 'r'), st, body=(24, 50, 0)))], flap=1.8)
    fg = lambda i, l, **k: D(blow('poke', i, l, st, **k), ro=(1.1, 0, -.6)); chain('signature', [(4, fg(0, split(.2))), (8.6, fg(0, split(.2), body=(2, -34, 0))), (10.9, fg(1, split(.9, 'r'))), (15, fg(1, split(.9, 'r'), body=(6, 26, 0)))], flap=1.9)
    chain('ultimate', [(4, S(D(STAND, body=(-4, 0, 0), head=(12, 0, 0)))), J3(8, 'fist', .5), J3(10, '-fist', .5, 'l'), J3(12, 'hook', .5), J3(14, '-upper', .4, 'l'), K(16.4, 'side'), J3(19, 'elbow', .6), J3(21, '-palm', .5, 'l'), J3(23, 'jab'), J3(25, '-jab', s='l'), (28.6, blow('hay', 0, split(.3), st, body=(-4, -60, 6), ro=(0, 0, 0))), (32, blow('fist', 1, split(1., 'r'), st, ro=(0, 0, 0))), (36, blow('fist', 1, split(1., 'r'), st, body=(16, 40, 0), ro=(0, 0, 0)))], flap=1.9, wind=6)
    ks = ['jab', '-hook', 'palm', '-elbow', 'knee!', '-jab', 'hook', '-upper', 'side!', '-palm', 'fist']; it = []
    for i, k in enumerate(ks): t = 14 + i * 3; it.append(K(t, k[:-1]) if k.endswith('!') else J3(t, k, .45, 'l' if k[0] == '-' else 'r'))
    chain('execution', [(4, S(D(STAND, body=(-2, 0, 0), head=(10, 0, 0)))), (10, blow('outer', 1, split(.2, 'r'), one))] + it + [(50, S(D(STAND, body=(2, -10, 0), head=(4, 8, 0)))), (57, blow('palm', 0, split(.2), st, body=(0, -20, 0))), (60.6, blow('palm', 0, split(.3), st)), (62, blow('palm', 1, split(.8, 'r'), st, body=(8, 30, 0))), (70, blow('palm', 1, split(.7, 'r'), st, body=(5, 26, 0))), (72, blow('palm', 1, split(.8, 'r'), st, body=(9, 32, 0), ro=(0, 0, 0))), (80, D(S(D(STAND, body=(0, 0, 0), head=(4, 0, 0))), root=(0, 0, 0))), (90, S(D(split(.1), body=(3, 10, 0), head=(6, -8, -3))))], flap=1.8, wind=6)

# ================================================================== 5 horned: weight
def horned():
    S0 = D(ra=(-22, -8, -34), rf=-54, la=(-26, 8, 34), lf=-58, **FIST); REST2[0] = FIST; S = lambda p: D(S0, **p)
    idle(D(WIDE, body=(24, 4, 0), head=(-14, -4, 0), ra=(-10, -14, -30), rf=-28, la=(-12, 14, 30), lf=-32, **FIST), 5., 2., 4, 4.)
    runs(lambda w: D(ra=(-14 + 46 * w, -10, -34), rf=-54, la=(-14 - 46 * w, 10, 34), lf=-54), lambda w: D(ra=(-6 + 22 * w, -12, -30), rf=-30, la=(-6 - 22 * w, 12, 30), lf=-30), 42, 1.12, 1.25, 20, 1.2)
    common(S, 'm', 30, both(D(rl=(-90, 0, -20), rs=110, ll=(-20, 0, 18), ls=60, hipP=(0, 0, 0)), 24, (-130, 0, -40), -70), both(D(AIR), 20, (-100, -10, -50), -70), heavy=True); slip('bull', S)
    X = both(WIDE, 26, (-100, 44, 0), -96); block(X, both(LOWS, 14, (-90, -20, -50), -70))
    # one is enough: the whole back goes into it
    e = chain('slash1', [B(6, 'hay', WIDE, split(.9, 'r'))]); e = chain('slash2', [B(6, '-back', split(.3, 'r'), WIDE)], start=e)
    e = chain('slash3', [T(B(8, 'hay', LOWS, split(.8, 'r')), -60, 0, 20)], start=e, flap=1.8); e = chain('slash4', [B(7, '-upper', LOWS, D(split(.3)))], start=e)
    ham = lambda legs, k, x, **q: both(legs, x, (-196 + 126 * k, 14, 4), -56 + 48 * k, **q)
    chain('slash5', [(4, ham(LOWS, .9, 40)), (8, ham(D(STAND), 0, -34)), (9.8, ham(D(STAND), -.03, -38)), (11, ham(LOWS, 1, 58)), (13, ham(LOWS, 1.08, 64)), (16, ham(LOWS, 1.05, 56))], start=e, flap=1.8)
    chain('counter', [(3, D(X, body=(34, 0, 0))), (5, A(split(.5), (50, 40, 0), (-50, 30, 0), -110, (10, 0, 30), -60)), (7, A(split(1.), (56, 60, 0), (-60, 50, 0), -120, (20, 0, 34), -60)), B(12, '-hay', split(.5, 'r'), split(1.))], flap=1.8)
    go('dash', 14, [(2, S(D(LOWS, **b(54, 30)))), (5, A(split(1.), (66, 40, 0), (-60, 50, 0), -120, (30, 0, 40), -50)), (8, A(split(1., 'r'), (66, 34, 0), (-60, 50, 0), -120, (10, 0, 40), -50)), (11, S(D(WIDE, **b(36, 0))))], flap=2., wind=10)
    chain('wave', [(4, blow('maul', 0, D(WIDE))), (7.4, blow('maul', 0, D(split(.3)), body=(-38, -30, 6))), (9, A(LOWF, (76, 24, 0), (-52, 0, -4), -4, (0, 0, 40), -70)), (13, A(LOWF, (72, 24, 0), (-48, 0, -4), -10, (0, 0, 40), -70))], flap=1.8)
    chain('cross', [B(7, 'maul', WIDE, LOWF), B(13, '-hay', LOWS, split(1.))], flap=1.8)
    st = lambda x, l, ar=(-20, 0, -50): both(D(rl=(-66 * l - 22, 0, -24), rs=64 * l + 44, ll=(-22, 0, 28), ls=44, hipP=(0, 0, 0)), x, ar, -60)
    go('burst', 24, [(4, st(-10, 1.1)), (6, st(30, 0)), (9.4, flip(st(-8, 1.1))), (12, flip(st(32, 0))), (15.4, ham(D(STAND), 0, -36)), (18, ham(LOWS, 1.1, 74)), (21, ham(LOWS, 1.05, 66))], flap=2.)
    go('grip', 16, [(3, both(WIDE, 6, (-80, -60, -60), -30, o=OPEN)), (6, both(split(.6), 30, (-90, 30, 0), -60)), (8.6, both(D(STAND), -20, (-150, 20, 0), -70)), (11, both(LOWS, 70, (-60, 20, 0), -20)), (13.6, both(LOWS, 64, (-54, 20, 0), -30))], flap=1.7)
    go('smash', 22, [(4, S(D(LOWS, **b(62, 0)))), (8, ham(D(TUCK, lift=9), 0, -20)), (11.4, ham(D(AIR, lift=8), -.04, -42)), (13, ham(LOWS, 1.05, 78)), (18, ham(LOWS, 1.05, 74))], flap=2.)
    chain('lunge', [(3, S(D(LOWS, **b(64, 40)))), (6, A(split(1.), (64, 56, 0), (-60, 54, 0), -126, (30, 0, 40), -50)), (9, A(split(1.), (60, 60, 0), (-60, 54, 0), -120, (30, 0, 40), -50))], flap=2.)
    chain('flurry', [B(5, 'hay', WIDE, split(.7, 'r')), B(9.4, '-hay', split(.3, 'r'), split(.7)), B(14, 'upper', LOWS, split(.3, 'r')), (17, ham(D(STAND), 0, -36)), (20, ham(LOWS, 1.05, 72)), (22, ham(LOWS, 1.05, 70))], flap=1.8)
    chain('signature', [(4, ham(LOWS, 1, 60, h=(-20, 0, 0))), (8.6, ham(D(WIDE), -.02, -40)), (11, ham(LOWS, 1.1, 78)), (16, ham(LOWS, 1.08, 72))], flap=1.9)
    chain('ultimate', [(4, both(WIDE, -30, (-60, -50, -80), -70, h=(-30, 0, 0))), (9, both(WIDE, -34, (-60, -54, -86), -76, h=(-34, 0, 0))), (11, st(-12, 1.2)), (13, st(36, 0)), (17, flip(st(-10, 1.2))), (20, flip(st(38, 0))), (24, blow('maul', 0, D(TUCK, lift=6))), (27, blow('maul', 0, D(TUCK, lift=6), body=(-40, -30, 0))), (29, A(LOWS, (80, 24, 0), (-52, 0, -4), -4, (0, 0, 40), -70)), (36, A(LOWS, (76, 24, 0), (-50, 0, -4), -8, (0, 0, 40), -70))], flap=2.)
    sl = lambda legs, x, y, r: turn(both(legs, x, (-70, 10, 0), -24), y); chain('execution', [(4, both(WIDE, 40, (-20, 30, 0), -100)), (8, both(WIDE, -32, (-60, -50, -84), -70, h=(-34, 0, 0))), (11.4, st(-14, 1.3)), (14, st(38, 0)), (17, st(34, 0)), B(24, 'hay', LOWS, split(1., 'r')), (30, S(D(split(.8), **b(50, 0)))), (34, both(LOWS, 74, (-70, 10, 0), -10)), (37, both(STAND, -30, (-190, 0, -4), -20)), (40, sl(LOWS, 74, 0, 0)), (44, turn(both(STAND, -26, (-190, 0, -4), -20), 100)), (48, sl(LOWS, 74, 180, 0)), (52, turn(both(STAND, -20, (-180, 0, -10), -20), 260)), (56, turn(both(split(.8), 20, (-96, 0, -6), -8), 360)),
        (60, turn(S(D(LOWS, **b(70, 0))), 360)), (64, turn(blow('maul', 0, D(DIVE, lift=1)), 360)), (72, turn(blow('maul', 0, D(TUCK, lift=1), body=(-44, -40, 8)), 360)), (76, turn(A(LOWS, (84, 26, 0), (-52, 0, -4), -4, (0, 0, 44), -80), 360)), (90, turn(A(LOWS, (80, 24, 0), (-50, 0, -4), -8, (0, 0, 44), -80), 360)), (100, turn(S(D(WIDE, **b(30, 0))), 360))], wrap=104, flap=2.)

# ================================================================== 6 winged: four arms, two of them always free
def winged():
    F4 = four((-30, 0, -46), -70); W0 = wings(12, 6, 6); S0 = D(ra=(-26, 0, -26), rf=-52, la=(-30, 0, 26), lf=-56, **CLAW, **F4, **W0); REST2[0] = D(CLAW, **F4, **W0); S = lambda p: D(S0, **p)
    g = D(split(.24), body=(14, 10, 0), head=(-8, -8, 0), ra=(-14, -6, -28), rf=-34, la=(-18, 6, 28), lf=-40, **CLAW, **four((-46, 10, -38), -80, (-34, -10, 44), -86), **wings(8, 12, 4)); N['idle'] = g
    for n, l in (('rev_idle', 50), ('idle', 60)):
        ks = []
        for i in range(9):
            q = i / 8 * 2 * math.pi; w, s = math.sin(q), math.sin(q + 1.2); ks.append((i * l / 8, D(g, body=(14 + 2.6 * w, 10 + 1.6 * s, 0), head=(-8 - 1.4 * w, -8 + 5 * math.sin(q + 2), 0), ra=(-14 + 3 * w, -6, -28 - 2 * w), la=(-18 + 3 * s, 6, 28 + 2 * w), **four((-46 + 5 * s, 10, -38 - 3 * w), -80 + 6 * w, (-34 - 5 * w, -10, 44 + 3 * s), -86 + 6 * s), **wings(8 + 10 * w, 12 - 4 * s, 4 + 12 * s))))
        go(n, l, ks, home=False, loop=True, flap=.5, wind=2)
    rn = lambda w: D(ra=(30 + 10 * w, 0, -20), rf=-24, la=(30 - 10 * w, 0, 20), lf=-24, **four((-10 + 34 * w, 0, -40), -60, (-10 - 34 * w, 0, 40), -60), **wings(26 + 34 * w, 16, 10 + 26 * w, 6)); runs(rn, lambda w: D(ra=(2 + 18 * w, 0, -20), rf=-24, la=(2 - 18 * w, 0, 20), lf=-24, **four((-24 - 8 * w, 0, -40), -66, (-24 + 8 * w, 0, 40), -66), **wings(8 + 4 * w, 14, 4)), 46, .9, 1.4, 10)
    common(S, 'm', 40, S(D(DIVE, **b(10, 0), **wings(-40, 4, -30))), S(D(HANG, **b(12, 0), **wings(30, 0, 20)))); slip('wing', S)
    ks = []       # the wings are what holds him up
    for i in range(9): w = math.sin(i / 8 * 2 * math.pi); v = math.sin(i / 8 * 2 * math.pi - 1.); ks.append((i * 2, S(D(HANG, body=(14 - 5 * w, 0, 0), head=(-10 + 3 * w, 0, 0), lift=.9 - 1.4 * w, rl=(10 + 5 * v, 0, -6), rs=26, ll=(-6 + 5 * v, 0, 6), ls=38, **wings(16 + 50 * w, 4, 6 + 40 * v)))))
    go('rev_float', 16, ks, home=False, loop=True, air=True, flap=2.2, wind=12)
    X = D(both(split(.3), 20, (-92, 34, 0), -80), **four((-70, 30, -20), -60), **wings(-10, -58, -10, -40)); block(X, D(X, body=(4, 0, 0), **wings(40, -10, 20)))
    # upper right, lower left, lower right, upper left
    def Q(k, i, legs, low=None, w=None, **kw):
        q = blow(k, i, legs, **kw)
        if low: c = blow(low, i, legs); q.update(xa=c['ra'] if low[0] != '-' else (-30, 0, -46), xf=c['rf'] if low[0] != '-' else -70, ya=c['la'] if low[0] == '-' else (-30, 0, 46), yf=c['lf'] if low[0] == '-' else -70)
        if w: q.update(wings(*w[i]))
        return q
    BT = ((40, 10, 20), (-26, -6, -14), (-34, -8, -24)); U = lambda t, k, l0, l1, low=None, **kw: (t,) + tuple(Q(k, i, (l0, l1, l1)[i], low, BT, **kw) for i in range(3)); SN = '-hook'
    lo = lambda t, low, legs, up=S0: (t,) + tuple(D(blow(low, i, legs), ra=up['ra'], rf=up['rf'], la=up['la'], lf=up['lf'], **(D(xa=blow(low, i, legs)['ra'], xf=blow(low, i, legs)['rf'], ya=(-20, 0, 50), yf=-80) if low[0] != '-' else D(ya=blow(low, i, legs)['la'], yf=blow(low, i, legs)['lf'], xa=(-20, 0, -50), xf=-80)), **wings(*BT[i])) for i in range(3))
    e = chain('slash1', [U(4, 'rake', split(.3), split(.6, 'r')), lo(6, '-fist', split(.6, 'r')), lo(8, 'fist', split(.6)), U(10, '-rake', split(.5, 'r'), split(.8))]); e = chain('slash2', [U(4, 'palm', split(.3), split(.6, 'r'), '-palm'), U(8, '-palm', split(.5, 'r'), split(.8), 'palm')], start=e)
    al = lambda legs, k, x, wn, **q: D(both(legs, x, (-96, -60 + 90 * k, -50 + 40 * k), -16 - 10 * k), **four((-84, -60 + 90 * k, -40 + 30 * k), -20), **wings(*wn), **q)
    e = chain('slash3', [T(U(7, 'rake', LOWS, split(.6, 'r'), 'rake'), -60, 180, 240), T((12,) + tuple(D(hk('high', i), lift=2, **wings(*BT[i])) for i in range(3)), 420, 700, 730)], start=e, wrap=15, end=turn(S(split(.3)), 720), flap=1.9)
    e = chain('slash4', [U(5, 'upper', LOWS, split(.3, 'r'), '-upper'), (9, S(D(HANG, **b(-14, 0), lift=4, ra=(-160, 0, -20), la=(-160, 0, 20), **four((-140, 0, -30), -20), **wings(-46, 0, -34)))), (12.4, S(D(HANG, **b(4, 0), lift=5, **wings(30, 0, 20))))], start=e, home=True)
    al4 = lambda legs, k, x, wn, **q: D(both(legs, x, (-190 + 124 * k, 10, -10), -50 + 40 * k), **four((-170 + 110 * k, 16, -20), -60 + 40 * k), **wings(*wn), **q)
    chain('slash5', [(4, S(D(LOWS, **b(40, 0), **wings(50, 6, 26)))), (7.6, al4(D(HANG, lift=4), 0, -26, (56, 4, 30))), (9, al4(split(.8), 1, 50, (-34, 0, -26))), (12, al4(split(.8), 1.05, 54, (-20, 6, -10)))], start=e, flap=1.8)
    chain('counter', [(2.4, D(X, **wings(30, -40, 10))), lo(5, '-elbow', split(.6)), U(8, 'palm', split(.4), split(.7, 'r'), 'palm'), (11, D(hk('rise', 1), **wings(-40, 0, -30))), (13, D(hk('rise', 2), **wings(-10, 4, 0)))], flap=1.9)
    fly = lambda w, x=64: S(D(DIVE, **b(x, 0), lift=2, ra=(34, 0, -16), rf=-10, la=(34, 0, 16), lf=-10, **four((30, 0, -30), -20), **wings(*w)))
    go('dash', 14, [(1.6, S(D(LOWS, **b(40, 0), **wings(64, 0, 30)))), (4, fly((-44, 10, -34))), (7, fly((20, 40, 10, 24))), (10.4, S(D(HANG, **b(24, 0), lift=1, **wings(30, 0, 14))))], air=True, flap=2.4, wind=16)
    go('wave', 18, [(4, S(D(HANG, **b(-10, 0), lift=3, **wings(66, -10, 30)))), (7.4, S(D(HANG, **b(-20, 0), lift=4, **wings(76, -20, 36)))), (9, al(D(split(.3), lift=1.5), 1, 34, (-20, -56, -14, -30))), (12, al(D(split(.3), lift=1), 1.05, 30, (-10, -44, -8, -20))), (15, S(D(split(.3), **b(14, 0))))], air=True, flap=2.)
    chain('cross', [(4, S(D(LOWS, **b(44, 0), **wings(56, 0, 26)))), (6.9, al(D(HANG, lift=3), 1, 30, (-40, 0, -30))), (10, S(D(HANG, **b(0, 0), lift=6, **wings(58, 0, 28)))), (12.9, D(al(D(HANG, lift=4), 1.1, 54, (-46, 0, -34)))), (16, S(D(HANG, **b(20, 0), lift=2, **wings(20, 0, 10))))], air=True, flap=2.)
    vx = lambda y, u: turn(S(D(split(.2), **b(14, 0), lift=2, ra=(-80, -40, -70), rf=-10, la=(-80, 40, 70), lf=-10, **four((-70, -30, -70), -20), **wings(u, -10, u * .5))), y)
    go('burst', 24, [(3, S(D(LOWS, **b(40, 0), **wings(50, 0, 20)))), (6, vx(240, -20)), (9, vx(480, 30)), (12, vx(720, -20)), (15, vx(960, 30)), (18, turn(S(D(LOWS, **b(40, 0), **wings(-50, 0, -40))), 1080)), (21, turn(S(split(.3)), 1080))], wrap=21, flap=2.4, wind=12)
    go('grip', 16, [(3, al(split(.4), 0, 10, (40, 0, 20))), (6, al(split(.7), 1, 30, (-20, 0, -10))), (8.6, al(D(HANG, lift=3), 1, -10, (56, 0, 26))), (11, al(D(HANG, lift=5), .9, 40, (-46, 0, -36))), (13.4, S(D(HANG, **b(20, 0), lift=2)))], air=True, flap=1.9)
    go('smash', 22, [(3, S(D(LOWS, **b(50, 0), **wings(60, 0, 26)))), (6, fly((-50, 0, -40), -10)), (11, D(al4(D(TUCK, lift=10), 0, -34, (66, 0, 34)))), (13, al4(LOWS, 1.05, 74, (10, 40, 0, 20))), (18, al4(LOWS, 1.05, 70, (20, 30, 6, 10)))], flap=2.1)
    chain('lunge', [(3, S(D(LOWS, **b(56, 0), **wings(62, 0, 28)))), (6, D(fly((-40, 30, -20, 20), 70), ra=(-160, 10, 0), la=(-160, -10, 0), **four((-150, 0, -10), -10))), (9.4, D(fly((0, 40, 0, 20), 60), ra=(-150, 10, 0), la=(-150, -10, 0), **four((-140, 0, -10), -10)))], air=True, flap=2.3)
    chain('flurry', [U(4, 'fist', split(.3), split(.5, 'r')), lo(6, '-fist', split(.5, 'r')), lo(8, 'fist', split(.5)), U(10, '-fist', split(.4, 'r'), split(.5)), U(12, 'hook', split(.4), split(.5, 'r'), '-hook'), U(14.4, '-upper', split(.4, 'r'), split(.4), 'upper'), U(17, 'rake', split(.4), split(.7, 'r'), 'rake'), (19, al(split(.4), 0, -16, (56, 0, 26))), (20.8, al(split(1.), 1.05, 44, (-34, 0, -26))), (22.4, al(split(1.), 1.1, 46, (-30, 0, -20)))], flap=1.9)
    chain('signature', [(3, S(D(LOWS, **b(40, 0), **wings(50, 0, 20)))), (5.4, S(D(HANG, **b(20, 0), lift=5, **wings(-48, 0, -36)))), (8.4, S(D(HANG, **b(0, -30), lift=6, **wings(70, -10, 34)))), (11, S(D(HANG, **b(30, 20), lift=5, **wings(-30, -50, -24, -30)))), (14, S(D(HANG, **b(30, 0), lift=3, **wings(20, -60, 0, -40)))), (18, S(D(HANG, **b(14, 0), lift=1.4)))], air=True, flap=2.2)
    chain('ultimate', [(4, S(D(LOWS, **b(50, 0), **wings(66, 0, 30)))), (8, fly((-54, 0, -44), -4)), (13, al(D(HANG, lift=4), 0, -20, (56, 0, 26))), (14.6, al(D(HANG, lift=4), 1, 34, (-40, 0, -30))), U(17, 'fist', HANG, HANG, '-fist', lift=4), U(20, '-fist', HANG, HANG, 'fist', lift=4), U(23, 'hook', HANG, HANG, '-hook', lift=4), (28, al4(D(TUCK, lift=7), -.03, -40, (74, 0, 36))), (31, al4(D(DIVE, lift=3), .6, 70, (-10, 60, 0, 30))), (33, al4(LOWS, 1.05, 76, (20, 40, 6, 20))), (38, al4(LOWS, 1.05, 70, (20, 30, 6, 10)))], flap=2.1, wind=8)
    up = lambda i: S(D(HANG, **b(-14 + 6 * (i % 2), 0), lift=1.4, ra=(-96, 20, 0), rf=-50, la=(-96, -20, 0), lf=-50, **four((-80, 24, -10), -50), **wings(-50 if i % 2 else 60, 0, -34 if i % 2 else 28)))
    hg = D(HANG, lift=1.4); chain('execution', [U(8, 'rake', split(.4), split(.7, 'r')), lo(11, '-fist', split(.5, 'r')), lo(14, 'fist', split(.6)), U(17, '-upper', LOWS, split(.4), 'upper'), (22, al(split(.6), 1.1, 24, (50, 0, 20)))] + [(25 + i * 3.4, up(i + 1)) for i in range(9)] + [(56, S(D(hg, **b(-30, 0), ra=(-190, 0, -20), la=(-190, 0, 20), rf=-10, lf=-10, **four((-180, 0, -30), -10), **wings(-54, 0, -40)))), U(60, 'fist', hg, hg, '-fist', lift=1.4), U(63, '-fist', hg, hg, 'fist', lift=1.4), U(66, 'hook', hg, hg, '-hook', lift=1.4), U(69, '-palm', hg, hg, 'palm', lift=1.4),
        (73, al(D(hg), 1.1, 20, (64, 0, 30))), (77, turn(al(D(DIVE, lift=1.4), 1.1, 60, (10, 60, 0, 30)), 0, -90)), (85, turn(al(D(DIVE, lift=1.4), 1.1, 60, (0, 66, 0, 34)), 540, -96)), (88, turn(al4(LOWS, 1.1, 78, (30, 30, 10)), 720, 0)), (93, turn(al4(LOWS, 1.08, 74, (30, 30, 10)), 720, 0)), (104, turn(S(D(LOWS, **b(40, 0), **wings(40, 0, 18))), 720))], wrap=108, flap=2.1, wind=10)

# ================================================================== 7 cosmic fear: nothing hurries him
def cosmic():
    H = 3.; S0 = D(ra=(3, 0, -13), rf=-14, la=(3, 0, 13), lf=-14, ro=(.75, 8, .2), lo=(.75, 8, .2)); REST2[0] = D(ro=(.75, 8, .2), lo=(.75, 8, .2)); S = lambda p: D(S0, **p)
    g = S(D(HANG, body=(0, 6, 0), head=(6, -5, 0), lift=H, rl=(2, 0, -4), rs=4, ll=(-5, 0, 5), ls=14)); idle(g, .9, .7, 2, 1., lift=.7, air=True)
    for n, l in (('rev_run', 8), ('run', 10)): glide(n, l, S(D(rl=(18, 0, -3), rs=8, ll=(6, 0, 4), ls=24, hipP=(0, 0, 0), body=(20, 6, 0), head=(-14, -5, 0), ra=(26, 0, -16), rf=-10, la=(26, 0, 16), lf=-10, lift=H + .4)), .8, 1.4)
    wk = lambda w: D(ra=(3 + 7 * w, 0, -13), rf=-14, la=(3 - 7 * w, 0, 13), lf=-14, ro=(.75, 8, .2), lo=(.75, 8, .2)); gait('rev_walk', 13, False, wk, 0, 1., .85, .5); gait('walk', 14, False, wk, 0, 1., .85, .5)
    common(S, 'm', 10, S(D(HANG, **b(-4, 0), ra=(20, 0, -20), la=(20, 0, 20))), S(D(HANG, body=(-2, 0, 0), head=(8, 0, 0), ra=(8, 0, -24), la=(8, 0, 24))), air=True, li=H); slip('space', S)
    one = D(la=(3, 0, 13), lf=-14, ra=(3, 0, -13), rf=-14); C = lambda k, i, legs=HANG, **kw: blow(k, i, legs, one, **D(D(lift=H), **kw)); c = lambda t, k, **kw: (t,) + tuple(C(k, i, **kw) for i in range(3)); AR = D(air=True)
    X = C('palm', 1, body=(2, 10, 0)); block(D(X), C('outer', 1, body=(2, -6, 0)))
    e = chain('slash1', [c(4, 'lay'), c(8, '-palm', body=(4, -14, 0))], **AR); kk = lambda t, k, **q: (t,) + tuple(D(hk(k, i, D(ra=(10, 0, -24), rf=-20, la=(10, 0, 24), lf=-20)), lift=H, **q) for i in range(3))
    e = chain('slash2', [c(4, 'outer', body=(2, -8, 0)), kk(8, 'side')], start=e, **AR); e = chain('slash3', [c(7, '-fist', body=(6, -30, 0)), T(kk(12, 'high'), 180, 356, 368)], start=e, wrap=15, **AR)
    e = chain('slash4', [c(5, 'lay'), c(9, '-rising', body=(-4, -10, 0))], start=e, **AR); ns = lambda i, **q: C('fist', i, **D(D(body=(0, (-34, 28, 24)[i], 0)), **q))
    chain('slash5', [(4, ns(0)), (7.4, ns(0, body=(-2, -40, 0))), (9, ns(1)), (13, ns(1, body=(3, 24, 0)))], start=e, flap=1.6, **AR)
    chain('counter', [(2.6, C('outer', 1, body=(0, -10, 0))), c(7, 'palm', body=(4, 24, 0)), (12, C('palm', 1, body=(3, 18, 0)))], flap=1.6, **AR)
    go('dash', 14, [(2, S(D(HANG, body=(4, 0, 0), head=(2, 0, 0), lift=H))), (5, S(D(HANG, body=(14, 0, 0), head=(-8, 0, 0), ra=(24, 0, -14), la=(24, 0, 14), lift=H))), (10, S(D(HANG, body=(2, 0, 0), head=(4, 0, 0), lift=H)))], air=True, flap=2.)
    chain('wave', [(4, ns(0)), (7.8, ns(0, body=(-3, -46, 0))), (9, ns(1, body=(6, 30, 0))), (13, ns(1, body=(4, 26, 0)))], flap=1.8, **AR)
    tw = lambda k, x=0, **q: both(D(HANG, lift=H), x, (-88, -50 + 60 * k, -40 + 36 * k), -20 + 8 * k, (-50 * k, 0, 0), **q)
    go('cross', 22, [(4, tw(0, -4)), (6.9, D(tw(1, 4), la=(3, 0, 13), lf=-14)), (10, D(tw(.4, 0), la=(-88, 40, 30))), (12.9, tw(1, 8)), (17, tw(1, 5))], air=True, flap=1.7)
    pr = lambda x, z: A(D(HANG, lift=H + .5), (0, 0, 0), (x, 0, z), -8, (3, 0, 13), -14, h=(4, 0, 0), rh=(-60, 0, 0), ro=P1); go('burst', 24, [(4, pr(-160, -10)), (6, pr(-168, -8)), (12, pr(-120, -30)), (18, pr(-30, -40)), (21, S(D(HANG, **b(0, 0), lift=H)))], air=True, flap=1.8, wind=8)
    go('grip', 16, [(3, C('lay', 0)), (6, D(C('lay', 1), ro=C1)), (8.6, D(C('lay', 1, body=(0, 6, 0)), ra=(-120, 4, -4), rf=-20, ro=C1)), (11, D(C('lay', 1), ra=(-60, 4, -4), ro=(0, 0, 0))), (13, C('lay', 2))], air=True, flap=1.5)
    go('smash', 22, [(5, A(D(HANG, lift=H + 1), (-6, 0, 0), (-150, 0, -14), -30, (3, 0, 13), -14, h=(2, 0, 0), ro=P1)), (11, A(D(HANG, lift=H + 2.4), (-10, -8, 0), (-178, 0, -10), -14, (3, 0, 13), -14, h=(4, 0, 0), ro=P1)), (13, A(D(HANG, lift=H), (16, 14, 0), (-58, 0, -6), -6, (3, 0, 13), -14, ro=(0, 0, 0))), (18, A(D(HANG, lift=H), (12, 10, 0), (-50, 0, -8), -10, (3, 0, 13), -14, ro=(0, 0, 0)))], air=True, flap=1.8)
    chain('lunge', [(3, S(D(HANG, body=(4, -10, 0), head=(0, 8, 0), lift=H))), (4.7, ns(0)), (6, ns(1, body=(12, 30, 0))), (10, ns(1, body=(8, 26, 0)))], flap=2., **AR)
    chain('flurry', [c(4, 'lay'), c(7, '-lay'), c(10, 'jab', body=(3, 14, 0)), c(13, '-jab', body=(3, -14, 0)), kk(16.4, 'side'), (19, ns(0)), (20.8, ns(1)), (22.4, ns(1))], flap=1.6, **AR)
    gt = lambda k, y: A(D(HANG, lift=H), (0, y, 0), (-86, 20 - 50 * k, -4 - 40 * k), -40 + 30 * k, (3, 0, 13), -14, h=(2, -y, 0), rh=(-60, 0, 0), ro=P1); chain('signature', [(3, gt(0, 10)), (6, gt(1, -14)), (9.4, ns(0)), (11, ns(1)), (14, ns(0, body=(0, -24, 0))), (15.4, ns(1)), (19, ns(1, body=(3, 20, 0)))], flap=1.7, **AR)
    ball = lambda k, x=0: D(both(D(HANG, lift=H + .8 * k), x, (-70, 12 + 20 * (1 - k), 8), -70 + 30 * k, (-30, 0, 0), o=OPEN), head=(6, 0, 0))
    go('ultimate', 42, [(5, ball(0)), (12, ball(.5)), (19, D(ball(.6, -4), ra=(-52, 26, 8), la=(-52, -26, -8), rf=-96, lf=-96)), (22, both(D(HANG, lift=H), 8, (-88, 8, 0), -6, (-76, 0, 0), o=OPEN)), (34, both(D(HANG, lift=H), 5, (-87, 8, 0), -8, (-74, 0, 0), o=OPEN)), (38, S(D(HANG, body=(0, 0, 0), head=(6, 0, 0), lift=H)))], air=True, flap=2., wind=-8)
    cr = lambda x, rf_, y=0: A(D(HANG, lift=H + .6), (0, y, 0), (x, 6, -10), rf_, (3, 0, 13), -14, h=(4, -y, 0), ro=C1); chain('execution', [(4, S(D(HANG, body=(0, 0, 0), head=(6, 0, 0), lift=H))), (8, D(C('poke', 0, body=(0, -8, 0)), ro=(1.1, 0, -.6))), (10, D(C('poke', 1, body=(2, 10, 0)), ro=(1.1, 0, -.6))), (14, gt(1, -10)), (16.4, ns(0)), (18, ns(1)), (22, flip(ns(0))), (24, flip(ns(1))), (28, ns(0)), (30, ns(1)), (34, flip(ns(0))), (36, flip(ns(1))),
        (42, cr(-84, -20)), (46, cr(-120, -20)), (52, D(cr(-130, -30), ro=(.2, 30, 0))), (56, D(cr(-60, -16), ro=(0, 0, 0))), (62, gt(0, 14)), (66, gt(1, -16)), (72, S(D(HANG, body=(-2, 0, 0), head=(-10, 0, 0), lift=H + 1))), (79, ball(0)), (88, ball(.6)), (95, D(ball(.7, -5), ra=(-50, 26, 8), la=(-50, -26, -8), rf=-98, lf=-98)), (98, both(D(HANG, lift=H), 8, (-88, 8, 0), -6, (-76, 0, 0), o=OPEN)), (110, both(D(HANG, lift=H), 5, (-87, 8, 0), -8, (-74, 0, 0), o=OPEN)), (117, S(D(HANG, body=(0, 0, 0), head=(6, 0, 0), lift=H)))], flap=1.9, wind=6, **AR)

# ================================================================== becoming. the body is the one he was; what happens to it belongs to what comes. arms, chest, wings swell with 'grow'
def shifts(n):
    G = D(N['idle']); G.pop('sw', None); air = n == 7; up = V(G.get('lift', 0))[0]; G.setdefault('grow', (1, 1, 1)); kw = D(flap=1.9, wind=8); K1 = lambda p, a=1., c=1., w=1.: D(p, grow=(a, c, w))
    for c in 'ra rf rh ro la lf lh lo xa xf ya yf rw rt lw lt'.split():
        if c in G: G[c] = V(G[c])
    # 90 the breath goes out, the shoulders come down, the hands open: water
    go('shift_90', 46, [(5, K1(A(LOWS, (50, 0, 0), (-30, 30, 0), -100, (-30, -30, 0), -100), 1.05, 1.03)), (13, K1(both(LOWS, 56, (-40, 40, 0), -112, o=FIST), 1.06, 1.05)), (20, K1(both(STAND, -8, (-60, -30, -50), -40, (-30, 0, 0), o=OPEN), .98, .99)), (27, A(split(.3), (6, 30, 0), (-80, 40, 0), -60, (-40, -20, 30), -60, **OPEN)), (34, A(split(.4, 'r'), (12, -30, 0), (-90, -20, -20), -30, (-60, 20, 10), -80, **OPEN)), (40, A(split(.3, 'r'), (12, -20, 0), (-64, 10, -14), -46, (-20, -8, 16), -84, rh=(-30, 0, 0), **OPEN))], home=not air, **kw)
    # 91 the head drops, something laughs in the shoulders, the head comes up and the eyes are red
    q = A(split(.2), (30, 0, 0), (-4, 0, -14), -10, (-4, 0, 14), -10, h=(40, 0, 0), **LOOSE)
    go('shift_91', 50, [(7, q), (11, D(q, body=(35, 3, 0))), (14, D(q, body=(29, -3, 0))), (17, D(q, body=(38, 3, 0))), (21, K1(D(q, body=(44, 0, 0), ra=(-20, 20, -10), rf=-80, la=(-20, -20, 10), lf=-80), 1.12, 1.05)), (24, K1(both(split(.5), -16, (-60, -50, -80), -40, (-30, 0, 0), h=(-30, 0, 0), o=CLAW), 1.1, 1.04)), (32, both(split(.5), -8, (-50, -46, -74), -50, (-30, 0, 0), h=(-20, 14, 14), o=CLAW)), (40, A(split(.6), (40, 20, 6), (-30, -6, -34), -30, (-46, 4, 28), -26, h=(-34, -16, -10), **CLAW))], home=not air, **kw)
    # 92 his own arm gets away from him; he bites it back, falls on his hands, and something else stands up
    q = A(GATHER, (36, -14, 0), (-60, 46, 20), -90, (-40, 20, 40), -30, h=(6, 6, 0), ro=(0, 0, 0), lo=C1)
    go('shift_92', 56, [(6, q), (12, K1(D(q, body=(46, -20, 6), la=(-70, 30, 70), lf=-50), 1.1, 1.02)), (18, K1(D(q, body=(30, 10, -6), la=(-110, 20, 60), lf=-60), 1.18, 1.04)), (23, K1(both(LOWS, 82, (-60, 0, -14), -8, o=CLAW), 1.2, 1.08)), (28, K1(both(LOWS, 84, (-60, 0, -14), -14, h=(0, 0, 0), o=CLAW), 1.24, 1.1)), (31, K1(both(LOWS, -20, (-60, -50, -90), -50, h=(-40, 0, 0), o=CLAW), 1.08, 1.03)), (40, both(LOWS, 40, (-60, -30, -50), -40, h=(-50, 10, 0), o=CLAW)), (48, both(LOWS, 58, (-46, 0, -22), -20, h=(-50, -8, 0), o=CLAW))], home=not air, **kw)
    # 93 one hand draws a circle, the body follows it, faster, until it stops at once
    s = lambda y, li, k: turn(A(D(split(.2), lift=li), (10, 0, 0), (-80, 40 - 80 * k, -20 * k), -90 + 60 * k, (-60, -40 + 60 * k, 20), -100 + 40 * k), y)
    go('shift_93', 52, [(8, A(split(.3), (14, -30, 0), (-60, -30, -30), -50, (-20, 0, 20), -100, **OPEN)), (15, turn(A(split(.3, 'r'), (12, 30, 0), (-90, 30, 0), -40, (0, 0, 30), -90, **OPEN), 60)), (21, K1(s(400, 1.4, .2), 1.05, 1.03)), (26, K1(s(1000, 3, 0), 1.08, 1.05)), (29, K1(turn(both(D(split(.3), lift=2), -14, (-70, -60, -60), -20, o=OPEN), 1440), 1.03)), (36, turn(A(split(.6, 'r'), (16, -40, 0), (-80, 20, -10), (-40, -60, 0), (0, -20, 24), (-110, 60, 0)), 1440)), (44, turn(A(split(.4, 'r'), (12, -34, 0), (-68, 16, -16), (-50, -40, 0), (-6, -20, 20), (-106, 40, 0)), 1440))], wrap=46, home=not air, **kw)
    # 94 he stops moving altogether. the ground gives, not he. then the head comes up
    q = A(STAND, (6, 0, 0), (4, 0, -14), -12, (4, 0, 14), -12, h=(26, 0, 0), **LOOSE)
    go('shift_94', 56, [(8, q), (18, K1(D(q, ro=(0, 0, 0), lo=(0, 0, 0), ra=(4, 0, -22), rf=-30, la=(4, 0, 22), lf=-30), 1.08, 1.03)), (26, K1(D(q, body=(12, 0, 0), ro=(0, 0, 0), lo=(0, 0, 0), ra=(0, 0, -30), rf=-56, la=(0, 0, 30), lf=-56, head=(32, 0, 0)), 1.2, 1.09)), (31, K1(both(STAND, -12, (6, -20, -40), -40, h=(8, 0, 0), o=CLAW), 1.02)), (40, D(q, body=(-3, 0, 0), head=(12, 0, 0))), (48, D(q, body=(2, 6, 0), head=(-4, -6, -2)))], home=not air, **kw)
    # 95 it does not fit into him: on the knees, the back breaks open, he gets up with the ground on his shoulders
    k = both(KNEE, 52, (-30, 50, 10), -120, h=(20, 0, 0), o=FIST)
    go('shift_95', 62, [(7, both(LOWS, 40, (-20, 40, 0), -100, h=(16, 0, 0), o=FIST)), (14, K1(k, 1.1, 1.06)), (18, K1(D(k, body=(60, 5, 3)), 1.24, 1.12)), (22, K1(D(k, body=(54, -5, -3)), 1.2, 1.1)), (26, K1(D(k, body=(66, 0, 0)), 1.36, 1.2)), (31, K1(both(LOWS, 78, (-64, 0, -20), -10, h=(-20, 0, 0), o=FIST), 1.45, 1.26)), (33, K1(both(LOWS, 78, (-64, 0, -20), -10, h=(-20, 0, 0), o=FIST), 1.1, 1.04)), (41, K1(both(WIDE, 30, (-30, -20, -60), -80, h=(-10, 0, 0), o=FIST), 1.06, 1.03)), (46, both(WIDE, -34, (-50, -54, -90), -80, h=(-36, 0, 0), o=FIST)), (54, both(WIDE, 26, (-14, -14, -34), -34, o=FIST))], home=not air, **kw)
    # 96 folded into himself; the wings are the last thing to open
    c4 = D(four((-60, 40, 0), -110)); q = D(both(KNEE, 62, (-60, 60, 10), -120, h=(20, 0, 0), o=CLAW), **c4, **wings(-30, 50, -40, 60))
    go('shift_96', 64, [(8, K1(D(both(LOWS, 50, (-40, 50, 0), -110, h=(16, 0, 0), o=CLAW), **c4, **wings(-30, 50, -40, 60)), 1.05, 1.03, .02)), (18, K1(q, 1.1, 1.1, .05)), (24, K1(D(q, body=(70, 4, 0)), 1.12, 1.2, .3)), (28, K1(D(q, body=(64, -4, 0)), 1.1, 1.14, .4)), (33, K1(D(q, body=(72, 0, 0)), 1.06, 1.08, .55)), (37, K1(D(both(WIDE, -30, (-60, -50, -90), -20, h=(-30, 0, 0), o=CLAW), **four((-60, -40, -80), -30), **wings(66, -14, 34)), 1., 1., 1.12)), (44, D(both(D(HANG, lift=5), -10, (-40, -30, -60), -30, h=(0, 0, 0), o=CLAW), **four((-40, -20, -60), -50), **wings(-44, 0, -34))), (51, D(both(D(HANG, lift=4), 4, (-30, -20, -40), -40, o=CLAW), **four((-40, 0, -50), -70), **wings(48, 0, 26))), (58, D(both(split(.24), 20, (-16, -6, -30), -36, o=CLAW), **four((-46, 10, -38), -80), **wings(0, 10, -6)))], home=not air, **kw)
    # 97 he looks at his hand. there are stars in it
    o = A(D(HANG, lift=up), (2, 0, 0), (-62, 20, -4), -96, (3, 0, 13), -14, h=(20, -8, 0), rh=(-20, 0, 0), ro=P1, lo=(.75, 8, .2))
    go('shift_97', 74, [(8, D(A(STAND, (4, 0, 0), (2, 0, -12), -12, (2, 0, 12), -12, h=(24, 0, 0), **LOOSE), lift=up)), (18, D(o, lift=max(up, .6))), (28, D(o, lift=2.4, head=(18, -8, 0), body=(-2, 0, 0))), (36, D(both(D(HANG, lift=4.4), 14, (-60, 40, 6), -110, h=(20, 0, 0), o=LOOSE))), (41, both(D(HANG, lift=5.4), 20, (-60, 50, 6), -120, h=(26, 0, 0), o=FIST)), (44, both(D(HANG, lift=6), -18, (-70, -50, -80), -8, (-30, 0, 0), h=(-16, 0, 0), o=OPEN)), (56, both(D(HANG, lift=4.6), -10, (-40, -34, -56), -10, (-20, 0, 0), h=(-6, 0, 0), o=OPEN)), (66, D(A(D(HANG, lift=1.9), (0, 4, 0), (3, 0, -13), -14, (3, 0, 13), -14, h=(8, -4, 0)), ro=(.75, 8, .2), lo=(.75, 8, .2)))], air=True, home=True, flap=1.8, wind=6)
    J.ANIMS['shift'] = J.ANIMS['shift_%d' % (90 + n)]

def mirror(c): return {**c, 'bones': {q: {k: (s if k == 'scale' else {t: ([-v[0], v[1], v[2]] if k == 'position' else [v[0], -v[1], -v[2]]) for t, v in s.items()}) for k, s in ch.items()} for q, ch in c['bones'].items()}}
FORMS = (human, red, half, spiral, awakened, horned, winged, cosmic); FINISH = (100, 96, 98, 104, 98, 110, 114, 126)
if __name__ == '__main__':
    for n in [int(x) for x in sys.argv[1:]] or range(8):
        J.ANIMS.clear(); N['n'] = n; LEN.clear(); LEN.update(BASE, execution=FINISH[n]); J.HEAVY[0] = False; REST2[0] = None
        if n == 5: LEN.update(slash5=20)
        FORMS[n](); shifts(n)
        geo = json.load(open(os.path.join(HERE, '../src/main/resources/assets/denji/geo/garou%d.geo.json' % n)))['minecraft:geometry'][0]['bones']; has = {x['name'] for x in geo if x.get('cubes')} | {'root', 'hips', 'sash'}; out = {}
        for k, c in J.ANIMS.items(): c = mirror(c); c['bones'] = {q: v for q, v in c['bones'].items() if q in has}; out['animation.sung.' + k] = c
        old = json.load(open(DIR % n))['animations'] if os.path.exists(DIR % n) else {}; out.update({k: v for k, v in old.items() if k.split('.')[-1].startswith('s_')})     # the scenes' own clips stay as they are
        json.dump({'format_version': '1.8.0', 'animations': out}, open(DIR % n, 'w'), separators=(',', ':')); print(n, len(out), os.path.getsize(DIR % n) // 1024, 'KB', flush=True)
