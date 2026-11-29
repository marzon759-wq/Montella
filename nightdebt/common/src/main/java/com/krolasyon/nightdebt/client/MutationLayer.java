package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.ClientCompat;
import com.krolasyon.nightdebt.compat.Compat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * What the owed nights have done to a body, drawn over the player's own skin: dark under the eyes, then the colour
 * going out of the skin, veins, red eyes and black fingertips, and at last eyes with no lids. Everyone in the Hollow
 * carries the same debt, so everyone changes together.
 */
public class MutationLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final ResourceLocation[] TEX = new ResourceLocation[6];

    static {
        for (int i = 1; i <= 5; i++) TEX[i] = Compat.rl("textures/entity/mutation_" + i + ".png");
    }

    public MutationLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    /** how far the players have changed, as this client sees it */
    public static int stage() {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientState.on || mc.level == null || mc.level.dimension() != com.krolasyon.nightdebt.world.Sets.HOLLOW) return 0;
        return Math.min(5, ClientState.debt);
    }

    public static ResourceLocation texture() { int s = stage(); return s <= 0 ? null : TEX[s]; }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limbSwing, float limbAmount, float pt, float age, float headYaw, float headPitch) {
        ResourceLocation t = texture();
        if (t == null || p.isInvisible()) return;
        ClientCompat.renderModel(getParentModel(), ps, buf.getBuffer(RenderType.entityTranslucent(t)), light);
    }
}
