#!/usr/bin/env python3
"""A ready world: Blood Sea.mcworld, with both packs inside it and already switched on. Tap it, and Minecraft adds a
world called "Blood Sea" to your list; open it and the story starts. Nothing to activate by hand."""
import io, json, os, shutil, struct, time, zipfile
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
OUT = os.path.join(ROOT, "out")
B, I, S, L, LIST, C, LONG, F = 1, 3, 8, 9, 9, 10, 4, 5


def pay(t, v, o):
    if t == B: o += struct.pack("<b", int(v))
    elif t == I: o += struct.pack("<i", int(v))
    elif t == LONG: o += struct.pack("<q", int(v))
    elif t == F: o += struct.pack("<f", float(v))
    elif t == S:
        b = v.encode(); o += struct.pack("<H", len(b)) + b
    elif t == LIST:
        et, items = v; o += struct.pack("<bi", et, len(items))
        for it in items: pay(et, it, o)
    elif t == C:
        for k, (tt, vv) in v.items():
            o += struct.pack("<b", tt); pay(S, k, o); pay(tt, vv, o)
        o += b"\x00"


def level_dat(name):
    now = int(time.time())
    ver = (LIST, (I, [1, 21, 40, 0, 0]))
    root = {
        "LevelName": (S, name), "GameType": (I, 0), "Difficulty": (I, 2), "Generator": (I, 1), "RandomSeed": (LONG, 4242),
        "SpawnX": (I, 0), "SpawnY": (I, 32767), "SpawnZ": (I, 0), "StorageVersion": (I, 10), "NetworkVersion": (I, 748),
        "lastOpenedWithVersion": ver, "MinimumCompatibleClientVersion": ver, "LastPlayed": (LONG, now), "Time": (LONG, 0),
        "currentTick": (LONG, 0), "commandsEnabled": (B, 0), "hasBeenLoadedInCreative": (B, 0), "showcoordinates": (B, 1),
        "doDaylightCycle": (B, 1), "doWeatherCycle": (B, 0), "rainLevel": (F, 0.0), "rainTime": (I, 1000000),
        "lightningLevel": (F, 0.0), "lightningTime": (I, 1000000), "doMobSpawning": (B, 0), "doInsomnia": (B, 0), "keepinventory": (B, 1),
        "texturePacksRequired": (B, 1), "immutableWorld": (B, 0), "Platform": (I, 2), "SpawnV1Villagers": (B, 0),
        "experiments": (C, {"experiments_ever_used": (B, 0), "saved_with_toggled_experiments": (B, 0)}),
    }
    body = bytearray()
    body += struct.pack("<b", C); pay(S, "", body); pay(C, root, body)
    return struct.pack("<ii", 10, len(body)) + bytes(body)


def main():
    bp = json.load(open(os.path.join(OUT, "BP", "manifest.json")))["header"]
    rp = json.load(open(os.path.join(OUT, "RP", "manifest.json")))["header"]
    dst = os.path.join(ROOT, "BloodSea_World.mcworld")
    with zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("level.dat", level_dat("Blood Sea"))
        z.writestr("levelname.txt", "Blood Sea")
        z.writestr("world_behavior_packs.json", json.dumps([{"pack_id": bp["uuid"], "version": bp["version"]}]))
        z.writestr("world_resource_packs.json", json.dumps([{"pack_id": rp["uuid"], "version": rp["version"]}]))
        icon = Image.open(os.path.join(OUT, "RP", "textures", "ui", "panorama_0.png")).convert("RGB").resize((256, 144))
        buf = io.BytesIO(); icon.save(buf, "JPEG", quality=85)
        z.writestr("world_icon.jpeg", buf.getvalue())
        for folder, sub in (("BP", "behavior_packs/BloodSea_BP"), ("RP", "resource_packs/BloodSea_RP")):
            base = os.path.join(OUT, folder)
            for r, _, fs in os.walk(base):
                for f in fs:
                    p = os.path.join(r, f)
                    z.write(p, os.path.join(sub, os.path.relpath(p, base)))
    print("built", dst, os.path.getsize(dst) // 1024, "KB")


if __name__ == "__main__":
    main()
