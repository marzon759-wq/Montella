package com.krolasyon.nightdebt.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import org.joml.Matrix4f;

/** Client glue (Forge 1.20.1): the overlay, the ticks, the darkened sky and its stars at noon, raw vertices. */
public final class ClientCompat {
    private ClientCompat() {}

    /** the game's settings screen (it moved package between versions) */
    public static net.minecraft.client.gui.screens.Screen options(net.minecraft.client.gui.screens.Screen parent) {
        return new net.minecraft.client.gui.screens.OptionsScreen(parent, net.minecraft.client.Minecraft.getInstance().options);
    }

    public static void init(IEventBus bus) {
        com.krolasyon.nightdebt.client.AutoTest.init();
        bus.addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent e) ->
                e.registerAboveAll("nightdebt_story", (gui, g, pt, w, h) -> com.krolasyon.nightdebt.client.StoryHud.render(g, pt, w, h)));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> { if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) clientTick(); });
        MinecraftForge.EVENT_BUS.addListener(ClientCompat::drawSky);
        MinecraftForge.EVENT_BUS.addListener(ClientCompat::drawEyes);
    }

    static void clientTick() {
        com.krolasyon.nightdebt.client.AutoTest.tick();
        com.krolasyon.nightdebt.client.StoryHud.tick();
        com.krolasyon.nightdebt.client.NightClient.tick();
        com.krolasyon.nightdebt.client.MusicClient.tick();
    }

    /** a thing only this client sees */
    public static void addClientEntity(ClientLevel level, Entity e) { level.putNonPlayerEntity(e.getId(), e); }

    public static void vert(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float r, float g, float b, float a, float u, float v, int light, float nx, float ny, float nz) {
        vc.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
    }

    /** the players' change is drawn over their skins */
    public static void addPlayerLayers(net.minecraftforge.client.event.EntityRenderersEvent.AddLayers e) {
        for (var k : e.getSkins()) {
            Object r = e.getSkin(k);
            if (r instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr) pr.addLayer(new com.krolasyon.nightdebt.client.MutationLayer(pr));
        }
    }

    /** draw a model with a texture over it (the mutation overlay) */
    public static void renderModel(net.minecraft.client.model.EntityModel<?> model, PoseStack ps, VertexConsumer vc, int light) {
        model.renderToBuffer(ps, vc, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
    }

    /** eyes in the dark: little quads in the world, behind whatever is in front of them */
    private static void drawEyes(net.minecraftforge.client.event.RenderLevelStageEvent e) {
        if (e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        float[] d = com.krolasyon.nightdebt.client.NightClient.eyeQuads(e.getCamera().getPosition(), e.getPartialTick());
        if (d == null || d.length == 0) return;
        Matrix4f m = e.getPoseStack().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < d.length; i += 7) quadVert(bb, m, d[i], d[i + 1], d[i + 2], d[i + 3], d[i + 4], d[i + 5], d[i + 6]);
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
    }

    static float[][] STARS;

    /** over the sky, under the world: a dark veil as the debt grows, and the stars when they should not be there */
    private static void drawSky(net.minecraftforge.client.event.RenderLevelStageEvent e) {
        if (e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) return;
        float pt = e.getPartialTick();
        float veil = com.krolasyon.nightdebt.client.NightClient.veil(pt), stars = com.krolasyon.nightdebt.client.NightClient.stars(pt);
        if (veil < 0.004f && stars < 0.004f) return;
        if (STARS == null) {
            java.util.Random rnd = new java.util.Random(7331);
            STARS = new float[900][];
            for (int i = 0; i < STARS.length; i++) {
                double u = rnd.nextDouble() * 2 - 1, th = rnd.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u);
                STARS[i] = new float[]{(float) (s * Math.cos(th)), (float) Math.abs(u) * 0.9f + 0.1f, (float) (s * Math.sin(th)), 0.12f + rnd.nextFloat() * 0.22f, rnd.nextFloat()};
            }
        }
        Matrix4f m = e.getPoseStack().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        if (veil > 0.004f) {
            float D = 90f;
            float[][] f = {{-D, -D, -D}, {D, -D, -D}, {D, D, -D}, {-D, D, -D}, {-D, -D, D}, {D, -D, D}, {D, D, D}, {-D, D, D}};
            int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
            for (int[] q : faces) for (int k : q) quadVert(bb, m, f[k][0], f[k][1], f[k][2], 0.01f, 0.012f, 0.035f, Math.min(0.95f, veil));
        }
        if (stars > 0.004f) {
            long now = System.currentTimeMillis();
            for (float[] s : STARS) {
                float tw = 0.6f + 0.4f * (float) Math.sin(now * 0.002 * (0.5 + s[4]) + s[4] * 40);
                float a = stars * tw;
                float R = 80f, cx = s[0] * R, cy = s[1] * R, cz = s[2] * R, h = s[3];
                // a little square facing the middle
                float ux, uy, uz;
                if (Math.abs(s[1]) < 0.95f) { ux = -s[2]; uy = 0; uz = s[0]; } else { ux = 1; uy = 0; uz = 0; }
                float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
                ux /= ul; uz /= ul;
                float vx = s[1] * uz - s[2] * uy, vy = s[2] * ux - s[0] * uz, vz = s[0] * uy - s[1] * ux;
                quadVert(bb, m, cx - ux * h - vx * h, cy - uy * h - vy * h, cz - uz * h - vz * h, 0.92f, 0.94f, 1f, a);
                quadVert(bb, m, cx + ux * h - vx * h, cy + uy * h - vy * h, cz + uz * h - vz * h, 0.92f, 0.94f, 1f, a);
                quadVert(bb, m, cx + ux * h + vx * h, cy + uy * h + vy * h, cz + uz * h + vz * h, 0.92f, 0.94f, 1f, a);
                quadVert(bb, m, cx - ux * h + vx * h, cy - uy * h + vy * h, cz - uz * h + vz * h, 0.92f, 0.94f, 1f, a);
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    private static void quadVert(BufferBuilder bb, Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
        bb.vertex(m, x, y, z).color(r, g, b, a).endVertex();
    }
}
