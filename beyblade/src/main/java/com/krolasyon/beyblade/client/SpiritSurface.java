package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.VClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class SpiritSurface {
    static final Map<String, float[]> parts = new HashMap<>();
    static final IdentityHashMap<Object, float[]> selected = new IdentityHashMap<>();

    public static void tag(Object var0, Object var1, String var2) {
        if (var0 != null && !selected.containsKey(var0)) {
            if (var1 != null) {
                if (var1 == GeoSpirit.PEGASUS_GEO) {
                    var2 = "p_" + var2;
                } else {
                    if (var1 != GeoSpirit.LION_GEO) {
                        return;
                    }

                    var2 = "l_" + var2;
                }
            }

            if (selected.size() > 256) {
                selected.clear();
            }

            selected.put(var0, parts.get(var2));
        }
    }

    public static boolean draw(Object var0, PoseStack var1, VertexConsumer var2, float var3, float var4, float var5, float var6, boolean var7) {
        if (var0 == null) {
            return false;
        } else {
            float[] var8 = selected.get(var0);
            if (var7 && var8 == null) {
                var8 = parts.get(Fx.dark ? "night_jaw" : "jaw");
            }

            if (var8 == null) {
                return false;
            } else if (!var7 || !DragonSpirit.neckOnly || var8 != parts.get("night_tail") && var8 != parts.get("night_leg")) {
                boolean var9 = var8 == parts.get("p_wing_in_a")
                    || var8 == parts.get("p_wing_out_a")
                    || var8 == parts.get("p_wing_in_b")
                    || var8 == parts.get("p_wing_out_b");
                float var10 = var9 ? -1.0F : 1.0F;
                Pose var11 = var1.last();
                Matrix4f var12 = var11.pose();
                Matrix3f var13 = var11.normal();

                for (byte var14 = 0; var14 < var8.length; var14 += 36) {
                    for (int var15 = 0; var15 < 4; var15++) {
                        int var16 = var14 + (var9 ? 3 - var15 : var15) * 3;
                        int var17 = var14 + 2 * (var16 - var14);
                        VClient.vertex(
                            var2,
                            var12,
                            var13,
                            var10 * var8[var16],
                            var8[var16 + 1],
                            var8[var16 + 2],
                            var3 * var8[var17 + 12],
                            var4 * var8[var17 + 13],
                            var5 * var8[var17 + 14],
                            var6,
                            0.984375F,
                            0.984375F,
                            OverlayTexture.NO_OVERLAY,
                            15728880,
                            var10 * var8[var17 + 15],
                            var8[var17 + 16],
                            var8[var17 + 17]
                        );
                    }
                }

                return true;
            } else {
                return true;
            }
        }
    }

    static {
        try (DataInputStream var0 = new DataInputStream(new BufferedInputStream(SpiritSurface.class.getResourceAsStream("spirits.dat")))) {
            for (int var1 = 0; var1 < 26; var1++) {
                String var2 = var0.readUTF();
                float[] var3 = new float[36 * var0.readInt()];

                for (int var4 = 0; var4 < var3.length; var4++) {
                    var3[var4] = var0.readFloat();
                }

                parts.put(var2, var3);
            }
        } catch (Exception var7) {
            parts.clear();
            System.err.println("Spirit mesh fallback: " + var7);
        }
    }
}
