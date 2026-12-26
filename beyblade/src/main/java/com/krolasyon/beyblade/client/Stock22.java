package com.krolasyon.beyblade.client;

public final class Stock22 {
    public static boolean modeled(String var0) {
        return !var0.equals("bigbang") && !var0.equals("inferno") && !var0.equals("phoenix");
    }

    public static String base(String var0) {
        return !var0.equals("variares_ball") && !var0.equals("variares_sharp") ? var0 : "variares";
    }
}
