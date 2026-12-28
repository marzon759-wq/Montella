"""Garou's sounds. Recordings in the public domain (CC0, opengameart.org, same packs as wang_sounds.py) and tones made here.
Each has three takes, so no blow is heard twice in a row, and starts on its contact. No voice of any actor is used: the growls are CC0 creature recordings.
usage: garou_sounds.py <folder with the unpacked CC0 packs> [names]"""
import os, sys, json, subprocess
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
exec(open(os.path.join(HERE, 'wang_sounds.py')).read().split('\nC = {}')[0])
def P(k, *v): return v[k % len(v)]
C = {}
# ---- the body: air, flesh, bone, foot
C['swing'] = lambda k: mix(smp('z:swish-%d' % P(k, 3, 7, 13), .7, P(k, .8, .72, .9)), wind(.6, .22, 420, 4200, .03, .045, sweep=.6), sub(.2, 120, 60, .05))
C['jab'] = lambda k: mix(smp('h:hit_%s' % P(k, '01', '06', '09'), .9, P(k, 1.2, 1.1, .95), cut=.3), smp('a:hit_0%d' % P(k, 4, 3, 2), .6, 1.1), sub(1., 180, 60, .055), wind(.4, .14, 700, 6200, .001, .022), drive=1.7)
C['blow'] = lambda k: mix(smp('h:hit_02', 1., P(k, .8, .74, .86)), smp('h:hit_%s' % P(k, '03', '08', '11'), .7, .9), smp('a:slam_0%d' % P(k, 4, 7, 2), .55, .85), sub(1.3, 150, 38, .13), wind(.45, .36, 220, 4600, .001, .07), room=.28, drive=1.9)
C['bone'] = lambda k: mix(smp('h:hit_03', .8, P(k, .9, .8, 1.)), smp('w:wood_cracking_0%d' % P(k, 1, 2, 4), .6, P(k, 1.25, 1.1, 1.4), cut=.3), smp('w:wood_breaking_0%d' % P(k, 1, 2, 1), .35, 1.2, .015), sub(1., 150, 44, .1), drive=1.8)
C['scrape'] = lambda k: mix(smp('b:stones_0%d' % (k + 1), .7, P(k, 1.1, 1., .9), cut=.4), smp('b:footstep_0%d' % P(k, 1, 2, 1), .5, .8), wind(.5, .3, 900, 6500, .02, .08, sweep=.6), sub(.5, 90, 50, .05))
C['turn'] = lambda k: mix(smp('a:hit_0%d' % P(k, 1, 4, 3), .7, 1.5), smp('z:swish-%d' % P(k, 4, 6, 12), .6, .9), sub(.9, 230, 70, .06), wind(.6, .22, 900, 8200, .001, .04), tone(.16, [740 + 60 * k, 1108], .07), room=.18)
C['strain'] = lambda k: mix(smp('w:wood_squeak_0%d' % P(k, 1, 2, 1), .25, P(k, .45, .4, .5)), smp('w:wood_cracking_0%d' % (k + 1), .5, .7, .1), sub(1., 46, 70, .4, a=.2), wind(.3, .9, 60, 700, .3, .2), room=.3, drive=1.6)
C['heart'] = lambda k: mix(sub(1.4, 78, 38, .09), sub(1.1, 66, 34, .1, at=.17), smp('a:slam_02', .2, .5), room=.35, drive=1.7)
# ---- 90 water
def drops(n, k): return [smp('b:footstep_wet_0%d' % (1 + (i + k) % 3), .22, 1.3 + .22 * i, .03 + i * .045) for i in range(n)]
C['water'] = lambda k: mix(smp('a:splash_0%d' % P(k, 1, 2, 1), .55, P(k, 1.35, 1.2, 1.55), cut=.5), smp('z:swish-%d' % P(k, 9, 7, 10), .7, .7), wind(.55, .4, 300, 3000, .04, .09, sweep=1.7), *drops(3, k), room=.2)
C['tide'] = lambda k: mix(smp('a:splash_0%d' % P(k, 2, 1, 2), .8, P(k, .8, .72, .9)), sub(1.4, 130, 32, .2), smp('h:hit_02', .7, .75), wind(.8, .8, 160, 2400, .003, .18, sweep=.6), *drops(5, k), room=.5, drive=1.6)
# ---- 91 / 92 the hunter and the beast
C['claw'] = lambda k: mix(smp('z:swish-%d' % P(k, 5, 4, 8), .7, P(k, .85, .95, .8)), *[wind(.5, .16, 1500 + 500 * i, 9500, .004, .03, at=i * .022, sweep=.5) for i in range(3)], smp('r:blade_0%d' % (k + 1), .2, .7))
C['rend'] = lambda k: mix(smp('h:hit_%s' % P(k, '06', '01', '12'), .8, .95), smp('a:paper_0%d' % P(k, 3, 4, 1), .6, .7), *[wind(.5, .14, 1200, 8800, .001, .025, at=i * .024) for i in range(3)], smp('r:creature_slime_0%d' % (k + 1), .3, .9, cut=.25), sub(1., 160, 50, .08), drive=1.7)
C['growl'] = lambda k: mix(smp('r:creature_monster_0%d' % (k + 1), .8, P(k, .72, .8, .68)), sub(.8, 60, 38, .3, a=.06), wind(.25, .8, 80, 900, .1, .25), room=.3, drive=1.6)
C['howl'] = lambda k: mix(smp('r:creature_roar_0%d' % (k + 1), 1., P(k, .7, .75, .65)), sub(1.4, 110, 28, .35), wind(.7, 1.1, 90, 2100, .02, .3), smp('h:rock_falling_08', .25, .7, .2), room=.9, drive=2.)
# ---- 93 spiral
def whirl(g, d, lo, hi, rate0, rate1, at=0.):
    a, x = wind(g, d, lo, hi, .08, d / 3); t = np.arange(len(x)) / SR; f = rate0 * (rate1 / rate0) ** (t / d); return a + at, x * (.45 + .55 * np.sin(2 * np.pi * np.cumsum(f) / SR))
C['spin'] = lambda k: mix(whirl(.9, .5, 260, 3800, P(k, 17, 20, 15), P(k, 38, 44, 34)), smp('z:swish-%d' % P(k, 10, 9, 3), .5, .6), sub(.4, 90, 140, .1), room=.2)
C['drill'] = lambda k: mix(smp('h:hit_02', .8, .85), whirl(.9, .7, 380, 5200, 46, 18), sub(1.2, 170, 40, .16), rise(.22, .3, 1400, 240, p=.5), smp('h:rock_hit_01', .3, 1.1), room=.35, drive=1.7)
C['vortex'] = lambda k: mix(whirl(1., 1.7, 70, 1500, 5, 15), sub(1., 42, 58, .9, a=.3), rise(.25, 1.4, 90, 260, p=1.4), choir(.2, 58, 1.7, .4), room=.7, drive=1.5)
# ---- 94 the void that crackles
def zap(n, k, g=.6): r = np.random.default_rng(k * 31 + n); return [wind(g * r.uniform(.4, 1), r.uniform(.02, .06), 1400, 11000, .0005, .012, at=float(r.uniform(0, .034 * n))) for _ in range(n)]
C['spark'] = lambda k: mix(*zap(7, k), rise(.2, .1, 2600, 500, p=.4), sub(.7, 210, 60, .05), room=.2)
C['void'] = lambda k: mix(smp('h:hit_%s' % P(k, '02', '06', '01'), .9, .85), *zap(9, k, .5), smp('h:glass_breaking_0%d' % P(k, 6, 3, 5), .28, .5, cut=.5), sub(1.4, 190, 30, .17), rise(.3, .3, 500, 70, p=.3), room=.5, drive=1.9)
C['afterimage'] = lambda k: mix(wind(.8, .14, 1200, 9000, .001, .025, sweep=.3), rise(.3, .07, 700, 3400), sub(.8, 280, 60, .05), *zap(3, k, .3), room=.24)
# ---- 95 the mountain
C['quake'] = lambda k: mix(sub(1.6, 92, 22, .34), smp('h:rock_breaking_0%d' % (k + 1), .9, P(k, .62, .7, .58)), smp('a:slam_07', .7, .55), smp('h:rock_falling_0%d' % P(k, 1, 4, 6), .5, .7, .16), smp('b:stones_02', .4, .7, .34), wind(.5, .9, 60, 1100, .004, .2), room=.8, drive=2.)
C['hammer'] = lambda k: mix(smp('h:hit_02', 1., P(k, .52, .58, .48)), smp('w:hammer_0%d' % (k + 1), .3, .45), smp('h:rock_hit_01', .7, .7), sub(1.5, 120, 27, .24), wind(.5, .5, 110, 2400, .001, .1), room=.45, drive=2.)
C['tread'] = lambda k: mix(smp('a:slam_02', .8, P(k, .6, .55, .66)), sub(1.3, 74, 30, .13), smp('b:stones_0%d' % (k + 1), .4, .8, .03, cut=.5), room=.3, drive=1.6)
# ---- 96 wings
C['flap'] = lambda k: mix(smp('r:book_0%d' % P(k, 2, 3, 4), .4, .4, cut=.4), wind(1., .42, 60, 1100, .05, .1, sweep=1.7), sub(1.1, 62, 38, .13, a=.03), smp('z:swish-9', .4, P(k, .36, .4, .33)), room=.25, drive=1.5)
C['dive'] = lambda k: mix(rise(.12, .9, 700, 180, p=.7), wind(1., 1., 240, 5200, .3, .24, sweep=.45), sub(.6, 60, 90, .4, a=.2), room=.3)
# ---- 97 what is between the stars
C['star'] = lambda k: mix(smp('h:hit_02', .7, .7), bell(.35, P(k, 587, 659, 523), .5), bell(.2, P(k, 1174, 1318, 1046) * 1.5, .4, at=.03), sub(1.4, 140, 26, .26), wind(.4, .5, 600, 9000, .001, .09), room=.9, size=.08, drive=1.6)
C['gate'] = lambda k: mix(rise(.45, .28, 60, 520, p=.7), rise(.2, .3, 1800, 300, p=.3), whirl(.5, .8, 140, 2600, 9, 24), sub(1.1, 54, 100, .2), choir(.25, P(k, 98, 110, 87), .9, .08), room=.8, size=.07)
C['swell'] = lambda k: mix(choir(.9, P(k, 55, 61.7, 49), 2.4, .9), choir(.35, P(k, 165, 185, 147), 2.2, 1.1), sub(.9, 32, 48, .9, a=.7), whirl(.25, 2.3, 200, 3600, 3, 9), room=1.3, size=.09)
C['ray'] = lambda k: mix(rise(.35, .8, 130, 96, p=1.), whirl(.7, .8, 200, 6800, 60, 54), choir(.5, 73.4, .9, .02), sub(1., 60, 44, .4), smp('f:rocket_01', .3, .7, cut=.8), room=.6, drive=1.8)
C['nova'] = lambda k: mix(smp('f:explosion_01', .9, P(k, .42, .46, .38), fade=1.2), smp('b:thunder_01', .5, .55, .06, cut=3., fade=1.2), sub(1.9, 100, 18, .9), choir(.35, 41, 2.8, .05), bell(.2, 392, 1.6, at=.05), smp('h:glass_falling_02', .25, .5, .4), wind(.6, 2.2, 40, 2600, .004, .5), room=1.5, size=.09, drive=2.1)
NAMES = {'swing': ('Yumruk havayı yarar', 'Fist cuts the air'), 'jab': ('Yumruk isabet eder', 'Fist lands'), 'blow': ('Ağır darbe', 'Heavy blow'), 'bone': ('Kemik sesi', 'Bone cracks'), 'scrape': ('Ayak yere sürtünür', 'Foot scrapes'),
 'turn': ('Darbe saptırılır', 'Blow is turned aside'), 'strain': ('Kaslar gerilir', 'Muscles strain'), 'heart': ('Kalp atışı', 'Heartbeat'), 'water': ('Su akar', 'Water flows'), 'tide': ('Su patlar', 'Water bursts'), 'claw': ('Pençe savrulur', 'Claws swipe'),
 'rend': ('Pençe parçalar', 'Claws rend'), 'growl': ('Hırıltı', 'Growl'), 'howl': ('Kükreme', 'Roar'), 'spin': ('Hava burulur', 'Air twists'), 'drill': ('Burgu darbesi', 'Drilling blow'), 'vortex': ('Girdap', 'Vortex'), 'spark': ('Mor kıvılcım', 'Violet sparks'),
 'void': ('Boşluk darbesi', 'Void blow'), 'afterimage': ('Ardıl görüntü', 'Afterimage'), 'quake': ('Yer yarılır', 'Ground splits'), 'hammer': ('Dağ gibi darbe', 'Mountainous blow'), 'tread': ('Ağır adım', 'Heavy step'), 'flap': ('Kanat çırpılır', 'Wings beat'),
 'dive': ('Dalış', 'Dive'), 'star': ('Yıldız darbesi', 'Starlit blow'), 'gate': ('Geçit açılır', 'Gate opens'), 'swell': ('Kozmik uğultu', 'Cosmic swell'), 'ray': ('Gama ışını', 'Gamma ray'), 'nova': ('Kozmik patlama', 'Cosmic explosion')}
if __name__ == '__main__':
    names = sys.argv[2:] or list(C); js = OUT + 'sounds.json'; txt = open(js, encoding='utf8').read(); s = json.loads(txt); add = {}
    for n in names:
        for k in range(3):
            x = C[n](k); p = subprocess.Popen(['ffmpeg', '-y', '-v', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', '4', OUT + 'sounds/garou_%s%d.ogg' % (n, k + 1)], stdin=subprocess.PIPE)
            p.communicate(x.astype(np.float32).tobytes()); assert p.returncode == 0, n
        print('%-10s %.2fs peak %.0f ms' % (n, len(x) / SR, np.abs(x).argmax() / 44.1)); add['garou_' + n] = {'sounds': ['denji:garou_%s%d' % (n, k + 1) for k in range(3)], 'subtitle': 'subtitles.denji.garou_' + n}
    s.update(add); json.dump(s, open(js, 'w', encoding='utf8'), ensure_ascii=False, indent=1)
    for i, l in enumerate(('tr_tr', 'en_us')):
        f = OUT + 'lang/%s.json' % l; t = open(f, encoding='utf8').read(); new = ''.join(' "subtitles.denji.garou_%s": "%s",\n' % (n, NAMES[n][i]) for n in names if '"subtitles.denji.garou_%s"' % n not in t)
        t = t.replace('{\n', '{\n' + new, 1); json.loads(t); open(f, 'w', encoding='utf8').write(t)
