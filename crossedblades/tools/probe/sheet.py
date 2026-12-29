import sys,os,glob
from PIL import Image,ImageDraw
# sheet.py OUT COLS DIR tick...  (30 fps frames: tick*1.5)
out,cols,d=sys.argv[1],int(sys.argv[2]),sys.argv[3]; fps=float(sys.argv[4]); ts=[float(x) for x in sys.argv[5].split(',')]
have=sorted(int(os.path.basename(f)[:-4]) for f in glob.glob(d+'/*.png')); ims=[]
for t in ts:
    i=min(have,key=lambda h:abs(h-t*fps/20)); im=Image.open(f'{d}/{i:04d}.png').convert('RGB'); im.thumbnail((480,270)); ImageDraw.Draw(im).text((4,4),f'{t:g}',fill=(255,255,0)); ims.append(im)
w,h=ims[0].size; s=Image.new('RGB',(w*cols,h*((len(ims)+cols-1)//cols)))
for i,im in enumerate(ims): s.paste(im,(i%cols*w,i//cols*h))
s.save(out)
