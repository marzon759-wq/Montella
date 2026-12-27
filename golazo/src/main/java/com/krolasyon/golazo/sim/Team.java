package com.krolasyon.golazo.sim;

/** National sides with made-up squads. Colours are 0xRRGGBB. */
public enum Team {
    TURKIYE("Türkiye", "TÜR", 82, 0xE30A17, 0xFFFFFF, "Kaya,Demirci,Aksoy,Yıldız,Toprak,Çınar,Ergün,Soylu,Bozkurt,Şahinoğlu,Alkan"),
    BRAZIL("Brezilya", "BRE", 87, 0xFFDC02, 0x193375, "Moreira,Tavares,Queiroz,Bastos,Rezende,Campelo,Amaral,Nogueira,Vidal,Santoro,Peixoto"),
    ARGENTINA("Arjantin", "ARJ", 87, 0x75AADB, 0xFFFFFF, "Quiroga,Benitez,Ledesma,Ocampo,Villalba,Ferreyra,Godoy,Peralta,Sosa,Maidana,Luna"),
    FRANCE("Fransa", "FRA", 87, 0x1F2F6B, 0xFFFFFF, "Garnier,Lemaire,Dubreuil,Marchand,Faye,Rousseau,Colin,Perrin,Diakite,Moulin,Renard"),
    GERMANY("Almanya", "ALM", 85, 0xF4F4F4, 0x111111, "Brandt,Vogel,Lindner,Kessler,Hartmann,Seidel,Winkler,Ziegler,Arnold,Krause,Busch"),
    SPAIN("İspanya", "İSP", 87, 0xC60B1E, 0xFFC400, "Herrero,Campos,Ibarra,Montes,Vega,Cano,Prieto,Lozano,Marin,Pascual,Rubio"),
    ENGLAND("İngiltere", "İNG", 86, 0xFAFAFA, 0x1B2A5B, "Holloway,Barton,Whitfield,Ashby,Marlow,Pearce,Kendall,Thorne,Redman,Hales,Colby"),
    ITALY("İtalya", "İTA", 84, 0x1C5BB8, 0xFFFFFF, "Ferrante,Bellini,Rinaldi,Grasso,Longo,Marchetti,Galli,Serra,Fontana,Villa,Conti"),
    PORTUGAL("Portekiz", "POR", 86, 0xB3122A, 0x046A38, "Almada,Pinheiro,Macedo,Lacerda,Teles,Antunes,Barreto,Faria,Seixas,Brandao,Leitao"),
    NETHERLANDS("Hollanda", "HOL", 85, 0xFF6B00, 0x1A1A1A, "Visser,Mulder,Dekker,Bakker,Hoekstra,Smit,Kuiper,Postma,Vermeer,Brouwer,Jansma"),
    JAPAN("Japonya", "JAP", 80, 0x172A88, 0xFFFFFF, "Arakawa,Fujii,Ishida,Kawano,Morita,Nomura,Okabe,Sakai,Tachi,Uehara,Yoshino"),
    NIGERIA("Nijerya", "NİJ", 79, 0x0B8A4A, 0xFFFFFF, "Adeyemi,Balogun,Chukwu,Danjuma,Eze,Falade,Ibekwe,Nwosu,Okoro,Salami,Uzor");

    public final String label, code;
    public final int rating, main, second;
    public final String[] names;
    public static final Team[] ALL = values();

    Team(String label, String code, int rating, int main, int second, String names) {
        this.label = label; this.code = code; this.rating = rating; this.main = main; this.second = second; this.names = names.split(",");
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** the away side changes into its second kit when the colours are too close */
    public static boolean clash(Team a, Team b) {
        double d = 0;
        for (int s = 0; s <= 16; s += 8) { int k = ((a.main >> s) & 255) - ((b.main >> s) & 255); d += k * k; }
        return Math.sqrt(d) < 150;
    }
}
