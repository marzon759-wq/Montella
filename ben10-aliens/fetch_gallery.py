import json,urllib.request,urllib.parse,time,os,re,sys,random
from PIL import Image
import numpy as np
H={'User-Agent':'IlgincKonseptVideo/1.0'}
def get(u):
    err=None
    for i in range(4):
        try: return urllib.request.urlopen(urllib.request.Request(u,headers=H),timeout=60).read()
        except Exception as e: err=e; time.sleep(5*(i+1))
    raise err
def q(**k):
    k['format']='json'; return json.loads(get('https://ben10.fandom.com/api.php?'+urllib.parse.urlencode(k)))
# key: (base page, preferred eras)
B='Ben 10';AF='Alien Force';UA='Ultimate Alien'
A={'alienx':('Alien X',[AF,UA]),'waybig':('Way Big',[AF,UA,B]),'humungousaur':('Humungousaur',[AF,UA]),'fourarms':('Four Arms',[B,UA]),
'diamondhead':('Diamondhead',[B,AF]),'heatblast':('Heatblast',[B,UA]),'swampfire':('Swampfire',[AF,UA]),'bigchill':('Big Chill',[AF,UA]),
'xlr8':('XLR8',[B]),'upgrade':('Upgrade',[B]),'ghostfreak':('Ghostfreak',[B]),'echoecho':('Echo Echo',[AF,UA]),'ripjaws':('Ripjaws',[B]),
'ditto':('Ditto',[B]),'greymatter':('Grey Matter',[B,AF]),'chromastone':('Chromastone',[AF,UA]),'rath':('Rath',[AF,UA]),
'armodrillo':('Armodrillo',[UA]),'brainstorm':('Brainstorm',[AF,UA]),'jetray':('Jetray',[AF,UA]),'cannonbolt':('Cannonbolt',[B,UA]),
'goop':('Goop',[AF,UA]),'spidermonkey':('Spidermonkey',[AF,UA]),'wildvine':('Wildvine',[B,AF]),'wildmutt':('Wildmutt',[B]),
'stinkfly':('Stinkfly',[B]),'upchuck':('Upchuck',[B,UA]),'ult_humungousaur':('Ultimate Humungousaur',[UA]),
'ult_swampfire':('Ultimate Swampfire',[UA]),'ult_bigchill':('Ultimate Big Chill',[UA]),'ult_echoecho':('Ultimate Echo Echo',[UA]),
'ult_spidermonkey':('Ultimate Spidermonkey',[UA]),'ult_cannonbolt':('Ultimate Cannonbolt',[UA]),'ult_wildmutt':('Ultimate Wildmutt',[UA])}
BAD=re.compile(r'storyboard|\bsb\b|toy|figure|game|sprite|card|logo|icon|merch|comic|sticker|concept|sketch|model|promo|art\b|dvd',re.I)
def okimg(fn):
    try: a=np.asarray(Image.open(fn).convert('L').resize((160,90)),dtype=float)
    except Exception: return False
    return (a>235).mean()<0.35 and (a<15).mean()<0.5 and a.std()>25
def ext(u): return 'png' if u.split('?')[0].lower().endswith('png') else 'jpg'
def main():
    os.makedirs("gal",exist_ok=True)
    meta=json.load(open('gal/meta.json')) if os.path.exists('gal/meta.json') else {}
    only=sys.argv[1:]
    for k,(name,eras) in A.items():
        if only and k not in only: continue
        if k in meta and not only: continue
        pages=[p['title'] for p in q(action='query',list='allpages',apprefix=name,aplimit=100)['query']['allpages'] if '/Gallery' in p['title']]
        base=[p for p in pages if p.split('/')[0] in (name,name+' (Classic)')]
        order=[]
        for e in eras: order+= [p for p in base if p.endswith('/'+e)]
        if not order: order=[p for p in base if p.endswith('/Gallery')]
        cands=[]
        for pg in order:
            d=q(action='query',titles=pg,generator='images',gimlimit=500,prop='imageinfo',iiprop='url|size|mime')
            ps=sorted(d.get('query',{}).get('pages',{}).values(),key=lambda p:p['title'])
            c=[]
            for p in ps:
                ii=(p.get('imageinfo') or [{}])[0]
                if ii.get('mime') not in ('image/jpeg','image/png') or ii.get('width',0)<600 or BAD.search(p['title']): continue
                ar=ii['width']/ii['height']
                if 1.3<=ar<=1.85: c.append(ii['url'])
            cands.append(c); time.sleep(0.5)
        # interleave eras, spread evenly
        pick=[]
        random.seed(k)
        for c in cands:
            if c: pick += [c[int(i*len(c)/min(6,len(c)))] for i in range(min(6,len(c)))]
        random.shuffle(pick)
        files=[]
        for u in pick:
            if len(files)>=5: break
            fn=f'gal/{k}_{len(files)}.{ext(u)}'
            try:
                open(fn,'wb').write(get(u))
                if okimg(fn): files.append(fn)
                else: os.remove(fn)
            except Exception as e: print('dl',e)
            time.sleep(0.6)
        meta[k]={'pages':order,'files':files}
        json.dump(meta,open('gal/meta.json','w'),indent=1)
        print(k,order,len(files),flush=True)
if __name__=="__main__": main()
