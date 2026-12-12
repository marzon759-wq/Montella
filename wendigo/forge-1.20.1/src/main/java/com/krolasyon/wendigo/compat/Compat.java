package com.krolasyon.wendigo.compat;

import com.krolasyon.wendigo.WendigoMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

/** Version specific glue: Forge 1.20.1 */
public final class Compat {
    public static final String MC = "1.20.1";

    private Compat() {}

    public static ResourceLocation rl(String path) { return new ResourceLocation(WendigoMod.MODID, path); }

    public static ResourceLocation rl(String ns, String path) { return new ResourceLocation(ns, path); }

    public static ResourceLocation parse(String s) { return new ResourceLocation(s); }

    /** the server ticks, once per tick, after the worlds */
    public static void onServerTick(java.util.function.Consumer<net.minecraft.server.MinecraftServer> f) {
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) f.accept(e.getServer());
        });
    }

    public static void onClientTick(Runnable r) {
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) r.run();
        });
    }

    public static float temperature(net.minecraft.world.level.Level l, net.minecraft.core.BlockPos p) {
        return l.getBiome(p).value().getBaseTemperature();
    }

    public static void stepHeight(net.minecraft.world.entity.Entity e, float h) { e.setMaxUpStep(h); }

    /** one vertex of an entity quad (the vertex API changed between versions) */
    public static void vertex(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f pose, float x, float y, float z,
                              float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        vc.vertex(pose, x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
    }

    /** a player's skin as their profile carries it: [textures value, signature], or null (offline mode) */
    public static String[] skinOf(net.minecraft.server.level.ServerPlayer p) {
        var t = p.getGameProfile().getProperties().get("textures");
        if (t == null || t.isEmpty()) return null;
        var pr = t.iterator().next();
        return new String[]{pr.getValue(), pr.getSignature() == null ? "" : pr.getSignature()};
    }

    /** one piece of a model, tinted and faded */
    public static void renderPart(net.minecraft.client.model.geom.ModelPart part, com.mojang.blaze3d.vertex.PoseStack ps,
                                  com.mojang.blaze3d.vertex.VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        part.render(ps, vc, light, overlay, r, g, b, a);
    }
}
