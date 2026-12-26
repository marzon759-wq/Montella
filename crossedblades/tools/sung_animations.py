"""Sung Jin-Woo (70-79, 81, 82) and the shadows that walk behind him (80, 83-88).
He is a dagger fighter: low, close, never square to the enemy, and the hand that holds nothing is as dangerous as the one that does.
70 a frightened man with half a sword. 71 the same man with a plan. 72 the assassin, knife held backwards. 73 the trial: heels and somersaults.
74 the necromancer: one hand cuts, the other commands. 75 ice: both knives backwards, short and mean. 76 the longsword and the storm. 77 the Demon King's
daggers, never touching the ground. 78 the black heart: he stops dodging. 79 the Monarch: barely moves. 81 the giant. 82 everything at once.
His model is built as a mirror image, so every clip is authored right-handed and turned over on the way out.
usage: sung_animations.py [form ...]   (clip lengths and contact ticks belong to the server)"""
import json, os, sys, math
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
import jin_engine as J
import jin_animations as Y
from jin_animations import D, KIND, blow, Style, flip, V, LEN, LUNGE, STEP, GATHER, LOW, KNEE, WIDE, turn, NOW, M
DIR = os.path.join(HERE, '../src/main/resources/assets/denji/animations/sung%d.animation.json')
GEO = os.path.join(HERE, '../src/main/resources/assets/denji/geo/sung%d.geo.json')
J.BONE['os'] = 'offSword'
RAW = J.clip
DUAL = [False]


FORWARD = [False]
def forward(x):
    """he holds a dagger the right way round: a blade that would lie back along his own forearm is turned over in the hand"""
    x = V(x); return x if (J.rot(x) @ np.array((0, 0, -1.)))[1] < .2 else (x[0] + (180 if x[0] < 0 else -180), x[1], x[2])


def clip(name, length, keys, wrap=None, **kw):
    """as Jin's, plus the knife in the other hand"""
    if FORWARD[0]: keys = [(t, {b: forward(x) if b in ('sw', 'os') else x for b, x in k.items()}) for t, k in keys]
    RAW(name, length, keys, wrap=wrap, **kw)
    if not DUAL[0]: return
    t = [(a, V(k['os'])) for a, k in keys if 'os' in k] or [(0, V(82))]
    if t[0][0] > 0: t.insert(0, (0, t[0][1]))
    N = int(length * 2); o = {}
    for j in range(N + 1): o['%.3f' % (j / 40)] = [round(J.E.pchip([a for a, _ in t], [b[i] for _, b in t], j / 2), 2) for i in range(3)]
    J.ANIMS[name]['bones']['offSword'] = {'rotation': o}
J.clip = clip


def P(p, aim2=None, **kw):
    """Jin's pose, and the left blade can be pointed too"""
    q = J.pose(p, **kw)
    if aim2:
        r = {k: tuple(J.E.v(x)) for k, x in J.E.REST.items() if x is not None}; r.update({k: tuple(J.E.v(x)) for k, x in q.items()})
        _, _, B, bp = J.torso(r); F, _ = J.arm(B, bp, r['la'], r['lf'], 'l')
        q['os'] = J.near(J.euler(F.T @ J.look(np.array((aim2[0], aim2[1], -aim2[2]), float))), (70, 0, 0))
    return q


# ------------------------------------------------------------------ the knife held backwards: the fist leads, the edge follows
REV = (-138, 0, 0)
KIND.update({
    # hook across, from outside in; and the backhand that answers it
    'h': (D(body=(8, -50, -4), head=(-2, 46, 0), ra=(-62, -52, -70), rf=-88, sw=(-120, 0, 0)), D(body=(20, 12, 0), head=(-8, -10, 0), ra=(-86, 6, -4), rf=-30, sw=(-128, 0, 0)), D(body=(26, 58, 0), head=(-10, -50, 0), ra=(-70, 64, 26), rf=-52, sw=(-120, 0, 0))),
    'b': (D(body=(16, 56, 0), head=(-6, -50, 0), ra=(-70, 70, 26), rf=-96, sw=(-116, 0, 0)), D(body=(18, 0, 0), head=(-6, 0, 0), ra=(-88, -2, -4), rf=-16, sw=(-128, 0, 0)), D(body=(12, -54, 0), head=(-4, 50, 0), ra=(-82, -50, -58), rf=-14, sw=(-134, 0, 0))),
    # the ice pick: down past the collar bone
    'd': (D(body=(-22, -16, 0), head=(6, 14, 0), ra=(-182, -10, -8), rf=-66, sw=(-100, 0, 0)), D(body=(34, 10, 0), head=(-18, -8, 0), ra=(-84, 0, 2), rf=-22, sw=(-96, 0, 0)), D(body=(50, 16, 0), head=(-30, -12, 0), ra=(-44, 6, 6), rf=-20, sw=(-100, 0, 0))),
    # up through the guard with the elbow first
    'u': (D(body=(42, -36, -6), head=(-28, 34, 0), ra=(30, 0, -26), rf=-70, sw=(-130, 0, 0)), D(body=(0, 14, 0), head=(-4, -12, 0), ra=(-96, 0, 0), rf=-64, sw=(-120, 0, 0)), D(body=(-22, 40, 6), head=(4, -36, 0), ra=(-164, 6, -4), rf=-46, sw=(-120, 0, 0))),
    # both at once: scissors closed, scissors opened
    'x': (D(body=(-6, 0, 0), head=(0, 0, 0), ra=(-84, -40, -70), rf=-60, la=(-84, 40, 70), lf=-60, sw=(-120, 0, 0), os=(-120, 0, 0)), D(body=(26, 0, 0), head=(-12, 0, 0), ra=(-88, 10, 2), rf=-20, la=(-88, -10, -2), lf=-20, sw=(-124, 0, 0), os=(-124, 0, 0)), D(body=(36, 0, 0), head=(-18, 0, 0), ra=(-66, 56, 24), rf=-46, la=(-66, -56, -24), lf=-46, sw=(-120, 0, 0), os=(-120, 0, 0))),
    'o': (D(body=(24, 0, 0), head=(-10, 0, 0), ra=(-74, 60, 24), rf=-90, la=(-74, -60, -24), lf=-90, sw=(-116, 0, 0), os=(-116, 0, 0)), D(body=(8, 0, 0), head=(-4, 0, 0), ra=(-88, 0, -8), rf=-14, la=(-88, 0, 8), lf=-14, sw=(-130, 0, 0), os=(-130, 0, 0)), D(body=(-14, 0, 0), head=(2, 0, 0), ra=(-84, -44, -66), rf=-10, la=(-84, 44, 66), lf=-10, sw=(-134, 0, 0), os=(-134, 0, 0))),
    # the whirl, both arms out
    's': (D(root=(0, 0, 0), body=(20, 46, 0), head=(-8, -30, 0), ra=(-60, 56, 20), rf=-70, la=(-50, 20, 50), lf=-40, sw=REV, os=REV), D(root=(0, -300, 0), body=(16, -14, 4), head=(-6, 14, 0), ra=(-86, -30, -50), rf=-8, la=(-80, 34, 60), lf=-14, sw=REV, os=REV), D(root=(0, -360, 0), body=(20, -40, 0), head=(-8, 36, 0), ra=(-78, -44, -56), rf=-12, la=(-60, 30, 60), lf=-30, sw=REV, os=REV)),
})
_pose = Style.pose
def pose2(s, base, phase, left, contact):
    p = _pose(s, base, phase, left, contact)
    if 'la' in base and 'ra' not in base:  # the left hand strikes: the right one waits near the chest
        f = flip(s.free); p.update({k: f[k] for k in ('ra', 'rf', 'sw') if k in f})
    return p
Style.pose = pose2


def stance(leg, **kw):
    q = {k: tuple(J.E.v(x)) for k, x in J.E.REST.items() if x is not None}; q.update({k: V(x) for k, x in {**leg, **kw}.items()}); q['root'] = (0, 0, 0); return q
UP = D(rl=(-8, 0, -7), rs=14, ll=(6, 0, 8), ls=12, hipP=(0, 0, 0))
READY = D(rl=(16, 0, -10), rs=30, ll=(-34, 0, 10), ls=44, hipP=(0, 0, -.6))
CROUCH = D(rl=(18, 0, -14), rs=62, ll=(-66, 0, 14), ls=76, hipP=(0, 0, 0))


def start(st, a, b=None): NOW.update(two=False, idle=a, style=st)
def go(n, l, k, **kw): Y.go(n, l, k, **kw)


def fight(**moves):
    st = NOW['style']; prev = None; begins = {}
    for i in range(1, 6):
        s = moves.get('slash%d' % i)
        if prev and i > 1:
            q = Y.follow(st, prev[-1][1], len(prev) % 2 == 1); begins['slash%d' % i] = q
        prev = s
    Y.fight(st, moves, begins)


def breathe(name, length, amp=1.6, sway=1., extra=()):
    """he is never still: the weight goes from foot to foot, and now and then the hand plays with the knife"""
    g = NOW['idle']; ks = []
    for i in range(9):
        a = i / 8 * 2 * math.pi; k = D(g)
        b = V(g['body']); h = V(g['head']); r = V(g['ra']); l = V(g['la'])
        k['body'] = (b[0] + amp * math.sin(a), b[1] + sway * math.sin(a + 1), b[2]); k['head'] = (h[0] - amp * .7 * math.sin(a), h[1] - sway * math.sin(a + 1), h[2])
        k['ra'] = (r[0] + amp * 1.4 * math.sin(a - .7), r[1], r[2] - amp * .8 * math.sin(a)); k['la'] = (l[0] + amp * 1.4 * math.sin(a - 1), l[1], l[2] + amp * .8 * math.sin(a))
        k['rl'] = (V(g['rl'])[0] - amp * .7 * math.sin(a), *V(g['rl'])[1:]); k['rs'] = V(g['rs'])[0] + amp * 1.4 * math.sin(a); k['ll'] = (V(g['ll'])[0] - amp * .7 * math.sin(a), *V(g['ll'])[1:]); k['ls'] = V(g['ls'])[0] + amp * 1.4 * math.sin(a)
        ks.append((i * length / 8, k))
    for t, k in extra: ks[t][1].update(k)
    clip(name, length, ks, loop=True, flap=.45, wind=2)


def gait(name, length, run, lean, arms, bounce=1.):
    """legs from a real run: drive, heel up behind, knee through, reach, plant"""
    ks = []; leg = [(-.0, -58, 22), (.125, -36, 16), (.25, -2, 18), (.375, 30, 26), (.5, 44, 62), (.625, 14, 112), (.75, -38, 104), (.875, -64, 58)] if run else \
        [(0, -28, 6), (.125, -18, 14), (.25, -2, 8), (.375, 14, 8), (.5, 24, 22), (.625, 8, 52), (.75, -16, 44), (.875, -30, 16)]
    for i in range(9):
        f = i / 8; r = leg[i % 8]; l = leg[(i + 4) % 8]; w = math.sin(f * 2 * math.pi)
        k = D(rl=(r[1], 0, -3), rs=r[2], ll=(l[1], 0, 3), ls=l[2], hipP=(0, 0, 0), hipR=(0, 5 * w if run else 3 * w, 0), lift=(abs(math.sin(f * 2 * math.pi + .5)) * (2.4 if run else .4)) * bounce)
        k.update(arms(w, f)); b = V(k.get('body', lean)); k['body'] = (b[0], b[1] - (9 if run else 5) * w, b[2]); k.setdefault('head', (-b[0] * .8, -b[1] + (9 if run else 5) * w, 0)); ks.append((i * length / 8, k))
    clip(name, length, ks, loop=True, flap=1.5 if run else .6, wind=8 if run else 2)


def naruto(sw, os, spread=30, back=52):
    """arms thrown back, blades trailing: nothing in front of him but the wind"""
    return lambda w, f: D(body=(40, 0, 0), ra=(back + 7 * w, -6, -spread), rf=-16 + 5 * w, la=(back - 7 * w, 6, spread), lf=-16 - 5 * w, sw=sw, os=os)
def pump(sw, os, lean=16, amp=46): return lambda w, f: D(body=(lean, 0, 0), ra=(amp * w, 0, -12), rf=-70, la=(-amp * w, 0, 12), lf=-70, sw=sw, os=os)
def stroll(sw, os, lean=3, amp=16):
    g = NOW['idle']; return lambda w, f: D(body=(lean, 0, 0), ra=(V(g['ra'])[0] * .5 + amp * w, V(g['ra'])[1], V(g['ra'])[2]), rf=g['rf'], la=(V(g['la'])[0] * .5 - amp * w, V(g['la'])[1], V(g['la'])[2]), lf=g['lf'], sw=sw, os=os)


def common(run, walk, lean=30, extra=()):
    g = NOW['idle']; sw, os = g['sw'], g['os']; st = NOW['style']
    for a, b in (('rev_idle', 50), ('idle', 60)): breathe(a, b, extra=extra)
    for a, b in (('rev_run', 8), ('run', 10)): gait(a, b, True, (lean, 0, 0), run)
    for a, b in (('rev_walk', 13), ('walk', 14)): gait(a, b, False, (6, 0, 0), walk)
    leap = D(rl=(-78, 0, -8), rs=104, ll=(16, 0, 8), ls=44, body=(18, 10, 0), head=(-14, -8, 0), ra=(30, 0, -46), rf=-40, la=(-40, 0, 50), lf=-50, sw=sw, os=os, lift=0)
    for a in ('rev_jump', 'jump'): go(a, 18, [(0, D(g)), (3, leap), (9, D(leap, rl=(-56, 0, -10), rs=88, ll=(-24, 0, 10), ls=70, body=(24, -6, 0), ra=(10, 0, -64), la=(-10, 0, 64))), (18, D(leap, rl=(-26, 0, -10), rs=40, ll=(-6, 0, 10), ls=34, body=(16, 0, 0), ra=(-20, 0, -70), la=(-20, 0, 70)))], air=True, flap=2.2)
    go('land', 7, [(0, D(KNEE, body=(40, 0, 0), head=(-26, 0, 0), ra=(20, 0, -50), rf=-30, la=(-30, 0, 30), lf=-20, sw=sw, os=os)), (2, D(KNEE, body=(46, 0, 0), head=(-34, 0, 0), ra=(30, 0, -50), rf=-30, la=(-36, 0, 26), lf=-12, sw=sw, os=os))], flap=1.6)
    go('hurt', 8, [(1.5, D(STEP, body=(-16, 26, 8), head=(14, -20, -8), ra=(-30, 0, -50), rf=-60, la=(-40, 0, 50), lf=-60, sw=sw, os=os)), (4, D(GATHER, body=(18, 16, 0), head=(-10, -10, 0), ra=(-20, 0, -30), rf=-70, la=(-30, 0, 30), lf=-70, sw=sw, os=os))], flap=1.2)
    # a dodge is a vanish with a body in it: a slip, a flip, a roll under the blade
    go('dodge_back', 10, [(1, D(CROUCH, body=(20, 0, 0), ra=(20, 0, -40), la=(20, 0, 40), sw=sw, os=os)), (5, turn(D(rl=(-70, 0, -8), rs=100, ll=(-60, 0, 8), ls=100, body=(24, 0, 0), ra=(-60, 0, -50), la=(-60, 0, 50), sw=sw, os=os, lift=9), 0, -190)), (8, turn(D(CROUCH, body=(34, 0, 0), head=(-24, 0, 0), la=(-46, 0, 20), lf=-10, ra=(30, 0, -50), sw=sw, os=os), 0, -360))], wrap=8, flap=1.8)
    go('dodge_forward', 10, [(1, D(CROUCH, body=(40, 0, 0), sw=sw, os=os)), (4.5, turn(D(rl=(-90, 0, -8), rs=120, ll=(-84, 0, 8), ls=120, body=(48, 0, 0), head=(20, 0, 0), ra=(-60, 0, -30), rf=-60, la=(-60, 0, 30), lf=-60, sw=sw, os=os, lift=2), 0, 200)), (7.5, turn(D(CROUCH, body=(36, 20, 0), head=(-28, -16, 0), ra=(40, 0, -44), rf=-30, la=(-40, 0, 20), lf=-20, sw=sw, os=os), 0, 360))], wrap=7.5, flap=1.8)
    slip = D(rl=(-30, 0, 16), rs=60, ll=(-20, 0, 40), ls=30, hipP=(0, 0, 0), body=(24, 30, 26), head=(-14, -26, -16), ra=(30, 0, -60), rf=-40, la=(-50, 0, 30), lf=-70, sw=sw, os=os)
    go('dodge_right', 10, [(2.5, slip), (6, turn(D(slip, body=(30, 40, 18)), -200)), (8.5, turn(D(CROUCH, body=(28, 0, 0), head=(-18, 0, 0), sw=sw, os=os), -360))], wrap=8.5, flap=1.8)
    go('dodge_left', 10, [(2.5, flip(slip) | D(sw=sw, os=os)), (6, turn(flip(D(slip, body=(30, 40, 18))) | D(sw=sw, os=os), 200)), (8.5, turn(D(CROUCH, body=(28, 0, 0), head=(-18, 0, 0), sw=sw, os=os), 360))], wrap=8.5, flap=1.8)


def shield(two=False):
    """caught on the flat, close to the body"""
    if DUAL[0]: b = P(D(READY, body=(10, 0, 0), head=(-6, 0, 0)), hand=(1.8, 23, 10), aim=(-.75, .66, .1), left=(-1.8, 23, 9.2), aim2=(.75, .66, .1))
    else: b = P(D(READY, body=(10, -16, 0), head=(-6, 14, 0)), hand=(3, 24, 10), aim=(-1, .35, .12), left=(-3.6, 23, 8.6))
    go('guard', 32, [(0, b), (8, D(b, body=(12, V(b['body'])[1], 0))), (16, b), (24, D(b, body=(9, V(b['body'])[1], 0))), (32, b)], loop=True, flap=.5)
    out = D(LUNGE, body=(4, -44, 0), head=(-2, 40, 0), ra=(-96, -50, -50), rf=-14, sw=(60, 0, 0), la=(-60, 0, 40), lf=-60)
    if DUAL[0]: out.update(la=(-96, 50, 50), lf=-14, os=(60, 0, 0), body=(-10, 0, 0), head=(4, 0, 0))
    go('parry', 8, [(0, b), (1.5, D(b, hipP=(0, 0, 1.6))), (3, out)], flap=1.3)


# ------------------------------------------------------------------ hands that command
def palm(**kw): return D(READY, body=(6, -34, 0), head=(0, 30, 0), la=(-92, -10, 4), lf=-4, **kw)
def commands(sw, os, regal=False):
    """Ruler's Authority: the hand opens, the air closes, the fist decides. And the word itself."""
    a = D(ra=(24, 0, -26), rf=-26, sw=sw, os=(82, 0, 0) if DUAL[0] else os)
    leg = UP if regal else READY
    reach_ = D(palm(**a), **leg)
    pull = D(leg, body=(-4, 30, 0), head=(2, -26, 0), la=(-30, 20, 34), lf=-118, **a)
    hit = Y.follow(NOW['style'], NOW['pick'], True)
    go('grip', 14, [(2, D(leg, body=(4, 10, 0), la=(-40, 0, 40), lf=-90, **a)), (4, reach_), (5, D(reach_, la=(-96, -10, 4))), (6.5, pull), (8.6, D(GATHER, body=(8, -46, 0), head=(-2, 42, 0), la=(-60, 20, 30), lf=-60, ra=(-60, -40, -60), rf=-90, sw=sw, os=os)), (11, D(hit, root=(0, 0, 0)))], flap=1.3)
    # ARISE. the arm goes out over the dead, palm up, and lifts; the coat goes with it
    low = D(leg, body=(16, -14, 0), head=(2, 12, 0), la=(-44, -4, 12), lf=-10, **a)
    high = D(UP, body=(-12, -22, 0), head=(-6, 18, 0), la=(-128, -6, 16), lf=-34, ra=(30, 0, -40), rf=-20, sw=sw, os=os)
    go('signature', 24, [(3, D(leg, body=(4, 20, 0), head=(4, -16, 0), la=(-20, 20, 10), lf=-110, **a)), (6.5, low), (8.5, D(low, body=(18, -16, 0))), (11, high), (17, D(high, body=(-15, -24, 0), la=(-134, -6, 18)))], flap=1.9, wind=16)


def stealth(kind):
    """gone at 4; at 11 the knife is already through"""
    sw = NOW['idle']['sw']; f = Y.follow(NOW['style'], kind, True)
    m = kind.lstrip('-'); w, h, z = KIND[m]; c = NOW['style'].pose({**w, **h}, 'c', True, {**w, **h})
    go('signature', 24, [(2, D(CROUCH, body=(44, 30, 0), head=(-34, -26, 0), ra=(20, 40, -10), rf=-90, la=(-30, 0, 30), lf=-90, sw=sw)), (4, D(LOW, body=(58, 40, 0), head=(-46, -34, 0), ra=(30, 40, -10), rf=-100, la=(-20, 0, 30), lf=-100, sw=sw)),
                         (8.5, NOW['style'].pose(w, 'w', True, h)), (11, D(c, root=(0, 0, 0))), (12.6, D(f)), (17, D(f))], flap=1.8)


def hurl(sw, two=False):
    """the knife leaves the fingers at 9"""
    wind = D(STEP, body=(-10, -52, 6), head=(0, 48, 0), ra=(-150, -20, -40), rf=-104, sw=(60, 0, 0), la=(-80, 0, 10), lf=-20)
    rel = D(LUNGE, body=(26, 26, 0), head=(-12, -22, 0), ra=(-96, 4, 0), rf=-4, sw=(84, 0, 0), la=(30, 0, 40), lf=-50)
    end = D(LUNGE, body=(36, 50, 0), head=(-18, -44, 0), ra=(-46, 40, 20), rf=-14, sw=(84, 0, 0), la=(40, 0, 44), lf=-40)
    if two:
        for q, l in ((wind, D(la=(-150, 20, 40), lf=-104, os=(60, 0, 0), body=(-22, 0, 0), head=(8, 0, 0))), (rel, D(la=(-96, -4, 0), lf=-4, os=(84, 0, 0), body=(30, 0, 0), head=(-16, 0, 0))), (end, D(la=(-46, -40, -20), lf=-14, os=(84, 0, 0), body=(42, 0, 0), head=(-26, 0, 0)))): q.update(l)
    go('wave', 18, [(4.5, wind), (7, D(wind, hipP=(0, 0, .6))), (9, rel), (11, end), (13.5, D(end, sw=sw))], flap=1.5)


# ------------------------------------------------------------------ shared by the live finishers (prefix s_)
def scenes(sw, os):
    a = D(sw=sw, os=os)
    trail = D(naruto(sw, os)(0, 0)); body = D(body=(50, 0, 0), head=(-42, 0, 0))
    go('s_dash', 12, [(0, D(LUNGE, **{**trail, **body})), (3, D(STEP, **{**trail, **body})), (6, D(LUNGE, **{**trail, **body})), (9, D(STEP, **{**trail, **body})), (12, D(LUNGE, **{**trail, **body}))], flap=2., loop=True)
    X = D(LUNGE, body=(30, 0, 0), head=(-18, 0, 0), ra=(-60, 56, 24), rf=-20, la=(-60, -56, -24), lf=-20, sw=(82, 0, 0), os=(82, 0, 0)); O = D(LUNGE, body=(10, 0, 0), head=(-6, 0, 0), ra=(-60, -46, -76), rf=-6, la=(-60, 46, 76), lf=-6, sw=(84, 0, 0), os=(84, 0, 0))
    if not DUAL[0]: X = Y.follow(NOW['style'], 'R', True); O = Y.follow(NOW['style'], 'L', True)
    go('s_pass', 14, [(0, D(GATHER, **{k: v for k, v in X.items() if k not in GATHER})), (3, X), (5, O), (14, D(O, body=(16, V(O['body'])[1], 0)))], flap=1.8)
    # a storm of cuts, looping: six in twelve ticks, never the same line
    st = Style(1.05, .8, .9, flap=1.4, free=D(NOW['style'].free)); seq = NOW['rain']; g = [(0, None)]
    ks = []
    for i, k in enumerate(seq):
        m = k.startswith('-'); w, h, f = KIND[k.lstrip('-')]; h2 = {**w, **h}; f2 = {**h2, **f}
        if m: h2, f2 = flip(h2), flip(f2)
        for t, q, ph in ((0, h2, 'c'), (1, f2, 'f')):
            q = {x: y for x, y in q.items() if x != 'root'}; ks.append((i * 2 + t, st.pose(q, ph, i % 2 == 0, h2)))
    ks.append((12, D(ks[0][1]))); go('s_flurry', 12, ks, flap=1.6, loop=True)
    go('s_rise', 14, [(0, D(CROUCH, body=(46, -30, 0), head=(-34, 26, 0), ra=(30, 0, -30), rf=-30, la=(30, 0, 30), lf=-30, **a)), (3, turn(D(rl=(-130, 0, 0), rs=4, ll=(20, 0, 8), ls=20, body=(-16, 0, 0), ra=(20, 0, -60), la=(20, 0, 60), lift=5, **a), 0, -30)), (9, turn(D(rl=(-60, 0, -8), rs=100, ll=(-50, 0, 8), ls=100, body=(20, 0, 0), ra=(-40, 0, -60), la=(-40, 0, 60), lift=6, **a), 0, -300)), (11, turn(D(rl=(-20, 0, -10), rs=60, ll=(10, 0, 10), ls=50, body=(-20, 0, 0), ra=(-150, 0, -30), rf=-40, la=(-150, 0, 30), lf=-40, lift=5, **a), 0, -360)), (14, turn(D(rl=(-20, 0, -10), rs=60, ll=(10, 0, 10), ls=50, body=(-26, 0, 0), ra=(-170, 0, -26), rf=-40, la=(-170, 0, 26), lf=-40, lift=5, **a), 0, -360))], air=True, wrap=11, flap=2.)
    SKY = D(rl=(10, 0, -10), rs=80, ll=(-40, 0, 10), ls=100, body=(-28, 0, 0), head=(30, 0, 0), ra=(-184, 0, -16), rf=-50, la=(-184, 0, 16), lf=-50, sw=(-100, 0, 0), os=(-100, 0, 0), lift=4)
    PIN = D(KNEE, body=(56, 0, 0), head=(-34, 0, 0), ra=(-50, 0, 2), rf=-24, la=(-50, 0, -2), lf=-24, sw=(-90, 0, 0), os=(-90, 0, 0), lift=0)
    go('s_fall', 18, [(0, SKY), (8, D(SKY, body=(-34, 0, 0))), (10.5, D(PIN, lift=1)), (12, PIN), (18, D(PIN, body=(52, 0, 0)))], flap=1.9)
    P1 = D(palm(ra=(24, 0, -30), rf=-24, sw=sw, os=(82, 0, 0)), **UP)
    go('s_hand', 28, [(0, D(UP, body=(4, 10, 0), la=(-30, 0, 30), lf=-100, ra=(20, 0, -20), rf=-20, **a)), (3, P1), (9, D(P1, la=(-110, -10, 4))), (12, D(P1, body=(-6, -30, 0), la=(-160, -6, 10), lf=-10)), (18, D(P1, body=(-6, -30, 0), la=(-164, -6, 10), lf=-10)), (20.5, D(LUNGE, body=(38, -30, 0), head=(-20, 26, 0), la=(-40, -8, 4), lf=-6, ra=(30, 0, -40), rf=-24, **a)), (28, D(LUNGE, body=(36, -30, 0), head=(-20, 26, 0), la=(-38, -8, 4), lf=-6, ra=(30, 0, -40), rf=-24, **a))], flap=1.6, wind=10)
    low = D(UP, body=(14, -14, 0), head=(4, 12, 0), la=(-46, -4, 10), lf=-8, ra=(24, 0, -26), rf=-20, **a); high = D(UP, body=(-14, -22, 0), head=(-4, 18, 0), la=(-132, -6, 16), lf=-30, ra=(34, 0, -44), rf=-16, **a)
    go('s_arise', 30, [(0, D(NOW['idle'])), (5, low), (11, D(low, body=(17, -16, 0))), (14, high), (30, D(high, body=(-17, -24, 0)))], flap=2.2, wind=22)
    # it is over: the knives turn once round the fingers and hang; he does not look back
    go('s_after', 30, [(0, O), (5, D(UP, body=(8, -10, 0), head=(8, 0, 0), ra=(-20, 0, -30), rf=-40, la=(-20, 0, 30), lf=-40, sw=(82, 0, 0), os=(82, 0, 0))), (13, D(UP, body=(0, 0, 0), head=(6, 0, 0), ra=(4, 0, -18), rf=-16, la=(4, 0, 18), lf=-16, sw=(82 + 360 - 220 if V(sw)[0] < 0 else 442, 0, 0), os=(442 - (220 if V(os)[0] < 0 else 0), 0, 0))), (30, D(UP, body=(-3, 0, 0), head=(4, 14, 0), ra=(5, 0, -18), rf=-14, la=(5, 0, 18), lf=-14))], flap=.9)
    thr = D(STEP, body=(-18, -40, 6), head=(4, 36, 0), ra=(-160, -14, -30), rf=-100, sw=(60, 0, 0), la=(-80, 0, 10), lf=-20, os=(82, 0, 0)); rel = D(LUNGE, body=(30, 30, 0), head=(-14, -26, 0), ra=(-94, 4, 0), rf=-4, sw=(84, 0, 0), la=(30, 0, 40), lf=-50, os=(82, 0, 0))
    go('s_throw', 12, [(0, thr), (3, rel), (5, D(rel, body=(38, 46, 0), ra=(-50, 36, 16))), (7, thr), (9, rel), (12, D(rel, body=(38, 46, 0), ra=(-50, 36, 16)))], flap=1.4)
    bolt = P(D(WIDE, body=(-14, 0, 0), head=(-14, 0, 0), la=(-20, 0, 60), lf=-40, os=os), hand=(4, 38, 1), aim=(0, 1, .05))
    go('s_bolt', 26, [(0, D(NOW['idle'])), (5, bolt), (13, D(bolt, body=(-18, 0, 0))), (15.5, D(KNEE, body=(48, 4, 0), head=(-30, -4, 0), ra=(-60, 0, 4), rf=-6, sw=(56, 0, 0), la=(30, 0, 50), lf=-30, os=os)), (26, D(KNEE, body=(46, 4, 0), head=(-30, -4, 0), ra=(-58, 0, 4), rf=-6, sw=(56, 0, 0), la=(30, 0, 50), lf=-30, os=os))], flap=1.9, wind=14)
    punch = D(LUNGE, body=(44, 40, 0), head=(-20, -36, 0), ra=(-70, 4, 0), rf=-4, sw=(-100, 0, 0), la=(40, 0, 30), lf=-90, os=(-100, 0, 0))
    go('s_fist', 22, [(0, D(WIDE, body=(-22, -44, 0), head=(4, 40, 0), ra=(-172, -10, -30), rf=-90, sw=(-100, 0, 0), la=(-70, 0, 20), lf=-30, os=(-100, 0, 0))), (6, D(WIDE, body=(-28, -50, 0), head=(4, 44, 0), ra=(-180, -10, -30), rf=-96, sw=(-100, 0, 0), la=(-70, 0, 20), lf=-30, os=(-100, 0, 0))), (8.5, punch), (22, D(punch, body=(48, 42, 0)))], flap=1.8)


def execution(n):
    """only seen when there is no room for the real one: short, but it is his"""
    a = json.load(open(DIR % n))['animations'].get('animation.sung.execution')
    return a


# ================================================================== the twelve
F = (82, 0, 0)
RINGR = lambda b=30, l=LOW: D(l, body=(b, -36, 0), head=(-b * .6, 28, 0), ra=(-84, -34, -54), rf=-6, sw=REV, la=(-70, 40, 62), lf=-12, os=REV)
RINGF = lambda b=16, l=LUNGE: D(l, body=(b, -36, 0), head=(-b * .6, 28, 0), ra=(-86, -30, -52), rf=-3, sw=(84, 8, 0), la=(-84, 34, 58), lf=-3, os=(84, -8, 0))
def coil(b, sw, os): return D(LOW, body=(b, 54, 0), head=(-b * .5, -40, 0), ra=(-40, 60, 24), rf=-70, la=(-30, 20, 50), lf=-40, sw=sw, os=os)
def whirl(ring, sw, os, up=0): go('burst', 24, [(3, coil(36, sw, os)), (6, turn(ring(40, LOW), -240)), (12, turn(ring(20, GATHER), -600, lift=up)), (18, turn(ring(40, LOW), -960)), (20, turn(ring(44, LOW), -1080))], flap=1.9, wrap=20)
def dash(sw, os): go('dash', 14, [(1.5, D(CROUCH, body=(56, 0, 0), head=(-44, 0, 0), ra=(60, 0, -34), rf=-14, la=(60, 0, 34), lf=-14, sw=sw, os=os)), (4, D(LUNGE, body=(62, 0, 0), head=(-52, 0, 0), ra=(66, 0, -30), rf=-8, la=(66, 0, 30), lf=-8, sw=sw, os=os)), (6, D(Y.follow(NOW['style'], NOW['pick'], True), root=(0, 0, 0))), (9, D(STEP, body=(34, -30, 0), head=(-24, 26, 0), ra=(-40, -44, -50), rf=-14, la=(40, 0, 44), lf=-20, sw=sw, os=os))], flap=2.)


def f70():
    """he is afraid, he is tired, and he will not lie down"""
    st = Style(1.25, 1.1, .8, flap=1., shake=.5, hold=.6, free=D(la=(-30, 0, 44), lf=-70))
    start(st, stance(READY, body=(20, -8, 4), head=(-12, 6, -4), ra=(-34, 10, -10), rf=-54, sw=(72, -10, 0), la=(-14, 20, -8), lf=-76)); NOW.update(pick='T', rain=['R', 'L', 'O', 'T', 'U', '-P'])
    fight(slash1=[(4, 'R')], slash2=[(4, 'L')], slash3=[(7, 'O')], slash4=[(5, '-SH')], slash5=[(9, 'O')], counter=[(3, 'B'), (7, 'T')], lunge=[(6, 'T')], smash=[(13, 'O')], flurry=[(4, 'R'), (7, 'L'), (10, 'O'), (13, 'T'), (16, 'R'), (19, 'O')], cross=[(7, 'R'), (13, 'L')])
    common(pump((70, 0, 0), F, 24, 56), stroll((78, 0, 0), F, 12, 14))
    hurl((72, 0, 0)); go('burst', 24, [(6, D(LUNGE, body=(24, 40, 0), head=(-10, -34, 0), ra=(-60, 54, 20), rf=-14, sw=F)), (9, D(GATHER, body=(4, -44, 0), head=(0, 40, 0), ra=(-120, -30, -60), rf=-50, sw=(60, 0, 0))), (12, D(LUNGE, body=(22, -40, 0), head=(-10, 34, 0), ra=(-78, -46, -50), rf=-8, sw=F)), (15, D(STEP, body=(-26, 0, 0), head=(8, 0, 0), ra=(-186, 0, 0), rf=-50, sw=(10, 0, 0))), (18, D(LUNGE, body=(46, 6, 0), head=(-30, -6, 0), ra=(-44, 0, 6), rf=-6, sw=(60, 0, 0)))], flap=1.3)
    dash((72, 0, 0), F); stealth('T'); shield()
    go('grip', 14, [(3, D(READY, body=(10, 36, 0), head=(-2, -30, 0), la=(-60, 0, 50), lf=-80)), (5.5, D(LUNGE, body=(26, -36, 0), head=(-10, 30, 0), la=(-92, -10, 0), lf=-4)), (7, D(GATHER, body=(4, 20, 0), head=(0, -18, 0), la=(-40, 10, 20), lf=-116, ra=(30, 0, -26), rf=-110, sw=F)), (11, D(LUNGE, body=(24, 46, 0), head=(-8, -42, 0), ra=(-92, 0, 0), rf=0, sw=(84, 0, 0), la=(-30, 10, 30), lf=-110))], flap=1.2)
    # Last Stand: on one knee, up with the blade, and everything he has left, five times
    go('ultimate', 40, [(5, P(D(KNEE, body=(46, 0, 0), head=(-10, 0, 0), grip=1), hand=(1, 13, 11), aim=(0, -1, .1))), (9, D(LUNGE, body=(-14, 34, 0), head=(0, -30, 0), ra=(-168, 6, 0), rf=-10, sw=(64, 0, 0))), (14, D(LUNGE, body=(30, 48, 0), head=(-12, -42, 0), ra=(-40, 48, 20), rf=-12, sw=(80, 0, 0))), (19, D(STEP, body=(16, -46, 0), head=(-4, 42, 0), ra=(-76, -46, -48), rf=-8, sw=F)), (24, D(LUNGE, body=(24, 46, 0), head=(-8, -42, 0), ra=(-92, 0, 0), rf=0, sw=(84, 0, 0))), (26.5, D(STEP, body=(-34, 0, 0), head=(14, 0, 0), ra=(-190, 0, 8), rf=-50, sw=(0, 0, 0), grip=1)), (29, P(D(KNEE, body=(54, 0, 0), head=(-36, 0, 0), grip=1), hand=(.6, 11, 14), aim=(0, -.2, 1))), (36, P(D(KNEE, body=(48, 0, 0), head=(-20, 0, 0), grip=1), hand=(.6, 11, 14), aim=(0, -.3, 1)))], shake=.6, flap=1.4)


def assassin(n):
    """71, 72, 73: one knife"""
    rev = n == 72; sw = REV if rev else F
    fr = D(la=(-50, 10, 26), lf=-84)
    if n == 71:
        start(Style(1.05, .95, .8, flap=1.1, free=fr, hold=.45), stance(READY, body=(14, -26, 0), head=(-8, 24, 0), ra=(4, 0, -22), rf=-52, sw=(70, -14, 0), la=(-58, 14, 10), lf=-70)); NOW.update(pick='T', rain=['T', 'R', 'L', 'T', 'U', '-P'])
        fight(slash1=[(4, 'T')], slash2=[(4, 'L')], slash3=[(7, 'KR')], slash4=[(5, 'U')], slash5=[(4, 'R'), (9, 'SP')], counter=[(3, 'L'), (7, 'T')], lunge=[(6, 'T')], smash=[(13, 'SO')], flurry=[(4, 'T'), (7, 'R'), (10, 'L'), (13, 'T'), (16, 'U'), (19, 'O')], cross=[(7, 'R'), (13, 'UL')])
        common(naruto(F, F, 22), stroll((76, 0, 0), F)); whirl(RINGF, F, F)
    elif n == 72:
        start(Style(1.15, 1, 1.25, flap=1.4, free=D(la=(-44, 10, 40), lf=-96), hold=.35), stance(CROUCH, body=(34, -34, 0), head=(-24, 32, 0), ra=(-20, -10, -34), rf=-84, sw=REV, la=(-40, 16, 14), lf=-60)); NOW.update(pick='b', rain=['h', 'b', 'u', 'd', 'b', 'h'])
        fight(slash1=[(4, 'h')], slash2=[(4, 'b')], slash3=[(7, 's')], slash4=[(5, 'u')], slash5=[(4, 'b'), (9, 'd')], counter=[(3, 'KS'), (7, 'd')], lunge=[(6, 'b')], smash=[(13, 'd')], flurry=[(4, 'h'), (7, 'b'), (10, 'u'), (13, 'd'), (16, 'b'), (19, 's')], cross=[(7, 'h'), (13, 'b')])
        common(naruto(REV, REV, 30, 58), stroll(REV, REV, 16, 12)); whirl(RINGR, REV, REV)
    else:
        start(Style(1.1, 1, 1., flap=1.6, free=fr, hold=.4), stance(READY, body=(10, 24, 0), head=(-4, -22, 0), ra=(-40, 20, -8), rf=-70, sw=(60, -20, 0), la=(10, 0, 40), lf=-60)); NOW.update(pick='L', rain=['R', '-KS', 'L', 'U', 'KF', 'T'])
        fight(slash1=[(4, 'L')], slash2=[(4, 'R')], slash3=[(7, 'KR')], slash4=[(5, 'KU')], slash5=[(4, 'SP'), (9, 'SO')], counter=[(3, 'KB'), (7, 'SP')], lunge=[(6, 'KJ')], smash=[(13, 'SO')], flurry=[(4, 'R'), (7, 'KS'), (10, 'L'), (13, 'KU'), (16, 'T'), (19, 'SO')], cross=[(7, 'SP'), (13, 'KB')])
        common(naruto(F, F, 36, 50), stroll((76, 0, 0), F)); whirl(RINGF, F, F, up=5)
    hurl(sw); dash(sw, sw); stealth({71: 'T', 72: 'b', 73: 'SP'}[n]); shield()
    # the hook: a chain of light leaves the free hand, takes, and brings him onto the point
    pk = NOW['pick']; hit = Y.follow(NOW['style'], pk, True)
    go('grip', 14, [(2.5, D(GATHER, body=(10, 40, 0), head=(-2, -34, 0), la=(-140, 20, 50), lf=-90, sw=sw)), (4.5, D(LUNGE, body=(20, -34, 0), head=(-6, 30, 0), la=(-94, -8, 0), lf=-2, sw=sw)), (7, D(GATHER, body=(-4, 40, 0), head=(4, -34, 0), la=(-20, 24, 30), lf=-124, ra=(20, 0, -30), rf=-100, sw=sw)), (11, D(hit, root=(0, 0, 0)))], flap=1.4)
    if n == 71:  # the instant dungeon: a hand on the air, the window opens, and he is through it four times
        tap = D(UP, body=(4, -20, 0), head=(0, 18, 0), la=(-96, -6, 6), lf=-10, sw=(70, 0, 0)); seq = ['R', 'T', 'L', 'O']
    elif n == 72: tap = D(CROUCH, body=(50, 30, 0), head=(-38, -26, 0), ra=(-50, 40, 10), rf=-110, sw=REV, la=(-70, 0, -10), lf=-90); seq = ['h', 'b', 'u', 'd']
    else: tap = D(LUNGE, body=(-10, 30, 0), head=(8, -28, 0), ra=(-20, 0, -70), rf=-10, sw=(84, 0, 0), la=(-20, 0, 70), lf=-10); seq = ['KU', 'SP', 'KB', 'SO']
    ult(tap, 9, [(14, seq[0]), (19, seq[1]), (24, seq[2]), (29, seq[3])])


def ult(tap, at, hits, hold=6, **kw):
    """the stillness first, then the blows, each on the server's tick"""
    st = NOW['style']; ks = [(at - hold + 1, D(tap)), (at, D(tap, hipP=(0, 0, V(tap.get('hipP', 0))[2] - .6)))]; acc = 0; wrap = None; last = at
    for i, (c, k) in enumerate(hits):
        m = k.startswith('-'); w, h, f = KIND[k.lstrip('-')]; h2 = {**w, **h}; f2 = {**h2, **f}
        if m: w, h2, f2 = flip(w), flip(h2), flip(f2)
        l = i % 2 == 0; r = lambda q: (V(q.get('root', 0))[0], V(q.get('root', 0))[1] + acc, V(q.get('root', 0))[2])
        for t, q, ph in ((c - 2.4, w, 'w'), (c, h2, 'c'), (c + 1.4, f2, 'f')):
            q = D(st.pose(q, ph, l, h2)); q['root'] = r(q); q.setdefault('hipR', (0, 0, 0)); ks.append((t, q))
        rx, ry, _ = V(f2.get('root', 0))
        if abs(rx) > 180:  # over the head and down: level again before anything else
            ks[-1][1]['root'] = (360 * round(rx / 360), acc, 0); wrap = c + 1.4; ks.append((c + 1.45, D(ks[-1][1], root=(360 * round(rx / 360), acc, 0))))
        elif abs(ry) > 100: acc += 360 * (1 if ry > 0 else -1); ks[-1][1]['root'] = (0, acc, 0); wrap = c + 1.4
    ks.append((min(37, ks[-1][0] + 4), D(ks[-1][1])))
    last = V(ks[-1][1]['root'])
    go('ultimate', 40, ks, wrap=(ks[-1][0] if any(last) else None), flap=1.8, **kw)


def f74():
    start(Style(1., .95, .8, flap=1.3, free=D(la=(-20, 0, 44), lf=-40, os=F), hold=.4), stance(READY, body=(6, -24, 0), head=(-2, 22, 0), ra=(10, 0, -26), rf=-40, sw=(74, -10, 0), la=(-26, 10, 24), lf=-50, os=(74, 10, 0))); NOW.update(pick='T', rain=['R', '-R', 'L', '-L', 'X', 'XO'])
    fight(slash1=[(4, 'R')], slash2=[(4, '-R')], slash3=[(7, 'X')], slash4=[(5, '-U')], slash5=[(4, 'XO'), (9, 'SS')], counter=[(3, '-L'), (7, 'T')], lunge=[(6, 'TT')], smash=[(13, 'DD')], flurry=[(4, 'R'), (7, '-R'), (10, 'L'), (13, '-L'), (16, 'X'), (19, 'XO')], cross=[(7, 'X'), (13, 'XO')])
    common(naruto(F, F, 26), stroll((78, 0, 0), (78, 0, 0))); whirl(RINGF, F, F); hurl(F); dash(F, F); commands(F, F); shield()
    call = D(UP, body=(-10, -16, 0), head=(-4, 12, 0), la=(-120, -4, 30), lf=-30, ra=(20, 0, -50), rf=-20, sw=F, os=(60, 0, 0)); ult(call, 13, [(23, 'X'), (28, 'DD')], wind=14)


def f75():
    start(Style(1.15, 1, 1.2, flap=1.3, free=D(la=(-60, 20, 20), lf=-90, os=REV), hold=.4), stance(CROUCH, body=(30, 20, 0), head=(-20, -18, 0), ra=(-56, 10, -20), rf=-84, sw=REV, la=(-20, 0, 40), lf=-70, os=REV)); NOW.update(pick='d', rain=['h', '-h', 'b', '-b', 'x', 'o'])
    fight(slash1=[(4, 'h')], slash2=[(4, '-h')], slash3=[(7, 'o')], slash4=[(5, '-u')], slash5=[(4, 'x'), (9, 's')], counter=[(3, '-b'), (7, 'd')], lunge=[(6, 'x')], smash=[(13, 'd')], flurry=[(4, 'h'), (7, '-h'), (10, 'b'), (13, '-b'), (16, 'x'), (19, 'o')], cross=[(7, 'x'), (13, 'o')])
    common(naruto(REV, REV, 34, 56), stroll(REV, REV, 14)); hurl(REV, True); dash(REV, REV); commands(REV, REV); shield()
    # the ice ring: both knives into the ground, three times, and winter comes out of it
    st = D(KNEE, body=(54, 0, 0), head=(-36, 0, 0), ra=(-54, 0, 4), rf=-26, la=(-54, 0, -4), lf=-26, sw=(-92, 0, 0), os=(-92, 0, 0)); up = D(WIDE, body=(-16, 0, 0), head=(4, 0, 0), ra=(-176, 0, -14), rf=-60, la=(-176, 0, 14), lf=-60, sw=(-100, 0, 0), os=(-100, 0, 0))
    go('burst', 24, [(3.5, up), (6, st), (9, turn(D(coil(30, REV, REV)), -90)), (12, turn(RINGR(36, LOW), -330)), (13.5, turn(RINGR(36, LOW), -360)), (15.5, turn(D(up, lift=3), -360)), (18, turn(st, -360)), (21, turn(D(st, body=(50, 0, 0)), -360))], flap=1.7, wrap=13.5)
    ult(D(WIDE, body=(-8, 0, 0), head=(0, 0, 0), ra=(-60, -30, -70), rf=-10, la=(-60, 30, 70), lf=-10, sw=REV, os=REV), 13, [(23, 's'), (28, 'd')], wind=16)


def f76():
    """a long blade in one hand, the storm in the other"""
    DUAL[0] = False
    start(Style(1.2, 1.05, 1.05, flap=1.5, free=D(la=(24, 0, 48), lf=-40), hold=.5), stance(READY, body=(8, -36, 0), head=(-2, 34, 0), ra=(18, -10, -34), rf=-24, sw=(58, 0, 0), la=(-40, 10, 30), lf=-60)); NOW.update(pick='O', rain=['R', 'L', 'U', 'O', 'H', 'UL'])
    fight(slash1=[(4, 'H')], slash2=[(4, 'L')], slash3=[(7, 'O')], slash4=[(5, 'UL')], slash5=[(9, 'SP')], counter=[(3, 'B'), (7, 'H')], lunge=[(6, 'T')], smash=[(13, 'SO')], flurry=[(4, 'R'), (7, 'L'), (10, 'U'), (13, 'O'), (16, 'H'), (19, 'SP')], cross=[(7, 'R'), (13, 'UL')])
    common(naruto((52, 0, 0), F, 34, 46), stroll((52, 0, 0), F)); dash((52, 0, 0), F); commands((60, 0, 0), F); shield(); whirl(RINGF, F, F, up=3)
    high = P(D(GATHER, body=(-16, -10, 0), head=(-8, 8, 0), la=(-30, 0, 60), lf=-30), hand=(4, 38, 0), aim=(0, 1, .05)); down = D(LUNGE, body=(38, 14, 0), head=(-22, -10, 0), ra=(-62, 4, 4), rf=-4, sw=(70, 0, 0), la=(40, 0, 50), lf=-30)
    go('wave', 18, [(5, high), (7.4, D(high, body=(-20, -12, 0))), (9, down), (14, D(down, body=(42, 16, 0)))], flap=1.7)
    sky = P(D(WIDE, body=(-18, 0, 0), head=(-20, 0, 0), la=(-10, 0, 76), lf=-20), hand=(4, 39, 0), aim=(0, 1, .02)); ult(sky, 13, [(23, 'SP'), (28, 'O')], wind=18)


def f77():
    start(Style(1.1, 1, 1., flap=1.7, free=D(la=(-30, 0, 50), lf=-40, os=F), hold=.35), stance(CROUCH, body=(24, -20, 0), head=(-16, 18, 0), ra=(20, 0, -44), rf=-24, sw=(76, 0, 0), la=(-46, 20, 20), lf=-50, os=(76, 0, 0))); NOW.update(pick='X', rain=['X', '-L', 'XO', 'R', '-R', 'TT'])
    fight(slash1=[(4, 'XO')], slash2=[(4, '-L')], slash3=[(7, 'SS')], slash4=[(5, 'KB')], slash5=[(4, 'X'), (9, 'SO')], counter=[(3, 'KB'), (7, 'X')], lunge=[(6, 'TT')], smash=[(13, 'DD')], flurry=[(4, 'R'), (7, '-R'), (10, 'SS'), (13, 'X'), (16, 'XO'), (19, 'SO')], cross=[(7, 'X'), (13, 'SS')])
    common(naruto(F, F, 40, 60), stroll((78, 0, 0), (78, 0, 0))); whirl(RINGF, F, F, up=6); hurl(F, True); dash(F, F); commands(F, F); shield()
    fan = D(rl=(-70, 0, -8), rs=100, ll=(10, 0, 8), ls=50, body=(-20, 0, 0), head=(6, 0, 0), ra=(-110, -30, -60), rf=-10, la=(-110, 30, 60), lf=-10, sw=F, os=F, lift=9); ult(fan, 13, [(23, 'SS'), (28, 'DD')], wind=10)


def f78():
    """the heart of a dragon: he walks into it"""
    start(Style(1.3, 1.15, 1.05, flap=1.4, free=D(la=(20, 0, 46), lf=-50, os=F), hold=.5), stance(WIDE, body=(20, 0, 0), head=(-12, 0, 0), ra=(-6, 0, -46), rf=-50, sw=(74, 0, 0), la=(-6, 0, 46), lf=-50, os=(74, 0, 0))); NOW.update(pick='X', rain=['O', '-O', 'X', 'DD', 'R', '-R'])
    fight(slash1=[(4, 'O')], slash2=[(4, '-O')], slash3=[(7, 'X')], slash4=[(5, 'KF')], slash5=[(4, 'XO'), (9, 'DD')], counter=[(3, 'SH'), (7, 'X')], lunge=[(6, 'TT')], smash=[(13, 'DD')], flurry=[(4, 'O'), (7, '-O'), (10, 'R'), (13, '-R'), (16, 'X'), (19, 'DD')], cross=[(7, 'X'), (13, 'DD')])
    common(pump((76, 0, 0), (76, 0, 0), 34, 60), stroll((78, 0, 0), (78, 0, 0), 12)); dash(F, F); hurl(F); commands(F, F); shield()
    # the pulse: he folds round it, and it opens him
    fold = D(CROUCH, body=(50, 0, 0), head=(10, 0, 0), ra=(-60, 50, 20), rf=-110, la=(-60, -50, -20), lf=-110, sw=F, os=F); wide = D(WIDE, body=(-26, 0, 0), head=(-22, 0, 0), ra=(-20, 0, -86), rf=-14, la=(-20, 0, 86), lf=-14, sw=F, os=F)
    go('burst', 24, [(4, fold), (6, wide), (10, fold), (12, D(wide, body=(-30, 0, 0))), (16, D(fold, body=(56, 0, 0))), (18, D(wide, body=(-34, 0, 0), lift=1.5)), (21, wide)], flap=1.8, shake=.6)
    ult(fold, 13, [(23, 'X'), (28, 'DD')], wind=20, shake=.5)


def f79():
    """the Monarch: he need not hurry, and he need not bend"""
    start(Style(.8, 1, .55, flap=1.7, free=D(la=(16, 0, 30), lf=-26, os=REV), hold=.55), stance(UP, body=(-4, -8, 0), head=(2, 8, 0), ra=(6, 0, -24), rf=-22, sw=REV, la=(6, 0, 24), lf=-22, os=REV)); NOW.update(pick='b', rain=['h', '-h', 'o', 'b', '-b', 'x'])
    fight(slash1=[(4, 'b')], slash2=[(4, '-b')], slash3=[(7, 'x')], slash4=[(5, 'u')], slash5=[(4, 'o'), (9, 's')], counter=[(3, '-u'), (7, 'o')], lunge=[(6, 'o')], smash=[(13, 'd')], flurry=[(4, 'h'), (7, '-h'), (10, 'b'), (13, '-b'), (16, 'x'), (19, 'o')], cross=[(7, 'x'), (13, 'o')])
    glide = lambda w, f: D(body=(30, 0, 0), ra=(44 + 4 * w, 0, -40), rf=-12, la=(44 - 4 * w, 0, 40), lf=-12, sw=REV, os=REV)
    common(glide, stroll(REV, REV, 0, 9)); dash(REV, REV); commands(REV, REV, True); shield()
    turnw = D(UP, body=(4, -40, 0), head=(-2, 36, 0), la=(-96, -10, 0), lf=-6, ra=(20, 0, -40), rf=-20, sw=REV, os=REV)
    go('wave', 18, [(4.5, D(UP, body=(0, 30, 0), head=(0, -26, 0), la=(-120, -30, -30), lf=-100, ra=(10, 0, -30), rf=-20, sw=REV, os=REV)), (7.5, D(UP, body=(-2, 34, 0), head=(0, -30, 0), la=(-124, -30, -34), lf=-104, ra=(10, 0, -30), rf=-20, sw=REV, os=REV)), (9, turnw), (11, D(turnw, body=(6, -56, 0), la=(-84, 40, 60))), (14, D(turnw, body=(4, -54, 0), la=(-80, 40, 60)))], flap=1.9)
    up = D(UP, body=(-16, 0, 0), head=(-14, 0, 0), ra=(-60, -20, -70), rf=-16, la=(-60, 20, 70), lf=-16, sw=REV, os=REV)
    go('burst', 24, [(4, D(UP, body=(12, 0, 0), ra=(-40, 40, 10), rf=-100, la=(-40, -40, -10), lf=-100, sw=REV, os=REV)), (6, up), (9, turn(D(coil(20, REV, REV), **UP), -60)), (12, turn(D(RINGR(10, UP), lift=4), -330)), (15, turn(D(up, lift=5), -360)), (18, turn(D(KNEE, body=(40, 0, 0), head=(-26, 0, 0), ra=(-40, 0, -60), rf=-10, la=(-40, 0, 60), lf=-10, sw=REV, os=REV), -360))], flap=2., wrap=15)
    ult(D(up, la=(-150, 0, 30), lf=-20), 13, [(23, 'o'), (28, 's')], wind=24)


def f81():
    """not a man any more: every step is an earthquake"""
    start(Style(1.35, 1.2, .9, flap=1.6, free=D(la=(-20, 0, 60), lf=-40, os=REV), hold=.6), stance(WIDE, body=(24, -8, 0), head=(-14, 8, 0), ra=(-10, 0, -50), rf=-40, sw=REV, la=(-10, 0, 50), lf=-40, os=REV)); NOW.update(pick='P', rain=['P', '-P', 'O', '-O', 'DD', 'SH'])
    K = lambda k: k
    KIND['p'] = tuple({**x, 'sw': REV} for x in KIND['P']); KIND['g'] = tuple({**x, 'sw': REV, 'os': REV} for x in KIND['DD']); NOW.update(pick='p', rain=['p', '-p', 'h', '-h', 'g', 'x'])
    fight(slash1=[(4, 'h')], slash2=[(4, '-h')], slash3=[(7, 'g')], slash4=[(5, 'KA')], slash5=[(4, 'o'), (9, 'g')], counter=[(3, 'SH'), (7, 'p')], lunge=[(6, 'SH')], smash=[(13, 'g')], flurry=[(4, 'p'), (7, '-p'), (10, 'h'), (13, '-h'), (16, 'x'), (19, 'g')], cross=[(7, 'x'), (13, 'g')])
    common(pump(REV, REV, 38, 58), stroll(REV, REV, 18, 22)); dash(REV, REV); commands(REV, REV); shield()
    sweep = D(LUNGE, body=(34, -40, 0), head=(-20, 34, 0), la=(-70, 30, 50), lf=-10, ra=(30, 0, -50), rf=-40, sw=REV, os=REV)
    go('wave', 18, [(5, D(WIDE, body=(10, 56, 0), head=(-4, -50, 0), la=(-90, -50, -40), lf=-40, ra=(10, 0, -60), rf=-40, sw=REV, os=REV)), (7.5, D(WIDE, body=(12, 60, 0), head=(-4, -54, 0), la=(-90, -54, -44), lf=-44, ra=(10, 0, -60), rf=-40, sw=REV, os=REV)), (9, D(sweep, body=(30, -10, 0), la=(-84, 0, 0))), (12, sweep)], flap=1.8)
    stomp = D(rl=(-10, 0, -20), rs=40, ll=(-40, 0, 20), ls=50, body=(40, 0, 0), head=(-24, 0, 0), ra=(-20, 0, -80), rf=-30, la=(-20, 0, 80), lf=-30, sw=REV, os=REV); knee = D(rl=(-110, 0, -12), rs=100, ll=(-6, 0, 12), ls=20, body=(-14, 0, 0), head=(4, 0, 0), ra=(-60, 0, -70), rf=-40, la=(-60, 0, 70), lf=-40, sw=REV, os=REV)
    go('burst', 24, [(3.5, knee), (6, stomp), (9, flip(knee)), (12, flip(stomp)), (15.5, D(rl=(-60, 0, -16), rs=90, ll=(-60, 0, 16), ls=90, body=(-24, 0, 0), ra=(-180, 0, -20), rf=-40, la=(-180, 0, 20), lf=-40, sw=REV, os=REV, lift=7)), (18, D(KNEE, body=(60, 0, 0), head=(-36, 0, 0), ra=(-50, 0, -4), rf=-10, la=(-50, 0, 4), lf=-10, sw=REV, os=REV))], flap=1.8)
    ult(D(WIDE, body=(-26, 0, 0), head=(-26, 0, 0), ra=(-60, 0, -90), rf=-30, la=(-60, 0, 90), lf=-30, sw=REV, os=REV), 13, [(23, 'p'), (28, 'g')], wind=22, shake=.4)


def f82():
    """everything he has been, without a seam"""
    start(Style(1.05, 1, 1., flap=1.8, free=D(la=(-26, 0, 54), lf=-30, os=F), hold=.35), stance(READY, body=(10, 34, 0), head=(-4, -32, 0), ra=(-66, 20, -8), rf=-40, sw=(76, -10, 0), la=(24, 0, 40), lf=-30, os=(70, 0, 0))); NOW.update(pick='XO', rain=['R', '-L', 'X', 'KS', 'XO', '-T'])
    fight(slash1=[(4, 'L')], slash2=[(4, '-L')], slash3=[(7, 'KR')], slash4=[(5, 'XO')], slash5=[(4, 'SS'), (9, 'SO')], counter=[(3, 'KB'), (7, 'SS')], lunge=[(6, 'TT')], smash=[(13, 'SO')], flurry=[(4, 'R'), (7, '-L'), (10, 'KS'), (13, 'SS'), (16, 'X'), (19, 'XO')], cross=[(7, 'SS'), (13, 'X')])
    common(naruto(F, F, 44, 56), stroll((78, 0, 0), (78, 0, 0))); whirl(RINGF, F, F, up=5); hurl(F, True); dash(F, F); commands(F, F, True); shield()
    rift = D(LUNGE, body=(10, 0, 0), head=(-4, 0, 0), ra=(-90, -30, -50), rf=-20, la=(-90, 30, 50), lf=-20, sw=(60, 0, 0), os=(60, 0, 0)); ult(rift, 13, [(23, 'XO'), (28, 'SS')], wind=16)


def shift(n):
    """the window opens at 22: until then he is folded up in the dark"""
    g = NOW['idle']; sw, os = g['sw'], g['os']; cr = D(KNEE, body=(52, 0, 0), head=(-4, 0, 0), ra=(-40, 30, 10), rf=-60, la=(-50, -20, 0), lf=-30, sw=sw, os=os); op = D(WIDE, body=(-22, 0, 0), head=(-20, 0, 0), ra=(-10, 0, -80), rf=-20, la=(-10, 0, 80), lf=-20, sw=sw, os=os)
    go('shift', 36, [(6, cr), (18, D(cr, body=(58, 0, 0))), (22, D(op, lift=1.5)), (28, D(op, body=(-18, 0, 0)))], flap=1.8, wind=14, shake=.25)


# ================================================================== the army
def rise(sw, os, how):
    """out of its own shadow: first the hand, then the shoulders, then the eyes"""
    sink = lambda y: dict(hipP=(0, 0, 0), lift=y)
    a = D(sw=sw, os=os); g = NOW['idle']
    keys = dict(knight=[(0, D(KNEE, body=(60, 0, 0), head=(10, 0, 0), ra=(-40, 0, -20), rf=-50, la=(-20, 0, 20), lf=-30, lift=-30, **a)), (5, D(KNEE, body=(52, 0, 0), head=(14, 0, 0), ra=(-60, 0, -10), rf=-40, la=(-30, 0, 20), lf=-30, lift=-6, **a)), (7.5, D(KNEE, body=(44, 0, 0), head=(4, 0, 0), ra=(-56, 0, -10), rf=-40, la=(-30, 0, 20), lf=-30, lift=0, **a))],
                claw=[(0, D(CROUCH, body=(70, 0, 0), ra=(-160, 0, -20), rf=-10, la=(-160, 0, 20), lf=-10, lift=-34, **a)), (3, D(CROUCH, body=(60, 0, 0), ra=(-170, 0, -30), rf=-20, la=(-110, 0, 30), lf=-20, lift=-14, **a)), (6, D(LUNGE, body=(-30, 0, 0), head=(-26, 0, 0), ra=(-150, 0, -60), rf=-30, la=(-150, 0, 60), lf=-30, lift=5, **a)), (9, D(LOW, body=(46, 0, 0), head=(-34, 0, 0), ra=(-20, 0, -60), rf=-50, la=(-20, 0, 60), lf=-50, lift=0, **a))],
                lord=[(0, D(UP, body=(6, 0, 0), ra=(0, 0, -20), la=(0, 0, 20), lift=-36, **a)), (8, D(UP, body=(-6, 0, 0), head=(-8, 0, 0), ra=(-10, 0, -40), la=(-10, 0, 40), lift=0, **a))])[how]
    go('rise', 12, [(t, D(k)) for t, k in keys], flap=1.8, wind=16)
    go('fade', 10, [(0, D(g)), (4, D(KNEE, body=(40, 0, 0), head=(20, 0, 0), ra=(-20, 0, -20), rf=-30, la=(-20, 0, 20), lf=-30, lift=-6, **a)), (10, D(KNEE, body=(60, 0, 0), head=(20, 0, 0), ra=(-20, 0, -20), rf=-30, la=(-20, 0, 20), lf=-30, lift=-36, **a))], flap=1.4, wind=12)


def army(n):
    """each of them fought him once, and still fights the way it did then"""
    DUAL[0] = n in (84, 87)
    T = {80: (10, 10, 14), 83: (11, 14, 22), 84: (9, 11, 22), 85: (15, 17, 26), 87: (16, 18, 26), 88: (15, 17, 32)}[n]; B = {80: (4, 4), 83: (4, 6), 84: (3, 5), 85: (7, 9), 87: (8, 10), 88: (7, 9)}[n]
    LEN.update(slash1=T[0], slash2=T[1], slash3=T[2]); L3 = T[2]
    if n in (80, 83):  # Igris: a knight. straight back, long steps, one hand behind him, and the cuts too fast for the armour
        start(Style(.95, 1, .95, flap=1.7, free=D(la=(30, -20, 20), lf=-60), hold=.45), stance(READY, body=(2, -30, 0), head=(0, 28, 0), ra=(-60, -6, -10), rf=-40, sw=(70, -10, 0), la=(34, -24, 14), lf=-70))
        fight(slash1=[(B[0], 'H')], slash2=[(B[1], 'T')]); run, walk, how = naruto((60, 0, 0), F, 24, 40), stroll((60, 0, 0), F, 0, 10), 'knight'
        if n == 80: fight(slash3=[(7, 'O')])
        else: blow('slash3', 22, NOW['style'], [(6, 'UL'), (11, 'R'), (16, 'SP')], start=NOW['idle'], end=NOW['idle'])
    elif n == 84:  # Beru: an insect. folded, twitching, then somewhere else
        c = (30, 0, 0); start(Style(1.25, 1.1, 1.3, flap=1.6, free=D(la=(-30, 0, 70), lf=-70, os=c), hold=.3), stance(CROUCH, body=(44, -10, 0), head=(-36, 10, 0), ra=(-30, 0, -60), rf=-80, sw=c, la=(-30, 0, 60), lf=-80, os=c))
        KIND['c'] = tuple({**x, 'sw': c} for x in KIND['R']); KIND['cc'] = tuple({**x, 'sw': c, 'os': c} for x in KIND['X']); KIND['cd'] = tuple({**x, 'sw': c, 'os': c} for x in KIND['DD'])
        fight(slash1=[(3, 'c')], slash2=[(5, 'cc')]); fly = lambda w, f: D(body=(66, 0, 0), ra=(70, 0, -40), rf=-30 + 8 * w, la=(70, 0, 40), lf=-30 - 8 * w, sw=c, os=c, rl=(30 + 8 * w, 0, -6), rs=40, ll=(46 - 8 * w, 0, 6), ls=30, lift=7 + w); run, walk, how = fly, stroll(c, c, 30, 20), 'claw'
        dive = D(rl=(30, 0, -8), rs=50, ll=(50, 0, 8), ls=30, body=(70, 0, 0), head=(-56, 0, 0), ra=(-150, 0, -30), rf=-30, la=(-150, 0, 30), lf=-30, sw=c, os=c, lift=9)
        go('slash3', 22, [(3, D(dive, body=(-20, 0, 0), head=(0, 0, 0), rl=(-60, 0, -8), rs=110, ll=(-50, 0, 8), ls=110, lift=12)), (5.5, dive), (8, D(LOW, body=(60, 20, 0), head=(-40, -16, 0), ra=(-40, 30, 10), rf=-10, la=(-40, -30, -10), lf=-10, sw=c, os=c, lift=1)), (10, D(LOW, body=(30, -40, 0), head=(-16, 36, 0), ra=(-90, -50, -60), rf=-30, la=(-60, 0, 40), lf=-70, sw=c, os=c, lift=0)), (12, D(LUNGE, body=(40, 40, 0), head=(-20, -34, 0), ra=(-60, 40, 10), rf=-10, la=(-80, 0, 60), lf=-60, sw=c, os=c)), (14, D(STEP, body=(10, 40, 0), head=(-4, -34, 0), ra=(-40, 40, 20), rf=-60, la=(-150, 30, 60), lf=-60, sw=c, os=c)), (16, D(STEP, body=(44, -40, 0), head=(-24, 34, 0), la=(-50, -40, -10), lf=-10, ra=(20, 0, -60), rf=-60, sw=c, os=c)), (18.5, D(LOW, body=(-20, 0, 0), head=(-40, 0, 0), ra=(-20, 0, -80), rf=-60, la=(-20, 0, 80), lf=-60, sw=c, os=c))], flap=1.9)
    elif n == 85:  # Bellion: the Grand Marshal. the blade is a whip, so the arm is slow and the point is not
        start(Style(1.05, 1.1, .8, flap=1.6, free=D(la=(16, 0, 34), lf=-50), hold=.55), stance(UP, body=(-2, -20, 0), head=(2, 18, 0), ra=(4, 0, -26), rf=-20, sw=(70, 0, 0), la=(8, -10, 20), lf=-40)); fight(slash1=[(7, 'H')], slash2=[(9, 'O')]); run, walk, how = naruto((60, 0, 0), F, 36, 40), stroll((74, 0, 0), F, -2, 8), 'lord'
        ring = D(WIDE, body=(8, -36, 0), head=(-4, 30, 0), ra=(-96, -34, -54), rf=-3, sw=(84, 0, 0), la=(-30, 20, 60), lf=-30)
        go('slash3', 26, [(5, D(WIDE, body=(6, 50, 0), head=(-2, -44, 0), ra=(-60, 60, 24), rf=-70, sw=(60, 0, 0), la=(20, 0, 40), lf=-50)), (10, turn(ring, -300)), (14, turn(D(ring, ra=(-150, -20, -40)), -560)), (17, turn(D(ring, body=(-20, 0, 0), ra=(-190, 0, 0), rf=-30, sw=(20, 0, 0)), -720)), (19, turn(D(LUNGE, body=(44, 6, 0), head=(-28, -6, 0), ra=(-66, 0, 4), rf=-4, sw=(84, 0, 0), la=(40, 0, 40), lf=-40), -720)), (22, turn(D(LUNGE, body=(42, 6, 0), head=(-28, -6, 0), ra=(-62, 0, 4), rf=-4, sw=(84, 0, 0), la=(40, 0, 40), lf=-40), -720))], wrap=17, flap=1.8)
    elif n == 87:  # Iron: a door with a grudge
        sh = D(la=(-60, 20, -10), lf=-60, os=(70, 0, 0)); start(Style(1.2, 1.15, 1., flap=.8, free=sh, hold=.6), stance(READY, body=(16, 26, 0), head=(-8, -24, 0), ra=(10, 0, -40), rf=-50, sw=(40, 0, 0), la=(-64, 20, -6), lf=-50, os=(70, -10, 0)))
        fight(slash1=[(8, 'O')], slash2=[(10, 'H')]); run, walk, how = pump((40, 0, 0), (70, 0, 0), 30, 30), stroll((40, 0, 0), (70, 0, 0), 10, 12), 'knight'
        roar = D(WIDE, body=(-22, 0, 0), head=(-30, 0, 0), ra=(-40, 0, -80), rf=-50, la=(-40, 0, 80), lf=-50, sw=(40, 0, 0), os=(70, 0, 0)); bang = D(WIDE, body=(24, 20, 0), head=(-12, -18, 0), ra=(-70, 34, 20), rf=-50, la=(-66, 0, -20), lf=-60, sw=(40, 0, 0), os=(70, 0, 0))
        go('slash3', 26, [(4, D(bang, ra=(-90, -20, -60))), (7, bang), (9.5, D(bang, ra=(-90, -20, -60))), (12, D(bang)), (16, roar), (22, D(roar, body=(-26, 0, 0)))], flap=1.1, shake=.5)
    else:  # Tusk: he does not fight. he burns
        start(Style(.9, 1, .5, flap=1.5, free=D(la=(-60, 0, 40), lf=-60), hold=.6), stance(UP, body=(14, -14, 0), head=(-10, 12, 0), ra=(-44, 0, -24), rf=-50, sw=(0, 0, 0), la=(-26, 0, 34), lf=-80)); staff = (4, 0, 0)
        run, walk, how = (lambda w, f: D(body=(22, 0, 0), ra=(-40 + 10 * w, 0, -24), rf=-50, la=(30 - 20 * w, 0, 30), lf=-40, sw=staff, os=F)), stroll(staff, F, 12, 8), 'lord'
        lift = D(UP, body=(-10, -20, 0), head=(-4, 16, 0), ra=(-150, 0, -30), rf=-40, sw=(10, 0, 0), la=(-110, 0, 50), lf=-50); cast = D(READY, body=(26, 20, 0), head=(-14, -16, 0), ra=(-90, 0, -4), rf=-10, sw=(40, 0, 0), la=(-90, 0, 10), lf=-14)
        go('slash1', 15, [(4.5, lift), (7, cast), (10, D(cast, body=(30, 22, 0)))], flap=1.4, wind=8); go('slash2', 17, [(5.5, D(lift, body=(-14, 30, 0), ra=(-130, 40, 10))), (9, D(cast, body=(20, -34, 0), head=(-8, 30, 0), ra=(-86, -40, -40))), (13, D(cast, body=(20, -40, 0), head=(-8, 36, 0), ra=(-80, -46, -46)))], flap=1.4, wind=8)
        go('slash3', 32, [(6, D(lift, body=(-20, 0, 0), ra=(-170, 0, -30), la=(-170, 0, 30), lift=2)), (10, D(lift, body=(-22, 0, 0), ra=(-174, 0, -30), la=(-174, 0, 30), lift=4)), (12, D(cast, lift=3)), (16, D(lift, body=(-14, 30, 0), lift=4)), (18, D(cast, body=(24, -26, 0), lift=3)), (22, D(lift, body=(-24, 0, 0), ra=(-180, 0, -20), la=(-180, 0, 20), lift=5)), (24, D(cast, body=(40, 0, 0), ra=(-70, 0, 0), la=(-70, 0, 0), lift=0)), (28, D(cast, body=(38, 0, 0), ra=(-70, 0, 0), la=(-70, 0, 0)))], air=False, flap=1.7, wind=14)
    g = NOW['idle']; rise(g['sw'], g['os'], how)
    for a, b in (('rev_idle', 50), ('idle', 60)): breathe(a, b, amp=3.4 if n == 84 else 1.8)
    for a, b in (('rev_run', 8), ('run', 10)):
        gait(a, b, True, (30, 0, 0), run)
    for a, b in (('rev_walk', 13), ('walk', 14)): gait(a, b, False, (6, 0, 0), walk)
    air = D(rl=(-60, 0, -8), rs=90, ll=(6, 0, 8), ls=50, body=(20, 0, 0), head=(-14, 0, 0), ra=(20, 0, -60), rf=-40, la=(20, 0, 60), lf=-40, sw=g['sw'], os=g['os'])
    for a in ('rev_jump', 'jump'): go(a, 18, [(4, air), (18, D(air, rl=(-30, 0, -8), rs=40, body=(12, 0, 0)))], air=True, flap=2.)
    go('land', 7, [(1.5, D(KNEE, body=(36, 0, 0), head=(-20, 0, 0), sw=g['sw'], os=g['os']))], flap=1.4); go('hurt', 8, [(2, D(STEP, body=(-14, 20, 6), head=(12, -16, 0), ra=(-20, 0, -50), rf=-50, la=(-20, 0, 50), lf=-50, sw=g['sw'], os=g['os']))], flap=1.2)


# ------------------------------------------------------------------ Tank: four legs, so none of the above
def tank(a):
    N = lambda f, n: {('%.3f' % (j / 40)): f(j / 2) for j in range(int(n * 2) + 1)}
    def make(name, length, keys, loop=False):
        ch = {}; ks = keys
        for t, k in ks:
            for c, x in k.items(): ch.setdefault(c, []).append((t, V(x)))
        b = {}
        for c, tr in ch.items():
            bone, kind = (c[:-1], 'position') if c.endswith('@') else (c, 'rotation')
            if tr[0][0] > 0: tr.insert(0, (0, (0, 0, 0)))
            f = lambda t, tr=tr: [round(J.E.pchip([p for p, _ in tr], [q[i] for _, q in tr], t), 2) for i in range(3)]
            b.setdefault(bone, {})[kind] = N(f, length)
        fur = lambda ph, amp: N(lambda t: [round(amp * math.sin(t * (2 * math.pi / length) * (2 if loop else 3) + ph), 2), 0, 0], length)
        b['mane'] = {'rotation': fur(0, 4)}; b['scarf'] = {'rotation': fur(1, 5)}; b['cloak'] = {'rotation': fur(2, 4)}; b['tail'] = {'rotation': fur(3, 10)}; b['crown'] = {'rotation': fur(1.5, 3)}
        old = a.get('animation.sung.' + name, {}); assert abs(old['animation_length'] * 20 - length) < .01, name
        a['animation.sung.' + name] = {'loop': loop, 'animation_length': length / 20, 'bones': b}
    leg = lambda f, r, l, br, bl: D(rightArm=(f[0], 0, 0), rightForearm=(f[1], 0, 0), leftArm=(r[0], 0, 0), leftForearm=(r[1], 0, 0), rightLeg=(l[0], 0, 0), rightShin=(l[1], 0, 0), leftLeg=(br[0], 0, 0), leftShin=(br[1], 0, 0), **bl)
    stand = leg((0, -4), (0, -4), (0, 4), (0, 4), {'hips@': 0, 'hips': 0, 'body': 0, 'head': 0, 'jaw': 0})
    for n, l in (('rev_idle', 50), ('idle', 60)): make(n, l, [(0, stand), (l * .25, D(stand, head=(6, 8, 0), body=(1, 0, 1), **{'hips@': (0, -.3, 0)})), (l * .5, D(stand, head=(0, 0, 0), jaw=12)), (l * .75, D(stand, head=(5, -10, 0), body=(1, 0, -1), **{'hips@': (0, -.3, 0)})), (l, stand)], True)
    for n, l in (('rev_run', 8), ('run', 10)):  # a gallop: the back folds, the back opens
        A = leg((-62, -10), (-50, -10), (54, 10), (44, 14), {'hips': -8, 'hips@': (0, 2.6, 0), 'body': 10, 'head': (-6, 0, 0), 'jaw': 16}); C = leg((44, -70), (54, -60), (-60, 60), (-50, 70), {'hips': 10, 'hips@': (0, -1, 0), 'body': -12, 'head': (12, 0, 0), 'jaw': 6})
        make(n, l, [(0, A), (l * .28, leg((-10, -16), (0, -16), (20, 50), (10, 50), {'hips': 4, 'hips@': (0, .2, 0), 'body': -2, 'head': 4, 'jaw': 8})), (l * .5, C), (l * .78, leg((0, -80), (-14, -70), (-10, 10), (0, 10), {'hips': -4, 'hips@': (0, .8, 0), 'body': 2, 'head': 0, 'jaw': 10})), (l, A)], True)
    for n, l in (('rev_walk', 13), ('walk', 14)): make(n, l, [(0, leg((-24, -4), (22, -10), (20, 6), (-20, 20), {'hips': (0, 0, 2), 'hips@': 0, 'body': (0, 4, 0), 'head': (4, -4, 0)})), (l / 4, leg((0, -4), (0, -44), (0, 40), (0, 4), {'hips': (0, 0, 0), 'hips@': (0, .5, 0), 'body': 0, 'head': 0})), (l / 2, leg((22, -10), (-24, -4), (-20, 20), (20, 6), {'hips': (0, 0, -2), 'hips@': 0, 'body': (0, -4, 0), 'head': (4, 4, 0)})), (l * .75, leg((0, -44), (0, -4), (0, 4), (0, 40), {'hips': 0, 'hips@': (0, .5, 0), 'body': 0, 'head': 0})), (l, leg((-24, -4), (22, -10), (20, 6), (-20, 20), {'hips': (0, 0, 2), 'hips@': 0, 'body': (0, 4, 0), 'head': (4, -4, 0)}))], True)
    # up on his hind legs, taller than a door; the paws come down
    REAR = leg((-80, -50), (-96, -40), (46, 30), (46, 30), {'hips': (-46, 0, 0), 'hips@': (0, 2, 3), 'body': (-8, 0, 0), 'head': (34, 0, 0), 'jaw': 34})
    SLAM = leg((-46, -6), (-46, -6), (16, 10), (16, 10), {'hips': (12, 0, 0), 'hips@': (0, -1.6, -5), 'body': (6, 0, 0), 'head': (-10, 0, 0), 'jaw': 10})
    make('slash1', 13, [(0, stand), (3, leg((-90, -60), (10, -10), (10, 10), (14, 10), {'hips': (-16, 14, 6), 'hips@': (0, .6, 2), 'body': (0, 10, 0), 'head': (14, -16, 0), 'jaw': 24})), (6, leg((-34, -4), (18, -10), (24, 10), (20, 10), {'hips': (8, -16, -6), 'hips@': (0, -.8, -5), 'body': (4, -14, 0), 'head': (-4, 16, 0), 'jaw': 34})), (9, leg((-20, -4), (18, -10), (20, 10), (16, 10), {'hips': (8, -18, -4), 'hips@': (0, -.8, -4), 'body': (4, -14, 0), 'head': (-4, 14, 0), 'jaw': 10})), (13, stand)])
    make('slash2', 16, [(0, stand), (5, REAR), (6.4, REAR), (8, SLAM), (11, SLAM), (16, stand)])
    ROAR = leg((-14, -4), (-14, -4), (14, 10), (14, 10), {'hips': (-6, 0, 0), 'hips@': (0, 0, 1), 'body': (-6, 0, 0), 'head': (-30, 0, 0), 'jaw': 52})
    make('slash3', 25, [(0, stand), (4, D(ROAR, head=(20, 0, 0), jaw=0)), (6, ROAR), (8, D(ROAR, head=(-28, 8, 0))), (10, D(ROAR, head=(-30, -8, 0))), (12, REAR), (14.5, D(REAR, **{'hips@': (0, 4, 1)})), (16, SLAM), (20, D(SLAM, jaw=40)), (25, stand)])
    make('rise', 12, [(0, D(REAR, **{'hips@': (0, -40, 0)})), (4, D(REAR, **{'hips@': (0, -14, 0)})), (7, D(REAR)), (9.5, D(SLAM, jaw=50)), (12, stand)])
    make('fade', 10, [(0, stand), (4, D(SLAM, head=(24, 0, 0), **{'hips@': (0, -6, 0)})), (10, D(SLAM, head=(30, 0, 0), **{'hips@': (0, -36, 0)}))])
    make('hurt', 8, [(0, stand), (2, D(ROAR, hips=(-8, 14, 4), head=(-10, -20, 0), jaw=40)), (8, stand)]); make('land', 7, [(0, D(SLAM)), (2, D(SLAM, **{'hips@': (0, -2.4, 0)})), (7, stand)])
    for n in ('rev_jump', 'jump'): make(n, 18, [(0, stand), (4, leg((-60, -10), (-50, -10), (50, 10), (40, 10), {'hips': -14, 'hips@': (0, 1, 0), 'body': 0, 'head': 6, 'jaw': 20})), (18, leg((-30, -30), (-36, -30), (10, 40), (0, 40), {'hips': 10, 'hips@': (0, 1, 0), 'body': 0, 'head': -4, 'jaw': 10}))])


# ------------------------------------------------------------------ turned over and written
def mirror(c):
    swap = dict(rightLeg='leftLeg', leftLeg='rightLeg', rightShin='leftShin', leftShin='rightShin', rightFoot='leftFoot', leftFoot='rightFoot'); o = {}
    for b, ch in c['bones'].items():
        o[swap.get(b, b)] = {k: ({t: ([-v[0], v[1], v[2]] if k == 'position' else [v[0], -v[1], -v[2]]) for t, v in s.items()}) for k, s in ch.items()}
    return {**c, 'bones': o}


def write(n):
    path = DIR % n; d = json.load(open(path)); a = d['animations']
    if n == 86: tank(a); json.dump(d, open(path, 'w'), separators=(',', ':')); print(n, 'tank'); return
    bones = {b['name']: b for b in json.load(open(GEO % n))['minecraft:geometry'][0]['bones']}
    for k, c in J.ANIMS.items():
        c = mirror(c); c['bones'] = {b: x for b, x in c['bones'].items() if b in bones}; old = a.get('animation.sung.' + k)
        if n in (84, 85):  # wings and the second pair of arms live their own life
            old_b = (old or a['animation.sung.idle'])['bones']; L = c['animation_length']; act = k.startswith(('slash', 'rise')) or 'run' in k or 'jump' in k
            if n == 84 and 'cloak' in c['bones'] or 'scarf' in c['bones'] and n == 84:
                q = {('%.3f' % (j / 40)): [round((10 if act else 3) * math.sin(j * (1.9 if act else 2 * math.pi / (L * 40) * 4)), 2), round((22 if act else 7) * math.sin(j * (2.6 if act else 2 * math.pi / (L * 40) * 6)), 2), 0] for j in range(int(L * 40) + 1)}
                r = {t: [v[0], -v[1], 0] for t, v in q.items()}
                c['bones']['cloak'] = {'rotation': q}; c['bones']['scarf'] = {'rotation': r}
            if n == 85:
                rx = c['bones']['rightArm']['rotation']; lx = c['bones']['leftArm']['rotation']
                late = lambda s, sg: {t: [round(v[0] * .7 - 6, 2), round(v[1] * .6 + 6 * sg, 2), round(v[2] * .8 + 14 * sg, 2)] for t, v in s.items()}
                c['bones']['upperR'] = {'rotation': late(rx, 1)}; c['bones']['upperL'] = {'rotation': late(lx, -1)}
                for s in 'RL': c['bones']['lower' + s] = {'rotation': {'0.0': [-46, 0, 0]}}
                # the blade comes apart in the swing and closes again
                T = L * 20; hit = {'slash1': (7,), 'slash2': (9,), 'slash3': (10, 19)}.get(k)
                bend = lambda t, w: sum(math.exp(-((t - h - 1.5) / 2.6) ** 2) * 34 * math.sin((t - h) * 1.1 + w) for h in hit) if hit else 4 * math.sin(t * 2 * math.pi / T + w)
                far = lambda t: sum(5.2 * math.exp(-((t - h) / 2.8) ** 2) for h in hit) if hit else 0
                for i, b in enumerate(('chain', 'bladeMid', 'bladeEnd')): c['bones'][b] = {'rotation': {('%.3f' % (j / 40)): [round(bend(j / 2, -i * .8), 2), round(bend(j / 2, 1 - i * .8) * .8, 2), 0] for j in range(int(T * 2) + 1)}, 'position': {('%.3f' % (j / 40)): [0, 0, round(-far(j / 2), 2)] for j in range(int(T * 2) + 1)}}
        if old:
            assert abs(old['animation_length'] - c['animation_length']) < 1e-4, (n, k, old['animation_length'], c['animation_length'])
            c['bones'] = {**{b: x for b, x in old['bones'].items() if b not in c['bones'] and b not in ('root', 'offSword')}, **c['bones']}
        a['animation.sung.' + k] = c
    json.dump(d, open(path, 'w'), separators=(',', ':')); print(n, len(J.ANIMS), os.path.getsize(path) // 1024, 'KB')


if __name__ == '__main__':
    ALL = {70: f70, 71: lambda: assassin(71), 72: lambda: assassin(72), 73: lambda: assassin(73), 74: f74, 75: f75, 76: f76, 77: f77, 78: f78, 79: f79, 81: f81, 82: f82}
    J.HEAVY[0] = True; base = dict(LEN)
    for n in [int(x) for x in sys.argv[1:]] or [*ALL, 80, *range(83, 89)]:
        J.ANIMS.clear(); LEN.clear(); LEN.update(base); DUAL[0] = n in (74, 75, 77, 78, 79, 81, 82)
        FORWARD[0] = n in ALL
        if n in ALL: ALL[n](); shift(n); scenes(NOW['idle']['sw'], NOW['idle']['os'])
        elif n != 86: army(n)
        write(n)
