#!/usr/bin/env python3
"""Game data for the Bedrock script, read from the Java mod: beys, parts with their stats, tip families,
special move durations / cooldowns and the model offsets made by gen_models.py.  ->  src/data.gen.ts"""
import json
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..')
JAVA = os.path.abspath(os.path.join(ROOT, '..', 'common', 'src', 'main', 'java', 'com', 'krolasyon', 'beyblade'))
LANG = os.path.abspath(os.path.join(ROOT, '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade', 'lang'))

KINDS = ['libra', 'ldrago', 'leone', 'eagle', 'pegasus', 'tempo', 'variares', 'beffal'] + ['common_%d' % i for i in range(10)]
COMMON_IDS = ['iron_bull', 'frost_wolf', 'jade_turtle', 'thunder_viper', 'shadow_bat', 'sky_falcon', 'crimson_scorpion', 'golden_phoenix',
              'ocean_shark', 'storm_fox']
COMMON_TIPS = ['tip_f', 'tip_sf', 'tip_d', 'tip_f', 'tip_s', 'tip_sf', 'tip_f', 'tip_s', 'tip_d', 'tip_sf']
ITEMS = {'libra': 'flame_libra', 'ldrago': 'ldrago_destruction', 'leone': 'rock_leone', 'eagle': 'earth_eagle', 'pegasus': 'storm_pegasus',
         'tempo': 'twisted_tempo', 'variares': 'variares', 'beffal': 'evil_beffal'}
STOCK = {'libra': ('track_t125', 'tip_es'), 'ldrago': ('track_145', 'tip_fs'), 'leone': ('track_145', 'tip_wb'), 'eagle': ('track_145', 'tip_wd'),
         'pegasus': ('track_105', 'tip_rf'), 'tempo': ('track_145', 'tip_wd'), 'variares': ('track_145', 'tip_wb'), 'beffal': ('track_uw145', 'tip_ewd')}
TIMES = {'libra': ('BeybladeEntity', 'DURATION', 'COOLDOWN'), 'ldrago': ('LDragoEntity', 'DR_DURATION', 'DR_COOLDOWN'),
         'leone': ('LeoneEntity', 'LE_DURATION', 'LE_COOLDOWN'), 'eagle': ('EagleEntity', 'EA_DURATION', 'EA_COOLDOWN'),
         'pegasus': ('PegasusEntity', 'PG_DURATION', 'PG_COOLDOWN'), 'tempo': ('TempoEntity', 'TE_DURATION', 'TE_COOLDOWN'),
         'variares': ('VariaresEntity', 'VA_DURATION', 'VA_COOLDOWN'), 'beffal': ('BeffalEntity', 'BF_DURATION', 'BF_COOLDOWN'),
         'common': ('CommonBeybladeEntity', 'CM_DURATION', 'CM_COOLDOWN')}

RUBBER = {'RUBBER_FLAT', 'RUBBER_SEMI_FLAT', 'COAT_SHARP', 'RUBBER_SHARP', 'RUBBER_BALL', 'RUBBER_DEFENSE_FLAT', 'LEFT_RUBBER_FLAT'}
FREE = {'ETERNAL_SHARP', 'ETERNAL_WIDE_DEFENSE', 'FINAL_DRIVE', 'FINAL_SURVIVE', 'BEARING_DRIVE'}
SHARP = {'SHARP', 'ETERNAL_SHARP', 'COAT_SHARP', 'RUBBER_SHARP', 'DEFENSE_SHARP', 'METAL_SHARP', 'BEARING_DRIVE'}
BALL = {'BALL', 'WIDE_BALL', 'RUBBER_BALL', 'METAL_BALL', 'GRAVITY_BALL'}
WIDE = {'WIDE_DEFENSE', 'ETERNAL_WIDE_DEFENSE', 'WIDE_BALL', 'WIDE_FLAT', 'WIDE_SEMI_FLAT', 'RUBBER_DEFENSE_FLAT'}
METAL = {'METAL_FLAT', 'METAL_SHARP', 'METAL_BALL'}
DEF = {'DEFENSE', 'WIDE_DEFENSE', 'ETERNAL_WIDE_DEFENSE', 'SEMI_DEFENSE', 'DEFENSE_SHARP', 'RUBBER_DEFENSE_FLAT'}


def arr(src, name):
    m = re.search(name + r' = new int\[\]\{([^}]*)\}', src)
    return [int(x) for x in m.group(1).split(',')]


def main():
    bp = open(os.path.join(JAVA, 'parts', 'BeyPart.java')).read()
    parts = {}
    for m in re.finditer(r'^\s+(bolt|ring|wheel|track|tip)\("(\w+)", ([^;]*)\);', bp, re.M):
        typ, pid, rest = m.group(1), m.group(2), m.group(3)
        a = [x.strip() for x in rest.split(',')]
        if typ == 'bolt':
            atk, de, sta, spd = map(int, a[0:4]); w = 1.0
        elif typ == 'ring':
            atk, de, sta, spd = map(int, a[0:4]); w = float(a[4].rstrip('F'))
        elif typ == 'wheel':
            atk, de, sta, spd = map(int, a[1:5]); w = float(a[5].rstrip('F'))
        elif typ == 'track':
            atk, de, sta, spd = map(int, a[2:6]); w = float(a[6].rstrip('F'))
        else:
            atk, de, sta, spd = map(int, a[1:5]); w = float(a[5].rstrip('F'))
        e = {'type': typ, 'atk': atk, 'def': de, 'sta': sta, 'spd': spd, 'w': w}
        if typ == 'track':
            e['h'] = int(a[0]); e['trait'] = a[1].split('.')[-1]
        if typ == 'tip':
            t = a[0].split('.')[-1]
            e['tip'] = t
            e['f'] = {'rubber': t in RUBBER, 'free': t in FREE, 'sharp': t in SHARP, 'ball': t in BALL, 'wide': t in WIDE, 'metal': t in METAL,
                      'defense': t in DEF}
        parts[pid] = e
    # common wheels are made in a loop in Java
    cs = [[22, 8, 6, 12], [12, 12, 12, 12], [6, 22, 12, 6], [20, 6, 8, 14], [6, 10, 22, 6], [12, 10, 12, 14], [22, 8, 8, 12], [8, 10, 22, 8],
          [8, 22, 10, 8], [14, 12, 10, 14]]
    for i, c in enumerate(COMMON_IDS):
        parts['wheel_' + c] = {'type': 'wheel', 'atk': cs[i][0] - 4, 'def': cs[i][1] - 4, 'sta': cs[i][2] - 4, 'spd': cs[i][3] - 2, 'w': 30.0}
    info = json.load(open(os.path.join(ROOT, 'out', 'models_info.json')))
    en = json.load(open(os.path.join(LANG, 'en_us.json'), encoding='utf-8'))
    kinds = []
    for k in KINDS:
        base = 'common' if k.startswith('common') else k
        src = open(os.path.join(JAVA, 'entity', TIMES[base][0] + '.java')).read()
        dur = arr(src, TIMES[base][1])
        cd = arr(src, TIMES[base][2])
        if base == 'common':
            v = int(k.split('_')[1])
            item = 'common_' + COMMON_IDS[v]
            stock = ['bolt_standard', 'ring_standard', 'wheel_' + COMMON_IDS[v], 'track_100', COMMON_TIPS[v]]
            nmoves = 3
            names = [en.get('ability.librabeyblade.common.1'), en.get('ability.librabeyblade.common.2'), 'Mode Strike']
            title = en.get('item.librabeyblade.' + item, COMMON_IDS[v])
        else:
            item = ITEMS[k]
            stock = ['bolt_' + k, 'ring_' + k, 'wheel_' + k, STOCK[k][0], STOCK[k][1]]
            nmoves = 6 if k == 'leone' else 5
            names = [en.get('ability.librabeyblade.' + ('%d' % i if k == 'libra' else '%s.%d' % (k, i)), '?') for i in range(1, nmoves + 1)]
            title = en.get('item.librabeyblade.' + item, k)
        buff = 2 if base in ('libra', 'common') else 1
        kinds.append({'id': k, 'base': base, 'item': item, 'title': title, 'stock': stock, 'left': k == 'ldrago',
                      'moves': [{'name': names[i], 'dur': dur[i + 1] if i + 1 < len(dur) else 0, 'cd': cd[i + 1] if i + 1 < len(cd) else 600}
                                for i in range(nmoves)], 'buff': buff,
                      'wheelBottom': round(info['upper'][k]['wheel_bottom'] * 7.2, 3)})
    tracks = [p for p, e in parts.items() if e['type'] == 'track']
    tips = [p for p, e in parts.items() if e['type'] == 'tip']
    out = '// generated by tools/gen_ts_data.py from the Java mod - do not edit\n'
    out += 'export const KINDS = ' + json.dumps(kinds, ensure_ascii=False) + ' as const;\n'
    out += 'export const PARTS: Record<string, any> = ' + json.dumps(parts) + ';\n'
    out += 'export const TRACKS: string[] = ' + json.dumps(tracks) + ';\n'
    out += 'export const TIPS: string[] = ' + json.dumps(tips) + ';\n'
    out += 'export const TRACK_H: Record<string, number> = ' + json.dumps({t: round(info['tracks'][t]['height'], 3) for t in tracks}) + ';\n'
    out += 'export const TIP_TOP: Record<string, number> = ' + json.dumps({t: round(info['tips'][t]['top'], 3) for t in tips}) + ';\n'
    out += 'export const PART_NAMES: Record<string, string> = ' + json.dumps(
        {p: en.get('part.librabeyblade.' + p, p) for p in parts}, ensure_ascii=False) + ';\n'
    os.makedirs(os.path.join(ROOT, 'src'), exist_ok=True)
    open(os.path.join(ROOT, 'src', 'data.gen.ts'), 'w', encoding='utf-8').write(out)
    print('%d kinds, %d parts (%d tracks, %d tips)' % (len(kinds), len(parts), len(tracks), len(tips)))


if __name__ == '__main__':
    main()
