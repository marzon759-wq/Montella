"""Generates the stock track and bottom of every bey as a GeckoLib model, after the box photos of the toys.

Every bey has two bones, `<kind>_track` and `<kind>_tip` (the common beys share `common_track` and one
`common_tip_<f|sf|d|s>` per tip). Units: 16 model pixels = 1 mesh unit = the metal wheel's radius. The track is drawn
8 px tall and the bottom 6 px tall, with y = 0 at the part's foot; the game stretches them to the room the bey
leaves under its wheel (client/GeoParts.java).

Round parts are regular polygons made of rotated boxes (n/2 boxes, each turned 360/n degrees from the last),
hexagonal blocks are the same with n = 6. Colours come from a palette texture: every cube face points at one cell.

Writes assets/librabeyblade/geo/bey_bottoms.geo.json and textures/entity/bey_bottoms.png.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade')
CELL = 4
COLS = 16
PALETTE = []


def col(rgb):
    """Palette cell of a colour (0xRRGGBB): its texture region."""
    if rgb not in PALETTE:
        PALETTE.append(rgb)
    i = PALETTE.index(rgb)
    return ((i % COLS) * CELL + 1, (i // COLS) * CELL + 1)


def shade(rgb, k):
    r, g, b = (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255
    return (min(255, int(r * k)) << 16) | (min(255, int(g * k)) << 8) | min(255, int(b * k))


def box(origin, size, rgb, rot=0.0, pivot_y=None):
    u, v = col(rgb)
    face = {'uv': [u, v], 'uv_size': [1, 1]}
    c = {'origin': [round(x, 3) for x in origin], 'size': [round(max(x, 0.01), 3) for x in size],
         'uv': {s: dict(face) for s in ('north', 'south', 'east', 'west', 'up', 'down')}}
    if rot:
        c['pivot'] = [0, round(pivot_y if pivot_y is not None else origin[1], 3), 0]
        c['rotation'] = [0, round(rot, 2), 0]
    return c


def ring(r, y0, y1, rgb, n=12, phase=0.0):
    """A regular n-gon prism round the axis, r = inradius (distance to the flat faces)."""
    w = 2 * r * math.tan(math.pi / n)
    return [box([-r, y0, -w / 2], [2 * r, y1 - y0, w], rgb, rot=phase + k * 360.0 / n) for k in range(n // 2)]


def hexa(R, y0, y1, rgb, phase=0.0):
    """Hexagonal prism, R = corner radius."""
    return ring(R * math.cos(math.pi / 6), y0, y1, rgb, 6, phase)


def cone(r0, r1, y0, y1, rgb, steps=3, n=12):
    out = []
    for i in range(steps):
        a = i / steps
        b = (i + 1) / steps
        r = r0 + (r1 - r0) * (a + b) / 2
        out += ring(r, y0 + (y1 - y0) * a, y0 + (y1 - y0) * b, rgb, n)
    return out


def tab(angle, r0, r1, y0, y1, w, rgb):
    """A block standing out from the axis at angle (deg), from radius r0 to r1."""
    return [box([r0, y0, -w / 2], [r1 - r0, y1 - y0, w], rgb, rot=angle, pivot_y=y0)]


def ball(r, y0, y1, rgb, steps=5):
    """The lower half of a ball: widest at y1, closing to a small contact at y0."""
    out = []
    h = y1 - y0
    for i in range(steps):
        a = (i + 0.5) / steps
        rr = r * math.sqrt(max(0.05, 1 - (1 - a) ** 2))
        out += ring(rr, y0 + h * i / steps, y0 + h * (i + 1) / steps, rgb)
    return out


# ------------------------------------------------------------------ the stock parts (track 8 px, bottom 6 px)

def pegasus():
    blue, dark, red = 0x3C9BE6, 0x2A6DB0, 0xD32A3A
    # 105 track inside a solid light blue hexagonal block, with square lugs on three faces and a nut on top
    t = hexa(7.2, 0, 3.4, blue) + hexa(6.8, 3.4, 4.1, dark) + hexa(7.2, 4.1, 7.2, blue) + hexa(4.6, 7.2, 8, dark)
    for a in (30, 150, 270):
        t += tab(a, 5.6, 7.7, 0.6, 3.0, 3.2, blue)
    # RF: the hexagon closes onto a short blue neck and a wide red rubber flat
    b = hexa(7.2, 4.4, 6, blue) + ring(5.4, 2.6, 4.4, dark) + ring(4.8, 0.7, 2.6, red) + ring(3.9, 0, 0.7, shade(red, 0.75))
    return t, b


def ldrago():
    pur, dark, light = 0x3C3E9E, 0x26296A, 0x5A5FC8
    # 100 track: hexagonal nut with the bolt hole, on a round collar
    t = ring(6.4, 0, 4.0, pur) + hexa(5.6, 4.0, 7.6, pur) + ring(1.6, 7.6, 8.0, dark) + hexa(5.0, 7.6, 7.9, light)
    # HF: notched round body, tapering to a flat
    b = ring(7.0, 3.0, 6.0, pur)
    for k in range(4):
        b += tab(45 + k * 90, 6.0, 7.4, 3.0, 6.0, 1.4, dark)
    b += cone(6.6, 4.8, 1.0, 3.0, pur, 2) + ring(4.4, 0, 1.0, dark)
    return t, b


def leone():
    white, clear, green, dg = 0xE8ECEC, 0xC9D6D6, 0x3FAE55, 0x2C7E3D
    # 145: tall clear-white post with a ring flange and the seat under the wheel
    t = ring(4.2, 0, 7.2, clear) + ring(6.2, 4.2, 5.2, white) + hexa(5.4, 7.2, 8, white)
    for a in (0, 120, 240):
        t += tab(a, 3.8, 5.0, 0.6, 4.2, 1.2, white)
    # WB: wide green ball
    b = ring(6.0, 4.8, 6, green) + ball(7.2, 0, 4.8, green) + ring(2.4, 0, 0.3, dg)
    return t, b


def libra():
    grey, dark, silver, pink = 0x4E535C, 0x30343A, 0xB9BFC9, 0xE0408C
    # T125: dark smoke hub with the wide tornado ring and its swirl fins
    t = ring(4.4, 0, 8, grey) + cone(5.6, 8.6, 1.0, 4.6, grey, 3, 16) + hexa(5.2, 7.0, 8, dark)
    for k in range(8):
        t += tab(k * 45 + 10, 5.0, 9.2, 3.0, 4.8, 1.2, dark)
    # ES: small silver body, pink sharp
    b = ring(4.6, 3.4, 6, silver) + ring(3.8, 2.2, 3.4, shade(silver, 0.8)) + cone(2.8, 0.6, 0, 2.2, pink, 3, 8)
    return t, b


def eagle(main=0x7A45B8, acc=0xD9C8F0):
    # 145: post with a disc flange; WD: wide flat disc with a sharp centre
    t = ring(4.2, 0, 7.2, main) + ring(6.4, 4.0, 5.0, acc) + hexa(5.4, 7.2, 8, acc)
    b = ring(5.2, 4.4, 6, main) + ring(7.6, 3.0, 4.4, acc, 16) + cone(6.0, 3.0, 0.7, 3.0, main, 3) + ring(1.0, 0, 0.7, shade(main, 0.7), 8)
    return t, b


def tempo():
    return eagle(0x9AA3B0, 0xF0F2F5)


def variares():
    red, cream, cd = 0xB53A2E, 0xEDE3D0, 0xC9B898
    t = ring(4.2, 0, 7.2, red) + ring(6.2, 4.2, 5.2, cream) + hexa(5.4, 7.2, 8, cream)
    b = ring(6.0, 4.8, 6, cream) + ball(7.2, 0, 4.8, cream) + ring(2.4, 0, 0.3, cd)
    return t, b


def beffal():
    pur, pink = 0x8A3FB0, 0xF2D8FF
    # UW145: three upswept wings round the post
    t = ring(4.2, 0, 7.2, pur) + hexa(5.4, 7.2, 8, pink)
    for a in (0, 120, 240):
        t += tab(a, 3.8, 8.6, 5.0, 6.2, 3.0, pink) + tab(a + 18, 6.0, 8.0, 5.6, 6.6, 1.6, pink)
    # EWD: an even wider defense disc
    b = ring(5.2, 4.4, 6, pur) + ring(8.2, 3.0, 4.4, pink, 16) + cone(6.4, 3.0, 0.7, 3.0, pur, 3) + ring(1.0, 0, 0.7, shade(pur, 0.7), 8)
    return t, b


def common():
    grey, dark = 0x7C838F, 0x4A505C
    t = hexa(6.2, 0, 6.8, grey) + hexa(4.8, 6.8, 8, dark)
    tips = {
        'f': ring(5.6, 3.0, 6, grey) + cone(5.0, 4.0, 0, 3.0, dark, 2),
        'sf': ring(5.6, 3.0, 6, grey) + cone(5.0, 2.4, 0, 3.0, dark, 3),
        'd': ring(6.2, 3.0, 6, grey) + cone(5.8, 1.0, 0, 3.0, dark, 3),
        's': ring(5.0, 3.6, 6, grey) + cone(4.2, 0.4, 0, 3.6, dark, 4, 8),
    }
    return t, tips


def palette_png():
    rows = (len(PALETTE) + COLS - 1) // COLS
    size = COLS * CELL
    h = max(size, rows * CELL)
    img = Image.new('RGBA', (size, h), (255, 255, 255, 255))
    for i, rgb in enumerate(PALETTE):
        x0, y0 = (i % COLS) * CELL, (i // COLS) * CELL
        for y in range(CELL):
            for x in range(CELL):
                img.putpixel((x0 + x, y0 + y), ((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255))
    img.save(os.path.join(ROOT, 'textures', 'entity', 'bey_bottoms.png'))
    return size, h


def main():
    bones = []
    for name, fn in (('pegasus', pegasus), ('ldrago', ldrago), ('leone', leone), ('libra', libra), ('eagle', eagle),
                     ('tempo', tempo), ('variares', variares), ('beffal', beffal)):
        t, b = fn()
        bones.append({'name': name + '_track', 'pivot': [0, 0, 0], 'cubes': t})
        bones.append({'name': name + '_tip', 'pivot': [0, 0, 0], 'cubes': b})
    t, tips = common()
    bones.append({'name': 'common_track', 'pivot': [0, 0, 0], 'cubes': t})
    for k, c in tips.items():
        bones.append({'name': 'common_tip_' + k, 'pivot': [0, 0, 0], 'cubes': c})
    w, h = palette_png()
    geo = {
        'format_version': '1.12.0',
        'minecraft:geometry': [{
            'description': {'identifier': 'geometry.bey_bottoms', 'texture_width': w, 'texture_height': h,
                            'visible_bounds_width': 2, 'visible_bounds_height': 2, 'visible_bounds_offset': [0, 0.5, 0]},
            'bones': bones,
        }],
    }
    with open(os.path.join(ROOT, 'geo', 'bey_bottoms.geo.json'), 'w') as f:
        json.dump(geo, f, indent=1)
    print('bottoms:', sum(len(b['cubes']) for b in bones), 'cubes,', len(PALETTE), 'colours')


if __name__ == '__main__':
    main()
