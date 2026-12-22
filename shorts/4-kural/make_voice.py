"""Anlatici sesini uretir (Supertonic 3, ses M5). Cikti: vo/l*.wav"""
import os, numpy as np, soundfile as sf
from supertonic import TTS
H=os.path.dirname(os.path.abspath(__file__))
LINES=["Bu otelde gece çalışıyorsan, dördüncü kuralı sakın unutma.",
"Birinci kural: Lobinin ışıklarını asla söndürme.",
"İkinci kural: Gece üçten sonra aynaya bakma.",
"Üçüncü kural: Asansör boş gelirse, sakın binme.",
"Dördüncü kural: Altıncı kattan arayan olursa, telefonu açma.",
"Çünkü bu otel, beş katlı.",
"Ben telefonu açmadım.",
"Ama asansör, altıncı kattan iniyor."]
if __name__=="__main__":
    t=TTS(auto_download=True)
    for i,l in enumerate(LINES):
        w,_=t.synthesize(l,voice_style=t.get_voice_style("M5"),lang="tr",total_steps=20,speed=1.0)
        a=np.asarray(w).squeeze(); k=np.where(abs(a)>.012)[0]
        a=a[max(0,k[0]-800):k[-1]+3000]; sf.write(f"{H}/vo/l{i}.wav",a/abs(a).max()*.9,t.sample_rate)
