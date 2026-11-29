package com.krolasyon.nightdebt.net;

import com.krolasyon.nightdebt.compat.Compat;
import com.krolasyon.nightdebt.game.Events;
import net.minecraft.server.level.ServerPlayer;

public final class Net {
    private Net() {}

    public static void toPlayer(ServerPlayer p, Msg m) {
        if (p != null && p.connection != null) Compat.sendToPlayer(p, m);
    }

    public static void toServer(Msg m) { Compat.sendToServer(m); }

    public static void onServer(ServerPlayer sp, Msg m) { Events.onClientMsg(sp, m); }

    public static void onClient(Msg m) { com.krolasyon.nightdebt.client.ClientNet.handle(m); }
}
