"""Builds the game's PBR texture pack.  Scanned CC0 sources (ambientCG / Poly Haven, fetched through the MatSynth
dataset) are resized and packed:  *_a = albedo,  *_n = normal.xy + roughness(B)."""
import numpy as np, os, sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
from scipy.ndimage import gaussian_filter, map_coordinates
SRC='/opt/tools/mat/'; OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../game/assets/tex/'); os.makedirs(OUT,exist_ok=True)
def img(n,c,s): return np.asarray(Image.open(f'{SRC}{n}_{c}.png').convert('RGB' if c in('basecolor','normal') else 'L').resize((s,s),Image.LANCZOS)).astype(np.float32)/255
def save(name,a,n,r):
    Image.fromarray((np.clip(a,0,1)*255+.5).astype('uint8')).save(OUT+name+'_a.png')
    p=np.dstack([n[...,0],n[...,1],r]); Image.fromarray((np.clip(p,0,1)*255+.5).astype('uint8')).save(OUT+name+'_n.png')
def grade(a,mean=None,sat=1.,con=1.,flat=0.):
    if flat:   # remove large blotches that would show tiling
        lo=np.dstack([gaussian_filter(a[...,i],a.shape[0]/10,mode='wrap') for i in range(3)]); a=a-(lo-lo.mean((0,1)))*flat
    m=a.mean((0,1)); a=(a-m)*con+(np.array(mean) if mean is not None else m); g=a.mean(2,keepdims=True); return np.clip(g+(a-g)*sat,0,1)
def pack(name,src,s=1024,rmul=1.,radd=0.,nk=1.,**k):
    a,n,r=img(src,'basecolor',s),img(src,'normal',s),img(src,'roughness',s); n=.5+(n-.5)*nk; save(name,grade(a,**k),n,np.clip(r*rmul+radd,.05,1))
def nrm(h,k):
    dx=(np.roll(h,-1,1)-np.roll(h,1,1))*k; dy=(np.roll(h,-1,0)-np.roll(h,1,0))*k; l=np.sqrt(dx*dx+dy*dy+1); return np.dstack([-dx/l*.5+.5,dy/l*.5+.5])
def fbm(s,beta,seed,lo=1):
    r=np.random.default_rng(seed); f=np.hypot(*np.meshgrid(np.fft.fftfreq(s)*s,np.fft.fftfreq(s)*s)); f[0,0]=1; A=np.where(f<lo,0,f**-beta); A[0,0]=0
    x=np.fft.ifft2(np.fft.fft2(r.normal(size=(s,s)))*A).real; return x/x.std()
pack('asphalt','th_asphalt_002',mean=(.215,.213,.215),sat=.4,con=.9,flat=.8)
pack('asphalt_worn','acg_asphalt_025_c',mean=(.25,.245,.24),sat=.5,flat=.7)
pack('dirt','th_red_laterite_soil_stones',mean=(.50,.345,.225),sat=.85,flat=.7)
pack('cobble','th_cobblestone_floor_004',flat=.4,mean=(.43,.39,.35))
pack('rock','th_rock_boulder_dry',flat=.6,mean=(.44,.36,.29),nk=1.3)


pack('plaster','th_white_plaster_rough_001',mean=(.86,.85,.83),sat=.4,flat=.3)
pack('plaster2','acg_painted_plaster_010',mean=(.82,.80,.77),sat=.3,flat=.2,con=1.3)
pack('rooftile','th_roof_tiles_014',s=512,flat=.4,mean=(.56,.27,.16)); pack('ceramic','th_ceramic_roof_001',flat=.3,mean=(.60,.30,.18))
pack('bark','th_bark_willow',s=512); pack('concrete','acg_concrete_033',mean=(.56,.55,.53),flat=.6)
pack('planks','th_weathered_brown_planks',s=512); pack('leather','acg_leather_026',s=512,mean=(.5,.5,.5),sat=0)
pack('blocks','th_large_sandstone_blocks_001',flat=.3,mean=(.60,.52,.40)); pack('forest','th_brown_mud_leaves_001',flat=.6,mean=(.27,.235,.15)); pack('gravel','th_gravel_stones',flat=.5)
# grass: ground037 (ambientCG via Terrain3D demo)
g=Image.open('/opt/tools/gt/ground037_alb_ht.png').convert('RGB').resize((1024,1024),Image.LANCZOS); n=np.asarray(Image.open('/opt/tools/gt/ground037_nrm_rgh.png').convert('RGBA').resize((1024,1024),Image.LANCZOS)).astype(float)/255
save('grass',grade(np.asarray(g).astype(float)/255,flat=.7,sat=.72,mean=(.33,.34,.165)),n[...,:2],n[...,3])
# sand: wind ripples
s=1024; y,x=np.mgrid[0:s,0:s]/s; w=fbm(s,2.2,1,1)*.018+fbm(s,1.7,2,4)*.004; rp=np.sin(2*np.pi*(14*(y+w)+3*x)); rp=np.where(rp>0,rp**.7,-(-rp)**1.4 if False else rp)*(.55+.45*np.clip(fbm(s,2,3)*.5+.5,0,1)); fine=np.random.default_rng(4).normal(size=(s,s)); fine=gaussian_filter(fine,.7,mode='wrap'); h=rp*2.2+fbm(s,1.6,5,6)*.7+fine*.55
hh=(h-h.min())/np.ptp(h); a=np.array([.74,.61,.43])[None,None]*(0.80+.34*hh[...,None])+fine[...,None]*.035; save('sand',a,nrm(h,.35),np.full((s,s),.92))
# water normal + generic noise
h=sum(fbm(512,1.5,20+i,lo)*k for i,(lo,k) in enumerate(((2,1.),(6,.6)))); Image.fromarray((np.dstack([nrm(h,.55),np.ones((512,512))])*255).astype('uint8')).save(OUT+'water_n.png')
N=np.dstack([np.clip(fbm(512,b,30+i,lo)*.18+.5,0,1) for i,(b,lo) in enumerate(((1.6,2),(1.1,8),(2.,1)))]); Image.fromarray((N*255).astype('uint8')).save(OUT+'noise.png')
# carbon twill
s=256; y,x=np.mgrid[0:s,0:s]//16; t=((x+y)%4<2); a=np.where(t,.055,.022)[...,None]*np.ones(3); gx=np.where(t,.62,.38); save('carbon',a,np.dstack([gx,1-gx]),np.full((s,s),.35))
# honeycomb grille
s=256; yy,xx=np.mgrid[0:s,0:s]/s*4; 
def hexd(px,py):
    px=px*1.0; py=py*2/np.sqrt(3)*.866*1.1547; q=np.stack([np.hypot((px-np.round(px)),(py-np.round(py/2)*2)),np.hypot((px-.5-np.round(px-.5)),(py-1-np.round((py-1)/2)*2))]); return q.min(0)
d=hexd(xx,yy); a=np.where(d<.42,.004,.05)[...,None]*np.ones(3); save('mesh',a,nrm(gaussian_filter(np.where(d<.42,0,1.),1.5,mode='wrap'),2.),np.where(d<.42,.95,.3))
print('ok',len(os.listdir(OUT)))
