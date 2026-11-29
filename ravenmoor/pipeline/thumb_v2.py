from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageEnhance, ImageChops
import numpy as np, sys
SP="/tmp/claude-0/-home-user-Montella/4b505905-98cd-55a8-a3f5-38dcbc08f3d7/scratchpad"
W,H=1280,720
def radial(w,h,cx,cy,rx,ry,soft=0.35):
    y,x=np.mgrid[0:h,0:w]; d=np.sqrt(((x-cx)/rx)**2+((y-cy)/ry)**2)
    a=np.clip((1-d)/soft,0,1); return Image.fromarray((a*255).astype(np.uint8))
def tint(im,rgb,amt):
    return Image.blend(im,ImageChops.multiply(im,Image.new("RGB",im.size,rgb)),amt)
bg=Image.open(f"{SP}/th2/bg_1.png").convert("RGB").resize((W,int(W*576/1024)))
bg=bg.crop((0,0,W,H)) if bg.height>=H else bg.resize((W,H))
bg=ImageEnhance.Brightness(bg).enhance(0.8)
canvas=bg.copy()
# vampire left (mirror so he looks inward), red
v=Image.open(f"{SP}/th2/vamp_1.png").convert("RGB").resize((620,620))
v=tint(ImageEnhance.Contrast(v).enhance(1.2),(255,60,60),0.55)
canvas.paste(v,(-90,110),radial(620,620,310,310,300,320,0.6))
# wolf right, gold
w=Image.open(f"{SP}/th2/wolf_1.png").convert("RGB").resize((640,640))
w=tint(ImageEnhance.Contrast(w).enhance(1.15),(255,200,90),0.35)
canvas.paste(w,(W-560,90),radial(640,640,320,320,310,330,0.6))
# Mira centre
MS=600
m=Image.open(f"{SP}/th2/mira_1.png").convert("RGB").resize((MS,MS))
m=ImageEnhance.Contrast(m).enhance(1.1)
# silver tear: glowing streak under her left eye (image right side)
tear=Image.new("RGBA",m.size,(0,0,0,0)); td=ImageDraw.Draw(tear)
ex,ey=int(MS*0.775),int(MS*0.285)
pts=[(ex+int(4*np.sin(i/9)),ey+i) for i in range(0,int(MS*0.32),3)]
for wd,a in [(22,60),(12,140),(6,255)]:
    td.line(pts,fill=(225,235,255,a),width=wd)
td.ellipse((pts[-1][0]-9,pts[-1][1]-4,pts[-1][0]+9,pts[-1][1]+16),fill=(235,242,255,255))
tear=tear.filter(ImageFilter.GaussianBlur(2))
glow=tear.filter(ImageFilter.GaussianBlur(14))
m=m.convert("RGBA"); m.alpha_composite(glow); m.alpha_composite(tear); m=m.convert("RGB")
canvas.paste(m,((W-MS)//2,40),radial(MS,MS,MS/2,MS*0.45,MS*0.43,MS*0.52,0.5))
# vignette
vig=radial(W,H,W/2,H/2,W*0.75,H*0.85,0.7)
canvas=Image.composite(canvas,Image.new("RGB",(W,H),(0,0,0)),vig)
# bottom dark band for text
g=Image.new("L",(W,H)); gd=ImageDraw.Draw(g)
for y in range(H): gd.line([(0,y),(W,y)],fill=int(max(0,min(230,(y-430)*1.0))))
canvas=Image.composite(Image.new("RGB",(W,H),(3,4,8)),canvas,g)
F=f"{SP}/fonts/Cinzel.ttf"
def font(sz,wt=900):
    f=ImageFont.truetype(F,sz)
    try: f.set_variation_by_axes([wt])
    except Exception: pass
    return f
dr=ImageDraw.Draw(canvas)
# glowing SILVER
gl=Image.new("RGBA",(W,H),(0,0,0,0)); ImageDraw.Draw(gl).text((W/2,615),"SHE BLEEDS SILVER",font=font(108),fill=(170,205,255,255),anchor="mm")
gl=gl.filter(ImageFilter.GaussianBlur(14)); canvas=canvas.convert("RGBA"); canvas.alpha_composite(gl); canvas=canvas.convert("RGB")
dr=ImageDraw.Draw(canvas)
dr.text((W/2,615),"SHE BLEEDS SILVER",font=font(108),fill=(238,242,252),stroke_width=6,stroke_fill=(0,0,0),anchor="mm")
dr.text((W/2,52),"RAVENMOOR",font=font(58,700),fill=(220,45,50),stroke_width=4,stroke_fill=(0,0,0),anchor="mm")
dr.text((W/2,100),"EPISODE 1",font=font(28,700),fill=(210,210,220),stroke_width=3,stroke_fill=(0,0,0),anchor="mm")
canvas.save(sys.argv[1],quality=93)
