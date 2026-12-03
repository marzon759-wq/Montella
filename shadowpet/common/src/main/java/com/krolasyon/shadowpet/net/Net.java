package com.krolasyon.shadowpet.net;

import com.krolasyon.shadowpet.compat.Compat;
import com.krolasyon.shadowpet.game.ShadowManager;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client to server: "cmd" (a = follow, stay, protect, scout, mark, vanish, appear) and "status" (ask for the menu data).
 * Server to client: "status" (stage, experience, mode, cooldowns...) and "mark" (a Shadow Mark to draw, or clear it).
 * A command always acts on the sender's own shadow: there is no way to name someone else's.
 */
public final class Net {
    private Net() {}

    /** set by the client */
    public static java.util.function.Consumer<Msg> clientHandler = m -> {};

    public static void onServer(ServerPlayer p, Msg m) {
        switch (m.type) {
            case "cmd" -> ShadowManager.command(p, m.s("a"), true);
            case "status" -> ShadowManager.sendStatus(p);
            default -> { }
        }
    }

    public static void onClient(Msg m) { clientHandler.accept(m); }

    public static void send(ServerPlayer p, Msg m) { Compat.sendToPlayer(p, m); }
}
