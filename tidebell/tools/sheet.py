"""sheet.py out.jpg cols img... : contact sheet"""
import sys; from PIL import Image
n=int(sys.argv[2]); I=[Image.open(f).convert("RGB").resize((640,360)) for f in sys.argv[3:]]; W=Image.new("RGB",(640*n,360*((len(I)+n-1)//n)))
for i,m in enumerate(I): W.paste(m,(i%n*640,i//n*360))
W.save(sys.argv[1],quality=85)
