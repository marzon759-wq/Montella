"""The signs it leaves: hoof prints in the snow, claw marks on trees, the gut a carcass hangs by.

Writes the textures, block models and blockstates for wendigo:track, wendigo:claw_marks and wendigo:sinew.
Run from tools/: python3 gen_signs.py [preview_dir]
"""
import json
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources", "assets", "wendigo")
TEX = os.path.join(ROOT, "textures", "block")
MOD = os.path.join(ROOT, "models", "block")
BS = os.path.join(ROOT, "blockstates")
N = 32  # texture size (one block)


def clamp(v, a=0, b=255):
    return max(a, min(b, int(round(v))))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def noise(seed):
    r = random.Random(seed)
    g = [[r.random() for _ in range(N + 1)] for _ in range(N + 1)]

    def f(x, y, s=4.0):
        x, y = x / s, y / s
        x0, y0 = int(math.floor(x)) % N, int(math.floor(y)) % N
        fx, fy = x - math.floor(x), y - math.floor(y)
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a = g[y0][x0] * (1 - fx) + g[y0][(x0 + 1) % N] * fx
        b = g[(y0 + 1) % N][x0] * (1 - fx) + g[(y0 + 1) % N][(x0 + 1) % N] * fx
        return a * (1 - fy) + b * fy
    return f


# ---------------------------------------------------------------- the hoof
def toe(px, py, side):
    """depth 0..1 inside one half of the cloven hoof (side -1 left half, +1 right half), <0 outside.
    The print points to -y (north, the top of the texture): tips at the front, heels round at the back."""
    L = 6.6                               # half length
    t = -py / L                           # -1 heel .. +1 tip
    if t < -1 or t > 1:
        return -1
    front = max(t, 0)
    cx = side * (2.55 - 1.25 * front ** 1.4)
    w = 2.35 * math.sqrt(max(0.0, 1 - t * t)) ** 0.8 * (1 - 0.42 * front ** 2)
    if w <= 0:
        return -1
    dx = abs(px - cx) / w
    if dx > 1:
        return -1
    return (1 - dx) * min(1.0, (1 - abs(t)) * 3.2)


def hoof(left, bloody, seed):
    snow = (236, 246, 250)
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    pix = img.load()
    nz = noise(seed)
    rnd = random.Random(seed * 7 + 1)
    ang = math.radians(9 if left else -9)  # hooves splay outward
    ca, sa = math.cos(ang), math.sin(ang)
    cxp, cyp = N / 2 - 0.5, N / 2 + 0.5
    depth = [[-1.0] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            dx, dy = x - cxp, y - cyp
            px, py = (dx * ca + dy * sa) / 1.3, (-dx * sa + dy * ca) / 1.3
            d = max(toe(px, py, -1), toe(px, py, 1))
            # the dewclaws, two small pits behind the heels where it sank in
            for s in (-1, 1):
                q = math.hypot((px - s * 3.6) / 1.1, (py - 9.6) / 1.3)
                if q < 1:
                    d = max(d, (1 - q) * 0.55)
            depth[y][x] = d
    for y in range(N):
        for x in range(N):
            d = depth[y][x]
            if d > 0:
                # light comes from the south: the north wall of the pit is in shadow, the floor bluish
                north_wall = 1 if y > 0 and depth[y - 1][x] <= 0 else 0
                south_wall = 1 if y < N - 1 and depth[y + 1][x] <= 0 else 0
                deep = min(1.0, d * 1.6)
                c = mix((196, 210, 226), (118, 136, 168), deep)
                c = mix(c, (96, 112, 146), 0.45 * north_wall)
                c = mix(c, (222, 232, 242), 0.5 * south_wall)
                c = mix(c, (150, 166, 196), (nz(x, y, 2.5) - 0.5) * 0.4)
                if bloody:
                    b = nz(x + 40, y + 17, 3.0)
                    if b > 0.42 - deep * 0.25:
                        c = mix(c, mix((168, 22, 20), (92, 6, 8), deep), 0.55 + (b - 0.4) * 1.4)
                pix[x, y] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255)
            else:
                # the snow it pushed up round the edges: a bright crumbling rim
                near = 0
                for oy in (-1, 0, 1):
                    for ox in (-1, 0, 1):
                        if 0 <= x + ox < N and 0 <= y + oy < N and depth[y + oy][x + ox] > 0:
                            near += 1
                if near and nz(x + 9, y + 3, 1.6) > 0.35:
                    c = mix((255, 255, 255), snow, nz(x, y + 50, 2) * 0.5)
                    pix[x, y] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255)
    # kicked-out clumps of snow, and blood flicked off it
    for _ in range(5):
        x, y = rnd.randrange(4, N - 4), rnd.randrange(3, N - 3)
        if depth[y][x] <= 0 and pix[x, y][3] == 0:
            pix[x, y] = (250, 253, 255, 255)
    if bloody:
        for _ in range(7):
            a = rnd.random() * math.tau
            r = 9 + rnd.random() * 5
            x, y = int(cxp + math.cos(a) * r * 0.8), int(cyp + math.sin(a) * r)
            if 0 <= x < N and 0 <= y < N and depth[y][x] <= 0:
                pix[x, y] = (130 + rnd.randrange(40), 10, 12, 255)
                if rnd.random() < 0.4 and x + 1 < N:
                    pix[x + 1, y] = (110, 8, 10, 255)
    return img


# ---------------------------------------------------------------- the claws
def claws(seed, n, tilt, blood):
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    pix = img.load()
    nz = noise(seed)
    rnd = random.Random(seed)
    spacing = 6.0
    a = math.radians(tilt)
    dirx, diry = math.sin(a), math.cos(a)          # along the stroke (downward)
    nx, ny = diry, -dirx                            # across it
    x0 = N / 2 - spacing * (n - 1) / 2
    marks = []
    for i in range(n):
        off = (i - (n - 1) / 2) * spacing
        length = 24 + rnd.random() * 5 - abs(off) * 0.5
        start = -length / 2 + rnd.uniform(-2, 2) + abs(off) * 0.35
        marks.append((off, start, start + length))
    field = [[(-1.0, 0.0)] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            px, py = x + 0.5 - N / 2, y + 0.5 - N / 2
            u = px * dirx + py * diry                 # along
            v = px * nx + py * ny                     # across
            best = (-1.0, 0.0)
            for off, s, e in marks:
                if u < s or u > e:
                    continue
                t = (u - s) / (e - s)
                # deep where the claw bit in hard, fading out to a scratch at the end
                w = 1.9 * math.sin(math.pi * min(1.0, t * 1.25)) ** 0.6 * (1 - 0.35 * t) + 0.25
                vv = v - off - math.sin(t * 2.4 + off) * 0.6
                q = 1 - abs(vv) / w
                if q > best[0]:
                    best = (q, vv / w)
            field[y][x] = best
    for y in range(N):
        for x in range(N):
            q, side = field[y][x]
            if q > 0:
                # inside the groove: pale torn wood, splintered, dark at the far wall
                c = mix((231, 205, 152), (178, 140, 88), 1 - q)
                c = mix(c, (120, 86, 50), 0.6 if side > 0.55 else 0)
                c = mix(c, (250, 230, 182), 0.35 if side < -0.5 else 0)
                c = mix(c, (160, 120, 70), (nz(x, y * 3, 1.5) - 0.5) * 0.7)
                if blood and nz(x + 31, y + 11, 3.5) > 0.6 and y < N * 0.6:
                    c = mix(c, (120, 12, 12), 0.75)
                pix[x, y] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255)
            elif q > -0.75:
                # the bark torn back round it, ragged
                if nz(x * 2 + 5, y + 9, 1.4) > 0.45 + q * 0.2:
                    c = mix((70, 48, 30), (42, 28, 18), nz(x, y, 2))
                    pix[x, y] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255)
    if blood:
        for _ in range(6):
            x, y = rnd.randrange(N), rnd.randrange(N // 2)
            if pix[x, y][3] == 0:
                pix[x, y] = (110 + rnd.randrange(40), 8, 10, 255)
                if y + 1 < N and rnd.random() < 0.6:
                    pix[x, y + 1] = (90, 6, 8, 255)
    return img


# ---------------------------------------------------------------- the gut
def sinew():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    pix = img.load()
    nz = noise(77)
    for y in range(16):
        for x in range(16):
            twist = math.sin((x * 1.7 + y * 1.1)) * 0.5 + 0.5
            c = mix((70, 14, 16), (150, 52, 46), twist)
            c = mix(c, (200, 170, 150), max(0, nz(x, y, 1.5) - 0.78) * 2.4)
            pix[x, y] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255)
    return img


def write(path, obj):
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def main():
    os.makedirs(TEX, exist_ok=True)
    out = {}
    for left in (True, False):
        for bloody in (False, True):
            name = "hoof_" + ("l" if left else "r") + ("_bloody" if bloody else "")
            img = hoof(left, bloody, 11 if left else 23)
            if not left:
                img = img.transpose(Image.FLIP_LEFT_RIGHT)
            img.save(os.path.join(TEX, name + ".png"))
            out[name] = img
            write(os.path.join(MOD, "track_" + name[5:] + ".json"), {
                "render_type": "minecraft:cutout",
                "textures": {"particle": "minecraft:block/snow", "snow": "minecraft:block/snow", "t": "wendigo:block/" + name},
                "elements": [
                    {"from": [0, 0, 0], "to": [16, 2, 16], "faces": {
                        "down": {"uv": [0, 0, 16, 16], "texture": "#snow", "cullface": "down"},
                        "up": {"uv": [0, 0, 16, 16], "texture": "#snow"},
                        "north": {"uv": [0, 14, 16, 16], "texture": "#snow", "cullface": "north"},
                        "south": {"uv": [0, 14, 16, 16], "texture": "#snow", "cullface": "south"},
                        "west": {"uv": [0, 14, 16, 16], "texture": "#snow", "cullface": "west"},
                        "east": {"uv": [0, 14, 16, 16], "texture": "#snow", "cullface": "east"}}},
                    {"from": [0, 2.02, 0], "to": [16, 2.02, 16], "shade": False,
                     "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]})
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for f, y in rot.items():
        for left in (True, False):
            for bloody in (False, True):
                m = {"model": "wendigo:block/track_" + ("l" if left else "r") + ("_bloody" if bloody else "")}
                if y:
                    m["y"] = y
                variants["bloody=%s,facing=%s,left=%s" % (str(bloody).lower(), f, str(left).lower())] = m
    write(os.path.join(BS, "track.json"), {"variants": variants})

    marks = [claws(5, 4, 14, False), claws(9, 3, -10, True)]
    variants = {}
    for i, img in enumerate(marks):
        img.save(os.path.join(TEX, "claw_%d.png" % i))
        write(os.path.join(MOD, "claw_marks_%d.json" % i), {
            "render_type": "minecraft:cutout",
            "textures": {"particle": "wendigo:block/claw_%d" % i, "t": "wendigo:block/claw_%d" % i},
            "elements": [{"from": [0, 0, 15.9], "to": [16, 16, 15.9],
                          "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]})
    for f, y in rot.items():
        lst = []
        for i in range(len(marks)):
            m = {"model": "wendigo:block/claw_marks_%d" % i}
            if y:
                m["y"] = y
            lst.append(m)
        variants["facing=" + f] = lst
    write(os.path.join(BS, "claw_marks.json"), {"variants": variants})

    sinew().save(os.path.join(TEX, "sinew.png"))
    write(os.path.join(MOD, "sinew.json"), {
        "textures": {"particle": "wendigo:block/sinew", "t": "wendigo:block/sinew"},
        "elements": [
            {"from": [7.3, 0, 7.3], "to": [8.7, 16, 8.7], "faces": {
                d: {"uv": [6, 0, 8, 16], "texture": "#t"} for d in ("north", "south", "east", "west")}},
            {"from": [6.6, 13.5, 6.6], "to": [9.4, 16, 9.4], "faces": {
                d: {"uv": [2, 2, 6, 5], "texture": "#t"} for d in ("north", "south", "east", "west", "down")}}]})
    write(os.path.join(BS, "sinew.json"), {"variants": {"": {"model": "wendigo:block/sinew"}}})

    if len(sys.argv) > 1:
        preview(sys.argv[1], out, marks)


def preview(d, hooves, marks):
    """the prints on snow and the marks on spruce bark, blown up"""
    os.makedirs(d, exist_ok=True)
    van = os.path.join(d, "..", "van", "assets", "minecraft", "textures", "block")
    snow = Image.open(os.path.join(van, "snow.png")).convert("RGBA").resize((N, N), Image.NEAREST)
    log = Image.open(os.path.join(van, "spruce_log.png")).convert("RGBA").resize((N, N), Image.NEAREST)
    sheet = Image.new("RGBA", (N * 6, N * 4), (30, 30, 30, 255))
    # a trail: left, right, left, right, going north, one bloody
    for i in range(4):
        for k in range(3):
            sheet.paste(snow, (k * N, i * N))
    for i, name in enumerate(["hoof_l", "hoof_r", "hoof_l_bloody", "hoof_r_bloody"]):
        img = hooves[name]
        x = N if name.startswith("hoof_l") else 2 * N
        sheet.alpha_composite(snow, (x, (3 - i) * N))
        sheet.alpha_composite(img, (x, (3 - i) * N))
    for i, img in enumerate(marks):
        for k in range(2):
            sheet.paste(log, (4 * N + i * N, k * N * 2))
            sheet.paste(log, (4 * N + i * N, k * N * 2 + N))
        sheet.alpha_composite(img, (4 * N + i * N, N // 2))
    sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save(os.path.join(d, "signs.png"))


if __name__ == "__main__":
    main()
