package dev.rev.denji;

final class StrawSounds {
    static final String[] NAMES = new String[]{
        "lf_v_intro",
        "lf_v_king",
        "lf_v_hey",
        "lf_v_parry",
        "lf_v_laugh",
        "lf_v_joy",
        "lf_v_second",
        "lf_v_third",
        "lf_v_fourth",
        "lf_v_bound",
        "lf_v_boundname",
        "lf_v_snake",
        "lf_v_fifth",
        "lf_v_gomu",
        "lf_v_pistol",
        "lf_v_rifle",
        "lf_v_bazooka",
        "lf_v_culverin",
        "lf_v_gatling",
        "lf_rubber",
        "lf_bounce",
        "lf_punch",
        "lf_air",
        "lf_steam",
        "lf_hammer",
        "lf_barrage",
        "lf_inflate",
        "lf_spring"
    };

    StrawSounds() {
    }

    static int ticks(String var0) {
        return switch (var0) {
            case "lf_v_intro" -> 24;
            case "lf_v_king" -> 40;
            case "lf_v_hey" -> 10;
            case "lf_v_parry" -> 24;
            case "lf_v_laugh" -> 35;
            case "lf_v_joy" -> 45;
            case "lf_v_second" -> 32;
            case "lf_v_third" -> 28;
            case "lf_v_fourth" -> 31;
            case "lf_v_bound" -> 122;
            case "lf_v_boundname" -> 51;
            case "lf_v_snake" -> 62;
            case "lf_v_fifth" -> 36;
            case "lf_v_gomu" -> 33;
            case "lf_v_pistol" -> 41;
            case "lf_v_rifle" -> 23;
            case "lf_v_bazooka" -> 42;
            case "lf_v_culverin" -> 42;
            case "lf_v_gatling" -> 44;
            case "lf_rubber" -> 21;
            case "lf_bounce" -> 25;
            case "lf_punch" -> 10;
            case "lf_air" -> 15;
            case "lf_steam" -> 48;
            case "lf_hammer" -> 34;
            case "lf_barrage" -> 29;
            case "lf_inflate" -> 33;
            case "lf_spring" -> 34;
            default -> 0;
        };
    }
}
