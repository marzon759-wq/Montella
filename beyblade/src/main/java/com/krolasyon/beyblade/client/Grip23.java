package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.krolasyon.beyblade.item.LauncherItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.io.DataInputStream;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class Grip23 implements IClientItemExtensions {
    private static Grip23.Renderer model;

    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (model == null) {
            model = new Grip23.Renderer();
        }

        return model;
    }

    public static int color(String var0) {
        String[] var1 = new String[]{
            "pegasus",
            "ldrago",
            "lightning",
            "leone",
            "libra",
            "eagle",
            "tempo",
            "variares",
            "beffal",
            "crimson",
            "frost",
            "golden",
            "iron",
            "jade",
            "ocean",
            "shadow",
            "sky",
            "storm",
            "thunder",
            "bigbang",
            "phoenix",
            "inferno"
        };
        int[] var2 = new int[]{
            2319837,
            11803698,
            15330303,
            2594919,
            11788071,
            7549614,
            7440288,
            15484973,
            14435720,
            13574452,
            9822719,
            16165401,
            8554643,
            3587984,
            1206962,
            6571418,
            5613804,
            15953194,
            16439859,
            1009612,
            16746273,
            14367505
        };

        for (int var3 = 0; var3 < var1.length; var3++) {
            if (var0.contains(var1[var3])) {
                return var2[var3];
            }
        }

        return 10065556;
    }

    public static class Renderer extends BlockEntityWithoutLevelRenderer {
        final float[] raw;
        float pitch;
        float dx;
        float dy;
        float dz;
        float co;
        float si;
        float pull;
        float turn;
        float charge;
        static final int[] masks = new int[]{63, 6, 91, 79, 102, 109, 125, 7, 127, 111};

        static float smooth(float var0) {
            var0 = Math.min(1.0F, Math.max(0.0F, var0));
            return var0 * var0 * (3.0F - 2.0F * var0);
        }

        void pose(float var1, float var2, boolean var3) {
            this.charge = Math.min(1.0F, var1 / 40.0F);
            float var4 = smooth(var2 / 3.6F);
            float var5 = smooth((var2 - 5.8F) / 7.8F);
            float var6 = var2 < 0.0F ? 0.0F : (float)(Math.sin((double)var2 * 1.11) * Math.exp(-0.36 * (double)var2));
            float var7 = Math.max(smooth(var1 / 8.0F), var2 < 0.0F ? 0.0F : 1.0F - smooth(var2 / 6.0F));
            this.pull = 162.0F * var4 * (1.0F - var5) + 15.0F * this.charge;
            this.turn = (float)(var3 ? -1 : 1) * (this.pull / 19.0F + this.charge * 1.8F + 6.28F * smooth(var2 / 10.0F));
            this.pitch = 0.18F * var7 + 0.29F * var6;
            this.co = (float)Math.cos((double)this.pitch);
            this.si = (float)Math.sin((double)this.pitch);
            this.dx = -20.0F * var7 + 14.0F * var6;
            this.dy = 10.0F * var7 + 9.0F * var6;
            this.dz = -10.0F * var7 + 28.0F * var6;
        }

        public Renderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());

            try {
                try (DataInputStream var1 = new DataInputStream(Grip23.Renderer.class.getResourceAsStream("/assets/librabeyblade/models/launcher24.bin"))) {
                    this.raw = new float[45632];

                    for (int var2 = 0; var2 < this.raw.length; var2++) {
                        this.raw[var2] = var1.readFloat();
                    }
                }
            } catch (IOException var6) {
                throw new IllegalStateException(var6);
            }
        }

        public void renderByItem(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
            Minecraft var7 = Minecraft.getInstance();
            LauncherItem var8 = (LauncherItem)var1.getItem();
            String var9 = var8.getDescriptionId();
            if (var8.isStandard() && var7.player != null) {
                int var10 = var8.findLibra(var7.player);
                if (var10 >= 0) {
                    var9 = var7.player.getInventory().getItem(var10).getItem().getDescriptionId();
                }
            }

            int[] var28 = new int[]{396567, 1645090, 4737361, 13093074, Grip23.color(var9), 15384635, 3274970, 16777215, 795445, 3167594};
            CompoundTag var11 = V.tag(var1);
            float var12 = 0.0F;
            float var13 = -1.0F;
            if (var7.player != null && var2.name().contains("HAND")) {
                LocalPlayer var14 = var7.player;
                float var15 = VClient.partialTick();
                ItemStack var16 = var14.getUseItem();
                if (var16 == var1 || var2.name().startsWith("FIRST") && var16 != null && var16.getItem() == var8) {
                    var12 = (float)var14.getTicksUsingItem() + var15;
                }

                int var17 = var11 == null ? 0 : var11.getInt("Rip24");
                if (var17 != 0 && var12 == 0.0F) {
                    float var18 = (float)((int)var14.level().getGameTime() + 1 - var17) + var15;
                    if (var18 >= 0.0F && var18 < 14.0F) {
                        var13 = var18;
                    }
                }
            }

            this.pose(var12, var13, var9.contains("ldrago") || var9.contains("lightning"));
            float var29 = (float)Math.cos((double)this.turn);
            float var30 = (float)Math.sin((double)this.turn);
            VertexConsumer var31 = var4.getBuffer(RenderType.entityCutoutNoCull(V.rl("librabeyblade", "textures/item/grip23.png")));
            Pose var32 = var3.last();

            for (int var33 = 0; var33 < this.raw.length; var33 += 16) {
                int var19 = (int)this.raw[var33];
                boolean var20 = var19 >= 10 && ((float)(var19 - 10) < this.charge * 7.0F || var13 >= 0.0F && var13 < 4.0F);
                int var21 = var19 >= 10 ? (var20 ? 2751178 : 3425878) : var28[var19];
                boolean var22 = var33 >= 9984 && var33 < 15872;
                float var23 = this.raw[var33 + 1];
                float var24 = this.raw[var33 + 3];

                for (int var25 = var33 + 4; var25 < var33 + 16; var25 += 3) {
                    float var26 = this.raw[var25];
                    float var27 = this.raw[var25 + 2];
                    this.put(
                        var31,
                        var32,
                        var22 ? var29 * var26 - var30 * var27 : (var33 >= 35232 ? var26 - this.pull : var26),
                        this.raw[var25 + 1],
                        var22 ? var30 * var26 + var29 * var27 : var27,
                        var21,
                        var6,
                        !var20 && var19 != 6 ? var5 : 15728880,
                        var22 ? var29 * var23 - var30 * var24 : var23,
                        this.raw[var33 + 2],
                        var22 ? var30 * var23 + var29 * var24 : var24
                    );
                }
            }

            this.digits(var31, var32, "+" + (var11 == null ? 0 : var11.getInt("LibraLast23")), -8.0F, 6553584, var6);
            this.digits(var31, var32, (var11 == null ? 0 : var11.getInt("LibraTotal23")) + "", 7.0F, 16767588, var6);
        }

        void put(VertexConsumer var1, Pose var2, float var3, float var4, float var5, int var6, int var7, int var8, float var9, float var10, float var11) {
            VClient.vertex(
                var1,
                var2.pose(),
                var2.normal(),
                0.5F + (var3 + this.dx) / 240.0F,
                0.5F + (this.dy + var4 * this.co - (var5 - 118.0F) * this.si) / 240.0F,
                0.5F + (50.0F + this.dz + var4 * this.si + (var5 - 118.0F) * this.co) / 240.0F,
                (float)(var6 >> 16 & 0xFF) / 255.0F,
                (float)(var6 >> 8 & 0xFF) / 255.0F,
                (float)(var6 & 0xFF) / 255.0F,
                1.0F,
                0.5F,
                0.5F,
                var7,
                var8,
                var9,
                var10 * this.co - var11 * this.si,
                var10 * this.si + var11 * this.co
            );
        }

        void digits(VertexConsumer var1, Pose var2, String var3, float var4, int var5, int var6) {
            float var7 = Math.min(9.0F, 37.0F / (float)var3.length());

            for (int var8 = 0; var8 < var3.length(); var8++) {
                char var9 = var3.charAt(var8);
                int var10 = var9 == '+' ? 192 : masks[var9 - '0'];

                for (int var11 = 0; var11 < 8; var11++) {
                    if ((var10 & 1 << var11) != 0) {
                        boolean var12 = var11 == 0 || var11 == 3 || var11 == 6;
                        float var13 = (
                                (float)var8
                                    - (float)(var3.length() - 1) * 0.5F
                                    + (var11 != 1 && var11 != 2 ? (var11 != 4 && var11 != 5 ? 0.0F : -0.32F) : 0.32F)
                            )
                            * var7;
                        float var14 = var4
                            + (var11 == 0 ? -4.6F : (var11 == 3 ? 4.6F : (var11 != 1 && var11 != 5 ? (var11 != 2 && var11 != 4 ? 0.0F : 2.3F) : -2.3F)));
                        float var15 = var12 ? 0.33F * var7 : Math.min(0.72F, var7 * 0.14F);
                        float var16 = var12 ? 0.72F : (var11 == 7 ? 3.4F : 2.35F);

                        for (int var17 = 0; var17 < 4; var17++) {
                            this.put(
                                var1,
                                var2,
                                var13 + (var17 < 2 ? -var15 : var15),
                                25.8F,
                                var14 + (var17 != 0 && var17 != 3 ? var16 : -var16),
                                var5,
                                var6,
                                15728880,
                                0.0F,
                                1.0F,
                                0.0F
                            );
                        }
                    }
                }
            }
        }
    }
}
