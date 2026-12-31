"""Character models. Units: 1/16 block, y up, front is -z, +x is the character's right.
Each solid becomes 6 textured quads (4 texels per unit); solids may taper and tilt. Output: rigs/<name>.json + textures/rig/<name>.png"""
import json, os, zlib, math
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); RES = HERE + "/../src/main/resources/assets/tidebell"
Q = 4
BONES = ["root","torso","head","jaw","armR","foreR","armL","foreL","legR","shinR","legL","shinL","tail","sideR","sideL","hand","key","pend"]
PARENT = {"torso":"root","head":"torso","jaw":"head","armR":"torso","foreR":"armR","armL":"torso","foreL":"armL","legR":"root","shinR":"legR","legL":"root","shinL":"legL",
          "tail":"torso","sideR":"torso","sideL":"torso","hand":"foreR","key":"torso","pend":"torso"}
PIV = dict(root=(0,12,0),torso=(0,12,0),head=(0,24,0),jaw=(0,25.5,-2),armR=(5.2,22.4,0),foreR=(5.8,17.6,0),armL=(-5.2,22.4,0),foreL=(-5.8,17.6,0),
           legR=(2.1,12,0),shinR=(2.1,6.4,0),legL=(-2.1,12,0),shinL=(-2.1,6.4,0),tail=(0,12.5,2),sideR=(4,12.5,0),sideL=(-4,12.5,0),hand=(6,13,0),key=(0,19,3),pend=(0,21,-2))
def rgb(h): return np.array([int(h[i:i+2],16) for i in (0,2,4)],float)

class Rig:
    def __init__(s, name, scale=1., piv=None, size=512):
        s.name, s.scale, s.size = name, scale, size; s.piv = {**PIV, **(piv or {})}; s.quads=[]; s.faces=[]; s.rng=np.random.default_rng(zlib.crc32(name.encode()))
    def tex(s, w, h, mat, col, face):
        r=s.rng; c=rgb(col); img=np.ones((h,w,3))*c; y=np.linspace(0,1,h)[:,None,None]; x=np.linspace(0,1,w)[None,:,None]
        shade={"n":1.0,"s":.86,"e":.9,"w":.9,"u":1.1,"d":.66}[face]
        img*=shade*(1.07-.2*y)
        fine=r.normal(0,1,(h,w,1)); big=np.kron(r.normal(0,1,(h//4+1,w//4+1)),np.ones((4,4)))[:h,:w,None]
        if mat=="cloth":
            img*=1+.035*fine+.03*big
            if h>10:
                f=np.zeros((1,w,1))
                for _ in range(max(1,w//9)): f+= -np.exp(-((np.arange(w)[None,:,None]-r.uniform(0,w))/1.3)**2)
                img*=1+.16*f*(.3+.7*y)
        elif mat=="stripe": img=np.where((np.arange(h)[:,None,None]//5)%2==0, img, rgb("e9e2d0")*shade*(1.05-.2*y)); img*=1+.035*fine
        elif mat=="leather": img*=1+.05*fine+.07*big
        elif mat=="hair":
            img*=1+.2*np.repeat(r.normal(0,1,(1,w,1)),h,0)*.8+.05*fine
        elif mat=="metal":
            img*=1+.02*fine+.05*big; img+= 70*np.exp(-((x-.28)/.09)**2)*(face in "nsew"); pat=big>1.25; img=np.where(pat,img*.45+rgb("3f7a68")*.5,img)
            if w>7 and h>7:
                for yy in (1,h-3):
                    for xx in range(2,w-2,7): img[yy:yy+2,xx:xx+2]*=1.35; img[yy+1,xx+1]*=.55
        elif mat=="wood": img*=1+.12*np.repeat(r.normal(0,1,(1,w,1)),h,0)+.03*fine
        elif mat=="skin": img*=1+.014*fine+.02*big
        elif mat=="glow": d=((x-.5)**2+(y-.5)**2); img=np.ones((h,w,3))*c*(1.25-1.1*d)+90*np.exp(-d*22)
        else: img*=1+.02*fine
        if mat!="glow" and w>5 and h>5: img[0]*=1.12; img[-1]*=.72; img[:,0]*=.84; img[:,-1]*=.84
        return np.clip(img,0,255)
    def box(s, bone, x, y, z, w, h, d, mat, col, top=(1,1), rot=(0,0,0), paint=None, grow=0, group=""):
        """x is the centre, y the bottom, z the centre. top = how much the top end narrows."""
        W,H,D=w/2+grow,h/2+grow,d/2+grow; cy=y+h/2
        def P(sx,sy,sz):
            k=top if sy>0 else (1,1); v=np.array([sx*W*k[0],sy*H,sz*D*k[1]])
            a,b,c=[math.radians(q) for q in rot]
            v=np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]])@v
            v=np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]])@v
            v=np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]])@v
            return v+np.array([x,cy,z])
        # corners in order: top-left, bottom-left, bottom-right, top-right as seen from outside
        F={"n":[(1,1,-1),(1,-1,-1),(-1,-1,-1),(-1,1,-1)],"s":[(-1,1,1),(-1,-1,1),(1,-1,1),(1,1,1)],
           "e":[(1,1,1),(1,-1,1),(1,-1,-1),(1,1,-1)],"w":[(-1,1,-1),(-1,-1,-1),(-1,-1,1),(-1,1,1)],
           "u":[(1,1,1),(1,1,-1),(-1,1,-1),(-1,1,1)],"d":[(1,-1,-1),(1,-1,1),(-1,-1,1),(-1,-1,-1)]}
        dims={"n":(w,h),"s":(w,h),"e":(d,h),"w":(d,h),"u":(w,d),"d":(w,d)}
        for f,cs in F.items():
            tw,th=[max(2,int(round(q*Q))) for q in dims[f]]; img=s.tex(tw,th,mat,col,f)
            if paint and f in paint: paint[f](img)
            v=[P(*c) for c in cs]; nn=np.cross(v[1]-v[0],v[3]-v[0]); nn/=np.linalg.norm(nn)+1e-9
            s.faces.append((bone,v,nn,img,mat=="glow",group))
    def both(s, bone, x, *a, **k):
        for side,sg in (("R",1),("L",-1)):
            kk=dict(k); r=kk.get("rot",(0,0,0)); kk["rot"]=(r[0],r[1]*sg,r[2]*sg); s.box(bone+side, x*sg, *a, **kk)
    def save(s):
        N=s.size; at=np.zeros((N,N,4),np.uint8); cx=cy=row=0; out={}
        order=sorted(range(len(s.faces)),key=lambda i:-s.faces[i][3].shape[0]); uv={}
        for i in order:
            im=s.faces[i][3]; h,w=im.shape[:2]
            if cx+w+2>N: cx=0; cy+=row; row=0
            assert cy+h+2<=N, s.name+" atlas full"
            pad=np.pad(im,((1,1),(1,1),(0,0)),mode="edge"); at[cy:cy+h+2,cx:cx+w+2,:3]=pad; at[cy:cy+h+2,cx:cx+w+2,3]=255
            uv[i]=((cx+1)/N,(cy+1)/N,(cx+1+w)/N,(cy+1+h)/N); cx+=w+2; row=max(row,h+2)
        for i,(b,v,nn,im,g,grp) in enumerate(s.faces):
            u0,v0,u1,v1=uv[i]; p=s.piv[b]; o=[]
            for q,(a,c) in zip(v,[(u0,v0),(u0,v1),(u1,v1),(u1,v0)]): o+=[round(float(q[j]-p[j]),3) for j in range(3)]+[round(a,5),round(c,5)]
            out.setdefault(b+("|"+grp if grp else "")+("|glow" if g else ""),[]).append(o+[round(float(k),3) for k in nn])
        os.makedirs(RES+"/rigs",exist_ok=True); os.makedirs(RES+"/textures/rig",exist_ok=True)
        json.dump({"scale":s.scale,"bones":[{"name":b,"parent":PARENT.get(b),"pivot":s.piv[b]} for b in BONES],"mesh":out},open(f"{RES}/rigs/{s.name}.json","w"))
        Image.fromarray(at).save(f"{RES}/textures/rig/{s.name}.png",optimize=True); print(s.name,len(s.faces),"faces")

def R(img,x,y,w,h,c,a=1.): img[y:y+h,x:x+w]=img[y:y+h,x:x+w]*(1-a)+rgb(c)*a
def face(iris, brow, lip="8a4a3c", scar=False, old=False, young=False):
    def f(i):                                                  # 32 x 32 texels
        for sx in (6,20):
            R(i,sx-1,13,8,1,"5a3426",.55); R(i,sx,14,6,4,"efe6da"); R(i,sx+(2 if sx<16 else 1),14,3,4,iris); R(i,sx+(3 if sx<16 else 2),15,1,2,"0c0c10"); R(i,sx+(2 if sx<16 else 1),14,1,1,"ffffff")
            R(i,sx,18,6,1,"5a3426",.35); R(i,sx-1,10 if not young else 11,8,2,brow)
            if old: R(i,sx,20,6,1,"5a3426",.3); R(i,sx+1,21,5,1,"5a3426",.18)
        R(i,3,20,5,4,"c0604a",.14); R(i,24,20,5,4,"c0604a",.14); R(i,11,25,10,1,"3a1a16",.9); R(i,12,26,8,2,lip,.65)
        if old: R(i,7,5,18,1,"5a3426",.25); R(i,8,8,16,1,"5a3426",.2)
        if scar: R(i,23,7,1,9,"e8b9a2",.9); R(i,24,7,1,9,"7a4434",.5)
    return f
def trim(col, w=3, buttons=None):
    def f(i):
        h,W=i.shape[:2]; R(i,0,h-w,W,w,col,.9)
        if buttons:
            for y in range(4,h-6,8): R(i,W//2-6,y,2,2,buttons); R(i,W//2+4,y,2,2,buttons)
    return f

def limbs(r, leg, legc, boot, bootc, arm, armc, hand, aw=3.6, lw=4.0, cuff=None, bootcuff=None):
    r.both("leg",2.1,6.2,0,lw,6.2,lw+.2,leg,legc,top=(1.06,1.08)); r.both("shin",2.1,1.2,0,lw-.3,5.4,lw,boot,bootc,top=(1.05,1.05))
    r.both("shin",2.1,0,-.7,lw-.1,2.2,lw+1.9,boot,bootc,top=(.94,.8))
    if bootcuff: r.both("shin",2.1,5.2,0,lw+.5,1.6,lw+.7,boot,bootcuff,top=(1.08,1.08))
    r.both("arm",5.9,17.2,0,aw,6,aw+.2,arm,armc,top=(1.08,1.06)); r.both("fore",6,13.2,0,aw-.3,4.7,aw-.1,arm,armc,top=(1.08,1.06))
    r.both("fore",6,11.2,0,aw-.9,2.4,aw-.6,"skin" if hand!="8a6a35" else "metal",hand)
    if cuff: r.both("fore",6,13,0,aw+.5,1.9,aw+.7,arm,cuff,top=(.95,.95))

def hero():
    r=Rig("cakir",.97); S="c98f6b"; H="a4501f"; C="1f6e70"
    limbs(r,"cloth","4a4640","leather","3a2618","cloth",C,S,cuff="e3d3ac",bootcuff="6b4527")
    r.box("torso",0,17,0,8.6,7,4.9,"cloth",C,top=(1.06,1),paint={"n":lambda i:(R(i,12,0,11,28,"e6dcc3"),R(i,15,0,5,9,S),R(i,10,0,2,28,"d9b96a"),R(i,23,0,2,28,"d9b96a"))})
    r.box("torso",0,12,0,8.2,5.2,4.6,"cloth",C,paint={"n":lambda i:R(i,11,0,11,20,"e6dcc3")})
    r.box("torso",0,12.3,0,8.8,2.9,5.2,"cloth","e0a02c",top=(.97,.97))                                  # saffron sash
    r.box("sideL",-3.4,6.6,-2.2,1.7,6.4,.6,"cloth","e0a02c",top=(.8,1)); r.box("torso",0,12.9,-2.75,2.2,1.8,.5,"metal","c79a3e")
    r.box("tail",0,5.2,2.2,8.6,7.6,.8,"cloth",C,top=(.86,1),rot=(-7,0,0),paint={"s":lambda i:(trim("d9b96a")(i),R(i,16,0,2,30,"123f41")),"n":trim("d9b96a")})
    r.box("sideR",4.2,6,.6,.8,6.8,4,"cloth",C,top=(1,.92),rot=(0,0,7),paint={"e":trim("d9b96a"),"w":trim("d9b96a")}); r.box("sideL",-4.2,6,.6,.8,6.8,4,"cloth",C,top=(1,.92),rot=(0,0,-7),paint={"e":trim("d9b96a"),"w":trim("d9b96a")})
    r.box("torso",0,22.6,.9,7.4,2.6,4.6,"cloth","17585a",top=(.86,.9))                                   # raised collar
    r.box("torso",0,17.6,-2.7,1,8.6,.4,"leather","5b371f",rot=(0,0,42)); r.box("torso",0,17.6,2.7,1,8.6,.4,"leather","5b371f",rot=(0,0,-42))
    # the diver's shoulder plate and its lamp
    r.box("armL",-6,20.6,0,4.8,2.9,5.2,"metal","c08a36",top=(.72,.72)); r.box("armL",-6.1,23.2,0,2.6,.8,2.6,"metal","8a5f22"); r.box("armL",-6.1,23.8,0,1.9,1.6,1.9,"glow","6ff0d0",top=(.8,.8)); r.box("armL",-6.1,25.3,0,2.3,.5,2.3,"metal","c08a36")
    r.box("foreL",-6,11.1,0,3.1,2.8,3.4,"leather","5b371f")
    # head
    r.box("head",0,24,0,8,8,8,"skin",S,top=(.98,.98),paint={"n":face("2f8f86","7a3814",scar=True)}); r.box("head",0,27,-4.4,1.5,2.6,1.3,"skin","bf835f",top=(.6,.4));
    for sx in (1,-1): r.box("head",sx*4.15,27,.3,.7,2,1.4,"skin","b97c59")
    r.box("head",-4.4,26,.3,.3,1.1,.8,"metal","d9b04e")
    r.box("head",0,31,.3,8.3,1.9,8.2,"hair",H,top=(.82,.86)); r.box("head",0,29.8,3.6,8.2,2.4,1.6,"hair",H); r.box("head",-1.6,31.2,-3.6,5,1.7,1.6,"hair",H,rot=(0,0,14),top=(.8,.7)); r.box("head",2.6,31.3,-3.5,3,1.2,1.4,"hair","8d4218",rot=(0,0,-12))
    r.box("head",0,27.4,4.4,3.4,3.2,1.6,"hair",H,top=(1.1,1)); r.box("head",0,26.4,4.8,1.9,1.3,1.5,"cloth","e0a02c"); r.box("head",0,23.6,5.2,2.2,3,1.3,"hair","8d4218",rot=(-14,0,0),top=(.8,.9))
    r.box("jaw",0,23.4,-3.5,6.6,2.3,1.9,"hair",H,top=(1.12,1)); r.box("jaw",0,22.5,-3.9,3.4,1.4,1.4,"hair","8d4218",top=(1.3,1.1))
    r.box("head",0,26.2,-4.35,4.2,.8,.7,"hair",H,top=(.7,1))
    for sx in (1,-1): r.box("head",sx*3.9,24.4,-1.6,.7,3.2,2.6,"hair","8d4218",top=(1,.6))
    blade(r,"d5dde0","c79a3e"); r.save()
def blade(r, steel, guard, L=13, rot0=0):
    g="blade"; r.box("hand",6,11.4,0,.9,3.4,1.1,"leather","3a2618",group=g,rot=(90,0,0)); r.box("hand",6,12.4,-1.9,2.8,1.2,.7,"metal",guard,group=g); r.box("hand",6,12.3,2.1,1.2,1.4,1,"metal",guard,group=g)
    z=-2.2; y=13
    for i in range(4):                                         # a forward-curving blade in four pieces
        l=L/4; a=[2,8,1,-9][i]; r.box("hand",6,y-1+[0,-.25,-.55,-.45][i],z-l/2,.5,[1.6,1.8,2.0,1.4][i],l+.35,"metal",steel,rot=(a,0,0),group=g); z-=l
def nil():
    r=Rig("nil",.88); S="b57a55"; C="3d3f7d"
    limbs(r,"cloth","6d5a48","leather","5a3b26","cloth",C,S,aw=3.1,lw=3.6,cuff="c9b27c",bootcuff="7d5838")
    r.box("torso",0,16.8,0,7.4,7,4.3,"cloth",C,top=(1.05,1),paint={"n":lambda i:(R(i,13,0,4,28,"c9b27c"),)}); r.box("torso",0,12,0,7.2,5,4.2,"cloth",C)
    r.box("torso",0,12.4,0,7.8,1.7,4.8,"leather","5b371f"); r.box("tail",0,7.2,2,7.4,5.4,.7,"cloth",C,top=(.85,1),rot=(-6,0,0),paint={"s":trim("c9b27c"),"n":trim("c9b27c")})
    for sg,b in ((1,"sideR"),(-1,"sideL")): r.box(b,sg*3.7,7.4,-.2,.7,5.4,3.8,"cloth",C,rot=(0,0,8*sg),paint={"e":trim("c9b27c"),"w":trim("c9b27c")})
    for k in range(3): r.box("torso",.3*k,17.6+k*.2,-2.45-k*.05,1,8,.7,"wood","c7a56a",rot=(0,0,38+k*7)); r.box("torso",.3*k,17.6,2.4,1,8,.6,"wood","c7a56a",rot=(0,0,-38-k*7))   # bell rope
    r.box("sideR",3.4,9.4,-2.3,2,2.2,2,"metal","d0a040",top=(.55,.55)); r.box("sideR",3.4,8.9,-2.3,.7,.8,.7,"metal","5d4418")
    r.box("torso",0,22.7,0,6.6,2.2,4.8,"cloth","c8553d",top=(.9,.9))                                   # scarf
    r.box("head",0,24,0,8,8,8,"skin",S,paint={"n":face("5b3a1e","2a1a12",lip="a4594a",young=True)}); r.box("head",0,27.2,-4.3,1.2,1.8,.9,"skin","a96f4c",top=(.6,.5))
    r.box("head",0,30,.4,8.7,2.7,8.6,"cloth","c8553d",top=(.86,.86)); r.box("head",0,24.4,3.6,8.6,6,1.8,"hair","2a1a12",top=(1,1)); 
    for sx in (1,-1): r.box("head",sx*4.2,25.6,.6,.8,4.8,5.6,"hair","2a1a12"); r.box("head",sx*2,29.7,-4.5,2.9,2.3,1.1,"metal","9a7430"); r.box("head",sx*2,30.1,-5,2,1.5,.4,"glow","7fc8e8")
    r.box("head",2.6,20,4.4,1.9,5.6,1.7,"hair","2a1a12",top=(1.2,1.2)); r.box("head",2.6,19.2,4.4,1.5,1,1.4,"cloth","e0a02c")
    r.box("jaw",0,24.2,-4.05,2.4,.5,.2,"skin","8a4a3c"); r.save()
def lodos():
    r=Rig("lodos",.96,piv=dict(armR=(6.6,22,0),armL=(-6.6,22,0),foreR=(7.4,17.4,0),foreL=(-7.4,17.4,0),hand=(7.4,13,0))); S="d3a07c"
    r.both("leg",2.6,6.2,0,4.6,6,4.8,"cloth","4c5a66"); r.both("shin",2.6,1.4,0,4,5.2,4.2,"cloth","4c5a66"); r.both("shin",2.6,0,-.8,4.3,2.2,6.2,"wood","7a5230",top=(.92,.75))
    r.both("arm",7.4,17,0,4.4,6,4.6,"stripe","a83a32"); r.both("fore",7.4,13.2,0,3.4,4.6,3.6,"skin",S,top=(1.15,1.15)); r.both("fore",7.4,11.2,0,3.2,2.4,3.4,"skin","c79270"); r.both("fore",7.4,16.8,0,4.7,1.3,4.9,"stripe","a83a32")
    r.box("torso",0,17.4,0,11,6.4,6.6,"stripe","a83a32",top=(.92,.86)); r.box("torso",0,11.6,-.8,11.8,7,8.6,"stripe","a83a32",top=(.95,.86)); r.box("torso",0,11.6,-5.2,8.6,10.6,.5,"cloth","d8cdb2",top=(.72,1),rot=(-4,0,0),paint={"n":lambda i:(R(i,8,22,7,5,"8a5a34",.55),R(i,20,30,5,4,"8a5a34",.45),R(i,11,27,13,1,"9d9276"))})
    r.box("sideR",0,6.6,-4.6,8.8,5.6,.5,"cloth","d8cdb2",paint={"n":lambda i:R(i,22,6,6,6,"8a5a34",.5)}); r.box("torso",0,12,0,12,1.3,8.8,"leather","5b371f"); r.box("torso",0,12.6,4.4,3,2,1,"cloth","d8cdb2")
    r.box("head",0,24,0,8.4,8,8,"skin",S,paint={"n":face("4a6f8a","e8e4da",old=True)}); r.box("head",0,26.6,-4.7,2.2,2.4,1.8,"skin","cf7d62",top=(.6,.5))
    for sx in (1,-1): r.box("head",sx*2,25.2,-4.7,3.8,1.6,1.3,"hair","f0ece2",rot=(0,0,-16*sx),top=(.8,.8)); r.box("head",sx*4.3,26.8,.3,.8,2.3,1.6,"skin","c08a68"); r.box("head",sx*4.1,24.6,1.2,.7,5.4,4,"hair","e2ded2")
    r.box("jaw",0,22.6,-3.5,5.4,2,2,"hair","f0ece2",top=(1.2,1.1)); r.box("head",0,30.4,.2,8.9,2.4,8.7,"cloth","2f5d50",top=(.95,.95)); r.box("head",0,32.6,.6,7.6,2,7.4,"cloth","2f5d50",top=(.6,.6)); r.box("head",0,34.4,.6,2,1.6,2,"hair","f0ece2")
    g="blade"; r.box("hand",7.4,12.4,-4,.8,.8,11,"wood","8a5f35",group=g); r.box("hand",7.4,11.6,-10.6,2.8,2,2.8,"metal","9aa2a6",group=g,top=(1.2,1.2)); r.save()
def admiral():
    r=Rig("sarkac",1.14); W="d9dbe0"; N="28304a"; G="c9a24a"
    limbs(r,"cloth",N,"leather","15151b","cloth",W,"8a6a35",aw=3.7,lw=3.9,cuff=N,bootcuff="2a2a34")
    r.box("torso",0,16.6,0,8.8,7.4,5,"cloth",W,top=(1.12,1.02),paint={"n":lambda i:(R(i,8,3,20,24,"1b1410"),R(i,9,4,18,22,"3a2412"),trim(G,2)(i))}); r.box("torso",0,12,0,8,4.8,4.6,"cloth",W,paint={"n":trim(G,2,G)}); r.box("torso",0,12.4,0,8.6,1.7,5.2,"leather","15151b"); r.box("torso",0,12.4,-2.7,2.2,1.8,.5,"metal",G)
    for sx in (2.6,-2.6): r.box("torso",sx,16.8,-2.65,.7,6.8,.5,"metal",G)
    r.box("torso",0,23.2,-2.65,5.8,.7,.5,"metal",G); r.box("torso",0,16.6,-2.65,5.8,.6,.5,"metal",G)
    r.box("pend",0,17.8,-2.7,.4,3.6,.25,"metal","efd58c"); r.box("pend",0,16.9,-2.75,2,2,.35,"glow","ffb347")                      # the pendulum in the chest
    r.box("tail",0,2.6,2.4,9,10.2,.9,"cloth",W,top=(.84,1),rot=(-6,0,0),paint={"s":lambda i:(trim(G,3)(i),R(i,17,0,2,38,"8d9099")),"n":lambda i:R(i,0,0,99,99,N)})
    for sg,b in ((1,"sideR"),(-1,"sideL")): r.box(b,sg*4.3,3.4,.6,.9,9.6,4.6,"cloth",W,top=(1,.9),rot=(0,0,6*sg),paint={"e":trim(G),"w":trim(G)})
    for a in "RL":
        sg=1 if a=="R" else -1; r.box("arm"+a,sg*6.1,22.1,0,5,1.3,5.2,"metal",G,top=(.8,.8))
        for k in range(5): r.box("arm"+a,sg*8.3,20.7,-2+k,.5,1.6,.6,"metal","e3c878")
    r.box("torso",0,22.8,.8,7.2,3,4.8,"cloth",N,top=(.92,.9)); r.box("torso",0,22.6,-2.4,3,2,1,"cloth","f4f1e8",top=(1.1,1))
    def f(i):
        face("9fb4c4","c9c9cc",lip="7d5a55",old=True)(i); R(i,0,0,16,99,"efe9da"); yy,xx=np.mgrid[0:i.shape[0],0:i.shape[1]]; d=np.hypot(xx-8.5,yy-15.5); i[(d<7.6)&(xx<16)]=rgb(G); i[(d<6.4)&(xx<16)]=rgb("fbf6e6")
        for k in range(12): a=k*math.pi/6; R(i,int(round(8.5+5.2*math.sin(a))),int(round(15.5-5.2*math.cos(a))),1,1,"2a2320")
        R(i,8,11,1,5,"1b1410"); R(i,9,15,4,1,"a8322a"); R(i,15,0,1,99,"7d6330"); R(i,2,25,10,1,"8d8672")
    r.box("head",0,24,0,7.8,8.4,7.8,"skin","c9aa98",top=(1,1),paint={"n":f,"e":lambda i:R(i,0,0,99,99,"e2dccb",.9)}); r.box("head",-.6,27,-4.3,1.2,3,1.1,"skin","bd9c89",top=(.6,.4))
    r.box("head",0,31.6,.3,8.2,1.4,8.2,"hair","d8d8da",top=(.9,.9)); r.box("head",-3.9,25.4,1,.8,6.6,6,"hair","d8d8da"); r.box("head",0,25,3.9,7.8,7,1.2,"hair","d8d8da"); r.box("head",0,20.6,4.6,1.7,5,1.3,"hair","c4c4c8"); r.box("head",0,24.6,4.7,2.6,1.2,1.7,"cloth",N)
    r.box("head",0,32.4,0,12.6,1,8.6,"cloth",N,rot=(0,0,0),top=(.96,.9)); r.box("head",0,33.1,-1.5,11.4,4,1.2,"cloth",N,top=(.55,1),paint={"n":trim(G,2)}); r.box("head",0,33.1,1.8,11.4,4.4,1.2,"cloth",N,top=(.5,1),paint={"s":trim(G,2)}); r.box("head",2.4,33.6,-2.3,2,2.2,.5,"metal",G)
    r.box("jaw",0,23.7,-3.6,4,1.4,1.2,"hair","d8d8da",top=(1.2,1.1)); key(r,G,3.2); blade(r,"e8eef2",G,17); r.save()
def key(r,c,z,y=19): r.box("key",0,y-.5,z+1.2,.9,.9,2.6,"metal",c); r.box("key",1.7,y-1.3,z+2.6,2.4,2.6,.6,"metal",c); r.box("key",-1.7,y-1.3,z+2.6,2.4,2.6,.6,"metal",c)
def robot(name, kind):
    B="b0803a"; D="6d4a1e"; brute=kind=="brute"
    r=Rig(name,{"deck":.95,"gun":.97,"brute":1.42}[kind],piv=dict(key=(0,19,3.4)))
    r.both("leg",2.2,6.4,0,2.2,5.6,2.4,"metal",D); r.both("leg",2.2,10.4,0,3.6,1.9,3.8,"metal",B); r.both("shin",2.2,5.4,0,3,1.9,3.2,"metal",B); r.both("shin",2.2,1,0,2.4,4.8,2.6,"metal",B if brute else D,top=(1.2,1.2)); r.both("shin",2.2,0,-.7,3.6,1.5,5.6,"metal",B,top=(.85,.7))
    aw=1.5 if brute else 1
    r.both("arm",5.9,21,0,4*aw,2.8,4*aw,"metal",B,top=(.75,.75)); r.both("arm",5.9,17.6,0,2*aw,3.8,2.1*aw,"metal",D); r.both("fore",5.9,16.6,0,2.8*aw,1.7,2.8*aw,"metal",B); r.both("fore",6,13,0,2.5*aw,4,2.6*aw,"metal",B if brute else D,top=(1.1,1.1)); r.both("fore",6,11.2,0,2.9*aw,2,2.6*aw,"metal",B)
    if brute:
        r.box("torso",0,12,0,12,11.4,10,"metal","5d6f66",top=(.8,.78)); r.box("torso",0,16.6,-5,5.6,5.6,1.4,"metal",B); r.box("torso",0,17.4,-5.6,4,4,.6,"glow","ff8a3c"); r.box("torso",0,12,0,12.6,1.5,10.6,"metal",B); r.box("torso",0,22.8,0,9.8,1.5,8.2,"metal",B); r.piv["key"]=(0,19,5.4)
        r.box("head",0,24,0,7.6,6.2,7.4,"metal",B,top=(.72,.72)); r.box("head",0,25,-3.6,4,3.4,1.2,"metal",D); r.box("head",0,25.7,-4.1,2.6,2,.5,"glow","ffb347"); key(r,"d9b04e",5)
        g="blade"; r.box("hand",6,11.6,-6,1.2,1.2,18,"metal","4a4f55",group=g); r.box("hand",6,8.4,-14.8,1.6,7.6,1.6,"metal","4a4f55",group=g)     # an anchor for a hammer
        for sg in (1,-1): r.box("hand",6,12.2+sg*4.4-1,-13.4,1.8,2.2,4.2,"metal","5b6168",group=g,rot=(sg*26,0,0))
        r.box("hand",6,11,-14.9,6,2.6,2.6,"metal","5b6168",group=g)
    else:
        r.box("torso",0,16.6,0,8,6.8,5.4,"metal",B,top=(1.05,.95)); r.box("torso",0,12,0,5.2,5,3.6,"metal",D,top=(1.2,1.1)); r.box("torso",0,11.6,0,6.4,1.6,4.6,"metal",B)
        r.box("torso",0,17.8,-2.8,3.6,3.6,.8,"metal",D); r.box("torso",0,18.4,-3.1,2.4,2.4,.4,"glow","ffa23c")
        r.box("head",0,24.6,0,6.6,6.6,6.6,"metal",B,top=(.82,.82)); r.box("torso",0,23,0,3,2,3,"metal",D); r.box("head",0,26.2,-3.2,4.4,3.6,1,"metal",D); r.box("head",0,27,-3.6,2.8,2,.5,"glow","ffd27a"); r.box("jaw",0,24.4,-3,3.8,1.3,1,"metal",D); key(r,"d9b04e",3)
        if kind=="deck":
            r.box("torso",0,21.4,0,8.8,2,6,"stripe","2b4a7a",top=(.8,.85)); r.box("head",0,30.4,0,6.2,1.6,6.2,"cloth","a83a32",top=(.9,.9)); r.box("head",2.2,29.6,3.4,2.4,2,1.2,"cloth","a83a32"); r.box("tail",0,7.4,1.9,6,4.8,.5,"stripe","2b4a7a",rot=(-6,0,0)); blade(r,"9fa8ab","6d4a1e",11)
        else:
            r.box("torso",0,16.4,0,8.3,2,5.8,"leather","3a2618"); r.box("torso",0,20.2,0,8.6,3,5.9,"cloth","5a2f4a",top=(.95,.95)); r.box("tail",0,5.4,2,7,6.8,.6,"cloth","5a2f4a",rot=(-7,0,0),top=(.85,1)); r.box("head",0,30.6,0,10.4,.8,7,"cloth","2a1c2c"); r.box("head",0,31.2,-1.2,9.6,3,1,"cloth","2a1c2c",top=(.55,1)); r.box("head",0,31.2,1.4,9.6,3.2,1,"cloth","2a1c2c",top=(.55,1))
            g="blade"; r.box("hand",6,11.7,-1,1.6,1.8,7,"wood","6b4527",group=g); r.box("hand",6,12.2,-8.5,1.3,1.3,9,"metal","70777c",group=g); r.box("hand",6,11.9,-13.4,2.2,2,1.6,"metal",B,group=g,rot=(-90,0,0),top=(.6,.6))
    r.save()
def child():
    r=Rig("inci",.66); S="e0b496"; C="f0ead8"
    limbs(r,"cloth","f0ead8","leather","6b4527","cloth",C,S,aw=3,lw=3.2)
    r.box("torso",0,12,0,6.6,12,4,"cloth",C,paint={"n":lambda i:R(i,0,20,40,3,"5c8fb0")}); r.box("root",0,6.6,0,9.6,6.4,7.4,"cloth",C,top=(.7,.58),paint={k:trim("5c8fb0") for k in "nsew"})
    r.box("head",0,24,0,8.6,8.6,8.4,"skin",S,paint={"n":face("5a7d4a","8a5a2c",young=True)}); r.box("head",0,30.8,.4,9.2,2.4,9,"hair","8a5a2c",top=(.84,.84)); r.box("head",0,22.6,4,9,9,1.4,"hair","8a5a2c")
    for sx in (1,-1): r.box("head",sx*4.5,24,1,.8,7.6,6,"hair","8a5a2c")
    r.box("head",-1.4,30.2,-4.2,6.4,2.2,1.1,"hair","8a5a2c",rot=(0,0,6)); r.box("head",3,30.2,-4.1,3,2,1.1,"hair","7a4d24",rot=(0,0,-12)); r.box("head",3,31.6,-2.6,2.6,1.6,1.2,"cloth","5c8fb0"); r.box("jaw",0,24.6,-4.2,2.6,.5,.2,"skin","b0604a"); r.save()
hero(); nil(); lodos(); admiral(); robot("deckhand","deck"); robot("gunner","gun"); robot("brute","brute"); child()
