"""Builds the two packs of Cursed Dice (Lanetli Zarlar) for Minecraft Bedrock.

out/BP  behaviour pack: the dice entity, the items, the recipes, the language files and (after esbuild) the script
out/RP  resource pack:  the die model and its animations, item and die textures, particles, sounds, language files

Everything in out/ is generated: run ./build.sh, never edit out/ by hand.
"""
import json
import os
import random
import shutil
import sys
import time

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
OUT = os.path.join(ROOT, "out")
BP = os.path.join(OUT, "BP")
RP = os.path.join(OUT, "RP")
sys.path.insert(0, HERE)
from lang import LANGS, STRINGS, LANG_FILES  # noqa: E402

# a new version on every build: Minecraft keeps a pack it already has (same uuid and version) and ignores the new one
# Each part of a pack version must fit in 0..65535 (the game keeps them as 16-bit numbers; a bigger one makes the
# manifest unreadable and the import fails with "unknown pack name"): days since 1 Dec 2026, then minute of the day.
_mins = int((time.time() - 1_796_083_200) // 60)
VERSION = [1, _mins // 1440 + 1, _mins % 1440]
MIN_ENGINE = [1, 21, 0]
BP_UUID, BP_DATA, BP_SCRIPT = "6f0f2a51-3c55-4c8e-9a43-1d0e7b5a2c11", "b8e3d1a2-7f44-4b0d-8c61-2a9e5f3d7c22", "0d4c6b19-5e2a-4f87-a1b3-9c7d2e8f4a33"
RP_UUID, RP_RES = "a2b9c7d4-1e3f-4a5b-8c6d-7e9f0a1b2c44", "e5f6a7b8-9c0d-4e1f-a2b3-c4d5e6f7a855"
SERVER, SERVER_UI = "1.11.0", "1.2.0"

KINDS = ["cursed", "golden", "black"]          # the order is the value of the zar:kind property
ITEMS = {
    # id: (icon, stack, glint, creative group)
    "lanetli_zar": ("zar_lanetli", 16, False),
    "altin_zar": ("zar_altin", 16, True),
    "kara_zar": ("zar_kara", 16, True),
    "ugur_tilsimi": ("zar_tilsim", 1, False),
    "zar_defteri": ("zar_defter", 1, False),
}
S = 4  # the die texture is drawn at 4x the model's texture size, so its numbers are crisp


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ------------------------------------------------------------------ manifests
# plain names, not language keys: Minecraft reads the name while importing, before any language file, and a key there
# makes the import fail with "unknown pack name"
DESC = "Zarı at: 1 lanet, 20 mucize. / Throw the die: 1 is a curse, 20 a miracle."
def manifests():
    wjson(os.path.join(BP, "manifest.json"), {
        "format_version": 2,
        "header": {"name": "Lanetli Zarlar §d(Davranış)", "description": DESC, "uuid": BP_UUID, "version": VERSION,
                   "min_engine_version": MIN_ENGINE},
        "modules": [{"type": "data", "uuid": BP_DATA, "version": VERSION},
                    {"type": "script", "language": "javascript", "uuid": BP_SCRIPT, "entry": "scripts/main.js", "version": VERSION}],
        "dependencies": [{"module_name": "@minecraft/server", "version": SERVER},
                         {"module_name": "@minecraft/server-ui", "version": SERVER_UI},
                         {"uuid": RP_UUID, "version": VERSION}],
        "metadata": {"authors": ["Montella"]},
    })
    wjson(os.path.join(RP, "manifest.json"), {
        "format_version": 2,
        "header": {"name": "Lanetli Zarlar §d(Kaynak)", "description": DESC, "uuid": RP_UUID, "version": VERSION,
                   "min_engine_version": MIN_ENGINE},
        "modules": [{"type": "resources", "uuid": RP_RES, "version": VERSION}],
        "dependencies": [{"uuid": BP_UUID, "version": VERSION}],
        "metadata": {"authors": ["Montella"]},
    })


# ------------------------------------------------------------------ language files (the game's language decides)
def lang_files():
    for pack, prefix in ((BP, "bp"), (RP, "rp")):
        texts = os.path.join(pack, "texts")
        os.makedirs(texts, exist_ok=True)
        files = []
        for code, lang in LANG_FILES.items():
            lines = []
            for key, tr in STRINGS.items():
                if prefix == "bp" and not key.startswith("pack."):
                    continue
                val = tr.get(lang) or tr["en"]
                if key.startswith("pack.") and prefix == "rp":
                    val = val if key != "pack.name" else val.replace("§r§5", "§r§d")
                lines.append(f"{key}={val}")
            open(os.path.join(texts, f"{code}.lang"), "w", encoding="utf-8").write("\n".join(lines) + "\n")
            files.append(code)
        wjson(os.path.join(texts, "languages.json"), files)


# ------------------------------------------------------------------ pixel art
FONT = {  # 3x5 digits
    "0": ["###", "#.#", "#.#", "#.#", "###"], "1": [".#.", "##.", ".#.", ".#.", "###"],
    "2": ["###", "..#", "###", "#..", "###"], "3": ["###", "..#", ".##", "..#", "###"],
    "4": ["#.#", "#.#", "###", "..#", "..#"], "5": ["###", "#..", "###", "..#", "###"],
    "6": ["###", "#..", "###", "#.#", "###"], "7": ["###", "..#", ".#.", ".#.", ".#."],
    "8": ["###", "#.#", "###", "#.#", "###"], "9": ["###", "#.#", "###", "..#", "###"],
}


def draw_number(img, n, cx, cy, scale, fg, outline, glow=None):
    """the number n centred on (cx, cy), each font pixel scale x scale, with a 1px outline (and a soft glow)"""
    s = str(n)
    w = len(s) * 3 * scale + (len(s) - 1) * scale
    h = 5 * scale
    x0, y0 = int(cx - w / 2), int(cy - h / 2)
    mask = Image.new("L", img.size, 0)
    md = ImageDraw.Draw(mask)
    for i, ch in enumerate(s):
        gx = x0 + i * 4 * scale
        for r, row in enumerate(FONT[ch]):
            for c, v in enumerate(row):
                if v == "#":
                    md.rectangle([gx + c * scale, y0 + r * scale, gx + (c + 1) * scale - 1, y0 + (r + 1) * scale - 1], fill=255)
    if glow:
        g = mask.filter(ImageFilter.GaussianBlur(scale * 1.2))
        g = g.point(lambda v: min(255, int(v * 1.6)))
        layer = Image.new("RGBA", img.size, glow)
        img.alpha_composite(Image.composite(layer, Image.new("RGBA", img.size, (0, 0, 0, 0)), g))
    ring = mask.filter(ImageFilter.MaxFilter(5 if scale >= 3 else 3))
    img.paste(Image.new("RGBA", img.size, outline), (0, 0), ring)
    img.paste(Image.new("RGBA", img.size, fg), (0, 0), mask)


DIE_STYLE = {
    # face colour, edge colour, number colour, number outline, glow, speckle
    "cursed": ((228, 218, 194), (74, 26, 86), (176, 22, 34), (52, 8, 14), (255, 40, 60, 90), (150, 130, 110)),
    "golden": ((244, 196, 62), (128, 78, 8), (96, 52, 4), (250, 236, 170), (255, 250, 200, 70), (255, 236, 150)),
    "black": ((30, 22, 40), (150, 70, 220), (214, 120, 255), (24, 6, 40), (190, 90, 255, 120), (80, 50, 110)),
}
SIDE_NUMBERS = {"north": 7, "south": 13, "east": 4, "west": 17, "down": 1}


def die_face(style, number, rng):
    face, edge, num, out, glow, speck = DIE_STYLE[style]
    T = 8 * S
    im = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    a = np.zeros((T, T, 4), np.float32)
    yy, xx = np.mgrid[0:T, 0:T]
    # a rounded bevel: darker to the edge, a highlight up and left
    d = np.minimum.reduce([xx, yy, T - 1 - xx, T - 1 - yy]).astype(np.float32)
    bevel = np.clip(d / 4.0, 0, 1)
    light = 1.0 + 0.10 * (1 - (xx + yy) / (2 * T))
    base = np.array(face, np.float32)
    col = base[None, None, :] * light[..., None]
    noise = rng.normal(0, 5, (T, T))[..., None]
    col = col + noise
    for _ in range(26):  # speckles in the material
        px, py = rng.integers(3, T - 3, 2)
        col[py, px] = col[py, px] * 0.6 + np.array(speck) * 0.4
    edgec = np.array(edge, np.float32)
    col = col * bevel[..., None] + edgec[None, None, :] * (1 - bevel[..., None])
    a[..., :3] = np.clip(col, 0, 255)
    a[..., 3] = 255
    im = Image.fromarray(a.astype(np.uint8), "RGBA")
    if style == "cursed":  # hairline cracks
        dr = ImageDraw.Draw(im)
        x, y = rng.integers(4, T - 4), 3
        for _ in range(7):
            nx, ny = x + rng.integers(-3, 4), y + rng.integers(2, 5)
            dr.line([x, y, nx, ny], fill=(110, 70, 90, 255), width=1)
            x, y = nx, ny
    if number:
        draw_number(im, number, T / 2, T / 2, 3 if number >= 10 else 4, num + (255,), out + (255,), glow)
    return im


def number_tile(n):
    T = 8 * S
    im = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    if n == 1:
        fg, out, glow = (235, 30, 30, 255), (40, 0, 0, 255), (255, 0, 0, 140)
    elif n == 20:
        fg, out, glow = (255, 214, 50, 255), (70, 40, 0, 255), (255, 220, 60, 160)
    else:
        fg, out, glow = (252, 248, 236, 255), (24, 14, 30, 255), (255, 255, 255, 60)
    draw_number(im, n, T / 2, T / 2, 4 if n < 10 else 3, fg, out, glow)
    return im


# the model's texture: 64x64 (drawn at 256x256). Row 0: the six faces (north, south, east, west, up, down) of the
# body; rows below: the 20 numbers that lie on the top face, 8 per row.
FACES = ["north", "south", "east", "west", "up", "down"]


def num_uv(n):
    i = n - 1
    return [(i % 8) * 8, 8 + (i // 8) * 8]


def die_textures():
    tex = os.path.join(RP, "textures", "entity", "zar")
    for style in KINDS:
        rng = np.random.default_rng(11 + KINDS.index(style))
        atlas = Image.new("RGBA", (64 * S, 64 * S), (0, 0, 0, 0))
        for i, f in enumerate(FACES):
            atlas.paste(die_face(style, SIDE_NUMBERS.get(f), rng), (i * 8 * S, 0))
        for n in range(1, 21):
            u, v = num_uv(n)
            atlas.paste(number_tile(n), (u * S, v * S))
        save(atlas, os.path.join(tex, f"{style}.png"))


def die_model():
    faces = {f: {"uv": [i * 8, 0], "uv_size": [8, 8]} for i, f in enumerate(FACES)}
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "body", "parent": "root", "pivot": [0, 4, 0],
         "cubes": [{"origin": [-4, 0, -4], "size": [8, 8, 8], "uv": faces}]},
    ]
    for n in range(1, 21):
        bones.append({"name": f"n{n}", "parent": "body", "pivot": [0, 4, 0],
                      "cubes": [{"origin": [-4, 8.03, -4], "size": [8, 0, 8],
                                 "uv": {"up": {"uv": num_uv(n), "uv_size": [8, 8]}}}]})
    wjson(os.path.join(RP, "models", "entity", "zar_dice.geo.json"), {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.zar.dice", "texture_width": 64, "texture_height": 64,
                        "visible_bounds_width": 2, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.5, 0]},
        "bones": bones}]})

    # rolling: a tumble that slows as the die runs out of speed; landing: a squash and a hop; settled: it rises a
    # little, turns slowly and shows its number
    wjson(os.path.join(RP, "animations", "zar_dice.animation.json"), {"format_version": "1.8.0", "animations": {
        "animation.zar.roll": {"loop": True, "bones": {"body": {
            "rotation": ["q.anim_time * 940", "q.anim_time * 610", "q.anim_time * 470"]}}},
        "animation.zar.land": {"loop": "hold_on_last_frame", "animation_length": 0.6, "bones": {"body": {
            "rotation": {"0.0": [-40, 25, 30], "0.18": [8, 0, -6], "0.32": [-3, 0, 2], "0.45": [0, 0, 0]},
            "scale": {"0.0": [1, 1, 1], "0.12": [1.25, 0.7, 1.25], "0.26": [0.9, 1.2, 0.9], "0.4": [1.04, 0.97, 1.04],
                      "0.6": [1, 1, 1]}}}},
        "animation.zar.reveal": {"loop": True, "bones": {"root": {
            "position": [0, "math.min(q.anim_time, 0.6) / 0.6 * 3 + math.sin(q.anim_time * 160) * 0.5", 0],
            "rotation": [0, "q.anim_time * 40", 0]}}},
    }})
    wjson(os.path.join(RP, "animation_controllers", "zar_dice.animation_controllers.json"), {
        "format_version": "1.10.0", "animation_controllers": {"controller.animation.zar.dice": {
            "initial_state": "rolling",
            "states": {
                "rolling": {"animations": ["roll"], "transitions": [{"landed": "q.property('zar:state') == 1"}]},
                "landed": {"animations": ["land"], "transitions": [{"reveal": "q.property('zar:state') == 2"},
                                                                  {"rolling": "q.property('zar:state') == 0"}],
                           "blend_transition": 0.1},
                "reveal": {"animations": ["reveal"], "transitions": [{"rolling": "q.property('zar:state') == 0"}],
                           "blend_transition": 0.2},
            }}}})
    wjson(os.path.join(RP, "entity", "zar_dice.entity.json"), {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": "zar:dice",
        "materials": {"default": "entity_alphatest"},
        "textures": {k: f"textures/entity/zar/{k}" for k in KINDS},
        "geometry": {"default": "geometry.zar.dice"},
        "animations": {"roll": "animation.zar.roll", "land": "animation.zar.land", "reveal": "animation.zar.reveal",
                       "ctrl": "controller.animation.zar.dice"},
        "scripts": {"animate": ["ctrl"]},
        "render_controllers": ["controller.render.zar.dice"]}}})
    vis = [{"*": True}] + [{f"n{n}": f"q.property('zar:face') == {n}"} for n in range(1, 21)]
    wjson(os.path.join(RP, "render_controllers", "zar_dice.render_controllers.json"), {"format_version": "1.8.0", "render_controllers": {
        "controller.render.zar.dice": {
            "arrays": {"textures": {"Array.skins": [f"Texture.{k}" for k in KINDS]}},
            "geometry": "Geometry.default",
            "materials": [{"*": "Material.default"}],
            "textures": ["Array.skins[q.property('zar:kind')]"],
            "part_visibility": vis}}})


def die_entity():
    wjson(os.path.join(BP, "entities", "zar_dice.json"), {"format_version": "1.21.0", "minecraft:entity": {
        "description": {"identifier": "zar:dice", "is_spawnable": False, "is_summonable": True, "is_experimental": False,
                        "properties": {
                            "zar:face": {"type": "int", "range": [0, 20], "default": 0, "client_sync": True},
                            "zar:kind": {"type": "int", "range": [0, 2], "default": 0, "client_sync": True},
                            "zar:state": {"type": "int", "range": [0, 2], "default": 0, "client_sync": True}}},
        "components": {
            "minecraft:type_family": {"family": ["zar_dice", "inanimate"]},
            "minecraft:collision_box": {"width": 0.45, "height": 0.45},
            "minecraft:health": {"value": 20, "max": 20},
            "minecraft:damage_sensor": {"triggers": [{"cause": "all", "deals_damage": "no"}]},
            "minecraft:physics": {},
            "minecraft:pushable": {"is_pushable": False, "is_pushable_by_piston": True},
            "minecraft:nameable": {"always_show": True, "allow_name_tag_renaming": False},
            "minecraft:fire_immune": {},
            "minecraft:breathable": {"breathes_water": True, "breathes_air": True},
            "minecraft:persistent": {},
        }}})


# ------------------------------------------------------------------ items
def sprite(rows, pal):
    h, w = len(rows), len(rows[0])
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                im.putpixel((x, y), pal[ch] + (255,) if len(pal[ch]) == 3 else pal[ch])
    return im


DIE_ICON = [
    "......OOOO......",
    "....OOHHTTOO....",
    "..OOHHTTTTTTOO..",
    "OOHTTTTPPTTTTTOO",
    "OLLTTTTPPTTTTRRO",
    "OLLLLTTTTTTRRRRO",
    "OLLLLLLTTRRRRRRO",
    "OLLLLLLLRRRRRRRO",
    "OLPLLLLLRRRRRPRO",
    "OLLLLLLLRRRRRRRO",
    "OLLLLLPLRRRPRRRO",
    "OLLLLLLLRRRRRRRO",
    "OOLLLLLLRPRRRROO",
    "..OOLLLLRRRROO..",
    "....OOLLRROO....",
    "......OOOO......",
]
DIE_PAL = {
    "lanetli_zar": {"O": (58, 18, 70), "H": (255, 250, 236), "T": (232, 222, 198), "L": (196, 182, 156),
                    "R": (150, 136, 116), "P": (210, 20, 36)},
    "altin_zar": {"O": (110, 64, 6), "H": (255, 250, 200), "T": (252, 214, 82), "L": (226, 168, 40),
                  "R": (176, 118, 18), "P": (90, 40, 0)},
    "kara_zar": {"O": (150, 70, 220), "H": (90, 70, 120), "T": (46, 36, 60), "L": (32, 24, 44),
                 "R": (20, 14, 28), "P": (220, 140, 255)},
}
TALISMAN = [
    ".....GGGGG......",
    "....G.....G.....",
    "....G.....G.....",
    ".....G...G......",
    "......GgG.......",
    "......YEY.......",
    ".....YyyyY......",
    ".....FFFFF......",
    "....FFfFFFF.....",
    "....FFFFFfF.....",
    "....FfFFFFF.....",
    ".....FFFfFF.....",
    ".....FFFFF......",
    "......FfF.......",
    "......k.k.......",
    "................",
]
TAL_PAL = {"G": (240, 196, 70), "g": (170, 120, 30), "Y": (220, 170, 50), "y": (150, 100, 20), "E": (60, 220, 120),
           "F": (222, 200, 160), "f": (170, 140, 100), "k": (60, 50, 40)}
BOOK = [
    "................",
    "..BBBBBBBBBBB...",
    ".BbbbbbbbbbbBp..",
    ".BbbbbbbbbbbBp..",
    ".BbbbWWWWbbbBp..",
    ".BbbWWRWWWbbBp..",
    ".BbbWWWWWWbbBp..",
    ".BbbWWWWRWbbBp..",
    ".BbbbWWWWbbbBp..",
    ".BbbbbbbbbbbBp..",
    ".BbGGGGGGGGbBp..",
    ".BbbbbbbbbbbBp..",
    ".BbbbbbbbbbbBp..",
    ".BBBBBBBBBBBBp..",
    "..pppppppppppp..",
    "................",
]
BOOK_PAL = {"B": (40, 12, 52), "b": (104, 34, 128), "W": (236, 228, 208), "R": (210, 20, 36), "G": (230, 180, 60),
            "p": (232, 222, 190)}


def item_icons():
    tex = os.path.join(RP, "textures", "items")
    data = {}
    for item, (icon, _, _) in ITEMS.items():
        if item in DIE_PAL:
            im = sprite(DIE_ICON, DIE_PAL[item])
        elif item == "ugur_tilsimi":
            im = sprite(TALISMAN, TAL_PAL)
        else:
            im = sprite(BOOK, BOOK_PAL)
        save(im, os.path.join(tex, f"{icon}.png"))
        data[icon] = {"textures": f"textures/items/{icon}"}
    wjson(os.path.join(RP, "textures", "item_texture.json"),
          {"resource_pack_name": "zar", "texture_name": "atlas.items", "texture_data": data})
    for item, (icon, stack, glint) in ITEMS.items():
        comps = {"minecraft:icon": icon, "minecraft:max_stack_size": stack, "minecraft:glint": glint,
                 "minecraft:display_name": {"value": f"item.zar.{item}"}}
        if item == "ugur_tilsimi":
            comps["minecraft:allow_off_hand"] = True
        wjson(os.path.join(BP, "items", f"{item}.json"), {"format_version": "1.21.0", "minecraft:item": {
            "description": {"identifier": f"zar:{item}", "menu_category": {"category": "equipment"}},
            "components": comps}})


def recipes():
    def shaped(name, pattern, key, result):
        wjson(os.path.join(BP, "recipes", f"{name}.json"), {"format_version": "1.20.10", "minecraft:recipe_shaped": {
            "description": {"identifier": f"zar:{name}"}, "tags": ["crafting_table"], "pattern": pattern,
            "key": {k: {"item": v} for k, v in key.items()}, "result": {"item": result, "count": 1}}})
    shaped("lanetli_zar", ["BAB", "ASA", "BAB"],
           {"B": "minecraft:bone", "A": "minecraft:amethyst_shard", "S": "minecraft:spider_eye"}, "zar:lanetli_zar")
    shaped("altin_zar", ["GIG", "IZI", "GIG"],
           {"G": "minecraft:gold_block", "I": "minecraft:gold_ingot", "Z": "zar:lanetli_zar"}, "zar:altin_zar")
    shaped("kara_zar", ["CPC", "PZP", "CPC"],
           {"C": "minecraft:crying_obsidian", "P": "minecraft:ender_pearl", "Z": "zar:lanetli_zar"}, "zar:kara_zar")
    shaped("ugur_tilsimi", [" S ", "GRG", " E "],
           {"S": "minecraft:string", "G": "minecraft:gold_ingot", "R": "minecraft:rabbit_foot", "E": "minecraft:emerald"},
           "zar:ugur_tilsimi")
    wjson(os.path.join(BP, "recipes", "zar_defteri.json"), {"format_version": "1.20.10", "minecraft:recipe_shapeless": {
        "description": {"identifier": "zar:zar_defteri"}, "tags": ["crafting_table"],
        "ingredients": [{"item": "minecraft:book"}, {"item": "minecraft:bone"}],
        "result": {"item": "zar:zar_defteri", "count": 1}}})


# ------------------------------------------------------------------ particles
def particles():
    dot = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(dot)
    d.rectangle([1, 1, 6, 6], fill=(255, 255, 255, 255))
    save(dot, os.path.join(RP, "textures", "particle", "zar_dot.png"))
    star = sprite(["...W...", "...W...", "..WWW..", "WWWWWWW", "..WWW..", "...W...", "...W..."], {"W": (255, 255, 255)})
    save(star, os.path.join(RP, "textures", "particle", "zar_star.png"))
    soft = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    yy, xx = np.mgrid[0:16, 0:16]
    r = np.sqrt((xx - 7.5) ** 2 + (yy - 7.5) ** 2) / 7.5
    al = np.clip(1 - r, 0, 1) ** 1.6 * 255
    arr = np.zeros((16, 16, 4), np.uint8)
    arr[..., :3] = 255
    arr[..., 3] = al.astype(np.uint8)
    soft = Image.fromarray(arr, "RGBA")
    save(soft, os.path.join(RP, "textures", "particle", "zar_soft.png"))

    def bb(tex, size, w, h, uv_size=None):
        return {"size": size, "facing_camera_mode": "rotate_xyz",
                "uv": {"texture_width": w, "texture_height": h, "uv": [0, 0], "uv_size": uv_size or [w, h]}}

    def effect(ident, tex, material, comps):
        wjson(os.path.join(RP, "particles", f"{ident.split(':')[1]}.json"), {"format_version": "1.10.0", "particle_effect": {
            "description": {"identifier": ident, "basic_render_parameters": {"material": material, "texture": f"textures/particle/{tex}"}},
            "components": comps}})

    rainbow = {"gradient": {"0.0": "#FFFF4050", "0.2": "#FFFFC030", "0.4": "#FF50F070", "0.6": "#FF40B0FF",
                            "0.8": "#FFB060FF", "1.0": "#FFFF60C0"}, "interpolant": "v.particle_random_1"}
    # confetti: a burst of coloured paper for a natural 20 and the good rolls
    effect("zar:confetti", "zar_dot", "particles_alpha", {
        "minecraft:emitter_rate_instant": {"num_particles": 70},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:emitter_shape_sphere": {"radius": 0.3, "direction": [0, 1, 0]},
        "minecraft:particle_initial_speed": "math.random(5, 10)",
        "minecraft:particle_initial_spin": {"rotation": "math.random(0, 360)", "rotation_rate": "math.random(-400, 400)"},
        "minecraft:particle_lifetime_expression": {"max_lifetime": "math.random(1.6, 2.6)"},
        "minecraft:particle_motion_dynamic": {"linear_acceleration": ["math.sin(v.particle_age * 300 + v.particle_random_2 * 360) * 3", -5, "math.cos(v.particle_age * 300 + v.particle_random_3 * 360) * 3"],
                                              "linear_drag_coefficient": 2.2},
        "minecraft:particle_appearance_billboard": bb("zar_dot", ["0.07", "0.07 * math.abs(math.cos(v.particle_age * 500 + v.particle_random_4 * 360))"], 8, 8),
        "minecraft:particle_appearance_tinting": {"color": rainbow},
        "minecraft:particle_motion_collision": {"coefficient_of_restitution": 0.1, "collision_radius": 0.05},
    })
    # the spray of sparkles as the number is revealed, coloured by v.r v.g v.b from the script
    effect("zar:reveal", "zar_star", "particles_add", {
        "minecraft:emitter_rate_instant": {"num_particles": 28},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:emitter_shape_disc": {"radius": 0.2, "direction": "outwards", "plane_normal": [0, 1, 0]},
        "minecraft:particle_initial_speed": "math.random(1.5, 3.5)",
        "minecraft:particle_lifetime_expression": {"max_lifetime": "math.random(0.6, 1.1)"},
        "minecraft:particle_motion_dynamic": {"linear_acceleration": [0, 2.5, 0], "linear_drag_coefficient": 3},
        "minecraft:particle_appearance_billboard": bb("zar_star", ["0.12 * (1 - v.particle_age / v.particle_lifetime)", "0.12 * (1 - v.particle_age / v.particle_lifetime)"], 7, 7),
        "minecraft:particle_appearance_tinting": {"color": ["v.r ?? 1", "v.g ?? 1", "v.b ?? 1", 1]},
    })
    # the trail behind a die in the air
    effect("zar:trail", "zar_star", "particles_add", {
        "minecraft:emitter_rate_instant": {"num_particles": 2},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:emitter_shape_sphere": {"radius": 0.12},
        "minecraft:particle_initial_speed": 0.2,
        "minecraft:particle_lifetime_expression": {"max_lifetime": 0.5},
        "minecraft:particle_motion_dynamic": {"linear_acceleration": [0, 0.4, 0]},
        "minecraft:particle_appearance_billboard": bb("zar_star", ["0.08 * (1 - v.particle_age / v.particle_lifetime)", "0.08 * (1 - v.particle_age / v.particle_lifetime)"], 7, 7),
        "minecraft:particle_appearance_tinting": {"color": ["v.r ?? 1", "v.g ?? 1", "v.b ?? 1", 1]},
    })
    # the curse: purple-black smoke that rises and swirls round the victim
    effect("zar:curse", "zar_soft", "particles_alpha", {
        "minecraft:emitter_rate_instant": {"num_particles": 46},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:emitter_shape_disc": {"radius": 1.2, "plane_normal": [0, 1, 0], "direction": "inwards"},
        "minecraft:particle_initial_speed": "math.random(0.3, 1)",
        "minecraft:particle_lifetime_expression": {"max_lifetime": "math.random(1.4, 2.4)"},
        "minecraft:particle_motion_dynamic": {"linear_acceleration": ["math.cos(v.particle_age * 200) * 1.5", 1.6, "math.sin(v.particle_age * 200) * 1.5"], "linear_drag_coefficient": 1.2},
        "minecraft:particle_appearance_billboard": bb("zar_soft", ["0.25 + v.particle_age * 0.3", "0.25 + v.particle_age * 0.3"], 16, 16),
        "minecraft:particle_appearance_tinting": {"color": {"gradient": {"0.0": "#E0601080", "0.5": "#C0300850", "1.0": "#00100010"}, "interpolant": "v.particle_age / v.particle_lifetime"}},
    })
    # golden glitter that falls slowly: the good rolls
    effect("zar:glitter", "zar_star", "particles_add", {
        "minecraft:emitter_rate_instant": {"num_particles": 36},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:emitter_shape_sphere": {"radius": 1.3, "direction": "outwards"},
        "minecraft:particle_initial_speed": "math.random(0.2, 0.8)",
        "minecraft:particle_lifetime_expression": {"max_lifetime": "math.random(1, 2)"},
        "minecraft:particle_motion_dynamic": {"linear_acceleration": [0, -0.6, 0], "linear_drag_coefficient": 1},
        "minecraft:particle_appearance_billboard": bb("zar_star", ["0.1 * math.abs(math.sin(v.particle_age * 540 + v.particle_random_1 * 360))", "0.1 * math.abs(math.sin(v.particle_age * 540 + v.particle_random_1 * 360))"], 7, 7),
        "minecraft:particle_appearance_tinting": {"color": {"gradient": {"0.0": "#FFFFF0B0", "1.0": "#FFFFB020"}, "interpolant": "v.particle_random_2"}},
    })
    # the black die breaking: shards
    effect("zar:shatter", "zar_dot", "particles_alpha", {
        "minecraft:emitter_rate_instant": {"num_particles": 30},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:emitter_shape_sphere": {"radius": 0.2, "direction": "outwards"},
        "minecraft:particle_initial_speed": "math.random(2, 4)",
        "minecraft:particle_initial_spin": {"rotation": "math.random(0, 360)", "rotation_rate": "math.random(-600, 600)"},
        "minecraft:particle_lifetime_expression": {"max_lifetime": "math.random(0.6, 1.2)"},
        "minecraft:particle_motion_dynamic": {"linear_acceleration": [0, -12, 0]},
        "minecraft:particle_motion_collision": {"coefficient_of_restitution": 0.3, "collision_radius": 0.05},
        "minecraft:particle_appearance_billboard": bb("zar_dot", [0.06, 0.06], 8, 8),
        "minecraft:particle_appearance_tinting": {"color": {"gradient": {"0.0": "#FF1E1628", "0.5": "#FF9646DC", "1.0": "#FF140C1E"}, "interpolant": "v.particle_random_1"}},
    })


# ------------------------------------------------------------------ sounds
def sounds():
    src = os.path.join(ROOT, "tools", "sounds")
    dst = os.path.join(RP, "sounds", "zar")
    os.makedirs(dst, exist_ok=True)
    defs = {}
    for f in sorted(os.listdir(src)):
        if not f.endswith(".ogg"):
            continue
        shutil.copy(os.path.join(src, f), os.path.join(dst, f))
    groups = {}
    for f in sorted(os.listdir(dst)):
        name = f[:-4].rstrip("0123456789").rstrip("_")
        groups.setdefault(name, []).append(f"sounds/zar/{f[:-4]}")
    for name, files in groups.items():
        defs[f"zar.{name}"] = {"category": "player", "min_distance": 2.0, "max_distance": 24.0,
                               "sounds": [{"name": p, "volume": 1.0, "load_on_low_memory": True} for p in files]}
    wjson(os.path.join(RP, "sounds", "sound_definitions.json"), {"format_version": "1.20.20", "sound_definitions": defs})


# ------------------------------------------------------------------ pack icon
def pack_icon():
    W = 256
    im = Image.new("RGBA", (W, W), (0, 0, 0, 255))
    a = np.zeros((W, W, 4), np.float32)
    yy, xx = np.mgrid[0:W, 0:W]
    r = np.sqrt((xx - W / 2) ** 2 + (yy - W / 2) ** 2) / (W / 2)
    a[..., 0] = 70 * (1 - r * 0.8) + 10
    a[..., 1] = 14 * (1 - r) + 6
    a[..., 2] = 90 * (1 - r * 0.7) + 16
    a[..., 3] = 255
    im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")
    # three dice, the cursed one in front
    for item, (ox, oy, sc) in (("kara_zar", (18, 30, 7)), ("altin_zar", (130, 30, 7)), ("lanetli_zar", (52, 84, 10))):
        d = sprite(DIE_ICON, DIE_PAL[item]).resize((16 * sc, 16 * sc), Image.NEAREST)
        sh = Image.new("RGBA", d.size, (0, 0, 0, 0))
        sh.paste((0, 0, 0, 140), (0, 0), d)
        sh = sh.filter(ImageFilter.GaussianBlur(6))
        im.alpha_composite(sh, (ox + 6, oy + 10))
        im.alpha_composite(d, (ox, oy))
    # a "20" glowing on the front die
    glow = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    draw_number(glow, 20, 132, 117, 5, (255, 214, 50, 255), (70, 40, 0, 255), (255, 200, 60, 180))
    im.alpha_composite(glow)
    for p in (BP, RP):
        im.convert("RGB").save(os.path.join(p, "pack_icon.png"))
    return im


def main():
    for p in (BP, RP):
        if os.path.isdir(p):
            shutil.rmtree(p)
    os.makedirs(os.path.join(BP, "scripts"), exist_ok=True)
    manifests()
    lang_files()
    die_textures()
    die_model()
    die_entity()
    item_icons()
    recipes()
    particles()
    sounds()
    pack_icon()
    print("packs built, version", ".".join(map(str, VERSION)))


if __name__ == "__main__":
    main()
