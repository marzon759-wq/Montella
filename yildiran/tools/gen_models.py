"""Kaan (human form), Yildiran (storm form), their first person arms, the Rustling and the Boiler Giant.
Original designs. Every biped shares one bone set, so gen_anims.py can drive all of them."""
import os, sys
import numpy as np
from boxkit import Model, Mat, rgb
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/yildiran')

SKIN = Mat('#e9b48c', '#d99a70', '#b87552', '#6b3a2a', 'skin')
HAIR = Mat('#2f7f86', '#17474f', '#0c2a33', '#061419', 'hair')
STREAK = Mat('#ffffff', '#cfeef0', '#8cc2cb', '#416a75', 'hair')
COAT = Mat('#34407e', '#222a5c', '#151a3d', '#090b1e', 'cloth')
SHIRT = Mat('#4a4f63', '#33374a', '#212433', '#0e1019', 'cloth')
PANTS = Mat('#8d8a94', '#6b6873', '#484652', '#201e28', 'cloth')
SCARF = Mat('#ffd35c', '#dca22a', '#a06a14', '#4d2f08', 'cloth')
WRAP = Mat('#efe6d2', '#cfc3a8', '#9b8d72', '#544a38', 'coil')
BOOT = Mat('#5b4a44', '#3d302d', '#271d1c', '#100b0b', 'cloth')
BRASS = Mat('#ffe08a', '#c9942f', '#83561a', '#3a240a', 'metal')
CORE = Mat('#ffffff', '#38e6ff', '#1899c9', '#0a4a70', 'glow', True)
VIO = Mat('#ffffff', '#a66bff', '#6a35d0', '#2c1168', 'glow', True)
ARM = Mat('#4b58b8', '#2b3380', '#191d50', '#080a22', 'plate')
ARM2 = Mat('#2d3154', '#1c1f3a', '#101225', '#05060f', 'plate')
FLEX = Mat('#23263a', '#151726', '#0b0c16', '#030407', 'cloth')
COIL = Mat('#ffc37a', '#c9713a', '#87401f', '#3a180b', 'coil')
BONE = Mat('#fffbe8', '#dcd3b4', '#a2977a', '#4a4232', 'plate')
MANE = Mat('#ffffff', '#d9ccff', '#9d83ec', '#4b2fa0', 'hair')
RUST = Mat('#c8743c', '#8d4525', '#5a2816', '#24100a', 'rust')
IRON = Mat('#6d6a70', '#4a474f', '#2f2c34', '#131117', 'metal')
EMBER = Mat('#fff2b0', '#ff7a1c', '#c93a08', '#5a1402', 'glow', True)


def skeleton(m, hip=14, sh=22, head=24, ax=5, lx=2):
    m.bone('root', (0, 0, 0))
    m.bone('body', (0, hip, 0), 'root')
    m.bone('torso', (0, hip, 0), 'body')
    m.bone('head', (0, head, 0), 'torso')
    for s, x in (('_r', -1), ('_l', 1)):
        m.bone('arm' + s, (x * ax, sh, 0), 'torso')
        m.bone('forearm' + s, (x * (ax + 1), sh - 5, 0), 'arm' + s)
        m.bone('leg' + s, (x * lx, hip, 0), 'body')
        m.bone('shin' + s, (x * lx, hip / 2, 0), 'leg' + s)


def fill(im, gl, x0, y0, x1, y1, c, glow=False):
    im[y0:y1, x0:x1] = rgb(c); gl[y0:y1, x0:x1] = glow


def kaan_face(im, gl):  # 16x16: sharp eyes, thick brows, a plaster over the nose
    im[:] = rgb('#dda077'); im[13:] = rgb('#c1835d'); im[:, :1] = rgb('#c1835d'); im[:, -1:] = rgb('#c1835d')
    for x, f in ((2, 1), (10, -1)):
        fill(im, gl, x, 6, x + 4, 7, '#0b1c22')
        fill(im, gl, x, 7, x + 4, 10, '#f6fbff')
        ix = x + 1 if f > 0 else x + 1
        fill(im, gl, ix, 7, ix + 2, 10, '#1ba6bd'); fill(im, gl, ix, 7, ix + 1, 8, '#ffffff'); fill(im, gl, ix + 1, 8, ix + 2, 9, '#083440')
        fill(im, gl, x, 4, x + 4, 5, '#0f333a')
    fill(im, gl, 6, 9, 10, 11, '#efe6d2'); fill(im, gl, 7, 9, 9, 11, '#d4c5a4')
    fill(im, gl, 6, 13, 10, 14, '#7c3f30')


def human_arm(m, s, x, sh=22):
    m.box('arm' + s, (x - 1.75, sh - 5, -1.75), (3.5, 6, 3.5), SKIN)
    m.box('arm' + s, (x - 2, sh - .5, -2), (4, 2, 4), COAT)
    m.box('forearm' + s, (x - 1.6, sh - 9, -1.6), (3.2, 4.4, 3.2), WRAP)
    m.box('forearm' + s, (x - 1.75, sh - 11.3, -1.75), (3.5, 2.6, 3.5), SKIN)
    m.box('forearm' + s, (x - 1.95, sh - 9.6, -1.95), (3.9, .9, 3.9), BRASS)


def kaan():
    m = Model('kaan', 3); skeleton(m)
    m.bone('scarf', (0, 23, 2), 'torso'); m.bone('scarf2', (0, 18, 3), 'scarf')
    m.bone('hair', (0, 32, 0), 'head')
    m.bone('coat', (0, 14, 1.5), 'torso')
    # torso: vest over a shirt, tapered
    m.box('torso', (-3.5, 14, -1.75), (7, 4, 3.5), SHIRT)
    m.box('torso', (-4, 18, -2), (8, 6, 4), SHIRT)
    for x in (-4.3, 1.6): m.box('torso', (x, 14, -2.35), (2.7, 9.7, 4.7), COAT)
    m.box('torso', (-4, 14.2, 1.6), (8, 9.6, .8), COAT)
    m.box('torso', (-3.8, 13.4, -2.1), (7.6, 1.4, 4.2), BOOT); m.box('torso', (-1, 13.3, -2.5), (2, 1.6, .6), BRASS)
    m.box('torso', (-1.25, 18.7, -2.6), (2.5, 2.5, .8), BRASS, rot=(0, 0, 45)); m.box('torso', (-.75, 19.2, -2.9), (1.5, 1.5, .6), CORE, rot=(0, 0, 45))
    m.box('coat', (-4.2, 7, 1.7), (4, 7.4, .7), COAT, rot=(6, 0, -5), pivot=(0, 14, 2)); m.box('coat', (.2, 7, 1.7), (4, 7.4, .7), COAT, rot=(6, 0, 5), pivot=(0, 14, 2))
    # scarf
    m.box('torso', (-3, 22.7, -2.7), (6, 2.2, 5.4), SCARF)
    m.box('torso', (-3.4, 22.2, -3), (3, 1.8, 2.4), SCARF, rot=(0, 0, 14))
    m.box('scarf', (.4, 17.5, 2.6), (2.6, 6.4, .6), SCARF); m.box('scarf2', (.6, 11.5, 2.65), (2.2, 6.4, .5), SCARF)
    # head
    m.box('head', (-4, 24, -4), (8, 8, 8), SKIN, decal={'north': kaan_face})
    m.box('head', (-4.3, 27, -1.5), (8.6, 5.5, 5.8), HAIR); m.box('head', (-4.2, 30.6, -4.4), (8.4, 2, 8.6), HAIR)
    m.box('head', (-4.1, 24.4, 2.6), (8.2, 4, 1.7), HAIR)
    for x, l, r, mt in ((-3.6, 3.2, 14, HAIR), (-1.5, 2.6, 6, HAIR), (.3, 3.8, -10, STREAK), (2.2, 3, -20, HAIR)):  # fringe
        m.box('head', (x, 32 - l, -4.8), (2, l, 1), mt, rot=(-6, 0, r))
    for x, y, z, l, rx, rz, mt in ((-3, 31, -2, 4, -35, 24, HAIR), (0, 31.5, -2.5, 4.6, -30, -6, STREAK), (2.4, 31, -1.5, 4, -38, -26, HAIR),
                                   (-3.4, 30.5, 1.5, 4.6, 48, 26, HAIR), (0, 31, 2, 5, 52, 0, HAIR), (3, 30.5, 1.5, 4.6, 48, -26, HAIR),
                                   (-2, 27, 3.5, 4, 108, 14, HAIR), (2, 27, 3.5, 4, 108, -14, HAIR)):
        m.box('hair', (x - 1.3, y, z - 1.3), (2.6, l, 2.6), mt, rot=(-rx, 0, rz), pivot=(x, y, z))
        # a thinner tip carries the point on
        m.box('hair', (x - .7, y + l - .4, z - .7), (1.4, 1.9, 1.4), mt, rot=(-rx, 0, rz), pivot=(x, y, z))
    for s, x in (('_r', -1), ('_l', 1)):
        human_arm(m, s, x * 6)
        c = x * 2
        m.box('leg' + s, (c - 1.9, 6.6, -2), (3.8, 7.6, 4), PANTS); m.box('shin' + s, (c - 2.15, 3, -2.2), (4.3, 4.4, 4.4), PANTS)
        m.box('shin' + s, (c - 1.9, 0, -2.2), (3.8, 3.6, 4.2), BOOT); m.box('shin' + s, (c - 1.9, 0, -3.5), (3.8, 1.8, 1.6), BOOT)
        m.box('shin' + s, (c - 2.1, 2.6, -2.4), (4.2, .8, 4.6), BRASS)
    m.build(A)


def storm_arm(m, s, x, d, sh=24):
    """gauntlet: a coil wound over a forearm drum, a slab fist with glowing knuckles, a spark fork at the elbow"""
    m.box('arm' + s, (x - 1.9, sh - 6, -1.9), (3.8, 7, 3.8), FLEX)
    m.box('arm' + s, (x - 2.3, sh - 4.6, -2.3), (4.6, 1, 4.6), BRASS)
    f = 'forearm' + s
    m.box(f, (x - 2.6, sh - 12, -2.6), (5.2, 6.6, 5.2), COIL)
    m.box(f, (x - 3.2, sh - 6.6, -3.2), (6.4, 1.5, 6.4), ARM)
    m.box(f, (x + d * 2.4 - .6, sh - 12.5, -2.2), (1.2, 7.4, 4.4), ARM)
    m.box(f, (x + d * 3 - .4, sh - 11, -.5), (.8, 5, 1), CORE)
    m.box(f, (x - 3.4, sh - 17.2, -3.6), (6.8, 5.6, 7.2), ARM)
    m.box(f, (x - 3.7, sh - 12.6, -3.9), (7.4, 1.3, 7.8), BRASS)
    m.box(f, (x - 3.1, sh - 18.2, -3.2), (6.2, 1.2, 6.4), ARM2)
    for z in (-2.7, -.65, 1.4): m.box(f, (x - 2.4, sh - 18.6, z), (4.8, .7, 1.3), CORE)
    m.box(f, (x - d * 4.2 - .8, sh - 15.6, -1.4), (1.6, 3, 2.8), ARM2)
    for z in (1, -2.2): m.box(f, (x - .6, sh - 6.4, z + .6 + 1.6), (1.2, 5, 1.2), BRASS, rot=(-32, 0, 0), pivot=(x, sh - 6, 2))



def yildiran():
    m = Model('yildiran', 5); skeleton(m, 15, 24, 26, 6, 2.4)
    m.bone('jaw', (0, 27.5, 1), 'head'); m.bone('mane', (0, 33, 2), 'head'); m.bone('mane2', (0, 29, 5), 'mane')
    m.bone('tail', (0, 15, 2), 'body'); m.bone('tail2', (0, 13, 8), 'tail'); m.bone('tail3', (0, 11, 14), 'tail2')
    m.bone('rods', (0, 25, 2), 'torso'); m.bone('core', (0, 21.5, -3), 'torso')
    # trunk
    m.box('torso', (-3.2, 14.5, -2), (6.4, 4.5, 4), FLEX)
    for y in (15, 16.7): m.box('torso', (-2.6, y, -2.5), (5.2, 1.3, 1), ARM2)
    m.box('torso', (-5.2, 18.6, -3), (10.4, 6.8, 6), ARM)
    m.box('torso', (-5, 20, -3.8), (4.4, 5, 1.4), ARM, rot=(0, 12, 6)); m.box('torso', (.6, 20, -3.8), (4.4, 5, 1.4), ARM, rot=(0, -12, -6))
    m.box('torso', (-3.8, 25, -2.6), (7.6, 1.6, 5.4), BRASS)
    m.box('core', (-2, 19.5, -4.4), (4, 4, 1.4), BRASS, rot=(0, 0, 45)); m.box('core', (-1.3, 20.2, -4.9), (2.6, 2.6, 1.2), CORE, rot=(0, 0, 45))
    m.box('torso', (-3.8, 13.6, -2.4), (7.6, 1.7, 4.8), BRASS)
    m.box('body', (-1.5, 10, -2.9), (3, 4.4, .9), ARM); m.box('body', (-4.4, 10.5, -1.8), (.9, 4, 3.6), ARM, rot=(0, 0, -10)); m.box('body', (3.5, 10.5, -1.8), (.9, 4, 3.6), ARM, rot=(0, 0, 10))
    # back: two coil rods with glowing caps
    for x in (-1, 1):
        r = -x * 20
        m.box('rods', (x * 3 - .9, 23, 2.4), (1.8, 8.5, 1.8), COIL, rot=(-24, 0, r), pivot=(x * 3, 23, 3))
        m.box('rods', (x * 3 - 1.4, 31, 1.9), (2.8, 1, 2.8), BRASS, rot=(-24, 0, r), pivot=(x * 3, 23, 3))
        m.box('rods', (x * 3 - .9, 32, 2.4), (1.8, 1.8, 1.8), CORE, rot=(-24, 0, r), pivot=(x * 3, 23, 3))
    # head: a ram-like storm beast mask, long brow plate, no nose; violet eyes; separate toothed jaw
    m.box('head', (-3.6, 27.6, -3.6), (7.2, 6, 7.4), ARM2)
    m.box('head', (-2.6, 28.2, -7), (5.2, 3, 4), ARM); m.box('head', (-1.6, 28.6, -8), (3.2, 2, 1.4), BRASS)
    m.box('head', (-3.9, 31, -5.4), (7.8, 2, 6), ARM, rot=(-14, 0, 0)); m.box('head', (-.9, 30.6, -7.2), (1.8, 4, 8.4), BRASS, rot=(-14, 0, 0))
    for x in (-1, 1):
        m.box('head', (x * 2.75 - 1.05, 30, -4.5), (2.1, 1.3, 1.4), VIO, rot=(0, 0, x * 16))
        # horns curl back, down and forward
        px, py, pz = x * 3.8, 32, -.5
        for i, (dy, dz, ln, a) in enumerate(((1, 1, 4.6, 40), (2.6, 4, 4.4, 100), (.6, 6.8, 4, 160), (-3, 6.4, 3.4, 215))):
            w = 2.6 - i * .45
            m.box('head', (px + x * (i * .75) - w / 2, py + dy - w / 2, pz + dz - ln / 2), (w, w, ln), BONE if i < 3 else CORE, rot=(a - 60, 0, 0))
        for z in (-6.6, -5, -3.6): m.box('head', (x * 2.2 - .35, 27.3, z), (.7, 1.2, .8), BONE)
        for z in (-6.2, -4.6): m.box('jaw', (x * 1.9 - .35, 27.1, z), (.7, 1.2, .8), BONE)
    m.box('jaw', (-2.3, 25.6, -6.6), (4.6, 1.6, 7), ARM2); m.box('jaw', (-1.4, 25, -7), (2.8, 1.4, 2.4), BRASS)
    m.box('head', (-1.8, 27.2, -5.8), (3.6, .5, 4.4), CORE)
    m.box('torso', (-2, 25.4, -1.8), (4, 3, 3.8), FLEX)
    for x, y, z, l, rx, rz in ((-2, 33, 0, 5, -38, 14), (0, 33.6, -1, 6, -30, 0), (2, 33, 0, 5, -38, -14), (-2.4, 32, 3, 7, -66, 12), (0, 32.6, 3, 8, -62, 0), (2.4, 32, 3, 7, -66, -12)):
        m.box('mane', (x - 1.3, y, z - 1.1), (2.6, l, 2.2), MANE, rot=(rx, 0, rz), pivot=(x, y, z))
        m.box('mane', (x - .7, y + l - .4, z - .6), (1.4, 2.4, 1.2), VIO, rot=(rx, 0, rz), pivot=(x, y, z))
    for x, l in ((-2.2, 7), (0, 9), (2.2, 7)):
        m.box('mane2', (x - 1.2, 29 - l, 4), (2.4, l + 1, 1.8), MANE, rot=(14, 0, x * 3), pivot=(x, 29, 5))
        m.box('mane2', (x - .6, 27 - l, 4.3), (1.2, 2.4, 1.2), VIO, rot=(14, 0, x * 3), pivot=(x, 29, 5))
    # cable tail with an earthing prong
    m.box('tail', (-1.2, 13.6, 2), (2.4, 2.4, 6.4), COIL, rot=(18, 0, 0), pivot=(0, 15, 2)); m.box('tail2', (-1, 11.7, 8), (2, 2, 6.4), COIL, rot=(14, 0, 0), pivot=(0, 13, 8))
    m.box('tail3', (-1.6, 9.6, 13.4), (3.2, 2.6, 2), BRASS)
    for x in (-1.5, .7): m.box('tail3', (x, 10.4, 15), (.8, 1, 4), CORE)
    for s, x in (('_r', -1), ('_l', 1)):
        m.box('arm' + s, (x * 7.6 - 2.9, 23.2, -3.2), (5.8, 3.4, 6.4), ARM, rot=(0, 0, -x * 14)); m.box('arm' + s, (x * 8 - 2.2, 26, -2.4), (4.4, 1.2, 4.8), BRASS, rot=(0, 0, -x * 14))
        storm_arm(m, s, x * 7.6, x)
        c = x * 2.4
        m.box('leg' + s, (c - 2, 7, -2.1), (4, 8.4, 4.2), FLEX); m.box('leg' + s, (c - 2.4, 9, -2.7), (4.8, 5.4, 3), ARM)
        k = 'shin' + s
        m.box(k, (c - 2.1, 6.2, -3.2), (4.2, 2.8, 2), BRASS); m.box(k, (c - 1.9, 1.5, -2), (3.8, 6, 4), COIL)
        m.box(k, (c - 2.4, 1.6, -2.8), (4.8, 5, 2.2), ARM); m.box(k, (c - 2.5, 0, -3.4), (5, 2.2, 6), ARM2)
        for q in (-1.9, 0, 1.9): m.box(k, (c + q - .6, 0, -4.8), (1.2, 1.4, 1.8), BONE)
    m.build(A)


def fp():
    for n, fn in (('kaan_fp', lambda m, s, x: human_arm(m, s, x * 6)), ('yildiran_fp', lambda m, s, x: storm_arm(m, s, x * 7.6, x, 22))):
        m = Model(n, 5); m.bone('root', (0, 0, 0))
        for s, x in (('_r', -1), ('_l', 1)):
            m.bone('arm' + s, (x * 6, 22, 0), 'root'); m.bone('forearm' + s, (x * 6, 17, 0), 'arm' + s); fn(m, s, x)
        m.build(A)


def rustling():
    m = Model('rustling', 9); skeleton(m, 11, 19, 20, 5, 2.4); m.bone('jaw', (0, 20.5, -2), 'head')
    m.box('torso', (-3, 11, -2), (6, 4, 4), IRON); m.box('torso', (-4.6, 14, -3.4), (9.2, 6.6, 7), RUST)
    m.box('torso', (-2, 15.6, -3.9), (4, 2.6, .8), EMBER)
    for x in (-2.6, -.6, 1.4): m.box('torso', (x, 15, -4.4), (1, 3.8, .7), IRON)
    m.box('torso', (1.6, 19, 1), (2.4, 6, 2.4), IRON, rot=(-20, 0, -14)); m.box('torso', (-3.6, 19, 1), (2, 4, 2), IRON, rot=(-26, 0, 18))
    m.box('head', (-3, 20.6, -6), (6, 4, 6.4), RUST); m.box('jaw', (-3.3, 18.6, -6.4), (6.6, 2.2, 6), IRON)
    for x in (-2.2, 1): m.box('head', (x, 22, -6.4), (1.2, 1.2, .6), EMBER)
    for x in (-2.7, -1.2, .4, 1.9): m.box('head', (x, 19.8, -6.3), (.8, 1.2, .8), BONE)
    m.box('head', (-3.4, 24.2, -5), (6.8, .9, 5.6), IRON)
    for s, x, w in (('_r', -1, 5.6), ('_l', 1, 3)):
        c = x * 6.4
        m.box('arm' + s, (c - 1.6, 13.6, -1.6), (3.2, 6.4, 3.2), IRON); m.box('arm' + s, (c - 2.2, 18, -2.2), (4.4, 2.6, 4.4), RUST)
        m.box('forearm' + s, (c - w / 2, 6, -w / 2), (w, 8, w), RUST)
        for q in (-1, .4): m.box('forearm' + s, (c + q * w * .4, 2.4, -w / 2), (1, 4, 1.4), BONE)
        c = x * 2.4
        m.box('leg' + s, (c - 1.5, 5, -1.5), (3, 6.4, 3), IRON); m.box('shin' + s, (c - 1.8, 0, -2.6), (3.6, 5.6, 4.4), RUST)
    m.build(A)


def giant():
    m = Model('boiler_giant', 13); skeleton(m, 18, 38, 42, 13, 6); m.bone('jaw', (0, 25, -9), 'torso')
    m.box('body', (-8, 14, -6), (16, 6, 12), IRON)
    m.box('torso', (-11, 20, -9), (22, 20, 18), RUST); m.box('torso', (-12, 38, -10), (24, 4, 20), IRON); m.box('torso', (-12, 19, -10), (24, 3, 20), IRON)
    m.box('torso', (-7, 25, -9.8), (14, 8, 1.2), EMBER); m.box('jaw', (-8, 22.5, -11.4), (16, 3, 3), IRON)
    for x in (-6.5, -3.2, .2, 3.6): m.box('jaw', (x, 25, -11), (2.4, 3.6, 1.6), BONE); m.box('torso', (x + .6, 30.6, -11), (2.4, 3.6, 1.6), BONE)
    m.box('torso', (-8, 33.4, -11.4), (16, 2.6, 3), IRON)
    for x, h in ((-6, 14), (4, 19)):
        m.box('torso', (x - 2.5, 40, 4), (5, h, 5), IRON, rot=(-12, 0, 0)); m.box('torso', (x - 3, 39 + h, 3.5), (6, 2, 6), RUST, rot=(-12, 0, 0), pivot=(x, 40 + h / 2, 6.5)); m.box('torso', (x - 1.6, 40.8 + h, 5), (3.2, .8, 3.2), EMBER, rot=(-12, 0, 0), pivot=(x, 40 + h / 2, 6.5))
    m.box('head', (-4, 41, -9), (8, 6, 8), IRON); m.box('head', (-5, 46, -10), (10, 2, 10), RUST); m.box('head', (-3, 43.4, -9.6), (6, 1.4, 1), EMBER)
    for s, x in (('_r', -1), ('_l', 1)):
        c = x * 15.5
        m.box('arm' + s, (c - 5, 34, -6), (10, 9, 12), RUST); m.box('arm' + s, (c - 3, 27, -3), (6, 9, 6), IRON)
        m.box('forearm' + s, (c - 4.5, 14, -4.5), (9, 19, 9), RUST, pivot=(c, 33, 0)); m.box('forearm' + s, (c - 5, 26, -5), (10, 2, 10), IRON)
        m.box('forearm' + s, (c - 6.5, 5, -8), (13, 10, 16), IRON); m.box('forearm' + s, (c - 5.5, 8, -8.6), (11, 3, 17.2), EMBER)
        c = x * 6
        m.box('leg' + s, (c - 3.5, 9, -3.5), (7, 10, 7), IRON); m.box('shin' + s, (c - 4.5, 0, -6), (9, 10, 11), RUST); m.box('shin' + s, (c - 5, 0, -7), (10, 3, 13), IRON)
    m.build(A)


if __name__ == '__main__':
    kaan(); yildiran(); fp(); rustling(); giant()
