package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.BeffalEntity;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.CommonBeybladeEntity;
import com.krolasyon.beyblade.entity.EagleEntity;
import com.krolasyon.beyblade.entity.LDragoEntity;
import com.krolasyon.beyblade.entity.LeoneEntity;
import com.krolasyon.beyblade.entity.PegasusEntity;
import com.krolasyon.beyblade.entity.TempoEntity;
import com.krolasyon.beyblade.entity.VariaresEntity;
import com.krolasyon.beyblade.parts.BeyPart;

public final class BeyAnims {
    public static final String PREFIX = "animation.beyblade.";
    public static final String BODY = "body";
    public static final String TIP = "tip";
    public static final String ACTION = "action";
    public static final String HIT_LIGHT = "hit_light";
    public static final String HIT_HEAVY = "hit_heavy";
    public static final String HIT_WALL = "hit_wall";
    public static final String LAND = "land";
    public static final String LAUNCH = "launch";
    public static final String EVADE = "evade";
    public static final String SHIELD_HIT = "shield_hit";
    public static final String GRIND = "grind";
    public static final String CLASH = "special_clash";
    public static final String SPIRIT = "spirit";
    public static final String XDASH = "xtreme_dash";
    public static final String RAIL = "rail";
    public static final String SP_AWAKEN = "sp_awaken";
    public static final String SP_DIVE = "sp_dive";
    public static final String SP_DRILL = "sp_drill";
    public static final String SP_DASH = "sp_dash";
    public static final String SP_VORTEX = "sp_vortex";
    public static final String SP_GUARD = "sp_guard";
    public static final String SP_STEAL = "sp_steal";
    public static final String SP_LEVITATE = "sp_levitate";
    public static final String SP_FINISHER = "sp_finisher";
    public static final String SP_UPPER = "sp_upper";
    public static final String[] ACTIONS = new String[]{
        "hit_light",
        "hit_heavy",
        "hit_wall",
        "land",
        "launch",
        "evade",
        "shield_hit",
        "grind",
        "special_clash",
        "spirit",
        "xtreme_dash",
        "rail",
        "sp_awaken",
        "sp_dive",
        "sp_drill",
        "sp_dash",
        "sp_vortex",
        "sp_guard",
        "sp_steal",
        "sp_levitate",
        "sp_finisher",
        "sp_upper"
    };

    private BeyAnims() {
    }

    public static String full(String name) {
        return "animation.beyblade." + name;
    }

    public static boolean hold(String name) {
        return name.equals("sleep_out") || name.equals("burst");
    }

    public static String bodyLoop(BeybladeEntity e) {
        int st = e.getState();
        if (st == 1) {
            return e.burstFinish() ? "burst" : "sleep_out";
        } else if (st == 2) {
            return "recall";
        } else if (!e.onGround() && e.tickCount - e.landTime > 3) {
            return "airborne";
        } else {
            float r = e.spinRatio();
            if (r < 0.22F) {
                return "spin_dying";
            } else {
                return r < 0.45F ? "spin_low" : "spin";
            }
        }
    }

    public static String tipLoop(BeybladeEntity e) {
        if (e.getState() != 0) {
            return "tip_idle";
        } else {
            BeyPart.Tip t = e.parts().tip();
            if (t.rubber()) {
                return "tip_rubber";
            } else if (t.ball()) {
                return "tip_ball";
            } else if (t.freeSpin()) {
                return "tip_bearing";
            } else {
                return t.sharp() ? "tip_sharp" : "tip_flat";
            }
        }
    }

    public static String ability(BeybladeEntity e, int ab) {
        if (e instanceof CommonBeybladeEntity) {
            return switch (ab) {
                case 1 -> "sp_dash";
                case 2 -> "sp_guard";
                default -> switch (e.getMode()) {
                    case 0 -> "sp_upper";
                    case 1 -> "sp_guard";
                    case 2 -> "sp_awaken";
                    default -> "sp_vortex";
                };
            };
        } else if (e instanceof LDragoEntity) {
            return switch (ab) {
                case 1 -> "sp_awaken";
                case 2 -> "sp_steal";
                case 3 -> "sp_dive";
                case 4 -> "sp_dash";
                default -> "sp_finisher";
            };
        } else if (e instanceof LeoneEntity) {
            return switch (ab) {
                case 1 -> "sp_guard";
                case 2 -> "sp_dash";
                case 3 -> "sp_upper";
                case 4 -> "sp_drill";
                default -> "sp_vortex";
            };
        } else if (e instanceof EagleEntity) {
            return switch (ab) {
                case 1 -> "sp_awaken";
                case 2 -> "sp_vortex";
                case 3 -> "sp_dive";
                case 4 -> "sp_dash";
                default -> "sp_finisher";
            };
        } else if (e instanceof PegasusEntity) {
            return switch (ab) {
                case 1 -> "sp_awaken";
                case 2 -> "sp_vortex";
                case 3 -> "sp_dive";
                case 4 -> "sp_dash";
                default -> "sp_dive";
            };
        } else if (e instanceof TempoEntity) {
            return switch (ab) {
                case 1, 2 -> "sp_levitate";
                case 3 -> "sp_vortex";
                case 4 -> "sp_awaken";
                default -> "sp_finisher";
            };
        } else if (e instanceof VariaresEntity) {
            return switch (ab) {
                case 1 -> "sp_awaken";
                case 2, 3 -> "sp_dash";
                case 4 -> "sp_vortex";
                default -> "sp_finisher";
            };
        } else if (e instanceof BeffalEntity) {
            return switch (ab) {
                case 1 -> "sp_guard";
                case 2, 4 -> "sp_levitate";
                case 3 -> "sp_vortex";
                default -> "sp_finisher";
            };
        } else {
            return switch (ab) {
                case 1 -> "sp_vortex";
                case 2 -> "sp_guard";
                case 3 -> "sp_drill";
                case 4 -> "sp_dash";
                default -> "sp_finisher";
            };
        }
    }
}
