package dev.rev.denji;

final class CombatBar {
    static final int DODGE = 6;
    static final int ULTIMATE = 9;
    static final int SIGNATURE = 10;
    private static final CombatBar.Slot[] SLOTS = new CombatBar.Slot[]{
        new CombatBar.Slot(Denji.Key.DASH, Denji.Move.DASH, Denji.Move.DASH),
        new CombatBar.Slot(Denji.Key.CYCLONE, Denji.Move.SAW_THROW, Denji.Move.WAVE),
        new CombatBar.Slot(Denji.Key.DIVE, Denji.Move.DIVE, Denji.Move.CROSS),
        new CombatBar.Slot(Denji.Key.RIP, Denji.Move.CYCLONE, Denji.Move.BURST),
        new CombatBar.Slot(Denji.Key.HOOK, Denji.Move.HOOK, Denji.Move.CERO),
        new CombatBar.Slot(Denji.Key.SMASH, Denji.Move.SMASH, Denji.Move.SMASH),
        new CombatBar.Slot(Denji.Key.DODGE, Denji.Move.DODGE_BACK, Denji.Move.DODGE_BACK),
        new CombatBar.Slot(Denji.Key.LUNGE, Denji.Move.LUNGE, Denji.Move.LUNGE),
        new CombatBar.Slot(Denji.Key.FLURRY, Denji.Move.RIP, Denji.Move.FLURRY),
        new CombatBar.Slot(Denji.Key.ULTIMATE, Denji.Move.AWAKEN, Denji.Move.ULTIMATE),
        new CombatBar.Slot(Denji.Key.SIGNATURE, Denji.Move.REV_RUSH, Denji.Move.SIGNATURE)
    };
    static final int SIZE = SLOTS.length;

    private CombatBar() {
    }

    static Denji.Key key(int var0) {
        return SLOTS[var0].key;
    }

    static int index(Denji.Key var0) {
        for (int var1 = 0; var1 < SIZE; var1++) {
            if (key(var1) == var0) {
                return var1;
            }
        }

        return -1;
    }

    static Denji.Move skill(int var0, int var1) {
        if (Sung.is(var0)) {
            return Mirror.skill(key(var1));
        } else if (Jin.is(var0)) {
            return Mirror.skill(key(var1));
        } else if (Luffy.is(var0)) {
            return Mirror.skill(key(var1));
        } else if (Mirror.is(var0)) {
            return Mirror.skill(key(var1));
        } else if (!Ichigo.armed(var0)) {
            return Denji.Move.IDLE;
        } else if (Ichigo.is(var0)) {
            Denji.Move var2 = SLOTS[var1].ichigo;
            if (Ichigo.allowed(var0, var2)) {
                return var2;
            } else {
                return switch (var2) {
                    case CROSS -> Denji.Move.PLUNGE;
                    case CERO -> Denji.Move.GRIP;
                    case ULTIMATE -> Denji.Move.OVERDRIVE;
                    default -> var2;
                };
            }
        } else {
            return var0 == 3 && var1 == 9 ? Denji.Move.OVERDRIVE : SLOTS[var1].denji;
        }
    }

    static int cost(int var0, Denji.Move var1) {
        if (Sung.is(var0)) {
            return Sung.cost(var0, var1);
        } else if (Jin.is(var0)) {
            return Jin.cost(var0, var1);
        } else if (Luffy.is(var0)) {
            return Luffy.cost(var0, var1);
        } else {
            return Mirror.is(var0)
                ? Mirror.cost(var1)
                : (Ichigo.is(var0) ? Ichigo.cost(var1) : (var1 != Denji.Move.AWAKEN && var1 != Denji.Move.OVERDRIVE ? 0 : 50));
        }
    }

    static int cooldown(int var0, Denji.Move var1) {
        if (Sung.is(var0)) {
            return Sung.cooldown(var0, var1);
        } else if (Jin.is(var0)) {
            return Jin.cooldown(var0, var1);
        } else if (Luffy.is(var0)) {
            return Luffy.cooldown(var0, var1);
        } else if (Mirror.is(var0)) {
            return Mirror.cooldown(var0, var1);
        } else if (Ichigo.is(var0)) {
            return Ichigo.cooldown(var0, var1);
        } else if (var1 == Denji.Move.AWAKEN) {
            return 60;
        } else {
            return var0 == 3 && !var1.dodge() ? var1.cooldown * 3 / 4 : var1.cooldown;
        }
    }

    static String cue(int var0, Denji.Move var1) {
        if (Sung.is(var0)) {
            return var1.clip;
        } else if (Jin.is(var0)) {
            return var1.clip;
        } else if (Luffy.is(var0)) {
            return var1.clip;
        } else if (var1.dodge()) {
            return "dodge";
        } else {
            return switch (var1) {
                case SAW_THROW -> "hook";
                case LUNGE -> !Ichigo.is(var0) && !Mirror.is(var0) ? "dash" : "lunge";
                case PLUNGE -> "smash";
                case GRIP -> "lunge";
                case REV_RUSH -> "motor";
                case OVERDRIVE -> "slash1";
                case PARRY -> "deflect";
                default -> var1.clip;
            };
        }
    }

    static String clip(int var0, Denji.Move var1, float var2) {
        if (Sung.is(var0)) {
            return var1.clip;
        } else if (Jin.is(var0)) {
            return var1.clip;
        } else if (Luffy.is(var0)) {
            return var1.clip;
        } else if (Nine.is(var0) && var1 == Denji.Move.GRIP) {
            return "grip";
        } else {
            return switch (var1) {
                case SAW_THROW, LUNGE, PLUNGE, GRIP -> cue(var0, var1);
                case REV_RUSH -> var2 < 12.0F ? "dash" : "slash5";
                case OVERDRIVE -> var2 < 10.0F ? "slash1" : (var2 < 20.0F ? "slash2" : "smash");
                default -> var1.clip;
            };
        }
    }

    static float phase(Denji.Move var0, float var1) {
        return switch (var0) {
            case REV_RUSH -> var1 < 12.0F ? var1 : var1 - 12.0F;
            case OVERDRIVE -> var1 < 10.0F ? var1 : (var1 < 20.0F ? var1 - 10.0F : var1 - 20.0F);
            default -> var1;
            case GUARD -> var1 % 32.0F;
        };
    }

    static record Slot(Denji.Key key, Denji.Move denji, Denji.Move ichigo) {
    }
}
