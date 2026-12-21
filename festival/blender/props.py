"""Every world model: town, festival, roadside, vegetation.  python3 props.py [render] [names...]"""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from carlib import *
from mathutils.bvhtree import BVHTree
GAME=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../game/assets/'); os.makedirs(GAME+'props',exist_ok=True)
# ---- textured materials (swapped for tiling PBR shaders in the game) and flat colours (baked to vertex colour)
TEXM={'plaster':(.85,.8,.7),'trim':(.9,.88,.84),'rooftile':(.55,.22,.12),'planks':(.33,.22,.14),'concrete':(.55,.54,.52),'blocks':(.6,.5,.38),'bark':(.25,.18,.13),'rock':(.45,.37,.3),'window':(.03,.05,.07),'cobble':(.4,.37,.34),
      'leaf':(.15,.25,.06),'cactus':(.16,.24,.09),'glow_warm':(1,.75,.4),'glow_white':(1,1,1),'screen':(.2,.5,1),'cloth':(.9,.9,.9),'balloon':(.9,.4,.1),'people':(.6,.4,.3),'flag':(.9,.1,.4)}
FLAT={'white':(.82,.82,.80,.5),'steel':(.42,.44,.46,.4),'dark':(.045,.045,.05,.5),'black':(.02,.02,.022,.7),'red':(.72,.05,.04,.45),'orange':(.90,.30,.03,.5),'yellow':(.93,.62,.05,.5),'teal':(.03,.42,.45,.5),'magenta':(.80,.06,.34,.5),'purple':(.28,.08,.45,.5),
      'blue':(.05,.18,.55,.5),'green':(.10,.32,.13,.6),'wood':(.36,.23,.13,.8),'woodd':(.17,.10,.06,.8),'hay':(.72,.55,.25,.95),'rubberv':(.03,.03,.032,.9),'cream':(.86,.76,.58,.7),'terra':(.62,.28,.15,.8),'skin':(.55,.33,.22,.7),'iron':(.06,.06,.065,.45),'sandc':(.70,.58,.40,.9),'galv':(.62,.64,.66,.35)}
for k,c in TEXM.items(): MATS[k]=(c,0,.8,c if k.startswith('glow') or k=='screen' else None,1,0)
for k,c in FLAT.items(): MATS[k]=(c[:3],0,c[3],None,1,0)
rng=np.random.default_rng(5); ALL=[]
class P(Builder):
    def __init__(b,name,ao=True,dissolve=1.0,uv=None): super().__init__(name,dissolve); b.ao=ao; b.uvs={}; b.D=[]; ALL.append(b)
    def o(b,*obs):
        bpy.context.view_layer.update()
        for x in obs: b.obj(x)
        return b
    def xf(b,i,M):
        """transform everything added since index i"""
        M=np.array(M); R=np.linalg.inv(M[:3,:3]).T
        for k in range(i,len(b.T)): p,n,m=b.T[k][:3]; n2=n@R.T; b.T[k]=(p@M[:3,:3].T+M[:3,3],n2/(np.linalg.norm(n2,axis=2,keepdims=True)+1e-12),m)+tuple(b.T[k][3:])
    def dup(b,i,M):
        j=len(b.T); b.T+= [tuple(x) for x in b.T[i:j]]; b.xf(j,M)
    def card(b,p,right,up,cell,m='leaf',n=None,seg=1,bend=0.,tint=1.):
        """textured quad from atlas cell; p = bottom centre"""
        p,right,up=map(lambda v:np.array(v,float),(p,right,up)); u0,v0=(cell%2)*.5,1-(cell//2)*.5-.5; q=[]
        nn=np.cross(right,up); nn/=np.linalg.norm(nn)+1e-9; N=nn if n is None else np.array(n,float)
        for i in range(seg+1):
            t=i/seg; c=p+up*t+np.array([0,0,-bend])*t*t; q.append((c-right/2,c+right/2,(u0+.004,v0+.004+.492*t),(u0+.496,v0+.004+.492*t)))
        for i in range(seg):
            a,c_,ua,uc=q[i]; d,e,ud,ue=q[i+1]; b.T.append((np.array([[a,c_,e],[a,e,d]]),np.array([[N]*3]*2),m,np.array([[ua,uc,ue],[ua,ue,ud]]),tint))
    def finish(b):
        VP=[];VN=[];UV=[];COL=[];F=[];MI=[];mats=[];d={}
        for T in b.T:
            Pp,Nn,m=T[:3]; flat=m in FLAT; mm='vc' if flat else m
            if mm not in mats: mats.append(mm)
            mi=mats.index(mm); col=FLAT[m] if flat else (1,1,1,1); uv=T[3] if len(T)>3 else None; tint=T[4] if len(T)>4 else 1
            if uv is None:
                ax=np.argmax(np.abs(Nn.mean(1)),1); uv=np.empty(Pp.shape[:2]+(2,))
                for a_,ij in ((0,(1,2)),(1,(0,2)),(2,(0,1))): s=ax==a_; uv[s]=Pp[s][...,ij]
                if m=='rooftile':
                    s=np.abs(Nn[...,0]).mean(1)>np.abs(Nn[...,1]).mean(1); uv[s]=np.dstack([Pp[s][...,1],Pp[s][...,2]*1.6]); uv[~s]=np.dstack([Pp[~s][...,0],Pp[~s][...,2]*1.6])
            for t in range(len(Pp)):
                f=[]
                for i in range(3):
                    k=(mi,*np.round(Pp[t,i]*2000).astype(int),*np.round(Nn[t,i]*30).astype(int),*np.round(uv[t,i]*500).astype(int),m if flat else 0); x=d.get(k)
                    if x is None: x=d[k]=len(VP); VP.append(Pp[t,i]);VN.append(Nn[t,i]);UV.append(uv[t,i]);COL.append((col[0]*tint,col[1]*tint,col[2]*tint,col[3]))
                    f.append(x)
                if len(set(f))==3: F.append(f);MI.append(mi)
        VP=np.array(VP);VN=np.array(VN);COL=np.array(COL,float)
        if b.ao:
            bv=BVHTree.FromPolygons([tuple(v) for v in VP],F); R_=max(1.2,min(6,.25*np.ptp(VP,axis=0).max())); g=np.random.default_rng(0).normal(size=(28,3)); g/=np.linalg.norm(g,axis=1,keepdims=True)
            for i in range(len(VP)):
                dr=g*np.sign(g@VN[i])[:,None]; o=VP[i]+VN[i]*.03; hit=0
                for q in dr:
                    h=bv.ray_cast(Vector(o),Vector(q),R_); 
                    if h[0] is not None: hit+=1-h[3]/R_
                    elif q[2]<0 and o[2]+q[2]*R_<0 : hit+=.35
                COL[i,:3]*=max(.32,1-hit/28*1.15)
        me=bpy.data.meshes.new(b.name); me.from_pydata([tuple(v) for v in VP],[],F)
        for m in mats: me.materials.append(mat2(m))
        me.polygons.foreach_set('material_index',MI); me.polygons.foreach_set('use_smooth',[True]*len(F)); L=np.array(F).ravel()
        uvl=me.uv_layers.new(name='UV'); uvl.data.foreach_set('uv',np.array(UV)[L].ravel()); ca=me.color_attributes.new('Col','FLOAT_COLOR','POINT'); ca.data.foreach_set('color',COL.ravel()); me.color_attributes.active_color=ca
        me.update(); me.normals_split_custom_set_from_vertices([tuple(n) for n in VN]); ob=bpy.data.objects.new(b.name,me); bpy.context.collection.objects.link(ob); b.tris_n=len(F); return ob
def mat2(n):
    m=bpy.data.materials.get('x_'+n) or bpy.data.materials.get(n)
    if m and m.get('ok'): return m
    m=bpy.data.materials.new(n); m['ok']=1; m.use_nodes=True; nt=m.node_tree; b=nt.nodes['Principled BSDF']; b.inputs['Roughness'].default_value=.8; a=nt.nodes.new('ShaderNodeVertexColor'); a.layer_name='Col'
    if n=='vc': nt.links.new(a.outputs[0],b.inputs['Base Color'])
    elif n=='leaf':
        t=nt.nodes.new('ShaderNodeTexImage'); t.image=bpy.data.images.load(GAME+'tex/foliage.png',check_existing=True); nt.links.new(t.outputs[0],b.inputs['Base Color']); nt.links.new(t.outputs[1],b.inputs['Alpha'])
    else:
        c=MATS[n][0]; mx=nt.nodes.new('ShaderNodeMixRGB'); mx.blend_type='MULTIPLY'; mx.inputs[0].default_value=1; mx.inputs[1].default_value=(*c,1); nt.links.new(a.outputs[0],mx.inputs[2]); nt.links.new(mx.outputs[0],b.inputs['Base Color'])
        if MATS[n][3]: b.inputs['Emission Color'].default_value=(*c,1); b.inputs['Emission Strength'].default_value=2
    return m
T_=lambda x,y,z:Matrix.Translation((x,y,z)); Rz=lambda a:Matrix.Rotation(a,4,'Z'); Rx=lambda a:Matrix.Rotation(a,4,'X'); Ry=lambda a:Matrix.Rotation(a,4,'Y'); Sc=lambda *s:Matrix.Diagonal((*s,1))
# ====================================================================== town
def wall(b,L,H,ops,m='plaster',depth=.22):
    """wall in plane y=0 facing -Y, x from -L/2..L/2.  ops: (xc,z0,w,h,kind)"""
    xs=sorted({-L/2,L/2}|{round(v,3) for o in ops for v in (o[0]-o[2]/2,o[0]+o[2]/2)}); zs=sorted({0,H}|{round(v,3) for o in ops for v in (o[1],o[1]+o[3])}); Pq=[]
    def q(a,c,d_,e,mm,n): b.tris([[a,c,d_],[a,d_,e]],[[n]*3]*2,mm)
    for i in range(len(xs)-1):
        for j in range(len(zs)-1):
            cx,cz=(xs[i]+xs[i+1])/2,(zs[j]+zs[j+1])/2
            if any(abs(cx-o[0])<o[2]/2 and o[1]<cz<o[1]+o[3] for o in ops): continue
            q((xs[i],0,zs[j]),(xs[i+1],0,zs[j]),(xs[i+1],0,zs[j+1]),(xs[i],0,zs[j+1]),m,(0,-1,0))
    for (x,z,w,h,k) in ops:
        a,c,z1=x-w/2,x+w/2,z+h; D=depth
        q((a,0,z),(a,D,z),(a,D,z1),(a,0,z1),m,(1,0,0)); q((c,D,z),(c,0,z),(c,0,z1),(c,D,z1),m,(-1,0,0)); q((a,D,z1),(c,D,z1),(c,0,z1),(a,0,z1),m,(0,0,-1)); q((a,0,z),(c,0,z),(c,D,z),(a,D,z),'trim',(0,0,1))
        if k=='win' or k=='winb' or k=='wins':
            q((a,D,z),(c,D,z),(c,D,z1),(a,D,z1),'window',(0,-1,0)); fr='white'
            for bx in (box((x,D-.03,z+h*.62),(w,.05,.05),fr),box((x,D-.03,z+h/2),(.05,.05,h),fr),box((a+.03,D-.03,z+h/2),(.06,.06,h),fr),box((c-.03,D-.03,z+h/2),(.06,.06,h),fr),box((x,D-.03,z1-.03),(w,.06,.06),fr)): b.o(bx)
            b.o(box((x,-.05,z-.06),(w+.3,.22,.10),'trim'),box((x,-.02,z1+.07),(w+.24,.08,.14),'trim'))
            if k=='wins':
                for s in (-1,1):
                    b.o(box((x+s*(w/2+w*.25),-.03,z+h/2),(w*.48,.05,h),b.sh)); 
                    for t in range(5): b.o(box((x+s*(w/2+w*.25),-.06,z+h*(t+.7)/5.4),(w*.40,.02,h*.11),b.sh))
            if k=='winb':
                b.o(box((x,-.42,z-.10),(w+1.0,.84,.12),'trim',.02)); 
                for s in (-1,1): b.o(prism([(-.62,z-.16),(0,z-.16),(0,z-.55)],x+s*w*.45-.05,x+s*w*.45+.05,'trim'))
                y0=-.80
                for t in np.linspace(-(w/2+.45),w/2+.45,int(w*5)+4): b.o(box((x+t,y0,z+.42),(.022,.022,.86),'iron'))
                for s in (-1,1):
                    for t in (-.6,-.4,-.2): b.o(box((x+s*(w/2+.45),t,z+.42),(.022,.022,.86),'iron'))
                    b.o(box((x+s*(w/2+.45),-.4,z+.86),(.04,.84,.04),'iron'))
                b.o(box((x,y0,z+.86),(w+.94,.045,.045),'iron'))
                for t in (-.3,.3): 
                    b.o(box((x+t*w,y0-.02,z+.12),(.5,.2,.16),'terra')); 
                    for e in range(4): b.card((x+t*w+rng.normal(0,.1),y0-.03,z+.18),(.42,rng.normal(0,.15),0),(0,-.12,.40),0,n=(0,-.6,.8),tint=1.1)
        elif k=='door':
            q((a,D,z),(c,D,z),(c,D,z1),(a,D,z1),'planks',(0,-1,0)); b.o(box((x,-.03,z1+.12),(w+.5,.12,.24),'trim'),box((x,D-.02,z+h/2),(.04,.04,h),'woodd'))
            for s in (-1,1): b.o(box((x+s*(w/2+.12),-.03,z+h/2),(.24,.10,h),'trim'))
            for i in range(3): b.o(box((x,D-.03,z+h*(.2+.3*i)),(w*.92,.03,.07),'iron'))
            b.o(box((x,-.25,.06),(w+.5,.5,.12),'concrete'))
        elif k=='shop':
            q((a,D,z),(c,D,z),(c,D,z1),(a,D,z1),'window',(0,-1,0))
            for t in np.linspace(a+.04,c-.04,4): b.o(box((t,D-.03,z+h/2),(.07,.07,h),'woodd'))
            b.o(box((x,D-.03,z+.25),(w,.08,.5),'planks')); aw=9
            for i in range(aw):   # striped awning
                xx=a-.15+(w+.3)*(i+.5)/aw; b.o(prism([(.0,z1+.45),(-1.15,z1-.05),(-1.15,z1-.28),(-1.12,z1-.28),(-1.12,z1-.09),(0,z1+.41)],xx-(w+.3)/aw/2,xx+(w+.3)/aw/2,b.aw if i%2 else 'cream'))
        elif k=='arch':
            r=w/2; n=10; zc=z1-r
            for s in (0,1):
                for i in range(n):
                    a0,a1=math.pi*i/n,math.pi*(i+1)/n; p0,p1=(x+r*math.cos(a0),zc+r*math.sin(a0)),(x+r*math.cos(a1),zc+r*math.sin(a1)); 
                    q((p1[0],0,p1[1]),(p0[0],0,p0[1]),(p0[0],0,z1+.001),(p1[0],0,z1+.001),m,(0,-1,0)); q((p0[0],0,p0[1]),(p1[0],0,p1[1]),(p1[0],D,p1[1]),(p0[0],D,p0[1]),'trim',(-math.cos((a0+a1)/2),0,-math.sin((a0+a1)/2)))
                break
def rect(x0,x1,z,w,h,k,n): return [(x0+(x1-x0)*(i+.5)/n,z,w,h,k) for i in range(n)]
def house(name,W,Dp,fl,front,side_w=1,roof='flat',sh='green',aw='red',fh=3.5,clothes=False,arcade=False):
    b=P(name); b.sh=sh; b.aw=aw; H=fl*fh+.3
    i=len(b.T); wall(b,W,H,front); b.xf(i,T_(0,-Dp/2,0))
    sidew=[o for f in range(fl) for o in rect(-Dp/2,Dp/2,f*fh+1.0,1.0,1.5,'win',side_w)]
    for a,w_,d_,ops in ((math.pi/2,Dp,W/2,sidew),(-math.pi/2,Dp,W/2,sidew),(math.pi,W,Dp/2,[o for f in range(fl) for o in rect(-W/2,W/2,f*fh+1.0,.9,1.3,'win',max(1,int(W//5)))])):
        i=len(b.T); wall(b,w_,H,ops); b.xf(i,Rz(a)@T_(0,-d_,0))
    for z,e,hh in ((.35,.06,.7),)+tuple((f*fh+.1,.08,.16) for f in range(1,fl)): 
        m_='concrete' if z<.5 else 'trim'
        door=[o for o in front if o[4] in('door','shop','arch') and o[1]<.4]
        if z>.5: b.o(box((0,0,z),(W+e*2,Dp+e*2,hh),m_))
        else:
            for s in (-1,1): b.o(box((s*(W/2),0,z),(e*2,Dp,hh),m_))
            xs=[-W/2]+sorted(v for o in door for v in (o[0]-o[2]/2-.25,o[0]+o[2]/2+.25))+[W/2]
            for k in range(0,len(xs),2):
                if xs[k+1]>xs[k]: b.o(box(((xs[k]+xs[k+1])/2,-Dp/2,z),(xs[k+1]-xs[k],e*2,hh),m_))
    if roof=='flat':
        b.o(box((0,0,H+.0),(W,Dp,.1),'concrete')); 
        for s in (-1,1): b.o(box((0,s*(Dp/2-.12),H+.35),(W,.24,.8),'plaster'),box((s*(W/2-.12),0,H+.35),(.24,Dp-.4,.8),'plaster'),box((0,s*(Dp/2-.10),H+.80),(W+.24,.42,.12),'trim'),box((s*(W/2-.10),0,H+.80),(.42,Dp,.12),'trim'))
        b.o(box((0,-Dp/2-.10,H-.12),(W+.4,.24,.24),'trim'),cyl((W*.28,Dp*.2,H+1.15),.6,1.4,'dark',n=14),box((-W*.25,Dp*.22,H+1.2),(2.2,2.2,2.3),'plaster'),box((-W*.25,Dp*.22,H+2.4),(2.5,2.5,.14),'trim'))
        for k in range(int(W//2)): b.o(cyl((-W/2+1+k*2,-Dp/2-.2,H-.45),.07,.6,'woodd','y',8))
    else:
        e=.55; rz=H; pk=rz+Dp*.24
        for s in (-1,1):
            b.o(prism([(s*(Dp/2+e),rz-.18),(0,pk),(0,pk+.16),(s*(Dp/2+e),rz-.02)],-W/2-e,W/2+e,'rooftile')); b.o(prism([(-Dp/2,rz-.05),(Dp/2,rz-.05),(0,pk)],s*W/2-.06,s*W/2+.06,'plaster'))
        b.o(cyl((0,0,pk+.14),.13,W+2*e,'rooftile','x',10),box((W*.3,Dp*.18,pk+.1),(.7,.7,1.6),'plaster'),box((W*.3,Dp*.18,pk+.95),(.9,.9,.14),'trim'))
        for k in range(int(W/.9)): b.o(box((-W/2+.45+k*.9,-Dp/2-.25,rz-.18),(.10,.6,.12),'woodd'))
    for s in (-1,1): b.o(box((s*(W/2-.02),-Dp/2+.02,H/2),(.45,.45,H) ,'trim'))
    # wall lamp
    for s in (-1,1): b.o(box((s*W*.36,-Dp/2-.28,2.75),(.05,.5,.05),'iron'),box((s*W*.36,-Dp/2-.5,2.55),(.18,.18,.28),'glow_warm'),cyl((s*W*.36,-Dp/2-.5,2.74),.16,.12,'iron',n=4,r2=.02))
    return b
def town():
    f3=3.5
    house('house_a',10,9,2,[(-2.9,0,3.0,2.7,'shop'),(1.6,0,1.3,2.5,'door'),(3.8,1,1.1,1.6,'wins')]+rect(-5,5,f3+.35,1.2,2.2,'winb',3),aw='red',sh='green')
    house('house_b',8,9,2,[(0,0,1.5,2.7,'door'),(-2.6,1,1.1,1.6,'wins'),(2.6,1,1.1,1.6,'wins')]+rect(-4,4,f3+1,1.1,1.6,'wins',3),roof='tile',sh='teal')
    house('house_c',13,10,3,[(-4.2,0,3.2,2.8,'shop'),(0,0,1.8,2.9,'door'),(4.2,0,3.2,2.8,'shop')]+rect(-6.5,6.5,f3+.35,1.2,2.2,'winb',4)+rect(-6.5,6.5,2*f3+1,1.1,1.5,'win',5),aw='teal',sh='blue')
    house('house_d',9,8,1,[(-2.6,.9,1.2,1.6,'wins'),(.4,0,1.4,2.6,'door'),(2.9,.9,1.2,1.6,'wins')],roof='tile',sh='red')
    b=house('house_e',12,10,2,rect(-6,6,0,2.2,3.1,'arch',4)+rect(-6,6,f3+.35,1.2,2.1,'winb',4),roof='flat',sh='woodd'); 
    b.o(box((0,-3.9,1.75),(11.6,.1,3.5),'plaster'))
    for x in (-3.6,0,3.6): b.o(box((x,-3.98,1.25),(1.3,.06,2.5),'planks'))
    house('house_f',9,9,3,[(-2.5,0,2.6,2.7,'shop'),(2.4,0,1.4,2.6,'door')]+rect(-4.5,4.5,f3+1,1.1,1.6,'wins',3)+rect(-4.5,4.5,2*f3+.35,1.2,2.1,'winb',2),aw='orange',sh='woodd')
    # church
    b=P('church'); b.sh='woodd'; b.aw='red'
    i=len(b.T); wall(b,10,13,[(0,0,2.8,5.0,'door'),(0,7.4,2.2,2.6,'win')],depth=.5); b.xf(i,T_(0,-15,0))
    for s in (-1,1):
        i=len(b.T); wall(b,28,10,rect(-14,14,4.2,1.3,3.4,'win',5),depth=.4); b.xf(i,T_(0,1,0)@Rz(s*math.pi/2)@T_(0,-5-.0,0) if False else Rz(s*math.pi/2)@T_(-s*1*0,-5,0)); 
        for k in range(5): b.o(box((s*5.4,-12+k*6,4),(1.0,1.0,8),'plaster'),prism([(-12+k*6-.5,8),(-12+k*6+.5,8),(-12+k*6,8.8)],s*5.4-.5,s*5.4+.5,'trim'))
        b.o(prism([(s*5.7,9.9),(0,13.2),(0,13.45),(s*5.7,10.15)],0,1,'rooftile') if False else box((0,0,-5),(.1,.1,.1),'trim'))
        i=len(b.T); b.o(prism([(s*5.8,9.9),(0,13.2),(0,13.45),(s*5.8,10.15)],-14,14,'rooftile')); b.xf(i,Rz(math.pi/2)); 
        # towers
        x=s*6.6; i=len(b.T); 
        for a in range(4):
            j=len(b.T); wall(b,4.2,17,[(0,3,1.0,2.2,'win'),(0,8,1.0,2.2,'win')],depth=.3); b.xf(j,Rz(a*math.pi/2)@T_(0,-2.1,0)); j=len(b.T); wall(b,3.8,4.4,[(0,.8,1.6,3.0,'arch')],depth=.4); b.xf(j,Rz(a*math.pi/2)@T_(0,-1.9,17.3))
        b.o(box((0,0,17.15),(4.8,4.8,.35),'trim'),box((0,0,12.2),(4.5,4.5,.25),'trim'),box((0,0,21.8),(4.4,4.4,.35),'trim'),lathe([(0,-.9),(.75,-.85),(.55,-.2),(.35,.2),(0,.3)],'yellow',14,'z')); b.xf(len(b.T)-1,T_(0,0,19.6))
        b.o(lathe([(2.0,21.9),(1.95,22.7),(1.6,23.7),(1.0,24.5),(.35,24.95),(.3,25.6),(0,25.7)],'rooftile',16,'z'),box((0,0,26.3),(.12,.12,1.4),'iron'),box((0,0,26.5),(.7,.12,.12),'iron')); b.xf(i,T_(x,-13.4,0))
    b.o(box((0,14,5),(10,.3,10),'plaster')); b.o(lathe([(3.6,11),(3.6,13.6),(3.9,13.7),(3.9,14.0),(3.5,14.1),(3.3,15.6),(2.6,17),(1.5,18),(.5,18.4),(.45,19.6),(0,19.8)],'plaster',20,'z',['plaster']*2+['trim']*2+['rooftile']*6)); b.xf(len(b.T)-1,T_(0,7,0))
    b.o(prism([(-5,13),(5,13),(3.2,14.4),(0,16.6),(-3.2,14.4)],-15.2,-14.7,'plaster','xz'),box((0,-15.05,13),(10.4,.8,.35),'trim'),box((0,-15.8,.15),(7,2.4,.3),'concrete'),box((0,-16.4,.07),(8,2.4,.15),'concrete'),box((0,-15,17.3),(.14,.14,1.6),'iron'),box((0,-15,17.5),(.8,.14,.14),'iron'))
    # fountain
    b=P('fountain'); b.o(lathe([(4.2,0),(4.2,.65),(4.35,.7),(4.35,.8),(3.9,.8),(3.85,.25),(.6,.25)],'blocks',28,'z'),lathe([(.5,.2),(.55,.6),(.32,1.0),(.3,1.7),(1.5,2.0),(1.7,2.15),(1.5,2.15),(.3,1.95),(.22,2.9),(.75,3.1),(.8,3.2),(.12,3.1),(.10,3.6),(0,3.75)],'trim',20,'z')); b.o(cyl((0,0,.60),3.88,.02,'window',n=28))
    b=P('lamp'); b.o(lathe([(.18,0),(.18,.3),(.09,.45),(.06,.6),(.045,3.6),(.07,3.7),(0,3.75)],'iron',10,'z'))
    for s in (-1,1): b.o(tube([(0,0,3.4),(s*.3,0,3.65),(s*.5,0,3.55)],.025,'iron',6),lathe([(.05,3.10),(.15,3.42),(.14,3.45)],'glow_warm',8,'z')); b.xf(len(b.T)-1,T_(s*.5,0,0)); b.o(cyl((s*.5,0,3.52),.19,.12,'iron',n=8,r2=.03))
    b=P('bench'); b.o(*[box((0,-.16+.12*i,.45),(1.7,.09,.04),'wood') for i in range(4)],*[box((0,.27+.02*i,.62+.13*i),(1.7,.035,.09),'wood') for i in range(3)],*[box((s*.7,0,.22),(.06,.5,.44),'iron') for s in (-1,1)])
    b=P('stall'); 
    for x in (-1.4,1.4):
        for y in (-1,1): b.o(box((x,y,1.2),(.08,.08,2.4),'wood'))
    b.o(box((0,-.7,.9),(2.8,.9,.08),'planks'),box((0,-1.1,.45),(2.8,.05,.9),'planks'))
    for i in range(8): b.o(prism([(-1.7,2.15),(0,2.95),(1.5,2.4),(1.5,2.36),(0,2.90),(-1.7,2.10)],-1.6+.4*i,-1.2+.4*i,'magenta' if i%2 else 'cream'))
    for i in range(22): b.o(ellipsoid((-1.25+.115*i,-.7+.25*math.sin(i*2.1),1.0),(.09,.09,.08),['orange','red','yellow','green'][i//6],1))
    # papel picado bunting across the street (12 m)
    b=P('bunting',ao=False); n=26; f=lambda t:5.2-1.0*(1-(2*t-1)**2); b.o(tube([(-6+12*t,0,f(t)) for t in np.linspace(0,1,14)],.012,'white',4))
    for i in range(n):
        t=(i+.5)/n; x=-6+12*t; z=f(t); m=['magenta','yellow','teal','orange','green','purple'][i%6]; N=[0,-1,0]
        q=np.array([[x-.19,0,z],[x+.19,0,z],[x+.19,.02,z-.40],[x,.03,z-.30],[x-.19,.02,z-.40]]); b.tris([q[[0,3,1]],q[[1,3,2]],q[[0,4,3]]],[[N]*3]*3,m); b.tris([q[[0,1,3]],q[[1,2,3]],q[[0,3,4]]],[[[0,1,0]]*3]*3,m)
    b=P('gas'); 
    for x in (-4.5,4.5): b.o(box((x,0,2.4),(.5,.5,4.8),'white'),box((x,0,.12),(2.6,1.3,.24),'concrete',.04),box((x-.8,0,1.05),(.7,.5,1.6),'red',.05),box((x-.8,-.26,1.35),(.5,.02,.4),'screen'),box((x+.8,0,1.05),(.7,.5,1.6),'red',.05),box((x+.8,-.26,1.35),(.5,.02,.4),'screen'))
    b.o(box((0,0,5.05),(14,8,.6),'white',.08),box((0,0,5.05),(14.1,8.1,.22),'red'),box((0,0,4.73),(9,.5,.05),'glow_white'),box((0,2,4.73),(9,.3,.05),'glow_white'))
    i=len(b.T); b.sh='red';b.aw='red'; wall(b,12,3.8,[(-2.5,.4,5,2.6,'shop'),(3,0,1.6,2.6,'door')]); b.xf(i,T_(0,7,0)); b.o(box((0,9.6,1.9),(12,5,3.8),'plaster'),box((0,9.4,3.95),(12.6,6,.4),'red',.05)); b.xf(len(b.T)-2,T_(0,.13,0))
    # stone arch gate / mission wall / pyramid / lighthouse
    b=P('pyramid',dissolve=.1); 
    for i in range(7): s=30-3.7*i; b.o(box((0,0,1.6+3*i),(s,s,3.2),'blocks')); b.o(box((0,0,3.0+3*i),(s+.5,s+.5,.45),'blocks'))
    for a in range(4):
        j=len(b.T); b.o(prism([(-19.8,0),(-14.6+11.1,21.3),(-3,21.3),(-3,0)],-2.6,2.6,'blocks')); 
        for k in range(24): t=k/24; b.o(box((0,-19.6+15.9*t,21.0*t+.45),(4.4,1.0,.9),'blocks'))
        for s in (-1,1): b.o(prism([(-20.3,0),(-20.3,.9),(-4.1,22.2),(-3,22.2),(-3,21),(-19,0)],s*2.8-.45,s*2.8+.45,'blocks')) 
        b.xf(j,Rz(a*math.pi/2))
    j=len(b.T); b.sh='woodd'
    for a in range(4): i=len(b.T); wall(b,6,4.2,[(0,0,1.8,3.0,'arch')],'blocks',.6); b.xf(i,Rz(a*math.pi/2)@T_(0,-3,21.2))
    b.o(box((0,0,25.6),(7,7,.7),'blocks'),box((0,0,26.6),(4.6,1.2,1.6),'blocks'))
    b=P('lighthouse'); b.o(lathe([(2.6,0),(2.6,.8),(2.2,1.0),(1.45,14),(2.1,14.4),(2.1,14.7),(1.2,14.7),(1.2,17),(1.7,17.1),(1.0,18.2),(.1,18.8),(.08,19.8),(0,19.8)],'white',22,'z',['blocks','blocks','white','white','red','red','glow_warm','red','red','red','red','red']))
    b.o(lathe([(2.03,4.6),(1.75,8.2)],'red',22,'z')); b.xf(len(b.T)-1,Sc(1.012,1.012,1)); b.o(tube([(2.0*math.cos(a),2.0*math.sin(a),15.6) for a in np.linspace(0,2*math.pi,20,endpoint=False)],.03,'iron',5,True)); [b.o(box((2*math.cos(a),2*math.sin(a),15.15),(.04,.04,.9),'iron')) for a in np.linspace(0,2*math.pi,14,endpoint=False)]; b.o(box((0,-2.2,1.2),(1.1,.5,2.3),'red'))
# ====================================================================== festival
def truss(b,p,q,s=.35,m='steel',n=None):
    p,q=np.array(p,float),np.array(q,float); L=np.linalg.norm(q-p); d=(q-p)/L; u=np.cross(d,[0,0,1] if abs(d[2])<.9 else [1,0,0]); u/=np.linalg.norm(u); v=np.cross(d,u); n=n or max(2,int(L/(s*2.2)))
    c=[(u*a+v*e)*s/2 for a,e in ((-1,-1),(1,-1),(1,1),(-1,1))]
    for k in c: b.o(tube([p+k,q+k],.028,m,5))
    for i in range(n):
        for k in range(4): a_,b_=p+d*L*i/n+c[k],p+d*L*(i+1)/n+c[(k+1)%4]; b.o(tube([a_,b_],.013,m,3))
def text(s,size,m,depth=.06,loc=(0,0,0),rot=(math.pi/2,0,0)):
    c=bpy.data.curves.new('t','FONT'); c.body=s; c.size=size; c.extrude=depth; c.align_x='CENTER'; c.align_y='CENTER'; c.resolution_u=3; o=bpy.data.objects.new('t',c); bpy.context.collection.objects.link(o); o.location=loc; o.rotation_euler=rot; o.data.materials.append(mat(m)); 
    dg=bpy.context.evaluated_depsgraph_get(); me=bpy.data.meshes.new_from_object(o.evaluated_get(dg)); bpy.data.objects.remove(o); o=bpy.data.objects.new('t',me); bpy.context.collection.objects.link(o); o.location=loc; o.rotation_euler=rot; return o
def fest():
    b=P('stage',dissolve=2); b.o(box((0,0,.9),(26,14,1.8),'dark'),box((0,-7.05,.9),(26,.1,1.7),'magenta'))
    for s in (-1,1):
        truss(b,(s*13,-6,0),(s*13,-6,13),.7); truss(b,(s*13,6,0),(s*13,6,12),.7); b.o(box((s*16.5,-4.6,5.2),(5.4,.35,7.6),'dark')); 
        i=len(b.T); b.tris([[(s*16.5-2.5,-4.80,1.6),(s*16.5+2.5,-4.80,1.6),(s*16.5+2.5,-4.80,8.8)],[(s*16.5-2.5,-4.80,1.6),(s*16.5+2.5,-4.80,8.8),(s*16.5-2.5,-4.80,8.8)]],[[(0,-1,0)]*3]*2,'screen'); b.T[-1]=b.T[-1]+(np.array([[(0,0),(1,0),(1,1)],[(0,0),(1,1),(0,1)]],float),1.)
        for k in range(8): b.o(box((s*11.6,-6.9+.10*k,10.6-.62*k),(1.5,1.0,.56),'black',rot=(-.05*k,0,0)),box((s*11.6,-7.42+.10*k,10.6-.62*k),(1.3,.02,.44),'steel',rot=(-.05*k,0,0)))
        for k in range(3): b.o(box((s*(8+1.7*k),-8.0,.55),(1.6,1.2,1.1),'black',.03),cyl((s*(8+1.7*k),-8.62,.55),.42,.04,'dark','y',16))
    n=14; arc=[(13.4*math.cos(math.pi*(1-t)),13+4.2*math.sin(math.pi*t)) for t in np.linspace(0,1,n+1)]
    for y in (-7.5,-1,6):
        for i in range(n): truss(b,(arc[i][0],y,arc[i][1]),(arc[i+1][0],y,arc[i+1][1]),.5,n=1)
    for i in range(n):
        a,c=arc[i],arc[i+1]; m=['magenta','orange','yellow','teal','purple'][i%5]; nx,nz=-(c[1]-a[1]),(c[0]-a[0]); l=math.hypot(nx,nz); N=(nx/l,0,nz/l)
        for sg in (1,-1): q=[(a[0],-8,a[1]+.35),(c[0],-8,c[1]+.35),(c[0],6.6,c[1]+.35),(a[0],6.6,a[1]+.35)]; t=[[q[0],q[1],q[2]],[q[0],q[2],q[3]]]; t=t if sg>0 else [x[::-1] for x in t]; b.tris(t,[[tuple(sg*np.array(N))]*3]*2,m)
    b.tris([[(-9,5.6,2.6),(9,5.6,2.6),(9,5.6,11.4)],[(-9,5.6,2.6),(9,5.6,11.4),(-9,5.6,11.4)]],[[(0,-1,0)]*3]*2,'screen'); b.T[-1]=b.T[-1]+(np.array([[(0,0),(1,0),(1,1)],[(0,0),(1,1),(0,1)]],float),1.); b.o(box((0,5.9,7),(18.6,.4,9.4),'black'),box((0,1.5,2.4),(5,1.4,1.2),'black',.05),box((0,.78,2.4),(4.6,.02,.9),'glow_white'))
    for i in range(12): x=-11+2*i; b.o(cyl((x,-7.4,12.2+ (13.4**2-min(13.3,abs(x))**2)**.5*.31),.18,.4,'black',n=10),cyl((x,-7.4,11.98+(13.4**2-min(13.3,abs(x))**2)**.5*.31),.15,.04,'glow_white',n=10))
    b.o(text('MONTELLA FEST',2.2,'glow_warm',.12,(0,-8.3,18.4)))
    # ferris wheel
    b=P('ferris_base',ao=False); 
    for y in (-2.2,2.2):
        for s in (-1,1): b.o(tube([(s*8,y*1.6,0),(0,y,16)],.30,'white',10))
        b.o(tube([(-4.0,y*1.3,8),(4.0,y*1.3,8)],.14,'white',8))
    b.o(cyl((0,0,16),.55,5.6,'magenta','y',18),box((0,0,.4),(18,8,.8),'concrete'),box((0,-4.6,1.4),(5,2,1.2),'magenta',.1))
    b=P('ferris_rotor',ao=False); R=14
    for y in (-1.5,1.5):
        b.o(tube([(R*math.cos(a),y,R*math.sin(a)) for a in np.linspace(0,2*math.pi,48,endpoint=False)],.12,'white',6,True),tube([(R*.7*math.cos(a),y,R*.7*math.sin(a)) for a in np.linspace(0,2*math.pi,36,endpoint=False)],.08,'magenta',5,True))
        for k in range(16): a=2*math.pi*k/16; b.o(tube([(0,y,0),(R*math.cos(a),y,R*math.sin(a))],.06,'white',5)); 
    for k in range(48): a=2*math.pi*k/48; b.o(box((R*math.cos(a),-1.66,R*math.sin(a)),(.2,.08,.2),['glow_warm','glow_white'][k%2]))
    for k in range(16): a=2*math.pi*k/16; b.o(tube([(R*math.cos(a),-1.5,R*math.sin(a)),(R*math.cos(a),1.5,R*math.sin(a))],.06,'white',5))
    b=P('ferris_cab',ao=False); b.o(box((0,0,-1.9),(1.6,1.6,.9),'white',.2,seg=3),box((0,0,-1.62),(1.66,1.66,.18),'magenta',.05),lathe([(1.0,-.55),(.7,-.25),(0,-.05)],'magenta',14,'z')); [b.o(tube([(x*.7,y*.7,-1.6),(x*.7,y*.7,-.45)],.03,'steel',5)) for x in (-1,1) for y in (-1,1)]
    # start gate
    b=P('gate',dissolve=2,ao=False); 
    for s in (-1,1):
        truss(b,(s*9,-.6,0),(s*9,-.6,7.6),.6); truss(b,(s*9,.6,0),(s*9,.6,7.6),.6); b.o(box((s*9,0,.3),(2.2,2.8,.6),'concrete',.05),box((s*9,-.98,4.2),(1.5,.08,5.6),'magenta'),box((s*9,.98,4.2),(1.5,.08,5.6),'magenta'))
        for k in range(5): b.o(prism([(s*9-.6,2.0+k*.95),(s*9,2.35+k*.95),(s*9+.6,2.0+k*.95),(s*9+.6,2.3+k*.95),(s*9,2.65+k*.95),(s*9-.6,2.3+k*.95)],-1.06,-1.03,'yellow','xz'),prism([(s*9-.6,2.0+k*.95),(s*9,2.35+k*.95),(s*9+.6,2.0+k*.95),(s*9+.6,2.3+k*.95),(s*9,2.65+k*.95),(s*9-.6,2.3+k*.95)],1.03,1.06,'yellow','xz'))
    b.o(box((0,0,8.5),(20,1.9,2.2),'magenta',.12,seg=2),box((0,0,7.32),(20.1,2.0,.18),'yellow'),box((0,0,9.68),(20.1,2.0,.18),'yellow'),text('MONTELLA FEST',1.75,'glow_white',.05,(0,-1.0,8.5)),text('MONTELLA FEST',1.75,'glow_white',.05,(0,1.0,8.5),(math.pi/2,0,math.pi)))
    # tents (3 colours via instance tint), towers, barriers ...
    b=P('tent',dissolve=.2); n=14; 
    S=6; Hh=3.0; 
    def tz(x,y): r=max(abs(x),abs(y))/S; rr=min(1,math.hypot(x,y)/S); return Hh+3.6*(1-min(1,rr))**1.9+.25*(1-r)
    g=np.linspace(-S,S,n+1)
    G=np.array([[(x,y,tz(x,y)) for y in g] for x in g]); s_=grid_soup(G,np.zeros((n+1,n+1,2)))
    if s_.N[...,2].mean()<0: s_=grid_soup(G,np.zeros((n+1,n+1,2)),True)
    b.tris(s_.P,s_.N,'cloth'); b.tris(s_.P[:,::-1]-[0,0,.03],-s_.N[:,::-1],'cloth')
    for x in (-S,S):
        for y in (-S,S): b.o(cyl((x,y,Hh/2),.06,Hh,'white',n=8))
    for a in range(4):
        i=len(b.T)
        for k in range(12): x=-S+k+.5; b.tris([[(x-.5,-S,Hh),(x,-S-.02,Hh-.55),(x+.5,-S,Hh)]],[[(0,-1,0)]*3],'cloth')
        b.xf(i,Rz(a*math.pi/2))
    b.o(cyl((0,0,7.2),.03,1.4,'white',n=6),box((0,0,.45),(4,1.2,.9),'planks'),box((-2,2.5,.5),(1.2,1.2,1),'woodd'))
    b=P('lighttower',dissolve=2); truss(b,(0,0,0),(0,0,11),.6); b.o(box((0,0,.2),(1.6,1.6,.4),'concrete'),box((0,0,11.4),(3.2,.3,1.4),'dark')); [b.o(cyl((-1.2+.8*i,-.2,11.05+.7*j),.28,.12,'glow_white','y',12)) for i in range(4) for j in range(2)]
    b=P('flagpole',ao=False,dissolve=.01); b.o(cyl((0,0,3.6),.045,7.2,'white',n=8),ellipsoid((0,0,7.25),(.09,.09,.09),'yellow',1))
    nx=10; 
    for sg in (1,-1):
        for i in range(nx):
            x0,x1=1.7*i/nx,1.7*(i+1)/nx; q=[(x0,0,4.0),(x1,0,4.0),(x1,0,7.0),(x0,0,7.0)]; t=np.array([[q[0],q[1],q[2]],[q[0],q[2],q[3]]]); uv=np.array([[(x0/1.7,0),(x1/1.7,0),(x1/1.7,1)],[(x0/1.7,0),(x1/1.7,1),(x0/1.7,1)]]); 
            if sg<0: t=t[:,::-1];uv=uv[:,::-1]
            b.T.append((t,np.array([[(0,-sg,0)]*3]*2,float),'flag',uv,1.))
    b=P('barrier'); b.o(tube([(-1.1,0,.12),(-1.1,0,1.05),(1.1,0,1.05),(1.1,0,.12)],.022,'galv',6),tube([(-1.1,0,.22),(1.1,0,.22)],.018,'galv',5)); [b.o(tube([(x,0,.22),(x,0,1.05)],.009,'galv',4)) for x in np.linspace(-.95,.95,13)]; [b.o(box((s*.9,0,.05),(.06,.6,.05),'galv')) for s in (-1,1)]; b.o(box((0,-.02,.72),(1.7,.02,.42),'magenta'))
    b=P('tyres'); [b.o(lathe([(.17,z),(.30,z-.01),(.33,z+.04),(.33,z+.17),(.30,z+.22),(.17,z+.21),(.17,z)],'red' if (k+j)%2 else 'white',14,'z')) or b.xf(len(b.T)-1,T_(x,0,0)) for j,x in enumerate((-.68,0,.68)) for k,z in enumerate((0,.22,.44,.66))]
    b=P('cone'); b.o(box((0,0,.02),(.38,.38,.04),'orange',.01),lathe([(.14,.04),(.105,.22),(.085,.32),(.065,.43),(.03,.66),(0,.67)],'orange',12,'z',['orange','white','orange','white','orange']))
    b=P('hay'); b.o(box((0,0,.4),(1.5,.8,.8),'hay',.06,seg=2),box((-.35,0,.4),(.03,.83,.83),'woodd'),box((.35,0,.4),(.03,.83,.83),'woodd'))
    b=P('stand',dissolve=.2)
    for k in range(6): b.o(box((0,-2.2+.85*k,.25+.42*k),(16,.85,.10),'steel'),box((0,-1.95+.85*k,.62+.42*k),(16,.35,.06),['teal','magenta'][k%2]))
    for x in np.linspace(-7.8,7.8,6): b.o(prism([(-2.6,0),(2.6,0),(2.6,2.4)],x-.05,x+.05,'steel'),tube([(x,2.5,0),(x,2.5,5.6)],.05,'steel',6))
    b.o(box((0,.6,5.7),(17,5.2,.12),'white',rot=(.12,0,0)),box((0,2.6,3.4),(16,.06,2.2),'purple'))
    b=P('truck'); b.o(box((0,0,1.65),(5.2,2.2,2.3),'teal',.15,seg=3),box((3.1,0,1.25),(1.5,2.1,1.5),'cream',.2,seg=3),box((3.55,0,1.65),(.7,1.9,.6),'window'),box((-.3,-1.12,1.95),(3.0,.05,1.0),'glow_warm'),box((-.3,-1.35,1.40),(3.1,.5,.06),'steel'),box((0,0,.45),(6.8,2.0,.25),'black'))
    for i in range(8): b.o(prism([(-1.1,2.85),(-2.1,2.55),(-2.1,2.50),(-1.1,2.80)],-1.9+.4*i,-1.5+.4*i,'magenta' if i%2 else 'cream'))
    [b.o(cyl((x,y,.42),.42,.26,'rubberv','y',18)) for x in (-1.7,2.7) for y in (-.98,.98)]; b.o(text('TACO LOCO',.55,'yellow',.02,(-.3,-1.12,2.62)))
    b=P('container'); b.o(box((0,0,1.3),(6.06,2.44,2.5),'white')); [b.o(box((-2.9+.2*i,s*1.23,1.3),(.10,.05,2.3),'white')) for i in range(30) for s in (-1,1)]; b.o(*[box((x,y,1.3),(.14,.14,2.6),'dark') for x in (-3,3) for y in (-1.2,1.2)],*[box((0,y,z),(6,.14,.14),'dark') for y in (-1.2,1.2) for z in (.07,2.55)])
    # balloon: gores coloured through instance colour + stripe in vertex colour
    b=P('balloon',ao=False,dissolve=.1); prof=[(1.2,-9.2),(2.6,-7.2),(5.0,-3.6),(6.7,0),(7.1,2.2),(6.7,4.4),(5.2,6.6),(2.9,8.1),(0,8.7)]
    from scipy.interpolate import CubicSpline
    k=np.linspace(0,8,20); cs=CubicSpline(range(9),np.array(prof)); pr=[(max(0,float(cs(t)[0])),float(cs(t)[1])) for t in k]; ng=16; 
    G=np.array([[(r*(1+.018*(1-abs((j%4)-2)/2))*math.cos(2*math.pi*j/(ng*4)),r*(1+.018*(1-abs((j%4)-2)/2))*math.sin(2*math.pi*j/(ng*4)),z+14) for r,z in pr] for j in range(0,ng*4+1,2)]); QV=np.zeros(G.shape[:2]+(2,)); QV[...,0]=np.arange(G.shape[0])[:,None]/2; QV[...,1]=np.linspace(0,1,20)
    s_=grid_soup(G,QV); s_=s_ if (s_.N*(s_.P-[0,0,14])).sum(2).mean()>0 else grid_soup(G,QV,True); b.T.append((s_.P,s_.N,'balloon',s_.Q,1.)); b.o(box((0,0,.55),(1.5,1.5,1.1),'woodd',.08)); [b.o(tube([(x*.7,y*.7,1),(x*.85,y*.85,4.9)],.02,'black',4)) for x in (-1,1) for y in (-1,1)]; b.o(cyl((0,0,2.6),.18,.4,'glow_warm',n=8))
    # people: 3 cheering poses, tinted by instance colour
    for nm,arms in (('person_a',((.9,1.25),(-.9,1.25))),('person_b',((.35,1.3),(-1.2,-.4))),('person_c',((1.2,.6),(-1.2,.6)))):
        b=P(nm,dissolve=.1); b.o(tube([(-.09,0,.02),(-.10,0,.45),(-.08,0,.85)],[.055,.06,.085],'blue',7),tube([(.09,0,.02),(.10,0,.45),(.08,0,.85)],[.055,.06,.085],'blue',7),tube([(0,0,.80),(0,0,1.05),(0,-.01,1.38),(0,0,1.46)],[.14,.14,.19,.07],'cloth',9),ellipsoid((0,-.02,1.62),(.095,.11,.13),'skin',2),ellipsoid((0,.02,1.67),(.105,.115,.11),'woodd',2))
        for (ang,up),s in zip(arms,(1,-1)):
            sh=np.array([s*.20,0,1.38]); el=sh+np.array([s*.20,-.06,.16*np.sign(up)]); hd=el+np.array([s*.04,-.05,.27*np.sign(up)]); b.o(tube([sh,el],[.052,.042],'cloth',6),tube([el,hd],[.036,.03],'skin',6))
        for x in (-.1,.1): b.o(box((x,-.05,.04),(.09,.24,.08),'white',.02))
# ====================================================================== roadside
def road():
    b=P('guardrail',dissolve=.2); pr=[(-.02,.42),(-.06,.47),(-.06,.53),(.0,.57),(.0,.60),(-.06,.64),(-.06,.70),(-.02,.75),(-.0,.75),(-.03,.70),(-.03,.64),(.03,.60),(.03,.57),(-.03,.53),(-.03,.47),(.0,.42)]; b.o(prism(pr,-2.02,2.02,'galv')); [b.o(box((x,.10,.38),(.09,.12,.78),'steel')) for x in (-1,1)]; b.o(box((-1,-.07,.58),(.02,.01,.08),'orange'),box((1,-.07,.58),(.02,.01,.08),'orange'))
    b=P('chevron'); b.o(cyl((0,.05,.7),.04,1.4,'galv',n=8),box((0,0,1.45),(1.0,.04,.8),'yellow',.01)); b.o(prism([(-.25,1.12),(.12,1.45),(-.25,1.78),(-.02,1.78),(.35,1.45),(-.02,1.12)],-.032,-.024,'black','xz'))
    b=P('ramp',dissolve=.2); n=12; L=11.;H=2.5; pts=[(-L/2+L*t,H*t**1.75) for t in np.linspace(0,1,n+1)]
    for i in range(n): a,c=pts[i],pts[i+1]; b.o(prism([a,c,(c[0],c[1]-.12),(a[0],a[1]-.12)],-3.2,3.2,'yellow' if i%2 else 'dark'))
    for x in (-3.1,0,3.1):
        for i in range(2,n+1,2): b.o(box((x,pts[i][0]-.06,pts[i][1]/2-.06),(.12,.12,max(.05,pts[i][1]-.1)),'steel'))
    for s in (-1,1): b.o(prism(pts+[(L/2,0)],s*3.24-.04,s*3.24+.04,'magenta')); b.o(cyl((s*3.6,L/2-.3,1.8),.04,3.6,'white',n=6),prism([(L/2-.3,3.6),(L/2-1.2,3.25),(L/2-.3,2.9)],s*3.6-.01,s*3.6+.01,'magenta'))
    b=P('bonus',dissolve=.2); [b.o(box((x,.1,1.2),(.12,.12,2.4),'wood')) for x in (-1.2,1.2)]; b.o(box((0,0,2.0),(3.4,.08,1.7),'magenta',.02),box((0,-.03,2.0),(3.2,.06,1.5),'yellow'),text('XP',1.25,'purple',.04,(0,-.07,2.0)),text('XP',1.25,'purple',.04,(0,.05,2.0),(math.pi/2,0,math.pi)))
    b=P('radar'); b.o(cyl((0,0,2.2),.07,4.4,'galv',n=8),box((0,-.1,4.4),(.5,.6,.35),'yellow',.03),cyl((0,-.42,4.4),.10,.06,'black','y',12),box((0,0,.2),(.5,.5,.4),'concrete')); b.o(tube([(0,0,4.2),(0,-1,4.3)],.03,'galv',6))
    b=P('wall4',dissolve=.2); b.o(box((0,0,.45),(4.05,.42,1.1),'blocks'),box((0,0,1.04),(4.05,.54,.12),'blocks'))
    b=P('fence4'); [b.o(box((x,0,.6),(.12,.12,1.3),'wood',rot=(0,.02,0))) for x in (-2,0)]; [b.o(box((0,-.06,z),(4.1,.04,.12),'wood',rot=(0,.008,0))) for z in (.45,.95)]
    b=P('pole',ao=False); b.o(cyl((0,0,4.2),.13,8.4,'woodd',n=8,r2=.09),box((0,0,7.6),(2.2,.12,.12),'woodd')); [b.o(cyl((x,0,7.75),.05,.16,'white',n=6)) for x in (-1,-.4,.4,1)]
    b=P('turbine_base',ao=False); b.o(cyl((0,0,24),1.5,48,'white',n=18,r2=.8),box((0,.6,48.6),(2.2,5,2.2),'white',.5,seg=3))
    b=P('turbine_rotor',ao=False); b.o(ellipsoid((0,-2.6,0),(1.2,1.6,1.2),'white',2))
    for k in range(3):
        i=len(b.T); b.o(tube([(0,-2.6,.8),(0,-2.6,4),(0,-2.6,12),(0,-2.6,22)],[.45,.95,.6,.10],'white',8)); b.xf(i,Ry(2*math.pi*k/3)@T_(0,-2.6*.75,0)@Sc(1,.25,1)) 
    b=P('watertower'); [b.o(tube([(x*2.2,y*2.2,0),(x*1.5,y*1.5,9)],.10,'steel',6)) for x in (-1,1) for y in (-1,1)]; b.o(lathe([(0,8.6),(1.6,9),(2.3,9.4),(2.3,12.4),(2.45,12.5),(0,14)],'terra',18,'z',['steel','steel','cream','terra','terra'])); [b.o(tube([(x,-2,3+i*3),(-x,-1.8,5+i*3)],.03,'steel',4)) for x in (-1.9,1.9) for i in range(2)]
    b=P('boat'); st=[(0,.0,.95),(.5,.55,.8),(1.6,.95,.62),(3,1.05,.55),(4.6,.95,.58),(5.4,.80,.62)]; 
    G=np.array([[(w*math.sin(a),-x+2.7,.62*(1-math.cos(a)**1.0*1.0)*(z) if False else z-(z-.05)*math.cos(a)**.8 if abs(a)<1.5707 else z) for a in np.linspace(-math.pi/2,math.pi/2,13)] for x,w,z in st]); s_=grid_soup(G,np.zeros(G.shape[:2]+(2,))); s_=s_ if s_.N[...,2].mean()<0 else grid_soup(G,np.zeros(G.shape[:2]+(2,)),True); b.tris(s_.P,s_.N,'teal'); b.tris(s_.P[:,::-1]*[.94,.97,1]+[0,0,.05],-s_.N[:,::-1],'wood'); [b.o(box((0,y,.5),(1.7,.3,.05),'wood')) for y in (-1.6,0,1.2)]
    b=P('pier',dissolve=.2); [b.o(box((0,-20+.5*i+.25,1.6),(3,.46,.08),'wood')) for i in range(80)]; [b.o(cyl((s*1.4,-19+4*i,.0),.14,5,'woodd',n=8)) for i in range(10) for s in (-1,1)]
    b=P('umbrella'); b.o(cyl((0,0,1.2),.035,2.4,'white',n=6)); 
    for k in range(8):
        a0,a1=2*math.pi*k/8,2*math.pi*(k+1)/8; q=[(0,0,2.55),(1.5*math.cos(a0),1.5*math.sin(a0),2.0),(1.5*math.cos(a1),1.5*math.sin(a1),2.0)]; n_=np.cross(np.subtract(q[1],q[0]),np.subtract(q[2],q[0])); n_/=np.linalg.norm(n_); m='magenta' if k%2 else 'cream'; b.tris([q],[[n_]*3],m); b.tris([q[::-1]],[[-n_]*3],m)
    b.o(box((1.3,0,.28),(.7,1.8,.08),'wood'),box((1.3,.85,.5),(.7,.08,.6),'wood',rot=(.5,0,0)))
# ====================================================================== vegetation
def bez(p,q,h,n): p,q=np.array(p,float),np.array(q,float); return [p+(q-p)*t+np.array([0,0,h*4*t*(1-t)]) for t in np.linspace(0,1,n)]
def crown_n(p,c): v=np.array(p,float)-np.array(c,float); return v/(np.linalg.norm(v)+1e-9)
def veg():
    for nm,H,lean,nf,seed in (('palm_a',8.5,1.3,17,1),('palm_b',6.2,-.8,15,2)):
        r=np.random.default_rng(seed); b=P(nm,dissolve=.01); n=11; pts=[(lean*(t**1.8),0.25*math.sin(t*3),H*t) for t in np.linspace(0,1,n)]; b.o(tube(pts,[.30*(1-t)**3*.8+.155+.018*(i%2) for i,t in enumerate(np.linspace(0,1,n))],'bark',8)); top=np.array(pts[-1])
        for k in range(nf):
            a=2*math.pi*k/nf*2.4+r.normal(0,.1); el=.85-1.25*(k/nf)+r.normal(0,.08); L=r.uniform(2.9,3.5); d=np.array([math.cos(a)*math.cos(el),math.sin(a)*math.cos(el),math.sin(el)]); s=np.array([-math.sin(a),math.cos(a),0]); 
            b.card(top+d*.05,s*1.55,d*L,1,n=(d*.3+np.array([0,0,1]))/np.linalg.norm(d*.3+np.array([0,0,1])),seg=4,bend=1.5+.5*r.uniform(),tint=r.uniform(.8,1.1))
        for k in range(6): a=k*1.05; b.o(ellipsoid(top+np.array([.2*math.cos(a),.2*math.sin(a),-.2]),(.12,.12,.15),'woodd',1))
    for nm,H,Rr,ncl,seed,cell,flat in (('tree_a',9.5,3.6,15,3,0,.75),('tree_b',12.5,4.0,18,4,0,.95),('tree_c',5.6,3.3,13,6,2,.45)):
        r=np.random.default_rng(seed); b=P(nm,dissolve=.01); th=H*.5; tr=.20*H/9; pts=[(r.normal(0,.12)*t*2,r.normal(0,.12)*t*2,th*1.15*t) for t in np.linspace(0,1,6)]; b.o(tube(pts,[tr*1.7,tr*1.15,tr,tr*.9,tr*.75,tr*.5],'bark',8)); c0=np.array([0,0,H-Rr*flat*1.0]); cl=[]
        for k in range(ncl):
            z=1-2*(k+.5)/ncl; ph=k*2.39996; q=math.sqrt(1-z*z); p=c0+np.array([q*math.cos(ph)*Rr*.68,q*math.sin(ph)*Rr*.68,max(z,-.45)*Rr*flat*.7])*r.uniform(.8,1.1); cl.append(p)
            if k%3==0: b.o(tube([(0,0,th*.7),tuple((p+np.array([0,0,th*.8]))/2),tuple(p)],[tr*.55,tr*.35,.03],'bark',5))
            sz=Rr*r.uniform(.78,1.02)
            for j in range(4):
                a=r.uniform(0,6.28); el=r.uniform(-.3,1.1); d=np.array([math.cos(a)*math.cos(el),math.sin(a)*math.cos(el),math.sin(el)]); s=np.cross(d,r.normal(size=3)); s/=np.linalg.norm(s); base=p-d*sz*.45; N=crown_n(p+d*sz*.3,c0-np.array([0,0,Rr*.4])); b.card(base,s*sz,d*sz,cell,n=N,tint=.62+.42*np.clip((p[2]-c0[2])/(Rr*flat)*.6+.5,0,1)+r.normal(0,.04))
    for nm,H,Rr,seed,cell,nc in (('bush_a',1.5,1.3,7,0,14),('bush_b',1.2,1.1,8,2,16),('fern',1.1,1.3,9,1,11)):
        r=np.random.default_rng(seed); b=P(nm,ao=False,dissolve=.01)
        for k in range(nc):
            a=2*math.pi*k/nc+r.normal(0,.2); el=r.uniform(.35,1.25) if cell!=1 else r.uniform(.45,.95); d=np.array([math.cos(a)*math.cos(el),math.sin(a)*math.cos(el),math.sin(el)]); s=np.array([-math.sin(a),math.cos(a),r.normal(0,.2)]); L=r.uniform(.8,1.1)*Rr*1.15; N=d+np.array([0,0,.8]); N/=np.linalg.norm(N); b.card(d*.05*np.array([1,1,0])+(0,0,-.05),s*(L if cell!=1 else .5),d*L,cell,n=N,seg=1 if cell!=1 else 3,bend=.0 if cell!=1 else .5,tint=r.uniform(.75,1.1))
    # saguaro cacti
    def ribbed(b,pts,rad,n=10):
        i=len(b.T); b.o(tube(pts,rad,'cactus',n*2)); 
    for nm,H,arms in (('cactus_a',5.2,((0,2.0,1.0,2.2),(2.9,2.6,.95,1.5))),('cactus_b',3.6,((1.1,1.6,.8,1.1),))):
        b=P(nm,dissolve=.01); n=20
        def rib(pts,rad):
            pts=np.array(pts,float); K=len(pts); G=np.zeros((K,n+1,3)); 
            for i in range(K):
                t=pts[min(i+1,K-1)]-pts[max(i-1,0)]; t/=np.linalg.norm(t); a=np.cross(t,[0,0,1] if abs(t[2])<.9 else [0,1,0]); a/=np.linalg.norm(a); c=np.cross(t,a)
                for j in range(n+1): th=2*math.pi*j/n; rr=rad[i]*(1.0 if j%2==0 else .80); G[i,j]=pts[i]+(a*math.cos(th)+c*math.sin(th))*rr
            s_=grid_soup(G,np.zeros((K,n+1,2))); cen=np.repeat(pts[:,None],n+1,1); 
            m=s_.P.mean(1); k=cKD(pts).query(m)[1]; 
            if ((m-pts[k])*s_.N.mean(1)).sum()<0: s_=grid_soup(G,np.zeros((K,n+1,2)),True)
            b.tris(s_.P,s_.N,'cactus')
        from scipy.spatial import cKDTree as cKD
        rib([(0,0,H*t) for t in (0,.1,.4,.75,.92,.98,1.)],[.24,.27,.31,.29,.22,.12,.01])
        for a,z,o,h in arms: d=np.array([math.cos(a),math.sin(a),0]); rib([np.array([0,0,z])+d*.1,np.array([0,0,z-.05])+d*o*.6,np.array([0,0,z+.1])+d*o*.95,np.array([0,0,z+.5])+d*o*1.05,np.array([0,0,z+h*.9])+d*o*1.05,np.array([0,0,z+h])+d*o*1.05],[.15,.17,.19,.20,.17,.01])
    b=P('agave',dissolve=.01); r=np.random.default_rng(4)
    for k in range(20):
        a=k*2.39996; el=.25+1.15*k/20; L=1.05-.25*k/20; d=np.array([math.cos(a)*math.cos(el),math.sin(a)*math.cos(el),math.sin(el)]); s=np.array([-math.sin(a),math.cos(a),0]); u=np.cross(s,d); u=u if u[2]>0 else -u; q=[]
        for t,w,up in ((0,.07,0),(.45,.085,.02),(1,.002,.10)): c=d*L*t+np.array([0,0,up]); q.append((c-s*w,c-u*.025*(1-t),c+s*w))
        for i in range(2):
            for j in range(2): t=np.array([[q[i][j],q[i][j+1],q[i+1][j+1]],[q[i][j],q[i+1][j+1],q[i+1][j]]]); n_=np.cross(t[0,1]-t[0,0],t[0,2]-t[0,0]); n_/=np.linalg.norm(n_)+1e-9; t=t if n_[2]>0 else t[:,::-1]; n_=n_ if n_[2]>0 else -n_; b.T.append((t,np.array([[n_]*3]*2),'teal' if False else 'agv')); b.T.append((t[:,::-1],np.array([[-n_]*3]*2),'agv'))
    b=P('prickly',dissolve=.01)
    for (x,y,z,s,a) in ((0,0,.30,.34,.2),(.28,.05,.68,.27,.9),(-.25,0,.70,.28,-.3),(.05,.1,.92,.25,1.6),(.48,.1,1.0,.2,.4),(-.42,-.05,1.05,.21,-.8),(.02,-.3,.55,.26,1.4)):
        o=ellipsoid((0,0,0),(s,.07,s*1.25),'cactus',2); o.matrix_world=T_(x,y,z)@Rz(a); b.o(o); b.o(ellipsoid((x,y,z+s*1.25),(.045,.045,.06),'magenta',1))
    from mathutils import noise as mn
    for nm,sc_,seed in (('rock_a',(1.6,1.3,1.0),1),('rock_b',(3.4,2.6,2.6),2),('rock_c',(.55,.45,.35),3)):
        bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=4 if nm!='rock_c' else 3,radius=1)
        for v in bm.verts:
            p=v.co.normalized(); q=p*1.3+Vector((seed*7,0,0)); d=.75+.38*mn.noise(q)+.16*mn.noise(q*2.6); cell=mn.voronoi(q*1.5)[0]; d-=.22*max(0,.35-cell[0]); v.co=Vector((p.x*sc_[0],p.y*sc_[1],p.z*sc_[2]))*d; v.co.z=max(v.co.z,-sc_[2]*.35)
        o=newobj('r',bm); m=o.modifiers.new('d','DECIMATE'); m.ratio=.42 if nm!='rock_c' else .35; o.data.materials.append(mat('rock')); o.data.polygons.foreach_set('use_smooth',[True]*len(o.data.polygons)); b=P(nm,dissolve=.01); b.o(o)
    b=P('grass',ao=False,dissolve=.01)
    for k in range(3): a=math.pi*k/3+.3; b.card((0,0,-.04),(math.cos(a)*.75,math.sin(a)*.75,0),(0,0,.62),3,n=(0,0,1))
FLAT['agv']=(.27,.36,.27,.6); MATS['agv']=(FLAT['agv'][:3],0,.6,None,1,0)

def shoot(names,path,cam=(14,-22,9),look=(0,0,3),res=(900,600),samples=12):
    from cars import render
    render(path,cam,look,res,samples)
IMP=['palm_a','palm_b','tree_a','tree_b','tree_c','cactus_a','cactus_b']
def impostors():
    """orthographic Cycles renders of the trees -> far-LOD atlas (4x2 cells of 256)"""
    from PIL import Image
    from scipy.ndimage import distance_transform_edt
    sc=bpy.context.scene; sc.render.engine='CYCLES'; sc.cycles.samples=32; sc.cycles.use_denoising=False; sc.render.film_transparent=True; sc.render.resolution_x=sc.render.resolution_y=256; sc.view_settings.view_transform='Standard'; sc.render.image_settings.color_mode='RGBA'
    w=bpy.data.worlds.new('w'); w.use_nodes=True; w.node_tree.nodes['Background'].inputs[0].default_value=(1,1,1,1); w.node_tree.nodes['Background'].inputs[1].default_value=.8; sc.world=w
    l=bpy.data.lights.new('s','SUN'); l.energy=1.5; lo=bpy.data.objects.new('s',l); lo.rotation_euler=(.6,.3,0); bpy.context.collection.objects.link(lo); cd=bpy.data.cameras.new('c'); cd.type='ORTHO'; co=bpy.data.objects.new('c',cd); bpy.context.collection.objects.link(co); sc.camera=co
    at=np.zeros((512,1024,4),np.float32); meta={}
    for i,n in enumerate(IMP):
        for o in bpy.data.objects: 
            if o.type=='MESH': o.hide_render=o.name!=n
        o=bpy.data.objects[n]; V=np.array([v.co for v in o.data.vertices]); lo_,hi=V.min(0),V.max(0); H=hi[2]; W=2*np.abs(V[:,:2]).max(); S=max(H,W)*1.04; cd.ortho_scale=S; co.location=(0,-60,S/2-.02*S); co.rotation_euler=(math.pi/2,0,0); sc.render.filepath=f'/tmp/x/imp_{n}.png'; bpy.ops.render.render(write_still=True)
        A=np.asarray(Image.open(sc.render.filepath).convert('RGBA')).astype(np.float32); ix=distance_transform_edt(A[...,3]<120,return_distances=False,return_indices=True); A=A.copy(); A[...,:3]=A[...,:3][ix[0],ix[1]]; at[(i//4)*256:(i//4)*256+256,(i%4)*256:(i%4)*256+256]=A; meta[n]=round(float(S),3)
    Image.fromarray(at.astype('uint8'),'RGBA').save(GAME+'tex/impostor.png'); import json; json.dump({'order':IMP,'size':meta},open(GAME+'props/impostor.json','w'))
    for o in bpy.data.objects: o.hide_render=False
if __name__=='__main__':
    bpy.ops.wm.read_factory_settings(use_empty=True); a=sys.argv[1:]; grp=[x for x in ('town','fest','road','veg') if x in a] or ['town','fest','road','veg']
    for gname in grp:
        ALL.clear(); globals()[gname](); obs=[b.finish() for b in ALL]; print(gname,{b.name:b.tris_n for b in ALL},flush=True)
        for o in obs: o.select_set(True)
        if gname=='veg' and 'imp' in a: impostors()
        bpy.ops.object.select_all(action='DESELECT'); 
        for o in obs: o.select_set(True)
        bpy.ops.export_scene.gltf(filepath=GAME+f'props/{gname}.glb',use_selection=True,export_apply=False,export_animations=False,export_image_format='NONE',export_vertex_color='ACTIVE',export_all_vertex_colors=False)
        if 'render' in a:
            x=0; y=0; rowh=0
            for o in obs:
                V=np.array([v.co for v in o.data.vertices]); w=np.ptp(V[:,0])+1.5; 
                if x+w>66: x=0; y+=rowh+3; rowh=0
                o.location=(x-V[:,0].min()-33,y-V[:,1].min(),0 if V[:,2].min()>-.6 else -V[:,2].min()); x+=w; rowh=max(rowh,np.ptp(V[:,1]))
            from cars import render; mxz=max(np.array([v.co for v in o.data.vertices])[:,2].max() for o in obs); d={'town':1.0,'fest':1.05,'road':1.0,'veg':.8}[gname]
            render(f'/tmp/x/p_{gname}.png',(-8*d,-46*d,24*d),(0,y*.45,4),(1500,900),8,lens=32)
        for o in obs: bpy.data.objects.remove(o,do_unlink=True)
