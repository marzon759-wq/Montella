package com.krolasyon.shadowpet.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.UUID;

/** Client glue (Forge 1.21.1). */
public final class ClientCompat {
    private ClientCompat() {}

    public static void init(Runnable clientTick) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post e) -> clientTick.run());
    }

    public static int argb(float r, float g, float b, float a) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(float f) { return Math.max(0, Math.min(255, Math.round(f * 255f))); }

    /** draw a model with a colour (and alpha) multiplied over its texture */
    public static void renderModel(EntityModel<?> model, PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        model.renderToBuffer(ps, vc, light, overlay, argb(r, g, b, a));
    }

    public static void vert(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float r, float g, float b, float a, float u, float v, int light, float nx, float ny, float nz) {
        vc.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    /** does this player use the slim (three pixel arm) skin model */
    public static boolean slimSkin(UUID id) {
        var c = Minecraft.getInstance().getConnection();
        if (c == null || id == null) return false;
        PlayerInfo info = c.getPlayerInfo(id);
        return info != null && info.getSkin().model() == PlayerSkin.Model.SLIM;
    }
}
