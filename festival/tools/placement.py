"""Road ribbons (Blender mesh -> roads.glb), object placement, colliders, races, GPS graph."""
import numpy as np, json, os, sys, math, heapq
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))+'/../blender')
from scipy.ndimage import map_coordinates, gaussian_filter1d
from scipy.spatial import cKDTree
HERE=os.path.dirname(os.path.abspath(__file__)); OUT=HERE+'/../game/assets/world/'
W=np.load('/opt/tools/world.npz'); h=W['h']; N=h.shape[0]; H0=1536.; C=2.
roads=json.load(open('/opt/tools/roads.json')); rng=np.random.default_rng(11)
for r in roads: r['P']=np.array(r['P'])
def S(F,x,z):
    if np.ndim(x)==0:
        a=min(max((x+H0)/C,0),N-1.001); b=min(max((z+H0)/C,0),N-1.001); i=int(a); j=int(b); u=a-i; v=b-j
        return [(F[j,i]*(1-u)+F[j,i+1]*u)*(1-v)+(F[j+1,i]*(1-u)+F[j+1,i+1]*u)*v]
    return map_coordinates(F,[(np.atleast_1d(z)+H0)/C,(np.atleast_1d(x)+H0)/C],order=1,mode='nearest')
def tri_h(x,z):
    """height on the same triangle split the physics height map uses"""
    fx=np.clip((np.asarray(x)+H0)/C,0,N-1.001); fz=np.clip((np.asarray(z)+H0)/C,0,N-1.001); i=fx.astype(int); j=fz.astype(int); u,v=fx-i,fz-j; a,b,c,d=h[j,i],h[j,i+1],h[j+1,i],h[j+1,i+1]
    return np.where(u+v<=1,a+(b-a)*u+(c-a)*v,d+(c-d)*(1-u)+(b-d)*(1-v))
Y=lambda x,z:float(S(h,x,z)[0])
def tang(P,closed): 
    T=(np.roll(P,-1,0)-np.roll(P,1,0)) if closed else np.gradient(P,axis=0); return T/np.linalg.norm(T,axis=1,keepdims=True)
def curv(P,closed,s=4):
    T=tang(P,closed); a=np.unwrap(np.arctan2(T[:,1],T[:,0])); k=np.gradient(a)/2.0; return gaussian_filter1d(k,s,mode='wrap' if closed else 'nearest')
for r in roads: r['T']=tang(r['P'],r['closed']); r['R']=np.stack([-r['T'][:,1],r['T'][:,0]],1); r['K']=curv(r['P'],r['closed'])     # R = right hand side (x,z)
# ------------------------------------------------------------------ ribbons
def ribbons():
    import bpy
    bpy.ops.wm.read_factory_settings(use_empty=True); order={r['name']:i for i,r in enumerate(roads)}; nt=0
    for r in roads:
        P,R,hw=r['P'],r['R'],r['hw']; n=len(P); lift=.050-.0022*order[r['name']]+(-.012 if r['kind']=='dirt' else 0)
        lat=np.array([-hw-2.0,-hw-.9,-hw-.05,-hw*.5,0,hw*.5,hw+.05,hw+.9,hw+2.0]); drop=np.array([-.42,-.03,0,0,0,0,0,-.03,-.42]); st=1 if np.abs(r['K']).max()>.03 else 1
        idx=list(range(0,n,2))+([0] if r['closed'] else ([n-1] if (n-1)%2 else [])); L=np.r_[np.arange(0,n,2),(n if r['closed'] else n-1)][:len(idx)]*2.0
        for s in range(0,len(idx)-1,32):
            ii=idx[s:s+33]; ll=L[s:s+33]; V=[];U=[];F=[]
            for a,l in zip(ii,ll):
                X=P[a,0]+R[a,0]*lat; Z=P[a,1]+R[a,1]*lat; y=np.maximum(tri_h(X,Z),0)+lift+drop
                for k in range(9): V.append((X[k],-Z[k],y[k])); U.append((lat[k],l))
            for a in range(len(ii)-1):
                for k in range(8): b=a*9+k; F.append((b,b+9,b+10,b+1))
            c=np.mean(V,0); V=np.array(V)-c; me=bpy.data.meshes.new('m'); me.from_pydata([tuple(v) for v in V],[],F); 
            me.polygons.foreach_set('use_smooth',[True]*len(F)); uv=me.uv_layers.new(name='UV'); uv.data.foreach_set('uv',np.array(U)[np.array(F).ravel()].ravel())
            if me.polygons[0].normal.z<0: me.flip_normals()
            m=bpy.data.materials.get(f"{r['kind']}_{hw}") or bpy.data.materials.new(f"{r['kind']}_{hw}"); me.materials.append(m)
            o=bpy.data.objects.new(f"{r['kind']}_{hw}__{r['name']}_{s}",me); o.location=c; bpy.context.collection.objects.link(o); nt+=len(F)*2
    bpy.ops.export_scene.gltf(filepath=OUT+'roads.glb',export_animations=False,export_image_format='NONE'); print('road tris',nt)
# ------------------------------------------------------------------ placement helpers
I={}; COL=[]        # COL: box colliders [x,y,z,rot,hx,hy,hz]
def put(t,x,z,rot=0.,s=1.,tint=0.,y=None): I.setdefault(t,[]).append((x,Y(x,z) if y is None else y,z,rot,s,tint))
def face(dx,dz): return math.atan2(dx,dz)
def box(x,z,rot,hx,hy,hz,y=None): COL.append((x,(Y(x,z) if y is None else y)+hy,z,rot,hx,hy,hz))
def off(x,z,rot,lx,lz): return x+lx*math.cos(rot)+lz*math.sin(rot), z-lx*math.sin(rot)+lz*math.cos(rot)       # local -> world for a yaw
occ=[]            # occupied discs (x,z,r)
def free(x,z,r): return all((x-a)**2+(z-b)**2>(r+c)**2 for a,b,c in occ)
RD=W['rdist']
def road_at(name,x,z):
    r=[q for q in roads if q['name']==name][0]; i=int(np.argmin(np.hypot(r['P'][:,0]-x,r['P'][:,1]-z))); return r,i
# ---- town
DIM=dict(house_a=(10,9),house_b=(8,9),house_c=(13,10),house_d=(9,8),house_e=(12,10),house_f=(9,9)); rects=[]
def house(t,x,z,rot):
    w,d=DIM[t]; cs=[off(x,z,rot,a*w/2,b*d/2) for a in(-1,0,1) for b in(-1,0,1)]
    if min(S(RD,*c)[0] for c in cs)<1.5: return False
    R=max(w,d)*.5; me=np.array(cs)
    for (x2,z2,rot2,w2,d2) in rects:
        c,s=math.cos(rot2),math.sin(rot2); dx,dz=me[:,0]-x2,me[:,1]-z2; lx=dx*c-dz*s; lz=dx*s+dz*c
        if ((np.abs(lx)<w2/2+.15)&(np.abs(lz)<d2/2+.15)).any(): return False
    rects.append((x,z,rot,w,d)); put(t,x,z,rot,1,rng.uniform()); H={'house_a':8.2,'house_b':8.5,'house_c':11.8,'house_d':5.5,'house_e':8.2,'house_f':11.8}[t]; box(x,z,rot,w/2,H/2,d/2); occ.append((x,z,R)); return True
chx,chz=-410,-745; rects.append((chx,chz+3,0,20,40)); rects.append((-410,-706,0,64,52)); put('church',chx,chz,0,1,.12); box(chx,chz,0,5.2,6.5,15); box(chx-6.6,chz+13.4,0,2.2,12,2.2); box(chx+6.6,chz+13.4,0,2.2,12,2.2); occ.append((chx,chz,22)); put('fountain',-410,-704); box(-410,-704,0,3.2,.5,3.2); box(-410,-704,.785,3.2,.5,3.2); occ.append((-410,-704,8))
names=list(DIM); hn=0
for r in roads:
    if not r['name'].startswith('st_'): continue
    P,R=r['P'],r['R']; Lm=len(P)*2
    for sd in (-1,1):
        s=1.0
        while s<Lm-4:
            t=names[rng.integers(6)]; w,d=DIM[t]; k=int(min((s+w/2)/2,len(P)-1)); rr=sd*R[k]; c=P[k]+rr*(r['hw']+2.1+d/2); rot=face(*(-rr))
            if house(t,c[0],c[1],rot): s+=w+rng.uniform(0,.5); hn+=1
            else: s+=2.0
    for k in range(6,len(P)-4,8):
        for sd in (-1,1):
            c=P[k]+R[k]*sd*(r['hw']+1.0)
            if S(RD,*c)[0]>.7: put('lamp',c[0],c[1],face(*r['T'][k]))
    for k in range(10,len(P)-8,14): c=P[k]; put('bunting',c[0],c[1],math.atan2(-R[k][1],R[k][0]),1.02)
for i in range(10):
    a=2*math.pi*i/10; put('bench',-410+7.5*math.cos(a),-704+7.5*math.sin(a),face(-math.cos(a),-math.sin(a)))
for i in range(6): put('stall',-436+3.9*i if i<3 else -395+3.9*(i-3),-686,math.pi)
for x in (-440,-428,-392,-380):
    for z in (-716,-694): put('palm_a' if (x+z)%4 else 'palm_b',x,z,rng.uniform(0,6),.95); occ.append((x,z,2))
# ---- festival
fx,fz=60,120
put('stage',60,42,0); box(60,42,0,13.5,1,7.2); box(60,48,0,9.5,6,.6); [box(60+s*16.5,46.5,0,2.8,5,.4) for s in(-1,1)]; occ+= [(60,42,24)]
def ring(cx,cz,hx,hz,t='barrier',st=2.3):
    for x in np.arange(-hx,hx+.1,st): put(t,cx+x,cz+hz,0)
    for z in np.arange(-hz,hz+.1,st):
        for s in (-1,1): put(t,cx+s*hx,cz+z,math.pi/2)
    box(cx,cz+hz,0,hx+1,.6,.12); [box(cx+s*hx,cz,0,.12,.6,hz+1) for s in(-1,1)]
ring(60,74,24,18); occ.append((60,74,32))
for i in range(620):
    x,z=60+rng.uniform(-22.5,22.5),57+rng.uniform(0,34)*rng.uniform(.6,1); put(['person_a','person_b','person_c'][rng.integers(3)],x,z,math.pi+rng.normal(0,.25),rng.uniform(.93,1.08),rng.uniform())
put('ferris_base',150,72,-.5); put('ferris_wheel',150,72,-.5,y=Y(150,72)+16); box(150,72,-.5,9,1,4.5); occ.append((150,72,14))
for i in range(12):
    x,z=112+(i%4)*15,132+(i//4)*16; put('tent',x,z,0,1,rng.uniform()); [box(x+a*6,z+b*6,0,.1,1.5,.1) for a in(-1,1) for b in(-1,1)]; occ.append((x,z,9))
for i,(x,z,a) in enumerate(((2,130,.4),(14,133,.2),(27,134,0),(88,128,-.2))): put('truck',x,z,a); box(x,z,a,3.6,1.5,1.2); occ.append((x,z,4))
for i in range(9): x,z=175+(i%3)*7.5,95+(i//3)*3.2; put('container',x,z,.0,1,rng.uniform()); box(x,z,0,3.05,1.3,1.25); occ.append((x,z,4))
for i in range(4): put('container',175+i*7,101,0,1,rng.uniform(),y=Y(175+i*7,101)+2.6)
for x,z in ((22,98),(98,98),(-40,170),(100,215),(200,150),(10,60)): put('lighttower',x,z,face(fx-x,fz-z)); box(x,z,0,.8,5,.8); occ.append((x,z,2))
cr,gi=road_at('cross',20,345); gp,gt,gr=cr['P'][gi],cr['T'][gi],cr['R'][gi]; put('gate',*gp,face(*gt)); [box(*(gp+gr*s*9),face(*gt),1.1,3.5,1.4) for s in(-1,1)]
for d in (-46,-26,26,46):
    j=gi+d//2; p,rr=cr['P'][j],cr['R'][j]; c=p-rr*14.5; rot=face(*rr); put('stand',*c,rot,1,0,y=Y(*p)); box(*c,rot,8,1.4,2.8,y=Y(*p)); occ.append((*c,10))
    for k in range(6):
        for m in range(15):
            if rng.uniform()<.8: x,z=off(c[0],c[1],rot,-7.3+m*1.04+rng.normal(0,.08),2.0-.85*k); put(['person_a','person_b','person_c'][rng.integers(3)],x,z,rot+rng.normal(0,.2),rng.uniform(.95,1.05),rng.uniform(),y=Y(*p)+.30+.42*k)
for d in range(-60,61,6):
    if abs(d)<8: continue
    p,rr=cr['P'][gi+d//2],cr['R'][gi+d//2]
    put('flagpole',*(p-rr*9.2),face(*cr['T'][gi]),1,rng.uniform()); put('flagpole',*(p+rr*9.2),face(*cr['T'][gi]),1,rng.uniform())
fr,_=road_at('fest_in',0,0)
for k in range(8,len(fr['P'])-6,6):
    for s in(-1,1): put('flagpole',*(fr['P'][k]+fr['R'][k]*s*7),0,1,rng.uniform())
for x,z in ((-30,232),(-10,235),(8,228),(40,225),(70,222)): put('umbrella',x,z,rng.uniform(0,6))
for i in range(26): a=rng.uniform(0,6.28); x,z=-20+17*math.cos(a),205+17*math.sin(a); put('cone',x,z) if S(RD,x,z)[0]>.5 else 0
for i in range(14): put('hay',30+i*1.7,205,rng.normal(0,.1))
for x,z,hh,t in ((-60,60,0,.1),(210,200,0,.5),(-300,420,70,.2),(320,-120,110,.8),(-560,-330,90,.35),(120,-420,130,.62),(520,420,95,.95),(-20,820,120,.05),(860,330,120,.45),(-760,300,80,.7),(-150,-980,100,.25),(330,180,60,.55)): put('balloon',x,z,rng.uniform(0,6),1.0 if hh==0 else 1.25,t,y=Y(x,z)+hh); occ.append((x,z,4)) if hh==0 else 0
# ---- landmarks
put('lighthouse',-1120,-650); box(-1120,-650,0,2.2,8,2.2); put('pyramid',-560,1235,.3); box(-560,1235,.3,15.2,1.6,15.2)
for i in range(1,7): s=(30-3.7*i)/2; box(-560,1235,.3,s,1.6,s,y=Y(-560,1235)+3*i)
occ+=[(-560,1235,30),(-1120,-650,5)]
gr_,gi_=road_at('north2',150,-790); p=gr_['P'][gi_]-gr_['R'][gi_]*17; rot=face(*gr_['R'][gi_]); put('gas',*p,rot); [box(*off(*p,rot,x,0),rot,1.3,2.5,.7) for x in(-4.5,4.5)]; box(*off(*p,rot,0,-9.5),rot,6,2,2.6); occ.append((*p,16))
for x,z in ((-1040,-120),(-1035,-90),(-1052,300)): put('boat',x,z,rng.uniform(0,6)); 
cx=float(np.interp(-250,np.arange(N)*C-H0,W['inland'][:,0]*-1-H0)); px=-1536-float(W['inland'][int((-250+H0)/C),0]); put('pier',px-12,-250,math.pi/2,y=.2); box(px-12,-250,math.pi/2,1.5,.85,20,y=.2) 
for z in np.arange(-420,60,16.):
    x=-1536-float(W['inland'][int((z+H0)/C),0])+22+rng.uniform(-5,5)
    if S(RD,x,z)[0]>8: put('umbrella',x,z,rng.uniform(0,6))
for i,(x,z) in enumerate(((-250,-1390),(-60,-1400),(130,-1385),(-440,-1380),(330,-1395),(520,-1380))): put('turbine_base',x,z,.2); put('turbine_rotor',x,z,.2,1,rng.uniform(),y=Y(x,z)+48.6); box(x,z,0,1.4,20,1.4); occ.append((x,z,4))
for x,z in ((230,560),(640,300),(-60,-600)): put('watertower',x,z); box(x,z,0,2.2,5,2.2); occ.append((x,z,4))
# ---- roadside furniture
for r in roads:
    P,T,R,K=r['P'],r['T'],r['R'],r['K']; n=len(P); hw=r['hw']
    if r['name'] in('main','volcano','cross','north2'):
        k=0
        while k<n-2:
            for sd in(-1,1):
                edge=P[k]+R[k]*sd*(hw+1.5); far=P[k]+R[k]*sd*(hw+13); drop=Y(*P[k])-Y(*far)
                sharp=K[k]*-sd*1>.012 if False else (-sd*K[k])>.011
                if S(RD,*edge)[0]>1.2 and (drop>4.2 or (sharp and drop>1.2)): 
                    t=T[k]; nrm=-R[k]*sd; rot=face(*nrm); put('guardrail',*edge,rot,1,0,y=Y(*P[k])-.02); box(*edge,rot,2.05,.5,.12,y=Y(*P[k])-.1)
            k+=2
    last=-99
    if r['kind']!='cobble':
        for k in range(0,n):
            if abs(K[k])>.021 and k-last>7:
                sd=-np.sign(K[k]); c=P[k]+R[k]*sd*(hw+2.6)
                if S(RD,*c)[0]>2.2: put('chevron',*c,face(*(-T[k]*.8-R[k]*sd*.6)),1,0) ; last=k
    if r['name']=='main':
        for k in range(0,n,10):
            if P[k][0]<-780 and abs(P[k][1])<1150:
                for sd in(-1,1):
                    c=P[k]+R[k]*sd*(hw+4.2)+rng.normal(0,.5,2)
                    if S(RD,*c)[0]>3 and Y(*c)>1.5: put('palm_a' if rng.uniform()<.6 else 'palm_b',*c,rng.uniform(0,6.28),rng.uniform(.9,1.15)); occ.append((*c,2.5))
    if r['name'] in('north','spine','farm'):
        for k in range(12,n-8,18): c=P[k]+R[k]*(hw+5.5); (put('pole',*c,math.atan2(-R[k][1],R[k][0])),box(*c,0,.15,4,.15),occ.append((*c,1.5))) if S(RD,*c)[0]>4 else 0
    if r['name'] in('farm','spine'):
        for k in range(8,n-6,2):
            for sd in(-1,1):
                c=P[k]+R[k]*sd*(hw+8.5)
                if S(RD,*c)[0]>7 and np.sin(k*.05*sd+sd)>-.2 and free(*c,3): put('wall4' if sd>0 else 'fence4',*c,math.atan2(-T[k][1],T[k][0])); box(*c,math.atan2(-T[k][1],T[k][0]),2.02,.55,.25) if sd>0 else 0
# agave fields
for (x0,x1,z0,z1) in ((175,330,560,740),(170,300,850,1010),(-190,-20,600,740)):
    for x in np.arange(x0,x1,5.2):
        for z in np.arange(z0,z1,3.4):
            c=(x+rng.normal(0,.2),z+rng.normal(0,.2)); 
            if S(RD,*c)[0]>10 and S(W['slope'],*c)[0]<.06: put('agave',*c,rng.uniform(0,6),rng.uniform(.85,1.25))
# events furniture -------------------------------------------------------
RAMPS=[('north','Fener Uçuşu',-775,-655,(-.80,.60)),('desert','Çöl Kartalı',905,300,(1,.12)),('beach','Kumsal Sıçrayışı',-1012,-20,(.05,1)),('hill','Vadi Atlayışı',420,30,(.98,-.2)),('jng','Orman Fırlatması',-330,560,(-.3,1))]
ev=dict(ramps=[],boards=[],radars=[],zones=[])
for key,nm,x,z,d in RAMPS:
    d=np.array(d)/np.linalg.norm(d); rot=math.atan2(-d[0],-d[1]); y=min(Y(x-d[0]*5,z-d[1]*5),Y(x,z)+.6); put('ramp',x,z,rot,1,0,y=y); ev['ramps'].append(dict(name=nm,x=x,y=y,z=z,dx=float(d[0]),dz=float(d[1]))); [occ.append((x+d[0]*t,z+d[1]*t,9)) for t in range(-60,120,8)]
for rn,t,nm in (('main',.115,'Sahil Radarı'),('main',.62,'Çöl Düzlüğü Radarı'),('cross',.80,'Festival Radarı'),('volcano',.33,'Volkan Radarı'),('spine',.45,'Vadi Radarı')):
    r=[q for q in roads if q['name']==rn][0]; k=int(len(r['P'])*t); c=r['P'][k]+r['R'][k]*(r['hw']+1.8); put('radar',*c,face(*(-r['T'][k]))); p=r['P'][k]; ev['radars'].append(dict(name=nm,x=float(p[0]),y=Y(*p),z=float(p[1]),r=r['hw']+5))
for rn,a,b,nm in (('volcano',.70,.98,'Krater Drifti'),('desert',.30,.62,'Kanyon Drifti'),('jungle',.25,.75,'Orman Drifti'),('main',.86,.93,'Kuzey Virajı')):
    r=[q for q in roads if q['name']==rn][0]; i,j=int(len(r['P'])*a),int(len(r['P'])*b); ev['zones'].append(dict(name=nm,pts=[[round(float(x),1),round(Y(x,z),1),round(float(z),1)] for x,z in r['P'][i:j:4]],hw=r['hw']))
nb=0
while nb<25:
    x,z=rng.uniform(-1000,1300),rng.uniform(-1200,1250); d=S(RD,x,z)[0]
    if 9<d<60 and Y(x,z)>3 and S(W['slope'],x,z)[0]<.05 and free(x,z,4) and all((x-b['x'])**2+(z-b['z'])**2>230**2 for b in ev['boards']): rot=rng.uniform(0,6.28); put('bonus',x,z,rot); ev['boards'].append(dict(x=x,y=Y(x,z),z=z)); occ.append((x,z,5)); nb+=1
# ---- vegetation scatter
ox=np.array(occ); ot=cKDTree(ox[:,:2])
def scatter(n,prob,types,rmin,road,smax=.16,scale=(.8,1.25),solid=0.,store=None,lo=1.2):
    x=rng.uniform(-1200,1520,n);z=rng.uniform(-1520,1520,n); p=prob(x,z); k=(rng.uniform(size=n)<p)&(S(RD,x,z)>road)&(S(W['slope'],x,z)<smax)&(S(h,x,z)>lo); x,z=x[k],z[k]
    d,i=ot.query(np.c_[x,z]); k=d>ox[i,2]+rmin; x,z=x[k],z[k]; keep=[]; g={}
    for a,b in zip(x,z):
        c=(int(a//rmin),int(b//rmin)); 
        if any((a-q[0])**2+(b-q[1])**2<rmin*rmin for i in(-1,0,1) for j in(-1,0,1) for q in g.get((c[0]+i,c[1]+j),())): continue
        g.setdefault(c,[]).append((a,b)); keep.append((a,b))
    for a,b in keep: put(types[rng.integers(len(types))],a,b,rng.uniform(0,6.28),rng.uniform(*scale),rng.uniform())
    return len(keep)
J=lambda x,z:S(W['ctrl'][...,2],x,z); G=lambda x,z:S(W['ctrl'][...,1],x,z); D=lambda x,z:S(W['D'],x,z); TW=lambda x,z:S(W['town'],x,z); SD=lambda x,z:S(W['ctrl'][...,0],x,z)
from numpy import sin
clump=lambda x,z:np.clip(.5+.9*sin(x/61+1.3*sin(z/83))*sin(z/57+1.1*sin(x/71)),0,1)
fest=lambda x,z:np.hypot(x-60,z-120)<185
print('trees J',scatter(52000,lambda x,z:J(x,z)*.85,['tree_a','tree_b','tree_a','palm_b'],6.5,3.2,.2,(.8,1.3)))
print('fern',scatter(42000,lambda x,z:J(x,z)*.85,['fern','fern','bush_a'],3.6,1.4,.3,(.8,1.6)))
print('trees G',scatter(26000,lambda x,z:(G(x,z)*clump(x,z)**2*.85+.05*(1-D(x,z)))*(1-TW(x,z))*(~fest(x,z)),['tree_c','tree_c','tree_a'],8.5,4,.17,(.8,1.35)))
print('bush G',scatter(32000,lambda x,z:(G(x,z)*.7+.2)*(1-D(x,z))*clump(x+40,z)*(1-TW(x,z))*(~fest(x,z)),['bush_b','bush_a','bush_b'],4.4,1.8,.22,(.7,1.5)))
print('cactus',scatter(14000,lambda x,z:D(x,z)*.5*(1-.7*SD(x,z)),['cactus_a','cactus_b','cactus_a'],10,2.6,.09,(.75,1.35)))
print('dry',scatter(16000,lambda x,z:D(x,z)*.5*(1-.8*SD(x,z)),['bush_b','prickly','agave','bush_b'],6,1.6,.12,(.8,1.4)))
print('palms',scatter(9000,lambda x,z:SD(x,z)*(1-D(x,z))*.5*(S(h,x,z)>2.2),['palm_a','palm_b'],10,4,.08,(.85,1.2)))
print('rocks',scatter(9000,lambda x,z:.25*D(x,z)+.35*S(W['volc'],x,z)+.03,['rock_a','rock_a','rock_b'],13,6,.25,(.6,1.5)))
print('stones',scatter(12000,lambda x,z:.4*D(x,z)+.4*S(W['volc'],x,z)+.08,['rock_c'],6,1.2,.35,(.7,1.9)))
# ------------------------------------------------------------------ graph + races
nodes=[];adj={}; rid=[]
for ri,r in enumerate(roads):
    P=r['P']; idx=list(range(0,len(P),4)); idx=idx+[len(P)-1] if (not r['closed'] and idx[-1]!=len(P)-1) else idx; base=len(nodes)
    for k in idx: nodes.append((*P[k],)); rid.append(ri)
    for a in range(len(idx)-1+(1 if r['closed'] else 0)): i,j=base+a,base+(a+1)%len(idx); w=float(np.hypot(*np.subtract(nodes[i],nodes[j]))); adj.setdefault(i,{})[j]=w; adj.setdefault(j,{})[i]=w
NP=np.array(nodes); rid=np.array(rid); nl=0
for ri in range(len(roads)):
    a=np.nonzero(rid==ri)[0]; b=np.nonzero(rid!=ri)[0]; ends=[a[0],a[-1]] if not roads[ri]['closed'] else []
    for e in ends:
        d=np.hypot(*(NP[b]-NP[e]).T)
        for rj in set(rid[b]):       # nearest node on every road that touches this end
            m=b[rid[b]==rj]; dd=np.hypot(*(NP[m]-NP[e]).T); q=m[np.argmin(dd)]
            if dd.min()<9: adj[e][q]=adj[q][e]=float(dd.min()); nl+=1
# explicit crossings of through roads
for a in range(len(nodes)):
    for b in np.nonzero((np.hypot(*(NP-NP[a]).T)<4.2)&(rid!=rid[a]))[0]: adj[a][int(b)]=adj[int(b)][a]=float(np.hypot(*(NP[a]-NP[b])))+.1
def path(a,b,ban=()):
    dist={a:0};prev={};q=[(0,a)]
    while q:
        d,u=heapq.heappop(q)
        if u==b: break
        if d>dist[u]: continue
        for v,w in adj[u].items():
            if v in ban: continue
            if d+w<dist.get(v,1e18): dist[v]=d+w; prev[v]=u; heapq.heappush(q,(d+w,v))
    o=[b]
    while o[-1]!=a: o.append(prev[o[-1]])
    return o[::-1]
near=lambda x,z:int(np.argmin(np.hypot(NP[:,0]-x,NP[:,1]-z)))
def route(way,closed):
    w=[near(*p) for p in way]; w=w+[w[0]] if closed else w; o=[]; 
    for a,b in zip(w,w[1:]):
        try: o+=path(a,b,set(o[-12:-1]))[:-1]
        except KeyError: print('   backtrack at',NP[a].round(),NP[b].round()); o+=path(a,b)[:-1]
    if not closed: o.append(w[-1])
    P=NP[o]; P=P[np.r_[True,np.hypot(*np.diff(P,axis=0).T)>1.]]; Q=np.vstack([P,P[:1]]) if closed else P; L=np.r_[0,np.cumsum(np.hypot(*np.diff(Q,axis=0).T))]; n=int(L[-1]/6); u=np.linspace(0,L[-1],n,endpoint=not closed); R=np.stack([np.interp(u,L,Q[:,i]) for i in(0,1)],1)
    R=np.stack([gaussian_filter1d(R[:,i],1.1,mode='wrap' if closed else 'nearest') for i in(0,1)],1); return [[round(float(x),2),round(Y(x,z),2),round(float(z),2)] for x,z in R],float(L[-1])
RACES=[('fest','Festival Turu','circuit',1,[(-400,218),(-145,300),(-300,-400),(-410,-670),(-470,-720),(-560,-775),(-900,-585),(-950,-300),(-760,28)],True,'road',900,'day'),
 ('coast','Sahil Sprinti','sprint',1,[(-300,-1228),(-925,-520),(-965,-120),(-840,560)],False,'road',800,'sunset'),
 ('volcano','Volkan Tırmanışı','sprint',1,[(1040,-310),(1375,-760),(985,-1290),(610,-880),(1040,-1130)],False,'road',1200,'day'),
 ('desert','Çöl Rallisi','circuit',1,[(900,95),(1190,150),(1230,600),(1000,885),(740,740),(702,400)],True,'dirt',1000,'day'),
 ('jungle','Orman Yolu','sprint',1,[(-620,85),(-560,330),(-600,690),(-430,800),(-150,1010),(-60,1175)],False,'dirt',1100,'morning'),
 ('town','Gece Kasabası','circuit',3,[(-470,-830),(-410,-890),(-290,-890),(-230,-830),(-230,-720),(-290,-670),(-410,-670),(-470,-720)],True,'road',1000,'night'),
 ('foot','Dağ Eteği Koşusu','circuit',1,[(600,-520),(985,-330),(1170,40),(800,115),(200,310),(-120,338),(-220,-250),(-340,-600),(-230,-730),(170,-790),(420,-770)],True,'road',1800,'day'),
 ('goliath','Büyük Montella','circuit',1,[(-50,1188),(800,1160),(1235,480),(985,-330),(400,-800),(-280,-1230),(-960,-900),(-965,-120),(-770,740)],True,'road',3500,'sunset')]
rc=[]
for id_,nm,ty,laps,w,cl,cls,rew,tm in RACES: pts,L=route(w,cl); rc.append(dict(id=id_,name=nm,type=ty,laps=laps,closed=cl,cls=cls,reward=rew,time=tm,len=round(L),pts=pts)); print(id_,round(L))
json.dump(dict(races=rc,**ev,nodes=[[round(x,1),round(Y(x,z),1),round(z,1)] for x,z in nodes],edges=[[int(a),int(b)] for a in adj for b in adj[a] if a<b]),open(OUT+'events.json','w'),ensure_ascii=False,separators=(',',':'))
order=sorted(I); hdr=[[t,len(I[t])] for t in order]; dat=np.concatenate([np.array(I[t],'<f4') for t in order]); hj=json.dumps(dict(types=hdr,boxes=len(COL))).encode()
with open(OUT+'place.bin','wb') as f: f.write(np.uint32(len(hj)).tobytes()); f.write(hj); f.write(dat.astype('<f4').tobytes()); f.write(np.array(COL,'<f4').tobytes())
print(hn,'houses',{k:len(v) for k,v in I.items()},'boxes',len(COL),'links',nl)
if 'noroads' not in sys.argv: ribbons()
# overview
from PIL import Image, ImageDraw
im=Image.open(OUT+'map.png').convert('RGB').resize((1536,1536)); d=ImageDraw.Draw(im); f=lambda x,z:((x+H0)/2,(z+H0)/2)
for i,r in enumerate(rc): p=[f(a[0],a[2]) for a in r['pts']]; d.line(p,fill=[(255,0,120),(0,200,255),(255,120,0),(255,255,0),(0,255,120),(200,0,255),(0,80,255),(255,0,0)][i],width=3)
for t,c in (('tree_a',(0,60,0)),('cactus_a',(0,120,0)),('ramp',(255,0,255)),('bonus',(255,255,0)),('house_a',(255,80,80)),('house_c',(255,80,80)),('guardrail',(255,255,255))):
    for q in I.get(t,[]): x,y=f(q[0],q[2]); d.ellipse((x-1.5,y-1.5,x+1.5,y+1.5),fill=c)
im.save('/tmp/x/over.png')
