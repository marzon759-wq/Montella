"""Store pictures for CurseForge and MCPEDL (publish/), in English, drawn from the game's own textures.
Run after build.sh and preview.py."""
import os
import shutil

from PIL import Image, ImageDraw, ImageFont

from preview import (DST, FONT_B, FONT_R, ROOT, STRINGS, TIER_COLS, TIER_NAMES, background, glow_text, halo,
                     iso_die, outcome_tiers, put_die, strip)

OUT = os.path.join(ROOT, "publish")
EN = "en"


def t(key):
    return strip(STRINGS[key][EN])


def wrap(d, text, font, width):
    lines, cur = [], ""
    for w in text.split():
        if cur and d.textlength(cur + " " + w, font=font) > width:
            lines.append(cur)
            cur = w
        else:
            cur = (cur + " " + w).strip()
    lines.append(cur)
    return lines


def badge_row(img, y, labels, size=30):
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT_B, size)
    pad, gap = 28, 26
    widths = [d.textlength(s, font=f) + pad * 2 for s in labels]
    x = (img.width - sum(widths) - gap * (len(labels) - 1)) / 2
    for s, w in zip(labels, widths):
        d.rounded_rectangle([x, y, x + w, y + size + 30], 30, fill=(24, 8, 34, 230), outline=(200, 120, 255), width=3)
        d.text((x + w / 2, y + (size + 30) / 2), s, font=f, fill=(245, 230, 255), anchor="mm")
        x += w + gap


def cover():
    W, H = 1920, 1080
    img = background(W, H)
    halo(img, 470, 600, 220, (150, 60, 220, 100))
    halo(img, 960, 620, 260, (255, 60, 80, 80))
    halo(img, 1450, 600, 220, (255, 200, 60, 100))
    put_die(img, iso_die("black", 1, 220), 470, 610)
    put_die(img, iso_die("cursed", 13, 260), 960, 620)
    put_die(img, iso_die("golden", 20, 220), 1450, 610)
    glow_text(img, (W / 2, 150), "CURSED DICE", 150, (240, 210, 255), (170, 60, 255, 210), stroke=6)
    glow_text(img, (W / 2, 275), "1 is a curse.  20 is a miracle.", 54, (255, 235, 200), (0, 0, 0, 0), stroke=3)
    badge_row(img, 930, ["60 OUTCOMES", "3 DICE", "7 LANGUAGES", "NO EXPERIMENTS"])
    return img.convert("RGB")


def logo():
    S = 512
    img = background(S, S)
    halo(img, S / 2, S / 2 - 10, 190, (255, 80, 120, 110))
    put_die(img, iso_die("cursed", 20, 210), S / 2, S / 2 - 10)
    return img.convert("RGB")


def how_it_works():
    W, H = 1920, 1080
    img = background(W, H, (40, 14, 58), (8, 4, 14))
    glow_text(img, (W / 2, 110), "EVERY NUMBER OPENS A POOL", 76, (240, 210, 255), (170, 60, 255, 200))
    d = ImageDraw.Draw(img)
    f_sub = ImageFont.truetype(FONT_R, 34)
    d.text((W / 2, 200), "The same number can do something different every time you throw.", font=f_sub,
           fill=(225, 215, 235), anchor="mm")
    ranges = [("fail", 1, 1), ("bad", 2, 8), ("odd", 9, 12), ("good", 13, 16), ("great", 17, 19), ("crit", 20, 20)]
    items = outcome_tiers()
    tile, gap = 80, 8
    x0 = (W - (20 * tile + 19 * gap)) / 2
    y0 = 300
    fn = ImageFont.truetype(FONT_B, 40)
    for tier, a, b in ranges:
        c = TIER_COLS[tier]
        for n in range(a, b + 1):
            x = x0 + (n - 1) * (tile + gap)
            d.rounded_rectangle([x, y0, x + tile, y0 + tile], 14, fill=tuple(int(v * 0.35) for v in c), outline=c, width=4)
            d.text((x + tile / 2, y0 + tile / 2), str(n), font=fn, fill=(255, 255, 255), anchor="mm",
                   stroke_width=2, stroke_fill=(20, 6, 26))
    # one card per pool under its numbers
    fh = ImageFont.truetype(FONT_B, 30)
    fc = ImageFont.truetype(FONT_B, 24)
    fe = ImageFont.truetype(FONT_R, 22)
    cw, cg = 290, 16
    cx0 = (W - (6 * cw + 5 * cg)) / 2
    for i, (tier, a, b) in enumerate(ranges):
        c = TIER_COLS[tier]
        ids = [o for o, tt in items if tt == tier]
        x = cx0 + i * (cw + cg)
        mid_tiles = x0 + ((a + b) / 2 - 1) * (tile + gap) + tile / 2
        d.line([mid_tiles, y0 + tile + 8, x + cw / 2, 470], fill=c, width=3)
        d.rounded_rectangle([x, 470, x + cw, 1010], 18, fill=(20, 8, 28, 220), outline=c, width=3)
        name = t(TIER_NAMES[tier]).split(" (")[0]
        for k, line in enumerate(wrap(d, name, fh, cw - 30)):
            d.text((x + cw / 2, 515 + k * 36), line, font=fh, fill=c, anchor="mm")
        d.text((x + cw / 2, 570), f"{a}" if a == b else f"{a}-{b}", font=fc, fill=(235, 225, 245), anchor="mm")
        d.text((x + cw / 2, 606), f"{len(ids)} outcomes", font=fc, fill=(235, 225, 245), anchor="mm")
        y = 660
        for oid in ids[:6]:
            d.text((x + 22, y), "• " + t(f"zar.o.{oid}.name"), font=fe, fill=(220, 210, 232))
            y += 34
        if len(ids) > 6:
            d.text((x + 22, y), f"…and {len(ids) - 6} more", font=fe, fill=(170, 160, 185))
    return img.convert("RGB")


HIGHLIGHTS = ["shadow", "cage", "thief", "reroll", "lucky", "flight"]


def highlights():
    W, H = 1920, 1080
    img = background(W, H, (36, 12, 52), (8, 4, 14))
    glow_text(img, (W / 2, 110), "SOME OF THE 60 OUTCOMES", 76, (240, 210, 255), (170, 60, 255, 200))
    tiers = dict(outcome_tiers())
    d = ImageDraw.Draw(img)
    fh = ImageFont.truetype(FONT_B, 44)
    ft = ImageFont.truetype(FONT_B, 24)
    fd = ImageFont.truetype(FONT_R, 30)
    cw, ch, gx, gy = 560, 360, 40, 40
    x0 = (W - (3 * cw + 2 * gx)) / 2
    for i, oid in enumerate(HIGHLIGHTS):
        tier = tiers[oid]
        c = TIER_COLS[tier]
        x = x0 + (i % 3) * (cw + gx)
        y = 220 + (i // 3) * (ch + gy)
        d.rounded_rectangle([x, y, x + cw, y + ch], 22, fill=(20, 8, 28, 225), outline=c, width=4)
        d.text((x + 34, y + 30), t(TIER_NAMES[tier]).upper(), font=ft, fill=c)
        d.text((x + 34, y + 70), t(f"zar.o.{oid}.name"), font=fh, fill=(255, 255, 255))
        for k, line in enumerate(wrap(d, t(f"zar.o.{oid}.desc"), fd, cw - 68)):
            d.text((x + 34, y + 150 + k * 42), line, font=fd, fill=(225, 215, 235))
    return img.convert("RGB")


def main():
    os.makedirs(OUT, exist_ok=True)
    logo().save(os.path.join(OUT, "logo_512.png"))
    cover().save(os.path.join(OUT, "cover_1920x1080.png"))
    how_it_works().save(os.path.join(OUT, "gallery_1_how_it_works.png"))
    highlights().save(os.path.join(OUT, "gallery_2_highlights.png"))
    shutil.copy(os.path.join(DST, "sonuclar_en.png"), os.path.join(OUT, "gallery_3_all_outcomes.png"))
    shutil.copy(os.path.join(DST, "zarlar_en.png"), os.path.join(OUT, "gallery_4_dice.png"))
    print(sorted(os.listdir(OUT)))


if __name__ == "__main__":
    main()
