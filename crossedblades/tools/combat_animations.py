"""Every blow of every form in ordinary play. A blow is a kind (what the body does) worn in a style (how this fighter does it);
the contact tick is the server's and must not move. Merges into the per-form files and leaves the bones it does not own alone.
Same angles as the cinema: arm x negative = forward and up, body x positive = lean, body y positive = right shoulder forward."""
import json, os, sys, math
import right_hand
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import anim_engine as E
DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/denji/animations/')
D = dict
V = E.v


def lerp(a, b, k): return tuple(x + (y - x) * k for x, y in zip(V(a), V(b)))
def flip(p):
    """the same pose in a mirror"""
    o = {}
    swap = dict(ra='la', la='ra', rf='lf', lf='rf', rl='ll', ll='rl', rs='ls', ls='rs', sw='os', os='sw', rfoot='lfoot', lfoot='rfoot')
    for c, x in p.items():
        x = V(x); o[swap.get(c, c)] = (-x[0], x[1], x[2]) if c == 'hipP' else (x[0], -x[1], -x[2])
    return o


# ------------------------------------------------------------------ kinds: wind-up, contact, follow-through
SW = (82, 0, 0)
KIND = {
    # sword arm
    'R': (D(body=(-10, -46, 6), head=(0, 42, 0), ra=(-168, 0, -44), rf=-84, sw=(20, 0, 0)), D(body=(24, 18, 0), head=(-10, -14, 0), ra=(-80, 8, 2), rf=-5, sw=SW), D(body=(34, 50, -6), head=(-14, -44, 0), ra=(-34, 48, 22), rf=-12, sw=(80, -20, 0))),
    'L': (D(body=(10, 52, 0), head=(-4, -46, 0), ra=(-76, 58, 26), rf=-78, sw=(70, -50, 0)), D(body=(12, 4, 0), head=(-4, -2, 0), ra=(-90, 4, 0), rf=-4, sw=SW), D(body=(14, -48, 0), head=(-4, 44, 0), ra=(-74, -48, -48), rf=-8, sw=(84, 20, 0))),
    'H': (D(body=(12, -58, 0), head=(-4, 52, 0), ra=(-70, -50, -64), rf=-60, sw=(74, 30, 0)), D(body=(16, 8, 0), head=(-6, -6, 0), ra=(-88, 0, 0), rf=-3, sw=SW), D(body=(18, 56, 0), head=(-8, -50, 0), ra=(-70, 56, 24), rf=-16, sw=(82, -30, 0))),
    'U': (D(body=(40, -44, -6), head=(-24, 42, 0), ra=(48, 6, -28), rf=-24, sw=(56, 0, 0)), D(body=(6, 14, 0), head=(-4, -12, 0), ra=(-78, 4, 0), rf=-4, sw=SW), D(body=(-24, 42, 8), head=(6, -38, 0), ra=(-172, 6, -6), rf=-10, sw=(64, 0, 0))),
    'UL': (D(body=(38, 50, 6), head=(-20, -44, 0), ra=(-18, 58, 30), rf=-60, sw=(72, -30, 0)), D(body=(6, 0, 0), head=(-2, 0, 0), ra=(-88, 0, -4), rf=-4, sw=SW), D(body=(-20, -44, -8), head=(4, 40, 0), ra=(-158, -10, -56), rf=-10, sw=(70, 0, 0))),
    'O': (D(body=(-30, -8, 0), head=(10, 8, 0), ra=(-188, -8, 8), rf=-58, sw=(-4, 0, 0)), D(body=(36, 4, 0), head=(-22, -4, 0), ra=(-74, -6, 6), rf=-4, sw=SW), D(body=(52, 6, 0), head=(-34, -6, 0), ra=(-34, -6, 6), rf=-6, sw=(84, 0, 0))),
    'T': (D(body=(8, -58, 0), head=(-2, 56, 0), ra=(34, -14, -28), rf=-116, sw=(82, 0, 0)), D(body=(20, 48, 0), head=(-6, -46, 0), ra=(-92, 0, 0), rf=0, sw=(84, 0, 0)), D(body=(22, 54, 0), head=(-6, -52, 0), ra=(-93, 2, 0), rf=0, sw=(84, 0, 0))),
    'FL': (D(body=(0, 6, 0), head=(2, -6, 0), ra=(-20, 30, 6), rf=-74, sw=(60, -30, 0)), D(body=(0, -2, 0), head=(2, 2, 0), ra=(-76, 0, -8), rf=-8, sw=SW), D(body=(-2, -10, 0), head=(4, 8, 0), ra=(-60, -30, -52), rf=-10, sw=(84, 14, 0))),
    'SP': (D(root=(0, 0, 0), body=(16, 50, 0), head=(-6, -30, 0), ra=(-60, 60, 20), rf=-60, sw=(74, -40, 0)), D(root=(0, -300, 0), body=(14, -20, 6), head=(-4, 20, 0), ra=(-86, -20, -40), rf=-2, sw=SW), D(root=(0, -360, 0), body=(18, -40, 0), head=(-6, 36, 0), ra=(-76, -40, -50), rf=-6, sw=(84, 10, 0))),
    'SO': (D(root=(0, 0, 0), body=(20, 0, 0), head=(-10, 0, 0), ra=(-160, 0, -10), rf=-60, sw=(10, 0, 0), hipP=(0, 4, 0), rl=(-70, 0, -4), rs=100, ll=(-80, 0, 4), ls=110), D(root=(330, 0, 0), body=(40, 0, 0), head=(-24, 0, 0), ra=(-84, 0, 0), rf=-2, sw=SW), D(root=(360, 0, 0), body=(54, 0, 0), head=(-34, 0, 0), ra=(-36, 0, 4), rf=-4, sw=SW)),
    'B': (D(body=(4, -14, 0), head=(0, 12, 0), ra=(-94, -20, -8), rf=-60, la=(-96, 24, -8), lf=-64, sw=(8, -66, 58)), D(body=(26, 12, 0), head=(-14, -10, 0), ra=(-90, -10, 0), rf=-22, la=(-90, 14, -8), lf=-24, sw=(8, -66, 58)), D(body=(28, 14, 0), head=(-16, -10, 0), ra=(-92, -8, 0), rf=-14, la=(-92, 12, -8), lf=-16, sw=(8, -66, 58))),
    # the blade driven straight down
    'G': (D(body=(-22, 0, 0), head=(0, 0, 0), ra=(-184, -12, 10), rf=-50, la=(-184, 12, -10), lf=-50, sw=(150, 0, 0)), D(hipP=(0, -7, 0), body=(58, 0, 0), head=(-40, 0, 0), ra=(-62, -12, 10), rf=-14, la=(-62, 12, -10), lf=-14, sw=(140, 0, 0), rl=(10, 0, -14), rs=84, ll=(-84, 0, 14), ls=96), D(hipP=(0, -7.4, 0), body=(62, 0, 0), ra=(-58, -12, 10), la=(-58, 12, -10))),
    # empty hands
    'P': (D(body=(8, -40, 0), head=(-2, 38, 0), ra=(44, 0, -26), rf=-118, la=(-70, 0, 10), lf=-70, sw=(80, 0, 0)), D(body=(20, 44, 0), head=(-6, -42, 0), ra=(-94, 4, 0), rf=-1, la=(40, 0, 24), lf=-110), D(body=(22, 50, 0), head=(-6, -48, 0), ra=(-95, 8, 2), rf=-1)),
    'UP': (D(body=(44, -36, -8), head=(-28, 38, 0), ra=(56, 0, -20), rf=-74, la=(-40, 0, 12), lf=-90, hipP=(0, -6, 1)), D(body=(-14, 34, 8), head=(-18, -32, 0), ra=(-140, 0, -2), rf=-44, la=(34, 0, 26), lf=-90, hipP=(0, .4, -2)), D(body=(-26, 40, 10), head=(-26, -36, 0), ra=(-176, 0, -4), rf=-14, hipP=(0, 1.6, -2))),
    'CL': (D(body=(8, 40, 0), head=(-2, -36, 0), la=(-150, 10, 56), lf=-70, ra=(14, 0, -30), rf=-40), D(body=(22, -22, 0), head=(-8, 18, 0), la=(-82, -10, 0), lf=-6, ra=(30, 0, -46), rf=-40), D(body=(28, -54, 0), head=(-10, 48, 0), la=(-36, -56, -24), lf=-14, ra=(36, 0, -50))),
    'PM': (D(body=(2, 26, 0), head=(0, -24, 0), la=(6, 0, 20), lf=-110, ra=(10, 0, -16), rf=-20), D(body=(8, -30, 0), head=(-2, 28, 0), la=(-92, -4, 2), lf=-2, ra=(12, 0, -20), rf=-24), D(body=(8, -32, 0), head=(-2, 30, 0), la=(-94, -4, 2), lf=0)),
    'HB': (D(body=(-34, 0, 0), head=(-34, 0, 0), ra=(-70, -16, 14), rf=-30, la=(-70, 16, -14), lf=-30), D(body=(50, 0, 0), head=(36, 0, 0), ra=(-50, -10, 8), rf=-90, la=(-50, 10, -8), lf=-90, hipP=(0, -4, -4)), D(body=(56, 0, 0), head=(30, 0, 0))),
    'SH': (D(body=(20, -30, 0), head=(-10, 30, 0), ra=(20, 0, -20), rf=-60, la=(-20, 0, 30), lf=-100), D(body=(34, -72, 0), head=(-14, 66, 0), ra=(40, 0, -30), rf=-60, la=(-50, 0, 40), lf=-120, hipP=(0, -4, -3)), D(body=(38, -76, 0), head=(-14, 70, 0), hipP=(0, -4.4, -4))),
    # legs
    'KF': (D(body=(12, 0, 0), rl=(-104, 0, 0), rs=118, ll=(4, 0, 5), ls=22, ra=(-30, 0, -26), rf=-90, la=(-40, 0, 26), lf=-90, hipP=(0, -1, 0)), D(body=(-22, 14, 0), head=(14, -12, 0), hipR=(0, 14, 0), rl=(-94, 0, 0), rs=2, rfoot=(-30, 0, 0), ll=(12, 0, 5), ls=14, ra=(30, 0, -44), rf=-60, la=(-50, 0, 34), lf=-70, hipP=(0, .2, -2)), D(rl=(-92, 0, 0), rs=4)),
    'KS': (D(root=(0, 0, 0), body=(10, -30, 0), head=(0, 26, 0), rl=(-80, 0, -20), rs=120, ll=(4, 0, 6), ls=26, ra=(-20, 0, -40), rf=-90, la=(-40, 0, 30), lf=-90), D(root=(0, 76, 0), body=(4, -10, -40), head=(0, -50, 30), rl=(-6, 0, -92), rs=2, ll=(-4, 0, 12), ls=16, ra=(-10, 0, -40), rf=-60, la=(-30, 0, 60), lf=-60, hipP=(0, .4, 0)), D(root=(0, 80, 0), rl=(-4, 0, -94))),
    'KR': (D(root=(0, 0, 0), body=(14, -44, 0), head=(-2, 40, 0), rl=(20, 0, -40), rs=100, ll=(-10, 0, 6), ls=30, ra=(-30, 0, -30), rf=-90, la=(-50, 0, 30), lf=-90), D(root=(0, 130, 0), body=(-10, 10, -34), head=(0, -30, 24), rl=(-70, 0, -58), rs=4, ll=(6, 0, 8), ls=18, ra=(30, 0, -50), rf=-60, la=(-30, 0, 50), lf=-80, hipP=(0, .8, 0)), D(root=(0, 215, 0), rl=(-62, 0, -44), rs=24)),
    'KB': (D(root=(0, 0, 0), body=(18, 30, 0), head=(-6, 30, 0), ll=(-10, 0, 6), ls=30, rl=(-70, 0, -10), rs=110, ra=(-20, 0, -30), rf=-90, la=(-30, 0, 30), lf=-90), D(root=(0, 330, 0), body=(-6, -10, 34), head=(0, 10, -24), rl=(-84, 0, -34), rs=2, ll=(4, 0, 8), ls=16, ra=(10, 0, -70), la=(10, 0, 50), hipP=(0, 2, 0)), D(root=(0, 360, 0), rl=(-60, 0, -10), rs=30)),
    'KA': (D(body=(-8, 0, 0), head=(6, 0, 0), rl=(-158, 0, 0), rs=2, ll=(4, 0, 6), ls=14, ra=(-20, 0, -60), rf=-30, la=(-20, 0, 60), lf=-30, hipP=(0, 2, 0)), D(body=(34, 0, 0), head=(-14, 0, 0), rl=(-58, 0, 0), rs=0, ll=(14, 0, 6), ls=30, ra=(40, 0, -40), la=(40, 0, 40), hipP=(0, -2, -2)), D(body=(40, 0, 0), rl=(-34, 0, 0), rs=16, ls=50, hipP=(0, -4, -2))),
    'KU': (D(body=(30, 0, 0), head=(-14, 0, 0), rl=(40, 0, -4), rs=50, ll=(-40, 0, 6), ls=70, ra=(-30, 0, -30), rf=-90, la=(-30, 0, 30), lf=-90, hipP=(0, -5, 0)), D(root=(-14, 0, 0), body=(-20, 0, 0), head=(10, 0, 0), rl=(-140, 0, 0), rs=0, ll=(12, 0, 6), ls=10, ra=(30, 0, -60), la=(30, 0, 60), hipP=(0, 2, -1)), D(root=(-18, 0, 0), rl=(-152, 0, 0), hipP=(0, 3, 0))),
    'KN': (D(body=(24, 0, 0), rl=(30, 0, -6), rs=50, ll=(-30, 0, 6), ls=40, ra=(-86, -10, 0), rf=-20, la=(-86, 10, 0), lf=-20), D(body=(-10, 16, 0), head=(4, -14, 0), rl=(-122, 0, 0), rs=124, ll=(12, 0, 4), ls=8, ra=(-10, 0, -10), rf=-80, la=(-10, 0, 10), lf=-80, hipP=(0, 1.8, -3)), D(rl=(-118, 0, 0))),
    'KJ': (D(root=(-20, 0, 0), body=(24, 0, 0), rl=(-90, 0, 0), rs=110, ll=(-60, 0, 4), ls=100, ra=(-20, 0, -50), la=(-20, 0, 50), hipP=(0, 2, 0)), D(root=(-54, 0, 0), body=(-4, 0, 0), head=(30, 0, 0), rl=(-32, 0, 0), rs=0, ll=(-40, 0, 6), ls=96, ra=(30, 0, -60), la=(-60, 0, 40), hipP=(0, 2, -2)), D(root=(-50, 0, 0), rl=(-34, 0, 0))),
    # both arms at once: two swords, two saws
    'X': (D(body=(-12, 0, 0), head=(2, 0, 0), ra=(-120, -30, -62), rf=-60, la=(-120, 30, 62), lf=-60, sw=(60, 20, 0), os=(60, -20, 0)), D(body=(24, 0, 0), head=(-12, 0, 0), ra=(-86, 8, 6), rf=-6, la=(-86, -8, -6), lf=-6, sw=SW, os=SW), D(body=(34, 0, 0), head=(-18, 0, 0), ra=(-60, 50, 26), rf=-24, la=(-60, -50, -26), lf=-24, sw=(80, -20, 0), os=(80, 20, 0))),
    'XO': (D(body=(16, 0, 0), head=(-6, 0, 0), ra=(-70, 54, 24), rf=-76, la=(-70, -54, -24), lf=-76, sw=(70, -40, 0), os=(70, 40, 0)), D(body=(6, 0, 0), head=(-2, 0, 0), ra=(-88, 0, -10), rf=-6, la=(-88, 0, 10), lf=-6, sw=SW, os=SW), D(body=(-14, 0, 0), head=(4, 0, 0), ra=(-86, -40, -64), rf=-4, la=(-86, 40, 64), lf=-4, sw=SW, os=SW)),
    'DD': (D(body=(-34, 0, 0), head=(12, 0, 0), ra=(-186, 0, -12), rf=-50, la=(-186, 0, 12), lf=-50, sw=(0, 0, 0), os=(0, 0, 0)), D(body=(40, 0, 0), head=(-24, 0, 0), ra=(-76, 0, -6), rf=-3, la=(-76, 0, 6), lf=-3, sw=SW, os=SW), D(body=(56, 0, 0), head=(-36, 0, 0), ra=(-30, 0, -12), rf=-4, la=(-30, 0, 12), lf=-4, sw=SW, os=SW)),
    'TT': (D(body=(6, 0, 0), head=(0, 0, 0), ra=(40, 0, -30), rf=-116, la=(40, 0, 30), lf=-116, sw=SW, os=SW), D(body=(30, 0, 0), head=(-14, 0, 0), ra=(-92, 4, 0), rf=0, la=(-92, -4, 0), lf=0, sw=(84, 0, 0), os=(84, 0, 0)), D(body=(34, 0, 0), head=(-16, 0, 0), ra=(-93, 4, 0), la=(-93, -4, 0))),
    'SS': (D(root=(0, 0, 0), body=(10, 30, 0), head=(-4, -20, 0), ra=(-70, 40, 0), rf=-40, la=(-80, 30, 60), lf=-20, sw=(80, 0, 0), os=(80, 0, 0)), D(root=(0, -300, 0), body=(12, 0, 0), head=(-4, 10, 0), ra=(-88, -30, -58), rf=0, la=(-88, 30, 58), lf=0, sw=SW, os=SW), D(root=(0, -360, 0), body=(16, -10, 0), ra=(-80, -30, -60), la=(-80, 30, 60))),
    'RIP': (D(body=(36, 0, 0), head=(0, 0, 0), ra=(-82, 14, 6), rf=-24, la=(-82, -14, -6), lf=-24), D(body=(-10, 0, 0), head=(-20, 0, 0), ra=(-86, -10, -76), rf=-4, la=(-86, 10, 76), lf=-4), D(body=(-20, 0, 0), head=(-28, 0, 0), ra=(-80, -14, -88), la=(-80, 14, 88))),
}
OWN = ('rl', 'rs', 'll', 'ls', 'hipP')


class Style:
    """body: how much of him goes into it. depth: how low he stands. two: both hands on the hilt. air: feet off the ground."""
    def __init__(s, body=1.0, wind=1.0, depth=.6, two=False, air=False, flap=.8, shake=0, free=None, guard=None, hold=.5, lead=0):
        s.body, s.wind, s.depth, s.two, s.air, s.flap, s.shake, s.hold, s.lead = body, wind, depth, two, air, flap, shake, hold, lead
        s.free = free or D(la=(14, 0, 30), lf=-44)
        s.guard = guard or D()

    def legs(s, phase, left):
        d = s.depth
        if s.air:
            p = D(hipP=(0, .6 if phase == 'w' else -.6, -1 if phase != 'w' else .6), rl=(-34, 0, -4), rs=62, ll=(10, 0, 5), ls=26) if phase == 'w' else D(hipP=(0, -.4, -1.4), rl=(-22, 0, -5), rs=44, ll=(20, 0, 6), ls=34)
        elif phase == 'w': p = D(hipP=(0, -.6 - 2.6 * d, 1 + d), rl=(14 + 12 * d, 0, -8), rs=18 + 28 * d, ll=(-14 - 16 * d, 0, 8), ls=22 + 26 * d)
        else: p = D(hipP=(0, -.8 - 3.6 * d, -1.4 - 2.6 * d), rl=(14 + 26 * d, 0, -9), rs=10 + 8 * d, ll=(-26 - 34 * d, 0, 8), ls=26 + 30 * d)
        return p if left else flip(p)

    def pose(s, base, phase, left, contact):
        p = D(s.legs(phase, left)); q = dict(base)
        for c in ('body', 'head'):
            if c in q: q[c] = tuple(x * s.body for x in V(q[c]))
        if phase == 'w' and s.wind < 1:
            for c in ('ra', 'rf', 'la', 'lf', 'sw', 'os'):
                if c in q and c in contact: q[c] = lerp(contact[c], q[c], s.wind)
        if 'la' not in q and 'ra' in q:
            if s.two:
                a = V(q['ra']); q['la'] = (a[0], max(-40, min(60, a[1] + 26)), a[2] - 14); q['lf'] = (V(q['rf'])[0] - 14, 0, 0)
            else: q.update(s.free)
        p.update(q)
        return p

    def guardpose(s):
        p = D(hipR=(0, 0, 0), root=(0, 0, 0)); p.update(s.legs('w', True)); p.update(D(body=(6 * s.body, -10 * s.body, 0), head=(-2, 8 * s.body, 0), ra=(-14, 0, -18), rf=-46, sw=(70, -16, -8), os=(70, 16, 8))); p.update(s.free)
        p.update(s.guard); return p


def blow(name, length, style, hits, start=None, end=None, **kw):
    """hits: [(tick, kind)], '-' before a kind mirrors it, '/' before it adds nothing between two blows but speed"""
    g = style.guardpose(); keys = [(0, dict(g if start is None else {**g, **start}))]
    last = 0; wrap = None; acc = (0, 0, 0); shake = kw.pop('shake', style.shake)
    add = lambda q: q.__setitem__('root', tuple(x + y for x, y in zip(V(q.get('root', 0)), acc)))
    for i, (c, k) in enumerate(hits):
        m = k.startswith('-'); k = k.lstrip('-')
        w, h, f = KIND[k]
        h2 = {**w, **h}; f2 = {**h2, **f}
        if m: w, h2, f2 = flip(w), flip(h2), flip(f2)
        left = (i % 2 == 0) != m
        gap = c - last
        tw = last + max(.5, gap * (.5 if i == 0 else .55))
        P = style.pose(w, 'w', left, h2); C = style.pose(h2, 'c', left, h2); F = style.pose(f2, 'f', left, h2)
        for q in (P, C, F): q.setdefault('hipR', (0, 0, 0)); add(q)
        nxt = hits[i + 1][0] if i + 1 < len(hits) else length
        turn = tuple(360 * round(x / 360) if abs(x) > 180 else 0 for x in V(f2.get('root', 0)))
        keys.append((tw, P))
        if c - tw >= 3: keys.append((c - 1.5, {a: tuple(x * 1.06 for x in V(b)) if a in ('body', 'ra') else b for a, b in P.items()}))
        keys.append((c, C))
        tf = min(c + 2, c + (nxt - c) * .4)
        done = any(turn) and all(abs(x) < 1 or abs(abs(x) - 360) < 1 for x in V(f2['root']))
        if done: tf = round(tf * 2) / 2; wrap = tf
        keys.append((tf, F))
        last = tf
        acc = tuple(x + y for x, y in zip(acc, turn))
        if i + 1 == len(hits):
            hold = min(length - 1.5, tf + (length - tf) * style.hold)
            if any(turn) and not done:
                # a kick that swung past halfway finishes the circle
                hold = wrap = round(max(tf + 1.5, hold) * 2) / 2; keys.append((hold, dict(style.guardpose(), root=acc)))
            elif hold > tf + .5: keys.append((hold, {a: tuple(x * .94 for x in V(b)) if a == 'body' else b for a, b in F.items()}))
        elif any(turn) and not done: last = tf
    e = dict(g if end is None else {**g, **end}); e['root'] = acc
    keys.append((length, e))
    out = []
    for t, k in keys:
        if out and t <= out[-1][0]: t = out[-1][0] + .25
        out.append((t, k))
    clip(name, length, out, wrap=wrap, air=style.air, shake=shake, flap=kw.pop('flap', style.flap))


def clip(name, length, keys, **kw): E.clip(name, length, keys, **kw)


def free(name, length, style, keys, **kw):
    """a move of its own: the first key is the guard, the last returns to it"""
    g = style.guardpose(); K = [(0, dict(g))] + list(keys) + [(length, dict(g))]
    clip(name, length, K, air=kw.pop('air', style.air), shake=kw.pop('shake', style.shake), flap=kw.pop('flap', style.flap), **kw)


# ------------------------------------------------------------------ poses shared by the specials
ROAR0 = D(hipP=(0, -5, 1), body=(42, 0, 0), head=(-10, 0, 0), ra=(-40, 0, -20), rf=-110, la=(-40, 0, 20), lf=-110, rl=(-20, 0, -14), rs=56, ll=(-20, 0, 14), ls=56)
ROAR1 = D(hipP=(0, -3.4, 0), body=(-26, 0, 0), head=(-34, 0, 0), ra=(20, 0, -76), rf=-40, la=(20, 0, 76), lf=-40, rl=(-20, 0, -18), rs=36, ll=(-20, 0, 18), ls=36)
HAND = D(body=(8, -36, 0), head=(-2, 34, 0), la=(-92, -6, 2), lf=-2, ra=(26, 0, -34), rf=-40)          # the empty hand out in front
UPHAND = D(body=(-6, 14, 0), head=(-4, -12, 0), la=(-150, -8, 14), lf=-20, ra=(10, 0, -22), rf=-20)
HORN = D(hipP=(0, -4, -1), body=(38, 0, 0), head=(-34, 0, 0), ra=(44, 0, -50), rf=-50, la=(44, 0, 50), lf=-50, rl=(24, 0, -12), rs=34, ll=(-46, 0, 12), ls=56)


def common(st, m):
    """what a form does when it has nothing better to do"""
    c = D(slash1=[(4, 'R')], slash2=[(4, 'L')], slash3=[(7, 'O')], slash4=[(5, 'U')], slash5=[(9, 'SP')], counter=[(7, 'U')], smash=[(13, 'O')], lunge=[(6, 'T')],
          flurry=[(4, 'R'), (8, 'L'), (12, 'H'), (16, 'UL'), (20, 'O')], wave=[(8, 'R')], cross=[(8, 'H'), (11, 'UL')], signature=[(10, 'O')], ultimate=[(23, 'O')])
    c.update(m); return c


LEN = D(slash1=10, slash2=10, slash3=14, slash4=12, slash5=18, counter=16, dash=14, lunge=14, flurry=24, wave=18, cross=22, burst=24, cero=28, smash=22, ultimate=40, signature=24, grip=14,
        punch=10, hook=16, cyclone=24, dive=23, rip=30)


def form(prefix, st, moves, special=None, heavy=None):
    """moves: {clip: hits}; special: {clip: function}"""
    E.PREFIX[0] = prefix
    for n, h in moves.items():
        if n in (special or {}): continue
        blow(n, LEN[n], (heavy or {}).get(n, st), h); SAID[n] = ' '.join('%d%s' % x for x in h)
    for n, f in (special or {}).items(): f(n)


def dash(st, ra=None, lean=40, trail=True):
    def f(n):
        P = D(hipP=(0, -4, -2), body=(lean, -8, 0), head=(-lean * .75, 8, 0), ra=(50, 0, -34), rf=-18, la=(46, 0, 34), lf=-24, rl=(38, 0, -6), rs=50, ll=(-66, 0, 6), ls=60, sw=(70, -20, -10))
        P.update(ra or {})
        Q = D(P, rl=(-58, 0, -6), rs=60, ll=(40, 0, 6), ls=44, hipP=(0, -3, -2))
        free(n, 14, st, [(2, P), (6, Q), (9, D(P, hipP=(0, -4.6, -1), body=(lean * .6, -6, 0)))], flap=1.3)
    return f


def roar(st, c=12, up=False, **kw):
    def f(n):
        a, b = dict(ROAR0), dict(ROAR1)
        if up: b.update(ra=(-150, 0, -40), rf=-10, la=(-150, 0, 40), lf=-10)
        free(n, LEN[n], st, [(c * .55, a), (c - 1.5, D(a, body=(48, 0, 0))), (c, b), (c + 6, b)], **{**D(shake=1.2, flap=1.2), **kw})
    return f


def ground(st, c=12):
    def f(n):
        w, h, k = KIND['G']; free(n, LEN[n], st, [(c * .5, D(st.legs('w', True), **w)), (c - 2, D(st.legs('w', True), **{**w, 'body': (-28, 0, 0)})), (c, dict(h)), (c + 7, {**h, **k})], flap=1.2)
    return f


def hold(st, pose, c, l=None, **kw):
    """reach a pose just before the tick and stay in it"""
    def f(n):
        L = LEN[n]; p = D(st.legs('f' if not st.air else 'w', True)); p.update(pose)
        free(n, L, st, [(c * .6, {k: lerp(st.guardpose().get(k, (0, 0, 0)), v, .5) for k, v in p.items()}), (c - 1, p), (c + (L - c) * .55, p)], **kw)
    return f


def cero(st, pose, c=16):
    def f(n):
        a = D(st.legs('w', True)); a.update(pose); b = dict(a); B = V(a.get('body', 0)); b['body'] = (B[0] - 16, B[1], B[2]); b['hipP'] = (0, V(a['hipP'])[1], 2)
        free(n, 28, st, [(6, {**a, 'body': (B[0] * .5 - 8, B[1], 0)}), (14, {**a, 'body': (B[0] * .4 - 10, B[1], 0)}), (c, a), (c + 1.5, b), (24, a)], shake=1.0, flap=1.4)
    return f


SAID = {}; WORDS = {}


def write(file, prefix, as_form=None):
    WORDS[as_form or int(file.split('_')[1])] = dict(SAID); SAID.clear()
    path = DIR + file + '.animation.json'; d = json.load(open(path)); a = d['animations']; n = 0
    new = right_hand.clips(E.ANIMS, int(file.split('_')[1]) > 40) if file.startswith(('ichigo', 'mirror')) else E.ANIMS
    for k, c in new.items():
        old = a.get(k)
        if not old and k.split('.')[-1].startswith('punch_'): old = a[prefix + 'punch']
        assert old, k
        assert abs(old['animation_length'] - c['animation_length']) < 1e-6, (k, old['animation_length'], c['animation_length'])
        bones = {b: v for b, v in c['bones'].items() if b in old['bones']}
        for b, v in old['bones'].items():
            if b not in bones: bones[b] = v
            else: bones[b] = {**{q: w for q, w in v.items() if q not in bones[b]}, **bones[b]}
        a[k] = D(loop=False, animation_length=c['animation_length'], bones=bones); n += 1
    json.dump(d, open(path, 'w'), separators=(',', ':'))
    print(file, n, os.path.getsize(path) // 1024, 'KB'); E.ANIMS.clear()


from combat_forms import build
build(sys.modules[__name__])

# the pictures are drawn after the body: Strike.java reads which blow falls when
with open(os.path.join(DIR, '../../../../java/dev/rev/denji/Blows.java'), 'w') as f:
    f.write('package dev.rev.denji;\n\nimport java.util.HashMap;\nimport java.util.Map;\n\n/** Written by tools/combat_animations.py: which blow falls at which tick, "tick kind" in order; a minus is the mirrored one. */\nfinal class Blows {\n   private static final Map<String, String> ALL = new HashMap<>();\n\n   private Blows() {}\n\n   static String of(int form, String move, int tick) {\n      String s = ALL.get(form + "." + move);\n      if (s == null) return null;\n      for (String w : s.split(" ")) {\n         int i = 0;\n         while (Character.isDigit(w.charAt(i))) i++;\n         if (Integer.parseInt(w.substring(0, i)) == tick) return w.substring(i);\n      }\n      return null;\n   }\n\n   private static void form(int n, String... kv) { for (int i = 0; i < kv.length; i += 2) ALL.put(n + "." + kv[i], kv[i + 1]); }\n\n   static {\n')
    for n in sorted(WORDS): f.write('      form(%d, %s);\n' % (n, ', '.join('"%s", "%s"' % kv for kv in WORDS[n].items())))
    f.write('   }\n}\n')
