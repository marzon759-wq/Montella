#!/usr/bin/env python3
"""Turns the Java world's islands, wreck, lighthouses and stomach (exported by the Java mod's `export` test) into
Bedrock .mcstructure files, 64x64 tiles each, and writes the list of tiles and every place the story needs for the
script (src/places.gen.ts).

usage: build_structures.py <export dir>"""
import json, os, struct, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
OUT = os.path.join(ROOT, "out", "BP", "structures", "bloodsea2")
TS = os.path.join(ROOT, "src", "places.gen.ts")
SEA_JAVA = 62
SEA_Y = 240                     # the blood in Bedrock: one layer of blocks at this height
Y_OFF = SEA_Y - SEA_JAVA        # Java y -> Bedrock y, for the islands
Y_OFF_STOMACH = 214             # the stomach hangs lower, under the sea, far to the east
TILE = 64

# ------------------------------------------------------------------ little-endian NBT
TAG_BYTE, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 1, 3, 8, 9, 10


class Byte(int): pass


def _payload(tag, v, out):
    if tag == TAG_BYTE:
        out += struct.pack("<b", int(v))
    elif tag == TAG_INT:
        out += struct.pack("<i", int(v))
    elif tag == TAG_STRING:
        b = v.encode("utf-8")
        out += struct.pack("<H", len(b)) + b
    elif tag == TAG_LIST:
        et, items = v
        out += struct.pack("<b", et) + struct.pack("<i", len(items))
        for it in items:
            _payload(et, it, out)
    elif tag == TAG_COMPOUND:
        for k, (t, val) in v.items():
            out += struct.pack("<b", t)
            _payload(TAG_STRING, k, out)
            _payload(t, val, out)
        out += b"\x00"


def nbt(root):
    out = bytearray()
    out += struct.pack("<b", TAG_COMPOUND)
    _payload(TAG_STRING, "", out)
    _payload(TAG_COMPOUND, root, out)
    return bytes(out)


def state_value(v):
    if isinstance(v, bool):
        return (TAG_BYTE, 1 if v else 0)
    if isinstance(v, int):
        return (TAG_INT, v)
    return (TAG_STRING, v)


# ------------------------------------------------------------------ Java block states -> Bedrock
def parse(s):
    """Block{ns:name}[a=b,c=d] -> (name, {a: b})"""
    name = s[s.index("{") + 1:s.index("}")]
    props = {}
    if "[" in s:
        for kv in s[s.index("[") + 1:s.rindex("]")].split(","):
            if "=" in kv:
                k, v = kv.split("=", 1)
                props[k] = v
    return name, props


FACE = {"down": 0, "up": 1, "north": 2, "south": 3, "west": 4, "east": 5}
STAIR = {"east": 0, "west": 1, "south": 2, "north": 3}
LIGHT_PROPS = {"skull_heap": "skull", "skeleton": "ribs", "skeleton_sunk": "ribs_sunk", "bone_pile": "ribs", "ribcage": "ribs"}
PROPS = ["skull", "skull_side", "skull_sunk", "ribs", "ribs_sunk", "hand", "spine", "heart"]
CUSTOM = {"blood", "clot", "flesh", "edge_stone", "bone_mud", "lighthouse_wall", "lighthouse_lamp", "oil_can", "radio", "water_tank",
          "hair", "hair_mat", "heart_flesh", "lamp"}
RENAME = {"dead_bush": "deadbush", "weeping_vines_plant": "weeping_vines", "potted_poppy": "flower_pot"}


def bedrock(java, stomach=False):
    """-> (name, states) or None to leave the spot alone"""
    name, p = parse(java)
    ns, n = name.split(":")
    if ns == "bloodsea2":
        if n == "mud_layer" or (stomach and n == "edge_stone"):
            return None
        if n in LIGHT_PROPS:
            n = LIGHT_PROPS[n]
        if n in PROPS:
            return (f"bloodsea2:{n}", {"minecraft:cardinal_direction": p.get("facing", "north")})
        if n == "lamp":
            return ("bloodsea2:lamp", {"bloodsea2:lit": p.get("lit") == "true"})
        if n in CUSTOM:
            return (f"bloodsea2:{n}", {})
        return None
    if n in ("bedrock",) or (stomach and n == "edge_stone"):
        return None
    if n in ("red_bed", "white_bed"):
        # beds need their own data; a wool mattress in their place
        return ("minecraft:red_wool" if n == "red_bed" else "minecraft:white_wool", {})
    n = RENAME.get(n, n)
    st = {}
    if "axis" in p:
        st["pillar_axis"] = p["axis"]
    if n.endswith("_stairs"):
        st = {"weirdo_direction": STAIR[p["facing"]], "upside_down_bit": p.get("half") == "top"}
    elif n.endswith("_slab"):
        if p.get("type") == "double":
            return (f"minecraft:{n.replace('_slab', '_double_slab')}", {"minecraft:vertical_half": "bottom"})
        st = {"minecraft:vertical_half": "top" if p.get("type") == "top" else "bottom"}
    elif n in ("ladder", "end_rod", "lightning_rod", "barrel"):
        st = {"facing_direction": FACE[p.get("facing", "up")]}
        if n == "barrel":
            st["open_bit"] = False
    elif n == "campfire":
        st = {"extinguished": p.get("lit") == "false", "minecraft:cardinal_direction": p.get("facing", "north")}
    elif n == "lantern":
        st = {"hanging": p.get("hanging") == "true"}
    elif n == "bone_block":
        st = {"pillar_axis": p.get("axis", "y"), "deprecated": 0}
    elif n == "smooth_quartz":
        st = {"pillar_axis": "y"}
    elif n == "flower_pot":
        st = {"update_bit": False}
    elif n == "weeping_vines":
        st = {"weeping_vines_age": 25}
    return (f"minecraft:{n}", st)


# ------------------------------------------------------------------ tiles
def build(export, name, y_off, stomach=False):
    meta = json.load(open(os.path.join(export, f"{name}.json")))
    ox, oy, oz = meta["origin"]
    sx, sy, sz = meta["size"]
    pal = [bedrock(s, stomach) for s in meta["palette"]]
    tiles = {}
    for line in open(os.path.join(export, f"{name}.blocks")):
        x, y, z, i = map(int, line.split(","))
        b = pal[i]
        if b is None:
            continue
        tiles.setdefault((x // TILE, z // TILE), []).append((x % TILE, y, z % TILE, b))
    out = []
    os.makedirs(OUT, exist_ok=True)
    for (tx, tz), blocks in sorted(tiles.items()):
        w = min(TILE, sx - tx * TILE)
        d = min(TILE, sz - tz * TILE)
        ys = [b[1] for b in blocks]
        y0, y1 = min(ys), max(ys)
        h = y1 - y0 + 1
        palette, index = [], {}
        layer = [-1] * (w * h * d)
        for (x, y, z, b) in blocks:
            key = (b[0], tuple(sorted(b[1].items())))
            k = index.get(key)
            if k is None:
                k = index[key] = len(palette)
                palette.append({"name": (TAG_STRING, b[0]), "states": (TAG_COMPOUND, {kk: state_value(vv) for kk, vv in b[1].items()}),
                                "version": (TAG_INT, 18100737)})
            layer[(x * h + (y - y0)) * d + z] = k
        root = {
            "format_version": (TAG_INT, 1),
            "size": (TAG_LIST, (TAG_INT, [w, h, d])),
            "structure": (TAG_COMPOUND, {
                "block_indices": (TAG_LIST, (TAG_LIST, [(TAG_INT, layer), (TAG_INT, [-1] * len(layer))])),
                "entities": (TAG_LIST, (TAG_COMPOUND, [])),
                "palette": (TAG_COMPOUND, {"default": (TAG_COMPOUND, {
                    "block_palette": (TAG_LIST, (TAG_COMPOUND, palette)),
                    "block_position_data": (TAG_COMPOUND, {})})}),
            }),
            "structure_world_origin": (TAG_LIST, (TAG_INT, [0, 0, 0])),
        }
        fn = f"{name}_{tx}_{tz}"
        with open(os.path.join(OUT, fn + ".mcstructure"), "wb") as f:
            f.write(nbt(root))
        # where it goes (relative to the sea's origin in the Bedrock world)
        out.append({"id": f"bloodsea2:{fn}", "x": ox + tx * TILE, "y": oy + y0 + y_off, "z": oz + tz * TILE, "w": w, "d": d, "h": h})
    print(f"{name}: {len(out)} tiles")
    return out


def main():
    export = sys.argv[1]
    tiles = []
    for n in ("wreck", "bone", "reef", "eye", "deep"):
        tiles += build(export, n, Y_OFF)
    stomach = build(export, "stomach", Y_OFF_STOMACH, stomach=True)
    P = json.load(open(os.path.join(export, "places.json")))

    def isl(v): return {"x": v[0], "y": v[1] + Y_OFF, "z": v[2]}

    def sto(v): return {"x": v[0], "y": v[1] + Y_OFF_STOMACH, "z": v[2]}
    places = {
        "oil": [{"isle": o["isle"], **isl(o["pos"])} for o in P["oil"]],
        "lamps": {k: isl(v) for k, v in P["lamps"].items()},
        "isles": {k: {"x": v[0], "z": v[1], "r": v[2], "g": v[3] + Y_OFF} for k, v in P["isles"].items()},
        "radio": isl(P["radio"]), "tank": isl(P["tank"]), "deep": isl(P["deep"]),
        "landing": sto(P["stomach_landing"]), "room": sto(P["room"]), "heart": sto(P["heart"]),
        "heartFront": sto(P["heart_front"]), "pool": sto(P["pool"]),
        "giants": [{"v": g["v"], "x": g["x"], "y": g["y"] + Y_OFF, "z": g["z"], "yaw": g["yaw"]} for g in P["giants"]],
    }
    ts = ["// Generated by tools/build_structures.py from the Java world: where everything is, relative to the sea's origin.",
          f"export const SEA_Y = {SEA_Y};",
          f"export const PLACES = {json.dumps(places)} as const;",
          f"export const TILES: {{ id: string; x: number; y: number; z: number; w: number; d: number; h: number }}[] = {json.dumps(tiles)};",
          f"export const STOMACH_TILES: {{ id: string; x: number; y: number; z: number; w: number; d: number; h: number }}[] = {json.dumps(stomach)};", ""]
    open(TS, "w").write("\n".join(ts))
    json.dump({"places": places, "tiles": tiles, "stomach": stomach, "SEA_Y": SEA_Y}, open(os.path.join(ROOT, "tools", "sim", "places.json"), "w"))
    print("places and", len(tiles) + len(stomach), "tiles written")


if __name__ == "__main__":
    main()
