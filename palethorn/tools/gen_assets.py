#!/usr/bin/env python3
"""Item pictures (cut from the real model), language files and data."""
import os, json, gzip, struct, numpy as np, trimesh
from PIL import Image
from trimesh.ray.ray_pyembree import RayMeshIntersector
import sculpt as sc
H = os.path.dirname(os.path.abspath(__file__)); RES = H + "/../src/main/resources"; A = RES + "/assets/palethorn"; D = RES + "/data/palethorn"
nrm = sc.nrm


def load():
    b = gzip.open(A + "/models/mesh/palethorn.mesh.gz").read(); o = 4; nb, = struct.unpack_from(">i", b, o); o += 4; names = []
    for _ in range(nb):
        k = b[o]; names.append(b[o + 1:o + 1 + k].decode()); o += 1 + k + 16
    o += 4; nv, nq = struct.unpack_from(">ii", b, o); o += 8
    def take(t, n, c):
        nonlocal o
        a = np.frombuffer(b, t, n * c, o).reshape(n, c); o += a.nbytes; return a
    V, N, U = take(">f4", nv, 3), take(">f4", nv, 3), take(">f4", nv, 2); G = take(np.uint8, nv, 1); B = take(np.uint8, nv, 4); W = take(np.uint8, nv, 4); Q = take(">i4", nq, 4)
    F = np.vstack([Q[:, :3], Q[:, [2, 3, 0]]]).astype(int); F = F[(F[:, 0] != F[:, 2]) & (F[:, 0] != F[:, 1]) & (F[:, 1] != F[:, 2])]
    return V.astype(float), N.astype(float), U.astype(float), np.array(names)[B[:, 0]], F


def shoot(V, F, N, col, lo, hi, axis, wide, size=32, ss=8):
    """a picture of the thing lying along axis (tail lo -> tip hi), drawn from bottom left to top right"""
    m = trimesh.Trimesh(V, F, process=False); R = RayMeshIntersector(m); n = size * ss
    a = nrm(hi - lo); L = np.linalg.norm(hi - lo); v = nrm(np.cross(a, axis)); d = np.cross(v, a)
    y, x = np.mgrid[0:n, 0:n]; x = (x + .5) / n; y = 1 - (y + .5) / n
    s, t = (x + y) / 2, (y - x)                     # along and across the diagonal
    P = lo + a * ((s - .04) / .92 * L)[..., None] + v * (t * wide)[..., None]
    P = P.reshape(-1, 3); l, r, ti = R.intersects_location(P + d * 9, np.tile(-d, (len(P), 1)), multiple_hits=False)
    img = np.zeros((n * n, 4)); bb = np.clip(trimesh.triangles.points_to_barycentric(m.triangles[ti], l), 0, 1)
    nn = nrm((N[F[ti]] * bb[..., None]).sum(1)); lit = 0.55 + 0.75 * np.clip(nn @ nrm(d + v * .9 + a * .3), 0, 1); sp = np.clip(nn @ nrm(d + v * .55), 0, 1) ** 24
    c = col(l, ti, bb) * lit[:, None] + sp[:, None] * .4; img[r, :3] = np.clip(c, 0, 1); img[r, 3] = 1
    img = img.reshape(size, ss, size, ss, 4).transpose(0, 2, 1, 3, 4).reshape(size, size, -1, 4); al = img[..., 3].mean(-1)
    rgb = (img[..., :3] * img[..., 3:]).sum(2) / np.maximum(img[..., 3].sum(-1), 1)[..., None]
    solid = al > .33; o = np.zeros((size, size, 4)); o[solid, :3] = rgb[solid]; o[solid, 3] = 1
    p = np.pad(solid, 1); edge = solid & ~(p[2:, 1:-1] & p[:-2, 1:-1] & p[1:-1, 2:] & p[1:-1, :-2]); o[edge, :3] *= .72
    return Image.fromarray((o * 255).astype(np.uint8))


def rod(a, b, r, n=10, rings=24):
    d = nrm(b - a); u = nrm(np.cross(d, [0.3, 1, .2])); w = np.cross(d, u); V, N = [], []
    for i in range(rings):
        for k in range(n):
            q = u * np.cos(k / n * 6.2832) + w * np.sin(k / n * 6.2832); V.append(a + (b - a) * i / (rings - 1) + q * r); N.append(q)
    F = [f for i in range(rings - 1) for k in range(n) for p, s in [(i * n + k, i * n + (k + 1) % n)] for f in ([p, s, s + n], [p, s + n, p + n])]
    return np.array(V), np.array(N), np.array(F)


def icons():
    V, N, U, B, F = load(); tex = np.asarray(Image.open(A + "/textures/entity/palethorn.png").convert("RGB"), float) / 255; S = len(tex)
    def tc(F):
        def c(P, ti, bb):
            p = np.clip(((U[F[ti]] * bb[..., None]).sum(1) * S).astype(int), 0, S - 1); return tex[p[:, 1], p[:, 0]] * 1.35
        return c
    os.makedirs(A + "/textures/item", exist_ok=True)
    w0, tip, el = sc.J["blade"], sc.J["tip"], sc.J["fore"]
    keep = np.isin(B, ["blade_l"]) ; Fb = F[keep[F].all(1)]
    ax = np.array([1., 0, 0]); lo = w0 - (tip - w0) * .06
    shoot(V, Fb, N, tc(Fb), lo, tip, ax, .52, 32).save(A + "/textures/item/black_blade.png")
    # the weapon: that blade on a shaft of bone, bound with hide
    a = nrm(tip - w0); s0, s1 = w0 - a * 1.75, w0 + a * .12; rv, rn, rf = rod(s0, s1, .040)
    V2, N2 = np.vstack([V, rv]), np.vstack([N, rn]); F2 = np.vstack([Fb, rf + len(V)]); U = np.vstack([U, np.zeros((len(rv), 2))]); base = tc(F2); nb = len(Fb)
    def cw(P, ti, bb):
        c = base(P, ti, bb); r = ti >= nb; k = (P - s0) @ a / 1.87
        bone = np.array([.80, .72, .62]) * (.8 + .4 * sc.fbm(P, .05, 3, 2))[:, None]; wrap = np.array([.36, .10, .12]) * (.7 + .6 * (np.sin(k * 150) > 0))[:, None]
        q = np.where((((k > .22) & (k < .42)) | (k > .86))[:, None], wrap, bone); c[r] = q[r]; return c
    shoot(V2, F2, N2, cw, s0, tip, ax, .95, 48).save(A + "/textures/item/impaler.png")
    a0, a1 = np.zeros(3), np.array([0, 1., 0]); rv, rn, rf = rod(a0, a1, 1, 10, 24); t = rv[:, 1]; rv = np.stack([rv[:, 0] * .06 * (1 - t) ** .8, t, rv[:, 2] * .06 * (1 - t) ** .8], -1)
    def cn(P, ti, bb): k = sc.sstep(.12, .6, P[:, 1]); return sc.mix(np.tile([.50, .08, .12], (len(P), 1)), np.tile([.93, .86, .74], (len(P), 1)), k)
    shoot(rv, rf, rn, cn, a0, a1, np.array([0, 0, 1.]), 1.0, 32).save(A + "/textures/item/ivory_needle.png")
    n = 32; y, x = np.mgrid[0:n, 0:n] / (n - 1.) ; P = np.stack([x, y, x * 0], -1).reshape(-1, 3)
    ang = np.arctan2(y - .5, x - .5); r = np.hypot(x - .5, (y - .5) * 1.05); lim = .36 + .055 * np.sin(ang * 4 + .6) + .035 * np.sin(ang * 7 + 2); m = r < lim
    w = 1 - np.abs(2 * sc.vnoise(P * [1, .35, 1], .09, 5) - 1); f = sc.fbm(P, .4, 8, 3); c = sc.mix(np.tile([.55, .44, .46], (n * n, 1)), np.tile([.92, .87, .80], (n * n, 1)), np.clip(.2 + .5 * w + (f - .4), 0, 1)).reshape(n, n, 3)
    c = c * (1.1 - .5 * (y * .6 + x * .3))[..., None]; c = np.where((r > lim - .07)[..., None], c * [.62, .38, .42], c)
    Image.fromarray((np.dstack([np.clip(c, 0, 1), m]) * 255).astype(np.uint8)).save(A + "/textures/item/pale_hide.png")
    n = 18; y, x = np.mgrid[0:n, 0:n]; d = np.abs((x - 8.5) - np.sin(y * .5) * 1.5); im = np.zeros((n, n, 4))
    drop = np.hypot(x - 8.5, (y - 11) * 1.0) < 4.6; tail = (y < 11) & (y > 2) & (np.abs(x - 8.5) < (y - 2) * .46); m = drop | tail
    im[m] = [.62, .06, .10, 1]; im[m & (x < 8) & (y > 8) & (x > 5)] = [.85, .22, .25, 1]; p = np.pad(m, 1); im[m & ~(p[2:, 1:-1] & p[:-2, 1:-1] & p[1:-1, 2:] & p[1:-1, :-2])] = [.32, .02, .05, 1]
    os.makedirs(A + "/textures/mob_effect", exist_ok=True); Image.fromarray((im * 255).astype(np.uint8)).save(A + "/textures/mob_effect/bleeding.png")


def js(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)


EN = {"entity.palethorn.palethorn": "Palethorn", "entity.palethorn.needle": "Ivory Needle", "item.palethorn.palethorn_spawn_egg": "Palethorn Spawn Egg", "item.palethorn.black_blade": "Black Blade", "item.palethorn.pale_hide": "Pale Hide",
      "item.palethorn.ivory_needle": "Ivory Needle", "item.palethorn.impaler": "Impaler", "item.palethorn.impaler.tip": "Wounds bleed. Use to lunge.", "itemGroup.palethorn": "Palethorn", "effect.palethorn.bleeding": "Bleeding",
      "message.palethorn.impaled": "You are on its blade. Hurt it to break free.", "command.palethorn.none": "No Palethorn nearby, or no such performance",
      "death.attack.palethorn.bleeding": "%1$s bled out", "death.attack.palethorn.bleeding.player": "%1$s bled out while fighting %2$s", "death.attack.palethorn.impaled": "%1$s was impaled by %2$s", "death.attack.palethorn.impaled.player": "%1$s was impaled by %2$s", "death.attack.palethorn.impaled.item": "%1$s was impaled by %2$s",
      "advancements.palethorn.root.title": "It Has No Eyes", "advancements.palethorn.root.description": "Bring down a Palethorn", "advancements.palethorn.impaler.title": "Its Own Medicine", "advancements.palethorn.impaler.description": "Forge the Impaler from its blade",
      "advancements.palethorn.needle.title": "Pins and Needles", "advancements.palethorn.needle.description": "Collect an Ivory Needle from its back"}
TR = {"entity.palethorn.palethorn": "Solgundiken", "entity.palethorn.needle": "Fildişi İğne", "item.palethorn.palethorn_spawn_egg": "Solgundiken Çağırma Yumurtası", "item.palethorn.black_blade": "Kara Bıçak", "item.palethorn.pale_hide": "Solgun Deri",
      "item.palethorn.ivory_needle": "Fildişi İğne", "item.palethorn.impaler": "Kazıklayan", "item.palethorn.impaler.tip": "Yaralar kanar. Kullanınca ileri atılırsın.", "itemGroup.palethorn": "Solgundiken", "effect.palethorn.bleeding": "Kanama",
      "message.palethorn.impaled": "Bıçağına geçirildin. Kurtulmak için ona hasar ver.", "command.palethorn.none": "Yakında Solgundiken yok ya da böyle bir hareket yok",
      "death.attack.palethorn.bleeding": "%1$s kan kaybından öldü", "death.attack.palethorn.bleeding.player": "%1$s, %2$s ile dövüşürken kan kaybından öldü", "death.attack.palethorn.impaled": "%1$s, %2$s tarafından kazığa geçirildi", "death.attack.palethorn.impaled.player": "%1$s, %2$s tarafından kazığa geçirildi", "death.attack.palethorn.impaled.item": "%1$s, %2$s tarafından kazığa geçirildi",
      "advancements.palethorn.root.title": "Gözleri Yok", "advancements.palethorn.root.description": "Bir Solgundiken'i öldür", "advancements.palethorn.impaler.title": "Kendi Silahıyla", "advancements.palethorn.impaler.description": "Bıçağından Kazıklayan'ı yap",
      "advancements.palethorn.needle.title": "Diken Üstünde", "advancements.palethorn.needle.description": "Sırtından bir Fildişi İğne al"}
SUB = dict(ambient=("Palethorn rattles", "Solgundiken hırlıyor"), call=("Something calls in the distance", "Uzakta bir şey sesleniyor"), roar=("Palethorn roars", "Solgundiken kükrüyor"), swing=("Blade cuts the air", "Bıçak havayı yarıyor"), impale=("Blade pierces flesh", "Bıçak ete saplanıyor"), step=("Blades tap the ground", "Bıçaklar yere vuruyor"),
           hurt=("Palethorn shrieks", "Solgundiken çığlık atıyor"), death=("Palethorn dies", "Solgundiken ölüyor"), emerge=("Ground breaks open", "Toprak yarılıyor"), listen=("Palethorn clicks", "Solgundiken tıkırdıyor"), slam=("Blades hammer the ground", "Bıçaklar yere iniyor"))


def data():
    for i, L in enumerate((EN, TR)):
        js(f"{A}/lang/{('en_us', 'tr_tr')[i]}.json", {**L, **{f"subtitles.palethorn.{k}": v[i] for k, v in SUB.items()}})
    for n in ("black_blade", "pale_hide", "ivory_needle"): js(f"{A}/models/item/{n}.json", {"parent": "item/generated", "textures": {"layer0": f"palethorn:item/{n}"}})
    js(f"{A}/models/item/impaler.json", {"parent": "item/handheld", "textures": {"layer0": "palethorn:item/impaler"}, "display": {
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 7, 0.5], "scale": [1.7, 1.7, 0.85]}, "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 7, 0.5], "scale": [1.7, 1.7, 0.85]},
        "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 5.4, 0.2], "scale": [0.9, 0.9, 0.68]}, "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 5.4, 0.2], "scale": [0.9, 0.9, 0.68]}}})
    js(f"{A}/models/item/palethorn_spawn_egg.json", {"parent": "item/template_spawn_egg"})
    def pool(item, lo, hi, loot): return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"palethorn:{item}", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}, {"function": "minecraft:looting_enchant", "count": {"min": 0, "max": loot}}]}]}
    js(f"{D}/loot_tables/entities/palethorn.json", {"type": "minecraft:entity", "pools": [pool("black_blade", 1, 2, .5), pool("ivory_needle", 4, 9, 3), pool("pale_hide", 1, 3, 1)]})
    I = lambda n: {"item": n}
    js(f"{D}/recipes/impaler.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": [" HB", " NH", "N  "], "key": {"B": I("palethorn:black_blade"), "H": I("palethorn:pale_hide"), "N": I("minecraft:bone")}, "result": {"item": "palethorn:impaler"}})
    js(f"{D}/recipes/leather_from_pale_hide.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [I("palethorn:pale_hide")], "result": {"item": "minecraft:leather", "count": 3}})
    js(f"{D}/damage_type/bleeding.json", {"message_id": "palethorn.bleeding", "exhaustion": 0.0, "scaling": "never", "effects": "hurt"}); js(f"{D}/damage_type/impaled.json", {"message_id": "palethorn.impaled", "exhaustion": 0.1, "scaling": "never", "effects": "hurt"})
    T = f"{RES}/data/minecraft/tags/damage_type"
    for t in ("bypasses_armor", "no_impact", "bypasses_shield"): js(f"{T}/{t}.json", {"replace": False, "values": ["palethorn:bleeding"]})
    js(f"{D}/forge/biome_modifier/spawn.json", {"type": "forge:add_spawns", "biomes": "#minecraft:is_overworld", "spawners": {"type": "palethorn:palethorn", "weight": 12, "minCount": 1, "maxCount": 1}})
    def adv(n, icon, crit, parent=None, frame="task"):
        o = {"display": {"icon": I(icon), "title": {"translate": f"advancements.palethorn.{n}.title"}, "description": {"translate": f"advancements.palethorn.{n}.description"}, "frame": frame}, "criteria": {"done": crit}}
        if parent: o["parent"] = parent
        js(f"{D}/advancements/{n}.json", o)
    has = lambda i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [i]}]}}
    adv("root", "palethorn:black_blade", {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": {"type": "palethorn:palethorn"}}}, "minecraft:adventure/root", "challenge")
    adv("needle", "palethorn:ivory_needle", has("palethorn:ivory_needle"), "palethorn:root"); adv("impaler", "palethorn:impaler", has("palethorn:impaler"), "palethorn:root", "goal")


if __name__ == "__main__": icons(); data()
