#!/usr/bin/env python3
"""Animations for Blood Sea II's new things (see gen_creature_anims.py for the conventions).

The Drowned: idle (twitching, the jaw swinging), watch (still, head on one side), walk (a shamble dragging one foot),
run (lurching, arms out for you), call (head back, the jaw working), turn (the head first, all the way round, over
its own back), scream, grab, sink (down into the ground, arms up), rise.
The Tide Mother: idle (swaying, the hair moving in no wind), rise, sink, reach, scream."""
import math
import gen_creature_anims as G
from gen_creature_anims import Pose, anim, ramp, noise, twitch, sm, SIDES

TAU = math.tau


# ============================================================================ the Drowned
def d_base(P, t, jaw=6.0):
    b = math.sin(t * TAU * 0.25)
    P.r("chest", 1.2 * b).r("waist", -0.5 * b)
    # the jaw hangs on strings of skin and swings
    P.r("jaw", jaw + 3 * noise(t, 2, 0.8))
    P.r("hair", 2 * noise(t, 5, 0.3), 0, 2 * noise(t, 6, 0.25))
    for side, sg in SIDES:
        P.r(f"hand_{side}", 6 + 4 * noise(t, 10 + sg, 0.5) + 10 * max(0, twitch(t, 4 + sg, 0.4, 30)))
    return b


@anim("drowned", "idle", 6.0)
def dr_idle(t):
    P = Pose()
    d_base(P, t)
    P.r("head", 4 * noise(t, 1, 0.3) + 8 * twitch(t, 1, 0.33, 24), 10 * noise(t, 3, 0.2), 8 * noise(t, 4, 0.2) + 12 * twitch(t, 2, 0.21, 28))
    for side, sg in SIDES:
        P.r(f"arm_{side}", 3 * noise(t, 20 + sg, 0.4), 0, sg * 3)
        P.r(f"fore_{side}", -4 + 2 * noise(t, 22 + sg, 0.4))
    P.r("thigh_l", -2).r("shin_l", 4)
    return P


@anim("drowned", "watch", 4.0)
def dr_watch(t):
    P = Pose()
    d_base(P, t, 10)
    P.r("head", -6, 0, 22 + 3 * math.sin(t * TAU / 4))
    P.r("neck", 0, 0, 6)
    for side, sg in SIDES:
        P.r(f"arm_{side}", 0, 0, sg * 2)
    return P


@anim("drowned", "walk", 1.6)
def dr_walk(t):
    P = Pose()
    d_base(P, t)
    ph = t / 1.6 * TAU
    for side, sg in SIDES:
        s = math.sin(ph + (0 if sg > 0 else math.pi))
        amp = 20 if sg > 0 else 11          # the right leg drags
        P.r(f"thigh_{side}", -amp * s - 4)
        P.r(f"shin_{side}", max(0, amp * 1.1 * math.sin(ph + (0 if sg > 0 else math.pi) - 1.2)) + 4)
        P.r(f"foot_{side}", -6 * s)
        P.r(f"arm_{side}", 12 * s * 0.6, 0, sg * 4)
        P.r(f"fore_{side}", -6 - 4 * max(0, s))
    P.r("waist", 4, 8 * math.sin(ph), 3 * math.sin(ph))
    P.r("chest", 6, -5 * math.sin(ph), -2 * math.sin(ph))
    P.r("head", 6 + 4 * math.sin(ph * 2), 6 * math.sin(ph), 10 * math.sin(ph * 0.5) + 6 * twitch(t, 3, 0.6, 24))
    P.p("root", 0, abs(math.sin(ph)) * 0.8 - 0.4, 0)
    return P


@anim("drowned", "run", 0.8)
def dr_run(t):
    P = Pose()
    ph = t / 0.8 * TAU
    P.r("jaw", 22 + 8 * math.sin(ph * 2))
    for side, sg in SIDES:
        s = math.sin(ph + (0 if sg > 0 else math.pi))
        P.r(f"thigh_{side}", -38 * s - 10)
        P.r(f"shin_{side}", max(0, 46 * math.sin(ph + (0 if sg > 0 else math.pi) - 1.3)) + 6)
        P.r(f"foot_{side}", -10 * s)
        # arms out in front, grabbing
        P.r(f"arm_{side}", -72 + 14 * s, sg * 6, sg * 10)
        P.r(f"fore_{side}", -18 - 10 * max(0, -s))
        P.r(f"hand_{side}", -20 + 25 * max(0, math.sin(ph * 2 + sg)))
    P.r("waist", 16, 10 * math.sin(ph), 4 * math.sin(ph))
    P.r("chest", 14, -8 * math.sin(ph), -3 * math.sin(ph))
    P.r("head", -12 + 6 * math.sin(ph * 2), 8 * math.sin(ph), 14 * twitch(t, 1, 1.2, 20))
    P.p("root", 0, abs(math.sin(ph)) * 1.6 - 0.8, 0)
    return P


@anim("drowned", "call", 3.0)
def dr_call(t):
    P = Pose()
    d_base(P, t, 0)
    syl = max(0.0, math.sin(t * TAU * 1.4)) ** 2 * (0.6 + 0.4 * math.sin(t * 2.3))
    P.r("jaw", 14 + 30 * syl)
    P.r("head", -24 - 6 * syl, 6 * noise(t, 8, 0.4), 8 * noise(t, 9, 0.3))
    P.r("neck", -10)
    P.r("chest", -4)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -10, 0, sg * (10 + 4 * syl))
        P.r(f"fore_{side}", -16)
        P.r(f"hand_{side}", -10 + 20 * syl)
    return P


@anim("drowned", "turn", 0.85, loop=False, hold=True)
def dr_turn(t):
    """the head first, cracking round, all the way, to look at you over its own back"""
    P = Pose()
    k = ramp(t, 0.05, 0.75)
    jit = (1 - k) * 8 * math.sin(t * 90) * (k > 0.02)
    P.r("head", -6 * k, 170 * k + jit, 6 * k)
    P.r("neck", 0, 14 * k, 0)
    P.r("jaw", 10 + 25 * k)
    for side, sg in SIDES:
        P.r(f"hand_{side}", 30 * k)
        P.r(f"arm_{side}", 0, 0, sg * 8 * k)
    P.r("chest", -4 * k, 6 * k, 0)
    return P


@anim("drowned", "scream", 1.2, loop=False)
def dr_scream(t):
    P = Pose()
    k = ramp(t, 0, 0.15) * (1 - ramp(t, 0.9, 1.2))
    P.r("jaw", 55 * k)
    P.r("head", -22 * k, 10 * k * math.sin(t * 70), 6 * k * math.sin(t * 53))
    P.r("chest", -10 * k)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -30 * k, 0, sg * 34 * k)
        P.r(f"fore_{side}", -20 * k)
        P.r(f"hand_{side}", -30 * k)
    return P


@anim("drowned", "grab", 0.7, loop=False)
def dr_grab(t):
    P = Pose()
    k = ramp(t, 0, 0.12) * (1 - ramp(t, 0.45, 0.7))
    P.r("chest", 16 * k).r("waist", 8 * k)
    P.r("jaw", 40 * k)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -96 * k, -sg * 10 * k, 0)
        P.r(f"fore_{side}", -12 * k)
        P.r(f"hand_{side}", -25 * k + 40 * ramp(t, 0.15, 0.25) * k)
    return P


@anim("drowned", "sink", 2.0, loop=False, hold=True)
def dr_sink(t):
    P = Pose()
    k = ramp(t, 0.1, 1.9)
    P.p("root", 0, -44 * k, 0)
    P.r("head", -30 * k, 0, 10 * k)
    P.r("jaw", 30 * k)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -160 * ramp(t, 0, 0.8), 0, sg * 12)
        P.r(f"hand_{side}", 30 * k * math.sin(t * 9 + sg))
    return P


@anim("drowned", "rise", 2.0, loop=False, hold=True)
def dr_rise(t):
    P = Pose()
    k = ramp(t, 0.0, 1.8)
    P.p("root", 0, -44 * (1 - k), 0)
    P.r("head", 40 * (1 - k), 0, 12 * twitch(t, 3, 2.0, 18))
    P.r("chest", 20 * (1 - k))
    for side, sg in SIDES:
        claw = math.sin(t * 7 + (0 if sg > 0 else 2)) * (1 - k)
        P.r(f"arm_{side}", -130 * (1 - k) + 20 * claw, 0, sg * 16 * (1 - k))
        P.r(f"hand_{side}", 40 * max(0, claw))
    return P


# ============================================================================ the Tide Mother
def tm_base(P, t):
    b = math.sin(t * TAU / 6)
    P.r("body", 2 * noise(t, 1, 0.1), 0, 3 * math.sin(t * TAU / 9))
    P.r("chest", 2 * b, 0, -2 * math.sin(t * TAU / 9))
    P.r("hair_front", 2 * noise(t, 3, 0.15), 0, 2 * noise(t, 4, 0.12))
    P.r("hair_back", -1.5 * noise(t, 5, 0.15), 0, 2 * noise(t, 6, 0.12))
    P.s("hair_pool", 1 + 0.03 * math.sin(t * TAU / 5), 1, 1 + 0.03 * math.sin(t * TAU / 5 + 1))
    for side, sg in SIDES:
        P.r(f"hand_{side}", 4 * noise(t, 10 + sg, 0.4) + 8 * max(0, twitch(t, sg + 3, 0.3, 26)))
    return b


@anim("tide_mother", "idle", 9.0)
def tm_idle(t):
    P = Pose()
    tm_base(P, t)
    P.r("head", 6 + 3 * noise(t, 7, 0.2), 8 * noise(t, 8, 0.12), 10 * math.sin(t * TAU / 9) + 10 * twitch(t, 2, 0.17, 26))
    P.r("neck", 4)
    return P


@anim("tide_mother", "rise", 2.5, loop=False, hold=True)
def tm_rise(t):
    P = Pose()
    tm_base(P, t)
    k = sm(t / 2.4)
    P.p("root", 0, -140 * (1 - k), 0)
    P.p("hair_pool", 0, 140 * (1 - k), 0)
    P.s("hair_pool", 0.3 + 0.7 * k, 1, 0.3 + 0.7 * k)
    P.r("head", 45 * (1 - ramp(t, 1.6, 2.5)), 0, 0)
    P.r("chest", 20 * (1 - k))
    for side, sg in SIDES:
        P.r(f"arm_{side}", -40 * (1 - k), 0, -sg * 20 * (1 - k))
    return P


@anim("tide_mother", "sink", 3.5, loop=False, hold=True)
def tm_sink(t):
    P = Pose()
    tm_base(P, t)
    k = sm(t / 3.3)
    P.p("root", 0, -150 * k, 0)
    P.p("hair_pool", 0, 150 * k, 0)
    P.s("hair_pool", 1 - 0.7 * k, 1, 1 - 0.7 * k)
    P.r("head", -30 * k)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -120 * ramp(t, 0.2, 1.8), 0, sg * 10)
        P.r(f"hand_{side}", 30 * math.sin(t * 6 + sg))
    return P


@anim("tide_mother", "reach", 1.5, loop=False)
def tm_reach(t):
    P = Pose()
    k = ramp(t, 0, 0.35) * (1 - ramp(t, 1.0, 1.5))
    P.r("body", 10 * k).r("chest", 26 * k)
    P.r("head", -16 * k, 0, 0)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -70 * k, -sg * 20 * k, 0)
        P.r(f"fore_{side}", -30 * k)
        P.r(f"hand_{side}", -30 * k + 50 * ramp(t, 0.4, 0.55) * k)
    return P


@anim("tide_mother", "scream", 2.0, loop=False)
def tm_scream(t):
    P = Pose()
    k = ramp(t, 0, 0.25) * (1 - ramp(t, 1.5, 2.0))
    P.r("head", -38 * k, 8 * k * math.sin(t * 60), 6 * k * math.sin(t * 47))
    P.r("neck", -12 * k)
    P.r("chest", -12 * k)
    for side, sg in SIDES:
        P.r(f"arm_{side}", -30 * k, 0, sg * 40 * k)
        P.r(f"fore_{side}", -30 * k)
    return P


if __name__ == "__main__":
    for c in ("drowned", "tide_mother"):
        print(c, G.build(c), "animations")
