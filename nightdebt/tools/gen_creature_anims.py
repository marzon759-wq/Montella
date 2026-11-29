#!/usr/bin/env python3
"""Animations for the creatures of the Night Debt. Each animation is a function of time returning a pose, sampled every
0.05 s into a GeckoLib animation file per creature.

Signs (GeckoLib): rotation x > 0 tips a bone's top forward (toward -z) and its front down; a jaw opens with x > 0.
z > 0 on the +x ("l") side swings a hanging limb outward. Positions are model pixels."""
import json, math, os

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../common/src/main/resources/assets/nightdebt/animations")
DT = 0.05
SIDES = (("l", 1), ("r", -1))


def sm(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def ramp(t, a, b):
    return sm((t - a) / (b - a)) if b > a else float(t >= a)


def noise(t, seed, speed=1.0):
    return (math.sin(t * 1.7 * speed + seed * 3.1) * 0.5 + math.sin(t * 2.9 * speed + seed * 1.3) * 0.3
            + math.sin(t * 5.3 * speed + seed * 7.7) * 0.2)


def twitch(t, seed, rate=0.9, sharp=18):
    ph = (t * rate + seed * 0.37) % 1.0
    return math.exp(-((ph - 0.5) * sharp) ** 2) * (1 if int(t * rate + seed) % 2 else -1)


class Pose(dict):
    def __init__(self):
        super().__init__()
        self.scales = {}

    def r(self, bone, x=0, y=0, z=0):
        o = self.setdefault(bone, [None, None])
        a = o[0] or [0, 0, 0]
        o[0] = [a[0] + x, a[1] + y, a[2] + z]
        return self

    def p(self, bone, x=0, y=0, z=0):
        o = self.setdefault(bone, [None, None])
        a = o[1] or [0, 0, 0]
        o[1] = [a[0] + x, a[1] + y, a[2] + z]
        return self

    def s(self, bone, x=1, y=1, z=1):
        self.scales[bone] = [x, y, z]
        return self


ANIMS = {}




def anim(creature, name, length, loop=True, hold=False):
    def deco(fn):
        ANIMS.setdefault(creature, {})[name] = (fn, length, loop, hold)
        return fn
    return deco


def walk_cycle(P, a, stride=24, knee=30, arm=16, bob=0.4, prefix=("thigh", "shin", "foot")):
    for side, sg in SIDES:
        ph = a + (0 if sg > 0 else math.pi)
        s, up = math.sin(ph), max(0.0, math.cos(ph))
        P.r(f"{prefix[0]}_{side}", -stride * s).r(f"{prefix[1]}_{side}", knee * up)
        if prefix[2]:
            P.r(f"{prefix[2]}_{side}", -8 * s)
        if arm:
            P.r(f"arm_{side}", arm * s)
    P.p("root", 0, -bob * abs(math.cos(a)), 0)


# ============================================================================ the Sleepless
# It never blinks and never breathes. When you look away it moves; when you look back it is caught in a pose, a
# different one every time. Its fingers are the only part of it that is never still.
def sl_fingers(P, t, amt=1.0):
    for side, sg in SIDES:
        P.r(f"hand_{side}", 6 * amt * noise(t, sg * 2, 0.6) + 10 * amt * twitch(t, sg + 4, 0.5, 26), 0, sg * 3 * noise(t, sg, 0.4))


def sl_hunch(P, k=1.0):
    P.r("spine", 8 * k).r("chest", 10 * k).r("neck", 14 * k).r("head", -18 * k)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -6 * k, 0, sg * 4).r(f"fore_{side}", -12 * k)


@anim("sleepless", "idle", 6.0)
def sl_idle(t):
    P = Pose()
    sl_hunch(P, 0.6)
    sl_fingers(P, t)
    # the head turns in small, wrong steps, then snaps back
    step = math.floor(t * 1.5) / 1.5
    P.r("head", 2 * noise(step, 3), 10 * noise(step, 5, 0.6), 14 * twitch(t, 2, 0.33, 40) + 6 * noise(step, 9, 0.5))
    P.r("shroud", 1.5 * noise(t, 1, 0.8), 0, 1.2 * noise(t, 2, 0.7)).r("tatters", 2 * noise(t, 3, 0.9), 0, 2 * noise(t, 4, 0.6))
    return P


@anim("sleepless", "creep", 2.4)
def sl_creep(t):
    """long, slow, careful steps, the body pitched forward, arms hanging ahead of it"""
    P = Pose()
    a = t / 2.4 * math.tau
    sl_hunch(P, 1.2)
    walk_cycle(P, a, stride=30, knee=46, arm=0, bob=0.8)
    for side, sg in SIDES:
        s = math.sin(a + (0 if sg > 0 else math.pi))
        P.r(f"arm_{side}", -20 - 10 * s, 0, sg * 6).r(f"fore_{side}", -18)
    P.r("hips", 0, 8 * math.sin(a), 0).r("chest", 0, -10 * math.sin(a), 3 * math.sin(a))
    P.r("head", 0, 8 * math.sin(a), 0)
    P.r("shroud", 4 + 3 * math.sin(a * 2), 0, 2 * math.sin(a)).r("tatters", 10 + 6 * math.sin(a * 2), 0, 4 * math.sin(a))
    sl_fingers(P, t, 1.4)
    return P


@anim("sleepless", "rush", 0.8)
def sl_rush(t):
    """when you are far and it is not seen: it runs on all fours"""
    P = Pose()
    a = t / 0.8 * math.tau
    P.r("hips", 30).r("spine", 30).r("chest", 20).r("neck", -10).r("head", -55)
    P.p("root", 0, -7 + 0.8 * abs(math.sin(a)), 0)
    for side, sg in SIDES:
        s = math.sin(a + (0 if sg > 0 else math.pi))
        P.r(f"thigh_{side}", -40 - 34 * s).r(f"shin_{side}", 60 + 30 * max(0, -s)).r(f"foot_{side}", 10)
        P.r(f"arm_{side}", -80 + 36 * s, 0, sg * 8).r(f"fore_{side}", 10 - 20 * max(0, s)).r(f"hand_{side}", 40)
    P.r("tatters", 40, 0, 6 * math.sin(a)).r("shroud", 14, 0, 0)
    return P


# caught: each a pose it can be found in when you turn round
FREEZES = {
    "freeze_a": dict(head=(-10, 0, 75), neck=(10, 0, 10), arm_l=(-70, 0, 10), fore_l=(-30, 0, 0), arm_r=(0, 0, -6)),
    "freeze_b": dict(spine=(25, 0, 0), chest=(25, 0, 0), neck=(30, 0, 0), head=(-60, 0, 0), arm_l=(-100, 0, 20), arm_r=(-100, 0, -20), fore_l=(-10, 0, 0), fore_r=(-10, 0, 0)),
    "freeze_c": dict(head=(15, 40, -20), chest=(0, -15, 0), arm_r=(-150, 0, -12), fore_r=(-20, 0, 0), thigh_l=(-30, 0, 0), shin_l=(50, 0, 0)),
    "freeze_d": dict(head=(-5, 0, 180), neck=(0, 0, 0), arm_l=(0, 0, 35), arm_r=(0, 0, -35), fore_l=(0, 0, 30), fore_r=(0, 0, -30)),
}
for _n, _pose in FREEZES.items():
    def _mk(pose):
        def f(t):
            P = Pose()
            sl_hunch(P, 0.5)
            for b, r in pose.items():
                P.r(b, *r)
            # only the fingers, and one slow tremor of the head, give it away
            sl_fingers(P, t, 0.5)
            P.r("head", 0, 0, 1.5 * math.sin(t * 9) * ramp(t % 4.0, 3.2, 3.4) * (1 - ramp(t % 4.0, 3.6, 3.8)))
            return P
        return f
    anim("sleepless", _n, 4.0)(_mk(_pose))


@anim("sleepless", "lean_over", 5.0)
def sl_lean_over(t):
    """at the head of your bed, bent double, looking straight down at you"""
    P = Pose()
    k = ramp(t, 0, 1.4) if t < 5 else 1
    P.r("hips", 40 * k).r("spine", 30 * k).r("chest", 25 * k).r("neck", 25 * k).r("head", 20 * k, 0, 8 * math.sin(t * 0.7))
    for side, sg in SIDES:
        P.r(f"thigh_{side}", -30 * k).r(f"shin_{side}", 25 * k)
        P.r(f"arm_{side}", -40 * k, 0, sg * 14 * k).r(f"fore_{side}", -50 * k)
    P.p("root", 0, 0, -3 * k)
    sl_fingers(P, t, 1.6)
    return P


@anim("sleepless", "reach", 2.0, loop=False, hold=True)
def sl_reach(t):
    P = Pose()
    sl_hunch(P, 0.8)
    k = ramp(t, 0.2, 1.6)
    P.r("arm_r", -95 * k, 0, -8).r("fore_r", -10 * k).r("hand_r", 20 * k)
    P.r("head", -10 * k, 0, 25 * ramp(t, 0.6, 1.0))
    sl_fingers(P, t, 2)
    return P


@anim("sleepless", "vanish", 1.0, loop=False, hold=True)
def sl_vanish(t):
    """it folds down into its own sheet and is gone"""
    P = Pose()
    k = ramp(t, 0, 0.9)
    P.p("root", 0, -26 * k * k, 0)
    P.r("head", 0, 0, 90 * ramp(t, 0, 0.3)).r("chest", 30 * k)
    P.s("root", 1 + 0.2 * k, 1 - 0.85 * k, 1 + 0.2 * k)
    return P


@anim("sleepless", "head_snap", 0.6, loop=False, hold=True)
def sl_head_snap(t):
    """turns its head toward you, too fast"""
    P = Pose()
    sl_hunch(P, 0.6)
    P.r("head", 0, 0, 80 * (1 - ramp(t, 0.05, 0.12)) - 6 * twitch(t, 1, 3, 20))
    sl_fingers(P, t, 2)
    return P


# ============================================================================ Ilmen, the Keeper
def il_base(P, t, b=1.0):
    br = math.sin(t * math.tau / 4.5)
    P.r("chest", 1.2 * br * b).r("head", -1.0 * br * b + 1.5 * noise(t, 2, 0.3))
    P.r("beard", 2 * noise(t, 5, 0.5), 0, 1.5 * noise(t, 6, 0.4)).r("hood", 1 * noise(t, 7, 0.3))
    # the lantern swings on its crook; the keys tick against the belt
    P.r("lantern", 6 * math.sin(t * 1.9), 0, 5 * math.sin(t * 1.3 + 1))
    P.r("keys", 4 * math.sin(t * 2.3), 0, 3 * math.sin(t * 1.7))
    P.r("arm_l", 4, 0, 4).r("fore_l", -30).r("arm_r", -8, 0, -4).r("fore_r", -26)
    P.r("staff", 26, 0, 0)
    return br


@anim("ilmen", "idle", 9.0)
def il_idle(t):
    P = Pose()
    il_base(P, t)
    # now and then he turns to the pillar, then back
    look = ramp(t, 3.0, 4.0) * (1 - ramp(t, 6.0, 7.2))
    P.r("head", 4 * look, 40 * look, 0).r("chest", 0, 8 * look, 0)
    return P


@anim("ilmen", "walk", 2.0)
def il_walk(t):
    """he does not lift his feet; the robe slides, the staff is planted every other step"""
    P = Pose()
    il_base(P, t)
    a = t / 2.0 * math.tau
    P.r("robe", 2.5 * math.sin(a * 2), 0, 2 * math.sin(a)).p("root", 0, 0.3 * math.sin(a * 2), 0)
    P.r("chest", 4, 4 * math.sin(a), 0).r("arm_r", -10 * math.sin(a)).r("arm_l", 8 * math.sin(a))
    P.r("lantern", 14 * math.sin(a), 0, 0)
    return P


@anim("ilmen", "talk", 6.0)
def il_talk(t):
    P = Pose()
    il_base(P, t)
    g = math.sin(t * 1.8) * 0.5 + 0.5
    P.r("arm_l", -30 * g - 10, 0, 10 + 6 * g).r("fore_l", -40 - 20 * g).r("hand_l", -20 * g, 0, 10)
    P.r("head", 4 * math.sin(t * 2.4), 8 * math.sin(t * 0.7), 3 * math.sin(t * 1.3))
    return P


@anim("ilmen", "raise_lantern", 2.5, loop=False, hold=True)
def il_raise(t):
    P = Pose()
    il_base(P, t, 0.4)
    k = ramp(t, 0.1, 1.6)
    P.r("arm_r", -60 * k, 0, -10 * k).r("fore_r", -30 * k).r("staff", -30 * k)
    P.r("head", -16 * k).r("chest", -6 * k)
    return P


@anim("ilmen", "seal", 4.0)
def il_seal(t):
    """both hands up, holding a door shut that is not there"""
    P = Pose()
    il_base(P, t, 0.3)
    k = ramp(t, 0, 0.8)
    strain = 3 * noise(t, 4, 3) * k
    P.r("arm_l", -110 * k + strain, 0, 18 * k).r("fore_l", -20 * k).r("hand_l", -30 * k)
    P.r("arm_r", -100 * k - strain, 0, -14 * k).r("fore_r", -15 * k)
    P.r("head", -20 * k + strain, 0, 0).r("chest", -8 * k)
    P.r("robe", 0, 0, strain * 0.6)
    return P


@anim("ilmen", "point", 2.0, loop=False, hold=True)
def il_point(t):
    P = Pose()
    il_base(P, t)
    k = ramp(t, 0.1, 0.9)
    P.r("arm_l", -85 * k, -10 * k, 6).r("fore_l", 30 * k - 30).r("hand_l", 0)
    P.r("head", -4 * k, 10 * k, 0)
    return P


@anim("ilmen", "kneel", 2.6, loop=False, hold=True)
def il_kneel(t):
    P = Pose()
    il_base(P, t, 0.5)
    k = ramp(t, 0.2, 2.0)
    P.p("root", 0, -7 * k, 0).r("robe", 8 * k).r("chest", 22 * k).r("head", 20 * k)
    P.r("arm_r", -20 * k).r("staff", 10 * k)
    return P


@anim("ilmen", "die", 6.0, loop=False, hold=True)
def il_die(t):
    """the last Sealer lets go: kneels, the mask cracks off, he folds forward and is still"""
    P = Pose()
    k1, k2 = ramp(t, 0.3, 2.0), ramp(t, 3.0, 4.6)
    P.p("root", 0, -7 * k1 - 4 * k2, 0).r("robe", 8 * k1 + 20 * k2).r("chest", 22 * k1 + 40 * k2)
    P.r("head", 20 * k1 + 20 * k2, 0, 10 * k2).r("arm_l", -20 * k1 + 30 * k2, 0, 20 * k2).r("arm_r", 30 * k2, 0, -30 * k2)
    P.r("staff", 60 * ramp(t, 1.2, 2.2), 0, -80 * ramp(t, 1.2, 2.2))     # it falls out of his hand
    P.r("lantern", 30 * math.sin(t * 6) * (1 - ramp(t, 2, 4)))
    return P


@anim("ilmen", "bow", 3.0, loop=False, hold=True)
def il_bow(t):
    P = Pose()
    il_base(P, t)
    k = ramp(t, 0.2, 1.4)
    P.r("chest", 28 * k).r("head", 20 * k).r("arm_l", -30 * k, 0, -10 * k).r("fore_l", -60 * k)
    return P


# ============================================================================ an Echo
def ec_glitch(P, t, amt=1.0):
    # it skips: every so often the whole body jumps a little, like a bad copy
    g = twitch(t, 1, 1.3, 50) * amt
    P.p("root", 0.8 * g, 0, 0.5 * twitch(t, 3, 0.9, 50) * amt)
    P.r("head", 6 * twitch(t, 2, 0.7, 40) * amt, 14 * twitch(t, 5, 0.6, 40) * amt, 0)
    P.r("wisps", 8 * math.sin(t * 2.2), 6 * math.sin(t * 1.4), 6 * math.sin(t * 3.1))


@anim("echo", "idle", 4.0)
def ec_idle(t):
    P = Pose()
    ec_glitch(P, t)
    P.r("arm_l", 2 * noise(t, 1), 0, 3).r("arm_r", 2 * noise(t, 2), 0, -3)
    return P


@anim("echo", "walk", 1.0)
def ec_walk(t):
    P = Pose()
    a = t * math.tau
    for side, sg in SIDES:
        s = math.sin(a + (0 if sg > 0 else math.pi))
        P.r(f"leg_{side}", -30 * s).r(f"arm_{side}", 30 * s)
    ec_glitch(P, t, 0.6)
    return P


@anim("echo", "attack", 0.6, loop=False)
def ec_attack(t):
    P = Pose()
    k = ramp(t, 0, 0.15) * (1 - ramp(t, 0.25, 0.5))
    P.r("arm_r", -120 * k + 40 * ramp(t, 0.15, 0.25) * k, 0, 0).r("body", 0, 20 * k, 0)
    ec_glitch(P, t, 0.4)
    return P


@anim("echo", "build", 1.2)
def ec_build(t):
    """it is still building what you built: the arm swings at a block that is not there"""
    P = Pose()
    s = math.sin(t / 0.3 * math.pi) ** 2
    P.r("arm_r", -50 - 40 * s, 0, 0).r("head", 20, 0, 0).r("body", 6, 0, 0)
    ec_glitch(P, t, 0.3)
    return P


@anim("echo", "guard", 3.0)
def ec_guard(t):
    """it stands at the door of your house and faces out"""
    P = Pose()
    P.r("arm_l", -14, 0, 8).r("arm_r", -14, 0, -8).r("head", 0, 30 * math.sin(t / 3 * math.tau), 0)
    ec_glitch(P, t, 0.8)
    return P


@anim("echo", "dissolve", 1.5, loop=False, hold=True)
def ec_dissolve(t):
    P = Pose()
    k = ramp(t, 0, 1.4)
    for i, b in enumerate(("head", "arm_l", "arm_r", "leg_l", "leg_r", "body")):
        P.p(b, 3 * noise(t * 4, i * 2 + 1) * k, 6 * k * (1 + i % 3), 3 * noise(t * 4, i * 3 + 2) * k)
    P.s("root", 1 - 0.3 * k, 1 + 0.4 * k, 1 - 0.3 * k)
    return P


# ============================================================================ an Awake villager
def av_base(P, t, fear=1.0):
    # always shaking, a fine tremor; the candle flame bobs with it
    tr = 1.4 * fear
    P.r("body", tr * math.sin(t * 31), 0, tr * 0.6 * math.sin(t * 27))
    P.r("arms", tr * 1.5 * math.sin(t * 37 + 1), 0, tr * math.sin(t * 29))
    P.r("candle", tr * 2 * math.sin(t * 41), 0, tr * 2 * math.sin(t * 23))
    # and the head jerks round at sounds no one else hears
    P.r("head", 4 * noise(t, 1, 0.5), 25 * twitch(t, 2, 0.25, 30) * fear + 6 * noise(t, 3, 0.3), 4 * twitch(t, 7, 0.4, 25) * fear)


@anim("awake_villager", "idle", 8.0)
def av_idle(t):
    P = Pose()
    av_base(P, t)
    return P


@anim("awake_villager", "walk", 1.1)
def av_walk(t):
    P = Pose()
    av_base(P, t, 0.7)
    a = t / 1.1 * math.tau
    for side, sg in SIDES:
        P.r(f"leg_{side}", -26 * math.sin(a + (0 if sg > 0 else math.pi)))
    P.r("body", 6, 0, 3 * math.sin(a)).p("root", 0, -0.3 * abs(math.cos(a)), 0)
    return P


@anim("awake_villager", "offer", 2.0, loop=False, hold=True)
def av_offer(t):
    """holds the candle out to you, arms locked"""
    P = Pose()
    av_base(P, t, 1.3)
    k = ramp(t, 0.1, 0.8)
    P.r("arms", -35 * k).p("arms", 0, 1.0 * k, -2 * k).r("head", 10 * k).r("body", 8 * k)
    return P


@anim("awake_villager", "whisper", 3.0)
def av_whisper(t):
    P = Pose()
    av_base(P, t, 0.8)
    P.r("body", 14).r("head", 10 + 3 * math.sin(t * 9), -20, 8)
    return P


@anim("awake_villager", "flinch", 0.9, loop=False)
def av_flinch(t):
    P = Pose()
    k = ramp(t, 0, 0.08) * (1 - ramp(t, 0.4, 0.9))
    av_base(P, t, 2)
    P.r("body", -12 * k).r("head", -20 * k, 30 * k).p("root", 0, 0, 1.5 * k)
    P.r("arms", 20 * k)
    return P


@anim("awake_villager", "stare", 6.0)
def av_stare(t):
    """looks up, at the sky, and will not stop"""
    P = Pose()
    av_base(P, t, 0.5)
    P.r("head", -35, 0, 4 * math.sin(t * 0.8)).r("body", -4)
    return P


# ============================================================================ a Sleepwalker
def sw_arms(P, t, k=1.0):
    """the arms out in front, as sleepwalkers' arms are, the fingers moving"""
    for side, sg in SIDES:
        P.r(f"arm_{side}", -78 * k + 3 * noise(t, sg * 3, 0.5), sg * 4 * k, -sg * 4 * k)


@anim("sleepwalker", "idle", 6.0)
def sw_idle(t):
    P = Pose()
    sw_arms(P, t, 0.85)
    sway = math.sin(t / 6 * math.tau)
    P.r("body", 2, 0, 3 * sway).r("head", 14 + 4 * noise(t, 2, 0.4), 6 * noise(t, 5, 0.3), -8 * sway)
    P.r("hem", 0, 0, -2 * sway).r("cap", 4 * noise(t, 1, 0.6), 0, 6 * sway)
    return P


@anim("sleepwalker", "shuffle", 2.0)
def sw_shuffle(t):
    """short dragging steps, the feet hardly lifting, the head lolling forward"""
    P = Pose()
    a = t / 2.0 * math.tau
    sw_arms(P, t)
    for side, sg in SIDES:
        s = math.sin(a + (0 if sg > 0 else math.pi))
        P.r(f"leg_{side}", -16 * s, 0, 0)
    P.r("body", 6, 4 * math.sin(a), 3 * math.sin(a)).p("root", 0, -0.25 * abs(math.cos(a)), 0)
    P.r("head", 20 + 5 * math.sin(a * 2), 8 * math.sin(a * 0.5), -10 * math.sin(a))
    P.r("hem", 4 * math.sin(a * 2), 0, -4 * math.sin(a)).r("cap", 8 * math.sin(a * 2), 0, 10 * math.sin(a))
    return P


@anim("sleepwalker", "listen", 3.0)
def sw_listen(t):
    """it stops, and turns its blind face toward a sound, and waits"""
    P = Pose()
    sw_arms(P, t, 0.6)
    k = ramp(t, 0, 0.4)
    P.r("head", -6 * k, 0, 32 * k + 2 * noise(t, 4, 2)).r("body", -3 * k, 0, 0)
    P.r("cap", 0, 0, 12 * k)
    return P


@anim("sleepwalker", "grab", 0.8, loop=False)
def sw_grab(t):
    P = Pose()
    k = ramp(t, 0, 0.15) * (1 - ramp(t, 0.45, 0.8))
    for side, sg in SIDES:
        P.r(f"arm_{side}", -78 - 25 * k, -sg * 18 * k, 0)
    P.r("body", 18 * k).r("head", -10 * k).p("root", 0, 0, -1.5 * k)
    return P


@anim("sleepwalker", "wake", 1.2, loop=False, hold=True)
def sw_wake(t):
    """it heard you: the head jerks up, the mouth wide"""
    P = Pose()
    sw_arms(P, t)
    k = ramp(t, 0, 0.12)
    P.r("head", -30 * k + 3 * noise(t, 6, 6), 0, 0).r("body", -6 * k)
    return P


@anim("sleepwalker", "dissolve", 1.5, loop=False, hold=True)
def sw_dissolve(t):
    P = Pose()
    k = ramp(t, 0, 1.4)
    P.r("body", 30 * k).r("head", 40 * k)
    P.s("root", 1 - 0.2 * k, 1 - 0.9 * k, 1 - 0.2 * k)
    return P


def build(creature):
    out = {"format_version": "1.8.0", "animations": {}}
    for name, (fn, length, loop, hold) in ANIMS[creature].items():
        frames = int(round(length / DT))
        bones = {}
        for i in range(frames + 1):
            t = i * DT
            P = fn(t if i < frames or not loop else 0.0)
            for bone, sc in P.scales.items():
                bones.setdefault(bone, {}).setdefault("scale", {})[f"{t:.2f}"] = [round(v, 3) for v in sc]
            for bone, (r, p) in P.items():
                b = bones.setdefault(bone, {})
                if r is not None:
                    b.setdefault("rotation", {})[f"{t:.2f}"] = [round(v, 2) for v in r]
                if p is not None:
                    b.setdefault("position", {})[f"{t:.2f}"] = [round(v, 3) for v in p]
        for bone, chans in bones.items():
            for ch in list(chans):
                vals = list(chans[ch].values())
                if all(v == vals[0] for v in vals):
                    chans[ch] = vals[0]
        a = {"animation_length": length, "bones": bones}
        if loop:
            a["loop"] = True
        elif hold:
            a["loop"] = "hold_on_last_frame"
        out["animations"][f"animation.{creature}.{name}"] = a
    os.makedirs(A, exist_ok=True)
    with open(os.path.join(A, f"{creature}.animation.json"), "w") as f:
        json.dump(out, f, separators=(",", ":"))
    return len(out["animations"])




if __name__ == "__main__":
    for c in ANIMS:
        print(c, build(c), "animations")
