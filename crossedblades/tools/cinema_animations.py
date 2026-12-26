"""Builds animations/cinema.animation.json: the body language of the cinematics, shared by every rig (they have the same bones)."""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from anim_engine import clip, ANIMS

OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/denji/animations/cinema.animation.json')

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

# ---------------------------------------------------------------- live grips and answers: seen from the fighter's own camera
FEET = dict(hipP=(0, -1, 0), hipR=(0, 0, 0), rl=(18, 0, -9), rs=14, ll=(-22, 0, 9), ls=18)
# one hand round the throat: reach, close, lift until his feet leave the ground, draw back the other fist, let go with it
clip('c_choke', 48, [(0, dict(FEET, body=(12, -34, 0), head=(-4, 34, 0), ra=(20, 0, -26), rf=-50, la=(-40, 0, 14), lf=-70, sw=(80, 0, 0))),
                     (4, dict(body=(16, 30, 0), head=(-6, -28, 0), la=(-98, 8, -2), lf=-3, ra=(34, 0, -34), rf=-40)),
                     (8, dict(body=(6, 26, 0), head=(4, -24, 0), la=(-100, 8, -2), lf=-10)),
                     (18, dict(body=(-10, 22, 0), head=(-8, -20, 4), la=(-132, 8, -2), lf=-2, hipP=(0, -.4, 0), ra=(12, 0, -22), rf=-26)),
                     (26, dict(la=(-134, 8, -2), body=(-12, 20, 0), head=(-10, -20, 7))),
                     (34, dict(body=(-14, 44, 0), head=(-4, -40, 0), ra=(44, 0, -46), rf=-104, la=(-124, 0, 6), hipP=(0, -3, 2), rl=(30, 0, -12), rs=30, ll=(-30, 0, 10), ls=40)),
                     (38, dict(body=(30, -44, 0), head=(-20, 40, 0), ra=(-88, 14, 6), rf=0, la=(30, 0, 40), lf=-50, hipP=(0, -4, -4), rl=(44, 0, -12), rs=16, ll=(-60, 0, 10), ls=66)),
                     (48, dict(body=(26, -40, 0), ra=(-84, 14, 6), rf=-6))], shake=.5, flap=1.1)
# both hands on one arm, a foot against his side, and pull
clip('c_wrench', 30, [(0, dict(FEET, body=(14, -20, 0), head=(-6, 20, 0), ra=(-40, 0, -10), rf=-60, la=(-60, 0, 10), lf=-50, sw=(60, 0, 0))),
                      (5, dict(body=(18, 10, 0), head=(-8, -8, 0), ra=(-94, 18, 6), rf=-8, la=(-94, -18, -6), lf=-8)),
                      (14, dict(body=(-8, 20, -8), head=(6, -16, 6), ra=(-96, 20, 6), rf=-24, la=(-96, -20, -6), lf=-24, rl=(-88, 0, 2), rs=26, hipP=(0, -.6, 1))),
                      (20, dict(body=(-30, 60, -14), head=(10, -50, 0), ra=(-70, 40, -50), rf=-90, la=(-60, 10, 30), lf=-96, rl=(-94, 0, 2), rs=2, hipP=(0, -1, 2))),
                      (30, dict(body=(-22, 56, -8), ra=(-40, 30, -70), rf=-70, la=(-30, 10, 40), lf=-70, rl=(-30, 0, -4), rs=30))], shake=1, flap=1.4)
# over his shoulder: catch the wrist, turn in, throw
clip('c_catch', 34, [(0, dict(FEET, body=(4, 0, 0), head=(0, 0, 0), ra=(4, 0, -12), rf=-20, la=(-30, 0, 10), lf=-60, sw=(60, 0, 0))),
                     (4, dict(la=(-96, 0, 2), lf=-4, body=(2, 16, 0), head=(4, -14, 0))),
                     (14, dict(la=(-92, 0, 4), lf=-20, body=(0, 12, 0), head=(6, -12, 10))),
                     (20, dict(body=(30, -100, 0), hipR=(0, -60, 0), head=(0, 50, 0), la=(-150, 0, -20), lf=-60, ra=(-110, 0, 10), rf=-80, hipP=(0, -4.6, 0), rl=(-30, 0, -14), rs=60, ll=(-30, 0, 14), ls=60)),
                     (25, dict(body=(74, -110, 0), head=(-30, 40, 0), la=(-60, 0, 0), lf=-10, ra=(-60, 0, 0), rf=-20, hipP=(0, -5, 0))),
                     (34, dict(body=(50, -90, 0), la=(-30, 0, 10), ra=(-30, 0, -10)))], flap=1.4)
# the sword comes up under the killing blow
clip('c_deflect', 14, [(0, dict(FEET, body=(20, 40, 0), head=(-10, -36, 0), ra=(20, 0, -40), rf=-70, la=(-20, 0, 30), lf=-50, sw=(40, 0, 0), hipP=(0, -4, 0))),
                       (2, dict(body=(-6, -46, 0), head=(4, 40, 0), ra=(-140, -20, 30), rf=-6, sw=(84, 0, 0), la=(30, 0, 50), hipP=(0, -3, -2), rl=(30, 0, -14), rs=20, ll=(-46, 0, 14), ls=50)),
                       (8, dict(body=(-10, -52, 0), ra=(-150, -24, 36))), (14, dict(body=(8, -20, 0), head=(-4, 18, 0), ra=(-80, 0, -10), rf=-50, la=(-10, 0, 24), hipP=(0, -2, 0)))], shake=.9, flap=1.6)
# his own blow comes back at him
clip('c_recoil', 18, [(0, dict(FEET, body=(26, 20, 0), head=(-10, -16, 0), ra=(-90, 0, 0), rf=-10, la=(-30, 0, 20), lf=-40, sw=(80, 0, 0))),
                      (3, dict(body=(-34, 30, 10), head=(-20, -10, 0), ra=(-176, 0, -50), rf=-30, la=(-60, 0, 80), lf=-20, hipP=(0, -2, 4), rl=(-50, 0, -8), rs=20, ll=(30, 0, 10), ls=40)),
                      (10, dict(body=(-22, 24, 6), ra=(-130, 0, -70), la=(-30, 0, 60), hipP=(0, -4, 3), rl=(-30, 0, -10), rs=50, ll=(16, 0, 12), ls=70)),
                      (18, dict(body=(18, 0, 0), head=(-8, 0, 0), ra=(-20, 0, -24), rf=-50, la=(-20, 0, 24), lf=-50, hipP=(0, -4, 0)))], shake=1, flap=1.4)
# rolled into a ball, then out of it with the blade already back
clip('c_roll', 12, [(0, dict(hipP=(0, -5, 0), body=(70, 0, 0), head=(40, 0, 0), ra=(-60, 0, -10), rf=-100, la=(-60, 0, 10), lf=-100, rl=(-110, 0, -4), rs=120, ll=(-110, 0, 4), ls=120, sw=(120, 0, 0))),
                    (7, dict(body=(66, 0, 0))),
                    (12, dict(hipP=(0, -6, 1), body=(30, -40, 0), head=(-20, 40, 0), ra=(40, 0, -40), rf=-60, la=(-60, 0, 30), lf=-20, rl=(20, 0, -16), rs=70, ll=(-70, 0, 14), ls=76, sw=(70, 0, 0)))], air=True, flap=1.8)
# a step that leaves only the air behind
clip('c_slip', 12, [(0, dict(FEET, body=(10, 0, -14), head=(0, 0, 10), ra=(10, 0, -40), rf=-40, la=(10, 0, 40), lf=-40, sw=(70, 0, 0))),
                    (3, dict(body=(16, -40, -30), head=(-6, 40, 20), hipP=(0, -5, 0), ra=(30, 0, -60), rf=-20, la=(-30, 0, 60), lf=-20, rl=(-10, 0, -40), rs=30, ll=(-20, 0, 30), ls=90)),
                    (8, dict(body=(20, -50, -14), hipP=(0, -5.6, 0))), (12, dict(body=(24, -50, 0), head=(-12, 46, 0), ra=(30, 0, -36), rf=-60, rl=(20, 0, -14), rs=50, ll=(-56, 0, 12), ls=70, hipP=(0, -4.6, 0)))], flap=1.8)

import sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cinema_forms import make
make(clip, math)

json.dump({'format_version': '1.8.0', 'animations': ANIMS}, open(OUT, 'w'), separators=(',', ':'))
print(len(ANIMS), 'clips', os.path.getsize(OUT) // 1024, 'KB')
# then run right_hand.py: it writes the swordsmen's copy, cinema_right.animation.json
