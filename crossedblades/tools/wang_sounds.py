"""Wang Ling's sounds. Layers: recordings that are in the public domain (CC0, opengameart.org, see SOURCES) and tones made here.
Every sound has its contact at the very first sample, so the server may play it on the tick of the blow.
usage: wang_sounds.py <folder with the unpacked CC0 packs>"""
import sys, os, glob, subprocess, json
import numpy as np
SR = 44100; HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '../src/main/resources/assets/denji/')
SOURCES = '''100 CC0 SFX, 100 CC0 SFX #2, 60 CC0 Sci-Fi SFX, 50 CC0 Sci-Fi SFX, 80 CC0 RPG SFX, 100 CC0 metal and wood SFX, 75 CC0 breaking / falling / hit SFX (rubberduck);
20 Sword Sound Effects (StarNinjas); Swishes Sound Pack (artisticdude)'''
PACK = sys.argv[1]; FILES = {}
for f in glob.glob(PACK + '/x_*/**/*', recursive=True):
    if f.endswith(('.ogg', '.wav')) and '__MACOSX' not in f:
        d = os.path.relpath(f, PACK).split('/')[0]; k = {'x_100-CC0-SFX_0': 'a', 'x_100-CC0-wood-metal-SFX': 'w', 'x_60-sci-fi-sfx_0': 's', 'x_80-CC0-RPG-SFX_0': 'r', 'x_sci-fi-sfx': 'f', 'x_sfx_100_v2': 'b', 'x_sfx_breaking_and_falling': 'h', 'x_swishes': 'z', 'x_sword_-_starninjas_1': 'k', 'x_sword_clash_-_starninjas_0': 'k'}.get(d)
        if k: FILES[k + ':' + os.path.basename(f).rsplit('.', 1)[0].replace('sfx100v2_', '').replace('bfh1_', '')] = f
R = np.random.default_rng(7); CACHE = {}
def raw(n):
    if n not in CACHE:
        b = subprocess.run(['ffmpeg', '-v', 'error', '-i', FILES[n], '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], capture_output=True).stdout; x = np.frombuffer(b, np.float32).astype(float)
        i = np.argmax(np.abs(x) > .06 * np.abs(x).max()); x = x[max(0, i - 60):]; CACHE[n] = x / (np.abs(x).max() + 1e-9)
    return CACHE[n]
def smp(n, g=1., p=1., at=0., cut=None, rev=False, fade=None):
    """a recording: gain, pitch, start in seconds"""
    x = raw(n); x = np.interp(np.arange(0, len(x) - 1, p), np.arange(len(x)), x)
    if cut: x = x[:int(cut * SR)].copy(); m = min(len(x), 900); x[-m:] *= np.linspace(1, 0, m)
    if rev: x = x[::-1]
    if fade: x = x * np.exp(-np.arange(len(x)) / SR / fade)
    return at, x * g
T = lambda d: np.arange(int(d * SR)) / SR
def env(t, a, d): return np.clip(t / max(a, 1e-4), 0, 1) * np.exp(-np.maximum(0, t - a) / d)
def sub(g, f0, f1, d, a=.002, at=0., drive=1.4):
    """a falling drum of the deep: what the chest hears"""
    t = T(d * 4.5); f = f1 + (f0 - f1) * np.exp(-t / (d * .32)); return at, np.tanh(np.sin(2 * np.pi * np.cumsum(f) / SR) * drive) * env(t, a, d) * g
def band(x, lo, hi):
    F = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); return np.fft.irfft(F / (1 + (lo / (f + 1)) ** 4) / (1 + (f / hi) ** 4), len(x))
def wind(g, d, lo, hi, a=.01, dec=None, at=0., sweep=None):
    """air: noise between two pitches; sweep moves the upper one"""
    t = T(d); n = R.standard_normal(len(t)); x = band(n, lo, hi)
    if sweep:
        y = band(n, lo * sweep, hi * sweep); k = np.linspace(0, 1, len(t)); x = x * (1 - k) + y * k
    return at, x / (np.abs(x).max() + 1e-9) * env(t, a, dec or d / 4) * np.clip((d - t) * 30, 0, 1) * g
def rise(g, d, f0, f1, at=0., p=2., rough=0.):
    t = T(d); f = f0 * (f1 / f0) ** ((t / d) ** 1.2); ph = 2 * np.pi * np.cumsum(f) / SR; x = np.sin(ph) + .5 * np.sin(ph * 2.003) + .3 * np.sin(ph * 3.01) + rough * R.standard_normal(len(t)); return at, x * (t / d) ** p * np.clip((d - t) * 60, 0, 1) * g * .5
def tone(g, fs, d, a=.004, at=0., wob=0.):
    t = T(d * 4); x = sum(np.sin(2 * np.pi * f * t * (1) + wob * np.sin(2 * np.pi * 4.7 * t + i)) / (1 + i * .55) * np.exp(-t * i * .5 / d) for i, f in enumerate(fs)); return at, x * env(t, a, d) * g / 2
def bell(g, f, d, at=0.): return tone(g, [f, f * 2.756, f * 5.404, f * 1.503, f * 8.93], d, at=at)
def choir(g, f, d, a, at=0.):
    t = T(d); x = 0
    for m in (1, 1.5, 2, 2.997, .5):
        for k in range(4): x = x + np.sin(2 * np.pi * f * m * (1 + (k - 1.5) * .0028) * t + k * 1.7 + .6 * np.sin(2 * np.pi * (.21 + .07 * k) * t)) / (1 + m)
    return at, x / np.abs(x).max() * np.clip(t / a, 0, 1) ** 1.4 * np.clip((d - t) / (d * .34), 0, 1) * g
def mix(*l, room=0., size=.05, drive=1.):
    n = max(int(a * SR) + len(x) for a, x in l); o = np.zeros(n + int(room * SR * 1.6) + 8)
    for a, x in l: i = int(a * SR); o[i:i + len(x)] += x
    if room:
        t = T(room * 1.5); ir = R.standard_normal(len(t)) * np.exp(-t / (room * .32)); ir = band(ir, 90, 5200); ir /= np.sqrt((ir ** 2).sum()); m = 1 << int(np.ceil(np.log2(len(o) + len(ir)))); w = np.fft.irfft(np.fft.rfft(o, m) * np.fft.rfft(ir, m), m)[:len(o)]; d = int(size * .3 * SR); o[d:] += w[:len(o) - d] * size * 6
    o = np.tanh(o * drive); o /= np.abs(o).max(); k = np.nonzero(np.abs(o) > .0016)[0]; o = o[:k[-1] + 200]; m = min(len(o), 1600); o[-m:] *= np.linspace(1, 0, m); return o * .93

C = {}
# --------------------------------------------------------------- the body
C['flick'] = lambda: mix(smp('a:other_06', .5, 1.5), smp('z:swish-13', .5, .7), sub(.75, 190, 62, .05), wind(.5, .28, 700, 6500, .001, .035), smp('h:hit_05', .5, 1.3), room=.16)
C['tap'] = lambda: mix(smp('h:hit_09', .8, 1.25), sub(.8, 150, 70, .045), wind(.25, .16, 400, 3500, .001, .03), tone(.18, [620, 931], .07), room=.12)
C['hit'] = lambda: mix(smp('h:hit_01', .9, 1.1, cut=.4), smp('a:hit_04', .65), smp('b:hit_01', .6, .9), sub(1., 160, 52, .075), wind(.35, .2, 500, 5000, .001, .03), drive=1.7)
C['hit2'] = lambda: mix(smp('h:hit_06', .9, 1.), smp('a:hit_03', .7, .9), smp('h:hit_12', .5, 1.2), sub(1., 175, 58, .07), wind(.3, .2, 600, 5600, .001, .03), drive=1.7)
C['heavy'] = lambda: mix(smp('h:hit_02', 1., .72), smp('a:slam_07', .7, .8), smp('f:explosion_02', .4, .8, fade=.25), sub(1.3, 140, 34, .17), wind(.45, .5, 150, 3600, .002, .1), smp('h:rock_hit_01', .4, .8), room=.5, drive=1.9)
C['sky'] = lambda: mix(smp('f:explosion_01', .8, .55, fade=.8), smp('h:hit_02', 1., .5), smp('h:rock_breaking_01', .6, .6), smp('h:falling_04', .4, .7, .18), smp('b:thunder_01', .55, .8, .05, cut=3.4, fade=1.1), sub(1.7, 120, 24, .42), sub(.8, 60, 28, .6, at=.09), wind(.5, 1.6, 60, 2400, .003, .35), room=1.5, size=.09, drive=2.1)
C['whoosh'] = lambda: mix(smp('z:swish-7', .8, .62), wind(.7, .3, 350, 3400, .05, .06, sweep=.6), sub(.25, 110, 60, .06))
C['gust'] = lambda: mix(smp('z:swish-9', .8, .42), smp('b:air_03', .5, .7), wind(.9, .55, 120, 1900, .08, .12, sweep=.5), sub(.5, 90, 42, .12), room=.3)
C['step'] = lambda: mix(wind(.7, .32, 250, 2600, .006, .05, sweep=1.7), sub(.6, 80, 170, .05), smp('b:footstep_01', .2, 1.1), room=.18)
C['blink'] = lambda: mix(smp('z:swish-4', .5, .55), wind(.6, .22, 900, 9000, .001, .04, sweep=.35), sub(.9, 260, 48, .07), rise(.35, .09, 500, 2600), smp('s:sfx_10a', .16, .6), room=.3, size=.04)
C['appear'] = lambda: mix(sub(.9, 60, 150, .08), wind(.7, .26, 300, 4200, .001, .05), bell(.12, 1480, .12), smp('h:hit_10', .4, .7), room=.26)
C['dodge'] = lambda: mix(smp('z:swish-3', .7, .8), wind(.6, .2, 500, 4600, .03, .04, sweep=.6))
C['stop'] = lambda: mix(sub(1.2, 210, 40, .14), bell(.34, 392, .34), bell(.2, 1175, .2), wind(.5, .4, 200, 5200, .001, .07), smp('h:hit_05', .6, .8), room=.7, size=.07, drive=1.5)
C['reflect'] = lambda: mix(bell(.5, 660, .3), bell(.3, 990, .24), rise(.3, .16, 300, 2400), smp('k:sword_clash.4', .4, 1.2, cut=.5), sub(.9, 180, 50, .1, at=.12), wind(.6, .4, 400, 6400, .12, .07), room=.5)
C['palm'] = lambda: mix(sub(1.4, 130, 30, .22), smp('f:explosion_02', .5, .7, fade=.3), wind(1., .8, 90, 2600, .003, .16, sweep=.5), smp('b:air_02', .5, .7), smp('h:hit_02', .5, .7), room=.7, drive=1.8)
C['press'] = lambda: mix(sub(1.2, 58, 27, .6, a=.05), choir(.35, 55, 1.7, .12), wind(.4, 1.5, 40, 500, .1, .4), smp('h:rock_falling_02', .25, .7, .2), room=.9, drive=1.6)
C['stomp'] = lambda: mix(sub(1.4, 105, 28, .24), smp('h:rock_breaking_02', .8, .7), smp('a:slam_02', .7, .7), smp('h:rock_falling_03', .5, .8, .12), wind(.35, .6, 100, 1600, .002, .12), room=.6, drive=1.8)
C['fissure'] = lambda: mix(smp('h:rock_breaking_01', .9, .75), smp('h:rock_breaking_03', .6, .9, .16), smp('h:rock_falling_09', .5, .8, .3), smp('b:stones_02', .5, .8, .42), sub(1.1, 90, 26, .34), room=.6, drive=1.6)
# --------------------------------------------------------------- charms and seals
C['charm'] = lambda: mix(smp('a:paper_03', .7, 1.3), smp('z:swish-6', .5, .9), smp('h:hit_09', .4, 1.5), bell(.16, 880, .12), sub(.4, 140, 80, .04), room=.16)
C['seal'] = lambda: mix(smp('a:gong_01', .7, .62), bell(.4, 196, .6), sub(1.1, 96, 38, .25), smp('a:paper_01', .3, 1.1), choir(.22, 98, 1.2, .06), room=.8, size=.07)
C['chain'] = lambda: mix(smp('r:chain_03', .8, .9), smp('r:chain_01', .5, 1.2, .08), smp('w:metal_hit_02', .5, .8, .26), sub(.6, 100, 50, .1, at=.26), room=.35)
C['crack'] = lambda: mix(smp('h:glass_breaking_06', .55, .62), smp('h:rock_breaking_03', .5, 1.2), smp('w:wood_cracking_03', .5, .7), bell(.2, 1244, .3), sub(.9, 120, 36, .16), room=.6)
C['detonate'] = lambda: mix(sub(1.2, 150, 34, .16), smp('f:explosion_02', .7, 1.1, fade=.24), smp('a:paper_04', .4, 1.4), bell(.24, 740, .2), wind(.5, .4, 300, 5200, .001, .08), room=.4, drive=1.7)
# --------------------------------------------------------------- the wooden sword, the flying swords
C['wood'] = lambda: mix(smp('z:swish-8', .8, .7), wind(.6, .24, 600, 5200, .03, .05, sweep=.6), smp('w:wood_hit_09', .26, .8), bell(.14, 1318, .16), room=.22)
C['woodhit'] = lambda: mix(smp('w:wood_hit_03', .7, .8), smp('b:wood_hit_02', .5, .7), smp('h:hit_06', .6, 1.1), bell(.26, 987, .22), sub(.9, 170, 54, .08), room=.28, drive=1.5)
C['draw'] = lambda: mix(smp('w:wood_squeak_01', .2, 1.5), smp('r:blade_01', .5, .8), rise(.25, .2, 700, 3300), bell(.36, 1568, .5, at=.1), wind(.5, .4, 800, 8000, .1, .08), room=.6, size=.06)
C['sheath'] = lambda: mix(smp('w:wood_close_01', .7, 1.3), smp('w:lock_open_01', .3, 1.5, cut=.16), bell(.3, 2093, .5), sub(.7, 90, 50, .09), room=.8, size=.08)
C['fly'] = lambda: mix(smp('k:sword.6', .4, 1.2), smp('z:swish-10', .6, .6), wind(.8, .45, 700, 7000, .02, .09, sweep=.5), bell(.2, 1760, .24), room=.24)
C['steel'] = lambda: mix(smp('k:sword.4', .7, 1.05), smp('z:swish-5', .5, .8), bell(.2, 1396, .22), wind(.4, .22, 900, 8000, .02, .04), room=.2)
C['steelhit'] = lambda: mix(smp('k:sword_clash.5', .5, 1.15, cut=.45), smp('h:hit_12', .7, 1.), sub(.9, 170, 56, .08), wind(.35, .2, 700, 7000, .001, .03), room=.22, drive=1.5)
C['swords'] = lambda: mix(*[smp('k:sword.%d' % (1 + i % 9), .3, .9 + .07 * (i % 5), i * .06, cut=.5) for i in range(13)], wind(.6, 1.5, 500, 6000, .4, .4), bell(.2, 1174, .7, at=.1), sub(.6, 80, 40, .4), room=.9)
C['rain'] = lambda: mix(*[smp('k:sword_clash.%d' % (1 + i % 9), .22, .9 + .1 * (i % 4), i * .083, cut=.35) for i in range(14)], *[smp('h:hit_09', .5, .7, i * .1) for i in range(12)], *[sub(.55, 120, 45, .07, at=i * .1) for i in range(12)], wind(.5, 1.6, 300, 5000, .1, .7), room=.7)
C['blaze'] = lambda: mix(smp('r:spell_fire_03', .8, .85), wind(.6, .9, 120, 2200, .03, .22), sub(.9, 110, 40, .16), smp('z:swish-9', .5, .45), room=.35)
# --------------------------------------------------------------- without the seal
C['roar'] = lambda: mix(sub(1.5, 100, 25, .5), smp('b:thunder_01', .5, .65, cut=2.6, fade=.9), smp('r:spell_fire_05', .4, .6), wind(.8, 1.6, 50, 1500, .05, .4), choir(.3, 49, 1.8, .05), room=1., drive=2.)
C['thunder'] = lambda: mix(smp('b:thunder_01', .8, 1.5, cut=1.4, fade=.4), smp('a:noise_01', .4, 1.4, cut=.12), sub(1.2, 160, 32, .16), wind(.6, .5, 900, 9000, .001, .05), room=.6, drive=1.8)
C['bones'] = lambda: mix(smp('h:hit_03', .9, .85), smp('w:wood_breaking_01', .35, .8), smp('a:slam_04', .6, .9), sub(1.2, 150, 40, .12), smp('h:hit_08', .6, .8, .03), drive=2.)
# --------------------------------------------------------------- weight, time, space
C['gravity'] = lambda: mix(sub(1.4, 95, 19, .7, a=.03), rise(.25, .5, 220, 40, p=.2), wind(.35, 1.2, 40, 700, .06, .3), room=.8, drive=1.8)
C['lift'] = lambda: mix(rise(.8, .7, 38, 120, p=.9), wind(.4, .9, 90, 1300, .35, .2, sweep=1.8), smp('h:rock_falling_08', .3, .6), choir(.25, 82, 1.1, .3), room=.6)
C['tick'] = lambda: mix(smp('a:tools_01', .5, 1.6, cut=.07), bell(.6, 1046, .32), sub(.8, 92, 45, .1), room=.7, size=.08)
C['halt'] = lambda: mix(rise(.5, .28, 2400, 60, p=.1), sub(1.4, 130, 22, .5, at=.2), bell(.45, 262, 1., at=.2), bell(.25, 523, .8, at=.21), smp('a:gong_02', .4, .5, .2), wind(.4, 1.1, 80, 3000, .02, .22, at=.18, sweep=.2), room=1.4, size=.09, drive=1.4)
C['resume'] = lambda: mix(rise(.5, .22, 60, 2200, p=1.6), sub(1.5, 170, 26, .3, at=.2), smp('h:glass_breaking_03', .5, .7, .2), wind(.7, .8, 120, 5200, .002, .14, at=.2), smp('f:explosion_02', .5, .8, .2, fade=.3), room=.9, drive=1.8)
C['rewind'] = lambda: mix(smp('a:gong_01', .7, .9, rev=True), rise(.4, .9, 180, 1500, p=1.2), smp('s:sfx_16a', .2, 1.6, cut=.9, rev=True), wind(.4, 1., 300, 5000, .8, .06, sweep=1.4), *[smp('a:tools_01', .3, 1.7, .1 + i * .11, cut=.06) for i in range(7)], room=.7)
C['cutspace'] = lambda: mix(smp('k:sword.7', .5, .7), bell(.4, 1864, .5), rise(.3, .1, 3200, 500, p=.3), sub(1.1, 210, 34, .13), smp('h:glass_hit_02', .5, .8), wind(.4, .4, 1500, 11000, .001, .06), room=.7, size=.07)
C['shatter'] = lambda: mix(smp('h:glass_breaking_01', .7, .5), smp('h:glass_breaking_06', .6, .42, .05), smp('b:glass_02', .4, .6, .1), smp('h:glass_falling_02', .4, .6, .32), sub(1.5, 140, 23, .4), choir(.2, 65, 1.6, .02), smp('f:explosion_01', .5, .6, fade=.6), room=1.2, size=.08, drive=1.7)
C['portal'] = lambda: mix(rise(.4, .32, 90, 700, p=.8), smp('s:sfx_16b', .16, .5, cut=.8), wind(.7, .7, 150, 2600, .16, .14, sweep=1.6), sub(.8, 60, 120, .16), room=.6)
C['hole'] = lambda: mix(sub(1.4, 50, 20, 1., a=.15), rise(.4, 1.2, 420, 50, p=.3), wind(.7, 1.9, 60, 1500, .7, .4, sweep=.3), choir(.3, 41, 2., .3), room=1., drive=1.8)
C['dao'] = lambda: mix(choir(1., 73.4, 3.6, .5), choir(.5, 146.8, 3.2, .9, at=.2), bell(.5, 220, 1.4), bell(.24, 440, 1., at=.5), smp('a:gong_01', .5, .42), sub(.9, 70, 30, .8), room=1.6, size=.09)
C['charge'] = lambda: mix(rise(.7, .9, 48, 190, p=1.1), wind(.6, 1., 160, 3600, .85, .05, sweep=1.8), choir(.35, 98, 1., .7), smp('b:stones_01', .2, .6, .3), room=.4)
# --------------------------------------------------------------- transformations: long, with an air of their own
def rite(f, *more): return lambda: mix(choir(.6, f, 3.1, .7), sub(.8, 40, 58, 1., a=.8), wind(.4, 3., 60, 1500, 1.4, .8, sweep=2.), *more, room=1.2, size=.08, drive=1.5)
C['rite0'] = lambda: mix(rise(.4, 1., 900, 110, p=.4), wind(.7, 1.5, 120, 2600, .3, .4, sweep=.3), smp('a:gong_02', .5, .55, .9), sub(1., 90, 34, .3, at=1.), bell(.4, 262, 1.2, at=1.), room=1., size=.08)
C['rite1'] = rite(61.7, smp('h:glass_hit_01', .4, .6, .3), smp('h:glass_breaking_02', .5, .55, .75), smp('w:wood_cracking_03', .4, .6, 1.), smp('h:glass_breaking_03', .8, .5, 1.45), smp('a:paper_04', .6, .7, 1.45), sub(1.4, 130, 28, .4, at=1.45), smp('r:chain_03', .5, .8, 1.5))
C['rite2'] = rite(98, smp('b:wood_03', .5, .6, .3), smp('w:wood_squeak_02', .3, .8, .8), bell(.6, 1318, 1., at=1.35), bell(.3, 1975, .8, at=1.4), smp('k:sword.10', .5, .8, 1.35), sub(1.1, 150, 44, .24, at=1.35), wind(.7, .7, 700, 8000, .002, .14, at=1.35))
C['rite3'] = rite(43.7, smp('b:thunder_01', .7, .9, .2, cut=2.6, fade=1.), smp('h:rock_breaking_01', .6, .6, .7), smp('h:glass_breaking_01', .8, .42, 1.5), smp('f:explosion_01', .9, .5, 1.5, fade=.8), sub(1.9, 120, 21, .6, at=1.5), wind(1., 1.4, 60, 2400, .002, .34, at=1.5))
C['rite4'] = rite(82.4, *[smp('k:sword.%d' % (1 + i % 9), .3, .85 + .06 * i, .5 + i * .09, cut=.6) for i in range(11)], smp('r:spell_fire_03', .7, .7, 1.3), sub(1.4, 130, 30, .4, at=1.5), smp('k:sword_clash.6', .6, .6, 1.5))
C['rite5'] = rite(73.4, bell(.4, 220, 1.3, at=.2), bell(.4, 330, 1.3, at=.7), bell(.4, 440, 1.3, at=1.2), choir(.7, 146.8, 1.9, .5, at=1.5), smp('h:glass_breaking_06', .5, .4, 1.7), sub(1.7, 110, 20, .7, at=1.7), smp('a:gong_01', .7, .4, 1.7))

if __name__ == '__main__':
    names = sys.argv[2:] or list(C); js = OUT + 'sounds.json'; s = json.load(open(js)); ps = []
    for n in names:
        x = C[n](); p = subprocess.Popen(['ffmpeg', '-y', '-v', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', '4', OUT + 'sounds/wang_%s.ogg' % n], stdin=subprocess.PIPE)
        p.communicate(x.astype(np.float32).tobytes()); assert p.returncode == 0, n
        s['wang_' + n] = {'sounds': ['denji:wang_' + n], 'subtitle': 'subtitles.denji.wang_' + n}
        lo = np.abs(np.fft.rfft(x)) ** 2; f = np.fft.rfftfreq(len(x), 1 / SR); print('%-10s %.2fs  peak at %.0f ms  below 120 Hz %.0f%%' % (n, len(x) / SR, np.abs(x).argmax() / 44.1, 100 * lo[f < 120].sum() / lo.sum()))
    json.dump(s, open(js, 'w'), ensure_ascii=False, indent=1)
