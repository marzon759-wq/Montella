package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class SwordStroke {
    private final ArrayList<SwordStroke.Mark> path = new ArrayList<>(26);
    private Vec3 anchor;
    private static final int PAPER = 16776957;

    SwordStroke() {
    }

    void clear() {
        this.path.clear();
        this.anchor = null;
    }

    private static float pressure(String var0, float var1, boolean var2, int var3) {
        if (var1 < 0.0F) {
            return 1.0F;
        } else {
            float var4 = switch (var0) {
                case "slash1", "slash2" -> var1 - 4.0F;
                case "slash3", "counter" -> var1 - 7.0F;
                case "slash4" -> var1 - 5.0F;
                case "slash5" -> var1 - 9.0F;
                case "wave" -> var1 - 8.0F;
                case "cross" -> !var2 && Math.abs(var1 - 8.0F) < Math.abs(var1 - 11.0F) ? var1 - 8.0F : var1 - 11.0F;
                case "lunge", "dash" -> var1 - 6.0F;
                case "smash" -> var1 - 13.0F;
                case "ultimate" -> var1 - 23.0F;
                case "flurry" -> var1 - (float)(4 * Math.max(1, Math.min(5, Math.round(var1 / 4.0F))));
                case "execution" -> Finale.delta(var3, var1);
                default -> 0.0F;
            };
            return 0.08F + 0.92F * IchigoFX.sat((var4 + 3.1F) * 0.51F) * IchigoFX.sat((3.6F - var4) * 0.52F);
        }
    }

    void sample(float var1, Vec3 var2, float var3, Vector3f var4, Vector3f var5, String var6, float var7, boolean var8, int var9) {
        if (this.anchor == null || var2.distanceToSqr(this.anchor) > 144.0) {
            this.clear();
            this.anchor = var2;
        }

        SwordStroke.Mark var10 = this.path.isEmpty() ? null : this.path.get(this.path.size() - 1);
        if (var10 == null || !(var1 - var10.time < 0.105F)) {
            float var11 = (float)(var2.x - this.anchor.x);
            float var12 = (float)(var2.y - this.anchor.y);
            float var13 = (float)(var2.z - this.anchor.z);
            var4.rotateY(var3).add(var11, var12, var13);
            var5.rotateY(var3).add(var11, var12, var13);
            if (var10 != null && (var4.distanceSquared(var10.point) > 27.0F || var5.distanceSquared(var10.hand) > 11.0F || var1 - var10.time > 1.68F)) {
                this.path.clear();
            }

            while (!this.path.isEmpty() && (var1 - this.path.get(0).time > 3.85F || this.path.size() > 25)) {
                this.path.remove(0);
            }

            this.path.add(new SwordStroke.Mark(var1, var5, var4, pressure(var6, var7, var8, var9)));
        }
    }

    private static Vector3f curve(Vector3f var0, Vector3f var1, Vector3f var2, Vector3f var3, float var4, float var5, float var6) {
        float var7 = var4 * var4;
        float var8 = 1.0F - var4;
        float var9 = var8 * var8 * var4 * var5;
        float var10 = -var7 * var8 * var6;
        return new Vector3f(var1)
            .mul(1.0F - var7 * (3.0F - 2.0F * var4) - var10)
            .fma(var7 * (3.0F - 2.0F * var4) + var9, var2)
            .fma(-var9, var0)
            .fma(var10, var3);
    }

    private static SwordStroke.Mark interpolate(SwordStroke.Mark var0, SwordStroke.Mark var1, SwordStroke.Mark var2, SwordStroke.Mark var3, float var4) {
        float var5 = var2.time - var1.time;
        float var6 = var5 / (var2.time - var0.time);
        float var7 = var5 / (var3.time - var1.time);
        Vector3f var8 = curve(var0.hand, var1.hand, var2.hand, var3.hand, var4, var6, var7);
        Vector3f var9 = curve(var0.point, var1.point, var2.point, var3.point, var4, var6, var7);
        float var10 = (1.0F - var4) * var1.hand.distance(var1.point) + var4 * var2.hand.distance(var2.point);
        if (var9.distanceSquared(var8) > 0.001F) {
            var9.sub(var8).normalize(var10).add(var8);
        }

        return new SwordStroke.Mark(var1.time + var5 * var4, var8, var9, var1.pressure + (var2.pressure - var1.pressure) * var4);
    }

    private static void mark(VertexConsumer var0, Matrix4f var1, SwordStroke.Mark var2, float var3, int var4, float var5) {
        Vector3f var6 = var2.point;
        Vector3f var7 = var2.hand;
        IchigoFX.pt(var0, var1, var6.x + (var7.x - var6.x) * var3, var6.y + (var7.y - var6.y) * var3, var6.z + (var7.z - var6.z) * var3, var4, var5);
    }

    private static void strip(
        VertexConsumer var0,
        Matrix4f var1,
        SwordStroke.Mark var2,
        SwordStroke.Mark var3,
        float var4,
        float var5,
        float var6,
        float var7,
        int var8,
        int var9,
        float var10,
        float var11,
        float var12
    ) {
        mark(var0, var1, var2, var4, var8, var10);
        mark(var0, var1, var2, var5, var9, var10 * var12);
        mark(var0, var1, var3, var7, var9, var11 * var12);
        mark(var0, var1, var3, var6, var8, var11);
    }

    private static void paint(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, SwordStroke.Mark var4, SwordStroke.Mark var5, float var6, float var7, float var8
    ) {
        float var9 = var6 * var8;
        float var10 = var7 * var8;
        float var11 = 0.86F + 0.12F * IchigoFX.sin(var4.time * 4.9F) + 0.085F * IchigoFX.sin(var4.time * 17.0F);
        float var12 = 0.86F + 0.12F * IchigoFX.sin(var5.time * 4.9F) + 0.085F * IchigoFX.sin(var5.time * 17.0F);
        strip(var0, var1, var4, var5, -var9 * 0.26F, var9 * 0.22F, -var10 * 0.26F, var10 * 0.22F, var2.glow(), var2.glow(), var6 * 0.21F, var7 * 0.21F, 0.07F);
        strip(var0, var1, var4, var5, -0.055F * var9, var9 * var11, -0.055F * var10, var10 * var12, var2.dark(), var2.body(), var6 * 0.93F, var7 * 0.93F, 0.16F);
        strip(
            var0,
            var1,
            var4,
            var5,
            -0.008F * var9,
            var9 * 0.66F * var11,
            -0.008F * var10,
            var10 * 0.66F * var12,
            var2.flame(),
            var2.body(),
            var6 * 0.9F,
            var7 * 0.9F,
            0.5F
        );
        strip(var0, var1, var4, var5, 0.0F, var9 * 0.19F, 0.0F, var10 * 0.19F, var2.glow(), var2.flame(), var6, var7, 0.55F);
        strip(var0, var1, var4, var5, 0.0F, var9 * 0.048F, 0.0F, var10 * 0.048F, 16776957, var2.edge(), var6, var7, 1.0F);
        strip(
            var0,
            var1,
            var4,
            var5,
            -var9 * 0.104F,
            -var9 * 0.128F,
            -var10 * 0.104F,
            -var10 * 0.128F,
            var2.edge(),
            var2.glow(),
            var6 * 0.93F,
            var7 * 0.93F,
            0.72F
        );
        float var13 = 0.4F + 0.12F * var11;
        float var14 = 0.4F + 0.12F * var12;
        strip(
            var0,
            var1,
            var4,
            var5,
            var9 * var13,
            var9 * (var13 + 0.024F),
            var10 * var14,
            var10 * (var14 + 0.024F),
            var2.glow(),
            var2.edge(),
            var6 * 0.84F,
            var7 * 0.84F,
            0.23F
        );
        if (var3 != 11 && var3 != 12) {
            float var15 = (var4.time + var5.time) * 0.5F;
            if (var3 == 16 || var3 == 15 || var3 == 22 || var3 == 24) {
                strip(
                    var0,
                    var1,
                    var4,
                    var5,
                    var9 * 0.26F,
                    var9 * (0.69F + 0.34F * var11),
                    var10 * 0.26F,
                    var10 * (0.69F + 0.34F * var12),
                    var2.body(),
                    var2.glow(),
                    var6 * 0.75F,
                    var7 * 0.75F,
                    IchigoFX.sat(0.13F + IchigoFX.sin(var15 * 10.0F))
                );
            } else if (var3 != 20 && var3 != 19 && var3 != 23 && var3 != 17) {
                strip(
                    var0,
                    var1,
                    var4,
                    var5,
                    var9 * 0.63F,
                    var9 * (0.65F + 0.04F * var11),
                    var10 * 0.63F,
                    var10 * (0.65F + 0.04F * var12),
                    var2.body(),
                    var2.glow(),
                    var6,
                    var7,
                    0.73F
                );
            } else {
                float var16 = IchigoFX.sat(0.45F + 0.63F * IchigoFX.sin(var15 * 11.0F));
                strip(
                    var0,
                    var1,
                    var4,
                    var5,
                    0.27F * var9,
                    0.39F * var9,
                    0.295F * var10,
                    0.32F * var10,
                    var2.edge(),
                    var2.glow(),
                    var16 * var6,
                    var16 * var7,
                    0.26F
                );
            }
        }
    }

    void draw(
        VertexConsumer var1, Matrix4f var2, float var3, Vec3 var4, float var5, int var6, boolean var7, boolean var8, boolean var9, boolean var10, boolean var11
    ) {
        if (this.path.size() >= 2 && this.anchor != null) {
            IchigoFX.Ink var12 = var9 ? IchigoFX.GOLD : IchigoFX.bladeInk(var6, var7);
            float var13 = var11 ? 1.64F : (var10 ? 1.46F : (var8 ? 3.62F : (var6 != 14 && var6 != 17 ? 2.97F : 2.24F)));
            float var10000;
            if (var11) {
                var10000 = 0.17F;
            } else if (var10) {
                var10000 = 0.26F;
            } else if (var8) {
                var10000 = 0.88F;
            } else if (var7) {
                var10000 = 0.68F;
            } else {
                switch (var6) {
                    case 11:
                        var10000 = 0.21F;
                        break;
                    case 12:
                        var10000 = 0.34F;
                        break;
                    case 13:
                    case 16:
                    case 23:
                    case 24:
                        var10000 = 0.74F;
                        break;
                    case 14:
                    case 17:
                    case 20:
                        var10000 = 0.445F;
                        break;
                    case 15:
                    case 18:
                    case 19:
                    case 21:
                    case 22:
                    default:
                        var10000 = 0.58F;
                }
            }

            float var14 = var10000;
            Matrix4f var15 = new Matrix4f(var2)
                .rotateY(-var5)
                .translate(
                    (float)(this.anchor.x - var4.x), (float)(this.anchor.y - var4.y), (float)(this.anchor.z - var4.z)
                );
            float var16 = 0.0F;

            for (int var17 = 1; var17 < this.path.size(); var17++) {
                SwordStroke.Mark var18 = this.path.get(var17 - 1);
                SwordStroke.Mark var19 = this.path.get(var17);
                if (!(var3 - var19.time > var13)) {
                    SwordStroke.Mark var20 = this.path.get(Math.max(0, var17 - 2));
                    SwordStroke.Mark var21 = this.path.get(Math.min(var17 + 1, this.path.size() - 1));
                    float var22 = var18.point.distance(var19.point);
                    float var23 = var19.time - var18.time;
                    if (!(var22 < 0.001F) && !(var23 < 0.01F)) {
                        float var24 = IchigoFX.sat((var22 / var23 - (var11 ? 0.19F : 0.048F)) * (var11 ? 1.86F : 1.33F));
                        float var25 = var24 * (var11 ? 0.58F : (var10 ? 0.64F : 1.0F));
                        float var26 = IchigoFX.sat(1.0F - (var3 - var19.time) / var13);
                        float var27 = var25 * var19.pressure * var26 * (2.0F - var26);
                        if (Math.max(var16, var27) < 0.012F) {
                            var16 = var27;
                        } else {
                            int var28 = Math.min(10, Math.max(1, (int)Math.ceil((double)(var22 * 3.38F))));
                            SwordStroke.Mark var29 = var18;
                            float var30 = var16;

                            for (int var31 = 1; var31 <= var28; var31++) {
                                float var32 = (float)var31 / (float)var28;
                                SwordStroke.Mark var33 = var31 == var28 ? var19 : interpolate(var20, var18, var19, var21, var32);
                                float var34 = var16 + (var27 - var16) * var32;
                                paint(var1, var15, var12, var6, var29, var33, var30, var34, var14);
                                Vector3f var35 = var33.point;
                                Vector3f var36 = var29.point;
                                float var37 = 0.018F * var34;
                                IchigoFX.line(
                                    var1,
                                    var15,
                                    var35.x,
                                    var35.y,
                                    var35.z,
                                    (var35.x - var36.x) * 1.77F,
                                    (var35.y - var36.y) * 1.77F,
                                    (var35.z - var36.z) * 1.77F,
                                    var37,
                                    var12.glow(),
                                    16776957,
                                    var34
                                );
                                var29 = var33;
                                var30 = var34;
                            }

                            var16 = var27;
                        }
                    } else {
                        var16 = 0.0F;
                    }
                }
            }
        }
    }

    private static record Mark(float time, Vector3f hand, Vector3f point, float pressure) {
    }
}
