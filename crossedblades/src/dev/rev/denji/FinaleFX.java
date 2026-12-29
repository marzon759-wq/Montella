package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

final class FinaleFX {
    private static final int WHITE = 16775934;
    private static final int NIGHT = 460818;
    private static final IchigoFX.Ink RED = new IchigoFX.Ink(2097173, 7536915, 15993897, 16773311, 16729683);
    private static final IchigoFX.Ink INDIGO = new IchigoFX.Ink(65802, 1050151, 4724856, 14931455, 11295988);
    private static final IchigoFX.Ink MOON = new IchigoFX.Ink(926788, 3242168, 5421811, 16775934, 12188415);
    private static final IchigoFX.Ink ABYSS = new IchigoFX.Ink(65800, 328715, 1773866, 16775934, 11839487);
    private static final WeakHashMap<LivingEntity, FinaleFX.Marks> marks = new WeakHashMap<>();
    private final VertexConsumer v;
    private final Matrix4f actor;
    private final Matrix4f ground;
    private final Matrix4f hit;
    private final int f;
    private final int[] beats;
    private final IchigoFX.Ink c;
    private final float t;
    private final float d;
    private final float life;
    private final float rise;
    private final float fall;
    private final float range;
    private final float dy;
    private final float opacity;
    private final boolean first;
    private final boolean low;

    static boolean blades(int var0) {
        return switch (var0) {
            case 2, 3, 12, 13, 14, 15, 17, 20, 21, 22, 23, 24, 32, 41, 42 -> true;
            default -> false;
        };
    }

    static float angle(int var0, int var1) {
        int var2 = (var1 & 1) == 0 ? 1 : -1;

        return switch (var0) {
            case 2, 21 -> (float)var2 * 0.78F;
            case 3 -> (float)var2 * (0.51F + 0.3F * (float)(var1 % 4));
            default -> (float)var2 * (0.31F + 0.28F * (float)(var1 % 3));
            case 13, 24 -> var1 == 0 ? -0.87F : 1.45F;
            case 14 -> 0.3F * (float)var2 + (float)(var1 % 3 - 1) * 0.33F;
            case 17 -> 0.042F;
            case 20 -> (float)(var1 - 2) * 0.49F;
            case 23 -> 1.16F;
        };
    }

    static void draw(RenderLevelStageEvent var0, LivingEntity var1, int var2, float var3, int var4, IchigoFX.Ink var5) {
        if (!(var3 < 0.0F) && !(var3 >= 44.0F) && var4 != -2) {
            float var6 = var0.getPartialTick();
            Vec3 var7 = var0.getCamera().getPosition();
            Vec3 var8 = var1.getPosition(var6);
            if (!(var7.distanceToSqr(var8) > 3136.0)) {
                FinaleFX.Marks var9 = marks.computeIfAbsent(var1, var0x -> new FinaleFX.Marks());
                float var10 = (float)var1.tickCount + var6 - var3;
                if (var9.pos == null || var2 != var9.form || Math.abs(var9.born - var10) > 4.0F) {
                    var9.born = var10;
                    var9.form = var2;
                    var9.yaw = var1.getViewYRot(var6);
                    var9.pos = var8.add(Vec3.directionFromRotation(0.0F, var9.yaw).scale(var2 >= 31 ? 3.0 : 2.2));
                }

                if (var3 < (float)Finale.end(var2)) {
                    if (var4 >= 0
                        && var1.level().getEntity(var4) instanceof LivingEntity var11
                        && var11 != var1
                        && !var11.isInvisible()
                        && var11.distanceToSqr(var1) < 324.0) {
                        var9.pos = var11.getPosition(var6);
                    } else if (var4 < 0) {
                        var9.pos = var8.add(Vec3.directionFromRotation(0.0F, var1.getViewYRot(var6)).scale(var2 >= 31 ? 3.0 : 2.2));
                    }

                    Vec3 var20 = var9.pos.subtract(var8);
                    if (var20.x * var20.x + var20.z * var20.z > 0.09) {
                        var9.yaw = (float)Math.atan2(-var20.x, var20.z) / (float) (Math.PI / 180.0);
                    }
                }

                float var21 = (float) Math.PI - var9.yaw * (float) (Math.PI / 180.0);
                Matrix4f var22 = var0.getPoseStack().last().pose();
                Matrix4f var13 = space(var22, var8.subtract(var7), var21);
                Matrix4f var14 = space(var22, var9.pos.subtract(var7), var21);
                boolean var15 = var0.getCamera().getEntity() == var1 && !var0.getCamera().isDetached();
                boolean var16 = Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL;
                boolean var17 = var7.distanceToSqr(var9.pos.add(0.0, 1.0, 0.0)) < 1.35;
                float var18 = (float)var9.pos.subtract(var8).horizontalDistance();
                VertexConsumer var19 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                new FinaleFX(var19, var13, var14, var5, var2, var3, var18, (float)(var9.pos.y - var8.y), var15, var16, var17).paint();
                IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
            }
        }
    }

    private static Matrix4f space(Matrix4f var0, Vec3 var1, float var2) {
        return at(var0, (float)var1.x, (float)var1.y, (float)var1.z).rotateY(var2);
    }

    private static Matrix4f at(Matrix4f var0, float var1, float var2, float var3) {
        return new Matrix4f(var0).translate(var1, var2, var3);
    }

    private static float gate(float var0, float var1, float var2, float var3, float var4) {
        return IchigoFX.sat((var0 - var1) / (var2 - var1)) * IchigoFX.sat((var4 - var0) / (var4 - var3));
    }

    private static float smooth(float var0) {
        float var1 = IchigoFX.sat(var0);
        return var1 * var1 * (3.0F - 2.0F * var1);
    }

    private FinaleFX(
        VertexConsumer var1,
        Matrix4f var2,
        Matrix4f var3,
        IchigoFX.Ink var4,
        int var5,
        float var6,
        float var7,
        float var8,
        boolean var9,
        boolean var10,
        boolean var11
    ) {
        this.v = var1;
        this.actor = var2;
        this.ground = var3;
        this.first = var9;
        this.low = var10;
        this.hit = at(var3, 0.0F, 1.07F, 0.0F);
        this.f = var5;
        this.t = var6;
        this.beats = Finale.beats(this.f);
        this.d = this.t - (float)Finale.end(this.f);
        this.life = (float)(44 - Finale.end(this.f));
        this.range = var7;
        this.dy = var8;
        this.rise = smooth(this.t / (float)Finale.end(this.f));
        this.fall = IchigoFX.ease(this.d / this.life);
        this.opacity = gate(this.t, 0.0F, 3.0F, (float)(Finale.end(this.f) + 1), 44.0F) * (var11 ? 0.38F : 1.0F);
        this.c = new IchigoFX.Ink(var4.dark(), var4.body(), var4.flame(), var4.edge(), Finale.color(this.f));
    }

    private void slash(Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        if (!(var3 < -2.4F) && !(var3 >= 8.0F)) {
            float var7 = IchigoFX.ease((var3 + 2.4F) / 3.4F);
            float var8 = IchigoFX.ease((var3 - 1.5F) / 6.5F);
            float var9 = this.opacity * IchigoFX.sat((8.0F - var3) / 4.0F);
            float var10 = -var5 + 2.0F * var5 * var8;
            float var11 = -var5 + 2.0F * var5 * var7;
            Matrix4f var12 = new Matrix4f(var1).rotateZ(var4).rotateY(0.16F);
            this.stroke(var12, var2, var10, 0.0F, 0.0F, var11, 0.0F, 0.0F, var6 * var9, var9);
            if (!this.low) {
                for (int var13 = 0; var13 < 11; var13++) {
                    float var14 = (float)(var13 % 2 == 0 ? 1 : -1) * (0.13F + IchigoFX.hash(var13 * 6 + 2) * 0.65F) * var6 * 2.0F;
                    float var15 = (var11 - var10) * (0.17F + IchigoFX.hash(var13 + 32) * 0.6F);
                    float var16 = var11 - (var11 - var10 - var15) * IchigoFX.hash(var13 + 7);
                    IchigoFX.line(this.v, var12, var16, var14, 0.06F, var15, var14 * 0.41F, 0.0F, 0.013F, var2.body(), var2.edge(), var9);
                }
            }
        }
    }

    private void stroke(Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10) {
        if (!(var9 < 0.001F) && !(var10 < 0.003F)) {
            float var11 = var6 - var3;
            float var12 = var7 - var4;
            float var13 = var8 - var5;

            for (int var14 = 0; var14 < 4; var14++) {
                float var15 = switch (var14) {
                    case 0 -> 1.86F;
                    case 1 -> 1.14F;
                    case 2 -> 0.61F;
                    default -> 0.14F;
                };
                int var16 = var14 == 0 ? var2.glow() : (var14 == 1 ? var2.dark() : (var14 == 2 ? var2.body() : var2.glow()));
                int var17 = var14 == 0 ? var2.flame() : (var14 == 1 ? var2.dark() : (var14 == 2 ? var2.glow() : 16775934));
                IchigoFX.line(this.v, var1, var6, var7, var8, var11, var12, var13, var9 * var15, var16, var17, var14 == 0 ? 0.18F * var10 : var10);
                IchigoFX.line(this.v, var1, var3, var4, var5, -var11, -var12, -var13, var9 * var15, var16, var17, var14 == 0 ? 0.14F * var10 : var10);
            }
        }
    }

    private void wheel(Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6) {
        if (!(var5 < 0.02F) && !(var3 < 0.03F)) {
            for (int var7 = 0; var7 < 3; var7++) {
                float var8 = (float) (Math.PI * 2) * (float)var7 / 3.0F + var4;
                IchigoFX.arc(this.v, var1, var8 - 0.2F, var8 + 2.1F, var3, 0.241F, 0.56F, var2.dark(), var5, true);
                IchigoFX.arc(this.v, var1, var8, var8 + 2.19F, var3, 0.15F, 0.86F, var2.flame(), var5, false);
                IchigoFX.arc(this.v, var1, var8, var8 + 2.15F, var3, 0.051F, 0.86F, var2.edge(), var5, false);
            }

            for (int var11 = 0; var11 < var6; var11++) {
                float var12 = var4 + (float)var11 * (float) (Math.PI * 2) / (float)var6;
                float var9 = IchigoFX.sin(var12) * var3;
                float var10 = IchigoFX.cos(var12) * var3;
                IchigoFX.line(
                    this.v,
                    var1,
                    var9 * 1.12F,
                    0.0F,
                    var10 * 1.12F,
                    (var9 + var10) * 0.25F,
                    0.0F,
                    (var10 - var9) * 0.25F,
                    0.084F,
                    var2.body(),
                    var2.glow(),
                    var5
                );
            }
        }
    }

    private void blast(float var1, float var2, float var3) {
        if (!(var1 < 0.0F) && !(var1 > this.life)) {
            float var4 = IchigoFX.pulse(var1, this.life);
            float var5 = IchigoFX.ease((var1 + 0.6F) / this.life) * var2;
            IchigoFX.ring(this.v, this.ground, this.c, var1, this.life, var2);
            if (!this.low) {
                NineFX.rift(this.v, this.ground, this.c, var1, var2 * 1.18F, this.opacity * 0.82F, 12);
            }

            for (int var6 = 0; var6 < (this.low ? 8 : 26); var6++) {
                float var7 = (float)var6 * 2.39996F;
                float var8 = var5 * (0.22F + 0.84F * IchigoFX.hash(var6 + 71));
                float var9 = IchigoFX.sin(var7) * var8;
                float var10 = IchigoFX.cos(var7) * var8;
                float var11 = var3 * (0.5F + IchigoFX.hash(var6 + 2)) * IchigoFX.sin((float) Math.PI * IchigoFX.sat((var1 + 1.0F) / (this.life + 0.5F)));
                IchigoFX.line(
                    this.v, this.ground, var9, var11, var10, var9 * 0.6F, var11, var10 * 0.6F, 0.19F, this.c.dark(), this.c.glow(), this.opacity * var4
                );
                IchigoFX.line(this.v, this.ground, var9, var11, var10, var9 * 0.51F, var11, var10 * 0.51F, 0.054F, this.c.glow(), 16775934, this.opacity * var4);
            }
        }
    }

    private void beam(IchigoFX.Ink var1, float var2, float var3, float var4, float var5) {
        float var6 = gate(var2, -4.0F, 0.0F, 1.0F, var5) * this.opacity;
        if (!(var6 < 0.01F)) {
            float var7 = this.first ? -0.87F : -0.32F;
            float var8 = (this.range + 3.88F) * IchigoFX.ease((var2 + 4.0F) / 4.0F);
            float var9 = this.first ? 0.42F : 0.14F;
            float var10 = this.first ? 0.56F * var6 : var6;
            float var11 = var3 - (this.first ? 0.31F : 0.0F);
            MirrorFX.wire(this.v, this.actor, var9, var11, var7, 0.0F, this.dy + 1.0F, -var8, var4 * 1.54F, var1.flame(), var1.glow(), var10 * 0.22F);
            MirrorFX.wire(this.v, this.actor, var9, var11, var7, 0.0F, this.dy + 1.0F, -var8, var4, var1.body(), var1.flame(), var10);
            MirrorFX.wire(this.v, this.actor, var9, var11, var7, 0.0F, this.dy + 1.0F, -var8, var4 * 0.47F, var1.glow(), var1.edge(), var10);
            MirrorFX.wire(this.v, this.actor, var9, var11, var7, 0.0F, this.dy + 1.0F, -var8, var4 * 0.18F, 16775934, 16775934, var10);

            for (int var12 = 0; var12 < 4; var12++) {
                float var13 = ((float)var12 * 0.25F + 0.43F + this.t * 0.14F) % 1.0F;
                Matrix4f var14 = at(this.actor, var9 * (1.0F - var13), var11 + (this.dy + 1.0F - var11) * var13, -var8 * var13).rotateX((float) (Math.PI / 2));
                IchigoFX.arc(
                    this.v, var14, this.t + (float)var12, this.t + 4.7F + (float)var12, var4 * (1.1F + 0.9F * var13), 0.093F, 0.7F, var1.glow(), var10, false
                );
            }
        }
    }

    private void paint() {
        if (!(this.opacity < 0.001F)) {
            for (int var1 = 0; var1 < this.beats.length; var1++) {
                float var2 = this.t - (float)this.beats[var1];
                boolean var3 = var1 + 1 == this.beats.length;
                if (!(var2 < -3.0F) && !(var2 > 8.0F)) {
                    if (!this.low && var2 >= 0.0F && var2 < 5.0F) {
                        IchigoFX.spray(this.v, this.hit, this.c, var2, var3 ? 2.3F : 1.11F, var3 ? 21 : 9, 499 + this.f * 73 + var1 * 54);
                    }

                    if (!var3) {
                        this.accent(var1, var2);
                    }
                }
            }

            if (this.f <= 3 || this.f == 11) {
                this.denjiAndFists();
            } else if (this.f < 30) {
                this.ichigo();
            } else if (this.f < 40) {
                this.prism();
            } else {
                this.aizen();
            }
        }
    }

    private void accent(int var1, float var2) {
        float var3 = (var1 & 1) == 0 ? 1.0F : -1.0F;
        float var4 = this.opacity * IchigoFX.pulse(var2, 6.0F);
        Matrix4f var5 = new Matrix4f(this.hit).rotateZ(angle(this.f, var1));
        switch (this.f) {
            case 1:
            case 11:
                if (var2 >= 0.0F) {
                    IchigoFX.ring(this.v, var5.rotateX((float) (Math.PI / 2)), this.c, var2, 5.0F, 0.63F + 0.145F * (float)var1);
                }

                for (int var8 = 0; var8 < 5; var8++) {
                    float var7 = (float)(var8 - 2) * 0.083F;
                    IchigoFX.line(
                        this.v,
                        this.hit,
                        0.0F,
                        var7,
                        -0.12F,
                        -var3 * (0.72F + IchigoFX.hash(var8)),
                        var7 * 0.53F,
                        -1.63F,
                        0.029F,
                        this.c.body(),
                        this.c.edge(),
                        var4
                    );
                }
                break;
            case 2:
            case 3:
                if (!this.first) {
                    IchigoFX.swing(this.v, this.actor, this.c, var2 * 1.37F, angle(this.f, var1), (int)var3, this.f == 3 ? 2.37F : 1.91F, 0.32F);
                }

                this.slash(this.hit, this.c, var2, 0.72F * var3, 0.9F, 0.057F);
                if (this.f == 3) {
                    this.wheel(var5.rotateX(0.53F), this.c, 1.08F, 0.76F * this.t, var4, 12);
                }
                break;
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 12:
            case 13:
            case 21:
            case 22:
            case 23:
            case 24:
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
            default:
                if (!this.first) {
                    IchigoFX.swing(
                        this.v,
                        this.actor,
                        IchigoFX.bladeInk(this.f, IchigoFX.paired(this.f) && var3 < 0.0F),
                        var2 * 1.22F,
                        angle(this.f, var1),
                        (int)var3,
                        2.18F,
                        0.28F
                    );
                }

                this.slash(this.hit, this.c, var2, angle(this.f, var1), 1.6F, 0.098F);
                break;
            case 14:
                this.slash(this.hit, this.c, var2, var3 * (0.18F + (float)var1 * 0.21F), 2.84F, 0.085F);
                NineFX.bolt(this.v, this.hit, RED, var3 * 3.0F, 0.85F, -0.96F, -var3 * 2.0F, -0.61F, 0.82F, 48 * var1, 0.042F, var4);
                break;
            case 15:
                for (int var6 = -1; var6 <= 1; var6++) {
                    this.slash(at(this.hit, 0.0F, (float)var6 * 0.22F, 0.0F), this.c, var2 - 0.18F * (float)var6, var3 * 0.56F, 1.31F, 0.062F);
                }
            case 16:
            case 18:
            case 19:
            case 20:
            case 31:
            case 32:
            case 33:
            case 41:
            case 42:
            case 43:
            case 44:
            case 45:
            case 46:
            case 47:
            case 48:
            case 49:
                break;
            case 17:
                if (var1 == 0 && var2 >= 0.0F) {
                    MirrorFX.loop(
                        this.v,
                        new Matrix4f(this.hit).rotateX((float) (Math.PI / 2)),
                        this.c,
                        26,
                        0.1F + 0.9F * IchigoFX.ease(var2 / 7.0F),
                        0.0F,
                        this.t * 0.08F,
                        0.027F,
                        var4
                    );
                }
        }
    }

    private void denjiAndFists() {
        float var1 = this.opacity;
        float var2 = gate(this.d, -9.0F, -3.0F, 0.5F, this.life) * var1;
        if (this.f == 1 || this.f == 11) {
            boolean var3 = this.f == 11;
            Matrix4f var4 = at(this.hit, 0.0F, 0.0F, -0.28F).rotateZ(var3 ? (float) (Math.PI / 2) : 0.23F);
            float var5 = smooth((this.d + 6.0F) / 6.0F);
            Matrix4f var6 = at(var4, 2.4F * (1.0F - var5) - this.fall * 0.68F, 0.0F, 0.0F).rotateZ((float) (-Math.PI / 2));
            if (this.d >= -8.0F) {
                for (int var7 = 0; var7 < 3; var7++) {
                    NineFX.spiral(
                        this.v, var6, this.c, (float)var7 * (float) (Math.PI * 2) / 3.0F - this.t * 0.67F, 4.0F, 0.2F, 0.85F, 0.0F, 1.49F, 0.13F, var2
                    );
                }

                if (var3) {
                    Matrix4f var20 = at(this.ground, 0.0F, 0.19F, 0.0F);
                    IchigoFX.arc(this.v, new Matrix4f(var20).rotateZ((float) (Math.PI / 2)), -0.54F, 3.8F, 2.5F, 0.42F, 0.68F, this.c.glow(), var2, true);
                    this.stroke(this.hit, this.c, 0.0F, 3.8F, 0.0F, 0.0F, 3.8F - 5.16F * var5, -0.14F, 0.43F, var2);
                }
            }

            if (this.d >= 0.0F) {
                for (int var21 = 0; var21 < 18; var21++) {
                    float var8 = (float)var21 * (float) (Math.PI * 2) / 18.0F;
                    float var9 = (1.2F + 1.8F * IchigoFX.hash(var21 + 17)) * (0.26F + this.fall);
                    float var10 = IchigoFX.cos(var8) * var9 * (var3 ? 0.69F : 1.54F);
                    float var11 = IchigoFX.sin(var8) * var9 * (var3 ? 1.21F : 0.71F);
                    IchigoFX.line(this.v, var4, var10, var11, 0.0F, var10 * 0.91F, var11 * 0.91F, 0.19F, 0.18F, this.c.dark(), this.c.glow(), var2);
                    IchigoFX.line(this.v, var4, var10, var11, 0.0F, var10 * 0.85F, var11 * 0.85F, 0.19F, 0.076F, this.c.glow(), 16775934, var2);
                }

                IchigoFX.ring(this.v, var3 ? this.ground : var4.rotateX((float) (Math.PI / 2)), this.c, this.d, this.life, var3 ? 3.6F : 2.31F);
                if (var3) {
                    this.blast(this.d, 2.72F, 1.32F);
                }
            }
        } else if (this.f == 2) {
            float var12 = smooth((this.d + 5.0F) / 5.0F);

            for (int var14 = -1; var14 <= 1; var14 += 2) {
                Matrix4f var16 = at(this.hit, (float)var14 * (1.0F - var12 - 0.93F * this.fall), 0.12F, (float)(-var14) * 0.19F).rotateZ(0.73F * (float)var14);
                float var18 = var1 * gate(this.t, 4.0F, 9.0F, 32.0F, 39.0F);
                float var22 = 1.2F - 0.86F * this.rise + this.fall * 1.62F;
                this.stroke(var16, this.c, -var22, 0.0F, 0.0F, var22, 0.0F, 0.0F, 0.109F, var18);

                for (int var24 = 0; var24 < 18; var24++) {
                    float var25 = (((float)var24 + this.t * 1.32F) % 18.0F / 9.0F - 1.0F) * var22;
                    IchigoFX.line(this.v, var16, var25, 0.18F * (float)var14, 0.0F, 0.15F, 0.19F * (float)var14, 0.0F, 0.081F, 460818, this.c.edge(), var18);
                }

                this.slash(this.hit, RED, this.d, 0.73F * (float)var14, 3.82F, 0.29F);
                if (!this.first && this.d > -4.0F) {
                    IchigoFX.swing(this.v, this.actor, this.c, this.d + 3.0F, 0.73F * (float)var14, var14, 2.86F, 0.47F);
                }
            }

            if (this.d >= 0.0F) {
                NineFX.fire(this.v, this.hit, this.c, this.d, 2.7F, var1);
            }
        } else {
            for (int var13 = 0; var13 < 4; var13++) {
                float var15 = (float)var13 * (float) Math.PI / 2.0F + this.t * 0.305F;
                float var17 = 1.24F * (1.0F - smooth((this.d + 9.0F) / 7.0F));
                float var19 = 0.36F
                    + 0.31F * (float)var13
                    + 0.28F * IchigoFX.sin(var15 * 2.0F)
                    + 2.18F * smooth((this.d + 15.0F) / 9.0F)
                    - 3.08F * smooth((this.d + 5.0F) / 5.0F);
                Matrix4f var23 = at(this.ground, var17 * IchigoFX.sin(var15), var19, var17 * IchigoFX.cos(var15)).rotateY(var15).rotateX(0.87F);
                if (this.d < -3.0F) {
                    this.wheel(var23, var13 % 2 == 0 ? RED : this.c, 0.49F, this.t * 0.76F, var1, 10);
                }

                NineFX.spiral(this.v, this.ground, this.c, var15, 3.29F, var17 * 0.4F, var17, 0.19F, var19, 0.11F, var1);
            }

            this.wheel(
                at(this.ground, 0.0F, 0.71F + 3.4F * (1.0F - smooth((this.d + 5.0F) / 5.0F)), 0.0F).rotateZ((float) (Math.PI / 2)).rotateX(0.47F),
                RED,
                1.68F + this.fall,
                this.t * 0.81F,
                var2,
                31
            );
            this.blast(this.d, 4.41F, 2.9F);
        }
    }

    private void moon(IchigoFX.Ink var1, float var2, float var3, float var4) {
        if (!(var2 < -5.0F) && !(var2 > this.life)) {
            float var5 = var2 < 0.0F ? -Math.min(this.range * 0.52F, 1.48F) * smooth(-var2 / 5.0F) : IchigoFX.ease(var2 / this.life) * 3.31F;
            float var6 = gate(var2, -5.0F, -1.0F, 2.0F, this.life) * this.opacity;
            Matrix4f var7 = at(this.hit, 0.0F, 0.46F, -var5).rotateZ(var3);
            IchigoFX.crescent(this.v, var7, var1, this.t, 3.26F, var4 * (0.43F + 0.57F * IchigoFX.ease((var2 + 5.0F) / 5.0F)), var6);
        }
    }

    private void ichigo() {
        float var1 = this.opacity;
        float var2 = var1 * gate(this.d, -7.0F, -2.0F, 1.0F, this.life);
        switch (this.f) {
            case 12:
                for (int var21 = 0; var21 < 3; var21++) {
                    float var33 = IchigoFX.ease((this.t - (float)(6 * var21)) / 9.0F);
                    MirrorFX.loop(
                        this.v,
                        this.ground,
                        this.c,
                        4,
                        (2.16F - 1.45F * this.rise + 1.9F * this.fall) * var33,
                        0.04F + (float)var21 * 0.46F * (1.0F - smooth((this.d + 4.0F) / 5.0F)),
                        (float) (Math.PI / 4) + (1.0F - var33) * (float) Math.PI,
                        0.041F,
                        var33 * var1
                    );
                }

                float var22 = 4.7F * (1.0F - smooth((this.d + 6.0F) / 6.0F));
                this.stroke(this.ground, this.c, 0.0F, var22, 0.0F, 0.0F, var22 + 3.4F, 0.0F, 0.16F, var2);
                this.stroke(this.ground, IchigoFX.GOLD, -0.56F, var22 + 2.29F, 0.0F, 0.56F, var22 + 2.29F, 0.0F, 0.093F, var2);
                if (this.d >= 0.0F) {
                    NineFX.spiral(this.v, this.ground, this.c, this.t * 0.71F, 13.0F, 0.52F, 1.35F, 0.03F, 3.8F * this.fall, 0.23F, var1);
                }
                break;
            case 13:
                if (this.d < 0.0F) {
                    IchigoFX.charge(this.v, at(this.hit, 0.0F, 1.87F, 0.0F), this.c, this.t - 17.0F, 15.0F, 1.82F);
                }

                this.moon(this.c, this.d, 1.33F, 3.84F);
                if (this.d >= 0.0F) {
                    for (int var20 = 0; var20 < 7; var20++) {
                        float var32 = this.d - (float)var20 * 0.94F;
                        if (var32 >= 0.0F) {
                            NineFX.rift(this.v, at(this.ground, 0.0F, 0.0F, (float)(-var20) * 0.95F), this.c, var32, 1.0F + 0.23F * (float)var20, var1, 6);
                        }
                    }
                }
                break;
            case 14:
                float var19 = 5.16F * IchigoFX.ease((this.t - 19.0F) / 4.0F);
                Matrix4f var31 = at(this.hit, 0.0F, 0.0F, 0.22F).rotateZ(-0.245F);
                this.stroke(var31, RED, -var19, 0.0F, 0.0F, var19, 0.0F, 0.0F, 0.019F + 0.29F * IchigoFX.pulse(this.d, 7.0F), var1);

                for (int var41 = -1; var41 <= 1; var41 += 2) {
                    NineFX.spark(this.v, at(var31, (float)var41 * var19 * (1.0F - smooth((this.d + 5.0F) / 5.0F)), 0.0F, 0.0F), RED, 0.64F, var2);
                    if (this.d >= 0.0F) {
                        NineFX.bolt(
                            this.v,
                            var31,
                            RED,
                            0.0F,
                            0.0F,
                            0.0F,
                            (float)(5 * var41),
                            (float)var41 * 1.12F * this.fall,
                            -1.0F,
                            58 + var41 + (int)this.t,
                            0.084F,
                            var2
                        );
                    }
                }

                this.slash(var31, RED, this.d, 0.0F, 6.13F, 0.33F);
                break;
            case 15:
                for (int var17 = -5; var17 <= 5; var17++) {
                    for (int var30 = -1; var30 <= 1; var30 += 2) {
                        float var40 = (float)var17 * 0.29F;
                        float var47 = (float)var30 * (1.6F - 0.03F * (float)var17 * (float)var17 - 1.34F * smooth((this.d + 4.0F) / 4.0F) + 1.41F * this.fall);
                        float var50 = (float)var30 * (0.45F + 0.39F * IchigoFX.hash(var17 + 13));
                        IchigoFX.line(this.v, this.hit, var40, var47 - var50, -0.11F, var40 * 0.09F, -var50, 0.15F, 0.161F, RED.dark(), 16775934, var2);
                    }
                }

                if (this.d >= 0.0F) {
                    NineFX.fire(this.v, this.hit, RED, this.d, 2.51F, var1);

                    for (int var18 = 0; var18 < 3; var18++) {
                        IchigoFX.ring(
                            this.v,
                            at(this.hit, 0.0F, 0.0F, (float)(-var18) * 0.71F).rotateX((float) (Math.PI / 2)),
                            RED,
                            this.d - 1.42F * (float)var18,
                            9.0F,
                            2.0F + (float)var18 * 0.44F
                        );
                    }
                }
                break;
            case 16:
                Matrix4f var16 = at(this.actor, this.first ? 0.44F : 0.0F, this.first ? 1.25F : 1.78F, -0.97F);
                float var29 = var1 * gate(this.t, 1.0F, 8.0F, 31.0F, 35.0F);
                IchigoFX.charge(this.v, var16, RED, this.t, 32.0F, 1.81F);
                NineFX.orb(this.v, var16, RED, (this.first ? 0.255F : 0.56F) * this.rise, var29, true);

                for (int var39 = -1; var39 <= 1; var39 += 2) {
                    NineFX.spiral(
                        this.v,
                        new Matrix4f(var16).rotateX((float) (-Math.PI / 2)),
                        RED,
                        (float)var39 * this.t * 0.33F,
                        (float)(var39 * 7),
                        0.25F,
                        1.17F,
                        0.0F,
                        this.range * this.rise,
                        0.1F,
                        var29
                    );
                }

                this.beam(RED, this.d, 1.68F, this.first ? 0.46F : 0.78F, this.life);
                this.blast(this.d, 4.26F, 1.81F);
                break;
            case 17:
                float var15 = var1 * IchigoFX.ease((this.t - 17.0F) / 7.0F);
                float var28 = 5.17F * IchigoFX.ease((this.t - 17.0F) / 10.0F);

                for (int var38 = -1; var38 <= 1; var38 += 2) {
                    float var46 = var28 * (float)var38 * (1.0F - smooth((this.d + 3.0F) / 3.0F));
                    MirrorFX.edge(this.v, this.hit, this.c, var46, 0.0F, 0.0F, var28 * (float)var38, 0.0F, 0.0F, 0.012F, var15);
                    NineFX.spark(this.v, at(this.hit, var46, 0.0F, 0.0F), MOON, 0.28F, var15);
                    if (this.d >= 0.0F) {
                        float var49 = (float)var38 * (0.027F + 0.43F * this.fall);
                        this.stroke(this.hit, ABYSS, -8.42F, var49, 0.0F, 8.42F, var49, 0.0F, 0.19F, var1);
                        MirrorFX.wire(this.v, this.hit, -8.0F, var49, 0.03F, 8.0F, var49, 0.03F, 0.018F, 16775934, this.c.glow(), var1);
                    }
                }

                this.slash(this.hit, MOON, this.d, 0.0F, 9.0F, 0.072F);
                break;
            case 18:
                Matrix4f var14 = at(this.hit, 0.0F, 2.2F * (1.0F - smooth((this.d + 5.0F) / 5.0F)), 0.0F);
                NineFX.orb(this.v, var14, ABYSS, 1.48F * this.rise, var1, true);

                for (int var27 = -16; var27 <= 16; var27++) {
                    float var37 = (float)var27 * (0.069F + this.fall * 0.25F);
                    float var45 = (1.0F - 0.0019F * (float)var27 * (float)var27) * this.rise * (4.0F + IchigoFX.hash(var27 + 32) * 3.0F);
                    float var48 = 8.0F * (1.0F - smooth((this.d + 9.0F + 2.0F * IchigoFX.hash(var27 + 47)) / 10.0F)) + 0.1F;
                    IchigoFX.line(this.v, this.ground, var37, var48, -0.15F, -var37 * 0.43F, -var45, -1.29F, 0.27F, 460818, 460818, var1);
                    if (var27 % 4 == 0) {
                        IchigoFX.line(this.v, this.ground, var37 + 0.07F, var48, -0.11F, -var37 * 0.43F, -var45, -1.29F, 0.031F, this.c.flame(), 16775934, var1);
                    }
                }

                this.moon(ABYSS, this.d, 1.53F, 4.58F);
                this.blast(this.d, 4.19F, 1.22F);
                break;
            case 19:
                float var13 = 1.0F - (0.5F + 0.5F * IchigoFX.cos(this.t * (float) Math.PI / 6.0F)) * IchigoFX.sat((29.0F - this.t) / 5.0F);
                Matrix4f var26 = at(
                        this.actor,
                        1.14F * IchigoFX.sin(this.t * (float) Math.PI / 6.0F) * (1.0F - this.fall),
                        1.0F + this.dy * var13 + 0.45F * IchigoFX.sin(this.t * 0.46F),
                        -0.63F - (this.range - 0.63F) * var13
                    )
                    .rotateX(0.49F + 0.81F * this.rise)
                    .rotateZ(this.t * 0.33F);
                this.wheel(var26, this.c, 0.69F + this.rise * 0.59F + this.fall, this.t * 0.68F, var1, 5);

                for (int var36 = 0; var36 < 5; var36++) {
                    float var44 = (float)var36 * (float) (Math.PI * 2) / 5.0F;
                    this.stroke(var26, this.c, 0.0F, 0.0F, 0.0F, 0.72F * IchigoFX.sin(var44), 0.0F, 0.72F * IchigoFX.cos(var44), 0.065F, var1);
                }

                if (this.d >= 0.0F) {
                    IchigoFX.ring(this.v, new Matrix4f(this.hit).rotateX((float) (Math.PI / 2)), this.c, this.d, this.life, 3.29F);
                }
                break;
            case 20:
                for (int var12 = 0; var12 < 3; var12++) {
                    float var25 = this.t - (float)this.beats[var12];
                    float var35 = (float)(var12 - 1) * 0.46F;
                    Matrix4f var43 = at(this.hit, var35, 0.24F * IchigoFX.sin((float)var12 * 4.0F), 0.36F);
                    this.slash(var43, this.c, var25, angle(this.f, var12), 1.91F, 0.072F);
                    float var7 = var1 * IchigoFX.ease((var25 + 1.0F) / 2.0F);
                    MirrorFX.loop(
                        this.v, new Matrix4f(var43).rotateX((float) (Math.PI / 2)), this.c, var12 + 3, 0.28F + this.fall, 0.0F, 0.1F * this.t, 0.026F, var7
                    );

                    for (int var8 = -1; var8 <= 1; var8 += 2) {
                        float var9 = 2.51F * IchigoFX.ease((this.d + 8.0F) / 9.0F) + 2.41F * this.fall;
                        MirrorFX.edge(this.v, var43, this.c, 0.0F, 0.0F, 0.0F, (float)var8 * (0.18F + this.fall), var9, 0.29F, 0.032F, var7);
                    }

                    this.slash(var43, this.c, this.d, (float) (Math.PI / 2), 3.44F, 0.16F);
                }
                break;
            case 21:
                this.moon(MOON, this.d + 2.0F, 0.016F, 3.14F);
                this.moon(this.c, this.d, (float) (Math.PI / 2), 3.44F);
                this.slash(this.hit, this.c, this.d, 0.0F, 4.21F, 0.22F);
                this.slash(this.hit, MOON, this.d, (float) (Math.PI / 2), 4.21F, 0.22F);
                break;
            case 22:
                Matrix4f var11 = at(this.actor, 0.34F, 1.49F, -0.76F).rotateX((float) (-Math.PI / 2));

                for (int var24 = -1; var24 <= 1; var24 += 2) {
                    NineFX.spiral(
                        this.v,
                        var11,
                        var24 > 0 ? RED : MOON,
                        this.t * 0.51F + (float)var24 * (float) Math.PI / 2.0F,
                        12.0F,
                        0.38F,
                        0.81F * (1.0F - this.rise),
                        0.0F,
                        this.range * this.rise,
                        0.115F,
                        var1
                    );
                }

                this.beam(RED, this.d, 1.41F, 0.34F, this.life);
                this.moon(this.c, this.d, 1.08F, 3.6F);
                this.blast(this.d, 3.62F, 1.51F);
                break;
            case 23:
                for (int var10 = -1; var10 <= 1; var10 += 2) {
                    Matrix4f var23 = at(this.hit, (float)var10 * 2.81F * this.fall, 0.0F, 0.0F)
                        .rotateZ(0.28F + (float)var10 * this.fall)
                        .rotateX((float) (Math.PI / 2));

                    for (int var34 = 0; var34 < 4; var34++) {
                        float var42 = (1.45F - (float)var34 * 0.23F) * IchigoFX.ease(this.t / 9.0F);
                        IchigoFX.arc(this.v, var23, 0.03F * (float)var10, 3.11F * (float)var10, var42, 0.28F, 0.45F, IchigoFX.GOLD.body(), var1 * 0.68F, false);
                        IchigoFX.arc(this.v, var23, 0.03F * (float)var10, 3.11F * (float)var10, var42, 0.037F, 0.45F, IchigoFX.GOLD.edge(), var1, false);
                    }
                }

                this.slash(this.hit, IchigoFX.GOLD, this.d, 1.84F, 4.86F, 0.43F);
                this.blast(this.d, 3.16F, 2.35F);
                break;
            case 24:
                Matrix4f var3 = at(this.hit, 0.0F, (1.78F + this.rise * 0.94F) * (1.0F - smooth((this.d + 6.0F) / 6.0F)), 0.0F);
                NineFX.orb(this.v, var3, RED, this.rise * 1.15F, var1, true);
                Matrix4f var4 = new Matrix4f(var3).rotateX((float) (Math.PI / 2));

                for (int var5 = 0; var5 < 9; var5++) {
                    float var6 = (float)var5 * (float) (Math.PI * 2) / 9.0F + this.t * 0.18F;
                    IchigoFX.arc(this.v, var4, var6, var6 + 0.88F, 1.52F * this.rise + this.fall * 2.0F, 0.37F, 0.5F, RED.flame(), var1, true);
                }

                this.moon(RED, this.d, 1.61F, 3.75F);
                this.blast(this.d, 4.85F, 2.69F);
        }
    }

    private void panel(Matrix4f var1, float var2, float var3, float var4) {
        IchigoFX.pt(this.v, var1, -var2, -var3, 0.0F, this.c.dark(), var4 * 0.37F);
        IchigoFX.pt(this.v, var1, var2, -var3, 0.0F, this.c.body(), var4 * 0.21F);
        IchigoFX.pt(this.v, var1, var2, var3, 0.0F, this.c.edge(), var4 * 0.33F);
        IchigoFX.pt(this.v, var1, -var2, var3, 0.0F, this.c.glow(), var4 * 0.13F);

        for (int var5 = -1; var5 <= 1; var5 += 2) {
            MirrorFX.edge(this.v, var1, this.c, (float)var5 * var2, -var3, 0.0F, (float)var5 * var2, var3, 0.0F, 0.018F, var4);
            MirrorFX.edge(this.v, var1, this.c, -var2, (float)var5 * var3, 0.0F, var2, (float)var5 * var3, 0.0F, 0.022F, var4);
        }

        float var8 = this.t * 0.057F % 1.0F * 1.4F - 0.7F;

        for (int var6 = 0; var6 < 2; var6++) {
            float var7 = var3 * (var8 + (float)var6 * 0.11F);
            MirrorFX.wire(
                this.v,
                var1,
                -var2,
                var7 - var3 * 0.16F,
                0.0F,
                var2,
                var7 + var3 * 0.16F,
                0.0F,
                var6 == 0 ? 0.044F : 0.014F,
                this.c.glow(),
                16775934,
                var4 * 0.67F
            );
        }
    }

    private void prism() {
        float var1 = this.opacity;
        if (this.f == 31) {
            float var2 = 1.87F - 0.71F * this.rise - 0.83F * smooth((this.d + 5.0F) / 5.0F);

            for (int var3 = 0; var3 < 8; var3++) {
                float var4 = IchigoFX.ease((this.t - (float)(3 * var3)) / 6.0F);
                Matrix4f var5 = new Matrix4f(this.hit)
                    .rotateY((float)var3 * (float) (Math.PI * 2) / 8.0F + 0.47F * this.rise)
                    .translate(0.0F, 0.0F, var2 + this.fall * 3.68F)
                    .rotateX(-0.96F * this.fall)
                    .rotateZ(this.fall * (float)(var3 - 4));
                this.panel(var5, var2 * 0.39F, var4 * 1.19F, var1 * var4 * (1.0F - this.fall));
            }

            if (this.d >= 0.0F) {
                MirrorFX.shards(this.v, this.hit, this.c, this.d, this.life, 3.68F, this.low ? 12 : 38);
            }
        } else if (this.f == 32) {
            for (int var9 = 0; var9 < 5; var9++) {
                float var12 = var9 % 2 == 0 ? 1.0F : -1.0F;
                float var14 = this.t - (float)this.beats[var9];
                float var16 = var12 * (1.18F + 0.169F * (float)var9);
                float var6 = 0.71F * this.range - (float)var9 * 0.77F;
                float var7 = var1 * gate(var14, -6.0F, -2.0F, 3.0F, 12.0F);
                if (!(var7 < 0.01F)) {
                    Matrix4f var8 = at(this.hit, var16, 0.0F, var6).rotateY(0.67F * var12);
                    this.panel(var8, 0.51F, 1.17F, var7);
                    this.stroke(this.hit, this.c, var16, 0.0F, var6, -var16 * 0.43F, 0.0F, -0.49F, 0.075F, var7 * IchigoFX.pulse(var14, 6.0F));
                    this.slash(this.hit, this.c, var14, var12 * 0.74F, 1.78F, 0.102F);
                }
            }

            this.slash(this.hit, this.c, this.d, 1.55F, 4.16F, 0.37F);
            if (this.d >= 0.0F) {
                for (int var10 = -1; var10 <= 1; var10++) {
                    MirrorFX.shards(
                        this.v, at(this.hit, 1.53F * (float)var10, 0.0F, -0.47F * (float)var10), this.c, this.d, this.life, 2.35F, this.low ? 6 : 15
                    );
                }
            }
        } else {
            Matrix4f var11 = at(this.hit, 0.0F, 2.53F - 2.61F * smooth((this.d + 5.0F) / 5.0F), 0.0F).rotateZ(0.25F * (1.0F - this.rise));
            MirrorFX.loop(this.v, var11, this.c, 9, 1.23F + this.fall * 2.31F, 0.51F, this.t * 0.13F, 0.061F, var1);

            for (int var13 = 0; var13 < 9; var13++) {
                Matrix4f var15 = new Matrix4f(var11)
                    .rotateY((float)var13 * (float) (Math.PI * 2) / 9.0F + this.t * 0.13F)
                    .translate(1.23F - 0.51F * this.rise + this.fall * 1.84F, 0.0F, 0.0F)
                    .rotateZ(-0.43F - 0.77F * this.fall);
                float var17 = 0.84F + 0.47F * (float)(var13 % 3 == 0 ? 1 : 0);
                MirrorFX.gem(
                    this.v, var15, this.c, 0.0F, 0.0F, 0.0F, this.t * 0.17F, 0.0F, 0.17F, var17, var1 * IchigoFX.ease((this.t - (float)(2 * var13)) / 5.0F)
                );
                this.stroke(var15, this.c, -0.27F, var17 * 0.61F, 0.0F, 0.27F, var17 * 0.61F, 0.0F, 0.068F, var1);
            }

            this.blast(this.d, 4.1F, 2.32F);
        }
    }

    private void aizen() {
        float var1 = this.opacity;
        float var2 = gate(this.d, -6.0F, -1.0F, 1.0F, this.life) * var1;
        switch (this.f) {
            case 41:
            case 42:
                for (int var19 = 0; var19 < this.beats.length - 1; var19++) {
                    float var28 = this.t - (float)this.beats[var19];
                    float var35 = (float)(var19 % 2 == 0 ? 1 : -1);
                    float var41 = this.f == 41 ? (float)(-(var19 - 1)) * 1.11F : (var19 < 2 ? -0.58F : 0.61F);
                    float var44 = var35 * (this.f == 41 ? 1.21F : 1.86F);
                    this.slash(this.hit, this.c, var28, var35 * (0.31F + (float)var19 * 0.15F), 2.39F, 0.099F);
                    this.stroke(this.hit, this.c, var44, 0.59F, var41, 0.0F, 0.0F, 0.0F, 0.061F, var1 * IchigoFX.pulse(var28, 5.0F));
                    if (this.f == 42) {
                        float var45 = IchigoFX.ease((var28 + 5.0F) / 6.0F);

                        for (int var46 = -3; var46 <= 3; var46++) {
                            IchigoFX.line(
                                this.v,
                                this.hit,
                                var44 * var45,
                                (float)var46 * 0.29F,
                                var41,
                                -var35 * 1.86F,
                                (float)var46 * 0.04F,
                                -0.28F,
                                0.059F,
                                this.c.dark(),
                                16775934,
                                var1 * gate(var28, -5.0F, -2.0F, 0.4F, 4.0F)
                            );
                        }
                    }
                }

                if (this.f == 41) {
                    Matrix4f var20 = at(this.hit, 0.0F, 0.91F, 0.32F).rotateX((float) (Math.PI / 2));
                    float var29 = 1.0F - smooth((this.d + 4.0F) / 5.0F);
                    var20.scale(1.0F, 1.0F, 0.41F * var29 + 0.015F);

                    for (int var36 = -1; var36 <= 1; var36 += 2) {
                        IchigoFX.arc(
                            this.v,
                            var20,
                            (float) (Math.PI / 2) * (float)var36,
                            (float) (-Math.PI / 2) * (float)var36,
                            1.14F,
                            0.093F,
                            0.37F,
                            this.c.glow(),
                            var1,
                            false
                        );
                        NineFX.spiral(
                            this.v, var20, this.c, this.t * 0.41F + (float)var36 * (float) Math.PI / 2.0F, 11.0F, 0.03F, 0.69F, 0.0F, 0.29F, 0.052F, var1
                        );
                    }

                    this.slash(this.hit, this.c, this.d, (float) (-Math.PI / 2), 3.92F, 0.23F);
                    if (this.d >= 0.0F) {
                        IchigoFX.ring(this.v, this.ground, this.c, this.d, this.life, 3.16F);
                    }
                } else {
                    for (int var21 = -1; var21 <= 1; var21 += 2) {
                        this.slash(this.hit, this.c, this.d, 0.57F * (float)var21, 4.86F, 0.23F);
                        this.stroke(this.hit, this.c, (float)(4 * var21), 2.21F, 0.09F, (float)(-4 * var21), -2.21F, 0.09F, 0.025F, var2);
                    }
                }
                break;
            case 43:
                float var18 = this.t < 17.0F
                    ? this.t * 20.0F / 17.0F
                    : (this.t < 21.0F ? 20.0F + (this.t - 17.0F) * 1.5F : (this.t < 25.0F ? 26.0F + this.t - 21.0F : 30.0F + (this.t - 25.0F) * 0.45F));
                Matrix4f var27 = new Matrix4f(this.ground)
                    .scale(1.0F - 0.88F * smooth((this.d + 5.0F) / 6.0F), 0.53F * (1.0F - 0.9F * this.fall), 1.0F - 0.88F * smooth((this.d + 5.0F) / 6.0F));
                NineFX.coffin(this.v, var27, this.c, var18, 1.74F, var1, this.opacity < 0.57F, true);
                this.blast(this.d, 3.97F, 3.14F);
                break;
            case 44:
                for (int var17 = 0; var17 < 6; var17++) {
                    float var26 = (float)var17 * (float) Math.PI / 3.0F + 0.16F;
                    float var34 = IchigoFX.ease((this.t - (float)this.beats[var17 / 2 + 1] + 4.0F) / 4.0F);
                    Matrix4f var40 = new Matrix4f(this.hit)
                        .rotateY(var26)
                        .translate(1.87F - 1.68F * var34 + this.fall * 2.61F, 0.17F * IchigoFX.cos(3.0F * var26), 0.0F)
                        .rotateZ((float) (-Math.PI / 2));
                    NineFX.rod(this.v, var40, IchigoFX.GOLD, 0.165F, 1.79F * IchigoFX.ease(this.t / 7.0F), var1);
                    if (this.d >= 0.0F) {
                        NineFX.bolt(this.v, var40, this.c, 0.0F, 0.0F, 0.0F, 0.0F, 3.51F, 0.26F, 31 + var17 * 71 + (int)this.t, 0.087F, var1);
                    }
                }

                NineFX.bolt(this.v, this.hit, IchigoFX.GOLD, 0.0F, 6.93F, 0.0F, 0.0F, 0.0F, 0.0F, 681 + (int)this.t, 0.147F, var2);
                this.beam(IchigoFX.GOLD, this.d, 1.32F, 0.31F, this.life);
                break;
            case 45:
                NineFX.carapace(
                    this.v, this.actor, IchigoFX.ease(this.t / 17.0F), IchigoFX.ease((this.d + 1.0F) / 7.0F), var1 * (this.first ? 0.29F : 0.83F), 0.86F, 2.37F
                );

                for (int var16 = 0; var16 < 7; var16++) {
                    Matrix4f var25 = new Matrix4f(this.actor).rotateY((float)var16 * (float) (Math.PI * 2) / 7.0F);
                    NineFX.bolt(
                        this.v,
                        var25,
                        this.c,
                        0.71F,
                        1.33F,
                        0.0F,
                        1.07F + 2.71F * this.fall,
                        2.37F + IchigoFX.sin((float)(var16 * 7)),
                        0.0F,
                        84 + var16,
                        0.044F,
                        var1 * IchigoFX.ease((this.t - 13.0F - (float)var16) / 8.0F)
                    );
                }

                if (this.d >= 0.0F) {
                    IchigoFX.ring(this.v, this.actor, this.c, this.d, this.life, this.range + 2.65F);
                    NineFX.spark(this.v, this.hit, this.c, 2.11F * IchigoFX.pulse(this.d, 6.0F), var1);
                    this.blast(this.d, 3.36F, 1.31F);
                }
                break;
            case 46:
                Matrix4f var15 = at(this.actor, 0.34F, 1.26F, -0.88F);
                IchigoFX.charge(this.v, var15, this.c, this.t, 31.0F, 1.71F);

                for (int var24 = 0; var24 < 7; var24++) {
                    float var33 = (float)var24 * (float) (Math.PI * 2) / 7.0F + this.t * 0.16F;
                    int var39 = 84 * var24 + (int)(this.t * 0.6F);
                    float var43 = 0.84F + 0.61F * IchigoFX.hash(var39);
                    NineFX.bolt(this.v, var15, this.c, var43 * IchigoFX.cos(var33), var43 * IchigoFX.sin(var33), -0.27F, 0.0F, 0.0F, 0.0F, var39, 0.051F, var1);
                    if (this.d >= -4.0F) {
                        NineFX.bolt(
                            this.v, this.hit, this.c, 0.0F, 0.0F, 0.0F, 3.64F * IchigoFX.cos(var33), 2.84F * IchigoFX.sin(var33), -0.94F, var39, 0.086F, var2
                        );
                    }
                }

                this.beam(this.c, this.d, 1.36F, 0.51F, this.life);
                this.blast(this.d, 3.26F, 1.36F);
                break;
            case 47:
                float var14 = smooth((this.d + 5.0F) / 5.0F);
                Matrix4f var23 = at(this.hit, 0.0F, 1.42F * this.rise * (1.0F - var14), 0.0F);
                NineFX.orb(this.v, var23, INDIGO, 1.38F * this.rise * (1.0F - 0.93F * var14), var1 * 0.82F, true);

                for (int var31 = 0; var31 < 7; var31++) {
                    float var37 = this.t * 0.21F + (float)var31 * (float) (Math.PI * 2) / 7.0F;
                    NineFX.spiral(this.v, var23, this.c, var37, 3.7F, 2.41F * (1.0F - var14), 0.32F, -0.87F, 0.86F, 0.14F, var1);
                }

                for (int var32 = -1; var32 <= 1; var32 += 2) {
                    for (int var38 = 0; var38 < 5; var38++) {
                        float var42 = 0.53F + 0.41F * (float)var38;
                        IchigoFX.line(
                            this.v,
                            var23,
                            (float)var32 * (2.1F + (float)var38 * 0.39F),
                            var42,
                            -0.36F,
                            (float)var32 * 2.17F,
                            var42 * 1.4F,
                            -0.83F,
                            0.21F,
                            INDIGO.dark(),
                            this.c.glow(),
                            var1 * this.rise
                        );
                    }

                    this.slash(this.hit, this.c, this.t - (float)(var32 > 0 ? 24 : 31), (float)var32 * 0.73F, 3.62F, 0.23F);
                }

                this.blast(this.d, 4.23F, 3.16F);
                break;
            case 48:
                for (int var13 = 0; var13 < 6; var13++) {
                    float var22 = (float) (Math.PI * 2) * (float)var13 / 6.0F + 0.24F;
                    float var30 = this.t - (float)this.beats[var13];
                    float var6 = var13 % 2 == 0 ? 1.0F : -1.0F;
                    float var7 = 2.31F * IchigoFX.cos(var22);
                    float var8 = 2.14F + 1.4F * IchigoFX.sin(var22);
                    float var9 = var1 * gate(var30, -9.0F, -4.0F, 1.0F, 7.0F);
                    if (!(var9 < 0.01F)) {
                        Matrix4f var10 = at(this.actor, var7, var8, -0.42F).rotateY(0.4F * IchigoFX.cos(var22)).rotateX(-0.24F);
                        NineFX.jaws(this.v, var10, this.c, this.t + (float)var13, 1.34F, var9);
                        this.stroke(this.actor, this.c, 0.42F * var6, 1.31F, 0.0F, var7, var8, -0.42F, 0.15F, var9);
                        float var11 = IchigoFX.ease((var30 + 3.0F) / 3.0F);
                        this.stroke(
                            this.actor,
                            this.c,
                            var7,
                            var8,
                            -0.42F,
                            var7 * (1.0F - var11),
                            var8 + (this.dy + 1.0F - var8) * var11,
                            -0.42F - var11 * (this.range - 0.42F),
                            0.16F,
                            var9 * var11
                        );
                    }
                }

                NineFX.orb(this.v, this.hit, this.c, (0.32F + this.rise * 1.11F) * (1.0F - this.fall), var1 * IchigoFX.ease((this.t - 8.0F) / 9.0F), true);
                if (this.d >= 0.0F) {
                    NineFX.fire(this.v, this.hit, this.c, this.d, 1.39F + this.fall * 2.37F, var1);
                }

                this.blast(this.d, 4.46F, 2.51F);
                break;
            case 49:
                for (int var3 = 0; var3 < 5; var3++) {
                    float var4 = (float)var3 * (float) (Math.PI * 2) / 5.0F;
                    NineFX.dragon(this.v, this.ground, this.t - 3.0F, var3, var1, 2.66F);
                    float var5 = this.t - (float)this.beats[var3];
                    if (!(var5 < 0.0F) && !(var5 > 7.0F)) {
                        NineFX.bolt(
                            this.v,
                            this.ground,
                            INDIGO,
                            2.56F * IchigoFX.cos(var4),
                            5.81F,
                            2.56F * IchigoFX.sin(var4),
                            0.0F,
                            1.0F,
                            0.0F,
                            71 * var3 + (int)this.t,
                            0.081F,
                            var1 * IchigoFX.pulse(var5, 7.0F)
                        );
                    }
                }

                for (int var12 = 0; var12 < 5; var12++) {
                    NineFX.spiral(
                        this.v,
                        this.ground,
                        this.c,
                        this.t * 0.41F + (float)var12 * (float) (Math.PI * 2) / 5.0F,
                        6.41F,
                        0.61F + 4.0F * this.fall,
                        1.68F,
                        0.0F,
                        8.74F,
                        0.48F,
                        var2
                    );
                }

                this.blast(this.d, 5.66F, 3.71F);
        }
    }

    private static final class Marks {
        float born;
        float yaw;
        int form;
        Vec3 pos;

        private Marks() {
        }
    }
}
