package dev.rev.denji;

import java.util.Arrays;

final class AudioIndex {
    private static final String[] EXTRA = new String[]{
        "army_bellion_hit",
        "army_bellion_special",
        "army_bellion_swing",
        "army_beru_hit",
        "army_beru_special",
        "army_beru_swing",
        "army_igris_hit",
        "army_igris_special",
        "army_igris_swing",
        "army_iron_hit",
        "army_iron_special",
        "army_iron_swing",
        "army_tank_hit",
        "army_tank_special",
        "army_tank_swing",
        "army_tusk_hit",
        "army_tusk_special",
        "army_tusk_swing",
        "g30_awake_hit",
        "g30_awake_impact_heavy",
        "g30_claw_hit",
        "g30_claw_impact_heavy",
        "g30_flow_hit",
        "g30_flow_impact_heavy",
        "g30_horn_hit",
        "g30_horn_impact_heavy",
        "g30_hunt_hit",
        "g30_hunt_impact_heavy",
        "g30_nova_hit",
        "g30_nova_impact_heavy",
        "g30_spiral_hit",
        "g30_spiral_impact_heavy",
        "g30_wing_hit",
        "g30_wing_impact_heavy",
        "garou_v_ahead",
        "garou_v_angry",
        "garou_v_counter",
        "garou_v_effort",
        "garou_v_evade",
        "garou_v_feed",
        "garou_v_hero",
        "garou_v_hunt",
        "garou_v_hurt",
        "garou_v_prey",
        "garou_v_roar",
        "garou_v_strongest",
        "garou_v_struggle",
        "garou_v_taunt",
        "garou_v_threat",
        "sung_v_arise",
        "sung_v_combo",
        "sung_v_dash",
        "sung_v_exchange",
        "sung_v_fight",
        "sung_v_finish",
        "sung_v_go",
        "sung_v_growth",
        "sung_v_hunt",
        "sung_v_hurt",
        "sung_v_igris",
        "sung_v_intro",
        "sung_v_now",
        "sung_v_summon",
        "sung_v_there",
        "sung_v_tusk"
    };

    AudioIndex() {
    }

    static String[] extend(String[] var0) {
        String[] var1 = Arrays.copyOf(var0, var0.length + EXTRA.length);
        System.arraycopy(EXTRA, 0, var1, var0.length, EXTRA.length);
        return var1;
    }

    static int length(String var0) {
        if (var0 == null) {
            return 0;
        } else {
            return switch (var0) {
                case "garou_v_struggle" -> 102;
                case "garou_v_roar" -> 96;
                case "garou_v_effort" -> 25;
                case "garou_v_evade" -> 23;
                case "garou_v_hero" -> 29;
                case "garou_v_strongest" -> 80;
                case "garou_v_taunt" -> 37;
                case "garou_v_hunt" -> 13;
                case "garou_v_feed" -> 27;
                case "garou_v_threat" -> 55;
                case "garou_v_ahead" -> 26;
                case "sung_v_arise" -> 11;
                case "sung_v_igris" -> 18;
                case "sung_v_tusk" -> 10;
                case "sung_v_exchange" -> 27;
                case "sung_v_now" -> 16;
                case "sung_v_there" -> 15;
                case "sung_v_go" -> 13;
                case "sung_v_intro" -> 19;
                case "sung_v_fight" -> 31;
                case "garou_v_hurt" -> 14;
                case "garou_v_prey" -> 21;
                case "garou_v_counter" -> 39;
                case "garou_v_angry" -> 32;
                case "sung_v_summon" -> 16;
                case "sung_v_finish" -> 47;
                case "sung_v_hunt" -> 42;
                case "sung_v_growth" -> 42;
                case "sung_v_combo" -> 39;
                case "sung_v_dash" -> 27;
                case "sung_v_hurt" -> 9;
                default -> 0;
            };
        }
    }

    static boolean voice(String var0) {
        return length(var0) > 0;
    }
}
