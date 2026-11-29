#!/usr/bin/env python3
"""Every word of NIGHT DEBT, in English and Turkish. Writes the two language files and story/Lines.java (who speaks
each line, and how long it stays up)."""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "common", "src", "main")
LANG = os.path.join(ROOT, "resources", "assets", "nightdebt", "lang")
JAVA = os.path.join(ROOT, "java", "com", "krolasyon", "nightdebt", "story", "Lines.java")

# ------------------------------------------------------------------ spoken lines: key -> (speaker, en, tr)
LINES = {
    # prologue: you wake in the empty village, nobody takes the camera from you
    "pro.1": ("you", "...Where am I? I don't remember lying down here.", "...Neredeyim? Buraya uzandığımı hatırlamıyorum."),
    "pro.2": ("you", "Hello? Anyone? ...The doors are all standing open.", "Merhaba? Kimse yok mu? ...Bütün kapılar ardına kadar açık."),
    "pro.house": ("you", "The bed... someone tore the wool off it. Every thread. With their hands.", "Yatak... biri yününü sökmüş. Her ipliğini. Elleriyle."),
    "pro.3": ("you", "Not one bed left whole. As if the whole village was afraid of sleeping.", "Tek bir sağlam yatak kalmamış. Sanki bütün köy uyumaktan korkmuş."),
    "pro.4": ("you", "That wall was blank a moment ago. I'm sure of it.", "O duvar az önce bomboştu. Eminim."),
    "pro.5": ("you", "\"Don't sleep. It counts.\" ...Counts what? Counts who?", "\"Uyuma. Sayıyor.\" ...Neyi sayıyor? Kimi sayıyor?"),
    "pro.6": ("you", "There's one bed in the chapel they didn't touch. Only one.", "Şapeldeki tek bir yatağa dokunmamışlar. Sadece birine."),
    "pro.dark": ("you", "It's getting dark. I could lie down. Just for tonight.", "Hava kararıyor. Uzanabilirim. Sadece bu gece."),
    # the first morning
    "pil.1": ("you", "Morning. But the light is wrong... thin. Like it has been used before.", "Sabah oldu. Ama ışık yanlış... incecik. Sanki daha önce kullanılmış gibi."),
    "pil.2": ("you", "The ground... something is coming up out of it. Over there!", "Yer... içinden bir şey çıkıyor. Şurada!"),
    "pil.3": ("voice", "One.", "Bir."),
    "pil.4": ("you", "Someone said that. Right at my ear. There's nobody here.", "Biri bunu söyledi. Tam kulağımın dibinde. Kimse yok."),
    # act 1
    "think.camps": ("you", "The note by the bed said the ones who stayed awake are camped outside the village. I should find them.", "Yatağın yanındaki not, uyanık kalanların köyün dışında kamp kurduğunu söylüyordu. Onları bulmalıyım."),
    "think.camp": ("you", "Candles everywhere. Someone lived here and never once closed their eyes.", "Her yerde mum. Biri burada yaşamış ve gözünü bir kez bile kapamamış."),
    "think.journal": ("you", "A journal. I'll read it. Right-click.", "Bir günlük. Okuyacağım. Sağ tık."),
    "sea.1": ("you", "Sealers. People so afraid of the dark they folded the night up and locked it under the ground.", "Mühürcüler. Karanlıktan öyle korkmuşlar ki geceyi katlayıp toprağın altına kilitlemişler."),
    "sea.2": ("you", "And every night somebody sleeps through goes down there with the rest.", "Ve biri her uyuduğunda o gece de diğerlerinin yanına iniyor."),
    "sea.3": ("you", "If it's full, it leaks. That's what the cracks are. They'll come for the light first.", "Doluysa sızdırıyor. Çatlaklar bu demek. Önce ışığa gelecekler."),
    # act 2
    "cr.1": ("you", "Noon... and there's a piece of night standing in the middle of the field.", "Öğle vakti... ve tarlanın ortasında bir parça gece duruyor."),
    "cr.2": ("you", "The torches inside it just died. I can't even hear my own steps in there.", "İçindeki meşaleler bir anda söndü. Orada kendi adımlarımı bile duyamıyorum."),
    "cr.3": ("you", "A lantern with a shard of night in it. The journal said that closes them.", "İçinde gece kırığı olan bir fener. Günlük bunun onları kapattığını yazıyordu."),
    "think.house": ("you", "That's my house. I built that. Why is it in here?", "Bu benim evim. Onu ben yaptım. Burada ne işi var?"),
    "think.echo": ("you", "It has my shape. It's standing at my door. Guarding it. From me.", "Benim şeklimde. Kapımda duruyor. Onu koruyor. Benden."),
    "think.sealed": ("you", "It's closing. For now.", "Kapanıyor. Şimdilik."),
    "think.lean": ("you", "Every crack leaned the same way. Toward the pillar.", "Her çatlak aynı yöne eğiliyordu. Sütuna doğru."),
    "think.lantern": ("you", "I need a Seal Lantern: a lantern and a night shard. Night stone breaks into shards.", "Bir Mühür Feneri lazım: fener ve gece kırığı. Gece taşı kırılınca kırık düşüyor."),
    "think.rot": ("you", "The grass around the crack is dying. It's spreading.", "Çatlağın çevresindeki çimen ölüyor. Yayılıyor."),
    # act 3: Ilmen walks up to you
    "kp.0": ("ilmen", "Stop there. Let me look at you.", "Orada dur. Sana bir bakayım."),
    "kp.1": ("ilmen", "You came walking this time. Usually you come running, and you are already crying.", "Bu sefer yürüyerek geldin. Genelde koşarak gelirsin, ağlıyor olursun."),
    "kp.2": ("you", "Who are you? What is this thing?", "Sen kimsin? Bu şey ne?"),
    "kp.3": ("ilmen", "Ilmen. The last of the Sealers. I keep this door shut, because I am the only one who cannot die.", "İlmen. Mühürcülerin sonuncusu. Bu kapıyı kapalı tutarım, çünkü ölemeyen tek kişi benim."),
    "kp.4": ("ilmen", "You read the journals. You think that village owes the debt. That they slept too much.", "Günlükleri okudun. Borcun o köyde olduğunu sanıyorsun. Fazla uyuduklarını."),
    "kp.5": ("ilmen", "No. Most of the nights below us are yours.", "Hayır. Altımızdaki gecelerin çoğu senin."),
    "kp.6": ("you", "That's not possible. I woke up here two days ago.", "Bu imkânsız. İki gün önce burada uyandım."),
    "kp.7": ("ilmen", "You always woke up here two days ago. A new world, a new morning, the same words on the same wall.", "Sen hep iki gün önce burada uyandın. Yeni bir dünya, yeni bir sabah, aynı duvarda aynı sözler."),
    "kp.8": ("ilmen", "You sleep, the world ends, you wake in another and you forget. I do not forget. The vault does not forget.", "Uyursun, dünya biter, bir başkasında uyanır ve unutursun. Ben unutmam. Mahzen unutmaz."),
    "kp.9": ("ilmen", "And now the thing that grew out of all your nights has learned your smell.", "Ve şimdi bütün gecelerinden doğan şey kokunu öğrendi."),
    "kp.10": ("ilmen", "The Sleepless. It has no eyelids. It moves only when no one is looking at it.", "Uykusuz. Göz kapakları yok. Sadece kimse ona bakmazken hareket eder."),
    "kp.11": ("ilmen", "Tonight you do not sleep. You do not look away. If you see the dawn, come back to me.", "Bu gece uyumayacaksın. Gözünü ayırmayacaksın. Şafağı görürsen bana geri dön."),
    "kp.believe": ("you", "...I know your voice. I've heard it before, in a dream I don't remember.", "...Sesini tanıyorum. Daha önce duydum, hatırlamadığım bir rüyada."),
    "kp.doubt": ("you", "You're lying. ...Then why did my feet know the way here?", "Yalan söylüyorsun. ...O zaman ayaklarım buranın yolunu nereden biliyordu?"),
    "kp.believe2": ("ilmen", "You always say that. Go. The light is going.", "Hep böyle dersin. Git. Işık gidiyor."),
    "kp.doubt2": ("ilmen", "You always say that too. Go. The light is going.", "Bunu da hep dersin. Git. Işık gidiyor."),
    "kp.away": ("ilmen", "Don't walk away from me. Not again.", "Benden uzaklaşma. Yine olmaz."),
    # act 4
    "sl.1": ("you", "Something is standing at the tree line. It wasn't there when I blinked.", "Ağaçların dibinde bir şey duruyor. Göz kırptığımda orada değildi."),
    "sl.2": ("you", "Don't look away. Don't look away. Don't look away.", "Gözünü ayırma. Gözünü ayırma. Gözünü ayırma."),
    "sl.torch": ("you", "The torches went out where it walked.", "Yürüdüğü yerde meşaleler söndü."),
    "bh.1": ("voice", "Not tonight.", "Bu gece değil."),
    "bh.2": ("you", "It was standing over my bed. Waiting for my eyes to close.", "Yatağımın başında dikiliyordu. Gözlerimin kapanmasını bekliyordu."),
    "think.dawn": ("you", "Light. I'm alive. I have to get back to the pillar.", "Işık. Yaşıyorum. Sütuna geri dönmeliyim."),
    # the key
    "key.0": ("ilmen", "You're alive. Come here. Let me see your eyes.", "Yaşıyorsun. Gel buraya. Gözlerine bakayım."),
    "key.1": ("ilmen", "It has been a long, long time since you lived through a night.", "Bir geceyi atlatmayalı çok, çok uzun zaman oldu."),
    "key.2": ("ilmen", "Take this. It opens the door. Under it, the stairs go down to the vault.", "Al bunu. Kapıyı açar. Altında merdivenler mahzene iner."),
    "key.3": ("ilmen", "Down there you must live every night you owe, one after the other, awake. Each one will try to keep you.", "Aşağıda borçlu olduğun her geceyi birbiri ardına, uyanık yaşamalısın. Her biri seni alıkoymaya çalışacak."),
    "key.4": ("you", "And if I pay all of them?", "Ya hepsini ödersem?"),
    "key.5": ("ilmen", "Then the door is yours to decide. I'll be waiting at the bottom. I am tired, wanderer.", "O zaman kapının kararı senin. Aşağıda bekliyor olacağım. Yoruldum yolcu."),
    "think.door": ("you", "The door opened by itself the moment the key touched it. Stairs. Going down a long way.", "Anahtar değer değmez kapı kendiliğinden açıldı. Merdivenler. Çok aşağı iniyor."),
    # act 5
    "va.1": ("you", "Beds. Empty beds, row after row, all the way down into the dark.", "Yataklar. Sıra sıra boş yataklar, karanlığın dibine kadar."),
    "va.2": ("ilmen", "Each one a night you never saw. Stay near the lantern. They are coming up the rows.", "Her biri senin hiç görmediğin bir gece. Fenere yakın dur. Sıraların arasından çıkıyorlar."),
    "think.wave": ("you", "Another night. Stay awake. Stay awake.", "Bir gece daha. Uyanık kal. Uyanık kal."),
    "fin.1": ("ilmen", "It is done. The vault is empty, for the first time since the first night.", "Bitti. Mahzen boş, ilk geceden beri ilk kez."),
    "fin.2": ("ilmen", "Now choose. Break the seal and let the dawn in. I end with it.", "Şimdi seç. Mührü kır ve şafağı içeri al. Ben de onunla biterim."),
    "fin.3": ("ilmen", "Or take my keys and keep the dark. You will never die. You will never sleep.", "Ya da anahtarlarımı al ve karanlığı koru. Hiç ölmezsin. Hiç uyumazsın."),
    "fin.4": ("ilmen", "Or go back up the stairs and lie down. As you always do.", "Ya da merdivenlerden çık ve uzan. Her zaman yaptığın gibi."),
    "dw.1": ("ilmen", "Ah... it's warm. I had forgotten what warm was.", "Ah... sıcak. Sıcağın ne olduğunu unutmuştum."),
    "dw.2": ("you", "Sleep well, Ilmen. You've earned it.", "İyi uykular İlmen. Bunu hak ettin."),
    "ke.1": ("you", "Give me the keys.", "Anahtarları ver."),
    "ke.2": ("ilmen", "Thank you... Keeper.", "Teşekkür ederim... Bekçi."),
    "ke.3": ("voice", "The night is yours now. All of it.", "Gece artık senin. Hepsi."),
    "ls.0": ("you", "Just one night. I only need one more night.", "Sadece bir gece. Bir gece daha, o kadar."),
    "ls.1": ("you", "The bed is so soft. I'll close my eyes for a moment.", "Yatak o kadar yumuşak ki. Gözlerimi bir anlığına kapatacağım."),
    "ls.2": ("voice", "One.", "Bir."),
    # the things of the night
    "think.stars": ("you", "Stars. At noon.", "Yıldızlar. Öğlen vakti."),
    "think.creak": ("you", "A bed creaked. There's no one for miles.", "Bir yatak gıcırdadı. Kilometrelerce kimse yok."),
    "think.nameless": ("you", "There's a journal in my pack I never picked up. It has no name on it.", "Çantamda hiç almadığım bir günlük var. Üzerinde isim yok."),
    "think.tired": ("you", "My eyes burn. I'm hearing things that aren't there.", "Gözlerim yanıyor. Orada olmayan şeyler duyuyorum."),
    "think.passout": ("you", "I can't... keep them... open...", "Açık... tutamıyorum... onları..."),
    "think.debt": ("voice", "Again.", "Yine."),
    "think.died": ("you", "I woke up. Somehow I always wake up.", "Uyandım. Bir şekilde hep uyanıyorum."),
    "think.steps": ("you", "Footsteps behind me. My footsteps. I'm standing still.", "Arkamda ayak sesleri. Benim ayak seslerim. Oysa duruyorum."),
    "think.echo_trail": ("you", "It's walking where I walked. Step for step. It's catching up.", "Benim yürüdüğüm yerden yürüyor. Adım adım. Yetişiyor."),
    "think.knock": ("you", "Someone's knocking. Out here, at this hour.", "Biri kapıyı çalıyor. Burada, bu saatte."),
    "think.lantern_far": ("you", "A lantern, far off on the hill. Someone holding it up. Watching me.", "Uzakta, tepede bir fener. Biri havaya kaldırmış. Beni izliyor."),
    "think.mutated": ("you", "It's bigger than last night. Every night I sleep, it grows.", "Dün geceden büyük. Her uyuduğum gece büyüyor."),
    "aw.1": ("awake", "Don't close your eyes. It counts the blinks too.", "Gözlerini kapama. Göz kırpışlarını da sayıyor."),
    "aw.2": ("awake", "Bring me a shard of night. I can brew you a morning.", "Bana bir gece kırığı getir. Sana bir sabah demleyebilirim."),
    "aw.3": ("awake", "The Keeper isn't lying. That's the worst part.", "Bekçi yalan söylemiyor. En kötüsü de bu."),
    "aw.4": ("awake", "Forty days awake. I can hear the vault breathing under us.", "Kırk gündür uyanığım. Altımızda mahzenin nefes aldığını duyuyorum."),
    "aw.trade": ("awake", "Drink it slow. It tastes like the light we lost.", "Yavaş iç. Kaybettiğimiz ışığın tadı var."),
    "aw.knock1": ("awake", "Don't sleep in there. Please. I can hear it counting you.", "Orada uyuma. Lütfen. Seni saydığını duyuyorum."),
    "aw.knock2": ("awake", "Open up... no. No, don't. Just stay awake. Stay awake for me.", "Aç... hayır. Hayır, açma. Sadece uyanık kal. Benim için uyanık kal."),
}

CHOICES = {
    "believe": (["believe", "doubt"], "Do you believe him?", "Ona inanıyor musun?",
                {"believe": ("I believe you.", "Sana inanıyorum."), "doubt": ("You're lying.", "Yalan söylüyorsun.")}),
    "end": (["dawn", "keeper", "sleep"], "The vault is empty. What now?", "Mahzen boş. Şimdi ne olacak?",
            {"dawn": ("Break the seal. Let the dawn in.", "Mührü kır. Şafağı içeri al."),
             "keeper": ("Take the keys. Keep the night.", "Anahtarları al. Geceyi koru."),
             "sleep": ("Go back up. Sleep.", "Yukarı çık. Uyu.")}),
}

SPEAKERS = {"you": ("You", "Sen"), "ilmen": ("Ilmen", "İlmen"), "voice": ("???", "???"), "awake": ("Awake One", "Uyanık")}

OBJ = {
    "explore": ("Look around the empty village.", "Boş köyün etrafına bak."),
    "sleep": ("When night falls, sleep in the last bed with wool (in the chapel).", "Gece olunca yünü duran son yatakta uyu (şapelde)."),
    "camps": ("Find the camps of the Awake and take their journals (%s/3).", "Uyanıkların kamplarını bul, günlüklerini al (%s/3)."),
    "seal": ("Close the Crack Shadows: place a Seal Lantern inside one (%s/%s). Lantern + Night Shard.", "Çatlak Gölgeleri kapat: içine bir Mühür Feneri koy (%s/%s). Fener + Gece Kırığı."),
    "pillar": ("Go to the black pillar.", "Kara sütuna git."),
    "listen": ("Listen to Ilmen. Stay close.", "İlmen'i dinle. Yakınında kal."),
    "survive": ("Survive the night. Do not sleep. Keep the Sleepless in sight.", "Geceyi atlat. Uyuma. Uykusuz'u gözünün önünde tut."),
    "wait_night": ("Ilmen said to live through tonight. Wait for dark. Do not sleep.", "İlmen bu geceyi atlatmamı söyledi. Karanlığı bekle. Uyuma."),
    "return": ("Dawn. Return to Ilmen at the pillar.", "Şafak. Sütundaki İlmen'e dön."),
    "vault": ("Open the door at the foot of the pillar with the Vault Key.", "Sütunun dibindeki kapıyı Mahzen Anahtarı ile aç."),
    "descend": ("Go down the stairs into the vault.", "Merdivenlerden mahzene in."),
    "waves": ("Live through every owed night. Nights left: %s", "Borçlu olduğun her geceyi yaşa. Kalan gece: %s"),
    "lie_down": ("Go back up. Lie down in a bed and sleep.", "Yukarı çık. Bir yatağa uzan ve uyu."),
    "free": ("The story is over. The world is yours.", "Hikâye bitti. Dünya senin."),
    "keeper": ("You are the Keeper now. The night does not end.", "Artık Bekçi sensin. Gece bitmiyor."),
}

JOURNALS = {
    "journal_1": ("Journal of Mira, the weaver", "Dokumacı Mira'nın Günlüğü", [
        ("Day one awake. I took the wool from every bed in the village. Old Bertil cried. Better he cries than sleeps.",
         "Uyanık birinci gün. Köydeki her yatağın yününü söktüm. Yaşlı Bertil ağladı. Uyuyacağına ağlasın, daha iyi."),
        ("Each time one of us slept, the sky was darker the next morning. We said we imagined it. Then the stars came out at noon.",
         "Birimiz her uyuduğunda ertesi sabah gökyüzü daha karanlık oluyordu. Hayal ettiğimizi söyledik. Sonra öğlen vakti yıldızlar çıktı."),
        ("Something under the ground is counting. Every night we skip, it keeps. It has not forgotten a single one.",
         "Toprağın altında bir şey sayıyor. Atladığımız her geceyi saklıyor. Tek birini bile unutmadı."),
    ]),
    "journal_2": ("Journal of Teodor, the miller", "Değirmenci Teodor'un Günlüğü", [
        ("The old ones called them the Sealers. They feared the dark so much they learned to fold a night up and lock it underground.",
         "Eskiler onlara Mühürcüler derdi. Karanlıktan o kadar korkmuşlar ki bir geceyi katlayıp toprağın altına kilitlemeyi öğrenmişler."),
        ("Sleep through a night and it does not pass. It is stored. They built a vault for the nights, and a Keeper for the vault.",
         "Bir geceyi uyuyarak geçirirsen o gece geçmez. Saklanır. Geceler için bir mahzen, mahzen için de bir Bekçi yapmışlar."),
        ("But a stored night is not gone. It is owed. And every debt comes due.",
         "Ama saklanan gece yok olmaz. Borç olur. Ve her borcun vadesi gelir."),
    ]),
    "journal_3": ("Journal with no name", "İsimsiz Günlük", [
        ("The vault is full and it leaks. Pieces of night come up through the ground at midday. Torches die in them. Sound dies in them.",
         "Mahzen doldu ve sızdırıyor. Öğlen vakti topraktan gece parçaları çıkıyor. İçlerinde meşaleler ölüyor. Ses ölüyor."),
        ("I found my own house inside one. My house, faded, and me standing guard at the door. It did not know me.",
         "Birinin içinde kendi evimi buldum. Solmuş evim ve kapısında nöbet tutan ben. Beni tanımadı."),
        ("A lantern with night stone in it closes a crack for a while. Go to the pillar. The Keeper is still there. Don't let him lie to you. Don't let him tell you the truth either.",
         "İçinde gece taşı olan bir fener bir çatlağı bir süreliğine kapatır. Sütuna git. Bekçi hâlâ orada. Sana yalan söylemesine izin verme. Doğruyu söylemesine de."),
    ]),
    "tablet_1": ("Sealer Tablet: Mercy", "Mühürcü Tableti: Merhamet", [
        ("WE SEALED THE FIRST NIGHT AND SLEPT WITHOUT DREAMS. WE CALLED IT MERCY.", "İLK GECEYİ MÜHÜRLEDİK VE RÜYASIZ UYUDUK. BUNA MERHAMET DEDİK."),
    ]),
    "tablet_2": ("Sealer Tablet: Weight", "Mühürcü Tableti: Ağırlık", [
        ("THE NIGHTS ARE NOT EMPTY. WHAT WE DID NOT FACE IN THEM WAITS IN THE VAULT.", "GECELER BOŞ DEĞİL. ONLARDA YÜZLEŞMEDİĞİMİZ ŞEY MAHZENDE BEKLİYOR."),
    ]),
    "tablet_3": ("Sealer Tablet: Payment", "Mühürcü Tableti: Ödeme", [
        ("ONLY ONE WHO LIVES EVERY OWED NIGHT AWAKE CAN EMPTY THE VAULT. NONE OF US COULD.", "MAHZENİ ANCAK BORÇLU OLDUĞU HER GECEYİ UYANIK YAŞAYAN BOŞALTABİLİR. HİÇBİRİMİZ YAPAMADIK."),
    ]),
}

ENDINGS = {
    "dawn": ("Dawn", "Şafak", [
        ("The seal broke at first light, and the vault breathed out every night it had kept.", "Mühür ilk ışıkla kırıldı ve mahzen sakladığı bütün geceleri dışarı verdi."),
        ("Ilmen was dust before the sun reached his mask.", "Güneş maskesine ulaşmadan İlmen toz olmuştu."),
        ("The sky is only the sky now. The stars wait for the dark again.", "Gökyüzü artık yalnızca gökyüzü. Yıldızlar yine karanlığı bekliyor."),
        ("And a bed is only a bed. You sleep, and nothing counts.", "Ve yatak yalnızca bir yatak. Uyuyorsun ve hiçbir şey saymıyor."),
    ]),
    "keeper": ("The New Keeper", "Yeni Bekçi", [
        ("You took the keys from his hands, and he smiled, and was gone.", "Anahtarları ellerinden aldın; gülümsedi ve gitti."),
        ("The sun has not risen since. It never will.", "O günden beri güneş doğmadı. Hiç doğmayacak."),
        ("You do not sleep. You do not die. You keep the door.", "Uyumuyorsun. Ölmüyorsun. Kapıyı bekliyorsun."),
        ("Somewhere, someone new is reading the writing on a wall.", "Bir yerlerde yeni biri duvardaki yazıyı okuyor."),
    ]),
    "sleep": ("The Long Sleep", "Uzun Uyku", [
        ("You ran from the vault and lay down in the last bed with wool.", "Mahzenden kaçtın ve yünü olan son yatağa uzandın."),
        ("It was the softest sleep you have ever had.", "Bu, hayatındaki en yumuşak uykuydu."),
        ("You woke in a village you had never seen. Every bed was stripped.", "Hiç görmediğin bir köyde uyandın. Bütün yataklar sökülmüştü."),
        ("On the wall, in red: DON'T SLEEP. IT COUNTS.", "Duvarda, kırmızıyla: UYUMA. SAYIYOR."),
    ]),
}

PLAIN = {
    # blocks and items
    "block.nightdebt.night_stone": ("Night Stone", "Gece Taşı"),
    "block.nightdebt.extinguished_bed": ("Extinguished Bed", "Sönmüş Yatak"),
    "block.nightdebt.seal_lantern": ("Seal Lantern", "Mühür Feneri"),
    "block.nightdebt.dead_torch": ("Dead Torch", "Ölü Meşale"),
    "block.nightdebt.dead_wall_torch": ("Dead Torch", "Ölü Meşale"),
    "block.nightdebt.vault_door": ("Vault Door", "Mahzen Kapısı"),
    "item.nightdebt.night_shard": ("Night Shard", "Gece Kırığı"),
    "item.nightdebt.dawn_tincture": ("Dawn Tincture", "Şafak Tentürü"),
    "item.nightdebt.vault_key": ("Vault Key", "Mahzen Anahtarı"),
    "item.nightdebt.nameless_journal": ("Nameless Journal", "İsimsiz Defter"),
    "item.nightdebt.journal_1": ("Mira's Journal", "Mira'nın Günlüğü"),
    "item.nightdebt.journal_2": ("Teodor's Journal", "Teodor'un Günlüğü"),
    "item.nightdebt.journal_3": ("Journal with No Name", "Adsız Günlük"),
    "item.nightdebt.tablet_1": ("Sealer Tablet", "Mühürcü Tableti"),
    "item.nightdebt.tablet_2": ("Sealer Tablet", "Mühürcü Tableti"),
    "item.nightdebt.tablet_3": ("Sealer Tablet", "Mühürcü Tableti"),
    "tip.nightdebt.read": ("Right-click to read", "Okumak için sağ tıkla"),
    "tip.nightdebt.tincture": ("Lowers your Night Debt by 1 and wakes you up", "Gece Borcunu 1 azaltır ve seni uyandırır"),
    "tip.nightdebt.lantern": ("Place inside a Crack Shadow to close it. The Sleepless will not come near.", "Bir Çatlak Gölgenin içine koy, kapansın. Uykusuz yanına yaklaşmaz."),
    "tip.nightdebt.key": ("Opens the door at the foot of the black pillar. Right-click the door.", "Kara sütunun dibindeki kapıyı açar. Kapıya sağ tıkla."),
    "itemGroup.nightdebt.main": ("Night Debt", "Gece Borcu"),
    "entity.nightdebt.sleepless": ("The Sleepless", "Uykusuz"),
    "entity.nightdebt.ilmen": ("Ilmen", "İlmen"),
    "entity.nightdebt.echo": ("Echo", "Yankı"),
    "entity.nightdebt.awake_villager": ("Awake Villager", "Uyanık Köylü"),
    "entity.nightdebt.crack": ("Crack Shadow", "Çatlak Gölge"),
    "entity.nightdebt.actor": ("You", "Sen"),
    # the wall
    "wall.nightdebt.count": ("DON'T SLEEP. IT COUNTS.", "UYUMA. SAYIYOR."),
    "wall.nightdebt.note": ("They come back when you sleep. The Awake are camped outside. Read what they wrote.", "Uyuyunca geri geliyorlar. Uyanıklar köyün dışında kamp kurdu. Yazdıklarını oku."),
    # hud
    "hud.nightdebt.objective": ("Objective", "Görev"),
    "hud.nightdebt.skip": ("Hold SPACE to skip", "Geçmek için BOŞLUK'a basılı tut"),
    "hud.nightdebt.choose": ("Choose", "Seç"),
    "hud.nightdebt.debt": ("Night Debt", "Gece Borcu"),
    "hud.nightdebt.wake": ("Wakefulness", "Uyanıklık"),
    "hud.nightdebt.dawn": ("Dawn in %s", "Şafağa %s"),
    "hud.nightdebt.page": ("Page %s of %s", "Sayfa %s / %s"),
    "hud.nightdebt.close": ("Click or ESC to close", "Kapatmak için tıkla ya da ESC"),
    "hud.nightdebt.night_n": ("Night %s of %s", "Gece %s / %s"),
    "hud.nightdebt.night_sub": ("Stay awake.", "Uyanık kal."),
    "hud.nightdebt.paid": ("Paid.", "Ödendi."),
    "hud.nightdebt.nosleep": ("You can't sleep. Something is waiting for your eyes to close.", "Uyuyamazsın. Bir şey gözlerinin kapanmasını bekliyor."),
    "hud.nightdebt.cold_bed": ("Cold. Someone took the wool.", "Soğuk. Biri yününü almış."),
    "hud.nightdebt.locked": ("Locked. It needs a key.", "Kilitli. Bir anahtar lazım."),
    "hud.nightdebt.preparing": ("The Hollow is waking up...", "Oyuk uyanıyor..."),
    "hud.nightdebt.debtup": ("NIGHT DEBT %s -> %s", "GECE BORCU %s -> %s"),
    "hud.nightdebt.card_close": ("(this closes by itself)", "(kendiliğinden kapanır)"),
    "entity.nightdebt.sleepwalker": ("Sleepwalker", "Uyurgezer"),
    "hud.nightdebt.talk": ("Ilmen is talking. Stay close.", "İlmen konuşuyor. Yakınında kal."),
    "hud.nightdebt.act": ("Act %s", "Bölüm %s"),
    "act.nightdebt.0": ("Prologue", "Önsöz"),
    "act.nightdebt.1": ("Broken Beds", "Kırık Yataklar"),
    "act.nightdebt.2": ("Night Leak", "Gece Sızıntısı"),
    "act.nightdebt.3": ("The Keeper", "Bekçi"),
    "act.nightdebt.4": ("Sleepless", "Uykusuz"),
    "act.nightdebt.5": ("Paying the Debt", "Borcu Ödemek"),
    "nameless.nightdebt.page": ("Night %s.", "Gece %s."),
    "nameless.nightdebt.slept": ("I slept.", "Uyudum."),
    "nameless.nightdebt.last": ("Who is writing this?", "Bunu kim yazıyor?"),
    "nameless.nightdebt.empty": ("The pages are blank. For now.", "Sayfalar boş. Şimdilik."),
    # endings
    "ending.nightdebt.label": ("Ending %s of %s", "Son %s / %s"),
    "ending.nightdebt.skip": ("ESC", "ESC"),
    # menu
    "menu.nightdebt.title": ("NIGHT DEBT", "GECE BORCU"),
    "menu.nightdebt.start": ("Wake Up", "Uyan"),
    "menu.nightdebt.multiplayer": ("Other Sleepers", "Diğer Uyuyanlar"),
    "menu.nightdebt.settings": ("Settings", "Ayarlar"),
    "menu.nightdebt.quit": ("Sleep", "Uyu"),
    "menu.nightdebt.by": ("by Kyvix Photo Editor", "by Kyvix Photo Editor"),
    "menu.nightdebt.tagline": ("Every night you sleep, something keeps.", "Uyuduğun her geceyi bir şey saklıyor."),
    "menu.nightdebt.splash": ("Don't sleep. It counts.", "Uyuma. Sayıyor."),
    # sounds (subtitles)
    "sub.nightdebt.knock": ("Someone knocks", "Biri kapıyı çalıyor"),
    "sub.nightdebt.creak": ("A bed creaks far away", "Uzakta bir yatak gıcırdıyor"),
    "sub.nightdebt.whisper": ("Something whispers", "Bir şey fısıldıyor"),
    "sub.nightdebt.sleepless": ("The Sleepless moves", "Uykusuz kıpırdıyor"),
}


# ------------------------------------------------------------------ explanation cards: (title, line1, line2, line3), en and tr
CARDS = {
    "start": (("NIGHT DEBT", "Every night you sleep through is not gone. It is kept, under this world.",
               "Each one adds to the NIGHT DEBT (top right): the sky darkens, the things of the night grow, and so do you.",
               "Read the objective at the top left. The marker at the top of the screen shows the way."),
              ("GECE BORCU", "Uyuyarak geçirdiğin her gece yok olmaz. Bu dünyanın altında saklanır.",
               "Her biri GECE BORCU'na eklenir (sağ üst): gökyüzü kararır, gecenin yaratıkları büyür, sen de değişirsin.",
               "Sol üstteki görevi oku. Ekranın üstündeki işaret yolu gösterir.")),
    "debt": (("THE FIRST NIGHT IS OWED", "You slept, and the Night Debt went up to 1. Look: the light is thinner.",
              "Sleeping is the only way to rest (the Wakefulness bar), but every sleep costs a night.",
              "Too long awake and you will see things, then pass out where you stand. That counts too."),
             ("İLK GECE BORÇ YAZILDI", "Uyudun ve Gece Borcu 1 oldu. Bak: ışık incelmiş.",
              "Dinlenmenin tek yolu uyumak (Uyanıklık çubuğu), ama her uyku bir geceye mal olur.",
              "Çok uzun uyanık kalırsan hayal görürsün, sonra olduğun yerde bayılırsın. O da sayılır.")),
    "mutation": (("YOU ARE CHANGING", "Your hands have started to shake. Look at your arms.",
                  "The more nights you owe, the paler you get, the redder your eyes, the more the sun weakens you.",
                  "The Awake can brew a Dawn Tincture from a night shard: it pays back one night."),
                 ("DEĞİŞİYORSUN", "Ellerin titremeye başladı. Kollarına bak.",
                  "Ne kadar çok gece borçlanırsan o kadar solarsın, gözlerin kızarır, güneş seni o kadar zayıflatır.",
                  "Uyanıklar bir gece kırığından Şafak Tentürü yapar: bir geceyi geri öder.")),
    "act1": (("ACT 1: BROKEN BEDS", "Some people here refused to sleep. They are camped outside the village.",
              "Find their three camps (follow the marker) and take the journal from each chest.",
              "Talk to the Awake (right-click). Read the journals (right-click)."),
             ("1. BÖLÜM: KIRIK YATAKLAR", "Buradaki bazı insanlar uyumayı reddetti. Köyün dışında kamp kurdular.",
              "Üç kamplarını bul (işareti takip et) ve her sandıktaki günlüğü al.",
              "Uyanıklarla konuş (sağ tık). Günlükleri oku (sağ tık).")),
    "act2": (("ACT 2: NIGHT LEAK", "The vault under the world is full, and pieces of night leak out: Crack Shadows.",
              "Inside one, light and sound die. Close it: craft a Seal Lantern (lantern + night shard)",
              "and place it inside the crack. The camps' chests have lanterns and shards."),
             ("2. BÖLÜM: GECE SIZINTISI", "Dünyanın altındaki mahzen dolu, gece parçaları dışarı sızıyor: Çatlak Gölgeler.",
              "İçlerinde ışık ve ses ölür. Kapatmak için Mühür Feneri yap (fener + gece kırığı)",
              "ve çatlağın içine koy. Kampların sandıklarında fener ve kırık var.")),
    "act3": (("ACT 3: THE KEEPER", "Every crack leaned toward the black pillar. Someone is waiting at its foot.",
              "Walk up to him and listen. You can move while he talks; do not wander off.", ""),
             ("3. BÖLÜM: BEKÇİ", "Her çatlak kara sütuna doğru eğiliyordu. Dibinde biri bekliyor.",
              "Yanına git ve dinle. O konuşurken hareket edebilirsin; uzaklaşma.", "")),
    "act4": (("ACT 4: SLEEPLESS", "Tonight the Sleepless hunts you. It only moves when no one is looking at it.",
              "Keep it in sight. Seal Lanterns keep it away. Do not try to sleep.",
              "Live until dawn, then go back to Ilmen."),
             ("4. BÖLÜM: UYKUSUZ", "Bu gece Uykusuz seni avlıyor. Sadece kimse ona bakmazken hareket eder.",
              "Gözünü ondan ayırma. Mühür Fenerleri onu uzak tutar. Uyumaya çalışma.",
              "Şafağa kadar yaşa, sonra İlmen'e dön.")),
    "act5": (("ACT 5: PAYING THE DEBT", "Under the pillar is the Night Vault. Go down the stairs.",
              "Down there you live every night you owe, one after another. Each night: things come up the rows.",
              "Survive every one. The four lanterns in the middle keep the Sleepless away."),
             ("5. BÖLÜM: BORCU ÖDEMEK", "Sütunun altında Gece Mahzeni var. Merdivenlerden in.",
              "Aşağıda borçlu olduğun her geceyi birbiri ardına yaşarsın. Her gece sıraların arasından bir şeyler çıkar.",
              "Hepsinden sağ çık. Ortadaki dört fener Uykusuz'u uzak tutar.")),
    "sleepwalker": (("SLEEPWALKERS", "Their eyes are sewn shut. They find you by sound.",
                     "Running is loud. Crouch (Shift) and they walk right past you.", "The sun ends them."),
                    ("UYURGEZERLER", "Gözleri dikili. Seni sesinden bulurlar.",
                     "Koşmak gürültülüdür. Eğil (Shift) ve yanından geçip gitsinler.", "Güneş onları bitirir.")),
    "sleepless": (("THE SLEEPLESS", "It cannot be hurt. It moves only while nobody looks at it.",
                   "Every time you look back it is closer, in a new pose. Do not turn your back for long.",
                   "Carry or place a Seal Lantern: it will not come into the light."),
                  ("UYKUSUZ", "Ona zarar verilemez. Sadece kimse bakmazken hareket eder.",
                   "Her dönüp baktığında biraz daha yakındır, başka bir pozda. Sırtını uzun süre dönme.",
                   "Elinde ya da yerde bir Mühür Feneri tut: ışığa girmez.")),
    "watched": (("YOU ARE BEING WATCHED", "Something stood far off and watched you.",
                 "It will be there again, at the edge of your eye. It always is.", ""),
                ("İZLENİYORSUN", "Uzakta bir şey durup seni izledi.",
                 "Yine orada olacak, gözünün ucunda. Hep orada.", "")),
}

DEBTUP = {
    1: ("The light is thinner. Bed creaks in the distance.", "Işık inceldi. Uzaklarda yatak gıcırtıları."),
    2: ("Stars at noon. Your hands shake. More sleepwalkers.", "Öğlen vakti yıldızlar. Ellerin titriyor. Daha çok uyurgezer."),
    3: ("Your eyes stop closing and the sun burns them. The Sleepless grows.", "Gözlerin kapanmıyor ve güneş onları yakıyor. Uykusuz büyüyor."),
    4: ("The sun slows you. Echoes walk your trail. The fog comes closer.", "Güneş seni yavaşlatıyor. Yankılar izini sürüyor. Sis yaklaşıyor."),
    5: ("You are more theirs than yours now.", "Artık kendinden çok onlarınsın."),
}

TICKS = lambda en, tr: int(34 + max(len(en), len(tr)) * 1.55)


def main():
    en, tr = {}, {}
    for k, (sp, e, t) in LINES.items():
        en[f"line.nightdebt.{k}"] = e
        tr[f"line.nightdebt.{k}"] = t
    for k, (e, t) in SPEAKERS.items():
        en[f"speaker.nightdebt.{k}"] = e
        tr[f"speaker.nightdebt.{k}"] = t
    for k, (opts, qe, qt, labels) in CHOICES.items():
        en[f"choiceq.nightdebt.{k}"] = qe
        tr[f"choiceq.nightdebt.{k}"] = qt
        for o, (e, t) in labels.items():
            en[f"choice.nightdebt.{k}.{o}"] = e
            tr[f"choice.nightdebt.{k}.{o}"] = t
    for k, (e, t) in OBJ.items():
        en[f"obj.nightdebt.{k}"] = e
        tr[f"obj.nightdebt.{k}"] = t
    for k, (te, tt, pages) in JOURNALS.items():
        en[f"journal.nightdebt.{k}.title"] = te
        tr[f"journal.nightdebt.{k}.title"] = tt
        en[f"journal.nightdebt.{k}.pages"] = str(len(pages))
        tr[f"journal.nightdebt.{k}.pages"] = str(len(pages))
        for i, (e, t) in enumerate(pages):
            en[f"journal.nightdebt.{k}.{i}"] = e
            tr[f"journal.nightdebt.{k}.{i}"] = t
    for k, (te, tt, ls) in ENDINGS.items():
        en[f"ending.nightdebt.{k}.title"] = te
        tr[f"ending.nightdebt.{k}.title"] = tt
        for i, (e, t) in enumerate(ls):
            en[f"ending.nightdebt.{k}.{i}"] = e
            tr[f"ending.nightdebt.{k}.{i}"] = t
    for k, (e, t) in CARDS.items():
        for lang, src in ((en, e), (tr, t)):
            lang[f"card.nightdebt.{k}.title"] = src[0]
            for i, line in enumerate(src[1:]):
                lang[f"card.nightdebt.{k}.{i + 1}"] = line
    for k, (e, t) in DEBTUP.items():
        en[f"debtup.nightdebt.{k}"] = e
        tr[f"debtup.nightdebt.{k}"] = t
    for k, (e, t) in PLAIN.items():
        en[k] = e
        tr[k] = t
    os.makedirs(LANG, exist_ok=True)
    json.dump(en, open(os.path.join(LANG, "en_us.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    json.dump(tr, open(os.path.join(LANG, "tr_tr.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)

    j = ["package com.krolasyon.nightdebt.story;", "", "import java.util.HashMap;", "import java.util.Map;", "",
         "/** Generated by tools/story_text.py: every spoken line, who says it and how long it stays up (ticks); the choices. */",
         "public final class Lines {", "    public record Line(String key, String speaker, int ticks) {}", "",
         "    public static final Map<String, Line> ALL = new HashMap<>();",
         "    public static final Map<String, String[]> CHOICES = Map.ofEntries("]
    j.append(",\n".join(f'            Map.entry("{k}", new String[]{{{", ".join(chr(34) + o + chr(34) for o in v[0])}}})' for k, v in CHOICES.items()) + ");")
    j += ["", "    private static void e(String k, String s, int t) { ALL.put(k, new Line(k, s, t)); }", "", "    static {"]
    for k, (sp, e, t) in LINES.items():
        j.append(f'        e("{k}", "{sp}", {TICKS(e, t)});')
    j += ["    }", "", "    public static int ticks(String key) { Line l = ALL.get(key); return l == null ? 60 : l.ticks(); }", "",
          "    private Lines() {}", "}", ""]
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    open(JAVA, "w").write("\n".join(j))
    print(len(en), "keys,", len(LINES), "lines")


if __name__ == "__main__":
    main()
