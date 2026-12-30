package com.krolasyon.wendigo.dev;

import com.krolasyon.wendigo.WendigoMod;

/** Development only: extra script verbs that need the entity. */
final class DevBeast {
    private DevBeast() {}

    static void run(String verb, String[] a) {
        var w = DevClient.beast();
        WendigoMod.LOG.info("[DEV] {} beast={}", verb, w);
    }
}
