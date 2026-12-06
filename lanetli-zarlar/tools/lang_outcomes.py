"""The outcomes' names and descriptions, in every language. Order of each list: en, tr, de, es, fr, pt, ru.
Each entry is "Name|Description". The tier an outcome belongs to is set in src/outcomes.ts."""

O = {
    # ---------------------------------------------------------------- 1: critical curses
    "curse": [
        "Critical Curse|Lightning strikes, darkness falls and the dead rise around you.",
        "Kritik Lanet|Yıldırım düşer, karanlık çöker ve ölüler etrafında ayaklanır.",
        "Kritischer Fluch|Ein Blitz schlägt ein, Dunkelheit fällt und die Toten erheben sich.",
        "Maldición Crítica|Cae un rayo, llega la oscuridad y los muertos se levantan.",
        "Malédiction Critique|La foudre frappe, les ténèbres tombent et les morts se lèvent.",
        "Maldição Crítica|Um raio cai, a escuridão desce e os mortos se erguem.",
        "Критическое проклятие|Бьёт молния, наступает тьма, и встают мертвецы."],
    "shadow": [
        "Shadow Twin|A dark copy of you appears, wearing your armour and holding your weapon.",
        "Gölge İkizi|Senin karanlık bir kopyan belirir: senin zırhını giyer, senin silahını tutar.",
        "Schattenzwilling|Eine dunkle Kopie von dir erscheint, mit deiner Rüstung und deiner Waffe.",
        "Gemelo Sombrío|Aparece una copia oscura de ti, con tu armadura y tu arma.",
        "Jumeau d'Ombre|Une copie sombre de toi apparaît, avec ton armure et ton arme.",
        "Gêmeo Sombrio|Surge uma cópia sombria sua, com sua armadura e sua arma.",
        "Теневой двойник|Появляется твоя тёмная копия в твоей броне и с твоим оружием."],
    "cage": [
        "Bone Cage|Bones close around you. When they fall, something is waiting outside.",
        "Kemik Kafes|Kemikler etrafını sarar. Kafes düştüğünde dışarıda biri bekliyor olacak.",
        "Knochenkäfig|Knochen schließen dich ein. Wenn sie fallen, wartet draußen etwas.",
        "Jaula de Huesos|Los huesos te encierran. Cuando caigan, algo te espera fuera.",
        "Cage d'Os|Des os t'enferment. Quand ils tombent, quelque chose attend dehors.",
        "Jaula de Ossos|Ossos te prendem. Quando caírem, algo estará esperando lá fora.",
        "Костяная клетка|Кости запирают тебя. Когда они падут, снаружи кто-то ждёт."],
    "jinx": [
        "Cursed Streak|Your next three throws get -3.",
        "Lanetli Seri|Sonraki üç atışın -3 ile başlar.",
        "Pechsträhne|Deine nächsten drei Würfe bekommen -3.",
        "Racha Maldita|Tus tres próximas tiradas tienen -3.",
        "Série Maudite|Tes trois prochains lancers ont -3.",
        "Maré de Azar|Suas próximas três jogadas têm -3.",
        "Чёрная полоса|Следующие три броска получают -3."],
    "wither": [
        "Black Touch|The wither's breath goes through you.",
        "Kara Dokunuş|Wither'ın nefesi içinden geçer.",
        "Schwarze Berührung|Der Atem des Withers fährt durch dich.",
        "Toque Negro|El aliento del Wither te atraviesa.",
        "Toucher Noir|Le souffle du Wither te traverse.",
        "Toque Negro|O sopro do Wither atravessa você.",
        "Чёрное касание|Дыхание иссушителя проходит сквозь тебя."],

    # ---------------------------------------------------------------- 2-8: curses
    "tnt": [
        "Lit Fuse|A hissing TNT at your feet. RUN! (It hurts you, not your house.)",
        "Fitil Ateşlendi|Ayağının dibinde tıslayan bir TNT. KAÇ! (Sana zarar verir, evine değil.)",
        "Brennende Lunte|Ein zischendes TNT vor deinen Füßen. LAUF! (Es trifft dich, nicht dein Haus.)",
        "Mecha Encendida|Una dinamita siseante a tus pies. ¡CORRE! (Te daña a ti, no a tu casa.)",
        "Mèche Allumée|Une TNT sifflante à tes pieds. COURS ! (Elle te blesse, pas ta maison.)",
        "Pavio Aceso|Uma TNT chiando aos seus pés. CORRA! (Machuca você, não sua casa.)",
        "Подожжённый фитиль|У ног шипит динамит. БЕГИ! (Ранит тебя, а не дом.)"],
    "spiders": [
        "Spider Nest|You are caught in webs... and their owners are coming.",
        "Örümcek Yuvası|Ağlara yakalandın... ve sahipleri geliyor.",
        "Spinnennest|Du hängst in Netzen fest... und ihre Besitzer kommen.",
        "Nido de Arañas|Atrapado en telarañas... y sus dueñas vienen.",
        "Nid d'Araignées|Pris dans des toiles... et leurs propriétaires arrivent.",
        "Ninho de Aranhas|Preso em teias... e as donas estão chegando.",
        "Паучье гнездо|Ты в паутине... и её хозяева идут."],
    "chaos": [
        "Bag of Chaos|Your hotbar is shuffled. Good luck finding your sword.",
        "Kaos Çantası|Eşya çubuğun karıştı. Kılıcını bulmada bol şans.",
        "Sack des Chaos|Deine Schnellleiste wird gemischt. Viel Glück mit dem Schwert.",
        "Bolsa del Caos|Tu barra rápida se mezcla. Suerte encontrando la espada.",
        "Sac du Chaos|Ta barre d'objets est mélangée. Bonne chance pour l'épée.",
        "Saco do Caos|Sua barra foi embaralhada. Boa sorte achando a espada.",
        "Мешок хаоса|Панель предметов перемешана. Удачи найти меч."],
    "burn": [
        "Burning Curse|The die sets you on fire.", "Yanık Laneti|Zar seni ateşe verir.",
        "Brennender Fluch|Der Würfel setzt dich in Brand.", "Maldición Ardiente|El dado te prende fuego.",
        "Malédiction Brûlante|Le dé t'enflamme.", "Maldição Ardente|O dado põe fogo em você.",
        "Огненное проклятие|Кость поджигает тебя."],
    "lead": [
        "Lead Feet|Your legs turn to stone: slow walking, slow mining.",
        "Kurşun Ayaklar|Bacakların taşa döner: yavaş yürür, yavaş kazarsın.",
        "Bleifüße|Deine Beine werden zu Stein: langsam laufen, langsam abbauen.",
        "Pies de Plomo|Tus piernas son piedra: andas y picas despacio.",
        "Pieds de Plomb|Tes jambes deviennent pierre : marche et minage lents.",
        "Pés de Chumbo|Pernas de pedra: anda e minera devagar.",
        "Свинцовые ноги|Ноги каменеют: медленный шаг и добыча."],
    "hunger": [
        "Wolf Hunger|A wolf howls in your stomach, and the world spins.",
        "Kurt Açlığı|Midende bir kurt uluyor ve dünya dönüyor.",
        "Wolfshunger|Ein Wolf heult in deinem Magen, die Welt dreht sich.",
        "Hambre de Lobo|Un lobo aúlla en tu estómago y todo da vueltas.",
        "Faim de Loup|Un loup hurle dans ton ventre et le monde tourne.",
        "Fome de Lobo|Um lobo uiva no estômago e o mundo gira.",
        "Волчий голод|В животе воет волк, а мир кружится."],
    "silverfish": [
        "Silverfish Swarm|The ground cracks and silverfish pour out.",
        "Gümüşçün Sürüsü|Toprak çatlar ve gümüşçünler fışkırır.",
        "Silberfischschwarm|Der Boden reißt auf, Silberfische strömen heraus.",
        "Enjambre de Lepismas|El suelo se agrieta y salen lepismas.",
        "Essaim de Poissons d'Argent|Le sol se fend, des poissons d'argent surgissent.",
        "Enxame de Traças|O chão racha e saem traças.",
        "Рой чешуйниц|Земля трескается, лезут чешуйницы."],
    "antigrav": [
        "Upside Down|Gravity lets go of you... for a while. Then it remembers.",
        "Ters Yerçekimi|Yerçekimi seni bırakır... bir süreliğine. Sonra hatırlar.",
        "Kopfüber|Die Schwerkraft lässt dich los... eine Weile. Dann erinnert sie sich.",
        "Al Revés|La gravedad te suelta... un rato. Luego se acuerda.",
        "À l'Envers|La gravité te lâche... un moment. Puis elle se souvient.",
        "De Cabeça para Baixo|A gravidade te solta... por um tempo. Depois lembra.",
        "Вверх тормашками|Гравитация отпускает тебя... ненадолго. Потом вспоминает."],
    "vex": [
        "Ghost Attack|Small winged spirits fly through the walls at you.",
        "Hayalet Saldırısı|Küçük kanatlı ruhlar duvarların içinden sana uçar.",
        "Geisterangriff|Kleine geflügelte Geister fliegen durch die Wände auf dich zu.",
        "Ataque Fantasma|Espíritus alados atraviesan las paredes hacia ti.",
        "Attaque Fantôme|De petits esprits ailés traversent les murs vers toi.",
        "Ataque Fantasma|Espíritos alados atravessam as paredes até você.",
        "Атака призраков|Крылатые духи летят к тебе сквозь стены."],
    "phantoms": [
        "Phantom Night|Phantoms circle above you, even if you slept.",
        "Phantom Gecesi|Uyumuş olsan bile phantomlar tepende döner.",
        "Phantomnacht|Phantome kreisen über dir, auch wenn du geschlafen hast.",
        "Noche de Phantoms|Los phantoms vuelan sobre ti, aunque hayas dormido.",
        "Nuit des Phantoms|Des phantoms tournent au-dessus de toi, même si tu as dormi.",
        "Noite de Phantoms|Phantoms voam sobre você, mesmo que tenha dormido.",
        "Ночь фантомов|Фантомы кружат над тобой, даже если ты спал."],
    "witch": [
        "Witch's Visit|A witch comes to see who threw the die. (Witches sometimes carry dice...)",
        "Cadı Ziyareti|Zarı kimin attığını görmeye bir cadı gelir. (Cadılar bazen zar taşır...)",
        "Hexenbesuch|Eine Hexe will sehen, wer gewürfelt hat. (Hexen tragen manchmal Würfel...)",
        "Visita de la Bruja|Una bruja viene a ver quién lanzó. (Las brujas a veces llevan dados...)",
        "Visite de la Sorcière|Une sorcière vient voir qui a lancé. (Elles portent parfois des dés...)",
        "Visita da Bruxa|Uma bruxa vem ver quem jogou. (Bruxas às vezes carregam dados...)",
        "Визит ведьмы|Ведьма пришла посмотреть, кто бросил. (Ведьмы иногда носят кости...)"],
    "blind": [
        "Blind Luck|The world goes dark, and something whispers in the caves.",
        "Kör Talih|Dünya kararır ve mağaralarda bir şey fısıldar.",
        "Blindes Glück|Die Welt wird dunkel und etwas flüstert in den Höhlen.",
        "Suerte Ciega|El mundo se oscurece y algo susurra en las cuevas.",
        "Chance Aveugle|Le monde s'assombrit et quelque chose chuchote dans les grottes.",
        "Sorte Cega|O mundo escurece e algo sussurra nas cavernas.",
        "Слепая удача|Мир темнеет, и в пещерах что-то шепчет."],
    "rust": [
        "Rust|The tool in your hand ages years in a moment (it will not break).",
        "Körelmiş Alet|Elindeki alet bir anda yıllarca yaşlanır (kırılmaz).",
        "Rost|Das Werkzeug in deiner Hand altert um Jahre (es zerbricht nicht).",
        "Óxido|La herramienta en tu mano envejece años (no se rompe).",
        "Rouille|L'outil dans ta main vieillit de plusieurs années (il ne casse pas).",
        "Ferrugem|A ferramenta na sua mão envelhece anos (não quebra).",
        "Ржавчина|Инструмент в руке стареет на годы (не сломается)."],
    "thief": [
        "The Thief|Something steals an item and hides it far away. Follow the trail!",
        "Kayıp Eşya|Bir şey eşyanı çalıp uzağa saklar. İzi takip et!",
        "Der Dieb|Etwas stiehlt einen Gegenstand und versteckt ihn weit weg. Folge der Spur!",
        "El Ladrón|Algo roba un objeto y lo esconde lejos. ¡Sigue el rastro!",
        "Le Voleur|Quelque chose vole un objet et le cache loin. Suis la piste !",
        "O Ladrão|Algo rouba um item e esconde longe. Siga o rastro!",
        "Вор|Что-то крадёт предмет и прячет далеко. Иди по следу!"],

    # ---------------------------------------------------------------- 9-12: oddities
    "sky": [
        "Sky Voyage|Up you go! Then slowly, slowly down.", "Gök Yolculuğu|Yukarı! Sonra yavaşça, yavaşça aşağı.",
        "Himmelsreise|Ab nach oben! Dann ganz langsam runter.", "Viaje al Cielo|¡Arriba! Luego despacio, abajo.",
        "Voyage Céleste|En haut ! Puis lentement en bas.", "Viagem ao Céu|Para cima! Depois devagar, para baixo.",
        "Небесное путешествие|Вверх! А потом медленно вниз."],
    "travel": [
        "Lost Traveller|The die throws you somewhere far away. Where? Who knows.",
        "Kayıp Yolcu|Zar seni uzak bir yere fırlatır. Nereye? Kim bilir.",
        "Verlorener Reisender|Der Würfel wirft dich weit weg. Wohin? Wer weiß.",
        "Viajero Perdido|El dado te lanza lejos. ¿Adónde? Quién sabe.",
        "Voyageur Égaré|Le dé t'envoie loin. Où ? Qui sait.",
        "Viajante Perdido|O dado te joga para longe. Para onde? Quem sabe.",
        "Заблудший путник|Кость забрасывает тебя далеко. Куда? Кто знает."],
    "chickens": [
        "Chicken Rain|It is raining chickens. Why? The die said so.",
        "Tavuk Yağmuru|Gökten tavuk yağıyor. Neden? Zar öyle istedi.",
        "Hühnerregen|Es regnet Hühner. Warum? Der Würfel will es so.",
        "Lluvia de Pollos|Llueven pollos. ¿Por qué? Lo dijo el dado.",
        "Pluie de Poulets|Il pleut des poulets. Pourquoi ? Le dé l'a dit.",
        "Chuva de Galinhas|Chovem galinhas. Por quê? O dado quis.",
        "Куриный дождь|С неба падают куры. Почему? Так решила кость."],
    "blink": [
        "Ender Step|You blink ten blocks ahead.", "Ender Adımı|Göz açıp kapayıncaya kadar on blok ileri ışınlanırsın.",
        "Enderschritt|Du springst zehn Blöcke nach vorn.", "Paso de Ender|Te teletransportas diez bloques adelante.",
        "Pas de l'Ender|Tu te téléportes dix blocs plus loin.", "Passo do Ender|Você se teleporta dez blocos à frente.",
        "Шаг Края|Ты переносишься на десять блоков вперёд."],
    "swap": [
        "Swap|You trade places with the nearest creature.", "Yer Değiştirme|En yakındaki yaratıkla yer değiştirirsin.",
        "Platztausch|Du tauschst den Platz mit dem nächsten Wesen.", "Intercambio|Cambias de lugar con la criatura más cercana.",
        "Échange|Tu échanges ta place avec la créature la plus proche.", "Troca|Você troca de lugar com a criatura mais próxima.",
        "Обмен|Ты меняешься местами с ближайшим существом."],
    "reroll": [
        "Roll Again|The die is not happy with that. It jumps up and rolls again.",
        "Tekrar At|Zar bu sonucu beğenmez. Havaya sıçrar ve yeniden yuvarlanır.",
        "Nochmal|Der Würfel ist nicht zufrieden. Er springt hoch und rollt erneut.",
        "Otra Vez|Al dado no le gusta. Salta y vuelve a rodar.",
        "Encore|Le dé n'est pas content. Il saute et roule à nouveau.",
        "De Novo|O dado não gostou. Ele pula e rola de novo.",
        "Ещё раз|Кости не нравится результат. Она подпрыгивает и катится снова."],
    "timeskip": [
        "Time Skip|Half a day passes in the blink of an eye.", "Zaman Atlaması|Yarım gün göz açıp kapayıncaya kadar geçer.",
        "Zeitsprung|Ein halber Tag vergeht im Nu.", "Salto en el Tiempo|Medio día pasa en un parpadeo.",
        "Saut dans le Temps|Une demi-journée passe en un clin d'œil.", "Salto no Tempo|Meio dia passa num piscar de olhos.",
        "Скачок времени|Полдня проходит в мгновение ока."],
    "storm": [
        "Storm Call|The sky turns black and lightning falls all around.",
        "Fırtına Çağrısı|Gökyüzü kararır ve her yana yıldırım düşer.",
        "Sturmruf|Der Himmel wird schwarz und überall schlagen Blitze ein.",
        "Llamada de Tormenta|El cielo se ennegrece y caen rayos alrededor.",
        "Appel de l'Orage|Le ciel noircit et la foudre tombe tout autour.",
        "Chamado da Tempestade|O céu escurece e raios caem ao redor.",
        "Зов бури|Небо чернеет, вокруг бьют молнии."],
    "disco": [
        "Disco Time|Music, confetti, and the world spins. Dance!", "Disko Zamanı|Müzik, konfeti ve dünya dönüyor. Dans et!",
        "Disco-Zeit|Musik, Konfetti und die Welt dreht sich. Tanz!", "Hora Disco|Música, confeti y el mundo gira. ¡Baila!",
        "C'est Disco|Musique, confettis et le monde tourne. Danse !", "Hora da Discoteca|Música, confete e o mundo gira. Dance!",
        "Дискотека|Музыка, конфетти, и мир кружится. Танцуй!"],
    "pumpkin": [
        "Pumpkin Head|A pumpkin lands on your head. Your helmet goes to your bag.",
        "Balkabağı Kafa|Kafana bir balkabağı oturur. Miğferin çantana geçer.",
        "Kürbiskopf|Ein Kürbis landet auf deinem Kopf. Dein Helm kommt ins Inventar.",
        "Cabeza de Calabaza|Una calabaza cae en tu cabeza. Tu casco va al inventario.",
        "Tête de Citrouille|Une citrouille sur ta tête. Ton casque va dans ton sac.",
        "Cabeça de Abóbora|Uma abóbora cai na sua cabeça. O capacete vai para o inventário.",
        "Тыквенная голова|На голову падает тыква. Шлем — в инвентарь."],
    "fakecreeper": [
        "Fake Creeper|Ssssss... behind you! (Just kidding.)", "Sahte Creeper|Ssssss... arkanda! (Şakaydı.)",
        "Falscher Creeper|Ssssss... hinter dir! (Nur Spaß.)", "Creeper Falso|Ssssss... ¡detrás de ti! (Es broma.)",
        "Faux Creeper|Ssssss... derrière toi ! (C'est une blague.)", "Creeper Falso|Ssssss... atrás de você! (Brincadeira.)",
        "Ложный крипер|Шшшшш... сзади! (Шутка.)"],
    "garden": [
        "Flower Garden|Flowers spring up all around you.", "Çiçek Bahçesi|Etrafında çiçekler fışkırır.",
        "Blumengarten|Überall um dich wachsen Blumen.", "Jardín de Flores|Brotan flores a tu alrededor.",
        "Jardin Fleuri|Des fleurs poussent tout autour de toi.", "Jardim Florido|Flores brotam ao seu redor.",
        "Цветочный сад|Вокруг тебя распускаются цветы."],
    "fish": [
        "Fish Rain|Fish fall from the sky and flop about.", "Balık Yağmuru|Gökten balıklar yağar ve çırpınır.",
        "Fischregen|Fische fallen vom Himmel und zappeln.", "Lluvia de Peces|Caen peces del cielo y se agitan.",
        "Pluie de Poissons|Des poissons tombent du ciel et frétillent.", "Chuva de Peixes|Peixes caem do céu e se debatem.",
        "Рыбный дождь|С неба падают рыбы и бьются на земле."],
    "frogs": [
        "Frog Choir|A choir of frogs comes to sing for you.", "Kurbağa Korosu|Bir kurbağa korosu sana şarkı söylemeye gelir.",
        "Froschchor|Ein Froschchor singt für dich.", "Coro de Ranas|Un coro de ranas viene a cantarte.",
        "Chorale de Grenouilles|Une chorale de grenouilles chante pour toi.", "Coral de Sapos|Um coral de sapos vem cantar para você.",
        "Лягушачий хор|Хор лягушек поёт для тебя."],
    "birthday": [
        "Happy Birthday|Is it your birthday? The die thinks so: cake, music and confetti.",
        "Doğum Günü|Doğum günün mü? Zar öyle düşünüyor: pasta, müzik ve konfeti.",
        "Alles Gute|Hast du Geburtstag? Der Würfel glaubt es: Kuchen, Musik, Konfetti.",
        "Feliz Cumpleaños|¿Es tu cumpleaños? El dado cree que sí: tarta, música y confeti.",
        "Joyeux Anniversaire|C'est ton anniversaire ? Le dé le croit : gâteau, musique, confettis.",
        "Feliz Aniversário|É seu aniversário? O dado acha que sim: bolo, música e confete.",
        "С днём рождения|У тебя день рождения? Кость так думает: торт, музыка, конфетти."],

    # ---------------------------------------------------------------- 13-16: rewards
    "wind": [
        "Wind Feet|Run like the wind and jump like a rabbit for a minute.",
        "Rüzgâr Ayakları|Bir dakika rüzgâr gibi koş, tavşan gibi zıpla.",
        "Windfüße|Eine Minute laufen wie der Wind, springen wie ein Hase.",
        "Pies de Viento|Un minuto corres como el viento y saltas como un conejo.",
        "Pieds de Vent|Une minute, cours comme le vent et saute comme un lapin.",
        "Pés de Vento|Um minuto correndo como o vento e pulando como um coelho.",
        "Ноги ветра|Минуту бегай как ветер и прыгай как кролик."],
    "feast": [
        "Feast|A fountain of food bursts from the die.", "Bereket Sofrası|Zardan bir yemek çeşmesi fışkırır.",
        "Festmahl|Aus dem Würfel sprudelt Essen.", "Banquete|Del dado brota una fuente de comida.",
        "Festin|Une fontaine de nourriture jaillit du dé.", "Banquete|Uma fonte de comida jorra do dado.",
        "Пир|Из кости бьёт фонтан еды."],
    "wisdom": [
        "Rain of Wisdom|Experience orbs pour down on you.", "Bilgelik Yağmuru|Üstüne tecrübe küreleri yağar.",
        "Regen der Weisheit|Erfahrungskugeln regnen auf dich.", "Lluvia de Sabiduría|Te llueven orbes de experiencia.",
        "Pluie de Sagesse|Des orbes d'expérience pleuvent.", "Chuva de Sabedoria|Orbes de experiência chovem em você.",
        "Дождь мудрости|На тебя сыплются сферы опыта."],
    "miner": [
        "Miner's Pouch|Iron, gold, emeralds, lapis and redstone.", "Madenci Kesesi|Demir, altın, zümrüt, lapis ve kızıltaş.",
        "Bergmannsbeutel|Eisen, Gold, Smaragde, Lapis und Redstone.", "Bolsa del Minero|Hierro, oro, esmeraldas, lapislázuli y redstone.",
        "Bourse du Mineur|Fer, or, émeraudes, lapis et redstone.", "Bolsa do Minerador|Ferro, ouro, esmeraldas, lápis e redstone.",
        "Кошель шахтёра|Железо, золото, изумруды, лазурит и редстоун."],
    "steed": [
        "Loyal Steed|A tame horse and a saddle.", "Sadık At|Evcil bir at ve bir eyer.",
        "Treues Ross|Ein zahmes Pferd und ein Sattel.", "Corcel Leal|Un caballo domado y una silla.",
        "Fidèle Destrier|Un cheval apprivoisé et une selle.", "Corcel Leal|Um cavalo domado e uma sela.",
        "Верный конь|Приручённый конь и седло."],
    "golem": [
        "Iron Guardian|An iron golem rises to protect you.", "Demir Bekçi|Seni korumak için bir demir golem doğar.",
        "Eiserner Wächter|Ein Eisengolem erhebt sich, um dich zu schützen.", "Guardián de Hierro|Un gólem de hierro surge para protegerte.",
        "Gardien de Fer|Un golem de fer se lève pour te protéger.", "Guardião de Ferro|Um golem de ferro surge para te proteger.",
        "Железный страж|Железный голем встаёт на твою защиту."],
    "sea": [
        "Gift of the Sea|Breathe water and see in the dark for five minutes.",
        "Deniz Lütfu|Beş dakika boyunca su altında nefes al ve karanlıkta gör.",
        "Geschenk des Meeres|Fünf Minuten Wasser atmen und im Dunkeln sehen.",
        "Don del Mar|Respira bajo el agua y ve en la oscuridad cinco minutos.",
        "Don de la Mer|Respire sous l'eau et vois dans le noir cinq minutes.",
        "Dom do Mar|Respire na água e veja no escuro por cinco minutos.",
        "Дар моря|Пять минут дыши под водой и видь в темноте."],
    "chest": [
        "Hidden Chest|A chest bursts out of the ground beside you. What is inside?",
        "Gizli Sandık|Yanında yerden bir sandık fırlar. İçinde ne var?",
        "Versteckte Truhe|Neben dir bricht eine Truhe aus dem Boden. Was ist drin?",
        "Cofre Oculto|Un cofre brota del suelo a tu lado. ¿Qué habrá dentro?",
        "Coffre Caché|Un coffre jaillit du sol à côté de toi. Qu'y a-t-il dedans ?",
        "Baú Escondido|Um baú surge do chão ao seu lado. O que tem dentro?",
        "Тайный сундук|Рядом из земли вырывается сундук. Что внутри?"],
    "wood": [
        "Woodcutter's Bundle|Logs, planks and saplings.", "Oduncu Kesesi|Kütükler, tahtalar ve fidanlar.",
        "Holzfällerbündel|Stämme, Bretter und Setzlinge.", "Fardo del Leñador|Troncos, tablas y brotes.",
        "Fagot du Bûcheron|Bûches, planches et pousses.", "Feixe do Lenhador|Troncos, tábuas e mudas.",
        "Вязанка дровосека|Брёвна, доски и саженцы."],
    "pig": [
        "Pig Rider|A saddled pig and a carrot on a stick. Yee-haw!",
        "Domuz Binicisi|Eyerli bir domuz ve çubuklu havuç. Hadi bakalım!",
        "Schweinereiter|Ein gesatteltes Schwein und eine Karottenangel. Juhu!",
        "Jinete de Cerdo|Un cerdo ensillado y una zanahoria con palo. ¡Yija!",
        "Cavalier Porcin|Un cochon sellé et une carotte sur un bâton. Hue !",
        "Cavaleiro de Porco|Um porco selado e uma cenoura no palito. Iiirrá!",
        "Наездник свиньи|Осёдланная свинья и морковь на удочке. Йии-ха!"],
    "snow": [
        "Snow Guards|Two snow golems guard you.", "Kar Bekçileri|İki kardan adam seni korur.",
        "Schneewächter|Zwei Schneegolems bewachen dich.", "Guardias de Nieve|Dos gólems de nieve te protegen.",
        "Gardes de Neige|Deux golems de neige te gardent.", "Guardas de Neve|Dois golems de neve te protegem.",
        "Снежная стража|Два снежных голема охраняют тебя."],
    "honey": [
        "Honey Feast|Honey bottles, honeycomb and the hum of bees.", "Bal Ziyafeti|Bal şişeleri, petek ve arı vızıltısı.",
        "Honigfest|Honigflaschen, Waben und Bienengesumm.", "Festín de Miel|Botellas de miel, panal y zumbido de abejas.",
        "Festin de Miel|Pots de miel, rayons et bourdonnement.", "Festa do Mel|Garrafas de mel, favo e zumbido de abelhas.",
        "Медовый пир|Бутылки мёда, соты и жужжание пчёл."],

    # ---------------------------------------------------------------- 17-19: great rewards
    "war": [
        "Blessing of War|Full health, strength, resistance and regeneration.", "Savaş Tanrısı|Tam can, güç, direnç ve yenilenme.",
        "Segen des Krieges|Volle Gesundheit, Stärke, Resistenz, Regeneration.", "Bendición de la Guerra|Salud completa, fuerza, resistencia y regeneración.",
        "Bénédiction de la Guerre|Santé pleine, force, résistance, régénération.", "Bênção da Guerra|Vida cheia, força, resistência e regeneração.",
        "Благословение войны|Полное здоровье, сила, защита, регенерация."],
    "gift": [
        "Enchanted Gift|A piece of enchanted diamond gear.", "Büyülü Hediye|Büyülü bir elmas ekipman.",
        "Verzaubertes Geschenk|Ein verzaubertes Diamantteil.", "Regalo Encantado|Un equipo de diamante encantado.",
        "Cadeau Enchanté|Un équipement en diamant enchanté.", "Presente Encantado|Um equipamento de diamante encantado.",
        "Зачарованный дар|Зачарованное алмазное снаряжение."],
    "diamonds": [
        "Diamond Rain|Diamonds fall from the sky.", "Elmas Yağmuru|Gökten elmas yağar.", "Diamantenregen|Diamanten fallen vom Himmel.",
        "Lluvia de Diamantes|Caen diamantes del cielo.", "Pluie de Diamants|Des diamants tombent du ciel.",
        "Chuva de Diamantes|Diamantes caem do céu.", "Алмазный дождь|С неба падают алмазы."],
    "emeralds": [
        "Emerald Fountain|A fountain of emeralds. The villagers will love you.", "Zümrüt Çeşmesi|Bir zümrüt çeşmesi. Köylüler sana bayılacak.",
        "Smaragdbrunnen|Ein Smaragdbrunnen. Die Dorfbewohner werden dich lieben.", "Fuente de Esmeraldas|Una fuente de esmeraldas. Los aldeanos te amarán.",
        "Fontaine d'Émeraudes|Une fontaine d'émeraudes. Les villageois vont t'adorer.", "Fonte de Esmeraldas|Uma fonte de esmeraldas. Os aldeões vão te amar.",
        "Изумрудный фонтан|Фонтан изумрудов. Жители тебя полюбят."],
    "crown": [
        "Dice King's Crown|A golden crown with the best protection there is.", "Zar Kralının Tacı|En iyi korumayla büyülenmiş altın bir taç.",
        "Krone des Würfelkönigs|Eine goldene Krone mit dem besten Schutz.", "Corona del Rey Dado|Una corona de oro con la mejor protección.",
        "Couronne du Roi des Dés|Une couronne d'or avec la meilleure protection.", "Coroa do Rei dos Dados|Uma coroa de ouro com a melhor proteção.",
        "Корона короля костей|Золотая корона с лучшей защитой."],
    "debris": [
        "Ancient Remains|Ancient debris and netherite scrap, straight from the Nether.", "Kadim Kalıntı|Doğrudan Nether'dan kadim kalıntı ve netherit hurdası.",
        "Uralte Überreste|Antiker Schutt und Netheritplatten, direkt aus dem Nether.", "Restos Antiguos|Escombros ancestrales y chatarra de netherita.",
        "Vestiges Antiques|Débris antiques et fragments de netherite.", "Restos Antigos|Detritos ancestrais e sucata de netherita.",
        "Древние обломки|Древние обломки и незеритовый лом прямо из Незера."],
    "enchanting": [
        "Wizard's Kit|An enchanting table, bookshelves, lapis and levels.", "Büyücü Seti|Büyü masası, kitaplıklar, lapis ve seviye.",
        "Zaubererset|Zaubertisch, Bücherregale, Lapis und Level.", "Kit del Mago|Mesa de encantamientos, librerías, lapislázuli y niveles.",
        "Kit du Sorcier|Table d'enchantement, bibliothèques, lapis et niveaux.", "Kit do Mago|Mesa de encantamento, estantes, lápis e níveis.",
        "Набор чародея|Стол зачарования, книжные полки, лазурит и уровни."],
    "lucky": [
        "Lucky Streak|Your next three throws get +3.", "Şanslı Seri|Sonraki üç atışın +3 ile başlar.",
        "Glückssträhne|Deine nächsten drei Würfe bekommen +3.", "Racha de Suerte|Tus tres próximas tiradas tienen +3.",
        "Série Chanceuse|Tes trois prochains lancers ont +3.", "Maré de Sorte|Suas próximas três jogadas têm +3.",
        "Полоса удачи|Следующие три броска получают +3."],
    "dragonblade": [
        "Dragon Blade|A diamond sword that burns: sharpness V and fire aspect.", "Ejder Kılıcı|Yakan bir elmas kılıç: keskinlik V ve ateş.",
        "Drachenklinge|Ein brennendes Diamantschwert: Schärfe V und Verbrennung.", "Hoja de Dragón|Una espada de diamante ardiente: filo V y aspecto ígneo.",
        "Lame du Dragon|Une épée de diamant brûlante : tranchant V et aura de feu.", "Lâmina do Dragão|Uma espada de diamante ardente: afiação V e aspecto flamejante.",
        "Клинок дракона|Пылающий алмазный меч: острота V и заговор огня."],

    # ---------------------------------------------------------------- 20: miracles
    "lord": [
        "Lord of the Dice|A totem, an enchanted golden apple, a treasure and luck.", "Zarların Efendisi|Bir totem, büyülü altın elma, bir hazine ve şans.",
        "Herr der Würfel|Ein Totem, ein verzauberter goldener Apfel, ein Schatz und Glück.", "Señor de los Dados|Un tótem, una manzana dorada encantada, un tesoro y suerte.",
        "Seigneur des Dés|Un totem, une pomme dorée enchantée, un trésor et de la chance.", "Senhor dos Dados|Um totem, uma maçã dourada encantada, um tesouro e sorte.",
        "Повелитель костей|Тотем, зачарованное золотое яблоко, сокровище и удача."],
    "flight": [
        "Gift of Flight|Elytra and a stack of rockets. The sky is yours.", "Uçuş Lütfu|Elytra ve bir deste roket. Gökyüzü senin.",
        "Gabe des Fluges|Elytren und Raketen. Der Himmel gehört dir.", "Don del Vuelo|Élitros y cohetes. El cielo es tuyo.",
        "Don du Vol|Des élytres et des fusées. Le ciel est à toi.", "Dom do Voo|Élitros e foguetes. O céu é seu.",
        "Дар полёта|Элитры и ракеты. Небо твоё."],
    "immortal": [
        "Immortality|Two totems, and for a minute nothing can hurt you.", "Ölümsüzlük|İki totem ve bir dakika boyunca hiçbir şey sana zarar veremez.",
        "Unsterblichkeit|Zwei Totems, und eine Minute lang kann dir nichts schaden.", "Inmortalidad|Dos tótems, y durante un minuto nada te daña.",
        "Immortalité|Deux totems, et pendant une minute rien ne te blesse.", "Imortalidade|Dois totens, e por um minuto nada te fere.",
        "Бессмертие|Два тотема, и минуту ничто не может тебя ранить."],
    "hoard": [
        "Dragon's Hoard|Netherite, diamonds and gold blocks pour out.", "Ejder Hazinesi|Netherit, elmas ve altın bloklar saçılır.",
        "Drachenhort|Netherit, Diamanten und Goldblöcke strömen heraus.", "Tesoro del Dragón|Salen netherita, diamantes y bloques de oro.",
        "Trésor du Dragon|Netherite, diamants et blocs d'or jaillissent.", "Tesouro do Dragão|Netherita, diamantes e blocos de ouro jorram.",
        "Клад дракона|Незерит, алмазы и золотые блоки сыплются наружу."],
    "hero": [
        "Village Hero|Villagers sell to you for almost nothing, and emerald blocks rain down.",
        "Köyün Kahramanı|Köylüler sana neredeyse bedavaya satar ve zümrüt bloklar yağar.",
        "Held des Dorfes|Dorfbewohner verkaufen dir fast umsonst, und Smaragdblöcke regnen.",
        "Héroe de la Aldea|Los aldeanos te venden casi gratis y llueven bloques de esmeralda.",
        "Héros du Village|Les villageois te vendent presque gratuitement et des blocs d'émeraude pleuvent.",
        "Herói da Vila|Aldeões vendem quase de graça e chovem blocos de esmeralda.",
        "Герой деревни|Жители продают почти даром, а с неба падают изумрудные блоки."],
}

# the old numbered outcomes (version 1) and what they are now: a journal from the old version keeps its pages
OLD = ["curse", "tnt", "spiders", "chaos", "burn", "lead", "hunger", "silverfish", "sky", "travel", "chickens", "steed",
       "wind", "feast", "wisdom", "miner", "war", "gift", "diamonds", "lord"]

for k, v in O.items():
    assert len(v) == 7, k
    for s in v:
        assert s.count("|") == 1, (k, s)
