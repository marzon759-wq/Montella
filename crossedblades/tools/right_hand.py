"""Every swordsman holds his sword in the right hand. In these models x < 0 is his right side; the clips of Ichigo and Aizen are
written for a hand at x > 0, so they are turned over on the way into the files.
usage: right_hand.py    turns the models and clips that are not turned yet (safe to run again)"""
import json, os, sys
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/denji/')
ICHIGO, MIRROR, NINE = range(11, 25), (31, 32, 33), range(41, 50)
SIDES = {}
for r, l in (('rightLeg', 'leftLeg'), ('rightShin', 'leftShin'), ('rightFoot', 'leftFoot'), ('skirtRight', 'skirtLeft'), ('rigRight', 'rigLeft')):
    SIDES[r], SIDES[l] = l, r


def clip(c):
    """the same movement in a looking-glass; the arms keep their names because the model's arms change sides"""
    def one(k, v):
        if isinstance(v, dict): return {t: one(k, w) for t, w in v.items()}
        if k == 'scale' or not isinstance(v, list): return v
        return [-v[0], v[1], v[2]] if k == 'position' else [v[0], -v[1], -v[2]]
    return {**c, 'bones': {SIDES.get(b, b): {k: one(k, v) for k, v in ch.items()} for b, ch in c['bones'].items()}}


def clips(a, dodges):
    """dodges: these clips already lean the right way, so left and right change places as they are turned"""
    out = {}
    for k, c in a.items():
        if dodges: k = k.replace('dodge_left', '@').replace('dodge_right', 'dodge_left').replace('@', 'dodge_right')
        out[k] = clip(c)
    return out


def cube(c):
    c['origin'][0] = round(-c['origin'][0] - c['size'][0], 5)
    if 'pivot' in c: c['pivot'][0] = -c['pivot'][0]
    if 'rotation' in c: c['rotation'] = [c['rotation'][0], -c['rotation'][1], -c['rotation'][2]]
    u = c.get('uv')
    if isinstance(u, dict):
        if 'east' in u and 'west' in u: u['east'], u['west'] = u['west'], u['east']
        for f in u.values(): f['uv'] = [f['uv'][0] + f['uv_size'][0], f['uv'][1]]; f['uv_size'] = [-f['uv_size'][0], f['uv_size'][1]]
    else: c['mirror'] = not c.get('mirror', False)


HAND = ('rightArm', 'rightForearm', 'leftArm', 'leftForearm', 'sword', 'offSword', 'chain')


def model(g, form, plain):
    for b in g['bones']:
        if b['name'] in HAND:
            b['pivot'][0] = -b['pivot'][0]
            if b.get('rotation'): b['rotation'] = [b['rotation'][0], -b['rotation'][1], -b['rotation'][2]]
            for c in b.get('cubes', []): cube(c)
        elif form in (12, 13) and b['name'] == 'body':          # the belt and hook the great blade hangs from
            for c in b['cubes']:
                if json.dumps(c, sort_keys=True) not in plain: cube(c)
        elif form == 43 and b['name'] == 'hips':                 # the scabbard
            for c in b['cubes']:
                if c['origin'][0] < -2.2 and c['origin'][0] + c['size'][0] < -2.2: cube(c)


def write(p, d): json.dump(d, open(p, 'w'), separators=(',', ':'))


if __name__ == '__main__':
    body = lambda n: next(b for b in json.load(open(R + 'geo/ichigo_%d.geo.json' % n))['minecraft:geometry'][0]['bones'] if b['name'] == 'body')['cubes']
    plain = {json.dumps(c, sort_keys=True) for c in body(14)}; did = 0
    for n in (*ICHIGO, *MIRROR, *NINE):
        name = ('ichigo_%d' if n in ICHIGO else 'mirror_%d') % n; p = R + 'geo/' + name + '.geo.json'; d = json.load(open(p)); g = d['minecraft:geometry'][0]
        if next(b for b in g['bones'] if b['name'] == 'sword')['pivot'][0] < 0: continue
        model(g, n, plain); write(p, d); did += 1
        if n in MIRROR and n != 31: continue
        p = R + 'animations/' + ('mirror' if n in MIRROR else name) + '.animation.json'; d = json.load(open(p)); d['animations'] = clips(d['animations'], n in NINE); write(p, d)
    print('turned', did)
    # the scenes and duels are shared with Denji, whose arms stay: swordsmen read their own copy
    d = json.load(open(R + 'animations/cinema.animation.json')); own = lambda k: k.split('.')[-1].split('_')[1]
    d['animations'] = {k: clip(c) for k, c in d['animations'].items() if own(k) not in ('1', '2', '3')}; write(R + 'animations/cinema_right.animation.json', d); print('cinema', len(d['animations']))
