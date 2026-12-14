#!/usr/bin/env python3
"""Gökeşiği: endless levels with rising difficulty.

Usage: python3 patch_endless.py <game.html in> <game.html out>

Levels 1-12 keep their hand-made layouts but get a little harder with each
level. From level 13 on, levels are generated from the level number (same
level = same layout every time) and keep getting harder: smaller platforms,
wider gaps, faster moving/lifting stones and rotors, red stones that crumble
sooner, fewer checkpoints, longer routes and harder seal puzzles.
"""
import sys

HELPERS = (
    'function GKrng(a){return()=>(a=a*16807%2147483647)/2147483647}'
    'function GKroman(n){let r="";for(let[a,b]of[[10,"X"],[9,"IX"],[5,"V"],[4,"IV"],[1,"I"]])for(;n>=a;)r+=b,n-=a;return r}'
    'function GKname(i){return i<12?Qs[i]:Qs[i%12]+" "+GKroman(Math.floor(i/12)+1)}'
    'function GKmd(i){return i<12?Md[i]:[2,4,1,2,4,1,3][i%7]}'
    'function GKul(i){return i<12?ul[i]:ul[[0,2,5,3,6][GKmd(i)]]}'
    'function GKk(i){return i<12?5:Math.min(9,6+Math.floor((i-12)/5))}'
    'function GKwc(i){if(i<12)return Wc[i];let d=i-12,R=GKrng(i*7919+13),'
    'len=Math.min(18,10+Math.floor(d*.5)),'
    'w={s:Math.max(1,6-d*.25),c:Math.min(6,2+d*.12),m:Math.min(5,2+d*.08),l:Math.min(5,2+d*.08),r:Math.min(4,1+d*.1),j:1.2},'
    'f=n=>{let o="",p="";for(let k=0;k<n;k++){let t=0;for(let c in w)t+=w[c];let x=R()*t,ch="s";'
    'for(let c in w)if((x-=w[c])<0){ch=c;break}'
    'if(ch===p&&(ch==="r"||ch==="j"))ch="c";o+=ch;p=ch}return o};return[f(len),f(len+1)]}'
)

EDITS = [
    # helpers, defined next to the level tables
    ('][i]);function Sd(i){let e=Md[i],', '][i]);' + HELPERS + 'function Sd(i){let e=GKmd(i),'),
    # four sky themes repeat forever
    ('function vd(i){let e=Math.floor(i/3);', 'function vd(i){let e=Math.floor(i/3)%4;'),
    # layouts
    ('a(Wc[i][0],!1)', 'a(GKwc(i)[0],!1)'),
    ('a(Wc[i][1],!0)', 'a(GKwc(i)[1],!0)'),
    # platforms shrink, gaps widen, the route sways wider, checkpoints thin out
    ('1.55-.013*i', 'Math.max(1,1.55-.02*i)'),
    ('4.45+.36*ze(o*2)', '4.45+.36*ze(o*2)+Math.min(1,.035*i)'),
    ('let d=2.3*Te(', 'let d=(2.3+Math.min(1.2,.04*Math.max(0,i-11)))*Te('),
    ('h%5===4&&', 'h%GKk(i)===GKk(i)-1&&'),
    # moving, lifting and rotating things get faster and travel further
    ('Ei*(1.24+Dt*.038)', 'Ei*Math.min(3,1.24+Dt*.045)'),
    ('Te(l)*1.25', 'Te(l)*(1.25+Math.min(.9,.03*Dt))'),
    ('Te(l)*.86', 'Te(l)*(.86+Math.min(.6,.02*Dt))'),
    # red stones hold you for less time
    ('a.timer=3.24', 'a.timer=2+Math.max(.5,1.24-.03*Dt)'),
    # level names, counters and texts
    ('String(i+1).padStart(2,"0")+" / 12  \\xB7  "+Qs[i].toLocaleUpperCase("tr")',
     'String(i+1).padStart(2,"0")+(i<12?" / 12":" / \\u221E")+"  \\xB7  "+GKname(i).toLocaleUpperCase("tr")'),
    (':Qs[i]+"  \\xB7  "+ns+" kristal"',
     ':GKname(i)+"  \\xB7  "+ns+" kristal"+(i>11?"  \\xB7  Zorluk "+(i-10):"")'),
    ('String(Dt+1).padStart(2,"0")+" / 12\\u3000',
     'String(Dt+1).padStart(2,"0")+(Dt<12?" / 12":" / \\u221E")+"\\u3000'),
    ('"Ge\\xE7it a\\u015F\\u0131ld\\u0131":Qs[Dt]', '"Ge\\xE7it a\\u015F\\u0131ld\\u0131":GKname(Dt)'),
    ('"On iki ge\\xE7idi de a\\xE7t\\u0131n. Daha az d\\xFC\\u015F\\xFC\\u015Fle yeniden dene."',
     '"On iki ge\\xE7idi de a\\xE7t\\u0131n. Ama g\\xF6k bitmiyor: buradan sonra her b\\xF6l\\xFCm bir \\xF6ncekinden daha zor."'),
    ('Qs[Dt+1]+" \\u2014 "+ul[Dt+1]:ul[Dt]+" \\u0130pucu',
     'GKname(Dt+1)+" \\u2014 "+GKul(Dt+1):GKul(Dt)+" \\u0130pucu'),
    ('"Ba\\u015Ftan oyna"', '"Sonsuz g\\xF6\\u011Fe gir"'),
    ('zn(a===rr?ul[Dt]:', 'zn(a===rr?GKul(Dt):'),
    # progress is no longer capped at level 12, and level 12 leads to 13
    ('to=Math.max(to,Math.min(11,Dt+1))', 'to=Math.max(to,Dt+1)'),
    ('so(0,Math.min(11,Dt+1))', 'so(0,Dt+1)'),
    ('vl((Dt+1)%12)', 'vl(Dt+1)'),
    # level picker lists every level reached so far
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
