import numpy as np, soundfile as sf, sys
dur=float(sys.argv[1]); out=sys.argv[2]
sr=24000; n=int(dur*sr); t=np.arange(n)/sr
rng=np.random.default_rng(7)
# chord progression (dark): Dm, Bb, Gm, A
chords=[[73.42,110.0,146.83,174.61],[58.27,116.54,146.83,174.61],[49.0,98.0,146.83,116.54],[55.0,110.0,138.59,164.81]]
seg=16.0
L=np.zeros(n); R=np.zeros(n)
for ci in range(int(dur//seg)+2):
    c=chords[ci%4]; s0=ci*seg-2; s1=s0+seg+4
    a=int(max(0,s0)*sr); b=int(min(dur,s1)*sr)
    if a>=b: continue
    tt=t[a:b]; env=np.clip(np.minimum(tt-s0,s1-tt)/3,0,1)
    for f in c:
        for h,amp in [(1,1),(2,.35),(3,.15)]:
            for det,side in [(0.997,0),(1.003,1)]:
                ph=rng.uniform(0,6.28)
                w=amp*np.sin(2*np.pi*f*h*det*tt+ph)*(0.6+0.4*np.sin(2*np.pi*0.07*tt+ph))
                (L if side==0 else R)[a:b]+=w*env
# wind: lowpassed noise with slow swells
noise=rng.standard_normal(n)
k=np.exp(-np.arange(400)/80); k/=k.sum()
wind=np.convolve(noise,k,mode="same")
wind*= (0.5+0.5*np.sin(2*np.pi*0.05*t))**2
# sub pulse every 8s (low boom)
boom=np.zeros(n)
for s in np.arange(4,dur,32):
    a=int(s*sr); m=min(n-a,int(4*sr)); tt=np.arange(m)/sr
    boom[a:a+m]+=np.sin(2*np.pi*41*tt)*np.exp(-tt*1.2)
mix_l=L*0.05+wind*0.5+boom*0.35; mix_r=R*0.05+wind*0.5+boom*0.35
# simple reverb
for d,g in [(0.13,.35),(0.29,.25),(0.47,.18),(0.71,.12)]:
    s=int(d*sr); mix_l[s:]+=g*mix_l[:-s]; mix_r[s:]+=g*mix_r[:-s][::1]
st=np.stack([mix_l,mix_r],1); st/=np.abs(st).max()*1.1
fade=int(4*sr); st[:fade]*=np.linspace(0,1,fade)[:,None]; st[-fade:]*=np.linspace(1,0,fade)[:,None]
sf.write(out,st.astype(np.float32),sr)
print("ok")
