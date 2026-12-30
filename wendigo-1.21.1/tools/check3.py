"""ground contact, sliding and pops for every clip"""
import json,os,numpy as np
from preview import *
H=os.path.dirname(os.path.abspath(__file__)); A=H+'/../src/main/resources/assets/wendigo/'
an=json.load(open(A+'animations/wendigo.animation.json')); SK=json.load(open(H+'/base21/skeleton3.json')); META=json.load(open(H+'/anims3.json'))
def fk(a,t,want):
    w={}
    def m(n):
        if n in w: return w[n]
        p=m(SK[n][0]) if SK[n][0] else np.eye(4); r,ps,sc=a.pose(n,t); w[n]=p@(M(t=ps) if ps is not None else np.eye(4))@about(SK[n][1],rot(r if r is not None else (0,0,0))); return w[n]
    return {k:(m(k)@np.append(v,1))[:3] for k,v in want.items()}
W={'hl':('hoof_l',(3,0,-.5)),'hr':('hoof_r',(-3,0,-.5)),'pl':('hand_l',(7.7,15.2,0)),'pr':('hand_r',(-7.7,15.2,0)),'fl':('fing1d_l',(6.0,7.6,-3.4)),'fr':('fing1d_r',(-6.0,7.6,-3.4))}
import sys
from multiprocessing import Pool
def go(n):
    s=n[18:]; a=Anim(an,n); T=np.arange(0,a.len+1e-6,.05); P=[]
    for t in T:
        r={}
        for k,(b,p) in W.items(): r[k]=fk(a,t,{b:np.array(p,float)})[b]
        P.append(r)
    y={k:min(p[k][1] for p in P) for k in W}; big=max((abs(np.diff([a.pose(b,t)[0][i] for t in T])).max(),b) for b in ('head','arm_l','arm_r','fore_l','fore_r','thigh_l','shin_l','hand_l','hand_r') for i in range(3) if a.pose(b,0)[0] is not None)
    loop=0
    if an['animations'][n].get('loop') is True: loop=max(np.linalg.norm(P[0][k]-P[-1][k]) for k in W) if abs(T[-1]-a.len)<.02 else 0
    # sliding while planted
    sl=0; sp=META.get(s,{}).get('speed',0)*320
    for k in ('hl','hr'):
        for p,q in zip(P,P[1:]):
            if p[k][1]<.4 and q[k][1]<.4 and s in META: sl=max(sl,abs(q[k][2]-p[k][2]-sp*.05)+abs(q[k][0]-p[k][0]))
    return s,round(min(y['hl'],y['hr']),1),round(min(y['pl'],y['pr']),1),round(min(y['fl'],y['fr']),1),round(sl,2),(round(big[0]),big[1]),round(loop,2)
if __name__=='__main__':
    with Pool(4) as p: R=p.map(go,list(an['animations']))
    print('clip hoofMin palmMin fingertipMin slide/frame maxJump loopGap')
    for r in R:
        if r[1]<-.6 or r[2]<1.5 or r[3]<-.9 or r[4]>.5 or r[5][0]>75 or r[6]>.6: print(*r)
