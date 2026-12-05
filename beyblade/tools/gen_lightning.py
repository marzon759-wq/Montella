#!/usr/bin/env python3
"""Lightning L-Drago textures: the top view, parts and item icons, plus the purple "dark power" copies of the
fire dragon textures (same remap as Fx.dark in the client code)."""
import os, shutil
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), '..', 'common', 'src', 'main', 'resources', 'assets', 'librabeyblade', 'textures')


def p(*a):
    return os.path.join(ROOT, *a)


def dark(c):
    r, g, b = c[0] / 255, c[1] / 255, c[2] / 255
    r2 = 0.55 * r + 0.4 * g
    g2 = 0.55 * g + 0.2 * b
    b2 = max(b, 0.95 * r)
    return tuple(int(max(0, min(1, x)) * 255) for x in (r2, g2, b2)) + tuple(c[3:])


def remap(src, dst):
    im = Image.open(src).convert('RGBA')
    im.putdata([dark(px) for px in im.getdata()])
    im.save(dst)


def hexagon(d, cx, cy, r, fill, outline=None):
    import math
    pts = [(cx + r * math.cos(math.pi / 6 + i * math.pi / 3), cy + r * math.sin(math.pi / 6 + i * math.pi / 3)) for i in range(6)]
    d.polygon(pts, fill=fill, outline=outline)


def main():
    # the stadium top view already is the anime's Lightning L-Drago: same face, glow and parts
    for k in ('face', 'glow', 'parts'):
        shutil.copy(p('entity', 'ldrago_%s.png' % k), p('entity', 'lightning_%s.png' % k))
    remap(p('entity', 'ldrago_dragon.png'), p('entity', 'lightning_dragon.png'))
    remap(p('fx', 'dragon_flight.png'), p('fx', 'lightning_dragon_flight.png'))

    face = Image.open(p('entity', 'ldrago_face.png')).convert('RGBA')
    # icon: the top view with a thin violet rim of dark power
    icon = face.resize((64, 64), Image.LANCZOS)
    glow = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((1, 1, 62, 62), outline=(150, 60, 230, 200), width=2)
    Image.alpha_composite(glow, icon).save(p('item', 'lightning_icon.png'))
    remap(p('item', 'rival_ldrago.png'), p('item', 'rival_lightning.png'))
    # launcher: L-Drago's left-spin launcher, violet trim
    l = Image.open(p('item', 'ldrago_launcher.png')).convert('RGBA')
    px = l.load()
    for y in range(l.height):
        for x in range(l.width):
            c = px[x, y]
            if c[0] > c[1] + 60 and c[0] > c[2] + 40:
                px[x, y] = dark(c)
    l.save(p('item', 'lightning_launcher.png'))
    # face bolt: blue hexagon with the pink dragon emblem (cut out of the top view)
    bolt = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(bolt)
    hexagon(d, 16, 16, 15, (176, 160, 104, 255))
    hexagon(d, 16, 16, 13.5, (30, 63, 138, 255))
    emb = face.crop((370, 370, 654, 654)).resize((20, 20), Image.LANCZOS)
    bolt.alpha_composite(emb, (6, 6))
    bolt.save(p('item', 'part_bolt_lightning.png'))
    # energy ring: clear white plastic with red stripes
    ring = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(ring)
    d.ellipse((2, 2, 29, 29), fill=(232, 236, 242, 235), outline=(176, 160, 104, 255))
    d.ellipse((10, 10, 21, 21), fill=(0, 0, 0, 0), outline=(176, 160, 104, 255))
    d.arc((5, 5, 26, 26), 200, 320, fill=(214, 30, 70, 255), width=2)
    d.arc((5, 5, 26, 26), 20, 140, fill=(214, 30, 70, 255), width=2)
    ring.save(p('item', 'part_ring_lightning.png'))
    shutil.copy(p('item', 'part_wheel_ldrago.png'), p('item', 'part_wheel_lightning.png'))


if __name__ == '__main__':
    main()


# ---- items, lang, recipes and loot ------------------------------------------------------------------------------
import json

RES = os.path.join(os.path.dirname(__file__), '..', 'common', 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'librabeyblade')
DATA = os.path.join(RES, 'data', 'librabeyblade')

LANG = {
    'en_us': {
        'hud.librabeyblade.title.lightning': 'Lightning L-Drago',
        'entity.librabeyblade.lightning': 'Lightning L-Drago',
        'item.librabeyblade.lightning_ldrago': 'Lightning L-Drago 100HF',
        'item.librabeyblade.lightning_ldrago.desc': 'Legendary left-spin attack type ruled by the dark power - steals spin and takes hold of rivals',
        'item.librabeyblade.lightning_ldrago.desc2': 'Launch it with the Lightning Launcher. Special moves:',
        'item.librabeyblade.lightning_launcher': 'Lightning Launcher (Left Spin)',
        'item.librabeyblade.lightning_launcher.desc': 'Hold right click to wind the ripcord, release to launch Lightning L-Drago',
        'item.librabeyblade.rival_lightning': 'Rival Lightning L-Drago',
        'item.librabeyblade.rival_lightning.desc': 'Launches a rival Lightning L-Drago that battles on its own',
        'ability.librabeyblade.lightning.1': 'Dark Dragon Awakening',
        'ability.librabeyblade.lightning.2': 'Spin Steal: Dark Absorb',
        'ability.librabeyblade.lightning.3': 'Dragon Emperor Soaring Bite Strike',
        'ability.librabeyblade.lightning.4': 'Dragon Emperor Violet Fang',
        'ability.librabeyblade.lightning.5': 'Dragon Emperor Life Destructor (pillar of light)',
        'ability.librabeyblade.lightning.6': 'Dark Power: Possession',
        'msg.librabeyblade.ability.lightning': '§5§lLIGHTNING L-DRAGO! §r§d%s!',
        'dodge.librabeyblade.lightning': 'Reverse Slip! (stole spin)',
        'part.librabeyblade.bolt_lightning': 'Lightning L-Drago Face Bolt',
        'item.librabeyblade.part_bolt_lightning': 'Lightning L-Drago Face Bolt',
        'part.librabeyblade.ring_lightning': 'Lightning L-Drago Clear Wheel',
        'item.librabeyblade.part_ring_lightning': 'Lightning L-Drago Clear Wheel',
        'part.librabeyblade.wheel_lightning': 'Lightning Metal Wheel',
        'item.librabeyblade.part_wheel_lightning': 'Lightning Metal Wheel',
    },
    'tr_tr': {
        'hud.librabeyblade.title.lightning': 'Lightning L-Drago',
        'entity.librabeyblade.lightning': 'Lightning L-Drago',
        'item.librabeyblade.lightning_ldrago': 'Lightning L-Drago 100HF',
        'item.librabeyblade.lightning_ldrago.desc': 'Karanlık güce bağlı, sola dönen efsanevi saldırı tipi - dönüş çalar ve rakibi ele geçirir',
        'item.librabeyblade.lightning_ldrago.desc2': 'Lightning Fırlatıcı ile fırlat. Özel yetenekler:',
        'item.librabeyblade.lightning_launcher': 'Lightning Fırlatıcı (Sol Dönüş)',
        'item.librabeyblade.lightning_launcher.desc': "Sağ tık basılı tut: ipi gerip güç topla, bırak: Lightning L-Drago'yu fırlat",
        'item.librabeyblade.rival_lightning': 'Rakip Lightning L-Drago',
        'item.librabeyblade.rival_lightning.desc': 'Önüne kendi kendine savaşan rakip bir Lightning L-Drago fırlatır',
        'ability.librabeyblade.lightning.1': 'Karanlık Ejderha Uyanışı',
        'ability.librabeyblade.lightning.2': 'Dönüş Çalma: Karanlık Emici',
        'ability.librabeyblade.lightning.3': 'Ejderha İmparatoru Isırık Dalışı',
        'ability.librabeyblade.lightning.4': 'Ejderha İmparatoru Mor Pençe',
        'ability.librabeyblade.lightning.5': 'Ejderha İmparatoru Yaşam Yok Edici (ışık sütunu)',
        'ability.librabeyblade.lightning.6': 'Karanlık Güç: Ele Geçirme',
        'msg.librabeyblade.ability.lightning': '§5§lLIGHTNING L-DRAGO! §r§d%s!',
        'dodge.librabeyblade.lightning': 'Ters Kayma! (dönüş çaldı)',
        'part.librabeyblade.bolt_lightning': 'Lightning L-Drago Yüz Cıvatası',
        'item.librabeyblade.part_bolt_lightning': 'Lightning L-Drago Yüz Cıvatası',
        'part.librabeyblade.ring_lightning': 'Lightning L-Drago Şeffaf Çark',
        'item.librabeyblade.part_ring_lightning': 'Lightning L-Drago Şeffaf Çark',
        'part.librabeyblade.wheel_lightning': 'Lightning Metal Çark',
        'item.librabeyblade.part_wheel_lightning': 'Lightning Metal Çark',
    },
}


def wjson(path, data, indent=1):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=indent, ensure_ascii=False)


def data_files():
    for lang, entries in LANG.items():
        fn = os.path.join(ASSETS, 'lang', lang + '.json')
        with open(fn, encoding='utf-8') as f:
            d = json.load(f)
        d.update(entries)
        with open(fn, 'w', encoding='utf-8') as f:
            json.dump(d, f, indent=1, ensure_ascii=False)
    models = os.path.join(ASSETS, 'models', 'item')
    wjson(os.path.join(models, 'lightning_ldrago.json'), {'parent': 'builtin/entity', 'textures': {'particle': 'librabeyblade:item/lightning_icon'}})
    with open(os.path.join(models, 'ldrago_launcher.json')) as f:
        launcher = json.load(f)
    launcher['textures'] = {'t': 'librabeyblade:item/lightning_launcher', 'particle': 'librabeyblade:item/lightning_launcher'}
    wjson(os.path.join(models, 'lightning_launcher.json'), launcher)
    wjson(os.path.join(models, 'rival_lightning.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'librabeyblade:item/rival_lightning'}})
    for part in ('bolt', 'ring', 'wheel'):
        wjson(os.path.join(models, 'part_%s_lightning.json' % part),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'librabeyblade:item/part_%s_lightning' % part}})
    rec = os.path.join(DATA, 'recipes')
    wjson(os.path.join(rec, 'lightning_ldrago.json'), {
        'type': 'minecraft:crafting_shaped', 'pattern': ['ADA', 'DXD', 'ADA'],
        'key': {'A': {'item': 'minecraft:amethyst_block'}, 'D': {'item': 'minecraft:diamond'}, 'X': {'item': 'minecraft:netherite_ingot'}},
        'result': {'item': 'librabeyblade:lightning_ldrago'}})
    wjson(os.path.join(rec, 'lightning_launcher.json'), {
        'type': 'minecraft:crafting_shaped', 'pattern': ['III', ' RS', ' I '],
        'key': {'I': {'item': 'minecraft:iron_ingot'}, 'S': {'item': 'minecraft:string'}, 'R': {'item': 'minecraft:purple_dye'}},
        'result': {'item': 'librabeyblade:lightning_launcher'}})
    loot = os.path.join(DATA, 'loot_tables', 'chests', 'stadium.json')
    with open(loot) as f:
        lt = json.load(f)
    for pool in lt['pools']:
        names = [e.get('name') for e in pool['entries']]
        if 'librabeyblade:ldrago_destruction' in names and 'librabeyblade:lightning_ldrago' not in names:
            i = names.index('librabeyblade:ldrago_destruction')
            pool['entries'].insert(i + 1, dict(pool['entries'][i], name='librabeyblade:lightning_ldrago'))
    wjson(loot, lt)


if __name__ == '__main__':
    data_files()
