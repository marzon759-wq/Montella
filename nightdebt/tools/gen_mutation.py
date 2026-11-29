#!/usr/bin/env python3
"""What the owed nights do to you: five overlays in the player-skin layout (64x64), each worse than the last, drawn
over your own skin; and the face that is suddenly in front of you (rendered from the Sleepless model)."""
import os, random, subprocess
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "..", "common", "src", "main", "resources", "assets", "nightdebt")
OUT = os.path.join(A, "textures", "entity")

# regions of the skin (x, y, w, h): the faces of the head, the arms (both layouts), the legs, the neck front
HEAD = (0, 8, 32, 8)
FACE = (8, 8, 8, 8)
ARMS = [(40, 16, 16, 16), (32, 48, 16, 16)]
LEGS = [(0, 16, 16, 16), (16, 48, 16, 16)]
SKINLIKE = [HEAD] + ARMS


def region_mask(regions):
    m = np.zeros((64, 64), bool)
    for x, y, w, h in regions:
        m[y:y + h, x:x + w] = True
    return m


def stage(n):
    r = random.Random(100 + n)
    img = np.zeros((64, 64, 4), np.float32)
    skin = region_mask(SKINLIKE)

    def put(x, y, rgb, a):
        if 0 <= x < 64 and 0 <= y < 64:
            img[y, x, :3] = rgb
            img[y, x, 3] = max(img[y, x, 3], a)
    # 1: dark under the eyes
    for x in (9, 10, 13, 14):
        put(x, 13, (40, 30, 50), 150)
        put(x, 14, (60, 50, 70), 70)
    if n >= 2:
        # 2: the colour goes out of the skin
        for y in range(64):
            for x in range(64):
                if skin[y, x] and img[y, x, 3] == 0:
                    img[y, x] = (200, 205, 215, 70)
    if n >= 3:
        # 3: veins come up through it, dark blue, from the hands up the arms and the neck into the face
        for (x0, y0, w, h) in ARMS + [HEAD, (16, 20, 8, 12)]:
            for k in range(3 + n):
                x, y = x0 + r.randrange(w), y0 + h - 1 - r.randrange(3)
                for step in range(r.randint(4, 9)):
                    put(x, y, (50, 60, 110), 170)
                    x += r.choice((-1, 0, 0, 1))
                    y -= 1
                    if not (x0 <= x < x0 + w and y0 <= y < y0 + h):
                        break
    if n >= 4:
        # 4: the eyes go red, the fingertips black
        for x in (9, 10, 13, 14):
            put(x, 12, (170, 20, 20), 255)
        for (x0, y0, w, h) in ARMS:
            for x in range(x0, x0 + w):
                for y in range(y0 + h - 2, y0 + h):
                    put(x, y, (15, 12, 16), 220)
            # the undersides of the hands
            for x in range(x0 + 8, x0 + 12):
                for y in range(y0, y0 + 4):
                    put(x, y, (20, 15, 20), 200)
    if n >= 5:
        # 5: lidless: the whites too big, a pinprick of black, cracks running out from them
        for cx in (9, 13):
            for x in (cx, cx + 1):
                put(x, 11, (230, 226, 216), 255)
                put(x, 12, (230, 226, 216), 255)
            put(cx, 12, (10, 5, 5), 255)
        for k in range(10):
            x, y = r.randrange(8, 16), r.randrange(8, 16)
            put(x, y, (30, 20, 30), 200)
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA")
    im.save(os.path.join(OUT, f"mutation_{n}.png"))


def scare_face():
    """the Sleepless, an arm's length away, rendered head-on"""
    d = "/tmp/claude-0/-home-user-Montella/ca4834bb-a456-5944-b90d-b1794b013286/scratchpad/cprev"
    os.makedirs(d, exist_ok=True)
    env = dict(os.environ, FOG0="2000", BRIGHT="1.3")
    subprocess.run(["python3", os.path.join(HERE, "preview.py"), os.path.join(A, "geo", "sleepless.geo.json"),
                    os.path.join(A, "textures", "entity", "sleepless.png"), os.path.join(d, "face.png"),
                    "--yaw", "0", "--pitch", "-4", "--dist", "10", "--ty", "40.4", "--size", "512"], check=True, env=env)
    im = Image.open(os.path.join(d, "face.png")).convert("RGB")
    a = np.array(im).astype(np.float32)
    # darken the edges into black, push the contrast
    yy, xx = np.mgrid[0:512, 0:512]
    v = np.clip(1.4 - np.sqrt(((xx - 256) / 256) ** 2 + ((yy - 256) / 256) ** 2), 0, 1)
    a = np.clip((a - 20) * 1.25, 0, 255) * v[..., None]
    os.makedirs(os.path.join(A, "textures", "gui"), exist_ok=True)
    Image.fromarray(a.astype(np.uint8)).save(os.path.join(A, "textures", "gui", "scare_face.png"))


if __name__ == "__main__":
    for n in range(1, 6):
        stage(n)
    scare_face()
    print("mutation overlays and scare face written")
