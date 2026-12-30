#!/usr/bin/env python3
"""Wendigo 3.0 animations. Keeps every 2.1 clip (base21/), gives each the new joints (four-link fingers, hooves, muzzle,
eyes, ribs, shoulder blades, antler lag, muscles, saliva strands) and adds the new clips below.

New clips are written as key poses whose feet - and, where asked, hands - are TARGETS in model space; a solver finds the
joint angles for every frame, so a planted foot cannot slide and a hand on the floor stays on the floor.
Pose keys: B W C N H J = body waist chest neck head jaw; A E P = both arms / elbows / palms (mirrored), Al Ar .. one side;
R root offset; F Fl Fr hoof offset from rest (x out, y up, z back, pitch); G Gl Gr hand target (x out, y, z);
c cl cr finger curl; s spread; any other key is a bone name. x > 0 bows forward, y > 0 turns to its left, z > 0 tips to its right."""
import json, math, os, sys
from multiprocessing import Pool
import numpy as np
from scipy.interpolate import PchipInterpolator
from scipy.optimize import least_squares
from preview import rot
from scipy.spatial.transform import Rotation, Slerp
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = HERE + '/../src/main/resources/assets/wendigo/animations/wendigo.animation.json'
SK = json.load(open(HERE + '/base21/skeleton3.json')); PIV = {n: np.array(v[1]) for n, v in SK.items()}; PAR = {n: v[0] for n, v in SK.items()}
DT = .05; TAU = math.tau; NAN = float('nan')
ONE = dict(B='body', W='waist', C='chest', N='neck', H='head', J='jaw', T='tongue')
TWO = dict(A='arm', E='fore', P='hand', S='scap')
CL = {}


def clip(name, length, keys, loop=False, hold=False, base=None, breath=1., rate=.25, twitch=1., snap=0., contact=None, spring=1., liveF=False):
    CL[name] = dict(length=length, keys=keys, loop=loop, hold=hold, base=base or STAND, breath=breath, rate=rate, twitch=twitch, snap=snap, contact=contact, spring=spring)


def P_(*ds, **k):
    o = {}
    for d in ds + (k,):
        for a, v in d.items(): o[a] = v
    return o


STAND = dict(B=(6, 0, 0), W=(4, 0, 0), C=(8, 0, 0), N=(14, 0, 0), H=(-22, 0, 0), J=(3, 0, 0), A=(-6, 0, 6), E=(-8, 0, -2), P=(0, 0, 0), R=(0, -.7, 0), F=(0, 0, 0, 0), c=.12, s=.15)
LOW = P_(STAND, B=(30, 0, 0), W=(8, 0, 0), C=(12, 0, 0), N=(-4, 0, 0), H=(-36, 0, 0), A=(-34, 0, 12), E=(-34, 0, 0), R=(0, -6.5, 1), c=.3, s=.5)
CROUCH = P_(STAND, B=(38, 0, 0), W=(8, 0, 0), C=(10, 0, 0), N=(-10, 0, 0), H=(-40, 0, 0), R=(0, -11.5, 2), A=(-78, 0, 14), E=(-34, 0, 0), P=(-30, 0, 0), G=(8.5, 3.4, -13), c=.05, s=.9)
QUAD = P_(STAND, B=(74, 0, 0), W=(6, 0, 0), C=(6, 0, 0), N=(-34, 0, 0), H=(-48, 0, 0), R=(0, -5, 4), F=(0, 0, 2.5, 0), A=(-112, 0, 8), E=(-14, 0, 0), P=(-46, 0, 0), G=(6.5, 3.2, -26), c=0, s=.8)
CLIMB = P_(STAND, B=(2, 0, 0), W=(-2, 0, 0), C=(-4, 0, 0), N=(-14, 0, 0), H=(-14, 0, 0), R=(0, 0, 0), F=(1.4, 6, -5, -58), A=(-150, 0, 10), E=(-34, 0, 0), P=(-10, 0, 0), c=.35, s=.8)


def K(*ks):
    """(t, pose, overrides) list; each key starts from the pose given"""
    return [(t, P_(*p)) for t, *p in ks]


# ------------------------------------------------------------------------------------------------ moving
def gait(name, length, base, stride, lift, bob=.6, sway=2.5, arm=16, lean=0, lame=None, hands=False, duty=.62, low=0, toe=26, twistk=5, head=0):
    """a walk made of foot targets: `duty` of the cycle on the ground moving straight back at constant speed"""
    keys = []; n = 16
    def foot(ph, lm=1.):
        ph %= 1.; d = duty if lm == 1. else duty * .74
        sr = stride * d / duty
        if ph < d: u = ph / d; return (0, 0, sr * (u - .5), toe * max(0, (u - .72) / .28) ** 1.5)
        u = (ph - d) / (1 - d); e = u * u * (3 - 2 * u); return (0, lift * lm * math.sin(math.pi * u ** .8), sr * (.5 - e), toe * (1 - u) ** 1.4 - 14 * math.sin(math.pi * u) * (u > .5))
    for k in range(n + 1):
        t = length * k / n; p = k / n; a = TAU * p
        fl = foot(p); fr = foot(p + .5, .55 if lame else 1.)
        b = P_(base); drop = (-2.0 * max(0, math.sin(a - 2.6)) if lame else 0)
        R = np.array(b['R'], float) + (sway * .28 * math.cos(a - duty * math.pi) * 1, bob * math.cos(2 * a - 1.2) + low + drop, 0)
        ad = lambda k_, v: tuple(np.array(b[k_], float) + v)
        fbase = np.array(b.get('F', (0, 0, 0, 0)), float)
        q = dict(R=tuple(R), Fl=tuple(fbase + fl), Fr=tuple(fbase + fr), B=ad('B', (lean + 1.2 * math.cos(2 * a), twistk * math.sin(a), sway * .6 * math.cos(a - 1.9))), W=ad('W', (0, -twistk * .5 * math.sin(a), -sway * .3 * math.cos(a - 1.9))),
                 C=ad('C', (0, -twistk * 1.5 * math.sin(a), -sway * .5 * math.cos(a - 1.9) + (3 * math.sin(a) if lame else 0))), N=ad('N', (1.5 * math.cos(2 * a - .8), twistk * .5 * math.sin(a - .3), 0)), H=ad('H', (head - 1.5 * math.cos(2 * a - 1.2), twistk * .5 * math.sin(a - .3), sway * .4 * math.cos(a - 2.4))))
        if hands:
            gb = np.array(b['G'], float); q['Gl'] = tuple(gb + np.array(foot(p + .5 + .08)[:3]) * (1, .9, 1)); q['Gr'] = tuple(gb + np.array(foot(p + .08)[:3]) * (1, .9, 1))
        else:
            ab, eb = np.array(b['A'], float), np.array(b['E'], float); q['A'] = None; q['E'] = None
            q['Al'] = tuple(ab + (arm * math.sin(a - .25), 0, 1.5 * math.sin(2 * a))); q['Ar'] = tuple(ab + (-arm * math.sin(a - .25), 0, 1.5 * math.sin(2 * a)))
            q['El'] = tuple(eb + (-arm * .35 * (1 - math.sin(a - .8)), 0, 0)); q['Er'] = tuple(eb + (-arm * .35 * (1 + math.sin(a - .8)), 0, 0))
            if lame: q['Ar'] = (-34, 0, -4); q['Er'] = (-74, 0, 0)
        keys.append((t, P_(b, q)))
    clip(name, length, keys, loop=True, breath=.6, spring=.5)
    CL[name]['speed'] = stride / 16 / (duty * length) / 20                # blocks a tick at which the feet do not slide


gait('limp', 1.7, P_(STAND, B=(20, 0, 4), H=(-30, 0, 3)), 15, 3.2, bob=.9, sway=6, arm=10, lame=True)
gait('limp_run', .95, P_(STAND, B=(38, 0, 5), H=(-44, 0, 0), R=(0, -3, 0)), 25, 5, bob=1.4, sway=7, arm=26, lame=True, duty=.5)
gait('backstep', 1.5, P_(STAND, B=(14, 0, 0), A=(-30, 0, 16), E=(-46, 0, 0), s=.8), -13, 2.6, sway=3, arm=6)
gait('tiptoe', 2.6, P_(STAND, B=(24, 0, 0), N=(4, 0, 0), H=(-30, 0, 0), R=(0, -4, 0), A=(-38, 0, 10), E=(-78, 0, 0), P=(34, 0, 0), s=.7), 13, 5.5, bob=.35, sway=3, arm=4, duty=.68, toe=34)
gait('roof_walk', 1.9, P_(QUAD, R=(0, -9, 4), B=(80, 0, 0), G=(7.5, 3.2, -24)), 12, 2.8, bob=.4, sway=3, hands=True, duty=.68)
gait('prowl', 1.35, QUAD, 17, 3.6, bob=.6, sway=4, hands=True)
gait('gallop', .62, P_(QUAD, B=(80, 0, 0), R=(0, -4, 4)), 30, 7, bob=2.4, sway=2, hands=True, duty=.42, toe=40)
gait('wade', 1.8, P_(STAND, B=(16, 0, 0), A=(-52, 0, 34), E=(-30, 0, 0), s=.8), 14, 6.5, bob=.8, sway=5, arm=14)
gait('stairs_up', 1.2, P_(STAND, B=(26, 0, 0), H=(-34, 0, 0), A=(-22, 0, 8)), 17, 8.5, bob=1.2, sway=3, arm=20)
gait('march', 1.6, P_(STAND, B=(0, 0, 0), N=(8, 0, 0), H=(-12, 0, 0), A=(-2, 0, 3)), 16, 2.6, bob=.5, sway=2, arm=3, twistk=2)
clip('burst', .8, K((0, STAND), (.22, LOW, dict(R=(0, -8, 3), B=(48, 0, 0), Fr=(0, 0, 7, 20), A=(34, 0, 18))), (.42, LOW, dict(B=(62, 0, 0), R=(0, -3, -5), Fl=(0, 4, -13, 0), Fr=(0, 0, 11, 44), Al=(48, 0, 10), Ar=(-96, 0, -8), A=None)), (.62, LOW, dict(B=(54, 0, 0), R=(0, -2, -4), Fr=(0, 5, -9, 0), Fl=(0, 0, 9, 30))), (.8, LOW)))
clip('brake', .9, K((0, LOW, dict(B=(40, 0, 0))), (.18, STAND, dict(B=(-20, 0, 0), C=(-4, 0, 0), H=(10, 0, 0), R=(0, -6, 7), Fl=(1, 0, -9, -20), Fr=(1, 0, -3, -14), A=(-64, 0, 34), s=1)), (.45, STAND, dict(B=(-8, 0, 0), R=(0, -7, 5), Fl=(1, 0, -9, 0), Fr=(1, 0, -3, 0), A=(-30, 0, 24))), (.9, STAND)))
for s, g in (('l', 1), ('r', -1)):
    clip('turn_' + s, .9, K((0, STAND), (.2, STAND, dict(H=(-20, 38 * g, -6 * g), N=(12, 24 * g, 0), R=(-1.4 * g, -2, 0))), (.45, STAND, dict(H=(-22, 22 * g, 0), N=(14, 20 * g, 0), C=(8, 24 * g, 6 * g), B=(10, 16 * g, 5 * g), R=(1.2 * g, -2.6, 0), **{'F' + s: (1.5, 3, 0, 10), 'A' + s: (16, 0, 14 * g)})), (.9, STAND)))
    clip('lean_' + s, 1.0, K((0, LOW, dict(B=(34, 0, -14 * g), C=(12, 12 * g, -8 * g), H=(-38, 10 * g, 14 * g), **{'A' + s: (-24, 0, 44 * g)})), (.5, LOW, dict(B=(38, 0, -18 * g), C=(12, 14 * g, -10 * g), H=(-40, 12 * g, 18 * g), **{'A' + s: (-10, 0, 52 * g)})), (1.0, LOW, dict(B=(34, 0, -14 * g), C=(12, 12 * g, -8 * g), H=(-38, 10 * g, 14 * g), **{'A' + s: (-24, 0, 44 * g)}))), loop=True)
clip('leap_long', 1.3, K((0, LOW), (.28, LOW, dict(R=(0, -13, 3), B=(56, 0, 0), A=(46, 0, 12))), (.45, STAND, dict(B=(52, 0, 0), H=(-52, 0, 0), R=(0, 2, 0), F=(0, 6, 15, 60), A=(-124, 0, 16), E=(-16, 0, 0), s=1)), (.85, STAND, dict(B=(34, 0, 0), H=(-40, 0, 0), R=(0, 0, 0), F=(0, 9, -9, -20), A=(-104, 0, 26), s=1)), (1.02, CROUCH), (1.3, LOW)), contact=1.0)
clip('airborne', 1.0, K((0, STAND, dict(B=(40, 0, 0), H=(-44, 0, 0), R=(0, 2, 0), F=(1, 7, 8, 40), A=(-112, 0, 24), E=(-22, 0, 0), s=1)), (.5, STAND, dict(B=(44, 0, 0), H=(-48, 0, 0), R=(0, 2, 0), F=(1.6, 8, 6, 46), A=(-120, 0, 30), E=(-30, 0, 0), s=1)), (1.0, STAND, dict(B=(40, 0, 0), H=(-44, 0, 0), R=(0, 2, 0), F=(1, 7, 8, 40), A=(-112, 0, 24), E=(-22, 0, 0), s=1))), loop=True, breath=0)
clip('land', .7, K((0, STAND, dict(B=(24, 0, 0), F=(0, 0, -3, -10), A=(-80, 0, 30), s=1)), (.12, CROUCH), (.3, CROUCH, dict(R=(0, -13, 2), B=(46, 0, 0))), (.7, LOW)), contact=.1)
clip('land_heavy', 1.3, K((0, STAND, dict(B=(20, 0, 0), F=(0, 0, -3, -10), A=(-90, 0, 36), s=1)), (.1, CROUCH, dict(R=(0, -15.5, 2), B=(58, 0, 0), H=(-20, 0, 0), J=(24, 0, 0))), (.55, CROUCH, dict(R=(0, -14, 2), H=(-30, 0, 0))), (.85, LOW, dict(H=(-54, 0, 8), J=(14, 0, 0))), (1.3, STAND)), contact=.1)
# ------------------------------------------------------------------------------------------------ watching
for s, g in (('l', 1), ('r', -1)):
    o = 'r' if s == 'l' else 'l'
    lean = dict(B=(12, 0, -13 * g), W=(4, 0, -8 * g), C=(8, 0, -10 * g), N=(8, 0, -14 * g), H=(-16, 0, -4 * g), R=(1.5 * g, -2, 0), A=None, **{'G' + o: (3.5, 36, -12), 'G' + s: (6, 27, -11)}, c=.2, s=.9)
    hid = dict(lean, B=(8, 0, 0), W=(2, 0, 0), C=(6, 0, 0), N=(8, 0, -2 * g), H=(-14, 0, 0), R=(-1.0 * g, -1.4, 0))
    clip('peek_' + s, 6.0, K((0, STAND, hid), (.9, STAND, hid), (2.4, STAND, lean), (3.4, STAND, lean, dict(H=(-16, 0, 16 * g))), (4.5, STAND, lean, dict(H=(-14, 4 * g, 20 * g))), (5.2, STAND, hid), (6.0, STAND, hid)), loop=True, breath=.4)
clip('head_tilt', 3.2, K((0, STAND), (.5, STAND, dict(N=(10, 0, 0), H=(-16, 0, 0))), (1.7, STAND, dict(N=(10, 0, 16), H=(-16, 0, 30))), (2.5, STAND, dict(N=(10, 0, 17), H=(-15, 0, 33))), (2.62, STAND, dict(N=(12, 0, 8), H=(-20, 0, 10))), (3.2, STAND)), twitch=.2, breath=.4)
clip('freeze', 5.0, K((0, STAND, dict(H=(-18, 0, 0))), (2.5, STAND, dict(H=(-18, 0, 2))), (5, STAND, dict(H=(-18, 0, 0)))), loop=True, twitch=.0, breath=.12)
clip('look_back', 2.4, K((0, STAND), (.5, STAND, dict(H=(-20, 44, 0), N=(12, 34, 0), C=(8, 14, 0))), (1.6, STAND, dict(H=(-20, 48, 10), N=(12, 38, 0), C=(8, 18, 0))), (2.4, STAND)))
clip('window_watch', 7.0, K((0, LOW, dict(B=(24, 0, 0), H=(-30, 0, 0), Gl=(7, 30, -13), Gr=(5.5, 24, -13), A=None, s=1, c=0)), (2, LOW, dict(B=(25, 0, 2), H=(-31, 12, 6), Gl=(7, 30, -13), Gr=(5.5, 24, -13), s=1, c=0)), (4.2, LOW, dict(B=(26, 0, -1), H=(-30, -14, -12), Gl=(7, 30, -13), Gr=(5.5, 24, -13), s=1, c=0)), (7, LOW, dict(B=(24, 0, 0), H=(-30, 0, 0), Gl=(7, 30, -13), Gr=(5.5, 24, -13), s=1, c=0))), loop=True, twitch=.3)
W1 = dict(B=(20, 0, 0), H=(-28, 0, 0), Gr=(5, 31, -13), s=.8, c=.1)
clip('window_tap', 2.2, K((0, LOW, W1), (.5, LOW, W1), (2.2, LOW, W1)), twitch=0)
CL['window_tap']['tap'] = [.55, .68, .81, .94, 1.35, 1.48, 1.61, 1.74]
clip('door_listen', 5.0, K((0, LOW, dict(B=(26, 8, 0), H=(-22, 46, 18), N=(4, 20, 0), Gl=(7, 27, -11), s=.8, c=0)), (2.5, LOW, dict(B=(28, 8, 0), H=(-22, 50, 22), N=(4, 22, 0), Gl=(7, 27, -11), s=.9, c=0)), (5, LOW, dict(B=(26, 8, 0), H=(-22, 46, 18), N=(4, 20, 0), Gl=(7, 27, -11), s=.8, c=0))), loop=True, twitch=.2, breath=1.6, rate=.4)
clip('door_scratch', 2.6, K((0, LOW, dict(B=(18, 0, 0), Gr=(4, 35, -12), Gl=(6, 26, -11), c=.45, s=.7)), (.5, LOW, dict(B=(17, 0, 0), Gr=(4, 37, -12), Gl=(6, 26, -11), c=.45, s=.9)), (1.5, LOW, dict(B=(27, 0, 4), Gr=(5.5, 20, -12), Gl=(6, 26, -11), c=.5, s=.8, H=(-34, 0, 8))), (2.0, LOW, dict(B=(22, 0, 0), Gr=(5, 27, -8), Gl=(6, 26, -11), c=.4)), (2.6, LOW, dict(B=(18, 0, 0), Gr=(4, 35, -12), Gl=(6, 26, -11), c=.45, s=.7))), loop=True, twitch=0)
clip('sniff_ground', 3.4, K((0, LOW), (.7, CROUCH, dict(N=(26, 0, 0), H=(-14, 0, 0))), (1.2, CROUCH, dict(N=(28, 16, 0), H=(-10, 10, 0))), (1.9, CROUCH, dict(N=(28, -14, 0), H=(-12, -12, 0))), (2.5, CROUCH, dict(N=(20, 0, 0), H=(-26, 0, 6))), (3.4, LOW)), breath=2, rate=1.1)
clip('sniff_air', 3.0, K((0, STAND), (.8, STAND, dict(B=(-4, 0, 0), N=(-6, 10, 0), H=(-44, 12, 0))), (1.7, STAND, dict(B=(-4, 0, 0), N=(-6, -10, 0), H=(-46, -14, 0))), (2.3, STAND, dict(N=(2, 0, 0), H=(-30, 0, 5))), (3.0, STAND)), breath=2, rate=1.)
clip('ear_turn', 1.6, K((0, STAND), (.3, STAND, dict(H=(-22, 26, 8), ear_l=(0, -40, 14), ear_r=(0, 20, 0))), (1.1, STAND, dict(H=(-22, 30, 10), ear_l=(0, -44, 16), ear_r=(0, 24, 0))), (1.6, STAND)), twitch=.2)
clip('antlers_rise', 4.0, K((0, CROUCH, dict(N=(34, 0, 0), H=(26, 0, 0))), (1.2, CROUCH, dict(N=(30, 0, 0), H=(22, 0, 0))), (2.6, LOW, dict(N=(20, 0, 0), H=(6, 0, 0))), (3.4, STAND, dict(N=(14, 0, 0), H=(-10, 0, 0))), (4.0, STAND)), breath=.5)
clip('sit_watch', 6.0, K((0, CROUCH, dict(G=None, B=(14, 0, 0), H=(-22, 0, 0), A=(-40, 0, 10), E=(-60, 0, 0))), (3, CROUCH, dict(G=None, B=(15, 0, 0), H=(-22, 0, 14), A=(-40, 0, 10), E=(-60, 0, 0))), (6, CROUCH, dict(G=None, B=(14, 0, 0), H=(-22, 0, 0), A=(-40, 0, 10), E=(-60, 0, 0)))), loop=True, breath=.6)
clip('kneel_weep', 3.0, K((0, CROUCH, dict(G=(3, 25, -14), B=(44, 0, 0), N=(20, 0, 0), H=(10, 0, 0), c=.3)), (.7, CROUCH, dict(G=(3, 25.5, -14), B=(40, 0, 0), N=(22, 0, 0), H=(12, 0, 0), c=.3)), (1.4, CROUCH, dict(G=(3, 25, -14), B=(45, 0, 0), N=(20, 0, 0), H=(9, 0, 0), c=.3)), (2.0, CROUCH, dict(G=(3, 25.5, -14), B=(41, 0, 0), N=(22, 0, 0), H=(12, 0, 0), c=.3)), (3, CROUCH, dict(G=(3, 25, -14), B=(44, 0, 0), N=(20, 0, 0), H=(10, 0, 0), c=.3))), loop=True, breath=1.6, rate=1)
# ------------------------------------------------------------------------------------------------ the door: on two feet, never crawling
D0 = P_(STAND, H=(-20, 0, 0))
DH = dict(Gr=(3.2, 41, -14), s=1., c=.0)
clip('door_enter', 6.5, K(
    (0, D0), (.7, D0, dict(H=(-6, 0, 4))), (1.4, D0, dict(H=(-34, 0, -6))),                       # looks at the door, then at the lintel
    (1.9, D0, dict(H=(-34, 0, -6), Ar=(-58, 0, -10), Er=(-54, 0, 0), Pr=(20, 0, 0), c=.4)),         # shoulder, then elbow, then wrist
    (2.5, D0, dict(H=(-34, 0, 0), Gr=(3.2, 43, -11), Pr=(-24, 0, 0), s=1.2, c=-.1)),               # fingers open
    (2.8, D0, dict(H=(-32, 0, 0), **DH)), (3.1, D0, dict(H=(-30, 0, 0), Gr=(3.2, 40.6, -14.2), s=.9, c=.32)),   # claws on the wood, grip
    (3.8, LOW, dict(B=(34, 0, 4), N=(12, 0, 0), H=(-6, 0, 24), R=(0, -9, 0), Gr=(3.2, 40.6, -14.2), s=.9, c=.34)),      # knees and spine, antlers turned aside
    (4.5, LOW, dict(B=(46, 6, 6), N=(10, 0, 0), H=(-20, 0, 26), R=(0, -9.5, -4), Fl=(0, 0, -8, 0), Gr=(3.4, 40.4, -13), s=.9, c=.34)),   # head and shoulders through
    (5.2, LOW, dict(B=(44, 0, 0), N=(4, 0, 0), H=(-34, 0, 14), R=(0, -9, -6), Fl=(0, 0, -8, 0), Fr=(0, 3, -4, 10), Gr=(4, 38, -5), s=.6, c=.1)),
    (5.8, LOW, dict(B=(36, 0, 0), H=(-42, 16, 0), Fr=(0, 0, -3, 0), Fl=(0, 0, -2, 0))), (6.5, LOW, dict(H=(-40, -10, 0)))), twitch=.2, breath=.6)
clip('door_peer', 3.0, K((0, LOW, dict(N=(10, 0, 0), H=(-24, 0, 26), Gr=(6, 33, -10), s=1)), (1.5, LOW, dict(N=(14, 0, 0), H=(-26, 10, 34), Gr=(6, 33, -10), s=1)), (3, LOW, dict(N=(10, 0, 0), H=(-24, 0, 26), Gr=(6, 33, -10), s=1))), loop=True)
clip('door_open', 1.6, K((0, LOW), (.5, LOW, dict(Gr=(4, 20, -14), c=.2, s=.8)), (.8, LOW, dict(Gr=(4, 19.5, -15), c=.7)), (1.2, LOW, dict(Gr=(6, 20, -19), c=.5, B=(34, 0, 0))), (1.6, LOW)), contact=.8)
clip('door_smash', 1.2, K((0, LOW), (.4, LOW, dict(C=(4, -34, 0), Ar=(30, 0, -20), Er=(-70, 0, 0), R=(0, -5, 3))), (.55, LOW, dict(C=(16, 34, 0), Ar=(-92, 0, 10), Er=(-6, 0, 0), R=(0, -5, -3), c=.6)), (.75, LOW, dict(C=(16, 28, 0), Ar=(-84, 0, 6), Er=(-12, 0, 0), R=(0, -5, -2))), (1.2, LOW)), contact=.55)
clip('glass_break', 1.0, K((0, LOW), (.35, LOW, dict(C=(6, -26, 0), Gr=(9, 33, -4), c=.8)), (.5, LOW, dict(C=(14, 20, 0), Gr=(4, 32, -18), c=.7, s=1)), (.7, LOW, dict(C=(12, 14, 0), Gr=(5, 30, -15), c=.2, s=1)), (1.0, LOW)), contact=.5)
clip('snuff', 1.4, K((0, STAND), (.5, STAND, dict(Gr=(4, 35, -13), s=1)), (.75, STAND, dict(Gr=(3, 34, -15), c=1.1)), (1.0, STAND, dict(Gr=(4, 31, -11), c=1.1)), (1.4, STAND)), contact=.75)
clip('chest_open', 2.0, K((0, LOW), (.6, CROUCH, dict(G=(4, 13, -14), s=.8)), (1.0, CROUCH, dict(G=(4, 18, -13), H=(-20, 0, 0), N=(14, 0, 0))), (1.6, CROUCH, dict(G=(4, 17, -13), H=(-14, 10, 12), N=(18, 0, 0))), (2.0, LOW)), contact=.9)
# ------------------------------------------------------------------------------------------------ climbing: a hold, a pull, a brace
def climbkeys(L, up=1, rng_=7):
    ks = []
    for k in range(13):
        p = k / 12; a = TAU * p
        def limb(ph, lo, hi):
            ph %= 1.
            if ph < .68: return hi - (hi - lo) * ph / .68, 0.
            u = (ph - .68) / .32; return lo + (hi - lo) * u * u * (3 - 2 * u), math.sin(math.pi * u)
        q = p if up > 0 else 1 - p
        (yl, ol), (yr, or_) = limb(q, 45, 59), limb(q + .5, 45, 59); (fl, pl), (fr, pr) = limb(q + .55, 1, 13), limb(q + .05, 1, 13)
        ks.append((L * p, P_(CLIMB, dict(Gl=(6.5 + ol, yl, -12.2 + 4.5 * ol), Gr=(6.5 + or_, yr, -12.2 + 4.5 * or_), Fl=(1.6, fl, -6.2 + 4.5 * pl, -64), Fr=(1.6, fr, -6.2 + 4.5 * pr, -64), cl=.42 - .5 * ol, cr=.42 - .5 * or_, s=1, R=(1.4 * math.sin(a), 1.2 * math.cos(2 * a), 0), B=(4, 0, 6 * math.sin(a)), C=(-4, 0, -10 * math.sin(a)), H=(-22, 9 * math.sin(a), 0)))))
    return ks
clip('climb_up', 1.3, climbkeys(1.3), loop=True, twitch=0)
clip('climb_down', 1.5, climbkeys(1.5, -1), loop=True, twitch=0)
CI = dict(Gl=(7, 58, -12.2), Gr=(7, 49, -12.2), Fl=(1.6, 4, -6.2, -64), Fr=(1.6, 11, -6.2, -64), c=.42, s=1)
clip('climb_idle', 4.0, K((0, CLIMB, CI), (1.2, CLIMB, CI, dict(H=(-10, 46, 0), N=(-8, 26, 0))), (2.4, CLIMB, CI, dict(H=(-10, -44, 0), N=(-8, -26, 0))), (4, CLIMB, CI)), loop=True, twitch=0)
clip('tree_hug', 4.0, K((0, CLIMB, dict(G=(4.2, 50, -14.5), F=(2.4, 6, -7, -60), H=(-4, 24, 0), c=.5, s=1)), (2, CLIMB, dict(G=(4.2, 50, -14.5), F=(2.4, 6, -7, -60), H=(-2, 38, 12), c=.5, s=1)), (4, CLIMB, dict(G=(4.2, 50, -14.5), F=(2.4, 6, -7, -60), H=(-4, 24, 0), c=.5, s=1))), loop=True, twitch=.2)
clip('mantle', 1.7, K((0, CLIMB, dict(G=(7, 60, -13), F=(1.6, 5, -6.2, -64), c=.5, s=1)), (.35, CLIMB, dict(Gl=(7, 60, -15), Gr=(7, 60, -15), F=(1.6, 8, -6.2, -64), c=.1, s=1, R=(0, 1, 0))), (.8, CLIMB, dict(G=(7.5, 42, -15), B=(34, 0, 0), N=(-6, 0, 0), H=(-34, 0, 0), F=(1.6, 13, -5, -40), c=.2, s=1)),
    (1.15, CLIMB, dict(G=(8, 22, -15), B=(60, 0, 0), N=(-14, 0, 0), H=(-44, 0, 0), Fl=(2.4, 17, -9, 0), Fr=(1.6, 8, -2, -30), c=0, s=1)), (1.45, CROUCH, dict(R=(0, -10, 0))), (1.7, LOW)), twitch=0, contact=.35)
clip('roof_edge', 5.0, K((0, CROUCH, dict(G=(7, 1.0, -15), B=(56, 0, 0), N=(10, 0, 0), H=(-16, 0, 0), c=.5)), (2.5, CROUCH, dict(G=(7, 1.0, -15), B=(58, 0, 0), N=(18, 10, 0), H=(-14, 14, 16), c=.5)), (5, CROUCH, dict(G=(7, 1.0, -15), B=(56, 0, 0), N=(10, 0, 0), H=(-16, 0, 0), c=.5))), loop=True)
clip('wall_kick', .9, K((0, CLIMB, CI), (.25, CLIMB, dict(G=(7, 48, -10), F=(1.6, 13, -6, -60), B=(20, 0, 0))), (.45, STAND, dict(B=(-10, 40, 0), H=(-30, 30, 0), A=(-130, 0, 30), F=(1, 5, 9, 50), s=1)), (.9, STAND, dict(B=(30, 0, 0), H=(-40, 0, 0), A=(-112, 0, 24), F=(1, 7, 8, 40), s=1))), contact=.4)
clip('hang_drop', 1.0, K((0, CLIMB, CI), (.4, CLIMB, dict(G=(7, 60, -11), F=(1, -2, 2, 30), c=.6)), (.6, STAND, dict(A=(-140, 0, 26), F=(0, 0, 0, 20), s=1)), (1, STAND, dict(B=(20, 0, 0), A=(-90, 0, 30), F=(0, 2, -3, 0), s=1))))
# ------------------------------------------------------------------------------------------------ killing. contact = the frame that hurts
clip('grab_two', 1.5, K((0, LOW), (.4, LOW, dict(B=(22, 0, 0), A=(-60, 0, 54), E=(-22, 0, 0), s=1.2, c=-.1, J=(16, 0, 0))), (.6, LOW, dict(B=(38, 0, 0), G=(3.2, 24, -20), c=.1, s=1, J=(26, 0, 0))), (.72, LOW, dict(B=(36, 0, 0), G=(2.6, 24, -19), c=.8, J=(20, 0, 0))), (1.5, STAND, dict(B=(14, 0, 0), G=(2.6, 29, -17), c=.8, J=(10, 0, 0)))), contact=.6)
LI = dict(Gr=(2.2, 45, -17), cr=.85, B=(-4, -8, 0), C=(4, -14, 0), N=(6, 0, 0), H=(-26, 6, 0), Al=(-24, 0, 24), El=(-46, 0, 0), A=None)
clip('lift', 2.4, K((0, LOW, dict(Gr=(2.2, 24, -19), cr=.8)), (.7, STAND, LI), (1.4, STAND, LI, dict(H=(-30, 6, 16), J=(12, 0, 0))), (2.0, STAND, LI, dict(H=(-34, 0, 0), J=(34, 0, 0), R=(0, -1.4, 0))), (2.4, STAND, LI)), contact=1.9)
clip('throw', 1.3, K((0, STAND, LI), (.4, STAND, dict(C=(0, -44, 0), B=(-6, -22, 0), Gr=(13, 42, 2), cr=.8, R=(-1, -2, 2), Al=(-50, 0, 30), A=None)), (.62, STAND, dict(C=(20, 30, 0), B=(26, 14, 0), Ar=(-104, 0, 10), Er=(-4, 0, 0), cr=-.1, R=(1, -3, -3), Fr=(0, 2, 5, 34), Al=(30, 0, 22), A=None, s=1)), (.85, LOW, dict(C=(20, 34, 0), Ar=(-70, 0, 26), A=None)), (1.3, LOW)), contact=.6)
clip('slam', 1.5, K((0, STAND, LI), (.45, STAND, dict(B=(-14, 0, 0), C=(-8, 0, 0), G=(3, 62, -8), c=.8, J=(20, 0, 0))), (.65, CROUCH, dict(G=(3, 6, -20), c=.6, B=(52, 0, 0), J=(34, 0, 0))), (.95, CROUCH, dict(G=(3, 5.5, -20), c=.6, B=(50, 0, 0))), (1.5, LOW)), contact=.65)
clip('pounce', 1.2, K((0, LOW), (.3, LOW, dict(R=(0, -12, 3), B=(54, 0, 0), A=(30, 0, 16))), (.5, STAND, dict(B=(60, 0, 0), H=(-54, 0, 0), J=(36, 0, 0), F=(0, 7, 13, 60), A=(-128, 0, 20), E=(-10, 0, 0), s=1.2)), (.75, CROUCH, dict(G=(4.4, 5, -18), J=(30, 0, 0), B=(48, 0, 0))), (1.2, CROUCH, dict(G=(4.4, 4, -17)))), contact=.75)
PI = dict(G=(4.6, 4.5, -18), B=(50, 0, 0), c=.4, s=.9)
clip('pin', 1.6, K((0, CROUCH, PI), (.4, CROUCH, PI, dict(N=(8, 0, 0), H=(-26, 12, 0), J=(18, 0, 0))), (.8, CROUCH, PI, dict(N=(12, 0, 0), H=(-22, -12, 0), J=(8, 0, 0))), (1.6, CROUCH, PI)), loop=True, breath=2, rate=.62)
clip('pin_bite', 1.3, K((0, CROUCH, PI), (.35, CROUCH, PI, dict(N=(-22, 0, 0), H=(-44, 0, 0), J=(42, 0, 0))), (.55, CROUCH, PI, dict(N=(40, 0, 0), H=(-10, 0, 0), J=(34, 0, 0))), (.65, CROUCH, PI, dict(N=(42, 0, 0), H=(-8, 0, 0), J=(2, 0, 0))), (.8, CROUCH, PI, dict(N=(34, 18, 0), H=(-14, 16, 20), J=(2, 0, 0))), (.95, CROUCH, PI, dict(N=(34, -18, 0), H=(-14, -16, -20), J=(2, 0, 0))), (1.3, CROUCH, PI)), contact=.62)
clip('pin_rake', 1.2, K((0, CROUCH, PI), (.35, CROUCH, PI, dict(Gr=(10, 34, -10), cr=.3, C=(2, -24, 0))), (.52, CROUCH, PI, dict(Gr=(1, 5, -19), cr=.5, C=(14, 16, 0))), (.7, CROUCH, PI, dict(Gr=(-3, 5, -11), cr=.7, C=(14, 22, 0))), (1.2, CROUCH, PI)), contact=.52)
clip('sweep', 1.25, K((0, LOW), (.4, LOW, dict(C=(6, -50, 0), B=(24, -26, 0), Ar=(-60, 0, -66), Er=(-16, 0, 0), Al=(-40, 0, 40), A=None, R=(-2, -7, 2), s=1.1, c=.1)), (.6, LOW, dict(C=(14, 6, 0), B=(32, 4, 0), Ar=(-84, 0, -12), Er=(-4, 0, 0), Al=(-20, 0, 40), A=None, R=(0, -7, -2), s=1.1, c=.2)), (.78, LOW, dict(C=(12, 52, 0), B=(28, 28, 0), Ar=(-76, 0, 34), Er=(-16, 0, 0), Al=(26, 0, 40), A=None, R=(2, -6, 0), s=.8, c=.4)), (1.25, LOW)), contact=.6)
clip('overhead', 1.2, K((0, LOW), (.42, STAND, dict(B=(-16, 0, 0), C=(-10, 0, 0), A=(-172, 0, 12), E=(-40, 0, 0), J=(24, 0, 0), H=(-14, 0, 0), s=1)), (.6, LOW, dict(B=(50, 0, 0), C=(18, 0, 0), A=(-58, 0, 2), E=(-6, 0, 0), J=(30, 0, 0), c=.4)), (.8, LOW, dict(B=(52, 0, 0), C=(18, 0, 0), A=(-40, 0, 4), E=(-10, 0, 0))), (1.2, LOW)), contact=.58)
clip('gore', 1.3, K((0, LOW), (.45, LOW, dict(B=(36, 0, 0), N=(34, 0, 0), H=(30, 0, 0), R=(0, -8, 4), A=(26, 0, 22))), (.65, LOW, dict(B=(52, 0, 0), N=(30, 0, 0), H=(20, 0, 0), R=(0, -5, -5), Fr=(0, 0, 8, 34), A=(40, 0, 26))), (.8, STAND, dict(B=(4, 0, 0), N=(-22, 0, 0), H=(-52, 0, 0), R=(0, -2, -4), J=(24, 0, 0), A=(-20, 0, 34))), (1.3, LOW)), contact=.65)
clip('uppercut', 1.05, K((0, LOW), (.35, LOW, dict(R=(0, -10, 2), C=(16, -30, 6), Ar=(24, 0, -14), Er=(-70, 0, 0), A=None)), (.52, STAND, dict(B=(-2, 10, 0), C=(-8, 30, 0), Ar=(-142, 0, 6), Er=(-34, 0, 0), A=None, Al=(10, 0, 20), c=.3, s=1)), (.7, STAND, dict(B=(-6, 14, 0), C=(-8, 34, 0), Ar=(-164, 0, 14), Er=(-40, 0, 0), A=None, Al=(10, 0, 20))), (1.05, LOW)), contact=.5)
clip('rake_combo', 1.7, K((0, LOW), (.3, LOW, dict(C=(4, -36, 0), Ar=(-120, 0, -34), Er=(-40, 0, 0), A=None, Al=(-30, 0, 16))), (.48, LOW, dict(C=(16, 28, 0), Ar=(-54, 0, 22), Er=(-10, 0, 0), Al=(-110, 0, 40), El=(-50, 0, 0), A=None)), (.8, LOW, dict(C=(4, 38, 0), Al=(-124, 0, 36), El=(-46, 0, 0), Ar=(-20, 0, -10), A=None)), (.98, LOW, dict(C=(18, -30, 0), Al=(-52, 0, -24), El=(-10, 0, 0), Ar=(-20, 0, -14), A=None)), (1.7, LOW)), contact=.46)
clip('hook_drag', 1.6, K((0, LOW), (.4, LOW, dict(Gr=(4, 14, -28), B=(48, 0, 0), s=1, c=0)), (.55, LOW, dict(Gr=(3, 9, -27), B=(50, 0, 0), c=.8)), (1.1, LOW, dict(Gr=(5, 9, -9), B=(30, -14, 0), C=(8, -26, 0), R=(0, -8, 5), Fl=(0, 0, 6, 10), c=.9)), (1.6, LOW)), contact=.55)
clip('finish_throat', 2.8, K((0, STAND, LI), (.6, STAND, LI, dict(H=(-10, 0, 24), N=(16, 0, 0))), (1.1, STAND, LI, dict(H=(-44, 0, 0), N=(-6, 0, 0), J=(46, 0, 0))), (1.3, STAND, LI, dict(H=(-12, 0, 14), N=(36, 0, 0), J=(3, 0, 0), C=(16, -8, 0))), (1.6, STAND, LI, dict(H=(-24, 22, 24), N=(24, 14, 0), J=(2, 0, 0))), (1.8, STAND, LI, dict(H=(-34, -26, -10), N=(4, -16, 0), J=(4, 0, 0))), (2.3, STAND, dict(cr=-.1, Ar=(-60, 0, -14), A=None, H=(-40, 0, 0), J=(12, 0, 0))), (2.8, STAND)), contact=1.3)
clip('finish_break', 2.4, K((0, LOW, dict(G=(3.5, 24, -18), c=.8)), (.6, STAND, dict(G=(4.4, 40, -15), c=.8, H=(-24, 0, 14))), (1.2, STAND, dict(G=(4.4, 42, -15), c=.9, H=(-20, 0, 18), R=(0, -2, 0), J=(10, 0, 0))), (1.36, LOW, dict(G=(4.4, 19, -9), c=.9, B=(38, 0, 0), J=(30, 0, 0))), (1.8, LOW, dict(G=(7, 14, -9), c=0, s=1)), (2.4, STAND)), contact=1.35)
clip('finish_floor', 2.6, K((0, CROUCH, PI), (.4, CROUCH, PI, dict(Gr=(12, 38, -14), cr=.4, C=(2, -20, 0))), (.56, CROUCH, PI, dict(Gr=(2, 4, -19), C=(14, 14, 0))), (.9, CROUCH, PI, dict(Gl=(12, 38, -14), cl=.4, C=(2, 20, 0))), (1.06, CROUCH, PI, dict(Gl=(2, 4, -19), C=(14, -14, 0))), (1.5, CROUCH, PI, dict(N=(-24, 0, 0), H=(-50, 0, 0), J=(46, 0, 0))), (1.72, CROUCH, PI, dict(N=(42, 0, 0), H=(-6, 0, 0), J=(4, 0, 0))), (2.1, CROUCH, PI, dict(N=(10, 0, 0), H=(-34, 0, 14), J=(6, 0, 0))), (2.6, LOW)), contact=1.7)
clip('shoulder_corpse', 2.2, K((0, LOW), (.6, CROUCH, dict(G=(4, 4, -16), c=.2)), (.9, CROUCH, dict(G=(3.6, 4, -15), c=.8)), (1.6, STAND, dict(G=(5, 46, -7), c=.8, R=(0, -3, 0))), (2.2, STAND, dict(Gr=(7.5, 50, -3), cr=.8, Al=(-14, 0, 8), A=None, C=(12, 0, 8), H=(-22, 8, -6)))), contact=.9)
clip('dodge_l', .7, K((0, LOW), (.2, LOW, dict(R=(5, -8, 0), B=(26, 0, -24), Fl=(6, 0, 0, 0), Fr=(-3, 3, 0, 0), A=(-40, 0, 36))), (.7, LOW)))
clip('dodge_r', .7, K((0, LOW), (.2, LOW, dict(R=(-5, -8, 0), B=(26, 0, 24), Fr=(6, 0, 0, 0), Fl=(-3, 3, 0, 0), A=(-40, 0, 36))), (.7, LOW)))
# ------------------------------------------------------------------------------------------------ being hurt
clip('hurt_l', .7, K((0, STAND), (.12, STAND, dict(C=(10, -18, 12), B=(8, -8, 9), H=(-10, 24, 16), R=(-2, -2, 1), J=(26, 0, 0), Al=(-30, 0, 30))), (.7, STAND)), spring=1.4)
clip('hurt_r', .7, K((0, STAND), (.12, STAND, dict(C=(10, 18, -12), B=(8, 8, -9), H=(-10, -24, -16), R=(2, -2, 1), J=(26, 0, 0), Ar=(-30, 0, -30))), (.7, STAND)), spring=1.4)
clip('hurt_back', .8, K((0, STAND), (.12, STAND, dict(C=(-12, 0, 0), B=(-8, 0, 0), H=(-52, 0, 0), J=(34, 0, 0), A=(26, 0, 26), R=(0, -2, -3))), (.4, LOW, dict(H=(-30, 30, 0))), (.8, STAND)), spring=1.4)
clip('stagger', 1.6, K((0, STAND), (.18, STAND, dict(B=(-18, 0, 8), C=(-10, 10, 0), H=(8, -20, 10), R=(1, -3, 6), A=(-50, 0, 44), Fr=(0, 2, 7, 0), J=(24, 0, 0))), (.45, STAND, dict(B=(20, 0, -10), R=(-2, -6, 6), Fr=(1, 0, 9, 0), A=(-20, 0, 34), H=(-4, 12, -14))), (.8, LOW, dict(R=(0, -9, 4), Gr=(7, 9, -8), Fr=(1, 0, 6, 0), H=(-8, 0, 12))), (1.2, LOW, dict(R=(0, -7, 2), H=(-40, 0, 0))), (1.6, STAND)))
clip('kneel_wound', 3.0, K((0, CROUCH, dict(G=None, Gl=(7, 3, -12), Ar=(-34, 20, 10), Er=(-92, 0, 0), B=(40, 0, 6))), (1.5, CROUCH, dict(G=None, Gl=(7, 3, -12), Ar=(-34, 20, 10), Er=(-94, 0, 0), B=(45, 0, 7), H=(-22, 0, 10))), (3, CROUCH, dict(G=None, Gl=(7, 3, -12), Ar=(-34, 20, 10), Er=(-92, 0, 0), B=(40, 0, 6)))), loop=True, breath=2.6, rate=.67)
# lying on its side: the whole body turned about the root
DEADP = dict(B=(26, 0, 0), W=(10, 0, 0), C=(12, 0, 8), N=(20, 0, 10), H=(-8, 0, 14), A=(-52, 0, 10), E=(-48, 0, 0), P=(20, 0, 0), thigh_l=(-34, 0, 4), thigh_r=(-52, 0, -2), shin_l=(48, 0, 0), shin_r=(66, 0, 0), foot_l=(-24, 0, 0), foot_r=(-20, 0, 0), F=None, free=1, c=.5, s=.2, J=(12, 0, 0))
clip('play_dead', 2.2, K((0, STAND), (.25, STAND, dict(B=(-10, 0, 6), H=(6, 10, 0), J=(30, 0, 0), R=(0, -3, 3))), (.8, CROUCH, dict(G=None, A=(-30, 0, 20), H=(6, 0, 20), B=(40, 0, 10))), (1.35, DEADP, dict(root=(0, 0, 70), R=(12, 6.4, 0))), (1.55, DEADP, dict(root=(0, 0, 88), R=(16, 7.1, 0))), (1.7, DEADP, dict(root=(0, 0, 84), R=(16, 7.1, 0))), (2.2, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0)))), hold=True, breath=0, twitch=0)
clip('dead_still', 6.0, K((0, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0))), (4.4, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0))), (4.6, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0), H=(-14, -10, 14))), (6, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0)))), loop=True, breath=.12, twitch=.0)
clip('dead_rise', 1.5, K((0, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0))), (.25, DEADP, dict(root=(0, 0, 86), R=(16, 6.7, 0), H=(-30, -40, 30), J=(26, 0, 0))), (.75, CROUCH, dict(root=(0, 0, 30), R=(6, -9, 0), J=(30, 0, 0))), (1.05, CROUCH), (1.5, LOW, dict(J=(20, 0, 0)))), breath=0)
clip('death_forward', 3.2, K((0, STAND), (.3, STAND, dict(B=(-14, 0, 0), H=(4, 0, 0), J=(40, 0, 0), R=(0, -3, 3), A=(-40, 0, 40))), (1.0, CROUCH, dict(G=None, A=(-20, 0, 20), B=(30, 0, 0), H=(10, 0, 0))), (1.5, CROUCH, dict(G=(8, 3, -14), B=(56, 0, 0), H=(0, 0, 0), N=(20, 0, 0))), (2.1, DEADP, dict(B=(4, 0, 0), W=(2, 0, 0), C=(2, 0, 0), N=(-6, 0, 0), H=(-20, 30, 0), root=(84, 0, 0), R=(0, 5.4, 20), thigh_l=(14, 0, 6), thigh_r=(8, 0, -8), shin_l=(-42, 0, 0), shin_r=(-26, 0, 0), foot_l=(48, 0, 0), foot_r=(40, 0, 0), A=(-150, 0, 24), E=(-20, 0, 0))), (2.25, DEADP, dict(B=(2, 0, 0), W=(0, 0, 0), C=(0, 0, 0), N=(-4, 0, 0), H=(-22, 34, 0), root=(88, 0, 0), R=(0, 4.9, 22), thigh_l=(18, 0, 8), thigh_r=(8, 0, -10), shin_l=(-54, 0, 0), shin_r=(-34, 0, 0), foot_l=(58, 0, 0), foot_r=(48, 0, 0), A=(-154, 0, 26), E=(-24, 0, 0))),
    (3.2, DEADP, dict(B=(2, 0, 0), W=(0, 0, 0), C=(0, 0, 0), N=(-4, 0, 0), H=(-22, 36, 0), root=(88, 0, 0), R=(0, 4.9, 22), thigh_l=(18, 0, 8), thigh_r=(8, 0, -10), shin_l=(-54, 0, 0), shin_r=(-34, 0, 0), foot_l=(58, 0, 0), foot_r=(48, 0, 0), A=(-154, 0, 26), E=(-24, 0, 0), J=(18, 0, 0)))), hold=True, breath=0, twitch=0)
# ------------------------------------------------------------------------------------------------ voice and hunger
clip('howl', 3.6, K((0, STAND), (.6, LOW, dict(B=(34, 0, 0), H=(-10, 0, 0), R=(0, -7, 2))), (1.2, STAND, dict(B=(-12, 0, 0), C=(-12, 0, 0), N=(-24, 0, 0), H=(-50, 0, 0), J=(38, 0, 0), A=(16, 0, 34), s=1.2)), (2.7, STAND, dict(B=(-14, 0, 0), C=(-12, 0, 0), N=(-26, 0, 0), H=(-54, 0, 6), J=(44, 0, 0), A=(18, 0, 38), s=1.2)), (3.1, LOW, dict(J=(12, 0, 0))), (3.6, STAND)), breath=.4, contact=1.2)
clip('roar_ground', 2.2, K((0, LOW), (.4, CROUCH, dict(B=(30, 0, 0))), (.65, CROUCH, dict(B=(54, 0, 0), N=(-14, 0, 0), H=(-46, 0, 0), J=(46, 0, 0))), (1.5, CROUCH, dict(B=(56, 0, 0), N=(-12, 6, 0), H=(-46, 8, 4), J=(48, 0, 0))), (2.2, LOW)), breath=.3, contact=.65)
clip('laugh_shoulders', 2.4, K(*[(k * .2, STAND, dict(B=(14 + 3 * (k % 2), 0, 0), C=(14 + 5 * (k % 2), 0, 0), N=(18, 0, 0), H=(-26 - 8 * (k % 2), 0, 12), J=(16 + 8 * (k % 2), 0, 0), A=(-10, 0, 8 + 4 * (k % 2)))) for k in range(12)], (2.4, STAND)))
clip('whisper', 3.0, K((0, STAND), (.6, STAND, dict(B=(22, 0, 0), N=(18, 0, 0), H=(-34, 0, 14), J=(6, 0, 0), Gl=(2.5, 47, -13), c=.4)), *[(.9 + k * .3, STAND, dict(B=(22, 0, 0), N=(18, 0, 0), H=(-34, 0, 14 + k), J=(5 + 9 * (k % 2), 0, 0), Gl=(2.5, 47, -13), c=.4)) for k in range(6)], (3.0, STAND)), twitch=.3)
clip('jaw_unhinge', 2.0, K((0, STAND), (.8, STAND, dict(H=(-30, 0, 6), J=(34, 0, 0))), (1.0, STAND, dict(H=(-32, 0, 2), J=(52, 6, 0))), (1.5, STAND, dict(H=(-30, 0, 4), J=(54, -5, 0))), (1.62, STAND, dict(H=(-20, 0, 0), J=(0, 0, 0))), (2.0, STAND)))
clip('lick_claws', 3.0, K((0, STAND), (.7, STAND, dict(Gr=(2, 45, -15), H=(-10, -8, -10), J=(16, 0, 0), T=(-14, 0, 0), cr=.3)), (1.3, STAND, dict(Gr=(2, 48, -14), H=(-26, -8, -12), J=(18, 0, 0), T=(-22, 0, 0), cr=.3)), (1.9, STAND, dict(Gr=(2, 45, -15), H=(-8, -8, -10), J=(16, 0, 0), T=(-14, 0, 0), cr=.3)), (3.0, STAND)))
FE = dict(G=(4, 4, -15), B=(54, 0, 0), c=.6)
clip('feed_tear', 3.0, K((0, CROUCH, FE, dict(N=(36, 0, 0), H=(-6, 0, 0), J=(24, 0, 0))), (.4, CROUCH, FE, dict(N=(40, 0, 0), H=(-4, 0, 0), J=(4, 0, 0))), (.9, CROUCH, FE, dict(N=(2, 14, 0), H=(-26, 16, 18), J=(3, 0, 0), B=(46, 0, 0))), (1.05, CROUCH, FE, dict(N=(-8, -10, 0), H=(-40, -8, -8), J=(18, 0, 0), B=(42, 0, 0))), *[(1.3 + .25 * k, CROUCH, FE, dict(N=(-6, 0, 0), H=(-38, 0, 5 * (-1) ** k), J=(16 if k % 2 else 3, 0, 0), B=(43, 0, 0))) for k in range(5)], (3, CROUCH, FE, dict(N=(36, 0, 0), H=(-6, 0, 0), J=(24, 0, 0)))), loop=True)
clip('feed_alert', 2.0, K((0, CROUCH, FE, dict(N=(30, 0, 0))), (.18, CROUCH, FE, dict(N=(-16, 20, 0), H=(-40, 26, 0), J=(3, 0, 0))), (1.4, CROUCH, FE, dict(N=(-16, 22, 0), H=(-40, 28, 12), J=(8, 0, 0))), (2, CROUCH, FE, dict(N=(30, 0, 0)))), twitch=.1, breath=.3)
clip('shake_off', 1.5, K((0, STAND), *[(.2 + .13 * k, LOW, dict(B=(26, 0, 7 * (-1) ** k), C=(10, 14 * (-1) ** k, 0), N=(6, -16 * (-1) ** k, 0), H=(-26, -18 * (-1) ** k, 12 * (-1) ** k), A=(-20, 0, 24))) for k in range(7)], (1.5, STAND)), spring=1.5)
clip('stretch', 3.4, K((0, STAND), (1.2, STAND, dict(B=(-10, 0, 0), C=(-14, 0, 8), N=(-6, 0, 0), H=(-24, 0, 24), A=(20, 0, 58), E=(-14, 0, 0), s=1.4, c=-.2)), (2.0, STAND, dict(B=(-10, 0, 0), C=(-14, 0, -8), N=(-6, 0, 0), H=(-24, 0, -26), A=(20, 0, 62), E=(-10, 0, 0), s=1.5, c=-.2)), (3.4, STAND)))
clip('bait_wave', 2.2, K((0, STAND, dict(Gr=(4, 47, -9), s=.5)), (.55, STAND, dict(Gr=(8.5, 48, -8), s=.7, Pr=(0, 0, -16))), (1.1, STAND, dict(Gr=(4, 47, -9), s=.5, Pr=(0, 0, 16))), (1.65, STAND, dict(Gr=(8.5, 48, -8), s=.7, Pr=(0, 0, -16))), (2.2, STAND, dict(Gr=(4, 47, -9), s=.5))), loop=True, twitch=0)
clip('trap_inspect', 2.6, K((0, STAND), (.6, LOW, dict(N=(24, 0, 0), H=(-6, 0, 0))), (1.2, LOW, dict(N=(26, 0, 0), H=(-2, 0, 22), Gr=(4, 6, -20), s=1)), (1.7, LOW, dict(N=(24, 0, 0), H=(-6, 0, 22), Gr=(5, 12, -15))), (2.6, STAND)))

# ================================================================================================ solver
LIMB = {}
for s in 'lr': LIMB['F' + s] = (['root', 'thigh_' + s, 'shin_' + s, 'foot_' + s], PIV['hoof_' + s]); LIMB['G' + s] = (['root', 'body', 'waist', 'chest', 'arm_' + s, 'fore_' + s, 'hand_' + s], np.array([PIV['hand_' + s][0], 15.6, -.2]))


def Rj(v): return rot(v)        # v in file (JSON) convention


def chain(names, pose, rp, tip=None):
    """world rotation and position of a tip along a chain; root may be displaced by rp"""
    R = np.eye(3); o = np.zeros(3); prev = np.zeros(3)
    for n in names:
        p = PIV[n]; o = o + R @ (p - prev)
        if n == 'root': o = o + rp
        R = R @ Rj(pose.get(n, (0, 0, 0))); prev = p
    return R, (o + R @ (tip - prev)) if tip is not None else o


def euler(R, near):
    b = -math.asin(max(-1, min(1, R[2, 0]))); a = math.atan2(R[2, 1], R[2, 2]); g = math.atan2(R[1, 0], R[0, 0]); best = None
    for q in ((-a, b, -g), (-a - math.pi, math.pi - b, -g - math.pi)):
        v = np.degrees(q); v = v - 360 * np.round((v - near) / 360); d = np.abs(v - near).sum()
        if best is None or d < best[0]: best = (d, v)
    return best[1]


def palm(v, w, g):
    """turn the palm from facing the body to facing down / forward, before the wrist bends"""
    return Rj((v[0], 0, 0)).T * 0 + Rj((0, 0, v[2])) @ Rj((v[0], 0, 0)) @ Rj((0, v[1] + 82 * g * w, 0))


HANDC = lambda s: ['root', 'body', 'waist', 'chest', 'arm_' + s, 'fore_' + s, 'hand_' + s]
def hands(F, N, new, gw=None):
    for s, g in (('l', 1), ('r', -1)):
        near = np.zeros(3); warm = None
        Z = np.zeros((N + 1, 3)); names = HANDC(s); tip = LIMB['G' + s][1]
        arm, fore, hand = (F.get(b + s, Z).copy() for b in ('arm_', 'fore_', 'hand_')); rp = F.get('@root', Z)
        for i in range(N + 1):
            P = {b: F[b][i] for b in names if b in F}; P['arm_' + s], P['fore_' + s], P['hand_' + s] = arm[i], fore[i], hand[i]
            _, p = chain(names, P, rp[i], tip); w = gw[s][i] if gw else 0.; w = max(w, min(1, max(0, (6.5 - p[1]) / 3.))) if abs(P.get('root', Z[0])[2]) + abs(P.get('root', Z[0])[0]) < 30 else w
            if p[1] < 3.0 and abs(P.get('root', Z[0])[2]) + abs(P.get('root', Z[0])[0]) < 30:
                tgt = np.array([p[0], 3.0, p[2]]); q0 = np.array([arm[i][0], arm[i][2], fore[i][0]])
                def r_(q): P['arm_' + s] = (q[0], arm[i][1], q[1]); P['fore_' + s] = (q[2], fore[i][1], fore[i][2]); _, c = chain(names, P, rp[i], tip); return np.concatenate([[(c[1] - tgt[1]) * 3, (c[0] - tgt[0]) * .3, (c[2] - tgt[2]) * .3], (q - q0) * .01, [max(0, q[2]) * .3]])
                q = least_squares(r_, q0, method='lm', max_nfev=40).x; arm[i][0], arm[i][2], fore[i][0] = q
            v = euler(palm(hand[i], w, g), near if i else hand[i]); hand[i] = v; near = v
        F['arm_' + s], F['fore_' + s], F['hand_' + s] = arm, fore, hand


def dsl(v): return np.array([v[0], -v[1], -v[2]], float)


ALLK = None
def expand(p):
    """authoring pose -> {channel: vector}"""
    o = {}
    for a, b in ONE.items(): o[b] = dsl(p.get(a, (0, 0, 0)))
    for a, b in TWO.items():
        v = p.get(a) or (0, 0, 0)
        for s, g in (('l', 1), ('r', -1)):
            q = p.get(a + s); o[f'{b}_{s}'] = dsl(q) if q is not None else dsl((v[0], v[1] * g, v[2] * g))
    o['root'] = dsl(p.get('root', (0, 0, 0))); o['@root'] = np.array(p.get('R', (0, 0, 0)), float)
    free = p.get('free', 0); o['free'] = np.array([free], float)
    for s, g in (('l', 1), ('r', -1)):
        f = p.get('F' + s, p.get('F') or (0, 0, 0, 0)); o['F' + s] = np.array([f[0] * g, *f[1:]], float)
        h = p.get('G' + s, p.get('G')); o['G' + s] = np.array([h[0] * g, h[1], h[2], 1.] if h else [0, 0, 0, 0.], float)
        o['c' + s] = np.array([p.get('c' + s, p.get('c', 0))], float)
        for b in ('thigh', 'shin', 'foot'): o[f'{b}_{s}'] = dsl(p.get(f'{b}_{s}', dict(thigh=(-6, 0, g), shin=(10, 0, 0), foot=(-4, 0, 0))[b]))
    o['s'] = np.array([p.get('s', 0)], float)
    for b in ('ear_l', 'ear_r'): o[b] = dsl(p.get(b, (0, 0, 0)))
    return o


def bake(name):
    c = CL[name]; L = c['length']; N = max(4, int(round(L / DT))); T = np.arange(N + 1) * L / N
    ks = sorted(c['keys'], key=lambda k: k[0]); ts = [k[0] for k in ks]; ex = [expand(k[1]) for k in ks]
    # a hand target present in one key only fades in from where the free arm already is
    for s in 'lr':
        for e in ex:
            if e['G' + s][3] == 0:
                R, w = chain(LIMB['G' + s][0], e, e['@root'], LIMB['G' + s][1]); e['G' + s][:3] = w
    ch = {}
    for k in ex[0]:
        V = np.array([e[k] for e in ex]); ch[k] = PchipInterpolator(ts, V, axis=0)(T) if len(ts) > 1 else np.repeat(V, N + 1, 0)
        if c['loop'] and len(ts) > 3:      # periodic slopes: no hitch where the loop closes
            tt = [t - L for t in ts[-3:-1]] + ts + [t + L for t in ts[1:3]]; VV = np.concatenate([V[-3:-1], V, V[1:3]]); ch[k] = PchipInterpolator(tt, VV, axis=0)(T)
    fr = [{k: v[i].copy() for k, v in ch.items()} for i in range(N + 1)]
    seed = sum(map(ord, name)); cyc = lambda n: max(1, round(n * L)) / L if c['loop'] else n
    for i, (t, f) in enumerate(zip(T, fr)):
        b = math.sin(TAU * cyc(c['rate']) * t) * c['breath']; f['chest'][0] -= 1.8 * b; f['waist'][0] += .8 * b; f['neck'][0] += 1. * b; f['breath'] = b
    # legs and arms
    warm = {}
    for i, f in enumerate(fr):
        for s, g in (('l', 1), ('r', -1)):
            w = 1 - f['free'][0]
            if w > .01:
                tgt = PIV['hoof_' + s] + f['F' + s][:3]; pitch = f['F' + s][3]; tgt = tgt + np.array([0, 2.4 * (1 - math.cos(math.radians(pitch))) + max(0, 2.6 * math.sin(math.radians(pitch))), 0]) * (abs(pitch) < 50)
                names, tip = LIMB['F' + s]; base = np.array([f['thigh_' + s][0], f['thigh_' + s][2], f['shin_' + s][0], f['foot_' + s][0]])
                def res(q):
                    P = {'root': f['root'], 'thigh_' + s: (q[0], 0, q[1]), 'shin_' + s: (q[2], 0, 0), 'foot_' + s: (q[3], 0, 0)}
                    _, p = chain(names, P, f['@root'], tip); return np.concatenate([(p - tgt) * 3, [(q[0] + q[2] + q[3]) * .012, (q[2] - 10) * .003, (q[1]) * .01, min(0, q[2] + 24) * .3, max(0, q[3] - 40) * .1]])
                r = least_squares(res, warm.get('F' + s, base), method='lm', max_nfev=60).x; warm['F' + s] = r
                f['thigh_' + s] = f['thigh_' + s] * (1 - w) + w * np.array([r[0], 0, r[1]]); f['shin_' + s] = f['shin_' + s] * (1 - w) + w * np.array([r[2], 0, 0]); f['foot_' + s] = f['foot_' + s] * (1 - w) + w * np.array([r[3], 0, 0])
                f['hoof_' + s] = np.array([pitch - (r[0] + r[2] + r[3]) - f['root'][0], 0, -r[1] - f['root'][2]]) * w
            else: f['hoof_' + s] = np.zeros(3)
            w = f['G' + s][3]
            if w <= .01 and 'A' + s in warm: warm['A' + s] = f['arm_' + s] = euler(Rj(f['arm_' + s]), warm['A' + s])
            if w > .01:
                names, tip = LIMB['G' + s]; tgt = f['G' + s][:3]; a0, e0 = f['arm_' + s], f['fore_' + s]; fx = {k: f[k] for k in ('root', 'body', 'waist', 'chest', 'hand_' + s)}
                pole = np.array([min(a0[0], -20), a0[1], a0[2], min(e0[0], -18)])
                def resa(q):
                    P = dict(fx); P['arm_' + s] = q[:3]; P['fore_' + s] = (q[3], 0, 0); _, p = chain(names, P, f['@root'], tip); _, el = chain(names[:-2], P, f['@root'], PIV['fore_' + s])
                    wall = (max(0, tgt[2] + 3.2 - el[2]) * .5, max(0, 7.2 - el[0] * g) * .25) if tgt[1] > 17 and tgt[2] < -8 else (0, 0)
                    return np.concatenate([(p - tgt) * 2.5, (q - pole) * (.003, .006, .006, .002), wall, [max(0, q[3] + 4) * .3, min(0, q[3] + 135) * .5], (q - warm['G' + s]) * .02 if 'G' + s in warm else np.zeros(4)])
                r = least_squares(resa, warm.get('G' + s, pole), method='lm', max_nfev=80).x; r = np.concatenate([euler(Rj(r[:3]), warm['G' + s][:3] if 'G' + s in warm else a0), [r[3] - 360 * round((r[3] + 60) / 360)]]); warm['G' + s] = r
                Q = Rotation.from_matrix([Rj(a0), Rj(r[:3])]); m_ = Slerp([0, 1], Q)(min(1, w)).as_matrix(); out_ = euler(m_, warm.get('A' + s, a0)); warm['A' + s] = out_; f['arm_' + s] = out_; f['fore_' + s] = e0 * (1 - w) + np.array([r[3], 0, 0]) * w
    F = {b: np.array([f[b] for f in fr]) for b in fr[0] if b in PIV}
    F['@root'] = np.array([f['@root'] for f in fr])
    for s, g in (('l', 1), ('r', -1)):
        cu = np.array([f['c' + s][0] for f in fr]); sp = np.array([f['s'][0] for f in fr])
        for k in range(4):
            tap = np.zeros(N + 1)
            for j, tt in enumerate(c.get('tap', [])):
                if j % 4 == 3 - k and s == 'r': tap += np.exp(-((T - tt) / .045) ** 2) - .6 * np.exp(-((T - tt + .09) / .05) ** 2)
            F[f'fing{k}_{s}'] = np.stack([-sp * (k - 1.5) * 9 - cu * 25 + tap * 26, 0 * T, g * cu * 55], 1)
        F[f'thumb_{s}'] = np.stack([-cu * 30, 0 * T, g * (cu * 35 - sp * 25)], 1)
    return finish(name, F, L, N, c['loop'], c['hold'], c['twitch'], c['breath'], c['rate'], c['spring'], new=True, GW={s: np.array([f['G' + s][3] for f in fr]) for s in 'lr'})


def spring(X, dt, hz, damp, loop):
    """second-order follow-through of a channel"""
    w = TAU * hz; y = X[0].copy(); v = np.zeros_like(y); out = np.empty_like(X); sub = 6
    for rep in range(3 if loop else 1):
        for i in range(len(X)):
            for _ in range(sub): a = w * w * (X[i] - y) - 2 * damp * w * v; v = v + a * dt / sub; y = y + v * dt / sub
            out[i] = y
    if loop: out[-1] = out[0]
    return out


def noise(T, L, loop, sd, k=1.):
    if loop: a = T / L * TAU; n = max(1, round(L * .5 * k)); return np.sin(a * n + sd) * .6 + np.sin(a * (2 * n + 1) + sd * 2.3) * .3 + np.sin(a * (3 * n + 1) + sd * 4.1) * .1
    return np.sin(T * 1.7 * k + sd * 3.1) * .5 + np.sin(T * 2.9 * k + sd * 1.3) * .3 + np.sin(T * 5.3 * k + sd * 7.7) * .2


def delay(X, T, L, d, loop):
    q = T - d; q = np.mod(q, L) if loop else np.maximum(q, 0)
    return np.stack([np.interp(q, T, X[:, i]) for i in range(X.shape[1])], 1)


def finish(name, F, L, N, loop, hold, tw, breath, rate, spr, new=False, GW=None):
    T = np.arange(N + 1) * L / N; dt = L / N; Z = np.zeros((N + 1, 3)); sd = (sum(map(ord, name)) % 97) / 9.
    g_ = lambda b: F.get(b, Z)
    env = np.ones(N + 1)
    if new and spr:
        for b, hz, d in (('neck', 5., .62), ('head', 4.2, .55), ('jaw', 7., .55), ('fore_l', 6., .6), ('fore_r', 6., .6), ('hand_l', 4.6, .5), ('hand_r', 4.6, .5)):
            if b.startswith(('fore', 'hand')) and any('G' in k and (k == 'G' or k[1] == b[-1]) for _, p in CL[name]['keys'] for k in p if k[0] == 'G' and p[k]): continue
            F[b] = F[b] + (spring(F[b], dt, hz, d, loop) - F[b]) * min(1, spr)
    hands(F, N, new, GW)
    # fingers: four links that close from the knuckle outwards, little finger first, each with a life of its own
    for s, g in (('l', 1), ('r', -1)):
        for k in range(4):
            f = g_(f'fing{k}_{s}').copy()
            if new and tw: f[:, 2] += g * tw * (3.2 * noise(T, L, loop, k * 3 + g + sd, 1.6)); f[:, 0] += tw * 1.6 * noise(T, L, loop, k * 5 + sd, 1.1)
            f = delay(f, T, L, .016 * k, loop); curl = f[:, 2:3] * (0, 0, 1)
            F[f'fing{k}_{s}'] = np.stack([f[:, 0], f[:, 1], f[:, 2] * .52], 1)
            for j, (q, d) in enumerate(((.46, .03), (.40, .055), (.24, .08))): F[f'fing{k}{"bcd"[j]}_{s}'] = delay(curl, T, L, d, loop) * q
        f = g_(f'thumb_{s}'); F[f'thumb_{s}'] = f * (.8, 1, .6)
        for j, q in enumerate((.35, .3)): F[f'thumb{"bc"[j]}_{s}'] = delay(f * (0, 0, q), T, L, .03 * (j + 1), loop)
    for s, g in (('l', 1), ('r', -1)):
        nm = HANDC(s) + [f'fing1_{s}', f'fing1b_{s}', f'fing1c_{s}', f'fing1d_{s}']; tipd = np.array([6.0 * g, 7.4, -3.5]); need = np.zeros(N + 1); rp = F.get('@root', Z)
        for i in range(N + 1):
            P = {b: F[b][i] for b in nm if b in F}; h0 = P['hand_' + s]; Rh = Rj(h0)
            for dp in range(0, 121, 8):
                P['hand_' + s] = euler(Rj((-dp, 0, 0)) @ Rh, h0); _, q = chain(nm, P, rp[i], tipd)
                if q[1] > .3: break
            else: dp = 0
            need[i] = dp
        if need.any():
            pad = np.concatenate([need[-3:-1], need, need[1:3]]) if loop else np.pad(need, 2, mode='edge'); mx = np.max([pad[k:k + N + 1] for k in range(5)], 0); pad = np.concatenate([mx[-3:-1], mx, mx[1:3]]) if loop else np.pad(mx, 2, mode='edge')
            need = sum(pad[k:k + N + 1] * w for k, w in enumerate((.1, .2, .4, .2, .1))); H = F['hand_' + s]; near = H[0]
            for i in range(N + 1): near = H[i] = euler(Rj((-need[i], 0, 0)) @ Rj(H[i]), near)
    # the head's own motion drags antlers, ears, tongue; the jaw's opening lifts the muzzle and stretches saliva
    head = sum(g_(b) for b in ('root', 'body', 'waist', 'chest', 'neck', 'head')); lag = spring(head, dt, 3.1, .35, loop) - head; lag = np.clip(lag, -14, 14)
    for s, g in (('l', 1), ('r', -1)):
        F['antler_' + s] = g_('antler_' + s) + lag * (.10, .08, .12); lag2 = np.clip(spring(head, dt, 2.2, .3, loop) - head, -26, 26)
        F['ear_' + s] = g_('ear_' + s) + lag2 * (.35, .3, .45) + np.stack([0 * T, 5 * np.maximum(0, noise(T, L, loop, sd + g, 2.)) ** 3, 0 * T], 1)
    jaw = g_('jaw'); jw = jaw[:, 0]; F['jaw'] = jaw + np.stack([0 * T, np.clip(lag[:, 1], -9, 9) * .22, np.clip(lag[:, 2], -9, 9) * .2], 1)
    F['snout'] = np.stack([-np.clip(jw - 9, 0, 40) * .17 + .5 * noise(T, L, loop, sd + 4, 1.4), 0 * T, .5 * noise(T, L, loop, sd + 6, .8)], 1)
    F['tongue'] = g_('tongue') + np.stack([-np.clip(jw, 0, 50) * .16 + 2.2 * noise(T, L, loop, sd + 1, 2.2), 3.5 * noise(T, L, loop, sd + 2, 1.5) + lag[:, 1] * .3, 0 * T], 1); F['tongue_tip'] = g_('tongue_tip') + delay(F['tongue'] - g_('tongue'), T, L, .08, loop) * 1.5
    # strands hang by gravity against the head's pitch, swing with it, stretch and thin as the mouth opens
    hang = -np.clip(head[:, 0:1] + F['snout'][:, 0:1], -80, 80); st = np.clip(jw, 0, 50); SC = {}
    for k in range(4):
        F[f'strand{k}'] = np.concatenate([hang, 0 * hang, -np.clip(head[:, 2:3], -40, 40)], 1) + lag2 * (.8, 0, .8) + np.stack([3 * noise(T, L, loop, sd + k, 1.7), 0 * T, 3 * noise(T, L, loop, sd + k + 3, 1.3)], 1)
        y = np.clip(.35 + st * (.055 + .012 * k), .3, 2.6); SC[f'strand{k}'] = np.stack([1.25 - .24 * y, y, 1.25 - .24 * y], 1)
    # ribs, shoulder blades, hooves, muscles
    chest = g_('chest'); br = np.sin(TAU * (max(1, round(rate * L)) / L if loop else rate) * T) * breath
    for s, g in (('l', 1), ('r', -1)):
        arm, fore, th, sh = g_('arm_' + s), g_('fore_' + s), g_('thigh_' + s), g_('shin_' + s)
        F['ribs_' + s] = np.stack([-1.2 * br, 0 * T, -g * 2.4 * br], 1); F['scap_' + s] = g_('scap_' + s) + np.stack([0 * T, 0 * T, np.clip(arm[:, 0], -120, 60) * .085 * g + arm[:, 2] * .1], 1)
        flex = np.clip(-fore[:, 0] / 95, 0, 1) + .25 * np.clip(-arm[:, 0] / 120, 0, 1); SC['bicep_' + s] = np.stack([1 + .16 * flex, 1 - .05 * flex, 1 + .24 * flex], 1)
        tens = np.clip(np.abs(np.gradient(sh[:, 0], dt)) / 260, 0, 1) * .6 + np.clip(sh[:, 0] / 100, 0, 1) * .5; SC['quad_' + s] = np.stack([1 + .10 * tens, 1 - .03 * tens, 1 + .15 * tens], 1); SC['calf_' + s] = np.stack([1 + .08 * tens, 1 + 0 * T, 1 + .12 * tens], 1)
        cu = np.clip(np.abs(F[f'fing1_{s}'][:, 2]) / 30, 0, 1); SC['cord_' + s] = np.stack([1 + .07 * cu, 1 + 0 * T, 1 + .1 * cu], 1); F['cord_' + s] = np.stack([0 * T, 0 * T, 0 * T], 1)
        if not new:      # 2.1 legs had no hoof joint: let it stay flat on the ground while the leg passes over it
            _, sole = zip(*[chain(['root', 'thigh_' + s, 'shin_' + s, 'foot_' + s], {b: F[b][i] for b in ('root', 'thigh_' + s, 'shin_' + s, 'foot_' + s) if b in F}, F['@root'][i] if '@root' in F else np.zeros(3), PIV['hoof_' + s]) for i in range(N + 1)])
            hy = np.array(sole)[:, 1]; low = np.clip(1 - (hy - 3.0) / 2.6, 0, 1); tot = th[:, 0] + sh[:, 0] + g_('foot_' + s)[:, 0] + g_('root')[:, 0]
            F['hoof_' + s] = np.stack([np.clip(-tot * low + (1 - low) * 12, -50, 50), 0 * T, 0 * T], 1)
    e = [np.sign(np.sin(TAU * (max(1, round(a * L)) / L if loop else a) * T + sd + k)) * (np.abs(noise(T, L, loop, sd + k, 1.9)) > .35) for k, a in enumerate((.41, .23))]
    for s in 'lr': F['eye_' + s] = np.stack([3.5 * e[1], 7 * e[0], 0 * T], 1) * (0.3 if tw < .3 else 1)
    if name in ('play_dead', 'dead_rise', 'death_forward', 'hang_drop'):      # no hoof goes through the floor while the body goes over
        low = np.zeros(N + 1); rp = F.get('@root', Z)
        for s, g in (('l', 1), ('r', -1)):
            nm = ['root', 'thigh_' + s, 'shin_' + s, 'foot_' + s, 'hoof_' + s]
            for i in range(N + 1):
                for z in (-3.2, -.5, 1.4): low[i] = max(low[i], -chain(nm, {b: F[b][i] for b in nm if b in F}, rp[i], np.array([3.0 * g, 0, z]))[1][1] if z == -.5 or low[i] > .05 else 0)
        if low.max() > .05:
            mx = np.max([np.pad(low, 2, mode='edge')[k:k + N + 1] for k in range(5)], 0) * (low.max() > .05); q = np.pad(mx, 2, mode='edge'); mx = sum(q[k:k + N + 1] * w for k, w in enumerate((.1, .2, .4, .2, .1)))
            F['@root'] = rp + np.stack([0 * T, mx, 0 * T], 1)
    bones = {}
    def rdp(V, tol):
        keep = np.zeros(len(V), bool); keep[[0, -1]] = True; stack = [(0, len(V) - 1)]
        while stack:
            a, b = stack.pop()
            if b - a < 2: continue
            u = (np.arange(a + 1, b) - a)[:, None] / (b - a); er = np.abs(V[a + 1:b] - (V[a] + (V[b] - V[a]) * u)).max(1); m = er.argmax()
            if er[m] > tol: keep[a + 1 + m] = True; stack += [(a, a + 1 + m), (a + 1 + m, b)]
        return np.nonzero(keep)[0]
    def put(b, kind, V, tol, nd):
        if loop: V = V.copy(); V[-1] = V[0]
        k = rdp(V, tol); fmt = lambda v: [round(float(x), nd) + 0. for x in v]
        bones.setdefault(b, {})[kind] = fmt(V[0]) if len(k) == 2 and np.abs(V[0] - V[-1]).max() < tol else {f'{T[i]:.3f}': fmt(V[i]) for i in k}
    for b in PIV:
        if b.endswith('_x') or b in ('cord_l', 'cord_r', 'bicep_l', 'bicep_r', 'quad_l', 'quad_r', 'calf_l', 'calf_r'): continue
        V = F.get(b); fine = b.startswith(('strand', 'ear', 'antler', 'drool', 'droplet', 'eye', 'fing', 'thumb', 'tongue')); put(b, 'rotation', V if V is not None else Z, .9 if fine else .22, 1 if fine else 2)
    for b in [k for k in F if k[0] == '@']: put(b[1:], 'position', F[b], .03, 3)
    if '@root' not in F: put('root', 'position', Z, .03, 3)
    for b, V in SC.items(): put(b, 'scale', V, .02, 3)
    for b, V in F.get('scales', {}).items(): put(b, 'scale', V, .008, 3)
    a = {'animation_length': round(L, 3), 'bones': bones}
    if loop: a['loop'] = True
    elif hold: a['loop'] = 'hold_on_last_frame'
    return name, a


OLD = None
def old(name):
    a = OLD[name]; L = a['animation_length']; N = max(4, int(round(L / DT))); T = np.arange(N + 1) * L / N; F = {}; S = {}
    def samp(c):
        if isinstance(c, list): return np.repeat(np.array([c], float), N + 1, 0)
        ks = sorted((float(k), v if isinstance(v, list) else v.get('post', v.get('vector'))) for k, v in c.items()); return np.stack([np.interp(T, [k for k, _ in ks], [v[i] for _, v in ks]) for i in range(3)], 1)
    for b, c in a['bones'].items():
        if b not in PIV: continue
        if 'rotation' in c: F[b] = samp(c['rotation'])
        if 'position' in c: F['@' + b] = samp(c['position'])
        if 'scale' in c: S[b] = samp(c['scale'])
    F['scales'] = S; lp = a.get('loop')
    return finish(name.split('.')[-1], F, L, N, lp is True, lp == 'hold_on_last_frame', 1., 1., .25, 0.)


def job(j): return old(j[1]) if j[0] else bake(j[1])


OLD = json.load(open(HERE + '/base21/wendigo.animation.json'))['animations']
if __name__ == '__main__':
    only = sys.argv[1:]; jobs = [(1, n) for n in OLD] + [(0, n) for n in CL]
    if only: jobs = [j for j in jobs if j[1].split('.')[-1] in only]
    with Pool(4) as p: res = dict(p.map(job, jobs, chunksize=2))
    out = {'format_version': '1.8.0', 'animations': json.load(open(OUT))['animations'] if only else {}}
    for n, a in res.items(): out['animations']['animation.wendigo.' + n] = a
    json.dump(out, open(OUT, 'w'), separators=(',', ':'))
    json.dump({n: dict(length=c['length'], contact=c['contact'], speed=round(c.get('speed', 0), 4), loop=c['loop'], hold=c['hold']) for n, c in CL.items()}, open(HERE + '/anims3.json', 'w'), indent=0)
    print(len(out['animations']), 'clips (', len(CL), 'new )', os.path.getsize(OUT) // 1024, 'KB')
