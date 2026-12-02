#!/usr/bin/env python3
"""Bedrock geometry for every beyblade, made from the Java mod's meshes and part profiles.

Upper body (face bolt, energy ring, fusion wheel): the detailed mesh's top is rendered into a top-down image and a height
map; the bey becomes a grid of square columns, each as tall as the mesh there and topped with its square of the image.
Columns of the same height are merged into bigger cubes. No rotated cubes, so the texture lands exactly where it was.
Tracks and tips: turned profiles (as in the Java PartLathe) built from rings of rotated wedges.

All geometries share the skeleton of the Java GeckoLib rig, so the same animations drive them:
root > tilt > motion > spin > { upper > { wheel, ring, bolt }, track, tip_lag > tip }
Units: mesh units * 7.2 = pixels (the Java mod draws meshes at 0.45 block).
"""
import json
import math
import os
import re
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from meshlib import JA, load_mesh, load_tex, raster_top  # noqa: E402

PX = 7.2
JAVA_SRC = os.path.abspath(os.path.join(JA, '..', '..', '..', 'java', 'com', 'krolasyon', 'beyblade'))

KINDS = ['libra', 'ldrago', 'leone', 'eagle', 'pegasus', 'tempo', 'variares', 'beffal']
COMMONS = 10
GRID = 28          # columns across the bey
EXTENT = 1.06      # mesh half width covered by the grid
TOPRES = 256       # top texture size


def skeleton(pivots):
    b = [
        {'name': 'root', 'pivot': [0, 0, 0]},
        {'name': 'tilt', 'parent': 'root', 'pivot': [0, 0, 0]},
        {'name': 'motion', 'parent': 'tilt', 'pivot': [0, 0, 0]},
        {'name': 'spin', 'parent': 'motion', 'pivot': [0, 0, 0]},
        {'name': 'upper', 'parent': 'spin', 'pivot': [0, 0, 0]},
        {'name': 'wheel', 'parent': 'upper', 'pivot': [0, pivots['wheel'], 0]},
        {'name': 'ring', 'parent': 'upper', 'pivot': [0, pivots['ring'], 0]},
        {'name': 'bolt', 'parent': 'upper', 'pivot': [0, pivots['bolt'], 0]},
        {'name': 'track', 'parent': 'spin', 'pivot': [0, pivots['track'], 0]},
        {'name': 'tip_lag', 'parent': 'spin', 'pivot': [0, 0, 0]},
        {'name': 'tip', 'parent': 'tip_lag', 'pivot': [0, pivots['tip'], 0]},
    ]
    return b


DEFAULT_PIVOTS = {'wheel': 1.4, 'ring': 2.6, 'bolt': 3.4, 'track': 3.0, 'tip': 1.2}


def geo(identifier, bones, tw, th, bounds=(3, 3)):
    return {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': identifier, 'texture_width': tw, 'texture_height': th,
                        'visible_bounds_width': bounds[0], 'visible_bounds_height': bounds[1], 'visible_bounds_offset': [0, 0.5, 0]},
        'bones': bones}]}


def seams(top_quads):
    """bolt / ring radius seams, as in the Java BeyMesh.slice"""
    c = top_quads[:, :, [0, 2]].mean(axis=1)
    r = np.hypot(c[:, 0], c[:, 1])
    def seam(lo, hi):
        h, edges = np.histogram(r, bins=24, range=(lo, hi))
        b = int(np.argmin(h[1:-1])) + 1
        return lo + (hi - lo) * (b + 0.5) / 24
    return seam(0.2, 0.42), seam(0.52, 0.86)


def upper_geometry(mesh_name, face_tex_path, out_tex_path, identifier):
    g = load_mesh(mesh_name)
    top = g[0]
    tex = load_tex(face_tex_path)
    col, hgt = raster_top(top, tex, size=512, extent=EXTENT)
    # also the side wall (group 1) for the outline: mark its footprint so thin rims are not lost
    _, hs = raster_top(g[1], tex, size=512, extent=EXTENT) if len(g.get(1, [])) else (None, None)
    bolt_r, ring_r = seams(top)
    # wheel underside: the "under" part of group 2 (wheel bottom), the Java split uses r>0.305 quads
    # the bottom of the fusion wheel: lowest point of the side wall (group 1), else of the top
    side = g.get(1)
    wheel_bottom = float(side[:, :, 1].min()) if side is not None and len(side) else float(top[:, :, 1].min()) - 0.1
    wheel_bottom = min(wheel_bottom, float(top[:, :, 1].min()) - 0.04)
    # top texture (TOPRES square)
    img = Image.fromarray((np.clip(col, 0, 1) * 255).astype(np.uint8), 'RGBA').resize((TOPRES, TOPRES), Image.LANCZOS)
    # opaque everywhere (columns only sit where the mesh is); dark fill behind
    bg = Image.new('RGBA', img.size, (40, 40, 46, 255))
    bg.alpha_composite(img)
    bg.save(out_tex_path)
    # column grid
    cell = 2 * EXTENT / GRID
    n = 512 // GRID
    heights = np.full((GRID, GRID), np.nan)
    for i in range(GRID):
        for j in range(GRID):
            blk = hgt[j * n:(j + 1) * n, i * n:(i + 1) * n]
            if np.isfinite(blk).sum() > n * n * 0.35:
                heights[j, i] = np.nanmedian(blk)
    bones = skeleton({'wheel': wheel_bottom * PX, 'ring': (wheel_bottom + 0.3) * PX, 'bolt': (wheel_bottom + 0.45) * PX,
                      'track': 3.0, 'tip': 1.2})
    cubes = {'wheel': [], 'ring': [], 'bolt': []}
    used = np.zeros((GRID, GRID), bool)
    qh = np.round(heights * PX * 2) / 2  # half pixel steps
    ts = TOPRES / GRID
    for j in range(GRID):
        i = 0
        while i < GRID:
            if used[j, i] or not np.isfinite(qh[j, i]):
                i += 1
                continue
            # extend along the row while the height matches
            k = i
            while k + 1 < GRID and not used[j, k + 1] and qh[j, k + 1] == qh[j, i]:
                k += 1
            # and down the rows
            m = j
            while m + 1 < GRID and all((not used[m + 1, x]) and qh[m + 1, x] == qh[j, i] for x in range(i, k + 1)):
                m += 1
            used[j:m + 1, i:k + 1] = True
            x0 = -EXTENT + i * cell
            z0 = -EXTENT + j * cell
            w = (k - i + 1) * cell
            d = (m - j + 1) * cell
            cx, cz = x0 + w / 2, z0 + d / 2
            r = math.hypot(cx, cz)
            part = 'bolt' if r < bolt_r else ('ring' if r < ring_r else 'wheel')
            top_y = float(qh[j, i])
            bot_y = wheel_bottom * PX
            if part == 'ring':
                bot_y = max(bot_y, top_y - 2.0)
            elif part == 'bolt':
                bot_y = max(bot_y, top_y - 2.5)
            h = max(0.25, top_y - bot_y)
            u0, v0 = i * ts, j * ts
            uw, vh = (k - i + 1) * ts, (m - j + 1) * ts
            # sides sample a thin strip at the cube's edge so they carry the rim colour
            sw = max(1.0, ts * 0.5)
            # Bedrock x runs mirrored: world x = -file x, so put the cube at -x to keep the picture the right way round
            cube = {'origin': [round(-(x0 + w) * PX, 3), round(bot_y, 3), round(z0 * PX, 3)],
                    'size': [round(w * PX, 3), round(h, 3), round(d * PX, 3)],
                    'uv': {
                        'up': {'uv': [u0 + uw, v0], 'uv_size': [-uw, vh]},
                        'down': {'uv': [u0 + uw, v0 + vh], 'uv_size': [-uw, -vh]},
                        'north': {'uv': [u0 + uw, v0], 'uv_size': [-uw, vh]},
                        'south': {'uv': [u0 + uw, v0], 'uv_size': [-uw, vh]},
                        'east': {'uv': [u0, v0], 'uv_size': [uw, vh]},
                        'west': {'uv': [u0, v0], 'uv_size': [uw, vh]},
                    }}
            cubes[part].append(cube)
            i = k + 1
    for b in bones:
        if b['name'] in cubes:
            b['cubes'] = cubes[b['name']]
    total = sum(len(v) for v in cubes.values())
    return geo(identifier, bones, TOPRES, TOPRES), wheel_bottom, total, (bolt_r, ring_r)


# ------------------------------------------------------------------ tips and tracks (ported from PartLathe)
def java_parts():
    s = open(os.path.join(JAVA_SRC, 'parts', 'BeyPart.java')).read()
    tracks = [(m[0], int(m[1]), m[2], int(m[3]), int(m[4])) for m in
              re.findall(r'track\("(\w+)", (\d+), BeyPart\.Trait\.(\w+), [^;]*?, (\d+), (\d+)\);', s)]
    tips = [(m[0], m[1], int(m[2]), int(m[3])) for m in re.findall(r'tip\("(\w+)", BeyPart\.Tip\.(\w+), [^;]*?, (\d+), (\d+)\);', s)]
    return tracks, tips


def tip_top(t):
    if t in ('FINAL_DRIVE', 'FINAL_SURVIVE'):
        return 0.42
    if t in ('WIDE_DEFENSE', 'ETERNAL_WIDE_DEFENSE', 'WIDE_BALL', 'WIDE_FLAT', 'WIDE_SEMI_FLAT', 'GRAVITY_BALL', 'RUBBER_DEFENSE_FLAT'):
        return 0.38
    if t == 'BEARING_DRIVE':
        return 0.4
    return 0.36


CONTACT = {'NONE': .3, 'FLAT': .22, 'RUBBER_FLAT': .26, 'EXTREME_FLAT': .3, 'SEMI_FLAT': .12, 'SHARP': 0, 'ETERNAL_SHARP': 0, 'DEFENSE': .08,
           'WIDE_DEFENSE': .1, 'ETERNAL_WIDE_DEFENSE': .12, 'BALL': .12, 'WIDE_BALL': .18, 'METAL_FLAT': .2, 'RUBBER_SEMI_FLAT': .14,
           'FINAL_DRIVE': .18, 'FINAL_SURVIVE': .06, 'COAT_SHARP': .02, 'HOLE_FLAT': .2, 'WIDE_FLAT': .3, 'WIDE_SEMI_FLAT': .16,
           'RUBBER_SHARP': .03, 'RUBBER_BALL': .12, 'RUBBER_DEFENSE_FLAT': .2, 'LEFT_RUBBER_FLAT': .26, 'SEMI_DEFENSE': .1,
           'DEFENSE_SHARP': .04, 'METAL_SHARP': 0, 'METAL_BALL': .12, 'GRAVITY_BALL': .14, 'QUAKE': .18, 'BEARING_DRIVE': .02}


def tip_profile(t):
    top = tip_top(t)
    P = [(0.26, top, False)]
    a = P.append
    if t in ('FINAL_DRIVE', 'FINAL_SURVIVE'):
        a((.36, top - .02, False)); a((.38, top - .12, False)); a((.36, top - .2, False)); a((.22, .1, True))
        a((.16 if t == 'FINAL_DRIVE' else .08, .01, True))
    elif t in ('WIDE_DEFENSE', 'ETERNAL_WIDE_DEFENSE'):
        a((.42, top - .08, False)); a((.46 if t == 'ETERNAL_WIDE_DEFENSE' else .44, top - .16, False)); a((.32, .1, True)); a((.1, .01, True))
    elif t in ('WIDE_BALL', 'BALL', 'RUBBER_BALL', 'METAL_BALL', 'GRAVITY_BALL'):
        w = {'WIDE_BALL': .4, 'GRAVITY_BALL': .36}.get(t, .31)
        a((w, top - .1, t == 'METAL_BALL'))
        for i in range(1, 5):
            an = i / 4 * math.pi / 2
            a((w * math.cos(an * .85) * .95, (top - .1) * math.cos(an), i >= 2 or t == 'METAL_BALL'))
    elif t in ('FLAT', 'METAL_FLAT', 'EXTREME_FLAT'):
        c = CONTACT[t]
        a((.31, top - .08, False)); a((.31, .12, False)); a((c + .03, .03, True)); a((c, 0, True))
    elif t in ('RUBBER_FLAT', 'RUBBER_SEMI_FLAT', 'LEFT_RUBBER_FLAT'):
        c = CONTACT[t]
        a((.31, top - .08, False)); a((.31, .16, False)); a((c + .06, .12, True)); a((c + .04, .02, True)); a((c, 0, True))
    elif t == 'SEMI_FLAT':
        a((.3, top - .08, False)); a((.28, .14, False)); a((.16, .03, True)); a((.12, 0, True))
    elif t in ('SHARP', 'ETERNAL_SHARP', 'COAT_SHARP', 'RUBBER_SHARP', 'METAL_SHARP', 'BEARING_DRIVE'):
        a((.3, top - .08, False)); a((.27, .17, False)); a((.12, .06, True)); a((.03, .008, True))
    elif t in ('DEFENSE', 'DEFENSE_SHARP', 'SEMI_DEFENSE'):
        a((.34, top - .08, False)); a((.34 if t != 'SEMI_DEFENSE' else .32, .17, False)); a((.2, .06, True)); a((.06, .005, True))
    elif t == 'HOLE_FLAT':
        a((.31, top - .08, False)); a((.31, .12, False)); a((.23, .03, True)); a((.2, 0, True))
    elif t in ('WIDE_FLAT', 'WIDE_SEMI_FLAT'):
        a((.42, top - .08, False)); a((.42 if t == 'WIDE_FLAT' else .38, .13, False)); a((.33 if t == 'WIDE_FLAT' else .22, .03, True))
        a((.3 if t == 'WIDE_FLAT' else .16, 0, True))
    elif t == 'RUBBER_DEFENSE_FLAT':
        a((.34, top - .08, False)); a((.34, .18, False)); a((.26, .06, True)); a((.22, 0, True))
    elif t == 'QUAKE':
        a((.31, top - .08, False)); a((.31, .14, False)); a((.24, .05, True)); a((.2, 0, True))
    else:
        a((.3, top - .08, False)); a((.1, .02, True))
    a((0, 0, True))
    return P


TRAIT = {'BOOST_DISK': (.52, .35, .06), 'CLAW': (.42, .6, .04), 'WING': (.46, .45, .025), 'UPPER_WING': (.46, .75, .03), 'TORNADO': (.36, .5, .06),
         'DEFENSE_RING': (.44, .22, .05), 'RUBBER_RING': (.34, .5, .08), 'TWIN_HEIGHT': (.36, .65, .04), 'GRAVITY': (.3, .5, .2)}


def track_profile(h, trait):
    top = h * 0.0034482758
    P = [(.3, top, False), (.3, top - .04, False), (.21, top - .08, False)]
    fr, fy, ft = TRAIT.get(trait, (0, 0, 0))
    if fr and top > 0.2:
        yc = top * fy
        P += [(.2, yc + ft / 2 + .03, False), (fr, yc + ft / 2, True), (fr, yc - ft / 2, True), (.2, yc - ft / 2 - .03, False)]
    P += [(.19, .04, False), (.26, 0, False)]
    return P, top


def lathe_cubes(profile, base_y, uv_main, uv_acc, sides=12):
    """profile points (radius, y, accent) top to bottom -> rings of rotated wedges; one solid slab per profile step"""
    cubes = []
    pts = sorted(profile, key=lambda p: -p[1])
    for k in range(len(pts) - 1):
        (r0, y0, _), (r1, y1, acc) = pts[k], pts[k + 1]
        if y0 - y1 < 0.004:
            continue
        r = max(r0, r1) * 0.5 + min(r0, r1) * 0.5
        if r < 0.01:
            continue
        hh = (y0 - y1) * PX
        w = 2 * r * math.tan(math.pi / sides) * PX * 1.02
        for s in range(sides):
            ang = 360.0 * s / sides
            uv = uv_acc if acc else uv_main
            cubes.append({'origin': [0, round(base_y + y1 * PX, 3), round(-w / 2, 3)], 'size': [round(r * PX, 3), round(max(0.2, hh), 3), round(w, 3)],
                          'pivot': [0, 0, 0], 'rotation': [0, round(ang, 2), 0], 'uv': {f: {'uv': uv, 'uv_size': [1, 1]} for f in
                                                                                    ('north', 'south', 'east', 'west', 'up', 'down')}})
    return cubes


def colour(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255, 255)


def parts_atlas(tracks, tips):
    """one 2x2 pixel swatch per colour; returns {part_id: (uv_main, uv_acc)}"""
    cols = []
    for t in tracks:
        cols += [t[3], t[4]]
    for t in tips:
        cols += [t[2], t[3]]
    n = len(cols)
    W = 64
    rows = (n * 2 + W - 1) // W * 2 + 2
    img = Image.new('RGBA', (W, max(4, rows)), (0, 0, 0, 255))
    px = img.load()
    uvs = []
    for i, c in enumerate(cols):
        x, y = (i * 2) % W, (i * 2) // W * 2
        for dx in range(2):
            for dy in range(2):
                px[x + dx, y + dy] = colour(c)
        uvs.append([x + 0.5, y + 0.5])
    m = {}
    k = 0
    for t in tracks:
        m[t[0]] = (uvs[k], uvs[k + 1]); k += 2
    for t in tips:
        m[t[0]] = (uvs[k], uvs[k + 1]); k += 2
    return img, m


def main(rp):
    tex_dir = os.path.join(rp, 'textures', 'entity', 'bey')
    geo_dir = os.path.join(rp, 'models', 'entity')
    os.makedirs(tex_dir, exist_ok=True)
    os.makedirs(geo_dir, exist_ok=True)
    info = {'upper': {}, 'tracks': {}, 'tips': {}}
    for k in KINDS:
        g, wb, n, sm = upper_geometry(k, os.path.join(JA, 'textures', 'entity', k + '_face.png'), os.path.join(tex_dir, k + '.png'),
                                      'geometry.beyblade.' + k)
        json.dump(g, open(os.path.join(geo_dir, 'bey_' + k + '.geo.json'), 'w'))
        info['upper'][k] = {'wheel_bottom': wb, 'cubes': n}
        print('%-10s %3d cubes, wheel bottom %.3f' % (k, n, wb))
    for v in range(COMMONS):
        g, wb, n, sm = upper_geometry('common', os.path.join(JA, 'textures', 'entity', 'common_%d_face.png' % v),
                                      os.path.join(tex_dir, 'common_%d.png' % v), 'geometry.beyblade.common_%d' % v)
        json.dump(g, open(os.path.join(geo_dir, 'bey_common_%d.geo.json' % v), 'w'))
        info['upper']['common_%d' % v] = {'wheel_bottom': wb, 'cubes': n}
    tracks, tips = java_parts()
    atlas, uv = parts_atlas(tracks, tips)
    atlas.save(os.path.join(tex_dir, 'parts.png'))
    for tid, h, trait, c1, c2 in tracks:
        prof, top = track_profile(h, trait)
        bones = skeleton(DEFAULT_PIVOTS)
        for b in bones:
            if b['name'] == 'track':
                b['cubes'] = lathe_cubes(prof, 0.0, uv[tid][0], uv[tid][1], 12)
        json.dump(geo('geometry.beyblade.' + tid, bones, atlas.width, atlas.height), open(os.path.join(geo_dir, 'bey_' + tid + '.geo.json'), 'w'))
        info['tracks'][tid] = {'height': top * PX, 'trait': trait}
    for tid, enum, c1, c2 in tips:
        prof = tip_profile(enum)
        bones = skeleton(DEFAULT_PIVOTS)
        for b in bones:
            if b['name'] == 'tip':
                b['cubes'] = lathe_cubes(prof, 0.0, uv[tid][0], uv[tid][1], 12)
        json.dump(geo('geometry.beyblade.' + tid, bones, atlas.width, atlas.height), open(os.path.join(geo_dir, 'bey_' + tid + '.geo.json'), 'w'))
        info['tips'][tid] = {'top': tip_top(enum) * PX, 'enum': enum}
    json.dump(info, open(os.path.join(rp, '..', 'models_info.json'), 'w'), indent=1)
    print('%d tracks, %d tips' % (len(tracks), len(tips)))
    return info


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'out', 'RP'))
