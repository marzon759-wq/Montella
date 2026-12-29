package dev.rev.denji;

final class Lines {
    static final String[] SOUNDS = AudioIndex.extend(
        Wang.append(
            Sung.append(
                Jin.append(
                    Luffy.append(
                        VoiceMix.extend(
                            new String[]{
                                "v6_d_start",
                                "v6_d_wake",
                                "v6_d_counter",
                                "v6_d_reply",
                                "v6_d_finish",
                                "v6_d_taunt",
                                "v6_i_duel",
                                "v6_i_bankai",
                                "v6_i_vasto",
                                "v6_i_moon",
                                "v6_i_mugetsu",
                                "v6_i_cross",
                                "v6_i_wave",
                                "v6_i_finish",
                                "v5_awaken",
                                "v5_ichi_execution",
                                "v5_denji_execution",
                                "v5_break",
                                "v5_clash",
                                "v5_d_start",
                                "v5_d_duel",
                                "v5_d_wake",
                                "v5_d_spin",
                                "v5_d_hook",
                                "v5_d_smash",
                                "v5_d_dive",
                                "v5_d_counter",
                                "v5_d_rip",
                                "v5_d_finish",
                                "v5_d_evade",
                                "v5_d_charge",
                                "v5_i_duel",
                                "v5_i_shift",
                                "v5_i_bankai",
                                "v5_i_true",
                                "v5_i_wave",
                                "v5_i_cross",
                                "v5_i_cero",
                                "v5_i_rey",
                                "v5_i_moon",
                                "v5_i_finish",
                                "v5_i_burst",
                                "v5_i_flurry",
                                "v5_i_dash",
                                "v5_i_counter",
                                "v5_i_smash",
                                "v5_i_hollow",
                                "v5_d_reply",
                                "v5_i_reply",
                                "v5_d_last",
                                "v5_i_last",
                                "v5_d_taunt",
                                "v5_i_taunt"
                            }
                        )
                    )
                )
            )
        )
    );

    private Lines() {
    }

    static int clipDuration(String var0) {
        return VoiceMix.duration(var0);
    }

    static int duration(String var0) {
        return switch (var0) {
            case "d_start" -> 29;
            case "d_duel" -> 33;
            case "d_wake" -> 36;
            case "d_spin" -> 24;
            case "d_hook" -> 26;
            case "d_smash" -> 20;
            case "d_dive" -> 22;
            case "d_counter" -> 26;
            case "d_rip" -> 30;
            case "d_finish" -> 28;
            case "d_evade" -> 23;
            case "d_charge" -> 24;
            case "i_duel" -> 30;
            case "i_shift" -> 34;
            case "i_bankai" -> 39;
            case "i_true" -> 40;
            case "i_wave" -> 44;
            case "i_cross" -> 48;
            case "i_cero" -> 24;
            case "i_rey" -> 31;
            case "i_moon" -> 28;
            case "i_finish" -> 35;
            case "i_burst" -> 25;
            case "i_flurry" -> 28;
            case "i_dash" -> 23;
            case "i_counter" -> 32;
            case "i_smash" -> 24;
            case "i_hollow" -> 32;
            case "d_reply" -> 36;
            case "i_reply" -> 36;
            case "d_last" -> 39;
            case "i_last" -> 39;
            case "d_taunt" -> 29;
            case "i_taunt" -> 30;
            default -> 32;
        };
    }
}
