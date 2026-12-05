#!/usr/bin/env python3
"""Generates the bit-beast spirits of Storm Pegasus, Rock Leone and Earth Eagle as GeckoLib models.

  pegasus_spirit  a glowing blue-white winged horse: body, neck and head with a flowing mane, two-part legs with
                  hooves, a long flowing tail and two big feathered wings (inner and outer part, for the flap)
  leone_lion      a golden lion: body, head with a hinged jaw full of fangs, a thick mane all around the head,
                  two-part legs with clawed paws and a tail with a tuft
  eagle_spirit    Earth Eagle's violet eagle: a white head on a ruff with a hooked beak and red eyes, wide two-part
                  wings with spread finger feathers, a white fan tail and taloned legs

Every bone is a part the game places and moves itself every frame (client/GeoSpirit.java): the legs gallop, the
wings beat, the mane and tail stream back, the lion opens its jaw to roar.

Units are model pixels (16 = 1 block); +Z is forward, +Y up. Rotations here are plain right-handed angles in
degrees (X first, then Y, then Z) and are turned into what GeckoLib expects when written.

Writes assets/librabeyblade/geo/{pegasus_spirit,leone_lion}.geo.json and textures/entity/{same}.png.
"""
import json
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade')
TW = TH = 64
RES = 4

# texture regions (u, v, w, h), the same layout for both spirits
SKIN = (0, 0, 32, 32)
STRAND = (0, 32, 32, 16)     # hair / mane strand, root at u=0, tip at u=w
FEATHER = (32, 16, 32, 16)   # feather (Pegasus) / fur tuft (Leone), root at u=0
PALE = (32, 0, 16, 16)       # belly
HARD = (48, 0, 8, 8)         # hoof / claw
EYE = (56, 0, 4, 4)
TOOTH = (60, 0, 4, 4)
MOUTH = (56, 4, 8, 4)
NOSE = (48, 8, 8, 8)
FEATHER_V = (32, 32, 12, 16)  # feather lying flat: drawn along v, rounded at both ends, shaft down the middle
HAIR_V = (44, 32, 12, 16)     # a flat tuft of hair along v
MANE_BASE = (0, 48, 32, 16)   # solid mass of hair under the strands
LONG = (STRAND, FEATHER)


def mix(c0, c1, k):
    k = np.clip(k, 0, 1)[..., None]
    return np.array(c0, dtype=np.float32) * (1 - k) + np.array(c1, dtype=np.float32) * k


def texture(name, pal, seed):
    R = RES
    img = np.zeros((TH * R, TW * R, 4), dtype=np.float32)
    rng = np.random.default_rng(seed)

    def grid(reg):
        u, v, w, h = reg
        y, x = np.mgrid[0:h * R, 0:w * R].astype(np.float32)
        return (x + 0.5) / R, (y + 0.5) / R, w, h

    def put(reg, rgb, a=None):
        u, v, w, h = reg
        if a is None:
            a = np.ones(rgb.shape[:2], dtype=np.float32)
        img[v * R:(v + h) * R, u * R:(u + w) * R] = np.dstack([np.clip(rgb, 0, 1), np.clip(a, 0, 1)])

    # skin / coat: soft light-to-shade gradient with fine flowing streaks (hair direction) and a glowing sheen
    x, y, w, h = grid(SKIN)
    streak = 0.5 + 0.5 * np.sin(x * 2.1 + np.sin(y * 0.45) * 2.0 + rng.random() * 6)
    shade = 0.5 + 0.5 * np.sin(y / h * math.pi)
    c = mix(pal['skin_dark'], pal['skin'], shade * 0.8 + 0.2 * streak)
    sheen = np.exp(-((y / h - 0.35) / 0.12) ** 2) * 0.25
    c = c + sheen[..., None] * np.array(pal['glow'])
    c = c * (0.95 + 0.05 * rng.random(c.shape[:2]))[..., None]
    put(SKIN, c)
    x, y, w, h = grid(PALE)
    put(PALE, mix(pal['skin'], pal['pale'], 0.6 + 0.4 * np.sin(y / h * math.pi)))

    def strand(reg, c_root, c_mid, c_tip, waves, round_tip):
        x, y, w, h = grid(reg)
        s = x / w
        q = np.abs(y / h - 0.5) * 2.0
        if round_tip:
            # a feather: full width along the vane, rounded at the tip, a bright shaft down the middle
            half = np.sqrt(np.clip(1.0 - np.clip((s - 0.75) / 0.25, 0, 1) ** 2, 0, 1)) * (0.8 + 0.2 * np.minimum(s * 6, 1))
        else:
            half = (1.0 - s ** 2.4) * (0.82 + 0.18 * np.sin(s * waves + y * 0.9))
        inside = q < half
        core = np.clip(1.0 - q / np.maximum(half, 1e-3), 0, 1)
        c = np.where((s < 0.5)[..., None], mix(c_root, c_mid, s * 2), mix(c_mid, c_tip, (s - 0.5) * 2))
        # hair lines along the strand
        lines = 0.85 + 0.15 * np.sin(y * 7.0 + np.sin(x * 0.7) * 1.5)
        c = c * lines[..., None] * (0.8 + 0.2 * core[..., None]) + np.array([1, 1, 1]) * (0.25 * core * (1 - s))[..., None]
        if round_tip:
            shaft = np.exp(-(q / 0.08) ** 2) * (1 - s) * 0.5
            barbs = 0.9 + 0.1 * np.sin((x - q * 3.0) * 6.0)
            c = c * barbs[..., None] + shaft[..., None]
        edge = np.clip((half - q) / 0.2, 0, 1)
        alpha = np.clip(1.6 * (1.0 - s ** 3), 0, 1) * (0.6 + 0.4 * core) * edge * inside
        if round_tip:
            alpha = (0.8 + 0.2 * core) * edge * inside
        put(reg, c, alpha)

    strand(STRAND, pal['hair_root'], pal['hair_mid'], pal['hair_tip'], 9.0, False)
    strand(FEATHER, pal['feather_root'], pal['feather_mid'], pal['feather_tip'], 7.0, pal['feathers'])
    x, y, w, h = grid(HARD)
    put(HARD, mix(pal['hard'], pal['hard_dark'], y / h))
    # the eye: a dark pupil in a bright coloured iris, a dark rim and a white glint, so it reads on any coat
    x, y, w, h = grid(EYE)
    d = np.hypot(x - 2, (y - 2) * 0.9) / 2
    c = mix(pal['eye'], pal['eye_dark'], np.clip((d - 0.15) / 0.75, 0, 1))
    c = np.where((d < 0.32)[..., None], np.array(pal['pupil'], dtype=np.float32), c)
    c = np.where((d > 0.88)[..., None], np.array(pal['eye_rim'], dtype=np.float32), c)
    glint = np.hypot(x - 1.35, y - 1.3) < 0.42
    c = np.where(glint[..., None], np.array([1.0, 1.0, 1.0], dtype=np.float32), c)
    put(EYE, c)
    x, y, w, h = grid(TOOTH)
    put(TOOTH, mix((1.0, 0.99, 0.94), (0.92, 0.85, 0.7), y / h))
    x, y, w, h = grid(MOUTH)
    put(MOUTH, mix((0.62, 0.08, 0.05), (0.3, 0.02, 0.02), np.abs(y / h - 0.5) * 2))
    x, y, w, h = grid(NOSE)
    put(NOSE, mix(pal['nose'], pal['skin_dark'], np.hypot(x - 4, y - 4) / 5.6))
    def flat(reg, c_mid, c_edge, feather):
        x, y, w, h = grid(reg)
        s = y / h                        # along the length
        q = np.abs(x / w - 0.5) * 2.0    # across
        end = np.minimum(s, 1 - s) * 2.0
        half = np.sqrt(np.clip(end * (2.2 if feather else 1.6), 0, 1))
        if not feather:
            half = half * (0.8 + 0.2 * np.sin(s * 11.0 + x))
        inside = q < half
        core = np.clip(1.0 - q / np.maximum(half, 1e-3), 0, 1)
        c = mix(c_edge, c_mid, core)
        lines = 0.88 + 0.12 * np.sin((y - q * (3.0 if feather else 0.5)) * 6.0)
        c = c * lines[..., None]
        if feather:
            c = c + (np.exp(-(q / 0.08) ** 2) * 0.35)[..., None]
        edge = np.clip((half - q) / 0.2, 0, 1)
        put(reg, c, (0.88 + 0.12 * core) * edge * inside)

    flat(FEATHER_V, pal['feather_mid'], pal['feather_tip'], pal['feathers'])
    flat(HAIR_V, pal['hair_mid'], pal['hair_root'], False)
    x, y, w, h = grid(MANE_BASE)
    lines = 0.8 + 0.2 * np.sin(x * 3.0 + np.sin(y * 0.8) * 2.0)
    put(MANE_BASE, mix(pal['hair_root'], pal['hair_mid'], 0.5 + 0.5 * np.sin(y / h * math.pi)) * lines[..., None])
    out = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')
    out.save(os.path.join(ROOT, 'textures', 'entity', name + '.png'))


def faces(reg, flip=False):
    u, v, w, h = reg
    f = {}
    for side in ('north', 'south', 'east', 'west', 'up', 'down'):
        if reg in LONG and side in ('east', 'west', 'up', 'down'):
            # the length of a strand runs along Z: root-to-tip gradient along it
            back = (side == 'west') != flip
            f[side] = {'uv': [u + w, v] if back else [u, v], 'uv_size': [-w, h] if back else [w, h]}
        elif reg in LONG:
            f[side] = {'uv': [u, v + h // 2 - 1], 'uv_size': [3, 2]}
        else:
            f[side] = {'uv': [u, v], 'uv_size': [w, h]}
    return f


def cube(origin, size, reg, pivot=None, rot=None, inflate=0.0):
    c = {'origin': [round(x, 3) for x in origin], 'size': [round(x, 3) for x in size], 'uv': faces(reg)}
    if rot is not None:
        c['pivot'] = [round(x, 3) for x in (pivot or origin)]
        # GeckoLib mirrors X and negates the X and Y angles when it bakes: this keeps the shape as meant (mirrored)
        c['rotation'] = [round(-rot[0], 2), round(rot[1], 2), round(-rot[2], 2)]
    if inflate:
        c['inflate'] = inflate
    return c


def strand(root, length, width, lift, turn, reg=STRAND, roll=0.0, thick=0.5, flat=False):
    """A strand / feather running back (-Z) from root, its end lifted up (deg) and turned to +X (deg).
    flat: thin in Y (seen from above / the front) instead of thin in X (seen from the side)."""
    x, y, z = root
    if flat:
        reg = FEATHER_V if reg == FEATHER else (HAIR_V if reg == STRAND else reg)
        o, s = [x - width / 2, y - thick / 2, z - length], [width, thick, length]
    else:
        o, s = [x - thick / 2, y - width / 2, z - length], [thick, width, length]
    return cube(o, s, reg, pivot=[x, y, z], rot=[lift, -turn, roll])


def rounded(o, s, reg, k=0.72):
    """A box plus a thinner copy turned 45 degrees around Z: an eight-sided body."""
    cx, cy = o[0] + s[0] / 2, o[1] + s[1] / 2
    d = min(s[0], s[1]) * k
    return [cube(o, s, reg), cube([cx - d / 2, cy - d / 2, o[2] + 0.3], [d, d, s[2] - 0.6], reg, pivot=[cx, cy, 0], rot=[0, 0, 45])]


# ---------------------------------------------------------------------------------------------------- Pegasus
NECK_TILT = 38.0
NECK_LEN = 11.0


def peg_body():
    c = rounded([-4, -4.5, -10.5], [8, 9, 21], SKIN)
    c += rounded([-3.6, -4.2, 8.5], [7.2, 8.4, 4], SKIN)      # chest
    c += rounded([-4.1, -4, -12.5], [8.2, 8.2, 3], SKIN)      # rump
    c.append(cube([-3, -5.2, -8], [6, 1.5, 16], PALE))        # belly
    # shoulder and hip muscles
    for sd in (-1, 1):
        c.append(cube([sd * 3.6 - 1.2, -3.5, 5], [2.4, 6, 6], SKIN, pivot=[sd * 3.6, 0, 8], rot=[-10, 0, 0]))
        c.append(cube([sd * 3.6 - 1.3, -3, -11], [2.6, 7, 7], SKIN))
    return c


def peg_head():
    c = []
    t = math.radians(NECK_TILT)
    # the neck, leaning forward from the withers
    c.append(cube([-2.3, -1, -2.8], [4.6, NECK_LEN + 1.5, 5.6], SKIN, pivot=[0, 0, 0], rot=[NECK_TILT, 0, 0]))
    c.append(cube([-1.8, -0.5, -1.5], [3.6, NECK_LEN, 4.2], PALE, pivot=[0, 0, 0], rot=[NECK_TILT + 6, 0, 0]))
    top = (0.0, NECK_LEN * math.cos(t), NECK_LEN * math.sin(t))
    hy, hz = top[1] + 0.5, top[2] - 0.5
    piv = [0, hy, hz]
    nod = 28.0  # the face points forward and down
    c.append(cube([-2.6, hy - 2.2, hz - 1.5], [5.2, 5.2, 6], SKIN, pivot=piv, rot=[nod, 0, 0]))
    c.append(cube([-2.0, hy - 2.0, hz + 4.3], [4.0, 4.0, 5.2], SKIN, pivot=piv, rot=[nod, 0, 0]))
    c.append(cube([-2.2, hy - 2.4, hz + 8.8], [4.4, 3.6, 1.8], NOSE, pivot=piv, rot=[nod, 0, 0]))
    for sd in (-1, 1):
        c.append(cube([sd * 2.6 - 0.4, hy + 0.3, hz + 1.3], [0.8, 1.8, 2.1], EYE, pivot=piv, rot=[nod, 0, 0]))
        # brow over the eye
        c.append(cube([sd * 2.55 - 0.45, hy + 2.1, hz + 1.0], [0.9, 0.6, 2.6], SKIN, pivot=piv, rot=[nod, 0, 0]))
        c.append(cube([sd * 1.6 - 0.7, hy + 2.6, hz - 0.8], [1.4, 3.4, 1.4], SKIN, pivot=[sd * 1.6, hy + 2.8, hz - 0.1], rot=[nod - 30, 0, sd * -12]))
    # forelock
    c.append(strand([0, hy + 3.0, hz + 0.5], 5, 2.4, -150 + nod, 0, roll=0))
    # the mane: long strands along the back of the neck, streaming back and up
    nb = (0.0, math.sin(t), -math.cos(t))   # back of the neck
    for i in range(9):
        s = 1.0 + i * 1.25
        p = [0.0, s * math.cos(t) + nb[1] * 2.6, s * math.sin(t) + nb[2] * 2.6]
        for sd in (-1, 1):
            c.append(strand([sd * 0.7, p[1], p[2]], 9 + (i % 3) * 1.5, 2.8, 12 + i * 2.5, sd * (14 + (i % 2) * 8), roll=sd * 8))
    return c


def peg_thigh():
    return [
        cube([-1.7, -7.5, -1.9], [3.4, 8.5, 3.8], SKIN),
        cube([-1.3, -8.3, -1.4], [2.6, 2.0, 2.8], SKIN),
    ]


def peg_shin():
    c = [
        cube([-1.0, -6.6, -1.0], [2.0, 6.8, 2.0], SKIN),
        cube([-1.25, -7.2, -1.2], [2.5, 1.4, 2.6], SKIN),
        cube([-1.4, -8.6, -1.3], [2.8, 1.5, 3.0], HARD),
    ]
    # feathering above the hoof
    for sd in (-1, 1):
        c.append(strand([sd * 0.6, -6.4, -0.6], 3.0, 1.6, -60, sd * 25, reg=FEATHER, roll=0))
    return c


def peg_tail():
    c = [cube([-1.0, -1.0, -3.0], [2.0, 2.0, 3.2], SKIN, pivot=[0, 0, 0], rot=[25, 0, 0])]
    for k, (lift, turn, ln, wd) in enumerate([(-20, 0, 17, 4.0), (-12, -14, 15, 3.4), (-12, 14, 15, 3.4), (-32, -8, 14, 3.0),
                                               (-32, 8, 14, 3.0), (-5, 0, 13, 3.2), (-45, 0, 12, 2.6)]):
        c.append(strand([0, 0, -1.5], ln, wd, lift, turn, roll=turn * 0.6))
    return c


WING_IN = 11.0
WING_OUT = 10.0


def peg_wing_in():
    """Right wing, inner half: from the shoulder out along +X."""
    c = [cube([0, -1.0, -1.6], [WING_IN, 2.0, 3.4], SKIN), cube([0, -0.6, 1.4], [WING_IN - 1, 1.2, 1.2], PALE),
         cube([0.5, -0.35, -9.0], [WING_IN - 0.5, 0.7, 8.0], PALE)]   # the broad inner wing under the feathers
    for i in range(6):
        x = 1.0 + i * 1.9
        c.append(strand([x, 0.2, 1.4], 6.0 + i * 0.5, 3.2, 2, -4 - i * 2, reg=FEATHER, flat=True))
        c.append(strand([x + 0.8, -0.4, 0.8], 10.0 + i * 0.6, 3.4, -2, -3 - i * 2.5, reg=FEATHER, flat=True))
    return c


def peg_wing_out():
    """Right wing, outer half: from the wrist out along +X, the long flight feathers fanning out."""
    c = [cube([0, -0.8, -1.2], [WING_OUT, 1.6, 2.6], SKIN),
         cube([0.0, -0.3, -8.0], [WING_OUT * 0.8, 0.6, 7.2], PALE, pivot=[0, 0, -1.0], rot=[0, -12, 0])]
    for i in range(7):
        x = 0.4 + i * 1.55
        c.append(strand([x, 0.0, 0.9], 12.0 + i * 1.1, 3.0, 0, -6 - i * 9.0, reg=FEATHER, flat=True))
        c.append(strand([x + 0.4, 0.4, 1.0], 6.0 + i * 0.4, 2.6, 2, -4 - i * 8.0, reg=FEATHER, flat=True))
    c.append(strand([WING_OUT - 0.5, 0.0, 0.4], 15.0, 2.8, 0, -70, reg=FEATHER, flat=True))
    c.append(strand([WING_OUT - 0.5, -0.2, 0.0], 13.0, 2.6, 0, -86, reg=FEATHER, flat=True))
    return c


# ---------------------------------------------------------------------------------------------------- Leone
def lion_body():
    c = rounded([-5, -4.6, -10.5], [10, 9.6, 20], SKIN)
    c += rounded([-5.6, -5, 5], [11.2, 10.6, 7], SKIN)          # heavy chest and shoulders
    c += rounded([-4.8, -4.2, -12.5], [9.6, 8.6, 3.5], SKIN)    # haunches
    c.append(cube([-3.6, -5.6, -9], [7.2, 1.6, 17], PALE))
    for sd in (-1, 1):
        c.append(cube([sd * 4.8 - 1.4, -4, 4], [2.8, 7.5, 7], SKIN))
        c.append(cube([sd * 4.4 - 1.5, -3.5, -12], [3.0, 7.5, 8], SKIN))
    # the mane reaches back over the shoulders and under the chest
    for i in range(5):
        for sd in (-1, 1):
            c.append(strand([sd * (2.0 + i * 0.6), 4.2 - i * 0.2, 9.0], 7.0 + i, 3.4, 18 - i * 6, sd * (20 + i * 9), roll=sd * 20))
    for sd in (-1, 0, 1):
        c.append(strand([sd * 2.0, -5.0, 10.5], 6.0, 3.0, -35, sd * 15, flat=True))
    return c


def lion_head():
    c = [
        cube([-4.2, -3.6, -1.0], [8.4, 7.6, 7.0], SKIN),
        cube([-3.0, -3.4, 5.6], [6.0, 4.6, 4.6], SKIN),
        cube([-3.0, 0.9, 5.0], [6.0, 1.4, 5.2], SKIN, pivot=[0, 1.6, 5], rot=[-8, 0, 0]),
        cube([-1.6, -0.2, 9.9], [3.2, 2.4, 1.0], NOSE),
        cube([-3.6, 2.8, 0.5], [7.2, 1.8, 2.4], SKIN),   # heavy brow
    ]
    for sd in (-1, 1):
        c.append(cube([sd * 2.3 - 1.25, 1.9, 5.9], [2.5, 1.9, 0.8], EYE))
        c.append(cube([sd * 2.3 - 1.5, 3.7, 5.5], [3.0, 1.0, 1.5], SKIN, pivot=[sd * 2.3, 4.2, 6.2], rot=[0, 0, sd * -12]))
        c.append(cube([sd * 3.1 - 1.0, 3.6, -0.6], [2.0, 2.2, 1.0], SKIN, pivot=[sd * 3.1, 4, 0], rot=[-10, 0, sd * -20]))
        # upper fangs
        c.append(cube([sd * 2.0 - 0.4, -5.2, 8.4], [0.8, 2.2, 0.8], TOOTH))
        for k in range(3):
            c.append(cube([sd * 2.4 - 0.3, -4.2, 5.4 + k * 1.0], [0.6, 1.0, 0.6], TOOTH))
        # cheek whisker pads
        c.append(cube([sd * 1.6 - 1.2, -2.6, 8.6], [2.4, 1.8, 1.6], PALE))
    c.append(cube([-2.6, -3.6, 5.2], [5.2, 0.4, 5.0], MOUTH))
    return c


def lion_jaw():
    c = [
        cube([-2.7, -2.2, -0.5], [5.4, 2.2, 9.6], SKIN),
        cube([-2.2, -0.1, 0.0], [4.4, 0.4, 9.0], MOUTH),
        cube([-2.4, -2.7, 0.5], [4.8, 0.8, 8.0], PALE),
    ]
    for sd in (-1, 1):
        c.append(cube([sd * 1.8 - 0.4, 0.2, 7.6], [0.8, 1.8, 0.8], TOOTH))
        for k in range(3):
            c.append(cube([sd * 2.2 - 0.3, 0.2, 3.6 + k * 1.1], [0.6, 0.9, 0.6], TOOTH))
    return c


def lion_mane():
    """A full mane all around the head: a solid mass of hair, rings of thick strands splaying out and back, a crown."""
    c = rounded([-6.2, -5.4, -4.5], [12.4, 12.4, 5.5], MANE_BASE, k=0.85)
    c += rounded([-5.0, -4.2, -7.5], [10.0, 10.0, 3.5], MANE_BASE, k=0.85)
    for ring, (r, n, lift, ln, wd, z) in enumerate([(3.6, 14, 62, 9.0, 4.2, 1.0), (3.0, 12, 34, 12.0, 4.6, -1.5), (2.2, 10, 14, 13.0, 4.2, -3.0)]):
        for i in range(n):
            a = 360.0 * (i + 0.5 * ring) / n
            ar = math.radians(a)
            root = [r * math.cos(ar), r * math.sin(ar) + 0.8, z]
            c.append(cube([root[0] - wd / 2, root[1] - 0.3, root[2] - ln], [wd, 0.6, ln], HAIR_V, pivot=root,
                          rot=[lift + (i % 3) * 5, 0, a - 90]))
    # tufts over the forehead
    for sd in (-1, 0, 1):
        c.append(strand([sd * 1.6, 4.2, 1.5], 7.0, 3.2, 40, sd * 18, roll=sd * 15))
    return c


def lion_thigh():
    return [
        cube([-2.2, -7.0, -2.4], [4.4, 8.0, 4.8], SKIN),
        cube([-1.8, -7.8, -1.9], [3.6, 2.0, 3.8], SKIN),
    ]


def lion_shin():
    c = [
        cube([-1.5, -5.8, -1.5], [3.0, 6.0, 3.0], SKIN),
        cube([-1.9, -7.4, -1.6], [3.8, 1.8, 4.4], SKIN),     # the paw
    ]
    for k in (-1, 0, 1):
        c.append(cube([k * 1.2 - 0.3, -7.6, 2.6], [0.6, 0.8, 1.4], HARD, pivot=[k * 1.2, -7.2, 2.6], rot=[25, 0, 0]))
    return c


def lion_tail():
    c = [cube([-0.8, -0.8, -13], [1.6, 1.6, 13.2], SKIN)]
    for k, (lift, turn) in enumerate([(0, 0), (25, -20), (25, 20), (-25, -15), (-25, 15), (50, 0)]):
        c.append(strand([0, 0, -12.5], 4.0, 2.4, lift, turn, reg=STRAND, roll=turn))
    return c


# ---------------------------------------------------------------------------------------------------- Earth Eagle
EW_IN = 14.0
EW_OUT = 13.0


def eagle_body():
    """A sleek violet body, the breast full, the back covered in overlapping feathers."""
    c = rounded([-3.6, -3.2, -9.0], [7.2, 6.4, 17.0], SKIN)
    c += rounded([-3.3, -3.4, 5.0], [6.6, 6.6, 4.0], SKIN)          # full breast
    c.append(cube([-2.6, -3.9, -6.0], [5.2, 1.2, 12.0], SKIN))
    # back feathers lying over the body, rows of them from the shoulders to the tail
    for i in range(4):
        for sd in (-1, 1):
            c.append(strand([sd * 1.6, 3.0 - i * 0.2, 6.0 - i * 3.6], 6.0, 3.2, 6, sd * 8, reg=FEATHER, flat=True))
    # breast feathers, ragged, pointing back over the belly
    for i in range(3):
        for sd in (-1, 0, 1):
            c.append(strand([sd * 1.8, -3.4 - i * 0.1, 7.0 - i * 3.2], 5.0, 2.6, -8, sd * 10, reg=FEATHER, flat=True))
    return c


def eagle_head():
    """The white head on a thick ruff, the hooked beak and the fierce red eyes under a heavy brow.
    Built at the neck root (origin), facing +Z."""
    c = rounded([-2.5, -2.4, -1.5], [5.0, 4.8, 4.0], PALE)          # neck
    c.append(cube([-2.2, -1.7, 2.2], [4.4, 4.0, 4.4], PALE))         # skull
    c.append(cube([-1.8, -1.8, 6.0], [3.6, 2.8, 1.4], PALE))         # face
    # the beak: a strong hooked one
    c.append(cube([-0.8, -0.8, 7.0], [1.6, 1.8, 2.0], HARD))
    c.append(cube([-0.65, -0.1, 8.5], [1.3, 1.2, 1.2], HARD, pivot=[0, 1.0, 8.5], rot=[28, 0, 0]))
    c.append(cube([-0.5, -1.3, 9.0], [1.0, 1.0, 0.8], HARD, pivot=[0, -0.5, 9.0], rot=[40, 0, 0]))
    c.append(cube([-0.7, -1.5, 7.1], [1.4, 0.7, 1.6], HARD))        # lower beak
    for sd in (-1, 1):
        c.append(cube([sd * 2.2 - 0.35, 0.3, 4.4], [0.7, 1.0, 1.4], EYE))
        # the brow over the eye, pulled down at the front: a hard stare
        c.append(cube([sd * 1.9 - 0.8, 1.3, 3.6], [1.6, 0.8, 3.0], PALE, pivot=[sd * 1.9, 1.7, 5.0], rot=[-14, 0, sd * 10]))
    # the ruff: white feathers all round the neck, swept back
    for i in range(12):
        a = 360.0 * i / 12
        ar = math.radians(a)
        root = [2.2 * math.cos(ar), 2.2 * math.sin(ar), 0.5]
        c.append(strand(root, 4.5 + (i % 2) * 1.0, 4.0, 8.0 * math.sin(ar) + 6, -12.0 * math.cos(ar), roll=a - 90))
    # crest feathers on the back of the head
    for sd in (-1, 0, 1):
        c.append(strand([sd * 1.0, 2.2, 3.0], 3.5, 2.6, 18, sd * 14, roll=sd * 10))
    return c


def eagle_wing_in():
    """Right wing, inner half: from the shoulder out along +X, coverts over the long secondaries."""
    c = [cube([0, -0.9, -1.2], [EW_IN, 1.8, 3.0], SKIN), cube([0.3, -0.3, -12.0], [EW_IN - 0.3, 0.6, 11.3], SKIN)]
    for i in range(8):
        x = 0.6 + i * 1.75
        c.append(strand([x, -0.5, 0.6], 16.0 + (i % 2) * 1.0, 3.8, -1, -2 - i * 0.6, reg=FEATHER, flat=True))   # secondaries
        c.append(strand([x + 0.6, 0.3, 1.4], 5.5, 3.0, 3, -3, reg=FEATHER, flat=True))                          # coverts
        c.append(strand([x + 0.3, 0.6, 1.6], 3.0, 2.6, 4, -2, reg=FEATHER, flat=True))
    return c


def eagle_wing_out():
    """Right wing, outer half: the primaries fanning out, the long tips spread like fingers."""
    c = [cube([0, -0.7, -1.0], [EW_OUT, 1.4, 2.4], SKIN),
         cube([0.0, -0.3, -10.5], [EW_OUT * 0.8, 0.6, 10.0], SKIN, pivot=[0, 0, -1.0], rot=[0, -10, 0])]
    for i in range(8):
        x = 0.4 + i * 1.6
        c.append(strand([x, -0.3, 0.9], 16.0 + i * 0.9, 3.6, 0, -4 - i * 7.0, reg=FEATHER, flat=True))
        c.append(strand([x + 0.4, 0.4, 1.1], 5.0, 2.6, 2, -3 - i * 6.0, reg=FEATHER, flat=True))
    # the finger feathers at the tip
    for k, turn in enumerate((-62, -74, -86, -98)):
        c.append(strand([EW_OUT - 1.2 + k * 0.4, -0.1 + k * 0.1, 0.4 - k * 0.3], 19.0 - k * 1.2, 3.0, 0, turn, reg=FEATHER, flat=True))
    return c


def eagle_tail():
    """A white fan tail, the feathers spread wide."""
    c = [cube([-1.6, -0.8, -2.5], [3.2, 1.6, 3.0], PALE)]
    for k in range(9):
        turn = -40 + k * 10.0
        c.append(strand([0, 0, -1.5], 14.0 - abs(k - 4) * 0.7, 4.0, 4, turn, roll=0, flat=True))
    return c


def eagle_leg():
    """A feathered thigh, a yellow shank and four hooked talons, tucked back in flight."""
    c = [cube([-1.3, -3.2, -1.3], [2.6, 3.6, 2.6], SKIN),
         cube([-0.6, -5.8, -0.6], [1.2, 2.8, 1.2], HARD)]
    for k, turn in enumerate((-25, 0, 25)):
        c.append(cube([-0.3, -6.3, 0.0], [0.6, 0.6, 2.0], HARD, pivot=[0, -6.0, 0.0], rot=[30, turn, 0]))
    c.append(cube([-0.3, -6.3, -1.8], [0.6, 0.6, 1.8], HARD, pivot=[0, -6.0, 0.0], rot=[-30, 0, 0]))
    for sd in (-1, 1):
        c.append(strand([sd * 0.8, -1.5, 0.5], 4.0, 2.2, -40, sd * 20, reg=FEATHER, roll=0))
    return c


def mirror(cubes):
    """The same part on the other side (X mirrored), as real geometry so the faces stay the right way round."""
    out = []
    for c in cubes:
        m = json.loads(json.dumps(c))
        m['origin'][0] = round(-(c['origin'][0] + c['size'][0]), 3)
        if 'pivot' in m:
            m['pivot'][0] = round(-c['pivot'][0], 3)
            rx, ry, rz = c['rotation']
            m['rotation'] = [rx, round(-ry, 2), round(-rz, 2)]
        out.append(m)
    return out


def write(name, bones, pal, seed):
    texture(name, pal, seed)
    geo = {
        'format_version': '1.12.0',
        'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + name, 'texture_width': TW, 'texture_height': TH,
                            'visible_bounds_width': 6, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1, 0]},
            'bones': [{'name': n, 'pivot': [0, 0, 0], 'cubes': c} for n, c in bones],
        }],
    }
    with open(os.path.join(ROOT, 'geo', name + '.geo.json'), 'w') as f:
        json.dump(geo, f, indent=1)
    print(name + ':', sum(len(c) for _, c in bones), 'cubes')


PEGASUS = {
    'skin': (0.9, 0.96, 1.0), 'skin_dark': (0.48, 0.7, 1.0), 'pale': (1.0, 1.0, 1.0), 'glow': (0.6, 0.85, 1.0),
    'hair_root': (1.0, 1.0, 1.0), 'hair_mid': (0.7, 0.88, 1.0), 'hair_tip': (0.3, 0.6, 1.0),
    'feather_root': (1.0, 1.0, 1.0), 'feather_mid': (0.85, 0.94, 1.0), 'feather_tip': (0.45, 0.72, 1.0), 'feathers': True,
    'hard': (0.8, 0.9, 1.0), 'hard_dark': (0.5, 0.65, 0.9), 'nose': (0.7, 0.82, 1.0),
    'eye': (0.2, 0.55, 1.0), 'eye_dark': (0.05, 0.2, 0.7), 'pupil': (0.02, 0.04, 0.15), 'eye_rim': (0.1, 0.15, 0.35),
}
EAGLE = {
    'skin': (0.56, 0.44, 0.96), 'skin_dark': (0.27, 0.17, 0.62), 'pale': (0.97, 0.95, 1.0), 'glow': (0.75, 0.65, 1.0),
    'hair_root': (1.0, 1.0, 1.0), 'hair_mid': (0.93, 0.9, 1.0), 'hair_tip': (0.74, 0.66, 1.0),
    'feather_root': (0.32, 0.22, 0.75), 'feather_mid': (0.55, 0.43, 0.96), 'feather_tip': (0.8, 0.72, 1.0), 'feathers': True,
    'hard': (0.78, 0.72, 0.86), 'hard_dark': (0.36, 0.3, 0.48), 'nose': (0.5, 0.4, 0.6),
    'eye': (1.0, 0.32, 0.45), 'eye_dark': (0.6, 0.05, 0.2), 'pupil': (0.08, 0.0, 0.05), 'eye_rim': (0.25, 0.1, 0.35),
}
LEONE = {
    'skin': (1.0, 0.86, 0.3), 'skin_dark': (0.88, 0.55, 0.08), 'pale': (1.0, 0.96, 0.7), 'glow': (1.0, 0.95, 0.6),
    'hair_root': (0.95, 0.6, 0.1), 'hair_mid': (1.0, 0.78, 0.2), 'hair_tip': (1.0, 0.92, 0.5),
    'feather_root': (1.0, 0.85, 0.3), 'feather_mid': (1.0, 0.75, 0.2), 'feather_tip': (0.9, 0.55, 0.1), 'feathers': False,
    'hard': (1.0, 0.97, 0.88), 'hard_dark': (0.8, 0.72, 0.55), 'nose': (0.45, 0.25, 0.12),
    'eye': (0.6, 1.0, 0.3), 'eye_dark': (0.2, 0.6, 0.1), 'pupil': (0.05, 0.08, 0.02), 'eye_rim': (0.3, 0.15, 0.05),
}


def main():
    write('pegasus_spirit', [('body', peg_body()), ('head', peg_head()), ('thigh', peg_thigh()), ('shin', peg_shin()),
                             ('tail', peg_tail()),
                             ('wing_in_a', peg_wing_in()), ('wing_out_a', peg_wing_out()),
                             ('wing_in_b', mirror(peg_wing_in())), ('wing_out_b', mirror(peg_wing_out()))], PEGASUS, 11)
    write('leone_lion', [('body', lion_body()), ('head', lion_head()), ('jaw', lion_jaw()), ('mane', lion_mane()),
                         ('thigh', lion_thigh()), ('shin', lion_shin()), ('tail', lion_tail())], LEONE, 13)
    write('eagle_spirit', [('body', eagle_body()), ('head', eagle_head()), ('tail', eagle_tail()), ('leg', eagle_leg()),
                           ('wing_in_a', eagle_wing_in()), ('wing_out_a', eagle_wing_out()),
                           ('wing_in_b', mirror(eagle_wing_in())), ('wing_out_b', mirror(eagle_wing_out()))], EAGLE, 17)


if __name__ == '__main__':
    main()
