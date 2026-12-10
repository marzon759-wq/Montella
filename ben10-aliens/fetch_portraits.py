import json,urllib.request,urllib.parse,time,os
import sys;sys.path.insert(0,".")
from fetch_gallery import A,get,q,ext
os.makedirs('portrait',exist_ok=True)
res={}
for k,(name,_) in A.items():
    for t in ([name+' (Classic)',name] if not k.startswith('ult_') else [name]):
        d=q(action='query',titles=t,redirects=1,prop='pageimages',piprop='original',pilicense='any')
        src=[p.get('original',{}).get('source') for p in d['query']['pages'].values()]
        src=[s for s in src if s]
        if src:
            fn=f'portrait/{k}.{ext(src[0])}'; open(fn,'wb').write(get(src[0])); res[k]=fn; break
        time.sleep(0.5)
    print(k,res.get(k),flush=True); time.sleep(0.8)
json.dump(res,open('portrait/meta.json','w'),indent=1)
