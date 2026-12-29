package dev.rev.denji;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;

public final class IchigoFX {
    static final float PI = (float) Math.PI;
    static final float TAU = (float) (Math.PI * 2);
    static final float RAD = (float) (Math.PI / 180.0);
    private static final int BLACK = 460815;
    private static final int WHITE = 16448767;
    private static final IchigoFX.Ink VOID = new IchigoFX.Ink(65797, 328969, 1447971, 16580351, 10069192);
    private static final IchigoFX.Ink CERO = new IchigoFX.Ink(3539220, 11206685, 16717366, 16774111, 16722002);
    static final IchigoFX.Ink GOLD = new IchigoFX.Ink(658452, 3753562, 12767974, 16777215, 14477567);
    private static final IchigoFX.Ink[] PALETTE = new IchigoFX.Ink[]{
        new IchigoFX.Ink(2824460, 8606518, 14060625, 16777215, 14082796),
        new IchigoFX.Ink(1320769, 3630745, 6728657, 16187391, 9693951),
        new IchigoFX.Ink(463944, 541347, 36090, 16056319, 3664639),
        new IchigoFX.Ink(8323102, 394255, 2557209, 16769252, 16720971),
        new IchigoFX.Ink(3999258, 2164753, 10164274, 16772330, 16726562),
        new IchigoFX.Ink(2294289, 5374739, 12653074, 16777215, 16722480),
        new IchigoFX.Ink(331565, 660260, 2179955, 16580095, 11128063),
        VOID,
        new IchigoFX.Ink(2753795, 656390, 4852242, 16777215, 14689338),
        new IchigoFX.Ink(266282, 329486, 1194636, 15267071, 4164863),
        new IchigoFX.Ink(136000, 932209, 2190761, 15859711, 7597311),
        new IchigoFX.Ink(6489113, 1181206, 5441305, 16777215, 16725042),
        new IchigoFX.Ink(1058890, 1447206, 4666420, 16777215, 10277631),
        new IchigoFX.Ink(6489117, 1116184, 6425115, 16770278, 16720438)
    };
    private static final IchigoFX.Ink SHORT = new IchigoFX.Ink(1056825, 4747933, 9881855, 16448767, 12974847);
    private static final WeakHashMap<LivingEntity, IchigoFX.Shot> shots = new WeakHashMap<>();

    private IchigoFX() {
    }

    static int mix(int var0, int var1, float var2) {
        int var3 = (int)(var2 * 256.0F);
        int var4 = (var0 & 16711935) * (256 - var3) + (var1 & 16711935) * var3 >>> 8 & 16711935;
        int var5 = (var0 & 0xFF00) * (256 - var3) + (var1 & 0xFF00) * var3 >>> 8 & 0xFF00;
        return var4 | var5;
    }

    static boolean paired(int var0) {
        return Sung.is(var0) ? Sung.dual(var0) : var0 == 21 || var0 == 22;
    }

    static IchigoFX.Ink ink(int var0) {
        if (Sung.rig(var0)) {
            return SungView.ink(var0);
        } else if (Jin.is(var0)) {
            return JinView.ink(var0);
        } else if (Luffy.is(var0)) {
            return LuffyView.ink(var0);
        } else {
            return Mirror.is(var0) ? MirrorFX.palette(var0) : (var0 >= 11 && var0 <= 24 ? PALETTE[var0 - 11] : GOLD);
        }
    }

    static IchigoFX.Ink bladeInk(int var0, boolean var1) {
        return var1 && paired(var0) ? SHORT : ink(var0);
    }

    static float sat(float var0) {
        return Math.min(1.0F, Math.max(0.0F, var0));
    }

    static float ease(float var0) {
        float var1 = 1.0F - sat(var0);
        return 1.0F - var1 * var1;
    }

    static float sin(float var0) {
        return (float)Math.sin((double)var0);
    }

    static float cos(float var0) {
        return (float)Math.cos((double)var0);
    }

    static float pulse(float var0, float var1) {
        return var0 < 0.0F ? 0.0F : 1.0F - ease(var0 / var1);
    }

    static float hash(int var0) {
        var0 ^= var0 >>> 16;
        var0 *= 2146121005;
        var0 ^= var0 >>> 15;
        var0 *= -2073254261;
        var0 ^= var0 >>> 16;
        return (float)(var0 & 16777215) / 1.6777216E7F;
    }

    static void pt(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, int var5, float var6) {
        var0.vertex(var1, var2, var3, var4).color(var5 >> 16 & 0xFF, var5 >> 8 & 0xFF, var5 & 0xFF, (int)(255.0F * sat(var6))).endVertex();
    }

    static void line(
        VertexConsumer var0,
        Matrix4f var1,
        float var2,
        float var3,
        float var4,
        float var5,
        float var6,
        float var7,
        float var8,
        int var9,
        int var10,
        float var11
    ) {
        if (!(var11 <= 0.009F) && !(var8 <= 1.0E-4F)) {
            float var12 = (float)Math.sqrt((double)(var5 * var5 + var6 * var6));
            float var13 = var12 > 1.0E-5F ? -var6 / var12 : 1.0F;
            float var14 = var12 > 1.0E-5F ? var5 / var12 : 0.0F;
            float var15 = (float)Math.sqrt((double)(var12 * var12 + var7 * var7));
            if (!(var15 < 1.0E-4F)) {
                for (int var16 = 0; var16 < (Math.abs(var7) > 0.001F ? 2 : 1); var16++) {
                    float var17 = var16 == 0 ? var13 * var8 : -var7 * var14 / var15 * var8;
                    float var18 = var16 == 0 ? var14 * var8 : var7 * var13 / var15 * var8;
                    float var19 = var16 == 0 ? 0.0F : var12 / var15 * var8;
                    pt(var0, var1, var2 - var5, var3 - var6, var4 - var7, var9, 0.09F * var11);
                    pt(var0, var1, var2 - var5 * 0.23F + var17, var3 - var6 * 0.23F + var18, var4 - var7 * 0.23F + var19, var9, var11);
                    pt(var0, var1, var2, var3, var4, var10, var11);
                    pt(var0, var1, var2 - var5 * 0.23F - var17, var3 - var6 * 0.23F - var18, var4 - var7 * 0.23F - var19, var9, var11);
                }
            }
        }
    }

    static void spray(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, int var6) {
        if (!(var3 < 0.0F) && !(var3 >= 10.0F)) {
            for (int var7 = 0; var7 < var5; var7++) {
                int var8 = var6 + var7 * 29;
                float var9 = var3 / (4.0F + 6.0F * hash(var8 + 3));
                if (!(var9 >= 1.0F)) {
                    float var10 = 2.39996F * (float)var7 + (float)var6;
                    float var11 = var4 * (0.32F + 0.81F * hash(var8 + 1));
                    float var12 = var4 * (hash(var8 + 4) - 0.5F) * 1.63F;
                    float var13 = cos(var10) * var11;
                    float var14 = sin(var10) * var11;
                    float var15 = 0.11F + 0.89F * ease(var9);
                    float var16 = sat((1.0F - var9) * 2.0F);
                    float var17 = Math.min(var15, (1.0F - var9) * (0.22F + 0.38F * hash(var8 + 2)));
                    float var18 = var13 * var15;
                    float var19 = var14 * var15 - var4 * var9 * var9 * 0.21F;
                    float var20 = var12 * var15;
                    float var21 = (0.013F + 0.023F * hash(var8 + 5)) * Math.min(var4, 2.0F) * var16;
                    line(var0, var1, var18, var19, var20, var13 * var17, var14 * var17, var12 * var17, var21 * 1.44F, var2.body, var2.glow, var16);
                    line(
                        var0,
                        var1,
                        var18,
                        var19,
                        var20,
                        var13 * var17 * 0.79F,
                        var14 * var17 * 0.79F,
                        var12 * var17 * 0.79F,
                        var21 * 0.68F,
                        var2.glow,
                        var2.edge,
                        var16
                    );
                }
            }
        }
    }

    static void arc(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, float var8, boolean var9) {
        if (!(var5 <= 0.0F) && !(var8 < 0.008F) && !(Math.abs(var3 - var2) < 0.02F)) {
            int var10 = Math.max(6, (int)(Math.abs(var3 - var2) * 14.0F));
            float var11 = 0.0F;
            float var12 = 0.0F;
            float var13 = 0.0F;
            float var14 = 0.0F;
            float var15 = 0.0F;
            float var16 = 0.0F;

            for (int var17 = 0; var17 <= var10; var17++) {
                float var18 = (float)var17 / (float)var10;
                float var19 = var2 + (var3 - var2) * var18;
                float var20 = sin(var19);
                float var21 = -cos(var19);
                float var22 = 4.0F * var18 * (1.0F - var18) * (0.26F + 1.29F * var18);
                float var23 = var5 * var22 * (var9 ? 0.63F + 0.61F * hash(var17 + 732) : 1.0F);
                float var24 = var4 - var5 * 0.14F * (1.0F - var18) * (1.0F - var18);
                float var25 = var8 * sat((var18 + 0.02F) * 3.0F);
                if (var17 > 0) {
                    pt(var0, var1, var11, 0.0F, var12, var7, var16);
                    pt(var0, var1, var13, var14, var15, var7, var16 * 0.78F);
                    pt(var0, var1, var20 * (var24 - var23), var23 * var6, var21 * (var24 - var23), var7, var25 * 0.78F);
                    pt(var0, var1, var20 * var24, 0.0F, var21 * var24, var7, var25);
                }

                var11 = var20 * var24;
                var12 = var21 * var24;
                var13 = var20 * (var24 - var23);
                var14 = var23 * var6;
                var15 = var21 * (var24 - var23);
                var16 = var25;
            }
        }
    }

    static void cut(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7) {
        cutBase(var0, var1, var2, var3, var4, var5, var6, var7);
        AnimeFX.edge(var0, var1, var2, var3, var4, var5, var6, var7);
    }

    private static void cutBase(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7) {
        float var8 = var4 - var3;
        if (!(Math.abs(var8) < 0.03F) && !(var7 < 0.005F)) {
            arc(var0, var1, var3 - 0.11F * var8, var4, var5 + 0.33F * var6, var6 * 1.78F, 0.69F, var2.glow, var7 * 0.22F, false);
            arc(var0, var1, var3, var4, var5 + 0.12F * var6, var6 * 0.62F, -0.75F, var2.glow, var7 * 0.92F, false);
            arc(var0, var1, var3, var4, var5, var6 * 0.52F, -0.64F, var2.body, var7, false);
            arc(var0, var1, var3 - 0.12F * var8, var4, var5 + 0.035F * var6, var6 * 1.14F, 0.83F, var2.dark, var7, true);
            arc(var0, var1, var3 - 0.046F * var8, var4, var5, var6 * 1.02F, 0.78F, var2.body, var7, false);
            arc(var0, var1, var3, var4, var5, var6 * 0.73F, 0.78F, var2.flame, var7, false);
            arc(var0, var1, var3 + 0.05F * var8, var4, var5, var6 * 0.19F, 0.75F, var2.glow, var7, false);
            arc(var0, var1, var3 + 0.11F * var8, var4, var5, var6 * 0.119F, 0.77F, var2.edge, var7, false);
            arc(var0, var1, var3 + 0.19F * var8, var4, var5 + 0.002F, var6 * 0.052F, 0.79F, 16448767, var7, false);
            arc(var0, var1, var3 - 0.07F * var8, var4 - 0.03F * var8, var5 + 0.63F * var6, var6 * 0.036F, 0.78F, var2.edge, var7 * 0.84F, false);
            arc(var0, var1, var3 - 0.26F * var8, var4 - 0.29F * var8, var5 - var6 * 1.24F, var6 * 0.058F, 0.83F, var2.glow, var7 * 0.81F, false);
            arc(var0, var1, var3 - 0.22F * var8, var4, var5 + 0.36F * var6, var6 * 0.089F, 0.72F, var2.glow, var7, false);
            arc(var0, var1, var3 - 0.12F * var8, var4, var5 + 0.36F * var6, var6 * 0.044F, 0.72F, var2.edge, var7, false);

            for (int var9 = 0; var9 < 10; var9++) {
                float var10 = hash(var9 + 214) * 0.93F - 0.25F;
                float var11 = 0.12F + hash(var9 + 331) * 0.28F;
                float var12 = var5 + var6 * (var9 % 3 == 0 ? 0.45F + 0.4F * hash(var9 + 18) : -0.36F - hash(var9 + 17) * 0.99F);
                arc(
                    var0,
                    var1,
                    var3 + var8 * var10,
                    var3 + var8 * (var10 + var11),
                    var12,
                    var6 * (0.033F + 0.063F * hash(var9 + 20)),
                    0.79F,
                    var9 % 3 == 0 ? var2.edge : (var9 % 2 == 0 ? var2.glow : var2.dark),
                    var7 * 0.92F,
                    false
                );
            }
        }
    }

    static void ring(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var3 < 0.0F) && !(var3 >= var4)) {
            float var6 = var3 / var4;
            float var7 = 1.0F - var6;
            float var8 = var5 * (0.1F + 0.9F * ease(var6));
            float var9 = var5 * (0.025F + 0.073F * var7);

            for (int var10 = 0; var10 < 3; var10++) {
                float var11 = (float)var10 * (float) (Math.PI * 2) / 3.0F + var6 * 1.04F;
                arc(var0, var1, var11, var11 + 2.08F, var8 + 0.023F, var9 * 1.24F, 0.86F, var2.dark, var7, true);
                arc(var0, var1, var11, var11 + 2.08F, var8, var9 * 0.89F, 0.75F, var2.glow, var7, false);
                arc(var0, var1, var11 + 0.08F, var11 + 2.08F, var8, var9 * 0.48F, 0.7F, var2.edge, var7, false);
                arc(var0, var1, var11 + 0.23F, var11 + 1.82F, var8 + var9, var9 * 0.14F, 0.7F, var2.glow, var7, false);
            }
        }
    }

    static void swing(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, float var6, float var7) {
        if (!(var3 < -2.72F) && !(var3 > 6.2F)) {
            Matrix4f var8 = new Matrix4f(var1).translate(0.0F, 1.17F, -0.22F).rotateZ(var4).rotateX(-0.061F * (float)var5);
            float var9 = sat(0.582F + var3 * 0.214F);
            float var10 = var9 * var9 * (3.0F - 2.0F * var9);
            float var11 = sat((var3 - 0.71F) * 0.187F);
            float var12 = sat((6.2F - var3) / 3.5F);
            float var13 = var6 + 0.27F * ease((var3 + 1.92F) / 6.0F);
            float var14 = (1.52F - 3.04F * var11) * (float)var5;
            float var15 = (1.52F - 3.04F * var10) * (float)var5;
            cut(var0, var8, var2, var14, var15, var13, var7, var12);

            for (int var16 = 0; var16 < 3; var16++) {
                float var17 = sat((var3 + 2.7F) / 7.0F);
                Matrix4f var18 = new Matrix4f(var8).rotateX((float)var5 * (0.064F + 0.066F * (float)var16) * sin(var17 * (float) Math.PI));
                float var19 = var13 + (0.47F + 0.23F * (float)var16) * var7;
                arc(
                    var0,
                    var18,
                    var14 + 0.31F * (float)var5,
                    var15 + 0.12F * (float)var5,
                    var19,
                    0.017F,
                    0.65F,
                    var16 == 1 ? var2.glow : var2.edge,
                    var12 * 0.86F,
                    false
                );
            }

            for (int var23 = 0; var23 < 12; var23++) {
                float var24 = (var3 + 1.7F - hash(var23 + 28) * 2.9F) / 4.5F;
                if (!(var24 <= 0.0F) && !(var24 >= 1.0F)) {
                    float var25 = (float)var5 * ((hash(var23 + 333) - 0.5F) * 1.82F - 1.41F * var24);
                    float var26 = sin(var25);
                    float var20 = -cos(var25);
                    float var21 = var13 + hash(var23 + 331) * 0.51F * var24;
                    float var22 = (float)var5 * (0.21F + 0.57F * hash(var23 + 11));
                    line(
                        var0,
                        var8,
                        var26 * var21,
                        (hash(var23 + 21) - 0.5F) * var24,
                        var20 * var21,
                        var20 * var22,
                        0.15F * var24,
                        -var26 * var22,
                        0.024F,
                        var2.glow,
                        var2.edge,
                        sin(var24 * (float) Math.PI)
                    );
                }
            }
        }
    }

    static void flash(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4) {
        if (!(var3 < 0.0F) && !(var3 > 8.0F)) {
            spray(var0, var1, var2, var3, var4, 20, 47);
            float var5 = pulse(var3, 3.76F);

            for (int var6 = 0; var6 < 8; var6++) {
                float var7 = (float)var6 * (float) Math.PI * 0.25F + 0.21F;
                float var8 = (var6 % 2 == 0 ? var4 : var4 * 0.42F) * var5;
                float var9 = cos(var7) * var8;
                float var10 = sin(var7) * var8;
                line(var0, var1, 0.0F, 0.0F, 0.0F, var9, var10, 0.0F, 0.083F * var4, var2.glow, var2.edge, var5);
                line(var0, var1, 0.0F, 0.0F, 0.0F, var9 * 0.91F, var10 * 0.91F, 0.0F, 0.028F * var4, var2.edge, 16448767, var5);
            }
        }
    }

    static void charge(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var3 < 0.0F) && !(var3 > var4)) {
            for (int var6 = 0; var6 < 37; var6++) {
                float var7 = (var3 * (0.071F + hash(var6 + 41) * 0.063F) + hash(var6 + 120)) % 1.0F;
                float var8 = sin(var7 * (float) Math.PI) * sat(var3 / 2.0F) * sat((var4 - var3) / 2.0F);
                float var9 = (float)var6 * 2.39996F + var3 * 0.051F;
                float var10 = var5 * (0.13F + 0.83F * hash(var6 + 841));
                float var11 = cos(var9) * var10;
                float var12 = sin(var9) * var10;
                float var13 = (hash(var6 + 341) - 0.5F) * var10 * 1.34F;
                line(
                    var0,
                    var1,
                    var11 * (1.0F - var7),
                    var12 * (1.0F - var7),
                    var13 * (1.0F - var7),
                    -var11 * 0.31F,
                    -var12 * 0.31F,
                    -var13 * 0.31F,
                    0.028F,
                    var2.glow,
                    var2.edge,
                    var8
                );
            }
        }
    }

    static void aura(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, boolean var5) {
        if (!(var4 < 0.01F)) {
            for (int var6 = 0; var6 < 36; var6++) {
                float var7 = (float)var6 * 2.39996F + var3 * 0.008F;
                float var8 = 0.41F + 0.76F * hash(var6 + 21);
                float var9 = (var3 * (0.029F + 0.044F * hash(var6 + 8)) + hash(var6 + 51)) % 1.0F;
                float var10 = var8 * cos(var7);
                float var11 = var8 * sin(var7);
                float var12 = 0.34F + 0.96F * hash(var6 + 31);
                float var13 = (var5 ? var9 : 1.0F - var9) * (1.36F + var12);
                float var14 = sin(var9 * (float) Math.PI) * var4;
                line(var0, var1, var10, var13, var11, -var10 * 0.11F, var5 ? var12 : -var12, -var11 * 0.11F, 0.049F, var2.body, var2.flame, var14);
                line(var0, var1, var10, var13, var11, -var10 * 0.11F, (var5 ? var12 : -var12) * 0.86F, -var11 * 0.11F, 0.019F, var2.glow, var2.edge, var14);
            }
        }
    }

    private static void change(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3) {
        float var4 = var3 - 16.0F;
        Matrix4f var5 = new Matrix4f(var1).translate(0.0F, 1.18F, 0.0F);
        charge(var0, var5, var2, var3, 17.0F, 2.22F);
        aura(var0, var1, var2, var3, sat(var3 / 8.0F) * sat((32.0F - var3) / 10.0F), true);

        for (int var6 = -1; var6 <= 1; var6 += 2) {
            float var7 = sat((var3 - 3.0F) / 13.0F);
            float var8 = sat(var4 / 12.0F);
            float var9 = sat((var3 - 2.0F) * 0.26F) * sat((30.0F - var3) / 7.0F);
            Matrix4f var10 = new Matrix4f(var1)
                .translate(0.0F, 0.09F + 1.83F * (var6 == 1 ? var7 : 1.0F - var7) + var8 * 0.77F, 0.0F)
                .rotateX(0.21F * (float)var6)
                .rotateZ(0.11F * (float)var6);
            float var11 = var3 * 0.32F + (float)var6 * (float) Math.PI * 0.5F;
            float var12 = 1.38F - var7 * 0.97F + ease(var8) * 1.95F;
            arc(var0, var10, var11, var11 + 3.76F, var12, 0.12F, 0.81F, var2.dark, var9, true);
            arc(var0, var10, var11, var11 + 3.81F, var12, 0.071F, 0.73F, var2.glow, var9, false);
            arc(var0, var10, var11 + 0.24F, var11 + 3.74F, var12, 0.033F, 0.65F, var2.edge, var9, false);
        }

        if (!(var4 < 0.0F)) {
            ring(var0, new Matrix4f(var1).translate(0.0F, 0.06F, 0.0F), var2, var4, 14.0F, 3.44F);
            flash(var0, var5, var2, var4, 1.86F);

            for (int var13 = 0; var13 < 21; var13++) {
                float var14 = (float)var13 * (float) (Math.PI * 2) / 21.0F;
                float var15 = 0.45F + 1.37F * ease(var4 / 11.0F);
                float var16 = cos(var14) * var15;
                float var17 = sin(var14) * var15;
                float var18 = (1.32F + 3.02F * hash(var13 + 9)) * sat((11.0F - var4) / 7.0F);
                float var19 = sat((13.0F - var4) / 9.0F);
                line(var0, var1, var16, var18, var17, 0.42F * var16, var18, 0.42F * var17, 0.085F, var2.body, var2.flame, var19);
                line(var0, var1, var16, var18, var17, 0.41F * var16, var18, 0.41F * var17, 0.029F, var2.glow, var2.edge, var19);
            }
        }
    }

    public static void draw(LivingEntity var0, PoseStack var1, MultiBufferSource var2, int var3, String var4, float var5, float var6) {
        if (var4 != null && !(var5 < 0.0F)) {
            if (Release.is(var4)) {
                ReleaseFX.draw(var1.last().pose(), var2, Release.target(var4), var5);
            } else if (var3 >= 11) {
                IchigoFX.Ink var7 = ink(var3);
                Matrix4f var8 = var1.last().pose();
                if (var4.isEmpty()) {
                    if (var3 == 16 || var3 == 18 || var3 == 22 || var3 == 24) {
                        aura(var2.getBuffer(IchigoFX.Paint.PEN), var8, var7, (float)var0.tickCount + var6, 0.37F, true);
                    }
                } else if (!var4.equals("parry")
                    && !var4.equals("punch")
                    && !var4.equals("guard")
                    && !var4.equals("sprint")
                    && !var4.equals("hurt")
                    && !var4.equals("land")
                    && !var4.startsWith("dodge_")) {
                    VertexConsumer var9 = var2.getBuffer(IchigoFX.Paint.PEN);
                    float var10 = var5 - (float)contact(var4);
                    switch (var4) {
                        case "shift":
                            change(var9, var8, var7, var5);
                            break;
                        case "slash1":
                        case "slash2":
                        case "counter":
                        case "slash3":
                        case "slash4":
                        case "slash5":
                            boolean var25 = paired(var3) && (var4.equals("slash2") || var4.equals("slash4"));
                            IchigoFX.Ink var28 = var4.equals("counter") ? GOLD : bladeInk(var3, var25);
                            if (var3 == 18) {
                                vacuum(var9, var8, var10, var4.equals("slash4") ? 1.31F : (var4.equals("slash3") ? -1.46F : 0.58F));
                            }

                            if (var4.equals("slash5")) {
                                ring(var9, new Matrix4f(var8).translate(0.0F, 0.076F, -0.71F), var28, var10, 7.4F, 2.81F);
                            }

                            if (var4.equals("counter")) {
                                flash(var9, new Matrix4f(var8).translate(0.0F, 1.2F, -1.77F), GOLD, var10, 0.94F);
                            }
                            break;
                        case "smash":
                            Matrix4f var24 = new Matrix4f(var8).translate(0.0F, 0.09F, -1.88F);
                            ring(var9, var24, var7, var10, 9.0F, 3.37F);
                            spray(var9, var24, var7, var10, 1.86F, 32, 172);
                            if (var10 < 0.0F) {
                                return;
                            }

                            for (int var27 = 0; var27 < 25; var27++) {
                                float var30 = (hash(var27 + 273) - 0.5F) * 3.04F;
                                float var32 = (hash(var27 + 741) - 0.5F) * 2.24F;
                                float var33 = (0.72F + hash(var27 + 4) * 2.17F) * sat((8.0F - var10) / 6.0F);
                                float var34 = sat((8.0F - var10) / 4.0F);
                                line(var9, var24, var30, var33, var32, 0.63F * var30, var33, 0.61F * var32, 0.117F, var7.body, var7.flame, var34);
                                line(var9, var24, var30, var33, var32, 0.63F * var30, var33, 0.61F * var32, 0.039F, var7.glow, var7.edge, var34);
                            }
                            break;
                        case "dash":
                        case "lunge":
                            boolean var23 = var4.equals("lunge");
                            float var26 = sat(var5 / 3.0F) * sat((13.0F - var5) / 5.0F);

                            for (int var15 = 0; var15 < 35; var15++) {
                                float var16 = (var5 * 0.083F + hash(var15 + 91)) % 1.0F;
                                float var17 = (float)var15 * 2.39996F;
                                float var18 = 0.26F + hash(var15 + 217) * 0.57F;
                                float var19 = var18 * cos(var17);
                                float var20 = var18 * sin(var17);
                                float var21 = -1.12F + 3.1F * var16;
                                float var22 = 1.47F + hash(var15 + 165) * 2.14F;
                                line(
                                    var9,
                                    var8,
                                    var19,
                                    var20 + 1.0F,
                                    var21,
                                    -0.13F * var19,
                                    -0.15F * var20,
                                    -var22,
                                    0.036F,
                                    var7.dark,
                                    var7.glow,
                                    var26 * sin(var16 * (float) Math.PI)
                                );
                                line(
                                    var9,
                                    var8,
                                    var19,
                                    var20 + 1.0F,
                                    var21,
                                    -0.13F * var19,
                                    -0.15F * var20,
                                    -var22 * 0.92F,
                                    0.014F,
                                    var7.glow,
                                    var7.edge,
                                    var26 * sin(var16 * (float) Math.PI)
                                );
                            }

                            if (var23) {
                                Matrix4f var29 = new Matrix4f(var8).translate(0.08F, 1.19F, 0.0F);
                                float var31 = 3.87F * sat((var5 - 3.0F) / 3.0F) * sat((13.0F - var5) / 5.0F);
                                line(var9, var29, 0.0F, 0.0F, -var31, 0.0F, 0.0F, -var31, 0.17F, var7.body, var7.glow, var26);
                                line(var9, var29, 0.0F, 0.0F, -var31, 0.0F, 0.0F, -var31, 0.074F, var7.edge, 16448767, var26);
                                ring(var9, var29.translate(0.0F, 0.0F, -2.48F).rotateX((float) (Math.PI / 2)), var7, var10, 7.0F, 1.19F);
                            }

                            flash(var9, new Matrix4f(var8).translate(0.0F, 1.18F, var23 ? -2.95F : -1.96F), var7, var10, 1.28F);
                            break;
                        case "flurry":
                            for (int var13 = 0; var13 < 5; var13++) {
                                float var14 = var5 - 4.0F - (float)(var13 * 4);
                                if (!(var14 < 0.0F) && !(var14 > 4.5F)) {
                                    if (var3 == 18) {
                                        vacuum(var9, var8, var14 * 1.33F, var13 % 2 == 0 ? 0.53F : -0.41F);
                                    } else {
                                        spray(
                                            var9,
                                            new Matrix4f(var8).translate(0.0F, 1.17F, -1.9F),
                                            bladeInk(var3, (var13 & 1) == 1),
                                            var14 * 1.8F,
                                            0.69F,
                                            7,
                                            512 + var13
                                        );
                                    }
                                }
                            }
                            break;
                        case "wave":
                        case "cross":
                            if (var3 == 18) {
                                vacuum(var9, var8, var10, 0.93F);
                            } else if (var10 >= 0.0F && var10 <= 4.0F) {
                                ring(var9, new Matrix4f(var8).translate(0.0F, 1.23F, -1.35F).rotateX((float) (Math.PI / 2)), var7, var10, 4.0F, 1.24F);
                            }
                            break;
                        case "ultimate":
                            aura(var9, var8, var7, var5, sat(var5 / 6.0F) * sat((40.0F - var5) / 12.0F), true);
                            if (var3 == 18) {
                                vacuum(var9, var8, var10, 1.53F);
                            }
                            break;
                        case "burst":
                            aura(var9, var8, var7, var5, sat(var5 / 5.0F) * sat((19.0F - var5) / 6.0F), true);
                    }
                } else {
                    Effects.draw(var0, var1, var2xx -> new IchigoFX.Dye(var2.getBuffer(var2xx), var7), var4, var5, true, var6);
                }
            }
        }
    }

    private static void vacuum(VertexConsumer var0, Matrix4f var1, float var2, float var3) {
        if (!(var2 < -0.71F) && !(var2 > 6.5F)) {
            float var4 = sat((var2 + 0.71F) / 7.2F);
            float var5 = 0.16F + ease(var4) * 1.04F;
            float var6 = sin((float) Math.PI * ease(var4));
            Matrix4f var7 = new Matrix4f(var1)
                .translate(0.0F, 1.1F, -0.71F - 1.05F * ease(var4))
                .rotateZ(var3)
                .rotateX((float) (Math.PI / 2))
                .scale(1.0F, 1.0F, 0.71F);

            for (int var8 = 0; var8 < 4; var8++) {
                float var9 = (float)var8 * (float) Math.PI * 0.5F + var4 * 1.55F;
                arc(var0, var7, var9, var9 + 1.52F, var5, 0.19F, 0.71F, 460815, var6, true);
                arc(var0, var7, var9, var9 + 1.46F, var5 + 0.012F, 0.027F, 0.82F, 16448767, var6, false);
            }

            spray(var0, new Matrix4f(var1).translate(0.0F, 1.12F, -1.27F), VOID, var2, 1.06F, 12, 47);
        }
    }

    private static int contact(String var0) {
        return switch (var0) {
            case "slash1", "slash2", "punch" -> 4;
            case "slash3", "counter" -> 7;
            case "slash4" -> 5;
            case "slash5" -> 9;
            case "smash" -> 13;
            case "dash", "lunge" -> 6;
            case "parry" -> 1;
            case "wave" -> 8;
            case "cross" -> 11;
            case "burst" -> 12;
            case "cero", "shift" -> 16;
            case "ultimate" -> 23;
            default -> 0;
        };
    }

    private static IchigoFX.Shot aim(LivingEntity var0, String var1, float var2, float var3, float var4, boolean var5) {
        float var6 = (float)var0.tickCount + var3 - var2;
        IchigoFX.Shot var7 = shots.get(var0);
        if (var5 && var7 != null && var7.move.equals(var1) && Math.abs(var7.born - var6) < 3.5F) {
            return var7;
        } else {
            float var8 = var0.getViewYRot(var3);
            float var9 = var0.getViewXRot(var3);
            Vec3 var10 = var0.getEyePosition(var3).add(0.0, -0.22, 0.0);
            Vec3 var11 = var10.add(Vec3.directionFromRotation(var9, var8).scale((double)var4));
            BlockHitResult var12 = var0.level().clip(new ClipContext(var10, var11, Block.COLLIDER, Fluid.NONE, var0));
            float var13 = var12.getType() == Type.MISS ? var4 : Math.max(0.02F, (float)var12.getLocation().distanceTo(var10) - 0.025F);
            IchigoFX.Shot var14 = new IchigoFX.Shot(var1, var6, var10, var8, var9, var13);
            if (var5) {
                shots.put(var0, var14);
            }

            return var14;
        }
    }

    public static void world(RenderLevelStageEvent var0, LivingEntity var1, int var2, String var3, float var4) {
        if (var0.getStage() == Stage.AFTER_PARTICLES && var1 != null && var3 != null && !(var4 < 0.0F) && !var1.isInvisible() && !var1.isSpectator()) {
            if (Release.is(var3)) {
                ReleaseFX.world(var0, var1, Release.target(var3), var4);
            } else if (var2 >= 11) {
                float var5 = switch (var3) {
                    case "wave" -> 20.0F;
                    case "cross" -> 23.0F;
                    case "cero" -> 28.0F;
                    case "ultimate" -> 31.0F;
                    case "burst" -> 6.0F;
                    default -> 0.0F;
                };
                if (var5 != 0.0F) {
                    float var6 = var4 - (float)contact(var3);
                    float var13 = var0.getPartialTick();
                    boolean var8 = var1 == var0.getCamera().getEntity() && !var0.getCamera().isDetached();
                    IchigoFX.Shot var9 = aim(var1, var3, var4, var13, var5, var6 >= 0.0F && !var3.equals("burst"));
                    Vec3 var10 = var9.origin.subtract(var0.getCamera().getPosition());
                    if (!(var10.lengthSqr() > 16384.0)) {
                        Matrix4f var11 = new Matrix4f(var0.getPoseStack().last().pose())
                            .translate((float)var10.x, (float)var10.y, (float)var10.z);
                        if (!var3.equals("burst")) {
                            var11.rotateY((float) Math.PI - (float) (Math.PI / 180.0) * var9.yaw).rotateX((float) (-Math.PI / 180.0) * var9.pitch);
                        }

                        VertexConsumer var12 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                        ranged(var12, var11, var3, var4, var6, var2, var9.distance, var5, var8);
                        IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
                    }
                }
            }
        }
    }

    private static void ranged(VertexConsumer var0, Matrix4f var1, String var2, float var3, float var4, int var5, float var6, float var7, boolean var8) {
        IchigoFX.Ink var9 = ink(var5);
        if (var2.equals("burst")) {
            if (var4 < 0.0F && !var8) {
                charge(var0, var1, var9, var3, 12.0F, 2.67F);
            }

            ArtFX.pressure(var0, var1, var5, var3, var8);
        } else if (!(var6 < 0.15F)) {
            if (var2.equals("cero")) {
                cero(var0, var1, var4, var6, var8, var5);
            } else if (var2.equals("ultimate")) {
                if (var5 == 18) {
                    mugetsu(var0, var1, var4, var6, var8);
                } else {
                    eclipseBlade(var0, var1, var9, var4, var6, var8, var5 == 24);
                }
            } else {
                boolean var10 = var2.equals("cross");
                if (var4 < 0.0F) {
                    if (!var8) {
                        charge(var0, new Matrix4f(var1).translate(0.13F, 0.09F, -Math.min(0.76F, var6)), var9, var3, (float)contact(var2), 1.21F);
                    }
                } else {
                    float var11 = var10 ? 2.3F : 2.0F;
                    float var12 = Math.min(var6, var11 * (0.52F + var4));
                    float var13 = var4 - (var6 / var11 - 0.52F);
                    float var14 = sat((10.0F - var4) * 0.83F) * sat((3.3F - var13) / 2.96F);
                    float var15 = (var10 ? 1.17F : 1.27F) + ease(var4 / 6.5F) * (var10 ? 2.46F : 2.17F);
                    if (var14 > 0.01F) {
                        Matrix4f var16 = new Matrix4f(var1).translate(0.0F, 0.0F, -var12);

                        float var17 = switch (var5) {
                            case 14, 17, 20 -> 0.29F;
                            case 15, 16 -> -1.19F;
                            default -> 0.97F;
                            case 23, 24 -> 1.46F;
                        };
                        if (var10) {
                            crescent(var0, new Matrix4f(var16).rotateZ(0.785F), var9, var4, var12, var15, var14);
                            crescent(
                                var0,
                                new Matrix4f(var16).rotateZ(-0.785F),
                                paired(var5) ? SHORT : ink(23),
                                var4 + 0.63F,
                                var12,
                                var15 * (paired(var5) ? 0.76F : 0.97F),
                                var14
                            );
                        } else {
                            Matrix4f var18 = new Matrix4f(var16).rotateZ(var17);

                            float var19 = switch (var5) {
                                case 14, 17, 20 -> 0.68F;
                                default -> 0.91F;
                                case 16, 24 -> 1.1F;
                            };
                            crescent(var0, var18.scale(1.0F, var19, 1.0F), var9, var4, var12, var15, var14);
                        }
                    }

                    if (var13 >= 0.0F && var6 < var7 - 0.01F) {
                        Matrix4f var20 = new Matrix4f(var1).translate(0.0F, 0.0F, -var6 + 0.04F);
                        ring(var0, new Matrix4f(var20).rotateX((float) (Math.PI / 2)), var9, var13, 6.25F, 2.93F);
                        spray(var0, var20, var9, var13, 2.21F, 33, 617);
                    }
                }
            }
        }
    }

    static void crescent(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        crescentBase(var0, var1, var2, var3, var4, var5, var6);
        AnimeFX.moon(var0, var1, var2, var3, var4, var5, var6);
    }

    private static void crescentBase(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        float var7 = Math.min(var4 * 0.76F, var5 * 0.93F);

        for (int var8 = 0; var8 < 8; var8++) {
            float var9 = switch (var8) {
                case 0 -> 0.75F;
                case 1 -> 0.53F;
                case 2 -> 0.42F;
                case 3 -> 0.33F;
                case 4 -> 0.235F;
                case 5 -> 0.104F;
                case 6 -> 0.049F;
                default -> 0.015F;
            };

            float var10 = switch (var8) {
                case 0 -> -0.12F;
                case 1 -> -0.014F;
                case 7 -> -0.078F;
                default -> 0.0F;
            };

            int var11 = switch (var8) {
                case 0, 2, 5 -> var2.glow;
                case 1 -> var2.dark;
                case 3 -> var2.body;
                case 4 -> var2.flame;
                default -> var2.edge;
            };
            float var12 = var6 * (var8 == 0 ? 0.18F : 1.0F);
            float var13 = 0.0F;
            float var14 = 0.0F;
            float var15 = 0.0F;
            float var16 = 0.0F;
            float var17 = 0.0F;
            float var18 = 0.0F;

            for (int var19 = 0; var19 <= 60; var19++) {
                float var20 = (float)(var19 - 30) / 30.0F;
                float var21 = var20 * var20;
                float var22 = 1.0F - var21;
                float var23 = var8 != 1 && var8 != 3 ? 1.0F : 0.85F + 0.34F * hash(var19 + 57);
                float var24 = var5 * var20;
                float var25 = var5 * (0.18F - 0.59F * var21 + var10 * var22);
                float var26 = var7 * var21;
                float var27 = var25 - var9 * var5 * var22 * var23;
                float var28 = var26 + var7 * var22 * var9 * 1.28F * var23;
                float var29 = var12 * sat(var22 * 6.0F);
                if (var19 > 0) {
                    pt(var0, var1, var13, var14, var15, var11, var18);
                    pt(var0, var1, var13, var16, var17, var11, var18 * 0.79F);
                    pt(var0, var1, var24, var27, var28, var11, var29 * 0.79F);
                    pt(var0, var1, var24, var25, var26, var11, var29);
                }

                var13 = var24;
                var14 = var25;
                var15 = var26;
                var16 = var27;
                var17 = var28;
                var18 = var29;
            }
        }

        for (int var30 = 0; var30 < 42; var30++) {
            float var31 = hash(var30 + 671) * 1.98F - 0.99F;
            float var32 = (var3 * 0.137F + hash(var30 + 19)) % 1.0F;
            float var33 = var7 * var31 * var31 + var32 * Math.min(var4 * 0.4F, 1.71F);
            float var34 = (0.18F - 0.59F * var31 * var31 - 0.35F * var32) * var5;
            float var35 = Math.min(var4 * 0.79F, 0.34F + hash(var30 + 77) * 2.14F);
            line(
                var0,
                var1,
                var5 * var31,
                var34,
                var33,
                0.27F * var31,
                0.17F + hash(var30 + 891) * 0.37F,
                -var35,
                0.013F + 0.044F * hash(var30 + 11),
                var30 % 3 == 0 ? var2.body : var2.glow,
                var2.edge,
                sin(var32 * (float) Math.PI) * var6
            );
        }
    }

    private static void orb(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4) {
        if (!(var3 <= 0.001F) && !(var4 <= 0.0F)) {
            for (int var5 = 0; var5 < 4; var5++) {
                float var6 = var3 * (var5 == 0 ? 1.82F : (var5 == 1 ? 1.14F : (var5 == 2 ? 0.95F : 0.58F)));
                int var7 = var5 == 0 ? var2.glow : (var5 == 1 ? var2.dark : (var5 == 2 ? var2.flame : var2.edge));

                for (int var8 = 0; var8 < 3; var8++) {
                    Matrix4f var9 = new Matrix4f(var1);
                    if (var8 == 1) {
                        var9.rotateY((float) (Math.PI / 2));
                    } else if (var8 == 2) {
                        var9.rotateX((float) (Math.PI / 2));
                    }

                    for (int var10 = 0; var10 < 22; var10++) {
                        float var11 = (float)var10 * (float) (Math.PI * 2) / 22.0F;
                        float var12 = (float)(var10 + 1) * (float) (Math.PI * 2) / 22.0F;
                        float var13 = var5 == 0 ? 0.0F : var4 * 0.78F;
                        float var14 = var5 == 0 ? var4 * 0.34F : var4;
                        pt(var0, var9, var6 * cos(var11), var6 * sin(var11), 0.0F, var7, var13);
                        pt(var0, var9, var6 * cos(var12), var6 * sin(var12), 0.0F, var7, var13);
                        pt(var0, var9, 0.0F, 0.0F, 0.0F, var7, var14);
                        pt(var0, var9, 0.0F, 0.0F, 0.0F, var7, var14);
                    }
                }
            }
        }
    }

    private static void cero(VertexConsumer var0, Matrix4f var1, float var2, float var3, boolean var4, int var5) {
        boolean var6 = var5 == 22 || var5 == 24;
        IchigoFX.Ink var7 = var6 ? ink(var5) : CERO;
        float var8 = var5 == 15 ? 0.73F : (var5 == 16 ? 1.13F : (var5 == 22 ? 1.06F : 1.27F));
        float var9 = Math.min(1.13F, var3 * 0.66F);
        Matrix4f var10 = new Matrix4f(var1).translate(var4 ? -0.32F : -0.07F, var4 ? -0.15F : 0.0F, -var9);
        if (var2 < 0.0F) {
            float var31 = sat((var2 + 16.0F) / 16.0F);
            charge(var0, var10, var7, var2 + 16.0F, 16.0F, 1.67F);
            orb(var0, var10, var7, (0.042F + 0.279F * var31) * (var4 ? 0.68F : 1.0F), sat(var31 * 5.0F));

            for (int var32 = 0; var32 < 3; var32++) {
                Matrix4f var33 = new Matrix4f(var10).rotateY(0.34F * cos((float)(var32 * 7))).rotateX((float) (Math.PI / 2) + 0.38F * sin((float)(var32 * 7)));
                float var34 = var2 * 0.39F + (float)var32 * (float) (Math.PI * 2) / 3.0F;
                arc(var0, var33, var34, var34 + 3.74F, 1.04F - var31 * 0.69F, 0.071F, 0.87F, var7.glow, var31, false);
                arc(var0, var33, var34, var34 + 3.47F, 1.04F - var31 * 0.69F, 0.024F, 0.84F, 16448767, var31, false);
            }
        } else if (!(var2 >= 12.0F)) {
            float var11 = sat((12.0F - var2) / 5.0F);
            float var12 = var8 * (0.36F + 0.29F * pulse(var2, 5.0F) + 0.039F * sin(var2 * 5.0F)) * var11;
            float var13 = var4 ? -0.32F : -0.07F;
            float var14 = var4 ? -0.15F : 0.0F;

            for (int var15 = 0; var15 < 5; var15++) {
                float var16 = var12 * (var15 == 0 ? 1.83F : (var15 == 1 ? 1.08F : (var15 == 2 ? 0.96F : (var15 == 3 ? 0.68F : 0.33F))));
                float var17 = var11 * (var15 == 0 ? 0.13F : (var15 == 1 ? 0.94F : 1.0F));
                int var18 = var15 != 0 && var15 != 2
                    ? (var15 == 1 ? var7.dark : (var15 == 3 ? (var6 ? var7.body : 16738118) : (var6 ? 1508633 : 16448767)))
                    : var7.glow;

                for (int var19 = 0; var19 < 8; var19++) {
                    float var20 = var16 * cos((float) (Math.PI * 2) * (float)var19 / 8.0F);
                    float var21 = var16 * sin((float) (Math.PI * 2) * (float)var19 / 8.0F);
                    float var22 = var4 ? 0.23F : 0.47F;
                    pt(var0, var1, var13, var14, -var9, var18, var17);
                    pt(var0, var1, var13 + var20 * var22, var14 + var21 * var22, -var9, var18, var17 * 0.82F);
                    pt(var0, var1, var20, var21, -var3, var18, var17 * 0.83F);
                    pt(var0, var1, 0.0F, 0.0F, -var3, var18, var17);
                }
            }

            for (int var35 = 0; var35 < 2; var35++) {
                float var40 = 0.0F;
                float var44 = 0.0F;
                float var48 = 0.0F;
                float var52 = 0.0F;
                float var55 = 0.0F;
                int var58 = 74;

                for (int var60 = 0; var60 <= var58; var60++) {
                    float var23 = (float)var60 / (float)var58;
                    float var24 = (float)var35 * (float) Math.PI + var23 * (float) (Math.PI * 2) * 3.21F - var2 * 0.88F;
                    float var25 = var12 * (1.19F + 0.26F * cos(11.0F * var23 + var2)) * (var4 ? 0.24F + 0.91F * var23 : 0.65F + 0.57F * var23);
                    float var26 = var13 * (1.0F - var23) + cos(var24) * var25;
                    float var27 = var14 * (1.0F - var23) + sin(var24) * var25;
                    float var28 = -var9 - (var3 - var9) * var23;
                    float var29 = var11 * sat(5.0F * var23) * sat(5.0F * (1.0F - var23));
                    float var30 = 0.086F * var29;
                    if (var60 > 0) {
                        pt(var0, var1, var40, var44, var48, var7.edge, var55);
                        pt(var0, var1, var40, var44 + var52, var48, var7.glow, var55);
                        pt(var0, var1, var26, var27 + var30, var28, var7.glow, var29);
                        pt(var0, var1, var26, var27, var28, var7.edge, var29);
                    }

                    var40 = var26;
                    var44 = var27;
                    var48 = var28;
                    var52 = var30;
                    var55 = var29;
                }
            }

            orb(var0, var10, var7, var12 * (var4 ? 0.32F : 0.66F), var11);

            for (int var36 = 0; var36 < 4; var36++) {
                float var41 = (var2 * 0.154F + (float)var36 * 0.25F) % 1.0F;
                float var45 = var9 + (var3 - var9) * var41;
                Matrix4f var49 = new Matrix4f(var1).translate(var13 * (1.0F - var41), var14 * (1.0F - var41), -var45).rotateX((float) (Math.PI / 2));
                float var53 = var12 * (1.08F + 1.85F * var41);
                float var56 = var2 * 0.57F + (float)var36;
                arc(var0, var49, var56, var56 + 5.72F, var53, 0.112F, 0.72F, var7.glow, sin(var41 * (float) Math.PI) * var11, false);
                arc(var0, var49, var56, var56 + 5.85F, var53, 0.042F, 0.74F, var7.edge, sin(var41 * (float) Math.PI) * var11, false);
            }

            for (int var37 = 0; var37 < 34; var37++) {
                float var42 = (float)var37 * 2.39996F + var2 * 0.22F;
                float var46 = (hash(var37 + 71) + var2 * 0.14F) % 1.0F;
                float var50 = var12 * (1.31F + 0.81F * hash(var37 + 551)) * (0.31F + var46);
                line(
                    var0,
                    var1,
                    var13 * (1.0F - var46) + var50 * cos(var42),
                    var14 * (1.0F - var46) + var50 * sin(var42),
                    -var9 - (var3 - var9) * var46,
                    0.09F * cos(var42),
                    0.09F * sin(var42),
                    -Math.min(4.9F, var46 * (var3 - var9)),
                    0.047F,
                    var7.glow,
                    16448767,
                    sin((float) Math.PI * var46) * var11
                );
            }

            if (var6) {
                AnimeFX.beam(var0, var1, var2, var3, var4);

                for (int var38 = 0; var38 < 2; var38++) {
                    for (int var43 = 0; var43 < 38; var43++) {
                        float var47 = (float)var43 / 38.0F;
                        float var51 = (float)(var43 + 1) / 38.0F;
                        float var54 = var47 * (float) (Math.PI * 2) * 1.42F - var2 * 0.46F + (float)var38 * (float) Math.PI;
                        float var57 = var54 + 0.23479271F;
                        float var59 = var12 * (0.42F + 1.9F * var47);
                        float var61 = var12 * (0.42F + 1.9F * var51);
                        float var62 = var61 * cos(var57);
                        float var63 = var61 * sin(var57);
                        float var64 = -var9 - var51 * (var3 - var9);
                        float var65 = var11 * sin(var47 * (float) Math.PI) * sat((var3 - var9) * 0.4F);
                        line(
                            var0,
                            var1,
                            var62,
                            var63,
                            var64,
                            (var62 - var59 * cos(var54)) * 1.34F,
                            (var63 - var59 * sin(var54)) * 1.34F,
                            -(var3 - var9) * 1.34F / 38.0F,
                            0.071F,
                            var7.edge,
                            16448767,
                            var65
                        );
                    }
                }
            }

            Matrix4f var39 = new Matrix4f(var1).translate(0.0F, 0.0F, -var3 + 0.04F);
            if (var3 > 1.3F) {
                orb(var0, var39, var7, 1.25F * var11, var11);
                ring(var0, new Matrix4f(var39).rotateX((float) (Math.PI / 2)), var7, var2, 11.8F, 3.41F);
                spray(var0, var39, var7, var2 % 5.0F, 2.79F, 38, 22);
            }
        }
    }

    private static void eclipseBlade(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, boolean var5, boolean var6) {
        float var7 = Math.min(var4 * 0.66F, var5 ? 1.64F : 0.84F);
        Matrix4f var8 = new Matrix4f(var1).translate(0.0F, 0.0F, -var7);
        if (var3 < 0.0F) {
            float var31 = sat((var3 + 23.0F) / 23.0F);
            float var32 = 0.19F + 1.33F * (1.0F - var31);
            if (!var5) {
                charge(var0, var8, var2, var3 + 23.0F, 23.0F, 2.07F);
            }

            for (int var33 = 0; var33 < 4; var33++) {
                float var36 = var3 * 0.19F + (float)var33 * (float) Math.PI / 2.0F;
                Matrix4f var38 = new Matrix4f(var8).rotateX((float) (Math.PI / 2) + 0.28F * sin(var36));
                arc(var0, var38, var36, var36 + 1.29F, var32, 0.16F, 0.74F, var2.dark, var31, true);
                arc(var0, var38, var36, var36 + 1.29F, var32, 0.055F, 0.73F, var2.glow, var31, false);
                arc(var0, var38, var36 + 0.08F, var36 + 1.29F, var32, 0.019F, 0.71F, 16448767, var31, false);
            }

            if (!var5) {
                orb(var0, var8, var2, var31 * 0.16F, var31);
            }
        } else if (!(var3 >= 17.0F) && !(var4 - var7 < 0.03F)) {
            float var9 = sat((17.0F - var3) / 8.0F);
            float var10 = ease((var3 + 0.48F) / 6.0F) * var9;
            Matrix4f var11 = new Matrix4f(var1).rotateZ(var6 ? 0.71F : 1.35F);

            for (int var12 = -1; var12 <= 1; var12 += 2) {
                for (int var13 = 0; var13 < 5; var13++) {
                    float var14 = switch (var13) {
                        case 0 -> 1.68F;
                        case 1 -> 1.04F;
                        case 2 -> 0.87F;
                        case 3 -> 0.19F;
                        default -> 0.055F;
                    };

                    int var15 = switch (var13) {
                        case 0, 3 -> var2.glow();
                        case 1 -> 460815;
                        case 2 -> var2.flame();
                        default -> 16448767;
                    };
                    float var16 = 0.0F;
                    float var17 = 0.0F;
                    float var18 = 0.0F;
                    float var19 = 0.0F;
                    float var20 = 0.0F;
                    int var21 = 48;

                    for (int var22 = 0; var22 <= var21; var22++) {
                        float var23 = (float)var22 / (float)var21;
                        float var24 = sat(6.0F * var23 + (var5 ? 0.0F : 0.24F)) * sat(10.0F * (1.0F - var23) + 0.22F);
                        float var25 = (float)var12 * (0.18F + var10 * (1.87F + 1.29F * var23)) * var24;
                        float var26 = (0.13F + 0.28F * var10) * sin(var23 * 9.0F - var3 * 0.55F) * var24;
                        float var27 = -var7 - (var4 - var7) * var23;
                        float var28 = (float)var12 * var14 * var24 * (0.47F + 1.07F * var10) * (var13 < 3 ? 0.78F + 0.41F * hash(231 * var22 + var12) : 1.0F);
                        float var29 = var9 * var24 * (var13 == 0 ? 0.19F : 1.0F);
                        if (var22 > 0) {
                            int var30 = var13 == 2 ? var2.body() : var15;
                            pt(var0, var11, var16, var17, var18, var15, var20);
                            pt(var0, var11, var16 - var19, var17 - var19 * 0.65F, var18, var30, var20 * 0.45F);
                            pt(var0, var11, var25 - var28, var26 - var28 * 0.65F, var27, var30, var29 * 0.45F);
                            pt(var0, var11, var25, var26, var27, var15, var29);
                        }

                        var16 = var25;
                        var17 = var26;
                        var18 = var27;
                        var19 = var28;
                        var20 = var29;
                    }
                }
            }

            for (int var34 = 0; var34 < 7; var34++) {
                float var37 = ((float)var34 + 0.65F) / 8.0F;
                float var39 = sat((var3 - (float)var34 * 0.52F) / 9.0F);
                float var40 = 0.94F + ease(var39) * 3.36F;
                float var41 = (float)var34 * 2.39996F + var3 * 0.19F;
                Matrix4f var42 = new Matrix4f(var11).translate(0.0F, 0.0F, -var7 - var37 * (var4 - var7)).rotateX((float) (Math.PI / 2));
                arc(var0, var42, var41, var41 + 3.69F, var40, 0.13F, 0.71F, var2.glow(), var9 * sin(var39 * (float) Math.PI), true);
                arc(var0, var42, var41, var41 + 3.53F, var40, 0.043F, 0.71F, var2.edge(), var9 * sin(var39 * (float) Math.PI), false);
            }

            Matrix4f var35 = new Matrix4f(var11).translate(0.0F, 0.0F, -var4 + 0.03F);
            if (var4 > 1.35F) {
                crescent(var0, var35, var2, var3, var4, 0.84F + var10 * 4.68F, var9);
                spray(var0, var35, var2, var3, 3.64F, 29, 171);
            }
        }
    }

    private static void mugetsu(VertexConsumer var0, Matrix4f var1, float var2, float var3, boolean var4) {
        mugetsuBase(var0, var1, var2, var3, var4);
        AnimeFX.eclipse(var0, var1, var2, var3, var4);
    }

    private static void mugetsuBase(VertexConsumer var0, Matrix4f var1, float var2, float var3, boolean var4) {
        float var5 = Math.min(var3 * 0.65F, var4 ? 1.37F : 0.78F);
        if (var2 < 0.0F) {
            float var34 = sat((var2 + 23.0F) / 23.0F);
            Matrix4f var35 = new Matrix4f(var1).translate(0.0F, -0.5F, -var5);
            if (!var4) {
                charge(var0, var35, VOID, var2 + 23.0F, 23.0F, 2.42F);
            }

            for (int var37 = 0; var37 < 2; var37++) {
                float var40 = var2 * 0.19F + (float)var37 * (float) Math.PI;
                Matrix4f var43 = new Matrix4f(var35).rotateX(0.16F);
                arc(var0, var43, var40, var40 + 2.91F, 1.86F - var34, 0.39F, 0.79F, 460815, var34, true);
                arc(var0, var43, var40 + 0.29F, var40 + 2.87F, 1.86F - var34, 0.057F, 0.71F, 16448767, var34, false);
            }
        } else if (!(var2 >= 17.0F)) {
            float var6 = sat((17.0F - var2) / 7.0F);
            float var7 = (2.1F + 10.4F * ease((var2 + 0.71F) / 6.0F)) * sat((17.0F - var2) / 6.0F);

            for (int var8 = -1; var8 <= 1; var8 += 2) {
                for (int var9 = 0; var9 < 4; var9++) {
                    int var10 = switch (var9) {
                        case 0 -> 7829155;
                        case 1 -> 131593;
                        case 2 -> 1447204;
                        default -> 16448767;
                    };
                    float var11 = var6 * (var9 == 0 ? 0.31F : (var9 == 2 ? 0.73F : 1.0F));
                    float var12 = 0.0F;
                    float var13 = 0.0F;
                    float var14 = 0.0F;
                    float var15 = 0.0F;
                    float var16 = 0.0F;
                    float var17 = 0.0F;
                    int var18 = Math.max(9, (int)(var3 * 2.9F));

                    for (int var19 = 0; var19 <= var18; var19++) {
                        float var20 = (float)var19 / (float)var18;
                        float var21 = -var5 - (var3 - var5) * var20;
                        float var22 = sat(var20 * 3.42F + 0.13F);
                        float var23 = 0.62F
                            + 0.13F * sin(11.0F * var20 - var2 * 0.72F)
                            + 0.09F * sin(27.0F * var20 + var2 * 0.64F)
                            + 0.24F * hash(var19 + var8 * 33)
                            + 0.03F * cos(3.2F * (float)var19 + var2);
                        float var24 = var7 * var22 * var23;
                        float var25 = (0.043F + ease(var2 / 11.0F) * 0.93F) * (0.34F + var20);
                        float var26 = (0.034F + ease(var2 / 10.0F) * 0.37F) * var24;
                        float var27 = (float)var8 * var25;
                        float var28 = (float)var8 * (var9 == 0 ? 1.3F : (var9 == 1 ? 1.0F : (var9 == 2 ? 0.48F : 0.024F)));
                        float var29 = (float)var8 * (var25 + var26);
                        float var30 = var27 + var28 * var22 * (0.91F + hash(var19 + 299));
                        float var31 = var29 + var28 * var22 * (0.57F + hash(var19 + 422));
                        float var32 = -Math.min(1.51F, var24 * 0.24F);
                        if (var9 == 3) {
                            var32 = var24 - (0.035F + 0.069F * hash(var19 + 673)) * (0.64F + var22);
                            var30 = var31 - 0.029F * (float)var8;
                        } else if (var9 == 2) {
                            var24 *= 0.36F + 0.29F * hash(var19 + 731);
                        }

                        float var33 = var11 * sat((1.0F - var20) * 9.0F + 0.18F) * (var4 ? sat(var20 * 6.0F + 0.19F) : 1.0F);
                        if (var19 > 0) {
                            pt(var0, var1, var12, var13, var14, var10, var17);
                            pt(var0, var1, var15, var16, var14, var10, var17 * 0.81F);
                            pt(var0, var1, var31, var24, var21, var10, var33 * 0.81F);
                            pt(var0, var1, var30, var32, var21, var10, var33);
                        }

                        var12 = var30;
                        var13 = var32;
                        var15 = var31;
                        var16 = var24;
                        var14 = var21;
                        var17 = var33;
                    }
                }

                for (int var38 = 0; var38 < 39; var38++) {
                    float var41 = hash(311 + var38 * 19);
                    float var44 = (var2 * 0.077F + hash(732 + var38)) % 1.0F;
                    float var46 = -var5 - var41 * (var3 - var5);
                    float var48 = (float)var8 * (0.24F + ease(var44) * 4.42F);
                    float var50 = (0.29F + 0.43F * var41 + 0.56F * var44) * var7;
                    float var52 = var7 * (0.12F + 0.23F * hash(var38 + 823));
                    float var54 = var6 * sin(var44 * (float) Math.PI);
                    line(var0, var1, var48, var50, var46, var48 * 0.24F, var52, -Math.min(1.83F, var41 * var3), 0.119F, 460815, 3355200, var54);
                    line(
                        var0,
                        var1,
                        var48,
                        var50,
                        var46,
                        var48 * 0.24F,
                        var52 * 0.91F,
                        -Math.min(1.83F, var41 * var3),
                        0.031F,
                        12434884,
                        16448767,
                        var54 * 0.81F
                    );
                }

                for (int var39 = 0; var39 < 45; var39++) {
                    float var42 = hash(var39 * 8 + var8 * 3);
                    float var45 = hash(var39 + 23) * 0.73F;
                    float var47 = (0.41F + hash(var39 + 151) * 0.66F) * (0.32F + 0.68F * var42);
                    float var49 = (float)var8 * var47 * (1.31F + ease(var2 / 10.0F) * 5.01F);
                    float var51 = var45 * var7;
                    float var53 = -var5 - var42 * (var3 - var5);
                    float var55 = sat((1.0F - var42) * 6.0F) * var6;
                    line(
                        var0,
                        var1,
                        var49,
                        var51,
                        var53,
                        var49 * 0.91F,
                        var51 + 0.42F,
                        -Math.min(4.4F, var42 * (var3 - var5)),
                        0.16F + hash(var39 + 611) * 0.14F,
                        460815,
                        460815,
                        var55
                    );
                    if (var39 % 3 == 0) {
                        line(var0, var1, var49, var51, var53, var49 * 0.83F, var51, -Math.min(3.8F, var42 * (var3 - var5)), 0.036F, 11184569, 16448767, var55);
                    }
                }
            }

            Matrix4f var36 = new Matrix4f(var1).translate(0.0F, 0.0F, -var3 + 0.03F);
            if (var3 > 1.3F) {
                crescent(var0, new Matrix4f(var36).rotateZ((float) (Math.PI / 2)), VOID, var2, var3, 1.48F + ease((var2 + 1.0F) / 5.0F) * 5.47F, var6);
                spray(var0, var36, VOID, var2, 4.5F, 37, 811);
            }
        }
    }

    static void lens(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, float var6) {
        if (!(var3 < -2.26F) && !(var3 >= 3.94F)) {
            Matrix4f var7 = new Matrix4f(var1).rotateZ(-var4).translate(0.0F, -1.44F, 0.0F).rotateX((float) (Math.PI / 2));
            float var8 = (float)var5 * (1.0F - 2.0F * sat(0.53F + var3 * 0.226F));
            float var9 = (float)var5 * (1.0F - 2.0F * sat((var3 + 0.01F) * 0.25F));
            cut(var0, var7, var2, var9, var8, 1.56F + 0.11F * sat((var3 + 2.0F) / 5.0F), 0.089F, var6 * sat((4.0F - var3) / 2.9F));
        }
    }

    public static void screen(GuiGraphics var0, String var1, float var2, int var3, int var4, int var5, boolean var6) {
        if (var1 != null && !var1.isEmpty() && !var1.equals("guard") && !var1.equals("sprint") && !(var2 < 0.0F)) {
            if (Release.is(var1)) {
                ReleaseFX.screen(var0, Release.target(var1), var2, var3, var4, var6);
            } else if (var5 >= 11) {
                if (var1.equals("parry")) {
                    Effects.screen(var0, var1, var2, var3, var4);
                    if (var6) {
                        Effects.screenSlash(var0, var1, var2, var3, var4);
                    }
                } else {
                    float var7 = sat(((Double)Minecraft.getInstance().options.screenEffectScale().get()).floatValue());
                    if (!(var7 < 0.01F) && !var1.equals("signature") && !var1.equals("execution")) {
                        IchigoFX.Ink var8 = var1.equals("cero") && var5 < 22 ? CERO : (var1.equals("counter") ? GOLD : ink(var5));
                        float var9 = var2 - (float)contact(var1);

                        float var10 = switch (var1) {
                            case "shift", "burst", "wave", "cross" -> 0.8F * pulse(var9, 9.0F) + 0.16F * sat(var2 / 7.0F) * sat(-var9 / 2.0F);
                            case "dash", "lunge" -> 0.67F * sat(var2 / 3.0F) * sat((14.0F - var2) / 5.0F);
                            case "cero" -> 0.2F * sat(var2 / 12.0F) * sat((12.0F - var9) / 5.0F) + 0.69F * pulse(var9, 10.0F);
                            case "ultimate" -> 0.29F * sat(var2 / 16.0F) * sat((17.0F - var9) / 8.0F) + 0.68F * pulse(var9, 15.0F);
                            case "slash5", "smash", "counter" -> 0.82F * pulse(var9, 8.0F);
                            case "dodge_forward", "dodge_back", "dodge_left", "dodge_right" -> 0.54F * sat(var2 / 2.0F) * sat((10.0F - var2) / 4.0F);
                            case "flurry" -> 0.38F * sat(var2 / 4.0F) * sat((24.0F - var2) / 3.0F);
                            default -> 0.42F * pulse(var9, 5.0F);
                        };
                        if (!(var10 < 0.01F) || var6) {
                            VertexConsumer var11 = var0.bufferSource().getBuffer(IchigoFX.Paint.PEN);
                            Matrix4f var26 = new Matrix4f(var0.pose().last().pose())
                                .translate((float)var3 * 0.5F, (float)var4 * 0.5F, 0.0F)
                                .scale((float)var4, (float)var4, 1.0F);
                            float var13 = (float)var3 / (float)Math.max(var4, 1);
                            if (var10 > 0.01F) {
                                float var14 = var1.equals("dodge_left") ? -0.18F : (var1.equals("dodge_right") ? 0.18F : 0.0F);

                                for (int var15 = 0; var15 < 104; var15++) {
                                    float var16 = (float) (Math.PI * 2) * ((float)var15 + hash(var15 + 173) * 0.89F) / 104.0F;
                                    float var17 = cos(var16);
                                    float var18 = sin(var16);
                                    float var19 = 0.5F / Math.max(Math.abs(var17) / var13, Math.abs(var18));
                                    float var20 = (hash(var15 + 451) + var2 * (0.081F + hash(var15 + 4) * 0.071F)) % 1.0F;
                                    float var21 = (0.17F + 0.29F * hash(var15 + 867)) * var19 * (1.0F - 0.61F * var20);
                                    float var22 = var17 * var19;
                                    float var23 = var18 * var19;
                                    float var24 = var10 * var7 * (1.0F - 0.69F * var20);
                                    float var25 = 0.0014F + hash(var15 + 331) * 0.0058F;
                                    line(
                                        var11,
                                        var26,
                                        var22 * 1.01F,
                                        var23 * 1.01F,
                                        0.0F,
                                        var17 * var21 - var14,
                                        var18 * var21,
                                        0.0F,
                                        var25,
                                        var15 % 3 == 0 ? var8.glow : var8.dark,
                                        var8.edge,
                                        var24
                                    );
                                }
                            }

                            if (var6 && var5 != 18) {
                                switch (var1) {
                                    case "slash1":
                                    case "slash2":
                                    case "slash4":
                                    case "wave":
                                    case "counter":
                                    case "dash":
                                    case "ultimate":
                                    case "smash":
                                        boolean var30 = paired(var5) && (var1.equals("slash2") || var1.equals("slash4"));

                                        float var32 = switch (var1) {
                                            case "slash1" -> 0.48F;
                                            case "slash2" -> var30 ? -0.6F : 0.6F;
                                            case "slash4" -> var30 ? 1.27F : -1.27F;
                                            case "wave" -> 0.97F;
                                            case "ultimate", "smash" -> 1.5393804F;
                                            default -> 0.08F;
                                        };
                                        lens(var11, var26, var30 ? SHORT : var8, var9, var32, !var1.equals("slash2") && !var30 ? 1 : -1, var7 * 0.59F);
                                        break;
                                    case "slash3":
                                    case "slash5":
                                    case "cross":
                                        boolean var29 = var1.equals("slash5");
                                        if (paired(var5)) {
                                            lens(var11, var26, var8, var9, 0.9F, 1, 0.54F * var7);
                                            lens(var11, var26, SHORT, var9, -0.9F, -1, 0.49F * var7);
                                        } else if (var1.equals("cross")) {
                                            lens(var11, var26, var8, (var9 + 3.0F) * 2.19F, 0.78F, 1, 0.51F * var7);
                                            lens(var11, var26, var8, var9 * 1.42F, -0.78F, -1, 0.58F * var7);
                                        } else {
                                            lens(var11, var26, var8, var9, var29 ? 0.74F : 1.42F, 1, 0.62F * var7);
                                        }
                                        break;
                                    case "flurry":
                                        for (int var28 = 0; var28 < 5; var28++) {
                                            boolean var31 = var28 % 2 == 1;
                                            boolean var33 = var31 && paired(var5);
                                            lens(
                                                var11,
                                                var26,
                                                var33 ? SHORT : var8,
                                                (var2 - 4.0F - (float)(var28 * 4)) * 1.69F,
                                                var28 == 4 ? 1.41F : (var33 ? -0.58F : 0.49F),
                                                var31 ? -1 : 1,
                                                0.44F * var7
                                            );
                                        }
                                }
                            }

                            var0.flush();
                        }
                    }
                }
            }
        }
    }

    private static final class Dye extends VertexConsumerWrapper {
        final IchigoFX.Ink c;

        Dye(VertexConsumer var1, IchigoFX.Ink var2) {
            super(var1);
            this.c = var2;
        }

        public VertexConsumer color(int var1, int var2, int var3, int var4) {
            int var5 = var1 << 16 | var2 << 8 | var3;

            int var6 = switch (var5) {
                case 1575189, 2559256 -> this.c.dark;
                case 8390422, 14031638 -> this.c.body;
                case 15740952 -> this.c.flame;
                case 16645631, 16774386 -> this.c.edge;
                case 16730676 -> this.c.glow;
                default -> var5;
            };
            this.parent.color(var6 >> 16 & 0xFF, var6 >> 8 & 0xFF, var6 & 0xFF, var4);
            return this;
        }
    }

    static record Ink(int dark, int body, int flame, int edge, int glow) {
    }

    static final class Paint extends RenderType {
        static final RenderType PEN = create(
            "denji_spirit",
            DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS,
            262144,
            false,
            false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
        );
        static final BufferSource WORLD = MultiBufferSource.immediate(new BufferBuilder(262144));

        private Paint() {
            super("denji_spirit", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 262144, false, false, () -> {
            }, () -> {
            });
        }
    }

    private static record Shot(String move, float born, Vec3 origin, float yaw, float pitch, float distance) {
    }
}
