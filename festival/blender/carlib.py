"""Parametric car-body kit for Blender (bpy).
A car body is a lofted surface S(y,v).  Every shut-line, window, lamp, grille and
wheel arch is cut out of that surface exactly (iso-line clipping), then recessed,
glazed or trimmed as real geometry.  +Y is the nose, +X the right side, Z up."""
import bpy, bmesh, math, numpy as np
from mathutils import Vector, Matrix
from scipy.interpolate import PchipInterpolator, BSpline

# ---------------------------------------------------------------- materials
MATS = {
 # name: (color, metallic, roughness, emission, alpha, coat)
 'paint':   ((.75,.02,.02),.35,.32,None,1,1.0),
 'paint2':  ((.03,.03,.035),.2,.35,None,1,1.0),
 'glass':   ((.015,.02,.025),0,.03,None,.42,0),
 'lens':    ((.85,.9,.95),0,.02,None,.18,0),
 'gloss':   ((.012,.012,.014),0,.12,None,1,.6),
 'plastic': ((.03,.03,.032),0,.62,None,1,0),
 'gap':     ((.004,.004,.004),0,.9,None,1,0),
 'chrome':  ((.82,.83,.85),1,.12,None,1,0),
 'alu':     ((.45,.46,.48),1,.38,None,1,0),
 'grille':  ((.02,.02,.022),.3,.45,None,1,0),
 'head':    ((.9,.95,1),0,.2,(1,1,1),1,0),
 'drl':     ((.9,.95,1),0,.2,(1,1,1),1,0),
 'tail':    ((.55,.01,.01),0,.12,(1,.03,.02),1,.5),
 'indic':   ((.8,.3,.02),0,.2,(1,.4,.05),1,0),
 'interior':((.05,.048,.047),0,.75,None,1,0),
 'seat':    ((.30,.06,.04),0,.6,None,1,0),
 'rubber':  ((.022,.022,.023),0,.85,None,1,0),
 'rim':     ((.32,.33,.35),.95,.28,None,1,0),
 'disc':    ((.42,.40,.38),.9,.4,None,1,0),
 'caliper': ((.75,.05,.02),.1,.35,None,1,.5),
 'carbon':  ((.028,.028,.03),.2,.28,None,1,.8),
 'plate':   ((.85,.85,.82),0,.5,None,1,0),
 'suit':    ((.08,.10,.16),0,.7,None,1,0),
 'helmet':  ((.85,.86,.88),0,.2,None,1,.8),
}
def mat(n):
    m=bpy.data.materials.get(n)
    if m: return m
    c,me,ro,em,al,co=MATS[n]
    m=bpy.data.materials.new(n)
    try: m.use_nodes=True
    except Exception: pass
    b=[x for x in m.node_tree.nodes if x.type=='BSDF_PRINCIPLED'][0]
    b.inputs['Base Color'].default_value=(*c,1); b.inputs['Metallic'].default_value=me
    b.inputs['Roughness'].default_value=ro; b.inputs['Alpha'].default_value=al
    if em:
        b.inputs['Emission Color'].default_value=(*em,1); b.inputs['Emission Strength'].default_value=1.5 if n!='tail' else .6
    if co: b.inputs['Coat Weight'].default_value=co; b.inputs['Coat Roughness'].default_value=.03
    m.use_backface_culling = al>=1
    if al<1:
        try: m.surface_render_method='BLENDED'
        except Exception: pass
    return m

# ---------------------------------------------------------------- surface soup
class Soup:
    """Triangles with position, normal, (y,v) parameter."""
    def __init__(s,P,N,Q,isos=()): s.P,s.N,s.Q,s.isos=P,N,Q,tuple(isos)   # (n,3,3),(n,3,3),(n,3,2)
    def __len__(s): return len(s.P)
    def copy(s): return Soup(s.P.copy(),s.N.copy(),s.Q.copy(),s.isos)
    @staticmethod
    def cat(L):
        L=[l for l in L if len(l)]
        return Soup(*(np.concatenate([getattr(l,k) for l in L]) for k in 'PNQ')) if L else Soup(np.zeros((0,3,3)),np.zeros((0,3,3)),np.zeros((0,3,2)))
    def mirror(s):
        P=s.P[:,::-1].copy();N=s.N[:,::-1].copy();P[...,0]*=-1;N[...,0]*=-1
        return Soup(P,N,s.Q[:,::-1].copy(),s.isos)
    def refine(s,field,target=.03,it=3):
        """subdivide only the triangles that sit on the iso-line, so corners stay crisp"""
        for _ in range(it):
            if not len(s): break
            e=np.max(np.linalg.norm(s.P-np.roll(s.P,-1,1),axis=2),1)
            F=np.abs(field(s.P.reshape(-1,3),s.N.reshape(-1,3),s.Q.reshape(-1,2)).reshape(-1,3)).min(1)
            m=(e>target)&(F<e)
            if not m.any(): break
            X=np.concatenate([s.P,s.N,s.Q],2); T=X[m]; E=np.linalg.norm(T[:,:,:3]-np.roll(T[:,:,:3],-1,1),axis=2); k=np.argmax(E,1); r=np.arange(len(T))
            A,B,C=T[r,k],T[r,(k+1)%3],T[r,(k+2)%3]; M=(A+B)/2
            Z=np.concatenate([X[~m],np.stack([A,M,C],1),np.stack([M,B,C],1)]); n=Z[...,3:6]; n=n/(np.linalg.norm(n,axis=2,keepdims=True)+1e-12)
            s=Soup(Z[...,:3],n,Z[...,6:],s.isos)
        return s
    def strip(s,d,w=.0035):
        """thin band |d|<w around an iso-line"""
        s=s.refine(d,.05,8); I,O=s.split(lambda P,N,Q:d(P,N,Q)-w); A,B=I.split(lambda P,N,Q:-d(P,N,Q)-w); return A,Soup.cat([O,B])
    def cut(s,field,target=.03): return s.refine(field,target,10).split(field)
    def split(s,field):
        """-> (inside f<0, outside)"""
        if not len(s): return s,s
        X=np.concatenate([s.P,s.N,s.Q],2)
        F=field(s.P.reshape(-1,3),s.N.reshape(-1,3),s.Q.reshape(-1,2)).reshape(-1,3)
        F=np.where(np.abs(F)<1e-6,1e-6,F)
        neg=(F<0).sum(1); I=[X[neg==3]]; O=[X[neg==0]]
        for k,(one,two) in ((1,(I,O)),(2,(O,I))):
            T=X[neg==k];G=F[neg==k]
            if not len(T): continue
            lone=np.argmax(G<0,1) if k==1 else np.argmax(G>0,1)
            r=np.arange(len(T)); a,b,c=lone,(lone+1)%3,(lone+2)%3
            A,B,C=T[r,a],T[r,b],T[r,c]; fa,fb,fc=G[r,a],G[r,b],G[r,c]
            AB=A+(B-A)*(fa/(fa-fb))[:,None]; AC=A+(C-A)*(fa/(fa-fc))[:,None]
            one.append(np.stack([A,AB,AC],1)); two.append(np.stack([AB,B,C],1)); two.append(np.stack([AB,C,AC],1))
        def mk(L):
            Z=np.concatenate(L); 
            if len(Z):
                ar=np.linalg.norm(np.cross(Z[:,1,:3]-Z[:,0,:3],Z[:,2,:3]-Z[:,0,:3]),axis=1); Z=Z[ar>1e-9]
            n=Z[...,3:6]; n=n/(np.linalg.norm(n,axis=2,keepdims=True)+1e-12)
            return Soup(Z[...,:3],n,Z[...,6:],s.isos+(field,))
        return mk(I),mk(O)
    def boundary(s,tol=1e-4):
        """directed boundary edges (Pa,Pb,Na,Nb)"""
        K=np.round(s.P/tol).astype(np.int64); e={}
        for t in range(len(s.P)):
            k=[tuple(K[t,i]) for i in range(3)]
            for i in range(3):
                j=(i+1)%3
                if k[i]==k[j]: continue
                if (k[j],k[i]) in e: del e[(k[j],k[i])]
                else: e[(k[i],k[j])]=(s.P[t,i],s.P[t,j],s.N[t,i],s.N[t,j])
        E=list(e.values())
        if s.isos and E:      # real borders lie on a cutting iso-line; T-junctions inside a region do not
            A=np.array([x[0] for x in E]);B=np.array([x[1] for x in E]); nA=np.array([x[2] for x in E]); A[:,0]=np.abs(A[:,0]);B[:,0]=np.abs(B[:,0]); q=np.zeros((len(A),2)); ok=np.zeros(len(A),bool)
            for f in s.isos:
                try: ok|=(np.abs(f(A,nA,q))<1.2e-3)&(np.abs(f(B,nA,q))<1.2e-3)&(np.abs(f((A+B)/2,nA,q))<4e-3)
                except Exception: pass
            E=[x for x,k in zip(E,ok) if k]
        return E

class Builder:
    """Collects geometry per material and writes one Blender object."""
    def __init__(b,name,dissolve=1.0): b.name=name; b.dissolve=dissolve; b.T=[]     # (P(n,3,3),N,mat)
    def add(b,soup,m,offset=0.):
        if len(soup): b.T.append((soup.P+soup.N*offset,soup.N,m))
    def tris(b,P,N,m):
        if len(P): b.T.append((np.asarray(P,float),np.asarray(N,float),m))
    def walls(b,soup,d0,d1,m,vec=None,keep=None,flip=False):
        """wall ribbon along the region boundary from offset d0 to d1 (along normal or fixed vec)"""
        P=[];N=[]
        for A,B,na,nb in soup.boundary():
            if keep is not None and not keep((A+B)/2): continue
            va,vb=(na,nb) if vec is None else (vec((A+B)/2),)*2
            a0,b0,a1,b1=A+va*d0,B+vb*d0,A+va*d1,B+vb*d1
            n=np.cross(b0-a0,a1-a0); l=np.linalg.norm(n)
            if l<1e-12: continue
            n/=l
            if flip: P+=[[a0,a1,b1],[a0,b1,b0]]; N+=[[-n]*3]*2
            else: P+=[[a0,b0,b1],[a0,b1,a1]]; N+=[[n]*3]*2
        b.tris(P,N,m)
    def obj(b,obj):
        """bake a (modified) blender object's evaluated mesh in"""
        dg=bpy.context.evaluated_depsgraph_get(); dg.update(); ev=obj.evaluated_get(dg); me=ev.to_mesh(); me.calc_loop_triangles()
        M=np.array(obj.matrix_world); R=np.linalg.inv(M[:3,:3]).T
        V=np.array([v.co for v in me.vertices]); 
        if not len(V): return
        V=V@M[:3,:3].T+M[:3,3]
        det=np.linalg.det(M[:3,:3])<0
        by={}
        cn=me.corner_normals
        for t in me.loop_triangles:
            mn=obj.material_slots[t.material_index].material.name if obj.material_slots else 'plastic'
            p=V[list(t.vertices)]; n=np.array([cn[l].vector for l in t.loops])@R.T
            n/=np.linalg.norm(n,axis=1,keepdims=True)+1e-12
            if det: p=p[::-1];n=n[::-1]
            by.setdefault(mn,([],[])); by[mn][0].append(p); by[mn][1].append(n)
        for k,(p,n) in by.items(): b.tris(p,n,k)
        ev.to_mesh_clear(); bpy.data.objects.remove(obj,do_unlink=True)
    def finish(b,parent=None,origin=(0,0,0)):
        mats=[];VP=[];VN=[];F=[];MI=[];d={};o=np.array(origin,float)
        for P,N,m in b.T:
            if m not in mats: mats.append(m)
            mi=mats.index(m); kp=np.round(P*20000).astype(np.int64); kn=np.round(N*40).astype(np.int64)
            for t in range(len(P)):
                f=[]
                for i in range(3):
                    k=(mi,*kp[t,i],*kn[t,i]); x=d.get(k)
                    if x is None: x=d[k]=len(VP); VP.append(P[t,i]-o); VN.append(N[t,i])
                    f.append(x)
                if len(set(f))==3: F.append(f); MI.append(mi)
        me=bpy.data.meshes.new(b.name); me.from_pydata(VP,[],F); 
        for m in mats: me.materials.append(mat(m))
        me.polygons.foreach_set('material_index',MI); me.polygons.foreach_set('use_smooth',[True]*len(F))
        bm=bmesh.new(); bm.from_mesh(me); lay=bm.verts.layers.int.new('o'); bm.verts.ensure_lookup_table()
        for i,v in enumerate(bm.verts): v[lay]=i
        n0=len(bm.faces); bmesh.ops.dissolve_limit(bm,angle_limit=math.radians(b.dissolve),verts=bm.verts,edges=bm.edges,delimit={'MATERIAL'}); bmesh.ops.triangulate(bm,faces=bm.faces)
        ix=[v[lay] for v in bm.verts]; VP=[VP[i] for i in ix]; VN=[VN[i] for i in ix]; bm.to_mesh(me); bm.free(); print('   ',b.name,n0,'->',len(me.polygons)); me.attributes.remove(me.attributes['o'])
        F=[tuple(p.vertices) for p in me.polygons]; me.polygons.foreach_set('use_smooth',[True]*len(F))
        uv=me.uv_layers.new(name='UV'); co=np.array(VP)+o; no=np.abs(np.array(VN)); L=np.array(F).ravel()
        ax=np.argmax(no,1); U=np.where((ax==0)[:,None],co[:,[1,2]],np.where((ax==1)[:,None],co[:,[0,2]],co[:,[0,1]]))
        uv.data.foreach_set('uv',U[L].ravel())
        me.update(); me.normals_split_custom_set_from_vertices([tuple(n) for n in VN])
        ob=bpy.data.objects.new(b.name,me); bpy.context.collection.objects.link(ob); ob.location=origin
        if parent: ob.parent=parent
        return ob

# ---------------------------------------------------------------- lofts
def grid_soup(P,Q,flip=False):
    """P (n,m,3) grid -> soup with smooth normals"""
    du=np.gradient(P,axis=0); dv=np.gradient(P,axis=1); N=np.cross(du,dv); 
    l=np.linalg.norm(N,axis=2,keepdims=True); N=N/np.where(l<1e-12,1,l)
    if flip: N=-N
    a,b,c,d=(slice(0,-1),slice(0,-1)),(slice(1,None),slice(0,-1)),(slice(1,None),slice(1,None)),(slice(0,-1),slice(1,None))
    def T(G): 
        t1=np.stack([G[a],G[b],G[c]],2).reshape(-1,3,G.shape[2]); t2=np.stack([G[a],G[c],G[d]],2).reshape(-1,3,G.shape[2]); r=np.concatenate([t1,t2])
        return r[:,::-1] if flip else r
    s=Soup(T(P),T(N),T(Q)); ar=np.linalg.norm(np.cross(s.P[:,1]-s.P[:,0],s.P[:,2]-s.P[:,0]),axis=1); k=ar>1e-9
    return Soup(s.P[k],s.N[k],s.Q[k])

def bspline_pts(C,n,deg=3):
    """C (k,2or3) clamped B-spline sampled n uniformly in arclength"""
    k=len(C); t=np.concatenate([np.zeros(deg),np.linspace(0,1,k-deg+1),np.ones(deg)])
    s=BSpline(t,C,deg)(np.linspace(0,1,240)); L=np.r_[0,np.cumsum(np.linalg.norm(np.diff(s,axis=0),axis=1))]
    u=np.linspace(0,L[-1],n); return np.stack([np.interp(u,L,s[:,i]) for i in range(s.shape[1])],1)

class Body:
    """table rows: y, zb, wl, wm, zm, ws, zs, zd"""
    def __init__(s,table,sharp=0.55,carve=None,nv=46,ny=84):
        s.carve=carve
        t=np.array(sorted(table)); s.y0,s.y1=t[0,0],t[-1,0]
        s.f=[PchipInterpolator(t[:,0],t[:,i]) for i in range(1,8)]; s.sharp=sharp; s.nv,s.ny=nv,ny
        k=np.linspace(0,1,ny); s.ys=s.y0+(s.y1-s.y0)*(k*.45+.55*(.5-.5*np.cos(np.pi*k)))
    def section(s,y):
        zb,wl,wm,zm,ws,zs,zd=[float(f(y)) for f in s.f]; h=zs-zb; q=s.sharp
        C=np.array([(0,zb),(wl*.55,zb),(wl*.93,zb),(wl,zb+.05),(wl+(wm-wl)*.7,zb+(zm-zb)*.62),(wm,zm),(wm-(wm-ws)*.25,zm+(zs-zm)*.62),
                    (ws+.012,zs-.10*(1-q)*2*h),(ws-.01,zs),(ws*(.93+.04*q),zs+(zd-zs)*.1+.012),(ws*.55,zs+(zd-zs)*.62+.01),(0,zd)])
        c=bspline_pts(C,s.nv)
        for (ya,yb,za,zb_,wd,dp) in (s.carve or []):
            u=(y-ya)/(yb-ya)
            if 0<u<1:
                win=min(1,min(u,1-u)*5); win=win*win*(3-2*win); t=(za+(zb_-za)*u-c[:,1])/wd
                prof=np.where(t>0,np.exp(-t*1.6)*np.clip(t*6,0,1),0); side_=np.clip((c[:,0]-.45*wm)/(.3*wm),0,1); c[:,0]-=dp*win*prof*side_
        return c
    def deck(s,y,x=.55):
        c=s.section(np.clip(y,s.y0,s.y1)); i=int(np.argmax(c[:,0])); return float(np.interp(-x,-c[i:,0],c[i:,1]))
    def soup(s):
        P=np.zeros((s.ny,s.nv,3)); Q=np.zeros((s.ny,s.nv,2))
        for i,y in enumerate(s.ys):
            c=s.section(y); P[i,:,0]=c[:,0]; P[i,:,1]=y; P[i,:,2]=c[:,1]; Q[i,:,0]=y; Q[i,:,1]=np.linspace(0,1,s.nv)
        def cap(c,sg):
            zc=(c[0,2]+c[-1,2])/2; ctr=np.array([0,c[0,1],zc]); out=[]
            for k,dy in ((.018,.010),(.05,.019),(.13,.028),(.35,.035),(.7,.038),(1.,.038)):
                r=c*(1-k)+ctr*k; r[:,1]=c[:,1]+sg*dy; out.append(r)
            return np.stack(out)
        a,b=cap(P[0],-1)[::-1],cap(P[-1],1); qa=np.zeros((6,s.nv,2)); P=np.concatenate([a,P,b]); Q=np.concatenate([qa+[s.y0,.5],Q,qa+[s.y1,.5]])
        G=grid_soup(P,Q)
        if G.N[:,0,0].mean()<0: G=grid_soup(P,Q,True)
        G.N[np.abs(G.P[...,1]-(s.y1+.038))<1e-6]=[0,1,0]; G.N[np.abs(G.P[...,1]-(s.y0-.038))<1e-6]=[0,-1,0]
        return G
    def width(s,y): return float(np.max(s.section(np.clip(y,s.y0,s.y1))[:,0]))
    def top(s,y): return float(s.f[6](np.clip(y,s.y0,s.y1)))
    def side_x(s,y,z):
        c=s.section(np.clip(y,s.y0,s.y1)); i=int(np.argmax(c[:,0])); up=c[i:] if z>c[i,1] else c[:i+1][::-1]
        return float(np.interp(z,up[:,1],up[:,0])) if z>c[i,1] else float(np.interp(-z,-up[:,1],up[:,0]))

class Canopy:
    """table rows: y, wb(base half width), zb(base z), wr(roof half width), zt(roof centre z)"""
    def __init__(s,table,nv=26,ny=56,edge=.07,crown=.03):
        t=np.array(sorted(table)); s.y0,s.y1=t[0,0],t[-1,0]; s.f=[PchipInterpolator(t[:,0],t[:,i]) for i in range(1,5)]; s.nv,s.ny,s.e,s.cr=nv,ny,edge,crown
    def section(s,y):
        wb,zb,wr,zt=[float(f(y)) for f in s.f]; h=max(zt-zb,.001); e=min(s.e,h*.45); cr=min(s.cr,h*.3)
        C=np.array([(wb+.004,zb-.04),(wb,zb+.0),(wb+(wr-wb)*.36,zb+h*.33),(wb+(wr-wb)*.8,zb+h*.74),(wr+.012,zt-cr-e*.9),(wr-.004,zt-cr-e*.1),(wr*.86,zt-cr*.7),(wr*.5,zt-.004),(0,zt)])
        return bspline_pts(C,s.nv)
    def soup(s):
        k=np.linspace(0,1,s.ny); ys=s.y0+(s.y1-s.y0)*k; P=np.zeros((s.ny,s.nv,3)); Q=np.zeros((s.ny,s.nv,2))
        for i,y in enumerate(ys):
            c=s.section(y); P[i,:,0]=c[:,0]; P[i,:,1]=y; P[i,:,2]=c[:,1]; Q[i,:,0]=y; Q[i,:,1]=np.linspace(0,1,s.nv)
        G=grid_soup(P,Q)
        if G.N[:,0,2].mean()<0: G=grid_soup(P,Q,True)
        return G
    def g(s,i,y): return s.f[i](np.clip(y,s.y0,s.y1))

# ---------------------------------------------------------------- fields
def poly_sd(px,py,poly,r=0.):
    """signed distance to polygon (negative inside), rounded by r"""
    V=np.array(poly,float); 
    if r: 
        c=V.mean(0)
    n=len(V); d=np.full(len(px),1e9); ins=np.zeros(len(px),bool)
    for i in range(n):
        a,b=V[i],V[(i+1)%n]; e=b-a; wx,wy=px-a[0],py-a[1]; t=np.clip((wx*e[0]+wy*e[1])/(e@e+1e-12),0,1)
        d=np.minimum(d,np.hypot(wx-e[0]*t,wy-e[1]*t))
        c=((a[1]<=py)!=(b[1]<=py))&(px<(b[0]-a[0])*(py-a[1])/((b[1]-a[1])+1e-15)+a[0]); ins^=c
    return np.where(ins,-d,d)-r
def side(poly,r=0.,xmin=.35): return lambda P,N,Q: np.maximum(poly_sd(P[:,1],P[:,2],poly,r),xmin-P[:,0])
def front(poly,ymin,r=0.): return lambda P,N,Q: np.maximum(poly_sd(P[:,0],P[:,2],poly,r),ymin-P[:,1])
def rear(poly,ymax,r=0.): return lambda P,N,Q: np.maximum(poly_sd(P[:,0],P[:,2],poly,r),P[:,1]-ymax)
def topv(poly,zmin,r=0.): return lambda P,N,Q: np.maximum(poly_sd(P[:,0],P[:,1],poly,r),zmin-P[:,2])
def line(f,w=.0035): return lambda P,N,Q: np.abs(f(P,N,Q))-w
def both(f,g): return lambda P,N,Q: np.maximum(f(P,N,Q),g(P,N,Q))
def minus(f,g): return lambda P,N,Q: np.maximum(f(P,N,Q),-g(P,N,Q))
def either(f,g): return lambda P,N,Q: np.minimum(f(P,N,Q),g(P,N,Q))
def circle(y,z,r,xmin=.4): return lambda P,N,Q: np.maximum(np.hypot(P[:,1]-y,P[:,2]-z)-r,xmin-P[:,0])

# ---------------------------------------------------------------- blender primitives
def _fin(o,m,bev,seg,smooth):
    o.data.materials.append(mat(m))
    if bev:
        b=o.modifiers.new('b','BEVEL'); b.width=bev; b.segments=seg if bev>.012 else 1; b.limit_method='ANGLE'; b.harden_normals=True
    if smooth or bev: o.data.polygons.foreach_set('use_smooth',[True]*len(o.data.polygons)); 
    return o
def newobj(name,bm):
    me=bpy.data.meshes.new(name); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new(name,me); bpy.context.collection.objects.link(o); return o
def box(c,s,m,bev=.0,rot=(0,0,0),seg=2):
    bm=bmesh.new(); bmesh.ops.create_cube(bm,size=1); bmesh.ops.scale(bm,vec=s,verts=bm.verts); o=newobj('b',bm); o.location=c; o.rotation_euler=rot
    return _fin(o,m,bev,seg,False)
def cyl(c,r,h,m,axis='z',n=24,r2=None,bev=0,smooth=True):
    bm=bmesh.new(); bmesh.ops.create_cone(bm,cap_ends=True,segments=n,radius1=r,radius2=r if r2 is None else r2,depth=h); o=newobj('c',bm); o.location=c
    o.rotation_euler={'z':(0,0,0),'x':(0,math.pi/2,0),'y':(-math.pi/2,0,0)}[axis]; _fin(o,m,bev,2,smooth)
    if not bev: split(o,40)
    return o
def split(o,deg):
    o.data.polygons.foreach_set('use_smooth',[True]*len(o.data.polygons)); o.data.set_sharp_from_angle(angle=math.radians(deg))
def lathe(prof,m,n=48,axis='x',mats=None):
    """prof [(radius, axial)] ; mats optional per segment"""
    bm=bmesh.new(); R=[]
    for j in range(n):
        a=2*math.pi*j/n; ca,sa=math.cos(a),math.sin(a)
        R.append([bm.verts.new({'x':(h,r*ca,r*sa),'z':(r*ca,r*sa,h),'y':(r*ca,h,-r*sa)}[axis]) for r,h in prof])
    ml=[]; 
    for j in range(n):
        for i in range(len(prof)-1):
            q=[R[j][i],R[(j+1)%n][i],R[(j+1)%n][i+1],R[j][i+1]]
            try: f=bm.faces.new(q); 
            except ValueError: continue
            mm=(mats[i] if mats else m); 
            if mm not in ml: ml.append(mm)
            f.material_index=ml.index(mm)
    bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=1e-5); bmesh.ops.recalc_face_normals(bm,faces=bm.faces)
    o=newobj('l',bm); [o.data.materials.append(mat(x)) for x in ml]; split(o,32); return o
def prism(poly,h0,h1,m,plane='yz',bev=0,seg=2):
    """extrude polygon. plane 'yz': (y,z) extruded in x ; 'xz': in y ; 'xy': in z"""
    bm=bmesh.new(); f={'yz':lambda a,b,h:(h,a,b),'xz':lambda a,b,h:(a,h,b),'xy':lambda a,b,h:(a,b,h)}[plane]
    A=[bm.verts.new(f(a,b,h0)) for a,b in poly]; B=[bm.verts.new(f(a,b,h1)) for a,b in poly]; n=len(poly)
    bm.faces.new(A); bm.faces.new(B[::-1]); [bm.faces.new([A[i],B[i],B[(i+1)%n],A[(i+1)%n]]) for i in range(n)]
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces); return _fin(newobj('p',bm),m,bev,seg,False)
def tube(pts,r,m,n=10,closed=False):
    pts=[Vector(p) for p in pts]; bm=bmesh.new(); R=[]; up=Vector((0,0,1)); K=len(pts)
    for i,p in enumerate(pts):
        t=(pts[(i+1)%K] if closed or i<K-1 else p)-(pts[i-1] if closed or i>0 else p); t.normalize()
        a=t.cross(up if abs(t.z)<.95 else Vector((1,0,0))).normalized(); b=t.cross(a)
        rr=r[i] if hasattr(r,'__len__') else r
        R.append([bm.verts.new(p+(a*math.cos(2*math.pi*j/n)+b*math.sin(2*math.pi*j/n))*rr) for j in range(n)])
    for i in range(K if closed else K-1):
        for j in range(n): bm.faces.new([R[i][j],R[(i+1)%K][j],R[(i+1)%K][(j+1)%n],R[i][(j+1)%n]])
    if not closed: bm.faces.new(R[0]); bm.faces.new(R[-1])
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces); o=newobj('t',bm); o.data.materials.append(mat(m)); split(o,45); return o
def ellipsoid(c,s,m,sub=3):
    bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=sub,radius=1); bmesh.ops.scale(bm,vec=s,verts=bm.verts); o=newobj('e',bm); o.location=c; return _fin(o,m,0,1,True)

# ---------------------------------------------------------------- wheels
def wheel(name,R,W,rimR,style,rim='rim',parent=None,loc=(0,0,0),side_=1,offroad=False,n=44):
    """axle along X, outer face towards +X*side_"""
    b=Builder(name); w=W/2; r=rimR; sh=.022 if not offroad else .035
    prof=[(r*.985,-w*.82),(r+.012,-w*.93),((R+r)/2,-w*1.03),(R-sh*1.4,-w*.97),(R-sh*.3,-w*.80),(R,-w*.62),(R+.001,0),(R,w*.62),(R-sh*.3,w*.80),(R-sh*1.4,w*.97),((R+r)/2,w*1.03),(r+.012,w*.93),(r*.985,w*.82)]
    b.obj(lathe(prof,'rubber',n))
    # tread: grooves as thin dark rings + blocks
    if offroad:
        k=26
        for i in range(k):
            for s in (-1,0,1):
                a=2*math.pi*(i+(.5 if s==0 else 0))/k; o=box((0,0,0),(W*.27,2*math.pi*R/k*.62,.024),'rubber'); 
                o.matrix_world=Matrix.Rotation(a,4,'X')@Matrix.Translation((s*W*.31,0,R+.004)); bpy.context.view_layer.update(); b.obj(o)
    else:
        for x in (-.45,-.15,.15,.45): b.obj(lathe([(R+.0015,x*w-.006),(R+.0022,x*w),(R+.0015,x*w+.006)],'gap',n))
    # barrel + lip
    o_=w*.86
    b.obj(lathe([(r*.99,-w*.85),(r*.93,-w*.80),(r*.90,-w*.3),(r*.90,w*.45),(r*.925,w*.68),(r*.965,o_-.006),(r*1.0,o_+.004),(r*1.015,o_-.004),(r*.985,w*.7)],rim,n))
    face=w*.62; hub=.062
    def spoke(poly_w0,poly_w1,r0,r1,th0,th1,z0,z1,ang,m=rim,skew=0.,bev=.004):
        bm=bmesh.new(); V=[]
        for rr,ww,th,z,sk in ((r0,poly_w0,th0,z0,0),(r0*.5+r1*.5,(poly_w0+poly_w1)*.47,(th0+th1)/2,z0*.35+z1*.65+.006,skew*.45),(r1,poly_w1,th1,z1,skew)):
            V.append([bm.verts.new((z+dz,sk+s*ww/2*k,rr)) for s,dz,k in ((-1,0,.72),(1,0,.72),(1,-th,1),(-1,-th,1))])
        for i in range(2):
            for j in range(4): bm.faces.new([V[i][j],V[i][(j+1)%4],V[i+1][(j+1)%4],V[i+1][j]])
        bm.faces.new(V[0]); bm.faces.new(V[2]); bmesh.ops.recalc_face_normals(bm,faces=bm.faces)
        o=_fin(newobj('s',bm),m,bev,2,True); o.matrix_world=Matrix.Rotation(ang,4,'X'); bpy.context.view_layer.update(); b.obj(o)
    T=2*math.pi
    if style=='five':
        for i in range(5): spoke(.085,.062,hub*.7,r*.95,.03,.028,face-.004,face+.018,T*i/5)
    elif style=='split':
        for i in range(5):
            for s in (-1,1): spoke(.034,.030,hub*.8,r*.95,.028,.022,face-.012,face+.02,T*i/5+s*.10,skew=s*.035)
    elif style=='mesh':
        for i in range(10):
            for s in (-1,1): spoke(.020,.018,hub*.8,r*.95,.024,.02,face-.02,face+.02,T*i/10,skew=s*.052,bev=.003)
    elif style=='turbine':
        for i in range(14): spoke(.026,.030,hub*.8,r*.95,.024,.03,face-.008,face+.016,T*i/14,skew=.05,bev=.003)
    elif style=='steel':
        b.obj(lathe([(hub*.6,face-.03),(r*.45,face-.012),(r*.62,face+.006),(r*.75,face-.02),(r*.92,face-.03)],rim,n))
        for i in range(8):
            a=T*i/8; o=cyl((face-.0145,0,0),.024,.012,'gap','x',14); o.location=(face-.018,math.cos(a)*r*.8,math.sin(a)*r*.8); bpy.context.view_layer.update(); b.obj(o)
    b.obj(cyl((face-.012,0,0),hub,.045,rim,'x',28,bev=.006)); b.obj(cyl((face+.012,0,0),hub*.5,.012,'gloss','x',20,bev=.002))
    for i in range(5):
        a=T*(i+.5)/5; b.obj(cyl((face+.012,math.cos(a)*hub*.74,math.sin(a)*hub*.74),.0075,.012,'chrome','x',6))
    # disc
    dr=r*.80
    b.obj(lathe([(hub,-.012+.0),(dr,-.012),(dr,.012),(hub,.012),(hub,.03),(hub*.5,.03)],'disc',n))
    if side_<0:
        b.T=[(P[:,::-1]*[-1,1,1],N[:,::-1]*[-1,1,1],m) for P,N,m in b.T]
    ob=b.finish(parent); ob.location=loc; return ob
def caliper(name,rimR,parent,loc,side_,front_=True):
    b=Builder(name); r=rimR*.80
    P=[(math.cos(a)*q,math.sin(a)*q) for q,rng in ((r*1.06,np.linspace(-.55,.55,9)),(r*.62,np.linspace(.5,-.5,7))) for a in rng]
    if not front_: P=P
    o=prism([(-y,z) for y,z in P],-.042,.042,'caliper','yz',bev=.007); b.obj(o)
    ob=b.finish(parent); ob.location=loc; return ob
