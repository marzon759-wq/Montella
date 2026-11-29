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
    # prologue: the empty village
    "pro.1": ("you", "Hello? ...Is anyone here?", "Merhaba? ...Kimse yok mu?"),
    "pro.2": ("you", "Doors open. Fires out. And the beds... someone tore the wool off every single bed.", "Kapılar açık. Ocaklar sönmüş. Ve yataklar... biri her yatağın yününü tek tek sökmüş."),
    "pro.3": ("you", "As if they were afraid of sleeping.", "Sanki uyumaktan korkmuşlar."),
    "pro.4": ("you", "That was not there a second ago.", "Bu bir saniye önce orada değildi."),
    "pro.5": ("you", "\"Don't sleep. It counts.\" ...Counts what?", "\"Uyuma. Sayıyor.\" ...Neyi sayıyor?"),
    # the first morning: the pillar
    "pil.1": ("you", "Morning. But the light is wrong. Thinner. Like it was used before.", "Sabah oldu. Ama ışık yanlış. İncelmiş. Sanki daha önce kullanılmış gibi."),
    "pil.2": ("you", "What... is that?", "O da... ne?"),
    "pil.3": ("voice", "One.", "Bir."),
    "pil.4": ("you", "Someone said that. Right behind me.", "Biri bunu söyledi. Tam arkamda."),
    # act 1
    "think.camps": ("you", "There was a note by the bed. The ones who stayed awake made camps outside the village.", "Yatağın yanında bir not vardı. Uyanık kalanlar köyün dışında kamp kurmuş."),
    "think.camp": ("you", "A camp. Someone lived here and never closed their eyes.", "Bir kamp. Biri burada yaşamış ve gözünü hiç kapamamış."),
    "think.journal": ("you", "A journal. Right-click it to read.", "Bir günlük. Okumak için sağ tıkla."),
    # the Sealers
    "sea.1": ("you", "Sealers. People so afraid of the dark they locked the night away under the ground.", "Mühürcüler. Karanlıktan öyle korkmuşlar ki geceyi toprağın altına kilitlemişler."),
    "sea.2": ("you", "And every night someone sleeps through goes down there too.", "Ve biri her uyuduğunda, o gece de oraya iniyor."),
    "sea.3": ("you", "If it is full... the cracks. They said the cracks come for the light first.", "Eğer doluysa... çatlaklar. Çatlakların önce ışığa geldiğini yazmışlardı."),
    # act 2
    "cr.1": ("you", "It's the middle of the day... and there is a piece of night standing in the field.", "Günün ortası... ve tarlanın ortasında bir parça gece duruyor."),
    "cr.2": ("you", "The torches in there went out. I can't hear my own steps inside it.", "İçindeki meşaleler sönmüş. İçinde kendi adımlarımı bile duyamıyorum."),
    "cr.3": ("you", "A lantern with night stone in it. That is what the journal said would close it.", "İçinde gece taşı olan bir fener. Günlük bunun kapatacağını yazıyordu."),
    "think.house": ("you", "That's... my house. I built that. Why is it in here?", "Bu... benim evim. Onu ben yaptım. Neden burada?"),
    "think.echo": ("you", "It has my shape. It is guarding my door. From me.", "Benim şeklimde. Kapımı koruyor. Benden."),
    "think.sealed": ("you", "It's closing. For now.", "Kapanıyor. Şimdilik."),
    "think.lean": ("you", "Every crack leaned the same way. Toward the pillar.", "Her çatlak aynı yöne eğiliyordu. Sütuna doğru."),
    "think.lantern": ("you", "I need a Seal Lantern: a lantern and a night shard. Night stone breaks into shards.", "Bir Mühür Feneri lazım: bir fener ve bir gece kırığı. Gece taşı kırılınca kırık düşüyor."),
    # act 3: the Keeper
    "kp.1": ("ilmen", "You came walking this time. Usually you come running.", "Bu sefer yürüyerek geldin. Genelde koşarak gelirsin."),
    "kp.2": ("you", "Who are you?", "Sen kimsin?"),
    "kp.3": ("ilmen", "Ilmen. The last of the Sealers. I keep the door, because I cannot die.", "İlmen. Mühürcülerin sonuncusu. Kapıyı ben beklerim, çünkü ölemem."),
    "kp.4": ("ilmen", "You read their journals. You think the village owes this debt.", "Günlüklerini okudun. Bu borcu köyün ödemesi gerektiğini sanıyorsun."),
    "kp.5": ("ilmen", "Most of the nights down there are yours, wanderer.", "Aşağıdaki gecelerin çoğu senin, yolcu."),
    "kp.6": ("you", "That's impossible. I only just got here.", "Bu imkânsız. Daha yeni geldim."),
    "kp.7": ("ilmen", "You always only just got here. A new world, a new morning, the same writing on the wall.", "Sen hep daha yeni gelmişsindir. Yeni bir dünya, yeni bir sabah, duvarda aynı yazı."),
    "kp.8": ("ilmen", "You sleep, the world ends, you wake in another and forget. The vault does not forget.", "Uyursun, dünya biter, bir başkasında uyanır ve unutursun. Mahzen unutmaz."),
    "kp.9": ("ilmen", "And the thing that grew out of all those nights has noticed you.", "Ve o gecelerin hepsinden doğan şey seni fark etti."),
    "kp.10": ("ilmen", "The Sleepless. It has no eyelids. It only moves when you are not looking.", "Uykusuz. Göz kapakları yok. Sadece sen bakmazken hareket eder."),
    "kp.11": ("ilmen", "Tonight, do not sleep. Do not look away. If you see the dawn, come back to me.", "Bu gece uyuma. Gözünü ondan ayırma. Şafağı görürsen bana geri dön."),
    "kp.believe": ("you", "...I've heard your voice before. In a dream I don't remember.", "...Sesini daha önce duydum. Hatırlamadığım bir rüyada."),
    "kp.doubt": ("you", "You're lying. ...Then why do I know the way to this door?", "Yalan söylüyorsun. ...O zaman bu kapının yolunu neden biliyorum?"),
    # act 4: the Sleepless
    "sl.1": ("you", "Something is standing at the tree line. It wasn't there when I blinked.", "Ağaçların dibinde bir şey duruyor. Göz kırptığımda orada değildi."),
    "sl.2": ("you", "Don't look away. Don't look away. Don't look away.", "Gözünü ayırma. Gözünü ayırma. Gözünü ayırma."),
    "bh.1": ("voice", "Not tonight.", "Bu gece değil."),
    "bh.2": ("you", "It was standing over me. It was waiting for my eyes to close.", "Başımda dikiliyordu. Gözlerimin kapanmasını bekliyordu."),
    "think.dawn": ("you", "Light. I lived. I have to get back to the pillar.", "Işık. Yaşadım. Sütuna geri dönmeliyim."),
    # the key
    "key.1": ("ilmen", "You lived. It has been a long, long time since you lived.", "Yaşadın. Yaşamayalı çok, çok uzun zaman oldu."),
    "key.2": ("ilmen", "Take the key. Down there you must live every night you owe, one after the other, awake.", "Anahtarı al. Aşağıda borçlu olduğun her geceyi, birbiri ardına, uyanık yaşamalısın."),
    "key.3": ("ilmen", "However many there are, each one will try to put you to sleep for good.", "Kaç tane olursa olsun, her biri seni sonsuza dek uyutmaya çalışacak."),
    "key.4": ("you", "And if I pay them all?", "Ya hepsini ödersem?"),
    "key.5": ("ilmen", "Then the door is yours to decide. I am tired, wanderer. So very tired.", "O zaman kapının kararı senin. Yoruldum yolcu. Çok yoruldum."),
    # act 5: the vault
    "va.1": ("you", "Beds. Empty beds, all the way down into the dark.", "Yataklar. Karanlığın dibine kadar boş yataklar."),
    "va.2": ("ilmen", "Each one a night you never saw. Stand by the lantern. They are coming.", "Her biri senin hiç görmediğin bir gece. Fenerin yanında dur. Geliyorlar."),
    "think.wave": ("you", "Another night. Stay awake. Stay awake.", "Bir gece daha. Uyanık kal. Uyanık kal."),
    "fin.1": ("ilmen", "It is done. The vault is empty, for the first time since the first night.", "Bitti. Mahzen boş, ilk geceden beri ilk kez."),
    "fin.2": ("ilmen", "Now choose. Break the seal and let the dawn in, and I die with it.", "Şimdi seç. Mührü kır ve şafağı içeri al; ben de onunla ölürüm."),
    "fin.3": ("ilmen", "Take my keys and keep the dark: you will never die, and never sleep.", "Anahtarlarımı al ve karanlığı koru: hiç ölmezsin, hiç uyumazsın."),
    "fin.4": ("ilmen", "Or go back up and sleep. As you always do.", "Ya da yukarı çık ve uyu. Her zaman yaptığın gibi."),
    # endings
    "dw.1": ("ilmen", "Ah... it is warm. I had forgotten what warm was.", "Ah... sıcak. Sıcağın ne olduğunu unutmuştum."),
    "dw.2": ("you", "Sleep well, Ilmen. You've earned it. We both have.", "İyi uykular İlmen. Bunu hak ettin. İkimiz de ettik."),
    "ke.1": ("you", "Give me the keys.", "Anahtarları ver."),
    "ke.2": ("ilmen", "Thank you... Keeper.", "Teşekkür ederim... Bekçi."),
    "ke.3": ("voice", "The night is yours now. All of it.", "Gece artık senin. Hepsi."),
    "ls.1": ("you", "Just one night. Just one more night and I'll stop.", "Sadece bir gece. Bir gece daha, sonra bırakacağım."),
    "ls.2": ("voice", "One.", "Bir."),
    # atmosphere
    "think.stars": ("you", "Stars. At noon.", "Yıldızlar. Öğlen vakti."),
    "think.creak": ("you", "A bed creaked. There is no one for miles.", "Bir yatak gıcırdadı. Kilometrelerce kimse yok."),
    "think.nameless": ("you", "There's a journal in my pack I never picked up. It has no name on it.", "Çantamda hiç almadığım bir günlük var. Üzerinde isim yok."),
    "think.tired": ("you", "My eyes burn. I'm starting to hear things that aren't there.", "Gözlerim yanıyor. Orada olmayan şeyler duymaya başladım."),
    "think.passout": ("you", "I... can't... keep them open...", "Açık... tutamıyorum... onları..."),
    "think.debt": ("voice", "Again.", "Yine."),
    "think.died": ("you", "I woke up. Somehow I always wake up.", "Uyandım. Bir şekilde hep uyanıyorum."),
    "aw.1": ("awake", "Don't close your eyes. It counts the blinks too.", "Gözlerini kapama. Göz kırpışlarını da sayıyor."),
    "aw.2": ("awake", "Bring me a shard of night. I can brew you a morning.", "Bana bir gece kırığı getir. Sana bir sabah demleyebilirim."),
    "aw.3": ("awake", "The Keeper isn't lying. That's the worst part.", "Bekçi yalan söylemiyor. En kötüsü de bu."),
    "aw.4": ("awake", "Forty days awake. I can hear the vault breathing under us.", "Kırk gündür uyanığım. Altımızda mahzenin nefes aldığını duyuyorum."),
    "aw.trade": ("awake", "Drink it slow. It tastes like the light we lost.", "Yavaş iç. Kaybettiğimiz ışığın tadı var."),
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
    "explore": ("Search the empty village. One bed still has its wool.", "Boş köyü ara. Bir yatağın yünü hâlâ duruyor."),
    "sleep": ("Night is falling. Sleep in the last bed.", "Gece çöküyor. Son yatakta uyu."),
    "camps": ("Find the camps of the Awake and take their journals (%s/3).", "Uyanıkların kamplarını bul, günlüklerini al (%s/3)."),
    "seal": ("Close the Crack Shadows: place a Seal Lantern inside one (%s/3). Lantern + Night Shard.", "Çatlak Gölgeleri kapat: içine bir Mühür Feneri koy (%s/3). Fener + Gece Kırığı."),
    "pillar": ("Go to the black pillar.", "Kara sütuna git."),
    "survive": ("Survive the night. Do not sleep. Keep the Sleepless in sight.", "Geceyi atlat. Uyuma. Uykusuz'u gözünün önünde tut."),
    "wait_night": ("Ilmen said to live through tonight. Wait for dark. Do not sleep.", "İlmen bu geceyi atlatmamı söyledi. Karanlığı bekle. Uyuma."),
    "return": ("Dawn. Return to Ilmen at the pillar.", "Şafak. Sütundaki İlmen'e dön."),
    "vault": ("Enter the door at the foot of the pillar.", "Sütunun dibindeki kapıdan gir."),
    "waves": ("Live through every owed night. Nights left: %s", "Borçlu olduğun her geceyi yaşa. Kalan gece: %s"),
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
    "tip.nightdebt.key": ("Opens the door at the foot of the black pillar", "Kara sütunun dibindeki kapıyı açar"),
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
    "sub.nightdebt.creak": ("A bed creaks far away", "Uzakta bir yatak gıcırdıyor"),
    "sub.nightdebt.whisper": ("Something whispers", "Bir şey fısıldıyor"),
    "sub.nightdebt.sleepless": ("The Sleepless moves", "Uykusuz kıpırdıyor"),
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
