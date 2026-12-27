package com.krolasyon.golazo.sim;

/** National sides and clubs, all with made-up squads. Written by tools/teams.py: change it there. Colours are 0xRRGGBB. */
public enum Team {
    TURKIYE("Türkiye", "TÜR", 83, 0xD90F1B, 0xF7F7F7, 0xF7F7F7, "011010", false, "Kaya,Demirci,Aksoy,Yıldız,Toprak,Çınar,Ergün,Soylu,Bozkurt,Şahinoğlu,Alkan"),
    BRAZIL("Brezilya", "BRE", 87, 0xFFD90F, 0x0B8F45, 0x2146A8, "123021", false, "Moreira,Tavares,Queiroz,Bastos,Rezende,Campelo,Amaral,Nogueira,Vidal,Santoro,Peixoto"),
    ARGENTINA("Arjantin", "ARJ", 88, 0xF7F7F7, 0x78B4E2, 0x1B2350, "010010", false, "Quiroga,Benitez,Ledesma,Ocampo,Villalba,Ferreyra,Godoy,Peralta,Sosa,Maidana,Luna"),
    FRANCE("Fransa", "FRA", 88, 0x1D2E6E, 0xC8102E, 0xF7F7F7, "302310", false, "Garnier,Lemaire,Dubreuil,Marchand,Faye,Rousseau,Colin,Perrin,Diakite,Moulin,Renard"),
    GERMANY("Almanya", "ALM", 85, 0xF7F7F7, 0x151515, 0x20342B, "002001", false, "Brandt,Vogel,Lindner,Kessler,Hartmann,Seidel,Winkler,Ziegler,Arnold,Krause,Busch"),
    SPAIN("İspanya", "İSP", 88, 0xC1121F, 0xFFC61A, 0xBFE3E8, "010110", false, "Herrero,Campos,Ibarra,Montes,Vega,Cano,Prieto,Lozano,Marin,Pascual,Rubio"),
    ENGLAND("İngiltere", "İNG", 87, 0xF7F7F7, 0x1B2A5B, 0xB3152A, "020300", false, "Holloway,Barton,Whitfield,Ashby,Marlow,Pearce,Kendall,Thorne,Redman,Hales,Colby"),
    ITALY("İtalya", "İTA", 85, 0x1B5DBE, 0xF7F7F7, 0xF7F7F7, "010010", false, "Ferrante,Bellini,Rinaldi,Grasso,Longo,Marchetti,Galli,Serra,Fontana,Villa,Conti"),
    PORTUGAL("Portekiz", "POR", 87, 0xB3122A, 0xF2C230, 0xF7F7F7, "102110", false, "Almada,Pinheiro,Macedo,Lacerda,Teles,Antunes,Barreto,Faria,Seixas,Brandao,Leitao"),
    NETHERLANDS("Hollanda", "HOL", 86, 0xFF6A00, 0x151515, 0x1E3F8F, "003020", false, "Visser,Mulder,Dekker,Bakker,Hoekstra,Smit,Kuiper,Postma,Vermeer,Brouwer,Jansma"),
    JAPAN("Japonya", "JAP", 81, 0x1B2C94, 0xF7F7F7, 0xF7F7F7, "000000", false, "Arakawa,Fujii,Ishida,Kawano,Morita,Nomura,Okabe,Sakai,Tachi,Uehara,Yoshino"),
    NIGERIA("Nijerya", "NİJ", 80, 0x0E9A52, 0xF7F7F7, 0xF7F7F7, "333333", false, "Adeyemi,Balogun,Chukwu,Danjuma,Eze,Falade,Ibekwe,Nwosu,Okoro,Salami,Uzor"),
    CROATIA("Hırvatistan", "HIR", 84, 0xF7F7F7, 0xE0182D, 0x1A2466, "000100", false, "Babic,Horvatin,Juric,Kolar,Lovric,Maras,Novosel,Pavlin,Radman,Simic,Vukas"),
    BELGIUM("Belçika", "BEL", 84, 0xC4122E, 0xF5C518, 0xBFE1F2, "030201", false, "Claes,Maes,Jacobs,Wouters,Goossens,Lambert,Dubois,Peeters,Mbala,Hermans,Leclercq"),
    MOROCCO("Fas", "FAS", 84, 0xB91329, 0x0B7A45, 0xF7F7F7, "112121", false, "Alaoui,Bennani,Chraibi,Daoudi,Fassi,Guerraoui,Hamdi,Idrissi,Lahlou,Mansouri,Tazi"),
    URUGUAY("Uruguay", "URU", 83, 0x6FB7E9, 0xF7F7F7, 0xF7F7F7, "010100", false, "Acosta,Bentos,Cabrera,Duarte,Etcheverry,Furtado,Laxague,Olivera,Pintos,Recoba,Silvera"),
    MEXICO("Meksika", "MEK", 81, 0x0B6B45, 0xC8102E, 0x5A0E22, "121111", false, "Aguirre,Barragan,Cisneros,Dominguez,Escobedo,Fierro,Galindo,Huerta,Iturbe,Jaramillo,Lozada"),
    USA("ABD", "ABD", 80, 0xF7F7F7, 0xBF1E3A, 0x1B2B5C, "032010", false, "Anders,Bowers,Carver,Dalton,Easton,Foster,Grady,Hudson,Irving,Keller,Lawson"),
    KOREA("Güney Kore", "KOR", 81, 0xD8202E, 0x151515, 0xF7F7F7, "000000", false, "Ahn,Baek,Cho,Han,Jang,Kwon,Lim,Moon,Noh,Seo,Yoon"),
    SENEGAL("Senegal", "SEN", 82, 0xF7F7F7, 0x0E8A4C, 0x0E8A4C, "333333", false, "Badji,Cisse,Diallo,Fall,Gaye,Kane,Lo,Mbaye,Ndour,Sarr,Thiam"),
    EGYPT("Mısır", "MIS", 80, 0xC21A2C, 0x151515, 0xF7F7F7, "121221", false, "Abdallah,Bakr,Darwish,Fathy,Gaber,Hegazy,Khalil,Lotfy,Mansour,Nabil,Shawky"),
    POLAND("Polonya", "POL", 80, 0xF7F7F7, 0xD4213D, 0xD4213D, "000000", false, "Adamski,Baran,Cieslak,Dudek,Gorski,Jaworski,Kubiak,Lis,Malec,Sikora,Wrona"),
    BOGAZ_ASLANLARI("Boğaz Aslanları", "ASL", 82, 0xA31621, 0xF9A51A, 0x1A1A1E, "013021", true, "Taşkın,Akbulut,Diarra,Ünal,Sezer,Korhan,Mertens,Ayaz,Çelikel,Osimba,Yaman"),
    KADIKOY_KANARYALARI("Kadıköy Kanaryaları", "KAN", 82, 0xFFD51F, 0x14225C, 0x14225C, "010213", true, "Eralp,Güneri,Sarıca,Djalo,Oktay,Tunç,Fredo,Akman,Szalan,Dzekic,Uçar"),
    KARA_KARTALLAR("Kara Kartallar", "KRT", 80, 0xF7F7F7, 0x151515, 0x151515, "010320", true, "Destan,Uysal,Colley,Tosun,Keskin,Gedik,Salih,Rashica,Muci,Aboubak,Ghezza"),
    KARADENIZ_FIRTINASI("Karadeniz Fırtınası", "KRD", 79, 0x7A1230, 0x5BB5E8, 0xF7F7F7, "000120", true, "Uğurcan,Bosnak,Denswin,Hüsrev,Elmas,Bakase,Abdülkadir,Visca,Trezer,Onuach,Bardhin"),
    IZMIR_KORFEZ("İzmir Körfez", "İZM", 76, 0xE8262C, 0xFFD400, 0xF7F7F7, "010010", true, "Arda,Beşik,Ceylan,Doğru,Esen,Fidan,Gezgin,Harman,İpek,Koral,Limoncu"),
    BASKENT("Başkent Kulübü", "BŞK", 76, 0x2447A8, 0xF39019, 0xF7F7F7, "011020", true, "Pala,Reis,Sancak,Tekin,Uslu,Varol,Yiğit,Zorlu,Akça,Batur,Cansız"),
    MADRID_KRALIYET("Madrid Kraliyet", "MAD", 89, 0xF7F7F7, 0xC9A227, 0x2B1D52, "013230", true, "Cortes,Carvalo,Milito,Rudez,Mendi,Valver,Tchoua,Belling,Rodrigan,Mbarek,Vinicio"),
    BARSELONA_KIZILMAVI("Barselona", "BAR", 88, 0x1B3E8F, 0xA51C36, 0xF4C430, "012110", true, "Terrats,Kounet,Araus,Cubarro,Baldes,Pedrol,Jongen,Gavier,Rafino,Lewan,Yamin"),
    MANCHESTER_KIRMIZI("Manchester Kırmızı", "MNK", 84, 0xD01A28, 0xF7F7F7, 0x101828, "032010", true, "Onanga,Dalton,Varran,Martins,Shawley,Casemir,Mainor,Fernand,Garnach,Hojlin,Rashfield"),
    MANCHESTER_MAVI("Manchester Mavi", "MNM", 89, 0x7CC0EE, 0xF7F7F7, 0x6A1330, "002110", true, "Ederley,Walkins,Diazar,Stoner,Gvardin,Rodrin,Bruyns,Bernat,Fodder,Halland,Dokun"),
    MERSEY("Mersey Kızılları", "MER", 88, 0xB4101F, 0xF1D9A0, 0x0E6B62, "013020", true, "Alissen,Arnolds,Konatin,Dijkman,Robertsen,Allister,Szobol,Gravin,Salahi,Nunesh,Diazo"),
    KUZEY_LONDRA("Kuzey Londra Topçuları", "KLT", 87, 0xE01B26, 0xF7F7F7, 0xF2E14C, "032100", true, "Rayan,Whitley,Salibar,Gabrielo,Zinchen,Ricer,Odegard,Havertson,Sakar,Jesuso,Martinel"),
    BATI_LONDRA("Batı Londra Mavi", "BLM", 83, 0x1B44B8, 0xF7F7F7, 0xF7F7F7, "231030", true, "Sanchon,Jamesy,Disasin,Colwin,Cucurel,Caiced,Enzor,Palmery,Madueke,Jacksin,Mudryk"),
    MUNIH_KIRMIZI("Münih Kırmızı", "MÜN", 89, 0xD31129, 0xF7F7F7, 0x1D1D22, "030012", true, "Neuers,Kimmler,Upamek,Kimjae,Davier,Goretz,Pavlov,Musial,Olisse,Kanes,Gnabrin"),
    RUHR_SARISI("Ruhr Sarısı", "RUH", 85, 0xFDE100, 0x151515, 0x151515, "002130", true, "Kobler,Ryerson,Sulen,Schlott,Bensebar,Canoglu,Sabitz,Brandter,Adeyem,Guiras,Gittins"),
    TORINO_SIYAHBEYAZ("Torino Siyah-Beyaz", "TOR", 84, 0xF7F7F7, 0x151515, 0xF48FB1, "010201", true, "Gregori,Cambian,Bremen,Gatto,Danilson,Locatel,Thuramin,Koopman,Yildizer,Vlahos,Chiesin"),
    MILANO_KIRMIZI("Milano Kırmızı-Siyah", "MLK", 85, 0xC4162A, 0x151515, 0xF7F7F7, "032010", true, "Maignon,Calabrin,Tomorin,Thiawin,Hernan,Bennacin,Reijnder,Pulisev,Loftus,Giroudet,Leaon"),
    MILANO_MAVI("Milano Mavi-Siyah", "MLM", 87, 0x1450B4, 0x151515, 0xF7F7F7, "010302", true, "Sommers,Pavardin,Acerbin,Baston,Dimarcin,Calhanur,Barellan,Mkhitar,Dumfrey,Thuraman,Lautarin"),
    PARIS_BASKENT("Paris Başkent", "PAR", 88, 0x14264F, 0xD3172E, 0xF7F7F7, "023130", true, "Donnar,Hakimin,Marquin,Hernand,Mendesh,Vitinho,Zaire,Fabiano,Dembeley,Ramosin,Barcolin"),
    AMSTERDAM("Amsterdam", "AMS", 81, 0xF7F7F7, 0xD2122E, 0x15151A, "020310", true, "Ramajo,Rensch,Hatoman,Sutalin,Wijndal,Henders,Taylors,Berghuis,Bergwijn,Brobbeyn,Godtsen"),
    LIZBON_KARTALLARI("Lizbon Kartalları", "LİZ", 84, 0xE2231A, 0xF7F7F7, 0x1B1B20, "120110", true, "Trubinho,Bahia,Otamen,Antonio,Grimal,Florent,Neveso,Kokcuoglu,Dimario,Ramoso,Rafael"),
    BUENOS_AIRES("Buenos Aires Limanı", "BUE", 80, 0x12327A, 0xF7C51E, 0xF7C51E, "011010", true, "Romerin,Advinca,Figal,Rojoso,Fabran,Medinas,Fernandi,Zeballo,Merentin,Cavanillo,Barcon"),
    RIO_KIRMIZI("Rio Kırmızı-Siyah", "RIO", 81, 0xC8102E, 0x151515, 0xF7F7F7, "231213", true, "Rossin,Varelo,Fabrizio,Pereirao,Ayrtin,Pulgaro,Gersono,Arrasca,Everto,Pedrao,Bruneiro"),
    CREEPER_CITY("Creeper City", "CRE", 90, 0x3FAE3A, 0x101410, 0x101410, "012321", true, "Obsidiano,Granit,Bazaltin,Kobold,Deepslay,Bakırcı,Steviano,Alexis,Enderson,Warden,Pistonelli");

    public final String label, code, tones;
    public final int rating, main, second, away;
    public final boolean club;
    public final String[] names;
    public static final Team[] ALL = values();

    Team(String label, String code, int rating, int main, int second, int away, String tones, boolean club, String names) {
        this.label = label; this.code = code; this.rating = rating; this.main = main; this.second = second; this.away = away; this.tones = tones; this.club = club; this.names = names.split(",");
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** the away side changes into its second kit when the colours are too close */
    public static boolean clash(Team a, Team b) { return apart(a.main, b.main) < 150 && apart(a.main, b.away) > apart(a.main, b.main); }
    private static double apart(int a, int b) {
        double d = 0;
        for (int s = 0; s <= 16; s += 8) { int k = ((a >> s) & 255) - ((b >> s) & 255); d += k * k; }
        return Math.sqrt(d);
    }
}
