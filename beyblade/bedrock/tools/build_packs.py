#!/usr/bin/env python3
"""Builds the Bedrock (MCPE) add-on of Beyblade Metal Fight from the Java mod's assets.

out/BP  behaviour pack: the bey and spirit entities, items (beys, parts, controls), the workbench block, recipes
out/RP  resource pack:  geometries (tools/gen_models.py), the GeckoLib animations of the Java mod (same Bedrock format),
                        animation controllers, render controllers, the 3D L-Drago dragon, particles, sounds, en/tr texts
Everything in out/ is generated.
"""
import json
import math
import os
import shutil
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen_models  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..'))
JA = gen_models.JA
JLANG = os.path.join(JA, 'lang')
JDATA = os.path.abspath(os.path.join(JA, '..', '..', 'data', 'librabeyblade', 'recipes'))
OUT = os.path.join(ROOT, 'out')
BP = os.path.join(OUT, 'BP')
RP = os.path.join(OUT, 'RP')

VERSION = [1, 0, 0]
MIN_ENGINE = [1, 21, 0]
BP_UUID, BP_DATA, BP_SCRIPT = 'a3f1c6e2-5b7d-4c2e-9e1a-6d2b8f4c1a71', '4e9b2d7c-1a3f-4b6e-8c5d-2f7a9e1b3c42', '7c2e9a4b-3d1f-4e8a-b6c5-9f2d1e7a4b13'
RP_UUID, RP_RES = 'd5b8e3a1-7c2f-4a9e-8b1d-3e6f2a9c5d84', '2f6a1d9c-8e3b-4c7a-9d2e-5b1f8a3c6e95'

KINDS = gen_models.KINDS + ['common_%d' % i for i in range(gen_models.COMMONS)]
EN = json.load(open(os.path.join(JLANG, 'en_us.json'), encoding='utf-8'))
TR = json.load(open(os.path.join(JLANG, 'tr_tr.json'), encoding='utf-8'))
DATA = json.load(open(os.path.join(OUT, 'models_info.json'))) if os.path.exists(os.path.join(OUT, 'models_info.json')) else None

ACTIONS = ['hit_light', 'hit_heavy', 'hit_wall', 'land', 'launch', 'evade', 'shield_hit', 'grind', 'special_clash', 'spirit', 'xtreme_dash', 'rail',
           'sp_awaken', 'sp_dive', 'sp_drill', 'sp_dash', 'sp_vortex', 'sp_guard', 'sp_steal', 'sp_levitate', 'sp_finisher', 'sp_upper']
TIPFAM = ['tip_idle', 'tip_rubber', 'tip_ball', 'tip_bearing', 'tip_sharp', 'tip_flat']


def wjson(path, obj, compact=False):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        if compact:
            json.dump(obj, f, separators=(',', ':'), ensure_ascii=False)
        else:
            json.dump(obj, f, indent=1, ensure_ascii=False)


# ------------------------------------------------------------------ manifests and icons
def manifests():
    wjson(os.path.join(BP, 'manifest.json'), {
        'format_version': 2,
        'header': {'name': 'Beyblade Metal Fight §6(Behaviour)', 'description': 'Metal Fight beyblades: build, launch, battle. by krolasyon',
                   'uuid': BP_UUID, 'version': VERSION, 'min_engine_version': MIN_ENGINE},
        'modules': [{'type': 'data', 'uuid': BP_DATA, 'version': VERSION},
                    {'type': 'script', 'language': 'javascript', 'uuid': BP_SCRIPT, 'entry': 'scripts/main.js', 'version': VERSION}],
        'dependencies': [{'module_name': '@minecraft/server', 'version': '1.11.0'},
                         {'module_name': '@minecraft/server-ui', 'version': '1.2.0'},
                         {'uuid': RP_UUID, 'version': VERSION}],
        'metadata': {'authors': ['krolasyon']}})
    wjson(os.path.join(RP, 'manifest.json'), {
        'format_version': 2,
        'header': {'name': 'Beyblade Metal Fight §6(Resources)', 'description': 'Models, animations, effects and sounds of the beyblades.',
                   'uuid': RP_UUID, 'version': VERSION, 'min_engine_version': MIN_ENGINE},
        'modules': [{'type': 'resources', 'uuid': RP_RES, 'version': VERSION}],
        'dependencies': [{'uuid': BP_UUID, 'version': VERSION}],
        'metadata': {'authors': ['krolasyon']}})
    icon = os.path.join(ROOT, '..', 'curseforge', 'logo_400x400.png')
    for p in (BP, RP):
        Image.open(icon).convert('RGBA').resize((256, 256)).save(os.path.join(p, 'pack_icon.png'))


# ------------------------------------------------------------------ animations
def anim_rig():
    """the procedural half of the Java BeyRig, in molang"""
    return {'loop': True, 'bones': {
        'tilt': {'rotation': ["math.cos(v.prec) * v.wob + q.property('beyblade:lx') * 18", 0,
                              "math.sin(v.prec) * v.wob + q.property('beyblade:lz') * 18"]},
        'spin': {'rotation': [0, '-v.ang', 0]},
        'upper': {'position': [0, "q.property('beyblade:lift')", 0]},
        'track': {'position': [0, "q.property('beyblade:tiptop')", 0]},
        'tip_lag': {'rotation': [0, "q.property('beyblade:free') ? v.ang * 0.55 : 0", 0]},
    }}


def animations():
    d = json.load(open(os.path.join(JA, 'animations', 'beyblade.animation.json')))
    anims = d['animations']
    anims['animation.beyblade.rig'] = anim_rig()
    wjson(os.path.join(RP, 'animations', 'beyblade.animation.json'), {'format_version': '1.8.0', 'animations': anims}, compact=True)
    names = [k.split('.')[-1] for k in anims]
    # body: state machine on the synced state and spin ratio
    body = {'initial_state': 'spin', 'states': {
        'spin': {'animations': ['spin'], 'blend_transition': 0.2, 'transitions': [
            {'sleep': "q.property('beyblade:state') == 1"}, {'burst': "q.property('beyblade:state') == 3"},
            {'recall': "q.property('beyblade:state') == 2"}, {'low': "q.property('beyblade:ratio') < 0.45"}]},
        'low': {'animations': ['spin_low'], 'blend_transition': 0.2, 'transitions': [
            {'sleep': "q.property('beyblade:state') == 1"}, {'burst': "q.property('beyblade:state') == 3"},
            {'recall': "q.property('beyblade:state') == 2"}, {'dying': "q.property('beyblade:ratio') < 0.22"},
            {'spin': "q.property('beyblade:ratio') >= 0.5"}]},
        'dying': {'animations': ['spin_dying'], 'blend_transition': 0.2, 'transitions': [
            {'sleep': "q.property('beyblade:state') == 1"}, {'burst': "q.property('beyblade:state') == 3"},
            {'recall': "q.property('beyblade:state') == 2"}, {'low': "q.property('beyblade:ratio') >= 0.3"}]},
        'sleep': {'animations': ['sleep_out'], 'transitions': [{'spin': "q.property('beyblade:state') == 0"}]},
        'burst': {'animations': ['burst'], 'transitions': [{'spin': "q.property('beyblade:state') == 0"}]},
        'recall': {'animations': ['recall'], 'transitions': [{'spin': "q.property('beyblade:state') == 0"}]},
    }}
    tip = {'initial_state': 'f0', 'states': {}}
    for i, a in enumerate(TIPFAM):
        tip['states']['f%d' % i] = {'animations': [a], 'blend_transition': 0.2,
                                    'transitions': [{'f%d' % j: "q.property('beyblade:tipfam') == %d" % j} for j in range(len(TIPFAM)) if j != i]}
    act = {'initial_state': 'idle', 'states': {'idle': {'transitions': []}}}
    for i, a in enumerate(ACTIONS):
        act['states']['idle']['transitions'].append(
            {a: "q.property('beyblade:act') == %d && q.property('beyblade:actn') != v.last_actn" % (i + 1)})
        act['states'][a] = {'animations': [a], 'on_entry': ["v.last_actn = q.property('beyblade:actn');"],
                            'transitions': [{'idle': 'q.all_animations_finished'},
                                            {'idle': "q.property('beyblade:actn') != v.last_actn"}]}
    wjson(os.path.join(RP, 'animation_controllers', 'beyblade.animation_controllers.json'), {'format_version': '1.10.0', 'animation_controllers': {
        'controller.animation.beyblade.body': body, 'controller.animation.beyblade.tip': tip, 'controller.animation.beyblade.act': act,
        'controller.animation.beyblade.dragon': {'initial_state': 'coil', 'states': {
            'coil': {'animations': ['coil'], 'transitions': [{'roar': "q.property('beyblade:mode') == 1"}]},
            'roar': {'animations': ['coil', 'roar'], 'blend_transition': 0.3, 'transitions': [{'coil': "q.property('beyblade:mode') == 0"}]}}},
    }})
    return names


# ------------------------------------------------------------------ the bey entity
def bey_client(names):
    geos = {}
    texs = {'parts': 'textures/entity/bey/parts'}
    for k in KINDS:
        geos['u_' + k] = 'geometry.beyblade.' + k
        texs[k] = 'textures/entity/bey/' + k
    for t in DATA['tracks']:
        geos[t] = 'geometry.beyblade.' + t
    for t in DATA['tips']:
        geos[t] = 'geometry.beyblade.' + t
    desc = {
        'identifier': 'beyblade:bey',
        'materials': {'default': 'entity_alphatest'},
        'textures': texs,
        'geometry': geos,
        'animations': {**{n: 'animation.beyblade.' + n for n in names},
                       'ctl_body': 'controller.animation.beyblade.body', 'ctl_tip': 'controller.animation.beyblade.tip',
                       'ctl_act': 'controller.animation.beyblade.act'},
        'scripts': {
            'pre_animation': [
                "v.r = q.property('beyblade:ratio');",
                "v.run = q.property('beyblade:state') == 0 || q.property('beyblade:state') == 2;",
                "v.ang = math.mod((v.ang ?? 0) + q.delta_time * (v.run ? (720 + 1440 * v.r) : 0) * (q.property('beyblade:left') ? -1 : 1), 360);",
                "v.prec = math.mod((v.prec ?? 0) + q.delta_time * (200 + 320 * (1 - v.r)), 360);",
                "v.wob = q.property('beyblade:state') == 0 ? ((v.r < 0.4 ? 2.5 + (0.4 - v.r) / 0.4 * 17 : 1.2 + (1 - v.r) * 2.5)"
                " * q.property('beyblade:steady') + q.property('beyblade:wob') * 18) : 0;",
                "v.last_actn = v.last_actn ?? 0;"],
            'animate': ['rig', 'ctl_body', 'ctl_tip', 'ctl_act']},
        'render_controllers': ['controller.render.beyblade.upper', 'controller.render.beyblade.track', 'controller.render.beyblade.tip'],
        'spawn_egg': {'base_color': '#c8c8d0', 'overlay_color': '#3a7bd5'},
        'enable_attachables': False,
    }
    wjson(os.path.join(RP, 'entity', 'bey.entity.json'), {'format_version': '1.10.0', 'minecraft:client_entity': {'description': desc}})
    rc = {
        'controller.render.beyblade.upper': {
            'arrays': {'geometries': {'Array.g': ['Geometry.u_' + k for k in KINDS]}, 'textures': {'Array.t': ['Texture.' + k for k in KINDS]}},
            'geometry': "Array.g[q.property('beyblade:kind')]", 'materials': [{'*': 'Material.default'}],
            'textures': ["Array.t[q.property('beyblade:kind')]"]},
        'controller.render.beyblade.track': {
            'arrays': {'geometries': {'Array.g': ['Geometry.' + t for t in DATA['tracks']]}},
            'geometry': "Array.g[q.property('beyblade:track')]", 'materials': [{'*': 'Material.default'}], 'textures': ['Texture.parts']},
        'controller.render.beyblade.tip': {
            'arrays': {'geometries': {'Array.g': ['Geometry.' + t for t in DATA['tips']]}},
            'geometry': "Array.g[q.property('beyblade:tip')]", 'materials': [{'*': 'Material.default'}], 'textures': ['Texture.parts']},
        'controller.render.beyblade.dragon': {'geometry': 'Geometry.default', 'materials': [{'*': 'Material.default'}],
                                              'textures': ['Texture.default'], 'ignore_lighting': True},
    }
    wjson(os.path.join(RP, 'render_controllers', 'beyblade.render_controllers.json'), {'format_version': '1.8.0', 'render_controllers': rc})


def bey_behaviour():
    P = lambda t, rng, dflt: {'type': t, 'range': rng, 'default': dflt, 'client_sync': True}
    props = {
        'beyblade:kind': P('int', [0, len(KINDS) - 1], 0),
        'beyblade:track': P('int', [0, len(DATA['tracks']) - 1], 0),
        'beyblade:tip': P('int', [0, len(DATA['tips']) - 1], 0),
        'beyblade:ratio': P('float', [0, 1], 1.0),
        'beyblade:left': {'type': 'bool', 'default': False, 'client_sync': True},
        'beyblade:free': {'type': 'bool', 'default': False, 'client_sync': True},
        'beyblade:state': P('int', [0, 3], 0),
        'beyblade:act': P('int', [0, 31], 0),
        'beyblade:actn': P('int', [0, 1000], 0),
        'beyblade:lx': P('float', [-1, 1], 0.0),
        'beyblade:lz': P('float', [-1, 1], 0.0),
        'beyblade:wob': P('float', [0, 1], 0.0),
        'beyblade:steady': P('float', [0, 2], 1.0),
        'beyblade:lift': P('float', [-20, 40], 0.0),
        'beyblade:tiptop': P('float', [0, 20], 2.6),
        'beyblade:tipfam': P('int', [0, 5], 0),
    }
    comps = {
        'minecraft:collision_box': {'width': 0.8, 'height': 0.55},
        'minecraft:physics': {'has_gravity': True, 'has_collision': True},
        'minecraft:pushable': {'is_pushable': False, 'is_pushable_by_piston': True},
        'minecraft:damage_sensor': {'triggers': [{'cause': 'all', 'deals_damage': False}]},
        'minecraft:health': {'value': 100, 'max': 100},
        'minecraft:knockback_resistance': {'value': 1.0},
        'minecraft:fire_immune': {},
        'minecraft:persistent': {},
        'minecraft:type_family': {'family': ['beyblade', 'inanimate']},
        'minecraft:breathable': {'breathes_water': True, 'breathes_air': True, 'suffocate_time': 0, 'total_supply': 1000},
        'minecraft:scale': {'value': 1.0},
        'minecraft:nameable': {'always_show': False, 'allow_name_tag_renaming': True},
        'minecraft:conditional_bandwidth_optimization': {'default_values': {'max_optimized_distance': 80, 'max_dropped_ticks': 0,
                                                                            'use_motion_prediction_hints': True}},
    }
    wjson(os.path.join(BP, 'entities', 'bey.json'), {'format_version': '1.21.0', 'minecraft:entity': {
        'description': {'identifier': 'beyblade:bey', 'is_spawnable': True, 'is_summonable': True, 'is_experimental': False, 'properties': props},
        'components': comps}})
    # the dragon spirit: a visual the script moves around
    wjson(os.path.join(BP, 'entities', 'dragon_spirit.json'), {'format_version': '1.21.0', 'minecraft:entity': {
        'description': {'identifier': 'beyblade:dragon_spirit', 'is_spawnable': False, 'is_summonable': True, 'is_experimental': False,
                        'properties': {'beyblade:mode': P('int', [0, 1], 0)}},
        'components': {'minecraft:collision_box': {'width': 0.1, 'height': 0.1}, 'minecraft:physics': {'has_gravity': False, 'has_collision': False},
                       'minecraft:pushable': {'is_pushable': False, 'is_pushable_by_piston': False},
                       'minecraft:damage_sensor': {'triggers': [{'cause': 'all', 'deals_damage': False}]},
                       'minecraft:health': {'value': 1, 'max': 1}, 'minecraft:fire_immune': {}, 'minecraft:scale': {'value': 1.0},
                       'minecraft:type_family': {'family': ['beyblade_spirit', 'inanimate']},
                       'minecraft:breathable': {'breathes_water': True, 'breathes_air': True, 'suffocate_time': 0, 'total_supply': 1000}}}})


# ------------------------------------------------------------------ 3D L-Drago dragon (cube chain)
def dragon():
    SEG = 22
    L = 9.0
    turn = 360.0 / SEG
    R = L / (2 * math.sin(math.radians(turn / 2)))
    # texture: 64x64 - scales body, belly gold, horns ivory, eyes yellow, teeth white, mouth orange
    T = 64
    img = Image.new('RGBA', (T, T), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    for y in range(0, 32):
        for x in range(0, 64):
            s = ((x // 4 + (y // 3) % 2 * 2) % 4 == 0) or (y % 3 == 0)
            img.putpixel((x, y), (150, 14, 30, 255) if s else (205, 28, 46, 255))
    d.rectangle([0, 32, 31, 47], fill=(255, 170, 60, 255))       # belly
    d.rectangle([32, 32, 47, 47], fill=(245, 225, 180, 255))     # horns
    d.rectangle([48, 32, 55, 39], fill=(255, 230, 60, 255))      # eyes
    d.rectangle([56, 32, 63, 39], fill=(255, 255, 250, 255))     # teeth
    d.rectangle([48, 40, 63, 47], fill=(255, 110, 30, 255))      # mouth
    d.rectangle([0, 48, 63, 63], fill=(110, 8, 22, 255))         # back / spikes
    os.makedirs(os.path.join(RP, 'textures', 'entity', 'bey'), exist_ok=True)
    img.save(os.path.join(RP, 'textures', 'entity', 'bey', 'dragon.png'))

    def faces(body, top=None, bottom=None):
        f = {k: {'uv': body[0], 'uv_size': body[1]} for k in ('north', 'south', 'east', 'west')}
        f['up'] = {'uv': (top or body)[0], 'uv_size': (top or body)[1]}
        f['down'] = {'uv': (bottom or body)[0], 'uv_size': (bottom or body)[1]}
        return f
    SC = ([0, 0], [16, 16])
    BEL = ([0, 32], [16, 8])
    BACK = ([0, 48], [16, 8])
    HORN = ([32, 32], [8, 8])
    EYE = ([48, 32], [4, 4])
    TEETH = ([56, 32], [4, 4])
    MOUTH = ([48, 40], [8, 4])
    bones = [{'name': 'root', 'pivot': [0, 0, 0]},
             {'name': 'base', 'parent': 'root', 'pivot': [R, 2, 0]}]
    parent = 'base'
    for i in range(SEG):
        f = i / (SEG - 1)
        # thin tail at the base, thick body, neck tapering to the head
        w = 2.0 + 7.0 * math.sin(math.pi * min(1.0, f * 1.15)) ** 0.8
        z0 = -L * i
        bone = {'name': 's%d' % i, 'parent': parent, 'pivot': [R, 2, z0],
                'cubes': [{'origin': [R - w / 2, 2 - w / 2, z0 - L - 0.5], 'size': [w, w, L + 1.0], 'uv': faces(SC, SC, BEL)}]}
        if 2 < i < SEG - 2 and i % 2 == 0:
            bone['cubes'].append({'origin': [R - 0.4, 2 + w / 2 - 0.3, z0 - L * 0.7], 'size': [0.8, w * 0.55, L * 0.45], 'uv': faces(BACK)})
        if i in (5, 7, 13, 15):
            sd = 1 if i % 2 else -1
            bone['cubes'].append({'origin': [R + sd * (w / 2) - (2 if sd < 0 else 0), 2 - w / 2 - 3, z0 - L * 0.6], 'size': [2, 4, 2],
                                  'uv': faces(SC)})
            bone['cubes'].append({'origin': [R + sd * (w / 2) - (2 if sd < 0 else 0), 2 - w / 2 - 3.6, z0 - L * 0.6 - 1.2], 'size': [2, 0.8, 1.6],
                                  'uv': faces(HORN)})
        bones.append(bone)
        parent = 's%d' % i
    zh = -L * SEG
    head = {'name': 'head', 'parent': parent, 'pivot': [R, 2, zh], 'cubes': [
        {'origin': [R - 5, -2.5, zh - 9], 'size': [10, 8, 9], 'uv': faces(SC, SC, BEL)},           # skull
        {'origin': [R - 3.2, -1.5, zh - 18], 'size': [6.4, 4.5, 9], 'uv': faces(SC, SC, MOUTH)},   # snout
        {'origin': [R - 4.6, 3.2, zh - 7.5], 'size': [2.2, 1.6, 2.2], 'uv': faces(EYE)},
        {'origin': [R + 2.4, 3.2, zh - 7.5], 'size': [2.2, 1.6, 2.2], 'uv': faces(EYE)},
        {'origin': [R - 3.0, -2.4, zh - 17.5], 'size': [6.0, 1.0, 8.0], 'uv': faces(TEETH)},
    ]}
    horns = [{'name': 'horn_l', 'parent': 'head', 'pivot': [R - 3.5, 5.5, zh - 2], 'rotation': [-35, -15, 0],
              'cubes': [{'origin': [R - 4.5, 5.5, zh - 2], 'size': [2, 2, 11], 'uv': faces(HORN)}]},
             {'name': 'horn_r', 'parent': 'head', 'pivot': [R + 3.5, 5.5, zh - 2], 'rotation': [-35, 15, 0],
              'cubes': [{'origin': [R + 2.5, 5.5, zh - 2], 'size': [2, 2, 11], 'uv': faces(HORN)}]},
             {'name': 'jaw', 'parent': 'head', 'pivot': [R, -2.5, zh - 4], 'cubes': [
                 {'origin': [R - 3.0, -5.0, zh - 17.5], 'size': [6.0, 2.6, 13.5], 'uv': faces(SC, MOUTH, BEL)},
                 {'origin': [R - 2.8, -2.6, zh - 17.0], 'size': [5.6, 1.0, 7.0], 'uv': faces(TEETH)}]},
             {'name': 'whisker_l', 'parent': 'head', 'pivot': [R - 3, 0, zh - 16], 'rotation': [10, 35, 0],
              'cubes': [{'origin': [R - 3.4, 0, zh - 16], 'size': [0.6, 0.6, 14], 'uv': faces(HORN)}]},
             {'name': 'whisker_r', 'parent': 'head', 'pivot': [R + 3, 0, zh - 16], 'rotation': [10, -35, 0],
              'cubes': [{'origin': [R + 2.8, 0, zh - 16], 'size': [0.6, 0.6, 14], 'uv': faces(HORN)}]}]
    bones += [head] + horns
    wjson(os.path.join(RP, 'models', 'entity', 'dragon_spirit.geo.json'), gen_models.geo('geometry.beyblade.dragon', bones, T, T, (8, 10)))
    # coil: every segment turns by `turn` and climbs; the body ripples
    tilt = math.degrees(math.atan2(3.0, turn))
    coil = {'loop': True, 'bones': {
        'root': {'rotation': [0, 'q.life_time * 55', 0],
                 'scale': ['math.min(1, q.life_time * 1.6)', 'math.min(1, q.life_time * 1.6)', 'math.min(1, q.life_time * 1.6)'],
                 'position': [0, 'math.sin(q.life_time * 90) * 1.5', 0]},
        'base': {'position': [0, 4, 0], 'rotation': [0, 0, round(-tilt, 2)]}}}
    for i in range(SEG):
        neck = i >= SEG - 5
        if neck:
            # the neck rears up out of the coil
            coil['bones']['s%d' % i] = {'rotation': ['-16 + math.sin(q.life_time * 150 - %d) * 4' % (i * 35), '%.2f' % (turn * 0.25), 0]}
            continue
        coil['bones']['s%d' % i] = {'rotation': ['-3 + math.sin(q.life_time * 220 - %d) * 2' % (i * 35), '%.2f + math.sin(q.life_time * 160 - %d) * 2' % (turn, i * 40),
                                                 'math.sin(q.life_time * 180 - %d) * 2' % (i * 30)]}
    coil['bones']['head'] = {'rotation': ['20 + math.sin(q.life_time * 120) * 6', '-25', 0]}
    coil['bones']['jaw'] = {'rotation': ['8 + math.sin(q.life_time * 200) * 4', 0, 0]}
    coil['bones']['whisker_l'] = {'rotation': ['math.sin(q.life_time * 260) * 12', 0, 0]}
    coil['bones']['whisker_r'] = {'rotation': ['math.sin(q.life_time * 260 + 90) * 12', 0, 0]}
    roar = {'loop': True, 'bones': {'jaw': {'rotation': ['30 + math.sin(q.life_time * 900) * 4', 0, 0]},
                                    'head': {'rotation': ['-25', 0, 0]}}}
    wjson(os.path.join(RP, 'animations', 'dragon.animation.json'), {'format_version': '1.8.0', 'animations': {
        'animation.beyblade.dragon.coil': coil, 'animation.beyblade.dragon.roar': roar}})
    wjson(os.path.join(RP, 'entity', 'dragon_spirit.entity.json'), {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {
        'identifier': 'beyblade:dragon_spirit', 'materials': {'default': 'entity_emissive_alpha'},
        'textures': {'default': 'textures/entity/bey/dragon'}, 'geometry': {'default': 'geometry.beyblade.dragon'},
        'animations': {'coil': 'animation.beyblade.dragon.coil', 'roar': 'animation.beyblade.dragon.roar',
                       'ctl': 'controller.animation.beyblade.dragon'},
        'scripts': {'animate': ['ctl']}, 'render_controllers': ['controller.render.beyblade.dragon']}}})


# ------------------------------------------------------------------ particles
FX = ['soft', 'flare', 'star', 'wave', 'wisp', 'smoke', 'hex', 'pegasus', 'eagle', 'dragon', 'peacock', 'sword', 'clock', 'lion', 'feather', 'bolt']
SPIRITS = {'libra': 'hex', 'ldrago': 'dragon', 'leone': 'lion', 'eagle': 'eagle', 'pegasus': 'pegasus', 'tempo': 'clock', 'variares': 'sword',
           'beffal': 'peacock'}


def particle(pid, tex, *, n=1, life=0.6, speed=0.0, size='0.3', color=('1', '1', '1', '1'), shape='point', radius=0.2, direction=None,
             accel=(0, 0, 0), drag=0.0, mat='particles_add', facing='rotate_xyz', size_y=None, rate=None):
    comps = {}
    if rate:
        comps['minecraft:emitter_rate_steady'] = {'spawn_rate': rate, 'max_particles': 200}
        comps['minecraft:emitter_lifetime_once'] = {'active_time': 0.2}
    else:
        comps['minecraft:emitter_rate_instant'] = {'num_particles': n}
        comps['minecraft:emitter_lifetime_once'] = {'active_time': 0}
    if shape == 'point':
        sh = {'offset': [0, 0, 0]}
        if direction:
            sh['direction'] = direction
        comps['minecraft:emitter_shape_point'] = sh
    elif shape == 'sphere':
        comps['minecraft:emitter_shape_sphere'] = {'radius': radius, 'direction': direction or 'outwards'}
    elif shape == 'disc':
        comps['minecraft:emitter_shape_disc'] = {'radius': radius, 'plane_normal': 'y', 'direction': direction or 'outwards'}
    comps['minecraft:particle_lifetime_expression'] = {'max_lifetime': life}
    comps['minecraft:particle_initial_speed'] = speed
    comps['minecraft:particle_motion_dynamic'] = {'linear_acceleration': list(accel), 'linear_drag_coefficient': drag}
    comps['minecraft:particle_appearance_billboard'] = {
        'size': [size, size_y or size], 'facing_camera_mode': facing,
        'uv': {'texture_width': 1, 'texture_height': 1, 'uv': [0, 0], 'uv_size': [1, 1]}}
    if facing == 'lookat_direction':
        comps['minecraft:particle_appearance_billboard']['direction'] = {'mode': 'derive_from_velocity', 'min_speed_threshold': 0.01}
    comps['minecraft:particle_appearance_tinting'] = {'color': list(color)}
    wjson(os.path.join(RP, 'particles', pid.split(':')[1] + '.particle.json'), {'format_version': '1.10.0', 'particle_effect': {
        'description': {'identifier': pid, 'basic_render_parameters': {'material': mat, 'texture': 'textures/particle/beyblade/' + tex}},
        'components': comps}})


def particles():
    dst = os.path.join(RP, 'textures', 'particle', 'beyblade')
    os.makedirs(dst, exist_ok=True)
    for f in FX:
        shutil.copy(os.path.join(JA, 'textures', 'fx', f + '.png'), os.path.join(dst, f + '.png'))
    fade = '1 - v.particle_age / v.particle_lifetime'
    vc = ('v.color.r ?? 1', 'v.color.g ?? 1', 'v.color.b ?? 1')
    # clash wind: streaks blown along v.dir
    particle('beyblade:wind', 'soft', n=10, life=0.5, speed='6 + v.particle_random_1 * 6', size='0.12', size_y='0.9',
             direction=['v.dir.x + (v.emitter_random_1 - 0.5) * 0.7', '0.08 + v.emitter_random_2 * 0.25', 'v.dir.z + (v.emitter_random_3 - 0.5) * 0.7'],
             drag=3.0, facing='lookat_direction', color=('0.95', '0.97', '1', fade), mat='particles_blend')
    particle('beyblade:flash', 'flare', n=1, life=0.25, size='0.6 + v.particle_age * 9', color=(*vc, fade))
    particle('beyblade:dust', 'smoke', n=24, life=0.8, speed=7, shape='disc', radius=0.3, size='0.35 + v.particle_age * 0.6', drag=4.5,
             color=('0.78', '0.74', '0.66', fade + ' * 0.8'), mat='particles_blend')
    particle('beyblade:spark', 'flare', n=12, life=0.4, speed=5, shape='sphere', radius=0.1, size='0.08', accel=(0, -12, 0), drag=1.0,
             color=('1', '0.85', '0.4', fade))
    particle('beyblade:star', 'star', n=1, life=1.2, speed=0.6, direction=[0, 1, 0], size='0.5', color=('1', '0.92', '0.6', fade))
    particle('beyblade:fire', 'flare', n=4, life=0.7, speed=1.6, shape='sphere', radius=0.3, direction=[0, 1, 0], size='0.35 - v.particle_age * 0.3',
             accel=(0, 2, 0), color=('1', '0.45 + v.particle_random_1 * 0.3', '0.08', fade))
    particle('beyblade:sand', 'smoke', n=6, life=1.0, speed=1.5, shape='sphere', radius=0.4, size='0.3', accel=(0, -3, 0),
             color=('0.86', '0.76', '0.5', fade), mat='particles_blend')
    particle('beyblade:puff', 'smoke', n=1, life=0.9, speed=1.2, direction=[0, 1, 0], size='0.4 + v.particle_age', drag=1.0,
             color=('0.93', '0.95', '1', fade + ' * 0.7'), mat='particles_blend')
    particle('beyblade:trail', 'soft', n=1, life=0.35, size='0.45 - v.particle_age', color=(*vc, fade + ' * 0.8'))
    particle('beyblade:ring', 'wave', n=1, life=0.6, size='0.5 + v.particle_age * (v.size ?? 10)', facing='emitter_transform_xz',
             color=(*vc, fade))
    particle('beyblade:beam', 'soft', n=1, life=0.5, size='0.5', size_y='6', facing='rotate_y', color=(*vc, fade))
    for k, tex in SPIRITS.items():
        particle('beyblade:spirit_' + k, tex, n=1, life=1.6, speed=0.4, direction=[0, 1, 0],
                 size='math.min(1, v.particle_age * 4) * (v.size ?? 2.5)', color=(*vc, fade + ' * 0.95'))
    particle('beyblade:feather', 'feather', n=6, life=1.2, speed=3, shape='sphere', radius=0.3, size='0.3', accel=(0, -2, 0), drag=1.0,
             color=(*vc, fade))
    particle('beyblade:lightning', 'bolt', n=1, life=0.35, size='0.8', size_y='7', facing='rotate_y', color=('0.85', '0.9', '1', fade))


# ------------------------------------------------------------------ items, block, recipes
def items():
    tex = {}
    idir = os.path.join(RP, 'textures', 'items', 'beyblade')
    os.makedirs(idir, exist_ok=True)

    def item(ident, icon_png, name_key, stack=1, cat='equipment'):
        n = ident.split(':')[1]
        shutil.copy(icon_png, os.path.join(idir, n + '.png'))
        tex['beyblade_' + n] = {'textures': 'textures/items/beyblade/' + n}
        wjson(os.path.join(BP, 'items', n + '.json'), {'format_version': '1.21.0', 'minecraft:item': {
            'description': {'identifier': ident, 'menu_category': {'category': cat}},
            'components': {'minecraft:icon': 'beyblade_' + n, 'minecraft:max_stack_size': stack,
                           'minecraft:display_name': {'value': name_key}}}})
    ti = os.path.join(JA, 'textures', 'item')
    kinds = gen_models.KINDS
    items_of = {'libra': 'flame_libra', 'ldrago': 'ldrago_destruction', 'leone': 'rock_leone', 'eagle': 'earth_eagle', 'pegasus': 'storm_pegasus',
                'tempo': 'twisted_tempo', 'variares': 'variares', 'beffal': 'evil_beffal'}
    commons = ['iron_bull', 'frost_wolf', 'jade_turtle', 'thunder_viper', 'shadow_bat', 'sky_falcon', 'crimson_scorpion', 'golden_phoenix',
               'ocean_shark', 'storm_fox']
    for k in kinds:
        item('beyblade:' + items_of[k], os.path.join(ti, k + '_icon.png'), 'item.librabeyblade.' + items_of[k])
    for i, c in enumerate(commons):
        item('beyblade:common_' + c, os.path.join(ti, 'common_%d_icon.png' % i), 'item.librabeyblade.common_' + c)
    for t in list(DATA['tracks']) + list(DATA['tips']):
        item('beyblade:part_' + t, os.path.join(ti, 'part_' + t + '.png'), 'item.librabeyblade.part_' + t, stack=16, cat='items')
    item('beyblade:special', os.path.join(ti, 'launcher.png'), 'item.beyblade.special', cat='equipment')
    item('beyblade:recall', os.path.join(ti, 'standard_launcher.png'), 'item.beyblade.recall', cat='equipment')
    item('beyblade:stadium', os.path.join(ti, 'stadium.png'), 'item.librabeyblade.stadium', stack=16, cat='items')
    wjson(os.path.join(RP, 'textures', 'item_texture.json'), {'resource_pack_name': 'beyblade', 'texture_name': 'atlas.items', 'texture_data': tex})
    # the workbench block
    bdir = os.path.join(RP, 'textures', 'blocks', 'beyblade')
    os.makedirs(bdir, exist_ok=True)
    for f in ('top', 'side', 'bottom'):
        shutil.copy(os.path.join(JA, 'textures', 'block', 'bey_workbench_%s.png' % f), os.path.join(bdir, 'workbench_%s.png' % f))
    wjson(os.path.join(BP, 'blocks', 'workbench.json'), {'format_version': '1.21.0', 'minecraft:block': {
        'description': {'identifier': 'beyblade:workbench', 'menu_category': {'category': 'equipment'}},
        'components': {'minecraft:destructible_by_mining': {'seconds_to_destroy': 1.5}, 'minecraft:destructible_by_explosion': {'explosion_resistance': 6},
                       'minecraft:geometry': 'minecraft:geometry.full_block',
                       'minecraft:material_instances': {'*': {'texture': 'beyblade_workbench_side', 'render_method': 'opaque'},
                                                        'up': {'texture': 'beyblade_workbench_top', 'render_method': 'opaque'},
                                                        'down': {'texture': 'beyblade_workbench_bottom', 'render_method': 'opaque'}},
                       'minecraft:display_name': 'tile.beyblade:workbench.name'}}})
    wjson(os.path.join(RP, 'textures', 'terrain_texture.json'), {'resource_pack_name': 'beyblade', 'texture_name': 'atlas.terrain', 'padding': 8,
                                                                 'num_mip_levels': 4, 'texture_data': {
            'beyblade_workbench_%s' % f: {'textures': 'textures/blocks/beyblade/workbench_%s' % f} for f in ('top', 'side', 'bottom')}})
    wjson(os.path.join(RP, 'blocks.json'), {'format_version': [1, 1, 0], 'beyblade:workbench': {'sound': 'wood'}})
    # recipes: the Java recipes, ids moved to the bedrock namespace
    rename = {'librabeyblade:bey_workbench': 'beyblade:workbench'}
    for k, v in items_of.items():
        rename['librabeyblade:' + v] = 'beyblade:' + v
    n = 0
    for f in sorted(os.listdir(JDATA)):
        r = json.load(open(os.path.join(JDATA, f)))
        res = r['result']['item']
        out_id = rename.get(res, res.replace('librabeyblade:', 'beyblade:'))
        if out_id.endswith('_launcher') or 'librabeyblade' in out_id:
            continue
        if not (out_id.startswith('beyblade:part_track') or out_id.startswith('beyblade:part_tip') or out_id in rename.values()
                or out_id.startswith('beyblade:common_') or out_id == 'beyblade:stadium'):
            continue
        ident = 'beyblade:' + f[:-5]
        tags = ['crafting_table']
        if r['type'].endswith('shapeless'):
            body = {'description': {'identifier': ident}, 'tags': tags, 'ingredients': [{'item': i['item']} for i in r['ingredients']],
                    'result': {'item': out_id, 'count': r['result'].get('count', 1)}}
            wjson(os.path.join(BP, 'recipes', f), {'format_version': '1.20.10', 'minecraft:recipe_shapeless': body})
        else:
            body = {'description': {'identifier': ident}, 'tags': tags, 'pattern': r['pattern'],
                    'key': {k2: {'item': v2['item']} for k2, v2 in r['key'].items()}, 'result': {'item': out_id, 'count': r['result'].get('count', 1)}}
            wjson(os.path.join(BP, 'recipes', f), {'format_version': '1.20.10', 'minecraft:recipe_shaped': body})
        n += 1
    for nm, pat, key in (('special', ['F', 'S'], {'F': 'minecraft:flint', 'S': 'minecraft:stick'}),
                         ('recall', ['S', 'F'], {'F': 'minecraft:string', 'S': 'minecraft:stick'})):
        wjson(os.path.join(BP, 'recipes', 'beyblade_' + nm + '.json'), {'format_version': '1.20.10', 'minecraft:recipe_shaped': {
            'description': {'identifier': 'beyblade:' + nm}, 'tags': ['crafting_table'], 'pattern': pat,
            'key': {k3: {'item': v3} for k3, v3 in key.items()}, 'result': {'item': 'beyblade:' + nm}}})
    return n


# ------------------------------------------------------------------ sounds and texts
def sounds():
    src = os.path.join(JA, 'sounds')
    dst = os.path.join(RP, 'sounds', 'beyblade')
    os.makedirs(dst, exist_ok=True)
    defs = {}
    java = json.load(open(os.path.join(JA, 'sounds.json')))
    for k, v in java.items():
        files = []
        for s in v['sounds']:
            nm = (s['name'] if isinstance(s, dict) else s).split(':', 1)[1]
            if os.path.exists(os.path.join(src, nm + '.ogg')):
                shutil.copy(os.path.join(src, nm + '.ogg'), os.path.join(dst, nm + '.ogg'))
                files.append('sounds/beyblade/' + nm)
        if files:
            defs['beyblade.' + k] = {'category': 'neutral', 'max_distance': 48, 'sounds': files}
    wjson(os.path.join(RP, 'sounds', 'sound_definitions.json'), {'format_version': '1.20.20', 'sound_definitions': defs})
    return len(defs)


def texts():
    keys = {}
    for k, v in EN.items():
        if k.startswith(('item.librabeyblade.', 'part.librabeyblade.')):
            keys[k] = (v, TR.get(k, v))
    extra = {
        'item.beyblade.special': ('Special Move', 'Özel Hamle'),
        'item.beyblade.recall': ('Recall Bey', 'Beyi Geri Çağır'),
        'tile.beyblade:workbench.name': ('Beyblade Workbench', 'Beyblade Tezgahı'),
        'entity.beyblade:bey.name': ('Beyblade', 'Beyblade'),
        'entity.beyblade:dragon_spirit.name': ('Dragon Spirit', 'Ejderha Ruhu'),
        'item.spawn_egg.entity.beyblade:bey.name': ('Spawn Rival Beyblade', 'Rakip Beyblade Çıkar'),
        'pack.name': ('Beyblade Metal Fight', 'Beyblade Metal Fight'),
        'pack.description': ('Metal Fight beyblades', 'Metal Fight beyblade\'leri'),
    }
    keys.update(extra)
    os.makedirs(os.path.join(RP, 'texts'), exist_ok=True)
    for lang, ix in (('en_US', 0), ('tr_TR', 1)):
        with open(os.path.join(RP, 'texts', lang + '.lang'), 'w', encoding='utf-8') as f:
            for k, v in keys.items():
                f.write('%s=%s\n' % (k, v[ix].replace('\n', ' ')))
    wjson(os.path.join(RP, 'texts', 'languages.json'), ['en_US', 'tr_TR'])


def main():
    if os.path.isdir(OUT):
        for p in (BP, RP):
            if os.path.isdir(p):
                shutil.rmtree(p)
    global DATA
    DATA = gen_models.main(RP)
    manifests()
    names = animations()
    bey_client(names)
    bey_behaviour()
    dragon()
    particles()
    nrec = items()
    ns = sounds()
    texts()
    print('packs built: %d animations, %d recipes, %d sounds' % (len(names), nrec, ns))


if __name__ == '__main__':
    main()
