"""Every side in the game: tools/gen_data.py and gen_people.py read it, and it writes sim/Team.java. Sponsors are made up; clubs are inspired by known sides, with altered names and no crests; players' names are made up or altered."""
import os
W, B, N_ = 0xF7F7F7, 0x151515, 0x141B3C
# id, Turkish, English, code tr, code en, rating, skin tones (0 light .. 3 dark), squad, home, away  (kit: main, trim, shorts, socks, pattern, extra)
_N = [
 ('turkiye', 'Türkiye', 'Türkiye', 'TÜR', 'TUR', 83, '011010', 'Kaya,Demirci,Aksoy,Yıldız,Toprak,Çınar,Ergün,Soylu,Bozkurt,Şahinoğlu,Alkan', (0xD90F1B, W, 0xD90F1B, 0xD90F1B, 'band'), (W, 0xD90F1B, W, W, 'band')),
 ('brazil', 'Brezilya', 'Brazil', 'BRE', 'BRA', 87, '123021', 'Moreira,Tavares,Queiroz,Bastos,Rezende,Campelo,Amaral,Nogueira,Vidal,Santoro,Peixoto', (0xFFD90F, 0x0B8F45, 0x2146A8, W, 'plain'), (0x2146A8, 0xFFD90F, W, 0x2146A8, 'fade', 0x0C2C78)),
 ('argentina', 'Arjantin', 'Argentina', 'ARJ', 'ARG', 88, '010010', 'Quiroga,Benitez,Ledesma,Ocampo,Villalba,Ferreyra,Godoy,Peralta,Sosa,Maidana,Luna', (W, 0x78B4E2, B, W, 'stripes'), (0x1B2350, 0x78B4E2, 0x1B2350, 0x1B2350, 'fade', 0x5D4A9C)),
 ('france', 'Fransa', 'France', 'FRA', 'FRA', 88, '302310', 'Garnier,Lemaire,Dubreuil,Marchand,Faye,Rousseau,Colin,Perrin,Diakite,Moulin,Renard', (0x1D2E6E, 0xC8102E, W, 0xC8102E, 'thin'), (W, 0x1D2E6E, 0x1D2E6E, W, 'sash')),
 ('germany', 'Almanya', 'Germany', 'ALM', 'GER', 85, '002001', 'Brandt,Vogel,Lindner,Kessler,Hartmann,Seidel,Winkler,Ziegler,Arnold,Krause,Busch', (W, B, B, W, 'chevron'), (0x20342B, 0xD8C27A, 0x20342B, 0x20342B, 'zigzag', 0x2E4A3D)),
 ('spain', 'İspanya', 'Spain', 'İSP', 'ESP', 88, '010110', 'Herrero,Campos,Ibarra,Montes,Vega,Cano,Prieto,Lozano,Marin,Pascual,Rubio', (0xC1121F, 0xFFC61A, 0x1D2A5E, 0xC1121F, 'sides'), (0xBFE3E8, 0xC1121F, 0xBFE3E8, 0xBFE3E8, 'zigzag', 0xA8D4DC)),
 ('england', 'İngiltere', 'England', 'İNG', 'ENG', 87, '020300', 'Holloway,Barton,Whitfield,Ashby,Marlow,Pearce,Kendall,Thorne,Redman,Hales,Colby', (W, 0x1B2A5B, 0x1B2A5B, W, 'plain'), (0xB3152A, W, W, 0xB3152A, 'fade', 0x6E0B1A)),
 ('italy', 'İtalya', 'Italy', 'İTA', 'ITA', 85, '010010', 'Ferrante,Bellini,Rinaldi,Grasso,Longo,Marchetti,Galli,Serra,Fontana,Villa,Conti', (0x1B5DBE, W, W, 0x1B5DBE, 'zigzag', 0x174FA3), (W, 0x1B5DBE, 0x1B5DBE, W, 'sash')),
 ('portugal', 'Portekiz', 'Portugal', 'POR', 'POR', 87, '102110', 'Almada,Pinheiro,Macedo,Lacerda,Teles,Antunes,Barreto,Faria,Seixas,Brandao,Leitao', (0xB3122A, 0xF2C230, 0x0A6B3B, 0xB3122A, 'third', 0x0A6B3B), (W, 0x0A6B3B, W, W, 'band')),
 ('netherlands', 'Hollanda', 'Netherlands', 'HOL', 'NED', 86, '003020', 'Visser,Mulder,Dekker,Bakker,Hoekstra,Smit,Kuiper,Postma,Vermeer,Brouwer,Jansma', (0xFF6A00, B, W, 0xFF6A00, 'zigzag', 0xEE5C00), (0x1E3F8F, 0xFF6A00, 0x1E3F8F, 0x1E3F8F, 'thin')),
 ('japan', 'Japonya', 'Japan', 'JAP', 'JPN', 81, '000000', 'Arakawa,Fujii,Ishida,Kawano,Morita,Nomura,Okabe,Sakai,Tachi,Uehara,Yoshino', (0x1B2C94, W, W, 0x1B2C94, 'camo', 0x2B45C4), (W, 0xD0142C, W, W, 'centre')),
 ('nigeria', 'Nijerya', 'Nigeria', 'NİJ', 'NGA', 80, '333333', 'Adeyemi,Balogun,Chukwu,Danjuma,Eze,Falade,Ibekwe,Nwosu,Okoro,Salami,Uzor', (0x0E9A52, W, W, 0x0E9A52, 'zigzag', 0x0A6E3A), (W, 0x0E9A52, 0x0E9A52, W, 'zigzag', 0xDDEEE2)),
 ('croatia', 'Hırvatistan', 'Croatia', 'HIR', 'CRO', 84, '000100', 'Babic,Horvatin,Juric,Kolar,Lovric,Maras,Novosel,Pavlin,Radman,Simic,Vukas', (W, 0xE0182D, W, 0x1D3FA0, 'check'), (0x1A2466, 0x3C62D0, 0x1A2466, 0x1A2466, 'check')),
 ('belgium', 'Belçika', 'Belgium', 'BEL', 'BEL', 84, '030201', 'Claes,Maes,Jacobs,Wouters,Goossens,Lambert,Dubois,Peeters,Mbala,Hermans,Leclercq', (0xC4122E, 0xF5C518, B, 0xC4122E, 'fade', 0x5A0713), (0xBFE1F2, 0x6B3E26, 0xBFE1F2, 0xBFE1F2, 'plain')),
 ('morocco', 'Fas', 'Morocco', 'FAS', 'MAR', 84, '112121', 'Alaoui,Bennani,Chraibi,Daoudi,Fassi,Guerraoui,Hamdi,Idrissi,Lahlou,Mansouri,Tazi', (0xB91329, 0x0B7A45, 0x0B7A45, 0xB91329, 'centre'), (W, 0x0B7A45, W, W, 'chevron')),
 ('uruguay', 'Uruguay', 'Uruguay', 'URU', 'URU', 83, '010100', 'Acosta,Bentos,Cabrera,Duarte,Etcheverry,Furtado,Laxague,Olivera,Pintos,Recoba,Silvera', (0x6FB7E9, W, B, B, 'plain'), (W, 0x6FB7E9, W, W, 'sash')),
 ('mexico', 'Meksika', 'Mexico', 'MEK', 'MEX', 81, '121111', 'Aguirre,Barragan,Cisneros,Dominguez,Escobedo,Fierro,Galindo,Huerta,Iturbe,Jaramillo,Lozada', (0x0B6B45, 0xC8102E, W, 0xC8102E, 'camo', 0x0E7F52), (0x5A0E22, 0xD9B45A, 0x5A0E22, 0x5A0E22, 'zigzag', 0x6C1530)),
 ('usa', 'ABD', 'USA', 'ABD', 'USA', 80, '032010', 'Anders,Bowers,Carver,Dalton,Easton,Foster,Grady,Hudson,Irving,Keller,Lawson', (W, 0xBF1E3A, 0x1B2B5C, W, 'hoops'), (0x1B2B5C, 0xBF1E3A, 0x1B2B5C, 0x1B2B5C, 'third', 0xBF1E3A)),
 ('korea', 'Güney Kore', 'South Korea', 'KOR', 'KOR', 81, '000000', 'Ahn,Baek,Cho,Han,Jang,Kwon,Lim,Moon,Noh,Seo,Yoon', (0xD8202E, B, B, 0xD8202E, 'camo', 0xB51523), (W, 0xD8202E, W, W, 'thin')),
 ('senegal', 'Senegal', 'Senegal', 'SEN', 'SEN', 82, '333333', 'Badji,Cisse,Diallo,Fall,Gaye,Kane,Lo,Mbaye,Ndour,Sarr,Thiam', (W, 0x0E8A4C, W, W, 'chevron'), (0x0E8A4C, 0xF6D02F, 0x0E8A4C, 0x0E8A4C, 'chevron')),
 ('egypt', 'Mısır', 'Egypt', 'MIS', 'EGY', 80, '121221', 'Abdallah,Bakr,Darwish,Fathy,Gaber,Hegazy,Khalil,Lotfy,Mansour,Nabil,Shawky', (0xC21A2C, B, W, B, 'sides'), (W, 0xC21A2C, B, W, 'centre')),
 ('poland', 'Polonya', 'Poland', 'POL', 'POL', 80, '000000', 'Adamski,Baran,Cieslak,Dudek,Gorski,Jaworski,Kubiak,Lis,Malec,Sikora,Wrona', (W, 0xD4213D, 0xD4213D, W, 'yoke', 0xEFEFEF), (0xD4213D, W, W, 0xD4213D, 'plain')),
]
_C = [
 ('bogaz_aslanlari', 'Boğaz Aslanları', 'Bosphorus Lions', 'ASL', 'LIO', 82, '013021', 'Taşkın,Akbulut,Diarra,Ünal,Sezer,Korhan,Mertens,Ayaz,Çelikel,Osimba,Yaman', (0xA31621, 0xF9A51A, 0xA31621, 0xA31621, 'halves', 0xF9A51A), (0x1A1A1E, 0xF9A51A, 0x1A1A1E, 0x1A1A1E, 'chevron'), 'REDSTONE'),
 ('kadikoy_kanaryalari', 'Kadıköy Kanaryaları', 'Kadikoy Canaries', 'KAN', 'CAN', 82, '010213', 'Eralp,Güneri,Sarıca,Djalo,Oktay,Tunç,Fredo,Akman,Szalan,Dzekic,Uçar', (0xFFD51F, 0x14225C, W, 0xFFD51F, 'stripes'), (0x14225C, 0xFFD51F, 0x14225C, 0x14225C, 'fade', 0x0A1130), 'ELMAS'),
 ('kara_kartallar', 'Kara Kartallar', 'Black Eagles', 'KRT', 'EAG', 80, '010320', 'Destan,Uysal,Colley,Tosun,Keskin,Gedik,Salih,Rashica,Muci,Aboubak,Ghezza', (W, B, B, W, 'stripes'), (B, W, B, B, 'thin'), 'NETHERITE'),
 ('karadeniz_firtinasi', 'Karadeniz Fırtınası', 'Black Sea Storm', 'KRD', 'BSS', 79, '000120', 'Uğurcan,Bosnak,Denswin,Hüsrev,Elmas,Bakase,Abdülkadir,Visca,Trezer,Onuach,Bardhin', (0x7A1230, 0x5BB5E8, 0x7A1230, 0x7A1230, 'stripes'), (W, 0x7A1230, W, W, 'sash'), 'HAMSİ'),
 ('izmir_korfez', 'İzmir Körfez', 'Izmir Bay', 'İZM', 'IZM', 76, '010010', 'Arda,Beşik,Ceylan,Doğru,Esen,Fidan,Gezgin,Harman,İpek,Koral,Limoncu', (0xE8262C, 0xFFD400, 0xE8262C, 0xE8262C, 'hoops'), (W, 0xE8262C, W, W, 'plain'), 'BOYOZ'),
 ('baskent', 'Başkent Kulübü', 'Capital Club', 'BŞK', 'CAP', 76, '011020', 'Pala,Reis,Sancak,Tekin,Uslu,Varol,Yiğit,Zorlu,Akça,Batur,Cansız', (0x2447A8, 0xF39019, 0x2447A8, 0x2447A8, 'centre'), (W, 0x2447A8, W, W, 'third', 0xF39019), 'ANKORA'),
 ('madrid_kraliyet', 'Madrid Kraliyet', 'Madrid Royals', 'MAD', 'MAD', 89, '013230', 'Cortes,Carvalo,Milito,Rudez,Mendi,Valver,Tchoua,Belling,Rodrigan,Mbarek,Vinicio', (W, 0xC9A227, W, W, 'plain'), (0x2B1D52, 0xC9A227, 0x2B1D52, 0x2B1D52, 'camo', 0x3A2A6C), 'ENDER AIR'),
 ('barselona_kizilmavi', 'Barselona', 'Barcelona Blaugrana', 'BAR', 'BAR', 88, '012110', 'Terrats,Kounet,Araus,Cubarro,Baldes,Pedrol,Jongen,Gavier,Rafino,Lewan,Yamin', (0x1B3E8F, 0xA51C36, 0x1B3E8F, 0x1B3E8F, 'stripes'), (0xF4C430, 0x1B3E8F, 0xF4C430, 0xF4C430, 'band'), 'BEACON'),
 ('manchester_kirmizi', 'Manchester Kırmızı', 'Manchester Red', 'MNK', 'MNR', 84, '032010', 'Onanga,Dalton,Varran,Martins,Shawley,Casemir,Mainor,Fernand,Garnach,Hojlin,Rashfield', (0xD01A28, W, W, B, 'sides'), (0x101828, 0xD01A28, 0x101828, 0x101828, 'zigzag', 0x1B2A44), 'CREEPER'),
 ('manchester_mavi', 'Manchester Mavi', 'Manchester Sky', 'MNM', 'MNS', 89, '002110', 'Ederley,Walkins,Diazar,Stoner,Gvardin,Rodrin,Bruyns,Bernat,Fodder,Halland,Dokun', (0x7CC0EE, W, W, 0x7CC0EE, 'plain'), (0x6A1330, 0xF2C230, 0x6A1330, 0x6A1330, 'hoops'), 'ENDER AIR'),
 ('mersey', 'Mersey Kızılları', 'Mersey Reds', 'MER', 'MER', 88, '013020', 'Alissen,Arnolds,Konatin,Dijkman,Robertsen,Allister,Szobol,Gravin,Salahi,Nunesh,Diazo', (0xB4101F, 0xF1D9A0, 0xB4101F, 0xB4101F, 'thin'), (0x0E6B62, W, 0x0E6B62, 0x0E6B62, 'fade', 0x083B37), 'ANVIL'),
 ('kuzey_londra', 'Kuzey Londra Topçuları', 'North London Gunners', 'KLT', 'NLG', 87, '032100', 'Rayan,Whitley,Salibar,Gabrielo,Zinchen,Ricer,Odegard,Havertson,Sakar,Jesuso,Martinel', (0xE01B26, W, W, 0xE01B26, 'yoke', 0xE01B26), (0xF2E14C, 0x14225C, 0x14225C, 0xF2E14C, 'zigzag', 0xE8D030), 'BLAZE'),
 ('bati_londra', 'Batı Londra Mavi', 'West London Blue', 'BLM', 'WLB', 83, '231030', 'Sanchon,Jamesy,Disasin,Colwin,Cucurel,Caiced,Enzor,Palmery,Madueke,Jacksin,Mudryk', (0x1B44B8, W, 0x1B44B8, W, 'zigzag', 0x173BA2), (W, 0x1B44B8, W, W, 'camo', 0xDFE8F8), 'CHORUS'),
 ('munih_kirmizi', 'Münih Kırmızı', 'Munich Red', 'MÜN', 'MUN', 89, '030012', 'Neuers,Kimmler,Upamek,Kimjae,Davier,Goretz,Pavlov,Musial,Olisse,Kanes,Gnabrin', (0xD31129, W, 0xD31129, 0xD31129, 'hoops'), (0x1D1D22, 0xD3B36A, 0x1D1D22, 0x1D1D22, 'chevron'), 'REDSTONE'),
 ('ruhr_sarisi', 'Ruhr Sarısı', 'Ruhr Yellow', 'RUH', 'RUH', 85, '002130', 'Kobler,Ryerson,Sulen,Schlott,Bensebar,Canoglu,Sabitz,Brandter,Adeyem,Guiras,Gittins', (0xFDE100, B, B, 0xFDE100, 'chevron'), (B, 0xFDE100, B, B, 'camo', 0x2A2A2E), 'GLOWSTONE'),
 ('torino_siyahbeyaz', 'Torino Siyah-Beyaz', 'Turin Black-White', 'TOR', 'TUR', 84, '010201', 'Gregori,Cambian,Bremen,Gatto,Danilson,Locatel,Thuramin,Koopman,Yildizer,Vlahos,Chiesin', (W, B, W, W, 'stripes'), (0xF48FB1, B, 0xF48FB1, 0xF48FB1, 'thin'), 'QUARTZ'),
 ('milano_kirmizi', 'Milano Kırmızı-Siyah', 'Milan Red-Black', 'MLK', 'MRB', 85, '032010', 'Maignon,Calabrin,Tomorin,Thiawin,Hernan,Bennacin,Reijnder,Pulisev,Loftus,Giroudet,Leaon', (0xC4162A, B, W, B, 'stripes'), (W, 0xC4162A, W, W, 'centre'), 'NETHER'),
 ('milano_mavi', 'Milano Mavi-Siyah', 'Milan Blue-Black', 'MLM', 'MBB', 87, '010302', 'Sommers,Pavardin,Acerbin,Baston,Dimarcin,Calhanur,Barellan,Mkhitar,Dumfrey,Thuraman,Lautarin', (0x1450B4, B, B, B, 'stripes'), (W, 0x1450B4, W, W, 'sash'), 'LAPIS'),
 ('paris_baskent', 'Paris Başkent', 'Paris Capital', 'PAR', 'PAR', 88, '023130', 'Donnar,Hakimin,Marquin,Hernand,Mendesh,Vitinho,Zaire,Fabiano,Dembeley,Ramosin,Barcolin', (0x14264F, 0xD3172E, 0x14264F, 0x14264F, 'centre'), (W, 0xD3172E, W, W, 'third', 0x14264F), 'ENDER AIR'),
 ('amsterdam', 'Amsterdam', 'Amsterdam', 'AMS', 'AMS', 81, '020310', 'Ramajo,Rensch,Hatoman,Sutalin,Wijndal,Henders,Taylors,Berghuis,Bergwijn,Brobbeyn,Godtsen', (W, 0xD2122E, W, W, 'centre'), (0x15151A, 0xD2122E, 0x15151A, 0x15151A, 'zigzag', 0x26262E), 'TULIP'),
 ('lizbon_kartallari', 'Lizbon Kartalları', 'Lisbon Eagles', 'LİZ', 'LIS', 84, '120110', 'Trubinho,Bahia,Otamen,Antonio,Grimal,Florent,Neveso,Kokcuoglu,Dimario,Ramoso,Rafael', (0xE2231A, W, W, 0xE2231A, 'fade', 0xA3120C), (0x1B1B20, 0xE2231A, 0x1B1B20, 0x1B1B20, 'sides'), 'CORAL'),
 ('buenos_aires', 'Buenos Aires Limanı', 'Buenos Aires Harbour', 'BUE', 'BUE', 80, '011010', 'Romerin,Advinca,Figal,Rojoso,Fabran,Medinas,Fernandi,Zeballo,Merentin,Cavanillo,Barcon', (0x12327A, 0xF7C51E, 0x12327A, 0x12327A, 'band'), (0xF7C51E, 0x12327A, 0xF7C51E, 0xF7C51E, 'plain'), 'MATE'),
 ('rio_kirmizi', 'Rio Kırmızı-Siyah', 'Rio Red-Black', 'RIO', 'RIO', 81, '231213', 'Rossin,Varelo,Fabrizio,Pereirao,Ayrtin,Pulgaro,Gersono,Arrasca,Everto,Pedrao,Bruneiro', (0xC8102E, B, W, 0xC8102E, 'hoops'), (W, 0xC8102E, W, W, 'yoke', 0xC8102E), 'COCOA'),
 ('creeper_city', 'Creeper City', 'Creeper City', 'CRE', 'CRE', 90, '012321', 'Obsidiano,Granit,Bazaltin,Kobold,Deepslay,Bakırcı,Steviano,Alexis,Enderson,Warden,Pistonelli', (0x3FAE3A, 0x101410, 0x101410, 0x3FAE3A, 'check'), (0x101410, 0x3FAE3A, 0x101410, 0x101410, 'camo', 0x1E3A1C), 'TNT'),
]
TEAMS = [dict(id=t[0], tr=t[1], en=t[2], ctr=t[3], cen=t[4], rating=t[5], tones=t[6], squad=t[7], home=t[8], away=t[9], club=False) for t in _N] + [dict(id=t[0], tr=t[1], en=t[2], ctr=t[3], cen=t[4], rating=t[5], tones=t[6], squad=t[7], home=t[8], away=t[9], club=True, sponsor=t[10]) for t in _C]
for t in TEAMS:
    assert len(t['squad'].split(',')) == 11, t['id']; assert len(t['tones']) == 6, t['id']

def java():
    p = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/java/com/krolasyon/golazo/sim/Team.java')
    rows = ',\n'.join('    %s("%s", "%s", %d, 0x%06X, 0x%06X, 0x%06X, "%s", %s, "%s")' % (t['id'].upper(), t['tr'], t['ctr'], t['rating'], t['home'][0], t['home'][1], t['away'][0], t['tones'], 'true' if t['club'] else 'false', t['squad']) for t in TEAMS)
    open(p, 'w', encoding='utf-8').write('''package com.krolasyon.golazo.sim;

/** National sides and clubs, all with made-up squads. Written by tools/teams.py: change it there. Colours are 0xRRGGBB. */
public enum Team {
''' + rows + ''';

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
''')
if __name__ == '__main__': java(); print(len(TEAMS), 'teams')
