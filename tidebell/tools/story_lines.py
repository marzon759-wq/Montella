"""Every spoken line: id -> (speaker, Turkish, English). The Turkish text is also what gets voiced."""
LINES = {
# prologue
"in1": ("anlatici", "Yedi yıl önce, bir gece, deniz geri çekildi. Ve bir daha dönmedi.", "Seven years ago, one night, the sea drew back. And never returned."),
"in2": ("anlatici", "Kimi lanet dedi, kimi mucize. Limandakiler sadece susadı.", "Some called it a curse, some a miracle. The people of the harbour just went thirsty."),
"in3": ("cakir", "Ben hikâyenin aslını biliyorum. Çünkü o gece dümende ben vardım.", "I know how it really happened. That night, I was at the helm."),
# Nil
"ni1": ("nil", "Çakır Reis! Yedi yıldır kapını çalıyorum, bir kere açmadın.", "Captain Cakir! Seven years I've knocked on your door. You never once opened it."),
"ni2": ("cakir", "Kapı değil o Nil, geminin lombozu. Hem ses geçirmiyor.", "That's no door, Nil, it's a porthole. And it's soundproof."),
"ni3": ("nil", "Dinle. Gelgit Çanı kırılmamış. Amiral Sarkaç onu susturmuş. Tokmağını söküp saklamış.", "Listen. The Tidebell isn't broken. Admiral Sarkac silenced it. He pulled out its clapper and hid it."),
"ni4": ("cakir", "Nereye?", "Where?"),
"ni5": ("nil", "Martı'nın enkazına.", "In the wreck of the Marti."),
"ni6": ("cakir", "Oraya gitmem.", "I don't go there."),
"ni7": ("nil", "Biliyorum. O yüzden oraya saklamış.", "I know. That's why he hid it there."),
"ni8": ("nil", "Al. Babamın yatağanı. Kurmalılar geliyor!", "Take it. My father's blade. The wind-ups are coming!"),
# after the first fight
"ff1": ("cakir", "Bunların içinde insan yok. Sadece yay, bir de emir.", "There's no man inside these. Just a spring, and an order."),
"ff2": ("nil", "Merdivenden in, kemikleri geç. Ben çan kulesinde bekliyorum. Reis, geri dön.", "Down the steps, past the bones. I'll wait by the bell tower. Captain, come back."),
"am1": ("cakir", "Tik tak, tik tak. Bari sessiz pusu kurun.", "Tick tock, tick tock. At least ambush me quietly."),
# wreck
"wr1": ("cakir", "Martı. Hâlâ aynı yere bakıyorsun.", "Marti. Still facing the same way."),
"wr2": ("cakir", "Otuz iki yolcu. Bir de İnci. Dokuz yaşındaydı. Bana dümeni sormuştu.", "Thirty-two passengers. And Inci. She was nine. She'd asked me about the helm."),
"wr3": ("cakir", "Suyu yanlış okudum. Bir parmak. Sadece bir parmak.", "I misread the water. One finger. Just one finger."),
"wr4": ("cakir", "Ve işte tokmak. Seni bunca yıl ben de aramadım, değil mi?", "And here's the clapper. All these years, I never came looking either, did I?"),
"wr5": ("sarkac", "Yerine bırak onu, kılavuz.", "Put it back, pilot."),
"wr6": ("cakir", "Amiral. Sesin duvarlardan geliyor. Yine kendin gelmemişsin.", "Admiral. Your voice is in the walls. Once again you didn't come yourself."),
"wr7": ("sarkac", "Benim zamanım var. Senin yok.", "I have time. You do not."),
# land ship
"sh1": ("lodos", "Kim var orada? Dost musun, yoksa akşam yemeği mi?", "Who goes there? Friend, or supper?"),
"sh2": ("cakir", "Lodos Usta! Geminin tekerlekleri var.", "Master Lodos! Your ship has wheels."),
"sh3": ("lodos", "Deniz gelmiyorsa gemi yürür evlat! Poyraz Gülü durmaz. Şey, şu an duruyor. Aks kırık.", "If the sea won't come, the ship will walk, lad! The Poyraz Rose never stops. Well, she's stopped now. Broken axle."),
"sh4": ("cakir", "Topun çalışıyor mu?", "Does your cannon work?"),
"sh5": ("lodos", "Çorba kazanından iyi çalışır. Sen beni koru, ben kapıyı çalarım.", "Better than my soup pot. You cover me, I'll do the knocking."),
"sh6": ("lodos", "Barut ıslak değil, şükür! Biraz daha dayan!", "The powder's dry, bless it! Hold on a bit longer!"),
"sh7": ("lodos", "Bu son dalga! Dalga dedim, ah, ne özlemişim bu lafı!", "This is the last wave! Wave, ha! How I've missed that word!"),
"br1": ("lodos", "Kulaklarını kapat reis. Kapıyı çalıyorum!", "Cover your ears, Captain. I'm knocking!"),
"br2": ("cakir", "Kibar adamsın Lodos Usta.", "You're a polite man, Master Lodos."),
# fortress
"fo1": ("cakir", "Her saat aynı anı gösteriyor. Üçü yedi geçe.", "Every clock shows the same moment. Seven past three."),
"ad1": ("sarkac", "Üçü yedi geçe. Kızımın son yaşadığı dakika.", "Seven past three. The last minute my daughter was alive."),
"ad2": ("sarkac", "Su yükselirse, zaman yürür. Zaman yürürse, o gerçekten ölür.", "If the water rises, time moves on. If time moves on, she is truly dead."),
"ad3": ("cakir", "Limanda çocuklar susuz, Amiral. Onlar da birilerinin kızı.", "There are children thirsting in the harbour, Admiral. They are someone's daughters too."),
"ad4": ("sarkac", "Bunu bana sen mi söylüyorsun? Sen!", "You would say this to me? You!"),
"ad5": ("cakir", "Ben söylüyorum. Çünkü yedi yıl ben de aynı dakikada yaşadım.", "I would. Because for seven years I've lived in that same minute."),
"ad6": ("sarkac", "O halde orada kal.", "Then stay there."),
"bo1": ("sarkac", "Zamanı ben kurarım!", "I am the one who winds time!"),
"bo2": ("sarkac", "Durun! Hepiniz durun!", "Stop! All of you, stop!"),
# choice
"ch1": ("sarkac", "Yayım boşalıyor. Kılavuz, söyle bana. Korktu mu?", "My spring is running down. Pilot, tell me. Was she afraid?"),
"ch2": ("cakir", "Hayır. Dümeni tutuyordu. Gülüyordu.", "No. She was holding the wheel. She was laughing."),
"ch3": ("sarkac", "Gülüyordu.", "Laughing."),
"ch4": ("nil", "Tokmak sende Reis. Karar da sende.", "You have the clapper, Captain. The choice is yours too."),
# ending: the tide
"ta1": ("cakir", "Affet beni İnci. Vakit geldi.", "Forgive me, Inci. It is time."),
"ta2": ("nil", "Duyuyor musun? Geliyor!", "Do you hear it? It's coming!"),
"ta3": ("lodos", "Tekerlekleri sökün! Tekerlekleri sökün!", "Take off the wheels! Take off the wheels!"),
"ta4": ("anlatici", "Deniz o gün geri geldi. Kimseyi geri getirmedi. Ama herkesi ileri götürdü.", "The sea came back that day. It brought no one back. But it carried everyone forward."),
"ta5": ("cakir", "Rota mı? İleri. Bu sefer suyu iki kere okuyacağım.", "Our heading? Forward. And this time I'll read the water twice."),
# ending: the still sea
"st1": ("cakir", "Bir saat daha Amiral. İkimiz için.", "One more hour, Admiral. For both of us."),
"st2": ("nil", "Reis, hayır.", "Captain, no."),
"st3": ("anlatici", "Saat bir daha hiç üçü sekiz geçmedi. Liman boşaldı. Kumlar evlerin kapısını örttü.", "It was never eight past three again. The harbour emptied. Sand covered the doors."),
"st4": ("anlatici", "Derler ki kulede iki adam oturur. Biri saati kurar. Öbürü denizi bekler.", "They say two men sit in the tower. One winds the clock. The other waits for the sea."),
}
