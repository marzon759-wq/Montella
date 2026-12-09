import json,urllib.request,urllib.parse,time,os,re
H={'User-Agent':'CNNostalgiaVideo/1.0'}
def get(u):
    for i in range(4):
        try: return urllib.request.urlopen(urllib.request.Request(u,headers=H),timeout=60).read()
        except Exception as e: err=e; time.sleep(5*(i+1))
    raise err
Q={'ben10':('ben10','Heatblast Four Arms Grandpa Max Rust Bucket'),'alienforce':('ben10','Alien Force'),'ultimate':('ben10','Ultimate Alien'),
'bravo':('cartoonnetwork','Johnny Bravo'),'dexter':('cartoonnetwork',"Dexter's Laboratory"),'ppg':('cartoonnetwork','Powerpuff Girls'),
'courage':('cartoonnetwork','Courage the Cowardly Dog'),'eddy':('cartoonnetwork','Ed Edd n Eddy'),'billy':('cartoonnetwork','Billy Mandy'),
'foster':('cartoonnetwork',"Foster's Home"),'knd':('cartoonnetwork','Kids Next Door'),'lazlo':('cartoonnetwork','Camp Lazlo'),
'monkey':('cartoonnetwork',"My Gym Partner's a Monkey"),'robotboy':('cartoonnetwork','Robotboy'),'chowder':('cartoonnetwork','Chowder'),
'flapjack':('cartoonnetwork','Flapjack'),'jtest':('cartoonnetwork','Johnny Test Dukey Susan Mary'),'tdi':('cartoonnetwork','Total Drama Island'),
'sixteen':('cartoonnetwork','6teen'),'saturdays':('cartoonnetwork','Secret Saturdays'),'batman':('cartoonnetwork','Batman Brave Bold Blue Beetle Green Arrow'),
'clonewars':('cartoonnetwork','Clone Wars'),'bakugan':('cartoonnetwork','Bakugan'),'rex':('cartoonnetwork','Generator Rex'),
'adventure':('cartoonnetwork','Adventure Time Finn Jake'),'regular':('cartoonnetwork','Regular Show'),'gumball':('cartoonnetwork','Gumball'),
'tomjerry':('cartoonnetwork','Tom and Jerry'),'cn':('cartoonnetwork','Cartoon Network 2010 bumper')}
BAD=re.compile(r'logo|wordmark|intertitle|dvd|cover|icon|title card|poster|vhs|box|\(.*\)\.png$|season.*dvd',re.I)
import sys
only=sys.argv[1:]
res=json.load(open('scenes/candidates.json'))
for k,(wiki,q) in Q.items():
    if only and k not in only: continue
    u=f'https://{wiki}.fandom.com/api.php?'+urllib.parse.urlencode({'action':'query','generator':'search','gsrnamespace':6,'gsrsearch':q,'gsrlimit':40,'prop':'imageinfo','iiprop':'url|size|mime','format':'json'})
    d=json.loads(get(u)); c=[]
    for p in sorted(d.get('query',{}).get('pages',{}).values(),key=lambda p:p.get('index',99)):
        ii=(p.get('imageinfo') or [{}])[0]
        if ii.get('mime') not in ('image/jpeg','image/png') or ii['width']<480 or BAD.search(p['title']): continue
        ar=ii['width']/ii['height']
        if not 1.2<=ar<=1.9: continue
        c.append({'title':p['title'],'url':ii['url'],'w':ii['width'],'h':ii['height'],'wiki':wiki})
    for j,x in enumerate(c[:6]):
        fn=f'scenes/{k}_{j}.'+('png' if x['url'].split('?')[0].lower().endswith('png') else 'jpg')
        try: open(fn,'wb').write(get(x['url'])); x['file']=fn
        except Exception as e: x['file']=None
        time.sleep(0.8)
    res[k]=c[:6]; print(k,len(c),flush=True); time.sleep(1)
json.dump(res,open('scenes/candidates.json','w'),indent=1)
