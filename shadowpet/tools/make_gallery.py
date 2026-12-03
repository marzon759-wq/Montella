#!/usr/bin/env python3
"""Builds the CurseForge gallery: in-game promo shots with a caption band (title + one line).

usage: make_gallery.py <screenshots dir> <output dir>
"""
import sys, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

SRC, OUT = sys.argv[1], sys.argv[2]
os.makedirs(OUT, exist_ok=True)
BOLD = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
REG = '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'

# (shot, output name, title, line)
SHOTS = [
    ('promo_01_together', '01_your_shadow', 'Your shadow stands up beside you',
     'One living shadow for every player. It follows you in its own way.'),
    ('promo_02_stages', '02_three_stages', 'Three stages: Basic, Awakened, Ancient',
     'It grows the longer you travel together, and gets brighter eyes, markings, an aura, then gold runes.'),
    ('promo_03_personalities', '03_personalities', 'Four personalities',
     'Curious, Protective, Playful or Mysterious: each one moves, reacts and glows differently.'),
    ('promo_04_scout_running', '04_shadow_scout', 'Shadow Scout',
     'Send it ahead: it runs the way you are looking and has a look round.'),
    ('promo_05_scout_report', '05_scout_report', 'The scout report',
     'It comes back and tells you what is out there, and marks the best find for you.'),
    ('promo_06_item_finder', '06_item_finder', 'Item Finder',
     'It points at valuable items on the ground. It never picks anything up or duplicates it.'),
    ('promo_07_warning', '07_warning_system', 'Warning System',
     'Something creeping up behind you? Your shadow tells you where it is and how far.'),
    ('promo_08_grip', '08_shadow_grip', 'Protect mode: Shadow Grip',
     'A mob that attacks you is slowed by shadow. Your shadow never deals damage itself.'),
    ('promo_09_mark', '09_shadow_mark', 'Shadow Mark',
     'It marks the block you look at with a column of light only you can see.'),
    ('promo_10_ancient_night', '10_ancient_shadow', 'The Ancient Shadow',
     'Gold runes, floating shards, and it can pull you out of mortal danger.'),
    ('promo_11_levitate', '11_ancient_powers', 'Old as the first night',
     'Ancient shadows float, glow and keep their marks twice as long.'),
    ('promo_12_split', '12_mysterious', 'Mysterious ways',
     'It splits into after-images, turns its head too far, sinks into the ground and rises again.'),
    ('promo_13_sunset', '13_companion', 'A companion, not a weapon',
     'It sits with you, waves at you and waits by your bed. It cannot die and never attacks on its own.'),
    ('promo_14_menu', '14_menu', 'Right-click it, or press G',
     'Follow, Stay, Protect, Scout, Mark, Vanish. Every cooldown at a glance.'),
]


def wrap(draw, text, font, width):
    words, lines, cur = text.split(), [], ''
    for w in words:
        t = (cur + ' ' + w).strip()
        if draw.textlength(t, font=font) <= width: cur = t
        else: lines.append(cur); cur = w
    if cur: lines.append(cur)
    return lines


def caption(img, title, line):
    W, H = img.size
    k = W / 1920
    ft, fl, ftag = ImageFont.truetype(BOLD, int(58 * k)), ImageFont.truetype(REG, int(34 * k)), ImageFont.truetype(BOLD, int(26 * k))
    d0 = ImageDraw.Draw(img)
    lines = wrap(d0, line, fl, W - int(160 * k))
    band = int((150 + 44 * len(lines)) * k)
    # dark gradient at the bottom
    grad = Image.new('L', (1, band))
    for y in range(band): grad.putpixel((0, y), int(235 * min(1, (y / band) * 1.6) ** 1.2))
    shade = Image.new('RGB', (W, band), (8, 6, 14))
    img.paste(shade, (0, H - band), grad.resize((W, band)))
    d = ImageDraw.Draw(img)
    x = int(80 * k)
    y = H - band + int(58 * k)
    d.rectangle((x - int(26 * k), y + int(8 * k), x - int(18 * k), y + int(62 * k)), fill=(170, 110, 255))
    d.text((x, y), title, font=ft, fill=(255, 255, 255))
    y += int(78 * k)
    for ln in lines:
        d.text((x, y), ln, font=fl, fill=(210, 205, 225)); y += int(44 * k)
    # small tag, top left
    tag = 'SHADOW PET'
    tw = d.textlength(tag, font=ftag)
    pad = int(14 * k)
    box = Image.new('RGBA', (int(tw + 2 * pad), int(26 * k + 2 * pad)), (10, 8, 18, 170))
    img.paste(box, (int(30 * k), int(30 * k)), box)
    d.text((int(30 * k) + pad, int(30 * k) + pad - int(3 * k)), tag, font=ftag, fill=(200, 170, 255))
    return img


for shot, name, title, line in SHOTS:
    p = os.path.join(SRC, 'sp_' + shot + '.png')
    if not os.path.exists(p):
        print('missing', p); continue
    img = Image.open(p).convert('RGB')
    caption(img, title, line).save(os.path.join(OUT, name + '.png'), optimize=True)
    print('ok', name)
