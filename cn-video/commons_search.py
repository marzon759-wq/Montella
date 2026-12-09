import json,urllib.request,urllib.parse,time,re,sys
H={'User-Agent':'CNNostalgiaVideo/1.0 (personal non-commercial script; python-urllib)'}
def get(u,tries=6):
    for i in range(tries):
        try: return urllib.request.urlopen(urllib.request.Request(u,headers=H),timeout=60).read()
        except Exception as e: err=e; print('  429, bekleniyor',flush=True); time.sleep(30*(i+1))
    raise err
Q={'ben10':['Ben 10 cosplay','Omnitrix','Ben 10 toy'],'alienforce':['Ben 10 Alien Force','Ben 10 cosplay'],'ultimate':['Ben 10 Ultimate Alien','Ben 10 merchandise'],
'bravo':['Johnny Bravo cosplay','Johnny Bravo'],'dexter':["Dexter's Laboratory cosplay","Dexter's Laboratory"],'ppg':['Powerpuff Girls cosplay','Powerpuff Girls'],
'courage':['Courage the Cowardly Dog','Courage cowardly dog cosplay'],'eddy':['Ed Edd n Eddy cosplay','Ed Edd n Eddy'],'billy':['Grim Billy Mandy cosplay','Billy and Mandy'],
'foster':["Foster's Home for Imaginary Friends",'Bloo cosplay'],'knd':['Kids Next Door cosplay','Codename Kids Next Door'],'lazlo':['Camp Lazlo'],'monkey':["My Gym Partner's a Monkey"],
'robotboy':['Robotboy'],'chowder':['Chowder cosplay','Chowder Cartoon Network'],'flapjack':['Flapjack cosplay','Marvelous Misadventures of Flapjack'],'jtest':['Johnny Test'],
'tdi':['Total Drama cosplay','Total Drama Island'],'sixteen':['6teen'],'saturdays':['Secret Saturdays'],'batman':['Batman Brave and the Bold','Batman cosplay'],
'clonewars':['Ahsoka Tano cosplay','Clone Wars cosplay','clone trooper cosplay'],'bakugan':['Bakugan'],'rex':['Generator Rex'],'adventure':['Adventure Time cosplay','Finn and Jake cosplay'],
'regular':['Regular Show cosplay','Mordecai Rigby cosplay'],'gumball':['Amazing World of Gumball cosplay','Gumball Watterson'],'tomjerry':['Tom and Jerry','Tom and Jerry cosplay'],
'cn':['Cartoon Network studios','Cartoon Network'],'intro':['CRT television retro','child watching television']}
OK=re.compile(r'^(CC0|CC BY|CC-BY|Public domain|PD|cc-by)',re.I)
import os
res=json.load(open('commons_candidates.json')) if os.path.exists('commons_candidates.json') else {}
for k,qs in Q.items():
    if k in res: continue
    found=[];seen=set()
    for q in qs:
        u='https://commons.wikimedia.org/w/api.php?'+urllib.parse.urlencode({'action':'query','generator':'search','gsrnamespace':6,'gsrsearch':q+' filetype:bitmap','gsrlimit':15,'prop':'imageinfo','iiprop':'url|extmetadata|size|mime','iiurlwidth':1280,'format':'json'})
        d=json.loads(get(u))
        for p in sorted(d.get('query',{}).get('pages',{}).values(),key=lambda p:p.get('index',99)):
            ii=p['imageinfo'][0]; md=ii.get('extmetadata',{})
            lic=md.get('LicenseShortName',{}).get('value','')
            if p['title'] in seen or not OK.match(lic) or ii['mime'] not in('image/jpeg','image/png') or ii['width']<500: continue
            if md.get('NonFree',{}).get('value'): continue
            seen.add(p['title'])
            art=re.sub('<[^>]+>','',md.get('Artist',{}).get('value','')).strip()
            found.append({'title':p['title'],'thumb':ii.get('thumburl',ii['url']),'page':ii['descriptionurl'],'license':lic,'artist':art})
        time.sleep(4)
    res[k]=found[:8]; json.dump(res,open('commons_candidates.json','w'),ensure_ascii=False,indent=1); print(k,len(found),[f['title'][5:50] for f in found[:8]],flush=True)
json.dump(res,open('commons_candidates.json','w'),ensure_ascii=False,indent=1)
