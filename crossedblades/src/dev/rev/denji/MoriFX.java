package dev.rev.denji;

import net.minecraft.world.phys.Vec3;

final class MoriFX {
    static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    static final Vec3 X = new Vec3(1.0, 0.0, 0.0);
    static final Vec3 Z = new Vec3(0.0, 0.0, 1.0);
    static final int WHITE = 16383999;
    static final int BLUE = 2276095;
    static final double TAU = Math.PI * 2;

    MoriFX() {
    }

    static Vec3 off(Vec3 var0, Vec3 var1, double var2) {
        return var0.add(var1.scale(var2));
    }

    static Vec3 ring(Vec3 var0, Vec3 var1, Vec3 var2, double var3, double var5) {
        return off(off(var0, var1, var5 * Math.cos(var3)), var2, var5 * Math.sin(var3));
    }

    static float cap(double var0) {
        return (float)Math.max(0.0, Math.min(1.0, var0));
    }

    static void line(CineFX.Brush var0, Vec3 var1, Vec3 var2, float var3, float var4, int var5, float var6) {
        var0.ribbon(CineFX.STREAK, var1, var2, var3, var4, var5, var6 * 0.68F, var6 * 0.68F);
        var0.ribbon(IchigoFX.Paint.PEN, var1, var2, var3 * 0.26F, var4 * 0.26F, 16383999, var6, var6);
    }

    static void sparks(Vec3 var0, Vec3 var1, int var2, float var3, int var4) {
        for (int var5 = 0; var5 < CineFX.amount((double)var4); var5++) {
            Vec3 var6 = CineFX.ball().normalize().scale((0.13 + CineFX.r() * 0.29) * (double)var3);
            CineFX.spark(
                off(var0, var6, 0.52),
                off(var6, var1, (0.14 + CineFX.r() * 0.32) * (double)var3),
                (0.018F + 0.021F * (float)CineFX.r()) * var3,
                5.0F + 4.0F * (float)CineFX.r(),
                5 + var5 % 6,
                var5 % 3 == 0 ? 16383999 : var2,
                0.022F
            );
        }
    }

    static void blow(Vec3 var0, Vec3 var1, int var2, int var3) {
        if (!CineFX.capturing() && var2 != 4) {
            if (var3 >= 98) {
                KataFX.touch(var0, var1, var2, var3);
                return;
            }

            int var4 = Mori.color(var3);
            boolean var5 = var2 >= 3;
            Vec3 var6 = var1.lengthSqr() < 0.01 ? Z : var1.normalize();
            float var7 = var5 ? 1.33F : (var2 == 2 ? 0.97F : 0.71F);
            CineFX.shock(var0, var6, var7 * 1.55F, var5 ? 7 : 5, 16383999, var4);
            sparks(var0, var6, var4, var7, var5 ? 14 : 7);
            CineFX.add(5, (var5x, var6x) -> {
                float var7x = cap((double)(1.0F - var6x / 5.0F));
                var5x.board(CineFX.GLOW, var0, 1.12F * var7 * var7x, 0.0F, var4, 0.69F * var7x);
                var5x.board(CineFX.FLARE, var0, 0.92F * var7 * var7x, 0.32F, 16383999, 0.86F * var7x);
                if (var5) {
                    line(var5x, off(var0, var6, -0.21), off(var0, var6, 0.56 + (double)var6x * 0.57), var7 * 0.24F, 0.0F, var4, var7x);
                }
            });
        }
    }

    static void spiral(Vec3 var0, Vec3 var1, Vec3 var2, float var3, int var4, int var5, boolean var6) {
        Vec3 var7 = var1.subtract(var0);
        Vec3 var8 = var7.normalize();
        Vec3 var9 = var8.cross(var2).normalize();
        if (!(var7.lengthSqr() < 0.2)) {
            CineFX.add(
                var5,
                (var9x, var10) -> {
                    float var11 = cap((double)((float)var5 - var10) / ((double)var5 * 0.62));
                    float var12 = cap((double)(var10 + 1.0F) / 2.0);

                    for (int var13 = 0; var13 < 2; var13++) {
                        Vec3 var14 = null;

                        for (int var15 = 0; var15 <= 26; var15++) {
                            double var16 = (double)var15 / 26.0;
                            double var18 = var16 * (double)var12;
                            double var20 = (double)var3 * (0.31 + 0.69 * Math.sin(var16 * Math.PI)) * (1.0 + 0.08 * (double)var10);
                            Vec3 var22 = ring(
                                off(var0, var7, var6 ? 1.0 - var18 : var18),
                                var2,
                                var9,
                                (double)var13 * Math.PI + 11.121237993707867 * var16 - 0.52 * (double)var10,
                                var20
                            );
                            if (var14 != null) {
                                line(var9x, var14, var22, 0.125F * var11, 0.112F * var11, var4, var11 * cap(5.0 * var16) * cap((1.03 - var16) * 5.0));
                            }

                            var14 = var22;
                        }
                    }

                    for (int var23 = 0; var23 < 3; var23++) {
                        double var24 = 0.15 + 0.29 * (double)var23;
                        if ((double)var12 >= var24) {
                            var9x.disc(
                                CineFX.RING,
                                off(var0, var7, var6 ? 1.0 - var24 : var24),
                                var8,
                                var3 * (1.0F + var10 * 0.36F),
                                (float)var23 + var10 * 0.12F,
                                var4,
                                var11 * 0.63F
                            );
                        }
                    }
                }
            );
        }
    }

    static void dragon(Strike.S var0, double var1, int var3, float var4) {
        Vec3 var5 = var0.p(0.72, 1.03, 0.0);
        Vec3 var6 = var0.end(var1);
        Vec3 var7 = var6.subtract(var5);
        if (!(var7.lengthSqr() < 0.16)) {
            Vec3 var8 = var7.normalize();
            Vec3 var9 = var8.cross(var0.side).normalize();
            int var10 = var0.f == 99 ? 16730224 : (var0.f == 104 ? 10131199 : 2276095);
            CineFX.add(
                10,
                (var8x, var9x) -> {
                    float var10x = cap(((double)var9x + 0.32) / 2.95);
                    float var11 = cap((double)((10.0F - var9x) / 6.0F));
                    float var12 = var11 * var4;
                    double var13 = (double)cap(((double)var9x - 1.6) / 8.4);
                    Vec3 var15 = null;
                    Vec3 var16 = null;
                    float var17 = 0.0F;

                    for (int var18 = 0; var18 <= 32; var18++) {
                        double var19 = (double)var18 / 32.0;
                        double var21 = var13 + ((double)var10x - var13) * var19;
                        double var23 = (Math.PI * 2) * (var21 * 1.42 + 0.31 * (double)var3) - 0.26 * (double)var9x;
                        double var25 = Math.sin(Math.PI * var21) * (double)var4;
                        Vec3 var27 = ring(off(var5, var7, var21), var0.side, var9, var23, var25 * 0.7);
                        float var28 = (float)(Math.sin(Math.PI * var19 * 0.58) * (double)var12 * (0.61 + 0.12 * Math.cos(11.0 * var19)));
                        if (var15 != null) {
                            var8x.ribbon(CineFX.STREAK, var15, var27, var17 * 2.9F, var28 * 2.9F, var10, var11 * 0.56F, var11 * 0.57F);
                            var8x.ribbon(IchigoFX.Paint.PEN, var15, var27, var17 * 0.96F, var28 * 0.96F, 7137023, var11 * 0.65F, var11 * 0.67F);
                            line(var8x, var15, var27, var17 * 0.43F, var28 * 0.45F, 16383999, var11 * 0.82F);
                            if (var18 % 2 == 1) {
                                Vec3 var29 = off(ring(var27, var0.side, var9, var23 + 0.74, (double)var28 * 1.27), var8, -0.7 * (double)var12);
                                line(var8x, var27, var29, var28 * 0.55F, 0.0F, var10, var11);
                            }
                        }

                        var15 = var27;
                        var16 = var27;
                        var17 = var28;
                    }

                    var8x.board(CineFX.GLOW, var16, 1.64F * var12, 0.0F, var10, var11 * 0.95F);

                    for (int var32 : new int[]{-1, 1}) {
                        Vec3 var22 = off(off(var16, var0.side, (double)var32 * 0.26 * (double)var12), var9, 0.18 * (double)var12);
                        Vec3 var33 = off(off(var22, var0.side, (double)var32 * 0.32 * (double)var12), var9, 0.52 * (double)var12);
                        line(var8x, var22, off(var33, var8, -1.14 * (double)var12), 0.25F * var12, 0.0F, var10, var11);
                        line(var8x, var22, off(var16, var8, 0.65 * (double)var12), 0.21F * var12, 0.055F * var12, var10, var11);
                        var8x.board(CineFX.GLOW, var22, 0.21F * var12, 0.0F, 16383999, var11);
                        Vec3 var24 = var22;

                        for (int var34 = 1; var34 <= 7; var34++) {
                            Vec3 var26 = off(
                                off(
                                    off(var22, var8, (double)(-var34) * 0.38 * (double)var12),
                                    var0.side,
                                    (double)var32 * (0.26 + 0.14 * (double)var34) * (double)var12
                                ),
                                var9,
                                0.29 * (double)var12 * Math.sin((double)var9x * 0.5 + (double)var34 * 0.84)
                            );
                            line(var8x, var24, var26, 0.071F * var12, 0.054F * var12, var10, var11);
                            var24 = var26;
                        }
                    }
                }
            );
        }
    }

    static void halo(Vec3 var0, Vec3 var1, Vec3 var2, int var3, float var4, int var5, boolean var6) {
        Vec3 var7 = var1.cross(var2).normalize();
        CineFX.add(var5, (var8, var9) -> {
            float var10 = cap(((double)var9 + 0.1) / 3.0) * cap((double)((float)var5 - var9) * 0.19);
            float var11 = var4 * (0.21F + 0.79F * cap((double)((var9 + 1.0F) / 5.0F)));
            var8.disc(CineFX.RING, var0, var1, 2.02F * var11, 0.07F * var9, var3, 0.54F * var10);
            JinFX.hoop(var8, var0, var1, var2, (double)var11 * 0.81, 0.037F, var3, var10);
            JinFX.hoop(var8, var0, var1, var2, (double)var11, 0.022F, 16383999, var10 * 0.78F);
            int var12 = var6 ? 19 : 12;

            for (int var13 = 0; var13 < var12; var13++) {
                double var14 = (double)var13 * (Math.PI * 2) / (double)var12 + 0.057 * (double)var9;
                Vec3 var16 = ring(var0, var2, var7, var14, 0.9 * (double)var11);
                if (var6) {
                    Vec3 var22 = off(var16, var1, (double)var10 * 1.8);
                    Vec3 var23 = off(var16, var1, (double)(-var10) * 0.7);
                    var8.ribbon(IchigoFX.Paint.PEN, var23, var22, 0.103F, 0.094F, 3542808, var10, var10);
                    line(var8, off(var22, var1, -0.27 * (double)var10), var22, 0.128F, 0.128F, var3, var10);
                    var8.board(CineFX.GLOW, var22, 0.26F, 0.2F, var3, var10);
                } else {
                    Vec3 var17 = ring(var0, var2, var7, var14, 1.23 * (double)var11);

                    for (int var21 : new int[]{-1, 1}) {
                        line(var8, ring(var0, var2, var7, var14 + 0.09 * (double)var21, 0.87 * (double)var11), var17, 0.042F, 0.012F, var3, var10);
                    }

                    var8.board(CineFX.GLOW, var16, 0.21F, 0.1F, var3, var10);
                }
            }
        });
    }

    static void cloud(Vec3 var0, int var1, boolean var2) {
        int var3 = var2 ? 9 : 5;

        for (int var4 = 0; var4 < var3; var4++) {
            Vec3 var5 = ring(var0, X, Z, (double)var4 * (Math.PI * 2) / (double)var3, 0.42 + (double)(var4 % 3) * 0.42);
            CineFX.puff(var5, new Vec3(0.0, 0.026, 0.0), var2 ? 1.81F : 1.26F, 0.052F, 12, 5465211, 0.53F);
        }

        CineFX.shock(var0, UP, var2 ? 5.0F : 3.0F, 10, var1, 9081291);
    }

    static void storm(Strike.S var0, Vec3 var1, boolean var2) {
        int var3 = Mori.color(var0.f);
        Vec3 var4 = off(var1, UP, var2 ? 8.1 : 5.9);
        cloud(var4, var3, var2);
        if (var0.f == 107 && var2) {
            halo(off(var1, UP, 0.14), UP, X, var3, 4.0F, 13, false);
        }

        for (int var5 = 0; var5 < (var2 ? 4 : 2); var5++) {
            Vec3 var6 = ring(var4, X, Z, (double)var5 * 2.37 + (double)var0.f, 0.4 + (double)var5 * 0.64);
            SungFX.bolt(var6, var1, var5 == 0 ? 16383999 : var3, (var5 == 0 ? 0.15F : 0.078F) * (var2 ? 1.12F : 0.81F), 6 + var5);
        }

        CineFX.shock(off(var1, UP, 0.12), UP, var2 ? 6.8F : 3.3F, 10, 16383999, var3);
        sparks(var1, UP, var3, var2 ? 1.65F : 1.0F, var2 ? 22 : 9);
    }

    static void arcKick(Strike.S var0, Denji.Move var1, int var2) {
        boolean var3 = var1 == Denji.Move.COUNTER
            || var1 == Denji.Move.SLASH5
            || var1 == Denji.Move.EXECUTION && var2 == 4
            || var1 == Denji.Move.SIGNATURE && var2 == 2;
        int var4 = var1 != Denji.Move.SLASH2 && var1 != Denji.Move.SLASH5 && var2 % 2 != 1 ? 1 : -1;

        double var5 = switch (var1) {
            case SLASH2 -> 0.14;
            case SLASH3, LUNGE, GRIP -> 1.32;
            case SMASH, SLASH5 -> -1.42;
            case CROSS -> 0.98;
            case FLURRY -> 0.29;
            default -> 0.41;
        };
        Vec3 var7 = off(var0.side.scale(Math.cos(var5)), UP, Math.sin(var5));
        float var8 = var3 ? 2.0F : 1.51F;
        boolean var9 = Mori.staff(var0.f) && (var1 == Denji.Move.FLURRY || var1 == Denji.Move.SMASH);
        if (var9) {
            var8 += 0.7F;
        }

        Vec3 var10 = var0.p(0.15, var1 == Denji.Move.SLASH2 ? 0.61 : 1.01, 0.0);
        double var11 = var1 == Denji.Move.SLASH4 ? 2.76 : (var1 == Denji.Move.FLURRY ? 1.06 : 1.64);
        SungFX.arc(
            var1x -> var10,
            var0.way,
            var7,
            (double)(-var4) * var11,
            (double)var4 * var11,
            var8,
            var3 ? 0.42F : 0.265F,
            var3 ? 6 : 4,
            var0.f,
            var0.own ? 0.57F : 0.91F,
            0.0F
        );
        if (var3 || var0.f == 102 || var1 == Denji.Move.SIGNATURE) {
            if (!var0.own) {
                CineFX.ghost(var0.e, null, 5, Mori.color(var0.f), 0.31F);
            }

            SungFX.arc(
                var1x -> off(var10, UP, 0.11),
                var0.way,
                var7,
                (double)(-var4) * var11,
                (double)var4 * 0.91 * var11,
                var8 + 0.29F,
                0.104F,
                5,
                var0.f,
                0.48F,
                0.56F
            );
        }
    }

    static void at(Strike.S var0, String var1, int var2) {
        if (var2 >= 0 && !CineFX.capturing() && !var1.isEmpty()) {
            int var3 = Mori.color(var0.f);
            boolean var4 = Mori.staff(var0.f);
            Vec3 var5 = var0.p(0.0, 1.03, 0.0);
            Vec3 var6 = var0.p(0.0, 0.11, 0.0);
            if (var1.startsWith("shift")) {
                if (var2 == 2) {
                    if (var0.f >= 105) {
                        halo(var0.p(-0.74, 1.5, 0.0), var0.way, var0.side, var3, 1.68F, 25, var0.f == 106);
                    }

                    spiral(var6, var0.p(0.0, 2.5, 0.0), var0.side, var0.own ? 0.47F : 1.1F, var3, 17, true);
                }

                if (var2 >= 6 && var2 < 18 && var2 % 3 == 0 && !var0.own) {
                    for (int var13 = 0; var13 < 5; var13++) {
                        Vec3 var16 = ring(var5, X, Z, (double)var2 * 0.6 + (double)var13 * (Math.PI * 2) / 5.0, 1.44);
                        CineFX.spark(var16, var5.subtract(var16).scale(0.17), 0.038F, 7.0F, 7, var3, 0.01F);
                    }
                }

                if (var2 == 18) {
                    CineFX.shock(var6, UP, var4 ? 4.7F : 3.2F, 11, 16383999, var3);
                    sparks(var6, UP, var3, 1.04F, 15);
                }
            } else {
                if (var1.startsWith("dodge") || var1.equals("lunge") || var1.equals("dash")) {
                    if (var2 > 0 && var2 <= 6 && var2 % 2 == 1) {
                        if (!var0.own) {
                            CineFX.ghost(var0.e, null, var0.f == 102 ? 7 : 5, var3, 0.39F);
                        }

                        for (int var7 = 0; var7 < 4; var7++) {
                            Vec3 var8 = var0.p(0.0, 0.3 + 0.24 * (double)var7, (double)(var7 % 2 == 0 ? 1 : -1) * 0.44);
                            CineFX.spark(var8, var0.e.getDeltaMovement().scale(-0.5), 0.036F, 8.0F, 6, var7 % 2 == 1 ? var3 : 16383999, 0.0F);
                        }
                    }

                    if (var2 == 1) {
                        CineFX.shock(var5, var0.way, 1.73F, 7, 16383999, var3);
                    }

                    if (var1.startsWith("dodge")) {
                        return;
                    }
                }

                if (var1.equals("parry") && var2 == 1) {
                    CineFX.shock(var0.p(0.84, 1.29, 0.0), var0.way, 1.8F, 5, 16383999, var3);
                }

                Denji.Move var12 = null;

                for (Denji.Move var11 : Denji.Move.values()) {
                    if (var11.clip.equals(var1)) {
                        var12 = var11;
                        break;
                    }
                }

                if (var12 != null) {
                    if (var12 == Denji.Move.ULTIMATE && var2 == 2 && var4) {
                        if (var0.f >= 105) {
                            halo(var0.p(-0.66, 1.6, 0.0), var0.way, var0.side, var3, 2.56F, 29, var0.f == 106);
                        }

                        cloud(off(var0.there(19.0, 7.0), UP, 6.0), var3, true);
                    }

                    if (var12 == Denji.Move.BURST && var2 == 4) {
                        spiral(var0.p(0.0, 2.1, 0.0), var6, var0.side, 1.17F, var3, 9, true);
                    }

                    if (var12 == Denji.Move.GRIP && var2 == 5) {
                        spiral(var0.p(0.68, 1.18, 0.16), var0.end(var4 ? 10.0 : 6.0), var0.side, 0.51F, var3, 6, true);
                    }

                    int[] var15 = Mori.beats(var0.f, var12);

                    for (int var17 = 0; var17 < var15.length; var17++) {
                        if (var2 == var15[var17] - 1
                            && (!var4 || var12 != Denji.Move.SIGNATURE && var12 != Denji.Move.ULTIMATE)
                            && var12 != Denji.Move.BURST
                            && (var12 != Denji.Move.GRIP || var17 != 0)) {
                            arcKick(var0, var12, var17);
                        }

                        if (var2 == var15[var17]) {
                            switch (var12) {
                                case SMASH:
                                    CineFX.shock(var0.p(1.8, 0.12, 0.0), UP, 4.5F, 9, 16383999, var3);
                                case SLASH5:
                                case CROSS:
                                case FLURRY:
                                default:
                                    break;
                                case WAVE:
                                    dragon(var0, var0.f >= 105 ? 23.0 : (var0.f == 104 ? 17.0 : 14.0), 0, 1.04F);
                                    break;
                                case BURST:
                                    CineFX.shock(var6, UP, var0.f >= 105 ? 6.5F : 5.1F, 10, var3, 16383999);
                                    if (var0.f == 107 || var0.f == 101) {
                                        halo(var6, UP, X, var3, 2.38F, 12, false);
                                    }

                                    sparks(var6, UP, var3, 1.0F, 11);
                                    break;
                                case SIGNATURE:
                                    if (var4) {
                                        Vec3 var19 = var0.p(0.91, 1.07, 0.17);
                                        Vec3 var20 = var0.end(var0.f >= 105 ? 26.0 : (var0.f == 103 ? 22.0 : 18.0));
                                        spiral(var19, var20, var0.side, var0.f == 103 ? 1.24F : 0.81F, var3, 8, false);
                                        CineFX.shock(var20, var0.look, 2.92F, 7, 16383999, var3);
                                        if (var0.f >= 106) {
                                            CineFX.shock(var6, UP, 4.2F, 8, var3, 16383999);
                                        }
                                    } else if (var17 == 2) {
                                        CineFX.shock(var0.p(1.53, 1.16, 0.0), var0.way, 2.88F, 7, 16383999, var3);
                                    }
                                    break;
                                case ULTIMATE:
                                    if (var4) {
                                        if (var0.f == 106 && var17 < 2) {
                                            spiral(var0.p(0.0, 4.6, 0.0), var6, var0.side, 4.31F, var3, 8, true);
                                        } else {
                                            storm(var0, var0.there(var0.f >= 105 ? 21.0 : 16.0, 7.0), var17 == 2);
                                        }
                                    } else {
                                        dragon(var0, 18.0, var17, var17 == 2 ? 1.42F : 0.86F);
                                    }
                                    break;
                                case EXECUTION:
                                    if (var17 == 4) {
                                        Vec3 var18 = var0.there(16.0, 3.0);
                                        if (var4) {
                                            storm(var0, var18, true);
                                        } else {
                                            dragon(var0, 8.0, 2, 1.41F);
                                        }

                                        if (var0.f == 106) {
                                            halo(off(var18, UP, 3.5), UP, X, var3, 2.48F, 12, true);
                                        }

                                        if (var0.f == 104 || var0.f == 99) {
                                            spiral(var18, off(var18, UP, 3.8), var0.side, 1.8F, var3, 9, false);
                                        }
                                    }
                            }
                        }
                    }
                }
            }
        }
    }
}
