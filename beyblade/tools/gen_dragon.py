#!/usr/bin/env python3
"""Generates L-Drago's fire dragon as a GeckoLib model, after the anime: a long red-orange serpent with a crown of
golden flames on its head, swept back horns, a glowing white eye, a jaw full of fangs, flames along its back, four
clawed legs and a burning tail.

The model is a set of parts that the game places along the dragon's spine every frame (client/GeoDragon.java):
  head    the head, looking along +Z (child: jaw, hinged at the back of the mouth)
  segment one ring of the body, 1 block long along Z, drawn once per spine segment and stretched to fit
  leg     a front/back leg hanging from the hip, with three claws
  tail    the fan of flames at the end of the tail (pointing to -Z)

Writes assets/librabeyblade/geo/ldrago_dragon.geo.json and textures/entity/ldrago_dragon.png.
"""
import json
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade')
TW = TH = 64

# texture regions: (u, v, w, h)
SCALE = (0, 0, 32, 32)
BELLY = (32, 0, 16, 16)
FLAME = (32, 16, 32, 16)     # a flame tongue: root at u=0, tip at u=w
HORN = (48, 0, 8, 8)
EYE = (56, 0, 4, 4)
TOOTH = (60, 0, 4, 4)
MOUTH = (56, 4, 8, 4)
MANE = (0, 32, 32, 16)       # golden flame, root at u=0
CLAW = (60, 4, 4, 4)


RES = 4   # texels per model texture unit: the png is drawn at 256x256 for smooth scales and flames


def tex():
    R = RES
    img = np.zeros((TH * R, TW * R, 4), dtype=np.float32)
    rng = np.random.default_rng(7)

    def grid(reg):
        u, v, w, h = reg
        y, x = np.mgrid[0:h * R, 0:w * R].astype(np.float32)
        return (x + 0.5) / R, (y + 0.5) / R, w, h

    def put(reg, arr):
        u, v, w, h = reg
        img[v * R:(v + h) * R, u * R:(u + w) * R] = arr

    def mix(c0, c1, k):
        k = np.clip(k, 0, 1)[..., None]
        return np.array(c0) * (1 - k) + np.array(c1) * k

    # scales: rows of overlapping round scales, dark red where a scale tucks under the next, glowing orange rims
    x, y, w, h = grid(SCALE)
    row = np.floor(y / 4.0)
    sx = (x + np.where(row % 2 == 1, 2.0, 0.0)) % 4.0 - 2.0
    sy = y % 4.0
    d = np.hypot(sx, (sy - 0.2) * 0.95)
    k = np.clip(d / 2.6, 0, 1)
    c = mix((1.0, 0.5, 0.1), (0.62, 0.08, 0.02), k ** 1.4)
    rim = np.exp(-((d - 2.25) / 0.25) ** 2)
    c = c + rim[..., None] * np.array([0.5, 0.42, 0.18])
    c = c * (0.94 + 0.06 * rng.random(c.shape[:2]))[..., None]
    put(SCALE, np.dstack([np.clip(c, 0, 1), np.ones(c.shape[:2])]))
    # belly plates: golden bands with soft darker seams
    x, y, w, h = grid(BELLY)
    seam = np.abs((y % 4.0) - 2.0) / 2.0
    c = mix((0.92, 0.48, 0.1), (1.0, 0.85, 0.42), np.clip((1 - seam) * 2.2, 0, 1))
    put(BELLY, np.dstack([c, np.ones(c.shape[:2])]))

    def flame(reg, c_root, c_mid, c_tip):
        x, y, w, h = grid(reg)
        s = x / w
        q = np.abs(y / h - 0.5) * 2.0
        half = (1.0 - s ** 2.2) * (0.86 + 0.14 * np.sin(s * 9.0 + y * 0.9))
        inside = q < half
        core = np.clip(1.0 - q / np.maximum(half, 1e-3), 0, 1)
        c = np.where((s < 0.5)[..., None], mix(c_root, c_mid, s * 2), mix(c_mid, c_tip, (s - 0.5) * 2))
        c = c * (0.72 + 0.28 * core[..., None]) + np.array([1.0, 0.97, 0.75]) * (0.3 * core * (1 - s))[..., None]
        # soft edge
        edge = np.clip((half - q) / 0.18, 0, 1)
        alpha = np.clip(1.8 * (1.0 - s ** 3), 0, 1) * (0.55 + 0.45 * core) * edge * inside
        put(reg, np.dstack([np.clip(c, 0, 1), alpha]))

    flame(FLAME, (1.0, 0.85, 0.3), (1.0, 0.45, 0.06), (0.85, 0.12, 0.02))
    flame(MANE, (1.0, 0.98, 0.75), (1.0, 0.8, 0.22), (1.0, 0.42, 0.05))
    x, y, w, h = grid(HORN)
    c = mix((1.0, 0.92, 0.65), (0.92, 0.5, 0.12), x / w)
    put(HORN, np.dstack([c, np.ones(c.shape[:2])]))
    x, y, w, h = grid(EYE)
    d = np.hypot(x - 2, y - 2) / 2
    put(EYE, np.dstack([mix((1, 1, 1), (1.0, 0.85, 0.5), d), np.ones(d.shape)]))
    x, y, w, h = grid(TOOTH)
    put(TOOTH, np.dstack([mix((1.0, 0.98, 0.9), (0.9, 0.78, 0.55), y / h), np.ones(x.shape)]))
    x, y, w, h = grid(CLAW)
    put(CLAW, np.dstack([mix((1.0, 0.9, 0.62), (0.55, 0.3, 0.1), y / h), np.ones(x.shape)]))
    x, y, w, h = grid(MOUTH)
    put(MOUTH, np.dstack([mix((0.6, 0.06, 0.02), (0.3, 0.02, 0.01), np.abs(y / h - 0.5) * 2), np.ones(x.shape)]))
    out = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')
    out.save(os.path.join(ROOT, 'textures', 'entity', 'ldrago_dragon.png'))


def faces(reg, flip=False):
    u, v, w, h = reg
    f = {}
    for side in ('north', 'south', 'east', 'west', 'up', 'down'):
        if side in ('east', 'west', 'up', 'down') and reg in (FLAME, MANE):
            # the length of a flame runs along Z: put the root-to-tip gradient along it
            f[side] = {'uv': [u + w, v] if (side == 'west') != flip else [u, v], 'uv_size': [-w, h] if (side == 'west') != flip else [w, h]}
        elif reg in (FLAME, MANE):
            f[side] = {'uv': [u, v + h // 2 - 1], 'uv_size': [3, 2]}
        else:
            f[side] = {'uv': [u, v], 'uv_size': [w, h]}
    return f


def cube(origin, size, reg, pivot=None, rot=None, inflate=0.0, flip=False):
    c = {'origin': [round(x, 3) for x in origin], 'size': [round(x, 3) for x in size], 'uv': faces(reg, flip)}
    if rot is not None:
        c['pivot'] = [round(x, 3) for x in (pivot or origin)]
        c['rotation'] = [round(x, 2) for x in rot]
    if inflate:
        c['inflate'] = inflate
    return c


def plate(root, length, height, pitch, yaw, reg, roll=0.0, thick=0.6):
    """A flat flame along -Z from root, pitched up (deg) and turned sideways (deg)."""
    x, y, z = root
    return cube([x - thick / 2, y - height / 2, z - length], [thick, height, length], reg, pivot=[x, y, z], rot=[-pitch, -yaw, roll])


def head():
    cubes = []
    # skull and snout (looking along +Z)
    cubes.append(cube([-5.5, -3, -4], [11, 9, 11], SCALE))
    cubes.append(cube([-4, -2, 7], [8, 5, 11], SCALE))
    cubes.append(cube([-3.5, 2.5, 7], [7, 1.5, 9], SCALE, pivot=[0, 3, 7], rot=[-8, 0, 0]))
    cubes.append(cube([-3, -1.5, 17.5], [6, 4, 2], SCALE))
    # nostrils, brow ridges
    for sd in (-1, 1):
        cubes.append(cube([sd * 2.2 - 0.6, 2.2, 18], [1.2, 1.2, 1.2], MOUTH))
        cubes.append(cube([sd * 4.2 - 1.8, 4.8, 2], [3.6, 2, 7], SCALE, pivot=[sd * 4.2, 5.8, 5.5], rot=[-12, sd * -10, sd * -8]))
        # the eye: white, glowing (the renderer lights it up)
        cubes.append(cube([sd * 5.4 - 0.6, 2.4, 3.2], [1.2, 1.6, 3.4], EYE, inflate=0.05))
        # cheek blades
        cubes.append(plate([sd * 5.2, 0.5, 0.5], 9, 3, -5, sd * -28, FLAME))
        cubes.append(plate([sd * 4.5, -2.2, 1.5], 7, 2.5, -20, sd * -22, FLAME))
        # horns, swept back and up
        cubes.append(cube([sd * 3.6 - 1, 5, -14], [2, 2, 15], HORN, pivot=[sd * 3.6, 6, 0], rot=[-28, sd * 16, 0]))
        cubes.append(cube([sd * 3.6 - 0.6, 5.3, -20], [1.2, 1.2, 7], HORN, pivot=[sd * 3.6, 6, 0], rot=[-34, sd * 18, 0]))
        # upper fangs
        for k in range(4):
            cubes.append(cube([sd * 3.2 - 0.4, -3.6, 9 + k * 2.4], [0.8, 1.8, 0.8], TOOTH))
    # the crown of golden flames (the anime close-up): long tongues sweeping back from the top of the head
    mane = [  # (side offset, height, pitch, yaw, length, height)
        (0, 6.5, 32, 0, 22, 5), (-1.5, 6.2, 44, -14, 19, 4.5), (1.5, 6.2, 44, 14, 19, 4.5),
        (-2.5, 5.5, 22, -26, 20, 4.5), (2.5, 5.5, 22, 26, 20, 4.5), (-3.5, 4.5, 10, -40, 17, 4), (3.5, 4.5, 10, 40, 17, 4),
        (-4.5, 3, -4, -52, 14, 3.5), (4.5, 3, -4, 52, 14, 3.5), (0, 5, 58, 0, 15, 4), (-1, 4, 15, -8, 24, 5), (1, 4, 15, 8, 24, 5),
        (-4.5, 0.5, -15, -60, 11, 3), (4.5, 0.5, -15, 60, 11, 3), (-2, 6.5, 66, -20, 12, 3.5), (2, 6.5, 66, 20, 12, 3.5),
    ]
    for sx, sy, p, yw, ln, hh in mane:
        cubes.append(plate([sx, sy, -1.5], ln, hh, p, yw, MANE))
    # beard flames under the jaw hinge
    for sd in (-1, 1):
        cubes.append(plate([sd * 2.5, -4, 2], 9, 2.5, -30, sd * -18, FLAME))
    jaw = [
        cube([-3.4, -2, 0], [6.8, 2.2, 11.5], SCALE),
        cube([-2.8, -0.2, 0.5], [5.6, 0.6, 10.5], MOUTH),
    ]
    for sd in (-1, 1):
        for k in range(4):
            jaw.append(cube([sd * 2.6 - 0.35, 0.2, 2.5 + k * 2.4], [0.7, 1.6, 0.7], TOOTH))
    return cubes, jaw


def segment():
    # one ring of the body, -0.5..0.5 block along Z, 0.875 block wide
    c = [
        # a rounded body: a box and the same box turned 45 degrees make an eight-sided cross-section
        cube([-6.6, -5.3, -8.5], [13.2, 11, 17], SCALE),
        cube([-5, -5, -8.4], [10, 10, 16.8], SCALE, pivot=[0, 0, 0], rot=[0, 0, 45]),
        cube([-5.2, -7, -8], [10.4, 2.2, 16], BELLY),
        # flames up the back (the dorsal crest) and along the flanks
        plate([0, 5.5, 6], 15, 7, 38, 0, FLAME),
        plate([-4.5, 3.5, 4], 10, 3.5, 22, -38, FLAME, roll=-35),
        plate([4.5, 3.5, 4], 10, 3.5, 22, 38, FLAME, roll=35),
    ]
    return c


def leg():
    # hanging from the hip at the origin, pointing down, the foot forward (+Z)
    return [
        cube([-2.5, -8, -2.5], [5, 9, 5], SCALE, pivot=[0, 0, 0], rot=[-25, 0, 0]),
        cube([-2, -13, 0.5], [4, 7, 4], SCALE),
        cube([-2.5, -14.5, 0], [5, 2, 6], SCALE),
        cube([-2.6, -13.5, 6], [1, 1, 3.5], CLAW, pivot=[-2, -13, 6], rot=[20, 15, 0]),
        cube([-0.5, -13.5, 6], [1, 1, 4], CLAW, pivot=[0, -13, 6], rot=[20, 0, 0]),
        cube([1.6, -13.5, 6], [1, 1, 3.5], CLAW, pivot=[2, -13, 6], rot=[20, -15, 0]),
        plate([0, -3, -1], 8, 3, 30, 180, FLAME),
    ]


def tail():
    c = []
    for k, (p, yw, ln) in enumerate([(10, 0, 26), (18, -20, 22), (18, 20, 22), (2, -38, 18), (2, 38, 18), (30, 0, 16), (-8, 0, 18)]):
        c.append(plate([0, 0, 2], ln, 6 if k == 0 else 5, p, yw, FLAME))
    return c


def main():
    tex()
    hc, jc = head()
    bones = [
        {'name': 'head', 'pivot': [0, 0, 0], 'cubes': hc},
        {'name': 'jaw', 'parent': 'head', 'pivot': [0, -2, 0], 'cubes': jc},
        {'name': 'segment', 'pivot': [0, 0, 0], 'cubes': segment()},
        {'name': 'leg', 'pivot': [0, 0, 0], 'cubes': leg()},
        {'name': 'tail', 'pivot': [0, 0, 0], 'cubes': tail()},
    ]
    geo = {
        'format_version': '1.12.0',
        'minecraft:geometry': [{
            'description': {'identifier': 'geometry.ldrago_dragon', 'texture_width': TW, 'texture_height': TH,
                            'visible_bounds_width': 8, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1, 0]},
            'bones': bones,
        }],
    }
    with open(os.path.join(ROOT, 'geo', 'ldrago_dragon.geo.json'), 'w') as f:
        json.dump(geo, f, indent=1)
    print('dragon:', sum(len(b['cubes']) for b in bones), 'cubes')


if __name__ == '__main__':
    main()
