"""Minecraft-style model kit: a creature built from hand-placed boxes (and rods: boxes turned to run from one point to
another), the way a Blockbench model is, with a pixel-art texture painted face by face onto a packed atlas.

Model pixels, y up, front = -z. Rotations follow GeckoLib/Blockbench: R = Rz(z) * Ry(-y) * Rx(-x), so a rod along +y
turned by x > 0 tips toward -z. GeckoLib mirrors x when it reads the file; the face keys below already account for it
(see ckit.py), so what is painted on a face shows on that face."""
import json, math, os
import numpy as np
from PIL import Image

FACE_DIR = {"north": (2, -1), "south": (2, 1), "west": (0, 1), "east": (0, -1), "up": (1, 1), "down": (1, -1)}
FACE_UV = {
    "north": (0, 1, 1, -1), "south": (0, -1, 1, -1),
    "west": (2, 1, 1, -1), "east": (2, -1, 1, -1),
    "up": (0, 1, 2, -1), "down": (0, 1, 2, 1),
}


def rod_rotation(a, b):
    """the [x, 0, z] rotation (degrees) that turns a box running along +y from a so that it runs toward b"""
    d = np.array(b, float) - np.array(a, float)
    L = float(np.linalg.norm(d))
    x = math.degrees(math.asin(max(-1.0, min(1.0, -d[2] / L))))
    z = math.degrees(math.atan2(-d[0], d[1]))
    return L, [round(x, 3), 0.0, round(z, 3)]


class Model:
    def __init__(self, name, paint, res=1, tex_width=256, ns="wendigo"):
        self.name, self.paint, self.res, self.tex_width, self.ns = name, paint, res, tex_width, ns
        self.bones, self.cubes = [], []

    def bone(self, name, pivot, parent=None):
        b = {"name": name, "pivot": [round(float(v), 3) for v in pivot]}
        if parent:
            b["parent"] = parent
        self.bones.append(b)
        return name

    def box(self, bone, origin, size, mat, rot=None, pivot=None, tag=None):
        self.cubes.append(dict(bone=bone, origin=[float(v) for v in origin], size=[float(v) for v in size], mat=mat,
                               rot=rot, pivot=None if pivot is None else [float(v) for v in pivot], tag=tag))

    def cbox(self, bone, center, size, mat, **kw):
        """a box by its centre"""
        c, s = np.array(center, float), np.array(size, float)
        self.box(bone, c - s / 2, s, mat, **kw)

    def rod(self, bone, a, b, t, mat, tz=None, tag=None, over=0.0):
        """a square bar of thickness t (t x tz) from point a to point b, overlapping its ends by `over`"""
        L, r = rod_rotation(a, b)
        tz = t if tz is None else tz
        a = np.array(a, float)
        self.box(bone, (a[0] - t / 2, a[1] - over, a[2] - tz / 2), (t, L + 2 * over, tz), mat, rot=r, pivot=a, tag=tag)

    def chain(self, bone, pts, t0, t1, mat, tag=None, joints=True):
        """bars through the points, tapering t0 -> t1; a knuckle block at every bend so no corner ever opens"""
        n = len(pts) - 1
        for i in range(n):
            t = t0 + (t1 - t0) * i / max(1, n - 1)
            self.rod(bone, pts[i], pts[i + 1], t, mat, tag=tag, over=t * 0.35)
            if joints and i > 0:
                tp = t0 + (t1 - t0) * (i - 1) / max(1, n - 1)
                j = max(t, tp) * 1.18
                self.cbox(bone, pts[i], (j, j, j), mat, tag=tag)

    # ------------------------------------------------------------------ build
    def build(self, A, quiet=False):
        res = self.res
        faces = []
        for ci, c in enumerate(self.cubes):
            o, s = np.array(c["origin"]), np.array(c["size"])
            imgs = {}
            for f, (axis, sgn) in FACE_DIR.items():
                ua, us, va, vsg = FACE_UV[f]
                nu = max(1, int(math.ceil(s[ua] * res - 1e-6)))
                nv = max(1, int(math.ceil(s[va] * res - 1e-6)))
                fu = (np.arange(nu) + 0.5) / nu
                fv = (np.arange(nv) + 0.5) / nv
                uu = o[ua] + (fu if us > 0 else 1 - fu) * s[ua]
                vv = o[va] + (fv if vsg > 0 else 1 - fv) * s[va]
                Vg, Ug = np.meshgrid(vv, uu, indexing="ij")
                P = np.zeros(Ug.shape + (3,))
                P[..., axis] = o[axis] + (s[axis] if sgn > 0 else 0)
                P[..., ua] = Ug
                P[..., va] = Vg
                # where the texel sits on its face, 0..1 across and down, for edges and outlines
                LU, LV = np.meshgrid(fu, fv)
                N = np.zeros(3)
                N[axis] = sgn
                col = self.paint(c["mat"], P.reshape(-1, 3), N, LU.ravel(), LV.ravel(), (nu, nv), f, c["tag"])
                imgs[f] = np.clip(col, 0, 255).astype(np.uint8).reshape(nv, nu, -1)
            faces.append(imgs)
        # pack: tallest first, on shelves
        items = sorted(((im.shape[0], im.shape[1], ci, f) for ci, imgs in enumerate(faces) for f, im in imgs.items()),
                       key=lambda t: (-t[0], -t[1]))
        W = self.tex_width
        x = y = shelf = 0
        place = {}
        for h, w, ci, f in items:
            if x + w > W:
                y += shelf
                x = shelf = 0
            place[(ci, f)] = (x, y)
            x += w
            shelf = max(shelf, h)
        H = 1 << int(math.ceil(math.log2(max(16, y + shelf))))
        atlas = np.zeros((H, W, 4), np.uint8)
        per_bone = {b["name"]: [] for b in self.bones}
        for ci, c in enumerate(self.cubes):
            uv = {}
            for f, im in faces[ci].items():
                px, py = place[(ci, f)]
                ch = im.shape[2]
                atlas[py:py + im.shape[0], px:px + im.shape[1], :ch] = im
                if ch == 3:
                    atlas[py:py + im.shape[0], px:px + im.shape[1], 3] = 255
                uv[f] = {"uv": [px, py], "uv_size": [im.shape[1], im.shape[0]]}
            cube = {"origin": [round(v, 3) for v in c["origin"]], "size": [round(v, 3) for v in c["size"]], "uv": uv}
            if c["rot"]:
                # designed as Rz(z)·Ry(-y)·Rx(-x) in model space; GeckoLib mirrors x before it rotates, so y and z flip
                cube["rotation"] = [c["rot"][0], -c["rot"][1], -c["rot"][2]]
                cube["pivot"] = [round(v, 3) for v in (c["pivot"] if c["pivot"] is not None else
                                                       np.array(c["origin"]) + np.array(c["size"]) / 2)]
            per_bone[c["bone"]].append(cube)
        bones = []
        for b in self.bones:
            bb = dict(b)
            if per_bone[b["name"]]:
                bb["cubes"] = per_bone[b["name"]]
            bones.append(bb)
        geo = {"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": f"geometry.{self.ns}.{self.name}", "texture_width": W, "texture_height": H,
                            "visible_bounds_width": 4, "visible_bounds_height": 6, "visible_bounds_offset": [0, 2.5, 0]},
            "bones": bones}]}
        gp = os.path.join(A, f"geo/{self.name}.geo.json")
        os.makedirs(os.path.dirname(gp), exist_ok=True)
        with open(gp, "w") as fo:
            json.dump(geo, fo, separators=(",", ":"))
        tp = os.path.join(A, f"textures/entity/{self.name}.png")
        os.makedirs(os.path.dirname(tp), exist_ok=True)
        Image.fromarray(atlas, "RGBA").save(tp, optimize=True)
        if not quiet:
            print(f"{self.name}: {len(self.cubes)} cubes, {len(self.bones)} bones, atlas {W}x{H}, {os.path.getsize(gp) // 1024} KB geo")
        return gp, tp
