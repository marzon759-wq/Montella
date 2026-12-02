#!/usr/bin/env python3
"""Every word of BLOOD SEA II: THE RED SHORE, in English and Turkish. Writes the two language files and
story/Lines.java (who speaks each line, and how long it stays up)."""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "common", "src", "main")
LANG = os.path.join(ROOT, "resources", "assets", "bloodsea2", "lang")
JAVA = os.path.join(ROOT, "java", "com", "krolasyon", "bloodsea2", "story", "Lines.java")

# ------------------------------------------------------------------ spoken lines: key -> (speaker, en, tr)
LINES = {
    # waking on the beach
    "w.1": ("you", "...Sand. Red sand. The Margaret is lying on her side right there.", "...Kum. Kırmızı kum. Margaret hemen şurada, yan yatmış."),
    "w.2": ("you", "The sea... that isn't water. The whole sea is blood.", "Deniz... bu su değil. Bütün deniz kan."),
    "w.3": ("you", "A radio. Someone's talking on the ship's radio, in the wheelhouse!", "Telsiz. Gemideki telsizde biri konuşuyor, kaptan köşkünde!"),
    "w.join": ("you", "The others are here too. We all washed up together.", "Diğerleri de burada. Hepimiz birlikte karaya vurmuşuz."),
    # Anna, the first time
    "a.1": ("anna", "Hello? Is someone there? Oh God... someone's actually there.", "Alo? Orada biri var mı? Tanrım... gerçekten biri var."),
    "a.2": ("anna", "My name is Anna. I keep the lighthouse on the shore. The real shore. Your ship came through the red storm. They all do, sooner or later.", "Adım Anna. Kıyıdaki deniz fenerine bakıyorum. Gerçek kıyıdaki. Geminiz kızıl fırtınadan geçmiş. Hepsi geçer, er ya da geç."),
    "a.3": ("anna", "Listen to me. You're not in our sea any more. Nothing out there is dead the way it should be.", "Beni dinle. Artık bizim denizimizde değilsiniz. Orada hiçbir şey olması gerektiği gibi ölü değil."),
    "a.4": ("anna", "There are four lighthouses out there, one on each island. All dark. Light all four and their beams will show me where you are. Then I can bring you home.", "Orada dört deniz feneri var, her adada bir tane. Hepsi karanlık. Dördünü de yakarsanız ışıkları bana nerede olduğunuzu gösterir. O zaman sizi eve getirebilirim."),
    "a.5": ("anna", "There's one on your island. The lamps burn oil. The old keepers left cans of it lying about. You need three for each lamp.", "Sizin adanızda da bir tane var. Lambalar yağla yanar. Eski bekçiler ortalıkta yağ bidonları bırakmış. Her lamba için üç tane lazım."),
    "a.6": ("anna", "There are flares in the locker by the radio. Take them. If something comes up out of the blood, light one.", "Telsizin yanındaki dolapta işaret fişekleri var. Alın onları. Kanın içinden bir şey çıkarsa birini yakın."),
    "a.7": ("anna", "And... if someone calls your name out there, don't go. Not even if it's a friend's voice. Especially then.", "Ve... orada biri adınızı seslenirse gitmeyin. Bir arkadaşınızın sesi olsa bile. Özellikle o zaman."),
    # small thoughts
    "t.oil3": ("you", "That's three cans. Now up the lighthouse, to the lamp.", "Üç bidon oldu. Şimdi deniz fenerine çık, lambaya."),
    "t.lamp_cold": ("you", "The lamp is cold and dry. That voice on the ship first... the radio.", "Lamba soğuk ve kupkuru. Önce gemideki o ses... telsiz."),
    "t.marked": ("you", "It saw me. I can feel it. Everything out here knows where I am now.", "Beni gördü. Hissediyorum. Buradaki her şey artık nerede olduğumu biliyor."),
    "t.hair": ("you", "Hair. Black hair, spreading over the blood... toward me.", "Saç. Kara saçlar, kanın üstünde yayılıyor... bana doğru."),
    "t.land": ("you", "Land. She let go. She only takes what's in the blood.", "Kara. Bıraktı. Sadece kanın içindekini alıyor."),
    "t.died": ("you", "I'm back... on the sand. It doesn't let you leave that easily.", "Geri döndüm... kumun üstünde. O kadar kolay bırakmıyor."),
    # Anna, later on the radio
    "r.wake": ("anna", "The lighthouse on your island first. Three cans of oil, then the lamp at the top.", "Önce adanızdaki fener. Üç bidon yağ, sonra en tepedeki lamba."),
    "r.lights0": ("anna", "Three islands left. North, east, west. I'll be listening.", "Üç ada kaldı. Kuzey, doğu, batı. Dinliyor olacağım."),
    "r.lights1": ("anna", "Two lights. I can see two lights! Keep going.", "İki ışık. İki ışık görüyorum! Devam edin."),
    "r.lights2": ("anna", "Three. Only one more. Please be careful.", "Üç. Sadece bir tane kaldı. Lütfen dikkatli olun."),
    "r.lights3": ("anna", "One more lamp. Just one.", "Bir lamba daha. Sadece bir."),
    "r.deep": ("anna", "...south. Where the lights cross. I'm sorry. I'm so sorry.", "...güney. Işıkların kesiştiği yer. Özür dilerim. Çok özür dilerim."),
    "r.static": ("anna", "...", "..."),
    # the first lamp lit
    "l.1": ("anna", "I see it! A light on the water... I can see your light!", "Görüyorum! Suyun üstünde bir ışık... Işığınızı görebiliyorum!"),
    "l.2": ("anna", "Three more. There's a raft on the beach by your ship. Take it.", "Üç tane kaldı. Geminizin yanında, kumsalda bir sal var. Onu alın."),
    "l.3": ("anna", "North is Bone Isle. The ground there is made of the dead. Walk softly. Something there listens.", "Kuzeyde Kemik Ada var. Oranın toprağı ölülerden yapılma. Usulca yürüyün. Orada bir şey dinliyor."),
    "l.4": ("anna", "East, the Hair Reef. Stay out of the blood there. Stay on land. She lives under it.", "Doğuda Saç Resifi. Oradaki kana girmeyin. Karada kalın. O, kanın altında yaşıyor."),
    "l.5": ("anna", "And west, the Eye. When you hear the horn, get under a roof. Don't let the sky see you.", "Batıda da Göz. Boruyu duyduğunuzda bir çatının altına girin. Gökyüzü sizi görmesin."),
    "l.lit1": ("anna", "Two lights! I can see two lights now!", "İki ışık! Artık iki ışık görüyorum!"),
    "l.lit2": ("anna", "Three... three lights. One more. Just one more.", "Üç... üç ışık. Bir tane daha. Sadece bir tane daha."),
    "l.lit3": ("anna", "Three lights.", "Üç ışık."),
    # arriving at an island
    "i.bone": ("anna", "Bone Isle. It's blind, the thing there. But it hears every bone you crack. Crouch, and it can't find you.", "Kemik Ada. Oradaki şey kör. Ama kırdığın her kemiği duyar. Eğil, seni bulamaz."),
    "i.reef": ("anna", "The Reef. Don't stay in the blood. When the hair comes, get to land. Or burn a flare.", "Resif. Kanın içinde kalmayın. Saçlar gelince karaya çıkın. Ya da bir fişek yakın."),
    "i.eye": ("anna", "The Eye. Listen for the horn. When it sounds, get under a roof and stay there.", "Göz. Boruya kulak verin. Çaldığında bir çatının altına girin ve orada kalın."),
    # all four lit: the Deep
    "d.1": ("anna", "All four... wait. The beams. They aren't pointing at me.", "Dördü de... dur. Işıklar. Bana dönük değiller."),
    "d.2": ("anna", "They're bending. They're turning south, over the deep water... and crossing.", "Bükülüyorlar. Güneye dönüyorlar, derin suların üstüne... ve kesişiyorlar."),
    "d.3": ("anna", "Something is there. It's been under you the whole time. It was waiting for the lights.", "Orada bir şey var. Başından beri altınızdaymış. Işıkları bekliyormuş."),
    "d.elias": ("elias", "...Anna? ...Is it morning yet?", "...Anna? ...Sabah oldu mu?"),
    "d.4": ("anna", "That... that was Elias. My husband. The sea took him a year ago.", "Bu... bu Elias'tı. Kocam. Deniz onu bir yıl önce aldı."),
    "d.5": ("anna", "He's down there. Where the beams cross. I know it's him.", "Orada, aşağıda. Işıkların kesiştiği yerde. Onun olduğunu biliyorum."),
    "d.6": ("anna", "Take the lighthouse flame with you. Please. Find him.", "Fenerin alevini yanınıza alın. Lütfen. Onu bulun."),
    # the Leviathan
    "s.1": ("you", "The blood is turning. Round and round, under us...", "Kan dönüyor. Döne döne, altımızda..."),
    "s.2": ("you", "Oh God. Oh God, its mouth...", "Tanrım. Tanrım, ağzı..."),
    # the stomach
    "m.1": ("you", "...We're alive. We're inside it. We're inside the thing.", "...Yaşıyoruz. İçindeyiz. O şeyin içindeyiz."),
    "m.2": ("you", "It's breathing. The walls are breathing. Keep moving.", "Nefes alıyor. Duvarlar nefes alıyor. Yürümeye devam et."),
    "m.wave": ("you", "It's squeezing. Behind us... it's digesting. Run!", "Sıkıyor. Arkamızda... sindiriyor. Koş!"),
    "m.white": ("you", "...Light. White light. A door? In here?", "...Işık. Beyaz bir ışık. Bir kapı mı? Burada mı?"),
    "m.heart": ("you", "Its heart. I can feel it in my teeth.", "Kalbi. Dişlerimde hissediyorum."),
    # Elias
    "e.1": ("elias", "Anna? ...Is it morning yet?", "Anna? ...Sabah oldu mu?"),
    "e.2": ("elias", "I kept the light on for her. Every night. ...Is it morning yet?", "Onun için ışığı açık bıraktım. Her gece. ...Sabah oldu mu?"),
    "e.3": ("elias", "Pip's here. She came back. Sit down. It's warm.", "Pip burada. Geri geldi. Otur. Burası sıcak."),
    "e.4": ("you", "He doesn't look up. The cat on the bed is purring.", "Başını kaldırmıyor. Yataktaki kedi mırlıyor."),
    # what the Blood does
    "b.1": ("you", "The edges of everything are red. And there's a whisper... in my own head.", "Her şeyin kenarı kırmızı. Ve bir fısıltı var... kendi kafamın içinde."),
    "b.2": ("you", "My veins. Look at my arms. It doesn't burn any more. That's worse.", "Damarlarım. Kollarıma bak. Artık yakmıyor. Bu daha kötü."),
    "b.3": ("you", "I can breathe in it. I can hear them coming, before I see them. The sun hurts.", "İçinde nefes alabiliyorum. Onları görmeden geldiklerini duyuyorum. Güneş acıtıyor."),
    "b.4": ("you", "The tide is calling me. Every night. It knows my name.", "Gelgit beni çağırıyor. Her gece. Adımı biliyor."),
    # endings
    "x.shore0": ("you", "Burn. BURN!", "Yan. YAN!"),
    "x.white0": ("elias", "There. Isn't that better? Nobody's afraid here.", "İşte. Daha iyi değil mi? Burada kimse korkmuyor."),
    "x.tide0": ("voice", "Mine.", "Benim."),
    "x.shore_after": ("anna", "...I can see you.", "...Seni görebiliyorum."),
    # the Drowned calling
    "call.friend": ("voice", "Over here! Quick, I found something!", "Buraya! Çabuk, bir şey buldum!"),
    "call.alone": ("voice", "It's me. It's you. Come here.", "Benim. Sen. Buraya gel."),
    # omens (the first game's, kept)
    "omen.bell": ("you", "A bell. Out on the water. There's no ship out there.", "Bir çan. Suyun üstünde. Orada gemi yok."),
    "omen.bell2": ("you", "It stopped. As soon as I started listening.", "Durdu. Dinlemeye başladığım anda."),
    "omen.moan": ("you", "Something under us. Something big, turning over in its sleep.", "Altımızda bir şey var. Büyük bir şey, uykusunda dönüyor."),
    "omen.whisper": ("you", "Someone said my name. Right behind me.", "Biri adımı söyledi. Tam arkamda."),
    "omen.whisper2": ("you", "Nobody. Of course nobody.", "Kimse yok. Tabii ki kimse yok."),
    "omen.rain": ("you", "It's raining. It's raining blood.", "Yağmur yağıyor. Kan yağıyor."),
    "omen.blink": ("you", "The sun. The sun just blinked.", "Güneş. Güneş az önce göz kırptı."),
    "omen.lights": ("you", "Lanterns. A line of lanterns, out on the sea.", "Fenerler. Denizin üstünde bir sıra fener."),
    "omen.ghost": ("you", "A raft. Someone's standing on it, looking at me.", "Bir sal. Üstünde biri duruyor, bana bakıyor."),
    "omen.ghost2": ("you", "He hasn't moved. He's just watching.", "Hiç kımıldamadı. Sadece izliyor."),
    "omen.ghost3": ("you", "Gone. Like he was never there.", "Gitti. Hiç orada olmamış gibi."),
    "omen.watchers": ("you", "On the shore. They're standing on the shore, all of them, looking at me.", "Kıyıda. Kıyıda duruyorlar, hepsi, bana bakıyorlar."),
}

SPEAKERS = {"you": ("You", "Sen"), "anna": ("Anna (radio)", "Anna (telsiz)"), "elias": ("Elias", "Elias"), "voice": ("???", "???")}

# ------------------------------------------------------------------ the cards: title, then up to three lines
CARDS = {
    "lighthouse": (["LIGHT THE LIGHTHOUSES", "Each island has a lighthouse. Each lamp needs 3 cans of lamp oil.",
                    "Oil cans lie on the island; they glint, and the objective says where to look. Right-click one to take it.",
                    "With three, climb the stairs inside the lighthouse and right-click the lamp at the top."],
                   ["DENİZ FENERLERİNİ YAK", "Her adada bir deniz feneri var. Her lamba 3 bidon yağ ister.",
                    "Yağ bidonları adada bir yerlerde; parıldarlar, görev yazısı nereye bakacağını söyler. Almak için sağ tıkla.",
                    "Üç tane olunca fenerin içindeki merdivenden çık ve tepedeki lambaya sağ tıkla."]),
    "flare": (["FLARES", "Right-click to light one. It burns for 15 seconds.",
               "The Tide Mother goes down. The Drowned will not come near it.", "You have very few. Keep them for when you need them."],
              ["İŞARET FİŞEKLERİ", "Yakmak için sağ tıkla. 15 saniye yanar.",
               "Gelgit Ana dibe çekilir. Boğulmuşlar yanına yaklaşamaz.", "Çok azın var. Gerçekten gerektiğinde kullan."]),
    "blood": (["YOUR BLOOD", "The sea gets into you: in the blood, from wounds, under red rain. Watch the bar by your hotbar.",
               "Clean water (the tank in the wheelhouse), sleep and lighting a lamp bring it down.",
               "25: whispers. 50: your body changes. 75: you breathe in blood. 100: the Tide calls you."],
              ["KANIN", "Deniz içine işler: kanın içinde, yaralarla, kızıl yağmurda. Envanter çubuğunun yanındaki göstergeye bak.",
               "Temiz su (kaptan köşkündeki tank), uyku ve bir lambayı yakmak onu düşürür.",
               "25: fısıltılar. 50: bedenin değişir. 75: kanın içinde nefes alırsın. 100: Gelgit seni çağırır."]),
    "drowned": (["THE DROWNED CREW", "They call to you in the voices of your friends.",
                 "If you follow a voice and get close, it turns round.", "Look before you go. A flare keeps them back."],
                ["BOĞULMUŞ TAYFA", "Seni arkadaşlarının sesiyle çağırırlar.",
                 "Bir sesin peşinden gidip yaklaşırsan, döner.", "Gitmeden önce bak. Fişek onları uzak tutar."]),
    "raft": (["THE RAFT", "There is a raft on the beach by the wreck. Right-click to get on, W/A/S/D to row.",
              "Pip comes with you. Follow the islands' directions in the objective: north, east, west.", ""],
             ["SAL", "Enkazın yanındaki kumsalda bir sal var. Binmek için sağ tıkla, kürek çekmek için W/A/S/D.",
              "Pip de seninle gelir. Görevdeki yönleri izle: kuzey, doğu, batı.", ""]),
    "bone": (["BONE ISLE: THE BONE GATHERER", "It is blind. It hears.",
              "The ground is bone, and it cracks when you walk on it. Running is louder.", "CROUCH (Shift) and it cannot find you. Stand still when it is close."],
             ["KEMİK ADA: KEMİK TOPLAYICI", "Kördür. Duyar.",
              "Toprak kemikten, üstünde yürüdükçe çatırdar. Koşmak daha gürültülü.", "EĞİL (Shift), seni bulamaz. Yakınındayken kımıldama."]),
    "reef": (["HAIR REEF: THE TIDE MOTHER", "She hunts what is ON or IN the blood: rafts and swimmers.",
              "When black hair spreads round you, she is coming up behind you.", "Get onto land, or burn a flare."],
             ["SAÇ RESİFİ: GELGİT ANA", "Kanın ÜSTÜNDEKİNİ ya da İÇİNDEKİNİ avlar: salları ve yüzenleri.",
              "Etrafında kara saçlar yayılınca arkandan çıkıyor demektir.", "Karaya çık ya da bir fişek yak."]),
    "eye": (["EYE ISLE: THE WATCHER", "The sun is an eye. When the horn sounds, it opens.",
             "Get under a roof (the stone shrines) before it opens.", "If it sees you, you are MARKED: everything comes for you."],
            ["GÖZ ADASI: GÖZCÜ", "Güneş bir gözdür. Boru çalınca açılır.",
             "Açılmadan önce bir çatının altına gir (taş tapınaklar).", "Seni görürse İŞARETLENİRSİN: her şey peşine düşer."]),
    "flame": (["THE LIGHTHOUSE FLAME", "The four lamps' fire, in a jar. Everyone has one now.",
               "Sail south, to where the four beams cross.", "Keep the flame. You will know what it is for."],
              ["FENER ALEVİ", "Dört lambanın ateşi, bir kavanozda. Artık herkeste bir tane var.",
               "Güneye, dört ışığın kesiştiği yere git.", "Alevi sakla. Ne işe yaradığını anlayacaksın."]),
    "stomach": (["INSIDE THE LEVIATHAN", "Follow the gullet down to its heart.",
                 "It squeezes behind you: don't stay where you landed.", "Something white is shining off to one side."],
                ["LEVİATHAN'IN İÇİNDE", "Gırtlağı takip ederek kalbine in.",
                 "Arkanda sıkışıyor: indiğin yerde kalma.", "Bir yanda beyaz bir şey parlıyor."]),
    "elias": (["ELIAS", "The man from the first voyage. He went into the sea a year ago and never came out.",
               "He is still waiting for the morning.", "The chair beside him is empty."],
              ["ELIAS", "İlk yolculuktaki adam. Bir yıl önce denize gitti ve bir daha çıkmadı.",
               "Hâlâ sabahı bekliyor.", "Yanındaki sandalye boş."]),
    "end": (["THREE WAYS OUT", "Right-click the heart holding the LIGHTHOUSE FLAME: burn it from inside.",
             "Or go back to the white room and sit in the empty chair beside Elias.",
             "Or, if your Blood is 100, walk into the pool before the heart."],
            ["ÜÇ ÇIKIŞ", "FENER ALEVİ elindeyken kalbe sağ tıkla: onu içeriden yak.",
             "Ya da beyaz odaya dön ve Elias'ın yanındaki boş sandalyeye otur.",
             "Ya da Kanın 100 ise kalbin önündeki havuza yürü."]),
}

OBJ = {
    "wake": ("Get your bearings. Where are you?", "Kendine gel. Neredesin?"),
    "radio": ("Find the voice: the radio in the Margaret's wheelhouse", "Sesi bul: Margaret'in kaptan köşkündeki telsiz"),
    "oil": ("Light Wreck Isle's lighthouse. Lamp oil: %s", "Batık Ada'nın fenerini yak. Lamba yağı: %s"),
    "lamp": ("Climb the lighthouse and light the lamp (%s)", "Fenere çık ve lambayı yak (%s)"),
    "lights": ("Light the other three lighthouses:\nBone Isle (north) %s  Hair Reef (east) %s  Eye Isle (west) %s",
               "Diğer üç feneri yak:\nKemik Ada (kuzey) %s  Saç Resifi (doğu) %s  Göz Adası (batı) %s"),
    "hint.wreck": ("Oil here: down in the Margaret's flooded hold, under the old camp's lean-to, in the shed by the lighthouse.",
                   "Buradaki yağ: Margaret'in su basmış ambarında, eski kampın çatısının altında, fenerin yanındaki kulübede."),
    "hint.bone": ("Oil here: inside the huts of bone.", "Buradaki yağ: kemik kulübelerin içinde."),
    "hint.reef": ("Oil here: on the small islets round the lighthouse islet.", "Buradaki yağ: fener adacığının çevresindeki küçük adacıklarda."),
    "hint.eye": ("Oil here: under the black stone shrines up on top.", "Buradaki yağ: tepedeki kara taş tapınakların altında."),
    "deep": ("Sail south, to where the four beams cross", "Güneye, dört ışığın kesiştiği yere git"),
    "stomach": ("Find its heart", "Kalbini bul"),
}

ENDINGS = {
    "shore": (("THE SHORE", "KIYI"), [
        ("The flame went into its heart, and the sea let go of you.", "Alev kalbine girdi ve deniz seni bıraktı."),
        ("You woke on grey sand, in grey morning, in a world that was yours.", "Gri bir sabahta, gri bir kumda, sana ait bir dünyada uyandın."),
        ("Far off, a lighthouse was still burning.", "Uzakta bir deniz feneri hâlâ yanıyordu."),
        ("Someone had kept the light on.", "Biri ışığı açık bırakmıştı.")]),
    "white": (("THE WHITE ROOM", "BEYAZ ODA"), [
        ("You sat down beside him. The chair was warm.", "Yanına oturdun. Sandalye sıcaktı."),
        ("The monitor beeped. The cat purred. Nobody was afraid.", "Monitör öttü. Kedi mırladı. Kimse korkmuyordu."),
        ("Now and then he asks if it is morning yet.", "Arada bir sabah olup olmadığını soruyor."),
        ("You tell him: not yet.", "Ona söylüyorsun: henüz değil.")]),
    "tide": (("THE TIDE", "GELGİT"), [
        ("You let the last of it in.", "Son damlasını da içeri aldın."),
        ("You walked into the blood, and under it, and she was waiting.", "Kanın içine yürüdün, altına indin, o bekliyordu."),
        ("Now you are the one who calls from the water.", "Artık sudan seslenen sensin."),
        ("The sea is a little higher tomorrow.", "Deniz yarın biraz daha yüksek.")]),
}

PLAIN = {
    "itemGroup.bloodsea2.main": ("Blood Sea II", "Kan Denizi II"),
    "block.bloodsea2.blood": ("Blood", "Kan"), "fluid_type.bloodsea2.blood": ("Blood", "Kan"),
    "item.bloodsea2.blood_bucket": ("Bucket of Blood", "Kova Dolusu Kan"),
    "block.bloodsea2.clot": ("Clotted Blood", "Pıhtı"), "block.bloodsea2.bone_mud": ("Ossuary Mud", "Kemiklik Çamuru"),
    "block.bloodsea2.mud_layer": ("Ossuary Mud Layer", "Kemiklik Çamuru Katmanı"), "block.bloodsea2.bone_collider": ("Giant Bone", "Dev Kemik"),
    "block.bloodsea2.flesh": ("Flesh", "Et"), "block.bloodsea2.edge_stone": ("Edge Stone", "Kıyı Taşı"),
    "block.bloodsea2.lighthouse_wall": ("Lighthouse Wall", "Fener Duvarı"), "block.bloodsea2.lighthouse_lamp": ("Lighthouse Glass", "Fener Camı"),
    "block.bloodsea2.lamp": ("Lighthouse Lamp", "Fener Lambası"), "block.bloodsea2.oil_can": ("Can of Lamp Oil", "Lamba Yağı Bidonu"),
    "block.bloodsea2.radio": ("Ship's Radio", "Gemi Telsizi"), "block.bloodsea2.water_tank": ("Clean Water Tank", "Temiz Su Tankı"),
    "block.bloodsea2.hair": ("Her Hair", "Onun Saçı"), "block.bloodsea2.hair_mat": ("Hair on the Blood", "Kanın Üstündeki Saç"),
    "block.bloodsea2.heart_flesh": ("The Heart", "Kalp"),
    "block.bloodsea2.skull": ("Skull", "Kafatası"), "block.bloodsea2.skull_side": ("Fallen Skull", "Devrik Kafatası"),
    "block.bloodsea2.skull_sunk": ("Drowned Skull", "Boğulmuş Kafatası"), "block.bloodsea2.skull_heap": ("Heap of Skulls", "Kafatası Yığını"),
    "block.bloodsea2.ribs": ("Ribs in the Mud", "Çamurdaki Kaburgalar"), "block.bloodsea2.ribs_sunk": ("Drowned Ribs", "Boğulmuş Kaburgalar"),
    "block.bloodsea2.ribcage": ("Rib Cage", "Göğüs Kafesi"), "block.bloodsea2.skeleton": ("Skeleton", "İskelet"),
    "block.bloodsea2.skeleton_sunk": ("Drowned Skeleton", "Boğulmuş İskelet"), "block.bloodsea2.hand": ("Reaching Hand", "Uzanan El"),
    "block.bloodsea2.bone_pile": ("Bone Pile", "Kemik Yığını"), "block.bloodsea2.spine": ("Spine", "Omurga"),
    "block.bloodsea2.heart": ("A Heart", "Bir Kalp"),
    "item.bloodsea2.flare": ("Flare", "İşaret Fişeği"), "item.bloodsea2.flame": ("Lighthouse Flame", "Fener Alevi"),
    "item.bloodsea2.sea_map": ("Chart of the Red Shore", "Kızıl Kıyı Haritası"),
    "entity.bloodsea2.giant": ("Giant Bones", "Dev Kemikler"), "entity.bloodsea2.wake": ("Wake Follower", "İz Takipçisi"),
    "entity.bloodsea2.gatherer": ("Bone Gatherer", "Kemik Toplayıcı"), "entity.bloodsea2.caller": ("Name Caller", "İsim Çağıran"),
    "entity.bloodsea2.changer": ("The Changer", "Değişken"), "entity.bloodsea2.leviathan": ("Leviathan", "Leviathan"),
    "entity.bloodsea2.drowned": ("Drowned Sailor", "Boğulmuş Tayfa"), "entity.bloodsea2.tide_mother": ("The Tide Mother", "Gelgit Ana"),
    "entity.bloodsea2.raft": ("Raft", "Sal"), "entity.bloodsea2.pip": ("Pip", "Pip"), "entity.bloodsea2.elias": ("Elias", "Elias"),
    "entity.bloodsea2.rescuer": ("Stranger", "Yabancı"), "entity.bloodsea2.crate": ("Floating crate", "Yüzen sandık"),
    "death.attack.bloodsea2.blood": ("%1$s was taken by the blood", "%1$s kana karıştı"),
    "item.bloodsea2.pip_fish": ("Pip's fish", "Pip'in balığı"),
    # hud
    "hud.bs2.objective": ("Objective", "Görev"),
    "hud.bs2.blood": ("Blood", "Kan"),
    "hud.bs2.marked": ("MARKED", "İŞARETLENDİN"),
    "hud.bs2.eyewarn": ("THE HORN. GET UNDER A ROOF.", "BORU ÇALIYOR. BİR ÇATININ ALTINA GİR."),
    "hud.bs2.eyeopen": ("THE EYE IS OPEN", "GÖZ AÇIK"),
    "hud.bs2.oil": ("%s picked up lamp oil: %s/3", "%s lamba yağı aldı: %s/3"),
    "hud.bs2.radio": ("RADIO", "TELSİZ"),
    "hud.bs2.flare": ("Flare burning", "Fişek yanıyor"),
    "bs2.title.lit": ("LIGHTHOUSE LIT  %s/%s", "FENER YANDI  %s/%s"),
    "isle.wreck": ("Wreck Isle", "Batık Ada"), "isle.bone": ("Bone Isle", "Kemik Ada"), "isle.reef": ("Hair Reef", "Saç Resifi"), "isle.eye": ("Eye Isle", "Göz Adası"),
    "bs2.region.wreck": ("WRECK ISLE", "BATIK ADA"), "bs2.region.wreck.sub": ("Where the Margaret ran aground", "Margaret'in karaya oturduğu yer"),
    "bs2.region.bone": ("BONE ISLE", "KEMİK ADA"), "bs2.region.bone.sub": ("Walk softly", "Usulca yürü"),
    "bs2.region.reef": ("THE HAIR REEF", "SAÇ RESİFİ"), "bs2.region.reef.sub": ("Stay out of the blood", "Kandan uzak dur"),
    "bs2.region.eye": ("EYE ISLE", "GÖZ ADASI"), "bs2.region.eye.sub": ("Do not let the sky see you", "Gökyüzü seni görmesin"),
    "bs2.region.deep": ("THE DEEP", "DERİNLİK"), "bs2.region.deep.sub": ("Something is under you", "Altında bir şey var"),
    "bs2.region.open": ("", ""), "bs2.region.open.sub": ("", ""),
    "bs2.bar.need_oil": ("The lamp is dry. It needs 3 cans of oil from this island (%s/3).", "Lamba kuru. Bu adadan 3 bidon yağ lazım (%s/3)."),
    "bs2.bar.acid": ("It's digesting you. Keep moving!", "Seni sindiriyor. Durma!"),
    "bs2.bar.pool": ("The pool burns. Your Blood is %s, not 100.", "Havuz yakıyor. Kanın %s, 100 değil."),
    "bs2.bar.heart": ("It beats against your hand. You need the Lighthouse Flame in your hand.", "Elinin altında atıyor. Elinde Fener Alevi olmalı."),
    "bs2.bar.tank_wait": ("The tank needs time to fill.", "Tankın dolması için zaman lazım."),
    "bs2.bar.drank": ("Clean water. Blood: %s", "Temiz su. Kan: %s"),
    "bs2.ending.label": ("Ending %s of %s", "Son %s / %s"),
    "bs2.ending.skip": ("ESC to skip", "Geçmek için ESC"),
    "bs2.wake.title": ("BLOOD SEA II", "KAN DENİZİ II"), "bs2.wake.sub": ("THE RED SHORE", "KIZIL KIYI"),
    "bs2.app.by": ("Blood Sea II is brought to you by Kyvix Photo Editor.", "Blood Sea II, Kyvix Photo Editor'ın katkılarıyla."),
    "bs2.app.link": ("[Open on Google Play]", "[Google Play'de aç]"),
    # menu
    "menu.bloodsea.start": ("Wake Up", "Uyan"), "menu.bloodsea.multiplayer": ("Other Survivors", "Diğer Kazazedeler"),
    "menu.bloodsea.settings": ("Settings", "Ayarlar"), "menu.bloodsea.quit": ("Let Go", "Bırak"),
    "menu.bloodsea.by": ("by Kyvix Photo Editor", "by Kyvix Photo Editor"),
    "menu.bloodsea.tagline": ("Four lights. One shore. Something under the sea.", "Dört ışık. Tek kıyı. Denizin altında bir şey."),
}

SUBTITLES = {
    "wake_swim": ("Something swims behind you", "Arkanda bir şey yüzüyor"), "wake_lunge": ("Something rises out of the blood", "Kanın içinden bir şey yükseliyor"),
    "wake_surface": ("The blood stirs", "Kan kıpırdıyor"), "gatherer_rattle": ("Bones rattle", "Kemikler takırdıyor"),
    "gatherer_step": ("Heavy steps", "Ağır adımlar"), "gatherer_roar": ("A chorus of skulls screams", "Kafataslarından bir koro çığlık atıyor"),
    "gatherer_assemble": ("Bones knock together", "Kemikler birbirine çarpıyor"), "gatherer_swipe": ("Bones swing", "Kemikler savruluyor"),
    "caller_whisper": ("Someone whispers", "Biri fısıldıyor"), "caller_call": ("A voice behind you", "Arkanda bir ses"),
    "caller_scream": ("Something screams", "Bir şey çığlık atıyor"), "caller_wade": ("Something wades", "Bir şey suda yürüyor"),
    "caller_lunge": ("Something lunges", "Bir şey atılıyor"), "changer_blink": ("Something wet blinks", "Islak bir şey göz kırpıyor"),
    "changer_scuttle": ("Fingers patter", "Parmaklar tıkırdıyor"), "changer_bite": ("A barrel bites", "Bir fıçı ısırıyor"),
    "changer_squelch": ("Something squelches", "Bir şey vıcıklıyor"), "lev_heartbeat": ("A heartbeat under the sea", "Denizin altında bir kalp atışı"),
    "lev_roar": ("The Leviathan roars", "Leviathan kükrüyor"), "lev_rise": ("The sea rises", "Deniz yükseliyor"), "lev_bite": ("Jaws close", "Çeneler kapanıyor"),
    "watcher_stare": ("The sky is looking at you", "Gökyüzü sana bakıyor"), "pip_meow": ("Pip meows", "Pip miyavlıyor"),
    "pip_chirp": ("Pip chirps", "Pip cıvıldıyor"), "pip_purr": ("Pip purrs", "Pip mırlıyor"), "pip_hiss": ("Pip hisses", "Pip tıslıyor"),
    "pip_scream": ("Pip screams", "Pip çığlık atıyor"), "blood_splash": ("Blood splashes", "Kan sıçrıyor"), "monitor_beep": ("A monitor beeps", "Bir monitör ötüyor"),
    "storm": ("A storm", "Fırtına"), "stomach": ("Something churns", "Bir şey çalkalanıyor"), "heartbeat_near": ("A heartbeat", "Bir kalp atışı"),
    "talk_blip": ("", ""), "omen_bell": ("A distant bell", "Uzaktan bir çan"), "omen_rain": ("Blood rain", "Kan yağmuru"), "omen_moan": ("Something moans below", "Aşağıda bir şey inliyor"),
    "radio_static": ("A radio crackles", "Bir telsiz cızırdıyor"), "radio_on": ("The radio", "Telsiz"),
    "bone_crack": ("Bone cracks underfoot", "Ayağının altında kemik çatırdıyor"), "hair_spread": ("Something whispers across the blood", "Kanın üstünde bir şey hışırdıyor"),
    "tide_rise": ("Something huge rises behind you", "Arkanda devasa bir şey yükseliyor"), "tide_scream": ("The Tide Mother screams", "Gelgit Ana çığlık atıyor"),
    "tide_breath": ("Wet breathing", "Islak bir nefes"), "drowned_call": ("A friend's voice calls", "Bir arkadaşın sesi çağırıyor"),
    "drowned_turn": ("Bones crack, turning", "Kemikler dönerken çatırdıyor"), "drowned_scream": ("A drowned scream", "Boğuk bir çığlık"),
    "drowned_step": ("Wet footsteps", "Islak ayak sesleri"), "horn": ("A horn from the sky", "Gökten bir boru sesi"),
    "lamp_light": ("The lamp catches", "Lamba tutuşuyor"), "flare": ("A flare hisses", "Bir fişek tıslıyor"),
    "swallow": ("Swallowed", "Yutuldun"), "whisper": ("A whisper", "Bir fısıltı"),
    "music_drift": ("", ""), "music_night": ("", ""), "music_dread": ("", ""),
}

TICKS = lambda en, tr: int(34 + max(len(en), len(tr)) * 1.55)


def main():
    en, tr = {}, {}
    for k, (sp, e, t) in LINES.items():
        en[f"line.bs2.{k}"] = e
        tr[f"line.bs2.{k}"] = t
    for k, (e, t) in SPEAKERS.items():
        en[f"speaker.bs2.{k}"] = e
        tr[f"speaker.bs2.{k}"] = t
    for k, (e, t) in OBJ.items():
        en[f"obj.bs2.{k}"] = e
        tr[f"obj.bs2.{k}"] = t
    for k, ((te, tt), ls) in ENDINGS.items():
        en[f"bs2.ending.{k}.title"] = te
        tr[f"bs2.ending.{k}.title"] = tt
        for i, (e, t) in enumerate(ls):
            en[f"bs2.ending.{k}.{i}"] = e
            tr[f"bs2.ending.{k}.{i}"] = t
    for k, (e, t) in CARDS.items():
        for lang, src in ((en, e), (tr, t)):
            lang[f"card.bs2.{k}.title"] = src[0]
            for i, line in enumerate(src[1:]):
                lang[f"card.bs2.{k}.{i + 1}"] = line
    for k, (e, t) in PLAIN.items():
        en[k] = e
        tr[k] = t
    for k, (e, t) in SUBTITLES.items():
        en[f"subtitles.bloodsea2.{k}"] = e
        tr[f"subtitles.bloodsea2.{k}"] = t
    os.makedirs(LANG, exist_ok=True)
    json.dump(en, open(os.path.join(LANG, "en_us.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    json.dump(tr, open(os.path.join(LANG, "tr_tr.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)

    j = ["package com.krolasyon.bloodsea2.story;", "", "import java.util.HashMap;", "import java.util.Map;", "",
         "/** Generated by tools/bs2_text.py: every spoken line, who says it and how long it stays up (ticks). */",
         "public final class Lines {", "    public record Line(String key, String speaker, int ticks) {}", "",
         "    public static final Map<String, Line> ALL = new HashMap<>();", "",
         "    private static void e(String k, String s, int t) { ALL.put(k, new Line(k, s, t)); }", "", "    static {"]
    for k, (sp, e, t) in LINES.items():
        j.append(f'        e("{k}", "{sp}", {TICKS(e, t)});')
    j += ["    }", "", "    public static int ticks(String key) { Line l = ALL.get(key); return l == null ? 60 : l.ticks(); }", "",
          "    private Lines() {}", "}", ""]
    open(JAVA, "w").write("\n".join(j))
    print(len(en), "keys,", len(LINES), "lines")


if __name__ == "__main__":
    main()
