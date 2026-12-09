#!/bin/bash
# sheet.sh out yaw "anim:t anim:t ..."
D=/tmp/claude-0/s/545075250140/scratchpad/prev; out=$1; yaw=$2; shift 2
files=""
for at in $@; do a=${at%%:*}; t=${at##*:}; SIZE=360 BG=150,160,170 ./pv.sh s_$a$t $yaw 5 165 34 $a $t; files="$files $D/s_$a$t.png"; done
python3 - $D/$out.png $files <<'PY'
import sys
from PIL import Image, ImageDraw
ims=[Image.open(f) for f in sys.argv[2:]]; n=len(ims); cols=min(5,n); rows=(n+cols-1)//cols
w,h=ims[0].size; m=Image.new('RGB',(w*cols,h*rows))
for i,(im,f) in enumerate(zip(ims,sys.argv[2:])):
    m.paste(im,((i%cols)*w,(i//cols)*h)); ImageDraw.Draw(m).text(((i%cols)*w+6,(i//cols)*h+6),f.split('s_')[-1][:-4],fill=(255,255,0))
m.save(sys.argv[1])
PY
