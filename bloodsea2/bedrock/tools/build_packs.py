#!/usr/bin/env python3
"""Builds the Bedrock (PE) add-on of Blood Sea II from the Java mod's assets.

out/BP  behaviour pack: entities, blocks, items, structures (from build_structures.py), the compiled story script
out/RP  resource pack:  models, animations (driven by an int property), textures, sounds, language, the sky and fog,
                        the title screen (logo, panorama of Wreck Isle and its lighthouse, splashes)
Everything here is generated; nothing in out/ is edited by hand.
"""
import json, math, os, shutil
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
JAVA = os.path.abspath(os.path.join(ROOT, "..", "common", "src", "main"))
JA = os.path.join(JAVA, "resources", "assets", "bloodsea2")
OUT = os.path.join(ROOT, "out")
BP = os.path.join(OUT, "BP")
RP = os.path.join(OUT, "RP")
NS = "bloodsea2"

VERSION = [1, 0, 0]
MIN_ENGINE = [1, 21, 40]
BP_UUID, BP_DATA, BP_SCRIPT = "6b1f6d0e-3a52-4f36-9a0e-2c7b1d9e4a11", "0f3c9a72-8d41-4b6e-a5c2-71e9d3b2f6a0", "9d2e4f1a-6c38-4b70-8e15-3a9f2c7d1b46"
RP_UUID, RP_RES = "c4a81e3f-7b26-4d59-9f0a-5e3b8d2c6f17", "2e9b7c41-5f8d-4a36-b1e0-8c4d6a2f9e53"

# entities: name -> (model, collision w/h)
ANIMATED = {
    "raft": ("raft", (4.6, 0.7)),
    "elias": ("elias", (0.6, 1.8)),
    "pip": ("pip", (0.5, 0.5)),
    "wake": ("wake", (2.0, 1.0)),
    "gatherer": ("gatherer", (1.4, 4.0)),
    "caller": ("caller", (0.9, 3.2)),
    "changer": ("changer", (0.9, 1.0)),
    "leviathan": ("leviathan", (6.0, 8.0)),
    "drowned": ("drowned", (0.7, 2.3)),
    "tide_mother": ("tide_mother", (3.0, 6.0)),
}
GIANTS = ["giant_skull", "giant_ribcage", "giant_ribcage_broken"]
PROPS = ["skull", "skull_side", "skull_sunk", "ribs", "ribs_sunk", "hand", "spine", "heart"]


def wjson(path, obj, compact=False):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        if compact:
            json.dump(obj, f, separators=(",", ":"), ensure_ascii=False)
        else:
            json.dump(obj, f, indent=2, ensure_ascii=False)


def anim_names(model):
    d = json.load(open(os.path.join(JA, "animations", f"{model}.animation.json")))
    return [k.split(".")[-1] for k in d["animations"]]


def geo_id(model):
    return f"geometry.{NS}.{model}"


def anim_id(model, a):
    return f"animation.{NS}.{model}.{a}"


# ------------------------------------------------------------------ manifests
def manifests():
    wjson(os.path.join(BP, "manifest.json"), {
        "format_version": 2,
        "header": {"name": "Blood Sea II: The Red Shore §c(Behaviour)", "description": "A story horror add-on for 1 to 4 players. by krolasyon",
                   "uuid": BP_UUID, "version": VERSION, "min_engine_version": MIN_ENGINE},
        "modules": [{"type": "data", "uuid": BP_DATA, "version": VERSION},
                    {"type": "script", "language": "javascript", "uuid": BP_SCRIPT, "entry": "scripts/main.js", "version": VERSION}],
        "dependencies": [{"module_name": "@minecraft/server", "version": "1.16.0"},
                         {"module_name": "@minecraft/server-ui", "version": "1.3.0"},
                         {"uuid": RP_UUID, "version": VERSION}],
        "metadata": {"authors": ["krolasyon"]},
    })
    wjson(os.path.join(RP, "manifest.json"), {
        "format_version": 2,
        "header": {"name": "Blood Sea II: The Red Shore §c(Resources)", "description": "Models, sounds, the red sky and the title screen of Blood Sea II.",
                   "uuid": RP_UUID, "version": VERSION, "min_engine_version": MIN_ENGINE},
        "modules": [{"type": "resources", "uuid": RP_RES, "version": VERSION}],
        "dependencies": [{"uuid": BP_UUID, "version": VERSION}],
        "metadata": {"authors": ["krolasyon"]},
    })
    icon = Image.open(os.path.join(JAVA, "resources", "bloodsea2_logo.png")).convert("RGB").resize((256, 256))
    for p in (BP, RP):
        icon.save(os.path.join(p, "pack_icon.png"))


# ------------------------------------------------------------------ models, animations, client entities
def anim_controller(anims, blend=0.15):
    states = {}
    for i, a in enumerate(anims):
        tr = [{f"s{j}": f"q.property('{NS}:anim') == {j}"} for j in range(len(anims)) if j != i]
        states[f"s{i}"] = {"animations": [a], "transitions": tr, "blend_transition": blend}
    return {"initial_state": "s0", "states": states}


def models():
    controllers = {}
    tdir = os.path.join(RP, "textures", "entity", NS)
    os.makedirs(tdir, exist_ok=True)
    used = set(m for m, _ in ANIMATED.values()) | set(GIANTS)
    for m in used:
        g = json.load(open(os.path.join(JA, "geo", f"{m}.geo.json")))
        g["minecraft:geometry"][0]["description"]["identifier"] = geo_id(m)
        wjson(os.path.join(RP, "models", "entity", f"{m}.geo.json"), g, compact=True)
    for m in set(m for m, _ in ANIMATED.values()):
        d = json.load(open(os.path.join(JA, "animations", f"{m}.animation.json")))
        d["animations"] = {anim_id(m, k.split(".")[-1]): v for k, v in d["animations"].items()}
        wjson(os.path.join(RP, "animations", f"{m}.animation.json"), d, compact=True)
    for t in os.listdir(os.path.join(JA, "textures", "entity")):
        shutil.copy(os.path.join(JA, "textures", "entity", t), os.path.join(tdir, t))

    for name, (model, _) in ANIMATED.items():
        anims = anim_names(model)
        ctl = f"controller.animation.{NS}.{name}"
        controllers[ctl] = anim_controller(anims)
        desc = {
            "identifier": f"{NS}:{name}",
            "materials": {"default": "entity_alphatest"},
            "textures": {"default": f"textures/entity/{NS}/{model}"},
            "geometry": {"default": geo_id(model)},
            "animations": {**{a: anim_id(model, a) for a in anims}, "ctrl": ctl},
            "scripts": {"animate": ["ctrl"]},
            "render_controllers": ["controller.render.default"],
        }
        wjson(os.path.join(RP, "entity", f"{name}.entity.json"), {"format_version": "1.10.0", "minecraft:client_entity": {"description": desc}})
    wjson(os.path.join(RP, "animation_controllers", f"{NS}.animation_controllers.json"), {"format_version": "1.10.0", "animation_controllers": controllers})

    # the giant dead: one entity, the shape chosen by a property
    wjson(os.path.join(RP, "entity", "giant.entity.json"), {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": f"{NS}:giant", "materials": {"default": "entity_alphatest"},
        "textures": {"default": f"textures/entity/{NS}/giant"},
        "geometry": {g: geo_id(g) for g in GIANTS}, "render_controllers": [f"controller.render.{NS}.giant"]}}})
    wjson(os.path.join(RP, "render_controllers", f"{NS}.render_controllers.json"), {"format_version": "1.8.0", "render_controllers": {
        f"controller.render.{NS}.giant": {
            "arrays": {"geometries": {"Array.geo": [f"Geometry.{g}" for g in GIANTS]}},
            "geometry": f"Array.geo[q.property('{NS}:kind')]",
            "materials": [{"*": "Material.default"}], "textures": ["Texture.default"]},
    }})
    beam_model()
    watcher_model()


def beam_model():
    """a lighthouse beam: a long cone of light along +z, glowing; it sweeps round until all four are lit, then holds"""
    W = 16
    im = np.zeros((16, W, 4), np.uint8)
    for x in range(W):
        a = int(150 * (1 - x / W) ** 1.5) + 20
        im[:, x] = [255, 225, 150, a]
    os.makedirs(os.path.join(RP, "textures", "entity", NS), exist_ok=True)
    Image.fromarray(im, "RGBA").save(os.path.join(RP, "textures", "entity", NS, "beam.png"))
    cubes = []
    L = 0
    for k in range(12):
        seg = 160 + k * 40
        r = 4 + k * 14
        cubes.append({"origin": [-r / 2, -r / 2, L], "size": [r, r, seg], "uv": {f: {"uv": [k * 16 // 12, 0], "uv_size": [1, 16]} for f in
                                                                               ("north", "south", "east", "west", "up", "down")}})
        L += seg
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": geo_id("beam"), "texture_width": W, "texture_height": 16,
                        "visible_bounds_width": 400, "visible_bounds_height": 60, "visible_bounds_offset": [0, 0, 0]},
        "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": cubes}]}]}
    wjson(os.path.join(RP, "models", "entity", "beam.geo.json"), geo)
    wjson(os.path.join(RP, "animations", "beam.animation.json"), {"format_version": "1.8.0", "animations": {
        anim_id("beam", "sweep"): {"loop": True, "bones": {"root": {"rotation": [0, "q.anim_time * 32", 0]}}},
        anim_id("beam", "hold"): {"loop": True, "bones": {"root": {"rotation": [0, 0, 0]}}}}})
    ctl = f"controller.animation.{NS}.beam"
    wjson(os.path.join(RP, "animation_controllers", "beam.animation_controllers.json"), {"format_version": "1.10.0", "animation_controllers": {
        ctl: {"initial_state": "sweep", "states": {
            "sweep": {"animations": ["sweep"], "transitions": [{"hold": f"q.property('{NS}:anim') == 1"}]},
            "hold": {"animations": ["hold"], "transitions": [{"sweep": f"q.property('{NS}:anim') == 0"}]}}}}})
    wjson(os.path.join(RP, "entity", "beam.entity.json"), {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": f"{NS}:beam", "materials": {"default": "entity_alphablend"},
        "textures": {"default": f"textures/entity/{NS}/beam"}, "geometry": {"default": geo_id("beam")},
        "animations": {"sweep": anim_id("beam", "sweep"), "hold": anim_id("beam", "hold"), "ctrl": ctl},
        "scripts": {"animate": ["ctrl"]}, "render_controllers": ["controller.render.default"]}}})


def watcher_model():
    """the eye in the sun: a camera-facing particle along the sun's direction, one of eight frames from shut to wide"""
    env = os.path.join(JA, "textures", "environment")
    sun = Image.open(os.path.join(env, "white_sun.png")).convert("RGBA").resize((256, 256))
    eye = Image.open(os.path.join(env, "watcher_eye.png")).convert("RGBA").resize((256, 256))
    pupil = Image.open(os.path.join(env, "watcher_pupil.png")).convert("RGBA")
    N = 8
    atlas = Image.new("RGBA", (256 * N, 256), (0, 0, 0, 0))
    for k in range(N):
        o = k / (N - 1)
        o = o * o * (3 - 2 * o)
        f = sun.copy()
        h = int(128 * o)
        if h > 0:
            f.alpha_composite(eye.crop((0, 128 - h, 256, 128 + h)), (0, 128 - h))
            ph = max(2, min(int(256 * 0.31), int(h * 0.92)))
            f.alpha_composite(pupil.resize((54, ph * 2)), (128 - 27, 128 - ph))
        atlas.paste(f, (256 * k, 0))
    os.makedirs(os.path.join(RP, "textures", "particle"), exist_ok=True)
    atlas.save(os.path.join(RP, "textures", "particle", f"{NS}_watcher.png"))
    wjson(os.path.join(RP, "particles", "watcher.particle.json"), {"format_version": "1.10.0", "particle_effect": {
        "description": {"identifier": f"{NS}:watcher", "basic_render_parameters": {"material": "particles_blend", "texture": f"textures/particle/{NS}_watcher"}},
        "components": {
            "minecraft:emitter_rate_instant": {"num_particles": 1},
            "minecraft:emitter_lifetime_once": {"active_time": 0.05},
            "minecraft:emitter_shape_point": {},
            "minecraft:particle_lifetime_expression": {"max_lifetime": 0.16},
            "minecraft:particle_appearance_billboard": {
                "size": ["variable.size", "variable.size"], "facing_camera_mode": "rotate_xyz",
                "uv": {"texture_width": 256 * N, "texture_height": 256,
                       "uv": [f"math.floor(math.clamp(variable.open, 0, 1) * {N - 1} + 0.5) * 256", 0], "uv_size": [256, 256]}}}}})
    # the glint of an oil can
    wjson(os.path.join(RP, "particles", "glint.particle.json"), {"format_version": "1.10.0", "particle_effect": {
        "description": {"identifier": f"{NS}:glint", "basic_render_parameters": {"material": "particles_add", "texture": "textures/particle/particles"}},
        "components": {
            "minecraft:emitter_rate_instant": {"num_particles": 4},
            "minecraft:emitter_lifetime_once": {"active_time": 0.1},
            "minecraft:emitter_shape_sphere": {"radius": 0.3, "direction": "outwards"},
            "minecraft:particle_initial_speed": 0.3,
            "minecraft:particle_lifetime_expression": {"max_lifetime": 1.0},
            "minecraft:particle_appearance_billboard": {"size": [0.08, 0.08], "facing_camera_mode": "lookat_xyz",
                                                       "uv": {"texture_width": 128, "texture_height": 128, "uv": [56, 88], "uv_size": [8, 8]}},
            "minecraft:particle_appearance_tinting": {"color": [1.0, 0.85, 0.4, 1.0]}}}})


# ------------------------------------------------------------------ behaviour entities
def still_actor(ident, w, h, props, extra=None, gravity=False):
    comps = {
        "minecraft:collision_box": {"width": w, "height": h},
        "minecraft:physics": {"has_gravity": gravity, "has_collision": gravity},
        "minecraft:pushable": {"is_pushable": False, "is_pushable_by_piston": False},
        "minecraft:damage_sensor": {"triggers": [{"cause": "all", "deals_damage": "no"}]},
        "minecraft:health": {"value": 1000, "max": 1000},
        "minecraft:persistent": {},
        "minecraft:fire_immune": {},
        "minecraft:knockback_resistance": {"value": 1.0},
        "minecraft:type_family": {"family": [NS, ident.split(":")[1]]},
        "minecraft:breathable": {"breathes_water": True, "breathes_air": True, "suffocate_time": 0, "total_supply": 1000},
    }
    if extra:
        comps.update(extra)
    return {"format_version": "1.21.40", "minecraft:entity": {
        "description": {"identifier": ident, "is_spawnable": False, "is_summonable": True, "is_experimental": False, "properties": props},
        "components": comps}}


def touchable(e, event, text):
    m = e["minecraft:entity"]
    m["components"]["minecraft:interact"] = {"interactions": [{
        "on_interact": {"filters": {"test": "is_family", "subject": "other", "value": "player"}, "event": event, "target": "self"},
        "interact_text": text, "swing": True}]}
    m["events"] = {event: {}}
    return e


def behaviours():
    anim_prop = lambda n: {f"{NS}:anim": {"type": "int", "range": [0, max(1, n)], "default": 0, "client_sync": True}}
    for name, (model, (w, h)) in ANIMATED.items():
        if name == "raft":
            continue
        e = still_actor(f"{NS}:{name}", w, h, anim_prop(len(anim_names(model))))
        if name == "pip":
            touchable(e, f"{NS}:petted", f"action.interact.{NS}.pet")
        if name == "elias":
            touchable(e, f"{NS}:spoken", f"action.interact.{NS}.speak")
        wjson(os.path.join(BP, "entities", f"{name}.json"), e)
    raft = still_actor(f"{NS}:raft", 4.6, 0.7, anim_prop(2), gravity=True, extra={
        "minecraft:rideable": {"seat_count": 1, "family_types": ["player"], "interact_text": f"action.interact.{NS}.oar",
                               "crouching_skip_interact": True, "controlling_seat": 0,
                               "seats": [{"position": [0, 0.75, -1.6], "lock_rider_rotation": 0}]},
        "minecraft:input_ground_controlled": {},
        "minecraft:behavior.player_ride_tamed": {},
        "minecraft:is_tamed": {},
        "minecraft:movement": {"value": 0.16},
        "minecraft:movement.basic": {},
        "minecraft:is_collidable": {},
    })
    wjson(os.path.join(BP, "entities", "raft.json"), raft)
    wjson(os.path.join(BP, "entities", "giant.json"), still_actor(f"{NS}:giant", 1.0, 1.0,
                                                                   {f"{NS}:kind": {"type": "int", "range": [0, len(GIANTS) - 1], "default": 0, "client_sync": True}}))
    beam = still_actor(f"{NS}:beam", 0.1, 0.1, anim_prop(1))
    beam["minecraft:entity"]["components"]["minecraft:collision_box"] = {"width": 0.01, "height": 0.01}
    wjson(os.path.join(BP, "entities", "beam.json"), beam)


# ------------------------------------------------------------------ blocks and items
def java_model_geo(model_path, name, materials):
    """a Java block model's elements as a Bedrock block geometry; each face keeps its texture as a material instance"""
    m = json.load(open(model_path))
    tex = m.get("textures", {})
    cubes = []
    for el in m.get("elements", []):
        f0, t0 = el["from"], el["to"]
        uvs = {}
        for face, fd in el["faces"].items():
            key = fd.get("texture", "#t").lstrip("#")
            if "uv" in fd:
                u0, v0, u1, v1 = fd["uv"]
            else:
                if face in ("north", "south"):
                    u0, v0, u1, v1 = f0[0], 16 - t0[1], t0[0], 16 - f0[1]
                elif face in ("east", "west"):
                    u0, v0, u1, v1 = f0[2], 16 - t0[1], t0[2], 16 - f0[1]
                else:
                    u0, v0, u1, v1 = f0[0], f0[2], t0[0], t0[2]
            uvs[face] = {"uv": [u0, v0], "uv_size": [u1 - u0, v1 - v0], "material_instance": key}
            materials.add((key, tex.get(key, "")))
        cubes.append({"origin": [f0[0] - 8, f0[1], f0[2] - 8], "size": [t0[i] - f0[i] for i in range(3)], "uv": uvs})
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{NS}.{name}", "texture_width": 16, "texture_height": 16},
        "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": cubes}]}]}


def blocks_items():
    tb = os.path.join(RP, "textures", "blocks", NS)
    os.makedirs(tb, exist_ok=True)
    terrain = {}

    def tex(key, src):
        dst = os.path.join(tb, os.path.basename(src))
        shutil.copy(os.path.join(JA, "textures", "block", src + ".png"), dst + ".png" if not dst.endswith(".png") else dst)
        terrain[f"{NS}_{key}"] = {"textures": f"textures/blocks/{NS}/{os.path.basename(src)}"}
        return f"{NS}_{key}"

    def block(ident, comps, states=None, perms=None, traits=None):
        desc = {"identifier": f"{NS}:{ident}", "menu_category": {"category": "nature"}}
        if states:
            desc["states"] = states
        if traits:
            desc["traits"] = traits
        b = {"format_version": "1.21.40", "minecraft:block": {"description": desc, "components": {
            "minecraft:destructible_by_mining": False, "minecraft:destructible_by_explosion": False, **comps}}}
        if perms:
            b["minecraft:block"]["permutations"] = perms
        wjson(os.path.join(BP, "blocks", f"{ident}.json"), b)

    def cube(ident, src, collision=True, light=0, method="opaque", h=16):
        t = tex(ident, src)
        c = {"minecraft:geometry": "minecraft:geometry.full_block", "minecraft:material_instances": {"*": {"texture": t, "render_method": method}}}
        if not collision:
            c["minecraft:collision_box"] = False
        elif h != 16:
            c["minecraft:collision_box"] = {"origin": [-8, 0, -8], "size": [16, h, 16]}
        if light:
            c["minecraft:light_emission"] = light
        block(ident, c)

    cube("blood", "blood_still", h=10, method="blend")
    for n in ("clot", "flesh", "edge_stone", "bone_mud", "lighthouse_wall"):
        cube(n, n)
    cube("lighthouse_lamp", "lighthouse_lamp", light=15)
    cube("heart_flesh", "heart_flesh", light=5)
    # the lamp: cold, or lit
    t0, t1 = tex("lamp", "lamp"), tex("lamp_lit", "lamp_lit")
    block("lamp", {"minecraft:geometry": "minecraft:geometry.full_block", "minecraft:material_instances": {"*": {"texture": t0, "render_method": "opaque"}},
                   "minecraft:light_emission": 3},
          states={f"{NS}:lit": [False, True]},
          perms=[{"condition": f"q.block_state('{NS}:lit') == true",
                  "components": {"minecraft:material_instances": {"*": {"texture": t1, "render_method": "opaque"}}, "minecraft:light_emission": 15}}])
    # the clean water tank: a column of a barrel
    ts, tt = tex("water_tank_side", "water_tank_side"), tex("water_tank_top", "water_tank_top")
    block("water_tank", {"minecraft:geometry": "minecraft:geometry.full_block",
                         "minecraft:material_instances": {"*": {"texture": ts, "render_method": "opaque"}, "up": {"texture": tt, "render_method": "opaque"},
                                                          "down": {"texture": tt, "render_method": "opaque"}}})
    # small model blocks: the oil can, the radio, and the props of bone
    gm = os.path.join(RP, "models", "blocks")
    for n, light in (("oil_can", 7), ("radio", 4)):
        mats = set()
        wjson(os.path.join(gm, f"{n}.geo.json"), java_model_geo(os.path.join(JA, "models", "block", f"{n}.json"), n, mats))
        t = tex(n, n)
        block(n, {"minecraft:geometry": f"geometry.{NS}.{n}", "minecraft:material_instances": {"*": {"texture": t, "render_method": "alpha_test"}},
                  "minecraft:light_emission": light, "minecraft:collision_box": {"origin": [-4, 0, -4], "size": [8, 12, 8]},
                  "minecraft:selection_box": {"origin": [-4, 0, -4], "size": [8, 12, 8]}})
    rot = {"north": 0, "east": 270, "south": 180, "west": 90}
    for n in PROPS:
        mats = set()
        wjson(os.path.join(gm, f"{n}.geo.json"), java_model_geo(os.path.join(JA, "models", "block", "prop", f"{n}.json"), n, mats))
        mi = {"*": {"texture": tex("prop_bone", "prop/bone"), "render_method": "alpha_test"}}
        for key, path in mats:
            if path:
                src = path.split(":")[1].replace("block/", "")
                mi[key] = {"texture": tex("prop_" + os.path.basename(src), src), "render_method": "alpha_test"}
        block(n, {"minecraft:geometry": f"geometry.{NS}.{n}", "minecraft:material_instances": mi,
                  "minecraft:collision_box": False, "minecraft:selection_box": {"origin": [-8, 0, -8], "size": [16, 8, 16]}},
              traits={"minecraft:placement_direction": {"enabled_states": ["minecraft:cardinal_direction"]}},
              perms=[{"condition": f"q.block_state('minecraft:cardinal_direction') == '{d}'",
                      "components": {"minecraft:transformation": {"rotation": [0, r, 0]}}} for d, r in rot.items()])
    # her hair: standing, and lying on the blood
    th = tex("hair", "hair")
    wjson(os.path.join(gm, "hair.geo.json"), {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{NS}.hair", "texture_width": 16, "texture_height": 16},
        "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": [
            {"origin": [-8, 0, 0], "size": [16, 16, 0], "pivot": [0, 0, 0], "rotation": [0, 45, 0], "uv": {"north": {"uv": [0, 0], "uv_size": [16, 16]}, "south": {"uv": [0, 0], "uv_size": [16, 16]}}},
            {"origin": [-8, 0, 0], "size": [16, 16, 0], "pivot": [0, 0, 0], "rotation": [0, -45, 0], "uv": {"north": {"uv": [0, 0], "uv_size": [16, 16]}, "south": {"uv": [0, 0], "uv_size": [16, 16]}}}]}]}]})
    block("hair", {"minecraft:geometry": f"geometry.{NS}.hair", "minecraft:material_instances": {"*": {"texture": th, "render_method": "alpha_test", "face_dimming": False}},
                   "minecraft:collision_box": False, "minecraft:selection_box": {"origin": [-6, 0, -6], "size": [12, 12, 12]}})
    tm = tex("hair_mat", "hair_mat")
    wjson(os.path.join(gm, "hair_mat.geo.json"), {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{NS}.hair_mat", "texture_width": 16, "texture_height": 16},
        "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": [
            {"origin": [-8, 0.25, -8], "size": [16, 0, 16], "uv": {"up": {"uv": [0, 0], "uv_size": [16, 16]}, "down": {"uv": [0, 0], "uv_size": [16, 16]}}}]}]}]})
    block("hair_mat", {"minecraft:geometry": f"geometry.{NS}.hair_mat", "minecraft:material_instances": {"*": {"texture": tm, "render_method": "alpha_test"}},
                       "minecraft:collision_box": False, "minecraft:selection_box": {"origin": [-8, 0, -8], "size": [16, 1, 16]}})
    wjson(os.path.join(RP, "textures", "terrain_texture.json"), {"resource_pack_name": NS, "texture_name": "atlas.terrain", "padding": 8,
                                                                 "num_mip_levels": 4, "texture_data": terrain})
    wjson(os.path.join(RP, "textures", "flipbook_textures.json"), [
        {"flipbook_texture": f"textures/blocks/{NS}/blood_still", "atlas_tile": f"{NS}_blood", "ticks_per_frame": 3, "blend_frames": True},
        {"flipbook_texture": f"textures/blocks/{NS}/heart_flesh", "atlas_tile": f"{NS}_heart_flesh", "ticks_per_frame": 5}])
    snd = {"blood": "slime", "flesh": "slime", "clot": "slime", "heart_flesh": "slime", "bone_mud": "mud", "edge_stone": "stone",
           "lighthouse_wall": "stone", "lighthouse_lamp": "glass", "lamp": "glass", "oil_can": "metal", "radio": "metal", "water_tank": "wood",
           "hair": "grass", "hair_mat": "grass", **{p: "bone_block" for p in PROPS}}
    wjson(os.path.join(RP, "blocks.json"), {"format_version": [1, 1, 0], **{f"{NS}:{k}": {"sound": v} for k, v in snd.items()}})

    # items: the flare, the lighthouse flame, and the radio in your hand (tap: what to do now)
    ti = os.path.join(RP, "textures", "items", NS)
    os.makedirs(ti, exist_ok=True)
    for n in ("flare", "flame"):
        shutil.copy(os.path.join(JA, "textures", "item", f"{n}.png"), os.path.join(ti, f"{n}.png"))
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([3, 5, 12, 14], fill=(52, 56, 50, 255))
    d.rectangle([4, 7, 8, 10], fill=(230, 210, 140, 255))
    d.line([(10, 5), (12, 0)], fill=(30, 30, 30, 255))
    d.point([(6, 8)], fill=(180, 30, 20, 255))
    im.save(os.path.join(ti, "radio.png"))
    tex_items = {}
    for n in ("flare", "flame", "radio"):
        tex_items[f"{NS}_{n}"] = {"textures": f"textures/items/{NS}/{n}"}
        wjson(os.path.join(BP, "items", f"{n}_item.json"), {"format_version": "1.21.40", "minecraft:item": {
            "description": {"identifier": f"{NS}:{n}_item" if n == "radio" else f"{NS}:{n}", "menu_category": {"category": "items"}},
            "components": {"minecraft:icon": f"{NS}_{n}", "minecraft:max_stack_size": 16 if n == "flare" else 1,
                           "minecraft:display_name": {"value": f"item.{NS}.{n}" if n != "radio" else f"item.{NS}.radio_item"},
                           "minecraft:use_modifiers": {"use_duration": 0.2, "movement_modifier": 1.0}}}})
    wjson(os.path.join(RP, "textures", "item_texture.json"), {"resource_pack_name": NS, "texture_name": "atlas.items", "texture_data": tex_items})


# ------------------------------------------------------------------ sounds
def sounds():
    src = os.path.join(JA, "sounds")
    dst = os.path.join(RP, "sounds", NS)
    os.makedirs(os.path.join(dst, "music"), exist_ok=True)
    for f in os.listdir(src):
        if f.endswith(".ogg"):
            shutil.copy(os.path.join(src, f), os.path.join(dst, f))
    for f in os.listdir(os.path.join(src, "music")):
        shutil.copy(os.path.join(src, "music", f), os.path.join(dst, "music", f))
    java = json.load(open(os.path.join(JA, "sounds.json")))
    defs = {}
    loud = ("lev_", "gatherer_roar", "omen_bell", "wake_", "caller_scream", "watcher", "horn", "tide_", "drowned_scream", "lamp_light", "radio")
    for k, v in java.items():
        files = []
        for s in v["sounds"]:
            if isinstance(s, dict):
                files.append({"name": f"sounds/{NS}/" + s["name"].split(":", 1)[1], "stream": True})
            else:
                files.append(f"sounds/{NS}/" + s.split(":", 1)[1])
        if not files or not all(os.path.exists(os.path.join(RP, (f["name"] if isinstance(f, dict) else f) + ".ogg")) for f in files):
            continue
        cat = "music" if k.startswith("music_") else "hostile" if any(k.startswith(p) for p in loud) else "neutral"
        d = {"category": cat, "sounds": files}
        if cat != "music":
            d["max_distance"] = 128 if k == "horn" else 96 if any(k.startswith(p) for p in loud) else 32
        defs[f"{NS}.{k}"] = d
    if f"{NS}.talk_blip" in defs:
        defs[f"{NS}.talk_blip"]["category"] = "ui"
    wjson(os.path.join(RP, "sounds", "sound_definitions.json"), {"format_version": "1.20.20", "sound_definitions": defs})


# ------------------------------------------------------------------ language
EXTRA = {
    "en_us": {
        f"action.interact.{NS}.oar": "Sit at the oar", f"action.interact.{NS}.pet": "Stroke Pip", f"action.interact.{NS}.speak": "Speak to him",
        f"item.{NS}.radio_item": "Ship's Radio (tap: what now?)",
        f"ui.{NS}.welcome.title": "BLOOD SEA II: THE RED SHORE",
        f"ui.{NS}.welcome.body": "A story horror add-on for 1 to 4 players.\n\nThe Margaret went down in a storm of blood. You wake on the red sand beside her wreck.\n\nTap the Ship's Radio in your hotbar at any time to see what to do.\n\n§7Brought to you by §fKyvix Photo Editor§7 on Google Play:\n§eplay.google.com/store/apps/details?id=com.kyvix.photoeditor",
        f"ui.{NS}.welcome.start": "Wake up",
        f"ui.{NS}.radio.title": "THE RADIO", f"ui.{NS}.radio.close": "Put it away",
        f"ui.{NS}.ending.close": "Back to the world",
        f"hud.{NS}.oil": "§6%s picked up lamp oil: %s/3",
        f"entity.{NS}:pip.name": "Pip", f"entity.{NS}:elias.name": "Elias", f"entity.{NS}:raft.name": "Raft",
        f"entity.{NS}:drowned.name": "Drowned Sailor", f"entity.{NS}:tide_mother.name": "The Tide Mother", f"entity.{NS}:gatherer.name": "Bone Gatherer",
        f"entity.{NS}:wake.name": "Wake Follower", f"entity.{NS}:caller.name": "Name Caller", f"entity.{NS}:changer.name": "The Changer",
        f"entity.{NS}:leviathan.name": "Leviathan", f"entity.{NS}:giant.name": "Giant Bones", f"entity.{NS}:beam.name": "Lighthouse Beam",
    },
    "tr_tr": {
        f"action.interact.{NS}.oar": "Küreğe otur", f"action.interact.{NS}.pet": "Pip'i sev", f"action.interact.{NS}.speak": "Onunla konuş",
        f"item.{NS}.radio_item": "Gemi Telsizi (dokun: şimdi ne?)",
        f"ui.{NS}.welcome.title": "KAN DENİZİ II: KIZIL KIYI",
        f"ui.{NS}.welcome.body": "1-4 oyunculu bir hikâye korku eklentisi.\n\nMargaret bir kan fırtınasında battı. Enkazının yanında, kızıl kumda uyanıyorsun.\n\nNe yapacağını görmek için istediğin an envanterindeki Gemi Telsizi'ne dokun.\n\n§7Katkılarıyla: §fKyvix Photo Editor§7 (Google Play):\n§eplay.google.com/store/apps/details?id=com.kyvix.photoeditor",
        f"ui.{NS}.welcome.start": "Uyan",
        f"ui.{NS}.radio.title": "TELSİZ", f"ui.{NS}.radio.close": "Kaldır",
        f"ui.{NS}.ending.close": "Dünyaya dön",
        f"hud.{NS}.oil": "§6%s lamba yağı aldı: %s/3",
        f"entity.{NS}:pip.name": "Pip", f"entity.{NS}:elias.name": "Elias", f"entity.{NS}:raft.name": "Sal",
        f"entity.{NS}:drowned.name": "Boğulmuş Tayfa", f"entity.{NS}:tide_mother.name": "Gelgit Ana", f"entity.{NS}:gatherer.name": "Kemik Toplayıcı",
        f"entity.{NS}:wake.name": "İz Takipçisi", f"entity.{NS}:caller.name": "İsim Çağıran", f"entity.{NS}:changer.name": "Değişken",
        f"entity.{NS}:leviathan.name": "Leviathan", f"entity.{NS}:giant.name": "Dev Kemikler", f"entity.{NS}:beam.name": "Fener Işını",
    },
}


def language():
    texts = os.path.join(RP, "texts")
    os.makedirs(texts, exist_ok=True)
    for jl, bl in (("en_us", "en_US"), ("tr_tr", "tr_TR")):
        d = json.load(open(os.path.join(JA, "lang", f"{jl}.json")))
        out = {}
        for k, v in d.items():
            k2 = k
            if k.startswith("block.bloodsea2."):
                k2 = "tile.bloodsea2:" + k.split(".", 2)[2] + ".name"
            elif k.startswith("item.bloodsea2."):
                k2 = "item.bloodsea2:" + k.split(".", 2)[2]
            out[k2] = v
            out[k] = v
        out.update(EXTRA[jl])
        lines = [f"{k}={str(v).replace(chr(10), '~LINEBREAK~')}" for k, v in out.items()]
        open(os.path.join(texts, f"{bl}.lang"), "w", encoding="utf-8").write("\n".join(lines) + "\n")
    wjson(os.path.join(texts, "languages.json"), ["en_US", "tr_TR"])
    wjson(os.path.join(texts, "language_names.json"), [["en_US", "English (US)"], ["tr_TR", "Türkçe (Türkiye)"]])
    wjson(os.path.join(RP, "splashes.json"), {"splashes": ["by Kyvix Photo Editor!", "Four lights. One shore.", "Don't follow the voices.",
                                                           "Walk softly on the bone.", "When the horn sounds, hide."]})


# ------------------------------------------------------------------ the sky, the fog
def sky():
    env = os.path.join(RP, "textures", "environment")
    os.makedirs(env, exist_ok=True)
    sun = Image.open(os.path.join(JA, "textures", "environment", "white_sun.png")).convert("RGBA").resize((64, 64))
    sun.save(os.path.join(env, "sun.png"))
    moon = Image.open(os.path.join(JA, "textures", "environment", "blood_moon.png")).convert("RGBA").resize((32, 32))
    phases = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    for i in range(4):
        for j in range(2):
            phases.paste(moon, (i * 32, j * 32))
    phases.save(os.path.join(env, "moon_phases.png"))
    wjson(os.path.join(RP, "fogs", f"{NS}_fog.json"), {"format_version": "1.16.100", "minecraft:fog_settings": {"description": {"identifier": f"{NS}:fog"}, "distance": {
        "air": {"fog_start": 0.2, "fog_end": 0.9, "fog_color": "#4A0A0C", "render_distance_type": "render"},
        "water": {"fog_start": 0, "fog_end": 6, "fog_color": "#3A0204", "render_distance_type": "fixed"}}}})
    wjson(os.path.join(RP, "fogs", f"{NS}_fog_close.json"), {"format_version": "1.16.100", "minecraft:fog_settings": {"description": {"identifier": f"{NS}:fog_close"}, "distance": {
        "air": {"fog_start": 2, "fog_end": 34, "fog_color": "#3A0406", "render_distance_type": "fixed"}}}})


def title_screen():
    """the title: the logo; behind it a panorama of the red sea, Wreck Isle with its lighthouse and the white sun"""
    ui = os.path.join(RP, "textures", "ui")
    os.makedirs(ui, exist_ok=True)
    Image.open(os.path.join(JA, "textures", "gui", "menu_logo.png")).convert("RGBA").save(os.path.join(ui, "title.png"))
    N = 512
    faces = {0: (0, 0), 1: (90, 0), 2: (180, 0), 3: (270, 0), 4: (0, 90), 5: (0, -90)}
    rng = np.random.default_rng(8)
    for i, (yaw, pitch) in faces.items():
        v, u = np.mgrid[0:N, 0:N]
        x = (u + 0.5) / N * 2 - 1
        y = -((v + 0.5) / N * 2 - 1)
        z = np.ones_like(x)
        d = np.stack([x, y, z], -1)
        d /= np.linalg.norm(d, axis=-1, keepdims=True)
        p = math.radians(pitch)
        dy = d[..., 1] * math.cos(p) + d[..., 2] * math.sin(p)
        dz = -d[..., 1] * math.sin(p) + d[..., 2] * math.cos(p)
        dx = d[..., 0]
        a = math.radians(yaw)
        wx = dx * math.cos(a) + dz * math.sin(a)
        wz = -dx * math.sin(a) + dz * math.cos(a)
        el = np.degrees(np.arcsin(np.clip(dy, -1, 1)))
        az = np.degrees(np.arctan2(wx, wz))
        img = np.zeros((N, N, 3))
        t = np.clip(el / 60, 0, 1)
        img[..., 0] = 90 * (1 - t) + 14 * t
        img[..., 1] = 10 * (1 - t) + 2 * t
        img[..., 2] = 12 * (1 - t) + 4 * t
        sx, sy = 40, 16
        sv = np.array([math.sin(math.radians(sx)) * math.cos(math.radians(sy)), math.sin(math.radians(sy)), math.cos(math.radians(sx)) * math.cos(math.radians(sy))])
        dist = np.degrees(np.arccos(np.clip(wx * sv[0] + dy * sv[1] + wz * sv[2], -1, 1)))
        img[dist < 6] = [246, 240, 232]
        glow = np.exp(-(dist / 18) ** 2) * 80
        img[..., 0] += glow; img[..., 1] += glow * 0.7; img[..., 2] += glow * 0.6
        sea = el < 0
        depth = np.clip(-el / 30, 0, 1)
        wave = np.sin(az * 0.9 + (1 / np.maximum(0.02, -dy)) * 3.0) * 0.5 + 0.5
        img[..., 0] = np.where(sea, 70 * (1 - depth) + 20 * depth + wave * 12 * (1 - depth), img[..., 0])
        img[..., 1] = np.where(sea, 4 + wave * 2, img[..., 1])
        img[..., 2] = np.where(sea, 6, img[..., 2])
        road = sea & (np.abs(az - sx) < (2 + depth * 6)) & (wave > 0.55)
        img[road] = img[road] * 0.4 + np.array([230, 190, 170]) * 0.6
        # Wreck Isle on the horizon, its lighthouse, and the beam
        ic, iw = -20, 22
        hump = np.clip(1 - ((az - ic) / iw) ** 2, 0, 1) * 2.2
        island = (el >= -0.4) & (el < hump) & (np.abs(az - ic) < iw)
        img[island] = [12, 3, 4]
        lh = (np.abs(az - (ic - 6)) < 0.7 - el * 0.03) & (el >= 0) & (el < 9)
        band = ((el // 1.5) % 2 == 1)
        img[lh & band] = [60, 10, 10]
        img[lh & ~band] = [26, 20, 20]
        lamp = (np.abs(az - (ic - 6)) < 0.9) & (el >= 9) & (el < 10.2)
        img[lamp] = [255, 220, 150]
        beam = (az > ic - 6) & (az < ic + 60) & (np.abs(el - (9.6 - (az - (ic - 6)) * 0.02)) < (0.4 + (az - (ic - 6)) * 0.05))
        img[beam & ~island] = img[beam & ~island] * 0.6 + np.array([255, 215, 140]) * 0.4
        img += rng.normal(0, 2.5, img.shape)
        Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save(os.path.join(ui, f"panorama_{i}.png"))


def main():
    keep = os.path.join(BP, "scripts")
    keep_s = os.path.join(BP, "structures")
    tmp = {}
    for k in (keep, keep_s):
        if os.path.isdir(k):
            t = os.path.join(ROOT, ".keep_" + os.path.basename(k))
            shutil.rmtree(t, ignore_errors=True)
            shutil.copytree(k, t)
            tmp[k] = t
    shutil.rmtree(OUT, ignore_errors=True)
    for k, t in tmp.items():
        shutil.copytree(t, k)
        shutil.rmtree(t)
    os.makedirs(BP, exist_ok=True)
    os.makedirs(RP, exist_ok=True)
    manifests()
    models()
    behaviours()
    blocks_items()
    sounds()
    language()
    sky()
    title_screen()
    # the script's tables: every animation of every creature, with its length in ticks
    anims = {}
    for name, (model, _) in list(ANIMATED.items()) + [("beam", ("beam", None))]:
        if name == "beam":
            anims[name] = [["sweep", 20], ["hold", 20]]
            continue
        d = json.load(open(os.path.join(JA, "animations", f"{model}.animation.json")))
        anims[name] = [[k.split(".")[-1], int(round(float(v.get("animation_length", 1)) * 20))] for k, v in d["animations"].items()]
    open(os.path.join(ROOT, "src", "anims.gen.ts"), "w").write(
        "// Generated by tools/build_packs.py: each creature's animations (name, length in ticks), in property order.\n"
        f"export const ANIMS: Record<string, [string, number][]> = {json.dumps(anims)};\n")
    print("packs built in", OUT)


if __name__ == "__main__":
    main()
