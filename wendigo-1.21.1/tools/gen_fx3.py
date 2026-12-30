"""3.0 effects, synthesised: claws on wood, a limb through the air, a heavy fall, the howl. Mono ogg into sounds/fx."""
import numpy as np, subprocess, os, sys
from scipy.signal import butter, sosfilt, fftconvolve
SR=44100; OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../src/main/resources/assets/wendigo/sounds/fx')
rng=np.random.default_rng(7)
def bp(x,a,b,o=2): return sosfilt(butter(o,[a,min(b,SR/2-100)],'band',fs=SR,output='sos'),x)
def lp(x,a,o=2): return sosfilt(butter(o,a,'low',fs=SR,output='sos'),x)
def env(n,pts): t=np.linspace(0,1,n); return np.interp(t,[p[0] for p in pts],[p[1] for p in pts])
def room(x,s=.35,wet=.18,dark=2500):
    n=int(s*SR*2); ir=lp(rng.standard_normal(n),dark)*np.exp(-np.arange(n)/(s*SR/3)); ir/=np.sqrt((ir**2).sum()); y=fftconvolve(x,ir)
    d=np.zeros(len(y)); d[:len(x)]=x; return d+wet*y
def save(name,x,peak=.86):
    x=x-np.mean(x); x=np.tanh(1.3*x/np.max(np.abs(x))); x=x/np.max(np.abs(x))*peak; f=int(.012*SR); x[-f:]*=np.linspace(1,0,f); x[:60]*=np.linspace(0,1,60)
    subprocess.run(['ffmpeg','-y','-loglevel','error','-f','f32le','-ar',str(SR),'-ac','1','-i','-','-c:a','libvorbis','-q:a','4',f'{OUT}/{name}.ogg'],input=x.astype(np.float32).tobytes(),check=True); print(name,round(len(x)/SR,2))
for k in range(3):   # four claws, slightly apart, catching on the grain
    n=int((.62+.1*k)*SR); y=np.zeros(n)
    for c in range(4):
        d=int(c*.017*SR); m=n-d; v=env(m,[(0,0),(.08,1),(.7,.8),(1,0)]); rate=60+22*c+14*k; ph=np.cumsum(rate*(1-.35*np.linspace(0,1,m))*(1+.12*np.interp(np.arange(m),np.arange(0,m,900),rng.standard_normal(len(np.arange(0,m,900))))))/SR
        grain=np.maximum(0,1-((ph%1)*4)); ex=rng.standard_normal(m)*(.25+grain)
        for f,q,a in((410+40*c,60,1.),(1180+90*c,130,.8),(2700+210*c,420,.55),(5200,1500,.25)): y[d:]+=a*bp(ex,f-q,f+q)*v
    save(f'scrape{k}',room(y,.2,.12))
for k in range(3):   # a long arm: the pitch of the air rises and falls with its speed
    n=int(.42*SR); t=np.linspace(0,1,n); sp=np.exp(-((t-.45)/.17)**2); w=rng.standard_normal(n); y=np.zeros(n); B=512
    for i in range(0,n-B,B//2):
        f=180+900*sp[i]*(1+.1*k); y[i:i+B]+=bp(w[i:i+B],f*.6,f*1.8,1)*np.hanning(B)*sp[i]**1.3
    save(f'swing{k}',y+.3*lp(w,140)*sp,.7)
for k in range(3):   # weight on the ground
    n=int(.7*SR); t=np.arange(n)/SR; f=78-10*k; y=np.sin(2*np.pi*(f*t-22*t*t*(t<.5)))*np.exp(-t*11)+.5*lp(rng.standard_normal(n),420)*np.exp(-t*22)+.12*bp(rng.standard_normal(n),900,3200)*np.exp(-t*14)
    save(f'thud{k}',room(y,.16,.1,900),.9)
for k in range(2):   # the howl: a throat too long for the sound it makes
    L=4.6+.5*k; n=int(L*SR); t=np.linspace(0,1,n); y=np.zeros(n)
    for det,a in((1,1.),(1.012,.6),(.502,.45),(1.49,.18)):
        f0=env(n,[(0,150),(.12,235),(.3,395+25*k),(.52,410),(.72,330),(.88,215),(1,140)])*det*(1+.013*np.sin(2*np.pi*5.1*t*L)*env(n,[(0,0),(.35,1),(1,1.6)]))*(1+.006*np.interp(np.arange(n),np.arange(0,n,1200),rng.standard_normal(len(np.arange(0,n,1200)))))
        ph=np.cumsum(f0)/SR; y+=a*(2*(ph%1)-1)*(1-.55*(ph*0.5%1>.5)*env(n,[(0,1),(.2,0),(.7,0),(1,1)]))
    y=lp(y,3800); o=np.zeros(n)
    for f,q,a in((430,95,1.),(820,140,.8),(2300,300,.16),(3100,500,.07)): o+=a*bp(y,f-q,f+q)
    br=bp(rng.standard_normal(n),500,2600)*.10*env(n,[(0,1),(.15,.5),(.7,.5),(1,1.2)])
    e=env(n,[(0,0),(.07,.35),(.28,1),(.6,.95),(.85,.45),(1,0)]); save(f'howl{k}',room((o/np.max(np.abs(o))+br)*e,1.4,.5,1800))
