package com.krolasyon.shadowpet.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.UUID;

/** Client glue (Forge 1.20.1). */
public final class ClientCompat {
    private ClientCompat() {}

    public static void init(Runnable clientTick) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> { if (e.phase == TickEvent.Phase.END) clientTick.run(); });
    }

    /** draw a model with a colour (and alpha) multiplied over its texture */
    public static void renderModel(EntityModel<?> model, PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        model.renderToBuffer(ps, vc, light, overlay, r, g, b, a);
    }

    public static void vert(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float r, float g, float b, float a, float u, float v, int light, float nx, float ny, float nz) {
        vc.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
    }

    /** does this player use the slim (three pixel arm) skin model */
    public static boolean slimSkin(UUID id) {
        var c = Minecraft.getInstance().getConnection();
        if (c == null || id == null) return false;
        PlayerInfo info = c.getPlayerInfo(id);
        return info != null && "slim".equals(info.getModelName());
    }
}
