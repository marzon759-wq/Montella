"""Box model kit: cubes with per-face painted texels (2 texels per model pixel), an atlas and a glow mask for GeckoLib.
Coordinates are model pixels, y up, the model faces -z. GeckoLib mirrors x: the model's +x is its own LEFT side."""
import json, math, os
import numpy as np
from PIL import Image

D = 2  # texels per model pixel


def rgb(h):
    h = h.lstrip('#')
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


class Mat:
    """light/base/dark/line colours; kind picks the painted detail"""
    def __init__(self, light, base, dark, line, kind='cloth', glow=False):
        self.c = [rgb(x) for x in (light, base, dark, line)]
        self.kind, self.glow = kind, glow


SHADE = {'up': 1.10, 'north': 1.0, 'south': .92, 'west': .9, 'east': .9, 'down': .7}


def paint(mat, w, h, face, rng, edge=True):
    """cel shaded: lit top left, a hard shadow step low down, ink on the edges"""
    li, ba, da, ln = mat.c
    v, u = np.mgrid[0:h, 0:w].astype(float)
    un, vn = (u + .5) / w, (v + .5) / h
    im = np.repeat(np.repeat(ba[None, None], h, 0), w, 1)
    k = mat.kind
    if k == 'glow':
        d = np.maximum(abs(un - .5), abs(vn - .5)) * 2
        im = li * (1 - d[..., None] ** 1.5) + ba * d[..., None] ** 1.5
        return im
    slope = vn + .18 * np.sin(un * 5 + rng.random() * 6)
    im[slope > .68] = da
    im[slope < .16] = li
    if k == 'hair':
        for x in range(w):
            r = rng.random()
            if r < .28: im[:, x] = da
            elif r < .45: im[:int(h * rng.uniform(.2, .7)) + 1, x] = li
        im[-1:] = da
    elif k == 'metal':
        im[slope < .3] = li
        im[(slope > .42) & (slope < .5)] = da
        if w > 6 and h > 6:
            for (a, b) in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)):
                im[b, a] = li * 1.15
                im[min(h - 1, b + 1), a] = ln
        for _ in range(w * h // 60):
            a, b = rng.integers(w), rng.integers(h)
            im[b, a:a + rng.integers(1, 4)] = li
    elif k == 'plate':
        im[slope < .24] = li
        if w > 8 and h > 8:
            im[2, 2:w - 2] = da; im[h - 3, 2:w - 2] = da; im[2:h - 2, 2] = da; im[2:h - 2, w - 3] = da
            im[3, 3:w - 3] = li
    elif k == 'cloth':
        for _ in range(max(1, w * h // 90)):
            a, b, n = rng.integers(w), rng.integers(h), rng.integers(2, 6)
            for i in range(n):
                if a + i < w and b + i // 2 < h: im[b + i // 2, a + i] = da
    elif k == 'coil':
        im[v % 4 < 2] = li
        im[v % 4 == 3] = ln
    elif k == 'rust':
        n = rng.random((h, w))
        im[n < .22] = da; im[n > .87] = li; im[n < .06] = ln
    if edge and w > 3 and h > 3 and k not in ('skin', 'hair', 'coil'):
        im[0] = im[0] * .35 + ln * .65; im[-1] = im[-1] * .3 + ln * .7
        im[:, 0] = im[:, 0] * .35 + ln * .65; im[:, -1] = im[:, -1] * .35 + ln * .65
    return im * SHADE[face]


class Model:
    def __init__(self, name, seed=1):
        self.name, self.bones, self.cubes = name, [], []
        self.rng = np.random.default_rng(seed)

    def bone(self, name, pivot, parent=None, rot=None):
        b = {'name': name, 'pivot': list(pivot)}
        if parent: b['parent'] = parent
        if rot: b['rotation'] = list(rot)
        self.bones.append(b)

    def box(self, bone, o, s, mat, rot=None, pivot=None, inflate=0, decal=None, mirror=False):
        """decal: {face: fn(img, glow)} draws over the painted face. mirror: also place the x-mirrored copy
        (on the same bone, or on the _l bone when the bone ends with _r)"""
        self.cubes.append((bone, list(o), list(s), mat, rot, pivot, inflate, decal or {}))
        if mirror:
            b2 = bone[:-2] + '_l' if bone.endswith('_r') else bone
            o2 = [-o[0] - s[0], o[1], o[2]]
            p2 = [-pivot[0], pivot[1], pivot[2]] if pivot else None
            r2 = [rot[0], -rot[1], -rot[2]] if rot else None
            self.cubes.append((b2, o2, list(s), mat, r2, p2, inflate, decal or {}))

    def build(self, A):
        faces = []
        for ci, (bone, o, s, mat, *_r) in enumerate(self.cubes):
            decal = _r[-1]
            w, h, d = (max(1, int(round(x * D))) for x in s)
            dims = {'north': (w, h), 'south': (w, h), 'west': (d, h), 'east': (d, h), 'up': (w, d), 'down': (w, d)}
            for f, (fw, fh) in dims.items():
                im = paint(mat, fw, fh, f, self.rng)
                gl = np.full((fh, fw), mat.glow)
                if f in decal: decal[f](im, gl)
                faces.append((ci, f, np.clip(im, 0, 255), gl))
        order = sorted(range(len(faces)), key=lambda i: -faces[i][2].shape[0])
        area = sum(f[2].shape[0] * f[2].shape[1] for f in faces)
        W = 128
        while W * W < area * 1.15: W *= 2
        W = max(W, max(f[2].shape[1] for f in faces))
        x = y = sh = 0; pos = {}
        for i in order:
            h, w = faces[i][2].shape[:2]
            if x + w > W: x, y, sh = 0, y + sh, 0
            pos[i] = (x, y); x += w; sh = max(sh, h)
        H = 16
        while H < y + sh: H *= 2
        at = np.zeros((H, W, 4), np.uint8); gm = np.zeros((H, W, 4), np.uint8)
        uvs = {}
        for i, (ci, f, im, gl) in enumerate(faces):
            x, y = pos[i]; h, w = im.shape[:2]
            at[y:y + h, x:x + w, :3] = im; at[y:y + h, x:x + w, 3] = 255
            gm[y:y + h, x:x + w, :3] = np.where(gl[..., None], im, 0); gm[y:y + h, x:x + w, 3] = gl * 255
            uvs.setdefault(ci, {})[f] = {'uv': [x, y], 'uv_size': [w, h]}
        bc = {b['name']: [] for b in self.bones}
        for ci, (bone, o, s, mat, rot, piv, inf, _d) in enumerate(self.cubes):
            c = {'origin': [round(v, 3) for v in o], 'size': [round(v, 3) for v in s], 'uv': uvs[ci]}
            if rot:
                c['rotation'] = rot
                c['pivot'] = piv or [o[k] + s[k] / 2 for k in range(3)]
            if inf: c['inflate'] = inf
            bc[bone].append(c)
        bones = [dict(b, **({'cubes': bc[b['name']]} if bc[b['name']] else {})) for b in self.bones]
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': 'geometry.yildiran.' + self.name, 'texture_width': W, 'texture_height': H,
            'visible_bounds_width': 6, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 2, 0]}, 'bones': bones}]}
        os.makedirs(A + '/geo', exist_ok=True); os.makedirs(A + '/textures/entity', exist_ok=True)
        json.dump(geo, open(f'{A}/geo/{self.name}.geo.json', 'w'), separators=(',', ':'))
        Image.fromarray(at).save(f'{A}/textures/entity/{self.name}.png')
        Image.fromarray(gm).save(f'{A}/textures/entity/{self.name}_glowmask.png')
        print(self.name, len(self.cubes), 'cubes', W, 'x', H)
