package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.compat.ClientCompat;
import com.krolasyon.bloodsea2.compat.Compat;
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
 * What the sea does to a body, drawn over the player's own skin: red at the edges of the eyes, then the veins coming
 * up black-red under the skin of the arms and face, then the eyes gone red and the mouth wet with it, and at the end
 * gills opening on the neck and the skin itself the colour of the sea. Each player has their own Blood; this client
 * knows its own, and sees the others by theirs (sent with the entity's name tag... kept simple: by the same number).
 */
public class MutationLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final ResourceLocation[] TEX = new ResourceLocation[5];

    static {
        for (int i = 1; i <= 4; i++) TEX[i] = Compat.rl("textures/entity/mutation_" + i + ".png");
    }

    public MutationLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    /** the stage a player is at, as this client knows it */
    public static int stage(AbstractClientPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != com.krolasyon.bloodsea2.game.SeaEvents.SEA) return 0;
        if (p == mc.player) return ClientState.on ? ClientState.bloodStage() : 0;
        Integer s = OTHERS.get(p.getUUID());
        return s == null ? 0 : s;
    }

    /** the others' stages, sent by the server */
    public static final java.util.Map<java.util.UUID, Integer> OTHERS = new java.util.HashMap<>();

    public static ResourceLocation texture(AbstractClientPlayer p) { int s = stage(p); return s <= 0 ? null : TEX[s]; }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limbSwing, float limbAmount, float pt, float age, float headYaw, float headPitch) {
        ResourceLocation t = texture(p);
        if (t == null || p.isInvisible()) return;
        ClientCompat.renderModel(getParentModel(), ps, buf.getBuffer(RenderType.entityTranslucent(t)), light);
    }
}
