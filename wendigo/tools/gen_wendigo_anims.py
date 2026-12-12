#!/usr/bin/env python3
"""The Wendigo's animations. Each one is a function of time returning a pose, sampled every 0.05 s into
assets/wendigo/animations/wendigo.animation.json.

Signs (GeckoLib, this model): rotation x > 0 tips a bone's top forward (-z): the torso bows, the head looks down, the
jaw opens. A hanging limb with x < 0 swings forward; a shin with x > 0 bends the knee; a forearm with x < 0 bends the
elbow forward. On the "l" side (+x) z > 0 swings a limb out, on the "r" side z < 0 does: use sg * z. Positions in
model pixels. The legs hang from the root, so bowing the body never lifts the feet."""
import json, math, os

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "../common/src/main/resources/assets/wendigo/animations/wendigo.animation.json")
DT = 0.05
SIDES = (("l", 1), ("r", -1))
TAU = math.tau


def sm(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def ramp(t, a, b):
    return sm((t - a) / (b - a)) if b > a else float(t >= a)


def bell(t, a, b, c):
    """0 before a, up to 1 at b, back to 0 at c"""
    return ramp(t, a, b) * (1 - ramp(t, b, c))


def noise(t, seed, speed=1.0):
    return (math.sin(t * 1.7 * speed + seed * 3.1) * 0.5 + math.sin(t * 2.9 * speed + seed * 1.3) * 0.3
            + math.sin(t * 5.3 * speed + seed * 7.7) * 0.2)


def twitch(t, seed, rate=0.9, sharp=18):
    """a sudden jerk now and then, -1..1, zero most of the time"""
    ph = (t * rate + seed * 0.37) % 1.0
    return math.exp(-((ph - 0.5) * sharp) ** 2) * (1 if int(t * rate + seed) % 2 else -1)


def loopn(t, length, seed, cycles=1.0, speed=1.0):
    """noise that comes back to where it started at the end of a loop"""
    a = t / length * TAU
    return (math.sin(a * cycles + seed) * 0.6 + math.sin(a * cycles * 2 + seed * 2.3) * 0.3 + math.sin(a * cycles * 3 + seed * 4.1) * 0.1)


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

    def put(self, d, k=1.0):
        """add a pose dict {bone: (x, y, z)} / {'@bone': position}, scaled by k"""
        for b, v in d.items():
            if b.startswith("@"):
                self.p(b[1:], *(c * k for c in v))
            else:
                self.r(b, *(c * k for c in v))
        return self


ANIMS = {}


def anim(name, length, loop=True, hold=False):
    def deco(fn):
        ANIMS[name] = (fn, length, loop, hold)
        return fn
    return deco


# ============================================================================ building blocks
def side(d_l, d_r=None):
    """mirror a per-side spec: {'arm': (x, y, z)} -> l and r entries (y and z flip for r)"""
    out = {}
    for b, (x, y, z) in d_l.items():
        out[f"{b}_l"] = (x, y, z)
        out[f"{b}_r"] = (x, -y, -z)
    if d_r:
        out.update(d_r)
    return out


# its rest stance: hunched, head pushed forward, arms a little out from the body, knees soft
STAND = {"body": (6, 0, 0), "waist": (4, 0, 0), "chest": (8, 0, 0), "neck": (14, 0, 0), "head": (-22, 0, 0),
         **side({"arm": (-6, 0, 6), "fore": (-8, 0, -2), "hand": (0, 0, 0), "thigh": (-6, 0, 1), "shin": (10, 0, 0), "foot": (-4, 0, 0)})}

# low on its haunches, everything folded: knees by its shoulders, hands on the ground in front
CROUCH = {"@root": (0, -12, 0), "body": (38, 0, 0), "waist": (8, 0, 0), "chest": (10, 0, 0), "neck": (-10, 0, 0), "head": (-42, 0, 0),
          **side({"thigh": (-62, 0, 8), "shin": (112, 0, 0), "foot": (-50, 0, 0), "arm": (-78, 0, 14), "fore": (-34, 0, 0), "hand": (-30, 0, 0)})}

# on all fours: the torso near level, arms as forelegs, head up to see where it goes
QUAD = {"@root": (0, -6, 0), "body": (76, 0, 0), "waist": (6, 0, 0), "chest": (6, 0, 0), "neck": (-36, 0, 0), "head": (-50, 0, 0),
        **side({"thigh": (-34, 0, 3), "shin": (62, 0, 0), "foot": (-28, 0, 0), "arm": (-116, 0, 8), "fore": (76, 0, 0), "hand": (-52, 0, 0)})}


def fingers(P, t, curl=0.0, spread=0.0, twitchy=1.0, seed=0.0, only=None):
    """curl 0 hanging .. 1 a fist of claws; spread fans them; twitchy: each one jerks on its own"""
    for s, sg in SIDES:
        if only and s != only:
            continue
        for k in range(4):
            j = twitchy * (5 * noise(t, k * 3 + sg + seed, 0.8) + 14 * max(0, twitch(t, k + sg * 5 + seed, 0.41, 26)))
            P.r(f"fing{k}_{s}", -spread * (k - 1.5) * 9 - curl * 25 + j * 0.4, 0, -sg * (curl * 55 + j))
        P.r(f"thumb_{s}", -curl * 30, 0, -sg * (curl * 35 + spread * -25))


def breathe(P, t, k=1.0, rate=0.25):
    """slow and heavy; the ribs heave"""
    b = math.sin(t * TAU * rate)
    P.r("chest", -2.2 * b * k).r("waist", 1.0 * b * k).r("neck", 1.0 * b * k)
    P.s("chest", 1 + 0.025 * b * k, 1, 1 + 0.035 * b * k)
    for s, sg in SIDES:
        P.r(f"arm_{s}", 0, 0, sg * 1.2 * b * k)
    return b


def jaw(P, a, chatter=0.0, t=0.0):
    """a 0 shut .. 1 gaping; chatter: the teeth clack"""
    P.r("jaw", 34 * a + chatter * 8 * max(0.0, math.sin(t * TAU * 9)))


def antler_sway(P, t, k=1.0):
    P.r("antler_l", noise(t, 21, 0.7) * 1.2 * k, 0, noise(t, 22, 0.5) * 1.5 * k)
    P.r("antler_r", noise(t, 23, 0.7) * 1.2 * k, 0, noise(t, 24, 0.5) * 1.5 * k)


def legs_walk(P, ph, stride=24, lift=30, knee=12, sway=3.0):
    """ph 0..1 through one full stride (left foot then right)"""
    for s, sg in SIDES:
        a = (ph + (0 if sg > 0 else 0.5)) * TAU
        swing = math.sin(a)
        up = max(0.0, math.cos(a))           # the leg coming forward lifts its knee
        P.r(f"thigh_{s}", -swing * stride - up * lift * 0.5, 0, sg * 1.5)
        P.r(f"shin_{s}", knee + up * lift)
        P.r(f"foot_{s}", -up * 10 + max(0.0, -math.cos(a)) * 6)
    bob = abs(math.sin(ph * TAU))
    P.p("root", 0, -0.8 * bob, 0)
    P.r("body", 0, math.sin(ph * TAU) * sway, 0)
    return bob


def arms_swing(P, ph, amp=14, loose=1.0):
    """the long arms swing late and loose, like rope"""
    for s, sg in SIDES:
        a = (ph + (0.5 if sg > 0 else 0.0)) * TAU - 0.6
        P.r(f"arm_{s}", -math.sin(a) * amp, 0, sg * 4)
        P.r(f"fore_{s}", -math.sin(a - 0.7) * amp * 0.6 * loose - 6)
        P.r(f"hand_{s}", -math.sin(a - 1.2) * amp * 0.5 * loose)


# ============================================================================ loops: standing still
@anim("idle", 8.0)
def idle(t):
    """it stands and breathes, hunched; the head drifts and the fingers will not keep still"""
    P = Pose().put(STAND)
    breathe(P, t, 1.0, 0.25)
    P.r("head", loopn(t, 8, 1) * 5 + twitch(t, 2, 0.25, 30) * 6, loopn(t, 8, 3) * 10, loopn(t, 8, 5) * 6)
    P.r("neck", 0, loopn(t, 8, 4) * 4, 0)
    jaw(P, 0.04 + 0.04 * max(0, loopn(t, 8, 7, 2)))
    fingers(P, t, curl=0.25)
    antler_sway(P, t)
    return P


@anim("look", 6.0)
def look(t):
    """it searches: the skull turns slowly one way, too far, then snaps to the other"""
    P = Pose().put(STAND)
    breathe(P, t, 0.8)
    turn = 55 * (ramp(t, 0.2, 2.2) - 2 * ramp(t, 2.9, 3.05) + ramp(t, 4.6, 5.8))
    P.r("head", -4 + 6 * bell(t, 2.8, 3.0, 3.6), turn, -turn * 0.25)
    P.r("neck", 0, turn * 0.3, 0)
    P.r("chest", 0, turn * 0.12, 0)
    jaw(P, 0.05)
    fingers(P, t, curl=0.3)
    antler_sway(P, t)
    return P


@anim("sniff", 4.0)
def sniff(t):
    """the skull lifts into the wind; short jerks as it smells you"""
    P = Pose().put(STAND)
    breathe(P, t, 0.6, 0.5)
    sn = sum(bell(t, a, a + 0.08, a + 0.2) for a in (0.4, 0.62, 0.84, 2.1, 2.3, 2.5, 2.7))
    P.r("neck", -10, 0, 0).r("head", -18 - 5 * sn, loopn(t, 4, 1) * 18, loopn(t, 4, 3) * 5)
    P.p("head", 0, 0, -0.6 * sn)
    jaw(P, 0.08 + 0.08 * sn)
    fingers(P, t, curl=0.35)
    antler_sway(P, t, 1.4)
    return P


@anim("stare", 8.0)
def stare(t):
    """perfectly still. Only the head moves: it tilts, slowly, much further than a neck should let it"""
    P = Pose().put(STAND)
    breathe(P, t, 0.25, 0.15)
    tilt = 12 + 26 * sm(t / 6.0) - 38 * ramp(t, 7.6, 8.0)
    P.r("head", -6, 0, tilt).r("neck", 0, 0, tilt * 0.25)
    jaw(P, 0.02)
    fingers(P, t, curl=0.2, twitchy=0.6)
    return P


@anim("beckon", 3.0)
def beckon(t):
    """one long hand comes up and its fingers curl, again and again: come here"""
    P = Pose().put(STAND)
    breathe(P, t, 0.6)
    P.r("arm_l", -62, 0, 4).r("fore_l", -48, 0, 0).r("hand_l", -20, 90, 0)
    c = (math.sin(t * TAU / 1.5 - 1.2) + 1) / 2
    for k in range(4):
        P.r(f"fing{k}_l", -15 - 70 * sm(c - k * 0.08), 0, 0)
    P.r("thumb_l", -20 * c)
    fingers(P, t, curl=0.3, only="r")
    P.r("head", -8, -8, 18 + 4 * math.sin(t * TAU / 3))
    antler_sway(P, t)
    return P


@anim("mimic", 3.0)
def mimic(t):
    """it speaks with someone else's voice: the jaw works out of time with the words, the throat pulses, head cocked"""
    P = Pose().put(STAND)
    breathe(P, t, 1.2, 0.66)
    syl = max(0.0, math.sin(t * TAU * 2.6)) ** 2 * (0.55 + 0.45 * math.sin(t * 3.3 + 1))
    jaw(P, 0.1 + 0.45 * syl)
    P.r("head", -14 - 6 * syl, 12 * math.sin(t * TAU / 3), 24 + 6 * math.sin(t * TAU / 1.5))
    P.r("neck", -6, 0, 6)
    P.s("neck", 1 + 0.12 * syl, 1, 1 + 0.12 * syl)
    P.r("chest", 3 * syl)
    fingers(P, t, curl=0.4, twitchy=1.6)
    antler_sway(P, t)
    return P


@anim("laugh", 2.0)
def laugh(t):
    """no sound it makes is right: the shoulders jerk, the teeth clack"""
    P = Pose().put(STAND)
    jolt = max(0.0, math.sin(t * TAU * 4)) ** 3
    P.r("chest", -4 - 5 * jolt).r("head", -24 - 8 * jolt, 0, 14)
    P.p("chest", 0, 0.4 * jolt, 0)
    jaw(P, 0.3 + 0.25 * jolt, 0.8, t)
    for s, sg in SIDES:
        P.r(f"arm_{s}", -4, 0, sg * (8 + 5 * jolt))
    fingers(P, t, curl=0.15, spread=0.6, twitchy=2.0)
    return P


@anim("crouch", 6.0)
def crouch(t):
    """it squats on its haunches, knees up by its skull, and watches"""
    P = Pose().put(CROUCH)
    breathe(P, t, 0.7, 0.3)
    P.r("head", loopn(t, 6, 2) * 4, loopn(t, 6, 3) * 14, 10 + loopn(t, 6, 5) * 10 + twitch(t, 1, 0.3, 30) * 12)
    fingers(P, t, curl=0.15, spread=0.4)
    antler_sway(P, t)
    return P


@anim("hide", 5.0)
def hide(t):
    """behind a trunk: it leans out to one side, skull first, one hand wrapped round the bark"""
    P = Pose().put(STAND)
    lean = 0.8 + 0.2 * loopn(t, 5, 1)
    P.r("body", 0, -20, -14 * lean).r("chest", 0, -10, -10 * lean).r("neck", 0, 10, -14 * lean).r("head", -10, 22, -18 * lean + twitch(t, 3, 0.4, 28) * 8)
    P.r("arm_l", -70, 0, 22).r("fore_l", -60, 0, 0).r("hand_l", 0, 0, -30)
    fingers(P, t, curl=0.65, twitchy=0.8, only="l")
    fingers(P, t, curl=0.3, only="r")
    breathe(P, t, 0.4)
    antler_sway(P, t)
    return P


@anim("feed", 2.0)
def feed(t):
    """bent over what it caught: the skull plunges, the jaw tears, the hands hold and pull"""
    P = Pose().put(CROUCH)
    dive = max(0.0, math.sin(t * TAU)) ** 2
    P.r("body", 10 + 8 * dive).r("neck", 18 + 12 * dive).r("head", 20 + 20 * dive, 6 * math.sin(t * TAU * 2), 0)
    jaw(P, 0.2 + 0.6 * (1 - dive), 0.4, t)
    for s, sg in SIDES:
        P.r(f"arm_{s}", -10 - 10 * dive, 0, sg * 14).r(f"fore_{s}", -30 + 15 * dive)
    fingers(P, t, curl=0.8, twitchy=1.4)
    return P


@anim("peek", 6.0)
def peek(t):
    """at a window: stooped to the glass, both hands flat on it either side of its face, the skull level and
    looking in; now and then the fingers creep and the head tilts further than it should"""
    P = Pose()
    P.p("root", 0, -8, 0)
    P.r("body", 36).r("waist", 10).r("chest", 16).r("neck", -6)
    tilt = 8 + 18 * sm(t / 4.0) - 26 * ramp(t, 5.4, 6.0) + twitch(t, 7, 0.35, 26) * 10
    P.r("head", -54 + 3 * math.sin(t * TAU / 6), 4 * loopn(t, 6, 2), tilt)
    for s, sg in SIDES:
        P.r(f"thigh_{s}", -44, 0, sg * 8).r(f"shin_{s}", 74).r(f"foot_{s}", -30)
        P.r(f"arm_{s}", -148, 0, sg * 24).r(f"fore_{s}", -12).r(f"hand_{s}", -24, 0, -sg * 14)
    fingers(P, t, curl=0.05, spread=0.9, twitchy=0.7)
    breathe(P, t, 0.5, 0.3)
    jaw(P, 0.06)
    antler_sway(P, t, 0.6)
    return P


# ============================================================================ loops: moving
@anim("walk", 2.6)
def walk(t):
    """long, slow strides, every step placed; the arms hang and swing late; the skull does not bob"""
    ph = t / 2.6
    P = Pose().put(STAND)
    bob = legs_walk(P, ph, 22, 26, 14, 3)
    arms_swing(P, ph, 12)
    P.r("head", -4 * bob, -math.sin(ph * TAU) * 3, 0)
    breathe(P, t, 0.5, 0.38)
    fingers(P, t, curl=0.25)
    antler_sway(P, t, 1.5)
    return P


@anim("stalk", 3.4)
def stalk(t):
    """bent low, knees deep, creeping: each foot lifted high and put down without a sound; the hands almost drag"""
    ph = t / 3.4
    P = Pose().put(STAND)
    P.p("root", 0, -6.5, 0)
    P.r("body", 26).r("chest", 12).r("neck", -6).r("head", -30)
    for s, sg in SIDES:
        a = (ph + (0 if sg > 0 else 0.5)) * TAU
        up = max(0.0, math.cos(a)) ** 1.5
        P.r(f"thigh_{s}", -26 - math.sin(a) * 18 - up * 26, 0, sg * 4)
        P.r(f"shin_{s}", 52 + up * 30)
        P.r(f"foot_{s}", -22 - up * 14)
        P.r(f"arm_{s}", -26 - math.sin(a + math.pi) * 8, 0, sg * 8)
        P.r(f"fore_{s}", -26 - max(0.0, math.cos(a + math.pi)) * 14)
    P.r("body", 0, math.sin(ph * TAU) * 4, 0)
    P.r("head", 0, -math.sin(ph * TAU) * 4, 6 * math.sin(ph * TAU * 0.5))
    breathe(P, t, 0.5, 0.3)
    fingers(P, t, curl=0.2, spread=0.5)
    antler_sway(P, t)
    return P


@anim("circle", 2.8)
def circle(t):
    """sidelong steps, crossing its legs, the skull turned to keep you in sight"""
    ph = t / 2.8
    P = Pose().put(STAND)
    P.r("body", 6, 60, 0).r("chest", 0, -20, 0).r("neck", 0, -20, 0).r("head", -4, -24, 12)
    legs_walk(P, ph, 16, 22, 14, 2)
    arms_swing(P, ph, 8)
    fingers(P, t, curl=0.3)
    antler_sway(P, t)
    return P


@anim("run", 0.9)
def run(t):
    """upright and wrong: too-long legs eating the ground, the torso pitched forward, the arms thrown back"""
    ph = t / 0.9
    P = Pose().put(STAND)
    P.r("body", 24).r("chest", 6).r("neck", -6).r("head", -26)
    for s, sg in SIDES:
        a = (ph + (0 if sg > 0 else 0.5)) * TAU
        up = max(0.0, math.cos(a))
        P.r(f"thigh_{s}", -math.sin(a) * 46 - up * 26, 0, sg * 2)
        P.r(f"shin_{s}", 22 + up * 70 + max(0.0, -math.sin(a)) * 18)
        P.r(f"foot_{s}", -up * 20)
        P.r(f"arm_{s}", 30 + math.sin(a) * 34, 0, sg * 12)
        P.r(f"fore_{s}", -18 + math.sin(a) * 18)
    P.p("root", 0, -1.6 * abs(math.sin(ph * TAU)), 0)
    P.r("body", 0, math.sin(ph * TAU) * 6, 0)
    jaw(P, 0.25)
    fingers(P, t, curl=0.1, spread=0.6, twitchy=0.5)
    antler_sway(P, t, 2)
    return P


@anim("sprint", 0.6)
def sprint(t):
    """on all fours: forelegs reaching, back arching and stretching, the skull level and fixed on you. Fast."""
    ph = t / 0.6
    P = Pose().put(QUAD)
    a = ph * TAU
    s1, c1 = math.sin(a), math.cos(a)
    # a gallop: the back legs push together, the arms land one just after the other
    for s, sg in SIDES:
        off = 0.0 if sg > 0 else 0.35
        b = a + off
        P.r(f"thigh_{s}", -math.sin(b) * 34, 0, 0)
        P.r(f"shin_{s}", max(0.0, math.cos(b)) * 34 - max(0.0, -math.cos(b)) * 8)
        P.r(f"foot_{s}", math.sin(b) * 16)
        f = a + math.pi + off * 0.6
        P.r(f"arm_{s}", -math.sin(f) * 36, 0, 0)
        P.r(f"fore_{s}", max(0.0, math.cos(f)) * 34)
        P.r(f"hand_{s}", math.sin(f) * 26)
    P.r("body", -s1 * 8).r("waist", s1 * 6).r("chest", s1 * 6)
    P.p("root", 0, 2.2 * max(0.0, c1), 0)
    P.r("neck", s1 * 6).r("head", -s1 * 8)
    jaw(P, 0.35 + 0.15 * s1)
    fingers(P, t, curl=-0.3, spread=0.8, twitchy=0)
    antler_sway(P, t, 3)
    return P


@anim("carry", 1.1)
def carry(t):
    """running upright with someone clutched to its chest: both arms locked round them, the skull low over their head"""
    ph = t / 1.1
    P = Pose().put(STAND)
    P.r("body", 18).r("chest", 8).r("neck", 4).r("head", 6 + 6 * math.sin(ph * TAU * 2))
    for s, sg in SIDES:
        a = (ph + (0 if sg > 0 else 0.5)) * TAU
        up = max(0.0, math.cos(a))
        P.r(f"thigh_{s}", -math.sin(a) * 40 - up * 22, 0, sg * 2)
        P.r(f"shin_{s}", 20 + up * 60 + max(0.0, -math.sin(a)) * 14)
        P.r(f"foot_{s}", -up * 18)
        P.r(f"arm_{s}", -62 + math.sin(a) * 4, 0, -sg * 22).r(f"fore_{s}", -70).r(f"hand_{s}", 0, 0, -sg * 20)
    P.p("root", 0, -1.4 * abs(math.sin(ph * TAU)), 0)
    jaw(P, 0.3 + 0.2 * abs(math.sin(ph * TAU)))
    fingers(P, t, curl=0.95, twitchy=0.3)
    antler_sway(P, t, 2)
    return P


@anim("crawl", 3.0)
def crawl(t):
    """on all fours, slow, flat to the snow, limb by limb like an insect"""
    ph = t / 3.0
    P = Pose().put(QUAD)
    P.p("root", 0, -3, 0)
    P.r("body", 6)
    order = {"arm_l": 0.0, "thigh_r": 0.25, "arm_r": 0.5, "thigh_l": 0.75}
    for b, o in order.items():
        a = (ph - o) * TAU
        lift = max(0.0, math.sin(a)) ** 2
        swing = math.cos(a)
        if b.startswith("arm"):
            s = b[-1]
            P.r(b, -swing * 18 - lift * 16).r(f"fore_{s}", lift * 30).r(f"hand_{s}", -lift * 20)
        else:
            s = b[-1]
            P.r(b, -swing * 16 - lift * 14).r(f"shin_{s}", lift * 30)
    P.r("head", 0, math.sin(ph * TAU) * 10, math.sin(ph * TAU * 2) * 6)
    breathe(P, t, 0.4)
    fingers(P, t, curl=-0.2, spread=0.7, twitchy=0.5)
    antler_sway(P, t)
    return P


# ============================================================================ one-shots
@anim("scream", 2.6, loop=False)
def scream(t):
    """it rears up to its whole height, throws its arms wide, fingers splayed, and the jaw falls open"""
    P = Pose().put(STAND, 1 - ramp(t, 0.1, 0.5) + ramp(t, 2.1, 2.6))
    up = ramp(t, 0.1, 0.55) * (1 - ramp(t, 2.1, 2.6))
    shake = up * noise(t * 7, 5) * 6
    P.r("body", -12 * up).r("chest", -14 * up).r("neck", -18 * up).r("head", -34 * up + shake, shake * 0.6, shake)
    jaw(P, up * 1.05, up * 0.5, t)
    for s, sg in SIDES:
        P.r(f"arm_{s}", -40 * up, 0, sg * 62 * up).r(f"fore_{s}", -30 * up).r(f"hand_{s}", 0, 0, -sg * 20 * up)
    fingers(P, t, curl=-0.4 * up, spread=1.6 * up, twitchy=0.6)
    P.p("root", 0, 1.2 * up, 0)
    antler_sway(P, t * 3, 2 * up)
    return P


@anim("roar", 1.3, loop=False)
def roar(t):
    """a short bellow at you, skull thrust forward"""
    P = Pose().put(STAND)
    k = bell(t, 0.0, 0.25, 1.3)
    P.r("body", 10 * k).r("neck", 10 * k).r("head", 6 * k + noise(t * 8, 2) * 4 * k)
    P.p("head", 0, 0, -2 * k)
    jaw(P, 0.95 * k, 0.4 * k, t)
    fingers(P, t, curl=0.1, spread=1.0 * k)
    return P


def swipe(t, s, sg):
    P = Pose()
    wind = bell(t, 0.0, 0.3, 0.42)
    hit = bell(t, 0.3, 0.42, 0.9)
    P.r("chest", 0, sg * (20 * wind - 34 * hit), 0).r("body", 8 * hit, sg * (8 * wind - 12 * hit), 0)
    P.r(f"arm_{s}", -60 * wind - 120 * hit + 40 * ramp(t, 0.42, 0.9) * 0, 0, sg * (50 * wind - 10 * hit))
    P.r(f"fore_{s}", -50 * wind + 10 * hit).r(f"hand_{s}", 0, 0, -sg * 20 * hit)
    for k in range(4):
        P.r(f"fing{k}_{s}", -(1.5 - k) * 12 * (wind + hit), 0, sg * 20 * wind - sg * 50 * hit)
    P.r("head", -10 * wind, sg * 14 * hit, 0)
    jaw(P, 0.5 * hit)
    return P


@anim("swipe_l", 0.9, loop=False)
def swipe_l(t):
    return swipe(t, "l", 1)


@anim("swipe_r", 0.9, loop=False)
def swipe_r(t):
    return swipe(t, "r", -1)


@anim("lunge", 1.2, loop=False)
def lunge(t):
    """it drops and throws itself at you: both hands forward, the skull snapping shut on the end of the neck"""
    P = Pose().put(STAND)
    wind = bell(t, 0.0, 0.28, 0.4)
    go = bell(t, 0.3, 0.45, 1.2)
    snap = bell(t, 0.42, 0.5, 0.65)
    P.p("root", 0, -4 * wind, -6 * go)
    P.r("body", 20 * wind + 30 * go).r("chest", 10 * go).r("neck", 10 * go).r("head", -20 * go)
    for s, sg in SIDES:
        P.r(f"thigh_{s}", -30 * wind).r(f"shin_{s}", 50 * wind)
        P.r(f"arm_{s}", -30 * wind - 110 * go, 0, sg * 16 * go).r(f"fore_{s}", -20 * go)
    jaw(P, 0.9 * wind + 0.9 * go * (1 - snap * 1.1))
    fingers(P, t, curl=0.6 * snap, spread=1.2 * go)
    return P


@anim("grab", 1.6, loop=False)
def grab(t):
    """both hands reach out, open wide, close slowly"""
    P = Pose().put(STAND)
    r = bell(t, 0.0, 0.5, 1.6)
    close = ramp(t, 0.55, 1.0)
    P.r("body", 12 * r).r("head", 8 * r, 0, 10 * r)
    for s, sg in SIDES:
        P.r(f"arm_{s}", -85 * r, 0, -sg * 6 * r).r(f"fore_{s}", -25 * r)
    fingers(P, t, curl=r * (close * 1.1 - 0.3), spread=r * (1 - close) * 1.5)
    jaw(P, 0.4 * r)
    return P


@anim("head_snap", 0.7, loop=False)
def head_snap(t):
    """the skull turns ninety degrees in no time at all, holds, comes back"""
    P = Pose()
    k = ramp(t, 0.0, 0.06) * (1 - ramp(t, 0.5, 0.7))
    P.r("head", -6 * k, 88 * k, 20 * k).r("neck", 0, 10 * k, 0)
    jaw(P, 0.15 * k)
    return P


@anim("head_turn", 2.6, loop=False)
def head_turn(t):
    """the skull keeps turning, all the way round to look behind it, then snaps back"""
    P = Pose()
    k = sm(t / 1.6) * (1 - ramp(t, 2.3, 2.42))
    P.r("head", 0, 170 * k, 8 * k).r("neck", 0, 20 * k, 0)
    return P


@anim("twitch", 0.9, loop=False)
def twitch_a(t):
    """a spasm runs through it: everything jerks at once, wrongly, then it is still again"""
    P = Pose()
    k = bell(t, 0.0, 0.05, 0.9)
    j = lambda s: noise(t * 14, s) * k
    P.r("head", 30 * j(1), 40 * j(2), 35 * j(3)).r("neck", 12 * j(4), 0, 14 * j(5)).r("chest", 10 * j(6), 12 * j(7), 8 * j(8))
    for s, sg in SIDES:
        P.r(f"arm_{s}", 30 * j(9 + sg), 0, sg * 25 * abs(j(11 + sg))).r(f"fore_{s}", -30 * abs(j(13 + sg)))
    jaw(P, abs(j(15)) * 0.8)
    fingers(P, t, curl=0.0, spread=1.5 * k, twitchy=2.5)
    return P


@anim("flinch", 0.6, loop=False)
def flinch(t):
    P = Pose()
    k = bell(t, 0.0, 0.08, 0.6)
    P.r("chest", -14 * k).r("head", -20 * k, 0, 14 * k).p("chest", 0, 0, 1.5 * k)
    jaw(P, 0.6 * k)
    for s, sg in SIDES:
        P.r(f"arm_{s}", 10 * k, 0, sg * 14 * k)
    return P


@anim("notice", 1.2, loop=False)
def notice(t):
    """it has seen you: the skull jerks round and down to you, everything else goes still"""
    P = Pose()
    k = ramp(t, 0.0, 0.07) * (1 - ramp(t, 0.9, 1.2))
    P.r("head", 14 * k, 0, -18 * k).r("neck", 8 * k).r("chest", 4 * k)
    jaw(P, 0.2 * k)
    fingers(P, t, curl=0.6 * k, twitchy=0)
    return P


@anim("point", 2.4, loop=False)
def point(t):
    """one finger, the longest, lifts slowly until it points at you"""
    P = Pose()
    k = sm(t / 1.2) * (1 - ramp(t, 2.0, 2.4))
    P.r("arm_r", -80 * k, 0, 6 * k).r("fore_r", -12 * k).r("hand_r", -10 * k)
    for f in (0, 2, 3):
        P.r(f"fing{f}_r", -10 * k, 0, 60 * k)
    P.r("fing1_r", -40 * k)
    P.r("thumb_r", 0, 0, 40 * k)
    P.r("head", 6 * k, 0, 16 * k)
    return P


@anim("leap_back", 1.0, loop=False)
def leap_back(t):
    """it springs backward out of reach, landing low"""
    P = Pose().put(STAND)
    w = bell(t, 0.0, 0.15, 0.25)
    air = bell(t, 0.2, 0.45, 0.75)
    land = bell(t, 0.65, 0.75, 1.0)
    P.p("root", 0, -5 * w + 6 * air - 5 * land, 4 * air)
    for s, sg in SIDES:
        P.r(f"thigh_{s}", -40 * (w + land) + 10 * air).r(f"shin_{s}", 70 * (w + land) + 20 * air)
        P.r(f"arm_{s}", -30 * air, 0, sg * 30 * air)
    P.r("body", 20 * (w + land) - 10 * air)
    jaw(P, 0.5 * air)
    fingers(P, t, spread=1.0 * air)
    return P


@anim("rise", 1.6, loop=False)
def rise(t):
    """from all fours back up to its whole height, joint by joint"""
    P = Pose()
    k = sm(t / 1.6)
    P.put(QUAD, 1 - k).put(STAND, k)
    fingers(P, t, curl=0.2)
    return P


@anim("drop", 0.7, loop=False)
def drop(t):
    """down onto all fours"""
    P = Pose()
    k = sm(t / 0.7)
    P.put(STAND, 1 - k).put(QUAD, k)
    jaw(P, 0.3 * k)
    return P


@anim("emerge", 3.0, loop=False)
def emerge(t):
    """it unfolds out of a heap in the snow: the back first, then the arms, then the skull comes up last"""
    P = Pose()
    k1 = sm(t / 1.6)
    k2 = ramp(t, 1.4, 2.6)
    P.put(CROUCH, 1 - k1).put(STAND, k1)
    P.r("neck", 50 * (1 - k2)).r("head", 40 * (1 - k2) + twitch(t, 3, 1.2, 20) * 10 * (1 - k2))
    fingers(P, t, curl=0.6 * (1 - k1), twitchy=1.5)
    jaw(P, 0.3 * bell(t, 2.0, 2.4, 3.0))
    return P


@anim("death", 3.2, loop=False, hold=True)
def death(t):
    """the knees go, it sags forward onto its hands, then down onto its face; one hand keeps twitching"""
    P = Pose()
    k1 = sm(t / 1.2)
    k2 = ramp(t, 1.2, 2.2)
    P.put(STAND, 1 - k1)
    P.p("root", 0, -14 * k1 - 9 * k2, -3 * k2)
    P.r("root", 0, 0, 0)
    P.r("body", 30 * k1 + 50 * k2).r("chest", 10 * k1).r("neck", 20 * k1).r("head", 10 * k1 + 20 * k2, 0, 30 * k2)
    for s, sg in SIDES:
        P.r(f"thigh_{s}", -70 * k1 + 40 * k2, 0, sg * 6).r(f"shin_{s}", 130 * k1 - 40 * k2).r(f"foot_{s}", -40 * k1)
        P.r(f"arm_{s}", -50 * k1 - 40 * k2, 0, sg * (10 + 40 * k2)).r(f"fore_{s}", -20 * k1)
    jaw(P, 0.6 * k1)
    fingers(P, t, curl=0.5, twitchy=2.0 * ramp(t, 2.0, 2.4) * (1 - ramp(t, 3.0, 3.2)), only="l")
    fingers(P, t, curl=0.7, twitchy=0, only="r")
    return P


@anim("clack", 1.2, loop=False)
def clack(t):
    """its teeth chatter, quick and dry"""
    P = Pose()
    k = bell(t, 0.0, 0.1, 1.2)
    jaw(P, 0.15 * k, 1.2 * k, t)
    P.r("head", -8 * k, 0, 10 * k)
    return P


@anim("duck", 0.8, loop=False)
def duck(t):
    """seen: it drops low behind cover in an instant"""
    P = Pose().put(STAND)
    k = ramp(t, 0.0, 0.12) * (1 - ramp(t, 0.55, 0.8))
    P.put(CROUCH, k)
    return P


# ============================================================================ writer
def build():
    out = {"format_version": "1.8.0", "animations": {}}
    for name, (fn, length, loop, hold) in ANIMS.items():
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
                    b.setdefault("rotation", {})[f"{t:.2f}"] = [round(r[0], 2), round(-r[1], 2), round(-r[2], 2)]   # GeckoLib mirrors x: y and z flip
                if p is not None:
                    b.setdefault("position", {})[f"{t:.2f}"] = [round(v, 3) for v in p]
        # a bone keyed in some frames and not others would jump: fill the gaps with rest
        for bone, chans in bones.items():
            for ch, keys in chans.items():
                rest = [1, 1, 1] if ch == "scale" else [0, 0, 0]
                for i in range(frames + 1):
                    keys.setdefault(f"{i * DT:.2f}", rest)
                chans[ch] = dict(sorted(keys.items(), key=lambda kv: float(kv[0])))
                vals = list(chans[ch].values())
                if all(v == vals[0] for v in vals):
                    chans[ch] = vals[0]
        a = {"animation_length": length, "bones": bones}
        if loop:
            a["loop"] = True
        elif hold:
            a["loop"] = "hold_on_last_frame"
        out["animations"][f"animation.wendigo.{name}"] = a
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w") as f:
        json.dump(out, f, separators=(",", ":"))
    print(len(out["animations"]), "animations,", os.path.getsize(OUT) // 1024, "KB")


if __name__ == "__main__":
    build()
