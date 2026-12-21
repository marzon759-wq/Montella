"""All sound is synthesised here (numpy): engine loops per cylinder layout and rpm band, tyres, ambience, UI, three music tracks."""
import numpy as np, os, subprocess, sys
from scipy.signal import butter, sosfilt, sosfiltfilt, fftconvolve
from concurrent.futures import ProcessPoolExecutor
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../game/assets/audio/'); SR=32000
def filt(x,lo=None,hi=None,o=2):
    if lo and hi: s=butter(o,[lo,hi],'band',fs=SR,output='sos')
    elif lo: s=butter(o,lo,'high',fs=SR,output='sos')
    else: s=butter(o,hi,'low',fs=SR,output='sos')
    return sosfilt(s,x,axis=0)
def loopfilt(x,lo=None,hi=None,o=2): n=len(x); return filt(np.concatenate([x,x,x]),lo,hi,o)[n:2*n]
def wav(name,x,sr=SR,q=4,peak=.89):
    x=np.asarray(x,float); x=x/(np.abs(x).max()+1e-9)*peak; ch=1 if x.ndim==1 else x.shape[1]
    subprocess.run(['ffmpeg','-v','error','-y','-f','s16le','-ar',str(sr),'-ac',str(ch),'-i','-','-c:a','libvorbis','-q:a',str(q),OUT+name+'.ogg'],input=(x*32767).astype('<i2').tobytes(),check=True)
def wavfile(name,x,peak=.89):       # sample-exact loops stay WAV
    from scipy.io import wavfile as w; x=x/(np.abs(x).max()+1e-9)*peak; w.write(OUT+name+'.wav',SR,(x*32767).astype('<i2'))
# ------------------------------------------------------------------ engines
FIRE={'i4':[0,180,360,540],'i6':[0,120,240,360,480,600],'v8':[0,90,180,270,360,450,540,630],'v12':list(range(0,720,60))}
AMP={'i4':[1,.86,.95,.9],'i6':[1,.93,.97,.9,.96,.92],'v8':[1,.62,.95,.80,.66,1,.72,.88],'v12':[1,.95,.98,.94,.97,.96]*2}
BODY={'i4':((190,1.),(420,.9),(1150,.5)),'i6':((160,1.),(520,.8),(1700,.55)),'v8':((95,1.3),(230,1.),(640,.45)),'v12':((210,.8),(760,.9),(2300,.7))}
def engine(kind,rpm):
    rng=np.random.default_rng(int(rpm)); cyc=120./rpm; n_c=max(8,int(round(1.6/cyc))); n=int(round(n_c*cyc*SR)); T=n/SR; t=np.arange(n)/SR; x=np.zeros(n); per=n/n_c
    for c in range(n_c):
        for a,g in zip(FIRE[kind],AMP[kind]):
            p=(c+a/720.)*per; k=g*(1+rng.normal(0,.05)); L=int(min(.030,cyc*.34)*SR); i=np.arange(L); e=np.exp(-i/(L*.17))*np.sin(np.pi*np.minimum(i/(L*.06),.5)); pulse=e*(1-1.35*i/L+.0)*k+rng.normal(size=L)*e*.13*k
            np.add.at(x,(int(p)+i)%n,pulse)
    y=x*.35
    for f,g in BODY[kind]:
        w=2**.35; y+=g*loopfilt(x,f/w,min(f*w,SR*.45),1)
    f0=rpm/60*len(FIRE[kind])/2; ph=2*np.pi*np.round(f0*T)/T*t
    y+=.10*np.std(y)*np.sin(ph*.5)+.05*np.std(y)*sum(np.sin(ph*k+k)/k for k in (1,2,3,4)); 
    intake=loopfilt(rng.normal(size=n),300,2600,1)*(.6+.4*np.sin(ph)); y=y/np.std(y)+.10*intake/np.std(intake)
    if kind in('i4',): wh=2*np.pi*np.round((2600+rpm*.55)*T)/T*t; y+=.025*np.sin(wh)*(rpm/7000)     # turbo whistle
    y=np.tanh(y*.75); return loopfilt(y,35,None) if False else y-y.mean()
def loopnoise(sec,seed): n=int(sec*SR); return np.random.default_rng(seed).normal(size=n),np.arange(n)/SR
def job_eng(a): k,i,r=a; wavfile(f'eng_{k}_{i}',engine(k,r)); return k
def job_sfx(_):
    x,t=loopnoise(2.,1); T=2.; w=1+.35*np.sin(2*np.pi*4.5*t)*np.sin(2*np.pi*2*t+1); y=loopfilt(x,700,1500,2)*w; tone=sum(np.sin(2*np.pi*np.round(f*T)/T*t+3*np.sin(2*np.pi*np.round(q*T)/T*t))*g for f,g,q in ((910,.6,7),(1130,.4,5),(1420,.25,9))); wavfile('skid',y/np.std(y)+tone*.9)
    x,t=loopnoise(2.,2); cr=(np.random.default_rng(9).random(len(t))>.9965)*np.random.default_rng(8).normal(size=len(t))*14; g=loopfilt(x,180,1400,1)*.8+loopfilt(cr,500,4000,1)*1.6; wavfile('gravel',np.tanh(g/(g.std()*3.0)))
    x,t=loopnoise(3.,3); wavfile('wind',loopfilt(x,140,900,1)*(1+.3*np.sin(2*np.pi*t/3*2)))
    x,t=loopnoise(3.,4); wavfile('road',loopfilt(x,45,260,1))
    x,t=loopnoise(4.,5); wavfile('rain',loopfilt(x,900,9000,1)+.4*loopfilt((np.random.default_rng(3).random(len(t))>.998)*8.,1500,8000,1))
    x,t=loopnoise(8.,6); wavfile('sea',loopfilt(x,120,2600,1)*(.25+.75*np.clip(np.sin(2*np.pi*t/8*2),0,1)**2)+loopfilt(x,60,300,1)*.35)
    x,t=loopnoise(6.,7); vo=np.zeros_like(x); r=np.random.default_rng(4)
    for f in r.uniform(260,900,46): f=np.round(f*6)/6; vo+=np.sin(2*np.pi*f*t+4*np.sin(2*np.pi*np.round(r.uniform(3,7)*6)/6*t+r.uniform(0,6)))*r.uniform(.3,1)*(1+np.sin(2*np.pi*np.round(r.uniform(.2,1)*6)/6*t+r.uniform(0,6)))
    wavfile('crowd',loopfilt(x,500,3200,1)*1.4+vo/np.std(vo)*.35)
    def env(n,a,d): i=np.arange(n)/SR; return np.minimum(i/a,1)*np.exp(-i/d)
    n=int(.9*SR); r=np.random.default_rng(1); b=r.normal(size=n)
    for k in range(3): q=np.random.default_rng(20+k); b=q.normal(size=n); y=filt(b,60,420)*env(n,.001,.10)*5+filt(b,900,5200)*env(n,.001,.05)*2.2+sum(np.sin(2*np.pi*f*np.arange(n)/SR)*env(n,.001,.16)*.35 for f in q.uniform(300,2400,7)); wav(f'crash{k}',y)
    n=int(.55*SR); b=np.random.default_rng(5).normal(size=n); wav('smash',filt(b,400,6000)*env(n,.001,.07)*2+sum(np.roll(filt(np.random.default_rng(k).normal(size=n),900,3800)*env(n,.001,.025),int(k*.045*SR)) for k in range(1,6)))
    def bell(f,d,n): i=np.arange(n)/SR; return (np.sin(2*np.pi*f*i+1.6*np.exp(-i*9)*np.sin(2*np.pi*f*2.01*i))+.4*np.sin(2*np.pi*f*2*i)*np.exp(-i*6))*np.exp(-i/d)*np.minimum(i/.003,1)
    def seq(notes,L,d=.22): x=np.zeros(int(L*SR)); [x.__setitem__(slice(int(s*SR),None),x[int(s*SR):]+bell(440*2**((m-69)/12),d,len(x)-int(s*SR))) for s,m in notes]; return x
    wav('ui',seq([(0,84)],.18,.05)); wav('ui_ok',seq([(0,79),(.06,86)],.4,.12)); wav('check',seq([(0,81),(.07,88)],.6,.18)); wav('count',seq([(0,72)],.5,.16)); wav('go',seq([(0,84),(0,79),(0,91)],1.1,.42)); wav('skill',seq([(0,86),(.05,90),(.10,93)],.6,.15)); wav('bank',seq([(0,81),(.06,85),(.12,88),(.18,93)],1.,.28)); wav('level',seq([(0,72),(.10,76),(.20,79),(.30,84),(.30,88),(.30,91)],1.8,.6)); wav('win',seq([(0,67),(.14,72),(.28,76),(.42,79),(.62,76),(.76,84),(.76,79),(.76,88)],2.6,.8)); wav('fail',seq([(0,67),(.12,63)],.6,.2))
    n=int(.32*SR); i=np.arange(n)/SR; b=np.random.default_rng(3).normal(size=n); wav('shift',filt(b,250,1500)*env(n,.002,.035)+np.sin(2*np.pi*95*i)*env(n,.001,.05)*.8); n=int(.5*SR); b=np.random.default_rng(6).normal(size=n); pops=sum(np.roll(filt(np.random.default_rng(k).normal(size=n),120,1500)*env(n,.0008,.018)*(1-.12*k),int(q*SR)) for k,q in enumerate((0,.07,.115,.21,.30))); wav('pop',pops)
    n=int(.7*SR); b=np.random.default_rng(6).normal(size=n); i=np.arange(n)/n; wav('whoosh',filt(b,300,2400)*np.sin(np.pi*i)**2*(1-i*.5)); n=int(1.1*SR); i=np.arange(n)/SR; wav('boom',np.sin(2*np.pi*(70*i+18*np.exp(-i*9)))*np.exp(-i*4)+filt(np.random.default_rng(1).normal(size=n),40,300)*np.exp(-i*7)*2); wav('shutter',filt(np.random.default_rng(1).normal(size=6400),1500,9000)*(env(6400,.001,.012)+np.roll(env(6400,.001,.02),2600))); return 'sfx'
# ------------------------------------------------------------------ music
def job_music(a):
    name,bpm,root,prog,style,seed=a; sr=SR; r=np.random.default_rng(seed); b=60/bpm; bars=32; L=int(bars*4*b*sr); mix=np.zeros((L+sr*3,2)); duck=np.ones(L+sr*3)
    f=lambda m:440*2**((m-69)/12)
    def add(x,t,pan=0.,g=1.,d=True):
        i=int(t*sr); x=x if x.ndim==2 else np.stack([x*np.cos((pan+1)*np.pi/4),x*np.sin((pan+1)*np.pi/4)],1)*1.41; e=min(len(x),len(mix)-i); (BUS if d else DRY)[i:i+e]+=x[:e]*g
    BUS=np.zeros_like(mix); DRY=np.zeros_like(mix)
    def saw(fr,n,det=(0,)): i=np.arange(n)/sr; return sum(2*((fr*2**(d/1200)*i+q)%1)-1 for d,q in zip(det,r.random(len(det))))/len(det)
    def lp(x,c0,c1,steps=12):
        o=np.zeros_like(x); n=len(x); h=n//steps+1; 
        w=np.linspace(c0,c1,steps); sos=None; zi=None
        for k in range(steps):
            s=butter(2,min(w[k],sr*.45),'low',fs=sr,output='sos'); zi=np.zeros((1,2)) if zi is None else zi; o[k*h:(k+1)*h],zi=sosfilt(s,x[k*h:(k+1)*h],zi=zi) if len(x[k*h:(k+1)*h]) else (o[k*h:(k+1)*h],zi)
        return o
    n=int(.34*sr); i=np.arange(n)/sr; kick=np.sin(2*np.pi*(46*i+ (150/28)*(1-np.exp(-i*28))))*np.exp(-i*8.5)+r.normal(size=n)*np.exp(-i*420)*.35; n=int(.26*sr); i=np.arange(n)/sr; nz=r.normal(size=n); snare=filt(nz,900,8200)*np.exp(-i*17)*.9+np.sin(2*np.pi*196*i)*np.exp(-i*26)*.6; clap=filt(nz,900,4200)*(np.exp(-i*20)+.6*np.exp(-np.maximum(i-.012,0)*30)*(i>.012)); hat=filt(r.normal(size=int(.06*sr)),7000)*np.exp(-np.arange(int(.06*sr))/sr*70); ohat=filt(r.normal(size=int(.24*sr)),6500)*np.exp(-np.arange(int(.24*sr))/sr*14)
    pent=[0,3,5,7,10]; mel=[]
    mot=[(0,r.integers(0,5)),(.75,r.integers(0,5)),(1.5,r.integers(0,5)),(2.5,r.integers(0,5)),(3,r.integers(0,5))]; mot2=[(0,r.integers(1,5)),(1,r.integers(0,5)),(1.5,r.integers(0,5)),(2.25,r.integers(0,5)),(3.5,r.integers(0,5))]
    for bar in range(bars):
        t0=bar*4*b; ch=prog[bar%len(prog)]; rt=root+ch[0]; minor=ch[1]; tri=[0,3 if minor else 4,7,10 if minor else 11]; sec=bar//8; full=sec in(1,3) ; intro=bar<4; 
        n=int(4*b*sr); pad=np.stack([sum(lp(saw(f(rt+12+k),n,(-9,-3,4,10)),500+900*(sec%2),1500+1500*(sec%2)) for k in tri),sum(lp(saw(f(rt+12+k),n,(-11,-2,5,8)),500+900*(sec%2),1500+1500*(sec%2)) for k in tri)],1); e=np.minimum(np.arange(n)/(.12*sr),1)*np.minimum((n-np.arange(n))/(.10*sr),1); add(pad*e[:,None],t0,g=.085)
        for q in range(8 if style!='latin' else 8):
            if intro and style!='latin': break
            m=rt-12+(12 if q%2 and style=='synth' else 0)+(7 if style=='latin' and q in(3,6) else 0); n=int(b*.46*sr); x=lp(saw(f(m),n,(-4,4))+.6*np.sin(2*np.pi*f(m)*np.arange(n)/sr),1500 if full else 800,220,8)*np.minimum((n-np.arange(n))/(.01*sr),1); 
            if style!='latin' or q in(0,3,4,6,7): add(x,t0+q*b/2,g=.32)
        for q in range(16):      # arpeggio
            if sec==0 and bar<2: break
            m=rt+24+tri[[0,2,1,3,2,0,3,1][q%8]]+(12 if q%8==7 else 0); n=int(.24*sr); i=np.arange(n)/sr; x=(np.sign(np.sin(2*np.pi*f(m)*i))*.4+np.sin(2*np.pi*f(m)*i)) if style!='latin' else np.sin(2*np.pi*f(m)*i+2.2*np.exp(-i*18)*np.sin(2*np.pi*f(m)*3*i)); x=x*np.exp(-i*(13 if style!='latin' else 16)); add(x,t0+q*b/4,pan=.6*np.sin(q*1.7),g=.055 if not full else .07); add(x*.4,t0+q*b/4+b*.75,pan=-.6*np.sin(q*1.7),g=.055)
        if full or (style=='latin' and sec==2):
            for (tt,k) in (mot if bar%4!=3 else mot2):
                m=root+24+pent[k]+(12 if style=='synth' and bar%4==2 else 0); n=int(b*.9*sr); i=np.arange(n)/sr; vib=5*np.sin(2*np.pi*5.5*i)*np.minimum(i*3,1); x=lp(saw(f(m),n,(-7,0,7))*np.minimum(i/.01,1),4200,1400,8) if style!='latin' else np.sin(2*np.pi*f(m)*i+1.4*np.sin(2*np.pi*f(m)*i)*np.exp(-i*3)+vib*.02); x=x*np.exp(-i*2.6); 
                for e_,g_,p_ in ((0,1,.1),(b*.75,.36,-.5),(b*1.5,.18,.5)): add(x,t0+tt*b+e_,pan=p_,g=.16*g_)
        if not intro or bar>=2:
            fill=bar%8==7
            for q in range(4):
                if style=='latin': 
                    add(kick,t0+q*b,g=.85,d=False) 
                    if q in(0,2): add(snare,t0+(q+.75)*b,g=.36,d=False); add(snare,t0+(q+1.5)*b,g=.45,d=False)
                elif style=='dnb':
                    if q==0: add(kick,t0,g=.9,d=False); add(kick,t0+2.5*b,g=.85,d=False)
                    if q in(1,3): add(snare,t0+q*b,g=.75,d=False)
                    if q==2: add(snare,t0+2.75*b*.0+t0*0+(1.75)*b,g=.22,d=False)
                else:
                    add(kick,t0+q*b,g=.9,d=False)
                    if q in(1,3): add(snare if sec%2 else clap,t0+q*b,g=.55,d=False)
                if style!='dnb' or q in(0,): 
                    for k in ([0,2.5] if style=='dnb' else [q]): s=int((t0+k*b)*sr); w=int(.26*sr); duck[s:s+w]=np.minimum(duck[s:s+w],.30+.70*(np.arange(w)/w)**.7)
            for q in range(16 if style=='dnb' or full else 8):
                st=b/4 if (style=='dnb' or full) else b/2; add(hat,t0+q*st,pan=.25*(-1)**q,g=(.20 if q%2 else .11)*(1+r.normal(0,.15)),d=False)
            for q in range(4): add(ohat,t0+(q+.5)*b,g=.13 if style!='dnb' else .06,d=False)
            if fill: [add(snare,t0+(3+q/4)*b,g=.25+.12*q,d=False) for q in range(4)]
    n=int(1.6*sr); ir=np.stack([filt(r.normal(size=n),300,6000)*np.exp(-np.arange(n)/sr*3.6) for _ in(0,1)],1); ir/=np.sqrt((ir**2).sum(0)); wet=np.stack([fftconvolve(BUS[:,c],ir[:,c])[:len(BUS)] for c in(0,1)],1)
    m=(BUS+.24*wet)*duck[:,None]+DRY; m[:sr*3]+=m[L:L+sr*3]; m=m[:L]; m=filt(m,30); m=np.tanh(m*1.25/np.percentile(np.abs(m),99.5)*.9); wav(name,m,q=4,peak=.86); return name
MUSIC=[('music1',118,45,[(0,1),(8,0),(3,0),(10,0)],'synth',3),('music2',100,43,[(0,1),(5,1),(8,0),(7,0)],'latin',8),('music3',172,41,[(0,1),(0,1),(8,0),(8,0),(3,0),(3,0),(10,0),(10,0)],'dnb',12)]
if __name__=='__main__':
    with ProcessPoolExecutor(3) as ex:
        fs=[ex.submit(job_eng,(k,i,r)) for k in FIRE for i,r in enumerate((1100,2600,4600,7000))]+[ex.submit(job_sfx,0)]+[ex.submit(job_music,m) for m in MUSIC]
        for f in fs: f.result()
    print('audio ok',sum(os.path.getsize(OUT+x) for x in os.listdir(OUT))//1024,'KB')
