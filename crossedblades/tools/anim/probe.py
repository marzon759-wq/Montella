"""Her temas aninda uzuv uclarinin yeri (sag,yukari,ileri; blok) ve lastik uzamalari."""
import json,sys,os
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from look import *; import mori,luffy
S=sys.argv[1]
for m,key in((mori,'animation.sung.execution'),(luffy,'animation.luffy.execution')):
    for f,d in m.M.items():
        n=m.FILE[f]; me=Mesh(f'{S}/geo/{n}.geo.json',f'{S}/textures/entity/{n}.png'); c=json.load(open(f'{sys.argv[2]}/{n}.animation.json'))['animations'][key]
        L=me.piv
        def tip(G,b,off): A,B=G[b]; q=A@(L[b]+np.array(off))+B; return (round(q[0]/16,2),round(q[1]/16,2),round(-q[2]/16,2))
        def out(h):
            r=[]
            for a,b in(('rightForearm','rightHand'),('leftForearm','leftHand'),('rightShin','rightFoot'),('leftShin','leftFoot')):
                r.append(round(sum(max(0,-val(c['bones'].get(x,{}).get('position',[0,0,0]),h/20)[1]) for x in(a,b)),1))
            return r
        pk=np.max([out(t/2) for t in range(d['n']*2)],axis=0) if m is luffy else None
        print(f,'peak',pk)
        for h in d['hits']:
            G=me.pose(c,h/20); s='  %2d '%h+' '.join('%s%s'%(k,tip(G,b,(0,-2,0))) for k,b in(('A','rightHand'),('B','leftHand'),('R','rightFoot'),('L','leftFoot')))
            if m is mori:
                z=val(c['bones'].get('yeoui',{}).get('scale',[1,1,1]),h/20)[2]; s+=' S%s x%.1f'%(tip(G,'yeoui',(0,0,-19)),z)
            else: s+=' out%s'%out(h)
            print(s)
