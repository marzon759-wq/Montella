package com.krolasyon.wendigo.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.properties.Property;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Client only. A stand-in player wearing someone's skin (1.20.1): from the skin it saw on them, else looked up by
 * their uuid, else the default skin their uuid gives, exactly as the game would show them.
 */
public final class DisguiseSkin {
    private DisguiseSkin() {}

    public static RemotePlayer proxy(ClientLevel level, UUID id, String name, String skin, String sig) {
        GameProfile gp = new GameProfile(id, name);
        if (skin != null && !skin.isEmpty()) gp.getProperties().put("textures", new Property("textures", skin, sig == null || sig.isEmpty() ? null : sig));
        final ResourceLocation[] tex = {null};
        final String[] model = {null};
        try {
            Minecraft.getInstance().getSkinManager().registerSkins(gp, (type, loc, t) -> {
                if (type == MinecraftProfileTexture.Type.SKIN) {
                    String m = t.getMetadata("model");
                    model[0] = m == null ? "default" : m;
                    tex[0] = loc;
                }
            }, false);
        } catch (Exception ignored) {
        }
        return new RemotePlayer(level, gp) {
            @Override public ResourceLocation getSkinTextureLocation() { return tex[0] != null ? tex[0] : DefaultPlayerSkin.getDefaultSkin(id); }
            @Override public String getModelName() { return tex[0] != null ? model[0] : DefaultPlayerSkin.getSkinModelName(id); }
            @Override public boolean isSkinLoaded() { return true; }
        };
    }
}
