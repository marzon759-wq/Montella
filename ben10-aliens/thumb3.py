import sys; sys.argv=['x']
from render import keyed, omni_symbol, font, GREEN
from PIL import Image, ImageDraw, ImageFilter
import numpy as np
W,H=1280,720
yy,xx=np.mgrid[0:H,0:W]
r=np.sqrt(((xx-W*0.7)/W)**2+((yy-H*0.45)/H)**2)
bg=np.clip(1-r*1.5,0,1)[...,None]*np.array([60,200,60])+np.array([6,14,8])
im=Image.fromarray(bg.astype(np.uint8)).convert('RGBA')
d=ImageDraw.Draw(im)
for x in range(-H,W,60): d.line([(x,0),(x+H,H)],fill=(20,60,25,255),width=2)
def put(k,h,x,y,glow=(110,240,60)):
    p=Image.open(k).convert('RGBA') if k.endswith('.png') else keyed(f'portrait/{k}.jpg'); p=p.resize((int(p.width*h/p.height),h),Image.LANCZOS)
    s=Image.new('RGBA',p.size,glow+(0,)); s.putalpha(p.getchannel('A'))
    g=Image.new('RGBA',(W,H),(0,0,0,0)); g.alpha_composite(s,(x,y)); g=g.filter(ImageFilter.GaussianBlur(20))
    im.alpha_composite(g); im.alpha_composite(g); im.alpha_composite(p,(x,y)); return p
im2=Image.new('RGBA',(W,H),(0,0,0,0))
# place alien x on the right
im=Image.fromarray(bg.astype(np.uint8)).convert('RGBA'); d=ImageDraw.Draw(im)
for x in range(-H,W,60): d.line([(x,0),(x+H,H)],fill=(20,60,25,255),width=2)
put('upchuck',260,40,440,(240,80,60))
p=Image.open('portrait/alienx_key.png'); h=700; p=p.resize((int(p.width*h/p.height),h),Image.LANCZOS)
put('portrait/alienx_key.png',700,W-p.width-60,30)
put('fourarms',360,W-p.width-380,330,(240,80,60))
d=ImageDraw.Draw(im)
d.text((40,30),"34 UZAYLI",font=font(110),fill=(255,255,255),stroke_width=8,stroke_fill=(0,0,0))
d.text((40,160),"EN ZAYIFTAN",font=font(80),fill=(255,90,70),stroke_width=7,stroke_fill=(0,0,0))
d.text((40,250),"EN GÜÇLÜYE",font=font(80),fill=GREEN,stroke_width=7,stroke_fill=(0,0,0))
d.ellipse([W-300,40,W-160,180],fill=(255,215,40),outline=(0,0,0),width=7)
d.text((W-230,112),"#1",font=font(70),fill=(0,0,0),anchor='mm')
d.rounded_rectangle([320,560,560,640],20,fill=(200,40,40),outline=(0,0,0),width=5)
d.text((440,600),"#33",font=font(38),fill=(255,255,255),anchor='mm')
im.alpha_composite(omni_symbol(110),(W-130-10,H-130))
im.convert('RGB').save('kapak_thumbnail_tek_liste.jpg',quality=92)
