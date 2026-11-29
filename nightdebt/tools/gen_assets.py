#!/usr/bin/env python3
"""Blocks, items and data of NIGHT DEBT: textures (painted here, some on the game's own templates so they sit right in
the world), models, blockstates, loot, recipes, tags, the Vault dimension and the sounds list."""
import json, os, sys, math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "common", "src", "main", "resources")
A = os.path.join(RES, "assets", "nightdebt")
D = os.path.join(RES, "data")
VAN = sys.argv[1] if len(sys.argv) > 1 else "/tmp/vanilla"
BLOODSEA = os.path.join(HERE, "..", "..", "bloodsea", "common", "src", "main", "resources", "assets", "bloodsea")


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)


def van(p):
    return Image.open(os.path.join(VAN, "assets", "minecraft", "textures", p)).convert("RGBA")


def save(img, p):
    p = os.path.join(A, "textures", p)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


R = random.Random(41)


def noise(n, seed, scale=1.0):
    rng = np.random.default_rng(seed)
    a = rng.random((n, n))
    return a


# ------------------------------------------------------------------ textures
def night_stone():
    """black stone with a few cold points of light in it, like a night sky set in rock"""
    base = np.array(van("block/deepslate.png").convert("L"), float) / 255.0
    img = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = base[y, x]
            c = np.array([10, 10, 20]) + v * np.array([34, 34, 52])
            img[y, x] = [*c.astype(int), 255]
    for (x, y, b) in [(3, 4, 220), (11, 2, 160), (8, 9, 255), (13, 12, 140), (2, 13, 180), (6, 14, 120), (14, 7, 200)]:
        img[y, x] = [b, b, min(255, b + 30), 255]
    save(Image.fromarray(img, "RGBA"), "block/night_stone.png")


def bed():
    """the stripped bed: a bare oak frame and the grey ticking of a mattress with the wool torn off"""
    planks = van("block/oak_planks.png")
    frame = Image.eval(planks, lambda v: v).convert("RGBA")
    px = frame.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            px[x, y] = (int(r * 0.7), int(g * 0.62), int(b * 0.55), 255)
    save(frame, "block/bed_frame.png")
    tick = Image.new("RGBA", (16, 16))
    tp = tick.load()
    for y in range(16):
        for x in range(16):
            stripe = 1.0 if x % 4 == 0 else 0.0
            n = R.random() * 18
            g = 120 + n - stripe * 30
            stain = 1.0 if (x - 9) ** 2 + (y - 6) ** 2 < 10 else 0.0
            tp[x, y] = (int(g - stain * 30), int(g - 6 - stain * 34), int(g - 14 - stain * 40), 255)
    # torn tufts at the edge
    for x in range(16):
        if R.random() < 0.4:
            tp[x, 0] = (200, 196, 186, 255)
    save(tick, "block/bed_ticking.png")


def lantern():
    """the vanilla lantern's layout, iron gone dark, the flame a cold blue-white with a black heart"""
    img = van("block/lantern.png")
    px = img.load()
    W, H = img.size
    for y in range(H):
        for x in range(W):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (r + g + b) / 3
            warm = r > b + 40 and r > 150
            if warm:
                # the flame
                k = lum / 255
                px[x, y] = (int(170 + 70 * k), int(190 + 60 * k), 255, a)
                if 6 <= x <= 7 and 4 <= y % 16 <= 5:
                    px[x, y] = (30, 20, 60, a)
            else:
                px[x, y] = (int(lum * 0.45), int(lum * 0.45), int(lum * 0.6), a)
    save(img, "block/seal_lantern.png")
    save(img.crop((0, 0, 16, 16)) if H > 16 else img, "item/seal_lantern_icon.png")


def dead_torch():
    img = van("block/torch.png")
    px = img.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            if y < 8 and r > 150:
                # the head, burnt to char
                v = 30 + (x * 7 + y * 3) % 20
                px[x, y] = (v, v - 4, v - 6, a)
            else:
                px[x, y] = (int(r * 0.6), int(g * 0.55), int(b * 0.5), a)
    save(img, "block/dead_torch.png")


def vault_door():
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = 14 + R.randint(0, 10)
            edge = x in (0, 15) or y in (0, 15)
            px[x, y] = (v + (20 if edge else 0), v + (20 if edge else 0), v + (34 if edge else 8), 255)
    d = ImageDraw.Draw(img)
    # the keyhole, and silver seal lines
    d.ellipse((6, 4, 9, 7), fill=(170, 170, 200, 255))
    d.rectangle((7, 7, 8, 10), fill=(170, 170, 200, 255))
    d.point((7, 5), fill=(0, 0, 0, 255)); d.point((8, 5), fill=(0, 0, 0, 255))
    d.rectangle((7, 8, 8, 9), fill=(0, 0, 0, 255))
    for k in range(2, 14, 3):
        d.point((2, k), fill=(120, 120, 160, 255)); d.point((13, k), fill=(120, 120, 160, 255))
    save(img, "block/vault_door.png")


def items():
    # a shard of night: a dark crystal with a star in it
    s = van("item/echo_shard.png")
    px = s.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (r + g + b) / 3
            px[x, y] = (int(lum * 0.35), int(lum * 0.35), int(lum * 0.55 + 10), a)
    px[8, 7] = (240, 240, 255, 255)
    save(s, "item/night_shard.png")
    # the tincture: a small bottle, pale dawn-gold inside
    p = van("item/potion.png")
    o = van("item/potion_overlay.png")
    oo = o.load()
    tint = Image.new("RGBA", (16, 16))
    tp = tint.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = oo[x, y]
            if a:
                k = r / 255
                tp[x, y] = (int(255 * k), int(214 * k), int(150 * k), a)
    p.alpha_composite(tint)
    save(p, "item/dawn_tincture.png")
    # the key: an old iron key, long bit, a seal for a bow
    k = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(k)
    d.ellipse((1, 1, 7, 7), outline=(150, 150, 180, 255), width=2)
    d.point((4, 4), fill=(220, 220, 255, 255))
    d.line((6, 6, 13, 13), fill=(120, 120, 150, 255), width=2)
    d.line((11, 13, 11, 15), fill=(120, 120, 150, 255))
    d.line((13, 11, 15, 11), fill=(120, 120, 150, 255))
    d.line((7, 6, 13, 12), fill=(180, 180, 210, 255))
    save(k, "item/vault_key.png")
    # journals: the book, re-bound in each owner's colour
    cols = {"journal_1": (120, 60, 50), "journal_2": (70, 80, 50), "journal_3": (40, 40, 46), "nameless_journal": (24, 24, 30)}
    for n, c in cols.items():
        b = van("item/written_book.png" if n != "nameless_journal" else "item/book.png")
        px = b.load()
        for y in range(16):
            for x in range(16):
                r, g, bb, a = px[x, y]
                if a == 0:
                    continue
                # the cover is the reddish-brown part; the pages are pale
                if r > g + 20 and r > bb + 20:
                    lum = (r + g + bb) / 3 / 140
                    px[x, y] = (int(c[0] * lum), int(c[1] * lum), int(c[2] * lum), a)
        if n == "nameless_journal":
            px[5, 6] = (120, 20, 20, 255)
        save(b, f"item/{n}.png")
    # tablets: a grey slab with lines cut in it
    for i in range(1, 4):
        t = Image.new("RGBA", (16, 16))
        d = ImageDraw.Draw(t)
        d.rounded_rectangle((2, 1, 13, 14), radius=2, fill=(78, 78, 88, 255), outline=(40, 40, 48, 255))
        rr = random.Random(i)
        for row in range(3, 13, 2):
            x = 4
            while x < 12:
                ln = rr.randint(1, 3)
                d.line((x, row, min(11, x + ln - 1), row), fill=(150, 156, 200, 255))
                x += ln + 1
        d.point((12, 2), fill=(30, 30, 34, 255))
        save(t, f"item/tablet_{i}.png")
    white = Image.new("RGBA", (4, 4), (255, 255, 255, 255))
    save(white, "misc/white.png")
    # the app badge, the same as on the Blood Sea title screen
    try:
        Image.open(os.path.join(BLOODSEA, "textures", "gui", "menu_app.png")).save(os.path.join(A, "textures", "gui", "menu_app.png"))
    except Exception as e:
        print("no app badge:", e)


# ------------------------------------------------------------------ models and states
def models():
    M = os.path.join(A, "models")
    B = os.path.join(A, "blockstates")
    w(f"{M}/block/night_stone.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "nightdebt:block/night_stone"}})
    w(f"{B}/night_stone.json", {"variants": {"": {"model": "nightdebt:block/night_stone"}}})
    w(f"{M}/block/vault_door.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "nightdebt:block/vault_door"}})
    w(f"{B}/vault_door.json", {"variants": {"": {"model": "nightdebt:block/vault_door"}}})
    w(f"{M}/block/seal_lantern.json", {"parent": "minecraft:block/template_lantern", "render_type": "cutout", "textures": {"lantern": "nightdebt:block/seal_lantern"}})
    w(f"{B}/seal_lantern.json", {"variants": {"": {"model": "nightdebt:block/seal_lantern"}}})
    w(f"{M}/block/dead_torch.json", {"parent": "minecraft:block/template_torch", "render_type": "cutout", "textures": {"torch": "nightdebt:block/dead_torch"}})
    w(f"{M}/block/dead_wall_torch.json", {"parent": "minecraft:block/template_torch_wall", "render_type": "cutout", "textures": {"torch": "nightdebt:block/dead_torch"}})
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}
    w(f"{B}/dead_torch.json", {"variants": {f"facing={f}": {"model": "nightdebt:block/dead_torch"} for f in rot}})
    w(f"{B}/dead_wall_torch.json", {"variants": {f"facing={f}": {"model": "nightdebt:block/dead_wall_torch", "y": r} for f, r in rot.items()}})
    # the stripped bed: four legs, two rails, slats, and a thin bare mattress pushed half off
    T = {"frame": "nightdebt:block/bed_frame", "tick": "nightdebt:block/bed_ticking", "particle": "nightdebt:block/bed_frame"}

    def box(f, t, tex, uvs=None):
        faces = {}
        for side in ("north", "south", "east", "west", "up", "down"):
            faces[side] = {"texture": "#" + tex}
        return {"from": f, "to": t, "faces": faces}
    els = [
        box([0, 0, 0], [2, 6, 2], "frame"), box([14, 0, 0], [16, 6, 2], "frame"), box([0, 0, 14], [2, 6, 16], "frame"), box([14, 0, 14], [16, 6, 16], "frame"),
        box([0, 9, 14], [16, 12, 16], "frame"),  # headboard
        box([0, 4, 0], [2, 6, 16], "frame"), box([14, 4, 0], [16, 6, 16], "frame"),
        box([2, 4, 2], [14, 5, 4], "frame"), box([2, 4, 7], [14, 5, 9], "frame"), box([2, 4, 12], [14, 5, 14], "frame"),
        box([0, 6, 14], [2, 12, 16], "frame"), box([14, 6, 14], [16, 12, 16], "frame"),
        {"from": [2.5, 5, 3], "to": [13.5, 6.5, 13], "rotation": {"angle": -22.5, "axis": "y", "origin": [8, 5, 8]}, "faces": {s: {"texture": "#tick"} for s in ("north", "south", "east", "west", "up", "down")}},
    ]
    w(f"{M}/block/extinguished_bed.json", {"parent": "minecraft:block/block", "textures": T, "elements": els})
    w(f"{B}/extinguished_bed.json", {"variants": {f"facing={f}": {"model": "nightdebt:block/extinguished_bed", "y": r} for f, r in
                                                  {"south": 0, "west": 90, "north": 180, "east": 270}.items()}})
    for b in ("night_stone", "extinguished_bed"):
        w(f"{M}/item/{b}.json", {"parent": f"nightdebt:block/{b}"})
    w(f"{M}/item/seal_lantern.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "nightdebt:item/seal_lantern_icon"}})
    for it in ("night_shard", "dawn_tincture", "vault_key", "nameless_journal", "journal_1", "journal_2", "journal_3", "tablet_1", "tablet_2", "tablet_3"):
        w(f"{M}/item/{it}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"nightdebt:item/{it}"}})


# ------------------------------------------------------------------ data
def data():
    N = os.path.join(D, "nightdebt")
    # loot: night stone breaks into shards; the rest drop themselves
    def drop_self(b):
        return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"nightdebt:{b}"}],
                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    shards = {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": "nightdebt:night_stone",
         "conditions": [{"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]},
        {"type": "minecraft:item", "name": "nightdebt:night_shard",
         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}]}]}]}]}
    shards_121 = json.loads(json.dumps(shards))
    shards_121["pools"][0]["entries"][0]["children"][0]["conditions"][0]["predicate"] = {
        "predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}
    for folder, sh in (("loot_tables", shards), ("loot_table", shards_121)):
        w(f"{N}/{folder}/blocks/night_stone.json", sh)
        for b in ("seal_lantern", "extinguished_bed"):
            w(f"{N}/{folder}/blocks/{b}.json", drop_self(b))
    # the Seal Lantern: a lantern and a shard of night
    w(f"{N}/recipes/seal_lantern.json", {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "minecraft:lantern"}, {"item": "nightdebt:night_shard"}],
                                         "result": {"item": "nightdebt:seal_lantern", "count": 1}})
    w(f"{N}/recipe/seal_lantern.json", {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "minecraft:lantern"}, {"item": "nightdebt:night_shard"}],
                                        "result": {"id": "nightdebt:seal_lantern", "count": 1}})
    # and a soul lantern does as well
    w(f"{N}/recipes/seal_lantern_soul.json", {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "minecraft:soul_lantern"}, {"item": "nightdebt:night_shard"}],
                                              "result": {"item": "nightdebt:seal_lantern", "count": 1}})
    w(f"{N}/recipe/seal_lantern_soul.json", {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "minecraft:soul_lantern"}, {"item": "nightdebt:night_shard"}],
                                             "result": {"id": "nightdebt:seal_lantern", "count": 1}})
    for folder in ("blocks", "block"):
        w(f"{D}/minecraft/tags/{folder}/mineable/pickaxe.json", {"replace": False, "values": ["nightdebt:night_stone", "nightdebt:seal_lantern"]})
        w(f"{D}/minecraft/tags/{folder}/mineable/axe.json", {"replace": False, "values": ["nightdebt:extinguished_bed"]})
    # the Night Vault: always midnight, nothing under the floor but the dark
    w(f"{N}/dimension_type/vault.json", {
        "ultrawarm": False, "natural": False, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": False, "has_raids": False,
        "has_skylight": True, "has_ceiling": False, "coordinate_scale": 1.0, "ambient_light": 0.12, "fixed_time": 18000,
        "logical_height": 256, "effects": "minecraft:overworld", "infiniburn": "#minecraft:infiniburn_overworld",
        "min_y": 0, "height": 256, "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    w(f"{N}/dimension/vault.json", {"type": "nightdebt:vault", "generator": {"type": "minecraft:flat", "settings": {
        "layers": [{"block": "minecraft:air", "height": 1}], "biome": "minecraft:the_void", "features": False, "lakes": False, "structure_overrides": []}}})


SOUNDS = {
    "creak": ["creak1", "creak2", "creak3"], "whisper": ["whisper1", "whisper2"], "sleepless_step": ["sl_step1", "sl_step2", "sl_step3"],
    "sleepless_sting": ["sl_sting1", "sl_sting2"], "crack_hum": ["crack_hum"], "crack_open": ["crack_open"], "seal": ["seal"],
    "heartbeat": ["heartbeat"], "scrawl": ["scrawl"], "pillar_rise": ["pillar_rise"], "toll": ["toll"], "talk_blip": ["talk1", "talk2", "talk3"],
    "passout": ["passout"], "echo_glitch": ["echo1", "echo2"], "count": ["count"],
}
MUSIC = ["day", "night", "dread", "vault", "menu"]


def sounds_json():
    out = {}
    subs = {"creak": "sub.nightdebt.creak", "whisper": "sub.nightdebt.whisper", "sleepless_step": "sub.nightdebt.sleepless"}
    for k, files in SOUNDS.items():
        e = {"sounds": [{"name": f"nightdebt:{f}"} for f in files]}
        if k in subs:
            e["subtitle"] = subs[k]
        out[k] = e
    for m in MUSIC:
        out[f"music_{m}"] = {"sounds": [{"name": f"nightdebt:music/{m}", "stream": True}]}
    w(os.path.join(A, "sounds.json"), out)


if __name__ == "__main__":
    night_stone(); bed(); lantern(); dead_torch(); vault_door(); items(); models(); data(); sounds_json()
    print("assets written")
