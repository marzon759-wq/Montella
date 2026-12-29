package dev.rev.denji;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Feats {
    private Feats() {
    }

    private static Vec3 way(Combat c, ServerPlayer p) {
        return c.lockId >= 0 && p.serverLevel().getEntity(c.lockId) instanceof LivingEntity v && v.distanceToSqr(p) > 1.0
            ? v.position().subtract(p.position())
            : Vec3.directionFromRotation(0.0F, p.getYRot());
    }

    private static Vec3 sight(Combat c, ServerPlayer p) {
        if (c.lockId >= 0 && p.serverLevel().getEntity(c.lockId) instanceof LivingEntity v && v.distanceToSqr(p) > 1.0) {
            return v.getBoundingBox().getCenter().subtract(p.position().add(0.0, 1.2, 0.0));
        } else {
            Vec3 l = p.getLookAngle();
            return Math.abs(l.y) < 0.2 ? new Vec3(l.x, 0.0, l.z) : l;
        }
    }

    private static Vec3 ahead(Combat c, ServerPlayer p, double far) {
        Vec3 at = p.position().add(way(c, p).multiply(1.0, 0.0, 1.0).normalize().scale(far));
        return Wang.floor(p.serverLevel(), at, 5.0);
    }

    private static void cleave(Combat c, ServerPlayer p, double reach, double half, int tall) {
        Ruin.cleave(p, p.position(), way(c, p), reach, half, tall, Ichigo.color(c.form));
    }

    private static void reap(Combat c, ServerPlayer p, double reach, double wide, int thick) {
        Ruin.reap(p, p.position(), way(c, p), reach, wide, thick, Ichigo.color(c.form));
    }

    private static void bore(Combat c, ServerPlayer p, double reach, double r) {
        Ruin.bore(p, p.position().add(0.0, 1.2, 0.0), sight(c, p), reach, r, Ichigo.color(c.form));
    }

    private static void crater(Combat c, ServerPlayer p, double far, double r) {
        Ruin.crater(p, ahead(c, p, far), r, Ichigo.color(c.form));
    }

    private static boolean at(Combat c, int t, Denji.Move m, int when) {
        return c.move == m && t == when;
    }

    static void step(Combat c, ServerPlayer p, int t) {
        if (c.bound != 0 && !Garou.simulated(c)) {
            int f = c.form;
            Rubber.step(c, p, t);
            if (c.move == Denji.Move.EXECUTION) {
                if (!Saga.busy(p) && t == Toll.last(c)) {
                    LivingEntity var10000;
                    label457: {
                        if (p.serverLevel().getEntity(c.target) instanceof LivingEntity x && (x.getId() == c.target || x.getUUID().equals(c.finishId))) {
                            var10000 = x;
                            break label457;
                        }

                        var10000 = null;
                    }

                    LivingEntity v = var10000;
                    if (v != null && v.distanceToSqr(p) < 1600.0) {
                        finish(c, p, v);
                    }
                }
            } else {
                int beat = !Garou.is(f) || c.move != Denji.Move.ULTIMATE && c.move != Denji.Move.SMASH
                    ? -1
                    : GarouArt.beats(f, c.move)[GarouArt.beats(f, c.move).length - 1];
                switch (f) {
                    case 1:
                        if (at(c, t, Denji.Move.PLUNGE, 13)) {
                            reap(c, p, 6.0, 3.0, 0);
                        }
                        break;
                    case 2:
                        if (at(c, t, Denji.Move.CYCLONE, 12)) {
                            reap(c, p, 9.0, 7.0, 0);
                        }

                        if (at(c, t, Denji.Move.OVERDRIVE, 20)) {
                            cleave(c, p, 16.0, 0.8, 9);
                        }
                        break;
                    case 3:
                        if (at(c, t, Denji.Move.CYCLONE, 12)) {
                            reap(c, p, 15.0, 11.0, 1);
                        }

                        if (at(c, t, Denji.Move.OVERDRIVE, 20)) {
                            cleave(c, p, 34.0, 1.6, 22);
                        }

                        if (at(c, t, Denji.Move.DIVE, 14)) {
                            crater(c, p, 2.0, 5.0);
                        }
                    case 4:
                    case 5:
                    case 6:
                    case 7:
                    case 8:
                    case 9:
                    case 10:
                    case 11:
                    case 25:
                    case 26:
                    case 27:
                    case 28:
                    case 29:
                    case 30:
                    case 34:
                    case 35:
                    case 36:
                    case 37:
                    case 38:
                    case 39:
                    case 40:
                    case 69:
                    case 70:
                    case 80:
                    case 83:
                    case 84:
                    case 85:
                    case 86:
                    case 87:
                    case 88:
                    case 89:
                    default:
                        break;
                    case 12:
                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 16.0, 0.7, 9);
                        }

                        if (at(c, t, Denji.Move.SIGNATURE, 13)) {
                            cleave(c, p, 26.0, 1.1, 14);
                        }

                        if (at(c, t, Denji.Move.BURST, 12)) {
                            crater(c, p, 0.0, 4.0);
                        }
                        break;
                    case 13:
                    case 14:
                    case 15:
                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 22.0, 0.8, 13);
                        }

                        if (at(c, t, Denji.Move.CERO, 14)) {
                            bore(c, p, 24.0, 1.6);
                        }

                        if (at(c, t, Denji.Move.CROSS, 13)) {
                            cleave(c, p, 20.0, 1.3, 12);
                        }
                        break;
                    case 16:
                        if (at(c, t, Denji.Move.CERO, 14)) {
                            bore(c, p, 48.0, 3.2);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 24.0, 1.0, 16);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 6.0);
                        }
                        break;
                    case 17:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            cleave(c, p, 50.0, 2.4, 40);
                        }

                        if (at(c, t, Denji.Move.SIGNATURE, 13)) {
                            reap(c, p, 48.0, 20.0, 2);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 34.0, 1.4, 24);
                        }
                        break;
                    case 18:
                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            cleave(c, p, 64.0, 3.4, 48);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 34.0, 1.4, 26);
                        }
                        break;
                    case 19:
                    case 20:
                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 24.0, 1.0, 15);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 4.5);
                        }
                        break;
                    case 21:
                    case 22:
                        if (at(c, t, Denji.Move.CROSS, 13)) {
                            cleave(c, p, 36.0, 1.4, 24);
                            reap(c, p, 32.0, 10.0, 1);
                        }

                        if (at(c, t, Denji.Move.CERO, 14)) {
                            bore(c, p, 46.0, 3.0);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 26.0, 1.0, 17);
                        }
                        break;
                    case 23:
                    case 24:
                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            cleave(c, p, 56.0, 2.6, 42);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            cleave(c, p, 32.0, 1.3, 22);
                        }

                        if (at(c, t, Denji.Move.CERO, 14)) {
                            bore(c, p, 50.0, 3.2);
                        }
                        break;
                    case 31:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 18.0, 0.9);
                        }
                        break;
                    case 32:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 20.0, 1.2);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 3.5);
                        }
                        break;
                    case 33:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 42.0, 1.9);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 5.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 34)) {
                            crater(c, p, 8.0, 10.0);
                        }
                        break;
                    case 41:
                    case 44:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 22.0, 0.9, 14);
                        }
                        break;
                    case 42:
                        if (at(c, t, Denji.Move.ULTIMATE, 26)) {
                            reap(c, p, 20.0, 9.0, 0);
                        }
                        break;
                    case 43:
                        if (at(c, t, Denji.Move.BURST, 12)) {
                            crater(c, p, 0.0, 5.0);
                        }
                        break;
                    case 45:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            crater(c, p, 5.0, 5.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 26)) {
                            reap(c, p, 44.0, 20.0, 2);
                        }
                        break;
                    case 46:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 26.0, 1.2, 18);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 26)) {
                            crater(c, p, 8.0, 9.0);
                        }
                        break;
                    case 47:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 46.0, 2.2, 36);
                        }

                        if (at(c, t, Denji.Move.BURST, 12)) {
                            crater(c, p, 7.0, 7.0);
                        }
                        break;
                    case 48:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            crater(c, p, 14.0, 7.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 26)) {
                            crater(c, p, 20.0, 15.0);
                        }
                        break;
                    case 49:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 44.0, 2.6);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 26)) {
                            crater(c, p, 14.0, 11.0);
                        }
                        break;
                    case 50:
                    case 52:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, f == 50 ? 3.0 : 3.8);
                        }
                        break;
                    case 51:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 5.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            bore(c, p, 26.0, 3.0);
                        }
                        break;
                    case 53:
                        if (at(c, t, Denji.Move.WAVE, 10) || at(c, t, Denji.Move.ULTIMATE, 24)) {
                            bore(c, p, c.move == Denji.Move.WAVE ? 14.0 : 24.0, 2.8);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 4.0, 6.0);
                        }
                        break;
                    case 54:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 6.5);
                        }

                        if (at(c, t, Denji.Move.CROSS, 12)) {
                            bore(c, p, 16.0, 2.2);
                        }
                        break;
                    case 55:
                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            bore(c, p, 30.0, 3.0);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 4.0, 5.5);
                        }

                        if (at(c, t, Denji.Move.CROSS, 12)) {
                            bore(c, p, 14.0, 2.0);
                        }
                        break;
                    case 56:
                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            crater(c, p, 5.0, 8.0);
                        }
                        break;
                    case 57:
                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            bore(c, p, 40.0, 1.7);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            bore(c, p, 20.0, 1.2);
                        }
                        break;
                    case 58:
                        if (at(c, t, Denji.Move.CROSS, 12)) {
                            bore(c, p, 24.0, 2.4);
                        }
                        break;
                    case 59:
                        if (at(c, t, Denji.Move.ULTIMATE, 24)) {
                            bore(c, p, 34.0, 5.0);
                            crater(c, p, 15.0, 15.0);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 5.0, 8.0);
                        }

                        if (at(c, t, Denji.Move.WAVE, 10)) {
                            bore(c, p, 24.0, 3.4);
                        }

                        if (at(c, t, Denji.Move.CROSS, 12)) {
                            crater(c, p, 8.0, 7.0);
                        }
                        break;
                    case 60:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            reap(c, p, 26.0, 9.0, 0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            reap(c, p, 46.0, 18.0, 1);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            cleave(c, p, 14.0, 0.7, 8);
                        }
                        break;
                    case 61:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 24.0, 1.2, 18);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            cleave(c, p, 34.0, 1.8, 28);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            cleave(c, p, 62.0, 3.0, 46);
                        }
                        break;
                    case 62:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            reap(c, p, 32.0, 12.0, 1);
                        }

                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            cleave(c, p, 32.0, 1.6, 26);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            reap(c, p, 64.0, 30.0, 2);
                            cleave(c, p, 64.0, 2.0, 46);
                        }
                        break;
                    case 63:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 20.0, 2.2);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 31)) {
                            crater(c, p, 6.0, 11.0);
                        }
                        break;
                    case 64:
                        if (at(c, t, Denji.Move.SMASH, 16)) {
                            crater(c, p, 4.0, 5.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 31)) {
                            crater(c, p, 6.0, 8.0);
                        }
                        break;
                    case 65:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 26.0, 1.0, 18);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 31)) {
                            cleave(c, p, 60.0, 2.8, 46);
                        }
                        break;
                    case 66:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 34.0, 3.0);
                        }

                        if (at(c, t, Denji.Move.SMASH, 16)) {
                            cleave(c, p, 44.0, 2.2, 32);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 37)) {
                            crater(c, p, 3.0, 14.0);
                        }
                        break;
                    case 67:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 32.0, 1.4, 24);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 30)) {
                            crater(c, p, 9.0, 11.0);
                        }
                        break;
                    case 68:
                        if (at(c, t, Denji.Move.SMASH, 16)) {
                            crater(c, p, 6.0, 12.0);
                        }

                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 40.0, 2.6);
                        }
                        break;
                    case 71:
                    case 72:
                    case 73:
                    case 74:
                    case 75:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 2.5, 2.6 + (double)(f - 71) * 0.35);
                        }
                        break;
                    case 76:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 4.5);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            crater(c, p, 6.0, 8.0);
                        }
                        break;
                    case 77:
                    case 78:
                        if (at(c, t, Denji.Move.SMASH, 13)) {
                            crater(c, p, 3.0, 5.0);
                        }
                        break;
                    case 79:
                        if (at(c, t, Denji.Move.CROSS, 13)) {
                            cleave(c, p, 26.0, 1.1, 18);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            crater(c, p, 0.0, 11.0);
                        }
                        break;
                    case 81:
                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            crater(c, p, 10.0, 12.0);
                        }

                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 24.0, 1.0, 16);
                        }
                        break;
                    case 82:
                        if (at(c, t, Denji.Move.CROSS, 13)) {
                            cleave(c, p, 40.0, 1.8, 30);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, 28)) {
                            cleave(c, p, 60.0, 2.8, 44);
                        }
                        break;
                    case 90:
                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            crater(c, p, 2.5, 3.5);
                        }
                        break;
                    case 91:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 12.0, 1.4);
                        }

                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            crater(c, p, 2.5, 4.0);
                        }
                        break;
                    case 92:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 18.0, 0.9, 12);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, beat)) {
                            reap(c, p, 16.0, 12.0, 1);
                        }
                        break;
                    case 93:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 20.0, 1.8);
                        }

                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            bore(c, p, 34.0, 2.6);
                        }
                        break;
                    case 94:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            bore(c, p, 28.0, 1.8);
                        }

                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            cleave(c, p, 34.0, 1.7, 26);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, beat)) {
                            cleave(c, p, 46.0, 2.2, 34);
                        }
                        break;
                    case 95:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            cleave(c, p, 26.0, 1.6, 14);
                        }

                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            crater(c, p, 3.0, 8.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, beat)) {
                            crater(c, p, 5.0, 12.0);
                            cleave(c, p, 48.0, 2.6, 36);
                        }
                        break;
                    case 96:
                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            reap(c, p, 30.0, 11.0, 1);
                        }

                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            crater(c, p, 3.0, 9.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, beat)) {
                            crater(c, p, 6.0, 12.0);
                        }
                        break;
                    case 97:
                        if (at(c, t, Denji.Move.SLASH5, 9)) {
                            cleave(c, p, 24.0, 1.2, 20);
                        }

                        if (at(c, t, Denji.Move.SMASH, beat)) {
                            cleave(c, p, 60.0, 3.0, 48);
                        }

                        if (at(c, t, Denji.Move.WAVE, 9)) {
                            crater(c, p, 12.0, 9.0);
                        }

                        if (at(c, t, Denji.Move.ULTIMATE, beat)) {
                            bore(c, p, 72.0, 4.6);
                        }
                }
            }
        }
    }

    static void finish(Combat c, ServerPlayer p, LivingEntity v) {
        int f = c.form;
        Vec3 at = Wang.floor(p.serverLevel(), v.position(), 6.0);
        Vec3 d = v.position().subtract(p.position());
        if (d.multiply(1.0, 0.0, 1.0).lengthSqr() < 0.5) {
            d = Vec3.directionFromRotation(0.0F, p.getYRot());
        }

        int col = Ichigo.color(f);
        switch (f) {
            case 3:
            case 12:
            case 13:
            case 14:
            case 15:
            case 19:
            case 20:
                Ruin.cleave(p, at.subtract(d.normalize().scale(3.0)), d, 28.0, 1.3, 18, col);
                break;
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 34:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
            case 40:
            case 50:
            case 52:
            case 57:
            case 63:
            case 69:
            case 70:
            case 71:
            case 72:
            case 73:
            case 74:
            case 75:
            case 80:
            case 83:
            case 84:
            case 85:
            case 86:
            case 87:
            case 88:
            case 89:
            case 90:
            default:
                Ruin.crater(p, at, 4.0, col);
                break;
            case 11:
            case 41:
            case 42:
            case 44:
                Ruin.cleave(p, at.subtract(d.normalize().scale(3.0)), d, 18.0, 0.9, 14, col);
                break;
            case 16:
            case 22:
            case 49:
                Ruin.bore(p, at.subtract(d.normalize().scale(2.0)).add(0.0, 1.2, 0.0), d.multiply(1.0, 0.0, 1.0), 54.0, 3.4, col);
                break;
            case 17:
            case 18:
            case 21:
            case 23:
            case 24:
            case 47:
            case 65:
            case 67:
            case 82:
                Ruin.cleave(p, at.subtract(d.normalize().scale(3.0)), d, 60.0, 3.0, 46, col);
                break;
            case 33:
            case 48:
            case 58:
            case 66:
            case 68:
            case 95:
            case 96:
                Ruin.crater(p, at, 13.0, col);
                break;
            case 43:
            case 45:
            case 46:
            case 51:
            case 53:
            case 54:
            case 55:
            case 56:
            case 64:
            case 76:
            case 77:
            case 78:
            case 79:
            case 81:
            case 91:
            case 92:
                Ruin.crater(p, at, 8.0, col);
                break;
            case 59:
                Ruin.crater(p, at, 17.0, col);
                break;
            case 60:
                Ruin.reap(p, at, d, 54.0, 24.0, 1, col);
                break;
            case 61:
                Ruin.cleave(p, at.subtract(d.normalize().scale(3.0)), d, 72.0, 3.6, 52, col);
                break;
            case 62:
                Ruin.reap(p, at, d, 66.0, 32.0, 2, col);
                Ruin.crater(p, at, 6.0, col);
                break;
            case 93:
                Ruin.bore(p, at.add(0.0, 1.2, 0.0), d.multiply(1.0, 0.0, 1.0), 34.0, 3.0, col);
                break;
            case 94:
                Ruin.cleave(p, at.subtract(d.normalize().scale(3.0)), d, 50.0, 2.4, 38, col);
                break;
            case 97:
                Ruin.crater(p, at, 14.0, col);
                Ruin.cleave(p, at, d, 70.0, 3.4, 52, col);
        }
    }
}
