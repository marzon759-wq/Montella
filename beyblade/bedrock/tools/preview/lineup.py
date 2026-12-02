#!/usr/bin/env python3
"""Preview images of the assembled Bedrock beys (upper + track + tip, posed like the rig animation does it)."""
import json, os, re, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..', '..')
src = open(os.path.join(ROOT, 'src', 'data.gen.ts'), encoding='utf-8').read()
def const(name):
    return json.loads(re.search(r'export const ' + name + r'[^=]*= (.*?)( as const)?;\n', src).group(1))
KINDS, TRACK_H, TIP_TOP = const('KINDS'), const('TRACK_H'), const('TIP_TOP')
M = '../../out/RP/models/entity/'
T = '../../out/RP/textures/entity/bey/'

def bey(kid, at):
    k = next(x for x in KINDS if x['id'] == kid)
    track, tip = k['stock'][3], k['stock'][4]
    tt, th = TIP_TOP[tip], TRACK_H[track]
    lift = tt + th - k['wheelBottom']
    pose = {'upper': {'pos': [0, lift, 0]}, 'track': {'pos': [0, tt, 0]}}
    return [{'geo': M + 'bey_%s.geo.json' % kid, 'tex': T + kid + '.png', 'at': at, 'pose': pose},
            {'geo': M + 'bey_%s.geo.json' % track, 'tex': T + 'parts.png', 'at': at, 'pose': pose},
            {'geo': M + 'bey_%s.geo.json' % tip, 'tex': T + 'parts.png', 'at': at, 'pose': pose}]

def shot(out, models, cam, look, w=1600, h=900, fov=30, bg='#1d2336'):
    p = {'models': models, 'cam': cam, 'look': look, 'w': w, 'h': h, 'fov': fov, 'bg': bg, 'floor': 0x3a4258, 'amb': 1.1}
    subprocess.run(['node', 'shot.mjs', out, json.dumps(p)], cwd=HERE, check=True)

if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    main8 = ['pegasus', 'ldrago', 'libra', 'leone', 'eagle', 'tempo', 'variares', 'beffal']
    models = []
    for i, k in enumerate(main8):
        models += bey(k, [(i % 4 - 1.5) * 1.5, 0, (i // 4) * 1.6 - 0.8])
    shot(os.path.join(out, 'lineup.png'), models, [0, 3.3, 6.4], [0, 0.9, 0.2])
    for k in main8:
        shot(os.path.join(out, 'bey_%s.png' % k), bey(k, [0, 0, 0]), [0, 1.35, 1.75], [0, 0.2, 0], 900, 900, 32)
    commons = ['common_%d' % i for i in range(10)]
    models = []
    for i, k in enumerate(commons):
        models += bey(k, [(i % 5 - 2) * 1.4, 0, (i // 5) * 1.5 - 0.75])
    shot(os.path.join(out, 'commons.png'), models, [0, 3.5, 7.0], [0, 0.9, 0.2])
