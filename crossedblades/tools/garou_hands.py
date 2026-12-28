"""Garou's hands were one piece. The same cubes, at the same places, are handed to finger and thumb bones, so a fist can open, reach and claw.
At rest nothing looks different: no cube is added, moved or recoloured. usage: garou_hands.py (reads and writes geo/garou*.geo.json, safe to repeat)"""
import json, os
import numpy as np
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/denji/geo/garou%d.geo.json')
def centre(c): return np.array(c['origin'], float) + np.array(c['size'], float) / 2
for f in range(8):
    p = R % f; g = json.load(open(p)); bs = g['minecraft:geometry'][0]['bones']; n0 = sum(len(b.get('cubes', [])) for b in bs)
    if any(b['name'] == 'rightThumb' for b in bs): print(f, 'already'); continue
    for name in ('rightHand', 'leftHand', 'rightExtraHand', 'leftExtraHand'):
        b = next((x for x in bs if x['name'] == name), None)
        if not b or not b.get('cubes'): continue
        palm, thumb, fing = [], [], []
        for c in b['cubes']:
            r = c.get('rotation', [0, 0, 0]); s = c['size']
            if s[2] < .5 and not (abs(r[0]) > 30): fing.append(c)
            elif abs(r[0]) > 45 and s[0] > .4: thumb.append(c)
            else: palm.append(c)
        # which finger: by its place across the hand
        zs = sorted({round(float(centre(c)[2]), 1) for c in fing}); lo, hi = min(centre(c)[2] for c in fing), max(centre(c)[2] for c in fing); mid = (lo + hi) / 2
        a = [c for c in fing if centre(c)[2] < mid]; z = [c for c in fing if centre(c)[2] >= mid]
        top = max(c['origin'][1] + c['size'][1] for c in fing); x = float(np.mean([centre(c)[0] for c in fing]))
        b['cubes'] = palm
        i = bs.index(b)
        for nm, cs in (('Fore', a), ('Rear', z)):
            bs.insert(i + 1, {'name': name.replace('Hand', nm), 'parent': name, 'pivot': [round(x, 3), round(top, 3), round(float(np.mean([centre(c)[2] for c in cs])), 3)], 'cubes': cs})
        bs.insert(i + 1, {'name': name.replace('Hand', 'Thumb'), 'parent': name, 'pivot': [round(float(centre(thumb[0])[0]), 3), 16.75 if 'Extra' not in name else round(top + .3, 3), round(float(centre(thumb[0])[2]), 3)], 'cubes': thumb})
        print(f, name, len(palm), len(a), len(z), len(thumb))
    assert n0 == sum(len(b.get('cubes', [])) for b in bs)
    json.dump(g, open(p, 'w'), separators=(',', ':'))
