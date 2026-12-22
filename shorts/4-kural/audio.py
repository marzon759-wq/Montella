"""Tum ses efektleri ve muzik sifirdan sentezlenir; anlatici vo/ klasorunden gelir. Cikti: argv[1]"""
import os,sys,re,numpy as np,soundfile as sf
from scipy.signal import butter,sosfilt,fftconvolve
H=os.path.dirname(os.path.abspath(__file__)); SR=44100
js=open(H+"/timeline.js").read(); DUR=float(re.search(r"DUR=([\d.]+)",js)[1])
C={k:float(v) for k,v in re.findall(r"(\w+):([\d.]+)",re.search(r"CUT=\{(.*?)\}",js)[1])}
VT=[float(x) for x in re.findall(r"\{t:([\d.]+),w:",js)]
N=int(DUR*SR); R=np.random.default_rng(4); t_=lambda d:np.arange(int(d*SR))/SR
def f(x,lo=None,hi=None,o=2):
    if lo: x=sosfilt(butter(o,lo,'hp',fs=SR,output='sos'),x)
    if hi: x=sosfilt(butter(o,hi,'lp',fs=SR,output='sos'),x)
    return x
nz=lambda d:R.standard_normal(int(d*SR)); norm=lambda x:x/(abs(x).max()+1e-9)
bus={k:np.zeros((N,2)) for k in("dry","rev","mus","vo")}
def put(b,x,t,g=1,pan=0):
    i=int(t*SR)
    if i<0: x=x[-i:]; i=0
    x=x[:max(0,N-i)]; bus[b][i:i+len(x),0]+=x*g*np.cos((pan+1)*np.pi/4)*1.414; bus[b][i:i+len(x),1]+=x*g*np.sin((pan+1)*np.pi/4)*1.414
def ir(d,hi,seed):
    r=np.random.default_rng(seed); t=t_(d); return np.stack([f(r.standard_normal(len(t))*np.exp(-t*6.5/d),120,hi) for _ in(0,1)],1)
# --- efektler
def thunder(d=5):
    t=t_(d); x=f(nz(d),25,160)*np.exp(-t*.9)*(1+.8*np.sin(t*7+3*np.sin(t*2.3)))*3
    return norm(x+f(nz(d),200,3500)*np.exp(-t*13)*1.2)*np.minimum(1,t/.004)
def whoosh(d=.55):
    t=t_(d); e=np.sin(np.pi*np.clip(t/d,0,1)**1.4)**2; a,b=f(nz(d),200,900),f(nz(d),900,6000); return norm((a+b*e*.8)*e)
def boom(d=2.2,f0=95,f1=32):
    t=t_(d); p=2*np.pi*np.cumsum(f1+(f0-f1)*np.exp(-t*9))/SR; return norm(np.tanh(np.sin(p)*2)*np.exp(-t*2.3)+f(nz(d),60,1500)*np.exp(-t*28)*.5)
def stamp():
    t=t_(.4); return norm(np.sin(2*np.pi*(70+90*np.exp(-t*40))*t)*np.exp(-t*16)+f(nz(.4),300,4000)*np.exp(-t*50)*.5)
def ring(d=1.2):
    t=t_(d+1.6); trem=np.zeros(len(t)); per=int(SR/21)
    for k,i in enumerate(range(0,int(d*SR),per//2)):
        n=min(len(t)-i,int(.9*SR)); q=t[:n]; b=1180 if k%2 else 1420
        trem[i:i+n]+=sum(a*np.sin(2*np.pi*b*m*q+k)*np.exp(-q*dd) for m,a,dd in((1,1,5),(2.01,.55,8),(2.76,.5,10),(4.1,.28,16),(5.4,.2,22)))+R.standard_normal(n)*np.exp(-q*500)*.6
    return norm(np.tanh(trem*.25))
def ding():
    t=t_(2.8); return norm(sum(a*np.sin(2*np.pi*x*t)*np.exp(-t*d) for x,a,d in((932,1,1.8),(1866,.4,2.8),(2570,.3,4),(4010,.14,7))))
def click(fr=1800): t=t_(.08); return norm(f(nz(.08),fr*.6,fr*2)*np.exp(-t*90))
def heart():
    t=t_(.6); b=lambda s,g:g*np.where(t>s,np.sin(2*np.pi*(46+30*np.exp(-np.clip(t-s,0,9)*30))*(t-s))*np.exp(-np.clip(t-s,0,9)*15),0); return norm(b(0,1)+b(.19,.7))
def riser(d):
    t=t_(d); k=t/d; p=2*np.pi*np.cumsum(180*2**(k*2.2))/SR; return norm((np.sin(p)+np.sin(p*1.06)+.6*np.sin(p*1.5)+f(nz(d),1200,8000)*.5)*k**2.6)
def creak(d=1.3):
    t=t_(d); fr=260+90*np.sin(t*5)+40*np.sin(t*13); p=np.cumsum(fr)/SR; return norm(f((p%1-.5)*(R.random(len(t))*.4+.6),400,3200)*np.abs(np.sin(np.pi*t/d))**.7)
def scream(d=.55):
    t=t_(d); s=sum(np.sin(2*np.pi*x*t+4*np.sin(2*np.pi*37*t+i)) for i,x in enumerate((622,659,933,988,1397,1480,2217)))
    return norm(np.tanh(s*.9+f(nz(d),700,7000)*1.6))*np.minimum(1,t/.004)
def zap(d=.35): t=t_(d); return norm(f(np.sign(np.sin(2*np.pi*100*t))*R.random(len(t)),500,7000)*(R.random(len(t)//400+1).repeat(400)[:len(t)]>.45))
# --- ortam
T=np.arange(N)/SR; gate=lambda a,b,k=.06:np.clip((T-a)/k,0,1)*np.clip((b-T)/k,0,1)
out=gate(-1,C["lobby"])+gate(C["ext2"],C["ring"]); ins=1-np.clip(out,0,1); alive=gate(-1,C["black"],.02)
for ch,s in((0,11),(1,12)):
    r=np.random.default_rng(s); x=r.standard_normal(N); drops=np.zeros(N); idx=r.integers(0,N,int(DUR*260)); drops[idx]=r.random(len(idx))**3*22; drops=f(drops,1500,7500)
    bus["dry"][:,ch]+=(norm(f(x,500,8500,1))*.22*out+drops*.05*out+f(x,60,420)*.16*ins)*alive
hum=sum(a*np.sin(2*np.pi*50*k*T) for k,a in((1,1),(2,.7),(3,.35),(5,.2)))*.012*ins*alive; bus["dry"]+=hum[:,None]
# --- muzik: gergin pad ve alt bas
lfo=lambda s,p:.5+.5*np.sin(2*np.pi*s*T+p); mus=np.zeros((N,2))
for i,(h,g) in enumerate(((36.7,.9),(55,.5),(73.4,.5),(110,.24),(116.5,.2),(174.6,.10),(220,.07),(233,.08))):
    for ch in(0,1):
        ph=2*np.pi*h*(1+(ch-.5)*.004)*T+i; mus[:,ch]+=g*(np.sin(ph)+.35*np.sin(2*ph)+.15*np.sin(3*ph))*(.45+.55*lfo(.05+.023*i,i*1.7+ch))
mus*=(np.interp(T,[0,1,15,19,21.6,21.65,23,28,28.5,36.5,36.55],[0,.5,.65,.8,.55,1,.7,.6,.8,1.35,0]))[:,None]; bus["mus"]+=mus*.085
notes=[293.7,349.2,440,415.3]   # muzik kutusu, hafif akortsuz
for k in range(20):
    q=t_(2.2); n=notes[k%4]*2*(1+.004*np.sin(k*2.1)); s=(np.sin(2*np.pi*n*q)+.4*np.sin(2*np.pi*n*3.01*q)*np.exp(-q*6))*np.exp(-q*3.2)
    tt=1.0+k*.9
    if tt<19: put("rev",s,tt,.045,.4*np.sin(k))
# --- olaylar
put("rev",thunder(),.05,.75); put("rev",thunder(),2.02,.6,-.3); put("dry",boom(),.05,.55)
for c in("lobby","mirror","lift","phone"): put("rev",whoosh(),C[c]-.3,.5)
for a in(4.4,8.0,11.4,15.0): put("rev",stamp(),a+.12,.75 if a<15 else 1.0)
put("rev",zap(.12),C["lobby"]+2.5,.3); put("rev",click(600),C["lobby"]+2.62,.8); put("rev",boom(1.6,70,30),C["lobby"]+2.63,.7); put("rev",zap(.15),C["lobby"]+3.1,.3)
put("rev",zap(.2),C["mirror"]+1.95,.3); put("rev",riser(.9),C["mirror"]+1.15,.16); put("rev",boom(1.8,120,38),C["mirror"]+2.05,.7); put("rev",zap(.25),C["mirror"]+2.68,.4)
put("rev",ding(),C["lift"]+.12,.3); d=t_(1.5); door=norm(f(nz(1.5),90,700)*np.abs(np.sin(np.pi*d/1.5))**.6); put("rev",door,C["lift"]+.32,.38); put("rev",creak(),C["lift"]+.4,.07); put("rev",click(500),C["lift"]+1.75,.4)
put("dry",zap(1.6),C["lift"]+1.8,.03)
for i in range(5): put("rev",stamp(),C["ext2"]+.5+i*.28,.5); put("rev",ding()[:SR],C["ext2"]+.5+i*.28,.09)
six=C["ext2"]+2.35; put("rev",thunder(),six,1.0); put("dry",boom(2.6,120,28),six,.95); put("rev",riser(1.0),six-1.0,.14); put("rev",zap(.4),six,.3)
for a in(.3,2.1): put("rev",ring(),C["ring"]+a,.42,.1)
put("dry",click(900),C["ring"]+3.9,.4)
for k in range(5): put("dry",heart(),C["ring"]+.6+k*.98,.5)
m=t_(6.1); mot=norm(f(sum(np.sin(2*np.pi*x*m+np.sin(m*9)*.3) for x in(48,96,97.5,145))+nz(6.1)*.5,40,500))*np.minimum(1,np.minimum(m/.6,(6.1-m)/.5)); put("rev",mot,C["down"],.24)
for k in range(5): put("rev",click(700),C["down"]+.25+(k+1)*1.07-.03,.55)
put("rev",ding(),C["down"]+5.72,.5); put("rev",door,C["down"]+5.95,.5); put("rev",creak(),C["down"]+6.05,.12); put("rev",click(500),C["down"]+7.3,.5)
for k in range(9): put("dry",heart(),C["down"]+2.6+sum(.86-.05*j for j in range(k)),.42+k*.05)
put("dry",zap(.5),C["down"]+7.55,.35); put("rev",riser(1.7),C["black"]-1.7,.3); put("rev",click(400),C["black"],1.0)
bus["mus"][int((C["black"]+.03)*SR):int(C["flash"]*SR)]=0
put("dry",scream(),C["flash"],.75); put("dry",boom(2.4,140,30),C["flash"],1.0); put("rev",scream(.3),C["flash"],.25)
put("dry",boom(2,80,28),C["title"],.6); put("rev",ring(.9),C["title"]+.95,.10)
# --- anlatici: yakin mikrofon hissi
vo=np.zeros(N)
for i,a in enumerate(VT):
    x,sr=sf.read(f"{H}/vo/l{i}.wav"); assert sr==SR
    x=f(x,75); x=x+.35*f(x,None,210)+.25*f(x,3500); x=np.tanh(x*1.5)/1.3; x=norm(x)*.8; j=int(a*SR); x=x[:N-j]; vo[j:j+len(x)]+=x
rv=fftconvolve(vo,ir(1.1,3800,7)[:,0])[:N]; bus["vo"]+=vo[:,None]*.95+(rv/abs(rv).max()*.11)[:,None]
I=ir(2.4,5200,3); wet=np.stack([fftconvolve(bus["rev"][:,c],I[:,c])[:N] for c in(0,1)],1); wet*=np.abs(bus["rev"]).max()/np.abs(wet).max()*.45
cut=np.ones(N); i0,i1=int((C["black"]+.12)*SR),int(C["flash"]*SR); cut[i0:i1]=.12
k=int(.12*SR); env=np.convolve(np.abs(vo),np.ones(k)/k,'same'); duck=1-.58*np.clip(env/.10,0,1)
bed=((bus["dry"]+bus["rev"]*.8+wet)*cut[:,None]+bus["mus"])*duck[:,None]
mix=np.tanh((bed+bus["vo"])*1.05); mix*=np.clip((DUR-T)/.25,0,1)[:,None]; mix*=.93/abs(mix).max(); sf.write(sys.argv[1],mix,SR)
seg=lambda x,a,b:20*np.log10(np.sqrt((x[int(a*SR):int(b*SR)]**2).mean())+1e-9)
for i,a in enumerate(VT):
    L=sf.info(f"{H}/vo/l{i}.wav").duration; print("ses",i,"%.1f dB, arka plan %.1f dB"%(seg(bus["vo"],a,a+L),seg(bed,a,a+L)))
