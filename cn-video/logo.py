from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, random

S = 4  # supersample
W, H = 1080 * S, 1080 * S
FB = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
OUT = (25, 20, 35)
LW = 9 * S


def P(*v):
    return [x * S for x in v]


def mascot(bg=True):
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if bg:
        # wall + couch (blue, like the reference vibe)
        d.rectangle([0, 0, W, H], fill=(95, 190, 200))
        for i in range(0, W, 60 * S):
            d.line([i, 0, i - 200 * S, H], fill=(105, 200, 210), width=14 * S)
        d.rounded_rectangle(P(40, 300, 1040, 1150), 120 * S, fill=(52, 90, 190), outline=OUT, width=LW)
        d.rounded_rectangle(P(-60, 560, 230, 1150), 90 * S, fill=(62, 104, 205), outline=OUT, width=LW)
        d.rounded_rectangle(P(850, 560, 1140, 1150), 90 * S, fill=(62, 104, 205), outline=OUT, width=LW)
        d.rounded_rectangle(P(200, 760, 880, 1150), 60 * S, fill=(58, 98, 198), outline=OUT, width=LW)
    # antennas
    d.line(P(470, 250, 390, 120), fill=OUT, width=LW)
    d.line(P(600, 250, 690, 110), fill=OUT, width=LW)
    d.ellipse(P(370, 100, 410, 140), fill=(240, 80, 60), outline=OUT, width=LW // 2)
    d.ellipse(P(670, 90, 710, 130), fill=(240, 80, 60), outline=OUT, width=LW // 2)
    # legs
    for x in (390, 640):
        d.rounded_rectangle(P(x, 700, x + 55, 900), 25 * S, fill=(235, 120, 45), outline=OUT, width=LW)
        d.ellipse(P(x - 45, 860, x + 100, 960), fill=(250, 245, 235), outline=OUT, width=LW)
    # TV body
    d.rounded_rectangle(P(290, 240, 790, 730), 70 * S, fill=(240, 128, 48), outline=OUT, width=LW)
    d.rounded_rectangle(P(305, 255, 775, 300), 30 * S, fill=(250, 160, 80))
    # screen
    d.rounded_rectangle(P(330, 285, 700, 610), 60 * S, fill=(205, 235, 225), outline=OUT, width=LW)
    d.rounded_rectangle(P(350, 300, 470, 340), 20 * S, fill=(235, 250, 245))
    # knobs
    for y in (330, 420):
        d.ellipse(P(720, y, 765, y + 45), fill=(120, 70, 40), outline=OUT, width=LW // 2)
    for y in (510, 545, 580):
        d.line(P(722, y, 765, y), fill=OUT, width=LW // 2)
    # sleepy eyes (half-lidded)
    for cx in (440, 590):
        d.ellipse(P(cx - 62, 370, cx + 62, 480), fill=(255, 255, 255), outline=OUT, width=LW)
        d.ellipse(P(cx - 22, 425, cx + 18, 470), fill=OUT)
        d.chord(P(cx - 62, 370, cx + 62, 480), 180, 360, fill=(240, 200, 70), outline=OUT, width=LW)
        d.line(P(cx - 66, 425, cx + 66, 425), fill=OUT, width=LW)
    # smug smile
    d.arc(P(455, 470, 575, 560), 15, 165, fill=OUT, width=LW)
    d.line(P(445, 512, 470, 505), fill=OUT, width=LW // 2)
    # arm with remote (left)
    d.line(P(300, 520, 190, 470), fill=OUT, width=40 * S)
    d.line(P(300, 520, 190, 470), fill=(235, 120, 45), width=26 * S)
    rem = Image.new("RGBA", (300 * S, 120 * S), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rem)
    rd.rounded_rectangle([10 * S, 20 * S, 280 * S, 100 * S], 18 * S, fill=(45, 45, 60), outline=OUT, width=LW)
    rd.ellipse([220 * S, 45 * S, 250 * S, 75 * S], fill=(230, 60, 60))
    for i in range(3):
        rd.ellipse([(60 + i * 45) * S, 50 * S, (80 + i * 45) * S, 70 * S], fill=(140, 150, 170))
    rem = rem.rotate(15, expand=True, resample=Image.BICUBIC)
    im.alpha_composite(rem, (40 * S, 360 * S))
    d.ellipse(P(160, 440, 225, 505), fill=(235, 120, 45), outline=OUT, width=LW)
    # popcorn bowl (front)
    random.seed(4)
    for _ in range(70):
        x = random.uniform(470, 830); y = random.uniform(560, 660) + abs(x - 650) * 0.25
        r = random.uniform(22, 34)
        d.ellipse(P(x - r, y - r, x + r, y + r), fill=(255, 252, 238), outline=OUT, width=LW // 2)
        d.arc(P(x - r * .5, y - r * .4, x + r * .3, y + r * .4), 0, 200, fill=(230, 200, 120), width=LW // 2)
    d.chord(P(460, 560, 850, 860), 0, 180, fill=(40, 150, 85), outline=OUT, width=LW)
    d.line(P(480, 760, 830, 760), fill=(120, 210, 190), width=22 * S)
    d.rounded_rectangle(P(560, 840, 750, 880), 15 * S, fill=(40, 150, 85), outline=OUT, width=LW)
    # arm hugging bowl
    d.ellipse(P(800, 640, 870, 710), fill=(235, 120, 45), outline=OUT, width=LW)
    return im


def text_outline(d, xy, txt, font, fill, outline, ow, anchor="mm"):
    d.text(xy, txt, font=font, fill=fill, anchor=anchor, stroke_width=ow, stroke_fill=outline)


def badge():
    """square channel logo"""
    im = mascot(True)
    d = ImageDraw.Draw(im)
    f = ImageFont.truetype(FB, 120 * S)
    band = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    bd = ImageDraw.Draw(band)
    bd.rounded_rectangle(P(60, 900, 1020, 1060), 50 * S, fill=(250, 210, 60), outline=OUT, width=LW)
    im.alpha_composite(band)
    d = ImageDraw.Draw(im)
    text_outline(d, (540 * S, 982 * S), "KUMANDA BENDE", ImageFont.truetype(FB, 100 * S), (240, 80, 50), OUT, 6 * S)
    return im.resize((1080, 1080), Image.LANCZOS)


if __name__ == "__main__":
    badge().convert("RGB").save("logo_kumanda_bende.png")
    m = mascot(False).resize((1080, 1080), Image.LANCZOS)
    m.save("mascot_transparent.png")
    print("ok")
