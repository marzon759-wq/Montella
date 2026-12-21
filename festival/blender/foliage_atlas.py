"""Models real leaves/branches in Blender and renders them (Cycles, transparent film) into the foliage atlas."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from carlib import *
from PIL import Image
from scipy.ndimage import distance_transform_edt
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../game/assets/tex/'); rng=np.random.default_rng(3); TMP='/tmp/x/'
bpy.ops.wm.read_factory_settings(use_empty=True); sc=bpy.context.scene
def lmat(n,c):
    m=bpy.data.materials.new(n); m.use_nodes=True; nt=m.node_tree; b=nt.nodes['Principled BSDF']; b.inputs['Base Color'].default_value=(*c,1); b.inputs['Roughness'].default_value=.55; return m
V=[];F=[];MI=[]; mats=[]
def leaf(p,ang,L,W,mi,curl=.15,fold=.25,z=0.,seg=5,tipw=.12):
    """leaf blade lying mostly in XY, pointing along ang"""
    d=np.array([math.cos(ang),math.sin(ang),0]); s=np.array([-d[1],d[0],0]); b=len(V)
    for i in range(seg+1):
        t=i/seg; w=W*(math.sin(math.pi*min(t*.92+.06,1))**.8)*(1-t*.25); c=np.array(p)+d*L*t+np.array([0,0,z+curl*L*(t-t*t*1.6)])
        for k in (-1,0,1): V.append(c+s*w*k*.5+np.array([0,0,-abs(k)*w*fold*-1]))
    for i in range(seg):
        for k in (0,1): a=b+i*3+k; F.append((a,a+1,a+4,a+3)); MI.append(mi)
def stem(p,q,w,mi):
    p,q=np.array(p,float),np.array(q,float); d=(q-p)/np.linalg.norm(q-p); s=np.array([-d[1],d[0],0])*w/2; b=len(V); V.extend([p-s,p+s,q+s*.6,q-s*.6]); F.append((b,b+1,b+2,b+3)); MI.append(mi)
def flush(cols):
    global V,F,MI
    me=bpy.data.meshes.new('m'); me.from_pydata([tuple(v) for v in V],[],F)
    for i,c in enumerate(cols): me.materials.append(lmat(f'l{i}',c))
    me.polygons.foreach_set('material_index',MI); me.polygons.foreach_set('use_smooth',[True]*len(F)); o=bpy.data.objects.new('o',me); bpy.context.collection.objects.link(o); V=[];F=[];MI=[]; return o
def shot(name,res=512):
    sc.render.engine='CYCLES'; sc.cycles.samples=24; sc.cycles.use_denoising=False; sc.render.film_transparent=True; sc.render.resolution_x=sc.render.resolution_y=res; sc.view_settings.view_transform='Standard'
    sc.render.image_settings.file_format='PNG'; sc.render.image_settings.color_mode='RGBA'
    w=bpy.data.worlds.new('w'); w.use_nodes=True; w.node_tree.nodes['Background'].inputs[0].default_value=(1,1,1,1); w.node_tree.nodes['Background'].inputs[1].default_value=.85; sc.world=w
    cd=bpy.data.cameras.new('c'); cd.type='ORTHO'; cd.ortho_scale=1; c=bpy.data.objects.new('c',cd); c.location=(.5,.5,5); bpy.context.collection.objects.link(c); sc.camera=c
    l=bpy.data.lights.new('s','SUN'); l.energy=1.6; lo=bpy.data.objects.new('s',l); lo.rotation_euler=(.5,.4,0); bpy.context.collection.objects.link(lo)
    sc.render.filepath=TMP+name+'.png'; bpy.ops.render.render(write_still=True)
    for o in list(bpy.data.objects): bpy.data.objects.remove(o,do_unlink=True)
    return np.asarray(Image.open(TMP+name+'.png').convert('RGBA')).astype(np.float32)
def shade(base,n,s=.25): return [tuple(np.clip(np.array(base)*(1+s*(2*i/(n-1)-1))*np.array([1+.2*(i%2),1,1-.1*(i%3)]),0,1)) for i in range(n)]
# 0 broad-leaf branch cluster
for br in range(9):
    a=math.pi/2+(br-4)*.30+rng.normal(0,.06); L=.40+.10*math.cos((br-4)*.4)+rng.uniform(-.04,.05); p0=np.array([.5,.06,0]); 
    p1=p0+np.array([math.cos(a),math.sin(a),0])*L*1.45; p1[:2]=np.clip(p1[:2],.08,.92); stem(p0,p1,.012,5)
    for i in range(17):
        t=.22+.78*i/16; p=p0+(p1-p0)*t; sd=1 if i%2 else -1; leaf((*p[:2],rng.uniform(0,.12)),a+sd*rng.uniform(.5,1.2),rng.uniform(.085,.13),rng.uniform(.045,.062),int(rng.integers(0,5)))
flush(shade((.10,.20,.035),5,.4)+[(.12,.08,.05)]); A0=shot('leaf0')
# 1 palm frond (pointing +Y)
stem((.5,.0,.05),(.5,.97,.05),.022,4)
for i in range(62):
    t=i/61; y=.10+.86*t; L=(.42*math.sin(math.pi*(t*.80+.16))**.7+.03)*rng.uniform(.93,1.05)
    for s in (-1,1): leaf((.5+s*.004,y,rng.uniform(0,.03)),math.pi/2-s*(1.12-.62*t+rng.normal(0,.035)),min(L,.47),.023,int(rng.integers(0,4)),curl=.05,fold=.5)
flush(shade((.13,.22,.05),4,.3)+[(.30,.27,.10)]); A1=shot('leaf1')
# 2 dry-land bush twig
for br in range(13):
    a=math.pi/2+(br-6)*.22+rng.normal(0,.08); L=rng.uniform(.55,.88); p0=np.array([.5+rng.normal(0,.03),.03,0]); p1=p0+np.array([math.cos(a),math.sin(a),0])*L; p1[:2]=np.clip(p1[:2],.05,.95); stem(p0,p1,.007,4)
    for i in range(24):
        t=.18+.82*i/23; p=p0+(p1-p0)*t; leaf((*p[:2],rng.uniform(0,.1)),a+rng.uniform(-1.1,1.1),rng.uniform(.035,.07),rng.uniform(.016,.026),int(rng.integers(0,4)))
flush(shade((.21,.24,.09),4,.35)+[(.22,.16,.10)]); A2=shot('leaf2')
# 3 grass tuft with seed heads
for i in range(80):
    x=.5+rng.normal(0,.13); a=math.pi/2-(x-.5)*2.1+rng.normal(0,.16); L=rng.uniform(.35,.93); b=len(V); p=np.array([x,.0,rng.uniform(0,.1)]); q=rng.normal(0,.16); mi=int(rng.integers(0,4))
    for k in range(9): 
        t=k/8; an=a+q*t*1.2; w=.013*(1-t)**.6+.001; V.append(p+[-w,0,0]); V.append(p+[w,0,0]); p=p+np.array([math.cos(an),math.sin(an),0])*L/8
    for k in range(8): F.append((b+2*k,b+2*k+1,b+2*k+3,b+2*k+2)); MI.append(mi)
flush(shade((.24,.26,.085),4,.4)); A3=shot('leaf3')
def bleed(a):
    al=a[...,3]; i=distance_transform_edt(al<140,return_distances=False,return_indices=True); o=a.copy(); o[...,:3]=a[...,:3][i[0],i[1]]; return o
im=np.zeros((1024,1024,4),np.float32); 
for k,A in enumerate((A0,A1,A2,A3)): im[(k//2)*512:(k//2)*512+512,(k%2)*512:(k%2)*512+512]=bleed(A)
Image.fromarray(im.astype('uint8'),'RGBA').save(OUT+'foliage.png')
