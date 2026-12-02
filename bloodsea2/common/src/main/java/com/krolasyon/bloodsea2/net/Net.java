package com.krolasyon.bloodsea2.net;

import com.krolasyon.bloodsea2.compat.Compat;
import com.krolasyon.bloodsea2.game.SeaEvents;
import net.minecraft.server.level.ServerPlayer;

public final class Net {
    private Net() {}

    public static void toPlayer(ServerPlayer p, Msg m) {
        if (p != null && p.connection != null) Compat.sendToPlayer(p, m);
    }

    public static void toServer(Msg m) { Compat.sendToServer(m); }

    public static void onServer(ServerPlayer sp, Msg m) { SeaEvents.onClientMsg(sp, m); }

    public static void onClient(Msg m) { com.krolasyon.bloodsea2.client.ClientNet.handle(m); }
}
