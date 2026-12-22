import sys, numpy as np, time, trimesh
import sculpt as sc, mesher, render
t=time.time()
v,f=mesher.extract("body",(0,-0.05,-1.25),(1.05,3.75,1.15),0.0125)
v2,f2=mesher.extract("jaw",(0,2.9,0.4),(0.25,3.4,1.0),0.008)
print("mesh",len(f),len(f2),time.time()-t)
V=np.vstack([v,v2]);F=np.vstack([f,f2+len(v)])
Vm=V*[-1,1,1]
A=np.vstack([V,Vm]);FF=np.vstack([F,F[:,::-1]+len(V)])
def color(P,N,ao):
    Q=P.copy();s=np.where(Q[:,0]<0,-1,1);Q[:,0]=abs(Q[:,0]);M=N.copy();M[:,0]*=s
    return sc.skin(Q,M,ao)
np.savez("/tmp/claude-0/s/758435081872/scratchpad/sc.npz",V=A,F=FF)
views={"ref":dict(yaw=-38,pitch=6,dist=8.2,ty=1.8,w=560,h=840),"side":dict(yaw=-90,pitch=3,dist=8.2,ty=1.8,w=560,h=840),"face":dict(yaw=-25,pitch=-4,dist=2.6,target=(0,3.0,0.4),w=560,h=840)}
ims=[render.render(A,FF,color,**k) for k in views.values()]
render.sheet(ims).save(sys.argv[1]);print(time.time()-t)
