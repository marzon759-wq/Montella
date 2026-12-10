import json,subprocess,numpy as np,difflib,re
from faster_whisper import WhisperModel
m=WhisperModel('small',device='cpu',compute_type='int8')
def pcm(f):
    b=subprocess.run(['ffmpeg','-v','error','-i',f,'-ac','1','-ar','16000','-f','s16le','-'],capture_output=True).stdout
    return np.frombuffer(b,np.int16).astype(np.float32)/32768
def norm(w): return re.sub(r'[^a-zçğıöşü0-9]','',w.lower().replace('İ','i').replace('I','ı'))
out={}
import sys
for part,txt in [(a,f'tr/{a}.txt') for a in sys.argv[1:]]:
    segs,_=m.transcribe(pcm(f'tr/tr{part[1]}.mp3'),language='tr',word_timestamps=True)
    words=[(norm(w.word),w.start,w.end) for s in segs for w in s.words]
    paras=[p for p in open(txt).read().split('\n\n') if p.strip()]
    ref=[];pid=[]
    for i,p in enumerate(paras):
        for w in p.split(): ref.append(norm(w)); pid.append(i)
    sm=difflib.SequenceMatcher(None,ref,[w[0] for w in words],autojunk=False)
    first={};last={}
    for a,b,n in sm.get_matching_blocks():
        for j in range(n):
            p=pid[a+j]; t=words[b+j]
            first.setdefault(p,t[1]); last[p]=t[2]
    out[part]={'starts':[first.get(i) for i in range(len(paras))],'ends':[last.get(i) for i in range(len(paras))],'n':len(paras)}
    print(part,out[part],flush=True)
import os
old=json.load(open('tr/timing.json')) if os.path.exists('tr/timing.json') else {}
old.update(out); json.dump(old,open('tr/timing.json','w'),indent=1)
