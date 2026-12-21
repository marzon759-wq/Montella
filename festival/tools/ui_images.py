from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np
U='/home/user/Montella/festival/game/assets/ui/'; F='/home/user/Montella/festival/game/assets/fonts/Exo2-Italic.ttf'
def font(s,w=900): f=ImageFont.truetype(F,s); f.set_variation_by_axes([w]); return f
def grad(w,h):
    y,x=np.mgrid[0:h,0:w]; t=(x/w*.6+y/h*.4)[...,None]; a=np.array((255,0,102));b=np.array((255,138,0));c=np.array((90,20,160)); g=np.where(t<.5,c+(a-c)*t*2,a+(b-a)*(t-.5)*2); return Image.fromarray(g.astype('uint8'))
s=1024; im=grad(s,s).convert('RGBA'); d=ImageDraw.Draw(im)
d.ellipse((262,170,762,670),fill=(255,214,90,255))
for i in range(6): y=430+i*42; d.rectangle((240,y,784,y+8+i*4),fill=tuple(int(v) for v in grad(s,s).getpixel((512,y)))+(255,))
d.polygon([(0,760),(230,520),(380,660),(560,470),(800,700),(900,620),(1024,760),(1024,1024),(0,1024)],fill=(38,10,74,255))
d.polygon([(440,1024),(505,700),(519,700),(584,1024)],fill=(255,255,255,255)); d.polygon([(300,1024),(500,690),(524,690),(724,1024)],outline=(255,255,255,255),width=8)
f=font(210); d.text((512,250),"M",font=font(430),fill=(255,255,255,255),anchor="mm",stroke_width=14,stroke_fill=(38,10,74,255))
im.convert('RGB').resize((512,512),Image.LANCZOS).save(U+'icon.png'); im.resize((192,192),Image.LANCZOS).save(U+'icon192.png'); im.resize((432,432),Image.LANCZOS).save(U+'icon432.png')
L=Image.new('RGBA',(1100,300),(0,0,0,0)); d=ImageDraw.Draw(L); m=Image.new('L',(1100,300),0); dm=ImageDraw.Draw(m); dm.text((550,110),"MONTELLA",font=font(190),fill=255,anchor="mm"); L.paste(Image.new('RGBA',(1100,300),(255,255,255,255)),(0,0),m)
m=Image.new('L',(1100,300),0); dm=ImageDraw.Draw(m); dm.text((820,238),"FEST",font=font(110),fill=255,anchor="mm"); dm.polygon([(120,232),(660,232),(652,246),(112,246)],fill=255); L.paste(grad(1100,300).convert('RGBA'),(0,0),m); L.save(U+'logo.png'); 
sp=Image.new('RGBA',(1100,300),(14,8,26,255)); sp.alpha_composite(L); sp.save(U+'splash.png')
# round soft smoke sprite, arrow, ring
s=128; y,x=np.mgrid[0:s,0:s]/(s-1)*2-1; r=np.hypot(x,y); rg=np.random.default_rng(1); n=np.asarray(Image.fromarray((rg.random((12,12))*255).astype('uint8')).resize((s,s),Image.BICUBIC))/255; a=np.clip(1-r,0,1)**1.3*(.45+.75*n); A=np.dstack([np.ones((s,s))*255]*3+[np.clip(a,0,1)*255]).astype('uint8'); Image.fromarray(A,'RGBA').save(U+'smoke.png')
im=Image.new('RGBA',(128,128),(0,0,0,0)); d=ImageDraw.Draw(im); d.polygon([(64,8),(120,84),(120,120),(64,66),(8,120),(8,84)],fill=(255,255,255,255)); im.save(U+'chev.png')
im=Image.new('RGBA',(96,96),(0,0,0,0)); d=ImageDraw.Draw(im); d.polygon([(48,6),(84,88),(48,70),(12,88)],fill=(255,255,255,255)); im.save(U+'arrow.png')
