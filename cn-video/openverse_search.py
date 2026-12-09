import json,urllib.request,urllib.parse,time,os,sys
def get(u,tries=6,wait=45):
    for i in range(tries):
        try: return urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'CNNostalgiaVideo/1.0'}),timeout=60).read()
        except Exception as e:
            err=e; print('  retry',getattr(e,'code',e),flush=True); time.sleep(wait)
    raise err
Q={'intro':'retro television','cn':'cartoon network','ben10':'ben 10','alienforce':'ben 10 alien force','ultimate':'ben 10 cosplay',
'bravo':'johnny bravo','dexter':'dexter laboratory','ppg':'powerpuff girls','courage':'courage cowardly dog','eddy':'ed edd eddy',
'billy':'billy mandy','foster':'imaginary friends bloo','knd':'kids next door','lazlo':'camp lazlo','monkey':'gym partner monkey',
'robotboy':'robotboy','chowder':'chowder cosplay','flapjack':'flapjack cartoon','jtest':'johnny test','tdi':'total drama',
'sixteen':'6teen','saturdays':'secret saturdays','batman':'batman brave bold','clonewars':'ahsoka cosplay','bakugan':'bakugan',
'rex':'generator rex','adventure':'adventure time cosplay','regular':'regular show','gumball':'gumball watterson','tomjerry':'tom and jerry'}
os.makedirs('cc',exist_ok=True)
res=json.load(open('cc/candidates.json')) if os.path.exists('cc/candidates.json') else {}
for k,q in Q.items():
    if k in res and res[k] and 'url' in res[k][0]: continue
    u='https://api.openverse.org/v1/images/?'+urllib.parse.urlencode({'q':q,'license':'by,by-sa,cc0,pdm','page_size':10,'mature':'false','source':'flickr'})
    out=[{k2:r.get(k2) for k2 in ('id','title','creator','license','license_version','foreign_landing_url','url','width','height')} for r in json.loads(get(u))['results']]
    for j,r in enumerate(out[:6]):
        fn=f'cc/{k}_{j}.jpg'; r['file']=None
        if 'staticflickr.com' in (r['url'] or ''):
            try: open(fn,'wb').write(get(r['url'],2,5)); r['file']=fn
            except Exception: pass
    res[k]=out[:6]; json.dump(res,open('cc/candidates.json','w'),ensure_ascii=False,indent=1)
    print(k,len(out),[r['title'][:28] for r in out[:6]],flush=True)
    time.sleep(8)
