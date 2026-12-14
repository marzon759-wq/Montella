#!/usr/bin/env python3
"""Gökeşiği mod: endless levels, new parkour stones, new seal puzzles, level
modifiers, and a much steeper difficulty curve.

Usage: python3 patch_gokesigi.py <original game.html> <patched game.html>

The mod itself lives in gk_mod.js (readable source); this script inserts it
into the game's closure and hooks it into the game's minified code. Every
hook must match exactly once, or nothing is written.
"""
import os
import sys

MOD = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "gk_mod.js"), encoding="utf-8").read()

EDITS = [
    # the mod's code, next to the level tables; the game's puzzle type lookup goes through it
    ('][i]);function Sd(i){let e=Md[i],', '][i]);\n' + MOD + '\nfunction Sd(i){let e=GKmd(i),'),
    # messages may wrap
    ('#msg{background:#092731a1;padding:5px 13px;border-radius:14px}',
     '#msg{background:#092731a1;padding:5px 13px;border-radius:14px;max-width:92vw;white-space:normal;text-align:center}'),
    # fog levels also thicken the fog of the lighter graphics modes
    ('$u.value=t===1?.0014:85e-5', '$u.value=(t===1?.0014:85e-5)*(xt.fog.density/.019)**2'),
    # four sky themes repeat forever
    ('function vd(i){let e=Math.floor(i/3);', 'function vd(i){let e=Math.floor(i/3)%4;'),
    # level setup: fog, puzzle, cleanup, marks for the new stones
    ('function vl(i,e=0){', 'function vl(i,e=0){GKmats.forEach(m=>m.dispose()),GKmats=[],GKct=null;'),
    ('Dt=i,vd(i),bt=Sd(i)', 'Dt=i,vd(i),xt.fog.density=GKspec(i).fog?.065:.019,bt=GKpuz(i)'),
    ('qt.push(c),c}', 'qt.push(c),GKdeco(c),c}'),
    ('p={j:"spring",m:"move",l:"lift",c:"crumble",r:"rotor",s:"step"}[u]',
     'p={j:"spring",m:"move",l:"lift",c:"crumble",r:"rotor",s:"step",g:"ghost",i:"ice",k:"sink",b:"bounce",o:"orbit",p:"pulse",z:"zmove"}[u]'),
    ('a(Wc[i][0],!1)', 'a(GKwc(i)[0],!1)'),
    ('a(Wc[i][1],!0)', 'a(GKwc(i)[1],!0)'),
    # steeper curve: smaller stones, wider gaps, wider sway, fewer checkpoints
    ('1.55-.013*i', 'Math.max(.9,1.55-.025*i)'),
    ('4.45+.36*ze(o*2)', '4.45+.36*ze(o*2)+Math.min(1.2,.045*i)'),
    ('let d=2.3*Te(', 'let d=(2.3+Math.min(1.4,.05*i))*Te('),
    ('h%5===4&&', 'h%GKk(i)===GKk(i)-1&&'),
    # faster and wider moving stones and rotors, red stones crumble sooner
    ('Ei*(1.24+Dt*.038)', 'Ei*Math.min(3.3,1.24+Dt*.055)'),
    ('Te(l)*1.25', 'Te(l)*(1.25+Math.min(.9,.035*Dt))'),
    ('Te(l)*.86', 'Te(l)*(.86+Math.min(.6,.025*Dt))'),
    ('a.timer=3.24', 'a.timer=2+Math.max(.4,1.24-.045*Dt)'),
    # per-step hook, ice, crystal lock on the gate
    ('function F_(i){Ei+=i,', 'function F_(i){GKtick(i);Ei+=i,'),
    ('let s=1-Math.exp(-i*(ot?21:10));', 'let s=1-Math.exp(-i*(ot?ot.type==="ice"?2.6:21:10));'),
    ('ot===sr&&bt.done()&&Math.abs(ke.x)<1.6', 'ot===sr&&bt.done()&&Math.abs(ke.x)<1.6&&GKgate()'),
    # puzzles with their own row, messages and replay
    ('Ye("row").innerHTML=bt.order.map(', 'Ye("row").innerHTML=bt.row?bt.row():bt.order.map('),
    ('zn("S\\u0131radaki m\\xFCh\\xFCr  "+ji[bt.hint()]);return}',
     'zn(bt.fmsg?bt.fmsg():"S\\u0131radaki m\\xFCh\\xFCr  "+ji[bt.hint()]);return}'),
    (':zn(bt.seq?"S\\u0131radaki', ':zn(bt.smsg?bt.smsg():bt.seq?"S\\u0131radaki'),
    ('turkuaz yay y\\xFCkseltir.",4);',
     'turkuaz yay y\\xFCkseltir.",4);if(bt.reveal&&!bt.done())return bt.reveal(),zn("S\\u0131ray\\u0131 izle",3);'),
    # level names, counters and texts
    ('String(i+1).padStart(2,"0")+" / 12  \\xB7  "+Qs[i].toLocaleUpperCase("tr")',
     'String(i+1).padStart(2,"0")+(i<12?" / 12":" / \\u221E")+"  \\xB7  "+GKname(i).toLocaleUpperCase("tr")'),
    (':Qs[i]+"  \\xB7  "+ns+" kristal"',
     ':GKname(i)+"  \\xB7  "+ns+" kristal"+(i>11?"  \\xB7  Zorluk "+(i-10):"")'),
    (',4)}function Od(', ',4),GKintro(i)&&zn(GKintro(i),7)}function Od('),
    ('String(Dt+1).padStart(2,"0")+" / 12\\u3000',
     'String(Dt+1).padStart(2,"0")+(Dt<12?" / 12":" / \\u221E")+"\\u3000'),
    ('"Ge\\xE7it a\\u015F\\u0131ld\\u0131":Qs[Dt]', '"Ge\\xE7it a\\u015F\\u0131ld\\u0131":GKname(Dt)'),
    ('"On iki ge\\xE7idi de a\\xE7t\\u0131n. Daha az d\\xFC\\u015F\\xFC\\u015Fle yeniden dene."',
     '"On iki ge\\xE7idi de a\\xE7t\\u0131n. Ama g\\xF6k bitmiyor: buradan sonra her b\\xF6l\\xFCm daha zor ve yeni \\u015Feyler getiriyor."'),
    ('Qs[Dt+1]+" \\u2014 "+ul[Dt+1]:ul[Dt]+" \\u0130pucu',
     'GKname(Dt+1)+" \\u2014 "+GKul(Dt+1)+(GKintro(Dt+1)?"  \\u2022  "+GKintro(Dt+1):""):GKul(Dt)+" \\u0130pucu'),
    ('"Ba\\u015Ftan oyna"', '"Sonsuz g\\xF6\\u011Fe gir"'),
    ('zn(a===rr?ul[Dt]:', 'zn(a===rr?GKul(Dt):'),
    # progress no longer stops at 12, and 12 leads on to 13
    ('to=Math.max(to,Math.min(11,Dt+1))', 'to=Math.max(to,Dt+1)'),
    ('so(0,Math.min(11,Dt+1))', 'so(0,Dt+1)'),
    ('vl((Dt+1)%12)', 'vl(Dt+1)'),
    ('Qs.forEach((e,t)=>{let n=document.createElement("button")',
     'Array.from({length:Math.max(12,to+1)},(e,t)=>GKname(t)).forEach((e,t)=>{let n=document.createElement("button")'),
]


def main(src, dst):
    s = open(src, encoding="utf-8").read()
    for old, new in EDITS:
        n = s.count(old)
        if n != 1:
            sys.exit("expected exactly one match, found %d: %s" % (n, old[:70]))
        s = s.replace(old, new)
    open(dst, "w", encoding="utf-8").write(s)
    print("patched %d places -> %s" % (len(EDITS), dst))


if __name__ == "__main__":
    main(*sys.argv[1:3])
