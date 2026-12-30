"""sounds.json, subtitles and the /wendigo set texts for 3.0; run again after generating voices. usage: sounds3.py [VOICE_OUT_DIR]"""
import json,os,sys,shutil,glob
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H+'/voice'); from lines3 import T,HUMAN,OWN,KEYS
A=H+'/../src/main/resources/assets/wendigo'; J=A+'/sounds.json'; d=json.load(open(J))
if len(sys.argv)>1:
    for k in('voice','own'):
        for L in os.listdir(f'{sys.argv[1]}/{k}'):
            os.makedirs(f'{A}/sounds/{k}/{L}',exist_ok=True)
            for f in glob.glob(f'{sys.argv[1]}/{k}/{L}/*.ogg'): shutil.copy(f,f'{A}/sounds/{k}/{L}/')
def fx(n,files,dist): d[n]={'sounds':[{'name':f'wendigo:fx/{f}','attenuation_distance':dist} for f in files],'subtitle':f'subtitles.wendigo.{n}'}
fx('howl',['howl0','howl1'],128); fx('scrape',['scrape0','scrape1','scrape2'],28); fx('swing',['swing0','swing1','swing2'],16); fx('thud',['thud0','thud1','thud2'],32)
n=0
for L in sorted(T):
    for l in HUMAN:
        for v in 'abct':
            if os.path.exists(f'{A}/sounds/voice/{L}/{l}_{v}.ogg'): d[f'voice.{L}.{l}.{v}']={'sounds':[{'name':f'wendigo:voice/{L}/{l}_{v}','attenuation_distance':80}],'subtitle':f'wendigo.say.{l}'}; n+=1
            else: print('missing voice',L,l,v)
    for l in OWN:
        if os.path.exists(f'{A}/sounds/own/{L}/{l}.ogg'): d[f'own.{L}.{l}']={'sounds':[{'name':f'wendigo:own/{L}/{l}','attenuation_distance':48}],'subtitle':f'wendigo.say.{l}'}; n+=1
        else: print('missing own',L,l)
json.dump(d,open(J,'w'),ensure_ascii=False,indent=1); print(len(d),'sounds,',n,'new lines')
SUB={'howl':{'en':'Something howls','tr':'Bir şey uluyor','de':'Etwas heult','fr':'Quelque chose hurle','es':'Algo aúlla','it':'Qualcosa ulula','pt':'Algo uiva','nl':'Iets huilt','pl':'Coś wyje','cs':'Něco vyje','sk':'Niečo zavýja','hu':'Valami üvölt','ro':'Ceva urlă','ru':'Что-то воет','uk':'Щось виє','bg':'Нещо вие','hr':'Nešto zavija','el':'Κάτι ουρλιάζει','sv':'Något ylar','da':'Noget hyler','no':'Noe hyler','fi':'Jokin ulvoo','ca':'Alguna cosa udola','id':'Sesuatu melolong','vi':'Có thứ gì đó tru lên','ar':'شيء ما يعوي','he':'משהו מיילל','hi':'कुछ हुआँ-हुआँ कर रहा है','ja':'何かが遠吠えする','ko':'무언가 울부짖는다','th':'มีบางอย่างหอน','zh':'有什么在嚎叫'},
'scrape':{'en':'Claws on wood','tr':'Tahtada pençe sesi','de':'Krallen auf Holz','fr':'Griffes sur le bois','es':'Garras sobre madera','it':'Artigli sul legno','pt':'Garras na madeira','nl':'Klauwen op hout','pl':'Pazury na drewnie','cs':'Drápy na dřevě','sk':'Pazúry na dreve','hu':'Karmok a fán','ro':'Gheare pe lemn','ru':'Когти по дереву','uk':'Кігті по дереву','bg':'Нокти по дърво','hr':'Kandže po drvu','el':'Νύχια στο ξύλο','sv':'Klor mot trä','da':'Kløer mod træ','no':'Klør mot tre','fi':'Kynnet puuta vasten','ca':'Urpes a la fusta','id':'Cakar di kayu','vi':'Móng vuốt cào gỗ','ar':'مخالب على الخشب','he':'טפרים על עץ','hi':'लकड़ी पर पंजे','ja':'爪が木を引っかく','ko':'나무를 긁는 발톱','th':'กรงเล็บขูดไม้','zh':'爪子刮木头'},
'swing':{'en':'A blow through the air','tr':'Havayı yaran bir darbe','de':'Ein Hieb durch die Luft','fr':"Un coup fend l'air",'es':'Un golpe corta el aire','it':"Un colpo fende l'aria",'pt':'Um golpe corta o ar','nl':'Een slag door de lucht','pl':'Cios tnie powietrze','cs':'Úder protne vzduch','sk':'Úder pretne vzduch','hu':'Csapás hasítja a levegőt','ro':'O lovitură taie aerul','ru':'Удар рассекает воздух','uk':'Удар розтинає повітря','bg':'Удар цепи въздуха','hr':'Udarac para zrak','el':'Ένα χτύπημα σκίζει τον αέρα','sv':'Ett slag genom luften','da':'Et slag gennem luften','no':'Et slag gjennom luften','fi':'Isku halkoo ilmaa','ca':"Un cop talla l'aire",'id':'Hantaman membelah udara','vi':'Cú vung xé gió','ar':'ضربة تشق الهواء','he':'מכה חותכת את האוויר','hi':'हवा चीरता वार','ja':'空を切る一撃','ko':'허공을 가르는 일격','th':'การฟาดแหวกอากาศ','zh':'划破空气的一击'},
'thud':{'en':'Something heavy lands','tr':'Ağır bir şey yere iner','de':'Etwas Schweres schlägt auf','fr':'Quelque chose de lourd tombe','es':'Algo pesado cae','it':'Qualcosa di pesante cade','pt':'Algo pesado cai','nl':'Iets zwaars valt','pl':'Coś ciężkiego spada','cs':'Dopadlo něco těžkého','sk':'Dopadlo niečo ťažké','hu':'Valami nehéz zuhan le','ro':'Cade ceva greu','ru':'Падает что-то тяжёлое','uk':'Падає щось важке','bg':'Пада нещо тежко','hr':'Pada nešto teško','el':'Κάτι βαρύ πέφτει','sv':'Något tungt landar','da':'Noget tungt lander','no':'Noe tungt lander','fi':'Jokin raskas putoaa','ca':'Cau una cosa pesada','id':'Sesuatu yang berat jatuh','vi':'Vật nặng rơi xuống','ar':'سقوط شيء ثقيل','he':'משהו כבד נוחת','hi':'कुछ भारी गिरता है','ja':'重いものが落ちる','ko':'무거운 것이 떨어진다','th':'ของหนักตกลงมา','zh':'重物落地'}}
CLAW={'en':'Claw Marks','tr':'Pençe İzleri','de':'Krallenspuren','fr':'Marques de griffes','es':'Marcas de garras','it':'Segni di artigli','pt':'Marcas de garras','nl':'Klauwsporen','pl':'Ślady pazurów','cs':'Stopy drápů','sk':'Stopy pazúrov','hu':'Karomnyomok','ro':'Urme de gheare','ru':'Следы когтей','uk':'Сліди кігтів','bg':'Следи от нокти','hr':'Tragovi kandži','el':'Σημάδια από νύχια','sv':'Klomärken','da':'Klomærker','no':'Klomerker','fi':'Kynnenjäljet','ca':"Marques d'urpes",'id':'Bekas Cakar','vi':'Vết móng vuốt','ar':'آثار مخالب','he':'סימני טפרים','hi':'पंजों के निशान','ja':'爪痕','ko':'발톱 자국','th':'รอยกรงเล็บ','zh':'爪痕'}
for f in glob.glob(A+'/lang/*.json'):
    b=os.path.basename(f).split('_')[0]; L={'nb':'no','nn':'no','val':'ca'}.get(b,b); L=L if L in T else 'en'; j=json.load(open(f))
    for k,t in zip(KEYS,T[L]): j[f'wendigo.say.{k}']=t
    for k in SUB: j[f'subtitles.wendigo.{k}']=SUB[k][L]
    j['block.wendigo.claw_marks']=CLAW[L]
    if 'wendigo.cmd.bad' in j and 'spawnRate' in j['wendigo.cmd.bad']:
        s=j['wendigo.cmd.bad']; i=s.index('spawnRate'); j['wendigo.cmd.bad']=s[:i]+'/wendigo settings'
    json.dump(j,open(f,'w'),ensure_ascii=False,indent=2)
