package dev.rev.denji;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

final class Shine {
    private static final BufferSource OUT = MultiBufferSource.immediate(new BufferBuilder(16384));

    Shine() {
    }

    static int lighting(Rig var0, GeoBone var1, int var2) {
        if (Mori.is(var0.style)) {
            return MoriView.lighting(var0, var1, var2);
        } else if (var0.style == 97) {
            return 15728880;
        } else if (!Sung.is(var0.style)) {
            return var2;
        } else {
            String var3 = var1.getName();
            if (!var3.equals("sword") && !var3.equals("offSword") && !var3.equals("irises")) {
                return var2;
            } else if (!var3.equals("irises") && var0.style != 76 && var0.style != 81 && var0.style != 79) {
                return var0.style == 70 ? var2 : var2 & -65536 | Math.max(176, var2 & 65535);
            } else {
                return 15728880;
            }
        }
    }

    static void draw(Rig var0, GeoBone var1, PoseStack var2, boolean var3) {
        if (var0.style == 76 && !var0.preview && !var3 && !var1.isHidden() && var1.getName().equals("sword") && !(var1.getScaleZ() < 0.65F)) {
            var2.pushPose();

            try {
                RenderUtils.prepMatrixForBone(var2, var1);
                Matrix4f var4 = new Matrix4f(var2.last().pose());
                var4.translate(var1.getPivotX() / 16.0F, var1.getPivotY() / 16.0F, var1.getPivotZ() / 16.0F).scale(0.0625F);
                VertexConsumer var5 = OUT.getBuffer(CineFX.GLOW);
                float var6 = var0.time;
                float var7 = (float)(0.55 + 0.08 * Math.sin((double)var6 * 0.24));

                for (int var8 = 0; var8 < 4; var8++) {
                    float var9 = 5.3F + 4.49F * (float)var8;
                    float var10 = 4.22F - 0.36F * (float)var8;
                    veil(var5, var4, var9, var10, 5.6F, 1362431, var7);
                    veil(var5, var4, var9, var10 * 0.62F, 4.5F, 5111295, var7 * 0.92F);
                }

                float var14 = var6 % 39.0F / 39.0F;
                veil(var5, var4, 3.0F + var14 * 18.0F, 2.16F, 2.53F, 7204863, (float)Math.sin((double)var14 * Math.PI) * 0.7F);
                var4.rotateZ((float) (Math.PI / 2));

                for (int var15 = 0; var15 < 3; var15++) {
                    veil(var5, var4, 5.5F + (float)var15 * 6.0F, 2.45F, 6.1F, 2678783, var7 * 0.74F);
                }

                OUT.endBatch();
            } finally {
                var2.popPose();
            }
        }
    }

    static void veil(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, int var5, float var6) {
        vertex(var0, var1, var3, var2 + var4, 0.0F, 0.0F, var5, var6);
        vertex(var0, var1, -var3, var2 + var4, 0.0F, 1.0F, var5, var6);
        vertex(var0, var1, -var3, var2 - var4, 1.0F, 1.0F, var5, var6);
        vertex(var0, var1, var3, var2 - var4, 1.0F, 0.0F, var5, var6);
    }

    static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6, float var7) {
        var0.vertex(var1, 0.0F, var2, -var3).color(var6 >> 16 & 0xFF, var6 >> 8 & 0xFF, var6 & 0xFF, (int)(255.0F * var7)).uv(var4, var5).endVertex();
    }
}
