# table.py LOG... -> per case: contact ticks seen by health drops vs plan, damage, end state
import sys,re
for path in sys.argv[1:]:
    c=None;hp=None;hits=[]
    for l in open(path):
        m=re.match(r'CASE \d+ form=(\d+) (\w+)',l)
        if m: c=m.groups();hp=None;hits=[];continue
        m=re.match(r'  t=(\d+) \w+/(\d+) .* hp=(\S+) d=(\S+)',l)
        if m and c:
            h=float(m[3])
            if hp is not None and h<hp-.01: hits.append(f'{m[1]}' if m[2]!='0' else f'({m[1]} düşüş)')
            hp=h
        if l.startswith('END') and c: print(*c,' '.join(hits) or '-',re.search(r'dealt=\S+',l)[0]); c=None
