"""Costa Montella: terrain, roads, biomes, placement.  x = east, z = south, metres, map is 3072 x 3072."""
import numpy as np, json, os, sys, struct
from scipy.ndimage import gaussian_filter, map_coordinates, distance_transform_edt
from scipy.spatial import cKDTree
from PIL import Image, ImageDraw
HERE=os.path.dirname(os.path.abspath(__file__)); OUT=HERE+'/../game/assets/world/'; os.makedirs(OUT,exist_ok=True)
N=1537; C=2.0; H0=1536.0
rng=np.random.default_rng(7)
g=(np.arange(N)*C-H0); X,Z=np.meshgrid(g,g)                # [iz,ix]
def ss(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def noise(seed,wl,octv=5,gain=.5,ridge=False):
    """fBm value noise, wavelength wl metres"""
    r=np.random.default_rng(seed); out=np.zeros((N,N)); amp=1; tot=0
    for o in range(octv):
        n=int(np.ceil(2*H0/wl))+4; G=r.normal(size=(n,n)); G=np.clip(G,-2,2)
        v=map_coordinates(G,[(Z+H0)/wl+1,(X+H0)/wl+1],order=3,mode='nearest')
        if ridge: v=1-np.abs(v)*1.4
        out+=v*amp; tot+=amp; amp*=gain; wl/=2.03
        if wl<5: break
    return out/tot
def dist(x,z): return np.hypot(X-x,Z-z)
# ------------------------------------------------------------------ base terrain
n1,n2,n3=noise(1,620,5),noise(2,240,5),noise(3,90,4)
coast=-1085+70*np.sin(Z/390+.6)+38*np.sin(Z/143)+n1*28            # coastline x
inland=X-coast
h=ss(-20,900,inland)*24+4.0*np.clip(inland/60,-6,1)+n1*9*ss(40,400,inland)+n2*5*ss(60,300,inland)
J=ss(560,900,Z+.35*X*-1+n1*80)*ss(250,-150,X+n1*90)                 # jungle south-west
D=ss(420,700,X+n1*120)*ss(-420,-150,Z+n1*60)                      # desert east
h+=J*(18+26*n2+10*n3)*ss(60,260,inland)
ridges=noise(5,420,5,.5,True)
# mesas in the desert
m=n1*.55+n2*.45+.15*noise(8,150,4); mesa=ss(.16,.26,m)*34+ss(.42,.5,m)*30+ss(.68,.75,m)*24
h+=D*(mesa*ss(0,1,D)+2.5*n3)
h+=D*3.2*np.sin((X*.8+Z*.55+60*n2)/21)*ss(.1,-.2,m)*ss(780,1000,Z)          # dunes
# volcano
r=dist(960,-960); a=np.arctan2(Z+960,X-960)
cone=np.maximum(0,1-r/860)**1.75*430; gully=(np.abs(np.sin(a*9+n2*1.2))-.5)*22*ss(60,300,r)*ss(860,420,r)
cr=95; cone=np.where(r<cr,(np.maximum(0,1-cr/860)**1.75*430)-55*ss(cr,30,r),cone)
h+=cone+gully+ridges*20*ss(860,300,r)*ss(cr,220,r)
# border ranges (north, east, south)
edge=np.minimum.reduce([H0-X,H0-Z,H0+Z]); bd=ss(210,0,edge)*ss(150,500,inland)
h+=bd*(95+75*ridges+30*n2)
# lagoon + flat pads
def pad(x,z,r0,r1,y):
    global h; w=ss(r1,r0,dist(x,z)+n2*8); h=h*(1-w)+y*w
pad(-690,1010,60,150,-5.5)
pad(-350,-780,215,330,15); pad(60,120,185,320,24); pad(-560,1235,45,110,16)
pad(1010,640,70,150,30)
h=np.where(inland<0,np.maximum(h,-26),h); h=gaussian_filter(h,.8)
cape=ss(70,30,dist(-1120,-650)); h=h*(1-cape)+9*cape
# ------------------------------------------------------------------ roads
def cr_spline(P,closed,step=2.0):
    P=np.array(P,float); n=len(P); out=[]
    for i in range(n if closed else n-1):
        p0,p1,p2,p3=(P[(i-1)%n],P[i],P[(i+1)%n],P[(i+2)%n]) if closed else (P[max(i-1,0)],P[i],P[i+1],P[min(i+2,n-1)])
        d=lambda a,b:max(np.linalg.norm(a-b)**.5,1e-3)
        t0,t1=0,d(p0,p1); t2=t1+d(p1,p2); t3=t2+d(p2,p3); t=np.linspace(t1,t2,60,endpoint=False)[:,None]
        A1=(t1-t)/(t1-t0)*p0+(t-t0)/(t1-t0)*p1; A2=(t2-t)/(t2-t1)*p1+(t-t1)/(t2-t1)*p2; A3=(t3-t)/(t3-t2)*p2+(t-t2)/(t3-t2)*p3
        B1=(t2-t)/(t2-t0)*A1+(t-t0)/(t2-t0)*A2; B2=(t3-t)/(t3-t1)*A2+(t-t1)/(t3-t1)*A3; out.append((t2-t)/(t2-t1)*B1+(t-t1)/(t2-t1)*B2)
    q=np.concatenate(out); q=np.vstack([q,P[:1] if closed else P[-1:]]); q=q[np.r_[True,np.linalg.norm(np.diff(q,axis=0),axis=1)>1e-6]]
    L=np.r_[0,np.cumsum(np.linalg.norm(np.diff(q,axis=0),axis=1))]; k=max(2,int(round(L[-1]/step))); u=np.linspace(0,L[-1],k+1)
    r=np.stack([np.interp(u,L,q[:,0]),np.interp(u,L,q[:,1])],1); return r[:-1] if closed else r
main=[(-960,-900),(-925,-520),(-965,-120),(-905,330),(-770,740),(-470,1075),(-50,1190),(400,1120),(800,1160),(1130,920),(1235,480),(1170,60),(985,-330),(650,-480),(400,-800),(190,-1150),(-280,-1230),(-700,-1160)]
R=[ # name, points, closed, half width, kind, smoothing
 ('main',main,True,5.6,'asphalt',34),
 ('st_x1',[(-470,-892),(-470,-668)],False,4.0,'cobble',20),('st_x2',[(-350,-892),(-350,-668)],False,4.0,'cobble',20),('st_x3',[(-230,-892),(-230,-668)],False,4.0,'cobble',20),
 ('st_z1',[(-472,-890),(-228,-890)],False,4.0,'cobble',20),('st_z2',[(-472,-780),(-228,-780)],False,4.2,'cobble',20),('st_z3',[(-472,-670),(-228,-670)],False,4.0,'cobble',20),
 ('cross',[(-950,-20),(-620,70),(-280,300),(40,345),(330,260),(720,130),(1172,70)],False,5.0,'asphalt',30),
 ('volcano',[(1010,-300),(1225,-440),(1375,-760),(1290,-1130),(985,-1290),(690,-1160),(610,-880),(760,-700),(985,-690),(1130,-820),(1150,-1000),(1040,-1130)],False,4.6,'asphalt',16),
 ('north',[(-940,-560),(-760,-700),(-600,-780),(-470,-780)],False,4.6,'asphalt',22),
 ('north2',[(-230,-780),(-60,-760),(170,-790),(405,-790)],False,4.6,'asphalt',22),
 ('spine',[(-350,-670),(-340,-480),(-230,-260),(-170,-20),(-175,180),(-130,335)],False,5.0,'asphalt',24),
 ('farm',[(45,345),(130,560),(60,820),(110,1000),(60,1190)],False,4.6,'asphalt',22),
 ('desert',[(1215,360),(1010,430),(800,420),(690,610),(790,830),(960,900),(1165,850)],False,4.6,'dirt',14),
 ('desert2',[(720,130),(700,330),(690,610),(560,820),(430,1115)],False,4.2,'dirt',14),
 ('jungle',[(-790,700),(-600,700),(-430,800),(-330,960),(-150,1010),(-60,1185)],False,4.2,'dirt',12),
 ('jungle2',[(-600,72),(-560,330),(-640,520),(-600,700)],False,4.2,'dirt',12),
 ('beach',[(-940,150),(-1010,240),(-1030,420),(-985,600),(-835,640)],False,4.2,'dirt',14),
 ('fest_in',[(-175,170),(-90,160),(-20,215)],False,4.6,'asphalt',20),
]
def sample(F,P): return map_coordinates(F,[(P[:,1]+H0)/C,(P[:,0]+H0)/C],order=1,mode='nearest')
prot=np.zeros((N,N)); rdist=np.full((N,N),1e4); roads=[]; grid=np.c_[X.ravel(),Z.ravel()]
def smooth_profile(y,sig,closed):
    k=sig/2.0; return gaussian_filter(y,k,mode='wrap' if closed else 'nearest')
for name,P,closed,hw,kind,sig in R:
    P=cr_spline(P,closed) if len(P)>2 else cr_spline([P[0],((P[0][0]+P[1][0])/2,(P[0][1]+P[1][1])/2),P[1]],False)
    y=sample(h,P); md='wrap' if closed else 'nearest'; pin=sample(rdist,P)<3.0; lim={'volcano':.17,'main':.10,'cross':.10}.get(name,.15)
    while True:         # widen the smoothing until the grade is drivable; junction heights stay pinned
        base=np.maximum(gaussian_filter(y,sig/2.,mode=md),3.0); ys=np.where(pin,y,base)
        for _ in range(600):
            ys=gaussian_filter(ys,3,mode=md); ys+=.0012*(base-ys); ys[pin]=y[pin]
        gr=np.abs(np.diff(ys)/2).max()
        if gr<lim or sig>260: break
        sig*=1.3
    ys=np.where(pin,y,gaussian_filter(ys,1.5,mode=md))
    t=cKDTree(P); lo,hi=P.min(0)-60,P.max(0)+60; m_=((X>lo[0])&(X<hi[0])&(Z>lo[1])&(Z<hi[1])).ravel(); idx=np.nonzero(m_)[0]
    d,i=t.query(grid[idx],distance_upper_bound=60); ok=np.isfinite(d); idx,d,i=idx[ok],d[ok],i[ok]
    # interpolate the profile between samples for a smooth bed
    q=grid[idx]; n_=len(P); 
    def seg(i0,i1):
        a_,b_=P[i0],P[i1]; e=b_-a_; tt=np.clip(((q-a_)*e).sum(1)/((e*e).sum(1)+1e-9),0,1); return np.linalg.norm(q-a_-e*tt[:,None],axis=1),ys[i0]*(1-tt)+ys[i1]*tt
    if closed: d1,y1=seg(i,(i+1)%n_); d2,y2=seg((i-1)%n_,i)
    else: d1,y1=seg(i,np.minimum(i+1,n_-1)); d2,y2=seg(np.maximum(i-1,0),i)
    dd=np.minimum(d1,d2); yy=np.where(d1<d2,y1,y2)
    hf=h.ravel(); pf=prot.ravel(); cur=hf[idx]; flat=hw+3.2; bw=np.clip(np.abs(cur-yy)*1.6,9,45)
    ww=1-np.clip((dd-flat)/bw,0,1); ww=ww*ww*(3-2*ww); ww*=1-pf[idx]; hf[idx]=cur*(1-ww)+yy*ww; h=hf.reshape(N,N)
    pp=1-np.clip((dd-hw-1.0)/2.2,0,1); pf[idx]=np.maximum(pf[idx],pp); prot=pf.reshape(N,N)
    rf=rdist.ravel(); rf[idx]=np.minimum(rf[idx],dd-hw); rdist=rf.reshape(N,N)
    roads.append(dict(name=name,P=P,closed=closed,hw=hw,kind=kind))
# ------------------------------------------------------------------ normals, masks
gz,gx=np.gradient(h,C); nn=np.dstack([-gx,np.ones_like(h),-gz]); nn/=np.linalg.norm(nn,axis=2,keepdims=True); slope=1-nn[...,1]
sand=np.maximum(ss(5.2,3.2,h+n3*1.2)*ss(330,150,inland),D*ss(.05,-.25,m)*ss(.1,.6,noise(11,200,4)+.55*ss(780,1000,Z)*2))
forest=J*ss(3,6,h)*(1-sand)
volc=ss(620,330,r+n2*70)
grass=(1-D)*(1-sand)*(1-forest)*(1-volc)*ss(3.2,6,h)*np.clip(.62+.55*noise(12,130,4),0,1)*ss(.22,.10,slope)
town=ss(190,150,np.maximum(np.abs(X+350),np.abs(Z+780)*1.02)); grass*=1-town; 
fest=ss(175,140,dist(60,110)); 
ctrl=np.dstack([sand,grass,forest,volc])
near=ss(3.5,.5,rdist)[...,None]; ctrl=ctrl*(1-near*np.array([.4,.9,.8,.5]))
ctrl/=np.maximum(ctrl.sum(2,keepdims=True),1)
Image.fromarray((np.clip(ctrl,0,1)*255+.5).astype('uint8'),'RGBA').save(OUT+'ctrl.png')
rm=ss(1.0,-1.2,rdist)
Image.fromarray((np.dstack([nn[...,0]*.5+.5,nn[...,2]*.5+.5,rm,town])*255+.5).astype('uint8'),'RGBA').save(OUT+'tn.png')
# macro tint: large scale colour variation, cavity darkening, damp shoreline
cav=np.clip((gaussian_filter(h,14)-h)/9,-1,1); cav2=np.clip((gaussian_filter(h,4)-h)/2.2,-1,1); v=1+.12*noise(21,300,4)+.10*noise(22,60,4)-.24*np.maximum(cav,0)+.10*np.maximum(-cav,0)-.16*np.maximum(cav2,0); warm=.07*noise(23,420,3)
strata=D*ss(.12,.3,slope)*(.16*np.sin(h*1.05+n2*2)+.09*np.sin(h*2.9)); v=v+strata
mac=np.dstack([v*(1+warm),v,v*(1-warm)])*.5*(1-.35*ss(1.3,.2,h)*(h>-2))[...,None]
Image.fromarray((np.clip(mac,0,1)*255).astype('uint8')).resize((1024,1024),Image.LANCZOS).save(OUT+'macro.png')
h.astype('<f4').tofile(OUT+'height.bin')
np.savez('/opt/tools/world.npz',h=h,slope=slope,rdist=rdist,ctrl=ctrl,J=J,D=D,volc=volc,inland=inland,town=town,m=m)
json.dump([dict(name=r_['name'],P=np.round(r_['P'],2).tolist(),closed=r_['closed'],hw=r_['hw'],kind=r_['kind']) for r_ in roads],open('/opt/tools/roads.json','w'))
# ------------------------------------------------------------------ minimap
sh=np.clip(.62+.9*(nn[...,0]*-.5+nn[...,2]*-.5),.2,1.25)[...,None]; dirt=1-ctrl.sum(2)
col=sum(ctrl[...,i][...,None]*np.array(c_) for i,c_ in enumerate(((224,200,150),(128,146,84),(66,98,56),(92,82,78))))+dirt[...,None]*np.array((188,148,106))
col=np.where((h<0)[...,None],np.array((52,120,150))*(1+np.clip(h,-20,0)/50)[...,None],col*sh); col=np.where((h>300)[...,None],np.array((235,238,242))*sh,col)
im=Image.fromarray(np.clip(col,0,255).astype('uint8')); d_=ImageDraw.Draw(im)
for pas in (0,1):
    for r_ in roads:
        q=[((x+H0)/C,(z+H0)/C) for x,z in r_['P']]; q=q+q[:1] if r_['closed'] else q; wd=r_['hw']*2/C
        d_.line(q,fill=((30,32,38) if pas==0 else {'asphalt':(245,245,245),'cobble':(230,215,195),'dirt':(232,190,130)}[r_['kind']]),width=int(wd+(4 if pas==0 else 0)),joint='curve')
im.resize((1024,1024),Image.LANCZOS).save(OUT+'map.png')
for r_ in roads:
    y=sample(h,r_['P']); print(r_['name'],len(r_['P'])*2,'m  h',y.min().round(1),y.max().round(1),'max grade',np.abs(np.diff(y)/2).max().round(2))
