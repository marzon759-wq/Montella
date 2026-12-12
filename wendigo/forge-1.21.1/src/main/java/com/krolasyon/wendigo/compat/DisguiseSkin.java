package com.krolasyon.wendigo.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Client only. A stand-in player wearing someone's skin (1.21.1): from the skin it saw on them, else looked up by
 * their uuid, else the default skin their uuid gives, exactly as the game would show them.
 */
public final class DisguiseSkin {
    private DisguiseSkin() {}

    public static RemotePlayer proxy(ClientLevel level, UUID id, String name, String skin, String sig) {
        GameProfile gp = new GameProfile(id, name);
        if (skin != null && !skin.isEmpty()) gp.getProperties().put("textures", new Property("textures", skin, sig == null || sig.isEmpty() ? null : sig));
        Supplier<PlayerSkin> look;
        try {
            look = Minecraft.getInstance().getSkinManager().lookupInsecure(gp);
        } catch (Exception e) {
            look = () -> DefaultPlayerSkin.get(gp);
        }
        final Supplier<PlayerSkin> s = look;
        return new RemotePlayer(level, gp) {
            @Override public PlayerSkin getSkin() {
                PlayerSkin k = s.get();
                return k != null ? k : DefaultPlayerSkin.get(gp);
            }
        };
    }
}
