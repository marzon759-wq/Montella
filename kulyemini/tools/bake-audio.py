#!/usr/bin/env python3
"""OpenGameArt CC0 kayıtlarını keser, katmanlar ve dengeler: bake-audio.py <kaynak klasörü>"""
import sys, subprocess, os
from concurrent.futures import ThreadPoolExecutor
S = os.path.abspath(sys.argv[1]); O = os.path.abspath('www/assets/audio'); X = S + '/sfx/x/'; F = S + '/sfx/'
Y = X + 'yell/yelling sounds/'; R = X + 'rpg80/'; C = X + 'cre80/'; I = X + 'impact/impact.%d.ogg'; K = X + 'clash/sword_clash - StarNinjas/'
K = next((os.path.join(d, '') for d, _, f in os.walk(X + 'clash') if 'sword_clash.1.ogg' in f and 'MACOSX' not in d))
W = X + 'sword/sword - StarNinjas/sword.%d.ogg'; P = X + 'rpgpack/RPG Sound Pack/'; V = X + 'voice/RPG Voice Starter Pack/Type 1/'; H = X + 'sfx100/sfx100v2_'; G = X + 'scifi/'; B = X + 'bones/'
def run(name, layers, post='', q=4, rate=44100, ch=1):
    """layers: (dosya, süzgeç, gecikme_ms)"""
    a = ['ffmpeg', '-v', 'error', '-y']
    for l in layers: a += ['-i', l[0]]
    fc = ''.join(f"[{i}:a]aresample={rate},aformat=channel_layouts={'mono' if ch==1 else 'stereo'}{',' + l[1] if l[1] else ''},adelay={l[2]}:all=1[a{i}];" for i, l in enumerate(layers))
    fc += ''.join(f'[a{i}]' for i in range(len(layers))) + f'amix=inputs={len(layers)}:normalize=0:duration=longest' + (',' + post if post else '') + '[o]'
    r = subprocess.run(a + ['-filter_complex', fc, '-map', '[o]', '-map_metadata', '-1', '-c:a', 'libvorbis', '-q:a', str(q), f'{O}/{name}.ogg'], capture_output=True, text=True)
    if r.returncode: print('HATA', name, r.stderr[-300:])
LIM = 'alimiter=limit=0.9'; J = []
def j(*a, **k): J.append((a, k))
def pitch(f): return f'asetrate={int(44100*f)},aresample=44100'
REV = 'aecho=0.8:0.6:60|110|190:0.35|0.25|0.15'
for i in range(1, 5): j(f'swing{i}', [(W % [3, 4, 6, 7][i-1], 'volume=0.6', 0), (X + f'swishes/swishes/swish-{[3,5,8,11][i-1]}.wav', 'volume=0.5', 0)], LIM)
for i in range(1, 5): j(f'hit{i}', [(I % [1, 3, 6, 9][i-1], 'volume=1.1', 0), (H + 'hit_01.ogg', pitch(.8) + ',volume=1.3', 0), (B + f'{i}.ogg', 'volume=1.4', 20)], LIM)
for i in range(1, 4): j(f'heavy{i}', [(I % [4, 5, 10][i-1], pitch(.75) + ',volume=1.2', 0), (H + 'wood_hit_01.ogg', pitch(.6) + ',volume=1.6', 0), (F + 'expl.wav', 'lowpass=900,volume=0.5', 0)], LIM)
for i in range(1, 4): j(f'clash{i}', [(K + f'sword_clash.{[2,5,8][i-1]}.ogg', 'volume=1', 0), (I % [2, 7, 8][i-1], 'volume=0.6', 0)], LIM)
for i in range(1, 4): j(f'bones{i}', [(B + f'{i}.ogg', 'volume=1.5', 0), (B + f'{i+3}.ogg', 'volume=1.4', 70), (B + f'{i+5}.ogg', 'volume=1.2', 150), (B + f'{(i+7)%10}.ogg', 'volume=1', 260)], REV + ',' + LIM)
j('flame', [(R + 'spell_fire_06.ogg', 'volume=9', 0), (F + 'm1.ogg', 'volume=0.8', 0), (G + 'explosion_02.ogg', 'volume=1.4,lowpass=2500', 60)], LIM)
j('flame2', [(R + 'spell_fire_03.ogg', 'volume=12', 0), (F + 'chunky.mp3', 'volume=0.5', 80)], LIM)
j('boom', [(F + 'chunky.mp3', 'volume=0.9', 0), (F + 'expl.wav', 'volume=0.9', 0), (G + 'explosion_01.ogg', pitch(.7) + ',volume=1.8', 30)], LIM)
j('boomfar', [(F + 'far.ogg', 'volume=1.6', 0)], LIM)
j('spin', [(W % 9, pitch(.7), 0), (W % 5, pitch(.9), 160), (R + 'spell_fire_04.ogg', 'volume=12', 0)], LIM)
j('shield', [(F + 'm3.ogg', pitch(.8) + ',volume=1.2', 0), (F + 'bell1.wav', pitch(.6) + ',volume=0.35', 0)], REV + ',' + LIM)
j('ult', [(F + 'roar.wav', 'atrim=0:3,volume=0.25', 0), (P + 'battle/spell.wav', 'volume=1.4', 0), (F + 'chunky.mp3', pitch(.7) + ',volume=1', 700), (R + 'spell_fire_03.ogg', 'volume=14', 700)], LIM)
j('heal', [(F + 'm2.ogg', 'volume=1.1', 0), (V + 'healed1.wav', 'volume=0', 0)], REV + ',' + LIM)
j('magic', [(P + 'battle/magic1.wav', 'volume=0.9', 0)], REV + ',' + LIM)
j('darkcast', [(P + 'battle/magic1.wav', pitch(.6), 0), (P + 'NPC/shade/shade9.wav', pitch(.7) + ',volume=0.7', 0)], REV + ',' + LIM)
j('freeze', [(F + 'freeze.wav', 'volume=0.8', 0)], LIM)
j('summon', [(R + 'creature_die_01.ogg', pitch(.6), 0), (R + 'stones_03.ogg', 'volume=3', 200), (P + 'NPC/shade/shade12.wav', pitch(.6) + ',volume=0.6', 100)], REV + ',' + LIM)
for i, s in enumerate(['1', '4', '8', '13'], 1): j(f'skel{i}', [(P + f'NPC/shade/shade{s}.wav', pitch(.8) + ',volume=0.8', 0)], REV + ',' + LIM)
for i, s in enumerate(['3', '5', '11'], 1): j(f'skelhurt{i}', [(P + f'NPC/shade/shade{s}.wav', pitch(1.1) + ',volume=0.6', 0), (B + f'{i}.ogg', 'volume=1.2', 0)], LIM)
j('skeldie1', [(P + 'NPC/shade/shade7.wav', pitch(.75) + ',volume=0.8', 0)] + [(B + f'{k}.ogg', 'volume=1.6', 120 + k * 75) for k in range(9)], REV + ',' + LIM)
j('skeldie2', [(P + 'NPC/shade/shade12.wav', pitch(.85) + ',volume=0.7', 0)] + [(B + f'{9-k}.ogg', 'volume=1.6', 90 + k * 80) for k in range(9)], REV + ',' + LIM)
j('bossroar', [(F + 'troll.ogg', 'atrim=0:2.6,' + pitch(.75) + ',volume=1.2', 0), (C + 'monster_07.ogg', pitch(.6), 0)], REV + ',' + LIM)
j('dragonroar', [(F + 'roar.wav', pitch(.8) + ',volume=1', 0), (C + 'monster_04.ogg', pitch(.5), 200), (F + 'far.ogg', 'volume=0.8', 0)], REV + ',atrim=0:6.5,afade=t=out:st=5:d=1.5,' + LIM)
j('dragongrowl', [(C + 'monster_04.ogg', pitch(.55) + ',volume=1.1', 0), (R + 'creature_monster_03.ogg', pitch(.5) + ',volume=1.6', 100)], REV + ',' + LIM)
j('flap', [(F + 'flap.wav', 'atrim=0:1.2,' + pitch(.7) + ',volume=1.4', 0)], LIM)
j('breathfire', [(F + 'fire.wav', 'atrim=3:5.5,' + pitch(.8) + ',volume=3,afade=t=in:d=0.2,afade=t=out:st=2:d=0.9', 0), (G + 'explosion_01.ogg', pitch(.5) + ',volume=1.6', 0), (R + 'spell_fire_05.ogg', 'volume=14', 0)], LIM)
for i, (a, b) in enumerate([(3.96, 6.1), (8.35, 9.2), (29.86, 30.35)], 1): j(f'hurt{i}', [(F + 'grunts.wav', f'atrim={a}:{min(b, a+1)},asetpts=PTS-STARTPTS,volume=1.1,afade=t=out:st={min(b-a, 1)-.15}:d=0.15', 0)], LIM)
j('herodie', [(F + 'grunts.wav', 'atrim=45:46,asetpts=PTS-STARTPTS,volume=1.2', 0), (H + 'metal_hit_01.ogg', 'volume=1.6', 500)], LIM)
for i, s in enumerate(['3grunt3', '3grunt4', '3grunt5'], 1): j(f'eff{i}', [(Y + s + '.wav', 'volume=1.6', 0)], LIM)
for i in range(1, 4): j(f'feff{i}', [(V + f'attack{i}.wav', 'volume=1.3', 0)], LIM)
for i, s in enumerate(['stone01', 'gravel', 'leaves01', 'leaves02', 'wood01', 'wood02', 'mud02'], 1): j('step_' + s, [(X + f'steps/{s}.ogg', 'atrim=0:0.5,volume=0.9', 0)], LIM, q=3)
j('dodge', [(H + 'air_02.ogg', 'atrim=0:0.5,volume=0.7', 0), (P + 'inventory/cloth-heavy.wav', 'volume=0.8', 0)], LIM)
j('unsheathe', [(P + 'battle/sword-unsheathe.wav', '', 0)], REV + ',' + LIM)
j('potion', [(P + 'inventory/bottle.wav', '', 0), (P + 'inventory/bubble2.wav', '', 180)], LIM)
j('coin', [(R + 'item_coins_02.ogg', 'volume=1.6', 0)], LIM)
j('chest', [(R + 'lock_01.ogg', 'volume=1.5', 0), (P + 'world/door.wav', pitch(1.3) + ',volume=0.8', 180), (R + 'item_coins_04.ogg', 'volume=1.3', 700)], LIM)
j('equip', [(P + 'inventory/chainmail1.wav', '', 0), (P + 'battle/sword-unsheathe3.wav', 'volume=0.6', 120)], LIM)
j('book', [(R + 'book_02.ogg', 'volume=2', 0)], LIM)
j('gate', [(R + 'chain_02.ogg', 'volume=1.5', 0), (R + 'stones_03.ogg', pitch(.6) + ',volume=3', 100), (P + 'world/door.wav', pitch(.6) + ',volume=1.2', 300), (I % 4, pitch(.5), 1100)], REV + ',' + LIM)
j('ui', [(P + 'interface/interface1.wav', 'volume=0.5', 0)], LIM, q=3)
j('uiok', [(P + 'interface/interface5.wav', 'volume=0.6', 0)], LIM, q=3)
j('choice', [(F + 'bell1.wav', pitch(.5) + ',volume=0.9', 0), (H + 'hit_02.ogg', pitch(.5) + ',volume=2', 0)], REV + ',' + LIM)
j('bell', [(F + 'bell1.wav', pitch(.28) + ',volume=1.3', 0), (F + 'bell1.wav', pitch(.42) + ',volume=0.6', 0)], REV + ',' + LIM)
j('levelup', [(F + 'm4.ogg', 'volume=1', 0), (F + 'bell1.wav', 'volume=0.4', 100), (F + 'bell1.wav', pitch(1.26) + ',volume=0.4', 260), (F + 'bell1.wav', pitch(1.5) + ',volume=0.45', 420)], REV + ',' + LIM)
j('quest', [(F + 'bell1.wav', pitch(.75) + ',volume=0.6', 0), (F + 'bell1.wav', pitch(1.12) + ',volume=0.5', 180)], REV + ',' + LIM)
j('arrow', [(X + 'swishes/swishes/swish-9.wav', pitch(1.3), 0), (H + 'wood_hit_01.ogg', 'volume=0.6', 0)], LIM)
j('thunder', [(H + 'thunder_01.ogg', 'volume=2', 0)], LIM)
j('whisper', [(P + 'NPC/shade/shade8.wav', pitch(.6) + ',volume=0.7', 0), (P + 'NPC/shade/shade9.wav', pitch(.5) + ',volume=0.6', 400)], 'aecho=0.8:0.8:200|390|610:0.5|0.35|0.2,' + LIM)
j('heart', [(F + 'heart.wav', 'volume=1.6', 0)], LIM)
j('riser', [(P + 'battle/spell.wav', 'areverse,volume=1.3', 0)], LIM)
j('sting', [(F + 'far.ogg', 'volume=1.3', 0), (F + 'bell1.wav', pitch(.25) + ',volume=1', 0), (C + 'monster_07.ogg', pitch(.4) + ',volume=0.5', 0)], REV + ',' + LIM)
j('crumble', [(R + 'stones_03.ogg', 'volume=4', 0), (R + 'stones_02.ogg', pitch(.8) + ',volume=4', 250), (F + 'far.ogg', 'volume=0.7', 0), (R + 'stones_01.ogg', pitch(.7) + ',volume=4', 700)], REV + ',' + LIM)
j('amb_fire', [(F + 'fire.wav', 'atrim=0:16,volume=1.6', 0)], LIM, q=2)
j('amb_wind', [(X + 'loops/noise_01.ogg', 'aloop=3:size=400000,atrim=0:21,lowpass=700,tremolo=f=0.15:d=0.7,volume=1.8', 0), (F + 'wind.ogg', 'aloop=8:size=900000,atrim=0:21,volume=0.7', 0)], LIM, q=2)
j('amb_cave', [(H + 'loop_ambient_03.ogg', 'aloop=8:size=150000,atrim=0:20,volume=1.3', 0), (X + 'loops/ambient_01.ogg', 'aloop=3:size=340000,atrim=0:20,volume=0.8', 0)], LIM, q=2)
M = dict(title='choir2.mp3', forest='forest.ogg', village='inn.mp3', lament='lament.mp3', crypt='cavern.ogg', temple='temple.ogg', battle1='battle.mp3', battle2='battle2.mp3', battle3='swords.ogg', boss1='boss.mp3', boss2='nightmare.mp3', boss3='boss2.mp3', reveal='choir1.mp3', story='choir3.mp3', gecit='ancient.mp3', legend='legend.mp3', final='endgame.mp3', dawn='sunrise.mp3', hero='hero.mp3', ending='ending.mp3')
for n, f in M.items(): j('m_' + n, [(S + '/music/' + f, 'atrim=0:150', 0)], 'loudnorm=I=-17:TP=-1.5:LRA=14,aresample=44100' + (',afade=t=out:st=146:d=4' if n in ('lament', 'gecit') else ''), q=1.5, ch=2)
with ThreadPoolExecutor(4) as p: list(p.map(lambda a: run(*a[0], **a[1]), J))
