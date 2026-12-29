"""Yirmi bitiris klibini animasyon JSON'larina isler. kullanim: build.py KAYNAK_ANIM_DIR HEDEF_DIR GEO_DIR"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rig, mori, luffy
src, dst = sys.argv[1:3]
os.makedirs(dst, exist_ok=True)
for m, key in ((mori, 'animation.sung.execution'), (luffy, 'animation.luffy.execution')):
    for f, d in m.M.items():
        name = m.FILE[f]
        out = os.path.join(dst, name + '.animation.json')
        g = rig.Rig(os.path.join(sys.argv[3], name + '.geo.json'))
        c = rig.Clip(g, d['keys'], d['n'], d['hits'], **{k: d[k] for k in ('start', 'twist', 'hold') if k in d})
        j = json.load(open(os.path.join(src, name + '.animation.json')))
        assert key in j['animations'], (name, key)
        j['animations'][key] = c.bake()
        json.dump(j, open(out, 'w'), separators=(',', ':'))
        print(f, name, d['n'], d['hits'], os.path.getsize(out) // 1024, 'KB')
