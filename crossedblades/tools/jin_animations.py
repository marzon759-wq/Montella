"""Jin Mu-Won (forms 60, 61, 62). Three ways to use one sword:
60 Snow Flower: the blade leaves the scabbard, passes, and is back at the hip; long low steps, one line, no second thought.
61 Northern Wall: both hands on the hilt, feet in the earth; takes the blow on the blade and gives it back with the hips.
62 Ten Thousand Shadows: never upright, never twice from the same side; turns, falls, rolls and cuts out of the turn.
Every clip is one movement: a cut begins where the last one ended, and every clip comes home to the idle stance.
usage: jin_animations.py            writes the three animation files (clip lengths and contact ticks belong to the server)"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import jin_engine as J
src = open(os.path.join(HERE, 'combat_animations.py')).read()
M = {'__file__': os.path.join(HERE, 'combat_animations.py'), '__name__': 'moves'}
exec(compile(src[:src.index('from combat_forms import build')], 'combat_animations', 'exec'), M)
DIR = os.path.join(HERE, '../src/main/resources/assets/denji/animations/jin%d.animation.json')
D = dict; P = J.pose; KIND = M['KIND']; blow, Style, flip, V = M['blow'], M['Style'], M['flip'], M['V']
M['clip'] = lambda name, length, out, wrap=None, air=False, shake=0, flap=.8: J.clip(name, length, out, wrap=wrap, air=False, shake=shake, flap=flap, two=NOW['two'])
NOW = D(two=False)
# his point never goes into the ground by accident
for k, a in (('O', 46), ('SO', 48), ('R', 60)): KIND[k] = (KIND[k][0], KIND[k][1], D(KIND[k][2], sw=(a, KIND[k][2]['sw'][1], 0)))
M['LEN'].update(wave=18, cross=22, flurry=24, burst=24, grip=14, signature=24, ultimate=40, dash=14, lunge=14, smash=22)
LEN = M['LEN']

# the hand that rests on the scabbard
HOLD = D(la=(6, 34, -6), lf=(-62, 0, 0))
# steps: a long low one forward, right or left foot leading; and gathered under him
LUNGE = D(rl=(34, 0, -8), rs=16, ll=(-62, 0, 8), ls=62, hipP=(0, 0, -5.4))
STEP = flip(LUNGE)
GATHER = D(rl=(-44, 0, -10), rs=84, ll=(-6, 0, 12), ls=58, hipP=(0, 0, 1.4))
LOW = D(rl=(-58, 0, -16), rs=104, ll=(18, 0, 18), ls=56, hipP=(0, 0, .6))
KNEE = D(rl=(20, 0, -8), rs=88, ll=(-84, 0, 12), ls=92, hipP=(0, 0, -2))
WIDE = D(rl=(-24, 0, -30), rs=42, ll=(-24, 0, 30), ls=42, hipP=(0, 0, 0))

# the blade in its scabbard, the thumb against the guard
def sheathed(b, h=0, **leg):
    return P(D(leg or LOW, body=b, head=(-b[0] * .7, -b[1] * .9 + h, 0), ra=(-20, 58, 20), rf=(-80, 0, 0), **HOLD), hand=(-1.6, 15.6, 5.2), aim=(-.42, -.42, -.9), left=(-3.6, 15.2, 2.6))
IAI = sheathed((26, 44, 0)); COIL = sheathed((38, 56, 4)); UPRIGHT = sheathed((4, 12, 0), rl=(-6, 0, -6), rs=12, ll=(2, 0, 7), ls=12)
# the draw: at the moment of contact, and what is left of it
CUT = D(LUNGE, body=(20, 6, 0), head=(-10, -4, 0), ra=(-90, -6, -8), rf=-3, sw=(82, 0, 0), la=(26, 30, 26), lf=-34)
OUT = D(LUNGE, body=(12, -52, 0), head=(-4, 48, 0), ra=(-82, -52, -58), rf=-4, sw=(84, 24, 0), la=(40, 26, 34), lf=-30)


def idle(n):
    b = json.load(open(DIR % n))['animations']['animation.jin.idle']['bones']; first = lambda k: next(iter(k.values())) if isinstance(k, dict) else k
    r = D(hipR='hips', body='body', head='head', rl='rightLeg', rs='rightShin', rfoot='rightFoot', ll='leftLeg', ls='leftShin', lfoot='leftFoot', ra='rightArm', rf='rightForearm', la='leftArm', lf='leftForearm', sw='sword')
    p = {c: tuple(first(b[x]['rotation'])) for c, x in r.items()}; p['hipP'] = tuple(first(b['hips']['position'])); p['root'] = (0, 0, 0); return p


def go(name, length, keys, wrap=None, **kw):
    """a movement of its own; it starts and ends in the stance unless the keys say something else"""
    g = NOW['idle']; ks = [(t, D(k)) for t, k in keys]
    if ks[0][0] > 0: ks.insert(0, (0, D(g)))
    if ks[-1][0] < length: ks.append((length, D(g, root=V(ks[-1][1].get('root', (0, 0, 0)))) if wrap else D(g)))
    for _, k in ks:
        k.setdefault('hipR', (0, 0, 0)); k.setdefault('root', (0, 0, 0))
        k.pop('rfoot', None) if k is not ks[0][1] else None
        k.pop('lfoot', None) if k is not ks[0][1] else None
    for k in (ks[0][1],): k.pop('rfoot', None); k.pop('lfoot', None)
    J.clip(name, length, ks, wrap=wrap, **D(D(flap=1., two=NOW['two']), **kw))


def fight(style, moves, starts):
    for n, h in moves.items():
        g = {k: v for k, v in NOW['idle'].items() if k not in ('rfoot', 'lfoot')}
        blow(n, LEN[n], style, h, start=starts.get(n, g), end=g)


def follow(style, kind, left):
    """where a blow leaves him: the next one starts there"""
    m = kind.startswith('-'); k = kind.lstrip('-'); w, h, f = KIND[k]; h2 = {**w, **h}; f2 = {**h2, **f}
    if m: h2, f2 = flip(h2), flip(f2)
    q = style.pose(f2, 'f', left != m, h2); q.setdefault('hipR', (0, 0, 0)); q['root'] = (0, 0, 0); return q


def turn(p, y, x=0, **kw): return D(p, root=(x, y, 0), **kw)


# ================================================================== shared by the grand finisher: small, exact, slow only when it is over
def scenes(n):
    calm = D(rl=(-6, 0, -6), rs=12, ll=(2, 0, 7), ls=12, hipP=(0, 0, 0))
    go('j_iai', 20, [(0, IAI), (8, COIL), (20, D(COIL, body=(42, 60, 4)))], flap=1.3)
    go('j_draw', 14, [(0, COIL), (1.5, D(COIL, **LUNGE)), (3, CUT), (5, OUT), (14, D(OUT, body=(10, -60, 0)))], flap=1.6)
    RUN = D(LUNGE, body=(48, 26, 0), head=(-40, -20, 0), la=(30, 10, 30), lf=-50)
    trail = P(D(RUN, ra=(40, 10, -30), rf=-20), aim=(.35, -.12, -1))
    go('j_dash', 12, [(0, trail), (3, D(trail, **STEP)), (6, trail), (9, D(trail, **STEP)), (12, trail)], flap=1.8, loop=True)
    back = D(calm, body=(4, -8, 0), head=(6, 0, 0), la=(6, 8, 12), lf=-26)
    go('j_after', 30, [(0, D(OUT)), (6, P(D(back, ra=(-30, 20, 10), rf=-60), hand=(4, 20, 6), aim=(1, -.1, .3))), (9, P(D(back, ra=(10, -20, -20), rf=-20), hand=(8, 14, 2), aim=(.9, -.6, .3))),
                       (18, P(D(back), hand=(1, 18, 7), aim=(-.5, .2, -.9), left=(-3.6, 16, 3.4))), (26, UPRIGHT), (30, UPRIGHT)], flap=.7)
    UPW = D(GATHER, body=(44, -30, 0), head=(-30, 26, 0), la=(20, 0, 30), lf=-50)
    go('j_rise', 14, [(0, P(D(UPW), hand=(8, 11, -3), aim=(.5, -.4, -.8))), (3, D(LUNGE, body=(2, 10, 0), head=(-6, -10, 0), ra=(-84, 0, 0), rf=-3, sw=(82, 0, 0), la=(36, 0, 30), lf=-40, lift=1)),
                      (5, D(rl=(8, 0, -6), rs=30, ll=(-50, 0, 8), ls=80, body=(-26, 26, 8), head=(2, -24, 0), ra=(-168, 0, -10), rf=-10, sw=(66, 0, 0), la=(40, 0, 40), lf=-50, lift=5)),
                      (14, D(rl=(14, 0, -6), rs=36, ll=(-40, 0, 8), ls=70, body=(-20, 30, 6), head=(10, -26, 0), ra=(-176, 0, -10), rf=-16, sw=(50, 0, 0), la=(40, 0, 46), lf=-50, lift=6))], flap=1.6)
    SKY = P(D(rl=(20, 0, -8), rs=70, ll=(-30, 0, 10), ls=96, body=(-28, 0, 0), head=(34, 0, 0), lift=4, grip=1), hand=(.6, 40, -3), aim=(0, .3, -1))
    DOWN = P(D(rl=(-40, 0, -14), rs=60, ll=(20, 0, 14), ls=60, body=(46, 0, 0), head=(-20, 0, 0), lift=1, grip=1), hand=(.4, 13, 15), aim=(0, -.3, 1))
    go('j_fall', 18, [(0, SKY), (8, D(SKY, body=(-34, 0, 0))), (10.5, DOWN), (12, D(DOWN, **KNEE, body=(52, 0, 0), lift=0)), (18, D(DOWN, **KNEE, body=(48, 0, 0), lift=0))], flap=1.8)
    WALL = P(D(WIDE, body=(10, 0, 0), head=(-8, 0, 0)), hand=(5.5, 23, 11), aim=(-1, .06, 0), left=(-7, 23, 11))
    go('j_wall', 16, [(0, P(D(GATHER, body=(14, 20, 0), head=(-6, -18, 0)), hand=(6, 18, 7), aim=(-.7, .6, .3))), (3, WALL), (5, D(WALL, body=(4, 0, 0), hipP=(0, 0, 2.2))), (16, D(WALL, body=(8, 0, 0), hipP=(0, 0, 1)))], flap=1.4)
    SEAL = P(D(WIDE, body=(8, 0, 0), head=(10, 0, 0)), hand=(1.5, 27, 10), aim=(0, -1, .02), left=(-1.2, 30, 9))
    STAB = P(D(KNEE, body=(34, 0, 0), head=(-26, 0, 0), grip=1), hand=(1, 11, 9), aim=(0, -1, .1))
    go('j_seal', 28, [(0, UPRIGHT), (6, SEAL), (16, D(SEAL, body=(4, 0, 0), head=(14, 0, 0))), (18, STAB), (28, STAB)], flap=1.7, wind=8)
    PALM = D(LUNGE, body=(16, -50, 0), head=(-4, 44, 0), la=(-92, -8, 0), lf=-3)
    go('j_palm', 14, [(0, P(D(GATHER, body=(8, 40, 0), head=(-2, -34, 0), la=(10, 0, 20), lf=-120, ra=(30, 0, -30), rf=-40), aim=(.3, -.4, -1))), (4, P(D(PALM, ra=(36, 0, -30), rf=-40), aim=(.4, -.2, -1))),
                      (14, P(D(PALM, ra=(36, 0, -30), rf=-40, body=(18, -54, 0)), aim=(.4, -.2, -1)))], flap=1.3)


# ================================================================== 60
def snow():
    NOW.update(two=False, idle=idle(60)); st = Style(1, .95, .95, flap=1.15, free=D(HOLD), hold=.42)
    chain = D(slash1='H', slash2='UL', slash3='-SP', slash4='T')
    f1, f2, f4 = follow(st, 'H', True), follow(st, 'UL', True), follow(st, 'T', True)
    fight(st, D(slash1=[(4, 'H')], slash2=[(4, 'UL')], slash3=[(7, 'SP')], slash4=[(5, 'T')], slash5=[(4, 'L'), (9, 'SP')], counter=[(3, 'UL'), (7, 'H')], smash=[(13, 'SO')], lunge=[(6, 'T')],
                flurry=[(4, 'H'), (7, 'UL'), (10, 'T'), (13, 'L'), (16, 'R'), (19, 'SP')]), D(slash2=f1, slash3=D(f2), slash4=follow(st, 'SP', True), slash5=f4))
    # Horizon: one draw, one line, and the blade goes home
    HOME = P(D(LUNGE, body=(12, -10, 0), head=(-6, 8, 0)), hand=(1, 17, 7.5), aim=(-.5, .1, -.9), left=(-3.6, 15.6, 3))
    go('wave', 18, [(4, IAI), (7.5, COIL), (9, CUT), (10.5, OUT), (13.5, D(OUT, body=(10, -58, 0))), (16.2, HOME)], flap=1.5)
    # Twin crescent: down through the left, back up through the right, on two steps
    go('cross', 22, [(3, P(D(GATHER, body=(-8, -48, 6), head=(0, 44, 0), **HOLD), hand=(7, 31, -3), aim=(.2, .6, -.8))), (7, D(LUNGE, body=(26, 16, 0), head=(-14, -12, 0), ra=(-80, 8, 2), rf=-4, sw=(82, 0, 0), la=(30, 20, 30), lf=-40)),
                     (8.5, D(LUNGE, body=(36, 52, -6), head=(-16, -46, 0), ra=(-34, 50, 22), rf=-14, sw=(80, -20, 0), la=(36, 20, 34), lf=-40)), (11, D(STEP, body=(38, 54, 0), head=(-18, -46, 0), ra=(-22, 58, 28), rf=-50, sw=(74, -30, 0), la=(30, 10, 30), lf=-50)),
                     (13, D(STEP, body=(8, 0, 0), head=(-4, 0, 0), ra=(-90, 0, -6), rf=-3, sw=(82, 0, 0), la=(30, 0, 34), lf=-40)), (15, D(STEP, body=(-18, -46, -8), head=(4, 42, 0), ra=(-160, -12, -56), rf=-10, sw=(70, 0, 0), la=(36, 0, 40), lf=-40)),
                     (18, D(STEP, body=(-12, -46, -6), head=(2, 42, 0), ra=(-150, -14, -58), rf=-14, sw=(70, 0, 0), la=(30, 0, 36), lf=-44))], flap=1.4)
    # Frost ring: three rounds on one foot, rising
    ring = D(rl=(-20, 0, -10), rs=40, ll=(-54, 0, 10), ls=84, hipP=(0, 0, 0), body=(14, -34, 0), head=(-6, 26, 0), ra=(-84, -30, -50), rf=-4, sw=(84, 10, 0), la=(-70, 40, 60), lf=-20)
    go('burst', 24, [(3, D(GATHER, body=(22, 54, 0), head=(-10, -40, 0), ra=(-50, 60, 24), rf=-70, sw=(74, -40, 0), la=(-20, 10, 50), lf=-40)), (6, turn(ring, -240)), (12, turn(ring, -600, lift=1.4)), (18, turn(D(ring, **WIDE), -960)), (20, turn(D(ring, **WIDE, body=(20, -40, 0)), -1080))], flap=1.7, wrap=20)
    # the pull: two fingers call him, the hilt answers
    go('grip', 14, [(2, P(D(GATHER, body=(6, 36, 0), head=(0, -32, 0), la=(-150, 10, 50), lf=-40, ra=(-20, 50, 20), rf=-70), aim=(-.4, -.4, -.8))), (5.5, P(D(LUNGE, body=(18, -34, 0), head=(-6, 30, 0), la=(-94, -8, 0), lf=-4, ra=(20, 0, -20), rf=-80), aim=(.3, -.3, -1))),
                    (8, D(IAI, la=(20, 20, 10), lf=(-110, 0, 0))), (9.6, COIL), (11, CUT), (12.4, OUT)], flap=1.3)
    go('dash', 14, [(1.5, IAI), (4, D(COIL, **LUNGE, body=(56, 40, 0), head=(-46, -34, 0))), (5.5, CUT), (7.5, D(OUT, body=(30, -46, 0), head=(-20, 40, 0))), (10.5, D(OUT, **STEP, body=(20, -40, 0)))], flap=1.9)
    # Quick draw: 10 is the draw; 16 falls behind him, and nobody has seen the step between
    TURN = turn(D(STEP, body=(18, 30, 0), head=(-6, -20, 0), ra=(-60, 60, 20), rf=-60, sw=(74, -40, 0), la=(20, 10, 40), lf=-40), -120)
    go('signature', 24, [(2.5, IAI), (8.5, COIL), (10, CUT), (11.5, OUT), (13.5, TURN), (16, turn(D(LUNGE, body=(20, -24, 0), head=(-8, 20, 0), ra=(-86, -20, -40), rf=-2, sw=(82, 0, 0), la=(30, 0, 40), lf=-30), -310)),
                         (17.5, turn(D(LUNGE, body=(16, -50, 0), head=(-6, 46, 0), ra=(-78, -46, -56), rf=-4, sw=(84, 14, 0), la=(36, 0, 40), lf=-30), -360)), (20, turn(HOME, -360)), (22, turn(UPRIGHT, -360))], flap=1.6, wrap=17.5)
    # Soul of the Meteor: the longest breath he has, the point lifted to the sky, and the star comes down
    STAR = P(D(GATHER, body=(-14, -18, 0), head=(-14, 14, 0), grip=1), hand=(3.4, 33, 3), aim=(.05, 1, -.22))
    HANG = P(D(rl=(14, 0, -8), rs=64, ll=(-40, 0, 10), ls=98, body=(-30, 0, 0), head=(26, 0, 0), lift=9, grip=1), hand=(.6, 40, -3), aim=(0, .35, -1))
    FELL = P(D(KNEE, body=(48, 0, 0), head=(-32, 0, 0), grip=1), hand=(.4, 11, 15), aim=(0, -.22, 1))
    go('ultimate', 40, [(3, IAI), (9, D(COIL, body=(44, 58, 4))), (14, STAR), (19, D(STAR, body=(-20, -20, 0))), (21.5, COIL), (23, D(CUT, body=(28, 10, 0))), (24.3, OUT), (26, HANG), (28, FELL), (34, D(FELL, body=(44, 0, 0))), (37.5, UPRIGHT)], flap=1.8, wind=6)
    scenes(60)


# ================================================================== 61
def wall():
    NOW.update(two=False, idle=idle(61)); st = Style(1.15, 1, 1.15, two=True, flap=.95, hold=.62); NOW['two'] = True
    f = lambda k: D(follow(st, k, True), grip=1)
    fight(st, D(slash1=[(4, 'R')], slash2=[(4, 'L')], slash3=[(7, 'O')], slash4=[(5, 'U')], slash5=[(9, 'SP')], counter=[(3, 'B'), (7, 'U')], lunge=[(6, 'T')],
                flurry=[(4, 'R'), (7, 'L'), (10, 'O'), (13, 'U'), (16, 'H'), (19, 'O')]), D(slash2=f('R'), slash3=f('L'), slash4=f('O'), slash5=f('U')))
    SKY = P(D(GATHER, body=(-24, 0, 0), head=(8, 0, 0), grip=1), hand=(.6, 39, -1), aim=(0, .5, -.9))
    EARTH = P(D(KNEE, body=(50, 0, 0), head=(-34, 0, 0), grip=1), hand=(.4, 10, 14), aim=(0, -.22, 1))
    HILT = P(D(KNEE, body=(36, 0, 0), head=(-24, 0, 0), grip=1), hand=(.8, 9, 11), aim=(0, -1, .1))
    BLOCK = P(D(WIDE, body=(12, 0, 0), head=(-10, 0, 0), grip=0), hand=(5.5, 23, 11), aim=(-1, .06, 0), left=(-7, 23, 11))
    LEAP = P(D(rl=(-60, 0, -8), rs=100, ll=(-30, 0, 10), ls=100, body=(-30, 0, 0), head=(24, 0, 0), lift=8, grip=1), hand=(.6, 40, -3), aim=(0, .35, -1))
    go('smash', 22, [(4, D(GATHER, body=(34, 0, 0), head=(-20, 0, 0), ra=(-50, 0, -6), rf=-60, sw=(60, 0, 0), grip=1)), (8, LEAP), (11.4, D(LEAP, body=(-36, 0, 0), lift=9)), (13, EARTH), (18, D(EARTH, body=(46, 0, 0)))], flap=1.4)
    # the wave runs along the ground: from behind the heel, up through everything
    go('wave', 18, [(5, P(D(GATHER, body=(40, -56, 0), head=(-26, 50, 0), grip=1), hand=(8, 10, -4), aim=(.3, -.35, -1))), (7.6, P(D(GATHER, body=(44, -62, 0), head=(-28, 54, 0), grip=1), hand=(8, 9, -5), aim=(.3, -.3, -1))),
                    (9, D(LUNGE, body=(16, 14, 0), head=(-10, -12, 0), ra=(-74, 6, 4), rf=-8, sw=(84, 0, 0), grip=1)), (11, D(LUNGE, body=(-22, 40, 8), head=(6, -36, 0), ra=(-170, 8, 0), rf=-16, sw=(62, 0, 0), grip=1)), (15, D(LUNGE, body=(-16, 38, 6), head=(4, -34, 0), ra=(-164, 8, 0), rf=-20, sw=(60, 0, 0), grip=1))], flap=1.2)
    # the guard that cuts: catch, and through him
    go('cross', 22, [(3, BLOCK), (5, D(BLOCK, hipP=(0, 0, 2))), (7, D(BLOCK, **LUNGE, body=(26, 0, 0), head=(-18, 0, 0))), (10.5, SKY), (13, EARTH), (18, D(EARTH, body=(44, 0, 0)))], flap=1.1)
    ring = D(WIDE, body=(16, -30, 0), head=(-8, 22, 0), ra=(-80, -16, -30), rf=-10, sw=(84, 0, 0), grip=1)
    go('burst', 24, [(3, D(WIDE, body=(18, 56, 0), head=(-8, -44, 0), ra=(-60, 50, 20), rf=-60, sw=(74, -40, 0), grip=1)), (6, turn(ring, -230)), (12, turn(ring, -590)), (18, turn(D(ring, body=(26, -30, 0)), -950)), (20, turn(D(ring, body=(30, -36, 0)), -1080))], flap=1.3, wrap=20)
    # hooks him with the hilt, shoulder into his chest
    go('grip', 14, [(3, P(D(GATHER, body=(10, 30, 0), head=(-2, -26, 0), la=(-150, 10, 50), lf=-40, ra=(-30, 30, 10), rf=-80, grip=0), aim=(.2, .9, .2))), (6, P(D(LUNGE, body=(20, -30, 0), head=(-8, 26, 0), la=(-94, -8, 0), lf=-6, ra=(-20, 0, -20), rf=-90, grip=0), aim=(.2, .9, .1))),
                    (9, D(GATHER, body=(16, -44, 0), head=(-4, 40, 0), la=(-40, 10, 20), lf=-110, ra=(-30, -20, -30), rf=-90, sw=(20, 0, 0), grip=0)), (11, D(LUNGE, body=(24, 30, 0), head=(-10, -26, 0), ra=(-84, 10, 4), rf=-6, sw=(82, 0, 0), grip=1))], flap=1.1)
    go('dash', 14, [(2, D(GATHER, body=(30, 40, 0), head=(-20, -34, 0), ra=(-50, 40, 10), rf=-90, sw=(20, 0, 0), grip=1)), (5, P(D(LUNGE, body=(40, 48, 0), head=(-30, -42, 0), grip=0), hand=(5, 21, 9), aim=(-.8, .6, .1), left=(-5, 23, 9))), (9, P(D(STEP, body=(32, 44, 0), head=(-24, -38, 0), grip=0), hand=(5, 21, 9), aim=(-.8, .6, .1), left=(-5, 23, 9)))], flap=1.5)
    # the Wall of the North: he stands there until it has been hit; then the answer
    W2 = P(D(WIDE, body=(6, 0, 0), head=(-4, 0, 0), grip=1), hand=(.8, 25, 11), aim=(0, 1, .03))
    go('signature', 24, [(1.5, W2), (8.5, D(W2, body=(10, 0, 0), hipP=(0, 0, 1.4))), (10.2, D(GATHER, body=(14, -58, 0), head=(-6, 52, 0), ra=(-78, -40, -50), rf=-60, sw=(60, 20, 0), grip=1)), (12, D(LUNGE, body=(24, 12, 0), head=(-12, -10, 0), ra=(-86, 4, 0), rf=-4, sw=(82, 0, 0), grip=1)),
                         (13.6, D(LUNGE, body=(26, 58, 0), head=(-12, -50, 0), ra=(-66, 54, 24), rf=-18, sw=(80, -30, 0), grip=1)), (18, D(LUNGE, body=(24, 56, 0), head=(-12, -48, 0), ra=(-64, 52, 24), rf=-20, sw=(80, -30, 0), grip=1))], flap=1.3, wind=4)
    # the mountain: driven into the rock, and what was under it lifts him; then all of it comes down
    go('ultimate', 40, [(5, W2), (11, D(W2, body=(-6, 0, 0))), (15, D(SKY)), (18, D(SKY, body=(-30, 0, 0))), (20, HILT), (21.6, D(HILT, body=(40, 0, 0))), (23, D(LUNGE, body=(-14, 20, 0), head=(0, -18, 0), ra=(-160, 6, 0), rf=-16, sw=(64, 0, 0), grip=1)), (25.6, D(LEAP, lift=12)), (28, EARTH), (35, D(EARTH, body=(46, 0, 0)))], flap=1.6, wind=5, shake=.25)
    scenes(61)


# ================================================================== 62
def shadow():
    NOW.update(two=False, idle=idle(62)); st = Style(1.2, 1, 1.2, flap=1.5, free=D(la=(34, 0, 52), lf=-34), hold=.36)
    f = lambda k, l=True: follow(st, k, l)
    fight(st, D(slash1=[(4, 'UL')], slash2=[(4, 'R')], slash3=[(7, 'SP')], slash4=[(5, 'L')], slash5=[(4, 'KR'), (9, 'SO')], counter=[(3, 'KR'), (7, 'SP')], lunge=[(6, 'T')], smash=[(13, 'SO')],
                flurry=[(4, 'UL'), (7, 'R'), (10, 'SP'), (13, 'L'), (16, 'U'), (19, 'SP')]), D(slash2=f('UL'), slash3=f('R'), slash4=f('SP'), slash5=f('L')))
    LOWX = D(LOW, body=(48, -34, 0), head=(-36, 30, 0), la=(-40, 0, 40), lf=-30)
    go('wave', 18, [(4, turn(D(LOWX, ra=(20, 20, -20), rf=-40, sw=(70, 0, 0)), 0)), (6.5, turn(D(GATHER, body=(24, 50, 0), head=(-10, -36, 0), ra=(-50, 60, 24), rf=-66, sw=(74, -40, 0), la=(20, 0, 50), lf=-40), -90)), (9, turn(D(LUNGE, body=(18, -14, 0), head=(-6, 12, 0), ra=(-86, -14, -30), rf=-3, sw=(82, 0, 0), la=(40, 0, 50), lf=-30), -320)),
                    (10.5, turn(D(LUNGE, body=(18, -48, 0), head=(-6, 42, 0), ra=(-78, -44, -54), rf=-4, sw=(84, 14, 0), la=(40, 0, 50), lf=-30), -360)), (14, turn(D(LUNGE, body=(20, -52, 0), head=(-6, 46, 0), ra=(-74, -46, -54), rf=-6, sw=(84, 14, 0), la=(36, 0, 48), lf=-34), -360))], flap=1.8, wrap=10.5)
    go('cross', 22, [(3, D(LOW, body=(20, -52, 0), head=(-8, 46, 0), ra=(-130, -30, -60), rf=-50, sw=(50, 20, 0), la=(-60, 0, 40), lf=-40)), (7, D(LUNGE, body=(30, 20, 0), head=(-16, -14, 0), ra=(-76, 10, 4), rf=-4, sw=(82, 0, 0), la=(50, 0, 40), lf=-30)), (8.6, D(LUNGE, body=(40, 54, 0), head=(-20, -44, 0), ra=(-32, 52, 24), rf=-20, sw=(80, -20, 0), la=(54, 0, 50), lf=-30)),
                     (10.6, turn(D(GATHER, body=(30, 40, 0), head=(-10, -30, 0), ra=(-60, 56, 20), rf=-60, sw=(74, -40, 0), la=(30, 0, 60), lf=-30), -110)), (13, turn(D(STEP, body=(10, -10, 0), head=(-4, 8, 0), ra=(-96, -10, -30), rf=-3, sw=(82, 0, 0), la=(40, 0, 50), lf=-30), -320)), (14.5, turn(D(STEP, body=(-6, -46, -6), head=(2, 42, 0), ra=(-140, -20, -56), rf=-8, sw=(74, 0, 0), la=(40, 0, 54), lf=-30), -360)),
                     (18, turn(D(STEP, body=(-2, -46, -4), head=(0, 42, 0), ra=(-134, -20, -56), rf=-10, sw=(74, 0, 0), la=(36, 0, 50), lf=-34), -360))], flap=1.7, wrap=14.5)
    ring = lambda leg, b=30: D(leg, body=(b, -36, 0), head=(-b * .6, 28, 0), ra=(-84, -30, -52), rf=-3, sw=(84, 10, 0), la=(-60, 40, 66), lf=-16)
    go('burst', 24, [(3, D(LOW, body=(40, 56, 0), head=(-20, -40, 0), ra=(-40, 60, 24), rf=-70, sw=(74, -40, 0), la=(20, 0, 60), lf=-30)), (6, turn(ring(LOW, 44), -240)), (12, turn(ring(GATHER, 30), -600, lift=2)), (18, turn(ring(LOW, 46), -960)), (20, turn(ring(LOW, 48), -1080))], flap=1.9, wrap=20)
    CALL = P(D(WIDE, body=(4, 20, 0), head=(4, -18, 0), la=(-104, -6, 10), lf=-20, ra=(20, 0, -20), rf=-30), aim=(.3, -.6, -.7))
    go('grip', 14, [(2, CALL), (4.5, D(CALL, la=(-96, -30, 0), lf=-10)), (6, D(CALL, **GATHER, body=(0, 44, 0), head=(4, -38, 0), la=(-30, 20, 30), lf=-116)), (8.6, turn(D(GATHER, body=(20, 50, 0), head=(-8, -36, 0), ra=(-50, 60, 24), rf=-66, sw=(74, -40, 0), la=(20, 0, 50), lf=-40), -90)), (11, turn(D(LUNGE, body=(18, -20, 0), head=(-6, 16, 0), ra=(-86, -20, -36), rf=-3, sw=(82, 0, 0), la=(40, 0, 50), lf=-30), -320)),
                    (12.2, turn(D(LUNGE, body=(18, -44, 0), head=(-6, 40, 0), ra=(-78, -40, -50), rf=-5, sw=(84, 14, 0), la=(40, 0, 50), lf=-30), -360))], flap=1.6, wrap=12.2)
    SINK = P(D(LOW, body=(62, 10, 0), head=(-48, -6, 0), la=(56, 0, 40), lf=-20, ra=(60, 0, -34), rf=-10), aim=(.4, .1, -1))
    go('dash', 14, [(1.5, SINK), (4, D(SINK, **LUNGE, body=(66, 10, 0), head=(-56, -6, 0))), (5.5, D(LUNGE, body=(30, -20, 0), head=(-20, 18, 0), ra=(-86, -30, -44), rf=-3, sw=(82, 10, 0), la=(50, 0, 40), lf=-20)), (7.5, D(STEP, body=(36, -44, 0), head=(-24, 38, 0), ra=(-60, -44, -50), rf=-8, sw=(84, 14, 0), la=(50, 0, 44), lf=-20))], flap=2.)
    SEAL = P(D(WIDE, body=(8, 0, 0), head=(12, 0, 0)), hand=(1.5, 27, 10), aim=(0, -1, .02), left=(-1.2, 30, 9))
    go('signature', 24, [(3, SEAL), (7.5, D(SEAL, body=(2, 0, 0), head=(16, 0, 0))), (9.5, D(LOW, body=(34, 54, 0), head=(-14, -40, 0), ra=(-40, 60, 24), rf=-70, sw=(74, -40, 0), la=(-20, 0, 60), lf=-30)), (12, turn(ring(LOW, 40), -230)), (18, turn(ring(LUNGE, 20), -680)), (19.5, turn(D(ring(LUNGE, 20), body=(22, -46, 0)), -720))], flap=1.9, wrap=19.5, wind=8)
    # Ten Thousand Shadows: the seal, the dark stands up behind him, then he is everywhere at once
    STAB = P(D(KNEE, body=(34, 0, 0), head=(-26, 0, 0), grip=1), hand=(1, 11, 9), aim=(0, -1, .1))
    BIRTH = P(D(WIDE, body=(-20, 0, 0), head=(2, 0, 0), la=(-20, 0, 80), lf=-20, ra=(-20, 0, -80), rf=-20), aim=(1, -.2, .2))
    go('ultimate', 40, [(4, SEAL), (9, STAB), (12, STAB), (16, BIRTH), (19.5, D(BIRTH, body=(-24, 0, 0))), (21.2, D(LOW, body=(40, 56, 0), head=(-20, -40, 0), ra=(-40, 60, 24), rf=-70, sw=(74, -40, 0), la=(-20, 0, 60), lf=-30)), (23, turn(ring(LOW, 40), -260)), (28, turn(ring(LUNGE, 22), -690)), (29.5, turn(D(ring(LUNGE, 22), body=(24, -48, 0)), -720)), (35, turn(D(ring(LUNGE, 22), body=(20, -46, 0)), -720))], flap=2., wrap=29.5, wind=12)
    scenes(62)


# his sword is in his right hand, but the model's legs carry the names of the other side: every clip is written turned over
SIDES = dict(rightLeg='leftLeg', leftLeg='rightLeg', rightShin='leftShin', leftShin='rightShin', rightFoot='leftFoot', leftFoot='rightFoot', skirtRight='skirtLeft', skirtLeft='skirtRight')
def mirror(c, swap=SIDES):
    turn_ = lambda k, v: v if k == 'scale' or not isinstance(v, list) else [-v[0], v[1], v[2]] if k == 'position' else [v[0], -v[1], -v[2]]
    return {**c, 'bones': {swap.get(b, b): {k: ({t: turn_(k, v) for t, v in s.items()} if isinstance(s, dict) else turn_(k, s)) for k, s in ch.items()} for b, ch in c['bones'].items()}}


if __name__ == '__main__':
    for n, f in ((60, snow), (61, wall), (62, shadow)):
        J.ANIMS.clear(); J.HEAVY[0] = n > 60; f(); path = DIR % n; d = json.load(open(path)); a = d['animations']
        for k, c in J.ANIMS.items():
            c = mirror(c); old = a.get('animation.jin.' + k)
            if old:
                assert abs(old['animation_length'] - c['animation_length']) < 1e-6, (k, old['animation_length'], c['animation_length'])
                c['bones'] = {**{b: x for b, x in old['bones'].items() if b not in c['bones']}, **c['bones']}
            a['animation.jin.' + k] = c
        json.dump(d, open(path, 'w'), separators=(',', ':')); print(n, len(J.ANIMS), os.path.getsize(path) // 1024, 'KB')
