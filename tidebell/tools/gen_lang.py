import json, os
from story_lines import LINES
R = os.path.dirname(os.path.abspath(__file__)) + "/../src/main/resources/assets/tidebell/lang"; os.makedirs(R, exist_ok=True)
T = {
"title.game": ("GELGİT ÇANI", "TIDEBELL"), "title.game.sub": ("Çakır Reis'in hikâyesi", "The story of Captain Cakir"),
"tidebell.welcome": ("⚓ Gelgit Çanı: hikâyeye başlamak için tıkla (/gelgit basla)", "⚓ Tidebell: click to begin the story (/tidebell start)"),
"tidebell.loading": ("Deniz çekiliyor", "The sea draws back"), "tidebell.no_dimension": ("Kuru Deniz boyutu bulunamadı.", "The Dry Sea dimension is missing."),
"tidebell.skip": ("Geçmek için BOŞLUK tuşunu basılı tut", "Hold SPACE to skip"), "tidebell.wave": ("Dalga %s / %s", "Wave %s / %s"),
"who.tidebell.cakir": ("Çakır Reis", "Captain Cakir"), "who.tidebell.nil": ("Nil", "Nil"), "who.tidebell.lodos": ("Lodos Usta", "Master Lodos"), "who.tidebell.sarkac": ("Amiral Sarkaç", "Admiral Sarkac"), "who.tidebell.anlatici": ("Anlatıcı", "Narrator"),
"who.tidebell.sarkac.full": ("AMİRAL SARKAÇ, ZAMANI DURDURAN", "ADMIRAL SARKAC, WHO STOPPED TIME"),
"goal.tidebell.nil": ("Meydanda seni bekleyen Nil'le konuş", "Talk to Nil, waiting in the square"), "goal.tidebell.first": ("Kurmalıları durdur", "Stop the wind-ups"), "goal.tidebell.sea": ("Merdivenden kuru denize in", "Take the steps down to the dry sea"),
"goal.tidebell.ambush": ("Pusudan kurtul", "Survive the ambush"), "goal.tidebell.wreck": ("Balina kemiklerini geç, Martı'nın enkazına gir", "Pass the whale bones and enter the wreck of the Marti"), "goal.tidebell.escape": ("Enkazı savun", "Hold the wreck"),
"goal.tidebell.ship": ("Fenerleri izle, tekerlekli gemiyi bul", "Follow the lamps to the ship on wheels"), "goal.tidebell.defend": ("Lodos Usta topu hazırlarken onu koru", "Protect Master Lodos while he readies the cannon"), "goal.tidebell.gate": ("Kırılan kapıdan gir", "Enter through the broken gate"),
"goal.tidebell.court": ("Avluyu temizle", "Clear the courtyard"), "goal.tidebell.dial": ("Büyük kadrana çık", "Climb to the great dial"), "goal.tidebell.boss": ("Amiral Sarkaç'ı yen", "Defeat Admiral Sarkac"),
"hint.tidebell.attack": ("Kılıç (3'lü seri)", "Sword (3-hit combo)"), "hint.tidebell.heavy": ("Döner ağır darbe", "Heavy spinning blow"), "hint.tidebell.block": ("Savun. Tam anında: savuştur", "Guard. Just in time: parry"), "hint.tidebell.roll": ("Yuvarlan (alevli darbeler savunulmaz)", "Roll (fiery blows can't be blocked)"), "hint.tidebell.shoot": ("Tabanca", "Pistol"), "hint.tidebell.heal": ("Merhem", "Balm"),
"key.categories.tidebell": ("Gelgit Çanı", "Tidebell"), "key.tidebell.heavy": ("Ağır darbe", "Heavy blow"), "key.tidebell.roll": ("Yuvarlan", "Roll"), "key.tidebell.shoot": ("Tabanca", "Pistol"), "key.tidebell.heal": ("Merhem", "Balm"),
"tidebell.choice": ("Karar senin, Reis", "Your choice, Captain"), "tidebell.choice.ring": ("Çanı çal", "Ring the bell"), "tidebell.choice.still": ("Saati durmuş bırak", "Let the clock stand still"),
"tidebell.choice.ring.sub": ("Deniz geri gelir. Zaman yürür. O dakika sonsuza dek geçmişte kalır.", "The sea returns. Time moves on. That minute stays in the past for good."), "tidebell.choice.still.sub": ("Amiral'in kızı o dakikada yaşamaya devam eder. Liman ise susuz kalır.", "The Admiral's daughter lives on in that minute. The harbour stays dry."),
"tidebell.end": ("Son", "The End"), "tidebell.end.tide": ("Deniz Döndü", "The Sea Returned"), "tidebell.end.still": ("Üçü Yedi Geçe", "Seven Past Three"), "tidebell.end.leave": ("Dünyama dön", "Back to my world"),
"tidebell.credits.1": ("Hikâye, dünya, karakterler", "Story, world, characters"), "tidebell.credits.2": ("krolasyon ve Claude", "krolasyon & Claude"), "tidebell.credits.3": ("Müzik ve efektler", "Music and effects"), "tidebell.credits.4": ("Bu mod için sıfırdan sentezlendi", "Synthesised from scratch for this mod"), "tidebell.credits.5": ("Seslendirme", "Voices"), "tidebell.credits.6": ("Piper (dfki Türkçe sesi)", "Piper (dfki Turkish voice)"),
"entity.tidebell.puppet": ("Oyuncu", "Actor"), "entity.tidebell.clockwork": ("Kurmalı", "Wind-up"),
}
for i, n in enumerate(("tr_tr", "en_us")): json.dump({**{k: v[i] for k, v in T.items()}, **{"line.tidebell." + k: v[i + 1] for k, v in LINES.items()}}, open(f"{R}/{n}.json", "w"), ensure_ascii=False, indent=1)
