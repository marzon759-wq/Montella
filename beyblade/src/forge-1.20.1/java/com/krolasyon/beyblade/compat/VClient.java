package com.krolasyon.beyblade.compat;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.joml.Matrix3f;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import org.joml.Vector3f;

public final class VClient {
    private VClient() {
    }

    public static void vertex(
        VertexConsumer vc,
        Matrix4f m,
        @Nullable Matrix3f n,
        float x,
        float y,
        float z,
        float r,
        float g,
        float b,
        float a,
        float u,
        float v,
        int overlay,
        int light,
        float nx,
        float ny,
        float nz
    ) {
        vc.vertex(m, x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(overlay).uv2(light);
        if (n != null) {
            Vector3f t = n.transform(new Vector3f(nx, ny, nz));
            float l = t.length();
            if (l > 1.0E-6F) {
                t.div(l);
            }

            vc.normal(t.x, t.y, t.z).endVertex();
        } else {
            vc.normal(nx, ny, nz).endVertex();
        }
    }

    /** Camera rotation with -Z pointing into the screen (the 1.21 convention). */
    public static Quaternionf camera() {
        return new Quaternionf(Minecraft.getInstance().gameRenderer.getMainCamera().rotation()).rotateY((float)Math.PI);
    }

    /** Matrix for camera-relative vertices drawn from a RenderLevelStageEvent. */
    public static Matrix4f levelPose(RenderLevelStageEvent e) {
        return new Matrix4f(e.getPoseStack().last().pose());
    }

    public static float partialTick() {
        return Minecraft.getInstance().getPartialTick();
    }

    /** Darkened backdrop for a screen that then draws its own widgets. */
    public static void backdrop(Screen screen, GuiGraphics g, int mouseX, int mouseY, float partial) {
        screen.renderBackground(g);
    }

    /** For container screens: 1.21 draws the backdrop itself, 1.20 has to be told. */
    public static void background(Screen screen, GuiGraphics g, int mouseX, int mouseY, float partial) {
        screen.renderBackground(g);
    }

    public static void createTestWorld(Minecraft mc, String name, LevelSettings settings, WorldOptions options, boolean flat) {
        mc.createWorldOpenFlows()
            .createFreshLevel(
                name,
                settings,
                options,
                reg -> ((WorldPreset)reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(flat ? WorldPresets.FLAT : WorldPresets.NORMAL).value()).createWorldDimensions()
            );
    }

    public static void overlay(Consumer<GuiGraphics> draw) {
        Minecraft mc = Minecraft.getInstance();
        Window w = mc.getWindow();
        mc.getMainRenderTarget().bindWrite(false);
        Matrix4f proj = new Matrix4f()
            .setOrtho(0.0F, (float)((double)w.getWidth() / w.getGuiScale()), (float)((double)w.getHeight() / w.getGuiScale()), 0.0F, 1000.0F, 21000.0F);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(proj, VertexSorting.ORTHOGRAPHIC_Z);
        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.setIdentity();
        mv.translate(0.0F, 0.0F, -11000.0F);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        draw.accept(g);
        g.flush();
        mv.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }
}
