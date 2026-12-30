"""sheet3.py out.png yaw dist ty clip:t clip:t ...   quick contact sheet"""
import sys,json,os
os.environ.setdefault('BG','120,130,140'); os.environ.setdefault('BRIGHT','1.7')
from multiprocessing import Pool
from PIL import Image,ImageDraw
from preview import *
A=os.path.dirname(os.path.abspath(__file__))+'/../src/main/resources/assets/wendigo/'
out,yaw,dist,ty,*cl=sys.argv[1:]
geo=json.load(open(A+'geo/wendigo.geo.json')); an=json.load(open(A+'animations/wendigo.animation.json')); tex=Image.open(A+'textures/entity/wendigo.png').convert('RGBA')
Z=int(os.environ.get('SIZE','300'))
def go(c):
    n,t=c.split(':'); y=float(yaw)
    im=render(build_quads(geo,Anim(an,'animation.wendigo.'+n),float(t)),tex,Z,y,6,float(dist),(0,float(ty),0),fog=False); ImageDraw.Draw(im).text((5,5),c,fill=(255,255,0)); return im
if __name__=='__main__':
    with Pool(4) as p: ims=p.map(go,cl)
    k=int(os.environ.get('COLS','6')); k=min(k,len(ims)); m=Image.new('RGB',(Z*k,Z*((len(ims)+k-1)//k)))
    for i,im in enumerate(ims): m.paste(im,(i%k*Z,i//k*Z))
    m.save(out)
