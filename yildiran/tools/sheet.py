"""python3 sheet.py out.png name[:anim@t[:yaw]] ... : a contact sheet, rendered in parallel"""
import sys, json, os
from multiprocessing import Pool
from PIL import Image
import preview as P
P.BRIGHT = 1.5; P.FOG0 = 5000
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/yildiran')
def one(spec):
    p = spec.split(':'); n = p[0]; an = p[1] if len(p) > 1 else ''; yaw = float(p[2]) if len(p) > 2 else 30
    geo = json.load(open(f'{A}/geo/{n}.geo.json')); a = None; t = 0
    if an:
        nm, t = an.split('@'); f = 'biped' if n in ('kaan', 'yildiran') else n
        a = P.Anim(json.load(open(f'{A}/animations/{f}.animation.json')), nm); t = float(t)
    big = n == 'boiler_giant'; fp = n.endswith('_fp')
    return P.render(P.build_quads(geo, a, t), Image.open(f'{A}/textures/entity/{n}.png'), 360, yaw, 10, 170 if big else 85, (0, 28 if big else 18, 0), bg=(60, 66, 84))
if __name__ == '__main__':
    with Pool(4) as pool: ims = pool.map(one, sys.argv[2:])
    c = min(5, len(ims)); r = -(-len(ims) // c); s = Image.new('RGB', (c * 360, r * 360))
    for i, im in enumerate(ims): s.paste(im, (i % c * 360, i // c * 360))
    s.save(sys.argv[1])
