"""Bakes every street lamp, festival light and shop front into one top-down light map (3 m/px) read by all surface shaders at night."""
import numpy as np, struct, json, os
from PIL import Image
G=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../game/assets/'); b=open(G+'world/place.bin','rb').read(); n=struct.unpack('<I',b[:4])[0]; T=json.loads(b[4:4+n])['types']; o=4+n
S=1536; M=np.zeros((S,S,3),'f4'); px=3072/S
def add(x,z,r,c,k=1.):
    cx=(x+1536)/px; cz=(z+1536)/px; R=int(r*2.6/px)+1; x0,x1=int(max(0,cx-R)),int(min(S,cx+R+1)); z0,z1=int(max(0,cz-R)),int(min(S,cz+R+1)); zz,xx=np.mgrid[z0:z1,x0:x1]; d2=((xx+.5-cx)**2+(zz+.5-cz)**2)*px*px; M[z0:z1,x0:x1]+=(np.exp(-d2/(r*r))*k)[...,None]*np.array(c)
L={'lamp':(5.6,(1.,.58,.24),1.1),'lighttower':(46,(.92,.95,1.),.8),'stage':(34,(1.,.25,.75),.9),'gate':(15,(1.,.35,.55),.8),'gas':(16,(.85,.95,1.),.9),'stall':(6,(1.,.7,.35),.7),'tent':(9,(1.,.6,.4),.45),'ferris_base':(20,(.5,.5,1.),.7),'fountain':(9,(.5,.85,1.),.7),'church':(15,(1.,.75,.45),.5),'house_a':(6,(1.,.55,.25),.10),'house_c':(6,(1.,.55,.25),.12),'stand':(13,(.9,.9,1.),.4),'lighthouse':(16,(1.,.85,.6),.6)}
for t,c in T:
    a=np.frombuffer(b,'f4',c*6,o).reshape(-1,6); o+=c*24
    if t in L:
        for q in a: add(q[0],q[2],*L[t])
M=1-np.exp(-M*1.15); Image.fromarray((np.clip(M,0,1)**(1/2.2)*255).astype('u1')).save(G+'tex/lamp.png'); print('lamp map',M.max(),(M.sum(2)>.05).mean())
