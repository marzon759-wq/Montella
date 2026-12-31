"""preview.py out.png rig:anim:t:yaw[:noblade] ...   a small z-buffered look at rigs and animations"""
import sys, json, numpy as np, math
from PIL import Image
A=__import__("os").path.dirname(__import__("os").path.abspath(__file__))+"/../src/main/resources/assets/tidebell"
def anims():
    out={}; cur=None
    for l in open(A+"/anims.txt"):
        l=l.strip()
        if not l or l[0]=="#": continue
        if ":" not in l: n,ln,m=l.split(); cur=out[n]=(float(ln),m,[])
        else:
            t,r=l.split(":"); cur[2].append((float(t),{p.split()[0]:np.array([float(q) for q in p.split()[1:]]) for p in r.split("|")}))
    return out
def pose(a,t):
    ln,m,K=a
    if m in("loop","cycle"): t%=ln
    prev=[k for k in K if k[0]<=t][-1]; nxt=[k for k in K if k[0]>t]
    nx=nxt[0] if nxt else ((ln,K[0][1]) if m in("loop","cycle") else prev); d=nx[0]-prev[0]; f=0 if d<=0 else (t-prev[0])/d; f=f*f*(3-2*f); z=np.zeros(3)
    return {b:prev[1].get(b,z)*(1-f)+nx[1].get(b,z)*f for b in set(prev[1])|set(nx[1])}
def rot(v):
    a,b,c=np.radians(v); X=np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]]); Y=np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]]); Z=np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]]); return Z@Y@X
AN=anims()
def draw(spec,S=300,sc=6.6):
    q=spec.split(":"); r=json.load(open(f"{A}/rigs/{q[0]}.json")); tx=np.asarray(Image.open(f"{A}/textures/rig/{q[0]}.png").convert("RGB"),float); p=pose(AN[q[1]],float(q[2])); z=np.zeros(3); W={}
    for b in r["bones"]:
        pv=np.array(b["pivot"],float); R=rot(p.get(b["name"],z))
        if not b["parent"]: R0=rot(p.get("spin",z))@rot(p.get("flip",z)); W[b["name"]]=(R0@R,pv+p.get("pos",z),pv)
        else: PR,PT,PP=W[b["parent"]]; W[b["name"]]=(PR@R,PT+PR@(pv-PP),pv)
    cam=rot((0,float(q[3]),0)); tilt=rot((10,0,0)); im=np.ones((S,S,3))*[88,104,112]; zb=np.full((S,S),1e9); L=np.array([.4,.75,-.55]); L/=np.linalg.norm(L); H=tx.shape[0]
    for k,fs in r["mesh"].items():
        if "blade" in k and len(q)>4: continue
        R,T,_=W[k.split("|")[0]]
        for f in fs:
            f=np.array(f); v=f[:20].reshape(4,5); P=((R@v[:,:3].T).T+T)*r["scale"]; P=(tilt@cam@(P-[0,16,0]).T).T; nn=tilt@cam@R@f[20:]
            if nn[2]>=0: continue
            sh=1 if "glow" in k else .5+.55*max(0,nn@L); X=S/2-P[:,0]*sc; Y=S/2-P[:,1]*sc
            for tri in((0,1,2),(0,2,3)):
                x,y,zz,u,w=[a[list(tri)] for a in(X,Y,P[:,2],v[:,3],v[:,4])]; x0,x1=int(max(0,x.min())),int(min(S-1,x.max()+1)); y0,y1=int(max(0,y.min())),int(min(S-1,y.max()+1))
                if x1<x0 or y1<y0: continue
                gy,gx=np.mgrid[y0:y1+1,x0:x1+1]+.5; D=(y[1]-y[2])*(x[0]-x[2])+(x[2]-x[1])*(y[0]-y[2])
                if abs(D)<1e-9: continue
                a=((y[1]-y[2])*(gx-x[2])+(x[2]-x[1])*(gy-y[2]))/D; b=((y[2]-y[0])*(gx-x[2])+(x[0]-x[2])*(gy-y[2]))/D; c=1-a-b; dz=a*zz[0]+b*zz[1]+c*zz[2]; s=np.s_[y0:y1+1,x0:x1+1]; m=(a>=-.001)&(b>=-.001)&(c>=-.001)&(dz<zb[s])
                tu=np.clip(((a*u[0]+b*u[1]+c*u[2])*H).astype(int),0,H-1); tv=np.clip(((a*w[0]+b*w[1]+c*w[2])*H).astype(int),0,H-1); im[s][m]=np.clip(tx[tv,tu][m]*sh,0,255); zb[s][m]=dz[m]
    return im.astype(np.uint8)
if __name__=="__main__":
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(4) as ex: I=list(ex.map(draw,sys.argv[2:]))
    n=min(6,len(I)); rows=[np.concatenate(I[i:i+n]+[np.zeros_like(I[0])]*(n-len(I[i:i+n])),1) for i in range(0,len(I),n)]; Image.fromarray(np.concatenate(rows)).save(sys.argv[1])
