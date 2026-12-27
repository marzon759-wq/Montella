package com.krolasyon.golazo.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** How footballers are painted: triangles, with pictures that stay calm when they are small. */
final class Cards extends RenderType {
    private static final Map<ResourceLocation, RenderType> ALL = new HashMap<>();

    private Cards() { super("golazo", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES, 256, false, false, () -> { }, () -> { }); }

    static RenderType of(ResourceLocation t) {
        return ALL.computeIfAbsent(t, k -> {
            Minecraft.getInstance().getTextureManager().register(k, new Shrinking(k));
            return create("golazo_footballer", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES, 1 << 17, true, false, CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                    .setTextureState(new TextureStateShard(k, true, true)).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(true));
        });
    }

    /** a picture with its smaller copies, so that far shirts do not flicker */
    private static final class Shrinking extends SimpleTexture {
        Shrinking(ResourceLocation l) { super(l); }
        @Override public void load(ResourceManager m) throws IOException {
            super.load(m);
            bind();
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 5);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        }
    }
}
