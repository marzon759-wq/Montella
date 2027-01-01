#!/usr/bin/env python3
"""Oyunun döşenebilir doku paketi (tamamı özgün, yordamsal)."""
import numpy as np
from PIL import Image
N=1024; rng=np.random.default_rng(7)
fx=np.fft.fftfreq(N)[:,None]; fy=np.fft.fftfreq(N)[None]; fr=np.hypot(fx,fy); fr[0,0]=1
def fbm(p,lo=0,ani=(1,1),seed=0):
    r=np.random.default_rng(seed); f=np.hypot(fx*ani[0],fy*ani[1]); f[0,0]=1
    s=np.fft.fft2(r.standard_normal((N,N)))*f**(-p)*(fr>lo/N); s[0,0]=0
    a=np.real(np.fft.ifft2(s)); lo_,hi=np.percentile(a,[1,99]); return np.clip((a-lo_)/(hi-lo_),0,1)
yy,xx=np.mgrid[0:N,0:N].astype(float)
def voro(n,warp,seed):
    r=np.random.default_rng(seed); g=N/n
    pts=(np.stack(np.meshgrid(np.arange(n),np.arange(n),indexing='ij'),-1)+r.random((n,n,2))*.8+.1)*g; ids=r.random((n,n))
    X=(xx+(fbm(1.6,2,seed=seed+1)-.5)*warp); Y=(yy+(fbm(1.6,2,seed=seed+2)-.5)*warp)
    ci=np.floor(Y/g).astype(int); cj=np.floor(X/g).astype(int)
    d1=np.full((N,N),1e9); d2=d1.copy(); idm=np.zeros((N,N))
    for a in range(-2,3):
        for b in range(-2,3):
            p=pts[(ci+a)%n,(cj+b)%n]; oy=((ci+a)//n)*N; ox=((cj+b)//n)*N
            d=np.hypot(Y-p[...,0]-oy,X-p[...,1]-ox); m=d<d1
            d2=np.where(m,d1,np.minimum(d2,d)); idm=np.where(m,ids[(ci+a)%n,(cj+b)%n],idm); d1=np.where(m,d,d1)
    return (d2-d1)/g,idm
def sv(n,*c): Image.fromarray((np.clip(np.stack(c,-1),0,1)*255).astype('uint8')).save(f'www/assets/tex/{n}.png',optimize=True); print(n)
e,i=voro(9,70,3); cr=np.clip(e*4.2,0,1)**.6
e2,_=voro(26,40,5)
# R: iri leke, G: taş/çatlak yüksekliği, B: ince doku
sv('detay', fbm(1.5,1,seed=1), cr*(.72+.28*i)*(.8+.2*np.clip(e2*3,0,1)), .6*fbm(.9,8,seed=2)+.4*fbm(1.1,4,(1,7),seed=3))
# zemin: R çim/toprak, G kaldırım, B kar/kül kabartısı
e3,i3=voro(14,26,11); cob=np.clip(e3*3.4,0,1)**.5*(.65+.35*i3)
sv('zemin', .55*fbm(1.0,10,seed=21)+.45*fbm(1.5,3,seed=22), cob*(.85+.15*fbm(.9,20,seed=23)), .7*fbm(1.7,3,(1,3),seed=24)+.3*fbm(.8,30,seed=25))
