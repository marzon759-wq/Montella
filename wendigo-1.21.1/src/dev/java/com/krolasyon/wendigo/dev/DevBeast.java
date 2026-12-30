package com.krolasyon.wendigo.dev;

import com.krolasyon.wendigo.WendigoMod;

/** Development only: extra script verbs that need the entity. */
final class DevBeast {
    private DevBeast() {}

    static void run(String verb, String[] a) {
        DevClient.server(p -> {
            try { com.krolasyon.wendigo.entity.Stage.run(p.serverLevel(), a); } catch (RuntimeException x) { WendigoMod.LOG.error("[DEV] " + verb, x); }
        });
    }
}
